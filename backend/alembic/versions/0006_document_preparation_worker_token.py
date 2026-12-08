"""Add the per-attempt preparation worker lease token.

Revision ID: 0006_document_preparation_worker_token
Revises: 0005_document_preparation
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0006_document_preparation_worker_token"
down_revision: Union[str, None] = "0005_document_preparation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "document_preparations",
        sa.Column("worker_token", sa.String(length=36), nullable=True),
    )


def downgrade() -> None:
    op.drop_column("document_preparations", "worker_token")
