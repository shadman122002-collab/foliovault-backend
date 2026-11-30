import base64
from concurrent.futures import ThreadPoolExecutor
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
import pypdfium2 as pdfium
import pytest
from sqlalchemy import select

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app.config import get_settings  # noqa: E402
from app.crypto import (  # noqa: E402
    build_canonical_request_payload,
    build_challenge_signing_payload,
    decrypt_pdf_envelope,
    encrypt_pdf_envelope,
    issue_access_token,
)
from app.database import Base, SessionLocal, engine  # noqa: E402
from app.main import app, limiter, _lock_owner_document_for_mutation  # noqa: E402
from app.models import ActivationCode, AppNotification, DeviceBinding, Document, OwnerCredential, RecipientGrant, Folder, RenewalRequest  # noqa: E402
from app.chat_models import ChatMessage, ChatReport  # noqa: E402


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



def test_owner_session_default_ttl_is_24_hours(monkeypatch):
    monkeypatch.delenv("OWNER_SESSION_TTL_SECONDS", raising=False)
    get_settings.cache_clear()
    assert get_settings().OWNER_SESSION_TTL_SECONDS == 86_400


def test_activation_reuse_rejection_and_hashed_code_storage():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, code, _, _ = _upload_and_issue_code(client, owner_token)

        with SessionLocal() as db:
            stored = db.scalar(select(ActivationCode).where(ActivationCode.document_id == doc_id))
            assert stored is not None
            assert stored.code_hash != code

        _, spki1 = _generate_ec_keypair()
        act1 = client.post(
            "/api/v1/activate",
            json={
                "activation_code": code,
                "public_key_spki_b64": spki1,
                "key_algorithm": "EC_P256_SHA256",
                # Deliberately forged hardware claim: without Key Attestation
                # the server must persist the level as UNKNOWN.
                "key_security_level": "STRONGBOX",
                "device_label": "Pixel 9",
            },
        )
        assert act1.status_code == 200
        assert act1.json()["key_security_level"] == "UNKNOWN"
        with SessionLocal() as db:
            saved_device = db.get(DeviceBinding, act1.json()["device_id"])
            assert saved_device is not None
            assert saved_device.key_algorithm == "EC_P256_SHA256"
            assert saved_device.key_security_level == "UNKNOWN"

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


def test_multiple_recipient_grants_are_independent_and_device_scoped():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, code_a, _, _ = _upload_and_issue_code(client, owner_token)

        priv_a, pub_a = _generate_ec_keypair()
        act_a = client.post("/api/v1/activate", json={
            "activation_code": code_a, "public_key_spki_b64": pub_a,
            "key_security_level": "TEE", "device_label": "Recipient A phone",
        })
        assert act_a.status_code == 200
        a = act_a.json()

        # Same document, independent recipient grant and activation code.
        grant_b_res = client.post(
            f"/api/v1/owner/documents/{doc_id}/recipients",
            headers={"Authorization": f"Bearer {owner_token}"},
            json={"recipient_label": "Recipient B"},
        )
        assert grant_b_res.status_code == 201
        grant_b = grant_b_res.json()
        priv_b, pub_b = _generate_ec_keypair()
        act_b = client.post("/api/v1/activate", json={
            "activation_code": grant_b["activation_code"], "public_key_spki_b64": pub_b,
            "key_security_level": "SOFTWARE", "device_label": "Recipient B phone",
        })
        assert act_b.status_code == 200
        b = act_b.json()
        # Activation response intentionally preserves the Android API contract;
        # verify grant isolation through the persisted device bindings.
        with SessionLocal() as db:
            grant_a_id = db.get(DeviceBinding, a["device_id"]).grant_id
            grant_b_id = db.get(DeviceBinding, b["device_id"]).grant_id
        assert grant_a_id != grant_b_id

        path = f"/api/v1/documents/{doc_id}"
        a_meta = client.get(path, headers=_sign_pop_headers(priv_a, a["device_id"], a["access_token"], "GET", path))
        b_meta = client.get(path, headers=_sign_pop_headers(priv_b, b["device_id"], b["access_token"], "GET", path))
        assert a_meta.status_code == 200 and a_meta.json()["recipient_label"] == "Alex Rivera"
        assert b_meta.status_code == 200 and b_meta.json()["recipient_label"] == "Recipient B"

        # Revoke only A. B remains authorized and can still renew its token.
        revoke = client.post(
            f"/api/v1/owner/grants/{grant_a_id}/revoke",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert revoke.status_code == 200
        denied_a = client.get(path, headers=_sign_pop_headers(priv_a, a["device_id"], a["access_token"], "GET", path))
        assert denied_a.status_code == 403
        allowed_b = client.get(path, headers=_sign_pop_headers(priv_b, b["device_id"], b["access_token"], "GET", path))
        assert allowed_b.status_code == 200

        # Owner can list each grant independently.
        listed = client.get("/api/v1/owner/documents", headers={"Authorization": f"Bearer {owner_token}"})
        assert listed.status_code == 200
        grants = listed.json()[0]["grants"]
        assert len(grants) == 2
        assert {g["recipient_label"] for g in grants} == {"Alex Rivera", "Recipient B"}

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


def test_token_expiry_renewal_revocation_and_document_disable():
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
        with SessionLocal() as db:
            grant_id = db.get(DeviceBinding, device_id).grant_id

        settings = get_settings()
        expired_token, _ = issue_access_token(
            device_id=device_id,
            document_id=doc_id,
            activation_ref=activation_ref,
            grant_id=grant_id,
            signing_secret=settings.token_signing_secret,
            ttl_seconds=1,
            now=datetime.now(timezone.utc) - timedelta(hours=25),
        )
        page_path = f"/api/v1/documents/{doc_id}/pages/1"
        expired_headers = _sign_pop_headers(priv, device_id, expired_token, "GET", page_path)
        assert client.get(page_path, headers=expired_headers).status_code == 401

        # Challenge-response renewal succeeds while authorized
        ch = client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).json()
        ts_iso = datetime.now(timezone.utc).isoformat()
        ch_payload = build_challenge_signing_payload(ch["nonce_b64"], device_id, doc_id, ts_iso)
        ch_sig = base64.b64encode(priv.sign(ch_payload, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        ex = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": ch["nonce_id"],
                "timestamp_iso": ts_iso,
                "signature_b64": ch_sig,
            },
        )
        assert ex.status_code == 200
        fresh_token = ex.json()["access_token"]

        # Fresh token + PoP works
        assert client.get(page_path, headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", page_path)).status_code == 200

        # Disable document -> immediate 403 on page fetch & challenge
        assert client.patch(
            f"/api/v1/owner/documents/{doc_id}",
            headers={"Authorization": f"Bearer {owner_token}"},
            json={"is_enabled": False},
        ).status_code == 200
        assert client.get(page_path, headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", page_path)).status_code == 403
        assert client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).status_code == 403

        # Re-enable document, then revoke device -> immediate 403 permanently
        assert client.patch(
            f"/api/v1/owner/documents/{doc_id}",
            headers={"Authorization": f"Bearer {owner_token}"},
            json={"is_enabled": True},
        ).status_code == 200
        assert client.post(
            f"/api/v1/owner/devices/{device_id}/revoke",
            headers={"Authorization": f"Bearer {owner_token}"},
        ).status_code == 200
        assert client.get(page_path, headers=_sign_pop_headers(priv, device_id, fresh_token, "GET", page_path)).status_code == 403
        assert client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).status_code == 403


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

def test_same_bound_device_can_renew_tokens_repeatedly_without_activation_code():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token)
        private_key, public_key = _generate_ec_keypair()

        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "Approved device",
            },
        )
        assert activated.status_code == 200
        device_id = activated.json()["device_id"]

        # A consumed one-time activation code remains unusable.
        duplicate_activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "Approved device",
            },
        )
        assert duplicate_activation.status_code == 409

        # The same persisted device key can renew multiple independent 24-hour tokens.
        renewed_tokens = []
        for _ in range(2):
            challenge_response = client.post(
                "/api/v1/auth/challenge",
                json={"device_id": device_id, "document_id": doc_id},
            )
            assert challenge_response.status_code == 200
            challenge = challenge_response.json()
            timestamp_iso = datetime.now(timezone.utc).isoformat()
            signed_payload = build_challenge_signing_payload(
                challenge["nonce_b64"],
                device_id,
                doc_id,
                timestamp_iso,
            )
            signature_b64 = base64.b64encode(
                private_key.sign(signed_payload, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")

            exchange = client.post(
                "/api/v1/auth/token",
                json={
                    "device_id": device_id,
                    "document_id": doc_id,
                    "nonce_id": challenge["nonce_id"],
                    "timestamp_iso": timestamp_iso,
                    "signature_b64": signature_b64,
                },
            )
            assert exchange.status_code == 200
            renewed_tokens.append(exchange.json()["access_token"])

        assert renewed_tokens[0] != renewed_tokens[1]


def test_owner_storage_inventory_lists_physical_files_and_deletes_only_orphans(monkeypatch):
    import importlib

    main_mod = importlib.import_module("app.main")
    monkeypatch.setenv("STORAGE_BACKEND", "local")
    get_settings.cache_clear()

    with TestClient(app) as client:
        denied = client.get("/api/v1/owner/storage")
        assert denied.status_code == 401

        owner_token = _owner_login(client)
        doc_id, _, _, _ = _upload_and_issue_code(client, owner_token)
        store = main_mod.get_blob_store(get_settings())
        registered_key = f"documents/{doc_id}.enc"
        orphan_key = f"documents/orphan-{uuid.uuid4().hex}.enc"
        store.put_encrypted_blob(orphan_key, b"orphan-ciphertext")

        headers = {"Authorization": f"Bearer {owner_token}"}
        inventory = client.get("/api/v1/owner/storage", headers=headers)
        assert inventory.status_code == 200
        payload = inventory.json()
        assert payload["file_count"] == 2
        assert payload["untracked_file_count"] == 1
        assert payload["total_size_bytes"] == sum(item.size_bytes for item in store.list_objects())
        objects_by_key = {item["blob_key"]: item for item in payload["files"]}
        assert objects_by_key[registered_key]["is_registered"] is True
        assert objects_by_key[registered_key]["title"] == "Q4 Confidential Brief"
        assert objects_by_key[orphan_key]["is_registered"] is False

        protected_delete = client.request(
            "DELETE",
            "/api/v1/owner/storage/objects",
            headers=headers,
            json={"blob_key": registered_key},
        )
        assert protected_delete.status_code == 409

        removed = client.request(
            "DELETE",
            "/api/v1/owner/storage/objects",
            headers=headers,
            json={"blob_key": orphan_key},
        )
        assert removed.status_code == 200
        assert removed.json()["status"] == "orphan_object_deleted"
        assert all(item.key != orphan_key for item in store.list_objects())

        # Registered PDF removal follows the grant-revoking document deletion path.
        document_delete = client.delete(
            f"/api/v1/owner/documents/{doc_id}",
            headers=headers,
        )
        assert document_delete.status_code == 200
        assert all(item.key != registered_key for item in store.list_objects())

        empty_inventory = client.get("/api/v1/owner/storage", headers=headers)
        assert empty_inventory.status_code == 200
        assert empty_inventory.json()["file_count"] == 0

def test_owner_can_clear_audit_history_without_revoking_access(monkeypatch):
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token)
        private_key, public_key = _generate_ec_keypair()

        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "SOFTWARE",
                "device_label": "History test device",
            },
        )
        assert activation.status_code == 200
        device_id = activation.json()["device_id"]

        metadata_path = f"/api/v1/documents/{doc_id}"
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

        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        history = client.get("/api/v1/owner/access-history", headers=owner_headers)
        assert history.status_code == 200
        assert history.json()["total_count"] >= 2
        event_types = {item["event_type"] for item in history.json()["events"]}
        assert "device_activated" in event_types
        assert "document_opened" in event_types

        cleared = client.delete("/api/v1/owner/access-history", headers=owner_headers)
        assert cleared.status_code == 200
        assert cleared.json()["status"] == "access_history_cleared"
        assert cleared.json()["deleted_count"] >= 2

        empty_history = client.get("/api/v1/owner/access-history", headers=owner_headers)
        assert empty_history.status_code == 200
        assert empty_history.json()["total_count"] == 0

        # Clearing audit events must not alter the active grant or bound device.
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None and device.is_revoked is False
            grant = db.get(RecipientGrant, device.grant_id)
            assert grant is not None and grant.is_revoked is False



def test_owner_folder_create_upload_inventory_and_assign_multiple_pdfs():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        created = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Semester Notes"})
        assert created.status_code == 201
        folder_id = created.json()["folder_id"]
        for n in range(2):
            response = client.post("/api/v1/owner/documents", headers=headers,
                files={"file": (f"notes-{n}.pdf", _make_sample_pdf(n + 1), "application/pdf")},
                data={"title": f"Notes {n}", "recipient_label": "Folder placeholder", "owner_note": "", "folder_id": folder_id})
            assert response.status_code == 201
            assert response.json()["folder_id"] == folder_id
        folders = client.get("/api/v1/owner/folders", headers=headers)
        assert folders.status_code == 200
        item = next(x for x in folders.json() if x["folder_id"] == folder_id)
        assert item["name"] == "Semester Notes" and len(item["documents"]) == 2

        # Folder uploads remain unassigned until the Owner chooses a Recipient.
        with SessionLocal() as db:
            uploaded_ids = [doc["document_id"] for doc in item["documents"]]
            assert db.scalar(
                select(RecipientGrant.id).where(RecipientGrant.document_id.in_(uploaded_ids))
            ) is None

        assigned = client.post(f"/api/v1/owner/folders/{folder_id}/assign", headers=headers, json={"recipient_label": "Sam"})
        assert assigned.status_code == 200
        assert assigned.json()["recipient_label"] == "Sam" and len(assigned.json()["files"]) == 2
        assert all(x["activation_code"] for x in assigned.json()["files"])

        # Retrying an already committed assignment must never create duplicate grants.
        duplicate_assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Sam"},
        )
        assert duplicate_assignment.status_code == 409
        assert duplicate_assignment.json()["detail"]["code"] == "FOLDER_ALREADY_ASSIGNED"

        first_code, second_code = assigned.json()["files"]
        same_private, same_public = _generate_ec_keypair()
        first_activation = client.post("/api/v1/activate", json={"activation_code": first_code["activation_code"], "public_key_spki_b64": same_public, "device_label": "Approved phone"})
        assert first_activation.status_code == 200
        other_private, other_public = _generate_ec_keypair()
        mismatch = client.post("/api/v1/activate", json={"activation_code": second_code["activation_code"], "public_key_spki_b64": other_public, "device_label": "Other phone"})
        assert mismatch.status_code == 409 and mismatch.json()["detail"]["code"] == "FOLDER_DEVICE_MISMATCH"
        same_device = client.post("/api/v1/activate", json={"activation_code": second_code["activation_code"], "public_key_spki_b64": same_public, "device_label": "Approved phone"})
        assert same_device.status_code == 200


def test_24_hour_access_expires_only_at_boundary_then_requires_owner_approval():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        doc_id, activation_code, initial_ref, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()
        activation = client.post("/api/v1/activate", json={"activation_code": activation_code, "public_key_spki_b64": public_key, "device_label": "renewal test"})
        assert activation.status_code == 200
        device_id = activation.json()["device_id"]
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            device.access_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            db.commit()
        ch = client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).json()
        timestamp = datetime.now(timezone.utc).isoformat()
        payload = build_challenge_signing_payload(ch["nonce_b64"], device_id, doc_id, timestamp)
        signature = base64.b64encode(private_key.sign(payload, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        denied = client.post("/api/v1/auth/token", json={"device_id": device_id, "document_id": doc_id, "nonce_id": ch["nonce_id"], "timestamp_iso": timestamp, "signature_b64": signature})
        assert denied.status_code == 403 and denied.json()["detail"]["code"] == "RENEWAL_PENDING"
        requests = client.get("/api/v1/owner/renewal-requests", headers=owner_headers)
        assert requests.status_code == 200 and len(requests.json()) == 1
        request_id = requests.json()[0]["request_id"]
        decision = client.post(f"/api/v1/owner/renewal-requests/{request_id}/decision", headers=owner_headers, json={"approve": True})
        assert decision.status_code == 200 and decision.json()["status"] == "approved"
        ch2 = client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).json()
        timestamp2 = datetime.now(timezone.utc).isoformat()
        payload2 = build_challenge_signing_payload(ch2["nonce_b64"], device_id, doc_id, timestamp2)
        signature2 = base64.b64encode(private_key.sign(payload2, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        renewed = client.post("/api/v1/auth/token", json={"device_id": device_id, "document_id": doc_id, "nonce_id": ch2["nonce_id"], "timestamp_iso": timestamp2, "signature_b64": signature2})
        assert renewed.status_code == 200 and renewed.json()["activation_ref"] != initial_ref
        expiry = datetime.fromisoformat(renewed.json()["access_expires_at"].replace("Z", "+00:00"))
        assert expiry > datetime.now(timezone.utc) + timedelta(hours=23, minutes=59)



def test_expired_access_renewal_requires_original_device_key_and_owner_approval():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        trusted_private, trusted_public = _generate_ec_keypair()
        activation = client.post("/api/v1/activate", json={"activation_code": activation_code, "public_key_spki_b64": trusted_public, "device_label": "Trusted device"})
        assert activation.status_code == 200
        device_id = activation.json()["device_id"]
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            device.access_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            original_code_id = device.activation_code_id
            db.commit()
        ch = client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).json()
        attacker_private, _ = _generate_ec_keypair()
        timestamp = datetime.now(timezone.utc).isoformat()
        payload = build_challenge_signing_payload(ch["nonce_b64"], device_id, doc_id, timestamp)
        forged = base64.b64encode(attacker_private.sign(payload, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        denied = client.post("/api/v1/auth/token", json={"device_id": device_id, "document_id": doc_id, "nonce_id": ch["nonce_id"], "timestamp_iso": timestamp, "signature_b64": forged})
        assert denied.status_code == 401 and denied.json()["detail"]["code"] == "INVALID_SIGNATURE"
        ch2 = client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).json()
        timestamp2 = datetime.now(timezone.utc).isoformat()
        payload2 = build_challenge_signing_payload(ch2["nonce_b64"], device_id, doc_id, timestamp2)
        sig2 = base64.b64encode(trusted_private.sign(payload2, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        pending = client.post("/api/v1/auth/token", json={"device_id": device_id, "document_id": doc_id, "nonce_id": ch2["nonce_id"], "timestamp_iso": timestamp2, "signature_b64": sig2})
        assert pending.status_code == 403 and pending.json()["detail"]["code"] == "RENEWAL_PENDING"
        owner_notifications = client.get("/api/v1/owner/notifications", headers=owner_headers)
        assert owner_notifications.status_code == 200
        assert any(item["notification_type"] == "RENEWAL_APPROVAL_REQUIRED" for item in owner_notifications.json()["notifications"])
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device.activation_code_id == original_code_id
        owner = client.get("/api/v1/owner/renewal-requests", headers=owner_headers).json()[0]
        rejected = client.post(f"/api/v1/owner/renewal-requests/{owner['request_id']}/decision", headers=owner_headers, json={"approve": False})
        assert rejected.status_code == 200 and rejected.json()["status"] == "rejected"
        with SessionLocal() as db:
            assert db.scalar(select(RenewalRequest).where(RenewalRequest.id == owner["request_id"])).status == "REJECTED"
            rejection_notice = db.scalar(select(AppNotification).where(AppNotification.recipient_role == "recipient", AppNotification.recipient_id == device_id, AppNotification.notification_type == "RENEWAL_REJECTED"))
            assert rejection_notice is not None
        assert client.get("/api/v1/owner/renewal-requests", headers=owner_headers).json() == []

        # A rejected request must be reported to the still-expired original device,
        # not silently converted into another pending request.
        ch3 = client.post("/api/v1/auth/challenge", json={"device_id": device_id, "document_id": doc_id}).json()
        timestamp3 = datetime.now(timezone.utc).isoformat()
        payload3 = build_challenge_signing_payload(ch3["nonce_b64"], device_id, doc_id, timestamp3)
        sig3 = base64.b64encode(trusted_private.sign(payload3, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        rejected_retry = client.post("/api/v1/auth/token", json={"device_id": device_id, "document_id": doc_id, "nonce_id": ch3["nonce_id"], "timestamp_iso": timestamp3, "signature_b64": sig3})
        assert rejected_retry.status_code == 403
        assert rejected_retry.json()["detail"]["code"] == "RENEWAL_REJECTED"
        assert client.get("/api/v1/owner/renewal-requests", headers=owner_headers).json() == []


def test_chat_request_is_recipient_initiated_and_owner_decided_with_notifications():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        recipient_private, recipient_public = _generate_ec_keypair()
        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": recipient_public,
                "device_label": "Recipient approved device",
            },
        )
        assert activated.status_code == 200
        device_id = activated.json()["device_id"]
        access_token = activated.json()["access_token"]
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            grant_id = device.grant_id

        create_path = "/api/v1/chat/requests"
        create_headers = _sign_pop_headers(
            recipient_private, device_id, access_token, "POST", create_path
        )
        created = client.post(
            create_path,
            headers=create_headers,
            json={"initial_message": "Hello, I would like to discuss this document."},
        )
        assert created.status_code == 201
        request_id = created.json()["request_id"]
        assert created.json()["status"] == "pending"

        duplicate_headers = _sign_pop_headers(
            recipient_private, device_id, access_token, "POST", create_path
        )
        duplicate = client.post(
            create_path,
            headers=duplicate_headers,
            json={"initial_message": "A duplicate request must be blocked."},
        )
        assert duplicate.status_code == 409
        assert duplicate.json()["detail"]["code"] == "REQUEST_PENDING"

        owner_notices = client.get("/api/v1/owner/notifications", headers=owner_headers)
        assert owner_notices.status_code == 200
        assert any(
            notice["notification_type"] == "CHAT_REQUEST_RECEIVED"
            and notice["related_id"] == request_id
            for notice in owner_notices.json()["notifications"]
        )

        owner_requests = client.get(
            f"/api/v1/owner/chat/grants/{grant_id}/requests",
            headers=owner_headers,
        )
        assert owner_requests.status_code == 200
        assert owner_requests.json()[0]["request_id"] == request_id
        with SessionLocal() as db:
            opening = db.scalar(
                select(ChatMessage).where(ChatMessage.message_request_id == request_id)
            )
            assert opening.sender_role == "recipient"
            assert opening.delivered_at is not None
            assert opening.read_at is None

        # Merely polling requests proves delivery, not that the Owner opened Chat.
        owner_seen_path = f"/api/v1/owner/chat/grants/{grant_id}/seen"
        owner_seen = client.post(owner_seen_path, headers=owner_headers)
        assert owner_seen.status_code == 200
        assert owner_seen.json()["updated_count"] == 1
        with SessionLocal() as db:
            opening = db.scalar(
                select(ChatMessage).where(ChatMessage.message_request_id == request_id)
            )
            assert opening.read_at is not None

        decision_path = f"/api/v1/owner/chat/requests/{request_id}/decision"
        accepted = client.post(
            decision_path,
            headers=owner_headers,
            json={"accept": True},
        )
        assert accepted.status_code == 200
        assert accepted.json()["status"] == "accepted"
        conversation_id = accepted.json()["conversation_id"]

        # Background message fetch must mark Delivered, while the dedicated
        # Seen action is the only operation that marks the recipient as having read it.
        owner_message_path = f"/api/v1/owner/chat/conversations/{conversation_id}/messages"
        owner_message = client.post(
            owner_message_path,
            headers=owner_headers,
            json={"body": "Here is a reply for the Recipient."},
        )
        assert owner_message.status_code == 200
        review_queue_path = f"/api/v1/chat/conversations/{conversation_id}/review-queue"
        queued = client.get(
            review_queue_path,
            headers=_sign_pop_headers(
                recipient_private, device_id, access_token, "GET", review_queue_path
            ),
        )
        assert queued.status_code == 200 and len(queued.json()) == 1
        owner_message_id = owner_message.json()["message_id"]
        with SessionLocal() as db:
            stored_message = db.get(ChatMessage, owner_message_id)
            assert stored_message.delivered_at is not None
            assert stored_message.read_at is None

        recipient_seen_path = f"/api/v1/chat/conversations/{conversation_id}/seen"
        recipient_seen = client.post(
            recipient_seen_path,
            headers=_sign_pop_headers(
                recipient_private, device_id, access_token, "POST", recipient_seen_path
            ),
        )
        assert recipient_seen.status_code == 200
        assert recipient_seen.json()["updated_count"] == 1
        with SessionLocal() as db:
            stored_message = db.get(ChatMessage, owner_message_id)
            assert stored_message.read_at is not None

        recipient_notice_path = "/api/v1/recipient/notifications"
        recipient_notice_headers = _sign_pop_headers(
            recipient_private, device_id, access_token, "GET", recipient_notice_path
        )
        recipient_notices = client.get(
            recipient_notice_path,
            headers=recipient_notice_headers,
        )
        assert recipient_notices.status_code == 200
        assert any(
            notice["notification_type"] == "CHAT_REQUEST_APPROVED"
            and notice["related_id"] == request_id
            for notice in recipient_notices.json()["notifications"]
        )

        # The previous inverted request/decision routes are no longer exposed.
        legacy_owner_create = client.post(
            "/api/v1/owner/chat/requests",
            headers=owner_headers,
            json={"grant_id": grant_id, "initial_message": "Legacy direction"},
        )
        assert legacy_owner_create.status_code == 404
        legacy_recipient_decision = client.post(
            f"/api/v1/chat/requests/{request_id}/decision",
            headers=_sign_pop_headers(
                recipient_private,
                device_id,
                access_token,
                "POST",
                f"/api/v1/chat/requests/{request_id}/decision",
            ),
            json={"accept": False},
        )
        assert legacy_recipient_decision.status_code == 404


def test_owner_rejection_notifies_only_the_bound_recipient_device():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        recipient_private, recipient_public = _generate_ec_keypair()
        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": recipient_public,
                "device_label": "Recipient approved device",
            },
        )
        assert activated.status_code == 200
        device_id = activated.json()["device_id"]
        access_token = activated.json()["access_token"]
        create_path = "/api/v1/chat/requests"
        created = client.post(
            create_path,
            headers=_sign_pop_headers(
                recipient_private, device_id, access_token, "POST", create_path
            ),
            json={"initial_message": "Please enable private chat for this document."},
        )
        assert created.status_code == 201
        request_id = created.json()["request_id"]

        rejected = client.post(
            f"/api/v1/owner/chat/requests/{request_id}/decision",
            headers=owner_headers,
            json={"accept": False},
        )
        assert rejected.status_code == 200
        assert rejected.json()["status"] == "rejected"

        with SessionLocal() as db:
            notice = db.scalar(
                select(AppNotification).where(
                    AppNotification.recipient_role == "recipient",
                    AppNotification.recipient_id == device_id,
                    AppNotification.notification_type == "CHAT_REQUEST_REJECTED",
                    AppNotification.related_id == request_id,
                )
            )
            assert notice is not None
            opening = db.scalar(
                select(ChatMessage).where(ChatMessage.message_request_id == request_id)
            )
            assert opening.moderation_status == "rejected"
            assert opening.moderation_reason == "request_declined"



def test_owner_can_remove_pdf_from_folder_without_deleting_pdf_record():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        folder = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Research Papers"},
        )
        assert folder.status_code == 201
        folder_id = folder.json()["folder_id"]

        uploaded = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("paper.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Research Paper",
                "recipient_label": "Folder placeholder",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert uploaded.status_code == 201
        document_id = uploaded.json()["document_id"]

        detached = client.delete(
            f"/api/v1/owner/folders/{folder_id}/documents/{document_id}",
            headers=headers,
        )
        assert detached.status_code == 200
        assert detached.json()["status"] == "document_removed_from_folder"

        folder_list = client.get("/api/v1/owner/folders", headers=headers)
        item = next(row for row in folder_list.json() if row["folder_id"] == folder_id)
        assert item["documents"] == []

        documents = client.get("/api/v1/owner/documents", headers=headers)
        assert any(row["document_id"] == document_id for row in documents.json())

        with SessionLocal() as db:
            document = db.get(Document, document_id)
            assert document is not None
            assert document.folder_id is None



def test_recipient_can_report_chat_and_owner_can_block_only_that_chat():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        recipient_private, recipient_public = _generate_ec_keypair()
        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": recipient_public,
                "device_label": "Report test device",
            },
        )
        assert activated.status_code == 200
        device_id = activated.json()["device_id"]
        access_token = activated.json()["access_token"]

        create_path = "/api/v1/chat/requests"
        created = client.post(
            create_path,
            headers=_sign_pop_headers(recipient_private, device_id, access_token, "POST", create_path),
            json={"initial_message": "I would like to open a private chat."},
        )
        assert created.status_code == 201
        request_id = created.json()["request_id"]
        conversation_id = created.json()["conversation_id"]

        accepted = client.post(
            f"/api/v1/owner/chat/requests/{request_id}/decision",
            headers=owner_headers,
            json={"accept": True},
        )
        assert accepted.status_code == 200
        assert accepted.json()["status"] == "accepted"

        report_path = f"/api/v1/chat/conversations/{conversation_id}/reports"
        reported = client.post(
            report_path,
            headers=_sign_pop_headers(recipient_private, device_id, access_token, "POST", report_path),
            json={"reason": "SPAM", "details": "Testing the chat report workflow."},
        )
        assert reported.status_code == 201
        report_id = reported.json()["report_id"]
        assert reported.json()["status"] == "OPEN"

        owner_reports = client.get("/api/v1/owner/chat/reports", headers=owner_headers)
        assert owner_reports.status_code == 200
        assert any(item["report_id"] == report_id for item in owner_reports.json())

        owner_notice = client.get("/api/v1/owner/notifications", headers=owner_headers)
        assert any(
            item["notification_type"] == "CHAT_REPORT_RECEIVED"
            and item["related_id"] == report_id
            for item in owner_notice.json()["notifications"]
        )

        decision_path = f"/api/v1/owner/chat/reports/{report_id}/decision"
        decided = client.post(
            decision_path,
            headers=owner_headers,
            json={"action": "block_chat"},
        )
        assert decided.status_code == 200
        assert decided.json()["status"] == "ACTIONED"
        assert decided.json()["review_action"] == "BLOCK_CHAT"

        with SessionLocal() as db:
            report = db.get(ChatReport, report_id)
            assert report is not None
            assert report.reviewed_at is not None
            grant = db.get(RecipientGrant, activated.json()["document"]["grants"][0]["grant_id"]) if activated.json()["document"].get("grants") else None
            conversation = db.get(__import__("app.chat_models", fromlist=["ChatConversation"]).ChatConversation, conversation_id)
            assert conversation is not None and conversation.is_closed is True

        message_path = f"/api/v1/chat/conversations/{conversation_id}/messages"
        denied = client.get(
            message_path,
            headers=_sign_pop_headers(recipient_private, device_id, access_token, "GET", message_path),
        )
        assert denied.status_code == 404

        # Blocking the chat must not revoke the Recipient's PDF grant or device binding.
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None and device.is_revoked is False



def test_owner_folder_revoke_closes_all_pdf_grants_without_deleting_documents():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        created = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": "Shared Research"},
        )
        assert created.status_code == 201
        folder_id = created.json()["folder_id"]

        for index in range(2):
            uploaded = client.post(
                "/api/v1/owner/documents",
                headers=owner_headers,
                files={"file": (f"paper-{index}.pdf", _make_sample_pdf(index + 1), "application/pdf")},
                data={
                    "title": f"Research Paper {index}",
                    "recipient_label": "Folder placeholder",
                    "owner_note": "",
                    "folder_id": folder_id,
                },
            )
            assert uploaded.status_code == 201

        assigned = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=owner_headers,
            json={"recipient_label": "Research Recipient"},
        )
        assert assigned.status_code == 200
        first_code, second_code = assigned.json()["files"]

        private_key, public_key = _generate_ec_keypair()
        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": first_code["activation_code"],
                "public_key_spki_b64": public_key,
                "device_label": "Approved research device",
            },
        )
        assert activation.status_code == 200
        device_id = activation.json()["device_id"]

        revoked = client.post(
            f"/api/v1/owner/folders/{folder_id}/revoke",
            headers=owner_headers,
        )
        assert revoked.status_code == 200
        assert revoked.json() == {
            "status": "folder_access_revoked",
            "revoked_grants": 2,
            "revoked_devices": 1,
            "invalidated_codes": 1,
        }

        inventory = client.get("/api/v1/owner/documents", headers=owner_headers)
        assert inventory.status_code == 200
        assert sum(1 for item in inventory.json() if item["folder_id"] == folder_id) == 2

        with SessionLocal() as db:
            grants = db.scalars(select(RecipientGrant)).all()
            folder_grants = [grant for grant in grants if grant.recipient_label == "Research Recipient"]
            assert len(folder_grants) == 2
            assert all(grant.is_revoked for grant in folder_grants)
            device = db.get(DeviceBinding, device_id)
            assert device is not None and device.is_revoked is True

        second_activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": second_code["activation_code"],
                "public_key_spki_b64": public_key,
                "device_label": "Approved research device",
            },
        )
        assert second_activation.status_code == 409
        assert second_activation.json()["detail"]["code"] == "CODE_SUPERSEDED"


def test_upload_rejects_corrupt_pdf_with_valid_magic_header():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        response = client.post(
            "/api/v1/owner/documents",
            headers={"Authorization": f"Bearer {owner_token}"},
            files={
                "file": (
                    "corrupt.pdf",
                    b"%PDF-1.7\\nThis has a PDF signature but no valid objects or cross-reference data.",
                    "application/pdf",
                )
            },
            data={
                "title": "Corrupt PDF",
                "recipient_label": "Test Recipient",
                "owner_note": "",
            },
        )

        assert response.status_code == 422
        assert response.json()["detail"]["code"] == "INVALID_OR_CORRUPT_PDF"


def test_folder_expected_document_count_blocks_partial_assignment_and_excess_upload():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        created = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Complete Batch", "expected_document_count": 2},
        )
        assert created.status_code == 201
        folder_id = created.json()["folder_id"]
        assert created.json()["expected_document_count"] == 2

        first_pdf_bytes = _make_sample_pdf(1)
        first = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("first.pdf", first_pdf_bytes, "application/pdf")},
            data={
                "title": "First PDF",
                "recipient_label": "Batch placeholder",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert first.status_code == 201

        incomplete_assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Recipient A"},
        )
        assert incomplete_assignment.status_code == 409
        assert incomplete_assignment.json()["detail"]["code"] == "FOLDER_UPLOAD_INCOMPLETE"

        second = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("second.pdf", _make_sample_pdf(2), "application/pdf")},
            data={
                "title": "Second PDF",
                "recipient_label": "Batch placeholder",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert second.status_code == 201

        # A retry after the expected count is reached is still an idempotent
        # success when the original upload committed but its response was lost.
        retry_first = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("first-retry.pdf", first_pdf_bytes, "application/pdf")},
            data={
                "title": "First PDF retry",
                "recipient_label": "Batch placeholder",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert retry_first.status_code == 201
        assert retry_first.json()["document_id"] == first.json()["document_id"]

        complete_assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Recipient A"},
        )
        assert complete_assignment.status_code == 200
        assert len(complete_assignment.json()["files"]) == 2

        third = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("third.pdf", _make_sample_pdf(3), "application/pdf")},
            data={
                "title": "Unexpected Third PDF",
                "recipient_label": "Batch placeholder",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert third.status_code == 409
        assert third.json()["detail"]["code"] == "FOLDER_UPLOAD_COUNT_EXCEEDED"


def test_adding_existing_pdf_expands_expected_folder_count_without_revoking_old_grants():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        folder = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Expandable Folder", "expected_document_count": 1},
        )
        assert folder.status_code == 201
        folder_id = folder.json()["folder_id"]

        first = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("first.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "First in Folder",
                "recipient_label": "Folder placeholder",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert first.status_code == 201

        assigned = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Existing Recipient"},
        )
        assert assigned.status_code == 200

        second = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("second.pdf", _make_sample_pdf(2), "application/pdf")},
            data={
                "title": "Second Outside Folder",
                "recipient_label": "Direct Recipient",
                "owner_note": "",
            },
        )
        assert second.status_code == 201
        second_id = second.json()["document_id"]

        added = client.post(
            f"/api/v1/owner/folders/{folder_id}/documents/{second_id}",
            headers=headers,
        )
        assert added.status_code == 200
        duplicate_add = client.post(
            f"/api/v1/owner/folders/{folder_id}/documents/{second_id}",
            headers=headers,
        )
        assert duplicate_add.status_code == 200

        folder_list = client.get("/api/v1/owner/folders", headers=headers)
        current = next(item for item in folder_list.json() if item["folder_id"] == folder_id)
        assert current["expected_document_count"] == 2
        assert len(current["documents"]) == 2

        with SessionLocal() as db:
            old_grant = db.scalar(
                select(RecipientGrant).where(
                    RecipientGrant.document_id == first.json()["document_id"],
                    RecipientGrant.recipient_label == "Existing Recipient",
                )
            )
            assert old_grant is not None and old_grant.is_revoked is False

        second_assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Another Recipient"},
        )
        assert second_assignment.status_code == 200
        assert len(second_assignment.json()["files"]) == 2

def test_removing_pdf_from_incomplete_folder_preserves_missing_upload_target():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        folder = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Incomplete removal", "expected_document_count": 3},
        ).json()
        folder_id = folder["folder_id"]
        uploaded = []
        for index in range(2):
            response = client.post(
                "/api/v1/owner/documents",
                headers=headers,
                files={"file": (f"remove-{index}.pdf", _make_sample_pdf(index + 1), "application/pdf")},
                data={
                    "title": f"Remove {index}",
                    "recipient_label": "Unassigned",
                    "folder_id": folder_id,
                },
            )
            assert response.status_code == 201
            uploaded.append(response.json()["document_id"])

        removed = client.delete(
            f"/api/v1/owner/folders/{folder_id}/documents/{uploaded[0]}",
            headers=headers,
        )
        assert removed.status_code == 200

        current = client.get("/api/v1/owner/folders", headers=headers).json()
        item = next(row for row in current if row["folder_id"] == folder_id)
        assert item["expected_document_count"] == 2
        assert len(item["documents"]) == 1

        incomplete = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Recipient A"},
        )
        assert incomplete.status_code == 409
        assert incomplete.json()["detail"]["code"] == "FOLDER_UPLOAD_INCOMPLETE"

        final_upload = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("remove-final.pdf", _make_sample_pdf(3), "application/pdf")},
            data={
                "title": "Final expected PDF",
                "recipient_label": "Unassigned",
                "folder_id": folder_id,
            },
        )
        assert final_upload.status_code == 201
        assigned = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Recipient A"},
        )
        assert assigned.status_code == 200
        assert len(assigned.json()["files"]) == 2


def test_moving_pdf_between_folders_adjusts_expected_targets_without_completing_batches():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        source = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Source batch", "expected_document_count": 3},
        ).json()
        target = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Target batch", "expected_document_count": 2},
        ).json()
        source_id = source["folder_id"]
        target_id = target["folder_id"]

        source_docs = []
        for index in range(2):
            response = client.post(
                "/api/v1/owner/documents",
                headers=headers,
                files={"file": (f"source-{index}.pdf", _make_sample_pdf(index + 1), "application/pdf")},
                data={"title": f"Source {index}", "recipient_label": "Unassigned", "folder_id": source_id},
            )
            assert response.status_code == 201
            source_docs.append(response.json()["document_id"])

        target_upload = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("target.pdf", _make_sample_pdf(3), "application/pdf")},
            data={"title": "Target", "recipient_label": "Unassigned", "folder_id": target_id},
        )
        assert target_upload.status_code == 201

        moved = client.post(
            f"/api/v1/owner/folders/{target_id}/documents/{source_docs[0]}",
            headers=headers,
        )
        assert moved.status_code == 200

        folders = client.get("/api/v1/owner/folders", headers=headers).json()
        source_item = next(row for row in folders if row["folder_id"] == source_id)
        target_item = next(row for row in folders if row["folder_id"] == target_id)
        assert source_item["expected_document_count"] == 2
        assert len(source_item["documents"]) == 1
        assert target_item["expected_document_count"] == 3
        assert len(target_item["documents"]) == 2

        for current_folder_id, label in ((source_id, "Source Recipient"), (target_id, "Target Recipient")):
            incomplete = client.post(
                f"/api/v1/owner/folders/{current_folder_id}/assign",
                headers=headers,
                json={"recipient_label": label},
            )
            assert incomplete.status_code == 409
            assert incomplete.json()["detail"]["code"] == "FOLDER_UPLOAD_INCOMPLETE"


def test_deleting_pdf_from_incomplete_folder_decrements_expected_target_not_to_actual_count():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        folder = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Delete incomplete", "expected_document_count": 3},
        ).json()
        folder_id = folder["folder_id"]
        uploaded = []
        for index in range(2):
            response = client.post(
                "/api/v1/owner/documents",
                headers=headers,
                files={"file": (f"delete-{index}.pdf", _make_sample_pdf(index + 1), "application/pdf")},
                data={"title": f"Delete {index}", "recipient_label": "Unassigned", "folder_id": folder_id},
            )
            assert response.status_code == 201
            uploaded.append(response.json()["document_id"])

        deleted = client.delete(f"/api/v1/owner/documents/{uploaded[0]}", headers=headers)
        assert deleted.status_code == 200

        folders = client.get("/api/v1/owner/folders", headers=headers).json()
        item = next(row for row in folders if row["folder_id"] == folder_id)
        assert item["expected_document_count"] == 2
        assert len(item["documents"]) == 1

        incomplete = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Recipient A"},
        )
        assert incomplete.status_code == 409
        assert incomplete.json()["detail"]["code"] == "FOLDER_UPLOAD_INCOMPLETE"

def test_disabled_folder_pdf_cannot_be_assigned_or_issue_activation_codes():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        headers = {"Authorization": f"Bearer {owner_token}"}
        folder = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Disabled protection", "expected_document_count": 1},
        )
        assert folder.status_code == 201
        folder_id = folder.json()["folder_id"]

        uploaded = client.post(
            "/api/v1/owner/documents",
            headers=headers,
            files={"file": ("disabled.pdf", _make_sample_pdf(1), "application/pdf")},
            data={
                "title": "Disabled PDF",
                "recipient_label": "Unassigned",
                "owner_note": "",
                "folder_id": folder_id,
            },
        )
        assert uploaded.status_code == 201
        document_id = uploaded.json()["document_id"]

        disabled = client.patch(
            f"/api/v1/owner/documents/{document_id}",
            headers=headers,
            json={"is_enabled": False},
        )
        assert disabled.status_code == 200
        assert disabled.json()["is_enabled"] is False

        assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Recipient"},
        )
        assert assignment.status_code == 409
        assert assignment.json()["detail"]["code"] == "FOLDER_CONTAINS_DISABLED_PDF"

        activation_code = client.post(
            f"/api/v1/owner/documents/{document_id}/activation-code",
            headers=headers,
        )
        assert activation_code.status_code == 403
        assert activation_code.json()["detail"]["code"] == "DOCUMENT_DISABLED"

        enabled = client.patch(
            f"/api/v1/owner/documents/{document_id}",
            headers=headers,
            json={"is_enabled": True},
        )
        assert enabled.status_code == 200
        assignment_after_enable = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign",
            headers=headers,
            json={"recipient_label": "Recipient"},
        )
        assert assignment_after_enable.status_code == 200
        assert len(assignment_after_enable.json()["files"]) == 1

def test_owner_document_lock_refreshes_previously_loaded_identity_map_state():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=1)

        with SessionLocal() as stale_session, SessionLocal() as writer_session:
            cached_document = stale_session.get(Document, document_id)
            assert cached_document is not None
            assert cached_document.is_enabled is True

            writer_document = writer_session.get(Document, document_id)
            assert writer_document is not None
            writer_document.is_enabled = False
            writer_session.commit()

            # The first Session still has the old ORM instance in its identity
            # map. The mutation lock must refresh the row after FOR UPDATE.
            assert cached_document.is_enabled is True
            locked_document = _lock_owner_document_for_mutation(
                stale_session,
                document_id,
            )
            assert locked_document.is_enabled is False
