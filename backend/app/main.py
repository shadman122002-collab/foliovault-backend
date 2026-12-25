import asyncio
import base64
import hashlib
from contextlib import asynccontextmanager
from datetime import datetime, timedelta, timezone
import hmac
import secrets
import uuid

from fastapi import BackgroundTasks, Depends, FastAPI, File, Form, HTTPException, Query, Request, Response, UploadFile, Header, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from slowapi import _rate_limit_exceeded_handler
from slowapi.errors import RateLimitExceeded
from app.rate_limit import limiter
from sqlalchemy import delete, func, or_, select, text, update
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.config import Settings, get_settings, validate_android_key_attestation_configuration, validate_owner_mfa_enrollment_bootstrap
from app.turnstile import TurnstileVerificationUnavailable, validate_turnstile_configuration, verify_turnstile_token
from app.activation_policy import document_recovery_fingerprint_or_raise
from app.crypto import (
    build_challenge_signing_payload,
    canonical_device_fingerprint_for_spki,
    decrypt_pdf_envelope,
    decrypt_prepared_page_png,
    device_key_fingerprint_aliases,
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
    wipe_bytearray,
)
from app.database import Base, SessionLocal, engine, get_db
from app.attestation_verifier import (
    AndroidAttestationRejected,
    AndroidAttestationUnavailable,
    verify_android_key_attestation,
)
from app.mfa import (
    create_totp_secret,
    decrypt_totp_secret,
    encrypt_totp_secret,
    generate_recovery_codes,
    hash_recovery_code,
    matching_totp_counter,
    normalize_recovery_code,
    totp_secret_base32,
    totp_uri,
)
from app.models import (
    AccessEvent,
    ActivationCode,
    AuthChallenge,
    DeviceAttestationChallenge,
    DeviceBinding,
    Document,
    Folder,
    OwnerCredential,
    OwnerMfaRecoveryCode,
    OwnerSession,
    VaultNotification,
    DocumentPreparation,
    PreparedPage,
    PreparedPageCleanup,
    GlobalDeviceBan,
    SecurityAuditEvent,
    RenewalRequest,
)
from app.chat_models import ChatConversation, ChatMessage, ChatMessageRequest, ChatModerationState
from app.chat_moderation import has_prohibited_language
from app.chat_routes import router as chat_router
from app.renewal import router as renewal_router, renewal_access_window_or_raise
from app.preparation import prepare_document_pages
from app.preparation_routes import router as preparation_router
from app.folder_routes import router as folder_router
from app.renderer import inspect_pdf_page_count, render_watermarked_page_png
from app.schemas import (
    ActivateRequest,
    ActivateResponse,
    ActivationAttestationChallengeRequest,
    ActivationAttestationChallengeResponse,
    ActivationStatusSummary,
    ChallengeRequest,
    ChallengeResponse,
    DeviceSummary,
    DocumentMetaResponse,
    GenerateActivationCodeResponse,
    GlobalDeviceBanItem,
    GlobalDeviceBanRequest,
    InstallationPolicyStatusRequest,
    InstallationPolicyStatusResponse,
    HealthResponse,
    OwnerStorageInventoryResponse,
    OwnerAccessEventItem,
    OwnerAccessHistoryResponse,
    OwnerAccessHistoryClearResponse,
    SecurityAuditEventItem,
    OwnerActionResponse,
    OwnerDocumentItem,
    OwnerDocumentUploadResponse,
    OwnerLoginRequest,
    OwnerMfaEnrollRequest,
    OwnerMfaEnrollResponse,
    OwnerMfaConfirmRequest,
    OwnerMfaConfirmResponse,
    OwnerRotateRequest,
    OwnerSessionResponse,
    TokenExchangeRequest,
    TokenExchangeResponse,
    UpdateDocumentAccessRequest,
    ChatConversationItem,
    ChatMessageCreate,
    ChatMessageItem,
    ChatMessagePreview,
    ChatPresenceResponse,
    ChatRequestCreate,
    ChatRequestItem,
)
from app.security import (
    AuthorizedDeviceContext,
    AuthorizedOwnerContext,
    ensure_owner_bootstrap_if_empty,
    require_authorized_device_with_pop,
    require_owner_session,
    ensure_device_not_banned,
    ensure_document_grant_not_banned,
    lock_device_key_policy,
    normalize_installation_identity_hash,
)
from app.storage import get_blob_store
from app.source_blob_cleanup import (
    StorageQuotaExceeded,
    StorageQuotaUnavailable,
    invalidate_storage_inventory,
    lock_storage_capacity,
    process_source_blob_cleanup,
    record_managed_storage_write,
    reserve_source_blob_cleanup_intent,
    schedule_source_blob_cleanup,
)


def _record_access_event(
    db: Session,
    event_type: str,
    document: Document,
    device: DeviceBinding | None = None,
) -> None:
    """Store a privacy-minimal access snapshot without changing grant state."""
    db.add(
        AccessEvent(
            document_id=document.id,
            document_title=document.title,
            recipient_label=document.recipient_label,
            event_type=event_type,
            device_id=device.id if device else None,
            device_label=device.device_label if device else None,
            activation_ref=device.activation_ref if device else None,
            created_at=datetime.now(timezone.utc),
        )
    )


def _is_pending_global_ban_recovery(
    device: DeviceBinding,
    document: Document,
    activation: ActivationCode | None,
) -> bool:
    try:
        identity_fingerprints = set(device_key_fingerprint_aliases(device.public_key_spki_b64))
    except (TypeError, ValueError):
        return False
    document_fingerprint = (document.global_ban_recovery_fingerprint or "").strip().upper()
    activation_fingerprint = (activation.required_key_fingerprint or "").strip().upper() if activation else ""
    return bool(
        device.is_revoked
        and device.is_global_ban_recovery_pending
        and (device.key_fingerprint or "").strip().upper() in identity_fingerprints
        and document_fingerprint in identity_fingerprints
        and activation is not None
        and activation.document_id == document.id
        and activation_fingerprint in identity_fingerprints
        and activation.is_consumed
        and not activation.is_invalidated
    )



def _cancel_pending_renewals_for_device(
    db: Session,
    device: DeviceBinding,
    document: Document,
    owner: AuthorizedOwnerContext,
    now: datetime,
    *,
    event_type: str,
    reason: str,
) -> int:
    """Cancel pending renewals after an Owner action makes their grant unusable.

    Call only after the shared Document -> DeviceBinding lock order has been
    acquired. Renewal decision routes use the same order, so cancellation and
    approval cannot race or deadlock while trying to mutate the same request.
    """
    pending = db.scalars(
        select(RenewalRequest)
        .where(
            RenewalRequest.device_id == device.id,
            RenewalRequest.status == "pending",
        )
        .order_by(RenewalRequest.requested_at, RenewalRequest.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    ).all()
    for item in pending:
        item.status = "cancelled"
        item.decided_at = now
        item.decided_by_owner_session_id = owner.session.id
        owner_notice = db.scalar(
            select(VaultNotification)
            .where(
                VaultNotification.related_id == item.id,
                VaultNotification.device_id == device.id,
                VaultNotification.audience == "owner",
                VaultNotification.notification_type == "RENEWAL_REQUESTED",
            )
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        if owner_notice is not None and owner_notice.read_at is None:
            owner_notice.read_at = now
        db.add(SecurityAuditEvent(
            event_type=event_type,
            subject_type="renewal_request",
            subject_id=item.id,
            key_fingerprint=device.key_fingerprint,
            reason=reason,
            owner_session_id=owner.session.id,
            created_at=now,
        ))
        db.add(VaultNotification(
            device_id=device.id,
            audience="recipient",
            notification_type="RENEWAL_CANCELLED",
            title="Access renewal request cancelled",
            body=f"The pending renewal request for {document.title} was cancelled because the Owner changed its access policy.",
            related_id=item.id,
            created_at=now,
        ))
    return len(pending)


class _OwnerUploadBodyLimitMiddleware:
    """Bound request buffering before FastAPI parses sensitive upload and auth JSON bodies."""

    def __init__(
        self,
        app,
        *,
        max_body_bytes: int,
        max_concurrent_uploads: int = 1,
        max_activation_body_bytes: int = 256 * 1024,
        max_challenge_body_bytes: int = 8 * 1024,
        max_concurrent_attestation_requests: int = 8,
        max_owner_auth_body_bytes: int = 8 * 1024,
        max_concurrent_owner_auth_requests: int = 16,
        request_body_timeout_seconds: float = 300.0,
        attestation_body_timeout_seconds: float = 10.0,
    ) -> None:
        self.app = app
        self.max_body_bytes = max_body_bytes
        self.max_activation_body_bytes = max_activation_body_bytes
        self.max_challenge_body_bytes = max_challenge_body_bytes
        self.request_body_timeout_seconds = request_body_timeout_seconds
        self.attestation_body_timeout_seconds = attestation_body_timeout_seconds
        self.max_owner_auth_body_bytes = max_owner_auth_body_bytes
        self.upload_slots = asyncio.Semaphore(max_concurrent_uploads)
        self.attestation_slots = asyncio.Semaphore(max_concurrent_attestation_requests)
        self.owner_auth_slots = asyncio.Semaphore(max_concurrent_owner_auth_requests)

    async def _reject(self, scope, receive, send, *, status_code: int, code: str, message: str) -> None:
        response = JSONResponse(
            status_code=status_code,
            content={"detail": {"code": code, "message": message}},
            headers={
                "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
                "Pragma": "no-cache",
                "Expires": "0",
                "X-Content-Type-Options": "nosniff",
            },
        )
        await response(scope, receive, send)

    async def __call__(self, scope, receive, send):
        if scope.get("type") != "http" or scope.get("method", "").upper() != "POST":
            await self.app(scope, receive, send)
            return

        path = scope.get("path")
        if path == "/api/v1/owner/documents":
            max_body_bytes = self.max_body_bytes
            code = "FILE_TOO_LARGE"
            message = "PDF upload request exceeds the maximum allowed size."
            timeout_code = "UPLOAD_BODY_TIMEOUT"
            timeout_message = "PDF upload body was not received within the allowed time."
            slots = self.upload_slots
            slot_timeout = 5.0
            busy_code = "UPLOAD_BUSY"
            body_timeout = self.request_body_timeout_seconds
            receive_interval = 60.0
        elif path == "/api/v1/activate":
            max_body_bytes = self.max_activation_body_bytes
            code = "ATTESTATION_REQUEST_TOO_LARGE"
            message = "Device activation request exceeds the maximum allowed size."
            timeout_code = "ATTESTATION_REQUEST_TIMEOUT"
            timeout_message = "Device activation request body was not received within the allowed time."
            slots = self.attestation_slots
            slot_timeout = 1.0
            busy_code = "ATTESTATION_BUSY"
            body_timeout = self.attestation_body_timeout_seconds
            receive_interval = 5.0
        elif path == "/api/v1/activate/challenge":
            max_body_bytes = self.max_challenge_body_bytes
            code = "ATTESTATION_CHALLENGE_REQUEST_TOO_LARGE"
            message = "Activation challenge request exceeds the maximum allowed size."
            timeout_code = "ATTESTATION_REQUEST_TIMEOUT"
            timeout_message = "Activation challenge request body was not received within the allowed time."
            slots = self.attestation_slots
            slot_timeout = 1.0
            busy_code = "ATTESTATION_BUSY"
            body_timeout = self.attestation_body_timeout_seconds
            receive_interval = 5.0
        elif path in {
            "/api/v1/owner/auth/login",
            "/api/v1/owner/auth/mfa/enroll",
            "/api/v1/owner/auth/mfa/confirm",
            "/api/v1/owner/auth/rotate",
            "/api/v1/owner/auth/logout",
            "/api/v1/owner/auth/revoke-sessions",
        }:
            max_body_bytes = self.max_owner_auth_body_bytes
            code = "OWNER_AUTH_REQUEST_TOO_LARGE"
            message = "Owner authentication request exceeds the maximum allowed size."
            timeout_code = "OWNER_AUTH_REQUEST_TIMEOUT"
            timeout_message = "Owner authentication request body was not received within the allowed time."
            slots = self.owner_auth_slots
            slot_timeout = 1.0
            busy_code = "OWNER_AUTH_BUSY"
            body_timeout = self.attestation_body_timeout_seconds
            receive_interval = 5.0
        else:
            await self.app(scope, receive, send)
            return

        content_length_values = [
            value
            for name, value in scope.get("headers", [])
            if name.lower() == b"content-length"
        ]
        if len(content_length_values) > 1:
            await self._reject(
                scope,
                receive,
                send,
                status_code=status.HTTP_400_BAD_REQUEST,
                code="INVALID_CONTENT_LENGTH",
                message="Request contains ambiguous duplicate Content-Length headers.",
            )
            return
        raw_length = content_length_values[0] if content_length_values else None
        if raw_length is not None:
            try:
                declared_length = int(raw_length)
            except (TypeError, ValueError):
                declared_length = -1
            if declared_length < 0 or declared_length > max_body_bytes:
                await self._reject(
                    scope,
                    receive,
                    send,
                    status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
                    code=code,
                    message=message,
                )
                return

        try:
            await asyncio.wait_for(slots.acquire(), timeout=slot_timeout)
        except asyncio.TimeoutError:
            await self._reject(
                scope,
                receive,
                send,
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                code=busy_code,
                message="The request processor is busy. Retry shortly.",
            )
            return

        try:
            buffered = bytearray()
            disconnected = False
            body_deadline = asyncio.get_running_loop().time() + body_timeout
            try:
                while True:
                    remaining = body_deadline - asyncio.get_running_loop().time()
                    if remaining <= 0:
                        raise asyncio.TimeoutError
                    incoming_message = await asyncio.wait_for(
                        receive(),
                        timeout=min(receive_interval, remaining),
                    )
                    if incoming_message.get("type") == "http.disconnect":
                        disconnected = True
                        break
                    if incoming_message.get("type") != "http.request":
                        continue
                    incoming_body = incoming_message.get("body", b"")
                    if len(buffered) + len(incoming_body) > max_body_bytes:
                        await self._reject(
                            scope,
                            receive,
                            send,
                            status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
                            code=code,
                            message=message,
                        )
                        return
                    buffered.extend(incoming_body)
                    if not incoming_message.get("more_body", False):
                        break
            except asyncio.TimeoutError:
                await self._reject(
                    scope,
                    receive,
                    send,
                    status_code=status.HTTP_408_REQUEST_TIMEOUT,
                    code=timeout_code,
                    message=timeout_message,
                )
                return

            if disconnected:
                return

            body = bytes(buffered)
            replayed = False

            async def replay_receive():
                nonlocal replayed
                if not replayed:
                    replayed = True
                    return {"type": "http.request", "body": body, "more_body": False}
                return await receive()

            await self.app(scope, replay_receive, send)
        finally:
            slots.release()


settings_init = get_settings()


def validate_production_configuration(settings: Settings) -> None:
    """Fail closed instead of silently running staging/production on ephemeral resources."""
    environment = settings.normalized_environment
    if environment not in {"staging", "production"}:
        return

    label = environment.capitalize()
    if not settings.normalized_database_url.startswith("postgresql+psycopg://"):
        raise RuntimeError(f"{label} DATABASE_URL must point to PostgreSQL via psycopg.")

    try:
        storage_backend = settings.validated_storage_backend()
    except ValueError as exc:
        raise RuntimeError(f"{label} storage configuration is invalid: {exc}") from exc
    if storage_backend not in {"neon", "neon_object_storage", "object-storage", "r2"}:
        raise RuntimeError(f"{label} STORAGE_BACKEND must be 'neon' or 'r2'; local storage is not persistent.")

    # Accessing these properties validates presence, format, and minimum key material.
    _ = settings.master_key_bytes
    _ = settings.activation_pepper_bytes
    _ = settings.token_signing_secret
    # Constructing the adapter validates the required provider credentials without uploading data.
    get_blob_store(settings)



def require_turnstile_or_raise(token: str | None, action: str, settings: Settings) -> None:
    """Enforce server-verified Turnstile only when its explicit feature flag is enabled."""
    if not settings.turnstile_enabled:
        return
    try:
        accepted = verify_turnstile_token(token, action, settings)
    except TurnstileVerificationUnavailable as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "CHALLENGE_VERIFICATION_UNAVAILABLE",
                "message": "The security challenge service is temporarily unavailable. Try again later.",
            },
        ) from exc
    if not accepted:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "CHALLENGE_REQUIRED",
                "message": "A valid security challenge is required.",
            },
        )


@asynccontextmanager
async def lifespan(_: FastAPI):
    settings = get_settings()
    validate_turnstile_configuration(settings)
    validate_production_configuration(settings)
    validate_android_key_attestation_configuration(settings)
    if settings.normalized_environment in {"development", "test"}:
        Base.metadata.create_all(bind=engine)
    with SessionLocal() as db:
        owner_credential = ensure_owner_bootstrap_if_empty(db, settings)
        if settings.normalized_environment == "production" and owner_credential is None:
            raise RuntimeError(
                "No active Owner Console credential exists. Configure OWNER_BOOTSTRAP_SECRET "
                "for first startup or verify the existing owner credential in PostgreSQL."
            )
        if owner_credential is not None:
            validate_owner_mfa_enrollment_bootstrap(
                settings,
                mfa_enabled=owner_credential.mfa_enabled,
            )
    yield


app = FastAPI(
    title="FolioVault Cloud API",
    version="2.0.0",
    docs_url="/docs" if settings_init.normalized_environment != "production" else None,
    redoc_url=None,
    lifespan=lifespan,
)
app.add_middleware(
    _OwnerUploadBodyLimitMiddleware,
    max_body_bytes=settings_init.MAX_PDF_UPLOAD_BYTES + 128 * 1024,
    max_concurrent_uploads=1,
)


@app.middleware("http")
async def prevent_api_response_caching(request: Request, call_next):
    """Prevent credentials, MFA secrets and protected API data from entering caches."""
    response = await call_next(request)
    if request.url.path.startswith("/api/v1/"):
        response.headers["Cache-Control"] = "no-store, no-cache, must-revalidate, max-age=0"
        response.headers["Pragma"] = "no-cache"
        response.headers["Expires"] = "0"
    return response

app.include_router(chat_router)
app.include_router(renewal_router)
app.include_router(preparation_router)
app.include_router(folder_router)

app.state.limiter = limiter
app.add_exception_handler(RateLimitExceeded, _rate_limit_exceeded_handler)

cors_origins = [o.strip() for o in settings_init.CORS_ORIGINS.split(",") if o.strip()]
if cors_origins:
    app.add_middleware(
        CORSMiddleware,
        allow_origins=cors_origins,
        allow_methods=["GET", "POST", "PATCH"],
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


@app.post("/api/v1/owner/storage/cleanup")
@limiter.limit("10/minute")
def owner_storage_cleanup(
    request: Request,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Retry exact-key cleanup for expired source-PDF upload intents."""
    try:
        summary = process_source_blob_cleanup(db, get_blob_store(settings), limit=25)
    except Exception as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "SOURCE_OBJECT_CLEANUP_UNAVAILABLE",
                "message": "Source-object cleanup could not be completed. Pending exact-key intents were retained for retry.",
            },
        ) from exc

    # Audit only aggregate counts and the authenticated Owner session; never
    # persist raw storage keys, bucket names, object metadata or provider errors.
    try:
        db.add(
            SecurityAuditEvent(
                event_type="SOURCE_OBJECT_CLEANUP_RUN",
                subject_type="storage_cleanup",
                subject_id=str(uuid.uuid4()),
                reason=(
                    "Owner retried exact-key storage cleanup: "
                    f"checked={summary['checked']}, deleted={summary['deleted']}, "
                    f"preserved={summary['preserved']}, retry_pending={summary['retry_pending']}, "
                    f"blocked={summary['blocked']}."
                ),
                owner_session_id=owner.session.id,
                created_at=datetime.now(timezone.utc),
            )
        )
        db.commit()
    except Exception as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "SOURCE_OBJECT_CLEANUP_AUDIT_FAILED",
                "message": "The cleanup attempt completed or was safely retried, but its audit record could not be saved. Retry is safe.",
            },
        ) from exc

    return {"status": "completed", **summary}


@app.get("/health", response_model=HealthResponse)
@app.get("/api/v1/health", response_model=HealthResponse)
def health(db: Session = Depends(get_db), settings: Settings = Depends(get_settings)):
    try:
        # Construct the configured adapter before advertising service health.
        # This validates production storage selection and required credentials
        # without performing a billable object operation or exposing bucket data.
        get_blob_store(settings)
    except Exception as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "STORAGE_BACKEND_NOT_CONFIGURED",
                "message": "Encrypted object storage is not configured for this environment.",
            },
        ) from exc

    try:
        db.execute(text("SELECT 1"))
    except Exception as exc:
        # A failed health probe must not be reported as an application 500.
        # Roll back the failed transaction so the request-scoped session can close cleanly.
        try:
            db.rollback()
        except Exception:
            pass
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "DATABASE_UNAVAILABLE",
                "message": "The database is temporarily unavailable. Retry after service recovery.",
            },
        ) from exc

    now = datetime.now(timezone.utc)
    return HealthResponse(
        status="ok",
        storage_backend=settings.STORAGE_BACKEND,
        server_time=now,
        server_epoch_seconds=int(now.timestamp()),
    )


@app.get("/api/v1/owner/storage/inventory", response_model=OwnerStorageInventoryResponse)
@limiter.limit("12/hour")
def owner_storage_inventory(
    request: Request,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    settings: Settings = Depends(get_settings),
):
    # Only managed FolioVault object prefixes are counted; unrelated bucket
    # objects and health-check probes are intentionally excluded.
    try:
        inventory = get_blob_store(settings).get_inventory(("documents/", "prepared-pages/"))
    except Exception as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "STORAGE_INVENTORY_UNAVAILABLE",
                "message": "Encrypted storage usage could not be measured. Refresh and try again later.",
            },
        ) from exc

    source_count, source_bytes = inventory.get("documents/", (0, 0))
    prepared_count, prepared_bytes = inventory.get("prepared-pages/", (0, 0))
    now = datetime.now(timezone.utc)
    return OwnerStorageInventoryResponse(
        source_object_count=source_count,
        source_bytes=source_bytes,
        prepared_page_object_count=prepared_count,
        prepared_page_bytes=prepared_bytes,
        total_object_count=source_count + prepared_count,
        total_bytes=source_bytes + prepared_bytes,
        measured_at=now,
    )


@app.get("/api/v1/owner/access-history", response_model=OwnerAccessHistoryResponse)
@limiter.limit("20/minute")
def owner_access_history(
    request: Request,
    limit: int = Query(default=50, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    total_count = db.scalar(select(func.count(AccessEvent.id))) or 0
    events = db.scalars(
        select(AccessEvent)
        .order_by(AccessEvent.created_at.desc(), AccessEvent.id.desc())
        .offset(offset)
        .limit(limit)
    ).all()
    return OwnerAccessHistoryResponse(
        total_count=int(total_count),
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


@app.delete("/api/v1/owner/access-history", response_model=OwnerAccessHistoryClearResponse)
@limiter.limit("5/hour")
def owner_clear_access_history(
    request: Request,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    """Delete historical snapshots only; active documents, grants and sessions are untouched."""
    result = db.execute(delete(AccessEvent))
    deleted_count = max(0, int(result.rowcount or 0))
    db.add(
        SecurityAuditEvent(
            event_type="ACCESS_HISTORY_CLEARED",
            subject_type="access_history",
            subject_id=str(uuid.uuid4()),
            reason=(
                f"Owner cleared {deleted_count} PDF access-history record(s). "
                "Documents, activation codes, device grants, bans and sessions were unchanged."
            ),
            owner_session_id=_owner.session.id,
            created_at=datetime.now(timezone.utc),
        )
    )
    db.commit()
    return OwnerAccessHistoryClearResponse(
        status="access_history_cleared",
        deleted_count=deleted_count,
    )


@app.get("/api/v1/owner/audit-events", response_model=list[SecurityAuditEventItem])
@limiter.limit("60/minute")
def owner_audit_events(
    request: Request,
    limit: int = Query(default=100, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    """Return paginated, newest-first security and access audit history."""
    return db.scalars(
        select(SecurityAuditEvent)
        .order_by(SecurityAuditEvent.created_at.desc(), SecurityAuditEvent.id.desc())
        .offset(offset)
        .limit(limit)
    ).all()


@app.delete("/api/v1/owner/audit-events", response_model=OwnerActionResponse)
@limiter.limit("6/hour")
def owner_clear_audit_events(
    request: Request,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    """Clear audit history only; preserve documents, grants, sessions and policy state."""
    result = db.execute(delete(SecurityAuditEvent))
    affected = max(0, int(result.rowcount or 0))
    db.add(
        SecurityAuditEvent(
            event_type="AUDIT_HISTORY_CLEARED",
            subject_type="audit_history",
            subject_id=str(uuid.uuid4()),
            reason=(
                f"Owner cleared {affected} prior audit record(s). "
                "Document access, device grants, credentials and sessions were not modified."
            ),
            owner_session_id=owner.session.id,
            created_at=datetime.now(timezone.utc),
        )
    )
    db.commit()
    return OwnerActionResponse(status="cleared", affected_records=affected)


@app.post("/api/v1/owner/auth/mfa/enroll", response_model=OwnerMfaEnrollResponse)
@limiter.limit("3/hour")
def owner_mfa_enroll(
    request: Request,
    body: OwnerMfaEnrollRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    """Start first-time Owner TOTP enrollment; the independent bootstrap secret is required."""
    bootstrap_secret = settings.owner_mfa_enrollment_secret
    if bootstrap_secret is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "OWNER_MFA_ENROLLMENT_NOT_CONFIGURED", "message": "Owner MFA enrollment is not provisioned on the server."},
        )
    credential = db.scalar(
        select(OwnerCredential)
        .where(OwnerCredential.is_active.is_(True))
        .order_by(OwnerCredential.version.desc())
        .limit(1)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if credential is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "OWNER_AUTH_NOT_CONFIGURED", "message": "Owner bootstrap credential is not configured on the server."},
        )
    if (
        not verify_owner_secret(body.passphrase, credential.password_hash)
        or not hmac.compare_digest(body.bootstrap_secret.encode("utf-8"), bootstrap_secret.encode("utf-8"))
    ):
        db.add(SecurityAuditEvent(
            event_type="OWNER_MFA_ENROLLMENT_FAILED",
            subject_type="owner_credential",
            subject_id=credential.id,
            reason="Owner MFA enrollment credentials did not verify.",
            created_at=datetime.now(timezone.utc),
        ))
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_MFA_ENROLLMENT_DENIED", "message": "Owner MFA enrollment could not be authorized."},
        )
    if credential.mfa_enabled:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "OWNER_MFA_ALREADY_ENABLED", "message": "Owner MFA is already enabled."},
        )

    now = datetime.now(timezone.utc)
    setup_expires_at = credential.mfa_setup_expires_at
    secret: bytes | None = None
    if credential.mfa_secret_encrypted and setup_expires_at is not None and ensure_utc(setup_expires_at) > now:
        try:
            secret = decrypt_totp_secret(credential.mfa_secret_encrypted, settings.master_key_bytes)
        except ValueError:
            # MFA is not enabled yet. Require both Owner credentials (already checked
            # above), record the damaged pending setup, and issue a fresh setup secret.
            db.add(SecurityAuditEvent(
                event_type="OWNER_MFA_SETUP_SECRET_RECOVERED",
                subject_type="owner_credential",
                subject_id=credential.id,
                reason="A pending Owner MFA setup secret could not be authenticated; a new enrollment secret was issued.",
                created_at=now,
            ))
    if secret is None:
        secret = create_totp_secret()
        credential.mfa_secret_encrypted = encrypt_totp_secret(secret, settings.master_key_bytes)
        credential.mfa_setup_expires_at = now + timedelta(minutes=15)
        db.commit()
        setup_expires_at = credential.mfa_setup_expires_at

    encoded_secret = totp_secret_base32(secret)
    return OwnerMfaEnrollResponse(
        secret_base32=encoded_secret,
        otpauth_uri=totp_uri(encoded_secret, "FolioVault Owner"),
        expires_at=ensure_utc(setup_expires_at),
    )


@app.post("/api/v1/owner/auth/mfa/confirm", response_model=OwnerMfaConfirmResponse)
@limiter.limit("5/minute")
def owner_mfa_confirm(
    request: Request,
    body: OwnerMfaConfirmRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    credential = db.scalar(
        select(OwnerCredential)
        .where(OwnerCredential.is_active.is_(True))
        .order_by(OwnerCredential.version.desc())
        .limit(1)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    now = datetime.now(timezone.utc)
    if (
        credential is None
        or not verify_owner_secret(body.passphrase, credential.password_hash)
        or credential.mfa_enabled
        or not credential.mfa_secret_encrypted
        or credential.mfa_setup_expires_at is None
        or ensure_utc(credential.mfa_setup_expires_at) <= now
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_MFA_SETUP_INVALID", "message": "Owner MFA enrollment is invalid or expired."},
        )

    try:
        secret = decrypt_totp_secret(credential.mfa_secret_encrypted, settings.master_key_bytes)
    except ValueError:
        db.add(SecurityAuditEvent(
            event_type="OWNER_MFA_CONFIGURATION_INVALID",
            subject_type="owner_credential",
            subject_id=credential.id,
            reason="Owner MFA enrollment state contains an unreadable encrypted authenticator secret.",
            created_at=now,
        ))
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "OWNER_MFA_CONFIGURATION_INVALID", "message": "Owner MFA configuration is unavailable; contact the service administrator."},
        )
    accepted_counter = matching_totp_counter(secret, body.totp_code)
    if accepted_counter is None or (
        credential.mfa_last_totp_counter is not None
        and accepted_counter <= credential.mfa_last_totp_counter
    ):
        db.add(SecurityAuditEvent(
            event_type="OWNER_MFA_ENROLLMENT_CONFIRM_FAILED",
            subject_type="owner_credential",
            subject_id=credential.id,
            reason="Owner MFA enrollment code was invalid or replayed.",
            created_at=now,
        ))
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_MFA_CODE_INVALID", "message": "The authenticator code is invalid or has already been used."},
        )

    credential.mfa_enabled = True
    credential.mfa_enabled_at = now
    credential.mfa_setup_expires_at = None
    credential.mfa_last_totp_counter = accepted_counter
    revoked_sessions = db.execute(
        update(OwnerSession)
        .where(
            OwnerSession.credential_id == credential.id,
            OwnerSession.is_revoked.is_(False),
        )
        .values(is_revoked=True)
    )
    db.add(SecurityAuditEvent(
        event_type="OWNER_MFA_ENABLED_SESSIONS_REVOKED",
        subject_type="owner_credential",
        subject_id=credential.id,
        reason=f"Owner MFA was enabled and {revoked_sessions.rowcount or 0} pre-existing session(s) were revoked.",
        created_at=now,
    ))
    db.execute(delete(OwnerMfaRecoveryCode).where(
        OwnerMfaRecoveryCode.owner_credential_id == credential.id
    ))
    recovery_codes = generate_recovery_codes()
    for code in recovery_codes:
        db.add(OwnerMfaRecoveryCode(
            owner_credential_id=credential.id,
            code_hash=hash_recovery_code(code, settings.activation_pepper_bytes),
            created_at=now,
        ))
    db.add(SecurityAuditEvent(
        event_type="OWNER_MFA_ENABLED",
        subject_type="owner_credential",
        subject_id=credential.id,
        reason="Owner enabled authenticator-based multi-factor authentication and received one-time recovery codes.",
        created_at=now,
    ))
    db.commit()
    return OwnerMfaConfirmResponse(enabled_at=now, recovery_codes=recovery_codes)


@app.post("/api/v1/owner/auth/login", response_model=OwnerSessionResponse)
@limiter.limit("10/minute")
def owner_login(
    request: Request,
    body: OwnerLoginRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    require_turnstile_or_raise(body.turnstile_token, "owner_login", settings)
    cred = ensure_owner_bootstrap_if_empty(db, settings)
    if cred is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "OWNER_AUTH_NOT_CONFIGURED", "message": "Owner bootstrap credential is not configured on the server."},
        )
    # Login and credential mutation share the same active-credential lock.
    # This prevents a login racing with rotation from inserting a live session
    # for a credential that has already been deactivated.
    cred = db.scalar(
        select(OwnerCredential)
        .where(OwnerCredential.is_active.is_(True))
        .order_by(OwnerCredential.version.desc())
        .limit(1)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if cred is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={"code": "OWNER_AUTH_NOT_CONFIGURED", "message": "Owner bootstrap credential is not configured on the server."},
        )
    if not verify_owner_secret(body.passphrase, cred.password_hash):
        db.add(SecurityAuditEvent(
            event_type="OWNER_LOGIN_FAILED",
            subject_type="owner_credential",
            subject_id=cred.id,
            reason="Owner login rejected; credentials did not verify.",
            created_at=datetime.now(timezone.utc),
        ))
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_OWNER_CREDENTIALS", "message": "Invalid owner passphrase."},
        )

    now = datetime.now(timezone.utc)
    if settings.owner_mfa_required and not cred.mfa_enabled:
        db.add(SecurityAuditEvent(
            event_type="OWNER_MFA_SETUP_REQUIRED",
            subject_type="owner_credential",
            subject_id=cred.id,
            reason="Owner passphrase was valid, but sign-in was blocked until mandatory MFA enrollment is completed.",
            created_at=now,
        ))
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "OWNER_MFA_SETUP_REQUIRED", "message": "Owner MFA enrollment is required before sign-in."},
        )
    if cred.mfa_enabled:
        valid_mfa = False
        if not cred.mfa_secret_encrypted:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail={"code": "OWNER_MFA_CONFIGURATION_INVALID", "message": "Owner MFA configuration is incomplete; sign-in is blocked."},
            )
        supplied_code = (body.mfa_code or "").strip()
        if len(supplied_code) == 6 and supplied_code.isascii() and supplied_code.isdigit():
            try:
                mfa_secret = decrypt_totp_secret(cred.mfa_secret_encrypted, settings.master_key_bytes)
            except ValueError:
                db.add(SecurityAuditEvent(
                    event_type="OWNER_MFA_CONFIGURATION_INVALID",
                    subject_type="owner_credential",
                    subject_id=cred.id,
                    reason="Owner MFA state contains an unreadable encrypted authenticator secret.",
                    created_at=now,
                ))
                db.commit()
                raise HTTPException(
                    status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                    detail={"code": "OWNER_MFA_CONFIGURATION_INVALID", "message": "Owner MFA configuration is unavailable; contact the service administrator."},
                )
            accepted_counter = matching_totp_counter(mfa_secret, supplied_code)
            if accepted_counter is not None and (
                cred.mfa_last_totp_counter is None or accepted_counter > cred.mfa_last_totp_counter
            ):
                cred.mfa_last_totp_counter = accepted_counter
                valid_mfa = True
        elif supplied_code:
            canonical_recovery_code = normalize_recovery_code(supplied_code)
            if canonical_recovery_code is not None:
                recovery_hash = hash_recovery_code(
                    canonical_recovery_code,
                    settings.activation_pepper_bytes,
                )
                recovery_record = db.scalar(
                    select(OwnerMfaRecoveryCode)
                    .where(
                        OwnerMfaRecoveryCode.owner_credential_id == cred.id,
                        OwnerMfaRecoveryCode.code_hash == recovery_hash,
                        OwnerMfaRecoveryCode.used_at.is_(None),
                    )
                    .with_for_update()
                )
                if recovery_record is not None:
                    consumed = db.execute(
                        update(OwnerMfaRecoveryCode)
                        .where(
                            OwnerMfaRecoveryCode.id == recovery_record.id,
                            OwnerMfaRecoveryCode.used_at.is_(None),
                        )
                        .values(used_at=now)
                    )
                    valid_mfa = consumed.rowcount == 1
        if not valid_mfa:
            db.add(SecurityAuditEvent(
                event_type="OWNER_MFA_LOGIN_FAILED",
                subject_type="owner_credential",
                subject_id=cred.id,
                reason="Owner login rejected; second-factor code was missing, invalid or replayed.",
                created_at=now,
            ))
            db.commit()
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail={"code": "OWNER_MFA_REQUIRED", "message": "A valid, unused authenticator or recovery code is required."},
            )
        db.add(SecurityAuditEvent(
            event_type="OWNER_MFA_LOGIN_SUCCEEDED",
            subject_type="owner_credential",
            subject_id=cred.id,
            reason="Owner second factor was verified.",
            created_at=now,
        ))
    # Product invariant: Owner sessions expire after exactly 24 hours; do not allow
    # deployment environment overrides to extend this privileged session window.
    expires_at = now + timedelta(hours=24)
    raw_token = secrets.token_urlsafe(32)
    session = OwnerSession(
        credential_id=cred.id,
        token_hash=hash_session_token(raw_token),
        expires_at=expires_at,
        is_revoked=False,
    )
    db.add(session)
    db.flush()
    db.add(SecurityAuditEvent(
        event_type="OWNER_LOGIN_SUCCEEDED",
        subject_type="owner_session",
        subject_id=session.id,
        reason="Owner authenticated and a new session was issued.",
        owner_session_id=session.id,
        created_at=now,
    ))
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
    db.add(SecurityAuditEvent(
        event_type="OWNER_LOGOUT",
        subject_type="owner_session",
        subject_id=owner.session.id,
        reason="Owner ended the current session.",
        owner_session_id=owner.session.id,
        created_at=datetime.now(timezone.utc),
    ))
    db.commit()
    return OwnerActionResponse(status="logged_out", revoked_sessions=1)


@app.post("/api/v1/owner/auth/revoke-sessions", response_model=OwnerActionResponse)
def owner_revoke_all_sessions(
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    active_credential = db.scalar(
        select(OwnerCredential)
        .where(OwnerCredential.is_active.is_(True))
        .order_by(OwnerCredential.version.desc())
        .limit(1)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if (
        active_credential is None
        or active_credential.id != owner.credential.id
        or active_credential.revoked_at is not None
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_SESSION_REVOKED", "message": "Owner credentials changed. Sign in again."},
        )
    current_session = db.scalar(
        select(OwnerSession)
        .where(OwnerSession.id == owner.session.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    now = datetime.now(timezone.utc)
    if (
        current_session is None
        or current_session.credential_id != active_credential.id
        or current_session.is_revoked
        or ensure_utc(current_session.expires_at) <= now
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_SESSION_REVOKED", "message": "Owner session expired or was revoked. Sign in again."},
        )
    res = db.execute(
        update(OwnerSession)
        .where(OwnerSession.is_revoked.is_(False))
        .values(is_revoked=True)
    )
    db.add(SecurityAuditEvent(
        event_type="OWNER_SESSIONS_REVOKED",
        subject_type="owner_credential",
        subject_id=owner.credential.id,
        reason=f"Owner revoked {res.rowcount or 0} active session(s).",
        owner_session_id=owner.session.id,
        created_at=datetime.now(timezone.utc),
    ))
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
    # Serialize all credential mutations on the active credential row. A
    # concurrent rotation or session-revocation request must not create two
    # active credentials with the same next version or issue a session from
    # an already-revoked Owner session.
    active_credential = db.scalar(
        select(OwnerCredential)
        .where(OwnerCredential.is_active.is_(True))
        .order_by(OwnerCredential.version.desc())
        .limit(1)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if (
        active_credential is None
        or active_credential.id != owner.credential.id
        or active_credential.revoked_at is not None
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_SESSION_REVOKED", "message": "Owner credentials changed. Sign in again before rotating the credential."},
        )

    current_session = db.scalar(
        select(OwnerSession)
        .where(OwnerSession.id == owner.session.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    now = datetime.now(timezone.utc)
    if (
        current_session is None
        or current_session.credential_id != active_credential.id
        or current_session.is_revoked
        or ensure_utc(current_session.expires_at) <= now
    ):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_SESSION_REVOKED", "message": "Owner session expired or was revoked. Sign in again."},
        )

    if not verify_owner_secret(body.current_passphrase, active_credential.password_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_OWNER_CREDENTIALS", "message": "Current owner passphrase is incorrect."},
        )
    if body.current_passphrase == body.new_passphrase:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={"code": "WEAK_ROTATION", "message": "New passphrase must differ from the current passphrase."},
        )

    new_hash = hash_owner_secret(body.new_passphrase)
    new_version = active_credential.version + 1
    raw_token = secrets.token_urlsafe(32)
    # Product invariant: Owner sessions expire after exactly 24 hours; do not allow
    # deployment environment overrides to extend this privileged session window.
    expires_at = now + timedelta(hours=24)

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
        mfa_secret_encrypted=active_credential.mfa_secret_encrypted,
        mfa_enabled=active_credential.mfa_enabled,
        mfa_enabled_at=active_credential.mfa_enabled_at,
        mfa_last_totp_counter=active_credential.mfa_last_totp_counter,
        created_at=now,
    )
    db.add(new_cred)
    db.flush()
    # MFA remains attached to the Owner identity across passphrase rotation.
    # Transfer only unused one-time recovery codes to the new credential version.
    db.execute(
        update(OwnerMfaRecoveryCode)
        .where(
            OwnerMfaRecoveryCode.owner_credential_id == active_credential.id,
            OwnerMfaRecoveryCode.used_at.is_(None),
        )
        .values(owner_credential_id=new_cred.id)
    )

    new_session = OwnerSession(
        credential_id=new_cred.id,
        token_hash=hash_session_token(raw_token),
        expires_at=expires_at,
        is_revoked=False,
        created_at=now,
    )
    db.add(new_session)
    db.add(SecurityAuditEvent(
        event_type="OWNER_CREDENTIAL_ROTATED",
        subject_type="owner_credential",
        subject_id=new_cred.id,
        reason="Owner credential was rotated; prior active sessions were revoked.",
        owner_session_id=owner.session.id,
        created_at=now,
    ))
    db.commit()

    return OwnerSessionResponse(
        session_token=raw_token,
        expires_at=expires_at,
        credential_version=new_cred.version,
    )


def _owner_upload_request_fingerprint(
    raw_bytes: bytes,
    *,
    title: str,
    recipient_label: str,
    owner_note: str,
    folder_id: str | None,
) -> str:
    """Bind an idempotency key to exact PDF bytes and normalized upload metadata."""
    digest = hashlib.sha256()
    values = (
        b"foliovault-owner-pdf-upload-v1",
        hashlib.sha256(raw_bytes).hexdigest().encode("ascii"),
        title.encode("utf-8"),
        recipient_label.encode("utf-8"),
        owner_note.encode("utf-8"),
        (folder_id or "").encode("utf-8"),
    )
    for value in values:
        digest.update(len(value).to_bytes(8, "big"))
        digest.update(value)
    return digest.hexdigest()


def _owner_document_upload_response(doc: Document) -> OwnerDocumentUploadResponse:
    return OwnerDocumentUploadResponse(
        document_id=doc.id,
        title=doc.title,
        recipient_label=doc.recipient_label,
        folder_id=doc.folder_id,
        folder_name=doc.folder.name if doc.folder else None,
        file_size_bytes=doc.file_size_bytes,
        page_count=doc.page_count,
        is_enabled=doc.is_enabled,
        created_at=ensure_utc(doc.created_at),
    )


def _raise_owner_upload_key_conflict() -> None:
    raise HTTPException(
        status_code=status.HTTP_409_CONFLICT,
        detail={"code": "IDEMPOTENCY_KEY_REUSED", "message": "This upload request key was already used for different PDF content or metadata. Start a new upload operation.",},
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
    idempotency_key: str | None = Header(default=None, alias="Idempotency-Key", max_length=36),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    canonical_upload_request_key = None
    if idempotency_key is not None:
        try:
            canonical_upload_request_key = str(uuid.UUID(idempotency_key))
        except (ValueError, AttributeError) as exc:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail={"code": "INVALID_IDEMPOTENCY_KEY", "message": "Idempotency-Key must be a UUID."},
            ) from exc

    raw_bytes = bytearray(await file.read(settings.MAX_PDF_UPLOAD_BYTES + 1))
    try:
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

        normalized_recipient_label = recipient_label.strip()
        if not normalized_recipient_label:
            raise HTTPException(
                status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
                detail={"code": "INVALID_RECIPIENT_LABEL", "message": "Recipient name cannot be blank."},
            )
        normalized_title = title.strip()
        normalized_owner_note = owner_note.strip()
        request_fingerprint = None
        if canonical_upload_request_key is not None:
            request_fingerprint = _owner_upload_request_fingerprint(
                raw_bytes,
                title=normalized_title,
                recipient_label=normalized_recipient_label,
                owner_note=normalized_owner_note,
                folder_id=folder_id,
            )
            existing_upload = db.scalar(
                select(Document).where(Document.upload_request_key == canonical_upload_request_key)
            )
            if existing_upload is not None:
                if existing_upload.upload_request_fingerprint != request_fingerprint:
                    _raise_owner_upload_key_conflict()
                return _owner_document_upload_response(existing_upload)

        page_count = await inspect_pdf_page_count(raw_bytes, settings)
        folder = None
        if folder_id:
            # Serialize every write into this folder on its row before inspecting
            # current members. This closes the concurrent-upload/move race.
            folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
            if folder is None:
                raise HTTPException(
                    status_code=status.HTTP_404_NOT_FOUND,
                    detail={"code": "FOLDER_NOT_FOUND", "message": "The selected folder no longer exists."},
                )
            folder_documents = db.scalars(
                select(Document).where(Document.folder_id == folder_id).order_by(Document.id).with_for_update()
            ).all()
            recipient_key = normalized_recipient_label.casefold()
            if any(document.recipient_label.strip().casefold() != recipient_key for document in folder_documents):
                raise HTTPException(
                    status_code=status.HTTP_409_CONFLICT,
                    detail={
                        "code": "FOLDER_RECIPIENT_MISMATCH",
                        "message": "All PDFs in a folder must belong to the same Recipient. Choose a folder for this Recipient or create a new folder.",
                    },
                )

        document_id = str(uuid.uuid4())
        blob_key = f"documents/{document_id}.enc"
        envelope = encrypt_pdf_envelope(raw_bytes, settings.master_key_bytes, document_id)
    finally:
        wipe_bytearray(raw_bytes)

    try:
        blob_store = get_blob_store(settings)
        cleanup_intent = reserve_source_blob_cleanup_intent(db, blob_key)
    except Exception as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "UPLOAD_RESERVATION_FAILED",
                "message": "A durable storage cleanup reservation could not be created. The PDF was not uploaded.",
            },
        ) from exc

    # Reserving the cleanup intent commits its own transaction. Reacquire the
    # folder lock and repeat the recipient invariant before uploading bytes.
    if folder_id:
        folder = db.scalar(select(Folder).where(Folder.id == folder_id).with_for_update())
        if folder is None:
            db.delete(cleanup_intent)
            db.commit()
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail={"code": "FOLDER_NOT_FOUND", "message": "The selected folder no longer exists."},
            )
        folder_documents = db.scalars(
            select(Document).where(Document.folder_id == folder_id).order_by(Document.id).with_for_update()
        ).all()
        recipient_key = normalized_recipient_label.casefold()
        if any(document.recipient_label.strip().casefold() != recipient_key for document in folder_documents):
            db.delete(cleanup_intent)
            db.commit()
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={
                    "code": "FOLDER_RECIPIENT_MISMATCH",
                    "message": "The folder contents changed during upload preparation. Choose a folder for this Recipient or create a new folder.",
                },
            )

    try:
        quota_lock = lock_storage_capacity(
            db,
            blob_store,
            len(envelope.ciphertext),
            settings.MAX_MANAGED_STORAGE_BYTES,
        )
    except StorageQuotaExceeded as exc:
        db.delete(cleanup_intent)
        db.commit()
        raise HTTPException(
            status_code=status.HTTP_507_INSUFFICIENT_STORAGE,
            detail={
                "code": "STORAGE_QUOTA_EXCEEDED",
                "message": "The managed encrypted-storage allowance is full. Remove unused protected documents or review the configured storage limit before uploading more.",
            },
        ) from exc
    except Exception as exc:
        # No object has been written. Keep failure handling durable if the
        # database/inventory operation itself was interrupted.
        try:
            schedule_source_blob_cleanup(db, blob_key, "STORAGE_QUOTA_CHECK_FAILED")
            process_source_blob_cleanup(db, blob_store, limit=1)
        except Exception:
            db.rollback()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "STORAGE_QUOTA_UNAVAILABLE",
                "message": "Current managed storage usage could not be verified. The upload was stopped safely; retry after storage health is restored.",
            },
        ) from exc

    # The quota singleton lock serializes active source-PDF writes across server workers.
    # Recheck the idempotency key while holding that lock so simultaneous retries
    # cannot both stage a new encrypted object.
    if canonical_upload_request_key is not None:
        duplicate = db.scalar(
            select(Document)
            .where(Document.upload_request_key == canonical_upload_request_key)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        if duplicate is not None:
            db.delete(cleanup_intent)
            db.commit()
            if duplicate.upload_request_fingerprint != request_fingerprint:
                _raise_owner_upload_key_conflict()
            db.refresh(duplicate)
            return _owner_document_upload_response(duplicate)

    try:
        blob_store.put_encrypted_blob(blob_key, envelope.ciphertext)
        record_managed_storage_write(quota_lock, len(envelope.ciphertext))
    except Exception as exc:
        try:
            schedule_source_blob_cleanup(db, blob_key, "OBJECT_UPLOAD_FAILED")
            process_source_blob_cleanup(db, blob_store, limit=1)
        except Exception:
            db.rollback()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "STORAGE_UPLOAD_FAILED",
                "message": "The encrypted PDF could not be stored. Any incomplete object has been queued for exact-key cleanup.",
            },
        ) from exc

    doc = Document(
        id=document_id,
        folder_id=folder_id,
        title=title.strip(),
        recipient_label=normalized_recipient_label,
        owner_note=owner_note.strip(),
        blob_key=blob_key,
        wrapped_dek_b64=envelope.wrapped_dek_b64,
        dek_nonce_b64=envelope.dek_nonce_b64,
        pdf_nonce_b64=envelope.pdf_nonce_b64,
        file_size_bytes=len(raw_bytes),
        page_count=page_count,
        plaintext_sha256=envelope.plaintext_sha256,
        upload_request_key=canonical_upload_request_key,
        upload_request_fingerprint=request_fingerprint,
        is_enabled=True,
    )
    db.add(doc)
    if folder is not None:
        folder.updated_at = datetime.now(timezone.utc)

    # The Document row and removal of its cleanup intent are atomic. If the
    # commit fails, rollback restores the previously committed intent.
    db.delete(cleanup_intent)
    try:
        db.commit()
    except Exception as exc:
        db.rollback()
        # A database connection can lose the commit acknowledgement after the
        # server has durably committed. Read the generated ID back before
        # scheduling object deletion or asking the Owner to repeat the upload.
        try:
            committed_doc = db.scalar(select(Document).where(Document.id == document_id))
            if committed_doc is not None:
                db.refresh(committed_doc)
                return _owner_document_upload_response(committed_doc)
        except Exception:
            db.rollback()
        # A concurrent request with the same key may have committed first while
        # this request was storing its own encrypted object. Preserve the winner
        # and queue exact-key cleanup of this request's unreferenced object.
        duplicate_doc = None
        if canonical_upload_request_key is not None:
            try:
                duplicate_doc = db.scalar(
                    select(Document).where(Document.upload_request_key == canonical_upload_request_key)
                )
            except Exception:
                db.rollback()
        if duplicate_doc is not None:
            try:
                schedule_source_blob_cleanup(db, blob_key, "DUPLICATE_UPLOAD_REQUEST")
                process_source_blob_cleanup(db, blob_store, limit=1)
            except Exception:
                db.rollback()
            if duplicate_doc.upload_request_fingerprint != request_fingerprint:
                _raise_owner_upload_key_conflict()
            db.refresh(duplicate_doc)
            return _owner_document_upload_response(duplicate_doc)
        try:
            schedule_source_blob_cleanup(db, blob_key, "DOCUMENT_COMMIT_FAILED")
            process_source_blob_cleanup(db, blob_store, limit=1)
        except Exception:
            db.rollback()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "DOCUMENT_RECORD_SAVE_FAILED",
                "message": "The PDF object was stored but its document record could not be confirmed. A safe cleanup retry has been recorded; retry the upload.",
            },
        ) from exc

    db.refresh(doc)
    return _owner_document_upload_response(doc)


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
        latest_code = db.scalar(
            select(ActivationCode)
            .where(ActivationCode.document_id == doc.id)
            .order_by(ActivationCode.created_at.desc())
        )
        devices = db.scalars(
            select(DeviceBinding)
            .where(DeviceBinding.document_id == doc.id)
            .order_by(DeviceBinding.created_at.desc())
        ).all()
        items.append(
            OwnerDocumentItem(
                document_id=doc.id,
                title=doc.title,
                recipient_label=doc.recipient_label,
                folder_id=doc.folder_id,
                folder_name=doc.folder.name if doc.folder else None,
                owner_note=doc.owner_note,
                file_size_bytes=doc.file_size_bytes,
                page_count=doc.page_count,
                is_enabled=doc.is_enabled,
                created_at=ensure_utc(doc.created_at),
                latest_activation=(
                    ActivationStatusSummary(
                        activation_ref=latest_code.activation_ref,
                        is_consumed=latest_code.is_consumed,
                        is_invalidated=latest_code.is_invalidated,
                        consumed_at=ensure_utc(latest_code.consumed_at) if latest_code.consumed_at else None,
                        expires_at=ensure_utc(latest_code.expires_at),
                    )
                    if latest_code
                    else None
                ),
                bound_devices=[
                    DeviceSummary(
                        device_id=d.id,
                        activation_ref=d.activation_ref,
                        key_fingerprint=d.key_fingerprint,
                        key_algorithm=d.key_algorithm,
                        key_security_level=d.key_security_level,  # type: ignore[arg-type]
                        device_label=d.device_label,
                        is_revoked=d.is_revoked,
                        is_document_banned=(doc.is_recipient_banned or d.is_document_banned),
                        is_global_device_banned=db.scalar(
                            select(GlobalDeviceBan.id).where(
                                or_(
                                    GlobalDeviceBan.key_fingerprint.in_(device_key_fingerprint_aliases(d.public_key_spki_b64)),
                                    GlobalDeviceBan.installation_identity_hash == d.installation_identity_hash,
                                ) if d.installation_identity_hash else GlobalDeviceBan.key_fingerprint.in_(device_key_fingerprint_aliases(d.public_key_spki_b64)),
                                GlobalDeviceBan.unbanned_at.is_(None),
                            ).limit(1)
                        ) is not None,
                        revoked_at=ensure_utc(d.revoked_at) if d.revoked_at else None,
                        last_seen_at=ensure_utc(d.last_seen_at) if d.last_seen_at else None,
                        created_at=ensure_utc(d.created_at),
                    )
                    for d in devices
                ],
            )
        )
    return items


@app.post(
    "/api/v1/owner/documents/{document_id}/activation-code",
    response_model=GenerateActivationCodeResponse,
)
@limiter.limit("30/hour")
def generate_document_activation_code(
    request: Request,
    document_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    doc = db.scalar(
        select(Document)
        .where(Document.id == document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if doc is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    if doc.is_recipient_banned:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_GRANT_BANNED", "message": "This document's recipient grant is banned. Explicitly unban it before issuing a new code."},
        )
    if not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Enable this document before issuing an activation code."},
        )

    recovery_fingerprint = document_recovery_fingerprint_or_raise(db, doc)

    active_device_id = db.scalar(
        select(DeviceBinding.id).where(
            DeviceBinding.document_id == document_id,
            DeviceBinding.is_revoked.is_(False),
        ).limit(1)
    )
    if active_device_id is not None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "DOCUMENT_ALREADY_BOUND",
                "message": "This document already has an active device. Revoke that device before issuing a replacement activation code.",
            },
        )

    superseded_codes = db.scalars(
        select(ActivationCode).where(
            ActivationCode.document_id == document_id,
            ActivationCode.is_consumed.is_(False),
            ActivationCode.is_invalidated.is_(False),
        )
    ).all()
    for superseded_code in superseded_codes:
        superseded_code.is_invalidated = True
        db.add(SecurityAuditEvent(
            event_type="ACTIVATION_CODE_INVALIDATED",
            subject_type="activation_code",
            subject_id=superseded_code.id,
            reason="A newer Owner-issued activation code superseded this unused code.",
            owner_session_id=owner.session.id,
            created_at=datetime.now(timezone.utc),
        ))

    plaintext_code = generate_activation_code()
    code_hash = hash_activation_code(plaintext_code, settings.activation_pepper_bytes)
    activation_ref = generate_activation_ref()
    # Product invariant: activation codes expire exactly 24 hours after issuance.
    # Do not allow deployment environment overrides to extend this security window.
    expires_at = datetime.now(timezone.utc) + timedelta(hours=24)

    entry = ActivationCode(
        document_id=document_id,
        code_hash=code_hash,
        activation_ref=activation_ref,
        required_key_fingerprint=recovery_fingerprint,
        expires_at=expires_at,
    )
    db.add(entry)
    db.flush()
    db.add(SecurityAuditEvent(
        event_type="ACTIVATION_CODE_ISSUED",
        subject_type="activation_code",
        subject_id=entry.id,
        reason="Owner issued a single-use 24-hour activation code.",
        owner_session_id=owner.session.id,
        created_at=datetime.now(timezone.utc),
    ))
    db.commit()

    return GenerateActivationCodeResponse(
        document_id=document_id,
        activation_ref=activation_ref,
        activation_code=plaintext_code,
        expires_at=expires_at,
    )


@app.patch(
    "/api/v1/owner/documents/{document_id}",
    response_model=OwnerDocumentUploadResponse,
)
@limiter.limit("60/minute")
def update_document_access(
    request: Request,
    document_id: str,
    body: UpdateDocumentAccessRequest,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    doc = db.scalar(
        select(Document)
        .where(Document.id == document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if doc is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    changed = doc.is_enabled != body.is_enabled
    doc.is_enabled = body.is_enabled
    if changed:
        now = datetime.now(timezone.utc)
        db.add(SecurityAuditEvent(
            event_type="DOCUMENT_ACCESS_ENABLED" if body.is_enabled else "DOCUMENT_ACCESS_DISABLED",
            subject_type="document",
            subject_id=doc.id,
            reason="Owner changed the document access policy.",
            owner_session_id=owner.session.id,
            created_at=now,
        ))
        if not body.is_enabled:
            jobs = db.scalars(
                select(DocumentPreparation)
                .where(
                    DocumentPreparation.document_id == doc.id,
                    DocumentPreparation.status.in_(["pending", "processing"]),
                )
                .order_by(DocumentPreparation.device_id)
                .with_for_update()
                .execution_options(populate_existing=True)
            ).all()
            for job in jobs:
                job.status = "cancelled"
                job.worker_token = None
                job.last_error = "The Owner disabled this document."
                job.updated_at = now
        all_devices = db.scalars(
            select(DeviceBinding)
            .where(DeviceBinding.document_id == doc.id)
            .order_by(DeviceBinding.id)
            .with_for_update()
            .execution_options(populate_existing=True)
        ).all()
        if not body.is_enabled:
            for device in all_devices:
                _cancel_pending_renewals_for_device(
                    db,
                    device,
                    doc,
                    owner,
                    now,
                    event_type="RENEWAL_CANCELLED_BY_DOCUMENT_DISABLE",
                    reason="The Owner disabled the document while renewal approval was pending.",
                )
        active_devices = [device for device in all_devices if not device.is_revoked]
        for device in active_devices:
            db.add(
                VaultNotification(
                    device_id=device.id,
                    audience="recipient",
                    notification_type="DOCUMENT_ENABLED" if body.is_enabled else "DOCUMENT_DISABLED",
                    title="Document access enabled" if body.is_enabled else "Document access disabled",
                    body=(
                        f"The Owner enabled access to {doc.title}."
                        if body.is_enabled
                        else f"The Owner disabled access to {doc.title}. Contact the Owner if you need help."
                    ),
                    related_id=doc.id,
                    created_at=now,
                )
            )
    db.commit()
    db.refresh(doc)
    return OwnerDocumentUploadResponse(
        document_id=doc.id,
        title=doc.title,
        recipient_label=doc.recipient_label,
        folder_id=doc.folder_id,
        folder_name=doc.folder.name if doc.folder else None,
        file_size_bytes=doc.file_size_bytes,
        page_count=doc.page_count,
        is_enabled=doc.is_enabled,
        created_at=ensure_utc(doc.created_at),
    )


@app.post(
    "/api/v1/owner/devices/{device_id}/revoke",
    response_model=DeviceSummary,
)
@limiter.limit("60/minute")
def revoke_device(
    request: Request,
    device_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    initial_document_id = db.scalar(
        select(DeviceBinding.document_id).where(DeviceBinding.id == device_id)
    )
    if initial_document_id is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device not found."},
        )
    # Renewal decisions, global bans and preparation workers all acquire
    # Document before DeviceBinding. Preserve that order before touching
    # pending renewal rows so revoke and approve cannot deadlock.
    document = db.scalar(
        select(Document)
        .where(Document.id == initial_document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if document is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."},
        )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if device is None or device.document_id != document.id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device not found."},
        )
    # Serialize first-time revocation and later cleanup retries for this binding.
    now = datetime.now(timezone.utc)
    newly_revoked = not device.is_revoked
    if newly_revoked:
        device.is_revoked = True
        device.revoked_at = now
        db.add(SecurityAuditEvent(
            event_type="DEVICE_GRANT_REVOKED",
            subject_type="device",
            subject_id=device.id,
            key_fingerprint=device.key_fingerprint,
            reason="Owner revoked this document-device grant.",
            owner_session_id=owner.session.id,
            created_at=now,
        ))
        prep = db.scalar(
            select(DocumentPreparation).where(
                DocumentPreparation.device_id == device.id
            )
        )
        if prep is not None:
            prep.status = "cancelled"
            prep.worker_token = None
            prep.last_error = "The Owner revoked this device."
            prep.updated_at = now
        db.add(
            VaultNotification(
                device_id=device.id,
                audience="recipient",
                notification_type="DEVICE_REVOKED",
                title="Device access revoked",
                body=(
                    f"The Owner revoked this device's access to {document.title}."
                    if document is not None
                    else "The Owner revoked this device's protected document access."
                ),
                related_id=device.document_id,
                created_at=now,
            )
        )

    _cancel_pending_renewals_for_device(
        db,
        device,
        document,
        owner,
        now,
        event_type="RENEWAL_CANCELLED_BY_DEVICE_REVOCATION",
        reason="The Owner revoked the device grant while renewal approval was pending.",
    )

    # Keep each PreparedPage row until its encrypted object is actually deleted.
    # The same endpoint can then safely retry storage cleanup on an already-revoked device.
    prepared_pages = db.scalars(
        select(PreparedPage).where(PreparedPage.device_id == device.id)
    ).all()
    orphaned_pages = db.scalars(
        select(PreparedPageCleanup).where(PreparedPageCleanup.device_id == device.id)
    ).all()
    try:
        blob_store = get_blob_store(settings)
    except Exception:
        blob_store = None

    cleanup_failures = 0
    attempted_prepared_cleanup = False
    for prepared in prepared_pages:
        if blob_store is None:
            cleanup_failures += 1
            continue
        attempted_prepared_cleanup = True
        try:
            blob_store.delete_encrypted_blob(prepared.blob_key)
        except Exception:
            cleanup_failures += 1
        else:
            db.delete(prepared)

    # Also purge page objects from stale workers whose PreparedPage insert was fenced.
    for orphan in orphaned_pages:
        if blob_store is None:
            cleanup_failures += 1
            continue
        attempted_prepared_cleanup = True
        try:
            blob_store.delete_encrypted_blob(orphan.blob_key)
        except Exception:
            cleanup_failures += 1
        else:
            db.delete(orphan)

    if attempted_prepared_cleanup:
        invalidate_storage_inventory(db)

    prep = db.scalar(
        select(DocumentPreparation).where(
            DocumentPreparation.device_id == device.id
        )
    )
    if prep is not None:
        prep.status = "cancelled"
        prep.worker_token = None
        prep.last_error = (
            f"Access remains revoked. {cleanup_failures} encrypted prepared page object(s) "
            "still require storage cleanup."
            if cleanup_failures
            else "The Owner revoked this device."
        )
        prep.updated_at = now

    db.commit()
    db.refresh(device)
    if cleanup_failures:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail={
                "code": "PREPARED_PAGE_CLEANUP_PENDING",
                "message": (
                    f"Device access is revoked, but {cleanup_failures} encrypted prepared page "
                    "object(s) could not be deleted. Retry secure cleanup from Owner Devices."
                ),
            },
        )

    return DeviceSummary(
        device_id=device.id,
        activation_ref=device.activation_ref,
        key_fingerprint=device.key_fingerprint,
        key_algorithm=device.key_algorithm,
        key_security_level=device.key_security_level,  # type: ignore[arg-type]
        device_label=device.device_label,
        is_revoked=device.is_revoked,
        is_document_banned=device.is_document_banned,
        is_global_device_banned=db.scalar(
            select(GlobalDeviceBan.id).where(
                or_(
                    GlobalDeviceBan.key_fingerprint.in_(device_key_fingerprint_aliases(device.public_key_spki_b64)),
                    GlobalDeviceBan.installation_identity_hash == device.installation_identity_hash,
                ) if device.installation_identity_hash else GlobalDeviceBan.key_fingerprint.in_(device_key_fingerprint_aliases(device.public_key_spki_b64)),
                GlobalDeviceBan.unbanned_at.is_(None),
            ).limit(1)
        ) is not None,
        revoked_at=ensure_utc(device.revoked_at) if device.revoked_at else None,
        last_seen_at=ensure_utc(device.last_seen_at) if device.last_seen_at else None,
        created_at=ensure_utc(device.created_at),
    )


@app.post("/api/v1/owner/devices/{device_id}/document-ban", response_model=OwnerActionResponse)
@limiter.limit("30/hour")
def owner_ban_document_grant(
    request: Request,
    device_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    initial_document_id = db.scalar(
        select(DeviceBinding.document_id).where(DeviceBinding.id == device_id)
    )
    if initial_document_id is None:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})
    # Keep Document -> DeviceBinding ordering consistent with global bans,
    # preparation workers and token renewal.
    document = db.scalar(
        select(Document)
        .where(Document.id == initial_document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if document is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    document_devices = db.scalars(
        select(DeviceBinding)
        .where(DeviceBinding.document_id == document.id)
        .order_by(DeviceBinding.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    ).all()
    device = next((binding for binding in document_devices if binding.id == device_id), None)
    if device is None:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})

    now = datetime.now(timezone.utc)
    document.is_recipient_banned = True
    document.recipient_banned_at = document.recipient_banned_at or now
    document.recipient_ban_reason = document.recipient_ban_reason or "Owner security policy"
    for binding in document_devices:
        binding.is_document_banned = True
        binding.document_banned_at = binding.document_banned_at or now
        binding.document_ban_reason = document.recipient_ban_reason
        preparation = db.scalar(
            select(DocumentPreparation)
            .where(DocumentPreparation.device_id == binding.id)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        if preparation is not None and preparation.status in {"pending", "processing"}:
            preparation.status = "cancelled"
            preparation.worker_token = None
            preparation.last_error = "The Owner banned this document."
            preparation.updated_at = now
        _cancel_pending_renewals_for_device(
            db,
            binding,
            document,
            owner,
            now,
            event_type="RENEWAL_CANCELLED_BY_DOCUMENT_BAN",
            reason="The Owner banned the document while renewal approval was pending.",
        )
    db.add(SecurityAuditEvent(
        event_type="DOCUMENT_GRANT_BANNED",
        subject_type="document",
        subject_id=document.id,
        key_fingerprint=device.key_fingerprint,
        reason=document.recipient_ban_reason,
        owner_session_id=owner.session.id,
        created_at=now,
    ))
    db.commit()
    return OwnerActionResponse(status="document_grant_banned", affected_records=1)


@app.post("/api/v1/owner/devices/{device_id}/document-unban", response_model=OwnerActionResponse)
@limiter.limit("30/hour")
def owner_unban_document_grant(
    request: Request,
    device_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    initial_document_id = db.scalar(
        select(DeviceBinding.document_id).where(DeviceBinding.id == device_id)
    )
    if initial_document_id is None:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})
    # Keep Document -> DeviceBinding ordering consistent with global bans,
    # preparation workers and token renewal.
    document = db.scalar(
        select(Document)
        .where(Document.id == initial_document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if document is None:
        raise HTTPException(status_code=404, detail={"code": "DOCUMENT_NOT_FOUND", "message": "Document not found."})
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if device is None or device.document_id != document.id:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})
    if document.is_recipient_banned:
        now = datetime.now(timezone.utc)
        db.add(SecurityAuditEvent(
            event_type="DOCUMENT_GRANT_UNBANNED",
            subject_type="document",
            subject_id=document.id,
            key_fingerprint=device.key_fingerprint,
            reason="Owner security policy recovery",
            owner_session_id=owner.session.id,
            created_at=now,
        ))
    document.is_recipient_banned = False
    document.recipient_banned_at = None
    document.recipient_ban_reason = None
    bindings = db.scalars(select(DeviceBinding).where(DeviceBinding.document_id == document.id)).all()
    for binding in bindings:
        binding.is_document_banned = False
        binding.document_banned_at = None
        binding.document_ban_reason = None
    db.commit()
    return OwnerActionResponse(status="document_grant_unbanned", affected_records=1)


@app.post("/api/v1/owner/devices/{device_id}/global-ban", response_model=OwnerActionResponse)
@limiter.limit("10/hour")
def owner_ban_device_globally(
    request: Request,
    device_id: str,
    body: GlobalDeviceBanRequest | None = None,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    initial_device = db.get(DeviceBinding, device_id)
    if initial_device is None:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})
    fingerprint = initial_device.key_fingerprint.strip().upper()
    try:
        lock_fingerprint = canonical_device_fingerprint_for_spki(
            fingerprint, initial_device.public_key_spki_b64
        )
    except (TypeError, ValueError) as exc:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "DEVICE_IDENTITY_INTEGRITY_ERROR", "message": "The stored device fingerprint does not match its signing public key."},
        ) from exc
    supplied_identity = normalize_installation_identity_hash(
        body.installation_identity_hash if body else None
    )
    supplied_key_fingerprint = (body.key_fingerprint or "").strip().upper() if body else ""
    supplied_key_matches = supplied_key_fingerprint in set(
        device_key_fingerprint_aliases(initial_device.public_key_spki_b64)
    )
    installation_identity_hash = (
        initial_device.installation_identity_hash
        or (supplied_identity if supplied_key_matches else None)
    )
    # Backfill legacy bindings only when the Owner app proves the same signing key.
    lock_device_key_policy(db, lock_fingerprint, installation_identity_hash)
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .execution_options(populate_existing=True)
    )
    if device is None:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})
    fingerprint = device.key_fingerprint.strip().upper()
    if device.public_key_spki_b64 != initial_device.public_key_spki_b64:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "DEVICE_IDENTITY_CHANGED", "message": "The device signing identity changed while the Owner ban was being applied."},
        )
    if device.installation_identity_hash is not None:
        if installation_identity_hash is not None and device.installation_identity_hash != installation_identity_hash:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "DEVICE_INSTALLATION_IDENTITY_CHANGED", "message": "The installation identity changed while the Owner ban was being applied."},
            )
        installation_identity_hash = device.installation_identity_hash
    if installation_identity_hash:
        if device.installation_identity_hash is not None and device.installation_identity_hash != installation_identity_hash:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "DEVICE_INSTALLATION_IDENTITY_MISMATCH", "message": "The device binding already belongs to a different Android installation identity."},
            )
        device.installation_identity_hash = installation_identity_hash
    identity_fingerprints = set(device_key_fingerprint_aliases(device.public_key_spki_b64))
    if fingerprint not in identity_fingerprints:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "DEVICE_IDENTITY_INTEGRITY_ERROR", "message": "The stored device fingerprint does not match its signing public key."},
        )
    ban_filters = [GlobalDeviceBan.key_fingerprint.in_(identity_fingerprints)]
    if installation_identity_hash:
        ban_filters.append(GlobalDeviceBan.installation_identity_hash == installation_identity_hash)
    matching_bans = db.scalars(
        select(GlobalDeviceBan)
        .where(or_(*ban_filters))
        .with_for_update()
        .execution_options(populate_existing=True)
    ).all()
    now = datetime.now(timezone.utc)
    if not matching_bans:
        ban = GlobalDeviceBan(
            key_fingerprint=fingerprint,
            installation_identity_hash=installation_identity_hash,
            reason="Owner security policy",
            banned_at=now,
            banned_by_owner_session_id=owner.session.id,
        )
        db.add(ban)
    else:
        ban = matching_bans[0]
        for existing_ban in matching_bans:
            existing_ban.reason = "Owner security policy"
            if existing_ban.installation_identity_hash is None:
                existing_ban.installation_identity_hash = installation_identity_hash
            existing_ban.banned_at = now
            existing_ban.unbanned_at = None
            existing_ban.banned_by_owner_session_id = owner.session.id

    # A global device ban revokes every credential bound to this key, not merely
    # the binding used to open this Owner action. Unbanning the fingerprint must
    # never resurrect old grants or their previously issued access tokens.
    target_public_key = base64.b64decode(device.public_key_spki_b64, validate=True)
    matching_candidates = db.scalars(
        select(DeviceBinding)
        .where(DeviceBinding.key_fingerprint.in_(identity_fingerprints))
        .order_by(DeviceBinding.document_id, DeviceBinding.id)
    ).all()
    matching_devices = []
    for candidate in matching_candidates:
        if installation_identity_hash:
            if candidate.installation_identity_hash is None:
                candidate.installation_identity_hash = installation_identity_hash
            elif candidate.installation_identity_hash != installation_identity_hash:
                raise HTTPException(
                    status_code=status.HTTP_409_CONFLICT,
                    detail={"code": "DEVICE_INSTALLATION_IDENTITY_MISMATCH", "message": "A binding for this signing key belongs to a different Android installation identity."},
                )
        try:
            candidate_public_key = base64.b64decode(candidate.public_key_spki_b64, validate=True)
        except (TypeError, ValueError):
            continue
        if hmac.compare_digest(candidate_public_key, target_public_key):
            matching_devices.append(candidate)
    affected_document_ids = sorted({binding.document_id for binding in matching_devices})
    revoked_count = 0
    for affected_document_id in affected_document_ids:
        # The document row serializes activation-code issuance/redemption. Re-read
        # every binding only after acquiring it: a different key may have won an
        # activation race while this global ban was waiting for the document.
        document = db.scalar(
            select(Document)
            .where(Document.id == affected_document_id)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        if document is None:
            continue
        document_devices = db.scalars(
            select(DeviceBinding)
            .where(DeviceBinding.document_id == affected_document_id)
            .order_by(DeviceBinding.id)
            .with_for_update()
            .execution_options(populate_existing=True)
        ).all()
        matching_key_bindings = [
            bound for bound in document_devices
            if any(bound.id == candidate.id for candidate in matching_devices)
        ]
        existing_recovery_fingerprint = (
            (document.global_ban_recovery_fingerprint or "").strip().upper() or None
        )
        has_live_key_binding = any(not bound.is_revoked for bound in matching_key_bindings)
        has_pending_key_recovery = any(
            bound.is_global_ban_recovery_pending for bound in matching_key_bindings
        )
        # Historical revoked grants that have since been replaced by another
        # device must not be relocked to the old identity. Keep an existing
        # different recovery lock intact; never overwrite it with this ban.
        recovery_lock_belongs_to_other_key = (
            existing_recovery_fingerprint is not None
            and existing_recovery_fingerprint not in identity_fingerprints
        )
        should_recover_this_key = (
            existing_recovery_fingerprint in identity_fingerprints
            or has_live_key_binding
            or has_pending_key_recovery
        )
        if not should_recover_this_key:
            continue
        if not recovery_lock_belongs_to_other_key:
            document.global_ban_recovery_fingerprint = fingerprint
        # If a different recovery identity already owns the document lock, revoke
        # only this banned key's own records and preserve the other recovery lock.
        # Otherwise also revoke any anomalous active binding as a fail-closed rule.
        affected_bindings = (
            matching_key_bindings
            if recovery_lock_belongs_to_other_key
            else [
                bound for bound in document_devices
                if any(bound.id == candidate.id for candidate in matching_devices) or not bound.is_revoked
            ]
        )
        affected_device_ids = [bound.id for bound in affected_bindings]
        for bound_device in affected_bindings:
            is_banned_identity = any(bound_device.id == candidate.id for candidate in matching_devices)
            if is_banned_identity:
                bound_device.is_global_ban_recovery_pending = False
                bound_device.global_ban_recovery_confirmed_at = None
            if not bound_device.is_revoked:
                bound_device.is_revoked = True
                bound_device.revoked_at = now
                bound_device.access_expires_at = now
                revoked_count += 1
                db.add(VaultNotification(
                    device_id=bound_device.id,
                    audience="recipient",
                    notification_type="DEVICE_REVOKED",
                    title="Device blocked" if is_banned_identity else "Document grant revoked",
                    body=(
                        f"The Owner blocked this device's access to {document.title}."
                        if is_banned_identity
                        else f"Access to {document.title} was revoked while its original device identity is being recovered."
                    ),
                    related_id=affected_document_id,
                    created_at=now,
                ))
            preparation = db.scalar(
                select(DocumentPreparation)
                .where(DocumentPreparation.device_id == bound_device.id)
                .with_for_update()
            )
            if preparation is not None and preparation.status in {"pending", "processing"}:
                preparation.status = "cancelled"
                preparation.worker_token = None
                preparation.last_error = "The Owner globally banned the document's original device identity."
                preparation.updated_at = now

            # A renewal queued before the ban must not remain approvable after
            # the grant is globally revoked or document recovery is required.
            _cancel_pending_renewals_for_device(
                db,
                bound_device,
                document,
                owner,
                now,
                event_type="RENEWAL_CANCELLED_BY_GLOBAL_DEVICE_BAN",
                reason="A global device ban revoked the grant before the pending renewal could be approved.",
            )

        if affected_device_ids:
            db.execute(
                update(AuthChallenge)
                .where(AuthChallenge.device_id.in_(affected_device_ids), AuthChallenge.is_used.is_(False))
                .values(is_used=True)
            )
        db.execute(
            update(ActivationCode)
            .where(
                ActivationCode.document_id == affected_document_id,
                ActivationCode.is_consumed.is_(False),
                ActivationCode.is_invalidated.is_(False),
            )
            .values(is_invalidated=True)
        )
        # Record any different-key grant that was revoked only to preserve the
        # document's original-key recovery lock; this is not a global ban for it.
        for bound_device in affected_bindings:
            if not any(bound_device.id == candidate.id for candidate in matching_devices) and bound_device.is_revoked:
                db.add(SecurityAuditEvent(
                    event_type="DOCUMENT_GRANT_REVOKED_DURING_GLOBAL_BAN",
                    subject_type="device_binding",
                    subject_id=bound_device.id,
                    key_fingerprint=bound_device.key_fingerprint,
                    reason="Active grant revoked because the document is locked to its original device identity for recovery.",
                    owner_session_id=owner.session.id,
                    created_at=now,
                ))

    db.add(SecurityAuditEvent(
        event_type="GLOBAL_DEVICE_BANNED",
        subject_type="device_key",
        subject_id=device.id,
        key_fingerprint=fingerprint,
        reason=ban.reason,
        owner_session_id=owner.session.id,
        created_at=now,
    ))
    db.commit()
    return OwnerActionResponse(status="global_device_banned", affected_records=revoked_count)


@app.post("/api/v1/owner/devices/{device_id}/global-unban", response_model=OwnerActionResponse)
@limiter.limit("10/hour")
def owner_unban_device_globally(
    request: Request,
    device_id: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    initial_device = db.get(DeviceBinding, device_id)
    if initial_device is None:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})
    fingerprint = initial_device.key_fingerprint.strip().upper()
    try:
        lock_fingerprint = canonical_device_fingerprint_for_spki(
            fingerprint, initial_device.public_key_spki_b64
        )
    except (TypeError, ValueError) as exc:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "DEVICE_IDENTITY_INTEGRITY_ERROR", "message": "The stored device fingerprint does not match its signing public key."},
        ) from exc
    initial_ban_hint = db.scalar(
        select(GlobalDeviceBan)
        .where(GlobalDeviceBan.key_fingerprint.in_(device_key_fingerprint_aliases(initial_device.public_key_spki_b64)))
        .order_by(GlobalDeviceBan.banned_at.desc())
        .limit(1)
    )
    installation_identity_hash = (
        initial_device.installation_identity_hash
        or (initial_ban_hint.installation_identity_hash if initial_ban_hint is not None else None)
    )
    lock_device_key_policy(db, lock_fingerprint, installation_identity_hash)
    # The canonical advisory lock serializes 16- and 64-hex aliases. Do not
    # lock DeviceBinding here: document deletion/preparation use Document ->
    # DeviceBinding ordering, and an unban does not mutate the binding row.
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == device_id)
        .execution_options(populate_existing=True)
    )
    if device is None:
        raise HTTPException(status_code=404, detail={"code": "DEVICE_NOT_FOUND", "message": "Device grant was not found."})
    if device.public_key_spki_b64 != initial_device.public_key_spki_b64:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "DEVICE_IDENTITY_CHANGED", "message": "The device signing identity changed while the Owner unban was being applied."},
        )
    if device.installation_identity_hash is not None:
        if installation_identity_hash is not None and device.installation_identity_hash != installation_identity_hash:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "DEVICE_INSTALLATION_IDENTITY_CHANGED", "message": "The installation identity changed while the Owner unban was being applied."},
            )
        installation_identity_hash = device.installation_identity_hash
    identity_fingerprints = set(device_key_fingerprint_aliases(device.public_key_spki_b64))
    if device.key_fingerprint.strip().upper() not in identity_fingerprints:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "DEVICE_IDENTITY_INTEGRITY_ERROR", "message": "The stored device fingerprint does not match its signing public key."},
        )
    unban_filters = [GlobalDeviceBan.key_fingerprint.in_(identity_fingerprints)]
    if installation_identity_hash:
        unban_filters.append(GlobalDeviceBan.installation_identity_hash == installation_identity_hash)
    bans = db.scalars(
        select(GlobalDeviceBan)
        .where(or_(*unban_filters))
        .with_for_update()
        .execution_options(populate_existing=True)
    ).all()
    active_bans = [ban for ban in bans if ban.unbanned_at is None]
    if active_bans:
        now = datetime.now(timezone.utc)
        for ban in active_bans:
            ban.unbanned_at = now
        db.add(SecurityAuditEvent(
            event_type="GLOBAL_DEVICE_UNBANNED",
            subject_type="device_key",
            subject_id=device.id,
            key_fingerprint=device.key_fingerprint,
            reason="Owner security policy recovery",
            owner_session_id=owner.session.id,
            created_at=now,
        ))
        db.commit()
    return OwnerActionResponse(status="global_device_unbanned", affected_records=1)


@app.get("/api/v1/owner/device-key-bans", response_model=list[GlobalDeviceBanItem])
@limiter.limit("30/minute")
def owner_list_global_device_bans(
    request: Request,
    _owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    bans = db.scalars(
        select(GlobalDeviceBan)
        .where(GlobalDeviceBan.unbanned_at.is_(None))
        .order_by(GlobalDeviceBan.banned_at.desc())
        .limit(200)
    ).all()
    items: list[GlobalDeviceBanItem] = []
    for ban in bans:
        recovery_aliases = (
            (ban.key_fingerprint.strip().upper(), ban.key_fingerprint.strip().upper()[:16])
            if len(ban.key_fingerprint.strip()) == 64
            else (ban.key_fingerprint.strip().upper(),)
        )
        recovery_count = db.scalar(
            select(func.count())
            .select_from(Document)
            .where(Document.global_ban_recovery_fingerprint.in_(recovery_aliases))
        ) or 0
        items.append(GlobalDeviceBanItem(
            key_fingerprint=ban.key_fingerprint,
            reason=ban.reason,
            banned_at=ensure_utc(ban.banned_at),
            recovery_document_count=int(recovery_count),
        ))
    return items


@app.post(
    "/api/v1/owner/device-key-bans/{key_fingerprint}/unban",
    response_model=OwnerActionResponse,
)
@limiter.limit("10/hour")
def owner_unban_global_device_key(
    request: Request,
    key_fingerprint: str,
    owner: AuthorizedOwnerContext = Depends(require_owner_session),
    db: Session = Depends(get_db),
):
    fingerprint = key_fingerprint.strip().upper()
    if len(fingerprint) not in {16, 64} or any(char not in "0123456789ABCDEF" for char in fingerprint):
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail={"code": "INVALID_DEVICE_FINGERPRINT", "message": "A 16- or 64-character hexadecimal device-key fingerprint is required."},
        )
    ban_hint = db.scalar(select(GlobalDeviceBan).where(GlobalDeviceBan.key_fingerprint == fingerprint))
    lock_device_key_policy(
        db,
        fingerprint,
        ban_hint.installation_identity_hash if ban_hint is not None else None,
    )
    unban_filters = [GlobalDeviceBan.key_fingerprint == fingerprint]
    if ban_hint is not None and ban_hint.installation_identity_hash:
        unban_filters.append(GlobalDeviceBan.installation_identity_hash == ban_hint.installation_identity_hash)
    bans = db.scalars(
        select(GlobalDeviceBan)
        .where(or_(*unban_filters))
        .with_for_update()
        .execution_options(populate_existing=True)
    ).all()
    if not bans:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "GLOBAL_DEVICE_BAN_NOT_FOUND", "message": "No global device-ban record exists for this signing-key fingerprint."},
        )
    active_bans = [ban for ban in bans if ban.unbanned_at is None]
    if active_bans:
        now = datetime.now(timezone.utc)
        for ban in active_bans:
            ban.unbanned_at = now
        db.add(SecurityAuditEvent(
            event_type="GLOBAL_DEVICE_UNBANNED",
            subject_type="device_key",
            subject_id=active_bans[0].id,
            key_fingerprint=fingerprint,
            reason="Owner cleared the installation-wide device-key ban from the global-ban inventory.",
            owner_session_id=owner.session.id,
            created_at=now,
        ))
        db.commit()
    return OwnerActionResponse(status="global_device_unbanned", affected_records=len(active_bans))


@app.post(
    "/api/v1/device-policy/status",
    response_model=InstallationPolicyStatusResponse,
)
@limiter.limit("30/minute")
def installation_policy_status(
    request: Request,
    body: InstallationPolicyStatusRequest,
    db: Session = Depends(get_db),
):
    """Return only whether this installation pseudonym has an active global ban."""
    installation_identity_hash = normalize_installation_identity_hash(body.installation_identity_hash)
    banned = db.scalar(
        select(GlobalDeviceBan.id)
        .where(
            GlobalDeviceBan.installation_identity_hash == installation_identity_hash,
            GlobalDeviceBan.unbanned_at.is_(None),
        )
        .limit(1)
    ) is not None
    return InstallationPolicyStatusResponse(is_global_device_banned=banned)


ATTESTATION_CHALLENGE_ISSUANCE_LIMIT = 10
ATTESTATION_CHALLENGE_ISSUANCE_WINDOW_SECONDS = 10 * 60


@app.post("/api/v1/activate/challenge", response_model=ActivationAttestationChallengeResponse)
@limiter.limit("10/minute")
def create_activation_attestation_challenge(
    request: Request,
    body: ActivationAttestationChallengeRequest,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    require_turnstile_or_raise(body.turnstile_token, "activation_challenge", settings)
    if not settings.android_key_attestation_required:
        return ActivationAttestationChallengeResponse(required=False)

    code_hash = hash_activation_code(body.activation_code, settings.activation_pepper_bytes)
    activation_hint = db.scalar(select(ActivationCode).where(ActivationCode.code_hash == code_hash))
    if activation_hint is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail={"code": "INVALID_ACTIVATION_CODE", "message": "Activation code is invalid."})

    supplied_public_key: bytes | None = None
    key_fingerprint: str | None = None
    if body.public_key_spki_b64:
        try:
            _, key_fingerprint = parse_and_validate_ec_p256_public_key(body.public_key_spki_b64)
            # Compare canonical SPKI bytes, not the parsed cryptography key object.
            supplied_public_key = base64.b64decode(body.public_key_spki_b64, validate=True)
            installation_identity_hash = normalize_installation_identity_hash(body.installation_identity_hash)
            lock_device_key_policy(db, key_fingerprint, installation_identity_hash)
            ensure_device_not_banned(db, key_fingerprint, body.public_key_spki_b64, installation_identity_hash)
        except (ValueError, TypeError) as exc:
            raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail={"code": "INVALID_PUBLIC_KEY", "message": str(exc)}) from exc

    # Preserve the activation route's document -> activation-code row-lock order.
    doc = db.scalar(
        select(Document).where(Document.id == activation_hint.document_id)
        .with_for_update().execution_options(populate_existing=True)
    )
    activation = db.scalar(
        select(ActivationCode).where(ActivationCode.code_hash == code_hash)
        .with_for_update().execution_options(populate_existing=True)
    )
    now = datetime.now(timezone.utc)
    if (
        activation is None or doc is None or activation.document_id != doc.id
        or activation.is_invalidated
        or ensure_utc(activation.expires_at) <= now
        or not doc.is_enabled or doc.is_recipient_banned
    ):
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail={"code": "ACTIVATION_NOT_AVAILABLE", "message": "This activation code is no longer available."})

    proof_only = False
    if activation.is_consumed:
        # A consumed activation is recoverable only for the exact device key that
        # the server already committed. A new random challenge makes every retry
        # one-time; captured proofs cannot repeatedly mint fresh access tokens.
        if supplied_public_key is None or key_fingerprint is None:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "ACTIVATION_RECOVERY_PROOF_REQUIRED", "message": "The original Android Keystore public key is required to issue a one-time recovery challenge."},
            )
        device = db.scalar(
            select(DeviceBinding)
            .where(
                DeviceBinding.activation_code_id == activation.id,
            )
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        if device is None or device.document_id != doc.id:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "ACTIVATION_RECOVERY_NOT_FOUND", "message": "No committed activation exists for this device key and activation code."},
            )
        try:
            saved_public_key = base64.b64decode(device.public_key_spki_b64, validate=True)
        except (TypeError, ValueError) as exc:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "ACTIVATION_RECOVERY_IDENTITY_INVALID", "message": "The saved device identity is malformed."},
            ) from exc
        if not hmac.compare_digest(saved_public_key, supplied_public_key):
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail={"code": "ACTIVATION_RECOVERY_IDENTITY_MISMATCH", "message": "The public key does not match the device identity already committed for this activation."},
            )
        if device.key_attestation_status not in {"LEGACY_TRUSTED", "VERIFIED_TEE", "VERIFIED_STRONGBOX"}:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail={"code": "ACTIVATION_RECOVERY_NOT_TRUSTED", "message": "The saved device identity is not eligible for activation recovery."},
            )
        recovery_pending = device.is_global_ban_recovery_pending
        if device.is_document_banned or (device.is_revoked and not recovery_pending):
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail={"code": "ACTIVATION_RECOVERY_BLOCKED", "message": "The device binding is revoked or restricted."},
            )
        if recovery_pending:
            recovery_fingerprint = (doc.global_ban_recovery_fingerprint or "").strip().upper()
            required_fingerprint = (activation.required_key_fingerprint or "").strip().upper()
            identity_fingerprints = set(device_key_fingerprint_aliases(body.public_key_spki_b64))
            if (
                not device.is_revoked
                or device.key_fingerprint.strip().upper() not in identity_fingerprints
                or recovery_fingerprint not in identity_fingerprints
                or required_fingerprint not in identity_fingerprints
            ):
                raise HTTPException(
                    status_code=status.HTTP_409_CONFLICT,
                    detail={"code": "ACTIVATION_RECOVERY_CONFLICT", "message": "The Owner-approved recovery identity no longer matches this binding."},
                )
        proof_only = True
    elif supplied_public_key is not None and key_fingerprint is not None:
        # If this key was enrolled before, preserve its original trust classification
        # and request only a fresh proof-of-possession challenge, never re-attestation.
        identity_fingerprints = device_key_fingerprint_aliases(body.public_key_spki_b64)
        prior_candidates = db.scalars(
            select(DeviceBinding)
            .where(
                or_(
                    DeviceBinding.public_key_spki_b64 == body.public_key_spki_b64,
                    DeviceBinding.key_fingerprint.in_(identity_fingerprints),
                )
            )
            .order_by(DeviceBinding.created_at.asc())
        ).all()
        prior_binding = None
        for candidate in prior_candidates:
            try:
                candidate_spki = base64.b64decode(candidate.public_key_spki_b64, validate=True)
            except (TypeError, ValueError):
                continue
            if hmac.compare_digest(candidate_spki, supplied_public_key):
                prior_binding = candidate
                break
        if prior_binding is not None:
            if prior_binding.key_fingerprint.strip().upper() not in set(identity_fingerprints):
                raise HTTPException(
                    status_code=status.HTTP_409_CONFLICT,
                    detail={"code": "DEVICE_IDENTITY_KEY_MISMATCH", "message": "The stored device fingerprint does not match its original SPKI."},
                )
            try:
                registered_spki = base64.b64decode(prior_binding.public_key_spki_b64, validate=True)
            except (TypeError, ValueError) as exc:
                raise HTTPException(
                    status_code=status.HTTP_409_CONFLICT,
                    detail={"code": "DEVICE_IDENTITY_KEY_INVALID", "message": "The previously registered public key is malformed."},
                ) from exc
            if not hmac.compare_digest(registered_spki, supplied_public_key):
                raise HTTPException(
                    status_code=status.HTTP_403_FORBIDDEN,
                    detail={"code": "DEVICE_IDENTITY_KEY_MISMATCH", "message": "The public key does not match its previously registered identity."},
                )
            if prior_binding.key_attestation_status not in {"LEGACY_TRUSTED", "VERIFIED_TEE", "VERIFIED_STRONGBOX"}:
                raise HTTPException(
                    status_code=status.HTTP_403_FORBIDDEN,
                    detail={"code": "DEVICE_IDENTITY_NOT_TRUSTED", "message": "The previously registered device identity is not eligible for reuse."},
                )
            proof_only = True

    issuance_window_start = now - timedelta(seconds=ATTESTATION_CHALLENGE_ISSUANCE_WINDOW_SECONDS)
    challenge_count, first_challenge_at = db.execute(
        select(
            func.count(DeviceAttestationChallenge.id),
            func.min(DeviceAttestationChallenge.created_at),
        ).where(
            DeviceAttestationChallenge.activation_code_id == activation.id,
            DeviceAttestationChallenge.created_at >= issuance_window_start,
        )
    ).one()
    if int(challenge_count or 0) >= ATTESTATION_CHALLENGE_ISSUANCE_LIMIT:
        retry_after = 60
        if first_challenge_at is not None:
            retry_after = max(
                1,
                int(
                    (
                        ensure_utc(first_challenge_at)
                        + timedelta(seconds=ATTESTATION_CHALLENGE_ISSUANCE_WINDOW_SECONDS)
                        - now
                    ).total_seconds()
                ) + 1,
            )
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail={
                "code": "ATTESTATION_CHALLENGE_RATE_LIMITED",
                "message": "Too many attestation challenges were requested for this activation code. Retry after the supplied interval.",
            },
            headers={"Retry-After": str(retry_after)},
        )

    challenge_bytes = secrets.token_bytes(32)
    # Attestation challenges are always short-lived, including first-key
    # certificate challenges. The activation code has its own independent
    # 24-hour lifetime; it must not extend the attestation challenge lifetime.
    challenge_expiry = min(
        ensure_utc(activation.expires_at),
        now + timedelta(seconds=settings.CHALLENGE_TTL_SECONDS),
    )
    challenge = DeviceAttestationChallenge(
        activation_code_id=activation.id,
        challenge_hash=hashlib.sha256(challenge_bytes).hexdigest(),
        expires_at=challenge_expiry,
        created_at=now,
    )
    db.add(challenge)
    db.commit()
    return ActivationAttestationChallengeResponse(
        required=True,
        proof_only=proof_only,
        challenge_id=challenge.id,
        challenge_b64=base64.b64encode(challenge_bytes).decode("ascii"),
        expires_at=challenge.expires_at,
    )


def _recover_committed_attested_activation(
    *,
    body: ActivateRequest,
    activation_hint: ActivationCode,
    key_fingerprint: str,
    db: Session,
    settings: Settings,
    background_tasks: BackgroundTasks,
) -> ActivateResponse | None:
    """Recover a committed activation only after proof from its original registered key.

    The original one-use server challenge must be signed by the same public key saved
    on the binding. A copied activation code or public key is insufficient.
    """
    if not settings.android_key_attestation_required or not activation_hint.is_consumed:
        return None

    doc = db.scalar(
        select(Document)
        .where(Document.id == activation_hint.document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    activation = db.scalar(
        select(ActivationCode)
        .where(ActivationCode.id == activation_hint.id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if activation is None or not activation.is_consumed:
        db.rollback()
        return None

    device = db.scalar(
        select(DeviceBinding)
        .where(
            DeviceBinding.activation_code_id == activation.id,
        )
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if device is None:
        db.rollback()
        return None

    if doc is None or device.document_id != doc.id or activation.document_id != doc.id:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "ACTIVATION_RECOVERY_CONFLICT", "message": "The saved activation identity no longer matches this document."},
        )
    if activation.is_invalidated or not doc.is_enabled or doc.is_recipient_banned:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "ACTIVATION_RECOVERY_BLOCKED", "message": "The Owner's current document or activation policy blocks recovery."},
        )
    recovery_pending = device.is_global_ban_recovery_pending
    if device.is_document_banned or (device.is_revoked and not recovery_pending):
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "ACTIVATION_RECOVERY_BLOCKED", "message": "This device binding is revoked or restricted."},
        )
    if recovery_pending:
        recovery_fingerprint = (doc.global_ban_recovery_fingerprint or "").strip().upper()
        required_fingerprint = (activation.required_key_fingerprint or "").strip().upper()
        identity_fingerprints = set(device_key_fingerprint_aliases(body.public_key_spki_b64))
        if (
            not device.is_revoked
            or device.key_fingerprint.strip().upper() not in identity_fingerprints
            or not recovery_fingerprint
            or recovery_fingerprint not in identity_fingerprints
            or required_fingerprint not in identity_fingerprints
        ):
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "ACTIVATION_RECOVERY_CONFLICT", "message": "The pending global-ban recovery no longer matches the Owner-approved key identity."},
            )
    if device.key_attestation_status not in {"LEGACY_TRUSTED", "VERIFIED_TEE", "VERIFIED_STRONGBOX"}:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "ACTIVATION_RECOVERY_NOT_TRUSTED", "message": "The original device identity is not eligible for activation recovery."},
        )

    challenge_id = body.attestation_challenge_id
    challenge_b64 = body.attestation_challenge_b64
    proof_signature = body.attestation_proof_signature_b64
    if not challenge_id or not challenge_b64 or not proof_signature:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "ACTIVATION_RECOVERY_CHALLENGE_REQUIRED", "message": "A fresh one-time recovery challenge must be issued and signed by the original device key."},
        )
    challenge = db.scalar(
        select(DeviceAttestationChallenge)
        .where(
            DeviceAttestationChallenge.id == challenge_id,
            DeviceAttestationChallenge.activation_code_id == activation.id,
        )
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    try:
        challenge_bytes = base64.b64decode(challenge_b64, validate=True)
        saved_spki = base64.b64decode(device.public_key_spki_b64, validate=True)
        submitted_spki = base64.b64decode(body.public_key_spki_b64, validate=True)
    except (TypeError, ValueError) as exc:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail={"code": "ACTIVATION_RECOVERY_PROOF_INVALID", "message": "The saved activation proof is malformed."},
        ) from exc
    if (
        challenge is None
        or challenge.is_consumed
        or ensure_utc(challenge.expires_at) <= datetime.now(timezone.utc)
        or ensure_utc(activation.expires_at) <= datetime.now(timezone.utc)
    ):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "ACTIVATION_RECOVERY_CHALLENGE_REQUIRED", "message": "The prior recovery challenge is expired or already used. Request a fresh one-time challenge from this device key."},
        )
    if (
        len(challenge_bytes) != 32
        or not hmac.compare_digest(hashlib.sha256(challenge_bytes).hexdigest(), challenge.challenge_hash)
        or not hmac.compare_digest(saved_spki, submitted_spki)
        or not verify_ecdsa_p256_signature(body.public_key_spki_b64, challenge_bytes, proof_signature)
    ):
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "ACTIVATION_RECOVERY_PROOF_INVALID", "message": "The fresh activation recovery challenge or device-key proof could not be verified."},
        )

    consumed = db.execute(
        update(DeviceAttestationChallenge)
        .where(
            DeviceAttestationChallenge.id == challenge.id,
            DeviceAttestationChallenge.activation_code_id == activation.id,
            DeviceAttestationChallenge.is_consumed.is_(False),
            DeviceAttestationChallenge.expires_at > datetime.now(timezone.utc),
        )
        .values(is_consumed=True)
        .execution_options(synchronize_session=False)
    )
    if consumed.rowcount != 1:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "ACTIVATION_RECOVERY_CHALLENGE_REQUIRED", "message": "The recovery challenge was already used. Request and sign a fresh one-time challenge."},
        )

    now = datetime.now(timezone.utc)
    device.last_seen_at = now
    if recovery_pending:
        # Match the original activation response exactly: a recovery binding remains
        # revoked and receives no token or page-preparation work until the subsequent
        # signed post-save confirmation endpoint succeeds.
        token = ""
        token_expires_at = now
        device.access_expires_at = now
        should_prepare = False
    else:
        token, token_expires_at = issue_access_token(
            device_id=device.id,
            document_id=doc.id,
            activation_ref=device.activation_ref,
            signing_secret=settings.token_signing_secret,
            ttl_seconds=settings.TOKEN_TTL_SECONDS,
            now=now,
        )
        device.access_expires_at = token_expires_at
        prep = db.scalar(
            select(DocumentPreparation)
            .where(DocumentPreparation.device_id == device.id)
            .with_for_update()
            .execution_options(populate_existing=True)
        )
        should_prepare = prep is None
        if should_prepare:
            db.add(DocumentPreparation(
                device_id=device.id,
                document_id=doc.id,
                status="pending",
                total_pages=doc.page_count,
                prepared_pages=0,
                attempt_count=0,
                created_at=now,
                updated_at=now,
            ))
    db.add(SecurityAuditEvent(
        event_type="ACTIVATION_RESPONSE_RECOVERED",
        subject_type="device_binding",
        subject_id=device.id,
        key_fingerprint=key_fingerprint,
        reason=(
            "The original device-key proof recovered a lost global-ban recovery response; "
            "the grant remains revoked pending local save and signed confirmation."
            if recovery_pending else
            "The original registered device key proved possession and recovered a lost activation response."
        ),
        created_at=now,
    ))
    db.commit()
    if should_prepare:
        background_tasks.add_task(prepare_document_pages, device.id, doc.id)

    return ActivateResponse(
        device_id=device.id,
        activation_ref=device.activation_ref,
        key_fingerprint=device.key_fingerprint,
        key_security_level=device.key_security_level,  # type: ignore[arg-type]
        access_token=token,
        token_expires_at=token_expires_at,
        global_ban_recovery_pending=recovery_pending,
        document=DocumentMetaResponse(
            document_id=doc.id,
            title=doc.title,
            recipient_label=doc.recipient_label,
            owner_note=doc.owner_note,
            file_size_bytes=doc.file_size_bytes,
            page_count=doc.page_count,
            activation_ref=device.activation_ref,
            is_enabled=doc.is_enabled,
            folder_id=doc.folder_id,
            folder_name=doc.folder.name if doc.folder else None,
            created_at=ensure_utc(doc.created_at),
            server_epoch_seconds=int(now.timestamp()),
        ),
    )


@app.post("/api/v1/activate", response_model=ActivateResponse)
@limiter.limit("10/minute")
def activate_device(
    request: Request,
    body: ActivateRequest,
    background_tasks: BackgroundTasks,
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
):
    require_turnstile_or_raise(body.turnstile_token, "recipient_activation", settings)
    code_hash = hash_activation_code(body.activation_code, settings.activation_pepper_bytes)
    activation_hint = db.scalar(select(ActivationCode).where(ActivationCode.code_hash == code_hash))
    if activation_hint is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail={"code": "INVALID_ACTIVATION_CODE", "message": "Activation code is invalid."})

    try:
        _, key_fingerprint = parse_and_validate_ec_p256_public_key(body.public_key_spki_b64)
        identity_fingerprints = device_key_fingerprint_aliases(body.public_key_spki_b64)
        installation_identity_hash = normalize_installation_identity_hash(body.installation_identity_hash)
        lock_device_key_policy(db, key_fingerprint, installation_identity_hash)
        ensure_device_not_banned(db, key_fingerprint, body.public_key_spki_b64, installation_identity_hash)
    except ValueError as exc:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail={"code": "INVALID_PUBLIC_KEY", "message": str(exc)}) from exc

    recovered_response = _recover_committed_attested_activation(
        body=body,
        activation_hint=activation_hint,
        key_fingerprint=key_fingerprint,
        db=db,
        settings=settings,
        background_tasks=background_tasks,
    )
    if recovered_response is not None:
        return recovered_response

    prior_candidates = db.scalars(
        select(DeviceBinding)
        .where(
            or_(
                DeviceBinding.public_key_spki_b64 == body.public_key_spki_b64,
                DeviceBinding.key_fingerprint.in_(identity_fingerprints),
            )
        )
        .order_by(DeviceBinding.created_at.asc())
    ).all()
    submitted_public_key = base64.b64decode(body.public_key_spki_b64, validate=True)
    prior_key_binding = None
    for candidate in prior_candidates:
        try:
            candidate_spki = base64.b64decode(candidate.public_key_spki_b64, validate=True)
        except (TypeError, ValueError):
            continue
        if hmac.compare_digest(candidate_spki, submitted_public_key):
            prior_key_binding = candidate
            break
    key_attestation_status = "LEGACY_TRUSTED"
    verified_key_security_level = "UNKNOWN"
    if prior_key_binding is not None:
        if prior_key_binding.key_fingerprint.strip().upper() not in set(identity_fingerprints):
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "DEVICE_IDENTITY_KEY_MISMATCH", "message": "The stored device fingerprint does not match its original SPKI."},
            )
        if installation_identity_hash:
            if (
                prior_key_binding.installation_identity_hash is not None
                and prior_key_binding.installation_identity_hash != installation_identity_hash
            ):
                raise HTTPException(
                    status_code=status.HTTP_403_FORBIDDEN,
                    detail={"code": "DEVICE_INSTALLATION_IDENTITY_MISMATCH", "message": "The signing key is already associated with a different Android installation identity."},
                )
            prior_key_binding.installation_identity_hash = installation_identity_hash
        key_attestation_status = prior_key_binding.key_attestation_status
        if key_attestation_status == "VERIFIED_TEE":
            verified_key_security_level = "TEE"
        elif key_attestation_status == "VERIFIED_STRONGBOX":
            verified_key_security_level = "STRONGBOX"

    if settings.android_key_attestation_required:
        # Every activation in an enforced-attestation deployment proves possession
        # of a fresh activation-scoped challenge, including reuse of an already
        # registered device key. A prior public key alone is not proof of possession.
        if prior_key_binding is None and not settings.android_key_attestation_ready:
            raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail={"code": "ATTESTATION_POLICY_NOT_READY", "message": "New device activation is blocked until the release app identity and signer digest are configured."})
        if (
            not body.attestation_challenge_id
            or not body.attestation_challenge_b64
            or (prior_key_binding is None and not body.attestation_certificate_chain_b64)
            or len(body.attestation_certificate_chain_b64) > 8
            or any(not item or len(item) > 20_000 for item in body.attestation_certificate_chain_b64)
        ):
            code = "DEVICE_ATTESTATION_REQUIRED" if prior_key_binding is None else "DEVICE_KEY_PROOF_REQUIRED"
            message = (
                "This new device must provide a fresh Android Key Attestation chain."
                if prior_key_binding is None else
                "Reusing a registered device identity requires a fresh signed activation challenge."
            )
            raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail={"code": code, "message": message})

        challenge_record = db.scalar(
            select(DeviceAttestationChallenge).where(
                DeviceAttestationChallenge.id == body.attestation_challenge_id,
                DeviceAttestationChallenge.activation_code_id == activation_hint.id,
            ).with_for_update().execution_options(populate_existing=True)
        )
        now_for_challenge = datetime.now(timezone.utc)
        if challenge_record is None or challenge_record.is_consumed or ensure_utc(challenge_record.expires_at) <= now_for_challenge:
            raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail={"code": "ATTESTATION_CHALLENGE_INVALID", "message": "The challenge is missing, expired or already used. Request a new challenge."})
        try:
            challenge_bytes = base64.b64decode(body.attestation_challenge_b64, validate=True)
        except ValueError as exc:
            db.rollback()
            raise HTTPException(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, detail={"code": "ATTESTATION_CHALLENGE_BYTES_INVALID", "message": "The challenge is malformed."}) from exc
        if len(challenge_bytes) != 32 or not hmac.compare_digest(hashlib.sha256(challenge_bytes).hexdigest(), challenge_record.challenge_hash):
            raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail={"code": "ATTESTATION_CHALLENGE_MISMATCH", "message": "The provided challenge does not match the server-issued challenge."})
        if (
            not body.attestation_proof_signature_b64
            or not verify_ecdsa_p256_signature(
                body.public_key_spki_b64,
                challenge_bytes,
                body.attestation_proof_signature_b64,
            )
        ):
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail={"code": "DEVICE_ATTESTATION_PROOF_INVALID", "message": "The registered Android Keystore key did not prove possession of the fresh activation challenge."},
            )

        if prior_key_binding is not None:
            # Keep the originally accepted trust state; do not let a later client
            # upgrade LEGACY_TRUSTED to hardware-attested by sending a new label.
            try:
                saved_public_key = base64.b64decode(prior_key_binding.public_key_spki_b64, validate=True)
                submitted_public_key = base64.b64decode(body.public_key_spki_b64, validate=True)
            except (TypeError, ValueError) as exc:
                raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail={"code": "DEVICE_IDENTITY_KEY_MISMATCH", "message": "The registered device public key is malformed."}) from exc
            if not hmac.compare_digest(saved_public_key, submitted_public_key):
                raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail={"code": "DEVICE_IDENTITY_KEY_MISMATCH", "message": "The submitted public key does not exactly match the previously registered device identity."})
            if key_attestation_status not in {"LEGACY_TRUSTED", "VERIFIED_TEE", "VERIFIED_STRONGBOX"}:
                raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail={"code": "DEVICE_IDENTITY_NOT_TRUSTED", "message": "The previous device identity is not eligible for reuse."})
        else:
            try:
                # Verify first. If Google's revocation service is unavailable,
                # the challenge remains unconsumed so this exact proof can retry.
                key_attestation_status = verify_android_key_attestation(
                    certificate_chain_b64=body.attestation_certificate_chain_b64,
                    challenge_b64=body.attestation_challenge_b64,
                    public_key_spki_b64=body.public_key_spki_b64,
                    settings=settings,
                )
            except AndroidAttestationRejected as exc:
                raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail={"code": "DEVICE_ATTESTATION_REJECTED", "message": "Android Key Attestation verification failed; the device key was not registered."}) from exc
            except AndroidAttestationUnavailable as exc:
                db.rollback()
                raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail={"code": "DEVICE_ATTESTATION_UNAVAILABLE", "message": "The trusted verifier or Google's revocation service is unavailable; activation remains blocked."}) from exc
            verified_key_security_level = "STRONGBOX" if key_attestation_status == "VERIFIED_STRONGBOX" else "TEE"

        # Re-check expiry at the atomic consume point. Verification may take
        # long enough for the short-lived challenge to expire after the initial
        # validation above; never accept it using the stale pre-verification time.
        consumed = db.execute(
            update(DeviceAttestationChallenge).where(
                DeviceAttestationChallenge.id == challenge_record.id,
                DeviceAttestationChallenge.is_consumed.is_(False),
                DeviceAttestationChallenge.expires_at > datetime.now(timezone.utc),
            ).values(is_consumed=True).execution_options(synchronize_session=False)
        )
        if consumed.rowcount != 1:
            db.rollback()
            raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail={"code": "ATTESTATION_CHALLENGE_INVALID", "message": "The challenge has already been consumed. Retry only with the original device-key proof."})
        # Challenge consumption and binding creation commit together below.

    # Preserve the existing document -> activation-code lock order below.
    if activation_hint is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "INVALID_ACTIVATION_CODE", "message": "Activation code is invalid."},
        )
    doc = db.scalar(
        select(Document)
        .where(Document.id == activation_hint.document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    activation = db.scalar(
        select(ActivationCode)
        .where(ActivationCode.code_hash == code_hash)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if activation is None or doc is None or activation.document_id != doc.id:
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
        committed_same_key = db.scalar(
            select(DeviceBinding.id).where(
                DeviceBinding.activation_code_id == activation.id,
            ).limit(1)
        )
        committed_same_key_identity = None
        if committed_same_key is not None:
            committed_binding = db.get(DeviceBinding, committed_same_key)
            if committed_binding is not None:
                try:
                    committed_spki = base64.b64decode(committed_binding.public_key_spki_b64, validate=True)
                except (TypeError, ValueError):
                    committed_spki = b""
                if hmac.compare_digest(committed_spki, submitted_public_key):
                    committed_same_key_identity = committed_binding
        if settings.android_key_attestation_required and committed_same_key_identity is not None:
            # Another concurrent request committed this exact key while this
            # request was waiting on the document/activation lock. The challenge
            # update above is rolled back; the client can now obtain a fresh
            # one-time recovery challenge instead of replaying its old signature.
            db.rollback()
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={"code": "ACTIVATION_RECOVERY_CHALLENGE_REQUIRED", "message": "This device activation committed concurrently. Request and sign a fresh one-time recovery challenge."},
            )
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={"code": "CODE_ALREADY_USED", "message": "Activation code has already been used on a device."},
        )
    now = datetime.now(timezone.utc)
    if ensure_utc(activation.expires_at) <= now:
        expiry_audit_exists = db.scalar(
            select(SecurityAuditEvent.id)
            .where(
                SecurityAuditEvent.event_type == "ACTIVATION_CODE_EXPIRED",
                SecurityAuditEvent.subject_type == "activation_code",
                SecurityAuditEvent.subject_id == activation.id,
            )
            .limit(1)
        )
        if expiry_audit_exists is None:
            db.add(SecurityAuditEvent(
                event_type="ACTIVATION_CODE_EXPIRED",
                subject_type="activation_code",
                subject_id=activation.id,
                reason="Single-use activation code expired before redemption.",
                created_at=now,
            ))
            db.commit()
        raise HTTPException(
            status_code=status.HTTP_410_GONE,
            detail={"code": "CODE_EXPIRED", "message": "Activation code has expired. Request a new code from the owner."},
        )

    if doc is not None and doc.is_recipient_banned:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_GRANT_BANNED", "message": "This document's recipient grant is blocked by the Owner."},
        )
    if doc is None or not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Document access is currently disabled by the owner."},
        )

    document_recovery_fingerprint = (doc.global_ban_recovery_fingerprint or "").strip().upper() or None
    required_fingerprint = (activation.required_key_fingerprint or "").strip().upper() or None
    if document_recovery_fingerprint:
        if (
            required_fingerprint not in set(identity_fingerprints)
            or document_recovery_fingerprint not in set(identity_fingerprints)
        ):
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail={
                    "code": "DEVICE_IDENTITY_MISMATCH",
                    "message": "This recovery code is restricted to the original device signing key. Activation was not consumed.",
                },
            )
        recovery_pending = True
    elif required_fingerprint:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "CODE_SUPERSEDED",
                "message": "This recovery code is no longer valid for the document's current recovery state.",
            },
        )
    else:
        recovery_pending = False

    active_device_id = db.scalar(
        select(DeviceBinding.id).where(
            DeviceBinding.document_id == doc.id,
            DeviceBinding.is_revoked.is_(False),
        ).limit(1)
    )
    if active_device_id is not None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "DOCUMENT_ALREADY_BOUND",
                "message": "This document is already assigned to another active device.",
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

    device = DeviceBinding(
        document_id=doc.id,
        activation_code_id=activation.id,
        activation_ref=activation.activation_ref,
        public_key_spki_b64=body.public_key_spki_b64,
        key_fingerprint=key_fingerprint,
        installation_identity_hash=installation_identity_hash,
        key_algorithm=body.key_algorithm.strip(),
        key_security_level=verified_key_security_level,
        key_attestation_status=key_attestation_status,
        device_label=body.device_label.strip(),
        is_revoked=recovery_pending,
        is_global_ban_recovery_pending=recovery_pending,
        revoked_at=now if recovery_pending else None,
        last_seen_at=now,
    )
    db.add(device)
    # Assign the generated DeviceBinding UUID before it is referenced by the
    # attestation audit row (PostgreSQL enforces subject_id NOT NULL).
    db.flush()
    if prior_key_binding is None and key_attestation_status.startswith("VERIFIED_"):
        db.add(SecurityAuditEvent(
            event_type="DEVICE_KEY_ATTESTATION_VERIFIED",
            subject_type="device_binding",
            subject_id=device.id,
            key_fingerprint=key_fingerprint,
            reason=f"Server verified Android Key Attestation: {key_attestation_status}.",
            created_at=now,
        ))
    elif settings.android_key_attestation_required and prior_key_binding is not None:
        db.add(SecurityAuditEvent(
            event_type="DEVICE_KEY_IDENTITY_REUSED",
            subject_type="device_binding",
            subject_id=device.id,
            key_fingerprint=key_fingerprint,
            reason="Previously registered device key proved possession of a fresh activation-scoped challenge.",
            created_at=now,
        ))
    db.add(SecurityAuditEvent(
        event_type="ACTIVATION_CODE_REDEEMED",
        subject_type="activation_code",
        subject_id=activation.id,
        key_fingerprint=key_fingerprint,
        reason=(
            "Original signing-key recovery code consumed; binding remains revoked pending local encrypted save and signed confirmation."
            if recovery_pending
            else "Activation code atomically consumed for a new device grant."
        ),
        created_at=now,
    ))
    try:
        db.flush()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "DOCUMENT_ALREADY_BOUND",
                "message": "This document was activated on another device first. Ask the owner to revoke it before rebinding.",
            },
        ) from exc

    if recovery_pending:
        _record_access_event(db, "device_recovery_pending", doc, device)
        # A pending binding has no usable token or preparation job. A signed
        # proof-of-possession exchange after the client durably saves this grant
        # is the only transition that activates it.
        token = ""
        token_expires_at = now
        device.access_expires_at = now
    else:
        token, token_expires_at = issue_access_token(
            device_id=device.id,
            document_id=doc.id,
            activation_ref=device.activation_ref,
            signing_secret=settings.token_signing_secret,
            ttl_seconds=settings.TOKEN_TTL_SECONDS,
            now=now,
        )
        device.access_expires_at = token_expires_at
        db.add(
            DocumentPreparation(
                device_id=device.id,
                document_id=doc.id,
                status="pending",
                total_pages=doc.page_count,
                prepared_pages=0,
                attempt_count=0,
                created_at=now,
                updated_at=now,
            )
        )
        _record_access_event(db, "device_activated", doc, device)
    db.commit()
    if not recovery_pending:
        background_tasks.add_task(prepare_document_pages, device.id, doc.id)

    return ActivateResponse(
        device_id=device.id,
        activation_ref=device.activation_ref,
        key_fingerprint=device.key_fingerprint,
        key_security_level=device.key_security_level,  # type: ignore[arg-type]
        access_token=token,
        token_expires_at=token_expires_at,
        global_ban_recovery_pending=recovery_pending,
        document=DocumentMetaResponse(
            document_id=doc.id,
            title=doc.title,
            recipient_label=doc.recipient_label,
            owner_note=doc.owner_note,
            file_size_bytes=doc.file_size_bytes,
            page_count=doc.page_count,
            activation_ref=device.activation_ref,
            is_enabled=doc.is_enabled,
            folder_id=doc.folder_id,
            folder_name=doc.folder.name if doc.folder else None,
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
    initial_identity = db.execute(
        select(DeviceBinding.key_fingerprint, DeviceBinding.document_id)
        .where(DeviceBinding.id == body.device_id)
    ).one_or_none()
    if initial_identity is None or initial_identity.document_id != body.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device binding not found."},
        )
    lock_device_key_policy(db, initial_identity.key_fingerprint, initial_identity.installation_identity_hash)
    # Lock order is document -> binding, matching Owner global-ban processing.
    # This avoids a row-lock cycle with a cross-key activation/recovery on the
    # same document while same-key policy is serialized by the advisory lock.
    doc = db.scalar(
        select(Document)
        .where(Document.id == body.document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == body.device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if device is None or device.document_id != body.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device binding not found."},
        )
    ensure_device_not_banned(db, device.key_fingerprint, device.public_key_spki_b64, device.installation_identity_hash)
    if doc is None or not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Document access is disabled by the owner."},
        )
    activation = db.get(ActivationCode, device.activation_code_id)
    recovery_pending = _is_pending_global_ban_recovery(device, doc, activation)
    if device.is_global_ban_recovery_pending and not recovery_pending:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                "message": "The pending device recovery does not match the server's saved signing-key identity.",
            },
        )
    if device.is_revoked and not recovery_pending:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DEVICE_REVOKED", "message": "Device authorization has been revoked by the owner."},
        )

    ensure_document_grant_not_banned(device, doc)

    now = datetime.now(timezone.utc)
    expires_at = now + timedelta(seconds=settings.CHALLENGE_TTL_SECONDS)
    nonce_b64 = secrets.token_urlsafe(32)
    challenge = AuthChallenge(
        device_id=device.id,
        document_id=doc.id,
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
    initial_identity = db.execute(
        select(DeviceBinding.key_fingerprint, DeviceBinding.document_id)
        .where(DeviceBinding.id == body.device_id)
    ).one_or_none()
    if initial_identity is None or initial_identity.document_id != body.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device binding not found."},
        )
    lock_device_key_policy(db, initial_identity.key_fingerprint, initial_identity.installation_identity_hash)
    # Lock order is document -> binding, matching Owner global-ban processing.
    # This avoids a row-lock cycle with a cross-key activation/recovery on the
    # same document while same-key policy is serialized by the advisory lock.
    doc = db.scalar(
        select(Document)
        .where(Document.id == body.document_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == body.device_id)
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if device is None or device.document_id != body.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Device binding not found."},
        )
    ensure_device_not_banned(db, device.key_fingerprint, device.public_key_spki_b64, device.installation_identity_hash)
    if doc is None or not doc.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Document access is disabled by the owner."},
        )

    activation = db.get(ActivationCode, device.activation_code_id)
    recovery_pending = _is_pending_global_ban_recovery(device, doc, activation)
    recovery_was_confirmed = bool(
        not device.is_revoked
        and device.global_ban_recovery_confirmed_at is not None
        and activation is not None
        and activation.is_consumed
        and not activation.is_invalidated
        and (activation.required_key_fingerprint or "").strip().upper()
        in set(device_key_fingerprint_aliases(device.public_key_spki_b64))
    )
    if device.is_global_ban_recovery_pending and not recovery_pending:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                "message": "The pending device recovery does not match the server's saved signing-key identity.",
            },
        )
    if device.is_revoked and not recovery_pending:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DEVICE_REVOKED", "message": "Device authorization has been revoked by the owner."},
        )
    if doc.global_ban_recovery_fingerprint and not recovery_pending:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "GLOBAL_BAN_RECOVERY_REQUIRED",
                "message": "This document still requires recovery by its original device signing key.",
            },
        )

    ensure_document_grant_not_banned(device, doc)

    challenge = db.get(AuthChallenge, body.nonce_id)
    if challenge is None or challenge.device_id != device.id or challenge.document_id != doc.id:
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

    # The recovery binding was persisted by the client before this signed
    # exchange. Activate it only after the original private key proves possession.
    if recovery_pending:
        fingerprint = device.key_fingerprint.strip().upper()
        recovery_fingerprints = device_key_fingerprint_aliases(device.public_key_spki_b64)
        device.is_revoked = False
        device.revoked_at = None
        device.is_global_ban_recovery_pending = False
        device.global_ban_recovery_confirmed_at = now
        doc.global_ban_recovery_fingerprint = None
        approved_until = now + timedelta(seconds=settings.TOKEN_TTL_SECONDS)
        device.access_expires_at = approved_until
        db.execute(
            update(ActivationCode)
            .where(
                ActivationCode.document_id == doc.id,
                ActivationCode.required_key_fingerprint.in_(recovery_fingerprints),
                ActivationCode.is_consumed.is_(False),
                ActivationCode.is_invalidated.is_(False),
            )
            .values(is_invalidated=True)
        )
        db.add(SecurityAuditEvent(
            event_type="GLOBAL_DEVICE_RECOVERY_CONFIRMED",
            subject_type="device_key",
            subject_id=device.id,
            key_fingerprint=fingerprint,
            reason="The original device signing key completed proof-of-possession after encrypted local binding persistence.",
            created_at=now,
        ))
        db.add(DocumentPreparation(
            device_id=device.id,
            document_id=doc.id,
            status="pending",
            total_pages=doc.page_count,
            prepared_pages=0,
            attempt_count=0,
            created_at=now,
            updated_at=now,
        ))
        recovery_confirmed = True
        start_preparation = True
    else:
        # A prior confirmation may have reached the server immediately before
        # the app stopped. Echo its durable state so the client can atomically
        # finish the encrypted local write and clear its persistent marker.
        if recovery_was_confirmed:
            saved_expiry = ensure_utc(device.access_expires_at) if device.access_expires_at else now
            # Local finalization must not be held hostage by a later renewal
            # approval window. A one-second token simply triggers normal renewal
            # after the persistent recovery marker has been safely cleared.
            approved_until = max(saved_expiry, now + timedelta(seconds=1))
        else:
            approved_until = renewal_access_window_or_raise(
                db=db,
                device=device,
                document=doc,
                now=now,
                ttl_seconds=settings.TOKEN_TTL_SECONDS,
            )
        recovery_confirmed = recovery_was_confirmed
        start_preparation = False

    remaining_ttl = max(1, int(approved_until.timestamp()) - int(now.timestamp()))
    device.last_seen_at = now
    token, token_expires_at = issue_access_token(
        device_id=device.id,
        document_id=doc.id,
        activation_ref=device.activation_ref,
        signing_secret=settings.token_signing_secret,
        ttl_seconds=remaining_ttl,
        now=now,
    )
    if recovery_confirmed:
        _record_access_event(db, "device_recovered", doc, device)
    db.commit()
    if start_preparation:
        background_tasks.add_task(prepare_document_pages, device.id, doc.id)

    return TokenExchangeResponse(
        access_token=token,
        token_expires_at=token_expires_at,
        activation_ref=device.activation_ref,
        global_ban_recovery_confirmed=recovery_confirmed,
        document=DocumentMetaResponse(
            document_id=doc.id,
            title=doc.title,
            recipient_label=doc.recipient_label,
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
    _record_access_event(db, "document_opened", doc, auth.device)
    db.commit()
    return DocumentMetaResponse(
        document_id=doc.id,
        title=doc.title,
        recipient_label=doc.recipient_label,
        owner_note=doc.owner_note,
        file_size_bytes=doc.file_size_bytes,
        page_count=doc.page_count,
        activation_ref=auth.device.activation_ref,
        is_enabled=doc.is_enabled,
        folder_id=doc.folder_id,
        folder_name=doc.folder.name if doc.folder else None,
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
    db: Session = Depends(get_db),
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

    blob_store = get_blob_store(settings)
    prepared_page = db.scalar(
        select(PreparedPage).where(
            PreparedPage.device_id == auth.device.id,
            PreparedPage.document_id == doc.id,
            PreparedPage.page_number == page_number,
        )
    )
    if prepared_page is not None:
        try:
            encrypted_png = blob_store.get_encrypted_blob(prepared_page.blob_key)
            png_bytes = decrypt_prepared_page_png(
                encrypted_page=encrypted_png,
                master_key=settings.master_key_bytes,
                document_id=doc.id,
                device_id=auth.device.id,
                page_number=page_number,
            )
        except FileNotFoundError as exc:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail={"code": "PREPARED_PAGE_MISSING", "message": "A prepared protected page is unavailable. Refresh preparation status and retry."},
            ) from exc
        except ValueError as exc:
            raise HTTPException(
                status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
                detail={"code": "PREPARED_PAGE_INTEGRITY_FAILED", "message": "Prepared page integrity verification failed."},
            ) from exc
    else:
        prep = db.scalar(
            select(DocumentPreparation).where(
                DocumentPreparation.device_id == auth.device.id
            )
        )
        if prep is not None:
            if prep.status == "ready":
                raise HTTPException(
                    status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                    detail={"code": "PREPARED_PAGE_MISSING", "message": "The prepared page cache is incomplete. Retry document preparation."},
                )
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={
                    "code": "DOCUMENT_PREPARING",
                    "message": f"Protected pages are still being prepared ({prep.prepared_pages}/{prep.total_pages}).",
                },
            )
        # Backwards-compatible path for a pre-migration grant that has no preparation record.
        try:
            ciphertext = blob_store.get_encrypted_blob(doc.blob_key)
            plaintext_pdf = bytearray(
                decrypt_pdf_envelope(
                    ciphertext=ciphertext,
                    wrapped_dek_b64=doc.wrapped_dek_b64,
                    dek_nonce_b64=doc.dek_nonce_b64,
                    pdf_nonce_b64=doc.pdf_nonce_b64,
                    master_key=settings.master_key_bytes,
                    document_id=doc.id,
                )
            )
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

        try:
            png_bytes = await render_watermarked_page_png(
                pdf_bytes=plaintext_pdf,
                page_number=page_number,
                recipient_label=doc.recipient_label,
                activation_ref=auth.device.activation_ref,
                settings=settings,
            )
        finally:
            wipe_bytearray(plaintext_pdf)

    return Response(
        content=png_bytes,
        media_type="image/png",
        headers={
            "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
            "Pragma": "no-cache",
            "X-Content-Type-Options": "nosniff",
        },
    )
