package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import com.example.data.ChatMessageDto
import com.example.ui.viewmodel.ChatThreadUiState

@Composable
fun ChatThreadCard(
    title: String,
    subtitle: String,
    thread: ChatThreadUiState,
    isOwner: Boolean,
    stateKey: String = title,
    showHeader: Boolean = true,
    onRefresh: () -> Unit,
    onStartRequest: ((String) -> Unit)? = null,
    onDecideRequest: ((String, Boolean) -> Unit)? = null,
    onSendMessage: ((String) -> Unit)? = null,
    onReviewMessage: ((String, Boolean) -> Unit)? = null,
    onResetLanguageBan: (() -> Unit)? = null,
    onBlockChat: (() -> Unit)? = null,
    onReopenChat: (() -> Unit)? = null,
    onReportChat: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var warningDismissed by remember(stateKey, thread.error) { mutableStateOf(false) } 
    val isLanguageWarning = thread.error?.startsWith("CHAT_LANGUAGE_WARNING:") == true 
    val languageWarningText = thread.error?.removePrefix("CHAT_LANGUAGE_WARNING:")?.trim().orEmpty() 
    val isPermanentChatBan = thread.error?.startsWith("CHAT_PERMANENTLY_BANNED:") == true || thread.error?.startsWith("DEVICE_POLICY_BANNED:") == true
    var showResetConfirmation by remember(stateKey) { mutableStateOf(false) }
    var openingDraft by remember(stateKey) { mutableStateOf("") }
    var messageDraft by remember(stateKey) { mutableStateOf("") }
    var showChatBlockConfirmation by remember(stateKey) { mutableStateOf(false) }
    var showChatReportDialog by remember(stateKey) { mutableStateOf(false) }
    var reportReason by remember(stateKey) { mutableStateOf("") }
    var pendingSentDraft by remember(stateKey) { mutableStateOf<String?>(null) }
    var pendingSentMessageIds by remember(stateKey) { mutableStateOf<Set<String>>(emptySet()) }
    val messageListState = remember(stateKey, thread.conversationId) { LazyListState() }
    val latest = thread.latestRequest
    val accepted = thread.hasAcceptedRequest
    val isChatClosed = thread.status?.startsWith("Chat closed.") == true || thread.status?.startsWith("Chat blocked.") == true
    val myRole = if (isOwner) "owner" else "recipient"
    LaunchedEffect(latest?.requestId, latest?.status) {
        if (latest?.status == "pending" || latest?.status == "accepted") openingDraft = ""
    }
    LaunchedEffect(thread.messages, thread.reviewQueue) {
        val pending = pendingSentDraft ?: return@LaunchedEffect
        val delivered = (thread.messages + thread.reviewQueue).any { message ->
            message.messageId !in pendingSentMessageIds &&
                message.senderRole == myRole &&
                message.body == pending
        }
        if (delivered) {
            messageDraft = ""
            pendingSentDraft = null
            pendingSentMessageIds = emptySet()
        }
    }
    LaunchedEffect(thread.messages.size) {
        if (thread.messages.isNotEmpty()) {
            messageListState.animateScrollToItem(thread.messages.lastIndex)
        }
    }
    val otherOnline = if (isOwner) {
        thread.presence?.recipientOnline == true
    } else {
        thread.presence?.ownerOnline == true
    }

    EditorialCard(modifier = modifier, fillHeight = true) {
        if (showHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FolioInitialsAvatar(displayName = title, size = 42.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = onRefresh, enabled = !thread.isBusy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh")
                }
            }
        }

        if (thread.isBusy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Updating chat…", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(8.dp))
        }
        thread.error?.takeUnless { isLanguageWarning }?.let {
            BannerNotice(message = it.removePrefix("CHAT_PERMANENTLY_BANNED:").removePrefix("DEVICE_POLICY_BANNED:").trim(), isError = true)
            Spacer(Modifier.height(8.dp))
        }
        thread.status?.let {
            BannerNotice(message = it, isError = false)
            Spacer(Modifier.height(8.dp))
        }
        if (isOwner && isPermanentChatBan && onResetLanguageBan != null) {
            OutlinedButton(
                onClick = { showResetConfirmation = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Review and restore chat access") }
        }
        if (showResetConfirmation) {
            AlertDialog(
                onDismissRequest = { showResetConfirmation = false },
                title = { Text("Review FolioVault device ban?") },
                text = { Text("This clears the registered device-key ban and linked language-filter strikes. Recipient PDF and chat access using this key can be restored across grants. Review the case first.") },
                confirmButton = {
                    Button(onClick = {
                        showResetConfirmation = false
                        onResetLanguageBan?.invoke()
                    }) { Text("Restore FolioVault access") }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirmation = false }) { Text("Cancel") }
                },
            )
        }
        if (isLanguageWarning && !warningDismissed) {
            AlertDialog(
                onDismissRequest = { warningDismissed = true },
                title = { Text("ভাষা সতর্কতা / Language warning") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isOwner) {
                            Text("আপনার মেসেজে অনুপযুক্ত ভাষা শনাক্ত হয়েছে। মেসেজটি পাঠানো হয়নি। আবার এমন হলে এই recipient grant-এর chat access স্থায়ীভাবে বন্ধ হবে।")
                        } else {
                            Text("আপনার মেসেজে অনুপযুক্ত ভাষা শনাক্ত হয়েছে। মেসেজটি পাঠানো হয়নি। এটি প্রথম সতর্কতা। আবার এমন হলে এই registered key-এর FolioVault Recipient access—PDF ও chat-সহ—Owner review/reset না করা পর্যন্ত স্থায়ীভাবে বন্ধ হবে।")
                        }
                        Text("হাদিস: “যে আল্লাহ ও শেষ দিনের প্রতি ঈমান রাখে, সে যেন ভালো কথা বলে অথবা নীরব থাকে।” — সহিহ বুখারি ৬০১৮")
                        Text(languageWarningText, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    Button(onClick = { warningDismissed = true }) { Text("বুঝেছি / OK") }
                },
            )
        }

        when {
            latest == null && !isOwner -> {
                Text("Start a secure text-chat request to FolioVault Owner.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = openingDraft,
                    onValueChange = { openingDraft = it.take(2000) },
                    label = { Text("Opening message") },
                    modifier = Modifier.fillMaxWidth().testTag("recipient_chat_opening_message"),
                    supportingText = { Text("${openingDraft.length}/2000") },
                    minLines = 2,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onStartRequest?.invoke(openingDraft.trim())
                    },
                    enabled = !thread.isBusy && openingDraft.isNotBlank() && onStartRequest != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Request Private Chat") }
            }
            latest == null -> {
                Text("No chat request from this Recipient yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            latest.status == "pending" && isOwner -> {
                SecurityStatusPill(label = "Recipient Chat Request", tone = PillTone.COBALT)
                Spacer(Modifier.height(6.dp))
                Text(latest.initialMessage, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onDecideRequest?.invoke(latest.requestId, true) },
                        enabled = !thread.isBusy && onDecideRequest != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Accept") }
                    OutlinedButton(
                        onClick = { onDecideRequest?.invoke(latest.requestId, false) },
                        enabled = !thread.isBusy && onDecideRequest != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Reject") }
                }
            }
            latest.status == "pending" -> {
                SecurityStatusPill(label = "Waiting for Owner", tone = PillTone.AMBER)
                Spacer(Modifier.height(6.dp))
                Text("Your request is waiting for Owner approval.", style = MaterialTheme.typography.bodyMedium)
            }
            latest.status == "rejected" && !isOwner -> {
                SecurityStatusPill(label = "Request Declined", tone = PillTone.CRIMSON)
                Text("The Owner declined this chat request.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = openingDraft,
                    onValueChange = { openingDraft = it.take(2000) },
                    label = { Text("New opening message") },
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text("${openingDraft.length}/2000") },
                    minLines = 2,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        // Keep the user's draft until the server confirms the request by
                        // returning a pending/accepted request state.
                        onStartRequest?.invoke(openingDraft.trim())
                    },
                    enabled = !thread.isBusy && openingDraft.isNotBlank() && onStartRequest != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send New Request") }
            }
            latest.status == "rejected" -> {
                SecurityStatusPill(label = "Request Declined", tone = PillTone.CRIMSON)
                Text("The Recipient's chat request was declined.", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (accepted) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isOwner) {
                    OutlinedButton(
                        onClick = { showChatBlockConfirmation = true },
                        enabled = !thread.isBusy && onBlockChat != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Close Chat") }
                    TextButton(
                        onClick = { onReopenChat?.invoke() },
                        enabled = !thread.isBusy && onReopenChat != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Reopen Chat") }
                } else {
                    OutlinedButton(
                        onClick = { showChatBlockConfirmation = true },
                        enabled = !thread.isBusy && onBlockChat != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Block Chat") }
                    TextButton(
                        onClick = { showChatReportDialog = true },
                        enabled = !thread.isBusy && onReportChat != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Report") }
                }
            }
            if (showChatBlockConfirmation) {
                AlertDialog(
                    onDismissRequest = { showChatBlockConfirmation = false },
                    title = { Text(if (isOwner) "Close this chat?" else "Block this chat?") },
                    text = {
                        Text(
                            if (isOwner) "Closing this chat stops further messages for this grant. The PDF grant and protected document access remain unchanged. You can reopen the chat later."
                            else "Blocking closes this grant's chat and notifies the Owner. It does not revoke or change your PDF access.",
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showChatBlockConfirmation = false
                                onBlockChat?.invoke()
                            },
                            modifier = Modifier.testTag("confirm_chat_block"),
                        ) { Text(if (isOwner) "Close Chat" else "Block Chat", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showChatBlockConfirmation = false }) { Text("Cancel") }
                    },
                )
            }
            if (showChatReportDialog) {
                AlertDialog(
                    onDismissRequest = { showChatReportDialog = false },
                    title = { Text("Report this chat") },
                    text = {
                        OutlinedTextField(
                            value = reportReason,
                            onValueChange = { reportReason = it.take(500) },
                            label = { Text("Reason (5–500 characters)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showChatReportDialog = false
                                onReportChat?.invoke(reportReason.trim())
                                reportReason = ""
                            },
                            enabled = reportReason.trim().length >= 5 && onReportChat != null,
                        ) { Text("Send Report") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showChatReportDialog = false }) { Text("Cancel") }
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SecurityStatusPill(
                    label = if (otherOnline) "Online" else "Offline",
                    tone = if (otherOnline) PillTone.EMERALD else PillTone.AMBER,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (otherOnline) "Other participant is active" else "Other participant is not currently active",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .testTag("chat_message_area"),
            ) {
                if (thread.messages.isEmpty()) {
                    Text(
                        "No approved messages yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    LazyColumn(
                        state = messageListState,
                        modifier = Modifier.fillMaxSize().testTag("chat_message_history"),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(thread.messages, key = { it.messageId }) { message ->
                            MessageLine(message = message, myRole = myRole)
                        }
                    }
                }
            }

            if (thread.reviewQueue.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("Messages awaiting your review", style = MaterialTheme.typography.titleSmall)
                thread.reviewQueue.forEach { message ->
                    ReviewMessageLine(
                        message = message,
                        isBusy = thread.isBusy,
                        onReview = { messageId, approve -> onReviewMessage?.invoke(messageId, approve) },
                    )
                }
            }

            if (accepted && !isPermanentChatBan && !isChatClosed && onSendMessage != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { messageDraft = it.take(2000) },
                        label = { Text("Write a message") },
                        modifier = Modifier.weight(1f).testTag("chat_message_input"),
                        supportingText = { Text("${messageDraft.length}/2000") },
                        trailingIcon = {
                            if (messageDraft.isNotEmpty()) {
                                TextButton(onClick = { messageDraft = "" }) { Text("Clear") }
                            }
                        },
                        minLines = 1,
                        maxLines = 4,
                    )
                    Button(
                        onClick = {
                            val submitted = messageDraft.trim()
                            pendingSentDraft = submitted
                            pendingSentMessageIds = (thread.messages + thread.reviewQueue).map { it.messageId }.toSet()
                            onSendMessage.invoke(submitted)
                        },
                        enabled = !thread.isBusy && messageDraft.isNotBlank(),
                        modifier = Modifier.height(56.dp).testTag("chat_send_message_button"),
                    ) { Text("Send Message") }
                }
            }



        }
    }
}

@Composable
private fun MessageLine(
    message: ChatMessageDto,
    myRole: String,
) {
    val isMine = message.senderRole == myRole
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomEnd = if (isMine) 5.dp else 18.dp,
                bottomStart = if (isMine) 18.dp else 5.dp,
            ),
            color = (if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                .copy(alpha = 0.82f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = if (isMine) 0.10f else 0.16f),
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isMine) 0.24f else 0.12f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                    ),
                ),
            ),
            tonalElevation = 0.dp,
            shadowElevation = if (isMine) 2.dp else 1.dp,
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.08f),
                                Color.Transparent,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.035f),
                            ),
                        ),
                    )
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!isMine) {
                    Text(
                        message.senderLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    message.body ?: "Message unavailable",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    val status = when {
                        isMine && message.readAt != null -> "Seen"
                        message.moderationStatus == "pending_review" -> "Pending review"
                        message.moderationStatus == "rejected" -> "Rejected"
                        else -> null
                    }
                    Text(
                        formatChatTimestamp(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    status?.let {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            it,
                            modifier = Modifier.testTag("chat_message_status"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (it == "Rejected") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun formatChatTimestamp(raw: String): String {
    return try {
        java.time.Instant.parse(raw)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
    } catch (_: Exception) {
        raw.substringAfter("T", raw).take(5).ifBlank { raw.take(16) }
    }
}

@Composable
private fun ReviewMessageLine(
    message: ChatMessageDto,
    isBusy: Boolean,
    onReview: (String, Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(message.senderLabel, style = MaterialTheme.typography.labelMedium)
        Text(message.body ?: "Message unavailable", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onReview(message.messageId, true) }, enabled = !isBusy, modifier = Modifier.weight(1f).testTag("chat_review_approve_${message.messageId}")) {
                Text("Approve")
            }
            OutlinedButton(onClick = { onReview(message.messageId, false) }, enabled = !isBusy, modifier = Modifier.weight(1f).testTag("chat_review_reject_${message.messageId}")) {
                Text("Reject")
            }
        }
    }
}
