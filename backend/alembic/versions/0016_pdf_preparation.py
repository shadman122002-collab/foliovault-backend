"""Persist per-grant, per-device full PDF preparation progress.

Revision ID: 0016_pdf_preparation
Revises: 0015_capture_policy_state
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0016_pdf_preparation"
down_revision: Union[str, None] = "0015_capture_policy_state"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "pdf_preparations",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("document_id", sa.String(length=36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
        sa.Column("grant_id", sa.String(length=36), sa.ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False),
        sa.Column("device_id", sa.String(length=36), sa.ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False, server_default="queued"),
        sa.Column("page_count", sa.Integer(), nullable=False),
        sa.Column("pages_ready", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("error_code", sa.String(length=64), nullable=True),
        sa.Column("error_message", sa.String(length=300), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("document_id", "grant_id", "device_id", name="uq_pdf_preparation_grant_device"),
        sa.CheckConstraint("status IN ('queued', 'processing', 'ready', 'failed')", name="ck_pdf_preparation_status"),
        sa.CheckConstraint("page_count > 0 AND pages_ready >= 0 AND pages_ready <= page_count", name="ck_pdf_preparation_page_counts"),
    )
    op.create_index("ix_pdf_preparations_document_id", "pdf_preparations", ["document_id"])
    op.create_index("ix_pdf_preparations_grant_id", "pdf_preparations", ["grant_id"])
    op.create_index("ix_pdf_preparations_device_id", "pdf_preparations", ["device_id"])
    op.create_index("ix_pdf_preparation_status_updated", "pdf_preparations", ["status", "updated_at"])


def downgrade() -> None:
    bind = op.get_bind()
    count = bind.execute(sa.text("SELECT COUNT(*) FROM pdf_preparations")).scalar_one()
    if count:
        raise RuntimeError(
            "Refusing to downgrade 0016 while PDF preparation state exists. "
            "Use a forward migration so prepared-document state is not silently discarded."
        )
    op.drop_index("ix_pdf_preparation_status_updated", table_name="pdf_preparations")
    op.drop_index("ix_pdf_preparations_device_id", table_name="pdf_preparations")
    op.drop_index("ix_pdf_preparations_grant_id", table_name="pdf_preparations")
    op.drop_index("ix_pdf_preparations_document_id", table_name="pdf_preparations")
    op.drop_table("pdf_preparations")
