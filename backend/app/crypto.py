import base64
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
import hashlib
import hmac
import os
import secrets
import re
from urllib.parse import quote
import uuid

from argon2 import PasswordHasher, Type, extract_parameters
from argon2.exceptions import InvalidHashError, VerificationError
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


def wipe_bytearray(buffer: bytearray) -> None:
    """Overwrite a mutable sensitive buffer without changing its length."""
    if not isinstance(buffer, bytearray):
        raise TypeError("Sensitive buffer must be a bytearray.")
    buffer[:] = bytes(len(buffer))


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


def owner_secret_hash_meets_policy(stored_hash: str) -> bool:
    """Bound stored Argon2 parameters before verification can allocate attacker-chosen resources."""
    if not isinstance(stored_hash, str) or not stored_hash or len(stored_hash) > 256:
        return False
    try:
        parameters = extract_parameters(stored_hash)
    except (InvalidHashError, ValueError, TypeError):
        return False
    return (
        parameters.type is Type.ID
        and parameters.version == 19
        and 3 <= parameters.time_cost <= 4
        and parameters.memory_cost == 65_536
        and parameters.parallelism == 2
        and 16 <= parameters.salt_len <= 32
        and 32 <= parameters.hash_len <= 64
    )


def verify_owner_secret(secret: str, stored_hash: str) -> bool:
    if not owner_secret_hash_meets_policy(stored_hash):
        return False
    try:
        return _ARGON2.verify(stored_hash, secret)
    except (VerificationError, InvalidHashError):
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
    fingerprint = hashlib.sha256(canonical_der).hexdigest()[:16].upper()
    return pub, fingerprint


def device_key_fingerprint_aliases(spki_b64: str) -> tuple[str, str]:
    """Return the current 16-hex alias and legacy full SHA-256 fingerprint for one SPKI.

    The 16-character value is retained for the Android local-store contract.
    Older server deployments stored all 64 SHA-256 hex characters. Both values
    are derived from the exact same canonical DER SPKI; callers must never infer
    identity from a matching prefix alone.
    """
    pub, _ = parse_and_validate_ec_p256_public_key(spki_b64)
    canonical_der = pub.public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    full_fingerprint = hashlib.sha256(canonical_der).hexdigest().upper()
    return full_fingerprint[:16], full_fingerprint


def canonical_device_fingerprint_for_spki(
    key_fingerprint: str,
    public_key_spki_b64: str,
) -> str:
    """Validate a persisted key alias and return the canonical 16-hex lock key."""
    aliases = normalized_device_fingerprint_aliases(key_fingerprint, public_key_spki_b64)
    if not aliases:
        raise ValueError("Stored device fingerprint does not match its canonical SPKI.")
    current_alias, _legacy_alias = device_key_fingerprint_aliases(public_key_spki_b64)
    return current_alias


def normalized_device_fingerprint_aliases(
    key_fingerprint: str,
    public_key_spki_b64: str | None = None,
) -> tuple[str, ...]:
    """Return exact stored fingerprint forms that identify the supplied key."""
    fingerprint = (key_fingerprint or "").strip().upper()
    if not re.fullmatch(r"(?:[0-9A-F]{16}|[0-9A-F]{64})", fingerprint):
        return ()
    aliases = {fingerprint}
    if public_key_spki_b64:
        current_alias, legacy_fingerprint = device_key_fingerprint_aliases(public_key_spki_b64)
        if fingerprint not in {current_alias, legacy_fingerprint}:
            return ()
        aliases.update((current_alias, legacy_fingerprint))
    elif len(fingerprint) == 64:
        aliases.add(fingerprint[:16])
    return tuple(sorted(aliases))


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
        options={"require": ["sub", "doc", "ref", "iat", "exp", "jti"]},
    )


def encrypt_prepared_page_png(
    png_bytes: bytes | bytearray | memoryview,
    master_key: bytes,
    document_id: str,
    device_id: str,
    page_number: int,
) -> bytes:
    """Encrypt one rendered page at rest with document/device/page-bound AAD."""
    if len(master_key) != 32:
        raise ValueError("Master key must be 32 bytes for AES-256-GCM.")
    nonce = os.urandom(12)
    aad = f"prepared-page:{document_id}:{device_id}:{page_number}".encode("utf-8")
    return nonce + AESGCM(master_key).encrypt(nonce, png_bytes, aad)


def decrypt_prepared_page_png(
    encrypted_page: bytes,
    master_key: bytes,
    document_id: str,
    device_id: str,
    page_number: int,
) -> bytes:
    """Authenticate and decrypt one server-prepared page image."""
    if len(master_key) != 32:
        raise ValueError("Master key must be 32 bytes for AES-256-GCM.")
    if len(encrypted_page) <= 12:
        raise ValueError("Prepared page payload is incomplete.")
    nonce, ciphertext = encrypted_page[:12], encrypted_page[12:]
    aad = f"prepared-page:{document_id}:{device_id}:{page_number}".encode("utf-8")
    try:
        return AESGCM(master_key).decrypt(nonce, ciphertext, aad)
    except Exception as exc:
        raise ValueError("Prepared page integrity check failed.") from exc
