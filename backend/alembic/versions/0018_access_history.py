"""Restore the low-sensitivity Owner PDF access-history snapshot table.

Revision ID: 0018_access_history
Revises: 0017_folder_name_casefold

Existing legacy access_events tables and rows are retained in place; no access
policy, device grant, document or session state is changed.
"""
from __future__ import annotations

from alembic import op
import sqlalchemy as sa


revision = "0018_access_history"
down_revision = "0017_folder_name_casefold"
branch_labels = None
depends_on = None


def _inspector():
    return sa.inspect(op.get_bind())


def _has_table(name: str) -> bool:
    return _inspector().has_table(name)


def _columns(table: str) -> dict[str, dict]:
    return {item["name"]: item for item in _inspector().get_columns(table)}


_REQUIRED = {
    "id": (sa.String, 36, None),
    "document_title": (sa.String, 180, False),
    "event_type": (sa.String, 48, False),
    "created_at": (sa.DateTime, None, False),
}
_OPTIONAL = {
    "document_id": (sa.String, 36),
    "recipient_label": (sa.String, 120),
    "device_id": (sa.String, 36),
    "device_label": (sa.String, 120),
    "activation_ref": (sa.String, 24),
}


def _validate_existing_access_events() -> dict[str, dict]:
    inspector = _inspector()
    columns = _columns("access_events")
    missing = sorted(set(_REQUIRED) - set(columns))
    if missing:
        raise RuntimeError(
            "Refusing to reinterpret the existing access_events table; required "
            "snapshot columns are missing: " + ", ".join(missing)
        )
    if inspector.get_pk_constraint("access_events").get("constrained_columns") != ["id"]:
        raise RuntimeError(
            "Refusing to reuse access_events without id as its sole primary key."
        )

    for name, (expected_type, minimum_length, expected_nullable) in _REQUIRED.items():
        column = columns[name]
        actual_type = column["type"]
        if not isinstance(actual_type, expected_type):
            raise RuntimeError(
                f"Refusing to reuse access_events with incompatible {name} column type."
            )
        if (
            minimum_length is not None
            and actual_type.length is not None
            and actual_type.length < minimum_length
        ):
            raise RuntimeError(
                f"Refusing to reuse access_events with undersized {name} column."
            )
        if expected_nullable is not None and column["nullable"] != expected_nullable:
            raise RuntimeError(
                f"Refusing to reuse access_events with incompatible {name} nullability."
            )

    for name, (expected_type, minimum_length) in _OPTIONAL.items():
        if name not in columns:
            continue
        column = columns[name]
        actual_type = column["type"]
        if (
            not isinstance(actual_type, expected_type)
            or (
                actual_type.length is not None
                and actual_type.length < minimum_length
            )
            or not column["nullable"]
        ):
            raise RuntimeError(
                f"Refusing to reuse access_events with incompatible optional {name} column."
            )
    return columns


def _ensure_created_at_index() -> None:
    table = "access_events"
    index_name = "ix_access_events_created_at"
    indexes = _inspector().get_indexes(table)
    named = next((item for item in indexes if item.get("name") == index_name), None)
    if (
        named is not None
        and named.get("column_names") == ["created_at"]
        and not bool(named.get("unique", False))
    ):
        return
    # Validate the exact definition, not only the index name.
    for item in indexes:
        if item.get("name") == index_name or item.get("column_names") == ["created_at"]:
            op.drop_index(item["name"], table_name=table)
    op.create_index(index_name, table, ["created_at"], unique=False)


def upgrade() -> None:
    table_exists = _has_table("access_events")
    columns = _validate_existing_access_events() if table_exists else None

    # Validate the entire existing snapshot before the first ALTER TABLE.
    if not table_exists:
        op.create_table(
            "access_events",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("document_id", sa.String(36), nullable=True),
            sa.Column("document_title", sa.String(180), nullable=False),
            sa.Column("recipient_label", sa.String(120), nullable=True),
            sa.Column("event_type", sa.String(48), nullable=False),
            sa.Column("device_id", sa.String(36), nullable=True),
            sa.Column("device_label", sa.String(120), nullable=True),
            sa.Column("activation_ref", sa.String(24), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )
    else:
        for name, (column_type, minimum_length) in _OPTIONAL.items():
            if name not in columns:
                op.add_column(
                    "access_events",
                    sa.Column(name, column_type(minimum_length), nullable=True),
                )

    _ensure_created_at_index()

def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0018 is forward-only; access history is preserved.")
