"""Idempotent provenance recording for a fully verified legacy-grant copy batch.

This module writes only the provenance archive rows. It does not mutate source
or target Documents, activation/device/chat rows, migration versions, or object
storage. The caller must have completed the complete copy/read-back verification
phase and pass the exact ciphertext digests returned by that verification.
"""
from __future__ import annotations

from dataclasses import dataclass, fields, is_dataclass
from datetime import date, datetime, timezone
import hashlib
import json
import re
from typing import Any, Mapping
import uuid

from sqlalchemy import select, update
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.dialects.sqlite import insert as sqlite_insert
from sqlalchemy.orm import Session

from app.legacy_grant_copy import LegacyGrantCopyResult
from app.legacy_grant_mapping import LegacyGrantMappingPlan


_SHA256_RE = re.compile(r"[0-9a-f]{64}")
_ALLOWED_CLONE_RESULTS = {"copied_and_verified", "resumed_and_verified", "already_verified"}


class LegacyGrantProvenanceError(ValueError):
    """Raised when the complete verified migration evidence is incomplete or inconsistent."""


class LegacyGrantProvenanceConflict(RuntimeError):
    """Raised when a previously archived grant identity is reused for different evidence."""


@dataclass(frozen=True)
class LegacyGrantProvenanceWriteResult:
    inserted_count: int
    already_present_count: int


def _canonical_plan_value(value: Any) -> Any:
    if is_dataclass(value):
        return {item.name: _canonical_plan_value(getattr(value, item.name)) for item in fields(value)}
    if isinstance(value, Mapping):
        if any(not isinstance(key, str) for key in value):
            raise LegacyGrantProvenanceError("Mapping-plan fingerprint contains a non-string mapping key.")
        return {key: _canonical_plan_value(value[key]) for key in sorted(value)}
    if isinstance(value, (tuple, list)):
        return [_canonical_plan_value(item) for item in value]
    if isinstance(value, datetime):
        return {"__datetime__": value.isoformat()}
    if isinstance(value, date):
        return {"__date__": value.isoformat()}
    if value is None or type(value) in (str, int, bool):
        return value
    raise LegacyGrantProvenanceError(
        f"Mapping-plan fingerprint cannot encode value type {type(value).__name__}."
    )


def fingerprint_legacy_grant_mapping_plan(plan: LegacyGrantMappingPlan) -> str:
    """Return a stable SHA-256 over every allocation and relationship mapping."""
    if not isinstance(plan, LegacyGrantMappingPlan):
        raise LegacyGrantProvenanceError("A validated legacy grant mapping plan is required.")
    payload = _canonical_plan_value(plan)
    encoded = json.dumps(payload, sort_keys=True, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    return hashlib.sha256(encoded).hexdigest()


def _require_sha256(value: Any, field: str) -> str:
    if not isinstance(value, str) or _SHA256_RE.fullmatch(value) is None:
        raise LegacyGrantProvenanceError(f"{field} must be a lowercase 64-character SHA-256 digest.")
    return value


def _require_uuid(value: Any, field: str) -> str:
    if not isinstance(value, str) or value != value.strip():
        raise LegacyGrantProvenanceError(f"{field} must be a UUID string.")
    try:
        parsed = uuid.UUID(value)
    except (ValueError, AttributeError, TypeError) as exc:
        raise LegacyGrantProvenanceError(f"{field} must be a UUID string.") from exc
    canonical = str(parsed)
    if canonical != value.lower():
        raise LegacyGrantProvenanceError(f"{field} must use canonical UUID formatting.")
    return canonical


def _require_nonempty_text(value: Any, field: str, maximum: int) -> str:
    if not isinstance(value, str) or not value or value != value.strip() or len(value) > maximum:
        raise LegacyGrantProvenanceError(f"{field} is missing or outside its database size limit.")
    return value


def record_verified_legacy_grant_provenance(
    db: Session,
    *,
    plan: LegacyGrantMappingPlan,
    copy_results: tuple[LegacyGrantCopyResult, ...],
    migration_batch_id: str,
    source_revision: str,
    source_schema_sha256: str,
    source_snapshot_sha256: str,
    mapping_plan_sha256: str,
    verified_at: datetime | None = None,
) -> LegacyGrantProvenanceWriteResult:
    """Persist one complete, already-verified grant-to-document mapping batch.

    No transaction is committed here. Callers must include this function in the
    same SQL transaction as the target-row remapping and commit only after all
    destination rows, reference checks and archive inserts have succeeded.

    The input result set must match every allocation in the plan exactly, and
    each typed result carries the checksum produced by authenticated read-back.
    A missing, duplicated, unexpected, or failed result aborts before the first
    INSERT. Re-running an identical batch is safe; reusing a
    legacy grant ID with different provenance evidence is a hard conflict.
    """
    from app.models import LegacyGrantProvenance

    if not isinstance(db, Session):
        raise LegacyGrantProvenanceError("A SQLAlchemy Session is required.")
    if not isinstance(plan, LegacyGrantMappingPlan):
        raise LegacyGrantProvenanceError("A validated legacy grant mapping plan is required.")
    if not isinstance(copy_results, tuple):
        raise LegacyGrantProvenanceError("Copy results must be the complete ordered result tuple.")
    batch_id = _require_uuid(migration_batch_id, "migration_batch_id")
    revision = _require_nonempty_text(source_revision, "source_revision", 128)
    source_schema_digest = _require_sha256(source_schema_sha256, "source_schema_sha256")
    source_snapshot_digest = _require_sha256(source_snapshot_sha256, "source_snapshot_sha256")
    plan_digest = _require_sha256(mapping_plan_sha256, "mapping_plan_sha256")
    if plan_digest != fingerprint_legacy_grant_mapping_plan(plan):
        raise LegacyGrantProvenanceError("mapping_plan_sha256 does not match the deterministic mapping plan.")

    timestamp = verified_at or datetime.now(timezone.utc)
    if not isinstance(timestamp, datetime) or timestamp.tzinfo is None or timestamp.utcoffset() is None:
        raise LegacyGrantProvenanceError("verified_at must be a timezone-aware datetime.")
    timestamp = timestamp.astimezone(timezone.utc)

    allocations = {item.legacy_grant_id: item for item in plan.allocations}
    if not allocations or len(allocations) != len(plan.allocations):
        raise LegacyGrantProvenanceError("The plan has no allocations or contains duplicate legacy grant IDs.")

    results_by_grant: dict[str, LegacyGrantCopyResult] = {}
    for result in copy_results:
        if not isinstance(result, LegacyGrantCopyResult):
            raise LegacyGrantProvenanceError("Every copy result must use the typed legacy-copy result contract.")
        if result.legacy_grant_id in results_by_grant:
            raise LegacyGrantProvenanceError("The copy result set contains a duplicate legacy grant ID.")
        results_by_grant[result.legacy_grant_id] = result

    expected_grants = set(allocations)
    if set(results_by_grant) != expected_grants:
        raise LegacyGrantProvenanceError("The copy result set does not exactly cover the complete mapping plan.")
    archive_rows: list[dict[str, Any]] = []
    for grant_id in sorted(expected_grants):
        allocation = allocations[grant_id]
        result = results_by_grant[grant_id]
        if (
            result.target_document_id != allocation.target_document_id
            or result.target_blob_key != allocation.target_blob_key
        ):
            raise LegacyGrantProvenanceError("A verified copy result does not match its deterministic grant allocation.")

        if allocation.requires_reencryption:
            if result.status not in _ALLOWED_CLONE_RESULTS:
                raise LegacyGrantProvenanceError("A cloned grant does not have a successful verified-copy result.")
        elif result.status != "source_retained_and_verified":
            raise LegacyGrantProvenanceError("A retained source grant does not have a successful source-verification result.")

        target_digest = _require_sha256(
            result.target_ciphertext_sha256,
            f"target ciphertext SHA-256 for legacy grant {grant_id}",
        )
        archive_rows.append({
            "legacy_grant_id": allocation.legacy_grant_id,
            "legacy_document_id": allocation.legacy_document_id,
            "target_document_id": allocation.target_document_id,
            "source_blob_key": allocation.source_blob_key,
            "target_blob_key": allocation.target_blob_key,
            "migration_batch_id": batch_id,
            "source_revision": revision,
            "source_schema_sha256": source_schema_digest,
            "source_snapshot_sha256": source_snapshot_digest,
            "mapping_plan_sha256": plan_digest,
            "target_ciphertext_sha256": target_digest,
            "created_at": timestamp,
            "verified_at": timestamp,
        })

    dialect = db.get_bind().dialect.name
    if dialect == "postgresql":
        insert_factory = pg_insert
    elif dialect == "sqlite":
        insert_factory = sqlite_insert
    else:
        raise LegacyGrantProvenanceError("Provenance archive writes support PostgreSQL and SQLite only.")

    inserted = 0
    already_present = 0
    compare_fields = (
        "legacy_document_id",
        "target_document_id",
        "source_blob_key",
        "target_blob_key",
        "migration_batch_id",
        "source_revision",
        "source_schema_sha256",
        "source_snapshot_sha256",
        "mapping_plan_sha256",
        "target_ciphertext_sha256",
    )

    # Python's sqlite3 legacy transaction mode does not emit BEGIN for a
    # SELECT. A SAVEPOINT opened before any DML can therefore become the
    # outermost transaction, and releasing it commits rows independently of a
    # later Session.rollback(). Force a harmless zero-row DML first so the
    # savepoint is nested in the caller's real SQLite transaction.
    if dialect == "sqlite":
        db.execute(
            update(LegacyGrantProvenance)
            .where(LegacyGrantProvenance.legacy_grant_id == "__no_matching_legacy_grant__")
            .values(created_at=LegacyGrantProvenance.created_at)
        )

    # Keep this archive batch atomic even when a later grant conflicts with an
    # existing provenance row. The caller's outer migration transaction remains
    # open and is responsible for committing/rolling back the target row set.
    with db.begin_nested():
        for values in archive_rows:
            statement = (
                insert_factory(LegacyGrantProvenance)
                .values(**values)
                .on_conflict_do_nothing(index_elements=[LegacyGrantProvenance.legacy_grant_id])
                .returning(LegacyGrantProvenance.legacy_grant_id)
            )
            created_id = db.execute(statement).scalar_one_or_none()
            if created_id is not None:
                inserted += 1
                continue

            existing = db.execute(
                select(LegacyGrantProvenance)
                .where(LegacyGrantProvenance.legacy_grant_id == values["legacy_grant_id"])
                .execution_options(populate_existing=True)
            ).scalar_one_or_none()
            if existing is None:
                raise LegacyGrantProvenanceConflict("A provenance insert conflicted but its existing archive row is missing.")
            if any(getattr(existing, field) != values[field] for field in compare_fields):
                raise LegacyGrantProvenanceConflict(
                    "A legacy grant already has a different provenance mapping or verification digest."
                )
            already_present += 1

        db.flush()
    return LegacyGrantProvenanceWriteResult(
        inserted_count=inserted,
        already_present_count=already_present,
    )
