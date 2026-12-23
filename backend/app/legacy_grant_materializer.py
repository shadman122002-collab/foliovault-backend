"""Pure, fail-closed materialization of target ORM rows for legacy grants.

This module transforms one consistent, sanitized legacy read snapshot plus a
complete, verified encrypted-object-copy result set into target ORM-compatible
row dictionaries. It performs no database, object-store, filesystem or network
I/O and never commits a transaction. The caller must atomically write the
returned rows together with the provenance archive and its own reconciliation
checks.
"""
from __future__ import annotations

import base64
import binascii
from collections.abc import Iterable, Mapping
from dataclasses import dataclass
from datetime import date, datetime
from decimal import Decimal
import hashlib
import json
import math
import re
from typing import Any
from uuid import UUID

from app.legacy_grant_copy import LegacyGrantCopyResult
from app.legacy_grant_mapping import LegacyGrantMappingPlan, build_legacy_grant_mapping_plan


_SHA256_RE = re.compile(r"[0-9a-f]{64}")
_ATTESTATION_STATES = {"LEGACY_TRUSTED", "VERIFIED_TEE", "VERIFIED_STRONGBOX"}

_REQUIRED_TABLES = {
    "documents",
    "recipient_grants",
    "activation_codes",
    "device_bindings",
    "auth_challenges",
    "used_request_nonces",
}
_OPTIONAL_TABLES = {
    "chat_conversations",
    "chat_moderation_states",
    "chat_message_requests",
    "chat_messages",
    "chat_reports",
    "renewal_requests",
    "access_events",
    "vault_notifications",
    "security_audit_events",
    # Preserved-only identity/security state. These rows contribute to the exact
    # source snapshot hash but are never materialized or updated by grant mapping.
    "owner_credentials",
    "owner_sessions",
    "owner_mfa_recovery_codes",
    "device_attestation_challenges",
    "global_device_bans",
}
_PLANNER_TABLES = _REQUIRED_TABLES | {
    "chat_conversations",
    "chat_moderation_states",
    "chat_message_requests",
    "chat_messages",
    "chat_reports",
    "renewal_requests",
    "access_events",
}
_ALLOWED_TABLES = _REQUIRED_TABLES | _OPTIONAL_TABLES


class LegacyGrantMaterializationError(ValueError):
    """Raised when snapshot rows cannot be transformed without loss or inference."""


@dataclass(frozen=True)
class LegacyGrantTargetRows:
    documents: tuple[Mapping[str, Any], ...]
    activation_codes: tuple[Mapping[str, Any], ...]
    device_bindings: tuple[Mapping[str, Any], ...]
    auth_challenges: tuple[Mapping[str, Any], ...]
    used_request_nonces: tuple[Mapping[str, Any], ...]
    chat_conversations: tuple[Mapping[str, Any], ...]
    chat_moderation_states: tuple[Mapping[str, Any], ...]
    chat_message_requests: tuple[Mapping[str, Any], ...]
    chat_messages: tuple[Mapping[str, Any], ...]
    chat_reports: tuple[Mapping[str, Any], ...]
    renewal_requests: tuple[Mapping[str, Any], ...]
    access_events: tuple[Mapping[str, Any], ...]
    vault_notifications: tuple[Mapping[str, Any], ...]
    security_audit_events: tuple[Mapping[str, Any], ...]
    source_snapshot_sha256: str


def _canonical_snapshot_value(value: Any) -> Any:
    if value is None or type(value) in (str, int, bool):
        return value
    if isinstance(value, datetime):
        return {"__datetime__": value.isoformat()}
    if isinstance(value, date):
        return {"__date__": value.isoformat()}
    if isinstance(value, Decimal):
        if not value.is_finite():
            raise LegacyGrantMaterializationError("Source snapshot contains a non-finite decimal value.")
        return {"__decimal__": str(value)}
    if isinstance(value, UUID):
        return {"__uuid__": str(value)}
    if isinstance(value, (bytes, bytearray, memoryview)):
        return {"__bytes_b64__": base64.b64encode(bytes(value)).decode("ascii")}
    if isinstance(value, float):
        if not math.isfinite(value):
            raise LegacyGrantMaterializationError("Source snapshot contains a non-finite floating-point value.")
        return {"__float__": value.hex()}
    if isinstance(value, Mapping):
        if any(not isinstance(key, str) for key in value):
            raise LegacyGrantMaterializationError("Source snapshot contains a non-string mapping key.")
        return {key: _canonical_snapshot_value(value[key]) for key in sorted(value)}
    if isinstance(value, (tuple, list)):
        return [_canonical_snapshot_value(item) for item in value]
    raise LegacyGrantMaterializationError(
        f"Source snapshot contains unsupported value type {type(value).__name__}."
    )


def _fingerprint_indexed_source_rows(
    rows: Mapping[str, Mapping[str, Mapping[str, Any]]],
) -> str:
    payload = {
        table: [
            {
                key: _canonical_snapshot_value(value)
                for key, value in sorted(row.items())
            }
            for _row_id, row in sorted(table_rows.items())
        ]
        for table, table_rows in sorted(rows.items())
    }
    encoded = json.dumps(
        payload,
        sort_keys=True,
        separators=(",", ":"),
        ensure_ascii=False,
    ).encode("utf-8")
    return hashlib.sha256(encoded).hexdigest()


def fingerprint_legacy_grant_source_snapshot(
    source_rows: Mapping[str, Iterable[Mapping[str, Any]]],
) -> str:
    """Return a deterministic SHA-256 for every supplied source row/table."""
    return _fingerprint_indexed_source_rows(_source_rows(source_rows))


def _text(value: Any, field: str, maximum: int | None = None) -> str:
    if not isinstance(value, str) or not value or value != value.strip():
        raise LegacyGrantMaterializationError(f"{field} must be a non-empty trimmed string.")
    if maximum is not None and len(value) > maximum:
        raise LegacyGrantMaterializationError(f"{field} exceeds its target database size limit.")
    return value


def _nullable_text(value: Any, field: str, maximum: int | None = None) -> str | None:
    if value is None:
        return None
    return _text(value, field, maximum)


def _boolean(value: Any, field: str) -> bool:
    if not isinstance(value, bool):
        raise LegacyGrantMaterializationError(f"{field} must be a boolean.")
    return value


def _required(row: Mapping[str, Any], field: str, table: str) -> Any:
    if field not in row or row[field] is None:
        raise LegacyGrantMaterializationError(f"{table}.{field} is missing.")
    return row[field]


def _index_rows(
    rows: Iterable[Mapping[str, Any]],
    table: str,
) -> dict[str, Mapping[str, Any]]:
    if isinstance(rows, (str, bytes, Mapping)):
        raise LegacyGrantMaterializationError(f"{table} rows must be an iterable of row mappings.")
    indexed: dict[str, Mapping[str, Any]] = {}
    try:
        iterator = iter(rows)
    except TypeError as exc:
        raise LegacyGrantMaterializationError(f"{table} rows are not iterable.") from exc
    for row in iterator:
        if not isinstance(row, Mapping):
            raise LegacyGrantMaterializationError(f"{table} contains a non-mapping row.")
        row_id = _text(row.get("id"), f"{table}.id", 36)
        if row_id in indexed:
            raise LegacyGrantMaterializationError(f"{table} contains duplicate row IDs.")
        indexed[row_id] = row
    return indexed


def _expect_exact_ids(actual: set[str], expected: set[str], table: str) -> None:
    if actual != expected:
        missing = sorted(expected - actual)
        extra = sorted(actual - expected)
        detail = []
        if missing:
            detail.append("missing IDs: " + ", ".join(missing[:4]))
        if extra:
            detail.append("unexpected IDs: " + ", ".join(extra[:4]))
        raise LegacyGrantMaterializationError(
            f"{table} rows do not exactly cover the mapping plan ({'; '.join(detail)})."
        )


def _decode_canonical_b64(value: Any, expected_length: int, field: str) -> str:
    raw = _text(value, field, 1024)
    try:
        decoded = base64.b64decode(raw, validate=True)
    except (binascii.Error, ValueError) as exc:
        raise LegacyGrantMaterializationError(f"{field} is not valid Base64.") from exc
    if len(decoded) != expected_length or base64.b64encode(decoded).decode("ascii") != raw:
        raise LegacyGrantMaterializationError(f"{field} has an invalid encoded length or canonical form.")
    return raw


def _validate_copy_result(
    allocation,
    result: LegacyGrantCopyResult,
) -> None:
    if not isinstance(result, LegacyGrantCopyResult):
        raise LegacyGrantMaterializationError("Every copy result must use the typed verified-copy contract.")
    if (
        result.legacy_grant_id != allocation.legacy_grant_id
        or result.target_document_id != allocation.target_document_id
        or result.target_blob_key != allocation.target_blob_key
    ):
        raise LegacyGrantMaterializationError("A verified copy result does not match its exact grant allocation.")
    if allocation.requires_reencryption:
        if result.status not in {"copied_and_verified", "resumed_and_verified", "already_verified"}:
            raise LegacyGrantMaterializationError("A cloned grant has no completed, read-back-verified object copy.")
    elif result.status != "source_retained_and_verified":
        raise LegacyGrantMaterializationError("A retained source object has not been authenticated and verified.")

    digest = result.target_ciphertext_sha256
    if not isinstance(digest, str) or _SHA256_RE.fullmatch(digest) is None:
        raise LegacyGrantMaterializationError("Verified object result has an invalid ciphertext SHA-256 digest.")
    _decode_canonical_b64(result.target_wrapped_dek_b64, 48, "target_wrapped_dek_b64")
    _decode_canonical_b64(result.target_dek_nonce_b64, 12, "target_dek_nonce_b64")
    _decode_canonical_b64(result.target_pdf_nonce_b64, 12, "target_pdf_nonce_b64")


def _source_rows(source_rows: Mapping[str, Iterable[Mapping[str, Any]]]) -> dict[str, dict[str, Mapping[str, Any]]]:
    if not isinstance(source_rows, Mapping):
        raise LegacyGrantMaterializationError("source_rows must be a table-name-to-rows mapping.")
    unknown = set(source_rows) - _ALLOWED_TABLES
    missing = _REQUIRED_TABLES - set(source_rows)
    if unknown:
        raise LegacyGrantMaterializationError(
            "Unsupported source tables require an explicit mapping/archive policy: "
            + ", ".join(sorted(unknown))
        )
    if missing:
        raise LegacyGrantMaterializationError(
            "Required production-lineage tables are missing from the snapshot: "
            + ", ".join(sorted(missing))
        )
    return {
        table: _index_rows(source_rows.get(table, ()), table)
        for table in sorted(_ALLOWED_TABLES)
    }


def build_legacy_grant_target_rows(
    *,
    plan: LegacyGrantMappingPlan,
    source_rows: Mapping[str, Iterable[Mapping[str, Any]]],
    copy_results: tuple[LegacyGrantCopyResult, ...],
) -> LegacyGrantTargetRows:
    """Build complete target row dictionaries or fail before returning any.

    Core identity sets must exactly match the plan. Existing IDs, authorization
    states, replay nonces, conversation/message/report IDs and timestamps are
    preserved. The one legacy RecipientGrant identity is converted into one
    target Document plus a separate provenance row written by
    `record_verified_legacy_grant_provenance`.

    No absent chat/renewal/access-event/notification/audit table is invented.
    If one is present, every row is preserved. Notification device/document
    references are resolved from the exact binding; security-audit subjects are
    preserved as immutable snapshots. Unrecognized tables abort rather than
    being silently dropped.
    """
    if not isinstance(plan, LegacyGrantMappingPlan):
        raise LegacyGrantMaterializationError("A validated legacy grant mapping plan is required.")
    if not isinstance(copy_results, tuple):
        raise LegacyGrantMaterializationError("copy_results must be the complete ordered result tuple.")

    rows = _source_rows(source_rows)

    # Re-run the pure planner against the exact supplied table snapshot. This
    # catches a stale/tampered plan (for example a changed grant revocation,
    # activation state, device link, nonce reference or chat attribution)
    # before any target rows are returned for SQL insertion.
    snapshot_for_replan = {
        table: tuple(rows[table].values())
        for table in sorted(_PLANNER_TABLES)
    }
    source_snapshot_sha256 = _fingerprint_indexed_source_rows(rows)
    target_document_to_grant = {
        allocation.target_document_id: allocation.legacy_grant_id
        for allocation in plan.allocations
    }
    explicit_access_event_grant_by_event: dict[str, str] = {}
    for event_id, target_document_id in plan.access_event_targets.items():
        if target_document_id is None:
            continue
        grant_id = target_document_to_grant.get(target_document_id)
        if grant_id is None:
            raise LegacyGrantMaterializationError(
                "The mapping plan contains an access-event target without a corresponding recipient grant."
            )
        explicit_access_event_grant_by_event[event_id] = grant_id
    try:
        current_plan = build_legacy_grant_mapping_plan(
            **snapshot_for_replan,
            explicit_keeper_grant_by_document=dict(plan.keeper_grant_by_document),
            explicit_access_event_grant_by_event=explicit_access_event_grant_by_event,
        )
    except Exception as exc:
        raise LegacyGrantMaterializationError(
            "The supplied source snapshot no longer satisfies the legacy mapping planner."
        ) from exc
    if current_plan != plan:
        raise LegacyGrantMaterializationError(
            "The supplied source snapshot does not match the exact mapping plan that was reviewed."
        )

    allocations = {item.legacy_grant_id: item for item in plan.allocations}
    if not allocations or len(allocations) != len(plan.allocations):
        raise LegacyGrantMaterializationError("The mapping plan is empty or contains duplicate legacy grant IDs.")
    _expect_exact_ids(
        set(rows["documents"]),
        {item.legacy_document_id for item in plan.allocations},
        "documents",
    )
    _expect_exact_ids(set(rows["recipient_grants"]), set(allocations), "recipient_grants")
    copy_by_grant: dict[str, LegacyGrantCopyResult] = {}
    for result in copy_results:
        if not isinstance(result, LegacyGrantCopyResult):
            raise LegacyGrantMaterializationError("Every copy result must use the typed verified-copy contract.")
        if result.legacy_grant_id in copy_by_grant:
            raise LegacyGrantMaterializationError("copy_results contains duplicate legacy grant IDs.")
        copy_by_grant[result.legacy_grant_id] = result
    _expect_exact_ids(set(copy_by_grant), set(allocations), "copy_results")
    for grant_id, allocation in allocations.items():
        _validate_copy_result(allocation, copy_by_grant[grant_id])

    # One independent canonical Document row for every legacy grant.
    document_rows: list[Mapping[str, Any]] = []
    for allocation in plan.allocations:
        copied = copy_by_grant[allocation.legacy_grant_id]
        source_document = rows["documents"][allocation.legacy_document_id]
        source_enabled = _boolean(_required(source_document, "is_enabled", "documents"), "documents.is_enabled")
        if source_enabled != allocation.document_is_enabled:
            raise LegacyGrantMaterializationError("Document enabled state changed after the mapping plan was built.")
        document_rows.append({
            "id": allocation.target_document_id,
            "folder_id": None,
            "title": _text(allocation.document_title, "documents.title", 180),
            "recipient_label": _text(allocation.recipient_label, "recipient_grants.recipient_label", 120),
            "owner_note": allocation.owner_note,
            "blob_key": copied.target_blob_key,
            "wrapped_dek_b64": copied.target_wrapped_dek_b64,
            "dek_nonce_b64": copied.target_dek_nonce_b64,
            "pdf_nonce_b64": copied.target_pdf_nonce_b64,
            "file_size_bytes": allocation.file_size_bytes,
            "page_count": allocation.page_count,
            "plaintext_sha256": allocation.plaintext_sha256.lower(),
            "is_enabled": allocation.document_is_enabled,
            # Legacy grants have no canonical document-level ban. Per-device
            # revocation is preserved separately on DeviceBinding rows below.
            "is_recipient_banned": False,
            "recipient_banned_at": None,
            "recipient_ban_reason": None,
            "global_ban_recovery_fingerprint": None,
            "created_at": allocation.document_created_at,
        })

    activation_ids = set(rows["activation_codes"])
    _expect_exact_ids(activation_ids, set(plan.activation_code_targets), "activation_codes")
    activation_rows: list[Mapping[str, Any]] = []
    for activation_id, source in rows["activation_codes"].items():
        code_hash = _text(_required(source, "code_hash", "activation_codes"), "activation_codes.code_hash", 64)
        activation_ref = _text(_required(source, "activation_ref", "activation_codes"), "activation_codes.activation_ref", 24)
        activation_rows.append({
            "id": activation_id,
            "document_id": plan.activation_code_targets[activation_id],
            "code_hash": code_hash,
            "activation_ref": activation_ref,
            "required_key_fingerprint": source.get("required_key_fingerprint"),
            "is_consumed": _boolean(plan.activation_code_consumed_targets[activation_id], "activation code consumed state"),
            "is_invalidated": _boolean(plan.activation_code_invalidated_targets[activation_id], "activation code invalidated state"),
            "consumed_at": source.get("consumed_at"),
            "expires_at": _required(source, "expires_at", "activation_codes"),
            "created_at": _required(source, "created_at", "activation_codes"),
        })

    binding_ids = set(rows["device_bindings"])
    _expect_exact_ids(binding_ids, set(plan.device_binding_targets), "device_bindings")
    binding_rows: list[Mapping[str, Any]] = []
    for binding_id, source in rows["device_bindings"].items():
        key_status = source.get("key_attestation_status", "LEGACY_TRUSTED")
        if key_status not in _ATTESTATION_STATES:
            raise LegacyGrantMaterializationError("device_bindings contains an unknown key-attestation state.")
        revoked = _boolean(plan.device_binding_revoked_targets[binding_id], "device binding revocation state")
        source_activation_id = _text(_required(source, "activation_code_id", "device_bindings"), "device_bindings.activation_code_id", 36)
        if source_activation_id not in rows["activation_codes"]:
            raise LegacyGrantMaterializationError("device_bindings references a missing activation code.")
        activation_ref = _text(_required(source, "activation_ref", "device_bindings"), "device_bindings.activation_ref", 24)
        if activation_ref != rows["activation_codes"][source_activation_id].get("activation_ref"):
            raise LegacyGrantMaterializationError("device binding activation reference does not match its original activation code.")
        binding_rows.append({
            "id": binding_id,
            "document_id": plan.device_binding_targets[binding_id],
            "activation_code_id": source_activation_id,
            "activation_ref": activation_ref,
            "public_key_spki_b64": _text(_required(source, "public_key_spki_b64", "device_bindings"), "device_bindings.public_key_spki_b64"),
            "key_fingerprint": _text(_required(source, "key_fingerprint", "device_bindings"), "device_bindings.key_fingerprint", 64),
            "key_algorithm": _text(_required(source, "key_algorithm", "device_bindings"), "device_bindings.key_algorithm", 48),
            "key_security_level": source.get("key_security_level") or "UNKNOWN",
            "device_label": _text(_required(source, "device_label", "device_bindings"), "device_bindings.device_label", 120),
            "is_revoked": revoked,
            "key_attestation_status": key_status,
            "is_global_ban_recovery_pending": False,
            "global_ban_recovery_confirmed_at": None,
            "revoked_at": plan.device_binding_revoked_at_targets[binding_id],
            "is_document_banned": _boolean(source.get("is_document_banned", False), "device_bindings.is_document_banned"),
            "document_banned_at": source.get("document_banned_at"),
            "document_ban_reason": source.get("document_ban_reason"),
            "last_seen_at": source.get("last_seen_at"),
            "access_expires_at": _required(source, "access_expires_at", "device_bindings"),
            "created_at": _required(source, "created_at", "device_bindings"),
        })

    challenge_ids = set(rows["auth_challenges"])
    _expect_exact_ids(challenge_ids, set(plan.challenge_targets), "auth_challenges")
    challenge_rows: list[Mapping[str, Any]] = []
    for challenge_id, source in rows["auth_challenges"].items():
        challenge_rows.append({
            "id": challenge_id,
            "device_id": _text(_required(source, "device_id", "auth_challenges"), "auth_challenges.device_id", 36),
            "document_id": plan.challenge_targets[challenge_id],
            "nonce_b64": _text(_required(source, "nonce_b64", "auth_challenges"), "auth_challenges.nonce_b64", 96),
            "is_used": _boolean(_required(source, "is_used", "auth_challenges"), "auth_challenges.is_used"),
            "expires_at": _required(source, "expires_at", "auth_challenges"),
            "created_at": _required(source, "created_at", "auth_challenges"),
        })

    nonce_rows: list[Mapping[str, Any]] = []
    nonce_device_ids = set(plan.preserved_nonce_device_ids)
    for nonce_id, source in rows["used_request_nonces"].items():
        device_id = _text(_required(source, "device_id", "used_request_nonces"), "used_request_nonces.device_id", 36)
        if device_id not in nonce_device_ids:
            raise LegacyGrantMaterializationError("A request nonce is not attached to a preserved device binding.")
        nonce_rows.append({
            "id": nonce_id,
            "device_id": device_id,
            "nonce": _text(_required(source, "nonce", "used_request_nonces"), "used_request_nonces.nonce", 128),
            "expires_at": _required(source, "expires_at", "used_request_nonces"),
            "created_at": _required(source, "created_at", "used_request_nonces"),
        })

    conversation_rows: list[Mapping[str, Any]] = []
    _expect_exact_ids(set(rows["chat_conversations"]), set(plan.conversation_device_targets), "chat_conversations")
    for conversation_id, source in rows["chat_conversations"].items():
        conversation_rows.append({
            "id": conversation_id,
            "grant_id": plan.conversation_device_targets[conversation_id],
            "owner_last_active_at": source.get("owner_last_active_at"),
            "recipient_last_active_at": source.get("recipient_last_active_at"),
            "is_closed": _boolean(source.get("is_closed", False), "chat_conversations.is_closed"),
            "closed_by_role": source.get("closed_by_role"),
            "closed_at": source.get("closed_at"),
            "blocked_by_owner": _boolean(source.get("blocked_by_owner", False), "chat_conversations.blocked_by_owner"),
            "blocked_by_recipient": _boolean(source.get("blocked_by_recipient", False), "chat_conversations.blocked_by_recipient"),
            "created_at": _required(source, "created_at", "chat_conversations"),
            "updated_at": _required(source, "updated_at", "chat_conversations"),
        })

    moderation_rows: list[Mapping[str, Any]] = []
    _expect_exact_ids(set(rows["chat_moderation_states"]), set(plan.moderation_device_targets), "chat_moderation_states")
    for moderation_id, source in rows["chat_moderation_states"].items():
        moderation_rows.append({
            "id": moderation_id,
            "grant_id": plan.moderation_device_targets[moderation_id],
            "sender_role": _text(_required(source, "sender_role", "chat_moderation_states"), "chat_moderation_states.sender_role", 16),
            "violation_count": _required(source, "violation_count", "chat_moderation_states"),
            "permanently_banned": _boolean(_required(source, "permanently_banned", "chat_moderation_states"), "chat_moderation_states.permanently_banned"),
            "device_key_fingerprint": source.get("device_key_fingerprint"),
            "created_at": _required(source, "created_at", "chat_moderation_states"),
            "updated_at": _required(source, "updated_at", "chat_moderation_states"),
        })

    message_request_rows: list[Mapping[str, Any]] = []
    _expect_exact_ids(set(rows["chat_message_requests"]), set(plan.message_request_conversation_targets), "chat_message_requests")
    for request_id, source in rows["chat_message_requests"].items():
        message_request_rows.append({
            "id": request_id,
            "conversation_id": plan.message_request_conversation_targets[request_id],
            "sender_role": _text(_required(source, "sender_role", "chat_message_requests"), "chat_message_requests.sender_role", 16),
            "status": _text(_required(source, "status", "chat_message_requests"), "chat_message_requests.status", 24),
            "reviewed_by_role": source.get("reviewed_by_role"),
            "reviewed_at": source.get("reviewed_at"),
            "created_at": _required(source, "created_at", "chat_message_requests"),
        })

    message_rows: list[Mapping[str, Any]] = []
    _expect_exact_ids(set(rows["chat_messages"]), set(plan.chat_message_conversation_targets), "chat_messages")
    for message_id, source in rows["chat_messages"].items():
        message_rows.append({
            "id": message_id,
            "conversation_id": plan.chat_message_conversation_targets[message_id],
            "message_request_id": source.get("message_request_id"),
            "sender_role": _text(_required(source, "sender_role", "chat_messages"), "chat_messages.sender_role", 16),
            "sender_label": _text(_required(source, "sender_label", "chat_messages"), "chat_messages.sender_label", 120),
            "body": _text(_required(source, "body", "chat_messages"), "chat_messages.body"),
            "moderation_status": _text(_required(source, "moderation_status", "chat_messages"), "chat_messages.moderation_status", 24),
            "moderation_reason": source.get("moderation_reason"),
            "read_at": source.get("read_at"),
            "created_at": _required(source, "created_at", "chat_messages"),
        })

    report_rows: list[Mapping[str, Any]] = []
    _expect_exact_ids(set(rows["chat_reports"]), set(plan.chat_report_conversation_targets), "chat_reports")
    for report_id, source in rows["chat_reports"].items():
        report_rows.append({
            "id": report_id,
            "conversation_id": plan.chat_report_conversation_targets[report_id],
            "message_id": source.get("message_id"),
            "reporter_role": _text(_required(source, "reporter_role", "chat_reports"), "chat_reports.reporter_role", 16),
            "category": _text(_required(source, "category", "chat_reports"), "chat_reports.category", 32),
            "details": source.get("details", ""),
            "status": source.get("status", "open"),
            "review_note": source.get("review_note", ""),
            "reviewed_by_owner_session_id": source.get("reviewed_by_owner_session_id"),
            "reviewed_at": source.get("reviewed_at"),
            "created_at": _required(source, "created_at", "chat_reports"),
        })

    renewal_rows: list[Mapping[str, Any]] = []
    _expect_exact_ids(set(rows["renewal_requests"]), set(plan.renewal_document_targets), "renewal_requests")
    for renewal_id, source in rows["renewal_requests"].items():
        renewal_rows.append({
            "id": renewal_id,
            "device_id": _text(_required(source, "device_id", "renewal_requests"), "renewal_requests.device_id", 36),
            "document_id": plan.renewal_document_targets[renewal_id],
            "status": _text(_required(source, "status", "renewal_requests"), "renewal_requests.status", 16),
            "requested_at": _required(source, "requested_at", "renewal_requests"),
            "decision_deadline": _required(source, "decision_deadline", "renewal_requests"),
            "decided_at": source.get("decided_at"),
            "approved_until": source.get("approved_until"),
            "decided_by_owner_session_id": source.get("decided_by_owner_session_id"),
        })

    access_rows: list[Mapping[str, Any]] = []
    _expect_exact_ids(set(rows["access_events"]), set(plan.access_event_targets), "access_events")
    for event_id, source in rows["access_events"].items():
        access_rows.append({
            "id": event_id,
            "document_id": plan.access_event_targets[event_id],
            "document_title": _text(_required(source, "document_title", "access_events"), "access_events.document_title", 180),
            "recipient_label": source.get("recipient_label"),
            "event_type": _text(_required(source, "event_type", "access_events"), "access_events.event_type", 48),
            "device_id": source.get("device_id"),
            "device_label": source.get("device_label"),
            "activation_ref": source.get("activation_ref"),
            "created_at": _required(source, "created_at", "access_events"),
        })

    # Resolve notifications that point at a legacy document through their
    # exact stable DeviceBinding. If a related_id names a legacy grant instead,
    # require that its grant owns that notification device; the canonical
    # related target is then that grant's independently allocated Document.
    grant_to_target_document = {
        allocation.legacy_grant_id: allocation.target_document_id
        for allocation in plan.allocations
    }
    binding_to_source_grant = {
        binding_id: _text(binding.get("grant_id"), "device_bindings.grant_id", 36)
        for binding_id, binding in rows["device_bindings"].items()
    }
    notification_rows: list[Mapping[str, Any]] = []
    for notification_id, source in rows["vault_notifications"].items():
        device_id = _text(_required(source, "device_id", "vault_notifications"), "vault_notifications.device_id", 36)
        if device_id not in plan.device_binding_targets:
            raise LegacyGrantMaterializationError("A notification references a device outside the exact mapping plan.")
        related_id = _nullable_text(source.get("related_id"), "vault_notifications.related_id", 36)
        if related_id in {item.legacy_document_id for item in plan.allocations}:
            related_id = plan.device_binding_targets[device_id]
        elif related_id in grant_to_target_document:
            if binding_to_source_grant.get(device_id) != related_id:
                raise LegacyGrantMaterializationError(
                    "A notification grant reference does not match its exact DeviceBinding."
                )
            related_id = grant_to_target_document[related_id]
        notification_rows.append({
            "id": notification_id,
            "device_id": device_id,
            "audience": _text(_required(source, "audience", "vault_notifications"), "vault_notifications.audience", 12),
            "notification_type": _text(_required(source, "notification_type", "vault_notifications"), "vault_notifications.notification_type", 48),
            "title": _text(_required(source, "title", "vault_notifications"), "vault_notifications.title", 160),
            "body": _text(_required(source, "body", "vault_notifications"), "vault_notifications.body", 500),
            "related_id": related_id,
            "read_at": source.get("read_at"),
            "created_at": _required(source, "created_at", "vault_notifications"),
        })

    # Security audit subjects are immutable historical snapshots. Keep every
    # subject ID/type verbatim; the provenance archive remains the crosswalk
    # for any subject that was a legacy grant/document identity.
    audit_rows: list[Mapping[str, Any]] = []
    for event_id, source in rows["security_audit_events"].items():
        key_fingerprint = _nullable_text(source.get("key_fingerprint"), "security_audit_events.key_fingerprint", 64)
        audit_rows.append({
            "id": event_id,
            "event_type": _text(_required(source, "event_type", "security_audit_events"), "security_audit_events.event_type", 48),
            "subject_type": _text(_required(source, "subject_type", "security_audit_events"), "security_audit_events.subject_type", 24),
            "subject_id": _text(_required(source, "subject_id", "security_audit_events"), "security_audit_events.subject_id", 36),
            "key_fingerprint": key_fingerprint,
            "reason": _text(_required(source, "reason", "security_audit_events"), "security_audit_events.reason", 240),
            "owner_session_id": _nullable_text(source.get("owner_session_id"), "security_audit_events.owner_session_id", 36),
            "created_at": _required(source, "created_at", "security_audit_events"),
        })

    return LegacyGrantTargetRows(
        documents=tuple(document_rows),
        activation_codes=tuple(activation_rows),
        device_bindings=tuple(binding_rows),
        auth_challenges=tuple(challenge_rows),
        used_request_nonces=tuple(nonce_rows),
        chat_conversations=tuple(conversation_rows),
        chat_moderation_states=tuple(moderation_rows),
        chat_message_requests=tuple(message_request_rows),
        chat_messages=tuple(message_rows),
        chat_reports=tuple(report_rows),
        renewal_requests=tuple(renewal_rows),
        access_events=tuple(access_rows),
        vault_notifications=tuple(notification_rows),
        security_audit_events=tuple(audit_rows),
        source_snapshot_sha256=source_snapshot_sha256,
    )
