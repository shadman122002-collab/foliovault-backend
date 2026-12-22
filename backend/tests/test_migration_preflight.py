from alembic.config import Config
from alembic.script import ScriptDirectory
import pytest
from sqlalchemy import create_engine, inspect, text

from app.migration_preflight import (
    UnsupportedDatabaseLineage,
    verify_supported_database_lineage,
)


def _script_directory():
    from pathlib import Path

    backend_root = Path(__file__).resolve().parents[1]
    config = Config(str(backend_root / "alembic.ini"))
    config.set_main_option("script_location", str(backend_root / "alembic"))
    return ScriptDirectory.from_config(config)


def _create_version_table(connection, revisions=()):
    connection.execute(text(
        "CREATE TABLE alembic_version (version_num VARCHAR(64) NOT NULL PRIMARY KEY)"
    ))
    for revision in revisions:
        connection.execute(
            text("INSERT INTO alembic_version (version_num) VALUES (:revision)"),
            {"revision": revision},
        )


def test_lineage_preflight_accepts_new_database_without_version_table():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, _script_directory()) == ()
            assert "alembic_version" not in inspect(connection).get_table_names()
    finally:
        engine.dispose()


def test_lineage_preflight_accepts_empty_version_table():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection)
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, _script_directory()) == ()
    finally:
        engine.dispose()


def test_lineage_preflight_accepts_a_revision_in_the_current_source_graph():
    engine = create_engine("sqlite:///:memory:")
    script_directory = _script_directory()
    known_head = script_directory.get_heads()[0]
    try:
        with engine.begin() as connection:
            _create_version_table(connection, [known_head])
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, script_directory) == (known_head,)
    finally:
        engine.dispose()


def test_lineage_preflight_accepts_the_restored_legacy_revision_when_database_is_empty():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection, ["0005_device_access_expiry"])
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, _script_directory()) == (
                "0005_device_access_expiry",
            )
            assert inspect(connection).get_table_names() == ["alembic_version"]
    finally:
        engine.dispose()


def test_lineage_preflight_rejects_populated_legacy_production_before_any_ddl():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection, ["0005_device_access_expiry"])
            connection.exec_driver_sql(
                "CREATE TABLE documents (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE recipient_grants (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql("INSERT INTO documents(id) VALUES ('doc-1')")
            connection.exec_driver_sql("INSERT INTO recipient_grants(id) VALUES ('grant-1')")
        with engine.connect() as connection:
            with pytest.raises(
                UnsupportedDatabaseLineage,
                match="legacy RecipientGrant migration lineage.*recipient_grants=1.*documents=1",
            ):
                verify_supported_database_lineage(connection, _script_directory())
            # The guard remains strictly read-only, before the first migration DDL.
            assert connection.execute(
                text("SELECT version_num FROM alembic_version")
            ).scalar_one() == "0005_device_access_expiry"
            assert connection.execute(text("SELECT COUNT(*) FROM documents")).scalar_one() == 1
            assert connection.execute(text("SELECT COUNT(*) FROM recipient_grants")).scalar_one() == 1
            assert set(inspect(connection).get_table_names()) == {
                "alembic_version", "documents", "recipient_grants"
            }
    finally:
        engine.dispose()


def test_lineage_preflight_still_rejects_a_revision_unknown_to_all_branches():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection, ["9999_unrecognized_revision"])
        with engine.connect() as connection:
            with pytest.raises(
                UnsupportedDatabaseLineage,
                match="9999_unrecognized_revision.*Refusing to run migrations",
            ):
                verify_supported_database_lineage(connection, _script_directory())
    finally:
        engine.dispose()


def test_legacy_recipient_grant_and_current_preparation_revisions_merge_to_one_head():
    script_directory = _script_directory()
    assert script_directory.get_heads() == ["0025_legacy_lineage_schema_reconciliation"]

    merge = script_directory.get_revision("0006_merge_legacy_and_preparation_lineages")
    assert merge is not None
    assert set(merge.down_revision) == {
        "0005_document_preparation",
        "0005_device_access_expiry",
    }

    for revision in (
        "0003_recipient_grants",
        "0004_access_events",
        "0005_device_access_expiry",
        "0005_document_preparation",
    ):
        assert script_directory.get_revision(revision) is not None


def test_lineage_preflight_rejects_legacy_grant_rows_even_after_graph_merge():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection, ["0015_capture_policy_state"])
            connection.exec_driver_sql(
                "CREATE TABLE recipient_grants (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY, grant_id VARCHAR(36))"
            )
            connection.exec_driver_sql("INSERT INTO recipient_grants(id) VALUES ('legacy-grant')")
            connection.exec_driver_sql(
                "INSERT INTO activation_codes(id, grant_id) VALUES ('activation-1', 'legacy-grant')"
            )
        with engine.connect() as connection:
            with pytest.raises(
                UnsupportedDatabaseLineage,
                match="contains data from the restored legacy RecipientGrant migration lineage.*recipient_grants=1",
            ):
                verify_supported_database_lineage(connection, _script_directory())
            assert connection.execute(
                text("SELECT version_num FROM alembic_version")
            ).scalar_one() == "0015_capture_policy_state"
            assert connection.execute(
                text("SELECT grant_id FROM activation_codes WHERE id='activation-1'")
            ).scalar_one() == "legacy-grant"
    finally:
        engine.dispose()


def test_lineage_preflight_allows_canonical_documents_with_empty_legacy_compatibility_schema():
    engine = create_engine("sqlite:///:memory:")
    try:
        with engine.begin() as connection:
            _create_version_table(connection, ["0025_legacy_lineage_schema_reconciliation"])
            connection.exec_driver_sql(
                "CREATE TABLE documents (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE recipient_grants (id VARCHAR(36) PRIMARY KEY)"
            )
            connection.exec_driver_sql(
                "CREATE TABLE activation_codes (id VARCHAR(36) PRIMARY KEY, grant_id VARCHAR(36) NULL)"
            )
            connection.exec_driver_sql("INSERT INTO documents(id) VALUES ('current-doc')")
        with engine.connect() as connection:
            assert verify_supported_database_lineage(connection, _script_directory()) == (
                "0025_legacy_lineage_schema_reconciliation",
            )
            assert connection.execute(text("SELECT COUNT(*) FROM documents")).scalar_one() == 1
            assert connection.execute(text("SELECT COUNT(*) FROM recipient_grants")).scalar_one() == 0
    finally:
        engine.dispose()
