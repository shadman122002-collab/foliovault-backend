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
    grant_b_key = f"{document_id}:grant-b"
    settings = _settings()

    key_a = _page_cache_key(grant_a_key, 1, "Recipient A", "REF-A", settings)
    key_b = _page_cache_key(grant_b_key, 1, "Recipient B", "REF-B", settings)
    _cache_watermarked_page_png(key_a, b"watermarked-page-a")
    _cache_watermarked_page_png(key_b, b"watermarked-page-b")

    assert get_cached_watermarked_page_png(
        grant_a_key, 1, "Recipient A", "REF-A", settings
    ) == b"watermarked-page-a"
    assert get_cached_watermarked_page_png(
        grant_b_key, 1, "Recipient B", "REF-B", settings
    ) == b"watermarked-page-b"

    purge_watermarked_page_cache(grant_a_key)
    assert get_cached_watermarked_page_png(
        grant_a_key, 1, "Recipient A", "REF-A", settings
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
