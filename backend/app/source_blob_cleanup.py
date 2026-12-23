"""Durable, exact-key cleanup for source PDF objects orphaned by failed SQL commits."""

from collections.abc import Mapping
from datetime import datetime, timedelta, timezone
import re

from sqlalchemy import select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.models import Document, SourceBlobCleanup, StorageQuotaLock

_SOURCE_BLOB_KEY_RE = re.compile(
    r"^documents/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})[.]enc$"
)
UPLOAD_INTENT_LEASE = timedelta(minutes=15)
CLEANUP_BATCH_LIMIT = 25

STORAGE_INVENTORY_REFRESH_INTERVAL = timedelta(seconds=60)
MAX_MANAGED_STORAGE_BYTES = 4_000_000_000


class StorageQuotaExceeded(RuntimeError):
    """A managed-object write would exceed the configured zero-spend storage cap."""


class StorageQuotaUnavailable(RuntimeError):
    """The live managed-object inventory could not be measured safely."""



def _measure_managed_storage_inventory(inventory: Mapping[str, tuple[int, int]]) -> int:
    """Validate the complete managed-prefix inventory before trusting quota totals."""
    required_prefixes = {"documents/", "prepared-pages/"}
    if not isinstance(inventory, Mapping) or set(inventory.keys()) != required_prefixes:
        raise ValueError("Object inventory must contain exactly the managed storage prefixes.")

    total_bytes = 0
    for prefix in sorted(required_prefixes):
        measurement = inventory[prefix]
        if not isinstance(measurement, tuple) or len(measurement) != 2:
            raise ValueError(f"Object inventory measurement for {prefix} must be an (object_count, stored_bytes) tuple.")
        object_count, stored_bytes = measurement
        if (
            isinstance(object_count, bool)
            or not isinstance(object_count, int)
            or object_count < 0
            or isinstance(stored_bytes, bool)
            or not isinstance(stored_bytes, int)
            or stored_bytes < 0
        ):
            raise ValueError(f"Object inventory measurement for {prefix} contains an invalid count or byte total.")
        total_bytes += stored_bytes
    return total_bytes


def lock_storage_capacity(
    db: Session,
    store,
    additional_bytes: int,
    max_managed_bytes: int,
    *,
    now: datetime | None = None,
) -> StorageQuotaLock:
    """Lock quota writers, refresh inventory when stale, and reject over-cap writes.

    Callers must keep this SQL transaction open through object write and metadata
    commit. The singleton row serializes source-PDF uploads and prepared-page writes
    across server workers; only managed prefixes count toward the 4 GB application
    cap, deliberately leaving provider quota headroom.
    """
    if (
        isinstance(additional_bytes, bool)
        or not isinstance(additional_bytes, int)
        or additional_bytes < 0
    ):
        raise ValueError("Storage quota reservation must be a non-negative integer.")
    if (
        isinstance(max_managed_bytes, bool)
        or not isinstance(max_managed_bytes, int)
        or not 1 <= max_managed_bytes <= MAX_MANAGED_STORAGE_BYTES
    ):
        raise ValueError(
            "Managed storage cap must be a positive integer no greater than 4,000,000,000 bytes."
        )
    current = now or datetime.now(timezone.utc)
    quota_lock = db.scalar(
        select(StorageQuotaLock)
        .where(StorageQuotaLock.id == 1)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if quota_lock is None:
        candidate = StorageQuotaLock(
            id=1,
            managed_bytes=0,
            last_reconciled_at=None,
            updated_at=current,
        )
        # SELECT FOR UPDATE cannot lock a row that does not exist. PostgreSQL
        # therefore needs a savepoint around first-row insertion so a concurrent
        # unique-key loser can recover and re-read the winning singleton.
        # SQLite's legacy transaction mode may release a SAVEPOINT before an outer
        # BEGIN exists, making it survive caller rollback. Keep the insert in the
        # caller transaction on SQLite so malformed inventory still rolls back
        # the new singleton row exactly as a normal transaction requires.
        if db.get_bind().dialect.name == "sqlite":
            db.add(candidate)
            db.flush()
            quota_lock = candidate
        else:
            try:
                with db.begin_nested():
                    db.add(candidate)
                    db.flush()
                quota_lock = candidate
            except IntegrityError:
                quota_lock = db.scalar(
                    select(StorageQuotaLock)
                    .where(StorageQuotaLock.id == 1)
                    .with_for_update()
                    .execution_options(populate_existing=True)
                )
                if quota_lock is None:
                    raise

    last_reconciled = quota_lock.last_reconciled_at
    if last_reconciled is not None and last_reconciled.tzinfo is None:
        last_reconciled = last_reconciled.replace(tzinfo=timezone.utc)
    refresh_required = (
        last_reconciled is None
        or current - last_reconciled >= STORAGE_INVENTORY_REFRESH_INTERVAL
    )
    if refresh_required:
        try:
            inventory = store.get_inventory(("documents/", "prepared-pages/"))
            measured_bytes = _measure_managed_storage_inventory(inventory)
        except Exception as exc:
            raise StorageQuotaUnavailable("Managed object storage usage could not be measured.") from exc
        quota_lock.managed_bytes = measured_bytes
        quota_lock.last_reconciled_at = current

    if quota_lock.managed_bytes + additional_bytes > max_managed_bytes:
        raise StorageQuotaExceeded("Managed object storage has reached its configured limit.")

    quota_lock.updated_at = current
    return quota_lock


def record_managed_storage_write(quota_lock: StorageQuotaLock, stored_bytes: int) -> None:
    """Update the locked counter in the same transaction as the object metadata row."""
    if isinstance(stored_bytes, bool) or not isinstance(stored_bytes, int) or stored_bytes < 0:
        raise ValueError("Stored byte count must be a non-negative integer.")
    quota_lock.managed_bytes += stored_bytes
    quota_lock.updated_at = datetime.now(timezone.utc)


def invalidate_storage_inventory(db: Session) -> None:
    """Force the next writer to reconcile after an exact object deletion.

    Call inside the same SQL transaction that removes the matching cleanup
    marker/metadata row. This prevents stale cached usage from blocking freed
    capacity after a successful object-store delete.
    """
    now = datetime.now(timezone.utc)
    quota_lock = db.scalar(
        select(StorageQuotaLock)
        .where(StorageQuotaLock.id == 1)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if quota_lock is None:
        quota_lock = StorageQuotaLock(
            id=1,
            managed_bytes=0,
            last_reconciled_at=None,
            updated_at=now,
        )
        db.add(quota_lock)
    else:
        quota_lock.last_reconciled_at = None
        quota_lock.updated_at = now


def is_managed_source_blob_key(blob_key: str) -> bool:
    """Only generated source-PDF UUID keys may ever be deleted by this worker."""
    return _SOURCE_BLOB_KEY_RE.fullmatch(blob_key) is not None


def reserve_source_blob_cleanup_intent(db: Session, blob_key: str) -> SourceBlobCleanup:
    if not is_managed_source_blob_key(blob_key):
        raise ValueError("Refusing to reserve a non-managed source object key.")
    now = datetime.now(timezone.utc)
    intent = SourceBlobCleanup(
        blob_key=blob_key,
        attempt_count=0,
        cleanup_after=now + UPLOAD_INTENT_LEASE,
        last_error_code=None,
        created_at=now,
        updated_at=now,
    )
    db.add(intent)
    db.commit()
    # Keep an explicit row lock from object upload through the document commit.
    # Cleanup workers use SKIP LOCKED; a slow active upload therefore cannot be
    # mistaken for an orphan even if its lease timestamp elapses.
    locked = db.scalar(
        select(SourceBlobCleanup)
        .where(SourceBlobCleanup.id == intent.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if locked is None:
        raise RuntimeError("Source object cleanup reservation disappeared.")
    return locked


def schedule_source_blob_cleanup(db: Session, blob_key: str, error_code: str) -> None:
    """Make an existing reservation immediately eligible after an upload failure."""
    db.rollback()
    intent = db.scalar(
        select(SourceBlobCleanup)
        .where(SourceBlobCleanup.blob_key == blob_key)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if intent is None:
        return
    intent.cleanup_after = datetime.now(timezone.utc)
    intent.last_error_code = error_code[:48]
    intent.updated_at = datetime.now(timezone.utc)
    db.commit()


def process_source_blob_cleanup(
    db: Session,
    store,
    *,
    limit: int = CLEANUP_BATCH_LIMIT,
    now: datetime | None = None,
) -> dict[str, int]:
    """Delete only expired, unreferenced, validated source-PDF keys.

    A live document reference always wins over a cleanup record. Storage errors
    retain the exact key with bounded exponential retry; provider error details
    are never copied into the database or returned to the caller.
    """
    if (
        isinstance(limit, bool)
        or not isinstance(limit, int)
        or not 1 <= limit <= CLEANUP_BATCH_LIMIT
    ):
        raise ValueError(f"Cleanup batch limit must be an integer between 1 and {CLEANUP_BATCH_LIMIT}.")

    current = now or datetime.now(timezone.utc)
    candidates = db.scalars(
        select(SourceBlobCleanup)
        .where(SourceBlobCleanup.cleanup_after <= current)
        .order_by(SourceBlobCleanup.created_at.asc())
        .limit(limit)
        .with_for_update(skip_locked=True)
    ).all()

    deleted = 0
    preserved = 0
    retry_pending = 0
    blocked = 0
    deleted_any = False

    for intent in candidates:
        if not is_managed_source_blob_key(intent.blob_key):
            intent.last_error_code = "INVALID_MANAGED_KEY"
            intent.cleanup_after = current + timedelta(hours=1)
            intent.updated_at = current
            blocked += 1
            continue

        referenced_document = db.scalar(
            select(Document.id)
            .where(Document.blob_key == intent.blob_key)
            .limit(1)
        )
        if referenced_document is not None:
            db.delete(intent)
            preserved += 1
            continue

        try:
            # Idempotent S3-compatible delete of this one previously reserved key.
            store.delete_encrypted_blob(intent.blob_key)
        except Exception:
            intent.attempt_count += 1
            delay_seconds = min(3600, 30 * (2 ** min(intent.attempt_count - 1, 7)))
            intent.cleanup_after = current + timedelta(seconds=delay_seconds)
            intent.last_error_code = "OBJECT_DELETE_FAILED"
            intent.updated_at = current
            retry_pending += 1
        else:
            db.delete(intent)
            deleted += 1
            deleted_any = True

    # A failed object deletion may leave an orphan that was not included in
    # the rolled-back writer counter. Force the next writer to measure the
    # provider inventory even when cleanup itself must be retried.
    if deleted_any or retry_pending > 0:
        invalidate_storage_inventory(db)
    db.commit()
    return {
        "checked": len(candidates),
        "deleted": deleted,
        "preserved": preserved,
        "retry_pending": retry_pending,
        "blocked": blocked,
    }
