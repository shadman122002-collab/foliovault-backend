"""Regression tests for the durable legacy-grant object-copy checkpoint schema."""
from __future__ import annotations

import importlib.util
from datetime import datetime, timezone
from pathlib import Path

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0022_legacy_grant_copy_checkpoint.py"
SPEC = importlib.util.spec_from_file_location("migration_0022_legacy_grant_copy_checkpoint", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _upgrade(engine) -> None:
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def _insert_checkpoint(engine) -> None:
    now = datetime.now(timezone.utc)
    with engine.begin() as connection:
        connection.execute(
            sa.text(
                "INSERT INTO legacy_grant_copy_checkpoints "
                "(checkpoint_key, legacy_document_id, legacy_grant_id, target_document_id, "
                "source_blob_key, target_blob_key, plan_fingerprint, status, attempt_count, "
                "created_at, updated_at) VALUES "
                "(:checkpoint_key, :legacy_document_id, :legacy_grant_id, :target_document_id, "
                ":source_blob_key, :target_blob_key, :plan_fingerprint, :status, :attempt_count, "
                ":created_at, :updated_at)"
            ),
            {
                "checkpoint_key": "a" * 64,
                "legacy_document_id": "1" * 36,
                "legacy_grant_id": "2" * 36,
                "target_document_id": "3" * 36,
                "source_blob_key": "documents/source.enc",
                "target_blob_key": "documents/target.enc",
                "plan_fingerprint": "b" * 64,
                "status": "planned",
                "attempt_count": 1,
                "created_at": now,
                "updated_at": now,
            },
        )


def test_checkpoint_migration_creates_expected_schema_and_is_idempotent():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        inspector = sa.inspect(engine)
        assert {c["name"] for c in inspector.get_columns("legacy_grant_copy_checkpoints")} == set(MIGRATION._COLUMNS)
        assert inspector.get_pk_constraint("legacy_grant_copy_checkpoints")["constrained_columns"] == ["checkpoint_key"]
        assert any(c["column_names"] == ["target_blob_key"] for c in inspector.get_unique_constraints("legacy_grant_copy_checkpoints"))
        indexes = {i["name"]: i for i in inspector.get_indexes("legacy_grant_copy_checkpoints")}
        assert indexes["ix_legacy_grant_copy_lease_expiry"]["column_names"] == ["lease_expires_at"]
        assert not indexes["ix_legacy_grant_copy_lease_expiry"]["unique"]
        _insert_checkpoint(engine)
        _upgrade(engine)
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT status FROM legacy_grant_copy_checkpoints WHERE checkpoint_key=:key"),
                {"key": "a" * 64},
            ).scalar_one() == "planned"
    finally:
        engine.dispose()


def test_checkpoint_migration_rejects_index_drift_without_damaging_rows():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        _insert_checkpoint(engine)
        with engine.begin() as connection:
            connection.exec_driver_sql("DROP INDEX ix_legacy_grant_copy_lease_expiry")
            connection.exec_driver_sql(
                "CREATE INDEX ix_legacy_grant_copy_lease_expiry "
                "ON legacy_grant_copy_checkpoints(target_blob_key)"
            )
        with pytest.raises(RuntimeError, match="lease expiry index has an incompatible definition"):
            _upgrade(engine)
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT status FROM legacy_grant_copy_checkpoints WHERE checkpoint_key=:key"),
                {"key": "a" * 64},
            ).scalar_one() == "planned"
    finally:
        engine.dispose()


def test_checkpoint_migration_rejects_missing_column_before_any_partial_schema_change():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE legacy_grant_copy_checkpoints "
                "(checkpoint_key VARCHAR(64) NOT NULL PRIMARY KEY)"
            )
        with pytest.raises(RuntimeError, match="missing column legacy_document_id"):
            _upgrade(engine)
        assert [c["name"] for c in sa.inspect(engine).get_columns("legacy_grant_copy_checkpoints")] == ["checkpoint_key"]
    finally:
        engine.dispose()


def test_checkpoint_migration_downgrade_is_forward_only():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        with engine.begin() as connection:
            MIGRATION.op = Operations(MigrationContext.configure(connection))
            with pytest.raises(RuntimeError, match="forward-only"):
                MIGRATION.downgrade()
        assert sa.inspect(engine).has_table("legacy_grant_copy_checkpoints")
    finally:
        engine.dispose()



def test_checkpoint_migration_rejects_nullability_drift_without_mutating_existing_table():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        _insert_checkpoint(engine)
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE legacy_grant_copy_checkpoints_rebuild ("
                "checkpoint_key VARCHAR(64) NOT NULL PRIMARY KEY, "
                "legacy_document_id VARCHAR(36), "
                "legacy_grant_id VARCHAR(36) NOT NULL, "
                "target_document_id VARCHAR(36) NOT NULL, "
                "source_blob_key VARCHAR(255) NOT NULL, "
                "target_blob_key VARCHAR(255) NOT NULL UNIQUE, "
                "plan_fingerprint VARCHAR(64) NOT NULL, status VARCHAR(24) NOT NULL, "
                "target_ciphertext_sha256 VARCHAR(64), target_wrapped_dek_b64 TEXT, "
                "target_dek_nonce_b64 VARCHAR(64), target_pdf_nonce_b64 VARCHAR(64), "
                "lease_token VARCHAR(36), lease_expires_at DATETIME, "
                "attempt_count INTEGER NOT NULL, last_error_code VARCHAR(48), "
                "created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL, completed_at DATETIME, "
                "CONSTRAINT ck_legacy_grant_copy_checkpoint_status CHECK "
                "(status IN ('planned','pending_upload','complete')), "
                "CONSTRAINT ck_legacy_grant_copy_checkpoint_attempts CHECK (attempt_count >= 0))"
            )
            connection.exec_driver_sql(
                "INSERT INTO legacy_grant_copy_checkpoints_rebuild "
                "SELECT * FROM legacy_grant_copy_checkpoints"
            )
            connection.exec_driver_sql("DROP TABLE legacy_grant_copy_checkpoints")
            connection.exec_driver_sql(
                "ALTER TABLE legacy_grant_copy_checkpoints_rebuild "
                "RENAME TO legacy_grant_copy_checkpoints"
            )
            connection.exec_driver_sql(
                "CREATE INDEX ix_legacy_grant_copy_lease_expiry "
                "ON legacy_grant_copy_checkpoints(lease_expires_at)"
            )
        with pytest.raises(RuntimeError, match="legacy_document_id has incompatible nullability"):
            _upgrade(engine)
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT status FROM legacy_grant_copy_checkpoints WHERE checkpoint_key=:key"),
                {"key": "a" * 64},
            ).scalar_one() == "planned"
        legacy_document = next(
            c for c in sa.inspect(engine).get_columns("legacy_grant_copy_checkpoints")
            if c["name"] == "legacy_document_id"
        )
        assert legacy_document["nullable"] is True
    finally:
        engine.dispose()
