package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatTimelineResponseDto
import com.example.data.VaultNotificationDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import com.example.security.KeySecurityLevel
import com.example.security.LocalBindingKeyUnavailableException
import com.example.security.LocalBindingDataUnavailableException
import com.example.security.LocalRecoveryPendingReason
import com.example.security.PersistedDeviceBinding
import com.example.security.GlobalDeviceBanMarkerUnavailableException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

data class BoundGrantState(
    val bindings: List<PersistedDeviceBinding>,
    val activeTokenDeviceIds: Set<String>,
    val tokenExpiresAtEpochSec: Map<String, Long>,
    val accessIssues: Map<String, String> = emptyMap(),
)

sealed class RecipientScreenState {
    data object Bootstrapping : RecipientScreenState()
    data class BootstrapFailed(val reason: String) : RecipientScreenState()
    data object NeedsActivation : RecipientScreenState()
    data class BoundVault(val grants: BoundGrantState) : RecipientScreenState()
    data class GlobalDeviceBanned(
        val reason: String,
        val canAttemptRecovery: Boolean = true,
    ) : RecipientScreenState()
    data class LocalRecoveryRequired(val reason: String) : RecipientScreenState()
    data class LocalGrantDataUnavailable(val reason: String) : RecipientScreenState()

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

data class RecipientUiState(
    val serverUrl: String = VaultRepository.DEFAULT_PLACEHOLDER_URL,
    val activationCodeInput: String = "",
    val isBusy: Boolean = false,
    val isPreparingDocument: Boolean = false,
    val preparationPercent: Int = 0,
    val preparationPreparedPages: Int = 0,
    val preparationTotalPages: Int = 0,
    val preparingBinding: PersistedDeviceBinding? = null,
    val preparationError: String? = null,
    val isAddingDocument: Boolean = false,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
    val screenState: RecipientScreenState = RecipientScreenState.Bootstrapping,
    val viewer: ViewerState = ViewerState(),
    val activationRevealPending: Boolean = false,
    /** One-time code retained in RAM only for the post-activation vault-door label. */
    val authorizationRevealCode: String? = null,
    val chatBindingDeviceId: String? = null,
    val chatTimeline: ChatTimelineResponseDto? = null,
    /** Server conversation state needs a fresh read before any further mutation or new request. */
    val chatNeedsRefresh: Boolean = false,
    val isChatBusy: Boolean = false,
    val chatError: String? = null,
    val chatStatus: String? = null,
    val notifications: List<VaultNotificationDto> = emptyList(),
    val notificationBindingKey: String? = null,
    val isNotificationsBusy: Boolean = false,
    val notificationsError: String? = null,
) {
    val shouldEnforceFlagSecure: Boolean
        get() = viewer.isOpen || activationCodeInput.isNotBlank() || !authorizationRevealCode.isNullOrBlank()
}

class RecipientViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipientUiState())
    val uiState: StateFlow<RecipientUiState> = _uiState.asStateFlow()

    // The cache is scoped by document ID so pages from different PDFs can never collide.
    private val memoryPageCache = LinkedHashMap<Pair<String, Int>, Bitmap>(4, 0.75f, true)
    private val activeFetchJobs = mutableMapOf<Pair<String, Int>, Job>()
    private var preparationWaitJob: Job? = null
    private var preparationRetryJob: Job? = null
    private var notificationRefreshJob: Job? = null
    private var notificationMutationJob: Job? = null
    private var activeChatOperation: Job? = null
    private val activeLocalMutationJobs = mutableSetOf<Job>()

    private fun trackLocalMutation(job: Job) {
        activeLocalMutationJobs += job
        job.invokeOnCompletion { activeLocalMutationJobs.remove(job) }
        job.start()
    }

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

    init {
        initialize()
    }

    fun updateServerUrl(url: String) {
        if (_uiState.value.screenState is RecipientScreenState.GlobalDeviceBanned) return
        _uiState.update { it.copy(serverUrl = url) }
    }

    fun initialize() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                isBusy = true,
                errorBanner = null,
                statusBanner = null,
                screenState = RecipientScreenState.Bootstrapping,
                isAddingDocument = false,
                activationCodeInput = "",
                activationRevealPending = false,
                authorizationRevealCode = null,
            )
        }
        viewModelScope.launch {
            try {
                val globalBanMarker = try {
                    repository.loadGlobalDeviceBanMarker()
                } catch (error: GlobalDeviceBanMarkerUnavailableException) {
                    repository.clearRecipientTokens()
                    val message = error.message
                        ?: "The saved installation-wide device restriction cannot be verified. Access remains blocked."
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            screenState = RecipientScreenState.GlobalDeviceBanned(
                                reason = message,
                                canAttemptRecovery = false,
                            ),
                            errorBanner = message,
                            statusBanner = null,
                        )
                    }
                    return@launch
                }

                if (globalBanMarker != null) {
                    repository.clearRecipientTokens()
                    val bindings = try {
                        repository.loadBindings()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        val message = when (error) {
                            is LocalBindingKeyUnavailableException,
                            is LocalBindingDataUnavailableException ->
                                "The installation-wide device ban is still active locally, but its encrypted pending recovery record cannot be read. Do not reset the local vault or create a new signing key. Restore the original local Keystore and encrypted data first."
                            else ->
                                "The installation-wide device ban is still active locally, but saved device grants could not be read. Access remains blocked."
                        }
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                serverUrl = globalBanMarker.serverUrl,
                                screenState = RecipientScreenState.GlobalDeviceBanned(
                                    reason = message,
                                    canAttemptRecovery = false,
                                ),
                                errorBanner = message,
                                statusBanner = null,
                            )
                        }
                        return@launch
                    }

                    val pendingRecovery = bindings.lastOrNull {
                        it.serverUrl == globalBanMarker.serverUrl &&
                            it.keyFingerprint.equals(globalBanMarker.keyFingerprint, ignoreCase = true) &&
                            it.isGlobalBanRecoveryPending
                    }
                    if (pendingRecovery != null) {
                        when (val result = repository.completeGlobalBanRecovery(pendingRecovery)) {
                            is VaultResult.Success -> {
                                val refreshed = repository.loadBindings()
                                _uiState.update {
                                    it.copy(
                                        isBusy = false,
                                        serverUrl = globalBanMarker.serverUrl,
                                        screenState = screenStateFor(refreshed),
                                        isAddingDocument = false,
                                        errorBanner = null,
                                        statusBanner = "Original device identity verified. Encrypted local recovery completed.",
                                    )
                                }
                            }
                            is VaultResult.Failure -> {
                                repository.clearRecipientTokens()
                                _uiState.update {
                                    it.copy(
                                        isBusy = false,
                                        serverUrl = globalBanMarker.serverUrl,
                                        screenState = RecipientScreenState.GlobalDeviceBanned(
                                            reason = "This installation remains blocked. Complete the Owner's unban and key-bound recovery process using the original Android Keystore identity.",
                                            canAttemptRecovery = result.code !in setOf(
                                                "GLOBAL_DEVICE_BAN_MARKER_UNAVAILABLE",
                                                "GLOBAL_DEVICE_BAN_IDENTITY_MISMATCH",
                                                "LOCAL_BINDING_DATA_UNAVAILABLE",
                                                "LOCAL_BINDING_KEY_UNAVAILABLE",
                                            ),
                                        ),
                                        errorBanner = result.message,
                                        statusBanner = null,
                                    )
                                }
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                serverUrl = globalBanMarker.serverUrl,
                                screenState = RecipientScreenState.GlobalDeviceBanned(
                                    reason = "This device is blocked from all FolioVault features. After the Owner removes the global device ban, enter a new activation code issued for this same device signing key. Previously revoked grants are not restored.",
                                    canAttemptRecovery = true,
                                ),
                                isAddingDocument = false,
                                errorBanner = null,
                                statusBanner = null,
                            )
                        }
                    }
                    return@launch
                }

                when (repository.pendingLocalRecoveryReason()) {
                    LocalRecoveryPendingReason.KEY_UNAVAILABLE -> {
                        enterLocalRecoveryRequired(
                            "A previously confirmed local-vault reset was interrupted. Review and confirm recovery again before activating this device.",
                        )
                        return@launch
                    }
                    LocalRecoveryPendingReason.DATA_UNAVAILABLE,
                    LocalRecoveryPendingReason.UNKNOWN -> {
                        enterLocalDataRecoveryRequired(
                            "A previously confirmed local grant-data reset was interrupted. Review and confirm recovery again before activating this device.",
                        )
                        return@launch
                    }
                    null -> Unit
                }

                val savedUrl = repository.loadSavedServerUrl()
                val bindings = repository.loadBindings()
                if (bindings.isEmpty()) {
                    when (val policy = repository.checkInstallationPolicyStatus(savedUrl)) {
                        is VaultResult.Success -> if (policy.data) {
                            repository.clearRecipientTokens()
                            val message = "The server confirms this Android installation is globally banned. The Owner must remove the ban before recovery; recovery still requires the original device signing key."
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    serverUrl = savedUrl,
                                    screenState = RecipientScreenState.GlobalDeviceBanned(
                                        reason = message,
                                        canAttemptRecovery = true,
                                    ),
                                    errorBanner = null,
                                    statusBanner = null,
                                )
                            }
                            return@launch
                        }
                        is VaultResult.Failure -> {
                            val message = "The installation-wide device policy could not be verified. Connect to the configured FolioVault server and retry; activation remains blocked."
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    serverUrl = savedUrl,
                                    screenState = RecipientScreenState.BootstrapFailed(message),
                                    errorBanner = message,
                                )
                            }
                            return@launch
                        }
                    }
                }
                if (bindings.any { it.isGlobalBanRecoveryPending }) {
                    repository.clearRecipientTokens()
                    val message = "A pending global-device recovery record exists without its durable installation marker. Access remains blocked; no replacement signing key will be created."
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            screenState = RecipientScreenState.GlobalDeviceBanned(message, canAttemptRecovery = false),
                            errorBanner = message,
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        serverUrl = savedUrl,
                        screenState = screenStateFor(bindings),
                        isBusy = false,
                        isAddingDocument = false,
                        errorBanner = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: LocalBindingKeyUnavailableException) {
                enterLocalRecoveryRequired(
                    error.message ?: "The encrypted local vault key is unavailable. Recover this device before reactivation.",
                )
            } catch (error: LocalBindingDataUnavailableException) {
                enterLocalDataRecoveryRequired(
                    error.message ?: "The saved encrypted local document records cannot be verified.",
                )
            } catch (_: Exception) {
                val message = "Saved Recipient device access could not be loaded. Check local storage availability and retry."
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        screenState = RecipientScreenState.BootstrapFailed(message),
                        errorBanner = message,
                    )
                }
            }
        }
    }

    private fun screenStateFor(
        bindings: List<PersistedDeviceBinding>,
        accessIssues: Map<String, String> = emptyMap(),
    ): RecipientScreenState {
        if (bindings.any { it.isGlobalBanRecoveryPending }) {
            return RecipientScreenState.GlobalDeviceBanned(
                "A pending global-device recovery record is present. Restore the durable installation marker before continuing.",
                canAttemptRecovery = false,
            )
        }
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

    fun updateActivationCode(value: String) {
        val cleaned = value.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(19)
        _uiState.update { it.copy(activationCodeInput = cleaned, authorizationRevealCode = null, errorBanner = null) }
    }

    fun addAnotherDocument() {
        val state = _uiState.value
        if (state.isBusy || state.screenState !is RecipientScreenState.BoundVault) return
        _uiState.update {
            it.copy(
                isAddingDocument = true,
                activationCodeInput = "",
                authorizationRevealCode = null,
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
                authorizationRevealCode = null,
                errorBanner = null,
                statusBanner = null,
            )
        }
    }

    fun activateDevice() {
        val current = _uiState.value
        if (current.isBusy) return
        val globalBanState = current.screenState as? RecipientScreenState.GlobalDeviceBanned
        if (globalBanState != null && !globalBanState.canAttemptRecovery) return
        if (current.activationCodeInput.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Enter the one-time activation code shared by the owner.") }
            return
        }
        val mutation = viewModelScope.launch(start = CoroutineStart.LAZY) {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val res = repository.activateDevice(current.serverUrl, current.activationCodeInput)) {
                    is VaultResult.Failure -> {
                        if (res.code in setOf("DEVICE_POLICY_BANNED", "GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED")) {
                            val markerSaved = try {
                                repository.loadGlobalDeviceBanMarker() != null
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                false
                            }
                            repository.clearRecipientTokens()
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    screenState = RecipientScreenState.GlobalDeviceBanned(
                                        res.message,
                                        canAttemptRecovery = markerSaved,
                                    ),
                                    errorBanner = if (markerSaved) null else "The server blocked this installation, but the local restriction marker could not be verified. Access remains blocked.",
                                    statusBanner = null,
                                )
                            }
                            return@launch
                        }

                        if (_uiState.value.screenState is RecipientScreenState.GlobalDeviceBanned &&
                            res.code in setOf(
                                "LOCAL_BINDING_KEY_UNAVAILABLE",
                                "LOCAL_DEVICE_KEY_UNAVAILABLE",
                                "LOCAL_BINDING_DATA_UNAVAILABLE",
                                "GLOBAL_DEVICE_BAN_MARKER_UNAVAILABLE",
                                "GLOBAL_DEVICE_BAN_IDENTITY_MISMATCH",
                                "LOCAL_DEVICE_IDENTITY_MISMATCH",
                            )
                        ) {
                            repository.clearRecipientTokens()
                            _uiState.update { state ->
                                val banned = state.screenState as? RecipientScreenState.GlobalDeviceBanned
                                state.copy(
                                    isBusy = false,
                                    screenState = banned?.copy(canAttemptRecovery = false) ?: state.screenState,
                                    errorBanner = res.message,
                                )
                            }
                            return@launch
                        }

                        if (res.code in setOf(
                                "LOCAL_BINDING_KEY_UNAVAILABLE",
                                "LOCAL_DEVICE_KEY_UNAVAILABLE",
                            )
                        ) {
                            enterLocalRecoveryRequired(res.message)
                            return@launch
                        }
                        if (res.code == "LOCAL_BINDING_DATA_UNAVAILABLE") {
                            enterLocalDataRecoveryRequired(res.message)
                            return@launch
                        }
                        if (res.code == "LOCAL_BINDING_SAVE_FAILED") {
                            val savedBindings = try {
                                repository.loadBindings()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                if (handleLocalStorageException(error)) return@launch
                                null
                            }
                            _uiState.update { state ->
                                state.copy(
                                    isBusy = false,
                                    activationCodeInput = "",
                                    isAddingDocument = false,
                                    screenState = if (state.screenState is RecipientScreenState.GlobalDeviceBanned) {
                                        state.screenState
                                    } else {
                                        savedBindings?.let {
                                            screenStateFor(it, currentAccessIssues())
                                        } ?: RecipientScreenState.BootstrapFailed(
                                            "The server accepted activation, but local encrypted grants could not be read. Retry local access; do not reuse the one-time code.",
                                        )
                                    },
                                    errorBanner = res.message,
                                )
                            }
                        } else {
                            _uiState.update { it.copy(isBusy = false, errorBanner = res.message) }
                        }
                    }
                    is VaultResult.Success -> {
                        val secLevel = KeySecurityLevel.fromApi(res.data.keySecurityLevel)
                        val bindings = try {
                            repository.loadBindings()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            if (handleLocalStorageException(error)) return@launch
                            val message = "Activation was accepted, but the encrypted local grant list could not be reloaded. Retry local access; do not reuse the one-time code."
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    activationCodeInput = "",
                                    isAddingDocument = false,
                                    screenState = RecipientScreenState.BootstrapFailed(message),
                                    errorBanner = message,
                                )
                            }
                            return@launch
                        }
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                activationCodeInput = "",
                                isAddingDocument = false,
                                activationRevealPending = current.screenState == RecipientScreenState.NeedsActivation && !current.isAddingDocument,
                                authorizationRevealCode = current.activationCodeInput.takeIf {
                                    current.screenState == RecipientScreenState.NeedsActivation && !current.isAddingDocument
                                },
                                statusBanner = "Document added and bound to this device (${secLevel.displayLabel}).",
                                errorBanner = null,
                                screenState = screenStateFor(bindings, currentAccessIssues() - res.data.deviceId),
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
                        errorBanner = error.message ?: "Recipient activation could not be completed.",
                    )
                }
            }
        }
        trackLocalMutation(mutation)
    }

    fun completeActivationReveal() {
        _uiState.update {
            it.copy(
                activationRevealPending = false,
                authorizationRevealCode = null,
            )
        }
    }

    fun resetUnrecoverableLocalVault() {
        val current = _uiState.value
        if (
            current.isBusy ||
            (current.screenState !is RecipientScreenState.LocalRecoveryRequired &&
                current.screenState !is RecipientScreenState.LocalGrantDataUnavailable)
        ) return
        val recoveryReason = when (current.screenState) {
            is RecipientScreenState.LocalRecoveryRequired -> LocalRecoveryPendingReason.KEY_UNAVAILABLE
            is RecipientScreenState.LocalGrantDataUnavailable -> LocalRecoveryPendingReason.DATA_UNAVAILABLE
            else -> return
        }
        _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
        viewModelScope.launch {
            try {
                // Stop and join every operation that can still read/write local grant
                // state before deleting the encrypted records or either Keystore alias.
                val pendingJobs = (
                    activeFetchJobs.values.toList() +
                        listOfNotNull(
                            preparationWaitJob,
                            preparationRetryJob,
                            notificationRefreshJob,
                            notificationMutationJob,
                            activeChatOperation,
                        ) + activeLocalMutationJobs.toList()
                    ).distinct()
                pendingJobs.forEach { it.cancel() }
                cancelPageFetches()
                preparationWaitJob = null
                preparationRetryJob = null
                notificationRefreshJob = null
                notificationMutationJob = null
                activeChatOperation = null
                activeLocalMutationJobs.toList().forEach { it.cancel() }
                clearChatState()
                repository.clearRecipientTokens()
                pendingJobs.joinAll()
                activeLocalMutationJobs.clear()
                purgeMemoryPageCache()
                // A cancelled renewal may have been unwinding after it populated a
                // RAM token. Clear a second time after all children have completed.
                repository.clearRecipientTokens()
                repository.resetUnrecoverableLocalRecipientVault(recoveryReason)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isPreparingDocument = false,
                        preparingBinding = null,
                        preparationError = null,
                        activationCodeInput = "",
                        activationRevealPending = false,
                        authorizationRevealCode = null,
                        viewer = ViewerState(),
                        notifications = emptyList(),
                        notificationBindingKey = null,
                        isNotificationsBusy = false,
                        notificationsError = null,
                        screenState = RecipientScreenState.NeedsActivation,
                        errorBanner = null,
                        statusBanner = "Local vault data reset. Ask the Owner to revoke old device grants and issue fresh activation codes.",
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = error.message ?: "The local vault could not be reset. No new activation should be attempted yet.",
                    )
                }
            }
        }
    }

    fun renewTokenManually(binding: PersistedDeviceBinding) {
        if (_uiState.value.isBusy) return
        val mutation = viewModelScope.launch(start = CoroutineStart.LAZY) {
            _uiState.update { it.copy(isBusy = true, errorBanner = null, statusBanner = null) }
            try {
                when (val res = repository.renewAccessToken(binding)) {
                    is VaultResult.Failure -> {
                        if (res.code == "LOCAL_BINDING_SAVE_FAILED") {
                            clearTokenFromGrantSnapshot(binding.deviceId)
                        }
                        handleVaultFailure(binding, res)
                    }
                    is VaultResult.Success -> {
                        val bindings = try {
                            repository.loadBindings()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            if (handleLocalStorageException(error)) return@launch

                            // The repository returns Success only after the renewed
                            // binding has been persisted. A later list reload failure
                            // must not be reported as a failed renewal or clear the
                            // newly issued in-memory token.
                            val reloadMessage =
                                "Access was renewed and the encrypted grant was saved, but this device could not refresh the local grant list. Reopen the vault before continuing."
                            _uiState.update { state ->
                                val current = state.screenState as? RecipientScreenState.BoundVault
                                val items = current?.grants?.bindings.orEmpty()
                                val index = items.indexOfFirst { sameBindingIdentity(it, binding) }
                                if (current == null || index < 0) {
                                    state.copy(
                                        isBusy = false,
                                        statusBanner = reloadMessage,
                                    )
                                } else {
                                    val updatedItems = items.toMutableList().also {
                                        it[index] = res.data
                                    }
                                    state.copy(
                                        isBusy = false,
                                        statusBanner = reloadMessage,
                                        screenState = screenStateFor(
                                            updatedItems,
                                            current.grants.accessIssues - res.data.deviceId,
                                        ),
                                    )
                                }
                            }
                            return@launch
                        }
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                statusBanner = "Access token renewed for ${res.data.documentTitle} using Keystore proof.",
                                screenState = screenStateFor(bindings, currentAccessIssues() - res.data.deviceId),
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (handleLocalStorageException(error)) return@launch
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = error.message ?: "Saved device access could not be renewed. Check local storage and retry.",
                    )
                }
            }
        }
        trackLocalMutation(mutation)
    }

    private fun isVaultBoundaryFailure(code: String): Boolean = code in setOf(
        "DEVICE_POLICY_BANNED",
        "GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED",
        "DEVICE_REVOKED",
        "DOCUMENT_GRANT_BANNED",
        "DOCUMENT_DISABLED",
        "PREPARATION_GRANT_INACTIVE",
        "LOCAL_BINDING_SAVE_FAILED",
        "LOCAL_METADATA_SAVE_FAILED",
        "LOCAL_BINDING_DATA_UNAVAILABLE",
        "LOCAL_BINDING_RECORD_REMOVED",
        "LOCAL_BINDING_KEY_UNAVAILABLE",
        "LOCAL_DEVICE_KEY_UNAVAILABLE",
    )

    private fun enterLocalRecoveryRequired(message: String) {
        repository.clearRecipientTokens()
        cancelPageFetches()
        preparationWaitJob?.cancel()
        preparationRetryJob?.cancel()
        notificationRefreshJob?.cancel()
        notificationMutationJob?.cancel()
        activeChatOperation?.cancel()
        activeLocalMutationJobs.toList().forEach { it.cancel() }
        purgeMemoryPageCache()
        _uiState.update { current ->
            // An installation-wide server ban is the higher-priority security
            // boundary. A late local-key failure must not replace its screen.
            if (current.screenState is RecipientScreenState.GlobalDeviceBanned) {
                current
            } else {
                current.copy(
                    isBusy = false,
                    isPreparingDocument = false,
                    preparingBinding = null,
                    preparationError = null,
                    activationCodeInput = "",
                    activationRevealPending = false,
                    authorizationRevealCode = null,
                    viewer = ViewerState(),
                    chatBindingDeviceId = null,
                    chatTimeline = null,
                    chatNeedsRefresh = false,
                    isChatBusy = false,
                    chatError = null,
                    chatStatus = null,
                    notifications = emptyList(),
                    notificationBindingKey = null,
                    isNotificationsBusy = false,
                    notificationsError = null,
                    screenState = RecipientScreenState.LocalRecoveryRequired(message),
                    errorBanner = null,
                    statusBanner = null,
                )
            }
        }
    }

    private fun enterLocalDataRecoveryRequired(message: String) {
        repository.clearRecipientTokens()
        cancelPageFetches()
        preparationWaitJob?.cancel()
        preparationRetryJob?.cancel()
        notificationRefreshJob?.cancel()
        notificationMutationJob?.cancel()
        activeChatOperation?.cancel()
        activeLocalMutationJobs.toList().forEach { it.cancel() }
        purgeMemoryPageCache()
        _uiState.update { current ->
            if (current.screenState is RecipientScreenState.GlobalDeviceBanned) {
                current
            } else {
                current.copy(
                    isBusy = false,
                    isPreparingDocument = false,
                    preparingBinding = null,
                    preparationError = null,
                    activationCodeInput = "",
                    activationRevealPending = false,
                    authorizationRevealCode = null,
                    viewer = ViewerState(),
                    chatBindingDeviceId = null,
                    chatTimeline = null,
                    chatNeedsRefresh = false,
                    isChatBusy = false,
                    chatError = null,
                    chatStatus = null,
                    notifications = emptyList(),
                    notificationBindingKey = null,
                    isNotificationsBusy = false,
                    notificationsError = null,
                    screenState = RecipientScreenState.LocalGrantDataUnavailable(message),
                    errorBanner = null,
                    statusBanner = null,
                )
            }
        }
    }

    private fun handleLocalStorageException(error: Exception): Boolean = when (error) {
        is LocalBindingKeyUnavailableException -> {
            enterLocalRecoveryRequired(
                error.message ?: "The local encrypted vault key is unavailable.",
            )
            true
        }
        is LocalBindingDataUnavailableException -> {
            enterLocalDataRecoveryRequired(
                error.message ?: "The saved encrypted Recipient grant data cannot be verified.",
            )
            true
        }
        else -> false
    }

    fun openProtectedDocument(binding: PersistedDeviceBinding) {
        if (_uiState.value.isBusy) return
        preparationWaitJob?.cancel()
        cancelPageFetches()
        purgeMemoryPageCache()
        val job = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    isPreparingDocument = true,
                    preparationPercent = 0,
                    preparationPreparedPages = 0,
                    preparationTotalPages = binding.pageCount,
                    preparingBinding = binding,
                    preparationError = null,
                    errorBanner = null,
                    statusBanner = null,
                )
            }
            try {
                when (val meta = repository.refreshDocumentMeta(binding)) {
                    is VaultResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                isPreparingDocument = false,
                                preparingBinding = null,
                                preparationError = null,
                            )
                        }
                        handleVaultFailure(binding, meta)
                    }
                    is VaultResult.Success -> {
                        val updatedBinding = meta.data
                        var ready = false
                        while (!ready) {
                            when (val prep = repository.getDocumentPreparationStatus(updatedBinding)) {
                                is VaultResult.Failure -> {
                                    _uiState.update {
                                        it.copy(
                                            isBusy = false,
                                            isPreparingDocument = false,
                                            preparationError = prep.message,
                                            errorBanner = null,
                                        )
                                    }
                                    if (isVaultBoundaryFailure(prep.code)) {
                                        handleVaultFailure(updatedBinding, prep)
                                    }
                                    return@launch
                                }
                                is VaultResult.Success -> {
                                    val progress = prep.data
                                    _uiState.update {
                                        it.copy(
                                            preparationPercent = progress.progressPercent.coerceIn(0, 100),
                                            preparationPreparedPages = progress.preparedPages,
                                            preparationTotalPages = progress.totalPages,
                                            preparationError = progress.lastError,
                                        )
                                    }
                                    when (progress.status) {
                                        "ready" -> ready = progress.preparedPages >= progress.totalPages
                                        "failed" -> {
                                            _uiState.update {
                                                it.copy(
                                                    isBusy = false,
                                                    isPreparingDocument = false,
                                                    preparationError = progress.lastError
                                                        ?: "The vault server could not prepare this document.",
                                                )
                                            }
                                            return@launch
                                        }
                                        "cancelled" -> {
                                            _uiState.update {
                                                it.copy(
                                                    isBusy = false,
                                                    isPreparingDocument = false,
                                                    preparationError = progress.lastError
                                                        ?: "Document preparation was stopped because access changed.",
                                                )
                                            }
                                            return@launch
                                        }
                                    }
                                    if (!ready) delay(1_400L)
                                }
                            }
                        }

                        val bindings = try {
                            repository.loadBindings()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            if (handleLocalStorageException(error)) return@launch

                            // Metadata refresh succeeded only after its encrypted local
                            // grant update. Preparation is also server-confirmed ready;
                            // a transient list read failure must not be described as a
                            // failed PDF preparation.
                            val current = _uiState.value.screenState as? RecipientScreenState.BoundVault
                            val items = current?.grants?.bindings.orEmpty()
                            val index = items.indexOfFirst { sameBindingIdentity(it, updatedBinding) }
                            if (current == null || index < 0) {
                                _uiState.update {
                                    it.copy(
                                        isBusy = false,
                                        isPreparingDocument = false,
                                        preparingBinding = null,
                                        preparationError = "The server prepared the protected pages, but the local grant list could not be refreshed. Reopen the vault before opening this document.",
                                    )
                                }
                                return@launch
                            }
                            val updatedItems = items.toMutableList().also {
                                it[index] = updatedBinding
                            }
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    isPreparingDocument = false,
                                    preparingBinding = null,
                                    preparationPercent = 100,
                                    preparationPreparedPages = updatedBinding.pageCount,
                                    preparationTotalPages = updatedBinding.pageCount,
                                    preparationError = null,
                                    isAddingDocument = false,
                                    statusBanner = "Protected pages are ready and the encrypted grant was saved. The local grant list could not be refreshed.",
                                    screenState = screenStateFor(
                                        updatedItems,
                                        current.grants.accessIssues - updatedBinding.deviceId,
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
                            requestViewerPage(1)
                            return@launch
                        }
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                isPreparingDocument = false,
                                preparingBinding = null,
                                preparationPercent = 100,
                                preparationPreparedPages = updatedBinding.pageCount,
                                preparationTotalPages = updatedBinding.pageCount,
                                preparationError = null,
                                isAddingDocument = false,
                                screenState = screenStateFor(bindings, currentAccessIssues() - updatedBinding.deviceId),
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
                        requestViewerPage(1)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (handleLocalStorageException(error)) return@launch
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isPreparingDocument = false,
                        preparationError = error.message
                            ?: "Protected pages could not be prepared. Check the connection and retry.",
                    )
                }
            }
        }
        preparationWaitJob = job
        job.invokeOnCompletion {
            if (preparationWaitJob === job) preparationWaitJob = null
        }
    }

    fun cancelPreparationWait() {
        preparationWaitJob?.cancel()
        preparationWaitJob = null
        preparationRetryJob?.cancel()
        preparationRetryJob = null
        _uiState.update {
            it.copy(
                isBusy = false,
                isPreparingDocument = false,
                statusBanner = "Page preparation continues on the vault server. Return to this document later.",
            )
        }
    }

    fun retryProtectedDocumentPreparation(binding: PersistedDeviceBinding) {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                isBusy = true,
                isPreparingDocument = true,
                preparationError = null,
            )
        }
        val retryJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                when (val result = repository.retryDocumentPreparation(binding)) {
                    is VaultResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                isPreparingDocument = false,
                                preparationError = result.message,
                            )
                        }
                        if (isVaultBoundaryFailure(result.code)) {
                            handleVaultFailure(binding, result)
                        }
                    }
                    is VaultResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                isPreparingDocument = true,
                                preparationError = null,
                                preparationPercent = result.data.progressPercent,
                                preparationPreparedPages = result.data.preparedPages,
                                preparationTotalPages = result.data.totalPages,
                            )
                        }
                        openProtectedDocument(binding)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isPreparingDocument = false,
                        preparationError = error.message ?: "PDF preparation could not be retried.",
                    )
                }
            }
        }
        preparationRetryJob = retryJob
        retryJob.invokeOnCompletion {
            if (preparationRetryJob === retryJob) preparationRetryJob = null
        }
        retryJob.start()
    }

    fun markViewerPageVisible(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        if (!viewer.isOpen || viewer.isPrivacyVeilActive || pageNumber !in 1..viewer.totalPages) return
        _uiState.update {
            it.copy(
                viewer = it.viewer.copy(
                    currentPage = pageNumber,
                    currentBitmap = it.viewer.pageBitmaps[pageNumber],
                    isLoadingPage = pageNumber in it.viewer.loadingPages,
                    pageError = it.viewer.pageErrors[pageNumber],
                ),
            )
        }
        // Keep a small rolling window ahead of the visible page so the
        // continuous reader does not wait for each page to enter the viewport.
        requestViewerPage(pageNumber + 1)
        requestViewerPage(pageNumber + 2)
    }

    private fun requestViewerPage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        val binding = viewer.documentBinding ?: return
        if (!viewer.isOpen || viewer.isPrivacyVeilActive || pageNumber !in 1..viewer.totalPages) return

        val cacheKey = "${binding.serverUrl}:${binding.documentId}" to pageNumber
        val cached = memoryPageCache[cacheKey]
        if (cached != null && !cached.isRecycled) {
            _uiState.update { state ->
                state.copy(
                    viewer = state.viewer.copy(
                        pageBitmaps = state.viewer.pageBitmaps + (pageNumber to cached),
                        currentBitmap = if (state.viewer.currentPage == pageNumber) cached else state.viewer.currentBitmap,
                        isLoadingPage = if (state.viewer.currentPage == pageNumber) false else state.viewer.isLoadingPage,
                        pageError = if (state.viewer.currentPage == pageNumber) null else state.viewer.pageError,
                        loadingPages = state.viewer.loadingPages - pageNumber,
                        pageErrors = state.viewer.pageErrors - pageNumber,
                    ),
                )
            }
            return
        }
        if (activeFetchJobs.containsKey(cacheKey)) return

        val job = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    viewer = state.viewer.copy(
                        loadingPages = state.viewer.loadingPages + pageNumber,
                        isLoadingPage = if (state.viewer.currentPage == pageNumber) true else state.viewer.isLoadingPage,
                        pageErrors = state.viewer.pageErrors - pageNumber,
                        pageError = if (state.viewer.currentPage == pageNumber) null else state.viewer.pageError,
                    ),
                )
            }
            val result = try {
                repository.fetchProtectedPageBitmap(binding, pageNumber)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val activeViewer = _uiState.value.viewer
                val activeBinding = activeViewer.documentBinding
                if (
                    !activeViewer.isOpen ||
                    activeViewer.isPrivacyVeilActive ||
                    activeBinding == null ||
                    activeBinding.serverUrl != binding.serverUrl ||
                    activeBinding.deviceId != binding.deviceId ||
                    activeBinding.documentId != binding.documentId
                ) {
                    return@launch
                }
                val message = error.message ?: "This protected page could not be loaded. Check access and local storage, then retry."
                _uiState.update { state ->
                    state.copy(
                        viewer = state.viewer.copy(
                            loadingPages = state.viewer.loadingPages - pageNumber,
                            pageErrors = state.viewer.pageErrors + (pageNumber to message),
                            isLoadingPage = if (state.viewer.currentPage == pageNumber) false else state.viewer.isLoadingPage,
                            pageError = if (state.viewer.currentPage == pageNumber) message else state.viewer.pageError,
                        ),
                    )
                }
                return@launch
            }
            if (result is VaultResult.Failure && result.code == "LOCAL_BINDING_SAVE_FAILED") {
                // Repository has already cleared the RAM token; keep the global grant
                // snapshot in sync even if this page request has since become stale.
                clearTokenFromGrantSnapshot(binding.deviceId)
            }
            val activeViewer = _uiState.value.viewer
            val activeBinding = activeViewer.documentBinding
            if (
                !activeViewer.isOpen ||
                activeViewer.isPrivacyVeilActive ||
                activeBinding == null ||
                activeBinding.serverUrl != binding.serverUrl ||
                activeBinding.deviceId != binding.deviceId ||
                activeBinding.documentId != binding.documentId
            ) {
                if (result is VaultResult.Success && !result.data.isRecycled) result.data.recycle()
                return@launch
            }

            when (result) {
                is VaultResult.Failure -> {
                    if (isVaultBoundaryFailure(result.code)) {
                        _uiState.update { it.copy(viewer = ViewerState(isOpen = false)) }
                        // Other in-flight requests will discard their result after checking the closed viewer.
                        purgeMemoryPageCache()
                        handleVaultFailure(binding, result)
                    } else {
                        _uiState.update { state ->
                            state.copy(
                                viewer = state.viewer.copy(
                                    loadingPages = state.viewer.loadingPages - pageNumber,
                                    pageErrors = state.viewer.pageErrors + (pageNumber to result.message),
                                    isLoadingPage = if (state.viewer.currentPage == pageNumber) false else state.viewer.isLoadingPage,
                                    pageError = if (state.viewer.currentPage == pageNumber) result.message else state.viewer.pageError,
                                ),
                            )
                        }
                    }
                }
                is VaultResult.Success -> {
                    cacheBitmapInMemory(cacheKey, result.data)
                    _uiState.update { state ->
                        val isCurrent = state.viewer.currentPage == pageNumber
                        state.copy(
                            viewer = state.viewer.copy(
                                pageBitmaps = state.viewer.pageBitmaps + (pageNumber to result.data),
                                loadingPages = state.viewer.loadingPages - pageNumber,
                                pageErrors = state.viewer.pageErrors - pageNumber,
                                currentBitmap = if (isCurrent) result.data else state.viewer.currentBitmap,
                                isLoadingPage = if (isCurrent) false else state.viewer.isLoadingPage,
                                pageError = if (isCurrent) null else state.viewer.pageError,
                            ),
                        )
                    }
                }
            }
        }
        activeFetchJobs[cacheKey] = job
        job.invokeOnCompletion {
            if (activeFetchJobs[cacheKey] === job) activeFetchJobs.remove(cacheKey)
        }
    }

    fun retryViewerPage(pageNumber: Int) {
        val viewer = _uiState.value.viewer
        if (viewer.isOpen && pageNumber in 1..viewer.totalPages) requestViewerPage(pageNumber)
    }

    private fun cacheBitmapInMemory(cacheKey: Pair<String, Int>, bitmap: Bitmap) {
        memoryPageCache[cacheKey] = bitmap
        while (memoryPageCache.size > MAX_RAM_CACHED_PAGES) {
            val eldestKey = memoryPageCache.entries.firstOrNull()?.key ?: break
            if (eldestKey == cacheKey) break
            val removed = memoryPageCache.remove(eldestKey)
            val evictedPage = eldestKey.second
            if (removed != null) {
                _uiState.update { state ->
                    state.copy(
                        viewer = state.viewer.copy(
                            pageBitmaps = state.viewer.pageBitmaps - evictedPage,
                            currentBitmap = if (state.viewer.currentPage == evictedPage) null else state.viewer.currentBitmap,
                        ),
                    )
                }
                if (removed != _uiState.value.viewer.currentBitmap && !removed.isRecycled) removed.recycle()
            }
        }
    }

    private fun cancelPageFetches() {
        activeFetchJobs.values.toList().forEach { it.cancel() }
        activeFetchJobs.clear()
    }

    fun onViewerPausedOrBackgrounded() {
        if (!_uiState.value.viewer.isOpen) return
        cancelPageFetches()
        _uiState.update {
            it.copy(
                viewer = it.viewer.copy(
                    isPrivacyVeilActive = true,
                    currentBitmap = null,
                    pageBitmaps = emptyMap(),
                    loadingPages = emptySet(),
                    pageErrors = emptyMap(),
                    isLoadingPage = false,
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
        if (state.viewer.documentBinding == null) return
        if (state.viewer.pageBitmaps[state.viewer.currentPage] == null) {
            requestViewerPage(state.viewer.currentPage)
        }
    }

    fun closeProtectedViewer() {
        cancelPageFetches()
        _uiState.update {
            it.copy(viewer = ViewerState(isOpen = false))
        }
        purgeMemoryPageCache()
    }

    fun unlinkDevice(binding: PersistedDeviceBinding) {
        if (_uiState.value.isBusy) return
        val shouldCloseViewer = _uiState.value.viewer.documentBinding?.deviceId == binding.deviceId
        if (shouldCloseViewer) closeProtectedViewer()
        _uiState.update {
            it.copy(
                isBusy = true,
                errorBanner = null,
                statusBanner = null,
            )
        }
        val mutation = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                repository.unlinkBinding(binding)
                val bindings = try {
                    repository.loadBindings()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    if (handleLocalStorageException(error)) return@launch

                    // unlinkBinding has already removed the persisted record. Use the
                    // last verified complete grant snapshot as a conservative UI
                    // fallback; never re-add the removed grant from an old response.
                    val reloadMessage =
                        "Removed from this app. Server-side authorization is unchanged. The local grant list could not be refreshed; reopen the vault to reload it."
                    _uiState.update { state ->
                        val current = state.screenState as? RecipientScreenState.BoundVault
                        if (current == null) {
                            state.copy(isBusy = false, statusBanner = reloadMessage)
                        } else {
                            val remaining = current.grants.bindings.filterNot {
                                sameBindingIdentity(it, binding)
                            }
                            val chatWasRemoved = state.chatBindingDeviceId == binding.deviceId
                            state.copy(
                                isBusy = false,
                                statusBanner = reloadMessage,
                                screenState = screenStateFor(
                                    remaining,
                                    current.grants.accessIssues - binding.deviceId,
                                ),
                                viewer = if (state.viewer.documentBinding?.let {
                                    sameBindingIdentity(it, binding)
                                } == true) ViewerState() else state.viewer,
                                chatBindingDeviceId = if (chatWasRemoved) null else state.chatBindingDeviceId,
                                chatTimeline = if (chatWasRemoved) null else state.chatTimeline,
                            chatNeedsRefresh = if (chatWasRemoved) false else state.chatNeedsRefresh,
                                isChatBusy = if (chatWasRemoved) false else state.isChatBusy,
                                chatError = if (chatWasRemoved) null else state.chatError,
                                chatStatus = if (chatWasRemoved) null else state.chatStatus,
                                notifications = state.notifications.filterNot { it.deviceId == binding.deviceId },
                                notificationBindingKey = notificationBindingSetKey(remaining),
                                isNotificationsBusy = false,
                                isAddingDocument = false,
                            )
                        }
                    }
                    return@launch
                }
                _uiState.update { state ->
                    val chatWasRemoved = state.chatBindingDeviceId == binding.deviceId
                    state.copy(
                        isBusy = false,
                        errorBanner = null,
                        statusBanner = "Removed from this app. The owner’s server-side authorization is unchanged; ask the owner to revoke it if access should end.",
                        screenState = screenStateFor(bindings, currentAccessIssues() - binding.deviceId),
                        chatBindingDeviceId = if (chatWasRemoved) null else state.chatBindingDeviceId,
                        chatTimeline = if (chatWasRemoved) null else state.chatTimeline,
                            chatNeedsRefresh = if (chatWasRemoved) false else state.chatNeedsRefresh,
                        isChatBusy = if (chatWasRemoved) false else state.isChatBusy,
                        chatError = if (chatWasRemoved) null else state.chatError,
                        chatStatus = if (chatWasRemoved) null else state.chatStatus,
                        notifications = state.notifications.filterNot { it.deviceId == binding.deviceId },
                        notificationBindingKey = notificationBindingSetKey(bindings),
                        isNotificationsBusy = false,
                        notificationsError = null,
                        isAddingDocument = false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (handleLocalStorageException(error)) return@launch
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorBanner = "This device binding could not be removed from local storage. Try again.",
                    )
                }
            }
        }
        trackLocalMutation(mutation)
    }


    fun refreshNotifications(bindings: List<PersistedDeviceBinding>) {
        val uniqueBindings = bindings.distinctBy { it.deviceId }
        if (uniqueBindings.isEmpty()) {
            _uiState.update {
                it.copy(
                    isNotificationsBusy = false,
                    notificationBindingKey = null,
                    notifications = emptyList(),
                    notificationsError = null,
                )
            }
            notificationRefreshJob?.cancel()
            notificationRefreshJob = null
            notificationMutationJob?.cancel()
            notificationMutationJob = null
            return
        }
        val bindingKey = notificationBindingSetKey(uniqueBindings)
        val current = _uiState.value
        if (current.isNotificationsBusy && current.notificationBindingKey == bindingKey) return

        // Publish the new key before cancelling the old job. Its completion guard
        // then rejects any response that arrives during the cancellation handoff.
        _uiState.update {
            it.copy(
                isNotificationsBusy = true,
                notificationsError = null,
                notificationBindingKey = bindingKey,
                notifications = if (it.notificationBindingKey == bindingKey) it.notifications else emptyList(),
            )
        }
        if (current.notificationBindingKey != bindingKey) {
            notificationMutationJob?.cancel()
            notificationMutationJob = null
        }
        notificationRefreshJob?.cancel()
        val refreshJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val results = uniqueBindings.map { binding ->
                    binding to repository.recipientNotifications(binding)
                }
                // A cancelled refresh may finish during a binding-switch handoff.
                // Reject stale results before they can mutate the active Recipient state.
                if (_uiState.value.notificationBindingKey != bindingKey) return@launch
                results.forEach { (binding, result) ->
                    if (_uiState.value.notificationBindingKey != bindingKey) return@launch
                    if (result is VaultResult.Failure && isVaultBoundaryFailure(result.code)) {
                        handleVaultFailure(binding, result)
                        val screen = _uiState.value.screenState
                        if (screen is RecipientScreenState.LocalRecoveryRequired ||
                            screen is RecipientScreenState.LocalGrantDataUnavailable ||
                            screen is RecipientScreenState.GlobalDeviceBanned
                        ) return@launch
                    }
                }
                val available = results.flatMap { (_, result) ->
                    (result as? VaultResult.Success)?.data.orEmpty()
                }.distinctBy { it.id }.sortedByDescending { it.createdAt }
                val failures = results.mapNotNull { (_, result) ->
                    (result as? VaultResult.Failure)?.message
                }.distinct()
                _uiState.update {
                    if (it.notificationBindingKey != bindingKey) {
                        it
                    } else {
                        it.copy(
                            isNotificationsBusy = false,
                            notifications = available,
                            notificationsError = failures.takeIf { errors -> errors.isNotEmpty() }
                                ?.joinToString(" "),
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    if (it.notificationBindingKey != bindingKey) {
                        it
                    } else {
                        it.copy(
                            isNotificationsBusy = false,
                            notificationsError = error.message ?: "Recipient notifications could not be loaded.",
                        )
                    }
                }
            }
        }
        notificationRefreshJob = refreshJob
        refreshJob.invokeOnCompletion {
            if (notificationRefreshJob === refreshJob) notificationRefreshJob = null
        }
        refreshJob.start()
    }
    fun markNotificationRead(bindings: List<PersistedDeviceBinding>, notification: VaultNotificationDto) {
        val uniqueBindings = bindings.distinctBy { it.deviceId }
        val binding = uniqueBindings.firstOrNull { it.deviceId == notification.deviceId } ?: return
        val bindingKey = notificationBindingSetKey(uniqueBindings)
        val current = _uiState.value
        if (current.notificationBindingKey != bindingKey || current.isNotificationsBusy) return
        _uiState.update { it.copy(isNotificationsBusy = true, notificationsError = null) }
        val mutationJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                when (val result = repository.recipientMarkNotificationRead(binding, notification.id)) {
                    is VaultResult.Failure -> {
                        if (isVaultBoundaryFailure(result.code)) handleVaultFailure(binding, result)
                        _uiState.update { state ->
                            if (state.notificationBindingKey != bindingKey) {
                                state
                            } else {
                                state.copy(isNotificationsBusy = false, notificationsError = result.message)
                            }
                        }
                    }
                    is VaultResult.Success -> _uiState.update { state ->
                        if (state.notificationBindingKey != bindingKey) {
                            state
                        } else {
                            state.copy(
                                isNotificationsBusy = false,
                                notifications = state.notifications.map {
                                    if (it.id == notification.id) it.copy(isRead = true) else it
                                },
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    if (state.notificationBindingKey != bindingKey) {
                        state
                    } else {
                        state.copy(
                            isNotificationsBusy = false,
                            notificationsError = error.message ?: "The notification could not be marked as read.",
                        )
                    }
                }
            }
        }
        notificationMutationJob = mutationJob
        mutationJob.invokeOnCompletion {
            if (notificationMutationJob === mutationJob) notificationMutationJob = null
        }
        mutationJob.start()
    }
    fun loadChatTimeline(binding: PersistedDeviceBinding) {
        val current = _uiState.value
        if (current.isChatBusy) return
        launchChatOperation {
            try {
            _uiState.update {
                it.copy(
                    isChatBusy = true,
                    chatBindingDeviceId = binding.deviceId,
                    chatTimeline = null,
                    chatNeedsRefresh = false,
                    chatError = null,
                    chatStatus = null,
                )
            }
            when (val result = repository.recipientChatTimeline(binding)) {
                is VaultResult.Failure -> {
                    if (isVaultBoundaryFailure(result.code)) handleVaultFailure(binding, result)
                    _uiState.update { state ->
                        if (state.chatBindingDeviceId != binding.deviceId) state
                        else state.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                    }
                }
                is VaultResult.Success -> _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) state
                    else state.copy(isChatBusy = false, chatTimeline = result.data, chatNeedsRefresh = false)
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) state
                    else state.copy(
                        isChatBusy = false,
                        chatNeedsRefresh = true,
                        chatError = error.message ?: "The Recipient conversation could not be loaded.",
                    )
                }
            }
        }
    }

    fun startChatRequest(binding: PersistedDeviceBinding, initialMessage: String) {
        if (_uiState.value.isChatBusy || _uiState.value.chatNeedsRefresh) return
        if (initialMessage.isBlank()) {
            _uiState.update { it.copy(chatError = "Write a short opening message first.") }
            return
        }
        launchChatOperation {
            var serverMutationSucceeded = false
            try {
                _uiState.update { state ->
                    state.copy(
                        isChatBusy = true,
                        chatBindingDeviceId = binding.deviceId,
                        chatTimeline = if (state.chatBindingDeviceId == binding.deviceId) {
                            state.chatTimeline
                        } else {
                            null
                        },
                        chatNeedsRefresh = false,
                        chatError = null,
                        chatStatus = null,
                    )
                }
                when (val result = repository.recipientCreateChatRequest(binding, initialMessage)) {
                is VaultResult.Failure -> {
                    if (isVaultBoundaryFailure(result.code)) handleVaultFailure(binding, result)
                    _uiState.update { state ->
                        if (state.chatBindingDeviceId != binding.deviceId) state
                        else state.copy(
                            isChatBusy = false,
                            chatNeedsRefresh = result.code in setOf("CHAT_REQUEST_PENDING", "CHAT_CONVERSATION_CLOSED", "CHAT_BLOCKED_BY_OWNER", "CHAT_BLOCKED_BY_RECIPIENT"),
                            chatError = result.message,
                        )
                    }
                }
                is VaultResult.Success -> {
                    serverMutationSucceeded = true
                    _uiState.update { current ->
                        if (current.chatBindingDeviceId != binding.deviceId) {
                            current
                        } else {
                            val existingTimeline = current.chatTimeline
                            val optimisticTimeline = existingTimeline?.copy(
                                requestStatus = result.data.status,
                                requests = listOf(result.data) + existingTimeline.requests.filterNot { it.id == result.data.id },
                            )
                            current.copy(
                                chatTimeline = optimisticTimeline ?: current.chatTimeline,
                                chatStatus = "Request submitted. Refreshing its status…",
                            )
                        }
                    }
                    when (val timeline = repository.recipientChatTimeline(binding)) {
                        is VaultResult.Failure -> {
                            if (isVaultBoundaryFailure(timeline.code)) handleVaultFailure(binding, timeline)
                            _uiState.update { state ->
                                if (state.chatBindingDeviceId != binding.deviceId) state
                                else state.copy(
                                    isChatBusy = false,
                                    chatNeedsRefresh = true,
                                    chatError = timeline.message,
                                    chatStatus = "Request submitted. Refresh to view its status.",
                                )
                            }
                        }
                        is VaultResult.Success -> _uiState.update { state ->
                            if (state.chatBindingDeviceId != binding.deviceId) state
                            else state.copy(
                                isChatBusy = false,
                                chatTimeline = timeline.data,
                                chatNeedsRefresh = false,
                                chatStatus = "Chat request sent to the Owner.",
                                chatError = null,
                            )
                        }
                    }
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) {
                        state
                    } else {
                        state.copy(
                            isChatBusy = false,
                            chatNeedsRefresh = true,
                            chatError = if (serverMutationSucceeded) {
                                "The chat request was submitted, but its status could not be refreshed: ${error.message ?: "Refresh failed."}"
                            } else {
                                error.message ?: "The chat request outcome could not be confirmed. Refresh before trying again."
                            },
                            chatStatus = if (serverMutationSucceeded) {
                                "Request submitted. Refresh its status before trying again."
                            } else {
                                state.chatStatus
                            },
                        )
                    }
                }
            }
        }
    }

    fun sendChatMessage(binding: PersistedDeviceBinding, body: String) {
        if (_uiState.value.isChatBusy || _uiState.value.chatNeedsRefresh || body.isBlank()) return
        if (_uiState.value.chatBindingDeviceId != binding.deviceId) return
        launchChatOperation {
            try {
            _uiState.update { state ->
                if (state.chatBindingDeviceId != binding.deviceId) state
                else state.copy(isChatBusy = true, chatError = null, chatStatus = null)
            }
            when (val result = repository.recipientSendChatMessage(binding, body)) {
                is VaultResult.Failure -> {
                    if (isVaultBoundaryFailure(result.code)) handleVaultFailure(binding, result)
                    _uiState.update { state ->
                        if (state.chatBindingDeviceId != binding.deviceId) state
                        else state.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                    }
                }
                is VaultResult.Success -> _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) {
                        state
                    } else {
                        val timeline = state.chatTimeline
                        state.copy(
                            isChatBusy = false,
                            chatTimeline = timeline?.copy(messages = timeline.messages + result.data),
                            chatStatus = "Message sent.",
                        )
                    }
                }
            }
        
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) state
                    else state.copy(
                        isChatBusy = false,
                        chatNeedsRefresh = true,
                        chatError = "The message outcome could not be confirmed: ${error.message ?: "Refresh failed."}",
                    )
                }
            }
        }
    }

    fun reportChatMessage(
        binding: PersistedDeviceBinding,
        messageId: String?,
        category: String = "other",
        details: String = "",
    ) {
        if (_uiState.value.isChatBusy || _uiState.value.chatNeedsRefresh || _uiState.value.chatBindingDeviceId != binding.deviceId) return
        launchChatOperation {
            try {
                _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) state
                    else state.copy(isChatBusy = true, chatError = null, chatStatus = null)
                }
                when (val result = repository.recipientReportChat(binding, messageId, category, details)) {
                    is VaultResult.Failure -> {
                        if (isVaultBoundaryFailure(result.code)) handleVaultFailure(binding, result)
                        _uiState.update { state ->
                            if (state.chatBindingDeviceId != binding.deviceId) state
                            else state.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                        }
                    }
                    is VaultResult.Success<*> -> _uiState.update { state ->
                        if (state.chatBindingDeviceId != binding.deviceId) state
                        else state.copy(isChatBusy = false, chatStatus = "Report submitted privately to the Owner for review.")
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) state
                    else state.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = "The report outcome could not be confirmed: ${error.message ?: "Refresh failed."}")
                }
            }
        }
    }

    fun manageChatConversation(binding: PersistedDeviceBinding, action: String) {
        if (_uiState.value.isChatBusy || _uiState.value.chatNeedsRefresh || action !in setOf("close", "reopen", "block", "unblock")) return
        if (_uiState.value.chatBindingDeviceId != binding.deviceId) return
        launchChatOperation {
            try {
                _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) state
                    else state.copy(isChatBusy = true, chatError = null, chatStatus = null)
                }
                when (val result = repository.recipientChatLifecycle(binding, action)) {
                    is VaultResult.Failure -> {
                        if (isVaultBoundaryFailure(result.code)) handleVaultFailure(binding, result)
                        _uiState.update { state ->
                            if (state.chatBindingDeviceId != binding.deviceId) state
                            else state.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = result.message)
                        }
                    }
                    is VaultResult.Success<*> -> when (val timeline = repository.recipientChatTimeline(binding)) {
                        is VaultResult.Failure -> {
                            if (isVaultBoundaryFailure(timeline.code)) handleVaultFailure(binding, timeline)
                            _uiState.update { state ->
                                if (state.chatBindingDeviceId != binding.deviceId) state
                                else state.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = timeline.message, chatStatus = "Conversation action completed. Refresh to confirm its current state.")
                            }
                        }
                        is VaultResult.Success -> _uiState.update { state ->
                            if (state.chatBindingDeviceId != binding.deviceId) state
                            else state.copy(
                                isChatBusy = false,
                                chatTimeline = timeline.data,
                                chatNeedsRefresh = false,
                                chatStatus = "Conversation action completed: " + action + ".",
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    if (state.chatBindingDeviceId != binding.deviceId) state
                    else state.copy(isChatBusy = false, chatNeedsRefresh = true, chatError = "The conversation action outcome could not be confirmed: ${error.message ?: "Refresh failed."}")
                }
            }
        }
    }

    fun clearChatState() {
        activeChatOperation?.cancel()
        activeChatOperation = null
        _uiState.update {
            it.copy(
                chatBindingDeviceId = null,
                chatTimeline = null,
                chatNeedsRefresh = false,
                isChatBusy = false,
                chatError = null,
                chatStatus = null,
            )
        }
    }

    private fun sameBindingIdentity(
        first: PersistedDeviceBinding,
        second: PersistedDeviceBinding,
    ): Boolean =
        first.serverUrl == second.serverUrl &&
            first.deviceId == second.deviceId &&
            first.documentId == second.documentId &&
            first.keyAlias == second.keyAlias &&
            first.keyFingerprint == second.keyFingerprint

    private fun currentAccessIssues(): Map<String, String> =
        (_uiState.value.screenState as? RecipientScreenState.BoundVault)?.grants?.accessIssues.orEmpty()

    private fun notificationBindingSetKey(bindings: List<PersistedDeviceBinding>): String =
        bindings.map {
            "${it.serverUrl}|${it.deviceId}|${it.documentId}|${it.keyFingerprint}"
        }.sorted().joinToString("||")

    private fun clearTokenFromGrantSnapshot(deviceId: String) {
        _uiState.update { state ->
            val bound = state.screenState as? RecipientScreenState.BoundVault
                ?: return@update state
            state.copy(
                screenState = RecipientScreenState.BoundVault(
                    bound.grants.copy(
                        activeTokenDeviceIds = bound.grants.activeTokenDeviceIds - deviceId,
                        tokenExpiresAtEpochSec = bound.grants.tokenExpiresAtEpochSec - deviceId,
                    ),
                ),
            )
        }
    }

    private suspend fun handleVaultFailure(binding: PersistedDeviceBinding, failure: VaultResult.Failure) {
        if (failure.code in setOf("DEVICE_POLICY_BANNED", "GLOBAL_DEVICE_BAN_MARKER_SAVE_FAILED")) {
            // Persist the installation-level restriction before any coroutine or
            // UI cleanup can be interrupted by process death.
            val markerResult = repository.persistGlobalDeviceBan(binding)
            val callerJob = currentCoroutineContext()[kotlinx.coroutines.Job]
            val pendingJobs = (
                activeFetchJobs.values.toList() +
                    listOfNotNull(
                        preparationWaitJob,
                        preparationRetryJob,
                        notificationRefreshJob,
                        notificationMutationJob,
                        activeChatOperation,
                    ) +
                    activeLocalMutationJobs.toList()
                ).distinct().filterNot { it === callerJob }
            pendingJobs.forEach { it.cancel() }
            pendingJobs.joinAll()
            activeLocalMutationJobs.removeAll(pendingJobs.toSet())
            preparationWaitJob = null
            preparationRetryJob = null
            notificationRefreshJob = null
            notificationMutationJob = null
            activeChatOperation = null
            cancelPageFetches()
            purgeMemoryPageCache()
            repository.clearRecipientTokens()

            val markerSaved = markerResult is VaultResult.Success
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isPreparingDocument = false,
                    preparingBinding = null,
                    preparationError = null,
                    viewer = ViewerState(),
                    activationRevealPending = false,
                    authorizationRevealCode = null,
                    chatBindingDeviceId = null,
                    chatTimeline = null,
                    chatNeedsRefresh = false,
                    isChatBusy = false,
                    chatError = null,
                    notifications = emptyList(),
                    notificationBindingKey = null,
                    isNotificationsBusy = false,
                    screenState = RecipientScreenState.GlobalDeviceBanned(
                        failure.message,
                        canAttemptRecovery = markerSaved,
                    ),
                    errorBanner = (markerResult as? VaultResult.Failure)?.message,
                    statusBanner = null,
                )
            }
            return
        }

        if (failure.code == "LOCAL_BINDING_RECORD_REMOVED") {
            repository.clearRecipientToken(binding)
            val before = _uiState.value
            val viewerWasRemoved = before.viewer.documentBinding?.let {
                sameBindingIdentity(it, binding)
            } == true
            val chatWasRemoved = before.chatBindingDeviceId == binding.deviceId
            if (viewerWasRemoved) {
                cancelPageFetches()
                purgeMemoryPageCache()
            }
            if (chatWasRemoved) {
                activeChatOperation?.cancel()
                activeChatOperation = null
            }
            notificationMutationJob?.cancel()
            notificationMutationJob = null
            try {
                val bindings = repository.loadBindings()
                _uiState.update { state ->
                    if (
                        state.screenState is RecipientScreenState.LocalRecoveryRequired ||
                        state.screenState is RecipientScreenState.LocalGrantDataUnavailable ||
                        state.screenState is RecipientScreenState.GlobalDeviceBanned
                    ) {
                        state
                    } else {
                        state.copy(
                            isBusy = false,
                            screenState = screenStateFor(bindings, currentAccessIssues() - binding.deviceId),
                            viewer = if (viewerWasRemoved) ViewerState() else state.viewer,
                            chatBindingDeviceId = if (chatWasRemoved) null else state.chatBindingDeviceId,
                            chatTimeline = if (chatWasRemoved) null else state.chatTimeline,
                            chatNeedsRefresh = if (chatWasRemoved) false else state.chatNeedsRefresh,
                            isChatBusy = if (chatWasRemoved) false else state.isChatBusy,
                            chatError = if (chatWasRemoved) null else state.chatError,
                            chatStatus = if (chatWasRemoved) null else state.chatStatus,
                            notifications = state.notifications.filterNot { it.deviceId == binding.deviceId },
                            notificationBindingKey = notificationBindingSetKey(bindings),
                            isNotificationsBusy = false,
                            notificationsError = null,
                            errorBanner = failure.message,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: LocalBindingKeyUnavailableException) {
                enterLocalRecoveryRequired(error.message ?: "The local vault key is unavailable.")
            } catch (error: LocalBindingDataUnavailableException) {
                enterLocalDataRecoveryRequired(error.message ?: "The local grant data cannot be verified.")
            } catch (error: Exception) {
                // LOCAL_BINDING_RECORD_REMOVED is positive evidence that this exact
                // persisted grant no longer exists. If a follow-up list read fails,
                // remove it from the last verified UI snapshot rather than leaving
                // an apparently usable Reader/chat entry on screen.
                val reloadMessage =
                    "This document binding was removed locally while access was refreshing. Other local grants remain unchanged; the grant list could not be refreshed. Reopen the vault to reload it."
                _uiState.update { state ->
                    if (
                        state.screenState is RecipientScreenState.LocalRecoveryRequired ||
                        state.screenState is RecipientScreenState.LocalGrantDataUnavailable ||
                        state.screenState is RecipientScreenState.GlobalDeviceBanned
                    ) {
                        state.copy(
                            isBusy = false,
                            viewer = if (viewerWasRemoved) ViewerState() else state.viewer,
                        )
                    } else {
                        val current = state.screenState as? RecipientScreenState.BoundVault
                        val remaining = current?.grants?.bindings.orEmpty().filterNot {
                            sameBindingIdentity(it, binding)
                        }
                        state.copy(
                            isBusy = false,
                            screenState = if (current == null) state.screenState else screenStateFor(
                                remaining,
                                current.grants.accessIssues - binding.deviceId,
                            ),
                            viewer = if (viewerWasRemoved) ViewerState() else state.viewer,
                            chatBindingDeviceId = if (chatWasRemoved) null else state.chatBindingDeviceId,
                            chatTimeline = if (chatWasRemoved) null else state.chatTimeline,
                            chatNeedsRefresh = if (chatWasRemoved) false else state.chatNeedsRefresh,
                            isChatBusy = if (chatWasRemoved) false else state.isChatBusy,
                            chatError = if (chatWasRemoved) null else state.chatError,
                            chatStatus = if (chatWasRemoved) null else state.chatStatus,
                            notifications = state.notifications.filterNot { it.deviceId == binding.deviceId },
                            notificationBindingKey = if (current == null) {
                                state.notificationBindingKey
                            } else {
                                notificationBindingSetKey(remaining)
                            },
                            isNotificationsBusy = false,
                            notificationsError = null,
                            statusBanner = reloadMessage,
                        )
                    }
                }
            }
            return
        }

        if (failure.code in setOf("LOCAL_BINDING_SAVE_FAILED", "LOCAL_METADATA_SAVE_FAILED")) {
            val clearToken = failure.code == "LOCAL_BINDING_SAVE_FAILED"
            if (clearToken) repository.clearRecipientToken(binding)
            _uiState.update { state ->
                val bound = state.screenState as? RecipientScreenState.BoundVault
                val nextScreen = bound?.let { current ->
                    RecipientScreenState.BoundVault(
                        current.grants.copy(
                            activeTokenDeviceIds = if (clearToken) {
                                current.grants.activeTokenDeviceIds - binding.deviceId
                            } else {
                                current.grants.activeTokenDeviceIds
                            },
                            tokenExpiresAtEpochSec = if (clearToken) {
                                current.grants.tokenExpiresAtEpochSec - binding.deviceId
                            } else {
                                current.grants.tokenExpiresAtEpochSec
                            },
                        ),
                    )
                } ?: state.screenState
                state.copy(
                    isBusy = false,
                    screenState = nextScreen,
                    errorBanner = failure.message,
                )
            }
            return
        }

        if (failure.code == "LOCAL_BINDING_DATA_UNAVAILABLE") {
            enterLocalDataRecoveryRequired(failure.message)
            return
        }

        if (failure.code in setOf("LOCAL_BINDING_KEY_UNAVAILABLE", "LOCAL_DEVICE_KEY_UNAVAILABLE")) {
            enterLocalRecoveryRequired(failure.message)
            return
        }

        if (failure.code in setOf(
                "DEVICE_REVOKED",
                "DOCUMENT_DISABLED",
                "DOCUMENT_GRANT_BANNED",
                "PREPARATION_GRANT_INACTIVE",
            )
        ) {
            repository.clearRecipientToken(binding)
            val issues = currentAccessIssues() + (binding.deviceId to failure.message)

            // A document-specific restriction clears only this grant's RAM token.
            // Unrelated document grants remain available on the same device.
            _uiState.update { state ->
                val bound = state.screenState as? RecipientScreenState.BoundVault
                val nextScreen = bound?.let { current ->
                    RecipientScreenState.BoundVault(
                        current.grants.copy(
                            activeTokenDeviceIds = current.grants.activeTokenDeviceIds - binding.deviceId,
                            tokenExpiresAtEpochSec = current.grants.tokenExpiresAtEpochSec - binding.deviceId,
                            accessIssues = issues,
                        ),
                    )
                } ?: state.screenState
                state.copy(screenState = nextScreen)
            }

            try {
                val bindings = repository.loadBindings()
                _uiState.update { current ->
                    // A concurrent response can establish an installation-wide
                    // ban or local recovery while this grant-specific list read is
                    // in flight. Never let an older per-document response overwrite it.
                    if (
                        current.screenState is RecipientScreenState.GlobalDeviceBanned ||
                        current.screenState is RecipientScreenState.LocalRecoveryRequired ||
                        current.screenState is RecipientScreenState.LocalGrantDataUnavailable
                    ) {
                        current
                    } else {
                        current.copy(
                            isBusy = false,
                            errorBanner = null,
                            screenState = screenStateFor(bindings, issues),
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (handleLocalStorageException(error)) return
                _uiState.update { current ->
                    if (
                        current.screenState is RecipientScreenState.GlobalDeviceBanned ||
                        current.screenState is RecipientScreenState.LocalRecoveryRequired ||
                        current.screenState is RecipientScreenState.LocalGrantDataUnavailable
                    ) {
                        current
                    } else {
                        current.copy(
                            isBusy = false,
                            errorBanner = "This document grant is blocked or revoked and its RAM token was cleared, but local grant records could not be reloaded. Retry local access.",
                        )
                    }
                }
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
        values.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    override fun onCleared() {
        cancelPageFetches()
        purgeMemoryPageCache()
        super.onCleared()
    }

    companion object {
        private const val MAX_RAM_CACHED_PAGES = 3
    }
}
