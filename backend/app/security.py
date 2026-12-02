from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
import re
import secrets
import uuid

from fastapi import Depends, Header, HTTPException, Request, status
import jwt
from sqlalchemy import delete, func, select
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.config import Settings, get_settings
from app.crypto import (
    build_canonical_request_payload,
    ensure_utc,
    hash_owner_secret,
    hash_session_token,
    verify_access_token,
    verify_ecdsa_p256_signature,
)
from app.database import get_db
from app.chat_models import CapturePolicyState, ChatModerationState, DevicePolicyState
from app.models import (
    DeviceBinding,
    Document,
    OwnerCredential,
    OwnerSession,
    RecipientGrant,
    UsedRequestNonce,
)


_NONCE_RE = re.compile(r"^[A-Za-z0-9_\-]{16,128}$")


@dataclass(frozen=True)
class AuthorizedDeviceContext:
    device: DeviceBinding
    document: Document
    grant: RecipientGrant
    token_claims: dict
    raw_token: str


@dataclass(frozen=True)
class AuthorizedOwnerContext:
    credential: OwnerCredential
    session: OwnerSession


def ensure_device_not_banned(db: Session, key_fingerprint: str) -> None:
    """Reject recipient API access for a key with an active language or capture ban."""
    global_ban = db.scalar(
        select(DevicePolicyState.id).where(
            DevicePolicyState.key_fingerprint == key_fingerprint,
            DevicePolicyState.permanently_banned.is_(True),
        ).limit(1)
    )
    legacy_ban = db.scalar(
        select(ChatModerationState.id).where(
            ChatModerationState.device_key_fingerprint == key_fingerprint,
            ChatModerationState.permanently_banned.is_(True),
        ).limit(1)
    )
    # Fail fast before querying capture state; besides reducing DB work this
    # keeps the helper's existing scalar-only test doubles compatible.
    if global_ban is not None or legacy_ban is not None:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "DEVICE_POLICY_BANNED",
                "message": "FolioVault access is disabled for this registered device key after a policy ban. Contact the Owner for review.",
            },
        )
    capture_state = db.scalar(
        select(CapturePolicyState).where(CapturePolicyState.key_fingerprint == key_fingerprint)
    )
    now = datetime.now(timezone.utc)
    capture_permanent = capture_state is not None and capture_state.permanently_banned
    capture_temporary = (
        capture_state is not None
        and capture_state.temporary_banned_until is not None
        and ensure_utc(capture_state.temporary_banned_until) > now
    )
    if global_ban is not None or legacy_ban is not None or capture_permanent:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "DEVICE_POLICY_BANNED",
                "message": "FolioVault access is disabled for this registered device key after a policy ban. Contact the Owner for review.",
            },
        )
    if capture_temporary:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "CAPTURE_TEMPORARY_BAN",
                "message": f"FolioVault access is temporarily disabled until {ensure_utc(capture_state.temporary_banned_until).isoformat()} after a reported screen-capture event.",
                "retry_at": ensure_utc(capture_state.temporary_banned_until).isoformat(),
            },
        )


def ensure_owner_bootstrap_if_empty(db: Session, settings: Settings) -> OwnerCredential | None:
    """Bootstraps version=1 ONLY when owner_credentials has zero rows; never overwrites DB state."""
    existing_count = db.scalar(select(func.count()).select_from(OwnerCredential)) or 0
    if existing_count > 0:
        return db.scalar(
            select(OwnerCredential)
            .where(OwnerCredential.is_active.is_(True))
            .order_by(OwnerCredential.version.desc())
        )

    env_hash = (settings.OWNER_BOOTSTRAP_SECRET_HASH or "").strip()
    env_plain = (settings.OWNER_BOOTSTRAP_SECRET or "").strip()

    if env_hash:
        password_hash = env_hash
    elif env_plain:
        password_hash = hash_owner_secret(env_plain)
    else:
        return None

    cred = OwnerCredential(
        version=1,
        password_hash=password_hash,
        is_active=True,
    )
    try:
        db.add(cred)
        db.commit()
        db.refresh(cred)
        return cred
    except IntegrityError:
        db.rollback()
        return db.scalar(
            select(OwnerCredential)
            .where(OwnerCredential.is_active.is_(True))
            .order_by(OwnerCredential.version.desc())
        )


def require_owner_session(
    authorization: str | None = Header(default=None),
    db: Session = Depends(get_db),
) -> AuthorizedOwnerContext:
    if not authorization or not authorization.lower().startswith("bearer "):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_AUTH_REQUIRED", "message": "Owner session token is required."},
        )

    raw_token = authorization[7:].strip()
    if not raw_token:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_AUTH_REQUIRED", "message": "Owner session token is required."},
        )

    token_hash = hash_session_token(raw_token)
    session = db.scalar(select(OwnerSession).where(OwnerSession.token_hash == token_hash))
    now = datetime.now(timezone.utc)

    if session is None or session.is_revoked:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_SESSION_REVOKED", "message": "Owner session is invalid or revoked."},
        )
    if ensure_utc(session.expires_at) <= now:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_SESSION_EXPIRED", "message": "Owner session expired. Please sign in again."},
        )

    credential = db.get(OwnerCredential, session.credential_id)
    if credential is None or not credential.is_active or credential.revoked_at is not None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "OWNER_CREDENTIAL_REVOKED", "message": "Owner credential has been rotated or revoked."},
        )

    return AuthorizedOwnerContext(credential=credential, session=session)


def _consume_request_nonce_atomically(
    db: Session,
    device_id: str,
    nonce: str,
    now: datetime,
    ttl_seconds: int,
) -> bool:
    expires_at = now + timedelta(seconds=ttl_seconds)
    dialect_name = db.bind.dialect.name if db.bind is not None else ""

    if dialect_name == "postgresql":
        stmt = (
            pg_insert(UsedRequestNonce)
            .values(
                id=str(uuid.uuid4()),
                device_id=device_id,
                nonce=nonce,
                expires_at=expires_at,
                created_at=now,
            )
            .on_conflict_do_nothing(index_elements=["device_id", "nonce"])
            .returning(UsedRequestNonce.id)
        )
        inserted_id = db.execute(stmt).scalar_one_or_none()
        return inserted_id is not None

    # Portable atomic uniqueness enforcement via SAVEPOINT + IntegrityError on SQLite / other engines
    try:
        with db.begin_nested():
            db.add(
                UsedRequestNonce(
                    id=str(uuid.uuid4()),
                    device_id=device_id,
                    nonce=nonce,
                    expires_at=expires_at,
                    created_at=now,
                )
            )
            db.flush()
        return True
    except IntegrityError:
        return False


def _cleanup_expired_nonces_bounded(db: Session, now: datetime) -> None:
    stale_ids = db.scalars(
        select(UsedRequestNonce.id).where(UsedRequestNonce.expires_at < now).limit(500)
    ).all()
    if stale_ids:
        db.execute(delete(UsedRequestNonce).where(UsedRequestNonce.id.in_(stale_ids)))


def require_authorized_device_with_pop(
    request: Request,
    authorization: str | None = Header(default=None),
    x_device_id: str | None = Header(default=None, alias="X-Device-Id"),
    x_request_timestamp: str | None = Header(default=None, alias="X-Request-Timestamp"),
    x_request_nonce: str | None = Header(default=None, alias="X-Request-Nonce"),
    x_request_signature: str | None = Header(default=None, alias="X-Request-Signature"),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
) -> AuthorizedDeviceContext:
    if not authorization or not authorization.lower().startswith("bearer "):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "MISSING_TOKEN", "message": "Device access token is required."},
        )

    raw_token = authorization[7:].strip()
    if not all([x_device_id, x_request_timestamp, x_request_nonce, x_request_signature]):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "MISSING_REQUEST_PROOF", "message": "Device proof-of-possession headers are required."},
        )

    assert x_device_id is not None
    assert x_request_timestamp is not None
    assert x_request_nonce is not None
    assert x_request_signature is not None

    if not _NONCE_RE.match(x_request_nonce):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_NONCE", "message": "Request nonce format is invalid."},
        )

    try:
        req_ts = int(x_request_timestamp)
    except ValueError as exc:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_TIMESTAMP", "message": "Request timestamp is invalid."},
        ) from exc

    now = datetime.now(timezone.utc)
    now_ts = int(now.timestamp())
    if abs(now_ts - req_ts) > settings.REQUEST_POP_WINDOW_SECONDS:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "REQUEST_TIMESTAMP_EXPIRED", "message": "Request timestamp is outside the allowed window."},
        )

    try:
        claims = verify_access_token(raw_token, settings.token_signing_secret)
    except jwt.ExpiredSignatureError as exc:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "TOKEN_EXPIRED", "message": "Access token has expired. Renew via device key."},
        ) from exc
    except jwt.InvalidTokenError as exc:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_TOKEN", "message": "Access token is invalid."},
        ) from exc

    if claims["sub"] != x_device_id:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "DEVICE_MISMATCH", "message": "Device header does not match token binding."},
        )

    device = db.get(DeviceBinding, claims["sub"])
    if device is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Registered device not found."},
        )
    if device.is_revoked:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DEVICE_REVOKED", "message": "This device authorization has been revoked by the owner."},
        )
    ensure_device_not_banned(db, device.key_fingerprint)
    if ensure_utc(device.access_expires_at) <= now:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "ACCESS_EXPIRED",
                "message": "The 24-hour access period ended. Reopen the app to renew automatically on this approved device.",
            },
        )

    document = db.get(Document, claims["doc"])
    if document is None or document.id != device.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Authorized document was not found."},
        )
    if not document.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Access to this document has been disabled by the owner."},
        )

    grant_id = claims.get("grant")
    grant = db.get(RecipientGrant, grant_id) if isinstance(grant_id, str) else None
    if (
        grant is None
        or grant.is_revoked
        or grant.document_id != document.id
        or device.grant_id != grant.id
        or claims.get("ref") != device.activation_ref
    ):
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "GRANT_REVOKED_OR_MISMATCHED", "message": "Recipient authorization is no longer valid."},
        )

    canonical_payload = build_canonical_request_payload(
        method=request.method,
        path=request.url.path,
        query_items=list(request.query_params.multi_items()),
        device_id=device.id,
        raw_token=raw_token,
        timestamp_str=x_request_timestamp,
        nonce=x_request_nonce,
    )
    if not verify_ecdsa_p256_signature(device.public_key_spki_b64, canonical_payload, x_request_signature):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "INVALID_REQUEST_PROOF", "message": "Device cryptographic request proof failed."},
        )

    consumed = _consume_request_nonce_atomically(
        db=db,
        device_id=device.id,
        nonce=x_request_nonce,
        now=now,
        ttl_seconds=settings.REQUEST_NONCE_TTL_SECONDS,
    )
    if not consumed:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "REQUEST_REPLAY_DETECTED", "message": "Request nonce was already consumed."},
        )

    device.last_seen_at = now
    if secrets.randbelow(16) == 0:
        _cleanup_expired_nonces_bounded(db, now)
    db.commit()

    return AuthorizedDeviceContext(
        device=device,
        document=document,
        grant=grant,
        token_claims=claims,
        raw_token=raw_token,
    )
