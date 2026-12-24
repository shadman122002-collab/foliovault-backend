"""Regression tests for coexistence of current and legacy expiry revisions."""
from __future__ import annotations

import importlib.util
from datetime import datetime, timedelta, timezone
from pathlib import Path

import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations


_VERSIONS = Path(__file__).resolve().parents[1] / "alembic" / "versions"


def _load(filename: str, module_name: str):
    spec = importlib.util.spec_from_file_location(module_name, _VERSIONS / filename)
    assert spec is not None and spec.loader is not None
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


CURRENT_0004 = _load(
    "0004_renewal_approval_notifications.py",
    "current_0004_renewal_approval_notifications",
)
LEGACY_0005 = _load(
    "0005_device_access_expiry_legacy_lineage.py",
    "legacy_0005_device_access_expiry",
)


def _run(engine, migration) -> None:
    with engine.begin() as connection:
        migration.op = Operations(MigrationContext.configure(connection))
        migration.upgrade()


def _base_schema(*, expiry_column: bool, expiry_nullable: bool = True):
    engine = sa.create_engine("sqlite:///:memory:")
    with engine.begin() as connection:
        connection.exec_driver_sql("CREATE TABLE documents (id VARCHAR(36) PRIMARY KEY)")
        connection.exec_driver_sql("CREATE TABLE owner_sessions (id VARCHAR(36) PRIMARY KEY)")
        if expiry_column:
            nullable = "NULL" if expiry_nullable else "NOT NULL"
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY, "
                f"access_expires_at DATETIME {nullable})"
            )
        else:
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY)"
            )
    return engine


def _expiry_schema(engine):
    columns = {
        item["name"]: item
        for item in sa.inspect(engine).get_columns("device_bindings")
    }
    return columns["access_expires_at"]


def _as_utc(value):
    if isinstance(value, str):
        value = datetime.fromisoformat(value)
    assert isinstance(value, datetime)
    return value.replace(tzinfo=timezone.utc) if value.tzinfo is None else value.astimezone(timezone.utc)


def test_current_0004_preserves_column_created_by_legacy_0005():
    engine = _base_schema(expiry_column=True, expiry_nullable=True)
    original_expiry = datetime(2027, 1, 10, 12, 30, tzinfo=timezone.utc)
    try:
        with engine.begin() as connection:
            connection.execute(
                sa.text(
                    "INSERT INTO device_bindings(id, access_expires_at) "
                    "VALUES ('already-bound', :expiry)"
                ),
                {"expiry": original_expiry},
            )
            connection.execute(
                sa.text(
                    "INSERT INTO device_bindings(id, access_expires_at) "
                    "VALUES ('needs-backfill', NULL)"
                )
            )

        _run(engine, LEGACY_0005)
        _run(engine, CURRENT_0004)

        expiry_column = _expiry_schema(engine)
        assert expiry_column["nullable"] is False
        with engine.connect() as connection:
            values = dict(connection.execute(
                sa.text("SELECT id, access_expires_at FROM device_bindings")
            ).all())
        assert _as_utc(values["already-bound"]) == original_expiry
        assert values["needs-backfill"] is not None
        assert _as_utc(values["needs-backfill"]) > datetime.now(timezone.utc) - timedelta(minutes=1)
        assert sa.inspect(engine).has_table("renewal_requests")
        assert sa.inspect(engine).has_table("vault_notifications")
    finally:
        engine.dispose()


def test_legacy_0005_is_noop_after_current_0004_added_and_backfilled_column():
    engine = _base_schema(expiry_column=False)
    try:
        with engine.begin() as connection:
            connection.execute(
                sa.text("INSERT INTO device_bindings(id) VALUES ('existing-device')")
            )

        _run(engine, CURRENT_0004)
        with engine.connect() as connection:
            first_expiry = connection.execute(
                sa.text("SELECT access_expires_at FROM device_bindings WHERE id='existing-device'")
            ).scalar_one()

        _run(engine, LEGACY_0005)
        expiry_column = _expiry_schema(engine)
        assert expiry_column["nullable"] is False
        with engine.connect() as connection:
            second_expiry = connection.execute(
                sa.text("SELECT access_expires_at FROM device_bindings WHERE id='existing-device'")
            ).scalar_one()
        assert first_expiry == second_expiry
    finally:
        engine.dispose()
