"""Add expected Folder document count for incomplete upload guarding.

Revision ID: 0017_folder_expected_document_count
Revises: 0016_pending_chat_request_unique
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0017_folder_expected_document_count"
down_revision: Union[str, None] = "0016_pending_chat_request_unique"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "folders",
        sa.Column("expected_document_count", sa.Integer(), nullable=True),
    )


def downgrade() -> None:
    op.drop_column("folders", "expected_document_count")
