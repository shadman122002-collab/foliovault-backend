from cryptography.exceptions import InvalidTag
import pytest

from app.pdf_preparation import (
    decrypt_prepared_page,
    encrypt_prepared_page,
    prepared_page_blob_key,
)


class _TestSettings:
    master_key_bytes = b"\x11" * 32


def test_prepared_page_envelope_is_authenticated_to_grant_device_and_page():
    settings = _TestSettings()
    png = b"\x89PNG\r\nprotected-test-page"
    encrypted = encrypt_prepared_page(
        png_bytes=png,
        settings=settings,
        document_id="document-123",
        grant_id="grant-456",
        device_id="device-789",
        activation_ref="ACTREF123",
        page_number=3,
    )

    assert encrypted != png
    assert decrypt_prepared_page(
        payload=encrypted,
        settings=settings,
        document_id="document-123",
        grant_id="grant-456",
        device_id="device-789",
        activation_ref="ACTREF123",
        page_number=3,
    ) == png

    with pytest.raises(InvalidTag):
        decrypt_prepared_page(
            payload=encrypted,
            settings=settings,
            document_id="document-123",
            grant_id="grant-456",
            device_id="different-device",
            activation_ref="ACTREF123",
            page_number=3,
        )


def test_prepared_page_object_key_is_scoped_to_document_grant_device_and_page():
    key = prepared_page_blob_key("doc", "grant", "device", 12)
    assert key == "prepared_pages/doc/grant/device/page-12.bin"
    assert "documents/" not in key
