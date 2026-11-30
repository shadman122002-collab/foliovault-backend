package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.data.ChatMessageDto
import com.example.ui.viewmodel.ChatThreadUiState

@Composable
fun ChatThreadCard(
    title: String,
    subtitle: String,
    thread: ChatThreadUiState,
    isOwner: Boolean,
    onRefresh: () -> Unit,
    onStartRequest: ((String) -> Unit)? = null,
    onDecideRequest: ((String, Boolean) -> Unit)? = null,
    onSendMessage: ((String) -> Unit)? = null,
    onReviewMessage: ((String, Boolean) -> Unit)? = null,
    onResetLanguageBan: (() -> Unit)? = null,
    onReportChat: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var warningDismissed by remember(thread.error) { mutableStateOf(false) } 
    val isLanguageWarning = thread.error?.startsWith("CHAT_LANGUAGE_WARNING:") == true 
    val languageWarningText = thread.error?.removePrefix("CHAT_LANGUAGE_WARNING:")?.trim().orEmpty() 
    val isPermanentChatBan = thread.error?.startsWith("CHAT_PERMANENTLY_BANNED:") == true || thread.error?.startsWith("DEVICE_POLICY_BANNED:") == true
    var showResetConfirmation by remember(title) { mutableStateOf(false) }
    var openingDraft by remember(title) { mutableStateOf("") }
    var messageDraft by remember(title) { mutableStateOf("") }
    var showReportDialog by remember(title) { mutableStateOf(false) }
    var reportReason by remember(title) { mutableStateOf("SPAM") }
    var reportDetails by remember(title) { mutableStateOf("") }
    val latest = thread.latestRequest
    val accepted = thread.hasAcceptedRequest
    val otherOnline = if (isOwner) {
        thread.presence?.recipientOnline == true
    } else {
        thread.presence?.ownerOnline == true
    }
    val myRole = if (isOwner) "owner" else "recipient"

    EditorialCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onRefresh, enabled = !thread.isBusy) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Refresh")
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
        thread.statusMessage?.let {
            BannerNotice(message = it, isError = false)
            Spacer(Modifier.height(8.dp))
        }
        thread.error?.takeUnless { isLanguageWarning }?.let {
            BannerNotice(message = it.removePrefix("CHAT_PERMANENTLY_BANNED:").removePrefix("DEVICE_POLICY_BANNED:").trim(), isError = true)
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
            latest == null && isOwner -> {
                Text(
                    "No chat request from the Recipient yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            latest == null -> {
                Text(
                    "Send a private chat request to FolioVault Owner for this document.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = openingDraft,
                    onValueChange = { openingDraft = it.take(2000) },
                    label = { Text("Opening message") },
                    modifier = Modifier.fillMaxWidth().testTag("recipient_chat_opening_message"),
                    minLines = 2,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onStartRequest?.invoke(openingDraft.trim())
                        openingDraft = ""
                    },
                    enabled = !thread.isBusy && openingDraft.isNotBlank() && onStartRequest != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Request Private Chat") }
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
                    ) { Text("Approve") }
                    OutlinedButton(
                        onClick = { onDecideRequest?.invoke(latest.requestId, false) },
                        enabled = !thread.isBusy && onDecideRequest != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Reject") }
                }
            }
            latest.status == "pending" -> {
                SecurityStatusPill(label = "Waiting for Owner Approval", tone = PillTone.AMBER)
                Spacer(Modifier.height(6.dp))
                Text(latest.initialMessage, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Your request is pending. Chat access starts only after Owner approval.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            latest.status == "rejected" && !accepted && !isOwner -> {
                SecurityStatusPill(label = "Request Rejected", tone = PillTone.CRIMSON)
                Text("The Owner did not approve this chat request.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = openingDraft,
                    onValueChange = { openingDraft = it.take(2000) },
                    label = { Text("New opening message") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onStartRequest?.invoke(openingDraft.trim())
                        openingDraft = ""
                    },
                    enabled = !thread.isBusy && openingDraft.isNotBlank() && onStartRequest != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Request Again") }
            }
            latest.status == "rejected" && !accepted -> {
                SecurityStatusPill(label = "Request Rejected", tone = PillTone.CRIMSON)
                Text("The Recipient's request was rejected.", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (accepted) {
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

            if (!isOwner && onReportChat != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showReportDialog = true },
                    enabled = !thread.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Report this chat") }
            }

            if (thread.messages.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("No approved messages yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Spacer(Modifier.height(8.dp))
                thread.messages.forEach { message ->
                    MessageLine(message = message, myRole = myRole)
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
                        onReview = { approve -> onReviewMessage?.invoke(message.messageId, approve) },
                    )
                }
            }

            if (onSendMessage != null) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { messageDraft = it.take(2000) },
                    label = { Text("Write a message") },
                    modifier = Modifier.fillMaxWidth().testTag("chat_message_input"),
                    minLines = 1,
                    maxLines = 4,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSendMessage.invoke(messageDraft.trim())
                        messageDraft = ""
                    },
                    enabled = !thread.isBusy && messageDraft.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("chat_send_message_button"),
                ) { Text("Send Message") }
            }

            Text("AI writing assistance is not enabled in this build.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        }

        if (showReportDialog && !isOwner && onReportChat != null) {
            AlertDialog(
                onDismissRequest = { showReportDialog = false },
                title = { Text("Report private chat") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            "SPAM" to "Spam",
                            "HARASSMENT" to "Harassment",
                            "INAPPROPRIATE_CONTENT" to "Inappropriate content",
                            "OTHER" to "Other",
                        ).forEach { (value, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { reportReason = value },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = reportReason == value,
                                    onClick = { reportReason = value },
                                )
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        OutlinedTextField(
                            value = reportDetails,
                            onValueChange = { reportDetails = it.take(500) },
                            label = { Text("Additional details (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4,
                        )
                        Text("The Owner can review this report and close this chat without changing your PDF access.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showReportDialog = false
                            onReportChat(reportReason, reportDetails.trim())
                            reportDetails = ""
                        },
                        enabled = !thread.isBusy,
                    ) { Text("Submit report") }
                },
                dismissButton = {
                    TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
                },
            )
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
            color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 1.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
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
                        !isMine -> null
                        message.moderationStatus == "pending_review" -> "Pending review"
                        message.moderationStatus == "rejected" -> "Rejected"
                        message.readAt != null -> "Seen"
                        message.deliveredAt != null -> "Delivered"
                        else -> "Sent"
                    }
                    Text(
                        listOfNotNull(formatChatTimestamp(message.createdAt), status).joinToString("  •  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (status == "Rejected") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
    onReview: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(message.senderLabel, style = MaterialTheme.typography.labelMedium)
        Text(message.body ?: "Message unavailable", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onReview(true) }, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                Text("Approve")
            }
            OutlinedButton(onClick = { onReview(false) }, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                Text("Reject")
            }
        }
    }
}
