"""Enforce case-insensitive uniqueness for Owner folder names.

Revision ID: 0017_folder_name_casefold
Revises: 0016_schema_bridge
"""
from __future__ import annotations

from alembic import op
import sqlalchemy as sa


revision = "0017_folder_name_casefold"
down_revision = "0016_schema_bridge"
branch_labels = None
depends_on = None


def upgrade() -> None:
    bind = op.get_bind()
    if not sa.inspect(bind).has_table("folders"):
        return

    duplicate = bind.execute(
        sa.text(
            "SELECT lower(name), COUNT(*) "
            "FROM folders GROUP BY lower(name) HAVING COUNT(*) > 1 LIMIT 1"
        )
    ).first()
    if duplicate is not None:
        raise RuntimeError(
            "Refusing to add case-insensitive folder-name uniqueness while duplicate "
            "names exist. Review and reconcile the folder names before retrying."
        )

    inspector = sa.inspect(bind)
    existing = {item["name"] for item in inspector.get_indexes("folders")}
    if "uq_folders_name_lower" not in existing:
        op.create_index(
            "uq_folders_name_lower",
            "folders",
            [sa.text("lower(name)")],
            unique=True,
        )


def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0017 is forward-only; automatic downgrade is refused.")
