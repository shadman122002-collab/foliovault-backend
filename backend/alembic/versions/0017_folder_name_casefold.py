"""Enforce case-insensitive uniqueness for Owner folder names.

Revision ID: 0017_folder_name_casefold
Revises: 0016_schema_bridge
"""
from __future__ import annotations

from alembic import op
import sqlalchemy as sa


revision = "0017_folder_name_casefold"
down_revision = "0016_schema_bridge"
branch_labels = None
depends_on = None


def _validate_folder_name_column(bind) -> None:
    inspector = sa.inspect(bind)
    columns = {item["name"]: item for item in inspector.get_columns("folders")}
    column = columns.get("name")
    if column is None:
        raise RuntimeError("Refusing folder-name uniqueness: folders.name is missing.")
    if (
        not isinstance(column["type"], sa.String)
        or (column["type"].length is not None and column["type"].length < 80)
        or column["nullable"]
    ):
        raise RuntimeError(
            "Refusing folder-name uniqueness: folders.name must be a non-null "
            "string column with capacity for 80 characters."
        )


def _casefold_index_definition(bind) -> str | None:
    if bind.dialect.name == "sqlite":
        return bind.execute(
            sa.text(
                "SELECT sql FROM sqlite_master "
                "WHERE type = 'index' AND name = :name AND tbl_name = 'folders'"
            ),
            {"name": "uq_folders_name_lower"},
        ).scalar_one_or_none()
    if bind.dialect.name == "postgresql":
        return bind.execute(
            sa.text(
                "SELECT indexdef FROM pg_indexes "
                "WHERE schemaname = current_schema() "
                "AND tablename = 'folders' AND indexname = :name"
            ),
            {"name": "uq_folders_name_lower"},
        ).scalar_one_or_none()
    index = next(
        (
            item for item in sa.inspect(bind).get_indexes("folders")
            if item.get("name") == "uq_folders_name_lower"
        ),
        None,
    )
    if index is None:
        return None
    expressions = index.get("expressions") or []
    if bool(index.get("unique")) and len(expressions) == 1:
        compact = "".join(str(expressions[0]).lower().replace('"', "").split())
        if compact == "lower(name)":
            return "verified-inspector-expression"
    return "invalid-index-definition"


def _ensure_casefold_index(bind) -> None:
    index_name = "uq_folders_name_lower"
    definition = _casefold_index_definition(bind)
    if definition is not None:
        normalized = "".join(definition.lower().replace('"', "").split())
        if bind.dialect.name == "sqlite":
            expected = "createuniqueindex" + index_name + "onfolders(lower(name))"
            if normalized == expected:
                return
        elif bind.dialect.name == "postgresql":
            valid_tail = (
                normalized.endswith("onfoldersusingbtree(lower(name))")
                or normalized.endswith(".foldersusingbtree(lower(name))")
            )
            if (
                normalized.startswith("createuniqueindex" + index_name)
                and valid_tail
                and "where" not in normalized
            ):
                return
        elif definition == "verified-inspector-expression":
            return

    inspector = sa.inspect(bind)
    if any(
        item.get("name") == index_name
        for item in inspector.get_unique_constraints("folders")
    ):
        raise RuntimeError(
            "Refusing to replace uq_folders_name_lower because it backs a table constraint."
        )
    if definition is not None:
        op.drop_index(index_name, table_name="folders")
    op.create_index(
        index_name,
        "folders",
        [sa.text("lower(name)")],
        unique=True,
    )


def upgrade() -> None:
    bind = op.get_bind()
    if not sa.inspect(bind).has_table("folders"):
        return

    _validate_folder_name_column(bind)
    duplicate = bind.execute(
        sa.text(
            "SELECT lower(name), COUNT(*) "
            "FROM folders GROUP BY lower(name) HAVING COUNT(*) > 1 LIMIT 1"
        )
    ).first()
    if duplicate is not None:
        raise RuntimeError(
            "Refusing to add case-insensitive folder-name uniqueness while duplicate "
            "names exist. Review and reconcile the folder names before retrying."
        )

    _ensure_casefold_index(bind)

def downgrade() -> None:
    raise RuntimeError("FolioVault migration 0017 is forward-only; automatic downgrade is refused.")
