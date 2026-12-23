"""Create durable provenance archive for completed legacy grant conversions.

Revision ID: 0023_legacy_grant_provenance_archive
Revises: 0022_legacy_grant_copy_checkpoint
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0023_legacy_grant_provenance_archive"
down_revision: Union[str, None] = "0022_legacy_grant_copy_checkpoint"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None

_TABLE = "legacy_grant_provenance"
_COLUMNS = {
    "legacy_grant_id": sa.String(length=36),
    "legacy_document_id": sa.String(length=36),
    "target_document_id": sa.String(length=36),
    "source_blob_key": sa.String(length=255),
    "target_blob_key": sa.String(length=255),
    "migration_batch_id": sa.String(length=36),
    "source_revision": sa.String(length=128),
    "source_schema_sha256": sa.String(length=64),
    "source_snapshot_sha256": sa.String(length=64),
    "mapping_plan_sha256": sa.String(length=64),
    "target_ciphertext_sha256": sa.String(length=64),
    "created_at": sa.DateTime(timezone=True),
    "verified_at": sa.DateTime(timezone=True),
}

_HASH_COLUMNS = (
    "source_schema_sha256",
    "source_snapshot_sha256",
    "mapping_plan_sha256",
    "target_ciphertext_sha256",
)


def _validate_existing_table() -> None:
    inspector = sa.inspect(op.get_bind())
    columns = {item["name"]: item for item in inspector.get_columns(_TABLE)}
    errors: list[str] = []
    for name, expected_type in _COLUMNS.items():
        column = columns.get(name)
        if column is None:
            errors.append(f"missing column {name}")
            continue
        if not isinstance(column["type"], type(expected_type)):
            errors.append(f"{name} has incompatible type")
        if getattr(expected_type, "length", None) is not None:
            actual_length = getattr(column["type"], "length", None)
            if actual_length is None or actual_length < expected_type.length:
                errors.append(f"{name} has insufficient length")
        if column.get("nullable") is not False:
            errors.append(f"{name} has incompatible nullability")

    if inspector.get_pk_constraint(_TABLE).get("constrained_columns") != ["legacy_grant_id"]:
        errors.append("legacy_grant_id is not the sole primary key")

    unique_sets = {
        tuple(item.get("column_names") or ())
        for item in inspector.get_unique_constraints(_TABLE)
    }
    unique_sets.update(
        tuple(item.get("column_names") or ())
        for item in inspector.get_indexes(_TABLE)
        if item.get("unique")
    )
    if ("target_document_id",) not in unique_sets:
        errors.append("target_document_id uniqueness is missing")
    if ("target_blob_key",) not in unique_sets:
        errors.append("target_blob_key uniqueness is missing")

    indexes = {
        item.get("name"): item for item in inspector.get_indexes(_TABLE)
    }
    batch_index = indexes.get("ix_legacy_grant_provenance_batch")
    if batch_index is None or batch_index.get("column_names") != ["migration_batch_id"] or batch_index.get("unique"):
        errors.append("migration batch index is missing or incompatible")

    checks = {item.get("name") for item in inspector.get_check_constraints(_TABLE)}
    expected_checks = {
        f"ck_legacy_grant_provenance_{name}"
        for name in _HASH_COLUMNS
    }
    if not expected_checks.issubset(checks):
        errors.append("required lowercase SHA-256 checks are missing")

    if errors:
        raise RuntimeError(
            "Existing legacy grant provenance table is incompatible: " + "; ".join(errors)
        )


def upgrade() -> None:
    inspector = sa.inspect(op.get_bind())
    if inspector.has_table(_TABLE):
        _validate_existing_table()
        return

    op.create_table(
        _TABLE,
        sa.Column("legacy_grant_id", sa.String(length=36), nullable=False),
        sa.Column("legacy_document_id", sa.String(length=36), nullable=False),
        sa.Column("target_document_id", sa.String(length=36), nullable=False),
        sa.Column("source_blob_key", sa.String(length=255), nullable=False),
        sa.Column("target_blob_key", sa.String(length=255), nullable=False),
        sa.Column("migration_batch_id", sa.String(length=36), nullable=False),
        sa.Column("source_revision", sa.String(length=128), nullable=False),
        sa.Column("source_schema_sha256", sa.String(length=64), nullable=False),
        sa.Column("source_snapshot_sha256", sa.String(length=64), nullable=False),
        sa.Column("mapping_plan_sha256", sa.String(length=64), nullable=False),
        sa.Column("target_ciphertext_sha256", sa.String(length=64), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("verified_at", sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint("legacy_grant_id", name="pk_legacy_grant_provenance"),
        sa.UniqueConstraint("target_document_id", name="uq_legacy_grant_provenance_target_document"),
        sa.UniqueConstraint("target_blob_key", name="uq_legacy_grant_provenance_target_blob"),
        sa.CheckConstraint(
            "length(source_schema_sha256) = 64 AND source_schema_sha256 = lower(source_schema_sha256)",
            name="ck_legacy_grant_provenance_source_schema_sha256",
        ),
        sa.CheckConstraint(
            "length(source_snapshot_sha256) = 64 AND source_snapshot_sha256 = lower(source_snapshot_sha256)",
            name="ck_legacy_grant_provenance_source_snapshot_sha256",
        ),
        sa.CheckConstraint(
            "length(mapping_plan_sha256) = 64 AND mapping_plan_sha256 = lower(mapping_plan_sha256)",
            name="ck_legacy_grant_provenance_mapping_plan_sha256",
        ),
        sa.CheckConstraint(
            "length(target_ciphertext_sha256) = 64 AND target_ciphertext_sha256 = lower(target_ciphertext_sha256)",
            name="ck_legacy_grant_provenance_target_ciphertext_sha256",
        ),
    )
    op.create_index(
        "ix_legacy_grant_provenance_batch",
        _TABLE,
        ["migration_batch_id"],
        unique=False,
    )
    op.create_index(
        "ix_legacy_grant_provenance_document",
        _TABLE,
        ["legacy_document_id"],
        unique=False,
    )


def downgrade() -> None:
    raise RuntimeError(
        "Migration 0023 is forward-only. Dropping legacy grant provenance would erase "
        "the only durable mapping from legacy grants to the converted document identities."
    )
