"""Transactional SQL application of verified legacy-grant materialization rows.

The executor is an isolated migration primitive, not an API route or startup
hook. The caller must supply a freshly re-read source snapshot from the same
locked SQL transaction. It verifies that snapshot against the materializer's
SHA-256, applies the row mapping inside one savepoint, and never commits.
"""
from __future__ import annotations

from collections.abc import Mapping
from dataclasses import dataclass
from datetime import datetime, timezone
import re
from typing import Any

from sqlalchemy import insert, select, update
from sqlalchemy.orm import Session

from app.legacy_grant_materializer import (
    LegacyGrantMaterializationError,
    LegacyGrantTargetRows,
    fingerprint_legacy_grant_source_snapshot,
)


_SHA256_RE = re.compile(r"[0-9a-f]{64}")


class LegacyGrantApplyError(RuntimeError):
    """Raised when the verified target rows cannot be applied atomically."""


@dataclass(frozen=True)
class LegacyGrantApplyResult:
    inserted_documents: int
    updated_documents: int
    updated_rows: Mapping[str, int]
    preserved_audit_rows: int


def _rows_by_id(rows: tuple[Mapping[str, Any], ...], table: str) -> dict[str, Mapping[str, Any]]:
    if not isinstance(rows, tuple):
        raise LegacyGrantApplyError(f"{table} must be an immutable row tuple.")
    indexed: dict[str, Mapping[str, Any]] = {}
    for row in rows:
        if not isinstance(row, Mapping):
            raise LegacyGrantApplyError(f"{table} contains a non-mapping target row.")
        row_id = row.get("id")
        if not isinstance(row_id, str) or not row_id or row_id != row_id.strip():
            raise LegacyGrantApplyError(f"{table}.id is missing or invalid.")
        if row_id in indexed:
            raise LegacyGrantApplyError(f"{table} contains duplicate target IDs.")
        indexed[row_id] = row
    return indexed


def _same_value(left: Any, right: Any) -> bool:
    if isinstance(left, datetime) and isinstance(right, datetime):
        def utc(value: datetime) -> datetime:
            return value.replace(tzinfo=timezone.utc) if value.tzinfo is None else value.astimezone(timezone.utc)
        return utc(left) == utc(right)
    return left == right


def _validate_relationships(target_rows: LegacyGrantTargetRows) -> dict[str, dict[str, Mapping[str, Any]]]:
    collections = {
        "documents": _rows_by_id(target_rows.documents, "documents"),
        "activation_codes": _rows_by_id(target_rows.activation_codes, "activation_codes"),
        "device_bindings": _rows_by_id(target_rows.device_bindings, "device_bindings"),
        "auth_challenges": _rows_by_id(target_rows.auth_challenges, "auth_challenges"),
        "used_request_nonces": _rows_by_id(target_rows.used_request_nonces, "used_request_nonces"),
        "chat_conversations": _rows_by_id(target_rows.chat_conversations, "chat_conversations"),
        "chat_moderation_states": _rows_by_id(target_rows.chat_moderation_states, "chat_moderation_states"),
        "chat_message_requests": _rows_by_id(target_rows.chat_message_requests, "chat_message_requests"),
        "chat_messages": _rows_by_id(target_rows.chat_messages, "chat_messages"),
        "chat_reports": _rows_by_id(target_rows.chat_reports, "chat_reports"),
        "renewal_requests": _rows_by_id(target_rows.renewal_requests, "renewal_requests"),
        "access_events": _rows_by_id(target_rows.access_events, "access_events"),
        "vault_notifications": _rows_by_id(target_rows.vault_notifications, "vault_notifications"),
        "security_audit_events": _rows_by_id(target_rows.security_audit_events, "security_audit_events"),
    }
    document_ids = set(collections["documents"])
    activation_ids = set(collections["activation_codes"])
    binding_ids = set(collections["device_bindings"])
    conversation_ids = set(collections["chat_conversations"])
    message_request_ids = set(collections["chat_message_requests"])
    message_ids = set(collections["chat_messages"])

    active_documents: set[str] = set()
    for row in collections["device_bindings"].values():
        if row.get("document_id") not in document_ids:
            raise LegacyGrantApplyError("A DeviceBinding references a target Document absent from this batch.")
        if row.get("activation_code_id") not in activation_ids:
            raise LegacyGrantApplyError("A DeviceBinding references an activation code absent from this batch.")
        if row.get("is_revoked") is False:
            document_id = row["document_id"]
            if document_id in active_documents:
                raise LegacyGrantApplyError("The materialized batch contains multiple active devices for one Document.")
            active_documents.add(document_id)

    for row in collections["activation_codes"].values():
        if row.get("document_id") not in document_ids:
            raise LegacyGrantApplyError("An activation code references a target Document absent from this batch.")

    for row in collections["auth_challenges"].values():
        binding = collections["device_bindings"].get(row.get("device_id"))
        if binding is None or row.get("document_id") != binding.get("document_id"):
            raise LegacyGrantApplyError("An AuthChallenge does not match its exact target DeviceBinding.")

    for row in collections["used_request_nonces"].values():
        if row.get("device_id") not in binding_ids:
            raise LegacyGrantApplyError("A UsedRequestNonce references a DeviceBinding absent from this batch.")

    for table in ("chat_conversations", "chat_moderation_states"):
        for row in collections[table].values():
            if row.get("grant_id") not in binding_ids:
                raise LegacyGrantApplyError(f"{table} contains a grant reference outside this batch's target DeviceBindings.")

    for row in collections["chat_message_requests"].values():
        if row.get("conversation_id") not in conversation_ids:
            raise LegacyGrantApplyError("A ChatMessageRequest references a conversation absent from this batch.")

    for row in collections["chat_messages"].values():
        if row.get("conversation_id") not in conversation_ids:
            raise LegacyGrantApplyError("A ChatMessage references a conversation absent from this batch.")
        if row.get("message_request_id") is not None and row.get("message_request_id") not in message_request_ids:
            raise LegacyGrantApplyError("A ChatMessage references a request absent from this batch.")

    for row in collections["chat_reports"].values():
        if row.get("conversation_id") not in conversation_ids:
            raise LegacyGrantApplyError("A ChatReport references a conversation absent from this batch.")
        if row.get("message_id") is not None and row.get("message_id") not in message_ids:
            raise LegacyGrantApplyError("A ChatReport references a message absent from this batch.")

    for row in collections["renewal_requests"].values():
        if row.get("document_id") not in document_ids or row.get("device_id") not in binding_ids:
            raise LegacyGrantApplyError("A RenewalRequest references a target Document or DeviceBinding absent from this batch.")

    for row in collections["vault_notifications"].values():
        if row.get("device_id") not in binding_ids:
            raise LegacyGrantApplyError("A VaultNotification references a DeviceBinding absent from this batch.")
        related_id = row.get("related_id")
        if related_id is not None and related_id in document_ids:
            continue

    for row in collections["access_events"].values():
        if row.get("document_id") is not None and row.get("document_id") not in document_ids:
            raise LegacyGrantApplyError("An AccessEvent references a Document absent from this batch.")

    return collections


def _update_existing(db: Session, model, row: Mapping[str, Any], table: str) -> None:
    row_id = row["id"]
    result = db.execute(
        update(model)
        .where(model.id == row_id)
        .values(**dict(row))
        .returning(model.id)
    ).scalar_one_or_none()
    if result is None:
        raise LegacyGrantApplyError(f"{table} row {row_id} disappeared after the source snapshot was verified.")


def _preserve_immutable_audit_rows(db: Session, model, rows: Mapping[str, Mapping[str, Any]]) -> int:
    preserved = 0
    for row_id, values in rows.items():
        existing = db.execute(
            select(model)
            .where(model.id == row_id)
            .execution_options(populate_existing=True)
        ).scalar_one_or_none()
        if existing is None:
            db.execute(insert(model).values(**dict(values)))
            continue
        for field, expected in values.items():
            if not _same_value(getattr(existing, field), expected):
                raise LegacyGrantApplyError(
                    f"Immutable SecurityAuditEvent {row_id} differs from the verified source snapshot."
                )
        preserved += 1
    return preserved


def apply_legacy_grant_target_rows(
    db: Session,
    *,
    current_source_rows: Mapping[str, Any],
    target_rows: LegacyGrantTargetRows,
) -> LegacyGrantApplyResult:
    """Apply a whole materialized batch inside a nested transaction; never commit.

    `current_source_rows` must be freshly re-read by the caller from the same
    transaction after locking the legacy source rows. The exact snapshot SHA-256
    must equal the one embedded in `target_rows`; a stale preflight cannot be
    applied after any grant, device, nonce, notification or audit row changes.

    Source Documents are updated in place for the deterministic keeper grant.
    Every cloned target Document must be absent and is inserted once. All
    dependent rows are updated in place using their stable IDs. Audit rows are
    immutable: existing rows must exactly match, or they are inserted if absent.
    A single savepoint encloses every write so any missing row, collision, FK
    failure or injected error rolls back the complete batch. Caller commit and
    rollback remain entirely caller-controlled.
    """
    if not isinstance(db, Session):
        raise LegacyGrantApplyError("A SQLAlchemy Session is required.")
    if not isinstance(target_rows, LegacyGrantTargetRows):
        raise LegacyGrantApplyError("A complete LegacyGrantTargetRows materialization is required.")
    if not isinstance(current_source_rows, Mapping):
        raise LegacyGrantApplyError("A freshly re-read source snapshot mapping is required.")
    expected_digest = target_rows.source_snapshot_sha256
    if not isinstance(expected_digest, str) or _SHA256_RE.fullmatch(expected_digest) is None:
        raise LegacyGrantApplyError("The materialized source snapshot SHA-256 is invalid.")
    normalized_source_rows: dict[str, tuple[Mapping[str, Any], ...]] = {}
    try:
        for table, table_rows in current_source_rows.items():
            if isinstance(table_rows, (str, bytes, Mapping)):
                raise LegacyGrantApplyError(f"Current source table {table} must be an iterable of row mappings.")
            normalized_source_rows[table] = tuple(table_rows)
        actual_digest = fingerprint_legacy_grant_source_snapshot(normalized_source_rows)
    except LegacyGrantApplyError:
        raise
    except (LegacyGrantMaterializationError, TypeError) as exc:
        raise LegacyGrantApplyError("The current source snapshot cannot be validated.") from exc
    if actual_digest != expected_digest:
        raise LegacyGrantApplyError("The current source snapshot changed after materialization; rebuild the mapping plan.")

    collections = _validate_relationships(target_rows)
    legacy_document_ids = {
        row.get("id")
        for row in normalized_source_rows.get("documents", ())
        if isinstance(row, Mapping)
    }
    if not legacy_document_ids:
        raise LegacyGrantApplyError("The source snapshot contains no legacy Document identities.")

    from app.models import (
        AccessEvent,
        ActivationCode,
        AuthChallenge,
        DeviceBinding,
        Document,
        RenewalRequest,
        SecurityAuditEvent,
        UsedRequestNonce,
        VaultNotification,
    )
    from app.chat_models import (
        ChatConversation,
        ChatMessage,
        ChatMessageRequest,
        ChatModerationState,
        ChatReport,
    )

    inserted_documents = 0
    updated_documents = 0
    updated_counts: dict[str, int] = {}
    preserved_audit_rows = 0

    # Explicit no-op DML starts a real SQLite outer transaction before the
    # SAVEPOINT. Without it sqlite3 legacy transaction mode may release an
    # outermost savepoint as a commit that cannot be rolled back by Session.
    if db.get_bind().dialect.name == "sqlite":
        db.execute(
            update(Document)
            .where(Document.id == "__folio_legacy_grant_apply_noop__")
            .values(title=Document.title)
        )

    with db.begin_nested():
        for row_id, values in collections["documents"].items():
            if row_id in legacy_document_ids:
                _update_existing(db, Document, values, "documents")
                updated_documents += 1
            else:
                existing = db.execute(
                    select(Document.id).where(Document.id == row_id)
                ).scalar_one_or_none()
                if existing is not None:
                    raise LegacyGrantApplyError(
                        f"Cloned target Document {row_id} already exists outside this source snapshot."
                    )
                db.execute(insert(Document).values(**dict(values)))
                inserted_documents += 1

        model_map = (
            ("activation_codes", ActivationCode),
            ("device_bindings", DeviceBinding),
            ("auth_challenges", AuthChallenge),
            ("used_request_nonces", UsedRequestNonce),
            ("chat_conversations", ChatConversation),
            ("chat_moderation_states", ChatModerationState),
            ("chat_message_requests", ChatMessageRequest),
            ("chat_messages", ChatMessage),
            ("chat_reports", ChatReport),
            ("renewal_requests", RenewalRequest),
            ("access_events", AccessEvent),
            ("vault_notifications", VaultNotification),
        )
        for table, model in model_map:
            count = 0
            for values in collections[table].values():
                _update_existing(db, model, values, table)
                count += 1
            updated_counts[table] = count

        preserved_audit_rows = _preserve_immutable_audit_rows(
            db,
            SecurityAuditEvent,
            collections["security_audit_events"],
        )
        db.flush()

    return LegacyGrantApplyResult(
        inserted_documents=inserted_documents,
        updated_documents=updated_documents,
        updated_rows=updated_counts,
        preserved_audit_rows=preserved_audit_rows,
    )
