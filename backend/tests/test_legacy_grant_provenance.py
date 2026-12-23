"""Tests for the idempotent legacy-grant provenance archive writer."""
from __future__ import annotations

import base64
from datetime import datetime, timezone
from dataclasses import replace
import uuid

import pytest
import sqlalchemy as sa
from sqlalchemy.orm import sessionmaker

from app.legacy_grant_copy import LegacyGrantCopyResult
from app.legacy_grant_mapping import build_legacy_grant_mapping_plan
from app.models import LegacyGrantProvenance
from app.legacy_grant_provenance import (
    LegacyGrantProvenanceConflict,
    LegacyGrantProvenanceError,
    fingerprint_legacy_grant_mapping_plan,
    record_verified_legacy_grant_provenance,
)


def _plan(reverse: bool = False):
    documents = [{
        "id": "legacy-doc",
        "title": "Contract.pdf",
        "recipient_label": "Alice",
        "owner_note": "Original",
        "blob_key": "documents/legacy-doc.enc",
        "wrapped_dek_b64": "d3JhcHBlZC1kZWs=",
        "dek_nonce_b64": "ZGVrLW5vbmNl",
        "pdf_nonce_b64": "cGRmLW5vbmNl",
        "file_size_bytes": 128,
        "page_count": 1,
        "plaintext_sha256": "a" * 64,
        "is_enabled": True,
        "created_at": "2026-01-01T00:00:00+00:00",
    }]
    grants = [
        {
            "id": "grant-alice",
            "document_id": "legacy-doc",
            "recipient_label": "Alice",
            "is_revoked": False,
            "revoked_at": None,
            "created_at": "2026-01-01T00:00:00+00:00",
        },
        {
            "id": "grant-bob",
            "document_id": "legacy-doc",
            "recipient_label": "Bob",
            "is_revoked": False,
            "revoked_at": None,
            "created_at": "2026-01-02T00:00:00+00:00",
        },
    ]
    if reverse:
        documents.reverse()
        grants.reverse()
    return build_legacy_grant_mapping_plan(
        documents=documents,
        recipient_grants=grants,
        activation_codes=(),
        device_bindings=(),
        auth_challenges=(),
        used_request_nonces=(),
    )


def _evidence(plan):
    results = []
    digests = {}
    for allocation in plan.allocations:
        status = "copied_and_verified" if allocation.requires_reencryption else "source_retained_and_verified"
        digest = "b" * 64 if allocation.requires_reencryption else "c" * 64
        results.append(LegacyGrantCopyResult(
            legacy_grant_id=allocation.legacy_grant_id,
            target_document_id=allocation.target_document_id,
            target_blob_key=allocation.target_blob_key,
            status=status,
            target_ciphertext_sha256=digest,
            target_wrapped_dek_b64=(
                allocation.wrapped_dek_b64 if not allocation.requires_reencryption
                else base64.b64encode(b"w" * 48).decode("ascii")
            ),
            target_dek_nonce_b64=(
                allocation.dek_nonce_b64 if not allocation.requires_reencryption
                else base64.b64encode(b"d" * 12).decode("ascii")
            ),
            target_pdf_nonce_b64=(
                allocation.pdf_nonce_b64 if not allocation.requires_reencryption
                else base64.b64encode(b"p" * 12).decode("ascii")
            ),
        ))
        digests[allocation.legacy_grant_id] = "b" * 64 if allocation.requires_reencryption else "c" * 64
    return tuple(results), digests


def _store():
    engine = sa.create_engine("sqlite:///:memory:")
    LegacyGrantProvenance.__table__.create(engine)
    return engine, sessionmaker(bind=engine, expire_on_commit=False)


def _write(db, plan, results, digests, **overrides):
    values = {
        "migration_batch_id": str(uuid.uuid4()),
        "source_revision": "0005_device_access_expiry",
        "source_schema_sha256": "1" * 64,
        "source_snapshot_sha256": "2" * 64,
        "mapping_plan_sha256": fingerprint_legacy_grant_mapping_plan(plan),
        "verified_at": datetime(2026, 12, 22, tzinfo=timezone.utc),
    }
    values.update(overrides)
    return record_verified_legacy_grant_provenance(
        db,
        plan=plan,
        copy_results=results,
        **values,
    )


def test_complete_verified_batch_is_archived_and_repeat_is_idempotent():
    plan = _plan()
    results, digests = _evidence(plan)
    engine, factory = _store()
    try:
        with factory() as db:
            first = _write(db, plan, results, digests)
            assert (first.inserted_count, first.already_present_count) == (2, 0)
            db.commit()

        with factory() as db:
            repeated = _write(
                db,
                plan,
                results,
                digests,
                migration_batch_id=db.execute(sa.select(LegacyGrantProvenance.migration_batch_id)).scalars().first(),
            )
            assert (repeated.inserted_count, repeated.already_present_count) == (0, 2)
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 2
            db.commit()
    finally:
        engine.dispose()


def test_provenance_writer_rejects_partial_duplicate_or_mismatched_evidence_before_writes():
    plan = _plan()
    results, digests = _evidence(plan)
    engine, factory = _store()
    try:
        with factory() as db:
            with pytest.raises(LegacyGrantProvenanceError, match="exactly cover"):
                _write(db, plan, results[:1], digests)
            with pytest.raises(LegacyGrantProvenanceError, match="duplicate"):
                _write(db, plan, results + (results[0],), digests)
            altered = (
                LegacyGrantCopyResult(
                    legacy_grant_id=results[0].legacy_grant_id,
                    target_document_id="wrong-document",
                    target_blob_key=results[0].target_blob_key,
                    status=results[0].status,
                    target_ciphertext_sha256=results[0].target_ciphertext_sha256,
                    target_wrapped_dek_b64=results[0].target_wrapped_dek_b64,
                    target_dek_nonce_b64=results[0].target_dek_nonce_b64,
                    target_pdf_nonce_b64=results[0].target_pdf_nonce_b64,
                ),
                results[1],
            )
            with pytest.raises(LegacyGrantProvenanceError, match="does not match"):
                _write(db, plan, altered, digests)
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 0
    finally:
        engine.dispose()


def test_provenance_writer_rejects_a_conflicting_retry_without_overwriting_original_evidence():
    plan = _plan()
    results, digests = _evidence(plan)
    engine, factory = _store()
    try:
        with factory() as db:
            batch_id = str(uuid.uuid4())
            first = _write(db, plan, results, digests, migration_batch_id=batch_id)
            assert first.inserted_count == 2
            db.commit()

        changed_results = tuple(
            replace(result, target_ciphertext_sha256="f" * 64)
            if result.legacy_grant_id == "grant-bob" else result
            for result in results
        )
        with factory() as db:
            with pytest.raises(LegacyGrantProvenanceConflict, match="different provenance"):
                _write(db, plan, changed_results, digests, migration_batch_id=batch_id)
            db.rollback()

        with factory() as db:
            saved = db.get(LegacyGrantProvenance, "grant-bob")
            assert saved is not None
            assert saved.target_ciphertext_sha256 == digests["grant-bob"]
    finally:
        engine.dispose()


@pytest.mark.parametrize(
    ("field", "replacement"),
    [
        ("source_schema_sha256", "A" * 64),
        ("source_snapshot_sha256", "short"),
        ("mapping_plan_sha256", "z" * 64),
        ("migration_batch_id", "not-a-uuid"),
    ],
)
def test_provenance_writer_fails_closed_on_invalid_batch_metadata(field, replacement):
    plan = _plan()
    results, digests = _evidence(plan)
    engine, factory = _store()
    try:
        with factory() as db:
            kwargs = {field: replacement}
            with pytest.raises(LegacyGrantProvenanceError):
                _write(db, plan, results, digests, **kwargs)
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 0
    finally:
        engine.dispose()


def test_provenance_writer_does_not_commit_callers_transaction():
    plan = _plan()
    results, digests = _evidence(plan)
    engine, factory = _store()
    try:
        with factory() as db:
            written = _write(db, plan, results, digests)
            assert written.inserted_count == 2
            db.rollback()

        with factory() as db:
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 0
    finally:
        engine.dispose()



def test_mapping_plan_fingerprint_is_stable_when_source_row_order_changes():
    assert fingerprint_legacy_grant_mapping_plan(_plan()) == fingerprint_legacy_grant_mapping_plan(_plan(reverse=True))


def test_provenance_writer_rejects_a_mapping_hash_for_a_different_plan():
    plan = _plan()
    results, digests = _evidence(plan)
    engine, factory = _store()
    try:
        with factory() as db:
            with pytest.raises(LegacyGrantProvenanceError, match="does not match"):
                _write(db, plan, results, digests, mapping_plan_sha256="d" * 64)
            assert db.scalar(sa.select(sa.func.count(LegacyGrantProvenance.legacy_grant_id))) == 0
    finally:
        engine.dispose()


def test_conflicting_late_archive_row_rolls_back_earlier_inserts_to_savepoint():
    plan = _plan()
    results, digests = _evidence(plan)
    batch_id = str(uuid.uuid4())
    verified_at = datetime(2026, 12, 22, tzinfo=timezone.utc)
    bob = next(item for item in plan.allocations if item.legacy_grant_id == "grant-bob")
    engine, factory = _store()
    try:
        with factory() as db:
            db.add(LegacyGrantProvenance(
                legacy_grant_id=bob.legacy_grant_id,
                legacy_document_id=bob.legacy_document_id,
                target_document_id=bob.target_document_id,
                source_blob_key=bob.source_blob_key,
                target_blob_key=bob.target_blob_key,
                migration_batch_id=batch_id,
                source_revision="0005_device_access_expiry",
                source_schema_sha256="1" * 64,
                source_snapshot_sha256="2" * 64,
                mapping_plan_sha256=fingerprint_legacy_grant_mapping_plan(plan),
                target_ciphertext_sha256="f" * 64,
                created_at=verified_at,
                verified_at=verified_at,
            ))
            db.commit()

        with factory() as db:
            with pytest.raises(LegacyGrantProvenanceConflict):
                _write(db, plan, results, digests, migration_batch_id=batch_id)
            assert db.get(LegacyGrantProvenance, "grant-alice") is None
            assert db.get(LegacyGrantProvenance, "grant-bob").target_ciphertext_sha256 == "f" * 64
            db.commit()
    finally:
        engine.dispose()
