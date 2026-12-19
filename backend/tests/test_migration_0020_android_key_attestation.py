from __future__ import annotations
import importlib.util
import pytest
from pathlib import Path
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0020_android_key_attestation.py"
SPEC = importlib.util.spec_from_file_location("migration_0020_android_key_attestation", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)

def _upgrade(engine):
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()

def test_attestation_migration_adds_legacy_status_and_challenge_table():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)")
            connection.exec_driver_sql("CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY)")
        _upgrade(engine)
        inspector = sa.inspect(engine)
        assert "key_attestation_status" in {c["name"] for c in inspector.get_columns("device_bindings")}
        assert inspector.has_table("device_attestation_challenges")
        assert "ix_device_attestation_challenge_activation_expiry" in {
            i["name"] for i in inspector.get_indexes("device_attestation_challenges")}
    finally:
        engine.dispose()

def test_existing_challenge_table_missing_constraints_gets_reconciled():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(
                "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "INSERT INTO activation_codes(id) VALUES ('activation-1')"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings ("
                "id VARCHAR(36) PRIMARY KEY, "
                "key_attestation_status VARCHAR(24) NOT NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_attestation_challenges ("
                "id VARCHAR(36) PRIMARY KEY, "
                "activation_code_id VARCHAR(36) NOT NULL, "
                "challenge_hash VARCHAR(64) NOT NULL, "
                "is_consumed BOOLEAN NOT NULL DEFAULT 0, "
                "expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL)"
            )
            connection.execute(
                sa.text(
                    "INSERT INTO device_attestation_challenges "
                    "(id, activation_code_id, challenge_hash, is_consumed, expires_at, created_at) "
                    "VALUES ('challenge-1', 'activation-1', :challenge_hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
                ),
                {"challenge_hash": "a" * 64},
            )
        _upgrade(engine)
        inspector = sa.inspect(engine)
        foreign_keys = inspector.get_foreign_keys("device_attestation_challenges")
        assert len(foreign_keys) == 1
        assert foreign_keys[0]["constrained_columns"] == ["activation_code_id"]
        assert foreign_keys[0]["referred_table"] == "activation_codes"
        assert foreign_keys[0]["referred_columns"] == ["id"]
        assert (foreign_keys[0].get("options") or {}).get("ondelete") == "CASCADE"
        assert any(
            item.get("unique") and item.get("column_names") == ["challenge_hash"]
            for item in inspector.get_indexes("device_attestation_challenges")
        )
        with engine.connect() as connection:
            preserved = connection.execute(
                sa.text("SELECT id, activation_code_id FROM device_attestation_challenges")
            ).one()
            assert preserved == ("challenge-1", "activation-1")
    finally:
        engine.dispose()


def test_attestation_migration_rejects_unknown_existing_status():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)")
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings ("
                "id VARCHAR(36) PRIMARY KEY, key_attestation_status VARCHAR(24) NOT NULL)"
            )
            connection.exec_driver_sql(
                "INSERT INTO device_bindings(id, key_attestation_status) "
                "VALUES ('device-1', 'UNVERIFIED_TRUSTED')"
            )
        import pytest
        with pytest.raises(RuntimeError, match="unknown or null key-attestation statuses"):
            _upgrade(engine)
        assert not sa.inspect(engine).has_table("device_attestation_challenges")
    finally:
        engine.dispose()


def test_attestation_migration_handles_preexisting_additions():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)")
            connection.exec_driver_sql("CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY, key_attestation_status VARCHAR(24) NOT NULL)")
            connection.exec_driver_sql("CREATE TABLE device_attestation_challenges (id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, challenge_hash VARCHAR(64) NOT NULL UNIQUE, is_consumed BOOLEAN NOT NULL DEFAULT 0, expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL, CONSTRAINT fk_existing_challenge_activation FOREIGN KEY(activation_code_id) REFERENCES activation_codes(id) ON DELETE CASCADE)")
        _upgrade(engine)
        _upgrade(engine)
        assert "key_attestation_status" in {c["name"] for c in sa.inspect(engine).get_columns("device_bindings")}
    finally:
        engine.dispose()


def test_challenge_preflight_rejects_bad_rows_before_status_ddl():
    cases = (
        (
            "incomplete challenge schema",
            "CREATE TABLE device_attestation_challenges ("
            "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
            "challenge_hash VARCHAR(64) NOT NULL, is_consumed BOOLEAN NOT NULL DEFAULT 0, "
            "expires_at DATETIME NOT NULL)",
            None,
            "required columns are missing",
        ),
        (
            "duplicate challenge hashes",
            "CREATE TABLE device_attestation_challenges ("
            "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
            "challenge_hash VARCHAR(64) NOT NULL, is_consumed BOOLEAN NOT NULL DEFAULT 0, "
            "expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL)",
            (
                "INSERT INTO device_attestation_challenges "
                "(id, activation_code_id, challenge_hash, is_consumed, expires_at, created_at) "
                "VALUES ('c1', 'activation-1', :hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP), "
                "('c2', 'activation-1', :hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                {"hash": "a" * 64},
            ),
            "duplicate challenge hashes",
        ),
        (
            "orphan challenge activation reference",
            "CREATE TABLE device_attestation_challenges ("
            "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
            "challenge_hash VARCHAR(64) NOT NULL, is_consumed BOOLEAN NOT NULL DEFAULT 0, "
            "expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL)",
            (
                "INSERT INTO device_attestation_challenges "
                "(id, activation_code_id, challenge_hash, is_consumed, expires_at, created_at) "
                "VALUES ('c1', 'missing-activation', :hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                {"hash": "b" * 64},
            ),
            "refer to missing activation codes",
        ),
        (
            "incompatible consumed type",
            "CREATE TABLE device_attestation_challenges ("
            "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
            "challenge_hash VARCHAR(64) NOT NULL, is_consumed VARCHAR(1) NOT NULL, "
            "expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL)",
            None,
            "non-Boolean is_consumed",
        ),
    )
    for _name, challenge_ddl, optional_insert, expected_error in cases:
        engine = sa.create_engine("sqlite:///:memory:")
        try:
            with engine.begin() as connection:
                connection.exec_driver_sql(
                    "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)"
                )
                connection.exec_driver_sql(
                    "INSERT INTO activation_codes(id) VALUES ('activation-1')"
                )
                connection.exec_driver_sql(
                    "CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY)"
                )
                connection.exec_driver_sql(challenge_ddl)
                if optional_insert is not None:
                    insert_sql, parameters = optional_insert
                    connection.execute(sa.text(insert_sql), parameters)

            with pytest.raises(RuntimeError, match=expected_error):
                _upgrade(engine)

            # All pre-existing challenge defects must be detected before adding
            # the DeviceBinding status column or any attestation index/table.
            inspector = sa.inspect(engine)
            assert "key_attestation_status" not in {
                item["name"] for item in inspector.get_columns("device_bindings")
            }
            assert "device_attestation_challenges" in inspector.get_table_names()
            assert "ix_device_attestation_challenge_activation_expiry" not in {
                item["name"] for item in inspector.get_indexes("device_attestation_challenges")
            }
        finally:
            engine.dispose()




def test_existing_challenge_wrong_foreign_key_action_is_reconciled():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("PRAGMA foreign_keys=ON")
            connection.exec_driver_sql(
                "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "INSERT INTO activation_codes(id) VALUES ('activation-1')"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings ("
                "id VARCHAR(36) PRIMARY KEY, key_attestation_status VARCHAR(24) NOT NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_attestation_challenges ("
                "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
                "challenge_hash VARCHAR(64) NOT NULL UNIQUE, "
                "is_consumed BOOLEAN NOT NULL DEFAULT 0, expires_at DATETIME NOT NULL, "
                "created_at DATETIME NOT NULL, "
                "CONSTRAINT fk_challenge_activation FOREIGN KEY(activation_code_id) "
                "REFERENCES activation_codes(id) ON DELETE SET NULL)"
            )
            connection.execute(
                sa.text(
                    "INSERT INTO device_attestation_challenges "
                    "(id, activation_code_id, challenge_hash, is_consumed, expires_at, created_at) "
                    "VALUES ('challenge-1', 'activation-1', :challenge_hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
                ),
                {"challenge_hash": "c" * 64},
            )
        _upgrade(engine)
        foreign_key = sa.inspect(engine).get_foreign_keys(
            "device_attestation_challenges"
        )[0]
        assert foreign_key["referred_table"] == "activation_codes"
        assert foreign_key["referred_columns"] == ["id"]
        assert (foreign_key.get("options") or {}).get("ondelete") == "CASCADE"
        with engine.begin() as connection:
            connection.execute(
                sa.text("DELETE FROM activation_codes WHERE id='activation-1'")
            )
            assert connection.execute(
                sa.text("SELECT COUNT(*) FROM device_attestation_challenges")
            ).scalar_one() == 0
    finally:
        engine.dispose()





def test_existing_challenge_indexes_with_wrong_columns_are_reconciled():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("PRAGMA foreign_keys=ON")
            connection.exec_driver_sql(
                "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "INSERT INTO activation_codes(id) VALUES ('activation-1')"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings ("
                "id VARCHAR(36) PRIMARY KEY, key_attestation_status VARCHAR(24) NOT NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_attestation_challenges ("
                "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
                "challenge_hash VARCHAR(64) NOT NULL UNIQUE, "
                "is_consumed BOOLEAN NOT NULL DEFAULT 0, expires_at DATETIME NOT NULL, "
                "created_at DATETIME NOT NULL, "
                "FOREIGN KEY(activation_code_id) REFERENCES activation_codes(id) ON DELETE CASCADE)"
            )
            connection.execute(
                sa.text(
                    "INSERT INTO device_attestation_challenges "
                    "(id, activation_code_id, challenge_hash, is_consumed, expires_at, created_at) "
                    "VALUES ('challenge-1', 'activation-1', :challenge_hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
                ),
                {"challenge_hash": "d" * 64},
            )
            connection.exec_driver_sql(
                "CREATE INDEX ix_device_attestation_challenges_activation_code_id "
                "ON device_attestation_challenges(challenge_hash)"
            )
            connection.exec_driver_sql(
                "CREATE INDEX ix_device_attestation_challenge_activation_expiry "
                "ON device_attestation_challenges(created_at, challenge_hash)"
            )

        _upgrade(engine)
        inspector = sa.inspect(engine)
        indexes = {item["name"]: item for item in inspector.get_indexes("device_attestation_challenges")}
        assert indexes["ix_device_attestation_challenges_activation_code_id"]["column_names"] == [
            "activation_code_id"
        ]
        assert indexes["ix_device_attestation_challenge_activation_expiry"]["column_names"] == [
            "activation_code_id",
            "expires_at",
        ]
        assert bool(indexes["ix_device_attestation_challenges_activation_code_id"]["unique"]) is False
        assert bool(indexes["ix_device_attestation_challenge_activation_expiry"]["unique"]) is False
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT challenge_hash FROM device_attestation_challenges WHERE id='challenge-1'")
            ).scalar_one() == "d" * 64
    finally:
        engine.dispose()


def test_wrong_named_unique_hash_index_is_reconciled():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("PRAGMA foreign_keys=ON")
            connection.exec_driver_sql(
                "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "INSERT INTO activation_codes(id) VALUES ('activation-1')"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings ("
                "id VARCHAR(36) PRIMARY KEY, key_attestation_status VARCHAR(24) NOT NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_attestation_challenges ("
                "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
                "challenge_hash VARCHAR(64) NOT NULL, is_consumed BOOLEAN NOT NULL DEFAULT 0, "
                "expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL, "
                "FOREIGN KEY(activation_code_id) REFERENCES activation_codes(id) ON DELETE CASCADE)"
            )
            connection.execute(
                sa.text(
                    "INSERT INTO device_attestation_challenges "
                    "(id, activation_code_id, challenge_hash, is_consumed, expires_at, created_at) "
                    "VALUES ('challenge-1', 'activation-1', :challenge_hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
                ),
                {"challenge_hash": "e" * 64},
            )
            connection.exec_driver_sql(
                "CREATE INDEX uq_device_attestation_challenges_challenge_hash "
                "ON device_attestation_challenges(activation_code_id)"
            )
        _upgrade(engine)
        indexes = sa.inspect(engine).get_indexes("device_attestation_challenges")
        unique_hash_indexes = [
            item
            for item in indexes
            if item.get("name") == "uq_device_attestation_challenges_challenge_hash"
        ]
        assert len(unique_hash_indexes) == 1
        assert bool(unique_hash_indexes[0]["unique"]) is True
        assert unique_hash_indexes[0]["column_names"] == ["challenge_hash"]
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT COUNT(*) FROM device_attestation_challenges")
            ).scalar_one() == 1
    finally:
        engine.dispose()





def test_wrong_named_hash_index_removed_when_unique_constraint_exists():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("PRAGMA foreign_keys=ON")
            connection.exec_driver_sql(
                "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "INSERT INTO activation_codes(id) VALUES ('activation-1')"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_bindings ("
                "id VARCHAR(36) PRIMARY KEY, key_attestation_status VARCHAR(24) NOT NULL)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE device_attestation_challenges ("
                "id VARCHAR(36) PRIMARY KEY, activation_code_id VARCHAR(36) NOT NULL, "
                "challenge_hash VARCHAR(64) NOT NULL UNIQUE, "
                "is_consumed BOOLEAN NOT NULL DEFAULT 0, expires_at DATETIME NOT NULL, "
                "created_at DATETIME NOT NULL, "
                "FOREIGN KEY(activation_code_id) REFERENCES activation_codes(id) ON DELETE CASCADE)"
            )
            connection.exec_driver_sql(
                "CREATE INDEX uq_device_attestation_challenges_challenge_hash "
                "ON device_attestation_challenges(activation_code_id)"
            )
        _upgrade(engine)
        inspector = sa.inspect(engine)
        wrong_named = [
            item for item in inspector.get_indexes("device_attestation_challenges")
            if item.get("name") == "uq_device_attestation_challenges_challenge_hash"
        ]
        assert wrong_named == []
        assert any(
            item.get("column_names") == ["challenge_hash"]
            for item in inspector.get_unique_constraints("device_attestation_challenges")
        )
    finally:
        engine.dispose()
