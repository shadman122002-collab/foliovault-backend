"""Add server-verified Android key-attestation state and one-time challenges."""
from __future__ import annotations

from alembic import op
import sqlalchemy as sa

revision = "0020_android_key_attestation"
down_revision = "0019_owner_mfa"
branch_labels = None
depends_on = None


_ALLOWED_ATTESTATION_STATUSES = {
    "LEGACY_TRUSTED",
    "VERIFIED_TEE",
    "VERIFIED_STRONGBOX",
}


def _ensure_challenge_activation_foreign_key() -> None:
    table = "device_attestation_challenges"
    column = "activation_code_id"
    referred_table = "activation_codes"
    current = [
        item
        for item in sa.inspect(op.get_bind()).get_foreign_keys(table)
        if item.get("constrained_columns") == [column]
    ]
    if len(current) == 1:
        existing = current[0]
        options = existing.get("options") or {}
        ondelete = (options.get("ondelete") or "").strip().upper().replace("_", " ")
        if (
            existing.get("referred_table") == referred_table
            and existing.get("referred_columns") == ["id"]
            and ondelete == "CASCADE"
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
            "fk_device_attestation_challenges_activation_code_id_activation_codes",
            referred_table,
            [column],
            ["id"],
            ondelete="CASCADE",
        )


def _has_unique_challenge_hash() -> bool:
    inspector = sa.inspect(op.get_bind())
    has_unique_constraint = any(
        item.get("column_names") == ["challenge_hash"]
        for item in inspector.get_unique_constraints("device_attestation_challenges")
    )
    has_unique_index = any(
        item.get("unique")
        and item.get("column_names") == ["challenge_hash"]
        for item in inspector.get_indexes("device_attestation_challenges")
    )
    return has_unique_constraint or has_unique_index


def _assert_unique_challenge_hash_data() -> None:
    if _has_unique_challenge_hash():
        return
    duplicate = op.get_bind().execute(
        sa.text(
            "SELECT challenge_hash, COUNT(*) FROM device_attestation_challenges "
            "GROUP BY challenge_hash HAVING COUNT(*) > 1 LIMIT 1"
        )
    ).first()
    if duplicate is not None:
        raise RuntimeError(
            "Refusing to add challenge-hash uniqueness: duplicate challenge hashes already exist."
        )


def _validate_challenge_activation_references() -> None:
    orphan = op.get_bind().execute(
        sa.text(
            "SELECT challenge.id FROM device_attestation_challenges AS challenge "
            "LEFT JOIN activation_codes AS activation "
            "ON activation.id = challenge.activation_code_id "
            "WHERE activation.id IS NULL LIMIT 1"
        )
    ).first()
    if orphan is not None:
        raise RuntimeError(
            "Refusing to add challenge activation foreign key: existing challenge rows "
            "refer to missing activation codes."
        )


def _ensure_unique_challenge_hash() -> None:
    table = "device_attestation_challenges"
    index_name = "uq_device_attestation_challenges_challenge_hash"
    current_indexes = sa.inspect(op.get_bind()).get_indexes(table)
    same_name = next(
        (item for item in current_indexes if item.get("name") == index_name),
        None,
    )
    if same_name is not None and not (
        same_name.get("column_names") == ["challenge_hash"]
        and same_name.get("unique", False)
    ):
        # Remove a wrong same-name index even when a separate valid unique
        # constraint already enforces the challenge_hash invariant.
        op.drop_index(index_name, table_name=table)
        current_indexes = [
            item for item in current_indexes if item.get("name") != index_name
        ]
    if _has_unique_challenge_hash():
        return
    _assert_unique_challenge_hash_data()
    op.create_index(
        index_name,
        table,
        ["challenge_hash"],
        unique=True,
    )


def _validate_challenge_table() -> None:
    inspector = sa.inspect(op.get_bind())
    columns = {
        item["name"]: item
        for item in inspector.get_columns("device_attestation_challenges")
    }
    required = {
        "id",
        "activation_code_id",
        "challenge_hash",
        "is_consumed",
        "expires_at",
        "created_at",
    }
    missing = sorted(required - set(columns))
    if missing:
        raise RuntimeError(
            "Refusing to reuse an incomplete device_attestation_challenges table; "
            "required columns are missing: " + ", ".join(missing)
        )
    primary_key = inspector.get_pk_constraint("device_attestation_challenges")
    if primary_key.get("constrained_columns") != ["id"]:
        raise RuntimeError(
            "Refusing to reuse device_attestation_challenges without id as its sole primary key."
        )
    # SQLite's inspector reports nullable=True for some non-integer PRIMARY KEY
    # columns even though the PK constraint prevents NULL. Validate the actual
    # primary-key contract above, and require NOT NULL on every non-PK field.
    nullable = sorted(
        name for name in required - {"id"} if columns[name]["nullable"]
    )
    if nullable:
        raise RuntimeError(
            "Refusing to reuse device_attestation_challenges with nullable required columns: "
            + ", ".join(nullable)
        )
    string_column_lengths = {
        "id": 36,
        "activation_code_id": 36,
        "challenge_hash": 64,
    }
    for name, minimum_length in string_column_lengths.items():
        column_type = columns[name]["type"]
        if not isinstance(column_type, sa.String) or (
            column_type.length is not None and column_type.length < minimum_length
        ):
            raise RuntimeError(
                "Refusing to reuse device_attestation_challenges with an incompatible "
                f"{name} column."
            )
    if not isinstance(columns["is_consumed"]["type"], sa.Boolean):
        raise RuntimeError(
            "Refusing to reuse device_attestation_challenges with a non-Boolean is_consumed column."
        )
    for name in ("expires_at", "created_at"):
        if not isinstance(columns[name]["type"], sa.DateTime):
            raise RuntimeError(
                "Refusing to reuse device_attestation_challenges with a non-datetime "
                f"{name} column."
            )


def _ensure_named_index(name: str, columns: list[str]) -> None:
    table = "device_attestation_challenges"
    indexes = sa.inspect(op.get_bind()).get_indexes(table)
    named = next((item for item in indexes if item.get("name") == name), None)
    if (
        named is not None
        and named.get("column_names") == columns
        and not named.get("unique", False)
    ):
        return

    # A matching name is not proof of a matching index definition. Remove any
    # same-name or duplicate-column index whose definition differs, then
    # recreate the canonical non-unique index used by the ORM.
    for item in indexes:
        if item.get("name") == name or item.get("column_names") == columns:
            op.drop_index(item["name"], table_name=table)
    op.create_index(name, table, columns, unique=False)


def upgrade() -> None:
    bind = op.get_bind()
    inspector = sa.inspect(bind)
    if not inspector.has_table("device_bindings"):
        raise RuntimeError("Cannot add Android key-attestation state: device_bindings is missing.")
    if not inspector.has_table("activation_codes"):
        raise RuntimeError("Cannot add Android key-attestation challenges: activation_codes is missing.")

    # Existing challenge state is validated before any schema DDL. In
    # particular, do not add the DeviceBinding status column and only then
    # discover that a pre-existing challenge table has lost its constraints.
    challenge_table_exists = inspector.has_table("device_attestation_challenges")
    if challenge_table_exists:
        _validate_challenge_table()
        _validate_challenge_activation_references()
        _assert_unique_challenge_hash_data()

    columns = {column["name"]: column for column in inspector.get_columns("device_bindings")}
    if "key_attestation_status" not in columns:
        op.add_column(
            "device_bindings",
            sa.Column(
                "key_attestation_status",
                sa.String(24),
                nullable=False,
                server_default="LEGACY_TRUSTED",
            ),
        )
    else:
        status_column = columns["key_attestation_status"]
        status_type = status_column["type"]
        if (
            status_column["nullable"]
            or not isinstance(status_type, sa.String)
            or (status_type.length is not None and status_type.length < 24)
        ):
            raise RuntimeError(
                "Refusing to reuse an incompatible device_bindings.key_attestation_status column."
            )
        allowed_statuses = sorted(_ALLOWED_ATTESTATION_STATUSES)
        status_parameters = {
            f"status_{index}": value
            for index, value in enumerate(allowed_statuses)
        }
        status_placeholders = ", ".join(
            f":status_{index}" for index in range(len(allowed_statuses))
        )
        invalid_statuses = bind.execute(
            sa.text(
                "SELECT COUNT(*) FROM device_bindings "
                "WHERE key_attestation_status IS NULL "
                f"OR key_attestation_status NOT IN ({status_placeholders})"
            ),
            status_parameters,
        ).scalar_one()
        if int(invalid_statuses):
            raise RuntimeError(
                "Refusing to reuse device_bindings with unknown or null key-attestation statuses."
            )

    inspector = sa.inspect(bind)
    if not inspector.has_table("device_attestation_challenges"):
        op.create_table(
            "device_attestation_challenges",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column(
                "activation_code_id",
                sa.String(36),
                sa.ForeignKey("activation_codes.id", ondelete="CASCADE"),
                nullable=False,
            ),
            sa.Column("challenge_hash", sa.String(64), nullable=False, unique=True),
            sa.Column("is_consumed", sa.Boolean(), nullable=False, server_default=sa.false()),
            sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        )

    _validate_challenge_table()
    _ensure_challenge_activation_foreign_key()
    _ensure_unique_challenge_hash()

    _ensure_named_index(
        "ix_device_attestation_challenges_activation_code_id",
        ["activation_code_id"],
    )
    _ensure_named_index(
        "ix_device_attestation_challenge_activation_expiry",
        ["activation_code_id", "expires_at"],
    )


def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0020 is forward-only; automatic downgrade is refused.")
