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
        "target_ciphertext_sha256": "c" * 64,
        "target_wrapped_dek_b64": "wrapped-dek",
        "target_dek_nonce_b64": "dek-nonce",
        "target_pdf_nonce_b64": "pdf-nonce",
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
            "target_ciphertext_sha256": "c" * 64,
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
