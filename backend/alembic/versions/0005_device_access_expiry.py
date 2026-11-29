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


def upgrade() -> None:
    op.add_column(
        "device_bindings",
        sa.Column("access_expires_at", sa.DateTime(timezone=True), nullable=True),
    )
    # Give already-bound devices one transition window after this migration.
    transition_expiry = datetime.now(timezone.utc) + timedelta(hours=24)
    bind = op.get_bind()
    bind.execute(
        sa.text("UPDATE device_bindings SET access_expires_at = :expiry WHERE access_expires_at IS NULL"),
        {"expiry": transition_expiry},
    )
    # SQLite cannot ALTER COLUMN SET NOT NULL directly. Batch mode uses a
    # safe table-recreate operation on SQLite and a regular alter on PostgreSQL.
    with op.batch_alter_table("device_bindings") as batch_op:
        batch_op.alter_column(
            "access_expires_at",
            existing_type=sa.DateTime(timezone=True),
            nullable=False,
        )


def downgrade() -> None:
    op.drop_column("device_bindings", "access_expires_at")
