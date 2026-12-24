"""Reconcile the restored legacy-grant branch schema on databases already at 0024.

Revision ID: 0025_legacy_lineage_schema_reconciliation
Revises: 0024_legacy_grant_copy_compensation

The historical 0003_recipient_grants branch is an ancestor of the merged graph.
Databases that reached 0024 before that branch was restored (notably staging)
therefore need its empty compatibility table and nullable columns materialized.
This revision is schema-only: it never creates or rewrites grant/document rows.
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "0025_legacy_lineage_schema_reconciliation"
down_revision: Union[str, None] = "0024_legacy_grant_copy_compensation"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


_LEGACY_GRANT_COLUMNS = ("id", "document_id", "recipient_label", "is_revoked", "revoked_at", "created_at")
_GRANT_LINK_TABLES = ("activation_codes", "device_bindings", "auth_challenges")


def _inspector():
    return sa.inspect(op.get_bind())


def _ensure_recipient_grants_table() -> None:
    inspector = _inspector()
    if not inspector.has_table("recipient_grants"):
        op.create_table(
            "recipient_grants",
            sa.Column("id", sa.String(length=36), nullable=False),
            sa.Column(
                "document_id",
                sa.String(length=36),
                sa.ForeignKey("documents.id", ondelete="CASCADE"),
                nullable=False,
            ),
            sa.Column("recipient_label", sa.String(length=120), nullable=False),
            sa.Column("is_revoked", sa.Boolean(), nullable=False, server_default=sa.false()),
            sa.Column("revoked_at", sa.DateTime(timezone=True), nullable=True),
            sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
            sa.PrimaryKeyConstraint("id", name="pk_recipient_grants"),
        )
    else:
        columns = {item["name"]: item for item in inspector.get_columns("recipient_grants")}
        missing = sorted(set(_LEGACY_GRANT_COLUMNS) - set(columns))
        if missing:
            raise RuntimeError(
                "Refusing 0025 because the existing recipient_grants table is incomplete: "
                + ", ".join(missing)
            )
        expected_types = {
            "id": (sa.String, 36),
            "document_id": (sa.String, 36),
            "recipient_label": (sa.String, 120),
            "is_revoked": (sa.Boolean, None),
            "revoked_at": (sa.DateTime, None),
            "created_at": (sa.DateTime, None),
        }
        for name, (kind, minimum_length) in expected_types.items():
            actual = columns[name]["type"]
            if not isinstance(actual, kind):
                raise RuntimeError(
                    f"Refusing 0025 because recipient_grants.{name} has an incompatible type."
                )
            if minimum_length is not None and actual.length is not None and actual.length < minimum_length:
                raise RuntimeError(
                    f"Refusing 0025 because recipient_grants.{name} is undersized."
                )
        if inspector.get_pk_constraint("recipient_grants").get("constrained_columns") != ["id"]:
            raise RuntimeError("Refusing 0025 because recipient_grants.id is not its sole primary key.")

    _ensure_foreign_key(
        "recipient_grants",
        "document_id",
        "documents",
        "fk_recipient_grants_document_id_documents",
        ondelete="CASCADE",
    )
    _ensure_index("ix_recipient_grants_document_id", "recipient_grants", ["document_id"])


def _ensure_foreign_key(
    table: str,
    column: str,
    referred_table: str,
    name: str,
    *,
    ondelete: str = "CASCADE",
) -> None:
    inspector = _inspector()
    current = [
        item for item in inspector.get_foreign_keys(table)
        if item.get("constrained_columns") == [column]
    ]
    if len(current) == 1:
        item = current[0]
        options = item.get("options") or {}
        existing_ondelete = (options.get("ondelete") or "").strip().upper().replace("_", " ")
        expected_ondelete = ondelete.strip().upper().replace("_", " ")
        if (
            item.get("referred_table") == referred_table
            and item.get("referred_columns") == ["id"]
            and existing_ondelete == expected_ondelete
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
            name,
            referred_table,
            [column],
            ["id"],
            ondelete=ondelete,
        )


def _ensure_index(name: str, table: str, columns: list[str]) -> None:
    inspector = _inspector()
    current = next(
        (item for item in inspector.get_indexes(table) if item.get("name") == name),
        None,
    )
    if (
        current is not None
        and current.get("column_names") == columns
        and not current.get("unique", False)
    ):
        return
    if current is not None:
        op.drop_index(name, table_name=table)
    op.create_index(name, table, columns, unique=False)


def _ensure_nullable_grant_id(table: str) -> None:
    columns = {
        item["name"]: item
        for item in _inspector().get_columns(table)
    }
    grant_id = columns.get("grant_id")
    if grant_id is None:
        op.add_column(table, sa.Column("grant_id", sa.String(length=36), nullable=True))
        grant_id = {
            "type": sa.String(length=36),
            "nullable": True,
        }
    if not isinstance(grant_id["type"], sa.String):
        raise RuntimeError(f"Refusing 0025 because {table}.grant_id is not a string column.")
    if grant_id["type"].length is not None and grant_id["type"].length < 36:
        raise RuntimeError(f"Refusing 0025 because {table}.grant_id is undersized.")
    if not grant_id["nullable"]:
        with op.batch_alter_table(table) as batch:
            batch.alter_column(
                "grant_id",
                existing_type=grant_id["type"],
                existing_nullable=False,
                nullable=True,
            )
    _ensure_foreign_key(
        table,
        "grant_id",
        "recipient_grants",
        f"fk_{table}_grant_id_recipient_grants",
        ondelete="CASCADE",
    )
    _ensure_index(f"ix_{table}_grant_id", table, ["grant_id"])


def upgrade() -> None:
    _ensure_recipient_grants_table()
    for table in _GRANT_LINK_TABLES:
        if not _inspector().has_table(table):
            raise RuntimeError(f"Refusing 0025 because required current table {table} is missing.")
        _ensure_nullable_grant_id(table)


def downgrade() -> None:
    raise RuntimeError(
        "Migration 0025 is forward-only. Removing the legacy compatibility schema "
        "would invalidate the restored production migration lineage."
    )
