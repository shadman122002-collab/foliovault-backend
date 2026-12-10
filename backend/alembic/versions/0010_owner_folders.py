"""Add Owner-managed folders and optional document membership.

Revision ID: 0010_owner_folders
Revises: 0009_security_audit
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0010_owner_folders"
down_revision: Union[str, None] = "0009_security_audit"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "folders",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("name", sa.String(length=80), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_folders_created_at", "folders", ["created_at"])
    with op.batch_alter_table("documents") as batch_op:
        batch_op.add_column(sa.Column("folder_id", sa.String(length=36), nullable=True))
        batch_op.create_foreign_key(
            "fk_documents_folder_id_folders",
            "folders",
            ["folder_id"],
            ["id"],
            ondelete="SET NULL",
        )
        batch_op.create_index("ix_documents_folder_id", ["folder_id"])


def downgrade() -> None:
    with op.batch_alter_table("documents") as batch_op:
        batch_op.drop_index("ix_documents_folder_id")
        batch_op.drop_constraint("fk_documents_folder_id_folders", type_="foreignkey")
        batch_op.drop_column("folder_id")
    op.drop_index("ix_folders_created_at", table_name="folders")
    op.drop_table("folders")
