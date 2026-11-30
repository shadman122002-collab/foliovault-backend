"""Add global device-key language-policy state.

Revision ID: 0013_device_policy_state
Revises: 0012_device_policy_ban
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0013_device_policy_state"
down_revision: Union[str, None] = "0012_device_policy_ban"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    with op.batch_alter_table("device_bindings") as batch_op:
        batch_op.alter_column(
            "key_fingerprint",
            existing_type=sa.String(length=32),
            type_=sa.String(length=64),
            existing_nullable=False,
        )

    op.create_table(
        "device_policy_states",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("key_fingerprint", sa.String(length=64), nullable=False),
        sa.Column("violation_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("permanently_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("last_violation_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("key_fingerprint", name="uq_device_policy_key_fingerprint"),
    )
    op.create_index(
        "ix_device_policy_ban",
        "device_policy_states",
        ["key_fingerprint", "permanently_banned"],
    )


def downgrade() -> None:
    op.drop_index("ix_device_policy_ban", table_name="device_policy_states")
    op.drop_table("device_policy_states")
