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
