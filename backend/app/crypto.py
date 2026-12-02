import base64
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
import hashlib
import hmac
import os
import secrets
from urllib.parse import quote
import uuid

from argon2 import PasswordHasher
from argon2.exceptions import InvalidHashError, VerifyMismatchError
from cryptography.exceptions import InvalidSignature, InvalidTag
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat, load_der_public_key
import jwt


SAFE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
_ARGON2 = PasswordHasher(time_cost=3, memory_cost=65536, parallelism=2)


@dataclass(frozen=True)
class EncryptedEnvelope:
    ciphertext: bytes
    wrapped_dek_b64: str
    dek_nonce_b64: str
    pdf_nonce_b64: str
    plaintext_sha256: str


def ensure_utc(dt: datetime) -> datetime:
    if dt.tzinfo is None:
        return dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc)


def encrypt_pdf_envelope(plaintext: bytes, master_key: bytes, document_id: str) -> EncryptedEnvelope:
    if len(master_key) != 32:
        raise ValueError("Master key must be 32 bytes for AES-256-GCM.")

    dek = os.urandom(32)
    pdf_nonce = os.urandom(12)
    dek_nonce = os.urandom(12)

    pdf_ciphertext = AESGCM(dek).encrypt(
        pdf_nonce,
        plaintext,
        document_id.encode("utf-8"),
    )
    wrapped_dek = AESGCM(master_key).encrypt(
        dek_nonce,
        dek,
        f"{document_id}:dek".encode("utf-8"),
    )

    return EncryptedEnvelope(
        ciphertext=pdf_ciphertext,
        wrapped_dek_b64=base64.b64encode(wrapped_dek).decode("ascii"),
        dek_nonce_b64=base64.b64encode(dek_nonce).decode("ascii"),
        pdf_nonce_b64=base64.b64encode(pdf_nonce).decode("ascii"),
        plaintext_sha256=hashlib.sha256(plaintext).hexdigest(),
    )


def decrypt_pdf_envelope(
    ciphertext: bytes,
    wrapped_dek_b64: str,
    dek_nonce_b64: str,
    pdf_nonce_b64: str,
    master_key: bytes,
    document_id: str,
) -> bytes:
    try:
        wrapped_dek = base64.b64decode(wrapped_dek_b64)
        dek_nonce = base64.b64decode(dek_nonce_b64)
        pdf_nonce = base64.b64decode(pdf_nonce_b64)

        dek = AESGCM(master_key).decrypt(
            dek_nonce,
            wrapped_dek,
            f"{document_id}:dek".encode("utf-8"),
        )
        return AESGCM(dek).decrypt(
            pdf_nonce,
            ciphertext,
            document_id.encode("utf-8"),
        )
    except (InvalidTag, ValueError) as exc:
        raise ValueError("Encrypted PDF integrity check failed.") from exc


def generate_activation_code() -> str:
    raw = "".join(secrets.choice(SAFE_ALPHABET) for _ in range(12))
    return f"{raw[0:4]}-{raw[4:8]}-{raw[8:12]}"


def generate_activation_ref() -> str:
    return f"REF-{secrets.token_hex(3).upper()}"


def canonicalize_activation_code(code: str) -> str:
    return "".join(ch for ch in code.upper().strip() if ch.isalnum())


def hash_activation_code(code: str, pepper: bytes) -> str:
    canonical = canonicalize_activation_code(code)
    return hmac.new(pepper, canonical.encode("utf-8"), hashlib.sha256).hexdigest()


def hash_owner_secret(secret: str) -> str:
    return _ARGON2.hash(secret)


def verify_owner_secret(secret: str, stored_hash: str) -> bool:
    try:
        return _ARGON2.verify(stored_hash, secret)
    except (VerifyMismatchError, InvalidHashError):
        return False


def hash_session_token(raw_token: str) -> str:
    return hashlib.sha256(raw_token.encode("utf-8")).hexdigest()


def parse_and_validate_ec_p256_public_key(spki_b64: str) -> tuple[ec.EllipticCurvePublicKey, str]:
    try:
        der = base64.b64decode(spki_b64, validate=True)
        pub = load_der_public_key(der)
    except Exception as exc:
        raise ValueError("Invalid X.509 SPKI public key encoding.") from exc

    if not isinstance(pub, ec.EllipticCurvePublicKey):
        raise ValueError("Device key must be an Elliptic Curve public key.")
    if not isinstance(pub.curve, ec.SECP256R1):
        raise ValueError("Device key must use curve P-256 (secp256r1).")

    canonical_der = pub.public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    fingerprint = hashlib.sha256(canonical_der).hexdigest().upper()
    return pub, fingerprint


def verify_ecdsa_p256_signature(spki_b64: str, message: bytes, signature_b64: str) -> bool:
    try:
        pub, _ = parse_and_validate_ec_p256_public_key(spki_b64)
        signature = base64.b64decode(signature_b64, validate=True)
        pub.verify(signature, message, ec.ECDSA(hashes.SHA256()))
        return True
    except (InvalidSignature, ValueError):
        return False


def build_challenge_signing_payload(
    nonce_b64: str,
    device_id: str,
    document_id: str,
    timestamp_iso: str,
) -> bytes:
    fields = [nonce_b64, device_id, document_id, timestamp_iso]
    return "\n".join(f"{len(v.encode('utf-8'))}:{v}" for v in fields).encode("utf-8")


def build_fcm_token_registration_payload(
    nonce_b64: str,
    device_id: str,
    document_id: str,
    timestamp_iso: str,
    raw_fcm_token: str,
) -> bytes:
    """Bind an FCM token update to the signed one-use device challenge."""
    fields = [
        nonce_b64,
        device_id,
        document_id,
        timestamp_iso,
        hash_token_b64url(raw_fcm_token),
    ]
    return "\n".join(f"{len(v.encode('utf-8'))}:{v}" for v in fields).encode("utf-8")


def canonicalize_query_params(query_items: list[tuple[str, str]]) -> str:
    if not query_items:
        return ""
    encoded = sorted((quote(k, safe=""), quote(v, safe="")) for k, v in query_items)
    return "&".join(f"{k}={v}" for k, v in encoded)


def hash_token_b64url(raw_token: str) -> str:
    digest = hashlib.sha256(raw_token.encode("utf-8")).digest()
    return base64.urlsafe_b64encode(digest).decode("ascii").rstrip("=")


def build_canonical_request_payload(
    method: str,
    path: str,
    query_items: list[tuple[str, str]],
    device_id: str,
    raw_token: str,
    timestamp_str: str,
    nonce: str,
) -> bytes:
    """Shared length-prefixed UTF-8 canonical request payload matching Android RequestProofSigner."""
    fields = [
        method.upper(),
        path,
        canonicalize_query_params(query_items),
        device_id,
        hash_token_b64url(raw_token),
        timestamp_str,
        nonce,
    ]
    return "\n".join(f"{len(v.encode('utf-8'))}:{v}" for v in fields).encode("utf-8")


def issue_access_token(
    device_id: str,
    document_id: str,
    activation_ref: str,
    grant_id: str,
    signing_secret: str,
    ttl_seconds: int = 86_400,
    now: datetime | None = None,
) -> tuple[str, datetime]:
    issued_at = ensure_utc(now or datetime.now(timezone.utc))
    expires_at = issued_at + timedelta(seconds=ttl_seconds)
    payload = {
        "sub": device_id,
        "doc": document_id,
        "ref": activation_ref,
        "grant": grant_id,
        "iat": int(issued_at.timestamp()),
        "exp": int(expires_at.timestamp()),
        "jti": str(uuid.uuid4()),
    }
    token = jwt.encode(payload, signing_secret, algorithm="HS256")
    return token, expires_at


def verify_access_token(token: str, signing_secret: str) -> dict:
    return jwt.decode(
        token,
        signing_secret,
        algorithms=["HS256"],
        options={"require": ["sub", "doc", "ref", "grant", "iat", "exp", "jti"]},
    )


def encrypt_fcm_token(token: str, master_key: bytes, device_id: str, grant_id: str) -> tuple[str, str, str]:
    """Encrypt a device push token at rest and return ciphertext, nonce and digest."""
    if len(master_key) != 32:
        raise ValueError("Master key must be 32 bytes for AES-256-GCM.")
    nonce = os.urandom(12)
    aad = f"fcm-token:{device_id}:{grant_id}".encode("utf-8")
    ciphertext = AESGCM(master_key).encrypt(nonce, token.encode("utf-8"), aad)
    digest = hashlib.sha256(token.encode("utf-8")).hexdigest()
    return (
        base64.b64encode(ciphertext).decode("ascii"),
        base64.b64encode(nonce).decode("ascii"),
        digest,
    )


def decrypt_fcm_token(
    ciphertext_b64: str,
    nonce_b64: str,
    master_key: bytes,
    device_id: str,
    grant_id: str,
) -> str:
    """Decrypt a push token only for its originally bound device and grant."""
    try:
        ciphertext = base64.b64decode(ciphertext_b64, validate=True)
        nonce = base64.b64decode(nonce_b64, validate=True)
        aad = f"fcm-token:{device_id}:{grant_id}".encode("utf-8")
        return AESGCM(master_key).decrypt(nonce, ciphertext, aad).decode("utf-8")
    except (InvalidTag, ValueError, UnicodeDecodeError) as exc:
        raise ValueError("FCM token integrity check failed.") from exc
