"""Persist language-filter strikes and chat-only bans per grant and role.

Revision ID: 0011_chat_language_moderation
Revises: 0010_chat_request_message_link
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0011_chat_language_moderation"
down_revision: Union[str, None] = "0010_chat_request_message_link"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "chat_moderation_states",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("sender_role", sa.String(length=16), nullable=False),
        sa.Column("violation_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("permanently_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("last_violation_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("grant_id", "sender_role", name="uq_chat_moderation_grant_role"),
    )
    op.create_index("ix_chat_moderation_states_grant", "chat_moderation_states", ["grant_id"])


def downgrade() -> None:
    op.drop_index("ix_chat_moderation_states_grant", table_name="chat_moderation_states")
    op.drop_table("chat_moderation_states")
