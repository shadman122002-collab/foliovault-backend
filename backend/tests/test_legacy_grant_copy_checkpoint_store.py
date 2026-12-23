import base64
import multiprocessing
import os
from datetime import datetime, timedelta, timezone
from uuid import uuid4

import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.models import LegacyGrantCopyCheckpoint


def _store(tmp_path, lease_seconds=600):
    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    engine = create_engine(f"sqlite:///{tmp_path / 'copy-checkpoints.db'}")
    LegacyGrantCopyCheckpoint.__table__.create(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    return engine, factory, SqlAlchemyLegacyGrantCopyCheckpointStore(factory, lease_seconds)


def _valid_target_metadata(digest="c" * 64):
    return {
        "target_ciphertext_sha256": digest,
        "target_wrapped_dek_b64": base64.b64encode(b"w" * 48).decode("ascii"),
        "target_dek_nonce_b64": base64.b64encode(b"d" * 12).decode("ascii"),
        "target_pdf_nonce_b64": base64.b64encode(b"p" * 12).decode("ascii"),
    }


def _initial_state():
    return {
        "version": 1,
        "status": "planned",
        "plan_fingerprint": "a" * 64,
        "legacy_document_id": "legacy-document",
        "legacy_grant_id": "legacy-grant",
        "target_document_id": "target-document",
        "source_blob_key": "documents/legacy.enc",
        "target_blob_key": "documents/target.enc",
    }


def test_database_checkpoint_survives_store_recreation_and_completes(tmp_path):
    engine, factory, first_store = _store(tmp_path)
    token = first_store.acquire("b" * 64, _initial_state())
    assert token

    state = first_store.load("b" * 64, token)
    assert state["status"] == "planned"
    assert state["legacy_grant_id"] == "legacy-grant"

    pending = {
        **state,
        "status": "pending_upload",
        **_valid_target_metadata(),
    }
    first_store.save("b" * 64, pending, token)
    first_store.release("b" * 64, token)

    # A newly constructed adapter/session can recover the durable checkpoint.
    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore
    second_store = SqlAlchemyLegacyGrantCopyCheckpointStore(factory)
    token2 = second_store.acquire("b" * 64, _initial_state())
    assert token2 and token2 != token
    recovered = second_store.load("b" * 64, token2)
    assert recovered["status"] == "pending_upload"
    assert recovered["target_ciphertext_sha256"] == "c" * 64

    second_store.save("b" * 64, {**recovered, "status": "complete"}, token2)
    second_store.release("b" * 64, token2)
    assert second_store.acquire("b" * 64, _initial_state())
    engine.dispose()


def test_database_checkpoint_serializes_workers_and_stale_release_cannot_release_new_lease(tmp_path):
    engine, factory, first_store = _store(tmp_path)
    second_store = type(first_store)(factory)
    token_a = first_store.acquire("b" * 64, _initial_state())
    assert token_a
    assert second_store.acquire("b" * 64, _initial_state()) is None

    # Expire A, then allow B to acquire the checkpoint.
    session = factory()
    row = session.get(LegacyGrantCopyCheckpoint, "b" * 64)
    row.lease_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
    session.commit()
    session.close()

    token_b = second_store.acquire("b" * 64, _initial_state())
    assert token_b and token_b != token_a

    # A stale worker's release must not erase B's newer lease.
    first_store.release("b" * 64, token_a)
    session = factory()
    row = session.get(LegacyGrantCopyCheckpoint, "b" * 64)
    assert row.lease_token == token_b
    session.close()

    from app.legacy_grant_copy import LegacyGrantCopyLeaseLost
    with pytest.raises(LegacyGrantCopyLeaseLost, match="no longer owned"):
        first_store.load("b" * 64, token_a)

    assert second_store.renew("b" * 64, token_b)
    second_store.release("b" * 64, token_b)
    engine.dispose()


def test_database_checkpoint_rejects_invalid_state_transitions_and_foreign_token(tmp_path):
    engine, factory, store = _store(tmp_path)
    token = store.acquire("b" * 64, _initial_state())
    assert token

    from app.legacy_grant_copy import LegacyGrantCopyLeaseLost, LegacyGrantCopyError
    with pytest.raises(LegacyGrantCopyError, match="Invalid legacy object-copy checkpoint state"):
        store.save("b" * 64, {**_initial_state(), "status": "planned"}, token)

    with pytest.raises(LegacyGrantCopyLeaseLost, match="lease or state changed"):
        store.save("b" * 64, {
            **_initial_state(),
            "status": "complete",
            **_valid_target_metadata(),
        }, token)

    # A token that was never issued cannot change or release checkpoint state.
    store.release("b" * 64, str(uuid4()))
    assert store.load("b" * 64, token)["status"] == "planned"
    store.release("b" * 64, token)
    engine.dispose()


def test_database_checkpoint_rejects_out_of_range_lease_duration(tmp_path):
    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    engine = create_engine(f"sqlite:///{tmp_path / 'copy-checkpoints.db'}")
    factory = sessionmaker(bind=engine)
    with pytest.raises(ValueError, match="between 60 and 3600"):
        SqlAlchemyLegacyGrantCopyCheckpointStore(factory, lease_seconds=30)
    engine.dispose()


@pytest.mark.parametrize(
    ("field", "replacement"),
    [
        ("legacy_document_id", "different-legacy-document"),
        ("legacy_grant_id", "different-legacy-grant"),
        ("target_document_id", "different-target-document"),
        ("source_blob_key", "documents/other-source.enc"),
        ("target_blob_key", "documents/other-target.enc"),
        ("plan_fingerprint", "f" * 64),
    ],
)
def test_checkpoint_key_cannot_be_reused_for_a_different_allocation(tmp_path, field, replacement):
    from app.legacy_grant_copy import LegacyGrantCopyError

    engine, factory, store = _store(tmp_path)
    original = _initial_state()
    token = store.acquire("b" * 64, original)
    assert token
    store.release("b" * 64, token)

    changed = {**original, field: replacement}
    with pytest.raises(LegacyGrantCopyError, match="identity differs"):
        store.acquire("b" * 64, changed)

    # The rejected acquisition is rolled back, and the original plan still owns
    # the same durable checkpoint and can safely resume.
    resumed = store.acquire("b" * 64, original)
    assert resumed
    recovered = store.load("b" * 64, resumed)
    assert recovered["legacy_document_id"] == original["legacy_document_id"]
    assert recovered["legacy_grant_id"] == original["legacy_grant_id"]
    store.release("b" * 64, resumed)
    engine.dispose()


def test_checkpoint_store_runs_against_the_configured_ci_database():
    """Exercise both the SQLite and PostgreSQL dialect-specific upsert paths."""
    from hashlib import sha256

    from sqlalchemy import delete
    from sqlalchemy.orm import sessionmaker

    from app.database import engine as configured_engine
    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    assert configured_engine.dialect.name in {"sqlite", "postgresql"}
    LegacyGrantCopyCheckpoint.__table__.create(configured_engine, checkfirst=True)
    factory = sessionmaker(bind=configured_engine, expire_on_commit=False)
    store = SqlAlchemyLegacyGrantCopyCheckpointStore(factory)
    unique = str(uuid4())
    checkpoint_key = sha256(unique.encode("utf-8")).hexdigest()
    legacy_document_id = str(uuid4())
    legacy_grant_id = str(uuid4())
    target_document_id = str(uuid4())
    state = {
        **_initial_state(),
        "legacy_document_id": legacy_document_id,
        "legacy_grant_id": legacy_grant_id,
        "target_document_id": target_document_id,
        "source_blob_key": f"documents/{legacy_document_id}.enc",
        "target_blob_key": f"documents/{target_document_id}.enc",
    }

    try:
        token = store.acquire(checkpoint_key, state)
        assert token
        assert store.acquire(checkpoint_key, state) is None
        loaded = store.load(checkpoint_key, token)
        assert loaded is not None and loaded["status"] == "planned"

        pending = {
            **loaded,
            "status": "pending_upload",
            **_valid_target_metadata("d" * 64),
        }
        store.save(checkpoint_key, pending, token)
        store.release(checkpoint_key, token)

        resumed_token = store.acquire(checkpoint_key, state)
        assert resumed_token and resumed_token != token
        resumed = store.load(checkpoint_key, resumed_token)
        assert resumed is not None
        assert resumed["status"] == "pending_upload"
        assert resumed["target_ciphertext_sha256"] == "d" * 64
        store.save(checkpoint_key, {**resumed, "status": "complete"}, resumed_token)
        assert store.load(checkpoint_key, resumed_token)["status"] == "complete"
        store.release(checkpoint_key, resumed_token)
    finally:
        with factory() as session:
            session.execute(
                delete(LegacyGrantCopyCheckpoint).where(
                    LegacyGrantCopyCheckpoint.checkpoint_key == checkpoint_key
                )
            )
            session.commit()


@pytest.mark.parametrize(
    ("field", "replacement", "message"),
    [
        ("target_ciphertext_sha256", "not-a-digest", "ciphertext digest"),
        ("target_wrapped_dek_b64", "not-base64!", "Base64"),
        ("target_wrapped_dek_b64", base64.b64encode(b"short").decode("ascii"), "encoded length"),
        ("target_dek_nonce_b64", base64.b64encode(b"short").decode("ascii"), "encoded length"),
        ("target_pdf_nonce_b64", " " + base64.b64encode(b"p" * 12).decode("ascii"), "size bound"),
    ],
)
def test_checkpoint_save_rejects_malformed_target_metadata_before_state_transition(
    tmp_path, field, replacement, message
):
    from app.legacy_grant_copy import LegacyGrantCopyError

    engine, factory, store = _store(tmp_path)
    token = store.acquire("b" * 64, _initial_state())
    assert token
    malformed = {
        **_initial_state(),
        **_valid_target_metadata(),
        "status": "pending_upload",
        field: replacement,
    }

    with pytest.raises(LegacyGrantCopyError, match=message):
        store.save("b" * 64, malformed, token)

    session = factory()
    row = session.get(LegacyGrantCopyCheckpoint, "b" * 64)
    assert row.status == "planned"
    assert row.target_ciphertext_sha256 is None
    session.close()
    store.release("b" * 64, token)
    engine.dispose()


def test_checkpoint_store_rejects_non_sha256_checkpoint_keys(tmp_path):
    from app.legacy_grant_copy import LegacyGrantCopyError

    engine, _factory, store = _store(tmp_path)
    with pytest.raises(LegacyGrantCopyError, match="lowercase SHA-256"):
        store.acquire("not-a-digest", _initial_state())
    engine.dispose()


def test_completed_checkpoint_is_immutable_under_a_new_or_reused_lease(tmp_path):
    from app.legacy_grant_copy import LegacyGrantCopyLeaseLost

    engine, factory, store = _store(tmp_path)
    checkpoint_key = "b" * 64
    token = store.acquire(checkpoint_key, _initial_state())
    assert token
    initial = store.load(checkpoint_key, token)
    completed = {
        **initial,
        "status": "pending_upload",
        **_valid_target_metadata(),
    }
    store.save(checkpoint_key, completed, token)
    store.save(checkpoint_key, {**completed, "status": "complete"}, token)

    # A second save with changed target metadata must not rewrite the
    # durable proof that the already-uploaded object was verified.
    altered = {
        **completed,
        "status": "complete",
        **_valid_target_metadata("d" * 64),
    }
    with pytest.raises(LegacyGrantCopyLeaseLost, match="lease or state changed"):
        store.save(checkpoint_key, altered, token)

    persisted = store.load(checkpoint_key, token)
    assert persisted["status"] == "complete"
    assert persisted["target_ciphertext_sha256"] == "c" * 64
    store.release(checkpoint_key, token)
    engine.dispose()



def _abrupt_checkpoint_worker(database_url, checkpoint_key, initial_state, sender):
    """Persist an in-flight checkpoint, then terminate without releasing its lease."""
    from sqlalchemy import create_engine
    from sqlalchemy.orm import sessionmaker

    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    engine = create_engine(database_url, pool_pre_ping=True)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    store = SqlAlchemyLegacyGrantCopyCheckpointStore(factory, lease_seconds=60)
    token = store.acquire(checkpoint_key, initial_state)
    if token is None:
        sender.send(False)
        sender.close()
        os._exit(0)

    state = store.load(checkpoint_key, token)
    store.save(
        checkpoint_key,
        {**state, "status": "pending_upload", **_valid_target_metadata("e" * 64)},
        token,
    )
    sender.send(True)
    sender.close()
    # Simulate an abrupt worker/process loss after the durable checkpoint commit:
    # no finally block, release(), or SQLAlchemy pool cleanup is allowed to run.
    os._exit(0)


def _parallel_checkpoint_worker(
    database_url,
    checkpoint_key,
    initial_state,
    start_event,
    release_event,
    sender,
):
    """Race a second OS process for one PostgreSQL checkpoint lease."""
    from sqlalchemy import create_engine
    from sqlalchemy.orm import sessionmaker

    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    engine = create_engine(database_url, pool_pre_ping=True)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    store = SqlAlchemyLegacyGrantCopyCheckpointStore(factory, lease_seconds=60)
    if not start_event.wait(30):
        sender.send(False)
        sender.close()
        engine.dispose()
        os._exit(2)

    token = store.acquire(checkpoint_key, initial_state)
    sender.send(token is not None)
    sender.close()
    if token is not None:
        # Keep the winning lease held until the parent has observed both results.
        release_event.wait(30)
        store.release(checkpoint_key, token)
    engine.dispose()


def test_checkpoint_survives_abrupt_worker_process_exit_and_resumes_after_lease_expiry(tmp_path):
    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    database_path = tmp_path / "abrupt-worker-checkpoint.db"
    database_url = f"sqlite:///{database_path}"
    engine = create_engine(database_url)
    LegacyGrantCopyCheckpoint.__table__.create(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    checkpoint_key = "d" * 64
    initial = _initial_state()

    context = multiprocessing.get_context("spawn")
    receiver, sender = context.Pipe(duplex=False)
    process = context.Process(
        target=_abrupt_checkpoint_worker,
        args=(database_url, checkpoint_key, initial, sender),
    )
    try:
        process.start()
        sender.close()
        process.join(timeout=30)
        assert not process.is_alive(), "The checkpoint worker did not terminate."
        assert process.exitcode == 0
        assert receiver.poll(5), "The worker did not report its durable checkpoint write."
        assert receiver.recv() is True

        # A crashed process cannot release its lease. Once its bounded lease expires,
        # a fresh process/adapter must recover the exact persisted in-flight state.
        with factory() as session:
            row = session.get(LegacyGrantCopyCheckpoint, checkpoint_key)
            assert row is not None
            assert row.status == "pending_upload"
            assert row.target_ciphertext_sha256 == "e" * 64
            row.lease_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            session.commit()

        resumed_store = SqlAlchemyLegacyGrantCopyCheckpointStore(factory, lease_seconds=60)
        resumed_token = resumed_store.acquire(checkpoint_key, initial)
        assert resumed_token
        recovered = resumed_store.load(checkpoint_key, resumed_token)
        assert recovered is not None
        assert recovered["status"] == "pending_upload"
        assert recovered["target_ciphertext_sha256"] == "e" * 64
        resumed_store.save(checkpoint_key, {**recovered, "status": "complete"}, resumed_token)
        resumed_store.release(checkpoint_key, resumed_token)
        with factory() as session:
            completed = session.get(LegacyGrantCopyCheckpoint, checkpoint_key)
            assert completed is not None and completed.status == "complete"
    finally:
        receiver.close()
        if process.is_alive():
            process.terminate()
            process.join(timeout=5)
        engine.dispose()


def test_postgresql_checkpoint_lease_is_exclusive_across_parallel_worker_processes():
    from hashlib import sha256

    from sqlalchemy import delete
    from sqlalchemy.orm import sessionmaker

    from app.database import engine as configured_engine
    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    if configured_engine.dialect.name != "postgresql":
        pytest.skip("Cross-process lease contention is a PostgreSQL integration requirement.")

    LegacyGrantCopyCheckpoint.__table__.create(configured_engine, checkfirst=True)
    factory = sessionmaker(bind=configured_engine, expire_on_commit=False)
    unique = str(uuid4())
    checkpoint_key = sha256(unique.encode("utf-8")).hexdigest()
    legacy_document_id = str(uuid4())
    legacy_grant_id = str(uuid4())
    target_document_id = str(uuid4())
    initial = {
        **_initial_state(),
        "legacy_document_id": legacy_document_id,
        "legacy_grant_id": legacy_grant_id,
        "target_document_id": target_document_id,
        "source_blob_key": f"documents/{legacy_document_id}.enc",
        "target_blob_key": f"documents/{target_document_id}.enc",
    }
    database_url = configured_engine.url.render_as_string(hide_password=False)
    context = multiprocessing.get_context("spawn")
    start_event = context.Event()
    release_event = context.Event()
    processes = []
    receivers = []
    try:
        for _ in range(2):
            receiver, sender = context.Pipe(duplex=False)
            process = context.Process(
                target=_parallel_checkpoint_worker,
                args=(
                    database_url,
                    checkpoint_key,
                    initial,
                    start_event,
                    release_event,
                    sender,
                ),
            )
            process.start()
            sender.close()
            processes.append(process)
            receivers.append(receiver)

        start_event.set()
        outcomes = []
        for receiver in receivers:
            assert receiver.poll(30), "A PostgreSQL checkpoint worker did not return its lease result."
            outcomes.append(receiver.recv())
        assert outcomes.count(True) == 1
        assert outcomes.count(False) == 1
    finally:
        release_event.set()
        for process in processes:
            process.join(timeout=30)
            if process.is_alive():
                process.terminate()
                process.join(timeout=5)
        for receiver in receivers:
            receiver.close()
        with factory() as session:
            session.execute(
                delete(LegacyGrantCopyCheckpoint).where(
                    LegacyGrantCopyCheckpoint.checkpoint_key == checkpoint_key
                )
            )
            session.commit()
    assert all(process.exitcode == 0 for process in processes)
