"""Separate per-document grant bans from global device-key bans.

Revision ID: 0008_security_bans
Revises: 0007_prepared_page_cleanup_queue
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0008_security_bans"
down_revision: Union[str, None] = "0007_prepared_page_cleanup_queue"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "documents",
        sa.Column("is_recipient_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
    )
    op.add_column(
        "documents",
        sa.Column("recipient_banned_at", sa.DateTime(timezone=True), nullable=True),
    )
    op.add_column(
        "documents",
        sa.Column("recipient_ban_reason", sa.String(length=240), nullable=True),
    )
    op.add_column(
        "device_bindings",
        sa.Column("is_document_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
    )
    op.add_column(
        "device_bindings",
        sa.Column("document_banned_at", sa.DateTime(timezone=True), nullable=True),
    )
    op.add_column(
        "device_bindings",
        sa.Column("document_ban_reason", sa.String(length=240), nullable=True),
    )
    op.create_table(
        "global_device_bans",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("key_fingerprint", sa.String(length=32), nullable=False, unique=True),
        sa.Column("reason", sa.String(length=240), nullable=False, server_default="Owner security policy"),
        sa.Column("banned_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("unbanned_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column(
            "banned_by_owner_session_id",
            sa.String(length=36),
            sa.ForeignKey("owner_sessions.id", ondelete="SET NULL"),
            nullable=True,
        ),
    )
    op.create_index(
        "ix_global_device_bans_key_fingerprint",
        "global_device_bans",
        ["key_fingerprint"],
        unique=True,
    )


def downgrade() -> None:
    op.drop_index("ix_global_device_bans_key_fingerprint", table_name="global_device_bans")
    op.drop_table("global_device_bans")
    op.drop_column("device_bindings", "document_ban_reason")
    op.drop_column("device_bindings", "document_banned_at")
    op.drop_column("device_bindings", "is_document_banned")
    op.drop_column("documents", "recipient_ban_reason")
    op.drop_column("documents", "recipient_banned_at")
    op.drop_column("documents", "is_recipient_banned")
