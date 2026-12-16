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


def upgrade() -> None:
    if not _has_table("access_events"):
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
        columns = _columns("access_events")
        required = {"id", "document_title", "event_type", "created_at"}
        missing_required = sorted(required - set(columns))
        if missing_required:
            raise RuntimeError(
                "Refusing to reinterpret the existing access_events table; required "
                "snapshot columns are missing: " + ", ".join(missing_required)
            )
        optional = {
            "document_id": sa.String(36),
            "recipient_label": sa.String(120),
            "device_id": sa.String(36),
            "device_label": sa.String(120),
            "activation_ref": sa.String(24),
        }
        for name, column_type in optional.items():
            if name not in columns:
                op.add_column("access_events", sa.Column(name, column_type, nullable=True))

    existing_indexes = {item["name"] for item in _inspector().get_indexes("access_events")}
    if "ix_access_events_created_at" not in existing_indexes:
        op.create_index("ix_access_events_created_at", "access_events", ["created_at"])


def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0018 is forward-only; access history is preserved.")
