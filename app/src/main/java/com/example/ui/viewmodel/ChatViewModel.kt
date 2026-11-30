package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessageDto
import com.example.data.ChatPresenceDto
import com.example.data.ChatRequestDto
import com.example.data.VaultRepository
import com.example.data.VaultResult
import com.example.security.PersistedDeviceBinding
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
    val aiSuggestions: List<String> = emptyList(),
    val isAiBusy: Boolean = false,
    val aiError: String? = null,
    val isBusy: Boolean = false,
    val error: String? = null,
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
)

class ChatViewModel(
    private val repository: VaultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    fun refreshRecipientChats(bindings: List<PersistedDeviceBinding>) {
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
                        }
                        setRecipientThread(
                            binding.deviceId,
                            ChatThreadUiState(
                                requests = requests,
                                messages = messages,
                                reviewQueue = reviewQueue,
                                presence = presence,
                                aiSuggestions = previous.aiSuggestions,
                                isAiBusy = previous.isAiBusy,
                                aiError = previous.aiError,
                                error = error,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun refreshOwnerChats(serverUrl: String, targets: List<OwnerChatTarget>) {
        if (targets.isEmpty()) return
        viewModelScope.launch {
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
                                is VaultResult.Failure -> error = result.message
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
                        setOwnerThread(
                            target.grantId,
                            ChatThreadUiState(
                                requests = requests,
                                messages = messages,
                                reviewQueue = reviewQueue,
                                presence = presence,
                                aiSuggestions = previous.aiSuggestions,
                                isAiBusy = previous.isAiBusy,
                                aiError = previous.aiError,
                                error = error,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun startOwnerChat(serverUrl: String, grantId: String, initialMessage: String) {
        val clean = initialMessage.trim()
        if (clean.isEmpty()) {
            setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(error = "Write an opening message first."))
            return
        }
        viewModelScope.launch {
            setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(isBusy = true, error = null))
            when (val result = repository.ownerCreateChatRequest(serverUrl, grantId, clean)) {
                is VaultResult.Failure -> setOwnerThread(grantId, (_uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()).copy(isBusy = false, error = result.message))
                is VaultResult.Success -> refreshOwnerChats(
                    serverUrl,
                    listOf(OwnerChatTarget(grantId, "", "")),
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
                is VaultResult.Failure -> setRecipientError(binding.deviceId, result.message)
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
        viewModelScope.launch {
            when (val result = repository.ownerSendChatMessage(serverUrl, conversationId, clean)) {
                is VaultResult.Failure -> setOwnerError(grantId, result.message)
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
    }

    fun reviewOwnerMessage(serverUrl: String, grantId: String, messageId: String, approve: Boolean) {
        viewModelScope.launch {
            when (val result = repository.ownerReviewChatMessage(serverUrl, messageId, approve)) {
                is VaultResult.Failure -> setOwnerError(grantId, result.message)
                is VaultResult.Success -> refreshOwnerChats(serverUrl, listOf(OwnerChatTarget(grantId, "", "")))
            }
        }
    }

    fun requestRecipientAi(
        binding: PersistedDeviceBinding,
        conversationId: String,
        operation: String,
        text: String = "",
        targetLanguage: String? = null,
    ) {
        viewModelScope.launch {
            val current = _uiState.value.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
            setRecipientThread(binding.deviceId, current.copy(isAiBusy = true, aiError = null, aiSuggestions = emptyList()))
            when (val result = repository.recipientChatAiAssist(binding, conversationId, operation, text, targetLanguage)) {
                is VaultResult.Failure -> {
                    val latest = _uiState.value.recipientThreads[binding.deviceId] ?: current
                    setRecipientThread(binding.deviceId, latest.copy(isAiBusy = false, aiError = result.message))
                }
                is VaultResult.Success -> {
                    val latest = _uiState.value.recipientThreads[binding.deviceId] ?: current
                    setRecipientThread(binding.deviceId, latest.copy(isAiBusy = false, aiSuggestions = result.data.suggestions))
                }
            }
        }
    }

    fun requestOwnerAi(
        serverUrl: String,
        grantId: String,
        conversationId: String,
        operation: String,
        text: String = "",
        targetLanguage: String? = null,
    ) {
        viewModelScope.launch {
            val current = _uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()
            setOwnerThread(grantId, current.copy(isAiBusy = true, aiError = null, aiSuggestions = emptyList()))
            when (val result = repository.ownerChatAiAssist(serverUrl, conversationId, operation, text, targetLanguage)) {
                is VaultResult.Failure -> {
                    val latest = _uiState.value.ownerThreads[grantId] ?: current
                    setOwnerThread(grantId, latest.copy(isAiBusy = false, aiError = result.message))
                }
                is VaultResult.Success -> {
                    val latest = _uiState.value.ownerThreads[grantId] ?: current
                    setOwnerThread(grantId, latest.copy(isAiBusy = false, aiSuggestions = result.data.suggestions))
                }
            }
        }
    }

    fun clearAiSuggestionsForRecipient(deviceId: String) {
        val current = _uiState.value.recipientThreads[deviceId] ?: ChatThreadUiState()
        setRecipientThread(deviceId, current.copy(aiSuggestions = emptyList(), aiError = null))
    }

    fun clearAiSuggestionsForOwner(grantId: String) {
        val current = _uiState.value.ownerThreads[grantId] ?: ChatThreadUiState()
        setOwnerThread(grantId, current.copy(aiSuggestions = emptyList(), aiError = null))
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
