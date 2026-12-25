from __future__ import annotations

from datetime import datetime, timezone
import hashlib
from uuid import uuid4

import pytest
from sqlalchemy import select, create_engine
from sqlalchemy.orm import sessionmaker

from app.crypto import encrypt_pdf_envelope
from app.database import Base
from app.legacy_grant_copy import (
    LegacyGrantCopyError,
    SqlAlchemyLegacyGrantCopyCheckpointStore,
    compensate_uncommitted_legacy_grant_objects,
    copy_legacy_grant_objects,
)
from app.legacy_grant_mapping import (
    GrantDocumentAllocation,
    LegacyGrantMappingPlan,
    build_legacy_grant_storage_preflight,
)
from app.models import (
    Document,
    LegacyGrantCopyCheckpoint,
    StorageQuotaLock,
)


class MemoryEncryptedObjectStore:
    def __init__(self, objects=None, *, fail_delete_once_for=None):
        self.objects = dict(objects or {})
        self.fail_delete_once_for = fail_delete_once_for
        self.failed_delete = False

    def get_encrypted_blob(self, blob_key):
        try:
            return self.objects[blob_key]
        except KeyError as exc:
            raise FileNotFoundError(blob_key) from exc

    def put_encrypted_blob(self, blob_key, ciphertext):
        if blob_key in self.objects:
            raise RuntimeError("Refusing to overwrite an existing test object.")
        self.objects[blob_key] = ciphertext

    def delete_encrypted_blob(self, blob_key):
        if blob_key == self.fail_delete_once_for and not self.failed_delete:
            self.failed_delete = True
            raise OSError("Injected one-time object-store delete failure.")
        self.objects.pop(blob_key, None)

    def get_inventory(self, prefixes):
        return {
            prefix: (
                sum(1 for key in self.objects if key.startswith(prefix)),
                sum(len(value) for key, value in self.objects.items() if key.startswith(prefix)),
            )
            for prefix in prefixes
        }


def _fixture(tmp_path, *, fail_delete_once_for=None):
    master_key = b"F" * 32
    plaintexts = (
        b"%PDF-1.7\nFolioVault compensation fixture one\n",
        b"%PDF-1.7\nFolioVault compensation fixture two\n",
    )
    now = datetime(2026, 12, 23, tzinfo=timezone.utc)
    allocations = []
    source_objects = {}
    for index, plaintext in enumerate(plaintexts, start=1):
        legacy_document_id = str(uuid4())
        legacy_grant_id = str(uuid4())
        target_document_id = str(uuid4())
        source_blob_key = f"documents/legacy-{index}.enc"
        target_blob_key = f"documents/target-{index}.enc"
        envelope = encrypt_pdf_envelope(plaintext, master_key, legacy_document_id)
        source_objects[source_blob_key] = envelope.ciphertext
        allocations.append(GrantDocumentAllocation(
            legacy_document_id=legacy_document_id,
            legacy_grant_id=legacy_grant_id,
            target_document_id=target_document_id,
            source_blob_key=source_blob_key,
            target_blob_key=target_blob_key,
            recipient_label=f"Recipient {index}",
            document_title=f"document-{index}.pdf",
            owner_note="",
            file_size_bytes=len(plaintext),
            page_count=1,
            plaintext_sha256=envelope.plaintext_sha256,
            wrapped_dek_b64=envelope.wrapped_dek_b64,
            dek_nonce_b64=envelope.dek_nonce_b64,
            pdf_nonce_b64=envelope.pdf_nonce_b64,
            document_is_enabled=True,
            document_created_at=now,
            grant_is_revoked=False,
            grant_revoked_at=None,
            grant_created_at=now,
            requires_reencryption=True,
        ))

    plan = LegacyGrantMappingPlan(
        allocations=tuple(allocations),
        activation_code_targets={},
        activation_code_consumed_targets={},
        activation_code_invalidated_targets={},
        device_binding_targets={},
        device_binding_revoked_targets={},
        device_binding_revoked_at_targets={},
        challenge_targets={},
        conversation_device_targets={},
        moderation_device_targets={},
        renewal_document_targets={},
        message_request_device_targets={},
        message_request_conversation_targets={},
        chat_message_conversation_targets={},
        chat_report_conversation_targets={},
        preserved_nonce_device_ids=(),
        access_event_targets={},
    )
    source_sizes = {key: len(value) for key, value in source_objects.items()}
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes=source_sizes,
        current_managed_bytes=sum(source_sizes.values()),
        max_managed_bytes=4_000_000_000,
    )

    engine = create_engine(f"sqlite:///{tmp_path / 'legacy-copy-compensation.db'}")
    Base.metadata.create_all(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    now = datetime.now(timezone.utc)
    with factory() as db:
        db.add(StorageQuotaLock(
            id=1,
            managed_bytes=sum(source_sizes.values()),
            last_reconciled_at=now,
            updated_at=now,
        ))
        db.commit()

    source_store = MemoryEncryptedObjectStore(source_objects)
    target_store = MemoryEncryptedObjectStore(
        fail_delete_once_for=fail_delete_once_for
    )
    checkpoints = SqlAlchemyLegacyGrantCopyCheckpointStore(factory, lease_seconds=60)
    copy_results = copy_legacy_grant_objects(
        plan=plan,
        preflight=preflight,
        source_store=source_store,
        target_store=target_store,
        checkpoints=checkpoints,
        master_key=master_key,
        page_count_verifier=lambda _pdf: 1,
    )
    assert all(result.status == "copied_and_verified" for result in copy_results)
    return (
        engine, factory, plan, preflight, copy_results, source_store, target_store,
        checkpoints, master_key,
    )


def _checkpoint_key(allocation):
    identity = (
        f"foliovault:legacy-grant-copy:v1:{allocation.legacy_grant_id}:"
        f"{allocation.target_document_id}"
    )
    return hashlib.sha256(identity.encode("utf-8")).hexdigest()


def test_sqlite_compensation_resumes_a_partially_deleted_batch(tmp_path):
    (
        engine, factory, plan, preflight, copy_results, source_store, target_store,
        checkpoints, master_key,
    ) = _fixture(tmp_path)
    first, second = plan.allocations
    target_store.fail_delete_once_for = second.target_blob_key
    page_count_verifier = lambda _pdf: 1

    try:
        with factory() as db:
            with pytest.raises(OSError, match="Injected one-time"):
                compensate_uncommitted_legacy_grant_objects(
                    db=db,
                    plan=plan,
                    preflight=preflight,
                    copy_results=copy_results,
                    source_store=source_store,
                    target_store=target_store,
                    checkpoints=checkpoints,
                    master_key=master_key,
                    page_count_verifier=page_count_verifier,
                )

        assert first.target_blob_key not in target_store.objects
        assert second.target_blob_key in target_store.objects
        with factory() as db:
            first_checkpoint = db.get(LegacyGrantCopyCheckpoint, _checkpoint_key(first))
            second_checkpoint = db.get(LegacyGrantCopyCheckpoint, _checkpoint_key(second))
            assert first_checkpoint.status == "compensated"
            assert second_checkpoint.status == "complete"

        with factory() as db:
            result = compensate_uncommitted_legacy_grant_objects(
                db=db,
                plan=plan,
                preflight=preflight,
                copy_results=copy_results,
                source_store=source_store,
                target_store=target_store,
                checkpoints=checkpoints,
                master_key=master_key,
                page_count_verifier=page_count_verifier,
            )

        assert result.deleted_object_keys == (second.target_blob_key,)
        assert result.already_absent_object_keys == (first.target_blob_key,)
        assert result.skipped_preexisting_object_keys == ()
        assert first.target_blob_key not in target_store.objects
        assert second.target_blob_key not in target_store.objects
        assert all(key in source_store.objects for key in preflight.source_blob_keys)
        with factory() as db:
            statuses = db.scalars(select(LegacyGrantCopyCheckpoint.status)).all()
            assert statuses.count("compensated") == 2
    finally:
        engine.dispose()


def test_compensation_includes_completed_clones_resumed_from_durable_checkpoints(tmp_path):
    (
        engine, factory, plan, preflight, first_copy_results, source_store, target_store,
        checkpoints, master_key,
    ) = _fixture(tmp_path)

    try:
        # Simulate a new worker resuming the same batch after its first worker
        # completed the object PUTs but stopped before SQL materialization.
        resumed_results = copy_legacy_grant_objects(
            plan=plan,
            preflight=preflight,
            source_store=source_store,
            target_store=target_store,
            checkpoints=checkpoints,
            master_key=master_key,
            page_count_verifier=lambda _pdf: 1,
        )
        assert all(item.status == "already_verified" for item in resumed_results)
        assert all(item.target_blob_key in target_store.objects for item in resumed_results)

        with factory() as db:
            result = compensate_uncommitted_legacy_grant_objects(
                db=db,
                plan=plan,
                preflight=preflight,
                copy_results=resumed_results,
                source_store=source_store,
                target_store=target_store,
                checkpoints=checkpoints,
                master_key=master_key,
                page_count_verifier=lambda _pdf: 1,
            )

        assert set(result.deleted_object_keys) == {
            item.target_blob_key for item in plan.allocations
        }
        assert result.already_absent_object_keys == ()
        assert result.skipped_preexisting_object_keys == ()
        assert all(item.target_blob_key not in target_store.objects for item in plan.allocations)
        assert all(key in source_store.objects for key in preflight.source_blob_keys)
        with factory() as db:
            statuses = db.scalars(select(LegacyGrantCopyCheckpoint.status)).all()
            assert statuses.count("compensated") == len(plan.allocations)
    finally:
        engine.dispose()


def test_compensation_refuses_a_target_referenced_by_a_document(tmp_path):
    (
        engine, factory, plan, preflight, copy_results, source_store, target_store,
        checkpoints, master_key,
    ) = _fixture(tmp_path)
    allocation = plan.allocations[0]
    result = next(item for item in copy_results if item.legacy_grant_id == allocation.legacy_grant_id)
    now = datetime.now(timezone.utc)

    try:
        with factory() as db:
            db.add(Document(
                id=allocation.target_document_id,
                folder_id=None,
                title=allocation.document_title,
                recipient_label=allocation.recipient_label,
                owner_note=allocation.owner_note,
                blob_key=allocation.target_blob_key,
                wrapped_dek_b64=result.target_wrapped_dek_b64,
                dek_nonce_b64=result.target_dek_nonce_b64,
                pdf_nonce_b64=result.target_pdf_nonce_b64,
                file_size_bytes=allocation.file_size_bytes,
                page_count=allocation.page_count,
                plaintext_sha256=allocation.plaintext_sha256,
                is_enabled=True,
                is_recipient_banned=False,
                created_at=now,
            ))
            db.commit()

        with factory() as db:
            with pytest.raises(LegacyGrantCopyError, match="committed Document or provenance row"):
                compensate_uncommitted_legacy_grant_objects(
                    db=db,
                    plan=plan,
                    preflight=preflight,
                    copy_results=copy_results,
                    source_store=source_store,
                    target_store=target_store,
                    checkpoints=checkpoints,
                    master_key=master_key,
                    page_count_verifier=lambda _pdf: 1,
                )

        assert allocation.target_blob_key in target_store.objects
        with factory() as db:
            checkpoint = db.get(LegacyGrantCopyCheckpoint, _checkpoint_key(allocation))
            assert checkpoint.status == "complete"
    finally:
        engine.dispose()
