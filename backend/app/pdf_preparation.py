"""Durable, grant/device-scoped full-document PDF preparation.

Prepared pages are encrypted before private object storage. A Recipient can only
fetch them through the existing signed device-proof API after the job is READY.
"""
import asyncio
import os
import threading
from datetime import datetime, timezone

from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from sqlalchemy import create_engine, select, text
from sqlalchemy.pool import NullPool

from app.config import Settings
from app.crypto import decrypt_pdf_envelope
from app.database import SessionLocal, engine
from app.models import DeviceBinding, Document, PdfPreparation, RecipientGrant
from app.renderer import (
    _cache_decrypted_pdf,
    cache_watermarked_page_png,
    get_cached_decrypted_pdf,
    purge_watermarked_page_cache,
    render_watermarked_page_png,
)
from app.storage import get_blob_store


# Keep advisory-lock sessions outside the application DB pool. A long PDF render
# must not reserve a normal pooled connection and starve its page-progress writes.
_PREPARATION_LOCK_ENGINE = (
    create_engine(engine.url, poolclass=NullPool, pool_pre_ping=True, future=True)
    if engine.dialect.name == "postgresql"
    else None
)


_PAGE_PREFIX = b"FVP1"
_PREPARATION_TASKS: dict[str, asyncio.Task] = {}
_PREPARATION_TASK_LOCK = threading.Lock()


async def _storage_operation_with_retry(operation, *args):
    delays = (0.25, 0.75, 1.5)
    for attempt in range(len(delays) + 1):
        try:
            return await asyncio.to_thread(operation, *args)
        except Exception:
            if attempt >= len(delays):
                raise
            await asyncio.sleep(delays[attempt])


async def _render_page_with_retry(**kwargs):
    """Delegate bounded transient retries to the renderer; never retry deterministic failures twice."""
    # render_watermarked_page_png already retries worker startup/capacity/timeouts.
    # A second retry loop here multiplied the retry budget and could rerun a page
    # many times after the renderer had exhausted its own bounded attempts.
    return await render_watermarked_page_png(**kwargs)


def prepared_page_blob_key(document_id: str, grant_id: str, device_id: str, page_number: int) -> str:
    return f"prepared_pages/{document_id}/{grant_id}/{device_id}/page-{page_number}.bin"


def _prepared_page_aad(
    document_id: str,
    grant_id: str,
    device_id: str,
    activation_ref: str,
    page_number: int,
) -> bytes:
    return (
        f"FolioVault:prepared-page:v1:{document_id}:{grant_id}:"
        f"{device_id}:{activation_ref}:{page_number}"
    ).encode("utf-8")


def encrypt_prepared_page(
    png_bytes: bytes,
    settings: Settings,
    document_id: str,
    grant_id: str,
    device_id: str,
    activation_ref: str,
    page_number: int,
) -> bytes:
    nonce = os.urandom(12)
    aad = _prepared_page_aad(document_id, grant_id, device_id, activation_ref, page_number)
    ciphertext = AESGCM(settings.master_key_bytes).encrypt(nonce, png_bytes, aad)
    return _PAGE_PREFIX + nonce + ciphertext


def decrypt_prepared_page(
    payload: bytes,
    settings: Settings,
    document_id: str,
    grant_id: str,
    device_id: str,
    activation_ref: str,
    page_number: int,
) -> bytes:
    if not payload.startswith(_PAGE_PREFIX) or len(payload) < len(_PAGE_PREFIX) + 12 + 16:
        raise ValueError("Prepared page envelope is invalid.")
    offset = len(_PAGE_PREFIX)
    nonce = payload[offset : offset + 12]
    ciphertext = payload[offset + 12 :]
    aad = _prepared_page_aad(document_id, grant_id, device_id, activation_ref, page_number)
    return AESGCM(settings.master_key_bytes).decrypt(nonce, ciphertext, aad)


def purge_prepared_pages(
    document_id: str,
    settings: Settings,
    grant_id: str | None = None,
    device_id: str | None = None,
) -> int:
    """Delete only prepared-page objects tied to the revoked document/grant/device."""
    prefix = f"prepared_pages/{document_id}/"
    if grant_id:
        prefix += f"{grant_id}/"
    if device_id:
        if not grant_id:
            raise ValueError("A grant ID is required when purging one device.")
        prefix += f"{device_id}/"
    store = get_blob_store(settings)
    objects = store.list_objects(prefix=prefix)
    removed = 0
    for obj in objects:
        if obj.key.startswith(prefix):
            store.delete_encrypted_blob(obj.key)
            removed += 1
    return removed


def _device_access_expired(device: DeviceBinding, now: datetime | None = None) -> bool:
    """Handle PostgreSQL aware and SQLite test-database naive timestamps safely."""
    expires_at = device.access_expires_at
    if expires_at is None:
        return True
    if expires_at.tzinfo is None:
        expires_at = expires_at.replace(tzinfo=timezone.utc)
    current = now or datetime.now(timezone.utc)
    if current.tzinfo is None:
        current = current.replace(tzinfo=timezone.utc)
    return expires_at <= current.astimezone(timezone.utc)


def _postgres_preparation_lock_is_held(preparation_id: str) -> bool:
    """Probe the cross-process lock without leaving a lock behind."""
    if _PREPARATION_LOCK_ENGINE is None:
        return False
    with _PREPARATION_LOCK_ENGINE.connect() as connection:
        acquired = connection.execute(
            text("SELECT pg_try_advisory_lock(hashtext('foliovault_pdf_prep'), hashtext(:job_id))"),
            {"job_id": preparation_id},
        ).scalar()
        if acquired:
            connection.execute(
                text("SELECT pg_advisory_unlock(hashtext('foliovault_pdf_prep'), hashtext(:job_id))"),
                {"job_id": preparation_id},
            )
            return False
        return True


def is_pdf_preparation_running(preparation_id: str) -> bool:
    # The registry is read by request handlers while task callbacks may mutate it.
    with _PREPARATION_TASK_LOCK:
        task = _PREPARATION_TASKS.get(preparation_id)
        if task is not None and not task.done():
            return True
    try:
        return _postgres_preparation_lock_is_held(preparation_id)
    except Exception:
        # If the database cannot be reached, let the authenticated caller attempt
        # normal recovery; the worker still must acquire the advisory lock.
        return False


async def start_pdf_preparation(preparation_id: str, settings: Settings) -> None:
    """Start one in-process worker; persisted state lets a later request restart it."""
    with _PREPARATION_TASK_LOCK:
        current = _PREPARATION_TASKS.get(preparation_id)
        if current is not None and not current.done():
            return

    # Do not hold the task-registry mutex during a network database probe.
    if _postgres_preparation_lock_is_held(preparation_id):
        return

    with _PREPARATION_TASK_LOCK:
        current = _PREPARATION_TASKS.get(preparation_id)
        if current is not None and not current.done():
            return
        task = asyncio.create_task(_run_pdf_preparation(preparation_id, settings))
        _PREPARATION_TASKS[preparation_id] = task

        def remove_finished(done_task: asyncio.Task) -> None:
            with _PREPARATION_TASK_LOCK:
                if _PREPARATION_TASKS.get(preparation_id) is done_task:
                    _PREPARATION_TASKS.pop(preparation_id, None)

        task.add_done_callback(remove_finished)


def _set_job_failed(preparation_id: str, code: str, message: str) -> None:
    with SessionLocal() as db:
        job = db.get(PdfPreparation, preparation_id)
        if job is None:
            return
        job.status = "failed"
        job.error_code = code[:64]
        job.error_message = message[:300]
        job.updated_at = datetime.now(timezone.utc)
        db.commit()


async def _run_pdf_preparation(preparation_id: str, settings: Settings) -> None:
    """Run one durable job while holding a cross-process PostgreSQL advisory lock."""
    if engine.dialect.name != "postgresql":
        await _run_pdf_preparation_body(preparation_id, settings)
        return

    if _PREPARATION_LOCK_ENGINE is None:
        await _run_pdf_preparation_body(preparation_id, settings)
        return
    lock_connection = _PREPARATION_LOCK_ENGINE.connect()
    try:
        acquired = lock_connection.execute(
            text("SELECT pg_try_advisory_lock(hashtext('foliovault_pdf_prep'), hashtext(:job_id))"),
            {"job_id": preparation_id},
        ).scalar()
        if not acquired:
            return
        try:
            await _run_pdf_preparation_body(preparation_id, settings)
        finally:
            lock_connection.execute(
                text("SELECT pg_advisory_unlock(hashtext('foliovault_pdf_prep'), hashtext(:job_id))"),
                {"job_id": preparation_id},
            )
    finally:
        lock_connection.close()


async def _run_pdf_preparation_body(preparation_id: str, settings: Settings) -> None:
    document_id: str | None = None
    grant_id: str | None = None
    device_id: str | None = None
    try:
        with SessionLocal() as db:
            job = db.get(PdfPreparation, preparation_id)
            if job is None:
                return
            document = db.get(Document, job.document_id)
            grant = db.get(RecipientGrant, job.grant_id)
            device = db.get(DeviceBinding, job.device_id)
            document_id = job.document_id
            grant_id = job.grant_id
            device_id = job.device_id
            if (
                document is None
                or grant is None
                or device is None
                or grant.document_id != document.id
                or device.document_id != document.id
                or device.grant_id != grant.id
                or document.is_enabled is False
                or grant.is_revoked
                or device.is_revoked
                or _device_access_expired(device)
            ):
                raise RuntimeError("Access is no longer active.")
            document_id = document.id
            grant_id = grant.id
            device_id = device.id
            activation_ref = device.activation_ref
            recipient_label = grant.recipient_label
            blob_key = document.blob_key
            wrapped_dek_b64 = document.wrapped_dek_b64
            dek_nonce_b64 = document.dek_nonce_b64
            pdf_nonce_b64 = document.pdf_nonce_b64
            page_count = document.page_count
            job.status = "processing"
            job.page_count = page_count
            job.pages_ready = min(max(0, job.pages_ready), page_count)
            first_page_to_render = job.pages_ready + 1
            job.error_code = None
            job.error_message = None
            job.updated_at = datetime.now(timezone.utc)
            db.commit()

        store = get_blob_store(settings)
        # Reuse a short-lived, bounded server-memory copy when a job resumes.
        plaintext_pdf = get_cached_decrypted_pdf(document_id)
        if plaintext_pdf is None:
            encrypted_pdf = await _storage_operation_with_retry(store.get_encrypted_blob, blob_key)
            plaintext_pdf = decrypt_pdf_envelope(
                ciphertext=encrypted_pdf,
                wrapped_dek_b64=wrapped_dek_b64,
                dek_nonce_b64=dek_nonce_b64,
                pdf_nonce_b64=pdf_nonce_b64,
                master_key=settings.master_key_bytes,
                document_id=document_id,
            )
            del encrypted_pdf
            _cache_decrypted_pdf(document_id, plaintext_pdf)

        for page_number in range(first_page_to_render, page_count + 1):
            # Revocation or Owner disablement during preparation immediately stops
            # additional work and prevents the job from becoming READY.
            with SessionLocal() as db:
                job = db.get(PdfPreparation, preparation_id)
                document = db.get(Document, document_id)
                grant = db.get(RecipientGrant, grant_id)
                device = db.get(DeviceBinding, device_id)
                if (
                    job is None
                    or document is None
                    or grant is None
                    or device is None
                    or not document.is_enabled
                    or grant.is_revoked
                    or device.is_revoked
                    or _device_access_expired(device)
                ):
                    raise RuntimeError("Access is no longer active.")

            png_bytes = await _render_page_with_retry(
                pdf_bytes=plaintext_pdf,
                page_number=page_number,
                recipient_label=recipient_label,
                activation_ref=activation_ref,
                settings=settings,
                cache_key=f"{document_id}:{grant_id}:{device_id}",
            )
            with SessionLocal() as db:
                job = db.get(PdfPreparation, preparation_id)
                document = db.get(Document, document_id)
                grant = db.get(RecipientGrant, grant_id)
                device = db.get(DeviceBinding, device_id)
                if (
                    job is None
                    or job.status != "processing"
                    or document is None
                    or grant is None
                    or device is None
                    or not document.is_enabled
                    or grant.is_revoked
                    or device.is_revoked
                    or _device_access_expired(device)
                ):
                    del png_bytes
                    raise RuntimeError("Access changed while the page was being rendered.")

            cache_watermarked_page_png(
                f"{document_id}:{grant_id}:{device_id}",
                page_number,
                recipient_label,
                activation_ref,
                settings,
                png_bytes,
            )
            encrypted_page = encrypt_prepared_page(            encrypted_page = encrypt_prepared_page(
                png_bytes=png_bytes,
                settings=settings,
                document_id=document_id,
                grant_id=grant_id,
                device_id=device_id,
                activation_ref=activation_ref,
                page_number=page_number,
            )
            object_key = prepared_page_blob_key(document_id, grant_id, device_id, page_number)
            await _storage_operation_with_retry(store.put_encrypted_blob, object_key, encrypted_page)
            del png_bytes, encrypted_page

            with SessionLocal() as db:
                job = db.get(PdfPreparation, preparation_id)
                document = db.get(Document, document_id)
                grant = db.get(RecipientGrant, grant_id)
                device = db.get(DeviceBinding, device_id)
                if (
                    job is None
                    or job.status != "processing"
                    or document is None
                    or grant is None
                    or device is None
                    or not document.is_enabled
                    or grant.is_revoked
                    or device.is_revoked
                    or _device_access_expired(device)
                ):
                    raise RuntimeError("Access changed while preparation was running.")
                job.pages_ready = page_number
                job.updated_at = datetime.now(timezone.utc)
                db.commit()

        with SessionLocal() as db:
            job = db.get(PdfPreparation, preparation_id)
            document = db.get(Document, document_id)
            grant = db.get(RecipientGrant, grant_id)
            device = db.get(DeviceBinding, device_id)
            if (
                job is None
                or job.status != "processing"
                or document is None
                or grant is None
                or device is None
                or not document.is_enabled
                or grant.is_revoked
                or device.is_revoked
                or _device_access_expired(device)
            ):
                raise RuntimeError("Access changed before preparation completed.")
            job.status = "ready"
            job.pages_ready = page_count
            job.error_code = None
            job.error_message = None
            job.updated_at = datetime.now(timezone.utc)
            db.commit()
    except asyncio.CancelledError:
        with SessionLocal() as db:
            job = db.get(PdfPreparation, preparation_id)
            if job is not None and job.status == "processing":
                job.status = "queued"
                job.updated_at = datetime.now(timezone.utc)
                db.commit()
        raise
    except Exception:
        access_was_revoked = False
        if document_id is not None and grant_id is not None and device_id is not None:
            with SessionLocal() as db:
                job = db.get(PdfPreparation, preparation_id)
                document = db.get(Document, document_id)
                grant = db.get(RecipientGrant, grant_id)
                device = db.get(DeviceBinding, device_id)
                access_was_revoked = (
                    document is None
                    or not document.is_enabled
                    or grant is None
                    or grant.is_revoked
                    or device is None
                    or device.is_revoked
                    or _device_access_expired(device)
                )
                access_expired = device is not None and _device_access_expired(device)
                if access_was_revoked and job is not None:
                    job.status = "failed"
                    job.pages_ready = 0
                    job.error_code = (
                        "ACCESS_EXPIRED_DURING_PREPARATION"
                        if access_expired
                        else "ACCESS_REVOKED_DURING_PREPARATION"
                    )
                    job.error_message = (
                        "Access expired during preparation. Prepared pages were invalidated."
                        if access_expired
                        else "Access changed during preparation. Prepared pages were invalidated."
                    )
                    job.updated_at = datetime.now(timezone.utc)
                    db.commit()
            if access_was_revoked:
                # A revoke/disable cleanup can race the final encrypted object write.
                # Sweep this exact grant/device again after the worker observes revocation.
                try:
                    purge_prepared_pages(document_id, settings, grant_id, device_id)
                except Exception:
                    pass
                purge_watermarked_page_cache(f"{document_id}:{grant_id}:{device_id}")
                return
        _set_job_failed(
            preparation_id,
            "PDF_PREPARATION_FAILED",
            "Page preparation failed after automatic retries. Retry to resume from the first unfinished page.",
        )
