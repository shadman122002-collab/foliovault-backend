"""Add durable journal and cross-process lease for legacy grant object copies.

Revision ID: 0022_legacy_grant_copy_checkpoint
Revises: 0021_device_fingerprint_compatibility
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0022_legacy_grant_copy_checkpoint"
down_revision: Union[str, None] = "0021_device_fingerprint_compatibility"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


_TABLE = "legacy_grant_copy_checkpoints"
_COLUMNS = {
    "checkpoint_key": sa.String(length=64),
    "legacy_document_id": sa.String(length=36),
    "legacy_grant_id": sa.String(length=36),
    "target_document_id": sa.String(length=36),
    "source_blob_key": sa.String(length=255),
    "target_blob_key": sa.String(length=255),
    "plan_fingerprint": sa.String(length=64),
    "status": sa.String(length=24),
    "target_ciphertext_sha256": sa.String(length=64),
    "target_wrapped_dek_b64": sa.Text(),
    "target_dek_nonce_b64": sa.String(length=64),
    "target_pdf_nonce_b64": sa.String(length=64),
    "lease_token": sa.String(length=36),
    "lease_expires_at": sa.DateTime(timezone=True),
    "attempt_count": sa.Integer(),
    "last_error_code": sa.String(length=48),
    "created_at": sa.DateTime(timezone=True),
    "updated_at": sa.DateTime(timezone=True),
    "completed_at": sa.DateTime(timezone=True),
}


_NULLABILITY = {
    "checkpoint_key": False,
    "legacy_document_id": False,
    "legacy_grant_id": False,
    "target_document_id": False,
    "source_blob_key": False,
    "target_blob_key": False,
    "plan_fingerprint": False,
    "status": False,
    "target_ciphertext_sha256": True,
    "target_wrapped_dek_b64": True,
    "target_dek_nonce_b64": True,
    "target_pdf_nonce_b64": True,
    "lease_token": True,
    "lease_expires_at": True,
    "attempt_count": False,
    "last_error_code": True,
    "created_at": False,
    "updated_at": False,
    "completed_at": True,
}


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
        if column.get("nullable") is not _NULLABILITY[name]:
            errors.append(f"{name} has incompatible nullability")
    if inspector.get_pk_constraint(_TABLE).get("constrained_columns") != ["checkpoint_key"]:
        errors.append("checkpoint_key is not the sole primary key")
    uniques = inspector.get_unique_constraints(_TABLE)
    indexes = inspector.get_indexes(_TABLE)
    has_target_unique = any(item.get("column_names") == ["target_blob_key"] for item in uniques)
    has_target_unique = has_target_unique or any(
        item.get("unique") and item.get("column_names") == ["target_blob_key"]
        for item in indexes
    )
    if not has_target_unique:
        errors.append("target_blob_key uniqueness is missing")
    lease_indexes = [
        item for item in indexes
        if item.get("name") == "ix_legacy_grant_copy_lease_expiry"
    ]
    if not lease_indexes:
        errors.append("lease expiry index is missing")
    elif (
        lease_indexes[0].get("column_names") != ["lease_expires_at"]
        or bool(lease_indexes[0].get("unique"))
    ):
        errors.append("lease expiry index has an incompatible definition")
    check_names = {item.get("name") for item in inspector.get_check_constraints(_TABLE)}
    if not {
        "ck_legacy_grant_copy_checkpoint_status",
        "ck_legacy_grant_copy_checkpoint_attempts",
    }.issubset(check_names):
        errors.append("required checkpoint state checks are missing")
    if errors:
        raise RuntimeError(
            "Existing legacy grant copy checkpoint table is incompatible: " + "; ".join(errors)
        )


def upgrade() -> None:
    inspector = sa.inspect(op.get_bind())
    if inspector.has_table(_TABLE):
        _validate_existing_table()
        return

    op.create_table(
        _TABLE,
        sa.Column("checkpoint_key", sa.String(length=64), nullable=False),
        sa.Column("legacy_document_id", sa.String(length=36), nullable=False),
        sa.Column("legacy_grant_id", sa.String(length=36), nullable=False),
        sa.Column("target_document_id", sa.String(length=36), nullable=False),
        sa.Column("source_blob_key", sa.String(length=255), nullable=False),
        sa.Column("target_blob_key", sa.String(length=255), nullable=False),
        sa.Column("plan_fingerprint", sa.String(length=64), nullable=False),
        sa.Column("status", sa.String(length=24), nullable=False),
        sa.Column("target_ciphertext_sha256", sa.String(length=64), nullable=True),
        sa.Column("target_wrapped_dek_b64", sa.Text(), nullable=True),
        sa.Column("target_dek_nonce_b64", sa.String(length=64), nullable=True),
        sa.Column("target_pdf_nonce_b64", sa.String(length=64), nullable=True),
        sa.Column("lease_token", sa.String(length=36), nullable=True),
        sa.Column("lease_expires_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("attempt_count", sa.Integer(), nullable=False),
        sa.Column("last_error_code", sa.String(length=48), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("completed_at", sa.DateTime(timezone=True), nullable=True),
        sa.PrimaryKeyConstraint("checkpoint_key", name="pk_legacy_grant_copy_checkpoints"),
        sa.UniqueConstraint("target_blob_key", name="uq_legacy_grant_copy_target_blob"),
        sa.CheckConstraint(
            "status IN ('planned', 'pending_upload', 'complete')",
            name="ck_legacy_grant_copy_checkpoint_status",
        ),
        sa.CheckConstraint(
            "attempt_count >= 0",
            name="ck_legacy_grant_copy_checkpoint_attempts",
        ),
    )
    op.create_index(
        "ix_legacy_grant_copy_lease_expiry",
        _TABLE,
        ["lease_expires_at"],
        unique=False,
    )


def downgrade() -> None:
    raise RuntimeError(
        "Migration 0022 is forward-only. Dropping the durable legacy grant copy "
        "journal could discard the only recovery state for encrypted objects."
    )
