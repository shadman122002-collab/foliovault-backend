import base64
import hashlib

from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat

from app.crypto import (
    device_key_fingerprint_aliases,
    normalized_device_fingerprint_aliases,
)


def test_current_and_legacy_device_fingerprints_are_derived_from_same_spki():
    key = ec.generate_private_key(ec.SECP256R1())
    spki = key.public_key().public_bytes(
        Encoding.DER,
        PublicFormat.SubjectPublicKeyInfo,
    )
    spki_b64 = base64.b64encode(spki).decode("ascii")
    expected_full = hashlib.sha256(spki).hexdigest().upper()
    current, legacy = device_key_fingerprint_aliases(spki_b64)

    assert current == expected_full[:16]
    assert legacy == expected_full
    assert len(current) == 16
    assert len(legacy) == 64


def test_legacy_and_current_stored_fingerprints_resolve_only_for_exact_spki():
    key = ec.generate_private_key(ec.SECP256R1())
    other_key = ec.generate_private_key(ec.SECP256R1())
    spki = key.public_key().public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    other_spki = other_key.public_key().public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    spki_b64 = base64.b64encode(spki).decode("ascii")
    other_spki_b64 = base64.b64encode(other_spki).decode("ascii")
    current, legacy = device_key_fingerprint_aliases(spki_b64)

    assert set(normalized_device_fingerprint_aliases(current, spki_b64)) == {current, legacy}
    assert set(normalized_device_fingerprint_aliases(legacy, spki_b64)) == {current, legacy}
    assert normalized_device_fingerprint_aliases(current, other_spki_b64) == ()
    assert normalized_device_fingerprint_aliases("not-a-fingerprint", spki_b64) == ()

from types import SimpleNamespace

import pytest
from fastapi import HTTPException

from app.security import ensure_device_not_banned


def test_global_ban_lookup_includes_exact_legacy_and_current_aliases():
    key = ec.generate_private_key(ec.SECP256R1())
    spki = key.public_key().public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    spki_b64 = base64.b64encode(spki).decode("ascii")
    current, legacy = device_key_fingerprint_aliases(spki_b64)

    class LegacyBanDatabase:
        def scalar(self, statement):
            parameters = statement.compile().params.values()
            aliases = {
                item
                for value in parameters
                for item in (value if isinstance(value, (list, tuple, set)) else [value])
                if isinstance(item, str)
            }
            assert current in aliases
            assert legacy in aliases
            return SimpleNamespace(id="legacy-ban") if legacy in aliases else None

    with pytest.raises(HTTPException) as error:
        ensure_device_not_banned(LegacyBanDatabase(), current, spki_b64)

    assert error.value.status_code == 403
    assert error.value.detail["code"] == "DEVICE_POLICY_BANNED"

from types import SimpleNamespace

from app.main import _is_pending_global_ban_recovery


def test_pending_global_ban_recovery_requires_binding_document_and_activation_to_match_spki():
    key = ec.generate_private_key(ec.SECP256R1())
    spki = key.public_key().public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    spki_b64 = base64.b64encode(spki).decode("ascii")
    current, legacy = device_key_fingerprint_aliases(spki_b64)

    device = SimpleNamespace(
        public_key_spki_b64=spki_b64,
        key_fingerprint=legacy,
        is_revoked=True,
        is_global_ban_recovery_pending=True,
    )
    document = SimpleNamespace(id="document-1", global_ban_recovery_fingerprint=current)
    activation = SimpleNamespace(
        document_id="document-1",
        required_key_fingerprint=legacy,
        is_consumed=True,
        is_invalidated=False,
    )

    assert _is_pending_global_ban_recovery(device, document, activation) is True

    device.key_fingerprint = "F" * 16
    assert _is_pending_global_ban_recovery(device, document, activation) is False
