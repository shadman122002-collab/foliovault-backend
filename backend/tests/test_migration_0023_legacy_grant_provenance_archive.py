"""Regression tests for the durable legacy grant provenance archive schema."""
from __future__ import annotations

import importlib.util
from datetime import datetime, timezone
from pathlib import Path
import uuid

import pytest
import sqlalchemy as sa
from alembic.migration import MigrationContext
from alembic.operations import Operations

MIGRATION_PATH = Path(__file__).resolve().parents[1] / "alembic" / "versions" / "0023_legacy_grant_provenance_archive.py"
SPEC = importlib.util.spec_from_file_location("migration_0023_legacy_grant_provenance_archive", MIGRATION_PATH)
assert SPEC is not None and SPEC.loader is not None
MIGRATION = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MIGRATION)


def _upgrade(engine) -> None:
    with engine.begin() as connection:
        MIGRATION.op = Operations(MigrationContext.configure(connection))
        MIGRATION.upgrade()


def _row(**overrides):
    now = datetime.now(timezone.utc)
    values = {
        "legacy_grant_id": str(uuid.uuid4()),
        "legacy_document_id": str(uuid.uuid4()),
        "target_document_id": str(uuid.uuid4()),
        "source_blob_key": f"documents/{uuid.uuid4()}.enc",
        "target_blob_key": f"documents/{uuid.uuid4()}.enc",
        "migration_batch_id": str(uuid.uuid4()),
        "source_revision": "0005_device_access_expiry",
        "source_schema_sha256": "a" * 64,
        "source_snapshot_sha256": "b" * 64,
        "mapping_plan_sha256": "c" * 64,
        "target_ciphertext_sha256": "d" * 64,
        "created_at": now,
        "verified_at": now,
    }
    values.update(overrides)
    return values


def test_provenance_migration_creates_expected_schema_and_is_idempotent():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        inspector = sa.inspect(engine)
        assert {item["name"] for item in inspector.get_columns("legacy_grant_provenance")} == set(MIGRATION._COLUMNS)
        assert inspector.get_pk_constraint("legacy_grant_provenance")["constrained_columns"] == ["legacy_grant_id"]
        unique_sets = {
            tuple(item.get("column_names") or ())
            for item in inspector.get_unique_constraints("legacy_grant_provenance")
        }
        assert ("target_document_id",) in unique_sets
        assert ("target_blob_key",) in unique_sets
        indexes = {item["name"]: item for item in inspector.get_indexes("legacy_grant_provenance")}
        assert indexes["ix_legacy_grant_provenance_batch"]["column_names"] == ["migration_batch_id"]
        assert indexes["ix_legacy_grant_provenance_document"]["column_names"] == ["legacy_document_id"]

        first = _row()
        with engine.begin() as connection:
            connection.execute(sa.text(
                "INSERT INTO legacy_grant_provenance "
                "(legacy_grant_id, legacy_document_id, target_document_id, source_blob_key, target_blob_key, "
                "migration_batch_id, source_revision, source_schema_sha256, source_snapshot_sha256, "
                "mapping_plan_sha256, target_ciphertext_sha256, created_at, verified_at) "
                "VALUES (:legacy_grant_id, :legacy_document_id, :target_document_id, :source_blob_key, "
                ":target_blob_key, :migration_batch_id, :source_revision, :source_schema_sha256, "
                ":source_snapshot_sha256, :mapping_plan_sha256, :target_ciphertext_sha256, :created_at, :verified_at)"
            ), first)
        _upgrade(engine)
        with engine.connect() as connection:
            assert connection.execute(
                sa.text("SELECT target_document_id FROM legacy_grant_provenance WHERE legacy_grant_id=:id"),
                {"id": first["legacy_grant_id"]},
            ).scalar_one() == first["target_document_id"]
    finally:
        engine.dispose()


@pytest.mark.parametrize(
    ("override", "message"),
    [
        ({"source_schema_sha256": "A" * 64}, "CHECK constraint failed"),
        ({"source_snapshot_sha256": "short"}, "CHECK constraint failed"),
        ({"mapping_plan_sha256": "not-a-digest".ljust(64, "0")}, "CHECK constraint failed"),
        ({"target_ciphertext_sha256": "E" * 64}, "CHECK constraint failed"),
    ],
)
def test_provenance_archive_rejects_malformed_hashes(override, message):
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        with engine.begin() as connection:
            with pytest.raises(sa.exc.IntegrityError):
                connection.execute(
                    sa.text(
                        "INSERT INTO legacy_grant_provenance "
                        "(legacy_grant_id, legacy_document_id, target_document_id, source_blob_key, target_blob_key, "
                        "migration_batch_id, source_revision, source_schema_sha256, source_snapshot_sha256, "
                        "mapping_plan_sha256, target_ciphertext_sha256, created_at, verified_at) "
                        "VALUES (:legacy_grant_id, :legacy_document_id, :target_document_id, :source_blob_key, "
                        ":target_blob_key, :migration_batch_id, :source_revision, :source_schema_sha256, "
                        ":source_snapshot_sha256, :mapping_plan_sha256, :target_ciphertext_sha256, :created_at, :verified_at)"
                    ),
                    _row(**override),
                )
    finally:
        engine.dispose()


def test_provenance_archive_enforces_one_to_one_target_document_and_object_identity():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        first = _row()
        second = _row(
            target_document_id=first["target_document_id"],
            target_blob_key=first["target_blob_key"],
        )
        with engine.begin() as connection:
            connection.execute(
                sa.text(
                    "INSERT INTO legacy_grant_provenance "
                    "(legacy_grant_id, legacy_document_id, target_document_id, source_blob_key, target_blob_key, "
                    "migration_batch_id, source_revision, source_schema_sha256, source_snapshot_sha256, "
                    "mapping_plan_sha256, target_ciphertext_sha256, created_at, verified_at) "
                    "VALUES (:legacy_grant_id, :legacy_document_id, :target_document_id, :source_blob_key, "
                    ":target_blob_key, :migration_batch_id, :source_revision, :source_schema_sha256, "
                    ":source_snapshot_sha256, :mapping_plan_sha256, :target_ciphertext_sha256, :created_at, :verified_at)"
                ),
                first,
            )
            with pytest.raises(sa.exc.IntegrityError):
                with connection.begin_nested():
                    connection.execute(
                        sa.text(
                            "INSERT INTO legacy_grant_provenance "
                            "(legacy_grant_id, legacy_document_id, target_document_id, source_blob_key, target_blob_key, "
                            "migration_batch_id, source_revision, source_schema_sha256, source_snapshot_sha256, "
                            "mapping_plan_sha256, target_ciphertext_sha256, created_at, verified_at) "
                            "VALUES (:legacy_grant_id, :legacy_document_id, :target_document_id, :source_blob_key, "
                            ":target_blob_key, :migration_batch_id, :source_revision, :source_schema_sha256, "
                            ":source_snapshot_sha256, :mapping_plan_sha256, :target_ciphertext_sha256, :created_at, :verified_at)"
                        ),
                        second,
                    )
    finally:
        engine.dispose()


def test_provenance_archive_downgrade_is_forward_only():
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        _upgrade(engine)
        with engine.begin() as connection:
            MIGRATION.op = Operations(MigrationContext.configure(connection))
            with pytest.raises(RuntimeError, match="forward-only"):
                MIGRATION.downgrade()
        assert sa.inspect(engine).has_table("legacy_grant_provenance")
    finally:
        engine.dispose()



def test_provenance_orm_metadata_matches_migration_contract():
    from app.models import LegacyGrantProvenance

    assert {column.name for column in LegacyGrantProvenance.__table__.columns} == set(MIGRATION._COLUMNS)
    indexes = {index.name: index for index in LegacyGrantProvenance.__table__.indexes}
    assert list(indexes["ix_legacy_grant_provenance_batch"].columns.keys()) == ["migration_batch_id"]
    assert list(indexes["ix_legacy_grant_provenance_document"].columns.keys()) == ["legacy_document_id"]
