package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessageDto
import com.example.data.ChatPresenceDto
import com.example.data.ChatRequestDto
import com.example.data.ChatReportDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import com.example.security.PersistedDeviceBinding
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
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
    val statusMessage: String? = null,
) {
    val conversationId: String?
        get() = requests.firstOrNull()?.conversationId

    val latestRequest: ChatRequestDto?
        get() = requests.firstOrNull()

    val hasAcceptedRequest: Boolean
        get() = requests.any { it.status == "accepted" }
}

data class ChatUiState(
    val recipientThreads: Map<String, ChatThreadUiState> = emptyMap(),
    val ownerThreads: Map<String, ChatThreadUiState> = emptyMap(),
    val ownerReports: List<ChatReportDto> = emptyList(),
    val reportError: String? = null,
)

class ChatViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()
    private val ownerJobs = mutableSetOf<Job>()

    private fun launchOwnerJob(block: suspend () -> Unit) {
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            block()
        }
        synchronized(ownerJobs) { ownerJobs.add(job) }
        job.invokeOnCompletion {
            synchronized(ownerJobs) { ownerJobs.remove(job) }
        }
        job.start()
    }

    fun clearOwnerPrivateState() {
        val pendingJobs = synchronized(ownerJobs) {
            ownerJobs.toList().also { ownerJobs.clear() }
        }
        pendingJobs.forEach { it.cancel() }
        _uiState.update {
            it.copy(
                ownerThreads = emptyMap(),
                ownerReports = emptyList(),
                reportError = null,
            )
        }
    }

    fun refreshRecipientChats(bindings: List<PersistedDeviceBinding>, markSeen: Boolean = false) {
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
                            when (val result = repository.recipientListChatMessages(binding, accepted.conversationId)) {
                                is VaultResult.Success -> messages = result.data
                                is VaultResult.Failure -> error = result.message
                            }
                            when (val result = repository.recipientListChatReviewQueue(binding, accepted.conversationId)) {
                                is VaultResult.Success -> reviewQueue = result.data
                                is VaultResult.Failure -> if (error == null) error = result.message
                            }
                            when (val result = repository.recipientChatPresence(binding, accepted.conversationId)) {
                                is VaultResult.Success -> presence = result.data
                                is VaultResult.Failure -> if (error == null) error = result.message
                            }
                            if (markSeen) {
                                when (val seenResult = repository.recipientMarkChatSeen(binding, accepted.conversationId)) {
                                    is VaultResult.Success -> {
                                        val seenAt = seenResult.data.seenAt
                                        messages = messages.map { message ->
                                            if (message.senderRole == "owner" && message.deliveredAt != null && message.readAt == null) {
                                                message.copy(readAt = seenAt)
                                            } else message
                                        }
                                        reviewQueue = reviewQueue.map { message ->
                                            if (message.senderRole == "owner" && message.deliveredAt != null && message.readAt == null) {
                                                message.copy(readAt = seenAt)
                                            } else message
                                        }
                                    }
                                    is VaultResult.Failure -> if (error == null) error = seenResult.message
                                }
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

    fun refreshOwnerChats(serverUrl: String, targets: List<OwnerChatTarget>, markSeen: Boolean = false) {
        launchOwnerJob {
            for (target in targets) {
                val previous = _uiState.value.ownerThreads[target.grantId] ?: ChatThreadUiState()
                setOwnerThread(target.grantId, previous.copy(isBusy = true, error = null))
                when (val requestsResult = repository.ownerListChatRequests(serverUrl, target.grantId)) {
                    is VaultResult.Failure -> {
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
                            when (val result = repository.ownerListChatMessages(serverUrl, target.grantId)) {
                                is VaultResult.Success -> messages = result.data
                                is VaultResult.Failure -> error = formatChatError(result)
                            }
                            when (val result = repository.ownerListChatReviewQueue(serverUrl, target.grantId)) {
                                is VaultResult.Success -> reviewQueue = result.data
                                is VaultResult.Failure -> if (error == null) error = result.message
                            }
                            when (val result = repository.ownerChatPresence(serverUrl, accepted.conversationId)) {
                                is VaultResult.Success -> presence = result.data
                                is VaultResult.Failure -> if (error == null) error = result.message
                            }
                        }
                        if (markSeen && requests.isNotEmpty()) {
                            when (val seenResult = repository.ownerMarkChatSeen(serverUrl, target.grantId)) {
                                is VaultResult.Success -> {
                                    val seenAt = seenResult.data.seenAt
                                    messages = messages.map { message ->
                                        if (message.senderRole == "recipient" && message.deliveredAt != null && message.readAt == null) {
                                            message.copy(readAt = seenAt)
                                        } else message
                                    }
                                    reviewQueue = reviewQueue.map { message ->
                                        if (message.senderRole == "recipient" && message.deliveredAt != null && message.readAt == null) {
                                            message.copy(readAt = seenAt)
                                        } else message
                                    }
                                }
                                is VaultResult.Failure -> if (error == null) error = seenResult.message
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
            when (val reportResult = repository.ownerListChatReports(serverUrl)) {
                is VaultResult.Success -> _uiState.update {
                    it.copy(ownerReports = reportResult.data, reportError = null)
                }
                is VaultResult.Failure -> _uiState.update { it.copy(reportError = reportResult.message) }
            }
        }
    }

    fun startRecipientChatRequest(binding: PersistedDeviceBinding, initialMessage: String) {
        val clean = initialMessage.trim()
        if (clean.isEmpty()) {
            setRecipientThread(
                binding.deviceId,
                (_uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState())
                    .copy(error = "Write a short opening message first."),
            )
            return
        }
        viewModelScope.launch {
            val current = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
            setRecipientThread(binding.deviceId, current.copy(isBusy = true, error = null))
            when (val result = repository.recipientCreateChatRequest(binding, clean)) {
                is VaultResult.Failure -> setRecipientThread(
                    binding.deviceId,
                    (_uiState.value.recipientThreads[binding.deviceId] ?: current)
                        .copy(isBusy = false, error = formatChatError(result)),
                )
                is VaultResult.Success -> refreshRecipientChats(listOf(binding))
            }
        }
    }

    fun refreshOwnerChatReports(serverUrl: String) {
        launchOwnerJob {
            when (val result = repository.ownerListChatReports(serverUrl)) {
                is VaultResult.Success -> _uiState.update {
                    it.copy(ownerReports = result.data, reportError = null)
                }
                is VaultResult.Failure -> _uiState.update { it.copy(reportError = result.message) }
            }
        }
    }

    fun submitRecipientChatReport(
        binding: PersistedDeviceBinding,
        conversationId: String,
        reason: String,
        details: String,
    ) {
        viewModelScope.launch {
            val previous = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
            setRecipientThread(binding.deviceId, previous.copy(isBusy = true, error = null, statusMessage = null))
            when (val result = repository.recipientCreateChatReport(binding, conversationId, reason, details)) {
                is VaultResult.Failure -> setRecipientThread(
                    binding.deviceId,
                    (_uiState.value.recipientThreads[binding.deviceId] ?: previous)
                        .copy(isBusy = false, error = formatChatError(result)),
                )
                is VaultResult.Success -> {
                    setRecipientThread(
                        binding.deviceId,
                        (_uiState.value.recipientThreads[binding.deviceId] ?: previous)
                            .copy(isBusy = false, statusMessage = "Report submitted to FolioVault Owner for review."),
                    )
                }
            }
        }
    }

    fun decideOwnerChatReport(
        serverUrl: String,
        reportId: String,
        blockChat: Boolean,
    ) {
        launchOwnerJob {
            val action = if (blockChat) "block_chat" else "dismiss"
            when (val result = repository.ownerDecideChatReport(serverUrl, reportId, action)) {
                is VaultResult.Failure -> _uiState.update { it.copy(reportError = result.message) }
                is VaultResult.Success -> {
                    refreshOwnerChatReports(serverUrl)
                    if (blockChat) {
                        _uiState.update { state ->
                            state.copy(
                                ownerThreads = state.ownerThreads.mapValues { (_, thread) ->
                                    if (thread.conversationId == result.data.conversationId) {
                                        thread.copy(statusMessage = "This chat was closed by Owner review. PDF access remains unchanged.")
                                    } else thread
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    fun decideOwnerChatRequest(
        serverUrl: String,
        grantId: String,
        requestId: String,
        accept: Boolean,
    ) {
        launchOwnerJob {
            val current = _uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()
            setOwnerThread(grantId, current.copy(isBusy = true, error = null))
            when (val result = repository.ownerDecideChatRequest(serverUrl, requestId, accept)) {
                is VaultResult.Failure -> setOwnerThread(
                    grantId,
                    (_uiState.value.ownerThreads[grantId] ?: current)
                        .copy(isBusy = false, error = formatChatError(result)),
                )
                is VaultResult.Success -> refreshOwnerChats(
                    serverUrl,
                    listOf(OwnerChatTarget(grantId, "", "")),
                )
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
        launchOwnerJob {
            when (val result = repository.ownerSendChatMessage(serverUrl, conversationId, clean)) {
                is VaultResult.Failure -> setOwnerError(grantId, formatChatError(result))
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
    }

    fun reviewOwnerMessage(serverUrl: String, grantId: String, messageId: String, approve: Boolean) {
        launchOwnerJob {
            when (val result = repository.ownerReviewChatMessage(serverUrl, messageId, approve)) {
                is VaultResult.Failure -> setOwnerError(grantId, result.message)
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
    }

    fun resetOwnerLanguageBan(serverUrl: String, grantId: String) {
        launchOwnerJob {
            setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(isBusy = true, error = null))
            when (val result = repository.ownerResetChatLanguageBan(serverUrl, grantId)) {
                is VaultResult.Failure -> setOwnerError(grantId, result.message)
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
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
