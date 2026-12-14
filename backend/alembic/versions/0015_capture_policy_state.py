"""Restore the capture-policy table present in the staging schema lineage.

Revision ID: 0015_capture_policy_state
Revises: 0014_storage_quota_lock

This table is retained for schema-history compatibility. The current application
source does not expose capture-policy routes or read this table.
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0015_capture_policy_state"
down_revision: Union[str, None] = "0014_storage_quota_lock"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "capture_policy_states",
        sa.Column("id", sa.String(), nullable=False),
        sa.Column("key_fingerprint", sa.String(), nullable=False),
        sa.Column("capture_count", sa.Integer(), server_default=sa.text("0"), nullable=False),
        sa.Column("temporary_banned_until", sa.DateTime(timezone=True), nullable=True),
        sa.Column("permanently_banned", sa.Boolean(), server_default=sa.text("false"), nullable=False),
        sa.Column("last_capture_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("key_fingerprint", name="uq_capture_policy_key_fingerprint"),
    )
    op.create_index(
        "ix_capture_policy_ban",
        "capture_policy_states",
        ["key_fingerprint", "permanently_banned", "temporary_banned_until"],
        unique=False,
    )


def downgrade() -> None:
    op.drop_index("ix_capture_policy_ban", table_name="capture_policy_states")
    op.drop_table("capture_policy_states")
