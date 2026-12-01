package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessageDto
import com.example.data.ChatPresenceDto
import com.example.data.ChatRequestDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import com.example.security.PersistedDeviceBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OwnerChatTarget(
    val grantId: String,
    val recipientLabel: String,
    val documentTitle: String,
)

data class ChatThreadUiState(
    val requests: List<ChatRequestDto> = emptyList(),
    val messages: List<ChatMessageDto> = emptyList(),
    val reviewQueue: List<ChatMessageDto> = emptyList(),
    val presence: ChatPresenceDto? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
    val status: String? = null,
) {
    val conversationId: String?
        get() = requests.firstOrNull { it.status == "accepted" }?.conversationId
            ?: latestRequest?.conversationId

    val latestRequest: ChatRequestDto?
        get() = requests.maxByOrNull { it.createdAt }

    val hasAcceptedRequest: Boolean
        get() = requests.any { it.status == "accepted" }
}

data class ChatUiState(
    val recipientThreads: Map<String, ChatThreadUiState> = emptyMap(),
    val ownerThreads: Map<String, ChatThreadUiState> = emptyMap(),
    val ownerSessionExpired: Boolean = false,
)

class ChatViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var ownerSessionJob = SupervisorJob(viewModelScope.coroutineContext[Job])

    private fun launchOwner(block: suspend CoroutineScope.() -> Unit) {
        viewModelScope.launch(ownerSessionJob, block = block)
    }

    /** Cancel pending Owner requests and discard cached private Owner messages on logout/session expiry. */
    fun clearOwnerChats() {
        ownerSessionJob.cancel()
        ownerSessionJob = SupervisorJob(viewModelScope.coroutineContext[Job])
        _uiState.update { it.copy(ownerThreads = emptyMap()) }
    }

    fun consumeOwnerSessionExpired() {
        _uiState.update { it.copy(ownerSessionExpired = false) }
    }

    private fun handleOwnerSessionFailure(failure: VaultResult.Failure): Boolean {
        if (failure.code !in OWNER_SESSION_FAILURE_CODES) return false
        ownerSessionJob.cancel()
        ownerSessionJob = SupervisorJob(viewModelScope.coroutineContext[Job])
        _uiState.update { it.copy(ownerThreads = emptyMap(), ownerSessionExpired = true) }
        return true
    }

    fun refreshRecipientChats(bindings: List<PersistedDeviceBinding>, markRead: Boolean = false) {
        if (bindings.isEmpty()) return
        viewModelScope.launch {
            for (binding in bindings) {
                val previous = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
                setRecipientThread(binding.deviceId, previous.copy(isBusy = true, error = null))
                when (val requestsResult = repository.recipientListChatRequests(binding)) {
                    is VaultResult.Failure -> {
                        setRecipientThread(binding.deviceId, previous.copy(isBusy = false, error = requestsResult.message))
                    }
                    is VaultResult.Success -> {
                        val requests = requestsResult.data
                        val accepted = requests.firstOrNull { it.status == "accepted" }
                        var messages = emptyList<ChatMessageDto>()
                        var reviewQueue = emptyList<ChatMessageDto>()
                        var presence: ChatPresenceDto? = null
                        var error: String? = null
                        if (accepted != null) {
                            when (val result = repository.recipientListChatMessages(binding, accepted.conversationId, markRead)) {
                                is VaultResult.Success -> messages = result.data
                                is VaultResult.Failure -> error = result.message
                            }
                            when (val result = repository.recipientListChatReviewQueue(binding, accepted.conversationId, markRead)) {
                                is VaultResult.Success -> reviewQueue = result.data
                                is VaultResult.Failure -> if (error == null) error = result.message
                            }
                            when (val result = repository.recipientChatPresence(binding, accepted.conversationId)) {
                                is VaultResult.Success -> presence = result.data
                                is VaultResult.Failure -> if (error == null) error = result.message
                            }
                        }
                        setRecipientThread(
                            binding.deviceId,
                            ChatThreadUiState(
                                requests = requests,
                                messages = messages,
                                reviewQueue = reviewQueue,
                                presence = presence,
                                error = error,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun refreshOwnerChats(serverUrl: String, targets: List<OwnerChatTarget>, markRead: Boolean = false) {
        if (targets.isEmpty()) return
        launchOwner {
            for (target in targets) {
                val previous = _uiState.value.ownerThreads[target.grantId] ?: ChatThreadUiState()
                setOwnerThread(target.grantId, previous.copy(isBusy = true, error = null))
                when (val requestsResult = repository.ownerListChatRequests(serverUrl, target.grantId)) {
                    is VaultResult.Failure -> {
                        if (handleOwnerSessionFailure(requestsResult)) return@launchOwner
                        setOwnerThread(target.grantId, previous.copy(isBusy = false, error = requestsResult.message))
                    }
                    is VaultResult.Success -> {
                        val requests = requestsResult.data
                        val accepted = requests.firstOrNull { it.status == "accepted" }
                        var messages = emptyList<ChatMessageDto>()
                        var reviewQueue = emptyList<ChatMessageDto>()
                        var presence: ChatPresenceDto? = null
                        var error: String? = null
                        if (accepted != null) {
                            when (val result = repository.ownerListChatMessages(serverUrl, target.grantId, markRead)) {
                                is VaultResult.Success -> messages = result.data
                                is VaultResult.Failure -> {
                                    if (handleOwnerSessionFailure(result)) return@launchOwner
                                    error = formatChatError(result)
                                }
                            }
                            when (val result = repository.ownerListChatReviewQueue(serverUrl, target.grantId, markRead)) {
                                is VaultResult.Success -> reviewQueue = result.data
                                is VaultResult.Failure -> {
                                    if (handleOwnerSessionFailure(result)) return@launchOwner
                                    if (error == null) error = result.message
                                }
                            }
                            when (val result = repository.ownerChatPresence(serverUrl, accepted.conversationId)) {
                                is VaultResult.Success -> presence = result.data
                                is VaultResult.Failure -> {
                                    if (handleOwnerSessionFailure(result)) return@launchOwner
                                    if (error == null) error = result.message
                                }
                            }
                        }
                        setOwnerThread(
                            target.grantId,
                            ChatThreadUiState(
                                requests = requests,
                                messages = messages,
                                reviewQueue = reviewQueue,
                                presence = presence,
                                error = error,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun startRecipientChat(binding: PersistedDeviceBinding, initialMessage: String) {
        val clean = initialMessage.trim()
        if (clean.isEmpty()) {
            setRecipientThread(binding.deviceId, (_uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()).copy(error = "Write an opening message first."))
            return
        }
        viewModelScope.launch {
            val current = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
            setRecipientThread(binding.deviceId, current.copy(isBusy = true, error = null))
            when (val result = repository.recipientCreateChatRequest(binding, clean)) {
                is VaultResult.Failure -> setRecipientThread(binding.deviceId, current.copy(isBusy = false, error = formatChatError(result)))
                is VaultResult.Success -> refreshRecipientChats(listOf(binding), markRead = true)
            }
        }
    }

    fun decideOwnerRequest(serverUrl: String, grantId: String, requestId: String, accept: Boolean) {
        launchOwner {
            val current = _uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()
            setOwnerThread(grantId, current.copy(isBusy = true, error = null))
            when (val result = repository.ownerDecideChatRequest(serverUrl, requestId, accept)) {
                is VaultResult.Failure -> {
                    if (handleOwnerSessionFailure(result)) return@launchOwner
                    setOwnerThread(grantId, current.copy(isBusy = false, error = formatChatError(result)))
                }
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")), markRead = true)
            }
        }
    }

    fun startOwnerChat(serverUrl: String, grantId: String, initialMessage: String) {
        val clean = initialMessage.trim()
        if (clean.isEmpty()) {
            setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(error = "Write an opening message first."))
            return
        }
        launchOwner {
            setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(isBusy = true, error = null))
            when (val result = repository.ownerCreateChatRequest(serverUrl, grantId, clean)) {
                is VaultResult.Failure -> {
                    if (handleOwnerSessionFailure(result)) return@launchOwner
                    setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(isBusy = false, error = formatChatError(result)))
                }
                is VaultResult.Success -> refreshOwnerChats(
                    serverUrl,
                    listOf(OwnerChatTarget(grantId, "", "")),
                    markRead = true,
                )
            }
        }
    }

    fun decideRecipientRequest(binding: PersistedDeviceBinding, requestId: String, accept: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
            setRecipientThread(binding.deviceId, current.copy(isBusy = true, error = null))
            when (val result = repository.recipientDecideChatRequest(binding, requestId, accept)) {
                is VaultResult.Failure -> setRecipientThread(binding.deviceId, current.copy(isBusy = false, error = result.message))
                is VaultResult.Success -> refreshRecipientChats(listOf(binding))
            }
        }
    }

    fun sendRecipientMessage(binding: PersistedDeviceBinding, conversationId: String, message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            when (val result = repository.recipientSendChatMessage(binding, conversationId, clean)) {
                is VaultResult.Failure -> setRecipientError(binding.deviceId, formatChatError(result))
                is VaultResult.Success -> refreshRecipientChats(listOf(binding))
            }
        }
    }

    fun reviewRecipientMessage(binding: PersistedDeviceBinding, messageId: String, approve: Boolean) {
        viewModelScope.launch {
            when (val result = repository.recipientReviewChatMessage(binding, messageId, approve)) {
                is VaultResult.Failure -> setRecipientError(binding.deviceId, result.message)
                is VaultResult.Success -> refreshRecipientChats(listOf(binding))
            }
        }
    }

    fun sendOwnerMessage(serverUrl: String, grantId: String, conversationId: String, message: String) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        launchOwner {
            when (val result = repository.ownerSendChatMessage(serverUrl, conversationId, clean)) {
                is VaultResult.Failure -> {
                    if (handleOwnerSessionFailure(result)) return@launchOwner
                    setOwnerError(grantId, formatChatError(result))
                }
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
    }

    fun reviewOwnerMessage(serverUrl: String, grantId: String, messageId: String, approve: Boolean) {
        launchOwner {
            when (val result = repository.ownerReviewChatMessage(serverUrl, messageId, approve)) {
                is VaultResult.Failure -> {
                    if (handleOwnerSessionFailure(result)) return@launchOwner
                    setOwnerError(grantId, result.message)
                }
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
    }

    fun resetOwnerLanguageBan(serverUrl: String, grantId: String) {
        launchOwner {
            setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(isBusy = true, error = null))
            when (val result = repository.ownerResetChatLanguageBan(serverUrl, grantId)) {
                is VaultResult.Failure -> {
                    if (handleOwnerSessionFailure(result)) return@launchOwner
                    setOwnerError(grantId, result.message)
                }
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
    }

    fun blockRecipientChat(binding: PersistedDeviceBinding) {
        val current = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
        val conversationId = current.conversationId ?: return
        viewModelScope.launch {
            setRecipientThread(binding.deviceId, current.copy(isBusy = true, error = null, status = null))
            when (val result = repository.recipientBlockChat(binding, conversationId)) {
                is VaultResult.Failure -> setRecipientThread(binding.deviceId, current.copy(isBusy = false, error = formatChatError(result)))
                is VaultResult.Success -> setRecipientThread(
                    binding.deviceId,
                    current.copy(isBusy = false, status = "Chat blocked. PDF access is managed separately."),
                )
            }
        }
    }

    fun reportRecipientChat(binding: PersistedDeviceBinding, conversationId: String, reason: String) {
        val current = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
        viewModelScope.launch {
            setRecipientThread(binding.deviceId, current.copy(isBusy = true, error = null, status = null))
            when (val result = repository.recipientReportChat(binding, conversationId, reason)) {
                is VaultResult.Failure -> setRecipientThread(binding.deviceId, current.copy(isBusy = false, error = formatChatError(result)))
                is VaultResult.Success -> setRecipientThread(
                    binding.deviceId,
                    current.copy(isBusy = false, status = "Report sent to FolioVault Owner for review."),
                )
            }
        }
    }

    fun setOwnerChatBlocked(serverUrl: String, grantId: String, conversationId: String, blocked: Boolean) {
        val current = _uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()
        launchOwner {
            setOwnerThread(grantId, current.copy(isBusy = true, error = null, status = null))
            when (val result = repository.ownerSetChatBlocked(serverUrl, conversationId, blocked)) {
                is VaultResult.Failure -> {
                    if (handleOwnerSessionFailure(result)) return@launchOwner
                    setOwnerThread(grantId, current.copy(isBusy = false, error = formatChatError(result)))
                }
                is VaultResult.Success -> setOwnerThread(
                    grantId,
                    current.copy(
                        isBusy = false,
                        status = if (blocked) "Chat closed. PDF grant remains unchanged." else "Chat reopened.",
                    ),
                )
            }
        }
    }

    private companion object {
        val OWNER_SESSION_FAILURE_CODES = setOf(
            "OWNER_AUTH_REQUIRED",
            "OWNER_SESSION_REVOKED",
            "OWNER_SESSION_EXPIRED",
            "OWNER_CREDENTIAL_REVOKED",
        )
    }

    private fun formatChatError(failure: VaultResult.Failure): String =
        when (failure.code) {
            "CHAT_LANGUAGE_WARNING" -> "CHAT_LANGUAGE_WARNING:${failure.message.removePrefix("CHAT_LANGUAGE_WARNING:").trim()}"
            "CHAT_PERMANENTLY_BANNED" -> "CHAT_PERMANENTLY_BANNED:${failure.message}"
            "DEVICE_POLICY_BANNED" -> "DEVICE_POLICY_BANNED:${failure.message}"
            else -> failure.message
        }

    private fun setRecipientThread(deviceId: String, thread: ChatThreadUiState) {
        _uiState.update { it.copy(recipientThreads = it.recipientThreads + (deviceId to thread)) }
    }

    private fun setOwnerThread(grantId: String, thread: ChatThreadUiState) {
        _uiState.update { it.copy(ownerThreads = it.ownerThreads + (grantId to thread)) }
    }

    private fun setRecipientError(deviceId: String, message: String) {
        val current = _uiState.value.recipientThreads[deviceId] ?: ChatThreadUiState()
        setRecipientThread(deviceId, current.copy(error = message))
    }

    private fun setOwnerError(grantId: String, message: String) {
        val current = _uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()
        setOwnerThread(grantId, current.copy(error = message))
    }
}
