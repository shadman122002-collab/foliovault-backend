package com.example.ui.experience.recipient

import com.example.ui.experience.shared.formatFolioTimestamp
import com.example.ui.experience.shared.formatFolioChatModerationStatus
import com.example.ui.experience.shared.formatFolioChatModerationReason

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.security.PersistedDeviceBinding
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceContentGroup
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import java.util.Locale

/** Recipient chat is selected by an actual local grant because there is no global Recipient inbox API. */
@Composable
fun FolioRecipientChatPicker(
    bindings: List<PersistedDeviceBinding>,
    selectedDeviceId: String?,
    onSelect: (PersistedDeviceBinding) -> Unit,
    busy: Boolean = false,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filteredBindings = remember(bindings, searchQuery) {
        val term = searchQuery.trim().lowercase(Locale.ROOT)
        if (term.isEmpty()) bindings
        else bindings.filter { binding ->
            binding.documentTitle.lowercase(Locale.ROOT).contains(term) ||
                binding.recipientLabel.lowercase(Locale.ROOT).contains(term) ||
                binding.ownerNote.lowercase(Locale.ROOT).contains(term) ||
                binding.activationRef.lowercase(Locale.ROOT).contains(term) ||
                binding.keyFingerprint.lowercase(Locale.ROOT).contains(term)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        TextButton(onClick = onBack) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = null)
            Spacer(Modifier.size(FolioExperienceSpace.Xs))
            Text("Back")
        }
        FolioExperienceSectionHeading(
            title = "Messages",
            supportingText = "Choose the document grant whose Owner conversation you want to open.",
        )
        if (bindings.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search document conversations") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            )
        }
        when {
            bindings.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No document grants",
                detail = "A document must be activated on this device before a conversation can be opened.",
            )
            filteredBindings.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No matching conversations",
                detail = "Try a document title, Recipient label, activation reference or key fingerprint.",
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = FolioExperienceSpace.Lg),
                verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
            ) {
                items(filteredBindings, key = { it.deviceId }) { binding ->
                    val selected = binding.deviceId == selectedDeviceId
                    FolioG3ContentSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy, role = Role.Button) { onSelect(binding) }
                            .semantics { this.selected = selected },
                        contentPadding = PaddingValues(FolioExperienceSpace.Md),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
                            Spacer(Modifier.size(FolioExperienceSpace.Sm))
                            Column(Modifier.weight(1f)) {
                                Text(binding.documentTitle, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                                Text(binding.recipientLabel, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
                            }
                            if (selected) {
                                Text("Selected", style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = FolioExperienceColors.BlueCoreDeep)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FolioRecipientConversationScreen(
    binding: PersistedDeviceBinding,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openingMessage by rememberSaveable(binding.deviceId) { mutableStateOf("") }
    var draft by rememberSaveable(binding.deviceId) { mutableStateOf("") }
    val timeline = state.chatTimeline?.takeIf { state.chatBindingDeviceId == binding.deviceId }
    val messageListState = rememberLazyListState()
    val isOpenOwnerRequest = timeline?.requests.orEmpty().any {
        it.senderRole.equals("owner", ignoreCase = true) && it.status.equals("pending", ignoreCase = true)
    }
    val latestRequestWasRecipientSent = timeline?.requests?.firstOrNull()
        ?.senderRole.equals("recipient", ignoreCase = true)
    val conversationAccepted = timeline?.requestStatus.equals("accepted", ignoreCase = true) ||
        timeline?.requests.orEmpty().any { it.status.equals("accepted", ignoreCase = true) }

    LaunchedEffect(binding.deviceId) {
        viewModel.loadChatTimeline(binding)
    }
    LaunchedEffect(timeline?.messages?.size) {
        val count = timeline?.messages?.size ?: 0
        if (count > 0) messageListState.animateScrollToItem(count - 1)
    }
    LaunchedEffect(state.chatStatus) {
        if (
            state.chatStatus == "Chat request sent to the Owner." ||
            state.chatStatus?.startsWith("Request submitted.") == true
        ) {
            openingMessage = ""
        }
        if (state.chatStatus == "Message sent.") draft = ""
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Md),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        TextButton(onClick = onBack, enabled = !state.isChatBusy) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = null)
            Spacer(Modifier.size(FolioExperienceSpace.Xs))
            Text("Back to messages")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
        ) {
            FolioExperienceSectionHeading(
                title = binding.documentTitle,
                supportingText = "Conversation with the Owner for this device-bound grant.",
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { viewModel.loadChatTimeline(binding) },
                enabled = !state.isChatBusy,
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh conversation")
            }
        }

        when {
            state.isChatBusy && timeline == null -> FolioExperienceLoadingPanel(
                title = "Loading conversation",
                detail = "Retrieving the signed Recipient chat timeline.",
            )
            !state.chatError.isNullOrBlank() && timeline == null -> FolioExperienceErrorPanel(
                title = "Conversation could not be loaded",
                detail = state.chatError ?: "The current chat timeline is unavailable.",
                retryLabel = "Retry conversation",
                onRetry = { viewModel.loadChatTimeline(binding) },
            )
            timeline == null -> FolioExperienceEmptyPanel(
                title = "Conversation unavailable",
                detail = "Refresh the conversation to request its current status.",
                actionLabel = "Refresh",
                onAction = { viewModel.loadChatTimeline(binding) },
            )
            else -> {
                FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                    Text("Owner presence", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                    Text(
                        if (timeline.presence.ownerOnline) "Online" else "Not currently online",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = FolioExperienceColors.InkSecondary,
                    )
                    if (!timeline.presence.ownerOnline && timeline.presence.ownerLastActiveAt != null) {
                        Text(
                            "Last active: " + formatFolioTimestamp(timeline.presence.ownerLastActiveAt),
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = FolioExperienceColors.InkSecondary,
                        )
                    }
                    if (timeline.requestStatus != null) {
                        Text("Request status: " + timeline.requestStatus, color = FolioExperienceColors.InkSecondary)
                    }
                }

                if (isOpenOwnerRequest) {
                    FolioExperienceContentGroup(
                        title = "Owner request",
                        supportingText = "Review the Owner's request before the conversation becomes available.",
                    ) {
                        timeline.requests
                            .filter { it.senderRole.equals("owner", true) && it.status.equals("pending", true) }
                            .forEach { request ->
                                FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                                    Text("Pending request", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                                    if (request.initialMessage != null) {
                                        Text(request.initialMessage.body)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                                        Button(
                                            onClick = { viewModel.decideChatRequest(binding, request.id, true) },
                                            enabled = !state.isChatBusy,
                                            modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                                        ) { Text("Accept") }
                                        OutlinedButton(
                                            onClick = { viewModel.decideChatRequest(binding, request.id, false) },
                                            enabled = !state.isChatBusy,
                                            modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                                        ) { Text("Decline") }
                                    }
                                }
                            }
                    }
                } else if (timeline.requestStatus.equals("pending", true) && !conversationAccepted) {
                    FolioExperienceEmptyPanel(
                        title = "Waiting for the Owner",
                        detail = "Your chat request has been submitted. The Owner has not accepted it yet.",
                        actionLabel = "Refresh status",
                        onAction = { viewModel.loadChatTimeline(binding) },
                    )
                } else if (timeline.requestStatus.equals("rejected", true) && !conversationAccepted) {
                    FolioExperienceContentGroup(
                        title = "Request declined",
                        supportingText = if (latestRequestWasRecipientSent) {
                            "The Owner declined your previous request. You can submit another request if you still need to contact them."
                        } else {
                            "You declined the Owner's previous request. You can now send a new request when you need to contact them."
                        },
                    ) {
                        FolioExperienceMessage(
                            if (latestRequestWasRecipientSent) {
                                "The Owner declined your previous request. A new request will be reviewed separately."
                            } else {
                                "You declined the Owner's request. A new Recipient request will be reviewed separately."
                            },
                            FolioExperienceMessageKind.INFO,
                        )
                        OutlinedTextField(
                            value = openingMessage,
                            onValueChange = { openingMessage = it.take(2000) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("New opening message") },
                            minLines = 3,
                            maxLines = 5,
                            enabled = !state.isChatBusy,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        )
                        Button(
                            onClick = { viewModel.startChatRequest(binding, openingMessage.trim()) },
                            enabled = !state.isChatBusy && openingMessage.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                        ) {
                            Text(if (state.isChatBusy) "Sending request…" else "Send another request")
                        }
                    }
                } else if (!conversationAccepted && timeline.requests.isEmpty() && timeline.messages.isEmpty()) {
                    FolioExperienceContentGroup(
                        title = "Start a conversation",
                        supportingText = "Send a short request to the Owner. Messaging remains unavailable until the request is accepted.",
                    ) {
                        OutlinedTextField(
                            value = openingMessage,
                            onValueChange = { openingMessage = it.take(2000) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Opening message") },
                            minLines = 3,
                            maxLines = 5,
                            enabled = !state.isChatBusy,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        )
                        Button(
                            onClick = { viewModel.startChatRequest(binding, openingMessage.trim()) },
                            enabled = !state.isChatBusy && openingMessage.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                        ) {
                            Text(if (state.isChatBusy) "Sending request…" else "Send chat request")
                        }
                    }
                }

                if (timeline.messages.isNotEmpty()) {
                    FolioExperienceContentGroup(
                        title = "Conversation",
                        supportingText = "Messages returned by the server in the current timeline.",
                        modifier = Modifier.weight(1f),
                    ) {
                        LazyColumn(
                            state = messageListState,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = FolioExperienceSpace.Md),
                            verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                        ) {
                            items(timeline.messages, key = { it.id }) { message ->
                                FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                                    Text(message.senderLabel, style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = FolioExperienceColors.BlueCoreDeep)
                                    Text(message.body, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
                                    val receipt = if (message.moderationStatus.equals("approved", true)) {
                                        if (message.senderRole.equals("recipient", true)) {
                                            if (message.readAt != null) "Read" else "Sent"
                                        } else {
                                            if (message.readAt != null) "Seen by you" else "Unread"
                                        }
                                    } else {
                                        null
                                    }
                                    Text(
                                        listOfNotNull(
                                            formatFolioTimestamp(message.createdAt),
                                            formatFolioChatModerationStatus(message.moderationStatus),
                                            receipt,
                                        ).joinToString(" · "),
                                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                        color = FolioExperienceColors.InkSecondary,
                                    )
                                    if (!message.moderationReason.isNullOrBlank()) {
                                        Text(formatFolioChatModerationReason(message.moderationReason).orEmpty(), style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = FolioExperienceColors.Warning)
                                    }
                                }
                            }
                        }
                    }
                }

                if (conversationAccepted) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(2000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Message the Owner") },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !state.isChatBusy,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Button(
                        onClick = { viewModel.sendChatMessage(binding, draft.trim()) },
                        enabled = !state.isChatBusy && draft.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Icon(Icons.Outlined.Send, contentDescription = null)
                        Spacer(Modifier.size(FolioExperienceSpace.Xs))
                        Text("Send message")
                    }
                }
            }
        }

        if (state.isChatBusy) {
            FolioExperienceMessage("Updating the signed chat request…", FolioExperienceMessageKind.INFO)
        }
        if (!state.chatError.isNullOrBlank()) {
            FolioExperienceMessage(state.chatError, FolioExperienceMessageKind.ERROR)
        }
        if (!state.chatStatus.isNullOrBlank()) {
            FolioExperienceMessage(state.chatStatus, FolioExperienceMessageKind.SUCCESS)
        }
    }
}
