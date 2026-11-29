"""Add independent recipient grants and one active device per grant.

Revision ID: 0003_recipient_grants
Revises: 0002_device_binding
"""
from typing import Sequence, Union
import uuid

from alembic import op
import sqlalchemy as sa

revision: str = "0003_recipient_grants"
down_revision: Union[str, None] = "0002_device_binding"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "recipient_grants",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("document_id", sa.String(length=36), sa.ForeignKey("documents.id", ondelete="CASCADE"), nullable=False),
        sa.Column("recipient_label", sa.String(length=120), nullable=False),
        sa.Column("is_revoked", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("revoked_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    )
    op.create_index("ix_recipient_grants_document_id", "recipient_grants", ["document_id"])

    for table in ("activation_codes", "device_bindings", "auth_challenges"):
        with op.batch_alter_table(table) as batch:
            batch.add_column(sa.Column("grant_id", sa.String(length=36), nullable=True))

    bind = op.get_bind()
    docs = bind.execute(sa.text("SELECT id, recipient_label, created_at FROM documents")).fetchall()
    for doc in docs:
        grant_id = str(uuid.uuid4())
        bind.execute(
            sa.text(
                "INSERT INTO recipient_grants (id, document_id, recipient_label, is_revoked, created_at) "
                "VALUES (:id, :document_id, :label, :revoked, :created_at)"
            ),
            {"id": grant_id, "document_id": doc.id, "label": doc.recipient_label, "revoked": False, "created_at": doc.created_at},
        )
        for table in ("activation_codes", "device_bindings", "auth_challenges"):
            bind.execute(
                sa.text(f"UPDATE {table} SET grant_id = :grant_id WHERE document_id = :document_id"),
                {"grant_id": grant_id, "document_id": doc.id},
            )

    for table in ("activation_codes", "device_bindings", "auth_challenges"):
        with op.batch_alter_table(table) as batch:
            batch.alter_column("grant_id", existing_type=sa.String(length=36), nullable=False)
            batch.create_foreign_key(
                f"fk_{table}_grant_id_recipient_grants",
                "recipient_grants",
                ["grant_id"],
                ["id"],
                ondelete="CASCADE",
            )
            batch.create_index(f"ix_{table}_grant_id", ["grant_id"])

    op.drop_index("uq_device_bindings_one_active_per_document", table_name="device_bindings")
    op.create_index(
        "uq_device_bindings_one_active_per_grant",
        "device_bindings",
        ["grant_id"],
        unique=True,
        postgresql_where=sa.text("is_revoked = false"),
        sqlite_where=sa.text("is_revoked = 0"),
    )


def downgrade() -> None:
    bind = op.get_bind()
    duplicates = bind.execute(
        sa.text(
            "SELECT document_id, COUNT(*) FROM device_bindings "
            "WHERE is_revoked = false GROUP BY document_id HAVING COUNT(*) > 1"
        )
    ).fetchall()
    if duplicates:
        ids = ", ".join(str(row[0]) for row in duplicates)
        raise RuntimeError(
            "Cannot downgrade recipient grants: multiple active devices exist for documents "
            f"{ids}. Revoke all but one device per document before downgrading."
        )

    op.drop_index("uq_device_bindings_one_active_per_grant", table_name="device_bindings")
    op.create_index(
        "uq_device_bindings_one_active_per_document",
        "device_bindings",
        ["document_id"],
        unique=True,
        postgresql_where=sa.text("is_revoked = false"),
        sqlite_where=sa.text("is_revoked = 0"),
    )
    for table in ("activation_codes", "device_bindings", "auth_challenges"):
        with op.batch_alter_table(table) as batch:
            batch.drop_index(f"ix_{table}_grant_id")
            batch.drop_constraint(f"fk_{table}_grant_id_recipient_grants", type_="foreignkey")
            batch.drop_column("grant_id")
    op.drop_index("ix_recipient_grants_document_id", table_name="recipient_grants")
    op.drop_table("recipient_grants")
