package com.example.ui.screens.redesign

import android.provider.OpenableColumns
import android.provider.Settings
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.delay
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.AppRoleTab
import com.example.data.OwnerDocumentItemDto
import com.example.data.DeviceSummaryDto
import com.example.security.PersistedDeviceBinding
import com.example.ui.designsystem.*
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState

private enum class OwnerDestination { OVERVIEW, DOCUMENTS, DEVICES, CHAT, SECURITY, PROFILE }
private enum class RecipientDestination { HOME, LIBRARY, MESSAGES }

private data class PickedPdf(val name: String, val bytes: ByteArray)

@Composable
fun FolioVaultRedesignedShell(
    recipientState: RecipientUiState,
    ownerState: OwnerUiState,
    onSensitiveCredentialInputChange: (Boolean) -> Unit,
    onServerUrlChange: (String) -> Unit,
    onActivationCodeChange: (String) -> Unit,
    onActivate: () -> Unit,
    onRecipientRetryInitialize: () -> Unit,
    onCancelActivation: (() -> Unit)?,
    onAddDocument: () -> Unit,
    onRenewToken: (PersistedDeviceBinding) -> Unit,
    onOpenDocument: (PersistedDeviceBinding) -> Unit,
    onUnlinkDevice: (PersistedDeviceBinding) -> Unit,
    onOwnerServerUrlChange: (String) -> Unit,
    onOwnerPassphraseChange: (String) -> Unit,
    onOwnerSignIn: () -> Unit,
    onOwnerRefresh: () -> Unit,
    onOwnerHealthRefresh: () -> Unit,
    onOwnerUpload: (ByteArray, String, String, String, String) -> Unit,
    onGenerateCode: (String) -> Unit,
    onDismissGeneratedCode: () -> Unit,
    onToggleDocumentAccess: (String, Boolean) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onRotateCredential: (String, String) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onOwnerSignOut: () -> Unit,
    onOwnerChatRefresh: () -> Unit,
    onOwnerChatOpen: (String) -> Unit,
    onOwnerChatCreateRequest: (String, String) -> Unit,
    onOwnerChatDecision: (String, Boolean) -> Unit,
    onOwnerChatSend: (String) -> Unit,
    onOwnerChatResetPolicy: (String) -> Unit,
    onRecipientChatLoad: (PersistedDeviceBinding) -> Unit,
    onRecipientChatStart: (PersistedDeviceBinding, String) -> Unit,
    onRecipientChatDecision: (PersistedDeviceBinding, String, Boolean) -> Unit,
    onRecipientChatSend: (PersistedDeviceBinding, String) -> Unit,
    onRecipientChatClear: () -> Unit,
    themeMode: FolioVaultThemeMode,
    onThemeModeChange: (FolioVaultThemeMode) -> Unit,
    protectedViewer: @Composable () -> Unit,
) {
    var activeRole by rememberSaveable { mutableStateOf(AppRoleTab.RECIPIENT) }
    var hasEnteredVault by rememberSaveable { mutableStateOf(false) }
    var ownerDestination by rememberSaveable { mutableStateOf(OwnerDestination.OVERVIEW.name) }
    var recipientDestination by rememberSaveable { mutableStateOf(RecipientDestination.HOME.name) }
    var selectedRecipientDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedOwnerDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var hasShownOwnerReveal by rememberSaveable { mutableStateOf(false) }
    var hasShownRecipientReveal by rememberSaveable { mutableStateOf(false) }
    var revealRole by rememberSaveable { mutableStateOf<String?>(null) }
    var showUploadDialog by rememberSaveable { mutableStateOf(false) }
    var pickedPdf by remember { mutableStateOf<PickedPdf?>(null) }
    var uploadBufferTransferred by remember { mutableStateOf(false) }
    var uploadResultPending by remember { mutableStateOf(false) }
    var uploadHasStarted by remember { mutableStateOf(false) }
    var uploadFeedback by remember { mutableStateOf<String?>(null) }
    var uploadingPdfName by remember { mutableStateOf<String?>(null) }
    val currentPickedPdf by rememberUpdatedState(pickedPdf)
    val currentUploadBufferTransferred by rememberUpdatedState(uploadBufferTransferred)
    var pickError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val motionDisabled = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val recipientWorkspaceAuthorized =
        recipientState.screenState is RecipientScreenState.BoundVault && !recipientState.isAddingDocument
    val roleSwitchEnabled =
        !recipientState.isBusy &&
            !ownerState.isBusy &&
            !showUploadDialog &&
            !uploadResultPending &&
            ownerState.latestGeneratedCode == null

    LaunchedEffect(ownerState.isAuthenticated, uploadResultPending) {
        if (!ownerState.isAuthenticated) {
            selectedOwnerDocumentId = null
            ownerDestination = OwnerDestination.OVERVIEW.name
            hasShownOwnerReveal = false
            if (revealRole == AppRoleTab.OWNER.name) revealRole = null
            if (showUploadDialog && !uploadResultPending) {
                showUploadDialog = false
                pickedPdf?.bytes?.fill(0)
                pickedPdf = null
                uploadBufferTransferred = false
                uploadFeedback = null
                pickError = null
                uploadingPdfName = null
            }
        }
    }

    LaunchedEffect(recipientState.screenState, recipientState.isAddingDocument) {
        if (recipientState.screenState !is RecipientScreenState.BoundVault) {
            hasShownRecipientReveal = false
            if (revealRole == AppRoleTab.RECIPIENT.name) revealRole = null
        }
    }

    val isOwnerSubsection = hasEnteredVault &&
        activeRole == AppRoleTab.OWNER &&
        ownerState.isAuthenticated &&
        selectedOwnerDocumentId == null &&
        OwnerDestination.valueOf(ownerDestination) != OwnerDestination.OVERVIEW
    val isOwnerSignIn = hasEnteredVault && activeRole == AppRoleTab.OWNER && !ownerState.isAuthenticated
    val isRecipientInitialActivation = hasEnteredVault && activeRole == AppRoleTab.RECIPIENT &&
        recipientState.screenState is RecipientScreenState.NeedsActivation &&
        !recipientState.isAddingDocument
    val isRecipientLibrarySubsection = hasEnteredVault &&
        activeRole == AppRoleTab.RECIPIENT &&
        recipientState.screenState is RecipientScreenState.BoundVault &&
        !recipientState.isAddingDocument &&
        recipientDestination == RecipientDestination.LIBRARY.name &&
        selectedRecipientDeviceId == null
    BackHandler(
        enabled = isOwnerSubsection ||
            (isOwnerSignIn && !ownerState.isBusy && !ownerState.isCheckingSession) ||
            (isRecipientInitialActivation && !recipientState.isBusy) ||
            (isRecipientLibrarySubsection && !recipientState.isBusy),
    ) {
        when {
            isOwnerSubsection -> ownerDestination = OwnerDestination.OVERVIEW.name
            isRecipientLibrarySubsection -> recipientDestination = RecipientDestination.HOME.name
            isOwnerSignIn -> {
                onOwnerPassphraseChange("")
                hasEnteredVault = false
            }
            isRecipientInitialActivation -> {
                onCancelActivation?.invoke()
                hasEnteredVault = false
            }
        }
    }

    LaunchedEffect(hasEnteredVault, activeRole, ownerState.isAuthenticated, recipientWorkspaceAuthorized, motionDisabled) {
        if (!hasEnteredVault) return@LaunchedEffect
        val shouldReveal = when (activeRole) {
            AppRoleTab.OWNER -> ownerState.isAuthenticated && !hasShownOwnerReveal
            AppRoleTab.RECIPIENT -> recipientWorkspaceAuthorized && !hasShownRecipientReveal
        }
        if (shouldReveal) {
            if (activeRole == AppRoleTab.OWNER) hasShownOwnerReveal = true
            else hasShownRecipientReveal = true
            revealRole = activeRole.name
            delay(if (motionDisabled) 80L else 1380L)
            revealRole = null
        }
    }

    LaunchedEffect(
        ownerState.isBusy,
        ownerState.statusBanner,
        ownerState.errorBanner,
        uploadResultPending,
    ) {
        if (uploadResultPending) {
            if (ownerState.isBusy) {
                uploadHasStarted = true
            }
            val uploadSucceeded = uploadHasStarted &&
                ownerState.statusBanner?.startsWith("Prepared '") == true
            if (uploadSucceeded) {
                uploadResultPending = false
                uploadHasStarted = false
                uploadingPdfName = null
                uploadFeedback = null
                showUploadDialog = false
            } else if (uploadHasStarted && !ownerState.isBusy) {
                uploadResultPending = false
                uploadHasStarted = false
                uploadingPdfName = null
                if (ownerState.errorBanner != null) {
                    uploadFeedback = ownerState.errorBanner
                } else {
                    uploadFeedback = "The upload ended without a server confirmation. Review the document list before retrying."
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!currentUploadBufferTransferred) currentPickedPdf?.bytes?.fill(0)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val name = context.contentResolver.query(
                    uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }?.takeIf { it.isNotBlank() } ?: "document.pdf"
                val bytes = readOwnerPdfBounded(context, uri)
                if (bytes == null) {
                    pickedPdf?.bytes?.fill(0)
                    pickedPdf = null
                    uploadBufferTransferred = false
                    uploadFeedback = null
                    pickError = "Choose a valid PDF no larger than 20 MB."
                } else {
                    pickedPdf?.bytes?.fill(0)
                    uploadBufferTransferred = false
                    pickedPdf = PickedPdf(name, bytes)
                    uploadFeedback = null
                    pickError = null
                }
            } catch (_: Exception) {
                pickedPdf?.bytes?.fill(0)
                pickedPdf = null
                uploadBufferTransferred = false
                pickError = "The selected PDF could not be read. Choose another file."
            }
        }
    }

    if (recipientState.viewer.isOpen) {
        protectedViewer()
        return
    }

    if (!hasEnteredVault) {
        VaultWelcomeScreen(
            onEnterRecipient = {
                activeRole = AppRoleTab.RECIPIENT
                hasEnteredVault = true
            },
            onEnterOwner = {
                activeRole = AppRoleTab.OWNER
                hasEnteredVault = true
            },
        )
        return
    }

    val revealRoleToShow = if (!hasEnteredVault) null else revealRole ?: when (activeRole) {
        AppRoleTab.OWNER -> if (ownerState.isAuthenticated && !hasShownOwnerReveal) AppRoleTab.OWNER.name else null
        AppRoleTab.RECIPIENT -> if (recipientWorkspaceAuthorized && !hasShownRecipientReveal) AppRoleTab.RECIPIENT.name else null
    }
    if (revealRoleToShow != null) {
        VaultUnlockRevealScreen(
            role = revealRoleToShow,
            motionDisabled = motionDisabled,
        )
        return
    }

    FolioVaultAtmosphere(
        scene = FolioVaultAtmosphereScene.MISTY_FOREST,
        photoOpacity = 0.16f,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val widthClass = classifyFolioVaultWindowWidth(maxWidth)
            val wideLayout = widthClass == FolioVaultWindowWidthClass.EXPANDED
            val recipientSplitLayout = maxWidth >= 1160.dp
            val ownerSplitLayout = maxWidth >= 1160.dp
            val recipientHasLibrary = recipientState.screenState is RecipientScreenState.BoundVault &&
                !recipientState.isAddingDocument
            val shouldShowNavigation =
                (activeRole == AppRoleTab.OWNER && ownerState.isAuthenticated) ||
                (activeRole == AppRoleTab.RECIPIENT && recipientHasLibrary)
            val addAction = {
                if (activeRole == AppRoleTab.RECIPIENT) {
                    hasShownRecipientReveal = false
                    recipientDestination = RecipientDestination.LIBRARY.name
                    selectedRecipientDeviceId = null
                    onAddDocument()
                } else {
                    pickedPdf = null
                    pickError = null
                    uploadFeedback = null
                    uploadingPdfName = null
                    uploadResultPending = false
                    uploadHasStarted = false
                    showUploadDialog = true
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    FolioVaultHeader(
                        role = activeRole,
                        enabled = roleSwitchEnabled,
                        expandedWorkspace = wideLayout && shouldShowNavigation,
                        ownerDestination = ownerDestination,
                        recipientDestination = recipientDestination,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        onRoleChange = { nextRole ->
                            when {
                                activeRole == AppRoleTab.RECIPIENT && nextRole == AppRoleTab.OWNER -> {
                                    onCancelActivation?.invoke()
                                    onRecipientChatClear()
                                }
                                activeRole == AppRoleTab.OWNER && nextRole == AppRoleTab.RECIPIENT -> {
                                    onOwnerPassphraseChange("")
                                    recipientDestination = RecipientDestination.HOME.name
                                    selectedRecipientDeviceId = null
                                }
                            }
                            activeRole = nextRole
                        },
                    )
                },
                bottomBar = {
                    if (!wideLayout && shouldShowNavigation) {
                        FolioVaultNavigation(
                            role = activeRole,
                            recipientBusy = recipientState.isBusy,
                            recipientDestination = recipientDestination,
                            onRecipientDestination = {
                                selectedRecipientDeviceId = null
                                if (it != RecipientDestination.MESSAGES) onRecipientChatClear()
                                recipientDestination = it.name
                            },
                            ownerDestination = ownerDestination,
                            onOwnerDestination = {
                                selectedOwnerDocumentId = null
                                ownerDestination = it.name
                            },
                            onAddDocument = {
                                selectedRecipientDeviceId = null
                                recipientDestination = RecipientDestination.LIBRARY.name
                                addAction()
                            },
                        )
                    }
                },
            ) { padding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (wideLayout && shouldShowNavigation) {
                        FolioVaultSideNavigation(
                            role = activeRole,
                            recipientBusy = recipientState.isBusy,
                            ownerBusy = ownerState.isBusy || uploadResultPending,
                            recipientDestination = recipientDestination,
                            onRecipientDestination = {
                                selectedRecipientDeviceId = null
                                if (it != RecipientDestination.MESSAGES) onRecipientChatClear()
                                recipientDestination = it.name
                            },
                            ownerDestination = ownerDestination,
                            onOwnerDestination = {
                                selectedOwnerDocumentId = null
                                ownerDestination = it.name
                            },
                            onAddDocument = {
                                selectedRecipientDeviceId = null
                                recipientDestination = RecipientDestination.LIBRARY.name
                                addAction()
                            },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 1120.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                        when (activeRole) {
                            AppRoleTab.RECIPIENT -> when (val state = recipientState.screenState) {
                                RecipientScreenState.Bootstrapping -> LoadingPanel("Preparing your device vault")
                                is RecipientScreenState.BootstrapFailed -> Column(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    EmptyStateCard(
                                        "Saved device vault unavailable",
                                        state.reason,
                                        "Retry",
                                        onRecipientRetryInitialize,
                                    )
                                    TextButton(
                                        onClick = {
                                            onCancelActivation?.invoke()
                                            hasEnteredVault = false
                                        },
                                    ) {
                                        Text("Back to vault welcome")
                                    }
                                }
                                RecipientScreenState.NeedsActivation -> RecipientActivationScreen(
                                    recipientState,
                                    onServerUrlChange,
                                    onActivationCodeChange,
                                    onActivate,
                                    onBack = {
                                        onCancelActivation?.invoke()
                                        hasEnteredVault = false
                                    },
                                )
                                is RecipientScreenState.BoundVault -> {
                                    if (recipientState.isAddingDocument) {
                                        RecipientActivationScreen(
                                            recipientState, onServerUrlChange, onActivationCodeChange,
                                            onActivate,
                                            onBack = {
                                                hasShownRecipientReveal = true
                                                onCancelActivation?.invoke()
                                            },
                                        )
                                    } else if (
                                        recipientDestination == RecipientDestination.HOME.name &&
                                        selectedRecipientDeviceId == null
                                    ) {
                                        RecipientHomeScreen(
                                            state = recipientState,
                                            onOpenLibrary = {
                                                recipientDestination = RecipientDestination.LIBRARY.name
                                            },
                                            onAddDocument = {
                                                hasShownRecipientReveal = false
                                                addAction()
                                            },
                                            showAddAccessAction = !wideLayout,
                                            onOpenDocumentDetails = { binding ->
                                                recipientDestination = RecipientDestination.LIBRARY.name
                                                selectedRecipientDeviceId = binding.deviceId
                                            },
                                            onReadDocument = onOpenDocument,
                                        )
                                    } else if (recipientDestination == RecipientDestination.MESSAGES.name) {
                                        RecipientMessagesScreen(
                                            bindings = state.grants.bindings,
                                            selectedDeviceId = recipientState.chatBindingDeviceId,
                                            timeline = recipientState.chatTimeline,
                                            busy = recipientState.isChatBusy,
                                            error = recipientState.chatError,
                                            status = recipientState.chatStatus,
                                            onSelectBinding = onRecipientChatLoad,
                                            onClear = onRecipientChatClear,
                                            onStartRequest = onRecipientChatStart,
                                            onDecision = onRecipientChatDecision,
                                            onSendMessage = onRecipientChatSend,
                                        )
                                    } else {
                                        val grants = state.grants
                                        val selectedGrant = selectedRecipientDeviceId?.let { id ->
                                            grants.bindings.firstOrNull { it.deviceId == id }
                                        }
                                        if (selectedGrant != null && recipientSplitLayout) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(Modifier.weight(0.94f).fillMaxHeight()) {
                                                    RecipientLibraryScreen(
                                                        state = recipientState,
                                                        selectedDeviceId = selectedRecipientDeviceId,
                                                        onAddDocument = {
                                                            hasShownRecipientReveal = false
                                                            onAddDocument()
                                                        },
                                                        showAddAction = !wideLayout,
                                                        onOpenDocument = onOpenDocument,
                                                        onUnlinkDevice = onUnlinkDevice,
                                                        onOpenDetails = { selectedRecipientDeviceId = it.deviceId },
                                                    )
                                                }
                                                Box(Modifier.weight(1.06f).fillMaxHeight()) {
                                                    RecipientDocumentDetailsScreen(
                                                        binding = selectedGrant,
                                                        tokenExpiresAtEpochSec = grants.tokenExpiresAtEpochSec[selectedGrant.deviceId] ?: 0L,
                                                        tokenActive = selectedGrant.deviceId in grants.activeTokenDeviceIds,
                                                        accessIssue = grants.accessIssues[selectedGrant.deviceId],
                                                        actionError = recipientState.errorBanner,
                                                        statusMessage = recipientState.statusBanner,
                                                        busy = recipientState.isBusy,
                                                        onBack = { selectedRecipientDeviceId = null },
                                                        onRead = { onOpenDocument(selectedGrant) },
                                                        onRenew = { onRenewToken(selectedGrant) },
                                                        onUnlink = {
                                                            onUnlinkDevice(selectedGrant)
                                                            selectedRecipientDeviceId = null
                                                        },
                                                    )
                                                }
                                            }
                                        } else if (selectedGrant != null) {
                                            RecipientDocumentDetailsScreen(
                                                binding = selectedGrant,
                                                tokenExpiresAtEpochSec = grants.tokenExpiresAtEpochSec[selectedGrant.deviceId] ?: 0L,
                                                tokenActive = selectedGrant.deviceId in grants.activeTokenDeviceIds,
                                                accessIssue = grants.accessIssues[selectedGrant.deviceId],
                                                actionError = recipientState.errorBanner,
                                                statusMessage = recipientState.statusBanner,
                                                busy = recipientState.isBusy,
                                                onBack = { selectedRecipientDeviceId = null },
                                                onRead = { onOpenDocument(selectedGrant) },
                                                onRenew = { onRenewToken(selectedGrant) },
                                                onUnlink = {
                                                    onUnlinkDevice(selectedGrant)
                                                    selectedRecipientDeviceId = null
                                                },
                                            )
                                        } else {
                                            RecipientLibraryScreen(
                                                state = recipientState,
                                                selectedDeviceId = selectedRecipientDeviceId,
                                                onAddDocument = {
                                                    hasShownRecipientReveal = false
                                                    onAddDocument()
                                                },
                                                showAddAction = !wideLayout,
                                                onOpenDocument = onOpenDocument,
                                                onUnlinkDevice = { binding ->
                                                    onUnlinkDevice(binding)
                                                    if (selectedRecipientDeviceId == binding.deviceId) {
                                                        selectedRecipientDeviceId = null
                                                    }
                                                },
                                                onOpenDetails = { selectedRecipientDeviceId = it.deviceId },
                                            )
                                        }
                                    }
                                }
                                is RecipientScreenState.Revoked -> AccessStateScreen("Device access revoked", state.reason)
                                is RecipientScreenState.Disabled -> AccessStateScreen("Document access disabled", state.reason)
                            }
                            AppRoleTab.OWNER -> {
                                if (ownerState.isCheckingSession) {
                                    LoadingPanel("Checking your Owner session")
                                } else if (!ownerState.isAuthenticated) {
                                    OwnerSignInScreen(
                                        ownerState, onOwnerServerUrlChange,
                                        onOwnerPassphraseChange, onOwnerSignIn,
                                    )
                                } else {
                                    val selectedDocument = selectedOwnerDocumentId?.let { id ->
                                        ownerState.documents.firstOrNull { it.documentId == id }
                                    }
                                    if (
                                        selectedDocument != null &&
                                        ownerSplitLayout &&
                                        OwnerDestination.valueOf(ownerDestination) == OwnerDestination.DOCUMENTS
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(Modifier.weight(0.94f).fillMaxHeight()) {
                                                OwnerDocumentsScreen(
                                                    state = ownerState,
                                                    selectedDocumentId = selectedOwnerDocumentId,
                                                    onRefresh = onOwnerRefresh,
                                                    onUpload = {
                                                        pickedPdf = null
                                                        pickError = null
                                                        uploadFeedback = null
                                                        uploadingPdfName = null
                                                        uploadResultPending = false
                                                        uploadHasStarted = false
                                                        showUploadDialog = true
                                                    },
                                                    showUploadAction = !wideLayout,
                                                    onGenerateCode = onGenerateCode,
                                                    onToggleDocumentAccess = onToggleDocumentAccess,
                                                    onOpenDocument = { selectedOwnerDocumentId = it.documentId },
                                                )
                                            }
                                            Box(Modifier.weight(1.06f).fillMaxHeight()) {
                                                OwnerDocumentDetailsScreen(
                                                    document = selectedDocument,
                                                    busy = ownerState.isBusy,
                                                    actionError = ownerState.errorBanner?.takeIf { it != ownerState.documentsLoadError },
                                                    listLoadError = ownerState.documentsLoadError,
                                                    statusMessage = ownerState.statusBanner,
                                                    onBack = { selectedOwnerDocumentId = null },
                                                    onIssueCode = { onGenerateCode(selectedDocument.documentId) },
                                                    onToggleAccess = { onToggleDocumentAccess(selectedDocument.documentId, it) },
                                                    onRevokeDevice = onRevokeDevice,
                                                )
                                            }
                                        }
                                    } else if (selectedDocument != null) {
                                        OwnerDocumentDetailsScreen(
                                            document = selectedDocument,
                                            busy = ownerState.isBusy,
                                            actionError = ownerState.errorBanner?.takeIf { it != ownerState.documentsLoadError },
                                            listLoadError = ownerState.documentsLoadError,
                                            statusMessage = ownerState.statusBanner,
                                            onBack = { selectedOwnerDocumentId = null },
                                            onIssueCode = { onGenerateCode(selectedDocument.documentId) },
                                            onToggleAccess = { onToggleDocumentAccess(selectedDocument.documentId, it) },
                                            onRevokeDevice = onRevokeDevice,
                                        )
                                    } else {
                                        when (OwnerDestination.valueOf(ownerDestination)) {
                                            OwnerDestination.OVERVIEW -> OwnerOverviewScreen(
                                                ownerState,
                                                { ownerDestination = OwnerDestination.DOCUMENTS.name },
                                                {
                                                    pickedPdf = null
                                                    pickError = null
                                                    uploadFeedback = null
                                                    uploadingPdfName = null
                                                    uploadResultPending = false
                                                    uploadHasStarted = false
                                                    showUploadDialog = true
                                                },
                                                onOwnerRefresh,
                                                onHealthRefresh = onOwnerHealthRefresh,
                                                onOpenDocument = { selectedOwnerDocumentId = it.documentId },
                                                showUploadAction = !wideLayout,
                                            )
                                            OwnerDestination.DOCUMENTS -> OwnerDocumentsScreen(
                                                state = ownerState,
                                                selectedDocumentId = selectedOwnerDocumentId,
                                                onRefresh = onOwnerRefresh,
                                                onUpload = {
                                                    pickedPdf = null
                                                    pickError = null
                                                    uploadFeedback = null
                                                    uploadingPdfName = null
                                                    uploadResultPending = false
                                                    uploadHasStarted = false
                                                    showUploadDialog = true
                                                },
                                                showUploadAction = !wideLayout,
                                                onGenerateCode = onGenerateCode,
                                                onToggleDocumentAccess = onToggleDocumentAccess,
                                                onOpenDocument = { selectedOwnerDocumentId = it.documentId },
                                            )
                                            OwnerDestination.DEVICES -> OwnerDevicesScreen(
                                                documents = ownerState.documents,
                                                busy = ownerState.isBusy,
                                                documentsLoaded = ownerState.hasLoadedDocuments,
                                                loadingDocuments = ownerState.isLoadingDocuments,
                                                error = ownerState.documentsLoadError,
                                                actionError = ownerState.errorBanner?.takeIf { it != ownerState.documentsLoadError },
                                                statusMessage = ownerState.statusBanner,
                                                onRevokeDevice = onRevokeDevice,
                                                onRefresh = onOwnerRefresh,
                                            )
                                            OwnerDestination.CHAT -> OwnerChatScreen(
                                                state = ownerState,
                                                documents = ownerState.documents,
                                                onRefresh = onOwnerChatRefresh,
                                                onOpenConversation = onOwnerChatOpen,
                                                onCreateRequest = onOwnerChatCreateRequest,
                                                onDecision = onOwnerChatDecision,
                                                onSendMessage = onOwnerChatSend,
                                                onResetDevicePolicy = onOwnerChatResetPolicy,
                                            )
                                            OwnerDestination.SECURITY -> OwnerSecurityScreen(
                                                state = ownerState,
                                                onSensitiveCredentialInputChange = onSensitiveCredentialInputChange,
                                                onRotateCredential = onRotateCredential,
                                                onRevokeAllSessions = onRevokeAllSessions,
                                                onSignOut = onOwnerSignOut,
                                            )
                                            OwnerDestination.PROFILE -> OwnerProfileScreen(
                                                ownerState,
                                                onOwnerSignOut,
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

    if (showUploadDialog) {
        OwnerUploadDialog(
            pickedPdfName = pickedPdf?.name ?: uploadingPdfName,
            pickerError = pickError ?: uploadFeedback,
            busy = ownerState.isBusy || uploadResultPending,
            onChoosePdf = { pdfPicker.launch(arrayOf("application/pdf")) },
            onDismiss = {
                if (!ownerState.isBusy && !uploadResultPending) {
                    showUploadDialog = false
                    pickedPdf?.bytes?.fill(0)
                    pickedPdf = null
                    uploadBufferTransferred = false
                    uploadFeedback = null
                    pickError = null
                    uploadingPdfName = null
                }
            },
            onSubmit = { title, recipient, note ->
                val file = pickedPdf
                if (file != null && !uploadResultPending) {
                    uploadBufferTransferred = true
                    uploadResultPending = true
                    uploadHasStarted = false
                    uploadFeedback = null
                    uploadingPdfName = file.name
                    pickedPdf = null
                    onOwnerUpload(file.bytes, file.name, title, recipient, note)
                }
            },
        )
    }

    ownerState.latestGeneratedCode?.let { code ->
        OwnerActivationCodeDialog(code.activationCode, code.expiresAt, onDismissGeneratedCode)
    }
}


@Composable
private fun FolioVaultSideNavigation(
    role: AppRoleTab,
    recipientBusy: Boolean,
    ownerBusy: Boolean,
    recipientDestination: String,
    onRecipientDestination: (RecipientDestination) -> Unit,
    ownerDestination: String,
    onOwnerDestination: (OwnerDestination) -> Unit,
    onAddDocument: () -> Unit,
) {
    FolioVaultGlassSurface(
        modifier = Modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 8.dp, end = 10.dp, bottom = 8.dp)
            .width(224.dp),
        shape = FolioVaultShape.panel,
        fill = FolioVaultPalette.GlassPearl,
        elevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 15.dp, vertical = 17.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(FolioVaultPalette.CoreBlue, FolioVaultPalette.CoreBlueDeep),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Security, contentDescription = "FolioVault", tint = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("FolioVault", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Protected documents",
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioVaultPalette.InkMuted,
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                if (role == AppRoleTab.OWNER) "OWNER WORKSPACE" else "RECIPIENT WORKSPACE",
                style = MaterialTheme.typography.labelSmall,
                color = FolioVaultPalette.InkMuted,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
            Spacer(Modifier.height(7.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (role == AppRoleTab.RECIPIENT) {
                    RecipientDestination.values().forEach { destination ->
                        val (label, icon) = when (destination) {
                            RecipientDestination.HOME -> "Home" to Icons.Default.Home
                            RecipientDestination.LIBRARY -> "Library" to Icons.Default.MenuBook
                            RecipientDestination.MESSAGES -> "Messages" to Icons.Default.Chat
                        }
                        FolioVaultSidebarItem(
                            label = label,
                            icon = icon,
                            selected = recipientDestination == destination.name,
                            onClick = { onRecipientDestination(destination) },
                        )
                        Spacer(Modifier.height(5.dp))
                    }
                    FolioVaultSidebarItem(
                        label = "Add access",
                        icon = Icons.Default.Add,
                        selected = false,
                        enabled = !recipientBusy,
                        onClick = onAddDocument,
                    )
                } else {
                    OwnerDestination.values().forEach { destination ->
                        val (label, icon) = when (destination) {
                            OwnerDestination.OVERVIEW -> "Overview" to Icons.Default.Home
                            OwnerDestination.DOCUMENTS -> "Documents" to Icons.Default.Description
                            OwnerDestination.DEVICES -> "Bound devices" to Icons.Default.Devices
                            OwnerDestination.CHAT -> "Messages" to Icons.Default.Chat
                            OwnerDestination.SECURITY -> "Security & sessions" to Icons.Default.Security
                            OwnerDestination.PROFILE -> "Profile" to Icons.Default.Person
                        }
                        FolioVaultSidebarItem(
                            label = label,
                            icon = icon,
                            selected = ownerDestination == destination.name,
                            onClick = { onOwnerDestination(destination) },
                        )
                        Spacer(Modifier.height(5.dp))
                    }
                }
    
            }


            Spacer(Modifier.height(14.dp))
            Divider(color = FolioVaultPalette.Mist)
            Spacer(Modifier.height(14.dp))
            if (role == AppRoleTab.OWNER) {
                Button(
                    onClick = onAddDocument,
                    enabled = !ownerBusy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Upload PDF")
                }
            } else {
                Text(
                    "Device-bound access",
                    style = MaterialTheme.typography.labelLarge,
                    color = FolioVaultPalette.Ink,
                )
                Text(
                    "Protected pages are requested from your vault service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun FolioVaultSidebarItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val background = if (selected) Color(0xFFE7F0FF) else Color.Transparent
    val foreground = if (selected) FolioVaultPalette.CoreBlueDeep else FolioVaultPalette.InkSecondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(FolioVaultShape.control)
            .background(background)
            .clickable(
                enabled = enabled,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(11.dp))
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) foreground else FolioVaultPalette.InkMuted,
        )
    }
}

@Composable
private fun VaultWelcomeScreen(
    onEnterRecipient: () -> Unit,
    onEnterOwner: () -> Unit,
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val transition = rememberInfiniteTransition(label = "vault-presence")
    val rotationY by transition.animateFloat(
        initialValue = if (reduceMotion) 0f else -5f,
        targetValue = if (reduceMotion) 0f else 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduceMotion) 1 else 6800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "vault-rotation",
    )
    val scale by transition.animateFloat(
        initialValue = if (reduceMotion) 1f else 0.975f,
        targetValue = if (reduceMotion) 1f else 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reduceMotion) 1 else 4200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "vault-breath",
    )

    val welcomeActions: @Composable (Boolean) -> Unit = { centered ->
        Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "FolioVault",
                style = MaterialTheme.typography.displaySmall,
                color = FolioVaultPalette.Ink,
                textAlign = if (centered) {
                    androidx.compose.ui.text.style.TextAlign.Center
                } else {
                    androidx.compose.ui.text.style.TextAlign.Start
                },
            )
            Text(
                "A quieter space for protected documents.",
                style = MaterialTheme.typography.titleLarge,
                color = FolioVaultPalette.InkSecondary,
                textAlign = if (centered) {
                    androidx.compose.ui.text.style.TextAlign.Center
                } else {
                    androidx.compose.ui.text.style.TextAlign.Start
                },
            )
            Text(
                "Choose how you access the vault. Documents appear only after the server confirms your authorization.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioVaultPalette.InkMuted,
                textAlign = if (centered) {
                    androidx.compose.ui.text.style.TextAlign.Center
                } else {
                    androidx.compose.ui.text.style.TextAlign.Start
                },
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onEnterRecipient,
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                shape = FolioVaultShape.capsule,
            ) {
                Icon(Icons.Default.MenuBook, contentDescription = null)
                Spacer(Modifier.width(9.dp))
                Text("Enter as Recipient")
            }
            OutlinedButton(
                onClick = onEnterOwner,
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                shape = FolioVaultShape.capsule,
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Spacer(Modifier.width(9.dp))
                Text("Owner access")
            }
            Spacer(Modifier.height(5.dp))
            Text(
                "DEVICE-BOUND ACCESS  ·  SERVER-VERIFIED",
                style = MaterialTheme.typography.labelSmall,
                color = FolioVaultPalette.InkMuted,
                textAlign = if (centered) {
                    androidx.compose.ui.text.style.TextAlign.Center
                } else {
                    androidx.compose.ui.text.style.TextAlign.Start
                },
            )
        }
    }

    FolioVaultAtmosphere(
        scene = FolioVaultAtmosphereScene.ALPINE_LAKE,
        photoOpacity = 0.42f,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expandedComposition = maxWidth >= 840.dp && maxHeight >= 620.dp
            if (expandedComposition) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 1120.dp)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 42.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultCoreGraphic(
                        modifier = Modifier
                            .weight(1.08f)
                            .height(500.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        yawDegrees = rotationY,
                    )
                    Box(Modifier.weight(0.92f)) {
                        welcomeActions(false)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 26.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(14.dp))
                    VaultCoreGraphic(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        yawDegrees = rotationY,
                    )
                    Spacer(Modifier.height(12.dp))
                    welcomeActions(true)
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}


@Composable
private fun VaultUnlockRevealScreen(
    role: String,
    motionDisabled: Boolean,
) {
    val progressAnimation = remember(motionDisabled) {
        Animatable(if (motionDisabled) 1f else 0f)
    }
    LaunchedEffect(progressAnimation) {
        if (!motionDisabled) {
            progressAnimation.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250),
            )
        }
    }
    val progress = progressAnimation.value
    val yaw = if (motionDisabled) 0f else -24f + 48f * progress
    val scale = if (motionDisabled) 1f else 0.78f + 0.22f * progress

    val revealStatus: @Composable (Boolean) -> Unit = { centered ->
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE7F5F0)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = FolioVaultPalette.Success)
                }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(
                        if (role == AppRoleTab.OWNER.name) "Owner session available" else "Saved device grant",
                        style = MaterialTheme.typography.labelLarge,
                        color = FolioVaultPalette.Success,
                    )
                    Text(
                        if (role == AppRoleTab.OWNER.name) "Owner workspace session" else "Stored on this device",
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioVaultPalette.InkMuted,
                    )
                }
            }
            Text(
                if (role == AppRoleTab.OWNER.name) {
                    "Opening Owner workspace"
                } else {
                    "Device grant located"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = FolioVaultPalette.Ink,
                textAlign = if (centered) {
                    androidx.compose.ui.text.style.TextAlign.Center
                } else {
                    androidx.compose.ui.text.style.TextAlign.Start
                },
            )
            Text(
                if (role == AppRoleTab.OWNER.name) {
                    "Preparing Owner workspace"
                } else {
                    "Preparing your protected library"
                },
                style = MaterialTheme.typography.titleMedium,
                color = FolioVaultPalette.InkSecondary,
                textAlign = if (centered) {
                    androidx.compose.ui.text.style.TextAlign.Center
                } else {
                    androidx.compose.ui.text.style.TextAlign.Start
                },
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(FolioVaultShape.capsule),
                color = FolioVaultPalette.CoreBlue,
                trackColor = FolioVaultPalette.Mist,
            )
            Text(
                "Opening your authorized workspace",
                style = MaterialTheme.typography.labelSmall,
                color = FolioVaultPalette.InkMuted,
            )
            Text(
                if (role == AppRoleTab.OWNER.name) {
                    "Preparing the Owner workspace from the current session."
                } else {
                    "The vault service checks authorization whenever a protected page is requested."
                },
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkSecondary,
                textAlign = if (centered) {
                    androidx.compose.ui.text.style.TextAlign.Center
                } else {
                    androidx.compose.ui.text.style.TextAlign.Start
                },
            )
        }
    }

    FolioVaultAtmosphere(
        scene = FolioVaultAtmosphereScene.MISTY_FOREST,
        photoOpacity = 0.30f,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expandedComposition = maxWidth >= 840.dp && maxHeight >= 620.dp
            if (expandedComposition) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 1120.dp)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 42.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultCoreGraphic(
                        modifier = Modifier
                            .weight(1.08f)
                            .height(500.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                alpha = progress.coerceIn(0f, 1f)
                            },
                        yawDegrees = yaw,
                        openingProgress = progress,
                    )
                    Box(Modifier.weight(0.92f)) {
                        revealStatus(false)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 620.dp)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    VaultCoreGraphic(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(330.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                alpha = progress.coerceIn(0f, 1f)
                            },
                        yawDegrees = yaw,
                        openingProgress = progress,
                    )
                    Spacer(Modifier.height(18.dp))
                    revealStatus(true)
                }
            }
        }
    }
}


@Composable
private fun FolioVaultHeader(
    role: AppRoleTab,
    enabled: Boolean,
    expandedWorkspace: Boolean,
    ownerDestination: String,
    recipientDestination: String,
    themeMode: FolioVaultThemeMode,
    onThemeModeChange: (FolioVaultThemeMode) -> Unit,
    onRoleChange: (AppRoleTab) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compactHeader = maxWidth < 420.dp
        val hasSidebar = expandedWorkspace && maxWidth >= 840.dp
        Column(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = if (hasSidebar) 20.dp else 16.dp, vertical = 10.dp),
        ) {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = FolioVaultShape.panel,
                fill = FolioVaultPalette.GlassPearl,
                elevation = 6.dp,
            ) {
                if (hasSidebar) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                when (role) {
                                    AppRoleTab.OWNER -> when (OwnerDestination.valueOf(ownerDestination)) {
                                        OwnerDestination.OVERVIEW -> "Owner overview"
                                        OwnerDestination.DOCUMENTS -> "Documents"
                                        OwnerDestination.DEVICES -> "Bound devices"
                                        OwnerDestination.CHAT -> "Messages"
                                        OwnerDestination.SECURITY -> "Security & sessions"
                                        OwnerDestination.PROFILE -> "Owner profile"
                                    }
                                    AppRoleTab.RECIPIENT -> when (RecipientDestination.valueOf(recipientDestination)) {
                                        RecipientDestination.HOME -> "Recipient home"
                                        RecipientDestination.LIBRARY -> "Recipient library"
                                        RecipientDestination.MESSAGES -> "Messages"
                                    }
                                },
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                when (role) {
                                    AppRoleTab.OWNER -> when (OwnerDestination.valueOf(ownerDestination)) {
                                        OwnerDestination.OVERVIEW -> "Service health and current protected-document status"
                                        OwnerDestination.DOCUMENTS -> "Manage uploaded documents and recipient grants"
                                        OwnerDestination.DEVICES -> "Review and revoke recipient-device bindings"
                                        OwnerDestination.CHAT -> "Secure messages with bound Recipients"
                                        OwnerDestination.SECURITY -> "Manage the Owner credential and active sessions"
                                        OwnerDestination.PROFILE -> "Local Owner profile preferences"
                                    }
                                    AppRoleTab.RECIPIENT -> when (RecipientDestination.valueOf(recipientDestination)) {
                                        RecipientDestination.HOME -> "A clear view of your saved device-bound grants"
                                        RecipientDestination.LIBRARY -> "Your device-bound protected documents"
                                        RecipientDestination.MESSAGES -> "Private messages for your device-bound grants"
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = FolioVaultPalette.InkSecondary,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FolioVaultThemeSelector(themeMode, onThemeModeChange)
                            FolioVaultRoleSwitch(role, enabled, onRoleChange)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compactHeader) 8.dp else 0.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (compactHeader) {
                                Arrangement.Start
                            } else {
                                Arrangement.SpaceBetween
                            },
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(FolioVaultPalette.CoreBlue, FolioVaultPalette.CoreBlueDeep),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Security, contentDescription = "FolioVault", tint = Color.White)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("FolioVault", style = MaterialTheme.typography.titleLarge)
                                    if (!compactHeader) {
                                        Text(
                                            "Your documents, your control",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FolioVaultPalette.InkMuted,
                                        )
                                    }
                                }
                            }
                            if (!compactHeader) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FolioVaultThemeSelector(themeMode, onThemeModeChange)
                                    FolioVaultRoleSwitch(role, enabled, onRoleChange)
                                }
                            }
                        }
                        if (compactHeader) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FolioVaultThemeSelector(themeMode, onThemeModeChange)
                                    FolioVaultRoleSwitch(role, enabled, onRoleChange)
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
private fun FolioVaultThemeSelector(
    selectedMode: FolioVaultThemeMode,
    onModeChange: (FolioVaultThemeMode) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text("Appearance · " + selectedMode.name.lowercase().replaceFirstChar { it.uppercase() })
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            FolioVaultThemeMode.values().forEach { mode ->
                DropdownMenuItem(
                    text = {
                        Text(
                            mode.name.lowercase().replaceFirstChar { it.uppercase() } +
                                if (mode == selectedMode) "  ✓" else "",
                        )
                    },
                    onClick = {
                        expanded = false
                        onModeChange(mode)
                    },
                )
            }
        }
    }
}

@Composable
private fun FolioVaultRoleSwitch(
    role: AppRoleTab,
    enabled: Boolean,
    onRoleChange: (AppRoleTab) -> Unit,
) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color(0xFFEAF1F8))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoleChoice("Recipient", role == AppRoleTab.RECIPIENT, enabled) {
            onRoleChange(AppRoleTab.RECIPIENT)
        }
        RoleChoice("Owner", role == AppRoleTab.OWNER, enabled) {
            onRoleChange(AppRoleTab.OWNER)
        }
    }
}

@Composable
private fun RoleChoice(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .semantics { this.selected = selected }
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.Transparent),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (selected) FolioVaultPalette.CoreBlueDeep else FolioVaultPalette.InkSecondary,
        ),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun FolioVaultNavigation(
    role: AppRoleTab,
    recipientBusy: Boolean,
    recipientDestination: String,
    onRecipientDestination: (RecipientDestination) -> Unit,
    ownerDestination: String,
    onOwnerDestination: (OwnerDestination) -> Unit,
    onAddDocument: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compactOwnerNavigation = maxWidth < 420.dp
        val compactRecipientNavigation = maxWidth < 380.dp
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
            shape = FolioVaultShape.panel,
            fill = FolioVaultPalette.GlassPearl,
            edge = FolioVaultPalette.GlassEdgeCool,
            elevation = 12.dp,
        ) {
            NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
                if (role == AppRoleTab.RECIPIENT) {
                    RecipientDestination.values().forEach { destination ->
                        val (label, icon) = when (destination) {
                            RecipientDestination.HOME -> "Home" to Icons.Default.Home
                            RecipientDestination.LIBRARY -> "Library" to Icons.Default.MenuBook
                            RecipientDestination.MESSAGES -> "Messages" to Icons.Default.Chat
                        }
                        NavigationBarItem(
                            selected = recipientDestination == destination.name,
                            onClick = { onRecipientDestination(destination) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            alwaysShowLabel = !compactRecipientNavigation || recipientDestination == destination.name,
                        )
                    }
                    NavigationBarItem(
                        selected = false,
                        onClick = onAddDocument,
                        enabled = !recipientBusy,
                        icon = { Icon(Icons.Default.Add, contentDescription = "Add access") },
                        label = { Text("Add access") },
                        alwaysShowLabel = !compactRecipientNavigation,
                    )
                } else {
                    OwnerDestination.values().forEach { destination ->
                        val (label, icon) = when (destination) {
                            OwnerDestination.OVERVIEW -> "Home" to Icons.Default.Home
                            OwnerDestination.DOCUMENTS -> "Docs" to Icons.Default.Description
                            OwnerDestination.DEVICES -> "Devices" to Icons.Default.Devices
                            OwnerDestination.CHAT -> "Messages" to Icons.Default.Chat
                            OwnerDestination.SECURITY -> "Security" to Icons.Default.Security
                            OwnerDestination.PROFILE -> "Profile" to Icons.Default.Person
                        }
                        NavigationBarItem(
                            selected = ownerDestination == destination.name,
                            onClick = { onOwnerDestination(destination) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            alwaysShowLabel = !compactOwnerNavigation || ownerDestination == destination.name,
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun OwnerChatScreen(
    state: OwnerUiState,
    documents: List<OwnerDocumentItemDto>,
    onRefresh: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onCreateRequest: (String, String) -> Unit,
    onDecision: (String, Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onResetDevicePolicy: (String) -> Unit,
) {
    val targets = documents
        .filter { it.isEnabled }
        .flatMap { document ->
            document.boundDevices.filter { !it.isRevoked }.map { device -> document to device }
        }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Messages", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Private conversations attached to an active document grant",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
            OutlinedButton(
                onClick = onRefresh,
                enabled = !state.isChatBusy,
                shape = FolioVaultShape.capsule,
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("Refresh")
            }
        }
        state.chatError?.let { InlineNotice(it, true) }
        state.chatStatus?.let { InlineNotice(it, false) }

        val selectedConversationId = state.selectedChatConversationId
        if (selectedConversationId != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(onClick = { onOpenConversation("") }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null)
                    Text("Inbox")
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        state.chatConversations.firstOrNull { it.id == selectedConversationId }?.recipientLabel
                            ?: "Recipient conversation",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        state.chatConversations.firstOrNull { it.id == selectedConversationId }?.documentTitle.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioVaultPalette.InkMuted,
                    )
                }
            }
            ChatConversationPanel(
                viewerRole = "owner",
                timeline = state.selectedChatTimeline,
                busy = state.isChatBusy,
                error = state.chatError,
                status = state.chatStatus,
                onReload = { onOpenConversation(selectedConversationId) },
                onDecision = onDecision,
                onStartRequest = null,
                onSendMessage = onSendMessage,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 22.dp),
            ) {
                item { Text("Inbox", style = MaterialTheme.typography.titleLarge) }
                if (state.chatConversations.isEmpty()) {
                    item {
                        EmptyStateCard(
                            "No conversations yet",
                            "Start a request for an active device grant. The Recipient must accept before normal messages can be exchanged.",
                            null,
                            {},
                        )
                    }
                }
                items(state.chatConversations, key = { it.id }) { conversation ->
                    FolioVaultGlassSurface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !state.isChatBusy) {
                            onOpenConversation(conversation.id)
                        },
                        shape = FolioVaultShape.card,
                        fill = FolioVaultPalette.GlassMilky,
                        elevation = 3.dp,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Chat, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    conversation.recipientLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusLabel(conversation.status.replaceFirstChar { it.uppercase() }, false)
                            }
                            Text(
                                conversation.documentTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = FolioVaultPalette.InkSecondary,
                            )
                            conversation.lastMessage?.let {
                                Text(
                                    it.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FolioVaultPalette.InkSecondary,
                                    maxLines = 2,
                                )
                            } ?: Text(
                                "No approved messages yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = FolioVaultPalette.InkMuted,
                            )
                            if (conversation.unreadCount > 0) {
                                Text(
                                    conversation.unreadCount.toString() + " unread",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FolioVaultPalette.CoreBlueDeep,
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Start a conversation", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Choose an active device grant and send a short request. The Recipient controls whether the conversation opens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
                if (targets.isEmpty()) {
                    item { InlineNotice("No active device grants are available for messaging.", false) }
                }
                items(targets, key = { it.second.deviceId }) { target ->
                    OwnerChatTargetCard(
                        document = target.first,
                        device = target.second,
                        busy = state.isChatBusy,
                        onCreateRequest = onCreateRequest,
                        onResetDevicePolicy = onResetDevicePolicy,
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerChatTargetCard(
    document: OwnerDocumentItemDto,
    device: DeviceSummaryDto,
    busy: Boolean,
    onCreateRequest: (String, String) -> Unit,
    onResetDevicePolicy: (String) -> Unit,
) {
    var openingMessage by rememberSaveable(device.deviceId) { mutableStateOf("") }
    var showResetConfirmation by rememberSaveable(device.deviceId) { mutableStateOf(false) }
    FolioVaultGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = FolioVaultShape.card,
        fill = FolioVaultPalette.GlassMilky,
        elevation = 3.dp,
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(device.deviceLabel.ifBlank { "Recipient device" }, style = MaterialTheme.typography.titleMedium)
                    Text(
                        document.title + " · " + document.recipientLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioVaultPalette.InkMuted,
                    )
                }
                StatusLabel(device.keySecurityLevel, false)
            }
            OutlinedTextField(
                value = openingMessage,
                onValueChange = { openingMessage = it.take(2000) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                label = { Text("Opening request") },
                placeholder = { Text("Write a brief message to the Recipient…") },
                minLines = 2,
                maxLines = 4,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onCreateRequest(device.deviceId, openingMessage.trim())
                        openingMessage = ""
                    },
                    enabled = !busy && openingMessage.isNotBlank(),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Send request")
                }
                TextButton(
                    onClick = { showResetConfirmation = true },
                    enabled = !busy,
                ) {
                    Text("Reset chat policy")
                }
            }
        }
    }
    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text("Reset messaging policy?") },
            text = {
                Text(
                    "This clears the messaging restriction state for this device key. It does not restore document access if the device or document has been revoked or disabled.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirmation = false
                    onResetDevicePolicy(device.deviceId)
                }) { Text("Reset policy") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun RecipientMessagesScreen(
    bindings: List<PersistedDeviceBinding>,
    selectedDeviceId: String?,
    timeline: com.example.data.ChatTimelineResponseDto?,
    busy: Boolean,
    error: String?,
    status: String?,
    onSelectBinding: (PersistedDeviceBinding) -> Unit,
    onClear: () -> Unit,
    onStartRequest: (PersistedDeviceBinding, String) -> Unit,
    onDecision: (PersistedDeviceBinding, String, Boolean) -> Unit,
    onSendMessage: (PersistedDeviceBinding, String) -> Unit,
) {
    var localSelectedDeviceId by rememberSaveable { mutableStateOf<String?>(selectedDeviceId) }
    LaunchedEffect(selectedDeviceId) {
        if (selectedDeviceId != null) localSelectedDeviceId = selectedDeviceId
    }
    val binding = bindings.firstOrNull { it.deviceId == (localSelectedDeviceId ?: selectedDeviceId) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Messages", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Each conversation stays scoped to its device-bound document grant.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
            if (binding != null) {
                TextButton(onClick = {
                    localSelectedDeviceId = null
                    onClear()
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null)
                    Text("Grants")
                }
            }
        }
        error?.let { InlineNotice(it, true) }
        status?.let { InlineNotice(it, false) }

        if (binding == null) {
            if (bindings.isEmpty()) {
                EmptyStateCard(
                    "No bound documents",
                    "Bind a document on this device before starting a private conversation.",
                    null,
                    {},
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(bindings, key = { it.deviceId }) { item ->
                        FolioVaultGlassSurface(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) {
                                localSelectedDeviceId = item.deviceId
                                onSelectBinding(item)
                            },
                            shape = FolioVaultShape.card,
                            fill = FolioVaultPalette.GlassMilky,
                            elevation = 3.dp,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.documentTitle.ifBlank { "Protected document" }, style = MaterialTheme.typography.titleMedium)
                                    Text(item.recipientLabel, style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = "Open messages", tint = FolioVaultPalette.InkMuted)
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                binding.documentTitle.ifBlank { "Protected document" },
                style = MaterialTheme.typography.titleMedium,
            )
            LaunchedEffect(binding.deviceId, selectedDeviceId) {
                if (binding.deviceId != selectedDeviceId || timeline == null) onSelectBinding(binding)
            }
            ChatConversationPanel(
                viewerRole = "recipient",
                timeline = timeline,
                busy = busy,
                error = error,
                status = status,
                onReload = { onSelectBinding(binding) },
                onDecision = { requestId, accept -> onDecision(binding, requestId, accept) },
                onStartRequest = { message -> onStartRequest(binding, message) },
                onSendMessage = { message -> onSendMessage(binding, message) },
            )
        }
    }
}

@Composable
private fun ChatConversationPanel(
    viewerRole: String,
    timeline: com.example.data.ChatTimelineResponseDto?,
    busy: Boolean,
    error: String?,
    status: String?,
    onReload: () -> Unit,
    onDecision: (String, Boolean) -> Unit,
    onStartRequest: ((String) -> Unit)?,
    onSendMessage: (String) -> Unit,
) {
    val messages = timeline?.messages.orEmpty()
    val pendingRequest = timeline?.requests?.firstOrNull { it.status == "pending" }
    val hasAcceptedRequest = timeline?.requests?.any { it.status == "accepted" } == true

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val online = if (viewerRole == "owner") timeline?.presence?.recipientOnline else timeline?.presence?.ownerOnline
            Text(
                when {
                    timeline == null -> "Conversation status unavailable"
                    online == true -> "Other participant active"
                    else -> "Private conversation"
                },
                style = MaterialTheme.typography.labelMedium,
                color = FolioVaultPalette.InkSecondary,
            )
            TextButton(onClick = onReload, enabled = !busy) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Text("Refresh")
            }
        }
        if (timeline == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (busy) CircularProgressIndicator() else EmptyStateCard(
                    "Conversation not loaded",
                    error ?: "Refresh to retrieve the latest request and message state.",
                    "Retry",
                    onReload,
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "No messages yet. A participant can send a first-contact request below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkMuted,
                        modifier = Modifier.padding(vertical = 18.dp),
                    )
                }
            }
            items(messages, key = { it.id }) { message ->
                ChatMessageBubble(
                    senderLabel = message.senderLabel,
                    body = message.body,
                    ownMessage = message.senderRole == viewerRole,
                    pending = message.moderationStatus != "approved",
                )
            }
        }

        if (pendingRequest != null && pendingRequest.senderRole != viewerRole) {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = FolioVaultShape.card,
                fill = FolioVaultPalette.GlassPearl,
                elevation = 3.dp,
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("New conversation request", style = MaterialTheme.typography.titleMedium)
                    Text(
                        pendingRequest.initialMessage?.body.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioVaultPalette.InkSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onDecision(pendingRequest.id, true) },
                            enabled = !busy,
                            shape = FolioVaultShape.capsule,
                        ) { Text("Accept") }
                        OutlinedButton(
                            onClick = { onDecision(pendingRequest.id, false) },
                            enabled = !busy,
                            shape = FolioVaultShape.capsule,
                        ) { Text("Decline") }
                    }
                }
            }
        } else if (pendingRequest != null) {
            InlineNotice("Your request is waiting for the other participant to respond.", false)
        }

        if (hasAcceptedRequest) {
            ChatComposer(
                label = "Message",
                placeholder = "Write a message…",
                busy = busy,
                onSend = onSendMessage,
            )
        } else if (pendingRequest == null && onStartRequest != null) {
            ChatComposer(
                label = "First-contact request",
                placeholder = "Introduce your request…",
                busy = busy,
                sendLabel = "Send request",
                onSend = onStartRequest,
            )
        } else if (timeline.requestStatus == "rejected") {
            InlineNotice("The latest request was declined. You can start a new request later.", false)
        }
    }
}

@Composable
private fun ChatComposer(
    label: String,
    placeholder: String,
    busy: Boolean,
    sendLabel: String = "Send",
    onSend: (String) -> Unit,
) {
    var value by rememberSaveable(label) { mutableStateOf("") }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { value = it.take(2000) },
            modifier = Modifier.weight(1f),
            enabled = !busy,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            minLines = 1,
            maxLines = 4,
        )
        Button(
            onClick = {
                val submitted = value.trim()
                if (submitted.isNotEmpty()) {
                    onSend(submitted)
                    value = ""
                }
            },
            enabled = !busy && value.isNotBlank(),
            shape = FolioVaultShape.capsule,
        ) {
            Icon(Icons.Default.Send, contentDescription = sendLabel)
        }
    }
}

@Composable
private fun ChatMessageBubble(
    senderLabel: String,
    body: String,
    ownMessage: Boolean,
    pending: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (ownMessage) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            modifier = Modifier.widthIn(max = 580.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (ownMessage) Color(0xFFE6F0FF) else FolioVaultPalette.GlassPearl,
            ),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    senderLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.CoreBlueDeep,
                )
                Text(body, style = MaterialTheme.typography.bodyMedium, color = FolioVaultPalette.Ink)
                if (pending) {
                    Text("Request pending", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                }
            }
        }
    }
}

@Composable
private fun RecipientActivationScreen(
    state: RecipientUiState,
    onServerUrlChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onActivate: () -> Unit,
    onBack: (() -> Unit)?,
) {
    if (onBack != null) {
        BackHandler(enabled = !state.isBusy, onBack = onBack)
    }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    val activationIntroduction: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            VaultCoreGraphic(Modifier.fillMaxWidth().height(280.dp))
            Text(
                "Enter your secure vault",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(9.dp))
            Text(
                "Use the one-time activation code shared by the document owner. This device will be bound to that document grant.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioVaultPalette.InkSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(13.dp))
            Text(
                "ONE-TIME CODE  ·  DEVICE-BOUND ACCESS",
                style = MaterialTheme.typography.labelSmall,
                color = FolioVaultPalette.InkMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }

    val activationForm: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = Color(0xF7FFFFFF),
            elevation = 6.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFE7F0FF)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Activate document access", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Enter the code supplied by the Owner.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
                OutlinedTextField(
                    value = state.activationCodeInput,
                    onValueChange = onCodeChange,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    label = { Text("One-time activation code") },
                    placeholder = { Text("XXXX-XXXX-XXXX") },
                    singleLine = true,
                    enabled = !state.isBusy,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!state.isBusy && state.activationCodeInput.isNotBlank()) onActivate()
                        },
                    ),
                )
                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Icon(
                        if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.Tune,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (showAdvanced) "Hide connection settings" else "Connection settings")
                }
                if (showAdvanced) {
                    OutlinedTextField(
                        value = state.serverUrl,
                        onValueChange = onServerUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Vault server URL") },
                        singleLine = true,
                        enabled = !state.isBusy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                    )
                }
                state.errorBanner?.let {
                    Spacer(Modifier.height(8.dp))
                    InlineNotice(it, true)
                }
                state.statusBanner?.let {
                    Spacer(Modifier.height(8.dp))
                    InlineNotice(it, false)
                }
                Button(
                    onClick = onActivate,
                    enabled = !state.isBusy && state.activationCodeInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 52.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    if (state.isBusy) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                        Text("Binding this device…")
                    } else {
                        Text("Activate document")
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null)
                    }
                }
                if (onBack != null) {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                        enabled = !state.isBusy,
                    ) {
                        Text("Back to library")
                    }
                }
            }
        }
    }

    Column(
        Modifier
            .widthIn(max = 1080.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 840.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(0.92f)) {
                        activationIntroduction()
                    }
                    Box(Modifier.weight(1.08f)) {
                        activationForm()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    activationIntroduction()
                    activationForm()
                }
            }
        }
    }
}

@Composable
private fun RecipientHomeScreen(
    state: RecipientUiState,
    onOpenLibrary: () -> Unit,
    onAddDocument: () -> Unit,
    showAddAccessAction: Boolean,
    onOpenDocumentDetails: (PersistedDeviceBinding) -> Unit,
    onReadDocument: (PersistedDeviceBinding) -> Unit,
) {
    val grants = (state.screenState as RecipientScreenState.BoundVault).grants
    val bindings = grants.bindings
    val activeTokens = bindings.count { it.deviceId in grants.activeTokenDeviceIds }
    val needsAttention = bindings.count { it.deviceId in grants.accessIssues }
    val quickAccess = bindings.take(3)

    val statusNotices: @Composable () -> Unit = {
        state.errorBanner?.let { InlineNotice(it, true) }
        state.statusBanner?.let { InlineNotice(it, false) }
    }

    val introCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = FolioVaultPalette.GlassBlue,
            elevation = 5.dp,
        ) {
            Column(Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(FolioVaultPalette.CoreBlue, FolioVaultPalette.CoreBlueDeep),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Your secure library", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Recipient workspace",
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Your documents, available on this device.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = FolioVaultPalette.Ink,
                )
                Text(
                    "Only grants saved for this device are shown. The vault service checks authorization when protected pages are requested.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 7.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Button(
                        onClick = onOpenLibrary,
                        modifier = Modifier
                            .weight(if (showAddAccessAction) 1f else 2f)
                            .heightIn(min = 48.dp),
                        shape = FolioVaultShape.capsule,
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Open library")
                    }
                    if (showAddAccessAction) {
                        OutlinedButton(
                            onClick = onAddDocument,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            enabled = !state.isBusy,
                            shape = FolioVaultShape.capsule,
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add access")
                        }
                    }
                }
            }
        }
    }

    val metricsRow: @Composable () -> Unit = {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth < 520.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecipientHomeMetric(
                        label = "Bound grants",
                        value = bindings.size.toString(),
                        icon = Icons.Default.Description,
                        modifier = Modifier.fillMaxWidth(),
                        horizontal = true,
                    )
                    RecipientHomeMetric(
                        label = "Tokens in memory",
                        value = activeTokens.toString(),
                        icon = Icons.Default.Key,
                        modifier = Modifier.fillMaxWidth(),
                        horizontal = true,
                    )
                    RecipientHomeMetric(
                        label = "Needs attention",
                        value = needsAttention.toString(),
                        icon = Icons.Default.ErrorOutline,
                        modifier = Modifier.fillMaxWidth(),
                        warning = needsAttention > 0,
                        horizontal = true,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    RecipientHomeMetric(
                        label = "Bound grants",
                        value = bindings.size.toString(),
                        icon = Icons.Default.Description,
                        modifier = Modifier.weight(1f),
                    )
                    RecipientHomeMetric(
                        label = "Tokens in memory",
                        value = activeTokens.toString(),
                        icon = Icons.Default.Key,
                        modifier = Modifier.weight(1f),
                    )
                    RecipientHomeMetric(
                        label = "Needs attention",
                        value = needsAttention.toString(),
                        icon = Icons.Default.ErrorOutline,
                        modifier = Modifier.weight(1f),
                        warning = needsAttention > 0,
                    )
                }
            }
        }
    }

    val trustNote: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
            elevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = FolioVaultPalette.Success,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Protected on this device", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Access tokens stay in memory. Protected pages are requested as watermarked images from the vault service.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }

    val quickAccessHeader: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Quick access", style = MaterialTheme.typography.titleLarge)
                Text(
                    "A selection from your saved grants",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
            TextButton(onClick = onOpenLibrary) {
                Text("View all")
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= 760.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(15.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.94f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        statusNotices()
                        introCard()
                        metricsRow()
                        trustNote()
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1.06f).fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        item(key = "recipient-home-quick-header") {
                            quickAccessHeader()
                        }
                        if (quickAccess.isEmpty()) {
                            item(key = "recipient-home-empty") {
                                EmptyStateCard(
                                    "No saved grants yet",
                                    "Activate a document using the one-time code supplied by its Owner.",
                                    if (showAddAccessAction) "Add access" else null,
                                    onAddDocument,
                                )
                            }
                        } else {
                            items(quickAccess, key = { it.deviceId }) { binding ->
                                RecipientHomeDocumentCard(
                                    binding = binding,
                                    tokenActive = binding.deviceId in grants.activeTokenDeviceIds,
                                    accessIssue = grants.accessIssues[binding.deviceId],
                                    busy = state.isBusy,
                                    onDetails = { onOpenDocumentDetails(binding) },
                                    onRead = { onReadDocument(binding) },
                                )
                            }
                        }
                        if (bindings.size > quickAccess.size) {
                            item(key = "recipient-home-more") {
                                OutlinedButton(
                                    onClick = onOpenLibrary,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    shape = FolioVaultShape.capsule,
                                ) {
                                    Text("View all ${bindings.size} documents")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "recipient-home-status") { statusNotices() }
                    item(key = "recipient-home-intro") { introCard() }
                    item(key = "recipient-home-metrics") { metricsRow() }
                    item(key = "recipient-home-trust") { trustNote() }
                    item(key = "recipient-home-quick-header") { quickAccessHeader() }
                    if (quickAccess.isEmpty()) {
                        item(key = "recipient-home-empty") {
                            EmptyStateCard(
                                "No saved grants yet",
                                "Activate a document using the one-time code supplied by its Owner.",
                                "Add access",
                                onAddDocument,
                            )
                        }
                    } else {
                        items(quickAccess, key = { it.deviceId }) { binding ->
                            RecipientHomeDocumentCard(
                                binding = binding,
                                tokenActive = binding.deviceId in grants.activeTokenDeviceIds,
                                accessIssue = grants.accessIssues[binding.deviceId],
                                busy = state.isBusy,
                                onDetails = { onOpenDocumentDetails(binding) },
                                onRead = { onReadDocument(binding) },
                            )
                        }
                    }
                    if (bindings.size > quickAccess.size) {
                        item(key = "recipient-home-more") {
                            OutlinedButton(
                                onClick = onOpenLibrary,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = FolioVaultShape.capsule,
                            ) {
                                Text("View all ${bindings.size} documents")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipientHomeMetric(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    warning: Boolean = false,
    horizontal: Boolean = false,
) {
    FolioVaultGlassSurface(
        modifier = modifier,
        shape = FolioVaultShape.card,
        fill = if (warning) FolioVaultPalette.WarningSurface else Color(0xF7FFFFFF),
        elevation = 2.dp,
    ) {
        if (horizontal) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (warning) FolioVaultPalette.Warning else FolioVaultPalette.CoreBlueDeep,
                    modifier = Modifier.size(24.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(value, style = MaterialTheme.typography.titleLarge, color = FolioVaultPalette.Ink)
                    Text(label, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (warning) FolioVaultPalette.Warning else FolioVaultPalette.CoreBlueDeep,
                    modifier = Modifier.size(20.dp),
                )
                Text(value, style = MaterialTheme.typography.titleLarge, color = FolioVaultPalette.Ink)
                Text(label, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
            }
        }
    }
}

@Composable
private fun RecipientHomeDocumentCard(
    binding: PersistedDeviceBinding,
    tokenActive: Boolean,
    accessIssue: String?,
    busy: Boolean,
    onDetails: () -> Unit,
    onRead: () -> Unit,
) {
    FolioVaultGlassSurface(
        Modifier.fillMaxWidth(),
        shape = FolioVaultShape.card,
        fill = Color(0xF7FFFFFF),
        elevation = 3.dp,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFE7F0FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        binding.documentTitle.ifBlank { "Protected document" },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "Shared with ${binding.recipientLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
                StatusLabel(
                    if (accessIssue != null) "Attention" else if (tokenActive) "Active" else "Bound",
                    accessIssue != null,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "${binding.pageCount.coerceAtLeast(1)} pages",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkMuted,
                )
                Text(
                    "Key: ${binding.keySecurityLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkMuted,
                )
            }
            accessIssue?.let {
                InlineNotice(it, true)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDetails,
                    enabled = !busy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.Info, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Details")
                }
                Button(
                    onClick = onRead,
                    enabled = !busy && accessIssue == null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Read")
                }
            }
        }
    }
}

@Composable
private fun RecipientLibraryScreen(
    state: RecipientUiState,
    selectedDeviceId: String?,
    onAddDocument: () -> Unit,
    showAddAction: Boolean,
    onOpenDocument: (PersistedDeviceBinding) -> Unit,
    onUnlinkDevice: (PersistedDeviceBinding) -> Unit,
    onOpenDetails: (PersistedDeviceBinding) -> Unit,
) {
    val grants = (state.screenState as RecipientScreenState.BoundVault).grants
    var pendingUnlink by remember { mutableStateOf<PersistedDeviceBinding?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val visibleBindings = grants.bindings.filter { binding ->
        searchQuery.isBlank() ||
            binding.documentTitle.contains(searchQuery, ignoreCase = true) ||
            binding.recipientLabel.contains(searchQuery, ignoreCase = true) ||
            binding.ownerNote.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 920.dp)
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "recipient-library-header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Your library", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${grants.bindings.size} device-bound document grant(s)",
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
                if (showAddAction) {
                    FilledTonalButton(
                        onClick = onAddDocument,
                        enabled = !state.isBusy,
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }
        state.errorBanner?.let { message ->
            item(key = "recipient-library-error") { InlineNotice(message, true) }
        }
        state.statusBanner?.let { message ->
            item(key = "recipient-library-status") { InlineNotice(message, false) }
        }

        if (grants.bindings.isEmpty()) {
            item(key = "recipient-library-empty") {
                EmptyStateCard(
                    "Your library is empty",
                    "Activate a document using the one-time code supplied by its owner.",
                    if (showAddAction) "Add a document" else null,
                    onAddDocument,
                )
            }
        } else {
            item(key = "recipient-library-search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search library") },
                    placeholder = { Text("Title, recipient or note") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = FolioVaultShape.capsule,
                )
            }
            if (visibleBindings.isEmpty()) {
                item(key = "recipient-library-no-match") {
                    EmptyStateCard(
                        "No matching documents",
                        "Try another title, recipient label or note.",
                        null,
                        {},
                    )
                }
            } else {
                items(visibleBindings, key = { it.deviceId }) { binding ->
                    RecipientGrantCard(
                        binding = binding,
                        accessIssue = grants.accessIssues[binding.deviceId],
                        tokenActive = binding.deviceId in grants.activeTokenDeviceIds,
                        busy = state.isBusy,
                        selected = binding.deviceId == selectedDeviceId,
                        onOpen = { onOpenDocument(binding) },
                        onOpenDetails = { onOpenDetails(binding) },
                        onUnlink = { pendingUnlink = binding },
                    )
                }
            }
        }
    }

    pendingUnlink?.let { binding ->
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) pendingUnlink = null },
            title = { Text("Remove this device binding?") },
            text = {
                Text("This removes the grant from this app on this device only. The owner's server-side authorization remains active until the owner revokes it.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUnlink = null
                        onUnlinkDevice(binding)
                    },
                    enabled = !state.isBusy,
                ) {
                    Text("Remove locally")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingUnlink = null },
                    enabled = !state.isBusy,
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun RecipientGrantCard(
    binding: PersistedDeviceBinding,
    accessIssue: String?,
    tokenActive: Boolean,
    busy: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onOpenDetails: () -> Unit,
    onUnlink: () -> Unit,
) {
    FolioVaultGlassSurface(
        Modifier.fillMaxWidth(),
        shape = FolioVaultShape.card,
        fill = Color(0xF7FFFFFF),
        edge = if (selected) FolioVaultPalette.CoreBlue.copy(alpha = 0.55f) else FolioVaultPalette.GlassEdge,
        elevation = if (selected) 7.dp else 4.dp,
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFFE4EEFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                }
                Column(Modifier.weight(1f)) {
                    Text(binding.documentTitle.ifBlank { "Protected document" }, style = MaterialTheme.typography.titleMedium)
                    Text("Shared with: ${binding.recipientLabel}", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                }
                StatusLabel(if (accessIssue != null) "Attention" else if (tokenActive) "Active" else "Bound", accessIssue != null)
            }
            if (binding.ownerNote.isNotBlank()) {
                Spacer(Modifier.height(9.dp))
                Text("Shared note", style = MaterialTheme.typography.labelMedium, color = FolioVaultPalette.InkMuted)
                Text(binding.ownerNote, style = MaterialTheme.typography.bodyMedium, color = FolioVaultPalette.InkSecondary)
            }
            Spacer(Modifier.height(11.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("${binding.pageCount.coerceAtLeast(1)} pages", style = MaterialTheme.typography.labelMedium)
                Text("Key: ${binding.keySecurityLevel}", style = MaterialTheme.typography.labelMedium)
            }
            if (accessIssue != null) {
                Spacer(Modifier.height(9.dp))
                InlineNotice(accessIssue, true)
            }
            Spacer(Modifier.height(13.dp))
            if (selected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "Details open alongside the library",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioVaultPalette.CoreBlueDeep,
                    )
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenDetails,
                        enabled = !busy,
                        shape = FolioVaultShape.capsule,
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Details")
                    }
                    Button(
                        onClick = onOpen,
                        enabled = !busy && accessIssue == null,
                        modifier = Modifier.weight(1f),
                        shape = FolioVaultShape.capsule,
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Read")
                    }
                    IconButton(onClick = onUnlink, enabled = !busy) {
                        Icon(Icons.Default.LinkOff, contentDescription = "Remove this grant from this device")
                    }
                }
            }
        }
    }
}


@Composable
private fun RecipientDocumentDetailsScreen(
    binding: PersistedDeviceBinding,
    tokenExpiresAtEpochSec: Long,
    tokenActive: Boolean,
    accessIssue: String?,
    actionError: String?,
    statusMessage: String?,
    busy: Boolean,
    onBack: () -> Unit,
    onRead: () -> Unit,
    onRenew: () -> Unit,
    onUnlink: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var confirmUnlink by remember(binding.deviceId) { mutableStateOf(false) }

    val grantSummaryCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = Color(0xF8FFFFFF),
            elevation = 5.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFE5F0FF)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = FolioVaultPalette.CoreBlueDeep,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            binding.documentTitle.ifBlank { "Protected document" },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            "Shared with ${binding.recipientLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                    StatusLabel(
                        when {
                            accessIssue != null -> "Attention"
                            tokenActive -> "Active"
                            else -> "Bound"
                        },
                        accessIssue != null,
                    )
                }
                if (binding.ownerNote.isNotBlank()) {
                    Divider(color = FolioVaultPalette.Mist, modifier = Modifier.padding(vertical = 15.dp))
                    Text("Shared note", style = MaterialTheme.typography.labelLarge)
                    Text(
                        binding.ownerNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioVaultPalette.InkSecondary,
                        modifier = Modifier.padding(top = 5.dp),
                    )
                }
            }
        }
    }

    val documentInfoCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Document", style = MaterialTheme.typography.titleMedium)
                }
                DetailValueRow("Pages", binding.pageCount.coerceAtLeast(1).toString())
                DetailValueRow("Recipient", binding.recipientLabel)
                DetailValueRow("Access reference", binding.activationRef)
            }
        }
    }

    val deviceSecurityCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Device security", style = MaterialTheme.typography.titleMedium)
                }
                DetailValueRow("Device ID", binding.deviceId)
                DetailValueRow("Key security level", binding.keySecurityLevel)
                DetailValueRow("Public-key fingerprint", binding.keyFingerprint)
                DetailValueRow("Token status", if (tokenActive) "Active in memory" else "Renewal required")
                DetailValueRow("Token expiry", formatSessionExpiry(tokenExpiresAtEpochSec))
                if (!tokenActive && accessIssue == null) {
                    Text(
                        "The access token is kept in memory only. Reading a page or choosing Renew requests a fresh token using this device's cryptographic proof.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                        modifier = Modifier.padding(top = 11.dp),
                    )
                }
            }
        }
    }

    val readingActionsCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Document access", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    if (accessIssue == null) {
                        "Open the protected, watermarked reader on this device."
                    } else {
                        "This grant needs attention before its protected pages can be opened."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 7.dp),
                )
                accessIssue?.let {
                    InlineNotice(it, true)
                }
                Button(
                    onClick = onRead,
                    enabled = !busy && accessIssue == null,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 52.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Read protected document")
                }
                OutlinedButton(
                    onClick = onRenew,
                    enabled = !busy && accessIssue == null,
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp).heightIn(min = 48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(7.dp))
                    Text(if (tokenActive) "Refresh access token" else "Renew access token")
                }
                TextButton(
                    onClick = { confirmUnlink = true },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                ) {
                    Icon(Icons.Default.LinkOff, contentDescription = null, tint = FolioVaultPalette.Danger)
                    Spacer(Modifier.width(7.dp))
                    Text("Remove from this device", color = FolioVaultPalette.Danger)
                }
                Text(
                    "Removing this local binding does not revoke the server-side device authorization.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkMuted,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 1080.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("Back to library")
        }
        Text("Document details", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Access information for this device-bound grant.",
            style = MaterialTheme.typography.bodyMedium,
            color = FolioVaultPalette.InkSecondary,
            modifier = Modifier.padding(top = 5.dp, bottom = 10.dp),
        )
        actionError?.let { InlineNotice(it, true) }
        statusMessage?.let { InlineNotice(it, false) }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 640.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        grantSummaryCard()
                        documentInfoCard()
                        deviceSecurityCard()
                    }
                    Box(Modifier.weight(0.92f)) {
                        readingActionsCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    grantSummaryCard()
                    documentInfoCard()
                    deviceSecurityCard()
                    readingActionsCard()
                }
            }
        }
    }

    if (confirmUnlink) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmUnlink = false },
            title = { Text("Remove this local binding?") },
            text = {
                Text(
                    "This removes the grant from this app on this device only. The owner's server-side device authorization remains active until the owner revokes it.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmUnlink = false
                        onUnlink()
                    },
                    enabled = !busy,
                ) {
                    Text("Remove locally", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmUnlink = false },
                    enabled = !busy,
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun OwnerDocumentDetailsScreen(
    document: OwnerDocumentItemDto,
    busy: Boolean,
    actionError: String?,
    listLoadError: String?,
    statusMessage: String?,
    onBack: () -> Unit,
    onIssueCode: () -> Unit,
    onToggleAccess: (Boolean) -> Unit,
    onRevokeDevice: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var pendingAccessChange by remember(document.documentId) { mutableStateOf<Boolean?>(null) }
    var pendingDevice by remember(document.documentId) { mutableStateOf<Pair<String, String>?>(null) }

    val summaryCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = Color(0xF8FFFFFF),
            elevation = 5.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFE7F0FF)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(document.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Recipient: ${document.recipientLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
                if (document.ownerNote.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Note shared with recipient", style = MaterialTheme.typography.labelLarge)
                    Text(
                        document.ownerNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioVaultPalette.InkSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Divider(color = FolioVaultPalette.Mist, modifier = Modifier.padding(vertical = 15.dp))
                OwnerDocumentMetricsRow(
                    pageCount = document.pageCount.toString(),
                    fileSize = formatBytes(document.fileSizeBytes.toLong()),
                    deviceCount = document.boundDevices.size.toString(),
                )
                Spacer(Modifier.height(10.dp))
                DetailValueRow("Created", formatServerTimestamp(document.createdAt))
                DetailValueRow("Document ID", document.documentId)
            }
        }
    }

    val accessControlCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Policy, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Access control", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    if (document.isEnabled) {
                        "The recipient's document access is currently enabled."
                    } else {
                        "The recipient cannot open this document while access is disabled."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (document.isEnabled) "Enabled" else "Disabled", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Server-controlled recipient access",
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkMuted,
                        )
                    }
                    Switch(
                        checked = document.isEnabled,
                        onCheckedChange = { pendingAccessChange = it },
                        enabled = !busy,
                    )
                }
                Button(
                    onClick = onIssueCode,
                    enabled = !busy && document.isEnabled,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.Key, contentDescription = null)
                    Spacer(Modifier.width(7.dp))
                    Text("Generate one-time code")
                }
            }
        }
    }

    val activationCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Latest activation", style = MaterialTheme.typography.titleMedium)
                }
                val activation = document.latestActivation
                if (activation == null) {
                    Text(
                        "No activation has been issued for this document.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioVaultPalette.InkSecondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    val status = when {
                        activation.isInvalidated -> "Invalidated"
                        activation.isConsumed -> "Consumed"
                        else -> "Not consumed"
                    }
                    ActivationLifecycleLabel(
                        label = status,
                        invalidated = activation.isInvalidated,
                        consumed = activation.isConsumed,
                    )
                    DetailValueRow("Reference", activation.activationRef)
                    DetailValueRow("Expires", formatServerTimestamp(activation.expiresAt))
                    activation.consumedAt?.let {
                        DetailValueRow("Consumed at", formatServerTimestamp(it))
                    }
                }
            }
        }
    }

    val boundDevicesCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Devices, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Bound devices", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.weight(1f))
                    Text(
                        document.boundDevices.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
                if (document.boundDevices.isEmpty()) {
                    Text(
                        "No recipient device has activated this document yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioVaultPalette.InkSecondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    document.boundDevices.forEach { device ->
                        Divider(color = FolioVaultPalette.Mist, modifier = Modifier.padding(vertical = 11.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(device.deviceLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    device.keySecurityLevel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FolioVaultPalette.InkSecondary,
                                )
                            }
                            StatusLabel(if (device.isRevoked) "Revoked" else "Active", device.isRevoked)
                        }
                        DetailValueRow("Key algorithm", device.keyAlgorithm)
                        DetailValueRow("Fingerprint", device.keyFingerprint)
                        DetailValueRow("Bound", formatServerTimestamp(device.createdAt))
                        DetailValueRow("Last seen", formatServerTimestamp(device.lastSeenAt))
                        device.revokedAt?.let {
                            DetailValueRow("Revoked", formatServerTimestamp(it))
                        }
                        if (!device.isRevoked) {
                            TextButton(
                                onClick = { pendingDevice = device.deviceId to device.deviceLabel },
                                enabled = !busy,
                                modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
                            ) {
                                Icon(Icons.Default.LinkOff, contentDescription = null, tint = FolioVaultPalette.Danger)
                                Spacer(Modifier.width(6.dp))
                                Text("Revoke device", color = FolioVaultPalette.Danger)
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 1120.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("Back to documents")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Document details", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Owner-managed protected document",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
            StatusLabel(if (document.isEnabled) "Enabled" else "Disabled", !document.isEnabled)
        }
        actionError?.let { InlineNotice(it, true) }
        listLoadError?.let {
            InlineNotice("Showing previously loaded document details. Refresh failed: $it", true)
        }
        statusMessage?.let { InlineNotice(it, false) }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 680.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        Modifier.weight(1.08f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        summaryCard()
                        activationCard()
                    }
                    Column(
                        Modifier.weight(0.92f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        accessControlCard()
                        boundDevicesCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    summaryCard()
                    accessControlCard()
                    activationCard()
                    boundDevicesCard()
                }
            }
        }
    }

    pendingAccessChange?.let { nextEnabled ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingAccessChange = null },
            title = { Text(if (nextEnabled) "Enable document access?" else "Disable document access?") },
            text = {
                Text(
                    if (nextEnabled) {
                        "The recipient will be able to access this document again, subject to the existing device authorization."
                    } else {
                        "The recipient will no longer be able to open this document. Existing authorization remains recorded but access is disabled."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingAccessChange = null
                        onToggleAccess(nextEnabled)
                    },
                    enabled = !busy,
                ) {
                    Text(if (nextEnabled) "Enable access" else "Disable access")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAccessChange = null }, enabled = !busy) {
                    Text("Cancel")
                }
            },
        )
    }

    pendingDevice?.let { (deviceId, label) ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingDevice = null },
            title = { Text("Revoke device access?") },
            text = {
                Text("The server will revoke the device binding for $label. This cannot be undone here.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDevice = null
                        onRevokeDevice(deviceId)
                    },
                    enabled = !busy,
                ) {
                    Text("Revoke", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDevice = null }, enabled = !busy) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun OwnerDocumentMetricsRow(
    pageCount: String,
    fileSize: String,
    deviceCount: String,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 480.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OwnerDocumentMetric("Pages", pageCount, Modifier.fillMaxWidth(), horizontal = true)
                OwnerDocumentMetric("File size", fileSize, Modifier.fillMaxWidth(), horizontal = true)
                OwnerDocumentMetric("Devices", deviceCount, Modifier.fillMaxWidth(), horizontal = true)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OwnerDocumentMetric("Pages", pageCount, Modifier.weight(1f))
                OwnerDocumentMetric("File size", fileSize, Modifier.weight(1f))
                OwnerDocumentMetric("Devices", deviceCount, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OwnerDocumentMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    horizontal: Boolean = false,
) {
    val surfaceModifier = modifier
        .clip(FolioVaultShape.control)
        .background(Color(0xFFEAF2F9))
        .padding(horizontal = 11.dp, vertical = 12.dp)

    if (horizontal) {
        Row(
            modifier = surfaceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkSecondary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = FolioVaultPalette.Ink,
            )
        }
    } else {
        Column(surfaceModifier) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkSecondary)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = FolioVaultPalette.Ink,
            )
        }
    }
}

@Composable
private fun DetailValueRow(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = FolioVaultPalette.InkSecondary,
        )
        Text(
            value.ifBlank { "Not reported" },
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = FolioVaultPalette.Ink,
        )
    }
}

@Composable
private fun OwnerSignInScreen(
    state: OwnerUiState,
    onServerUrlChange: (String) -> Unit,
    onPassphraseChange: (String) -> Unit,
    onSignIn: () -> Unit,
) {
    var showConnection by rememberSaveable { mutableStateOf(false) }
    var showPassphrase by rememberSaveable { mutableStateOf(false) }

    val signInIntroduction: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            VaultCoreGraphic(Modifier.fillMaxWidth().height(300.dp))
            Text(
                "Owner console",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Manage protected documents, issue one-time activation codes and review bound devices.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioVaultPalette.InkSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "SERVER-AUTHENTICATED OWNER ACCESS",
                style = MaterialTheme.typography.labelSmall,
                color = FolioVaultPalette.InkMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }

    val signInForm: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = Color(0xF7FFFFFF),
            elevation = 6.dp,
        ) {
            Column(Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE7F0FF)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Sign in to FolioVault", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Use your Owner admin passphrase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
                OutlinedTextField(
                    value = state.passphraseInput,
                    onValueChange = onPassphraseChange,
                    label = { Text("Owner admin passphrase") },
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    singleLine = true,
                    enabled = !state.isBusy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!state.isBusy && state.passphraseInput.length >= 8) onSignIn()
                        },
                    ),
                    visualTransformation = if (showPassphrase) {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPassphrase = !showPassphrase }) {
                            Icon(
                                if (showPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassphrase) "Hide passphrase" else "Show passphrase",
                            )
                        }
                    },
                )
                TextButton(
                    onClick = { showConnection = !showConnection },
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Icon(
                        if (showConnection) Icons.Default.ExpandLess else Icons.Default.Tune,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (showConnection) "Hide connection settings" else "Connection settings")
                }
                if (showConnection) {
                    OutlinedTextField(
                        value = state.serverUrl,
                        onValueChange = onServerUrlChange,
                        label = { Text("Vault server URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isBusy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                    )
                }
                state.errorBanner?.let {
                    Spacer(Modifier.height(8.dp))
                    InlineNotice(it, true)
                }
                state.statusBanner?.let {
                    Spacer(Modifier.height(8.dp))
                    InlineNotice(it, false)
                }
                Button(
                    onClick = onSignIn,
                    enabled = !state.isBusy && state.passphraseInput.length >= 8,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 52.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    if (state.isBusy) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                        Text("Authenticating…")
                    } else {
                        Text("Unlock Owner console")
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Lock, contentDescription = null)
                    }
                }
            }
        }
    }

    Column(
        Modifier
            .widthIn(max = 1080.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 840.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(0.92f)) {
                        signInIntroduction()
                    }
                    Box(Modifier.weight(1.08f)) {
                        signInForm()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    signInIntroduction()
                    signInForm()
                }
            }
        }
    }
}

@Composable
private fun OwnerOverviewScreen(
    state: OwnerUiState,
    onOpenDocuments: () -> Unit,
    onUpload: () -> Unit,
    onRefresh: () -> Unit,
    onHealthRefresh: () -> Unit,
    onOpenDocument: (OwnerDocumentItemDto) -> Unit,
    showUploadAction: Boolean,
) {
    val enabledDocuments = state.documents.count { it.isEnabled }
    val activeDevices = state.documents.sumOf { document ->
        document.boundDevices.count { !it.isRevoked }
    }
    val documentDataUnavailable = state.documents.isEmpty() &&
        (!state.hasLoadedDocuments || state.isLoadingDocuments || state.documentsLoadError != null)
    val documentCountText = if (documentDataUnavailable) "—" else state.documents.size.toString()
    val enabledDocumentCountText = if (documentDataUnavailable) "—" else enabledDocuments.toString()
    val activeBindingCountText = if (documentDataUnavailable) "—" else activeDevices.toString()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val expandedComposition = maxWidth >= 760.dp
        Column(
            Modifier
                .widthIn(max = 1120.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Vault overview", style = MaterialTheme.typography.headlineMedium)
                    Text("Owner workspace", color = FolioVaultPalette.InkSecondary)
                }
                IconButton(onClick = onRefresh, enabled = !state.isBusy) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh documents")
                }
            }
            state.errorBanner
                ?.takeIf { it != state.documentsLoadError }
                ?.let { InlineNotice(it, true) }
            state.documentsLoadError
                ?.takeIf { state.documents.isNotEmpty() }
                ?.let { message ->
                    InlineNotice("Showing previously loaded documents. Refresh failed: $message", true)
                }
            state.statusBanner?.let { InlineNotice(it, false) }

            if (expandedComposition) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1.08f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OwnerServiceHealthCard(
                            health = state.serviceHealth,
                            loading = state.isHealthBusy,
                            error = state.healthError,
                            onRefresh = onHealthRefresh,
                        )
                        OwnerOverviewSummaryCard(documentCountText)
                        OwnerOverviewMetricsRow(
                            enabledDocuments = enabledDocumentCountText,
                            activeBindings = activeBindingCountText,
                        )
                        if (showUploadAction) {
                            OwnerOverviewUploadAction(onUpload, !state.isBusy)
                        }
                    }
                    Column(
                        modifier = Modifier.weight(0.92f),
                    ) {
                        OwnerRecentDocumentsSection(
                            state = state,
                            onOpenDocuments = onOpenDocuments,
                            onUpload = onUpload,
                            onRefresh = onRefresh,
                            onOpenDocument = onOpenDocument,
                            showUploadAction = showUploadAction,
                        )
                    }
                }
            } else {
                OwnerServiceHealthCard(
                    health = state.serviceHealth,
                    loading = state.isHealthBusy,
                    error = state.healthError,
                    onRefresh = onHealthRefresh,
                )
                Spacer(Modifier.height(12.dp))
                OwnerOverviewSummaryCard(documentCountText)
                OwnerOverviewMetricsRow(
                    enabledDocuments = enabledDocumentCountText,
                    activeBindings = activeBindingCountText,
                )
                if (showUploadAction) {
                    OwnerOverviewUploadAction(onUpload, !state.isBusy)
                }
                OwnerRecentDocumentsSection(
                    state = state,
                    onOpenDocuments = onOpenDocuments,
                    onUpload = onUpload,
                    onRefresh = onRefresh,
                    onOpenDocument = onOpenDocument,
                    showUploadAction = showUploadAction,
                )
            }
        }
    }
}

@Composable
private fun OwnerOverviewSummaryCard(documentCountText: String) {
    FolioVaultGlassSurface(
        Modifier.fillMaxWidth(),
        shape = FolioVaultShape.panel,
        fill = FolioVaultPalette.GlassBlue,
        elevation = 6.dp,
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Protected documents", color = FolioVaultPalette.InkSecondary)
                Text(documentCountText, style = MaterialTheme.typography.displaySmall)
                Text("Current records from your vault", color = FolioVaultPalette.InkSecondary)
            }
            Box(
                Modifier.size(70.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFFDDEAFF)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = FolioVaultPalette.CoreBlueDeep,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}

@Composable
private fun OwnerOverviewUploadAction(onUpload: () -> Unit, enabled: Boolean) {
    Button(
        onClick = onUpload,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp).heightIn(min = 52.dp),
        shape = FolioVaultShape.capsule,
    ) {
        Icon(Icons.Default.UploadFile, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Upload a protected PDF")
    }
}

@Composable
private fun OwnerRecentDocumentsSection(
    state: OwnerUiState,
    onOpenDocuments: () -> Unit,
    onUpload: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDocument: (OwnerDocumentItemDto) -> Unit,
    showUploadAction: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Recent documents", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onOpenDocuments) { Text("View all") }
        }
        when {
            state.documents.isEmpty() && (state.isLoadingDocuments || !state.hasLoadedDocuments) -> {
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingPanel("Loading your protected documents")
                }
            }
            state.documents.isEmpty() && state.documentsLoadError != null -> {
                EmptyStateCard(
                    "Documents unavailable",
                    "The vault could not return your document list. Check the connection and retry.",
                    "Retry",
                    onRefresh,
                )
            }
            state.documents.isEmpty() -> {
                EmptyStateCard(
                    "No documents yet",
                    "Upload a PDF to create your first protected document grant.",
                    if (showUploadAction) "Upload PDF" else null,
                    onUpload,
                )
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    state.documents.take(5).forEach { document ->
                        OwnerDocumentRow(
                            document,
                            onClick = { onOpenDocument(document) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerOverviewMetricsRow(
    enabledDocuments: String,
    activeBindings: String,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        if (maxWidth < 480.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OwnerOverviewMetric(
                    label = "Enabled documents",
                    value = enabledDocuments,
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.fillMaxWidth(),
                )
                OwnerOverviewMetric(
                    label = "Active bindings",
                    value = activeBindings,
                    icon = Icons.Default.Devices,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OwnerOverviewMetric(
                    label = "Enabled documents",
                    value = enabledDocuments,
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f),
                )
                OwnerOverviewMetric(
                    label = "Active bindings",
                    value = activeBindings,
                    icon = Icons.Default.Devices,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun OwnerOverviewMetric(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    FolioVaultGlassSurface(
        modifier = modifier,
        shape = FolioVaultShape.card,
        fill = Color(0xF7FFFFFF),
        elevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = FolioVaultPalette.CoreBlue,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(value, style = MaterialTheme.typography.titleLarge)
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
        }
    }
}

@Composable
private fun OwnerServiceHealthCard(
    health: com.example.data.HealthDto?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
) {
    val healthIsOk = health?.status.equals("ok", ignoreCase = true)
    val statusTint = when {
        loading -> FolioVaultPalette.CoreBlueDeep
        error != null -> FolioVaultPalette.Danger
        health == null -> FolioVaultPalette.InkMuted
        healthIsOk -> FolioVaultPalette.Success
        else -> FolioVaultPalette.Warning
    }
    val statusSurface = when {
        loading || health == null && error == null -> FolioVaultPalette.Mist
        error != null -> FolioVaultPalette.DangerSurface
        healthIsOk -> FolioVaultPalette.SuccessSurface
        else -> FolioVaultPalette.WarningSurface
    }
    FolioVaultGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = FolioVaultShape.card,
        fill = Color(0xF7FFFFFF),
        elevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(statusSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = statusTint,
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Vault service", style = MaterialTheme.typography.labelLarge)
                when {
                    loading -> Text("Checking service status…", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                    error != null -> Text(error, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.Danger)
                    health != null -> {
                        Text(
                            "Status: ${health.status} · Storage: ${health.storageBackend}",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                    else -> Text("No health check result yet", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                }
            }
            IconButton(onClick = onRefresh, enabled = !loading) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh service health")
            }
        }
    }
}

@Composable
private fun OwnerDocumentsScreen(
    state: OwnerUiState,
    selectedDocumentId: String?,
    onRefresh: () -> Unit,
    onUpload: () -> Unit,
    showUploadAction: Boolean,
    onGenerateCode: (String) -> Unit,
    onToggleDocumentAccess: (String, Boolean) -> Unit,
    onOpenDocument: (OwnerDocumentItemDto) -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val visibleDocuments = state.documents.filter { document ->
        searchQuery.isBlank() ||
            document.title.contains(searchQuery, ignoreCase = true) ||
            document.recipientLabel.contains(searchQuery, ignoreCase = true) ||
            document.ownerNote.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 960.dp)
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "documents-header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Documents", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        when {
                            !state.hasLoadedDocuments || state.isLoadingDocuments -> "Loading documents…"
                            state.documentsLoadError != null && state.documents.isEmpty() -> "Document list unavailable"
                            else -> "${state.documents.size} stored record(s)"
                        },
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
                IconButton(onClick = onRefresh, enabled = !state.isBusy) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh documents")
                }
            }
        }

        state.errorBanner
            ?.takeIf { it != state.documentsLoadError }
            ?.let { message ->
                item(key = "documents-action-error") { InlineNotice(message, true) }
            }
        state.documentsLoadError
            ?.takeIf { state.documents.isNotEmpty() }
            ?.let { message ->
                item(key = "documents-stale-records") {
                    InlineNotice("Showing previously loaded documents. Refresh failed: $message", true)
                }
            }
        state.statusBanner?.let { message ->
            item(key = "documents-status") { InlineNotice(message, false) }
        }

        if (showUploadAction) {
            item(key = "documents-upload-action") {
                Button(
                    onClick = onUpload,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(7.dp))
                    Text("Add PDF")
                }
            }
        }

        when {
            state.isLoadingDocuments || !state.hasLoadedDocuments -> {
                item(key = "documents-loading") {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingPanel("Loading documents")
                    }
                }
            }
            state.documents.isEmpty() && state.documentsLoadError != null -> {
                item(key = "documents-unavailable") {
                    EmptyStateCard(
                        "Documents unavailable",
                        "The vault could not return your document list. Check the connection and retry.",
                        "Retry",
                        onRefresh,
                    )
                }
            }
            state.documents.isEmpty() -> {
                item(key = "documents-empty") {
                    EmptyStateCard(
                        "Nothing in the vault",
                        "Your uploaded PDF records will appear here.",
                        if (showUploadAction) "Upload a PDF" else null,
                        onUpload,
                    )
                }
            }
            else -> {
                item(key = "documents-search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search library") },
                        placeholder = { Text("Title, recipient or note") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = FolioVaultShape.capsule,
                    )
                }
                if (visibleDocuments.isEmpty()) {
                    item(key = "documents-no-match") {
                        EmptyStateCard(
                            "No matching documents",
                            "Try another title, recipient label or note.",
                            null,
                            {},
                        )
                    }
                } else {
                    items(visibleDocuments, key = { it.documentId }) { document ->
                        OwnerDocumentManagementCard(
                            document,
                            state.isBusy,
                            selected = document.documentId == selectedDocumentId,
                            { onGenerateCode(document.documentId) },
                            { onToggleDocumentAccess(document.documentId, it) },
                            { onOpenDocument(document) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerDocumentManagementCard(
    document: OwnerDocumentItemDto,
    busy: Boolean,
    selected: Boolean,
    onGenerateCode: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onOpenDetails: () -> Unit,
) {
    var pendingAccessChange by remember(document.documentId) { mutableStateOf<Boolean?>(null) }
    FolioVaultGlassSurface(
        Modifier.fillMaxWidth(),
        shape = FolioVaultShape.card,
        fill = Color(0xF7FFFFFF),
        edge = if (selected) FolioVaultPalette.CoreBlue.copy(alpha = 0.55f) else FolioVaultPalette.GlassEdge,
        elevation = if (selected) 7.dp else 4.dp,
    ) {
        Column(Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(document.title, style = MaterialTheme.typography.titleMedium)
                    Text("Recipient: ${document.recipientLabel}", style = MaterialTheme.typography.bodyMedium, color = FolioVaultPalette.InkSecondary)
                }
                StatusLabel(if (document.isEnabled) "Enabled" else "Disabled", !document.isEnabled)
            }
            Spacer(Modifier.height(9.dp))
            Text("${document.pageCount} pages  •  ${formatBytes(document.fileSizeBytes.toLong())}", style = MaterialTheme.typography.labelMedium, color = FolioVaultPalette.InkMuted)
            if (document.ownerNote.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("Note shared with recipient", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                Text(document.ownerNote, style = MaterialTheme.typography.bodyMedium)
            }
            document.latestActivation?.let { activation ->
                Spacer(Modifier.height(8.dp))
                val label = when {
                    activation.isInvalidated -> "Last activation invalidated"
                    activation.isConsumed -> "Last code consumed"
                    else -> "Last code not consumed"
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = FolioVaultPalette.InkSecondary)
            }
            if (selected) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "Details and access controls open alongside the list",
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioVaultPalette.CoreBlueDeep,
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Document access", style = MaterialTheme.typography.labelLarge)
                        Text(if (document.isEnabled) "Recipients can open this grant" else "Recipient access is disabled", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkSecondary)
                    }
                    Switch(
                        checked = document.isEnabled,
                        onCheckedChange = { pendingAccessChange = it },
                        enabled = !busy,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenDetails,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = FolioVaultShape.capsule,
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Details")
                    }
                    Button(
                        onClick = onGenerateCode,
                        enabled = !busy && document.isEnabled,
                        modifier = Modifier.weight(1f),
                        shape = FolioVaultShape.capsule,
                    ) { Text("Issue code") }
                }
            }
        }
    }
    pendingAccessChange?.let { nextEnabled ->
        AlertDialog(
            onDismissRequest = { pendingAccessChange = null },
            title = { Text(if (nextEnabled) "Enable document access?" else "Disable document access?") },
            text = {
                Text(
                    if (nextEnabled) {
                        "The recipient will be able to access this document again, subject to the existing device authorization."
                    } else {
                        "The recipient will no longer be able to open this document. Existing device authorization remains recorded, but access is disabled."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingAccessChange = null
                        onToggle(nextEnabled)
                    },
                    enabled = !busy,
                ) { Text(if (nextEnabled) "Enable access" else "Disable access") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAccessChange = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun OwnerDocumentRow(document: OwnerDocumentItemDto, onClick: () -> Unit) {
    FolioVaultGlassSurface(
        Modifier.fillMaxWidth().clickable(
            role = androidx.compose.ui.semantics.Role.Button,
            onClick = onClick,
        ),
        shape = FolioVaultShape.control,
        fill = Color(0xEDFFFFFF),
        elevation = 1.dp,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Description, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(document.title, style = MaterialTheme.typography.titleMedium)
                Text("${document.recipientLabel}  •  ${document.pageCount} pages", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
            }
            StatusLabel(if (document.isEnabled) "Enabled" else "Off", !document.isEnabled)
        }
    }
}

@Composable
private fun OwnerDevicesScreen(
    documents: List<OwnerDocumentItemDto>,
    busy: Boolean,
    documentsLoaded: Boolean,
    loadingDocuments: Boolean,
    error: String?,
    actionError: String?,
    statusMessage: String?,
    onRevokeDevice: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val devices = documents.flatMap { document ->
        document.boundDevices.map { device -> document to device }
    }
    val activeDeviceCount = devices.count { (_, device) -> !device.isRevoked }
    val revokedDeviceCount = devices.count { (_, device) -> device.isRevoked }
    val documentsWithBindings = devices.map { (document, _) -> document.documentId }.distinct().size
    var pendingDevice by remember { mutableStateOf<Pair<String, String>?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val visibleDevices = devices.filter { (document, device) ->
        searchQuery.isBlank() ||
            device.deviceLabel.contains(searchQuery, ignoreCase = true) ||
            device.keyFingerprint.contains(searchQuery, ignoreCase = true) ||
            device.keySecurityLevel.contains(searchQuery, ignoreCase = true) ||
            document.title.contains(searchQuery, ignoreCase = true)
    }

    val deviceList: @Composable (Modifier) -> Unit = { listModifier ->
        LazyColumn(
            modifier = listModifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "devices-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Bound devices", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${devices.size} device binding record(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                    IconButton(onClick = onRefresh, enabled = !busy) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh bound devices")
                    }
                }
            }
            item(key = "devices-description") {
                Text(
                    "Review the devices currently or previously bound to your documents.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
            actionError?.takeIf { it != error }?.let { message ->
                item(key = "devices-action-error") { InlineNotice(message, true) }
            }
            statusMessage?.let { message ->
                item(key = "devices-status") { InlineNotice(message, false) }
            }
            error?.takeIf { devices.isNotEmpty() }?.let { message ->
                item(key = "devices-stale-records") {
                    InlineNotice("Showing previously loaded device records. Refresh failed: $message", true)
                }
            }

            when {
                loadingDocuments || !documentsLoaded -> {
                    item(key = "devices-loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingPanel("Loading bound devices")
                        }
                    }
                }
                devices.isEmpty() && error != null -> {
                    item(key = "devices-unavailable") {
                        EmptyStateCard(
                            "Device information unavailable",
                            "The vault could not return the document and device list. Check the connection and retry.",
                            "Retry",
                            onRefresh,
                        )
                    }
                }
                devices.isEmpty() -> {
                    item(key = "devices-empty") {
                        EmptyStateCard(
                            "No bound devices",
                            "Devices appear here after a recipient activates a document.",
                            null,
                            {},
                        )
                    }
                }
                else -> {
                    item(key = "devices-search") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search devices") },
                            placeholder = { Text("Device, document or key fingerprint") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear device search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = FolioVaultShape.capsule,
                        )
                    }
                    if (visibleDevices.isEmpty()) {
                        item(key = "devices-no-match") {
                            EmptyStateCard(
                                "No matching devices",
                                "Try another device label, document title or key fingerprint.",
                                null,
                                {},
                            )
                        }
                    } else {
                        items(
                            visibleDevices,
                            key = { "${it.first.documentId}:${it.second.deviceId}" },
                        ) { (document, device) ->
                            FolioVaultGlassSurface(
                                Modifier.fillMaxWidth(),
                                shape = FolioVaultShape.card,
                                fill = Color(0xF8FFFFFF),
                                elevation = 3.dp,
                            ) {
                                Column(Modifier.padding(17.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE7F0FF)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.Devices, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(device.deviceLabel, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                document.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FolioVaultPalette.InkSecondary,
                                            )
                                        }
                                        StatusLabel(if (device.isRevoked) "Revoked" else "Active", device.isRevoked)
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    DetailValueRow("Key security level", device.keySecurityLevel)
                                    DetailValueRow("Key algorithm", device.keyAlgorithm)
                                    DetailValueRow("Fingerprint", device.keyFingerprint)
                                    DetailValueRow("Bound", formatServerTimestamp(device.createdAt))
                                    DetailValueRow("Last seen", formatServerTimestamp(device.lastSeenAt))
                                    device.revokedAt?.let { revokedAt ->
                                        DetailValueRow("Revoked", formatServerTimestamp(revokedAt))
                                    }
                                    if (!device.isRevoked) {
                                        TextButton(
                                            onClick = { pendingDevice = device.deviceId to device.deviceLabel },
                                            enabled = !busy,
                                            modifier = Modifier.align(Alignment.End).padding(top = 5.dp),
                                        ) {
                                            Icon(Icons.Default.LinkOff, contentDescription = null, tint = FolioVaultPalette.Danger)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Revoke device", color = FolioVaultPalette.Danger)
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

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 900.dp) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.weight(1.22f).fillMaxHeight()) {
                    deviceList(Modifier.fillMaxSize())
                }
                Column(
                    Modifier
                        .weight(0.78f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(end = 20.dp, top = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OwnerDeviceSummaryPanel(
                        documentsLoaded = documentsLoaded,
                        loading = loadingDocuments,
                        error = error,
                        totalBindings = devices.size,
                        activeBindings = activeDeviceCount,
                        revokedBindings = revokedDeviceCount,
                        documentsWithBindings = documentsWithBindings,
                    )
                }
            }
        } else {
            deviceList(Modifier.fillMaxSize())
        }
    }

    pendingDevice?.let { (deviceId, label) ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingDevice = null },
            title = { Text("Revoke device access?") },
            text = {
                Text("The server will revoke the device binding for $label. This cannot be undone here.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDevice = null
                        onRevokeDevice(deviceId)
                    },
                    enabled = !busy,
                ) {
                    Text("Revoke", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDevice = null }, enabled = !busy) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun OwnerDeviceSummaryPanel(
    documentsLoaded: Boolean,
    loading: Boolean,
    error: String?,
    totalBindings: Int,
    activeBindings: Int,
    revokedBindings: Int,
    documentsWithBindings: Int,
) {
    FolioVaultGlassSurface(
        Modifier.fillMaxWidth(),
        shape = FolioVaultShape.panel,
        fill = Color(0xF8FFFFFF),
        elevation = 4.dp,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE7F0FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("Binding overview", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Server-reported device records",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
            }
            if (loading || !documentsLoaded) {
                Spacer(Modifier.height(18.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(
                    "Loading device records…",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Spacer(Modifier.height(16.dp))
                if (error != null) {
                    InlineNotice("These figures reflect the last loaded records; refresh failed.", true)
                }
                DetailValueRow("Total binding records", totalBindings.toString())
                DetailValueRow("Active bindings", activeBindings.toString())
                DetailValueRow("Revoked bindings", revokedBindings.toString())
                DetailValueRow("Documents with bindings", documentsWithBindings.toString())
            }
            Divider(color = FolioVaultPalette.Mist, modifier = Modifier.padding(vertical = 16.dp))
            Text("Binding rules", style = MaterialTheme.typography.titleMedium)
            Text(
                "Each protected document has one active recipient-device binding at a time. The owner can revoke an active binding before another device is authorized.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioVaultPalette.InkSecondary,
                modifier = Modifier.padding(top = 7.dp),
            )
            Text(
                "Key security level and fingerprint are recorded per binding. These details are server-reported metadata, not a claim of hardware attestation.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkMuted,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun OwnerSecurityScreen(
    state: OwnerUiState,
    onSensitiveCredentialInputChange: (Boolean) -> Unit,
    onRotateCredential: (String, String) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onSignOut: () -> Unit,
) {
    var currentPassphrase by remember { mutableStateOf("") }
    var newPassphrase by remember { mutableStateOf("") }
    var confirmNewPassphrase by remember { mutableStateOf("") }
    var showCurrentPassphrase by rememberSaveable { mutableStateOf(false) }
    var showNewPassphrase by rememberSaveable { mutableStateOf(false) }
    var showConfirmPassphrase by rememberSaveable { mutableStateOf(false) }
    var previousCredentialVersion by remember { mutableIntStateOf(state.credentialVersion) }
    var confirmRotate by remember { mutableStateOf(false) }
    var confirmRevoke by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            currentPassphrase = ""
            newPassphrase = ""
            confirmNewPassphrase = ""
            onSensitiveCredentialInputChange(false)
        }
    }

    LaunchedEffect(state.credentialVersion) {
        if (state.credentialVersion != previousCredentialVersion) {
            currentPassphrase = ""
            newPassphrase = ""
            confirmNewPassphrase = ""
            onSensitiveCredentialInputChange(false)
            previousCredentialVersion = state.credentialVersion
        }
    }

    Column(
        Modifier
            .widthIn(max = 1080.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Security & sessions", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Manage the Owner credential and active sessions.",
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 5.dp, bottom = 15.dp),
                )
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE7F0FF)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
            }
        }
        state.errorBanner?.let { InlineNotice(it, true) }
        state.statusBanner?.let { InlineNotice(it, false) }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 860.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.weight(1.12f)) {
                        OwnerCredentialRotationCard(
                            state = state,
                            currentPassphrase = currentPassphrase,
                            newPassphrase = newPassphrase,
                            confirmNewPassphrase = confirmNewPassphrase,
                            showCurrentPassphrase = showCurrentPassphrase,
                            showNewPassphrase = showNewPassphrase,
                            showConfirmPassphrase = showConfirmPassphrase,
                            onCurrentPassphraseChange = { value ->
                                currentPassphrase = value.take(256)
                                onSensitiveCredentialInputChange(
                                    value.isNotEmpty() || newPassphrase.isNotEmpty() || confirmNewPassphrase.isNotEmpty(),
                                )
                            },
                            onNewPassphraseChange = { value ->
                                newPassphrase = value.take(256)
                                onSensitiveCredentialInputChange(
                                    currentPassphrase.isNotEmpty() || value.isNotEmpty() || confirmNewPassphrase.isNotEmpty(),
                                )
                            },
                            onConfirmPassphraseChange = { value ->
                                confirmNewPassphrase = value.take(256)
                                onSensitiveCredentialInputChange(
                                    currentPassphrase.isNotEmpty() || newPassphrase.isNotEmpty() || value.isNotEmpty(),
                                )
                            },
                            onToggleCurrentVisibility = { showCurrentPassphrase = !showCurrentPassphrase },
                            onToggleNewVisibility = { showNewPassphrase = !showNewPassphrase },
                            onToggleConfirmVisibility = { showConfirmPassphrase = !showConfirmPassphrase },
                            onRequestRotation = { confirmRotate = true },
                        )
                    }
                    Box(Modifier.weight(0.88f)) {
                        OwnerSessionControlsCard(
                            state = state,
                            onRequestRevokeAll = { confirmRevoke = true },
                            onSignOut = onSignOut,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OwnerCredentialRotationCard(
                        state = state,
                        currentPassphrase = currentPassphrase,
                        newPassphrase = newPassphrase,
                        confirmNewPassphrase = confirmNewPassphrase,
                        showCurrentPassphrase = showCurrentPassphrase,
                        showNewPassphrase = showNewPassphrase,
                        showConfirmPassphrase = showConfirmPassphrase,
                        onCurrentPassphraseChange = { value ->
                                currentPassphrase = value.take(256)
                                onSensitiveCredentialInputChange(
                                    value.isNotBlank() || newPassphrase.isNotBlank() || confirmNewPassphrase.isNotBlank(),
                                )
                            },
                        onNewPassphraseChange = { value ->
                                newPassphrase = value.take(256)
                                onSensitiveCredentialInputChange(
                                    currentPassphrase.isNotBlank() || value.isNotBlank() || confirmNewPassphrase.isNotBlank(),
                                )
                            },
                        onConfirmPassphraseChange = { value ->
                                confirmNewPassphrase = value.take(256)
                                onSensitiveCredentialInputChange(
                                    currentPassphrase.isNotBlank() || newPassphrase.isNotBlank() || value.isNotBlank(),
                                )
                            },
                        onToggleCurrentVisibility = { showCurrentPassphrase = !showCurrentPassphrase },
                        onToggleNewVisibility = { showNewPassphrase = !showNewPassphrase },
                        onToggleConfirmVisibility = { showConfirmPassphrase = !showConfirmPassphrase },
                        onRequestRotation = { confirmRotate = true },
                    )
                    OwnerSessionControlsCard(
                        state = state,
                        onRequestRevokeAll = { confirmRevoke = true },
                        onSignOut = onSignOut,
                    )
                }
            }
        }
    }

    if (confirmRotate) {
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) confirmRotate = false },
            title = { Text("Rotate Owner credential?") },
            text = {
                Text(
                    "The new passphrase will replace the current one. Existing Owner sessions will be revoked by the server. The form will clear only after the server confirms the credential rotation.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRotate = false
                        onRotateCredential(currentPassphrase, newPassphrase)
                    },
                    enabled = !state.isBusy,
                ) { Text("Rotate credential") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRotate = false }, enabled = !state.isBusy) {
                    Text("Cancel")
                }
            },
        )
    }

    if (confirmRevoke) {
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) confirmRevoke = false },
            title = { Text("Revoke all Owner sessions?") },
            text = {
                Text("All active Owner sessions, including this one, will be invalidated.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRevoke = false
                        onRevokeAllSessions()
                    },
                    enabled = !state.isBusy,
                ) { Text("Revoke sessions", color = FolioVaultPalette.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevoke = false }, enabled = !state.isBusy) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun OwnerCredentialRotationCard(
    state: OwnerUiState,
    currentPassphrase: String,
    newPassphrase: String,
    confirmNewPassphrase: String,
    showCurrentPassphrase: Boolean,
    showNewPassphrase: Boolean,
    showConfirmPassphrase: Boolean,
    onCurrentPassphraseChange: (String) -> Unit,
    onNewPassphraseChange: (String) -> Unit,
    onConfirmPassphraseChange: (String) -> Unit,
    onToggleCurrentVisibility: () -> Unit,
    onToggleNewVisibility: () -> Unit,
    onToggleConfirmVisibility: () -> Unit,
    onRequestRotation: () -> Unit,
) {
    val currentCredentialValid = currentPassphrase.length in 8..256
    val newCredentialValid = newPassphrase.length in 14..256 &&
        newPassphrase != currentPassphrase &&
        newPassphrase == confirmNewPassphrase
    val canRotate = !state.isBusy && currentCredentialValid && newCredentialValid

    FolioVaultGlassSurface(
        Modifier.fillMaxWidth(),
        shape = FolioVaultShape.panel,
        fill = Color(0xF8FFFFFF),
        elevation = 4.dp,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFE7F0FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("Rotate Owner passphrase", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Update the credential used for Owner sign-in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
            }
            Text(
                "Use at least 14 characters. Rotation revokes prior Owner sessions.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkSecondary,
                modifier = Modifier.padding(top = 14.dp),
            )
            OutlinedTextField(
                value = currentPassphrase,
                onValueChange = onCurrentPassphraseChange,
                label = { Text("Current passphrase") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                visualTransformation = if (showCurrentPassphrase) {
                    androidx.compose.ui.text.input.VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                singleLine = true,
                enabled = !state.isBusy,
                trailingIcon = {
                    IconButton(onClick = onToggleCurrentVisibility) {
                        Icon(
                            if (showCurrentPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showCurrentPassphrase) "Hide current passphrase" else "Show current passphrase",
                        )
                    }
                },
            )
            OutlinedTextField(
                value = newPassphrase,
                onValueChange = onNewPassphraseChange,
                label = { Text("New passphrase (14+ characters)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                visualTransformation = if (showNewPassphrase) {
                    androidx.compose.ui.text.input.VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                singleLine = true,
                enabled = !state.isBusy,
                trailingIcon = {
                    IconButton(onClick = onToggleNewVisibility) {
                        Icon(
                            if (showNewPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showNewPassphrase) "Hide new passphrase" else "Show new passphrase",
                        )
                    }
                },
            )
            OutlinedTextField(
                value = confirmNewPassphrase,
                onValueChange = onConfirmPassphraseChange,
                label = { Text("Confirm new passphrase") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { if (canRotate) onRequestRotation() },
                ),
                visualTransformation = if (showConfirmPassphrase) {
                    androidx.compose.ui.text.input.VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                singleLine = true,
                enabled = !state.isBusy,
                isError = confirmNewPassphrase.isNotEmpty() && confirmNewPassphrase != newPassphrase,
                trailingIcon = {
                    IconButton(onClick = onToggleConfirmVisibility) {
                        Icon(
                            if (showConfirmPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showConfirmPassphrase) "Hide confirmation passphrase" else "Show confirmation passphrase",
                        )
                    }
                },
            )
            if (currentPassphrase.isNotEmpty() && currentPassphrase.length < 8) {
                Text(
                    "Current passphrase must contain at least 8 characters.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.Danger,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
            if (newPassphrase.isNotEmpty() && newPassphrase.length < 14) {
                Text(
                    "New passphrase must contain at least 14 characters.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.Danger,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
            if (newPassphrase.isNotEmpty() && newPassphrase == currentPassphrase) {
                Text(
                    "New passphrase must differ from the current passphrase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.Danger,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
            if (confirmNewPassphrase.isNotEmpty() && confirmNewPassphrase != newPassphrase) {
                Text(
                    "The new passphrases do not match.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.Danger,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
            Button(
                onClick = onRequestRotation,
                enabled = canRotate,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 50.dp),
                shape = FolioVaultShape.capsule,
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (state.isBusy) "Rotating credential…" else "Rotate credential")
            }
        }
    }
}

@Composable
private fun OwnerSessionControlsCard(
    state: OwnerUiState,
    onRequestRevokeAll: () -> Unit,
    onSignOut: () -> Unit,
) {
    FolioVaultGlassSurface(
        Modifier.fillMaxWidth(),
        shape = FolioVaultShape.panel,
        fill = Color(0xF8FFFFFF),
        elevation = 4.dp,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFE7F5F0)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Devices, contentDescription = null, tint = FolioVaultPalette.Success)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("Session controls", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Review and invalidate active Owner sessions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            DetailValueRow("Credential version", state.credentialVersion.toString())
            DetailValueRow("Session expires", formatSessionExpiry(state.sessionExpiresAtEpoch))
            Text(
                "Revoking sessions invalidates every active Owner session, including the current one.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkSecondary,
                modifier = Modifier.padding(top = 12.dp),
            )
            OutlinedButton(
                onClick = onRequestRevokeAll,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 48.dp),
                enabled = !state.isBusy,
                shape = FolioVaultShape.capsule,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FolioVaultPalette.Danger),
            ) {
                Icon(Icons.Default.NoAccounts, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Revoke all Owner sessions")
            }
            TextButton(
                onClick = onSignOut,
                modifier = Modifier.align(Alignment.End).padding(top = 7.dp),
                enabled = !state.isBusy,
            ) {
                Icon(Icons.Default.Logout, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Sign out")
            }
        }
    }
}

@Composable
private fun OwnerUploadDialog(
    pickedPdfName: String?,
    pickerError: String?,
    busy: Boolean,
    onChoosePdf: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var recipient by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val canUpload = !busy &&
        pickedPdfName != null &&
        title.isNotBlank() &&
        recipient.isNotBlank()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Upload protected PDF")
                Text(
                    "Create a server-protected document grant",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Text(
                    "The original PDF is sent to the vault service for protected processing. The recipient receives watermarked rendered pages, not the source file.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
                FolioVaultGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FolioVaultShape.control,
                    fill = Color(0xFFEAF2F9),
                    elevation = 0.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = FolioVaultPalette.CoreBlueDeep,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                pickedPdfName ?: "No PDF selected",
                                style = MaterialTheme.typography.labelLarge,
                                color = FolioVaultPalette.Ink,
                            )
                            Text(
                                if (pickedPdfName == null) "Choose a PDF from this device" else "Selected for protected processing",
                                style = MaterialTheme.typography.labelSmall,
                                color = FolioVaultPalette.InkSecondary,
                            )
                        }
                        if (pickedPdfName != null) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "PDF selected", tint = FolioVaultPalette.Success)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onChoosePdf,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    enabled = !busy,
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(7.dp))
                    Text(if (pickedPdfName == null) "Choose PDF" else "Choose another PDF")
                }
                Text(
                    "PDF files up to 20 MB are accepted.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkMuted,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(180) },
                    label = { Text("Document title") },
                    supportingText = { Text("${title.length}/180") },
                    placeholder = { Text("e.g. Project proposal") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                )
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it.take(120) },
                    label = { Text("Recipient label") },
                    supportingText = { Text("${recipient.length}/120") },
                    placeholder = { Text("Person or device recipient") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                        capitalization = KeyboardCapitalization.Words,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canUpload) onSubmit(title.trim(), recipient.trim(), note.trim())
                        },
                    ),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(500) },
                    label = { Text("Note shared with recipient (optional)") },
                    supportingText = { Text("${note.length}/500") },
                    placeholder = { Text("Add context for the recipient") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default,
                    ),
                )
                pickerError?.let { InlineNotice(it, true) }
                if (busy) {
                    FolioVaultGlassSurface(
                        Modifier.fillMaxWidth(),
                        shape = FolioVaultShape.control,
                        fill = Color(0xFFEAF2F9),
                        elevation = 0.dp,
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(9.dp))
                            Column {
                                Text("Preparing protected document…", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Keep FolioVault open until the server responds.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FolioVaultPalette.InkSecondary,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title.trim(), recipient.trim(), note.trim()) },
                enabled = canUpload,
                shape = FolioVaultShape.capsule,
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("Upload securely")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun OwnerActivationCodeDialog(code: String, expiresAt: String, onDismiss: () -> Unit) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }

    DisposableEffect(code, clipboard) {
        onDispose {
            if (clipboard.getText()?.text == code) {
                clipboard.setText(AnnotatedString(""))
            }
        }
    }

    val dismissDialog = {
        if (copied && clipboard.getText()?.text == code) {
            clipboard.setText(AnnotatedString(""))
        }
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = dismissDialog,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE7F0FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = FolioVaultPalette.CoreBlueDeep)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("One-time activation code")
                    Text(
                        "Issued by the vault server",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Share this code privately with the intended recipient. It can be used only once.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioVaultPalette.InkSecondary,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(FolioVaultShape.panel)
                        .background(Color(0xFFEAF2FF))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "ACTIVATION CODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                    Text(
                        code,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        ),
                        color = FolioVaultPalette.CoreBlueDeep,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Divider(color = FolioVaultPalette.GlassEdgeCool)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Expires",
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                        Text(
                            formatServerTimestamp(expiresAt),
                            style = MaterialTheme.typography.labelMedium,
                            color = FolioVaultPalette.Ink,
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(
                        if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(if (copied) "Copy again" else "Copy activation code")
                }
                if (copied) {
                    InlineNotice(
                        "Copied. Share it only with the intended recipient; the app clears this code from the clipboard when it is still present as you close this dialog.",
                        false,
                    )
                    TextButton(
                        onClick = {
                            if (clipboard.getText()?.text == code) {
                                clipboard.setText(AnnotatedString(""))
                            }
                            copied = false
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Clear clipboard")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = dismissDialog,
                shape = FolioVaultShape.capsule,
            ) {
                Text("Done")
            }
        },
    )
}

@Composable
private fun AccessStateScreen(title: String, message: String) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = FolioVaultPalette.Danger, modifier = Modifier.size(45.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = FolioVaultPalette.InkSecondary)
    }
}

@Composable
private fun LoadingPanel(message: String) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = FolioVaultPalette.CoreBlue)
        Spacer(Modifier.height(12.dp))
        Text(message, color = FolioVaultPalette.InkSecondary)
    }
}

@Composable
private fun EmptyStateCard(title: String, message: String, action: String?, onAction: () -> Unit) {
    FolioVaultGlassSurface(Modifier.fillMaxWidth().padding(top = 12.dp), shape = FolioVaultShape.card, fill = Color(0xF7FFFFFF)) {
        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Archive, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(9.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = FolioVaultPalette.InkSecondary)
            if (action != null) {
                Button(onClick = onAction, modifier = Modifier.fillMaxWidth().padding(top = 14.dp), shape = FolioVaultShape.capsule) { Text(action) }
            }
        }
    }
}

@Composable
private fun InlineNotice(message: String, isError: Boolean) {
    val background = if (isError) FolioVaultPalette.DangerSurface else FolioVaultPalette.SuccessSurface
    val foreground = if (isError) FolioVaultPalette.Danger else FolioVaultPalette.Success
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(FolioVaultShape.control)
            .background(background)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(if (isError) Icons.Default.Lock else Icons.Default.CheckCircle, contentDescription = null, tint = foreground, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(message, color = foreground, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ActivationLifecycleLabel(
    label: String,
    invalidated: Boolean,
    consumed: Boolean,
) {
    val background = when {
        invalidated -> FolioVaultPalette.DangerSurface
        consumed -> Color(0xFFEAF2F9)
        else -> Color(0xFFE7F0FF)
    }
    val foreground = when {
        invalidated -> FolioVaultPalette.Danger
        consumed -> FolioVaultPalette.InkSecondary
        else -> FolioVaultPalette.CoreBlueDeep
    }
    Row(
        Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(foreground),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, color = foreground, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun StatusLabel(label: String, error: Boolean) {
    val tone = if (error) FolioVaultPalette.Danger else FolioVaultPalette.Success
    Row(Modifier.clip(CircleShape).background(if (error) FolioVaultPalette.DangerSurface else FolioVaultPalette.SuccessSurface).padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(tone))
        Spacer(Modifier.width(5.dp))
        Text(label, color = tone, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun VaultCoreGraphic(
    modifier: Modifier = Modifier,
    yawDegrees: Float = 16f,
    openingProgress: Float = 0f,
) {
    Canvas(modifier) {
        data class ProjectedPoint(val point: Offset, val depth: Float)
        data class VaultFace(val indices: List<Int>, val colors: List<Color>)

        val unit = minOf(size.width, size.height) / 235f
        val cx = size.width / 2f
        val cy = size.height * 0.49f
        val yaw = Math.toRadians(yawDegrees.toDouble())
        val cosine = kotlin.math.cos(yaw).toFloat()
        val sine = kotlin.math.sin(yaw).toFloat()
        val focalLength = 760f * unit

        fun project(x: Float, y: Float, z: Float): ProjectedPoint {
            val rotatedX = x * cosine + z * sine
            val rotatedZ = -x * sine + z * cosine
            val perspective = focalLength / (focalLength - rotatedZ * unit).coerceAtLeast(focalLength * 0.55f)
            return ProjectedPoint(
                point = Offset(
                    x = cx + rotatedX * unit * perspective,
                    y = cy + y * unit * perspective,
                ),
                depth = rotatedZ,
            )
        }

        fun pathFor(points: List<ProjectedPoint>): Path = Path().apply {
            if (points.isNotEmpty()) {
                moveTo(points.first().point.x, points.first().point.y)
                points.drop(1).forEach { lineTo(it.point.x, it.point.y) }
                close()
            }
        }

        fun drawFaces(vertices: List<ProjectedPoint>, faces: List<VaultFace>, edgeAlpha: Float) {
            val ordered = faces.sortedBy { face ->
                face.indices.map { vertices[it].depth }.average()
            }
            ordered.forEach { face ->
                val points = face.indices.map { vertices[it] }
                val path = pathFor(points)
                val startPoint = points.first().point
                val endPoint = points[2].point
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = face.colors,
                        start = startPoint,
                        end = endPoint,
                    ),
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = edgeAlpha),
                    style = Stroke(width = 1.25f * unit),
                )
            }
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x9977DDFB),
                    Color(0x4478BFFF),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = 118f * unit,
            ),
            radius = 118f * unit,
            center = Offset(cx, cy),
        )

        // Floating pearl plinth grounds the transparent enclosure without a heavy safe-like base.
        val plinth = listOf(
            project(-104f, 81f, -62f),
            project(104f, 81f, -62f),
            project(104f, 81f, 62f),
            project(-104f, 81f, 62f),
            project(-104f, 91f, -62f),
            project(104f, 91f, -62f),
            project(104f, 91f, 62f),
            project(-104f, 91f, 62f),
        )
        drawFaces(
            plinth,
            listOf(
                VaultFace(
                    listOf(0, 1, 2, 3),
                    listOf(Color(0xFFFFFBFE), Color(0xFFF0E8F1), Color(0xFFFFF7F1)),
                ),
                VaultFace(
                    listOf(3, 2, 6, 7),
                    listOf(Color(0xFFDCCFE2), Color(0xFFF5E9F2)),
                ),
                VaultFace(
                    listOf(1, 5, 6, 2),
                    listOf(Color(0xFFF6EFF5), Color(0xFFD6E8E9)),
                ),
            ),
            edgeAlpha = 0.88f,
        )
        val plinthFrontLeft = project(-78f, 85f, 63f).point
        val plinthFrontRight = project(78f, 85f, 63f).point
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color(0x88D7B7E1), Color(0xEEFFFFFF), Color(0x88BDE7E9)),
                start = plinthFrontLeft,
                end = plinthFrontRight,
            ),
            start = plinthFrontLeft,
            end = plinthFrontRight,
            strokeWidth = 2.0f * unit,
        )

        // Transparent enclosure: back shell, side panes and front glass are separate projected faces.
        val enclosure = listOf(
            project(-91f, -78f, -48f),
            project(91f, -78f, -48f),
            project(91f, 78f, -48f),
            project(-91f, 78f, -48f),
            project(-91f, -78f, 48f),
            project(91f, -78f, 48f),
            project(91f, 78f, 48f),
            project(-91f, 78f, 48f),
        )
        drawFaces(
            enclosure,
            listOf(
                VaultFace(listOf(0, 1, 2, 3), listOf(Color(0x20E6C9E5), Color(0x18FFFFFF))),
                VaultFace(listOf(0, 4, 7, 3), listOf(Color(0x2AFFFFFF), Color(0x22E7CFE5))),
                VaultFace(listOf(1, 5, 6, 2), listOf(Color(0x20CBE9E8), Color(0x18FFFFFF))),
                VaultFace(listOf(0, 1, 5, 4), listOf(Color(0x66FFFFFF), Color(0x22E7D4E8))),
            ),
            edgeAlpha = 0.42f,
        )

        // Two lightweight front-glass panels slide outward during the authorized reveal.
        // Their movement is visual only; it never controls or implies authorization.
        val doorShift = 23f * openingProgress.coerceIn(0f, 1f)
        val leftDoor = listOf(
            project(-91f - doorShift, -78f, 51f),
            project(0f - doorShift, -78f, 51f),
            project(0f - doorShift, 78f, 51f),
            project(-91f - doorShift, 78f, 51f),
        )
        val rightDoor = listOf(
            project(0f + doorShift, -78f, 51f),
            project(91f + doorShift, -78f, 51f),
            project(91f + doorShift, 78f, 51f),
            project(0f + doorShift, 78f, 51f),
        )
        val doorGlass = listOf(
            VaultFace(
                listOf(0, 1, 2, 3),
                listOf(Color(0x64FFFFFF), Color(0x28E6CDE7), Color(0x20D6EFF0)),
            ),
        )
        drawFaces(leftDoor, doorGlass, edgeAlpha = 0.72f)
        drawFaces(rightDoor, doorGlass, edgeAlpha = 0.72f)

        if (openingProgress > 0.02f) {
            val leftSeamTop = project(-doorShift, -75f, 52f).point
            val leftSeamBottom = project(-doorShift, 75f, 52f).point
            val rightSeamTop = project(doorShift, -75f, 52f).point
            val rightSeamBottom = project(doorShift, 75f, 52f).point
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xDFFFFFFF), Color(0x8878D8F4)),
                    start = leftSeamTop,
                    end = leftSeamBottom,
                ),
                start = leftSeamTop,
                end = leftSeamBottom,
                strokeWidth = 1.5f * unit,
            )
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xDFFFFFFF), Color(0x8878D8F4)),
                    start = rightSeamTop,
                    end = rightSeamBottom,
                ),
                start = rightSeamTop,
                end = rightSeamBottom,
                strokeWidth = 1.5f * unit,
            )
        }

        // A softly lit inner frame gives the glass enclosure a visible depth boundary.
        val innerFrame = listOf(
            project(-73f, -61f, -33f),
            project(73f, -61f, -33f),
            project(73f, 61f, -33f),
            project(-73f, 61f, -33f),
            project(-73f, -61f, 33f),
            project(73f, -61f, 33f),
            project(73f, 61f, 33f),
            project(-73f, 61f, 33f),
        )
        val frameEdges = listOf(
            0 to 1, 1 to 2, 2 to 3, 3 to 0,
            4 to 5, 5 to 6, 6 to 7, 7 to 4,
            0 to 4, 1 to 5, 2 to 6, 3 to 7,
        )
        frameEdges.forEachIndexed { index, (a, b) ->
            val p1 = innerFrame[a].point
            val p2 = innerFrame[b].point
            drawLine(
                brush = Brush.linearGradient(
                    colors = if (index % 3 == 0) {
                        listOf(Color(0xDFFFFFFF), Color(0xAA78D8F4))
                    } else {
                        listOf(Color(0x77FFFFFF), Color(0x667FC9F2))
                    },
                    start = p1,
                    end = p2,
                ),
                start = p1,
                end = p2,
                strokeWidth = if (index % 3 == 0) 2.1f * unit else 1.15f * unit,
            )
        }

        // The luminous blue core is a true projected cube, not a flat icon.
        val cubeSize = 49f
        val cubeDepth = 43f
        val cube = listOf(
            project(-cubeSize, -cubeSize, -cubeDepth),
            project(cubeSize, -cubeSize, -cubeDepth),
            project(cubeSize, cubeSize, -cubeDepth),
            project(-cubeSize, cubeSize, -cubeDepth),
            project(-cubeSize, -cubeSize, cubeDepth),
            project(cubeSize, -cubeSize, cubeDepth),
            project(cubeSize, cubeSize, cubeDepth),
            project(-cubeSize, cubeSize, cubeDepth),
        )
        drawFaces(
            cube,
            listOf(
                VaultFace(listOf(0, 1, 2, 3), listOf(Color(0xFFBFEFFF), Color(0xFF63BAF5), Color(0xFF2879F4))),
                VaultFace(listOf(0, 4, 7, 3), listOf(Color(0xFFE9FCFF), Color(0xFF83DFFF), Color(0xFF2879F4))),
                VaultFace(listOf(1, 5, 6, 2), listOf(Color(0xFF8CE4FF), Color(0xFF398CEC), Color(0xFF174DB8))),
                VaultFace(listOf(0, 1, 5, 4), listOf(Color(0xFFF6FEFF), Color(0xFFB8EDFF), Color(0xFF63BAF5))),
                VaultFace(listOf(4, 5, 6, 7), listOf(Color(0xFF65D5FF), Color(0xFF2879F4), Color(0xFF174DB8))),
            ),
            edgeAlpha = 0.96f,
        )

        // Fine circuit paths make the blue cube read as a computational core, not a plain jewel.
        fun drawCircuitTrace(points: List<Pair<Float, Float>>, alpha: Float = 0.76f) {
            val projected = points.map { (x, y) -> project(x, y, cubeDepth + 0.8f).point }
            projected.zipWithNext().forEach { (start, end) ->
                drawLine(
                    color = Color(0xFFB9F4FF).copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = 0.72f * unit,
                )
            }
            projected.forEach { point ->
                drawCircle(
                    color = Color(0xFFECFCFF).copy(alpha = alpha),
                    radius = 1.05f * unit,
                    center = point,
                )
            }
        }
        drawCircuitTrace(listOf(-36f to -24f, -20f to -24f, -20f to -12f, -6f to -12f))
        drawCircuitTrace(listOf(8f to -34f, 8f to -20f, 20f to -20f, 20f to -8f, 35f to -8f), 0.68f)
        drawCircuitTrace(listOf(-38f to 4f, -24f to 4f, -24f to 18f, -10f to 18f, -10f to 34f), 0.62f)
        drawCircuitTrace(listOf(4f to 8f, 18f to 8f, 18f to 22f, 34f to 22f), 0.72f)
        drawCircuitTrace(listOf(-2f to -38f, -2f to -28f, 12f to -28f), 0.55f)

        // A compact processor outline anchors the circuitry on the front plane.
        val chipOutline = listOf(
            project(-13f, -9f, cubeDepth + 1.2f).point,
            project(13f, -9f, cubeDepth + 1.2f).point,
            project(13f, 9f, cubeDepth + 1.2f).point,
            project(-13f, 9f, cubeDepth + 1.2f).point,
        )
        val chipPath = Path().apply {
            moveTo(chipOutline.first().x, chipOutline.first().y)
            chipOutline.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
        drawPath(
            path = chipPath,
            color = Color(0xFFA8ECFF).copy(alpha = 0.58f),
            style = Stroke(width = 0.85f * unit),
        )
        drawLine(
            color = Color(0xFFD9F8FF).copy(alpha = 0.42f),
            start = project(-7f, 0f, cubeDepth + 1.3f).point,
            end = project(7f, 0f, cubeDepth + 1.3f).point,
            strokeWidth = 0.6f * unit,
        )

        // Continue the circuitry over the top and right faces so the cube reads as a
        // layered computational module rather than a flat front-facing graphic.
        fun drawTopCircuitTrace(points: List<Pair<Float, Float>>, alpha: Float = 0.56f) {
            val projected = points.map { (x, z) -> project(x, -cubeSize - 0.45f, z).point }
            projected.zipWithNext().forEach { (start, end) ->
                drawLine(
                    color = Color(0xFFBFEFFF).copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = 0.66f * unit,
                )
            }
            projected.forEach { point ->
                drawCircle(
                    color = Color(0xFFDDF9FF).copy(alpha = alpha),
                    radius = 0.92f * unit,
                    center = point,
                )
            }
        }
        fun drawSideCircuitTrace(points: List<Pair<Float, Float>>, alpha: Float = 0.54f) {
            val projected = points.map { (y, z) -> project(cubeSize + 0.45f, y, z).point }
            projected.zipWithNext().forEach { (start, end) ->
                drawLine(
                    color = Color(0xFF9CEBFF).copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = 0.68f * unit,
                )
            }
            projected.forEach { point ->
                drawCircle(
                    color = Color(0xFFD8F8FF).copy(alpha = alpha),
                    radius = 0.9f * unit,
                    center = point,
                )
            }
        }
        drawTopCircuitTrace(listOf(-34f to -28f, -18f to -28f, -18f to -13f, -4f to -13f))
        drawTopCircuitTrace(listOf(8f to -39f, 8f to -25f, 24f to -25f, 24f to -11f, 38f to -11f), 0.48f)
        drawTopCircuitTrace(listOf(-38f to 11f, -24f to 11f, -24f to 29f, -9f to 29f), 0.46f)
        drawSideCircuitTrace(listOf(-34f to -30f, -19f to -30f, -19f to -13f, -3f to -13f))
        drawSideCircuitTrace(listOf(6f to -39f, 6f to -25f, 22f to -25f, 22f to -9f, 36f to -9f), 0.45f)
        drawSideCircuitTrace(listOf(-38f to 11f, -25f to 11f, -25f to 28f, -8f to 28f), 0.44f)

        // A small multi-layer processor stack sits beneath the front glass surface.
        val processorBack = listOf(
            project(-17f, -13f, cubeDepth + 0.25f).point,
            project(17f, -13f, cubeDepth + 0.25f).point,
            project(17f, 13f, cubeDepth + 0.25f).point,
            project(-17f, 13f, cubeDepth + 0.25f).point,
        )
        val processorFront = listOf(
            project(-12f, -8f, cubeDepth + 0.8f).point,
            project(12f, -8f, cubeDepth + 0.8f).point,
            project(12f, 8f, cubeDepth + 0.8f).point,
            project(-12f, 8f, cubeDepth + 0.8f).point,
        )
        fun closedOutline(points: List<Offset>, stroke: Color, width: Float) {
            val outline = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(path = outline, color = stroke, style = Stroke(width = width))
        }
        closedOutline(processorBack, Color(0xFF9BE9FF).copy(alpha = 0.55f), 0.75f * unit)
        closedOutline(processorFront, Color(0xFFE8FCFF).copy(alpha = 0.82f), 0.85f * unit)
        processorBack.zip(processorFront).forEach { (rear, front) ->
            drawLine(
                color = Color(0xFFB9F2FF).copy(alpha = 0.55f),
                start = rear,
                end = front,
                strokeWidth = 0.7f * unit,
            )
        }
        // Small contact pins on each edge reinforce the circuit-board construction.
        for (pin in -2..2) {
            val offset = pin * 4.2f
            drawLine(
                color = Color(0xFFD9F9FF).copy(alpha = 0.68f),
                start = project(-12f, offset, cubeDepth + 0.9f).point,
                end = project(-17f, offset, cubeDepth + 0.35f).point,
                strokeWidth = 0.8f * unit,
            )
            drawLine(
                color = Color(0xFFD9F9FF).copy(alpha = 0.68f),
                start = project(12f, offset, cubeDepth + 0.9f).point,
                end = project(17f, offset, cubeDepth + 0.35f).point,
                strokeWidth = 0.8f * unit,
            )
        }

        // Specular edge highlights and a soft reflection anchor the cube in the glass volume.
        val topHighlight = cube[0].point
        val frontHighlight = cube[4].point
        drawLine(
            color = Color(0xFFFFFFFF),
            start = topHighlight,
            end = frontHighlight,
            strokeWidth = 2.2f * unit,
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x5572CFFF), Color.Transparent),
            ),
            topLeft = Offset(cx - 73f * unit, cy + 79f * unit),
            size = Size(146f * unit, 18f * unit),
        )
        drawCircle(Color(0x99FFFFFF), 2.0f * unit, Offset(cx - 86f * unit, cy - 55f * unit))
        drawCircle(Color(0x7775DFFF), 1.6f * unit, Offset(cx + 89f * unit, cy + 27f * unit))
        drawCircle(Color(0x66FFFFFF), 1.3f * unit, Offset(cx + 69f * unit, cy - 82f * unit))
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.ROOT, "%.1f KB", kb)
    return String.format(java.util.Locale.ROOT, "%.1f MB", kb / 1024.0)
}


private fun formatSessionExpiry(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "Not available"
    return try {
        DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM,
            DateFormat.SHORT,
        ).format(Date(epochSeconds * 1000L))
    } catch (_: Exception) {
        "Not available"
    }
}


private const val MAX_OWNER_PDF_BYTES = 20 * 1024 * 1024

private fun readOwnerPdfBounded(context: android.content.Context, uri: android.net.Uri): ByteArray? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val output = ZeroingByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            try {
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_OWNER_PDF_BYTES) return null
                    output.write(buffer, 0, count)
                }

                val bytes = output.toByteArray()
                val headerLimit = minOf(1024, bytes.size - 5)
                val isPdf = headerLimit >= 0 && (0..headerLimit).any { index ->
                    bytes[index] == 0x25.toByte() &&
                        bytes[index + 1] == 0x50.toByte() &&
                        bytes[index + 2] == 0x44.toByte() &&
                        bytes[index + 3] == 0x46.toByte() &&
                        bytes[index + 4] == 0x2D.toByte()
                }
                if (!isPdf) {
                    bytes.fill(0)
                    null
                } else {
                    bytes
                }
            } finally {
                buffer.fill(0)
                output.wipe()
            }
        }
    } catch (_: Exception) {
        null
    }
}

private class ZeroingByteArrayOutputStream : ByteArrayOutputStream() {
    fun wipe() {
        buf.fill(0)
        reset()
    }
}


private fun formatServerTimestamp(value: String?): String {
    val raw = value?.trim().orEmpty()
    if (raw.isBlank()) return "Not reported"

    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX",
    )
    val parsed = patterns.firstNotNullOfOrNull { pattern ->
        try {
            SimpleDateFormat(pattern, java.util.Locale.US).apply {
                isLenient = false
            }.parse(raw)
        } catch (_: Exception) {
            null
        }
    }
    return parsed?.let {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(it)
    } ?: raw
}
