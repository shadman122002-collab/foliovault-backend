"""Integration tests for atomic verified legacy-grant SQL migration batches."""
from __future__ import annotations

from datetime import datetime, timezone
import uuid

import pytest
import sqlalchemy as sa
from sqlalchemy.orm import sessionmaker

from app.database import Base, engine as configured_engine
from app.legacy_grant_copy import (
    LegacyGrantCopyResult,
    lock_legacy_grant_object_lifecycle,
    SqlAlchemyLegacyGrantCopyCheckpointStore,
    _checkpoint_key,
    _plan_fingerprint,
    copy_legacy_grant_objects,
)
from app.legacy_grant_mapping import build_legacy_grant_mapping_plan
from app.legacy_grant_migration import (
    LegacyGrantMigrationBatchError,
    apply_verified_legacy_grant_migration_batch,
)
from app.legacy_grant_provenance import fingerprint_legacy_grant_mapping_plan
from app.models import (
    Document,
    LegacyGrantCopyCheckpoint,
    LegacyGrantProvenance,
    StorageQuotaLock,
)


def _snapshot():
    now = datetime(2026, 12, 22, tzinfo=timezone.utc)
    wrapped = __import__("base64").b64encode(b"s" * 48).decode("ascii")
    nonce = __import__("base64").b64encode(b"n" * 12).decode("ascii")
    documents = [{
        "id": "legacy-doc",
        "title": "Original",
        "recipient_label": "Alice",
        "owner_note": "Source note",
        "blob_key": "documents/legacy-doc.enc",
        "wrapped_dek_b64": wrapped,
        "dek_nonce_b64": nonce,
        "pdf_nonce_b64": nonce,
        "file_size_bytes": 128,
        "page_count": 1,
        "plaintext_sha256": "a" * 64,
        "is_enabled": True,
        "created_at": now,
    }]
    grants = [
        {"id": "grant-alice", "document_id": "legacy-doc", "recipient_label": "Alice", "is_revoked": False, "revoked_at": None, "created_at": now},
        {"id": "grant-bob", "document_id": "legacy-doc", "recipient_label": "Bob", "is_revoked": False, "revoked_at": None, "created_at": now},
    ]
    return {
        "documents": documents,
        "recipient_grants": grants,
        "activation_codes": [],
        "device_bindings": [],
        "auth_challenges": [],
        "used_request_nonces": [],
    }


def _plan_and_results(snapshot):
    plan = build_legacy_grant_mapping_plan(
        documents=snapshot["documents"],
        recipient_grants=snapshot["recipient_grants"],
        activation_codes=snapshot["activation_codes"],
        device_bindings=snapshot["device_bindings"],
        auth_challenges=snapshot["auth_challenges"],
        used_request_nonces=snapshot["used_request_nonces"],
    )
    results = []
    for allocation in plan.allocations:
        if allocation.requires_reencryption:
            b64 = __import__("base64").b64encode
            digest = "d" * 64
            wrapped = b64(b"w" * 48).decode("ascii")
            dek_nonce = b64(b"p" * 12).decode("ascii")
            pdf_nonce = b64(b"q" * 12).decode("ascii")
            status = "copied_and_verified"
        else:
            digest = "c" * 64
            wrapped = allocation.wrapped_dek_b64
            dek_nonce = allocation.dek_nonce_b64
            pdf_nonce = allocation.pdf_nonce_b64
            status = "source_retained_and_verified"
        results.append(LegacyGrantCopyResult(
            legacy_grant_id=allocation.legacy_grant_id,
            target_document_id=allocation.target_document_id,
            target_blob_key=allocation.target_blob_key,
            status=status,
            target_ciphertext_sha256=digest,
            target_wrapped_dek_b64=wrapped,
            target_dek_nonce_b64=dek_nonce,
            target_pdf_nonce_b64=pdf_nonce,
        ))
    return plan, tuple(results)


def _db():
    engine = sa.create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    return engine, sessionmaker(bind=engine, expire_on_commit=False)


def _seed_keeper(db, snapshot):
    source = snapshot["documents"][0]
    db.add(Document(
        id=source["id"], folder_id=None, title=source["title"],
        recipient_label=source["recipient_label"], owner_note=source["owner_note"],
        blob_key=source["blob_key"], wrapped_dek_b64=source["wrapped_dek_b64"],
        dek_nonce_b64=source["dek_nonce_b64"], pdf_nonce_b64=source["pdf_nonce_b64"],
        file_size_bytes=source["file_size_bytes"], page_count=source["page_count"],
        plaintext_sha256=source["plaintext_sha256"], is_enabled=source["is_enabled"],
        is_recipient_banned=False, created_at=source["created_at"],
    ))
    now = datetime.now(timezone.utc)
    if db.get(StorageQuotaLock, 1) is None:
        db.add(StorageQuotaLock(
            id=1,
            managed_bytes=0,
            last_reconciled_at=now,
            updated_at=now,
        ))
    db.flush()


def _seed_complete_checkpoints(db, plan, results, *, status_overrides=None):
    status_overrides = status_overrides or {}
    results_by_grant = {item.legacy_grant_id: item for item in results}
    now = datetime.now(timezone.utc)
    for allocation in plan.allocations:
        if not allocation.requires_reencryption:
            continue
        key = _checkpoint_key(allocation)
        existing = db.get(LegacyGrantCopyCheckpoint, key)
        if existing is not None:
            continue
        result = results_by_grant[allocation.legacy_grant_id]
        db.add(LegacyGrantCopyCheckpoint(
            checkpoint_key=key,
            legacy_document_id=allocation.legacy_document_id,
            legacy_grant_id=allocation.legacy_grant_id,
            target_document_id=allocation.target_document_id,
            source_blob_key=allocation.source_blob_key,
            target_blob_key=allocation.target_blob_key,
            plan_fingerprint=_plan_fingerprint(allocation),
            status=status_overrides.get(allocation.legacy_grant_id, "complete"),
            target_ciphertext_sha256=result.target_ciphertext_sha256,
            target_wrapped_dek_b64=result.target_wrapped_dek_b64,
            target_dek_nonce_b64=result.target_dek_nonce_b64,
            target_pdf_nonce_b64=result.target_pdf_nonce_b64,
            attempt_count=1,
            created_at=now,
            updated_at=now,
            completed_at=now,
        ))
    db.flush()


def _run(db, snapshot, plan, results, batch_id):
    _seed_complete_checkpoints(db, plan, results)
    return apply_verified_legacy_grant_migration_batch(
        db,
        plan=plan,
        current_source_rows=snapshot,
        copy_results=results,
        migration_batch_id=batch_id,
        source_revision="0005_device_access_expiry",
        source_schema_sha256="1" * 64,
        verified_at=datetime(2026, 12, 22, tzinfo=timezone.utc),
    )


def test_verified_batch_applies_rows_and_provenance_in_one_caller_transaction():
    snapshot = _snapshot()
    plan, results = _plan_and_results(snapshot)
    engine, factory = _db()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            batch = _run(db, snapshot, plan, results, str(uuid.uuid4()))
            assert batch.applied_rows.inserted_documents == 1
            assert batch.applied_rows.updated_documents == 1
            assert batch.provenance.inserted_count == 2
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 2
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 2
            db.commit()
        with factory() as db:
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 2
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 2
    finally:
        engine.dispose()


def test_provenance_conflict_rolls_back_document_writes_as_one_batch():
    snapshot = _snapshot()
    plan, results = _plan_and_results(snapshot)
    batch_id = str(uuid.uuid4())
    from app.legacy_grant_materializer import build_legacy_grant_target_rows
    target = build_legacy_grant_target_rows(plan=plan, source_rows=snapshot, copy_results=results)
    mapping_hash = fingerprint_legacy_grant_mapping_plan(plan)
    bob = next(item for item in plan.allocations if item.legacy_grant_id == "grant-bob")
    engine, factory = _db()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            db.add(LegacyGrantProvenance(
                legacy_grant_id=bob.legacy_grant_id,
                legacy_document_id=bob.legacy_document_id,
                target_document_id=bob.target_document_id,
                source_blob_key=bob.source_blob_key,
                target_blob_key=bob.target_blob_key,
                migration_batch_id=batch_id,
                source_revision="0005_device_access_expiry",
                source_schema_sha256="1" * 64,
                source_snapshot_sha256=target.source_snapshot_sha256,
                mapping_plan_sha256=mapping_hash,
                target_ciphertext_sha256="f" * 64,
                created_at=datetime(2026, 12, 22, tzinfo=timezone.utc),
                verified_at=datetime(2026, 12, 22, tzinfo=timezone.utc),
            ))
            db.commit()

        with factory() as db:
            with pytest.raises(LegacyGrantMigrationBatchError, match="complete legacy-grant SQL remapping"):
                _run(db, snapshot, plan, results, batch_id)
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 1
            assert db.get(Document, "legacy-doc").recipient_label == "Alice"
            db.rollback()

        with factory() as db:
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 1
    finally:
        engine.dispose()


def test_verified_batch_rejects_wrong_source_schema_or_stale_plan_before_sql_write():
    snapshot = _snapshot()
    plan, results = _plan_and_results(snapshot)
    changed = {**snapshot, "recipient_grants": [dict(row) for row in snapshot["recipient_grants"]]}
    changed["recipient_grants"][1]["is_revoked"] = True
    engine, factory = _db()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            with pytest.raises(LegacyGrantMigrationBatchError, match="incomplete or stale"):
                _run(db, changed, plan, results, str(uuid.uuid4()))
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 0
            db.rollback()
    finally:
        engine.dispose()


def test_verified_batch_does_not_commit_callers_transaction():
    snapshot = _snapshot()
    plan, results = _plan_and_results(snapshot)
    engine, factory = _db()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            # The keeper is pre-existing source state, not part of the caller's
            # migration transaction. Commit the fixture before testing rollback.
            db.commit()
            _run(db, snapshot, plan, results, str(uuid.uuid4()))
            db.rollback()
        with factory() as db:
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 0
    finally:
        engine.dispose()


def test_verified_object_copies_survive_sql_rollback_and_resume_without_reupload():
    """A failed SQL batch leaves verified objects/checkpoints resumable, never half-mapped."""
    from app.crypto import encrypt_pdf_envelope
    from app.legacy_grant_mapping import build_legacy_grant_storage_preflight

    snapshot = _snapshot()
    master_key = b"B" * 32
    plaintext = b"P" * snapshot["documents"][0]["file_size_bytes"]
    source = encrypt_pdf_envelope(plaintext, master_key, "legacy-doc")
    source_document = snapshot["documents"][0]
    source_document.update({
        "wrapped_dek_b64": source.wrapped_dek_b64,
        "dek_nonce_b64": source.dek_nonce_b64,
        "pdf_nonce_b64": source.pdf_nonce_b64,
        "plaintext_sha256": source.plaintext_sha256,
    })
    plan, _ = _plan_and_results(snapshot)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={source_document["blob_key"]: len(source.ciphertext)},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )

    class ObjectStore:
        def __init__(self):
            self.objects = {source_document["blob_key"]: source.ciphertext}
            self.put_calls = 0

        def get_encrypted_blob(self, key):
            if key not in self.objects:
                raise FileNotFoundError(key)
            return self.objects[key]

        def put_encrypted_blob(self, key, ciphertext):
            self.put_calls += 1
            self.objects[key] = ciphertext

        def get_inventory(self, prefixes):
            return {
                prefix: (
                    sum(1 for key in self.objects if key.startswith(prefix)),
                    sum(len(value) for key, value in self.objects.items() if key.startswith(prefix)),
                )
                for prefix in prefixes
            }

    object_store = ObjectStore()
    engine, factory = _db()
    checkpoints = SqlAlchemyLegacyGrantCopyCheckpointStore(factory)
    batch_id = str(uuid.uuid4())
    try:
        copied = copy_legacy_grant_objects(
            plan=plan,
            preflight=preflight,
            source_store=object_store,
            target_store=object_store,
            checkpoints=checkpoints,
            master_key=master_key,
            page_count_verifier=lambda _pdf: 1,
        )
        assert object_store.put_calls == 1
        assert object_store.objects[source_document["blob_key"]] == source.ciphertext
        bob = next(item for item in plan.allocations if item.legacy_grant_id == "grant-bob")
        bob_result = next(item for item in copied if item.legacy_grant_id == "grant-bob")
        assert bob_result.status == "copied_and_verified"
        assert bob.target_blob_key in object_store.objects

        # Create a conflicting prior archive row to force a failure after the
        # keeper update and clone insert have begun inside the same savepoint.
        with factory() as db:
            _seed_keeper(db, snapshot)
            db.add(LegacyGrantProvenance(
                legacy_grant_id=bob.legacy_grant_id,
                legacy_document_id=bob.legacy_document_id,
                target_document_id=bob.target_document_id,
                source_blob_key=bob.source_blob_key,
                target_blob_key=bob.target_blob_key,
                migration_batch_id=batch_id,
                source_revision="0005_device_access_expiry",
                source_schema_sha256="1" * 64,
                source_snapshot_sha256="2" * 64,
                mapping_plan_sha256="3" * 64,
                target_ciphertext_sha256="f" * 64,
                created_at=datetime(2026, 12, 22, tzinfo=timezone.utc),
                verified_at=datetime(2026, 12, 22, tzinfo=timezone.utc),
            ))
            db.commit()

        with factory() as db:
            with pytest.raises(LegacyGrantMigrationBatchError, match="complete legacy-grant SQL remapping"):
                _run(db, snapshot, plan, copied, batch_id)
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 1
            assert db.get(Document, "legacy-doc").recipient_label == "Alice"
            db.rollback()

        # Remove only the synthetic conflict, then resume the same mapping plan.
        # The verified object and immutable complete checkpoint are reused.
        with factory() as db:
            db.execute(
                sa.delete(LegacyGrantProvenance).where(
                    LegacyGrantProvenance.legacy_grant_id == bob.legacy_grant_id
                )
            )
            db.commit()

        resumed = copy_legacy_grant_objects(
            plan=plan,
            preflight=preflight,
            source_store=object_store,
            target_store=object_store,
            checkpoints=checkpoints,
            master_key=master_key,
            page_count_verifier=lambda _pdf: 1,
        )
        assert [item.status for item in resumed] == [
            "source_retained_and_verified",
            "already_verified",
        ]
        assert object_store.put_calls == 1
        assert object_store.objects[source_document["blob_key"]] == source.ciphertext
        assert bob.target_blob_key in object_store.objects

        with factory() as db:
            _run(db, snapshot, plan, resumed, batch_id)
            db.commit()
        with factory() as db:
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 2
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 2
    finally:
        engine.dispose()



def test_verified_batch_refuses_compensated_clone_checkpoint_without_sql_writes():
    snapshot = _snapshot()
    plan, results = _plan_and_results(snapshot)
    clone = next(item for item in plan.allocations if item.requires_reencryption)
    engine, factory = _db()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            _seed_complete_checkpoints(
                db,
                plan,
                results,
                status_overrides={clone.legacy_grant_id: "compensated"},
            )
            # The compensated marker and keeper Document represent committed
            # state from a previous object lifecycle operation.
            db.commit()
            with pytest.raises(
                LegacyGrantMigrationBatchError,
                match="durable complete checkpoint",
            ):
                _run(db, snapshot, plan, results, str(uuid.uuid4()))
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            assert db.scalar(
                sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))
            ) == 0
            db.rollback()
        with factory() as db:
            checkpoint = db.get(
                LegacyGrantCopyCheckpoint,
                _checkpoint_key(clone),
            )
            assert checkpoint is not None and checkpoint.status == "compensated"
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            assert db.scalar(
                sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))
            ) == 0
    finally:
        engine.dispose()


def test_shared_object_lifecycle_lock_uses_the_configured_ci_database():
    StorageQuotaLock.__table__.create(configured_engine, checkfirst=True)
    factory = sessionmaker(bind=configured_engine, expire_on_commit=False)
    try:
        with factory() as db:
            quota = db.get(StorageQuotaLock, 1)
            if quota is None:
                now = datetime.now(timezone.utc)
                db.add(StorageQuotaLock(
                    id=1,
                    managed_bytes=0,
                    last_reconciled_at=now,
                    updated_at=now,
                ))
                db.flush()

            lock_legacy_grant_object_lifecycle(db)
            assert db.in_transaction()
            assert db.get(StorageQuotaLock, 1) is not None
            # The caller controls the outer transaction; the helper must not
            # commit the shared lock or any caller-owned SQL changes.
            db.rollback()
    finally:
        configured_engine.dispose()
