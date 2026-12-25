package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import androidx.lifecycle.viewModelScope
import com.example.data.ChatConversationItemDto
import com.example.data.ChatReportDto
import com.example.data.ChatTimelineResponseDto
import com.example.data.GenerateActivationCodeResponseDto
import com.example.data.OwnerMfaEnrollResponseDto
import com.example.data.OwnerMfaConfirmResponseDto
import com.example.data.FolderAssignmentResponseDto
import com.example.data.OwnerFolderDto
import com.example.data.OwnerAccessHistoryDto
import com.example.data.OwnerStorageInventoryDto
import com.example.data.HealthDto
import com.example.data.OwnerDocumentItemDto
import com.example.data.GlobalDeviceBanDto
import com.example.data.RenewalRequestDto
import com.example.data.SecurityAuditEventDto
import com.example.data.VaultNotificationDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OwnerUiState(
    val serverUrl: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val serverUrlDraft: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val passphraseInput: String = "",
    val mfaCodeInput: String = "",
    val mfaBootstrapSecretInput: String = "",
    val mfaEnrollmentRequired: Boolean = false,
    val mfaSetupSecret: String? = null,
    val mfaSetupUri: String? = null,
    val mfaRecoveryCodes: List<String> = emptyList(),
    val hasSensitiveCredentialInput: Boolean = false,
    // Rotation credentials remain in this ViewModel's RAM only; they are never saved to state.
    val rotationCurrentPassphraseInput: String = "",
    val rotationNewPassphraseInput: String = "",
    val isAuthenticated: Boolean = false,
    val credentialVersion: Int = 0,
    val sessionExpiresAtEpoch: Long = 0L,
    val isBusy: Boolean = false,
    val documents: List<OwnerDocumentItemDto> = emptyList(),
    val folders: List<OwnerFolderDto> = emptyList(),
    val isFoldersBusy: Boolean = false,
    val foldersLoadError: String? = null,
    val storageInventory: OwnerStorageInventoryDto? = null,
    val isStorageInventoryBusy: Boolean = false,
    val storageInventoryError: String? = null,
    val storageCleanupStatus: String? = null,
    val globalDeviceBans: List<GlobalDeviceBanDto> = emptyList(),
    val isGlobalDeviceBansBusy: Boolean = false,
    val globalDeviceBansError: String? = null,
    val latestFolderAssignment: FolderAssignmentResponseDto? = null,
    val serviceHealth: HealthDto? = null,
    val isHealthBusy: Boolean = false,
    val healthError: String? = null,
    val latestGeneratedCode: GenerateActivationCodeResponseDto? = null,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
    val isCheckingSession: Boolean = false,
    val hasLoadedDocuments: Boolean = false,
    val isLoadingDocuments: Boolean = false,
    val documentsLoadError: String? = null,
    val chatConversations: List<ChatConversationItemDto> = emptyList(),
    val selectedChatTimeline: ChatTimelineResponseDto? = null,
    /** Selected conversation data must be re-read before another chat mutation. */
    val chatNeedsRefresh: Boolean = false,
    val selectedChatConversationId: String? = null,
    val isChatBusy: Boolean = false,
    val chatError: String? = null,
    val chatStatus: String? = null,
    val chatReports: List<ChatReportDto> = emptyList(),
    val isChatReportsBusy: Boolean = false,
    val chatReportsError: String? = null,
    val renewalRequests: List<RenewalRequestDto> = emptyList(),
    val activityNotifications: List<VaultNotificationDto> = emptyList(),
    val securityAuditEvents: List<SecurityAuditEventDto> = emptyList(),
    val accessHistory: OwnerAccessHistoryDto? = null,
    val isActivityBusy: Boolean = false,
    val renewalRequestsError: String? = null,
    val activityNotificationsError: String? = null,
    val auditHistoryError: String? = null,
    val accessHistoryError: String? = null,
    val uploadProgressPercent: Int? = null,
    val uploadOverallProgressPercent: Int? = null,
    val uploadCurrentFileName: String? = null,
    val uploadCompletedFiles: Int = 0,
    val uploadTotalFiles: Int = 0,
    val uploadFailedFileName: String? = null,
    val uploadStage: String? = null,
)

data class OwnerPdfUploadSource(
    val sourceIdentity: String,
    val fileName: String,
    val title: String,
    val sizeBytes: Long,
    val readBytes: suspend () -> ByteArray,
)

class OwnerViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private var activeChatOperation: Job? = null
    private var ownerOperationsJob = SupervisorJob(viewModelScope.coroutineContext[Job])
    private var ownerOperationsScope = CoroutineScope(viewModelScope.coroutineContext + ownerOperationsJob)

    private fun launchChatOperation(block: suspend () -> Unit) {
        activeChatOperation?.cancel()
        val operation = ownerOperationsScope.launch(start = CoroutineStart.LAZY) {
            block()
        }
        activeChatOperation = operation
        operation.invokeOnCompletion {
            if (activeChatOperation === operation) activeChatOperation = null
        }
        operation.start()
    }

    // Identity-tracked only; never exposed through UI state, saved state or logs.
    private var activeUploadBuffer: ByteArray? = null
    private var pendingUploadBatch: List<OwnerPdfUploadSource>? = null
    private var pendingUploadRecipientLabel: String? = null
    private var pendingUploadOwnerNote: String = ""
    private var pendingUploadFolderId: String? = null
    private var ownerSessionExpiryJob: Job? = null

    private fun cancelOwnerOperations() {
        ownerOperationsJob.cancel()
        ownerOperationsJob = SupervisorJob(viewModelScope.coroutineContext[Job])
        ownerOperationsScope = CoroutineScope(viewModelScope.coroutineContext + ownerOperationsJob)
        activeChatOperation = null
        activeUploadBuffer?.fill(0)
        activeUploadBuffer = null
        pendingUploadBatch = null
        pendingUploadRecipientLabel = null
        pendingUploadOwnerNote = ""
        pendingUploadFolderId = null
    }

    private val _uiState = MutableStateFlow(OwnerUiState(isCheckingSession = true))
    val uiState: StateFlow<OwnerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val savedUrl = repository.loadSavedServerUrl()
                val hasOwnerToken = repository.ownerSessionToken() != null
                val expiresAt = repository.ownerSessionExpiresAtEpoch()
                val hasActiveOwnerSession = hasOwnerToken && expiresAt > 0L
                _uiState.update {
                    it.copy(
                        serverUrl = savedUrl,
                        serverUrlDraft = savedUrl,
                        isAuthenticated = hasActiveOwnerSession,
                        credentialVersion = repository.ownerCredentialVersion(),
                        sessionExpiresAtEpoch = if (hasActiveOwnerSession) expiresAt else 0L,
                        isCheckingSession = false,
                    )
                }
                if (hasActiveOwnerSession) scheduleOwnerSessionExpiry(expiresAt)
                else if (hasOwnerToken) repository.ownerLogout(savedUrl)
                // Welcome requires an explicit URL confirmation before checking health
                // and beginning the cinematic vault camera approach.
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingSession = false,
                        errorBanner = error.message ?: "The saved Owner session could not be restored.",
                    )
                }
            }
        }
    }

    fun updatePassphrase(value: String) {
        _uiState.update {
            it.copy(
                passphraseInput = value.take(256),
                hasSensitiveCredentialInput = value.isNotEmpty() ||
                    it.mfaCodeInput.isNotEmpty() || it.mfaBootstrapSecretInput.isNotEmpty(),
                errorBanner = null,
            )
        }
    }

    fun updateMfaCode(value: String) {
        val cleaned = value.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(32)
        _uiState.update {
            it.copy(
                mfaCodeInput = cleaned,
                hasSensitiveCredentialInput = it.passphraseInput.isNotEmpty() ||
                    it.mfaBootstrapSecretInput.isNotEmpty() || cleaned.isNotEmpty(),
                errorBanner = null,
            )
        }
    }

    fun updateMfaBootstrapSecret(value: String) {
        val next = value.take(256)
        _uiState.update {
            it.copy(
                mfaBootstrapSecretInput = next,
                hasSensitiveCredentialInput = it.passphraseInput.isNotEmpty() ||
                    it.mfaCodeInput.isNotEmpty() || next.isNotEmpty(),
                errorBanner = null,
            )
        }
    }

    fun beginMfaEnrollment() {
        val current = _uiState.value
        if (current.isBusy || current.passphraseInput.length < 8) return
        if (current.mfaBootstrapSecretInput.length < 32) {
            _uiState.update { it.copy(errorBanner = "Enter the server-provisioned Owner MFA enrollment key.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val result = repository.ownerMfaEnroll(
                current.serverUrl,
                current.passphraseInput,
                current.mfaBootstrapSecretInput,
            )) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isBusy = false, errorBanner = result.message)
                }
                is VaultResult.Success -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        mfaEnrollmentRequired = true,
                        mfaSetupSecret = result.data.secretBase32,
                        mfaSetupUri = result.data.otpauthUri,
                        mfaBootstrapSecretInput = "",
                        hasSensitiveCredentialInput = true,
                        statusBanner = "Authenticator setup is ready. Add the secret to your authenticator app, then confirm with its current six-digit code.",
                    )
                }
            }
        }
    }

    fun confirmMfaEnrollment() {
        val current = _uiState.value
        if (current.isBusy || current.passphraseInput.length < 8) return
        if (current.mfaCodeInput.length != 6 || !current.mfaCodeInput.all { it in '0'..'9' }) {
            _uiState.update { it.copy(errorBanner = "Enter the current six-digit authenticator code to finish setup.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val result = repository.ownerMfaConfirm(
                current.serverUrl,
                current.passphraseInput,
                current.mfaCodeInput,
            )) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isBusy = false, errorBanner = result.message)
                }
                is VaultResult.Success -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        mfaEnrollmentRequired = false,
                        mfaSetupSecret = null,
                        mfaSetupUri = null,
                        mfaCodeInput = "",
                        mfaRecoveryCodes = result.data.recoveryCodes,
                        hasSensitiveCredentialInput = true,
                        statusBanner = "Owner MFA is enabled. Save the ten one-time recovery codes before continuing.",
                    )
                }
            }
        }
    }

    fun clearMfaRecoveryCodes() {
        _uiState.update {
            it.copy(
                mfaRecoveryCodes = emptyList(),
                hasSensitiveCredentialInput = it.passphraseInput.isNotEmpty() ||
                    it.mfaCodeInput.isNotEmpty() || it.mfaBootstrapSecretInput.isNotEmpty(),
            )
        }
    }

    fun signIn() {
        val current = _uiState.value
        if (current.isBusy || current.isCheckingSession) return
        if (current.passphraseInput.length < 8) {
            _uiState.update { it.copy(errorBanner = "Enter your Owner Admin Passphrase (at least 8 characters).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val res = repository.ownerLogin(
                    current.serverUrl,
                    current.passphraseInput,
                    current.mfaCodeInput,
                )) {
                    is VaultResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                mfaEnrollmentRequired = res.code == "OWNER_MFA_SETUP_REQUIRED" || it.mfaEnrollmentRequired,
                                errorBanner = if (res.code == "OWNER_MFA_SETUP_REQUIRED") {
                                    "Owner MFA must be enrolled before first sign-in. Use the server-provisioned enrollment key below."
                                } else {
                                    res.message
                                },
                            )
                        }
                    }
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                passphraseInput = "",
                                mfaCodeInput = "",
                                mfaBootstrapSecretInput = "",
                                mfaEnrollmentRequired = false,
                                mfaSetupSecret = null,
                                mfaSetupUri = null,
                                mfaRecoveryCodes = emptyList(),
                                hasSensitiveCredentialInput = false,
                                isAuthenticated = true,
                                hasLoadedDocuments = false,
                                isLoadingDocuments = false,
                                documentsLoadError = null,
                                documents = emptyList(),
                                credentialVersion = res.data,
                                sessionExpiresAtEpoch = repository.ownerSessionExpiresAtEpoch(),
                                statusBanner = "Authenticated (Credential v${res.data}).",
                            )
                        }
                        scheduleOwnerSessionExpiry(repository.ownerSessionExpiresAtEpoch())
                        refreshDocuments()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = error.message ?: "Owner authentication could not be completed. Check the connection and retry.",
                    )
                }
            }
        }
    }

    fun refreshDocuments() {
        if (_uiState.value.let { it.isBusy || it.isFoldersBusy }) return
        val serverUrl = _uiState.value.serverUrl

        // Claim the shared busy state before launching work so authentication and the
        // workspace entry effect cannot start duplicate document-list requests.
        _uiState.update {
            it.copy(
                isBusy = true,
                isLoadingDocuments = true,
                errorBanner = null,
                documentsLoadError = null,
            )
        }

        ownerOperationsScope.launch {
            try {
            when (val res = repository.ownerListDocuments(serverUrl)) {
                is VaultResult.Failure -> {
                    if (res.code in OWNER_SESSION_FAILURE_CODES) {
                        handleOwnerFailure(res)
                    } else {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                hasLoadedDocuments = true,
                                isLoadingDocuments = false,
                                documentsLoadError = res.message,
                                errorBanner = res.message,
                            )
                        }
                    }
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            documents = res.data,
                            hasLoadedDocuments = true,
                            isLoadingDocuments = false,
                            documentsLoadError = null,
                        )
                    }
                    refreshFolders()
                    refreshStorageInventory()
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isLoadingDocuments = false,
                        hasLoadedDocuments = true,
                        documentsLoadError = error.message ?: "Document records could not be refreshed.",
                        errorBanner = error.message ?: "Document records could not be refreshed.",
                    )
                }
            }
        }
    }

    fun updateServerUrlDraft(value: String) {
        _uiState.update {
            it.copy(
                serverUrlDraft = value.take(2048),
                healthError = null,
            )
        }
    }

    fun reopenServerSettings() {
        if (_uiState.value.isHealthBusy) return
        _uiState.update { it.copy(serviceHealth = null, healthError = null) }
    }

    fun connectToServer(onConnected: (String) -> Unit = {}) {
        val current = _uiState.value
        if (current.isCheckingSession || current.isHealthBusy || current.isBusy) return

        val normalizedUrl = repository.currentServerUrlOrDefault(current.serverUrlDraft).getOrElse { error ->
            _uiState.update {
                it.copy(
                    serviceHealth = null,
                    healthError = error.message ?: "Enter a valid HTTPS server URL.",
                )
            }
            return
        }
        val serverChanged = normalizedUrl != current.serverUrl
        val hasInFlightOwnerWork = current.isLoadingDocuments ||
            current.isFoldersBusy ||
            current.isStorageInventoryBusy ||
            current.isActivityBusy ||
            current.isChatBusy ||
            current.isChatReportsBusy ||
            activeChatOperation?.isActive == true
        if (serverChanged && (activeUploadBuffer != null || hasInFlightOwnerWork)) {
            _uiState.update {
                it.copy(
                    healthError = "Wait for active Owner uploads, refreshes or messaging actions to finish before changing the server.",
                )
            }
            return
        }
        val detachedOwnerToken = if (serverChanged) {
            repository.detachOwnerSessionForServerChange()
        } else {
            null
        }

        if (serverChanged) {
            ownerSessionExpiryJob?.cancel()
            ownerSessionExpiryJob = null
            cancelOwnerOperations()
        }
        _uiState.update {
            it.copy(
                serverUrl = normalizedUrl,
                serverUrlDraft = normalizedUrl,
                isHealthBusy = true,
                serviceHealth = null,
                healthError = null,
                isAuthenticated = if (serverChanged) false else it.isAuthenticated,
                credentialVersion = if (serverChanged) 0 else it.credentialVersion,
                sessionExpiresAtEpoch = if (serverChanged) 0L else it.sessionExpiresAtEpoch,
                passphraseInput = "",
                mfaCodeInput = "",
                mfaBootstrapSecretInput = "",
                mfaEnrollmentRequired = false,
                mfaSetupSecret = null,
                mfaSetupUri = null,
                mfaRecoveryCodes = emptyList(),
                rotationCurrentPassphraseInput = "",
                rotationNewPassphraseInput = "",
                hasSensitiveCredentialInput = false,
                documents = if (serverChanged) emptyList() else it.documents,
                hasLoadedDocuments = if (serverChanged) false else it.hasLoadedDocuments,
                isLoadingDocuments = false,
                documentsLoadError = null,
                folders = if (serverChanged) emptyList() else it.folders,
                foldersLoadError = null,
                storageInventory = if (serverChanged) null else it.storageInventory,
                isStorageInventoryBusy = if (serverChanged) false else it.isStorageInventoryBusy,
                storageInventoryError = null,
                storageCleanupStatus = if (serverChanged) null else it.storageCleanupStatus,
                globalDeviceBans = if (serverChanged) emptyList() else it.globalDeviceBans,
                isGlobalDeviceBansBusy = if (serverChanged) false else it.isGlobalDeviceBansBusy,
                globalDeviceBansError = if (serverChanged) null else it.globalDeviceBansError,
                chatConversations = if (serverChanged) emptyList() else it.chatConversations,
                selectedChatTimeline = null,
                    chatNeedsRefresh = false,
                selectedChatConversationId = null,
                chatReports = if (serverChanged) emptyList() else it.chatReports,
                chatError = null,
                chatStatus = null,
                chatReportsError = null,
                renewalRequests = if (serverChanged) emptyList() else it.renewalRequests,
                activityNotifications = if (serverChanged) emptyList() else it.activityNotifications,
                securityAuditEvents = if (serverChanged) emptyList() else it.securityAuditEvents,
                accessHistory = if (serverChanged) null else it.accessHistory,
                accessHistoryError = null,
                renewalRequestsError = null,
                activityNotificationsError = null,
                auditHistoryError = null,
                latestGeneratedCode = null,
                latestFolderAssignment = null,
                statusBanner = if (serverChanged) "Server changed. Sign in to the Owner workspace again." else null,
                errorBanner = null,
            )
        }

        if (!detachedOwnerToken.isNullOrBlank()) {
            val previousUrl = current.serverUrl
            viewModelScope.launch(Dispatchers.IO) {
                // Best-effort remote logout uses the captured old token and old
                // endpoint; the token has already been removed from active memory.
                repository.logoutDetachedOwnerSession(previousUrl, detachedOwnerToken)
            }
        }

        viewModelScope.launch {
            try {
                when (val result = repository.checkServiceHealth(normalizedUrl)) {
                    is VaultResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isHealthBusy = false,
                                serviceHealth = null,
                                healthError = result.message,
                            )
                        }
                    }
                    is VaultResult.Success -> {
                        // Persist only after the selected origin returns a valid health response.
                        repository.saveServerUrl(normalizedUrl)
                        _uiState.update {
                            it.copy(
                                isHealthBusy = false,
                                serviceHealth = result.data,
                                healthError = null,
                            )
                        }
                        onConnected(normalizedUrl)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isHealthBusy = false,
                        serviceHealth = null,
                        healthError = error.message ?: "The selected server could not be saved or checked.",
                    )
                }
            }
        }
    }

    fun uploadPdfBatch(
        files: List<OwnerPdfUploadSource>,
        recipientLabel: String,
        ownerNote: String,
        folderId: String? = null,
    ): Boolean {
        if (_uiState.value.isBusy) return false
        if (files.isEmpty() || recipientLabel.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Choose at least one PDF and enter the intended Recipient name.") }
            return false
        }
        val maxBytes = 20L * 1024L * 1024L
        if (files.any { it.sizeBytes <= 0L || it.sizeBytes > maxBytes }) {
            _uiState.update {
                it.copy(errorBanner = "Every selected PDF must have a known size between 1 byte and 20 MiB.")
            }
            return false
        }
        if (files.sumOf { it.sizeBytes } <= 0L) return false

        pendingUploadBatch = files.toList()
        pendingUploadRecipientLabel = recipientLabel.trim()
        pendingUploadOwnerNote = ownerNote
        pendingUploadFolderId = folderId
        startPendingUploadBatch(0)
        return true
    }

    fun clearUploadBatchResult() {
        if (_uiState.value.isBusy) return
        pendingUploadBatch = null
        pendingUploadRecipientLabel = null
        pendingUploadOwnerNote = ""
        pendingUploadFolderId = null
        _uiState.update {
            it.copy(
                uploadProgressPercent = null,
                uploadOverallProgressPercent = null,
                uploadCurrentFileName = null,
                uploadCompletedFiles = 0,
                uploadTotalFiles = 0,
                uploadFailedFileName = null,
                uploadStage = null,
                errorBanner = null,
                statusBanner = null,
            )
        }
    }

    private fun startPendingUploadBatch(startIndex: Int) {
        val files = pendingUploadBatch ?: return
        val recipientLabel = pendingUploadRecipientLabel ?: return
        if (startIndex !in files.indices) return
        val ownerNote = pendingUploadOwnerNote
        val folderId = pendingUploadFolderId
        val serverUrl = _uiState.value.serverUrl
        val totalBytes = files.sumOf { it.sizeBytes }
        val alreadyUploadedBytes = files.take(startIndex).sumOf { it.sizeBytes }

        ownerOperationsScope.launch {
            var completedBytes = alreadyUploadedBytes
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorBanner = null,
                    statusBanner = null,
                    uploadProgressPercent = 0,
                    uploadOverallProgressPercent = ((completedBytes * 100L) / totalBytes).toInt(),
                    uploadCurrentFileName = null,
                    uploadCompletedFiles = startIndex,
                    uploadTotalFiles = files.size,
                    uploadFailedFileName = null,
                    uploadStage = "Preparing ${files.size} PDF upload(s)",
                )
            }

            for (index in startIndex until files.size) {
                val source = files[index]
                var bytes: ByteArray? = null
                try {
                    _uiState.update {
                        it.copy(
                            uploadCurrentFileName = source.fileName,
                            uploadProgressPercent = 0,
                            uploadCompletedFiles = index,
                            uploadTotalFiles = files.size,
                            uploadFailedFileName = null,
                            uploadStage = "Uploading ${index + 1} of ${files.size} · ${source.fileName}",
                        )
                    }
                    bytes = withContext(Dispatchers.IO) { source.readBytes() }
                    if (bytes.isEmpty() || bytes.size.toLong() != source.sizeBytes) {
                        throw IllegalStateException("The selected file size changed before upload. Select the PDF again.")
                    }
                    if (bytes.size > 20 * 1024 * 1024) {
                        throw IllegalArgumentException("PDF exceeds the 20 MiB upload limit.")
                    }
                    activeUploadBuffer = bytes

                    when (
                        val result = repository.ownerUploadPdf(
                            serverUrl = serverUrl,
                            pdfBytes = bytes,
                            fileName = source.fileName,
                            sourceIdentity = source.sourceIdentity,
                            title = source.title,
                            recipientLabel = recipientLabel,
                            ownerNote = ownerNote,
                            folderId = folderId,
                            onUploadProgress = { sentBytes, requestTotalBytes ->
                                val filePercent = if (requestTotalBytes > 0L) {
                                    ((sentBytes.coerceIn(0L, requestTotalBytes) * 100L) / requestTotalBytes)
                                        .toInt().coerceIn(0, 100)
                                } else {
                                    null
                                }
                                val sentPdfBytes = if (requestTotalBytes > 0L) {
                                    (source.sizeBytes * sentBytes.coerceIn(0L, requestTotalBytes)) / requestTotalBytes
                                } else {
                                    0L
                                }
                                val overallPercent = (
                                    ((completedBytes + sentPdfBytes) * 100L) / totalBytes
                                ).toInt().coerceIn(0, 99)
                                _uiState.update { current ->
                                    current.copy(
                                        uploadProgressPercent = filePercent,
                                        uploadOverallProgressPercent = overallPercent,
                                        uploadStage = if (filePercent != null && filePercent >= 100) {
                                            "Vault server finalizing ${source.fileName}"
                                        } else {
                                            "Uploading ${index + 1} of ${files.size} · ${source.fileName}"
                                        },
                                    )
                                }
                            },
                        )
                    ) {
                        is VaultResult.Failure -> {
                            handleOwnerFailure(result)
                            pendingUploadBatch = null
                            pendingUploadRecipientLabel = null
                            pendingUploadOwnerNote = ""
                            pendingUploadFolderId = null
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    uploadCurrentFileName = source.fileName,
                                    uploadCompletedFiles = index,
                                    uploadTotalFiles = files.size,
                                    uploadFailedFileName = source.fileName,
                                    uploadStage = "Upload stopped at ${index + 1} of ${files.size}",
                                )
                            }
                            if (result.code !in OWNER_SESSION_FAILURE_CODES) refreshDocuments()
                            return@launch
                        }
                        is VaultResult.Success -> {
                            completedBytes += source.sizeBytes
                            _uiState.update {
                                it.copy(
                                    uploadProgressPercent = 100,
                                    uploadOverallProgressPercent = ((completedBytes * 100L) / totalBytes)
                                        .toInt().coerceIn(0, 100),
                                    uploadCompletedFiles = index + 1,
                                    uploadTotalFiles = files.size,
                                    uploadStage = "Uploaded ${index + 1} of ${files.size} · ${source.fileName}",
                                    statusBanner = "Uploaded ${index + 1} of ${files.size} PDFs.",
                                )
                            }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    pendingUploadBatch = null
                    pendingUploadRecipientLabel = null
                    pendingUploadOwnerNote = ""
                    pendingUploadFolderId = null
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            uploadCurrentFileName = source.fileName,
                            uploadCompletedFiles = index,
                            uploadTotalFiles = files.size,
                            uploadFailedFileName = source.fileName,
                            uploadStage = "Upload stopped at ${index + 1} of ${files.size}",
                            errorBanner = error.message ?: "The PDF upload could not be completed.",
                        )
                    }
                    refreshDocuments()
                    return@launch
                } finally {
                    bytes?.fill(0)
                    if (activeUploadBuffer === bytes) activeUploadBuffer = null
                }
            }

            pendingUploadBatch = null
            pendingUploadRecipientLabel = null
            pendingUploadOwnerNote = ""
            pendingUploadFolderId = null
            _uiState.update {
                it.copy(
                    isBusy = false,
                    uploadProgressPercent = 100,
                    uploadOverallProgressPercent = 100,
                    uploadCurrentFileName = null,
                    uploadCompletedFiles = files.size,
                    uploadTotalFiles = files.size,
                    uploadFailedFileName = null,
                    uploadStage = "All ${files.size} PDFs uploaded successfully",
                    statusBanner = "Uploaded ${files.size} PDF(s) to the selected Recipient and folder.",
                )
            }
            refreshDocuments()
        }
    }

    fun generateActivationCode(documentId: String) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        ownerOperationsScope.launch {
            try {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerGenerateActivationCode(serverUrl, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            latestGeneratedCode = res.data,
                            statusBanner = "One-time code issued (${res.data.activationRef}). Shown once—share privately.",
                        )
                    }
                    refreshDocuments()
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        latestGeneratedCode = null,
                        errorBanner = error.message ?: "A one-time activation code could not be generated or confirmed. Refresh the document state before retrying.",
                    )
                }
            }
        }
    }

    fun dismissGeneratedCode() {
        _uiState.update { it.copy(latestGeneratedCode = null) }
    }


    fun refreshFolders() {
        val initial = _uiState.value
        if (!initial.isAuthenticated || initial.isBusy || initial.isFoldersBusy) return
        val serverUrl = initial.serverUrl
        _uiState.update { it.copy(isFoldersBusy = true, foldersLoadError = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerListFolders(serverUrl)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { current ->
                        if (!current.isAuthenticated || current.serverUrl != serverUrl) current
                        else current.copy(isFoldersBusy = false, foldersLoadError = result.message)
                    }
                }
                is VaultResult.Success -> {
                    _uiState.update { current ->
                        if (!current.isAuthenticated || current.serverUrl != serverUrl) current
                        else current.copy(
                            isFoldersBusy = false,
                            folders = result.data,
                            foldersLoadError = null,
                        )
                    }
                }
            }
        }
    }

    fun refreshStorageInventory() {
        if (_uiState.value.isStorageInventoryBusy || !_uiState.value.isAuthenticated) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update {
            it.copy(
                isStorageInventoryBusy = true,
                storageInventoryError = null,
                storageCleanupStatus = "Checking pending encrypted-object cleanup…",
            )
        }
        ownerOperationsScope.launch {
            val cleanupStatus = when (val cleanup = repository.ownerStorageCleanup(serverUrl)) {
                is VaultResult.Failure -> {
                    if (cleanup.code in OWNER_SESSION_FAILURE_CODES) {
                        handleOwnerFailure(cleanup)
                        return@launch
                    }
                    "Cleanup retry unavailable: ${cleanup.message}"
                }
                is VaultResult.Success -> {
                    val result = cleanup.data
                    when {
                        result.blocked > 0 ->
                            "Storage cleanup: ${result.blocked} record(s) blocked by key validation; manual review required."
                        result.retryPending > 0 ->
                            "Storage cleanup: ${result.deleted} removed; ${result.retryPending} retained for retry."
                        result.deleted > 0 ->
                            "Storage cleanup: ${result.deleted} expired encrypted object(s) removed."
                        result.checked == 0 ->
                            "Storage cleanup: no expired cleanup records."
                        else ->
                            "Storage cleanup: referenced objects preserved; no deletion needed."
                    }
                }
            }

            when (val result = repository.ownerStorageInventory(serverUrl)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { current ->
                        if (!current.isAuthenticated || current.serverUrl != serverUrl) current
                        else current.copy(
                            isStorageInventoryBusy = false,
                            storageInventoryError = result.message,
                            storageCleanupStatus = cleanupStatus,
                        )
                    }
                }
                is VaultResult.Success -> {
                    _uiState.update { current ->
                        if (!current.isAuthenticated || current.serverUrl != serverUrl) current
                        else current.copy(
                            isStorageInventoryBusy = false,
                            storageInventory = result.data,
                            storageInventoryError = null,
                            storageCleanupStatus = cleanupStatus,
                        )
                    }
                }
            }
        }
    }

    private fun canStartFolderMutation(): Boolean =
        _uiState.value.let {
            it.isAuthenticated && !it.isBusy && !it.isFoldersBusy &&
                pendingUploadBatch == null && it.uploadProgressPercent == null
        }

    fun createFolder(name: String) {
        if (name.isBlank() || !canStartFolderMutation()) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isBusy = true, isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerCreateFolder(serverUrl, name.trim())) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, statusBanner = "Created folder '${result.data.name}'.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun renameFolder(folderId: String, name: String) {
        if (name.isBlank() || !canStartFolderMutation()) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isBusy = true, isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerRenameFolder(serverUrl, folderId, name.trim())) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, statusBanner = "Renamed folder to '${result.data.name}'.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun deleteFolder(folderId: String) {
        if (!canStartFolderMutation()) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isBusy = true, isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerDeleteFolder(serverUrl, folderId)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(isBusy = false, isFoldersBusy = false, statusBanner = "Folder deleted. Its PDFs remain in the unfiled library.")
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun moveDocumentToFolder(documentId: String, folderId: String?) {
        if (!canStartFolderMutation()) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isBusy = true, isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerMoveDocumentToFolder(serverUrl, documentId, folderId)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, statusBanner = "Document folder updated.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun issueFolderActivationCodes(folderId: String) {
        if (!canStartFolderMutation()) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isBusy = true, isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerIssueFolderActivationCodes(serverUrl, folderId)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isBusy = false, isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false, isFoldersBusy = false,
                            latestFolderAssignment = result.data,
                            statusBanner = "Issued one private activation code for each PDF in '${result.data.folderName}'.",
                        )
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun dismissFolderAssignment() {
        _uiState.update { it.copy(latestFolderAssignment = null) }
    }

    fun deleteDocument(documentId: String) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerDeleteDocument(serverUrl, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(result)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            latestGeneratedCode = null,
                            latestFolderAssignment = null,
                            statusBanner = "The PDF and its prepared server copies were deleted; recipient access was revoked.",
                        )
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun toggleDocumentEnabled(documentId: String, enabled: Boolean) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        ownerOperationsScope.launch {
            try {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerToggleDocumentAccess(serverUrl, documentId, enabled)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = if (enabled) "Document access re-enabled." else "Document access disabled.",
                        )
                    }
                    refreshDocuments()
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = error.message ?: "The document access change could not be confirmed. Refresh document records before retrying.",
                    )
                }
            }
        }
    }

    fun revokeDevice(deviceId: String) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        ownerOperationsScope.launch {
            try {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerRevokeDevice(serverUrl, deviceId)) {
                is VaultResult.Failure -> {
                    if (res.code == "PREPARED_PAGE_CLEANUP_PENDING") {
                        _uiState.update { state ->
                            state.copy(
                                isBusy = false,
                                errorBanner = res.message,
                                statusBanner = "Device access has been revoked. Encrypted page cleanup is pending; use Retry secure cleanup on this device.",
                                documents = state.documents.map { document ->
                                    document.copy(
                                        boundDevices = document.boundDevices.map { device ->
                                            if (device.deviceId == deviceId) device.copy(isRevoked = true) else device
                                        },
                                    )
                                },
                            )
                        }
                    } else {
                        handleOwnerFailure(res)
                    }
                }
                is VaultResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            errorBanner = null,
                            statusBanner = "Device ${res.data.activationRef} remains revoked. Encrypted prepared-page cleanup is confirmed.",
                            documents = state.documents.map { document ->
                                document.copy(
                                    boundDevices = document.boundDevices.map { device ->
                                        if (device.deviceId == deviceId) res.data else device
                                    },
                                )
                            },
                        )
                    }
                    refreshDocuments()
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = error.message ?: "Device revocation could not be confirmed. Refresh bound-device records before retrying.",
                    )
                }
            }
        }
    }

    fun setDocumentGrantBanned(deviceId: String, banned: Boolean) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        ownerOperationsScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val result = repository.ownerSetDocumentGrantBan(serverUrl, deviceId, banned)) {
                    is VaultResult.Failure -> handleOwnerFailure(result)
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                statusBanner = if (banned) {
                                    "This recipient grant is blocked for its assigned document."
                                } else {
                                    "Document-specific grant ban removed."
                                },
                            )
                        }
                        refreshDocuments()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorBanner = error.message ?: "Document grant security change could not be confirmed.")
                }
            }
        }
    }

    fun setGlobalDeviceBanned(deviceId: String, keyFingerprint: String, banned: Boolean) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        ownerOperationsScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val result = repository.ownerSetGlobalDeviceBan(serverUrl, deviceId, keyFingerprint, banned)) {
                    is VaultResult.Failure -> handleOwnerFailure(result)
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                statusBanner = if (banned) {
                                    "Global device-key ban is active across FolioVault accounts and protected routes."
                                } else {
                                    "Global device-key ban removed."
                                },
                            )
                        }
                        refreshDocuments()
                        refreshGlobalDeviceBans()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorBanner = error.message ?: "Global device security change could not be confirmed.")
                }
            }
        }
    }

    fun refreshGlobalDeviceBans() {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isGlobalDeviceBansBusy) return
        val serverUrl = current.serverUrl
        _uiState.update { it.copy(isGlobalDeviceBansBusy = true, globalDeviceBansError = null) }
        ownerOperationsScope.launch {
            when (val result = repository.ownerListGlobalDeviceBans(serverUrl)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) {
                        handleOwnerFailure(result)
                    } else {
                        _uiState.update { state ->
                            if (!state.isAuthenticated || state.serverUrl != serverUrl) state
                            else state.copy(
                                isGlobalDeviceBansBusy = false,
                                globalDeviceBansError = result.message,
                            )
                        }
                    }
                }
                is VaultResult.Success -> _uiState.update { state ->
                    if (!state.isAuthenticated || state.serverUrl != serverUrl) state
                    else state.copy(
                        isGlobalDeviceBansBusy = false,
                        globalDeviceBans = result.data,
                        globalDeviceBansError = null,
                    )
                }
            }
        }
    }

    fun unbanGlobalDeviceKey(fingerprint: String) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        val normalizedFingerprint = fingerprint.trim().uppercase()
        ownerOperationsScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val result = repository.ownerUnbanGlobalDeviceKey(serverUrl, normalizedFingerprint)) {
                    is VaultResult.Failure -> handleOwnerFailure(result)
                    is VaultResult.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                isBusy = false,
                                globalDeviceBans = state.globalDeviceBans.filterNot {
                                    it.keyFingerprint.equals(normalizedFingerprint, ignoreCase = true)
                                },
                                documents = state.documents.map { document ->
                                    document.copy(
                                        boundDevices = document.boundDevices.map { device ->
                                            if (device.keyFingerprint.equals(normalizedFingerprint, ignoreCase = true)) {
                                                device.copy(isGlobalDeviceBanned = false)
                                            } else device
                                        },
                                    )
                                },
                                statusBanner = "The installation-wide ban was cleared. Previously revoked document grants remain revoked; issue fresh activation codes where access is still needed.",
                                globalDeviceBansError = null,
                            )
                        }
                        refreshGlobalDeviceBans()
                        refreshDocuments()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorBanner = error.message ?: "Global device-key unban could not be confirmed.")
                }
            }
        }
    }

    fun updateRotationCurrentPassphrase(value: String) {
        _uiState.update {
            val next = value.take(256)
            it.copy(
                rotationCurrentPassphraseInput = next,
                hasSensitiveCredentialInput = next.isNotEmpty() || it.rotationNewPassphraseInput.isNotEmpty(),
                errorBanner = null,
            )
        }
    }

    fun updateRotationNewPassphrase(value: String) {
        _uiState.update {
            val next = value.take(256)
            it.copy(
                rotationNewPassphraseInput = next,
                hasSensitiveCredentialInput = it.rotationCurrentPassphraseInput.isNotEmpty() || next.isNotEmpty(),
                errorBanner = null,
            )
        }
    }

    fun clearCredentialRotationInputs() {
        _uiState.update {
            it.copy(
                rotationCurrentPassphraseInput = "",
                rotationNewPassphraseInput = "",
                hasSensitiveCredentialInput = false,
            )
        }
    }

    fun rotateCredential() {
        val current = _uiState.value
        if (current.isBusy) return
        val currentPassphrase = current.rotationCurrentPassphraseInput
        val newPassphrase = current.rotationNewPassphraseInput
        if (currentPassphrase.length !in 8..256) {
            _uiState.update { it.copy(errorBanner = "Current passphrase must be between 8 and 256 characters.") }
            return
        }
        if (newPassphrase.length !in 14..256) {
            _uiState.update { it.copy(errorBanner = "New passphrase must be between 14 and 256 characters.") }
            return
        }
        if (currentPassphrase == newPassphrase) {
            _uiState.update { it.copy(errorBanner = "New passphrase must differ from the current passphrase.") }
            return
        }
        val serverUrl = _uiState.value.serverUrl
        ownerOperationsScope.launch {
            try {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerRotateCredential(serverUrl, currentPassphrase, newPassphrase)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    val expiresAt = repository.ownerSessionExpiresAtEpoch()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            credentialVersion = res.data,
                            sessionExpiresAtEpoch = expiresAt,
                            rotationCurrentPassphraseInput = "",
                            rotationNewPassphraseInput = "",
                            hasSensitiveCredentialInput = false,
                            statusBanner = "Admin credential rotated to v${res.data}. Prior sessions revoked.",
                        )
                    }
                    scheduleOwnerSessionExpiry(expiresAt)
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = error.message ?: "Credential rotation could not be confirmed. Check the Owner session before retrying.",
                    )
                }
            }
        }
    }

    fun revokeAllSessions() {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        ownerOperationsScope.launch {
            try {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorBanner = null,
                    rotationCurrentPassphraseInput = "",
                    rotationNewPassphraseInput = "",
                    hasSensitiveCredentialInput = false,
                )
            }
            when (val res = repository.ownerRevokeAllSessions(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    ownerSessionExpiryJob?.cancel()
                    ownerSessionExpiryJob = null
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAuthenticated = false,
                            rotationCurrentPassphraseInput = "",
                            rotationNewPassphraseInput = "",
                            hasSensitiveCredentialInput = false,
                            documents = emptyList(),
                            hasLoadedDocuments = false,
                            isLoadingDocuments = false,
                            documentsLoadError = null,
                            latestGeneratedCode = null,
                            latestFolderAssignment = null,
                            folders = emptyList(),
                            foldersLoadError = null,
                            storageInventory = null,
                            isStorageInventoryBusy = false,
                            storageInventoryError = null,
                            storageCleanupStatus = null,
                            globalDeviceBans = emptyList(),
                            isGlobalDeviceBansBusy = false,
                            globalDeviceBansError = null,
                            chatConversations = emptyList(),
                            selectedChatTimeline = null,
                    chatNeedsRefresh = false,
                            selectedChatConversationId = null,
                            isChatBusy = false,
                            chatError = null,
                            chatReports = emptyList(),
                            isChatReportsBusy = false,
                            chatReportsError = null,
                            renewalRequests = emptyList(),
                            activityNotifications = emptyList(),
                            securityAuditEvents = emptyList(),
                            accessHistory = null,
                            isActivityBusy = false,
                            renewalRequestsError = null,
                            activityNotificationsError = null,
                            auditHistoryError = null,
                            accessHistoryError = null,
                            uploadProgressPercent = null,
                            uploadOverallProgressPercent = null,
                            uploadCurrentFileName = null,
                            uploadCompletedFiles = 0,
                            uploadTotalFiles = 0,
                            uploadFailedFileName = null,
                            uploadStage = null,
                            sessionExpiresAtEpoch = 0L,
                            statusBanner = "Revoked ${res.data} owner session(s).",
                        )
                    }
                    cancelOwnerOperations()
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = error.message ?: "Session revocation could not be confirmed. Check the Owner session before retrying.",
                    )
                }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isBusy) return
        ownerSessionExpiryJob?.cancel()
        ownerSessionExpiryJob = null
        cancelOwnerOperations()
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    isAuthenticated = false,
                    passphraseInput = "",
                    rotationCurrentPassphraseInput = "",
                    rotationNewPassphraseInput = "",
                    hasSensitiveCredentialInput = false,
                    documents = emptyList(),
                    hasLoadedDocuments = false,
                    isLoadingDocuments = false,
                    documentsLoadError = null,
                    folders = emptyList(),
                    isFoldersBusy = false,
                    foldersLoadError = null,
                    storageInventory = null,
                    isStorageInventoryBusy = false,
                    storageInventoryError = null,
                    storageCleanupStatus = null,
                    globalDeviceBans = emptyList(),
                    isGlobalDeviceBansBusy = false,
                    globalDeviceBansError = null,
                    latestGeneratedCode = null,
                    latestFolderAssignment = null,
                    renewalRequests = emptyList(),
                    activityNotifications = emptyList(),
                    securityAuditEvents = emptyList(),
                    accessHistory = null,
                    isActivityBusy = false,
                    renewalRequestsError = null,
                    activityNotificationsError = null,
                    auditHistoryError = null,
                    accessHistoryError = null,
                    chatConversations = emptyList(),
                    selectedChatTimeline = null,
                    chatNeedsRefresh = false,
                    selectedChatConversationId = null,
                    isChatBusy = false,
                    chatError = null,
                    chatStatus = null,
                    chatReports = emptyList(),
                    isChatReportsBusy = false,
                    chatReportsError = null,
                    uploadProgressPercent = null,
                    uploadOverallProgressPercent = null,
                    uploadCurrentFileName = null,
                    uploadCompletedFiles = 0,
                    uploadTotalFiles = 0,
                    uploadFailedFileName = null,
                    uploadStage = null,
                    sessionExpiresAtEpoch = 0L,
                )
            }
            val logoutResult = try {
                repository.ownerLogout(serverUrl)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                VaultResult.Failure(
                    "LOCAL_SIGN_OUT_REMOTE_UNCONFIRMED",
                    "The local session was cleared, but the vault server did not confirm remote logout.",
                )
            }
            val remoteLogoutError = (logoutResult as? VaultResult.Failure)?.message
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isAuthenticated = false,
                    rotationCurrentPassphraseInput = "",
                    rotationNewPassphraseInput = "",
                    hasSensitiveCredentialInput = false,
                    documents = emptyList(),
                    hasLoadedDocuments = false,
                    isLoadingDocuments = false,
                    documentsLoadError = null,
                    latestGeneratedCode = null,
                    latestFolderAssignment = null,
                    folders = emptyList(),
                    foldersLoadError = null,
                    storageInventory = null,
                    isStorageInventoryBusy = false,
                    storageInventoryError = null,
                    storageCleanupStatus = null,
                    globalDeviceBans = emptyList(),
                    isGlobalDeviceBansBusy = false,
                    globalDeviceBansError = null,
                    chatConversations = emptyList(),
                    selectedChatTimeline = null,
                    chatNeedsRefresh = false,
                    selectedChatConversationId = null,
                    isChatBusy = false,
                    chatError = null,
                    chatReports = emptyList(),
                    isChatReportsBusy = false,
                    chatReportsError = null,
                    renewalRequests = emptyList(),
                    activityNotifications = emptyList(),
                    securityAuditEvents = emptyList(),
                    accessHistory = null,
                    isActivityBusy = false,
                    renewalRequestsError = null,
                    activityNotificationsError = null,
                    auditHistoryError = null,
                    accessHistoryError = null,
                    sessionExpiresAtEpoch = 0L,
                    statusBanner = if (remoteLogoutError == null) {
                        "Signed out of Owner Console on this device."
                    } else {
                        "Local sign-out completed; remote logout was not confirmed."
                    },
                    errorBanner = remoteLogoutError,
                )
            }
        }
    }


    fun refreshActivity() {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isActivityBusy) return
        _uiState.update {
            it.copy(
                isActivityBusy = true,
                renewalRequestsError = null,
                activityNotificationsError = null,
                auditHistoryError = null,
                accessHistoryError = null,
            )
        }
        ownerOperationsScope.launch {
            try {
                val requests = repository.ownerListRenewalRequests(current.serverUrl)
                val notifications = repository.ownerNotifications(current.serverUrl)
                val auditHistory = repository.ownerAuditHistory(current.serverUrl)
                val accessHistory = repository.ownerAccessHistory(current.serverUrl)
                val requestsFailure = requests as? VaultResult.Failure
                val notificationsFailure = notifications as? VaultResult.Failure
                val auditFailure = auditHistory as? VaultResult.Failure
                val accessFailure = accessHistory as? VaultResult.Failure
                val sessionFailure = listOfNotNull(requestsFailure, notificationsFailure, auditFailure, accessFailure)
                    .firstOrNull { it.code in OWNER_SESSION_FAILURE_CODES }
                if (sessionFailure != null) {
                    _uiState.update {
                        it.copy(
                            isActivityBusy = false,
                            renewalRequestsError = requestsFailure?.message,
                            activityNotificationsError = notificationsFailure?.message,
                            auditHistoryError = auditFailure?.message,
                            accessHistoryError = accessFailure?.message,
                        )
                    }
                    handleOwnerFailure(sessionFailure)
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        isActivityBusy = false,
                        renewalRequests = (requests as? VaultResult.Success)?.data ?: state.renewalRequests,
                        activityNotifications = (notifications as? VaultResult.Success)?.data ?: state.activityNotifications,
                        securityAuditEvents = (auditHistory as? VaultResult.Success)?.data ?: state.securityAuditEvents,
                        accessHistory = (accessHistory as? VaultResult.Success)?.data ?: state.accessHistory,
                        renewalRequestsError = requestsFailure?.message,
                        activityNotificationsError = notificationsFailure?.message,
                        auditHistoryError = auditFailure?.message,
                        accessHistoryError = accessFailure?.message,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = error.message ?: "Owner activity could not be refreshed."
                _uiState.update {
                    it.copy(
                        isActivityBusy = false,
                        renewalRequestsError = message,
                        activityNotificationsError = message,
                        auditHistoryError = message,
                        accessHistoryError = message,
                    )
                }
            }
        }
    }

    fun loadMoreAccessHistory() {
        val current = _uiState.value
        val history = current.accessHistory ?: return
        if (
            !current.isAuthenticated ||
            current.isActivityBusy ||
            history.events.size >= history.totalCount
        ) return
        val offset = history.events.size
        _uiState.update { it.copy(isActivityBusy = true, accessHistoryError = null) }
        ownerOperationsScope.launch {
            try {
                when (val result = repository.ownerAccessHistory(current.serverUrl, offset = offset)) {
                    is VaultResult.Failure -> {
                        _uiState.update {
                            it.copy(isActivityBusy = false, accessHistoryError = result.message)
                        }
                        if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    }
                    is VaultResult.Success -> {
                        _uiState.update { state ->
                            val existing = state.accessHistory?.events.orEmpty()
                            val combined = (existing + result.data.events).distinctBy { it.eventId }
                            state.copy(
                                isActivityBusy = false,
                                accessHistory = result.data.copy(events = combined),
                                accessHistoryError = null,
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isActivityBusy = false,
                        accessHistoryError = error.message ?: "More PDF access history could not be loaded.",
                    )
                }
            }
        }
    }

    fun decideRenewal(requestId: String, approve: Boolean) {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isActivityBusy) return
        _uiState.update { it.copy(isActivityBusy = true, renewalRequestsError = null) }
        ownerOperationsScope.launch {
            try {
                when (val result = repository.ownerDecideRenewal(current.serverUrl, requestId, approve)) {
                    is VaultResult.Failure -> {
                        if (result.code in OWNER_SESSION_FAILURE_CODES) {
                            _uiState.update { it.copy(isActivityBusy = false) }
                            handleOwnerFailure(result)
                        } else {
                            _uiState.update {
                                it.copy(isActivityBusy = false, renewalRequestsError = result.message)
                            }
                        }
                    }
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isActivityBusy = false,
                                renewalRequestsError = null,
                                statusBanner = if (approve) {
                                    "A new 24-hour access period was approved."
                                } else {
                                    "The renewal request was declined."
                                },
                            )
                        }
                        refreshActivity()
                        refreshDocuments()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isActivityBusy = false,
                        renewalRequestsError = error.message ?: "The renewal decision could not be completed.",
                    )
                }
            }
        }
    }

    fun clearAuditHistory() {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isActivityBusy) return
        _uiState.update { it.copy(isActivityBusy = true, auditHistoryError = null) }
        ownerOperationsScope.launch {
            try {
                when (val cleared = repository.ownerClearAuditHistory(current.serverUrl)) {
                    is VaultResult.Failure -> {
                        _uiState.update { it.copy(isActivityBusy = false, auditHistoryError = cleared.message) }
                        if (cleared.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(cleared)
                    }
                    is VaultResult.Success -> {
                        when (val refreshed = repository.ownerAuditHistory(current.serverUrl)) {
                            is VaultResult.Success -> _uiState.update {
                                it.copy(
                                    isActivityBusy = false,
                                    securityAuditEvents = refreshed.data,
                                    auditHistoryError = null,
                                    statusBanner = "Cleared " + cleared.data.affectedRecords + " previous security audit record(s). Access and grants were unchanged.",
                                )
                            }
                            is VaultResult.Failure -> {
                                _uiState.update {
                                    it.copy(
                                        isActivityBusy = false,
                                        securityAuditEvents = emptyList(),
                                        auditHistoryError = "History was cleared, but the new audit marker could not be loaded: " + refreshed.message,
                                    )
                                }
                                if (refreshed.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(refreshed)
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isActivityBusy = false,
                        auditHistoryError = error.message ?: "Security audit history could not be cleared.",
                    )
                }
            }
        }
    }

    fun clearAccessHistory() {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isActivityBusy) return
        _uiState.update { it.copy(isActivityBusy = true, accessHistoryError = null) }
        ownerOperationsScope.launch {
            try {
                when (val cleared = repository.ownerClearAccessHistory(current.serverUrl)) {
                    is VaultResult.Failure -> {
                        _uiState.update { it.copy(isActivityBusy = false, accessHistoryError = cleared.message) }
                        if (cleared.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(cleared)
                    }
                    is VaultResult.Success -> {
                        when (val refreshed = repository.ownerAccessHistory(current.serverUrl)) {
                            is VaultResult.Success -> _uiState.update {
                                it.copy(
                                    isActivityBusy = false,
                                    accessHistory = refreshed.data,
                                    accessHistoryError = null,
                                    statusBanner = "Cleared " + cleared.data.deletedCount + " PDF access history record(s). Active access and grants were unchanged.",
                                )
                            }
                            is VaultResult.Failure -> {
                                _uiState.update {
                                    it.copy(
                                        isActivityBusy = false,
                                        accessHistory = OwnerAccessHistoryDto(totalCount = 0, events = emptyList()),
                                        accessHistoryError = "History was cleared, but the updated list could not be loaded: " + refreshed.message,
                                    )
                                }
                                if (refreshed.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(refreshed)
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isActivityBusy = false,
                        accessHistoryError = error.message ?: "PDF access history could not be cleared.",
                    )
                }
            }
        }
    }

    fun markActivityNotificationRead(notificationId: String) {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isActivityBusy) return
        _uiState.update { it.copy(isActivityBusy = true, activityNotificationsError = null) }
        ownerOperationsScope.launch {
            try {
                when (val result = repository.ownerMarkNotificationRead(current.serverUrl, notificationId)) {
                    is VaultResult.Failure -> {
                        if (result.code in OWNER_SESSION_FAILURE_CODES) {
                            _uiState.update { it.copy(isActivityBusy = false) }
                            handleOwnerFailure(result)
                        } else {
                            _uiState.update {
                                it.copy(isActivityBusy = false, activityNotificationsError = result.message)
                            }
                        }
                    }
                    is VaultResult.Success -> _uiState.update { state ->
                        state.copy(
                            isActivityBusy = false,
                            activityNotificationsError = null,
                            activityNotifications = state.activityNotifications.map {
                                if (it.id == notificationId) it.copy(isRead = true) else it
                            },
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isActivityBusy = false,
                        activityNotificationsError = error.message ?: "The notification could not be marked as read.",
                    )
                }
            }
        }
    }

    fun refreshChatInbox() {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatBusy) return
        val serverUrl = current.serverUrl
        launchChatOperation {
            try {
            _uiState.update { it.copy(isChatBusy = true, chatError = null) }
            when (val result = repository.ownerChatInbox(serverUrl)) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatError = result.message)
                }
                is VaultResult.Success -> _uiState.update {
                    it.copy(isChatBusy = false, chatConversations = result.data.conversations)
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isChatBusy = false,
                        chatError = error.message ?: "The conversation inbox could not be refreshed.",
                    )
                }
            }
        }
    }

    fun openChatConversation(conversationId: String) {
        if (conversationId.isBlank()) {
            clearSelectedChat()
            return
        }
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatBusy) return
        launchChatOperation {
            try {
            _uiState.update {
                it.copy(
                    isChatBusy = true,
                    selectedChatConversationId = conversationId,
                    selectedChatTimeline = null,
                    chatNeedsRefresh = false,
                    chatError = null,
                    chatStatus = null,
                )
            }
            when (val result = repository.ownerChatTimeline(current.serverUrl, conversationId)) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                }
                is VaultResult.Success -> _uiState.update {
                    it.copy(isChatBusy = false, selectedChatTimeline = result.data, chatNeedsRefresh = false)
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isChatBusy = false,
                        chatNeedsRefresh = true,
                        chatError = error.message ?: "The conversation could not be opened.",
                    )
                }
            }
        }
    }

    fun clearSelectedChat() {
        val hadActiveChatOperation = activeChatOperation != null
        activeChatOperation?.cancel()
        activeChatOperation = null
        _uiState.update {
            it.copy(
                selectedChatConversationId = null,
                selectedChatTimeline = null,
                chatNeedsRefresh = false,
                isChatBusy = if (hadActiveChatOperation) false else it.isChatBusy,
                chatError = null,
                chatStatus = null,
            )
        }
    }

    fun decideChatRequest(requestId: String, accept: Boolean) {
        val current = _uiState.value
        val conversationId = current.selectedChatConversationId ?: return
        if (!current.isAuthenticated || current.isChatBusy || current.chatNeedsRefresh) return
        launchChatOperation {
            var serverMutationSucceeded = false
            try {
                _uiState.update { it.copy(isChatBusy = true, chatError = null, chatStatus = null) }
                val result = if (accept) {
                repository.ownerAcceptChatRequest(current.serverUrl, conversationId, requestId)
            } else {
                repository.ownerRejectChatRequest(current.serverUrl, conversationId, requestId)
            }
            when (result) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                }
                is VaultResult.Success -> {
                    serverMutationSucceeded = true
                    _uiState.update { state ->
                        val decisionData = result.data
                        val previousTimeline = state.selectedChatTimeline
                            ?.takeIf { state.selectedChatConversationId == conversationId }
                        val updatedTimeline = previousTimeline?.let { timeline ->
                            val opening = decisionData.initialMessage
                            val messages = if (opening == null) {
                                timeline.messages
                            } else {
                                timeline.messages.map { message ->
                                    if (message.id == opening.id) {
                                        message.copy(
                                            moderationStatus = opening.moderationStatus,
                                            moderationReason = if (
                                                opening.moderationStatus.equals("rejected", ignoreCase = true)
                                            ) "request_declined" else null,
                                        )
                                    } else {
                                        message
                                    }
                                }
                            }
                            timeline.copy(
                                requestStatus = decisionData.status,
                                requests = listOf(decisionData) + timeline.requests.filterNot { it.id == decisionData.id },
                                messages = messages,
                            )
                        }
                        state.copy(
                            selectedChatTimeline = updatedTimeline ?: state.selectedChatTimeline,
                            chatStatus = if (accept) "Request accepted. Refreshing conversation…" else "Request declined. Refreshing conversation…",
                        )
                    }
                    val timelineResult = repository.ownerChatTimeline(current.serverUrl, conversationId)
                    val inboxResult = repository.ownerChatInbox(current.serverUrl)
                    _uiState.update { state ->
                        state.copy(
                            isChatBusy = false,
                            selectedChatTimeline = (timelineResult as? VaultResult.Success)?.data
                                ?: state.selectedChatTimeline,
                            chatNeedsRefresh = timelineResult !is VaultResult.Success,
                            chatConversations = (inboxResult as? VaultResult.Success)?.data?.conversations
                                ?: state.chatConversations,
                            chatError = (timelineResult as? VaultResult.Failure)?.message
                                ?: (inboxResult as? VaultResult.Failure)?.message,
                            chatStatus = if (accept) {
                                "Chat request accepted."
                            } else {
                                "Chat request declined."
                            },
                        )
                    }
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isChatBusy = false,
                        chatNeedsRefresh = serverMutationSucceeded,
                        chatError = if (serverMutationSucceeded) {
                            "The request decision was completed, but the conversation could not be refreshed: ${error.message ?: "Refresh failed."}"
                        } else {
                            error.message ?: "The chat request decision could not be completed."
                        },
                        chatStatus = if (serverMutationSucceeded) {
                            if (accept) "Request accepted. Refresh to view the updated conversation."
                            else "Request declined. Refresh to view the updated conversation."
                        } else {
                            it.chatStatus
                        },
                    )
                }
            }
        }
    }

    fun sendChatMessage(body: String) {
        val current = _uiState.value
        val conversationId = current.selectedChatConversationId ?: return
        if (!current.isAuthenticated || current.isChatBusy || current.chatNeedsRefresh) return
        if (body.isBlank()) return
        launchChatOperation {
            try {
            _uiState.update { it.copy(isChatBusy = true, chatError = null, chatStatus = null) }
            when (val result = repository.ownerSendChatMessage(current.serverUrl, conversationId, body)) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        val timeline = it.selectedChatTimeline
                        it.copy(
                            isChatBusy = false,
                            selectedChatTimeline = timeline?.copy(messages = timeline.messages + result.data),
                            chatNeedsRefresh = false,
                            chatStatus = "Message sent.",
                        )
                    }
                    refreshChatInbox()
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isChatBusy = false,
                        chatNeedsRefresh = true,
                        chatError = "The message outcome could not be confirmed: ${error.message ?: "Refresh failed."}",
                    )
                }
            }
        }
    }

    fun refreshChatReports(status: String = "open") {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatReportsBusy) return
        ownerOperationsScope.launch {
            try {
                _uiState.update { it.copy(isChatReportsBusy = true, chatReportsError = null) }
                when (val result = repository.ownerChatReports(current.serverUrl, status)) {
                    is VaultResult.Failure -> _uiState.update {
                        it.copy(isChatReportsBusy = false, chatReportsError = result.message)
                    }
                    is VaultResult.Success -> _uiState.update {
                        it.copy(isChatReportsBusy = false, chatReports = result.data)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isChatReportsBusy = false, chatReportsError = error.message ?: "The moderation queue could not be loaded.")
                }
            }
        }
    }

    fun reviewChatReport(reportId: String, decision: String, reviewNote: String = "") {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatReportsBusy) return
        ownerOperationsScope.launch {
            try {
                _uiState.update { it.copy(isChatReportsBusy = true, chatReportsError = null, chatStatus = null) }
                when (val result = repository.ownerReviewChatReport(current.serverUrl, reportId, decision, reviewNote)) {
                    is VaultResult.Failure -> _uiState.update {
                        it.copy(isChatReportsBusy = false, chatReportsError = result.message)
                    }
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isChatReportsBusy = false,
                                chatReports = it.chatReports.filterNot { report -> report.id == reportId },
                                chatStatus = when (decision) {
                                    "dismiss" -> "Report dismissed."
                                    "hide_message" -> "Reported message hidden and report resolved."
                                    "block_conversation" -> "Conversation messaging blocked and report resolved."
                                    else -> "Report reviewed."
                                },
                            )
                        }
                        if (_uiState.value.selectedChatConversationId == result.data.conversationId) {
                            openChatConversation(result.data.conversationId)
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isChatReportsBusy = false, chatReportsError = error.message ?: "The report review could not be completed.")
                }
            }
        }
    }

    fun manageChatConversation(action: String) {
        val current = _uiState.value
        val conversationId = current.selectedChatConversationId ?: return
        if (!current.isAuthenticated || current.isChatBusy || current.chatNeedsRefresh) return
        if (action !in setOf("close", "reopen", "block", "unblock")) return
        launchChatOperation {
            try {
                _uiState.update { it.copy(isChatBusy = true, chatError = null, chatStatus = null) }
                when (val result = repository.ownerChatLifecycle(current.serverUrl, conversationId, action)) {
                    is VaultResult.Failure -> _uiState.update {
                        it.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                    }
                    is VaultResult.Success -> {
                        val timeline = repository.ownerChatTimeline(current.serverUrl, conversationId)
                        val inbox = repository.ownerChatInbox(current.serverUrl)
                        _uiState.update { state ->
                            state.copy(
                                isChatBusy = false,
                                selectedChatTimeline = (timeline as? VaultResult.Success)?.data ?: state.selectedChatTimeline,
                                chatNeedsRefresh = timeline !is VaultResult.Success,
                                chatConversations = (inbox as? VaultResult.Success)?.data?.conversations ?: state.chatConversations,
                                chatError = (timeline as? VaultResult.Failure)?.message ?: (inbox as? VaultResult.Failure)?.message,
                                chatStatus = "Conversation action completed: " + action + ".",
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { it.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = "The conversation action outcome could not be confirmed: ${error.message ?: "Refresh failed."}") }
            }
        }
    }

    fun resetDeviceChatPolicy(deviceId: String) {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatBusy) return
        ownerOperationsScope.launch {
            try {
            _uiState.update {
                it.copy(isChatBusy = true, chatError = null, chatStatus = null)
            }
            when (val result = repository.ownerResetDevicePolicy(current.serverUrl, deviceId)) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatError = result.message)
                }
                is VaultResult.Success -> {
                    val affected = result.data.affectedRecords
                    _uiState.update {
                        it.copy(
                            isChatBusy = false,
                            chatStatus = if (affected > 0) {
                                "Messaging policy reset. $affected policy record(s) were cleared for this device key."
                            } else {
                                "The reset was accepted. No existing messaging-policy records needed clearing for this device key."
                            },
                        )
                    }
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isChatBusy = false,
                        chatError = error.message ?: "The device messaging policy could not be reset or confirmed.",
                    )
                }
            }
        }
    }

    private fun scheduleOwnerSessionExpiry(expiresAtEpoch: Long) {
        ownerSessionExpiryJob?.cancel()
        ownerSessionExpiryJob = null
        if (expiresAtEpoch <= 0L) return
        ownerSessionExpiryJob = viewModelScope.launch {
            val remainingSeconds = (expiresAtEpoch - (System.currentTimeMillis() / 1000L)).coerceAtLeast(0L)
            delay(remainingSeconds * 1000L)
            val current = _uiState.value
            if (current.isAuthenticated && current.sessionExpiresAtEpoch == expiresAtEpoch) {
                ownerSessionExpiryJob = null
                handleOwnerFailure(
                    VaultResult.Failure(
                        code = "OWNER_SESSION_EXPIRED",
                        message = "Your Owner session expired after 24 hours. Sign in again.",
                    ),
                    cancelExpiryJob = false,
                )
            }
        }
    }

    private suspend fun handleOwnerFailure(
        failure: VaultResult.Failure,
        cancelExpiryJob: Boolean = true,
    ) {
        val sessionExpired = failure.code in OWNER_SESSION_FAILURE_CODES
        if (!sessionExpired) {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBanner = failure.message,
                )
            }
            return
        }

        if (cancelExpiryJob) {
            ownerSessionExpiryJob?.cancel()
            ownerSessionExpiryJob = null
        }
        val serverUrl = _uiState.value.serverUrl

        // Clear private Owner state synchronously before invalidating in-flight requests.
        // A late success from an older request must not repopulate a signed-out workspace.
        _uiState.update {
            it.copy(
                // Keep sign-in disabled until the stale repository token is cleared.
                isBusy = true,
                isAuthenticated = false,
                passphraseInput = "",
                mfaCodeInput = "",
                mfaBootstrapSecretInput = "",
                mfaEnrollmentRequired = false,
                mfaSetupSecret = null,
                mfaSetupUri = null,
                mfaRecoveryCodes = emptyList(),
                rotationCurrentPassphraseInput = "",
                rotationNewPassphraseInput = "",
                hasSensitiveCredentialInput = false,
                documents = emptyList(),
                hasLoadedDocuments = false,
                isLoadingDocuments = false,
                documentsLoadError = null,
                folders = emptyList(),
                isFoldersBusy = false,
                foldersLoadError = null,
                storageInventory = null,
                isStorageInventoryBusy = false,
                storageInventoryError = null,
                storageCleanupStatus = null,
                globalDeviceBans = emptyList(),
                isGlobalDeviceBansBusy = false,
                globalDeviceBansError = null,
                latestGeneratedCode = null,
                latestFolderAssignment = null,
                renewalRequests = emptyList(),
                activityNotifications = emptyList(),
                securityAuditEvents = emptyList(),
                accessHistory = null,
                accessHistoryError = null,
                isActivityBusy = false,
                renewalRequestsError = null,
                activityNotificationsError = null,
                auditHistoryError = null,
                chatConversations = emptyList(),
                selectedChatTimeline = null,
                    chatNeedsRefresh = false,
                selectedChatConversationId = null,
                isChatBusy = false,
                chatError = null,
                chatStatus = null,
                chatReports = emptyList(),
                isChatReportsBusy = false,
                chatReportsError = null,
                uploadProgressPercent = null,
                uploadOverallProgressPercent = null,
                uploadCurrentFileName = null,
                uploadCompletedFiles = 0,
                uploadTotalFiles = 0,
                uploadFailedFileName = null,
                uploadStage = null,
                sessionExpiresAtEpoch = 0L,
                errorBanner = failure.message,
            )
        }
        cancelOwnerOperations()
        withContext(NonCancellable) {
            try {
                repository.ownerLogout(serverUrl)
            } catch (_: Exception) {
                // Local state and all in-flight request scopes are already invalidated.
            }
            // Re-enable sign-in only after repository logout has cleared the old token.
            _uiState.update { state ->
                if (state.isAuthenticated) state else state.copy(isBusy = false)
            }
        }
    }

    override fun onCleared() {
        ownerOperationsJob.cancel()
        activeUploadBuffer?.fill(0)
        activeUploadBuffer = null
        pendingUploadBatch = null
        pendingUploadRecipientLabel = null
        pendingUploadOwnerNote = ""
        pendingUploadFolderId = null
        ownerSessionExpiryJob?.cancel()
        ownerSessionExpiryJob = null
        super.onCleared()
    }

    private companion object {
        val OWNER_SESSION_FAILURE_CODES = setOf(
            "OWNER_AUTH_REQUIRED",
            "OWNER_SESSION_REVOKED",
            "OWNER_SESSION_EXPIRED",
            "OWNER_CREDENTIAL_REVOKED",
        )
    }
}
