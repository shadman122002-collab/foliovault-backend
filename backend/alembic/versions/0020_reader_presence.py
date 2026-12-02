"""Store authenticated protected-reader heartbeat state.

Revision ID: 0020_reader_presence
Revises: 0019_owner_fcm_tokens
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0020_reader_presence"
down_revision: Union[str, None] = "0019_owner_fcm_tokens"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, None] = None


def upgrade() -> None:
    op.create_table(
        "reader_presence",
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), primary_key=True),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("document_id", sa.String(length=36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
        sa.Column("session_id", sa.String(length=36), nullable=False),
        sa.Column("is_reading", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("last_heartbeat_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_reader_presence_grant_id", "reader_presence", ["grant_id"])
    op.create_index("ix_reader_presence_document_id", "reader_presence", ["document_id"])


def downgrade() -> None:
    bind = op.get_bind()
    count = bind.execute(sa.text("SELECT COUNT(*) FROM reader_presence")).scalar_one()
    if count:
        raise RuntimeError(
            "Refusing to downgrade 0020 while reader-presence state exists. "
            "Use a forward migration so monitoring state is not silently discarded."
        )
    op.drop_index("ix_reader_presence_document_id", table_name="reader_presence")
    op.drop_index("ix_reader_presence_grant_id", table_name="reader_presence")
    op.drop_table("reader_presence")
