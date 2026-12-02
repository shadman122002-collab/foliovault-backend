package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GenerateActivationCodeResponseDto
import com.example.data.OwnerDocumentItemDto
import com.example.data.OwnerStorageInventoryDto
import com.example.data.OwnerAccessHistoryDto
import com.example.data.OwnerFolderDto
import com.example.data.FolderAssignResponseDto
import com.example.data.OwnerRenewalRequestDto
import com.example.data.AppNotificationDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

internal fun uploadProgressPercent(sentBytes: Long, totalBytes: Long): Int {
    if (totalBytes <= 0L) return 0
    if (sentBytes == totalBytes) return 100
    val boundedSent = sentBytes.coerceIn(0L, totalBytes)
    // Double can round a value just below Long.MAX_VALUE up to 100%; cap incomplete
    // uploads at 99 so only an exact byte-count match reports completion.
    return ((boundedSent.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 99)
}

data class OwnerUiState(
    val serverUrl: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val passphraseInput: String = "",
    val isAuthenticated: Boolean = false,
    val credentialVersion: Int = 0,
    val sessionExpiresAtEpoch: Long = 0L,
    val isBusy: Boolean = false,
    val isSigningOut: Boolean = false,
    val uploadProgressPercent: Int? = null,
    val uploadProgressText: String? = null,
    val documents: List<OwnerDocumentItemDto> = emptyList(),
    val folders: List<OwnerFolderDto> = emptyList(),
    val latestFolderAssignment: FolderAssignResponseDto? = null,
    val renewalRequests: List<OwnerRenewalRequestDto> = emptyList(),
    val notifications: List<AppNotificationDto> = emptyList(),
    val storageInventory: OwnerStorageInventoryDto? = null,
    val accessHistory: OwnerAccessHistoryDto? = null,
    val latestGeneratedCode: GenerateActivationCodeResponseDto? = null,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
)

class OwnerViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OwnerUiState())
    val uiState: StateFlow<OwnerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedUrl = repository.loadSavedServerUrl()
            val restoredSession = repository.restoreOwnerSession()
            _uiState.update {
                it.copy(
                    serverUrl = savedUrl,
                    isAuthenticated = restoredSession,
                    credentialVersion = repository.ownerCredentialVersion(),
                    sessionExpiresAtEpoch = repository.ownerSessionExpiresAtEpoch(),
                )
            }
            if (restoredSession) {
                registerOwnerPushToken(savedUrl)
                refreshDocuments()
            }
            launch {
                while (isActive) {
                    delay(15_000)
                    if (!_uiState.value.isAuthenticated) continue
                    when (val monitor = repository.ownerListDocuments(_uiState.value.serverUrl)) {
                        is VaultResult.Success -> _uiState.update { it.copy(documents = monitor.data) }
                        is VaultResult.Failure -> Unit
                    }
                }
            }
        }
    }

    fun updateServerUrl(value: String) {
        _uiState.update { it.copy(serverUrl = value, errorBanner = null) }
    }

    fun updatePassphrase(value: String) {
        _uiState.update { it.copy(passphraseInput = value, errorBanner = null) }
    }

    fun signIn() {
        val current = _uiState.value
        if (current.passphraseInput.length < 8) {
            _uiState.update { it.copy(errorBanner = "Enter your Owner Admin Passphrase (at least 8 characters).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, isSigningOut = false, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerLogin(current.serverUrl, current.passphraseInput)) {
                is VaultResult.Failure -> {
                    _uiState.update {
                        it.copy(isBusy = false, passphraseInput = "", errorBanner = res.message)
                    }
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            passphraseInput = "",
                            isAuthenticated = true,
                            credentialVersion = res.data,
                            sessionExpiresAtEpoch = repository.ownerSessionExpiresAtEpoch(),
                            statusBanner = "Authenticated (Credential v${res.data}).",
                        )
                    }
                    registerOwnerPushToken(current.serverUrl)
                    refreshDocuments()
                }
            }
        }
    }

    private fun registerOwnerPushToken(serverUrl: String) {
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull() ?: return
        messaging.token
            .addOnSuccessListener { token ->
                if (token.isNullOrBlank()) return@addOnSuccessListener
                viewModelScope.launch {
                    // Owner session authentication is required by the registration endpoint.
                    repository.ownerRegisterPushToken(serverUrl, token)
                }
            }
            .addOnFailureListener {
                // System push registration is best-effort; Owner workspace remains usable.
            }
    }

    fun refreshDocuments() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerListDocuments(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            documents = res.data,
                        )
                    }
                    refreshStorageInventory()
                    refreshAccessHistory()
                    refreshFolders()
                    refreshOwnerRenewalRequests()
                    refreshOwnerNotifications()
                }
            }
        }
    }

    fun refreshOwnerRenewalRequests() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerListRenewalRequests(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> _uiState.update { it.copy(renewalRequests = res.data) }
            }
        }
    }

    fun decideRenewalRequest(requestId: String, approve: Boolean) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerDecideRenewalRequest(serverUrl, requestId, approve)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = if (approve) "Renewal approved. Recipient must reopen the PDF to obtain a new device-bound token." else "Renewal declined.",
                        )
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun refreshOwnerNotifications() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerListNotifications(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> _uiState.update { it.copy(notifications = res.data) }
            }
        }
    }

    fun markOwnerNotificationRead(notificationId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerMarkNotificationRead(serverUrl, notificationId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> refreshOwnerNotifications()
            }
        }
    }

    fun refreshFolders() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerListFolders(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> _uiState.update { it.copy(folders = res.data) }
            }
        }
    }

    fun createFolder(name: String) {
        val value = name.trim()
        if (value.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Enter a folder name.") }
            return
        }
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerCreateFolder(serverUrl, value)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Folder '${res.data.name}' created.") }
                    refreshFolders()
                }
            }
        }
    }

    fun renameFolder(folderId: String, name: String) {
        val value = name.trim()
        if (value.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Enter a folder name.") }
            return
        }
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerRenameFolder(serverUrl, folderId, value)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Folder renamed to '${res.data.name}'.") }
                    // Folder metadata is also reflected in the document and storage inventories.
                    // Use the single refresh cascade to keep every Owner surface consistent.
                    refreshDocuments()
                }
            }
        }
    }

    fun deleteFolder(folderId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerDeleteFolder(serverUrl, folderId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Folder deleted. ${res.data.unassignedDocumentCount} PDF(s) were preserved in the library.",
                        )
                    }
                    // Deleting a folder unassigns its PDFs; refresh the document inventory too.
                    refreshDocuments()
                }
            }
        }
    }

    fun moveDocumentToFolder(folderId: String, documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerMoveDocumentToFolder(serverUrl, folderId, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "PDF added to folder.") }
                    // The PDF's folder association is part of the Owner document inventory.
                    refreshDocuments()
                }
            }
        }
    }

    fun removeDocumentFromFolder(folderId: String, documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerRemoveDocumentFromFolder(serverUrl, folderId, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "PDF removed from folder; document and grant remain active.") }
                    // Keep folder, unfiled-PDF and storage views synchronized after removal.
                    refreshDocuments()
                }
            }
        }
    }

    fun assignFolderToRecipient(folderId: String, recipientLabel: String) {
        val value = recipientLabel.trim()
        if (value.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Enter the approved recipient's label.") }
            return
        }
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null, latestFolderAssignment = null) }
            when (val res = repository.ownerAssignFolderToRecipient(serverUrl, folderId, value)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            latestFolderAssignment = res.data,
                            statusBanner = "Created ${res.data.assignedPdfCount} separate PDF grant(s). Activation codes are shown once below.",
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

    fun refreshStorageInventory() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            when (val res = repository.ownerStorageInventory(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            storageInventory = res.data,
                        )
                    }
                }
            }
        }
    }

    fun refreshAccessHistory() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerAccessHistory(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(accessHistory = res.data) }
                }
            }
        }
    }

    fun clearAccessHistory() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerClearAccessHistory(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Cleared ${res.data.deletedCount} access history record(s). Active recipient access was not changed.",
                        )
                    }
                    refreshAccessHistory()
                }
            }
        }
    }

    fun deleteOrphanStorageObject(blobKey: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerDeleteOrphanStorageObject(serverUrl, blobKey)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Untracked storage object deleted.",
                        )
                    }
                    refreshDocuments()
                }
            }
        }
    }

    suspend fun uploadPdf(
        pdfBytes: ByteArray,
        fileName: String,
        title: String,
        recipientLabel: String,
        ownerNote: String,
        onBatchProgress: (Long, Long) -> Unit = { _, _ -> },
    ): Boolean {
        val serverUrl = _uiState.value.serverUrl
        var resultHandled = false
        _uiState.update {
            it.copy(
                isBusy = true,
                uploadProgressPercent = null,
                uploadProgressText = "Preparing $fileName",
                errorBanner = null,
                statusBanner = null,
            )
        }
        try {
            val result = repository.ownerUploadPdf(
                serverUrl = serverUrl,
                pdfBytes = pdfBytes,
                fileName = fileName,
                title = title,
                recipientLabel = recipientLabel,
                ownerNote = ownerNote,
                onProgress = { sent, total ->
                    val percent = if (total <= 0L) null else uploadProgressPercent(sent, total)
                    val progressText = if (total <= 0L) {
                        "Uploading $fileName • waiting for byte progress"
                    } else {
                        "Uploading $fileName • $sent / $total bytes"
                    }
                    _uiState.update {
                        it.copy(
                            uploadProgressPercent = percent,
                            uploadProgressText = progressText,
                        )
                    }
                    onBatchProgress(sent, total)
                },
            )
            resultHandled = true
            return when (result) {
                is VaultResult.Failure -> {
                    _uiState.update { it.copy(uploadProgressPercent = null, uploadProgressText = null) }
                    handleOwnerFailure(result)
                    false
                }
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            uploadProgressPercent = null,
                            uploadProgressText = null,
                            statusBanner = "Encrypted '${result.data.title}' (${result.data.pageCount} pages) to cloud storage.",
                        )
                    }
                    refreshDocuments()
                    true
                }
            }
        } finally {
            // The Owner screen is conditionally composed; switching tabs cancels its
            // coroutine scope. Do not leave the persistent ViewModel stuck in Busy.
            if (!resultHandled) {
                val wasCancelled = !currentCoroutineContext().isActive
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        uploadProgressPercent = null,
                        uploadProgressText = null,
                        errorBanner = if (wasCancelled) null else "Upload stopped unexpectedly. Check the document list before retrying.",
                        statusBanner = if (wasCancelled) {
                            "Upload was interrupted. Any earlier successful PDFs remain available; check the library before retrying."
                        } else it.statusBanner,
                    )
                }
            }
        }
    }

    fun generateActivationCode(documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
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
        }
    }

    fun createRecipientGrant(documentId: String, recipientLabel: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerCreateRecipientGrant(serverUrl, documentId, recipientLabel)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, latestGeneratedCode = res.data, statusBanner = "Recipient grant created. Share the one-time code privately.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun reissueGrantCode(grantId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerReissueGrantActivationCode(serverUrl, grantId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, latestGeneratedCode = res.data, statusBanner = "New one-time code issued for this recipient.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun deleteDocument(documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerDeleteDocument(serverUrl, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(isBusy = false, statusBanner = "PDF deleted from server and all recipient access revoked.")
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun revokeRecipientGrant(grantId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerRevokeRecipientGrant(serverUrl, grantId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Recipient access revoked. Other recipients remain unaffected.") }
                    refreshDocuments()
                }
            }
        }
    }

    fun dismissGeneratedCode() {
        _uiState.update { it.copy(latestGeneratedCode = null) }
    }

    fun toggleDocumentEnabled(documentId: String, enabled: Boolean) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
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
        }
    }

    fun revokeDevice(deviceId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerRevokeDevice(serverUrl, deviceId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Device ${res.data.activationRef} revoked permanently.",
                        )
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun resetCaptureRestriction(grantId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val result = repository.ownerResetCaptureBan(serverUrl, grantId)) {
                is VaultResult.Failure -> handleOwnerFailure(result)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Capture-policy restriction reset for this grant's approved device key.",
                        )
                    }
                    refreshDocuments()
                }
            }
        }
    }

    fun rotateCredential(currentPassphrase: String, newPassphrase: String) {
        if (newPassphrase.length < 14) {
            _uiState.update { it.copy(errorBanner = "New passphrase must be at least 14 characters.") }
            return
        }
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerRotateCredential(serverUrl, currentPassphrase, newPassphrase)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            credentialVersion = res.data,
                            sessionExpiresAtEpoch = repository.ownerSessionExpiresAtEpoch(),
                            statusBanner = "Admin credential rotated to v${res.data}. Prior sessions revoked.",
                        )
                    }
                }
            }
        }
    }

    fun revokeAllSessions() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerRevokeAllSessions(serverUrl)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAuthenticated = false,
                            documents = emptyList(),
                            storageInventory = null,
                            accessHistory = null,
                            latestGeneratedCode = null,
                            statusBanner = "Revoked ${res.data} owner session(s).",
                        )
                    }
                }
            }
        }
    }

    fun signOut() {
        val serverUrl = _uiState.value.serverUrl
        // Clear sensitive Owner UI state immediately; do not leave cached document or session
        // details visible while the best-effort server logout request is in flight.
        _uiState.update {
            it.copy(
                passphraseInput = "",
                isAuthenticated = false,
                credentialVersion = 0,
                sessionExpiresAtEpoch = 0L,
                isBusy = true,
                isSigningOut = true,
                uploadProgressPercent = null,
                uploadProgressText = null,
                documents = emptyList(),
                folders = emptyList(),
                latestFolderAssignment = null,
                renewalRequests = emptyList(),
                notifications = emptyList(),
                storageInventory = null,
                accessHistory = null,
                latestGeneratedCode = null,
                statusBanner = "Signing out…",
                errorBanner = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.ownerLogout(serverUrl)
                _uiState.update {
                    it.copy(isBusy = false, isSigningOut = false, statusBanner = "Signed out on this device.", errorBanner = null)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, isSigningOut = false, statusBanner = "Signed out locally. Server sign-out could not be confirmed.", errorBanner = null)
                }
            }
        }
    }

    private suspend fun handleOwnerFailure(failure: VaultResult.Failure) {
        val sessionExpired = failure.code in setOf(
            "OWNER_AUTH_REQUIRED",
            "OWNER_SESSION_REVOKED",
            "OWNER_SESSION_EXPIRED",
            "OWNER_CREDENTIAL_REVOKED",
        )
        if (sessionExpired) repository.clearOwnerSession()
        _uiState.update {
            it.copy(
                isBusy = false,
                isSigningOut = false,
                isAuthenticated = if (sessionExpired) false else it.isAuthenticated,
                passphraseInput = if (sessionExpired) "" else it.passphraseInput,
                credentialVersion = if (sessionExpired) 0 else it.credentialVersion,
                sessionExpiresAtEpoch = if (sessionExpired) 0L else it.sessionExpiresAtEpoch,
                documents = if (sessionExpired) emptyList() else it.documents,
                folders = if (sessionExpired) emptyList() else it.folders,
                latestFolderAssignment = if (sessionExpired) null else it.latestFolderAssignment,
                renewalRequests = if (sessionExpired) emptyList() else it.renewalRequests,
                notifications = if (sessionExpired) emptyList() else it.notifications,
                storageInventory = if (sessionExpired) null else it.storageInventory,
                accessHistory = if (sessionExpired) null else it.accessHistory,
                latestGeneratedCode = if (sessionExpired) null else it.latestGeneratedCode,
                uploadProgressPercent = if (sessionExpired) null else it.uploadProgressPercent,
                uploadProgressText = if (sessionExpired) null else it.uploadProgressText,
                errorBanner = failure.message,
            )
        }
    }
}
