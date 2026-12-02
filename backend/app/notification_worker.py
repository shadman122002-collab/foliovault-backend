"""Durable expiry notification worker.

Run as a separate long-lived Render Background Worker:
    python -m app.notification_worker

The worker polls PostgreSQL-backed jobs, so app closure does not stop scheduling.
"""
from __future__ import annotations

import time
from datetime import datetime, timedelta, timezone

from sqlalchemy import select

from app.config import get_settings
from app.crypto import ensure_utc
from app.database import SessionLocal
from app.models import (
    AppNotification,
    DeviceBinding,
    Document,
    RecipientGrant,
    ScheduledAccessNotification,
)
from app.push_delivery import send_notification_to_grant


LEASE_TIMEOUT = timedelta(minutes=3)
POLL_SECONDS = 15
BATCH_SIZE = 40


def _claim_due_jobs(now: datetime) -> list[str]:
    with SessionLocal() as db:
        jobs = db.scalars(
            select(ScheduledAccessNotification)
            .where(
                ScheduledAccessNotification.status.in_(("pending", "processing")),
                ScheduledAccessNotification.scheduled_at <= now,
                (
                    (ScheduledAccessNotification.status == "pending")
                    | (ScheduledAccessNotification.processing_at.is_(None))
                    | (ScheduledAccessNotification.processing_at < now - LEASE_TIMEOUT)
                ),
            )
            .order_by(ScheduledAccessNotification.scheduled_at.asc())
            .limit(BATCH_SIZE)
            .with_for_update(skip_locked=True)
        ).all()
        ids = []
        for job in jobs:
            job.status = "processing"
            job.processing_at = now
            ids.append(job.id)
        db.commit()
        return ids


def _notification_copy(job: ScheduledAccessNotification, document: Document) -> tuple[str, str]:
    if job.notification_type == "ACCESS_EXPIRING_10M":
        return "Access expires in 10 minutes", f"Your access to '{document.title}' expires in 10 minutes. Request renewal from the Owner if needed."
    if job.notification_type == "ACCESS_EXPIRING_5M":
        return "Access expires in 5 minutes", f"Your access to '{document.title}' expires in 5 minutes."
    if job.notification_type == "ACCESS_EXPIRED":
        return "Access expired", f"Your access to '{document.title}' has expired. Request renewal from the Owner."
    return "Access is still expired", f"Access to '{document.title}' is still expired. Request renewal from the Owner."


def _schedule_daily_reminder(db, job: ScheduledAccessNotification, now: datetime) -> None:
    next_at = now + timedelta(hours=24)
    expiry_key = ensure_utc(job.expected_access_expires_at).isoformat()
    dedupe_key = f"{job.device_id}:{expiry_key}:ACCESS_EXPIRED_DAILY:{next_at.date().isoformat()}"
    exists = db.scalar(
        select(ScheduledAccessNotification.id).where(
            ScheduledAccessNotification.dedupe_key == dedupe_key
        )
    )
    if exists:
        return
    db.add(
        ScheduledAccessNotification(
            grant_id=job.grant_id,
            device_id=job.device_id,
            document_id=job.document_id,
            notification_type="ACCESS_EXPIRED_DAILY",
            dedupe_key=dedupe_key,
            expected_access_expires_at=job.expected_access_expires_at,
            scheduled_at=next_at,
            status="pending",
            attempts=0,
            created_at=now,
        )
    )


def _process_job(job_id: str, settings) -> None:
    now = datetime.now(timezone.utc)
    with SessionLocal() as db:
        job = db.get(ScheduledAccessNotification, job_id)
        if job is None or job.status != "processing":
            return
        device = db.get(DeviceBinding, job.device_id)
        grant = db.get(RecipientGrant, job.grant_id)
        document = db.get(Document, job.document_id)
        if (
            device is None
            or grant is None
            or document is None
            or device.is_revoked
            or grant.is_revoked
            or not document.is_enabled
            or device.grant_id != grant.id
            or device.document_id != document.id
            or grant.document_id != document.id
            or ensure_utc(device.access_expires_at) != ensure_utc(job.expected_access_expires_at)
        ):
            job.status = "cancelled"
            job.processing_at = None
            job.last_error = "Authorization or expiry changed; scheduled event is stale."
            db.commit()
            return

        expiry = ensure_utc(device.access_expires_at)
        if job.notification_type in ("ACCESS_EXPIRING_10M", "ACCESS_EXPIRING_5M") and now >= expiry:
            job.status = "cancelled"
            job.processing_at = None
            job.last_error = "Expiry warning was no longer timely."
            db.commit()
            return
        if job.notification_type in ("ACCESS_EXPIRED", "ACCESS_EXPIRED_DAILY") and now < expiry:
            job.status = "cancelled"
            job.processing_at = None
            job.last_error = "Access was renewed before the expiry event."
            db.commit()
            return

        title, body = _notification_copy(job, document)
        notification = db.get(AppNotification, job.app_notification_id) if job.app_notification_id else None
        if notification is None:
            notification = AppNotification(
                recipient_role="RECIPIENT",
                recipient_id=grant.id,
                notification_type=job.notification_type,
                title=title,
                body=body,
                related_id=document.id,
                is_read=False,
                created_at=now,
            )
            db.add(notification)
            db.flush()
            job.app_notification_id = notification.id
            db.commit()

        # Persist the next daily reminder independently of transient FCM availability.
        if job.notification_type in ("ACCESS_EXPIRED", "ACCESS_EXPIRED_DAILY"):
            _schedule_daily_reminder(db, job, now)
            db.commit()

        sent = send_notification_to_grant(
            grant.id,
            title=notification.title,
            body=notification.body,
            notification_type=notification.notification_type,
            related_id=notification.related_id,
            settings=settings,
            notification_id=notification.id,
        )
        if sent < 1:
            raise RuntimeError("FCM delivery unavailable or no registered device token.")

        job.status = "sent"
        job.processing_at = None
        job.last_error = None
        db.commit()


def process_due_notifications_once() -> int:
    now = datetime.now(timezone.utc)
    ids = _claim_due_jobs(now)
    settings = get_settings()
    for job_id in ids:
        try:
            _process_job(job_id, settings)
        except Exception:
            with SessionLocal() as db:
                job = db.get(ScheduledAccessNotification, job_id)
                if job is not None and job.status == "processing":
                    job.attempts += 1
                    delay = min(60 * (2 ** min(job.attempts, 6)), 3600)
                    job.scheduled_at = datetime.now(timezone.utc) + timedelta(seconds=delay)
                    job.processing_at = None
                    job.status = "pending"
                    job.last_error = "FCM delivery failed; retry scheduled."
                    db.commit()
    return len(ids)



def seed_missing_expiry_jobs() -> int:
    """Backfill expiry schedules for device grants that existed before worker deployment."""
    now = datetime.now(timezone.utc)
    created = 0
    schedule = (
        ("ACCESS_EXPIRING_10M", timedelta(minutes=10)),
        ("ACCESS_EXPIRING_5M", timedelta(minutes=5)),
        ("ACCESS_EXPIRED", timedelta(0)),
    )
    with SessionLocal() as db:
        rows = db.execute(
            select(DeviceBinding, RecipientGrant, Document)
            .join(RecipientGrant, RecipientGrant.id == DeviceBinding.grant_id)
            .join(Document, Document.id == RecipientGrant.document_id)
            .where(
                DeviceBinding.is_revoked.is_(False),
                RecipientGrant.is_revoked.is_(False),
                Document.is_enabled.is_(True),
            )
        ).all()
        for device, grant, document in rows:
            expiry = ensure_utc(device.access_expires_at)
            for notification_type, offset in schedule:
                scheduled_at = expiry - offset
                # Backfill only still-timely warnings. Never send a stale "10 minutes"
                # or "5 minutes" warning immediately after the worker is first deployed.
                if notification_type != "ACCESS_EXPIRED" and scheduled_at <= now:
                    continue
                if notification_type == "ACCESS_EXPIRED":
                    scheduled_at = max(now, expiry)
                dedupe_key = f"{device.id}:{expiry.isoformat()}:{notification_type}"
                if db.scalar(select(ScheduledAccessNotification.id).where(
                    ScheduledAccessNotification.dedupe_key == dedupe_key
                )):
                    continue
                db.add(
                    ScheduledAccessNotification(
                        grant_id=grant.id,
                        device_id=device.id,
                        document_id=document.id,
                        notification_type=notification_type,
                        dedupe_key=dedupe_key,
                        expected_access_expires_at=expiry,
                        scheduled_at=scheduled_at,
                        status="pending",
                        attempts=0,
                        created_at=now,
                    )
                )
                created += 1
        db.commit()
    return created


def run_forever() -> None:
    seed_missing_expiry_jobs()
    while True:
        process_due_notifications_once()
        time.sleep(POLL_SECONDS)


if __name__ == "__main__":
    run_forever()
