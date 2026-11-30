"""Link each chat request to its opening message.

Revision ID: 0010_chat_request_message_link
Revises: 0009_chat_sender_label_capacity
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0010_chat_request_message_link"
down_revision: Union[str, None] = "0009_chat_sender_label_capacity"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    with op.batch_alter_table("chat_messages") as batch_op:
        batch_op.add_column(sa.Column("message_request_id", sa.String(length=36), nullable=True))
        batch_op.create_foreign_key(
            "fk_chat_messages_message_request_id",
            "chat_message_requests",
            ["message_request_id"],
            ["id"],
            ondelete="SET NULL",
        )
        batch_op.create_index(
            "ix_chat_messages_message_request_id",
            ["message_request_id"],
            unique=False,
        )


def downgrade() -> None:
    with op.batch_alter_table("chat_messages") as batch_op:
        batch_op.drop_index("ix_chat_messages_message_request_id")
        batch_op.drop_constraint("fk_chat_messages_message_request_id", type_="foreignkey")
        batch_op.drop_column("message_request_id")
