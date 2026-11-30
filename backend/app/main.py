from contextlib import asynccontextmanager
from datetime import datetime, timedelta, timezone
import hashlib
import secrets
import uuid

from fastapi import Depends, FastAPI, File, Form, HTTPException, Request, Response, UploadFile, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from slowapi import Limiter, _rate_limit_exceeded_handler
from slowapi.errors import RateLimitExceeded
from slowapi.util import get_remote_address
from sqlalchemy import func, select, text, update
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.dialects.sqlite import insert as sqlite_insert
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.config import Settings, get_settings
from app.crypto import (
    build_challenge_signing_payload,
    decrypt_pdf_envelope,
    encrypt_pdf_envelope,
    ensure_utc,
    generate_activation_code,
    generate_activation_ref,
    hash_activation_code,
    hash_owner_secret,
    hash_session_token,
    issue_access_token,
    parse_and_validate_ec_p256_public_key,
    verify_ecdsa_p256_signature,
    verify_owner_secret,
)
from app.database import Base, SessionLocal, engine, get_db
from app.chat_models import ChatConversation, ChatMessage, ChatMessageRequest, ChatModerationState, ChatReport, DevicePolicyState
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
)
from app.renderer import (
    _cache_decrypted_pdf,
    get_cached_decrypted_pdf,
    get_cached_watermarked_page_png,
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
    GenerateActivationCodeResponse,
    HealthResponse,
    OwnerActionResponse,
    OwnerDocumentItem,
    OwnerDocumentUploadResponse,
    FolderCreateRequest,
    FolderRenameRequest,
    OwnerFolderItem,
    FolderDocumentItem,
    FolderDeviceAssignment,
    FolderGrantAssignment,
    FolderAssignRequest,
    FolderAssignmentCode,
    FolderAssignmentResponse,
    FolderRevokeResponse,
    RenewalRequestResponse,
    OwnerRenewalRequestItem,
    RenewalDecisionRequest,
    NotificationItem,
    NotificationListResponse,
    NotificationReadRequest,
    OwnerStorageInventoryResponse,
    OwnerStorageObject,
    DeleteStorageObjectRequest,
    OwnerAccessEventItem,
    OwnerAccessHistoryResponse,
    OwnerAccessHistoryClearResponse,
    OwnerGrantItem,
    CreateRecipientGrantRequest,
    OwnerLoginRequest,
    OwnerRotateRequest,
    OwnerSessionResponse,
    TokenExchangeRequest,
    TokenExchangeResponse,
    UpdateDocumentAccessRequest,
    ChatRequestCreate,
    ChatRequestDecision,
    ChatRequestItem,
    ChatMessageCreate,
    ChatMessageDecision,
    ChatMessageItem,
    ChatReportCreate,
    ChatReportDecision,
    ChatReportItem,
    ChatPresenceResponse,
    ChatSeenResponse,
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
                folder_id=doc.folder_id if doc else None,
                folder_name=doc.folder.name if doc and doc.folder else None,
                title=doc.title if doc else obj.key.rsplit("/", 1)[-1],
                recipient_label=doc.recipient_label if doc else None,
                is_registered=is_registered,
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
@limiter.limit("10/minute")
def owner_logout(
    request: Request,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    owner.session.is_revoked = True
    db.commit()
    return OwnerActionResponse(status="logged_out", revoked_sessions=1)


@app.post("/api/v1/owner/auth/revoke-sessions", response_model=OwnerActionResponse)
@limiter.limit("5/hour")
def owner_revoke_all_sessions(
    request: Request,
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
    folder_id: str | None = Form(default=None, max_length=36),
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

    folder = (
        db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
        if folder_id
        else None
    )
    if folder_id and folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})

    if folder is not None:
        plaintext_sha256 = hashlib.sha256(raw_bytes).hexdigest()
        # Treat a repeated upload of the same content as an idempotent success.
        # This safely recovers when the server committed the first request but
        # the mobile client lost the response and retries the same PDF.
        duplicate_document = db.scalar(
            select(Document).where(
                Document.folder_id == folder.id,
                Document.plaintext_sha256 == plaintext_sha256,
            )
        )
        if duplicate_document is not None:
            return OwnerDocumentUploadResponse(
                document_id=duplicate_document.id,
                folder_id=duplicate_document.folder_id,
                folder_name=folder.name,
                title=duplicate_document.title,
                recipient_label=duplicate_document.recipient_label,
                file_size_bytes=duplicate_document.file_size_bytes,
                page_count=duplicate_document.page_count,
                is_enabled=duplicate_document.is_enabled,
                created_at=ensure_utc(duplicate_document.created_at),
            )

        if folder.expected_document_count is not None:
            current_count = db.scalar(
                select(func.count(Document.id)).where(Document.folder_id == folder.id)
            ) or 0
            if current_count >= folder.expected_document_count:
                raise HTTPException(
                    status_code=409,
                    detail={
                        "code": "FOLDER_UPLOAD_COUNT_EXCEEDED",
                        "message": "This Folder has already received its expected number of PDFs.",
                    },
                )

    document_id = str(uuid.uuid4())
    blob_key = f"documents/{document_id}.enc"
    envelope = encrypt_pdf_envelope(raw_bytes, settings.master_key_bytes, document_id)

    blob_store = get_blob_store(settings)
    blob_store.put_encrypted_blob(blob_key, envelope.ciphertext)

    doc = Document(
        id=document_id,
        folder_id=folder.id if folder else None,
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
    # Folder batches are not assigned to a real Recipient until the Owner
    # assigns the completed Folder. Do not create a live placeholder grant.
    if folder is None:
        db.add(RecipientGrant(document_id=doc.id, recipient_label=doc.recipient_label))
    db.commit()
    db.refresh(doc)

    return OwnerDocumentUploadResponse(
        document_id=doc.id,
        folder_id=doc.folder_id,
        folder_name=folder.name if folder else None,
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
    items: list[OwnerDocumentItem] = []
    for doc in docs:
        grants = db.scalars(select(RecipientGrant).where(RecipientGrant.document_id == doc.id).order_by(RecipientGrant.created_at)).all()
        grant_items = []
        for grant in grants:
            latest_code = db.scalar(select(ActivationCode).where(ActivationCode.grant_id == grant.id).order_by(ActivationCode.created_at.desc()))
            devices = db.scalars(select(DeviceBinding).where(DeviceBinding.grant_id == grant.id).order_by(DeviceBinding.created_at.desc())).all()
            grant_items.append(OwnerGrantItem(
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
                bound_devices=[DeviceSummary(
                    device_id=d.id, activation_ref=d.activation_ref, key_fingerprint=d.key_fingerprint,
                    key_algorithm=d.key_algorithm, key_security_level=d.key_security_level,
                    device_label=d.device_label, is_revoked=d.is_revoked,
                    revoked_at=ensure_utc(d.revoked_at) if d.revoked_at else None,
                    last_seen_at=ensure_utc(d.last_seen_at) if d.last_seen_at else None,
                    created_at=ensure_utc(d.created_at),
                    access_expires_at=ensure_utc(d.access_expires_at),
                ) for d in devices],
            ))
        all_codes = db.scalars(select(ActivationCode).where(ActivationCode.document_id == doc.id).order_by(ActivationCode.created_at.desc())).all()
        latest_code = all_codes[0] if all_codes else None
        all_devices = [device for grant_item in grant_items for device in grant_item.bound_devices]
        items.append(OwnerDocumentItem(
            document_id=doc.id, folder_id=doc.folder_id,
            folder_name=doc.folder.name if doc.folder else None,
            title=doc.title, recipient_label=doc.recipient_label,
            owner_note=doc.owner_note, file_size_bytes=doc.file_size_bytes, page_count=doc.page_count,
            is_enabled=doc.is_enabled, created_at=ensure_utc(doc.created_at),
            latest_activation=ActivationStatusSummary(
                activation_ref=latest_code.activation_ref,
                is_consumed=latest_code.is_consumed,
                is_invalidated=latest_code.is_invalidated,
                consumed_at=ensure_utc(latest_code.consumed_at) if latest_code.consumed_at else None,
                expires_at=ensure_utc(latest_code.expires_at),
            ) if latest_code else None,
            bound_devices=all_devices, grants=grant_items,
        ))
    return items


def _owner_folder_document_item(db: Session, doc: Document) -> FolderDocumentItem:
    grants = db.scalars(
        select(RecipientGrant).where(RecipientGrant.document_id == doc.id).order_by(RecipientGrant.created_at)
    ).all()
    assignments = []
    for grant in grants:
        devices = db.scalars(
            select(DeviceBinding).where(DeviceBinding.grant_id == grant.id).order_by(DeviceBinding.created_at.desc())
        ).all()
        assignments.append(FolderGrantAssignment(
            grant_id=grant.id,
            recipient_label=grant.recipient_label,
            is_revoked=grant.is_revoked,
            devices=[
                FolderDeviceAssignment(
                    device_id=device.id,
                    device_label=device.device_label,
                    is_revoked=device.is_revoked,
                    access_expires_at=ensure_utc(device.access_expires_at),
                )
                for device in devices
            ],
        ))
    active_devices = db.scalars(
        select(DeviceBinding).where(
            DeviceBinding.document_id == doc.id,
            DeviceBinding.is_revoked.is_(False),
        )
    ).all()
    return FolderDocumentItem(
        document_id=doc.id,
        title=doc.title,
        recipient_label=doc.recipient_label,
        file_size_bytes=doc.file_size_bytes,
        page_count=doc.page_count,
        is_enabled=doc.is_enabled,
        created_at=ensure_utc(doc.created_at),
        assigned_recipients=sorted({grant.recipient_label for grant in grants if not grant.is_revoked}),
        assigned_devices=sorted({device.device_label for device in active_devices}),
        assignments=assignments,
    )


@app.post("/api/v1/owner/folders", response_model=OwnerFolderItem, status_code=status.HTTP_201_CREATED, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def owner_create_folder(request: Request, body: FolderCreateRequest, db: Session = Depends(get_db)):
    folder = Folder(
        name=body.name.strip(),
        expected_document_count=body.expected_document_count,
    )
    db.add(folder)
    db.commit()
    db.refresh(folder)
    return OwnerFolderItem(
        folder_id=folder.id,
        name=folder.name,
        expected_document_count=folder.expected_document_count,
        created_at=ensure_utc(folder.created_at),
        updated_at=ensure_utc(folder.updated_at),
        documents=[],
    )


@app.get("/api/v1/owner/folders", response_model=list[OwnerFolderItem], dependencies=[Depends(require_owner_session)])
@limiter.limit("60/minute")
def owner_list_folders(request: Request, db: Session = Depends(get_db)):
    folders = db.scalars(select(Folder).order_by(Folder.created_at.desc())).all()
    result = []
    for folder in folders:
        docs = db.scalars(select(Document).where(Document.folder_id == folder.id).order_by(Document.created_at)).all()
        items = []
        for doc in docs:
            items.append(_owner_folder_document_item(db, doc))
        result.append(OwnerFolderItem(folder_id=folder.id, name=folder.name, expected_document_count=folder.expected_document_count, created_at=ensure_utc(folder.created_at), updated_at=ensure_utc(folder.updated_at), documents=items))
    return result


@app.patch("/api/v1/owner/folders/{folder_id}", response_model=OwnerFolderItem, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def owner_rename_folder(request: Request, folder_id: str, body: FolderRenameRequest, db: Session = Depends(get_db)):
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    folder.name = body.name.strip()
    folder.updated_at = datetime.now(timezone.utc)
    db.commit()
    docs = db.scalars(select(Document).where(Document.folder_id == folder.id).order_by(Document.created_at)).all()
    items = []
    for doc in docs:
        items.append(_owner_folder_document_item(db, doc))
    return OwnerFolderItem(folder_id=folder.id, name=folder.name, expected_document_count=folder.expected_document_count, created_at=ensure_utc(folder.created_at), updated_at=ensure_utc(folder.updated_at), documents=items)


@app.post("/api/v1/owner/folders/{folder_id}/documents/{document_id}", response_model=OwnerDocumentUploadResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("60/minute")
def owner_add_document_to_folder(request: Request, folder_id: str, document_id: str, db: Session = Depends(get_db)):
    # Discover the current parent, then lock all affected Folders in a stable
    # order before locking the PDF. This serializes upload, assignment, and move
    # operations without introducing opposite-order Folder deadlocks.
    snapshot = db.get(Document, document_id)
    if snapshot is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_OR_DOCUMENT_NOT_FOUND", "message": "Folder or PDF not found."})
    original_folder_id = snapshot.folder_id
    folder_ids = sorted({value for value in (folder_id, original_folder_id) if value})
    locked_folders: dict[str, Folder] = {}
    for current_folder_id in folder_ids:
        locked = db.scalar(
            select(Folder).where(Folder.id == current_folder_id).with_for_update().execution_options(populate_existing=True)
        )
        if locked is not None:
            locked_folders[current_folder_id] = locked

    folder = locked_folders.get(folder_id)
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_OR_DOCUMENT_NOT_FOUND", "message": "Folder or PDF not found."})
    doc = db.scalar(
        select(Document).where(Document.id == document_id).with_for_update().execution_options(populate_existing=True)
    )
    if doc is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_OR_DOCUMENT_NOT_FOUND", "message": "Folder or PDF not found."})
    if doc.folder_id != original_folder_id:
        raise HTTPException(
            status_code=409,
            detail={"code": "FOLDER_DOCUMENT_CHANGED", "message": "This PDF was moved by another Owner action. Refresh the Folder inventory and try again."},
        )
    if doc.folder_id == folder.id:
        return OwnerDocumentUploadResponse(document_id=doc.id, folder_id=folder.id, folder_name=folder.name, title=doc.title, recipient_label=doc.recipient_label, file_size_bytes=doc.file_size_bytes, page_count=doc.page_count, is_enabled=doc.is_enabled, created_at=ensure_utc(doc.created_at))
    if not doc.is_enabled:
        raise HTTPException(
            status_code=409,
            detail={"code": "DOCUMENT_DISABLED", "message": "Enable this PDF before moving it into a Folder."},
        )

    current_count = db.scalar(
        select(func.count(Document.id)).where(Document.folder_id == folder.id)
    ) or 0
    if folder.expected_document_count is not None:
        # Adding an existing PDF expands the expected total by one, preserving
        # any still-missing uploads in an incomplete batch.
        folder.expected_document_count = max(folder.expected_document_count, current_count) + 1

    previous_folder = locked_folders.get(original_folder_id) if original_folder_id else None
    now = datetime.now(timezone.utc)
    if previous_folder is not None:
        if previous_folder.expected_document_count is not None:
            previous_folder.expected_document_count = max(
                0, previous_folder.expected_document_count - 1
            ) or None
        previous_folder.updated_at = now

    doc.folder_id = folder.id
    folder.updated_at = now
    db.commit()
    return OwnerDocumentUploadResponse(document_id=doc.id, folder_id=folder.id, folder_name=folder.name, title=doc.title, recipient_label=doc.recipient_label, file_size_bytes=doc.file_size_bytes, page_count=doc.page_count, is_enabled=doc.is_enabled, created_at=ensure_utc(doc.created_at))


@app.delete(
    "/api/v1/owner/folders/{folder_id}/documents/{document_id}",
    response_model=OwnerActionResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/hour")
def owner_remove_document_from_folder(
    request: Request,
    folder_id: str,
    document_id: str,
    db: Session = Depends(get_db),
):
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    doc = db.scalar(select(Document).where(Document.id == document_id).with_for_update())
    if folder is None or doc is None or doc.folder_id != folder.id:
        raise HTTPException(
            status_code=404,
            detail={"code": "FOLDER_DOCUMENT_NOT_FOUND", "message": "PDF is not part of this Folder."},
        )
    # Detaching changes organization only; existing Recipient grants, device bindings and encrypted blob stay intact.
    now = datetime.now(timezone.utc)
    if folder.expected_document_count is not None:
        # Reduce the target by one, rather than setting it to the current
        # number of uploads; an incomplete batch must stay incomplete.
        folder.expected_document_count = max(0, folder.expected_document_count - 1) or None
    doc.folder_id = None
    folder.updated_at = now
    db.commit()
    return OwnerActionResponse(status="document_removed_from_folder")


@app.delete("/api/v1/owner/folders/{folder_id}", response_model=OwnerActionResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("20/hour")
def owner_delete_folder(request: Request, folder_id: str, db: Session = Depends(get_db)):
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    # Deleting a folder only removes organization; PDF records, grants and encrypted objects remain.
    db.execute(update(Document).where(Document.folder_id == folder.id).values(folder_id=None))
    db.delete(folder)
    db.commit()
    return OwnerActionResponse(status="folder_deleted; documents_preserved")


def _lock_owner_document_for_mutation(db: Session, document_id: str) -> Document:
    """Lock the parent Folder before the PDF to serialize Owner mutations.

    Folder upload, move, assignment and revoke use the same lock order. Re-read
    the PDF after waiting so a concurrent move/delete cannot be acted on using
    a stale Folder relationship.
    """
    snapshot = db.get(Document, document_id)
    if snapshot is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    expected_folder_id = snapshot.folder_id
    if expected_folder_id is not None:
        db.scalar(
            select(Folder.id)
            .where(Folder.id == expected_folder_id)
            .with_for_update()
        )
    document = db.scalar(
        select(Document)
        .where(Document.id == document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if document is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    if document.folder_id != expected_folder_id:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "DOCUMENT_FOLDER_CHANGED",
                "message": "This PDF was moved by another Owner action. Refresh and try again.",
            },
        )
    return document


def _create_activation_code(db: Session, doc: Document, grant: RecipientGrant, settings: Settings):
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
    db.commit()
    return GenerateActivationCodeResponse(document_id=doc.id, grant_id=grant.id, activation_ref=ref, activation_code=code, expires_at=expiry)


@app.post("/api/v1/owner/folders/{folder_id}/assign", response_model=FolderAssignmentResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("20/hour")
def owner_assign_folder(request: Request, folder_id: str, body: FolderAssignRequest, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    docs = db.scalars(select(Document).where(Document.folder_id == folder.id).order_by(Document.created_at)).all()
    if not docs:
        raise HTTPException(status_code=409, detail={"code": "EMPTY_FOLDER", "message": "Add at least one PDF before assigning this Folder."})
    if folder.expected_document_count is not None and len(docs) != folder.expected_document_count:
        raise HTTPException(
            status_code=409,
            detail={
                "code": "FOLDER_UPLOAD_INCOMPLETE",
                "message": f"This Folder expects {folder.expected_document_count} PDF(s), but {len(docs)} are currently uploaded.",
            },
        )
    if any(not doc.is_enabled for doc in docs):
        raise HTTPException(status_code=409, detail={"code": "FOLDER_CONTAINS_DISABLED_PDF", "message": "Enable every PDF before assigning the Folder."})
    recipient_label = body.recipient_label.strip()
    document_ids = [doc.id for doc in docs]
    existing_grants = db.scalars(
        select(RecipientGrant).where(
            RecipientGrant.document_id.in_(document_ids),
            func.lower(RecipientGrant.recipient_label) == recipient_label.lower(),
            RecipientGrant.is_revoked.is_(False),
        )
    ).all()
    if existing_grants:
        existing_document_ids = {grant.document_id for grant in existing_grants}
        code = "FOLDER_ALREADY_ASSIGNED" if existing_document_ids == set(document_ids) else "FOLDER_ASSIGNMENT_CONFLICT"
        message = (
            "This Folder already has an active assignment for this Recipient. Refresh the Folder inventory instead of assigning it again."
            if code == "FOLDER_ALREADY_ASSIGNED"
            else "Some PDFs already have active grants for this Recipient. Reconcile the existing assignment before continuing."
        )
        raise HTTPException(status_code=409, detail={"code": code, "message": message})
    now = datetime.now(timezone.utc)
    expiry = now + timedelta(hours=settings.ACTIVATION_CODE_TTL_HOURS)
    codes = []
    try:
        for doc in docs:
            grant = RecipientGrant(document_id=doc.id, recipient_label=recipient_label)
            db.add(grant)
            db.flush()
            db.execute(update(ActivationCode).where(ActivationCode.grant_id == grant.id, ActivationCode.is_consumed.is_(False)).values(is_invalidated=True))
            code = generate_activation_code()
            ref = generate_activation_ref()
            db.add(ActivationCode(document_id=doc.id, grant_id=grant.id, code_hash=hash_activation_code(code, settings.activation_pepper_bytes), activation_ref=ref, is_consumed=False, is_invalidated=False, expires_at=expiry, created_at=now))
            codes.append(FolderAssignmentCode(document_id=doc.id, document_title=doc.title, grant_id=grant.id, activation_code=code, activation_ref=ref, expires_at=expiry))
        db.commit()
    except Exception:
        db.rollback()
        raise
    return FolderAssignmentResponse(folder_id=folder.id, folder_name=folder.name, recipient_label=recipient_label, files=codes)


@app.post(
    "/api/v1/owner/folders/{folder_id}/revoke",
    response_model=FolderRevokeResponse,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("20/hour")
def owner_revoke_folder_access(
    request: Request,
    folder_id: str,
    db: Session = Depends(get_db),
):
    # Serialize Folder revoke with uploads, moves, and assignments so a grant
    # cannot be created concurrently and escape this bulk revocation.
    folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
    if folder is None:
        raise HTTPException(status_code=404, detail={"code": "FOLDER_NOT_FOUND", "message": "Folder not found."})
    documents = db.scalars(select(Document).where(Document.folder_id == folder.id)).all()
    document_by_id = {document.id: document for document in documents}
    document_ids = list(document_by_id)
    if not document_ids:
        return FolderRevokeResponse(
            status="folder_access_revoked",
            revoked_grants=0,
            revoked_devices=0,
            invalidated_codes=0,
        )

    grants = db.scalars(
        select(RecipientGrant).where(
            RecipientGrant.document_id.in_(document_ids),
            RecipientGrant.is_revoked.is_(False),
        )
    ).all()
    now = datetime.now(timezone.utc)
    revoked_devices = 0
    invalidated_codes = 0
    for grant in grants:
        document = document_by_id.get(grant.document_id)
        devices = db.scalars(
            select(DeviceBinding).where(
                DeviceBinding.grant_id == grant.id,
                DeviceBinding.is_revoked.is_(False),
            )
        ).all()
        if document is not None:
            _record_access_event(db, "folder_access_revoked", document, grant)
        grant.is_revoked = True
        grant.revoked_at = now
        for device in devices:
            device.is_revoked = True
            device.revoked_at = now
            revoked_devices += 1
            if document is not None:
                _record_access_event(db, "folder_device_revoked", document, grant, device)
        codes = db.scalars(
            select(ActivationCode).where(
                ActivationCode.grant_id == grant.id,
                ActivationCode.is_consumed.is_(False),
                ActivationCode.is_invalidated.is_(False),
            )
        ).all()
        for code in codes:
            code.is_invalidated = True
            invalidated_codes += 1
        purge_watermarked_page_cache(f"{grant.document_id}:{grant.id}")

    db.commit()
    return FolderRevokeResponse(
        status="folder_access_revoked",
        revoked_grants=len(grants),
        revoked_devices=revoked_devices,
        invalidated_codes=invalidated_codes,
    )


@app.post("/api/v1/owner/documents/{document_id}/activation-code", response_model=GenerateActivationCodeResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def generate_document_activation_code(request: Request, document_id: str, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    doc = _lock_owner_document_for_mutation(db, document_id)
    if not doc.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": "Enable this document before issuing an activation code."})
    grant = db.scalar(
        select(RecipientGrant)
        .where(RecipientGrant.document_id == doc.id)
        .order_by(RecipientGrant.created_at)
        .limit(1)
        .with_for_update()
    )
    if grant is None:
        grant = RecipientGrant(document_id=doc.id, recipient_label=doc.recipient_label)
        db.add(grant)
        db.flush()
    return _create_activation_code(db, doc, grant, settings)


@app.post("/api/v1/owner/documents/{document_id}/recipients", response_model=GenerateActivationCodeResponse, status_code=status.HTTP_201_CREATED, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def create_recipient_grant(request: Request, document_id: str, body: CreateRecipientGrantRequest, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    doc = _lock_owner_document_for_mutation(db, document_id)
    if not doc.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "DOCUMENT_DISABLED", "message": "Enable this document before issuing an activation code."})
    grant = RecipientGrant(document_id=doc.id, recipient_label=body.recipient_label.strip())
    db.add(grant)
    db.flush()
    return _create_activation_code(db, doc, grant, settings)


@app.post("/api/v1/owner/grants/{grant_id}/activation-code", response_model=GenerateActivationCodeResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/hour")
def reissue_grant_activation_code(request: Request, grant_id: str, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    grant_snapshot = db.get(RecipientGrant, grant_id)
    if grant_snapshot is None:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Recipient grant not found."})
    doc = _lock_owner_document_for_mutation(db, grant_snapshot.document_id)
    grant = db.scalar(
        select(RecipientGrant).where(RecipientGrant.id == grant_id).with_for_update().execution_options(populate_existing=True)
    )
    if grant is None or grant.document_id != doc.id:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Recipient grant not found."})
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
):
    doc = _lock_owner_document_for_mutation(db, document_id)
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
    snapshot = db.get(Document, document_id)
    if snapshot is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    initial_folder_id = snapshot.folder_id
    # Use the same Folder -> Document lock order as upload/move/remove operations.
    if initial_folder_id:
        db.scalar(select(Folder).where(Folder.id == initial_folder_id).with_for_update().execution_options(populate_existing=True))
    doc = db.scalar(
        select(Document).where(Document.id == document_id).with_for_update().execution_options(populate_existing=True)
    )
    if doc is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    if doc.folder_id != initial_folder_id:
        raise HTTPException(
            status_code=409,
            detail={"code": "DOCUMENT_FOLDER_CHANGED", "message": "This PDF was moved by another Owner action. Refresh and try again."},
        )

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
    db.commit()
    purge_document_page_cache(doc.id)

    try:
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

    # A manual detach or Folder deletion may have happened while storage
    # cleanup was in progress. Re-read the current parent and only decrement
    # its expected total if this PDF is still attached to that same Folder.
    current_snapshot = db.get(Document, document_id)
    if current_snapshot is None:
        return OwnerActionResponse(status="document_deleted")
    current_folder_id = current_snapshot.folder_id
    current_folder = None
    if current_folder_id:
        current_folder = db.scalar(
            select(Folder).where(Folder.id == current_folder_id).with_for_update().execution_options(populate_existing=True)
        )
    current_doc = db.scalar(
        select(Document).where(Document.id == document_id).with_for_update().execution_options(populate_existing=True)
    )
    if current_doc is None:
        db.commit()
        return OwnerActionResponse(status="document_deleted")
    if current_doc.folder_id != current_folder_id:
        raise HTTPException(
            status_code=409,
            detail={"code": "DOCUMENT_FOLDER_CHANGED", "message": "The PDF's Folder changed during deletion. Its access is revoked and its storage object has been removed; refresh the Owner inventory."},
        )
    if current_folder is not None and current_folder.expected_document_count is not None:
        current_folder.expected_document_count = max(
            0, current_folder.expected_document_count - 1
        ) or None
        current_folder.updated_at = now
    db.delete(current_doc)
    db.commit()
    return OwnerActionResponse(status="document_deleted")


@app.post(
    "/api/v1/owner/devices/{device_id}/revoke",
    response_model=DeviceSummary,
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("60/minute")
def revoke_device(request: Request, device_id: str, db: Session = Depends(get_db)):
    device_snapshot = db.get(DeviceBinding, device_id)
    if device_snapshot is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device not found."},
        )
    document = _lock_owner_document_for_mutation(db, device_snapshot.document_id)
    grant = db.scalar(
        select(RecipientGrant)
        .where(RecipientGrant.id == device_snapshot.grant_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if device is None or grant is None or device.document_id != document.id or device.grant_id != grant.id:
        raise HTTPException(
            status_code=409,
            detail={"code": "DEVICE_BINDING_CHANGED", "message": "This device grant changed during revocation. Refresh and try again."},
        )
    if not device.is_revoked:
        now = datetime.now(timezone.utc)
        if document is not None:
            _record_access_event(db, "device_revoked", document, grant, device)
        device.is_revoked = True
        device.revoked_at = now
        db.commit()
        db.refresh(device)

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
def revoke_recipient_grant(request: Request, grant_id: str, db: Session = Depends(get_db)):
    grant_snapshot = db.get(RecipientGrant, grant_id)
    if grant_snapshot is None:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Recipient grant not found."})
    document = _lock_owner_document_for_mutation(db, grant_snapshot.document_id)
    grant = db.scalar(
        select(RecipientGrant).where(RecipientGrant.id == grant_id).with_for_update().execution_options(populate_existing=True)
    )
    if grant is None or grant.document_id != document.id:
        raise HTTPException(status_code=404, detail={"code": "GRANT_NOT_FOUND", "message": "Recipient grant not found."})
    now = datetime.now(timezone.utc)
    if not grant.is_revoked:
        _record_access_event(db, "recipient_revoked", document, grant)
    grant.is_revoked = True
    grant.revoked_at = grant.revoked_at or now
    db.execute(update(DeviceBinding).where(DeviceBinding.grant_id == grant.id, DeviceBinding.is_revoked.is_(False)).values(is_revoked=True, revoked_at=now))
    db.execute(update(ActivationCode).where(ActivationCode.grant_id == grant.id, ActivationCode.is_consumed.is_(False)).values(is_invalidated=True))
    db.commit()
    purge_watermarked_page_cache(f"{grant.document_id}:{grant.id}")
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
    activation_hint = db.scalar(
        select(ActivationCode).where(ActivationCode.code_hash == code_hash)
    )
    if activation_hint is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "INVALID_ACTIVATION_CODE", "message": "Activation code is invalid."},
        )

    # Serialize activation with Owner disable/revoke/reissue. The global lock
    # order is Folder -> Document -> Grant -> ActivationCode.
    doc = _lock_owner_document_for_mutation(db, activation_hint.document_id)
    grant = db.scalar(
        select(RecipientGrant)
        .where(RecipientGrant.id == activation_hint.grant_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    activation = db.scalar(
        select(ActivationCode)
        .where(ActivationCode.id == activation_hint.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if activation is None or activation.document_id != doc.id or activation.grant_id != (grant.id if grant else None):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "ACTIVATION_CHANGED", "message": "This activation code changed while activation was being processed. Request a fresh code from the Owner."},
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
    if not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Document access is currently disabled by the owner."},
        )
    if grant is None or grant.is_revoked or grant.document_id != doc.id:
        raise HTTPException(status_code=403, detail={"code": "GRANT_REVOKED", "message": "Recipient authorization is revoked or invalid."})

    if doc.folder_id is not None:
        existing_folder_devices = db.scalars(
            select(DeviceBinding)
            .join(Document, Document.id == DeviceBinding.document_id)
            .join(RecipientGrant, RecipientGrant.id == DeviceBinding.grant_id)
            .where(
                Document.folder_id == doc.folder_id,
                RecipientGrant.recipient_label == grant.recipient_label,
                RecipientGrant.is_revoked.is_(False),
                DeviceBinding.is_revoked.is_(False),
            )
        ).all()
        if any(binding.key_fingerprint != key_fingerprint for binding in existing_folder_devices):
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "FOLDER_DEVICE_MISMATCH", "message": "All PDFs in this assigned Folder must be activated on the same approved device. Ask the Owner to reset the Folder grants before changing devices."},
            )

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
            folder_id=doc.folder_id,
            folder_name=doc.folder.name if doc.folder else None,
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
    ensure_device_not_banned(db, device.key_fingerprint)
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




@app.get("/api/v1/owner/renewal-requests", response_model=list[OwnerRenewalRequestItem], dependencies=[Depends(require_owner_session)])
@limiter.limit("60/minute")
def owner_list_renewal_requests(request: Request, db: Session = Depends(get_db)):
    requests = db.scalars(select(RenewalRequest).where(RenewalRequest.status == "PENDING").order_by(RenewalRequest.requested_at)).all()
    result = []
    for item in requests:
        grant = db.get(RecipientGrant, item.grant_id)
        device = db.get(DeviceBinding, item.device_id)
        doc = db.get(Document, grant.document_id) if grant else None
        if grant is None or device is None or doc is None or grant.is_revoked or device.is_revoked:
            continue
        folder = db.get(Folder, doc.folder_id) if doc.folder_id else None
        result.append(OwnerRenewalRequestItem(request_id=item.id, document_id=doc.id, document_title=doc.title, folder_id=folder.id if folder else None, folder_name=folder.name if folder else None, recipient_label=grant.recipient_label, device_id=device.id, device_label=device.device_label, status=item.status, requested_at=ensure_utc(item.requested_at)))
    return result


@app.post("/api/v1/owner/renewal-requests/{request_id}/decision", response_model=OwnerActionResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("30/minute")
def owner_decide_renewal(request: Request, request_id: str, body: RenewalDecisionRequest, db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    renewal = db.scalar(select(RenewalRequest).where(RenewalRequest.id == request_id).with_for_update())
    if renewal is None:
        raise HTTPException(status_code=404, detail={"code": "RENEWAL_REQUEST_NOT_FOUND", "message": "Renewal request not found."})
    if renewal.status != "PENDING":
        raise HTTPException(status_code=409, detail={"code": "RENEWAL_ALREADY_DECIDED", "message": "This renewal request has already been decided."})
    grant = db.get(RecipientGrant, renewal.grant_id)
    device = db.get(DeviceBinding, renewal.device_id)
    doc = db.get(Document, grant.document_id) if grant else None
    if grant is None or device is None or doc is None or grant.is_revoked or device.is_revoked or not doc.is_enabled:
        renewal.status = "CANCELLED"
        renewal.decided_at = datetime.now(timezone.utc)
        renewal.decided_by = "owner"
        db.commit()
        raise HTTPException(status_code=409, detail={"code": "RENEWAL_ACCESS_INVALID", "message": "The associated Folder/PDF grant or device is no longer active."})
    now = datetime.now(timezone.utc)
    renewal.status = "APPROVED" if body.approve else "REJECTED"
    renewal.decided_at = now
    renewal.decided_by = "owner"
    if body.approve:
        new_expiry = now + timedelta(hours=24)
        new_ref = generate_activation_ref()
        code = ActivationCode(document_id=doc.id, grant_id=grant.id, code_hash=hash_activation_code(generate_activation_code(), settings.activation_pepper_bytes), activation_ref=new_ref, is_consumed=True, is_invalidated=False, consumed_at=now, expires_at=new_expiry, created_at=now)
        db.add(code)
        db.flush()
        device.activation_code_id = code.id
        device.activation_ref = new_ref
        device.access_expires_at = new_expiry
        _record_access_event(db, "access_renewed_owner_approved", doc, grant, device)
        ntype, title, message = "RENEWAL_APPROVED", "Access renewal approved", f"Your access to {doc.title} was renewed for 24 hours."
    else:
        ntype, title, message = "RENEWAL_REJECTED", "Access renewal rejected", f"Your renewal request for {doc.title} was rejected by the Owner."
    db.add(AppNotification(recipient_role="recipient", recipient_id=device.id, notification_type=ntype, title=title, body=message, related_id=renewal.id, is_read=False, created_at=now))
    db.commit()
    return OwnerActionResponse(status=renewal.status.lower())


@app.get("/api/v1/owner/notifications", response_model=NotificationListResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("60/minute")
def owner_notifications(request: Request, db: Session = Depends(get_db)):
    items = db.scalars(select(AppNotification).where(AppNotification.recipient_role == "owner").order_by(AppNotification.created_at.desc()).limit(100)).all()
    return NotificationListResponse(unread_count=sum(not n.is_read for n in items), notifications=[NotificationItem(notification_id=n.id, notification_type=n.notification_type, title=n.title, body=n.body, related_id=n.related_id, is_read=n.is_read, created_at=ensure_utc(n.created_at)) for n in items])


@app.get("/api/v1/recipient/notifications", response_model=NotificationListResponse)
@limiter.limit("60/minute")
def recipient_notifications(request: Request, auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db)):
    items = db.scalars(select(AppNotification).where(AppNotification.recipient_role == "recipient", AppNotification.recipient_id == auth.device.id).order_by(AppNotification.created_at.desc()).limit(100)).all()
    return NotificationListResponse(unread_count=sum(not n.is_read for n in items), notifications=[NotificationItem(notification_id=n.id, notification_type=n.notification_type, title=n.title, body=n.body, related_id=n.related_id, is_read=n.is_read, created_at=ensure_utc(n.created_at)) for n in items])


@app.patch("/api/v1/owner/notifications/{notification_id}", response_model=OwnerActionResponse, dependencies=[Depends(require_owner_session)])
@limiter.limit("60/minute")
def owner_mark_notification_read(request: Request, notification_id: str, body: NotificationReadRequest, db: Session = Depends(get_db)):
    item = db.get(AppNotification, notification_id)
    if item is None or item.recipient_role != "owner":
        raise HTTPException(status_code=404, detail={"code": "NOTIFICATION_NOT_FOUND", "message": "Owner notification not found."})
    item.is_read = body.is_read
    db.commit()
    return OwnerActionResponse(status="updated")


@app.patch("/api/v1/recipient/notifications/{notification_id}", response_model=OwnerActionResponse)
@limiter.limit("60/minute")
def recipient_mark_notification_read(request: Request, notification_id: str, body: NotificationReadRequest, auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop), db: Session = Depends(get_db)):
    item = db.get(AppNotification, notification_id)
    if item is None or item.recipient_role != "recipient" or item.recipient_id != auth.device.id:
        raise HTTPException(status_code=404, detail={"code": "NOTIFICATION_NOT_FOUND", "message": "Recipient notification not found."})
    item.is_read = body.is_read
    db.commit()
    return OwnerActionResponse(status="updated")


@app.post("/api/v1/auth/token", response_model=TokenExchangeResponse)
@limiter.limit("30/minute")
def exchange_signed_challenge_for_token(
    request: Request,
    body: TokenExchangeRequest,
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
    if ensure_utc(device.access_expires_at) <= now:
        latest_request = db.scalar(
            select(RenewalRequest).where(
                RenewalRequest.device_id == device.id,
            ).order_by(RenewalRequest.requested_at.desc())
        )
        if latest_request is not None and latest_request.status == "REJECTED":
            db.commit()
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail={"code": "RENEWAL_REJECTED", "message": "The Owner rejected this access renewal. Contact the Owner to discuss access before submitting another request."},
            )
        pending = db.scalar(
            select(RenewalRequest).where(
                RenewalRequest.device_id == device.id,
                RenewalRequest.status == "PENDING",
            ).order_by(RenewalRequest.requested_at.desc())
        )
        if pending is None:
            pending = RenewalRequest(grant_id=grant.id, device_id=device.id, status="PENDING", requested_at=now)
            db.add(pending)
            try:
                db.flush()
            except IntegrityError:
                db.rollback()
                raise HTTPException(status_code=403, detail={"code": "RENEWAL_PENDING", "message": "Your renewal request is already waiting for Owner approval."})
            db.add(AppNotification(
                recipient_role="owner",
                recipient_id=None,
                notification_type="RENEWAL_APPROVAL_REQUIRED",
                title="Access renewal approval required",
                body=f"{grant.recipient_label} requested renewal for {doc.title}.",
                related_id=pending.id,
                is_read=False,
                created_at=now,
            ))
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "RENEWAL_PENDING", "message": "Access expired. Your renewal request is waiting for Owner approval."},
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
            folder_id=doc.folder_id,
            folder_name=doc.folder.name if doc.folder else None,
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
        folder_name=doc.folder.name if doc.folder else None,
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


@app.get("/api/v1/documents/{document_id}/pages/{page_number}")
@limiter.limit("90/minute")
async def get_watermarked_page_image(
    request: Request,
    document_id: str,
    page_number: int,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    settings: Settings = Depends(get_settings),
):
    if auth.document.id != document_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "FORBIDDEN_DOCUMENT", "message": "Token is not scoped to this document."},
        )
    doc = auth.document
    if page_number < 1 or page_number > doc.page_count:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "PAGE_NOT_FOUND", "message": "Requested page number is out of range."},
        )

    page_cache_key = f"{doc.id}:{auth.grant.id}"
    cached_png = get_cached_watermarked_page_png(
        cache_key=page_cache_key,
        page_number=page_number,
        recipient_label=auth.grant.recipient_label,
        activation_ref=auth.device.activation_ref,
        settings=settings,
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
                "X-FolioVault-PDF-Cache": "HIT",
            },
        )

    plaintext_pdf = get_cached_decrypted_pdf(doc.id)
    pdf_cache_status = "HIT" if plaintext_pdf is not None else "MISS"
    if plaintext_pdf is None:
        blob_store = get_blob_store(settings)
        try:
            ciphertext = blob_store.get_encrypted_blob(doc.blob_key)
            plaintext_pdf = decrypt_pdf_envelope(
                ciphertext=ciphertext,
                wrapped_dek_b64=doc.wrapped_dek_b64,
                dek_nonce_b64=doc.dek_nonce_b64,
                pdf_nonce_b64=doc.pdf_nonce_b64,
                master_key=settings.master_key_bytes,
                document_id=doc.id,
            )
            _cache_decrypted_pdf(doc.id, plaintext_pdf)
        except FileNotFoundError as exc:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail={"code": "BLOB_MISSING", "message": "Encrypted PDF payload was not found in storage."},
            ) from exc
        except ValueError as exc:
            raise HTTPException(
                status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
                detail={"code": "DECRYPT_FAILED", "message": "Failed to verify encrypted document integrity."},
            ) from exc

    png_bytes = await render_watermarked_page_png(
        pdf_bytes=plaintext_pdf,
        page_number=page_number,
        recipient_label=auth.grant.recipient_label,
        activation_ref=auth.device.activation_ref,
        settings=settings,
        cache_key=page_cache_key,
    )

    return Response(
        content=png_bytes,
        media_type="image/png",
        headers={
            "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
            "Pragma": "no-cache",
            "X-Content-Type-Options": "nosniff",
            "X-FolioVault-Page-Cache": "MISS",
            "X-FolioVault-PDF-Cache": pdf_cache_status,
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


@app.post("/api/v1/chat/requests", response_model=ChatRequestItem, status_code=status.HTTP_201_CREATED)
@limiter.limit("5/hour")
def recipient_create_chat_request(
    request: Request,
    body: ChatRequestCreate,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    """Recipient requests a private chat from their grant-bound approved device."""
    initial_message = body.initial_message.strip()
    if not initial_message:
        raise HTTPException(status_code=422, detail={"code": "EMPTY_MESSAGE", "message": "Message cannot be empty."})

    grant = auth.grant
    document = auth.document
    if grant.is_revoked or not document.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "GRANT_INACTIVE", "message": "This recipient grant is not active."})

    _enforce_chat_language(
        db,
        grant.id,
        "recipient",
        initial_message,
        auth.device.key_fingerprint,
    )

    conversation = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == grant.id))
    if conversation is None:
        conversation = ChatConversation(grant_id=grant.id, is_closed=False)
        db.add(conversation)
        db.flush()
    elif conversation.is_closed:
        raise HTTPException(status_code=409, detail={"code": "CHAT_CLOSED", "message": "This chat has been closed."})

    accepted = db.scalar(
        select(ChatMessageRequest.id).where(
            ChatMessageRequest.grant_id == grant.id,
            ChatMessageRequest.status == "accepted",
        ).limit(1)
    )
    if accepted is not None:
        raise HTTPException(status_code=409, detail={"code": "CHAT_ALREADY_ACCEPTED", "message": "A private chat is already active for this recipient grant."})

    pending = db.scalar(
        select(ChatMessageRequest.id).where(
            ChatMessageRequest.grant_id == grant.id,
            ChatMessageRequest.status == "pending",
        ).limit(1)
    )
    if pending is not None:
        raise HTTPException(status_code=409, detail={"code": "REQUEST_PENDING", "message": "A chat request is already waiting for Owner approval."})

    now = datetime.now(timezone.utc)
    _touch_chat_presence(conversation, "recipient", now)
    message_request = ChatMessageRequest(
        conversation_id=conversation.id,
        grant_id=grant.id,
        status="pending",
        initial_message=initial_message,
    )
    db.add(message_request)
    db.flush()
    db.add(ChatMessage(
        conversation_id=conversation.id,
        message_request_id=message_request.id,
        sender_role="recipient",
        sender_label=grant.recipient_label,
        body=initial_message,
        moderation_status="pending_review",
    ))
    db.add(AppNotification(
        recipient_role="owner",
        recipient_id=None,
        notification_type="CHAT_REQUEST_RECEIVED",
        title="New private chat request",
        body=f"{grant.recipient_label} requested a chat for {document.title}.",
        related_id=message_request.id,
        is_read=False,
        created_at=now,
    ))
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=409,
            detail={"code": "REQUEST_PENDING", "message": "A chat request is already waiting for Owner approval."},
        )
    db.refresh(message_request)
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


@app.post("/api/v1/owner/chat/requests/{request_id}/decision", response_model=ChatRequestItem)
@limiter.limit("10/minute")
def owner_decide_chat_request(
    request: Request,
    request_id: str,
    body: ChatRequestDecision,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    """Only the Owner can accept or reject a request created by a bound Recipient device."""
    row = db.get(ChatMessageRequest, request_id)
    if row is None:
        raise HTTPException(status_code=404, detail={"code": "CHAT_REQUEST_NOT_FOUND", "message": "Chat request not found."})
    if row.status != "pending":
        raise HTTPException(status_code=409, detail={"code": "CHAT_REQUEST_ALREADY_DECIDED", "message": "This request has already been decided."})

    grant = db.get(RecipientGrant, row.grant_id)
    document = db.get(Document, grant.document_id) if grant is not None else None
    conversation = db.get(ChatConversation, row.conversation_id)
    if grant is None or grant.is_revoked or document is None or not document.is_enabled:
        raise HTTPException(status_code=403, detail={"code": "GRANT_INACTIVE", "message": "The recipient grant is not active."})
    if conversation is None or conversation.is_closed:
        raise HTTPException(status_code=409, detail={"code": "CHAT_CLOSED", "message": "This chat is unavailable."})

    now = datetime.now(timezone.utc)
    row.status = "accepted" if body.accept else "rejected"
    row.decided_at = now
    conversation.updated_at = now
    _touch_chat_presence(conversation, "owner", now)
    if not body.accept:
        _reject_chat_request_opening_message(db, row, now)

    active_device = db.scalar(
        select(DeviceBinding)
        .where(
            DeviceBinding.grant_id == grant.id,
            DeviceBinding.is_revoked.is_(False),
        )
        .order_by(DeviceBinding.created_at.desc())
        .limit(1)
    )
    if active_device is not None:
        notification_type = "CHAT_REQUEST_APPROVED" if body.accept else "CHAT_REQUEST_REJECTED"
        db.add(AppNotification(
            recipient_role="recipient",
            recipient_id=active_device.id,
            notification_type=notification_type,
            title="Chat request approved" if body.accept else "Chat request rejected",
            body=(
                "FolioVault Owner approved your private chat request."
                if body.accept
                else "FolioVault Owner rejected your private chat request."
            ),
            related_id=row.id,
            is_read=False,
            created_at=now,
        ))

    db.commit()
    db.refresh(row)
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
        delivered_at=row.delivered_at,
        read_at=row.read_at,
    )


def _mark_chat_messages_delivered(
    rows: list[ChatMessage],
    viewer_role: str,
    now: datetime,
) -> None:
    other_role = "owner" if viewer_role == "recipient" else "recipient"
    for row in rows:
        if row.sender_role == other_role and row.delivered_at is None:
            row.delivered_at = now


def _mark_chat_messages_seen(
    db: Session,
    conversation_id: str,
    viewer_role: str,
    now: datetime,
) -> int:
    sender_role = "owner" if viewer_role == "recipient" else "recipient"
    rows = db.scalars(
        select(ChatMessage).where(
            ChatMessage.conversation_id == conversation_id,
            ChatMessage.sender_role == sender_role,
            ChatMessage.delivered_at.is_not(None),
            ChatMessage.read_at.is_(None),
            ChatMessage.is_deleted.is_(False),
        )
    ).all()
    for row in rows:
        row.read_at = now
    return len(rows)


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
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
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
    return _chat_message_item(row)


@app.post("/api/v1/owner/chat/conversations/{conversation_id}/messages", response_model=ChatMessageItem)
@limiter.limit("30/minute")
def owner_send_chat_message(
    request: Request,
    conversation_id: str,
    body: ChatMessageCreate,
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
    return _chat_message_item(row)


@app.get("/api/v1/chat/conversations/{conversation_id}/messages", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def recipient_list_chat_messages(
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
    _mark_chat_messages_delivered(visible_rows, "recipient", now)
    if visible_rows or conversation.recipient_last_active_at == now:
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
    if rows:
        now = datetime.now(timezone.utc)
        request_ids = [row.id for row in rows]
        opening_messages = db.scalars(
            select(ChatMessage).where(
                ChatMessage.message_request_id.in_(request_ids),
                ChatMessage.delivered_at.is_(None),
                ChatMessage.is_deleted.is_(False),
            )
        ).all()
        _mark_chat_messages_delivered(opening_messages, "owner", now)
        _touch_chat_presence(conversation, "owner", now)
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


@app.get("/api/v1/owner/chat/grants/{grant_id}/messages", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def owner_list_chat_messages(
    request: Request,
    grant_id: str,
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
    _mark_chat_messages_delivered(visible_rows, "owner", now)
    if visible_rows or conversation.owner_last_active_at == now:
        db.commit()
    return [_chat_message_item(row) for row in visible_rows]


@app.get("/api/v1/chat/conversations/{conversation_id}/review-queue", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def recipient_list_chat_review_queue(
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
    _mark_chat_messages_delivered(rows, "recipient", now)
    db.commit()
    return [_chat_message_item(row) for row in rows]


@app.get("/api/v1/owner/chat/grants/{grant_id}/review-queue", response_model=list[ChatMessageItem])
@limiter.limit("30/minute")
def owner_list_chat_review_queue(
    request: Request,
    grant_id: str,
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
    _mark_chat_messages_delivered(rows, "owner", now)
    db.commit()
    return [_chat_message_item(row) for row in rows]


@app.post(
    "/api/v1/chat/conversations/{conversation_id}/seen",
    response_model=ChatSeenResponse,
)
@limiter.limit("30/minute")
def recipient_mark_chat_seen(
    request: Request,
    conversation_id: str,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    conversation = db.get(ChatConversation, conversation_id)
    if conversation is None or conversation.grant_id != auth.grant.id or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    now = datetime.now(timezone.utc)
    updated = _mark_chat_messages_seen(db, conversation.id, "recipient", now)
    _touch_chat_presence(conversation, "recipient", now)
    db.commit()
    return ChatSeenResponse(status="seen", updated_count=updated, seen_at=now)


@app.post(
    "/api/v1/owner/chat/grants/{grant_id}/seen",
    response_model=ChatSeenResponse,
)
@limiter.limit("30/minute")
def owner_mark_chat_seen(
    request: Request,
    grant_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    conversation = db.scalar(select(ChatConversation).where(ChatConversation.grant_id == grant_id))
    if conversation is None or conversation.is_closed:
        raise HTTPException(status_code=404, detail={"code": "CHAT_NOT_FOUND", "message": "Chat conversation not found."})
    now = datetime.now(timezone.utc)
    updated = _mark_chat_messages_seen(db, conversation.id, "owner", now)
    _touch_chat_presence(conversation, "owner", now)
    db.commit()
    return ChatSeenResponse(status="seen", updated_count=updated, seen_at=now)


@app.post("/api/v1/chat/messages/{message_id}/review", response_model=ChatMessageItem)
@limiter.limit("30/minute")
def recipient_review_owner_message(
    request: Request,
    message_id: str,
    body: ChatMessageDecision,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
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
    return _chat_message_item(row)


@app.post(
    "/api/v1/chat/conversations/{conversation_id}/reports",
    response_model=ChatReportItem,
    status_code=status.HTTP_201_CREATED,
)
@limiter.limit("5/hour")
def recipient_create_chat_report(
    request: Request,
    conversation_id: str,
    body: ChatReportCreate,
    auth: AuthorizedDeviceContext = Depends(require_authorized_device_with_pop),
    db: Session = Depends(get_db),
):
    """Allow the bound Recipient device to report its own active chat."""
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
        raise HTTPException(status_code=403, detail={"code": "CHAT_NOT_ACCEPTED", "message": "Only an approved chat can be reported."})

    message = None
    if body.message_id:
        message = db.get(ChatMessage, body.message_id)
        if message is None or message.conversation_id != conversation.id:
            raise HTTPException(status_code=404, detail={"code": "CHAT_MESSAGE_NOT_FOUND", "message": "Reported message not found in this chat."})

    grant = auth.grant
    document = auth.document
    now = datetime.now(timezone.utc)
    report = ChatReport(
        conversation_id=conversation.id,
        grant_id=grant.id,
        message_id=message.id if message else None,
        reporter_role="recipient",
        reason=body.reason,
        details=body.details.strip() if body.details and body.details.strip() else None,
        status="OPEN",
        created_at=now,
    )
    db.add(report)
    db.flush()  # Ensure the report UUID exists before linking its owner notification.
    db.add(AppNotification(
        recipient_role="owner",
        recipient_id=None,
        notification_type="CHAT_REPORT_RECEIVED",
        title="Chat report received",
        body=f"{grant.recipient_label} reported the chat for {document.title}.",
        related_id=report.id,
        is_read=False,
        created_at=now,
    ))
    db.commit()
    db.refresh(report)
    return ChatReportItem(
        report_id=report.id,
        conversation_id=conversation.id,
        grant_id=grant.id,
        message_id=report.message_id,
        reporter_role=report.reporter_role,
        recipient_label=grant.recipient_label,
        document_title=document.title,
        reason=report.reason,
        details=report.details,
        status=report.status,
        review_action=report.review_action,
        created_at=ensure_utc(report.created_at),
        reviewed_at=report.reviewed_at,
    )


@app.get(
    "/api/v1/owner/chat/reports",
    response_model=list[ChatReportItem],
    dependencies=[Depends(require_owner_session)],
)
@limiter.limit("30/minute")
def owner_list_chat_reports(request: Request, db: Session = Depends(get_db)):
    reports = db.scalars(
        select(ChatReport).order_by(ChatReport.created_at.desc()).limit(100)
    ).all()
    result = []
    for report in reports:
        grant = db.get(RecipientGrant, report.grant_id)
        conversation = db.get(ChatConversation, report.conversation_id)
        document = db.get(Document, grant.document_id) if grant else None
        if grant is None or document is None or conversation is None:
            continue
        result.append(ChatReportItem(
            report_id=report.id,
            conversation_id=conversation.id,
            grant_id=grant.id,
            message_id=report.message_id,
            reporter_role=report.reporter_role,
            recipient_label=grant.recipient_label,
            document_title=document.title,
            reason=report.reason,
            details=report.details,
            status=report.status,
            review_action=report.review_action,
            created_at=ensure_utc(report.created_at),
            reviewed_at=ensure_utc(report.reviewed_at) if report.reviewed_at else None,
        ))
    return result


@app.post(
    "/api/v1/owner/chat/reports/{report_id}/decision",
    response_model=ChatReportItem,
)
@limiter.limit("20/hour")
def owner_decide_chat_report(
    request: Request,
    report_id: str,
    body: ChatReportDecision,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    report = db.get(ChatReport, report_id)
    if report is None:
        raise HTTPException(status_code=404, detail={"code": "CHAT_REPORT_NOT_FOUND", "message": "Chat report not found."})
    if report.status != "OPEN":
        raise HTTPException(status_code=409, detail={"code": "CHAT_REPORT_ALREADY_REVIEWED", "message": "This report has already been reviewed."})

    grant = db.get(RecipientGrant, report.grant_id)
    document = db.get(Document, grant.document_id) if grant else None
    conversation = db.get(ChatConversation, report.conversation_id)
    if grant is None or document is None or conversation is None:
        raise HTTPException(status_code=409, detail={"code": "CHAT_REPORT_CONTEXT_MISSING", "message": "The report's chat or grant is no longer available."})

    now = datetime.now(timezone.utc)
    if body.action == "block_chat":
        # Block only this chat conversation. PDF access and the Recipient's device grant are unchanged.
        conversation.is_closed = True
        conversation.updated_at = now
        report.status = "ACTIONED"
        report.review_action = "BLOCK_CHAT"
    else:
        report.status = "DISMISSED"
        report.review_action = "DISMISSED"
    report.reviewed_at = now
    report.reviewed_by = "FolioVault Owner"

    active_device = db.scalar(
        select(DeviceBinding).where(
            DeviceBinding.grant_id == grant.id,
            DeviceBinding.is_revoked.is_(False),
        ).order_by(DeviceBinding.created_at.desc()).limit(1)
    )
    if active_device is not None:
        db.add(AppNotification(
            recipient_role="recipient",
            recipient_id=active_device.id,
            notification_type="CHAT_BLOCKED" if body.action == "block_chat" else "CHAT_REPORT_REVIEWED",
            title="Chat access blocked" if body.action == "block_chat" else "Chat report reviewed",
            body=(
                "FolioVault Owner closed this chat for this document. Your PDF access is unchanged."
                if body.action == "block_chat"
                else "FolioVault Owner reviewed your chat report."
            ),
            related_id=report.id,
            is_read=False,
            created_at=now,
        ))
    db.commit()
    db.refresh(report)
    return ChatReportItem(
        report_id=report.id,
        conversation_id=conversation.id,
        grant_id=grant.id,
        message_id=report.message_id,
        reporter_role=report.reporter_role,
        recipient_label=grant.recipient_label,
        document_title=document.title,
        reason=report.reason,
        details=report.details,
        status=report.status,
        review_action=report.review_action,
        created_at=ensure_utc(report.created_at),
        reviewed_at=ensure_utc(report.reviewed_at),
    )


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
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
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
    return _chat_message_item(row)
