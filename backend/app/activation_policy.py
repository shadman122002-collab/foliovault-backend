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
    bans = db.scalars(select(GlobalDeviceBan)).all()
    all_ban_fingerprints = {ban.key_fingerprint.strip().upper() for ban in bans}
    active_ban_fingerprints = {
        ban.key_fingerprint.strip().upper()
        for ban in bans
        if ban.unbanned_at is None
    }

    binding_aliases: dict[str, set[str]] = {}
    try:
        for binding in bindings:
            aliases = set(device_key_fingerprint_aliases(binding.public_key_spki_b64))
            if (binding.key_fingerprint or "").strip().upper() not in aliases:
                raise ValueError("Stored device fingerprint does not match its signing SPKI.")
            binding_aliases[binding.id] = aliases
    except (TypeError, ValueError):
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                "message": "A registered device identity is malformed. Contact the Owner before issuing another code.",
            },
        )

    active_bound_ban = any(
        aliases.intersection(active_ban_fingerprints)
        for aliases in binding_aliases.values()
    )
    if fingerprint is None:
        if active_bound_ban:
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

    if not bindings:
        # A document-level recovery lock can legitimately outlive its revoked
        # binding while the Owner is issuing a replacement code. In that state
        # the exact GlobalDeviceBan row is the only remaining server-side
        # identity anchor. Accept an exact stored fingerprint match only; do
        # not infer a key from a common 16-character prefix without its SPKI.
        matching_bans = {fingerprint}.intersection(all_ban_fingerprints)
        if not matching_bans:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail={
                    "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                    "message": (
                        "This document is locked to a prior device identity, but its "
                        "exact global-ban record is missing. Contact the Owner before issuing another code."
                    ),
                },
            )
        if matching_bans.intersection(active_ban_fingerprints):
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

    locked_binding_aliases = {
        alias
        for aliases in binding_aliases.values()
        if fingerprint in aliases
        for alias in aliases
    }
    if not locked_binding_aliases:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "GLOBAL_BAN_RECOVERY_STATE_INVALID",
                "message": "This document's recovery identity does not match a registered device key.",
            },
        )
    matching_bans = all_ban_fingerprints.intersection(locked_binding_aliases)
    if not matching_bans:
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
    if active_bound_ban or matching_bans.intersection(active_ban_fingerprints):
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
