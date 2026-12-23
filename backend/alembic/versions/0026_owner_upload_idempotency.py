"""Add stable Owner PDF upload idempotency keys to documents.

Revision ID: 0026_owner_upload_idempotency
Revises: 0025_legacy_lineage_schema_reconciliation
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0026_owner_upload_idempotency"
down_revision: Union[str, None] = "0025_legacy_lineage_schema_reconciliation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None

_TABLE = "documents"
_KEY = "upload_request_key"
_FINGERPRINT = "upload_request_fingerprint"
_INDEX = "uq_documents_upload_request_key"


def upgrade() -> None:
    inspector = sa.inspect(op.get_bind())
    if not inspector.has_table(_TABLE):
        raise RuntimeError("Refusing 0026 because the documents table is missing.")
    columns = {item["name"]: item for item in inspector.get_columns(_TABLE)}
    expected = {
        _KEY: (sa.String, 36),
        _FINGERPRINT: (sa.String, 64),
    }
    for name, (kind, minimum_length) in expected.items():
        if name not in columns:
            op.add_column(_TABLE, sa.Column(name, sa.String(length=minimum_length), nullable=True))
        else:
            actual = columns[name]["type"]
            if not isinstance(actual, kind) or (actual.length is not None and actual.length < minimum_length):
                raise RuntimeError(f"Refusing 0026 because documents.{name} has an incompatible type.")
            if not columns[name]["nullable"]:
                raise RuntimeError(f"Refusing 0026 because documents.{name} is not nullable.")

    inspector = sa.inspect(op.get_bind())
    indexes = {item.get("name"): item for item in inspector.get_indexes(_TABLE)}
    existing = indexes.get(_INDEX)
    if existing is not None:
        if existing.get("column_names") != [_KEY] or not existing.get("unique", False):
            raise RuntimeError("Refusing 0026 because the idempotency index name is occupied by an incompatible index.")
        return
    op.create_index(_INDEX, _TABLE, [_KEY], unique=True)


def downgrade() -> None:
    raise RuntimeError("Migration 0026 is forward-only; do not remove durable upload idempotency identities from existing documents.")
