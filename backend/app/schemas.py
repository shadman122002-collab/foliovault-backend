from datetime import datetime
from typing import Literal
from pydantic import BaseModel, Field


KeySecurityLevel = Literal["STRONGBOX", "TEE", "SOFTWARE", "UNKNOWN"]


class HealthResponse(BaseModel):
    status: str
    storage_backend: str
    server_time: datetime
    server_epoch_seconds: int


class OwnerLoginRequest(BaseModel):
    passphrase: str = Field(..., min_length=8, max_length=256)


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


class DeviceSummary(BaseModel):
    device_id: str
    activation_ref: str
    key_fingerprint: str
    key_algorithm: str
    key_security_level: KeySecurityLevel
    device_label: str
    is_revoked: bool
    revoked_at: datetime | None
    last_seen_at: datetime | None
    created_at: datetime
    access_expires_at: datetime
    reader_last_heartbeat_at: datetime | None = None
    is_actively_reading: bool = False
    capture_violation_count: int = 0
    capture_temporary_banned_until: datetime | None = None
    capture_permanently_banned: bool = False


class ActivationStatusSummary(BaseModel):
    activation_ref: str
    is_consumed: bool
    is_invalidated: bool
    consumed_at: datetime | None
    expires_at: datetime


class OwnerGrantItem(BaseModel):
    grant_id: str
    recipient_label: str
    is_revoked: bool
    revoked_at: datetime | None
    latest_activation: ActivationStatusSummary | None
    bound_devices: list[DeviceSummary]


class CreateRecipientGrantRequest(BaseModel):
    recipient_label: str = Field(..., min_length=1, max_length=120)


class OwnerDocumentItem(BaseModel):
    document_id: str
    title: str
    recipient_label: str
    owner_note: str
    file_size_bytes: int
    page_count: int
    is_enabled: bool
    created_at: datetime
    latest_activation: ActivationStatusSummary | None
    bound_devices: list[DeviceSummary]
    grants: list[OwnerGrantItem] = Field(default_factory=list)
    server_epoch_seconds: int


class OwnerDocumentUploadResponse(BaseModel):
    document_id: str
    title: str
    recipient_label: str
    file_size_bytes: int
    page_count: int
    is_enabled: bool
    created_at: datetime


class GenerateActivationCodeResponse(BaseModel):
    document_id: str
    grant_id: str
    activation_ref: str
    activation_code: str
    expires_at: datetime


class UpdateDocumentAccessRequest(BaseModel):
    is_enabled: bool


class RenewalRequestItem(BaseModel):
    request_id: str
    grant_id: str
    document_id: str
    document_title: str
    recipient_label: str
    device_id: str
    device_label: str
    status: str
    requested_at: datetime


class RenewalDecisionRequest(BaseModel):
    approve: bool


class AppNotificationItem(BaseModel):
    notification_id: str
    recipient_id: str | None = None
    device_id: str | None = None
    notification_type: str
    title: str
    body: str
    related_id: str | None
    is_read: bool
    created_at: datetime


class FolderCreateRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=180)


class FolderRenameRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=180)


class FolderAssignRecipientRequest(BaseModel):
    recipient_label: str = Field(..., min_length=1, max_length=120)


class FolderDocumentMoveRequest(BaseModel):
    folder_id: str | None = Field(default=None, min_length=36, max_length=36)


class ActivateRequest(BaseModel):
    activation_code: str = Field(..., min_length=8, max_length=32)
    public_key_spki_b64: str = Field(..., min_length=40, max_length=2048)
    key_algorithm: str = Field(default="EC_P256_SHA256", min_length=3, max_length=48)
    key_security_level: KeySecurityLevel = "UNKNOWN"
    device_label: str = Field(..., min_length=2, max_length=120)


class DocumentMetaResponse(BaseModel):
    document_id: str
    folder_id: str | None = None
    title: str
    recipient_label: str
    owner_note: str
    file_size_bytes: int
    page_count: int
    activation_ref: str
    is_enabled: bool
    created_at: datetime
    server_epoch_seconds: int | None = None


class PdfPreparationStatusResponse(BaseModel):
    preparation_id: str
    status: Literal["queued", "processing", "ready", "failed"]
    page_count: int = Field(..., ge=1, le=100)
    pages_ready: int = Field(..., ge=0, le=100)
    progress_percent: int = Field(..., ge=0, le=100)
    error_code: str | None = None
    error_message: str | None = None


class ActivateResponse(BaseModel):
    device_id: str
    activation_ref: str
    key_fingerprint: str
    key_security_level: KeySecurityLevel
    access_token: str
    token_expires_at: datetime
    access_expires_at: datetime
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
    access_expires_at: datetime
    renewal_code_issued: bool = False
    document: DocumentMetaResponse

class OwnerStorageObject(BaseModel):
    blob_key: str
    size_bytes: int
    last_modified: datetime | None = None
    document_id: str | None = None
    title: str
    recipient_label: str | None = None
    is_registered: bool
    folder_name: str | None = None


class OwnerStorageInventoryResponse(BaseModel):
    object_count: int
    file_count: int
    untracked_file_count: int
    total_size_bytes: int
    quota_bytes: int | None = None
    quota_label: str | None = None
    files: list[OwnerStorageObject]


class DeleteStorageObjectRequest(BaseModel):
    blob_key: str = Field(..., min_length=10, max_length=200)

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


class OwnerChatRequestCreate(BaseModel):
    grant_id: str = Field(..., min_length=10, max_length=64)
    initial_message: str = Field(..., min_length=1, max_length=2000)


class RecipientChatRequestCreate(BaseModel):
    grant_id: str = Field(..., min_length=10, max_length=64)
    initial_message: str = Field(..., min_length=1, max_length=2000)


class ChatReportRequest(BaseModel):
    reason: str = Field(..., min_length=5, max_length=500)


class ChatRequestDecision(BaseModel):
    accept: bool


class ChatRequestItem(BaseModel):
    request_id: str
    conversation_id: str
    status: str
    initial_message: str
    created_at: datetime
    decided_at: datetime | None = None


class ChatMessageCreate(BaseModel):
    body: str = Field(..., min_length=1, max_length=2000)


class ChatMessageDecision(BaseModel):
    approve: bool


class ChatMessageItem(BaseModel):
    message_id: str
    sender_role: str
    sender_label: str
    body: str | None
    moderation_status: str
    created_at: datetime
    edited_at: datetime | None = None
    read_at: datetime | None = None


class ChatPresenceResponse(BaseModel):
    owner_online: bool
    recipient_online: bool
    owner_last_active_at: datetime | None = None
    recipient_last_active_at: datetime | None = None
    online_window_seconds: int = 120


class FcmTokenRegistrationRequest(BaseModel):
    token: str = Field(..., min_length=20, max_length=4096)


class FcmTokenChallengeRegistrationRequest(BaseModel):
    device_id: str = Field(..., min_length=36, max_length=36)
    document_id: str = Field(..., min_length=36, max_length=36)
    nonce_id: str = Field(..., min_length=36, max_length=36)
    timestamp_iso: str = Field(..., min_length=16, max_length=64)
    signature_b64: str = Field(..., min_length=32, max_length=1024)
    token: str = Field(..., min_length=20, max_length=4096)


class ReaderPresenceRequest(BaseModel):
    session_id: str = Field(..., min_length=36, max_length=36)
    is_reading: bool


