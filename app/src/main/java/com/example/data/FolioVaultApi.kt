package com.example.data

import okhttp3.MultipartBody
import retrofit2.http.DELETE
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface FolioVaultApi {

    @GET("api/v1/health")
    suspend fun health(): Response<HealthDto>

    @POST("api/v1/activate")
    suspend fun activate(@Body body: ActivateRequestDto): Response<ActivateResponseDto>

    @POST("api/v1/auth/challenge")
    suspend fun createChallenge(@Body body: ChallengeRequestDto): Response<ChallengeResponseDto>

    @POST("api/v1/auth/token")
    suspend fun exchangeToken(@Body body: TokenExchangeRequestDto): Response<TokenExchangeResponseDto>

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
    @POST("api/v1/owner/auth/login")
    suspend fun ownerLogin(@Body body: OwnerLoginRequestDto): Response<OwnerSessionResponseDto>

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
        @Part file: MultipartBody.Part,
        @Part("title") title: RequestBody,
        @Part("recipient_label") recipientLabel: RequestBody,
        @Part("owner_note") ownerNote: RequestBody,
        @Part("folder_id") folderId: RequestBody? = null,
    ): Response<OwnerDocumentUploadResponseDto>


    @POST("api/v1/owner/folders")
    suspend fun ownerCreateFolder(@Header("Authorization") authorization: String, @Body body: FolderCreateRequestDto): Response<OwnerFolderItemDto>

    @GET("api/v1/owner/folders")
    suspend fun ownerListFolders(@Header("Authorization") authorization: String): Response<List<OwnerFolderItemDto>>

    @PATCH("api/v1/owner/folders/{folderId}")
    suspend fun ownerRenameFolder(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
        @Body body: FolderCreateRequestDto,
    ): Response<OwnerFolderItemDto>

    @POST("api/v1/owner/folders/{folderId}/documents/{documentId}")
    suspend fun ownerAddDocumentToFolder(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
        @Path("documentId") documentId: String,
    ): Response<OwnerDocumentUploadResponseDto>

    @DELETE("api/v1/owner/folders/{folderId}/documents/{documentId}")
    suspend fun ownerRemoveDocumentFromFolder(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
        @Path("documentId") documentId: String,
    ): Response<OwnerActionResponseDto>

    @DELETE("api/v1/owner/folders/{folderId}")
    suspend fun ownerDeleteFolder(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
    ): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/folders/{folderId}/assign")
    suspend fun ownerAssignFolder(@Header("Authorization") authorization: String, @Path("folderId") folderId: String, @Body body: FolderAssignRequestDto): Response<FolderAssignmentResponseDto>

    @POST("api/v1/owner/folders/{folderId}/revoke")
    suspend fun ownerRevokeFolderAccess(
        @Header("Authorization") authorization: String,
        @Path("folderId") folderId: String,
    ): Response<FolderRevokeResponseDto>

    @GET("api/v1/owner/renewal-requests")
    suspend fun ownerListRenewalRequests(@Header("Authorization") authorization: String): Response<List<OwnerRenewalRequestItemDto>>

    @POST("api/v1/owner/renewal-requests/{requestId}/decision")
    suspend fun ownerDecideRenewal(@Header("Authorization") authorization: String, @Path("requestId") requestId: String, @Body body: RenewalDecisionRequestDto): Response<OwnerActionResponseDto>

    @GET("api/v1/owner/notifications")
    suspend fun ownerNotifications(@Header("Authorization") authorization: String): Response<NotificationListDto>

    @PATCH("api/v1/owner/notifications/{notificationId}")
    suspend fun ownerMarkNotificationRead(@Header("Authorization") authorization: String, @Path("notificationId") notificationId: String, @Body body: NotificationReadRequestDto): Response<OwnerActionResponseDto>

    @DELETE("api/v1/owner/documents/{documentId}")
    suspend fun ownerDeleteDocument(
        @Header("Authorization") authorization: String,
        @Path("documentId") documentId: String,
    ): Response<OwnerActionResponseDto>

    @GET("api/v1/owner/documents")
    suspend fun ownerListDocuments(
        @Header("Authorization") authorization: String,
    ): Response<List<OwnerDocumentItemDto>>

    @GET("api/v1/owner/storage")
    suspend fun ownerStorageInventory(
        @Header("Authorization") authorization: String,
    ): Response<OwnerStorageInventoryDto>

    @GET("api/v1/owner/access-history")
    suspend fun ownerAccessHistory(
        @Header("Authorization") authorization: String,
        @Query("limit") limit: Int = 50,
    ): Response<OwnerAccessHistoryDto>

    @DELETE("api/v1/owner/access-history")
    suspend fun ownerClearAccessHistory(
        @Header("Authorization") authorization: String,
    ): Response<OwnerAccessHistoryClearDto>

    @DELETE("api/v1/owner/storage/objects")
    suspend fun ownerDeleteOrphanStorageObject(
        @Header("Authorization") authorization: String,
        @Body body: DeleteStorageObjectRequestDto,
    ): Response<OwnerActionResponseDto>

    @POST("api/v1/owner/documents/{documentId}/activation-code")
    suspend fun ownerGenerateActivationCode(
        @Header("Authorization") authorization: String,
        @Path("documentId") documentId: String,
    ): Response<GenerateActivationCodeResponseDto>

    @POST("api/v1/owner/documents/{documentId}/recipients")
    suspend fun ownerCreateRecipientGrant(
        @Header("Authorization") authorization: String,
        @Path("documentId") documentId: String,
        @Body body: CreateRecipientGrantRequestDto,
    ): Response<GenerateActivationCodeResponseDto>

    @POST("api/v1/owner/grants/{grantId}/activation-code")
    suspend fun ownerReissueGrantActivationCode(
        @Header("Authorization") authorization: String,
        @Path("grantId") grantId: String,
    ): Response<GenerateActivationCodeResponseDto>

    @POST("api/v1/owner/grants/{grantId}/revoke")
    suspend fun ownerRevokeRecipientGrant(
        @Header("Authorization") authorization: String,
        @Path("grantId") grantId: String,
    ): Response<OwnerGrantItemDto>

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
    // Text-only Owner–Recipient chat endpoints.
    @GET("api/v1/owner/chat/grants/{grantId}/requests")
    suspend fun ownerListChatRequests(
        @Header("Authorization") authorization: String,
        @Path("grantId") grantId: String,
    ): Response<List<ChatRequestDto>>

    @POST("api/v1/owner/chat/conversations/{conversationId}/messages")
    suspend fun ownerSendChatMessage(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
        @Body body: ChatMessageCreateDto,
    ): Response<ChatMessageDto>

    @GET("api/v1/owner/chat/grants/{grantId}/messages")
    suspend fun ownerListChatMessages(
        @Header("Authorization") authorization: String,
        @Path("grantId") grantId: String,
    ): Response<List<ChatMessageDto>>

    @POST("api/v1/owner/chat/grants/{grantId}/seen")
    suspend fun ownerMarkChatSeen(
        @Header("Authorization") authorization: String,
        @Path("grantId") grantId: String,
    ): Response<ChatSeenResponseDto>

    @GET("api/v1/owner/chat/grants/{grantId}/review-queue")
    suspend fun ownerListChatReviewQueue(
        @Header("Authorization") authorization: String,
        @Path("grantId") grantId: String,
    ): Response<List<ChatMessageDto>>

    @POST("api/v1/owner/chat/messages/{messageId}/review")
    suspend fun ownerReviewChatMessage(
        @Header("Authorization") authorization: String,
        @Path("messageId") messageId: String,
        @Body body: ChatMessageDecisionDto,
    ): Response<ChatMessageDto>

    @POST("api/v1/owner/chat/grants/{grantId}/language-ban/reset")
    suspend fun ownerResetChatLanguageBan(
        @Header("Authorization") authorization: String,
        @Path("grantId") grantId: String,
    ): Response<OwnerActionResponseDto>

    @GET("api/v1/owner/chat/reports")
    suspend fun ownerListChatReports(
        @Header("Authorization") authorization: String,
    ): Response<List<ChatReportDto>>

    @POST("api/v1/owner/chat/reports/{reportId}/decision")
    suspend fun ownerDecideChatReport(
        @Header("Authorization") authorization: String,
        @Path("reportId") reportId: String,
        @Body body: ChatReportDecisionDto,
    ): Response<ChatReportDto>

    @POST("api/v1/owner/chat/conversations/{conversationId}/presence")
    suspend fun ownerChatPresence(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
    ): Response<ChatPresenceDto>

    @POST("api/v1/chat/requests")
    suspend fun recipientCreateChatRequest(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Body body: ChatRequestCreateDto,
    ): Response<ChatRequestDto>

    @GET("api/v1/chat/requests")
    suspend fun recipientListChatRequests(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<List<ChatRequestDto>>

    @POST("api/v1/owner/chat/requests/{requestId}/decision")
    suspend fun ownerDecideChatRequest(
        @Header("Authorization") authorization: String,
        @Path("requestId") requestId: String,
        @Body body: ChatRequestDecisionDto,
    ): Response<ChatRequestDto>

    @POST("api/v1/chat/conversations/{conversationId}/reports")
    suspend fun recipientCreateChatReport(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("conversationId") conversationId: String,
        @Body body: ChatReportCreateDto,
    ): Response<ChatReportDto>

    @POST("api/v1/chat/conversations/{conversationId}/messages")
    suspend fun recipientSendChatMessage(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("conversationId") conversationId: String,
        @Body body: ChatMessageCreateDto,
    ): Response<ChatMessageDto>

    @GET("api/v1/chat/conversations/{conversationId}/messages")
    suspend fun recipientListChatMessages(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("conversationId") conversationId: String,
    ): Response<List<ChatMessageDto>>

    @POST("api/v1/chat/conversations/{conversationId}/seen")
    suspend fun recipientMarkChatSeen(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("conversationId") conversationId: String,
    ): Response<ChatSeenResponseDto>

    @GET("api/v1/chat/conversations/{conversationId}/review-queue")
    suspend fun recipientListChatReviewQueue(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("conversationId") conversationId: String,
    ): Response<List<ChatMessageDto>>

    @POST("api/v1/chat/messages/{messageId}/review")
    suspend fun recipientReviewChatMessage(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("messageId") messageId: String,
        @Body body: ChatMessageDecisionDto,
    ): Response<ChatMessageDto>

    @POST("api/v1/chat/conversations/{conversationId}/presence")
    suspend fun recipientChatPresence(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("conversationId") conversationId: String,
    ): Response<ChatPresenceDto>

    @GET("api/v1/recipient/notifications")
    suspend fun recipientNotifications(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
    ): Response<NotificationListDto>

    @PATCH("api/v1/recipient/notifications/{notificationId}")
    suspend fun recipientMarkNotificationRead(
        @Header("Authorization") authorization: String,
        @Header("X-Device-Id") deviceId: String,
        @Header("X-Request-Timestamp") timestamp: String,
        @Header("X-Request-Nonce") nonce: String,
        @Header("X-Request-Signature") signature: String,
        @Path("notificationId") notificationId: String,
        @Body body: NotificationReadRequestDto,
    ): Response<OwnerActionResponseDto>

}
