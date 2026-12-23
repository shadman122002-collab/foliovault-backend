"""Add a strict 24-hour access window to each approved device grant.

Revision ID: 0005_device_access_expiry
Revises: 0004_access_events
"""
from datetime import datetime, timedelta, timezone
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0005_device_access_expiry"
down_revision: Union[str, None] = "0004_access_events"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def _ensure_access_expiry_column() -> None:
    inspector = sa.inspect(op.get_bind())
    columns = {item["name"]: item for item in inspector.get_columns("device_bindings")}
    if "access_expires_at" not in columns:
        op.add_column(
            "device_bindings",
            sa.Column("access_expires_at", sa.DateTime(timezone=True), nullable=True),
        )
        columns = {item["name"]: item for item in sa.inspect(op.get_bind()).get_columns("device_bindings")}

    bind = op.get_bind()
    transition_expiry = datetime.now(timezone.utc) + timedelta(hours=24)
    bind.execute(
        sa.text(
            "UPDATE device_bindings SET access_expires_at = :expiry "
            "WHERE access_expires_at IS NULL"
        ),
        {"expiry": transition_expiry},
    )

    column = columns["access_expires_at"]
    if column["nullable"]:
        with op.batch_alter_table("device_bindings") as batch:
            batch.alter_column(
                "access_expires_at",
                existing_type=column["type"],
                existing_nullable=True,
                nullable=False,
            )


def upgrade() -> None:
    # The canonical branch's 0004 revision may already have added this column.
    # Preserve all existing non-null expiry values; only fill null legacy rows.
    _ensure_access_expiry_column()


def downgrade() -> None:
    if "access_expires_at" in {
        item["name"] for item in sa.inspect(op.get_bind()).get_columns("device_bindings")
    }:
        op.drop_column("device_bindings", "access_expires_at")
