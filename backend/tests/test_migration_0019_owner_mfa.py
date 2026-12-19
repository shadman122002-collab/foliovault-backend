"""Regression tests for additive Owner MFA migration and session invalidation."""
from __future__ import annotations

import importlib.util
import uuid
from pathlib import Path

import pytest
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



def test_existing_recovery_table_constraints_and_indexes_are_reconciled():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("PRAGMA foreign_keys=ON")
            connection.exec_driver_sql(
                "CREATE TABLE owner_credentials ("
                "id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL UNIQUE, "
                "password_hash TEXT NOT NULL, is_active BOOLEAN NOT NULL DEFAULT 1, "
                "created_at DATETIME NOT NULL, revoked_at DATETIME NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_credentials (id, version, password_hash, created_at) "
                "VALUES ('owner-1', 1, 'hash', CURRENT_TIMESTAMP)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE owner_mfa_recovery_codes ("
                "id VARCHAR(36) PRIMARY KEY, owner_credential_id VARCHAR(36) NOT NULL, "
                "code_hash VARCHAR(64) NOT NULL, used_at DATETIME NULL, created_at DATETIME NOT NULL)"
            )
            connection.execute(
                sa.text(
                    "INSERT INTO owner_mfa_recovery_codes "
                    "(id, owner_credential_id, code_hash, used_at, created_at) "
                    "VALUES ('recovery-1', 'owner-1', :code_hash, NULL, CURRENT_TIMESTAMP)"
                ),
                {"code_hash": "a" * 64},
            )
            connection.exec_driver_sql(
                "CREATE INDEX ix_owner_mfa_recovery_codes_owner_credential_id "
                "ON owner_mfa_recovery_codes(code_hash)"
            )
            connection.exec_driver_sql(
                "CREATE INDEX ix_owner_mfa_recovery_credential_unused "
                "ON owner_mfa_recovery_codes(used_at, owner_credential_id)"
            )

        _upgrade(engine)
        inspector = sa.inspect(engine)
        foreign_keys = inspector.get_foreign_keys("owner_mfa_recovery_codes")
        assert len(foreign_keys) == 1
        assert foreign_keys[0]["constrained_columns"] == ["owner_credential_id"]
        assert foreign_keys[0]["referred_table"] == "owner_credentials"
        assert foreign_keys[0]["referred_columns"] == ["id"]
        assert (foreign_keys[0].get("options") or {}).get("ondelete") == "CASCADE"
        indexes = {item["name"]: item for item in inspector.get_indexes("owner_mfa_recovery_codes")}
        assert indexes["ix_owner_mfa_recovery_codes_owner_credential_id"]["column_names"] == [
            "owner_credential_id"
        ]
        assert indexes["ix_owner_mfa_recovery_credential_unused"]["column_names"] == [
            "owner_credential_id",
            "used_at",
        ]
        with engine.connect() as connection:
            preserved = connection.execute(
                sa.text("SELECT id, owner_credential_id, code_hash FROM owner_mfa_recovery_codes")
            ).one()
            assert preserved == ("recovery-1", "owner-1", "a" * 64)
        with engine.begin() as connection:
            connection.execute(sa.text("DELETE FROM owner_credentials WHERE id='owner-1'"))
            assert connection.execute(
                sa.text("SELECT COUNT(*) FROM owner_mfa_recovery_codes")
            ).scalar_one() == 0
    finally:
        engine.dispose()


def test_owner_mfa_duplicate_recovery_hashes_abort_before_owner_ddl():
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
                "CREATE TABLE owner_mfa_recovery_codes ("
                "id VARCHAR(36) PRIMARY KEY, owner_credential_id VARCHAR(36) NOT NULL, "
                "code_hash VARCHAR(64) NOT NULL, used_at DATETIME NULL, created_at DATETIME NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_credentials (id, version, password_hash, created_at) "
                "VALUES ('owner-1', 1, 'hash', CURRENT_TIMESTAMP)"
            )
            connection.execute(
                sa.text(
                    "INSERT INTO owner_mfa_recovery_codes "
                    "(id, owner_credential_id, code_hash, created_at) VALUES "
                    "('r1', 'owner-1', :hash, CURRENT_TIMESTAMP), "
                    "('r2', 'owner-1', :hash, CURRENT_TIMESTAMP)"
                ),
                {"hash": "b" * 64},
            )
        with pytest.raises(RuntimeError, match="duplicate code hashes"):
            _upgrade(engine)
        assert "mfa_enabled" not in {
            item["name"] for item in sa.inspect(engine).get_columns("owner_credentials")
        }
    finally:
        engine.dispose()


def test_owner_mfa_orphan_recovery_codes_abort_before_owner_ddl():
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
                "CREATE TABLE owner_mfa_recovery_codes ("
                "id VARCHAR(36) PRIMARY KEY, owner_credential_id VARCHAR(36) NOT NULL, "
                "code_hash VARCHAR(64) NOT NULL UNIQUE, used_at DATETIME NULL, created_at DATETIME NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_mfa_recovery_codes "
                "(id, owner_credential_id, code_hash, created_at) "
                "VALUES ('orphan', 'missing-owner', :hash, CURRENT_TIMESTAMP)",
                {"hash": "c" * 64},
            )
        with pytest.raises(RuntimeError, match="missing Owner credentials"):
            _upgrade(engine)
        assert "mfa_enabled" not in {
            item["name"] for item in sa.inspect(engine).get_columns("owner_credentials")
        }
    finally:
        engine.dispose()


def test_owner_mfa_incomplete_recovery_table_aborts_before_owner_ddl():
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
                "CREATE TABLE owner_mfa_recovery_codes ("
                "id VARCHAR(36) PRIMARY KEY, owner_credential_id VARCHAR(36) NOT NULL)"
            )
        with pytest.raises(RuntimeError, match="missing columns"):
            _upgrade(engine)
        assert "mfa_enabled" not in {
            item["name"] for item in sa.inspect(engine).get_columns("owner_credentials")
        }
    finally:
        engine.dispose()


def test_owner_mfa_migration_rejects_invalid_session_revocation_column_before_ddl():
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
                "id VARCHAR(36) PRIMARY KEY, is_revoked VARCHAR(8) NOT NULL)"
            )
        with pytest.raises(RuntimeError, match="non-null Boolean"):
            _upgrade(engine)
        assert "mfa_enabled" not in {
            item["name"] for item in sa.inspect(engine).get_columns("owner_credentials")
        }
    finally:
        engine.dispose()


def test_owner_mfa_missing_base_credential_column_aborts_before_ddl():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE owner_credentials ("
                "id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL UNIQUE, "
                "is_active BOOLEAN NOT NULL DEFAULT 1, created_at DATETIME NOT NULL, "
                "revoked_at DATETIME NULL)"
            )
        with pytest.raises(RuntimeError, match="password_hash"):
            _upgrade(engine)
        assert "mfa_enabled" not in {
            item["name"] for item in sa.inspect(engine).get_columns("owner_credentials")
        }
    finally:
        engine.dispose()




def test_owner_mfa_wrong_used_at_nullability_aborts_before_owner_ddl():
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
                "CREATE TABLE owner_mfa_recovery_codes ("
                "id VARCHAR(36) PRIMARY KEY, owner_credential_id VARCHAR(36) NOT NULL, "
                "code_hash VARCHAR(64) NOT NULL UNIQUE, used_at DATETIME NOT NULL, "
                "created_at DATETIME NOT NULL)"
            )
        with pytest.raises(RuntimeError, match="non-nullable used_at"):
            _upgrade(engine)
        assert "mfa_enabled" not in {
            item["name"] for item in sa.inspect(engine).get_columns("owner_credentials")
        }
    finally:
        engine.dispose()


def test_owner_mfa_wrong_existing_mfa_column_type_aborts_before_additions():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE owner_credentials ("
                "id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL UNIQUE, "
                "password_hash TEXT NOT NULL, is_active BOOLEAN NOT NULL DEFAULT 1, "
                "created_at DATETIME NOT NULL, revoked_at DATETIME NULL, "
                "mfa_secret_encrypted TEXT NULL, mfa_enabled VARCHAR(8) NOT NULL)"
            )
        with pytest.raises(RuntimeError, match="mfa_enabled column has an incompatible"):
            _upgrade(engine)
        assert "mfa_setup_expires_at" not in {
            item["name"] for item in sa.inspect(engine).get_columns("owner_credentials")
        }
    finally:
        engine.dispose()




def test_existing_recovery_fk_delete_action_is_reconciled():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("PRAGMA foreign_keys=ON")
            connection.exec_driver_sql(
                "CREATE TABLE owner_credentials ("
                "id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL UNIQUE, "
                "password_hash TEXT NOT NULL, is_active BOOLEAN NOT NULL DEFAULT 1, "
                "created_at DATETIME NOT NULL, revoked_at DATETIME NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_credentials (id, version, password_hash, created_at) "
                "VALUES ('owner-1', 1, 'hash', CURRENT_TIMESTAMP)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE owner_mfa_recovery_codes ("
                "id VARCHAR(36) PRIMARY KEY, owner_credential_id VARCHAR(36) NOT NULL, "
                "code_hash VARCHAR(64) NOT NULL UNIQUE, used_at DATETIME NULL, "
                "created_at DATETIME NOT NULL, "
                "CONSTRAINT fk_recovery_owner FOREIGN KEY(owner_credential_id) "
                "REFERENCES owner_credentials(id) ON DELETE SET NULL)"
            )
            connection.execute(
                sa.text(
                    "INSERT INTO owner_mfa_recovery_codes "
                    "(id, owner_credential_id, code_hash, created_at) "
                    "VALUES ('recovery-1', 'owner-1', :hash, CURRENT_TIMESTAMP)"
                ),
                {"hash": "d" * 64},
            )

        _upgrade(engine)
        fk = sa.inspect(engine).get_foreign_keys("owner_mfa_recovery_codes")[0]
        assert fk["referred_table"] == "owner_credentials"
        assert fk["referred_columns"] == ["id"]
        assert (fk.get("options") or {}).get("ondelete") == "CASCADE"

        with engine.begin() as connection:
            connection.execute(
                sa.text("DELETE FROM owner_credentials WHERE id='owner-1'")
            )
            assert connection.execute(
                sa.text("SELECT COUNT(*) FROM owner_mfa_recovery_codes")
            ).scalar_one() == 0
    finally:
        engine.dispose()


