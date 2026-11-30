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

data class FolderUploadFile(
    val fileName: String,
    val title: String,
    val bytes: ByteArray,
    val uploadId: String = java.util.UUID.randomUUID().toString(),
)

data class FolderFileProgress(
    val fileName: String,
    val percent: Int = 0,
    val status: String = "Queued",
    val failureMessage: String? = null,
    val uploadId: String = "",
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
    val totalBytes: Long = 0L,
    val uploadedBytes: Long = 0L,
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
    val failedFolderUploads: List<FolderUploadFile> = emptyList(),
    val failedFolderId: String? = null,
    val failedFolderName: String? = null,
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

    fun renameFolder(folderId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(errorBanner = "Folder name cannot be empty.") }
            return
        }
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val result = repository.ownerRenameFolder(serverUrl, folderId, clean)) {
                is VaultResult.Failure -> handleOwnerFailure(result)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Folder renamed.") }
                    refreshFolders()
                    refreshStorageInventory()
                }
            }
        }
    }

    fun addDocumentToFolder(folderId: String, documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val result = repository.ownerAddDocumentToFolder(serverUrl, folderId, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(result)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "PDF added to Folder.") }
                    refreshFolders()
                    refreshDocuments()
                    refreshStorageInventory()
                }
            }
        }
    }

    fun removeDocumentFromFolder(folderId: String, documentId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val result = repository.ownerRemoveDocumentFromFolder(serverUrl, folderId, documentId)) {
                is VaultResult.Failure -> handleOwnerFailure(result)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "PDF removed from Folder; its grant and encrypted file were preserved.") }
                    refreshFolders()
                    refreshDocuments()
                    refreshStorageInventory()
                }
            }
        }
    }

    fun deleteFolder(folderId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val result = repository.ownerDeleteFolder(serverUrl, folderId)) {
                is VaultResult.Failure -> handleOwnerFailure(result)
                is VaultResult.Success -> {
                    _uiState.update { it.copy(isBusy = false, statusBanner = "Folder deleted. PDFs, grants and encrypted objects were preserved.") }
                    refreshFolders()
                    refreshDocuments()
                    refreshStorageInventory()
                }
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
        if (files.isEmpty()) return
        val invalid = files.firstOrNull { it.bytes.isEmpty() || it.bytes.size > 20 * 1024 * 1024 }
        val totalBytes = files.sumOf { it.bytes.size.toLong() }
        if (files.size > 100 || invalid != null || totalBytes > 100L * 1024 * 1024) {
            files.forEach { it.bytes.fill(0) }
            _uiState.update {
                it.copy(
                    errorBanner = invalid?.let { file -> "Invalid upload size for ${file.fileName}." }
                        ?: "Folder upload must contain at most 100 PDFs and 100 MB total.",
                )
            }
            return
        }
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorBanner = null,
                    statusBanner = null,
                    failedFolderUploads = emptyList(),
                    failedFolderId = null,
                    failedFolderName = null,
                    folderUploadProgress = FolderUploadProgress(
                        folderName = folderName,
                        currentFile = "Creating folder",
                        currentIndex = 0,
                        totalFiles = files.size,
                        filePercent = 0,
                        overallPercent = 0,
                        completedFiles = 0,
                        fileStates = files.map { file -> FolderFileProgress(file.fileName, uploadId = file.uploadId) },
                        totalBytes = totalBytes,
                        uploadedBytes = 0L,
                    ),
                )
            }
            when (val created = repository.ownerCreateFolder(serverUrl, folderName, files.size)) {
                is VaultResult.Failure -> {
                    files.forEach { it.bytes.fill(0) }
                    _uiState.update { it.copy(isBusy = false, errorBanner = created.message) }
                }
                is VaultResult.Success -> {
                    uploadFolderFiles(
                        serverUrl = serverUrl,
                        folderId = created.data.folderId,
                        folderName = folderName,
                        files = files,
                        existingProgress = _uiState.value.folderUploadProgress
                            ?: return@launch,
                    )
                }
            }
        }
    }

    fun retryFailedFolderUploads() {
        val current = _uiState.value
        val folderId = current.failedFolderId ?: return
        val folderName = current.failedFolderName ?: return
        val failed = current.failedFolderUploads
        val progress = current.folderUploadProgress ?: return
        if (failed.isEmpty() || current.isBusy) return
        val serverUrl = current.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            uploadFolderFiles(serverUrl, folderId, folderName, failed, progress)
        }
    }

    private suspend fun uploadFolderFiles(
        serverUrl: String,
        folderId: String,
        folderName: String,
        files: List<FolderUploadFile>,
        existingProgress: FolderUploadProgress,
    ) {
        val fileStates = existingProgress.fileStates.toMutableList()
        val failedUploads = mutableListOf<FolderUploadFile>()
        val totalBytes = existingProgress.totalBytes.coerceAtLeast(files.sumOf { it.bytes.size.toLong() })
        var uploadedBytes = existingProgress.uploadedBytes
        var completedFiles = existingProgress.completedFiles

        files.forEachIndexed { index, file ->
            val stateIndex = fileStates.indexOfFirst { it.uploadId == file.uploadId }
                .takeIf { it >= 0 }
                ?: fileStates.indexOfFirst { it.fileName == file.fileName && it.status == "Failed" }
            if (stateIndex < 0) {
                failedUploads.add(file)
                return@forEachIndexed
            }

            fileStates[stateIndex] = fileStates[stateIndex].copy(
                percent = 0,
                status = "Uploading",
                failureMessage = null,
            )
            var currentFilePercent = 0
            val uploadCopy = file.bytes.copyOf()
            val uploadResult = repository.ownerUploadPdf(
                serverUrl = serverUrl,
                pdfBytes = uploadCopy,
                fileName = file.fileName,
                title = file.title,
                recipientLabel = folderName,
                ownerNote = "",
                folderId = folderId,
            ) { sent, total ->
                val denominator = total.takeIf { it > 0L } ?: file.bytes.size.toLong()
                val sentBytes = sent.coerceIn(0L, denominator)
                    .let { if (denominator == file.bytes.size.toLong()) it else (it * file.bytes.size.toDouble() / denominator).toLong() }
                    .coerceIn(0L, file.bytes.size.toLong())
                currentFilePercent = if (file.bytes.isEmpty()) 100 else
                    ((sentBytes * 100L) / file.bytes.size.toLong()).toInt().coerceIn(0, 100)
                val overallPercent = if (totalBytes <= 0L) 0 else
                    (((uploadedBytes + sentBytes).toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 99)
                fileStates[stateIndex] = fileStates[stateIndex].copy(
                    percent = currentFilePercent,
                    status = "Uploading",
                )
                _uiState.update {
                    it.copy(
                        folderUploadProgress = existingProgress.copy(
                            currentFile = file.fileName,
                            currentIndex = (existingProgress.completedFiles + index + 1).coerceAtMost(existingProgress.totalFiles),
                            filePercent = currentFilePercent,
                            overallPercent = overallPercent,
                            completedFiles = completedFiles,
                            fileStates = fileStates.toList(),
                            totalBytes = totalBytes,
                            uploadedBytes = uploadedBytes,
                            isComplete = false,
                        ),
                    )
                }
            }

            when (uploadResult) {
                is VaultResult.Success -> {
                    uploadedBytes += file.bytes.size.toLong()
                    completedFiles++
                    file.bytes.fill(0)
                    fileStates[stateIndex] = fileStates[stateIndex].copy(
                        percent = 100,
                        status = "Completed",
                        failureMessage = null,
                    )
                }
                is VaultResult.Failure -> {
                    failedUploads.add(file)
                    fileStates[stateIndex] = fileStates[stateIndex].copy(
                        percent = currentFilePercent,
                        status = "Failed",
                        failureMessage = uploadResult.message,
                    )
                }
            }

            val overallPercent = if (failedUploads.isNotEmpty() && index == files.lastIndex) {
                ((uploadedBytes.toDouble() / totalBytes.coerceAtLeast(1L).toDouble()) * 100.0).toInt().coerceIn(0, 99)
            } else if (totalBytes > 0L) {
                ((uploadedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 99)
            } else 0
            val updated = existingProgress.copy(
                currentFile = file.fileName,
                currentIndex = minOf(existingProgress.totalFiles, completedFiles + failedUploads.size),
                filePercent = fileStates[stateIndex].percent,
                overallPercent = overallPercent,
                completedFiles = completedFiles,
                failedFiles = failedUploads.map { it.fileName },
                isComplete = false,
                fileStates = fileStates.toList(),
                totalBytes = totalBytes,
                uploadedBytes = uploadedBytes,
            )
            _uiState.update { it.copy(folderUploadProgress = updated) }
        }

        val allComplete = failedUploads.isEmpty() && completedFiles == existingProgress.totalFiles
        val finalPercent = if (allComplete) 100 else
            ((uploadedBytes.toDouble() / totalBytes.coerceAtLeast(1L).toDouble()) * 100.0).toInt().coerceIn(0, 99)
        _uiState.update {
            it.copy(
                isBusy = false,
                failedFolderUploads = failedUploads,
                failedFolderId = folderId.takeIf { failedUploads.isNotEmpty() },
                failedFolderName = folderName.takeIf { failedUploads.isNotEmpty() },
                statusBanner = if (allComplete) {
                    "Folder '${folderName}': ${completedFiles}/${existingProgress.totalFiles} PDF(s) uploaded."
                } else {
                    "${failedUploads.size} PDF(s) need retry. Successfully uploaded PDFs remain in the Folder."
                },
                errorBanner = failedUploads.takeIf { it.isNotEmpty() }
                    ?.joinToString("\n") { "${it.fileName}: upload failed; use Retry failed PDFs." },
                folderUploadProgress = existingProgress.copy(
                    currentFile = if (allComplete) "Finished" else "Retry required",
                    currentIndex = completedFiles,
                    filePercent = if (allComplete) 100 else 0,
                    overallPercent = finalPercent,
                    completedFiles = completedFiles,
                    failedFiles = failedUploads.map { it.fileName },
                    isComplete = allComplete,
                    fileStates = fileStates.toList(),
                    totalBytes = totalBytes,
                    uploadedBytes = uploadedBytes,
                ),
            )
        }
        refreshDocuments()
        refreshFolders()
        refreshStorageInventory()
    }

    fun clearFailedFolderUploads() {
        _uiState.value.failedFolderUploads.forEach { it.bytes.fill(0) }
        _uiState.update {
            it.copy(
                failedFolderUploads = emptyList(),
                failedFolderId = null,
                failedFolderName = null,
            )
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

    fun revokeFolderAccess(folderId: String) {
        val serverUrl = _uiState.value.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, latestFolderAssignment = null) }
            when (val result = repository.ownerRevokeFolderAccess(serverUrl, folderId)) {
                is VaultResult.Failure -> handleOwnerFailure(result)
                is VaultResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Folder access revoked: ${result.data.revokedGrants} grant(s), ${result.data.revokedDevices} device(s). PDFs remain stored.",
                        )
                    }
                    refreshFolders()
                    refreshDocuments()
                    refreshOwnerNotifications()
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
                    clearFailedFolderUploads()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAuthenticated = false,
                            documents = emptyList(),
                            folders = emptyList(),
                            renewalRequests = emptyList(),
                            notifications = null,
                            folderUploadProgress = null,
                            latestFolderAssignment = null,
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
            clearFailedFolderUploads()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isAuthenticated = false,
                    documents = emptyList(),
                    folders = emptyList(),
                    renewalRequests = emptyList(),
                    notifications = null,
                    folderUploadProgress = null,
                    latestFolderAssignment = null,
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
            // Failed PDFs are retained only in RAM to support an explicit retry.
            // Once the Owner session is gone, destroy those buffers immediately.
            clearFailedFolderUploads()
        }
        _uiState.update {
            it.copy(
                isBusy = false,
                isAuthenticated = if (sessionExpired) false else it.isAuthenticated,
                passphraseInput = if (sessionExpired) "" else it.passphraseInput,
                documents = if (sessionExpired) emptyList() else it.documents,
                folders = if (sessionExpired) emptyList() else it.folders,
                renewalRequests = if (sessionExpired) emptyList() else it.renewalRequests,
                notifications = if (sessionExpired) null else it.notifications,
                folderUploadProgress = if (sessionExpired) null else it.folderUploadProgress,
                latestFolderAssignment = if (sessionExpired) null else it.latestFolderAssignment,
                storageInventory = if (sessionExpired) null else it.storageInventory,
                accessHistory = if (sessionExpired) null else it.accessHistory,
                latestGeneratedCode = if (sessionExpired) null else it.latestGeneratedCode,
                errorBanner = failure.message,
            )
        }
    }

    override fun onCleared() {
        clearFailedFolderUploads()
        super.onCleared()
    }
}
