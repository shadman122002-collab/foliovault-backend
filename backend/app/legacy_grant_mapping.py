"""Pure, fail-closed planning for legacy RecipientGrant reconciliation.

This module deliberately performs no database or object-storage I/O. It creates
a deterministic identity map that can be reviewed and tested before a separate
authorized migration/re-encryption executor is designed.
"""
from __future__ import annotations

from collections import defaultdict
from dataclasses import dataclass
import hashlib
import hmac
import re
from typing import Any, Iterable, Mapping
from uuid import NAMESPACE_URL, uuid5

from app.crypto import EncryptedEnvelope, decrypt_pdf_envelope, encrypt_pdf_envelope


class LegacyGrantMappingError(ValueError):
    """Raised when legacy identities cannot be mapped without guessing."""

# These are Owner/document-scope audit snapshots, not Recipient access events.
# Keep them in history without assigning them to an arbitrary grant.
_DOCUMENT_SCOPE_EVENT_TYPES = frozenset({"document_deleted", "document_disabled"})


@dataclass(frozen=True)
class GrantDocumentAllocation:
    legacy_document_id: str
    legacy_grant_id: str
    target_document_id: str
    source_blob_key: str
    target_blob_key: str
    recipient_label: str
    document_title: str
    owner_note: str
    file_size_bytes: int
    page_count: int
    plaintext_sha256: str
    wrapped_dek_b64: str
    dek_nonce_b64: str
    pdf_nonce_b64: str
    document_is_enabled: bool
    document_created_at: Any
    grant_is_revoked: bool
    grant_revoked_at: Any
    grant_created_at: Any
    requires_reencryption: bool


@dataclass(frozen=True)
class LegacyGrantMappingPlan:
    allocations: tuple[GrantDocumentAllocation, ...]
    activation_code_targets: Mapping[str, str]
    activation_code_consumed_targets: Mapping[str, bool]
    activation_code_invalidated_targets: Mapping[str, bool]
    device_binding_targets: Mapping[str, str]
    device_binding_revoked_targets: Mapping[str, bool]
    device_binding_revoked_at_targets: Mapping[str, Any]
    challenge_targets: Mapping[str, str]
    conversation_device_targets: Mapping[str, str]
    moderation_device_targets: Mapping[str, str]
    renewal_document_targets: Mapping[str, str]
    message_request_device_targets: Mapping[str, str]
    message_request_conversation_targets: Mapping[str, str]
    chat_message_conversation_targets: Mapping[str, str]
    chat_report_conversation_targets: Mapping[str, str]
    preserved_nonce_device_ids: tuple[str, ...]
    access_event_targets: Mapping[str, str | None]
    # Exact source-document -> keeper-grant choice, including any explicit
    # caller-reviewed resolution of duplicate/missing recipient-label matches.
    keeper_grant_by_document: tuple[tuple[str, str], ...] = ()


@dataclass(frozen=True)
class LegacyGrantStoragePreflight:
    source_object_count: int
    source_object_bytes: int
    clone_object_count: int
    additional_object_bytes: int
    current_managed_bytes: int
    reserved_headroom_bytes: int
    projected_managed_bytes: int
    remaining_bytes_after_headroom: int
    max_managed_bytes: int
    clone_source_target_pairs: tuple[tuple[str, str], ...]
    source_blob_keys: tuple[str, ...]


def _id(row: Mapping[str, Any], field: str, table: str) -> str:
    value = row.get(field)
    if not isinstance(value, str) or not value.strip():
        raise LegacyGrantMappingError(f"{table}.{field} is missing or invalid.")
    return value


def _index(rows: Iterable[Mapping[str, Any]], table: str) -> dict[str, Mapping[str, Any]]:
    indexed: dict[str, Mapping[str, Any]] = {}
    for row in rows:
        key = _id(row, "id", table)
        if key in indexed:
            raise LegacyGrantMappingError(f"{table} contains duplicate IDs.")
        indexed[key] = row
    return indexed


def _created_sort_key(row: Mapping[str, Any], table: str) -> tuple[str, str]:
    created = row.get("created_at")
    if created is None:
        raise LegacyGrantMappingError(f"{table}.created_at is required for deterministic mapping.")
    normalized = created.isoformat() if hasattr(created, "isoformat") else str(created)
    return normalized, _id(row, "id", table)



def _document_metadata(row: Mapping[str, Any]) -> tuple[str, str, int, int, str, str, str, str, bool, Any]:
    title = _id(row, "title", "documents")
    owner_note = row.get("owner_note")
    if not isinstance(owner_note, str):
        raise LegacyGrantMappingError("documents.owner_note must be a string.")
    file_size = row.get("file_size_bytes")
    if isinstance(file_size, bool) or not isinstance(file_size, int) or file_size < 0:
        raise LegacyGrantMappingError("documents.file_size_bytes must be a non-negative integer.")
    page_count = row.get("page_count")
    if isinstance(page_count, bool) or not isinstance(page_count, int) or page_count < 1:
        raise LegacyGrantMappingError("documents.page_count must be a positive integer.")
    digest = _id(row, "plaintext_sha256", "documents")
    if re.fullmatch(r"[0-9a-fA-F]{64}", digest) is None:
        raise LegacyGrantMappingError("documents.plaintext_sha256 must be a 64-character SHA-256 digest.")
    enabled = row.get("is_enabled")
    if isinstance(enabled, bool):
        document_is_enabled = enabled
    elif isinstance(enabled, int) and enabled in (0, 1):
        document_is_enabled = bool(enabled)
    else:
        raise LegacyGrantMappingError("documents.is_enabled must be a boolean.")
    wrapped_dek_b64 = _id(row, "wrapped_dek_b64", "documents")
    dek_nonce_b64 = _id(row, "dek_nonce_b64", "documents")
    pdf_nonce_b64 = _id(row, "pdf_nonce_b64", "documents")
    created_at = row.get("created_at")
    if created_at is None:
        raise LegacyGrantMappingError("documents.created_at is required.")
    return (
        title, owner_note, file_size, page_count, digest.lower(),
        wrapped_dek_b64, dek_nonce_b64, pdf_nonce_b64,
        document_is_enabled, created_at,
    )


def _boolean_flag(row: Mapping[str, Any], field: str, table: str) -> bool:
    value = row.get(field)
    if isinstance(value, bool):
        return value
    if isinstance(value, int) and value in (0, 1):
        return bool(value)
    raise LegacyGrantMappingError(f"{table}.{field} must be a boolean.")


def _is_revoked(row: Mapping[str, Any], table: str) -> bool:
    return _boolean_flag(row, "is_revoked", table)


def build_legacy_grant_storage_preflight(
    *,
    plan: LegacyGrantMappingPlan,
    source_object_sizes: Mapping[str, int],
    current_managed_bytes: int,
    reserved_headroom_bytes: int = 0,
    max_managed_bytes: int = 4_000_000_000,
) -> LegacyGrantStoragePreflight:
    """Prove that every legacy source and required encrypted clone fits the cap.

    source_object_sizes is the read-only inventory of existing documents-prefix
    objects, keyed by blob key. current_managed_bytes is the complete managed
    inventory across all prefixes (including prepared pages). This function
    performs no database or object-store I/O and makes no reservation/mutation.

    AES-GCM appends exactly one 16-byte authentication tag to PDF ciphertext,
    so each source object's stored size must equal file_size_bytes + 16.
    Re-encryption preserves that ciphertext length; each clone adds the same
    stored byte count as its source object.
    """
    if not isinstance(plan, LegacyGrantMappingPlan):
        raise LegacyGrantMappingError("A validated legacy grant mapping plan is required.")
    if not isinstance(source_object_sizes, Mapping):
        raise LegacyGrantMappingError("source_object_sizes must be an object-key-to-size mapping.")

    def _non_negative_int(value: Any, field: str) -> int:
        if isinstance(value, bool) or not isinstance(value, int) or value < 0:
            raise LegacyGrantMappingError(f"{field} must be a non-negative integer.")
        return value

    current_bytes = _non_negative_int(current_managed_bytes, "current_managed_bytes")
    headroom_bytes = _non_negative_int(reserved_headroom_bytes, "reserved_headroom_bytes")
    if (
        isinstance(max_managed_bytes, bool)
        or not isinstance(max_managed_bytes, int)
        or max_managed_bytes < 1
        or max_managed_bytes > 4_000_000_000
    ):
        raise LegacyGrantMappingError("max_managed_bytes must be between 1 and 4,000,000,000 bytes.")

    existing_sizes: dict[str, int] = {}
    for blob_key, raw_size in source_object_sizes.items():
        if not isinstance(blob_key, str) or not blob_key.strip():
            raise LegacyGrantMappingError("The source object inventory contains an invalid blob key.")
        existing_sizes[blob_key] = _non_negative_int(raw_size, f"object size for {blob_key}")

    existing_inventory_bytes = sum(existing_sizes.values())
    if current_bytes < existing_inventory_bytes:
        raise LegacyGrantMappingError(
            "current_managed_bytes is smaller than the supplied existing document-object inventory."
        )

    expected_sources: dict[str, tuple[str, int]] = {}
    clone_targets: set[str] = set()
    clone_count = 0
    for allocation in plan.allocations:
        source_key = allocation.source_blob_key
        target_key = allocation.target_blob_key
        if not isinstance(source_key, str) or not source_key.strip():
            raise LegacyGrantMappingError("A planned source object key is missing or invalid.")
        if not isinstance(target_key, str) or not target_key.strip():
            raise LegacyGrantMappingError("A planned target object key is missing or invalid.")
        if not isinstance(allocation.requires_reencryption, bool):
            raise LegacyGrantMappingError("A planned allocation has an invalid re-encryption flag.")
        file_size = _non_negative_int(
            allocation.file_size_bytes,
            f"file_size_bytes for {allocation.legacy_document_id}",
        )
        expected_ciphertext_size = file_size + 16
        previous = expected_sources.get(source_key)
        current_source = (allocation.legacy_document_id, expected_ciphertext_size)
        if previous is not None and previous != current_source:
            raise LegacyGrantMappingError(
                "One source object key is attributed to inconsistent legacy document identities or sizes."
            )
        expected_sources[source_key] = current_source

        if allocation.requires_reencryption:
            if target_key == source_key:
                raise LegacyGrantMappingError("A clone allocation reuses its source object key.")
            if target_key in existing_sizes:
                raise LegacyGrantMappingError("A planned clone object key already exists in storage.")
            if target_key in clone_targets:
                raise LegacyGrantMappingError("Multiple clone allocations share one target object key.")
            clone_targets.add(target_key)
            clone_count += 1
        elif target_key != source_key:
            raise LegacyGrantMappingError("A keeper allocation must retain its original source object key.")

    missing_sources = sorted(set(expected_sources) - set(existing_sizes))
    if missing_sources:
        raise LegacyGrantMappingError(
            "The existing object inventory is missing planned source blob keys: "
            + ", ".join(missing_sources[:5])
        )

    source_sizes: dict[str, int] = {}
    source_bytes = 0
    for source_key, (_, expected_size) in expected_sources.items():
        actual_size = existing_sizes[source_key]
        if actual_size != expected_size:
            raise LegacyGrantMappingError(
                f"Stored ciphertext size for {source_key} does not equal plaintext size plus the AES-GCM tag."
            )
        source_sizes[source_key] = actual_size
        source_bytes += actual_size

    clone_bytes = sum(
        source_sizes[allocation.source_blob_key]
        for allocation in plan.allocations
        if allocation.requires_reencryption
    )
    projected_bytes = current_bytes + clone_bytes
    remaining_after_headroom = max_managed_bytes - projected_bytes - headroom_bytes
    if remaining_after_headroom < 0:
        raise LegacyGrantMappingError(
            "Legacy grant clones plus reserved headroom would exceed the managed-storage limit."
        )

    return LegacyGrantStoragePreflight(
        source_object_count=len(expected_sources),
        source_object_bytes=source_bytes,
        clone_object_count=clone_count,
        additional_object_bytes=clone_bytes,
        current_managed_bytes=current_bytes,
        reserved_headroom_bytes=headroom_bytes,
        projected_managed_bytes=projected_bytes,
        remaining_bytes_after_headroom=remaining_after_headroom,
        max_managed_bytes=max_managed_bytes,
        clone_source_target_pairs=tuple(sorted(
            (allocation.source_blob_key, allocation.target_blob_key)
            for allocation in plan.allocations
            if allocation.requires_reencryption
        )),
        source_blob_keys=tuple(sorted(expected_sources)),
    )


def reencrypt_legacy_document_envelope(
    *,
    ciphertext: bytes,
    wrapped_dek_b64: str,
    dek_nonce_b64: str,
    pdf_nonce_b64: str,
    master_key: bytes,
    source_document_id: str,
    target_document_id: str,
    expected_plaintext_sha256: str,
) -> EncryptedEnvelope:
    """Re-encrypt one existing PDF envelope for a new document-ID AAD context.

    This pure helper performs no object-store or database I/O. The caller must
    supply the exact source envelope and run the conversion in a bounded,
    isolated worker. Plaintext exists in process memory during conversion.
    """
    if not source_document_id or not target_document_id:
        raise LegacyGrantMappingError("Source and target document IDs are required.")
    if source_document_id == target_document_id:
        raise LegacyGrantMappingError("Re-encryption is only for a distinct target document ID.")
    if re.fullmatch(r"[0-9a-fA-F]{64}", expected_plaintext_sha256 or "") is None:
        raise LegacyGrantMappingError("Expected plaintext SHA-256 must be a 64-character digest.")
    try:
        plaintext = decrypt_pdf_envelope(
            ciphertext=ciphertext,
            wrapped_dek_b64=wrapped_dek_b64,
            dek_nonce_b64=dek_nonce_b64,
            pdf_nonce_b64=pdf_nonce_b64,
            master_key=master_key,
            document_id=source_document_id,
        )
    except (ValueError, TypeError) as exc:
        raise LegacyGrantMappingError("Source PDF envelope failed authenticated decryption.") from exc

    actual_digest = hashlib.sha256(plaintext).hexdigest()
    if not hmac.compare_digest(actual_digest, expected_plaintext_sha256.lower()):
        raise LegacyGrantMappingError("Source PDF plaintext hash does not match the legacy document record.")

    target_envelope = encrypt_pdf_envelope(plaintext, master_key, target_document_id)
    if not hmac.compare_digest(target_envelope.plaintext_sha256, actual_digest):
        raise LegacyGrantMappingError("Re-encrypted PDF envelope hash does not match the source plaintext.")
    return target_envelope


def build_legacy_grant_mapping_plan(
    *,
    documents: Iterable[Mapping[str, Any]],
    recipient_grants: Iterable[Mapping[str, Any]],
    activation_codes: Iterable[Mapping[str, Any]],
    device_bindings: Iterable[Mapping[str, Any]],
    auth_challenges: Iterable[Mapping[str, Any]],
    used_request_nonces: Iterable[Mapping[str, Any]],
    chat_conversations: Iterable[Mapping[str, Any]] = (),
    chat_moderation_states: Iterable[Mapping[str, Any]] = (),
    chat_message_requests: Iterable[Mapping[str, Any]] = (),
    chat_messages: Iterable[Mapping[str, Any]] = (),
    chat_reports: Iterable[Mapping[str, Any]] = (),
    renewal_requests: Iterable[Mapping[str, Any]] = (),
    access_events: Iterable[Mapping[str, Any]] = (),
    existing_blob_keys: Iterable[str] = (),
    existing_document_ids: Iterable[str] = (),
    explicit_keeper_grant_by_document: Mapping[str, str] | None = None,
    explicit_access_event_grant_by_event: Mapping[str, str] | None = None,
) -> LegacyGrantMappingPlan:
    """Build a deterministic per-grant document map or fail before any writes.

    The caller must supply only rows from one consistent, isolated read snapshot.
    Returned IDs and object keys are proposed mappings, not applied mutations.
    """
    document_rows = _index(documents, "documents")
    grant_rows = _index(recipient_grants, "recipient_grants")
    if explicit_keeper_grant_by_document is None:
        explicit_keepers: dict[str, str] = {}
    elif not isinstance(explicit_keeper_grant_by_document, Mapping):
        raise LegacyGrantMappingError("explicit_keeper_grant_by_document must be a mapping.")
    else:
        explicit_keepers = {}
        for source_document_id, grant_id in explicit_keeper_grant_by_document.items():
            if (
                not isinstance(source_document_id, str)
                or not source_document_id
                or source_document_id != source_document_id.strip()
                or not isinstance(grant_id, str)
                or not grant_id
                or grant_id != grant_id.strip()
            ):
                raise LegacyGrantMappingError("Explicit keeper selections require non-empty, trimmed document and grant IDs.")
            if source_document_id not in document_rows:
                raise LegacyGrantMappingError("An explicit keeper selection references an unknown source document.")
            explicit_keepers[source_document_id] = grant_id
    activation_rows = _index(activation_codes, "activation_codes")
    binding_rows = _index(device_bindings, "device_bindings")
    challenge_rows = _index(auth_challenges, "auth_challenges")
    nonce_rows = _index(used_request_nonces, "used_request_nonces")
    conversation_rows = _index(chat_conversations, "chat_conversations")
    moderation_rows = _index(chat_moderation_states, "chat_moderation_states")
    message_request_rows = _index(chat_message_requests, "chat_message_requests")
    chat_message_rows = _index(chat_messages, "chat_messages")
    chat_report_rows = _index(chat_reports, "chat_reports")
    renewal_rows = _index(renewal_requests, "renewal_requests")
    access_event_rows = _index(access_events, "access_events")
    if explicit_access_event_grant_by_event is None:
        explicit_access_events: dict[str, str] = {}
    elif not isinstance(explicit_access_event_grant_by_event, Mapping):
        raise LegacyGrantMappingError("explicit_access_event_grant_by_event must be a mapping.")
    else:
        explicit_access_events = {}
        for event_id, grant_id in explicit_access_event_grant_by_event.items():
            if (
                not isinstance(event_id, str)
                or not event_id
                or event_id != event_id.strip()
                or not isinstance(grant_id, str)
                or not grant_id
                or grant_id != grant_id.strip()
            ):
                raise LegacyGrantMappingError("Explicit access-event selections require non-empty, trimmed event and grant IDs.")
            if event_id not in access_event_rows:
                raise LegacyGrantMappingError("An explicit access-event selection references an unknown access event.")
            if grant_id not in grant_rows:
                raise LegacyGrantMappingError(
                    "An explicit access-event selection must identify a known grant belonging to its source document."
                )
            explicit_access_events[event_id] = grant_id

    grants_by_document: dict[str, list[Mapping[str, Any]]] = defaultdict(list)
    for grant in grant_rows.values():
        grant_id = _id(grant, "id", "recipient_grants")
        document_id = _id(grant, "document_id", "recipient_grants")
        if document_id not in document_rows:
            raise LegacyGrantMappingError("recipient_grants contains a document reference with no source document.")
        label = grant.get("recipient_label")
        if not isinstance(label, str) or not label.strip():
            raise LegacyGrantMappingError("recipient_grants contains an empty recipient label.")
        grants_by_document[document_id].append(grant)

    known_blob_keys: set[str] = set(existing_blob_keys)
    known_document_ids: set[str] = set(existing_document_ids) | set(document_rows)
    source_blob_owner: dict[str, str] = {}
    for document_id, document in document_rows.items():
        blob_key = _id(document, "blob_key", "documents")
        previous_owner = source_blob_owner.get(blob_key)
        if previous_owner is not None and previous_owner != document_id:
            raise LegacyGrantMappingError("Two source documents reference the same encrypted object key.")
        source_blob_owner[blob_key] = document_id
        known_blob_keys.add(blob_key)
        if not grants_by_document.get(document_id):
            raise LegacyGrantMappingError("A legacy document has no recipient grant; preserve or archive it explicitly.")

    allocations: list[GrantDocumentAllocation] = []
    resolved_keepers: dict[str, str] = {}
    grant_target: dict[str, str] = {}
    source_document_for_grant: dict[str, str] = {}
    allocated_blob_keys: set[str] = set()

    for source_document_id in sorted(document_rows):
        document = document_rows[source_document_id]
        source_blob_key = _id(document, "blob_key", "documents")
        document_label = document.get("recipient_label")
        if not isinstance(document_label, str) or not document_label.strip():
            raise LegacyGrantMappingError("documents contains an empty original recipient label.")
        grants = grants_by_document[source_document_id]
        matching_label = [
            grant for grant in grants
            if str(grant.get("recipient_label", "")).strip().casefold() == document_label.strip().casefold()
        ]
        explicit_keeper_id = explicit_keepers.get(source_document_id)
        if explicit_keeper_id is not None:
            explicit_matches = [
                grant for grant in grants
                if _id(grant, "id", "recipient_grants") == explicit_keeper_id
            ]
            if len(explicit_matches) != 1:
                raise LegacyGrantMappingError(
                    "An explicit keeper selection must identify exactly one grant belonging to its source document."
                )
            if len(matching_label) == 1 and _id(matching_label[0], "id", "recipient_grants") != explicit_keeper_id:
                raise LegacyGrantMappingError(
                    "An explicit keeper selection conflicts with the unique recipient-label match."
                )
            keeper = explicit_matches[0]
        elif len(matching_label) == 1:
            keeper = matching_label[0]
        else:
            raise LegacyGrantMappingError(
                "documents.recipient_label must match exactly one legacy recipient grant; "
                "provide an explicit_keeper_grant_by_document selection for ambiguous or unmatched labels; do not guess."
            )
        (
            document_title, owner_note, file_size_bytes, page_count, plaintext_sha256,
            wrapped_dek_b64, dek_nonce_b64, pdf_nonce_b64,
            document_is_enabled, document_created_at,
        ) = _document_metadata(document)
        keeper_id = _id(keeper, "id", "recipient_grants")
        resolved_keepers[source_document_id] = keeper_id

        for grant in sorted(grants, key=lambda row: _created_sort_key(row, "recipient_grants")):
            grant_id = _id(grant, "id", "recipient_grants")
            clone_required = grant_id != keeper_id
            if clone_required:
                target_document_id = str(uuid5(
                    NAMESPACE_URL, f"foliovault:legacy-grant:{source_document_id}:{grant_id}"
                ))
                target_blob_key = f"documents/{target_document_id}.enc"
                if target_document_id in known_document_ids:
                    raise LegacyGrantMappingError("A deterministic target document ID collides with an existing document.")
                if target_blob_key in known_blob_keys or target_blob_key in allocated_blob_keys:
                    raise LegacyGrantMappingError("A deterministic target object key collides with existing storage.")
                known_document_ids.add(target_document_id)
            else:
                target_document_id = source_document_id
                target_blob_key = source_blob_key
            if target_blob_key in allocated_blob_keys:
                raise LegacyGrantMappingError("Two target documents would share an encrypted object key.")
            allocated_blob_keys.add(target_blob_key)
            grant_target[grant_id] = target_document_id
            source_document_for_grant[grant_id] = source_document_id
            allocations.append(GrantDocumentAllocation(
                legacy_document_id=source_document_id,
                legacy_grant_id=grant_id,
                target_document_id=target_document_id,
                source_blob_key=source_blob_key,
                target_blob_key=target_blob_key,
                recipient_label=str(grant["recipient_label"]).strip(),
                document_title=document_title,
                owner_note=owner_note,
                file_size_bytes=file_size_bytes,
                page_count=page_count,
                plaintext_sha256=plaintext_sha256,
                wrapped_dek_b64=wrapped_dek_b64,
                dek_nonce_b64=dek_nonce_b64,
                pdf_nonce_b64=pdf_nonce_b64,
                document_is_enabled=document_is_enabled,
                document_created_at=document_created_at,
                grant_is_revoked=_is_revoked(grant, "recipient_grants"),
                grant_revoked_at=grant.get("revoked_at"),
                grant_created_at=grant.get("created_at"),
                requires_reencryption=clone_required,
            ))

    grant_revoked_by_id = {
        grant_id: _is_revoked(grant, "recipient_grants")
        for grant_id, grant in grant_rows.items()
    }
    grant_revoked_at_by_id = {
        grant_id: grant.get("revoked_at")
        for grant_id, grant in grant_rows.items()
    }

    activation_targets: dict[str, str] = {}
    activation_consumed_targets: dict[str, bool] = {}
    activation_invalidated_targets: dict[str, bool] = {}
    for activation in activation_rows.values():
        activation_id = _id(activation, "id", "activation_codes")
        grant_id = _id(activation, "grant_id", "activation_codes")
        if grant_id not in grant_target:
            raise LegacyGrantMappingError("activation_codes references a missing legacy recipient grant.")
        source_document_id = source_document_for_grant[grant_id]
        if activation.get("document_id") != source_document_id:
            raise LegacyGrantMappingError("activation_codes document/grant relationship is inconsistent.")
        activation_targets[activation_id] = grant_target[grant_id]
        activation_consumed_targets[activation_id] = _boolean_flag(
            activation, "is_consumed", "activation_codes"
        )
        source_invalidated = _boolean_flag(activation, "is_invalidated", "activation_codes")
        # RecipientGrant no longer exists in the target schema. A revoked legacy
        # grant must never turn into a usable target activation code.
        # The legacy revoke operation invalidates only unconsumed codes. A consumed
        # one-use code is already unusable and its historical state must be preserved.
        activation_invalidated_targets[activation_id] = (
            source_invalidated
            or (grant_revoked_by_id[grant_id] and not activation_consumed_targets[activation_id])
        )

    bindings_by_grant: dict[str, list[Mapping[str, Any]]] = defaultdict(list)
    binding_targets: dict[str, str] = {}
    binding_grants: dict[str, str] = {}
    binding_revoked_targets: dict[str, bool] = {}
    binding_revoked_at_targets: dict[str, Any] = {}
    for binding in binding_rows.values():
        binding_id = _id(binding, "id", "device_bindings")
        grant_id = _id(binding, "grant_id", "device_bindings")
        activation_id = _id(binding, "activation_code_id", "device_bindings")
        if grant_id not in grant_target or activation_id not in activation_rows:
            raise LegacyGrantMappingError("device_bindings references a missing grant or activation code.")
        activation = activation_rows[activation_id]
        if activation.get("grant_id") != grant_id or activation.get("document_id") != binding.get("document_id"):
            raise LegacyGrantMappingError("device_bindings activation/grant/document relationship is inconsistent.")
        if binding.get("document_id") != source_document_for_grant[grant_id]:
            raise LegacyGrantMappingError("device_bindings document/grant relationship is inconsistent.")
        bindings_by_grant[grant_id].append(binding)
        binding_targets[binding_id] = grant_target[grant_id]
        binding_grants[binding_id] = grant_id
        source_revoked = _is_revoked(binding, "device_bindings")
        effective_revoked = source_revoked or grant_revoked_by_id[grant_id]
        binding_revoked_targets[binding_id] = effective_revoked
        source_revoked_at = binding.get("revoked_at")
        if source_revoked_at is None and grant_revoked_by_id[grant_id]:
            source_revoked_at = grant_revoked_at_by_id[grant_id]
        binding_revoked_at_targets[binding_id] = source_revoked_at

    for grant_id, bindings in bindings_by_grant.items():
        active = [
            binding for binding in bindings
            if not binding_revoked_targets[_id(binding, "id", "device_bindings")]
        ]
        if len(active) > 1:
            raise LegacyGrantMappingError("A legacy grant contains more than one active device binding.")

    challenge_targets: dict[str, str] = {}
    for challenge in challenge_rows.values():
        challenge_id = _id(challenge, "id", "auth_challenges")
        device_id = _id(challenge, "device_id", "auth_challenges")
        grant_id = _id(challenge, "grant_id", "auth_challenges")
        if device_id not in binding_grants or binding_grants[device_id] != grant_id:
            raise LegacyGrantMappingError("auth_challenges device/grant relationship is inconsistent.")
        if challenge.get("document_id") != source_document_for_grant[grant_id]:
            raise LegacyGrantMappingError("auth_challenges document/grant relationship is inconsistent.")
        challenge_targets[challenge_id] = grant_target[grant_id]

    nonce_devices: list[str] = []
    for nonce in nonce_rows.values():
        device_id = _id(nonce, "device_id", "used_request_nonces")
        if device_id not in binding_targets:
            raise LegacyGrantMappingError("used_request_nonces references a missing device binding.")
        nonce_devices.append(device_id)

    # Legacy chat rows refer to RecipientGrant.id, while the current ORM's
    # identically named grant_id columns refer to DeviceBinding.id. The source
    # grant did not record which historical device created its conversation or
    # moderation state. A single binding is unambiguous; multiple historical
    # bindings must abort rather than arbitrarily selecting the active/latest one.
    conversation_targets: dict[str, str] = {}
    conversation_grants: dict[str, str] = {}
    for conversation in conversation_rows.values():
        conversation_id = _id(conversation, "id", "chat_conversations")
        legacy_grant_id = _id(conversation, "grant_id", "chat_conversations")
        if legacy_grant_id not in grant_target:
            raise LegacyGrantMappingError("chat_conversations references a missing legacy recipient grant.")
        candidates = bindings_by_grant.get(legacy_grant_id, [])
        if not candidates:
            raise LegacyGrantMappingError("chat_conversations legacy grant has no device binding.")
        if len(candidates) != 1:
            raise LegacyGrantMappingError(
                "chat_conversations legacy grant has multiple historical device bindings; exact device attribution is ambiguous."
            )
        device_id = _id(candidates[0], "id", "device_bindings")
        conversation_targets[conversation_id] = device_id
        conversation_grants[conversation_id] = legacy_grant_id

    moderation_targets: dict[str, str] = {}
    for moderation in moderation_rows.values():
        moderation_id = _id(moderation, "id", "chat_moderation_states")
        legacy_grant_id = _id(moderation, "grant_id", "chat_moderation_states")
        sender_role = _id(moderation, "sender_role", "chat_moderation_states")
        if legacy_grant_id not in grant_target:
            raise LegacyGrantMappingError("chat_moderation_states references a missing legacy recipient grant.")
        candidates = bindings_by_grant.get(legacy_grant_id, [])
        if not candidates:
            raise LegacyGrantMappingError("chat_moderation_states legacy grant has no device binding.")
        if len(candidates) != 1:
            raise LegacyGrantMappingError(
                "chat_moderation_states legacy grant has multiple historical device bindings; exact device attribution is ambiguous."
            )
        if sender_role not in {"owner", "recipient"}:
            raise LegacyGrantMappingError("chat_moderation_states has an invalid sender role.")
        moderation_targets[moderation_id] = _id(candidates[0], "id", "device_bindings")

    message_request_device_targets: dict[str, str] = {}
    message_request_conversation_targets: dict[str, str] = {}
    for message_request in message_request_rows.values():
        request_id = _id(message_request, "id", "chat_message_requests")
        conversation_id = _id(message_request, "conversation_id", "chat_message_requests")
        sender_role = _id(message_request, "sender_role", "chat_message_requests")
        if conversation_id not in conversation_targets:
            raise LegacyGrantMappingError("chat_message_requests references a missing conversation.")
        legacy_grant_id = message_request.get("grant_id")
        if legacy_grant_id is not None:
            legacy_grant_id = _id(message_request, "grant_id", "chat_message_requests")
            if legacy_grant_id != conversation_grants[conversation_id]:
                raise LegacyGrantMappingError(
                    "chat_message_requests grant does not match its conversation's legacy recipient grant."
                )
        if sender_role not in {"owner", "recipient"}:
            raise LegacyGrantMappingError("chat_message_requests has an invalid sender role.")
        message_request_device_targets[request_id] = conversation_targets[conversation_id]
        message_request_conversation_targets[request_id] = conversation_id

    chat_message_conversation_targets: dict[str, str] = {}
    for message in chat_message_rows.values():
        message_id = _id(message, "id", "chat_messages")
        conversation_id = _id(message, "conversation_id", "chat_messages")
        sender_role = _id(message, "sender_role", "chat_messages")
        request_id = message.get("message_request_id")
        if conversation_id not in conversation_targets:
            raise LegacyGrantMappingError("chat_messages references a missing conversation.")
        if sender_role not in {"owner", "recipient"}:
            raise LegacyGrantMappingError("chat_messages has an invalid sender role.")
        if request_id is not None:
            request_id = _id(message, "message_request_id", "chat_messages")
            if request_id not in message_request_conversation_targets:
                raise LegacyGrantMappingError("chat_messages references a missing message request.")
            if message_request_conversation_targets[request_id] != conversation_id:
                raise LegacyGrantMappingError("chat message and opening request belong to different conversations.")
        chat_message_conversation_targets[message_id] = conversation_id

    chat_report_conversation_targets: dict[str, str] = {}
    for report in chat_report_rows.values():
        report_id = _id(report, "id", "chat_reports")
        conversation_id = _id(report, "conversation_id", "chat_reports")
        message_id = report.get("message_id")
        if conversation_id not in conversation_targets:
            raise LegacyGrantMappingError("chat_reports references a missing conversation.")
        if message_id is not None:
            message_id = _id(report, "message_id", "chat_reports")
            if message_id not in chat_message_conversation_targets:
                raise LegacyGrantMappingError("chat_reports references a missing message.")
            if chat_message_conversation_targets[message_id] != conversation_id:
                raise LegacyGrantMappingError("chat report and message belong to different conversations.")
        chat_report_conversation_targets[report_id] = conversation_id

    renewal_targets: dict[str, str] = {}
    for renewal in renewal_rows.values():
        renewal_id = _id(renewal, "id", "renewal_requests")
        document_id = _id(renewal, "document_id", "renewal_requests")
        device_id = _id(renewal, "device_id", "renewal_requests")
        grant_id = binding_grants.get(device_id)
        if grant_id is None or document_id != source_document_for_grant[grant_id]:
            raise LegacyGrantMappingError("renewal_requests device/document relationship is inconsistent.")
        renewal_targets[renewal_id] = grant_target[grant_id]

    access_event_targets: dict[str, str | None] = {}
    for event in access_event_rows.values():
        event_id = _id(event, "id", "access_events")
        document_id = event.get("document_id")
        device_id = event.get("device_id")
        explicit_event_grant = explicit_access_events.get(event_id)
        if not isinstance(document_id, str) or document_id not in document_rows:
            if explicit_event_grant is not None:
                raise LegacyGrantMappingError("An explicit access-event selection references no live source document.")
            # AccessEvent is a historical snapshot and deliberately has no FK
            # to the live Document/DeviceBinding. Once its source Document has
            # been deleted, preserve the snapshot without trying to resolve a
            # stale device ID into a current recipient grant.
            access_event_targets[event_id] = None
            continue
        if device_id is None and event.get("event_type") in _DOCUMENT_SCOPE_EVENT_TYPES:
            if explicit_event_grant is not None:
                raise LegacyGrantMappingError(
                    "A document-scope access event cannot be attributed to a recipient grant."
                )
            # Owner actions describe the document itself. A copied legacy
            # recipient_label does not make the event recipient-specific.
            access_event_targets[event_id] = None
            continue
        if device_id is not None:
            if not isinstance(device_id, str) or device_id not in binding_grants:
                raise LegacyGrantMappingError("access_events references a missing device binding.")
            grant_id = binding_grants[device_id]
            if explicit_event_grant is not None and explicit_event_grant != grant_id:
                raise LegacyGrantMappingError("An explicit access-event selection conflicts with its device binding.")
            if document_id != source_document_for_grant[grant_id]:
                raise LegacyGrantMappingError("access_events device/document relationship is inconsistent.")
            access_event_targets[event_id] = grant_target[grant_id]
            continue
        grants = grants_by_document[document_id]
        label = event.get("recipient_label")
        if isinstance(label, str) and label.strip():
            matches = [
                grant for grant in grants
                if str(grant.get("recipient_label", "")).strip().casefold() == label.strip().casefold()
            ]
        else:
            matches = []
        if explicit_event_grant is not None:
            if explicit_event_grant not in {
                _id(grant, "id", "recipient_grants") for grant in grants
            }:
                raise LegacyGrantMappingError(
                    "An explicit access-event selection must identify a grant belonging to its source document."
                )
            if len(matches) == 1 and _id(matches[0], "id", "recipient_grants") != explicit_event_grant:
                raise LegacyGrantMappingError(
                    "An explicit access-event selection conflicts with the unique recipient-label match."
                )
            grant_id = explicit_event_grant
        elif len(matches) == 1:
            grant_id = _id(matches[0], "id", "recipient_grants")
        elif len(matches) == 0 and len(grants) == 1:
            grant_id = _id(grants[0], "id", "recipient_grants")
        else:
            raise LegacyGrantMappingError(
                "access_events snapshot cannot be attributed to exactly one recipient grant; "
                "provide an explicit_access_event_grant_by_event selection; do not guess."
            )
        access_event_targets[event_id] = grant_target[grant_id]

    allocations.sort(key=lambda item: (item.legacy_document_id, item.legacy_grant_id))
    return LegacyGrantMappingPlan(
        allocations=tuple(allocations),
        activation_code_targets=activation_targets,
        activation_code_consumed_targets=activation_consumed_targets,
        activation_code_invalidated_targets=activation_invalidated_targets,
        device_binding_targets=binding_targets,
        device_binding_revoked_targets=binding_revoked_targets,
        device_binding_revoked_at_targets=binding_revoked_at_targets,
        challenge_targets=challenge_targets,
        conversation_device_targets=conversation_targets,
        moderation_device_targets=moderation_targets,
        renewal_document_targets=renewal_targets,
        message_request_device_targets=message_request_device_targets,
        message_request_conversation_targets=message_request_conversation_targets,
        chat_message_conversation_targets=chat_message_conversation_targets,
        chat_report_conversation_targets=chat_report_conversation_targets,
        preserved_nonce_device_ids=tuple(sorted(nonce_devices)),
        access_event_targets=access_event_targets,
        keeper_grant_by_document=tuple(sorted(resolved_keepers.items())),
    )
