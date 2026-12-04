package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppNotificationDto
import com.example.security.KeySecurityLevel
import com.example.security.PersistedDeviceBinding
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.ChatThreadUiState
import com.example.ui.viewmodel.ChatUiState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.theme.MonoCode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter


@Composable
private fun RecipientProfileCard(bindings: List<PersistedDeviceBinding>) {
    val context = LocalContext.current
    var avatarPalette by remember {
        mutableStateOf(
            context.getSharedPreferences("foliovault_profile", 0)
                .getInt("recipient_avatar_palette", 0).coerceIn(0, 3),
        )
    }
    val primaryBinding = bindings.firstOrNull()
    FolioGlassPanel {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val recipientName = primaryBinding?.recipientLabel?.ifBlank { "Recipient" } ?: "Recipient"
            FolioInitialsAvatar(displayName = recipientName, size = 76.dp, paletteIndex = avatarPalette)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    recipientName,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "RECIPIENT PROFILE  •  DEVICE-BOUND IDENTITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SecurityStatusPill(
            label = "Device-bound profile",
            tone = PillTone.COBALT,
            icon = Icons.Outlined.Shield,
        )
        Spacer(Modifier.height(10.dp))
        Text("Avatar color", style = MaterialTheme.typography.labelLarge)
        FolioAvatarPaletteSelector(
            selectedIndex = avatarPalette,
            onSelect = { index ->
                avatarPalette = index
                context.getSharedPreferences("foliovault_profile", 0)
                    .edit().putInt("recipient_avatar_palette", index).apply()
            },
            testTagPrefix = "recipient_avatar_palette",
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "This profile describes the bindings stored on this installation. It does not replace the Owner's server authorization or the approved device-key check.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (bindings.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text(
            "Document bindings (${bindings.distinctBy { "${it.deviceId}:${it.activationRef}" }.size})",
            style = MaterialTheme.typography.titleLarge,
        )
    }
    bindings.distinctBy { "${it.deviceId}:${it.activationRef}" }.forEach { binding ->
        EditorialCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(binding.documentTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                SecurityStatusPill(label = "Bound", tone = PillTone.COBALT, icon = Icons.Outlined.Shield)
            }
            if (binding.ownerNote.isNotBlank()) {
                Text(binding.ownerNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text("Registered device key", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Access is bound to the approved key on this installation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Public-key fingerprint • ${binding.keyFingerprint.take(16)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoCode),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Key protection • ${KeySecurityLevel.fromApi(binding.keySecurityLevel).displayLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Vault reference • ${binding.activationRef.takeLast(8).uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private enum class RecipientWorkspaceSection(val title: String) {
    OVERVIEW("Home"),
    LIBRARY("Library"),
    ACTIVITY("Notifications"),
    PROFILE("Profile"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentVaultScreen(
    uiState: RecipientUiState,
    onOpenDocument: (PersistedDeviceBinding) -> Unit,
    onRenewToken: (PersistedDeviceBinding) -> Unit,
    onUnlinkDevice: (PersistedDeviceBinding) -> Unit,
    onAddDocument: () -> Unit,
    chatUiState: ChatUiState = ChatUiState(),
    onRefreshChats: (PersistedDeviceBinding) -> Unit = {},
    onDecideChatRequest: (PersistedDeviceBinding, String, Boolean) -> Unit = { _, _, _ -> },
    onSendChatMessage: (PersistedDeviceBinding, String, String) -> Unit = { _, _, _ -> },
    onReviewChatMessage: (PersistedDeviceBinding, String, Boolean) -> Unit = { _, _, _ -> },
    onMarkNotificationRead: (PersistedDeviceBinding, String) -> Unit = { _, _ -> },
    onOpenNotification: (AppNotificationDto) -> Unit = {},
    onRequestFolderRenewal: (List<PersistedDeviceBinding>) -> Unit = {},
    onBlockRecipientChat: (PersistedDeviceBinding) -> Unit = {},
    onReportRecipientChat: (PersistedDeviceBinding, String, String) -> Unit = { _, _, _ -> },
    initialFolderId: String? = null,
    onInitialFolderOpened: () -> Unit = {},
    externalSection: String? = null,
    onWorkspaceSectionChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var pendingUnlinkBinding by remember { mutableStateOf<PersistedDeviceBinding?>(null) }
    var recipientWorkspaceSection by rememberSaveable { mutableStateOf(RecipientWorkspaceSection.OVERVIEW) }
    var openedRecipientFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var recipientLibrarySearch by rememberSaveable { mutableStateOf("") }
    val recipientWorkspaceScrollState = rememberScrollState()

    LaunchedEffect(recipientWorkspaceSection, initialFolderId) {
        recipientWorkspaceScrollState.scrollTo(0)
    }

    LaunchedEffect(externalSection) {
        val requested = RecipientWorkspaceSection.values().firstOrNull {
            it.name.equals(externalSection, ignoreCase = true)
        }
        if (requested != null) recipientWorkspaceSection = requested
    }

    LaunchedEffect(recipientWorkspaceSection) {
        onWorkspaceSectionChange(recipientWorkspaceSection.name.lowercase())
    }

    LaunchedEffect(initialFolderId) {
        if (!initialFolderId.isNullOrBlank()) {
            recipientWorkspaceSection = RecipientWorkspaceSection.LIBRARY
            openedRecipientFolderId = initialFolderId
            onInitialFolderOpened()
        }
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                    listOf(Color(0xFF17263D), MaterialTheme.colorScheme.background, Color(0xFF070C16))
                } else {
                    listOf(Color(0xFFE4ECFC), MaterialTheme.colorScheme.background, Color(0xFFFAFBFF))
                },
                radius = 1250f,
            ),
        ),
    ) {
        val horizontalInset = when {
            maxWidth < 360.dp -> 14.dp
            maxWidth < 600.dp -> 18.dp
            maxWidth < 840.dp -> 28.dp
            else -> 36.dp
        }
        val verticalInset = if (maxHeight < 700.dp) 12.dp else 20.dp
        Column(
            verticalArrangement = Arrangement.spacedBy(if (maxWidth < 390.dp) 13.dp else 20.dp),
            modifier = Modifier
                .widthIn(max = 1240.dp)
                .fillMaxWidth()
                .animateContentSize(tween(durationMillis = folioMotionDurationMillis(240)))
                .verticalScroll(recipientWorkspaceScrollState)
                .padding(horizontal = horizontalInset, vertical = verticalInset),
        ) {
            when (val screen = uiState.screenState) {
                is RecipientScreenState.BoundVault -> {
                    PremiumWorkspaceHero(
                        kicker = "PRIVATE RECIPIENT WORKSPACE",
                        title = when (recipientWorkspaceSection) {
                            RecipientWorkspaceSection.OVERVIEW -> "Your vault at a glance"
                            RecipientWorkspaceSection.LIBRARY -> "Your documents"
                            RecipientWorkspaceSection.ACTIVITY -> "Notifications"
                            RecipientWorkspaceSection.PROFILE -> "Recipient profile"
                        },
                        subtitle = when (recipientWorkspaceSection) {
                            RecipientWorkspaceSection.OVERVIEW -> "Your private documents, recent activity and device-bound access in one place."
                            RecipientWorkspaceSection.LIBRARY -> "A private library for PDFs shared with this registered device."
                            RecipientWorkspaceSection.ACTIVITY -> "Updates about your document access and Owner actions."
                            RecipientWorkspaceSection.PROFILE -> "Device-bound identity and the documents assigned to this installation."
                        },
                        statusLabel = when (recipientWorkspaceSection) {
                            RecipientWorkspaceSection.OVERVIEW -> "${screen.grants.bindings.distinctBy { "${it.deviceId}:${it.activationRef}" }.size} protected document(s)"
                            RecipientWorkspaceSection.LIBRARY -> "${screen.grants.bindings.distinctBy { "${it.deviceId}:${it.activationRef}" }.size} assigned PDF(s)"
                            RecipientWorkspaceSection.ACTIVITY -> "${uiState.notifications.count { !it.isRead }} unread"
                            RecipientWorkspaceSection.PROFILE -> "${screen.grants.bindings.distinctBy { "${it.deviceId}:${it.activationRef}" }.size} device binding(s)"
                        },
                        statusTone = PillTone.COBALT,
                    )
                    if (maxWidth >= 600.dp) {
                        FolioWorkspaceTabs(
                            labels = RecipientWorkspaceSection.values().map { it.title },
                            tabIds = RecipientWorkspaceSection.values().map { it.name.lowercase() },
                            selectedIndex = recipientWorkspaceSection.ordinal,
                            navigationTag = "recipient_workspace_navigation",
                            tabTagPrefix = "recipient_section",
                            onSelect = { index -> recipientWorkspaceSection = RecipientWorkspaceSection.values()[index] },
                        )
                    }
                    if (recipientWorkspaceSection == RecipientWorkspaceSection.OVERVIEW) {
                        val dashboardBindings = screen.grants.bindings.distinctBy { "${it.deviceId}:${it.activationRef}" }
                        FolioGlassPanel {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.84f),
                                    shape = MaterialTheme.shapes.large,
                                ) {
                                    Icon(
                                        Icons.Outlined.FolderOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(16.dp).size(30.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Total documents", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        dashboardBindings.size.toString(),
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text("Assigned to this device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                SecurityStatusPill(label = "Private", tone = PillTone.EMERALD, icon = Icons.Outlined.Shield)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { recipientWorkspaceSection = RecipientWorkspaceSection.LIBRARY },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("My Library", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { recipientWorkspaceSection = RecipientWorkspaceSection.ACTIVITY },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Activity", maxLines = 1)
                                }
                            }
                            Button(
                                onClick = onAddDocument,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("recipient_dashboard_add_document"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Add another document")
                            }
                        }
                        if (dashboardBindings.isEmpty()) {
                            FolioGlassPanel {
                                Text("Your private library is ready", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Documents shared by the Owner will appear here after this device is authorized.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Recent documents", style = MaterialTheme.typography.titleLarge)
                                TextButton(onClick = { recipientWorkspaceSection = RecipientWorkspaceSection.LIBRARY }) {
                                    Text("See all")
                                }
                            }
                            dashboardBindings.take(4).forEach { binding ->
                                FolioGlassPanel {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
                                            shape = MaterialTheme.shapes.medium,
                                        ) {
                                            Icon(
                                                Icons.Outlined.Description,
                                                contentDescription = "PDF document",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(10.dp).size(22.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                binding.documentTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                "${binding.pageCount} pages • ${binding.recipientLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onOpenDocument(binding) },
                                            enabled = !uiState.isBusy,
                                            modifier = Modifier.testTag("recipient_dashboard_open_${binding.activationRef}"),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Open ${binding.documentTitle}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (recipientWorkspaceSection == RecipientWorkspaceSection.LIBRARY) {
                    val libraryQuery = recipientLibrarySearch.trim().lowercase()
                    OutlinedTextField(
                        value = recipientLibrarySearch,
                        onValueChange = { recipientLibrarySearch = it.take(100) },
                        modifier = Modifier.fillMaxWidth().testTag("recipient_library_search"),
                        singleLine = true,
                        label = { Text("Search PDFs or folders") },
                        shape = MaterialTheme.shapes.extraLarge,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (recipientLibrarySearch.isNotBlank()) {
                                TextButton(onClick = { recipientLibrarySearch = "" }) { Text("Clear") }
                            }
                        },
                    )
                    val folderedActivationRefs = uiState.recipientFolders
                        .flatMap { it.documents }
                        .map { it.activationRef }
                        .toSet()
                    if (screen.grants.bindings.isEmpty()) {
                        EditorialCard {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "No PDFs assigned yet",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                "When the Owner shares a document with this device, it will appear in your private library here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onAddDocument,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("empty_vault_add_document_button"),
                            ) {
                                Text("Add document")
                            }
                        }
                    } else {
                        val unfiledBindings = screen.grants.bindings.filter {
                            it.activationRef !in folderedActivationRefs &&
                                (libraryQuery.isBlank() || it.documentTitle.lowercase().contains(libraryQuery))
                        }
                        if (unfiledBindings.isNotEmpty()) {
                            Text("Unfiled PDFs", style = MaterialTheme.typography.titleLarge)
                        }
                        unfiledBindings.forEachIndexed { index, binding ->
                            BoundDocumentCard(
                                binding = binding,
                                hasActiveToken = binding.deviceId in screen.grants.activeTokenDeviceIds,
                                tokenExpiresAtEpochSec = screen.grants.tokenExpiresAtEpochSec[binding.deviceId] ?: 0L,
                                isBusy = uiState.isBusy,
                                errorBanner = screen.grants.accessIssues[binding.deviceId]
                                    ?: if (index == 0) uiState.errorBanner else null,
                                accessIssueCode = screen.grants.accessIssueCodes[binding.deviceId],
                                statusBanner = if (index == 0) uiState.statusBanner else null,
                                onOpenDocument = { onOpenDocument(binding) },
                                onRenewToken = { onRenewToken(binding) },
                                onUnlinkDevice = { pendingUnlinkBinding = binding },
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (uiState.recipientFolders.isNotEmpty()) {
                        val matchingRecipientFolders = uiState.recipientFolders.filter { folder ->
                            libraryQuery.isBlank() || folder.name.lowercase().contains(libraryQuery) ||
                                folder.documents.any { it.title.lowercase().contains(libraryQuery) }
                        }
                        val selectedRecipientFolder = uiState.recipientFolders.firstOrNull {
                            it.folderId == openedRecipientFolderId
                        }
                        if (selectedRecipientFolder != null) {
                            TextButton(
                                onClick = { openedRecipientFolderId = null },
                                modifier = Modifier.testTag("recipient_folder_back"),
                            ) { Text("← All folders") }
                        }
                        Text(
                            selectedRecipientFolder?.name ?: "Your Folders",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            if (selectedRecipientFolder == null) "Folders" else "Documents in this folder",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val visibleRecipientFolders = if (selectedRecipientFolder == null) {
                            matchingRecipientFolders
                        } else {
                            listOf(selectedRecipientFolder)
                        }
                        if (selectedRecipientFolder == null && libraryQuery.isNotBlank() &&
                            matchingRecipientFolders.isEmpty()
                        ) {
                            EditorialCard(modifier = Modifier.testTag("recipient_folder_no_results")) {
                                Text("No matching folders", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Try a different folder or PDF title, or clear your search.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = { recipientLibrarySearch = "" }) {
                                    Text("Clear search")
                                }
                            }
                        }
                        if (selectedRecipientFolder != null && selectedRecipientFolder.documents.isEmpty()) {
                            Text("This folder is empty.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (
                            selectedRecipientFolder != null && libraryQuery.isNotBlank() &&
                            !selectedRecipientFolder.name.lowercase().contains(libraryQuery) &&
                            selectedRecipientFolder.documents.none { it.title.lowercase().contains(libraryQuery) }
                        ) {
                            Text("No PDFs in this folder match your search.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val folderGridColumns = if (selectedRecipientFolder == null) {
                            when {
                                maxWidth >= 1120.dp -> 4
                                maxWidth >= 760.dp -> 3
                                else -> 2
                            }
                        } else 1
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            visibleRecipientFolders.chunked(folderGridColumns).forEach { folderRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    folderRow.forEach { folder ->
                            FolioGlassPanel(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (selectedRecipientFolder == null) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.74f),
                                                shape = MaterialTheme.shapes.medium,
                                            ) {
                                                Icon(
                                                    Icons.Outlined.FolderOpen,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(9.dp).size(21.dp),
                                                )
                                            }
                                            Text(
                                                folder.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                    SecurityStatusPill(
                                        label = "${folder.pdfCount} PDF(s)",
                                        tone = PillTone.COBALT,
                                    )
                                    if (selectedRecipientFolder == null) {
                                        TextButton(
                                            onClick = { openedRecipientFolderId = folder.folderId },
                                            modifier = Modifier.testTag("recipient_folder_open_folder_${folder.folderId}"),
                                        ) { Text("Open") }
                                    }
                                }
                                if (selectedRecipientFolder != null) {
                                folder.documents.filter { pdf ->
                                    libraryQuery.isBlank() ||
                                        folder.name.lowercase().contains(libraryQuery) ||
                                        pdf.title.lowercase().contains(libraryQuery)
                                }.forEach { pdf ->
                                    val binding = screen.grants.bindings.firstOrNull { it.activationRef == pdf.activationRef }
                                    HorizontalDivider()
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .widthIn(max = 560.dp)
                                            .fillMaxWidth()
                                            .testTag("recipient_folder_document_${pdf.activationRef}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.74f),
                                                shape = MaterialTheme.shapes.small,
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Description,
                                                    contentDescription = "PDF document",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(9.dp).size(19.dp),
                                                )
                                            }
                                            Text(
                                                pdf.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                "${pdf.pageCount} pages • ${(pdf.fileSizeBytes / 1024).coerceAtLeast(1)} KB",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (binding == null) {
                                                Text(
                                                    "Not bound on this device • Activate this PDF on the approved device.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.testTag("recipient_folder_unbound_${pdf.activationRef}"),
                                                )
                                            } else {
                                                val accessIssue = screen.grants.accessIssues[binding.deviceId]
                                                val accessIssueCode = screen.grants.accessIssueCodes[binding.deviceId]
                                                if (accessIssueCode != null || !accessIssue.isNullOrBlank()) {
                                                    val issueLabel = when (accessIssueCode) {
                                                        "DEVICE_POLICY_BANNED" -> "Registered key blocked"
                                                        "DEVICE_REVOKED" -> "Device revoked"
                                                        "CAPTURE_TEMPORARY_BAN" -> accessIssue?.takeIf { it.isNotBlank() } ?: "Temporary policy restriction"
                                                        "DOCUMENT_DISABLED" -> "Access paused"
                                                        else -> accessIssue?.takeIf { it.isNotBlank() }
                                                            ?: "Access unavailable. Contact the Owner."
                                                    }
                                                    val issueAction = when (accessIssueCode) {
                                                        "DEVICE_POLICY_BANNED" -> "Owner review required"
                                                        "DEVICE_REVOKED" -> "Owner action required"
                                                        "CAPTURE_TEMPORARY_BAN" -> "Temporary restriction • server-enforced expiry"
                                                        "DOCUMENT_DISABLED" -> "Wait for Owner re-enable"
                                                        else -> null
                                                    }
                                                    Text(
                                                        "Access unavailable",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.testTag("recipient_folder_access_status_${pdf.activationRef}"),
                                                    )
                                                    Text(
                                                        issueLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.testTag("recipient_folder_issue_label_${pdf.activationRef}"),
                                                    )
                                                    issueAction?.let { action ->
                                                        Text(
                                                            action,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.testTag("recipient_folder_issue_action_${pdf.activationRef}"),
                                                        )
                                                    }
                                                } else {
                                                    val expiry = formatRecipientFolderAccessExpiry(pdf.accessExpiresAt)
                                                    Text(
                                                        if (expiry.isBlank()) "Access active" else "Access active • Expires $expiry",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier.testTag("recipient_folder_access_status_${pdf.activationRef}"),
                                                    )
                                                }
                                            }
                                        }
                                        if (binding != null) {
                                            val canOpenDocument = !uiState.isBusy &&
                                                screen.grants.accessIssueCodes[binding.deviceId] == null &&
                                                screen.grants.accessIssues[binding.deviceId].isNullOrBlank()
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("open_document_button")
                                                    .semantics {
                                                        if (!canOpenDocument) disabled()
                                                    },
                                            ) {
                                                Button(
                                                    onClick = { onOpenDocument(binding) },
                                                    enabled = canOpenDocument,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("recipient_folder_open_${pdf.activationRef}"),
                                                ) { Text("Open") }
                                            }
                                        }
                                    }
                                }
                                    val expiredFolderBindings = folder.documents.mapNotNull { pdf ->
                                        val expiry = runCatching { Instant.parse(pdf.accessExpiresAt) }.getOrNull()
                                        val bound = screen.grants.bindings.firstOrNull { it.activationRef == pdf.activationRef }
                                        val issueCode = bound?.let { screen.grants.accessIssueCodes[it.deviceId] }
                                        if (
                                            expiry != null &&
                                            expiry <= Instant.now() &&
                                            bound != null &&
                                            issueCode !in setOf("DEVICE_REVOKED", "DEVICE_POLICY_BANNED", "CAPTURE_TEMPORARY_BAN", "DOCUMENT_DISABLED")
                                        ) bound else null
                                    }.distinctBy { it.deviceId }
                                    if (expiredFolderBindings.isNotEmpty()) {
                                        Button(
                                            onClick = { onRequestFolderRenewal(expiredFolderBindings) },
                                            enabled = !uiState.isBusy,
                                            modifier = Modifier.fillMaxWidth().testTag("recipient_folder_request_renewal"),
                                        ) {
                                            Text("Request renewal for ${expiredFolderBindings.size} expired PDF(s)")
                                        }
                                }
                            }
                        }
                    }
                                    }
                                    repeat(folderGridColumns - folderRow.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    if (
                        libraryQuery.isNotBlank() &&
                        screen.grants.bindings.none { binding ->
                            binding.activationRef !in folderedActivationRefs &&
                                (libraryQuery.isBlank() || binding.documentTitle.lowercase().contains(libraryQuery))
                        } &&
                        uiState.recipientFolders.none { folder ->
                            folder.name.lowercase().contains(libraryQuery) ||
                                folder.documents.any { it.title.lowercase().contains(libraryQuery) }
                        }
                    ) {
                        EditorialCard(modifier = Modifier.testTag("recipient_library_no_results")) {
                            Text("No matching documents or folders", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Try another PDF or folder name, or clear your search.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { recipientLibrarySearch = "" }) {
                                Text("Clear search")
                            }
                        }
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
                    if (recipientWorkspaceSection == RecipientWorkspaceSection.PROFILE) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                                RecipientProfileCard(bindings = screen.grants.bindings)
                            }
                        }
                    }
                    if (recipientWorkspaceSection == RecipientWorkspaceSection.ACTIVITY) {
                        if (uiState.notifications.isEmpty()) {
                            FolioGlassPanel {
                                Text(
                                    "You're all caught up",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Access updates, renewal decisions and document notices will appear here when the Owner sends them.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (uiState.notifications.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Notifications", style = MaterialTheme.typography.titleLarge)
                            SecurityStatusPill(
                                label = "${uiState.notifications.count { !it.isRead }} unread",
                                tone = if (uiState.notifications.any { !it.isRead }) PillTone.COBALT else PillTone.EMERALD,
                            )
                        }
                        uiState.notifications.forEach { notification ->
                            FolioGlassPanel {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        notification.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!notification.isRead) {
                                        SecurityStatusPill(label = "NEW", tone = PillTone.COBALT)
                                    }
                                }
                                Text(
                                    notification.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(notification.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val notificationBinding = screen.grants.bindings.firstOrNull { it.deviceId == notification.sourceBindingDeviceId }
                                    ?: screen.grants.bindings.firstOrNull { it.deviceId == notification.deviceId }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!notification.isRead && notificationBinding != null) {
                                        TextButton(
                                            onClick = { onMarkNotificationRead(notificationBinding, notification.notificationId) },
                                            modifier = Modifier.testTag("recipient_notification_mark_read"),
                                        ) {
                                            Text("Mark Read")
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            if (!notification.isRead && notificationBinding != null) {
                                                onMarkNotificationRead(notificationBinding, notification.notificationId)
                                            }
                                            onOpenNotification(notification)
                                        },
                                        modifier = Modifier.testTag("recipient_notification_open_${notification.notificationId}"),
                                    ) {
                                        Text("Open")
                                    }
                                }
                            }
                        }
                    }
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
    accessIssueCode: String?,
    statusBanner: String?,
    onOpenDocument: () -> Unit,
    onRenewToken: () -> Unit,
    onUnlinkDevice: () -> Unit,
) {
    val secLevel = KeySecurityLevel.fromApi(binding.keySecurityLevel)
    // Legacy TEE/StrongBox labels originated on the client and were never server-attested.
    val secTone = PillTone.AMBER

    FolioGlassPanel {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SecurityStatusPill(
                label = when (accessIssueCode) {
                    "CAPTURE_TEMPORARY_BAN" -> "Temporary hold"
                    "DEVICE_POLICY_BANNED" -> "Registered key blocked"
                    "DEVICE_REVOKED" -> "Device revoked"
                    "DOCUMENT_DISABLED" -> "Access paused"
                    else -> "Authorized"
                },
                tone = if (accessIssueCode == null) PillTone.COBALT else PillTone.AMBER,
                icon = Icons.Outlined.Description,
            )
            SecurityStatusPill(
                label = when (accessIssueCode) {
                    "CAPTURE_TEMPORARY_BAN" -> "Temporary policy restriction • server-enforced expiry"
                    "DEVICE_POLICY_BANNED" -> "Owner review required"
                    "DEVICE_REVOKED" -> "Owner action required"
                    "DOCUMENT_DISABLED" -> "Wait for Owner re-enable"
                    else -> when {
                        hasActiveToken -> "Session active"
                        tokenExpiresAtEpochSec > 0L && tokenExpiresAtEpochSec <= java.time.Instant.now().epochSecond ->
                            "Session expired • Owner approval required"
                        else -> "Session renews on open"
                    }
                },
                tone = if (hasActiveToken && accessIssueCode == null) PillTone.EMERALD else PillTone.AMBER,
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(
                    Icons.Outlined.Description,
                    contentDescription = "PDF document",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp).size(24.dp),
                )
            }
            Text(
                text = binding.documentTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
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
            enabled = !isBusy && accessIssueCode == null,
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
                Text(
                    when (accessIssueCode) {
                        "CAPTURE_TEMPORARY_BAN" -> "Temporarily unavailable"
                        "DEVICE_POLICY_BANNED", "DEVICE_REVOKED" -> "Blocked — Owner review"
                        "DOCUMENT_DISABLED" -> "Document access paused"
                        else -> stringResource(R.string.open_protected_pdf)
                    },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = onRenewToken,
                enabled = !isBusy && accessIssueCode !in setOf(
                    "CAPTURE_TEMPORARY_BAN", "DEVICE_POLICY_BANNED", "DEVICE_REVOKED", "DOCUMENT_DISABLED",
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("renew_token_button"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasActiveToken) "Renew Access" else "Request Renewal")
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
            modifier = Modifier.weight(0.42f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.weight(0.58f),
            style = if (isMono) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            softWrap = true,
        )
    }
}

private fun formatRecipientFolderAccessExpiry(raw: String): String {
    if (raw.isBlank()) return ""
    return try {
        DateTimeFormatter.ofPattern("dd MMM, HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.parse(raw))
    } catch (_: Exception) {
        raw.take(16)
    }
}
