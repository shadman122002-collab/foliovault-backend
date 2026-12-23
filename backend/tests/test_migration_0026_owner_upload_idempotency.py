"""Forward-only schema migration tests for stable Owner upload request identities."""
from __future__ import annotations

import importlib.util
from pathlib import Path

import pytest
import sqlalchemy as sa

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0026_owner_upload_idempotency.py"
SPEC = importlib.util.spec_from_file_location("migration_0026_owner_upload_idempotency", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _run(engine) -> None:
    from alembic.migration import MigrationContext
    from alembic.operations import Operations
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def test_0026_adds_nullable_request_identity_and_unique_index_without_touching_documents():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("CREATE TABLE documents (id VARCHAR(36) PRIMARY KEY, title VARCHAR(180) NOT NULL)")
            connection.exec_driver_sql("INSERT INTO documents (id, title) VALUES ('existing-doc', 'Existing document')")
        _run(engine)
        _run(engine)
        inspector = sa.inspect(engine)
        columns = {item["name"]: item for item in inspector.get_columns("documents")}
        assert columns["upload_request_key"]["nullable"] is True
        assert columns["upload_request_key"]["type"].length == 36
        assert columns["upload_request_fingerprint"]["nullable"] is True
        assert columns["upload_request_fingerprint"]["type"].length == 64
        index = next(item for item in inspector.get_indexes("documents") if item["name"] == "uq_documents_upload_request_key")
        assert index["column_names"] == ["upload_request_key"]
        assert bool(index["unique"]) is True
        with engine.begin() as connection:
            row = connection.exec_driver_sql("SELECT title, upload_request_key, upload_request_fingerprint FROM documents WHERE id='existing-doc'").one()
            assert row == ("Existing document", None, None)
            connection.exec_driver_sql("INSERT INTO documents (id, title) VALUES ('legacy-null-1', 'Legacy one'), ('legacy-null-2', 'Legacy two')")
            connection.exec_driver_sql("INSERT INTO documents (id, title, upload_request_key, upload_request_fingerprint) VALUES ('request-one', 'Request one', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'b' || printf('%064d', 0))")
            with pytest.raises(sa.exc.IntegrityError):
                connection.exec_driver_sql("INSERT INTO documents (id, title, upload_request_key, upload_request_fingerprint) VALUES ('request-two', 'Request two', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'c' || printf('%064d', 0))")
    finally:
        engine.dispose()


def test_0026_fails_closed_when_index_name_is_already_used_incompatibly():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("CREATE TABLE documents (id VARCHAR(36) PRIMARY KEY, upload_request_key VARCHAR(36), upload_request_fingerprint VARCHAR(64))")
            connection.exec_driver_sql("CREATE INDEX uq_documents_upload_request_key ON documents (id)")
        with pytest.raises(RuntimeError, match="incompatible index"):
            _run(engine)
    finally:
        engine.dispose()


def test_0026_downgrade_is_forward_only():
    with pytest.raises(RuntimeError, match="forward-only"):
        MIGRATION.downgrade()
