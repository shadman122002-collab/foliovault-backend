"""Resumable, encrypted page preparation for one authorized device grant."""

from datetime import datetime, timezone
import uuid

from sqlalchemy import func, select, update

from app.config import get_settings
from app.crypto import decrypt_pdf_envelope, encrypt_prepared_page_png
from app.database import SessionLocal
from app.models import DeviceBinding, Document, DocumentPreparation, PreparedPage, PreparedPageCleanup, VaultNotification
from app.renderer import acquire_pdf_render_slot, start_pdf_render_session
from app.storage import get_blob_store
from app.source_blob_cleanup import (
    StorageQuotaExceeded,
    StorageQuotaUnavailable,
    invalidate_storage_inventory,
    lock_storage_capacity,
    record_managed_storage_write,
)


def _delete_or_track_orphan(
    db,
    store,
    device_id: str,
    document_id: str,
    blob_key: str,
) -> None:
    """Delete a stale worker's object or persist its key for a later cleanup retry."""
    db.rollback()
    # Use Document -> DeviceBinding ordering, matching Owner revocation.
    document = db.scalar(
        select(Document)
        .where(Document.id == document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    try:
        store.delete_encrypted_blob(blob_key)
    except Exception:
        existing = db.scalar(
            select(PreparedPageCleanup).where(PreparedPageCleanup.blob_key == blob_key)
        )
        if existing is None and device is not None and document is not None:
            db.add(
                PreparedPageCleanup(
                    device_id=device_id,
                    document_id=document_id,
                    blob_key=blob_key,
                )
            )
        invalidate_storage_inventory(db)
        db.commit()
    else:
        existing = db.scalar(
            select(PreparedPageCleanup).where(PreparedPageCleanup.blob_key == blob_key)
        )
        if existing is not None:
            db.delete(existing)
        invalidate_storage_inventory(db)
        db.commit()


def _retry_orphan_cleanup(
    db,
    store,
    device_id: str,
    document_id: str,
    worker_token: str,
) -> bool:
    """Clean stale object keys while holding the same locks as upload and revocation."""
    # Keep the same lock order as Owner global/document bans: Document -> DeviceBinding.
    document = db.scalar(
        select(Document)
        .where(Document.id == document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    job = db.scalar(
        select(DocumentPreparation)
        .where(DocumentPreparation.device_id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if (
        device is None
        or document is None
        or job is None
        or device.is_revoked
        or device.is_document_banned
        or document.is_recipient_banned
        or not document.is_enabled
        or job.status != "processing"
        or job.worker_token != worker_token
    ):
        db.rollback()
        return False

    pending = db.scalars(
        select(PreparedPageCleanup).where(PreparedPageCleanup.device_id == device_id)
    ).all()
    attempted_any = False
    for orphan in pending:
        attempted_any = True
        try:
            store.delete_encrypted_blob(orphan.blob_key)
        except Exception:
            continue
        db.delete(orphan)
    if attempted_any:
        invalidate_storage_inventory(db)
    db.commit()
    return True


async def prepare_document_pages(device_id: str, document_id: str) -> None:
    """Render and encrypt every page, persisting progress after each completed page."""
    settings = get_settings()
    db = SessionLocal()
    plaintext_pdf: bytearray | None = None
    worker_token: str | None = None
    pdf_render_session = None
    pdf_render_slot = None
    storage_write_attempted = False
    try:
        device = db.get(DeviceBinding, device_id)
        document = db.get(Document, document_id)
        job = db.scalar(
            select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
        )
        if device is None or document is None or device.document_id != document_id or job is None:
            return
        if device.is_revoked or device.is_document_banned or document.is_recipient_banned or not document.is_enabled:
            job.status = "cancelled"
            job.worker_token = None
            job.last_error = "The document grant is no longer active."
            job.updated_at = datetime.now(timezone.utc)
            db.commit()
            return
        if job.status == "ready":
            return
        if job.status != "pending":
            return

        claimed_at = datetime.now(timezone.utc)
        worker_token = str(uuid.uuid4())
        claim = db.execute(
            update(DocumentPreparation)
            .where(
                DocumentPreparation.device_id == device_id,
                DocumentPreparation.status == "pending",
            )
            .values(
                status="processing",
                total_pages=document.page_count,
                attempt_count=DocumentPreparation.attempt_count + 1,
                worker_token=worker_token,
                last_error=None,
                updated_at=claimed_at,
            )
        )
        if claim.rowcount != 1:
            db.rollback()
            return
        db.commit()

        store = get_blob_store(settings)
        if not _retry_orphan_cleanup(db, store, device_id, document_id, worker_token):
            return
        db.expire_all()
        device = db.get(DeviceBinding, device_id)
        document = db.get(Document, document_id)
        job = db.scalar(
            select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
        )
        if (
            device is None
            or document is None
            or job is None
            or device.is_revoked
            or device.is_document_banned
            or document.is_recipient_banned
            or not document.is_enabled
            or job.status != "processing"
            or job.worker_token != worker_token
        ):
            return
        existing_page_numbers = set(
            db.scalars(
                select(PreparedPage.page_number).where(
                    PreparedPage.device_id == device_id,
                )
            ).all()
        )
        missing_page_numbers = [
            page_number
            for page_number in range(1, document.page_count + 1)
            if page_number not in existing_page_numbers
        ]

        if missing_page_numbers:
            # End the read transaction before heartbeat writes from the queue callback.
            db.commit()
            # Queue before loading/decrypting the source PDF. Waiting jobs therefore
            # do not retain plaintext PDF buffers while another document is rendering.
            async def heartbeat_preparation_lease() -> bool:
                with SessionLocal() as heartbeat_db:
                    touched = heartbeat_db.execute(
                        update(DocumentPreparation)
                        .where(
                            DocumentPreparation.device_id == device_id,
                            DocumentPreparation.status == "processing",
                            DocumentPreparation.worker_token == worker_token,
                        )
                        .values(updated_at=datetime.now(timezone.utc))
                    )
                    heartbeat_db.commit()
                    return touched.rowcount == 1

            pdf_render_slot = await acquire_pdf_render_slot(
                settings,
                heartbeat=heartbeat_preparation_lease,
            )
            db.expire_all()
            device = db.get(DeviceBinding, device_id)
            document = db.get(Document, document_id)
            job = db.scalar(
                select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
            )
            if (
                device is None
                or document is None
                or job is None
                or device.is_revoked
                or device.is_document_banned
                or document.is_recipient_banned
                or not document.is_enabled
                or job.status != "processing"
                or job.worker_token != worker_token
            ):
                if (
                    job is not None
                    and job.status == "processing"
                    and job.worker_token == worker_token
                ):
                    job.status = "cancelled"
                    job.worker_token = None
                    job.last_error = "The document grant is no longer active."
                    job.updated_at = datetime.now(timezone.utc)
                    db.commit()
                else:
                    db.rollback()
                return

            ciphertext = store.get_encrypted_blob(document.blob_key)
            plaintext_pdf = bytearray(
                decrypt_pdf_envelope(
                    ciphertext=ciphertext,
                    wrapped_dek_b64=document.wrapped_dek_b64,
                    dek_nonce_b64=document.dek_nonce_b64,
                    pdf_nonce_b64=document.pdf_nonce_b64,
                    master_key=settings.master_key_bytes,
                    document_id=document.id,
                )
            )
            reserved_slot = pdf_render_slot
            pdf_render_slot = None
            pdf_render_session = await start_pdf_render_session(
                pdf_bytes=plaintext_pdf,
                recipient_label=document.recipient_label,
                activation_ref=device.activation_ref,
                settings=settings,
                semaphore=reserved_slot,
            )

        for page_number in missing_page_numbers:
            db.expire_all()
            device = db.get(DeviceBinding, device_id)
            document = db.get(Document, document_id)
            job = db.scalar(
                select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
            )
            if device is None or document is None or job is None:
                return
            if job.status != "processing" or job.worker_token != worker_token:
                return
            if device.is_revoked or device.is_document_banned or document.is_recipient_banned or not document.is_enabled:
                job.status = "cancelled"
                job.worker_token = None
                job.last_error = "The document grant is no longer active."
                job.updated_at = datetime.now(timezone.utc)
                db.commit()
                return

            existing = db.scalar(
                select(PreparedPage).where(
                    PreparedPage.device_id == device_id,
                    PreparedPage.page_number == page_number,
                )
            )
            if existing is not None:
                continue

            png_buffer = await pdf_render_session.render_page(page_number)
            blob_key = (
                f"prepared-pages/{document_id}/{device_id}/"
                f"{page_number}.{worker_token}.png.enc"
            )
            try:
                encrypted_png = encrypt_prepared_page_png(
                    png_bytes=png_buffer,
                    master_key=settings.master_key_bytes,
                    document_id=document_id,
                    device_id=device_id,
                    page_number=page_number,
                )
            finally:
                # The renderer returns a mutable page buffer, allowing plaintext
                # pixels to be overwritten immediately after AES-GCM encryption.
                png_buffer[:] = b"\x00" * len(png_buffer)

            # Write the cleanup key durably before touching object storage. If this
            # process dies after upload, revoke/retry still knows which blob to delete.
            db.add(
                PreparedPageCleanup(
                    device_id=device_id,
                    document_id=document_id,
                    blob_key=blob_key,
                )
            )
            db.commit()

            # Hold the same Document -> DeviceBinding -> Preparation locks
            # used by Owner revoke/disable while object and database state commit.
            db.expire_all()
            document = db.scalar(
                select(Document)
                .where(Document.id == document_id)
                .with_for_update()
                .execution_options(populate_existing=True)
            )
            device = db.scalar(
                select(DeviceBinding)
                .where(DeviceBinding.id == device_id)
                .with_for_update()
                .execution_options(populate_existing=True)
            )
            job = db.scalar(
                select(DocumentPreparation)
                .where(DocumentPreparation.device_id == device_id)
                .with_for_update()
                .execution_options(populate_existing=True)
            )
            if (
                device is None
                or document is None
                or job is None
                or device.is_revoked
                or device.is_document_banned
                or document.is_recipient_banned
                or not document.is_enabled
                or job.status != "processing"
                or job.worker_token != worker_token
            ):
                db.rollback()
                _delete_or_track_orphan(db, store, device_id, document_id, blob_key)
                return

            quota_lock = lock_storage_capacity(
                db,
                store,
                len(encrypted_png),
                settings.MAX_MANAGED_STORAGE_BYTES,
            )
            progress_at = datetime.now(timezone.utc)
            storage_write_attempted = True
            store.put_encrypted_blob(blob_key, encrypted_png)
            record_managed_storage_write(quota_lock, len(encrypted_png))
            db.add(
                PreparedPage(
                    device_id=device_id,
                    document_id=document_id,
                    page_number=page_number,
                    blob_key=blob_key,
                )
            )
            db.flush()
            job.prepared_pages = db.scalar(
                select(func.count(PreparedPage.id)).where(
                    PreparedPage.device_id == device_id
                )
            ) or 0
            job.updated_at = progress_at
            cleanup_marker = db.scalar(
                select(PreparedPageCleanup).where(PreparedPageCleanup.blob_key == blob_key)
            )
            if cleanup_marker is not None:
                db.delete(cleanup_marker)
            db.commit()

        # Finalize with the same Document -> DeviceBinding -> Preparation
        # lock order used by Owner revoke/disable/global-ban actions. Without
        # these locks an Owner disable could commit "cancelled" after this
        # worker read "processing", then be overwritten by a stale "ready".
        document = db.scalar(
            select(Document)
            .where(Document.id == document_id)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        device = db.scalar(
            select(DeviceBinding)
            .where(DeviceBinding.id == device_id)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        job = db.scalar(
            select(DocumentPreparation)
            .where(DocumentPreparation.device_id == device_id)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        if (
            document is None
            or device is None
            or job is None
            or device.document_id != document_id
            or device.is_revoked
            or device.is_document_banned
            or document.is_recipient_banned
            or not document.is_enabled
            or job.status != "processing"
            or job.worker_token != worker_token
        ):
            if (
                job is not None
                and job.status == "processing"
                and job.worker_token == worker_token
            ):
                job.status = "cancelled"
                job.worker_token = None
                job.last_error = "The document grant is no longer active."
                job.updated_at = datetime.now(timezone.utc)
                db.commit()
            else:
                db.rollback()
            return

        prepared_page_numbers = db.scalars(
            select(PreparedPage.page_number)
            .where(PreparedPage.device_id == device_id)
            .order_by(PreparedPage.page_number)
        ).all()
        expected_page_numbers = list(range(1, document.page_count + 1))
        if prepared_page_numbers != expected_page_numbers:
            job.status = "failed"
            job.worker_token = None
            job.last_error = "The complete protected page set was not persisted. Retry PDF preparation."
            job.updated_at = datetime.now(timezone.utc)
            db.commit()
            return
        prepared_page_count = len(prepared_page_numbers)

        job.status = "ready"
        job.worker_token = None
        job.prepared_pages = prepared_page_count
        job.last_error = None
        job.updated_at = datetime.now(timezone.utc)
        existing_ready_notification = db.scalar(
            select(VaultNotification.id)
            .where(
                VaultNotification.device_id == device_id,
                VaultNotification.notification_type == "DOCUMENT_READY",
                VaultNotification.related_id == document_id,
            )
            .limit(1)
        )
        if existing_ready_notification is None:
            db.add(
                VaultNotification(
                    device_id=device_id,
                    audience="recipient",
                    notification_type="DOCUMENT_READY",
                    title="Protected PDF is ready",
                    body=f"All {document.page_count} protected pages for {document.title} are prepared and ready to read.",
                    related_id=document_id,
                    created_at=datetime.now(timezone.utc),
                )
            )
        db.commit()

    except StorageQuotaExceeded:
        db.rollback()
        job = db.scalar(
            select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
        )
        if job is not None and job.status == "processing" and job.worker_token == worker_token:
            job.status = "failed"
            job.worker_token = None
            job.last_error = "The managed encrypted-storage allowance is full. Contact the Owner before retrying PDF preparation."
            job.updated_at = datetime.now(timezone.utc)
            db.commit()
    except StorageQuotaUnavailable:
        db.rollback()
        job = db.scalar(
            select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
        )
        if job is not None and job.status == "processing" and job.worker_token == worker_token:
            job.status = "failed"
            job.worker_token = None
            job.last_error = "Encrypted storage usage could not be verified. Retry PDF preparation after storage health is restored."
            job.updated_at = datetime.now(timezone.utc)
            db.commit()
    except Exception:
        db.rollback()
        if storage_write_attempted:
            try:
                invalidate_storage_inventory(db)
                db.commit()
            except Exception:
                db.rollback()
        job = db.scalar(
            select(DocumentPreparation).where(DocumentPreparation.device_id == device_id)
        )
        if job is not None and job.status == "processing" and job.worker_token == worker_token:
            job.status = "failed"
            job.worker_token = None
            job.last_error = "The server could not prepare all protected pages. Retry preparation from the Recipient app."
            job.updated_at = datetime.now(timezone.utc)
            db.commit()
    finally:
        if pdf_render_slot is not None:
            pdf_render_slot.release()
        if pdf_render_session is not None:
            try:
                await pdf_render_session.close()
            except Exception:
                # Worker cleanup must not prevent plaintext and DB cleanup.
                pass
        if plaintext_pdf is not None:
            plaintext_pdf[:] = b"\x00" * len(plaintext_pdf)
        db.close()
