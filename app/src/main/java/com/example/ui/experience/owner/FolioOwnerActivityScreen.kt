package com.example.ui.experience.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel

private enum class FolioOwnerActivityTab {
    APPROVALS,
    NOTIFICATIONS,
}

/**
 * Owner activity combines the existing server-backed unread chat inbox with clear
 * unavailable states for renewal approval and the general notification feed. It renders
 * no sample requests or fake actions.
 */
@Composable
fun FolioOwnerActivityScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(viewModel, state.isAuthenticated) {
        if (state.isAuthenticated) viewModel.refreshChatInbox()
    }
    val unreadConversations = state.chatConversations.filter { it.unreadCount > 0 }
    var selectedTab by rememberSaveable { mutableStateOf(FolioOwnerActivityTab.APPROVALS.name) }
    val tab = runCatching { FolioOwnerActivityTab.valueOf(selectedTab) }
        .getOrDefault(FolioOwnerActivityTab.APPROVALS)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = FolioExperienceSpace.CompactPageGutter,
                vertical = FolioExperienceSpace.Lg,
            ),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        androidx.compose.material3.TextButton(onClick = onBack) {
            Text("Back to Owner overview")
        }
        FolioExperienceSectionHeading(
            title = "Activity",
            supportingText = "Renewal decisions and important events for this vault.",
            trailing = {
                if (tab == FolioOwnerActivityTab.NOTIFICATIONS) {
                    androidx.compose.material3.TextButton(
                        onClick = viewModel::refreshChatInbox,
                        enabled = !state.isChatBusy,
                    ) {
                        Text("Refresh")
                    }
                }
            },
        )

        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Md),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = tab == FolioOwnerActivityTab.APPROVALS,
                    onClick = { selectedTab = FolioOwnerActivityTab.APPROVALS.name },
                    label = { Text("Approvals") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                )
                FilterChip(
                    selected = tab == FolioOwnerActivityTab.NOTIFICATIONS,
                    onClick = { selectedTab = FolioOwnerActivityTab.NOTIFICATIONS.name },
                    label = { Text("Notifications") },
                    leadingIcon = {
                        Icon(Icons.Outlined.NotificationsNone, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                )
            }
        }

        when (tab) {
            FolioOwnerActivityTab.APPROVALS -> {
                FolioExperienceSectionHeading(
                    title = "24-hour renewal approvals",
                    supportingText = "Review a recipient's renewal request before a renewed access period is granted.",
                )
                FolioG3ContentSurface(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(FolioExperienceSpace.Lg),
                ) {
                    Icon(
                        Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = FolioExperienceColors.BlueCoreDeep,
                        modifier = Modifier.size(30.dp),
                    )
                    Text("Owner-controlled access renewal", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "A future request will identify the recipient grant, current access state, request time and 24-hour decision window. Approval or denial must be verified by the vault server.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioExperienceColors.InkSecondary,
                    )
                }
                FolioExperienceEmptyPanel(
                    title = "Approval inbox is not connected",
                    detail = "The current backend does not expose the 24-hour renewal-approval workflow yet. No requests are being hidden, and this screen cannot approve or deny access until that API is implemented.",
                )
                FolioExperienceMessage(
                    "The existing device-token renewal endpoint is separate from Owner approval. This screen does not simulate an approval.",
                    kind = FolioExperienceMessageKind.WARNING,
                )
            }
            FolioOwnerActivityTab.NOTIFICATIONS -> {
                FolioExperienceSectionHeading(
                    title = "Vault notifications",
                    supportingText = "Unread Recipient chat activity is loaded from the existing Owner inbox.",
                )
                if (state.isChatBusy && state.chatConversations.isEmpty()) {
                    FolioExperienceLoadingPanel(
                        title = "Loading unread activity",
                        detail = "Refreshing the server-backed Owner conversation inbox.",
                    )
                } else if (unreadConversations.isEmpty() && !state.chatError.isNullOrBlank()) {
                    FolioExperienceErrorPanel(
                        title = "Unread activity could not be loaded",
                        detail = state.chatError,
                        retryLabel = "Retry inbox",
                        onRetry = viewModel::refreshChatInbox,
                    )
                } else if (unreadConversations.isEmpty()) {
                    FolioExperienceEmptyPanel(
                        title = "No unread chat activity",
                        detail = "There are no unread Recipient messages. General vault notifications and push alerts are not connected to the current backend.",
                    )
                } else {
                    unreadConversations.forEach { conversation ->
                        FolioG3ContentSurface(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(FolioExperienceSpace.Md),
                        ) {
                            Text(
                                conversation.documentTitle,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                conversation.recipientLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = FolioExperienceColors.InkSecondary,
                            )
                            Text(
                                conversation.unreadCount.toString() + " unread " +
                                    if (conversation.unreadCount == 1) "message" else "messages",
                                style = MaterialTheme.typography.labelLarge,
                                color = FolioExperienceColors.BlueCoreDeep,
                            )
                            conversation.lastMessage?.let { message ->
                                Text(
                                    message.senderLabel + ": " + message.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FolioExperienceColors.InkSecondary,
                                    maxLines = 3,
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.openChatConversation(conversation.id)
                                    onOpenChat()
                                },
                                enabled = !state.isChatBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                            ) {
                                Text("Open conversation")
                            }
                        }
                    }
                }
                if (state.isChatBusy && state.chatConversations.isNotEmpty()) {
                    FolioExperienceMessage(
                        "Refreshing the conversation inbox…",
                        kind = FolioExperienceMessageKind.INFO,
                    )
                }
                if (!state.chatError.isNullOrBlank() && unreadConversations.isNotEmpty()) {
                    FolioExperienceMessage(
                        "Showing the last available unread conversation data. " + state.chatError,
                        kind = FolioExperienceMessageKind.WARNING,
                    )
                    androidx.compose.material3.OutlinedButton(
                        onClick = viewModel::refreshChatInbox,
                        enabled = !state.isChatBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Retry inbox")
                    }
                }
                FolioExperienceMessage(
                    "This activity view uses real unread chat counts. General security and document notifications still require a dedicated server feed.",
                    kind = FolioExperienceMessageKind.WARNING,
                )
            }
        }
        Spacer(Modifier.height(FolioExperienceSpace.Xs))
    }
}
