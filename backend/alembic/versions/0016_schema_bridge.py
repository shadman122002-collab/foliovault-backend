"""Reconcile the legacy staging schema with the canonical FolioVault models.

Revision ID: 0016_schema_bridge
Revises: 0015_capture_policy_state

This migration is deliberately forward-only.  The legacy and canonical histories
reuse revision 0015, so this revision performs a guarded, additive reconciliation
instead of assuming that the version stamp proves schema equivalence.
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0016_schema_bridge"
down_revision: Union[str, None] = "0015_capture_policy_state"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def _bind():
    return op.get_bind()


def _inspector():
    return sa.inspect(_bind())


def _has_table(name: str) -> bool:
    return _inspector().has_table(name)


def _columns(table: str) -> dict[str, dict]:
    return {column["name"]: column for column in _inspector().get_columns(table)}


def _add_column(table: str, column: sa.Column) -> None:
    if column.name not in _columns(table):
        op.add_column(table, column)


def _set_nullable(table: str, column: str, nullable: bool) -> None:
    info = _columns(table).get(column)
    if info is None or bool(info["nullable"]) == nullable:
        return
    with op.batch_alter_table(table) as batch:
        batch.alter_column(
            column,
            existing_type=info["type"],
            existing_nullable=info["nullable"],
            nullable=nullable,
        )


def _ensure_index(
    name: str,
    table: str,
    columns: list[str],
    *,
    unique: bool = False,
    postgresql_where=None,
    sqlite_where=None,
) -> None:
    existing = {item["name"] for item in _inspector().get_indexes(table)}
    if name not in existing:
        op.create_index(
            name,
            table,
            columns,
            unique=unique,
            postgresql_where=postgresql_where,
            sqlite_where=sqlite_where,
        )


def _ensure_foreign_key(
    table: str,
    column: str,
    referred_table: str,
    name: str,
    *,
    ondelete: str = "CASCADE",
) -> None:
    current = [
        fk for fk in _inspector().get_foreign_keys(table)
        if fk.get("constrained_columns") == [column]
    ]
    if len(current) == 1 and current[0].get("referred_table") == referred_table:
        return
    naming_convention = {
        "fk": "fk_%(table_name)s_%(column_0_name)s_%(referred_table_name)s"
    }
    with op.batch_alter_table(table, naming_convention=naming_convention) as batch:
        for fk in current:
            constraint_name = fk.get("name") or (
                f"fk_{table}_{column}_{fk['referred_table']}"
            )
            batch.drop_constraint(constraint_name, type_="foreignkey")
        batch.create_foreign_key(
            name,
            referred_table,
            [column],
            ["id"],
            ondelete=ondelete,
        )


def _assert_empty_legacy_state() -> None:
    """Do not guess how legacy grants, identities, chat, or bans map forward."""
    guarded_tables = (
        "recipient_grants",
        "documents",
        "activation_codes",
        "device_bindings",
        "auth_challenges",
        "used_request_nonces",
        "renewal_requests",
        "chat_conversations",
        "chat_message_requests",
        "chat_messages",
        "chat_moderation_states",
        "device_policy_states",
        "capture_policy_states",
    )
    inspector = _inspector()
    for table in guarded_tables:
        if not inspector.has_table(table):
            continue
        count = _bind().execute(sa.text(f'SELECT COUNT(*) FROM "{table}"')).scalar_one()
        if int(count):
            raise RuntimeError(
                "Refusing 0016 schema reconciliation: legacy table "
                f"{table!r} contains {count} row(s). Preserve the data and prepare "
                "an explicit, reviewed identity/security-state mapping before retrying."
            )


def _require_core_tables() -> None:
    required = (
        "owner_credentials",
        "owner_sessions",
        "documents",
        "folders",
        "activation_codes",
        "device_bindings",
        "chat_conversations",
        "chat_message_requests",
        "chat_messages",
        "chat_moderation_states",
        "renewal_requests",
    )
    missing = [name for name in required if not _has_table(name)]
    if missing:
        raise RuntimeError(
            "Refusing 0016 reconciliation because required core tables are absent: "
            + ", ".join(missing)
        )


def _create_missing_tables() -> None:
    if not _has_table("global_device_bans"):
        op.create_table(
            "global_device_bans",
            sa.Column("id", sa.String(36), primary_key=True),
            sa.Column("key_fingerprint", sa.String(32), nullable=False, unique=True),
            sa.Column("reason", sa.String(240), nullable=False, server_default="Owner security policy"