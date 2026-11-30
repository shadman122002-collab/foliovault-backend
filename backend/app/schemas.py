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
    folder_id: str | None = None
    folder_name: str | None = None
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


class OwnerDocumentUploadResponse(BaseModel):
    document_id: str
    folder_id: str | None = None
    folder_name: str | None = None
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


class ActivateRequest(BaseModel):
    activation_code: str = Field(..., min_length=8, max_length=32)
    public_key_spki_b64: str = Field(..., min_length=40, max_length=2048)
    key_algorithm: str = Field(default="EC_P256_SHA256", min_length=3, max_length=48)
    key_security_level: KeySecurityLevel = "UNKNOWN"
    device_label: str = Field(..., min_length=2, max_length=120)


class DocumentMetaResponse(BaseModel):
    document_id: str
    folder_id: str | None = None
    folder_name: str | None = None
    title: str
    recipient_label: str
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
    folder_id: str | None = None
    folder_name: str | None = None
    title: str
    recipient_label: str | None = None
    is_registered: bool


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




class FolderCreateRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=180)
    expected_document_count: int | None = Field(default=None, ge=1, le=100)


class FolderRenameRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=180)


class FolderDeviceAssignment(BaseModel):
    device_id: str
    device_label: str
    is_revoked: bool
    access_expires_at: datetime


class FolderGrantAssignment(BaseModel):
    grant_id: str
    recipient_label: str
    is_revoked: bool
    devices: list[FolderDeviceAssignment] = Field(default_factory=list)


class FolderDocumentItem(BaseModel):
    document_id: str
    title: str
    recipient_label: str
    file_size_bytes: int
    page_count: int
    is_enabled: bool
    created_at: datetime
    assigned_recipients: list[str] = Field(default_factory=list)
    assigned_devices: list[str] = Field(default_factory=list)
    assignments: list[FolderGrantAssignment] = Field(default_factory=list)


class OwnerFolderItem(BaseModel):
    folder_id: str
    name: str
    expected_document_count: int | None = None
    created_at: datetime
    updated_at: datetime
    documents: list[FolderDocumentItem] = Field(default_factory=list)


class FolderAssignRequest(BaseModel):
    recipient_label: str = Field(..., min_length=1, max_length=120)


class FolderAssignmentCode(BaseModel):
    document_id: str
    document_title: str
    grant_id: str
    activation_code: str
    activation_ref: str
    expires_at: datetime


class FolderAssignmentResponse(BaseModel):
    folder_id: str
    folder_name: str
    recipient_label: str
    files: list[FolderAssignmentCode]


class FolderRevokeResponse(BaseModel):
    status: str
    revoked_grants: int
    revoked_devices: int
    invalidated_codes: int


class RenewalRequestResponse(BaseModel):
    request_id: str
    status: str
    requested_at: datetime


class OwnerRenewalRequestItem(BaseModel):
    request_id: str
    document_id: str
    document_title: str
    folder_id: str | None = None
    folder_name: str | None = None
    recipient_label: str
    device_id: str
    device_label: str
    status: str
    requested_at: datetime


class RenewalDecisionRequest(BaseModel):
    approve: bool


class NotificationItem(BaseModel):
    notification_id: str
    notification_type: str
    title: str
    body: str
    related_id: str | None
    is_read: bool
    created_at: datetime


class NotificationListResponse(BaseModel):
    unread_count: int
    notifications: list[NotificationItem]


class NotificationReadRequest(BaseModel):
    is_read: bool = True


class ChatRequestCreate(BaseModel):
    initial_message: str = Field(..., min_length=1, max_length=2000)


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


class ChatReportCreate(BaseModel):
    reason: Literal["SPAM", "HARASSMENT", "INAPPROPRIATE_CONTENT", "OTHER"]
    details: str | None = Field(default=None, max_length=500)
    message_id: str | None = Field(default=None, min_length=10, max_length=64)


class ChatReportDecision(BaseModel):
    action: Literal["dismiss", "block_chat"]


class ChatReportItem(BaseModel):
    report_id: str
    conversation_id: str
    grant_id: str
    message_id: str | None = None
    reporter_role: str
    recipient_label: str
    document_title: str
    reason: str
    details: str | None = None
    status: str
    review_action: str | None = None
    created_at: datetime
    reviewed_at: datetime | None = None


class ChatMessageItem(BaseModel):
    message_id: str
    sender_role: str
    sender_label: str
    body: str | None
    moderation_status: str
    created_at: datetime
    edited_at: datetime | None = None
    delivered_at: datetime | None = None
    read_at: datetime | None = None


class ChatSeenResponse(BaseModel):
    status: str
    updated_count: int
    seen_at: datetime


class ChatPresenceResponse(BaseModel):
    owner_online: bool
    recipient_online: bool
    owner_last_active_at: datetime | None = None
    recipient_last_active_at: datetime | None = None
    online_window_seconds: int = 120
