import asyncio
from datetime import datetime, timedelta, timezone
from types import SimpleNamespace

from cryptography.exceptions import InvalidTag
import pytest

from app.pdf_preparation import (
    decrypt_prepared_page,
    encrypt_prepared_page,
    prepared_page_blob_key,
    _render_page_with_retry,
    _PAGE_RENDER_RETRY_DELAYS,
    _device_access_expired,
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


def test_preparation_worker_treats_expired_and_naive_access_expiry_as_inactive():
    now = datetime(2026, 12, 2, 12, 0, tzinfo=timezone.utc)
    assert not _device_access_expired(
        SimpleNamespace(access_expires_at=now + timedelta(minutes=1)),
        now,
    )
    assert _device_access_expired(
        SimpleNamespace(access_expires_at=now - timedelta(seconds=1)),
        now,
    )
    # SQLite may return a naive UTC timestamp while PostgreSQL returns aware UTC.
    assert not _device_access_expired(
        SimpleNamespace(access_expires_at=(now + timedelta(minutes=1)).replace(tzinfo=None)),
        now,
    )
    assert _device_access_expired(SimpleNamespace(access_expires_at=None), now)


@pytest.mark.asyncio
async def test_page_renderer_retries_failed_page_without_restarting_document(monkeypatch):
    attempts = 0
    async def flaky_renderer(**kwargs):
        nonlocal attempts
        attempts += 1
        if attempts < 3:
            raise RuntimeError("temporary renderer failure")
        assert kwargs["page_number"] == 7
        return b"rendered-page"

    monkeypatch.setattr("app.pdf_preparation.render_watermarked_page_png", flaky_renderer)
    monkeypatch.setattr("app.pdf_preparation._PAGE_RENDER_RETRY_DELAYS", (0, 0))
    result = await _render_page_with_retry(page_number=7)
    assert result == b"rendered-page"
    assert attempts == 3


@pytest.mark.asyncio
async def test_page_renderer_stops_after_bounded_retry_budget(monkeypatch):
    attempts = 0
    async def failing_renderer(**kwargs):
        nonlocal attempts
        attempts += 1
        raise RuntimeError("permanent page error")

    monkeypatch.setattr("app.pdf_preparation.render_watermarked_page_png", failing_renderer)
    monkeypatch.setattr("app.pdf_preparation._PAGE_RENDER_RETRY_DELAYS", (0, 0))
    with pytest.raises(RuntimeError, match="permanent page error"):
        await _render_page_with_retry(page_number=9)
    assert attempts == 3


@pytest.mark.asyncio
async def test_page_renderer_propagates_cancellation_without_retry(monkeypatch):
    attempts = 0
    async def cancelled_renderer(**kwargs):
        nonlocal attempts
        attempts += 1
        raise asyncio.CancelledError()

    monkeypatch.setattr("app.pdf_preparation.render_watermarked_page_png", cancelled_renderer)
    monkeypatch.setattr("app.pdf_preparation._PAGE_RENDER_RETRY_DELAYS", (0, 0))
    with pytest.raises(asyncio.CancelledError):
        await _render_page_with_retry(page_number=2)
    assert attempts == 1
