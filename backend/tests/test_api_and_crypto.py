import asyncio
import base64
import hashlib
from concurrent.futures import ThreadPoolExecutor
from threading import Barrier
from datetime import datetime, timedelta, timezone
from io import BytesIO
import os
from pathlib import Path
import sys
import uuid

from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat
from fastapi.testclient import TestClient
from PIL import Image, ImageChops
from pydantic import ValidationError
import pypdfium2 as pdfium
import pytest
from sqlalchemy import func, select
from sqlalchemy.exc import SQLAlchemyError
from sqlalchemy.orm import Session

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app.config import Settings, get_settings  # noqa: E402
from app.crypto import (  # noqa: E402
    build_canonical_request_payload,
    build_challenge_signing_payload,
    decrypt_pdf_envelope,
    decrypt_prepared_page_png,
    encrypt_pdf_envelope,
    encrypt_prepared_page_png,
    hash_owner_secret,
    issue_access_token,
    hash_session_token,
    verify_owner_secret,
    wipe_bytearray,
)
from app.database import Base, SessionLocal, engine  # noqa: E402
from app import mfa as mfa_module  # noqa: E402
from app.chat_models import ChatConversation, ChatMessageRequest  # noqa: E402
from app import main as main_module  # noqa: E402
from app.main import app, limiter  # noqa: E402
from app.storage import get_blob_store as build_blob_store  # noqa: E402
from app.source_blob_cleanup import (  # noqa: E402
    StorageQuotaExceeded,
    StorageQuotaUnavailable,
    lock_storage_capacity,
    process_source_blob_cleanup,
    record_managed_storage_write,
)
from app.security import enforce_device_request_freshness  # noqa: E402
from app.models import (  # noqa: E402
    AccessEvent,
    ActivationCode,
    DeviceBinding,
    DeviceAttestationChallenge,
    Document,
    Folder,
    GlobalDeviceBan,
    DocumentPreparation,
    OwnerCredential,
    OwnerMfaRecoveryCode,
    OwnerSession,
    RenewalRequest,
    PreparedPage,
    PreparedPageCleanup,
    SourceBlobCleanup,
    StorageQuotaLock,
    SecurityAuditEvent,
    VaultNotification,
)


def test_wipe_bytearray_overwrites_sensitive_bytes_without_resizing():
    payload = bytearray(b"private-pdf-content")
    original_length = len(payload)

    wipe_bytearray(payload)

    assert len(payload) == original_length
    assert payload == bytes(original_length)


def test_wipe_bytearray_rejects_immutable_input():
    with pytest.raises(TypeError, match="must be a bytearray"):
        wipe_bytearray(b"immutable")


def _make_sample_pdf(num_pages: int = 2) -> bytes:
    """Create a valid minimal PDF using Pillow or hand-built cross-reference table."""
    pages_obj_ids = []
    objects = []
    # 1: Catalog, 2: Pages
    objects.append(b"1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
    kids = " ".join(f"{3 + i * 2} 0 R" for i in range(num_pages))
    objects.append(f"2 0 obj\n<< /Type /Pages /Kids [{kids}] /Count {num_pages} >>\nendobj\n".encode("ascii"))

    for i in range(num_pages):
        page_id = 3 + i * 2
        content_id = page_id + 1
        stream = f"BT /F1 18 Tf 72 720 Td (FolioVault Test Page {i + 1}) Tj ET\n".encode("ascii")
        objects.append(
            f"{page_id} 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
            f"/Contents {content_id} 0 R /Resources << >> >>\nendobj\n".encode("ascii")
        )
        objects.append(
            f"{content_id} 0 obj\n<< /Length {len(stream)} >>\nstream\n".encode("ascii")
            + stream
            + b"endstream\nendobj\n"
        )
        pages_obj_ids.append(page_id)

    buf = bytearray(b"%PDF-1.4\n")
    offsets = [0]
    for obj in objects:
        offsets.append(len(buf))
        buf.extend(obj)

    xref_pos = len(buf)
    buf.extend(f"xref\n0 {len(offsets)}\n0000000000 65535 f \n".encode("ascii"))
    for off in offsets[1:]:
        buf.extend(f"{off:010d} 00000 n \n".encode("ascii"))
    buf.extend(
        f"trailer\n<< /Size {len(offsets)} /Root 1 0 R >>\nstartxref\n{xref_pos}\n%%EOF\n".encode("ascii")
    )
    return bytes(buf)


def _generate_ec_keypair():
    private_key = ec.generate_private_key(ec.SECP256R1())
    spki_b64 = base64.b64encode(
        private_key.public_key().public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    ).decode("ascii")
    return private_key, spki_b64


def _sign_pop_headers(
    private_key: ec.EllipticCurvePrivateKey,
    device_id: str,
    raw_token: str,
    method: str,
    path: str,
    query_items: list[tuple[str, str]] | None = None,
    timestamp_override: int | None = None,
    nonce_override: str | None = None,
) -> dict[str, str]:
    ts = str(timestamp_override if timestamp_override is not None else int(datetime.now(timezone.utc).timestamp()))
    nonce = nonce_override or uuid.uuid4().hex
    payload = build_canonical_request_payload(
        method=method,
        path=path,
        query_items=query_items or [],
        device_id=device_id,
        raw_token=raw_token,
        timestamp_str=ts,
        nonce=nonce,
    )
    sig = base64.b64encode(private_key.sign(payload, ec.ECDSA(hashes.SHA256()))).decode("ascii")
    return {
        "Authorization": f"Bearer {raw_token}",
        "X-Device-Id": device_id,
        "X-Request-Timestamp": ts,
        "X-Request-Nonce": nonce,
        "X-Request-Signature": sig,
    }


@pytest.fixture(autouse=True)
def clean_env_and_db(tmp_path, monkeypatch):
    monkeypatch.setenv("ENV", "test")
    monkeypatch.setenv("OWNER_BOOTSTRAP_SECRET", "Correct-Horse-Battery-Staple-2026!")
    monkeypatch.setenv("MASTER_ENCRYPTION_KEY", base64.b64encode(b"\x11" * 32).decode("ascii"))
    monkeypatch.setenv("ACTIVATION_HMAC_PEPPER", "test-pepper-secret-value")
    monkeypatch.setenv("TOKEN_SIGNING_SECRET", "test-jwt-signing-secret-value-32chars")
    monkeypatch.setenv("LOCAL_STORAGE_DIR", str(tmp_path / "blobs"))
    monkeypatch.setenv("RATE_LIMIT_ENABLED", "false")
    get_settings.cache_clear()
    original_limiter_enabled = limiter.enabled
    limiter.enabled = False

    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield
    Base.metadata.drop_all(bind=engine)
    limiter.enabled = original_limiter_enabled


def _owner_login(client: TestClient, passphrase: str = "Correct-Horse-Battery-Staple-2026!") -> str:
    res = client.post("/api/v1/owner/auth/login", json={"passphrase": passphrase})
    assert res.status_code == 200
    return res.json()["session_token"]


def _upload_and_issue_code(client: TestClient, owner_token: str, pages: int = 2):
    pdf_bytes = _make_sample_pdf(pages)
    up = client.post(
        "/api/v1/owner/documents",
        headers={"Authorization": f"Bearer {owner_token}"},
        files={"file": ("secret_brief.pdf", pdf_bytes, "application/pdf")},
        data={
            "title": "Q4 Confidential Brief",
            "recipient_label": "Alex Rivera",
            "owner_note": "Read only.",
        },
    )
    assert up.status_code == 201
    doc_id = up.json()["document_id"]
    assert up.json()["page_count"] == pages

    code_res = client.post(
        f"/api/v1/owner/documents/{doc_id}/activation-code",
        headers={"Authorization": f"Bearer {owner_token}"},
    )
    assert code_res.status_code == 200
    return doc_id, code_res.json()["activation_code"], code_res.json()["activation_ref"], pdf_bytes


def test_owner_upload_zeroizes_mutable_source_pdf_after_encryption(monkeypatch):
    captured_buffers = []
    original_encrypt = main_module.encrypt_pdf_envelope

    def capture_buffer_and_encrypt(plaintext, *args, **kwargs):
        assert isinstance(plaintext, bytearray)
        captured_buffers.append(plaintext)
        return original_encrypt(plaintext, *args, **kwargs)

    monkeypatch.setattr(main_module, "encrypt_pdf_envelope", capture_buffer_and_encrypt)
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        _upload_and_issue_code(client, owner_token, pages=1)

    assert len(captured_buffers) == 1
    assert captured_buffers[0] == bytes(len(captured_buffers[0]))


def test_owner_audit_history_is_paginated_and_clear_preserves_access_state():
    with TestClient(app) as client:
        assert client.get("/api/v1/owner/audit-events").status_code == 401
        assert client.delete("/api/v1/owner/audit-events").status_code == 401

        owner_token = _owner_login(client)
        auth = {"Authorization": f"Bearer {owner_token}"}
        now = datetime.now(timezone.utc)
        seeded_ids = []
        with SessionLocal() as db:
            for index in range(3):
                event = SecurityAuditEvent(
                    event_type=f"TEST_AUDIT_{index}",
                    subject_type="test",
                    subject_id=str(uuid.uuid4()),
                    reason=f"Pagination fixture {index}",
                    created_at=now + timedelta(seconds=index + 1),
                )
                db.add(event)
                db.flush()
                seeded_ids.append(event.id)
            db.commit()

            before_documents = db.scalar(select(func.count(Document.id))) or 0
            before_bindings = db.scalar(select(func.count(DeviceBinding.id))) or 0
            before_sessions = db.scalar(
                select(func.count(OwnerSession.id)).where(OwnerSession.is_revoked.is_(False))
            ) or 0
            before_renewals = db.scalar(select(func.count(RenewalRequest.id))) or 0
            before_audits = db.scalar(select(func.count(SecurityAuditEvent.id))) or 0

        first_page = client.get("/api/v1/owner/audit-events?limit=2&offset=0", headers=auth)
        second_page = client.get("/api/v1/owner/audit-events?limit=2&offset=2", headers=auth)
        assert first_page.status_code == 200
        assert second_page.status_code == 200
        assert [item["id"] for item in first_page.json()] == list(reversed(seeded_ids[1:]))
        assert second_page.json()[0]["id"] == seeded_ids[0]
        assert client.get("/api/v1/owner/audit-events?limit=201", headers=auth).status_code == 422

        cleared = client.delete("/api/v1/owner/audit-events", headers=auth)
        assert cleared.status_code == 200
        assert cleared.json()["status"] == "cleared"
        assert cleared.json()["affected_records"] == before_audits

        remaining = client.get("/api/v1/owner/audit-events", headers=auth)
        assert remaining.status_code == 200
        assert len(remaining.json()) == 1
        assert remaining.json()[0]["event_type"] == "AUDIT_HISTORY_CLEARED"
        assert str(before_audits) in remaining.json()[0]["reason"]

        # Clearing audit rows must not change documents, grants, renewals or Owner sessions.
        assert client.get("/api/v1/owner/documents", headers=auth).status_code == 200
        with SessionLocal() as db:
            assert (db.scalar(select(func.count(Document.id))) or 0) == before_documents
            assert (db.scalar(select(func.count(DeviceBinding.id))) or 0) == before_bindings
            assert (
                db.scalar(
                    select(func.count(OwnerSession.id)).where(OwnerSession.is_revoked.is_(False))
                ) or 0
            ) == before_sessions
            assert (db.scalar(select(func.count(RenewalRequest.id))) or 0) == before_renewals
            audit_rows = db.scalars(select(SecurityAuditEvent)).all()
            assert len(audit_rows) == 1
            assert audit_rows[0].event_type == "AUDIT_HISTORY_CLEARED"


def test_owner_access_history_logs_activation_and_document_open_and_clear_does_not_revoke_access():
    with TestClient(app) as client:
        assert client.get("/api/v1/owner/access-history").status_code == 401
        assert client.delete("/api/v1/owner/access-history").status_code == 401

        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()

        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "Access history test device",
            },
        )
        assert activation.status_code == 200
        device_id = activation.json()["device_id"]

        metadata_path = f"/api/v1/documents/{document_id}"
        opened = client.get(
            metadata_path,
            headers=_sign_pop_headers(
                private_key,
                device_id,
                activation.json()["access_token"],
                "GET",
                metadata_path,
            ),
        )
        assert opened.status_code == 200

        first_page = client.get(
            "/api/v1/owner/access-history?limit=1&offset=0",
            headers=owner_headers,
        )
        second_page = client.get(
            "/api/v1/owner/access-history?limit=1&offset=1",
            headers=owner_headers,
        )
        assert first_page.status_code == 200
        assert second_page.status_code == 200
        assert first_page.json()["total_count"] == 2
        assert second_page.json()["total_count"] == 2
        entries = first_page.json()["events"] + second_page.json()["events"]
        assert len(entries) == 2
        assert {item["event_type"] for item in entries} == {"device_activated", "document_opened"}
        assert all(item["document_id"] == document_id for item in entries)
        assert all(item["device_id"] == device_id for item in entries)
        assert all(item["document_title"] == "Q4 Confidential Brief" for item in entries)
        assert all(item["recipient_label"] == "Alex Rivera" for item in entries)

        with SessionLocal() as db:
            audit_count_before = db.scalar(select(func.count(SecurityAuditEvent.id))) or 0

        cleared = client.delete("/api/v1/owner/access-history", headers=owner_headers)
        assert cleared.status_code == 200
        assert cleared.json() == {
            "status": "access_history_cleared",
            "deleted_count": 2,
        }

        empty_history = client.get("/api/v1/owner/access-history", headers=owner_headers)
        assert empty_history.status_code == 200
        assert empty_history.json()["total_count"] == 0
        assert empty_history.json()["events"] == []

        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None and device.is_revoked is False
            document = db.get(Document, document_id)
            assert document is not None and document.is_enabled is True
            assert (db.scalar(select(func.count(SecurityAuditEvent.id))) or 0) == audit_count_before + 1
            clear_audit = db.scalar(
                select(SecurityAuditEvent).where(
                    SecurityAuditEvent.event_type == "ACCESS_HISTORY_CLEARED"
                )
            )
            assert clear_audit is not None
            assert clear_audit.owner_session_id is not None
            assert "2 PDF access-history record(s)" in clear_audit.reason
            assert (db.scalar(select(func.count(AccessEvent.id))) or 0) == 0


def test_aes_gcm_envelope_encryption_and_tamper_rejection():
    master_key = os.urandom(32)
    doc_id = str(uuid.uuid4())
    plaintext = _make_sample_pdf(1)

    env = encrypt_pdf_envelope(plaintext, master_key, doc_id)
    assert env.ciphertext != plaintext

    decrypted = decrypt_pdf_envelope(
        ciphertext=env.ciphertext,
        wrapped_dek_b64=env.wrapped_dek_b64,
        dek_nonce_b64=env.dek_nonce_b64,
        pdf_nonce_b64=env.pdf_nonce_b64,
        master_key=master_key,
        document_id=doc_id,
    )
    assert decrypted == plaintext

    tampered = bytearray(env.ciphertext)
    tampered[0] ^= 0xFF
    with pytest.raises(ValueError):
        decrypt_pdf_envelope(
            ciphertext=bytes(tampered),
            wrapped_dek_b64=env.wrapped_dek_b64,
            dek_nonce_b64=env.dek_nonce_b64,
            pdf_nonce_b64=env.pdf_nonce_b64,
            master_key=master_key,
            document_id=doc_id,
        )


def test_owner_bootstrap_never_overwrites_db_and_rotates_atomically(monkeypatch):
    # Fails closed when no bootstrap secret configured
    monkeypatch.delenv("OWNER_BOOTSTRAP_SECRET", raising=False)
    monkeypatch.delenv("OWNER_BOOTSTRAP_SECRET_HASH", raising=False)
    get_settings.cache_clear()
    with TestClient(app) as client:
        fail_res = client.post("/api/v1/owner/auth/login", json={"passphrase": "anything-long-enough"})
        assert fail_res.status_code == 503

    # Configure bootstrap secret, login, and rotate credential
    monkeypatch.setenv("OWNER_BOOTSTRAP_SECRET", "Initial-Bootstrap-Secret-2026!")
    get_settings.cache_clear()
    with TestClient(app) as client:
        token1 = _owner_login(client, "Initial-Bootstrap-Secret-2026!")
        rot = client.post(
            "/api/v1/owner/auth/rotate",
            headers={"Authorization": f"Bearer {token1}"},
            json={
                "current_passphrase": "Initial-Bootstrap-Secret-2026!",
                "new_passphrase": "Rotated-Strong-Passphrase-2026!",
            },
        )
        assert rot.status_code == 200
        token2 = rot.json()["session_token"]
        assert rot.json()["credential_version"] == 2

        # Old token must be immediately revoked by transactional rotation
        old_use = client.get("/api/v1/owner/documents", headers={"Authorization": f"Bearer {token1}"})
        assert old_use.status_code == 401

        # New token works
        new_use = client.get("/api/v1/owner/documents", headers={"Authorization": f"Bearer {token2}"})
        assert new_use.status_code == 200

    # Simulate restart with original env bootstrap secret still set -> MUST NOT overwrite rotated DB credential
    monkeypatch.setenv("OWNER_BOOTSTRAP_SECRET", "Initial-Bootstrap-Secret-2026!")
    get_settings.cache_clear()
    with TestClient(app) as client:
        assert client.post("/api/v1/owner/auth/login", json={"passphrase": "Initial-Bootstrap-Secret-2026!"}).status_code == 401
        token3 = _owner_login(client, "Rotated-Strong-Passphrase-2026!")
        assert client.post("/api/v1/owner/auth/logout", headers={"Authorization": f"Bearer {token3}"}).status_code == 200
        assert client.get("/api/v1/owner/documents", headers={"Authorization": f"Bearer {token3}"}).status_code == 401

    with SessionLocal() as db:
        audit_types = {
            event.event_type
            for event in db.scalars(select(SecurityAuditEvent)).all()
        }
        assert "OWNER_LOGIN_SUCCEEDED" in audit_types
        assert "OWNER_LOGIN_FAILED" in audit_types
        assert "OWNER_CREDENTIAL_ROTATED" in audit_types
        assert "OWNER_LOGOUT" in audit_types





def test_postgres_concurrent_owner_credential_rotations_allow_only_one_winner():
    if engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL credential-rotation serialization test")

    initial = "Correct-Horse-Battery-Staple-2026!"
    first_new = "First-Rotated-Passphrase-2026!"
    second_new = "Second-Rotated-Passphrase-2026!"

    with TestClient(app) as client:
        token = _owner_login(client, initial)
        barrier = Barrier(3)

        def rotate(new_passphrase: str):
            barrier.wait(timeout=20)
            return client.post(
                "/api/v1/owner/auth/rotate",
                headers={"Authorization": f"Bearer {token}"},
                json={
                    "current_passphrase": initial,
                    "new_passphrase": new_passphrase,
                },
            )

        with ThreadPoolExecutor(max_workers=2) as pool:
            first = pool.submit(rotate, first_new)
            second = pool.submit(rotate, second_new)
            barrier.wait(timeout=20)
            responses = [first.result(timeout=45), second.result(timeout=45)]

        assert sorted(response.status_code for response in responses) == [200, 401]
        success = next(response for response in responses if response.status_code == 200)
        loser = next(response for response in responses if response.status_code == 401)
        assert loser.json()["detail"]["code"] in {"OWNER_SESSION_REVOKED", "OWNER_CREDENTIAL_REVOKED"}
        assert success.json()["credential_version"] == 2

        with SessionLocal() as db:
            active_credentials = db.scalars(
                select(OwnerCredential).where(OwnerCredential.is_active.is_(True))
            ).all()
            assert len(active_credentials) == 1
            assert active_credentials[0].version == 2
            active_hash = active_credentials[0].password_hash
            active_sessions = db.scalars(
                select(OwnerSession).where(OwnerSession.is_revoked.is_(False))
            ).all()
            assert len(active_sessions) == 1
            assert active_sessions[0].credential_id == active_credentials[0].id

        first_won = verify_owner_secret(first_new, active_hash)
        second_won = verify_owner_secret(second_new, active_hash)
        assert first_won != second_won
        winner_passphrase = first_new if first_won else second_new
        winner_login = client.post(
            "/api/v1/owner/auth/login",
            json={"passphrase": winner_passphrase},
        )
        assert winner_login.status_code == 200


def test_owner_session_has_fixed_24_hour_expiry_and_rejects_expired_token():
    with TestClient(app) as client:
        issued_before = datetime.now(timezone.utc)
        token = _owner_login(client)
        issued_after = datetime.now(timezone.utc)

        with SessionLocal() as db:
            session = db.scalar(
                select(OwnerSession).order_by(OwnerSession.created_at.desc())
            )
            assert session is not None
            expected_min = issued_before + timedelta(hours=24)
            expected_max = issued_after + timedelta(hours=24)
            actual_expiry = session.expires_at
            if actual_expiry.tzinfo is None:
                actual_expiry = actual_expiry.replace(tzinfo=timezone.utc)
            assert expected_min <= actual_expiry <= expected_max

            # Simulate the 24-hour boundary having elapsed without waiting a day.
            session.expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            db.commit()

        expired_use = client.get(
            "/api/v1/owner/documents",
            headers={"Authorization": f"Bearer {token}"},
        )
        assert expired_use.status_code == 401
        assert expired_use.json()["detail"]["code"] == "OWNER_SESSION_EXPIRED"

        # Expiry must also prevent privileged session-management actions.
        expired_rotation = client.post(
            "/api/v1/owner/auth/rotate",
            headers={"Authorization": f"Bearer {token}"},
            json={
                "current_passphrase": "Correct-Horse-Battery-Staple-2026!",
                "new_passphrase": "Another-Strong-Passphrase-2026!",
            },
        )
        assert expired_rotation.status_code == 401
        assert expired_rotation.json()["detail"]["code"] == "OWNER_SESSION_EXPIRED"


def test_activation_reuse_rejection_and_hashed_code_storage():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, superseded_code, _, _ = _upload_and_issue_code(client, owner_token)
        replacement = client.post(
            f"/api/v1/owner/documents/{doc_id}/activation-code",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert replacement.status_code == 200
        code = replacement.json()["activation_code"]

        with SessionLocal() as db:
            stored = db.scalar(
                select(ActivationCode)
                .where(ActivationCode.document_id == doc_id)
                .order_by(ActivationCode.created_at.asc())
                .limit(1)
            )
            assert stored is not None
            assert stored.code_hash != code
            invalidation_audit = db.scalar(
                select(SecurityAuditEvent).where(
                    SecurityAuditEvent.event_type == "ACTIVATION_CODE_INVALIDATED",
                    SecurityAuditEvent.subject_id == stored.id,
                )
            )
            assert invalidation_audit is not None
            assert invalidation_audit.owner_session_id is not None

        _, old_spki = _generate_ec_keypair()
        superseded = client.post(
            "/api/v1/activate",
            json={
                "activation_code": superseded_code,
                "public_key_spki_b64": old_spki,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Superseded Code Device",
            },
        )
        assert superseded.status_code == 409
        assert superseded.json()["detail"]["code"] == "CODE_SUPERSEDED"

        _, spki1 = _generate_ec_keypair()
        act1 = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code,
                "public_key_spki_b64": spki1,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Pixel 9",
            },
        )
        assert act1.status_code == 200
        assert act1.json()["key_security_level"] == "UNKNOWN"  # Client-supplied hardware labels are not attestation evidence.

        # Second activation attempt with same code must be rejected (409)
        _, spki2 = _generate_ec_keypair()
        act2 = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code,
                "public_key_spki_b64": spki2,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "Attacker Phone",
            },
        )
        assert act2.status_code == 409


def test_one_active_device_per_document_and_independent_document_grants():
    with TestClient(app) as client:
        owner_token = _owner_login(client)

        # Document A gets its own device grant.
        doc_a, code_a, _, _ = _upload_and_issue_code(client, owner_token)
        private_a, public_a = _generate_ec_keypair()
        act_a = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code_a,
                "public_key_spki_b64": public_a,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Recipient A device",
            },
        )
        assert act_a.status_code == 200
        device_a = act_a.json()["device_id"]
        token_a = act_a.json()["access_token"]

        # A second activation code cannot be issued while A's device grant is active.
        blocked_code = client.post(
            f"/api/v1/owner/documents/{doc_a}/activation-code",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert blocked_code.status_code == 409
        assert blocked_code.json()["detail"]["code"] == "DOCUMENT_ALREADY_BOUND"

        # Document B is independent and can be bound to a different device.
        doc_b, code_b, _, _ = _upload_and_issue_code(client, owner_token)
        private_b, public_b = _generate_ec_keypair()
        act_b = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code_b,
                "public_key_spki_b64": public_b,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "Recipient B device",
            },
        )
        assert act_b.status_code == 200

        # A device-bound token for document A cannot access document B.
        path_b = f"/api/v1/documents/{doc_b}"
        cross_document_headers = _sign_pop_headers(
            private_a, device_a, token_a, "GET", path_b
        )
        cross_document = client.get(path_b, headers=cross_document_headers)
        assert cross_document.status_code == 403
        assert cross_document.json()["detail"]["code"] == "FORBIDDEN_DOCUMENT"

        # Revoking A's one grant permits a replacement device; B remains unaffected.
        revoke_a = client.post(
            f"/api/v1/owner/devices/{device_a}/revoke",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert revoke_a.status_code == 200
        replacement_code = client.post(
            f"/api/v1/owner/documents/{doc_a}/activation-code",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert replacement_code.status_code == 200
        _, replacement_public = _generate_ec_keypair()
        replacement = client.post(
            "/api/v1/activate",
            json={
                "activation_code": replacement_code.json()["activation_code"],
                "public_key_spki_b64": replacement_public,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Replacement A device",
            },
        )
        assert replacement.status_code == 200

        with SessionLocal() as db:
            bindings_a = db.scalars(
                select(DeviceBinding).where(DeviceBinding.document_id == doc_a)
            ).all()
            bindings_b = db.scalars(
                select(DeviceBinding).where(DeviceBinding.document_id == doc_b)
            ).all()
            assert sum(not row.is_revoked for row in bindings_a) == 1
            assert sum(not row.is_revoked for row in bindings_b) == 1
            revoke_audit = db.scalar(
                select(SecurityAuditEvent).where(
                    SecurityAuditEvent.event_type == "DEVICE_GRANT_REVOKED",
                    SecurityAuditEvent.subject_id == device_a,
                )
            )
            assert revoke_audit is not None
            assert revoke_audit.owner_session_id is not None


def test_pop_stolen_token_replay_nonce_replay_and_concurrent_atomicity():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, code, _, _ = _upload_and_issue_code(client, owner_token, pages=2)

        priv1, spki1 = _generate_ec_keypair()
        act = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code,
                "public_key_spki_b64": spki1,
                "key_security_level": "STRONGBOX",
                "device_label": "Authorized Pixel",
            },
        )
        assert act.status_code == 200
        device_id = act.json()["device_id"]
        token = act.json()["access_token"]

        page_path = f"/api/v1/documents/{doc_id}/pages/1"

        # 1. Unauthorized without PoP headers
        assert client.get(page_path, headers={"Authorization": f"Bearer {token}"}).status_code == 401

        # 2. Stolen token signed with a DIFFERENT device keypair fails
        attacker_priv, _ = _generate_ec_keypair()
        stolen_headers = _sign_pop_headers(attacker_priv, device_id, token, "GET", page_path)
        assert client.get(page_path, headers=stolen_headers).status_code == 401

        # 3. Expired timestamp outside +-60s fails
        stale_ts = int(datetime.now(timezone.utc).timestamp()) - 180
        stale_headers = _sign_pop_headers(priv1, device_id, token, "GET", page_path, timestamp_override=stale_ts)
        assert client.get(page_path, headers=stale_headers).status_code == 401

        # 4. Path mismatch (signed for page 1, sent to page 2) fails
        mismatch_headers = _sign_pop_headers(priv1, device_id, token, "GET", page_path)
        assert client.get(f"/api/v1/documents/{doc_id}/pages/2", headers=mismatch_headers).status_code == 401

        # 5. Valid PoP succeeds and returns watermarked PNG with no-store headers
        valid_headers = _sign_pop_headers(priv1, device_id, token, "GET", page_path)
        ok_res = client.get(page_path, headers=valid_headers)
        assert ok_res.status_code == 200
        assert ok_res.headers["content-type"] == "image/png"
        assert "no-store" in ok_res.headers["cache-control"]

        # 6. Sequential nonce replay fails
        replay_res = client.get(page_path, headers=valid_headers)
        assert replay_res.status_code == 401

        # 7. Concurrent identical nonce replay race -> strictly 1 succeeds, 1 rejected
        shared_nonce = uuid.uuid4().hex
        race_headers = _sign_pop_headers(priv1, device_id, token, "GET", page_path, nonce_override=shared_nonce)

        def fire():
            return client.get(page_path, headers=race_headers).status_code

        with ThreadPoolExecutor(max_workers=2) as pool:
            statuses = sorted(list(pool.map(lambda _: fire(), range(2))))
        assert statuses == [200, 401]


def test_watermark_baked_into_rendered_page_image():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, code, activation_ref, raw_pdf = _upload_and_issue_code(client, owner_token, pages=1)
        priv, spki = _generate_ec_keypair()
        act = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code,
                "public_key_spki_b64": spki,
                "key_security_level": "TEE",
                "device_label": "Test Device",
            },
        ).json()
        device_id = act["device_id"]
        token = act["access_token"]

        page_path = f"/api/v1/documents/{doc_id}/pages/1"
        headers = _sign_pop_headers(priv, device_id, token, "GET", page_path)
        res = client.get(page_path, headers=headers)
        assert res.status_code == 200

        rendered_img = Image.open(BytesIO(res.content)).convert("RGB")

        # Render plain unwatermarked baseline of same PDF at exact rendered size
        pdf = pdfium.PdfDocument(raw_pdf)
        plain_img = pdf[0].render(scale=150.0 / 72.0).to_pil().convert("RGB").resize(rendered_img.size)
        pdf.close()

        diff = ImageChops.difference(rendered_img, plain_img)
        nonzero_pixels = sum(1 for px in diff.getdata() if px != (0, 0, 0))
        # Watermark adds visible cobalt-tinted pixels across the page
        assert nonzero_pixels > 500
        assert activation_ref.encode("utf-8") not in res.content  # rasterized pixels, not raw metadata text


def test_token_expiry_requires_owner_approval_then_allows_renewal_and_notifications(monkeypatch):
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, code, activation_ref, _ = _upload_and_issue_code(client, owner_token, pages=1)
        priv, spki = _generate_ec_keypair()
        act = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code,
                "public_key_spki_b64": spki,
                "key_security_level": "TEE",
                "device_label": "Friend Phone",
            },
        ).json()
        device_id = act["device_id"]
        page_path = f"/api/v1/documents/{doc_id}/pages/1"
        preparation_path = f"/api/v1/documents/{doc_id}/preparation"
        preparation_response = client.get(
            preparation_path,
            headers=_sign_pop_headers(
                priv, device_id, act["access_token"], "GET", preparation_path
            ),
        )
        assert preparation_response.status_code == 200, preparation_response.text
        assert preparation_response.json()["status"] == "ready"
        assert preparation_response.json()["progress_percent"] == 100
        assert preparation_response.json()["prepared_pages"] == 1

        # Activation must prepare the complete encrypted, device-scoped page set before Reader access.
        with SessionLocal() as db:
            preparation = db.scalar(
                select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
            )
            prepared_pages = db.scalars(
                select(PreparedPage).where(PreparedPage.device_id == device_id)
            ).all()
            assert preparation is not None
            assert preparation.status == "ready"
            assert preparation.prepared_pages == 1
            assert len(prepared_pages) == 1
            assert prepared_pages[0].blob_key.endswith(".png.enc")

        # A retry after every page is already persisted must not decrypt or re-render the source PDF.
        from app import preparation as preparation_module

        with SessionLocal() as db:
            preparation = db.scalar(
                select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
            )
            assert preparation is not None
            preparation.status = "pending"
            preparation.worker_token = None
            db.commit()

        async def unexpected_render_slot(_settings):
            raise AssertionError("complete prepared page sets must not start another PDF renderer")

        monkeypatch.setattr(
            preparation_module,
            "acquire_pdf_render_slot",
            unexpected_render_slot,
        )
        asyncio.run(preparation_module.prepare_document_pages(device_id, doc_id))

        with SessionLocal() as db:
            preparation = db.scalar(
                select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
            )
            assert preparation is not None
            assert preparation.status == "ready"
            assert preparation.prepared_pages == 1

        settings = get_settings()
        expired_token, _ = issue_access_token(
            device_id=device_id,
            document_id=doc_id,
            activation_ref=activation_ref,
            signing_secret=settings.token_signing_secret,
            ttl_seconds=1,
            now=datetime.now(timezone.utc) - timedelta(hours=25),
        )
        expired_headers = _sign_pop_headers(priv, device_id, expired_token, "GET", page_path)
        assert client.get(page_path, headers=expired_headers).status_code == 401

        # Expire the server-owned window as well; possession proof alone must not extend it.
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None
            device.access_expires_at = datetime.now(timezone.utc) - timedelta(minutes=5)
            db.commit()

        # A still-unexpired JWT cannot outlive the server-owned approved window.
        access_window_expired = client.get(
            page_path,
            headers=_sign_pop_headers(priv, device_id, act["access_token"], "GET", page_path),
        )
        assert access_window_expired.status_code == 401
        assert access_window_expired.json()["detail"]["code"] == "TOKEN_EXPIRED"

        def exchange_fresh_token():
            challenge = client.post(
                "/api/v1/auth/challenge",
                json={"device_id": device_id, "document_id": doc_id},
            )
            assert challenge.status_code == 200, challenge.text
            challenge_data = challenge.json()
            timestamp_iso = datetime.now(timezone.utc).isoformat()
            payload = build_challenge_signing_payload(
                challenge_data["nonce_b64"], device_id, doc_id, timestamp_iso
            )
            signature = base64.b64encode(
                priv.sign(payload, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")
            return client.post(
                "/api/v1/auth/token",
                json={
                    "device_id": device_id,
                    "document_id": doc_id,
                    "nonce_id": challenge_data["nonce_id"],
                    "timestamp_iso": timestamp_iso,
                    "signature_b64": signature,
                },
            )

        pending = exchange_fresh_token()
        assert pending.status_code == 403
        assert pending.json()["detail"]["code"] == "OWNER_APPROVAL_REQUIRED"

        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        requests = client.get("/api/v1/owner/renewal-requests", headers=owner_headers)
        assert requests.status_code == 200, requests.text
        assert len(requests.json()) == 1
        renewal_id = requests.json()[0]["id"]

        owner_activity = client.get("/api/v1/owner/notifications", headers=owner_headers)
        assert owner_activity.status_code == 200, owner_activity.text
        notification = next(
            item for item in owner_activity.json()["items"]
            if item["notification_type"] == "RENEWAL_REQUESTED"
        )
        marked = client.post(
            f"/api/v1/owner/notifications/{notification['id']}/read",
            headers=owner_headers,
        )
        assert marked.status_code == 200
        assert marked.json()["is_read"] is True

        approved = client.post(
            f"/api/v1/owner/renewal-requests/{renewal_id}/approve",
            headers=owner_headers,
        )
        assert approved.status_code == 200, approved.text
        assert approved.json()["status"] == "approved"

        # Once decided, the same renewal record must never be overwritten by
        # a later or concurrent opposite decision.
        duplicate_deny = client.post(
            f"/api/v1/owner/renewal-requests/{renewal_id}/deny",
            headers=owner_headers,
        )
        assert duplicate_deny.status_code == 409
        assert duplicate_deny.json()["detail"]["code"] == "RENEWAL_ALREADY_DECIDED"
        remaining_requests = client.get(
            "/api/v1/owner/renewal-requests",
            headers=owner_headers,
        )
        assert remaining_requests.status_code == 200
        assert remaining_requests.json() == []

        renewed = exchange_fresh_token()
        assert renewed.status_code == 200, renewed.text
        fresh_token = renewed.json()["access_token"]
        assert client.get(
            page_path,
            headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", page_path),
        ).status_code == 200

        with SessionLocal() as db:
            audit_types = [
                event.event_type
                for event in db.scalars(
                    select(SecurityAuditEvent).order_by(SecurityAuditEvent.created_at.asc())
                ).all()
            ]
            assert "ACTIVATION_CODE_ISSUED" in audit_types
            assert "ACTIVATION_CODE_REDEEMED" in audit_types
            assert "RENEWAL_REQUESTED" in audit_types
            assert "RENEWAL_APPROVED" in audit_types

        recipient_activity_path = f"/api/v1/documents/{doc_id}/notifications"
        recipient_activity = client.get(
            recipient_activity_path,
            headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", recipient_activity_path),
        )
        assert recipient_activity.status_code == 200, recipient_activity.text
        assert any(
            item["notification_type"] == "RENEWAL_APPROVED"
            for item in recipient_activity.json()["items"]
        )

        # Disable/re-enable is immediately enforced and generates a real Recipient notification.
        disabled = client.patch(
            f"/api/v1/owner/documents/{doc_id}",
            headers=owner_headers,
            json={"is_enabled": False},
        )
        assert disabled.status_code == 200
        assert client.get(
            page_path,
            headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", page_path),
        ).status_code == 403
        assert client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        ).status_code == 403

        enabled = client.patch(
            f"/api/v1/owner/documents/{doc_id}",
            headers=owner_headers,
            json={"is_enabled": True},
        )
        assert enabled.status_code == 200
        recipient_activity = client.get(
            recipient_activity_path,
            headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", recipient_activity_path),
        )
        assert recipient_activity.status_code == 200
        assert any(
            item["notification_type"] == "DOCUMENT_DISABLED"
            for item in recipient_activity.json()["items"]
        )

        # A storage deletion failure must never undo access revocation or erase
        # the only database reference needed to retry encrypted-page cleanup.
        with SessionLocal() as db:
            prepared_page = db.scalar(
                select(PreparedPage).where(PreparedPage.device_id == device_id)
            )
            assert prepared_page is not None
            prepared_blob_key = prepared_page.blob_key

        orphan_blob_key = (
            f"prepared-pages/{doc_id}/{device_id}/orphaned-worker-fence-test.png.enc"
        )
        build_blob_store(get_settings()).put_encrypted_blob(
            orphan_blob_key,
            b"orphaned-encrypted-page-test-object",
        )
        with SessionLocal() as db:
            db.add(
                PreparedPageCleanup(
                    device_id=device_id,
                    document_id=doc_id,
                    blob_key=orphan_blob_key,
                )
            )
            db.commit()

        class FailPreparedPageDeleteOnce:
            def __init__(self, wrapped):
                self.wrapped = wrapped

            def __getattr__(self, name):
                return getattr(self.wrapped, name)

            def delete_encrypted_blob(self, blob_key):
                if blob_key in {prepared_blob_key, orphan_blob_key}:
                    raise RuntimeError("Simulated encrypted page object deletion failure")
                return self.wrapped.delete_encrypted_blob(blob_key)

        monkeypatch.setattr(
            main_module,
            "get_blob_store",
            lambda settings: FailPreparedPageDeleteOnce(build_blob_store(settings)),
        )
        revoke_failed_cleanup = client.post(
            f"/api/v1/owner/devices/{device_id}/revoke",
            headers=owner_headers,
        )
        assert revoke_failed_cleanup.status_code == 503
        assert revoke_failed_cleanup.json()["detail"]["code"] == "PREPARED_PAGE_CLEANUP_PENDING"

        with SessionLocal() as db:
            revoked_device = db.get(DeviceBinding, device_id)
            retained_page = db.scalar(
                select(PreparedPage).where(PreparedPage.device_id == device_id)
            )
            retained_orphan = db.scalar(
                select(PreparedPageCleanup).where(
                    PreparedPageCleanup.device_id == device_id,
                    PreparedPageCleanup.blob_key == orphan_blob_key,
                )
            )
            assert revoked_device is not None and revoked_device.is_revoked
            assert retained_page is not None
            assert retained_orphan is not None
            revoked_notifications = db.scalars(
                select(VaultNotification).where(
                    VaultNotification.device_id == device_id,
                    VaultNotification.notification_type == "DEVICE_REVOKED",
                )
            ).all()
            assert len(revoked_notifications) == 1

        # The same operation is safe to retry for an already-revoked device.
        monkeypatch.setattr(main_module, "get_blob_store", build_blob_store)
        retried_cleanup = client.post(
            f"/api/v1/owner/devices/{device_id}/revoke",
            headers=owner_headers,
        )
        assert retried_cleanup.status_code == 200

        with SessionLocal() as db:
            assert db.scalar(
                select(PreparedPage).where(PreparedPage.device_id == device_id)
            ) is None
            assert db.scalar(
                select(PreparedPageCleanup).where(PreparedPageCleanup.device_id == device_id)
            ) is None
            revoked_notifications = db.scalars(
                select(VaultNotification).where(
                    VaultNotification.device_id == device_id,
                    VaultNotification.notification_type == "DEVICE_REVOKED",
                )
            ).all()
            assert len(revoked_notifications) == 1

        assert client.get(
            page_path,
            headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", page_path),
        ).status_code == 403
        assert client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        ).status_code == 403


def test_prepared_page_encryption_binds_document_device_and_page():
    key = os.urandom(32)
    png = b"\x89PNG\r\n\x1a\nprotected-page-payload"
    encrypted = encrypt_prepared_page_png(
        png_bytes=png,
        master_key=key,
        document_id="document-a",
        device_id="device-a",
        page_number=3,
    )
    assert encrypted != png
    assert decrypt_prepared_page_png(
        encrypted_page=encrypted,
        master_key=key,
        document_id="document-a",
        device_id="device-a",
        page_number=3,
    ) == png

    with pytest.raises(ValueError):
        decrypt_prepared_page_png(
            encrypted_page=encrypted,
            master_key=key,
            document_id="document-b",
            device_id="device-a",
            page_number=3,
        )
    with pytest.raises(ValueError):
        decrypt_prepared_page_png(
            encrypted_page=encrypted[:-1] + bytes([encrypted[-1] ^ 0x01]),
            master_key=key,
            document_id="document-a",
            device_id="device-a",
            page_number=3,
        )


def test_upload_validation_rejects_non_pdf_oversize_and_page_limit(monkeypatch):
    monkeypatch.setenv("MAX_PDF_PAGES", "2")
    get_settings.cache_clear()
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}

        bad_magic = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("not_pdf.pdf", b"NOTAPDF-hello", "application/pdf")},
            data={"title": "Bad", "recipient_label": "Test"},
        )
        assert bad_magic.status_code == 400

        too_many_pages = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("big.pdf", _make_sample_pdf(3), "application/pdf")},
            data={"title": "Too Many", "recipient_label": "Test"},
        )
        assert too_many_pages.status_code == 422



def test_local_blob_store_is_permitted_outside_production(tmp_path):
    from app.storage import LocalEncryptedBlobStore

    settings = Settings(
        ENV="test",
        STORAGE_BACKEND="local",
        LOCAL_STORAGE_DIR=str(tmp_path / "encrypted"),
    )
    store = build_blob_store(settings)
    assert isinstance(store, LocalEncryptedBlobStore)
    assert (tmp_path / "encrypted").is_dir()


def test_production_blob_store_rejects_ephemeral_local_backend(tmp_path):
    settings = Settings(
        ENV="production",
        STORAGE_BACKEND="local",
        LOCAL_STORAGE_DIR=str(tmp_path / "must-not-be-created"),
    )

    with pytest.raises(ValueError, match="not permitted in staging or production"):
        build_blob_store(settings)

    assert not (tmp_path / "must-not-be-created").exists()


def test_health_returns_503_when_production_storage_is_local(tmp_path):
    from fastapi import HTTPException

    class DatabaseStub:
        def execute(self, statement):
            return None

    settings = Settings(
        ENV="production",
        STORAGE_BACKEND="local",
        LOCAL_STORAGE_DIR=str(tmp_path / "must-not-be-created"),
    )

    with pytest.raises(HTTPException) as error:
        main_module.health(DatabaseStub(), settings)

    assert error.value.status_code == 503
    assert error.value.detail["code"] == "STORAGE_BACKEND_NOT_CONFIGURED"
    assert not (tmp_path / "must-not-be-created").exists()


def test_health_returns_503_when_database_probe_fails():
    from fastapi import HTTPException

    class DatabaseStub:
        def __init__(self):
            self.rollback_called = False

        def execute(self, statement):
            raise RuntimeError("database connection unavailable")

        def rollback(self):
            self.rollback_called = True

    settings = Settings(
        ENV="test",
        STORAGE_BACKEND="local",
        LOCAL_STORAGE_DIR="unused-health-check-storage",
    )
    database = DatabaseStub()

    with pytest.raises(HTTPException) as error:
        main_module.health(database, settings)

    assert error.value.status_code == 503
    assert error.value.detail["code"] == "DATABASE_UNAVAILABLE"
    assert database.rollback_called is True


def test_health_returns_503_when_neon_storage_credentials_are_missing():
    from fastapi import HTTPException

    class DatabaseStub:
        def execute(self, statement):
            return None

    settings = Settings(
        ENV="production",
        STORAGE_BACKEND="neon",
        AWS_ENDPOINT_URL_S3="https://storage.example.neon.tech",
        AWS_ACCESS_KEY_ID=None,
        AWS_SECRET_ACCESS_KEY=None,
        NEON_STORAGE_BUCKET="uploads",
    )

    with pytest.raises(HTTPException) as error:
        main_module.health(DatabaseStub(), settings)

    assert error.value.status_code == 503
    assert error.value.detail["code"] == "STORAGE_BACKEND_NOT_CONFIGURED"


def test_neon_object_storage_adapter_path_style_and_private_roundtrip(monkeypatch):
    from io import BytesIO as _BytesIO
    import app.storage as storage_mod
    from app.storage import NeonObjectBlobStore, get_blob_store

    monkeypatch.setenv("STORAGE_BACKEND", "neon")
    monkeypatch.setenv("NEON_STORAGE_BUCKET", "uploads")
    monkeypatch.setenv("AWS_ENDPOINT_URL_S3", "https://storage.example.neon.tech")
    monkeypatch.setenv("AWS_ACCESS_KEY_ID", "test-access-key")
    monkeypatch.setenv("AWS_SECRET_ACCESS_KEY", "test-secret-key")
    monkeypatch.setenv("AWS_REGION", "us-east-2")
    get_settings.cache_clear()

    captured = {}
    stored_objects = {}

    class FakeS3Client:
        def put_object(self, **kwargs):
            captured["put_kwargs"] = kwargs
            stored_objects[(kwargs["Bucket"], kwargs["Key"])] = kwargs["Body"]

        def get_object(self, **kwargs):
            return {"Body": _BytesIO(stored_objects[(kwargs["Bucket"], kwargs["Key"])])}

        def delete_object(self, **kwargs):
            captured["delete_kwargs"] = kwargs
            stored_objects.pop((kwargs["Bucket"], kwargs["Key"]), None)

    def fake_boto_client(service, **kwargs):
        captured["service"] = service
        captured["client_kwargs"] = kwargs
        return FakeS3Client()

    monkeypatch.setattr(storage_mod.boto3, "client", fake_boto_client)

    store = get_blob_store(get_settings())
    assert isinstance(store, NeonObjectBlobStore)
    assert captured["service"] == "s3"
    assert captured["client_kwargs"]["endpoint_url"] == "https://storage.example.neon.tech"
    assert captured["client_kwargs"]["config"].s3 == {"addressing_style": "path"}

    store.put_encrypted_blob("documents/test.enc", b"ciphertext-bytes")
    assert "ACL" not in captured["put_kwargs"]
    assert captured["put_kwargs"]["Bucket"] == "uploads"
    assert store.get_encrypted_blob("documents/test.enc") == b"ciphertext-bytes"

    store.delete_encrypted_blob("documents/test.enc")
    assert captured["delete_kwargs"]["Bucket"] == "uploads"
    assert captured["delete_kwargs"]["Key"] == "documents/test.enc"
    assert ("uploads", "documents/test.enc") not in stored_objects



def test_token_exchange_rejects_invalid_stale_and_future_timestamps():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)

        private_key, spki = _generate_ec_keypair()
        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": spki,
                "key_security_level": "TEE",
                "device_label": "Timestamp Test Device",
            },
        )
        assert activation.status_code == 200
        device_id = activation.json()["device_id"]

        challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        ).json()

        settings = get_settings()
        outside_window = settings.REQUEST_POP_WINDOW_SECONDS + 30
        now = datetime.now(timezone.utc)

        timestamps = [
            ("not-a-timestamp", "REQUEST_VALIDATION_ERROR"),
            (now.replace(tzinfo=None).isoformat(), "INVALID_TIMESTAMP"),
            ((now - timedelta(seconds=outside_window)).isoformat(),
             "TIMESTAMP_OUT_OF_WINDOW"),
            ((now + timedelta(seconds=outside_window)).isoformat(),
             "TIMESTAMP_OUT_OF_WINDOW"),
        ]

        for timestamp_iso, expected_code in timestamps:
            payload = build_challenge_signing_payload(
                challenge["nonce_b64"],
                device_id,
                doc_id,
                timestamp_iso,
            )
            signature = base64.b64encode(
                private_key.sign(payload, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")

            response = client.post(
                "/api/v1/auth/token",
                json={
                    "device_id": device_id,
                    "document_id": doc_id,
                    "nonce_id": challenge["nonce_id"],
                    "timestamp_iso": timestamp_iso,
                    "signature_b64": signature,
                },
            )

            if expected_code == "REQUEST_VALIDATION_ERROR":
                assert response.status_code == 422
            else:
                assert response.status_code in (400, 401)
                assert response.json()["detail"]["code"] == expected_code

        # Invalid timestamps must not consume the challenge.
        valid_timestamp = datetime.now(timezone.utc).isoformat()
        valid_payload = build_challenge_signing_payload(
            challenge["nonce_b64"],
            device_id,
            doc_id,
            valid_timestamp,
        )
        valid_signature = base64.b64encode(
            private_key.sign(valid_payload, ec.ECDSA(hashes.SHA256()))
        ).decode("ascii")

        success = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": challenge["nonce_id"],
                "timestamp_iso": valid_timestamp,
                "signature_b64": valid_signature,
            },
        )

        assert success.status_code == 200
        assert success.json()["access_token"]


def test_owner_storage_check_requires_auth_and_cleans_up(monkeypatch):
    import importlib

    main_mod = importlib.import_module("app.main")

    class FakeStore:
        def __init__(self):
            self.objects = {}
            self.deleted_keys = []

        def put_encrypted_blob(self, key, data):
            self.objects[key] = data

        def get_encrypted_blob(self, key):
            return self.objects[key]

        def delete_encrypted_blob(self, key):
            self.deleted_keys.append(key)
            self.objects.pop(key, None)

    store = FakeStore()
    monkeypatch.setattr(main_mod, "get_blob_store", lambda settings: store)

    with TestClient(app) as client:
        denied = client.post("/api/v1/owner/storage-check")
        assert denied.status_code == 401

        owner_token = _owner_login(client)
        response = client.post(
            "/api/v1/owner/storage-check",
            headers={"Authorization": f"Bearer {owner_token}"},
        )

    assert response.status_code == 200
    assert response.json()["status"] == "ok"
    assert response.json()["round_trip"] == "passed"
    assert response.json()["cleanup"] == "passed"
    assert len(store.deleted_keys) == 1
    assert store.deleted_keys[0].startswith("healthchecks/foliovault-")
    assert store.objects == {}


def test_owner_storage_check_readback_failure_attempts_cleanup(monkeypatch):
    import importlib

    main_mod = importlib.import_module("app.main")

    class MismatchStore:
        def __init__(self):
            self.deleted_keys = []
            self.key = None

        def put_encrypted_blob(self, key, data):
            self.key = key

        def get_encrypted_blob(self, key):
            return b"unexpected-data"

        def delete_encrypted_blob(self, key):
            self.deleted_keys.append(key)

    store = MismatchStore()
    monkeypatch.setattr(main_mod, "get_blob_store", lambda settings: store)

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        response = client.post(
            "/api/v1/owner/storage-check",
            headers={"Authorization": f"Bearer {owner_token}"},
        )

    assert response.status_code == 503
    assert response.json()["detail"]["code"] == "STORAGE_CHECK_FAILED"
    assert store.deleted_keys == [store.key]


def test_owner_storage_check_never_succeeds_if_cleanup_fails(monkeypatch):
    import importlib

    main_mod = importlib.import_module("app.main")

    class CleanupFailureStore:
        def put_encrypted_blob(self, key, data):
            self.data = data

        def get_encrypted_blob(self, key):
            return self.data

        def delete_encrypted_blob(self, key):
            raise RuntimeError("Simulated cleanup failure")

    store = CleanupFailureStore()
    monkeypatch.setattr(main_mod, "get_blob_store", lambda settings: store)

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        response = client.post(
            "/api/v1/owner/storage-check",
            headers={"Authorization": f"Bearer {owner_token}"},
        )

    assert response.status_code == 503
    assert response.json()["detail"]["code"] == "STORAGE_CLEANUP_FAILED"


def _activate_recipient_grant(client: TestClient, owner_token: str):
    document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token)
    private_key, public_key = _generate_ec_keypair()
    activation = client.post(
        "/api/v1/activate",
        json={
            "activation_code": activation_code,
            "public_key_spki_b64": public_key,
            "key_algorithm": "EC_P256_SHA256",
            "key_security_level": "TEE",
            "device_label": "Chat Test Recipient",
        },
    )
    assert activation.status_code == 200, activation.text
    return document_id, activation.json()["device_id"], activation.json()["access_token"], private_key




def test_pending_renewals_are_cancelled_when_owner_disables_document_or_revokes_device():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        def create_pending_renewal(device_id: str, document_id: str) -> str:
            now = datetime.now(timezone.utc)
            with SessionLocal() as db:
                owner_session = db.scalar(
                    select(OwnerSession)
                    .where(OwnerSession.is_revoked.is_(False))
                    .order_by(OwnerSession.created_at.desc())
                    .limit(1)
                )
                assert owner_session is not None
                item = RenewalRequest(
                    device_id=device_id,
                    document_id=document_id,
                    status="pending",
                    requested_at=now,
                    decision_deadline=now + timedelta(hours=24),
                )
                db.add(item)
                db.flush()
                db.add(VaultNotification(
                    device_id=device_id,
                    audience="owner",
                    notification_type="RENEWAL_REQUESTED",
                    title="24-hour access renewal requested",
                    body="A test Recipient requested renewed document access.",
                    related_id=item.id,
                    created_at=now,
                ))
                db.commit()
                return item.id

        disabled_document_id, disabled_device_id, _, _ = _activate_recipient_grant(client, owner_token)
        disabled_renewal_id = create_pending_renewal(disabled_device_id, disabled_document_id)

        disabled = client.patch(
            f"/api/v1/owner/documents/{disabled_document_id}",
            headers=owner_headers,
            json={"is_enabled": False},
        )
        assert disabled.status_code == 200, disabled.text

        with SessionLocal() as db:
            disabled_renewal = db.get(RenewalRequest, disabled_renewal_id)
            assert disabled_renewal is not None
            assert disabled_renewal.status == "cancelled"
            assert disabled_renewal.decided_at is not None
            assert disabled_renewal.decided_by_owner_session_id is not None
            owner_request_notice = db.scalar(
                select(VaultNotification).where(
                    VaultNotification.related_id == disabled_renewal_id,
                    VaultNotification.audience == "owner",
                    VaultNotification.notification_type == "RENEWAL_REQUESTED",
                )
            )
            assert owner_request_notice is not None and owner_request_notice.read_at is not None
            recipient_cancel_notice = db.scalar(
                select(VaultNotification).where(
                    VaultNotification.related_id == disabled_renewal_id,
                    VaultNotification.audience == "recipient",
                    VaultNotification.notification_type == "RENEWAL_CANCELLED",
                )
            )
            assert recipient_cancel_notice is not None
            cancellation_audit = db.scalar(
                select(SecurityAuditEvent).where(
                    SecurityAuditEvent.event_type == "RENEWAL_CANCELLED_BY_DOCUMENT_DISABLE",
                    SecurityAuditEvent.subject_id == disabled_renewal_id,
                )
            )
            assert cancellation_audit is not None

        disabled_approval = client.post(
            f"/api/v1/owner/renewal-requests/{disabled_renewal_id}/approve",
            headers=owner_headers,
        )
        assert disabled_approval.status_code == 409
        assert disabled_approval.json()["detail"]["code"] == "RENEWAL_ALREADY_DECIDED"

        revoked_document_id, revoked_device_id, _, _ = _activate_recipient_grant(client, owner_token)
        revoked_renewal_id = create_pending_renewal(revoked_device_id, revoked_document_id)

        revoked = client.post(
            f"/api/v1/owner/devices/{revoked_device_id}/revoke",
            headers=owner_headers,
        )
        assert revoked.status_code == 200, revoked.text

        with SessionLocal() as db:
            revoked_renewal = db.get(RenewalRequest, revoked_renewal_id)
            assert revoked_renewal is not None
            assert revoked_renewal.status == "cancelled"
            assert revoked_renewal.decided_at is not None
            assert revoked_renewal.decided_by_owner_session_id is not None
            cancellation_audit = db.scalar(
                select(SecurityAuditEvent).where(
                    SecurityAuditEvent.event_type == "RENEWAL_CANCELLED_BY_DEVICE_REVOCATION",
                    SecurityAuditEvent.subject_id == revoked_renewal_id,
                )
            )
            assert cancellation_audit is not None
            recipient_cancel_notice = db.scalar(
                select(VaultNotification).where(
                    VaultNotification.related_id == revoked_renewal_id,
                    VaultNotification.audience == "recipient",
                    VaultNotification.notification_type == "RENEWAL_CANCELLED",
                )
            )
            assert recipient_cancel_notice is not None

        revoked_approval = client.post(
            f"/api/v1/owner/renewal-requests/{revoked_renewal_id}/approve",
            headers=owner_headers,
        )
        assert revoked_approval.status_code == 409
        assert revoked_approval.json()["detail"]["code"] == "RENEWAL_ALREADY_DECIDED"

        banned_document_id, banned_device_id, _, _ = _activate_recipient_grant(client, owner_token)
        banned_renewal_id = create_pending_renewal(banned_device_id, banned_document_id)
        document_ban = client.post(
            f"/api/v1/owner/devices/{banned_device_id}/document-ban",
            headers=owner_headers,
        )
        assert document_ban.status_code == 200, document_ban.text

        with SessionLocal() as db:
            banned_renewal = db.get(RenewalRequest, banned_renewal_id)
            assert banned_renewal is not None
            assert banned_renewal.status == "cancelled"
            cancellation_audit = db.scalar(
                select(SecurityAuditEvent).where(
                    SecurityAuditEvent.event_type == "RENEWAL_CANCELLED_BY_DOCUMENT_BAN",
                    SecurityAuditEvent.subject_id == banned_renewal_id,
                )
            )
            assert cancellation_audit is not None

        banned_approval = client.post(
            f"/api/v1/owner/renewal-requests/{banned_renewal_id}/approve",
            headers=owner_headers,
        )
        assert banned_approval.status_code == 409
        assert banned_approval.json()["detail"]["code"] == "RENEWAL_ALREADY_DECIDED"


def test_recipient_first_chat_request_accept_message_and_presence_flow():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, device_id, recipient_token, private_key = _activate_recipient_grant(client, owner_token)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        # The retired Owner-first request endpoint is deliberately absent.
        retired_owner_request = client.post(
            f"/api/v1/owner/chat/grants/{device_id}/requests",
            headers=owner_headers,
            json={"initial_message": "This must not open an Owner-originated request."},
        )
        assert retired_owner_request.status_code == 404

        # Only the Recipient can open a chat request for this document grant.
        request_path = f"/api/v1/documents/{document_id}/chat/requests"
        create = client.post(
            request_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", request_path),
            json={"initial_message": "Hello, I have a question about this document."},
        )
        assert create.status_code == 201, create.text
        request_item = create.json()
        conversation_id = request_item["conversation_id"]
        request_id = request_item["id"]
        assert request_item["status"] == "pending"
        assert request_item["sender_role"] == "recipient"
        assert request_item["initial_message"]["body"].startswith("Hello")

        # The Recipient can see the opening request but cannot send normal messages until
        # the Owner accepts it.
        timeline_path = f"/api/v1/documents/{document_id}/chat"
        recipient_timeline = client.get(
            timeline_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "GET", timeline_path),
        )
        assert recipient_timeline.status_code == 200, recipient_timeline.text
        timeline_data = recipient_timeline.json()
        assert timeline_data["request_status"] == "pending"
        assert timeline_data["requests"][0]["id"] == request_id
        assert any(message["id"] == request_item["initial_message"]["id"] for message in timeline_data["messages"])

        blocked_send_path = f"/api/v1/documents/{document_id}/chat/messages"
        blocked_send = client.post(
            blocked_send_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", blocked_send_path),
            json={"body": "I will reply after the Owner accepts."},
        )
        assert blocked_send.status_code == 403
        assert blocked_send.json()["detail"]["code"] == "CHAT_NOT_ACCEPTED"

        accept_path = f"/api/v1/owner/chat/conversations/{conversation_id}/requests/{request_id}/accept"
        accepted = client.post(accept_path, headers=owner_headers)
        assert accepted.status_code == 200, accepted.text
        assert accepted.json()["status"] == "accepted"

        owner_timeline_path = f"/api/v1/owner/chat/conversations/{conversation_id}"
        owner_timeline = client.get(owner_timeline_path, headers=owner_headers)
        assert owner_timeline.status_code == 200, owner_timeline.text
        assert owner_timeline.json()["request_status"] == "accepted"

        owner_message_path = f"/api/v1/owner/chat/conversations/{conversation_id}/messages"
        owner_send = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "Thank you. Please check the summary on page two."},
        )
        assert owner_send.status_code == 201, owner_send.text
        assert owner_send.json()["sender_role"] == "owner"

        recipient_refresh = client.get(
            timeline_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "GET", timeline_path),
        )
        assert recipient_refresh.status_code == 200, recipient_refresh.text
        refreshed = recipient_refresh.json()
        assert any(message["body"].startswith("Thank you.") for message in refreshed["messages"])
        assert refreshed["presence"]["online_window_seconds"] == 120

        owner_inbox = client.get("/api/v1/owner/chat/conversations", headers=owner_headers)
        assert owner_inbox.status_code == 200, owner_inbox.text
        assert any(item["id"] == conversation_id for item in owner_inbox.json()["conversations"])





def test_owner_chat_cannot_accept_or_send_after_document_grant_ban():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        document_id, device_id, recipient_token, private_key = _activate_recipient_grant(
            client, owner_token
        )
        request_path = f"/api/v1/documents/{document_id}/chat/requests"
        created = client.post(
            request_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", request_path),
            json={"initial_message": "Please review this document."},
        )
        assert created.status_code == 201, created.text
        conversation_id = created.json()["conversation_id"]
        request_id = created.json()["id"]

        accepted = client.post(
            f"/api/v1/owner/chat/conversations/{conversation_id}/requests/{request_id}/accept",
            headers=owner_headers,
        )
        assert accepted.status_code == 200, accepted.text

        owner_message_path = f"/api/v1/owner/chat/conversations/{conversation_id}/messages"
        sent_before_ban = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "I have reviewed the document."},
        )
        assert sent_before_ban.status_code == 201, sent_before_ban.text

        banned = client.post(
            f"/api/v1/owner/devices/{device_id}/document-ban",
            headers=owner_headers,
        )
        assert banned.status_code == 200, banned.text

        owner_timeline = client.get(
            f"/api/v1/owner/chat/conversations/{conversation_id}",
            headers=owner_headers,
        )
        assert owner_timeline.status_code == 200, owner_timeline.text
        assert any(message["body"] == "I have reviewed the document." for message in owner_timeline.json()["messages"])

        blocked_send = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "This message must not be sent after the grant was banned."},
        )
        assert blocked_send.status_code == 403
        assert blocked_send.json()["detail"]["code"] == "CHAT_GRANT_INACTIVE"


def test_postgres_concurrent_first_chat_requests_create_one_conversation():
    # The unique grant_id constraint must recover the losing first-insert race.
    # SQLite does not provide PostgreSQL's row/advisory-lock semantics for this case.
    if engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL unique-insert race test")

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, device_id, recipient_token, private_key = _activate_recipient_grant(
            client, owner_token
        )
        request_path = f"/api/v1/documents/{document_id}/chat/requests"
        barrier = Barrier(3)

        def create_request(label: str):
            headers = _sign_pop_headers(
                private_key, device_id, recipient_token, "POST", request_path
            )
            barrier.wait(timeout=20)
            return client.post(
                request_path,
                headers=headers,
                json={"initial_message": f"Concurrent first request from {label}."},
            )

        with ThreadPoolExecutor(max_workers=2) as pool:
            first = pool.submit(create_request, "first worker")
            second = pool.submit(create_request, "second worker")
            barrier.wait(timeout=20)
            responses = [first.result(timeout=45), second.result(timeout=45)]

        assert sorted(response.status_code for response in responses) == [201, 409]
        conflict = next(response for response in responses if response.status_code == 409)
        assert conflict.json()["detail"]["code"] == "CHAT_REQUEST_PENDING"
        with SessionLocal() as db:
            conversations = db.scalars(
                select(ChatConversation).where(ChatConversation.grant_id == device_id)
            ).all()
            assert len(conversations) == 1
            requests = db.scalars(
                select(ChatMessageRequest).where(
                    ChatMessageRequest.conversation_id == conversations[0].id,
                    ChatMessageRequest.sender_role == "recipient",
                    ChatMessageRequest.status == "pending",
                )
            ).all()
            assert len(requests) == 1




def test_postgres_concurrent_chat_request_retries_after_rejection_create_only_one_pending():
    if engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL conversation-row locking test")

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        document_id, device_id, recipient_token, private_key = _activate_recipient_grant(
            client, owner_token
        )
        request_path = f"/api/v1/documents/{document_id}/chat/requests"
        first = client.post(
            request_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", request_path),
            json={"initial_message": "First message before Owner rejection."},
        )
        assert first.status_code == 201, first.text
        conversation_id = first.json()["conversation_id"]
        first_request_id = first.json()["id"]

        rejected = client.post(
            f"/api/v1/owner/chat/conversations/{conversation_id}/requests/{first_request_id}/reject",
            headers=owner_headers,
        )
        assert rejected.status_code == 200, rejected.text
        assert rejected.json()["status"] == "rejected"

        barrier = Barrier(3)

        def retry_request(label: str):
            headers = _sign_pop_headers(
                private_key,
                device_id,
                recipient_token,
                "POST",
                request_path,
            )
            barrier.wait(timeout=20)
            return client.post(
                request_path,
                headers=headers,
                json={"initial_message": f"Concurrent retry after rejection: {label}."},
            )

        with ThreadPoolExecutor(max_workers=2) as pool:
            first_retry = pool.submit(retry_request, "worker one")
            second_retry = pool.submit(retry_request, "worker two")
            barrier.wait(timeout=20)
            responses = [first_retry.result(timeout=45), second_retry.result(timeout=45)]

        assert sorted(response.status_code for response in responses) == [201, 409]
        conflict = next(response for response in responses if response.status_code == 409)
        assert conflict.json()["detail"]["code"] == "CHAT_REQUEST_PENDING"
        with SessionLocal() as db:
            requests = db.scalars(
                select(ChatMessageRequest)
                .where(ChatMessageRequest.conversation_id == conversation_id)
                .order_by(ChatMessageRequest.created_at)
            ).all()
            assert len(requests) == 2
            assert [item.status for item in requests].count("rejected") == 1
            assert [item.status for item in requests].count("pending") == 1


def test_recipient_chat_requires_existing_grant_conversation_and_rejects_document_mismatch():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, device_id, recipient_token, private_key = _activate_recipient_grant(client, owner_token)

        send_path = f"/api/v1/documents/{document_id}/chat/messages"
        send = client.post(
            send_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", send_path),
            json={"body": "This must not create an unsolicited conversation."},
        )
        assert send.status_code == 404
        assert send.json()["detail"]["code"] == "CHAT_NOT_FOUND"

        report_path = f"/api/v1/documents/{document_id}/chat/reports"
        report = client.post(
            report_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", report_path),
            json={"category": "other", "details": "No conversation exists yet."},
        )
        assert report.status_code == 404
        assert report.json()["detail"]["code"] == "CHAT_NOT_FOUND"

        close_path = f"/api/v1/documents/{document_id}/chat/close"
        close = client.post(
            close_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", close_path),
        )
        assert close.status_code == 404
        assert close.json()["detail"]["code"] == "CHAT_NOT_FOUND"

        other_document_id = str(uuid.uuid4())
        mismatched_path = f"/api/v1/documents/{other_document_id}/chat/messages"
        mismatched = client.post(
            mismatched_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", mismatched_path),
            json={"body": "A path must never move this grant to another document."},
        )
        assert mismatched.status_code == 403
        assert mismatched.json()["detail"]["code"] == "FORBIDDEN_DOCUMENT"


def test_chat_policy_ban_is_scoped_to_messaging_and_owner_can_reset_policy():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, device_id, recipient_token, private_key = _activate_recipient_grant(client, owner_token)
        request_path = f"/api/v1/documents/{document_id}/chat/requests"

        for warning_number in (1, 2):
            blocked = client.post(
                request_path,
                headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", request_path),
                json={"initial_message": "This contains sh1t language."},
            )
            assert blocked.status_code == 422
            assert blocked.json()["detail"]["code"] == "CHAT_LANGUAGE_WARNING"
            assert f"Warning {warning_number} of 3" in blocked.json()["detail"]["message"]

        third = client.post(
            request_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", request_path),
            json={"initial_message": "This contains sh1t language again."},
        )
        assert third.status_code == 403
        assert third.json()["detail"]["code"] == "CHAT_POLICY_BANNED"

        # A messaging-policy ban does not become a device/global ban and must not
        # revoke the independent protected-PDF grant.
        protected_page_path = f"/api/v1/documents/{document_id}/pages/1"
        page = client.get(
            protected_page_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "GET", protected_page_path),
        )
        assert page.status_code == 200, page.text

        reset = client.post(
            f"/api/v1/owner/devices/{device_id}/policy-reset",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert reset.status_code == 200, reset.text
        assert reset.json()["status"] == "device_policy_reset"
        assert reset.json()["affected_records"] == 1

        # Resetting chat policy restores messaging without changing the PDF grant.
        reopened = client.post(
            request_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", request_path),
            json={"initial_message": "Could you clarify a note on page two?"},
        )
        assert reopened.status_code == 201, reopened.text
        assert reopened.json()["status"] == "pending"


def test_activation_code_expires_24_hours_after_issuance(monkeypatch):
    # Even a stale deployment override must not extend the product's 24-hour limit.
    monkeypatch.setenv("ACTIVATION_CODE_TTL_HOURS", "168")
    get_settings.cache_clear()
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            pdf_bytes = _make_sample_pdf(num_pages=1)
            uploaded = client.post(
                "/api/v1/owner/documents",
                headers={"Authorization": f"Bearer {owner_token}"},
                files={"file": ("expiry-check.pdf", pdf_bytes, "application/pdf")},
                data={"title": "Expiry Check", "recipient_label": "Test Recipient", "owner_note": ""},
            )
            assert uploaded.status_code == 201, uploaded.text
            document_id = uploaded.json()["document_id"]

            issued = client.post(
                f"/api/v1/owner/documents/{document_id}/activation-code",
                headers={"Authorization": f"Bearer {owner_token}"},
            )
            assert issued.status_code == 200, issued.text
            expires_at = datetime.fromisoformat(issued.json()["expires_at"].replace("Z", "+00:00"))
            created_at = datetime.now(timezone.utc)
            remaining = expires_at - created_at
            assert timedelta(hours=23, minutes=59) < remaining <= timedelta(hours=24)
    finally:
        get_settings.cache_clear()



def _activate_document_with_key(
    client: TestClient,
    owner_token: str,
    public_key: str,
    label: str,
    installation_identity_hash: str | None = None,
):
    document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
    activated = client.post(
        "/api/v1/activate",
        json={
            "activation_code": activation_code,
            "public_key_spki_b64": public_key,
            "key_algorithm": "EC_P256_SHA256",
            "key_security_level": "TEE",
            "device_label": label,
            **({"installation_identity_hash": installation_identity_hash} if installation_identity_hash else {}),
        },
    )
    assert activated.status_code == 200, activated.text
    return document_id, activated.json()["device_id"], activated.json()["access_token"]


def test_document_grant_ban_isolated_from_other_documents_and_reversible():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        private_key, public_key = _generate_ec_keypair()
        first_doc, first_device, first_token = _activate_document_with_key(
            client, owner_token, public_key, "Shared handset — first grant"
        )
        second_doc, second_device, second_token = _activate_document_with_key(
            client, owner_token, public_key, "Shared handset — second grant"
        )
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        banned = client.post(
            f"/api/v1/owner/devices/{first_device}/document-ban",
            headers=owner_headers,
        )
        assert banned.status_code == 200, banned.text
        assert banned.json()["status"] == "document_grant_banned"

        first_path = f"/api/v1/documents/{first_doc}"
        denied = client.get(
            first_path,
            headers=_sign_pop_headers(private_key, first_device, first_token, "GET", first_path),
        )
        assert denied.status_code == 403
        assert denied.json()["detail"]["code"] == "DOCUMENT_GRANT_BANNED"

        second_path = f"/api/v1/documents/{second_doc}"
        allowed = client.get(
            second_path,
            headers=_sign_pop_headers(private_key, second_device, second_token, "GET", second_path),
        )
        assert allowed.status_code == 200, allowed.text

        revoked = client.post(
            f"/api/v1/owner/devices/{first_device}/revoke",
            headers=owner_headers,
        )
        assert revoked.status_code == 200, revoked.text
        blocked_reissue = client.post(
            f"/api/v1/owner/documents/{first_doc}/activation-code",
            headers=owner_headers,
        )
        assert blocked_reissue.status_code == 403
        assert blocked_reissue.json()["detail"]["code"] == "DOCUMENT_GRANT_BANNED"

        unbanned = client.post(
            f"/api/v1/owner/devices/{first_device}/document-unban",
            headers=owner_headers,
        )
        assert unbanned.status_code == 200, unbanned.text
        reissued = client.post(
            f"/api/v1/owner/documents/{first_doc}/activation-code",
            headers=owner_headers,
        )
        assert reissued.status_code == 200, reissued.text
        reactivated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": reissued.json()["activation_code"],
                "public_key_spki_b64": public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Shared handset — restored grant",
            },
        )
        assert reactivated.status_code == 200, reactivated.text


def test_global_device_ban_blocks_other_document_grants_and_activation_until_unbanned():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        private_key, public_key = _generate_ec_keypair()
        first_doc, first_device, first_token = _activate_document_with_key(
            client, owner_token, public_key, "Shared handset - primary"
        )
        second_doc, second_device, second_token = _activate_document_with_key(
            client, owner_token, public_key, "Shared handset - secondary"
        )
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        banned = client.post(
            f"/api/v1/owner/devices/{first_device}/global-ban",
            headers=owner_headers,
        )
        assert banned.status_code == 200, banned.text
        assert banned.json()["status"] == "global_device_banned"

        # An already-issued token for another document on the same physical key
        # must receive the installation-wide policy response on every protected
        # Recipient route, including PDF, chat and preparation surfaces.
        protected_requests = [
            ("GET", f"/api/v1/documents/{second_doc}", None),
            ("GET", f"/api/v1/documents/{second_doc}/pages/1", None),
            ("GET", f"/api/v1/documents/{second_doc}/chat", None),
            ("POST", f"/api/v1/documents/{second_doc}/chat/requests", {"initial_message": "Hello"}),
            ("POST", f"/api/v1/documents/{second_doc}/chat/messages", {"body": "Hello"}),
            ("POST", f"/api/v1/documents/{second_doc}/chat/reports", {"category": "other", "details": "Global-ban enforcement regression."}),
            ("POST", f"/api/v1/documents/{second_doc}/chat/close", None),
            ("POST", f"/api/v1/documents/{second_doc}/chat/reopen", None),
            ("POST", f"/api/v1/documents/{second_doc}/chat/block", None),
            ("POST", f"/api/v1/documents/{second_doc}/chat/unblock", None),
            ("GET", f"/api/v1/documents/{second_doc}/preparation", None),
            ("POST", f"/api/v1/documents/{second_doc}/preparation/retry", None),
        ]
        for method, path, body in protected_requests:
            headers = _sign_pop_headers(
                private_key,
                second_device,
                second_token,
                method,
                path,
            )
            response = client.request(method, path, headers=headers, json=body)
            assert response.status_code == 403, (method, path, response.text)
            assert response.json()["detail"]["code"] == "DEVICE_POLICY_BANNED", (method, path, response.text)

        challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": second_device, "document_id": second_doc},
        )
        assert challenge.status_code == 403
        assert challenge.json()["detail"]["code"] == "DEVICE_POLICY_BANNED"

        third_doc, third_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        blocked_activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": third_code,
                "public_key_spki_b64": public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Shared handset — attempted new account",
            },
        )
        assert blocked_activation.status_code == 403
        assert blocked_activation.json()["detail"]["code"] == "DEVICE_POLICY_BANNED"

        unbanned = client.post(
            f"/api/v1/owner/devices/{first_device}/global-unban",
            headers=owner_headers,
        )
        assert unbanned.status_code == 200, unbanned.text
        # Unbanning removes the global policy block, but the ban already revoked
        # every credential bound to this key. A fresh Owner-issued activation code
        # and new key registration are required; old grants must not revive.
        restored_challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": second_device, "document_id": second_doc},
        )
        assert restored_challenge.status_code == 403
        assert restored_challenge.json()["detail"]["code"] == "DEVICE_REVOKED"
        with SessionLocal() as db:
            first_binding = db.get(DeviceBinding, first_device)
            second_binding = db.get(DeviceBinding, second_device)
            assert first_binding is not None and first_binding.is_revoked
            assert second_binding is not None and second_binding.is_revoked
            assert first_binding.access_expires_at is not None
            assert second_binding.access_expires_at is not None






def test_global_device_ban_survives_clear_storage_key_rotation_for_same_android_installation():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        installation_identity_hash = hashlib.sha256(b"android-ssa-id-clear-storage-regression").hexdigest()

        first_private_key, first_public_key = _generate_ec_keypair()
        first_doc, first_device, first_token = _activate_document_with_key(
            client,
            owner_token,
            first_public_key,
            "Same Android installation — before clear storage",
            installation_identity_hash=installation_identity_hash,
        )
        first_key_fingerprint = hashlib.sha256(base64.b64decode(first_public_key)).hexdigest().upper()

        banned = client.post(
            f"/api/v1/owner/devices/{first_device}/global-ban",
            headers=owner_headers,
            json={
                "key_fingerprint": first_key_fingerprint,
                "installation_identity_hash": installation_identity_hash,
            },
        )
        assert banned.status_code == 200, banned.text
        assert banned.json()["status"] == "global_device_banned"

        status = client.post(
            "/api/v1/device-policy/status",
            json={"installation_identity_hash": installation_identity_hash},
        )
        assert status.status_code == 200, status.text
        assert status.json() == {"is_global_device_banned": True}

        # Simulate Android Clear Storage removing the app's Keystore alias: the
        # next install creates a different signing key but reads the same SSAID.
        second_doc, second_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        second_private_key, second_public_key = _generate_ec_keypair()
        blocked = client.post(
            "/api/v1/activate",
            json={
                "activation_code": second_code,
                "public_key_spki_b64": second_public_key,
                "installation_identity_hash": installation_identity_hash,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Same Android installation — after clear storage",
            },
        )
        assert blocked.status_code == 403, blocked.text
        assert blocked.json()["detail"]["code"] == "DEVICE_POLICY_BANNED"

        unbanned = client.post(
            f"/api/v1/owner/devices/{first_device}/global-unban",
            headers=owner_headers,
        )
        assert unbanned.status_code == 200, unbanned.text
        status_after_unban = client.post(
            "/api/v1/device-policy/status",
            json={"installation_identity_hash": installation_identity_hash},
        )
        assert status_after_unban.status_code == 200, status_after_unban.text
        assert status_after_unban.json() == {"is_global_device_banned": False}

        restored = client.post(
            "/api/v1/activate",
            json={
                "activation_code": second_code,
                "public_key_spki_b64": second_public_key,
                "installation_identity_hash": installation_identity_hash,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Same Android installation — after Owner unban",
            },
        )
        assert restored.status_code == 200, restored.text
        assert restored.json()["device_id"]
        with SessionLocal() as db:
            first_binding = db.get(DeviceBinding, first_device)
            assert first_binding is not None and first_binding.is_revoked
            assert first_binding.installation_identity_hash == installation_identity_hash
            second_binding = db.get(DeviceBinding, restored.json()["device_id"])
            assert second_binding is not None
            assert second_binding.installation_identity_hash == installation_identity_hash


def test_global_device_ban_cancels_pending_renewals_for_every_matching_grant():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        private_key, public_key = _generate_ec_keypair()
        first_doc, first_device, _ = _activate_document_with_key(
            client, owner_token, public_key, "Global-ban renewal first grant"
        )
        second_doc, second_device, _ = _activate_document_with_key(
            client, owner_token, public_key, "Global-ban renewal second grant"
        )
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        now = datetime.now(timezone.utc)
        pending_ids = {}

        with SessionLocal() as db:
            for device_id, document_id in (
                (first_device, first_doc),
                (second_device, second_doc),
            ):
                item = RenewalRequest(
                    device_id=device_id,
                    document_id=document_id,
                    status="pending",
                    requested_at=now,
                    decision_deadline=now + timedelta(hours=24),
                )
                db.add(item)
                db.flush()
                pending_ids[device_id] = item.id
                db.add(VaultNotification(
                    device_id=device_id,
                    audience="owner",
                    notification_type="RENEWAL_REQUESTED",
                    title="24-hour access renewal requested",
                    body="A test Recipient requested renewed document access.",
                    related_id=item.id,
                    created_at=now,
                ))
            db.commit()

        banned = client.post(
            f"/api/v1/owner/devices/{first_device}/global-ban",
            headers=owner_headers,
        )
        assert banned.status_code == 200, banned.text

        with SessionLocal() as db:
            for device_id, renewal_id in pending_ids.items():
                renewal = db.get(RenewalRequest, renewal_id)
                assert renewal is not None
                assert renewal.status == "cancelled"
                assert renewal.decided_at is not None
                assert renewal.decided_by_owner_session_id is not None
                owner_notice = db.scalar(
                    select(VaultNotification).where(
                        VaultNotification.related_id == renewal_id,
                        VaultNotification.device_id == device_id,
                        VaultNotification.audience == "owner",
                        VaultNotification.notification_type == "RENEWAL_REQUESTED",
                    )
                )
                assert owner_notice is not None and owner_notice.read_at is not None
                recipient_notice = db.scalar(
                    select(VaultNotification).where(
                        VaultNotification.related_id == renewal_id,
                        VaultNotification.device_id == device_id,
                        VaultNotification.audience == "recipient",
                        VaultNotification.notification_type == "RENEWAL_CANCELLED",
                    )
                )
                assert recipient_notice is not None
                audit = db.scalar(
                    select(SecurityAuditEvent).where(
                        SecurityAuditEvent.event_type == "RENEWAL_CANCELLED_BY_GLOBAL_DEVICE_BAN",
                        SecurityAuditEvent.subject_id == renewal_id,
                    )
                )
                assert audit is not None

        for renewal_id in pending_ids.values():
            late_approval = client.post(
                f"/api/v1/owner/renewal-requests/{renewal_id}/approve",
                headers=owner_headers,
            )
            assert late_approval.status_code == 409
            assert late_approval.json()["detail"]["code"] == "RENEWAL_ALREADY_DECIDED"




def test_document_ban_cancels_renewals_on_replacement_binding_and_unban_restores_all_rows():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        document_id, first_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)

        first_private, first_public = _generate_ec_keypair()
        first_activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": first_code,
                "public_key_spki_b64": first_public,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Original document grant",
            },
        )
        assert first_activation.status_code == 200, first_activation.text
        original_device_id = first_activation.json()["device_id"]

        revoked = client.post(
            f"/api/v1/owner/devices/{original_device_id}/revoke",
            headers=owner_headers,
        )
        assert revoked.status_code == 200, revoked.text

        replacement_code = client.post(
            f"/api/v1/owner/documents/{document_id}/activation-code",
            headers=owner_headers,
        )
        assert replacement_code.status_code == 200, replacement_code.text
        replacement_private, replacement_public = _generate_ec_keypair()
        replacement_activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": replacement_code.json()["activation_code"],
                "public_key_spki_b64": replacement_public,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Replacement document grant",
            },
        )
        assert replacement_activation.status_code == 200, replacement_activation.text
        replacement_device_id = replacement_activation.json()["device_id"]

        now = datetime.now(timezone.utc)
        with SessionLocal() as db:
            renewal = RenewalRequest(
                device_id=replacement_device_id,
                document_id=document_id,
                status="pending",
                requested_at=now,
                decision_deadline=now + timedelta(hours=24),
            )
            db.add(renewal)
            db.flush()
            renewal_id = renewal.id
            db.add(VaultNotification(
                device_id=replacement_device_id,
                audience="owner",
                notification_type="RENEWAL_REQUESTED",
                title="24-hour access renewal requested",
                body="A replacement Recipient grant requested renewal.",
                related_id=renewal_id,
                created_at=now,
            ))
            db.commit()

        banned = client.post(
            f"/api/v1/owner/devices/{original_device_id}/document-ban",
            headers=owner_headers,
        )
        assert banned.status_code == 200, banned.text

        with SessionLocal() as db:
            pending = db.get(RenewalRequest, renewal_id)
            assert pending is not None and pending.status == "cancelled"
            replacement = db.get(DeviceBinding, replacement_device_id)
            assert replacement is not None and replacement.is_document_banned is True
            notice = db.scalar(
                select(VaultNotification).where(
                    VaultNotification.related_id == renewal_id,
                    VaultNotification.audience == "recipient",
                    VaultNotification.notification_type == "RENEWAL_CANCELLED",
                )
            )
            assert notice is not None

        unbanned = client.post(
            f"/api/v1/owner/devices/{original_device_id}/document-unban",
            headers=owner_headers,
        )
        assert unbanned.status_code == 200, unbanned.text

        with SessionLocal() as db:
            original = db.get(DeviceBinding, original_device_id)
            replacement = db.get(DeviceBinding, replacement_device_id)
            assert original is not None and original.is_document_banned is False
            assert replacement is not None and replacement.is_document_banned is False
            document = db.get(Document, document_id)
            assert document is not None and document.is_recipient_banned is False


def test_postgres_global_device_ban_serializes_concurrent_same_key_activation():
    # SQLite's locking model does not implement PostgreSQL advisory locks or
    # SELECT FOR UPDATE. This test is meaningful only in the PostgreSQL CI lane.
    if engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL advisory-lock race test")

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        _, first_device, _ = _activate_document_with_key(
            client, owner_token, _generate_ec_keypair()[1], "Existing installation grant"
        )
        with SessionLocal() as db:
            original = db.get(DeviceBinding, first_device)
            assert original is not None
            fingerprint = original.key_fingerprint
            public_key_spki_b64 = original.public_key_spki_b64

        _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        barrier = Barrier(3)

        def apply_global_ban():
            barrier.wait(timeout=20)
            return client.post(
                f"/api/v1/owner/devices/{first_device}/global-ban",
                headers=owner_headers,
            )

        def activate_same_key():
            barrier.wait(timeout=20)
            return client.post(
                "/api/v1/activate",
                json={
                    "activation_code": activation_code,
                    "public_key_spki_b64": public_key_spki_b64,
                    "key_algorithm": "EC_P256_SHA256",
                    "key_security_level": "TEE",
                    "device_label": "Concurrent same-key activation",
                },
            )

        with ThreadPoolExecutor(max_workers=2) as pool:
            ban_future = pool.submit(apply_global_ban)
            activation_future = pool.submit(activate_same_key)
            barrier.wait(timeout=20)
            banned = ban_future.result(timeout=45)
            activated = activation_future.result(timeout=45)

        assert banned.status_code == 200, banned.text
        assert banned.json()["status"] == "global_device_banned"
        assert activated.status_code in {200, 403}, activated.text
        if activated.status_code == 403:
            assert activated.json()["detail"]["code"] == "DEVICE_POLICY_BANNED"

        with SessionLocal() as db:
            active_ban = db.scalar(
                select(GlobalDeviceBan).where(
                    GlobalDeviceBan.key_fingerprint == fingerprint,
                    GlobalDeviceBan.unbanned_at.is_(None),
                )
            )
            assert active_ban is not None
            all_key_bindings = db.scalars(
                select(DeviceBinding).where(DeviceBinding.key_fingerprint == fingerprint)
            ).all()
            assert all_key_bindings
            assert all(binding.is_revoked for binding in all_key_bindings), (
                "A same-key activation must not survive a completed global-ban transaction."
            )

def test_chat_report_review_block_close_and_reopen_lifecycle():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, device_id, recipient_token, private_key = _activate_recipient_grant(client, owner_token)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        request_path = f"/api/v1/documents/{document_id}/chat/requests"
        created = client.post(
            request_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", request_path),
            json={"initial_message": "Please confirm that you can access this document."},
        )
        assert created.status_code == 201, created.text
        conversation_id = created.json()["conversation_id"]
        request_id = created.json()["id"]

        accept_path = f"/api/v1/owner/chat/conversations/{conversation_id}/requests/{request_id}/accept"
        accepted = client.post(accept_path, headers=owner_headers)
        assert accepted.status_code == 200, accepted.text

        owner_message_path = f"/api/v1/owner/chat/conversations/{conversation_id}/messages"
        owner_message = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "Please review the updated document summary."},
        )
        assert owner_message.status_code == 201, owner_message.text
        message_id = owner_message.json()["id"]

        report_path = f"/api/v1/documents/{document_id}/chat/reports"
        report = client.post(
            report_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", report_path),
            json={
                "message_id": message_id,
                "category": "other",
                "details": "Please review this message.",
            },
        )
        assert report.status_code == 201, report.text
        assert report.json()["status"] == "open"
        assert report.json()["message_body"] == "Please review the updated document summary."

        queue = client.get("/api/v1/owner/chat/reports", headers=owner_headers)
        assert queue.status_code == 200, queue.text
        assert any(item["id"] == report.json()["id"] for item in queue.json()["reports"])

        review_path = f"/api/v1/owner/chat/reports/{report.json()['id']}/review"
        reviewed = client.post(
            review_path,
            headers=owner_headers,
            json={"decision": "hide_message", "review_note": "Hidden after Owner review."},
        )
        assert reviewed.status_code == 200, reviewed.text
        assert reviewed.json()["status"] == "resolved"
        assert reviewed.json()["review_note"] == "Hidden after Owner review."

        recipient_timeline_path = f"/api/v1/documents/{document_id}/chat"
        recipient_timeline = client.get(
            recipient_timeline_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "GET", recipient_timeline_path),
        )
        assert recipient_timeline.status_code == 200, recipient_timeline.text
        assert all(message["id"] != message_id for message in recipient_timeline.json()["messages"])

        owner_block_path = f"/api/v1/owner/chat/conversations/{conversation_id}/block"
        blocked = client.post(owner_block_path, headers=owner_headers)
        assert blocked.status_code == 200, blocked.text
        assert blocked.json()["blocked_by_owner"] is True

        recipient_send_path = f"/api/v1/documents/{document_id}/chat/messages"
        blocked_send = client.post(
            recipient_send_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", recipient_send_path),
            json={"body": "This must not send while blocked."},
        )
        assert blocked_send.status_code == 403
        assert blocked_send.json()["detail"]["code"] == "CHAT_BLOCKED_BY_OWNER"

        owner_unblock_path = f"/api/v1/owner/chat/conversations/{conversation_id}/unblock"
        unblocked = client.post(owner_unblock_path, headers=owner_headers)
        assert unblocked.status_code == 200, unblocked.text
        assert unblocked.json()["blocked_by_owner"] is False

        owner_close_path = f"/api/v1/owner/chat/conversations/{conversation_id}/close"
        closed = client.post(owner_close_path, headers=owner_headers)
        assert closed.status_code == 200, closed.text
        assert closed.json()["is_closed"] is True
        closed_send = client.post(
            recipient_send_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", recipient_send_path),
            json={"body": "This must not send while closed."},
        )
        assert closed_send.status_code == 409
        assert closed_send.json()["detail"]["code"] == "CHAT_CONVERSATION_CLOSED"

        recipient_reopen_path = f"/api/v1/documents/{document_id}/chat/reopen"
        reopened = client.post(
            recipient_reopen_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", recipient_reopen_path),
        )
        assert reopened.status_code == 200, reopened.text
        assert reopened.json()["is_closed"] is False

        recipient_block_path = f"/api/v1/documents/{document_id}/chat/block"
        recipient_block = client.post(
            recipient_block_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", recipient_block_path),
        )
        assert recipient_block.status_code == 200, recipient_block.text
        assert recipient_block.json()["blocked_by_recipient"] is True
        owner_blocked_send = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "This must not send while Recipient blocked."},
        )
        assert owner_blocked_send.status_code == 403
        assert owner_blocked_send.json()["detail"]["code"] == "CHAT_BLOCKED_BY_RECIPIENT"

        recipient_unblock_path = f"/api/v1/documents/{document_id}/chat/unblock"
        recipient_unblock = client.post(
            recipient_unblock_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", recipient_unblock_path),
        )
        assert recipient_unblock.status_code == 200, recipient_unblock.text
        assert recipient_unblock.json()["blocked_by_recipient"] is False

        recipient_close_path = f"/api/v1/documents/{document_id}/chat/close"
        recipient_closed = client.post(
            recipient_close_path,
            headers=_sign_pop_headers(private_key, device_id, recipient_token, "POST", recipient_close_path),
        )
        assert recipient_closed.status_code == 200, recipient_closed.text
        owner_closed_send = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "This must not send after Recipient closes."},
        )
        assert owner_closed_send.status_code == 409
        assert owner_closed_send.json()["detail"]["code"] == "CHAT_CONVERSATION_CLOSED"

        owner_reopen_path = f"/api/v1/owner/chat/conversations/{conversation_id}/reopen"
        owner_reopened = client.post(owner_reopen_path, headers=owner_headers)
        assert owner_reopened.status_code == 200, owner_reopened.text
        assert owner_reopened.json()["is_closed"] is False
        final_send = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "Messaging is available again."},
        )
        assert final_send.status_code == 201, final_send.text

        empty_queue = client.get("/api/v1/owner/chat/reports", headers=owner_headers)
        assert empty_queue.status_code == 200, empty_queue.text
        assert empty_queue.json()["reports"] == []




def test_owner_folder_names_are_case_insensitively_unique_for_create_and_rename():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        suffix = uuid.uuid4().hex[:10]
        first_name = f"Legal Folder {suffix}"
        first = client.post("/api/v1/owner/folders", headers=owner_headers, json={"name": first_name})
        assert first.status_code == 201, first.text

        duplicate_create = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": first_name.swapcase()},
        )
        assert duplicate_create.status_code == 409, duplicate_create.text
        assert duplicate_create.json()["detail"]["code"] == "FOLDER_NAME_EXISTS"

        other = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": f"Other Folder {suffix}"},
        )
        assert other.status_code == 201, other.text
        duplicate_rename = client.patch(
            f"/api/v1/owner/folders/{other.json()['folder_id']}",
            headers=owner_headers,
            json={"name": first_name.upper()},
        )
        assert duplicate_rename.status_code == 409, duplicate_rename.text
        assert duplicate_rename.json()["detail"]["code"] == "FOLDER_NAME_EXISTS"


def test_postgres_concurrent_case_variant_folder_creates_have_one_winner():
    if engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL functional unique-index race test")
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        suffix = uuid.uuid4().hex[:10]
        name = f"Concurrent Folder {suffix}"
        barrier = Barrier(3)

        def create_folder(candidate: str):
            barrier.wait(timeout=20)
            return client.post(
                "/api/v1/owner/folders",
                headers=owner_headers,
                json={"name": candidate},
            )

        with ThreadPoolExecutor(max_workers=2) as pool:
            first = pool.submit(create_folder, name)
            second = pool.submit(create_folder, name.swapcase())
            barrier.wait(timeout=20)
            responses = [first.result(timeout=45), second.result(timeout=45)]

        assert sorted(response.status_code for response in responses) == [201, 409]
        conflict = next(response for response in responses if response.status_code == 409)
        assert conflict.json()["detail"]["code"] == "FOLDER_NAME_EXISTS"
        with SessionLocal() as db:
            folders = db.scalars(
                select(Folder).where(func.lower(Folder.name) == name.lower())
            ).all()
            assert len(folders) == 1




def test_folder_active_device_counts_exclude_document_policy_blocks_and_revocation():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        folder_response = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": f"Active count {uuid.uuid4().hex[:8]}"},
        )
        assert folder_response.status_code == 201, folder_response.text
        folder_id = folder_response.json()["folder_id"]

        upload = client.post(
            "/api/v1/owner/documents",
            headers=owner_headers,
            files={"file": ("folder-count.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Folder count test",
                "recipient_label": "Alex Rivera",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert upload.status_code == 201, upload.text
        document_id = upload.json()["document_id"]
        code = client.post(
            f"/api/v1/owner/documents/{document_id}/activation-code",
            headers=owner_headers,
        )
        assert code.status_code == 200, code.text
        private_key, public_key = _generate_ec_keypair()
        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code.json()["activation_code"],
                "public_key_spki_b64": public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "TEE",
                "device_label": "Folder active-count test",
            },
        )
        assert activation.status_code == 200, activation.text
        device_id = activation.json()["device_id"]

        def folder_item():
            response = client.get("/api/v1/owner/folders", headers=owner_headers)
            assert response.status_code == 200, response.text
            return next(item for item in response.json() if item["folder_id"] == folder_id)["documents"][0]

        assert folder_item()["active_device_count"] == 1

        banned = client.post(
            f"/api/v1/owner/devices/{device_id}/document-ban",
            headers=owner_headers,
        )
        assert banned.status_code == 200, banned.text
        assert folder_item()["active_device_count"] == 0

        unbanned = client.post(
            f"/api/v1/owner/devices/{device_id}/document-unban",
            headers=owner_headers,
        )
        assert unbanned.status_code == 200, unbanned.text
        assert folder_item()["active_device_count"] == 1

        disabled = client.patch(
            f"/api/v1/owner/documents/{document_id}",
            headers=owner_headers,
            json={"is_enabled": False},
        )
        assert disabled.status_code == 200, disabled.text
        assert folder_item()["active_device_count"] == 0

        enabled = client.patch(
            f"/api/v1/owner/documents/{document_id}",
            headers=owner_headers,
            json={"is_enabled": True},
        )
        assert enabled.status_code == 200, enabled.text
        assert folder_item()["active_device_count"] == 1

        revoked = client.post(
            f"/api/v1/owner/devices/{device_id}/revoke",
            headers=owner_headers,
        )
        assert revoked.status_code == 200, revoked.text
        assert folder_item()["active_device_count"] == 0


def test_owner_folder_rejects_mixed_recipient_upload_and_move():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        def create_folder(name: str) -> str:
            response = client.post(
                "/api/v1/owner/folders",
                headers=owner_headers,
                json={"name": name},
            )
            assert response.status_code == 201, response.text
            return response.json()["folder_id"]

        def upload(title: str, recipient: str, folder_id: str):
            return client.post(
                "/api/v1/owner/documents",
                headers=owner_headers,
                files={"file": (f"{title}.pdf", _make_sample_pdf(1), "application/pdf")},
                data={
                    "title": title,
                    "recipient_label": recipient,
                    "owner_note": "",
                    "folder_id": folder_id,
                },
            )

        alex_folder = create_folder("Alex's documents")
        alex_upload = upload("Alex brief", "Alex Rivera", alex_folder)
        assert alex_upload.status_code == 201, alex_upload.text

        # Case-insensitive matching is allowed for the same Recipient.
        alex_second = upload("Alex notes", "alex rivera", alex_folder)
        assert alex_second.status_code == 201, alex_second.text

        mixed_upload = upload("Morgan brief", "Morgan Lee", alex_folder)
        assert mixed_upload.status_code == 409
        assert mixed_upload.json()["detail"]["code"] == "FOLDER_RECIPIENT_MISMATCH"

        morgan_folder = create_folder("Morgan's documents")
        morgan_upload = upload("Morgan notes", "Morgan Lee", morgan_folder)
        assert morgan_upload.status_code == 201, morgan_upload.text
        morgan_document_id = morgan_upload.json()["document_id"]

        rejected_move = client.patch(
            f"/api/v1/owner/documents/{morgan_document_id}/folder",
            headers=owner_headers,
            json={"folder_id": alex_folder},
        )
        assert rejected_move.status_code == 409
        assert rejected_move.json()["detail"]["code"] == "FOLDER_RECIPIENT_MISMATCH"

        empty_folder = create_folder("Unassigned documents")
        allowed_move = client.patch(
            f"/api/v1/owner/documents/{morgan_document_id}/folder",
            headers=owner_headers,
            json={"folder_id": empty_folder},
        )
        assert allowed_move.status_code == 200, allowed_move.text
        assert allowed_move.json()["folder_id"] == empty_folder

        # Deleting a folder must preserve its PDFs and simply unfile them.
        deleted_folder = client.delete(
            f"/api/v1/owner/folders/{alex_folder}",
            headers=owner_headers,
        )
        assert deleted_folder.status_code == 200, deleted_folder.text
        assert deleted_folder.json()["affected_records"] == 2
        remaining_documents = client.get("/api/v1/owner/documents", headers=owner_headers)
        assert remaining_documents.status_code == 200, remaining_documents.text
        preserved = {
            item["document_id"]: item
            for item in remaining_documents.json()
        }
        assert alex_upload.json()["document_id"] in preserved
        assert alex_second.json()["document_id"] in preserved
        assert preserved[alex_upload.json()["document_id"]]["folder_id"] is None
        assert preserved[alex_second.json()["document_id"]]["folder_id"] is None

        blank_recipient = client.post(
            "/api/v1/owner/documents",
            headers=owner_headers,
            files={"file": ("blank-recipient.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Blank recipient",
                "recipient_label": "   ",
                "owner_note": "",
            },
        )
        assert blank_recipient.status_code == 422
        assert blank_recipient.json()["detail"]["code"] == "INVALID_RECIPIENT_LABEL"


def test_owner_storage_cleanup_endpoint_requires_owner_and_retries_exact_keys(monkeypatch):
    store = _FailingDeleteBlobStore()
    store.fail_deletes = False
    blob_key = f"documents/{uuid.uuid4()}.enc"
    store.objects[blob_key] = b"encrypted-orphan"
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)

    with SessionLocal() as db:
        now = datetime.now(timezone.utc)
        db.add(
            SourceBlobCleanup(
                blob_key=blob_key,
                attempt_count=0,
                cleanup_after=now - timedelta(seconds=1),
                created_at=now - timedelta(minutes=1),
                updated_at=now,
            )
        )
        db.commit()

    with TestClient(app) as client:
        unauthenticated = client.post("/api/v1/owner/storage/cleanup")
        assert unauthenticated.status_code == 401

        owner_token = _owner_login(client)
        response = client.post(
            "/api/v1/owner/storage/cleanup",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert response.status_code == 200, response.text
        assert response.json()["deleted"] == 1
        assert response.json()["retry_pending"] == 0

    assert blob_key not in store.objects
    with SessionLocal() as db:
        assert db.scalar(select(SourceBlobCleanup.id).where(SourceBlobCleanup.blob_key == blob_key)) is None
        audit = db.scalar(
            select(SecurityAuditEvent)
            .where(SecurityAuditEvent.event_type == "SOURCE_OBJECT_CLEANUP_RUN")
            .order_by(SecurityAuditEvent.created_at.desc())
        )
        assert audit is not None
        assert audit.subject_type == "storage_cleanup"
        assert audit.owner_session_id is not None
        assert "deleted=1" in audit.reason
        assert blob_key not in audit.reason


def test_owner_storage_inventory_counts_managed_objects_and_requires_owner():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        assert document_id
        with SessionLocal() as db:
            assert db.scalar(select(SourceBlobCleanup.id)) is None

        headers = {"Authorization": f"Bearer {owner_token}"}
        response = client.get("/api/v1/owner/storage/inventory", headers=headers)
        assert response.status_code == 200, response.text
        payload = response.json()
        assert payload["source_object_count"] == 1
        assert payload["source_bytes"] > 0
        assert payload["prepared_page_object_count"] == 0
        assert payload["prepared_page_bytes"] == 0
        assert payload["total_object_count"] == 1
        assert payload["total_bytes"] == payload["source_bytes"]

        unauthenticated = client.get("/api/v1/owner/storage/inventory")
        assert unauthenticated.status_code == 401


class _FailingDeleteBlobStore:
    def __init__(self):
        self.objects: dict[str, bytes] = {}
        self.fail_deletes = True

    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None:
        self.objects[blob_key] = ciphertext

    def get_encrypted_blob(self, blob_key: str) -> bytes:
        return self.objects[blob_key]

    def delete_encrypted_blob(self, blob_key: str) -> None:
        if self.fail_deletes:
            raise OSError("injected object-store deletion failure")
        self.objects.pop(blob_key, None)

    def get_inventory(self, prefixes: tuple[str, ...]) -> dict[str, tuple[int, int]]:
        return {
            prefix: (
                sum(1 for key in self.objects if key.startswith(prefix)),
                sum(len(value) for key, value in self.objects.items() if key.startswith(prefix)),
            )
            for prefix in prefixes
        }


def test_source_pdf_upload_commit_failure_keeps_retryable_exact_key_cleanup(monkeypatch):
    store = _FailingDeleteBlobStore()
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)

    with TestClient(app) as client:
        owner_token = _owner_login(client)

        original_commit = Session.commit

        def fail_document_commit(session):
            if any(isinstance(entity, Document) for entity in session.new):
                raise SQLAlchemyError("injected Document commit failure")
            return original_commit(session)

        monkeypatch.setattr(Session, "commit", fail_document_commit)
        response = client.post(
            "/api/v1/owner/documents",
            headers={"Authorization": f"Bearer {owner_token}"},
            files={"file": ("orphan-risk.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Orphan risk",
                "recipient_label": "Alex Rivera",
                "owner_note": "",
            },
        )

    assert response.status_code == 503, response.text
    assert response.json()["detail"]["code"] == "DOCUMENT_RECORD_SAVE_FAILED"
    assert len(store.objects) == 1

    with SessionLocal() as db:
        intent = db.scalar(select(SourceBlobCleanup))
        assert intent is not None
        assert intent.blob_key in store.objects
        assert intent.blob_key.startswith("documents/")
        assert intent.attempt_count == 1
        quota = db.get(StorageQuotaLock, 1)
        assert quota is not None
        assert quota.last_reconciled_at is None
        assert db.scalar(select(Document.id).where(Document.blob_key == intent.blob_key)) is None
        blob_key = intent.blob_key
        intent.cleanup_after = datetime.now(timezone.utc) - timedelta(seconds=1)
        db.commit()

        store.fail_deletes = False
        summary = process_source_blob_cleanup(db, store, limit=5)
        assert summary == {
            "checked": 1,
            "deleted": 1,
            "preserved": 0,
            "retry_pending": 0,
            "blocked": 0,
        }
        assert db.scalar(select(SourceBlobCleanup.id).where(SourceBlobCleanup.blob_key == blob_key)) is None

    assert blob_key not in store.objects


def test_source_pdf_upload_recovers_when_commit_succeeded_but_ack_was_lost(monkeypatch):
    store = _FailingDeleteBlobStore()
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        original_commit = Session.commit

        def commit_then_lose_ack(session):
            contains_document = any(isinstance(entity, Document) for entity in session.new)
            result = original_commit(session)
            if contains_document:
                raise SQLAlchemyError("injected lost commit acknowledgement")
            return result

        monkeypatch.setattr(Session, "commit", commit_then_lose_ack)
        response = client.post(
            "/api/v1/owner/documents",
            headers={"Authorization": f"Bearer {owner_token}"},
            files={"file": ("ack-lost.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Acknowledgement lost",
                "recipient_label": "Alex Rivera",
                "owner_note": "",
            },
        )

    assert response.status_code == 201, response.text
    assert len(store.objects) == 1
    with SessionLocal() as db:
        saved = db.get(Document, response.json()["document_id"])
        assert saved is not None
        assert db.scalar(select(SourceBlobCleanup.id)) is None
        assert saved.blob_key in store.objects


def test_owner_pdf_upload_replays_same_idempotency_key_without_creating_duplicate_object(monkeypatch):
    store = _FailingDeleteBlobStore()
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)
    request_key = str(uuid.uuid4())
    pdf_bytes = _make_sample_pdf(1)
    data = {"title": "Retry-safe upload", "recipient_label": "Alex Rivera", "owner_note": "Private note"}

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}", "Idempotency-Key": request_key}
        first = client.post(
            "/api/v1/owner/documents", headers=headers,
            files={"file": ("retry-safe.pdf", pdf_bytes, "application/pdf")}, data=data,
        )
        assert first.status_code == 201, first.text
        # Model the client not receiving/retaining the first successful response.
        retry = client.post(
            "/api/v1/owner/documents", headers=headers,
            files={"file": ("retry-safe.pdf", pdf_bytes, "application/pdf")}, data=data,
        )

    assert retry.status_code == 201, retry.text
    assert retry.json()["document_id"] == first.json()["document_id"]
    assert len(store.objects) == 1
    with SessionLocal() as db:
        assert db.query(Document).count() == 1
        document = db.get(Document, first.json()["document_id"])
        assert document is not None
        assert document.upload_request_key == request_key
        assert document.upload_request_fingerprint is not None
        assert db.query(SourceBlobCleanup).count() == 0
        quota = db.get(StorageQuotaLock, 1)
        if quota is not None:
            db.delete(quota)
            db.commit()


def test_owner_pdf_upload_rejects_reused_idempotency_key_for_changed_payload(monkeypatch):
    store = _FailingDeleteBlobStore()
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)
    request_key = str(uuid.uuid4())

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}", "Idempotency-Key": request_key}
        first = client.post(
            "/api/v1/owner/documents", headers=headers,
            files={"file": ("retry-safe.pdf", _make_sample_pdf(1), "application/pdf")},
            data={"title": "Original metadata", "recipient_label": "Alex Rivera", "owner_note": ""},
        )
        assert first.status_code == 201, first.text
        conflict = client.post(
            "/api/v1/owner/documents", headers=headers,
            files={"file": ("retry-safe.pdf", _make_sample_pdf(1), "application/pdf")},
            data={"title": "Changed metadata", "recipient_label": "Alex Rivera", "owner_note": ""},
        )
        content_conflict = client.post(
            "/api/v1/owner/documents", headers=headers,
            files={"file": ("retry-safe.pdf", _make_sample_pdf(2), "application/pdf")},
            data={"title": "Original metadata", "recipient_label": "Alex Rivera", "owner_note": ""},
        )

    assert conflict.status_code == 409, conflict.text
    assert conflict.json()["detail"]["code"] == "IDEMPOTENCY_KEY_REUSED"
    assert content_conflict.status_code == 409, content_conflict.text
    assert content_conflict.json()["detail"]["code"] == "IDEMPOTENCY_KEY_REUSED"
    assert len(store.objects) == 1
    with SessionLocal() as db:
        assert db.query(Document).count() == 1
        assert db.query(SourceBlobCleanup).count() == 0
        quota = db.get(StorageQuotaLock, 1)
        if quota is not None:
            db.delete(quota)
            db.commit()


def test_postgres_concurrent_owner_upload_retries_with_same_key_create_one_document(monkeypatch):
    if engine.dialect.name != "postgresql":
        pytest.skip("PostgreSQL quota-row serialization test")

    store = _FailingDeleteBlobStore()
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)
    request_key = str(uuid.uuid4())
    pdf_bytes = _make_sample_pdf(1)
    # Exercise the first-ever writer case: PostgreSQL has no quota singleton row.
    # Concurrent requests must race safely to create it, then serialize on the row.
    with SessionLocal() as db:
        quota = db.get(StorageQuotaLock, 1)
        if quota is not None:
            db.delete(quota)
            db.commit()

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {
            "Authorization": f"Bearer {owner_token}",
            "Idempotency-Key": request_key,
        }
        barrier = Barrier(3)

        def upload_same_operation():
            barrier.wait(timeout=20)
            return client.post(
                "/api/v1/owner/documents",
                headers=headers,
                files={"file": ("concurrent-retry.pdf", pdf_bytes, "application/pdf")},
                data={
                    "title": "Concurrent retry",
                    "recipient_label": "Alex Rivera",
                    "owner_note": "Same operation",
                },
            )

        with ThreadPoolExecutor(max_workers=2) as pool:
            first = pool.submit(upload_same_operation)
            second = pool.submit(upload_same_operation)
            barrier.wait(timeout=20)
            responses = [first.result(timeout=60), second.result(timeout=60)]

    assert [response.status_code for response in responses] == [201, 201], [response.text for response in responses]
    assert responses[0].json()["document_id"] == responses[1].json()["document_id"]
    assert len(store.objects) == 1
    with SessionLocal() as db:
        documents = db.scalars(
            select(Document).where(Document.upload_request_key == request_key)
        ).all()
        assert len(documents) == 1
        assert len(store.objects) == 1
        assert db.scalar(select(SourceBlobCleanup.id)) is None
        # This integration test creates the first quota singleton row on purpose;
        # remove it so later malformed-inventory tests still begin from an empty DB.
        quota = db.get(StorageQuotaLock, 1)
        if quota is not None:
            db.delete(quota)
            db.commit()


def test_owner_pdf_upload_rejects_malformed_idempotency_key_before_storage(monkeypatch):
    store = _FailingDeleteBlobStore()
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        response = client.post(
            "/api/v1/owner/documents",
            headers={"Authorization": f"Bearer {owner_token}", "Idempotency-Key": "not-a-uuid"},
            files={"file": ("bad-key.pdf", _make_sample_pdf(1), "application/pdf")},
            data={"title": "Bad key", "recipient_label": "Alex Rivera", "owner_note": ""},
        )
    assert response.status_code == 400, response.text
    assert response.json()["detail"]["code"] == "INVALID_IDEMPOTENCY_KEY"
    assert store.objects == {}


def test_source_blob_cleanup_preserves_any_object_referenced_by_document():
    store = _FailingDeleteBlobStore()
    now = datetime.now(timezone.utc)
    blob_key = f"documents/{uuid.uuid4()}.enc"
    store.objects[blob_key] = b"encrypted-pdf"

    with SessionLocal() as db:
        db.add(
            Document(
                id=str(uuid.uuid4()),
                title="Retained PDF",
                recipient_label="Alex Rivera",
                owner_note="",
                blob_key=blob_key,
                wrapped_dek_b64="wrapped",
                dek_nonce_b64="nonce",
                pdf_nonce_b64="nonce",
                file_size_bytes=128,
                page_count=1,
                plaintext_sha256="a" * 64,
                is_enabled=True,
            )
        )
        db.add(
            SourceBlobCleanup(
                blob_key=blob_key,
                attempt_count=0,
                cleanup_after=now - timedelta(seconds=1),
                created_at=now - timedelta(minutes=1),
                updated_at=now,
            )
        )
        db.commit()

        summary = process_source_blob_cleanup(db, store, limit=5, now=now)
        assert summary["preserved"] == 1
        assert summary["deleted"] == 0
        assert store.objects[blob_key] == b"encrypted-pdf"
        assert db.scalar(select(SourceBlobCleanup.id).where(SourceBlobCleanup.blob_key == blob_key)) is None


def test_source_blob_cleanup_never_deletes_unmanaged_keys():
    store = _FailingDeleteBlobStore()
    now = datetime.now(timezone.utc)
    untrusted_key = "other-prefix/private-object.enc"
    store.objects[untrusted_key] = b"must-not-delete"

    with SessionLocal() as db:
        db.add(
            SourceBlobCleanup(
                blob_key=untrusted_key,
                attempt_count=0,
                cleanup_after=now - timedelta(seconds=1),
                created_at=now - timedelta(minutes=1),
                updated_at=now,
            )
        )
        db.commit()

        summary = process_source_blob_cleanup(db, store, limit=5, now=now)
        assert summary["blocked"] == 1
        assert summary["deleted"] == 0
        assert store.objects[untrusted_key] == b"must-not-delete"
        blocked = db.scalar(select(SourceBlobCleanup).where(SourceBlobCleanup.blob_key == untrusted_key))
        assert blocked is not None
        assert blocked.last_error_code == "INVALID_MANAGED_KEY"

def test_managed_storage_cap_cannot_be_overridden_above_free_allowance():
    with pytest.raises(ValidationError):
        Settings(MAX_MANAGED_STORAGE_BYTES=4_000_000_001)


def test_owner_document_delete_invalidates_storage_inventory_after_object_removal():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        headers = {"Authorization": f"Bearer {owner_token}"}

        deleted = client.delete(
            f"/api/v1/owner/documents/{document_id}",
            headers=headers,
        )
        assert deleted.status_code == 200, deleted.text
        assert deleted.json()["status"] == "deleted"

        with SessionLocal() as db:
            assert db.get(Document, document_id) is None
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None
            assert quota.last_reconciled_at is None

        inventory = client.get("/api/v1/owner/storage/inventory", headers=headers)
        assert inventory.status_code == 200, inventory.text
        assert inventory.json()["total_object_count"] == 0
        assert inventory.json()["total_bytes"] == 0


def test_owner_upload_fails_closed_when_managed_storage_quota_is_reached(monkeypatch):
    store = _FailingDeleteBlobStore()
    existing_key = f"documents/{uuid.uuid4()}.enc"
    store.objects[existing_key] = b"x" * 1_048_576
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)
    monkeypatch.setenv("MAX_MANAGED_STORAGE_BYTES", "1048576")
    get_settings.cache_clear()

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        response = client.post(
            "/api/v1/owner/documents",
            headers={"Authorization": f"Bearer {owner_token}"},
            files={"file": ("over-quota.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Over quota",
                "recipient_label": "Alex Rivera",
                "owner_note": "",
            },
        )

    assert response.status_code == 507, response.text
    assert response.json()["detail"]["code"] == "STORAGE_QUOTA_EXCEEDED"
    assert list(store.objects) == [existing_key]
    with SessionLocal() as db:
        assert db.scalar(select(Document.id)) is None
        assert db.scalar(select(SourceBlobCleanup.id)) is None



def test_storage_quota_serializes_writes_and_reconciles_stale_inventory():
    class CountingStore(_FailingDeleteBlobStore):
        def __init__(self):
            super().__init__()
            self.inventory_calls = 0

        def get_inventory(self, prefixes):
            self.inventory_calls += 1
            return super().get_inventory(prefixes)

    store = CountingStore()
    now = datetime.now(timezone.utc)
    first_key = f"documents/{uuid.uuid4()}.enc"

    with SessionLocal() as db:
        quota_lock = lock_storage_capacity(db, store, 8, 10, now=now)
        store.put_encrypted_blob(first_key, b"12345678")
        record_managed_storage_write(quota_lock, 8)
        db.commit()

        assert store.inventory_calls == 1
        with pytest.raises(StorageQuotaExceeded):
            lock_storage_capacity(db, store, 3, 10, now=now + timedelta(seconds=10))
        db.rollback()

        # The fresh cache must use the committed counter, not skip the write.
        assert store.inventory_calls == 1

        # After the reconciliation window, measure actual object-store bytes again.
        second_key = f"documents/{uuid.uuid4()}.enc"
        refreshed_at = now + timedelta(seconds=61)
        quota_lock = lock_storage_capacity(db, store, 2, 10, now=refreshed_at)
        assert quota_lock.managed_bytes == 8
        store.put_encrypted_blob(second_key, b"90")
        record_managed_storage_write(quota_lock, 2)
        db.commit()
        assert store.inventory_calls == 2

    with SessionLocal() as db:
        persisted = db.get(StorageQuotaLock, 1)
        assert persisted is not None
        assert persisted.managed_bytes == 10


def test_exact_key_cleanup_invalidates_cached_storage_inventory():
    store = _FailingDeleteBlobStore()
    store.fail_deletes = False
    now = datetime.now(timezone.utc)
    blob_key = f"documents/{uuid.uuid4()}.enc"
    store.objects[blob_key] = b"expired-source-object"

    with SessionLocal() as db:
        db.add(
            StorageQuotaLock(
                id=1,
                managed_bytes=len(store.objects[blob_key]),
                last_reconciled_at=now,
                updated_at=now,
            )
        )
        db.add(
            SourceBlobCleanup(
                blob_key=blob_key,
                attempt_count=0,
                cleanup_after=now - timedelta(seconds=1),
                created_at=now - timedelta(minutes=1),
                updated_at=now,
            )
        )
        db.commit()

        summary = process_source_blob_cleanup(db, store, limit=5, now=now)
        assert summary["deleted"] == 1
        quota = db.get(StorageQuotaLock, 1)
        assert quota is not None
        assert quota.last_reconciled_at is None
        assert blob_key not in store.objects


def test_storage_quota_fails_closed_when_inventory_is_unavailable():
    class UnavailableInventoryStore(_FailingDeleteBlobStore):
        def get_inventory(self, prefixes):
            raise OSError("injected ListBucket permission failure")

    with SessionLocal() as db:
        with pytest.raises(StorageQuotaUnavailable):
            lock_storage_capacity(
                db,
                UnavailableInventoryStore(),
                additional_bytes=1,
                max_managed_bytes=100,
            )
        db.rollback()


def test_source_pdf_upload_returns_success_when_commit_acknowledgement_is_lost(monkeypatch):
    store = _FailingDeleteBlobStore()
    monkeypatch.setattr(main_module, "get_blob_store", lambda _settings: store)

    with TestClient(app) as client:
        owner_token = _owner_login(client)
        original_commit = Session.commit
        injected = {"done": False}

        def commit_then_lose_acknowledgement(session):
            if not injected["done"] and any(isinstance(entity, Document) for entity in session.new):
                original_commit(session)
                injected["done"] = True
                raise SQLAlchemyError("injected lost commit acknowledgement")
            return original_commit(session)

        monkeypatch.setattr(Session, "commit", commit_then_lose_acknowledgement)
        response = client.post(
            "/api/v1/owner/documents",
            headers={"Authorization": f"Bearer {owner_token}"},
            files={"file": ("committed.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Committed despite acknowledgement loss",
                "recipient_label": "Alex Rivera",
                "owner_note": "",
            },
        )

    assert response.status_code == 201, response.text
    document_id = response.json()["document_id"]
    with SessionLocal() as db:
        document = db.get(Document, document_id)
        assert document is not None
        assert document.blob_key in store.objects
        assert db.scalar(select(SourceBlobCleanup.id)) is None


def _create_folder_with_two_documents_for_recovery_test(client: TestClient, owner_token: str):
    owner_headers = {"Authorization": f"Bearer {owner_token}"}
    folder = client.post(
        "/api/v1/owner/folders",
        headers=owner_headers,
        json={"name": f"Recovery folder {uuid.uuid4().hex[:8]}"},
    )
    assert folder.status_code == 201, folder.text
    folder_id = folder.json()["folder_id"]
    documents = []
    for title in ("Recovery document one", "Recovery document two"):
        upload = client.post(
            "/api/v1/owner/documents",
            headers=owner_headers,
            files={"file": (f"{title}.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": title,
                "recipient_label": "Alex Rivera",
                "owner_note": "",
            },
        )
        assert upload.status_code == 201, upload.text
        document_id = upload.json()["document_id"]
        move = client.patch(
            f"/api/v1/owner/documents/{document_id}/folder",
            headers=owner_headers,
            json={"folder_id": folder_id},
        )
        assert move.status_code == 200, move.text
        documents.append(document_id)
    return folder_id, documents


def test_folder_activation_batch_preserves_each_document_original_device_recovery_lock():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        folder_id, (locked_document_id, ordinary_document_id) = (
            _create_folder_with_two_documents_for_recovery_test(client, owner_token)
        )
        recovery_fingerprint = uuid.uuid4().hex[:16].upper()
        now = datetime.now(timezone.utc)
        with SessionLocal() as db:
            locked_document = db.get(Document, locked_document_id)
            assert locked_document is not None
            locked_document.global_ban_recovery_fingerprint = recovery_fingerprint
            db.add(
                GlobalDeviceBan(
                    key_fingerprint=recovery_fingerprint,
                    reason="Recovered from global device ban",
                    banned_at=now - timedelta(hours=1),
                    unbanned_at=now,
                )
            )
            db.commit()

        issued = client.post(
            f"/api/v1/owner/folders/{folder_id}/activation-codes",
            headers=owner_headers,
        )
        assert issued.status_code == 200, issued.text
        codes = {item["document_id"]: item for item in issued.json()["codes"]}
        assert set(codes) == {locked_document_id, ordinary_document_id}

        with SessionLocal() as db:
            locked_code = db.scalar(
                select(ActivationCode).where(
                    ActivationCode.activation_ref == codes[locked_document_id]["activation_ref"]
                )
            )
            ordinary_code = db.scalar(
                select(ActivationCode).where(
                    ActivationCode.activation_ref == codes[ordinary_document_id]["activation_ref"]
                )
            )
            assert locked_code is not None
            assert ordinary_code is not None
            assert locked_code.required_key_fingerprint == recovery_fingerprint
            assert ordinary_code.required_key_fingerprint is None


def test_folder_activation_batch_rejects_still_active_global_ban_recovery_lock():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        folder_id, (locked_document_id, _ordinary_document_id) = (
            _create_folder_with_two_documents_for_recovery_test(client, owner_token)
        )
        recovery_fingerprint = uuid.uuid4().hex[:16].upper()
        with SessionLocal() as db:
            locked_document = db.get(Document, locked_document_id)
            assert locked_document is not None
            locked_document.global_ban_recovery_fingerprint = recovery_fingerprint
            db.add(
                GlobalDeviceBan(
                    key_fingerprint=recovery_fingerprint,
                    reason="Active global device ban",
                    banned_at=datetime.now(timezone.utc),
                    unbanned_at=None,
                )
            )
            db.commit()

        denied = client.post(
            f"/api/v1/owner/folders/{folder_id}/activation-codes",
            headers=owner_headers,
        )
        assert denied.status_code == 403, denied.text
        assert denied.json()["detail"]["code"] == "DEVICE_POLICY_BANNED"


def test_folder_activation_batch_rejects_different_locked_device_identities():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        folder_id, (first_document_id, second_document_id) = (
            _create_folder_with_two_documents_for_recovery_test(client, owner_token)
        )
        fingerprints = {
            first_document_id: uuid.uuid4().hex[:16].upper(),
            second_document_id: uuid.uuid4().hex[:16].upper(),
        }
        now = datetime.now(timezone.utc)
        with SessionLocal() as db:
            for document_id, fingerprint in fingerprints.items():
                document = db.get(Document, document_id)
                assert document is not None
                document.global_ban_recovery_fingerprint = fingerprint
                db.add(
                    GlobalDeviceBan(
                        key_fingerprint=fingerprint,
                        reason="Previously banned device",
                        banned_at=now - timedelta(hours=1),
                        unbanned_at=now,
                    )
                )
            db.commit()

        denied = client.post(
            f"/api/v1/owner/folders/{folder_id}/activation-codes",
            headers=owner_headers,
        )
        assert denied.status_code == 409, denied.text
        assert denied.json()["detail"]["code"] == "FOLDER_RECOVERY_IDENTITY_MISMATCH"



def test_pre_mfa_owner_sessions_are_blocked_and_revoked_when_mfa_is_enabled(monkeypatch):
    monkeypatch.setenv("OWNER_MFA_REQUIRED", "false")
    monkeypatch.delenv("OWNER_MFA_ENROLLMENT_SECRET", raising=False)
    get_settings.cache_clear()
    passphrase = "Correct-Horse-Battery-Staple-2026!"
    bootstrap_secret = "Owner-MFA-bootstrap-secret-32bytes-minimum"

    try:
        with TestClient(app) as client:
            # Simulate a still-live Owner session created before deployment of
            # mandatory MFA. It must lose access as soon as the policy is active.
            legacy_token = _owner_login(client, passphrase=passphrase)
            legacy_headers = {"Authorization": f"Bearer {legacy_token}"}
            before_policy = client.get("/api/v1/owner/audit-events", headers=legacy_headers)
            assert before_policy.status_code == 200, before_policy.text

            monkeypatch.setenv("OWNER_MFA_REQUIRED", "true")
            monkeypatch.setenv("OWNER_MFA_ENROLLMENT_SECRET", bootstrap_secret)
            get_settings.cache_clear()

            blocked_legacy_session = client.get(
                "/api/v1/owner/audit-events",
                headers=legacy_headers,
            )
            assert blocked_legacy_session.status_code == 403
            assert blocked_legacy_session.json()["detail"]["code"] == "OWNER_MFA_SETUP_REQUIRED"

            enrollment = client.post(
                "/api/v1/owner/auth/mfa/enroll",
                json={"passphrase": passphrase, "bootstrap_secret": bootstrap_secret},
            )
            assert enrollment.status_code == 200, enrollment.text
            encoded_secret = enrollment.json()["secret_base32"]
            secret = mfa_module.base64.b32decode(
                encoded_secret + "=" * ((8 - len(encoded_secret) % 8) % 8)
            )
            totp_code = mfa_module.generate_totp_code(secret)

            confirmed = client.post(
                "/api/v1/owner/auth/mfa/confirm",
                json={"passphrase": passphrase, "totp_code": totp_code},
            )
            assert confirmed.status_code == 200, confirmed.text

            # Enabling MFA revokes every session that existed before confirmation.
            after_confirmation = client.get(
                "/api/v1/owner/audit-events",
                headers=legacy_headers,
            )
            assert after_confirmation.status_code == 401
            assert after_confirmation.json()["detail"]["code"] == "OWNER_SESSION_REVOKED"

            with SessionLocal() as db:
                legacy_session = db.scalar(
                    select(OwnerSession).where(
                        OwnerSession.token_hash == hash_session_token(legacy_token)
                    )
                )
                assert legacy_session is not None
                assert legacy_session.is_revoked is True
    finally:
        get_settings.cache_clear()


def test_owner_mfa_enrollment_enforces_totp_replay_recovery_codes_and_rotation(monkeypatch):
    bootstrap_secret = "🔐" * 32
    monkeypatch.setenv("OWNER_MFA_REQUIRED", "true")
    monkeypatch.setenv("OWNER_MFA_ENROLLMENT_SECRET", bootstrap_secret)
    get_settings.cache_clear()
    original_time = mfa_module.time.time
    frozen_time = int(original_time())

    with TestClient(app) as client:
        passphrase = "Correct-Horse-Battery-Staple-2026!"
        blocked_login = client.post("/api/v1/owner/auth/login", json={"passphrase": passphrase})
        assert blocked_login.status_code == 403
        assert "no-store" in blocked_login.headers["cache-control"].lower()
        assert blocked_login.json()["detail"]["code"] == "OWNER_MFA_SETUP_REQUIRED"
        with SessionLocal() as db:
            setup_event = db.scalar(
                select(SecurityAuditEvent).where(
                    SecurityAuditEvent.event_type == "OWNER_MFA_SETUP_REQUIRED"
                )
            )
            assert setup_event is not None

        denied = client.post(
            "/api/v1/owner/auth/mfa/enroll",
            json={"passphrase": passphrase, "bootstrap_secret": "wrong-bootstrap-secret-value-123456"},
        )
        assert denied.status_code == 401

        enrollment = client.post(
            "/api/v1/owner/auth/mfa/enroll",
            json={
                "passphrase": passphrase,
                "bootstrap_secret": bootstrap_secret,
            },
        )
        assert enrollment.status_code == 200, enrollment.text
        assert "no-store" in enrollment.headers["cache-control"].lower()
        data = enrollment.json()
        assert data["secret_base32"]
        assert data["otpauth_uri"].startswith("otpauth://totp/FolioVault%3AFolioVault%20Owner?")
        repeated = client.post(
            "/api/v1/owner/auth/mfa/enroll",
            json={
                "passphrase": passphrase,
                "bootstrap_secret": bootstrap_secret,
            },
        )
        assert repeated.json()["secret_base32"] == data["secret_base32"]

        with SessionLocal() as db:
            credential = db.scalar(select(OwnerCredential).where(OwnerCredential.is_active.is_(True)))
            assert credential is not None
            assert credential.mfa_secret_encrypted
            assert data["secret_base32"] not in credential.mfa_secret_encrypted
            assert credential.mfa_enabled is False

        secret = mfa_module.base64.b32decode(data["secret_base32"] + "=" * ((8 - len(data["secret_base32"]) % 8) % 8))
        invalid_confirmation = client.post(
            "/api/v1/owner/auth/mfa/confirm",
            json={"passphrase": passphrase, "totp_code": "000000"},
        )
        assert invalid_confirmation.status_code == 401

        confirmation_code = mfa_module.generate_totp_code(secret, timestamp=frozen_time)
        confirmed = client.post(
            "/api/v1/owner/auth/mfa/confirm",
            json={"passphrase": passphrase, "totp_code": confirmation_code},
        )
        assert confirmed.status_code == 200, confirmed.text
        assert "no-store" in confirmed.headers["cache-control"].lower()
        recovery_codes = confirmed.json()["recovery_codes"]
        assert len(recovery_codes) == 10
        assert len(set(recovery_codes)) == 10

        replay = client.post(
            "/api/v1/owner/auth/login",
            json={"passphrase": passphrase, "mfa_code": confirmation_code},
        )
        assert replay.status_code == 401
        assert replay.json()["detail"]["code"] == "OWNER_MFA_REQUIRED"

        monkeypatch.setattr(mfa_module.time, "time", lambda: frozen_time + 30)
        next_totp = mfa_module.generate_totp_code(secret, timestamp=frozen_time + 30)
        login = client.post(
            "/api/v1/owner/auth/login",
            json={"passphrase": passphrase, "mfa_code": next_totp},
        )
        assert login.status_code == 200, login.text
        assert "no-store" in login.headers["cache-control"].lower()
        auth = {"Authorization": f"Bearer {login.json()['session_token']}"}

        rotated = client.post(
            "/api/v1/owner/auth/rotate",
            headers=auth,
            json={
                "current_passphrase": passphrase,
                "new_passphrase": "New-Longer-Owner-Passphrase-2026!",
            },
        )
        assert rotated.status_code == 200, rotated.text
        assert "no-store" in rotated.headers["cache-control"].lower()

        with SessionLocal() as db:
            credentials = db.scalars(
                select(OwnerCredential).order_by(OwnerCredential.version.asc())
            ).all()
            assert len(credentials) == 2
            assert credentials[0].mfa_enabled is True
            assert credentials[1].mfa_enabled is True
            assert credentials[1].mfa_secret_encrypted == credentials[0].mfa_secret_encrypted
            remaining_codes = db.scalars(
                select(OwnerMfaRecoveryCode).where(
                    OwnerMfaRecoveryCode.owner_credential_id == credentials[1].id,
                    OwnerMfaRecoveryCode.used_at.is_(None),
                )
            ).all()
            assert len(remaining_codes) == 10

        # An unused recovery code survives credential rotation and is consumed once.
        recovery_login = client.post(
            "/api/v1/owner/auth/login",
            json={
                "passphrase": "New-Longer-Owner-Passphrase-2026!",
                "mfa_code": recovery_codes[0],
            },
        )
        assert recovery_login.status_code == 200, recovery_login.text
        assert "no-store" in recovery_login.headers["cache-control"].lower()
        reused_recovery = client.post(
            "/api/v1/owner/auth/login",
            json={
                "passphrase": "New-Longer-Owner-Passphrase-2026!",
                "mfa_code": recovery_codes[0],
            },
        )
        assert reused_recovery.status_code == 401

    get_settings.cache_clear()




def test_invalid_recovery_input_cannot_match_invalid_hash_sentinel_row(monkeypatch):
    monkeypatch.setenv("OWNER_MFA_REQUIRED", "true")
    bootstrap_secret = "Owner-MFA-bootstrap-secret-32bytes-minimum"
    monkeypatch.setenv("OWNER_MFA_ENROLLMENT_SECRET", bootstrap_secret)
    get_settings.cache_clear()
    passphrase = "Correct-Horse-Battery-Staple-2026!"

    try:
        with TestClient(app) as client:
            enrollment = client.post(
                "/api/v1/owner/auth/mfa/enroll",
                json={"passphrase": passphrase, "bootstrap_secret": bootstrap_secret},
            )
            assert enrollment.status_code == 200, enrollment.text
            encoded = enrollment.json()["secret_base32"]
            secret = mfa_module.base64.b32decode(
                encoded + "=" * ((8 - len(encoded) % 8) % 8)
            )
            confirmation = client.post(
                "/api/v1/owner/auth/mfa/confirm",
                json={
                    "passphrase": passphrase,
                    "totp_code": mfa_module.generate_totp_code(secret),
                },
            )
            assert confirmation.status_code == 200, confirmation.text

            with SessionLocal() as db:
                credential = db.scalar(
                    select(OwnerCredential).where(OwnerCredential.is_active.is_(True))
                )
                assert credential is not None
                # Simulate a corrupt/legacy row matching the fixed invalid-input
                # hash sentinel. Malformed input must never query or consume it.
                db.add(
                    OwnerMfaRecoveryCode(
                        owner_credential_id=credential.id,
                        code_hash="0" * 64,
                        used_at=None,
                        created_at=datetime.now(timezone.utc),
                    )
                )
                db.commit()
                recovery_id = db.scalar(
                    select(OwnerMfaRecoveryCode.id).where(
                        OwnerMfaRecoveryCode.owner_credential_id == credential.id,
                        OwnerMfaRecoveryCode.code_hash == "0" * 64,
                    )
                )

            rejected = client.post(
                "/api/v1/owner/auth/login",
                json={"passphrase": passphrase, "mfa_code": "not-a-code"},
            )
            assert rejected.status_code == 401
            assert rejected.json()["detail"]["code"] == "OWNER_MFA_REQUIRED"

            with SessionLocal() as db:
                recovery = db.get(OwnerMfaRecoveryCode, recovery_id)
                assert recovery is not None and recovery.used_at is None
                assert (
                    db.scalar(
                        select(func.count(OwnerSession.id)).where(
                            OwnerSession.is_revoked.is_(False)
                        )
                    )
                    or 0
                ) == 0
    finally:
        get_settings.cache_clear()


def test_owner_mfa_expired_setup_secret_requires_fresh_enrollment(monkeypatch):
    monkeypatch.setenv("OWNER_MFA_REQUIRED", "true")
    monkeypatch.setenv("OWNER_MFA_ENROLLMENT_SECRET", "test-owner-mfa-bootstrap-secret-32bytes-min")
    get_settings.cache_clear()
    passphrase = "Correct-Horse-Battery-Staple-2026!"
    bootstrap_secret = "test-owner-mfa-bootstrap-secret-32bytes-min"

    with TestClient(app) as client:
        first = client.post(
            "/api/v1/owner/auth/mfa/enroll",
            json={"passphrase": passphrase, "bootstrap_secret": bootstrap_secret},
        )
        assert first.status_code == 200, first.text
        first_encoded = first.json()["secret_base32"]
        first_secret = mfa_module.base64.b32decode(
            first_encoded + "=" * ((8 - len(first_encoded) % 8) % 8)
        )

        with SessionLocal() as db:
            credential = db.scalar(select(OwnerCredential).where(OwnerCredential.is_active.is_(True)))
            assert credential is not None
            credential.mfa_setup_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            db.commit()

        expired_code = mfa_module.generate_totp_code(first_secret)
        rejected = client.post(
            "/api/v1/owner/auth/mfa/confirm",
            json={"passphrase": passphrase, "totp_code": expired_code},
        )
        assert rejected.status_code == 401
        assert rejected.json()["detail"]["code"] == "OWNER_MFA_SETUP_INVALID"

        with SessionLocal() as db:
            credential = db.scalar(select(OwnerCredential).where(OwnerCredential.is_active.is_(True)))
            assert credential is not None and credential.mfa_enabled is False

        restarted = client.post(
            "/api/v1/owner/auth/mfa/enroll",
            json={"passphrase": passphrase, "bootstrap_secret": bootstrap_secret},
        )
        assert restarted.status_code == 200, restarted.text
        second_encoded = restarted.json()["secret_base32"]
        assert second_encoded != first_encoded
        second_secret = mfa_module.base64.b32decode(
            second_encoded + "=" * ((8 - len(second_encoded) % 8) % 8)
        )
        fresh_code = mfa_module.generate_totp_code(second_secret)
        confirmed = client.post(
            "/api/v1/owner/auth/mfa/confirm",
            json={"passphrase": passphrase, "totp_code": fresh_code},
        )
        assert confirmed.status_code == 200, confirmed.text
        assert len(confirmed.json()["recovery_codes"]) == 10

    get_settings.cache_clear()


def _configure_android_attestation_for_test(monkeypatch):
    monkeypatch.setenv("ANDROID_KEY_ATTESTATION_REQUIRED", "true")
    monkeypatch.setenv("ANDROID_KEY_ATTESTATION_PACKAGE_NAME", "com.example.folio")
    monkeypatch.setenv("ANDROID_KEY_ATTESTATION_SIGNER_SHA256", "11" * 32)
    get_settings.cache_clear()


def _attested_activation_request(client, owner_token, activation_code):
    challenge_response = client.post(
        "/api/v1/activate/challenge",
        json={"activation_code": activation_code},
    )
    assert challenge_response.status_code == 200, challenge_response.text
    challenge = challenge_response.json()
    assert challenge["required"] is True
    challenge_expiry = datetime.fromisoformat(challenge["expires_at"].replace("Z", "+00:00"))
    if challenge_expiry.tzinfo is None:
        # SQLite may return timezone-naive timestamps even when the server
        # stores UTC. The API contract serializes these as UTC timestamps.
        challenge_expiry = challenge_expiry.replace(tzinfo=timezone.utc)
    challenge_remaining = (challenge_expiry - datetime.now(timezone.utc)).total_seconds()
    assert 0 < challenge_remaining <= get_settings().CHALLENGE_TTL_SECONDS
    challenge_bytes = base64.b64decode(challenge["challenge_b64"], validate=True)
    private_key, public_key = _generate_ec_keypair()
    signature = base64.b64encode(
        private_key.sign(challenge_bytes, ec.ECDSA(hashes.SHA256()))
    ).decode("ascii")
    return {
        "activation_code": activation_code,
        "public_key_spki_b64": public_key,
        "key_algorithm": "EC_P256_SHA256",
        "key_security_level": "SOFTWARE",  # Client-supplied labels remain untrusted.
        "device_label": "Attestation integration test",
        "attestation_challenge_id": challenge["challenge_id"],
        "attestation_challenge_b64": challenge["challenge_b64"],
        "attestation_certificate_chain_b64": [
            base64.b64encode(b"test-leaf-certificate").decode("ascii"),
            base64.b64encode(b"test-root-certificate").decode("ascii"),
        ],
        "attestation_proof_signature_b64": signature,
    }, challenge, private_key



def test_attestation_challenge_issuance_is_bounded_per_activation_code(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    try:
        with TestClient(app, client=("198.51.100.250", 12345)) as client:
            owner_token = _owner_login(client)
            _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            first = client.post(
                "/api/v1/activate/challenge",
                json={"activation_code": activation_code},
            )
            assert first.status_code == 200, first.text

        # Use distinct test-client IPs so this specifically exercises the
        # database-backed per-activation quota rather than the IP limiter.
        for index in range(1, 10):
            with TestClient(
                app,
                client=(f"192.0.2.{index}", 12345),
            ) as client:
                response = client.post(
                    "/api/v1/activate/challenge",
                    json={"activation_code": activation_code},
                )
                assert response.status_code == 200, response.text

        with TestClient(app, client=("203.0.113.10", 12345)) as client:
            limited = client.post(
                "/api/v1/activate/challenge",
                json={"activation_code": activation_code},
            )
            assert limited.status_code == 429
            assert limited.json()["detail"]["code"] == "ATTESTATION_CHALLENGE_RATE_LIMITED"
            assert int(limited.headers["retry-after"]) >= 1

        with SessionLocal() as db:
            activation = db.scalar(
                select(ActivationCode).where(
                    ActivationCode.code_hash
                    == main_module.hash_activation_code(
                        activation_code,
                        get_settings().activation_pepper_bytes,
                    )
                )
            )
            assert activation is not None
            issued = db.scalar(
                select(func.count(DeviceAttestationChallenge.id)).where(
                    DeviceAttestationChallenge.activation_code_id == activation.id
                )
            )
            assert issued == 10
    finally:
        get_settings.cache_clear()


def test_attestation_challenge_expiring_during_verification_is_not_consumed(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            payload, challenge, _ = _attested_activation_request(client, owner_token, activation_code)

            start_time = datetime.now(timezone.utc)

            class AdvancingDateTime(datetime):
                current = start_time

                @classmethod
                def now(cls, tz=None):
                    value = cls.current
                    return value if tz is not None else value.replace(tzinfo=None)

            def verifier_completes_after_expiry(**kwargs):
                AdvancingDateTime.current = start_time + timedelta(
                    seconds=get_settings().CHALLENGE_TTL_SECONDS + 1
                )
                return "VERIFIED_TEE"

            monkeypatch.setattr(main_module, "datetime", AdvancingDateTime)
            monkeypatch.setattr(
                main_module,
                "verify_android_key_attestation",
                verifier_completes_after_expiry,
            )
            response = client.post("/api/v1/activate", json=payload)

            assert response.status_code == 409, response.text
            assert response.json()["detail"]["code"] == "ATTESTATION_CHALLENGE_INVALID"
            with SessionLocal() as db:
                saved = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert saved is not None and saved.is_consumed is False
                assert (db.scalar(select(func.count(DeviceBinding.id))) or 0) == 0
    finally:
        get_settings.cache_clear()


def test_attested_activation_recovery_requires_fresh_one_time_key_proof(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    monkeypatch.setattr(main_module, "verify_android_key_attestation", lambda **kwargs: "VERIFIED_TEE")
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            payload, challenge, original_private_key = _attested_activation_request(client, owner_token, activation_code)

            first = client.post("/api/v1/activate", json=payload)
            assert first.status_code == 200, first.text
            first_body = first.json()
            assert first_body["key_security_level"] == "TEE"

            with SessionLocal() as db:
                binding = db.scalar(select(DeviceBinding).where(DeviceBinding.activation_code_id == (
                    db.scalar(select(ActivationCode.id).where(ActivationCode.code_hash == main_module.hash_activation_code(
                        activation_code, get_settings().activation_pepper_bytes
                    )))
                )))
                assert binding is not None
                assert binding.key_attestation_status == "VERIFIED_TEE"
                assert binding.key_security_level == "TEE"
                saved_challenge = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert saved_challenge is not None and saved_challenge.is_consumed

            # Replaying the original consumed proof must never mint another token.
            stale_retry = client.post("/api/v1/activate", json=payload)
            assert stale_retry.status_code == 409
            assert stale_retry.json()["detail"]["code"] == "ACTIVATION_RECOVERY_CHALLENGE_REQUIRED"

            recovery_challenge_response = client.post(
                "/api/v1/activate/challenge",
                json={
                    "activation_code": activation_code,
                    "public_key_spki_b64": payload["public_key_spki_b64"],
                },
            )
            assert recovery_challenge_response.status_code == 200, recovery_challenge_response.text
            recovery_challenge = recovery_challenge_response.json()
            assert recovery_challenge["required"] is True
            assert recovery_challenge["proof_only"] is True
            recovery_bytes = base64.b64decode(recovery_challenge["challenge_b64"], validate=True)
            recovery_signature = base64.b64encode(
                original_private_key.sign(recovery_bytes, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")
            recovery_payload = {
                **payload,
                "attestation_challenge_id": recovery_challenge["challenge_id"],
                "attestation_challenge_b64": recovery_challenge["challenge_b64"],
                "attestation_certificate_chain_b64": [],
                "attestation_proof_signature_b64": recovery_signature,
            }
            retry = client.post("/api/v1/activate", json=recovery_payload)
            assert retry.status_code == 200, retry.text
            assert retry.json()["device_id"] == first_body["device_id"]
            assert retry.json()["key_fingerprint"] == first_body["key_fingerprint"]

            # The recovery proof itself is also single-use. Replaying its body is denied.
            replay = client.post("/api/v1/activate", json=recovery_payload)
            assert replay.status_code == 409
            assert replay.json()["detail"]["code"] == "ACTIVATION_RECOVERY_CHALLENGE_REQUIRED"

            tamper_challenge_response = client.post(
                "/api/v1/activate/challenge",
                json={
                    "activation_code": activation_code,
                    "public_key_spki_b64": payload["public_key_spki_b64"],
                },
            )
            assert tamper_challenge_response.status_code == 200, tamper_challenge_response.text
            tamper_challenge = tamper_challenge_response.json()
            tamper_bytes = base64.b64decode(tamper_challenge["challenge_b64"], validate=True)
            attacker_private_key, _ = _generate_ec_keypair()
            tampered = {
                **recovery_payload,
                "attestation_challenge_id": tamper_challenge["challenge_id"],
                "attestation_challenge_b64": tamper_challenge["challenge_b64"],
                "attestation_proof_signature_b64": base64.b64encode(
                    attacker_private_key.sign(tamper_bytes, ec.ECDSA(hashes.SHA256()))
                ).decode("ascii"),
            }
            refused = client.post("/api/v1/activate", json=tampered)
            assert refused.status_code == 403
            assert refused.json()["detail"]["code"] == "ACTIVATION_RECOVERY_PROOF_INVALID"

            with SessionLocal() as db:
                consumed_recovery = db.get(DeviceAttestationChallenge, recovery_challenge["challenge_id"])
                unused_tamper_challenge = db.get(DeviceAttestationChallenge, tamper_challenge["challenge_id"])
                assert consumed_recovery is not None and consumed_recovery.is_consumed
                assert unused_tamper_challenge is not None and unused_tamper_challenge.is_consumed is False
                assert (db.scalar(select(func.count(DeviceBinding.id)).where(
                    DeviceBinding.document_id == document_id
                )) or 0) == 1
                assert (db.scalar(select(func.count(DocumentPreparation.id)).where(
                    DocumentPreparation.document_id == document_id
                )) or 0) == 1
    finally:
        get_settings.cache_clear()


def test_attestation_verifier_outage_does_not_consume_challenge_and_same_proof_can_retry(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    verifier_calls = {"count": 0}

    def flaky_verifier(**kwargs):
        verifier_calls["count"] += 1
        if verifier_calls["count"] == 1:
            raise main_module.AndroidAttestationUnavailable("simulated Google revocation outage")
        return "VERIFIED_STRONGBOX"

    monkeypatch.setattr(main_module, "verify_android_key_attestation", flaky_verifier)
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            payload, challenge, _ = _attested_activation_request(client, owner_token, activation_code)

            unavailable = client.post("/api/v1/activate", json=payload)
            assert unavailable.status_code == 503
            assert unavailable.json()["detail"]["code"] == "DEVICE_ATTESTATION_UNAVAILABLE"
            with SessionLocal() as db:
                saved_challenge = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert saved_challenge is not None
                assert saved_challenge.is_consumed is False

            retried = client.post("/api/v1/activate", json=payload)
            assert retried.status_code == 200, retried.text
            assert retried.json()["key_security_level"] == "STRONGBOX"
            assert verifier_calls["count"] == 2
    finally:
        get_settings.cache_clear()


def test_attestation_activation_rejects_invalid_device_proof_without_consuming_challenge(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    monkeypatch.setattr(main_module, "verify_android_key_attestation", lambda **kwargs: "VERIFIED_TEE")
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            payload, challenge, _ = _attested_activation_request(client, owner_token, activation_code)
            payload["attestation_proof_signature_b64"] = base64.b64encode(b"invalid-signature" * 4).decode("ascii")

            refused = client.post("/api/v1/activate", json=payload)
            assert refused.status_code == 403
            assert refused.json()["detail"]["code"] == "DEVICE_ATTESTATION_PROOF_INVALID"
            with SessionLocal() as db:
                saved_challenge = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert saved_challenge is not None
                assert saved_challenge.is_consumed is False
                assert (db.scalar(select(func.count(DeviceBinding.id))) or 0) == 0
    finally:
        get_settings.cache_clear()


def test_registered_device_key_reuse_requires_fresh_activation_proof_and_preserves_trust(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    verifier_calls = {"count": 0}

    def trusted_verifier(**kwargs):
        verifier_calls["count"] += 1
        return "VERIFIED_TEE"

    monkeypatch.setattr(main_module, "verify_android_key_attestation", trusted_verifier)

    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            first_document_id, first_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            first_challenge_response = client.post(
                "/api/v1/activate/challenge",
                json={"activation_code": first_code},
            )
            assert first_challenge_response.status_code == 200, first_challenge_response.text
            first_challenge = first_challenge_response.json()
            first_challenge_bytes = base64.b64decode(first_challenge["challenge_b64"], validate=True)
            original_private_key, original_public_key = _generate_ec_keypair()
            first_proof = base64.b64encode(
                original_private_key.sign(first_challenge_bytes, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")
            first_payload = {
                "activation_code": first_code,
                "public_key_spki_b64": original_public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "Original attested Android key",
                "attestation_challenge_id": first_challenge["challenge_id"],
                "attestation_challenge_b64": first_challenge["challenge_b64"],
                "attestation_certificate_chain_b64": [
                    base64.b64encode(b"original-leaf-certificate").decode("ascii"),
                    base64.b64encode(b"original-root-certificate").decode("ascii"),
                ],
                "attestation_proof_signature_b64": first_proof,
            }
            first_activation = client.post("/api/v1/activate", json=first_payload)
            assert first_activation.status_code == 200, first_activation.text
            assert first_activation.json()["key_security_level"] == "TEE"

            second_document_id, second_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            second_challenge_response = client.post(
                "/api/v1/activate/challenge",
                json={
                    "activation_code": second_code,
                    "public_key_spki_b64": original_public_key,
                },
            )
            assert second_challenge_response.status_code == 200, second_challenge_response.text
            second_challenge = second_challenge_response.json()
            assert second_challenge["proof_only"] is True
            second_challenge_bytes = base64.b64decode(second_challenge["challenge_b64"], validate=True)
            second_proof = base64.b64encode(
                original_private_key.sign(second_challenge_bytes, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")
            # The original certificate cannot embed a new challenge. Reuse therefore
            # sends no replacement chain and relies only on same-key proof-of-possession.
            second_payload = {
                "activation_code": second_code,
                "public_key_spki_b64": original_public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "Previously registered Android key",
                "attestation_challenge_id": second_challenge["challenge_id"],
                "attestation_challenge_b64": second_challenge["challenge_b64"],
                "attestation_certificate_chain_b64": [],
                "attestation_proof_signature_b64": second_proof,
            }
            second_activation = client.post("/api/v1/activate", json=second_payload)
            assert second_activation.status_code == 200, second_activation.text
            assert second_activation.json()["key_security_level"] == "TEE"
            assert second_activation.json()["key_fingerprint"] == first_activation.json()["key_fingerprint"]

            third_document_id, third_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            third_challenge_response = client.post(
                "/api/v1/activate/challenge",
                json={
                    "activation_code": third_code,
                    "public_key_spki_b64": original_public_key,
                },
            )
            assert third_challenge_response.status_code == 200, third_challenge_response.text
            third_challenge = third_challenge_response.json()
            assert third_challenge["proof_only"] is True
            third_challenge_bytes = base64.b64decode(third_challenge["challenge_b64"], validate=True)
            attacker_private_key, _ = _generate_ec_keypair()
            wrong_key_proof = base64.b64encode(
                attacker_private_key.sign(third_challenge_bytes, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")
            tampered_payload = {
                **second_payload,
                "activation_code": third_code,
                "attestation_challenge_id": third_challenge["challenge_id"],
                "attestation_challenge_b64": third_challenge["challenge_b64"],
                "attestation_proof_signature_b64": wrong_key_proof,
            }
            refused = client.post("/api/v1/activate", json=tampered_payload)
            assert refused.status_code == 403
            assert refused.json()["detail"]["code"] == "DEVICE_ATTESTATION_PROOF_INVALID"

            with SessionLocal() as db:
                bindings = db.scalars(
                    select(DeviceBinding).where(
                        DeviceBinding.document_id.in_([first_document_id, second_document_id, third_document_id])
                    )
                ).all()
                assert len(bindings) == 2
                assert {binding.document_id for binding in bindings} == {first_document_id, second_document_id}
                assert all(binding.key_attestation_status == "VERIFIED_TEE" for binding in bindings)
                assert all(binding.key_fingerprint == bindings[0].key_fingerprint for binding in bindings)
                first_saved_challenge = db.get(DeviceAttestationChallenge, first_challenge["challenge_id"])
                second_saved_challenge = db.get(DeviceAttestationChallenge, second_challenge["challenge_id"])
                third_saved_challenge = db.get(DeviceAttestationChallenge, third_challenge["challenge_id"])
                assert first_saved_challenge is not None and first_saved_challenge.is_consumed
                assert second_saved_challenge is not None and second_saved_challenge.is_consumed
                assert third_saved_challenge is not None and third_saved_challenge.is_consumed is False
            # The verifier is used only at initial enrollment; same-key re-use does not
            # re-attest or upgrade the original trust classification.
            assert verifier_calls["count"] == 1
    finally:
        get_settings.cache_clear()


def test_lost_global_ban_recovery_response_keeps_binding_revoked(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    get_settings.cache_clear()

    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            private_key, public_key = _generate_ec_keypair()
            _key, fingerprint = main_module.parse_and_validate_ec_p256_public_key(public_key)
            now = datetime.now(timezone.utc)
            original_challenge_bytes = os.urandom(32)

            with SessionLocal() as db:
                document = db.get(Document, document_id)
                activation = db.scalar(
                    select(ActivationCode).where(
                        ActivationCode.code_hash == main_module.hash_activation_code(
                            activation_code, get_settings().activation_pepper_bytes
                        )
                    )
                )
                assert document is not None
                assert activation is not None
                document.global_ban_recovery_fingerprint = fingerprint
                activation.required_key_fingerprint = fingerprint
                activation.is_consumed = True
                activation.consumed_at = now

                pending_binding = DeviceBinding(
                    document_id=document.id,
                    activation_code_id=activation.id,
                    activation_ref=activation.activation_ref,
                    public_key_spki_b64=public_key,
                    key_fingerprint=fingerprint,
                    key_algorithm="EC_P256_SHA256",
                    key_security_level="UNKNOWN",
                    key_attestation_status="LEGACY_TRUSTED",
                    device_label="Same-key global-ban recovery",
                    is_revoked=True,
                    is_global_ban_recovery_pending=True,
                    revoked_at=now,
                    last_seen_at=now,
                    access_expires_at=now,
                )
                db.add(pending_binding)
                db.add(GlobalDeviceBan(
                    key_fingerprint=fingerprint,
                    reason="Previously banned device, Owner-approved recovery pending",
                    banned_at=now - timedelta(hours=1),
                    unbanned_at=now,
                ))
                db.flush()
                original_challenge = DeviceAttestationChallenge(
                    activation_code_id=activation.id,
                    challenge_hash=hashlib.sha256(original_challenge_bytes).hexdigest(),
                    is_consumed=True,
                    expires_at=activation.expires_at,
                    created_at=now - timedelta(seconds=30),
                )
                db.add(original_challenge)
                db.commit()
                original_challenge_id = original_challenge.id
                device_id = pending_binding.id

            recovery_challenge_response = client.post(
                "/api/v1/activate/challenge",
                json={
                    "activation_code": activation_code,
                    "public_key_spki_b64": public_key,
                },
            )
            assert recovery_challenge_response.status_code == 200, recovery_challenge_response.text
            recovery_challenge = recovery_challenge_response.json()
            assert recovery_challenge["proof_only"] is True
            recovery_challenge_bytes = base64.b64decode(recovery_challenge["challenge_b64"], validate=True)
            proof = base64.b64encode(
                private_key.sign(recovery_challenge_bytes, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")
            retry = client.post(
                "/api/v1/activate",
                json={
                    "activation_code": activation_code,
                    "public_key_spki_b64": public_key,
                    "key_algorithm": "EC_P256_SHA256",
                    "key_security_level": "SOFTWARE",
                    "device_label": "Same-key global-ban recovery",
                    "attestation_challenge_id": recovery_challenge["challenge_id"],
                    "attestation_challenge_b64": recovery_challenge["challenge_b64"],
                    "attestation_certificate_chain_b64": [],
                    "attestation_proof_signature_b64": proof,
                },
            )
            assert retry.status_code == 200, retry.text
            result = retry.json()
            assert result["device_id"] == device_id
            assert result["global_ban_recovery_pending"] is True
            assert result["access_token"] == ""

            with SessionLocal() as db:
                saved_binding = db.get(DeviceBinding, device_id)
                assert saved_binding is not None
                assert saved_binding.is_revoked is True
                assert saved_binding.is_global_ban_recovery_pending is True
                assert saved_binding.global_ban_recovery_confirmed_at is None
                saved_recovery_challenge = db.get(DeviceAttestationChallenge, recovery_challenge["challenge_id"])
                assert saved_recovery_challenge is not None and saved_recovery_challenge.is_consumed
                assert saved_binding.access_expires_at is not None
                assert (db.scalar(
                    select(func.count(DocumentPreparation.id)).where(
                        DocumentPreparation.device_id == device_id
                    )
                ) or 0) == 0
    finally:
        get_settings.cache_clear()


def test_revoked_registered_key_activation_challenge_remains_proof_only(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            _, original_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            _, original_public_key = _generate_ec_keypair()
            _, fingerprint = main_module.parse_and_validate_ec_p256_public_key(original_public_key)
            now = datetime.now(timezone.utc)

            # Seed an already-registered identity whose document grant has been
            # revoked. The new activation code must prove possession of this key;
            # it must never be treated as a first-time key eligible for re-attestation.
            with SessionLocal() as db:
                original_activation = db.scalar(
                    select(ActivationCode).where(
                        ActivationCode.code_hash == main_module.hash_activation_code(
                            original_code, get_settings().activation_pepper_bytes
                        )
                    )
                )
                assert original_activation is not None
                original_activation.is_consumed = True
                original_activation.consumed_at = now
                db.add(DeviceBinding(
                    document_id=original_activation.document_id,
                    activation_code_id=original_activation.id,
                    activation_ref=original_activation.activation_ref,
                    public_key_spki_b64=original_public_key,
                    key_fingerprint=fingerprint,
                    key_algorithm="EC_P256_SHA256",
                    key_security_level="TEE",
                    key_attestation_status="VERIFIED_TEE",
                    device_label="Previously registered, revoked key",
                    is_revoked=True,
                    revoked_at=now,
                ))
                db.commit()

            _, replacement_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            challenge_response = client.post(
                "/api/v1/activate/challenge",
                json={
                    "activation_code": replacement_code,
                    "public_key_spki_b64": original_public_key,
                },
            )
            assert challenge_response.status_code == 200, challenge_response.text
            challenge = challenge_response.json()
            assert challenge["required"] is True
            assert challenge["proof_only"] is True
            assert challenge["challenge_id"]
            assert len(base64.b64decode(challenge["challenge_b64"], validate=True)) == 32

            with SessionLocal() as db:
                challenge_row = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert challenge_row is not None
                assert challenge_row.is_consumed is False
                original = db.scalar(
                    select(DeviceBinding).where(DeviceBinding.key_fingerprint == fingerprint)
                )
                assert original is not None and original.is_revoked is True
    finally:
        get_settings.cache_clear()




def test_attestation_activation_rejects_expired_challenge_without_consuming_it(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    verifier_calls = {"count": 0}

    def verifier_must_not_run(**kwargs):
        verifier_calls["count"] += 1
        return "VERIFIED_TEE"

    monkeypatch.setattr(main_module, "verify_android_key_attestation", verifier_must_not_run)
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            payload, challenge, _ = _attested_activation_request(client, owner_token, activation_code)
            with SessionLocal() as db:
                saved = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert saved is not None and saved.is_consumed is False
                saved.expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
                db.commit()

            response = client.post("/api/v1/activate", json=payload)
            assert response.status_code == 409
            assert response.json()["detail"]["code"] == "ATTESTATION_CHALLENGE_INVALID"
            assert verifier_calls["count"] == 0
            with SessionLocal() as db:
                saved = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert saved is not None and saved.is_consumed is False
                assert (db.scalar(select(func.count(DeviceBinding.id))) or 0) == 0
    finally:
        get_settings.cache_clear()


def test_attestation_challenge_bytes_mismatch_is_rejected_before_verifier(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    verifier_calls = {"count": 0}

    def verifier_must_not_run(**kwargs):
        verifier_calls["count"] += 1
        return "VERIFIED_TEE"

    monkeypatch.setattr(main_module, "verify_android_key_attestation", verifier_must_not_run)
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            payload, challenge, private_key = _attested_activation_request(client, owner_token, activation_code)
            substituted_challenge = bytes([0xA5]) * 32
            payload["attestation_challenge_b64"] = base64.b64encode(substituted_challenge).decode("ascii")
            payload["attestation_proof_signature_b64"] = base64.b64encode(
                private_key.sign(substituted_challenge, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")

            response = client.post("/api/v1/activate", json=payload)
            assert response.status_code == 403
            assert response.json()["detail"]["code"] == "ATTESTATION_CHALLENGE_MISMATCH"
            assert verifier_calls["count"] == 0
            with SessionLocal() as db:
                saved = db.get(DeviceAttestationChallenge, challenge["challenge_id"])
                assert saved is not None and saved.is_consumed is False
                assert (db.scalar(select(func.count(DeviceBinding.id))) or 0) == 0
    finally:
        get_settings.cache_clear()


def test_activation_challenge_rejects_active_global_device_ban(monkeypatch):
    _configure_android_attestation_for_test(monkeypatch)
    try:
        with TestClient(app) as client:
            owner_token = _owner_login(client)
            _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
            _, public_key = _generate_ec_keypair()
            _, fingerprint = main_module.parse_and_validate_ec_p256_public_key(public_key)

            with SessionLocal() as db:
                db.add(GlobalDeviceBan(
                    key_fingerprint=fingerprint,
                    reason="Activation challenge regression fixture",
                    banned_at=datetime.now(timezone.utc),
                ))
                activation = db.scalar(
                    select(ActivationCode).where(
                        ActivationCode.code_hash == main_module.hash_activation_code(
                            activation_code, get_settings().activation_pepper_bytes
                        )
                    )
                )
                assert activation is not None
                activation_id = activation.id
                db.commit()

            response = client.post(
                "/api/v1/activate/challenge",
                json={
                    "activation_code": activation_code,
                    "public_key_spki_b64": public_key,
                },
            )
            assert response.status_code == 403
            assert response.json()["detail"]["code"] == "DEVICE_POLICY_BANNED"

            with SessionLocal() as db:
                assert db.scalar(
                    select(func.count(DeviceAttestationChallenge.id)).where(
                        DeviceAttestationChallenge.activation_code_id == activation_id
                    )
                ) == 0
    finally:
        get_settings.cache_clear()


def test_verify_owner_secret_fails_closed_on_argon2_verification_error(monkeypatch):
    from argon2.exceptions import VerificationError

    stored_hash = hash_owner_secret("owner-passphrase-for-verification-test")

    def reject_verification(*_args, **_kwargs):
        raise VerificationError("argon2 verification failed")

    class RejectingHasher:
        def verify(self, *_args, **_kwargs):
            reject_verification()

    monkeypatch.setattr("app.crypto._ARGON2", RejectingHasher())
    assert verify_owner_secret("candidate", stored_hash) is False


def test_owner_secret_hash_policy_accepts_the_application_argon2id_parameters():
    from app.crypto import owner_secret_hash_meets_policy

    assert owner_secret_hash_meets_policy(hash_owner_secret("owner-passphrase-for-verification-test"))


@pytest.mark.parametrize(
    ("old_value", "new_value"),
    [
        ("t=3", "t=5"),
        ("p=2", "p=3"),
        ("$argon2id$", "$argon2i$"),
        ("v=19", "v=16"),
    ],
)
def test_owner_secret_hash_policy_rejects_unsupported_argon2_parameters(old_value, new_value):
    from app.crypto import owner_secret_hash_meets_policy

    stored_hash = hash_owner_secret("owner-passphrase-for-verification-test")
    unsupported_hash = stored_hash.replace(old_value, new_value, 1)
    assert unsupported_hash != stored_hash
    assert owner_secret_hash_meets_policy(unsupported_hash) is False


def test_owner_secret_hash_policy_rejects_memory_cost_above_application_budget():
    from app.crypto import owner_secret_hash_meets_policy

    stored_hash = hash_owner_secret("owner-passphrase-for-verification-test")
    oversized_hash = stored_hash.replace("m=65536", "m=262144", 1)
    assert oversized_hash != stored_hash
    assert owner_secret_hash_meets_policy(oversized_hash) is False


def test_owner_secret_hash_policy_rejects_excessive_encoded_hash_length():
    from app.crypto import owner_secret_hash_meets_policy

    assert owner_secret_hash_meets_policy("x" * 257) is False


def test_owner_secret_verification_does_not_run_argon2_for_out_of_policy_hash(monkeypatch):
    called = {"value": False}

    def must_not_verify(*_args, **_kwargs):
        called["value"] = True
        raise AssertionError("Argon2 verification must not run for out-of-policy parameters.")

    class MustNotVerifyHasher:
        def verify(self, *_args, **_kwargs):
            must_not_verify()

    monkeypatch.setattr("app.crypto._ARGON2", MustNotVerifyHasher())
    oversized_hash = "$argon2id$v=19$m=262144,t=3,p=2$c2FsdA$aGFzaA"
    assert verify_owner_secret("candidate", oversized_hash) is False
    assert called["value"] is False


def test_device_request_freshness_is_rechecked_after_policy_lock_wait():
    from fastapi import HTTPException

    now = datetime(2026, 12, 19, 10, 0, tzinfo=timezone.utc)
    approved_until = now + timedelta(hours=24)
    expires_at = int((now + timedelta(minutes=5)).timestamp())

    # A normal request remains valid at the point the nonce would be consumed.
    enforce_device_request_freshness(
        request_timestamp=int(now.timestamp()),
        token_expires_at=expires_at,
        approved_until=approved_until,
        now=now + timedelta(seconds=10),
        request_window_seconds=60,
    )

    # A request that waited on a database lock beyond its signed timestamp window is denied.
    with pytest.raises(HTTPException) as stale_timestamp:
        enforce_device_request_freshness(
            request_timestamp=int(now.timestamp()),
            token_expires_at=expires_at,
            approved_until=approved_until,
            now=now + timedelta(seconds=61),
            request_window_seconds=60,
        )
    assert stale_timestamp.value.detail["code"] == "REQUEST_TIMESTAMP_EXPIRED"

    # Token expiry during a lock wait is checked again, even with a wide request window.
    with pytest.raises(HTTPException) as stale_token:
        enforce_device_request_freshness(
            request_timestamp=int(now.timestamp()),
            token_expires_at=int((now + timedelta(seconds=30)).timestamp()),
            approved_until=approved_until,
            now=now + timedelta(seconds=31),
            request_window_seconds=120,
        )
    assert stale_token.value.detail["code"] == "TOKEN_EXPIRED"

    # The Owner-approved access window is also rechecked at nonce-consumption time.
    with pytest.raises(HTTPException) as stale_grant:
        enforce_device_request_freshness(
            request_timestamp=int(now.timestamp()),
            token_expires_at=expires_at,
            approved_until=now + timedelta(seconds=20),
            now=now + timedelta(seconds=21),
            request_window_seconds=120,
        )
    assert stale_grant.value.detail["code"] == "TOKEN_EXPIRED"


def test_owner_mfa_corrupt_ciphertext_fails_closed_and_pending_setup_recovers(monkeypatch):
    monkeypatch.setenv("OWNER_MFA_REQUIRED", "true")
    bootstrap_secret = "Owner-MFA-bootstrap-secret-32bytes-minimum"
    monkeypatch.setenv("OWNER_MFA_ENROLLMENT_SECRET", bootstrap_secret)
    get_settings.cache_clear()
    passphrase = "Correct-Horse-Battery-Staple-2026!"

    try:
        with TestClient(app) as client:
            first = client.post(
                "/api/v1/owner/auth/mfa/enroll",
                json={"passphrase": passphrase, "bootstrap_secret": bootstrap_secret},
            )
            assert first.status_code == 200, first.text
            first_secret = first.json()["secret_base32"]

            with SessionLocal() as db:
                credential = db.scalar(
                    select(OwnerCredential).where(OwnerCredential.is_active.is_(True))
                )
                assert credential is not None and credential.mfa_enabled is False
                credential.mfa_secret_encrypted = "%%%"
                db.commit()

            # An incomplete enrollment may safely be restarted after both Owner
            # credentials are revalidated; the corrupted secret is never reused.
            restarted = client.post(
                "/api/v1/owner/auth/mfa/enroll",
                json={"passphrase": passphrase, "bootstrap_secret": bootstrap_secret},
            )
            assert restarted.status_code == 200, restarted.text
            second_secret = restarted.json()["secret_base32"]
            assert second_secret != first_secret
            decoded_secret = mfa_module.base64.b32decode(
                second_secret + "=" * ((8 - len(second_secret) % 8) % 8)
            )

            with SessionLocal() as db:
                credential = db.scalar(
                    select(OwnerCredential).where(OwnerCredential.is_active.is_(True))
                )
                assert credential is not None
                valid_ciphertext = credential.mfa_secret_encrypted
                credential.mfa_secret_encrypted = "%%%"
                db.commit()

            blocked_confirmation = client.post(
                "/api/v1/owner/auth/mfa/confirm",
                json={
                    "passphrase": passphrase,
                    "totp_code": mfa_module.generate_totp_code(decoded_secret),
                },
            )
            assert blocked_confirmation.status_code == 503
            assert blocked_confirmation.json()["detail"]["code"] == "OWNER_MFA_CONFIGURATION_INVALID"

            with SessionLocal() as db:
                credential = db.scalar(
                    select(OwnerCredential).where(OwnerCredential.is_active.is_(True))
                )
                assert credential is not None and credential.mfa_enabled is False
                credential.mfa_secret_encrypted = valid_ciphertext
                db.commit()

            confirmed = client.post(
                "/api/v1/owner/auth/mfa/confirm",
                json={
                    "passphrase": passphrase,
                    "totp_code": mfa_module.generate_totp_code(decoded_secret),
                },
            )
            assert confirmed.status_code == 200, confirmed.text

            with SessionLocal() as db:
                credential = db.scalar(
                    select(OwnerCredential).where(OwnerCredential.is_active.is_(True))
                )
                assert credential is not None and credential.mfa_enabled is True
                credential.mfa_secret_encrypted = "%%%"
                db.commit()

            blocked_login = client.post(
                "/api/v1/owner/auth/login",
                json={
                    "passphrase": passphrase,
                    "mfa_code": mfa_module.generate_totp_code(decoded_secret),
                },
            )
            assert blocked_login.status_code == 503
            assert blocked_login.json()["detail"]["code"] == "OWNER_MFA_CONFIGURATION_INVALID"
    finally:
        get_settings.cache_clear()


def test_activation_and_challenge_body_limits_apply_before_json_parsing():
    with TestClient(app) as client:
        oversized_activation = client.post(
            "/api/v1/activate",
            content=b"x" * (256 * 1024 + 1),
            headers={"Content-Type": "application/json"},
        )
        assert oversized_activation.status_code == 413
        assert oversized_activation.json()["detail"]["code"] == "ATTESTATION_REQUEST_TOO_LARGE"
        assert "no-store" in oversized_activation.headers["cache-control"].lower()

        oversized_challenge = client.post(
            "/api/v1/activate/challenge",
            content=b"x" * (8 * 1024 + 1),
            headers={"Content-Type": "application/json"},
        )
        assert oversized_challenge.status_code == 413
        assert oversized_challenge.json()["detail"]["code"] == "ATTESTATION_CHALLENGE_REQUEST_TOO_LARGE"



def test_owner_auth_body_limits_apply_before_json_parsing():
    with TestClient(app) as client:
        oversized = client.post(
            "/api/v1/owner/auth/login",
            content=b"x" * (8 * 1024 + 1),
            headers={"Content-Type": "application/json"},
        )
        assert oversized.status_code == 413
        assert oversized.json()["detail"]["code"] == "OWNER_AUTH_REQUEST_TOO_LARGE"
        assert "no-store" in oversized.headers["cache-control"].lower()

@pytest.mark.parametrize(
    ("path", "payload", "expected_action"),
    [
        (
            "/api/v1/owner/auth/login",
            {
                "passphrase": "Correct-Horse-Battery-Staple-2026!",
                "turnstile_token": "synthetic-token",
            },
            "owner_login",
        ),
        (
            "/api/v1/activate/challenge",
            {
                "activation_code": "ABCDEFGH1234",
                "turnstile_token": "synthetic-token",
            },
            "activation_challenge",
        ),
        (
            "/api/v1/activate",
            {
                "activation_code": "ABCDEFGH1234",
                "public_key_spki_b64": "A" * 48,
                "device_label": "Test Device",
                "turnstile_token": "synthetic-token",
            },
            "recipient_activation",
        ),
    ],
    ids=["owner-login", "activation-challenge", "recipient-activation"],
)
def test_enabled_turnstile_blocks_entry_routes_before_business_logic(
    monkeypatch, path, payload, expected_action
):
    monkeypatch.setenv("TURNSTILE_ENABLED", "true")
    monkeypatch.setenv("TURNSTILE_SECRET_KEY", "test-turnstile-secret-not-for-production")
    monkeypatch.setenv("TURNSTILE_EXPECTED_HOSTNAME", "api.example.com")
    get_settings.cache_clear()
    calls = []

    def reject_token(token, action, settings):
        calls.append((token, action, settings.turnstile_enabled))
        return False

    monkeypatch.setattr(main_module, "verify_turnstile_token", reject_token)

    with TestClient(app) as client:
        response = client.post(path, json=payload)

    assert response.status_code == 403
    assert response.json()["detail"]["code"] == "CHALLENGE_REQUIRED"
    assert calls == [("synthetic-token", expected_action, True)]


def test_enabled_turnstile_provider_outage_returns_service_unavailable(monkeypatch):
    from app.turnstile import TurnstileVerificationUnavailable

    monkeypatch.setenv("TURNSTILE_ENABLED", "true")
    monkeypatch.setenv("TURNSTILE_SECRET_KEY", "test-turnstile-secret-not-for-production")
    monkeypatch.setenv("TURNSTILE_EXPECTED_HOSTNAME", "api.example.com")
    get_settings.cache_clear()

    def unavailable(_token, _action, _settings):
        raise TurnstileVerificationUnavailable("simulated provider outage")

    monkeypatch.setattr(main_module, "verify_turnstile_token", unavailable)

    with TestClient(app) as client:
        response = client.post(
            "/api/v1/owner/auth/login",
            json={
                "passphrase": "Correct-Horse-Battery-Staple-2026!",
                "turnstile_token": "synthetic-token",
            },
        )

    assert response.status_code == 503
    assert response.json()["detail"]["code"] == "CHALLENGE_VERIFICATION_UNAVAILABLE"


def test_owner_routes_publish_http_bearer_security_for_swagger():
    """Swagger must expose Owner sessions as reusable Bearer authorization."""
    schema = app.openapi()
    security_schemes = schema["components"]["securitySchemes"]
    assert security_schemes["OwnerBearer"] == {"type": "http", "scheme": "bearer"}

    owner_operations = (
        schema["paths"]["/api/v1/owner/storage-check"]["post"],
        schema["paths"]["/api/v1/owner/auth/revoke-sessions"]["post"],
        schema["paths"]["/api/v1/owner/documents"]["get"],
    )
    for operation in owner_operations:
        assert {"OwnerBearer": []} in operation["security"]
        assert all(
            parameter.get("name", "").lower() != "authorization"
            for parameter in operation.get("parameters", [])
        )


@pytest.mark.parametrize(
    ("additional_bytes", "max_managed_bytes"),
    [
        (True, 100),
        (1, True),
        (1.5, 100),
        (1, 100.5),
        (1, 4_000_000_001),
        (-1, 100),
        (1, 0),
    ],
)
def test_storage_quota_rejects_invalid_limits_before_inventory_or_row_creation(
    additional_bytes, max_managed_bytes
):
    class CountingStore(_FailingDeleteBlobStore):
        def __init__(self):
            super().__init__()
            self.inventory_calls = 0

        def get_inventory(self, prefixes):
            self.inventory_calls += 1
            return super().get_inventory(prefixes)

    store = CountingStore()
    with SessionLocal() as db:
        with pytest.raises(ValueError):
            lock_storage_capacity(
                db,
                store,
                additional_bytes=additional_bytes,
                max_managed_bytes=max_managed_bytes,
            )
        assert db.get(StorageQuotaLock, 1) is None
    assert store.inventory_calls == 0


@pytest.mark.parametrize("stored_bytes", [True, 1.5, -1])
def test_record_managed_storage_write_rejects_invalid_byte_counts(stored_bytes):
    quota = StorageQuotaLock(
        id=1,
        managed_bytes=10,
        last_reconciled_at=datetime.now(timezone.utc),
        updated_at=datetime.now(timezone.utc),
    )
    with pytest.raises(ValueError, match="non-negative integer"):
        record_managed_storage_write(quota, stored_bytes)
    assert quota.managed_bytes == 10

