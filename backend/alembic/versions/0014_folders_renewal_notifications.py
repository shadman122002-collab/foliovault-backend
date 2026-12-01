"""Add Folder organization and Owner-approved renewal notifications.

Revision ID: 0014_folder_renewal
Revises: 0013_device_policy_state
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0014_folder_renewal"
down_revision: Union[str, None] = "0013_device_policy_state"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "folders",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("name", sa.String(length=180), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("name", name="uq_folders_name"),
    )
    op.add_column("documents", sa.Column("folder_id", sa.String(length=36), nullable=True))
    # SQLite cannot add a foreign key directly; batch mode rebuilds the table
    # while preserving existing columns and data. PostgreSQL uses native ALTER.
    with op.batch_alter_table("documents") as batch_op:
        batch_op.create_foreign_key(
            "fk_documents_folder_id_folders",
            "folders",
            ["folder_id"],
            ["id"],
            ondelete="SET NULL",
        )
    op.create_index("ix_documents_folder_id", "documents", ["folder_id"])

    op.create_table(
        "renewal_requests",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="PENDING"),
        sa.Column("requested_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("decided_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("decided_by", sa.String(length=16), nullable=True),
    )
    op.create_index("ix_renewal_requests_grant_id", "renewal_requests", ["grant_id"])
    op.create_index("ix_renewal_requests_device_id", "renewal_requests", ["device_id"])
    op.create_index("ix_renewal_requests_status_created", "renewal_requests", ["status", "requested_at"])

    op.create_table(
        "app_notifications",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("recipient_role", sa.String(length=16), nullable=False),
        sa.Column("recipient_id", sa.String(length=36), nullable=True),
        sa.Column("notification_type", sa.String(length=48), nullable=False),
        sa.Column("title", sa.String(length=180), nullable=False),
        sa.Column("body", sa.String(length=500), nullable=False),
        sa.Column("related_id", sa.String(length=36), nullable=True),
        sa.Column("is_read", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_app_notifications_recipient_id", "app_notifications", ["recipient_id"])
    op.create_index("ix_app_notifications_recipient_created", "app_notifications", ["recipient_role", "created_at"])


def downgrade() -> None:
    op.drop_index("ix_app_notifications_recipient_created", table_name="app_notifications")
    op.drop_index("ix_app_notifications_recipient_id", table_name="app_notifications")
    op.drop_table("app_notifications")
    op.drop_index("ix_renewal_requests_status_created", table_name="renewal_requests")
    op.drop_index("ix_renewal_requests_device_id", table_name="renewal_requests")
    op.drop_index("ix_renewal_requests_grant_id", table_name="renewal_requests")
    op.drop_table("renewal_requests")
    op.drop_index("ix_documents_folder_id", table_name="documents")
    with op.batch_alter_table("documents") as batch_op:
        batch_op.drop_constraint("fk_documents_folder_id_folders", type_="foreignkey")
        batch_op.drop_column("folder_id")
    op.drop_table("folders")
