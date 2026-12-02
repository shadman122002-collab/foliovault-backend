"""Persist registered-key capture escalation state.

Revision ID: 0015_capture_policy_state
Revises: 0014_folder_renewal
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0015_capture_policy_state"
down_revision: Union[str, None] = "0014_folder_renewal"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "capture_policy_states",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("key_fingerprint", sa.String(length=64), nullable=False),
        sa.Column("capture_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("temporary_banned_until", sa.DateTime(timezone=True), nullable=True),
        sa.Column("permanently_banned", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("last_capture_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("key_fingerprint", name="uq_capture_policy_key_fingerprint"),
    )
    op.create_index(
        "ix_capture_policy_ban",
        "capture_policy_states",
        ["key_fingerprint", "permanently_banned", "temporary_banned_until"],
    )


def downgrade() -> None:
    bind = op.get_bind()
    count = bind.execute(sa.text("SELECT COUNT(*) FROM capture_policy_states")).scalar_one()
    if count:
        raise RuntimeError(
            "Refusing to downgrade 0015 while capture-policy history exists. "
            "Use a forward migration so security history is not silently discarded."
        )
    op.drop_index("ix_capture_policy_ban", table_name="capture_policy_states")
    op.drop_table("capture_policy_states")
