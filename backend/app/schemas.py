from datetime import datetime
from typing import Annotated, Literal
from pydantic import BaseModel, Field


KeySecurityLevel = Literal["STRONGBOX", "TEE", "SOFTWARE", "UNKNOWN"]


class HealthResponse(BaseModel):
    status: str
    storage_backend: str
    server_time: datetime
    server_epoch_seconds: int


class OwnerStorageInventoryResponse(BaseModel):
    source_object_count: int
    source_bytes: int
    prepared_page_object_count: int
    prepared_page_bytes: int
    total_object_count: int
    total_bytes: int
    measured_at: datetime


class OwnerAccessEventItem(BaseModel):
    event_id: str
    event_type: str
    document_id: str | None
    document_title: str
    recipient_label: str | None
    device_id: str | None
    device_label: str | None
    activation_ref: str | None
    created_at: datetime


class OwnerAccessHistoryResponse(BaseModel):
    total_count: int
    events: list[OwnerAccessEventItem]


class OwnerAccessHistoryClearResponse(BaseModel):
    status: str
    deleted_count: int


class SecurityAuditEventItem(BaseModel):
    id: str
    event_type: str
    subject_type: str
    subject_id: str
    key_fingerprint: str | None = None
    reason: str
    created_at: datetime


class OwnerLoginRequest(BaseModel):
    passphrase: str = Field(..., min_length=8, max_length=256)
    mfa_code: str | None = Field(default=None, min_length=6, max_length=32)
    turnstile_token: str | None = Field(default=None, min_length=1, max_length=2048)


class OwnerMfaEnrollRequest(BaseModel):
    passphrase: str = Field(..., min_length=8, max_length=256)
    bootstrap_secret: str = Field(..., min_length=32, max_length=256)


class OwnerMfaEnrollResponse(BaseModel):
    secret_base32: str
    otpauth_uri: str
    expires_at: datetime


class OwnerMfaConfirmRequest(BaseModel):
    passphrase: str = Field(..., min_length=8, max_length=256)
    totp_code: str = Field(..., min_length=6, max_length=6, pattern=r"^[0-9]{6}$")


class OwnerMfaConfirmResponse(BaseModel):
    enabled_at: datetime
    recovery_codes: list[str]


class OwnerSessionResponse(BaseModel):
    session_token: str
    expires_at: datetime
    credential_version: int


class OwnerRotateRequest(BaseModel):
    current_passphrase: str = Field(..., min_length=8, max_length=256)
    new_passphrase: str = Field(..., min_length=14, max_length=256)


class OwnerActionResponse(BaseModel):
    status: str
    revoked_sessions: int = 0
    credential_version: int | None = None
    affected_records: int = 0


class GlobalDeviceBanItem(BaseModel):
    key_fingerprint: str
    reason: str
    banned_at: datetime
    recovery_document_count: int


class DeviceSummary(BaseModel):
    device_id: str
    activation_ref: str
    key_fingerprint: str
    key_algorithm: str
    key_security_level: KeySecurityLevel
    device_label: str
    is_revoked: bool
    is_document_banned: bool = False
    is_global_device_banned: bool = False
    revoked_at: datetime | None
    last_seen_at: datetime | None
    created_at: datetime


class ActivationStatusSummary(BaseModel):
    activation_ref: str
    is_consumed: bool
    is_invalidated: bool
    consumed_at: datetime | None
    expires_at: datetime


class OwnerDocumentItem(BaseModel):
    document_id: str
    title: str
    recipient_label: str
    folder_id: str | None = None
    folder_name: str | None = None
    owner_note: str
    file_size_bytes: int
    page_count: int
    is_enabled: bool
    created_at: datetime
    latest_activation: ActivationStatusSummary | None
    bound_devices: list[DeviceSummary]


class OwnerDocumentUploadResponse(BaseModel):
    document_id: str
    title: str
    recipient_label: str
    folder_id: str | None = None
    folder_name: str | None = None
    file_size_bytes: int
    page_count: int
    is_enabled: bool
    created_at: datetime


class GenerateActivationCodeResponse(BaseModel):
    document_id: str
    activation_ref: str
    activation_code: str
    expires_at: datetime


class UpdateDocumentAccessRequest(BaseModel):
    is_enabled: bool


class ActivationAttestationChallengeRequest(BaseModel):
    activation_code: str = Field(..., min_length=8, max_length=32)
    public_key_spki_b64: str | None = Field(default=None, min_length=40, max_length=2048)
    installation_identity_hash: str | None = Field(default=None, min_length=64, max_length=64)
    turnstile_token: str | None = Field(default=None, min_length=1, max_length=2048)


class ActivationAttestationChallengeResponse(BaseModel):
    required: bool
    proof_only: bool = False
    challenge_id: str | None = None
    challenge_b64: str | None = None
    expires_at: datetime | None = None


class ActivateRequest(BaseModel):
    activation_code: str = Field(..., min_length=8, max_length=32)
    public_key_spki_b64: str = Field(..., min_length=40, max_length=2048)
    turnstile_token: str | None = Field(default=None, min_length=1, max_length=2048)
    key_algorithm: str = Field(default="EC_P256_SHA256", min_length=3, max_length=48)
    key_security_level: KeySecurityLevel = "UNKNOWN"
    device_label: str = Field(..., min_length=2, max_length=120)
    installation_identity_hash: str | None = Field(default=None, min_length=64, max_length=64)
    attestation_challenge_id: str | None = Field(default=None, min_length=36, max_length=36)
    attestation_challenge_b64: str | None = Field(default=None, min_length=40, max_length=64)
    attestation_certificate_chain_b64: list[Annotated[str, Field(min_length=1, max_length=20_000)]] = Field(default_factory=list, max_length=8)
    attestation_proof_signature_b64: str | None = Field(default=None, min_length=40, max_length=256)


class GlobalDeviceBanRequest(BaseModel):
    key_fingerprint: str = Field(..., min_length=16, max_length=64)
    installation_identity_hash: str | None = Field(default=None, min_length=64, max_length=64)


class InstallationPolicyStatusRequest(BaseModel):
    installation_identity_hash: str = Field(..., min_length=64, max_length=64)


class InstallationPolicyStatusResponse(BaseModel):
    is_global_device_banned: bool


class DocumentMetaResponse(BaseModel):
    document_id: str
    title: str
    recipient_label: str
    folder_id: str | None = None
    folder_name: str | None = None
    owner_note: str
    file_size_bytes: int
    page_count: int
    activation_ref: str
    is_enabled: bool
    created_at: datetime
    server_epoch_seconds: int | None = None


class ActivateResponse(BaseModel):
    device_id: str
    activation_ref: str
    key_fingerprint: str
    key_security_level: KeySecurityLevel
    access_token: str
    token_expires_at: datetime
    global_ban_recovery_pending: bool = False
    document: DocumentMetaResponse


class ChallengeRequest(BaseModel):
    device_id: str = Field(..., min_length=10, max_length=64)
    document_id: str = Field(..., min_length=10, max_length=64)


class ChallengeResponse(BaseModel):
    nonce_id: str
    nonce_b64: str
    expires_at: datetime


class TokenExchangeRequest(BaseModel):
    device_id: str = Field(..., min_length=10, max_length=64)
    document_id: str = Field(..., min_length=10, max_length=64)
    nonce_id: str = Field(..., min_length=10, max_length=64)
    timestamp_iso: str = Field(..., min_length=16, max_length=64)
    signature_b64: str = Field(..., min_length=32, max_length=1024)


class TokenExchangeResponse(BaseModel):
    access_token: str
    token_expires_at: datetime
    activation_ref: str
    global_ban_recovery_confirmed: bool = False
    document: DocumentMetaResponse


class ChatMessagePreview(BaseModel):
    id: str
    sender_role: Literal["owner", "recipient"]
    sender_label: str
    body: str
    moderation_status: str
    created_at: datetime


class ChatRequestItem(BaseModel):
    id: str
    conversation_id: str
    sender_role: Literal["owner", "recipient"]
    status: Literal["pending", "accepted", "rejected"]
    created_at: datetime
    initial_message: ChatMessagePreview | None = None


class ChatConversationItem(BaseModel):
    id: str
    document_id: str
    document_title: str
    recipient_label: str
    status: str
    last_message: ChatMessagePreview | None = None
    unread_count: int = 0
    is_closed: bool = False
    closed_by_role: Literal["owner", "recipient"] | None = None
    blocked_by_owner: bool = False
    blocked_by_recipient: bool = False
    updated_at: datetime


class ChatMessageItem(BaseModel):
    id: str
    sender_role: Literal["owner", "recipient"]
    sender_label: str
    body: str
    moderation_status: str
    moderation_reason: str | None = None
    created_at: datetime
    read_at: datetime | None = None


class ChatRequestCreate(BaseModel):
    initial_message: str = Field(..., min_length=1, max_length=2000)


class ChatMessageCreate(BaseModel):
    body: str = Field(..., min_length=1, max_length=2000)


class ChatPresenceResponse(BaseModel):
    owner_online: bool
    recipient_online: bool
    owner_last_active_at: datetime | None
    recipient_last_active_at: datetime | None
    online_window_seconds: int = 120


class ChatInboxResponse(BaseModel):
    conversations: list[ChatConversationItem]


class ChatTimelineResponse(BaseModel):
    conversation_id: str
    request_status: str | None = None
    messages: list[ChatMessageItem]
    requests: list[ChatRequestItem]
    presence: ChatPresenceResponse
    is_closed: bool = False
    closed_by_role: Literal["owner", "recipient"] | None = None
    blocked_by_owner: bool = False
    blocked_by_recipient: bool = False


class ChatConversationStateResponse(BaseModel):
    conversation_id: str
    is_closed: bool
    closed_by_role: Literal["owner", "recipient"] | None = None
    closed_at: datetime | None = None
    blocked_by_owner: bool = False
    blocked_by_recipient: bool = False


class ChatReportCreate(BaseModel):
    message_id: str | None = Field(default=None, min_length=10, max_length=64)
    category: Literal["harassment", "threat", "spam", "suspicious_link", "impersonation", "other"]
    details: str = Field(default="", max_length=1000)


class ChatReportReview(BaseModel):
    decision: Literal["dismiss", "hide_message", "block_conversation"]
    review_note: str = Field(default="", max_length=500)


class ChatReportItem(BaseModel):
    id: str
    conversation_id: str
    document_id: str
    document_title: str
    recipient_label: str
    message_id: str | None = None
    message_body: str | None = None
    reporter_role: Literal["owner", "recipient"]
    category: str
    details: str
    status: Literal["open", "resolved", "dismissed"]
    created_at: datetime
    reviewed_at: datetime | None = None
    review_note: str = ""


class ChatReportInboxResponse(BaseModel):
    reports: list[ChatReportItem]


class ChatMessageSendResponse(BaseModel):
    message: ChatMessageItem


class RenewalRequestItem(BaseModel):
    id: str
    document_id: str
    document_title: str
    recipient_label: str
    device_id: str
    device_label: str
    key_fingerprint: str
    status: Literal["pending", "approved", "denied", "expired", "cancelled"]
    requested_at: datetime
    decision_deadline: datetime
    decided_at: datetime | None = None
    approved_until: datetime | None = None


class VaultNotificationItem(BaseModel):
    id: str
    device_id: str
    audience: Literal["owner", "recipient"]
    notification_type: str
    title: str
    body: str
    related_id: str | None = None
    is_read: bool
    created_at: datetime


class VaultNotificationInbox(BaseModel):
    items: list[VaultNotificationItem]


class DocumentPreparationStatus(BaseModel):
    document_id: str
    status: Literal["pending", "processing", "ready", "failed", "cancelled"]
    total_pages: int
    prepared_pages: int
    progress_percent: int
    last_error: str | None = None
    updated_at: datetime
