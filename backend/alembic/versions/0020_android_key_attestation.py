"""Add server-verified Android key-attestation state and one-time challenges."""
from __future__ import annotations
from alembic import op
import sqlalchemy as sa

revision = "0020_android_key_attestation"
down_revision = "0019_owner_mfa"
branch_labels = None
depends_on = None

def upgrade() -> None:
    bind = op.get_bind()
    inspector = sa.inspect(bind)
    if not inspector.has_table("device_bindings"):
        raise RuntimeError("Cannot add Android key-attestation state: device_bindings is missing.")
    columns = {column["name"] for column in inspector.get_columns("device_bindings")}
    if "key_attestation_status" not in columns:
        op.add_column("device_bindings", sa.Column("key_attestation_status", sa.String(24),
                                                  nullable=False, server_default="LEGACY_TRUSTED"))
    inspector = sa.inspect(bind)
    if not inspector.has_table("device_attestation_challenges"):
        op.create_table(
            "device_attestation_challenges",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("activation_code_id", sa.String(36),
                      sa.ForeignKey("activation_codes.id", ondelete="CASCADE"), nullable=False),
            sa.Column("challenge_hash", sa.String(64), nullable=False, unique=True),
            sa.Column("is_consumed", sa.Boolean(), nullable=False, server_default=sa.false()),
            sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )
    indexes = {item["name"] for item in sa.inspect(bind).get_indexes("device_attestation_challenges")}
    if "ix_device_attestation_challenges_activation_code_id" not in indexes:
        op.create_index("ix_device_attestation_challenges_activation_code_id",
                        "device_attestation_challenges", ["activation_code_id"])
    if "ix_device_attestation_challenge_activation_expiry" not in indexes:
        op.create_index("ix_device_attestation_challenge_activation_expiry",
                        "device_attestation_challenges", ["activation_code_id", "expires_at"])

def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0020 is forward-only; automatic downgrade is refused.")
