"""Authenticated PDF preparation progress and retry endpoints."""

from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, BackgroundTasks, Depends, HTTPException, Request, status
from sqlalchemy import func, select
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


def _fail_preparation_at_attempt_limit(item: DocumentPreparation, now: datetime) -> None:
    item.status = "failed"
    item.worker_token = None
    item.last_error = (
        "The preparation retry limit was reached after interrupted attempts. "
        "Contact the Owner before trying again."
    )
    item.updated_at = now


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
    item = db.scalar(
        select(DocumentPreparation).where(
            DocumentPreparation.device_id == auth.device.id
        )
    )
    should_start = False
    if item is not None and item.status == "ready":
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
    if item is None:
        item = DocumentPreparation(
            device_id=auth.device.id,
            document_id=document_id,
            status="pending",
            total_pages=auth.document.page_count,
            prepared_pages=0,
            attempt_count=0,
            created_at=now,
            updated_at=now,
        )
        db.add(item)
        db.commit()
        db.refresh(item)
        should_start = True
    elif item.status in {"processing", "pending"}:
        recovery = _recover_stale_preparation(item, now)
        if recovery is not None:
            db.commit()
            should_start = recovery == "start"
    elif item.status == "cancelled" and not auth.device.is_revoked and auth.document.is_enabled:
        item.status = "pending"
        item.worker_token = None
        item.last_error = None
        item.updated_at = now
        db.commit()
        should_start = True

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
    item = db.scalar(
        select(DocumentPreparation).where(
            DocumentPreparation.device_id == auth.device.id
        )
    )
    if item is None:
        item = DocumentPreparation(
            device_id=auth.device.id,
            document_id=document_id,
            status="pending",
            total_pages=auth.document.page_count,
            prepared_pages=0,
            attempt_count=0,
            created_at=now,
            updated_at=now,
        )
        db.add(item)
    elif item.status == "ready":
        return _status(item)
    elif item.status == "processing" and ensure_utc(item.updated_at) >= now - timedelta(minutes=3):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "PREPARATION_IN_PROGRESS", "message": "Page preparation is already running."},
        )
    elif item.attempt_count >= PREPARATION_MAX_ATTEMPTS:
        if item.status in {"processing", "pending"}:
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
