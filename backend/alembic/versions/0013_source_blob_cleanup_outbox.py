"""Track source-PDF objects across storage success and SQL commit failure.

Revision ID: 0013_source_blob_cleanup_outbox
Revises: 0012_global_ban_recovery_identity
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0013_source_blob_cleanup_outbox"
down_revision: Union[str, None] = "0012_global_ban_recovery_identity"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "source_blob_cleanups",
        sa.Column("id", sa.String(length=36), nullable=False),
        sa.Column("blob_key", sa.String(length=255), nullable=False),
        sa.Column("attempt_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("cleanup_after", sa.DateTime(timezone=True), nullable=False),
        sa.Column("last_error_code", sa.String(length=48), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("blob_key", name="uq_source_blob_cleanups_blob_key"),
    )
    op.create_index(
        "ix_source_blob_cleanups_cleanup_after",
        "source_blob_cleanups",
        ["cleanup_after"],
        unique=False,
    )


def downgrade() -> None:
    op.drop_index(
        "ix_source_blob_cleanups_cleanup_after",
        table_name="source_blob_cleanups",
    )
    op.drop_table("source_blob_cleanups")
