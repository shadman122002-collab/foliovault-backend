"""Fail-closed preflight for databases stamped by another Alembic lineage."""

from __future__ import annotations

from alembic.runtime.migration import MigrationContext
from alembic.script import ScriptDirectory
from sqlalchemy import inspect, text
from sqlalchemy.engine import Connection


class UnsupportedDatabaseLineage(RuntimeError):
    """Raised when a database revision cannot be safely upgraded by this source graph."""


_LEGACY_GRANT_REVISIONS = {
    "0003_recipient_grants",
    "0004_access_events",
    "0005_device_access_expiry",
}
_LEGACY_DATA_TABLES = (
    "recipient_grants",
    "documents",
    "folders",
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
    "access_events",
)


def _populated_legacy_tables(connection: Connection) -> tuple[tuple[str, int], ...]:
    """Read row counts only; refuse before Alembic executes any DDL on legacy data."""
    inspector = inspect(connection)
    tables = set(inspector.get_table_names())
    populated: list[tuple[str, int]] = []
    for table in _LEGACY_DATA_TABLES:
        if table not in tables:
            continue
        # Table names are drawn only from the fixed allow-list above.
        count = int(connection.execute(text(f'SELECT COUNT(*) FROM "{table}"')).scalar_one())
        if count:
            populated.append((table, count))
    return tuple(populated)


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

    if set(current_heads) & _LEGACY_GRANT_REVISIONS:
        populated = _populated_legacy_tables(connection)
        if populated:
            rendered = ", ".join(f"{table}={count}" for table, count in populated)
            raise UnsupportedDatabaseLineage(
                "Database is on the restored legacy RecipientGrant migration lineage and contains "
                f"live legacy data ({rendered}). Refusing to run any schema migration before DDL; "
                "a reviewed, hash-verified object and SQL data bridge plus restore rehearsal is required."
            )
    return current_heads
