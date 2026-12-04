package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.PersistedDeviceBinding
import com.example.ui.viewmodel.ChatThreadUiState
import com.example.ui.viewmodel.ChatUiState
import com.example.ui.viewmodel.OwnerChatTarget

data class ChatThreadLaunch(
    val isOwner: Boolean,
    val grantId: String? = null,
    val deviceId: String? = null,
    val conversationId: String? = null,
)

@Composable
fun ChatInboxScreen(
    isOwner: Boolean,
    isOwnerAuthenticated: Boolean,
    recipientBindings: List<PersistedDeviceBinding>,
    ownerTargets: List<OwnerChatTarget>,
    chatUiState: ChatUiState,
    onRefreshRecipientChat: (PersistedDeviceBinding, Boolean) -> Unit,
    onStartRecipientRequest: (PersistedDeviceBinding, String) -> Unit,
    onDecideOwnerRequest: (String, String, Boolean) -> Unit,
    onSendRecipientMessage: (PersistedDeviceBinding, String, String) -> Unit,
    onReviewRecipientMessage: (PersistedDeviceBinding, String, Boolean) -> Unit,
    onRefreshOwnerChat: (String, Boolean) -> Unit,
    onStartOwnerChat: (String, String) -> Unit,
    onSendOwnerMessage: (String, String, String) -> Unit,
    onReviewOwnerMessage: (String, String, Boolean) -> Unit,
    onResetOwnerLanguageBan: (String) -> Unit,
    onBlockRecipientChat: (PersistedDeviceBinding) -> Unit = {},
    onReportRecipientChat: (PersistedDeviceBinding, String, String) -> Unit = { _, _, _ -> },
    onSetOwnerChatBlocked: (String, String, Boolean) -> Unit = { _, _, _ -> },
    initialThreadLaunch: ChatThreadLaunch? = null,
    onConsumeInitialThreadLaunch: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedThreadKey by rememberSaveable(isOwner) { mutableStateOf<String?>(null) }
    val inboxScrollState = rememberScrollState()
    val sidebarScrollState = rememberScrollState()
    var inboxSearch by rememberSaveable(isOwner) { mutableStateOf("") }
    val searchQuery = inboxSearch.trim().lowercase()
    val filteredOwnerTargets = ownerTargets.filter { target ->
        searchQuery.isBlank() || target.recipientLabel.lowercase().contains(searchQuery) ||
            target.documentTitle.lowercase().contains(searchQuery) ||
            chatThreadMatchesSearch(
                chatUiState.ownerThreads[target.grantId] ?: ChatThreadUiState(),
                searchQuery,
            )
    }
    val filteredRecipientBindings = recipientBindings.filter { binding ->
        searchQuery.isBlank() || binding.recipientLabel.lowercase().contains(searchQuery) ||
            binding.documentTitle.lowercase().contains(searchQuery) ||
            chatThreadMatchesSearch(
                chatUiState.recipientThreads[binding.deviceId] ?: ChatThreadUiState(),
                searchQuery,
                isRecipient = true,
            )
    }

    val recipientPresence = recipientBindings.asSequence()
        .mapNotNull { chatUiState.recipientThreads[it.deviceId]?.presence }
        .firstOrNull { it.ownerOnline }
        ?: recipientBindings.asSequence()
            .mapNotNull { chatUiState.recipientThreads[it.deviceId]?.presence }
            .maxByOrNull { it.ownerLastActiveAt.orEmpty() }

    val selectedOwnerTarget = if (isOwner) ownerTargets.firstOrNull { it.grantId == selectedThreadKey } else null
    val selectedRecipientBinding = if (!isOwner) recipientBindings.firstOrNull { it.deviceId == selectedThreadKey } else null
    val threadIsOpen = selectedOwnerTarget != null || selectedRecipientBinding != null
    LaunchedEffect(
        initialThreadLaunch,
        isOwner,
        isOwnerAuthenticated,
        ownerTargets,
        recipientBindings,
        chatUiState.ownerThreads,
        chatUiState.recipientThreads,
    ) {
        val launch = initialThreadLaunch ?: return@LaunchedEffect
        if (launch.isOwner != isOwner || (isOwner && !isOwnerAuthenticated)) return@LaunchedEffect
        if (isOwner) {
            val target = ownerTargets.firstOrNull { it.grantId == launch.grantId }
                ?: ownerTargets.firstOrNull {
                    launch.conversationId != null &&
                        chatUiState.ownerThreads[it.grantId]?.conversationId == launch.conversationId
                }
            if (target != null) {
                selectedThreadKey = target.grantId
                onRefreshOwnerChat(target.grantId, true)
                onConsumeInitialThreadLaunch()
            }
        } else {
            val binding = recipientBindings.firstOrNull {
                it.deviceId == launch.deviceId ||
                    (launch.grantId != null && it.activationRef == launch.grantId) ||
                    (launch.conversationId != null &&
                        chatUiState.recipientThreads[it.deviceId]?.conversationId == launch.conversationId)
            }
            if (binding != null) {
                selectedThreadKey = binding.deviceId
                onRefreshRecipientChat(binding, true)
                onConsumeInitialThreadLaunch()
            }
        }
    }
    LaunchedEffect(threadIsOpen) { if (threadIsOpen) inboxScrollState.scrollTo(0) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val wideThreadLayout = maxWidth >= 840.dp && threadIsOpen
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                            listOf(Color(0xFF1B2A43), MaterialTheme.colorScheme.background, Color(0xFF070C16))
                        } else {
                            listOf(Color(0xFFE4ECFC), MaterialTheme.colorScheme.background, Color(0xFFFAFBFF))
                        },
                        radius = 1150f,
                    ),
                )
                .padding(horizontal = if (maxWidth < 390.dp) 10.dp else 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(if (wideThreadLayout) 18.dp else 0.dp),
        ) {
            if (wideThreadLayout) {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .verticalScroll(sidebarScrollState)
                        .testTag("chat_wide_inbox_sidebar"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("CONVERSATIONS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text("Chats", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${if (isOwner) ownerTargets.size else recipientBindings.size} private conversation(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = inboxSearch,
                        onValueChange = { inboxSearch = it.take(100) },
                        modifier = Modifier.fillMaxWidth().testTag("chat_wide_sidebar_search"),
                        singleLine = true,
                        label = { Text("Search conversations") },
                        shape = MaterialTheme.shapes.extraLarge,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    )
                    when {
                        isOwner && !isOwnerAuthenticated -> BannerNotice(
                            message = "Sign in from the Owner tab to access private conversations.",
                            isError = false,
                        )
                        isOwner -> filteredOwnerTargets.forEach { target ->
                            val sidebarThread = chatUiState.ownerThreads[target.grantId] ?: ChatThreadUiState()
                            ConversationListRow(
                                title = target.recipientLabel.ifBlank { "Recipient" },
                                subtitle = target.documentTitle,
                                preview = conversationPreview(sidebarThread),
                                status = conversationStatus(sidebarThread),
                                unreadCount = unreadMessageCount(sidebarThread, isOwner = true),
                                initials = initials(target.recipientLabel),
                                selected = selectedThreadKey == target.grantId,
                                onClick = {
                                    selectedThreadKey = target.grantId
                                    onRefreshOwnerChat(target.grantId, true)
                                },
                            )
                        }
                        else -> filteredRecipientBindings.forEach { binding ->
                            val sidebarThread = chatUiState.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
                            val requestActionLabel = when {
                                sidebarThread.hasAcceptedRequest -> null
                                sidebarThread.latestRequest?.status == "pending" -> null
                                sidebarThread.latestRequest?.status == "rejected" -> "Request again"
                                else -> "Request message"
                            }
                            ConversationListRow(
                                title = "FolioVault Owner",
                                subtitle = binding.documentTitle,
                                preview = conversationPreview(sidebarThread, isRecipient = true),
                                status = conversationStatus(sidebarThread),
                                unreadCount = unreadMessageCount(sidebarThread, isOwner = false),
                                initials = "FV",
                                isOwnerIdentity = true,
                                selected = selectedThreadKey == binding.deviceId,
                                actionLabel = requestActionLabel,
                                onClick = {
                                    selectedThreadKey = binding.deviceId
                                    onRefreshRecipientChat(binding, true)
                                },
                            )
                        }
                    }
                }
            }
            if (!wideThreadLayout) Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier
                    .then(
                        if (wideThreadLayout) Modifier.weight(1f)
                        else Modifier.widthIn(max = 1040.dp).fillMaxWidth(),
                    )
                    .fillMaxHeight()
                    .verticalScroll(inboxScrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
        if (selectedOwnerTarget == null && selectedRecipientBinding == null) {
            // Establish the inbox identity and page hierarchy before secondary controls.
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PremiumWorkspaceHero(
                    kicker = if (isOwner) "OWNER MESSENGER" else "PRIVATE MESSENGER",
                    title = "Chats",
                    subtitle = if (isOwner) "Private conversations with each recipient"
                    else "Your private conversations with FolioVault Owner",
                    statusLabel = "${if (isOwner) ownerTargets.size else recipientBindings.size} conversation(s)",
                    statusTone = PillTone.COBALT,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            if (isOwner) ownerTargets.forEach { onRefreshOwnerChat(it.grantId, false) }
                            else recipientBindings.forEach { onRefreshRecipientChat(it, false) }
                        },
                        enabled = if (isOwner) isOwnerAuthenticated && ownerTargets.isNotEmpty() else recipientBindings.isNotEmpty(),
                    ) { Text("Refresh conversations") }
                }
            }

            OutlinedTextField(
                value = inboxSearch,
                onValueChange = { inboxSearch = it.take(100) },
                modifier = Modifier.fillMaxWidth().testTag("chat_inbox_search"),
                singleLine = true,
                label = { Text(if (isOwner) "Search recipient, document or message" else "Search document or message") },
                shape = MaterialTheme.shapes.extraLarge,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (inboxSearch.isNotBlank()) {
                        TextButton(onClick = { inboxSearch = "" }) { Text("Clear") }
                    }
                },
            )

            if (!isOwner) {
                VaultGuardianIdentityCard(
                    isOnline = recipientPresence?.ownerOnline,
                    lastActiveAt = recipientPresence?.ownerLastActiveAt,
                    compact = true,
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
                        message = "No recipient conversations yet. Assign a document to a recipient first.",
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
                    filteredOwnerTargets.forEach { target ->
                        val thread = chatUiState.ownerThreads[target.grantId] ?: ChatThreadUiState()
                        ConversationListRow(
                            title = target.recipientLabel.ifBlank { "Recipient" },
                            subtitle = target.documentTitle,
                            preview = conversationPreview(thread),
                            status = conversationStatus(thread),
                            unreadCount = unreadMessageCount(thread, isOwner = true),
                            initials = initials(target.recipientLabel),
                                selected = selectedThreadKey == target.grantId,
                            onClick = {
                                selectedThreadKey = target.grantId
                                onRefreshOwnerChat(target.grantId, true)
                            },
                        )
                    }
                }
                else -> {
                    filteredRecipientBindings.forEach { binding ->
                        val thread = chatUiState.recipientThreads[binding.deviceId] ?: ChatThreadUiState()
                        val requestActionLabel = when {
                            thread.hasAcceptedRequest -> null
                            thread.latestRequest?.status == "pending" -> null
                            thread.latestRequest?.status == "rejected" -> "Request again"
                            thread.latestRequest?.status == "accepted" -> null
                            else -> "Request message"
                        }
                        ConversationListRow(
                            title = "FolioVault Owner",
                            subtitle = binding.documentTitle,
                            preview = conversationPreview(thread, isRecipient = true),
                            status = conversationStatus(thread),
                            unreadCount = unreadMessageCount(thread, isOwner = false),
                            initials = "FV",
                            isOwnerIdentity = true,
                            selected = selectedThreadKey == binding.deviceId,
                            actionLabel = requestActionLabel,
                            onClick = {
                                selectedThreadKey = binding.deviceId
                                onRefreshRecipientChat(binding, true)
                            },
                        )
                    }
                }
            }
            if (searchQuery.isNotBlank() &&
                ((isOwner && ownerTargets.isNotEmpty() && filteredOwnerTargets.isEmpty()) ||
                    (!isOwner && recipientBindings.isNotEmpty() && filteredRecipientBindings.isEmpty()))
            ) {
                EditorialCard(modifier = Modifier.testTag("chat_inbox_no_results")) {
                    Text(
                        "No matching conversations",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Try another recipient, document title or message text, or clear your search to see every conversation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { inboxSearch = "" }) {
                        Text("Clear search")
                    }
                }
            }
        } else {
            val thread = when {
                selectedOwnerTarget != null -> chatUiState.ownerThreads[selectedOwnerTarget.grantId] ?: ChatThreadUiState()
                selectedRecipientBinding != null -> chatUiState.recipientThreads[selectedRecipientBinding.deviceId] ?: ChatThreadUiState()
                else -> ChatThreadUiState()
            }
            val title = selectedOwnerTarget?.recipientLabel?.ifBlank { "Recipient" } ?: "FolioVault Owner"
            val subtitle = selectedOwnerTarget?.documentTitle ?: selectedRecipientBinding?.documentTitle.orEmpty()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().testTag("chat_selected_thread_header"),
            ) {
                TextButton(
                    onClick = { selectedThreadKey = null },
                    modifier = Modifier.testTag("chat_back_to_inbox"),
                ) { Text("← Chats") }
                Spacer(Modifier.width(4.dp))
                if (selectedRecipientBinding != null) {
                    FolioInitialsAvatar(displayName = "FolioVault Owner", size = 40.dp)
                } else {
                    FolioInitialsAvatar(displayName = title, size = 40.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(
                    onClick = {
                        when {
                            selectedOwnerTarget != null -> onRefreshOwnerChat(selectedOwnerTarget.grantId, true)
                            selectedRecipientBinding != null -> onRefreshRecipientChat(selectedRecipientBinding, true)
                        }
                    },
                    enabled = !thread.isBusy,
                ) { Text("Refresh") }
            }

            if (selectedOwnerTarget != null && isOwner && !isOwnerAuthenticated) {
                BannerNotice(message = "Sign in from the Owner tab to open this conversation.", isError = false)
            } else if (selectedOwnerTarget != null) {
                ChatThreadCard(
                    title = title,
                    subtitle = subtitle,
                    thread = thread,
                    modifier = Modifier.fillMaxWidth(),
                    showHeader = false,
                    isOwner = true,
                    stateKey = selectedOwnerTarget.grantId,
                    onRefresh = { onRefreshOwnerChat(selectedOwnerTarget.grantId, true) },
                    onDecideRequest = { requestId, accept ->
                        onDecideOwnerRequest(selectedOwnerTarget.grantId, requestId, accept)
                    },
                    onSendMessage = { message ->
                        thread.conversationId?.let { conversationId ->
                            onSendOwnerMessage(selectedOwnerTarget.grantId, conversationId, message)
                        }
                    },
                    onReviewMessage = { messageId, approve ->
                        onReviewOwnerMessage(selectedOwnerTarget.grantId, messageId, approve)
                    },
                    onResetLanguageBan = { onResetOwnerLanguageBan(selectedOwnerTarget.grantId) },
                    onBlockChat = {
                        thread.conversationId?.let { conversationId ->
                            onSetOwnerChatBlocked(selectedOwnerTarget.grantId, conversationId, true)
                        }
                    },
                    onReopenChat = {
                        thread.conversationId?.let { conversationId ->
                            onSetOwnerChatBlocked(selectedOwnerTarget.grantId, conversationId, false)
                        }
                    },
                )
            } else if (selectedRecipientBinding != null) {
                ChatThreadCard(
                    title = "FolioVault Owner",
                    subtitle = subtitle,
                    thread = thread,
                    modifier = Modifier.fillMaxWidth(),
                    showHeader = false,
                    isOwner = false,
                    stateKey = selectedRecipientBinding.deviceId,
                    onRefresh = { onRefreshRecipientChat(selectedRecipientBinding, true) },
                    onStartRequest = { message -> onStartRecipientRequest(selectedRecipientBinding, message) },
                    onSendMessage = { message ->
                        thread.conversationId?.let { conversationId ->
                            onSendRecipientMessage(selectedRecipientBinding, conversationId, message)
                        }
                    },
                    onReviewMessage = { messageId, approve ->
                        onReviewRecipientMessage(selectedRecipientBinding, messageId, approve)
                    },
                    onBlockChat = { onBlockRecipientChat(selectedRecipientBinding) },
                    onReportChat = { reason ->
                        thread.conversationId?.let { conversationId ->
                            onReportRecipientChat(selectedRecipientBinding, conversationId, reason)
                        }
                    },
                )
            }
        }
            if (!threadIsOpen) Spacer(Modifier.height(6.dp))
            }
            if (!wideThreadLayout) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ConversationListRow(
    title: String,
    subtitle: String,
    preview: String,
    status: String,
    unreadCount: Int = 0,
    initials: String,
    isOwnerIdentity: Boolean = false,
    actionLabel: String? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val rowTint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.76f)
            else MaterialTheme.colorScheme.surface.copy(alpha = 0.70f),
        animationSpec = tween(durationMillis = folioMotionDurationMillis(200)),
        label = "conversation-row-selection",
    )
    val unreadDescription = if (unreadCount > 0) "$unreadCount unread message(s)" else "No unread messages"
    val statusColors = when (status.lowercase()) {
        "open" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        "pending", "loading…" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        "declined", "error" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = rowTint,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 0.28f else 0.18f),
                    MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.42f else 0.16f),
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
                ),
            ),
        ),
        tonalElevation = 0.dp,
        shadowElevation = if (selected) 6.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = androidx.compose.ui.semantics.Role.Button)
            .semantics(mergeDescendants = true) {
                role = androidx.compose.ui.semantics.Role.Button
                stateDescription = unreadDescription
            }
            .testTag("chat_conversation_row"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isOwnerIdentity) {
                FolioInitialsAvatar(displayName = "FolioVault Owner", size = 48.dp)
            } else {
                FolioInitialsAvatar(displayName = title, size = 48.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(preview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                AnimatedVisibility(
                    visible = actionLabel != null,
                    enter = fadeIn(animationSpec = tween(folioMotionDurationMillis(180))) +
                        expandVertically(animationSpec = tween(folioMotionDurationMillis(180))),
                    exit = fadeOut(animationSpec = tween(folioMotionDurationMillis(120))) +
                        shrinkVertically(animationSpec = tween(folioMotionDurationMillis(120))),
                ) {
                    actionLabel?.let { label ->
                        TextButton(
                            onClick = onClick,
                            modifier = Modifier.testTag("recipient_request_message"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = statusColors.first,
                    shape = MaterialTheme.shapes.small,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        statusColors.second.copy(alpha = 0.16f),
                    ),
                ) {
                    Text(
                        status,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColors.second,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
                if (unreadCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.testTag("chat_unread_badge"),
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+ unread" else "$unreadCount unread",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun chatThreadMatchesSearch(
    thread: ChatThreadUiState,
    query: String,
    isRecipient: Boolean = false,
): Boolean {
    if (query.isBlank()) return true
    if (conversationPreview(thread, isRecipient).lowercase().contains(query)) return true
    if (thread.latestRequest?.initialMessage.orEmpty().lowercase().contains(query)) return true
    return (thread.messages + thread.reviewQueue).any { message ->
        message.body.orEmpty().lowercase().contains(query)
    }
}

private fun unreadMessageCount(thread: ChatThreadUiState, isOwner: Boolean): Int {
    val incomingRole = if (isOwner) "recipient" else "owner"
    val unreadApproved = thread.messages.count { message ->
        message.readAt == null &&
            message.moderationStatus == "approved" &&
            message.senderRole.equals(incomingRole, ignoreCase = true)
    }
    // Pending moderation messages are incoming and require the participant's review.
    // Review-queue GET is explicitly non-marking during inbox refresh; opening the
    // selected thread opts into mark_read=true.
    val unreadPendingReview = thread.reviewQueue.count { message ->
        message.readAt == null &&
            message.moderationStatus == "pending_review" &&
            message.senderRole.equals(incomingRole, ignoreCase = true)
    }
    return unreadApproved + unreadPendingReview
}

private fun conversationPreview(thread: ChatThreadUiState, isRecipient: Boolean = false): String {
    thread.error?.let { return it }
    thread.messages.lastOrNull()?.let { return it.body.orEmpty().ifBlank { "Message" } }
    if (isRecipient && thread.latestRequest == null && !thread.hasAcceptedRequest) {
        return "Request a message from FolioVault Owner"
    }
    thread.latestRequest?.let {
        return when (it.status) {
            "pending" -> if (it.initialMessage.isBlank()) "Chat request pending" else it.initialMessage
            "rejected" -> "Chat request declined"
            "accepted" -> "Chat is open"
            else -> "Private conversation"
        }
    }
    return thread.status ?: thread.error?.take(80) ?: "Tap to open private chat"
}

private fun conversationStatus(thread: ChatThreadUiState): String {
    return when {
        thread.isBusy -> "Loading…"
        thread.error != null -> "Error"
        thread.hasAcceptedRequest -> "Open"
        thread.latestRequest?.status == "pending" -> "Pending"
        thread.latestRequest?.status == "rejected" -> "Declined"
        else -> "New"
    }
}

private fun initials(value: String): String =
    value.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "R" }
