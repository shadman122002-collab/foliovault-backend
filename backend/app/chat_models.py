"""FolioVault chat persistence models.

Import this module from Alembic env.py so the tables are included in metadata.
Authorization is enforced by API dependencies; these rows do not grant document access.
"""
from datetime import datetime, timezone
import uuid

from sqlalchemy import Boolean, DateTime, ForeignKey, Index, Integer, String, Text, UniqueConstraint
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database import Base


def chat_utcnow() -> datetime:
    return datetime.now(timezone.utc)


class ChatConversation(Base):
    __tablename__ = "chat_conversations"
    __table_args__ = (
        UniqueConstraint("grant_id", name="uq_chat_conversations_grant"),
        Index("ix_chat_conversations_updated_at", "updated_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    grant_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False
    )
    is_closed: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    owner_last_active_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    recipient_last_active_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)

    messages: Mapped[list["ChatMessage"]] = relationship(
        back_populates="conversation", cascade="all, delete-orphan"
    )
    requests: Mapped[list["ChatMessageRequest"]] = relationship(
        back_populates="conversation", cascade="all, delete-orphan"
    )


class ChatMessageRequest(Base):
    __tablename__ = "chat_message_requests"
    __table_args__ = (
        Index("ix_chat_message_requests_grant_status", "grant_id", "status"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    conversation_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False, index=True
    )
    grant_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False, index=True
    )
    status: Mapped[str] = mapped_column(String(16), nullable=False, default="pending")
    initial_message: Mapped[str] = mapped_column(String(2000), nullable=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)
    decided_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)

    conversation: Mapped["ChatConversation"] = relationship(back_populates="requests")


class ChatMessage(Base):
    __tablename__ = "chat_messages"
    __table_args__ = (
        Index("ix_chat_messages_conversation_created", "conversation_id", "created_at"),
        Index("ix_chat_messages_moderation_status", "moderation_status"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    conversation_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("chat_conversations.id", ondelete="CASCADE"), nullable=False, index=True
    )
    message_request_id: Mapped[str | None] = mapped_column(
        String(36), ForeignKey("chat_message_requests.id", ondelete="SET NULL"), nullable=True, index=True
    )
    sender_role: Mapped[str] = mapped_column(String(16), nullable=False)  # owner | recipient
    sender_label: Mapped[str] = mapped_column(String(120), nullable=False)  # Matches recipient label limit
    body: Mapped[str | None] = mapped_column(Text, nullable=True)
    moderation_status: Mapped[str] = mapped_column(String(24), nullable=False, default="pending_review")
    moderation_reason: Mapped[str | None] = mapped_column(String(120), nullable=True)
    is_deleted: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)
    edited_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    read_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)

    conversation: Mapped["ChatConversation"] = relationship(back_populates="messages")


class DevicePolicyState(Base):
    """Global Recipient language-policy strikes and app-wide ban keyed to one registered public key."""

    __tablename__ = "device_policy_states"
    __table_args__ = (
        UniqueConstraint("key_fingerprint", name="uq_device_policy_key_fingerprint"),
        Index("ix_device_policy_ban", "key_fingerprint", "permanently_banned"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    key_fingerprint: Mapped[str] = mapped_column(String(64), nullable=False)
    violation_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    permanently_banned: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    last_violation_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)


class ChatModerationState(Base):
    """Per-grant strikes; recipient violations can also establish a key-bound app ban."""

    __tablename__ = "chat_moderation_states"
    __table_args__ = (
        UniqueConstraint("grant_id", "sender_role", name="uq_chat_moderation_grant_role"),
        Index("ix_chat_moderation_states_grant", "grant_id"),
        Index("ix_chat_moderation_device_ban", "device_key_fingerprint", "permanently_banned"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    grant_id: Mapped[str] = mapped_column(
        String(36), ForeignKey("recipient_grants.id", ondelete="CASCADE"), nullable=False
    )
    sender_role: Mapped[str] = mapped_column(String(16), nullable=False)
    violation_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    permanently_banned: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    device_key_fingerprint: Mapped[str | None] = mapped_column(String(64), nullable=True)
    last_violation_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)


class CapturePolicyState(Base):
    """Server-persisted capture-event escalation tied to a registered public-key fingerprint."""

    __tablename__ = "capture_policy_states"
    __table_args__ = (
        UniqueConstraint("key_fingerprint", name="uq_capture_policy_key_fingerprint"),
        Index("ix_capture_policy_ban", "key_fingerprint", "permanently_banned", "temporary_banned_until"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    key_fingerprint: Mapped[str] = mapped_column(String(64), nullable=False)
    capture_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    temporary_banned_until: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    permanently_banned: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    last_capture_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=chat_utcnow)
