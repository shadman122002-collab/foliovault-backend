"""Add clearable access history events without coupling to active grants.

Revision ID: 0004_access_events
Revises: 0003_recipient_grants
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0004_access_events"
down_revision: Union[str, None] = "0003_recipient_grants"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "access_events",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("document_id", sa.String(length=36), nullable=True),
        sa.Column("document_title", sa.String(length=180), nullable=False),
        sa.Column("recipient_label", sa.String(length=120), nullable=True),
        sa.Column("event_type", sa.String(length=48), nullable=False),
        sa.Column("device_id", sa.String(length=36), nullable=True),
        sa.Column("device_label", sa.String(length=120), nullable=True),
        sa.Column("activation_ref", sa.String(length=24), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_access_events_created_at", "access_events", ["created_at"])


def downgrade() -> None:
    op.drop_index("ix_access_events_created_at", table_name="access_events")
    op.drop_table("access_events")
