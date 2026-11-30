import base64
import os
from pathlib import Path
import sys
import uuid

from fastapi.testclient import TestClient
import pytest
from sqlalchemy import select

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app.config import get_settings  # noqa: E402
from app.database import Base, SessionLocal, engine  # noqa: E402
from app.main import app, limiter  # noqa: E402
from app.models import Document, Folder, RecipientGrant  # noqa: E402


@pytest.fixture(autouse=True)
def clean_db(tmp_path, monkeypatch):
    monkeypatch.setenv("ENV", "test")
    monkeypatch.setenv("OWNER_BOOTSTRAP_SECRET", "Folder-Test-Owner-Secret-2026!")
    monkeypatch.setenv("MASTER_ENCRYPTION_KEY", base64.b64encode(b"\x22" * 32).decode("ascii"))
    monkeypatch.setenv("ACTIVATION_HMAC_PEPPER", "folder-test-pepper")
    monkeypatch.setenv("TOKEN_SIGNING_SECRET", "folder-test-token-secret-32-chars")
    monkeypatch.setenv("LOCAL_STORAGE_DIR", str(tmp_path / "blobs"))
    monkeypatch.setenv("RATE_LIMIT_ENABLED", "false")
    get_settings.cache_clear()
    old_enabled = limiter.enabled
    limiter.enabled = False
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield
    Base.metadata.drop_all(bind=engine)
    limiter.enabled = old_enabled


def owner_headers(client: TestClient) -> dict[str, str]:
    response = client.post(
        "/api/v1/owner/auth/login",
        json={"passphrase": "Folder-Test-Owner-Secret-2026!"},
    )
    assert response.status_code == 200, response.text
    return {"Authorization": f"Bearer {response.json()['session_token']}"}


def make_document(folder_id: str | None = None) -> tuple[str, str]:
    document_id = str(uuid.uuid4())
    grant_id = str(uuid.uuid4())
    with SessionLocal() as db:
        doc = Document(
            id=document_id,
            folder_id=folder_id,
            title="Private PDF",
            recipient_label="Recipient",
            owner_note="",
            blob_key=f"documents/{document_id}.enc",
            wrapped_dek_b64="wrapped",
            dek_nonce_b64="nonce",
            pdf_nonce_b64="nonce",
            file_size_bytes=100,
            page_count=2,
            plaintext_sha256="a" * 64,
            is_enabled=True,
        )
        db.add(doc)
        db.flush()
        db.add(RecipientGrant(id=grant_id, document_id=document_id, recipient_label="Recipient"))
        db.commit()
    return document_id, grant_id


def test_owner_can_create_list_and_rename_folder():
    with TestClient(app) as client:
        headers = owner_headers(client)
        created = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Research PDFs"})
        assert created.status_code == 201, created.text
        folder_id = created.json()["folder_id"]
        assert created.json()["pdf_count"] == 0

        listed = client.get("/api/v1/owner/folders", headers=headers)
        assert listed.status_code == 200
        assert listed.json()[0]["name"] == "Research PDFs"

        renamed = client.patch(
            f"/api/v1/owner/folders/{folder_id}",
            headers=headers,
            json={"name": "Private Research"},
        )
        assert renamed.status_code == 200
        assert renamed.json()["name"] == "Private Research"

        duplicate = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Private Research"})
        assert duplicate.status_code == 409


def test_owner_can_add_existing_document_to_folder_and_inventory_maps_it():
    with TestClient(app) as client:
        headers = owner_headers(client)
        folder = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Assignments"})
        assert folder.status_code == 201
        document_id, _ = make_document()

        moved = client.patch(
            f"/api/v1/owner/folders/{folder.json()['folder_id']}/documents/{document_id}",
            headers=headers,
        )
        assert moved.status_code == 200

        inventory = client.get("/api/v1/owner/folders", headers=headers)
        assert inventory.status_code == 200
        item = inventory.json()[0]
        assert item["pdf_count"] == 1
        assert item["documents"][0]["document_id"] == document_id
        assert item["documents"][0]["grants"][0]["recipient_label"] == "Recipient"


def test_deleting_folder_preserves_pdf_and_recipient_grant():
    with TestClient(app) as client:
        headers = owner_headers(client)
        folder = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Temporary Folder"})
        assert folder.status_code == 201
        document_id, grant_id = make_document(folder.json()["folder_id"])

        deleted = client.delete(f"/api/v1/owner/folders/{folder.json()['folder_id']}", headers=headers)
        assert deleted.status_code == 200
        assert deleted.json()["unassigned_document_count"] == 1

        with SessionLocal() as db:
            doc = db.get(Document, document_id)
            grant = db.get(RecipientGrant, grant_id)
            assert doc is not None
            assert doc.folder_id is None
            assert grant is not None
            assert grant.is_revoked is False


def test_folder_assignment_issues_separate_activation_grants_for_each_pdf():
    with TestClient(app) as client:
        headers = owner_headers(client)
        folder = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Recipient Pack"})
        assert folder.status_code == 201
        folder_id = folder.json()["folder_id"]
        first_id, _ = make_document(folder_id)
        second_id, _ = make_document(folder_id)

        assigned = client.post(
            f"/api/v1/owner/folders/{folder_id}/assign-recipient",
            headers=headers,
            json={"recipient_label": "Approved Recipient"},
        )
        assert assigned.status_code == 201, assigned.text
        payload = assigned.json()
        assert payload["assigned_pdf_count"] == 2
        assert {item["document_id"] for item in payload["pdfs"]} == {first_id, second_id}
        assert all(item["activation_code"] for item in payload["pdfs"])
        assert len({item["grant_id"] for item in payload["pdfs"]}) == 2


def test_removing_pdf_from_folder_preserves_document_and_grant():
    with TestClient(app) as client:
        headers = owner_headers(client)
        folder = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Organized"})
        assert folder.status_code == 201
        document_id, grant_id = make_document(folder.json()["folder_id"])

        removed = client.delete(
            f"/api/v1/owner/folders/{folder.json()['folder_id']}/documents/{document_id}",
            headers=headers,
        )
        assert removed.status_code == 200
        with SessionLocal() as db:
            doc = db.get(Document, document_id)
            grant = db.get(RecipientGrant, grant_id)
            assert doc is not None and doc.folder_id is None
            assert grant is not None and grant.is_revoked is False


def test_recipient_folder_list_requires_device_bound_authorization():
    with TestClient(app) as client:
        response = client.get("/api/v1/recipient/folders")
        assert response.status_code in (401, 403)


def test_empty_folder_cannot_be_assigned_to_recipient():
    with TestClient(app) as client:
        headers = owner_headers(client)
        folder = client.post("/api/v1/owner/folders", headers=headers, json={"name": "Empty Pack"})
        assert folder.status_code == 201
        response = client.post(
            f"/api/v1/owner/folders/{folder.json()['folder_id']}/assign-recipient",
            headers=headers,
            json={"recipient_label": "Recipient"},
        )
        assert response.status_code == 409
        assert response.json()["detail"]["code"] == "FOLDER_EMPTY"
