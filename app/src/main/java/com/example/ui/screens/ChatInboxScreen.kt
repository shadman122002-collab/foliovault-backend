package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.ChatReportDto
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
    ownerReports: List<ChatReportDto> = emptyList(),
    ownerReportError: String? = null,
    onRefreshOwnerReports: (() -> Unit)? = null,
    onDecideOwnerReport: ((String, Boolean) -> Unit)? = null,
    onReportRecipientChat: ((PersistedDeviceBinding, String, String, String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var pendingBlockReportId by remember { mutableStateOf<String?>(null) }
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

        if (isOwner && isOwnerAuthenticated && onRefreshOwnerReports != null && onDecideOwnerReport != null) {
            ownerReportError?.let { BannerNotice(message = it, isError = true) }
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Chat reports • ${ownerReports.count { it.status == "OPEN" }} open", style = MaterialTheme.typography.titleMedium)
                    androidx.compose.material3.TextButton(onClick = { onRefreshOwnerReports.invoke() }) { Text("Refresh") }
                }
                if (ownerReports.isEmpty()) {
                    Text("No chat reports are waiting for review.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ownerReports.forEach { report ->
                        androidx.compose.material3.HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(report.documentTitle, style = MaterialTheme.typography.titleSmall)
                            Text("Recipient: ${report.recipientLabel} • ${report.reason}", style = MaterialTheme.typography.labelSmall)
                            report.details?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Status: ${report.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (report.status == "OPEN") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    androidx.compose.material3.OutlinedButton(
                                        onClick = { onDecideOwnerReport?.invoke(report.reportId, false) },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Dismiss") }
                                    androidx.compose.material3.Button(
                                        onClick = { pendingBlockReportId = report.reportId },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Block chat") }
                                }
                            }
                        }
                    }
                }
            }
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
                        onReportChat = if (onReportRecipientChat == null) {
                            null
                        } else {
                            { reason: String, details: String ->
                                val conversationId = thread.conversationId
                                if (conversationId != null) {
                                    onReportRecipientChat.invoke(binding, conversationId, reason, details)
                                }
                            }
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    pendingBlockReportId?.let { reportId ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingBlockReportId = null },
            title = { Text("Block this chat?") },
            text = {
                Text("This permanently closes this private chat conversation. The Recipient's PDF grant and approved device access remain unchanged.")
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        pendingBlockReportId = null
                        onDecideOwnerReport?.invoke(reportId, true)
                    },
                ) { Text("Block chat", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingBlockReportId = null }) { Text("Cancel") }
            },
        )
    }
}
