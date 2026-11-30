package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.security.PersistedDeviceBinding
import com.example.ui.viewmodel.ChatThreadUiState
import com.example.ui.viewmodel.ChatUiState
import com.example.ui.viewmodel.OwnerChatTarget

@Composable
fun ChatInboxScreen(
    isOwner: Boolean,
    isOwnerAuthenticated: Boolean,
    recipientBindings: List<PersistedDeviceBinding>,
    ownerTargets: List<OwnerChatTarget>,
    chatUiState: ChatUiState,
    onRefreshRecipientChat: (PersistedDeviceBinding) -> Unit,
    onStartRecipientChatRequest: (PersistedDeviceBinding, String) -> Unit,
    onSendRecipientMessage: (PersistedDeviceBinding, String, String) -> Unit,
    onReviewRecipientMessage: (PersistedDeviceBinding, String, Boolean) -> Unit,
    onRefreshOwnerChat: (String) -> Unit,
    onDecideOwnerChatRequest: (String, String, Boolean) -> Unit,
    onSendOwnerMessage: (String, String, String) -> Unit,
    onReviewOwnerMessage: (String, String, Boolean) -> Unit,
    onResetOwnerLanguageBan: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val guardianPresences = recipientBindings.asSequence()
        .mapNotNull { chatUiState.recipientThreads[it.deviceId]?.presence }
        .toList()
    val guardianPresence = guardianPresences.firstOrNull { it.ownerOnline }
        ?: guardianPresences.maxByOrNull { it.ownerLastActiveAt.orEmpty() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!isOwner) {
            VaultGuardianIdentityCard(
                isOnline = guardianPresence?.ownerOnline,
                lastActiveAt = guardianPresence?.ownerLastActiveAt,
            )
        } else {
            VaultGuardianIdentityCard(showPresence = false)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Private Messages",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                if (isOwner) {
                    "Manage private conversations with each assigned recipient. Every conversation belongs to one document grant."
                } else {
                    "Your conversations with FolioVault Owner are separated by assigned document."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when {
            isOwner && !isOwnerAuthenticated -> {
                BannerNotice(
                    message = "Sign in from the Owner tab to access and manage private conversations.",
                    isError = false,
                )
            }
            isOwner && ownerTargets.isEmpty() -> {
                BannerNotice(
                    message = "No active recipient conversations are available yet. Assign a document to a recipient first.",
                    isError = false,
                )
            }
            !isOwner && recipientBindings.isEmpty() -> {
                BannerNotice(
                    message = "Activate an assigned document on this device to access its private conversation.",
                    isError = false,
                )
            }
            isOwner -> {
                ownerTargets.forEach { target ->
                    val thread = chatUiState.ownerThreads[target.grantId] ?: ChatThreadUiState()
                    ChatThreadCard(
                        title = target.recipientLabel,
                        subtitle = target.documentTitle,
                        thread = thread,
                        isOwner = true,
                        onRefresh = { onRefreshOwnerChat(target.grantId) },
                        onDecideRequest = { requestId, accept ->
                            onDecideOwnerChatRequest(target.grantId, requestId, accept)
                        },
                        onSendMessage = { message ->
                            thread.conversationId?.let { conversationId ->
                                onSendOwnerMessage(target.grantId, conversationId, message)
                            }
                        },
                        onReviewMessage = { messageId, approve ->
                            onReviewOwnerMessage(target.grantId, messageId, approve)
                        },
                        onResetLanguageBan = { onResetOwnerLanguageBan(target.grantId) },
                    )
                }
            }
            else -> {
                recipientBindings.forEach { binding ->
                    val thread = chatUiState.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
                    ChatThreadCard(
                        title = "FolioVault Owner • ${binding.documentTitle}",
                        subtitle = "Private conversation",
                        thread = thread,
                        isOwner = false,
                        onRefresh = { onRefreshRecipientChat(binding) },
                        onStartRequest = { message ->
                            onStartRecipientChatRequest(binding, message)
                        },
                        onSendMessage = { message ->
                            thread.conversationId?.let { conversationId ->
                                onSendRecipientMessage(binding, conversationId, message)
                            }
                        },
                        onReviewMessage = { messageId, approve ->
                            onReviewRecipientMessage(binding, messageId, approve)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}
