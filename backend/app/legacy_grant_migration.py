"""Atomic orchestration of verified legacy-grant SQL remapping and provenance.

This is an isolated migration primitive. The caller must freshly read and lock
the source rows, complete quota preflight and encrypted-object read-back, and
supply verified copy results. The function re-materializes from that exact
snapshot, applies all target rows plus provenance inside one savepoint, and
never commits the caller's SQLAlchemy transaction.
"""
from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Any, Mapping
import uuid

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.legacy_grant_apply import (
    LegacyGrantApplyResult,
    apply_legacy_grant_target_rows,
)
from app.legacy_grant_copy import (
    LegacyGrantCopyResult,
    _checkpoint_key,
    _plan_fingerprint,
    lock_legacy_grant_object_lifecycle,
)
from app.legacy_grant_mapping import LegacyGrantMappingPlan
from app.legacy_grant_materializer import (
    LegacyGrantTargetRows,
    build_legacy_grant_target_rows,
)
from app.legacy_grant_provenance import (
    LegacyGrantProvenanceWriteResult,
    fingerprint_legacy_grant_mapping_plan,
    record_verified_legacy_grant_provenance,
)
from app.models import Document, LegacyGrantCopyCheckpoint


class LegacyGrantMigrationBatchError(RuntimeError):
    """Raised when an entire verified legacy-grant SQL migration batch cannot commit."""


@dataclass(frozen=True)
class LegacyGrantMigrationBatchResult:
    target_rows: LegacyGrantTargetRows
    applied_rows: LegacyGrantApplyResult
    provenance: LegacyGrantProvenanceWriteResult


def apply_verified_legacy_grant_migration_batch(
    db: Session,
    *,
    plan: LegacyGrantMappingPlan,
    current_source_rows: Mapping[str, Any],
    copy_results: tuple[LegacyGrantCopyResult, ...],
    migration_batch_id: str,
    source_revision: str,
    source_schema_sha256: str,
    verified_at: datetime | None = None,
) -> LegacyGrantMigrationBatchResult:
    """Apply Documents/dependent rows and archive their evidence atomically.

    The materializer revalidates that the current source snapshot still produces
    the exact reviewed plan. Every copied object must already have a successful
    authenticated read-back result. The mapping-plan and source-snapshot hashes
    are derived from those exact in-memory inputs.

    All writes occur in a single savepoint nested inside the caller's current
    transaction. If a target-row update, a provenance insert, an FK/check
    constraint, or an idempotency comparison fails, the entire SQL batch rolls
    back. The caller still owns the outer commit/rollback decision.

    This function does not perform object-storage I/O, quota preflight, SQL
    source extraction, production schema bridging, deployment, or commit.
    """
    if not isinstance(db, Session):
        raise LegacyGrantMigrationBatchError("A SQLAlchemy Session is required.")
    if not isinstance(plan, LegacyGrantMappingPlan):
        raise LegacyGrantMigrationBatchError("A reviewed LegacyGrantMappingPlan is required.")
    if not isinstance(copy_results, tuple):
        raise LegacyGrantMigrationBatchError("Complete typed verified copy results are required.")
    if not isinstance(migration_batch_id, str) or not migration_batch_id.strip():
        raise LegacyGrantMigrationBatchError("A migration batch UUID is required.")
    try:
        parsed_batch_id = str(uuid.UUID(migration_batch_id))
    except (ValueError, TypeError, AttributeError) as exc:
        raise LegacyGrantMigrationBatchError("migration_batch_id must be a UUID.") from exc
    if parsed_batch_id != migration_batch_id.lower():
        raise LegacyGrantMigrationBatchError("migration_batch_id must use canonical UUID formatting.")

    try:
        target_rows = build_legacy_grant_target_rows(
            plan=plan,
            source_rows=current_source_rows,
            copy_results=copy_results,
        )
    except Exception as exc:
        raise LegacyGrantMigrationBatchError(
            "The supplied source snapshot, mapping plan or verified copy evidence is incomplete or stale."
        ) from exc
    mapping_digest = fingerprint_legacy_grant_mapping_plan(plan)
    source_snapshot_digest = target_rows.source_snapshot_sha256

    # Object compensation and SQL materialization share this durable quota-row
    # lock. The lock stays held through the caller's outer transaction, so the
    # object cannot be deleted concurrently with its Document/provenance commit.
    try:
        lock_legacy_grant_object_lifecycle(db)
        results_by_grant = {item.legacy_grant_id: item for item in copy_results}
        if len(results_by_grant) != len(copy_results):
            raise LegacyGrantMigrationBatchError("Copy results contain duplicate legacy grant identities.")

        for allocation in plan.allocations:
            if not allocation.requires_reencryption:
                continue
            result = results_by_grant.get(allocation.legacy_grant_id)
            if result is None:
                raise LegacyGrantMigrationBatchError(
                    "A cloned grant is missing its authenticated object-copy result."
                )
            checkpoint = db.scalar(
                select(LegacyGrantCopyCheckpoint)
                .where(LegacyGrantCopyCheckpoint.checkpoint_key == _checkpoint_key(allocation))
                .with_for_update()
                .execution_options(populate_existing=True)
            )
            expected_identity = {
                "legacy_document_id": allocation.legacy_document_id,
                "legacy_grant_id": allocation.legacy_grant_id,
                "target_document_id": allocation.target_document_id,
                "source_blob_key": allocation.source_blob_key,
                "target_blob_key": allocation.target_blob_key,
                "plan_fingerprint": _plan_fingerprint(allocation),
            }
            if checkpoint is None or checkpoint.status != "complete":
                raise LegacyGrantMigrationBatchError(
                    "A cloned grant must have a durable complete checkpoint before SQL materialization."
                )
            if any(getattr(checkpoint, field) != value for field, value in expected_identity.items()):
                raise LegacyGrantMigrationBatchError(
                    "The durable complete checkpoint does not match the reviewed mapping allocation."
                )
            if (
                checkpoint.target_ciphertext_sha256 != result.target_ciphertext_sha256
                or checkpoint.target_wrapped_dek_b64 != result.target_wrapped_dek_b64
                or checkpoint.target_dek_nonce_b64 != result.target_dek_nonce_b64
                or checkpoint.target_pdf_nonce_b64 != result.target_pdf_nonce_b64
            ):
                raise LegacyGrantMigrationBatchError(
                    "The authenticated copy result does not match the immutable durable checkpoint."
                )
    except LegacyGrantMigrationBatchError:
        raise
    except Exception as exc:
        raise LegacyGrantMigrationBatchError(
            "The shared object lifecycle lock or durable copy-checkpoint validation failed."
        ) from exc

    try:
        with db.begin_nested():
            applied = apply_legacy_grant_target_rows(
                db,
                current_source_rows=current_source_rows,
                target_rows=target_rows,
            )
            archived = record_verified_legacy_grant_provenance(
                db,
                plan=plan,
                copy_results=copy_results,
                migration_batch_id=parsed_batch_id,
                source_revision=source_revision,
                source_schema_sha256=source_schema_sha256,
                source_snapshot_sha256=source_snapshot_digest,
                mapping_plan_sha256=mapping_digest,
                verified_at=verified_at,
            )
            db.flush()
    except Exception as exc:
        raise LegacyGrantMigrationBatchError(
            "The complete legacy-grant SQL remapping and provenance batch was rolled back."
        ) from exc

    return LegacyGrantMigrationBatchResult(
        target_rows=target_rows,
        applied_rows=applied,
        provenance=archived,
    )
