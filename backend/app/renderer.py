import asyncio
import json
import os
from pathlib import Path
import sys

from fastapi import HTTPException, status

from app.config import Settings


_WORKER_SEMAPHORES: dict[int, asyncio.Semaphore] = {}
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


async def _run_worker(header: dict, pdf_bytes: bytes | bytearray | memoryview, settings: Settings) -> bytearray:
    if len(pdf_bytes) > settings.MAX_PDF_UPLOAD_BYTES:
        raise HTTPException(
            status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
            detail={"code": "FILE_TOO_LARGE", "message": "PDF exceeds the maximum allowed upload size."},
        )
    header.setdefault("max_pdf_bytes", settings.MAX_PDF_UPLOAD_BYTES)
    semaphore = _get_semaphore(max(1, settings.RENDER_MAX_CONCURRENCY))
    try:
        await asyncio.wait_for(semaphore.acquire(), timeout=5.0)
    except asyncio.TimeoutError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "RENDER_BUSY", "message": "Document renderer is busy. Please retry shortly."},
        ) from exc

    proc = None
    payload: bytearray | None = None
    try:
        # Shield process creation so cancellation cannot orphan a child before
        # the Process handle is assigned to this request.
        spawn_task = asyncio.create_task(asyncio.create_subprocess_exec(
            sys.executable,
            "-m",
            "app.pdf_worker",
            stdin=asyncio.subprocess.PIPE,
            stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.PIPE,
            cwd=_BACKEND_ROOT,
            env=_sanitized_worker_env(),
            close_fds=True,
        ))
        try:
            proc = await asyncio.shield(spawn_task)
        except asyncio.CancelledError:
            try:
                proc = await asyncio.shield(spawn_task)
            except Exception:
                proc = None
            raise

        payload = bytearray((json.dumps(header) + "\n").encode("utf-8"))
        payload.extend(pdf_bytes)
        try:
            stdout, stderr = await asyncio.wait_for(
                proc.communicate(input=payload),
                timeout=float(settings.RENDER_TIMEOUT_SECONDS),
            )
        except asyncio.TimeoutError as exc:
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
        if proc.returncode == 8:
            raise HTTPException(
                status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
                detail={"code": "FILE_TOO_LARGE", "message": "PDF exceeds the maximum allowed upload size."},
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
        output = bytearray(stdout)
        del stdout
        return output
    finally:
        try:
            if proc is not None and proc.returncode is None:
                # Keep the semaphore held until the child is actually reaped.
                try:
                    proc.kill()
                except ProcessLookupError:
                    # The child exited between the returncode check and kill.
                    pass
                await asyncio.shield(proc.wait())
        finally:
            # The subprocess is done or has been reaped before overwriting
            # the parent-side plaintext request buffer.
            if payload is not None:
                payload[:] = b"\x00" * len(payload)
            semaphore.release()


async def inspect_pdf_page_count(pdf_bytes: bytes, settings: Settings) -> int:
    header = {
        "action": "inspect",
        "max_pages": settings.MAX_PDF_PAGES,
        "max_pdf_bytes": settings.MAX_PDF_UPLOAD_BYTES,
        "memory_mb": settings.RENDER_WORKER_MEMORY_MB,
        "cpu_seconds": settings.RENDER_WORKER_CPU_SECONDS,
    }
    raw_out = await _run_worker(header, pdf_bytes, settings)
    parsed = json.loads(raw_out.decode("utf-8"))
    return int(parsed["page_count"])


async def render_watermarked_page_png(
    pdf_bytes: bytes | bytearray | memoryview,
    page_number: int,
    recipient_label: str,
    activation_ref: str,
    settings: Settings,
) -> bytes:
    header = {
        "action": "render",
        "page_number": page_number,
        "recipient_label": recipient_label,
        "activation_ref": activation_ref,
        "dpi": settings.RENDER_DPI,
        "max_dim": settings.RENDER_MAX_DIMENSION_PX,
        "max_pages": settings.MAX_PDF_PAGES,
        "max_pdf_bytes": settings.MAX_PDF_UPLOAD_BYTES,
        "memory_mb": settings.RENDER_WORKER_MEMORY_MB,
        "cpu_seconds": settings.RENDER_WORKER_CPU_SECONDS,
    }
    return await _run_worker(header, pdf_bytes, settings)
