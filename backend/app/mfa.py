"""Owner TOTP MFA primitives. Secrets are encrypted at rest and OTP steps are replay-protected."""
from __future__ import annotations

import base64
import binascii
import hashlib
import hmac
import os
import secrets
import struct
import time
from urllib.parse import quote

from cryptography.exceptions import InvalidTag
from cryptography.hazmat.primitives.ciphers.aead import AESGCM


_TOTP_AAD = b"foliovault-owner-totp-v1"
_RECOVERY_PREFIX = b"foliovault-owner-mfa-recovery-v1:"


def create_totp_secret() -> bytes:
    return secrets.token_bytes(20)


def totp_secret_base32(secret: bytes) -> str:
    return base64.b32encode(secret).decode("ascii").rstrip("=")


def encrypt_totp_secret(secret: bytes, master_key: bytes) -> str:
    if len(master_key) != 32 or len(secret) != 20:
        raise ValueError("Owner TOTP secret and AES-256 master key have invalid lengths.")
    nonce = os.urandom(12)
    encrypted = AESGCM(master_key).encrypt(nonce, secret, _TOTP_AAD)
    return base64.urlsafe_b64encode(nonce + encrypted).decode("ascii")


def decrypt_totp_secret(encoded: str, master_key: bytes) -> bytes:
    if len(master_key) != 32:
        raise ValueError("Owner TOTP master key has an invalid length.")
    if not isinstance(encoded, str) or not encoded:
        raise ValueError("Encrypted Owner TOTP secret is malformed.")
    try:
        payload = base64.b64decode(encoded.encode("ascii"), altchars=b"-_", validate=True)
    except (UnicodeEncodeError, binascii.Error, ValueError) as exc:
        raise ValueError("Encrypted Owner TOTP secret is malformed.") from exc
    if len(payload) < 12 + 16:
        raise ValueError("Encrypted Owner TOTP secret is truncated.")
    try:
        secret = AESGCM(master_key).decrypt(payload[:12], payload[12:], _TOTP_AAD)
    except InvalidTag as exc:
        raise ValueError("Encrypted Owner TOTP secret authentication failed.") from exc
    if len(secret) != 20:
        raise ValueError("Decrypted Owner TOTP secret has an invalid length.")
    return secret


def generate_totp_code(secret: bytes, timestamp: int | None = None) -> str:
    """Generate a six-digit RFC 6238 code for deterministic tests and server verification."""
    instant = int(time.time()) if timestamp is None else int(timestamp)
    counter = instant // 30
    digest = hmac.new(secret, struct.pack(">Q", counter), hashlib.sha1).digest()
    offset = digest[-1] & 0x0F
    binary = struct.unpack(">I", digest[offset:offset + 4])[0] & 0x7FFFFFFF
    return f"{binary % 1_000_000:06d}"


def matching_totp_counter(
    secret: bytes,
    supplied_code: str,
    timestamp: int | None = None,
    valid_window: int = 1,
) -> int | None:
    code = supplied_code.strip()
    if len(code) != 6 or not code.isascii() or not code.isdigit():
        return None
    instant = int(time.time()) if timestamp is None else int(timestamp)
    current = instant // 30
    for counter in range(current - valid_window, current + valid_window + 1):
        if counter < 0:
            continue
        expected = generate_totp_code(secret, timestamp=counter * 30)
        if hmac.compare_digest(expected, code):
            return counter
    return None


def totp_uri(secret_base32: str, account_label: str) -> str:
    label = quote(f"FolioVault:{account_label}", safe="")
    issuer = quote("FolioVault", safe="")
    return (
        f"otpauth://totp/{label}?secret={secret_base32}&issuer={issuer}"
        "&algorithm=SHA1&digits=6&period=30"
    )


def generate_recovery_codes(count: int = 10) -> list[str]:
    if count != 10:
        raise ValueError("FolioVault issues exactly ten Owner MFA recovery codes.")
    codes: list[str] = []
    for _ in range(count):
        raw = secrets.token_hex(8).upper()
        codes.append("-".join(raw[index:index + 4] for index in range(0, 16, 4)))
    return codes


def normalize_recovery_code(code: str) -> str | None:
    if not isinstance(code, str):
        return None
    canonical = code.replace("-", "").replace(" ", "").strip().upper()
    if (
        len(canonical) != 16
        or not canonical.isascii()
        or any(character not in "0123456789ABCDEF" for character in canonical)
    ):
        return None
    return canonical


def hash_recovery_code(code: str, pepper: bytes) -> str:
    canonical = normalize_recovery_code(code)
    if canonical is None:
        # Keep an invalid-input sentinel for callers that need a fixed return
        # type. Authentication code must validate before querying by this hash.
        return "0" * 64
    return hmac.new(pepper, _RECOVERY_PREFIX + canonical.encode("ascii"), hashlib.sha256).hexdigest()
