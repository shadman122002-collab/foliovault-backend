"""Authenticated PDF preparation progress and retry endpoints."""

from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, BackgroundTasks, Depends, HTTPException, Request, status
from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.config import Settings, get_settings
from app.crypto import ensure_utc
from app.database import get_db
from app.models import DeviceBinding, DocumentPreparation, PreparedPage
from app.preparation import prepare_document_pages
from app.rate_limit import limiter
from app.schemas import DocumentPreparationStatus
from app.security import AuthorizedDeviceContext, require_authorized_device_with_pop


router = APIRouter()


PREPARATION_STALE_AFTER = timedelta(minutes=3)
PREPARATION_MAX_ATTEMPTS = 4


def _get_or_create_preparation(
    db: Session,
    device_id: str,
    document_id: str,
    total_pages: int,
    now: datetime,
) -> tuple[DocumentPreparation, bool]:
    """Create the per-device job once, recovering a concurrent unique-key winner."""
    existing = db.scalar(
        select(DocumentPreparation)
        .where(DocumentPreparation.device_id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if existing is not None:
        return existing, False

    candidate = DocumentPreparation(
        device_id=device_id,
        document_id=document_id,
        status="pending",
        total_pages=total_pages,
        prepared_pages=0,
        attempt_count=0,
        created_at=now,
        updated_at=now,
    )
    try:
        # A missing row cannot be locked. Use a savepoint around the unique
        # device_id insert so simultaneous first GET/retry calls can reload
        # the winning row without leaving the request transaction aborted.
        with db.begin_nested():
            db.add(candidate)
            db.flush()
        return candidate, True
    except IntegrityError as insert_error:
        existing = db.scalar(
            select(DocumentPreparation)
            .where(DocumentPreparation.device_id == device_id)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        if existing is None:
            raise insert_error
        return existing, False


def _fail_preparation_at_attempt_limit(item: DocumentPreparation, now: datetime) -> None:
    item.status = "failed"
    item.worker_token = None
    item.last_error = (
        "The preparation retry limit was reached after interrupted attempts. "
        "Contact the Owner before trying again."
    )
    item.updated_at = now


def _recover_cancelled_preparation(item: DocumentPreparation, now: datetime) -> bool:
    """Resume an Owner-unblocked job only while its bounded attempt budget remains."""
    if item.attempt_count >= PREPARATION_MAX_ATTEMPTS:
        _fail_preparation_at_attempt_limit(item, now)
        return False
    item.status = "pending"
    item.worker_token = None
    item.last_error = None
    item.updated_at = now
    return True


def _recover_stale_preparation(item: DocumentPreparation, now: datetime) -> str | None:
    """Return 'start' for a bounded stale retry, 'failed' at the attempt cap, or None."""
    if item.status not in {"processing", "pending"}:
        return None
    if ensure_utc(item.updated_at) >= now - PREPARATION_STALE_AFTER:
        return None
    if item.attempt_count >= PREPARATION_MAX_ATTEMPTS:
        _fail_preparation_at_attempt_limit(item, now)
        return "failed"
    if item.status == "processing":
        item.status = "pending"
    item.worker_token = None
    item.updated_at = now
    return "start"


def _status(item: DocumentPreparation) -> DocumentPreparationStatus:
    total = max(1, item.total_pages)
    prepared = min(item.prepared_pages, item.total_pages)
    return DocumentPreparationStatus(
        document_id=item.document_id,
        status=item.status,  # type: ignore[arg-type]
        total_pages=item.total_pages,
        prepared_pages=prepared,
        progress_percent=100 if item.status == "ready" else int((prepared * 100) / total),
        last_error=item.last_error,
        updated_at=ensure_utc(item.updated_at),
    )


@router.get(
    "/api/v1/documents/{document_id}/preparation",
    response_model=DocumentPreparationStatus,
)
@limiter.limit("60/minute")
def get_document_preparation(
    request: Request,
    document_id: str,
    background_tasks: BackgroundTasks,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )

    now = datetime.now(timezone.utc)
    item, created = _get_or_create_preparation(
        db, auth.device.id, document_id, auth.document.page_count, now,
    )
    should_start = created
    if created:
        db.commit()
        db.refresh(item)
    if item.status == "ready":
        actual_pages = db.scalar(
            select(func.count(PreparedPage.id)).where(
                PreparedPage.device_id == auth.device.id
            )
        ) or 0
        if actual_pages < item.total_pages:
            item.status = "failed"
            item.prepared_pages = actual_pages
            item.last_error = "Some encrypted prepared pages are missing. Retry server preparation."
            item.updated_at = now
            db.commit()
    if item.status in {"processing", "pending"}:
        recovery = _recover_stale_preparation(item, now)
        if recovery is not None:
            db.commit()
            should_start = recovery == "start"
    elif item.status == "cancelled" and not auth.device.is_revoked and auth.document.is_enabled:
        should_start = _recover_cancelled_preparation(item, now)
        db.commit()

    if should_start:
        background_tasks.add_task(prepare_document_pages, auth.device.id, document_id)

    return _status(item)


@router.post(
    "/api/v1/documents/{document_id}/preparation/retry",
    response_model=DocumentPreparationStatus,
)
@limiter.limit("5/hour")
def retry_document_preparation(
    request: Request,
    document_id: str,
    background_tasks: BackgroundTasks,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    if auth.device.is_revoked or not auth.document.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "PREPARATION_GRANT_INACTIVE", "message": "This document grant is not active."},
        )

    now = datetime.now(timezone.utc)
    item, created = _get_or_create_preparation(
        db, auth.device.id, document_id, auth.document.page_count, now,
    )
    if created:
        db.commit()
        db.refresh(item)
        background_tasks.add_task(prepare_document_pages, auth.device.id, document_id)
        return _status(item)
    if item.status == "ready":
        return _status(item)
    elif item.status in {"processing", "pending"} and ensure_utc(item.updated_at) >= now - PREPARATION_STALE_AFTER:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "PREPARATION_IN_PROGRESS", "message": "Page preparation is already running."},
        )
    elif item.attempt_count >= PREPARATION_MAX_ATTEMPTS:
        if item.status in {"processing", "pending", "cancelled"}:
            _fail_preparation_at_attempt_limit(item, now)
            db.commit()
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail={"code": "PREPARATION_RETRY_LIMIT", "message": "The preparation retry limit was reached. Contact the Owner or try again later."},
        )
    else:
        item.status = "pending"
        item.worker_token = None
        item.last_error = None
        item.updated_at = now

    db.commit()
    db.refresh(item)
    background_tasks.add_task(prepare_document_pages, auth.device.id, document_id)
    return _status(item)
