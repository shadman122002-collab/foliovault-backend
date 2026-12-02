package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthDto(
    val status: String,
    @Json(name = "storage_backend") val storageBackend: String,
    @Json(name = "server_time") val serverTime: String,
    @Json(name = "server_epoch_seconds") val serverEpochSeconds: Long,
)

@JsonClass(generateAdapter = true)
data class OwnerLoginRequestDto(
    val passphrase: String,
)

@JsonClass(generateAdapter = true)
data class OwnerSessionResponseDto(
    @Json(name = "session_token") val sessionToken: String,
    @Json(name = "expires_at") val expiresAt: String,
    @Json(name = "credential_version") val credentialVersion: Int,
)

@JsonClass(generateAdapter = true)
data class OwnerRotateRequestDto(
    @Json(name = "current_passphrase") val currentPassphrase: String,
    @Json(name = "new_passphrase") val newPassphrase: String,
)

@JsonClass(generateAdapter = true)
data class OwnerActionResponseDto(
    val status: String,
    @Json(name = "revoked_sessions") val revokedSessions: Int = 0,
    @Json(name = "credential_version") val credentialVersion: Int? = null,
)

@JsonClass(generateAdapter = true)
data class DeviceSummaryDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "key_fingerprint") val keyFingerprint: String,
    @Json(name = "key_algorithm") val keyAlgorithm: String,
    @Json(name = "key_security_level") val keySecurityLevel: String,
    @Json(name = "device_label") val deviceLabel: String,
    @Json(name = "is_revoked") val isRevoked: Boolean,
    @Json(name = "revoked_at") val revokedAt: String? = null,
    @Json(name = "last_seen_at") val lastSeenAt: String? = null,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "access_expires_at") val accessExpiresAt: String? = null,
    @Json(name = "reader_last_heartbeat_at") val readerLastHeartbeatAt: String? = null,
    @Json(name = "is_actively_reading") val isActivelyReading: Boolean = false,
    @Json(name = "capture_violation_count") val captureViolationCount: Int = 0,
    @Json(name = "capture_temporary_banned_until") val captureTemporaryBannedUntil: String? = null,
    @Json(name = "capture_permanently_banned") val capturePermanentlyBanned: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class ActivationStatusSummaryDto(
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "is_consumed") val isConsumed: Boolean,
    @Json(name = "is_invalidated") val isInvalidated: Boolean,
    @Json(name = "consumed_at") val consumedAt: String? = null,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class OwnerGrantItemDto(
    @Json(name = "grant_id") val grantId: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "is_revoked") val isRevoked: Boolean,
    @Json(name = "revoked_at") val revokedAt: String? = null,
    @Json(name = "latest_activation") val latestActivation: ActivationStatusSummaryDto? = null,
    @Json(name = "bound_devices") val boundDevices: List<DeviceSummaryDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CreateRecipientGrantRequestDto(
    @Json(name = "recipient_label") val recipientLabel: String,
)

@JsonClass(generateAdapter = true)
data class OwnerDocumentItemDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "owner_note") val ownerNote: String,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "latest_activation") val latestActivation: ActivationStatusSummaryDto? = null,
    @Json(name = "bound_devices") val boundDevices: List<DeviceSummaryDto> = emptyList(),
    val grants: List<OwnerGrantItemDto> = emptyList(),
    @Json(name = "server_epoch_seconds") val serverEpochSeconds: Long? = null,
)

@JsonClass(generateAdapter = true)
data class OwnerDocumentUploadResponseDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class GenerateActivationCodeResponseDto(
    @Json(name = "document_id") val documentId: String,
    @Json(name = "grant_id") val grantId: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "activation_code") val activationCode: String,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class UpdateDocumentAccessRequestDto(
    @Json(name = "is_enabled") val isEnabled: Boolean,
)

@JsonClass(generateAdapter = true)
data class ActivateRequestDto(
    @Json(name = "activation_code") val activationCode: String,
    @Json(name = "public_key_spki_b64") val publicKeySpkiB64: String,
    @Json(name = "key_algorithm") val keyAlgorithm: String,
    @Json(name = "key_security_level") val keySecurityLevel: String,
    @Json(name = "device_label") val deviceLabel: String,
)

@JsonClass(generateAdapter = true)
data class DocumentMetaResponseDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "owner_note") val ownerNote: String,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "server_epoch_seconds") val serverEpochSeconds: Long? = null,
)

@JsonClass(generateAdapter = true)
data class PdfPreparationStatusDto(
    @Json(name = "preparation_id") val preparationId: String,
    val status: String,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "pages_ready") val pagesReady: Int,
    @Json(name = "progress_percent") val progressPercent: Int,
    @Json(name = "error_code") val errorCode: String? = null,
    @Json(name = "error_message") val errorMessage: String? = null,
)

@JsonClass(generateAdapter = true)
data class ActivateResponseDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "key_fingerprint") val keyFingerprint: String,
    @Json(name = "key_security_level") val keySecurityLevel: String,
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "token_expires_at") val tokenExpiresAt: String,
    @Json(name = "access_expires_at") val accessExpiresAt: String = "",
    val document: DocumentMetaResponseDto,
)

@JsonClass(generateAdapter = true)
data class ChallengeRequestDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "document_id") val documentId: String,
)

@JsonClass(generateAdapter = true)
data class ChallengeResponseDto(
    @Json(name = "nonce_id") val nonceId: String,
    @Json(name = "nonce_b64") val nonceB64: String,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class TokenExchangeRequestDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "document_id") val documentId: String,
    @Json(name = "nonce_id") val nonceId: String,
    @Json(name = "timestamp_iso") val timestampIso: String,
    @Json(name = "signature_b64") val signatureB64: String,
)

@JsonClass(generateAdapter = true)
data class TokenExchangeResponseDto(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "token_expires_at") val tokenExpiresAt: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "access_expires_at") val accessExpiresAt: String = "",
    @Json(name = "renewal_code_issued") val renewalCodeIssued: Boolean = false,
    val document: DocumentMetaResponseDto,
)

@JsonClass(generateAdapter = true)
data class ApiErrorWrapperDto(
    val detail: ApiErrorDetailDto? = null,
)

@JsonClass(generateAdapter = true)
data class ApiErrorDetailDto(
    val code: String = "UNKNOWN_ERROR",
    val message: String = "Request failed.",
)

@JsonClass(generateAdapter = true)
data class OwnerStorageFileDto(
    @Json(name = "blob_key") val blobKey: String,
    @Json(name = "size_bytes") val sizeBytes: Long,
    @Json(name = "last_modified") val lastModified: String? = null,
    @Json(name = "document_id") val documentId: String? = null,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String? = null,
    @Json(name = "is_registered") val isRegistered: Boolean,
    @Json(name = "folder_name") val folderName: String? = null,
)

@JsonClass(generateAdapter = true)
data class OwnerStorageInventoryDto(
    @Json(name = "object_count") val objectCount: Int,
    @Json(name = "file_count") val fileCount: Int,
    @Json(name = "untracked_file_count") val untrackedFileCount: Int,
    @Json(name = "total_size_bytes") val totalSizeBytes: Long,
    @Json(name = "quota_bytes") val quotaBytes: Long? = null,
    @Json(name = "quota_label") val quotaLabel: String? = null,
    val files: List<OwnerStorageFileDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DeleteStorageObjectRequestDto(
    @Json(name = "blob_key") val blobKey: String,
)

@JsonClass(generateAdapter = true)
data class OwnerAccessEventDto(
    @Json(name = "event_id") val eventId: String,
    @Json(name = "event_type") val eventType: String,
    @Json(name = "document_id") val documentId: String?,
    @Json(name = "document_title") val documentTitle: String,
    @Json(name = "recipient_label") val recipientLabel: String?,
    @Json(name = "device_id") val deviceId: String?,
    @Json(name = "device_label") val deviceLabel: String?,
    @Json(name = "activation_ref") val activationRef: String?,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class OwnerAccessHistoryDto(
    @Json(name = "total_count") val totalCount: Int,
    val events: List<OwnerAccessEventDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OwnerAccessHistoryClearDto(
    val status: String,
    @Json(name = "deleted_count") val deletedCount: Int,
)


@JsonClass(generateAdapter = true)
data class OwnerChatRequestCreateDto(
    @Json(name = "grant_id") val grantId: String,
    @Json(name = "initial_message") val initialMessage: String,
)

@JsonClass(generateAdapter = true)
data class ChatRequestDecisionDto(
    val accept: Boolean,
)

@JsonClass(generateAdapter = true)
data class ChatRequestDto(
    @Json(name = "request_id") val requestId: String,
    @Json(name = "conversation_id") val conversationId: String,
    val status: String,
    @Json(name = "initial_message") val initialMessage: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "decided_at") val decidedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ChatMessageCreateDto(
    val body: String,
)

@JsonClass(generateAdapter = true)
data class ChatMessageDecisionDto(
    val approve: Boolean,
)

@JsonClass(generateAdapter = true)
data class ChatMessageDto(
    @Json(name = "message_id") val messageId: String,
    @Json(name = "sender_role") val senderRole: String,
    @Json(name = "sender_label") val senderLabel: String,
    val body: String?,
    @Json(name = "moderation_status") val moderationStatus: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "edited_at") val editedAt: String? = null,
    @Json(name = "read_at") val readAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ChatPresenceDto(
    @Json(name = "owner_online") val ownerOnline: Boolean,
    @Json(name = "recipient_online") val recipientOnline: Boolean,
    @Json(name = "owner_last_active_at") val ownerLastActiveAt: String? = null,
    @Json(name = "recipient_last_active_at") val recipientLastActiveAt: String? = null,
    @Json(name = "online_window_seconds") val onlineWindowSeconds: Int = 120,
)


@JsonClass(generateAdapter = true)
data class OwnerFolderDto(
    @Json(name = "folder_id") val folderId: String,
    val name: String,
    @Json(name = "pdf_count") val pdfCount: Int = 0,
    @Json(name = "documents") val documents: List<FolderDocumentDto> = emptyList(),
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class FolderDocumentDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    val grants: List<FolderGrantDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FolderGrantDto(
    @Json(name = "grant_id") val grantId: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "is_revoked") val isRevoked: Boolean,
    val devices: List<FolderDeviceDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FolderDeviceDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "device_label") val deviceLabel: String,
    @Json(name = "is_revoked") val isRevoked: Boolean,
    @Json(name = "access_expires_at") val accessExpiresAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class FolderCreateRequestDto(val name: String)

@JsonClass(generateAdapter = true)
data class FolderAssignRecipientRequestDto(
    @Json(name = "recipient_label") val recipientLabel: String,
)

@JsonClass(generateAdapter = true)
data class FolderAssignmentDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "grant_id") val grantId: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "activation_code") val activationCode: String,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class FolderAssignResponseDto(
    @Json(name = "folder_id") val folderId: String,
    @Json(name = "folder_name") val folderName: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "assigned_pdf_count") val assignedPdfCount: Int,
    val pdfs: List<FolderAssignmentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FolderActionResponseDto(
    val status: String,
    @Json(name = "unassigned_document_count") val unassignedDocumentCount: Int = 0,
)

@JsonClass(generateAdapter = true)
data class RecipientFolderDto(
    @Json(name = "folder_id") val folderId: String,
    val name: String,
    @Json(name = "pdf_count") val pdfCount: Int,
    val documents: List<RecipientFolderDocumentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class RecipientFolderDocumentDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "access_expires_at") val accessExpiresAt: String,
)

@JsonClass(generateAdapter = true)
data class OwnerRenewalRequestDto(
    @Json(name = "request_id") val requestId: String,
    @Json(name = "grant_id") val grantId: String,
    @Json(name = "document_id") val documentId: String,
    @Json(name = "document_title") val documentTitle: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "device_label") val deviceLabel: String,
    val status: String,
    @Json(name = "requested_at") val requestedAt: String,
)

@JsonClass(generateAdapter = true)
data class AppNotificationDto(
    @Json(name = "notification_id") val notificationId: String,
    @Json(name = "recipient_id") val recipientId: String? = null,
    @Json(name = "device_id") val deviceId: String? = null,
    @Json(name = "notification_type") val notificationType: String,
    val title: String,
    val body: String,
    @Json(name = "related_id") val relatedId: String? = null,
    @Json(name = "is_read") val isRead: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Transient val sourceBindingDeviceId: String? = null,
)

@JsonClass(generateAdapter = true)
data class RenewalDecisionRequestDto(val approve: Boolean)

@JsonClass(generateAdapter = true)
data class ChatReportRequestDto(val reason: String)


@JsonClass(generateAdapter = true)
data class FcmTokenRegistrationRequestDto(val token: String)


@JsonClass(generateAdapter = true)
data class ReaderPresenceRequestDto(
    @Json(name = "session_id") val sessionId: String,
    @Json(name = "is_reading") val isReading: Boolean,
)


@JsonClass(generateAdapter = true)
data class CaptureEventResponseDto(
    val status: String,
    @Json(name = "capture_count") val captureCount: Int = 0,
    @Json(name = "temporary_banned_until") val temporaryBannedUntil: String? = null,
    @Json(name = "permanently_banned") val permanentlyBanned: Boolean = false,
    val message: String,
    val source: String? = null,
)


@JsonClass(generateAdapter = true)
data class FcmTokenChallengeRegistrationRequestDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "document_id") val documentId: String,
    @Json(name = "nonce_id") val nonceId: String,
    @Json(name = "timestamp_iso") val timestampIso: String,
    @Json(name = "signature_b64") val signatureB64: String,
    val token: String,
)
