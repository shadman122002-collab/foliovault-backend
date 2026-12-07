"""Persist access expiry, 24-hour renewal approvals and in-app activity.

Revision ID: 0004_renewal_approval_notifications
Revises: 0003_chat_moderation
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0004_renewal_approval_notifications"
down_revision: Union[str, None] = "0003_chat_moderation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column("device_bindings", sa.Column("access_expires_at", sa.DateTime(timezone=True), nullable=True))
    op.create_table(
        "renewal_requests",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("document_id", sa.String(length=36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="pending"),
        sa.Column("requested_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("decision_deadline", sa.DateTime(timezone=True), nullable=False),
        sa.Column("decided_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("approved_until", sa.DateTime(timezone=True), nullable=True),
        sa.Column("decided_by_owner_session_id", sa.String(length=36), sa.ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True),
    )
    op.create_index("ix_renewal_requests_device_id", "renewal_requests", ["device_id"])
    op.create_index("ix_renewal_requests_document_id", "renewal_requests", ["document_id"])
    op.create_index(
        "uq_renewal_one_pending_per_device",
        "renewal_requests",
        ["device_id"],
        unique=True,
        postgresql_where=sa.text("status = 'pending'"),
        sqlite_where=sa.text("status = 'pending'"),
    )
    op.create_index("ix_renewal_requests_status_deadline", "renewal_requests", ["status", "decision_deadline"])
    op.create_table(
        "vault_notifications",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("audience", sa.String(length=12), nullable=False),
        sa.Column("notification_type", sa.String(length=48), nullable=False),
        sa.Column("title", sa.String(length=160), nullable=False),
        sa.Column("body", sa.String(length=500), nullable=False),
        sa.Column("related_id", sa.String(length=36), nullable=True),
        sa.Column("read_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_vault_notifications_device_id", "vault_notifications", ["device_id"])
    op.create_index("ix_vault_notifications_audience_created", "vault_notifications", ["audience", "created_at"])
    op.create_index("ix_vault_notifications_device_created", "vault_notifications", ["device_id", "created_at"])


def downgrade() -> None:
    op.drop_index("ix_vault_notifications_device_created", table_name="vault_notifications")
    op.drop_index("ix_vault_notifications_audience_created", table_name="vault_notifications")
    op.drop_index("ix_vault_notifications_device_id", table_name="vault_notifications")
    op.drop_table("vault_notifications")
    op.drop_index("ix_renewal_requests_status_deadline", table_name="renewal_requests")
    op.drop_index("uq_renewal_one_pending_per_device", table_name="renewal_requests")
    op.drop_index("ix_renewal_requests_document_id", table_name="renewal_requests")
    op.drop_index("ix_renewal_requests_device_id", table_name="renewal_requests")
    op.drop_table("renewal_requests")
    op.drop_column("device_bindings", "access_expires_at")
