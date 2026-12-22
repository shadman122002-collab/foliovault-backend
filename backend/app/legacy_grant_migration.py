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

from sqlalchemy import update
from sqlalchemy.orm import Session

from app.legacy_grant_apply import (
    LegacyGrantApplyResult,
    apply_legacy_grant_target_rows,
)
from app.legacy_grant_copy import LegacyGrantCopyResult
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
from app.models import Document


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

    if db.get_bind().dialect.name == "sqlite":
        # Python sqlite3 legacy transaction mode needs a DML statement before
        # SAVEPOINT so releasing the outer savepoint cannot silently commit.
        db.execute(
            update(Document)
            .where(Document.id == "__folio_legacy_grant_batch_begin__")
            .values(title=Document.title)
        )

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
