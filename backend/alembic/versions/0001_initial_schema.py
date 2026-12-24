"""Initial FolioVault schema with owner credentials, sessions, page counts, and atomic request nonces

Revision ID: 0001_initial_schema
Revises:
Create Date: 2026-11-28 00:00:00.000000
"""

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0001_initial_schema"
down_revision: Union[str, None] = None
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "owner_credentials",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("version", sa.Integer(), nullable=False, unique=True),
        sa.Column("password_hash", sa.Text(), nullable=False),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("revoked_at", sa.DateTime(timezone=True), nullable=True),
    )

    op.create_table(
        "owner_sessions",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column(
            "credential_id",
            sa.String(length=36),
            sa.ForeignKey("owner_credentials.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("token_hash", sa.String(length=64), nullable=False, unique=True),
        sa.Column("is_revoked", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_owner_sessions_credential_id", "owner_sessions", ["credential_id"])

    op.create_table(
        "documents",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column("title", sa.String(length=180), nullable=False),
        sa.Column("recipient_label", sa.String(length=120), nullable=False),
        sa.Column("owner_note", sa.String(length=500), nullable=False, server_default=""),
        sa.Column("blob_key", sa.String(length=255), nullable=False),
        sa.Column("wrapped_dek_b64", sa.Text(), nullable=False),
        sa.Column("dek_nonce_b64", sa.String(length=64), nullable=False),
        sa.Column("pdf_nonce_b64", sa.String(length=64), nullable=False),
        sa.Column("file_size_bytes", sa.Integer(), nullable=False),
        sa.Column("page_count", sa.Integer(), nullable=False),
        sa.Column("plaintext_sha256", sa.String(length=64), nullable=False),
        sa.Column("is_enabled", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )

    op.create_table(
        "activation_codes",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column(
            "document_id",
            sa.String(length=36),
            sa.ForeignKey("documents.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("code_hash", sa.String(length=64), nullable=False, unique=True),
        sa.Column("activation_ref", sa.String(length=24), nullable=False, unique=True),
        sa.Column("is_consumed", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("is_invalidated", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("consumed_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_activation_codes_document_id", "activation_codes", ["document_id"])

    op.create_table(
        "device_bindings",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column(
            "document_id",
            sa.String(length=36),
            sa.ForeignKey("documents.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column(
            "activation_code_id",
            sa.String(length=36),
            sa.ForeignKey("activation_codes.id", ondelete="CASCADE"),
            nullable=False,
            unique=True,
        ),
        sa.Column("activation_ref", sa.String(length=24), nullable=False),
        sa.Column("public_key_spki_b64", sa.Text(), nullable=False),
        sa.Column("key_fingerprint", sa.String(length=32), nullable=False),
        sa.Column("key_algorithm", sa.String(length=48), nullable=False),
        sa.Column("key_security_level", sa.String(length=24), nullable=False, server_default="UNKNOWN"),
        sa.Column("device_label", sa.String(length=120), nullable=False),
        sa.Column("is_revoked", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("revoked_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("last_seen_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_device_bindings_document_id", "device_bindings", ["document_id"])

    op.create_table(
        "auth_challenges",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column(
            "device_id",
            sa.String(length=36),
            sa.ForeignKey("device_bindings.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("document_id", sa.String(length=36), nullable=False),
        sa.Column("nonce_b64", sa.String(length=96), nullable=False),
        sa.Column("is_used", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_auth_challenges_device_id", "auth_challenges", ["device_id"])

    op.create_table(
        "used_request_nonces",
        sa.Column("id", sa.String(length=36), primary_key=True),
        sa.Column(
            "device_id",
            sa.String(length=36),
            sa.ForeignKey("device_bindings.id", ondelete="CASCADE"),
            nullable=False,
        ),
        sa.Column("nonce", sa.String(length=128), nullable=False),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("device_id", "nonce", name="uq_used_request_nonces_device_nonce"),
    )
    op.create_index("ix_used_request_nonces_expires_at", "used_request_nonces", ["expires_at"])


def downgrade() -> None:
    op.drop_index("ix_used_request_nonces_expires_at", table_name="used_request_nonces")
    op.drop_table("used_request_nonces")
    op.drop_index("ix_auth_challenges_device_id", table_name="auth_challenges")
    op.drop_table("auth_challenges")
    op.drop_index("ix_device_bindings_document_id", table_name="device_bindings")
    op.drop_table("device_bindings")
    op.drop_index("ix_activation_codes_document_id", table_name="activation_codes")
    op.drop_table("activation_codes")
    op.drop_table("documents")
    op.drop_index("ix_owner_sessions_credential_id", table_name="owner_sessions")
    op.drop_table("owner_sessions")
    op.drop_table("owner_credentials")
