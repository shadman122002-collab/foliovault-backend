"""Create chat conversations, message requests, and moderated messages.

Revision ID: 0006_chat_foundation
Revises: 0005_device_access_expiry
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0006_chat_foundation"
down_revision: Union[str, None] = "0005_device_access_expiry"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "chat_conversations",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("is_closed", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("grant_id", name="uq_chat_conversations_grant"),
    )
    op.create_index("ix_chat_conversations_updated_at", "chat_conversations", ["updated_at"])

    op.create_table(
        "chat_message_requests",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("conversation_id", sa.String(length=36), sa.ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="pending"),
        sa.Column("initial_message", sa.String(length=2000), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("decided_at", sa.DateTime(timezone=True), nullable=True),
    )
    op.create_index("ix_chat_message_requests_conversation_id", "chat_message_requests", ["conversation_id"])
    op.create_index("ix_chat_message_requests_grant_id", "chat_message_requests", ["grant_id"])
    op.create_index("ix_chat_message_requests_grant_status", "chat_message_requests", ["grant_id", "status"])

    op.create_table(
        "chat_messages",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("conversation_id", sa.String(length=36), sa.ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False),
        sa.Column("sender_role", sa.String(length=16), nullable=False),
        sa.Column("sender_label", sa.String(length=32), nullable=False),
        sa.Column("message_type", sa.String(length=16), nullable=False, server_default="text"),
        sa.Column("body", sa.Text(), nullable=True),
        sa.Column("audio_object_key", sa.String(length=255), nullable=True),
        sa.Column("audio_duration_seconds", sa.Integer(), nullable=True),
        sa.Column("transcript", sa.Text(), nullable=True),
        sa.Column("moderation_status", sa.String(length=24), nullable=False, server_default="pending"),
        sa.Column("moderation_reason", sa.String(length=120), nullable=True),
        sa.Column("is_deleted", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("edited_at", sa.DateTime(timezone=True), nullable=True),
    )
    op.create_index("ix_chat_messages_conversation_id", "chat_messages", ["conversation_id"])
    op.create_index("ix_chat_messages_conversation_created", "chat_messages", ["conversation_id", "created_at"])
    op.create_index("ix_chat_messages_moderation_status", "chat_messages", ["moderation_status"])


def downgrade() -> None:
    op.drop_index("ix_chat_messages_moderation_status", table_name="chat_messages")
    op.drop_index("ix_chat_messages_conversation_created", table_name="chat_messages")
    op.drop_index("ix_chat_messages_conversation_id", table_name="chat_messages")
    op.drop_table("chat_messages")
    op.drop_index("ix_chat_message_requests_grant_status", table_name="chat_message_requests")
    op.drop_index("ix_chat_message_requests_grant_id", table_name="chat_message_requests")
    op.drop_index("ix_chat_message_requests_conversation_id", table_name="chat_message_requests")
    op.drop_table("chat_message_requests")
    op.drop_index("ix_chat_conversations_updated_at", table_name="chat_conversations")
    op.drop_table("chat_conversations")
