package com.example.data

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface FolioVaultApi {
    @POST("api/v1/device-policy/status")
    suspend fun installationPolicyStatus(
        @Body body: InstallationPolicyStatusRequestDto,
    ): Response<InstallationPolicyStatusResponseDto>


    @GET("api/v1/health")
    suspend fun health(): Response<HealthDto>

    @POST("api/v1/activate/challenge")
    suspend fun createActivationAttestationChallenge(@Body body: ActivationAttestationChallengeRequestDto): Response<ActivationAttestationChallengeResponseDto>

    @POST("api/v1/activate")
    suspend fun activate(@Body body: ActivateRequestDto): Response<ActivateResponseDto>

    @POST("api/v1/auth/challenge")
    suspend fun createChallenge(@Body body: ChallengeRequestDto): Response<ChallengeResponseDto>

    @POST("api/v1/auth/token")
    suspend fun exchangeToken(@Body body: TokenExchangeRequestDto): Response<TokenExchangeResponseDto>

    @GET("api/v1/documents/{documentId}/preparation")
    suspend fun getDocumentPreparation(
        @Path("documentId") documentId: String,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<DocumentPreparationStatusDto>

    @POST("api/v1/documents/{documentId}/preparation/retry")
    suspend fun retryDocumentPreparation(
        @Path("documentId") documentId: String,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<DocumentPreparationStatusDto>

    @GET("api/v1/documents/{documentId}")
    suspend fun getDocumentMeta(
        @Path("documentId") documentId: String,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<DocumentMetaResponseDto>

    // Owner Console endpoints
    @GET("api/v1/owner/storage/inventory")
    suspend fun ownerStorageInventory(
        @Header("Authorization") authorization: String,
    ): Response<OwnerStorageInventoryDto>

    @POST("api/v1/owner/storage/cleanup")
    suspend fun ownerStorageCleanup(
        @Header("Authorization") authorization: String,
    ): Response<OwnerStorageCleanupDto>

    @POST("api/v1/owner/auth/login")
    suspend fun ownerLogin(@Body body: OwnerLoginRequestDto): Response<OwnerSessionResponseDto>

    @POST("api/v1/owner/auth/mfa/enroll")
    suspend fun ownerMfaEnroll(
        @Body body: OwnerMfaEnrollRequestDto,
    ): Response<OwnerMfaEnrollResponseDto>

    @POST("api/v1/owner/auth/mfa/confirm")
    suspend fun ownerMfaConfirm(
        @Body body: OwnerMfaConfirmRequestDto,
    ): Response<OwnerMfaConfirmResponseDto>

    @POST("api/v1/owner/auth/logout")
    suspend fun ownerLogout(@Header("Authorization") authorization: String): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/auth/revoke-sessions")
    suspend fun ownerRevokeAllSessions(
        @Header("Authorization") authorization: String,
    ): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/auth/rotate")
    suspend fun ownerRotateCredential(
        @Header("Authorization") authorization: String,
        @Body body: OwnerRotateRequestDto,
    ): Response<OwnerSessionResponseDto>

    @Multipart
    @POST("api/v1/owner/documents")
    suspend fun ownerUploadDocument(
        @Header("Authorization") authorization: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Part file: MultipartBody.Part,
        @Part("title") title: RequestBody,
        @Part("recipient_label") recipientLabel: RequestBody,
        @Part("owner_note") ownerNote: RequestBody,
        @Part("folder_id") folderId: RequestBody? = null,
    ): Response<OwnerDocumentUploadResponseDto>

    @GET("api/v1/owner/documents")
    suspend fun ownerListDocuments(
        @Header("Authorization") authorization: String,
    ): Response<List<OwnerDocumentItemDto>>

    @GET("api/v1/owner/folders")
    suspend fun ownerListFolders(
        @Header("Authorization") authorization: String,
    ): Response<List<OwnerFolderDto>>

    @POST("api/v1/owner/folders")
    suspend fun ownerCreateFolder(
        @Header("Authorization") authorization: String,
        @Body body: FolderNameRequestDto,
    ): Response<OwnerFolderDto>

    @PATCH("api/v1/owner/folders/{folderId}")
    suspend fun ownerRenameFolder(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
        @Body body: FolderNameRequestDto,
    ): Response<OwnerFolderDto>

    @DELETE("api/v1/owner/folders/{folderId}")
    suspend fun ownerDeleteFolder(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
    ): Response<OwnerActionResponseDto>

    @PATCH("api/v1/owner/documents/{documentId}/folder")
    suspend fun ownerMoveDocumentToFolder(
        @Header("Authorization") authorization: String,
        @Path("documentId") documentId: String,
        @Body body: MoveDocumentFolderRequestDto,
    ): Response<FolderDocumentDto>

    @POST("api/v1/owner/folders/{folderId}/activation-codes")
    suspend fun ownerIssueFolderActivationCodes(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
    ): Response<FolderAssignmentResponseDto>

    @DELETE("api/v1/owner/documents/{documentId}")
    suspend fun ownerDeleteDocument(
        @Header("Authorization") authorization: String,
        @Path("documentId") documentId: String,
    ): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/documents/{documentId}/activation-code")
    suspend fun ownerGenerateActivationCode(
        @Header("Authorization") authorization: String,
        @Path("documentId") documentId: String,
    ): Response<GenerateActivationCodeResponseDto>

    @PATCH("api/v1/owner/documents/{documentId}")
    suspend fun ownerUpdateDocumentAccess(
        @Header("Authorization") authorization: String,
        @Path("documentId") documentId: String,
        @Body body: UpdateDocumentAccessRequestDto,
    ): Response<OwnerDocumentUploadResponseDto>

    @POST("api/v1/owner/devices/{deviceId}/revoke")
    suspend fun ownerRevokeDevice(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: String,
    ): Response<DeviceSummaryDto>

    @POST("api/v1/owner/devices/{deviceId}/document-ban")
    suspend fun ownerBanDocumentGrant(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: String,
    ): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/devices/{deviceId}/document-unban")
    suspend fun ownerUnbanDocumentGrant(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: String,
    ): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/devices/{deviceId}/global-ban")
    suspend fun ownerBanDeviceGlobally(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: String,
        @Body body: GlobalDeviceBanRequestDto,
    ): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/devices/{deviceId}/global-unban")
    suspend fun ownerUnbanDeviceGlobally(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: String,
    ): Response<OwnerActionResponseDto>

    @GET("api/v1/owner/device-key-bans")
    suspend fun ownerListGlobalDeviceBans(
        @Header("Authorization") authorization: String,
    ): Response<List<GlobalDeviceBanDto>>

    @POST("api/v1/owner/device-key-bans/{fingerprint}/unban")
    suspend fun ownerUnbanGlobalDeviceKey(
        @Header("Authorization") authorization: String,
        @Path("fingerprint") fingerprint: String,
    ): Response<OwnerActionResponseDto>

    @GET("api/v1/owner/access-history")
    suspend fun ownerAccessHistory(
        @Header("Authorization") authorization: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): Response<OwnerAccessHistoryDto>

    @DELETE("api/v1/owner/access-history")
    suspend fun ownerClearAccessHistory(
        @Header("Authorization") authorization: String,
    ): Response<OwnerAccessHistoryClearDto>

    @GET("api/v1/owner/audit-events")
    suspend fun ownerAuditHistory(
        @Header("Authorization") authorization: String,
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0,
    ): Response<List<SecurityAuditEventDto>>

    @DELETE("api/v1/owner/audit-events")
    suspend fun ownerClearAuditHistory(
        @Header("Authorization") authorization: String,
    ): Response<OwnerActionResponseDto>

    // Owner renewal approval and in-app activity
    @GET("api/v1/owner/renewal-requests")
    suspend fun ownerRenewalRequests(
        @Header("Authorization") authorization: String,
    ): Response<List<RenewalRequestDto>>

    @POST("api/v1/owner/renewal-requests/{requestId}/approve")
    suspend fun ownerApproveRenewal(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String,
    ): Response<RenewalRequestDto>

    @POST("api/v1/owner/renewal-requests/{requestId}/deny")
    suspend fun ownerDenyRenewal(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String,
    ): Response<RenewalRequestDto>

    @GET("api/v1/owner/notifications")
    suspend fun ownerNotifications(
        @Header("Authorization") authorization: String,
    ): Response<VaultNotificationInboxDto>

    @POST("api/v1/owner/notifications/{notificationId}/read")
    suspend fun ownerMarkNotificationRead(
        @Header("Authorization") authorization: String,
        @Path("notificationId") notificationId: String,
    ): Response<VaultNotificationDto>

    // Owner chat operations
    @GET("api/v1/owner/chat/conversations")
    suspend fun ownerChatInbox(
        @Header("Authorization") authorization: String,
    ): Response<ChatInboxResponseDto>

    @GET("api/v1/owner/chat/conversations/{conversationId}")
    suspend fun ownerChatTimeline(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
    ): Response<ChatTimelineResponseDto>

    @POST("api/v1/owner/chat/conversations/{conversationId}/requests/{requestId}/accept")
    suspend fun ownerAcceptChatRequest(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
        @Path("requestId") requestId: String,
    ): Response<ChatRequestItemDto>

    @POST("api/v1/owner/chat/conversations/{conversationId}/requests/{requestId}/reject")
    suspend fun ownerRejectChatRequest(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
        @Path("requestId") requestId: String,
    ): Response<ChatRequestItemDto>

    @POST("api/v1/owner/chat/conversations/{conversationId}/messages")
    suspend fun ownerSendChatMessage(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
        @Body body: ChatMessageCreateDto,
    ): Response<ChatMessageItemDto>

    @GET("api/v1/owner/chat/reports")
    suspend fun ownerChatReports(
        @Header("Authorization") authorization: String,
        @Query("status_filter") status: String = "open",
    ): Response<ChatReportInboxResponseDto>

    @POST("api/v1/owner/chat/reports/{reportId}/review")
    suspend fun ownerReviewChatReport(
        @Header("Authorization") authorization: String,
        @Path("reportId") reportId: String,
        @Body body: ChatReportReviewDto,
    ): Response<ChatReportDto>

    @POST("api/v1/owner/chat/conversations/{conversationId}/{action}")
    suspend fun ownerChatLifecycle(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
        @Path("action") action: String,
    ): Response<ChatConversationStateDto>

    @POST("api/v1/owner/devices/{deviceId}/policy-reset")
    suspend fun ownerResetDevicePolicy(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: String,
    ): Response<OwnerActionResponseDto>

    // Recipient in-app notifications. Each call is device proof-of-possession signed.
    @GET("api/v1/documents/{documentId}/notifications")
    suspend fun recipientNotifications(
        @Path("documentId") documentId: String,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<VaultNotificationInboxDto>

    @POST("api/v1/documents/{documentId}/notifications/{notificationId}/read")
    suspend fun recipientMarkNotificationRead(
        @Path("documentId") documentId: String,
        @Path("notificationId") notificationId: String,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<VaultNotificationDto>

    // Recipient chat operations. Each call is device proof-of-possession signed.
    @POST("api/v1/documents/{documentId}/chat/requests")
    suspend fun recipientCreateChatRequest(
        @Path("documentId") documentId: String,
        @Body body: ChatRequestCreateDto,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<ChatRequestItemDto>

    @GET("api/v1/documents/{documentId}/chat")
    suspend fun recipientChatTimeline(
        @Path("documentId") documentId: String,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<ChatTimelineResponseDto>

    @POST("api/v1/documents/{documentId}/chat/reports")
    suspend fun recipientReportChat(
        @Path("documentId") documentId: String,
        @Body body: ChatReportCreateDto,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<ChatReportDto>

    @POST("api/v1/documents/{documentId}/chat/{action}")
    suspend fun recipientChatLifecycle(
        @Path("documentId") documentId: String,
        @Path("action") action: String,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<ChatConversationStateDto>

    @POST("api/v1/documents/{documentId}/chat/messages")
    suspend fun recipientSendChatMessage(
        @Path("documentId") documentId: String,
        @Body body: ChatMessageCreateDto,
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<ChatMessageItemDto>
}
