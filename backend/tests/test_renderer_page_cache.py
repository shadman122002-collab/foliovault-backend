from types import SimpleNamespace
from uuid import uuid4

from app.renderer import (
    _cache_watermarked_page_png,
    _page_cache_key,
    get_cached_watermarked_page_png,
    purge_document_page_cache,
    purge_watermarked_page_cache,
)


def _settings():
    return SimpleNamespace(RENDER_DPI=150, RENDER_MAX_DIMENSION_PX=3508)


def test_watermarked_page_cache_is_grant_scoped_and_purgeable():
    document_id = f"cache-test-{uuid4().hex}"
    grant_a_key = f"{document_id}:grant-a"
    grant_a_device_one = f"{grant_a_key}:device-one"
    grant_a_device_two = f"{grant_a_key}:device-two"
    grant_b_key = f"{document_id}:grant-b"
    settings = _settings()

    key_a1 = _page_cache_key(grant_a_device_one, 1, "Recipient A", "REF-A1", settings)
    key_a2 = _page_cache_key(grant_a_device_two, 1, "Recipient A", "REF-A2", settings)
    key_b = _page_cache_key(grant_b_key, 1, "Recipient B", "REF-B", settings)
    _cache_watermarked_page_png(key_a1, b"watermarked-page-a1")
    _cache_watermarked_page_png(key_a2, b"watermarked-page-a2")
    _cache_watermarked_page_png(key_b, b"watermarked-page-b")

    assert get_cached_watermarked_page_png(
        grant_a_device_one, 1, "Recipient A", "REF-A1", settings
    ) == b"watermarked-page-a1"
    assert get_cached_watermarked_page_png(
        grant_a_device_two, 1, "Recipient A", "REF-A2", settings
    ) == b"watermarked-page-a2"
    assert get_cached_watermarked_page_png(
        grant_b_key, 1, "Recipient B", "REF-B", settings
    ) == b"watermarked-page-b"

    # Revoking a grant purges all device-specific descendants, not other grants.
    purge_watermarked_page_cache(grant_a_key)
    assert get_cached_watermarked_page_png(
        grant_a_device_one, 1, "Recipient A", "REF-A1", settings
    ) is None
    assert get_cached_watermarked_page_png(
        grant_a_device_two, 1, "Recipient A", "REF-A2", settings
    ) is None
    assert get_cached_watermarked_page_png(
        grant_b_key, 1, "Recipient B", "REF-B", settings
    ) == b"watermarked-page-b"

    purge_document_page_cache(document_id)
    assert get_cached_watermarked_page_png(
        grant_b_key, 1, "Recipient B", "REF-B", settings
    ) is None


def test_decrypted_pdf_cache_is_document_scoped_and_purged_with_document():
    from app.renderer import (
        _cache_decrypted_pdf,
        get_cached_decrypted_pdf,
        purge_cached_decrypted_pdf,
    )

    doc_a = f"pdf-cache-{uuid4().hex}"
    doc_b = f"pdf-cache-{uuid4().hex}"
    _cache_decrypted_pdf(doc_a, b"decrypted-pdf-a")
    _cache_decrypted_pdf(doc_b, b"decrypted-pdf-b")

    assert get_cached_decrypted_pdf(doc_a) == b"decrypted-pdf-a"
    assert get_cached_decrypted_pdf(doc_b) == b"decrypted-pdf-b"

    purge_cached_decrypted_pdf(doc_a)
    assert get_cached_decrypted_pdf(doc_a) is None
    assert get_cached_decrypted_pdf(doc_b) == b"decrypted-pdf-b"

    purge_document_page_cache(doc_b)
    assert get_cached_decrypted_pdf(doc_b) is None


def test_decrypted_pdf_cache_rejects_payload_over_memory_budget(monkeypatch):
    import app.renderer as renderer

    document_id = f"pdf-cache-large-{uuid4().hex}"
    monkeypatch.setattr(renderer, "_PDF_CACHE_MAX_BYTES", 8)
    renderer._cache_decrypted_pdf(document_id, b"0123456789")
    assert renderer.get_cached_decrypted_pdf(document_id) is None



def test_renderer_retries_transient_worker_failures(monkeypatch):
    import pytest
    from fastapi import HTTPException, status
    import app.renderer as renderer

    settings = SimpleNamespace(
        RENDER_DPI=150,
        RENDER_MAX_DIMENSION_PX=3508,
        MAX_PDF_PAGES=100,
        RENDER_WORKER_MEMORY_MB=256,
        RENDER_WORKER_CPU_SECONDS=25,
    )
    attempts = 0
    sleeps = []

    async def fake_worker(header, pdf_bytes, worker_settings):
        nonlocal attempts
        attempts += 1
        if attempts < 3:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail={"code": "RENDER_BUSY", "message": "temporary"},
            )
        return b"prepared-png"

    async def fake_sleep(seconds):
        sleeps.append(seconds)

    monkeypatch.setattr(renderer, "_run_worker", fake_worker)
    monkeypatch.setattr(renderer, "asyncio", SimpleNamespace(sleep=fake_sleep))

    async def run():
        return await renderer.render_watermarked_page_png(
            pdf_bytes=b"test-pdf",
            page_number=1,
            recipient_label="Recipient",
            activation_ref="REF",
            settings=settings,
        )

    # The test module uses pytest's async plugin when available; keep this
    # synchronous wrapper compatible with the existing backend test suite.
    import anyio
    assert anyio.run(run) == b"prepared-png"
    assert attempts == 3
    assert sleeps == [0.25, 0.75]


def test_renderer_does_not_retry_deterministic_page_errors(monkeypatch):
    import pytest
    from fastapi import HTTPException, status
    import app.renderer as renderer

    settings = SimpleNamespace(
        RENDER_DPI=150,
        RENDER_MAX_DIMENSION_PX=3508,
        MAX_PDF_PAGES=100,
        RENDER_WORKER_MEMORY_MB=256,
        RENDER_WORKER_CPU_SECONDS=25,
    )
    attempts = 0

    async def fake_worker(header, pdf_bytes, worker_settings):
        nonlocal attempts
        attempts += 1
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail={"code": "INVALID_OR_CORRUPT_PDF", "message": "corrupt PDF"},
        )

    monkeypatch.setattr(renderer, "_run_worker", fake_worker)

    import anyio
    async def run():
        return await renderer.render_watermarked_page_png(
            pdf_bytes=b"test-pdf",
            page_number=101,
            recipient_label="Recipient",
            activation_ref="REF",
            settings=settings,
        )

    with pytest.raises(HTTPException):
        anyio.run(run)
    assert attempts == 1
