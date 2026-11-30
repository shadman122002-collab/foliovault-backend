"""Separate chat delivery receipts from Seen/read receipts.

Revision ID: 0019_chat_message_delivery
Revises: 0018_chat_reports
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0019_chat_message_delivery"
down_revision: Union[str, None] = "0018_chat_reports"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "chat_messages",
        sa.Column("delivered_at", sa.DateTime(timezone=True), nullable=True),
    )
    # A prior Seen receipt proves that the message had already been delivered.
    op.execute(
        sa.text(
            "UPDATE chat_messages SET delivered_at = read_at "
            "WHERE read_at IS NOT NULL AND delivered_at IS NULL"
        )
    )


def downgrade() -> None:
    op.drop_column("chat_messages", "delivered_at")
