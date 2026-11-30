package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GenerateActivationCodeResponseDto
import com.example.data.OwnerFolderItemDto
import com.example.data.OwnerRenewalRequestItemDto
import com.example.data.FolderAssignmentResponseDto
import com.example.data.NotificationListDto
import com.example.data.OwnerDocumentItemDto
import com.example.data.OwnerStorageInventoryDto
import com.example.data.OwnerAccessHistoryDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FolderUploadFile(val fileName: String, val title: String, val bytes: ByteArray)
private data class RetryableFolderFile(val index: Int, val file: FolderUploadFile)

data class FolderFileProgress(
    val fileName: String,
    val percent: Int = 0,
    val status: String = "Queued",
    val failureMessage: String? = null,
)

data class FolderUploadProgress(
    val folderName: String,
    val currentFile: String,
    val currentIndex: Int,
    val totalFiles: Int,
    val filePercent: Int,
    val overallPercent: Int,
    val completedFiles: Int,
    val failedFiles: List<String> = emptyList(),
    val isComplete: Boolean = false,
    val fileStates: List<FolderFileProgress> = emptyList(),
    val canRetry: Boolean = false,
)

data class OwnerUiState(
    val serverUrl: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val passphraseInput: String = "",
    val isAuthenticated: Boolean = false,
    val credentialVersion: Int = 0,
    val sessionExpiresAtEpoch: Long = 0L,
    val isBusy: Boolean = false,
    val documents: List<OwnerDocumentItemDto> = emptyList(),
    val folders: List<OwnerFolderItemDto> = emptyList(),
    val renewalRequests: List<OwnerRenewalRequestItemDto> = emptyList(),
    val notifications: NotificationListDto? = null,
    val folderUploadProgress: FolderUploadProgress? = null,
    val latestFolderAssignment: FolderAssignmentResponseDto? = null,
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

    private val folderUploadLock = Any()
    private var folderUploadInProgress = false
    private var retryFolderId: String? = null
    private var retryFolderName: String? = null
    private var folderTotalBytes: Long = 0L
    private var folderUploadedBytes: Long = 0L
    private var folderTotalFiles: Int = 0
    private val retryableFolderFiles = mutableListOf<RetryableFolderFile>()
    private val folderFileStates = mutableListOf<FolderFileProgress>()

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
            if (restoredSession) refreshDocuments()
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
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.ownerLogin(current.serverUrl, current.passphraseInput)) {
                is VaultResult.Failure -> {
                    _uiState.update { it.copy(isBusy = false, errorBanner = res.message) }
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
                    refreshDocuments()
                }
            }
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
                    refreshRenewalRequests()
                    refreshOwnerNotifications()
                }
            }
        }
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

    fun uploadPdf(
        pdfBytes: ByteArray,
        fileName: String,
        title: String,
        recipientLabel: String,
        ownerNote: String,
    ) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (
                val res = repository.ownerUploadPdf(
                    serverUrl = serverUrl,
                    pdfBytes = pdfBytes,
                    fileName = fileName,
                    title = title,
                    recipientLabel = recipientLabel,
                    ownerNote = ownerNote,
                )
            ) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Encrypted '${res.data.title}' (${res.data.pageCount} pages) to cloud storage.",
                        )
                    }
                    refreshDocuments()
                }
            }
        }
    }


    fun refreshFolders() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerListFolders(serverUrl)) {
                is VaultResult.Failure -> _uiState.update { it.copy(errorBanner = res.message) }
                is VaultResult.Success -> _uiState.update { it.copy(folders = res.data) }
            }
        }
    }

    fun refreshRenewalRequests() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerListRenewalRequests(serverUrl)) {
                is VaultResult.Failure -> _uiState.update { it.copy(errorBanner = res.message) }
                is VaultResult.Success -> _uiState.update { it.copy(renewalRequests = res.data) }
            }
        }
    }



    fun refreshOwnerNotifications() {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerNotifications(serverUrl)) {
                is VaultResult.Failure -> _uiState.update { it.copy(errorBanner = res.message) }
                is VaultResult.Success -> _uiState.update { it.copy(notifications = res.data) }
            }
        }
    }



    fun markOwnerNotificationRead(notificationId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            when (val res = repository.ownerMarkNotificationRead(serverUrl, notificationId)) {
                is VaultResult.Failure -> _uiState.update { it.copy(errorBanner = res.message) }
                is VaultResult.Success -> refreshOwnerNotifications()
            }
        }
    }

    fun uploadFolder(folderName: String, files: List<FolderUploadFile>) {
        if (files.isEmpty() || folderName.isBlank()) return
        val acquired = synchronized(folderUploadLock) {
            if (folderUploadInProgress || retryableFolderFiles.isNotEmpty()) {
                false
            } else {
                folderUploadInProgress = true
                true
            }
        }
        if (!acquired) {
            _uiState.update { it.copy(statusBanner = "Finish retrying the failed PDFs before starting another Folder upload.") }
            return
        }

        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isBusy = true,
                        errorBanner = null,
                        statusBanner = null,
                        folderUploadProgress = FolderUploadProgress(folderName, "Creating folder", 0, files.size, 0, 0, 0),
                    )
                }
                when (val created = repository.ownerCreateFolder(serverUrl, folderName.trim(), expectedPdfCount = files.size)) {
                    is VaultResult.Failure -> {
                        files.forEach { it.bytes.fill(0) }
                        _uiState.update { it.copy(isBusy = false, errorBanner = created.message, folderUploadProgress = null) }
                    }
                    is VaultResult.Success -> {
                        retryFolderId = created.data.folderId
                        retryFolderName = created.data.name
                        folderTotalFiles = files.size
                        folderTotalBytes = files.sumOf { it.bytes.size.toLong() }.coerceAtLeast(1L)
                        folderUploadedBytes = 0L
                        folderFileStates.clear()
                        folderFileStates.addAll(files.map { FolderFileProgress(it.fileName) })
                        retryableFolderFiles.clear()
                        retryableFolderFiles.addAll(files.mapIndexed { index, file -> RetryableFolderFile(index, file) })
                        uploadPendingFolderFiles(files.mapIndexed { index, file -> RetryableFolderFile(index, file) })
                    }
                }
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = ex.message ?: "Folder upload stopped unexpectedly. Check the failed PDF status before retrying.",
                    )
                }
            } finally {
                synchronized(folderUploadLock) { folderUploadInProgress = false }
            }
        }
    }

    fun retryFailedFolderUploads() {
        val acquired = synchronized(folderUploadLock) {
            if (folderUploadInProgress || retryableFolderFiles.isEmpty()) {
                false
            } else {
                folderUploadInProgress = true
                true
            }
        }
        if (!acquired) return

        val folderId = retryFolderId
        val folderName = retryFolderName
        val failedFiles = synchronized(folderUploadLock) { retryableFolderFiles.toList() }
        if (folderId.isNullOrBlank() || folderName.isNullOrBlank() || failedFiles.isEmpty()) {
            synchronized(folderUploadLock) { folderUploadInProgress = false }
            _uiState.update { it.copy(isBusy = false, errorBanner = "The failed upload state is no longer available. Do not assign this Folder.") }
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = "Retrying failed PDF uploads…") }
                uploadPendingFolderFiles(failedFiles)
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = ex.message ?: "Retry stopped unexpectedly. Failed PDFs remain available for another attempt.",
                    )
                }
            } finally {
                synchronized(folderUploadLock) { folderUploadInProgress = false }
            }
        }
    }

    private suspend fun uploadPendingFolderFiles(files: List<RetryableFolderFile>) {
        val folderId = retryFolderId ?: return
        val folderName = retryFolderName ?: return
        val totalBytes = folderTotalBytes.coerceAtLeast(1L)

        files.forEach { pending ->
            val index = pending.index
            val file = pending.file
            folderFileStates[index] = folderFileStates[index].copy(status = "Uploading", failureMessage = null)
            _uiState.update {
                it.copy(
                    folderUploadProgress = FolderUploadProgress(
                        folderName,
                        file.fileName,
                        index + 1,
                        folderTotalFiles,
                        0,
                        ((folderUploadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99),
                        folderFileStates.count { state -> state.status == "Completed" },
                        failedFolderFileLabels(),
                        fileStates = folderFileStates.toList(),
                        canRetry = true,
                    ),
                )
            }

            val result = repository.ownerUploadPdf(
                serverUrl = _uiState.value.serverUrl,
                pdfBytes = file.bytes.copyOf(),
                fileName = file.fileName,
                title = file.title,
                recipientLabel = folderName,
                ownerNote = "",
                folderId = folderId,
                onProgress = { sent, requestTotal ->
                    val filePercent = if (requestTotal > 0L) {
                        ((sent * 100L) / requestTotal).toInt().coerceIn(0, 100)
                    } else 0
                    val actualCurrentBytes = sent.coerceIn(0L, file.bytes.size.toLong())
                    val overallPercent = (((folderUploadedBytes + actualCurrentBytes) * 100L) / totalBytes)
                        .toInt().coerceIn(0, 99)
                    folderFileStates[index] = folderFileStates[index].copy(percent = filePercent, status = "Uploading")
                    _uiState.update {
                        it.copy(
                            folderUploadProgress = FolderUploadProgress(
                                folderName,
                                file.fileName,
                                index + 1,
                                folderTotalFiles,
                                filePercent,
                                overallPercent,
                                folderFileStates.count { state -> state.status == "Completed" },
                                failedFolderFileLabels(),
                                fileStates = folderFileStates.toList(),
                                canRetry = true,
                            ),
                        )
                    }
                },
            )

            when (result) {
                is VaultResult.Success -> {
                    folderUploadedBytes = (folderUploadedBytes + file.bytes.size.toLong()).coerceAtMost(totalBytes)
                    file.bytes.fill(0)
                    retryableFolderFiles.removeAll { it.index == index }
                    folderFileStates[index] = folderFileStates[index].copy(percent = 100, status = "Completed", failureMessage = null)
                }
                is VaultResult.Failure -> {
                    folderFileStates[index] = folderFileStates[index].copy(status = "Failed", failureMessage = result.message)
                }
            }
            val completedCount = folderFileStates.count { it.status == "Completed" }
            val hasFailures = retryableFolderFiles.isNotEmpty()
            val overallPercent = if (!hasFailures && completedCount == folderTotalFiles) {
                100
            } else {
                ((folderUploadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
            }
            _uiState.update {
                it.copy(
                    folderUploadProgress = FolderUploadProgress(
                        folderName,
                        file.fileName,
                        index + 1,
                        folderTotalFiles,
                        folderFileStates[index].percent,
                        overallPercent,
                        completedCount,
                        failures.toList(),
                        isComplete = !hasFailures && completedCount == folderTotalFiles,
                        fileStates = folderFileStates.toList(),
                        canRetry = hasFailures,
                    ),
                )
            }
        }

        val completedCount = folderFileStates.count { it.status == "Completed" }
        val allUploaded = retryableFolderFiles.isEmpty() && completedCount == folderTotalFiles
        if (allUploaded) {
            retryFolderId = null
            retryFolderName = null
            folderTotalBytes = folderUploadedBytes
        }
        _uiState.update {
            it.copy(
                isBusy = false,
                statusBanner = if (allUploaded) {
                    "Folder '" + folderName + "': all " + folderTotalFiles + " PDF(s) uploaded successfully."
                } else {
                    "Folder '" + folderName + "': " + completedCount + "/" + folderTotalFiles +
                        " PDF(s) uploaded. Retry the failed PDF(s) before assigning this Folder."
                },
                errorBanner = failedFolderFileLabels().takeIf { it.isNotEmpty() }?.joinToString("\n"),
                folderUploadProgress = FolderUploadProgress(
                    folderName,
                    if (allUploaded) "Finished" else "Upload needs retry",
                    folderTotalFiles,
                    folderTotalFiles,
                    if (allUploaded) 100 else 0,
                    if (allUploaded) 100 else ((folderUploadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99),
                    completedCount,
                    failures,
                    isComplete = allUploaded,
                    fileStates = folderFileStates.toList(),
                    canRetry = !allUploaded,
                ),
            )
        }
        refreshDocuments()
        refreshFolders()
    }

    private fun failedFolderFileLabels(): List<String> =
        folderFileStates
            .filter { it.status == "Failed" }
            .map { it.fileName + ": " + (it.failureMessage ?: "Upload failed") }

    private fun clearRetryableFolderFiles() {
        retryableFolderFiles.forEach { it.file.bytes.fill(0) }
        retryableFolderFiles.clear()
        retryFolderId = null
        retryFolderName = null
        folderTotalBytes = 0L
        folderUploadedBytes = 0L
        folderTotalFiles = 0
        folderFileStates.clear()
    }

    override fun onCleared() {
        clearRetryableFolderFiles()
        super.onCleared()
    }

    fun renameFolder(folderId: String, name: String) {
        if (name.isBlank()) return
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerRenameFolder(serverUrl, folderId, name.trim())) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Folder renamed.") }
                    refreshFolders()
                }
            }
        }
    }

    fun addDocumentToFolder(folderId: String, documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerAddDocumentToFolder(serverUrl, folderId, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "PDF added to Folder.") }
                    refreshFolders()
                    refreshDocuments()
                }
            }
        }
    }

    fun removeDocumentFromFolder(folderId: String, documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerRemoveDocumentFromFolder(serverUrl, folderId, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "PDF removed from Folder; its existing access grant is preserved.") }
                    refreshFolders()
                    refreshDocuments()
                }
            }
        }
    }

    fun deleteFolder(folderId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerDeleteFolder(serverUrl, folderId)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Folder deleted; its PDFs and existing access grants were preserved.") }
                    refreshFolders()
                    refreshDocuments()
                }
            }
        }
    }

    fun assignFolder(folderId: String, recipientLabel: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, latestFolderAssignment = null) }
            when (val res = repository.ownerAssignFolder(serverUrl, folderId, recipientLabel)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, latestFolderAssignment = res.data, statusBanner = "Folder assigned. Separate activation code generated for each PDF.") }
                    refreshFolders()
                    refreshDocuments()
                }
            }
        }
    }

    fun decideRenewal(requestId: String, approve: Boolean) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null) }
            when (val res = repository.ownerDecideRenewal(serverUrl, requestId, approve)) {
                is VaultResult.Failure -> handleOwnerFailure(res)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = if (approve) "Renewal approved; device-bound access renewed." else "Renewal rejected; no new credential issued.") }
                    refreshRenewalRequests()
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
                    clearRetryableFolderFiles()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAuthenticated = false,
                            documents = emptyList(),
                            folders = emptyList(),
                            renewalRequests = emptyList(),
                            notifications = null,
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
        viewModelScope.launch {
            repository.ownerLogout(serverUrl)
            clearRetryableFolderFiles()
            _uiState.update {
                it.copy(
                    isAuthenticated = false,
                    documents = emptyList(),
                    folders = emptyList(),
                    renewalRequests = emptyList(),
                    notifications = null,
                    storageInventory = null,
                    accessHistory = null,
                    latestGeneratedCode = null,
                    statusBanner = "Signed out of Owner Console.",
                )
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
        if (sessionExpired) {
            repository.clearOwnerSession()
            clearRetryableFolderFiles()
        }
        _uiState.update {
            it.copy(
                isBusy = false,
                isAuthenticated = if (sessionExpired) false else it.isAuthenticated,
                documents = if (sessionExpired) emptyList() else it.documents,
                errorBanner = failure.message,
            )
        }
    }
}
