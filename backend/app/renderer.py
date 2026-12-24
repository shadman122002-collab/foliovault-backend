import asyncio
from collections.abc import Awaitable, Callable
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


async def acquire_pdf_render_slot(
    settings: Settings,
    *,
    heartbeat: Callable[[], Awaitable[bool]] | None = None,
) -> asyncio.Semaphore:
    """Reserve the bounded render slot before loading plaintext PDF bytes."""
    semaphore = _get_semaphore(max(1, settings.RENDER_MAX_CONCURRENCY))
    queue_timeout = max(
        5.0,
        float(settings.RENDER_TIMEOUT_SECONDS * settings.MAX_PDF_PAGES + 5),
    )
    try:
        if heartbeat is None:
            await asyncio.wait_for(semaphore.acquire(), timeout=queue_timeout)
        else:
            loop = asyncio.get_running_loop()
            deadline = loop.time() + queue_timeout
            while True:
                remaining = deadline - loop.time()
                if remaining <= 0:
                    raise asyncio.TimeoutError
                try:
                    await asyncio.wait_for(
                        semaphore.acquire(),
                        timeout=min(30.0, remaining),
                    )
                    break
                except asyncio.TimeoutError:
                    if not await heartbeat():
                        raise HTTPException(
                            status_code=status.HTTP_409_CONFLICT,
                            detail={
                                "code": "PREPARATION_LEASE_LOST",
                                "message": "Document preparation was superseded while waiting for the renderer.",
                            },
                        )
    except asyncio.TimeoutError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "RENDER_BUSY", "message": "Document renderer queue is full. Please retry shortly."},
        ) from exc
    return semaphore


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



class PdfRenderSession:
    """One bounded subprocess that opens a PDF once and renders requested pages."""

    def __init__(self, proc, semaphore: asyncio.Semaphore, timeout_seconds: float):
        self._proc = proc
        self._semaphore = semaphore
        self._timeout_seconds = timeout_seconds
        self._closed = False

    async def render_page(self, page_number: int) -> bytearray:
        if self._closed or self._proc.returncode is not None:
            raise RuntimeError("PDF render session is no longer available.")
        if page_number < 1:
            raise ValueError("PDF page numbers start at one.")
        if self._proc.stdin is None or self._proc.stdout is None:
            raise RuntimeError("PDF render worker pipes are unavailable.")

        try:
            command = json.dumps({"page_number": page_number}).encode("utf-8") + b"\n"
            self._proc.stdin.write(command)
            await asyncio.wait_for(
                self._proc.stdin.drain(),
                timeout=self._timeout_seconds,
            )
            frame = await asyncio.wait_for(
                self._proc.stdout.readexactly(5),
                timeout=self._timeout_seconds,
            )
            status_code = frame[0]
            payload_size = int.from_bytes(frame[1:], "big")
            if payload_size <= 0 or payload_size > 64 * 1024 * 1024:
                raise RuntimeError("PDF render worker returned an invalid page payload length.")
            payload = await asyncio.wait_for(
                self._proc.stdout.readexactly(payload_size),
                timeout=self._timeout_seconds,
            )
            if status_code != 0:
                raise RuntimeError("PDF render worker could not prepare the requested page.")
            return bytearray(payload)
        except asyncio.TimeoutError as exc:
            raise HTTPException(
                status_code=status.HTTP_504_GATEWAY_TIMEOUT,
                detail={"code": "RENDER_TIMEOUT", "message": "Document page rendering timed out."},
            ) from exc

    async def close(self) -> None:
        if self._closed:
            return
        self._closed = True
        wait_task = None
        try:
            if self._proc.returncode is None:
                if self._proc.stdin is not None:
                    try:
                        self._proc.stdin.write(b'{"action":"finish"}' + bytes([10]))
                        await self._proc.stdin.drain()
                        self._proc.stdin.close()
                    except (BrokenPipeError, ConnectionResetError, OSError, RuntimeError):
                        pass
                wait_task = asyncio.create_task(self._proc.wait())
                try:
                    await asyncio.wait_for(
                        asyncio.shield(wait_task),
                        timeout=self._timeout_seconds,
                    )
                except asyncio.TimeoutError:
                    if self._proc.returncode is None:
                        try:
                            self._proc.kill()
                        except ProcessLookupError:
                            pass
                    await asyncio.shield(wait_task)
        except BaseException:
            if self._proc.returncode is None:
                try:
                    self._proc.kill()
                except ProcessLookupError:
                    pass
            if wait_task is not None:
                await asyncio.shield(wait_task)
            else:
                await asyncio.shield(self._proc.wait())
            raise
        finally:
            self._semaphore.release()


async def start_pdf_render_session(
    pdf_bytes: bytes | bytearray | memoryview,
    *,
    recipient_label: str,
    activation_ref: str,
    settings: Settings,
    semaphore: asyncio.Semaphore | None = None,
) -> PdfRenderSession:
    """Start one isolated worker and stream the source PDF to it exactly once."""
    if len(pdf_bytes) > settings.MAX_PDF_UPLOAD_BYTES:
        if semaphore is not None:
            semaphore.release()
        raise HTTPException(
            status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
            detail={"code": "FILE_TOO_LARGE", "message": "PDF exceeds the maximum allowed upload size."},
        )

    if semaphore is None:
        semaphore = await acquire_pdf_render_slot(settings)

    proc = None
    try:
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

        header = {
            "action": "render_batch",
            "pdf_size": len(pdf_bytes),
            "max_pdf_bytes": settings.MAX_PDF_UPLOAD_BYTES,
            "max_pages": settings.MAX_PDF_PAGES,
            "dpi": settings.RENDER_DPI,
            "max_dim": settings.RENDER_MAX_DIMENSION_PX,
            "memory_mb": settings.RENDER_WORKER_MEMORY_MB,
            # The worker is reused across pages. Its aggregate CPU ceiling is
            # the former per-page ceiling multiplied by the hard page limit;
            # each individual page still has the configured wall-clock timeout.
            "cpu_seconds": settings.RENDER_WORKER_CPU_SECONDS * settings.MAX_PDF_PAGES,
            "recipient_label": recipient_label,
            "activation_ref": activation_ref,
        }
        proc.stdin.write((json.dumps(header) + "\n").encode("utf-8"))
        proc.stdin.write(pdf_bytes)
        await asyncio.wait_for(proc.stdin.drain(), timeout=settings.RENDER_TIMEOUT_SECONDS)
        return PdfRenderSession(
            proc,
            semaphore,
            float(settings.RENDER_TIMEOUT_SECONDS),
        )
    except BaseException:
        try:
            if proc is not None and proc.returncode is None:
                try:
                    proc.kill()
                except ProcessLookupError:
                    pass
                await asyncio.shield(proc.wait())
        finally:
            semaphore.release()
        raise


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
