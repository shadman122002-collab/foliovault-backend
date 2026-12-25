import hashlib
import re
import secrets
import uuid
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone

from fastapi import Depends, Header, HTTPException, Request, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
import jwt
from sqlalchemy import delete, func, or_, select
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.config import Settings, get_settings
from app.crypto import (
    build_canonical_request_payload,
    normalized_device_fingerprint_aliases,
    ensure_utc,
    hash_owner_secret,
    hash_session_token,
    owner_secret_hash_meets_policy,
    verify_access_token,
    verify_ecdsa_p256_signature,
)
from app.database import get_db
from app.models import (
    DeviceBinding,
    Document,
    GlobalDeviceBan,
    OwnerCredential,
    OwnerSession,
    UsedRequestNonce,
)


_NONCE_RE = re.compile(r"^[A-Za-z0-9_\-]{16,128}$")


@dataclass(frozen=True)
class AuthorizedDeviceContext:
    device: DeviceBinding
    document: Document
    token_claims: dict
    raw_token: str




def normalize_installation_identity_hash(value: str | None) -> str | None:
    normalized = (value or "").strip().lower()
    if not normalized:
        return None
    if not re.fullmatch(r"[0-9a-f]{64}", normalized):
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail={
                "code": "INVALID_INSTALLATION_IDENTITY",
                "message": "The installation identity must be a SHA-256 hexadecimal digest.",
            },
        )
    return normalized


def is_installation_identity_banned(db: Session, value: str | None) -> bool:
    installation_identity = normalize_installation_identity_hash(value)
    if installation_identity is None:
        return False
    return db.scalar(
        select(GlobalDeviceBan.id)
        .where(
            GlobalDeviceBan.installation_identity_hash == installation_identity,
            GlobalDeviceBan.unbanned_at.is_(None),
        )
        .limit(1)
    ) is not None


def lock_device_key_policy(
    db: Session,
    key_fingerprint: str,
    installation_identity_hash: str | None = None,
) -> None:
    """Serialize key and stable-installation policy changes against activation/access."""
    fingerprint = (key_fingerprint or "").strip().upper()
    if not fingerprint:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "DEVICE_KEY_UNAVAILABLE",
                "message": "The registered device key fingerprint is unavailable; protected access is denied.",
            },
        )
    lock_fingerprint = fingerprint[:16] if len(fingerprint) == 64 else fingerprint
    installation_identity = normalize_installation_identity_hash(installation_identity_hash)
    dialect_name = db.bind.dialect.name if db.bind is not None else ""
    if dialect_name == "postgresql":
        lock_names = [f"foliovault:device-key-policy:{lock_fingerprint}"]
        if installation_identity:
            lock_names.append(f"foliovault:installation-policy:{installation_identity}")
        for lock_name in sorted(lock_names):
            lock_digest = hashlib.sha256(lock_name.encode("ascii")).digest()
            advisory_lock_id = int.from_bytes(lock_digest[:8], byteorder="big", signed=True)
            db.execute(select(func.pg_advisory_xact_lock(advisory_lock_id)))


def ensure_device_not_banned(
    db: Session,
    key_fingerprint: str,
    public_key_spki_b64: str | None = None,
    installation_identity_hash: str | None = None,
) -> None:
    try:
        aliases = normalized_device_fingerprint_aliases(key_fingerprint, public_key_spki_b64)
    except (TypeError, ValueError):
        aliases = ()
    if not aliases:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "DEVICE_KEY_UNAVAILABLE",
                "message": "The registered device key fingerprint is unavailable or does not match its public key; protected access is denied.",
            },
        )
    installation_identity = normalize_installation_identity_hash(installation_identity_hash)
    policy_filters = [GlobalDeviceBan.key_fingerprint.in_(aliases)]
    if installation_identity:
        policy_filters.append(GlobalDeviceBan.installation_identity_hash == installation_identity)
    owner_ban = db.scalar(
        select(GlobalDeviceBan.id)
        .where(or_(*policy_filters), GlobalDeviceBan.unbanned_at.is_(None))
        .limit(1)
    )
    if owner_ban is not None:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "DEVICE_POLICY_BANNED",
                "message": "This device is blocked from using FolioVault by the Owner.",
            },
        )


def ensure_document_grant_not_banned(device: DeviceBinding, document: Document) -> None:
    if device.is_document_banned or document.is_recipient_banned:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "DOCUMENT_GRANT_BANNED",
                "message": "This recipient grant is blocked for this document by the Owner.",
            },
        )


@dataclass(frozen=True)
class AuthorizedOwnerContext:
    credential: OwnerCredential
    session: OwnerSession


def validate_owner_bootstrap_configuration(settings: Settings) -> None:
    """Validate one-time bootstrap inputs before creating the initial Owner credential."""
    env_hash = (settings.OWNER_BOOTSTRAP_SECRET_HASH or "").strip()
    env_plain = (settings.OWNER_BOOTSTRAP_SECRET or "").strip()

    if env_hash and not owner_secret_hash_meets_policy(env_hash):
        raise RuntimeError(
            "OWNER_BOOTSTRAP_SECRET_HASH must use bounded Argon2id v19 parameters "
            "(time_cost 3-4, memory_cost 65536 KiB, parallelism 2, salt_len 16-32, hash_len 32-64)."
        )
    elif env_plain and env_plain.casefold().startswith("replace-with-"):
        raise RuntimeError("OWNER_BOOTSTRAP_SECRET must not use a placeholder value.")
    elif env_plain and settings._is_production() and len(env_plain) < 12:
        raise RuntimeError("OWNER_BOOTSTRAP_SECRET must contain at least 12 characters in production.")


def ensure_owner_bootstrap_if_empty(db: Session, settings: Settings) -> OwnerCredential | None:
    """Bootstraps version=1 ONLY when owner_credentials has zero rows; never overwrites DB state."""
    existing_count = db.scalar(select(func.count()).select_from(OwnerCredential)) or 0
    if existing_count > 0:
        return db.scalar(
            select(OwnerCredential)
            .where(OwnerCredential.is_active.is_(True))
            .order_by(OwnerCredential.version.desc())
        )

    validate_owner_bootstrap_configuration(settings)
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


_owner_bearer_auth = HTTPBearer(auto_error=False, scheme_name="OwnerBearer")


def require_owner_session(
    authorization: str | None = Header(default=None, include_in_schema=False),
    bearer_credentials: HTTPAuthorizationCredentials | None = Depends(_owner_bearer_auth),
    db: Session = Depends(get_db),
    settings: Settings = Depends(get_settings),
) -> AuthorizedOwnerContext:
    # HTTPBearer publishes a real OpenAPI security scheme so Swagger UI's
    # Authorize control attaches the Authorization header consistently.
    # Keep the hidden Header fallback for direct legacy unit-test invocation.
    if isinstance(bearer_credentials, HTTPAuthorizationCredentials):
        authorization = f"{bearer_credentials.scheme} {bearer_credentials.credentials}"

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
    # A session created before mandatory MFA was enabled must not remain a
    # passphrase-only path into the Owner Console.
    if settings.owner_mfa_required and not credential.mfa_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "OWNER_MFA_SETUP_REQUIRED", "message": "Owner MFA enrollment is required before using the Owner Console."},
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


def enforce_device_request_freshness(
    *,
    request_timestamp: int,
    token_expires_at: int,
    approved_until: datetime,
    now: datetime,
    request_window_seconds: int,
) -> None:
    """Recheck request, token, and grant expiry immediately before nonce consumption."""
    current = ensure_utc(now)
    current_timestamp = int(current.timestamp())
    if abs(current_timestamp - request_timestamp) > request_window_seconds:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "REQUEST_TIMESTAMP_EXPIRED", "message": "Request timestamp is outside the allowed window."},
        )
    if token_expires_at <= current_timestamp or current >= ensure_utc(approved_until):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "TOKEN_EXPIRED", "message": "Access token or Owner-approved access window has expired."},
        )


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

    identity_row = db.execute(
        select(DeviceBinding.key_fingerprint, DeviceBinding.installation_identity_hash)
        .where(DeviceBinding.id == claims["sub"])
    ).one_or_none()
    if identity_row is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Registered device not found."},
        )
    key_fingerprint, installation_identity_hash = identity_row
    lock_device_key_policy(db, key_fingerprint, installation_identity_hash)
    device = db.scalar(
        select(DeviceBinding)
        .where(DeviceBinding.id == claims["sub"])
        .with_for_update()
        .execution_options(populate_existing=True)
    )
    if device is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "DEVICE_NOT_FOUND", "message": "Registered device not found."},
        )
    # Check the global device ban before per-grant revocation. A global ban
    # revokes every binding as a containment action, but the client must still
    # receive the app-wide DEVICE_POLICY_BANNED state rather than a single-grant
    # DEVICE_REVOKED response. The advisory lock orders this request against
    # ban/unban, then the row is refreshed under the acquired lock.
    ensure_device_not_banned(db, device.key_fingerprint, device.public_key_spki_b64, device.installation_identity_hash)
    if device.is_revoked:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DEVICE_REVOKED", "message": "This document grant has been revoked by the owner."},
        )

    document = db.get(Document, claims["doc"])
    if document is None or document.id != device.document_id:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail={"code": "DOCUMENT_NOT_FOUND", "message": "Authorized document was not found."},
        )
    ensure_document_grant_not_banned(device, document)
    if not document.is_enabled:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={"code": "DOCUMENT_DISABLED", "message": "Access to this document has been disabled by the owner."},
        )

    # Enforce the server-owned approval window independently of the JWT exp claim.
    # The fallback supports bindings created before access_expires_at was populated.
    approved_until = (
        ensure_utc(device.access_expires_at)
        if device.access_expires_at is not None
        else ensure_utc(device.created_at) + timedelta(seconds=settings.TOKEN_TTL_SECONDS)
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

    # Database policy locks and signature verification can consume time. Recheck
    # all time-bounded authorization immediately before atomically consuming the
    # nonce so a request cannot wait out its timestamp/token/grant expiry.
    authorization_time = datetime.now(timezone.utc)
    enforce_device_request_freshness(
        request_timestamp=req_ts,
        token_expires_at=int(claims["exp"]),
        approved_until=approved_until,
        now=authorization_time,
        request_window_seconds=settings.REQUEST_POP_WINDOW_SECONDS,
    )
    consumed = _consume_request_nonce_atomically(
        db=db,
        device_id=device.id,
        nonce=x_request_nonce,
        now=authorization_time,
        ttl_seconds=settings.REQUEST_NONCE_TTL_SECONDS,
    )
    if not consumed:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={"code": "REQUEST_REPLAY_DETECTED", "message": "Request nonce was already consumed."},
        )

    device.last_seen_at = authorization_time
    if secrets.randbelow(16) == 0:
        _cleanup_expired_nonces_bounded(db, authorization_time)
    db.commit()

    return AuthorizedDeviceContext(
        device=device,
        document=document,
        token_claims=claims,
        raw_token=raw_token,
    )
