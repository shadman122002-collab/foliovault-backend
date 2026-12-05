import base64
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from io import BytesIO
import os
from pathlib import Path
import sys
import time
import uuid

from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat
from fastapi.testclient import TestClient
from PIL import Image, ImageChops
import pypdfium2 as pdfium
import pytest
from sqlalchemy import event, select

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app.config import get_settings  # noqa: E402
from app.crypto import (  # noqa: E402
    build_canonical_request_payload,
    canonicalize_query_params,
    build_challenge_signing_payload,
    decrypt_pdf_envelope,
    encrypt_pdf_envelope,
    issue_access_token,
)
from app.database import Base, SessionLocal, engine  # noqa: E402
from app.main import app, limiter  # noqa: E402
import app.main as main_module  # noqa: E402
from app.models import AccessEvent, ActivationCode, DeviceBinding, OwnerCredential, PdfPreparation, RecipientGrant  # noqa: E402
from app.chat_models import CapturePolicyState, ChatMessage  # noqa: E402
from app.pdf_preparation import encrypt_prepared_page, prepared_page_blob_key  # noqa: E402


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


def _prepare_document(
    client: TestClient,
    document_id: str,
    private_key: ec.EllipticCurvePrivateKey,
    device_id: str,
    token: str,
) -> None:
    start_path = f"/api/v1/documents/{document_id}/prepare"
    started = client.post(
        start_path,
        headers=_sign_pop_headers(private_key, device_id, token, "POST", start_path),
    )
    assert started.status_code == 200, started.text
    status_path = f"/api/v1/documents/{document_id}/preparation"
    for _ in range(300):
        response = client.get(
            status_path,
            headers=_sign_pop_headers(private_key, device_id, token, "GET", status_path),
        )
        assert response.status_code == 200, response.text
        payload = response.json()
        if payload["status"] == "ready":
            assert payload["pages_ready"] == payload["page_count"]
            assert payload["progress_percent"] == 100
            return
        if payload["status"] == "failed":
            pytest.fail(f"PDF preparation failed: {payload}")
        time.sleep(0.02)
    pytest.fail("PDF preparation did not reach READY within the test timeout.")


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


def test_exact_pdf_duplicate_upload_is_rejected_without_creating_another_document():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        pdf_bytes = _make_sample_pdf(1)
        first = client.post(
            "/api/v1/owner/documents",
            headers=owner_headers,
            files={"file": ("same.pdf", pdf_bytes, "application/pdf")},
            data={"title": "First copy", "recipient_label": "Recipient", "owner_note": ""},
        )
        assert first.status_code == 201, first.text

        duplicate = client.post(
            "/api/v1/owner/documents",
            headers=owner_headers,
            files={"file": ("same-again.pdf", pdf_bytes, "application/pdf")},
            data={"title": "Second copy", "recipient_label": "Recipient", "owner_note": ""},
        )
        assert duplicate.status_code == 409
        assert duplicate.json()["detail"]["code"] == "DUPLICATE_PDF"

        listed = client.get("/api/v1/owner/documents", headers=owner_headers)
        assert listed.status_code == 200
        assert len(listed.json()) == 1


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

def test_reader_can_open_first_page_while_remaining_pages_are_preparing(monkeypatch):
    async def keep_background_job_queued(*args, **kwargs):
        return None

    monkeypatch.setattr(main_module, "start_pdf_preparation", keep_background_job_queued)
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=2)
        private_key, public_key_spki = _generate_ec_keypair()
        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key_spki,
                "key_algorithm": "EC_P256_SHA256",
                "key_security_level": "UNKNOWN",
                "device_label": "Progressive reader test",
            },
        )
        assert activated.status_code == 200, activated.text
        device_id = activated.json()["device_id"]
        token = activated.json()["access_token"]

        start_path = f"/api/v1/documents/{document_id}/prepare"
        started = client.post(
            start_path,
            headers=_sign_pop_headers(private_key, device_id, token, "POST", start_path),
        )
        assert started.status_code == 200, started.text

        settings = get_settings()
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None
            grant = db.get(RecipientGrant, device.grant_id)
            assert grant is not None
            job = db.scalar(
                select(PdfPreparation).where(
                    PdfPreparation.document_id == document_id,
                    PdfPreparation.grant_id == grant.id,
                    PdfPreparation.device_id == device_id,
                )
            )
            assert job is not None
            job.status = "processing"
            job.pages_ready = 1
            db.commit()
            encrypted_page = encrypt_prepared_page(
                png_bytes=b"prepared-page-one",
                settings=settings,
                document_id=document_id,
                grant_id=grant.id,
                device_id=device_id,
                activation_ref=device.activation_ref,
                page_number=1,
            )
            object_key = prepared_page_blob_key(document_id, grant.id, device_id, 1)

        main_module.get_blob_store(settings).put_encrypted_blob(object_key, encrypted_page)

        first_page_path = f"/api/v1/documents/{document_id}/pages/1"
        first_page = client.get(
            first_page_path,
            headers=_sign_pop_headers(private_key, device_id, token, "GET", first_page_path),
        )
        assert first_page.status_code == 200, first_page.text
        assert first_page.content == b"prepared-page-one"

        second_page_path = f"/api/v1/documents/{document_id}/pages/2"
        preparing_page = client.get(
            second_page_path,
            headers=_sign_pop_headers(private_key, device_id, token, "GET", second_page_path),
        )
        assert preparing_page.status_code == 425
        assert preparing_page.headers.get("Retry-After") == "2"
        assert preparing_page.json()["detail"]["code"] == "PAGE_PREPARING"

        with SessionLocal() as db:
            job = db.scalar(
                select(PdfPreparation).where(
                    PdfPreparation.document_id == document_id,
                    PdfPreparation.device_id == device_id,
                )
            )
            assert job is not None
            job.status = "failed"
            job.error_code = "PDF_PREPARATION_FAILED"
            job.error_message = "simulated background failure"
            db.commit()

        # Previously prepared pages remain readable; later pages fail explicitly.
        first_page_after_failure = client.get(
            first_page_path,
            headers=_sign_pop_headers(private_key, device_id, token, "GET", first_page_path),
        )
        assert first_page_after_failure.status_code == 200
        failed_page = client.get(
            second_page_path,
            headers=_sign_pop_headers(private_key, device_id, token, "GET", second_page_path),
        )
        assert failed_page.status_code == 503
        assert failed_page.json()["detail"]["code"] == "PAGE_PREPARATION_FAILED"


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

        # Prepare every page before testing the protected page endpoint.
        _prepare_document(client, doc_id, priv1, device_id, token)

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

        _prepare_document(client, doc_id, priv, device_id, token)
        page_path = f"/api/v1/documents/{doc_id}/pages/1"
        # Preparation helper returns only after every page is READY, so the
        # first reader request must now succeed rather than expose a partial state.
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

        _prepare_document(client, doc_id, priv, device_id, act["access_token"])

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
        folder = client.post(
            "/api/v1/owner/folders",
            headers=headers,
            json={"name": "Storage mapped folder"},
        )
        assert folder.status_code == 201, folder.text
        moved = client.patch(
            f"/api/v1/owner/folders/{folder.json()['folder_id']}/documents/{doc_id}",
            headers=headers,
        )
        assert moved.status_code == 200, moved.text
        inventory = client.get("/api/v1/owner/storage", headers=headers)
        assert inventory.status_code == 200
        payload = inventory.json()
        assert payload["file_count"] == 2
        assert payload["untracked_file_count"] == 1
        assert payload["total_size_bytes"] == sum(item.size_bytes for item in store.list_objects())
        objects_by_key = {item["blob_key"]: item for item in payload["files"]}
        assert objects_by_key[registered_key]["is_registered"] is True
        assert objects_by_key[registered_key]["title"] == "Q4 Confidential Brief"
        assert objects_by_key[registered_key]["folder_name"] == "Storage mapped folder"
        assert objects_by_key[orphan_key]["is_registered"] is False
        assert objects_by_key[orphan_key]["folder_name"] is None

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



def test_24_hour_access_expires_at_boundary_and_requires_owner_approval():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()

        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_security_level": "TEE",
                "device_label": "24-hour renewal test device",
            },
        )
        assert activation.status_code == 200
        first = activation.json()
        device_id = first["device_id"]
        initial_ref = first["activation_ref"]
        initial_expiry = datetime.fromisoformat(first["access_expires_at"].replace("Z", "+00:00"))
        assert initial_expiry > datetime.now(timezone.utc) + timedelta(hours=23, minutes=59)

        document_path = f"/api/v1/documents/{doc_id}"
        before_boundary = client.get(
            document_path,
            headers=_sign_pop_headers(private_key, device_id, first["access_token"], "GET", document_path),
        )
        assert before_boundary.status_code == 200

        # Refreshing the short-lived token inside the grant window must not
        # extend the 24-hour grant or emit a renewal event.
        challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        )
        assert challenge.status_code == 200
        ch = challenge.json()
        timestamp_iso = datetime.now(timezone.utc).isoformat()
        payload = build_challenge_signing_payload(ch["nonce_b64"], device_id, doc_id, timestamp_iso)
        signature = base64.b64encode(private_key.sign(payload, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        ordinary_refresh = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": ch["nonce_id"],
                "timestamp_iso": timestamp_iso,
                "signature_b64": signature,
            },
        )
        assert ordinary_refresh.status_code == 200
        ordinary = ordinary_refresh.json()
        assert ordinary["renewal_code_issued"] is False
        assert ordinary["activation_ref"] == initial_ref
        assert datetime.fromisoformat(ordinary["access_expires_at"].replace("Z", "+00:00")) == initial_expiry

        history_before = client.get("/api/v1/owner/access-history", headers=owner_headers)
        assert history_before.status_code == 200
        assert "access_renewed" not in {e["event_type"] for e in history_before.json()["events"]}

        # Simulate crossing the 24-hour boundary while leaving the JWT itself
        # valid, so the protected endpoint tests the persistent grant expiry.
        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None
            device.access_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            db.commit()

        expired_access = client.get(
            document_path,
            headers=_sign_pop_headers(private_key, device_id, ordinary["access_token"], "GET", document_path),
        )
        assert expired_access.status_code == 403
        assert expired_access.json()["detail"]["code"] == "ACCESS_EXPIRED"

        # The device proof creates a pending request; no credential is issued
        # until the Owner explicitly approves it.
        renewed_challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        )
        assert renewed_challenge.status_code == 200
        ch2 = renewed_challenge.json()
        timestamp2 = datetime.now(timezone.utc).isoformat()
        payload2 = build_challenge_signing_payload(ch2["nonce_b64"], device_id, doc_id, timestamp2)
        signature2 = base64.b64encode(private_key.sign(payload2, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        renewal_request = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": ch2["nonce_id"],
                "timestamp_iso": timestamp2,
                "signature_b64": signature2,
            },
        )
        assert renewal_request.status_code == 403
        assert renewal_request.json()["detail"]["code"] == "RENEWAL_REQUESTED"

        # A repeated proof from the same device must reuse the pending request
        # and must not create duplicate Owner notifications.
        duplicate_challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        )
        assert duplicate_challenge.status_code == 200
        duplicate_ch = duplicate_challenge.json()
        duplicate_timestamp = datetime.now(timezone.utc).isoformat()
        duplicate_payload = build_challenge_signing_payload(
            duplicate_ch["nonce_b64"], device_id, doc_id, duplicate_timestamp
        )
        duplicate_signature = base64.b64encode(
            private_key.sign(duplicate_payload, ec.ECDSA(hashes.SHA256()))
        ).decode("ascii")
        duplicate_request = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": duplicate_ch["nonce_id"],
                "timestamp_iso": duplicate_timestamp,
                "signature_b64": duplicate_signature,
            },
        )
        assert duplicate_request.status_code == 403
        assert duplicate_request.json()["detail"]["code"] == "RENEWAL_REQUESTED"



        pending = client.get("/api/v1/owner/renewal-requests", headers=owner_headers)
        assert pending.status_code == 200
        assert len(pending.json()) == 1
        request_id = pending.json()[0]["request_id"]
        owner_notifications = client.get("/api/v1/owner/notifications", headers=owner_headers)
        assert owner_notifications.status_code == 200
        renewal_notifications = [
            item for item in owner_notifications.json()
            if item["notification_type"] == "RENEWAL_REQUEST" and item["related_id"] == request_id
        ]
        assert len(renewal_notifications) == 1
        owner_notifications = client.get("/api/v1/owner/notifications", headers=owner_headers)
        assert owner_notifications.status_code == 200
        renewal_notifications = [
            item for item in owner_notifications.json()
            if item["notification_type"] == "RENEWAL_REQUEST" and item["related_id"] == request_id
        ]
        assert len(renewal_notifications) == 1
        owner_notifications = client.get("/api/v1/owner/notifications", headers=owner_headers)
        assert owner_notifications.status_code == 200
        assert sum(item["notification_type"] == "RENEWAL_REQUEST" for item in owner_notifications.json()) == 1

        approved = client.post(
            f"/api/v1/owner/renewal-requests/{request_id}/decision",
            headers=owner_headers,
            json={"approve": True},
        )
        assert approved.status_code == 200
        assert approved.json()["status"] == "APPROVED"

        approved_challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        )
        assert approved_challenge.status_code == 200
        ch3 = approved_challenge.json()
        timestamp3 = datetime.now(timezone.utc).isoformat()
        payload3 = build_challenge_signing_payload(ch3["nonce_b64"], device_id, doc_id, timestamp3)
        signature3 = base64.b64encode(private_key.sign(payload3, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        renewed_response = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": ch3["nonce_id"],
                "timestamp_iso": timestamp3,
                "signature_b64": signature3,
            },
        )
        assert renewed_response.status_code == 200
        renewed = renewed_response.json()
        assert renewed["renewal_code_issued"] is False
        assert renewed["activation_ref"] == initial_ref
        renewed_expiry = datetime.fromisoformat(renewed["access_expires_at"].replace("Z", "+00:00"))
        assert renewed_expiry > datetime.now(timezone.utc) + timedelta(hours=23, minutes=59)

        after_renewal = client.get(
            document_path,
            headers=_sign_pop_headers(private_key, device_id, renewed["access_token"], "GET", document_path),
        )
        assert after_renewal.status_code == 200

        history_after = client.get("/api/v1/owner/access-history", headers=owner_headers)
        assert history_after.status_code == 200
        renewed_events = [e for e in history_after.json()["events"] if e["event_type"] == "renewal_approved"]
        assert len(renewed_events) == 1


def test_expired_access_renewal_requires_original_key_and_owner_approval():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        trusted_private, trusted_public = _generate_ec_keypair()

        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": trusted_public,
                "key_security_level": "TEE",
                "device_label": "Trusted device",
            },
        )
        assert activation.status_code == 200
        device_id = activation.json()["device_id"]

        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None
            device.access_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            db.commit()
            original_code_id = device.activation_code_id
            original_ref = device.activation_ref

        # A different key cannot create an approved renewal for this binding.
        challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        )
        assert challenge.status_code == 200
        ch = challenge.json()
        attacker_private, _ = _generate_ec_keypair()
        timestamp = datetime.now(timezone.utc).isoformat()
        payload = build_challenge_signing_payload(ch["nonce_b64"], device_id, doc_id, timestamp)
        forged_signature = base64.b64encode(attacker_private.sign(payload, ec.ECDSA(hashes.SHA256()))).decode("ascii")
        denied = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": ch["nonce_id"],
                "timestamp_iso": timestamp,
                "signature_b64": forged_signature,
            },
        )
        assert denied.status_code == 401
        assert denied.json()["detail"]["code"] == "INVALID_SIGNATURE"

        # The original key proves possession but must still wait for Owner approval.
        trusted_challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        )
        assert trusted_challenge.status_code == 200
        trusted_ch = trusted_challenge.json()
        trusted_timestamp = datetime.now(timezone.utc).isoformat()
        trusted_payload = build_challenge_signing_payload(
            trusted_ch["nonce_b64"], device_id, doc_id, trusted_timestamp
        )
        trusted_signature = base64.b64encode(
            trusted_private.sign(trusted_payload, ec.ECDSA(hashes.SHA256()))
        ).decode("ascii")
        requested = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": trusted_ch["nonce_id"],
                "timestamp_iso": trusted_timestamp,
                "signature_b64": trusted_signature,
            },
        )
        assert requested.status_code == 403
        assert requested.json()["detail"]["code"] == "RENEWAL_REQUESTED"

        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None
            stored_expiry = device.access_expires_at.replace(tzinfo=timezone.utc) if device.access_expires_at.tzinfo is None else device.access_expires_at
            assert stored_expiry < datetime.now(timezone.utc)
            assert device.activation_code_id == original_code_id
            assert device.activation_ref == original_ref

        pending = client.get("/api/v1/owner/renewal-requests", headers=owner_headers)
        assert pending.status_code == 200
        assert len(pending.json()) == 1
        request_id = pending.json()[0]["request_id"]
        decision = client.post(
            f"/api/v1/owner/renewal-requests/{request_id}/decision",
            headers=owner_headers,
            json={"approve": True},
        )
        assert decision.status_code == 200
        assert decision.json()["status"] == "APPROVED"

        final_challenge = client.post(
            "/api/v1/auth/challenge",
            json={"device_id": device_id, "document_id": doc_id},
        )
        assert final_challenge.status_code == 200
        final_ch = final_challenge.json()
        final_timestamp = datetime.now(timezone.utc).isoformat()
        final_payload = build_challenge_signing_payload(
            final_ch["nonce_b64"], device_id, doc_id, final_timestamp
        )
        final_signature = base64.b64encode(
            trusted_private.sign(final_payload, ec.ECDSA(hashes.SHA256()))
        ).decode("ascii")
        allowed = client.post(
            "/api/v1/auth/token",
            json={
                "device_id": device_id,
                "document_id": doc_id,
                "nonce_id": final_ch["nonce_id"],
                "timestamp_iso": final_timestamp,
                "signature_b64": final_signature,
            },
        )
        assert allowed.status_code == 200
        assert allowed.json()["renewal_code_issued"] is False
        assert allowed.json()["activation_ref"] == original_ref

        history = client.get("/api/v1/owner/access-history", headers=owner_headers)
        assert history.status_code == 200
        assert len([e for e in history.json()["events"] if e["event_type"] == "renewal_approved"]) == 1


def test_recipient_initiates_chat_and_owner_approves_or_rejects():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        doc_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()
        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_security_level": "UNKNOWN",
                "device_label": "Chat Recipient",
            },
        )
        assert activated.status_code == 200, activated.text
        activation = activated.json()
        with SessionLocal() as db:
            grant_id = db.get(DeviceBinding, activation["device_id"]).grant_id

        request_path = "/api/v1/chat/requests"
        request_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "POST", request_path
        )
        created = client.post(
            request_path,
            headers=request_headers,
            json={"grant_id": grant_id, "initial_message": "Hello, I would like to chat."},
        )
        assert created.status_code == 201, created.text
        request_item = created.json()
        assert request_item["status"] == "pending"

        # The recipient cannot self-approve, and the Owner cannot initiate instead.
        self_decision_path = f"/api/v1/chat/requests/{request_item['request_id']}/decision"
        self_decision_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "POST", self_decision_path
        )
        self_decision = client.post(self_decision_path, headers=self_decision_headers, json={"accept": True})
        assert self_decision.status_code == 403
        owner_initiation = client.post(
            "/api/v1/owner/chat/requests",
            headers={"Authorization": f"Bearer {owner_token}"},
            json={"grant_id": grant_id, "initial_message": "Owner cannot initiate."},
        )
        assert owner_initiation.status_code == 403

        owner_decision_path = f"/api/v1/owner/chat/requests/{request_item['request_id']}/decision"
        owner_decision = client.post(
            owner_decision_path,
            headers={"Authorization": f"Bearer {owner_token}"},
            json={"accept": True},
        )
        assert owner_decision.status_code == 200, owner_decision.text
        assert owner_decision.json()["status"] == "accepted"

        list_path = "/api/v1/chat/requests"
        list_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "GET", list_path
        )
        listed = client.get(list_path, headers=list_headers)
        assert listed.status_code == 200
        assert listed.json()[0]["status"] == "accepted"

        messages_path = f"/api/v1/chat/conversations/{request_item['conversation_id']}/messages"
        messages_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "GET", messages_path
        )
        messages = client.get(messages_path, headers=messages_headers)
        assert messages.status_code == 200
        assert messages.json()[0]["sender_role"] == "recipient"
        assert messages.json()[0]["body"] == "Hello, I would like to chat."
        assert messages.json()[0]["moderation_status"] == "approved"

        report_path = f"/api/v1/chat/conversations/{request_item['conversation_id']}/report"
        report_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "POST", report_path
        )
        reported = client.post(report_path, headers=report_headers, json={"reason": "Please review this conversation."})
        assert reported.status_code == 200
        owner_notifications = client.get(
            "/api/v1/owner/notifications",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert owner_notifications.status_code == 200
        assert any(item["notification_type"] == "CHAT_REPORT" for item in owner_notifications.json())

        block_path = f"/api/v1/chat/conversations/{request_item['conversation_id']}/block"
        block_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "POST", block_path
        )
        blocked = client.post(block_path, headers=block_headers)
        assert blocked.status_code == 200
        owner_block_path = f"/api/v1/owner/chat/conversations/{request_item['conversation_id']}/block"
        owner_blocked = client.post(
            owner_block_path,
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert owner_blocked.status_code == 200

        owner_unblock_path = f"/api/v1/owner/chat/conversations/{request_item['conversation_id']}/unblock"
        reopened = client.post(
            owner_unblock_path,
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert reopened.status_code == 200

        recipient_notifications_path = "/api/v1/recipient/notifications"
        recipient_notifications_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "GET", recipient_notifications_path
        )
        recipient_notifications = client.get(
            recipient_notifications_path,
            headers=recipient_notifications_headers,
        )
        assert recipient_notifications.status_code == 200
        reopened_notification = next(
            item for item in recipient_notifications.json()
            if item["notification_type"] == "CHAT_REOPENED"
        )
        read_path = f"/api/v1/recipient/notifications/{reopened_notification['notification_id']}/read"
        read_headers = _sign_pop_headers(
            private_key, activation["device_id"], activation["access_token"], "POST", read_path
        )
        read = client.post(read_path, headers=read_headers)
        assert read.status_code == 200


def test_capture_policy_warning_temporary_ban_permanent_ban_and_owner_reset():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, spki = _generate_ec_keypair()
        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": spki,
                "key_security_level": "UNKNOWN",
                "device_label": "Capture Policy Test",
            },
        )
        assert activated.status_code == 200, activated.text
        device_id = activated.json()["device_id"]
        access_token = activated.json()["access_token"]
        with SessionLocal() as db:
            binding = db.get(DeviceBinding, device_id)
            grant_id = binding.grant_id
            fingerprint = binding.key_fingerprint

        event_path = "/api/v1/security/capture-event"

        def report():
            headers = _sign_pop_headers(
                private_key, device_id, access_token, "POST", event_path
            )
            return client.post(event_path, headers=headers)

        first = report()
        assert first.status_code == 200, first.text
        assert first.json()["status"] == "warning"
        assert first.json()["capture_count"] == 1

        second = report()
        assert second.status_code == 200, second.text
        assert second.json()["status"] == "temporary_ban"
        assert second.json()["capture_count"] == 2

        document_path = f"/api/v1/documents/{document_id}"
        blocked_headers = _sign_pop_headers(
            private_key, device_id, access_token, "GET", document_path
        )
        blocked = client.get(document_path, headers=blocked_headers)
        assert blocked.status_code == 403
        assert blocked.json()["detail"]["code"] == "CAPTURE_TEMPORARY_BAN"

        with SessionLocal() as db:
            state = db.scalar(
                select(CapturePolicyState).where(CapturePolicyState.key_fingerprint == fingerprint)
            )
            assert state is not None
            state.temporary_banned_until = datetime.now(timezone.utc) - timedelta(seconds=1)
            db.commit()

        third = report()
        assert third.status_code == 200, third.text
        assert third.json()["status"] == "permanent_ban"
        assert third.json()["permanently_banned"] is True
        with SessionLocal() as db:
            event_types = set(db.scalars(
                select(AccessEvent.event_type).where(AccessEvent.document_id == document_id)
            ).all())
        assert {
            "capture_policy_warning",
            "capture_policy_temporary_ban",
            "capture_policy_permanent_ban",
        } <= event_types

        permanent_headers = _sign_pop_headers(
            private_key, device_id, access_token, "GET", document_path
        )
        permanently_blocked = client.get(document_path, headers=permanent_headers)
        assert permanently_blocked.status_code == 403
        assert permanently_blocked.json()["detail"]["code"] == "DEVICE_POLICY_BANNED"

        reset = client.post(
            f"/api/v1/owner/grants/{grant_id}/capture-ban/reset",
            headers={"Authorization": f"Bearer {owner_token}"},
        )
        assert reset.status_code == 200, reset.text
        with SessionLocal() as db:
            assert db.scalar(
                select(AccessEvent.id).where(
                    AccessEvent.document_id == document_id,
                    AccessEvent.event_type == "capture_policy_ban_reset",
                )
            ) is not None
        with SessionLocal() as db:
            state = db.scalar(
                select(CapturePolicyState).where(CapturePolicyState.key_fingerprint == fingerprint)
            )
            assert state.capture_count == 0
            assert state.temporary_banned_until is None
            assert state.permanently_banned is False

        allowed_headers = _sign_pop_headers(
            private_key, device_id, access_token, "GET", document_path
        )
        allowed = client.get(document_path, headers=allowed_headers)
        assert allowed.status_code == 200, allowed.text

def test_chat_read_receipts_require_mark_read_and_signed_query_is_canonicalized():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()
        activated = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_security_level": "UNKNOWN",
                "device_label": "Read Receipt Test",
            },
        )
        assert activated.status_code == 200, activated.text
        activation = activated.json()
        device_id = activation["device_id"]
        access_token = activation["access_token"]
        with SessionLocal() as db:
            grant_id = db.get(DeviceBinding, device_id).grant_id

        request_path = "/api/v1/chat/requests"
        request_headers = _sign_pop_headers(
            private_key, device_id, access_token, "POST", request_path
        )
        created = client.post(
            request_path,
            headers=request_headers,
            json={"grant_id": grant_id, "initial_message": "Read receipt test"},
        )
        assert created.status_code == 201, created.text
        request_item = created.json()
        conversation_id = request_item["conversation_id"]
        decision = client.post(
            f"/api/v1/owner/chat/requests/{request_item['request_id']}/decision",
            headers={"Authorization": f"Bearer {owner_token}"},
            json={"accept": True},
        )
        assert decision.status_code == 200, decision.text

        # The Owner's inbox refresh must not mark approved recipient messages read.
        with SessionLocal() as db:
            opening = db.scalar(
                select(ChatMessage).where(
                    ChatMessage.conversation_id == conversation_id,
                    ChatMessage.sender_role == "recipient",
                    ChatMessage.moderation_status == "approved",
                )
            )
            assert opening is not None
            opening_id = opening.id
            opening.read_at = None
            db.commit()
        owner_messages_path = f"/api/v1/owner/chat/grants/{grant_id}/messages"
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        owner_unread = client.get(owner_messages_path, params={"mark_read": "false"}, headers=owner_headers)
        assert owner_unread.status_code == 200, owner_unread.text
        with SessionLocal() as db:
            assert db.get(ChatMessage, opening_id).read_at is None
        owner_read = client.get(owner_messages_path, params={"mark_read": "true"}, headers=owner_headers)
        assert owner_read.status_code == 200, owner_read.text
        with SessionLocal() as db:
            assert db.get(ChatMessage, opening_id).read_at is not None

        # Recipient sends a pending message; Owner review queue reads are opt-in.
        recipient_send_path = f"/api/v1/chat/conversations/{conversation_id}/messages"
        recipient_send_headers = _sign_pop_headers(
            private_key, device_id, access_token, "POST", recipient_send_path
        )
        recipient_sent = client.post(
            recipient_send_path,
            headers=recipient_send_headers,
            json={"body": "Please review this message."},
        )
        assert recipient_sent.status_code == 200, recipient_sent.text
        recipient_message_id = recipient_sent.json()["message_id"]
        owner_queue_path = f"/api/v1/owner/chat/grants/{grant_id}/review-queue"
        owner_queue_unread = client.get(owner_queue_path, params={"mark_read": "false"}, headers=owner_headers)
        assert owner_queue_unread.status_code == 200, owner_queue_unread.text
        with SessionLocal() as db:
            assert db.get(ChatMessage, recipient_message_id).read_at is None
        owner_queue_read = client.get(owner_queue_path, params={"mark_read": "true"}, headers=owner_headers)
        assert owner_queue_read.status_code == 200, owner_queue_read.text
        with SessionLocal() as db:
            assert db.get(ChatMessage, recipient_message_id).read_at is not None

        # Owner sends a pending message; query parameters are included in the
        # device PoP signature and must be canonicalized identically server-side.
        owner_send_path = f"/api/v1/owner/chat/conversations/{conversation_id}/messages"
        owner_sent = client.post(
            owner_send_path,
            headers=owner_headers,
            json={"body": "Owner message for recipient review."},
        )
        assert owner_sent.status_code == 200, owner_sent.text
        owner_message_id = owner_sent.json()["message_id"]
        recipient_queue_path = f"/api/v1/chat/conversations/{conversation_id}/review-queue"
        for mark_read in ("false", "true"):
            query_items = [("mark_read", mark_read)]
            signed_headers = _sign_pop_headers(
                private_key,
                device_id,
                access_token,
                "GET",
                recipient_queue_path,
                query_items=query_items,
            )
            response = client.get(
                recipient_queue_path,
                params={"mark_read": mark_read},
                headers=signed_headers,
            )
            assert response.status_code == 200, response.text
            with SessionLocal() as db:
                message = db.get(ChatMessage, owner_message_id)
                if mark_read == "false":
                    assert message.read_at is None
                else:
                    assert message.read_at is not None

        # The approved Owner message list also respects mark_read=false/true.
        with SessionLocal() as db:
            message = db.get(ChatMessage, owner_message_id)
            message.moderation_status = "approved"
            message.read_at = None
            db.commit()
        recipient_messages_path = f"/api/v1/chat/conversations/{conversation_id}/messages"
        for mark_read in ("false", "true"):
            query_items = [("mark_read", mark_read)]
            signed_headers = _sign_pop_headers(
                private_key,
                device_id,
                access_token,
                "GET",
                recipient_messages_path,
                query_items=query_items,
            )
            response = client.get(
                recipient_messages_path,
                params={"mark_read": mark_read},
                headers=signed_headers,
            )
            assert response.status_code == 200, response.text
            with SessionLocal() as db:
                message = db.get(ChatMessage, owner_message_id)
                if mark_read == "false":
                    assert message.read_at is None
                else:
                    assert message.read_at is not None

def test_signed_request_query_canonicalization_sorts_and_percent_encodes():
    assert canonicalize_query_params([
        ("b", "space value"),
        ("a", "/"),
        ("a", "1"),
    ]) == "a=%2F&a=1&b=space%20value"


def test_folder_assignment_issues_separate_codes_and_folder_delete_preserves_documents():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        folder_res = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": "Recipient course pack"},
        )
        assert folder_res.status_code == 201, folder_res.text
        folder_id = folder_res.json()["folder_id"]

        first_doc_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        second_doc_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=2)
        third_doc_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=3)
        assert len({first_doc_id, second_doc_id, third_doc_id}) == 3

        for document_id in (first_doc_id, second_doc_id, third_doc_id):
            moved = client.patch(
                f"/api/v1/owner/folders/{folder_id}/documents/{document_id}",
                headers=owner_headers,
            )
            assert moved.status_code == 200, moved.text

        assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign-recipient",
            headers=owner_headers,
            json={"recipient_label": "Folder recipient"},
        )
        assert assignment.status_code == 201, assignment.text
        payload = assignment.json()
        assert payload["assigned_pdf_count"] == 3
        assert {item["document_id"] for item in payload["pdfs"]} == {
            first_doc_id,
            second_doc_id,
            third_doc_id,
        }
        assert len({item["grant_id"] for item in payload["pdfs"]}) == 3
        assert len({item["activation_ref"] for item in payload["pdfs"]}) == 3
        assert all(item["activation_code"] for item in payload["pdfs"])

        # Each PDF has an independent grant, but the same approved device key
        # can activate both and see the assigned folder as one library group.
        private_key, public_key = _generate_ec_keypair()
        activated = []
        for item in payload["pdfs"]:
            activation = client.post(
                "/api/v1/activate",
                json={
                    "activation_code": item["activation_code"],
                    "public_key_spki_b64": public_key,
                    "key_security_level": "TEE",
                    "device_label": "Folder recipient device",
                },
            )
            assert activation.status_code == 200, activation.text
            activated.append(activation.json())

        def count_selects(path: str):
            select_count = 0

            def before_cursor_execute(conn, cursor, statement, parameters, context, executemany):
                nonlocal select_count
                if statement.lstrip().lower().startswith("select"):
                    select_count += 1

            event.listen(engine, "before_cursor_execute", before_cursor_execute)
            try:
                response = client.get(path, headers=owner_headers)
            finally:
                event.remove(engine, "before_cursor_execute", before_cursor_execute)
            return response, select_count

        owner_folders, folder_selects = count_selects("/api/v1/owner/folders")
        assert owner_folders.status_code == 200, owner_folders.text
        assert folder_selects <= 7, f"Folder inventory should use bounded queries, observed {folder_selects} SELECTs"

        owner_documents, document_selects = count_selects("/api/v1/owner/documents")
        assert owner_documents.status_code == 200, owner_documents.text
        assert document_selects <= 8, f"Owner document inventory should use bounded queries, observed {document_selects} SELECTs"

        folders_path = "/api/v1/recipient/folders"
        recipient_folders = client.get(
            folders_path,
            headers=_sign_pop_headers(
                private_key,
                activated[0]["device_id"],
                activated[0]["access_token"],
                "GET",
                folders_path,
            ),
        )
        assert recipient_folders.status_code == 200, recipient_folders.text
        recipient_payload = recipient_folders.json()
        assert len(recipient_payload) == 1
        assert recipient_payload[0]["folder_id"] == folder_id
        assert recipient_payload[0]["pdf_count"] == 3
        assert {item["document_id"] for item in recipient_payload[0]["documents"]} == {
            first_doc_id,
            second_doc_id,
            third_doc_id,
        }
        # The folder inventory must expose each grant's exact device-bound
        # activation reference, not a document-level or recipient-level alias.
        returned_refs = {
            item["document_id"]: item["activation_ref"]
            for item in recipient_payload[0]["documents"]
        }
        expected_refs = {
            activation["document"]["document_id"]: activation["activation_ref"]
            for activation in activated
        }
        assert returned_refs == expected_refs

        deleted = client.delete(
            f"/api/v1/owner/folders/{folder_id}",
            headers=owner_headers,
        )
        assert deleted.status_code == 200, deleted.text
        assert deleted.json()["unassigned_document_count"] == 3

        documents = client.get("/api/v1/owner/documents", headers=owner_headers)
        assert documents.status_code == 200, documents.text
        assert {item["document_id"] for item in documents.json()} >= {
            first_doc_id,
            second_doc_id,
            third_doc_id,
        }
        folders = client.get("/api/v1/owner/folders", headers=owner_headers)
        assert folders.status_code == 200, folders.text
        assert all(item["folder_id"] != folder_id for item in folders.json())



def test_folder_assignment_rolls_back_every_grant_when_code_issue_fails(monkeypatch):
    with TestClient(app, raise_server_exceptions=False) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        folder = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": "Atomic assignment test"},
        )
        assert folder.status_code == 201, folder.text
        folder_id = folder.json()["folder_id"]

        first_doc_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        second_doc_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=2)
        for document_id in (first_doc_id, second_doc_id):
            moved = client.patch(
                f"/api/v1/owner/folders/{folder_id}/documents/{document_id}",
                headers=owner_headers,
            )
            assert moved.status_code == 200, moved.text

        before = client.get("/api/v1/owner/documents", headers=owner_headers)
        assert before.status_code == 200, before.text
        before_counts = {
            item["document_id"]: len(item["grants"])
            for item in before.json()
            if item["document_id"] in {first_doc_id, second_doc_id}
        }

        original = main_module._create_activation_code
        calls = 0

        def fail_on_second_code(db, doc, grant, settings, *, commit=True):
            nonlocal calls
            calls += 1
            if calls == 2:
                raise RuntimeError("simulated code generation failure")
            return original(db, doc, grant, settings, commit=commit)

        monkeypatch.setattr(main_module, "_create_activation_code", fail_on_second_code)
        assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign-recipient",
            headers=owner_headers,
            json={"recipient_label": "Atomic recipient"},
        )
        assert assignment.status_code == 500
        assert calls == 2

        after = client.get("/api/v1/owner/documents", headers=owner_headers)
        assert after.status_code == 200, after.text
        after_counts = {
            item["document_id"]: len(item["grants"])
            for item in after.json()
            if item["document_id"] in {first_doc_id, second_doc_id}
        }
        assert after_counts == before_counts


def test_folder_assignment_rejects_empty_folder_and_disabled_pdf():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        folder = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": "Folder validation cases"},
        )
        assert folder.status_code == 201, folder.text
        folder_id = folder.json()["folder_id"]

        empty_assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign-recipient",
            headers=owner_headers,
            json={"recipient_label": "Recipient"},
        )
        assert empty_assignment.status_code == 409
        assert empty_assignment.json()["detail"]["code"] == "FOLDER_EMPTY"

        document_id, _, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        moved = client.patch(
            f"/api/v1/owner/folders/{folder_id}/documents/{document_id}",
            headers=owner_headers,
        )
        assert moved.status_code == 200, moved.text
        disabled = client.patch(
            f"/api/v1/owner/documents/{document_id}",
            headers=owner_headers,
            json={"is_enabled": False},
        )
        assert disabled.status_code == 200, disabled.text

        disabled_assignment = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign-recipient",
            headers=owner_headers,
            json={"recipient_label": "Recipient"},
        )
        assert disabled_assignment.status_code == 409
        assert disabled_assignment.json()["detail"]["code"] == "FOLDER_HAS_DISABLED_PDF"


def test_owner_rejection_blocks_repeat_access_renewal_request():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()
        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_security_level": "TEE",
                "device_label": "Renewal rejection test",
            },
        )
        assert activation.status_code == 200, activation.text
        device_id = activation.json()["device_id"]

        with SessionLocal() as db:
            device = db.get(DeviceBinding, device_id)
            assert device is not None
            device.access_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
            db.commit()

        def request_renewal():
            challenge = client.post(
                "/api/v1/auth/challenge",
                json={"device_id": device_id, "document_id": document_id},
            )
            assert challenge.status_code == 200, challenge.text
            data = challenge.json()
            timestamp = datetime.now(timezone.utc).isoformat()
            payload = build_challenge_signing_payload(
                data["nonce_b64"], device_id, document_id, timestamp
            )
            signature = base64.b64encode(
                private_key.sign(payload, ec.ECDSA(hashes.SHA256()))
            ).decode("ascii")
            return client.post(
                "/api/v1/auth/token",
                json={
                    "device_id": device_id,
                    "document_id": document_id,
                    "nonce_id": data["nonce_id"],
                    "timestamp_iso": timestamp,
                    "signature_b64": signature,
                },
            )

        first_request = request_renewal()
        assert first_request.status_code == 403
        assert first_request.json()["detail"]["code"] == "RENEWAL_REQUESTED"
        pending = client.get("/api/v1/owner/renewal-requests", headers=owner_headers)
        assert pending.status_code == 200, pending.text
        assert len(pending.json()) == 1
        request_id = pending.json()[0]["request_id"]

        rejected = client.post(
            f"/api/v1/owner/renewal-requests/{request_id}/decision",
            headers=owner_headers,
            json={"approve": False},
        )
        assert rejected.status_code == 200, rejected.text
        assert rejected.json()["status"] == "REJECTED"

        repeated = request_renewal()
        assert repeated.status_code == 403
        assert repeated.json()["detail"]["code"] == "RENEWAL_REJECTED"


def test_owner_rejects_chat_request_and_recipient_cannot_send_before_acceptance():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        document_id, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()
        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_security_level": "UNKNOWN",
                "device_label": "Rejected chat request test",
            },
        )
        assert activation.status_code == 200, activation.text
        device_id = activation.json()["device_id"]
        access_token = activation.json()["access_token"]
        with SessionLocal() as db:
            grant_id = db.get(DeviceBinding, device_id).grant_id

        request_path = "/api/v1/chat/requests"
        request_headers = _sign_pop_headers(
            private_key, device_id, access_token, "POST", request_path
        )
        created = client.post(
            request_path,
            headers=request_headers,
            json={"grant_id": grant_id, "initial_message": "Please enable a conversation."},
        )
        assert created.status_code == 201, created.text
        request_item = created.json()
        owner_pending = client.get(
            f"/api/v1/owner/chat/grants/{grant_id}/requests",
            headers=owner_headers,
        )
        assert owner_pending.status_code == 200, owner_pending.text
        assert any(item["request_id"] == request_item["request_id"] for item in owner_pending.json())

        decision_path = f"/api/v1/owner/chat/requests/{request_item['request_id']}/decision"
        rejected = client.post(
            decision_path,
            headers=owner_headers,
            json={"accept": False},
        )
        assert rejected.status_code == 200, rejected.text
        assert rejected.json()["status"] == "rejected"

        duplicate_decision = client.post(
            decision_path,
            headers=owner_headers,
            json={"accept": True},
        )
        assert duplicate_decision.status_code == 409
        assert duplicate_decision.json()["detail"]["code"] == "CHAT_REQUEST_ALREADY_DECIDED"

        recipient_list_headers = _sign_pop_headers(
            private_key, device_id, access_token, "GET", request_path
        )
        listed = client.get(request_path, headers=recipient_list_headers)
        assert listed.status_code == 200, listed.text
        assert next(
            item for item in listed.json()
            if item["request_id"] == request_item["request_id"]
        )["status"] == "rejected"

        message_path = f"/api/v1/chat/conversations/{request_item['conversation_id']}/messages"
        message_headers = _sign_pop_headers(
            private_key, device_id, access_token, "POST", message_path
        )
        denied_message = client.post(
            message_path,
            headers=message_headers,
            json={"body": "This must not be sent before approval."},
        )
        assert denied_message.status_code == 403
        assert denied_message.json()["detail"]["code"] == "CHAT_NOT_ACCEPTED"


def test_chat_review_queues_approve_and_reject_messages_for_the_correct_participant():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        _, activation_code, _, _ = _upload_and_issue_code(client, owner_token, pages=1)
        private_key, public_key = _generate_ec_keypair()
        activation = client.post(
            "/api/v1/activate",
            json={
                "activation_code": activation_code,
                "public_key_spki_b64": public_key,
                "key_security_level": "UNKNOWN",
                "device_label": "Chat moderation review test",
            },
        )
        assert activation.status_code == 200, activation.text
        device_id = activation.json()["device_id"]
        access_token = activation.json()["access_token"]
        with SessionLocal() as db:
            grant_id = db.get(DeviceBinding, device_id).grant_id

        request_path = "/api/v1/chat/requests"
        request_headers = _sign_pop_headers(
            private_key, device_id, access_token, "POST", request_path
        )
        request = client.post(
            request_path,
            headers=request_headers,
            json={"grant_id": grant_id, "initial_message": "Please start a private conversation."},
        )
        assert request.status_code == 201, request.text
        request_item = request.json()
        accepted = client.post(
            f"/api/v1/owner/chat/requests/{request_item['request_id']}/decision",
            headers=owner_headers,
            json={"accept": True},
        )
        assert accepted.status_code == 200, accepted.text
        conversation_id = request_item["conversation_id"]

        owner_send_path = f"/api/v1/owner/chat/conversations/{conversation_id}/messages"
        owner_sent = client.post(
            owner_send_path,
            headers=owner_headers,
            json={"body": "Please approve this Owner message."},
        )
        assert owner_sent.status_code == 200, owner_sent.text
        owner_message_id = owner_sent.json()["message_id"]
        recipient_queue_path = f"/api/v1/chat/conversations/{conversation_id}/review-queue"
        recipient_queue_headers = _sign_pop_headers(
            private_key, device_id, access_token, "GET", recipient_queue_path
        )
        recipient_queue = client.get(
            recipient_queue_path,
            headers=recipient_queue_headers,
        )
        assert recipient_queue.status_code == 200, recipient_queue.text
        assert any(item["message_id"] == owner_message_id for item in recipient_queue.json())
        with SessionLocal() as db:
            assert db.get(ChatMessage, owner_message_id).moderation_status == "pending_review"

        recipient_review_path = f"/api/v1/chat/messages/{owner_message_id}/review"
        recipient_review_headers = _sign_pop_headers(
            private_key, device_id, access_token, "POST", recipient_review_path
        )
        approved = client.post(
            recipient_review_path,
            headers=recipient_review_headers,
            json={"approve": True},
        )
        assert approved.status_code == 200, approved.text
        assert approved.json()["moderation_status"] == "approved"

        recipient_send_path = f"/api/v1/chat/conversations/{conversation_id}/messages"
        recipient_send_headers = _sign_pop_headers(
            private_key, device_id, access_token, "POST", recipient_send_path
        )
        recipient_sent = client.post(
            recipient_send_path,
            headers=recipient_send_headers,
            json={"body": "Please review this Recipient message."},
        )
        assert recipient_sent.status_code == 200, recipient_sent.text
        recipient_message_id = recipient_sent.json()["message_id"]
        owner_queue_path = f"/api/v1/owner/chat/grants/{grant_id}/review-queue"
        owner_queue = client.get(owner_queue_path, headers=owner_headers)
        assert owner_queue.status_code == 200, owner_queue.text
        assert any(item["message_id"] == recipient_message_id for item in owner_queue.json())

        owner_review_path = f"/api/v1/owner/chat/messages/{recipient_message_id}/review"
        rejected = client.post(
            owner_review_path,
            headers=owner_headers,
            json={"approve": False},
        )
        assert rejected.status_code == 200, rejected.text
        assert rejected.json()["moderation_status"] == "rejected"

        duplicate_review = client.post(
            owner_review_path,
            headers=owner_headers,
            json={"approve": True},
        )
        assert duplicate_review.status_code == 409
        assert duplicate_review.json()["detail"]["code"] == "MESSAGE_NOT_REVIEWABLE"


def test_owner_folder_create_and_rename_trim_names_and_reject_duplicates():
    with TestClient(app) as client:
        owner_token = _owner_login(client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}

        created = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": "  Semester PDFs  "},
        )
        assert created.status_code == 201, created.text
        folder_id = created.json()["folder_id"]
        assert created.json()["name"] == "Semester PDFs"

        renamed = client.patch(
            f"/api/v1/owner/folders/{folder_id}",
            headers=owner_headers,
            json={"name": "  Course PDFs  "},
        )
        assert renamed.status_code == 200, renamed.text
        assert renamed.json()["name"] == "Course PDFs"

        duplicate = client.post(
            "/api/v1/owner/folders",
            headers=owner_headers,
            json={"name": "Course PDFs"},
        )
        assert duplicate.status_code == 409, duplicate.text
        assert duplicate.json()["detail"]["code"] == "FOLDER_NAME_EXISTS"

        blank_rename = client.patch(
            f"/api/v1/owner/folders/{folder_id}",
            headers=owner_headers,
            json={"name": "   "},
        )
        assert blank_rename.status_code == 400, blank_rename.text
        assert blank_rename.json()["detail"]["code"] == "INVALID_FOLDER_NAME"

        folders = client.get("/api/v1/owner/folders", headers=owner_headers)
        assert folders.status_code == 200, folders.text
        names = {item["name"] for item in folders.json()}
        assert "Course PDFs" in names
        assert "Semester PDFs" not in names
