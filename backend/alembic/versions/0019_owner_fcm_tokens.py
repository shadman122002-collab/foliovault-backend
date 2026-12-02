"""Store encrypted Owner system-push tokens.

Revision ID: 0019_owner_fcm_tokens
Revises: 0018_scheduled_access_notifications
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0019_owner_fcm_tokens"
down_revision: Union[str, None] = "0018_scheduled_access_notifications"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "owner_fcm_tokens",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("token_ciphertext_b64", sa.Text(), nullable=False),
        sa.Column("token_nonce_b64", sa.String(length=24), nullable=False),
        sa.Column("token_digest", sa.String(length=64), nullable=False, unique=True),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )


def downgrade() -> None:
    bind = op.get_bind()
    count = bind.execute(sa.text("SELECT COUNT(*) FROM owner_fcm_tokens")).scalar_one()
    if count:
        raise RuntimeError(
            "Refusing to downgrade 0019 while Owner push tokens exist. "
            "Use a forward migration so Owner notification delivery state is not silently discarded."
        )
    op.drop_table("owner_fcm_tokens")
