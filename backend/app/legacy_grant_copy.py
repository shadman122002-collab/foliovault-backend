"""Bounded, checkpointed encrypted-object copying for legacy grant rehearsal.

This module deliberately does not touch SQL or perform a schema migration. A
caller must supply a durable checkpoint implementation with an atomic per-key
lease and a sanitized source/target object store. Production use is forbidden
until SQL row copying, PDF-worker isolation, restore procedure and a complete
independent rehearsal are reviewed and authorized.
"""
from __future__ import annotations

from dataclasses import dataclass
import asyncio
import base64
import binascii
from datetime import datetime, timedelta, timezone
import hashlib
import hmac
import json
import re
from typing import Any, Callable, Mapping, Protocol
from uuid import uuid4

from sqlalchemy import or_, select, text, update
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.dialects.sqlite import insert as sqlite_insert

from app.crypto import decrypt_pdf_envelope, encrypt_pdf_envelope
from app.legacy_grant_mapping import (
    GrantDocumentAllocation,
    LegacyGrantMappingPlan,
    LegacyGrantStoragePreflight,
)

MAX_LEGACY_PDF_BYTES = 20_971_520
MAX_LEGACY_PDF_PAGES = 100


class LegacyGrantCopyError(RuntimeError):
    """Raised when an encrypted object cannot be copied and verified safely."""


class LegacyGrantCopyBusy(LegacyGrantCopyError):
    """Raised when another executor already owns the durable allocation lease."""


class EncryptedObjectStore(Protocol):
    def get_encrypted_blob(self, blob_key: str) -> bytes: ...
    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None: ...
    def delete_encrypted_blob(self, blob_key: str) -> None: ...
    def get_inventory(self, prefixes: tuple[str, ...]) -> dict[str, tuple[int, int]]: ...


class LegacyGrantCopyCheckpointStore(Protocol):
    """Must be durable and atomic in production (e.g. a DB row + advisory lease).

    acquire() must serialize workers for one checkpoint key across processes.
    save() must atomically replace one JSON-serializable state object. In-memory
    implementations are suitable for tests only.
    """

    def acquire(self, checkpoint_key: str, initial_state: Mapping[str, Any]) -> str | None: ...
    def load(self, checkpoint_key: str, lease_token: str) -> Mapping[str, Any] | None: ...
    def save(self, checkpoint_key: str, state: Mapping[str, Any], lease_token: str) -> None: ...
    def renew(self, checkpoint_key: str, lease_token: str) -> bool: ...
    def release(self, checkpoint_key: str, lease_token: str) -> None: ...


class LegacyGrantCopyLeaseLost(LegacyGrantCopyError):
    """Raised when this worker no longer owns the durable checkpoint lease."""


def lock_legacy_grant_object_lifecycle(db) -> None:
    """Serialize copy, SQL materialization and compensation on the shared quota row.

    The caller keeps this transaction open until its object/SQL operation is
    complete. PostgreSQL uses a row lock; SQLite uses a no-op UPDATE to acquire
    its single-writer lock because SELECT FOR UPDATE is ignored by SQLite.
    """
    from app.models import StorageQuotaLock

    try:
        dialect = db.get_bind().dialect.name
        quota_lock = db.scalar(
            select(StorageQuotaLock)
            .where(StorageQuotaLock.id == 1)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
    except Exception as exc:
        raise LegacyGrantCopyError("Could not acquire the shared legacy object lifecycle lock.") from exc

    if quota_lock is None:
        raise LegacyGrantCopyError(
            "The shared storage quota lock row is missing; legacy object lifecycle operations are blocked."
        )
    if dialect == "sqlite":
        result = db.execute(
            update(StorageQuotaLock)
            .where(StorageQuotaLock.id == 1)
            .values(updated_at=StorageQuotaLock.updated_at)
        )
        if result.rowcount != 1:
            raise LegacyGrantCopyError("Could not acquire the SQLite legacy object lifecycle write lock.")


def _validate_storage_preflight(preflight: LegacyGrantStoragePreflight) -> None:
    if not isinstance(preflight, LegacyGrantStoragePreflight):
        raise LegacyGrantCopyError("A successful storage preflight result is required.")

    numeric_fields = (
        "source_object_count", "source_object_bytes", "clone_object_count",
        "additional_object_bytes", "current_managed_bytes",
        "reserved_headroom_bytes", "projected_managed_bytes",
        "remaining_bytes_after_headroom", "max_managed_bytes",
    )
    for field in numeric_fields:
        value = getattr(preflight, field)
        if isinstance(value, bool) or not isinstance(value, int) or value < 0:
            raise LegacyGrantCopyError(f"Storage preflight {field} must be a non-negative integer.")
    if not 1 <= preflight.max_managed_bytes <= 4_000_000_000:
        raise LegacyGrantCopyError("Storage preflight exceeds the 4,000,000,000-byte managed-storage cap.")

    if not isinstance(preflight.source_blob_keys, tuple):
        raise LegacyGrantCopyError("Storage preflight source inventory must be a tuple of object keys.")
    if any(
        not isinstance(key, str) or not key or key != key.strip() or len(key) > 255
        for key in preflight.source_blob_keys
    ):
        raise LegacyGrantCopyError("Storage preflight contains an invalid source object key.")
    if len(set(preflight.source_blob_keys)) != len(preflight.source_blob_keys):
        raise LegacyGrantCopyError("Storage preflight contains duplicate source object keys.")
    if preflight.source_object_count != len(preflight.source_blob_keys):
        raise LegacyGrantCopyError("Storage preflight source-object count does not match its inventory.")

    if not isinstance(preflight.clone_source_target_pairs, tuple):
        raise LegacyGrantCopyError("Storage preflight clone pairs must be a tuple.")
    target_keys: set[str] = set()
    for pair in preflight.clone_source_target_pairs:
        if (
            not isinstance(pair, tuple) or len(pair) != 2
            or any(not isinstance(key, str) or not key or key != key.strip() or len(key) > 255 for key in pair)
            or pair[0] == pair[1]
            or pair[0] not in preflight.source_blob_keys
            or pair[1] in target_keys
        ):
            raise LegacyGrantCopyError("Storage preflight contains an invalid or colliding clone object pair.")
        target_keys.add(pair[1])
    if len(set(preflight.clone_source_target_pairs)) != len(preflight.clone_source_target_pairs):
        raise LegacyGrantCopyError("Storage preflight contains duplicate source/target pairs.")
    if preflight.clone_object_count != len(preflight.clone_source_target_pairs):
        raise LegacyGrantCopyError("Storage preflight clone count does not match its source/target pairs.")
    if (preflight.source_object_count == 0) != (preflight.source_object_bytes == 0):
        raise LegacyGrantCopyError("Storage preflight source counts and byte totals are inconsistent.")
    if (preflight.clone_object_count == 0) != (preflight.additional_object_bytes == 0):
        raise LegacyGrantCopyError("Storage preflight clone counts and additional-byte totals are inconsistent.")
    if preflight.source_object_bytes > preflight.current_managed_bytes:
        raise LegacyGrantCopyError("Storage preflight source bytes exceed complete managed inventory bytes.")
    expected_projected = preflight.current_managed_bytes + preflight.additional_object_bytes
    if preflight.projected_managed_bytes != expected_projected:
        raise LegacyGrantCopyError("Storage preflight projected byte arithmetic is inconsistent.")
    expected_remaining = (
        preflight.max_managed_bytes
        - preflight.projected_managed_bytes
        - preflight.reserved_headroom_bytes
    )
    if preflight.remaining_bytes_after_headroom != expected_remaining or expected_remaining < 0:
        raise LegacyGrantCopyError("Storage preflight remaining-capacity arithmetic is inconsistent.")



def _validate_checkpoint_key(checkpoint_key: str) -> None:
    if not isinstance(checkpoint_key, str) or re.fullmatch(r"[0-9a-f]{64}", checkpoint_key) is None:
        raise LegacyGrantCopyError("Checkpoint key must be a lowercase SHA-256 digest.")


def _validate_target_checkpoint_metadata(state: Mapping[str, Any]) -> None:
    fingerprint = state.get("plan_fingerprint")
    if not isinstance(fingerprint, str) or re.fullmatch(r"[0-9a-f]{64}", fingerprint) is None:
        raise LegacyGrantCopyError("Checkpoint plan fingerprint must be a lowercase SHA-256 digest.")

    ciphertext_digest = state.get("target_ciphertext_sha256")
    if not isinstance(ciphertext_digest, str) or re.fullmatch(r"[0-9a-f]{64}", ciphertext_digest) is None:
        raise LegacyGrantCopyError("Checkpoint target ciphertext digest must be a lowercase SHA-256 digest.")

    fields = (
        ("target_wrapped_dek_b64", 48, "wrapped DEK"),
        ("target_dek_nonce_b64", 12, "DEK nonce"),
        ("target_pdf_nonce_b64", 12, "PDF nonce"),
    )
    for field, expected_length, label in fields:
        value = state.get(field)
        if not isinstance(value, str) or not value or value != value.strip() or len(value) > 1024:
            raise LegacyGrantCopyError(f"Checkpoint {label} metadata is missing or outside its size bound.")
        try:
            decoded = base64.b64decode(value, validate=True)
        except (binascii.Error, ValueError) as exc:
            raise LegacyGrantCopyError(f"Checkpoint {label} metadata is not valid Base64.") from exc
        if len(decoded) != expected_length or base64.b64encode(decoded).decode("ascii") != value:
            raise LegacyGrantCopyError(f"Checkpoint {label} metadata has an invalid encoded length or form.")


def _same_database_bind(left, right) -> bool:
    """Return whether two SQLAlchemy binds point at the same database.

    A caller-owned Session can safely share the checkpoint transaction only
    when it is bound to the checkpoint store's database. SQLite deployments
    may use separate Engine objects for the same file, so compare their URLs;
    distinct in-memory SQLite Engines are intentionally treated as separate.
    """
    left_engine = getattr(left, "engine", left)
    right_engine = getattr(right, "engine", right)
    if left_engine is right_engine:
        return True

    left_dialect = getattr(getattr(left_engine, "dialect", None), "name", None)
    right_dialect = getattr(getattr(right_engine, "dialect", None), "name", None)
    if left_dialect != right_dialect or left_dialect not in {"sqlite", "postgresql"}:
        return False

    left_url = getattr(left_engine, "url", None)
    right_url = getattr(right_engine, "url", None)
    if left_url is None or right_url is None or left_url != right_url:
        return False

    if left_dialect == "sqlite":
        database = getattr(left_url, "database", None)
        if not database or database == ":memory:":
            return False

    return True


class SqlAlchemyLegacyGrantCopyCheckpointStore:
    """PostgreSQL/SQLite durable checkpoint store with token-guarded leases.

    Each method owns a short database transaction. The object-copy network I/O
    never runs while a database transaction or row lock is held. Every write is
    conditional on the unguessable lease token, so an expired/stale worker
    cannot release or overwrite a newer worker's state.
    """

    def __init__(self, session_factory: Callable[[], Any], lease_seconds: int = 600):
        if isinstance(lease_seconds, bool) or not 60 <= lease_seconds <= 3600:
            raise ValueError("Legacy copy lease must be between 60 and 3600 seconds.")
        self._session_factory = session_factory
        self._lease_seconds = lease_seconds

    def shares_database(self, session) -> bool:
        """Whether a caller Session can atomically access this checkpoint store."""
        probe = self._session_factory()
        try:
            return _same_database_bind(session.get_bind(), probe.get_bind())
        finally:
            probe.close()

    def acquire(self, checkpoint_key: str, initial_state: Mapping[str, Any]) -> str | None:
        from app.models import LegacyGrantCopyCheckpoint

        _validate_checkpoint_key(checkpoint_key)
        if not isinstance(initial_state, Mapping):
            raise LegacyGrantCopyError("Initial checkpoint state must be a mapping.")
        required = (
            "legacy_document_id", "legacy_grant_id", "target_document_id",
            "source_blob_key", "target_blob_key", "plan_fingerprint",
        )
        if any(not isinstance(initial_state.get(key), str) or not initial_state[key] for key in required):
            raise LegacyGrantCopyError("Initial checkpoint identity fields are incomplete.")
        for field in ("legacy_document_id", "legacy_grant_id", "target_document_id"):
            value = initial_state[field]
            if len(value) > 36 or value != value.strip():
                raise LegacyGrantCopyError("Initial checkpoint document/grant identity exceeds its database contract.")
        for field in ("source_blob_key", "target_blob_key"):
            value = initial_state[field]
            if len(value) > 255 or value != value.strip():
                raise LegacyGrantCopyError("Initial checkpoint object key exceeds its database contract.")
        fingerprint = initial_state["plan_fingerprint"]
        if len(fingerprint) != 64 or any(char not in "0123456789abcdef" for char in fingerprint):
            raise LegacyGrantCopyError("Initial checkpoint plan fingerprint must be a lowercase SHA-256 digest.")
        now = datetime.now(timezone.utc)
        token = str(uuid4())
        values = {
            "checkpoint_key": checkpoint_key,
            "legacy_document_id": initial_state["legacy_document_id"],
            "legacy_grant_id": initial_state["legacy_grant_id"],
            "target_document_id": initial_state["target_document_id"],
            "source_blob_key": initial_state["source_blob_key"],
            "target_blob_key": initial_state["target_blob_key"],
            "plan_fingerprint": initial_state["plan_fingerprint"],
            "status": "planned",
            "lease_token": token,
            "lease_expires_at": now + timedelta(seconds=self._lease_seconds),
            "attempt_count": 1,
            "created_at": now,
            "updated_at": now,
        }
        session = self._session_factory()
        try:
            dialect = session.get_bind().dialect.name
            if dialect == "postgresql":
                # Serialize first-time inserts for the same logical checkpoint.
                # A unique conflict on target_blob_key can otherwise race before
                # ON CONFLICT(checkpoint_key) sees the competing row, surfacing
                # an unrelated UniqueViolation instead of returning lease=None.
                session.execute(
                    text("SELECT pg_advisory_xact_lock(hashtextextended(:checkpoint_key, 0))"),
                    {"checkpoint_key": checkpoint_key},
                )
                statement = pg_insert(LegacyGrantCopyCheckpoint).values(**values)
            elif dialect == "sqlite":
                statement = sqlite_insert(LegacyGrantCopyCheckpoint).values(**values)
            else:
                raise LegacyGrantCopyError("Durable legacy copy checkpoints support PostgreSQL and SQLite only.")

            # One atomic INSERT ... ON CONFLICT ... DO UPDATE arbitrates lease
            # acquisition in both supported dialects. RETURNING is the source
            # of truth: rowcount for INSERT/ON CONFLICT is not a reliable
            # ownership signal across DBAPI drivers and PostgreSQL versions.
            acquired = session.execute(
                statement.on_conflict_do_update(
                    index_elements=[LegacyGrantCopyCheckpoint.checkpoint_key],
                    set_={
                        "lease_token": token,
                        "lease_expires_at": now + timedelta(seconds=self._lease_seconds),
                        "attempt_count": LegacyGrantCopyCheckpoint.attempt_count + 1,
                        "updated_at": now,
                    },
                    where=or_(
                        LegacyGrantCopyCheckpoint.lease_token.is_(None),
                        LegacyGrantCopyCheckpoint.lease_expires_at <= now,
                    ),
                ).returning(
                    LegacyGrantCopyCheckpoint.lease_token.label("lease_token"),
                    LegacyGrantCopyCheckpoint.legacy_document_id.label("legacy_document_id"),
                    LegacyGrantCopyCheckpoint.legacy_grant_id.label("legacy_grant_id"),
                    LegacyGrantCopyCheckpoint.target_document_id.label("target_document_id"),
                    LegacyGrantCopyCheckpoint.source_blob_key.label("source_blob_key"),
                    LegacyGrantCopyCheckpoint.target_blob_key.label("target_blob_key"),
                    LegacyGrantCopyCheckpoint.plan_fingerprint.label("plan_fingerprint"),
                )
            ).one_or_none()
            if acquired is None:
                session.commit()
                return None
            returned = acquired._mapping
            for field in (
                "legacy_document_id", "legacy_grant_id", "target_document_id",
                "source_blob_key", "target_blob_key", "plan_fingerprint",
            ):
                if returned[field] != initial_state[field]:
                    raise LegacyGrantCopyError(
                        "Existing checkpoint identity differs from the requested legacy mapping plan."
                    )
            if returned["lease_token"] != token:
                raise LegacyGrantCopyLeaseLost("Database did not return the newly acquired checkpoint lease token.")
            session.commit()
            return token
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def load(self, checkpoint_key: str, lease_token: str) -> Mapping[str, Any] | None:
        session = self._session_factory()
        try:
            return self.load_in_session(session, checkpoint_key, lease_token)
        finally:
            session.close()

    def load_in_session(
        self, session, checkpoint_key: str, lease_token: str
    ) -> Mapping[str, Any] | None:
        """Read a leased checkpoint using a caller-owned transaction."""
        from app.models import LegacyGrantCopyCheckpoint

        _validate_checkpoint_key(checkpoint_key)
        if not isinstance(lease_token, str) or not lease_token:
            raise LegacyGrantCopyError("A checkpoint lease token is required.")
        row = session.get(LegacyGrantCopyCheckpoint, checkpoint_key)
        if row is None:
            return None
        expiry = row.lease_expires_at
        if expiry is not None and expiry.tzinfo is None:
            expiry = expiry.replace(tzinfo=timezone.utc)
        if row.lease_token != lease_token or expiry is None or expiry <= datetime.now(timezone.utc):
            raise LegacyGrantCopyLeaseLost("Checkpoint lease is no longer owned by this worker.")
        return {
            "version": 1,
            "status": row.status,
            "plan_fingerprint": row.plan_fingerprint,
            "legacy_document_id": row.legacy_document_id,
            "legacy_grant_id": row.legacy_grant_id,
            "target_document_id": row.target_document_id,
            "source_blob_key": row.source_blob_key,
            "target_blob_key": row.target_blob_key,
            "target_ciphertext_sha256": row.target_ciphertext_sha256,
            "target_wrapped_dek_b64": row.target_wrapped_dek_b64,
            "target_dek_nonce_b64": row.target_dek_nonce_b64,
            "target_pdf_nonce_b64": row.target_pdf_nonce_b64,
        }

    def save(
        self, checkpoint_key: str, state: Mapping[str, Any], lease_token: str
    ) -> None:
        session = self._session_factory()
        try:
            self.save_in_session(session, checkpoint_key, state, lease_token)
            session.commit()
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def save_in_session(
        self, session, checkpoint_key: str, state: Mapping[str, Any], lease_token: str
    ) -> None:
        """Persist checkpoint state in a caller-owned transaction.

        The copy/compensation lifecycle lock is held in the same transaction.
        On SQLite this avoids a second Session trying to write while the
        database-wide single-writer lock is held; on PostgreSQL it keeps the
        quota lock and terminal checkpoint transition atomic.
        """
        from app.models import LegacyGrantCopyCheckpoint

        _validate_checkpoint_key(checkpoint_key)
        if not isinstance(lease_token, str) or not lease_token:
            raise LegacyGrantCopyError("A checkpoint lease token is required.")
        if not isinstance(state, Mapping):
            raise LegacyGrantCopyError("Checkpoint state must be a mapping.")
        status_value = state.get("status")
        allowed_previous = {
            "pending_upload": ("planned", "pending_upload"),
            "complete": ("pending_upload",),
            "compensated": ("complete",),
        }
        if status_value not in allowed_previous:
            raise LegacyGrantCopyError("Invalid legacy object-copy checkpoint state transition.")
        _validate_target_checkpoint_metadata(state)
        now = datetime.now(timezone.utc)
        values = {"status": status_value, "updated_at": now}
        for key in (
            "target_ciphertext_sha256",
            "target_wrapped_dek_b64",
            "target_dek_nonce_b64",
            "target_pdf_nonce_b64",
        ):
            if key in state:
                values[key] = state[key]
        if status_value == "complete":
            values["completed_at"] = now
        elif status_value == "compensated":
            values["last_error_code"] = "BATCH_COMPENSATED"
        result = session.execute(
            update(LegacyGrantCopyCheckpoint)
            .where(
                LegacyGrantCopyCheckpoint.checkpoint_key == checkpoint_key,
                LegacyGrantCopyCheckpoint.lease_token == lease_token,
                LegacyGrantCopyCheckpoint.plan_fingerprint == state.get("plan_fingerprint"),
                LegacyGrantCopyCheckpoint.lease_expires_at > now,
                LegacyGrantCopyCheckpoint.status.in_(allowed_previous[status_value]),
            )
            .values(**values)
        )
        if result.rowcount != 1:
            raise LegacyGrantCopyLeaseLost("Checkpoint write rejected: lease or state changed.")

    def renew(self, checkpoint_key: str, lease_token: str) -> bool:
        session = self._session_factory()
        try:
            renewed = self.renew_in_session(session, checkpoint_key, lease_token)
            session.commit()
            return renewed
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def renew_in_session(self, session, checkpoint_key: str, lease_token: str) -> bool:
        """Renew a lease without committing a caller-owned SQL transaction."""
        from app.models import LegacyGrantCopyCheckpoint

        _validate_checkpoint_key(checkpoint_key)
        if not isinstance(lease_token, str) or not lease_token:
            raise LegacyGrantCopyError("A checkpoint lease token is required.")
        now = datetime.now(timezone.utc)
        result = session.execute(
            update(LegacyGrantCopyCheckpoint)
            .where(
                LegacyGrantCopyCheckpoint.checkpoint_key == checkpoint_key,
                LegacyGrantCopyCheckpoint.lease_token == lease_token,
                LegacyGrantCopyCheckpoint.lease_expires_at > now,
            )
            .values(
                lease_expires_at=now + timedelta(seconds=self._lease_seconds),
                updated_at=now,
            )
        )
        return result.rowcount == 1

    def release(self, checkpoint_key: str, lease_token: str) -> None:
        from app.models import LegacyGrantCopyCheckpoint

        _validate_checkpoint_key(checkpoint_key)
        if not isinstance(lease_token, str) or not lease_token:
            raise LegacyGrantCopyError("A checkpoint lease token is required.")
        now = datetime.now(timezone.utc)
        session = self._session_factory()
        try:
            session.execute(
                update(LegacyGrantCopyCheckpoint)
                .where(
                    LegacyGrantCopyCheckpoint.checkpoint_key == checkpoint_key,
                    LegacyGrantCopyCheckpoint.lease_token == lease_token,
                )
                .values(
                    lease_token=None,
                    lease_expires_at=None,
                    updated_at=now,
                )
            )
            session.commit()
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()


@dataclass(frozen=True)
class LegacyGrantCopyResult:
    legacy_grant_id: str
    target_document_id: str
    target_blob_key: str
    status: str
    target_ciphertext_sha256: str
    target_wrapped_dek_b64: str
    target_dek_nonce_b64: str
    target_pdf_nonce_b64: str


@dataclass(frozen=True)
class VerifiedLegacySourcePdf:
    plaintext: bytes
    ciphertext_sha256: str


def _plan_fingerprint(allocation: GrantDocumentAllocation) -> str:
    payload = {
        "legacy_document_id": allocation.legacy_document_id,
        "legacy_grant_id": allocation.legacy_grant_id,
        "target_document_id": allocation.target_document_id,
        "source_blob_key": allocation.source_blob_key,
        "target_blob_key": allocation.target_blob_key,
        "file_size_bytes": allocation.file_size_bytes,
        "page_count": allocation.page_count,
        "plaintext_sha256": allocation.plaintext_sha256.lower(),
        "requires_reencryption": allocation.requires_reencryption,
        "source_envelope_sha256": hashlib.sha256(
            json.dumps(
                {
                    "wrapped_dek_b64": allocation.wrapped_dek_b64,
                    "dek_nonce_b64": allocation.dek_nonce_b64,
                    "pdf_nonce_b64": allocation.pdf_nonce_b64,
                },
                sort_keys=True,
                separators=(",", ":"),
            ).encode("utf-8")
        ).hexdigest(),
    }
    canonical = json.dumps(payload, sort_keys=True, separators=(",", ":")).encode("utf-8")
    return hashlib.sha256(canonical).hexdigest()


def _checkpoint_key(allocation: GrantDocumentAllocation) -> str:
    identity = (
        f"foliovault:legacy-grant-copy:v1:{allocation.legacy_grant_id}:"
        f"{allocation.target_document_id}"
    )
    return hashlib.sha256(identity.encode("utf-8")).hexdigest()


def _missing_object_error(exc: Exception) -> bool:
    if isinstance(exc, FileNotFoundError):
        return True
    response = getattr(exc, "response", None)
    if not isinstance(response, Mapping):
        return False
    error = response.get("Error")
    metadata = response.get("ResponseMetadata")
    code = error.get("Code") if isinstance(error, Mapping) else None
    status = metadata.get("HTTPStatusCode") if isinstance(metadata, Mapping) else None
    return str(code) in {"404", "NoSuchKey", "NotFound", "NoSuchObject"} or status == 404


def _get_target_or_none(store: EncryptedObjectStore, key: str) -> bytes | None:
    try:
        return store.get_encrypted_blob(key)
    except Exception as exc:
        if _missing_object_error(exc):
            return None
        raise


def _validate_source_manifest(allocation: GrantDocumentAllocation) -> None:
    for field, value in (
        ("legacy_document_id", allocation.legacy_document_id),
        ("legacy_grant_id", allocation.legacy_grant_id),
    ):
        if not isinstance(value, str) or not value.strip() or value != value.strip() or len(value) > 36:
            raise LegacyGrantCopyError(f"The source {field} must fit its 36-character database identity column.")
    if (
        not isinstance(allocation.source_blob_key, str)
        or not allocation.source_blob_key.strip()
        or allocation.source_blob_key != allocation.source_blob_key.strip()
        or len(allocation.source_blob_key) > 255
    ):
        raise LegacyGrantCopyError("The source encrypted object key must fit its 255-character database column.")
    if (
        isinstance(allocation.file_size_bytes, bool)
        or not isinstance(allocation.file_size_bytes, int)
        or not 1 <= allocation.file_size_bytes <= MAX_LEGACY_PDF_BYTES
    ):
        raise LegacyGrantCopyError("Legacy PDF size is outside the supported 1–20 MiB migration bound.")
    if (
        isinstance(allocation.page_count, bool)
        or not isinstance(allocation.page_count, int)
        or not 1 <= allocation.page_count <= MAX_LEGACY_PDF_PAGES
    ):
        raise LegacyGrantCopyError("Legacy PDF page count is outside the supported 1–100 page migration bound.")
    if (
        not isinstance(allocation.plaintext_sha256, str)
        or len(allocation.plaintext_sha256) != 64
        or any(char not in "0123456789abcdefABCDEF" for char in allocation.plaintext_sha256)
    ):
        raise LegacyGrantCopyError("A valid source plaintext SHA-256 digest is required.")
    envelope_metadata = (
        ("wrapped DEK", allocation.wrapped_dek_b64, 1024),
        ("DEK nonce", allocation.dek_nonce_b64, 128),
        ("PDF nonce", allocation.pdf_nonce_b64, 128),
    )
    for label, value, maximum_length in envelope_metadata:
        if (
            not isinstance(value, str)
            or not value
            or value != value.strip()
            or len(value) > maximum_length
        ):
            raise LegacyGrantCopyError(f"The source PDF {label} metadata is missing or outside its size bound.")


def _validate_allocation(allocation: GrantDocumentAllocation) -> None:
    _validate_source_manifest(allocation)
    if not isinstance(allocation.requires_reencryption, bool):
        raise LegacyGrantCopyError("The allocation re-encryption flag must be boolean.")
    if (
        not isinstance(allocation.target_document_id, str)
        or not allocation.target_document_id.strip()
        or allocation.target_document_id != allocation.target_document_id.strip()
        or len(allocation.target_document_id) > 36
    ):
        raise LegacyGrantCopyError("The target document identity must fit its 36-character database column.")
    if (
        not isinstance(allocation.target_blob_key, str)
        or not allocation.target_blob_key.strip()
        or allocation.target_blob_key != allocation.target_blob_key.strip()
        or len(allocation.target_blob_key) > 255
    ):
        raise LegacyGrantCopyError("The target object key must fit its 255-character database column.")
    if not allocation.requires_reencryption:
        if allocation.target_document_id != allocation.legacy_document_id:
            raise LegacyGrantCopyError("A keeper allocation must preserve its original document identity.")
        if allocation.target_blob_key != allocation.source_blob_key:
            raise LegacyGrantCopyError("A keeper allocation must preserve its original encrypted object key.")
        return
    if allocation.target_document_id == allocation.legacy_document_id:
        raise LegacyGrantCopyError("A clone must use a distinct target document identity.")
    if allocation.source_blob_key == allocation.target_blob_key:
        raise LegacyGrantCopyError("A clone cannot reuse its source object key.")


def _load_verified_source_plaintext(
    *,
    allocation: GrantDocumentAllocation,
    source_store: EncryptedObjectStore,
    master_key: bytes,
    page_count_verifier: Callable[[bytes], int],
) -> VerifiedLegacySourcePdf:
    _validate_source_manifest(allocation)
    source_ciphertext = source_store.get_encrypted_blob(allocation.source_blob_key)
    if not isinstance(source_ciphertext, bytes):
        raise LegacyGrantCopyError("Source object adapter returned a non-bytes payload.")
    if len(source_ciphertext) != allocation.file_size_bytes + 16:
        raise LegacyGrantCopyError("Source ciphertext length does not match the source document record.")
    if len(source_ciphertext) > MAX_LEGACY_PDF_BYTES + 16:
        raise LegacyGrantCopyError("Source ciphertext exceeds the bounded migration object size.")
    try:
        plaintext = decrypt_pdf_envelope(
            ciphertext=source_ciphertext,
            wrapped_dek_b64=allocation.wrapped_dek_b64,
            dek_nonce_b64=allocation.dek_nonce_b64,
            pdf_nonce_b64=allocation.pdf_nonce_b64,
            master_key=master_key,
            document_id=allocation.legacy_document_id,
        )
    except Exception as exc:
        raise LegacyGrantCopyError("Source PDF envelope failed authenticated decryption.") from exc

    digest = hashlib.sha256(plaintext).hexdigest()
    if not hmac.compare_digest(digest, allocation.plaintext_sha256.lower()):
        raise LegacyGrantCopyError("Source PDF plaintext hash does not match the source document record.")
    try:
        actual_pages = page_count_verifier(plaintext)
    except Exception as exc:
        raise LegacyGrantCopyError("Source PDF page-count verification failed.") from exc
    if isinstance(actual_pages, bool) or actual_pages != allocation.page_count:
        raise LegacyGrantCopyError("Source PDF page count does not match the source document record.")
    return VerifiedLegacySourcePdf(
        plaintext=plaintext,
        ciphertext_sha256=hashlib.sha256(source_ciphertext).hexdigest(),
    )


def _verify_target(
    *,
    ciphertext: bytes,
    allocation: GrantDocumentAllocation,
    checkpoint: Mapping[str, Any],
    master_key: bytes,
    page_count_verifier: Callable[[bytes], int],
) -> None:
    expected_cipher_hash = checkpoint.get("target_ciphertext_sha256")
    wrapped_dek = checkpoint.get("target_wrapped_dek_b64")
    dek_nonce = checkpoint.get("target_dek_nonce_b64")
    pdf_nonce = checkpoint.get("target_pdf_nonce_b64")
    if not all(isinstance(value, str) and value for value in (
        expected_cipher_hash, wrapped_dek, dek_nonce, pdf_nonce
    )):
        raise LegacyGrantCopyError("Checkpoint is missing authenticated target envelope metadata.")
    actual_cipher_hash = hashlib.sha256(ciphertext).hexdigest()
    if not hmac.compare_digest(actual_cipher_hash, expected_cipher_hash):
        raise LegacyGrantCopyError("Existing target object does not match the durable copy checkpoint.")
    if len(ciphertext) != allocation.file_size_bytes + 16:
        raise LegacyGrantCopyError("Target ciphertext length does not match the expected AES-GCM envelope size.")
    try:
        plaintext = decrypt_pdf_envelope(
            ciphertext=ciphertext,
            wrapped_dek_b64=wrapped_dek,
            dek_nonce_b64=dek_nonce,
            pdf_nonce_b64=pdf_nonce,
            master_key=master_key,
            document_id=allocation.target_document_id,
        )
    except (ValueError, TypeError) as exc:
        raise LegacyGrantCopyError("Target PDF envelope failed authenticated decryption.") from exc
    digest = hashlib.sha256(plaintext).hexdigest()
    if not hmac.compare_digest(digest, allocation.plaintext_sha256.lower()):
        raise LegacyGrantCopyError("Target PDF plaintext hash does not match the source manifest.")
    try:
        actual_pages = page_count_verifier(plaintext)
    except Exception as exc:
        raise LegacyGrantCopyError("Target PDF page-count verification failed.") from exc
    if isinstance(actual_pages, bool) or actual_pages != allocation.page_count:
        raise LegacyGrantCopyError("Target PDF page count does not match the source document record.")


def copy_legacy_grant_object(
    *,
    allocation: GrantDocumentAllocation,
    preflight: LegacyGrantStoragePreflight,
    source_store: EncryptedObjectStore,
    target_store: EncryptedObjectStore,
    checkpoints: LegacyGrantCopyCheckpointStore,
    master_key: bytes,
    page_count_verifier: Callable[[bytes], int],
) -> LegacyGrantCopyResult:
    """Copy one per-grant clone, with bounded memory and crash-safe retry.

    Only one <=20 MiB PDF is decrypted in memory at a time. The source object
    is immutable and never deleted. A pending checkpoint is stored before the
    target PUT. If the PUT succeeds but its response/complete checkpoint is
    lost, a retry checks the already-written object's exact ciphertext hash,
    decrypts it under the target document-ID AAD, and validates hash/page count.

    A production caller must provide a durable cross-process checkpoint lease
    store and a resource-limited PDF worker as page_count_verifier. This helper
    performs object I/O only; it does not commit the associated SQL rows.
    """
    if not isinstance(preflight, LegacyGrantStoragePreflight):
        raise LegacyGrantCopyError("A successful storage preflight result is required.")
    _validate_allocation(allocation)
    if not isinstance(preflight.source_blob_keys, tuple):
        _validate_storage_preflight(preflight)
    if allocation.source_blob_key not in preflight.source_blob_keys:
        raise LegacyGrantCopyError("Storage preflight does not include this exact source object key.")
    if allocation.requires_reencryption and (
        not isinstance(preflight.clone_source_target_pairs, tuple)
        or (allocation.source_blob_key, allocation.target_blob_key) not in preflight.clone_source_target_pairs
    ):
        raise LegacyGrantCopyError("Storage preflight does not include this exact source/target object pair.")
    _validate_storage_preflight(preflight)
    if not isinstance(master_key, bytes) or len(master_key) != 32:
        raise LegacyGrantCopyError("A 32-byte AES-256 master key is required.")
    if not callable(page_count_verifier):
        raise LegacyGrantCopyError("A bounded PDF page-count verifier is required.")
    if not allocation.requires_reencryption:
        source = _load_verified_source_plaintext(
            allocation=allocation, source_store=source_store,
            master_key=master_key, page_count_verifier=page_count_verifier,
        )
        source_plaintext = source.plaintext
        source_ciphertext_sha256 = source.ciphertext_sha256
        del source, source_plaintext
        return LegacyGrantCopyResult(
            allocation.legacy_grant_id, allocation.target_document_id,
            allocation.source_blob_key, "source_retained_and_verified",
            source_ciphertext_sha256, allocation.wrapped_dek_b64,
            allocation.dek_nonce_b64, allocation.pdf_nonce_b64,
        )
    if preflight.clone_object_count < 1:
        raise LegacyGrantCopyError("Storage preflight does not authorize any encrypted clone.")
    if (allocation.source_blob_key, allocation.target_blob_key) not in preflight.clone_source_target_pairs:
        raise LegacyGrantCopyError("Storage preflight does not include this exact source/target object pair.")
    key = _checkpoint_key(allocation)
    fingerprint = _plan_fingerprint(allocation)
    initial_state = {
        "version": 1,
        "status": "planned",
        "plan_fingerprint": fingerprint,
        "legacy_document_id": allocation.legacy_document_id,
        "legacy_grant_id": allocation.legacy_grant_id,
        "target_document_id": allocation.target_document_id,
        "source_blob_key": allocation.source_blob_key,
        "target_blob_key": allocation.target_blob_key,
    }
    lease_token = checkpoints.acquire(key, initial_state)
    if lease_token is None:
        raise LegacyGrantCopyBusy("Another worker holds the legacy grant object-copy lease.")
    try:
        state = checkpoints.load(key, lease_token)
        if state is None:
            raise LegacyGrantCopyError("The durable copy checkpoint disappeared while leased.")
        expected_identity = {
            "legacy_document_id": initial_state["legacy_document_id"],
            "legacy_grant_id": initial_state["legacy_grant_id"],
            "target_document_id": initial_state["target_document_id"],
            "source_blob_key": initial_state["source_blob_key"],
            "target_blob_key": initial_state["target_blob_key"],
            "plan_fingerprint": initial_state["plan_fingerprint"],
        }
        if any(state.get(field) != expected for field, expected in expected_identity.items()):
            raise LegacyGrantCopyError(
                "A checkpoint exists for a different legacy mapping plan; checkpoint identity differs from the current allocation."
            )
        if state.get("status") not in {"planned", "pending_upload", "complete", "compensated"}:
            raise LegacyGrantCopyError("The checkpoint has an unknown migration state.")
        if state.get("status") == "compensated":
            raise LegacyGrantCopyError(
                "This target allocation was already compensated; a new mapping identity is required before recopy."
            )
        if not checkpoints.renew(key, lease_token):
            raise LegacyGrantCopyLeaseLost("Legacy object-copy lease expired before checkpoint load.")

        existing_target = _get_target_or_none(target_store, allocation.target_blob_key)
        if state["status"] == "complete":
            if existing_target is None:
                raise LegacyGrantCopyError("A completed checkpoint is missing its target object.")
            _verify_target(
                ciphertext=existing_target, allocation=allocation, checkpoint=state,
                master_key=master_key, page_count_verifier=page_count_verifier,
            )
            return LegacyGrantCopyResult(
                allocation.legacy_grant_id, allocation.target_document_id,
                allocation.target_blob_key, "already_verified",
                str(state["target_ciphertext_sha256"]),
                str(state["target_wrapped_dek_b64"]),
                str(state["target_dek_nonce_b64"]),
                str(state["target_pdf_nonce_b64"]),
            )

        if state["status"] == "planned" and existing_target is not None:
            raise LegacyGrantCopyError(
                "A target object exists without a matching pending checkpoint; refusing to overwrite it."
            )

        if state["status"] == "pending_upload" and existing_target is not None:
            _verify_target(
                ciphertext=existing_target, allocation=allocation, checkpoint=state,
                master_key=master_key, page_count_verifier=page_count_verifier,
            )
            completed = dict(state)
            completed["status"] = "complete"
            checkpoints.save(key, completed, lease_token)
            return LegacyGrantCopyResult(
                allocation.legacy_grant_id, allocation.target_document_id,
                allocation.target_blob_key, "resumed_and_verified",
                str(state["target_ciphertext_sha256"]),
                str(state["target_wrapped_dek_b64"]),
                str(state["target_dek_nonce_b64"]),
                str(state["target_pdf_nonce_b64"]),
            )

        if not checkpoints.renew(key, lease_token):
            raise LegacyGrantCopyLeaseLost("Legacy object-copy lease expired before source read.")
        source = _load_verified_source_plaintext(
            allocation=allocation, source_store=source_store,
            master_key=master_key, page_count_verifier=page_count_verifier,
        )
        source_plaintext = source.plaintext
        source_digest = hashlib.sha256(source_plaintext).hexdigest()
        del source

        envelope = encrypt_pdf_envelope(
            source_plaintext, master_key, allocation.target_document_id
        )
        if not hmac.compare_digest(envelope.plaintext_sha256, source_digest):
            raise LegacyGrantCopyError("New envelope plaintext hash differs from the source.")
        pending = {
            **dict(state),
            "status": "pending_upload",
            "target_ciphertext_sha256": hashlib.sha256(envelope.ciphertext).hexdigest(),
            "target_wrapped_dek_b64": envelope.wrapped_dek_b64,
            "target_dek_nonce_b64": envelope.dek_nonce_b64,
            "target_pdf_nonce_b64": envelope.pdf_nonce_b64,
        }
        # Save durable recovery metadata before the non-transactional object PUT.
        checkpoints.save(key, pending, lease_token)
        del source_plaintext
        if not checkpoints.renew(key, lease_token):
            raise LegacyGrantCopyLeaseLost("Legacy object-copy lease expired before target upload.")
        target_store.put_encrypted_blob(allocation.target_blob_key, envelope.ciphertext)
        if not checkpoints.renew(key, lease_token):
            raise LegacyGrantCopyLeaseLost("Legacy object-copy lease expired after target upload.")
        readback = target_store.get_encrypted_blob(allocation.target_blob_key)
        _verify_target(
            ciphertext=readback, allocation=allocation, checkpoint=pending,
            master_key=master_key, page_count_verifier=page_count_verifier,
        )
        completed = dict(pending)
        completed["status"] = "complete"
        checkpoints.save(key, completed, lease_token)
        return LegacyGrantCopyResult(
            allocation.legacy_grant_id, allocation.target_document_id,
            allocation.target_blob_key, "copied_and_verified",
            pending["target_ciphertext_sha256"],
            pending["target_wrapped_dek_b64"],
            pending["target_dek_nonce_b64"],
            pending["target_pdf_nonce_b64"],
        )
    finally:
        checkpoints.release(key, lease_token)



def copy_legacy_grant_objects(
    *,
    plan: LegacyGrantMappingPlan,
    preflight: LegacyGrantStoragePreflight,
    source_store: EncryptedObjectStore,
    target_store: EncryptedObjectStore,
    checkpoints: LegacyGrantCopyCheckpointStore,
    master_key: bytes,
    page_count_verifier: Callable[[bytes], int],
) -> tuple[LegacyGrantCopyResult, ...]:
    """Copy clone objects sequentially, preserving source objects and checkpoints.

    This is intentionally single-worker and fail-fast. If allocation N fails,
    earlier verified copies remain checkpointed and a later invocation resumes
    from those checkpoints; later allocations are not attempted. The caller
    must not commit SQL remapping until every returned clone is verified.
    """
    _validate_storage_preflight(preflight)
    expected_source_keys = tuple(sorted({item.source_blob_key for item in plan.allocations}))
    if expected_source_keys != preflight.source_blob_keys:
        raise LegacyGrantCopyError("Storage preflight does not match the complete source-object inventory.")
    expected_pairs = tuple(sorted(
        (item.source_blob_key, item.target_blob_key)
        for item in plan.allocations if item.requires_reencryption
    ))
    if expected_pairs != preflight.clone_source_target_pairs:
        raise LegacyGrantCopyError("Storage preflight does not match the complete mapping plan.")
    expected_count = len(expected_pairs)
    if preflight.clone_object_count != expected_count:
        raise LegacyGrantCopyError("Storage preflight clone count does not match the mapping plan.")

    results: list[LegacyGrantCopyResult] = []
    for allocation in plan.allocations:
        results.append(copy_legacy_grant_object(
            allocation=allocation,
            preflight=preflight,
            source_store=source_store,
            target_store=target_store,
            checkpoints=checkpoints,
            master_key=master_key,
            page_count_verifier=page_count_verifier,
        ))
    return tuple(results)



@dataclass(frozen=True)
class LegacyGrantCompensationResult:
    """Exact outcomes from a fail-closed cleanup of uncommitted target clones."""

    deleted_object_keys: tuple[str, ...]
    already_absent_object_keys: tuple[str, ...]
    skipped_preexisting_object_keys: tuple[str, ...]


def compensate_uncommitted_legacy_grant_objects(
    *,
    db,
    plan: LegacyGrantMappingPlan,
    preflight: LegacyGrantStoragePreflight,
    copy_results: tuple[LegacyGrantCopyResult, ...],
    source_store: EncryptedObjectStore,
    target_store: EncryptedObjectStore,
    checkpoints: LegacyGrantCopyCheckpointStore,
    master_key: bytes,
    page_count_verifier: Callable[[bytes], int],
) -> LegacyGrantCompensationResult:
    """Delete only uncommitted clone objects owned by exact durable plan checkpoints.

    A checkpoint in `complete` state binds the target key, grant/document
    identity, plan fingerprint and ciphertext digest. That durable ownership
    survives a worker restart: a later full-batch retry may return
    `already_verified` or `resumed_and_verified` for an earlier copy. Those
    targets remain eligible for compensation because the matching checkpoint
    proves they belong to this exact mapping plan; an object without a matching
    checkpoint is never eligible.

    Each target is compensated in its own lifecycle-lock transaction. The
    checkpoint lease is acquired before that lock; SQL reference checks,
    lease renewal, exact-key deletion and the terminal checkpoint state are
    committed together. A failed later item does not undo earlier object-store
    deletes, so durable `compensated` checkpoints let a retry continue safely.
    Source/keeper objects are never deleted.
    """
    from sqlalchemy.orm import Session

    from app.models import Document, LegacyGrantProvenance
    from app.source_blob_cleanup import invalidate_storage_inventory

    if not isinstance(db, Session):
        raise LegacyGrantCopyError("A SQLAlchemy Session is required for object compensation.")
    transaction_check = getattr(db, "in_transaction", None)
    if not callable(transaction_check) or transaction_check():
        raise LegacyGrantCopyError(
            "Object compensation requires a clean SQLAlchemy Session with no active transaction."
        )
    if not isinstance(plan, LegacyGrantMappingPlan):
        raise LegacyGrantCopyError("A validated legacy grant mapping plan is required.")
    _validate_storage_preflight(preflight)
    if not isinstance(copy_results, tuple) or len(copy_results) != len(plan.allocations):
        raise LegacyGrantCopyError("Complete typed copy results are required for every allocation.")
    if not isinstance(master_key, bytes) or len(master_key) != 32:
        raise LegacyGrantCopyError("A 32-byte AES-256 master key is required.")
    if not callable(page_count_verifier):
        raise LegacyGrantCopyError("A bounded PDF page-count verifier is required.")
    if not callable(getattr(target_store, "delete_encrypted_blob", None)):
        raise LegacyGrantCopyError("The target object store does not support exact-key deletion.")

    expected_source_keys = tuple(sorted({item.source_blob_key for item in plan.allocations}))
    expected_pairs = tuple(sorted(
        (item.source_blob_key, item.target_blob_key)
        for item in plan.allocations if item.requires_reencryption
    ))
    if expected_source_keys != preflight.source_blob_keys:
        raise LegacyGrantCopyError("Storage preflight does not match the complete source-object inventory.")
    if expected_pairs != preflight.clone_source_target_pairs:
        raise LegacyGrantCopyError("Storage preflight does not match the complete clone mapping plan.")
    if len(expected_pairs) != preflight.clone_object_count:
        raise LegacyGrantCopyError("Storage preflight clone count does not match the mapping plan.")

    allocations_by_grant = {item.legacy_grant_id: item for item in plan.allocations}
    if len(allocations_by_grant) != len(plan.allocations):
        raise LegacyGrantCopyError("The mapping plan contains duplicate legacy grant identities.")
    results_by_grant: dict[str, LegacyGrantCopyResult] = {}
    allowed_statuses = {
        "source_retained_and_verified",
        "copied_and_verified",
        "already_verified",
        "resumed_and_verified",
    }
    for result in copy_results:
        if not isinstance(result, LegacyGrantCopyResult):
            raise LegacyGrantCopyError("Every object-copy result must use the typed verified result contract.")
        allocation = allocations_by_grant.get(result.legacy_grant_id)
        if (
            allocation is None
            or result.legacy_grant_id in results_by_grant
            or result.target_document_id != allocation.target_document_id
            or result.target_blob_key != allocation.target_blob_key
            or result.status not in allowed_statuses
        ):
            raise LegacyGrantCopyError("Object-copy results do not exactly match the reviewed mapping plan.")
        if allocation.requires_reencryption and result.status == "source_retained_and_verified":
            raise LegacyGrantCopyError("A clone allocation cannot be represented as a retained source object.")
        if not allocation.requires_reencryption and result.status != "source_retained_and_verified":
            raise LegacyGrantCopyError("A keeper allocation must remain a verified retained source object.")
        results_by_grant[result.legacy_grant_id] = result
    if set(results_by_grant) != set(allocations_by_grant):
        raise LegacyGrantCopyError("Object-copy results do not cover every mapping allocation.")

    # A matching durable completed checkpoint proves ownership across retries.
    # Do not limit cleanup to this invocation's PUT response: earlier batch
    # members may be returned as already_verified after a worker restart.
    owned_statuses = {"copied_and_verified", "already_verified", "resumed_and_verified"}
    owned_results = tuple(
        result for result in copy_results if result.status in owned_statuses
    )
    skipped = tuple(
        result.target_blob_key for result in copy_results
        if result.status not in owned_statuses
    )
    if not owned_results:
        return LegacyGrantCompensationResult((), (), skipped)

    deleted: list[str] = []
    absent: list[str] = []
    for result in owned_results:
        allocation = allocations_by_grant[result.legacy_grant_id]
        _validate_allocation(allocation)
        if not allocation.requires_reencryption or allocation.source_blob_key == allocation.target_blob_key:
            raise LegacyGrantCopyError("Only distinct per-grant clone objects may be compensated.")

        checkpoint_key = _checkpoint_key(allocation)
        initial_state = {
            "version": 1,
            "status": "planned",
            "plan_fingerprint": _plan_fingerprint(allocation),
            "legacy_document_id": allocation.legacy_document_id,
            "legacy_grant_id": allocation.legacy_grant_id,
            "target_document_id": allocation.target_document_id,
            "source_blob_key": allocation.source_blob_key,
            "target_blob_key": allocation.target_blob_key,
        }

        # Acquire the checkpoint lease before obtaining SQLite's global writer
        # lock. All state writes after this point use the already-locked Session.
        lease_token = checkpoints.acquire(checkpoint_key, initial_state)
        if lease_token is None:
            raise LegacyGrantCopyBusy("Another worker holds the target object's checkpoint lease.")
        try:
            lock_legacy_grant_object_lifecycle(db)

            document_reference = db.scalar(
                select(Document.id)
                .where(or_(
                    Document.id == allocation.target_document_id,
                    Document.blob_key == allocation.target_blob_key,
                ))
                .limit(1)
            )
            provenance_reference = db.scalar(
                select(LegacyGrantProvenance.legacy_grant_id)
                .where(or_(
                    LegacyGrantProvenance.target_document_id == allocation.target_document_id,
                    LegacyGrantProvenance.target_blob_key == allocation.target_blob_key,
                ))
                .limit(1)
            )
            if document_reference is not None or provenance_reference is not None:
                raise LegacyGrantCopyError(
                    "Refusing compensation because a committed Document or provenance row references the target."
                )

            shares_database = getattr(checkpoints, "shares_database", None)
            use_caller_session = bool(shares_database(db)) if callable(shares_database) else False
            load_in_session = getattr(checkpoints, "load_in_session", None)
            state = (
                load_in_session(db, checkpoint_key, lease_token)
                if use_caller_session and callable(load_in_session)
                else checkpoints.load(checkpoint_key, lease_token)
            )
            if state is None:
                raise LegacyGrantCopyError("The durable copy checkpoint disappeared during compensation.")
            for field in (
                "legacy_document_id", "legacy_grant_id", "target_document_id",
                "source_blob_key", "target_blob_key", "plan_fingerprint",
            ):
                if state.get(field) != initial_state[field]:
                    raise LegacyGrantCopyError("The durable checkpoint does not match the compensation plan.")
            if state.get("status") not in {"complete", "compensated"}:
                raise LegacyGrantCopyError(
                    "Only a fully verified, completed target object may be compensated."
                )

            renew_in_session = getattr(checkpoints, "renew_in_session", None)
            renewed = (
                renew_in_session(db, checkpoint_key, lease_token)
                if use_caller_session and callable(renew_in_session)
                else checkpoints.renew(checkpoint_key, lease_token)
            )
            if not renewed:
                raise LegacyGrantCopyLeaseLost("The checkpoint lease expired before compensation.")

            verified_source = _load_verified_source_plaintext(
                allocation=allocation,
                source_store=source_store,
                master_key=master_key,
                page_count_verifier=page_count_verifier,
            )
            del verified_source

            target_ciphertext = _get_target_or_none(target_store, allocation.target_blob_key)
            if state["status"] == "compensated":
                if target_ciphertext is not None:
                    raise LegacyGrantCopyError(
                        "A target object reappeared after compensation; refusing to delete it."
                    )
                absent.append(allocation.target_blob_key)
            else:
                expected_digest = result.target_ciphertext_sha256
                if (
                    not isinstance(expected_digest, str)
                    or not hmac.compare_digest(state.get("target_ciphertext_sha256", ""), expected_digest)
                ):
                    raise LegacyGrantCopyError(
                        "Copy result digest does not match its immutable completed checkpoint."
                    )

                if target_ciphertext is None:
                    absent.append(allocation.target_blob_key)
                else:
                    _verify_target(
                        ciphertext=target_ciphertext,
                        allocation=allocation,
                        checkpoint=state,
                        master_key=master_key,
                        page_count_verifier=page_count_verifier,
                    )
                    renewed = (
                        renew_in_session(db, checkpoint_key, lease_token)
                        if use_caller_session and callable(renew_in_session)
                        else checkpoints.renew(checkpoint_key, lease_token)
                    )
                    if not renewed:
                        raise LegacyGrantCopyLeaseLost("The checkpoint lease expired before target deletion.")
                    target_store.delete_encrypted_blob(allocation.target_blob_key)
                    if _get_target_or_none(target_store, allocation.target_blob_key) is not None:
                        raise LegacyGrantCopyError("Target object still exists after exact-key compensation delete.")
                    deleted.append(allocation.target_blob_key)

                compensated_state = {**dict(state), "status": "compensated"}
                save_in_session = getattr(checkpoints, "save_in_session", None)
                if use_caller_session and callable(save_in_session):
                    save_in_session(db, checkpoint_key, compensated_state, lease_token)
                else:
                    checkpoints.save(checkpoint_key, compensated_state, lease_token)

            invalidate_storage_inventory(db)
            db.commit()
        except Exception:
            db.rollback()
            # A prior item may already have been deleted and committed. Force
            # the next writer to refresh the provider inventory after this error.
            try:
                invalidate_storage_inventory(db)
                db.commit()
            except Exception:
                db.rollback()
            raise
        finally:
            checkpoints.release(checkpoint_key, lease_token)

    return LegacyGrantCompensationResult(tuple(deleted), tuple(absent), skipped)


def copy_legacy_grant_objects_with_quota(
    *,
    db,
    plan: LegacyGrantMappingPlan,
    preflight: LegacyGrantStoragePreflight,
    source_store: EncryptedObjectStore,
    target_store: EncryptedObjectStore,
    checkpoints: LegacyGrantCopyCheckpointStore,
    master_key: bytes,
    page_count_verifier: Callable[[bytes], int],
    max_managed_bytes: int,
) -> tuple[LegacyGrantCopyResult, ...]:
    """Run the object-copy phase under the shared application storage quota lock.

    This reuses StorageQuotaLock, the same singleton transaction lock already
    used by normal uploads and prepared-page writes. A complete inventory is
    forced before reservation. New verified PUTs are accounted in that lock's
    transaction. If a PUT partially succeeds and a later step fails, rollback
    the counter and invalidate its cache so the next attempt re-inventories the
    actual object store before proceeding.

    Only encrypted object copies are performed. Legacy SQL rows and source
    objects remain untouched.
    """
    from app.source_blob_cleanup import (
        StorageQuotaExceeded,
        invalidate_storage_inventory,
        lock_storage_capacity,
        record_managed_storage_write,
    )

    if not isinstance(plan, LegacyGrantMappingPlan):
        raise LegacyGrantCopyError("A validated legacy grant mapping plan is required.")
    _validate_storage_preflight(preflight)
    if (
        isinstance(max_managed_bytes, bool)
        or not isinstance(max_managed_bytes, int)
        or not 1 <= max_managed_bytes <= preflight.max_managed_bytes
    ):
        raise LegacyGrantCopyError(
            "Runtime managed-storage cap must be a positive integer no greater than the validated preflight cap."
        )
    for allocation in plan.allocations:
        _validate_allocation(allocation)

    # This executor commits quota reconciliation on a capacity refusal and
    # commits/rolls back the quota transaction around object I/O. It must not
    # accidentally commit or roll back unrelated caller-owned SQL work.
    transaction_check = getattr(db, "in_transaction", None)
    if not callable(transaction_check) or transaction_check():
        raise LegacyGrantCopyError(
            "Legacy object-copy quota execution requires a clean SQLAlchemy Session with no active transaction."
        )

    source_keys = tuple(sorted({item.source_blob_key for item in plan.allocations}))
    if source_keys != preflight.source_blob_keys:
        raise LegacyGrantCopyError("Storage preflight does not match the complete source-object inventory.")
    pairs = tuple(sorted(
        (item.source_blob_key, item.target_blob_key)
        for item in plan.allocations if item.requires_reencryption
    ))
    if pairs != preflight.clone_source_target_pairs or len(pairs) != preflight.clone_object_count:
        raise LegacyGrantCopyError("Storage preflight does not match the complete mapping plan.")

    try:
        # Acquire and hold the shared lock before inspecting target keys. This
        # avoids a worker that waited behind another copy reserving bytes for an
        # object the first worker has already created and committed.
        invalidate_storage_inventory(db)
        db.flush()
        quota_lock = lock_storage_capacity(db, target_store, 0, max_managed_bytes)

        # The row lock now serializes target existence checks with every other
        # managed-object writer. Existing objects are already included in the
        # fresh inventory; only absent targets need incremental reservation.
        additional_bytes = 0
        for allocation in plan.allocations:
            if allocation.requires_reencryption:
                existing = _get_target_or_none(target_store, allocation.target_blob_key)
                if existing is None:
                    additional_bytes += allocation.file_size_bytes + 16
                del existing
        quota_lock = lock_storage_capacity(
            db, target_store, additional_bytes, max_managed_bytes
        )
    except StorageQuotaExceeded:
        # The fresh inventory is still valuable even though this batch was
        # rejected. Commit the measured counter/timestamp without writing an
        # object, then let the caller handle the quota refusal.
        db.commit()
        raise
    except Exception:
        db.rollback()
        try:
            invalidate_storage_inventory(db)
            db.commit()
        except Exception:
            db.rollback()
        raise

    try:
        results = copy_legacy_grant_objects(
            plan=plan,
            preflight=preflight,
            source_store=source_store,
            target_store=target_store,
            checkpoints=checkpoints,
            master_key=master_key,
            page_count_verifier=page_count_verifier,
        )
        for allocation, result in zip(plan.allocations, results, strict=True):
            if result.status == "copied_and_verified":
                record_managed_storage_write(quota_lock, allocation.file_size_bytes + 16)
        db.commit()
        return results
    except Exception:
        db.rollback()
        try:
            invalidate_storage_inventory(db)
            db.commit()
        except Exception:
            db.rollback()
        raise



def build_resource_limited_page_count_verifier(settings) -> Callable[[bytes], int]:
    """Adapt the application's isolated PDF worker for the synchronous copy runner.

    The verifier runs only when called from a thread without an active asyncio
    loop. The existing renderer creates a separate PDF worker with sanitized
    environment, stdin-only input, closed inherited descriptors, bounded CPU
    and memory, and a strict timeout.
    """
    from app.renderer import inspect_pdf_page_count

    if settings.MAX_PDF_UPLOAD_BYTES > MAX_LEGACY_PDF_BYTES:
        raise LegacyGrantCopyError("Migration PDF verifier exceeds the 20 MiB copy bound.")
    if settings.MAX_PDF_PAGES > MAX_LEGACY_PDF_PAGES:
        raise LegacyGrantCopyError("Migration PDF verifier exceeds the 100-page copy bound.")

    def verify(pdf_bytes: bytes) -> int:
        try:
            asyncio.get_running_loop()
        except RuntimeError:
            return asyncio.run(inspect_pdf_page_count(pdf_bytes, settings))
        raise LegacyGrantCopyError(
            "Run the legacy object-copy executor outside an active event loop or in a dedicated worker thread."
        )

    return verify
