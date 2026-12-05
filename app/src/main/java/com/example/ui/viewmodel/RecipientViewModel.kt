package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VaultRepository
import com.example.data.RecipientFolderDto
import com.example.data.AppNotificationDto
import com.example.data.VaultResult
import com.google.firebase.messaging.FirebaseMessaging
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.UUID
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class BoundGrantState(
    val bindings: List<PersistedDeviceBinding>,
    val activeTokenDeviceIds: Set<String>,
    val tokenExpiresAtEpochSec: Map<String, Long>,
    val accessIssues: Map<String, String> = emptyMap(),
    val accessIssueCodes: Map<String, String> = emptyMap(),
)

sealed class RecipientScreenState {
    data object Bootstrapping : RecipientScreenState()
    data object NeedsActivation : RecipientScreenState()
    data class BoundVault(val grants: BoundGrantState) : RecipientScreenState()

    // Kept for compatibility with older UI tests and legacy single-grant states.
    data class Revoked(val binding: PersistedDeviceBinding, val reason: String) : RecipientScreenState()
    data class Disabled(val binding: PersistedDeviceBinding, val reason: String) : RecipientScreenState()
}

data class ViewerState(
    val isOpen: Boolean = false,
    val isPrivacyVeilActive: Boolean = false,
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val isLoadingPage: Boolean = false,
    val currentBitmap: Bitmap? = null,
    val pageError: String? = null,
    val pageBitmaps: Map<Int, Bitmap> = emptyMap(),
    val loadingPages: Set<Int> = emptySet(),
    val pageErrors: Map<Int, String> = emptyMap(),
    val documentBinding: PersistedDeviceBinding? = null,
)

data class PdfPreparationUiState(
    val binding: PersistedDeviceBinding,
    val documentTitle: String,
    val status: String = "queued",
    val pagesReady: Int = 0,
    val pageCount: Int = 0,
    val progressPercent: Int? = null,
    val errorMessage: String? = null,
)

data class RecipientUiState(
    val serverUrl: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val activationCodeInput: String = "",
    val isBusy: Boolean = false,
    val isAddingDocument: Boolean = false,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
    val screenState: RecipientScreenState = RecipientScreenState.Bootstrapping,
    val recipientFolders: List<RecipientFolderDto> = emptyList(),
    val notifications: List<AppNotificationDto> = emptyList(),
    val viewer: ViewerState = ViewerState(),
    val pdfPreparation: PdfPreparationUiState? = null,
    val vaultRevealBinding: PersistedDeviceBinding? = null,
    val pendingVaultFolderId: String? = null,
) {
    // FLAG_SECURE is applied app-wide to protect PDFs, chats, and Owner surfaces.
    val shouldEnforceFlagSecure: Boolean
        get() = true
}

private fun isTransientPreparationFailure(failure: VaultResult.Failure): Boolean =
    failure.code == "NETWORK_ERROR" ||
        failure.code == "UNEXPECTED_ERROR" ||
        failure.httpStatus in setOf(500, 502, 503, 504)

class RecipientViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipientUiState())
    val uiState: StateFlow<RecipientUiState> = _uiState.asStateFlow()

    // The cache is scoped by document ID so pages from different PDFs can never collide.
    private val memoryPageCache = LinkedHashMap<Pair<String, Int>, Bitmap>(4, 0.75f, true)
    private val pageFetchJobs = mutableMapOf<Int, Job>()
    private val pageFetchSemaphore = Semaphore(2)
    private var preparationJob: Job? = null
    private var readerPresenceJob: Job? = null
    private var readerPresenceSessionId: String? = null
    private var readerPresenceBinding: PersistedDeviceBinding? = null

    init {
        initialize()
    }

    fun initialize() {
        viewModelScope.launch {
            val savedUrl = repository.loadSavedServerUrl()
            val bindings = repository.loadBindings()
            _uiState.update {
                it.copy(
                    serverUrl = bindings.firstOrNull()?.serverUrl ?: savedUrl,
                    screenState = screenStateFor(bindings),
                    isAddingDocument = false,
                )
            }
            bindings.filter(repository::hasValidRecipientTokenInMemory).forEach { binding ->
                registerPushToken(binding)
            }
            bindings.firstOrNull(repository::hasValidRecipientTokenInMemory)?.let { binding ->
                refreshAssignedFolders(binding)
            }
        }
    }

    private suspend fun refreshAssignedFolders(binding: PersistedDeviceBinding) {
        if (!repository.hasValidRecipientTokenInMemory(binding)) return
        when (val result = repository.recipientListAssignedFolders(binding)) {
            is VaultResult.Success -> _uiState.update { it.copy(recipientFolders = result.data) }
            is VaultResult.Failure -> {
                // Folder grouping is supplemental; preserve the protected document list if unavailable.
            }
        }
        refreshRecipientNotifications(binding)
    }

    private suspend fun refreshRecipientNotifications(binding: PersistedDeviceBinding) {
        if (!repository.hasValidRecipientTokenInMemory(binding)) return
        when (val result = repository.recipientListNotifications(binding)) {
            is VaultResult.Success -> _uiState.update { state ->
                state.copy(notifications = result.data.map { it.copy(sourceBindingDeviceId = binding.deviceId) })
            }
            is VaultResult.Failure -> {
                // Notifications are supplemental and must not block PDF access.
            }
        }
    }

    fun markRecipientNotificationRead(binding: PersistedDeviceBinding, notificationId: String) {
        viewModelScope.launch {
            when (repository.recipientMarkNotificationRead(binding, notificationId)) {
                is VaultResult.Success -> refreshRecipientNotifications(binding)
                is VaultResult.Failure -> Unit
            }
        }
    }

    private fun screenStateFor(
        bindings: List<PersistedDeviceBinding>,
        accessIssues: Map<String, String> = emptyMap(),
        accessIssueCodes: Map<String, String> = emptyMap(),
    ): RecipientScreenState {
        if (bindings.isEmpty()) return RecipientScreenState.NeedsActivation
        val activeTokens = bindings.filter(repository::hasValidRecipientTokenInMemory)
            .map { it.deviceId }
            .toSet()
        val expiryMap = bindings.associate { it.deviceId to repository.recipientTokenExpiresAtEpoch(it) }
        return RecipientScreenState.BoundVault(
            BoundGrantState(
                bindings = bindings,
                activeTokenDeviceIds = activeTokens,
                tokenExpiresAtEpochSec = expiryMap,
                accessIssues = accessIssues,
                accessIssueCodes = accessIssueCodes,
            ),
        )
    }

    fun updateServerUrl(value: String) {
        _uiState.update { it.copy(serverUrl = value, errorBanner = null) }
    }

    fun updateActivationCode(value: String) {
        val cleaned = value.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(19)
        _uiState.update { it.copy(activationCodeInput = cleaned, errorBanner = null) }
    }

    fun addAnotherDocument() {
        val state = _uiState.value
        if (state.screenState !is RecipientScreenState.BoundVault) return
        _uiState.update {
            it.copy(
                isAddingDocument = true,
                activationCodeInput = "",
                errorBanner = null,
                statusBanner = null,
            )
        }
    }

    fun cancelAddingDocument() {
        _uiState.update {
            it.copy(
                isAddingDocument = false,
                activationCodeInput = "",
                errorBanner = null,
                statusBanner = null,
            )
        }
    }

    fun activateDevice() {
        val current = _uiState.value
        if (current.activationCodeInput.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Enter the one-time activation code shared by the owner.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.activateDevice(current.serverUrl, current.activationCodeInput)) {
                is VaultResult.Failure -> {
                    _uiState.update { it.copy(isBusy = false, errorBanner = res.message) }
                }
                is VaultResult.Success -> {
                    val secLevel = KeySecurityLevel.fromApi(res.data.keySecurityLevel)
                    val bindings = repository.loadBindings()
                    registerPushToken(res.data)
                    // Resolve folder membership before the reveal can route the Recipient
                    // into the correct folder or the single-document reader.
                    refreshAssignedFolders(res.data)
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            activationCodeInput = "",
                            isAddingDocument = false,
                            vaultRevealBinding = res.data,
                            pendingVaultFolderId = null,
                            statusBanner = "Document added and bound to this device (${secLevel.displayLabel}).",
                            errorBanner = null,
                            screenState = screenStateFor(bindings, currentAccessIssues() - res.data.deviceId, currentAccessIssueCodes() - res.data.deviceId),
                        )
                    }
                }
            }
        }
    }


    fun dismissVaultReveal() {
        val state = _uiState.value
        val binding = state.vaultRevealBinding ?: return
        val assignedFolder = state.recipientFolders.firstOrNull { folder ->
            folder.documents.any { it.activationRef == binding.activationRef }
        }
        val bindings = (state.screenState as? RecipientScreenState.BoundVault)?.grants?.bindings.orEmpty()
        _uiState.update {
            it.copy(
                vaultRevealBinding = null,
                pendingVaultFolderId = assignedFolder?.folderId,
            )
        }
        when {
            assignedFolder != null -> Unit // The library opens directly into this folder.
            bindings.size == 1 -> openProtectedDocument(binding)
            else -> Unit // Multiple unfiled grants stay in the library for selection.
        }
    }

    fun consumePendingVaultFolderEntry() {
        _uiState.update { it.copy(pendingVaultFolderId = null) }
    }

    private fun registerPushToken(binding: PersistedDeviceBinding) {
        if (!repository.hasValidRecipientTokenInMemory(binding)) return
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull() ?: return
        messaging.token
            .addOnSuccessListener { token ->
                if (token.isNullOrBlank()) return@addOnSuccessListener
                viewModelScope.launch {
                    // The repository signs the registration request with this grant's device key.
                    repository.recipientRegisterPushToken(binding, token)
                }
            }
            .addOnFailureListener {
                // Push registration is best-effort and must not block protected PDF access.
            }
    }

    fun renewTokenManually(binding: PersistedDeviceBinding) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.renewAccessToken(binding)) {
                is VaultResult.Failure -> {
                    if (res.code == "RENEWAL_REQUESTED") {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                errorBanner = null,
                                statusBanner = "Renewal request sent to the Owner. Access will resume after approval; reopen this PDF afterward.",
                            )
                        }
                    } else if (res.code == "RENEWAL_REJECTED") {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                errorBanner = null,
                                statusBanner = "The Owner declined the last renewal request. Contact the Owner before requesting access again.",
                            )
                        }
                    } else {
                        handleVaultFailure(binding, res)
                    }
                }
                is VaultResult.Success -> {
                    val bindings = repository.loadBindings()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Access token renewed for ${res.data.documentTitle} using Keystore proof.",
                            screenState = screenStateFor(bindings, currentAccessIssues() - res.data.deviceId, currentAccessIssueCodes() - res.data.deviceId),
                        )
                    }
                    repository.loadBindings().firstOrNull(repository::hasValidRecipientTokenInMemory)?.let {
                        refreshAssignedFolders(it)
                    }
                }
            }
        }
    }

    fun requestFolderRenewal(bindings: List<PersistedDeviceBinding>) {
        val uniqueBindings = bindings.distinctBy { it.deviceId }
        if (uniqueBindings.isEmpty()) {
            _uiState.update { it.copy(statusBanner = null, errorBanner = "No expired, bound PDFs in this folder can request renewal.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            var requested = 0
            var stillActive = 0
            var declined = 0
            var failed = 0
            uniqueBindings.forEach { binding ->
                when (val result = repository.renewAccessToken(binding)) {
                    is VaultResult.Success -> stillActive++
                    is VaultResult.Failure -> when (result.code) {
                        "RENEWAL_REQUESTED" -> requested++
                        "RENEWAL_REJECTED" -> declined++
                        else -> failed++
                    }
                }
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusBanner = buildString {
                        if (requested > 0) append("$requested renewal request(s) sent to the Owner. ")
                        if (stillActive > 0) append("$stillActive PDF(s) are still active according to the server. ")
                        if (declined > 0) append("$declined request(s) were previously declined; contact the Owner. ")
                        if (failed > 0) append("$failed PDF(s) could not request renewal.")
                    }.trim().ifBlank { "Folder renewal requests processed." },
                    errorBanner = if (failed > 0) "Some folder renewal requests could not be submitted." else null,
                )
            }
            uniqueBindings.firstOrNull(repository::hasValidRecipientTokenInMemory)?.let {
                refreshRecipientNotifications(it)
            }
        }
    }

    fun openProtectedDocument(binding: PersistedDeviceBinding) {
        stopReaderPresence()
        preparationJob?.cancel()
        cancelViewerPageJobs()
        purgeMemoryPageCache()
        preparationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    errorBanner = null,
                    statusBanner = null,
                    viewer = ViewerState(isOpen = false),
                    pdfPreparation = PdfPreparationUiState(
                        binding = binding,
                        documentTitle = binding.documentTitle,
                        status = "queued",
                        pageCount = binding.pageCount,
                    ),
                )
            }
            when (val meta = repository.refreshDocumentMeta(binding)) {
                is VaultResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            pdfPreparation = it.pdfPreparation?.copy(
                                status = "failed",
                                errorMessage = meta.message,
                            ),
                        )
                    }
                    handleVaultFailure(binding, meta)
                }
                is VaultResult.Success -> {
                    val updatedBinding = meta.data
                    val title = updatedBinding.documentTitle.ifBlank { "Protected document" }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            pdfPreparation = PdfPreparationUiState(
                                binding = updatedBinding,
                                documentTitle = title,
                                status = "queued",
                                pageCount = updatedBinding.pageCount.coerceAtLeast(1),
                            ),
                        )
                    }
                    var statusResult = repository.startPdfPreparation(updatedBinding)
                    var startRetries = 0
                    while (statusResult is VaultResult.Failure &&
                        isTransientPreparationFailure(statusResult) &&
                        startRetries < 3
                    ) {
                        _uiState.update {
                            it.copy(
                                pdfPreparation = it.pdfPreparation?.copy(
                                    status = "retrying",
                                    errorMessage = "The secure service is temporarily unavailable. Retrying automatically…",
                                ),
                            )
                        }
                        delay(700L * (startRetries + 1))
                        statusResult = repository.startPdfPreparation(updatedBinding)
                        startRetries++
                    }
                    val startFailure = statusResult as? VaultResult.Failure
                    if (startFailure != null) {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pdfPreparation = it.pdfPreparation?.copy(
                                    status = "failed",
                                    errorMessage = startFailure.message,
                                ),
                            )
                        }
                        return@launch
                    }
                    var preparation = (statusResult as VaultResult.Success).data
                    var pollRetries = 0
                    while (
                        (preparation.status == "queued" || preparation.status == "processing") &&
                        preparation.pagesReady <= 0
                    ) {
                        _uiState.update {
                            it.copy(
                                pdfPreparation = it.pdfPreparation?.copy(
                                    status = preparation.status,
                                    pagesReady = preparation.pagesReady,
                                    pageCount = preparation.pageCount,
                                    progressPercent = preparation.progressPercent,
                                    errorMessage = null,
                                ),
                            )
                        }
                        // Open as soon as the first page is securely prepared.
                        // Later pages continue in the server background.
                        if (preparation.pagesReady > 0) break
                        delay(900)
                        statusResult = repository.getPdfPreparationStatus(updatedBinding)
                        val pollFailure = statusResult as? VaultResult.Failure
                        if (pollFailure != null) {
                            if (isTransientPreparationFailure(pollFailure) && pollRetries < 3) {
                                pollRetries++
                                _uiState.update {
                                    it.copy(
                                        pdfPreparation = it.pdfPreparation?.copy(
                                            status = "retrying",
                                            errorMessage = "Connection interrupted. Checking preparation again…",
                                        ),
                                    )
                                }
                                delay(800L * pollRetries)
                                continue
                            }
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    pdfPreparation = it.pdfPreparation?.copy(
                                        status = "failed",
                                        errorMessage = pollFailure.message,
                                    ),
                                )
                            }
                            return@launch
                        }
                        pollRetries = 0
                        preparation = (statusResult as VaultResult.Success).data
                    }
                    if (preparation.pagesReady > 0 && preparation.pageCount > 0) {
                        _uiState.update {
                            it.copy(
                                isBusy = true,
                                pdfPreparation = it.pdfPreparation?.copy(
                                    status = "finalizing",
                                    pagesReady = preparation.pagesReady,
                                    pageCount = preparation.pageCount,
                                    progressPercent = preparation.progressPercent,
                                    errorMessage = null,
                                ),
                                viewer = ViewerState(
                                    isOpen = true,
                                    isPrivacyVeilActive = false,
                                    currentPage = 1,
                                    totalPages = updatedBinding.pageCount.coerceAtLeast(1),
                                    isLoadingPage = true,
                                    documentBinding = updatedBinding,
                                ),
                            )
                        }
                        requestViewerPage(updatedBinding, 1)
                        val firstPageState = uiState.first { state ->
                            state.viewer.pageBitmaps[1]?.let { !it.isRecycled } == true ||
                                state.viewer.pageErrors.containsKey(1)
                        }
                        if (firstPageState.viewer.pageBitmaps[1]?.let { !it.isRecycled } == true) {
                            startReaderPresence(updatedBinding)
                            val bindings = repository.loadBindings()
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    isAddingDocument = false,
                                    pdfPreparation = null,
                                    screenState = screenStateFor(
                                        bindings,
                                        currentAccessIssues() - updatedBinding.deviceId,
                                        currentAccessIssueCodes() - updatedBinding.deviceId,
                                    ),
                                )
                            }
                        } else {
                            val pageError = firstPageState.viewer.pageErrors[1]
                                ?: "The first prepared page could not be loaded. Retry to open the document."
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    viewer = ViewerState(isOpen = false),
                                    pdfPreparation = it.pdfPreparation?.copy(
                                        status = "failed",
                                        pagesReady = preparation.pageCount,
                                        pageCount = preparation.pageCount,
                                        progressPercent = 100,
                                        errorMessage = pageError,
                                    ),
                                )
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pdfPreparation = it.pdfPreparation?.copy(
                                    status = "failed",
                                    pagesReady = preparation.pagesReady,
                                    pageCount = preparation.pageCount,
                                    progressPercent = preparation.progressPercent,
                                    errorMessage = preparation.errorMessage
                                        ?: "The complete PDF was not prepared. Retry to continue.",
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    fun cancelPdfPreparation() {
        stopReaderPresence()
        preparationJob?.cancel()
        preparationJob = null
        cancelViewerPageJobs()
        purgeMemoryPageCache()
        _uiState.update {
            it.copy(
                isBusy = false,
                pdfPreparation = null,
                viewer = ViewerState(isOpen = false),
            )
        }
    }

    fun retryPdfPreparation() {
        val binding = _uiState.value.pdfPreparation?.binding ?: return
        openProtectedDocument(binding)
    }

    fun navigateToPage(pageNumber: Int) {
        setCurrentVisiblePage(pageNumber)
        requestViewerPage(pageNumber)
    }

    fun setCurrentVisiblePage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        if (!viewer.isOpen || pageNumber !in 1..viewer.totalPages) return
        // Prioritize the visible page and its two-page lookahead after a fast fling.
        val keepPages = (pageNumber - 1).coerceAtLeast(1)..(pageNumber + 2).coerceAtMost(viewer.totalPages)
        pageFetchJobs.filterKeys { it !in keepPages }.values.toList().forEach { it.cancel() }
        _uiState.update {
            it.copy(
                viewer = it.viewer.copy(
                    currentPage = pageNumber,
                    currentBitmap = it.viewer.pageBitmaps[pageNumber],
                ),
            )
        }
    }

    fun requestViewerPage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        val binding = viewer.documentBinding ?: return
        if (!viewer.isOpen || pageNumber !in 1..viewer.totalPages) return
        requestViewerPage(binding, pageNumber)
    }

    fun retryCurrentPage() {
        requestViewerPage(_uiState.value.viewer.currentPage)
    }

    private fun requestViewerPage(binding: PersistedDeviceBinding, pageNumber: Int) {
        val viewer = _uiState.value.viewer
        if (!viewer.isOpen || pageNumber !in 1..viewer.totalPages) return
        val cacheKey = "${binding.serverUrl}:${binding.documentId}:${binding.deviceId}:${binding.activationRef}" to pageNumber
        val cached = memoryPageCache[cacheKey]
        if (cached != null && !cached.isRecycled) {
            _uiState.update {
                it.copy(
                    viewer = it.viewer.copy(
                        currentBitmap = if (it.viewer.currentPage == pageNumber) cached else it.viewer.currentBitmap,
                        pageBitmaps = it.viewer.pageBitmaps + (pageNumber to cached),
                        loadingPages = it.viewer.loadingPages - pageNumber,
                        isLoadingPage = (it.viewer.loadingPages - pageNumber).isNotEmpty(),
                        pageErrors = it.viewer.pageErrors - pageNumber,
                    ),
                )
            }
            return
        }
        if (pageFetchJobs[pageNumber]?.isActive == true) return

        _uiState.update {
            it.copy(
                viewer = it.viewer.copy(
                    loadingPages = it.viewer.loadingPages + pageNumber,
                    isLoadingPage = true,
                    pageErrors = it.viewer.pageErrors - pageNumber,
                ),
            )
        }

        pageFetchJobs[pageNumber] = viewModelScope.launch {
            try {
                when (val result = pageFetchSemaphore.withPermit {
                    repository.fetchProtectedPageBitmap(binding, pageNumber)
                }) {
                    is VaultResult.Failure -> {
                        if (result.code in setOf(
                                "PDF_NOT_READY",
                                "PREPARED_PAGE_MISSING",
                                "PREPARED_PAGE_INTEGRITY_FAILED",
                            )
                        ) {
                            // A missing/corrupt prepared object invalidates the ready state.
                            // Re-enter preparation automatically instead of leaving the
                            // recipient with a permanently broken page.
                            viewModelScope.launch { openProtectedDocument(binding) }
                        } else if (result.code in setOf("DEVICE_REVOKED", "DEVICE_POLICY_BANNED", "DOCUMENT_DISABLED")) {
                            cancelViewerPageJobs()
                            _uiState.update { it.copy(viewer = ViewerState(isOpen = false)) }
                            purgeMemoryPageCache()
                            handleVaultFailure(binding, result)
                        } else {
                            _uiState.update {
                                it.copy(
                                    viewer = it.viewer.copy(
                                        loadingPages = it.viewer.loadingPages - pageNumber,
                                        isLoadingPage = (it.viewer.loadingPages - pageNumber).isNotEmpty(),
                                        pageErrors = it.viewer.pageErrors + (pageNumber to result.message),
                                    ),
                                )
                            }
                        }
                    }
                    is VaultResult.Success -> {
                        val evictedPage = cacheBitmapInMemory(cacheKey, result.data)
                        _uiState.update {
                            val pages = it.viewer.pageBitmaps
                                .filterKeys { key -> key != evictedPage } + (pageNumber to result.data)
                            it.copy(
                                viewer = it.viewer.copy(
                                    currentBitmap = when (it.viewer.currentPage) {
                                        pageNumber -> result.data
                                        evictedPage -> null
                                        else -> it.viewer.currentBitmap
                                    },
                                    pageBitmaps = pages,
                                    loadingPages = it.viewer.loadingPages - pageNumber,
                                    isLoadingPage = (it.viewer.loadingPages - pageNumber).isNotEmpty(),
                                    pageErrors = it.viewer.pageErrors - pageNumber,
                                ),
                            )
                        }
                    }
                }
            } finally {
                if (pageFetchJobs[pageNumber] === coroutineContext[Job]) {
                    pageFetchJobs.remove(pageNumber)
                }
            }
        }
    }

    private fun cacheBitmapInMemory(cacheKey: Pair<String, Int>, bitmap: Bitmap): Int? {
        memoryPageCache[cacheKey] = bitmap
        var evictedPage: Int? = null
        while (memoryPageCache.size > MAX_RAM_CACHED_PAGES) {
            val eldestKey = memoryPageCache.entries.firstOrNull()?.key ?: break
            if (eldestKey == cacheKey) break
            val removed = memoryPageCache.remove(eldestKey)
            evictedPage = eldestKey.second
            if (removed != null && removed !== bitmap && !removed.isRecycled) {
                removed.recycle()
            }
        }
        return evictedPage
    }

    private fun cancelViewerPageJobs() {
        pageFetchJobs.values.forEach { it.cancel() }
        pageFetchJobs.clear()
    }

    /**
     * Releases decoded PDF page memory when Android reports foreground memory pressure.
     * The protected document stays open; its current page is fetched again through the
     * same signed, device-bound endpoint after the cache has been cleared.
     */
    fun onViewerMemoryPressure() {
        val viewer = _uiState.value.viewer
        if (!viewer.isOpen) {
            purgeMemoryPageCache()
            return
        }
        val pageToRestore = viewer.currentPage.coerceIn(1, viewer.totalPages.coerceAtLeast(1))
        cancelViewerPageJobs()
        _uiState.update { state ->
            state.copy(
                viewer = state.viewer.copy(
                    currentBitmap = null,
                    pageBitmaps = emptyMap(),
                    loadingPages = emptySet(),
                    isLoadingPage = false,
                    pageErrors = state.viewer.pageErrors - pageToRestore,
                ),
            )
        }
        purgeMemoryPageCache()
        requestViewerPage(pageToRestore)
    }

    fun onViewerPausedOrBackgrounded() {
        stopReaderPresence()
        if (!_uiState.value.viewer.isOpen) return
        cancelViewerPageJobs()
        _uiState.update {
            it.copy(
                viewer = it.viewer.copy(
                    isPrivacyVeilActive = true,
                    currentBitmap = null,
                    pageBitmaps = emptyMap(),
                    loadingPages = emptySet(),
                ),
            )
        }
        purgeMemoryPageCache()
    }


    private fun startReaderPresence(binding: PersistedDeviceBinding) {
        if (!repository.hasValidRecipientTokenInMemory(binding)) return
        readerPresenceJob?.cancel()
        val sessionId = UUID.randomUUID().toString()
        readerPresenceSessionId = sessionId
        readerPresenceBinding = binding
        readerPresenceJob = viewModelScope.launch {
            repository.recipientUpdateReaderPresence(binding, sessionId, true)
            while (isActive) {
                delay(15_000)
                val viewer = _uiState.value.viewer
                if (!viewer.isOpen || viewer.documentBinding?.deviceId != binding.deviceId) break
                repository.recipientUpdateReaderPresence(binding, sessionId, true)
            }
        }
    }

    private fun stopReaderPresence() {
        readerPresenceJob?.cancel()
        readerPresenceJob = null
        val binding = readerPresenceBinding
        val sessionId = readerPresenceSessionId
        readerPresenceBinding = null
        readerPresenceSessionId = null
        if (binding != null && sessionId != null && repository.hasValidRecipientTokenInMemory(binding)) {
            viewModelScope.launch {
                repository.recipientUpdateReaderPresence(binding, sessionId, false)
            }
        }
    }

    fun onViewerResumed() {
        val state = _uiState.value
        if (!state.viewer.isOpen) return
        state.viewer.documentBinding?.let(::startReaderPresence)
        _uiState.update {
            it.copy(viewer = it.viewer.copy(isPrivacyVeilActive = false))
        }
        requestViewerPage(state.viewer.currentPage)
    }

    fun closeProtectedViewer() {
        stopReaderPresence()
        preparationJob?.cancel()
        preparationJob = null
        cancelViewerPageJobs()
        _uiState.update {
            it.copy(viewer = ViewerState(isOpen = false))
        }
        purgeMemoryPageCache()
    }

    fun unlinkDevice(binding: PersistedDeviceBinding) {
        val shouldCloseViewer = _uiState.value.viewer.documentBinding?.deviceId == binding.deviceId
        if (shouldCloseViewer) closeProtectedViewer()
        viewModelScope.launch {
            repository.unlinkBinding(binding)
            val bindings = repository.loadBindings()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBanner = null,
                    statusBanner = "Removed from this app. The owner’s server-side authorization is unchanged; ask the owner to revoke it if access should end.",
                    screenState = screenStateFor(bindings, currentAccessIssues() - binding.deviceId, currentAccessIssueCodes() - binding.deviceId),
                    isAddingDocument = false,
                )
            }
        }
    }

    private fun currentAccessIssues(): Map<String, String> =
        (_uiState.value.screenState as? RecipientScreenState.BoundVault)?.grants?.accessIssues.orEmpty()

    private fun currentAccessIssueCodes(): Map<String, String> =
        (_uiState.value.screenState as? RecipientScreenState.BoundVault)?.grants?.accessIssueCodes.orEmpty()

    private suspend fun handleVaultFailure(binding: PersistedDeviceBinding, failure: VaultResult.Failure) {
        if (failure.code == "DEVICE_KEY_INVALIDATED") {
            repository.clearRecipientToken(binding)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBanner = "This device's protected signing key was permanently invalidated. Ask the Owner to revoke this binding and issue a fresh activation code; the consumed code cannot be reused.",
                )
            }
        } else if (
            failure.code == "DEVICE_REVOKED" ||
            failure.code == "DEVICE_POLICY_BANNED" ||
            failure.code == "CAPTURE_TEMPORARY_BAN" ||
            failure.code == "DOCUMENT_DISABLED"
        ) {
            repository.clearRecipientToken(binding)
            val bindings = repository.loadBindings()
            val issues = currentAccessIssues() + (binding.deviceId to failure.message)
            val issueCodes = currentAccessIssueCodes() + (binding.deviceId to failure.code)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBanner = null,
                    screenState = screenStateFor(bindings, issues, issueCodes),
                )
            }
        } else {
            val userMessage = when (failure.code) {
                "KEYSTORE_ERROR", "KEYSTORE_SIGN_ERROR" ->
                    "This device's protected signing key is missing or unavailable. Do not reuse the already-consumed activation code. Ask the Owner to revoke this device binding and issue a fresh activation code before activating again."
                else -> failure.message
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBanner = userMessage,
                )
            }
        }
    }

    private fun purgeMemoryPageCache() {
        val values = memoryPageCache.values.toList()
        memoryPageCache.clear()
        values.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    override fun onCleared() {
        cancelViewerPageJobs()
        purgeMemoryPageCache()
        super.onCleared()
    }

    companion object {
        private const val MAX_RAM_CACHED_PAGES = 3
    }
}
