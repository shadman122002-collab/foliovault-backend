"""Allow only one active device binding per document.

Revision ID: 0002_one_active_device_per_document
Revises: 0001_initial_schema
Create Date: 2026-11-29
"""

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0002_one_active_device_per_document"
down_revision: Union[str, None] = "0001_initial_schema"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    bind = op.get_bind()
    duplicates = bind.execute(
        sa.text(
            "SELECT document_id, COUNT(*) AS active_count "
            "FROM device_bindings "
            "WHERE is_revoked = false "
            "GROUP BY document_id HAVING COUNT(*) > 1"
        )
    ).fetchall()
    if duplicates:
        document_ids = ", ".join(str(row[0]) for row in duplicates)
        raise RuntimeError(
            "Cannot enforce one active device per document because multiple active "
            f"bindings already exist for: {document_ids}. Revoke all but the intended "
            "device in the Owner Console, then rerun the migration."
        )

    op.create_index(
        "uq_device_bindings_one_active_per_document",
        "device_bindings",
        ["document_id"],
        unique=True,
        postgresql_where=sa.text("is_revoked = false"),
        sqlite_where=sa.text("is_revoked = 0"),
    )


def downgrade() -> None:
    op.drop_index(
        "uq_device_bindings_one_active_per_document",
        table_name="device_bindings",
    )
