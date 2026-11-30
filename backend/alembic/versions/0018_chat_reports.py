"""Add auditable Recipient chat reports and Owner moderation actions.

Revision ID: 0018_chat_reports
Revises: 0017_folder_expected_document_count
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0018_chat_reports"
down_revision: Union[str, None] = "0017_folder_expected_document_count"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "chat_reports",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column(
            "conversation_id",
            sa.String(length=36),
            sa.ForeignKey("chat_conversations.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column(
            "grant_id",
            sa.String(length=36),
            sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column(
            "message_id",
            sa.String(length=36),
            sa.ForeignKey("chat_messages.id", ondelete="SET NULL"),
            nullable=True,
        ),
        sa.Column("reporter_role", sa.String(length=16), nullable=False),
        sa.Column("reason", sa.String(length=48), nullable=False),
        sa.Column("details", sa.String(length=500), nullable=True),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="OPEN"),
        sa.Column("review_action", sa.String(length=24), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("reviewed_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("reviewed_by", sa.String(length=120), nullable=True),
    )
    op.create_index("ix_chat_reports_conversation_id", "chat_reports", ["conversation_id"])
    op.create_index("ix_chat_reports_grant_id", "chat_reports", ["grant_id"])
    op.create_index("ix_chat_reports_status_created", "chat_reports", ["status", "created_at"])
    op.create_index("ix_chat_reports_grant_created", "chat_reports", ["grant_id", "created_at"])


def downgrade() -> None:
    op.drop_index("ix_chat_reports_grant_created", table_name="chat_reports")
    op.drop_index("ix_chat_reports_status_created", table_name="chat_reports")
    op.drop_index("ix_chat_reports_grant_id", table_name="chat_reports")
    op.drop_index("ix_chat_reports_conversation_id", table_name="chat_reports")
    op.drop_table("chat_reports")
