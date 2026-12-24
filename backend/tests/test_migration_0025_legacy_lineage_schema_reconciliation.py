"""Schema-only reconciliation for databases stamped before the legacy graph was restored."""
from __future__ import annotations

import importlib.util
from datetime import datetime, timedelta, timezone
from pathlib import Path

import sqlalchemy as sa
from sqlalchemy.orm import Session

from app.database import Base
from app import models  # noqa: F401
from app import chat_models  # noqa: F401
from app.models import ActivationCode, AuthChallenge, DeviceBinding, Document


MIGRATION_PATH = (
    Path(__file__).resolve().parents[1]
    / "alembic"
    / "versions"
    / "0025_legacy_lineage_schema_reconciliation.py"
)
SPEC = importlib.util.spec_from_file_location(
    "migration_0025_legacy_lineage_schema_reconciliation",
    MIGRATION_PATH,
)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _run(engine) -> None:
    from alembic.migration import MigrationContext
    from alembic.operations import Operations

    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def test_0025_adds_only_empty_compatibility_schema_and_preserves_live_canonical_rows():
    engine = sa.create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    now = datetime.now(timezone.utc)
    try:
        with Session(engine) as db:
            document = Document(
                id="doc-1",
                title="Existing canonical document",
                recipient_label="Recipient",
                owner_note="Preserve me",
                blob_key="documents/doc-1.enc",
                wrapped_dek_b64="wrapped-dek",
                dek_nonce_b64="nonce",
                pdf_nonce_b64="nonce",
                file_size_bytes=128,
                page_count=1,
                plaintext_sha256="a" * 64,
                is_enabled=True,
                created_at=now,
            )
            activation = ActivationCode(
                id="activation-1",
                document_id=document.id,
                code_hash="b" * 64,
                activation_ref="REF00000000000000000001",
                is_consumed=False,
                is_invalidated=False,
                expires_at=now + timedelta(hours=24),
                created_at=now,
            )
            device = DeviceBinding(
                id="device-1",
                document_id=document.id,
                activation_code_id=activation.id,
                activation_ref=activation.activation_ref,
                public_key_spki_b64="public-key",
                key_fingerprint="c" * 64,
                key_algorithm="EC_P256_SHA256",
                key_security_level="SOFTWARE",
                device_label="Existing recipient",
                is_revoked=False,
                access_expires_at=now + timedelta(hours=24),
                created_at=now,
            )
            challenge = AuthChallenge(
                id="challenge-1",
                device_id=device.id,
                document_id=document.id,
                nonce_b64="d" * 44,
                is_used=False,
                expires_at=now + timedelta(minutes=5),
                created_at=now,
            )
            db.add_all([document, activation, device, challenge])
            db.commit()

        assert not sa.inspect(engine).has_table("recipient_grants")
        _run(engine)
        _run(engine)  # idempotent validation when schema already exists

        inspector = sa.inspect(engine)
        assert inspector.has_table("recipient_grants")
        assert {item["name"] for item in inspector.get_columns("recipient_grants")} == {
            "id", "document_id", "recipient_label", "is_revoked", "revoked_at", "created_at"
        }

        for table in ("activation_codes", "device_bindings", "auth_challenges"):
            columns = {item["name"]: item for item in inspector.get_columns(table)}
            assert columns["grant_id"]["nullable"] is True
            assert isinstance(columns["grant_id"]["type"], sa.String)
            assert columns["grant_id"]["type"].length == 36
            foreign_keys = [
                item for item in inspector.get_foreign_keys(table)
                if item["constrained_columns"] == ["grant_id"]
            ]
            assert len(foreign_keys) == 1
            assert foreign_keys[0]["referred_table"] == "recipient_grants"
            assert foreign_keys[0]["referred_columns"] == ["id"]
            assert (foreign_keys[0].get("options") or {}).get("ondelete", "").upper() == "CASCADE"
            indexes = {item["name"]: item for item in inspector.get_indexes(table)}
            assert indexes[f"ix_{table}_grant_id"]["column_names"] == ["grant_id"]

        with Session(engine) as db:
            assert db.query(Document).count() == 1
            assert db.query(ActivationCode).count() == 1
            assert db.query(DeviceBinding).count() == 1
            assert db.query(AuthChallenge).count() == 1
            assert db.query(models.LegacyGrantProvenance).count() == 0
            assert db.query(Document).one().owner_note == "Preserve me"
            assert db.query(ActivationCode).one().code_hash == "b" * 64
            assert db.query(DeviceBinding).one().key_fingerprint == "c" * 64
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT COUNT(*) FROM recipient_grants")
            ).scalar_one() == 0
            for table in ("activation_codes", "device_bindings", "auth_challenges"):
                assert connection.execute(
                    sa.text(f"SELECT COUNT(*) FROM {table} WHERE grant_id IS NOT NULL")
                ).scalar_one() == 0
    finally:
        engine.dispose()


def test_0025_refuses_an_incomplete_existing_recipient_grants_table_before_column_changes():
    engine = sa.create_engine("sqlite:///:memory:")
    with engine.begin() as connection:
        connection.exec_driver_sql("CREATE TABLE documents (id VARCHAR(36) PRIMARY KEY)")
        connection.exec_driver_sql("CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY)")
        connection.exec_driver_sql("CREATE TABLE device_bindings (id VARCHAR(36) PRIMARY KEY)")
        connection.exec_driver_sql("CREATE TABLE auth_challenges (id VARCHAR(36) PRIMARY KEY)")
        connection.exec_driver_sql("CREATE TABLE recipient_grants (id VARCHAR(36) PRIMARY KEY)")
    try:
        from alembic.migration import MigrationContext
        from alembic.operations import Operations

        with engine.begin() as connection:
            MIGRATION.op = Operations(MigrationContext.configure(connection))
            import pytest
            with pytest.raises(RuntimeError, match="recipient_grants table is incomplete"):
                MIGRATION.upgrade()
        for table in ("activation_codes", "device_bindings", "auth_challenges"):
            assert "grant_id" not in {
                item["name"] for item in sa.inspect(engine).get_columns(table)
            }
    finally:
        engine.dispose()


def test_0025_downgrade_is_forward_only():
    import pytest

    with pytest.raises(RuntimeError, match="forward-only"):
        MIGRATION.downgrade()
