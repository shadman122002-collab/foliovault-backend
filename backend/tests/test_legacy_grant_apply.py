"""Transactional tests for verified legacy-grant SQL row application."""
from __future__ import annotations

from datetime import datetime, timezone
import uuid
import base64

import pytest
import sqlalchemy as sa
from sqlalchemy.orm import sessionmaker

from app.database import Base
from app.legacy_grant_apply import LegacyGrantApplyError, apply_legacy_grant_target_rows
from app.legacy_grant_copy import LegacyGrantCopyResult
from app.legacy_grant_mapping import build_legacy_grant_mapping_plan
from app.legacy_grant_materializer import build_legacy_grant_target_rows
from app.models import Document


def _source_snapshot():
    now = datetime(2026, 12, 22, tzinfo=timezone.utc)
    documents = [{
        "id": "legacy-doc",
        "title": "Original",
        "recipient_label": "Alice",
        "owner_note": "Source note",
        "blob_key": "documents/legacy-doc.enc",
        "wrapped_dek_b64": "YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFh",
        "dek_nonce_b64": "MDEyMzQ1Njc4OWFi",
        "pdf_nonce_b64": "MDEyMzQ1Njc4OWFi",
        "file_size_bytes": 128,
        "page_count": 1,
        "plaintext_sha256": "a" * 64,
        "is_enabled": True,
        "created_at": now,
    }]
    grants = [
        {"id": "grant-alice", "document_id": "legacy-doc", "recipient_label": "Alice", "is_revoked": False, "revoked_at": None, "created_at": now},
        {"id": "grant-bob", "document_id": "legacy-doc", "recipient_label": "Bob", "is_revoked": False, "revoked_at": None, "created_at": now},
    ]
    return {
        "documents": documents,
        "recipient_grants": grants,
        "activation_codes": [],
        "device_bindings": [],
        "auth_challenges": [],
        "used_request_nonces": [],
    }


def _target_rows(snapshot):
    plan = build_legacy_grant_mapping_plan(
        documents=snapshot["documents"],
        recipient_grants=snapshot["recipient_grants"],
        activation_codes=snapshot["activation_codes"],
        device_bindings=snapshot["device_bindings"],
        auth_challenges=snapshot["auth_challenges"],
        used_request_nonces=snapshot["used_request_nonces"],
    )
    results = []
    for allocation in plan.allocations:
        if allocation.requires_reencryption:
            digest = "d" * 64
            wrapped = base64.b64encode(b"w" * 48).decode("ascii")
            dek_nonce = __import__("base64").b64encode(b"n" * 12).decode("ascii")
            pdf_nonce = __import__("base64").b64encode(b"p" * 12).decode("ascii")
            status = "copied_and_verified"
        else:
            digest = "c" * 64
            wrapped = allocation.wrapped_dek_b64
            dek_nonce = allocation.dek_nonce_b64
            pdf_nonce = allocation.pdf_nonce_b64
            status = "source_retained_and_verified"
        results.append(LegacyGrantCopyResult(
            legacy_grant_id=allocation.legacy_grant_id,
            target_document_id=allocation.target_document_id,
            target_blob_key=allocation.target_blob_key,
            status=status,
            target_ciphertext_sha256=digest,
            target_wrapped_dek_b64=wrapped,
            target_dek_nonce_b64=dek_nonce,
            target_pdf_nonce_b64=pdf_nonce,
        ))
    target = build_legacy_grant_target_rows(
        plan=plan,
        source_rows=snapshot,
        copy_results=tuple(results),
    )
    return plan, target


def _database():
    engine = sa.create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    return engine, sessionmaker(bind=engine, expire_on_commit=False)


def _seed_keeper(db, snapshot):
    source = snapshot["documents"][0]
    db.add(Document(
        id=source["id"],
        folder_id=None,
        title=source["title"],
        recipient_label=source["recipient_label"],
        owner_note=source["owner_note"],
        blob_key=source["blob_key"],
        wrapped_dek_b64=source["wrapped_dek_b64"],
        dek_nonce_b64=source["dek_nonce_b64"],
        pdf_nonce_b64=source["pdf_nonce_b64"],
        file_size_bytes=source["file_size_bytes"],
        page_count=source["page_count"],
        plaintext_sha256=source["plaintext_sha256"],
        is_enabled=source["is_enabled"],
        is_recipient_banned=False,
        created_at=source["created_at"],
    ))
    db.flush()


def test_apply_updates_keeper_and_inserts_one_independent_document_per_clone():
    snapshot = _source_snapshot()
    _plan, target = _target_rows(snapshot)
    engine, factory = _database()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            result = apply_legacy_grant_target_rows(
                db,
                current_source_rows=snapshot,
                target_rows=target,
            )
            assert result.inserted_documents == 1
            assert result.updated_documents == 1
            assert all(value == 0 for value in result.updated_rows.values())
            db.commit()

        with factory() as db:
            rows = db.scalars(sa.select(Document).order_by(Document.recipient_label)).all()
            assert len(rows) == 2
            assert {row.recipient_label for row in rows} == {"Alice", "Bob"}
            assert len({row.blob_key for row in rows}) == 2
            assert len({row.wrapped_dek_b64 for row in rows}) == 2
    finally:
        engine.dispose()


def test_apply_rejects_stale_source_snapshot_before_any_target_write():
    snapshot = _source_snapshot()
    _plan, target = _target_rows(snapshot)
    changed = {**snapshot, "recipient_grants": [dict(row) for row in snapshot["recipient_grants"]]}
    changed["recipient_grants"][1]["is_revoked"] = True
    engine, factory = _database()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            with pytest.raises(LegacyGrantApplyError, match="changed after materialization"):
                apply_legacy_grant_target_rows(
                    db,
                    current_source_rows=changed,
                    target_rows=target,
                )
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            db.rollback()
    finally:
        engine.dispose()


def test_apply_rolls_back_keeper_update_when_later_clone_insert_fails():
    snapshot = _source_snapshot()
    _plan, target = _target_rows(snapshot)
    clone = next(row for row in target.documents if row["id"] != "legacy-doc")
    engine, factory = _database()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            db.execute(sa.text(
                "CREATE TRIGGER fail_legacy_clone BEFORE INSERT ON documents "
                f"WHEN NEW.id = '{clone['id']}' BEGIN SELECT RAISE(ABORT, 'injected clone failure'); END"
            ))
            db.commit()

        with factory() as db:
            with pytest.raises(sa.exc.IntegrityError, match="injected clone failure"):
                apply_legacy_grant_target_rows(
                    db,
                    current_source_rows=snapshot,
                    target_rows=target,
                )
            keeper = db.get(Document, "legacy-doc")
            assert keeper.recipient_label == "Alice"
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            db.commit()
    finally:
        engine.dispose()


def test_apply_rejects_active_device_collisions_before_sql_writes():
    snapshot = _source_snapshot()
    _plan, target = _target_rows(snapshot)
    bad = target.__class__(
        **{
            **target.__dict__,
            "activation_codes": (
                {
                    "id": "missing-code",
                    "document_id": target.documents[0]["id"],
                    "code_hash": "a" * 64,
                    "activation_ref": "REF-MISSING-1",
                    "is_consumed": False,
                    "is_invalidated": False,
                    "expires_at": datetime(2026, 12, 23, tzinfo=timezone.utc),
                    "created_at": datetime(2026, 12, 22, tzinfo=timezone.utc),
                },
                {
                    "id": "missing-code-2",
                    "document_id": target.documents[0]["id"],
                    "code_hash": "b" * 64,
                    "activation_ref": "REF-MISSING-2",
                    "is_consumed": False,
                    "is_invalidated": False,
                    "expires_at": datetime(2026, 12, 23, tzinfo=timezone.utc),
                    "created_at": datetime(2026, 12, 22, tzinfo=timezone.utc),
                },
            ),
            "device_bindings": (
                {
                    "id": str(uuid.uuid4()),
                    "document_id": target.documents[0]["id"],
                    "activation_code_id": "missing-code",
                    "is_revoked": False,
                },
                {
                    "id": str(uuid.uuid4()),
                    "document_id": target.documents[0]["id"],
                    "activation_code_id": "missing-code-2",
                    "is_revoked": False,
                },
            ),
        }
    )
    engine, factory = _database()
    try:
        with factory() as db:
            _seed_keeper(db, snapshot)
            with pytest.raises(LegacyGrantApplyError, match="multiple active devices"):
                apply_legacy_grant_target_rows(
                    db,
                    current_source_rows=snapshot,
                    target_rows=bad,
                )
            assert db.scalar(sa.select(sa.func.count(Document.id))) == 1
            db.rollback()
    finally:
        engine.dispose()
