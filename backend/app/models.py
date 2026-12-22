from datetime import datetime, timezone
import uuid

from sqlalchemy import BigInteger, Boolean, CheckConstraint, DateTime, ForeignKey, Index, Integer, String, Text, UniqueConstraint, text
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database import Base


def utcnow() -> datetime:
    return datetime.now(timezone.utc)


class OwnerCredential(Base):
    __tablename__ = "owner_credentials"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    version: Mapped[int] = mapped_column(Integer, nullable=False, unique=True)
    password_hash: Mapped[str] = mapped_column(Text, nullable=False)
    mfa_secret_encrypted: Mapped[str | None] = mapped_column(Text, nullable=True)
    mfa_setup_expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    mfa_enabled: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    mfa_enabled_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    mfa_last_totp_counter: Mapped[int | None] = mapped_column(BigInteger, nullable=True)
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


class OwnerMfaRecoveryCode(Base):
    __tablename__ = "owner_mfa_recovery_codes"
    __table_args__ = (
        Index("ix_owner_mfa_recovery_credential_unused", "owner_credential_id", "used_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    owner_credential_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("owner_credentials.id", ondelete="CASCADE"), nullable=False, index=True
    )
    code_hash: Mapped[str] = mapped_column(String(64), nullable=False, unique=True)
    used_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class Folder(Base):
    __tablename__ = "folders"
    __table_args__ = (
        Index("ix_folders_created_at", "created_at"),
        Index("uq_folders_name_lower", text("lower(name)"), unique=True),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    name: Mapped[str] = mapped_column(String(80), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow, onupdate=utcnow)

    documents: Mapped[list["Document"]] = relationship(back_populates="folder")


class Document(Base):
    __tablename__ = "documents"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    folder_id: Mapped[str | None] = mapped_column(
        String(36), ForeignKey("folders.id", ondelete="SET NULL"), nullable=True, index=True
    )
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
    is_recipient_banned: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    recipient_banned_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    recipient_ban_reason: Mapped[str | None] = mapped_column(String(240), nullable=True)
    # Keeps a globally banned document bound to the exact key that must recover it.
    global_ban_recovery_fingerprint: Mapped[str | None] = mapped_column(String(64), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    activation_codes: Mapped[list["ActivationCode"]] = relationship(
        back_populates="document", cascade="all, delete-orphan"
    )
    device_bindings: Mapped[list["DeviceBinding"]] = relationship(
        back_populates="document", cascade="all, delete-orphan"
    )
    folder: Mapped["Folder | None"] = relationship(back_populates="documents")


class ActivationCode(Base):
    __tablename__ = "activation_codes"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
    code_hash: Mapped[str] = mapped_column(String(64), nullable=False, unique=True)
    activation_ref: Mapped[str] = mapped_column(String(24), nullable=False, unique=True)
    # Recovery codes are single-use and tied to the pre-ban signing-key identity.
    required_key_fingerprint: Mapped[str | None] = mapped_column(String(64), nullable=True)
    is_consumed: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    is_invalidated: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    consumed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    document: Mapped["Document"] = relationship(back_populates="activation_codes")
    device_binding: Mapped["DeviceBinding | None"] = relationship(
        back_populates="activation_code", uselist=False
    )


class DeviceAttestationChallenge(Base):
    __tablename__ = "device_attestation_challenges"
    __table_args__ = (
        Index("ix_device_attestation_challenge_activation_expiry", "activation_code_id", "expires_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    activation_code_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("activation_codes.id", ondelete="CASCADE"), nullable=False, index=True
    )
    challenge_hash: Mapped[str] = mapped_column(String(64), nullable=False, unique=True)
    is_consumed: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class DeviceBinding(Base):
    __tablename__ = "device_bindings"
    __table_args__ = (
        # A document may have historical revoked bindings, but only one live device grant.
        # The database constraint closes races between simultaneous activation requests.
        Index(
            "uq_device_bindings_one_active_per_document",
            "document_id",
            unique=True,
            postgresql_where=text("is_revoked = false"),
            sqlite_where=text("is_revoked = 0"),
        ),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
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
    # Existing pre-attestation approvals remain explicitly marked as legacy.
    key_attestation_status: Mapped[str] = mapped_column(String(24), nullable=False, default="LEGACY_TRUSTED")
    # Recovery grants stay unusable until a signed post-save confirmation succeeds.
    is_global_ban_recovery_pending: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    global_ban_recovery_confirmed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    revoked_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    is_document_banned: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    document_banned_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    document_ban_reason: Mapped[str | None] = mapped_column(String(240), nullable=True)
    last_seen_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    access_expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    document: Mapped["Document"] = relationship(back_populates="device_bindings")
    activation_code: Mapped["ActivationCode"] = relationship(back_populates="device_binding")
    challenges: Mapped[list["AuthChallenge"]] = relationship(
        back_populates="device", cascade="all, delete-orphan"
    )
    used_nonces: Mapped[list["UsedRequestNonce"]] = relationship(
        back_populates="device", cascade="all, delete-orphan"
    )


class AuthChallenge(Base):
    __tablename__ = "auth_challenges"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True
    )
    document_id: Mapped[str] = mapped_column(String(36), nullable=False)
    nonce_b64: Mapped[str] = mapped_column(String(96), nullable=False)
    is_used: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

    device: Mapped["DeviceBinding"] = relationship(back_populates="challenges")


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


class RenewalRequest(Base):
    __tablename__ = "renewal_requests"
    __table_args__ = (
        Index(
            "uq_renewal_one_pending_per_device",
            "device_id",
            unique=True,
            postgresql_where=text("status = 'pending'"),
            sqlite_where=text("status = 'pending'"),
        ),
        Index("ix_renewal_requests_status_deadline", "status", "decision_deadline"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True
    )
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="pending")
    requested_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    decision_deadline: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    decided_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    approved_until: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    decided_by_owner_session_id: Mapped[str | None] = mapped_column(
        String(36), ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True
    )


class VaultNotification(Base):
    __tablename__ = "vault_notifications"
    __table_args__ = (
        Index("ix_vault_notifications_audience_created", "audience", "created_at"),
        Index("ix_vault_notifications_device_created", "device_id", "created_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True
    )
    audience: Mapped[str] = mapped_column(String(12), nullable=False)
    notification_type: Mapped[str] = mapped_column(String(48), nullable=False)
    title: Mapped[str] = mapped_column(String(160), nullable=False)
    body: Mapped[str] = mapped_column(String(500), nullable=False)
    related_id: Mapped[str | None] = mapped_column(String(36), nullable=True)
    read_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class DocumentPreparation(Base):
    __tablename__ = "document_preparations"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, unique=True
    )
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="pending")
    total_pages: Mapped[int] = mapped_column(Integer, nullable=False)
    prepared_pages: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    attempt_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    worker_token: Mapped[str | None] = mapped_column(String(36), nullable=True)
    last_error: Mapped[str | None] = mapped_column(String(500), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class PreparedPage(Base):
    __tablename__ = "prepared_pages"
    __table_args__ = (
        UniqueConstraint("device_id", "page_number", name="uq_prepared_pages_device_page"),
        Index("ix_prepared_pages_document_device", "document_id", "device_id"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False, index=True
    )
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False, index=True
    )
    page_number: Mapped[int] = mapped_column(Integer, nullable=False)
    blob_key: Mapped[str] = mapped_column(String(255), nullable=False, unique=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)

class PreparedPageCleanup(Base):
    """Tracks encrypted page objects orphaned by a stale or revoked preparation worker."""

    __tablename__ = "prepared_page_cleanups"
    __table_args__ = (
        Index("ix_prepared_page_cleanups_device", "device_id"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    device_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("device_bindings.id", ondelete="CASCADE"), nullable=False
    )
    document_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("documents.id", ondelete="CASCADE"), nullable=False
    )
    blob_key: Mapped[str] = mapped_column(String(255), nullable=False, unique=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)


class SourceBlobCleanup(Base):
    """Durable exact-key intent for a source PDF written before its Document commit."""

    __tablename__ = "source_blob_cleanups"
    __table_args__ = (
        Index("ix_source_blob_cleanups_cleanup_after", "cleanup_after"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    blob_key: Mapped[str] = mapped_column(String(255), nullable=False, unique=True)
    attempt_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    cleanup_after: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    last_error_code: Mapped[str | None] = mapped_column(String(48), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow, onupdate=utcnow)


class LegacyGrantCopyCheckpoint(Base):
    """Durable journal and lease for non-transactional per-grant object copies."""

    __tablename__ = "legacy_grant_copy_checkpoints"
    __table_args__ = (
        CheckConstraint(
            "status IN ('planned', 'pending_upload', 'complete')",
            name="ck_legacy_grant_copy_checkpoint_status",
        ),
        CheckConstraint("attempt_count >= 0", name="ck_legacy_grant_copy_checkpoint_attempts"),
        UniqueConstraint("target_blob_key", name="uq_legacy_grant_copy_target_blob"),
        Index("ix_legacy_grant_copy_lease_expiry", "lease_expires_at"),
    )

    checkpoint_key: Mapped[str] = mapped_column(String(64), primary_key=True)
    legacy_document_id: Mapped[str] = mapped_column(String(36), nullable=False)
    legacy_grant_id: Mapped[str] = mapped_column(String(36), nullable=False)
    target_document_id: Mapped[str] = mapped_column(String(36), nullable=False)
    source_blob_key: Mapped[str] = mapped_column(String(255), nullable=False)
    target_blob_key: Mapped[str] = mapped_column(String(255), nullable=False)
    plan_fingerprint: Mapped[str] = mapped_column(String(64), nullable=False)
    status: Mapped[str] = mapped_column(String(24), nullable=False, default="planned")
    target_ciphertext_sha256: Mapped[str | None] = mapped_column(String(64), nullable=True)
    target_wrapped_dek_b64: Mapped[str | None] = mapped_column(Text, nullable=True)
    target_dek_nonce_b64: Mapped[str | None] = mapped_column(String(64), nullable=True)
    target_pdf_nonce_b64: Mapped[str | None] = mapped_column(String(64), nullable=True)
    lease_token: Mapped[str | None] = mapped_column(String(36), nullable=True)
    lease_expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    attempt_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    last_error_code: Mapped[str | None] = mapped_column(String(48), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow, onupdate=utcnow)
    completed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)


class LegacyGrantProvenance(Base):
    """Durable mapping archive for a verified legacy grant-to-document conversion."""

    __tablename__ = "legacy_grant_provenance"
    __table_args__ = (
        UniqueConstraint("target_document_id", name="uq_legacy_grant_provenance_target_document"),
        UniqueConstraint("target_blob_key", name="uq_legacy_grant_provenance_target_blob"),
        Index("ix_legacy_grant_provenance_batch", "migration_batch_id"),
        CheckConstraint(
            "length(source_schema_sha256) = 64 AND source_schema_sha256 = lower(source_schema_sha256)",
            name="ck_legacy_grant_provenance_source_schema_sha256",
        ),
        CheckConstraint(
            "length(source_snapshot_sha256) = 64 AND source_snapshot_sha256 = lower(source_snapshot_sha256)",
            name="ck_legacy_grant_provenance_source_snapshot_sha256",
        ),
        CheckConstraint(
            "length(mapping_plan_sha256) = 64 AND mapping_plan_sha256 = lower(mapping_plan_sha256)",
            name="ck_legacy_grant_provenance_mapping_plan_sha256",
        ),
        CheckConstraint(
            "length(target_ciphertext_sha256) = 64 AND target_ciphertext_sha256 = lower(target_ciphertext_sha256)",
            name="ck_legacy_grant_provenance_target_ciphertext_sha256",
        ),
    )

    legacy_grant_id: Mapped[str] = mapped_column(String(36), primary_key=True)
    legacy_document_id: Mapped[str] = mapped_column(String(36), nullable=False, index=True)
    target_document_id: Mapped[str] = mapped_column(String(36), nullable=False)
    source_blob_key: Mapped[str] = mapped_column(String(255), nullable=False)
    target_blob_key: Mapped[str] = mapped_column(String(255), nullable=False)
    migration_batch_id: Mapped[str] = mapped_column(String(36), nullable=False)
    source_revision: Mapped[str] = mapped_column(String(128), nullable=False)
    source_schema_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    source_snapshot_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    mapping_plan_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    target_ciphertext_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    verified_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)


class LegacyGrantProvenance(Base):
    """Durable mapping archive for a verified legacy grant-to-document conversion."""

    __tablename__ = "legacy_grant_provenance"
    __table_args__ = (
        UniqueConstraint("target_document_id", name="uq_legacy_grant_provenance_target_document"),
        UniqueConstraint("target_blob_key", name="uq_legacy_grant_provenance_target_blob"),
        Index("ix_legacy_grant_provenance_batch", "migration_batch_id"),
        CheckConstraint(
            "length(source_schema_sha256) = 64 AND source_schema_sha256 = lower(source_schema_sha256)",
            name="ck_legacy_grant_provenance_source_schema_sha256",
        ),
        CheckConstraint(
            "length(source_snapshot_sha256) = 64 AND source_snapshot_sha256 = lower(source_snapshot_sha256)",
            name="ck_legacy_grant_provenance_source_snapshot_sha256",
        ),
        CheckConstraint(
            "length(mapping_plan_sha256) = 64 AND mapping_plan_sha256 = lower(mapping_plan_sha256)",
            name="ck_legacy_grant_provenance_mapping_plan_sha256",
        ),
        CheckConstraint(
            "length(target_ciphertext_sha256) = 64 AND target_ciphertext_sha256 = lower(target_ciphertext_sha256)",
            name="ck_legacy_grant_provenance_target_ciphertext_sha256",
        ),
    )

    legacy_grant_id: Mapped[str] = mapped_column(String(36), primary_key=True)
    legacy_document_id: Mapped[str] = mapped_column(String(36), nullable=False, index=True)
    target_document_id: Mapped[str] = mapped_column(String(36), nullable=False)
    source_blob_key: Mapped[str] = mapped_column(String(255), nullable=False)
    target_blob_key: Mapped[str] = mapped_column(String(255), nullable=False)
    migration_batch_id: Mapped[str] = mapped_column(String(36), nullable=False)
    source_revision: Mapped[str] = mapped_column(String(128), nullable=False)
    source_schema_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    source_snapshot_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    mapping_plan_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    target_ciphertext_sha256: Mapped[str] = mapped_column(String(64), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    verified_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)


class StorageQuotaLock(Base):
    """Serializes managed-object writes and caches a short-lived storage inventory."""

    __tablename__ = "storage_quota_locks"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    managed_bytes: Mapped[int] = mapped_column(BigInteger, nullable=False, default=0)
    last_reconciled_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow, onupdate=utcnow)



class GlobalDeviceBan(Base):
    """Owner-controlled device-key ban, independent of any single document grant."""

    __tablename__ = "global_device_bans"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    key_fingerprint: Mapped[str] = mapped_column(String(64), nullable=False, unique=True, index=True)
    reason: Mapped[str] = mapped_column(String(240), nullable=False, default="Owner security policy")
    banned_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
    unbanned_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    banned_by_owner_session_id: Mapped[str | None] = mapped_column(String(36), ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True)


class AccessEvent(Base):
    """Low-sensitivity snapshot of a Recipient device activation or document open."""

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


class SecurityAuditEvent(Base):
    """Minimal Owner-attributed audit record for security-policy changes."""

    __tablename__ = "security_audit_events"
    __table_args__ = (
        Index("ix_security_audit_events_created_at", "created_at"),
        Index("ix_security_audit_events_subject", "subject_type", "subject_id"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    event_type: Mapped[str] = mapped_column(String(48), nullable=False)
    subject_type: Mapped[str] = mapped_column(String(24), nullable=False)
    subject_id: Mapped[str] = mapped_column(String(36), nullable=False)
    key_fingerprint: Mapped[str | None] = mapped_column(String(64), nullable=True)
    reason: Mapped[str] = mapped_column(String(240), nullable=False)
    owner_session_id: Mapped[str | None] = mapped_column(
        String(36), ForeignKey("owner_sessions.id", ondelete="SET NULL"), nullable=True
    )
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=utcnow)
