"""Regression tests for the terminal compensated legacy-copy checkpoint state."""
from __future__ import annotations

import importlib.util
from datetime import datetime, timezone
from pathlib import Path

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

_ROOT = Path(__file__).resolve().parents[1] / "alembic" / "versions"


def _load(name: str):
    spec = importlib.util.spec_from_file_location(name, _ROOT / f"{name}.py")
    assert spec is not None and spec.loader is not None
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


MIGRATION_0022 = _load("0022_legacy_grant_copy_checkpoint")
MIGRATION_0024 = _load("0024_legacy_grant_copy_compensation")


def _run_upgrade(engine, migration) -> None:
    with engine.begin() as connection:
        migration.op = Operations(MigrationContext.configure(connection))
        migration.upgrade()


def _insert_checkpoint(engine, *, key: str, status: str) -> None:
    now = datetime.now(timezone.utc)
    with engine.begin() as connection:
        connection.execute(
            sa.text(
                "INSERT INTO legacy_grant_copy_checkpoints "
                "(checkpoint_key, legacy_document_id, legacy_grant_id, target_document_id, "
                "source_blob_key, target_blob_key, plan_fingerprint, status, "
                "target_ciphertext_sha256, target_wrapped_dek_b64, target_dek_nonce_b64, "
                "target_pdf_nonce_b64, attempt_count, created_at, updated_at, completed_at) "
                "VALUES (:key, :legacy_document_id, :legacy_grant_id, :target_document_id, "
                ":source_blob_key, :target_blob_key, :fingerprint, :status, :digest, :wrapped, "
                ":dek_nonce, :pdf_nonce, 1, :created_at, :updated_at, :completed_at)"
            ),
            {
                "key": key,
                "legacy_document_id": "1" * 36,
                "legacy_grant_id": "2" * 36,
                "target_document_id": "3" * 36,
                "source_blob_key": "documents/source.enc",
                "target_blob_key": f"documents/{key[:8]}.enc",
                "fingerprint": "a" * 64,
                "status": status,
                "digest": "b" * 64,
                "wrapped": "d3" * 32,
                "dek_nonce": "ZWVlZWVlZWVlZWVl",
                "pdf_nonce": "ZmZmZmZmZmZmZmZm",
                "created_at": now,
                "updated_at": now,
                "completed_at": now if status == "complete" else None,
            },
        )


def test_compensation_migration_preserves_completed_checkpoints_and_allows_terminal_state():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _run_upgrade(engine, MIGRATION_0022)
        _insert_checkpoint(engine, key="a" * 64, status="complete")

        _run_upgrade(engine, MIGRATION_0024)
        inspector = sa.inspect(engine)
        checks = {item["name"]: item["sqltext"] for item in inspector.get_check_constraints(
            "legacy_grant_copy_checkpoints"
        )}
        expression = checks[MIGRATION_0024._CONSTRAINT].lower().replace(" ", "")
        assert "compensated" in expression

        with engine.connect() as connection:
            assert connection.execute(
                sa.text(
                    "SELECT status, target_ciphertext_sha256, target_blob_key "
                    "FROM legacy_grant_copy_checkpoints WHERE checkpoint_key=:key"
                ),
                {"key": "a" * 64},
            ).one() == ("complete", "b" * 64, "documents/aaaaaaaa.enc")

        # New terminal compensation rows are accepted by the widened check.
        _insert_checkpoint(engine, key="c" * 64, status="compensated")
        _run_upgrade(engine, MIGRATION_0024)  # idempotent
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT count(*) FROM legacy_grant_copy_checkpoints WHERE status='compensated'")
            ).scalar_one() == 1
    finally:
        engine.dispose()


def test_compensation_migration_rejects_unrecognized_constraint_without_changing_rows():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _run_upgrade(engine, MIGRATION_0022)
        _insert_checkpoint(engine, key="a" * 64, status="complete")

        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE legacy_grant_copy_checkpoints_rebuild ("
                "checkpoint_key VARCHAR(64) NOT NULL PRIMARY KEY, "
                "legacy_document_id VARCHAR(36) NOT NULL, legacy_grant_id VARCHAR(36) NOT NULL, "
                "target_document_id VARCHAR(36) NOT NULL, source_blob_key VARCHAR(255) NOT NULL, "
                "target_blob_key VARCHAR(255) NOT NULL UNIQUE, plan_fingerprint VARCHAR(64) NOT NULL, "
                "status VARCHAR(24) NOT NULL, target_ciphertext_sha256 VARCHAR(64), "
                "target_wrapped_dek_b64 TEXT, target_dek_nonce_b64 VARCHAR(64), "
                "target_pdf_nonce_b64 VARCHAR(64), lease_token VARCHAR(36), lease_expires_at DATETIME, "
                "attempt_count INTEGER NOT NULL, last_error_code VARCHAR(48), created_at DATETIME NOT NULL, "
                "updated_at DATETIME NOT NULL, completed_at DATETIME, "
                "CONSTRAINT ck_legacy_grant_copy_checkpoint_status "
                "CHECK (status IN ('planned','complete')), "
                "CONSTRAINT ck_legacy_grant_copy_checkpoint_attempts CHECK (attempt_count >= 0))"
            )
            connection.exec_driver_sql(
                "INSERT INTO legacy_grant_copy_checkpoints_rebuild SELECT * FROM legacy_grant_copy_checkpoints"
            )
            connection.exec_driver_sql("DROP TABLE legacy_grant_copy_checkpoints")
            connection.exec_driver_sql(
                "ALTER TABLE legacy_grant_copy_checkpoints_rebuild RENAME TO legacy_grant_copy_checkpoints"
            )
            connection.exec_driver_sql(
                "CREATE INDEX ix_legacy_grant_copy_lease_expiry "
                "ON legacy_grant_copy_checkpoints(lease_expires_at)"
            )

        with pytest.raises(RuntimeError, match="unexpected expression"):
            _run_upgrade(engine, MIGRATION_0024)

        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT status FROM legacy_grant_copy_checkpoints WHERE checkpoint_key=:key"),
                {"key": "a" * 64},
            ).scalar_one() == "complete"
    finally:
        engine.dispose()


def test_compensation_migration_downgrade_is_forward_only():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _run_upgrade(engine, MIGRATION_0022)
        _run_upgrade(engine, MIGRATION_0024)
        with engine.begin() as connection:
            MIGRATION_0024.op = Operations(MigrationContext.configure(connection))
            with pytest.raises(RuntimeError, match="forward-only"):
                MIGRATION_0024.downgrade()
        assert sa.inspect(engine).has_table("legacy_grant_copy_checkpoints")
    finally:
        engine.dispose()
