import asyncio
import json
import threading
import time
from collections import OrderedDict
import os
from pathlib import Path
import sys

from fastapi import HTTPException, status

from app.config import Settings


_WORKER_SEMAPHORES: dict[int, asyncio.Semaphore] = {}
_PAGE_CACHE_MAX_BYTES = 32 * 1024 * 1024
_PAGE_CACHE_TTL_SECONDS = 15 * 60
_PAGE_CACHE: OrderedDict[tuple[str, int, str, str, int, int], tuple[float, bytes]] = OrderedDict()
_PAGE_CACHE_BYTES = 0
_PAGE_CACHE_LOCK = threading.RLock()
_PDF_CACHE_MAX_BYTES = 16 * 1024 * 1024
_PDF_CACHE_TTL_SECONDS = 10 * 60
_PDF_CACHE: OrderedDict[str, tuple[float, bytes]] = OrderedDict()
_PDF_CACHE_BYTES = 0


def get_cached_decrypted_pdf(document_id: str) -> bytes | None:
    """Return a short-lived server-memory copy of a decrypted PDF, if present."""
    global _PDF_CACHE_BYTES
    now = time.monotonic()
    with _PAGE_CACHE_LOCK:
        for stale_id, (expires_at, payload) in list(_PDF_CACHE.items()):
            if expires_at <= now:
                _PDF_CACHE.pop(stale_id, None)
                _PDF_CACHE_BYTES -= len(payload)
        entry = _PDF_CACHE.get(document_id)
        if entry is None:
            return None
        expires_at, payload = entry
        if expires_at <= now:
            _PDF_CACHE.pop(document_id, None)
            _PDF_CACHE_BYTES -= len(payload)
            return None
        _PDF_CACHE.move_to_end(document_id)
        return payload


def _cache_decrypted_pdf(document_id: str, pdf_bytes: bytes) -> None:
    """Cache only PDFs that fit the strict aggregate memory budget."""
    global _PDF_CACHE_BYTES
    if not pdf_bytes or len(pdf_bytes) > _PDF_CACHE_MAX_BYTES:
        return
    with _PAGE_CACHE_LOCK:
        previous = _PDF_CACHE.pop(document_id, None)
        if previous is not None:
            _PDF_CACHE_BYTES -= len(previous[1])
        _PDF_CACHE[document_id] = (time.monotonic() + _PDF_CACHE_TTL_SECONDS, pdf_bytes)
        _PDF_CACHE_BYTES += len(pdf_bytes)
        while _PDF_CACHE_BYTES > _PDF_CACHE_MAX_BYTES and _PDF_CACHE:
            _, (_, oldest_payload) = _PDF_CACHE.popitem(last=False)
            _PDF_CACHE_BYTES -= len(oldest_payload)


def purge_cached_decrypted_pdf(document_id: str) -> None:
    global _PDF_CACHE_BYTES
    with _PAGE_CACHE_LOCK:
        entry = _PDF_CACHE.pop(document_id, None)
        if entry is not None:
            _PDF_CACHE_BYTES -= len(entry[1])


def _page_cache_key(
    cache_key: str,
    page_number: int,
    recipient_label: str,
    activation_ref: str,
    settings: Settings,
) -> tuple[str, int, str, str, int, int]:
    return (
        cache_key,
        page_number,
        recipient_label,
        activation_ref,
        settings.RENDER_DPI,
        settings.RENDER_MAX_DIMENSION_PX,
    )


def get_cached_watermarked_page_png(
    cache_key: str,
    page_number: int,
    recipient_label: str,
    activation_ref: str,
    settings: Settings,
) -> bytes | None:
    global _PAGE_CACHE_BYTES
    key = _page_cache_key(cache_key, page_number, recipient_label, activation_ref, settings)
    now = time.monotonic()
    with _PAGE_CACHE_LOCK:
        for stale_key, (expires_at, payload) in list(_PAGE_CACHE.items()):
            if expires_at <= now:
                _PAGE_CACHE.pop(stale_key, None)
                _PAGE_CACHE_BYTES -= len(payload)
        entry = _PAGE_CACHE.get(key)
        if entry is None:
            return None
        expires_at, payload = entry
        if expires_at <= now:
            _PAGE_CACHE.pop(key, None)
            _PAGE_CACHE_BYTES -= len(payload)
            return None
        _PAGE_CACHE.move_to_end(key)
        return payload


def _cache_watermarked_page_png(
    key: tuple[str, int, str, str, int, int],
    payload: bytes,
) -> None:
    global _PAGE_CACHE_BYTES
    if not payload or len(payload) > _PAGE_CACHE_MAX_BYTES:
        return
    with _PAGE_CACHE_LOCK:
        previous = _PAGE_CACHE.pop(key, None)
        if previous is not None:
            _PAGE_CACHE_BYTES -= len(previous[1])
        _PAGE_CACHE[key] = (time.monotonic() + _PAGE_CACHE_TTL_SECONDS, payload)
        _PAGE_CACHE_BYTES += len(payload)
        while _PAGE_CACHE_BYTES > _PAGE_CACHE_MAX_BYTES and _PAGE_CACHE:
            _, (_, oldest_payload) = _PAGE_CACHE.popitem(last=False)
            _PAGE_CACHE_BYTES -= len(oldest_payload)


def cache_watermarked_page_png(
    cache_key: str,
    page_number: int,
    recipient_label: str,
    activation_ref: str,
    settings: Settings,
    payload: bytes,
) -> None:
    """Cache one watermarked page under its exact grant/device identity."""
    _cache_watermarked_page_png(
        _page_cache_key(cache_key, page_number, recipient_label, activation_ref, settings),
        payload,
    )


def purge_watermarked_page_cache(cache_key: str) -> None:
    global _PAGE_CACHE_BYTES
    with _PAGE_CACHE_LOCK:
        for key in list(_PAGE_CACHE.keys()):
            if key[0] == cache_key or key[0].startswith(f"{cache_key}:"):
                _, payload = _PAGE_CACHE.pop(key)
                _PAGE_CACHE_BYTES -= len(payload)

def purge_document_page_cache(document_id: str) -> None:
    global _PAGE_CACHE_BYTES
    purge_cached_decrypted_pdf(document_id)
    prefix = f"{document_id}:"
    with _PAGE_CACHE_LOCK:
        for key in list(_PAGE_CACHE.keys()):
            if key[0].startswith(prefix):
                _, payload = _PAGE_CACHE.pop(key)
                _PAGE_CACHE_BYTES -= len(payload)

_BACKEND_ROOT = str(Path(__file__).resolve().parent.parent)


def _get_semaphore(limit: int) -> asyncio.Semaphore:
    sem = _WORKER_SEMAPHORES.get(limit)
    if sem is None:
        sem = asyncio.Semaphore(limit)
        _WORKER_SEMAPHORES[limit] = sem
    return sem


def _sanitized_worker_env() -> dict[str, str]:
    env = {
        "PYTHONNOUSERSITE": "1",
        "PYTHONDONTWRITEBYTECODE": "1",
        "PYTHONPATH": _BACKEND_ROOT,
    }
    if "LD_LIBRARY_PATH" in os.environ:
        env["LD_LIBRARY_PATH"] = os.environ["LD_LIBRARY_PATH"]
    if "PATH" in os.environ:
        env["PATH"] = os.environ["PATH"]
    return env


async def _run_worker(header: dict, pdf_bytes: bytes, settings: Settings) -> bytes:
    semaphore = _get_semaphore(max(1, settings.RENDER_MAX_CONCURRENCY))
    try:
        await asyncio.wait_for(semaphore.acquire(), timeout=5.0)
    except asyncio.TimeoutError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "RENDER_BUSY", "message": "Document renderer is busy. Please retry shortly."},
        ) from exc

    try:
        proc = await asyncio.create_subprocess_exec(
            sys.executable,
            "-m",
            "app.pdf_worker",
            stdin=asyncio.subprocess.PIPE,
            stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.PIPE,
            cwd=_BACKEND_ROOT,
            env=_sanitized_worker_env(),
            close_fds=True,
        )
        payload = (json.dumps(header) + "\n").encode("utf-8") + pdf_bytes
        try:
            stdout, stderr = await asyncio.wait_for(
                proc.communicate(input=payload),
                timeout=float(settings.RENDER_TIMEOUT_SECONDS),
            )
        except asyncio.TimeoutError as exc:
            proc.kill()
            await proc.wait()
            raise HTTPException(
                status_code=status.HTTP_504_GATEWAY_TIMEOUT,
                detail={"code": "RENDER_TIMEOUT", "message": "Document rendering timed out."},
            ) from exc

        if proc.returncode == 5:
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail={
                    "code": "PAGE_LIMIT_EXCEEDED",
                    "message": f"PDF exceeds maximum allowed page count ({settings.MAX_PDF_PAGES}).",
                },
            )
        if proc.returncode == 6:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail={"code": "PAGE_NOT_FOUND", "message": "Requested page number is out of range."},
            )
        if proc.returncode != 0 or not stdout:
            err_hint = stderr.decode("utf-8", errors="ignore").strip()
            if "maximum page limit" in err_hint:
                raise HTTPException(
                    status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                    detail={
                        "code": "PAGE_LIMIT_EXCEEDED",
                        "message": f"PDF exceeds maximum allowed page count ({settings.MAX_PDF_PAGES}).",
                    },
                )
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail={"code": "INVALID_OR_CORRUPT_PDF", "message": "PDF document could not be parsed safely."},
            )
        return stdout
    finally:
        semaphore.release()


async def inspect_pdf_page_count(pdf_bytes: bytes, settings: Settings) -> int:
    header = {
        "action": "inspect",
        "max_pages": settings.MAX_PDF_PAGES,
        "memory_mb": settings.RENDER_WORKER_MEMORY_MB,
        "cpu_seconds": settings.RENDER_WORKER_CPU_SECONDS,
    }
    raw_out = await _run_worker(header, pdf_bytes, settings)
    parsed = json.loads(raw_out.decode("utf-8"))
    return int(parsed["page_count"])


async def render_watermarked_page_png(
    pdf_bytes: bytes,
    page_number: int,
    recipient_label: str,
    activation_ref: str,
    settings: Settings,
    cache_key: str | None = None,
) -> bytes:
    if cache_key:
        cached = get_cached_watermarked_page_png(
            cache_key, page_number, recipient_label, activation_ref, settings
        )
        if cached is not None:
            return cached

    header = {
        "action": "render",
        "page_number": page_number,
        "recipient_label": recipient_label,
        "activation_ref": activation_ref,
        "dpi": settings.RENDER_DPI,
        "max_dim": settings.RENDER_MAX_DIMENSION_PX,
        "max_pages": settings.MAX_PDF_PAGES,
        "memory_mb": settings.RENDER_WORKER_MEMORY_MB,
        "cpu_seconds": settings.RENDER_WORKER_CPU_SECONDS,
    }
    # Retry only transient renderer-capacity/time-out failures. Invalid or corrupt
    # PDFs (422), authorization failures, and missing pages are deterministic and
    # should return immediately rather than wasting worker capacity.
    transient_statuses = {
        status.HTTP_503_SERVICE_UNAVAILABLE,
        status.HTTP_504_GATEWAY_TIMEOUT,
    }
    retry_delays_seconds = (0.25, 0.75, 1.5)
    for attempt in range(len(retry_delays_seconds) + 1):
        try:
            png_bytes = await _run_worker(header, pdf_bytes, settings)
            break
        except OSError as exc:
            if attempt >= len(retry_delays_seconds):
                raise HTTPException(
                    status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                    detail={"code": "RENDER_WORKER_UNAVAILABLE", "message": "Document renderer could not start after automatic retries."},
                ) from exc
            await asyncio.sleep(retry_delays_seconds[attempt])
        except HTTPException as exc:
            # Only capacity and timeout failures are transient. Invalid/corrupt PDFs,
            # authorization errors, and missing pages are deterministic.
            if exc.status_code not in transient_statuses or attempt >= len(retry_delays_seconds):
                raise
            await asyncio.sleep(retry_delays_seconds[attempt])

    if cache_key:
        _cache_watermarked_page_png(
            _page_cache_key(cache_key, page_number, recipient_label, activation_ref, settings),
            png_bytes,
        )
    return png_bytes
