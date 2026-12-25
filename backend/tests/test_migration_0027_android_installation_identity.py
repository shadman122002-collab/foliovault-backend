from __future__ import annotations

import importlib.util
from pathlib import Path

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0027_android_installation_identity.py"
SPEC = importlib.util.spec_from_file_location("migration_0027_android_installation_identity", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _upgrade(engine) -> None:
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def test_0027_adds_nullable_installation_identity_without_changing_legacy_rows():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY, key_fingerprint VARCHAR(64) NOT NULL)")
            connection.exec_driver_sql("CREATE TABLE global_device_bans (id VARCHAR(36) PRIMARY KEY, key_fingerprint VARCHAR(64) NOT NULL)")
            connection.exec_driver_sql("INSERT INTO device_bindings VALUES ('device-1', 'A' || printf('%016d', 0))")
            connection.exec_driver_sql("INSERT INTO global_device_bans VALUES ('ban-1', 'B' || printf('%016d', 0))")
        _upgrade(engine)
        _upgrade(engine)
        inspector = sa.inspect(engine)
        for table, index_name in (("device_bindings", "ix_device_bindings_installation_identity_hash"), ("global_device_bans", "ix_global_device_bans_installation_identity_hash")):
            column = next(item for item in inspector.get_columns(table) if item["name"] == "installation_identity_hash")
            assert column["nullable"] is True
            assert column["type"].length == 64
            index = next(item for item in inspector.get_indexes(table) if item["name"] == index_name)
            assert index["column_names"] == ["installation_identity_hash"]
            assert not bool(index["unique"])
        with engine.connect() as connection:
            assert connection.exec_driver_sql("SELECT installation_identity_hash FROM device_bindings WHERE id='device-1'").scalar_one() is None
            assert connection.exec_driver_sql("SELECT installation_identity_hash FROM global_device_bans WHERE id='ban-1'").scalar_one() is None
    finally:
        engine.dispose()


def test_0027_fails_closed_when_required_identity_table_is_missing():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY)")
        with pytest.raises(RuntimeError, match="global_device_bans is missing"):
            _upgrade(engine)
    finally:
        engine.dispose()


def test_0027_downgrade_is_forward_only():
    with pytest.raises(RuntimeError, match="forward-only"):
        MIGRATION.downgrade()
