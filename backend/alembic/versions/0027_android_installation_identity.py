"""Persist privacy-minimal Android installation identity for global device bans.

Revision ID: 0027_android_installation_identity
Revises: 0026_owner_upload_idempotency
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0027_android_installation_identity"
down_revision: Union[str, None] = "0026_owner_upload_idempotency"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None

_TABLES = ("device_bindings", "global_device_bans")
_COLUMN = "installation_identity_hash"
_INDEXES = {
    "device_bindings": "ix_device_bindings_installation_identity_hash",
    "global_device_bans": "ix_global_device_bans_installation_identity_hash",
}


def upgrade() -> None:
    bind = op.get_bind()
    inspector = sa.inspect(bind)
    for table in _TABLES:
        if not inspector.has_table(table):
            raise RuntimeError(f"Refusing 0027 because required table {table} is missing.")
    for table in _TABLES:
        columns = {item["name"]: item for item in sa.inspect(bind).get_columns(table)}
        existing = columns.get(_COLUMN)
        if existing is None:
            op.add_column(table, sa.Column(_COLUMN, sa.String(length=64), nullable=True))
        else:
            if not isinstance(existing["type"], sa.String) or existing["type"].length not in (None, 64):
                raise RuntimeError(f"Refusing 0027 because {table}.{_COLUMN} has an incompatible type.")
            if not existing["nullable"]:
                raise RuntimeError(f"Refusing 0027 because {table}.{_COLUMN} must be nullable for legacy rows.")
    for table in _TABLES:
        index_name = _INDEXES[table]
        indexes = {item.get("name"): item for item in sa.inspect(bind).get_indexes(table)}
        existing = indexes.get(index_name)
        if existing is not None:
            if existing.get("column_names") != [_COLUMN] or existing.get("unique", False):
                raise RuntimeError(f"Refusing 0027 because {index_name} is occupied by an incompatible index.")
        else:
            op.create_index(index_name, table, [_COLUMN], unique=False)


def downgrade() -> None:
    raise RuntimeError("Migration 0027 is forward-only; do not discard installation identities used by global device bans.")
