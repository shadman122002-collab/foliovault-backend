"""Add minimal audit trail for Owner security-policy changes.

Revision ID: 0009_security_audit
Revises: 0008_security_bans
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0009_security_audit"
down_revision: Union[str, None] = "0008_security_bans"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "security_audit_events",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("event_type", sa.String(length=48), nullable=False),
        sa.Column("subject_type", sa.String(length=24), nullable=False),
        sa.Column("subject_id", sa.String(length=36), nullable=False),
        sa.Column("key_fingerprint", sa.String(length=32), nullable=True),
        sa.Column("reason", sa.String(length=240), nullable=False),
        sa.Column(
            "owner_session_id",
            sa.String(length=36),
            sa.ForeignKey("owner_sessions.id", ondelete="SET NULL"),
            nullable=True,
        ),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_security_audit_events_created_at", "security_audit_events", ["created_at"])
    op.create_index(
        "ix_security_audit_events_subject",
        "security_audit_events",
        ["subject_type", "subject_id"],
    )


def downgrade() -> None:
    op.drop_index("ix_security_audit_events_subject", table_name="security_audit_events")
    op.drop_index("ix_security_audit_events_created_at", table_name="security_audit_events")
    op.drop_table("security_audit_events")
