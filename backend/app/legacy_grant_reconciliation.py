"""Pure, read-only preflight manifest for a legacy RecipientGrant reconciliation.

This module deliberately accepts already-captured rows, a schema digest and
read-only object inventory. It has no database/session, storage-client,
filesystem, network, credentials or mutation interface. The caller must obtain
the source snapshot from one consistent read-only transaction and independently
hash the exact schema definition.
"""
from __future__ import annotations

from collections.abc import Iterable, Mapping
from dataclasses import dataclass, field
import hashlib
import hmac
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
_IDENTIFIER_RE = re.compile(r"^[A-Za-z_][A-Za-z0-9_]{0,62}$")
_SCHEMA_TABLE_KEYS = {
    "columns",
    "primary_key",
    "unique_constraints",
    "foreign_keys",
    "indexes",
    "check_constraints",
}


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
    # The full plan/storage object is needed by an isolated rehearsal executor,
    # but must not leak private labels, owner notes or raw object keys into logs.
    storage: LegacyGrantStoragePreflight = field(repr=False)
    plan: LegacyGrantMappingPlan = field(repr=False)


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


def hmac_compare_digest(left: str, right: str) -> bool:
    """Constant-time compare for supplied public schema digests."""
    return hmac.compare_digest(left.encode("ascii"), right.encode("ascii"))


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



def fingerprint_legacy_schema_metadata(
    schema_tables: Mapping[str, Mapping[str, Any]],
) -> str:
    """Return a stable SHA-256 over normalized read-only schema metadata.

    Each table value must contain:
      columns: [{name, type, nullable, default?}, ...]
      primary_key: [column_name, ...]
      unique_constraints: [{name, columns}, ...]
      foreign_keys: [{name, columns, referred_table, referred_columns, ondelete?}, ...]
      indexes: [{name, columns, unique, where?}, ...]
      check_constraints: [{name, sqltext}, ...]

    Tables, columns and constraints are sorted before hashing, so catalog result
    order does not affect the digest. Types/defaults/predicates/check expressions
    remain exact caller-supplied canonical strings. The function has no database
    connection and cannot read or mutate schema itself.
    """
    if not isinstance(schema_tables, Mapping) or not schema_tables:
        raise LegacyGrantReconciliationPreflightError(
            "schema_tables must be a non-empty table-name-to-metadata mapping."
        )

    normalized_tables: dict[str, Any] = {}
    for table_name, metadata in schema_tables.items():
        if not isinstance(table_name, str) or _IDENTIFIER_RE.fullmatch(table_name) is None:
            raise LegacyGrantReconciliationPreflightError("Schema inventory contains an invalid table name.")
        if table_name in normalized_tables:
            raise LegacyGrantReconciliationPreflightError("Schema inventory contains a duplicate table name.")
        if not isinstance(metadata, Mapping):
            raise LegacyGrantReconciliationPreflightError(f"{table_name} metadata must be a mapping.")
        unknown_keys = set(metadata) - _SCHEMA_TABLE_KEYS
        missing_keys = _SCHEMA_TABLE_KEYS - set(metadata)
        if unknown_keys or missing_keys:
            details = []
            if missing_keys:
                details.append("missing " + ", ".join(sorted(missing_keys)))
            if unknown_keys:
                details.append("unknown " + ", ".join(sorted(unknown_keys)))
            raise LegacyGrantReconciliationPreflightError(
                f"{table_name} schema metadata has an incomplete shape ({'; '.join(details)})."
            )

        raw_columns = metadata["columns"]
        if not isinstance(raw_columns, (tuple, list)) or not raw_columns:
            raise LegacyGrantReconciliationPreflightError(f"{table_name}.columns must be a non-empty sequence.")
        columns = []
        seen_columns: set[str] = set()
        for column in raw_columns:
            if not isinstance(column, Mapping):
                raise LegacyGrantReconciliationPreflightError(f"{table_name} contains invalid column metadata.")
            if set(column) - {"name", "type", "nullable", "default"} or not {"name", "type", "nullable"} <= set(column):
                raise LegacyGrantReconciliationPreflightError(f"{table_name} column metadata has an invalid shape.")
            name = column["name"]
            data_type = column["type"]
            nullable = column["nullable"]
            default = column.get("default")
            if not isinstance(name, str) or _IDENTIFIER_RE.fullmatch(name) is None or name in seen_columns:
                raise LegacyGrantReconciliationPreflightError(f"{table_name} contains an invalid or duplicate column name.")
            if not isinstance(data_type, str) or not data_type or data_type != data_type.strip():
                raise LegacyGrantReconciliationPreflightError(f"{table_name}.{name} type must be a non-empty canonical string.")
            if not isinstance(nullable, bool):
                raise LegacyGrantReconciliationPreflightError(f"{table_name}.{name} nullable must be boolean.")
            if default is not None and (not isinstance(default, str) or default != default.strip()):
                raise LegacyGrantReconciliationPreflightError(f"{table_name}.{name} default must be a canonical string or null.")
            seen_columns.add(name)
            columns.append({
                "name": name,
                "type": data_type,
                "nullable": nullable,
                "default": default,
            })
        columns.sort(key=lambda item: item["name"])

        def _column_sequence(value: Any, field: str, *, allow_empty: bool = True) -> tuple[str, ...]:
            if not isinstance(value, (tuple, list)) or (not allow_empty and not value):
                raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} must be a sequence of column names.")
            names = tuple(value)
            if any(not isinstance(name, str) or name not in seen_columns for name in names):
                raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} references an unknown column.")
            if len(set(names)) != len(names):
                raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} contains duplicate column names.")
            return names

        primary_key = _column_sequence(metadata["primary_key"], "primary_key", allow_empty=False)
        normalized_constraints = {}
        for field in ("unique_constraints", "foreign_keys", "indexes", "check_constraints"):
            entries = metadata[field]
            if not isinstance(entries, (tuple, list)):
                raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} must be a sequence.")
            normalized_entries = []
            seen_names: set[str] = set()
            for item in entries:
                if not isinstance(item, Mapping):
                    raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} contains invalid metadata.")
                name = item.get("name")
                if not isinstance(name, str) or not name or name != name.strip() or name in seen_names:
                    raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} has an invalid/duplicate name.")
                seen_names.add(name)
                if field == "unique_constraints":
                    if set(item) != {"name", "columns"}:
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} item has an invalid shape.")
                    entry = {"name": name, "columns": _column_sequence(item["columns"], field, allow_empty=False)}
                elif field == "foreign_keys":
                    if set(item) - {"name", "columns", "referred_table", "referred_columns", "ondelete"} or not {
                        "name", "columns", "referred_table", "referred_columns"
                    } <= set(item):
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} item has an invalid shape.")
                    referred_table = item["referred_table"]
                    if not isinstance(referred_table, str) or _IDENTIFIER_RE.fullmatch(referred_table) is None:
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} has an invalid referred table.")
                    referred_columns = item["referred_columns"]
                    if (
                        not isinstance(referred_columns, (tuple, list))
                        or not referred_columns
                        or any(not isinstance(value, str) or _IDENTIFIER_RE.fullmatch(value) is None for value in referred_columns)
                        or len(referred_columns) != len(item["columns"])
                    ):
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} has invalid referred columns.")
                    ondelete = item.get("ondelete")
                    if ondelete is not None and (not isinstance(ondelete, str) or ondelete != ondelete.strip()):
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} ondelete must be a string or null.")
                    entry = {
                        "name": name,
                        "columns": _column_sequence(item["columns"], field, allow_empty=False),
                        "referred_table": referred_table,
                        "referred_columns": tuple(referred_columns),
                        "ondelete": ondelete,
                    }
                elif field == "indexes":
                    if set(item) - {"name", "columns", "expressions", "unique", "where"} or not {
                        "name", "columns", "expressions", "unique"
                    } <= set(item):
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} item has an invalid shape.")
                    unique = item["unique"]
                    where = item.get("where")
                    raw_expressions = item["expressions"]
                    if not isinstance(unique, bool) or (where is not None and (not isinstance(where, str) or where != where.strip())):
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} has invalid unique/where metadata.")
                    if not isinstance(raw_expressions, (tuple, list)):
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} expressions must be a sequence.")
                    expressions = tuple(raw_expressions)
                    if any(not isinstance(expression, str) or not expression or expression != expression.strip() for expression in expressions):
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} contains a non-canonical expression.")
                    index_columns = _column_sequence(item["columns"], field)
                    if not index_columns and not expressions:
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} must contain a column or expression.")
                    entry = {
                        "name": name,
                        "columns": index_columns,
                        "expressions": expressions,
                        "unique": unique,
                        "where": where,
                    }
                else:
                    if set(item) != {"name", "sqltext"}:
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} item has an invalid shape.")
                    sqltext = item["sqltext"]
                    if not isinstance(sqltext, str) or not sqltext or sqltext != sqltext.strip():
                        raise LegacyGrantReconciliationPreflightError(f"{table_name}.{field} sqltext must be a canonical string.")
                    entry = {"name": name, "sqltext": sqltext}
                normalized_entries.append(entry)
            normalized_entries.sort(key=lambda entry: entry["name"])
            normalized_constraints[field] = normalized_entries

        normalized_tables[table_name] = {
            "columns": columns,
            "primary_key": primary_key,
            **normalized_constraints,
        }

    for table_name, metadata in normalized_tables.items():
        for foreign_key in metadata["foreign_keys"]:
            if foreign_key["referred_table"] not in normalized_tables:
                raise LegacyGrantReconciliationPreflightError(
                    f"{table_name} foreign key {foreign_key['name']} refers to a table absent from the schema snapshot."
                )

    encoded = json.dumps(
        normalized_tables,
        sort_keys=True,
        separators=(",", ":"),
        ensure_ascii=True,
    ).encode("ascii")
    return hashlib.sha256(encoded).hexdigest()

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
    source_schema_sha256: str | None = None,
    source_schema_metadata: Mapping[str, Mapping[str, Any]] | None = None,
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
    if source_schema_metadata is not None:
        calculated_schema_digest = fingerprint_legacy_schema_metadata(source_schema_metadata)
        if source_schema_sha256 is not None:
            supplied_schema_digest = _validate_digest(source_schema_sha256, "source_schema_sha256")
            if not hmac_compare_digest(calculated_schema_digest, supplied_schema_digest):
                raise LegacyGrantReconciliationPreflightError(
                    "source_schema_sha256 does not match the supplied canonical schema metadata."
                )
        schema_digest = calculated_schema_digest
    else:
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
