from alembic.config import Config
from alembic.script import ScriptDirectory
import pytest
from sqlalchemy import create_engine, inspect, text

from app.migration_preflight import (
    UnsupportedDatabaseLineage,
    verify_supported_database_lineage,
)


def _script_directory():
    from pathlib import Path

    backend_root = Path(__file__).resolve().parents[1]
    config = Config(str(backend_root / "alembic.ini"))
    config.set_main_option("script_location", str(backend_root / "alembic"))
    return ScriptDirectory.from_config(config)


def _create_version_table(connection, revisions=()):
    connection.execute(text(
        "CREATE TABLE alembic_version (version_num VARCHAR(64) NOT NULL PRIMARY KEY)"
    ))
    for revision in revisions:
        connection.execute(
            text("INSERT INTO alembic_version (version_num) VALUES (:revision)"),
            {"revision": revision},
        )


def test_lineage_preflight_accepts_new_database_without_version_table():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, _script_directory()) == ()
            assert "alembic_version" not in inspect(connection).get_table_names()
    finally:
        engine.dispose()


def test_lineage_preflight_accepts_empty_version_table():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection)
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, _script_directory()) == ()
    finally:
        engine.dispose()


def test_lineage_preflight_accepts_a_revision_in_the_current_source_graph():
    engine = create_engine("sqlite:///:memory:")
    script_directory = _script_directory()
    known_head = script_directory.get_heads()[0]
    try:
        with engine.begin() as connection:
            _create_version_table(connection, [known_head])
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, script_directory) == (known_head,)
    finally:
        engine.dispose()


def test_lineage_preflight_rejects_legacy_production_stamp_before_any_migration():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection, ["0005_device_access_expiry"])
        with engine.connect() as connection:
            with pytest.raises(
                UnsupportedDatabaseLineage,
                match="0005_device_access_expiry.*Refusing to run migrations",
            ):
                verify_supported_database_lineage(connection, _script_directory())
            # The guard itself is strictly read-only: it leaves the existing
            # stamp/table intact and creates no application schema objects.
            assert connection.execute(text("SELECT version_num FROM alembic_version")).scalar_one() == "0005_device_access_expiry"
            assert inspect(connection).get_table_names() == ["alembic_version"]
    finally:
        engine.dispose()
