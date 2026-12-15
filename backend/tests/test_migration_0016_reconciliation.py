"""Regression tests for the 0015 migration-lineage collision bridge."""
from __future__ import annotations

import importlib.util
from pathlib import Path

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


def _legacy_engine():
    engine = sa.create_engine("sqlite:///:memory:")
    legacy_ddl = (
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
        "CREATE TABLE auth_challenges (id VARCHAR(36) PRIMARY KEY, device_id VARCHAR(36) NOT NULL)",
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