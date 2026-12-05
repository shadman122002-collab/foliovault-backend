from contextlib import asynccontextmanager
import asyncio
from datetime import datetime, timedelta, timezone
import secrets
import uuid

from fastapi import BackgroundTasks, Depends, FastAPI, File, Form, HTTPException, Request, Response, UploadFile, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from slowapi import Limiter, _rate_limit_exceeded_handler
from slowapi.errors import RateLimitExceeded
from slowapi.util import get_remote_address
from sqlalchemy import select, text, update
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.dialects.sqlite import insert as sqlite_insert
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.config import Settings, get_settings
from app.crypto import (
    build_challenge_signing_payload,
    build_fcm_token_registration_payload,
    decrypt_pdf_envelope,
    encrypt_pdf_envelope,
    ensure_utc,
    generate_activation_code,
    generate_activation_ref,
    hash_activation_code,
    hash_owner_secret,
    hash_session_token,
    encrypt_fcm_token,
    issue_access_token,
    parse_and_validate_ec_p256_public_key,
    verify_ecdsa_p256_signature,
    verify_owner_secret,
)
from app.database import Base, SessionLocal, engine, get_db
from app.chat_models import CapturePolicyState, ChatConversation, ChatMessage, ChatMessageRequest, ChatModerationState, DevicePolicyState
from app.chat_moderation import has_prohibited_language
from app.models import (
    AccessEvent,
    ActivationCode,
    AuthChallenge,
    DeviceBinding,
    Document,
    Folder,
    RenewalRequest,
    AppNotification,
    OwnerCredential,
    OwnerSession,
    RecipientGrant,
    PdfPreparation,
    FcmDeviceToken,
    OwnerFcmToken,
    ReaderPresence,
    ScheduledAccessNotification,
)
from app.renderer import (
    _cache_decrypted_pdf,
    get_cached_decrypted_pdf,
    get_cached_watermarked_page_png,
    cache_watermarked_page_png,
    inspect_pdf_page_count,
    purge_document_page_cache,
    purge_watermarked_page_cache,
    render_watermarked_page_png,
)
from app.schemas import (
    ActivateRequest,
    ActivateResponse,
    ActivationStatusSummary,
    ChallengeRequest,
    ChallengeResponse,
    DeviceSummary,
    DocumentMetaResponse,
    PdfPreparationStatusResponse,
    GenerateActivationCodeResponse,
    HealthResponse,
    OwnerActionResponse,
    OwnerDocumentItem,
    OwnerDocumentUploadResponse,
    OwnerStorageInventoryResponse,
    OwnerStorageObject,
    DeleteStorageObjectRequest,
    OwnerAccessEventItem,
    OwnerAccessHistoryResponse,
    OwnerAccessHistoryClearResponse,
    OwnerGrantItem,
    CreateRecipientGrantRequest,
    OwnerLoginRequest,
    FolderCreateRequest,
    FolderRenameRequest,
    FolderDocumentMoveRequest,
    FolderAssignRecipientRequest,
    RenewalRequestItem,
    RenewalDecisionRequest,
    AppNotificationItem,
    OwnerRotateRequest,
    OwnerSessionResponse,
    TokenExchangeRequest,
    TokenExchangeResponse,
    UpdateDocumentAccessRequest,
    RecipientChatRequestCreate,
    ChatReportRequest,
    ChatRequestDecision,
    ChatRequestItem,
    ChatMessageCreate,
    ChatMessageDecision,
    ChatMessageItem,
    ChatPresenceResponse,
    FcmTokenRegistrationRequest,
    FcmTokenChallengeRegistrationRequest,
    ReaderPresenceRequest,
)
from app.security import (
    AuthorizedDeviceContext,
    AuthorizedOwnerContext,
    ensure_owner_bootstrap_if_empty,
    require_authorized_device_with_pop,
    require_owner_session,
    ensure_device_not_banned,
)
from app.storage import get_blob_store
from app.push_delivery import send_notification_to_grant, send_notification_to_owner
from app.pdf_preparation import (
    decrypt_prepared_page,
    is_pdf_preparation_running,
    prepared_page_blob_key,
    purge_prepared_pages,
    start_pdf_preparation,
)





def _record_access_event(
    db: Session,
    event_type: str,
    document: Document,
    grant: RecipientGrant | None = None,
    device: DeviceBinding | None = None,
) -> None:
    """Store a low-sensitivity audit snapshot without changing authorization state."""
    db.add(
        AccessEvent(
            document_id=document.id,
            document_title=document.title,
            recipient_label=grant.recipient_label if grant else document.recipient_label,
            event_type=event_type,
            device_id=device.id if device else None,
            device_label=device.device_label if device else None,
            activation_ref=device.activation_ref if device else None,
            created_at=datetime.now(timezone.utc),
        )
    )



def _schedule_access_expiry_notifications(
    db: Session,
    grant: RecipientGrant,
    device: DeviceBinding,
    document: Document,
    now: datetime | None = None,
) -> None:
    """Persist deduplicated 10m, 5m and expiry events for this exact grant expiry."""
    current = ensure_utc(now or datetime.now(timezone.utc))
    expiry = ensure_utc(device.access_expires_at)
    schedule = (
        ("ACCESS_EXPIRING_10M", timedelta(minutes=10)),
        ("ACCESS_EXPIRING_5M", timedelta(minutes=5)),
        ("ACCESS_EXPIRED", timedelta(0)),
    )
    expiry_key = expiry.isoformat()
    for notification_type, offset in schedule:
        dedupe_key = f"{device.id}:{expiry_key}:{notification_type}"
        exists = db.scalar(
            select(ScheduledAccessNotification.id).where(
                ScheduledAccessNotification.dedupe_key == dedupe_key
            )
        )
        if exists:
            continue
        db.add(
            ScheduledAccessNotification(
                grant_id=grant.id,
                device_id=device.id,
                document_id=document.id,
                notification_type=notification_type,
                dedupe_key=dedupe_key,
                expected_access_expires_at=expiry,
                scheduled_at=max(current, expiry - offset),
                status="pending",
                attempts=0,
                created_at=current,
            )
        )


settings_init = get_settings()
limiter = Limiter(key_func=get_remote_address, enabled=settings_init.RATE_LIMIT_ENABLED)


def validate_production_configuration(settings: Settings) -> None:
    """Fail closed instead of silently running production on SQLite or local disk."""
    if not settings.ENV.lower() == "production":
        return

    if not settings.normalized_database_url.startswith("postgresql+psycopg://"):
        raise RuntimeError("Production DATABASE_URL must point to PostgreSQL via psycopg.")

    storage_backend = settings.STORAGE_BACKEND.lower()
    if storage_backend not in {"neon", "neon_object_storage", "object-storage", "r2"}:
        raise RuntimeError("Production STORAGE_BACKEND must be 'neon' or 'r2'; local storage is not persistent.")

    # Accessing these properties validates presence, format, and minimum key material.
    _ = settings.master_key_bytes
    _ = settings.activation_pepper_bytes
    _ = settings.token_signing_secret
    # Constructing the adapter validates the required provider credentials without uploading data.
    get_blob_store(settings)


@asynccontextmanager
async def lifespan(_: FastAPI):
    settings = get_settings()
    validate_production_configuration(settings)
    if settings.ENV.lower() in {"development", "test"}:
        Base.metadata.create_all(bind=engine)
    with SessionLocal() as db:
        owner_credential = ensure_owner_bootstrap_if_empty(db, settings)
        if settings.ENV.lower() == "production" and owner_credential is None:
            raise RuntimeError(
                "No active Owner Console credential exists. Configure OWNER_BOOTSTRAP_SECRET "
                "for first startup or verify the existing owner credential in PostgreSQL."
            )
    yield


app = FastAPI(
    title="FolioVault Cloud API",
    version="2.0.0",
    docs_url="/docs" if settings_init.ENV.lower() != "production" else None,
    redoc_url=None,
    lifespan=lifespan,
)

app.state.limiter = limiter
app.add_exception_handler(RateLimitExceeded, _rate_limit_exceeded_handler)

cors_origins = [o.strip() for o in settings_init.CORS_ORIGINS.split(",") if o.strip()]
if cors_origins:
    app.add_middleware(
        CORSMiddleware,
        allow_origins=cors_origins,
        allow_methods=["GET", "POST", "PATCH", "DELETE"],
        allow_headers=[
            "Authorization",
            "Content-Type",
            "X-Device-Id",
            "X-Request-Timestamp",
            "X-Request-Nonce",
            "X-Request-Signature",
        ],
    )


@app.exception_handler(Exception)
async def safe_unhandled_exception_handler(_: Request, __: Exception):
    return JSONResponse(
        status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
        content={"detail": {"code": "INTERNAL_ERROR", "message": "An unexpected server error occurred."}},
    )


@app.post("/api/v1/owner/storage-check")
@limiter.limit("3/hour")
def owner_storage_check(
    request: Request,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    settings: Settings = Depends(get_settings),
):
    """Verify object-storage upload, read-back, and cleanup for the owner."""
    store = get_blob_store(settings)
    blob_key = f"healthchecks/foliovault-{uuid.uuid4().hex}.bin"
    payload = b"FolioVault private storage healthcheck v1"

    try:
        store.put_encrypted_blob(blob_key, payload)
        if store.get_encrypted_blob(blob_key) != payload:
            raise ValueError("Storage read-back did not match.")
    except Exception:
        try:
            store.delete_encrypted_blob(blob_key)
        except Exception:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail={
                    "code": "STORAGE_CLEANUP_FAILED",
                    "message": "Storage verification failed and cleanup could not be confirmed.",
                },
            )
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "STORAGE_CHECK_FAILED",
                "message": "Object storage upload or read-back verification failed.",
            },
        )

    try:
        store.delete_encrypted_blob(blob_key)
    except Exception:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "STORAGE_CLEANUP_FAILED",
                "message": "Storage verification passed, but test-object cleanup failed.",
            },
        )

    return {
        "status": "ok",
        "storage_backend": settings.STORAGE_BACKEND,
        "round_trip": "passed",
        "cleanup": "passed",
    }








@app.get(
    "/api/v1/owner/folders",
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def owner_list_folders(request: Request, db: Session = Depends(get_db)):
    """Return Folder inventory using bounded batch queries for documents, grants and devices."""
    folders = db.scalars(select(Folder).order_by(Folder.created_at.desc())).all()
    folder_ids = [folder.id for folder in folders]
    documents = (
        db.scalars(
            select(Document)
            .where(Document.folder_id.in_(folder_ids))
            .order_by(Document.created_at.desc())
        ).all()
        if folder_ids else []
    )
    documents_by_folder: dict[str, list[Document]] = {}
    for doc in documents:
        if doc.folder_id is not None:
            documents_by_folder.setdefault(doc.folder_id, []).append(doc)

    document_ids = [doc.id for doc in documents]
    grants = (
        db.scalars(
            select(RecipientGrant)
            .where(RecipientGrant.document_id.in_(document_ids))
            .order_by(RecipientGrant.created_at.asc())
        ).all()
        if document_ids else []
    )
    grants_by_document: dict[str, list[RecipientGrant]] = {}
    for grant in grants:
        grants_by_document.setdefault(grant.document_id, []).append(grant)

    grant_ids = [grant.id for grant in grants]
    devices = (
        db.scalars(
            select(DeviceBinding)
            .where(DeviceBinding.grant_id.in_(grant_ids))
            .order_by(DeviceBinding.created_at.desc())
        ).all()
        if grant_ids else []
    )
    devices_by_grant: dict[str, list[DeviceBinding]] = {}
    for device in devices:
        devices_by_grant.setdefault(device.grant_id, []).append(device)

    result = []
    for folder in folders:
        pdf_items = []
        for doc in documents_by_folder.get(folder.id, []):
            grant_items = [
                {
                    "grant_id": grant.id,
                    "recipient_label": grant.recipient_label,
                    "is_revoked": grant.is_revoked,
                    "devices": [
                        {
                            "device_id": device.id,
                            "device_label": device.device_label,
                            "is_revoked": device.is_revoked,
                            "access_expires_at": ensure_utc(device.access_expires_at),
                        }
                        for device in devices_by_grant.get(grant.id, [])
                    ],
                }
                for grant in grants_by_document.get(doc.id, [])
            ]
            pdf_items.append(
                {
                    "document_id": doc.id,
                    "title": doc.title,
                    "file_size_bytes": doc.file_size_bytes,
                    "page_count": doc.page_count,
                    "is_enabled": doc.is_enabled,
                    "grants": grant_items,
                }
            )
        result.append(
            {
                "folder_id": folder.id,
                "name": folder.name,
                "created_at": ensure_utc(folder.created_at),
                "updated_at": ensure_utc(folder.updated_at),
                "pdf_count": len(pdf_items),
                "documents": pdf_items,
            }
        )
    return result


@app.post(
    "/api/v1/owner/folders",
    status_code=status.HTTP_201_CREATED,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("30/hour")
def owner_create_folder(request: Request, body: FolderCreateRequest, db: Session = Depends(get_db)):
    name = body.name.strip()
    if not name:
        raise HTTPException(status_code=400, detail={"code": "INVALID_FOLDER_NAME", "message": "Folder name cannot be blank."})
    if db.scalar(select(Folder.id).where(Folder.name == name)):
        raise HTTPException(status_code=409, detail={"code": "FOLDER_NAME_EXISTS", "message": "A Folder with this name already exists."})
    folder = Folder(name=name)
    db.add(folder)
    try:
        db.commit()
        db.refresh(folder)
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=409,
            detail={"code": "FOLDER_NAME_EXISTS", "message": "A Folder with this name already exists."},
        )
    return {"folder_id": folder.id, "name": folder.name, "pdf_count": 0, "created_at": ensure_utc(folder.created_at)}


@app.patch(
    "/api/v1/owner/folders/{folder_id}",
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def owner_rename_folder(request: Request, folder_id: str, body: FolderRenameRequest, db: Session = Depends(get_db)):
    folder = db.get(Folder, folder_id)
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    name = body.name.strip()
    if not name:
        raise HTTPException(status_code=400, detail={"code": "INVALID_FOLDER_NAME", "message": "Folder name cannot be blank."})
    duplicate = db.scalar(select(Folder.id).where(Folder.name == name, Folder.id != folder.id))
    if duplicate:
        raise HTTPException(status_code=409, detail={"code": "FOLDER_NAME_EXISTS", "message": "A Folder with this name already exists."})
    folder.name = name
    folder.updated_at = datetime.now(timezone.utc)
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=409,
            detail={"code": "FOLDER_NAME_EXISTS", "message": "A Folder with this name already exists."},
        )
    return {"folder_id": folder.id, "name": folder.name, "updated_at": ensure_utc(folder.updated_at)}


@app.patch(
    "/api/v1/owner/folders/{folder_id}/documents/{document_id}",
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def owner_move_document_to_folder(
    request: Request,
    folder_id: str,
    document_id: str,
    db: Session = Depends(get_db),
):
    folder = db.get(Folder, folder_id)
    doc = db.get(Document, document_id)
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    if doc is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    doc.folder_id = folder.id
    db.commit()
    return {"status": "document_added_to_folder", "folder_id": folder.id, "document_id": doc.id}


@app.post(
    "/api/v1/owner/folders/{folder_id}/assign-recipient",
    status_code=status.HTTP_201_CREATED,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("20/hour")
def owner_assign_folder_to_recipient(
    request: Request,
    folder_id: str,
    body: FolderAssignRecipientRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Create a separate device-bound grant and activation code for each PDF in a Folder."""
    folder = db.get(Folder, folder_id)
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    recipient_label = body.recipient_label.strip()
    if not recipient_label:
        raise HTTPException(status_code=400, detail={"code": "INVALID_RECIPIENT", "message": "Recipient name cannot be blank."})
    docs = db.scalars(select(Document).where(Document.folder_id == folder.id).order_by(Document.created_at)).all()
    if not docs:
        raise HTTPException(status_code=409, detail={"code": "FOLDER_EMPTY", "message": "Add at least one PDF before assigning this Folder."})
    if any(not doc.is_enabled for doc in docs):
        raise HTTPException(status_code=409, detail={"code": "FOLDER_HAS_DISABLED_PDF", "message": "Enable all PDFs before assigning this Folder."})
    issued = []
    try:
        for doc in docs:
            grant = RecipientGrant(document_id=doc.id, recipient_label=recipient_label)
            db.add(grant)
            db.flush()
            code = _create_activation_code(db, doc, grant, settings, commit=False)
            issued.append({
                "document_id": doc.id,
                "title": doc.title,
                "grant_id": code.grant_id,
                "activation_ref": code.activation_ref,
                "activation_code": code.activation_code,
                "expires_at": code.expires_at,
            })
        # All per-PDF grants and activation codes are committed as one folder assignment.
        db.commit()
    except Exception:
        db.rollback()
        raise
    return {"folder_id": folder.id, "folder_name": folder.name, "recipient_label": recipient_label, "assigned_pdf_count": len(issued), "pdfs": issued}


@app.delete(
    "/api/v1/owner/folders/{folder_id}/documents/{document_id}",
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def owner_remove_document_from_folder(
    request: Request,
    folder_id: str,
    document_id: str,
    db: Session = Depends(get_db),
):
    folder = db.get(Folder, folder_id)
    doc = db.get(Document, document_id)
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    if doc is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    if doc.folder_id != folder.id:
        raise HTTPException(status_code=409, detail={"code": "DOCUMENT_NOT_IN_FOLDER", "message": "PDF is not in this Folder."})
    doc.folder_id = None
    db.commit()
    return {"status": "document_removed_from_folder", "folder_id": folder.id, "document_id": doc.id}


@app.delete(
    "/api/v1/owner/folders/{folder_id}",
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("20/hour")
def owner_delete_folder(request: Request, folder_id: str, db: Session = Depends(get_db)):
    """Delete only the Folder container; preserve its PDFs and grants by unassigning them."""
    folder = db.get(Folder, folder_id)
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    documents = db.scalars(select(Document).where(Document.folder_id == folder.id)).all()
    for doc in documents:
        doc.folder_id = None
    db.delete(folder)
    db.commit()
    return {"status": "folder_deleted", "unassigned_document_count": len(documents)}


@app.get("/api/v1/recipient/folders")
@limiter.limit("60/minute")
def recipient_list_assigned_folders(
    request: Request,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    """List only Folder PDFs granted to this recipient and bound to this same device key."""
    now = datetime.now(timezone.utc)
    rows = db.execute(
        select(Folder, Document, RecipientGrant, DeviceBinding)
        .join(Document, Document.folder_id == Folder.id)
        .join(RecipientGrant, RecipientGrant.document_id == Document.id)
        .join(DeviceBinding, DeviceBinding.grant_id == RecipientGrant.id)
        .where(
            RecipientGrant.recipient_label == auth.grant.recipient_label,
            RecipientGrant.is_revoked.is_(False),
            Document.is_enabled.is_(True),
            DeviceBinding.is_revoked.is_(False),
            DeviceBinding.key_fingerprint == auth.device.key_fingerprint,
            DeviceBinding.access_expires_at > now,
        )
        .order_by(Folder.created_at.desc(), Document.created_at.desc())
    ).all()
    grouped = {}
    for folder, doc, grant, device in rows:
        item = grouped.setdefault(folder.id, {
            "folder_id": folder.id,
            "name": folder.name,
            "pdf_count": 0,
            "documents": [],
        })
        item["pdf_count"] += 1
        item["documents"].append({
            "document_id": doc.id,
            "title": doc.title,
            "file_size_bytes": doc.file_size_bytes,
            "page_count": doc.page_count,
            "activation_ref": device.activation_ref,
            "access_expires_at": ensure_utc(device.access_expires_at),
        })
    return list(grouped.values())


@app.get(
    "/api/v1/owner/renewal-requests",
    response_model=list[RenewalRequestItem],
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def owner_list_renewal_requests(request: Request, db: Session = Depends(get_db)):
    rows = db.execute(
        select(RenewalRequest, RecipientGrant, Document, DeviceBinding)
        .join(RecipientGrant, RecipientGrant.id == RenewalRequest.grant_id)
        .join(Document, Document.id == RecipientGrant.document_id)
        .join(DeviceBinding, DeviceBinding.id == RenewalRequest.device_id)
        .where(RenewalRequest.status == "PENDING")
        .order_by(RenewalRequest.requested_at.asc())
    ).all()
    return [
        RenewalRequestItem(
            request_id=item.id,
            grant_id=grant.id,
            document_id=doc.id,
            document_title=doc.title,
            recipient_label=grant.recipient_label,
            device_id=device.id,
            device_label=device.device_label,
            status=item.status,
            requested_at=ensure_utc(item.requested_at),
        )
        for item, grant, doc, device in rows
    ]


@app.post(
    "/api/v1/owner/renewal-requests/{request_id}/decision",
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("30/hour")
def owner_decide_renewal_request(
    request: Request,
    request_id: str,
    body: RenewalDecisionRequest,
    background_tasks: BackgroundTasks,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    item = db.get(RenewalRequest, request_id)
    if item is None:
        raise HTTPException(status_code=404, detail={"code": "RENEWAL_REQUEST_NOT_FOUND", "message": "Renewal request not found."})
    if item.status != "PENDING":
        raise HTTPException(status_code=409, detail={"code": "RENEWAL_ALREADY_DECIDED", "message": "This renewal request has already been decided."})
    grant = db.get(RecipientGrant, item.grant_id)
    device = db.get(DeviceBinding, item.device_id)
    doc = db.get(Document, grant.document_id) if grant is not None else None
    if grant is None or device is None or doc is None or grant.is_revoked or device.is_revoked or not doc.is_enabled:
        item.status = "REJECTED"
        item.decided_by = "OWNER"
        item.decided_at = datetime.now(timezone.utc)
        db.add(AppNotification(
            recipient_role="RECIPIENT",
            recipient_id=item.grant_id,
            notification_type="RENEWAL_REJECTED",
            title="Access renewal declined",
            body="The Owner declined this renewal. Contact the Owner for further access.",
            related_id=item.id,
        ))
        if doc is not None:
            _record_access_event(db, "renewal_rejected", doc, grant, device)
        db.commit()
        background_tasks.add_task(
            send_notification_to_grant,
            item.grant_id,
            title="Access renewal declined",
            body="The Owner declined this renewal. Contact the Owner for further access.",
            notification_type="RENEWAL_REJECTED",
            related_id=item.id,
            settings=settings,
        )
        return {"status": "REJECTED"}

    now = datetime.now(timezone.utc)
    item.status = "APPROVED" if body.approve else "REJECTED"
    item.decided_by = "OWNER"
    item.decided_at = now
    if body.approve:
        device.access_expires_at = now + timedelta(hours=24)
        _schedule_access_expiry_notifications(db, grant, device, doc, now)
        _record_access_event(db, "renewal_approved", doc, grant, device)
        title = "Access renewal approved"
        message = "The Owner approved your renewal. Reopen the document to securely renew its access token."
        notification_type = "RENEWAL_APPROVED"
    else:
        _record_access_event(db, "renewal_rejected", doc, grant, device)
        title = "Access renewal declined"
        message = "The Owner declined this renewal. Contact the Owner for further access."
        notification_type = "RENEWAL_REJECTED"
    db.add(AppNotification(
        recipient_role="RECIPIENT",
        recipient_id=grant.id,
        notification_type=notification_type,
        title=title,
        body=message,
        related_id=item.id,
    ))
    db.commit()
    background_tasks.add_task(
        send_notification_to_grant,
        grant.id,
        title=title,
        body=message,
        notification_type=notification_type,
        related_id=item.id,
        settings=settings,
    )
    return {"status": item.status, "access_expires_at": ensure_utc(device.access_expires_at)}


@app.get(
    "/api/v1/owner/notifications",
    response_model=list[AppNotificationItem],
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def owner_list_notifications(request: Request, limit: int = 30, db: Session = Depends(get_db)):
    bounded = max(1, min(limit, 100))
    items = db.scalars(
        select(AppNotification)
        .where(AppNotification.recipient_role == "OWNER")
        .order_by(AppNotification.created_at.desc())
        .limit(bounded)
    ).all()
    return [
        AppNotificationItem(
            notification_id=item.id,
            recipient_id=item.recipient_id,
            notification_type=item.notification_type,
            title=item.title,
            body=item.body,
            related_id=item.related_id,
            is_read=item.is_read,
            created_at=ensure_utc(item.created_at),
        )
        for item in items
    ]


@app.post(
    "/api/v1/owner/notifications/{notification_id}/read",
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def owner_mark_notification_read(request: Request, notification_id: str, db: Session = Depends(get_db)):
    item = db.get(AppNotification, notification_id)
    if item is None or item.recipient_role != "OWNER":
        raise HTTPException(status_code=404, detail={"code": "NOTIFICATION_NOT_FOUND", "message": "Notification not found."})
    item.is_read = True
    db.commit()
    return {"status": "read"}




@app.post("/api/v1/recipient/reader-presence", status_code=status.HTTP_200_OK)
@limiter.limit("120/minute")
def recipient_update_reader_presence(
    request: Request,
    body: ReaderPresenceRequest,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    """Update protected-reader presence for the exact authenticated device grant."""
    device = auth.device
    grant = auth.grant
    if device.grant_id != grant.id or device.document_id != grant.document_id:
        raise HTTPException(status_code=403, detail={"code": "DEVICE_GRANT_MISMATCH", "message": "Reader presence is not bound to this approved grant."})
    now = datetime.now(timezone.utc)
    presence = db.get(ReaderPresence, device.id)
    if body.is_reading:
        if presence is None:
            presence = ReaderPresence(
                device_id=device.id,
                grant_id=grant.id,
                document_id=device.document_id,
                session_id=body.session_id,
                is_reading=True,
                last_heartbeat_at=now,
                updated_at=now,
            )
            db.add(presence)
        else:
            presence.grant_id = grant.id
            presence.document_id = device.document_id
            presence.session_id = body.session_id
            presence.is_reading = True
            presence.last_heartbeat_at = now
            presence.updated_at = now
    elif presence is not None and presence.session_id == body.session_id:
        presence.is_reading = False
        presence.last_heartbeat_at = now
        presence.updated_at = now
    db.commit()
    return {"status": "updated", "server_time": now}


@app.post("/api/v1/owner/push-token", status_code=status.HTTP_200_OK, dependencies=[Depends(require_owner_session)])
@limiter.limit("20/hour")
def owner_register_push_token(
    request: Request,
    body: FcmTokenRegistrationRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Register/refresh the system-push token after Owner authentication."""
    token = body.token.strip()
    ciphertext, nonce, digest = encrypt_fcm_token(
        token, settings.master_key_bytes, "owner", "owner"
    )
    existing = db.scalar(select(OwnerFcmToken).where(OwnerFcmToken.token_digest == digest))
    if existing is None:
        db.add(OwnerFcmToken(
            token_ciphertext_b64=ciphertext,
            token_nonce_b64=nonce,
            token_digest=digest,
            updated_at=datetime.now(timezone.utc),
        ))
    else:
        existing.token_ciphertext_b64 = ciphertext
        existing.token_nonce_b64 = nonce
        existing.updated_at = datetime.now(timezone.utc)
    db.commit()
    return {"status": "registered"}


@app.post("/api/v1/recipient/push-token", status_code=status.HTTP_200_OK)
@limiter.limit("20/hour")
def recipient_register_push_token(
    request: Request,
    body: FcmTokenRegistrationRequest,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Register or rotate an FCM token for the authenticated grant's approved device."""
    device = auth.device
    grant = auth.grant
    if device.grant_id != grant.id or device.document_id != grant.document_id:
        raise HTTPException(status_code=403, detail={"code": "DEVICE_GRANT_MISMATCH", "message": "Push token registration is not bound to this approved device."})
    token = body.token.strip()
    if len(token) < 20 or len(token) > 4096:
        raise HTTPException(status_code=422, detail={"code": "INVALID_PUSH_TOKEN", "message": "Firebase returned an invalid push token."})
    ciphertext, nonce, digest = encrypt_fcm_token(
        token, settings.master_key_bytes, device.id, grant.id
    )
    existing = db.scalar(select(FcmDeviceToken).where(FcmDeviceToken.device_id == device.id))
    if existing is None:
        existing = FcmDeviceToken(
            device_id=device.id,
            grant_id=grant.id,
            token_ciphertext_b64=ciphertext,
            token_nonce_b64=nonce,
            token_digest=digest,
            updated_at=datetime.now(timezone.utc),
        )
        db.add(existing)
    else:
        if existing.grant_id != grant.id:
            raise HTTPException(status_code=403, detail={"code": "PUSH_TOKEN_GRANT_MISMATCH", "message": "Push token registration does not match the approved grant."})
        existing.token_ciphertext_b64 = ciphertext
        existing.token_nonce_b64 = nonce
        existing.token_digest = digest
        existing.updated_at = datetime.now(timezone.utc)
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(status_code=409, detail={"code": "PUSH_TOKEN_REGISTRATION_CONFLICT", "message": "This device push-token registration conflicted with another update. Retry registration."}) from exc
    return {"status": "registered", "device_id": device.id}


@app.post("/api/v1/recipient/push-token/challenge", status_code=status.HTTP_200_OK)
@limiter.limit("60/hour")
def recipient_register_push_token_with_challenge(
    request: Request,
    body: FcmTokenChallengeRegistrationRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Register an FCM token using a fresh device-key challenge, even after access expiry.

    This endpoint only changes push delivery metadata; it does not issue an access token
    or extend the 24-hour document grant.
    """
    device = db.get(DeviceBinding, body.device_id)
    if device is None or device.document_id != body.document_id:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Approved device binding not found."})
    if device.is_revoked:
        raise HTTPException(status_code=403, detail={"code": "DEVICE_REVOKED", "message": "Device authorization has been revoked by the Owner."})
    # Push-token refresh is metadata-only and remains available for a
    # restricted key so it can receive expiry/Owner-review notifications.
    # Access-token exchange and protected resources still enforce bans.
    document = db.get(Document, device.document_id)
    grant = db.get(RecipientGrant, device.grant_id)
    if document is None or not document.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": "Document access is disabled by the Owner."})
    if grant is None or grant.is_revoked or grant.document_id != document.id:
        raise HTTPException(status_code=403, detail={"code": "GRANT_REVOKED", "message": "Recipient authorization is revoked."})

    challenge = db.get(AuthChallenge, body.nonce_id)
    if (
        challenge is None
        or challenge.device_id != device.id
        or challenge.document_id != document.id
        or challenge.grant_id != grant.id
    ):
        raise HTTPException(status_code=400, detail={"code": "INVALID_CHALLENGE", "message": "Authentication challenge not found."})
    now = datetime.now(timezone.utc)
    try:
        signed_timestamp = datetime.fromisoformat(body.timestamp_iso.replace("Z", "+00:00"))
        if signed_timestamp.tzinfo is None or signed_timestamp.utcoffset() is None:
            raise ValueError("Timezone is required.")
        signed_timestamp = signed_timestamp.astimezone(timezone.utc)
    except (ValueError, TypeError):
        raise HTTPException(status_code=400, detail={"code": "INVALID_TIMESTAMP", "message": "A timezone-aware ISO-8601 timestamp is required."})
    if abs((now - signed_timestamp).total_seconds()) > settings.REQUEST_POP_WINDOW_SECONDS:
        raise HTTPException(status_code=401, detail={"code": "TIMESTAMP_OUT_OF_WINDOW", "message": "Signed timestamp is outside the allowed window."})
    if challenge.is_used:
        raise HTTPException(status_code=409, detail={"code": "CHALLENGE_USED", "message": "Authentication challenge was already consumed."})
    if ensure_utc(challenge.expires_at) <= now:
        raise HTTPException(status_code=401, detail={"code": "CHALLENGE_EXPIRED", "message": "Authentication challenge expired."})

    token = body.token.strip()
    if len(token) < 20 or len(token) > 4096:
        raise HTTPException(status_code=422, detail={"code": "INVALID_PUSH_TOKEN", "message": "Firebase returned an invalid push token."})

    payload = build_fcm_token_registration_payload(
        nonce_b64=challenge.nonce_b64,
        device_id=device.id,
        document_id=document.id,
        timestamp_iso=body.timestamp_iso,
        raw_fcm_token=token,
    )
    if not verify_ecdsa_p256_signature(device.public_key_spki_b64, payload, body.signature_b64):
        db.commit()
        raise HTTPException(status_code=401, detail={"code": "INVALID_SIGNATURE", "message": "Device private-key proof failed."})

    challenge.is_used = True
    ciphertext, nonce, digest = encrypt_fcm_token(
        token, settings.master_key_bytes, device.id, grant.id
    )
    existing = db.scalar(select(FcmDeviceToken).where(FcmDeviceToken.device_id == device.id))
    if existing is None:
        existing = FcmDeviceToken(
            device_id=device.id,
            grant_id=grant.id,
            token_ciphertext_b64=ciphertext,
            token_nonce_b64=nonce,
            token_digest=digest,
            updated_at=now,
        )
        db.add(existing)
    else:
        if existing.grant_id != grant.id:
            raise HTTPException(status_code=403, detail={"code": "PUSH_TOKEN_GRANT_MISMATCH", "message": "Push token registration does not match this grant."})
        existing.token_ciphertext_b64 = ciphertext
        existing.token_nonce_b64 = nonce
        existing.token_digest = digest
        existing.updated_at = now
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(status_code=409, detail={"code": "PUSH_TOKEN_REGISTRATION_CONFLICT", "message": "Push-token registration conflicted; retry with a fresh challenge."}) from exc
    return {"status": "registered", "device_id": device.id, "grant_id": grant.id}


@app.delete("/api/v1/recipient/push-token", status_code=status.HTTP_200_OK)
@limiter.limit("20/hour")
def recipient_unregister_push_token(
    request: Request,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    """Remove only the push token belonging to the authenticated approved device."""
    item = db.scalar(select(FcmDeviceToken).where(
        FcmDeviceToken.device_id == auth.device.id,
        FcmDeviceToken.grant_id == auth.grant.id,
    ))
    if item is not None:
        db.delete(item)
        db.commit()
    return {"status": "unregistered"}


@app.get(
    "/api/v1/recipient/notifications",
    response_model=list[AppNotificationItem],
)
@limiter.limit("60/minute")
def recipient_list_notifications(
    request: Request,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    limit: int = 30,
    db: Session = Depends(get_db),
):
    bounded = max(1, min(limit, 100))
    items = db.scalars(
        select(AppNotification)
        .where(
            AppNotification.recipient_role == "RECIPIENT",
            AppNotification.recipient_id == auth.grant.id,
        )
        .order_by(AppNotification.created_at.desc())
        .limit(bounded)
    ).all()
    return [
        AppNotificationItem(
            notification_id=item.id,
            recipient_id=item.recipient_id,
            device_id=auth.device.id,
            notification_type=item.notification_type,
            title=item.title,
            body=item.body,
            related_id=item.related_id,
            is_read=item.is_read,
            created_at=ensure_utc(item.created_at),
        )
        for item in items
    ]


@app.post("/api/v1/recipient/notifications/{notification_id}/read")
@limiter.limit("60/minute")
def recipient_mark_notification_read(
    request: Request,
    notification_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    item = db.get(AppNotification, notification_id)
    if item is None or item.recipient_role != "RECIPIENT" or item.recipient_id != auth.grant.id:
        raise HTTPException(status_code=404, detail={"code": "NOTIFICATION_NOT_FOUND", "message": "Notification not found."})
    item.is_read = True
    db.commit()
    return {"status": "read"}


@app.get(
    "/api/v1/owner/access-history",
    response_model=OwnerAccessHistoryResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("20/minute")
def owner_access_history(
    request: Request,
    limit: int = 50,
    db: Session = Depends(get_db),
):
    bounded_limit = max(1, min(limit, 100))
    events = db.scalars(
        select(AccessEvent).order_by(AccessEvent.created_at.desc()).limit(bounded_limit)
    ).all()
    return OwnerAccessHistoryResponse(
        total_count=len(events),
        events=[
            OwnerAccessEventItem(
                event_id=event.id,
                event_type=event.event_type,
                document_id=event.document_id,
                document_title=event.document_title,
                recipient_label=event.recipient_label,
                device_id=event.device_id,
                device_label=event.device_label,
                activation_ref=event.activation_ref,
                created_at=ensure_utc(event.created_at),
            )
            for event in events
        ],
    )


@app.delete(
    "/api/v1/owner/access-history",
    response_model=OwnerAccessHistoryClearResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("5/hour")
def owner_clear_access_history(
    request: Request,
    db: Session = Depends(get_db),
):
    """Clear audit snapshots only; active grants, devices and codes are untouched."""
    result = db.query(AccessEvent).delete(synchronize_session=False)
    db.commit()
    return OwnerAccessHistoryClearResponse(
        status="access_history_cleared",
        deleted_count=result or 0,
    )


@app.get(
    "/api/v1/owner/storage",
    response_model=OwnerStorageInventoryResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("10/minute")
def owner_storage_inventory(
    request: Request,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """List actual object-store files and byte usage without downloading their bodies."""
    try:
        stored_objects = get_blob_store(settings).list_objects()
    except Exception as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "STORAGE_INVENTORY_FAILED",
                "message": "The storage provider could not list bucket objects.",
            },
        ) from exc

    documents = db.scalars(select(Document)).all()
    documents_by_key = {doc.blob_key: doc for doc in documents}
    folder_names = {folder.id: folder.name for folder in db.scalars(select(Folder)).all()}
    document_objects = [obj for obj in stored_objects if obj.key.startswith("documents/")]
    files: list[OwnerStorageObject] = []
    untracked_count = 0

    for obj in sorted(document_objects, key=lambda item: (item.last_modified or datetime.min.replace(tzinfo=timezone.utc)), reverse=True):
        doc = documents_by_key.get(obj.key)
        is_registered = doc is not None
        if not is_registered:
            untracked_count += 1
        files.append(
            OwnerStorageObject(
                blob_key=obj.key,
                size_bytes=obj.size_bytes,
                last_modified=obj.last_modified,
                document_id=doc.id if doc else None,
                title=doc.title if doc else obj.key.rsplit("/", 1)[-1],
                recipient_label=doc.recipient_label if doc else None,
                is_registered=is_registered,
                folder_name=folder_names.get(doc.folder_id) if doc and doc.folder_id else None,
            )
        )

    quota_bytes = settings.OBJECT_STORAGE_QUOTA_BYTES
    if quota_bytes is not None and quota_bytes <= 0:
        quota_bytes = None
    quota_label = "Owner-configured quota" if quota_bytes is not None else None
    if quota_bytes is None and settings.STORAGE_BACKEND.lower() in {"neon", "neon_object_storage", "object-storage"}:
        quota_bytes = 5_000_000_000
        quota_label = "Neon Free-plan reference (5 GB); actual plan may differ"

    return OwnerStorageInventoryResponse(
        object_count=len(stored_objects),
        file_count=len(document_objects),
        untracked_file_count=untracked_count,
        total_size_bytes=sum(obj.size_bytes for obj in stored_objects),
        quota_bytes=quota_bytes,
        quota_label=quota_label,
        files=files,
    )


@app.delete(
    "/api/v1/owner/storage/objects",
    response_model=OwnerActionResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("20/hour")
def owner_delete_orphan_storage_object(
    request: Request,
    body: DeleteStorageObjectRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Delete an orphaned document object only; registered files use document deletion."""
    key = body.blob_key
    if (
        not key.startswith("documents/")
        or key.startswith("/")
        or "\\" in key
        or any(segment in {"", ".", ".."} for segment in key.split("/"))
        or len(key) > 200
    ):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={"code": "INVALID_STORAGE_KEY", "message": "Only valid documents/ object keys can be removed."},
        )

    registered = db.scalar(select(Document.id).where(Document.blob_key == key))
    if registered is not None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "DOCUMENT_DELETE_REQUIRED",
                "message": "This file belongs to a registered document. Delete it through the document action so every recipient grant is revoked.",
            },
        )

    try:
        objects = get_blob_store(settings).list_objects(prefix=key)
        exact_match = next((obj for obj in objects if obj.key == key), None)
        if exact_match is None:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail={"code": "STORAGE_OBJECT_NOT_FOUND", "message": "Storage object was not found."},
            )
        get_blob_store(settings).delete_encrypted_blob(key)
    except HTTPException:
        raise
    except Exception as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "STORAGE_OBJECT_DELETE_FAILED", "message": "Storage object could not be deleted."},
        ) from exc

    return OwnerActionResponse(status="orphan_object_deleted")


@app.get("/health", response_model=HealthResponse)
@app.get("/api/v1/health", response_model=HealthResponse)
def health(db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    db.execute(text("SELECT 1"))
    now = datetime.now(timezone.utc)
    return HealthResponse(
        status="ok",
        storage_backend=settings.STORAGE_BACKEND,
        server_time=now,
        server_epoch_seconds=int(now.timestamp()),
    )


@app.post("/api/v1/owner/auth/login", response_model=OwnerSessionResponse)
@limiter.limit("10/minute")
def owner_login(
    request: Request,
    body: OwnerLoginRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    cred = ensure_owner_bootstrap_if_empty(db, settings)
    if cred is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "OWNER_AUTH_NOT_CONFIGURED", "message": "Owner bootstrap credential is not configured on the server."},
        )
    if not verify_owner_secret(body.passphrase, cred.password_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_OWNER_CREDENTIALS", "message": "Invalid owner passphrase."},
        )

    now = datetime.now(timezone.utc)
    expires_at = now + timedelta(seconds=settings.OWNER_SESSION_TTL_SECONDS)
    raw_token = secrets.token_urlsafe(32)
    session = OwnerSession(
        credential_id=cred.id,
        token_hash=hash_session_token(raw_token),
        expires_at=expires_at,
        is_revoked=False,
    )
    db.add(session)
    db.commit()

    return OwnerSessionResponse(
        session_token=raw_token,
        expires_at=expires_at,
        credential_version=cred.version,
    )


@app.post("/api/v1/owner/auth/logout", response_model=OwnerActionResponse)
def owner_logout(
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    owner.session.is_revoked = True
    db.commit()
    return OwnerActionResponse(status="logged_out", revoked_sessions=1)


@app.post("/api/v1/owner/auth/revoke-sessions", response_model=OwnerActionResponse)
def owner_revoke_all_sessions(
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    res = db.execute(
        update(OwnerSession)
        .where(OwnerSession.is_revoked.is_(False))
        .values(is_revoked=True)
    )
    db.commit()
    return OwnerActionResponse(status="sessions_revoked", revoked_sessions=res.rowcount or 0)


@app.post("/api/v1/owner/auth/rotate", response_model=OwnerSessionResponse)
@limiter.limit("10/hour")
def owner_rotate_credential(
    request: Request,
    body: OwnerRotateRequest,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    if not verify_owner_secret(body.current_passphrase, owner.credential.password_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_OWNER_CREDENTIALS", "message": "Current owner passphrase is incorrect."},
        )
    if body.current_passphrase == body.new_passphrase:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={"code": "WEAK_ROTATION", "message": "New passphrase must differ from the current passphrase."},
        )

    now = datetime.now(timezone.utc)
    new_hash = hash_owner_secret(body.new_passphrase)
    new_version = owner.credential.version + 1
    raw_token = secrets.token_urlsafe(32)
    expires_at = now + timedelta(seconds=settings.OWNER_SESSION_TTL_SECONDS)

    # Atomic single transaction: deactivate old credential, revoke all prior sessions, insert new credential & session
    db.execute(
        update(OwnerCredential)
        .where(OwnerCredential.is_active.is_(True))
        .values(is_active=False, revoked_at=now)
    )
    db.execute(
        update(OwnerSession)
        .where(OwnerSession.is_revoked.is_(False))
        .values(is_revoked=True)
    )

    new_cred = OwnerCredential(
        version=new_version,
        password_hash=new_hash,
        is_active=True,
        created_at=now,
    )
    db.add(new_cred)
    db.flush()

    new_session = OwnerSession(
        credential_id=new_cred.id,
        token_hash=hash_session_token(raw_token),
        expires_at=expires_at,
        is_revoked=False,
        created_at=now,
    )
    db.add(new_session)
    db.commit()

    return OwnerSessionResponse(
        session_token=raw_token,
        expires_at=expires_at,
        credential_version=new_cred.version,
    )


@app.post(
    "/api/v1/owner/documents",
    response_model=OwnerDocumentUploadResponse,
    status_code=status.HTTP_201_CREATED,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("20/hour")
async def upload_document(
    request: Request,
    file: UploadFile = File(...),
    title: str = Form(..., min_length=1, max_length=180),
    recipient_label: str = Form(..., min_length=1, max_length=120),
    owner_note: str = Form(default="", max_length=500),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    raw_bytes = await file.read(settings.MAX_PDF_UPLOAD_BYTES + 1)
    if len(raw_bytes) == 0:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={"code": "EMPTY_FILE", "message": "Uploaded file is empty."},
        )
    if len(raw_bytes) > settings.MAX_PDF_UPLOAD_BYTES:
        raise HTTPException(
            status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
            detail={"code": "FILE_TOO_LARGE", "message": "PDF exceeds the maximum allowed upload size."},
        )
    if not raw_bytes.startswith(b"%PDF-"):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={"code": "INVALID_PDF", "message": "Uploaded file is not a valid PDF document."},
        )

    page_count = await inspect_pdf_page_count(raw_bytes, settings)

    document_id = str(uuid.uuid4())
    blob_key = f"documents/{document_id}.enc"
    envelope = encrypt_pdf_envelope(raw_bytes, settings.master_key_bytes, document_id)
    duplicate_document = db.scalar(
        select(Document.id).where(Document.plaintext_sha256 == envelope.plaintext_sha256)
    )
    if duplicate_document is not None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "DUPLICATE_PDF",
                "message": "This exact PDF is already stored. Use the existing document to organize it or create another recipient grant instead of uploading a duplicate.",
            },
        )

    blob_store = get_blob_store(settings)
    blob_store.put_encrypted_blob(blob_key, envelope.ciphertext)

    doc = Document(
        id=document_id,
        title=title.strip(),
        recipient_label=recipient_label.strip(),
        owner_note=owner_note.strip(),
        blob_key=blob_key,
        wrapped_dek_b64=envelope.wrapped_dek_b64,
        dek_nonce_b64=envelope.dek_nonce_b64,
        pdf_nonce_b64=envelope.pdf_nonce_b64,
        file_size_bytes=len(raw_bytes),
        page_count=page_count,
        plaintext_sha256=envelope.plaintext_sha256,
        is_enabled=True,
    )
    db.add(doc)
    db.flush()
    db.add(RecipientGrant(document_id=doc.id, recipient_label=doc.recipient_label))
    db.commit()
    db.refresh(doc)

    return OwnerDocumentUploadResponse(
        document_id=doc.id,
        title=doc.title,
        recipient_label=doc.recipient_label,
        file_size_bytes=doc.file_size_bytes,
        page_count=doc.page_count,
        is_enabled=doc.is_enabled,
        created_at=ensure_utc(doc.created_at),
    )


@app.get(
    "/api/v1/owner/documents",
    response_model=list[OwnerDocumentItem],
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def list_owner_documents(request: Request, db: Session = Depends(get_db)):
    docs = db.scalars(select(Document).order_by(Document.created_at.desc())).all()
    server_epoch_seconds = int(datetime.now(timezone.utc).timestamp())
    document_ids = [doc.id for doc in docs]
    grants = (
        db.scalars(
            select(RecipientGrant)
            .where(RecipientGrant.document_id.in_(document_ids))
            .order_by(RecipientGrant.created_at.asc())
        ).all()
        if document_ids else []
    )
    grants_by_document: dict[str, list[RecipientGrant]] = {}
    for grant in grants:
        grants_by_document.setdefault(grant.document_id, []).append(grant)

    grant_ids = [grant.id for grant in grants]
    codes = (
        db.scalars(
            select(ActivationCode)
            .where(ActivationCode.document_id.in_(document_ids))
            .order_by(ActivationCode.created_at.desc())
        ).all()
        if document_ids else []
    )
    codes_by_document: dict[str, list[ActivationCode]] = {}
    codes_by_grant: dict[str, list[ActivationCode]] = {}
    for code in codes:
        codes_by_document.setdefault(code.document_id, []).append(code)
        if code.grant_id is not None:
            codes_by_grant.setdefault(code.grant_id, []).append(code)

    devices = (
        db.scalars(
            select(DeviceBinding)
            .where(DeviceBinding.grant_id.in_(grant_ids))
            .order_by(DeviceBinding.created_at.desc())
        ).all()
        if grant_ids else []
    )
    devices_by_grant: dict[str, list[DeviceBinding]] = {}
    for device in devices:
        devices_by_grant.setdefault(device.grant_id, []).append(device)
    device_ids = [device.id for device in devices]
    presence_by_device = {
        presence.device_id: presence
        for presence in (
            db.scalars(select(ReaderPresence).where(ReaderPresence.device_id.in_(device_ids))).all()
            if device_ids else []
        )
    }
    fingerprints = list({device.key_fingerprint for device in devices})
    capture_by_fingerprint = {
        policy.key_fingerprint: policy
        for policy in (
            db.scalars(
                select(CapturePolicyState).where(CapturePolicyState.key_fingerprint.in_(fingerprints))
            ).all()
            if fingerprints else []
        )
    }
    owner_now = datetime.now(timezone.utc)

    items: list[OwnerDocumentItem] = []
    for doc in docs:
        grant_items = []
        for grant in grants_by_document.get(doc.id, []):
            latest_code = next(iter(codes_by_grant.get(grant.id, [])), None)
            bound_devices = [
                DeviceSummary(
                    device_id=device.id,
                    activation_ref=device.activation_ref,
                    key_fingerprint=device.key_fingerprint,
                    key_algorithm=device.key_algorithm,
                    key_security_level=device.key_security_level,
                    device_label=device.device_label,
                    is_revoked=device.is_revoked,
                    revoked_at=ensure_utc(device.revoked_at) if device.revoked_at else None,
                    last_seen_at=ensure_utc(device.last_seen_at) if device.last_seen_at else None,
                    created_at=ensure_utc(device.created_at),
                    access_expires_at=ensure_utc(device.access_expires_at),
                    reader_last_heartbeat_at=(
                        ensure_utc(presence_by_device[device.id].last_heartbeat_at)
                        if device.id in presence_by_device else None
                    ),
                    is_actively_reading=(
                        device.id in presence_by_device
                        and presence_by_device[device.id].is_reading
                        and (owner_now - ensure_utc(presence_by_device[device.id].last_heartbeat_at)).total_seconds() <= 45
                        and ensure_utc(device.access_expires_at) > owner_now
                        and not device.is_revoked
                        and not grant.is_revoked
                        and doc.is_enabled
                    ),
                    capture_violation_count=(
                        capture_by_fingerprint[device.key_fingerprint].capture_count
                        if device.key_fingerprint in capture_by_fingerprint else 0
                    ),
                    capture_temporary_banned_until=(
                        ensure_utc(capture_by_fingerprint[device.key_fingerprint].temporary_banned_until)
                        if device.key_fingerprint in capture_by_fingerprint
                        and capture_by_fingerprint[device.key_fingerprint].temporary_banned_until else None
                    ),
                    capture_permanently_banned=(
                        capture_by_fingerprint[device.key_fingerprint].permanently_banned
                        if device.key_fingerprint in capture_by_fingerprint else False
                    ),
                )
                for device in devices_by_grant.get(grant.id, [])
            ]
            grant_items.append(
                OwnerGrantItem(
                    grant_id=grant.id,
                    recipient_label=grant.recipient_label,
                    is_revoked=grant.is_revoked,
                    revoked_at=ensure_utc(grant.revoked_at) if grant.revoked_at else None,
                    latest_activation=ActivationStatusSummary(
                        activation_ref=latest_code.activation_ref,
                        is_consumed=latest_code.is_consumed,
                        is_invalidated=latest_code.is_invalidated,
                        consumed_at=ensure_utc(latest_code.consumed_at) if latest_code.consumed_at else None,
                        expires_at=ensure_utc(latest_code.expires_at),
                    ) if latest_code else None,
                    bound_devices=bound_devices,
                )
            )
        latest_document_code = next(iter(codes_by_document.get(doc.id, [])), None)
        all_devices = [device for grant_item in grant_items for device in grant_item.bound_devices]
        items.append(
            OwnerDocumentItem(
                document_id=doc.id,
                title=doc.title,
                recipient_label=doc.recipient_label,
                owner_note=doc.owner_note,
                file_size_bytes=doc.file_size_bytes,
                page_count=doc.page_count,
                is_enabled=doc.is_enabled,
                created_at=ensure_utc(doc.created_at),
                latest_activation=ActivationStatusSummary(
                    activation_ref=latest_document_code.activation_ref,
                    is_consumed=latest_document_code.is_consumed,
                    is_invalidated=latest_document_code.is_invalidated,
                    consumed_at=ensure_utc(latest_document_code.consumed_at) if latest_document_code.consumed_at else None,
                    expires_at=ensure_utc(latest_document_code.expires_at),
                ) if latest_document_code else None,
                bound_devices=all_devices,
                grants=grant_items,
                server_epoch_seconds=server_epoch_seconds,
            )
        )
    return items



def _create_activation_code(
    db: Session,
    doc: Document,
    grant: RecipientGrant,
    settings: Settings,
    *,
    commit: bool = True,
):
    if grant.document_id != doc.id or grant.is_revoked:
        raise HTTPException(status_code=409, detail={"code": "GRANT_REVOKED", "message": "Recipient grant is revoked."})
    active = db.scalar(select(DeviceBinding.id).where(DeviceBinding.grant_id == grant.id, DeviceBinding.is_revoked.is_(False)).limit(1))
    if active:
        raise HTTPException(status_code=409, detail={"code": "GRANT_ALREADY_BOUND", "message": "This recipient already has an approved device. Revoke this grant before reissuing."})
    db.execute(update(ActivationCode).where(ActivationCode.grant_id == grant.id, ActivationCode.is_consumed.is_(False)).values(is_invalidated=True))
    code = generate_activation_code()
    ref = generate_activation_ref()
    expiry = datetime.now(timezone.utc) + timedelta(hours=settings.ACTIVATION_CODE_TTL_HOURS)
    entry = ActivationCode(document_id=doc.id, grant_id=grant.id, code_hash=hash_activation_code(code, settings.activation_pepper_bytes), activation_ref=ref, expires_at=expiry)
    db.add(entry)
    if commit:
        db.commit()
    else:
        db.flush()
    return GenerateActivationCodeResponse(document_id=doc.id, grant_id=grant.id, activation_ref=ref, activation_code=code, expires_at=expiry)


@app.post("/api/v1/owner/documents/{document_id}/activation-code", response_model=GenerateActivationCodeResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def generate_document_activation_code(request: Request, document_id: str, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    doc = db.get(Document, document_id)
    if doc is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    if not doc.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": "Enable this document before issuing an activation code."})
    grant = db.scalar(select(RecipientGrant).where(RecipientGrant.document_id == doc.id).order_by(RecipientGrant.created_at).limit(1))
    if grant is None:
        grant = RecipientGrant(document_id=doc.id, recipient_label=doc.recipient_label)
        db.add(grant)
        db.flush()
    return _create_activation_code(db, doc, grant, settings)


@app.post("/api/v1/owner/documents/{document_id}/recipients", response_model=GenerateActivationCodeResponse, status_code=status.HTTP_201_CREATED, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def create_recipient_grant(request: Request, document_id: str, body: CreateRecipientGrantRequest, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    doc = db.get(Document, document_id)
    if doc is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    if not doc.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": "Enable this document before issuing an activation code."})
    grant = RecipientGrant(document_id=doc.id, recipient_label=body.recipient_label.strip())
    db.add(grant)
    db.flush()
    return _create_activation_code(db, doc, grant, settings)


@app.post("/api/v1/owner/grants/{grant_id}/activation-code", response_model=GenerateActivationCodeResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def reissue_grant_activation_code(request: Request, grant_id: str, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    grant = db.get(RecipientGrant, grant_id)
    if grant is None:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Recipient grant not found."})
    doc = db.get(Document, grant.document_id)
    if doc is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    if not doc.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": "Document is disabled."})
    return _create_activation_code(db, doc, grant, settings)


@app.patch(
    "/api/v1/owner/documents/{document_id}",
    response_model=OwnerDocumentUploadResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def update_document_access(
    request: Request,
    document_id: str,
    body: UpdateDocumentAccessRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    doc = db.get(Document, document_id)
    if doc is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    was_enabled = doc.is_enabled
    doc.is_enabled = body.is_enabled
    if was_enabled != body.is_enabled:
        _record_access_event(
            db,
            "document_enabled" if body.is_enabled else "document_disabled",
            doc,
        )
    db.commit()
    if not body.is_enabled:
        purge_document_page_cache(doc.id)
        db.execute(
            update(PdfPreparation)
            .where(PdfPreparation.document_id == doc.id)
            .values(
                status="failed",
                pages_ready=0,
                error_code="DOCUMENT_DISABLED",
                error_message="Document access was disabled by the Owner.",
                updated_at=datetime.now(timezone.utc),
            )
        )
        db.commit()
        try:
            purge_prepared_pages(doc.id, settings)
        except Exception as exc:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail={"code": "PREPARED_PAGE_CLEANUP_FAILED", "message": "Access was disabled, but prepared-page cleanup could not finish."},
            ) from exc
    db.refresh(doc)
    return OwnerDocumentUploadResponse(
        document_id=doc.id,
        title=doc.title,
        recipient_label=doc.recipient_label,
        file_size_bytes=doc.file_size_bytes,
        page_count=doc.page_count,
        is_enabled=doc.is_enabled,
        created_at=ensure_utc(doc.created_at),
    )


@app.delete(
    "/api/v1/owner/documents/{document_id}",
    response_model=OwnerActionResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("20/hour")
def owner_delete_document(
    request: Request,
    document_id: str,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    doc = db.get(Document, document_id)
    if doc is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )

    document_id_for_cleanup = doc.id
    # Disable access and revoke every grant/device before deleting the object.
    now = datetime.now(timezone.utc)
    _record_access_event(db, "document_deleted", doc)
    doc.is_enabled = False
    db.execute(
        update(RecipientGrant)
        .where(RecipientGrant.document_id == doc.id)
        .values(is_revoked=True, revoked_at=now)
    )
    db.execute(
        update(DeviceBinding)
        .where(DeviceBinding.document_id == doc.id)
        .values(is_revoked=True, revoked_at=now)
    )
    db.execute(
        update(ActivationCode)
        .where(ActivationCode.document_id == doc.id)
        .values(is_invalidated=True)
    )
    db.execute(
        update(PdfPreparation)
        .where(PdfPreparation.document_id == doc.id)
        .values(
            status="failed",
            pages_ready=0,
            error_code="DOCUMENT_DELETED",
            error_message="The document was deleted by the Owner.",
            updated_at=now,
        )
    )
    db.commit()
    purge_document_page_cache(doc.id)

    try:
        purge_prepared_pages(doc.id, settings)
        get_blob_store(settings).delete_encrypted_blob(doc.blob_key)
    except Exception as exc:
        # The document remains disabled in the database so a failed storage
        # deletion can never leave a still-accessible document.
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "BLOB_DELETE_FAILED",
                "message": "Document access was revoked, but encrypted file cleanup failed. Retry deletion.",
            },
        ) from exc

    db.delete(doc)
    db.commit()
    # Best-effort second sweep catches a prepared-page write that raced deletion.
    # Any leftover object remains encrypted and inaccessible because the grant was revoked.
    try:
        purge_prepared_pages(document_id_for_cleanup, settings)
    except Exception:
        pass
    return OwnerActionResponse(status="document_deleted")


@app.post(
    "/api/v1/owner/devices/{device_id}/revoke",
    response_model=DeviceSummary,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def revoke_device(
    request: Request,
    device_id: str,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    device = db.get(DeviceBinding, device_id)
    if device is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device not found."},
        )
    if not device.is_revoked:
        now = datetime.now(timezone.utc)
        document = db.get(Document, device.document_id)
        grant = db.get(RecipientGrant, device.grant_id)
        if document is not None:
            _record_access_event(db, "device_revoked", document, grant, device)
        device.is_revoked = True
        device.revoked_at = now
        db.execute(
            update(PdfPreparation)
            .where(PdfPreparation.device_id == device.id)
            .values(
                status="failed",
                pages_ready=0,
                error_code="DEVICE_REVOKED",
                error_message="The approved device was revoked.",
                updated_at=now,
            )
        )
        db.commit()
        db.refresh(device)
        if document is not None and grant is not None:
            purge_watermarked_page_cache(f"{document.id}:{grant.id}:{device.id}")
            try:
                purge_prepared_pages(document.id, settings, grant.id, device.id)
            except Exception:
                # Authorization is already revoked; private artifacts remain inaccessible.
                pass

    return DeviceSummary(
        device_id=device.id,
        activation_ref=device.activation_ref,
        key_fingerprint=device.key_fingerprint,
        key_algorithm=device.key_algorithm,
        key_security_level=device.key_security_level,  # type: ignore[arg-type]
        device_label=device.device_label,
        is_revoked=device.is_revoked,
        revoked_at=ensure_utc(device.revoked_at) if device.revoked_at else None,
        last_seen_at=ensure_utc(device.last_seen_at) if device.last_seen_at else None,
        created_at=ensure_utc(device.created_at),
        access_expires_at=ensure_utc(device.access_expires_at),
    )


@app.post("/api/v1/owner/grants/{grant_id}/revoke", response_model=OwnerGrantItem, dependencies=[Depends(require_owner_session)])
@limiter.limit("60/minute")
def revoke_recipient_grant(
    request: Request,
    grant_id: str,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    grant = db.get(RecipientGrant, grant_id)
    if grant is None:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Recipient grant not found."})
    now = datetime.now(timezone.utc)
    document = db.get(Document, grant.document_id)
    if document is not None and not grant.is_revoked:
        _record_access_event(db, "recipient_revoked", document, grant)
    grant.is_revoked = True
    grant.revoked_at = grant.revoked_at or now
    db.execute(update(DeviceBinding).where(DeviceBinding.grant_id == grant.id, DeviceBinding.is_revoked.is_(False)).values(is_revoked=True, revoked_at=now))
    db.execute(update(ActivationCode).where(ActivationCode.grant_id == grant.id, ActivationCode.is_consumed.is_(False)).values(is_invalidated=True))
    db.execute(
        update(PdfPreparation)
        .where(PdfPreparation.grant_id == grant.id)
        .values(
            status="failed",
            pages_ready=0,
            error_code="GRANT_REVOKED",
            error_message="The recipient grant was revoked.",
            updated_at=now,
        )
    )
    db.commit()
    purge_watermarked_page_cache(f"{grant.document_id}:{grant.id}")
    try:
        purge_prepared_pages(grant.document_id, settings, grant.id)
    except Exception:
        # Grant revocation is authoritative even if private artifact cleanup needs follow-up.
        pass
    return OwnerGrantItem(grant_id=grant.id, recipient_label=grant.recipient_label, is_revoked=True, revoked_at=ensure_utc(grant.revoked_at), latest_activation=None, bound_devices=[])


@app.post("/api/v1/activate", response_model=ActivateResponse)
@limiter.limit("10/minute")
def activate_device(
    request: Request,
    body: ActivateRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    try:
        _, key_fingerprint = parse_and_validate_ec_p256_public_key(body.public_key_spki_b64)
    except ValueError as exc:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={"code": "INVALID_PUBLIC_KEY", "message": str(exc)},
        ) from exc
    ensure_device_not_banned(db, key_fingerprint)

    code_hash = hash_activation_code(body.activation_code, settings.activation_pepper_bytes)
    activation = db.scalar(select(ActivationCode).where(ActivationCode.code_hash == code_hash))

    if activation is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "INVALID_ACTIVATION_CODE", "message": "Activation code is invalid."},
        )
    if activation.is_invalidated:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "CODE_SUPERSEDED", "message": "This activation code has been replaced by a newer code."},
        )
    if activation.is_consumed:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "CODE_ALREADY_USED", "message": "Activation code has already been used on a device."},
        )
    now = datetime.now(timezone.utc)
    if ensure_utc(activation.expires_at) <= now:
        raise HTTPException(
            status_code=status.HTTP_410_GONE,
            detail={"code": "CODE_EXPIRED", "message": "Activation code has expired. Request a new code from the owner."},
        )

    doc = db.get(Document, activation.document_id)
    if doc is None or not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Document access is currently disabled by the owner."},
        )

    grant = db.get(RecipientGrant, activation.grant_id)
    if grant is None or grant.is_revoked or grant.document_id != doc.id:
        raise HTTPException(status_code=403, detail={"code": "GRANT_REVOKED", "message": "Recipient authorization is revoked or invalid."})

    active_device_id = db.scalar(
        select(DeviceBinding.id).where(
            DeviceBinding.grant_id == grant.id,
            DeviceBinding.is_revoked.is_(False),
        ).limit(1)
    )
    if active_device_id is not None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "GRANT_ALREADY_BOUND",
                "message": "This recipient grant is already assigned to another active device.",
            },
        )

    update_res = db.execute(
        update(ActivationCode)
        .where(
            ActivationCode.id == activation.id,
            ActivationCode.is_consumed.is_(False),
            ActivationCode.is_invalidated.is_(False),
        )
        .values(is_consumed=True, consumed_at=now)
    )
    if update_res.rowcount != 1:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "CODE_ALREADY_USED", "message": "Activation code has already been used."},
        )

    access_expires_at = now + timedelta(hours=24)
    device = DeviceBinding(
        document_id=doc.id,
        grant_id=grant.id,
        activation_code_id=activation.id,
        activation_ref=activation.activation_ref,
        public_key_spki_b64=body.public_key_spki_b64,
        key_fingerprint=key_fingerprint,
        # Client-reported Keystore levels are not attestation evidence.
        # Do not persist STRONGBOX/TEE claims until a trusted server-side
        # certificate-chain verifier has validated the key and app identity.
        key_algorithm="EC_P256_SHA256",
        key_security_level="UNKNOWN",
        device_label=body.device_label.strip(),
        last_seen_at=now,
        access_expires_at=access_expires_at,
    )
    db.add(device)
    try:
        db.flush()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "GRANT_ALREADY_BOUND",
                "message": "This recipient grant was activated on another device first. Ask the owner to revoke it before rebinding.",
            },
        ) from exc

    _record_access_event(db, "device_activated", doc, grant, device)
    _schedule_access_expiry_notifications(db, grant, device, doc, now)
    token, token_expires_at = issue_access_token(
        device_id=device.id,
        document_id=doc.id,
        activation_ref=device.activation_ref,
        grant_id=grant.id,
        signing_secret=settings.token_signing_secret,
        ttl_seconds=min(settings.TOKEN_TTL_SECONDS, max(1, int((access_expires_at - now).total_seconds()))),
        now=now,
    )
    db.commit()

    return ActivateResponse(
        device_id=device.id,
        activation_ref=device.activation_ref,
        key_fingerprint=device.key_fingerprint,
        key_security_level=device.key_security_level,  # type: ignore[arg-type]
        access_token=token,
        token_expires_at=token_expires_at,
        access_expires_at=access_expires_at,
        document=DocumentMetaResponse(
            document_id=doc.id,
            title=doc.title,
            recipient_label=grant.recipient_label,
            owner_note=doc.owner_note,
            file_size_bytes=doc.file_size_bytes,
            page_count=doc.page_count,
            activation_ref=device.activation_ref,
            is_enabled=doc.is_enabled,
            created_at=ensure_utc(doc.created_at),
            server_epoch_seconds=int(now.timestamp()),
        ),
    )


@app.post("/api/v1/auth/challenge", response_model=ChallengeResponse)
@limiter.limit("30/minute")
def create_auth_challenge(
    request: Request,
    body: ChallengeRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    device = db.get(DeviceBinding, body.device_id)
    if device is None or device.document_id != body.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device binding not found."},
        )
    if device.is_revoked:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DEVICE_REVOKED", "message": "Device authorization has been revoked by the owner."},
        )
    # A challenge alone grants no document access. Permit challenge creation
    # for policy-restricted keys so notification registration can refresh;
    # token exchange and protected-resource authorization still enforce bans.
    doc = db.get(Document, device.document_id)
    if doc is None or not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Document access is disabled by the owner."},
        )

    now = datetime.now(timezone.utc)
    expires_at = now + timedelta(seconds=settings.CHALLENGE_TTL_SECONDS)
    nonce_b64 = secrets.token_urlsafe(32)
    grant = db.get(RecipientGrant, device.grant_id)
    if grant is None or grant.is_revoked or grant.document_id != doc.id:
        raise HTTPException(status_code=403, detail={"code": "GRANT_REVOKED", "message": "Recipient authorization is revoked."})

    challenge = AuthChallenge(
        device_id=device.id,
        document_id=doc.id,
        grant_id=grant.id,
        nonce_b64=nonce_b64,
        expires_at=expires_at,
    )
    db.add(challenge)
    db.commit()
    db.refresh(challenge)

    return ChallengeResponse(
        nonce_id=challenge.id,
        nonce_b64=challenge.nonce_b64,
        expires_at=ensure_utc(challenge.expires_at),
    )


@app.post("/api/v1/auth/token", response_model=TokenExchangeResponse)
@limiter.limit("30/minute")
def exchange_signed_challenge_for_token(
    request: Request,
    body: TokenExchangeRequest,
    background_tasks: BackgroundTasks,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    device = db.scalar(select(DeviceBinding).where(DeviceBinding.id == body.device_id).with_for_update())
    if device is None or device.document_id != body.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device binding not found."},
        )
    if device.is_revoked:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DEVICE_REVOKED", "message": "Device authorization has been revoked by the owner."},
        )
    ensure_device_not_banned(db, device.key_fingerprint)
    doc = db.get(Document, device.document_id)
    if doc is None or not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Document access is disabled by the owner."},
        )

    grant = db.get(RecipientGrant, device.grant_id)
    if grant is None or grant.is_revoked or grant.document_id != doc.id:
        raise HTTPException(status_code=403, detail={"code": "GRANT_REVOKED", "message": "Recipient authorization is revoked."})

    challenge = db.get(AuthChallenge, body.nonce_id)
    if challenge is None or challenge.device_id != device.id or challenge.document_id != doc.id or challenge.grant_id != grant.id:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={"code": "INVALID_CHALLENGE", "message": "Authentication challenge not found."},
        )

    now = datetime.now(timezone.utc)

    # Reject malformed, timezone-naive, stale, or future challenge timestamps.
    try:
        signed_timestamp = datetime.fromisoformat(
            body.timestamp_iso.replace("Z", "+00:00")
        )
        if signed_timestamp.tzinfo is None or signed_timestamp.utcoffset() is None:
            raise ValueError("Timezone is required.")
        signed_timestamp = signed_timestamp.astimezone(timezone.utc)
    except (ValueError, TypeError):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={
                "code": "INVALID_TIMESTAMP",
                "message": "A valid timezone-aware ISO-8601 timestamp is required.",
            },
        )

    if abs((now - signed_timestamp).total_seconds()) > settings.REQUEST_POP_WINDOW_SECONDS:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={
                "code": "TIMESTAMP_OUT_OF_WINDOW",
                "message": "Signed timestamp is outside the allowed time window.",
            },
        )

    if challenge.is_used:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "CHALLENGE_USED", "message": "Authentication challenge was already consumed."},
        )
    if ensure_utc(challenge.expires_at) <= now:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "CHALLENGE_EXPIRED", "message": "Authentication challenge expired."},
        )

    consume_res = db.execute(
        update(AuthChallenge)
        .where(AuthChallenge.id == challenge.id, AuthChallenge.is_used.is_(False))
        .values(is_used=True)
    )
    if consume_res.rowcount != 1:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "CHALLENGE_USED", "message": "Authentication challenge was already consumed."},
        )

    payload_bytes = build_challenge_signing_payload(
        nonce_b64=challenge.nonce_b64,
        device_id=device.id,
        document_id=doc.id,
        timestamp_iso=body.timestamp_iso,
    )
    if not verify_ecdsa_p256_signature(device.public_key_spki_b64, payload_bytes, body.signature_b64):
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_SIGNATURE", "message": "Device private key proof-of-possession failed."},
        )

    renewal_code_issued = False
    owner_notification: AppNotification | None = None
    if ensure_utc(device.access_expires_at) <= now:
        pending_request = db.scalar(
            select(RenewalRequest).where(
                RenewalRequest.device_id == device.id,
                RenewalRequest.status == "PENDING",
            )
        )
        if pending_request is None:
            latest_request = db.scalar(
                select(RenewalRequest)
                .where(RenewalRequest.device_id == device.id)
                .order_by(RenewalRequest.requested_at.desc())
                .limit(1)
            )
            if latest_request is not None and latest_request.status == "REJECTED":
                db.commit()
                raise HTTPException(
                    status_code=status.HTTP_403_FORBIDDEN,
                    detail={
                        "code": "RENEWAL_REJECTED",
                        "message": "The Owner declined your last renewal request. Contact the Owner before requesting access again.",
                    },
                )
            pending_request = RenewalRequest(
                grant_id=grant.id,
                device_id=device.id,
                status="PENDING",
                requested_at=now,
            )
            db.add(pending_request)
            db.flush()
            owner_notification = AppNotification(
                recipient_role="OWNER",
                recipient_id=None,
                notification_type="RENEWAL_REQUEST",
                title="Recipient access renewal requested",
                body=f"{grant.recipient_label} requested 24-hour access renewal for '{doc.title}' on {device.device_label}.",
                related_id=pending_request.id,
                created_at=now,
            )
            db.add(owner_notification)
            _record_access_event(db, "renewal_requested", doc, grant, device)
        # Persist challenge consumption and the request before returning the expected
        # approval-required response; the same challenge cannot be replayed.
        db.commit()
        if owner_notification is not None:
            background_tasks.add_task(
                send_notification_to_owner,
                title=owner_notification.title,
                body=owner_notification.body,
                notification_type=owner_notification.notification_type,
                related_id=owner_notification.related_id,
                settings=settings,
                notification_id=owner_notification.id,
            )
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "RENEWAL_REQUESTED",
                "message": "Your access has expired. A renewal request was sent to the Owner; wait for approval, then reopen this PDF.",
            },
        )

    device.last_seen_at = now
    remaining_access_seconds = max(1, int((ensure_utc(device.access_expires_at) - now).total_seconds()))
    token, token_expires_at = issue_access_token(
        device_id=device.id,
        document_id=doc.id,
        activation_ref=device.activation_ref,
        grant_id=grant.id,
        signing_secret=settings.token_signing_secret,
        ttl_seconds=min(settings.TOKEN_TTL_SECONDS, remaining_access_seconds),
        now=now,
    )
    db.commit()

    return TokenExchangeResponse(
        access_token=token,
        token_expires_at=token_expires_at,
        activation_ref=device.activation_ref,
        access_expires_at=ensure_utc(device.access_expires_at),
        renewal_code_issued=renewal_code_issued,
        document=DocumentMetaResponse(
            document_id=doc.id,
            title=doc.title,
            recipient_label=grant.recipient_label,
            owner_note=doc.owner_note,
            file_size_bytes=doc.file_size_bytes,
            page_count=doc.page_count,
            activation_ref=device.activation_ref,
            is_enabled=doc.is_enabled,
            created_at=ensure_utc(doc.created_at),
            server_epoch_seconds=int(now.timestamp()),
        ),
    )


@app.get("/api/v1/documents/{document_id}", response_model=DocumentMetaResponse)
@limiter.limit("60/minute")
def get_document_meta(
    request: Request,
    document_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    doc = auth.document
    now = datetime.now(timezone.utc)
    _record_access_event(db, "document_opened", doc, auth.grant, auth.device)
    db.commit()
    return DocumentMetaResponse(
        document_id=doc.id,
        folder_id=doc.folder_id,
        title=doc.title,
        recipient_label=auth.grant.recipient_label,
        owner_note=doc.owner_note,
        file_size_bytes=doc.file_size_bytes,
        page_count=doc.page_count,
        activation_ref=auth.device.activation_ref,
        is_enabled=doc.is_enabled,
        created_at=ensure_utc(doc.created_at),
        server_epoch_seconds=int(now.timestamp()),
    )


@app.post("/api/v1/documents/{document_id}/prepare", response_model=PdfPreparationStatusResponse)
@limiter.limit("6/minute")
async def start_document_preparation(
    request: Request,
    document_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    doc, grant, device = auth.document, auth.grant, auth.device
    job = db.scalar(
        select(PdfPreparation).where(
            PdfPreparation.document_id == doc.id,
            PdfPreparation.grant_id == grant.id,
            PdfPreparation.device_id == device.id,
        )
    )
    if job is None:
        job = PdfPreparation(
            document_id=doc.id,
            grant_id=grant.id,
            device_id=device.id,
            status="queued",
            page_count=doc.page_count,
            pages_ready=0,
        )
        db.add(job)
        try:
            db.commit()
            db.refresh(job)
        except IntegrityError:
            db.rollback()
            job = db.scalar(
                select(PdfPreparation).where(
                    PdfPreparation.document_id == doc.id,
                    PdfPreparation.grant_id == grant.id,
                    PdfPreparation.device_id == device.id,
                )
            )
            if job is None:
                raise HTTPException(
                    status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                    detail={"code": "PREPARATION_STATE_UNAVAILABLE", "message": "Preparation state could not be created. Retry shortly."},
                )
    if job.status == "ready" and job.pages_ready == job.page_count:
        return _pdf_preparation_status_payload(job)
    if job.status != "processing":
        job.status = "queued"
        if job.page_count != doc.page_count:
            job.pages_ready = 0
        else:
            job.pages_ready = min(max(0, job.pages_ready), doc.page_count)
        job.page_count = doc.page_count
        job.error_code = None
        job.error_message = None
        job.updated_at = datetime.now(timezone.utc)
        db.commit()
    await start_pdf_preparation(job.id, settings)
    return _pdf_preparation_status_payload(job)


@app.get("/api/v1/documents/{document_id}/preparation", response_model=PdfPreparationStatusResponse)
@limiter.limit("90/minute")
async def get_document_preparation_status(
    request: Request,
    document_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    job = db.scalar(
        select(PdfPreparation).where(
            PdfPreparation.document_id == document_id,
            PdfPreparation.grant_id == auth.grant.id,
            PdfPreparation.device_id == auth.device.id,
        )
    )
    if job is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "PREPARATION_NOT_STARTED", "message": "PDF preparation has not been started."},
        )
    if job.status in {"queued", "processing"} and not is_pdf_preparation_running(job.id):
        # A Render restart can interrupt an in-process task. Persisted state lets
        # the next authenticated poll resume preparation instead of hanging forever.
        await start_pdf_preparation(job.id, settings)
    return _pdf_preparation_status_payload(job)


def _pdf_preparation_status_payload(job: PdfPreparation) -> dict:
    page_count = max(1, int(job.page_count))
    ready_pages = min(page_count, max(0, int(job.pages_ready)))
    if job.status == "ready" and ready_pages == page_count:
        percent = 100
    else:
        # Reserve 100% for the committed READY state, not merely the last page write.
        percent = min(99, int(ready_pages * 100 / page_count))
    return {
        "preparation_id": job.id,
        "status": job.status,
        "page_count": page_count,
        "pages_ready": ready_pages,
        "progress_percent": percent,
        "error_code": job.error_code,
        "error_message": job.error_message,
    }


@app.get("/api/v1/documents/{document_id}/pages/{page_number}")
@limiter.limit("90/minute")
async def get_watermarked_page_image(
    request: Request,
    document_id: str,
    page_number: int,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    doc, grant, device = auth.document, auth.grant, auth.device
    if page_number < 1 or page_number > doc.page_count:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "PAGE_NOT_FOUND", "message": "Requested page number is out of range."},
        )
    job = db.scalar(
        select(PdfPreparation).where(
            PdfPreparation.document_id == doc.id,
            PdfPreparation.grant_id == grant.id,
            PdfPreparation.device_id == device.id,
        )
    )
    if job is None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "PDF_NOT_READY", "message": "PDF preparation has not been started for this device."},
        )
    if page_number > job.pages_ready:
        if job.status == "failed":
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail={
                    "code": "PAGE_PREPARATION_FAILED",
                    "message": "This page could not be prepared. Reopen the document to resume from the first unfinished page.",
                },
            )
        raise HTTPException(
            status_code=425,
            detail={
                "code": "PAGE_PREPARING",
                "message": "This page is still being prepared. FolioVault will retry automatically.",
            },
            headers={"Retry-After": "2"},
        )

    cache_key = f"{doc.id}:{grant.id}:{device.id}"
    cached_png = get_cached_watermarked_page_png(
        cache_key,
        page_number,
        grant.recipient_label,
        device.activation_ref,
        settings,
    )
    if cached_png is not None:
        return Response(
            content=cached_png,
            media_type="image/png",
            headers={
                "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
                "Pragma": "no-cache",
                "X-Content-Type-Options": "nosniff",
                "X-FolioVault-Page-Cache": "HIT",
                "X-FolioVault-PDF-Cache": "PREPARED",
            },
        )

    blob_key = prepared_page_blob_key(doc.id, grant.id, device.id, page_number)
    store = get_blob_store(settings)
    try:
        encrypted_page = await asyncio.to_thread(store.get_encrypted_blob, blob_key)
    except Exception as exc:
        provider_response = getattr(exc, "response", None)
        provider_code = (
            provider_response.get("Error", {}).get("Code")
            if isinstance(provider_response, dict)
            else None
        )
        if isinstance(exc, FileNotFoundError) or provider_code in {"NoSuchKey", "404", "NotFound"}:
            job.status = "failed"
            job.pages_ready = min(job.pages_ready, page_number - 1)
            job.error_code = "PREPARED_PAGE_MISSING"
            job.error_message = "A prepared page is missing. Reopen the document to prepare it again."
            job.updated_at = datetime.now(timezone.utc)
            db.commit()
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail={"code": "PREPARED_PAGE_MISSING", "message": "A prepared page is missing. Reopen the document to prepare it again."},
            ) from exc
        # A storage/network outage is not evidence of corruption. Preserve READY
        # state so the client can retry instead of needlessly rerendering the PDF.
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "PREPARED_PAGE_STORAGE_UNAVAILABLE", "message": "Prepared page storage is temporarily unavailable. Retry shortly."},
        ) from exc

    try:
        png_bytes = await asyncio.to_thread(
            decrypt_prepared_page,
            payload=encrypted_page,
            settings=settings,
            document_id=doc.id,
            grant_id=grant.id,
            device_id=device.id,
            activation_ref=device.activation_ref,
            page_number=page_number,
        )
        cache_watermarked_page_png(
            cache_key,
            page_number,
            grant.recipient_label,
            device.activation_ref,
            settings,
            png_bytes,
        )
    except Exception as exc:
        job.status = "failed"
        job.pages_ready = min(job.pages_ready, page_number - 1)
        job.error_code = "PREPARED_PAGE_INTEGRITY_FAILED"
        job.error_message = "A prepared page failed integrity verification. Reopen the document to prepare it again."
        job.updated_at = datetime.now(timezone.utc)
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail={"code": "PREPARED_PAGE_INTEGRITY_FAILED", "message": "The prepared page could not be verified."},
        ) from exc
    return Response(
        content=png_bytes,
        media_type="image/png",
        headers={
            "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
            "Pragma": "no-cache",
            "X-Content-Type-Options": "nosniff",
            "X-FolioVault-Page-Cache": "MISS",
            "X-FolioVault-PDF-Cache": "PREPARED",
        },
    )


_CHAT_LANGUAGE_WARNING = (
    "This message contains language that FolioVault does not allow. "
    "The message was not sent. Please use respectful language. "
    "Hadith: “Whoever believes in Allah and the Last Day should speak good or remain silent.” "
    "(Sahih al-Bukhari 6018; Sahih Muslim 47)."
)


def _increment_device_policy_strikes(db: Session, key_fingerprint: str, now: datetime) -> int:
    """Atomically increment the Recipient strike counter shared by every grant for one key."""
    dialect_name = db.bind.dialect.name if db.bind is not None else ""
    insert_fn = pg_insert if dialect_name == "postgresql" else sqlite_insert if dialect_name == "sqlite" else None
    if insert_fn is None:
        raise RuntimeError(f"Unsupported database dialect for policy-strike accounting: {dialect_name}")

    statement = insert_fn(DevicePolicyState).values(
        id=str(uuid.uuid4()),
        key_fingerprint=key_fingerprint,
        violation_count=1,
        permanently_banned=False,
        last_violation_at=now,
        created_at=now,
        updated_at=now,
    )
    statement = statement.on_conflict_do_update(
        index_elements=[DevicePolicyState.key_fingerprint],
        set_={
            "violation_count": DevicePolicyState.violation_count + 1,
            "last_violation_at": now,
            "updated_at": now,
        },
    ).returning(DevicePolicyState.violation_count)
    count = int(db.execute(statement).scalar_one())
    if count >= 2:
        db.execute(
            update(DevicePolicyState)
            .where(DevicePolicyState.key_fingerprint == key_fingerprint)
            .values(permanently_banned=True, updated_at=now)
        )
    return count


def _reset_device_policy_states(db: Session, fingerprints: set[str], now: datetime) -> None:
    """Clear app-wide ban state and linked per-grant strike rows after Owner review."""
    if not fingerprints:
        return
    db.execute(
        update(DevicePolicyState)
        .where(DevicePolicyState.key_fingerprint.in_(fingerprints))
        .values(
            violation_count=0,
            permanently_banned=False,
            last_violation_at=None,
            updated_at=now,
        )
    )
    db.execute(
        update(CapturePolicyState)
        .where(CapturePolicyState.key_fingerprint.in_(fingerprints))
        .values(
            capture_count=0,
            temporary_banned_until=None,
            permanently_banned=False,
            last_capture_at=None,
            updated_at=now,
        )
    )
    db.execute(
        update(ChatModerationState)
        .where(ChatModerationState.device_key_fingerprint.in_(fingerprints))
        .values(
            violation_count=0,
            permanently_banned=False,
            device_key_fingerprint=None,
            updated_at=now,
        )
    )


def _enforce_chat_language(db: Session, grant_id: str, sender_role: str, text_body: str, device_key_fingerprint: str | None = None) -> None:
    state = db.scalar(
        select(ChatModerationState).where(
            ChatModerationState.grant_id == grant_id,
            ChatModerationState.sender_role == sender_role,
        )
    )
    if state is not None and state.permanently_banned:
        if state.device_key_fingerprint is not None:
            raise HTTPException(
                status_code=403,
                detail={"code": "DEVICE_POLICY_BANNED", "message": "FolioVault Recipient access is disabled for this registered device key after repeated policy violations. Contact the Owner for review."},
            )
        raise HTTPException(
            status_code=403,
            detail={"code": "CHAT_PERMANENTLY_BANNED", "message": "Chat access is permanently disabled for this grant after repeated language violations."},
        )
    if not has_prohibited_language(text_body):
        return

    now = datetime.now(timezone.utc)
    if state is None:
        state = ChatModerationState(grant_id=grant_id, sender_role=sender_role)
        db.add(state)
        db.flush()

    global_device_count: int | None = None
    if sender_role == "recipient" and device_key_fingerprint is not None:
        global_device_count = _increment_device_policy_strikes(db, device_key_fingerprint, now)
        state.device_key_fingerprint = device_key_fingerprint

    state.violation_count += 1
    state.last_violation_at = now
    state.updated_at = now
    strike_count = global_device_count if global_device_count is not None else state.violation_count

    if strike_count >= 2:
        state.permanently_banned = True
        db.commit()
        if sender_role == "recipient" and device_key_fingerprint is not None:
            raise HTTPException(
                status_code=403,
                detail={"code": "DEVICE_POLICY_BANNED", "message": "FolioVault access has been disabled for this registered device key after 2 language-filter violations. Contact the Owner for review."},
            )
        raise HTTPException(
            status_code=403,
            detail={"code": "CHAT_PERMANENTLY_BANNED", "message": "Chat access has been permanently disabled for this grant after 2 language-filter violations. Contact the Owner if this was a mistake."},
        )

    db.commit()
    raise HTTPException(
        status_code=422,
        detail={"code": "CHAT_LANGUAGE_WARNING", "message": f"CHAT_LANGUAGE_WARNING:{strike_count}: {_CHAT_LANGUAGE_WARNING}"},
    )


def _reject_chat_request_opening_message(
    db: Session,
    chat_request: ChatMessageRequest,
    now: datetime,
) -> None:
    """Keep a declined request's opening message out of later review queues."""
    opening_message = db.scalar(
        select(ChatMessage).where(ChatMessage.message_request_id == chat_request.id)
    )
    if opening_message is None:
        return
    if opening_message.read_at is None:
        opening_message.read_at = now
    if opening_message.moderation_status == "pending_review":
        opening_message.moderation_status = "rejected"
        opening_message.moderation_reason = "request_declined"


@app.post("/api/v1/owner/chat/requests", response_model=ChatRequestItem)
@limiter.limit("10/hour")
def owner_create_chat_request(
    request: Request,
    body: RecipientChatRequestCreate,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    """Owner cannot initiate chat; the Recipient must request it first."""
    raise HTTPException(
        status_code=403,
        detail={"code": "RECIPIENT_INITIATES_CHAT", "message": "Recipient must initiate a chat request."},
    )


@app.post("/api/v1/chat/requests", response_model=ChatRequestItem, status_code=201)
@limiter.limit("10/hour")
def recipient_create_chat_request(
    request: Request,
    body: RecipientChatRequestCreate,
    background_tasks: BackgroundTasks,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Recipient initiates a text-only chat request from their grant-bound device."""
    initial_message = body.initial_message.strip()
    if not initial_message:
        raise HTTPException(status_code=422, detail={"code": "EMPTY_MESSAGE", "message": "Message cannot be empty."})
    grant = db.get(RecipientGrant, auth.grant.id)
    if grant is None or grant.is_revoked:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Active recipient grant not found."})
    document = db.get(Document, grant.document_id)
    if document is None or not document.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": "The document is not active."})
    _enforce_chat_language(db, grant.id, "recipient", initial_message, auth.device.key_fingerprint)
    conversation = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == grant.id))
    if conversation is None:
        conversation = ChatConversation(grant_id=grant.id, is_closed=False)
        db.add(conversation)
        db.flush()
    elif conversation.is_closed:
        raise HTTPException(status_code=409, detail={"code": "CHAT_CLOSED", "message": "This chat has been closed."})
    pending = db.scalar(
        select(ChatMessageRequest).where(
            ChatMessageRequest.grant_id == grant.id,
            ChatMessageRequest.status == "pending",
        )
    )
    if pending is not None:
        raise HTTPException(status_code=409, detail={"code": "REQUEST_PENDING", "message": "A chat request is already pending."})
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "recipient", now)
    message_request = ChatMessageRequest(
        conversation_id=conversation.id,
        grant_id=grant.id,
        status="pending",
        initial_message=initial_message,
    )
    db.add(message_request)
    db.commit()
    db.refresh(message_request)
    background_tasks.add_task(
        send_notification_to_owner,
        title="New chat request",
        body="A recipient requested a private conversation. Open Chats to review it.",
        notification_type="CHAT_REQUEST_PENDING",
        related_id=conversation.id,
        settings=settings,
        notification_id=message_request.id,
    )
    return ChatRequestItem(
        request_id=message_request.id,
        conversation_id=message_request.conversation_id,
        status=message_request.status,
        initial_message=message_request.initial_message,
        created_at=message_request.created_at,
        decided_at=message_request.decided_at,
    )


@app.get("/api/v1/chat/requests", response_model=list[ChatRequestItem])
@limiter.limit("30/minute")
def recipient_list_chat_requests(
    request: Request,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    """Recipient can see only requests attached to the exact grant/device context."""
    rows = db.scalars(
        select(ChatMessageRequest)
        .where(ChatMessageRequest.grant_id == auth.grant.id)
        .order_by(ChatMessageRequest.created_at.desc())
        .limit(50)
    ).all()
    conversation_ids = {row.conversation_id for row in rows}
    if conversation_ids:
        active_at = datetime.now(timezone.utc)
        request_ids = [row.id for row in rows]
        opening_messages = db.scalars(
            select(ChatMessage).where(
                ChatMessage.message_request_id.in_(request_ids),
                ChatMessage.read_at.is_(None),
                ChatMessage.is_deleted.is_(False),
            )
        ).all()
        for message in opening_messages:
            message.read_at = active_at
        conversations = db.scalars(select(ChatConversation).where(ChatConversation.id.in_(conversation_ids))).all()
        for conversation in conversations:
            _touch_chat_presence(conversation, "recipient", active_at)
        db.commit()
    return [
        ChatRequestItem(
            request_id=row.id,
            conversation_id=row.conversation_id,
            status=row.status,
            initial_message=row.initial_message,
            created_at=row.created_at,
            decided_at=row.decided_at,
        )
        for row in rows
    ]


@app.post("/api/v1/chat/requests/{request_id}/decision", response_model=ChatRequestItem)
@limiter.limit("10/hour")
def recipient_decide_chat_request(
    request: Request,
    request_id: str,
    body: ChatRequestDecision,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    """Recipient cannot approve their own chat request."""
    raise HTTPException(
        status_code=403,
        detail={"code": "OWNER_DECISION_REQUIRED", "message": "The Owner must accept or reject this chat request."},
    )


@app.post("/api/v1/owner/chat/requests/{request_id}/decision", response_model=ChatRequestItem)
@limiter.limit("10/hour")
def owner_decide_chat_request(
    request: Request,
    request_id: str,
    body: ChatRequestDecision,
    background_tasks: BackgroundTasks,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    row = db.get(ChatMessageRequest, request_id)
    if row is None:
        raise HTTPException(status_code=404, detail={"code": "CHAT_REQUEST_NOT_FOUND", "message": "Chat request not found."})
    if row.status != "pending":
        raise HTTPException(status_code=409, detail={"code": "CHAT_REQUEST_ALREADY_DECIDED", "message": "This request has already been decided."})
    grant = db.get(RecipientGrant, row.grant_id)
    document = db.get(Document, grant.document_id) if grant else None
    conversation = db.get(ChatConversation, row.conversation_id)
    if grant is None or grant.is_revoked or document is None or not document.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "GRANT_INACTIVE", "message": "This recipient grant is inactive."})
    if conversation is None or conversation.is_closed:
        raise HTTPException(status_code=409, detail={"code": "CHAT_CLOSED", "message": "This chat is unavailable."})
    now = datetime.now(timezone.utc)
    row.status = "accepted" if body.accept else "rejected"
    row.decided_at = now
    if body.accept:
        db.add(ChatMessage(
            conversation_id=conversation.id,
            message_request_id=row.id,
            sender_role="recipient",
            sender_label=grant.recipient_label,
            body=row.initial_message,
            moderation_status="approved",
            read_at=now,
        ))
    else:
        _reject_chat_request_opening_message(db, row, now)
    conversation.updated_at = now
    _touch_chat_presence(conversation, "owner", now)
    db.commit()
    db.refresh(row)
    background_tasks.add_task(
        send_notification_to_grant,
        grant.id,
        title="Chat request updated",
        body="The Owner responded to your chat request. Open Chats to continue.",
        notification_type="CHAT_REQUEST_ACCEPTED" if body.accept else "CHAT_REQUEST_REJECTED",
        related_id=conversation.id,
        settings=settings,
        notification_id=row.id,
    )
    return ChatRequestItem(
        request_id=row.id,
        conversation_id=row.conversation_id,
        status=row.status,
        initial_message=row.initial_message,
        created_at=row.created_at,
        decided_at=row.decided_at,
    )


def _chat_message_item(row: ChatMessage) -> ChatMessageItem:
    return ChatMessageItem(
        message_id=row.id,
        sender_role=row.sender_role,
        sender_label="FolioVault Owner" if row.sender_role == "owner" else row.sender_label,
        body=None if row.is_deleted else row.body,
        moderation_status=row.moderation_status,
        created_at=row.created_at,
        edited_at=row.edited_at,
        read_at=row.read_at,
    )


def _touch_chat_presence(conversation: ChatConversation, role: str, now: datetime) -> None:
    if role == "owner":
        conversation.owner_last_active_at = now
    elif role == "recipient":
        conversation.recipient_last_active_at = now
    else:
        raise ValueError("Unsupported chat participant role.")


def _chat_message_visible_in_timeline(row: ChatMessage, participant_role: str) -> bool:
    return row.moderation_status == "approved" or (
        row.sender_role == participant_role and row.moderation_status in {"pending_review", "rejected"}
    )


def _chat_presence_response(conversation: ChatConversation, now: datetime) -> ChatPresenceResponse:
    owner_seen = ensure_utc(conversation.owner_last_active_at) if conversation.owner_last_active_at else None
    recipient_seen = ensure_utc(conversation.recipient_last_active_at) if conversation.recipient_last_active_at else None
    cutoff = now - timedelta(seconds=120)
    return ChatPresenceResponse(
        owner_online=owner_seen is not None and owner_seen >= cutoff,
        recipient_online=recipient_seen is not None and recipient_seen >= cutoff,
        owner_last_active_at=owner_seen,
        recipient_last_active_at=recipient_seen,
        online_window_seconds=120,
    )


@app.post("/api/v1/chat/conversations/{conversation_id}/block")
@limiter.limit("10/hour")
def recipient_block_chat(
    request: Request,
    conversation_id: str,
    background_tasks: BackgroundTasks,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.grant_id != auth.grant.id:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat not found for this grant."})
    conversation.is_closed = True
    conversation.updated_at = datetime.now(timezone.utc)
    db.add(AppNotification(
        recipient_role="OWNER",
        recipient_id=None,
        notification_type="CHAT_BLOCKED_BY_RECIPIENT",
        title="Recipient blocked this chat",
        body=f"Recipient {auth.grant.recipient_label} blocked chat for grant {auth.grant.id}.",
        related_id=conversation.id,
    ))
    db.commit()
    background_tasks.add_task(
        send_notification_to_owner,
        title="Chat status updated",
        body="A recipient blocked a private conversation. Open Chats to review it.",
        notification_type="CHAT_BLOCKED_BY_RECIPIENT",
        related_id=conversation.id,
        settings=settings,
    )
    return {"status": "chat_blocked"}


@app.post("/api/v1/chat/conversations/{conversation_id}/report")
@limiter.limit("5/hour")
def recipient_report_chat(
    request: Request,
    conversation_id: str,
    body: ChatReportRequest,
    background_tasks: BackgroundTasks,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.grant_id != auth.grant.id:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat not found for this grant."})
    reason = body.reason.strip()
    if len(reason) < 5:
        raise HTTPException(status_code=422, detail={"code": "REPORT_REASON_REQUIRED", "message": "Provide a short report reason."})
    db.add(AppNotification(
        recipient_role="OWNER",
        recipient_id=None,
        notification_type="CHAT_REPORT",
        title="Recipient reported a chat",
        body=f"Recipient {auth.grant.recipient_label} reported grant {auth.grant.id}: {reason}"[:500],
        related_id=conversation.id,
    ))
    db.commit()
    background_tasks.add_task(
        send_notification_to_owner,
        title="Chat report received",
        body="A recipient submitted a chat report. Open Chats to review it.",
        notification_type="CHAT_REPORT",
        related_id=conversation.id,
        settings=settings,
    )
    return {"status": "report_submitted"}


@app.post("/api/v1/owner/chat/conversations/{conversation_id}/block")
@limiter.limit("30/hour")
def owner_block_chat(
    request: Request,
    conversation_id: str,
    background_tasks: BackgroundTasks,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat not found."})
    conversation.is_closed = True
    conversation.updated_at = datetime.now(timezone.utc)
    grant = db.get(RecipientGrant, conversation.grant_id)
    if grant is not None:
        db.add(AppNotification(
            recipient_role="RECIPIENT",
            recipient_id=grant.id,
            notification_type="CHAT_BLOCKED_BY_OWNER",
            title="Owner paused this chat",
            body="The Owner has paused this conversation. PDF access is managed separately.",
            related_id=conversation.id,
        ))
    db.commit()
    if grant is not None:
        background_tasks.add_task(
            send_notification_to_grant,
            grant.id,
            title="Chat status updated",
            body="The Owner paused this private conversation. Open Chats for details.",
            notification_type="CHAT_BLOCKED_BY_OWNER",
            related_id=conversation.id,
            settings=settings,
        )
    return {"status": "chat_blocked"}


@app.post("/api/v1/owner/chat/conversations/{conversation_id}/unblock")
@limiter.limit("30/hour")
def owner_unblock_chat(
    request: Request,
    conversation_id: str,
    background_tasks: BackgroundTasks,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat not found."})
    grant = db.get(RecipientGrant, conversation.grant_id)
    if grant is None or grant.is_revoked:
        raise HTTPException(status_code=403, detail={"code": "GRANT_INACTIVE", "message": "Recipient grant is inactive."})
    conversation.is_closed = False
    conversation.updated_at = datetime.now(timezone.utc)
    db.add(AppNotification(
        recipient_role="RECIPIENT",
        recipient_id=grant.id,
        notification_type="CHAT_REOPENED",
        title="Owner reopened this chat",
        body="The Owner reopened the conversation.",
        related_id=conversation.id,
    ))
    db.commit()
    background_tasks.add_task(
        send_notification_to_grant,
        grant.id,
        title="Chat reopened",
        body="The Owner reopened your private conversation. Open Chats to continue.",
        notification_type="CHAT_REOPENED",
        related_id=conversation.id,
        settings=settings,
    )
    return {"status": "chat_reopened"}


@app.post("/api/v1/owner/chat/conversations/{conversation_id}/presence", response_model=ChatPresenceResponse)
@limiter.limit("60/minute")
def owner_chat_presence(
    request: Request,
    conversation_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    grant = db.get(RecipientGrant, conversation.grant_id)
    document = db.get(Document, grant.document_id) if grant else None
    if grant is None or grant.is_revoked or document is None or not document.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "GRANT_INACTIVE", "message": "Chat is unavailable because this recipient grant is inactive."})
    accepted = db.scalar(select(ChatMessageRequest.id).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.status == "accepted",
    ))
    if accepted is None:
        raise HTTPException(status_code=403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Chat request must be accepted first."})
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "owner", now)
    db.commit()
    return _chat_presence_response(conversation, now)


@app.post("/api/v1/chat/conversations/{conversation_id}/presence", response_model=ChatPresenceResponse)
@limiter.limit("60/minute")
def recipient_chat_presence(
    request: Request,
    conversation_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.grant_id != auth.grant.id or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    accepted = db.scalar(select(ChatMessageRequest.id).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.status == "accepted",
    ))
    if accepted is None:
        raise HTTPException(status_code=403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Chat request must be accepted first."})
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "recipient", now)
    db.commit()
    return _chat_presence_response(conversation, now)


@app.post("/api/v1/chat/conversations/{conversation_id}/messages", response_model=ChatMessageItem)
@limiter.limit("30/minute")
def recipient_send_chat_message(
    request: Request,
    conversation_id: str,
    body: ChatMessageCreate,
    background_tasks: BackgroundTasks,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Recipient text messages are queued for participant review; no audio/blob storage."""
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.grant_id != auth.grant.id or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    accepted = db.scalar(
        select(ChatMessageRequest.id).where(
            ChatMessageRequest.conversation_id == conversation.id,
            ChatMessageRequest.status == "accepted",
        )
    )
    if accepted is None:
        raise HTTPException(status_code=403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Recipient must accept the message request first."})
    text_body = body.body.strip()
    if not text_body:
        raise HTTPException(status_code=422, detail={"code": "EMPTY_MESSAGE", "message": "Message cannot be empty."})
    _enforce_chat_language(db, auth.grant.id, "recipient", text_body, auth.device.key_fingerprint)
    row = ChatMessage(
        conversation_id=conversation.id,
        sender_role="recipient",
        sender_label=auth.grant.recipient_label,
        body=text_body,
        moderation_status="pending_review",
    )
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "recipient", now)
    db.add(row)
    conversation.updated_at = now
    db.commit()
    db.refresh(row)
    background_tasks.add_task(
        send_notification_to_owner,
        title="New secure message",
        body="A recipient sent a message for review. Open Chats to review it.",
        notification_type="CHAT_MESSAGE_PENDING_REVIEW",
        related_id=conversation.id,
        settings=settings,
        notification_id=row.id,
    )
    return _chat_message_item(row)


@app.post("/api/v1/owner/chat/conversations/{conversation_id}/messages", response_model=ChatMessageItem)
@limiter.limit("30/minute")
def owner_send_chat_message(
    request: Request,
    conversation_id: str,
    body: ChatMessageCreate,
    background_tasks: BackgroundTasks,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    grant = db.get(RecipientGrant, conversation.grant_id)
    document = db.get(Document, grant.document_id) if grant else None
    if grant is None or grant.is_revoked or document is None or not document.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "GRANT_INACTIVE", "message": "Chat is unavailable because this recipient grant is inactive."})
    accepted = db.scalar(
        select(ChatMessageRequest.id).where(
            ChatMessageRequest.conversation_id == conversation.id,
            ChatMessageRequest.status == "accepted",
        )
    )
    if accepted is None:
        raise HTTPException(status_code=403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Recipient must accept the message request first."})
    text_body = body.body.strip()
    if not text_body:
        raise HTTPException(status_code=422, detail={"code": "EMPTY_MESSAGE", "message": "Message cannot be empty."})
    _enforce_chat_language(db, grant.id, "owner", text_body)
    row = ChatMessage(
        conversation_id=conversation.id,
        sender_role="owner",
        sender_label="FolioVault Owner",
        body=text_body,
        moderation_status="pending_review",
    )
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "owner", now)
    db.add(row)
    conversation.updated_at = now
    db.commit()
    db.refresh(row)
    background_tasks.add_task(
        send_notification_to_grant,
        grant.id,
        title="New secure message",
        body="FolioVault Owner sent a message for review. Open Chats to review it.",
        notification_type="CHAT_MESSAGE_PENDING_REVIEW",
        related_id=conversation.id,
        settings=settings,
        notification_id=row.id,
    )
    return _chat_message_item(row)


@app.get("/api/v1/chat/conversations/{conversation_id}/messages", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def recipient_list_chat_messages(
    request: Request,
    conversation_id: str,
    mark_read: bool = False,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.grant_id != auth.grant.id or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    accepted = db.scalar(select(ChatMessageRequest.id).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.status == "accepted",
    ))
    if accepted is None:
        raise HTTPException(status_code=403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Recipient must accept the chat request first."})
    rows = db.scalars(
        select(ChatMessage)
        .where(ChatMessage.conversation_id == conversation.id, ChatMessage.is_deleted.is_(False))
        .order_by(ChatMessage.created_at.desc(), ChatMessage.id.desc())
        .limit(200)
    ).all()
    rows = list(reversed(rows))
    # Pending messages written by the other participant are only available in the review queue.
    visible_rows = [row for row in rows if _chat_message_visible_in_timeline(row, "recipient")]
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "recipient", now)
    changed = False
    if mark_read:
        for row in visible_rows:
            if row.sender_role == "owner" and row.moderation_status == "approved" and row.read_at is None:
                row.read_at = now
                changed = True
    if changed or conversation.recipient_last_active_at == now:
        db.commit()
    return [_chat_message_item(row) for row in visible_rows]


@app.get("/api/v1/owner/chat/grants/{grant_id}/requests", response_model=list[ChatRequestItem])
@limiter.limit("30/minute")
def owner_list_chat_requests(
    request: Request,
    grant_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    conversation = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == grant_id))
    if conversation is None:
        return []
    rows = db.scalars(
        select(ChatMessageRequest)
        .where(ChatMessageRequest.conversation_id == conversation.id)
        .order_by(ChatMessageRequest.created_at.desc())
        .limit(50)
    ).all()
    return [
        ChatRequestItem(
            request_id=row.id,
            conversation_id=row.conversation_id,
            status=row.status,
            initial_message=row.initial_message,
            created_at=row.created_at,
            decided_at=row.decided_at,
        )
        for row in rows
    ]


@app.get("/api/v1/owner/chat/grants/{grant_id}/messages", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def owner_list_chat_messages(
    request: Request,
    grant_id: str,
    mark_read: bool = False,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    conversation = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == grant_id))
    if conversation is None:
        return []
    banned_state = db.scalar(
        select(ChatModerationState).where(
            ChatModerationState.grant_id == conversation.grant_id,
            ChatModerationState.permanently_banned.is_(True),
        )
    )
    if banned_state is not None:
        if banned_state.device_key_fingerprint is not None:
            raise HTTPException(
                status_code=403,
                detail={"code": "DEVICE_POLICY_BANNED", "message": "A FolioVault Recipient device-key ban is active. Review and reset it to restore access across grants using this key."},
            )
        raise HTTPException(
            status_code=403,
            detail={"code": "CHAT_PERMANENTLY_BANNED", "message": "A chat language-filter ban is active for this grant. Review and reset it to restore chat."},
        )
    rows = db.scalars(
        select(ChatMessage)
        .where(ChatMessage.conversation_id == conversation.id, ChatMessage.is_deleted.is_(False))
        .order_by(ChatMessage.created_at.desc(), ChatMessage.id.desc())
        .limit(200)
    ).all()
    rows = list(reversed(rows))
    visible_rows = [row for row in rows if _chat_message_visible_in_timeline(row, "owner")]
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "owner", now)
    changed = False
    if mark_read:
        for row in visible_rows:
            if row.sender_role == "recipient" and row.moderation_status == "approved" and row.read_at is None:
                row.read_at = now
                changed = True
    if changed or conversation.owner_last_active_at == now:
        db.commit()
    return [_chat_message_item(row) for row in visible_rows]


@app.get("/api/v1/chat/conversations/{conversation_id}/review-queue", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def recipient_list_chat_review_queue(
    request: Request,
    conversation_id: str,
    mark_read: bool = False,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.grant_id != auth.grant.id or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    accepted = db.scalar(select(ChatMessageRequest.id).where(
        ChatMessageRequest.conversation_id == conversation.id,
        ChatMessageRequest.status == "accepted",
    ))
    if accepted is None:
        raise HTTPException(status_code=403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Recipient must accept the chat request first."})
    rows = db.scalars(
        select(ChatMessage)
        .where(
            ChatMessage.conversation_id == conversation.id,
            ChatMessage.sender_role == "owner",
            ChatMessage.moderation_status == "pending_review",
            ChatMessage.is_deleted.is_(False),
        )
        .order_by(ChatMessage.created_at.desc(), ChatMessage.id.desc())
        .limit(200)
    ).all()
    rows = list(reversed(rows))
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "recipient", now)
    if mark_read:
        for row in rows:
            if row.read_at is None:
                row.read_at = now
    db.commit()
    return [_chat_message_item(row) for row in rows]


@app.get("/api/v1/owner/chat/grants/{grant_id}/review-queue", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def owner_list_chat_review_queue(
    request: Request,
    grant_id: str,
    mark_read: bool = False,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    conversation = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == grant_id))
    if conversation is None:
        return []
    rows = db.scalars(
        select(ChatMessage)
        .where(
            ChatMessage.conversation_id == conversation.id,
            ChatMessage.sender_role == "recipient",
            ChatMessage.moderation_status == "pending_review",
            ChatMessage.is_deleted.is_(False),
        )
        .order_by(ChatMessage.created_at.desc(), ChatMessage.id.desc())
        .limit(200)
    ).all()
    rows = list(reversed(rows))
    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "owner", now)
    if mark_read:
        for row in rows:
            if row.read_at is None:
                row.read_at = now
    db.commit()
    return [_chat_message_item(row) for row in rows]


@app.post("/api/v1/chat/messages/{message_id}/review", response_model=ChatMessageItem)
@limiter.limit("30/minute")
def recipient_review_owner_message(
    request: Request,
    message_id: str,
    body: ChatMessageDecision,
    background_tasks: BackgroundTasks,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    row = db.get(ChatMessage, message_id)
    conversation = db.get(ChatConversation, row.conversation_id) if row else None
    if row is None or conversation is None or conversation.grant_id != auth.grant.id or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_MESSAGE_NOT_FOUND", "message": "Message not found."})
    if row.sender_role != "owner" or row.moderation_status != "pending_review":
        raise HTTPException(status_code=409, detail={"code": "MESSAGE_NOT_REVIEWABLE", "message": "This message is not awaiting recipient review."})
    now = datetime.now(timezone.utc)
    row.moderation_status = "approved" if body.approve else "rejected"
    row.moderation_reason = "recipient_review"
    row.read_at = row.read_at or now
    _touch_chat_presence(conversation, "recipient", now)
    db.commit()
    db.refresh(row)
    background_tasks.add_task(
        send_notification_to_owner,
        title="Message review updated",
        body="The Recipient reviewed an Owner message. Open Chats to view the conversation.",
        notification_type="CHAT_MESSAGE_REVIEWED",
        related_id=conversation.id,
        settings=settings,
        notification_id=row.id,
    )
    return _chat_message_item(row)


@app.post("/api/v1/security/capture-event")
@limiter.limit("5/day")
def report_capture_event(
    request: Request,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Record a client-reported Android recording-visibility event for its registered key.

    Android does not provide universal screenshot/camera detection. This endpoint
    accepts a signed device report and must not be described as proof of capture.
    """
    now = datetime.now(timezone.utc)
    dialect_name = db.bind.dialect.name if db.bind is not None else ""
    insert_fn = pg_insert if dialect_name == "postgresql" else sqlite_insert if dialect_name == "sqlite" else None
    if insert_fn is None:
        raise RuntimeError(f"Unsupported database dialect for capture policy: {dialect_name}")

    fingerprint = auth.device.key_fingerprint
    statement = insert_fn(CapturePolicyState).values(
        id=str(uuid.uuid4()),
        key_fingerprint=fingerprint,
        capture_count=1,
        temporary_banned_until=None,
        permanently_banned=False,
        last_capture_at=now,
        created_at=now,
        updated_at=now,
    ).on_conflict_do_update(
        index_elements=[CapturePolicyState.key_fingerprint],
        set_={
            "capture_count": CapturePolicyState.capture_count + 1,
            "last_capture_at": now,
            "updated_at": now,
        },
    ).returning(CapturePolicyState.capture_count)
    count = int(db.execute(statement).scalar_one())
    state = db.scalar(
        select(CapturePolicyState).where(CapturePolicyState.key_fingerprint == fingerprint)
    )
    if state is None:
        db.rollback()
        raise HTTPException(status_code=500, detail={"code": "CAPTURE_POLICY_STATE_MISSING", "message": "Capture policy state could not be loaded."})

    if count == 1:
        outcome = "warning"
        message = "Screen recording was reported. A repeated confirmed report will temporarily disable this registered key."
    elif count == 2:
        ban_days = settings.CAPTURE_TEMPORARY_BAN_DAYS
        state.temporary_banned_until = now + timedelta(days=ban_days)
        outcome = "temporary_ban"
        message = f"Access for this registered key is temporarily disabled for {ban_days} days after the second reported event."
    else:
        state.temporary_banned_until = None
        state.permanently_banned = True
        outcome = "permanent_ban"
        message = "Access for this registered key is permanently disabled after another reported event following the temporary ban."
    state.updated_at = now
    _record_access_event(
        db,
        {
            "warning": "capture_policy_warning",
            "temporary_ban": "capture_policy_temporary_ban",
            "permanent_ban": "capture_policy_permanent_ban",
        }[outcome],
        auth.document,
        auth.grant,
        auth.device,
    )
    db.commit()
    return {
        "status": outcome,
        "capture_count": count,
        "temporary_ban_days": settings.CAPTURE_TEMPORARY_BAN_DAYS if outcome == "temporary_ban" else None,
        "temporary_banned_until": ensure_utc(state.temporary_banned_until).isoformat() if state.temporary_banned_until else None,
        "permanently_banned": state.permanently_banned,
        "message": message,
        "source": "signed_client_report_android_recording_visibility",
    }


@app.post("/api/v1/owner/grants/{grant_id}/capture-ban/reset", response_model=OwnerActionResponse)
@app.post("/api/v1/owner/chat/grants/{grant_id}/language-ban/reset", response_model=OwnerActionResponse)
@limiter.limit("10/hour")
def owner_reset_chat_language_ban(
    request: Request,
    grant_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    """Owner explicitly restores chat after reviewing a language-filter ban."""
    grant = db.get(RecipientGrant, grant_id)
    if grant is None:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Recipient grant not found."})

    if request.url.path.endswith("/capture-ban/reset"):
        fingerprints = set(db.scalars(
            select(DeviceBinding.key_fingerprint).where(DeviceBinding.grant_id == grant.id)
        ).all())
        now = datetime.now(timezone.utc)
        if fingerprints:
            db.execute(
                update(CapturePolicyState)
                .where(CapturePolicyState.key_fingerprint.in_(fingerprints))
                .values(
                    capture_count=0,
                    temporary_banned_until=None,
                    permanently_banned=False,
                    last_capture_at=None,
                    updated_at=now,
                )
            )
        document = db.get(Document, grant.document_id)
        device = db.scalar(
            select(DeviceBinding)
            .where(DeviceBinding.grant_id == grant.id)
            .order_by(DeviceBinding.created_at.desc())
        )
        if document is not None:
            _record_access_event(db, "capture_policy_ban_reset", document, grant, device)
        db.commit()
        return OwnerActionResponse(status="capture_policy_reset")

    grant_states = db.scalars(
        select(ChatModerationState).where(ChatModerationState.grant_id == grant.id)
    ).all()
    fingerprints: set[str] = set()
    for state in grant_states:
        legacy_fingerprint = state.device_key_fingerprint
        if legacy_fingerprint is None:
            continue
        fingerprints.add(legacy_fingerprint)
        if len(legacy_fingerprint) < 64:
            # Pre-0013 deployments stored only the first 16 hex characters.
            # Expand that prefix to every matching full key so a legacy ban
            # cannot survive an Owner-approved reset after migration.
            matching_keys = db.scalars(
                select(DeviceBinding.key_fingerprint).where(
                    DeviceBinding.key_fingerprint.like(f"{legacy_fingerprint}%")
                )
            ).all()
            fingerprints.update(matching_keys)
    # Capture reports may exist without any chat moderation row. Include the
    # registered keys attached to this grant so Owner reset can clear those too.
    grant_fingerprints = db.scalars(
        select(DeviceBinding.key_fingerprint).where(DeviceBinding.grant_id == grant.id)
    ).all()
    fingerprints.update(grant_fingerprints)
    now = datetime.now(timezone.utc)
    if fingerprints:
        states = db.scalars(
            select(ChatModerationState).where(
                ChatModerationState.device_key_fingerprint.in_(fingerprints)
            )
        ).all()
        _reset_device_policy_states(db, fingerprints, now)
    else:
        states = grant_states
        for state in states:
            state.violation_count = 0
            state.permanently_banned = False
            state.updated_at = now

    document = db.get(Document, grant.document_id)
    device = None
    if fingerprints:
        device = db.scalar(
            select(DeviceBinding)
            .where(
                DeviceBinding.grant_id == grant.id,
                DeviceBinding.key_fingerprint.in_(fingerprints),
            )
            .order_by(DeviceBinding.created_at.desc())
        )
    if document is not None:
        _record_access_event(
            db,
            "device_policy_ban_reset" if fingerprints else "chat_language_ban_reset",
            document,
            grant,
            device,
        )
    db.commit()
    return OwnerActionResponse(status="device_policy_ban_reset")


@app.post("/api/v1/owner/chat/messages/{message_id}/review", response_model=ChatMessageItem)
@limiter.limit("30/minute")
def owner_review_recipient_message(
    request: Request,
    message_id: str,
    body: ChatMessageDecision,
    background_tasks: BackgroundTasks,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    row = db.get(ChatMessage, message_id)
    if row is None:
        raise HTTPException(status_code=404, detail={"code": "CHAT_MESSAGE_NOT_FOUND", "message": "Message not found."})
    if row.sender_role != "recipient" or row.moderation_status != "pending_review":
        raise HTTPException(status_code=409, detail={"code": "MESSAGE_NOT_REVIEWABLE", "message": "This message is not awaiting Owner review."})
    conversation = db.get(ChatConversation, row.conversation_id)
    if conversation is None:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    now = datetime.now(timezone.utc)
    row.moderation_status = "approved" if body.approve else "rejected"
    row.moderation_reason = "owner_review"
    row.read_at = row.read_at or now
    _touch_chat_presence(conversation, "owner", now)
    db.commit()
    db.refresh(row)
    background_tasks.add_task(
        send_notification_to_grant,
        conversation.grant_id,
        title="Message review updated",
        body="The Owner reviewed your message. Open Chats to view the conversation.",
        notification_type="CHAT_MESSAGE_REVIEWED",
        related_id=conversation.id,
        settings=settings,
        notification_id=row.id,
    )
    return _chat_message_item(row)
