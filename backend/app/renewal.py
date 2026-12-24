from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException, Query, Request, status
from sqlalchemy import select, update
from sqlalchemy.orm import Session

from app.config import Settings, get_settings
from app.crypto import ensure_utc
from app.database import get_db
from app.models import DeviceBinding, Document, RenewalRequest, SecurityAuditEvent, VaultNotification
from app.rate_limit import limiter
from app.schemas import RenewalRequestItem, VaultNotificationInbox, VaultNotificationItem
from app.security import (
    AuthorizedDeviceContext,
    AuthorizedOwnerContext,
    require_authorized_device_with_pop,
    require_owner_session,
    ensure_device_not_banned,
    ensure_document_grant_not_banned,
    lock_device_key_policy,
)


router = APIRouter()


def renewal_access_window_or_raise(
    db: Session,
    device: DeviceBinding,
    document: Document,
    now: datetime,
    ttl_seconds: int,
) -> datetime:
    """Return the current approved access expiry or create a server-side Owner request."""
    # The authentication dependency commits its proof-of-possession transaction
    # before this helper runs. Reacquire the same key-policy lock here so a ban
    # that commits between authorization and renewal cannot leave a new request.
    lock_device_key_policy(db, device.key_fingerprint)
    ensure_device_not_banned(db, device.key_fingerprint, device.public_key_spki_b64)
    # Lock Document before DeviceBinding, matching global/document bans and
    # the signed token-exchange route. The device lock still serializes parallel
    # expired-token exchanges against the one-pending-request uniqueness rule.
    locked_document = db.scalar(
        select(Document)
        .where(Document.id == document.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if locked_document is None or not locked_document.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "RENEWAL_GRANT_INACTIVE",
                "message": "A revoked device or disabled document cannot be renewed.",
            },
        )
    document = locked_document
    locked_device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if locked_device is None or locked_device.is_revoked:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "RENEWAL_GRANT_INACTIVE",
                "message": "A revoked device or disabled document cannot be renewed.",
            },
        )
    device = locked_device
    ensure_device_not_banned(db, device.key_fingerprint, device.public_key_spki_b64)
    ensure_document_grant_not_banned(device, document)
    current_expiry = (
        ensure_utc(device.access_expires_at)
        if device.access_expires_at is not None
        else ensure_utc(device.created_at) + timedelta(seconds=ttl_seconds)
    )
    if device.access_expires_at is None:
        device.access_expires_at = current_expiry
    if now < current_expiry:
        return current_expiry

    latest = db.scalar(
        select(RenewalRequest)
        .where(RenewalRequest.device_id == device.id)
        .order_by(RenewalRequest.requested_at.desc())
        .limit(1)
    )
    if latest is not None and latest.status == "pending":
        if ensure_utc(latest.decision_deadline) > now:
            db.commit()
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail={
                    "code": "OWNER_APPROVAL_PENDING",
                    "message": "Your 24-hour renewal request is waiting for the Owner. Access remains locked until the Owner decides.",
                },
            )
        latest.status = "expired"
        db.add(SecurityAuditEvent(
            event_type="RENEWAL_REQUEST_EXPIRED",
            subject_type="renewal_request",
            subject_id=latest.id,
            key_fingerprint=device.key_fingerprint,
            reason="The Owner decision window elapsed without a decision.",
            created_at=now,
        ))

    if (
        latest is not None
        and latest.status == "denied"
        and latest.decided_at is not None
        and now < ensure_utc(latest.decided_at) + timedelta(seconds=ttl_seconds)
    ):
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "OWNER_APPROVAL_DENIED",
                "message": "The Owner declined the latest renewal request. Contact the Owner before requesting access again.",
            },
        )

    request_record = RenewalRequest(
        device_id=device.id,
        document_id=document.id,
        status="pending",
        requested_at=now,
        decision_deadline=now + timedelta(seconds=ttl_seconds),
    )
    db.add(request_record)
    db.flush()
    db.add(SecurityAuditEvent(
        event_type="RENEWAL_REQUESTED",
        subject_type="renewal_request",
        subject_id=request_record.id,
        key_fingerprint=device.key_fingerprint,
        reason="Recipient requested renewal after the approved access window expired.",
        created_at=now,
    ))
    db.add(
        VaultNotification(
            device_id=device.id,
            audience="owner",
            notification_type="RENEWAL_REQUESTED",
            title="24-hour access renewal requested",
            body=f"{device.device_label} requested another access period for {document.title} ({document.recipient_label}).",
            related_id=request_record.id,
            created_at=now,
        )
    )
    db.commit()
    raise HTTPException(
        status_code=status.HTTP_403_FORBIDDEN,
        detail={
            "code": "OWNER_APPROVAL_REQUIRED",
            "message": "Your 24-hour access period has ended. A renewal request was sent to the Owner; wait for an approval before opening this document.",
        },
    )


def _renewal_item(db: Session, item: RenewalRequest) -> RenewalRequestItem | None:
    device = db.get(DeviceBinding, item.device_id)
    if device is None or device.id != item.device_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "RENEWAL_GRANT_NOT_FOUND", "message": "The document grant no longer exists."},
        )
    document = db.get(Document, item.document_id)
    if device is None or document is None:
        return None
    return RenewalRequestItem(
        id=item.id,
        document_id=document.id,
        document_title=document.title,
        recipient_label=document.recipient_label,
        device_id=device.id,
        device_label=device.device_label,
        key_fingerprint=device.key_fingerprint,
        status=item.status,  # type: ignore[arg-type]
        requested_at=ensure_utc(item.requested_at),
        decision_deadline=ensure_utc(item.decision_deadline),
        decided_at=ensure_utc(item.decided_at) if item.decided_at else None,
        approved_until=ensure_utc(item.approved_until) if item.approved_until else None,
    )


def _notification_item(item: VaultNotification) -> VaultNotificationItem:
    return VaultNotificationItem(
        id=item.id,
        device_id=item.device_id,
        audience=item.audience,  # type: ignore[arg-type]
        notification_type=item.notification_type,
        title=item.title,
        body=item.body,
        related_id=item.related_id,
        is_read=item.read_at is not None,
        created_at=ensure_utc(item.created_at),
    )


@router.get("/api/v1/owner/renewal-requests", response_model=list[RenewalRequestItem])
@limiter.limit("60/minute")
def owner_renewal_requests(
    request: Request,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    now = datetime.now(timezone.utc)
    pending = db.scalars(
        select(RenewalRequest)
        .where(RenewalRequest.status == "pending")
        .order_by(RenewalRequest.requested_at.asc())
        .limit(100)
    ).all()
    changed = False
    expired_ids: list[str] = []
    items = []
    for item in pending:
        if ensure_utc(item.decision_deadline) <= now:
            expired = db.execute(
                update(RenewalRequest)
                .where(
                    RenewalRequest.id == item.id,
                    RenewalRequest.status == "pending",
                    RenewalRequest.decision_deadline <= now,
                )
                .values(status="expired")
            )
            if expired.rowcount == 1:
                changed = True
                expired_ids.append(item.id)
            continue
        converted = _renewal_item(db, item)
        if converted is not None:
            items.append(converted)
    if changed:
        for expired_id in expired_ids:
            db.add(SecurityAuditEvent(
                event_type="RENEWAL_REQUEST_EXPIRED",
                subject_type="renewal_request",
                subject_id=expired_id,
                reason="The Owner decision window elapsed without a decision.",
                created_at=now,
            ))
        db.commit()
    return items


def _decide_renewal(
    request_id: str,
    approve: bool,
    owner: AuthorizedOwnerContext,
    db: Session,
    settings: Settings,
) -> RenewalRequestItem:
    candidate = db.get(RenewalRequest, request_id)
    if candidate is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "RENEWAL_REQUEST_NOT_FOUND", "message": "Renewal request was not found."},
        )
    # Match the global lock order used by token renewal and security bans:
    # Document -> DeviceBinding -> RenewalRequest.
    document = db.scalar(
        select(Document)
        .where(Document.id == candidate.document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == candidate.device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    item = db.scalar(
        select(RenewalRequest)
        .where(RenewalRequest.id == request_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if item is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "RENEWAL_REQUEST_NOT_FOUND", "message": "Renewal request was not found."},
        )
    now = datetime.now(timezone.utc)
    if item.status != "pending":
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "RENEWAL_ALREADY_DECIDED", "message": "This renewal request is no longer pending."},
        )
    if ensure_utc(item.decision_deadline) <= now:
        item.status = "expired"
        db.add(SecurityAuditEvent(
            event_type="RENEWAL_REQUEST_EXPIRED",
            subject_type="renewal_request",
            subject_id=item.id,
            key_fingerprint=device.key_fingerprint if device is not None else None,
            reason="The Owner attempted to decide after the request deadline.",
            owner_session_id=owner.session.id,
            created_at=now,
        ))
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_410_GONE,
            detail={"code": "RENEWAL_REQUEST_EXPIRED", "message": "The 24-hour decision window for this request has expired."},
        )
    # Reuse the DeviceBinding row already locked above.
    if device is None or device.id != item.device_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "RENEWAL_GRANT_NOT_FOUND", "message": "The document grant no longer exists."},
        )
    # Reuse the Document row locked before the RenewalRequest row.
    if document is None or document.id != item.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "RENEWAL_GRANT_NOT_FOUND", "message": "The document grant no longer exists."},
        )
    ensure_device_not_banned(db, device.key_fingerprint, device.public_key_spki_b64)
    ensure_document_grant_not_banned(device, document)
    if device.is_revoked or not document.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "RENEWAL_GRANT_INACTIVE", "message": "A revoked device or disabled document cannot be renewed."},
        )

    item.status = "approved" if approve else "denied"
    item.decided_at = now
    db.add(SecurityAuditEvent(
        event_type="RENEWAL_APPROVED" if approve else "RENEWAL_DENIED",
        subject_type="renewal_request",
        subject_id=item.id,
        key_fingerprint=device.key_fingerprint,
        reason="Owner approved the renewal." if approve else "Owner denied the renewal.",
        owner_session_id=owner.session.id,
        created_at=now,
    ))
    item.decided_by_owner_session_id = owner.session.id
    request_notification = db.scalar(
        select(VaultNotification).where(
            VaultNotification.related_id == item.id,
            VaultNotification.audience == "owner",
            VaultNotification.notification_type == "RENEWAL_REQUESTED",
        )
    )
    if request_notification is not None and request_notification.read_at is None:
        request_notification.read_at = now
    if approve:
        item.approved_until = now + timedelta(seconds=settings.TOKEN_TTL_SECONDS)
        device.access_expires_at = item.approved_until
    db.add(
        VaultNotification(
            device_id=device.id,
            audience="recipient",
            notification_type="RENEWAL_APPROVED" if approve else "RENEWAL_DENIED",
            title="24-hour access renewal approved" if approve else "24-hour access renewal declined",
            body=(
                f"The Owner approved another access period for {document.title}."
                if approve
                else f"The Owner declined the renewal request for {document.title}. Contact the Owner for next steps."
            ),
            related_id=item.id,
            created_at=now,
        )
    )
    db.commit()
    db.refresh(item)
    converted = _renewal_item(db, item)
    if converted is None:
        raise HTTPException(status_code=500, detail={"code": "RENEWAL_RESPONSE_FAILED", "message": "Renewal decision was saved but could not be read back."})
    return converted


@router.post("/api/v1/owner/renewal-requests/{request_id}/approve", response_model=RenewalRequestItem)
@limiter.limit("30/minute")
def owner_approve_renewal(
    request: Request,
    request_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    return _decide_renewal(request_id, True, owner, db, settings)


@router.post("/api/v1/owner/renewal-requests/{request_id}/deny", response_model=RenewalRequestItem)
@limiter.limit("30/minute")
def owner_deny_renewal(
    request: Request,
    request_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    return _decide_renewal(request_id, False, owner, db, settings)


@router.get("/api/v1/owner/notifications", response_model=VaultNotificationInbox)
@limiter.limit("60/minute")
def owner_notifications(
    request: Request,
    limit: int = Query(default=50, ge=1, le=100),
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    items = db.scalars(
        select(VaultNotification)
        .where(VaultNotification.audience == "owner")
        .order_by(VaultNotification.created_at.desc())
        .limit(limit)
    ).all()
    return VaultNotificationInbox(items=[_notification_item(item) for item in items])


@router.post("/api/v1/owner/notifications/{notification_id}/read", response_model=VaultNotificationItem)
@limiter.limit("60/minute")
def owner_mark_notification_read(
    request: Request,
    notification_id: str,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    item = db.get(VaultNotification, notification_id)
    if item is None or item.audience != "owner":
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "NOTIFICATION_NOT_FOUND", "message": "Notification was not found."},
        )
    item.read_at = datetime.now(timezone.utc)
    db.commit()
    db.refresh(item)
    return _notification_item(item)


@router.get("/api/v1/documents/{document_id}/notifications", response_model=VaultNotificationInbox)
@limiter.limit("60/minute")
def recipient_notifications(
    request: Request,
    document_id: str,
    limit: int = Query(default=50, ge=1, le=100),
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    items = db.scalars(
        select(VaultNotification)
        .where(
            VaultNotification.device_id == auth.device.id,
            VaultNotification.audience == "recipient",
        )
        .order_by(VaultNotification.created_at.desc())
        .limit(limit)
    ).all()
    return VaultNotificationInbox(items=[_notification_item(item) for item in items])


@router.post("/api/v1/documents/{document_id}/notifications/{notification_id}/read", response_model=VaultNotificationItem)
@limiter.limit("60/minute")
def recipient_mark_notification_read(
    request: Request,
    document_id: str,
    notification_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    item = db.get(VaultNotification, notification_id)
    if item is None or item.device_id != auth.device.id or item.audience != "recipient":
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "NOTIFICATION_NOT_FOUND", "message": "Notification was not found."},
        )
    item.read_at = datetime.now(timezone.utc)
    db.commit()
    db.refresh(item)
    return _notification_item(item)
