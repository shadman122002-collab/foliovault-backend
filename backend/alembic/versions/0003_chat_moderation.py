"""Grant-scoped text chat and moderation state.

Revision ID: 0003_chat
Revises: 0002_device_binding
Create Date: 2026-12-05
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0003_chat"
down_revision: Union[str, None] = "0002_device_binding"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "chat_conversations",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("owner_last_active_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("recipient_last_active_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("is_closed", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("grant_id", name="uq_chat_conversations_grant"),
    )
    op.create_index("ix_chat_conversations_grant_id", "chat_conversations", ["grant_id"])

    op.create_table(
        "chat_message_requests",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("conversation_id", sa.String(length=36), sa.ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False),
        sa.Column("sender_role", sa.String(length=16), nullable=False),
        sa.Column("status", sa.String(length=24), nullable=False, server_default="pending"),
        sa.Column("reviewed_by_role", sa.String(length=16), nullable=True),
        sa.Column("reviewed_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_chat_message_requests_conversation_id", "chat_message_requests", ["conversation_id"])
    op.create_index("ix_chat_message_requests_conversation_status", "chat_message_requests", ["conversation_id", "status"])

    op.create_table(
        "chat_messages",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("conversation_id", sa.String(length=36), sa.ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False),
        sa.Column("message_request_id", sa.String(length=36), sa.ForeignKey("chat_message_requests.id", ondelete="SET NULL"), nullable=True),
        sa.Column("sender_role", sa.String(length=16), nullable=False),
        sa.Column("sender_label", sa.String(length=120), nullable=False),
        sa.Column("body", sa.Text(), nullable=False),
        sa.Column("moderation_status", sa.String(length=24), nullable=False, server_default="approved"),
        sa.Column("moderation_reason", sa.String(length=120), nullable=True),
        sa.Column("read_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_chat_messages_conversation_id", "chat_messages", ["conversation_id"])
    op.create_index("ix_chat_messages_message_request_id", "chat_messages", ["message_request_id"])
    op.create_index("ix_chat_messages_conversation_created", "chat_messages", ["conversation_id", "created_at"])

    op.create_table(
        "chat_moderation_states",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("sender_role", sa.String(length=16), nullable=False),
        sa.Column("violation_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("permanently_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("device_key_fingerprint", sa.String(length=32), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("grant_id", "sender_role", name="uq_chat_moderation_grant_role"),
    )
    op.create_index("ix_chat_moderation_states_grant_id", "chat_moderation_states", ["grant_id"])
    op.create_index("ix_chat_moderation_device_fingerprint", "chat_moderation_states", ["device_key_fingerprint"])


def downgrade() -> None:
    op.drop_index("ix_chat_moderation_device_fingerprint", table_name="chat_moderation_states")
    op.drop_index("ix_chat_moderation_states_grant_id", table_name="chat_moderation_states")
    op.drop_table("chat_moderation_states")
    op.drop_index("ix_chat_messages_conversation_created", table_name="chat_messages")
    op.drop_index("ix_chat_messages_message_request_id", table_name="chat_messages")
    op.drop_index("ix_chat_messages_conversation_id", table_name="chat_messages")
    op.drop_table("chat_messages")
    op.drop_index("ix_chat_message_requests_conversation_status", table_name="chat_message_requests")
    op.drop_index("ix_chat_message_requests_conversation_id", table_name="chat_message_requests")
    op.drop_table("chat_message_requests")
    op.drop_index("ix_chat_conversations_grant_id", table_name="chat_conversations")
    op.drop_table("chat_conversations")
