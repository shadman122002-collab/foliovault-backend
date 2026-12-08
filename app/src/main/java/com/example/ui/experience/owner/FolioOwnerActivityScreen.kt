package com.example.ui.experience.owner

import com.example.ui.experience.shared.formatFolioTimestamp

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
 * Owner activity combines server-backed renewal decisions, in-app vault notifications,
 * and unread chat activity. It renders only records returned by the vault server.
 */
@Composable
fun FolioOwnerActivityScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                        onClick = {
                            viewModel.refreshActivity()
                            viewModel.refreshChatInbox()
                        },
                        enabled = !state.isChatBusy && !state.isActivityBusy,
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
                    modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    leadingIcon = {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                )
                FilterChip(
                    selected = tab == FolioOwnerActivityTab.NOTIFICATIONS,
                    onClick = { selectedTab = FolioOwnerActivityTab.NOTIFICATIONS.name },
                    label = { Text("Notifications") },
                    modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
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
                    supportingText = "Review a signed request before a new 24-hour access period is granted.",
                )
                if (state.isActivityBusy && state.renewalRequests.isEmpty()) {
                    FolioExperienceLoadingPanel(
                        title = "Loading renewal requests",
                        detail = "Checking the vault server for pending Recipient approvals.",
                    )
                } else if (state.renewalRequests.isEmpty() && !state.renewalRequestsError.isNullOrBlank()) {
                    FolioExperienceErrorPanel(
                        title = "Approval inbox could not be loaded",
                        detail = state.renewalRequestsError,
                        retryLabel = "Retry approvals",
                        onRetry = viewModel::refreshActivity,
                    )
                } else if (state.renewalRequests.isEmpty()) {
                    FolioExperienceEmptyPanel(
                        title = "No pending renewal requests",
                        detail = "When a Recipient's 24-hour access period ends, their device-key signed request will appear here.",
                    )
                } else {
                    state.renewalRequests.forEach { renewal ->
                        FolioG3ContentSurface(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = FolioExperienceColors.BlueCoreDeep,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column {
                                    Text(renewal.documentTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        renewal.recipientLabel + " · " + renewal.deviceLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FolioExperienceColors.InkSecondary,
                                    )
                                }
                            }
                            Text(
                                "Requested: " + formatFolioTimestamp(renewal.requestedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = FolioExperienceColors.InkSecondary,
                            )
                            Text(
                                "Decision deadline: " + formatFolioTimestamp(renewal.decisionDeadline),
                                style = MaterialTheme.typography.bodySmall,
                                color = FolioExperienceColors.Warning,
                            )
                            Text(
                                "Device key: " + renewal.keyFingerprint,
                                style = MaterialTheme.typography.labelSmall,
                                color = FolioExperienceColors.InkSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                                Button(
                                    onClick = { viewModel.decideRenewal(renewal.id, true) },
                                    enabled = !state.isActivityBusy,
                                    modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                                ) {
                                    Text("Approve 24h")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.decideRenewal(renewal.id, false) },
                                    enabled = !state.isActivityBusy,
                                    modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                                ) {
                                    Text("Deny")
                                }
                            }
                        }
                    }
                }
                if (!state.renewalRequestsError.isNullOrBlank() && state.renewalRequests.isNotEmpty()) {
                    FolioExperienceMessage(state.renewalRequestsError, kind = FolioExperienceMessageKind.ERROR)
                }
                FolioExperienceMessage(
                    "Approval is enforced by the server. A decision grants or denies the next 24-hour access window.",
                    kind = FolioExperienceMessageKind.INFO,
                )
            }
            FolioOwnerActivityTab.NOTIFICATIONS -> {
                FolioExperienceSectionHeading(
                    title = "Vault notifications",
                    supportingText = "Renewal decisions and access events from the vault server, alongside unread Recipient messages.",
                )
                if (state.isActivityBusy && state.activityNotifications.isEmpty()) {
                    FolioExperienceLoadingPanel(
                        title = "Loading vault notifications",
                        detail = "Fetching server-backed renewal and access activity.",
                    )
                }
                if (state.activityNotifications.isEmpty() && !state.activityNotificationsError.isNullOrBlank()) {
                    FolioExperienceErrorPanel(
                        title = "Vault notifications could not be loaded",
                        detail = state.activityNotificationsError,
                        retryLabel = "Retry notifications",
                        onRetry = viewModel::refreshActivity,
                    )
                } else if (!state.activityNotificationsError.isNullOrBlank()) {
                    FolioExperienceMessage(state.activityNotificationsError, kind = FolioExperienceMessageKind.WARNING)
                    androidx.compose.material3.OutlinedButton(
                        onClick = viewModel::refreshActivity,
                        enabled = !state.isActivityBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Text("Retry vault activity")
                    }
                }
                state.activityNotifications.forEach { notification ->
                    FolioG3ContentSurface(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(FolioExperienceSpace.Md),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(notification.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                if (notification.isRead) "Read" else "New",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (notification.isRead) FolioExperienceColors.InkSecondary else FolioExperienceColors.BlueCoreDeep,
                            )
                        }
                        Text(notification.body, style = MaterialTheme.typography.bodyMedium)
                        Text(formatFolioTimestamp(notification.createdAt), style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.InkSecondary)
                        if (!notification.isRead) {
                            androidx.compose.material3.TextButton(
                                onClick = { viewModel.markActivityNotificationRead(notification.id) },
                                enabled = !state.isActivityBusy,
                            ) { Text("Mark as read") }
                        }
                    }
                }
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
                } else if (unreadConversations.isEmpty() && state.activityNotifications.isNotEmpty()) {
                    FolioExperienceEmptyPanel(
                        title = "No unread chat activity",
                        detail = "There are no unread Recipient messages.",
                    )
                } else if (unreadConversations.isNotEmpty()) {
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
                if (
                    state.activityNotifications.isEmpty() &&
                    unreadConversations.isEmpty() &&
                    !state.isActivityBusy &&
                    !state.isChatBusy &&
                    state.activityNotificationsError.isNullOrBlank() &&
                    state.chatError.isNullOrBlank()
                ) {
                    FolioExperienceEmptyPanel(
                        title = "You're all caught up",
                        detail = "There are no unread Recipient messages or new vault notifications.",
                    )
                } else if (
                    state.activityNotifications.isEmpty() &&
                    unreadConversations.isNotEmpty() &&
                    !state.isActivityBusy &&
                    state.activityNotificationsError.isNullOrBlank()
                ) {
                    FolioExperienceEmptyPanel(
                        title = "No new vault notifications",
                        detail = "Renewal decisions and document/device access changes will appear here.",
                    )
                }
                FolioExperienceMessage(
                    "In-app vault notifications are enabled. Operating-system push alerts are not configured on this build.",
                    kind = FolioExperienceMessageKind.INFO,
                )
            }
        }
        Spacer(Modifier.height(FolioExperienceSpace.Xs))
    }
}
