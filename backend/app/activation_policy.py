from fastapi import HTTPException, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models import DeviceBinding, Document, GlobalDeviceBan


def document_recovery_fingerprint_or_raise(
    db: Session,
    document: Document,
) -> str | None:
    """Preserve a document's original-key recovery lock when issuing any code."""
    fingerprint = (document.global_ban_recovery_fingerprint or "").strip().upper() or None
    active_bound_ban = db.scalar(
        select(GlobalDeviceBan.key_fingerprint)
        .join(
            DeviceBinding,
            GlobalDeviceBan.key_fingerprint == func.upper(DeviceBinding.key_fingerprint),
        )
        .where(
            DeviceBinding.document_id == document.id,
            GlobalDeviceBan.unbanned_at.is_(None),
        )
        .limit(1)
    )
    if fingerprint is None:
        if active_bound_ban is not None:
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

    ban = db.scalar(
        select(GlobalDeviceBan)
        .where(GlobalDeviceBan.key_fingerprint == fingerprint)
        .limit(1)
    )
    if ban is None:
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
    if ban.unbanned_at is None or active_bound_ban is not None:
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
