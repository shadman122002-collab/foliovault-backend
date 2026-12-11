package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import androidx.lifecycle.viewModelScope
import com.example.data.ChatConversationItemDto
import com.example.data.ChatReportDto
import com.example.data.ChatTimelineResponseDto
import com.example.data.GenerateActivationCodeResponseDto
import com.example.data.FolderAssignmentResponseDto
import com.example.data.OwnerFolderDto
import com.example.data.OwnerStorageInventoryDto
import com.example.data.HealthDto
import com.example.data.OwnerDocumentItemDto
import com.example.data.RenewalRequestDto
import com.example.data.VaultNotificationDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OwnerUiState(
    val serverUrl: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val passphraseInput: String = "",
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
    val selectedChatConversationId: String? = null,
    val isChatBusy: Boolean = false,
    val chatError: String? = null,
    val chatStatus: String? = null,
    val chatReports: List<ChatReportDto> = emptyList(),
    val isChatReportsBusy: Boolean = false,
    val chatReportsError: String? = null,
    val renewalRequests: List<RenewalRequestDto> = emptyList(),
    val activityNotifications: List<VaultNotificationDto> = emptyList(),
    val isActivityBusy: Boolean = false,
    val renewalRequestsError: String? = null,
    val activityNotificationsError: String? = null,
    val uploadProgressPercent: Int? = null,
    val uploadOverallProgressPercent: Int? = null,
    val uploadCurrentFileName: String? = null,
    val uploadCompletedFiles: Int = 0,
    val uploadTotalFiles: Int = 0,
    val uploadFailedFileName: String? = null,
    val uploadStage: String? = null,
)

data class OwnerPdfUploadSource(
    val fileName: String,
    val title: String,
    val sizeBytes: Long,
    val readBytes: suspend () -> ByteArray,
)

class OwnerViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private var activeChatOperation: Job? = null

    private fun launchChatOperation(block: suspend () -> Unit) {
        activeChatOperation?.cancel()
        val operation = viewModelScope.launch(start = CoroutineStart.LAZY) {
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
    private var pendingUploadFailedIndex: Int? = null

    private val _uiState = MutableStateFlow(OwnerUiState(isCheckingSession = true))
    val uiState: StateFlow<OwnerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val savedUrl = repository.loadSavedServerUrl()
                val hasActiveOwnerSession = repository.ownerSessionToken() != null
                _uiState.update {
                    it.copy(
                        serverUrl = savedUrl,
                        isAuthenticated = hasActiveOwnerSession,
                        credentialVersion = repository.ownerCredentialVersion(),
                        sessionExpiresAtEpoch = repository.ownerSessionExpiresAtEpoch(),
                        isCheckingSession = false,
                    )
                }
                // The new UI verifies the saved host health before making Owner API requests.
                // Document hydration begins only after the Owner workspace is explicitly opened.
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

    fun updateServerUrl(value: String) {
        _uiState.update {
            it.copy(
                serverUrl = value,
                errorBanner = null,
                serviceHealth = null,
                healthError = null,
            )
        }
    }

    /**
     * Persist the initial server choice before the user enters the vault.
     * URL validation remains centralized in VaultRepository; this stores no credentials.
     */
    fun persistConnectionServerUrl(onComplete: (String?) -> Unit) {
        val normalizedUrl = repository.currentServerUrlOrDefault(_uiState.value.serverUrl).getOrElse {
            val message = it.message ?: "Enter a valid HTTPS vault server URL."
            _uiState.update { state -> state.copy(errorBanner = message) }
            onComplete(message)
            return
        }
        viewModelScope.launch {
            try {
                val previousUrl = repository.loadSavedServerUrl()
                val previousNormalized = repository.currentServerUrlOrDefault(previousUrl).getOrNull()
                val serverChanged = previousNormalized != normalizedUrl
                var previousLogoutWarning: String? = null

                // Owner tokens are vault-host scoped. Never carry a token from a previous
                // endpoint to a newly entered host; local clearing happens before the
                // best-effort logout request is sent only to the previous HTTPS host.
                if (
                    serverChanged &&
                    repository.ownerSessionToken() != null
                ) {
                    val logoutResult = repository.ownerLogout(previousNormalized ?: previousUrl)
                    previousLogoutWarning = (logoutResult as? VaultResult.Failure)?.message
                }

                repository.saveServerUrl(normalizedUrl)
                _uiState.update { state ->
                    state.copy(
                        serverUrl = normalizedUrl,
                        isAuthenticated = if (serverChanged) false else state.isAuthenticated,
                        passphraseInput = "",
                        hasSensitiveCredentialInput = false,
                        credentialVersion = if (serverChanged) 0 else state.credentialVersion,
                        sessionExpiresAtEpoch = if (serverChanged) 0L else state.sessionExpiresAtEpoch,
                        documents = if (serverChanged) emptyList() else state.documents,
                        hasLoadedDocuments = if (serverChanged) false else state.hasLoadedDocuments,
                        isLoadingDocuments = false,
                        documentsLoadError = null,
                        latestGeneratedCode = null,
                        latestFolderAssignment = null,
                        folders = if (serverChanged) emptyList() else state.folders,
                        foldersLoadError = null,
                        storageInventory = if (serverChanged) null else state.storageInventory,
                        isStorageInventoryBusy = false,
                        storageInventoryError = null,
                        chatConversations = if (serverChanged) emptyList() else state.chatConversations,
                        selectedChatTimeline = null,
                        selectedChatConversationId = null,
                        isChatBusy = false,
                        chatError = null,
                        chatReports = if (serverChanged) emptyList() else state.chatReports,
                        isChatReportsBusy = false,
                        chatReportsError = null,
                        statusBanner = if (previousLogoutWarning != null) {
                            "Previous Owner session was cleared locally. The previous server did not confirm remote logout."
                        } else if (serverChanged) {
                            "Previous Owner session cleared before connecting to the new vault server."
                        } else {
                            state.statusBanner
                        },
                        errorBanner = null,
                    )
                }
                onComplete(null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val message = "The vault server address could not be saved on this device. Check local storage and retry."
                _uiState.update { state -> state.copy(errorBanner = message) }
                onComplete(message)
            }
        }
    }

    fun updatePassphrase(value: String) {
        _uiState.update { it.copy(passphraseInput = value.take(256), errorBanner = null) }
    }

    fun setSensitiveCredentialInputPresent(present: Boolean) {
        _uiState.update { it.copy(hasSensitiveCredentialInput = present) }
    }

    fun signIn() {
        val current = _uiState.value
        if (current.isBusy) return
        if (current.passphraseInput.length < 8) {
            _uiState.update { it.copy(errorBanner = "Enter your Owner Admin Passphrase (at least 8 characters).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val res = repository.ownerLogin(current.serverUrl, current.passphraseInput)) {
                    is VaultResult.Failure -> {
                        _uiState.update { it.copy(isBusy = false, errorBanner = res.message) }
                    }
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                passphraseInput = "",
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
        if (_uiState.value.isBusy) return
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

        viewModelScope.launch {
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

    fun checkServiceHealth() {
        if (_uiState.value.isHealthBusy) return
        val serverUrl = _uiState.value.serverUrl

        // Claim synchronously so connection setup cannot consume a stale health result.
        _uiState.update {
            it.copy(
                isHealthBusy = true,
                serviceHealth = null,
                healthError = null,
            )
        }

        viewModelScope.launch {
            try {
                when (val result = repository.checkServiceHealth(serverUrl)) {
                    is VaultResult.Failure -> {
                        _uiState.update {
                            it.copy(isHealthBusy = false, healthError = result.message)
                        }
                    }
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isHealthBusy = false,
                                serviceHealth = result.data,
                                healthError = null,
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isHealthBusy = false,
                        serviceHealth = null,
                        healthError = error.message ?: "Service health could not be checked.",
                    )
                }
            }
        }
    }
    fun uploadPdf(
        pdfBytes: ByteArray,
        fileName: String,
        title: String,
        recipientLabel: String,
        ownerNote: String,
        folderId: String? = null,
    ): Boolean {
        activeUploadBuffer = pdfBytes
        val accepted = uploadPdfBatch(
            files = listOf(
                OwnerPdfUploadSource(
                    fileName = fileName,
                    title = title,
                    sizeBytes = pdfBytes.size.toLong(),
                    readBytes = { pdfBytes },
                ),
            ),
            recipientLabel = recipientLabel,
            ownerNote = ownerNote,
            folderId = folderId,
        )
        if (!accepted) {
            pdfBytes.fill(0)
            if (activeUploadBuffer === pdfBytes) activeUploadBuffer = null
        }
        return accepted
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
        pendingUploadFailedIndex = null
        startPendingUploadBatch(0)
        return true
    }

    fun clearUploadBatchResult() {
        if (_uiState.value.isBusy) return
        pendingUploadBatch = null
        pendingUploadRecipientLabel = null
        pendingUploadOwnerNote = ""
        pendingUploadFolderId = null
        pendingUploadFailedIndex = null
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

    fun retryFailedUpload() {
        val failedIndex = pendingUploadFailedIndex ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(errorBanner = null, statusBanner = null, uploadFailedFileName = null) }
        startPendingUploadBatch(failedIndex)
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

        viewModelScope.launch {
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
                            pendingUploadFailedIndex = index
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
                    pendingUploadFailedIndex = index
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
            pendingUploadFailedIndex = null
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
        viewModelScope.launch {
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
        if (_uiState.value.isFoldersBusy) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isFoldersBusy = true, foldersLoadError = null) }
        viewModelScope.launch {
            when (val result = repository.ownerListFolders(serverUrl)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isFoldersBusy = false, foldersLoadError = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(isFoldersBusy = false, folders = result.data, foldersLoadError = null)
                    }
                }
            }
        }
    }

    fun refreshStorageInventory() {
        if (_uiState.value.isStorageInventoryBusy || !_uiState.value.isAuthenticated) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isStorageInventoryBusy = true, storageInventoryError = null) }
        viewModelScope.launch {
            when (val result = repository.ownerStorageInventory(serverUrl)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { current ->
                        if (!current.isAuthenticated || current.serverUrl != serverUrl) current
                        else current.copy(
                            isStorageInventoryBusy = false,
                            storageInventoryError = result.message,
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
                        )
                    }
                }
            }
        }
    }

    fun createFolder(name: String) {
        if (name.isBlank() || _uiState.value.isFoldersBusy) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        viewModelScope.launch {
            when (val result = repository.ownerCreateFolder(serverUrl, name.trim())) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isFoldersBusy = false, statusBanner = "Created folder '${result.data.name}'.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun renameFolder(folderId: String, name: String) {
        if (name.isBlank() || _uiState.value.isFoldersBusy) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        viewModelScope.launch {
            when (val result = repository.ownerRenameFolder(serverUrl, folderId, name.trim())) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isFoldersBusy = false, statusBanner = "Renamed folder to '${result.data.name}'.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun deleteFolder(folderId: String) {
        if (_uiState.value.isFoldersBusy) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        viewModelScope.launch {
            when (val result = repository.ownerDeleteFolder(serverUrl, folderId)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(isFoldersBusy = false, statusBanner = "Folder deleted. Its PDFs remain in the unfiled library.")
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun moveDocumentToFolder(documentId: String, folderId: String?) {
        if (_uiState.value.isFoldersBusy) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        viewModelScope.launch {
            when (val result = repository.ownerMoveDocumentToFolder(serverUrl, documentId, folderId)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isFoldersBusy = false, statusBanner = "Document folder updated.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun issueFolderActivationCodes(folderId: String) {
        if (_uiState.value.isFoldersBusy) return
        val serverUrl = _uiState.value.serverUrl
        _uiState.update { it.copy(isFoldersBusy = true, foldersLoadError = null, errorBanner = null) }
        viewModelScope.launch {
            when (val result = repository.ownerIssueFolderActivationCodes(serverUrl, folderId)) {
                is VaultResult.Failure -> {
                    if (result.code in OWNER_SESSION_FAILURE_CODES) handleOwnerFailure(result)
                    _uiState.update { it.copy(isFoldersBusy = false, foldersLoadError = result.message, errorBanner = result.message) }
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isFoldersBusy = false,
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
        viewModelScope.launch {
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
        viewModelScope.launch {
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
        viewModelScope.launch {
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
        viewModelScope.launch {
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

    fun setGlobalDeviceBanned(deviceId: String, banned: Boolean) {
        if (_uiState.value.isBusy) return
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val result = repository.ownerSetGlobalDeviceBan(serverUrl, deviceId, banned)) {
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
        viewModelScope.launch {
            try {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerRotateCredential(serverUrl, currentPassphrase, newPassphrase)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            credentialVersion = res.data,
                            sessionExpiresAtEpoch = repository.ownerSessionExpiresAtEpoch(),
                            rotationCurrentPassphraseInput = "",
                            rotationNewPassphraseInput = "",
                            hasSensitiveCredentialInput = false,
                            statusBanner = "Admin credential rotated to v${res.data}. Prior sessions revoked.",
                        )
                    }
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
        viewModelScope.launch {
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
                            chatConversations = emptyList(),
                            selectedChatTimeline = null,
                            selectedChatConversationId = null,
                            isChatBusy = false,
                            chatError = null,
                            chatReports = emptyList(),
                            isChatReportsBusy = false,
                            chatReportsError = null,
                            sessionExpiresAtEpoch = 0L,
                            statusBanner = "Revoked ${res.data} owner session(s).",
                        )
                    }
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
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorBanner = null,
                    rotationCurrentPassphraseInput = "",
                    rotationNewPassphraseInput = "",
                    hasSensitiveCredentialInput = false,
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
                    chatConversations = emptyList(),
                    selectedChatTimeline = null,
                    selectedChatConversationId = null,
                    isChatBusy = false,
                    chatError = null,
                    chatReports = emptyList(),
                    isChatReportsBusy = false,
                    chatReportsError = null,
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
            )
        }
        viewModelScope.launch {
            try {
                val requests = repository.ownerListRenewalRequests(current.serverUrl)
                val notifications = repository.ownerNotifications(current.serverUrl)
                val requestsFailure = requests as? VaultResult.Failure
                val notificationsFailure = notifications as? VaultResult.Failure
                val sessionFailure = listOfNotNull(requestsFailure, notificationsFailure)
                    .firstOrNull { it.code in OWNER_SESSION_FAILURE_CODES }
                if (sessionFailure != null) {
                    _uiState.update {
                        it.copy(
                            isActivityBusy = false,
                            renewalRequestsError = requestsFailure?.message,
                            activityNotificationsError = notificationsFailure?.message,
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
                        renewalRequestsError = requestsFailure?.message,
                        activityNotificationsError = notificationsFailure?.message,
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
                    )
                }
            }
        }
    }

    fun decideRenewal(requestId: String, approve: Boolean) {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isActivityBusy) return
        _uiState.update { it.copy(isActivityBusy = true, renewalRequestsError = null) }
        viewModelScope.launch {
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

    fun markActivityNotificationRead(notificationId: String) {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isActivityBusy) return
        _uiState.update { it.copy(isActivityBusy = true, activityNotificationsError = null) }
        viewModelScope.launch {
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
                    chatError = null,
                    chatStatus = null,
                )
            }
            when (val result = repository.ownerChatTimeline(current.serverUrl, conversationId)) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatError = result.message)
                }
                is VaultResult.Success -> _uiState.update {
                    it.copy(isChatBusy = false, selectedChatTimeline = result.data)
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isChatBusy = false,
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
                isChatBusy = if (hadActiveChatOperation) false else it.isChatBusy,
                chatError = null,
                chatStatus = null,
            )
        }
    }

    fun createChatRequest(grantId: String, initialMessage: String) {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatBusy) return
        if (initialMessage.isBlank()) {
            _uiState.update { it.copy(chatError = "Write a short opening message first.") }
            return
        }
        launchChatOperation {
            var serverMutationSucceeded = false
            try {
                _uiState.update { it.copy(isChatBusy = true, chatError = null, chatStatus = null) }
                when (val result = repository.ownerCreateChatRequest(current.serverUrl, grantId, initialMessage)) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatError = result.message)
                }
                is VaultResult.Success -> {
                    serverMutationSucceeded = true
                    _uiState.update {
                        it.copy(
                            selectedChatConversationId = result.data.conversationId,
                            selectedChatTimeline = null,
                            chatStatus = "Request sent. Refreshing conversation…",
                        )
                    }
                    val timelineResult = repository.ownerChatTimeline(current.serverUrl, result.data.conversationId)
                    val inboxResult = repository.ownerChatInbox(current.serverUrl)
                    _uiState.update {
                        it.copy(
                            isChatBusy = false,
                            selectedChatConversationId = result.data.conversationId,
                            selectedChatTimeline = (timelineResult as? VaultResult.Success)?.data
                                ?: it.selectedChatTimeline,
                            chatConversations = (inboxResult as? VaultResult.Success)?.data?.conversations ?: it.chatConversations,
                            chatError = (timelineResult as? VaultResult.Failure)?.message
                                ?: (inboxResult as? VaultResult.Failure)?.message,
                            chatStatus = "Message request sent to the bound Recipient device.",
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
                        chatError = if (serverMutationSucceeded) {
                            "The chat request was sent, but its conversation could not be refreshed: ${error.message ?: "Refresh failed."}"
                        } else {
                            error.message ?: "The chat request could not be created."
                        },
                        chatStatus = if (serverMutationSucceeded) {
                            "Request sent. Refresh the conversation before trying another request."
                        } else {
                            it.chatStatus
                        },
                    )
                }
            }
        }
    }

    fun decideChatRequest(requestId: String, accept: Boolean) {
        val current = _uiState.value
        val conversationId = current.selectedChatConversationId ?: return
        if (!current.isAuthenticated || current.isChatBusy) return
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
                    it.copy(isChatBusy = false, chatError = result.message)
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
        if (!current.isAuthenticated || current.isChatBusy) return
        if (body.isBlank()) return
        launchChatOperation {
            try {
            _uiState.update { it.copy(isChatBusy = true, chatError = null, chatStatus = null) }
            when (val result = repository.ownerSendChatMessage(current.serverUrl, conversationId, body)) {
                is VaultResult.Failure -> _uiState.update {
                    it.copy(isChatBusy = false, chatError = result.message)
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        val timeline = it.selectedChatTimeline
                        it.copy(
                            isChatBusy = false,
                            selectedChatTimeline = timeline?.copy(messages = timeline.messages + result.data),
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
                        chatError = error.message ?: "The message could not be sent.",
                    )
                }
            }
        }
    }

    fun refreshChatReports(status: String = "open") {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatReportsBusy) return
        viewModelScope.launch {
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
        viewModelScope.launch {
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
        if (!current.isAuthenticated || current.isChatBusy) return
        if (action !in setOf("close", "reopen", "block", "unblock")) return
        launchChatOperation {
            try {
                _uiState.update { it.copy(isChatBusy = true, chatError = null, chatStatus = null) }
                when (val result = repository.ownerChatLifecycle(current.serverUrl, conversationId, action)) {
                    is VaultResult.Failure -> _uiState.update {
                        it.copy(isChatBusy = false, chatError = result.message)
                    }
                    is VaultResult.Success -> {
                        val timeline = repository.ownerChatTimeline(current.serverUrl, conversationId)
                        val inbox = repository.ownerChatInbox(current.serverUrl)
                        _uiState.update { state ->
                            state.copy(
                                isChatBusy = false,
                                selectedChatTimeline = (timeline as? VaultResult.Success)?.data ?: state.selectedChatTimeline,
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
                _uiState.update { it.copy(isChatBusy = false, chatError = error.message ?: "The conversation action could not be completed.") }
            }
        }
    }

    fun resetDeviceChatPolicy(deviceId: String) {
        val current = _uiState.value
        if (!current.isAuthenticated || current.isChatBusy) return
        viewModelScope.launch {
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

    private suspend fun handleOwnerFailure(failure: VaultResult.Failure) {
        val sessionExpired = failure.code in OWNER_SESSION_FAILURE_CODES
        if (sessionExpired) {
            // Clear the stale local token as well as the visible authenticated state.
            repository.ownerLogout(_uiState.value.serverUrl)
        }
        _uiState.update {
            it.copy(
                isBusy = false,
                isAuthenticated = if (sessionExpired) false else it.isAuthenticated,
                rotationCurrentPassphraseInput = if (sessionExpired) "" else it.rotationCurrentPassphraseInput,
                rotationNewPassphraseInput = if (sessionExpired) "" else it.rotationNewPassphraseInput,
                hasSensitiveCredentialInput = if (sessionExpired) false else it.hasSensitiveCredentialInput,
                documents = if (sessionExpired) emptyList() else it.documents,
                folders = if (sessionExpired) emptyList() else it.folders,
                latestGeneratedCode = if (sessionExpired) null else it.latestGeneratedCode,
                latestFolderAssignment = if (sessionExpired) null else it.latestFolderAssignment,
                isFoldersBusy = if (sessionExpired) false else it.isFoldersBusy,
                foldersLoadError = if (sessionExpired) null else it.foldersLoadError,
                storageInventory = if (sessionExpired) null else it.storageInventory,
                isStorageInventoryBusy = if (sessionExpired) false else it.isStorageInventoryBusy,
                storageInventoryError = if (sessionExpired) null else it.storageInventoryError,
                hasLoadedDocuments = if (sessionExpired) false else it.hasLoadedDocuments,
                isLoadingDocuments = if (sessionExpired) false else it.isLoadingDocuments,
                documentsLoadError = if (sessionExpired) null else it.documentsLoadError,
                chatConversations = if (sessionExpired) emptyList() else it.chatConversations,
                selectedChatTimeline = if (sessionExpired) null else it.selectedChatTimeline,
                selectedChatConversationId = if (sessionExpired) null else it.selectedChatConversationId,
                isChatBusy = if (sessionExpired) false else it.isChatBusy,
                chatError = if (sessionExpired) null else it.chatError,
                chatReports = if (sessionExpired) emptyList() else it.chatReports,
                isChatReportsBusy = if (sessionExpired) false else it.isChatReportsBusy,
                chatReportsError = if (sessionExpired) null else it.chatReportsError,
                sessionExpiresAtEpoch = if (sessionExpired) 0L else it.sessionExpiresAtEpoch,
                errorBanner = failure.message,
            )
        }
    }

    override fun onCleared() {
        activeUploadBuffer?.fill(0)
        activeUploadBuffer = null
        pendingUploadBatch = null
        pendingUploadRecipientLabel = null
        pendingUploadOwnerNote = ""
        pendingUploadFolderId = null
        pendingUploadFailedIndex = null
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
