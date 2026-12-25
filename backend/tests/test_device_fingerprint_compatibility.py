from __future__ import annotations

import base64
import hashlib
from datetime import datetime, timezone
from types import SimpleNamespace

import pytest
import sqlalchemy as sa
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat
from fastapi import HTTPException
from sqlalchemy.orm import Session

from app.crypto import (
    canonical_device_fingerprint_for_spki,
    device_key_fingerprint_aliases,
    normalized_device_fingerprint_aliases,
)
from app.models import GlobalDeviceBan
from app.security import ensure_device_not_banned, is_installation_identity_banned


def _key_material():
    key = ec.generate_private_key(ec.SECP256R1())
    spki = key.public_key().public_bytes(
        Encoding.DER,
        PublicFormat.SubjectPublicKeyInfo,
    )
    return base64.b64encode(spki).decode("ascii"), spki


def test_current_and_legacy_device_fingerprints_are_derived_from_same_spki():
    spki_b64, spki = _key_material()
    expected_full = hashlib.sha256(spki).hexdigest().upper()
    current, legacy = device_key_fingerprint_aliases(spki_b64)

    assert current == expected_full[:16]
    assert legacy == expected_full
    assert len(current) == 16
    assert len(legacy) == 64


def test_legacy_and_current_stored_fingerprints_resolve_only_for_exact_spki():
    spki_b64, _ = _key_material()
    other_spki_b64, _ = _key_material()
    current, legacy = device_key_fingerprint_aliases(spki_b64)

    assert set(normalized_device_fingerprint_aliases(current, spki_b64)) == {current, legacy}
    assert set(normalized_device_fingerprint_aliases(legacy, spki_b64)) == {current, legacy}
    assert normalized_device_fingerprint_aliases(current, other_spki_b64) == ()
    assert normalized_device_fingerprint_aliases("not-a-fingerprint", spki_b64) == ()


def test_canonical_policy_lock_alias_requires_stored_fingerprint_to_match_spki():
    spki_b64, _ = _key_material()
    other_spki_b64, _ = _key_material()
    current, legacy = device_key_fingerprint_aliases(spki_b64)

    assert canonical_device_fingerprint_for_spki(current, spki_b64) == current
    assert canonical_device_fingerprint_for_spki(legacy, spki_b64) == current
    with pytest.raises(ValueError, match="does not match"):
        canonical_device_fingerprint_for_spki("F" * 16, spki_b64)
    with pytest.raises(ValueError, match="does not match"):
        canonical_device_fingerprint_for_spki(current, other_spki_b64)


def test_global_ban_lookup_blocks_current_alias_when_legacy_full_hash_is_stored():
    spki_b64, _ = _key_material()
    current, legacy = device_key_fingerprint_aliases(spki_b64)
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        GlobalDeviceBan.__table__.create(engine)
        with Session(engine) as db:
            db.add(GlobalDeviceBan(
                key_fingerprint=legacy,
                reason="legacy-format regression",
                banned_at=datetime.now(timezone.utc),
            ))
            db.commit()

            with pytest.raises(HTTPException) as error:
                ensure_device_not_banned(db, current, spki_b64)

            assert error.value.status_code == 403
            assert error.value.detail["code"] == "DEVICE_POLICY_BANNED"

            # Clearing the same exact legacy ban must restore the policy check.
            ban = db.scalar(sa.select(GlobalDeviceBan))
            assert ban is not None
            ban.unbanned_at = datetime.now(timezone.utc)
            db.commit()
            assert ensure_device_not_banned(db, current, spki_b64) is None
    finally:
        engine.dispose()


def test_global_ban_lookup_fails_closed_when_stored_fingerprint_mismatches_spki():
    spki_b64, _ = _key_material()
    with pytest.raises(HTTPException) as error:
        ensure_device_not_banned(object(), "F" * 16, spki_b64)
    assert error.value.status_code == 403
    assert error.value.detail["code"] == "DEVICE_KEY_UNAVAILABLE"


def test_pending_global_ban_recovery_requires_binding_document_and_activation_to_match_spki():
    spki_b64, _ = _key_material()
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

    from app.main import _is_pending_global_ban_recovery

    assert _is_pending_global_ban_recovery(device, document, activation) is True

    device.key_fingerprint = "F" * 16
    assert _is_pending_global_ban_recovery(device, document, activation) is False


def test_global_ban_lookup_blocks_a_new_signing_key_for_the_same_installation():
    old_spki_b64, _ = _key_material()
    new_spki_b64, _ = _key_material()
    old_fingerprint, _ = device_key_fingerprint_aliases(old_spki_b64)
    new_fingerprint, _ = device_key_fingerprint_aliases(new_spki_b64)
    installation_identity_hash = hashlib.sha256(b"android-ssa-id-pseudonym").hexdigest()
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        GlobalDeviceBan.__table__.create(engine)
        with Session(engine) as db:
            db.add(GlobalDeviceBan(
                key_fingerprint=old_fingerprint,
                installation_identity_hash=installation_identity_hash,
                reason="installation identity regression",
                banned_at=datetime.now(timezone.utc),
            ))
            db.commit()
            with pytest.raises(HTTPException) as error:
                ensure_device_not_banned(db, new_fingerprint, new_spki_b64, installation_identity_hash)
            assert error.value.status_code == 403
            assert error.value.detail["code"] == "DEVICE_POLICY_BANNED"
            ban = db.scalar(sa.select(GlobalDeviceBan))
            assert ban is not None
            ban.unbanned_at = datetime.now(timezone.utc)
            db.commit()
            assert ensure_device_not_banned(db, new_fingerprint, new_spki_b64, installation_identity_hash) is None
    finally:
        engine.dispose()


def test_installation_policy_status_only_reports_active_bans():
    installation_identity_hash = hashlib.sha256(b"status-check-installation").hexdigest()
    engine = sa.create_engine("sqlite:///:memory:")
    try:
        GlobalDeviceBan.__table__.create(engine)
        with Session(engine) as db:
            db.add(GlobalDeviceBan(
                key_fingerprint="A" * 16,
                installation_identity_hash=installation_identity_hash,
                reason="status endpoint regression",
                banned_at=datetime.now(timezone.utc),
            ))
            db.commit()
            assert is_installation_identity_banned(db, installation_identity_hash) is True
            ban = db.scalar(sa.select(GlobalDeviceBan))
            assert ban is not None
            ban.unbanned_at = datetime.now(timezone.utc)
            db.commit()
            assert is_installation_identity_banned(db, installation_identity_hash) is False
            assert is_installation_identity_banned(db, None) is False
    finally:
        engine.dispose()
