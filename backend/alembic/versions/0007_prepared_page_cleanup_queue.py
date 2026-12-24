"""Track orphaned encrypted page blobs for retryable cleanup.

Revision ID: 0007_prepared_page_cleanup_queue
Revises: 0006_preparation_worker_lease
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0007_prepared_page_cleanup_queue"
down_revision: Union[str, None] = "0006_preparation_worker_lease"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "prepared_page_cleanups",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column(
            "device_id",
            sa.String(length=36),
            sa.ForeignKey("device_bindings.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column(
            "document_id",
            sa.String(length=36),
            sa.ForeignKey("documents.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("blob_key", sa.String(length=255), nullable=False, unique=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index(
        "ix_prepared_page_cleanups_device",
        "prepared_page_cleanups",
        ["device_id"],
    )


def downgrade() -> None:
    op.drop_index("ix_prepared_page_cleanups_device", table_name="prepared_page_cleanups")
    op.drop_table("prepared_page_cleanups")
