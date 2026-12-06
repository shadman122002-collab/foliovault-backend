"""Add message read receipts.

Revision ID: 0007_chat_read_receipts
Revises: 0006_chat_foundation
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0007_chat_read_receipts"
down_revision: Union[str, None] = "0006_chat_foundation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column("chat_messages", sa.Column("read_at", sa.DateTime(timezone=True), nullable=True))


def downgrade() -> None:
    op.drop_column("chat_messages", "read_at")
