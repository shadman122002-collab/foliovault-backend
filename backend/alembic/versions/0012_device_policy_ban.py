"""Add key-bound FolioVault device ban lookup.

Revision ID: 0012_device_policy_ban
Revises: 0011_chat_language_moderation
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0012_device_policy_ban"
down_revision: Union[str, None] = "0011_chat_language_moderation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "chat_moderation_states",
        sa.Column("device_key_fingerprint", sa.String(length=32), nullable=True),
    )
    op.create_index(
        "ix_chat_moderation_device_ban",
        "chat_moderation_states",
        ["device_key_fingerprint", "permanently_banned"],
    )


def downgrade() -> None:
    op.drop_index("ix_chat_moderation_device_ban", table_name="chat_moderation_states")
    op.drop_column("chat_moderation_states", "device_key_fingerprint")
