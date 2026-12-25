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
data class OwnerStorageInventoryDto(
    @Json(name = "source_object_count") val sourceObjectCount: Int,
    @Json(name = "source_bytes") val sourceBytes: Long,
    @Json(name = "prepared_page_object_count") val preparedPageObjectCount: Int,
    @Json(name = "prepared_page_bytes") val preparedPageBytes: Long,
    @Json(name = "total_object_count") val totalObjectCount: Int,
    @Json(name = "total_bytes") val totalBytes: Long,
    @Json(name = "measured_at") val measuredAt: String,
)

@JsonClass(generateAdapter = true)
data class OwnerStorageCleanupDto(
    val status: String,
    val checked: Int,
    val deleted: Int,
    val preserved: Int,
    @Json(name = "retry_pending") val retryPending: Int,
    val blocked: Int,
)

@JsonClass(generateAdapter = true)
data class OwnerLoginRequestDto(
    val passphrase: String,
    @Json(name = "mfa_code") val mfaCode: String? = null,
)

@JsonClass(generateAdapter = true)
data class OwnerMfaEnrollRequestDto(
    val passphrase: String,
    @Json(name = "bootstrap_secret") val bootstrapSecret: String,
)

@JsonClass(generateAdapter = true)
data class OwnerMfaEnrollResponseDto(
    @Json(name = "secret_base32") val secretBase32: String,
    @Json(name = "otpauth_uri") val otpauthUri: String,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class OwnerMfaConfirmRequestDto(
    val passphrase: String,
    @Json(name = "totp_code") val totpCode: String,
)

@JsonClass(generateAdapter = true)
data class OwnerMfaConfirmResponseDto(
    @Json(name = "enabled_at") val enabledAt: String,
    @Json(name = "recovery_codes") val recoveryCodes: List<String>,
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
    @Json(name = "affected_records") val affectedRecords: Int = 0,
)

@JsonClass(generateAdapter = true)
data class GlobalDeviceBanDto(
    @Json(name = "key_fingerprint") val keyFingerprint: String,
    val reason: String,
    @Json(name = "banned_at") val bannedAt: String,
    @Json(name = "recovery_document_count") val recoveryDocumentCount: Int,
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
    @Json(name = "is_document_banned") val isDocumentBanned: Boolean = false,
    @Json(name = "is_global_device_banned") val isGlobalDeviceBanned: Boolean = false,
    @Json(name = "revoked_at") val revokedAt: String? = null,
    @Json(name = "last_seen_at") val lastSeenAt: String? = null,
    @Json(name = "created_at") val createdAt: String,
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
data class OwnerDocumentItemDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "folder_id") val folderId: String? = null,
    @Json(name = "folder_name") val folderName: String? = null,
    @Json(name = "owner_note") val ownerNote: String,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "latest_activation") val latestActivation: ActivationStatusSummaryDto? = null,
    @Json(name = "bound_devices") val boundDevices: List<DeviceSummaryDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OwnerDocumentUploadResponseDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "folder_id") val folderId: String? = null,
    @Json(name = "folder_name") val folderName: String? = null,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class FolderNameRequestDto(val name: String)

@JsonClass(generateAdapter = true)
data class MoveDocumentFolderRequestDto(
    @Json(name = "folder_id") val folderId: String? = null,
)

@JsonClass(generateAdapter = true)
data class FolderDocumentDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "folder_id") val folderId: String? = null,
    @Json(name = "folder_name") val folderName: String? = null,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    @Json(name = "active_device_count") val activeDeviceCount: Int,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class OwnerFolderDto(
    @Json(name = "folder_id") val folderId: String,
    val name: String,
    @Json(name = "document_count") val documentCount: Int,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "updated_at") val updatedAt: String,
    val documents: List<FolderDocumentDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FolderAssignmentCodeDto(
    @Json(name = "document_id") val documentId: String,
    @Json(name = "document_title") val documentTitle: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "activation_code") val activationCode: String,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class FolderAssignmentResponseDto(
    @Json(name = "folder_id") val folderId: String,
    @Json(name = "folder_name") val folderName: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    val codes: List<FolderAssignmentCodeDto>,
)

@JsonClass(generateAdapter = true)
data class GenerateActivationCodeResponseDto(
    @Json(name = "document_id") val documentId: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "activation_code") val activationCode: String,
    @Json(name = "expires_at") val expiresAt: String,
)

@JsonClass(generateAdapter = true)
data class UpdateDocumentAccessRequestDto(
    @Json(name = "is_enabled") val isEnabled: Boolean,
)

@JsonClass(generateAdapter = true)
data class ActivationAttestationChallengeRequestDto(
    @Json(name = "activation_code") val activationCode: String,
    @Json(name = "public_key_spki_b64") val publicKeySpkiB64: String? = null,
    @Json(name = "installation_identity_hash") val installationIdentityHash: String? = null,
)

@JsonClass(generateAdapter = true)
data class ActivationAttestationChallengeResponseDto(
    val required: Boolean,
    @Json(name = "proof_only") val proofOnly: Boolean = false,
    @Json(name = "challenge_id") val challengeId: String? = null,
    @Json(name = "challenge_b64") val challengeB64: String? = null,
    @Json(name = "expires_at") val expiresAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ActivateRequestDto(
    @Json(name = "activation_code") val activationCode: String,
    @Json(name = "public_key_spki_b64") val publicKeySpkiB64: String,
    @Json(name = "installation_identity_hash") val installationIdentityHash: String? = null,
    @Json(name = "key_algorithm") val keyAlgorithm: String,
    @Json(name = "key_security_level") val keySecurityLevel: String,
    @Json(name = "device_label") val deviceLabel: String,
    @Json(name = "attestation_challenge_id") val attestationChallengeId: String? = null,
    @Json(name = "attestation_challenge_b64") val attestationChallengeB64: String? = null,
    @Json(name = "attestation_certificate_chain_b64") val attestationCertificateChainB64: List<String> = emptyList(),
    @Json(name = "attestation_proof_signature_b64") val attestationProofSignatureB64: String? = null,
)

@JsonClass(generateAdapter = true)
data class GlobalDeviceBanRequestDto(
    @Json(name = "key_fingerprint") val keyFingerprint: String,
    @Json(name = "installation_identity_hash") val installationIdentityHash: String? = null,
)

@JsonClass(generateAdapter = true)
data class InstallationPolicyStatusRequestDto(
    @Json(name = "installation_identity_hash") val installationIdentityHash: String,
)

@JsonClass(generateAdapter = true)
data class InstallationPolicyStatusResponseDto(
    @Json(name = "is_global_device_banned") val isGlobalDeviceBanned: Boolean,
)

@JsonClass(generateAdapter = true)
data class DocumentMetaResponseDto(
    @Json(name = "document_id") val documentId: String,
    val title: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "folder_id") val folderId: String? = null,
    @Json(name = "folder_name") val folderName: String? = null,
    @Json(name = "owner_note") val ownerNote: String,
    @Json(name = "file_size_bytes") val fileSizeBytes: Int,
    @Json(name = "page_count") val pageCount: Int,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "is_enabled") val isEnabled: Boolean,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "server_epoch_seconds") val serverEpochSeconds: Long? = null,
)

@JsonClass(generateAdapter = true)
data class ActivateResponseDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "activation_ref") val activationRef: String,
    @Json(name = "key_fingerprint") val keyFingerprint: String,
    @Json(name = "key_security_level") val keySecurityLevel: String,
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "token_expires_at") val tokenExpiresAt: String,
    @Json(name = "global_ban_recovery_pending") val globalBanRecoveryPending: Boolean = false,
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
    @Json(name = "global_ban_recovery_confirmed") val globalBanRecoveryConfirmed: Boolean = false,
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
data class ChatMessagePreviewDto(
    val id: String,
    @Json(name = "sender_role") val senderRole: String,
    @Json(name = "sender_label") val senderLabel: String,
    val body: String,
    @Json(name = "moderation_status") val moderationStatus: String,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class ChatRequestItemDto(
    val id: String,
    @Json(name = "conversation_id") val conversationId: String,
    @Json(name = "sender_role") val senderRole: String,
    val status: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "initial_message") val initialMessage: ChatMessagePreviewDto? = null,
)

@JsonClass(generateAdapter = true)
data class ChatConversationItemDto(
    val id: String,
    @Json(name = "document_id") val documentId: String,
    @Json(name = "document_title") val documentTitle: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    val status: String,
    @Json(name = "last_message") val lastMessage: ChatMessagePreviewDto? = null,
    @Json(name = "unread_count") val unreadCount: Int = 0,
    @Json(name = "is_closed") val isClosed: Boolean = false,
    @Json(name = "closed_by_role") val closedByRole: String? = null,
    @Json(name = "blocked_by_owner") val blockedByOwner: Boolean = false,
    @Json(name = "blocked_by_recipient") val blockedByRecipient: Boolean = false,
    @Json(name = "updated_at") val updatedAt: String,
)

@JsonClass(generateAdapter = true)
data class ChatMessageItemDto(
    val id: String,
    @Json(name = "sender_role") val senderRole: String,
    @Json(name = "sender_label") val senderLabel: String,
    val body: String,
    @Json(name = "moderation_status") val moderationStatus: String,
    @Json(name = "moderation_reason") val moderationReason: String? = null,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "read_at") val readAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ChatRequestCreateDto(
    @Json(name = "initial_message") val initialMessage: String,
)

@JsonClass(generateAdapter = true)
data class ChatMessageCreateDto(
    val body: String,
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
data class ChatInboxResponseDto(
    val conversations: List<ChatConversationItemDto>,
)

@JsonClass(generateAdapter = true)
data class ChatTimelineResponseDto(
    @Json(name = "conversation_id") val conversationId: String,
    @Json(name = "request_status") val requestStatus: String? = null,
    val messages: List<ChatMessageItemDto>,
    val requests: List<ChatRequestItemDto>,
    val presence: ChatPresenceDto,
    @Json(name = "is_closed") val isClosed: Boolean = false,
    @Json(name = "closed_by_role") val closedByRole: String? = null,
    @Json(name = "blocked_by_owner") val blockedByOwner: Boolean = false,
    @Json(name = "blocked_by_recipient") val blockedByRecipient: Boolean = false,
)


@JsonClass(generateAdapter = true)
data class RenewalRequestDto(
    val id: String,
    @Json(name = "document_id") val documentId: String,
    @Json(name = "document_title") val documentTitle: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "device_label") val deviceLabel: String,
    @Json(name = "key_fingerprint") val keyFingerprint: String,
    val status: String,
    @Json(name = "requested_at") val requestedAt: String,
    @Json(name = "decision_deadline") val decisionDeadline: String,
    @Json(name = "decided_at") val decidedAt: String? = null,
    @Json(name = "approved_until") val approvedUntil: String? = null,
)

@JsonClass(generateAdapter = true)
data class SecurityAuditEventDto(
    val id: String,
    @Json(name = "event_type") val eventType: String,
    @Json(name = "subject_type") val subjectType: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "key_fingerprint") val keyFingerprint: String? = null,
    val reason: String,
    @Json(name = "created_at") val createdAt: String,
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
data class VaultNotificationDto(
    val id: String,
    @Json(name = "device_id") val deviceId: String,
    val audience: String,
    @Json(name = "notification_type") val notificationType: String,
    val title: String,
    val body: String,
    @Json(name = "related_id") val relatedId: String? = null,
    @Json(name = "is_read") val isRead: Boolean,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class VaultNotificationInboxDto(
    val items: List<VaultNotificationDto>,
)


@JsonClass(generateAdapter = true)
data class DocumentPreparationStatusDto(
    @Json(name = "document_id") val documentId: String,
    val status: String,
    @Json(name = "total_pages") val totalPages: Int,
    @Json(name = "prepared_pages") val preparedPages: Int,
    @Json(name = "progress_percent") val progressPercent: Int,
    @Json(name = "last_error") val lastError: String? = null,
    @Json(name = "updated_at") val updatedAt: String,
)



@JsonClass(generateAdapter = true)
data class ChatConversationStateDto(
    @Json(name = "conversation_id") val conversationId: String,
    @Json(name = "is_closed") val isClosed: Boolean,
    @Json(name = "closed_by_role") val closedByRole: String? = null,
    @Json(name = "closed_at") val closedAt: String? = null,
    @Json(name = "blocked_by_owner") val blockedByOwner: Boolean = false,
    @Json(name = "blocked_by_recipient") val blockedByRecipient: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class ChatReportCreateDto(
    @Json(name = "message_id") val messageId: String? = null,
    val category: String,
    val details: String = "",
)

@JsonClass(generateAdapter = true)
data class ChatReportReviewDto(
    val decision: String,
    @Json(name = "review_note") val reviewNote: String = "",
)

@JsonClass(generateAdapter = true)
data class ChatReportDto(
    val id: String,
    @Json(name = "conversation_id") val conversationId: String,
    @Json(name = "document_id") val documentId: String,
    @Json(name = "document_title") val documentTitle: String,
    @Json(name = "recipient_label") val recipientLabel: String,
    @Json(name = "message_id") val messageId: String? = null,
    @Json(name = "message_body") val messageBody: String? = null,
    @Json(name = "reporter_role") val reporterRole: String,
    val category: String,
    val details: String,
    val status: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "reviewed_at") val reviewedAt: String? = null,
    @Json(name = "review_note") val reviewNote: String = "",
)

@JsonClass(generateAdapter = true)
data class ChatReportInboxResponseDto(
    val reports: List<ChatReportDto>,
)
