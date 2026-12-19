from __future__ import annotations

import importlib.util
from pathlib import Path

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations


MIGRATION_PATH = (
    Path(__file__).resolve().parents[1]
    / "alembic"
    / "versions"
    / "0021_device_fingerprint_compatibility.py"
)
SPEC = importlib.util.spec_from_file_location(
    "migration_0021_device_fingerprint_compatibility",
    MIGRATION_PATH,
)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


_TABLE_COLUMNS = {
    "device_bindings": "key_fingerprint",
    "global_device_bans": "key_fingerprint",
    "security_audit_events": "key_fingerprint",
    "documents": "global_ban_recovery_fingerprint",
    "activation_codes": "required_key_fingerprint",
    "chat_moderation_states": "device_key_fingerprint",
}


def _engine(*, invalid_table: str | None = None):
    engine = sa.create_engine("sqlite:///:memory:")
    with engine.begin() as connection:
        for table, column in _TABLE_COLUMNS.items():
            column_type = "INTEGER" if table == invalid_table else "VARCHAR(32)"
            connection.exec_driver_sql(
                f"CREATE TABLE {table} (id VARCHAR(36) PRIMARY KEY, {column} {column_type} NULL)"
            )
            if table == "device_bindings":
                connection.exec_driver_sql(
                    f"INSERT INTO {table} (id, {column}) VALUES ('legacy-device', :fingerprint)",
                    {"fingerprint": "A" * 64},
                )
            elif table == "global_device_bans":
                connection.exec_driver_sql(
                    f"INSERT INTO {table} (id, {column}) VALUES ('legacy-ban', :fingerprint)",
                    {"fingerprint": "A" * 64},
                )
            elif table == "documents":
                connection.exec_driver_sql(
                    f"INSERT INTO {table} (id, {column}) VALUES ('legacy-document', :fingerprint)",
                    {"fingerprint": "A" * 64},
                )
            elif table == "activation_codes":
                connection.exec_driver_sql(
                    f"INSERT INTO {table} (id, {column}) VALUES ('legacy-code', :fingerprint)",
                    {"fingerprint": "A" * 64},
                )
            elif table == "security_audit_events":
                connection.exec_driver_sql(
                    f"INSERT INTO {table} (id, {column}) VALUES ('legacy-audit', :fingerprint)",
                    {"fingerprint": "A" * 64},
                )
            elif table == "chat_moderation_states":
                connection.exec_driver_sql(
                    f"INSERT INTO {table} (id, {column}) VALUES ('legacy-chat', :fingerprint)",
                    {"fingerprint": "A" * 64},
                )
    return engine


def _upgrade(engine) -> None:
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def test_fingerprint_compatibility_migration_widens_columns_and_preserves_rows():
    engine = _engine()
    try:
        _upgrade(engine)
        inspector = sa.inspect(engine)
        for table, column in _TABLE_COLUMNS.items():
            definition = next(
                item for item in inspector.get_columns(table) if item["name"] == column
            )
            assert isinstance(definition["type"], sa.String)
            assert definition["type"].length == 64

        with engine.connect() as connection:
            for table, column in _TABLE_COLUMNS.items():
                assert connection.execute(
                    sa.text(f"SELECT {column} FROM {table}")
                ).scalar_one() == "A" * 64

        # Re-running the compatibility migration is safe and performs no
        # unnecessary ALTER operation on already-wide columns.
        _upgrade(engine)
    finally:
        engine.dispose()


def test_fingerprint_compatibility_preflight_aborts_before_any_ddl():
    engine = _engine(invalid_table="global_device_bans")
    try:
        with pytest.raises(RuntimeError, match="global_device_bans.key_fingerprint is not a string"):
            _upgrade(engine)
        inspector = sa.inspect(engine)
        device_column = next(
            item
            for item in inspector.get_columns("device_bindings")
            if item["name"] == "key_fingerprint"
        )
        assert device_column["type"].length == 32
    finally:
        engine.dispose()
