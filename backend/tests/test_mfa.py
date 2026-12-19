"""Focused unit tests for encrypted Owner TOTP secret integrity."""
from __future__ import annotations

import base64

import pytest

from app.mfa import create_totp_secret, decrypt_totp_secret, encrypt_totp_secret


def test_totp_secret_round_trip_uses_authenticated_encryption():
    key = b"\x11" * 32
    secret = create_totp_secret()
    encoded = encrypt_totp_secret(secret, key)
    assert decrypt_totp_secret(encoded, key) == secret


@pytest.mark.parametrize("encoded", ["", "%%%", "not valid base64", "AA=="])
def test_totp_secret_rejects_malformed_or_truncated_ciphertext(encoded):
    with pytest.raises(ValueError, match="Encrypted Owner TOTP secret"):
        decrypt_totp_secret(encoded, b"\x11" * 32)


def test_totp_secret_rejects_wrong_master_key_without_exposing_ciphertext():
    secret = create_totp_secret()
    encoded = encrypt_totp_secret(secret, b"\x11" * 32)
    with pytest.raises(ValueError, match="authentication failed"):
        decrypt_totp_secret(encoded, b"\x22" * 32)


def test_totp_secret_rejects_authenticated_plaintext_with_wrong_size(monkeypatch):
    from app import mfa

    class FakeAesGcm:
        def __init__(self, _key):
            pass

        def decrypt(self, *_args, **_kwargs):
            return b"not-twenty-bytes"

    payload = base64.urlsafe_b64encode(b"\x00" * 12 + b"\x00" * 16).decode("ascii")
    monkeypatch.setattr(mfa, "AESGCM", FakeAesGcm)
    with pytest.raises(ValueError, match="invalid length"):
        decrypt_totp_secret(payload, b"\x11" * 32)


@pytest.mark.parametrize(
    ("supplied", "expected"),
    [
        ("A1B2-C3D4-E5F6-7890", "A1B2C3D4E5F67890"),
        ("a1b2 c3d4 e5f6 7890", "A1B2C3D4E5F67890"),
        ("A1B2C3D4E5F67890", "A1B2C3D4E5F67890"),
    ],
)
def test_recovery_code_normalization_accepts_only_generated_hex_format(supplied, expected):
    from app.mfa import normalize_recovery_code

    assert normalize_recovery_code(supplied) == expected


@pytest.mark.parametrize(
    "supplied",
    [
        "",
        "short",
        "G" * 16,
        "Z123-C456-D789-E012",
        "123456",
        "１２３４-５６７８-９０１２-３４５６",
        "A" * 17,
        "A" * 15,
    ],
)
def test_invalid_recovery_code_never_normalizes_to_hashable_candidate(supplied):
    from app.mfa import normalize_recovery_code, hash_recovery_code

    assert normalize_recovery_code(supplied) is None
    assert hash_recovery_code(supplied, b"pepper") == "0" * 64


