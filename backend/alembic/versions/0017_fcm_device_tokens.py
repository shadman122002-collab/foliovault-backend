"""Store encrypted, per-device FCM tokens for system push delivery.

Revision ID: 0017_fcm_device_tokens
Revises: 0016_pdf_preparation
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0017_fcm_device_tokens"
down_revision: Union[str, None] = "0016_pdf_preparation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "fcm_device_tokens",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("token_ciphertext_b64", sa.Text(), nullable=False),
        sa.Column("token_nonce_b64", sa.String(length=24), nullable=False),
        sa.Column("token_digest", sa.String(length=64), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("device_id", name="uq_fcm_device_tokens_device"),
    )
    op.create_index("ix_fcm_device_tokens_grant", "fcm_device_tokens", ["grant_id"])
    op.create_index("ix_fcm_device_tokens_digest", "fcm_device_tokens", ["token_digest"])


def downgrade() -> None:
    bind = op.get_bind()
    count = bind.execute(sa.text("SELECT COUNT(*) FROM fcm_device_tokens")).scalar_one()
    if count:
        raise RuntimeError(
            "Refusing to downgrade 0017 while registered device push tokens exist. "
            "Use a forward migration so notification delivery state is not silently discarded."
        )
    op.drop_index("ix_fcm_device_tokens_digest", table_name="fcm_device_tokens")
    op.drop_index("ix_fcm_device_tokens_grant", table_name="fcm_device_tokens")
    op.drop_table("fcm_device_tokens")
