"""Device-bound delivery of stored recipient notifications via FCM."""
from __future__ import annotations

from sqlalchemy import select

from app.config import Settings
from app.crypto import decrypt_fcm_token
from app.database import SessionLocal
from app.models import DeviceBinding, Document, FcmDeviceToken, RecipientGrant
from app.push_notifications import send_fcm_message


def send_notification_to_grant(
    grant_id: str,
    *,
    title: str,
    body: str,
    notification_type: str,
    related_id: str | None,
    settings: Settings,
    notification_id: str | None = None,
) -> int:
    """Best-effort system push to non-revoked device(s) registered for one grant."""
    if not settings.FCM_PROJECT_ID or not settings.FCM_SERVICE_ACCOUNT_JSON:
        return 0
    successful_sends = 0
    with SessionLocal() as db:
        rows = db.execute(
            select(FcmDeviceToken, DeviceBinding)
            .join(DeviceBinding, DeviceBinding.id == FcmDeviceToken.device_id)
            .join(RecipientGrant, RecipientGrant.id == FcmDeviceToken.grant_id)
            .join(Document, Document.id == RecipientGrant.document_id)
            .where(
                FcmDeviceToken.grant_id == grant_id,
                RecipientGrant.is_revoked.is_(False),
                DeviceBinding.is_revoked.is_(False),
                Document.is_enabled.is_(True),
            )
        ).all()
        seen_digests: set[str] = set()
        for record, device in rows:
            if record.token_digest in seen_digests:
                continue
            seen_digests.add(record.token_digest)
            try:
                token = decrypt_fcm_token(
                    record.token_ciphertext_b64,
                    record.token_nonce_b64,
                    settings.master_key_bytes,
                    device.id,
                    record.grant_id,
                )
                send_fcm_message(
                    settings,
                    token,
                    title=title,
                    body=body,
                    data={
                        "notification_type": notification_type,
                        "related_id": related_id or "",
                        "grant_id": grant_id,
                        "notification_id": notification_id or "",
                    },
                )
                successful_sends += 1
            except Exception:
                # Push failure must never roll back an already committed authorization decision.
                # The durable notification worker retries expiry/reminder deliveries.
                continue
    return successful_sends


def send_notification_to_owner(
    *,
    title: str,
    body: str,
    notification_type: str,
    related_id: str | None,
    settings: Settings,
    notification_id: str | None = None,
) -> int:
    """Send a system push to all currently registered authenticated Owner app tokens."""
    if not settings.FCM_PROJECT_ID or not settings.FCM_SERVICE_ACCOUNT_JSON:
        return 0
    successful_sends = 0
    with SessionLocal() as db:
        from app.models import OwnerFcmToken

        rows = db.scalars(select(OwnerFcmToken).order_by(OwnerFcmToken.updated_at.desc())).all()
        for record in rows:
            try:
                token = decrypt_fcm_token(
                    record.token_ciphertext_b64,
                    record.token_nonce_b64,
                    settings.master_key_bytes,
                    "owner",
                    "owner",
                )
                send_fcm_message(
                    settings,
                    token,
                    title=title,
                    body=body,
                    data={
                        "notification_type": notification_type,
                        "related_id": related_id or "",
                        "notification_id": notification_id or "",
                    },
                )
                successful_sends += 1
            except Exception:
                continue
    return successful_sends
