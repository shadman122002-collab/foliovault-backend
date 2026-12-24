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


_MFA_COLUMNS = {
    "mfa_secret_encrypted": (sa.Text, True),
    "mfa_setup_expires_at": (sa.DateTime, True),
    "mfa_enabled": (sa.Boolean, False),
    "mfa_enabled_at": (sa.DateTime, True),
    "mfa_last_totp_counter": (sa.BigInteger, True),
}


def _table_columns(table: str) -> dict[str, dict]:
    return {
        item["name"]: item
        for item in sa.inspect(op.get_bind()).get_columns(table)
    }


def _validate_owner_credentials() -> None:
    inspector = sa.inspect(op.get_bind())
    if not inspector.has_table("owner_credentials"):
        raise RuntimeError("Cannot enable Owner MFA: owner_credentials table is missing.")
    columns = _table_columns("owner_credentials")
    base_columns = {
        # SQLite reflects non-integer PRIMARY KEY columns as nullable=True;
        # the PK constraint itself is the NOT NULL contract for this field.
        "id": (sa.String, None, 36),
        "version": (sa.Integer, False, None),
        "password_hash": (sa.Text, False, None),
        "is_active": (sa.Boolean, False, None),
        "created_at": (sa.DateTime, False, None),
        "revoked_at": (sa.DateTime, True, None),
    }
    missing_base = sorted(set(base_columns) - set(columns))
    if missing_base:
        raise RuntimeError(
            "Refusing Owner MFA migration: owner_credentials is missing required columns: "
            + ", ".join(missing_base)
        )
    for name, (expected_type, expected_nullable, minimum_length) in base_columns.items():
        column = columns[name]
        column_type = column["type"]
        if (
            not isinstance(column_type, expected_type)
            or (
                expected_nullable is not None
                and column["nullable"] != expected_nullable
            )
            or (
                minimum_length is not None
                and column_type.length is not None
                and column_type.length < minimum_length
            )
        ):
            raise RuntimeError(
                "Refusing Owner MFA migration: owner_credentials."
                f"{name} column has an incompatible type or nullability."
            )
    primary_key = inspector.get_pk_constraint("owner_credentials")
    if primary_key.get("constrained_columns") != ["id"]:
        raise RuntimeError(
            "Refusing Owner MFA migration: owner_credentials.id must be the sole primary key."
        )
    id_type = columns["id"]["type"]
    if not isinstance(id_type, sa.String) or (
        id_type.length is not None and id_type.length < 36
    ):
        raise RuntimeError(
            "Refusing Owner MFA migration: owner_credentials.id has an incompatible type."
        )
    for name, (expected_type, expected_nullable) in _MFA_COLUMNS.items():
        if name not in columns:
            continue
        column = columns[name]
        if (
            not isinstance(column["type"], expected_type)
            or column["nullable"] != expected_nullable
        ):
            raise RuntimeError(
                "Refusing Owner MFA migration: existing owner_credentials."
                f"{name} column has an incompatible type or nullability."
            )


def _validate_owner_sessions() -> bool:
    inspector = sa.inspect(op.get_bind())
    if not inspector.has_table("owner_sessions"):
        return False
    columns = _table_columns("owner_sessions")
    revoked = columns.get("is_revoked")
    if (
        revoked is None
        or not isinstance(revoked["type"], sa.Boolean)
        or revoked["nullable"]
    ):
        raise RuntimeError(
            "Refusing Owner MFA migration: owner_sessions.is_revoked must be a non-null Boolean."
        )
    return True


def _validate_recovery_table() -> None:
    inspector = sa.inspect(op.get_bind())
    columns = _table_columns("owner_mfa_recovery_codes")
    required = {
        "id",
        "owner_credential_id",
        "code_hash",
        "used_at",
        "created_at",
    }
    missing = sorted(required - set(columns))
    if missing:
        raise RuntimeError(
            "Refusing to reuse incomplete owner_mfa_recovery_codes table; missing columns: "
            + ", ".join(missing)
        )
    primary_key = inspector.get_pk_constraint("owner_mfa_recovery_codes")
    if primary_key.get("constrained_columns") != ["id"]:
        raise RuntimeError(
            "Refusing owner_mfa_recovery_codes table without id as sole primary key."
        )
    for name in ("id", "owner_credential_id", "code_hash"):
        column_type = columns[name]["type"]
        minimum_length = 64 if name == "code_hash" else 36
        if not isinstance(column_type, sa.String) or (
            column_type.length is not None and column_type.length < minimum_length
        ):
            raise RuntimeError(
                "Refusing owner_mfa_recovery_codes with incompatible "
                f"{name} column type."
            )
    for name in ("owner_credential_id", "code_hash", "created_at"):
        if columns[name]["nullable"]:
            raise RuntimeError(
                "Refusing owner_mfa_recovery_codes with nullable required column "
                f"{name}."
            )
    if not isinstance(columns["used_at"]["type"], sa.DateTime):
        raise RuntimeError(
            "Refusing owner_mfa_recovery_codes with non-datetime used_at column."
        )
    if not columns["used_at"]["nullable"]:
        raise RuntimeError(
            "Refusing owner_mfa_recovery_codes with non-nullable used_at column."
        )
    if not isinstance(columns["created_at"]["type"], sa.DateTime):
        raise RuntimeError(
            "Refusing owner_mfa_recovery_codes with non-datetime created_at column."
        )


def _assert_recovery_references() -> None:
    orphan = op.get_bind().execute(
        sa.text(
            "SELECT recovery.id FROM owner_mfa_recovery_codes AS recovery "
            "LEFT JOIN owner_credentials AS owner "
            "ON owner.id = recovery.owner_credential_id "
            "WHERE owner.id IS NULL LIMIT 1"
        )
    ).first()
    if orphan is not None:
        raise RuntimeError(
            "Refusing Owner MFA migration: recovery codes reference missing Owner credentials."
        )


def _has_unique_code_hash() -> bool:
    inspector = sa.inspect(op.get_bind())
    has_constraint = any(
        item.get("column_names") == ["code_hash"]
        for item in inspector.get_unique_constraints("owner_mfa_recovery_codes")
    )
    has_index = any(
        item.get("unique")
        and item.get("column_names") == ["code_hash"]
        for item in inspector.get_indexes("owner_mfa_recovery_codes")
    )
    return has_constraint or has_index


def _assert_unique_code_hash_data() -> None:
    if _has_unique_code_hash():
        return
    duplicate = op.get_bind().execute(
        sa.text(
            "SELECT code_hash, COUNT(*) FROM owner_mfa_recovery_codes "
            "GROUP BY code_hash HAVING COUNT(*) > 1 LIMIT 1"
        )
    ).first()
    if duplicate is not None:
        raise RuntimeError(
            "Refusing to add recovery-code uniqueness: duplicate code hashes already exist."
        )


def _ensure_owner_recovery_foreign_key() -> None:
    table = "owner_mfa_recovery_codes"
    column = "owner_credential_id"
    referred_table = "owner_credentials"
    current = [
        item
        for item in sa.inspect(op.get_bind()).get_foreign_keys(table)
        if item.get("constrained_columns") == [column]
    ]
    if len(current) == 1:
        existing = current[0]
        ondelete = ((existing.get("options") or {}).get("ondelete") or "")
        if (
            existing.get("referred_table") == referred_table
            and existing.get("referred_columns") == ["id"]
            and ondelete.strip().upper().replace("_", " ") == "CASCADE"
        ):
            return

    naming_convention = {
        "fk": "fk_%(table_name)s_%(column_0_name)s_%(referred_table_name)s"
    }
    with op.batch_alter_table(table, naming_convention=naming_convention) as batch:
        for item in current:
            constraint_name = item.get("name") or (
                f"fk_{table}_{column}_{item['referred_table']}"
            )
            batch.drop_constraint(constraint_name, type_="foreignkey")
        batch.create_foreign_key(
            "fk_owner_mfa_recovery_codes_owner_credential_id_owner_credentials",
            referred_table,
            [column],
            ["id"],
            ondelete="CASCADE",
        )


def _ensure_named_index(name: str, columns: list[str]) -> None:
    table = "owner_mfa_recovery_codes"
    indexes = sa.inspect(op.get_bind()).get_indexes(table)
    named = next((item for item in indexes if item.get("name") == name), None)
    if (
        named is not None
        and named.get("column_names") == columns
        and not bool(named.get("unique", False))
    ):
        return
    for item in indexes:
        if item.get("name") == name or item.get("column_names") == columns:
            op.drop_index(item["name"], table_name=table)
    op.create_index(name, table, columns, unique=False)


def _ensure_unique_code_hash() -> None:
    table = "owner_mfa_recovery_codes"
    name = "uq_owner_mfa_recovery_codes_code_hash"
    indexes = sa.inspect(op.get_bind()).get_indexes(table)
    named = next((item for item in indexes if item.get("name") == name), None)
    if named is not None and not (
        named.get("column_names") == ["code_hash"]
        and bool(named.get("unique", False))
    ):
        op.drop_index(name, table_name=table)
    if _has_unique_code_hash():
        return
    _assert_unique_code_hash_data()
    op.create_index(name, table, ["code_hash"], unique=True)


def upgrade() -> None:
    _validate_owner_credentials()
    has_sessions = _validate_owner_sessions()
    inspector = sa.inspect(op.get_bind())
    recovery_table_exists = inspector.has_table("owner_mfa_recovery_codes")
    if recovery_table_exists:
        _validate_recovery_table()
        _assert_recovery_references()
        _assert_unique_code_hash_data()

    bind = op.get_bind()
    existing = {column["name"] for column in sa.inspect(bind).get_columns("owner_credentials")}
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

    if not recovery_table_exists:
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

    _ensure_owner_recovery_foreign_key()
    _ensure_unique_code_hash()
    _ensure_named_index(
        "ix_owner_mfa_recovery_codes_owner_credential_id",
        ["owner_credential_id"],
    )
    _ensure_named_index(
        "ix_owner_mfa_recovery_credential_unused",
        ["owner_credential_id", "used_at"],
    )

    # Sessions minted before mandatory MFA must not remain privileged after the
    # schema becomes active. Force a fresh passphrase + TOTP/recovery-code login.
    if has_sessions:
        bind.execute(sa.text(
            "UPDATE owner_sessions SET is_revoked = TRUE WHERE is_revoked = FALSE"
        ))


def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0019 is forward-only; automatic downgrade is refused.")
