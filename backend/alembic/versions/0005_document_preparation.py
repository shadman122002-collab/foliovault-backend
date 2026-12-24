"""Add durable per-device prepared PDF pages and progress.

Revision ID: 0005_document_preparation
Revises: 0004_renewal_approval_notifications
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0005_document_preparation"
down_revision: Union[str, None] = "0004_renewal_approval_notifications"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "document_preparations",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, unique=True),
        sa.Column("document_id", sa.String(length=36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="pending"),
        sa.Column("total_pages", sa.Integer(), nullable=False),
        sa.Column("prepared_pages", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("attempt_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("last_error", sa.String(length=500), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_document_preparations_document_id", "document_preparations", ["document_id"])
    op.create_table(
        "prepared_pages",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("document_id", sa.String(length=36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
        sa.Column("page_number", sa.Integer(), nullable=False),
        sa.Column("blob_key", sa.String(length=255), nullable=False, unique=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("device_id", "page_number", name="uq_prepared_pages_device_page"),
    )
    op.create_index("ix_prepared_pages_device_id", "prepared_pages", ["device_id"])
    op.create_index("ix_prepared_pages_document_id", "prepared_pages", ["document_id"])
    op.create_index("ix_prepared_pages_document_device", "prepared_pages", ["document_id", "device_id"])


def downgrade() -> None:
    op.drop_index("ix_prepared_pages_document_device", table_name="prepared_pages")
    op.drop_index("ix_prepared_pages_document_id", table_name="prepared_pages")
    op.drop_index("ix_prepared_pages_device_id", table_name="prepared_pages")
    op.drop_table("prepared_pages")
    op.drop_index("ix_document_preparations_document_id", table_name="document_preparations")
    op.drop_table("document_preparations")
