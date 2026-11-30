package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessageDto
import com.example.ui.viewmodel.ChatThreadUiState
import com.example.ui.theme.CrimsonAlert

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
    aiSuggestions: List<String> = emptyList(),
    isAiBusy: Boolean = false,
    aiError: String? = null,
    onAiAssist: ((String, String, String?) -> Unit)? = null,
    onClearAi: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var openingDraft by remember(title) { mutableStateOf("") }
    var messageDraft by remember(title) { mutableStateOf("") }
    var showAiConsent by remember(title) { mutableStateOf(false) }
    var pendingAiOperation by remember(title) { mutableStateOf<String?>(null) }
    var pendingAiLanguage by remember(title) { mutableStateOf<String?>(null) }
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
        thread.error?.let {
            BannerNotice(message = it, isError = true)
            Spacer(Modifier.height(8.dp))
        }

        when {
            latest == null && isOwner -> {
                Text("Start a secure text-chat request for this recipient.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = openingDraft,
                    onValueChange = { openingDraft = it.take(2000) },
                    label = { Text("Opening message") },
                    modifier = Modifier.fillMaxWidth().testTag("owner_chat_opening_message"),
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
                ) { Text("Send Chat Request") }
            }
            latest == null -> {
                Text("No chat request from the Owner yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            latest.status == "pending" && !isOwner -> {
                SecurityStatusPill(label = "Chat Request", tone = PillTone.COBALT)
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
            latest.status == "pending" && isOwner -> {
                SecurityStatusPill(label = "Waiting for Recipient", tone = PillTone.AMBER)
                Spacer(Modifier.height(6.dp))
                Text(latest.initialMessage, style = MaterialTheme.typography.bodyMedium)
            }
            latest.status == "rejected" && !accepted && isOwner -> {
                SecurityStatusPill(label = "Request Declined", tone = PillTone.CRIMSON)
                Text("The Recipient declined this chat request.", style = MaterialTheme.typography.bodySmall)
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
                ) { Text("Send New Request") }
            }
            latest.status == "rejected" && !accepted -> {
                SecurityStatusPill(label = "Request Declined", tone = PillTone.CRIMSON)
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

            if (onAiAssist != null) {
                Spacer(Modifier.height(8.dp))
                Text("AI writing tools", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingAiOperation = "correct"
                            pendingAiLanguage = null
                            showAiConsent = true
                        },
                        enabled = !isAiBusy && messageDraft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) { Text("Correct") }
                    OutlinedButton(
                        onClick = {
                            pendingAiOperation = "improve"
                            pendingAiLanguage = null
                            showAiConsent = true
                        },
                        enabled = !isAiBusy && messageDraft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) { Text("Improve") }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingAiOperation = "translate"
                            pendingAiLanguage = "English"
                            showAiConsent = true
                        },
                        enabled = !isAiBusy && messageDraft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) { Text("Translate to English") }
                    OutlinedButton(
                        onClick = {
                            pendingAiOperation = "translate"
                            pendingAiLanguage = "Bengali"
                            showAiConsent = true
                        },
                        enabled = !isAiBusy && messageDraft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) { Text("বাংলায় অনুবাদ") }
                }
                OutlinedButton(
                    onClick = {
                        pendingAiOperation = "suggest_reply"
                        pendingAiLanguage = null
                        showAiConsent = true
                    },
                    enabled = !isAiBusy && thread.messages.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Suggest a reply") }

                if (isAiBusy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Preparing AI suggestions…", style = MaterialTheme.typography.labelSmall)
                    }
                }
                aiError?.let {
                    BannerNotice(message = it, isError = true)
                }
                aiSuggestions.forEachIndexed { index, suggestion ->
                    EditorialCard {
                        Text("AI suggestion ${index + 1}", style = MaterialTheme.typography.labelMedium)
                        Text(suggestion, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    messageDraft = suggestion
                                    onClearAi()
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Use in draft") }
                            TextButton(onClick = onClearAi) { Text("Dismiss") }
                        }
                    }
                }
            }

            if (showAiConsent && pendingAiOperation != null) {
                AlertDialog(
                    onDismissRequest = {
                        showAiConsent = false
                        pendingAiOperation = null
                    },
                    title = { Text("Send text to Google Gemini?") },
                    text = {
                        Text(
                            "FolioVault will send your draft, or up to 8 approved chat messages for reply ideas, to Google Gemini. Google’s free API tier may use submitted content to improve its products. Do not include passwords, confidential document details, or sensitive personal information. The result is only a draft; nothing is sent automatically."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val operation = pendingAiOperation ?: return@TextButton
                                onAiAssist?.invoke(
                                    operation,
                                    if (operation == "suggest_reply") "" else messageDraft.trim(),
                                    pendingAiLanguage,
                                )
                                showAiConsent = false
                                pendingAiOperation = null
                            },
                        ) { Text("Continue") }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showAiConsent = false
                                pendingAiOperation = null
                            },
                        ) { Text("Cancel") }
                    },
                )
            }
        }
    }
}

@Composable
private fun MessageLine(
    message: ChatMessageDto,
    myRole: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(message.senderLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(message.body ?: "Message unavailable", style = MaterialTheme.typography.bodyMedium)
        val status = when {
            message.senderRole == myRole && message.readAt != null -> "Seen"
            message.moderationStatus == "pending_review" -> "Pending review"
            message.moderationStatus == "rejected" -> "Rejected"
            else -> null
        }
        status?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = if (it == "Rejected") CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
