package com.example.foliovault.presentation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.OwnerDocumentItemDto
import com.example.data.FolderDocumentDto
import com.example.security.PersistedDeviceBinding
import com.example.ui.profile.LocalOwnerAvatarStore
import com.example.ui.viewmodel.BoundGrantState
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerPdfUploadSource
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import com.example.foliovault.design.FolioAtmosphere
import com.example.foliovault.design.FolioContentSurface
import com.example.foliovault.design.FolioGlassSurface
import com.example.foliovault.design.FolioPalette
import com.example.foliovault.design.rememberFolioMotionEnabled
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.foliovault.design.FolioNatureScene
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

private enum class FolioRole { OWNER, RECIPIENT }
private enum class OwnerArea { OVERVIEW, DOCUMENTS, UPLOAD, ACTIVITY, MESSAGES, SECURITY, PROFILE }
private enum class RecipientArea { LIBRARY, ACTIVITY, MESSAGES }

@Composable
internal fun rememberSeparatingFold(): FoldingFeature? {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val feature by produceState<FoldingFeature?>(initialValue = null, key1 = activity) {
        if (activity != null) {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { layout ->
                value = layout.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull { it.isSeparating }
            }
        } else {
            value = null
        }
    }
    return feature
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun AdaptiveSplitPane(
    foldingFeature: FoldingFeature?,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit,
) {
    var containerOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
            containerOriginInWindow = coordinates.positionInWindow()
        },
    ) {
        val density = LocalDensity.current
        val fold = foldingFeature
        val leftWidth = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL }
            ?.let { with(density) { (it.bounds.left - containerOriginInWindow.x).toDp() } }
            ?.coerceIn(0.dp, maxWidth) ?: 0.dp
        val rightStart = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL }
            ?.let { with(density) { (it.bounds.right - containerOriginInWindow.x).toDp() } }
            ?.coerceIn(leftWidth, maxWidth) ?: 0.dp
        val rightWidth = (maxWidth - rightStart).coerceAtLeast(0.dp)
        val topHeight = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
            ?.let { with(density) { (it.bounds.top - containerOriginInWindow.y).toDp() } }
            ?.coerceIn(0.dp, maxHeight) ?: 0.dp
        val bottomStart = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
            ?.let { with(density) { (it.bounds.bottom - containerOriginInWindow.y).toDp() } }
            ?.coerceIn(topHeight, maxHeight) ?: 0.dp
        val bottomHeight = (maxHeight - bottomStart).coerceAtLeast(0.dp)
        when {
            fold?.orientation == FoldingFeature.Orientation.VERTICAL && leftWidth >= 200.dp && rightWidth >= 220.dp -> {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(leftWidth).fillMaxSize()) { leftContent() }
                    Spacer(Modifier.width((rightStart - leftWidth).coerceAtLeast(0.dp)))
                    Box(Modifier.width(rightWidth).fillMaxSize()) { rightContent() }
                }
            }
            fold?.orientation == FoldingFeature.Orientation.HORIZONTAL && topHeight >= 180.dp && bottomHeight >= 200.dp -> {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().height(topHeight)) { leftContent() }
                    Spacer(Modifier.height((bottomStart - topHeight).coerceAtLeast(0.dp)))
                    Box(Modifier.fillMaxWidth().height(bottomHeight)) { rightContent() }
                }
            }
            fold == null -> {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(0.44f).fillMaxSize()) { leftContent() }
                    Box(Modifier.weight(0.56f).fillMaxSize()) { rightContent() }
                }
            }
            else -> {
                Box(Modifier.fillMaxSize()) {
                    rightContent()
                }
            }
        }
    }
}

@Composable
fun FolioVaultRoot(
    ownerState: OwnerUiState,
    recipientState: RecipientUiState,
    ownerViewModel: OwnerViewModel,
    recipientViewModel: RecipientViewModel,
    renderHeavyVisuals: Boolean,
    allowRoleSelectionForTests: Boolean = false,
) {
    var role by rememberSaveable { mutableStateOf<FolioRole?>(null) }
    val motionEnabled = renderHeavyVisuals && rememberFolioMotionEnabled()
    val ownerWorkspaceVisible = role == FolioRole.OWNER && ownerState.isAuthenticated && !ownerState.isCheckingSession
    val recipientWorkspaceVisible = role == FolioRole.RECIPIENT &&
        recipientState.screenState is RecipientScreenState.BoundVault

    BackHandler(
        enabled = role != null && !recipientState.viewer.isOpen &&
            !ownerWorkspaceVisible && !recipientWorkspaceVisible,
    ) {
        when (role) {
            FolioRole.OWNER -> {
                ownerViewModel.updatePassphrase("")
                ownerViewModel.setSensitiveCredentialInputPresent(false)
            }
            FolioRole.RECIPIENT -> recipientViewModel.updateActivationCode("")
            null -> Unit
        }
        role = null
    }

    if (recipientState.viewer.isOpen) {
        FolioProtectedReaderSurface(
            state = recipientState,
            motionEnabled = motionEnabled,
            onClose = recipientViewModel::closeProtectedViewer,
            onRequestPage = recipientViewModel::requestViewerPage,
            onVisiblePage = recipientViewModel::markViewerPageVisible,
            onRetryPage = { pageNumber ->
                if (pageNumber == recipientState.viewer.currentPage) recipientViewModel.retryCurrentPage()
                else recipientViewModel.retryViewerPage(pageNumber)
            },
        )
        return
    }

    CompositionLocalProvider(LocalFolioVault3DEnabled provides renderHeavyVisuals) {
        when (role) {
        null -> VaultWelcome(
            ownerState = ownerState,
            motionEnabled = motionEnabled,
            allowRoleSelectionForTests = allowRoleSelectionForTests,
            onServerUrlChange = {
                ownerViewModel.updateServerUrl(it)
                recipientViewModel.updateServerUrl(it)
            },
            onCheckServer = ownerViewModel::checkServiceHealth,
            onChooseRole = { selected ->
                if (allowRoleSelectionForTests) {
                    role = selected
                } else {
                    ownerViewModel.persistConnectionServerUrl { error ->
                        if (error == null) role = selected
                    }
                }
            },
        )
        FolioRole.OWNER -> {
            if (ownerState.isCheckingSession) LoadingSurface("Restoring Owner session")
            else if (ownerState.isAuthenticated) OwnerWorkspace(ownerState, ownerViewModel, motionEnabled) { role = null }
            else OwnerSignIn(
                ownerState,
                onPassphraseChange = { value ->
                    ownerViewModel.updatePassphrase(value)
                    ownerViewModel.setSensitiveCredentialInputPresent(value.isNotBlank())
                },
                onSignIn = ownerViewModel::signIn,
                onExit = {
                    ownerViewModel.updatePassphrase("")
                    ownerViewModel.setSensitiveCredentialInputPresent(false)
                    role = null
                },
            )
        }
        FolioRole.RECIPIENT -> when (val screen = recipientState.screenState) {
            RecipientScreenState.Bootstrapping -> LoadingSurface("Checking encrypted Recipient grants")
            is RecipientScreenState.BootstrapFailed -> MessageSurface("Local vault unavailable", screen.reason, "Retry", recipientViewModel::initialize) { role = null }
            RecipientScreenState.NeedsActivation -> RecipientActivation(
                recipientState,
                recipientViewModel::updateServerUrl,
                recipientViewModel::updateActivationCode,
                recipientViewModel::activateDevice,
            ) {
                recipientViewModel.updateActivationCode("")
                role = null
            }
            is RecipientScreenState.BoundVault -> {
                if (recipientState.activationRevealPending) {
                    RecipientAuthorizationReveal(
                        state = recipientState,
                        motionEnabled = motionEnabled,
                        onComplete = recipientViewModel::completeActivationReveal,
                    )
                } else {
                    RecipientWorkspace(
                        state = recipientState,
                        grants = screen.grants,
                        viewModel = recipientViewModel,
                        motionEnabled = motionEnabled,
                    ) { role = null }
                }
            }
            is RecipientScreenState.Disabled -> MessageSurface("Access disabled", screen.reason, "Return", { role = null }) { role = null }
            is RecipientScreenState.Revoked -> MessageSurface("Access revoked", screen.reason, "Return", { role = null }) { role = null }
        }
        }
    }
}

@Composable
private fun VaultWelcome(
    ownerState: OwnerUiState,
    motionEnabled: Boolean,
    allowRoleSelectionForTests: Boolean,
    onServerUrlChange: (String) -> Unit,
    onCheckServer: () -> Unit,
    onChooseRole: (FolioRole) -> Unit,
) {
    val animatedCameraProgress by animateFloatAsState(
        targetValue = if (ownerState.serviceHealth != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (motionEnabled) 2_600 else 0),
        label = "vault-camera-approach",
    )
    val vaultCameraProgress = animatedCameraProgress
    FolioAtmosphere(scene = FolioNatureScene.WELCOME, photoAlpha = 0.68f) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp)
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            verticalArrangement = Arrangement.Center,
        ) {
            FolioVault3DPortal(
                approachProgress = vaultCameraProgress,
                dialProgress = 0f,
                doorProgress = 0f,
            )
            Text("FOLIOVAULT", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Text("A quieter place for\nimportant documents.", style = MaterialTheme.typography.headlineLarge, color = FolioPalette.Ink, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Text("Private access. Clear ownership. Protected reading.", style = MaterialTheme.typography.bodyLarge, color = FolioPalette.SecondaryInk)
            Spacer(Modifier.height(30.dp))
            FolioGlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Connect your vault", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = ownerState.serverUrl,
                        onValueChange = onServerUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Vault server URL") },
                        singleLine = true,
                    )
                    Button(onClick = onCheckServer, modifier = Modifier.fillMaxWidth(), enabled = !ownerState.isHealthBusy) {
                        if (ownerState.isHealthBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Check connection")
                    }
                    ownerState.healthError?.let { Text(it, color = FolioPalette.Danger, style = MaterialTheme.typography.bodySmall) }
                    val cameraReady = allowRoleSelectionForTests ||
                        (ownerState.serviceHealth != null && vaultCameraProgress >= 0.98f)
                    if (cameraReady) {
                        val health = ownerState.serviceHealth
                        if (health != null) {
                            Text("Vault link established · " + health.status, color = FolioPalette.Success)
                            Text("Storage · " + health.storageBackend, color = FolioPalette.SecondaryInk, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { onChooseRole(FolioRole.OWNER) }, modifier = Modifier.weight(1f)) { Text("Owner space") }
                            Button(onClick = { onChooseRole(FolioRole.RECIPIENT) }, modifier = Modifier.weight(1f)) { Text("Recipient access") }
                        }
                    } else if (ownerState.serviceHealth != null) {
                        Text("Vault connection verified · opening the vault…", color = FolioPalette.Success)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("Light Glass · Natural Atmosphere", style = MaterialTheme.typography.labelMedium, color = FolioPalette.MutedInk)
            Text("Photography: Sergey Pesterev · Unsplash", style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
        }
    }
}

@Composable
private fun OwnerSignIn(state: OwnerUiState, onPassphraseChange: (String) -> Unit, onSignIn: () -> Unit, onExit: () -> Unit) {
    FolioAtmosphere(scene = FolioNatureScene.AUTHENTICATION, photoAlpha = 0.46f) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ), verticalArrangement = Arrangement.Center) {
            IconButton(onClick = onExit) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Back") }
            FolioVault3DPortal(approachProgress = 1f, dialProgress = 0f, doorProgress = 0f)
            Text("Owner access", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("Sign in with the Owner passphrase configured for this vault.", color = FolioPalette.SecondaryInk)
            Spacer(Modifier.height(22.dp))
            FolioGlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = state.passphraseInput,
                        onValueChange = onPassphraseChange,
                        modifier = Modifier.fillMaxWidth().testTag("folio_owner_passphrase_input"),
                        label = { Text("Owner passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    state.errorBanner?.let { LiveStatusText(it, FolioPalette.Danger) }
                    state.statusBanner?.let { LiveStatusText(it, FolioPalette.Success) }
                    Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth(), enabled = !state.isBusy && state.passphraseInput.length >= 8) {
                        if (state.isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Unlock Owner workspace")
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerAuthorizationReveal(
    documentCount: Int,
    motionEnabled: Boolean,
    onComplete: () -> Unit,
) {
    val rotation = remember { Animatable(0f) }
    var didComplete by remember { mutableStateOf(false) }
    val completeReveal = {
        if (!didComplete) {
            didComplete = true
            onComplete()
        }
    }
    LaunchedEffect(motionEnabled) {
        if (motionEnabled) delay(720L) else delay(420L)
        if (motionEnabled) rotation.animateTo(360f, animationSpec = tween(2_400))
        else rotation.snapTo(360f)
        if (motionEnabled) delay(250L) else delay(80L)
        completeReveal()
    }
    val progress = (rotation.value / 360f).coerceIn(0f, 1f)
    FolioAtmosphere(scene = FolioNatureScene.WELCOME, photoAlpha = 0.68f) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("OWNER ACCESS VERIFIED", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            DefaultOwnerPortrait()
            Text("Your vault is ready", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = FolioPalette.Ink)
            Text(
                if (documentCount > 0) "$documentCount protected documents are ready."
                else "Your vault is ready. Add your first protected PDF when you are ready.",
                color = FolioPalette.SecondaryInk,
            )
            FolioVault3DPortal(
                approachProgress = 1f,
                dialProgress = (progress / 0.58f).coerceIn(0f, 1f),
                doorProgress = ((progress - 0.58f) / 0.42f).coerceIn(0f, 1f),
            )
            Text("OWNER IDENTITY VERIFIED", style = MaterialTheme.typography.labelSmall, color = FolioPalette.CoreBlue, fontWeight = FontWeight.SemiBold)
            Text("Your protected document index is ready.", color = FolioPalette.SecondaryInk)
            Box(Modifier.width(176.dp).height(1.dp).background(FolioPalette.Outline))
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = completeReveal) { Text("Enter vault") }
        }
    }
}

@Composable
private fun OwnerWorkspace(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    motionEnabled: Boolean,
    onExit: () -> Unit,
) {
    var area by rememberSaveable { mutableStateOf(OwnerArea.OVERVIEW) }
    var selectedDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var ownerRevealComplete by rememberSaveable { mutableStateOf(false) }
    val separatingFold = rememberSeparatingFold()
    BackHandler(enabled = true) {
        when {
            selectedDocumentId != null -> selectedDocumentId = null
            area != OwnerArea.OVERVIEW -> {
                if (area == OwnerArea.MESSAGES) viewModel.clearSelectedChat()
                if (area == OwnerArea.SECURITY) viewModel.clearCredentialRotationInputs()
                area = OwnerArea.OVERVIEW
            }
            else -> onExit()
        }
    }
    LaunchedEffect(viewModel) { viewModel.refreshDocuments() }
    if (!ownerRevealComplete) {
        when {
            state.isLoadingDocuments || !state.hasLoadedDocuments && state.documentsLoadError == null ->
                LoadingSurface("Preparing your protected document index…")
            state.documentsLoadError != null -> {
                FolioAtmosphere(scene = null) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text("Your vault could not be prepared", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        LiveStatusText(state.documentsLoadError, FolioPalette.Danger)
                        Button(onClick = viewModel::refreshDocuments, modifier = Modifier.fillMaxWidth()) { Text("Retry document loading") }
                        TextButton(onClick = onExit) { Text("Back") }
                    }
                }
            }
            else -> OwnerAuthorizationReveal(
                documentCount = state.documents.size,
                motionEnabled = motionEnabled,
                onComplete = { ownerRevealComplete = true },
            )
        }
        return
    }
    FolioAtmosphere(
        scene = if (area == OwnerArea.OVERVIEW || area == OwnerArea.DOCUMENTS) FolioNatureScene.WORKSPACE else null,
        photoAlpha = 0.68f,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expanded = maxHeight >= 520.dp && (maxWidth >= 840.dp || separatingFold != null && maxWidth >= 600.dp)
            val showRail = maxWidth >= 600.dp && maxHeight >= 520.dp && separatingFold == null
            val railWidth = if (maxWidth >= 840.dp) 188.dp else 132.dp
            val selectArea: (OwnerArea) -> Unit = { item ->
                if (area == OwnerArea.MESSAGES && item != OwnerArea.MESSAGES) viewModel.clearSelectedChat()
                if (area == OwnerArea.SECURITY && item != OwnerArea.SECURITY) viewModel.clearCredentialRotationInputs()
                area = item
                when (item) {
                    OwnerArea.DOCUMENTS -> viewModel.refreshDocuments()
                    OwnerArea.ACTIVITY -> viewModel.refreshActivity()
                    OwnerArea.MESSAGES -> viewModel.refreshChatInbox()
                    else -> Unit
                }
            }
            Row(Modifier.fillMaxSize()) {
                if (showRail) {
                    FolioGlassSurface(Modifier.width(railWidth).fillMaxHeight().padding(14.dp)) {
                        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("OWNER", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
                            OwnerArea.entries.forEach { item ->
                                FilterChip(
                                    selected = area == item,
                                    onClick = { selectArea(item) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) },
                                )
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxSize()) {
                    WorkspaceHeader("Owner workspace") {
                        viewModel.clearCredentialRotationInputs()
                        viewModel.clearSelectedChat()
                        onExit()
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (area) {
                            OwnerArea.OVERVIEW -> OwnerOverview(state, viewModel) { area = OwnerArea.DOCUMENTS }
                            OwnerArea.DOCUMENTS -> {
                                val selectedDocument = state.documents.firstOrNull { it.documentId == selectedDocumentId }
                                if (selectedDocument == null) {
                                    OwnerDocuments(state, viewModel) { selectedDocumentId = it }
                                } else if (expanded) {
                                    AdaptiveSplitPane(
                                        foldingFeature = separatingFold,
                                        leftContent = { OwnerDocuments(state, viewModel) { selectedDocumentId = it } },
                                        rightContent = {
                                            OwnerDocumentDetail(
                                                document = selectedDocument,
                                                state = state,
                                                viewModel = viewModel,
                                                onBack = { selectedDocumentId = null },
                                            )
                                        },
                                    )
                                } else {
                                    OwnerDocumentDetail(
                                        document = selectedDocument,
                                        state = state,
                                        viewModel = viewModel,
                                        onBack = { selectedDocumentId = null },
                                    )
                                }
                            }
                            OwnerArea.UPLOAD -> OwnerUpload(state, viewModel) { area = OwnerArea.DOCUMENTS }
                            OwnerArea.ACTIVITY -> OwnerActivity(state, viewModel)
                            OwnerArea.MESSAGES -> OwnerMessages(state, viewModel)
                            OwnerArea.SECURITY -> OwnerSecurity(state, viewModel)
                            OwnerArea.PROFILE -> OwnerProfile(state)
                        }
                    }
                    if (!showRail) {
                        FolioGlassSurface(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OwnerArea.entries.forEach { item ->
                                    FilterChip(
                                        selected = area == item,
                                        onClick = { selectArea(item) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) },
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

@Composable
private fun OwnerOverview(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onDocuments: () -> Unit,
) {
    val documents = state.documents
    val activeGrants = documents.sumOf { document ->
        if (!document.isEnabled) 0 else document.boundDevices.count {
            !it.isRevoked && !it.isDocumentBanned && !it.isGlobalDeviceBanned
        }
    }
    val totalBytes = documents.sumOf { it.fileSizeBytes.toLong() }
    val foldersAreKnown = state.hasLoadedDocuments && !state.isFoldersBusy && state.foldersLoadError == null
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Your vault, at a glance", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Only information returned by this vault is shown.", color = FolioPalette.SecondaryInk)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Documents", if (state.hasLoadedDocuments) documents.size.toString() else "—", Modifier.weight(1f))
                MetricCard("Active grants", if (state.hasLoadedDocuments) activeGrants.toString() else "—", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Folders", if (foldersAreKnown) state.folders.size.toString() else "—", Modifier.weight(1f))
                MetricCard("Source PDF size", if (state.hasLoadedDocuments) formatBytes(totalBytes) else "—", Modifier.weight(1f))
            }
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Encrypted storage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                state.storageInventory?.let {
                                    formatBytes(it.totalBytes) + " · " + it.totalObjectCount + " objects"
                                } ?: "Not measured",
                                style = MaterialTheme.typography.titleSmall,
                                color = FolioPalette.SecondaryInk,
                            )
                        }
                        TextButton(
                            onClick = viewModel::refreshStorageInventory,
                            enabled = !state.isStorageInventoryBusy,
                        ) { Text("Refresh") }
                    }
                    if (state.isStorageInventoryBusy) {
                        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    state.storageInventoryError?.let {
                        Text(it, color = FolioPalette.Danger, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "Counts encrypted source PDFs and prepared reader pages in managed vault storage.",
                        color = FolioPalette.MutedInk,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    state.storageInventory?.let {
                        Text(
                            "Source objects · " + it.sourceObjectCount + " · " + formatBytes(it.sourceBytes) +
                                "    Prepared pages · " + it.preparedPageObjectCount + " · " + formatBytes(it.preparedPageBytes),
                            color = FolioPalette.SecondaryInk,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Folder inventory", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::refreshFolders, enabled = !state.isFoldersBusy) { Text("Refresh") }
                    }
                    if (state.isFoldersBusy) {
                        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    state.foldersLoadError?.let { Text(it, color = FolioPalette.Danger) }
                    when {
                        state.folders.isEmpty() && state.isFoldersBusy -> LoadingSurface("Loading server folders…")
                        state.folders.isEmpty() && state.foldersLoadError == null -> EmptySurface("No server folders yet.")
                        state.folders.isNotEmpty() -> state.folders.forEachIndexed { index, folder ->
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(folder.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text("${folder.documentCount} PDFs", color = FolioPalette.SecondaryInk, style = MaterialTheme.typography.labelSmall)
                                }
                                if (folder.documents.isEmpty()) {
                                    Text("No PDFs in this folder.", color = FolioPalette.MutedInk, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    folder.documents.forEach { folderDocument ->
                                        OwnerFolderDocumentSummary(
                                            document = folderDocument,
                                            ownerDocument = documents.firstOrNull { it.documentId == folderDocument.documentId },
                                        )
                                    }
                                }
                            }
                            if (index < state.folders.lastIndex) androidx.compose.material3.HorizontalDivider()
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = onDocuments, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Open documents")
            }
        }
    }
}

@Composable
private fun OwnerFolderDocumentSummary(
    document: FolderDocumentDto,
    ownerDocument: OwnerDocumentItemDto?,
) {
    val activeDevices = ownerDocument?.boundDevices.orEmpty().filter {
        !it.isRevoked && !it.isDocumentBanned && !it.isGlobalDeviceBanned
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(document.title, fontWeight = FontWeight.Medium)
        Text("Recipient · " + document.recipientLabel, color = FolioPalette.SecondaryInk, style = MaterialTheme.typography.bodySmall)
        Text(
            if (document.isEnabled) "Access enabled" else "Access disabled",
            color = if (document.isEnabled) FolioPalette.Success else FolioPalette.Warning,
            style = MaterialTheme.typography.bodySmall,
        )
        val deviceSummary = when {
            activeDevices.isNotEmpty() -> "Approved device · " + activeDevices.joinToString { it.deviceLabel }
            document.activeDeviceCount > 0 -> "Active devices · " + document.activeDeviceCount
            else -> "No active approved device"
        }
        Text(deviceSummary, color = FolioPalette.MutedInk, style = MaterialTheme.typography.bodySmall)
    }
}

private data class PdfSourceMetadata(
    val fileName: String,
    val sizeBytes: Long,
)

private const val MAX_OWNER_PDF_BYTES = 20L * 1024L * 1024L

private suspend fun inspectPdfSource(context: Context, uri: Uri): PdfSourceMetadata =
    withContext(Dispatchers.IO) {
        var fileName = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "document.pdf"
        var sizeBytes = -1L
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) sizeBytes = cursor.getLong(sizeIndex)
            }
        }
        if (sizeBytes <= 0L) {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
                if (descriptor.length > 0L) sizeBytes = descriptor.length
            }
        }
        if (sizeBytes <= 0L) {
            val buffer = ByteArray(8 * 1024)
            var measured = 0L
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (count == 0) {
                            if (input.read() < 0) break
                            measured += 1L
                        } else {
                            measured += count.toLong()
                        }
                        if (measured > MAX_OWNER_PDF_BYTES) {
                            throw IllegalArgumentException("PDF exceeds the 20 MiB upload limit: " + fileName)
                        }
                    }
                } ?: throw IllegalStateException("The selected PDF could not be opened: " + fileName)
            } finally {
                buffer.fill(0)
            }
            sizeBytes = measured
        }
        if (sizeBytes <= 0L) throw IllegalArgumentException("The selected PDF is empty or its size could not be verified: " + fileName)
        if (sizeBytes > MAX_OWNER_PDF_BYTES) throw IllegalArgumentException("PDF exceeds the 20 MiB upload limit: " + fileName)
        PdfSourceMetadata(fileName, sizeBytes)
    }

private suspend fun readPdfSource(context: Context, uri: Uri, expectedSize: Long): ByteArray =
    withContext(Dispatchers.IO) {
        val scratch = ByteArray(MAX_OWNER_PDF_BYTES.toInt() + 1)
        var total = 0
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                while (total < scratch.size) {
                    val count = input.read(scratch, total, scratch.size - total)
                    if (count < 0) break
                    if (count == 0) {
                        val single = input.read()
                        if (single < 0) break
                        scratch[total++] = single.toByte()
                    } else {
                        total += count
                    }
                }
            } ?: throw IllegalStateException("The selected PDF could not be opened.")
            if (total == 0) throw IllegalArgumentException("The selected PDF is empty.")
            if (total > MAX_OWNER_PDF_BYTES.toInt()) throw IllegalArgumentException("PDF exceeds the 20 MiB upload limit.")
            if (total.toLong() != expectedSize) {
                throw IllegalStateException("The selected file size changed before upload. Select the PDF again.")
            }
            scratch.copyOf(total)
        } finally {
            scratch.fill(0)
        }
    }

@Composable
private fun OwnerUpload(state: OwnerUiState, viewModel: OwnerViewModel, onUploaded: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var selectedUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var title by rememberSaveable { mutableStateOf("") }
    var recipient by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var folderMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var isPreflighting by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.clearUploadBatchResult()
            selectedUris = uris.distinctBy { it.toString() }.map { it.toString() }
            title = ""
            localError = null
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Upload protected PDFs", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Each PDF becomes a separate protected grant. A batch shares one Recipient and one Folder; each document keeps its own access and activation code.",
                color = FolioPalette.SecondaryInk,
            )
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch("application/pdf") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy && !isPreflighting,
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedUris.isEmpty()) "Choose one or more PDFs" else "${selectedUris.size} PDF(s) selected")
                    }
                    if (selectedUris.size == 1) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Document title") },
                            singleLine = true,
                            enabled = !state.isBusy && !isPreflighting,
                        )
                    } else if (selectedUris.size > 1) {
                        Text(
                            "Each document title will use its selected filename.",
                            color = FolioPalette.SecondaryInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Recipient name") },
                        singleLine = true,
                        enabled = !state.isBusy && !isPreflighting,
                    )
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { folderMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isBusy && !isPreflighting && !state.isFoldersBusy,
                        ) {
                            val selectedFolderName = state.folders.firstOrNull { it.folderId == selectedFolderId }?.name
                            Text("Folder · " + (selectedFolderName ?: "Unfiled"))
                        }
                        DropdownMenu(expanded = folderMenuExpanded, onDismissRequest = { folderMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Unfiled") },
                                onClick = { selectedFolderId = null; folderMenuExpanded = false },
                            )
                            state.folders.forEach { folder ->
                                val compatible = folder.documents.isEmpty() || (
                                    recipient.isNotBlank() && folder.documents.all {
                                        it.recipientLabel.trim().equals(recipient.trim(), ignoreCase = true)
                                    }
                                )
                                DropdownMenuItem(
                                    enabled = compatible,
                                    text = {
                                        Text(
                                            folder.name + " · " + folder.documentCount + " PDFs" +
                                                if (compatible) "" else " · another Recipient",
                                        )
                                    },
                                    onClick = { selectedFolderId = folder.folderId; folderMenuExpanded = false },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Private note (optional)") },
                        minLines = 2,
                        enabled = !state.isBusy && !isPreflighting,
                    )
                    val selectedFolder = state.folders.firstOrNull { it.folderId == selectedFolderId }
                    val selectedFolderCompatible = selectedFolderId == null || selectedFolder?.documents?.all {
                        it.recipientLabel.trim().equals(recipient.trim(), ignoreCase = true)
                    } == true
                    if (selectedUris.size > 1 && selectedFolderId == null) {
                        Text("Choose a Folder before uploading multiple PDFs.", color = FolioPalette.Warning)
                    }
                    if (selectedFolderId != null && !selectedFolderCompatible) {
                        Text(
                            "This folder already contains PDFs for a different Recipient. Choose a matching folder.",
                            color = FolioPalette.Warning,
                        )
                    }
                    localError?.let { LiveStatusText(it, FolioPalette.Danger) }
                    state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
                    Button(
                        onClick = {
                            if (selectedUris.isEmpty() || recipient.isBlank()) {
                                localError = "Choose at least one PDF and enter the intended Recipient name."
                            } else if (selectedUris.size > 1 && selectedFolderId == null) {
                                localError = "Choose a Folder before uploading multiple PDFs."
                            } else {
                                isPreflighting = true
                                localError = null
                                scope.launch {
                                    try {
                                        val uris = selectedUris.map { Uri.parse(it) }
                                        val metadata = uris.map { uri -> inspectPdfSource(context, uri) }
                                        val sources = uris.mapIndexed { index, uri ->
                                            val info = metadata[index]
                                            OwnerPdfUploadSource(
                                                fileName = info.fileName,
                                                title = if (uris.size == 1 && title.isNotBlank()) title.trim()
                                                    else info.fileName.substringBeforeLast('.', info.fileName),
                                                sizeBytes = info.sizeBytes,
                                                readBytes = { readPdfSource(context, uri, info.sizeBytes) },
                                            )
                                        }
                                        val started = viewModel.uploadPdfBatch(
                                            files = sources,
                                            recipientLabel = recipient.trim(),
                                            ownerNote = note.trim(),
                                            folderId = selectedFolderId,
                                        )
                                        if (started) {
                                            selectedUris = emptyList()
                                            title = ""
                                            recipient = ""
                                            note = ""
                                            selectedFolderId = null
                                        } else {
                                            localError = "The upload batch could not be started. Review the error and try again."
                                        }
                                    } catch (error: Exception) {
                                        localError = error.message ?: "The selected PDFs could not be prepared for upload."
                                    } finally {
                                        isPreflighting = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy && !isPreflighting && selectedUris.isNotEmpty() &&
                            recipient.isNotBlank() && selectedFolderCompatible,
                    ) {
                        when {
                            isPreflighting -> {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Checking selected PDFs…")
                            }
                            state.isBusy -> Text("Uploading PDFs…")
                            else -> Text("Upload selected PDFs")
                        }
                    }

                    if (state.uploadTotalFiles > 0) {
                        Text(
                            "Folder upload · ${state.uploadOverallProgressPercent ?: 0}% · ${state.uploadCompletedFiles} of ${state.uploadTotalFiles} PDFs complete",
                            fontWeight = FontWeight.SemiBold,
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { (state.uploadOverallProgressPercent ?: 0).coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        state.uploadCurrentFileName?.let { fileName ->
                            Text("Current PDF · " + fileName, color = FolioPalette.SecondaryInk)
                        }
                        Text(
                            "Current PDF upload · ${state.uploadProgressPercent ?: 0}%",
                            color = FolioPalette.SecondaryInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { (state.uploadProgressPercent ?: 0).coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    state.uploadStage?.let { Text(it, color = FolioPalette.SecondaryInk) }
                    state.uploadFailedFileName?.let { failedName ->
                        Text("Upload stopped at " + failedName + ". Earlier successful PDFs were kept.", color = FolioPalette.Danger)
                        Button(
                            onClick = viewModel::retryFailedUpload,
                            enabled = !state.isBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Retry failed PDF") }
                    }
                    if (!state.isBusy && !isPreflighting && state.statusBanner?.startsWith("Uploaded") == true) {
                        Button(onClick = onUploaded, modifier = Modifier.fillMaxWidth()) { Text("View documents") }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerDocuments(state: OwnerUiState, viewModel: OwnerViewModel, onOpenDetails: (String) -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    var newFolderName by rememberSaveable { mutableStateOf("") }
    var renameFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameFolderName by rememberSaveable { mutableStateOf("") }
    var deleteFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val filteredDocuments = remember(state.documents, query) {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) state.documents else state.documents.filter {
            it.title.lowercase().contains(normalized) ||
                it.recipientLabel.lowercase().contains(normalized) ||
                it.documentId.lowercase().contains(normalized)
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Documents", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text("Each PDF has its own recipient grant.", color = FolioPalette.SecondaryInk)
                }
                TextButton(onClick = viewModel::refreshDocuments) { Text("Refresh") }
            }
        }
        item {
            FolioGlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Vault folders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Server-backed folders. Deleting a folder preserves its PDFs.", color = FolioPalette.SecondaryInk)
                        }
                        if (state.isFoldersBusy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("New folder name") },
                            singleLine = true,
                            enabled = !state.isFoldersBusy,
                        )
                        Button(
                            onClick = { viewModel.createFolder(newFolderName); newFolderName = "" },
                            enabled = newFolderName.isNotBlank() && !state.isFoldersBusy,
                        ) { Text("Create") }
                    }
                    state.foldersLoadError?.let { Text(it, color = FolioPalette.Danger) }
                }
            }
        }
        items(state.folders, key = { it.folderId }) { folder ->
            val folderCanIssueCodes = folder.documents.isNotEmpty() &&
                folder.documents.map { it.recipientLabel.trim().lowercase() }.distinct().size == 1 &&
                folder.documents.all { it.isEnabled && it.activeDeviceCount == 0 }
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(folder.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${folder.documentCount} PDFs · server folder", color = FolioPalette.SecondaryInk)
                        }
                    }
                    if (folder.documents.isEmpty()) {
                        Text("No documents in this folder yet.", color = FolioPalette.MutedInk)
                    } else {
                        folder.documents.forEachIndexed { index, document ->
                            OwnerFolderDocumentSummary(
                                document = document,
                                ownerDocument = state.documents.firstOrNull { it.documentId == document.documentId },
                            )
                            if (index < folder.documents.lastIndex) androidx.compose.material3.HorizontalDivider()
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { renameFolderId = folder.folderId; renameFolderName = folder.name },
                            enabled = !state.isFoldersBusy,
                        ) { Text("Rename") }
                        TextButton(
                            onClick = { deleteFolderId = folder.folderId },
                            enabled = !state.isFoldersBusy,
                        ) { Text("Delete") }
                        Button(
                            onClick = { viewModel.issueFolderActivationCodes(folder.folderId) },
                            enabled = folderCanIssueCodes && !state.isFoldersBusy,
                        ) { Text("Issue codes") }
                    }
                    if (folder.documents.isNotEmpty() && !folderCanIssueCodes) {
                        Text(
                            "Codes require PDFs for one Recipient, all grants enabled, and no active device bindings.",
                            color = FolioPalette.Warning,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        state.latestFolderAssignment?.let { assignment ->
            item {
                FolioGlassSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Folder activation codes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${assignment.folderName} · ${assignment.recipientLabel}", color = FolioPalette.SecondaryInk)
                        Text("Each PDF has its own single-use code. Share each code only with its intended Recipient.", color = FolioPalette.SecondaryInk)
                        assignment.codes.forEach { code ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(code.documentTitle, fontWeight = FontWeight.SemiBold)
                                Text(code.activationCode, style = MaterialTheme.typography.titleLarge, color = FolioPalette.CoreBlue)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Ref · " + code.activationRef, modifier = Modifier.weight(1f), color = FolioPalette.MutedInk)
                                    TextButton(onClick = { clipboardManager.setText(AnnotatedString(code.activationCode)) }) {
                                        Text("Copy code")
                                    }
                                }
                            }
                        }
                        TextButton(onClick = viewModel::dismissFolderAssignment) { Text("Hide codes") }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search title, Recipient or document ID") },
                singleLine = true,
            )
        }
        state.documentsLoadError?.let { item { Text(it, color = FolioPalette.Danger) } }
        if (state.isLoadingDocuments) item { CircularProgressIndicator() }
        if (state.documents.isEmpty() && state.hasLoadedDocuments && !state.isLoadingDocuments) {
            item { EmptySurface("No PDFs have been uploaded to this vault yet.") }
        } else if (state.documents.isNotEmpty() && filteredDocuments.isEmpty()) {
            item { EmptySurface("No documents match this search.") }
        }
        items(filteredDocuments, key = { it.documentId }) { document -> OwnerDocumentCard(document, onOpenDetails) }
        state.latestGeneratedCode?.let { code ->
            item {
                FolioGlassSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("One-time activation code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(code.activationCode, style = MaterialTheme.typography.headlineSmall, color = FolioPalette.CoreBlue)
                        TextButton(onClick = { clipboardManager.setText(AnnotatedString(code.activationCode)) }) { Text("Copy code") }
                        Text("Reference " + code.activationRef, color = FolioPalette.SecondaryInk)
                        Text("Expires " + code.expiresAt, color = FolioPalette.SecondaryInk)
                        TextButton(onClick = viewModel::dismissGeneratedCode) { Text("Hide code") }
                    }
                }
            }
        }
        state.errorBanner?.let { item { Text(it, color = FolioPalette.Danger) } }
        state.statusBanner?.let { item { LiveStatusText(it, FolioPalette.Success) } }
    }
    if (renameFolderId != null) {
        AlertDialog(
            onDismissRequest = { renameFolderId = null },
            title = { Text("Rename folder") },
            text = {
                OutlinedTextField(
                    value = renameFolderName,
                    onValueChange = { renameFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = renameFolderId
                        if (id != null) viewModel.renameFolder(id, renameFolderName)
                        renameFolderId = null
                    },
                    enabled = renameFolderName.isNotBlank() && !state.isFoldersBusy,
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameFolderId = null }) { Text("Cancel") } },
        )
    }
    if (deleteFolderId != null) {
        AlertDialog(
            onDismissRequest = { deleteFolderId = null },
            title = { Text("Delete folder?") },
            text = { Text("The folder will be removed from the server, but every PDF inside it will be preserved in the unfiled library.") },
            confirmButton = {
                TextButton(
                    onClick = { deleteFolderId?.let(viewModel::deleteFolder); deleteFolderId = null },
                    enabled = !state.isFoldersBusy,
                ) { Text("Delete folder") }
            },
            dismissButton = { TextButton(onClick = { deleteFolderId = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun OwnerDocumentCard(document: OwnerDocumentItemDto, onOpenDetails: (String) -> Unit) {
    FolioContentSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(document.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Recipient · " + document.recipientLabel, color = FolioPalette.SecondaryInk)
            Text("Folder · " + (document.folderName ?: "Unfiled"), color = FolioPalette.MutedInk, style = MaterialTheme.typography.bodySmall)
            Text(document.pageCount.toString() + " pages · " + formatBytes(document.fileSizeBytes.toLong()), style = MaterialTheme.typography.bodySmall, color = FolioPalette.MutedInk)
            Text(if (document.isEnabled) "Access enabled" else "Access disabled", color = if (document.isEnabled) FolioPalette.Success else FolioPalette.Warning)
            TextButton(onClick = { onOpenDetails(document.documentId) }) { Text("View grant details") }
        }
    }
}

@Composable
private fun OwnerDocumentDetail(
    document: OwnerDocumentItemDto,
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    var confirmToggle by rememberSaveable(document.documentId) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(document.documentId) { mutableStateOf(false) }
    var folderMenuExpanded by rememberSaveable(document.documentId) { mutableStateOf(false) }
    var chatRequestDeviceId by rememberSaveable(document.documentId) { mutableStateOf<String?>(null) }
    var chatRequestDraft by rememberSaveable(document.documentId) { mutableStateOf("") }
    val generatedCode = state.latestGeneratedCode?.takeIf { it.documentId == document.documentId }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = onBack) { Text("Back to documents") }
            Text(document.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Document and recipient grant", color = FolioPalette.SecondaryInk)
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Document", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    DetailLine("Recipient", document.recipientLabel)
                    DetailLine("Folder", document.folderName ?: "Unfiled")
                    DetailLine("Pages", document.pageCount.toString())
                    DetailLine("Source PDF size", formatBytes(document.fileSizeBytes.toLong()))
                    DetailLine("Created", document.createdAt)
                    DetailLine("Document ID", document.documentId)
                    if (document.ownerNote.isNotBlank()) DetailLine("Private Owner note", document.ownerNote)
                    Text(
                        if (document.isEnabled) "Grant enabled" else "Grant disabled",
                        color = if (document.isEnabled) FolioPalette.Success else FolioPalette.Warning,
                    )
                }
            }
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Latest activation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val activation = document.latestActivation
                    if (activation == null) {
                        Text("No activation code has been issued for this document.", color = FolioPalette.SecondaryInk)
                    } else {
                        DetailLine("Reference", activation.activationRef)
                        DetailLine(
                            "State",
                            when {
                                activation.isInvalidated -> "Invalidated"
                                activation.isConsumed -> "Redeemed"
                                else -> "Unused"
                            },
                        )
                        DetailLine("Expires", activation.expiresAt)
                        activation.consumedAt?.let { DetailLine("Redeemed at", it) }
                    }
                }
            }
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Recipient devices", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (document.boundDevices.isEmpty()) {
                        Text("No device has activated this document yet.", color = FolioPalette.SecondaryInk)
                    } else {
                        document.boundDevices.forEachIndexed { index, device ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(device.deviceLabel, fontWeight = FontWeight.SemiBold)
                                Text(device.keySecurityLevel + " · " + device.keyAlgorithm, color = FolioPalette.SecondaryInk)
                                Text("Fingerprint · " + device.keyFingerprint, style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
                                Text(
                                    when {
                                        device.isRevoked -> "Revoked"
                                        device.isGlobalDeviceBanned -> "Globally banned"
                                        device.isDocumentBanned -> "Grant banned"
                                        else -> "Bound"
                                    },
                                    color = if (device.isRevoked || device.isGlobalDeviceBanned || device.isDocumentBanned) FolioPalette.Warning else FolioPalette.Success,
                                )
                                device.lastSeenAt?.let { Text("Last seen · $it", style = MaterialTheme.typography.bodySmall, color = FolioPalette.MutedInk) }
                                if (!device.isRevoked && !device.isGlobalDeviceBanned && !device.isDocumentBanned && document.isEnabled) {
                                    OutlinedButton(
                                        onClick = {
                                            chatRequestDeviceId = if (chatRequestDeviceId == device.deviceId) null else device.deviceId
                                            chatRequestDraft = ""
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = !state.isChatBusy,
                                    ) { Text(if (chatRequestDeviceId == device.deviceId) "Close chat request" else "Start chat request") }
                                    if (chatRequestDeviceId == device.deviceId) {
                                        OutlinedTextField(
                                            value = chatRequestDraft,
                                            onValueChange = { chatRequestDraft = it },
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("Opening message to Recipient") },
                                            minLines = 2,
                                            enabled = !state.isChatBusy,
                                        )
                                        Button(
                                            onClick = {
                                                viewModel.createChatRequest(device.deviceId, chatRequestDraft.trim())
                                                chatRequestDraft = ""
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = chatRequestDraft.isNotBlank() && !state.isChatBusy,
                                        ) {
                                            Text(if (state.isChatBusy) "Sending request…" else "Send chat request")
                                        }
                                    }
                                }
                            }
                            if (index < document.boundDevices.lastIndex) androidx.compose.material3.HorizontalDivider()
                        }
                    }
                }
            }
        }
        state.chatError?.let { item { Text(it, color = FolioPalette.Danger) } }
        state.chatStatus?.let { item { Text(it, color = FolioPalette.Success) } }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.generateActivationCode(document.documentId) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = document.isEnabled && !state.isBusy,
                ) { Text("Issue new one-time code") }
                OutlinedButton(
                    onClick = { confirmToggle = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isBusy,
                ) { Text(if (document.isEnabled) "Disable this grant" else "Enable this grant") }
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { folderMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isFoldersBusy,
                    ) { Text("Move to folder · " + (document.folderName ?: "Unfiled")) }
                    DropdownMenu(expanded = folderMenuExpanded, onDismissRequest = { folderMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Unfiled") },
                            onClick = { viewModel.moveDocumentToFolder(document.documentId, null); folderMenuExpanded = false },
                        )
                        state.folders.forEach { folder ->
                            val compatible = folder.documents.isEmpty() || folder.documents.all {
                                it.recipientLabel.trim().equals(document.recipientLabel.trim(), ignoreCase = true)
                            }
                            DropdownMenuItem(
                                enabled = compatible,
                                text = { Text(folder.name + if (compatible) "" else " · another Recipient") },
                                onClick = { viewModel.moveDocumentToFolder(document.documentId, folder.folderId); folderMenuExpanded = false },
                            )
                        }
                    }
                }
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isBusy,
                ) { Text("Delete PDF from server", color = FolioPalette.Danger) }
                state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
                state.statusBanner?.let { Text(it, color = FolioPalette.Success) }
            }
        }
        item {
            if (confirmToggle) {
                AlertDialog(
                    onDismissRequest = { confirmToggle = false },
                    title = { Text(if (document.isEnabled) "Disable this grant?" else "Enable this grant?") },
                    text = { Text("This changes the server access policy for " + document.title + " and its assigned Recipient. Confirm only if this is the intended document grant.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                confirmToggle = false
                                viewModel.toggleDocumentEnabled(document.documentId, !document.isEnabled)
                            },
                            enabled = !state.isBusy,
                        ) { Text(if (document.isEnabled) "Disable grant" else "Enable grant") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmToggle = false }) { Text("Cancel") }
                    },
                )
            }
        }
    generatedCode?.let { code ->
            item {
                FolioGlassSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("One-time activation code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(code.activationCode, style = MaterialTheme.typography.headlineSmall, color = FolioPalette.CoreBlue)
                        DetailLine("Reference", code.activationRef)
                        DetailLine("Expires", code.expiresAt)
                        Text("Share this code only with the intended Recipient.", color = FolioPalette.SecondaryInk)
                        TextButton(onClick = { clipboardManager.setText(AnnotatedString(code.activationCode)) }) { Text("Copy code") }
                        TextButton(onClick = viewModel::dismissGeneratedCode) { Text("Hide code") }
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Permanently delete this PDF?") },
            text = {
                Text("The encrypted source PDF and prepared server pages will be deleted. All access for this document will be revoked, and its document-scoped chat and renewal records will be removed. Other PDFs and folders are not affected.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteDocument(document.documentId)
                        onBack()
                    },
                    enabled = !state.isBusy,
                ) { Text("Delete permanently", color = FolioPalette.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun OwnerActivity(state: OwnerUiState, viewModel: OwnerViewModel) {
    var pendingRenewalId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRenewalApprove by rememberSaveable { mutableStateOf(true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Renewals & activity", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::refreshActivity, enabled = !state.isActivityBusy) { Text("Refresh") }
            }
        }
        state.renewalRequestsError?.let { item { Text(it, color = FolioPalette.Danger) } }
        if (state.isActivityBusy && (state.renewalRequests.isNotEmpty() || state.activityNotifications.isNotEmpty())) {
            item {
                androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        if (state.isActivityBusy && state.renewalRequests.isEmpty() && state.activityNotifications.isEmpty()) {
            item { LoadingSurface("Loading renewals and activity…") }
        } else if (!state.isActivityBusy && state.renewalRequests.isEmpty() && state.renewalRequestsError == null) {
            item { EmptySurface("There are no pending renewal requests.") }
        }
        items(state.renewalRequests, key = { it.id }) { renewal ->
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(renewal.documentTitle, fontWeight = FontWeight.SemiBold)
                    Text(renewal.recipientLabel + " · " + renewal.deviceLabel, color = FolioPalette.SecondaryInk)
                    Text("Decision deadline " + renewal.decisionDeadline, style = MaterialTheme.typography.bodySmall)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                pendingRenewalId = renewal.id
                                pendingRenewalApprove = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isActivityBusy,
                        ) { Text("Approve") }
                        OutlinedButton(
                            onClick = {
                                pendingRenewalId = renewal.id
                                pendingRenewalApprove = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isActivityBusy,
                        ) { Text("Deny") }
                    }
                }
            }
        }
        item { Text("Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
        state.activityNotificationsError?.let { item { Text(it, color = FolioPalette.Danger) } }
        if (!state.isActivityBusy && state.activityNotifications.isEmpty() && state.activityNotificationsError == null) {
            item { EmptySurface("No Owner notifications yet.") }
        }
        items(state.activityNotifications, key = { it.id }) { notification ->
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(notification.title, fontWeight = FontWeight.SemiBold)
                    Text(notification.body, color = FolioPalette.SecondaryInk)
                    if (!notification.isRead) TextButton(onClick = { viewModel.markActivityNotificationRead(notification.id) }) { Text("Mark read") }
                }
            }
        }
    }
    val pendingRenewal = state.renewalRequests.firstOrNull { it.id == pendingRenewalId }
    if (pendingRenewal != null) {
        AlertDialog(
            onDismissRequest = { pendingRenewalId = null },
            title = { Text(if (pendingRenewalApprove) "Approve access renewal?" else "Deny access renewal?") },
            text = {
                Text(
                    (if (pendingRenewalApprove) "This grants a new approved access window for " else "This declines the requested access renewal for ") +
                        pendingRenewal.documentTitle + " assigned to " + pendingRenewal.recipientLabel +
                        ". Confirm that this is the intended Recipient and document.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val requestId = pendingRenewal.id
                        pendingRenewalId = null
                        viewModel.decideRenewal(requestId, pendingRenewalApprove)
                    },
                    enabled = !state.isActivityBusy,
                ) { Text(if (pendingRenewalApprove) "Approve renewal" else "Deny renewal") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRenewalId = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun OwnerMessages(state: OwnerUiState, viewModel: OwnerViewModel) {
    val timeline = state.selectedChatTimeline
    val chatAccepted = timeline?.requestStatus?.equals("accepted", ignoreCase = true) == true
    val chatWritable = chatAccepted && timeline?.isClosed == false &&
        timeline?.blockedByOwner == false && timeline?.blockedByRecipient == false
    var pendingConversationAction by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingReportId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingReportDecision by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.refreshChatReports() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Messages", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::refreshChatInbox, enabled = !state.isChatBusy) { Text("Refresh inbox") }
            }
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Moderation review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.refreshChatReports() }, enabled = !state.isChatReportsBusy) { Text("Refresh queue") }
                }
            }
        }
        state.chatReportsError?.let { item { Text(it, color = FolioPalette.Danger) } }
        if (state.isChatReportsBusy && state.chatReports.isEmpty()) item { LoadingSurface("Loading moderation reports…") }
        else if (state.chatReports.isEmpty() && state.chatReportsError == null) item { EmptySurface("No open chat reports.") }
        items(state.chatReports, key = { "report-" + it.id }) { report ->
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(report.documentTitle + " · " + report.recipientLabel, fontWeight = FontWeight.SemiBold)
                    Text("Category · " + report.category, color = FolioPalette.SecondaryInk)
                    report.messageBody?.let { Text("Reported message: " + it) }
                    if (report.details.isNotBlank()) Text("Report details: " + report.details, color = FolioPalette.SecondaryInk)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { pendingReportId = report.id; pendingReportDecision = "dismiss" }, enabled = !state.isChatReportsBusy) { Text("Dismiss") }
                        TextButton(onClick = { pendingReportId = report.id; pendingReportDecision = "hide_message" }, enabled = report.messageId != null && !state.isChatReportsBusy) { Text("Hide message") }
                        TextButton(onClick = { pendingReportId = report.id; pendingReportDecision = "block_conversation" }, enabled = !state.isChatReportsBusy) { Text("Block chat") }
                    }
                }
            }
        }
        state.chatError?.let { item { Text(it, color = FolioPalette.Danger) } }
        state.chatStatus?.let { item { LiveStatusText(it, FolioPalette.Success) } }
        if (state.isChatBusy && state.chatConversations.isEmpty()) {
            item { LoadingSurface("Loading conversations…") }
        } else if (state.isChatBusy) {
            item { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth()) }
        } else if (!state.isChatBusy && state.chatConversations.isEmpty() && state.chatError == null) {
            item { EmptySurface("No conversations or chat requests yet.") }
        }
        items(state.chatConversations, key = { "conversation-" + it.id }) { conversation ->
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(conversation.documentTitle, fontWeight = FontWeight.SemiBold)
                    Text(conversation.recipientLabel, color = FolioPalette.SecondaryInk)
                    Text("Status · " + conversation.status, style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
                    if (conversation.isClosed) Text("Closed by " + (conversation.closedByRole ?: "a participant"))
                    if (conversation.blockedByOwner || conversation.blockedByRecipient) Text("Messaging blocked · " + if (conversation.blockedByOwner) "Owner policy" else "Recipient choice", color = FolioPalette.Danger)
                    if (conversation.unreadCount > 0) Text(conversation.unreadCount.toString() + " unread message(s)", style = MaterialTheme.typography.labelSmall, color = FolioPalette.CoreBlue)
                    Text(conversation.lastMessage?.body ?: "No message preview", maxLines = 2, color = FolioPalette.SecondaryInk)
                    TextButton(onClick = { viewModel.openChatConversation(conversation.id) }) { Text("Open conversation") }
                }
            }
        }
        if (state.isChatBusy && state.selectedChatConversationId != null && timeline == null) {
            item { LoadingSurface("Loading the selected conversation…") }
        }
        if (timeline != null) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Conversation", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::clearSelectedChat) { Text("Back to inbox") }
                }
            }
            item {
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            when {
                                timeline.isClosed -> "Conversation closed"
                                timeline.blockedByOwner -> "Messaging blocked by Owner"
                                timeline.blockedByRecipient -> "Messaging blocked by Recipient"
                                else -> "Conversation open"
                            },
                            color = if (chatWritable) FolioPalette.Success else FolioPalette.SecondaryInk,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pendingConversationAction = if (timeline.isClosed) "reopen" else "close" }, enabled = !state.isChatBusy) {
                                Text(if (timeline.isClosed) "Reopen" else "Close")
                            }
                            OutlinedButton(onClick = { pendingConversationAction = if (timeline.blockedByOwner) "unblock" else "block" }, enabled = !state.isChatBusy) {
                                Text(if (timeline.blockedByOwner) "Unblock Owner policy" else "Block chat")
                            }
                        }
                        if (timeline.blockedByRecipient) Text("The Recipient has blocked this conversation.", color = FolioPalette.Danger)
                    }
                }
            }
            timeline.requestStatus?.let { status ->
                item { Text("Chat request status · " + status, color = FolioPalette.SecondaryInk, style = MaterialTheme.typography.labelMedium) }
            }
            if (timeline.messages.isEmpty() && timeline.requests.isEmpty()) item { EmptySurface("This conversation has no messages yet.") }
            items(timeline.messages, key = { "message-" + it.id }) { message ->
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(message.senderLabel, fontWeight = FontWeight.SemiBold)
                        Text(message.body)
                        Text(message.moderationStatus, style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
                    }
                }
            }
            items(timeline.requests.filter { it.status == "pending" }, key = { "request-" + it.id }) { request ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.decideChatRequest(request.id, true) }, modifier = Modifier.fillMaxWidth()) { Text("Accept") }
                    OutlinedButton(onClick = { viewModel.decideChatRequest(request.id, false) }, modifier = Modifier.fillMaxWidth()) { Text("Reject") }
                }
            }
            item {
                var draft by rememberSaveable { mutableStateOf("") }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!chatWritable) Text("Messages can be sent only after the request is accepted and the conversation is open and unblocked.", color = FolioPalette.SecondaryInk)
                    OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Write a message") }, enabled = chatWritable && !state.isChatBusy)
                    Button(onClick = { viewModel.sendChatMessage(draft); draft = "" }, modifier = Modifier.fillMaxWidth(), enabled = draft.isNotBlank() && chatWritable && !state.isChatBusy) { Text("Send") }
                }
            }
        }
    }

    pendingConversationAction?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingConversationAction = null },
            title = { Text(if (action == "block") "Block this conversation?" else if (action == "unblock") "Unblock this conversation?" else if (action == "close") "Close this conversation?" else "Reopen this conversation?") },
            text = { Text("This changes messaging availability for this document grant. It does not revoke or restore PDF access.") },
            confirmButton = {
                TextButton(onClick = { viewModel.manageChatConversation(action); pendingConversationAction = null }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { pendingConversationAction = null }) { Text("Cancel") } },
        )
    }
    if (pendingReportId != null && pendingReportDecision != null) {
        val decision = pendingReportDecision!!
        AlertDialog(
            onDismissRequest = { pendingReportId = null; pendingReportDecision = null },
            title = { Text("Review report action") },
            text = { Text(when (decision) {
                "dismiss" -> "Dismiss this report without changing the message or conversation."
                "hide_message" -> "Hide the reported message from the other participant. The sender retains their own record."
                else -> "Block messaging for this conversation. This does not revoke document access."
            }) },
            confirmButton = {
                TextButton(onClick = { viewModel.reviewChatReport(pendingReportId!!, decision); pendingReportId = null; pendingReportDecision = null }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { pendingReportId = null; pendingReportDecision = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun OwnerProfile(state: OwnerUiState) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val store = remember(context) { LocalOwnerAvatarStore(context) }
    val scope = rememberCoroutineScope()
    var avatar by remember { mutableStateOf<Bitmap?>(null) }
    var cropSource by remember { mutableStateOf<Bitmap?>(null) }
    var cropScale by rememberSaveable { mutableStateOf(1f) }
    var cropOffsetX by rememberSaveable { mutableStateOf(0f) }
    var cropOffsetY by rememberSaveable { mutableStateOf(0f) }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var isWorking by rememberSaveable { mutableStateOf(false) }
    val cropViewportDp = 168f

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && !isWorking) {
            isWorking = true
            status = "Preparing a private crop preview…"
            scope.launch {
                val decoded = try {
                    withContext(Dispatchers.IO) {
                    val maxBytes = 8 * 1024 * 1024
                    val scratch = ByteArray(maxBytes + 1)
                    try {
                        val total = context.contentResolver.openInputStream(uri)?.use { input ->
                            var countTotal = 0
                            while (countTotal < scratch.size) {
                                val count = input.read(scratch, countTotal, scratch.size - countTotal)
                                if (count < 0) break
                                countTotal += count
                            }
                            countTotal
                        } ?: return@withContext null
                        if (total == 0 || total > maxBytes) return@withContext null
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(scratch, 0, total, bounds)
                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                        var sample = 1
                        while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
                        BitmapFactory.decodeByteArray(
                            scratch,
                            0,
                            total,
                            BitmapFactory.Options().apply {
                                inSampleSize = sample
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                            },
                        )
                    } finally {
                        scratch.fill(0)
                    }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                isWorking = false
                if (decoded != null) {
                    cropSource?.let { if (!it.isRecycled) it.recycle() }
                    cropSource = decoded
                    cropScale = 1f
                    cropOffsetX = 0f
                    cropOffsetY = 0f
                    status = "Drag to reposition the portrait, then save the crop."
                } else {
                    status = "The image could not be opened. Choose a valid image under 8 MiB."
                }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(store) {
        avatar = withContext(Dispatchers.IO) { store.load() }
    }
    androidx.compose.runtime.DisposableEffect(avatar) {
        onDispose { avatar?.let { if (!it.isRecycled) it.recycle() } }
    }
    androidx.compose.runtime.DisposableEffect(cropSource) {
        onDispose { cropSource?.let { if (!it.isRecycled) it.recycle() } }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Owner profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Your optional identity portrait stays on this device. It never changes Owner authorization.", color = FolioPalette.SecondaryInk)
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Vault Owner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Authenticated Owner identity", color = FolioPalette.Success)
                    DetailLine("Vault server", state.serverUrl)
                    DetailLine("Credential version", state.credentialVersion.toString())
                    DetailLine("Session expiry", formatEpochSeconds(state.sessionExpiresAtEpoch))
                    Text(
                        "The portrait is a local visual identity aid only. Access control continues to use the Owner credential and server session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioPalette.SecondaryInk,
                    )
                }
            }
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (cropSource != null && !cropSource!!.isRecycled) {
                        Box(
                            Modifier.size(cropViewportDp.dp)
                                .clip(CircleShape)
                                .background(FolioPalette.Lavender)
                                .pointerInput(cropSource, cropScale) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val maxOffset = cropViewportDp * (cropScale - 1f) / 2f
                                        cropOffsetX = (cropOffsetX + dragAmount.x / density).coerceIn(-maxOffset, maxOffset)
                                        cropOffsetY = (cropOffsetY + dragAmount.y / density).coerceIn(-maxOffset, maxOffset)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                cropSource!!.asImageBitmap(),
                                contentDescription = "Adjustable Owner portrait crop preview",
                                modifier = Modifier.fillMaxSize().graphicsLayer {
                                    scaleX = cropScale
                                    scaleY = cropScale
                                    translationX = cropOffsetX * density
                                    translationY = cropOffsetY * density
                                },
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Text("Drag to reposition")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { cropOffsetX = (cropOffsetX - 12f).coerceAtLeast(-cropViewportDp * (cropScale - 1f) / 2f) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("Left") }
                            OutlinedButton(
                                onClick = { cropOffsetX = (cropOffsetX + 12f).coerceAtMost(cropViewportDp * (cropScale - 1f) / 2f) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("Right") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { cropOffsetY = (cropOffsetY - 12f).coerceAtLeast(-cropViewportDp * (cropScale - 1f) / 2f) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("Up") }
                            OutlinedButton(
                                onClick = { cropOffsetY = (cropOffsetY + 12f).coerceAtMost(cropViewportDp * (cropScale - 1f) / 2f) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("Down") }
                        }
                        Text("Zoom", style = MaterialTheme.typography.labelMedium, color = FolioPalette.SecondaryInk)
                        Slider(
                            value = cropScale,
                            onValueChange = { next ->
                                cropScale = next.coerceIn(1f, 3f)
                                val maxOffset = cropViewportDp * (cropScale - 1f) / 2f
                                cropOffsetX = cropOffsetX.coerceIn(-maxOffset, maxOffset)
                                cropOffsetY = cropOffsetY.coerceIn(-maxOffset, maxOffset)
                            },
                            valueRange = 1f..3f,
                            modifier = Modifier.semantics {
                                contentDescription = "Portrait crop zoom"
                                stateDescription = "${(cropScale * 100f).roundToInt()} percent"
                            },
                        )
                        Button(
                            onClick = {
                                val source = cropSource ?: return@Button
                                val sourceSnapshot = source.copy(Bitmap.Config.ARGB_8888, false) ?: return@Button
                                val selectedScale = cropScale
                                val selectedOffsetX = cropOffsetX
                                val selectedOffsetY = cropOffsetY
                                isWorking = true
                                status = "Saving your local portrait…"
                                scope.launch {
                                    val savedBitmap = try {
                                        withContext(Dispatchers.IO) {
                                            val minDimension = minOf(sourceSnapshot.width, sourceSnapshot.height)
                                            val side = (minDimension / selectedScale).roundToInt().coerceIn(1, minDimension)
                                            val viewportPx = cropViewportDp * density
                                            val centerX = sourceSnapshot.width / 2f - selectedOffsetX * density * side / viewportPx
                                            val centerY = sourceSnapshot.height / 2f - selectedOffsetY * density * side / viewportPx
                                            val left = (centerX - side / 2f).roundToInt().coerceIn(0, sourceSnapshot.width - side)
                                            val top = (centerY - side / 2f).roundToInt().coerceIn(0, sourceSnapshot.height - side)
                                            val cropped = Bitmap.createBitmap(sourceSnapshot, left, top, side, side)
                                            try {
                                                if (store.save(cropped)) cropped.copy(Bitmap.Config.ARGB_8888, false) else null
                                            } finally {
                                                if (cropped !== sourceSnapshot && !cropped.isRecycled) cropped.recycle()
                                                if (!sourceSnapshot.isRecycled) sourceSnapshot.recycle()
                                            }
                                        }
                                    } catch (cancelled: CancellationException) {
                                        if (!sourceSnapshot.isRecycled) sourceSnapshot.recycle()
                                        throw cancelled
                                    } catch (_: Exception) {
                                        if (!sourceSnapshot.isRecycled) sourceSnapshot.recycle()
                                        null
                                    }
                                    isWorking = false
                                    cropSource?.let { if (!it.isRecycled) it.recycle() }
                                    cropSource = null
                                    if (savedBitmap != null) {
                                        avatar?.let { if (!it.isRecycled) it.recycle() }
                                        avatar = savedBitmap
                                        status = "Portrait saved locally. It does not change Owner authorization."
                                    } else {
                                        status = "The portrait could not be saved. Try a different crop."
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isWorking,
                        ) { Text(if (isWorking) "Saving portrait…" else "Save portrait") }
                        TextButton(
                            onClick = {
                                cropSource?.let { if (!it.isRecycled) it.recycle() }
                                cropSource = null
                                status = "Portrait selection cancelled."
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isWorking,
                        ) { Text("Cancel crop") }
                    } else {
                        if (avatar != null && !avatar!!.isRecycled) {
                            Image(
                                avatar!!.asImageBitmap(),
                                contentDescription = "Local Owner portrait",
                                modifier = Modifier.size(112.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            DefaultOwnerPortrait()
                        }
                        Text("Owner identity portrait", fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = { picker.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isWorking,
                        ) { Text(if (isWorking) "Preparing portrait" else "Choose portrait") }
                        OutlinedButton(
                            onClick = {
                                isWorking = true
                                scope.launch {
                                    val removed = withContext(Dispatchers.IO) { store.delete() }
                                    isWorking = false
                                    if (removed) {
                                        avatar?.let { if (!it.isRecycled) it.recycle() }
                                        avatar = null
                                        status = "Local portrait removed."
                                    } else status = "The local portrait could not be removed."
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isWorking,
                        ) { Text("Remove portrait") }
                    }
                    status?.let { Text(it, color = FolioPalette.SecondaryInk) }
                    Text("Private local storage · 8 MiB source limit · adjustable circular crop · compressed portrait cap.", style = MaterialTheme.typography.bodySmall, color = FolioPalette.MutedInk)
                }
            }
        }
    }
}
@Composable
private fun DefaultOwnerPortrait() {
    Box(
        Modifier.size(112.dp)
            .semantics { contentDescription = "Default Owner identity emblem" }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFFE9F4F5), Color(0xFF8FBACB), Color(0xFF315D7A)),
                ),
            )
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(Color.White, Color(0xFFE4C27C), Color.White)),
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(82.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF2A526D), Color(0xFF6FA8BC), Color(0xFF243E59))),
                )
                .border(1.dp, Color.White.copy(alpha = 0.86f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            DefaultPortraitSilhouette()
        }
    }
}

@Composable
private fun DefaultPortraitSilhouette() {
    androidx.compose.foundation.Canvas(Modifier.size(68.dp)) {
        val centerX = size.width / 2f
        val headCenter = androidx.compose.ui.geometry.Offset(centerX, size.height * 0.37f)
        drawCircle(
            color = Color(0xFFF1F5F6),
            radius = size.minDimension * 0.145f,
            center = headCenter,
        )
        val shoulders = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.94f)
            cubicTo(
                size.width * 0.18f, size.height * 0.65f,
                size.width * 0.82f, size.height * 0.65f,
                size.width * 0.84f, size.height * 0.94f,
            )
            close()
        }
        drawPath(
            shoulders,
            brush = Brush.linearGradient(listOf(Color(0xFFF1F5F6), Color(0xFFB7D6E0))),
        )
        val crown = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.31f, size.height * 0.14f)
            lineTo(size.width * 0.25f, size.height * 0.02f)
            lineTo(size.width * 0.43f, size.height * 0.10f)
            lineTo(size.width * 0.50f, size.height * 0.00f)
            lineTo(size.width * 0.57f, size.height * 0.10f)
            lineTo(size.width * 0.75f, size.height * 0.02f)
            lineTo(size.width * 0.69f, size.height * 0.14f)
            close()
        }
        drawPath(
            crown,
            brush = Brush.linearGradient(listOf(Color(0xFFF4D99A), Color(0xFFB88C4D))),
        )
        drawLine(
            color = Color(0xFFFFE9B8),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.28f, size.height * 0.16f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.72f, size.height * 0.16f),
            strokeWidth = 2.dp.toPx(),
        )
    }
}

@Composable
private fun OwnerSecurity(state: OwnerUiState, viewModel: OwnerViewModel) {
    var pendingDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAction by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmRevokeAllSessions by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    val allDevices = state.documents.flatMap { document -> document.boundDevices.map { document to it } }
    val pendingDevice = allDevices.firstOrNull {
        it.second.deviceId == pendingDeviceId && it.first.documentId == pendingDocumentId
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Devices & security", style = MaterialTheme.typography.headlineSmall) }
        if (allDevices.isEmpty()) {
            item {
                EmptySurface("No recipient device grants have been registered yet.")
            }
        }
        items(allDevices, key = { it.first.documentId + ":" + it.second.deviceId }) { pair ->
            val document = pair.first
            val device = pair.second
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(device.deviceLabel, fontWeight = FontWeight.SemiBold)
                    Text(document.title + " · " + device.keySecurityLevel, color = FolioPalette.SecondaryInk)
                    Text(device.keyFingerprint, style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pendingDeviceId = device.deviceId
                                pendingDocumentId = document.documentId
                                pendingAction = "revoke"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !device.isRevoked && !state.isBusy,
                        ) { Text("Revoke") }
                        OutlinedButton(
                            onClick = {
                                pendingDeviceId = device.deviceId
                                pendingDocumentId = document.documentId
                                pendingAction = "grant"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isBusy,
                        ) { Text(if (device.isDocumentBanned) "Unban grant" else "Ban grant") }
                        OutlinedButton(
                            onClick = {
                                pendingDeviceId = device.deviceId
                                pendingDocumentId = document.documentId
                                pendingAction = "global"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isBusy,
                        ) { Text(if (device.isGlobalDeviceBanned) "Unban device" else "Ban device") }
                        OutlinedButton(
                            onClick = {
                                pendingDeviceId = device.deviceId
                                pendingDocumentId = document.documentId
                                pendingAction = "chat"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isChatBusy,
                        ) { Text("Reset messaging policy") }
                    }
                }
            }
        }
        state.chatError?.let { item { Text(it, color = FolioPalette.Danger) } }
        state.chatStatus?.let { item { Text(it, color = FolioPalette.Success) } }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Owner credential", fontWeight = FontWeight.SemiBold)
                    Text("Credential version " + state.credentialVersion, color = FolioPalette.SecondaryInk)
                    OutlinedTextField(
                        value = state.rotationCurrentPassphraseInput,
                        onValueChange = viewModel::updateRotationCurrentPassphrase,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Current passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = state.rotationNewPassphraseInput,
                        onValueChange = viewModel::updateRotationNewPassphrase,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("New passphrase (14+ characters)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                    )
                    Button(
                        onClick = viewModel::rotateCredential,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy && state.rotationCurrentPassphraseInput.isNotBlank() && state.rotationNewPassphraseInput.length >= 14,
                    ) { Text("Rotate Owner credential") }
                    TextButton(onClick = { confirmRevokeAllSessions = true }, enabled = !state.isBusy) { Text("Revoke all sessions") }
                    OutlinedButton(
                        onClick = { confirmSignOut = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy,
                    ) { Text("Sign out on this device") }
                    state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
                    state.statusBanner?.let { Text(it, color = FolioPalette.Success) }
                }
            }
        }
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out of this Owner device?") },
            text = {
                Text("This clears the Owner session on this device and asks the vault server to end the remote session. Other Owner sessions remain active.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSignOut = false
                        viewModel.signOut()
                    },
                    enabled = !state.isBusy,
                ) { Text("Sign out") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") }
            },
        )
    }
    if (confirmRevokeAllSessions) {
        AlertDialog(
            onDismissRequest = { confirmRevokeAllSessions = false },
            title = { Text("Revoke all Owner sessions?") },
            text = { Text("This signs out every active Owner session, including this device. You will need to authenticate again.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRevokeAllSessions = false
                        viewModel.revokeAllSessions()
                    },
                    enabled = !state.isBusy,
                ) { Text("Revoke sessions") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevokeAllSessions = false }) { Text("Cancel") }
            },
        )
    }
    if (pendingDevice != null && pendingAction != null) {
        val document = pendingDevice.first
        val device = pendingDevice.second
        val dialogTitle = when (pendingAction) {
            "revoke" -> "Revoke this device grant?"
            "grant" -> if (device.isDocumentBanned) "Remove document grant ban?" else "Ban this document grant?"
            "chat" -> "Reset messaging policy for this device key?"
            else -> if (device.isGlobalDeviceBanned) "Remove global device ban?" else "Ban this device key?"
        }
        val dialogMessage = when (pendingAction) {
            "revoke" -> "This revokes access to " + document.title + " on " + device.deviceLabel + ". A fresh Owner-issued grant will be required."
            "grant" -> "This changes the document-specific ban for " + document.title + ". It does not change other document grants."
            "chat" -> "This clears the server-managed messaging-policy records associated with this device key. It does not restore revoked document access or change document grants."
            else -> if (device.isGlobalDeviceBanned) {
                "Removing the global policy ban does not restore revoked credentials. A fresh Owner-issued code and new device-key registration are required."
            } else {
                "This affects every document associated with this device key. Existing bindings will be revoked; removing the ban later will not restore old credentials."
            }
        }
        AlertDialog(
            onDismissRequest = {
                pendingDeviceId = null
                pendingDocumentId = null
                pendingAction = null
            },
            title = { Text(dialogTitle) },
            text = { Text(dialogMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (pendingAction) {
                            "revoke" -> viewModel.revokeDevice(device.deviceId)
                            "grant" -> viewModel.setDocumentGrantBanned(device.deviceId, !device.isDocumentBanned)
                            "global" -> viewModel.setGlobalDeviceBanned(device.deviceId, !device.isGlobalDeviceBanned)
                            "chat" -> viewModel.resetDeviceChatPolicy(device.deviceId)
                            else -> Unit
                        }
                        pendingDeviceId = null
                        pendingDocumentId = null
                        pendingAction = null
                    },
                    enabled = !state.isBusy && (pendingAction != "chat" || !state.isChatBusy),
                ) {
                    Text(
                        when (pendingAction) {
                            "revoke" -> "Revoke grant"
                            "grant" -> if (device.isDocumentBanned) "Remove ban" else "Ban grant"
                            "chat" -> "Reset messaging policy"
                            else -> if (device.isGlobalDeviceBanned) "Remove global ban" else "Ban device"
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingDeviceId = null
                        pendingDocumentId = null
                        pendingAction = null
                    },
                ) { Text("Cancel") }
            },
        )
    }
}


@Composable
private fun RecipientAuthorizationReveal(
    state: RecipientUiState,
    motionEnabled: Boolean,
    onComplete: () -> Unit,
) {
    val rotation = remember { Animatable(0f) }
    var didComplete by remember { mutableStateOf(false) }
    val grants = (state.screenState as? RecipientScreenState.BoundVault)?.grants?.bindings.orEmpty()
    val recipientLabel = grants.firstOrNull()?.recipientLabel?.takeIf { it.isNotBlank() } ?: "Recipient"
    val documentTitle = grants.firstOrNull()?.documentTitle
    val completeReveal = {
        if (!didComplete) {
            didComplete = true
            onComplete()
        }
    }
    LaunchedEffect(motionEnabled) {
        if (motionEnabled) delay(520L)
        if (motionEnabled) rotation.animateTo(360f, animationSpec = tween(2_300))
        else rotation.snapTo(360f)
        if (motionEnabled) delay(220L)
        completeReveal()
    }
    val progress = (rotation.value / 360f).coerceIn(0f, 1f)
    FolioAtmosphere(scene = FolioNatureScene.WELCOME, photoAlpha = 0.76f) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("RECIPIENT ACCESS VERIFIED", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            FolioGlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Vault identity", color = FolioPalette.SecondaryInk, style = MaterialTheme.typography.labelMedium)
                    Text(recipientLabel, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = FolioPalette.Ink)
                    documentTitle?.let { Text(it, color = FolioPalette.SecondaryInk, textAlign = TextAlign.Center) }
                    Text(
                        if (grants.size > 1) "${grants.size} protected documents are assigned to this device."
                        else "Your protected document is assigned to this device.",
                        color = FolioPalette.SecondaryInk,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            FolioVault3DPortal(
                approachProgress = 1f,
                dialProgress = (progress / 0.58f).coerceIn(0f, 1f),
                doorProgress = ((progress - 0.58f) / 0.42f).coerceIn(0f, 1f),
            )
            Text("Your private vault is opening…", style = MaterialTheme.typography.titleMedium, color = FolioPalette.Ink, fontWeight = FontWeight.SemiBold)
            Text("Access is protected by this device's secure binding.", color = FolioPalette.SecondaryInk, textAlign = TextAlign.Center)
            TextButton(onClick = completeReveal) { Text("Enter vault") }
        }
    }
}

@Composable
private fun RecipientWorkspace(
    state: RecipientUiState,
    grants: BoundGrantState,
    viewModel: RecipientViewModel,
    motionEnabled: Boolean,
    onExit: () -> Unit,
) {
    val bindings = grants.bindings
    var area by rememberSaveable { mutableStateOf(RecipientArea.LIBRARY) }
    var selectedDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    val separatingFold = rememberSeparatingFold()
    BackHandler(enabled = true) {
        when {
            state.isAddingDocument -> viewModel.cancelAddingDocument()
            state.activationRevealPending -> viewModel.consumeActivationReveal()
            state.isPreparingDocument -> viewModel.cancelPreparationWait()
            selectedDeviceId != null -> selectedDeviceId = null
            area != RecipientArea.LIBRARY -> {
                if (area == RecipientArea.MESSAGES) viewModel.clearChatState()
                area = RecipientArea.LIBRARY
            }
            else -> onExit()
        }
    }
    LaunchedEffect(bindings) { viewModel.refreshNotifications(bindings) }
    if (state.isAddingDocument) {
        RecipientActivation(
            state = state,
            onServerUrlChange = viewModel::updateServerUrl,
            onCodeChange = viewModel::updateActivationCode,
            onActivate = viewModel::activateDevice,
            onBack = viewModel::cancelAddingDocument,
        )
        return
    }
    if (state.activationRevealPending && !state.authorizationRevealCode.isNullOrBlank()) {
        AuthorizationReveal(
            code = state.authorizationRevealCode,
            binding = bindings.lastOrNull(),
            motionEnabled = motionEnabled,
            onComplete = viewModel::consumeActivationReveal,
        )
        return
    }
    if (state.isPreparingDocument) {
        RecipientPreparationSurface(
            state = state,
            onContinueLater = viewModel::cancelPreparationWait,
            onRetry = {
                state.preparingBinding?.let(viewModel::retryProtectedDocumentPreparation)
            },
        )
        return
    }
    FolioAtmosphere(
        scene = if (area == RecipientArea.LIBRARY) FolioNatureScene.WORKSPACE else null,
        photoAlpha = 0.68f,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expanded = maxHeight >= 520.dp && (maxWidth >= 840.dp || separatingFold != null && maxWidth >= 600.dp)
            val showRail = maxWidth >= 600.dp && maxHeight >= 520.dp && separatingFold == null
            val railWidth = if (maxWidth >= 840.dp) 180.dp else 132.dp
            val selectArea: (RecipientArea) -> Unit = { item ->
                if (area == RecipientArea.MESSAGES && item != RecipientArea.MESSAGES) viewModel.clearChatState()
                area = item
            }
            Row(Modifier.fillMaxSize()) {
                if (showRail) {
                    FolioGlassSurface(Modifier.width(railWidth).fillMaxHeight().padding(14.dp)) {
                        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("RECIPIENT", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
                            RecipientArea.entries.forEach { item ->
                                FilterChip(
                                    selected = area == item,
                                    onClick = { selectArea(item) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) },
                                )
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxSize()) {
                    WorkspaceHeader("Recipient vault", onExit)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (area) {
                            RecipientArea.LIBRARY -> {
                                val selectedBinding = bindings.firstOrNull { it.deviceId == selectedDeviceId }
                                if (selectedBinding == null) {
                                    RecipientLibraryContent(
                                        state = state,
                                        bindings = bindings,
                                        viewModel = viewModel,
                                        onOpenDetails = { selectedDeviceId = it },
                                    )
                                } else if (expanded) {
                                    AdaptiveSplitPane(
                                        foldingFeature = separatingFold,
                                        leftContent = {
                                            RecipientLibraryContent(
                                                state = state,
                                                bindings = bindings,
                                                viewModel = viewModel,
                                                onOpenDetails = { selectedDeviceId = it },
                                            )
                                        },
                                        rightContent = {
                                            RecipientDocumentDetail(
                                                binding = selectedBinding,
                                                isTokenActive = selectedBinding.deviceId in grants.activeTokenDeviceIds,
                                                tokenExpiresAtEpochSec = grants.tokenExpiresAtEpochSec[selectedBinding.deviceId] ?: 0L,
                                                accessIssue = grants.accessIssues[selectedBinding.deviceId],
                                                state = state,
                                                viewModel = viewModel,
                                                onBack = { selectedDeviceId = null },
                                            )
                                        },
                                    )
                                } else {
                                    RecipientDocumentDetail(
                                        binding = selectedBinding,
                                        isTokenActive = selectedBinding.deviceId in grants.activeTokenDeviceIds,
                                        tokenExpiresAtEpochSec = grants.tokenExpiresAtEpochSec[selectedBinding.deviceId] ?: 0L,
                                        accessIssue = grants.accessIssues[selectedBinding.deviceId],
                                        state = state,
                                        viewModel = viewModel,
                                        onBack = { selectedDeviceId = null },
                                    )
                                }
                            }
                            RecipientArea.ACTIVITY -> RecipientActivity(state, bindings, viewModel)
                            RecipientArea.MESSAGES -> RecipientMessages(state, bindings, viewModel)
                        }
                    }
                    if (!showRail) {
                        FolioGlassSurface(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RecipientArea.entries.forEach { item ->
                                    FilterChip(
                                        selected = area == item,
                                        onClick = { selectArea(item) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) },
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

@Composable
private fun RecipientActivation(
    state: RecipientUiState,
    onServerUrlChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onActivate: () -> Unit,
    onBack: () -> Unit,
) {
    FolioAtmosphere(scene = FolioNatureScene.AUTHENTICATION, photoAlpha = 0.46f) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
            }
            FolioVault3DPortal(approachProgress = 1f)
            Text(
                if (state.isAddingDocument) "Add protected document" else "Recipient access",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = FolioPalette.Ink,
            )
            Text(
                "Enter the vault server address and the one-time code issued for your document.",
                color = FolioPalette.SecondaryInk,
            )
            Spacer(Modifier.height(18.dp))
            FolioGlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.serverUrl,
                        onValueChange = onServerUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Vault server URL") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        singleLine = true,
                        enabled = !state.isBusy,
                    )
                    OutlinedTextField(
                        value = state.activationCodeInput,
                        onValueChange = onCodeChange,
                        modifier = Modifier.fillMaxWidth().testTag("folio_recipient_activation_code_input"),
                        label = { Text("One-time activation code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        singleLine = true,
                        enabled = !state.isBusy,
                    )
                    state.errorBanner?.let { LiveStatusText(it, FolioPalette.Danger) }
                    state.statusBanner?.let { LiveStatusText(it, FolioPalette.Success) }
                    Button(
                        onClick = onActivate,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = state.serverUrl.isNotBlank() && state.activationCodeInput.isNotBlank() && !state.isBusy,
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (state.isBusy) "Activating…" else "Activate protected document")
                    }
                    Text(
                        "Each activation code is issued for its intended Recipient and document. Your device receives a separate protected grant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioPalette.SecondaryInk,
                    )
                }
            }
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back to vault") }
        }
    }
}

@Composable
private fun RecipientPreparationSurface(
    state: RecipientUiState,
    onContinueLater: () -> Unit,
    onRetry: () -> Unit,
) {
    FolioAtmosphere(scene = null) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val horizontalPadding = if (maxWidth >= 700.dp) 64.dp else 22.dp
            FolioGlassSurface(Modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    FolioVault3DPortal(approachProgress = 1f)
                    Text("Preparing your protected document", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    state.preparingBinding?.let {
                        Text(it.documentTitle, color = FolioPalette.SecondaryInk)
                        Text(it.pageCount.toString() + " pages · encrypted grant verified", style = MaterialTheme.typography.bodySmall, color = FolioPalette.MutedInk)
                    }
                    Text(
                        state.preparationPercent.coerceIn(0, 100).toString() + "% · " +
                            state.preparationPreparedPages + "/" + state.preparationTotalPages + " pages prepared",
                        color = FolioPalette.SecondaryInk,
                    )
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { state.preparationPercent.coerceIn(0, 100) / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.preparationError?.let { Text(it, color = FolioPalette.Danger) }
                    if (state.preparationError != null && state.preparingBinding != null) {
                        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth(), enabled = !state.isBusy) {
                            Text(if (state.isBusy) "Retrying…" else "Retry preparation")
                        }
                    }
                    OutlinedButton(
                        onClick = onContinueLater,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Return to library") }
                    Text(
                        "The vault server prepares protected pages before the reader opens. You can return later without stopping server-side preparation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioPalette.MutedInk,
                    )
                }
            }
        }
    }
}


@Composable
private fun AuthorizationReveal(
    code: String,
    binding: PersistedDeviceBinding?,
    motionEnabled: Boolean,
    onComplete: () -> Unit,
) {
    val rotation = remember(code) { Animatable(0f) }
    var didComplete by remember(code) { mutableStateOf(false) }
    val completeReveal = {
        if (!didComplete) {
            didComplete = true
            onComplete()
        }
    }
    LaunchedEffect(code, motionEnabled) {
        if (motionEnabled) delay(720L) else delay(420L)
        if (motionEnabled) rotation.animateTo(360f, animationSpec = tween(2_400))
        else rotation.snapTo(360f)
        if (motionEnabled) delay(250L) else delay(80L)
        completeReveal()
    }
    FolioAtmosphere(scene = null) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("ACCESS VERIFIED", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text("AUTHORIZED RECIPIENT", style = MaterialTheme.typography.labelSmall, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
            Text(binding?.recipientLabel ?: "Recipient", style = MaterialTheme.typography.titleMedium, color = FolioPalette.Ink)
            Text(binding?.documentTitle ?: "Protected document", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(18.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("VAULT AUTHORIZATION CODE", style = MaterialTheme.typography.labelSmall, color = FolioPalette.SecondaryInk, fontWeight = FontWeight.SemiBold)
                Text(code, style = MaterialTheme.typography.headlineMedium, color = FolioPalette.CoreBlueDeep, fontWeight = FontWeight.SemiBold)
                Box(Modifier.width(176.dp).height(1.dp).background(FolioPalette.Outline))
            }
            Spacer(Modifier.height(24.dp))
            val revealProgress = (rotation.value / 360f).coerceIn(0f, 1f)
            FolioVault3DPortal(
                approachProgress = 1f,
                dialProgress = (revealProgress / 0.58f).coerceIn(0f, 1f),
                doorProgress = ((revealProgress - 0.58f) / 0.42f).coerceIn(0f, 1f),
            )
            Spacer(Modifier.height(16.dp))
            Text("Opening your protected space…", color = FolioPalette.SecondaryInk)
            TextButton(onClick = completeReveal) { Text("Enter now") }
        }
    }
}

@Composable
private fun RecipientLibraryContent(
    state: RecipientUiState,
    bindings: List<PersistedDeviceBinding>,
    viewModel: RecipientViewModel,
    onOpenDetails: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filteredBindings = remember(bindings, query) {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) bindings else bindings.filter {
            it.documentTitle.lowercase().contains(normalized) ||
                it.recipientLabel.lowercase().contains(normalized) ||
                it.documentId.lowercase().contains(normalized)
        }
    }
    val groupedBindings = remember(filteredBindings) {
        filteredBindings.groupBy { it.folderName?.takeIf { name -> name.isNotBlank() } ?: "Unfiled" }.toSortedMap()
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.errorBanner?.let { item { LiveStatusText(it, FolioPalette.Danger) } }
        state.statusBanner?.let { item { LiveStatusText(it, FolioPalette.Success) } }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Your documents", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text("Each item is an independent protected grant on this device.", color = FolioPalette.SecondaryInk)
                }
                TextButton(onClick = viewModel::addAnotherDocument) { Text("Add document") }
            }
        }
        if (bindings.isEmpty()) {
            item {
                EmptySurface("No protected documents are linked to this device yet. Use Add document when the Owner gives you a new activation code.")
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search title, Recipient or document ID") },
                singleLine = true,
            )
        }
        if (bindings.isNotEmpty() && filteredBindings.isEmpty()) {
            item { EmptySurface("No protected documents match this search.") }
        }
        items(groupedBindings.entries.toList(), key = { it.key }) { group ->
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(group.key, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(group.value.size.toString() + " PDFs", color = FolioPalette.MutedInk, style = MaterialTheme.typography.labelSmall)
                }
                group.value.forEach { binding ->
                    FolioContentSurface(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(binding.documentTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("For " + binding.recipientLabel, color = FolioPalette.SecondaryInk)
                            Text(binding.pageCount.toString() + " pages · " + binding.keySecurityLevel, style = MaterialTheme.typography.bodySmall, color = FolioPalette.MutedInk)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.openProtectedDocument(binding) },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !state.isBusy && !state.isPreparingDocument,
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open protected document")
                                }
                                OutlinedButton(
                                    onClick = { onOpenDetails(binding.deviceId) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("Grant details") }
                                OutlinedButton(
                                    onClick = { viewModel.renewTokenManually(binding) },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !state.isBusy,
                                ) { Text("Refresh access") }
                            }
                            if (state.preparingBinding?.deviceId == binding.deviceId && !state.isPreparingDocument) {
                                state.preparationError?.let { Text(it, color = FolioPalette.Danger) }
                                TextButton(
                                    onClick = {
                                        if (state.preparationError != null) {
                                            viewModel.retryProtectedDocumentPreparation(binding)
                                        } else {
                                            viewModel.openProtectedDocument(binding)
                                        }
                                    },
                                    enabled = !state.isBusy,
                                ) {
                                    Text(if (state.preparationError != null) "Retry server preparation" else "Resume server preparation")
                                }
                            }
                        }
                    }
                }
            }
        }
        if (state.isPreparingDocument) {
            item {
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Preparing protected pages", fontWeight = FontWeight.SemiBold)
                        Text(state.preparationPercent.toString() + "% · " + state.preparationPreparedPages + "/" + state.preparationTotalPages + " pages", color = FolioPalette.SecondaryInk)
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { state.preparationPercent.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        )
                    }
                }
            }
        }
        state.preparationError?.let { error -> item { LiveStatusText(error, FolioPalette.Danger) } }
        state.errorBanner?.let { error -> item { Text(error, color = FolioPalette.Danger) } }
        state.statusBanner?.let { status -> item { LiveStatusText(status, FolioPalette.Success) } }
    }
}

@Composable
private fun RecipientDocumentDetail(
    binding: PersistedDeviceBinding,
    isTokenActive: Boolean,
    tokenExpiresAtEpochSec: Long,
    accessIssue: String?,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    onBack: () -> Unit,
) {
    var confirmUnlink by rememberSaveable(binding.deviceId) { mutableStateOf(false) }
    val accessExpired = tokenExpiresAtEpochSec > 0L &&
        tokenExpiresAtEpochSec <= System.currentTimeMillis() / 1_000L
    val accessStatus = when {
        isTokenActive -> "Active · a protected access token is held in memory on this device."
        accessExpired -> "Expired · request renewal; the Owner must approve the next access window."
        else -> "Inactive · no valid protected access token is currently held in memory."
    }
    val accessStatusColor = when {
        isTokenActive -> FolioPalette.Success
        accessExpired -> FolioPalette.Warning
        else -> FolioPalette.SecondaryInk
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = onBack) { Text("Back to documents") }
            Text(binding.documentTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Protected grant details", color = FolioPalette.SecondaryInk)
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Document", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    DetailLine("Recipient", binding.recipientLabel)
                    DetailLine("Pages", binding.pageCount.toString())
                    DetailLine("Document ID", binding.documentId)
                    DetailLine("Activation reference", binding.activationRef)
                    if (binding.ownerNote.isNotBlank()) DetailLine("Owner note", binding.ownerNote)
                }
            }
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Device security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    DetailLine("Keystore security level", binding.keySecurityLevel)
                    DetailLine("Key fingerprint", binding.keyFingerprint)
                    DetailLine("Device binding", binding.deviceId)
                    Text(
                        accessStatus,
                        color = accessStatusColor,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    DetailLine("Token expiry", if (tokenExpiresAtEpochSec > 0L) formatEpochSeconds(tokenExpiresAtEpochSec) else "Not available")
                    Text(
                        "Access renewal is verified by the vault server using this device's Keystore proof. When the access window has expired, the Owner must approve renewal before protected access is restored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioPalette.SecondaryInk,
                    )
                    accessIssue?.let { Text(it, color = FolioPalette.Danger) }
                    state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
                    state.statusBanner?.let { Text(it, color = FolioPalette.Success) }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.openProtectedDocument(binding) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isBusy && !state.isPreparingDocument,
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open protected document")
                }
                OutlinedButton(
                    onClick = { viewModel.renewTokenManually(binding) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isBusy,
                ) { Text(if (accessExpired) "Request access renewal" else "Refresh device access") }
                TextButton(
                    onClick = { confirmUnlink = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isBusy,
                ) { Text("Unlink this device grant") }
            }
        }
    }
    if (confirmUnlink) {
        AlertDialog(
            onDismissRequest = { confirmUnlink = false },
            title = { Text("Unlink this document?") },
            text = {
                Text("This removes the saved grant from this device. It does not delete the Owner's source document.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmUnlink = false
                        viewModel.unlinkDevice(binding)
                        onBack()
                    },
                    enabled = !state.isBusy,
                ) { Text("Unlink grant") }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnlink = false }) { Text("Keep grant") }
            },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = FolioPalette.SecondaryInk)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Ink)
    }
}

private fun formatEpochSeconds(value: Long): String {
    if (value <= 0L) return "Unavailable"
    return runCatching {
        DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochSecond(value))
    }.getOrDefault("Unavailable")
}

@Composable
private fun RecipientActivity(
    state: RecipientUiState,
    bindings: List<PersistedDeviceBinding>,
    viewModel: RecipientViewModel,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Activity", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { viewModel.refreshNotifications(bindings) }) { Text("Refresh") }
            }
        }
        state.notificationsError?.let { item { Text(it, color = FolioPalette.Danger) } }
        items(state.notifications, key = { it.id }) { notification ->
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(notification.title, fontWeight = FontWeight.SemiBold)
                    Text(notification.body, color = FolioPalette.SecondaryInk)
                    if (!notification.isRead) {
                        TextButton(onClick = { viewModel.markNotificationRead(bindings, notification) }) { Text("Mark read") }
                    }
                }
            }
        }
        if (state.notifications.isEmpty() && !state.isNotificationsBusy && state.notificationsError == null) {
            item { EmptySurface("No notifications have been returned for these grants.") }
        }
    }
}

@Composable
private fun RecipientMessages(
    state: RecipientUiState,
    bindings: List<PersistedDeviceBinding>,
    viewModel: RecipientViewModel,
) {
    var selectedBindingId by rememberSaveable { mutableStateOf(bindings.firstOrNull()?.deviceId) }
    var draft by rememberSaveable { mutableStateOf("") }
    var reportDialogOpen by rememberSaveable { mutableStateOf(false) }
    var reportMessageId by rememberSaveable { mutableStateOf<String?>(null) }
    var reportCategory by rememberSaveable { mutableStateOf("other") }
    var reportDetails by rememberSaveable { mutableStateOf("") }
    var pendingConversationAction by rememberSaveable { mutableStateOf<String?>(null) }
    val timeline = state.chatTimeline
    val chatAccepted = timeline?.requestStatus?.equals("accepted", ignoreCase = true) == true
    val chatWritable = chatAccepted && timeline?.isClosed == false &&
        timeline?.blockedByOwner == false && timeline?.blockedByRecipient == false
    val selectedBinding = bindings.firstOrNull { it.deviceId == selectedBindingId } ?: bindings.firstOrNull()
    LaunchedEffect(selectedBinding?.deviceId) {
        selectedBinding?.let(viewModel::loadChatTimeline)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Messages", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { selectedBinding?.let(viewModel::loadChatTimeline) }, enabled = selectedBinding != null && !state.isChatBusy) { Text("Refresh") }
            }
        }
        if (bindings.isEmpty()) item { EmptySurface("No linked document grants are available for messaging.") }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bindings.forEach { binding ->
                    FilterChip(
                        selected = selectedBinding?.deviceId == binding.deviceId,
                        onClick = { selectedBindingId = binding.deviceId },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(binding.documentTitle, maxLines = 1) },
                    )
                }
            }
        }
        state.chatError?.let { item { LiveStatusText(it, FolioPalette.Danger) } }
        state.chatStatus?.let { item { LiveStatusText(it, FolioPalette.Success) } }
        if (state.isChatBusy && state.chatTimeline == null) item { LoadingSurface("Loading this document's conversation…") }
        else if (state.isChatBusy) item { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth()) }
        timeline?.let { current ->
            item {
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            when {
                                current.isClosed -> "Conversation closed"
                                current.blockedByOwner -> "Messaging blocked by Owner"
                                current.blockedByRecipient -> "You blocked this conversation"
                                else -> "Conversation open"
                            },
                            color = if (chatWritable) FolioPalette.Success else FolioPalette.SecondaryInk,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { pendingConversationAction = if (current.isClosed) "reopen" else "close" },
                                enabled = !state.isChatBusy,
                            ) { Text(if (current.isClosed) "Reopen" else "Close") }
                            if (current.blockedByRecipient) {
                                OutlinedButton(onClick = { pendingConversationAction = "unblock" }, enabled = !state.isChatBusy) { Text("Unblock Owner") }
                            } else if (!current.blockedByOwner) {
                                OutlinedButton(onClick = { pendingConversationAction = "block" }, enabled = !state.isChatBusy) { Text("Block Owner") }
                            }
                            TextButton(onClick = { reportMessageId = null; reportCategory = "other"; reportDetails = ""; reportDialogOpen = true }, enabled = !state.isChatBusy) { Text("Report conversation") }
                        }
                        if (current.blockedByOwner) Text("The Owner has blocked messaging for this grant.", color = FolioPalette.Danger)
                    }
                }
            }
            current.requestStatus?.let { status ->
                item { Text("Chat request status · " + status, color = FolioPalette.SecondaryInk, style = MaterialTheme.typography.labelMedium) }
            }
            if (current.messages.isEmpty() && current.requests.isEmpty()) item { EmptySurface("No messages or pending chat requests for this grant yet.") }
            items(current.messages, key = { "recipient-message-" + it.id }) { message ->
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(message.senderLabel, fontWeight = FontWeight.SemiBold)
                        Text(message.body)
                        Text(message.moderationStatus, style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
                        if (message.senderRole == "owner") {
                            TextButton(
                                onClick = { reportMessageId = message.id; reportCategory = "other"; reportDetails = ""; reportDialogOpen = true },
                                enabled = !state.isChatBusy,
                            ) { Text("Report message") }
                        }
                    }
                }
            }
            items(current.requests.filter { it.status == "pending" }, key = { "recipient-request-" + it.id }) { request ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chat request from " + request.senderRole, fontWeight = FontWeight.SemiBold)
                    Button(onClick = { selectedBinding?.let { viewModel.decideChatRequest(it, request.id, true) } }, modifier = Modifier.fillMaxWidth(), enabled = selectedBinding != null && !state.isChatBusy) { Text("Accept") }
                    OutlinedButton(onClick = { selectedBinding?.let { viewModel.decideChatRequest(it, request.id, false) } }, modifier = Modifier.fillMaxWidth(), enabled = selectedBinding != null && !state.isChatBusy) { Text("Reject") }
                }
            }
        }
        if (selectedBinding != null) {
            item {
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Message") },
                            enabled = chatWritable && !state.isChatBusy,
                        )
                        if (chatAccepted && !chatWritable) {
                            Text("Messaging is unavailable while the conversation is closed or blocked.", color = FolioPalette.SecondaryInk)
                        } else if (!chatAccepted && timeline?.requestStatus == "pending") {
                            Text("Your chat request is waiting for the Owner's decision.", color = FolioPalette.SecondaryInk)
                        } else if (!chatAccepted) {
                            Text("Request permission to start a conversation before sending messages.", color = FolioPalette.SecondaryInk)
                        }
                        if (!chatAccepted && timeline?.requestStatus != "pending") {
                            OutlinedButton(
                                onClick = { viewModel.startChatRequest(selectedBinding, draft); draft = "" },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = draft.isNotBlank() && !state.isChatBusy && timeline?.isClosed != true &&
                                    timeline?.blockedByOwner != true && timeline?.blockedByRecipient != true,
                            ) { Text("Request chat") }
                        }
                        Button(
                            onClick = { viewModel.sendChatMessage(selectedBinding, draft); draft = "" },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = draft.isNotBlank() && chatWritable && !state.isChatBusy,
                        ) { Text("Send") }
                    }
                }
            }
        }
    }

    pendingConversationAction?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingConversationAction = null },
            title = { Text(when (action) {
                "block" -> "Block this conversation?"
                "unblock" -> "Unblock this conversation?"
                "close" -> "Close this conversation?"
                else -> "Reopen this conversation?"
            }) },
            text = { Text("This changes chat availability for this document grant. It does not revoke or restore PDF access.") },
            confirmButton = {
                TextButton(onClick = { selectedBinding?.let { viewModel.manageChatConversation(it, action) }; pendingConversationAction = null }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { pendingConversationAction = null }) { Text("Cancel") } },
        )
    }
    if (reportDialogOpen) {
        AlertDialog(
            onDismissRequest = { reportDialogOpen = false },
            title = { Text(if (reportMessageId == null) "Report conversation" else "Report message") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("The report is private and sent to the Owner for review.")
                    listOf("harassment", "threat", "spam", "suspicious_link", "impersonation", "other").forEach { category ->
                        FilterChip(selected = reportCategory == category, onClick = { reportCategory = category }, label = { Text(category.replace('_', ' ')) })
                    }
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it.take(1000) },
                        label = { Text("Additional details (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedBinding?.let { viewModel.reportChatMessage(it, reportMessageId, reportCategory, reportDetails) }
                    reportDialogOpen = false
                    reportDetails = ""
                }, enabled = selectedBinding != null && !state.isChatBusy) { Text("Submit report") }
            },
            dismissButton = { TextButton(onClick = { reportDialogOpen = false }) { Text("Cancel") } },
        )
    }
}


@Composable
private fun WorkspaceHeader(title: String, onExit: () -> Unit) {
    Row(Modifier.fillMaxWidth()
        .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("FOLIOVAULT", style = MaterialTheme.typography.labelSmall, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        IconButton(onClick = onExit) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Exit workspace") }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    FolioContentSurface(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = FolioPalette.SecondaryInk, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LiveStatusText(message: String, color: Color) {
    Text(
        message,
        color = color,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun EmptySurface(message: String) {
    FolioContentSurface(Modifier.fillMaxWidth()) { Text(message, Modifier.padding(18.dp), color = FolioPalette.SecondaryInk) }
}

@Composable
private fun LoadingSurface(message: String) {
    FolioAtmosphere {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
            Spacer(Modifier.height(14.dp))
            Text(message, color = FolioPalette.SecondaryInk)
        }
    }
}

@Composable
private fun MessageSurface(title: String, message: String, action: String, onAction: () -> Unit, onBack: () -> Unit) {
    FolioAtmosphere {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
            .padding(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ), verticalArrangement = Arrangement.Center) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Back") }
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(message, color = FolioPalette.SecondaryInk)
                    Button(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text(action) }
                }
            }
        }
    }
}

private fun formatBytes(value: Long): String = when {
    value >= 1_073_741_824L -> String.format("%.1f GB", value / 1_073_741_824.0)
    value >= 1_048_576L -> String.format("%.1f MB", value / 1_048_576.0)
    value >= 1024L -> String.format("%.0f KB", value / 1024.0)
    else -> "$value B"
}
