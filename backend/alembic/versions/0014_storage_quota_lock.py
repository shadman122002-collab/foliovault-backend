"""Create a serialized managed-object storage quota row.

Revision ID: 0014_storage_quota_lock
Revises: 0013_source_blob_cleanup_outbox
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0014_storage_quota_lock"
down_revision: Union[str, None] = "0013_source_blob_cleanup_outbox"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "storage_quota_locks",
        sa.Column("id", sa.Integer(), nullable=False),
        sa.Column("managed_bytes", sa.BigInteger(), nullable=False, server_default="0"),
        sa.Column("last_reconciled_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column(
            "updated_at",
            sa.DateTime(timezone=True),
            nullable=False,
            server_default=sa.text("CURRENT_TIMESTAMP"),
        ),
        sa.PrimaryKeyConstraint("id"),
    )
    lock_table = sa.table(
        "storage_quota_locks",
        sa.column("id", sa.Integer()),
    )
    op.bulk_insert(lock_table, [{"id": 1}])


def downgrade() -> None:
    op.drop_table("storage_quota_locks")
