package com.example.ui.experience

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VaultRepository
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperiencePageTheme
import com.example.ui.experience.design.FolioVaultExperienceTheme
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioExperienceMotion
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioVaultAtmosphereDetails
import com.example.ui.experience.design.FolioVaultAtmosphereGradient
import com.example.ui.experience.design.rememberFolioExperienceAnimationsEnabled
import com.example.ui.experience.layout.FolioExperienceAdaptiveScaffold
import com.example.ui.experience.layout.rememberFolioExperienceFoldInfo
import com.example.ui.experience.layout.FolioExperienceNavigationItem
import com.example.ui.experience.owner.FolioOwnerAccessScreen
import com.example.ui.experience.owner.FolioOwnerActivityScreen
import com.example.ui.experience.owner.FolioOwnerChatScreen
import com.example.ui.experience.owner.FolioOwnerDevicesScreen
import com.example.ui.experience.owner.FolioOwnerDocumentDetailScreen
import com.example.ui.experience.owner.FolioOwnerDocumentsScreen
import com.example.ui.experience.owner.FolioOwnerOverviewScreen
import com.example.ui.experience.owner.FolioOwnerProfileScreen
import com.example.ui.experience.owner.FolioOwnerSecurityScreen
import com.example.ui.experience.owner.FolioOwnerUploadScreen
import com.example.ui.experience.reader.FolioProtectedDocumentReaderScreen
import com.example.ui.experience.reader.FolioDocumentPreparationScreen
import com.example.ui.experience.recipient.FolioRecipientAccessScreen
import com.example.ui.experience.recipient.FolioRecipientActivityScreen
import com.example.ui.experience.recipient.FolioRecipientChatPicker
import com.example.ui.experience.recipient.FolioRecipientConversationScreen
import com.example.ui.experience.recipient.FolioRecipientDeviceProfileScreen
import com.example.ui.experience.recipient.FolioRecipientGrantDetailScreen
import com.example.ui.experience.recipient.FolioRecipientHomeScreen
import com.example.ui.experience.recipient.FolioRecipientLibraryScreen
import com.example.ui.experience.shared.FolioExperienceErrorPanel
import com.example.ui.experience.shared.FolioExperienceLoadingPanel
import com.example.ui.experience.vault.FolioExperienceAuthorizationReveal
import com.example.ui.experience.vault.FolioExperienceConnectionSetup
import com.example.ui.experience.vault.FolioExperienceWelcome
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import androidx.compose.foundation.layout.BoxWithConstraints
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.experience.design.FolioExperienceNaturalPhoto
import com.example.ui.experience.design.FolioNaturalPhotoVariant
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private enum class FolioExperienceWorkspace {
    CONNECTION,
    WELCOME,
    OWNER,
    RECIPIENT,
}

@Composable
private fun FolioExperienceSaveablePane(
    stateHolder: SaveableStateHolder,
    key: String,
    content: @Composable () -> Unit,
) {
    stateHolder.SaveableStateProvider(key, content)
}


private enum class FolioOwnerDestination(
    val id: String,
    val title: String,
    val compact: String,
    val icon: ImageVector,
) {
    OVERVIEW("overview", "Overview", "Home", Icons.Outlined.Dashboard),
    DOCUMENTS("documents", "Documents", "Files", Icons.Outlined.FolderOpen),
    DEVICES("devices", "Devices", "Devices", Icons.Outlined.Devices),
    MESSAGES("messages", "Messages", "Chat", Icons.Outlined.ChatBubbleOutline),
    ACTIVITY("activity", "Activity", "Activity", Icons.Outlined.NotificationsNone),
    SECURITY("security", "Security", "Security", Icons.Outlined.Security),
    PROFILE("profile", "Profile", "Profile", Icons.Outlined.PersonOutline),
}

private enum class FolioRecipientDestination(
    val id: String,
    val title: String,
    val compact: String,
    val icon: ImageVector,
) {
    HOME("home", "Home", "Home", Icons.Outlined.Dashboard),
    LIBRARY("library", "My folder", "Folder", Icons.Outlined.FolderOpen),
    MESSAGES("messages", "Messages", "Chat", Icons.Outlined.ChatBubbleOutline),
    ACTIVITY("activity", "Activity", "Activity", Icons.Outlined.NotificationsNone),
    PROFILE("profile", "This device", "Device", Icons.Outlined.PersonOutline),
}

/**
 * New zero-based presentation orchestrator.
 *
 * It accepts only the existing state holders and viewmodels; no authorization, API or
 * cryptographic logic is reimplemented here. MainActivity currently composes this root;
 * runtime and device-level acceptance remain a separate, still-pending gate.
 */
@Composable
fun FolioVaultExperienceRoot(
    ownerState: OwnerUiState,
    recipientState: RecipientUiState,
    ownerViewModel: OwnerViewModel,
    recipientViewModel: RecipientViewModel,
    renderHeavyVisuals: Boolean = true,
    startAtWelcomeForTests: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var workspace by rememberSaveable {
        mutableStateOf(
            if (startAtWelcomeForTests) FolioExperienceWorkspace.WELCOME.name
            else FolioExperienceWorkspace.CONNECTION.name,
        )
    }
    var ownerDestination by rememberSaveable { mutableStateOf(FolioOwnerDestination.OVERVIEW.id) }
    var ownerAuthorizationRevealPending by rememberSaveable { mutableStateOf(false) }
    var ownerTransientRoute by rememberSaveable { mutableStateOf("") }
    var selectedOwnerDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var ownerUploadSourceCleanup by remember { mutableStateOf<(() -> Unit)?>(null) }

    var recipientDestination by rememberSaveable { mutableStateOf(FolioRecipientDestination.HOME.id) }
    var selectedRecipientDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var recipientDetailOpen by rememberSaveable { mutableStateOf(false) }
    var selectedRecipientChatDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var recipientBeforeAddDestination by rememberSaveable { mutableStateOf(FolioRecipientDestination.HOME.id) }
    var connectionSetupResolved by rememberSaveable { mutableStateOf(false) }
    var awaitingConnectionHealth by rememberSaveable { mutableStateOf(false) }
    var isSavingConnection by rememberSaveable { mutableStateOf(false) }
    var connectionSetupError by rememberSaveable { mutableStateOf<String?>(null) }

    // Child pane state survives when a split-pane child leaves composition at a narrow width.
    val childPaneStateHolder = rememberSaveableStateHolder()
    val foldInfo = rememberFolioExperienceFoldInfo()
    val hasSeparatingFold = foldInfo?.isSeparating == true

    val selectedWorkspace = remember(workspace) {
        FolioExperienceWorkspace.values().firstOrNull { it.name == workspace }
            ?: FolioExperienceWorkspace.CONNECTION
    }

    LaunchedEffect(ownerState.isAuthenticated, ownerTransientRoute) {
        if (!ownerState.isAuthenticated && ownerTransientRoute == "upload") {
            ownerUploadSourceCleanup?.invoke()
            ownerUploadSourceCleanup = null
            ownerTransientRoute = ""
            ownerDestination = FolioOwnerDestination.DOCUMENTS.id
        }
    }

    val initialConnectionLoadComplete =
        !ownerState.isCheckingSession &&
            !recipientState.isBusy &&
            recipientState.screenState !is RecipientScreenState.Bootstrapping

    LaunchedEffect(
        initialConnectionLoadComplete,
        ownerState.serverUrl,
        recipientState.serverUrl,
    ) {
        if (!connectionSetupResolved && initialConnectionLoadComplete) {
            val savedServerUrl = ownerState.serverUrl.takeIf {
                it.isNotBlank() && it != VaultRepository.DEFAULT_PLACEHOLDER_URL
            } ?: recipientState.serverUrl.takeIf {
                it.isNotBlank() && it != VaultRepository.DEFAULT_PLACEHOLDER_URL
            }

            if (savedServerUrl != null) {
                ownerViewModel.updateServerUrl(savedServerUrl)
                recipientViewModel.updateServerUrl(savedServerUrl)
                isSavingConnection = true
                awaitingConnectionHealth = true
                ownerViewModel.checkServiceHealth()
            }
            connectionSetupResolved = true
        }
    }

    LaunchedEffect(
        awaitingConnectionHealth,
        ownerState.isHealthBusy,
        ownerState.serviceHealth,
        ownerState.healthError,
    ) {
        if (awaitingConnectionHealth && !ownerState.isHealthBusy) {
            when {
                ownerState.serviceHealth?.status == "ok" -> {
                    awaitingConnectionHealth = false
                    isSavingConnection = false
                    connectionSetupError = null
                    workspace = FolioExperienceWorkspace.WELCOME.name
                }
                !ownerState.healthError.isNullOrBlank() -> {
                    awaitingConnectionHealth = false
                    isSavingConnection = false
                    connectionSetupError = ownerState.healthError
                }
                ownerState.serviceHealth != null -> {
                    awaitingConnectionHealth = false
                    isSavingConnection = false
                    connectionSetupError = "The server responded but did not report a healthy vault status."
                }
            }
        }
    }
    val boundGrants = (recipientState.screenState as? RecipientScreenState.BoundVault)?.grants
    val recipientBindings = boundGrants?.bindings.orEmpty()
    val selectedRecipientBinding = recipientBindings.firstOrNull {
        it.deviceId == selectedRecipientDeviceId
    } ?: recipientBindings.firstOrNull()
    val selectedOwnerDocument = ownerState.documents.firstOrNull {
        it.documentId == selectedOwnerDocumentId
    }
    val recipientChatDeviceId = selectedRecipientChatDeviceId ?: recipientState.chatBindingDeviceId
    val selectedRecipientChatBinding = recipientBindings.firstOrNull {
        it.deviceId == recipientChatDeviceId
    }

    val ownerUnreadCount = ownerState.chatConversations.sumOf {
        it.unreadCount.coerceAtLeast(0)
    }
    val pendingRenewalIds = ownerState.renewalRequests.map { it.id }.toSet()
    val ownerActivityBadgeCount = ownerState.renewalRequests.size +
        ownerState.activityNotifications.count { notification ->
            !notification.isRead && !(
                notification.notificationType.equals("RENEWAL_REQUESTED", ignoreCase = true) &&
                    notification.relatedId?.let(pendingRenewalIds::contains) == true
                )
        }
    val ownerItems = remember(ownerUnreadCount, ownerActivityBadgeCount) {
        FolioOwnerDestination.values().map {
            FolioExperienceNavigationItem(
                id = it.id,
                label = it.title,
                compactLabel = it.compact,
                icon = it.icon,
                badgeCount = when (it) {
                    FolioOwnerDestination.MESSAGES -> ownerUnreadCount
                    FolioOwnerDestination.ACTIVITY -> ownerActivityBadgeCount
                    else -> 0
                },
            )
        }
    }
    val recipientUnreadNotifications = recipientState.notifications.count { !it.isRead }
    val recipientItems = remember(recipientUnreadNotifications) {
        FolioRecipientDestination.values().map {
            FolioExperienceNavigationItem(
                id = it.id,
                label = it.title,
                compactLabel = it.compact,
                icon = it.icon,
                badgeCount = if (it == FolioRecipientDestination.ACTIVITY) recipientUnreadNotifications else 0,
            )
        }
    }

    LaunchedEffect(ownerState.isAuthenticated) {
        if (ownerState.isAuthenticated) {
            ownerAuthorizationRevealPending = true
        }
    }

    // Keep navigation badges fresh across every screen in the active workspace.
    // The Owner Activity and Recipient Activity pages do not own background polling.
    LaunchedEffect(selectedWorkspace, ownerState.isAuthenticated, ownerState.serviceHealth) {
        if (
            selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerState.isAuthenticated &&
            ownerState.serviceHealth?.status == "ok"
        ) {
            while (true) {
                ownerViewModel.refreshChatInbox()
                ownerViewModel.refreshActivity()
                delay(30_000L)
            }
        }
    }

    LaunchedEffect(selectedWorkspace, recipientBindings.map { it.deviceId }) {
        if (
            selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            recipientBindings.isNotEmpty()
        ) {
            while (true) {
                recipientViewModel.refreshNotifications(recipientBindings)
                delay(30_000L)
            }
        }
    }

    LaunchedEffect(
        selectedWorkspace,
        ownerState.isAuthenticated,
        ownerState.isBusy,
        ownerState.hasLoadedDocuments,
        ownerState.isLoadingDocuments,
        ownerState.serviceHealth,
    ) {
        if (selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerState.isAuthenticated &&
            ownerState.serviceHealth?.status == "ok" &&
            !ownerState.hasLoadedDocuments &&
            !ownerState.isLoadingDocuments &&
            !ownerState.isBusy
        ) {
            ownerViewModel.refreshDocuments()
        }
    }

    LaunchedEffect(recipientBindings.map { it.deviceId }) {
        val validDeviceIds = recipientBindings.map { it.deviceId }
        if (selectedRecipientDeviceId == null || selectedRecipientDeviceId !in validDeviceIds) {
            selectedRecipientDeviceId = recipientBindings.firstOrNull()?.deviceId
            recipientDetailOpen = false
        }
        if (selectedRecipientChatDeviceId != null && selectedRecipientChatDeviceId !in validDeviceIds) {
            recipientViewModel.clearChatState()
            selectedRecipientChatDeviceId = null
        }
    }

    BackHandler(
        enabled = selectedWorkspace != FolioExperienceWorkspace.WELCOME &&
            selectedWorkspace != FolioExperienceWorkspace.CONNECTION &&
            !recipientState.viewer.isOpen &&
            !recipientState.activationRevealPending &&
            !(selectedWorkspace == FolioExperienceWorkspace.OWNER && ownerState.isBusy) &&
            !(selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
                (recipientState.isBusy || recipientState.isChatBusy)),
    ) {
        when (selectedWorkspace) {
            FolioExperienceWorkspace.CONNECTION,
            FolioExperienceWorkspace.WELCOME -> Unit
            FolioExperienceWorkspace.OWNER -> {
                when {
                    !ownerState.isAuthenticated -> {
                        ownerViewModel.updatePassphrase("")
                        ownerViewModel.setSensitiveCredentialInputPresent(false)
                        ownerTransientRoute = ""
                        selectedOwnerDocumentId = null
                        workspace = FolioExperienceWorkspace.WELCOME.name
                    }
                    ownerAuthorizationRevealPending -> {
                        ownerAuthorizationRevealPending = false
                        workspace = FolioExperienceWorkspace.WELCOME.name
                    }
                    ownerTransientRoute.isNotBlank() -> {
                        if (ownerTransientRoute == "upload") {
                            ownerUploadSourceCleanup?.invoke()
                            ownerUploadSourceCleanup = null
                        }
                        ownerViewModel.dismissGeneratedCode()
                        ownerTransientRoute = ""
                        selectedOwnerDocumentId = null
                        ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                    }
                    ownerDestination != FolioOwnerDestination.OVERVIEW.id -> {
                        if (ownerDestination == FolioOwnerDestination.MESSAGES.id) {
                            ownerViewModel.clearSelectedChat()
                        }
                        if (ownerDestination == FolioOwnerDestination.SECURITY.id) {
                            ownerViewModel.clearCredentialRotationInputs()
                        }
                        ownerDestination = FolioOwnerDestination.OVERVIEW.id
                    }
                    else -> workspace = FolioExperienceWorkspace.WELCOME.name
                }
            }
            FolioExperienceWorkspace.RECIPIENT -> {
                when {
                    recipientState.isPreparingDocument -> {
                        recipientViewModel.cancelPreparationWait()
                    }
                    recipientState.isAddingDocument -> {
                        recipientViewModel.cancelAddingDocument()
                        recipientViewModel.updateActivationCode("")
                        recipientDestination = recipientBeforeAddDestination
                    }
                    selectedRecipientChatDeviceId != null -> {
                        recipientViewModel.clearChatState()
                        selectedRecipientChatDeviceId = null
                    }
                    recipientDestination == FolioRecipientDestination.LIBRARY.id &&
                        recipientDetailOpen -> {
                        recipientDetailOpen = false
                    }
                    recipientDestination != FolioRecipientDestination.HOME.id &&
                        recipientState.screenState is RecipientScreenState.BoundVault -> {
                        recipientDestination = FolioRecipientDestination.HOME.id
                        selectedRecipientDeviceId = null
                        recipientDetailOpen = false
                    }
                    else -> {
                        recipientViewModel.updateActivationCode("")
                        recipientViewModel.clearChatState()
                        workspace = FolioExperienceWorkspace.WELCOME.name
                    }
                }
            }
        }
    }

    val experienceRouteKey = when {
        recipientState.viewer.isOpen -> "reader"
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            recipientState.activationRevealPending -> "recipient:authorization"
        selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerState.isAuthenticated && ownerAuthorizationRevealPending -> "owner:authorization"
        selectedWorkspace == FolioExperienceWorkspace.CONNECTION -> "connection"
        selectedWorkspace == FolioExperienceWorkspace.WELCOME -> "welcome"
        selectedWorkspace == FolioExperienceWorkspace.OWNER && !ownerState.isAuthenticated -> "owner:access"
        selectedWorkspace == FolioExperienceWorkspace.OWNER -> buildString {
            append("owner:")
            append(ownerTransientRoute.ifBlank { ownerDestination })
            if (ownerTransientRoute == "detail") {
                append(":").append(selectedOwnerDocumentId.orEmpty())
            }
        }
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            (recipientState.screenState !is RecipientScreenState.BoundVault ||
                recipientState.isAddingDocument) -> "recipient:access"
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT -> buildString {
            append("recipient:").append(recipientDestination)
            if (recipientDestination == FolioRecipientDestination.LIBRARY.id) {
                append(":").append(recipientDetailOpen)
                append(":").append(selectedRecipientDeviceId.orEmpty())
            }
            if (recipientDestination == FolioRecipientDestination.MESSAGES.id) {
                append(":").append(selectedRecipientChatDeviceId.orEmpty())
            }
        }
        else -> "welcome"
    }

    // Keep adaptive saveable state tied to the logical screen, not the selected record.
    // This preserves list search/scroll while moving between detail items or resizing panes.
    val adaptiveContentStateKey = when {
        selectedWorkspace == FolioExperienceWorkspace.OWNER && ownerState.isAuthenticated -> {
            val stateDestination = when (ownerTransientRoute) {
                "detail" -> FolioOwnerDestination.DOCUMENTS.id
                "upload" -> "upload"
                else -> ownerDestination
            }
            "owner:$stateDestination"
        }
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            recipientState.screenState is RecipientScreenState.BoundVault ->
            "recipient:$recipientDestination"
        else -> experienceRouteKey
    }

    // Nature atmosphere belongs to the environment layer across both workspaces.
    // The protected Reader is deliberately excluded so G4 remains photo-free and matte.
    val recipientNatureScene = selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
        (recipientDestination == FolioRecipientDestination.HOME.id ||
            recipientDestination == FolioRecipientDestination.LIBRARY.id)
    val naturalPhotoVariant = when {
        !renderHeavyVisuals -> null
        recipientState.viewer.isOpen -> null
        recipientState.isPreparingDocument -> null
        recipientState.activationRevealPending || ownerAuthorizationRevealPending -> null
        selectedWorkspace == FolioExperienceWorkspace.WELCOME ->
            FolioNaturalPhotoVariant.WELCOME_LAKE
        selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            (ownerDestination == FolioOwnerDestination.OVERVIEW.id ||
                ownerDestination == FolioOwnerDestination.DOCUMENTS.id) ->
            FolioNaturalPhotoVariant.RAINFOREST_CANOPY
        recipientNatureScene -> FolioNaturalPhotoVariant.RAINFOREST_CANOPY
        else -> null
    }
    val pageTheme = when {
        recipientState.viewer.isOpen -> FolioExperiencePageTheme.READER
        selectedWorkspace == FolioExperienceWorkspace.CONNECTION -> FolioExperiencePageTheme.CONNECTION
        selectedWorkspace == FolioExperienceWorkspace.WELCOME -> FolioExperiencePageTheme.WELCOME
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT && recipientState.activationRevealPending ->
            FolioExperiencePageTheme.RECIPIENT_AUTHORIZATION_REVEAL
        selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerState.isAuthenticated && ownerAuthorizationRevealPending &&
            ownerState.hasLoadedDocuments && ownerState.documentsLoadError.isNullOrBlank() ->
            FolioExperiencePageTheme.OWNER_AUTHORIZATION_REVEAL
        selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerState.isAuthenticated && ownerAuthorizationRevealPending ->
            FolioExperiencePageTheme.OWNER_ACCESS
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT && recipientState.isPreparingDocument ->
            FolioExperiencePageTheme.RECIPIENT_PREPARATION
        selectedWorkspace == FolioExperienceWorkspace.OWNER && !ownerState.isAuthenticated ->
            FolioExperiencePageTheme.OWNER_ACCESS
        selectedWorkspace == FolioExperienceWorkspace.OWNER && ownerTransientRoute == "detail" ->
            FolioExperiencePageTheme.OWNER_DOCUMENT_DETAIL
        selectedWorkspace == FolioExperienceWorkspace.OWNER && ownerTransientRoute == "upload" ->
            FolioExperiencePageTheme.OWNER_UPLOAD
        selectedWorkspace == FolioExperienceWorkspace.OWNER -> when (ownerDestination) {
            FolioOwnerDestination.OVERVIEW.id -> FolioExperiencePageTheme.OWNER_OVERVIEW
            FolioOwnerDestination.DOCUMENTS.id -> FolioExperiencePageTheme.OWNER_DOCUMENTS
            FolioOwnerDestination.DEVICES.id -> FolioExperiencePageTheme.OWNER_DEVICES
            FolioOwnerDestination.MESSAGES.id -> FolioExperiencePageTheme.OWNER_MESSAGES
            FolioOwnerDestination.ACTIVITY.id -> FolioExperiencePageTheme.OWNER_ACTIVITY
            FolioOwnerDestination.SECURITY.id -> FolioExperiencePageTheme.OWNER_SECURITY
            else -> FolioExperiencePageTheme.OWNER_PROFILE
        }
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            recipientState.screenState !is RecipientScreenState.BoundVault ->
            FolioExperiencePageTheme.RECIPIENT_ACCESS
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            recipientDestination == FolioRecipientDestination.LIBRARY.id && recipientDetailOpen ->
            FolioExperiencePageTheme.RECIPIENT_DOCUMENT
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT -> when (recipientDestination) {
            FolioRecipientDestination.HOME.id -> FolioExperiencePageTheme.RECIPIENT_HOME
            FolioRecipientDestination.LIBRARY.id -> FolioExperiencePageTheme.RECIPIENT_LIBRARY
            FolioRecipientDestination.MESSAGES.id -> FolioExperiencePageTheme.RECIPIENT_MESSAGES
            FolioRecipientDestination.ACTIVITY.id -> FolioExperiencePageTheme.RECIPIENT_ACTIVITY
            FolioRecipientDestination.PROFILE.id -> FolioExperiencePageTheme.RECIPIENT_DEVICES
            else -> FolioExperiencePageTheme.RECIPIENT_DEVICES
        }
        else -> FolioExperiencePageTheme.WELCOME
    }

    val atmosphereColors = when {
        recipientState.viewer.isOpen -> listOf(
            FolioExperienceColors.ReaderCanvas,
            FolioExperienceColors.ReaderCanvas,
        )
        selectedWorkspace == FolioExperienceWorkspace.CONNECTION ||
            selectedWorkspace == FolioExperienceWorkspace.WELCOME -> listOf(
            FolioExperienceColors.CanvasPearl,
            FolioExperienceColors.CanvasCool,
            FolioExperienceColors.NatureCanopy,
            FolioExperienceColors.OpalCyan.copy(alpha = 0.45f),
        )
        selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerDestination == FolioOwnerDestination.MESSAGES.id -> listOf(
                FolioExperienceColors.CanvasPearl,
                FolioExperienceColors.OpalLilac.copy(alpha = 0.38f),
                FolioExperienceColors.NatureMist,
                FolioExperienceColors.NatureCanopy,
            )
        selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerDestination == FolioOwnerDestination.DEVICES.id -> listOf(
                FolioExperienceColors.CanvasCool,
                FolioExperienceColors.SurfaceIce,
                FolioExperienceColors.NatureCanopy,
                FolioExperienceColors.NatureMist,
            )
        selectedWorkspace == FolioExperienceWorkspace.OWNER &&
            ownerDestination == FolioOwnerDestination.PROFILE.id -> listOf(
                FolioExperienceColors.CanvasPearl,
                FolioExperienceColors.OpalRose.copy(alpha = 0.28f),
                FolioExperienceColors.NatureMist,
                FolioExperienceColors.NatureCanopy,
            )
        selectedWorkspace == FolioExperienceWorkspace.OWNER -> listOf(
            FolioExperienceColors.CanvasPearl,
            FolioExperienceColors.SurfacePorcelain,
            FolioExperienceColors.NatureCanopy,
            FolioExperienceColors.OpalRose.copy(alpha = 0.22f),
        )
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            recipientDestination == FolioRecipientDestination.MESSAGES.id -> listOf(
                FolioExperienceColors.CanvasCool,
                FolioExperienceColors.OpalLilac.copy(alpha = 0.34f),
                FolioExperienceColors.NatureMist,
                FolioExperienceColors.NatureCanopy,
            )
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
            recipientDestination == FolioRecipientDestination.PROFILE.id -> listOf(
                FolioExperienceColors.CanvasPearl,
                FolioExperienceColors.SurfaceIce,
                FolioExperienceColors.NatureCanopy,
                FolioExperienceColors.NatureMist,
            )
        selectedWorkspace == FolioExperienceWorkspace.RECIPIENT -> listOf(
            FolioExperienceColors.CanvasCool,
            FolioExperienceColors.SurfaceIce,
            FolioExperienceColors.NatureCanopy,
            FolioExperienceColors.OpalCyan.copy(alpha = 0.48f),
        )
        else -> listOf(
            FolioExperienceColors.CanvasPearl,
            FolioExperienceColors.CanvasCool,
            FolioExperienceColors.NatureCanopy,
            FolioExperienceColors.OpalCyan.copy(alpha = 0.45f),
        )
    }

    FolioVaultExperienceTheme(pageTheme = pageTheme) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(colors = atmosphereColors)),
        ) {
            naturalPhotoVariant?.let { variant ->
                FolioExperienceNaturalPhoto(
                    variant = variant,
                    modifier = Modifier.fillMaxSize(),
                    alpha = when {
                        variant == FolioNaturalPhotoVariant.WELCOME_LAKE -> 0.34f
                        recipientNatureScene -> 0.30f
                        else -> 0.40f
                    },
                )
            }
            if (!recipientState.viewer.isOpen) {
                FolioVaultAtmosphereGradient(
                    modifier = Modifier.fillMaxSize(),
                    strength = when {
                        naturalPhotoVariant == FolioNaturalPhotoVariant.WELCOME_LAKE -> 0.82f
                        recipientNatureScene -> 0.76f
                        naturalPhotoVariant != null -> 0.82f
                        else -> 0.30f
                    },
                    pageTheme = pageTheme,
                )
            }
            if (!recipientState.viewer.isOpen) {
                FolioVaultAtmosphereDetails(Modifier.fillMaxSize())
            }
            FolioExperienceRouteTransition(
                routeKey = experienceRouteKey,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
            recipientState.viewer.isOpen -> {
                FolioProtectedDocumentReaderScreen(
                    state = recipientState,
                    viewModel = recipientViewModel,
                    onClose = {
                        recipientDestination = FolioRecipientDestination.LIBRARY.id
                    },
                    foldInfo = foldInfo,
                    modifier = modifier,
                )
            }

            selectedWorkspace == FolioExperienceWorkspace.CONNECTION -> {
                when {
                    awaitingConnectionHealth || ownerState.isHealthBusy -> {
                        FolioExperienceLoadingPanel(
                            title = "Verifying vault connection",
                            detail = "Checking that the configured server is reachable and reports a healthy service before opening the vault.",
                        )
                    }
                    !connectionSetupResolved || ownerState.isCheckingSession ||
                        recipientState.isBusy ||
                        recipientState.screenState is RecipientScreenState.Bootstrapping -> {
                        FolioExperienceLoadingPanel(
                            title = "Preparing vault connection",
                            detail = "Saved connection settings are being loaded from this device.",
                        )
                    }
                    else -> {
                        FolioExperienceConnectionSetup(
                            serverUrl = ownerState.serverUrl.takeUnless {
                                it.isBlank() || it == VaultRepository.DEFAULT_PLACEHOLDER_URL
                            }.orEmpty(),
                            isSaving = isSavingConnection,
                            errorMessage = connectionSetupError,
                            onServerUrlChange = { value ->
                                connectionSetupError = null
                                ownerViewModel.updateServerUrl(value)
                                recipientViewModel.updateServerUrl(value)
                            },
                            onContinue = {
                                if (!isSavingConnection) {
                                    isSavingConnection = true
                                    connectionSetupError = null
                                    ownerViewModel.persistConnectionServerUrl { error ->
                                        if (error == null) {
                                            awaitingConnectionHealth = true
                                            ownerViewModel.checkServiceHealth()
                                        } else {
                                            isSavingConnection = false
                                            connectionSetupError = error
                                        }
                                    }
                                }
                            },
                            renderVaultPortal = renderHeavyVisuals,
                            modifier = modifier,
                        )
                    }
                }
            }

            recipientState.activationRevealPending &&
                selectedWorkspace == FolioExperienceWorkspace.RECIPIENT -> {
                FolioExperienceAuthorizationReveal(
                    vaultCode = recipientState.authorizationRevealCode,
                    authorizationTitle = selectedRecipientBinding?.recipientLabel
                        ?.takeIf { it.isNotBlank() }
                        ?: "This device is authorized",
                    authorizationDetail = buildString {
                        selectedRecipientBinding?.documentTitle
                            ?.takeIf { it.isNotBlank() }
                            ?.let { append("Document: ").append(it).append(". ") }
                        selectedRecipientBinding?.activationRef
                            ?.takeIf { it.isNotBlank() }
                            ?.let { append("Activation reference: ").append(it).append(". ") }
                        append("The server accepted the one-time activation and the encrypted grant was saved on this device. Protected pages are fetched from the server when you open the document.")
                    },
                    continueLabel = "Open Recipient library",
                    onContinue = {
                        recipientViewModel.updateActivationCode("")
                        recipientViewModel.consumeActivationReveal()
                        recipientDestination = FolioRecipientDestination.HOME.id
                    },
                    onBack = {
                        recipientViewModel.updateActivationCode("")
                        recipientViewModel.consumeActivationReveal()
                        workspace = FolioExperienceWorkspace.WELCOME.name
                    },
                    renderVaultPortal = renderHeavyVisuals,
                    modifier = modifier,
                )
            }

            selectedWorkspace == FolioExperienceWorkspace.OWNER &&
                ownerState.isAuthenticated &&
                ownerAuthorizationRevealPending -> {
                when {
                    ownerState.isLoadingDocuments || !ownerState.hasLoadedDocuments -> {
                        FolioExperienceLoadingPanel(
                            title = "Verifying Owner workspace",
                            detail = "The server session is valid. Document access is being loaded before the vault opens.",
                        )
                    }
                    !ownerState.documentsLoadError.isNullOrBlank() -> {
                        FolioExperienceErrorPanel(
                            title = "Owner documents could not be loaded",
                            detail = ownerState.documentsLoadError.orEmpty(),
                            retryLabel = "Retry document verification",
                            onRetry = ownerViewModel::refreshDocuments,
                        )
                    }
                    else -> FolioExperienceAuthorizationReveal(
                        authorizationTitle = "Owner access verified",
                        authorizationDetail = "The vault server verified the Owner passphrase or restored session, and the Owner document list was loaded. You can now manage the documents and device grants authorized for this Owner session.",
                        continueLabel = "Open Owner workspace",
                        onContinue = {
                            ownerAuthorizationRevealPending = false
                            ownerDestination = FolioOwnerDestination.OVERVIEW.id
                        },
                        onBack = {
                            ownerAuthorizationRevealPending = false
                            workspace = FolioExperienceWorkspace.WELCOME.name
                        },
                        renderVaultPortal = renderHeavyVisuals,
                        modifier = modifier,
                    )
                }
            }

            selectedWorkspace == FolioExperienceWorkspace.WELCOME -> {
                FolioExperienceWelcome(
                    onOwnerSelected = {
                        workspace = FolioExperienceWorkspace.OWNER.name
                    },
                    onRecipientSelected = {
                        workspace = FolioExperienceWorkspace.RECIPIENT.name
                    },
                    onChangeServer = {
                        connectionSetupError = null
                        workspace = FolioExperienceWorkspace.CONNECTION.name
                    },
                    renderVaultPortal = renderHeavyVisuals,
                    modifier = modifier,
                )
            }

            selectedWorkspace == FolioExperienceWorkspace.OWNER &&
                !ownerState.isAuthenticated -> {
                FolioOwnerAccessScreen(
                    state = ownerState,
                    viewModel = ownerViewModel,
                    onBack = {
                        ownerViewModel.updatePassphrase("")
                        ownerViewModel.setSensitiveCredentialInputPresent(false)
                        workspace = FolioExperienceWorkspace.WELCOME.name
                    },
                    modifier = modifier,
                )
            }

            selectedWorkspace == FolioExperienceWorkspace.OWNER -> {
                FolioExperienceAdaptiveScaffold(
                    items = ownerItems,
                    foldInfo = foldInfo,
                    selectedItemId = ownerDestination,
                    contentStateKey = adaptiveContentStateKey,
                    onItemSelected = { next ->
                        if (!ownerState.isBusy) {
                            if (ownerTransientRoute == "upload") {
                                ownerUploadSourceCleanup?.invoke()
                                ownerUploadSourceCleanup = null
                            }
                            if (
                                ownerDestination == FolioOwnerDestination.MESSAGES.id &&
                                next != FolioOwnerDestination.MESSAGES.id
                            ) {
                                ownerViewModel.clearSelectedChat()
                            }
                            if (
                                ownerDestination == FolioOwnerDestination.SECURITY.id &&
                                next != FolioOwnerDestination.SECURITY.id
                            ) {
                                ownerViewModel.clearCredentialRotationInputs()
                            }
                            if (ownerState.latestGeneratedCode != null) {
                                ownerViewModel.dismissGeneratedCode()
                            }
                            ownerTransientRoute = ""
                            selectedOwnerDocumentId = null
                            ownerDestination = next
                        }
                    },
                    modifier = modifier,
                ) {
                    Column(Modifier.fillMaxSize()) {
                        FolioExperienceWorkspaceHeader(
                            workspace = "OWNER",
                            destination = FolioOwnerDestination.values()
                                .firstOrNull { it.id == ownerDestination }?.title ?: "Workspace",
                            enabled = !ownerState.isBusy,
                            onSwitchWorkspace = {
                                if (ownerTransientRoute == "upload") {
                                    ownerUploadSourceCleanup?.invoke()
                                    ownerUploadSourceCleanup = null
                                }
                                ownerViewModel.updatePassphrase("")
                                ownerViewModel.clearSelectedChat()
                                ownerViewModel.clearCredentialRotationInputs()
                                ownerViewModel.setSensitiveCredentialInputPresent(false)
                                ownerViewModel.dismissGeneratedCode()
                                ownerAuthorizationRevealPending = false
                                ownerTransientRoute = ""
                                selectedOwnerDocumentId = null
                                workspace = FolioExperienceWorkspace.WELCOME.name
                            },
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 1440.dp)
                                .fillMaxWidth()
                                .align(Alignment.CenterHorizontally),
                        ) {
                            when (ownerTransientRoute) {
                                "upload" -> FolioOwnerUploadScreen(
                                    state = ownerState,
                                    viewModel = ownerViewModel,
                                    onBack = {
                                        ownerUploadSourceCleanup?.invoke()
                                        ownerUploadSourceCleanup = null
                                        ownerTransientRoute = ""
                                        ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                    },
                                    onUploadAccepted = {
                                        ownerUploadSourceCleanup?.invoke()
                                        ownerUploadSourceCleanup = null
                                        ownerTransientRoute = ""
                                        ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                    },
                                    onRegisterExitCleanup = { expected, replacement ->
                                        if (expected == null || ownerUploadSourceCleanup === expected) {
                                            ownerUploadSourceCleanup = replacement
                                        }
                                    },
                                )

                                "detail" -> {
                                    BoxWithConstraints(Modifier.fillMaxSize()) {
                                        val useSplit = !hasSeparatingFold && maxWidth >= 680.dp && maxHeight >= 640.dp && selectedOwnerDocument != null
                                        if (useSplit) {
                                            Row(
                                                Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                                            ) {
                                                FolioExperienceSaveablePane(childPaneStateHolder, "owner:documents:list") {
                                                    FolioOwnerDocumentsScreen(
                                                        state = ownerState,
                                                        onOpenDocument = { selectedOwnerDocumentId = it },
                                                        onUpload = {
                                                            ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                            ownerTransientRoute = "upload"
                                                        },
                                                        onRefresh = ownerViewModel::refreshDocuments,
                                                        modifier = Modifier.weight(0.88f).fillMaxSize().semantics { paneTitle = "Owner document list" },
                                                    )
                                                }
                                                FolioExperienceSaveablePane(childPaneStateHolder, "owner:document-detail:" + selectedOwnerDocumentId.orEmpty()) {
                                                    FolioOwnerDocumentDetailScreen(
                                                        document = selectedOwnerDocument!!,
                                                        state = ownerState,
                                                        viewModel = ownerViewModel,
                                                        onBack = {
                                                            ownerViewModel.dismissGeneratedCode()
                                                            selectedOwnerDocumentId = null
                                                            ownerTransientRoute = ""
                                                            ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                        },
                                                        modifier = Modifier.weight(1.12f).fillMaxSize().semantics { paneTitle = "Owner document details" },
                                                    )
                                                }
                                            }
                                        } else if (selectedOwnerDocument != null) {
                                            FolioExperienceSaveablePane(childPaneStateHolder, "owner:document-detail:" + selectedOwnerDocumentId.orEmpty()) {
                                                FolioOwnerDocumentDetailScreen(
                                                    document = selectedOwnerDocument,
                                                    state = ownerState,
                                                    viewModel = ownerViewModel,
                                                    onBack = {
                                                        ownerViewModel.dismissGeneratedCode()
                                                        selectedOwnerDocumentId = null
                                                        ownerTransientRoute = ""
                                                        ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                    },
                                                )
                                            }
                                        } else {
                                            FolioExperienceSaveablePane(childPaneStateHolder, "owner:documents:list") {
                                                FolioOwnerDocumentsScreen(
                                                    state = ownerState,
                                                    onOpenDocument = { selectedOwnerDocumentId = it },
                                                    onUpload = {
                                                            ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                            ownerTransientRoute = "upload"
                                                        },
                                                    onRefresh = ownerViewModel::refreshDocuments,
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> when (ownerDestination) {
                                    FolioOwnerDestination.OVERVIEW.id -> FolioOwnerOverviewScreen(
                                        state = ownerState,
                                        viewModel = ownerViewModel,
                                        onOpenDocuments = { ownerDestination = FolioOwnerDestination.DOCUMENTS.id },
                                        onOpenDocument = {
                                            selectedOwnerDocumentId = it
                                            ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                            ownerTransientRoute = "detail"
                                        },
                                        onOpenDevices = { ownerDestination = FolioOwnerDestination.DEVICES.id },
                                        onOpenChat = { ownerDestination = FolioOwnerDestination.MESSAGES.id },
                                        onUpload = {
                                                        ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                        ownerTransientRoute = "upload"
                                                    },
                                        onOpenActivity = { ownerDestination = FolioOwnerDestination.ACTIVITY.id },
                                    )

                                    FolioOwnerDestination.DOCUMENTS.id -> FolioExperienceSaveablePane(childPaneStateHolder, "owner:documents:list") {
                                        FolioOwnerDocumentsScreen(
                                            state = ownerState,
                                            onOpenDocument = {
                                                selectedOwnerDocumentId = it
                                                ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                ownerTransientRoute = "detail"
                                            },
                                            onUpload = {
                                                            ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                            ownerTransientRoute = "upload"
                                                        },
                                            onRefresh = ownerViewModel::refreshDocuments,
                                        )
                                    }

                                    FolioOwnerDestination.DEVICES.id -> FolioOwnerDevicesScreen(
                                        state = ownerState,
                                        viewModel = ownerViewModel,
                                        hasSeparatingFold = hasSeparatingFold,
                                    )

                                    FolioOwnerDestination.MESSAGES.id -> FolioOwnerChatScreen(
                                        state = ownerState,
                                        viewModel = ownerViewModel,
                                        documents = ownerState.documents,
                                        hasSeparatingFold = hasSeparatingFold,
                                    )

                                    FolioOwnerDestination.ACTIVITY.id -> FolioOwnerActivityScreen(
                                        state = ownerState,
                                        viewModel = ownerViewModel,
                                        onBack = { ownerDestination = FolioOwnerDestination.OVERVIEW.id },
                                        onOpenChat = { ownerDestination = FolioOwnerDestination.MESSAGES.id },
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    FolioOwnerDestination.SECURITY.id -> FolioOwnerSecurityScreen(
                                        state = ownerState,
                                        viewModel = ownerViewModel,
                                    )

                                    FolioOwnerDestination.PROFILE.id -> FolioOwnerProfileScreen(
                                        state = ownerState,
                                    )

                                    else -> FolioOwnerOverviewScreen(
                                        state = ownerState,
                                        viewModel = ownerViewModel,
                                        onOpenDocuments = { ownerDestination = FolioOwnerDestination.DOCUMENTS.id },
                                        onOpenDocument = {
                                            selectedOwnerDocumentId = it
                                            ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                            ownerTransientRoute = "detail"
                                        },
                                        onOpenDevices = { ownerDestination = FolioOwnerDestination.DEVICES.id },
                                        onOpenChat = { ownerDestination = FolioOwnerDestination.MESSAGES.id },
                                        onUpload = {
                                                        ownerDestination = FolioOwnerDestination.DOCUMENTS.id
                                                        ownerTransientRoute = "upload"
                                                    },
                                        onOpenActivity = { ownerDestination = FolioOwnerDestination.ACTIVITY.id },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            selectedWorkspace == FolioExperienceWorkspace.RECIPIENT &&
                (recipientState.screenState !is RecipientScreenState.BoundVault ||
                    recipientState.isAddingDocument) -> {
                FolioRecipientAccessScreen(
                    state = recipientState,
                    viewModel = recipientViewModel,
                    onBack = {
                        recipientViewModel.updateActivationCode("")
                        if (recipientState.isAddingDocument) {
                            recipientViewModel.cancelAddingDocument()
                            recipientDestination = recipientBeforeAddDestination
                        } else {
                            recipientViewModel.clearChatState()
                            workspace = FolioExperienceWorkspace.WELCOME.name
                        }
                    },
                    modifier = modifier,
                )
            }

            selectedWorkspace == FolioExperienceWorkspace.RECIPIENT -> {
                FolioExperienceAdaptiveScaffold(
                    items = recipientItems,
                    foldInfo = foldInfo,
                    selectedItemId = recipientDestination,
                    contentStateKey = adaptiveContentStateKey,
                    onItemSelected = { next ->
                        if (!recipientState.isBusy && !recipientState.isChatBusy) {
                            if (recipientState.isPreparingDocument && next != recipientDestination) {
                                recipientViewModel.cancelPreparationWait()
                            }
                            recipientDestination = next
                            recipientDetailOpen = false
                            if (next != FolioRecipientDestination.MESSAGES.id) {
                                selectedRecipientChatDeviceId = null
                                recipientViewModel.clearChatState()
                            }
                        }
                    },
                    modifier = modifier,
                ) {
                    Column(Modifier.fillMaxSize()) {
                        FolioExperienceWorkspaceHeader(
                            workspace = "RECIPIENT",
                            destination = FolioRecipientDestination.values()
                                .firstOrNull { it.id == recipientDestination }?.title ?: "Workspace",
                            enabled = !recipientState.isBusy && !recipientState.isChatBusy,
                            onSwitchWorkspace = {
                                recipientViewModel.cancelPreparationWait()
                                recipientViewModel.updateActivationCode("")
                                recipientViewModel.clearChatState()
                                selectedRecipientChatDeviceId = null
                                workspace = FolioExperienceWorkspace.WELCOME.name
                            },
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 1440.dp)
                                .fillMaxWidth()
                                .align(Alignment.CenterHorizontally),
                        ) {
                            if (recipientState.isPreparingDocument) {
                                FolioDocumentPreparationScreen(
                                    state = recipientState,
                                    onRetry = {
                                        selectedRecipientBinding?.let(
                                            recipientViewModel::retryProtectedDocumentPreparation,
                                        )
                                    },
                                    onContinueLater = recipientViewModel::cancelPreparationWait,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                            when (recipientDestination) {
                                FolioRecipientDestination.HOME.id -> FolioRecipientHomeScreen(
                                    state = recipientState,
                                    onSelectGrant = {
                                        selectedRecipientDeviceId = it
                                        recipientDetailOpen = true
                                        recipientDestination = FolioRecipientDestination.LIBRARY.id
                                    },
                                    onOpenLibrary = { recipientDestination = FolioRecipientDestination.LIBRARY.id },
                                    onRetryLocalAccess = recipientViewModel::initialize,
                                    onOpenChat = {
                                        selectedRecipientChatDeviceId = null
                                        recipientViewModel.clearChatState()
                                        recipientDestination = FolioRecipientDestination.MESSAGES.id
                                    },
                                    onOpenProfile = { recipientDestination = FolioRecipientDestination.PROFILE.id },
                                    onAddDocument = {
                                        recipientBeforeAddDestination = recipientDestination
                                        recipientViewModel.addAnotherDocument()
                                    },
                                )

                                FolioRecipientDestination.LIBRARY.id -> {
                                    BoxWithConstraints(Modifier.fillMaxSize()) {
                                        val useSplit = !hasSeparatingFold && maxWidth >= 680.dp && maxHeight >= 640.dp &&
                                            recipientDetailOpen &&
                                            selectedRecipientBinding != null
                                        if (useSplit) {
                                            Row(
                                                Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                                            ) {
                                                FolioExperienceSaveablePane(childPaneStateHolder, "recipient:library:list") {
                                                    FolioRecipientLibraryScreen(
                                                        state = recipientState,
                                                        selectedDeviceId = selectedRecipientDeviceId,
                                                        onSelectGrant = {
                                                            selectedRecipientDeviceId = it
                                                            recipientDetailOpen = true
                                                        },
                                                        onAddDocument = {
                                                            recipientBeforeAddDestination = recipientDestination
                                                            recipientViewModel.addAnotherDocument()
                                                        },
                                                        onRetryLocalAccess = recipientViewModel::initialize,
                                                        modifier = Modifier.weight(0.88f).fillMaxSize().semantics { paneTitle = "Recipient document library" },
                                                    )
                                                }
                                                FolioExperienceSaveablePane(childPaneStateHolder, "recipient:grant-detail:" + selectedRecipientDeviceId.orEmpty()) {
                                                    FolioRecipientGrantDetailScreen(
                                                        binding = selectedRecipientBinding!!,
                                                        state = recipientState,
                                                        viewModel = recipientViewModel,
                                                        onBack = { recipientDetailOpen = false },
                                                        onOpenChat = {
                                                            recipientViewModel.clearChatState()
                                                            selectedRecipientChatDeviceId = selectedRecipientBinding.deviceId
                                                            recipientDestination = FolioRecipientDestination.MESSAGES.id
                                                        },
                                                        modifier = Modifier.weight(1.12f).fillMaxSize().semantics { paneTitle = "Recipient document details" },
                                                    )
                                                }
                                            }
                                        } else if (recipientDetailOpen && selectedRecipientBinding != null) {
                                            FolioExperienceSaveablePane(childPaneStateHolder, "recipient:grant-detail:" + selectedRecipientDeviceId.orEmpty()) {
                                                FolioRecipientGrantDetailScreen(
                                                    binding = selectedRecipientBinding,
                                                    state = recipientState,
                                                    viewModel = recipientViewModel,
                                                    onBack = { recipientDetailOpen = false },
                                                    onOpenChat = {
                                                        recipientViewModel.clearChatState()
                                                        selectedRecipientChatDeviceId = selectedRecipientBinding.deviceId
                                                        recipientDestination = FolioRecipientDestination.MESSAGES.id
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        } else {
                                            FolioExperienceSaveablePane(childPaneStateHolder, "recipient:library:list") {
                                                FolioRecipientLibraryScreen(
                                                    state = recipientState,
                                                    selectedDeviceId = selectedRecipientDeviceId,
                                                    onSelectGrant = {
                                                        selectedRecipientDeviceId = it
                                                        recipientDetailOpen = true
                                                    },
                                                    onAddDocument = {
                                                        recipientBeforeAddDestination = recipientDestination
                                                        recipientViewModel.addAnotherDocument()
                                                    },
                                                    onRetryLocalAccess = recipientViewModel::initialize,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                }

                                FolioRecipientDestination.MESSAGES.id -> {
                                    BoxWithConstraints(Modifier.fillMaxSize()) {
                                        val useSplit = !hasSeparatingFold && maxWidth >= 680.dp && maxHeight >= 640.dp
                                        if (useSplit) {
                                            Row(
                                                Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                                            ) {
                                                FolioExperienceSaveablePane(childPaneStateHolder, "recipient:chat:picker") {
                                                    FolioRecipientChatPicker(
                                                        bindings = recipientBindings,
                                                        selectedDeviceId = recipientChatDeviceId,
                                                        onSelect = { selectedRecipientChatDeviceId = it.deviceId },
                                                        busy = recipientState.isChatBusy,
                                                        onBack = {
                                                            recipientViewModel.clearChatState()
                                                            selectedRecipientChatDeviceId = null
                                                            recipientDestination = FolioRecipientDestination.HOME.id
                                                        },
                                                        modifier = Modifier.weight(0.86f).fillMaxSize().semantics { paneTitle = "Recipient conversations" },
                                                    )
                                                }
                                                if (selectedRecipientChatBinding != null) {
                                                    FolioExperienceSaveablePane(childPaneStateHolder, "recipient:chat:conversation:" + selectedRecipientChatDeviceId.orEmpty()) {
                                                        FolioRecipientConversationScreen(
                                                            binding = selectedRecipientChatBinding,
                                                            state = recipientState,
                                                            viewModel = recipientViewModel,
                                                            onBack = {
                                                                recipientViewModel.clearChatState()
                                                                selectedRecipientChatDeviceId = null
                                                            },
                                                            modifier = Modifier.weight(1.14f).fillMaxSize().semantics { paneTitle = "Recipient conversation" },
                                                        )
                                                    }
                                                } else {
                                                    FolioG1SignatureSurface(
                                                        modifier = Modifier.weight(1.14f).fillMaxSize(),
                                                        contentPadding = PaddingValues(FolioExperienceSpace.Lg),
                                                    ) {
                                                        FolioExperienceSectionHeading(
                                                            title = "Choose a conversation",
                                                            supportingText = "Select a document on the left to open its Owner conversation.",
                                                        )
                                                    }
                                                }
                                            }
                                        } else if (selectedRecipientChatBinding != null) {
                                            FolioExperienceSaveablePane(childPaneStateHolder, "recipient:chat:conversation:" + selectedRecipientChatDeviceId.orEmpty()) {
                                                FolioRecipientConversationScreen(
                                                    binding = selectedRecipientChatBinding,
                                                    state = recipientState,
                                                    viewModel = recipientViewModel,
                                                    onBack = {
                                                        recipientViewModel.clearChatState()
                                                        selectedRecipientChatDeviceId = null
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        } else {
                                            FolioExperienceSaveablePane(childPaneStateHolder, "recipient:chat:picker") {
                                                FolioRecipientChatPicker(
                                                    bindings = recipientBindings,
                                                    selectedDeviceId = recipientChatDeviceId,
                                                    onSelect = { selectedRecipientChatDeviceId = it.deviceId },
                                                    busy = recipientState.isChatBusy,
                                                    onBack = {
                                                        recipientViewModel.clearChatState()
                                                        selectedRecipientChatDeviceId = null
                                                        recipientDestination = FolioRecipientDestination.HOME.id
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                }

                                FolioRecipientDestination.ACTIVITY.id -> FolioRecipientActivityScreen(
                                    state = recipientState,
                                    viewModel = recipientViewModel,
                                    bindings = recipientBindings,
                                    onBack = { recipientDestination = FolioRecipientDestination.HOME.id },
                                    modifier = Modifier.fillMaxSize(),
                                )

                                FolioRecipientDestination.PROFILE.id -> FolioRecipientDeviceProfileScreen(
                                    state = recipientState,
                                    onAddDocument = {
                                        recipientBeforeAddDestination = recipientDestination
                                        recipientViewModel.addAnotherDocument()
                                    },
                                    onRetryLocalAccess = recipientViewModel::initialize,
                                    modifier = Modifier.fillMaxSize(),
                                )

                                else -> FolioRecipientHomeScreen(
                                    state = recipientState,
                                    onSelectGrant = {
                                        selectedRecipientDeviceId = it
                                        recipientDetailOpen = true
                                        recipientDestination = FolioRecipientDestination.LIBRARY.id
                                    },
                                    onOpenLibrary = { recipientDestination = FolioRecipientDestination.LIBRARY.id },
                                    onRetryLocalAccess = recipientViewModel::initialize,
                                    onOpenChat = {
                                        selectedRecipientChatDeviceId = null
                                        recipientViewModel.clearChatState()
                                        recipientDestination = FolioRecipientDestination.MESSAGES.id
                                    },
                                    onOpenProfile = { recipientDestination = FolioRecipientDestination.PROFILE.id },
                                    onAddDocument = {
                                        recipientBeforeAddDestination = recipientDestination
                                        recipientViewModel.addAnotherDocument()
                                    },
                                )
                            }
                            }
                        }
                    }
                }
            }
            }
                }
        }
    }
}

@Composable
private fun FolioExperienceRouteTransition(
    routeKey: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val animationsEnabled = rememberFolioExperienceAnimationsEnabled()
    val density = LocalDensity.current
    val entryOffsetPx = with(density) { 8.dp.toPx() }
    val alpha = remember { Animatable(1f) }
    val translationX = remember { Animatable(0f) }

    LaunchedEffect(routeKey, animationsEnabled, entryOffsetPx) {
        if (!animationsEnabled) {
            alpha.snapTo(1f)
            translationX.snapTo(0f)
        } else {
            alpha.snapTo(0.94f)
            translationX.snapTo(entryOffsetPx)
            coroutineScope {
                launch {
                    alpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(FolioExperienceMotion.ContentTransitionMs),
                    )
                }
                launch {
                    translationX.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(FolioExperienceMotion.ContentTransitionMs),
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationX = translationX.value
        },
        content = content,
    )
}

@Composable
private fun FolioExperienceWorkspaceHeader(
    workspace: String,
    destination: String,
    enabled: Boolean = true,
    onSwitchWorkspace: () -> Unit,
) {
    FolioG1SignatureSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = FolioExperienceSpace.Sm,
                vertical = FolioExperienceSpace.Xs,
            ),
        contentPadding = PaddingValues(horizontal = FolioExperienceSpace.Md, vertical = FolioExperienceSpace.Sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    workspace,
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioExperienceColors.BlueCoreDeep,
                    letterSpacing = 1.2.sp,
                )
                Text(
                    destination,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            TextButton(
                onClick = onSwitchWorkspace,
                enabled = enabled,
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Switch role")
            }
        }
    }
}
