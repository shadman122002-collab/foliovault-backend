"""Durable expiry and post-expiry notification schedule.

Revision ID: 0018_scheduled_access_notifications
Revises: 0017_fcm_device_tokens
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0018_scheduled_access_notifications"
down_revision: Union[str, None] = "0017_fcm_device_tokens"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "scheduled_access_notifications",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("document_id", sa.String(length=36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
        sa.Column("notification_type", sa.String(length=48), nullable=False),
        sa.Column("dedupe_key", sa.String(length=180), nullable=False),
        sa.Column("expected_access_expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("scheduled_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="pending"),
        sa.Column("attempts", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("processing_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("app_notification_id", sa.String(length=36), nullable=True),
        sa.Column("last_error", sa.String(length=300), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("dedupe_key", name="uq_scheduled_access_notifications_dedupe"),
        sa.CheckConstraint("status IN ('pending', 'processing', 'sent', 'cancelled')", name="ck_scheduled_access_notifications_status"),
        sa.CheckConstraint("attempts >= 0", name="ck_scheduled_access_notifications_attempts"),
    )
    op.create_index("ix_scheduled_access_notifications_due", "scheduled_access_notifications", ["status", "scheduled_at"])
    op.create_index("ix_scheduled_access_notifications_grant_id", "scheduled_access_notifications", ["grant_id"])
    op.create_index("ix_scheduled_access_notifications_device_id", "scheduled_access_notifications", ["device_id"])
    op.create_index("ix_scheduled_access_notifications_document_id", "scheduled_access_notifications", ["document_id"])


def downgrade() -> None:
    bind = op.get_bind()
    count = bind.execute(sa.text("SELECT COUNT(*) FROM scheduled_access_notifications")).scalar_one()
    if count:
        raise RuntimeError(
            "Refusing to downgrade 0018 while scheduled access notifications exist. "
            "Use a forward migration so pending expiry reminders are not silently discarded."
        )
    op.drop_index("ix_scheduled_access_notifications_document_id", table_name="scheduled_access_notifications")
    op.drop_index("ix_scheduled_access_notifications_device_id", table_name="scheduled_access_notifications")
    op.drop_index("ix_scheduled_access_notifications_grant_id", table_name="scheduled_access_notifications")
    op.drop_index("ix_scheduled_access_notifications_due", table_name="scheduled_access_notifications")
    op.drop_table("scheduled_access_notifications")
