"""Fail-closed preflight for databases stamped by another Alembic lineage."""

from __future__ import annotations

from alembic.runtime.migration import MigrationContext
from alembic.script import ScriptDirectory
from sqlalchemy import inspect
from sqlalchemy.engine import Connection


class UnsupportedDatabaseLineage(RuntimeError):
    """Raised when a database revision is absent from this source revision graph."""


def verify_supported_database_lineage(
    connection: Connection,
    script_directory: ScriptDirectory,
    *,
    version_table: str = "alembic_version",
) -> tuple[str, ...]:
    """Verify all persisted revision heads exist in the current source graph.

    No migration or schema mutation is performed. A missing/empty version table
    is accepted for a new database. A known revision is left to Alembic's normal
    upgrade planner. An unknown revision is rejected before migration execution.
    """
    if not version_table or not version_table.strip():
        raise ValueError("Alembic version table name must not be blank.")
    if not inspect(connection).has_table(version_table):
        return ()

    current_heads = tuple(sorted(set(
        MigrationContext.configure(
            connection,
            opts={"version_table": version_table},
        ).get_current_heads()
    )))
    if not current_heads:
        return ()

    known_revisions = {
        revision.revision
        for revision in script_directory.walk_revisions()
    }
    unsupported = tuple(revision for revision in current_heads if revision not in known_revisions)
    if unsupported:
        rendered = ", ".join(unsupported)
        raise UnsupportedDatabaseLineage(
            "Database Alembic revision(s) are not present in this application's migration graph: "
            f"{rendered}. Refusing to run migrations; this database needs a separately reviewed lineage bridge."
        )
    return current_heads
