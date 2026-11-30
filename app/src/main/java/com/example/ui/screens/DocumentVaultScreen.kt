package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import com.example.data.NotificationItemDto
import com.example.data.NotificationListDto
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.ChatThreadUiState
import com.example.ui.viewmodel.ChatUiState
import com.example.ui.viewmodel.RecipientUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DocumentVaultScreen(
    uiState: RecipientUiState,
    onOpenDocument: (PersistedDeviceBinding) -> Unit,
    onRenewToken: (PersistedDeviceBinding) -> Unit,
    onUnlinkDevice: (PersistedDeviceBinding) -> Unit,
    onAddDocument: () -> Unit,
    recipientNotificationsByDevice: Map<String, NotificationListDto> = emptyMap(),
    onMarkRecipientNotificationRead: (PersistedDeviceBinding, String) -> Unit = { _, _ -> },
    onOpenRecipientNotification: (PersistedDeviceBinding, String, String, String?) -> Unit = { _, _, _, _ -> },
    chatUiState: ChatUiState = ChatUiState(),
    onRefreshChats: (PersistedDeviceBinding) -> Unit = {},
    onStartChatRequest: (PersistedDeviceBinding, String) -> Unit = { _, _ -> },
    onSendChatMessage: (PersistedDeviceBinding, String, String) -> Unit = { _, _, _ -> },
    onReviewChatMessage: (PersistedDeviceBinding, String, Boolean) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var pendingUnlinkBinding by remember { mutableStateOf<PersistedDeviceBinding?>(null) }
    var expandedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            when (val screen = uiState.screenState) {
                is RecipientScreenState.BoundVault -> {
                    EditorialCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FolioVaultBrandMark(size = 48.dp)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SecurityStatusPill(
                                    label = "PRIVATE LIBRARY",
                                    tone = PillTone.COBALT,
                                    icon = Icons.Outlined.Shield,
                                )
                                Text(
                                    text = "Your Documents",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Your assigned PDFs stay encrypted on the server and open only through this registered device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${screen.grants.bindings.size} document(s) assigned to this device",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (screen.grants.bindings.isEmpty()) {
                        EditorialCard {
                            Text("No Folders or PDFs assigned yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "When FolioVault Owner assigns a Folder or document to this approved device, it will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val recipientNotifications = screen.grants.bindings.flatMap { binding ->
                        recipientNotificationsByDevice[binding.deviceId]?.notifications.orEmpty().map { binding to it }
                    }
                    if (recipientNotifications.isNotEmpty()) {
                        EditorialCard {
                            Text("Notifications • ${recipientNotifications.count { !it.second.isRead }} unread", style = MaterialTheme.typography.titleMedium)
                            recipientNotifications.forEach { (binding, notification) ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(notification.title, style = MaterialTheme.typography.bodyMedium)
                                    Text(notification.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = {
                                                onOpenRecipientNotification(binding, notification.notificationId, notification.notificationType, notification.relatedId)
                                            },
                                        ) {
                                            Text("Open")
                                        }
                                        if (!notification.isRead) {
                                            TextButton(onClick = { onMarkRecipientNotificationRead(binding, notification.notificationId) }) {
                                                Text("Mark read")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    screen.grants.bindings.groupBy { it.folderId ?: "individual" }.forEach { (folderKey, folderBindings) ->
                        val isFolder = folderKey != "individual"
                        val isExpanded = folderKey in expandedFolderIds
                        if (isFolder) {
                            EditorialCard {
                                Text(folderBindings.firstOrNull()?.folderName ?: "Folder", style = MaterialTheme.typography.titleLarge)
                                Text("${folderBindings.size} PDF(s) in this Folder", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(
                                    onClick = { expandedFolderIds = if (isExpanded) expandedFolderIds - folderKey else expandedFolderIds + folderKey },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(if (isExpanded) "Close Folder" else "Open Folder") }
                            }
                        }
                        if (!isFolder || isExpanded) {
                            folderBindings.forEachIndexed { index, binding ->
                                BoundDocumentCard(
                                    binding = binding,
                                    hasActiveToken = binding.deviceId in screen.grants.activeTokenDeviceIds,
                                    tokenExpiresAtEpochSec = screen.grants.tokenExpiresAtEpochSec[binding.deviceId] ?: 0L,
                                    isBusy = uiState.isBusy,
                                    errorBanner = screen.grants.accessIssues[binding.deviceId] ?: if (index == 0) uiState.errorBanner else null,
                                    statusBanner = if (index == 0) uiState.statusBanner else null,
                                    onOpenDocument = { onOpenDocument(binding) },
                                    onRenewToken = { onRenewToken(binding) },
                                    onUnlinkDevice = { pendingUnlinkBinding = binding },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    val guardianPresences = screen.grants.bindings.mapNotNull { binding ->
                        chatUiState.recipientThreads[binding.deviceId]?.presence
                    }
                    val guardianPresence = guardianPresences.firstOrNull { it.ownerOnline }
                        ?: guardianPresences.maxByOrNull { it.ownerLastActiveAt.orEmpty() }
                    VaultGuardianIdentityCard(
                        isOnline = guardianPresence?.ownerOnline,
                        lastActiveAt = guardianPresence?.ownerLastActiveAt,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Private Chats", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Separate conversations with FolioVault Owner, one per assigned document.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    screen.grants.bindings.forEach { binding ->
                        val thread = chatUiState.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
                        ChatThreadCard(
                            title = "FolioVault Owner • ${binding.documentTitle}",
                            subtitle = "Recipient: ${binding.recipientLabel}",
                            thread = thread,
                            isOwner = false,
                            onRefresh = { onRefreshChats(binding) },
                            onStartRequest = { message ->
                                onStartChatRequest(binding, message)
                            },
                            onSendMessage = { message ->
                                thread.conversationId?.let { onSendChatMessage(binding, it, message) }
                            },
                            onReviewMessage = { messageId, approve ->
                                onReviewChatMessage(binding, messageId, approve)
                            },
                        )
                    }
                    OutlinedButton(
                        onClick = onAddDocument,
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("add_another_document_button"),
                    ) {
                        Text("Add Another Document")
                    }
                }

                is RecipientScreenState.Revoked -> {
                    TerminalStateCard(
                        title = "Device Authorization Revoked",
                        badge = "Revoked by Owner",
                        reason = screen.reason,
                        binding = screen.binding,
                        isRevoked = true,
                        onUnlinkDevice = { pendingUnlinkBinding = screen.binding },
                        modifier = Modifier.testTag("revoked_state_card"),
                    )
                }

                is RecipientScreenState.Disabled -> {
                    TerminalStateCard(
                        title = "Document Access Disabled",
                        badge = "Access Paused",
                        reason = screen.reason,
                        binding = screen.binding,
                        isRevoked = false,
                        onRetry = { onOpenDocument(screen.binding) },
                        onUnlinkDevice = { pendingUnlinkBinding = screen.binding },
                        modifier = Modifier.testTag("disabled_state_card"),
                    )
                }

                else -> Unit
            }

            if (uiState.statusBanner != null && uiState.screenState !is RecipientScreenState.BoundVault) {
                BannerNotice(message = uiState.statusBanner, isError = false)
            }
            HonestSecurityDisclosureCard()
        }
    }

    pendingUnlinkBinding?.let { binding ->
        AlertDialog(
            onDismissRequest = { pendingUnlinkBinding = null },
            title = { Text("Remove this document from this app?") },
            text = {
                Text(
                    text = "Local removal only clears this app. The server grant stays active until the Owner revokes it.",
                    modifier = Modifier.testTag("unlink_server_access_warning"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUnlinkBinding = null
                        onUnlinkDevice(binding)
                    },
                ) { Text("Remove locally", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnlinkBinding = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BoundDocumentCard(
    binding: PersistedDeviceBinding,
    hasActiveToken: Boolean,
    tokenExpiresAtEpochSec: Long,
    isBusy: Boolean,
    errorBanner: String?,
    statusBanner: String?,
    onOpenDocument: () -> Unit,
    onRenewToken: () -> Unit,
    onUnlinkDevice: () -> Unit,
) {
    val secLevel = KeySecurityLevel.fromApi(binding.keySecurityLevel)
    // Legacy TEE/StrongBox labels originated on the client and were never server-attested.
    val secTone = PillTone.AMBER

    EditorialCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SecurityStatusPill(
                label = "Authorized • ${binding.activationRef}",
                tone = PillTone.COBALT,
                icon = Icons.Outlined.Description,
            )
            SecurityStatusPill(
                label = if (hasActiveToken) "RAM Token Active" else "Renew on Open",
                tone = if (hasActiveToken) PillTone.EMERALD else PillTone.AMBER,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = binding.documentTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Licensed to ${binding.recipientLabel} • ${binding.pageCount} page(s)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (binding.ownerNote.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Owner note: ${binding.ownerNote}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(14.dp))

        MetadataLine("Device Key Backing", secLevel.displayLabel)
        MetadataLine("Public Key Fingerprint", binding.keyFingerprint, isMono = true)
        MetadataLine("Activation Reference", binding.activationRef, isMono = true)
        if (hasActiveToken && tokenExpiresAtEpochSec > 0L) {
            val formatted = DateTimeFormatter.ofPattern("MMM d, HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochSecond(tokenExpiresAtEpochSec))
            MetadataLine("RAM Session Expires", formatted, isMono = true)
        }

        Spacer(Modifier.height(8.dp))
        SecurityStatusPill(
            label = secLevel.displayLabel,
            tone = secTone,
            icon = Icons.Outlined.Shield,
        )

        if (errorBanner != null) {
            Spacer(Modifier.height(14.dp))
            BannerNotice(message = errorBanner, isError = true)
        }
        if (statusBanner != null) {
            Spacer(Modifier.height(14.dp))
            BannerNotice(message = statusBanner, isError = false)
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onOpenDocument,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("open_document_button"),
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text("Verifying Device Key & Loading...")
            } else {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.open_protected_pdf))
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = onRenewToken,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("renew_token_button"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Request Renewal / Refresh")
            }

            TextButton(
                onClick = onUnlinkDevice,
                enabled = !isBusy,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("unlink_device_button"),
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("Remove Locally", color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Removing this record only clears it from this app. The owner must revoke the server-side grant to end access.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TerminalStateCard(
    title: String,
    badge: String,
    reason: String,
    binding: PersistedDeviceBinding,
    isRevoked: Boolean,
    onRetry: (() -> Unit)? = null,
    onUnlinkDevice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EditorialCard(
        borderColor = if (isRevoked) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
        modifier = modifier,
    ) {
        SecurityStatusPill(
            label = badge,
            tone = if (isRevoked) PillTone.CRIMSON else PillTone.AMBER,
            icon = if (isRevoked) Icons.Outlined.GppBad else Icons.Outlined.Block,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = reason,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        MetadataLine("Document", binding.documentTitle)
        MetadataLine("Activation Ref", binding.activationRef, isMono = true)
        Spacer(Modifier.height(16.dp))

        if (onRetry != null) {
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("retry_disabled_doc_button"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Check Document Availability")
            }
            Spacer(Modifier.height(8.dp))
        }

        OutlinedButton(
            onClick = onUnlinkDevice,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("terminal_unlink_button"),
        ) {
            Text(stringResource(R.string.reset_binding_cta), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun MetadataLine(label: String, value: String, isMono: Boolean = false) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.36f),
            softWrap = true,
        )
        Text(
            text = value,
            style = if (isMono) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.64f),
            textAlign = TextAlign.End,
            softWrap = true,
        )
    }
}
