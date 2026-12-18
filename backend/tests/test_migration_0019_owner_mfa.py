"""Regression tests for additive Owner MFA migration and session invalidation."""
from __future__ import annotations

import importlib.util
from pathlib import Path
import uuid

import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0019_owner_mfa.py"
SPEC = importlib.util.spec_from_file_location("migration_0019_owner_mfa", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _upgrade(engine) -> None:
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def test_owner_mfa_migration_adds_fields_codes_and_revokes_pre_mfa_sessions():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE owner_credentials ("
                "id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL UNIQUE, "
                "password_hash TEXT NOT NULL, is_active BOOLEAN NOT NULL DEFAULT 1, "
                "created_at DATETIME NOT NULL, revoked_at DATETIME NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE owner_sessions ("
                "id VARCHAR(36) PRIMARY KEY, credential_id VARCHAR(36) NOT NULL, "
                "token_hash VARCHAR(64) NOT NULL UNIQUE, is_revoked BOOLEAN NOT NULL DEFAULT 0, "
                "expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_credentials (id, version, password_hash, is_active, created_at) "
                "VALUES ('owner-1', 1, 'hash', 1, CURRENT_TIMESTAMP)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_sessions (id, credential_id, token_hash, is_revoked, expires_at, created_at) "
                "VALUES ('session-1', 'owner-1', 'token-hash', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
            )
        _upgrade(engine)
        inspector = sa.inspect(engine)
        columns = {column["name"] for column in inspector.get_columns("owner_credentials")}
        assert {
            "mfa_secret_encrypted", "mfa_setup_expires_at", "mfa_enabled",
            "mfa_enabled_at", "mfa_last_totp_counter",
        }.issubset(columns)
        assert inspector.has_table("owner_mfa_recovery_codes")
        with engine.connect() as connection:
            owner = connection.execute(
                sa.text("SELECT mfa_enabled, mfa_secret_encrypted FROM owner_credentials WHERE id='owner-1'")
            ).one()
            session = connection.execute(
                sa.text("SELECT is_revoked FROM owner_sessions WHERE id='session-1'")
            ).scalar_one()
        assert owner.mfa_enabled in (False, 0)
        assert owner.mfa_secret_encrypted is None
        assert session in (True, 1)
    finally:
        engine.dispose()


def test_owner_mfa_migration_is_safe_when_columns_and_recovery_table_already_exist():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE owner_credentials ("
                "id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL, password_hash TEXT NOT NULL, "
                "is_active BOOLEAN NOT NULL DEFAULT 1, created_at DATETIME NOT NULL, revoked_at DATETIME NULL, "
                "mfa_secret_encrypted TEXT NULL, mfa_setup_expires_at DATETIME NULL, "
                "mfa_enabled BOOLEAN NOT NULL DEFAULT 0, mfa_enabled_at DATETIME NULL, "
                "mfa_last_totp_counter BIGINT NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE owner_mfa_recovery_codes ("
                "id VARCHAR(36) PRIMARY KEY, owner_credential_id VARCHAR(36) NOT NULL, "
                "code_hash VARCHAR(64) NOT NULL UNIQUE, used_at DATETIME NULL, created_at DATETIME NOT NULL)"
            )
        _upgrade(engine)
        _upgrade(engine)
        inspector = sa.inspect(engine)
        assert len([c for c in inspector.get_columns("owner_credentials") if c["name"].startswith("mfa_")]) == 5
    finally:
        engine.dispose()


def test_owner_mfa_migration_revokes_existing_sessions_on_postgresql():
    from app.database import engine as configured_engine

    if configured_engine.dialect.name != "postgresql":
        import pytest
        pytest.skip("PostgreSQL Owner MFA migration integration test")

    schema = f"folio_0019_{uuid.uuid4().hex}"
    with configured_engine.connect() as connection:
        connection.exec_driver_sql(f'CREATE SCHEMA "{schema}"')
        connection.commit()
        try:
            connection.exec_driver_sql(f'SET search_path TO "{schema}"')
            connection.commit()
            connection.exec_driver_sql(
                "CREATE TABLE owner_credentials ("
                "id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL UNIQUE, "
                "password_hash TEXT NOT NULL, is_active BOOLEAN NOT NULL DEFAULT TRUE, "
                "created_at TIMESTAMPTZ NOT NULL, revoked_at TIMESTAMPTZ NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE owner_sessions ("
                "id VARCHAR(36) PRIMARY KEY, credential_id VARCHAR(36) NOT NULL, "
                "token_hash VARCHAR(64) NOT NULL UNIQUE, is_revoked BOOLEAN NOT NULL DEFAULT FALSE, "
                "expires_at TIMESTAMPTZ NOT NULL, created_at TIMESTAMPTZ NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_credentials (id, version, password_hash, created_at) "
                "VALUES ('owner-1', 1, 'hash', CURRENT_TIMESTAMP)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_sessions "
                "(id, credential_id, token_hash, is_revoked, expires_at, created_at) VALUES "
                "('active-session', 'owner-1', 'active-hash', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP), "
                "('previously-revoked-session', 'owner-1', 'revoked-hash', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
            )
            connection.commit()

            MIGRATION.op = Operations(MigrationContext.configure(connection))
            MIGRATION.upgrade()
            connection.commit()

            states = connection.execute(
                sa.text("SELECT id, is_revoked FROM owner_sessions ORDER BY id")
            ).all()
            assert states == [
                ("active-session", True),
                ("previously-revoked-session", True),
            ]
            owner = connection.execute(
                sa.text(
                    "SELECT mfa_enabled, mfa_secret_encrypted "
                    "FROM owner_credentials WHERE id='owner-1'"
                )
            ).one()
            assert owner.mfa_enabled is False
            assert owner.mfa_secret_encrypted is None
            assert sa.inspect(connection).has_table("owner_mfa_recovery_codes")
        finally:
            connection.rollback()
            connection.exec_driver_sql("SET search_path TO public")
            connection.commit()
            connection.exec_driver_sql(f'DROP SCHEMA IF EXISTS "{schema}" CASCADE')
            connection.commit()
