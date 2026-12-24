"""Preserve legacy full-length device-key fingerprints alongside Android aliases.

Revision ID: 0021_device_fingerprint_compatibility
Revises: 0020_android_key_attestation

Older FolioVault server builds persisted the full SHA-256 SPKI fingerprint
(64 hexadecimal characters). Current Android local binding uses the leading
16 characters. Both are valid representations of the exact same key and must
remain usable until all legacy records have been safely reconciled.
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0021_device_fingerprint_compatibility"
down_revision: Union[str, None] = "0020_android_key_attestation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


_FINGERPRINT_COLUMNS = {
    "device_bindings": ("key_fingerprint",),
    "global_device_bans": ("key_fingerprint",),
    "security_audit_events": ("key_fingerprint",),
    "documents": ("global_ban_recovery_fingerprint",),
    "activation_codes": ("required_key_fingerprint",),
    "chat_moderation_states": ("device_key_fingerprint",),
}


def _preflight() -> dict[tuple[str, str], dict]:
    inspector = sa.inspect(op.get_bind())
    changes: dict[tuple[str, str], dict] = {}
    errors: list[str] = []
    for table, columns in _FINGERPRINT_COLUMNS.items():
        if not inspector.has_table(table):
            errors.append(f"{table} table is missing")
            continue
        existing = {item["name"]: item for item in inspector.get_columns(table)}
        for name in columns:
            column = existing.get(name)
            if column is None:
                errors.append(f"{table}.{name} is missing")
                continue
            column_type = column["type"]
            if not isinstance(column_type, sa.String):
                errors.append(f"{table}.{name} is not a string column")
                continue
            current_length = column_type.length
            if current_length is not None and current_length < 64:
                changes[(table, name)] = column
    if errors:
        raise RuntimeError(
            "Cannot widen device-key fingerprint columns: " + "; ".join(errors)
        )
    return changes


def upgrade() -> None:
    # Validate every target before applying the first DDL statement. This keeps
    # a partially reconciled schema from being mistaken for a complete migration.
    changes = _preflight()
    dialect = op.get_bind().dialect.name
    for (table, name), column in changes.items():
        if dialect == "sqlite":
            with op.batch_alter_table(table) as batch:
                batch.alter_column(
                    name,
                    existing_type=column["type"],
                    existing_nullable=column["nullable"],
                    type_=sa.String(length=64),
                )
        else:
            op.alter_column(
                table,
                name,
                existing_type=column["type"],
                existing_nullable=column["nullable"],
                type_=sa.String(length=64),
            )


def downgrade() -> None:
    raise RuntimeError(
        "Migration 0021 is forward-only. Narrowing fingerprint columns can "
        "truncate legacy device identities and break ban/recovery enforcement."
    )
