from fastapi import HTTPException, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.crypto import device_key_fingerprint_aliases
from app.models import DeviceBinding, Document, GlobalDeviceBan


def document_recovery_fingerprint_or_raise(
    db: Session,
    document: Document,
) -> str | None:
    """Preserve a document's original-key recovery lock across fingerprint formats."""
    fingerprint = (document.global_ban_recovery_fingerprint or "").strip().upper() or None
    bindings = db.scalars(
        select(DeviceBinding).where(DeviceBinding.document_id == document.id)
    ).all()
    active_bans = db.scalars(
        select(GlobalDeviceBan).where(GlobalDeviceBan.unbanned_at.is_(None))
    ).all()
    active_ban_fingerprints = {
        ban.key_fingerprint.strip().upper() for ban in active_bans
    }
    matched_active_ban: str | None = None
    for binding in bindings:
        try:
            aliases = set(device_key_fingerprint_aliases(binding.public_key_spki_b64))
        except (TypeError, ValueError):
            # A malformed persisted identity must fail closed when a document is
            # about to receive a new activation code.
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={
                    "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                    "message": "A registered device identity is malformed. Contact the Owner before issuing another code.",
                },
            )
        ban_match = active_ban_fingerprints.intersection(aliases)
        if ban_match:
            matched_active_ban = sorted(ban_match)[0]
            break

    if fingerprint is None:
        if matched_active_ban is not None:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={
                    "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                    "message": (
                        "A bound device is globally banned but this document has no "
                        "matching recovery lock. Contact the Owner before issuing another code."
                    ),
                },
            )
        return None

    try:
        fingerprint_aliases = set(
            # A persisted recovery fingerprint may be the 16-character Android
            # alias or the legacy full SHA-256 value. Verify it against the exact
            # SPKI of at least one binding for this document.
            alias
            for binding in bindings
            for alias in device_key_fingerprint_aliases(binding.public_key_spki_b64)
        )
    except (TypeError, ValueError):
        fingerprint_aliases = set()
    if fingerprint not in fingerprint_aliases:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                "message": "This document's recovery identity does not match a registered device key.",
            },
        )
    if fingerprint not in active_ban_fingerprints and matched_active_ban is None:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                "message": (
                    "This document is locked to a prior device identity, but its "
                    "global-ban record is missing. Contact the Owner before issuing another code."
                ),
            },
        )
    if matched_active_ban is not None or fingerprint in active_ban_fingerprints:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "DEVICE_POLICY_BANNED",
                "message": (
                    "The Owner must remove the installation-wide device ban "
                    "before issuing a recovery code."
                ),
            },
        )
    return fingerprint
