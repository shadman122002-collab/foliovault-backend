"""Increase chat sender-label capacity to match recipient labels.

Revision ID: 0009_chat_sender_label_capacity
Revises: 0008_chat_presence
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0009_chat_sender_label_capacity"
down_revision: Union[str, None] = "0008_chat_presence"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Recipient labels are accepted up to 120 characters by the API.
    # Use batch mode so SQLite validation and PostgreSQL production both work.
    with op.batch_alter_table("chat_messages") as batch_op:
        batch_op.alter_column(
            "sender_label",
            existing_type=sa.String(length=32),
            type_=sa.String(length=120),
            existing_nullable=False,
        )


def downgrade() -> None:
    with op.batch_alter_table("chat_messages") as batch_op:
        batch_op.alter_column(
            "sender_label",
            existing_type=sa.String(length=120),
            type_=sa.String(length=32),
            existing_nullable=False,
        )
