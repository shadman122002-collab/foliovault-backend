"""Enforce one pending chat request per recipient grant.

Revision ID: 0016_pending_chat_request_unique
Revises: 0015_pending_renewal_unique
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0016_pending_chat_request_unique"
down_revision: Union[str, None] = "0015_pending_renewal_unique"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_index(
        "uq_chat_message_requests_one_pending_per_grant",
        "chat_message_requests",
        ["grant_id"],
        unique=True,
        postgresql_where=sa.text("status = 'pending'"),
        sqlite_where=sa.text("status = 'pending'"),
    )


def downgrade() -> None:
    op.drop_index(
        "uq_chat_message_requests_one_pending_per_grant",
        table_name="chat_message_requests",
    )
