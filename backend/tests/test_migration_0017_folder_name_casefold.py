"""Regression coverage for case-insensitive folder-name uniqueness."""
from __future__ import annotations

import importlib.util
from pathlib import Path
import uuid

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations
from sqlalchemy.exc import IntegrityError

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0017_folder_name_casefold.py"
SPEC = importlib.util.spec_from_file_location("migration_0017_folder_name_casefold", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _folders_engine():
    engine = sa.create_engine("sqlite:///:memory:")
    with engine.begin() as connection:
        connection.exec_driver_sql(
            "CREATE TABLE folders ("
            "id VARCHAR(36) PRIMARY KEY, "
            "name VARCHAR(80) NOT NULL UNIQUE, "
            "created_at DATETIME NOT NULL, "
            "updated_at DATETIME NOT NULL)"
        )
    return engine


def _upgrade(engine):
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def test_casefold_index_rejects_duplicate_names_with_different_case():
    engine = _folders_engine()
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "INSERT INTO folders(id,name,created_at,updated_at) "
                "VALUES ('one','Legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"
            )
        _upgrade(engine)
        with engine.begin() as connection:
            with pytest.raises(IntegrityError):
                with connection.begin_nested():
                    connection.exec_driver_sql(
                        "INSERT INTO folders(id,name,created_at,updated_at) "
                        "VALUES ('two','legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"
                    )
    finally:
        engine.dispose()


def test_existing_casefold_duplicates_abort_before_index_creation():
    engine = _folders_engine()
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "INSERT INTO folders(id,name,created_at,updated_at) VALUES "
                "('one','Legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP), "
                "('two','legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"
            )
        with pytest.raises(RuntimeError, match="duplicate names exist"):
            _upgrade(engine)
        inspector = sa.inspect(engine)
        assert "uq_folders_name_lower" not in {
            item["name"] for item in inspector.get_indexes("folders")
        }
    finally:
        engine.dispose()


def test_postgresql_casefold_index_rejects_racing_case_variant_names():
    from app.database import engine as configured_engine

    if configured_engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL casefold index integration test")

    schema = f"folio_0017_{uuid.uuid4().hex}"
    with configured_engine.connect() as connection:
        connection.exec_driver_sql(f'CREATE SCHEMA "{schema}"')
        connection.commit()
        try:
            connection.exec_driver_sql(f'SET search_path TO "{schema}"')
            connection.commit()
            connection.exec_driver_sql(
                "CREATE TABLE folders ("
                "id VARCHAR(36) PRIMARY KEY, "
                "name VARCHAR(80) NOT NULL UNIQUE, "
                "created_at TIMESTAMP NOT NULL, "
                "updated_at TIMESTAMP NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO folders(id,name,created_at,updated_at) "
                "VALUES ('one','Legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"
            )
            connection.commit()

            MIGRATION.op = Operations(MigrationContext.configure(connection))
            MIGRATION.upgrade()
            connection.commit()

            with pytest.raises(IntegrityError):
                with connection.begin_nested():
                    connection.exec_driver_sql(
                        "INSERT INTO folders(id,name,created_at,updated_at) "
                        "VALUES ('two','legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"
                    )
        finally:
            connection.rollback()
            connection.exec_driver_sql("SET search_path TO public")
            connection.commit()
            connection.exec_driver_sql(f'DROP SCHEMA IF EXISTS "{schema}" CASCADE')
            connection.commit()



def _sqlite_casefold_index_sql(engine):
    with engine.connect() as connection:
        return connection.execute(
            sa.text(
                "SELECT sql FROM sqlite_master "
                "WHERE type='index' AND name='uq_folders_name_lower'"
            )
        ).scalar_one_or_none()


def test_wrong_named_folder_index_is_reconciled_to_casefold_expression():
    engine = _folders_engine()
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE INDEX uq_folders_name_lower ON folders(name)"
            )
            connection.exec_driver_sql(
                "INSERT INTO folders(id,name,created_at,updated_at) "
                "VALUES ('one','Legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"
            )
        _upgrade(engine)
        definition = _sqlite_casefold_index_sql(engine)
        assert definition is not None
        normalized = "".join(definition.lower().replace('"', "").split())
        assert normalized == "createuniqueindexuq_folders_name_loweronfolders(lower(name))"
        with engine.begin() as connection:
            with pytest.raises(IntegrityError):
                with connection.begin_nested():
                    connection.exec_driver_sql(
                        "INSERT INTO folders(id,name,created_at,updated_at) "
                        "VALUES ('two','legal',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)"
                    )
    finally:
        engine.dispose()


def test_existing_correct_casefold_index_is_idempotent():
    engine = _folders_engine()
    try:
        _upgrade(engine)
        first = _sqlite_casefold_index_sql(engine)
        _upgrade(engine)
        second = _sqlite_casefold_index_sql(engine)
        assert first == second
    finally:
        engine.dispose()


def test_invalid_folder_name_column_aborts_before_index_ddl():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE folders ("
                "id VARCHAR(36) PRIMARY KEY, name VARCHAR(32) NOT NULL, "
                "created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL)"
            )
        with pytest.raises(RuntimeError, match="80 characters"):
            _upgrade(engine)
        assert _sqlite_casefold_index_sql(engine) is None
    finally:
        engine.dispose()


