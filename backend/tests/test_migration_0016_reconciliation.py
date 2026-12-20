"""Regression tests for the 0015 migration-lineage collision bridge."""
# These fixtures are isolated from all live databases and preserve legacy identity data.
from __future__ import annotations

import importlib.util
from pathlib import Path
import uuid

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0016_schema_bridge.py"
SPEC = importlib.util.spec_from_file_location("migration_0016_schema_bridge", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _run_bridge(engine) -> None:
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()




def _run_fingerprint_compatibility(connection) -> None:
    """Apply the forward-only 0021 compatibility revision to the open fixture schema."""
    migration_path = (
        Path(__file__).resolve().parents[1]
        / "alembic"
        / "versions"
        / "0021_device_fingerprint_compatibility.py"
    )
    spec = importlib.util.spec_from_file_location(
        "migration_0021_device_fingerprint_compatibility_in_legacy_fixture",
        migration_path,
    )
    assert spec is not None and spec.loader is not None
    migration = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(migration)
    migration.op = Operations(MigrationContext.configure(connection))
    migration.upgrade()

def _legacy_ddl():
    return (
        "CREATE TABLE alembic_version (version_num VARCHAR(32) NOT NULL PRIMARY KEY)",
        """CREATE TABLE owner_credentials (
            id VARCHAR(36) PRIMARY KEY, version INTEGER NOT NULL UNIQUE,
            password_hash TEXT NOT NULL, is_active BOOLEAN NOT NULL DEFAULT 1,
            created_at DATETIME NOT NULL, revoked_at DATETIME NULL)""",
        """CREATE TABLE owner_sessions (
            id VARCHAR(36) PRIMARY KEY, credential_id VARCHAR(36) NOT NULL,
            token_hash VARCHAR(64) NOT NULL UNIQUE, is_revoked BOOLEAN NOT NULL DEFAULT 0,
            expires_at DATETIME NOT NULL, created_at DATETIME NOT NULL,
            CONSTRAINT fk_owner_sessions_credential FOREIGN KEY(credential_id)
            REFERENCES owner_credentials(id) ON DELETE CASCADE)""",
        "CREATE TABLE recipient_grants (id VARCHAR(36) PRIMARY KEY)",
        "CREATE TABLE app_notifications (id VARCHAR(36) PRIMARY KEY)",
        """CREATE TABLE folders (
            id VARCHAR(36) PRIMARY KEY, name VARCHAR(180) NOT NULL,
            created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
            CONSTRAINT uq_folders_name UNIQUE(name))""",
        """CREATE TABLE documents (
            id VARCHAR(36) PRIMARY KEY, folder_id VARCHAR(36) NULL,
            CONSTRAINT fk_documents_folder_id_folders FOREIGN KEY(folder_id)
            REFERENCES folders(id) ON DELETE SET NULL)""",
        """CREATE TABLE activation_codes (
            id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL,
            grant_id VARCHAR(36) NOT NULL,
            CONSTRAINT fk_activation_codes_grant_id_recipient_grants
            FOREIGN KEY(grant_id) REFERENCES recipient_grants(id) ON DELETE CASCADE,
            CONSTRAINT fk_activation_codes_document FOREIGN KEY(document_id)
            REFERENCES documents(id) ON DELETE CASCADE)""",
        """CREATE TABLE device_bindings (
            id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL,
            activation_code_id VARCHAR(36) NOT NULL, grant_id VARCHAR(36) NOT NULL,
            key_fingerprint VARCHAR(64) NOT NULL, is_revoked BOOLEAN NOT NULL DEFAULT 0,
            access_expires_at DATETIME NOT NULL,
            CONSTRAINT fk_device_bindings_grant_id_recipient_grants
            FOREIGN KEY(grant_id) REFERENCES recipient_grants(id) ON DELETE CASCADE,
            CONSTRAINT fk_device_bindings_document FOREIGN KEY(document_id)
            REFERENCES documents(id) ON DELETE CASCADE)""",
        "CREATE UNIQUE INDEX uq_device_bindings_one_active_per_grant ON device_bindings(grant_id) WHERE is_revoked=0",
        """CREATE TABLE auth_challenges (
            id VARCHAR(36) PRIMARY KEY, device_id VARCHAR(36) NOT NULL,
            grant_id VARCHAR(36) NOT NULL,
            CONSTRAINT fk_auth_challenges_device FOREIGN KEY(device_id)
            REFERENCES device_bindings(id) ON DELETE CASCADE,
            CONSTRAINT fk_auth_challenges_grant FOREIGN KEY(grant_id)
            REFERENCES recipient_grants(id) ON DELETE CASCADE)""",
        "CREATE TABLE used_request_nonces (id VARCHAR(36) PRIMARY KEY, device_id VARCHAR(36) NOT NULL)",
        """CREATE TABLE chat_conversations (
            id VARCHAR(36) PRIMARY KEY, grant_id VARCHAR(36) NOT NULL,
            is_closed BOOLEAN NOT NULL DEFAULT 0, created_at DATETIME NOT NULL,
            updated_at DATETIME NOT NULL, owner_last_active_at DATETIME NULL,
            recipient_last_active_at DATETIME NULL,
            CONSTRAINT chat_conversations_grant_id_fkey FOREIGN KEY(grant_id)
            REFERENCES recipient_grants(id) ON DELETE CASCADE,
            CONSTRAINT uq_chat_conversations_grant UNIQUE(grant_id))""",
        """CREATE TABLE chat_message_requests (
            id VARCHAR(36) PRIMARY KEY, conversation_id VARCHAR(36) NOT NULL,
            grant_id VARCHAR(36) NOT NULL, status VARCHAR(24) NOT NULL DEFAULT 'pending',
            initial_message VARCHAR NOT NULL, created_at DATETIME NOT NULL,
            decided_at DATETIME NULL,
            CONSTRAINT fk_cmr_conversation FOREIGN KEY(conversation_id)
            REFERENCES chat_conversations(id) ON DELETE CASCADE,
            CONSTRAINT fk_cmr_grant FOREIGN KEY(grant_id)
            REFERENCES recipient_grants(id) ON DELETE CASCADE)""",
        """CREATE TABLE chat_messages (
            id VARCHAR(36) PRIMARY KEY, conversation_id VARCHAR(36) NOT NULL,
            message_request_id VARCHAR(36) NULL, sender_role VARCHAR(16) NOT NULL,
            sender_label VARCHAR(120) NOT NULL, body TEXT NOT NULL,
            moderation_status VARCHAR(24) NOT NULL DEFAULT 'approved',
            moderation_reason VARCHAR(120) NULL, read_at DATETIME NULL,
            created_at DATETIME NOT NULL,
            CONSTRAINT fk_cm_conversation FOREIGN KEY(conversation_id)
            REFERENCES chat_conversations(id) ON DELETE CASCADE,
            CONSTRAINT fk_cm_request FOREIGN KEY(message_request_id)
            REFERENCES chat_message_requests(id) ON DELETE SET NULL)""",
        """CREATE TABLE chat_moderation_states (
            id VARCHAR(36) PRIMARY KEY, grant_id VARCHAR(36) NOT NULL,
            sender_role VARCHAR(16) NOT NULL, violation_count INTEGER NOT NULL DEFAULT 0,
            permanently_banned BOOLEAN NOT NULL DEFAULT 0, last_violation_at DATETIME NULL,
            created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
            device_key_fingerprint VARCHAR(64) NULL,
            CONSTRAINT chat_moderation_states_grant_id_fkey FOREIGN KEY(grant_id)
            REFERENCES recipient_grants(id) ON DELETE CASCADE,
            CONSTRAINT uq_chat_moderation_grant_role UNIQUE(grant_id,sender_role))""",
        """CREATE TABLE renewal_requests (
            id VARCHAR(36) PRIMARY KEY, grant_id VARCHAR(36) NOT NULL,
            device_id VARCHAR(36) NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
            requested_at DATETIME NOT NULL, decided_at DATETIME NULL, decided_by VARCHAR(16) NULL,
            CONSTRAINT fk_rr_grant FOREIGN KEY(grant_id)
            REFERENCES recipient_grants(id) ON DELETE CASCADE,
            CONSTRAINT fk_rr_device FOREIGN KEY(device_id)
            REFERENCES device_bindings(id) ON DELETE CASCADE)""",
    )


def _legacy_engine():
    engine = sa.create_engine("sqlite:///:memory:")
    with engine.begin() as connection:
        for statement in _legacy_ddl():
            connection.exec_driver_sql(statement)
        connection.exec_driver_sql(
            "INSERT INTO alembic_version(version_num) VALUES ('0015_capture_policy_state')"
        )
        # This row is the only live application-data row in the known staging fixture.
        connection.exec_driver_sql(
            "INSERT INTO owner_credentials(id,version,password_hash,created_at) "
            "VALUES ('owner-1',1,'preserve-this-hash',CURRENT_TIMESTAMP)"
        )
    return engine


def _production_0005_engine():
    """Model the 10-table production 0005_device_access_expiry catalog shape."""
    engine = sa.create_engine("sqlite:///:memory:")
    statements = (
        "CREATE TABLE access_events (id VARCHAR(36) PRIMARY KEY)",
        "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL, grant_id VARCHAR(36) NOT NULL)",
        "CREATE TABLE alembic_version (version_num VARCHAR(32) NOT NULL)",
        "CREATE TABLE auth_challenges (id VARCHAR(36) PRIMARY KEY, device_id VARCHAR(36) NOT NULL, document_id VARCHAR(36) NOT NULL, grant_id VARCHAR(36) NOT NULL)",
        "CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL, activation_code_id VARCHAR(36) NOT NULL, grant_id VARCHAR(36) NOT NULL, access_expires_at DATETIME NOT NULL)",
        "CREATE TABLE documents (id VARCHAR(36) PRIMARY KEY, title VARCHAR(180) NOT NULL, recipient_label VARCHAR(120) NOT NULL, blob_key VARCHAR(255) NOT NULL)",
        "CREATE TABLE owner_credentials (id VARCHAR(36) PRIMARY KEY)",
        "CREATE TABLE owner_sessions (id VARCHAR(36) PRIMARY KEY, credential_id VARCHAR(36) NOT NULL)",
        "CREATE TABLE recipient_grants (id VARCHAR(36) PRIMARY KEY, document_id VARCHAR(36) NOT NULL)",
        "CREATE TABLE used_request_nonces (id VARCHAR(36) PRIMARY KEY, device_id VARCHAR(36) NOT NULL)",
    )
    with engine.begin() as connection:
        for statement in statements:
            connection.exec_driver_sql(statement)
    return engine


def test_production_0005_lineage_aborts_before_ddl_when_current_core_tables_are_absent():
    engine = _production_0005_engine()
    try:
        inspector = sa.inspect(engine)
        before_tables = set(inspector.get_table_names())
        before_document_columns = {
            column["name"] for column in inspector.get_columns("documents")
        }

        with pytest.raises(
            RuntimeError,
            match=(
                "required core tables are absent: folders, chat_conversations, "
                "chat_message_requests, chat_messages, chat_moderation_states, renewal_requests"
            ),
        ):
            _run_bridge(engine)

        inspector = sa.inspect(engine)
        assert set(inspector.get_table_names()) == before_tables
        assert {
            column["name"] for column in inspector.get_columns("documents")
        } == before_document_columns
        assert not inspector.has_table("global_device_bans")
        assert not inspector.has_table("storage_quota_locks")
    finally:
        engine.dispose()


def test_legacy_lineage_is_reconciled_without_dropping_legacy_tables_or_owner():
    engine = _legacy_engine()
    _run_bridge(engine)
    inspector = sa.inspect(engine)

    # Legacy 0015 may still have Alembic's default VARCHAR(32), but the
    # current 0021 revision ID is longer and must be recordable after upgrade.
    version_column = next(
        item for item in inspector.get_columns("alembic_version")
        if item["name"] == "version_num"
    )
    assert version_column["type"].length == 128
    with engine.begin() as connection:
        connection.execute(
            sa.text("UPDATE alembic_version SET version_num = :revision"),
            {"revision": "0021_device_fingerprint_compatibility"},
        )
        assert connection.execute(
            sa.text("SELECT version_num FROM alembic_version")
        ).scalar_one() == "0021_device_fingerprint_compatibility"

    expected_tables = {
        "global_device_bans", "security_audit_events", "document_preparations",
        "prepared_pages", "prepared_page_cleanups", "chat_reports",
        "vault_notifications", "source_blob_cleanups", "storage_quota_locks",
    }
    assert expected_tables <= set(inspector.get_table_names())
    assert {"recipient_grants", "app_notifications"} <= set(inspector.get_table_names())

    legacy_fingerprint = next(
        item for item in inspector.get_columns("device_bindings")
        if item["name"] == "key_fingerprint"
    )
    assert legacy_fingerprint["type"].length == 64

    document_columns = {column["name"] for column in inspector.get_columns("documents")}
    assert {
        "is_recipient_banned", "recipient_banned_at", "recipient_ban_reason",
        "global_ban_recovery_fingerprint",
    } <= document_columns
    assert "required_key_fingerprint" in {
        column["name"] for column in inspector.get_columns("activation_codes")
    }

    for table, column in (
        ("activation_codes", "grant_id"),
        ("auth_challenges", "grant_id"),
        ("device_bindings", "grant_id"),
        ("device_bindings", "access_expires_at"),
        ("chat_message_requests", "grant_id"),
        ("chat_message_requests", "initial_message"),
        ("renewal_requests", "grant_id"),
    ):
        assert next(item for item in inspector.get_columns(table) if item["name"] == column)["nullable"]

    for table in ("chat_conversations", "chat_moderation_states"):
        grant_fk = next(
            item for item in inspector.get_foreign_keys(table)
            if item["constrained_columns"] == ["grant_id"]
        )
        assert grant_fk["referred_table"] == "device_bindings"

    renewal_columns = {item["name"]: item for item in inspector.get_columns("renewal_requests")}
    assert renewal_columns["document_id"]["nullable"] is False
    assert renewal_columns["decision_deadline"]["nullable"] is False
    # Enable SQLite FK checks after the batch-alter migration has completed.
    # The old fixture only inserted a challenge referencing a nonexistent device;
    # SQLite's default FK-off mode let that invalid insert pass.
    with engine.connect() as connection:
        connection.exec_driver_sql("PRAGMA foreign_keys=ON")
        connection.commit()
        assert connection.exec_driver_sql("PRAGMA foreign_keys").scalar_one() == 1

    with engine.begin() as connection:
        connection.execute(
            sa.text("INSERT INTO documents (id, folder_id) VALUES ('document-1', NULL)")
        )
        connection.execute(
            sa.text(
                "INSERT INTO activation_codes (id, document_id, grant_id) "
                "VALUES ('activation-1', 'document-1', NULL)"
            )
        )
        connection.execute(
            sa.text(
                "INSERT INTO device_bindings "
                "(id, document_id, activation_code_id, grant_id, key_fingerprint, "
                "is_revoked, access_expires_at) "
                "VALUES ('device-1', 'document-1', 'activation-1', NULL, "
                "'0123456789ABCDEF', 0, NULL)"
            )
        )
        connection.execute(
            sa.text(
                "INSERT INTO auth_challenges (id, device_id, grant_id) "
                "VALUES ('challenge-without-legacy-grant', 'device-1', NULL)"
            )
        )
        assert connection.execute(
            sa.text(
                "SELECT COUNT(*) FROM auth_challenges "
                "WHERE id='challenge-without-legacy-grant' AND grant_id IS NULL"
            )
        ).scalar_one() == 1
        assert connection.execute(
            sa.text("SELECT password_hash FROM owner_credentials WHERE id='owner-1'")
        ).scalar_one() == "preserve-this-hash"
    engine.dispose()


def test_legacy_security_rows_abort_before_any_schema_change():
    engine = _legacy_engine()
    with engine.begin() as connection:
        connection.exec_driver_sql(
            "CREATE TABLE device_policy_states (id VARCHAR(36) PRIMARY KEY)"
        )
        connection.exec_driver_sql(
            "INSERT INTO device_policy_states(id) VALUES ('legacy-ban-state')"
        )

    with pytest.raises(RuntimeError, match="device_policy_states.*contains 1 row"):
        _run_bridge(engine)

    inspector = sa.inspect(engine)
    assert "is_recipient_banned" not in {
        item["name"] for item in inspector.get_columns("documents")
    }
    assert not inspector.has_table("global_device_bans")
    engine.dispose()


def test_current_canonical_schema_accepts_the_bridge_as_a_noop_compatibility_step():
    database_module = pytest.importorskip("app.database")
    from app import models  # noqa: F401
    from app import chat_models  # noqa: F401
    from app.models import Document
    from sqlalchemy.orm import Session

    Base = database_module.Base
    engine = sa.create_engine("sqlite:///:memory:")
    Base.metadata.create_all(bind=engine)
    with Session(engine) as session:
        session.add(
            Document(
                id="canonical-document",
                title="Already migrated",
                recipient_label="Recipient",
                owner_note="",
                blob_key="documents/already-migrated.enc",
                wrapped_dek_b64="wrapped",
                dek_nonce_b64="nonce",
                pdf_nonce_b64="nonce",
                file_size_bytes=128,
                page_count=1,
                plaintext_sha256="a" * 64,
            )
        )
        session.commit()
    _run_bridge(engine)
    inspector = sa.inspect(engine)
    assert inspector.has_table("global_device_bans")
    assert inspector.has_table("vault_notifications")
    with engine.connect() as connection:
        assert connection.execute(
            sa.text("SELECT COUNT(*) FROM storage_quota_locks WHERE id=1")
        ).scalar_one() == 1
        assert connection.execute(
            sa.text("SELECT COUNT(*) FROM documents WHERE id='canonical-document'")
        ).scalar_one() == 1
    engine.dispose()


def test_recipient_grants_table_alone_marks_legacy_lineage():
    engine = sa.create_engine("sqlite:///:memory:")
    with engine.begin() as connection:
        connection.exec_driver_sql("CREATE TABLE recipient_grants (id VARCHAR(36) PRIMARY KEY)")
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        assert MIGRATION._is_legacy_lineage() is True
    engine.dispose()


def test_bridge_is_forward_only():
    with pytest.raises(RuntimeError, match="forward-only"):
        MIGRATION.downgrade()


def test_legacy_lineage_bridge_executes_on_postgresql():
    from app.database import engine as configured_engine

    if configured_engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL legacy-schema bridge test")

    schema = f"folio_0016_{uuid.uuid4().hex}"
    with configured_engine.connect() as connection:
        connection.exec_driver_sql(f'CREATE SCHEMA "{schema}"')
        connection.commit()
        try:
            connection.exec_driver_sql(f'SET search_path TO "{schema}"')
            connection.commit()

            for statement in _legacy_ddl():
                postgres_statement = (
                    statement
                    .replace("DATETIME", "TIMESTAMP")
                    .replace("is_active BOOLEAN NOT NULL DEFAULT 1", "is_active BOOLEAN NOT NULL DEFAULT TRUE")
                    .replace("is_revoked BOOLEAN NOT NULL DEFAULT 0", "is_revoked BOOLEAN NOT NULL DEFAULT FALSE")
                    .replace("is_closed BOOLEAN NOT NULL DEFAULT 0", "is_closed BOOLEAN NOT NULL DEFAULT FALSE")
                    .replace("permanently_banned BOOLEAN NOT NULL DEFAULT 0", "permanently_banned BOOLEAN NOT NULL DEFAULT FALSE")
                    .replace("is_revoked=0", "is_revoked=FALSE")
                )
                connection.exec_driver_sql(postgres_statement)
            connection.exec_driver_sql(
                "INSERT INTO alembic_version(version_num) VALUES ('0015_capture_policy_state')"
            )
            connection.exec_driver_sql(
                "INSERT INTO owner_credentials(id,version,password_hash,created_at) "
                "VALUES ('owner-1',1,'preserve-this-hash',CURRENT_TIMESTAMP)"
            )
            connection.commit()

            # Run the real revision body against the isolated legacy PostgreSQL schema.
            MIGRATION.op = Operations(MigrationContext.configure(connection))
            MIGRATION.upgrade()
            connection.commit()

            inspector = sa.inspect(connection)
            version_column = next(
                item for item in inspector.get_columns("alembic_version")
                if item["name"] == "version_num"
            )
            assert version_column["type"].length == 128
            expected_tables = {
                "global_device_bans", "security_audit_events", "document_preparations",
                "prepared_pages", "prepared_page_cleanups", "chat_reports",
                "vault_notifications", "source_blob_cleanups", "storage_quota_locks",
            }
            assert expected_tables <= set(inspector.get_table_names())
            legacy_fingerprint = next(
                item for item in inspector.get_columns("device_bindings")
                if item["name"] == "key_fingerprint"
            )
            assert legacy_fingerprint["type"].length == 64

            for table in ("chat_conversations", "chat_moderation_states"):
                grant_fk = next(
                    item for item in inspector.get_foreign_keys(table)
                    if item["constrained_columns"] == ["grant_id"]
                )
                assert grant_fk["referred_table"] == "device_bindings"

            challenge_grant = next(
                item for item in inspector.get_columns("auth_challenges")
                if item["name"] == "grant_id"
            )
            assert challenge_grant["nullable"] is True
            assert connection.execute(
                sa.text("SELECT password_hash FROM owner_credentials WHERE id='owner-1'")
            ).scalar_one() == "preserve-this-hash"

            # Exercise the migrated nullable legacy grant field with real PostgreSQL FKs.
            connection.execute(
                sa.text(
                    "INSERT INTO documents (id, folder_id, global_ban_recovery_fingerprint) "
                    "VALUES ('document-1', NULL, '0123456789ABCDEF')"
                )
            )
            connection.execute(
                sa.text(
                    "INSERT INTO activation_codes (id, document_id, grant_id, required_key_fingerprint) "
                    "VALUES ('activation-1', 'document-1', NULL, '0123456789ABCDEF')"
                )
            )
            connection.execute(
                sa.text(
                    "INSERT INTO device_bindings "
                    "(id, document_id, activation_code_id, grant_id, key_fingerprint, "
                    "is_revoked, access_expires_at) "
                    "VALUES ('device-1', 'document-1', 'activation-1', NULL, "
                    "'0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF', FALSE, NULL)"
                )
            )
            connection.execute(
                sa.text(
                    "INSERT INTO auth_challenges (id, device_id, grant_id) "
                    "VALUES ('challenge-without-legacy-grant', 'device-1', NULL)"
                )
            )
            assert connection.execute(
                sa.text(
                    "SELECT COUNT(*) FROM auth_challenges "
                    "WHERE id='challenge-without-legacy-grant' AND grant_id IS NULL"
                )
            ).scalar_one() == 1
            connection.execute(
                sa.text(
                    "INSERT INTO chat_moderation_states "
                    "(id, grant_id, sender_role, created_at, updated_at, device_key_fingerprint) "
                    "VALUES ('moderation-defaults', 'device-1', 'recipient', "
                    "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, "
                    "'0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF')"
                )
            )
            moderation_defaults = connection.execute(
                sa.text(
                    "SELECT violation_count, permanently_banned "
                    "FROM chat_moderation_states WHERE id='moderation-defaults'"
                )
            ).one()
            assert moderation_defaults.violation_count == 0
            assert moderation_defaults.permanently_banned is False
            connection.execute(
                sa.text(
                    "INSERT INTO global_device_bans "
                    "(id, key_fingerprint, reason, banned_at) "
                    "VALUES ('legacy-ban', '0123456789ABCDEF', 'legacy fixture', CURRENT_TIMESTAMP)"
                )
            )
            connection.execute(
                sa.text(
                    "INSERT INTO security_audit_events "
                    "(id, event_type, subject_type, subject_id, key_fingerprint, reason, created_at) "
                    "VALUES ('legacy-audit', 'LEGACY_FIXTURE', 'device_key', 'device-1', "
                    "'0123456789ABCDEF', 'legacy fingerprint width regression', CURRENT_TIMESTAMP)"
                )
            )
            connection.commit()

            # Apply 0021 after the legacy 0016 bridge, covering the actual
            # PostgreSQL compatibility path rather than only a fresh canonical chain.
            _run_fingerprint_compatibility(connection)
            connection.commit()
            # Match Alembic's final version-stamp update for the 37-character ID.
            connection.execute(
                sa.text(
                    "UPDATE alembic_version SET version_num = :revision "
                    "WHERE version_num = '0015_capture_policy_state'"
                ),
                {"revision": "0021_device_fingerprint_compatibility"},
            )
            connection.commit()
            assert connection.execute(
                sa.text("SELECT version_num FROM alembic_version")
            ).scalar_one() == "0021_device_fingerprint_compatibility"
            inspector = sa.inspect(connection)
            fingerprint_columns = {
                ("device_bindings", "key_fingerprint"),
                ("global_device_bans", "key_fingerprint"),
                ("security_audit_events", "key_fingerprint"),
                ("documents", "global_ban_recovery_fingerprint"),
                ("activation_codes", "required_key_fingerprint"),
                ("chat_moderation_states", "device_key_fingerprint"),
            }
            for table, column in fingerprint_columns:
                definition = next(
                    item for item in inspector.get_columns(table) if item["name"] == column
                )
                assert isinstance(definition["type"], sa.String)
                assert definition["type"].length == 64

            assert connection.execute(
                sa.text("SELECT key_fingerprint FROM global_device_bans WHERE id='legacy-ban'")
            ).scalar_one() == "0123456789ABCDEF"
            assert connection.execute(
                sa.text("SELECT key_fingerprint FROM security_audit_events WHERE id='legacy-audit'")
            ).scalar_one() == "0123456789ABCDEF"
            assert connection.execute(
                sa.text("SELECT global_ban_recovery_fingerprint FROM documents WHERE id='document-1'")
            ).scalar_one() == "0123456789ABCDEF"
            assert connection.execute(
                sa.text("SELECT required_key_fingerprint FROM activation_codes WHERE id='activation-1'")
            ).scalar_one() == "0123456789ABCDEF"
            assert connection.execute(
                sa.text("SELECT key_fingerprint FROM device_bindings WHERE id='device-1'")
            ).scalar_one() == "0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF"
            assert connection.execute(
                sa.text("SELECT device_key_fingerprint FROM chat_moderation_states WHERE id='moderation-defaults'")
            ).scalar_one() == "0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF"
        finally:
            connection.rollback()
            connection.exec_driver_sql("SET search_path TO public")
            connection.commit()
            connection.exec_driver_sql(f'DROP SCHEMA IF EXISTS "{schema}" CASCADE')
            connection.commit()



@pytest.mark.parametrize(
    ("table", "insert_sql"),
    [
        (
            "recipient_grants",
            "INSERT INTO recipient_grants(id) VALUES ('legacy-grant')",
        ),
        (
            "documents",
            "INSERT INTO documents(id, folder_id) VALUES ('legacy-document', NULL)",
        ),
        (
            "activation_codes",
            "INSERT INTO activation_codes(id, document_id, grant_id) "
            "VALUES ('legacy-activation', 'legacy-document', 'legacy-grant')",
        ),
        (
            "device_bindings",
            "INSERT INTO device_bindings "
            "(id, document_id, activation_code_id, grant_id, key_fingerprint, "
            "is_revoked, access_expires_at) VALUES "
            "('legacy-device', 'legacy-document', 'legacy-activation', "
            "'legacy-grant', '0123456789ABCDEF', 0, CURRENT_TIMESTAMP)",
        ),
        (
            "auth_challenges",
            "INSERT INTO auth_challenges(id, device_id, grant_id) "
            "VALUES ('legacy-challenge', 'legacy-device', 'legacy-grant')",
        ),
        (
            "used_request_nonces",
            "INSERT INTO used_request_nonces(id, device_id) "
            "VALUES ('legacy-nonce', 'legacy-device')",
        ),
    ],
)
def test_populated_legacy_authorization_tables_refuse_reconciliation_before_ddl(
    table: str,
    insert_sql: str,
):
    """Never transform a populated legacy authorization table by guessing its identity map."""
    engine = _legacy_engine()
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql(insert_sql)

        with pytest.raises(
            RuntimeError,
            match=rf"legacy table '{table}' contains 1 row",
        ):
            _run_bridge(engine)

        inspector = sa.inspect(engine)
        assert "is_recipient_banned" not in {
            item["name"] for item in inspector.get_columns("documents")
        }
        assert not inspector.has_table("global_device_bans")
        assert "recipient_grants" in inspector.get_table_names()
    finally:
        engine.dispose()


@pytest.mark.parametrize(
    ("existing_target", "existing_ondelete"),
    [
        ("id", "SET NULL"),
        ("alt_id", "CASCADE"),
    ],
)
def test_ensure_foreign_key_reconciles_referred_column_and_ondelete(
    existing_target: str,
    existing_ondelete: str,
):
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            connection.exec_driver_sql("PRAGMA foreign_keys=ON")
            connection.exec_driver_sql(
                "CREATE TABLE parent (id VARCHAR(36) PRIMARY KEY, alt_id VARCHAR(36) UNIQUE)"
            )
            connection.exec_driver_sql(
                "INSERT INTO parent(id, alt_id) VALUES ('parent-id', 'parent-alt')"
            )
            connection.exec_driver_sql(
                "CREATE TABLE child (id VARCHAR(36) PRIMARY KEY, parent_ref VARCHAR(36), "
                f"CONSTRAINT fk_child_parent FOREIGN KEY(parent_ref) REFERENCES parent({existing_target}) "
                f"ON DELETE {existing_ondelete})"
            )
            if existing_target == "id":
                connection.exec_driver_sql(
                    "INSERT INTO child(id, parent_ref) VALUES ('child-id', 'parent-id')"
                )
            MIGRATION.op = Operations(MigrationContext.configure(connection))
            MIGRATION._ensure_foreign_key(
                "child",
                "parent_ref",
                "parent",
                "fk_child_parent_ref_parent",
                ondelete="CASCADE",
            )
            # Repeating reconciliation must be a no-op rather than creating duplicate FKs.
            MIGRATION._ensure_foreign_key(
                "child",
                "parent_ref",
                "parent",
                "fk_child_parent_ref_parent",
                ondelete="CASCADE",
            )

        inspector = sa.inspect(engine)
        foreign_keys = inspector.get_foreign_keys("child")
        assert len(foreign_keys) == 1
        assert foreign_keys[0]["referred_table"] == "parent"
        assert foreign_keys[0]["referred_columns"] == ["id"]
        assert (foreign_keys[0].get("options") or {}).get("ondelete", "").upper() == "CASCADE"
        with engine.begin() as connection:
            child_count = connection.execute(
                sa.text("SELECT COUNT(*) FROM child")
            ).scalar_one()
            assert child_count == (1 if existing_target == "id" else 0)
            if child_count:
                assert connection.execute(
                    sa.text("SELECT parent_ref FROM child WHERE id='child-id'")
                ).scalar_one() == "parent-id"
                connection.execute(sa.text("DELETE FROM parent WHERE id='parent-id'"))
                assert connection.execute(
                    sa.text("SELECT COUNT(*) FROM child")
                ).scalar_one() == 0
    finally:
        engine.dispose()


