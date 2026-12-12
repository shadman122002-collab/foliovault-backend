"""Widen Alembic's own revision column before longer revision IDs are used.

Revision ID: 0003a_version_width
Revises: 0003_chat
"""

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0003a_version_width"
down_revision: Union[str, None] = "0003_chat"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Alembic's default version_num is VARCHAR(32). The subsequent checked-in
    # revision IDs include values longer than 32 characters, so widen the
    # metadata column before Alembic records the next revision.
    with op.batch_alter_table("alembic_version") as batch_op:
        batch_op.alter_column(
            "version_num",
            existing_type=sa.String(length=32),
            type_=sa.String(length=128),
            existing_nullable=False,
        )


def downgrade() -> None:
    # Alembic first moves the recorded revision back to this short ID before
    # executing this downgrade, so narrowing the metadata column is safe.
    with op.batch_alter_table("alembic_version") as batch_op:
        batch_op.alter_column(
            "version_num",
            existing_type=sa.String(length=128),
            type_=sa.String(length=32),
            existing_nullable=False,
        )
