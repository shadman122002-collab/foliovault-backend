"""Add encrypted Owner TOTP MFA and one-time recovery codes.

Revision ID: 0019_owner_mfa
Revises: 0018_access_history
"""
from __future__ import annotations

from alembic import op
import sqlalchemy as sa


revision = "0019_owner_mfa"
down_revision = "0018_access_history"
branch_labels = None
depends_on = None


def upgrade() -> None:
    bind = op.get_bind()
    inspector = sa.inspect(bind)
    if not inspector.has_table("owner_credentials"):
        raise RuntimeError("Cannot enable Owner MFA: owner_credentials table is missing.")

    existing = {column["name"] for column in inspector.get_columns("owner_credentials")}
    additions = [
        ("mfa_secret_encrypted", sa.Text(), True, None),
        ("mfa_setup_expires_at", sa.DateTime(timezone=True), True, None),
        ("mfa_enabled", sa.Boolean(), False, sa.false()),
        ("mfa_enabled_at", sa.DateTime(timezone=True), True, None),
        ("mfa_last_totp_counter", sa.BigInteger(), True, None),
    ]
    for name, column_type, nullable, server_default in additions:
        if name not in existing:
            op.add_column(
                "owner_credentials",
                sa.Column(name, column_type, nullable=nullable, server_default=server_default),
            )

    inspector = sa.inspect(bind)
    if not inspector.has_table("owner_mfa_recovery_codes"):
        op.create_table(
            "owner_mfa_recovery_codes",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column(
                "owner_credential_id",
                sa.String(36),
                sa.ForeignKey("owner_credentials.id", ondelete="CASCADE"),
                nullable=False,
            ),
            sa.Column("code_hash", sa.String(64), nullable=False, unique=True),
            sa.Column("used_at", sa.DateTime(timezone=True), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )
    inspector = sa.inspect(bind)
    indexes = {index["name"] for index in inspector.get_indexes("owner_mfa_recovery_codes")}
    if "ix_owner_mfa_recovery_codes_owner_credential_id" not in indexes:
        op.create_index(
            "ix_owner_mfa_recovery_codes_owner_credential_id",
            "owner_mfa_recovery_codes",
            ["owner_credential_id"],
        )
    if "ix_owner_mfa_recovery_credential_unused" not in indexes:
        op.create_index(
            "ix_owner_mfa_recovery_credential_unused",
            "owner_mfa_recovery_codes",
            ["owner_credential_id", "used_at"],
        )

    # Sessions minted before mandatory MFA must not remain privileged after the
    # schema becomes active. Force a fresh passphrase + TOTP/recovery-code login.
    if sa.inspect(bind).has_table("owner_sessions"):
        bind.execute(sa.text("UPDATE owner_sessions SET is_revoked = TRUE WHERE is_revoked = FALSE"))


def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0019 is forward-only; automatic downgrade is refused.")
