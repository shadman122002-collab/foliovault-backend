"""Bind global-device-ban recovery to the previously authorized signing key.

Revision ID: 0012_global_ban_recovery_identity
Revises: 0011_chat_management
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0012_global_ban_recovery_identity"
down_revision: Union[str, None] = "0011_chat_management"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    with op.batch_alter_table("documents") as batch_op:
        batch_op.add_column(
            sa.Column("global_ban_recovery_fingerprint", sa.String(length=32), nullable=True)
        )

    with op.batch_alter_table("activation_codes") as batch_op:
        batch_op.add_column(
            sa.Column("required_key_fingerprint", sa.String(length=32), nullable=True)
        )

    with op.batch_alter_table("device_bindings") as batch_op:
        batch_op.add_column(
            sa.Column(
                "is_global_ban_recovery_pending",
                sa.Boolean(),
                nullable=False,
                server_default=sa.false(),
            )
        )
        batch_op.add_column(
            sa.Column("global_ban_recovery_confirmed_at", sa.DateTime(timezone=True), nullable=True)
        )


def downgrade() -> None:
    with op.batch_alter_table("device_bindings") as batch_op:
        batch_op.drop_column("global_ban_recovery_confirmed_at")
        batch_op.drop_column("is_global_ban_recovery_pending")

    with op.batch_alter_table("activation_codes") as batch_op:
        batch_op.drop_column("required_key_fingerprint")

    with op.batch_alter_table("documents") as batch_op:
        batch_op.drop_column("global_ban_recovery_fingerprint")
