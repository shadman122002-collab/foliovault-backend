"""Add chat conversation lifecycle and private moderation reports.

Revision ID: 0011_chat_management
Revises: 0010_owner_folders
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0011_chat_management"
down_revision: Union[str, None] = "0010_owner_folders"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    with op.batch_alter_table("chat_conversations") as batch_op:
        batch_op.add_column(sa.Column("closed_by_role", sa.String(length=16), nullable=True))
        batch_op.add_column(sa.Column("closed_at", sa.DateTime(timezone=True), nullable=True))
        batch_op.add_column(sa.Column("blocked_by_owner", sa.Boolean(), nullable=False, server_default=sa.false()))
        batch_op.add_column(sa.Column("blocked_by_recipient", sa.Boolean(), nullable=False, server_default=sa.false()))

    op.create_table(
        "chat_reports",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("conversation_id", sa.String(length=36), sa.ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False),
        sa.Column("message_id", sa.String(length=36), sa.ForeignKey("chat_messages.id", ondelete="SET NULL"), nullable=True),
        sa.Column("reporter_role", sa.String(length=16), nullable=False),
        sa.Column("category", sa.String(length=32), nullable=False),
        sa.Column("details", sa.Text(), nullable=False, server_default=""),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="open"),
        sa.Column("review_note", sa.String(length=500), nullable=False, server_default=""),
        sa.Column("reviewed_by_owner_session_id", sa.String(length=36), sa.ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True),
        sa.Column("reviewed_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_chat_reports_status_created", "chat_reports", ["status", "created_at"])
    op.create_index("ix_chat_reports_conversation_created", "chat_reports", ["conversation_id", "created_at"])
    op.create_index("ix_chat_reports_message_id", "chat_reports", ["message_id"])


def downgrade() -> None:
    op.drop_index("ix_chat_reports_message_id", table_name="chat_reports")
    op.drop_index("ix_chat_reports_conversation_created", table_name="chat_reports")
    op.drop_index("ix_chat_reports_status_created", table_name="chat_reports")
    op.drop_table("chat_reports")
    with op.batch_alter_table("chat_conversations") as batch_op:
        batch_op.drop_column("blocked_by_recipient")
        batch_op.drop_column("blocked_by_owner")
        batch_op.drop_column("closed_at")
        batch_op.drop_column("closed_by_role")
