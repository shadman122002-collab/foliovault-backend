package com.example.ui.experience.owner

import com.example.ui.experience.shared.formatFolioTimestamp
import com.example.ui.experience.shared.formatFolioChatModerationStatus
import com.example.ui.experience.shared.formatFolioChatModerationReason

import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.experience.design.FolioExperienceCorners
import com.example.ui.experience.design.FolioExperienceElevation
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.ChatConversationItemDto
import com.example.data.OwnerDocumentItemDto
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceEmptyPanel
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.viewmodel.OwnerUiState
import java.util.Locale
import com.example.ui.viewmodel.OwnerViewModel

@Composable
private fun FolioOwnerChatSaveablePane(
    stateHolder: SaveableStateHolder,
    key: String,
    content: @Composable () -> Unit,
) {
    stateHolder.SaveableStateProvider(key, content)
}

@Composable
fun FolioOwnerChatScreen(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    documents: List<OwnerDocumentItemDto>,
    hasSeparatingFold: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showNewRequest by rememberSaveable { mutableStateOf(false) }
    var selectedGrantId by rememberSaveable { mutableStateOf("") }
    var openingMessage by rememberSaveable(selectedGrantId) { mutableStateOf("") }
    val chatPaneStateHolder = rememberSaveableStateHolder()

    val eligibleDevices = remember(documents) {
        documents
            .filter { it.isEnabled }
            .flatMap { document ->
                document.boundDevices
                    .filterNot { it.isRevoked }
                    .map { device -> Triple(device.deviceId, device.deviceLabel, document.title) }
            }
    }

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated && state.chatConversations.isEmpty() && state.selectedChatConversationId == null) {
            viewModel.refreshChatInbox()
        }
    }

    LaunchedEffect(state.chatStatus) {
        if (state.chatStatus?.startsWith("Request sent.") == true) {
            openingMessage = ""
            showNewRequest = false
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(FolioExperienceSpace.CompactPageGutter),
    ) {
        val expanded = !hasSeparatingFold && maxWidth >= 680.dp && maxHeight >= 640.dp
        if (expanded) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
            ) {
                FolioOwnerChatSaveablePane(chatPaneStateHolder, "owner:chat:inbox") {
                    FolioOwnerChatInboxPane(
                        state = state,
                        viewModel = viewModel,
                        onNewRequest = { showNewRequest = true },
                        modifier = Modifier.weight(0.86f).fillMaxHeight().semantics { paneTitle = "Owner conversations" },
                    )
                }
                FolioOwnerChatSaveablePane(
                    chatPaneStateHolder,
                    "owner:chat:thread:" + state.selectedChatConversationId.orEmpty(),
                ) {
                    FolioOwnerChatThreadPane(
                        state = state,
                        viewModel = viewModel,
                        onBack = viewModel::clearSelectedChat,
                        modifier = Modifier.weight(1.14f).fillMaxHeight().semantics { paneTitle = "Owner conversation" },
                    )
                }
            }
        } else {
            if (state.selectedChatConversationId == null) {
                FolioOwnerChatSaveablePane(chatPaneStateHolder, "owner:chat:inbox") {
                    FolioOwnerChatInboxPane(
                        state = state,
                        viewModel = viewModel,
                        onNewRequest = { showNewRequest = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                FolioOwnerChatSaveablePane(
                    chatPaneStateHolder,
                    "owner:chat:thread:" + state.selectedChatConversationId.orEmpty(),
                ) {
                    FolioOwnerChatThreadPane(
                        state = state,
                        viewModel = viewModel,
                        onBack = viewModel::clearSelectedChat,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    if (showNewRequest) {
        if (eligibleDevices.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showNewRequest = false },
                shape = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
                containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.96f),
                titleContentColor = FolioExperienceColors.InkPrimary,
                textContentColor = FolioExperienceColors.InkSecondary,
                tonalElevation = FolioExperienceElevation.Transient,
                title = { Text("No eligible devices") },
                text = { Text("A new chat request can only target an active device bound to an enabled document.") },
                confirmButton = {
                    TextButton(onClick = { showNewRequest = false }) { Text("Done") }
                },
            )
        } else {
            val selectedTarget = eligibleDevices.firstOrNull { it.first == selectedGrantId } ?: eligibleDevices.first()
            AlertDialog(
                onDismissRequest = { if (!state.isChatBusy) showNewRequest = false },
                shape = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
                containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.96f),
                titleContentColor = FolioExperienceColors.InkPrimary,
                textContentColor = FolioExperienceColors.InkSecondary,
                tonalElevation = FolioExperienceElevation.Transient,
                title = { Text("Start a conversation") },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
                    ) {
                        Text("Choose an actual bound Recipient device.")
                        var menuOpen by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { menuOpen = true },
                                enabled = !state.isChatBusy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(selectedTarget.third + " · " + selectedTarget.second)
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                shape = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
                                containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.96f),
                                tonalElevation = FolioExperienceElevation.Transient,
                            ) {
                                eligibleDevices.forEach { target ->
                                    DropdownMenuItem(
                                        text = { Text(target.third + " · " + target.second) },
                                        onClick = {
                                            selectedGrantId = target.first
                                            menuOpen = false
                                        },
                                    )
                                }
                            }
                        }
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
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.createChatRequest(selectedTarget.first, openingMessage.trim())
                        },
                        enabled = !state.isChatBusy && openingMessage.isNotBlank(),
                    ) {
                        Text(if (state.isChatBusy) "Sending…" else "Send request")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNewRequest = false }, enabled = !state.isChatBusy) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

@Composable
private fun FolioOwnerChatInboxPane(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onNewRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filteredConversations = remember(state.chatConversations, searchQuery) {
        val term = searchQuery.trim().lowercase(Locale.ROOT)
        if (term.isEmpty()) state.chatConversations
        else state.chatConversations.filter { conversation ->
            conversation.documentTitle.lowercase(Locale.ROOT).contains(term) ||
                conversation.recipientLabel.lowercase(Locale.ROOT).contains(term) ||
                conversation.lastMessage?.body.orEmpty().lowercase(Locale.ROOT).contains(term) ||
                conversation.status.lowercase(Locale.ROOT).contains(term)
        }
    }

    Column(
        modifier = modifier.imePadding(),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        FolioExperienceSectionHeading(
            title = "Messages",
            supportingText = "Conversations returned by the Owner chat API.",
            trailing = {
                TextButton(onClick = viewModel::refreshChatInbox, enabled = !state.isChatBusy) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh messages")
                }
            },
        )
        Button(
            onClick = onNewRequest,
            enabled = !state.isChatBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
        ) {
            Text("New conversation")
        }
        if (state.chatConversations.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search loaded conversations") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            )
        }

        when {
            state.isChatBusy && state.chatConversations.isEmpty() -> FolioExperienceLoadingPanel(
                title = "Loading inbox",
                detail = "Fetching the current server-side conversation list.",
            )
            !state.chatError.isNullOrBlank() && state.chatConversations.isEmpty() -> FolioExperienceErrorPanel(
                title = "Inbox could not be loaded",
                detail = state.chatError,
                retryLabel = "Refresh inbox",
                onRetry = viewModel::refreshChatInbox,
            )
            state.chatConversations.isEmpty() -> FolioExperienceEmptyPanel(
                title = "No conversations",
                detail = "Start a request for an active Recipient device bound to one of your enabled documents.",
                actionLabel = "New conversation",
                onAction = onNewRequest,
            )
            filteredConversations.isEmpty() && searchQuery.isNotBlank() -> FolioExperienceEmptyPanel(
                title = "No matching conversations",
                detail = "Try a document title, Recipient label, recent message or conversation status.",
            )
            else -> {
                if (!state.chatError.isNullOrBlank()) {
                    FolioExperienceMessage(state.chatError, FolioExperienceMessageKind.WARNING)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = FolioExperienceSpace.Lg),
                    verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                ) {
                    items(filteredConversations, key = { it.id }) { conversation ->
                        FolioOwnerConversationRow(
                            conversation = conversation,
                            selected = conversation.id == state.selectedChatConversationId,
                            enabled = !state.isChatBusy,
                            onClick = { viewModel.openChatConversation(conversation.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolioOwnerConversationRow(
    conversation: ChatConversationItemDto,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FolioG3ContentSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected },
        contentPadding = PaddingValues(FolioExperienceSpace.Md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = FolioExperienceColors.BlueCoreDeep)
            Spacer(Modifier.size(FolioExperienceSpace.Sm))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(conversation.documentTitle, style = MaterialTheme.typography.titleMedium)
                Text(conversation.recipientLabel, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary)
            }
            if (selected) {
                Text("Open", style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.BlueCoreDeep)
            }
        }
        Text(
            conversation.lastMessage?.body ?: conversation.status,
            style = MaterialTheme.typography.bodyMedium,
            color = FolioExperienceColors.InkSecondary,
            maxLines = 2,
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(formatFolioTimestamp(conversation.updatedAt), style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkTertiary)
            if (conversation.unreadCount > 0) {
                Text(
                    conversation.unreadCount.toString() + " unread",
                    style = MaterialTheme.typography.labelMedium,
                    color = FolioExperienceColors.BlueCoreDeep,
                )
            }
        }
    }
}

@Composable
private fun FolioOwnerChatThreadPane(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable(state.selectedChatConversationId) { mutableStateOf("") }
    val timeline = state.selectedChatTimeline
    val messageListState = rememberLazyListState()
    val selectedConversation = state.chatConversations.firstOrNull { it.id == state.selectedChatConversationId }

    LaunchedEffect(timeline?.messages?.size) {
        val count = timeline?.messages?.size ?: 0
        if (count > 0) messageListState.animateScrollToItem(count - 1)
    }
    val conversationAccepted = timeline?.requestStatus.equals("accepted", true) ||
        timeline?.requests.orEmpty().any { it.status.equals("accepted", true) }
    val pendingRecipientRequests = timeline?.requests.orEmpty().filter {
        it.senderRole.equals("recipient", true) && it.status.equals("pending", true)
    }
    val ownerRequestPending = timeline?.requests.orEmpty().any {
        it.senderRole.equals("owner", true) && it.status.equals("pending", true)
    }

    LaunchedEffect(state.chatStatus) {
        if (state.chatStatus == "Message sent.") draft = ""
    }

    Column(
        modifier = modifier.imePadding(),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            FolioExperienceSectionHeading(
                title = selectedConversation?.documentTitle ?: "Conversation",
                supportingText = selectedConversation?.recipientLabel ?: "Select an inbox conversation.",
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { state.selectedChatConversationId?.let(viewModel::openChatConversation) },
                enabled = !state.isChatBusy && state.selectedChatConversationId != null,
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh conversation")
            }
            TextButton(onClick = onBack, enabled = !state.isChatBusy) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                Text("Back")
            }
        }

        when {
            state.selectedChatConversationId == null -> FolioExperienceEmptyPanel(
                title = "Choose a conversation",
                detail = "Select a server-side conversation from the inbox to view its requests and messages.",
            )
            state.isChatBusy && timeline == null -> FolioExperienceLoadingPanel("Loading conversation")
            !state.chatError.isNullOrBlank() && timeline == null -> FolioExperienceErrorPanel(
                title = "Conversation could not be opened",
                detail = state.chatError,
                retryLabel = "Retry",
                onRetry = { viewModel.openChatConversation(state.selectedChatConversationId) },
            )
            timeline == null -> FolioExperienceEmptyPanel(
                title = "No timeline loaded",
                detail = "Refresh this conversation to retrieve the current server state.",
                actionLabel = "Refresh",
                onAction = { viewModel.openChatConversation(state.selectedChatConversationId) },
            )
            else -> {
                FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                    Text("Presence", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Owner: " + if (timeline.presence.ownerOnline) "Online" else "Not currently online",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioExperienceColors.InkSecondary,
                    )
                    Text(
                        "Recipient: " + if (timeline.presence.recipientOnline) "Online" else "Not currently online",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioExperienceColors.InkSecondary,
                    )
                    if (timeline.presence.ownerLastActiveAt != null) {
                        Text("Owner last active: " + formatFolioTimestamp(timeline.presence.ownerLastActiveAt), style = MaterialTheme.typography.bodySmall)
                    }
                    if (timeline.presence.recipientLastActiveAt != null) {
                        Text("Recipient last active: " + formatFolioTimestamp(timeline.presence.recipientLastActiveAt), style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (pendingRecipientRequests.isNotEmpty()) {
                    FolioExperienceSectionHeading("Recipient requests")
                    pendingRecipientRequests.forEach { request ->
                        FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                            Text("Recipient request", style = MaterialTheme.typography.titleMedium)
                            if (request.initialMessage != null) Text(request.initialMessage.body)
                            Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                                Button(
                                    onClick = { viewModel.decideChatRequest(request.id, true) },
                                    enabled = !state.isChatBusy,
                                    modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                                ) { Text("Accept") }
                                OutlinedButton(
                                    onClick = { viewModel.decideChatRequest(request.id, false) },
                                    enabled = !state.isChatBusy,
                                    modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                                ) { Text("Decline") }
                            }
                        }
                    }
                }
                if (ownerRequestPending) {
                    FolioExperienceMessage(
                        "Waiting for the Recipient to respond to the Owner's request.",
                        FolioExperienceMessageKind.INFO,
                    )
                }

                if (timeline.messages.isNotEmpty()) {
                    LazyColumn(
                        state = messageListState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = FolioExperienceSpace.Sm),
                        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                    ) {
                        items(timeline.messages, key = { it.id }) { message ->
                            FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                                Text(message.senderLabel, style = MaterialTheme.typography.labelMedium, color = FolioExperienceColors.BlueCoreDeep)
                                Text(message.body, style = MaterialTheme.typography.bodyMedium)
                                val receipt = if (message.moderationStatus.equals("approved", true)) {
                                    if (message.senderRole.equals("owner", true)) {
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
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FolioExperienceColors.InkSecondary,
                                )
                                if (!message.moderationReason.isNullOrBlank()) {
                                    Text(formatFolioChatModerationReason(message.moderationReason).orEmpty(), style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.Warning)
                                }
                            }
                        }
                    }
                } else if (conversationAccepted) {
                    FolioExperienceEmptyPanel(
                        title = "Conversation is open",
                        detail = "There are no messages in the current timeline yet.",
                    )
                }

                if (conversationAccepted) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(2000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Message") },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !state.isChatBusy,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Button(
                        onClick = { viewModel.sendChatMessage(draft.trim()) },
                        enabled = !state.isChatBusy && draft.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Text(if (state.isChatBusy) "Sending…" else "Send message")
                    }
                }
            }
        }

        if (!state.chatError.isNullOrBlank() && timeline != null) {
            FolioExperienceMessage(state.chatError, FolioExperienceMessageKind.ERROR)
        }
        if (!state.chatStatus.isNullOrBlank()) {
            FolioExperienceMessage(state.chatStatus, FolioExperienceMessageKind.SUCCESS)
        }
    }
}
