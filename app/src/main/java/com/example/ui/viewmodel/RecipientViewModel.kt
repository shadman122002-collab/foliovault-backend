package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VaultRepository
import com.example.data.VaultResult
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BoundGrantState(
    val bindings: List<PersistedDeviceBinding>,
    val activeTokenDeviceIds: Set<String>,
    val tokenExpiresAtEpochSec: Map<String, Long>,
    val accessIssues: Map<String, String> = emptyMap(),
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
    val loadingPage: Int? = null,
    val currentBitmap: Bitmap? = null,
    val cachedPages: Map<Int, Bitmap> = emptyMap(),
    val pageErrors: Map<Int, String> = emptyMap(),
    val pageError: String? = null,
    val documentBinding: PersistedDeviceBinding? = null,
)

data class RecipientUiState(
    val serverUrl: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val activationCodeInput: String = "",
    val isBusy: Boolean = false,
    val isAddingDocument: Boolean = false,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
    val screenState: RecipientScreenState = RecipientScreenState.Bootstrapping,
    val viewer: ViewerState = ViewerState(),
) {
    val shouldEnforceFlagSecure: Boolean
        get() = viewer.isOpen
}

class RecipientViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipientUiState())
    val uiState: StateFlow<RecipientUiState> = _uiState.asStateFlow()

    // The cache is scoped by document ID so pages from different PDFs can never collide.
    private val memoryPageCache = LinkedHashMap<Pair<String, Int>, Bitmap>(4, 0.75f, true)
    private var activeFetchJob: Job? = null
    private var activeFetchPage: Int? = null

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
        }
    }

    private fun screenStateFor(
        bindings: List<PersistedDeviceBinding>,
        accessIssues: Map<String, String> = emptyMap(),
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
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            activationCodeInput = "",
                            isAddingDocument = false,
                            statusBanner = "Document added and bound to this device (${secLevel.displayLabel}).",
                            errorBanner = null,
                            screenState = screenStateFor(bindings, currentAccessIssues() - res.data.deviceId),
                        )
                    }
                }
            }
        }
    }

    fun renewTokenManually(binding: PersistedDeviceBinding) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val res = repository.renewAccessToken(binding)) {
                is VaultResult.Failure -> handleVaultFailure(binding, res)
                is VaultResult.Success -> {
                    val bindings = repository.loadBindings()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusBanner = "Access token renewed for ${res.data.documentTitle} using Keystore proof.",
                            screenState = screenStateFor(bindings, currentAccessIssues() - res.data.deviceId),
                        )
                    }
                }
            }
        }
    }

    fun openProtectedDocument(binding: PersistedDeviceBinding) {
        activeFetchJob?.cancel()
        purgeMemoryPageCache()
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            when (val meta = repository.refreshDocumentMeta(binding)) {
                is VaultResult.Failure -> handleVaultFailure(binding, meta)
                is VaultResult.Success -> {
                    val updatedBinding = meta.data
                    val bindings = repository.loadBindings()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAddingDocument = false,
                            screenState = screenStateFor(bindings, currentAccessIssues() - updatedBinding.deviceId),
                            viewer = ViewerState(
                                isOpen = true,
                                isPrivacyVeilActive = false,
                                currentPage = 1,
                                totalPages = updatedBinding.pageCount.coerceAtLeast(1),
                                isLoadingPage = true,
                                loadingPage = 1,
                                documentBinding = updatedBinding,
                            ),
                        )
                    }
                    loadViewerPage(updatedBinding, 1, makeCurrent = true)
                }
            }
        }
    }

    fun setVisiblePage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        if (!viewer.isOpen || pageNumber !in 1..viewer.totalPages) return
        _uiState.update {
            val pageBitmap = it.viewer.cachedPages[pageNumber]
            it.copy(
                viewer = it.viewer.copy(
                    currentPage = pageNumber,
                    currentBitmap = pageBitmap,
                    pageError = it.viewer.pageErrors[pageNumber],
                ),
            )
        }
    }

    fun requestPage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        val binding = viewer.documentBinding ?: return
        if (!viewer.isOpen || pageNumber !in 1..viewer.totalPages) return
        if (viewer.cachedPages[pageNumber] != null || viewer.pageErrors.containsKey(pageNumber)) return
        loadViewerPage(binding, pageNumber, makeCurrent = false)
    }

    fun retryPage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        val binding = viewer.documentBinding ?: return
        if (!viewer.isOpen || pageNumber !in 1..viewer.totalPages) return
        _uiState.update {
            it.copy(viewer = it.viewer.copy(pageErrors = it.viewer.pageErrors - pageNumber))
        }
        loadViewerPage(binding, pageNumber, makeCurrent = false, forceRetry = true)
    }

    fun navigateToPage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        val binding = viewer.documentBinding ?: return
        if (!viewer.isOpen || pageNumber !in 1..viewer.totalPages) return
        setVisiblePage(pageNumber)
        loadViewerPage(binding, pageNumber, makeCurrent = true)
    }

    fun retryCurrentPage() {
        retryPage(_uiState.value.viewer.currentPage)
    }

    private fun cacheKey(binding: PersistedDeviceBinding, pageNumber: Int): Pair<String, Int> =
        "${binding.serverUrl}:${binding.documentId}" to pageNumber

    private fun cachedPagesFor(binding: PersistedDeviceBinding): Map<Int, Bitmap> {
        val documentKey = "${binding.serverUrl}:${binding.documentId}"
        return memoryPageCache.entries
            .filter { it.key.first == documentKey && !it.value.isRecycled }
            .associate { it.key.second to it.value }
    }

    private fun loadViewerPage(
        binding: PersistedDeviceBinding,
        pageNumber: Int,
        makeCurrent: Boolean,
        forceRetry: Boolean = false,
    ) {
        val key = cacheKey(binding, pageNumber)
        val cached = memoryPageCache[key]
        if (cached != null && !cached.isRecycled) {
            val pages = cachedPagesFor(binding)
            _uiState.update { state ->
                state.copy(
                    viewer = state.viewer.copy(
                        currentPage = if (makeCurrent) pageNumber else state.viewer.currentPage,
                        currentBitmap = if (makeCurrent) cached else state.viewer.cachedPages[state.viewer.currentPage],
                        cachedPages = pages,
                        loadingPage = null,
                        isLoadingPage = false,
                        pageErrors = state.viewer.pageErrors - pageNumber,
                        pageError = if (makeCurrent) null else state.viewer.pageError,
                    ),
                )
            }
            return
        }

        if (!forceRetry && activeFetchJob?.isActive == true) return
        if (activeFetchJob?.isActive == true) activeFetchJob?.cancel()

        val fetchJob = viewModelScope.launch {
            activeFetchPage = pageNumber
            _uiState.update { state ->
                state.copy(
                    viewer = state.viewer.copy(
                        currentPage = if (makeCurrent) pageNumber else state.viewer.currentPage,
                        currentBitmap = if (makeCurrent) null else state.viewer.currentBitmap,
                        isLoadingPage = true,
                        loadingPage = pageNumber,
                        pageErrors = state.viewer.pageErrors - pageNumber,
                        pageError = if (makeCurrent) null else state.viewer.pageError,
                    ),
                )
            }
            try {
                when (val res = repository.fetchProtectedPageBitmap(binding, pageNumber)) {
                    is VaultResult.Failure -> {
                        if (res.code == "DEVICE_REVOKED" || res.code == "DOCUMENT_DISABLED") {
                            _uiState.update { it.copy(viewer = ViewerState(isOpen = false)) }
                            purgeMemoryPageCache()
                            handleVaultFailure(binding, res)
                        } else {
                            _uiState.update { state ->
                                state.copy(
                                    viewer = state.viewer.copy(
                                        isLoadingPage = false,
                                        loadingPage = null,
                                        pageErrors = state.viewer.pageErrors + (pageNumber to res.message),
                                        pageError = if (makeCurrent) res.message else state.viewer.pageError,
                                    ),
                                )
                            }
                        }
                    }
                    is VaultResult.Success -> {
                        val evicted = cacheBitmapInMemory(key, res.data)
                        val pages = cachedPagesFor(binding)
                        _uiState.update { state ->
                            val currentPage = if (makeCurrent) pageNumber else state.viewer.currentPage
                            state.copy(
                                viewer = state.viewer.copy(
                                    currentPage = currentPage,
                                    currentBitmap = if (currentPage == pageNumber) res.data else pages[currentPage],
                                    cachedPages = pages,
                                    isLoadingPage = false,
                                    loadingPage = null,
                                    pageErrors = state.viewer.pageErrors - pageNumber,
                                    pageError = if (currentPage == pageNumber) null else state.viewer.pageErrors[currentPage],
                                ),
                            )
                        }
                        val retained = pages.values.toSet() + listOfNotNull(_uiState.value.viewer.currentBitmap)
                        evicted.filterNot { it in retained }.forEach { bitmap ->
                            if (!bitmap.isRecycled) bitmap.recycle()
                        }
                    }
                }
            } finally {
                if (activeFetchPage == pageNumber) {
                    activeFetchPage = null
                }
            }
        }
        activeFetchJob = fetchJob
    }

    private fun cacheBitmapInMemory(
        cacheKey: Pair<String, Int>,
        bitmap: Bitmap,
    ): List<Bitmap> {
        memoryPageCache[cacheKey] = bitmap
        val evicted = mutableListOf<Bitmap>()
        while (memoryPageCache.size > MAX_RAM_CACHED_PAGES) {
            val eldestKey = memoryPageCache.entries.firstOrNull()?.key ?: break
            if (eldestKey == cacheKey) break
            memoryPageCache.remove(eldestKey)?.let(evicted::add)
        }
        return evicted
    }

    fun onViewerPausedOrBackgrounded() {
        if (!_uiState.value.viewer.isOpen) return
        activeFetchJob?.cancel()
        _uiState.update {
            it.copy(
                viewer = it.viewer.copy(
                    isPrivacyVeilActive = true,
                    currentBitmap = null,
                    cachedPages = emptyMap(),
                    loadingPage = null,
                    isLoadingPage = false,
                    pageErrors = emptyMap(),
                ),
            )
        }
        purgeMemoryPageCache()
    }

    fun onViewerResumed() {
        val state = _uiState.value
        if (!state.viewer.isOpen) return
        _uiState.update {
            it.copy(viewer = it.viewer.copy(isPrivacyVeilActive = false))
        }
        val binding = state.viewer.documentBinding ?: return
        if (state.viewer.cachedPages[state.viewer.currentPage] == null) {
            loadViewerPage(binding, state.viewer.currentPage, makeCurrent = true)
        }
    }

    fun closeProtectedViewer() {
        activeFetchJob?.cancel()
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
                    screenState = screenStateFor(bindings, currentAccessIssues() - binding.deviceId),
                    isAddingDocument = false,
                )
            }
        }
    }

    private fun currentAccessIssues(): Map<String, String> =
        (_uiState.value.screenState as? RecipientScreenState.BoundVault)?.grants?.accessIssues.orEmpty()

    private suspend fun handleVaultFailure(binding: PersistedDeviceBinding, failure: VaultResult.Failure) {
        if (failure.code == "DEVICE_REVOKED" || failure.code == "DOCUMENT_DISABLED") {
            repository.clearRecipientToken(binding)
            val bindings = repository.loadBindings()
            val issues = currentAccessIssues() + (binding.deviceId to failure.message)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBanner = null,
                    screenState = screenStateFor(bindings, issues),
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isBusy = false,
                    errorBanner = failure.message,
                )
            }
        }
    }

    private fun purgeMemoryPageCache() {
        val values = memoryPageCache.values.toList()
        memoryPageCache.clear()
        _uiState.update { state ->
            state.copy(
                viewer = state.viewer.copy(
                    currentBitmap = null,
                    cachedPages = emptyMap(),
                    loadingPage = null,
                    isLoadingPage = false,
                    pageErrors = emptyMap(),
                ),
            )
        }
        values.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    override fun onCleared() {
        activeFetchJob?.cancel()
        purgeMemoryPageCache()
        super.onCleared()
    }

    companion object {
        private const val MAX_RAM_CACHED_PAGES = 3
    }
}
