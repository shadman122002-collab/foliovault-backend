from datetime import datetime, timedelta, timezone
import uuid

from sqlalchemy import Boolean, DateTime, ForeignKey, Index, Integer, String, Text, UniqueConstraint, text
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database import Base


def utcnow() -> datetime:
    return datetime.now(timezone.utc)


def default_access_expiry() -> datetime:
    return utcnow() + timedelta(hours=24)


class OwnerCredential(Base):
    __tablename__ = "owner_credentials"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    version: Mapped[int] = mapped_column(Integer, nullable=False, unique=True)
    password_hash: Mapped[str] = mapped_column(Text, nullable=False)
    is_active: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    revoked_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)

    sessions: Mapped[list["OwnerSession"]] = relationship(
        back_populates="credential", cascade="all, delete-orphan"
    )


class OwnerSession(Base):
    __tablename__ = "owner_sessions"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    credential_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("owner_credentials.id", ondelete="CASCADE"), nullable=False, index=True
    )
    token_hash: Mapped[str] = mapped_column(String(64), nullable=False, unique=True)
    is_revoked: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    credential: Mapped["OwnerCredential"] = relationship(back_populates="sessions")


class Folder(Base):
    __tablename__ = "folders"
    __table_args__ = (UniqueConstraint("name", name="uq_folders_name"),)

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    name: Mapped[str] = mapped_column(String(180), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    documents: Mapped[list["Document"]] = relationship(back_populates="folder")


class Document(Base):
    __tablename__ = "documents"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    folder_id: Mapped[str | None] = mapped_column(String(36), ForeignKey("folders.id", ondelete="SET NULL"), nullable=True, index=True)
    title: Mapped[str] = mapped_column(String(180), nullable=False)
    recipient_label: Mapped[str] = mapped_column(String(120), nullable=False)
    owner_note: Mapped[str] = mapped_column(String(500), nullable=False, default="")
    blob_key: Mapped[str] = mapped_column(String(255), nullable=False)
    wrapped_dek_b64: Mapped[str] = mapped_column(Text, nullable=False)
    dek_nonce_b64: Mapped[str] = mapped_column(String(64), nullable=False)
    pdf_nonce_b64: Mapped[str] = mapped_column(String(64), nullable=False)
    file_size_bytes: Mapped[int] = mapped_column(Integer, nullable=False)
    page_count: Mapped[int] = mapped_column(Integer, nullable=False)
    plaintext_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    is_enabled: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    folder: Mapped["Folder | None"] = relationship(back_populates="documents")
    recipient_grants: Mapped[list["RecipientGrant"]] = relationship(back_populates="document", cascade="all, delete-orphan")
    activation_codes: Mapped[list["ActivationCode"]] = relationship(back_populates="document", cascade="all, delete-orphan")
    device_bindings: Mapped[list["DeviceBinding"]] = relationship(
        back_populates="document", cascade="all, delete-orphan"
    )


class RecipientGrant(Base):
    __tablename__ = "recipient_grants"
    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    document_id: Mapped[str] = mapped_column(String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True)
    recipient_label: Mapped[str] = mapped_column(String(120), nullable=False)
    is_revoked: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    revoked_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    document: Mapped["Document"] = relationship(back_populates="recipient_grants")
    activation_codes: Mapped[list["ActivationCode"]] = relationship(back_populates="grant")
    device_bindings: Mapped[list["DeviceBinding"]] = relationship(back_populates="grant")
    challenges: Mapped[list["AuthChallenge"]] = relationship(back_populates="grant")


class ActivationCode(Base):
    __tablename__ = "activation_codes"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
    grant_id: Mapped[str] = mapped_column(String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True)
    code_hash: Mapped[str] = mapped_column(String(64), nullable=False, unique=True)
    activation_ref: Mapped[str] = mapped_column(String(24), nullable=False, unique=True)
    is_consumed: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    is_invalidated: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    consumed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    document: Mapped["Document"] = relationship(back_populates="activation_codes")
    grant: Mapped["RecipientGrant"] = relationship(back_populates="activation_codes")
    device_binding: Mapped["DeviceBinding | None"] = relationship(
        back_populates="activation_code", uselist=False
    )


class DeviceBinding(Base):
    __tablename__ = "device_bindings"
    __table_args__ = (
        # A document may have historical revoked bindings, but only one live device grant.
        # The database constraint closes races between simultaneous activation requests.
        Index(
            "uq_device_bindings_one_active_per_grant",
            "grant_id",
            unique=True,
            postgresql_where=text("is_revoked = false"),
            sqlite_where=text("is_revoked = 0"),
        ),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
    grant_id: Mapped[str] = mapped_column(String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True)
    activation_code_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("activation_codes.id", ondelete="CASCADE"), nullable=False, unique=True
    )
    activation_ref: Mapped[str] = mapped_column(String(24), nullable=False)
    public_key_spki_b64: Mapped[str] = mapped_column(Text, nullable=False)
    key_fingerprint: Mapped[str] = mapped_column(String(64), nullable=False)
    key_algorithm: Mapped[str] = mapped_column(String(48), nullable=False)
    key_security_level: Mapped[str] = mapped_column(String(24), nullable=False, default="UNKNOWN")
    device_label: Mapped[str] = mapped_column(String(120), nullable=False)
    is_revoked: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    revoked_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    last_seen_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    access_expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=default_access_expiry)

    document: Mapped["Document"] = relationship(back_populates="device_bindings")
    grant: Mapped["RecipientGrant"] = relationship(back_populates="device_bindings")
    activation_code: Mapped["ActivationCode"] = relationship(back_populates="device_binding")
    challenges: Mapped[list["AuthChallenge"]] = relationship(
        back_populates="device", cascade="all, delete-orphan"
    )
    used_nonces: Mapped[list["UsedRequestNonce"]] = relationship(
        back_populates="device", cascade="all, delete-orphan"
    )


class PdfPreparation(Base):
    """Server-side full-document render readiness, scoped to one grant and approved device."""

    __tablename__ = "pdf_preparations"
    __table_args__ = (
        UniqueConstraint(
            "document_id",
            "grant_id",
            "device_id",
            name="uq_pdf_preparation_grant_device",
        ),
        Index("ix_pdf_preparation_status_updated", "status", "updated_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
    grant_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True
    )
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True
    )
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="queued")
    page_count: Mapped[int] = mapped_column(Integer, nullable=False)
    pages_ready: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    error_code: Mapped[str | None] = mapped_column(String(64), nullable=True)
    error_message: Mapped[str | None] = mapped_column(String(300), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class AuthChallenge(Base):
    __tablename__ = "auth_challenges"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True
    )
    document_id: Mapped[str] = mapped_column(String(36), nullable=False)
    grant_id: Mapped[str] = mapped_column(String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True)
    nonce_b64: Mapped[str] = mapped_column(String(96), nullable=False)
    is_used: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    device: Mapped["DeviceBinding"] = relationship(back_populates="challenges")
    grant: Mapped["RecipientGrant"] = relationship(back_populates="challenges")


class UsedRequestNonce(Base):
    __tablename__ = "used_request_nonces"
    __table_args__ = (
        UniqueConstraint("device_id", "nonce", name="uq_used_request_nonces_device_nonce"),
        Index("ix_used_request_nonces_expires_at", "expires_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False
    )
    nonce: Mapped[str] = mapped_column(String(128), nullable=False)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    device: Mapped["DeviceBinding"] = relationship(back_populates="used_nonces")



class AccessEvent(Base):
    """Minimal access audit events; snapshots remain after a document is deleted."""

    __tablename__ = "access_events"
    __table_args__ = (
        Index("ix_access_events_created_at", "created_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    document_id: Mapped[str | None] = mapped_column(String(36), nullable=True)
    document_title: Mapped[str] = mapped_column(String(180), nullable=False)
    recipient_label: Mapped[str | None] = mapped_column(String(120), nullable=True)
    event_type: Mapped[str] = mapped_column(String(48), nullable=False)
    device_id: Mapped[str | None] = mapped_column(String(36), nullable=True)
    device_label: Mapped[str | None] = mapped_column(String(120), nullable=True)
    activation_ref: Mapped[str | None] = mapped_column(String(24), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class RenewalRequest(Base):
    __tablename__ = "renewal_requests"
    __table_args__ = (Index("ix_renewal_requests_status_created", "status", "requested_at"),)

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    grant_id: Mapped[str] = mapped_column(String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True)
    device_id: Mapped[str] = mapped_column(String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="PENDING")
    requested_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    decided_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    decided_by: Mapped[str | None] = mapped_column(String(16), nullable=True)


class AppNotification(Base):
    __tablename__ = "app_notifications"
    __table_args__ = (Index("ix_app_notifications_recipient_created", "recipient_role", "created_at"),)

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    recipient_role: Mapped[str] = mapped_column(String(16), nullable=False)
    recipient_id: Mapped[str | None] = mapped_column(String(36), nullable=True, index=True)
    notification_type: Mapped[str] = mapped_column(String(48), nullable=False)
    title: Mapped[str] = mapped_column(String(180), nullable=False)
    body: Mapped[str] = mapped_column(String(500), nullable=False)
    related_id: Mapped[str | None] = mapped_column(String(36), nullable=True)
    is_read: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class FcmDeviceToken(Base):
    """Encrypted FCM token bound to exactly one approved recipient device."""

    __tablename__ = "fcm_device_tokens"
    __table_args__ = (
        UniqueConstraint("device_id", name="uq_fcm_device_tokens_device"),
        Index("ix_fcm_device_tokens_grant", "grant_id"),
        Index("ix_fcm_device_tokens_digest", "token_digest"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False
    )
    grant_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False
    )
    token_ciphertext_b64: Mapped[str] = mapped_column(Text, nullable=False)
    token_nonce_b64: Mapped[str] = mapped_column(String(24), nullable=False)
    token_digest: Mapped[str] = mapped_column(String(64), nullable=False)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)



class ScheduledAccessNotification(Base):
    """Durable per-device expiry notification job with a unique dedupe key."""

    __tablename__ = "scheduled_access_notifications"
    __table_args__ = (
        UniqueConstraint("dedupe_key", name="uq_scheduled_access_notifications_dedupe"),
        Index("ix_scheduled_access_notifications_due", "status", "scheduled_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    grant_id: Mapped[str] = mapped_column(String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True)
    device_id: Mapped[str] = mapped_column(String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True)
    document_id: Mapped[str] = mapped_column(String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True)
    notification_type: Mapped[str] = mapped_column(String(48), nullable=False)
    dedupe_key: Mapped[str] = mapped_column(String(180), nullable=False)
    expected_access_expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    scheduled_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="pending")
    attempts: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    processing_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    app_notification_id: Mapped[str | None] = mapped_column(String(36), nullable=True)
    last_error: Mapped[str | None] = mapped_column(String(300), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)





class OwnerFcmToken(Base):
    """Encrypted FCM token registered by the authenticated Owner app installation."""

    __tablename__ = "owner_fcm_tokens"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    token_ciphertext_b64: Mapped[str] = mapped_column(Text, nullable=False)
    token_nonce_b64: Mapped[str] = mapped_column(String(24), nullable=False)
    token_digest: Mapped[str] = mapped_column(String(64), nullable=False, unique=True)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)





class ReaderPresence(Base):
    """Heartbeat state for a protected PDF reader session on an approved device."""

    __tablename__ = "reader_presence"

    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), primary_key=True
    )
    grant_id: Mapped[str] = mapped_column(String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True)
    document_id: Mapped[str] = mapped_column(String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True)
    session_id: Mapped[str] = mapped_column(String(36), nullable=False)
    is_reading: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    last_heartbeat_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


