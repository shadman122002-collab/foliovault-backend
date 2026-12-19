"""Regression coverage for the restored PDF access-history snapshot table."""
from __future__ import annotations

import importlib.util
from pathlib import Path

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0018_access_history.py"
SPEC = importlib.util.spec_from_file_location("migration_0018_access_history", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _upgrade(engine) -> None:
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def test_existing_legacy_access_events_and_rows_are_preserved_and_indexed():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE access_events ("
                "id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NULL, "
                "document_title VARCHAR(180) NOT NULL, recipient_label VARCHAR(120) NULL, "
                "event_type VARCHAR(48) NOT NULL, device_id VARCHAR(36) NULL, "
                "device_label VARCHAR(120) NULL, activation_ref VARCHAR(24) NULL, "
                "created_at DATETIME NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO access_events "
                "(id, document_id, document_title, recipient_label, event_type, "
                "device_id, device_label, activation_ref, created_at) "
                "VALUES ('legacy-1', 'doc-1', 'Preserved title', 'Recipient', "
                "'document_opened', 'device-1', 'Phone', 'ACT-123', CURRENT_TIMESTAMP)"
            )
        _upgrade(engine)
        inspector = sa.inspect(engine)
        assert "ix_access_events_created_at" in {
            item["name"] for item in inspector.get_indexes("access_events")
        }
        with engine.connect() as connection:
            row = connection.execute(
                sa.text(
                    "SELECT id, document_id, document_title, recipient_label, event_type, "
                    "device_id, device_label, activation_ref FROM access_events WHERE id='legacy-1'"
                )
            ).mappings().one()
        assert row == {
            "id": "legacy-1",
            "document_id": "doc-1",
            "document_title": "Preserved title",
            "recipient_label": "Recipient",
            "event_type": "document_opened",
            "device_id": "device-1",
            "device_label": "Phone",
            "activation_ref": "ACT-123",
        }
    finally:
        engine.dispose()


def test_access_events_table_is_created_on_a_fresh_schema():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        inspector = sa.inspect(engine)
        assert {column["name"] for column in inspector.get_columns("access_events")} == {
            "id", "document_id", "document_title", "recipient_label", "event_type",
            "device_id", "device_label", "activation_ref", "created_at",
        }
        assert "ix_access_events_created_at" in {
            item["name"] for item in inspector.get_indexes("access_events")
        }
    finally:
        engine.dispose()


def test_access_events_migration_refuses_automatic_destructive_downgrade():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        with engine.begin() as connection:
            MIGRATION.op = Operations(MigrationContext.configure(connection))
            with pytest.raises(RuntimeError, match="forward-only"):
                MIGRATION.downgrade()
        assert sa.inspect(engine).has_table("access_events")
    finally:
        engine.dispose()



def test_access_events_schema_drift_aborts_before_optional_column_ddl():
    cases = (
        (
            "wrong event type width",
            "event_type VARCHAR(12) NOT NULL",
            "created_at DATETIME NOT NULL",
            "undersized event_type",
        ),
        (
            "nullable event type",
            "event_type VARCHAR(48) NULL",
            "created_at DATETIME NOT NULL",
            "incompatible event_type nullability",
        ),
        (
            "wrong created timestamp type",
            "event_type VARCHAR(48) NOT NULL",
            "created_at VARCHAR(40) NOT NULL",
            "incompatible created_at column type",
        ),
    )
    for _name, event_column, created_column, expected in cases:
        engine = sa.create_engine("sqlite:///:memory:")
        try:
            with engine.begin() as connection:
                connection.exec_driver_sql(
                    "CREATE TABLE access_events ("
                    "id VARCHAR(36) PRIMARY KEY, "
                    "document_title VARCHAR(180) NOT NULL, "
                    f"{event_column}, {created_column})"
                )
            with pytest.raises(RuntimeError, match=expected):
                _upgrade(engine)
            columns = {item["name"] for item in sa.inspect(engine).get_columns("access_events")}
            assert "document_id" not in columns
            assert "recipient_label" not in columns
            assert not sa.inspect(engine).get_indexes("access_events")
        finally:
            engine.dispose()


def test_access_events_migration_rejects_non_id_primary_key_before_ddl():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE access_events ("
                "id VARCHAR(36) NOT NULL, document_title VARCHAR(180) NOT NULL, "
                "event_type VARCHAR(48) NOT NULL, created_at DATETIME NOT NULL, "
                "PRIMARY KEY(document_title))"
            )
        with pytest.raises(RuntimeError, match="id as its sole primary key"):
            _upgrade(engine)
        columns = {item["name"] for item in sa.inspect(engine).get_columns("access_events")}
        assert "document_id" not in columns
    finally:
        engine.dispose()


def test_access_events_wrong_named_created_index_is_reconciled():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE access_events ("
                "id VARCHAR(36) PRIMARY KEY, document_title VARCHAR(180) NOT NULL, "
                "event_type VARCHAR(48) NOT NULL, created_at DATETIME NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO access_events "
                "(id, document_title, event_type, created_at) "
                "VALUES ('legacy-2', 'Preserve me', 'document_opened', CURRENT_TIMESTAMP)"
            )
            connection.exec_driver_sql(
                "CREATE INDEX ix_access_events_created_at "
                "ON access_events(document_title)"
            )
        _upgrade(engine)
        indexes = {
            item["name"]: item
            for item in sa.inspect(engine).get_indexes("access_events")
        }
        assert indexes["ix_access_events_created_at"]["column_names"] == ["created_at"]
        assert bool(indexes["ix_access_events_created_at"]["unique"]) is False
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT document_title FROM access_events WHERE id='legacy-2'")
            ).scalar_one() == "Preserve me"
    finally:
        engine.dispose()


def test_access_events_existing_optional_column_type_drift_aborts_before_ddl():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE access_events ("
                "id VARCHAR(36) PRIMARY KEY, document_title VARCHAR(180) NOT NULL, "
                "event_type VARCHAR(48) NOT NULL, created_at DATETIME NOT NULL, "
                "recipient_label INTEGER NULL)"
            )
        with pytest.raises(RuntimeError, match="incompatible optional recipient_label"):
            _upgrade(engine)
        columns = {item["name"] for item in sa.inspect(engine).get_columns("access_events")}
        assert "document_id" not in columns
    finally:
        engine.dispose()


