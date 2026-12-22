"""Pure, read-only preflight manifest for a legacy RecipientGrant reconciliation.

This module deliberately accepts already-captured rows, a schema digest and
read-only object inventory. It has no database/session, storage-client,
filesystem, network, credentials or mutation interface. The caller must obtain
the source snapshot from one consistent read-only transaction and independently
hash the exact schema definition.
"""
from __future__ import annotations

from collections.abc import Iterable, Mapping
from dataclasses import dataclass
import hashlib
import json
import re
from typing import Any

from app.legacy_grant_mapping import (
    LegacyGrantMappingError,
    LegacyGrantMappingPlan,
    LegacyGrantStoragePreflight,
    build_legacy_grant_mapping_plan,
    build_legacy_grant_storage_preflight,
)
from app.legacy_grant_materializer import fingerprint_legacy_grant_source_snapshot
from app.legacy_grant_provenance import fingerprint_legacy_grant_mapping_plan


_SOURCE_TABLES = (
    "documents",
    "recipient_grants",
    "activation_codes",
    "device_bindings",
    "auth_challenges",
    "used_request_nonces",
    "chat_conversations",
    "chat_moderation_states",
    "chat_message_requests",
    "chat_messages",
    "chat_reports",
    "renewal_requests",
    "access_events",
    "vault_notifications",
    "security_audit_events",
    "owner_credentials",
    "owner_sessions",
    "owner_mfa_recovery_codes",
    "device_attestation_challenges",
    "global_device_bans",
)
_PRESERVED_ONLY_TABLES = (
    "owner_credentials",
    "owner_sessions",
    "owner_mfa_recovery_codes",
    "device_attestation_challenges",
    "global_device_bans",
)
_REQUIRED_TABLES = {
    "documents",
    "recipient_grants",
    "activation_codes",
    "device_bindings",
    "auth_challenges",
    "used_request_nonces",
}
_SHA256_RE = re.compile(r"^[0-9a-f]{64}$")


class LegacyGrantReconciliationPreflightError(ValueError):
    """Raised when a complete deterministic no-write reconciliation cannot be proven."""


@dataclass(frozen=True)
class LegacyGrantReconciliationPreflight:
    """Redacted summary plus exact in-memory plan for an isolated rehearsal."""

    source_revision: str
    source_schema_sha256: str
    source_snapshot_sha256: str
    mapping_plan_sha256: str
    object_inventory_sha256: str
    manifest_sha256: str
    table_row_counts: tuple[tuple[str, int], ...]
    preserved_table_row_counts: tuple[tuple[str, int], ...]
    allocation_count: int
    keeper_count: int
    clone_count: int
    access_event_count: int
    attributed_access_event_count: int
    historical_unassigned_access_event_count: int
    storage: LegacyGrantStoragePreflight
    plan: LegacyGrantMappingPlan


def _validated_source_rows(
    source_rows: Mapping[str, Iterable[Mapping[str, Any]]],
) -> dict[str, tuple[Mapping[str, Any], ...]]:
    if not isinstance(source_rows, Mapping):
        raise LegacyGrantReconciliationPreflightError(
            "source_rows must be a table-name-to-rows mapping from one consistent read snapshot."
        )
    unknown = set(source_rows) - set(_SOURCE_TABLES)
    missing = _REQUIRED_TABLES - set(source_rows)
    if unknown:
        raise LegacyGrantReconciliationPreflightError(
            "Unrecognized source tables require an explicit mapping/archive rule: "
            + ", ".join(sorted(unknown))
        )
    if missing:
        raise LegacyGrantReconciliationPreflightError(
            "The source snapshot is incomplete; missing required tables: "
            + ", ".join(sorted(missing))
        )

    normalized: dict[str, tuple[Mapping[str, Any], ...]] = {}
    for table in _SOURCE_TABLES:
        supplied = source_rows.get(table, ())
        if isinstance(supplied, (str, bytes, Mapping)):
            raise LegacyGrantReconciliationPreflightError(
                f"{table} must be an iterable of row mappings, not a scalar or mapping."
            )
        try:
            rows = tuple(supplied)
        except TypeError as exc:
            raise LegacyGrantReconciliationPreflightError(
                f"{table} rows are not iterable."
            ) from exc
        if any(not isinstance(row, Mapping) for row in rows):
            raise LegacyGrantReconciliationPreflightError(
                f"{table} contains a row that is not a mapping."
            )
        normalized[table] = rows
    return normalized


def _validate_digest(value: Any, field: str) -> str:
    if not isinstance(value, str) or _SHA256_RE.fullmatch(value) is None:
        raise LegacyGrantReconciliationPreflightError(
            f"{field} must be a lowercase 64-character SHA-256 digest."
        )
    return value


def _validate_revision(value: Any) -> str:
    if (
        not isinstance(value, str)
        or not value
        or value != value.strip()
        or len(value) > 128
    ):
        raise LegacyGrantReconciliationPreflightError(
            "source_revision must be a non-empty trimmed revision identifier of at most 128 characters."
        )
    return value


def _object_inventory_digest(source_object_sizes: Mapping[str, int]) -> str:
    if not isinstance(source_object_sizes, Mapping):
        raise LegacyGrantReconciliationPreflightError(
            "source_object_sizes must be a read-only object-key-to-size inventory."
        )
    normalized: dict[str, int] = {}
    for key, size in source_object_sizes.items():
        if (
            not isinstance(key, str)
            or not key
            or key != key.strip()
            or len(key) > 255
        ):
            raise LegacyGrantReconciliationPreflightError(
                "Object inventory contains an invalid or overlong key."
            )
        if isinstance(size, bool) or not isinstance(size, int) or size < 0:
            raise LegacyGrantReconciliationPreflightError(
                "Object inventory sizes must be non-negative integers."
            )
        if key in normalized:
            raise LegacyGrantReconciliationPreflightError(
                "Object inventory contains a duplicate key."
            )
        normalized[key] = size
    encoded = json.dumps(
        normalized,
        sort_keys=True,
        separators=(",", ":"),
        ensure_ascii=True,
    ).encode("ascii")
    return hashlib.sha256(encoded).hexdigest()


def build_legacy_grant_reconciliation_preflight(
    *,
    source_revision: str,
    source_schema_sha256: str,
    source_rows: Mapping[str, Iterable[Mapping[str, Any]]],
    source_object_sizes: Mapping[str, int],
    current_managed_bytes: int,
    reserved_headroom_bytes: int,
    max_managed_bytes: int = 4_000_000_000,
    explicit_keeper_grant_by_document: Mapping[str, str] | None = None,
    explicit_access_event_grant_by_event: Mapping[str, str] | None = None,
) -> LegacyGrantReconciliationPreflight:
    """Build a deterministic, read-only reconciliation manifest or fail closed.

    No SQLAlchemy Session, DB connection, storage adapter, master key, filesystem
    path or network client is accepted. The source rows must already have been
    obtained in one consistent read-only snapshot. The object inventory must
    represent every existing key in the managed document-object namespace;
    current_managed_bytes must include all managed objects, including prepared
    pages and any other managed prefix.

    Ambiguous keeper or access-event attribution fails in the pure planner unless
    the caller supplies the reviewed explicit choices. Preserved-only Owner
    credentials, sessions, MFA recovery, attestation-challenge and global-ban rows
    are included in the source snapshot hash and count summary, but are never
    placed in the mapping plan or returned as raw row values. The result contains
    only counts and hashes for reporting, plus the exact plan/preflight in memory.
    It does not read, decrypt, copy, write, delete or migrate any object or row.
    """
    revision = _validate_revision(source_revision)
    schema_digest = _validate_digest(source_schema_sha256, "source_schema_sha256")
    rows = _validated_source_rows(source_rows)

    try:
        source_digest = fingerprint_legacy_grant_source_snapshot(rows)
        plan = build_legacy_grant_mapping_plan(
            documents=rows["documents"],
            recipient_grants=rows["recipient_grants"],
            activation_codes=rows["activation_codes"],
            device_bindings=rows["device_bindings"],
            auth_challenges=rows["auth_challenges"],
            used_request_nonces=rows["used_request_nonces"],
            chat_conversations=rows["chat_conversations"],
            chat_moderation_states=rows["chat_moderation_states"],
            chat_message_requests=rows["chat_message_requests"],
            chat_messages=rows["chat_messages"],
            chat_reports=rows["chat_reports"],
            renewal_requests=rows["renewal_requests"],
            access_events=rows["access_events"],
            existing_blob_keys=tuple(source_object_sizes.keys())
            if isinstance(source_object_sizes, Mapping)
            else (),
            explicit_keeper_grant_by_document=explicit_keeper_grant_by_document,
            explicit_access_event_grant_by_event=explicit_access_event_grant_by_event,
        )
        plan_digest = fingerprint_legacy_grant_mapping_plan(plan)
        storage = build_legacy_grant_storage_preflight(
            plan=plan,
            source_object_sizes=source_object_sizes,
            current_managed_bytes=current_managed_bytes,
            reserved_headroom_bytes=reserved_headroom_bytes,
            max_managed_bytes=max_managed_bytes,
        )
        object_digest = _object_inventory_digest(source_object_sizes)
    except (LegacyGrantMappingError, TypeError, ValueError) as exc:
        if isinstance(exc, LegacyGrantReconciliationPreflightError):
            raise
        raise LegacyGrantReconciliationPreflightError(
            "Legacy grant reconciliation preflight failed closed: " + str(exc)
        ) from exc

    row_counts = tuple(
        (table, len(table_rows))
        for table, table_rows in sorted(rows.items())
    )
    preserved_row_counts = tuple(
        (table, len(rows[table]))
        for table in _PRESERVED_ONLY_TABLES
    )
    access_event_targets = tuple(plan.access_event_targets.values())
    attributed_events = sum(target is not None for target in access_event_targets)
    historical_unassigned = sum(target is None for target in access_event_targets)
    keeper_count = sum(not allocation.requires_reencryption for allocation in plan.allocations)
    clone_count = sum(allocation.requires_reencryption for allocation in plan.allocations)

    manifest_payload = {
        "source_revision": revision,
        "source_schema_sha256": schema_digest,
        "source_snapshot_sha256": source_digest,
        "mapping_plan_sha256": plan_digest,
        "object_inventory_sha256": object_digest,
        "table_row_counts": row_counts,
        "preserved_table_row_counts": preserved_row_counts,
        "allocation_count": len(plan.allocations),
        "keeper_count": keeper_count,
        "clone_count": clone_count,
        "access_event_count": len(access_event_targets),
        "attributed_access_event_count": attributed_events,
        "historical_unassigned_access_event_count": historical_unassigned,
        "storage": {
            "source_object_count": storage.source_object_count,
            "source_object_bytes": storage.source_object_bytes,
            "clone_object_count": storage.clone_object_count,
            "additional_object_bytes": storage.additional_object_bytes,
            "current_managed_bytes": storage.current_managed_bytes,
            "reserved_headroom_bytes": storage.reserved_headroom_bytes,
            "projected_managed_bytes": storage.projected_managed_bytes,
            "remaining_bytes_after_headroom": storage.remaining_bytes_after_headroom,
            "max_managed_bytes": storage.max_managed_bytes,
            "clone_source_target_pairs": storage.clone_source_target_pairs,
            "source_blob_keys": storage.source_blob_keys,
        },
    }
    manifest_encoded = json.dumps(
        manifest_payload,
        sort_keys=True,
        separators=(",", ":"),
        ensure_ascii=False,
    ).encode("utf-8")
    manifest_digest = hashlib.sha256(manifest_encoded).hexdigest()

    return LegacyGrantReconciliationPreflight(
        source_revision=revision,
        source_schema_sha256=schema_digest,
        source_snapshot_sha256=source_digest,
        mapping_plan_sha256=plan_digest,
        object_inventory_sha256=object_digest,
        manifest_sha256=manifest_digest,
        table_row_counts=row_counts,
        preserved_table_row_counts=preserved_row_counts,
        allocation_count=len(plan.allocations),
        keeper_count=keeper_count,
        clone_count=clone_count,
        access_event_count=len(access_event_targets),
        attributed_access_event_count=attributed_events,
        historical_unassigned_access_event_count=historical_unassigned,
        storage=storage,
        plan=plan,
    )
