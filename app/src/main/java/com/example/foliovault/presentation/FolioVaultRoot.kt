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
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.OwnerDocumentItemDto
import com.example.security.PersistedDeviceBinding
import com.example.ui.profile.LocalOwnerAvatarStore
import com.example.ui.viewmodel.BoundGrantState
import com.example.ui.viewmodel.OwnerUiState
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
import kotlinx.coroutines.flow.distinctUntilChanged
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
private fun rememberSeparatingFold(): FoldingFeature? {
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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val fold = foldingFeature
        val leftWidth = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL }
            ?.let { with(density) { it.bounds.left.toDp() } }?.coerceIn(0.dp, maxWidth) ?: 0.dp
        val rightStart = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL }
            ?.let { with(density) { it.bounds.right.toDp() } }?.coerceIn(leftWidth, maxWidth) ?: 0.dp
        val rightWidth = (maxWidth - rightStart).coerceAtLeast(0.dp)
        val topHeight = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
            ?.let { with(density) { it.bounds.top.toDp() } }?.coerceIn(0.dp, maxHeight) ?: 0.dp
        val bottomStart = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
            ?.let { with(density) { it.bounds.bottom.toDp() } }?.coerceIn(topHeight, maxHeight) ?: 0.dp
        val bottomHeight = (maxHeight - bottomStart).coerceAtLeast(0.dp)
        when {
            fold?.orientation == FoldingFeature.Orientation.VERTICAL && leftWidth >= 220.dp && rightWidth >= 220.dp -> {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.width(leftWidth).fillMaxSize()) { leftContent() }
                    Spacer(Modifier.width((rightStart - leftWidth).coerceAtLeast(0.dp)))
                    Box(Modifier.width(rightWidth).fillMaxSize()) { rightContent() }
                }
            }
            fold?.orientation == FoldingFeature.Orientation.HORIZONTAL && topHeight >= 180.dp && bottomHeight >= 180.dp -> {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().height(topHeight)) { leftContent() }
                    Spacer(Modifier.height((bottomStart - topHeight).coerceAtLeast(0.dp)))
                    Box(Modifier.fillMaxWidth().height(bottomHeight)) { rightContent() }
                }
            }
            else -> {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(0.44f).fillMaxSize()) { leftContent() }
                    Box(Modifier.weight(0.56f).fillMaxSize()) { rightContent() }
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
    @Suppress("UNUSED_PARAMETER") startAtWelcomeForTests: Boolean,
) {
    var role by rememberSaveable { mutableStateOf<FolioRole?>(null) }
    val motionEnabled = renderHeavyVisuals && rememberFolioMotionEnabled()
    val ownerWorkspaceVisible = role == FolioRole.OWNER && ownerState.isAuthenticated && !ownerState.isCheckingSession
    val recipientWorkspaceVisible = role == FolioRole.RECIPIENT &&
        recipientState.screenState is RecipientScreenState.BoundVault

    BackHandler(
        enabled = role != null && !recipientState.viewer.isOpen &&
            !ownerWorkspaceVisible && !recipientWorkspaceVisible,
    ) { role = null }

    if (recipientState.viewer.isOpen) {
        ProtectedReaderSurface(
            state = recipientState,
            motionEnabled = motionEnabled,
            onClose = recipientViewModel::closeProtectedViewer,
            onRequestPage = recipientViewModel::requestViewerPage,
            onVisiblePage = recipientViewModel::markViewerPageVisible,
            onRetryPage = recipientViewModel::retryViewerPage,
        )
        return
    }

    when (role) {
        null -> VaultWelcome(
            ownerState = ownerState,
            motionEnabled = motionEnabled,
            onServerUrlChange = {
                ownerViewModel.updateServerUrl(it)
                recipientViewModel.updateServerUrl(it)
            },
            onCheckServer = ownerViewModel::checkServiceHealth,
            onChooseRole = { selected ->
                ownerViewModel.persistConnectionServerUrl { error ->
                    if (error == null) role = selected
                }
            },
        )
        FolioRole.OWNER -> {
            if (ownerState.isCheckingSession) LoadingSurface("Restoring Owner session")
            else if (ownerState.isAuthenticated) OwnerWorkspace(ownerState, ownerViewModel) { role = null }
            else OwnerSignIn(
                ownerState,
                onPassphraseChange = { value ->
                    ownerViewModel.updatePassphrase(value)
                    ownerViewModel.setSensitiveCredentialInputPresent(value.isNotBlank())
                },
                onSignIn = ownerViewModel::signIn,
                onExit = { role = null },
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
            ) { role = null }
            is RecipientScreenState.BoundVault -> RecipientWorkspace(
                state = recipientState,
                grants = screen.grants,
                viewModel = recipientViewModel,
                motionEnabled = motionEnabled,
            ) { role = null }
            is RecipientScreenState.Disabled -> MessageSurface("Access disabled", screen.reason, "Return", { role = null }) { role = null }
            is RecipientScreenState.Revoked -> MessageSurface("Access revoked", screen.reason, "Return", { role = null }) { role = null }
        }
    }
}

@Composable
private fun VaultWelcome(
    ownerState: OwnerUiState,
    motionEnabled: Boolean,
    onServerUrlChange: (String) -> Unit,
    onCheckServer: () -> Unit,
    onChooseRole: (FolioRole) -> Unit,
) {
    val animatedCameraProgress by animateFloatAsState(
        targetValue = if (ownerState.serviceHealth != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (motionEnabled) 1_250 else 0),
        label = "vault-camera-approach",
    )
    val vaultCameraProgress = animatedCameraProgress
    FolioAtmosphere(scene = FolioNatureScene.WELCOME, photoAlpha = 0.20f) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp).padding(WindowInsets.navigationBars.asPaddingValues()),
            verticalArrangement = Arrangement.Center,
        ) {
            OpalVaultPortal(cameraProgress = vaultCameraProgress)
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
                    val cameraReady = ownerState.serviceHealth != null && vaultCameraProgress >= 0.98f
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
    FolioAtmosphere {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
            IconButton(onClick = onExit) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Owner access", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("Sign in with the Owner passphrase configured for this vault.", color = FolioPalette.SecondaryInk)
            Spacer(Modifier.height(22.dp))
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = state.passphraseInput,
                        onValueChange = onPassphraseChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Owner passphrase") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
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
private fun OwnerWorkspace(state: OwnerUiState, viewModel: OwnerViewModel, onExit: () -> Unit) {
    var area by rememberSaveable { mutableStateOf(OwnerArea.OVERVIEW) }
    var selectedDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    val separatingFold = rememberSeparatingFold()
    BackHandler(enabled = true) {
        when {
            selectedDocumentId != null -> selectedDocumentId = null
            area != OwnerArea.OVERVIEW -> area = OwnerArea.OVERVIEW
            else -> onExit()
        }
    }
    LaunchedEffect(viewModel) { viewModel.refreshDocuments() }
    FolioAtmosphere(scene = FolioNatureScene.WORKSPACE, photoAlpha = 0.22f) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expanded = maxWidth >= 840.dp || separatingFold != null
            val showRail = maxWidth >= 840.dp && separatingFold == null
            Row(Modifier.fillMaxSize()) {
                if (showRail) {
                    Column(Modifier.width(188.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("OWNER", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
                        OwnerArea.entries.forEach { item ->
                            FilterChip(
                                selected = area == item,
                                onClick = {
                                    area = item
                                    when (item) {
                                        OwnerArea.DOCUMENTS -> viewModel.refreshDocuments()
                                        OwnerArea.ACTIVITY -> viewModel.refreshActivity()
                                        OwnerArea.MESSAGES -> viewModel.refreshChatInbox()
                                        else -> Unit
                                    }
                                },
                                label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) },
                            )
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxSize()) {
                    WorkspaceHeader("Owner workspace", onExit)
                    if (!showRail) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OwnerArea.entries.forEach { item ->
                                FilterChip(
                                    selected = area == item,
                                    onClick = {
                                        area = item
                                        when (item) {
                                            OwnerArea.DOCUMENTS -> viewModel.refreshDocuments()
                                            OwnerArea.ACTIVITY -> viewModel.refreshActivity()
                                            OwnerArea.MESSAGES -> viewModel.refreshChatInbox()
                                            else -> Unit
                                        }
                                    },
                                    label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) },
                                )
                            }
                        }
                    }
                    when (area) {
                        OwnerArea.OVERVIEW -> OwnerOverview(state) { area = OwnerArea.DOCUMENTS }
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
            }
        }
    }
}

@Composable
private fun OwnerOverview(state: OwnerUiState, onDocuments: () -> Unit) {
    val documents = state.documents
    val activeGrants = documents.sumOf { document -> document.boundDevices.count { !it.isRevoked } }
    val totalBytes = documents.sumOf { it.fileSizeBytes.toLong() }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Your vault, at a glance", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Only information returned by this vault is shown.", color = FolioPalette.SecondaryInk)
        }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Documents", if (state.hasLoadedDocuments) documents.size.toString() else "—", Modifier.weight(1f))
            MetricCard("Active grants", if (state.hasLoadedDocuments) activeGrants.toString() else "—", Modifier.weight(1f))
        } }
        item { MetricCard("Stored PDF data", if (state.hasLoadedDocuments) formatBytes(totalBytes) else "—", Modifier.fillMaxWidth()) }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Service status", fontWeight = FontWeight.SemiBold)
                    Text(state.serviceHealth?.status ?: "Not checked", color = FolioPalette.SecondaryInk)
                    Text(state.serviceHealth?.storageBackend ?: "Connect and check the server to view its reported storage backend.", color = FolioPalette.MutedInk)
                }
            }
        }
        item { Button(onClick = onDocuments, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Open documents")
        } }
    }
}

@Composable
private fun OwnerUpload(state: OwnerUiState, viewModel: OwnerViewModel, onUploaded: () -> Unit) {
    val context = LocalContext.current
    var selectedUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedName by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var recipient by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedUri = uri?.toString()
        selectedName = uri?.let { picked ->
            context.contentResolver.query(picked, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: picked.lastPathSegment ?: "document.pdf"
        } ?: ""
        localError = null
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Upload a protected PDF", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("One PDF is assigned to one recipient grant. The original file is sent to the configured vault server.", color = FolioPalette.SecondaryInk)
        }
        item {
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { picker.launch("application/pdf") }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedName.isBlank()) "Choose PDF" else selectedName)
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Document title") }, singleLine = true)
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Recipient name") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Private note (optional)") }, minLines = 2)
                    localError?.let { Text(it, color = FolioPalette.Danger) }
                    state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
                    Button(
                        onClick = {
                            val uri = selectedUri?.let(Uri::parse)
                            if (uri == null || title.isBlank() || recipient.isBlank()) {
                                localError = "Choose a PDF and enter both the document title and recipient name."
                            } else {
                                var localBytes: ByteArray? = null
                                try {
                                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                                        val maxBytes = 20 * 1024 * 1024
                                        val scratch = ByteArray(maxBytes + 1)
                                        var total = 0
                                        while (total < scratch.size) {
                                            val count = input.read(scratch, total, scratch.size - total)
                                            if (count < 0) break
                                            total += count
                                        }
                                        if (total > maxBytes) {
                                            scratch.fill(0)
                                            throw IllegalArgumentException("PDF exceeds the 20 MiB upload limit.")
                                        }
                                        val result = scratch.copyOf(total)
                                        scratch.fill(0)
                                        result
                                    } ?: throw IllegalStateException("The selected PDF could not be opened.")
                                    localBytes = bytes
                                    val accepted = viewModel.uploadPdf(bytes, selectedName.ifBlank { "document.pdf" }, title.trim(), recipient.trim(), note.trim())
                                    if (accepted) {
                                        localBytes = null
                                        selectedUri = null
                                        selectedName = ""
                                        title = ""
                                        recipient = ""
                                        note = ""
                                        localError = null
                                    } else {
                                        localBytes?.fill(0)
                                        localBytes = null
                                    }
                                } catch (error: Exception) {
                                    localBytes?.fill(0)
                                    localError = error.message ?: "The selected PDF could not be prepared for upload."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isBusy && selectedUri != null && title.isNotBlank() && recipient.isNotBlank(),
                    ) {
                        if (state.isBusy && state.uploadProgressPercent != null) Text("Uploading " + state.uploadProgressPercent + "%")
                        else Text("Upload to vault")
                    }
                    state.uploadStage?.let { Text(it, color = FolioPalette.SecondaryInk) }
                    if (state.uploadProgressPercent == null && state.statusBanner?.startsWith("Prepared") == true) {
                        Button(onClick = onUploaded, modifier = Modifier.fillMaxWidth()) { Text("View documents") }
                    }
                    state.uploadProgressPercent?.let { progress ->
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { progress.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerDocuments(state: OwnerUiState, viewModel: OwnerViewModel, onOpenDetails: (String) -> Unit) {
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
        state.documentsLoadError?.let { item { Text(it, color = FolioPalette.Danger) } }
        if (state.isLoadingDocuments) item { CircularProgressIndicator() }
        if (state.documents.isEmpty() && state.hasLoadedDocuments && !state.isLoadingDocuments) item { EmptySurface("No PDFs have been uploaded to this vault yet.") }
        items(state.documents, key = { it.documentId }) { document -> OwnerDocumentCard(document, onOpenDetails) }
        state.latestGeneratedCode?.let { code ->
            item {
                FolioGlassSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("One-time activation code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(code.activationCode, style = MaterialTheme.typography.headlineSmall, color = FolioPalette.CoreBlue)
                        Text("Reference " + code.activationRef, color = FolioPalette.SecondaryInk)
                        Text("Expires " + code.expiresAt, color = FolioPalette.SecondaryInk)
                        TextButton(onClick = viewModel::dismissGeneratedCode) { Text("Hide code") }
                    }
                }
            }
        }
        state.errorBanner?.let { item { Text(it, color = FolioPalette.Danger) } }
        state.statusBanner?.let { item { Text(it, color = FolioPalette.Success) } }
    }
}

@Composable
private fun OwnerDocumentCard(document: OwnerDocumentItemDto, onOpenDetails: (String) -> Unit) {
    FolioContentSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(document.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Recipient · " + document.recipientLabel, color = FolioPalette.SecondaryInk)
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
    var confirmToggle by rememberSaveable(document.documentId) { mutableStateOf(false) }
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
                    DetailLine("Pages", document.pageCount.toString())
                    DetailLine("Stored PDF data", formatBytes(document.fileSizeBytes.toLong()))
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
                            }
                            if (index < document.boundDevices.lastIndex) androidx.compose.material3.HorizontalDivider()
                        }
                    }
                }
            }
        }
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
                state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
                state.statusBanner?.let { Text(it, color = FolioPalette.Success) }
            }
        }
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
    generatedCode?.let { code ->
            item {
                FolioGlassSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("One-time activation code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(code.activationCode, style = MaterialTheme.typography.headlineSmall, color = FolioPalette.CoreBlue)
                        DetailLine("Reference", code.activationRef)
                        DetailLine("Expires", code.expiresAt)
                        Text("Share this code only with the intended Recipient.", color = FolioPalette.SecondaryInk)
                        TextButton(onClick = viewModel::dismissGeneratedCode) { Text("Hide code") }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerActivity(state: OwnerUiState, viewModel: OwnerViewModel) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Renewals & activity", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::refreshActivity) { Text("Refresh") }
            }
        }
        state.renewalRequestsError?.let { item { Text(it, color = FolioPalette.Danger) } }
        items(state.renewalRequests, key = { it.id }) { renewal ->
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(renewal.documentTitle, fontWeight = FontWeight.SemiBold)
                    Text(renewal.recipientLabel + " · " + renewal.deviceLabel, color = FolioPalette.SecondaryInk)
                    Text("Decision deadline " + renewal.decisionDeadline, style = MaterialTheme.typography.bodySmall)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.decideRenewal(renewal.id, true) }, modifier = Modifier.fillMaxWidth()) { Text("Approve") }
                        OutlinedButton(onClick = { viewModel.decideRenewal(renewal.id, false) }, modifier = Modifier.fillMaxWidth()) { Text("Deny") }
                    }
                }
            }
        }
        item { Text("Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
        state.activityNotificationsError?.let { item { Text(it, color = FolioPalette.Danger) } }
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
}

@Composable
private fun OwnerMessages(state: OwnerUiState, viewModel: OwnerViewModel) {
    val timeline = state.selectedChatTimeline
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Messages", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::refreshChatInbox) { Text("Refresh") }
            }
        }
        state.chatError?.let { item { Text(it, color = FolioPalette.Danger) } }
        items(state.chatConversations, key = { it.id }) { conversation ->
            FolioContentSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(conversation.documentTitle, fontWeight = FontWeight.SemiBold)
                    Text(conversation.recipientLabel, color = FolioPalette.SecondaryInk)
                    Text(conversation.lastMessage?.body ?: "No message preview", maxLines = 2, color = FolioPalette.SecondaryInk)
                    TextButton(onClick = { viewModel.openChatConversation(conversation.id) }) { Text("Open conversation") }
                }
            }
        }
        if (timeline != null) {
            item { Text("Conversation", style = MaterialTheme.typography.titleLarge) }
            items(timeline.messages, key = { it.id }) { message ->
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(message.senderLabel, fontWeight = FontWeight.SemiBold)
                        Text(message.body)
                        Text(message.moderationStatus, style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
                    }
                }
            }
            items(timeline.requests.filter { it.status == "pending" }, key = { it.id }) { request ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.decideChatRequest(request.id, true) }, modifier = Modifier.fillMaxWidth()) { Text("Accept") }
                    OutlinedButton(onClick = { viewModel.decideChatRequest(request.id, false) }, modifier = Modifier.fillMaxWidth()) { Text("Reject") }
                }
            }
            item {
                var draft by rememberSaveable { mutableStateOf("") }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Write a message") },
                    )
                    Button(
                        onClick = {
                            viewModel.sendChatMessage(draft)
                            draft = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = draft.isNotBlank() && !state.isChatBusy,
                    ) { Text("Send") }
                }
            }
        }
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
    val allDevices = state.documents.flatMap { document -> document.boundDevices.map { document to it } }
    val pendingDevice = allDevices.firstOrNull {
        it.second.deviceId == pendingDeviceId && it.first.documentId == pendingDocumentId
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Devices & security", style = MaterialTheme.typography.headlineSmall) }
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
                    }
                }
            }
        }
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
                    state.errorBanner?.let { Text(it, color = FolioPalette.Danger) }
                    state.statusBanner?.let { Text(it, color = FolioPalette.Success) }
                }
            }
        }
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
            else -> if (device.isGlobalDeviceBanned) "Remove global device ban?" else "Ban this device key?"
        }
        val dialogMessage = when (pendingAction) {
            "revoke" -> "This revokes access to " + document.title + " on " + device.deviceLabel + ". A fresh Owner-issued grant will be required."
            "grant" -> "This changes the document-specific ban for " + document.title + ". It does not change other document grants."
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
                            else -> Unit
                        }
                        pendingDeviceId = null
                        pendingDocumentId = null
                        pendingAction = null
                    },
                    enabled = !state.isBusy,
                ) {
                    Text(
                        when (pendingAction) {
                            "revoke" -> "Revoke grant"
                            "grant" -> if (device.isDocumentBanned) "Remove ban" else "Ban grant"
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
            area != RecipientArea.LIBRARY -> area = RecipientArea.LIBRARY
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
    FolioAtmosphere(scene = FolioNatureScene.WORKSPACE, photoAlpha = 0.18f) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val expanded = maxWidth >= 840.dp || separatingFold != null
            val showRail = maxWidth >= 840.dp && separatingFold == null
            Row(Modifier.fillMaxSize()) {
                if (showRail) {
                    Column(Modifier.width(180.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("RECIPIENT", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
                        RecipientArea.entries.forEach { item ->
                            FilterChip(selected = area == item, onClick = { area = item }, label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) })
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxSize()) {
                    WorkspaceHeader("Recipient vault", onExit)
                    if (!showRail) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RecipientArea.entries.forEach { item ->
                                FilterChip(selected = area == item, onClick = { area = item }, label = { Text(item.name.lowercase().replaceFirstChar(Char::uppercase)) })
                            }
                        }
                    }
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
            }
        }
    }
}

@Composable
private fun RecipientPreparationSurface(
    state: RecipientUiState,
    onContinueLater: () -> Unit,
    onRetry: () -> Unit,
) {
    FolioAtmosphere(scene = FolioNatureScene.WORKSPACE, photoAlpha = 0.12f) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val horizontalPadding = if (maxWidth >= 700.dp) 64.dp else 22.dp
            FolioGlassSurface(Modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    OpalVaultPortal(cameraProgress = 1f)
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
private fun VaultOpeningAssembly(progress: Float) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(236.dp),
        contentAlignment = Alignment.Center,
    ) {
        val shellWidth = (maxWidth * 0.74f).coerceAtMost(300.dp)
        val shellHeight = shellWidth * 0.82f
        val panelWidth = shellWidth / 2f
        Box(
            Modifier.size(shellWidth, shellHeight)
                .shadow(22.dp, RoundedCornerShape(34.dp))
                .clip(RoundedCornerShape(34.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFFE9F0F2), Color(0xFFB9D2DB), Color(0xFFEDE4EA))),
                )
                .border(
                    1.5.dp,
                    Brush.linearGradient(listOf(Color.White, Color(0xFFB9D5DE), Color.White)),
                    RoundedCornerShape(34.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(shellWidth * 0.42f)
                    .background(
                        Brush.radialGradient(listOf(Color(0xFFE9F8FA), Color(0xFF79AFC2), Color(0xFF294F6A))),
                        CircleShape,
                    )
                    .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.graphicsLayer { rotationY = 540f * progress }) {
                    CoreGlyph(size = shellWidth * 0.25f)
                }
            }
            Box(
                Modifier.align(Alignment.CenterStart)
                    .width(panelWidth)
                    .fillMaxHeight(0.86f)
                    .graphicsLayer {
                        rotationY = -76f * progress
                        translationX = -panelWidth.toPx() * 0.72f * progress
                        cameraDistance = 16f * density
                    }
                    .background(
                        Brush.linearGradient(listOf(Color(0xFFF8F3F5), Color(0xFFD4E3E9), Color(0xFFE6D9E2))),
                        RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                    )
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.92f),
                        RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                    ),
            ) {
                Box(Modifier.align(Alignment.Center).size(12.dp).background(Color(0xFFE2C17A), CircleShape))
            }
            Box(
                Modifier.align(Alignment.CenterEnd)
                    .width(panelWidth)
                    .fillMaxHeight(0.86f)
                    .graphicsLayer {
                        rotationY = 76f * progress
                        translationX = panelWidth.toPx() * 0.72f * progress
                        cameraDistance = 16f * density
                    }
                    .background(
                        Brush.linearGradient(listOf(Color(0xFFE6D9E2), Color(0xFFD4E3E9), Color(0xFFF8F3F5))),
                        RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 26.dp, bottomEnd = 26.dp),
                    )
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.92f),
                        RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 26.dp, bottomEnd = 26.dp),
                    ),
            ) {
                Box(Modifier.align(Alignment.Center).size(12.dp).background(Color(0xFFE2C17A), CircleShape))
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
        if (motionEnabled) rotation.animateTo(360f, animationSpec = tween(1_650))
        else rotation.snapTo(360f)
        if (motionEnabled) delay(250L) else delay(80L)
        completeReveal()
    }
    FolioAtmosphere(scene = FolioNatureScene.WORKSPACE, photoAlpha = 0.14f) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("ACCESS VERIFIED", style = MaterialTheme.typography.labelLarge, color = FolioPalette.CoreBlue, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            VaultOpeningAssembly(progress = (rotation.value / 360f).coerceIn(0f, 1f))
            Spacer(Modifier.height(24.dp))
            Text(binding?.documentTitle ?: "Protected document", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(binding?.recipientLabel ?: "Recipient", color = FolioPalette.SecondaryInk)
            Spacer(Modifier.height(18.dp))
            FolioGlassSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Vault authorization code", style = MaterialTheme.typography.labelMedium, color = FolioPalette.SecondaryInk)
                    Text(code, style = MaterialTheme.typography.headlineMedium, color = FolioPalette.CoreBlueDeep, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(20.dp))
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Your documents", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text("Each item is an independent protected grant on this device.", color = FolioPalette.SecondaryInk)
                }
                TextButton(onClick = viewModel::addAnotherDocument) { Text("Add document") }
            }
        }
        items(bindings, key = { it.deviceId }) { binding ->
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
        state.preparationError?.let { error -> item { Text(error, color = FolioPalette.Danger) } }
        state.errorBanner?.let { error -> item { Text(error, color = FolioPalette.Danger) } }
        state.statusBanner?.let { status -> item { Text(status, color = FolioPalette.Success) } }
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
                        if (isTokenActive) "An access token is currently active in memory."
                        else "No active access token is currently held in memory.",
                        color = if (isTokenActive) FolioPalette.Success else FolioPalette.Warning,
                    )
                    DetailLine("Token expiry", if (tokenExpiresAtEpochSec > 0L) formatEpochSeconds(tokenExpiresAtEpochSec) else "Not available")
                    Text(
                        "After the 24-hour access window expires, request renewal here. The Owner must approve the renewal before access is restored.",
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
                ) { Text("Refresh device access") }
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
    val selectedBinding = bindings.firstOrNull { it.deviceId == selectedBindingId } ?: bindings.firstOrNull()
    LaunchedEffect(selectedBinding?.deviceId) {
        selectedBinding?.let(viewModel::loadChatTimeline)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Messages", style = MaterialTheme.typography.headlineSmall) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bindings.forEach { binding ->
                    FilterChip(
                        selected = selectedBinding?.deviceId == binding.deviceId,
                        onClick = { selectedBindingId = binding.deviceId },
                        label = { Text(binding.documentTitle, maxLines = 1) },
                    )
                }
            }
        }
        state.chatError?.let { item { Text(it, color = FolioPalette.Danger) } }
        state.chatStatus?.let { item { Text(it, color = FolioPalette.Success) } }
        state.chatTimeline?.let { timeline ->
            items(timeline.messages, key = { it.id }) { message ->
                FolioContentSurface(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(message.senderLabel, fontWeight = FontWeight.SemiBold)
                        Text(message.body)
                        Text(message.moderationStatus, style = MaterialTheme.typography.labelSmall, color = FolioPalette.MutedInk)
                    }
                }
            }
            items(timeline.requests.filter { it.status == "pending" }, key = { it.id }) { request ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { selectedBinding?.let { viewModel.decideChatRequest(it, request.id, true) } }, modifier = Modifier.fillMaxWidth()) { Text("Accept") }
                    OutlinedButton(onClick = { selectedBinding?.let { viewModel.decideChatRequest(it, request.id, false) } }, modifier = Modifier.fillMaxWidth()) { Text("Reject") }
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
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.startChatRequest(selectedBinding, draft)
                                    draft = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = draft.isNotBlank() && !state.isChatBusy,
                            ) { Text("Request chat") }
                            Button(
                                onClick = {
                                    viewModel.sendChatMessage(selectedBinding, draft)
                                    draft = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = draft.isNotBlank() && state.chatTimeline != null && !state.isChatBusy,
                            ) { Text("Send") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProtectedReaderSurface(
    state: RecipientUiState,
    motionEnabled: Boolean,
    onClose: () -> Unit,
    onRequestPage: (Int) -> Unit,
    onVisiblePage: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
) {
    BackHandler(enabled = true, onBack = onClose)
    val viewer = state.viewer
    val isDarkAppearance = MaterialTheme.colorScheme.background == FolioPalette.Pearl
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index?.plus(1) }
            .distinctUntilChanged()
            .collect { page -> if (page != null) onVisiblePage(page) }
    }
    var lampLowered by rememberSaveable { mutableStateOf(false) }
    var bedtimeMode by rememberSaveable { mutableStateOf(false) }
    var breakReminderMinutes by rememberSaveable { mutableStateOf(0) }
    var breakElapsedMinutes by rememberSaveable { mutableStateOf(0) }
    var showBreakReminder by rememberSaveable { mutableStateOf(false) }
    val lampDrop by animateDpAsState(
        if (lampLowered) 46.dp else 8.dp,
        animationSpec = tween(if (motionEnabled) 420 else 0),
        label = "lamp-cable",
    )
    val lampGlow by animateFloatAsState(
        if (lampLowered) 0.24f else 0.04f,
        animationSpec = tween(if (motionEnabled) 420 else 0),
        label = "lamp-glow",
    )

    LaunchedEffect(breakReminderMinutes, viewer.isPrivacyVeilActive, showBreakReminder) {
        if (breakReminderMinutes <= 0 || showBreakReminder) {
            breakElapsedMinutes = 0
        } else {
            while (breakElapsedMinutes < breakReminderMinutes && !showBreakReminder) {
                delay(60_000L)
                if (!viewer.isPrivacyVeilActive) {
                    breakElapsedMinutes += 1
                    if (breakElapsedMinutes >= breakReminderMinutes) showBreakReminder = true
                }
            }
        }
    }

    FolioAtmosphere {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Close protected reader") }
                Column(Modifier.weight(1f)) {
                    Text(viewer.documentBinding?.documentTitle ?: "Protected document", fontWeight = FontWeight.SemiBold)
                    Text("Page " + viewer.currentPage + " of " + viewer.totalPages, style = MaterialTheme.typography.labelSmall, color = FolioPalette.SecondaryInk)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { lampLowered = !lampLowered }) {
                        Icon(Icons.Outlined.Lightbulb, contentDescription = if (lampLowered) "Retract reading lamp" else "Lower reading lamp", tint = if (lampLowered) FolioPalette.Warning else FolioPalette.SecondaryInk)
                    }
                    TextButton(onClick = { bedtimeMode = !bedtimeMode }) { Text(if (bedtimeMode) "Day" else "Bedtime") }
                    LampAssembly(cableHeight = lampDrop, isLowered = lampLowered)
                }
                TextButton(onClick = { onRequestPage(viewer.currentPage) }) { Text("Retry") }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = breakReminderMinutes == 0,
                    onClick = {
                        breakReminderMinutes = 0
                        breakElapsedMinutes = 0
                        showBreakReminder = false
                    },
                    label = { Text("Breaks off") },
                )
                listOf(20, 30, 45, 60).forEach { minutes ->
                    FilterChip(
                        selected = breakReminderMinutes == minutes,
                        onClick = {
                            breakReminderMinutes = minutes
                            breakElapsedMinutes = 0
                            showBreakReminder = false
                        },
                        label = { Text("${minutes} min") },
                    )
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            if (isDarkAppearance) Color(0xFFB98A55).copy(alpha = lampGlow * 0.65f)
                            else Color(0xFFFFE7B8).copy(alpha = lampGlow),
                            when {
                                isDarkAppearance && bedtimeMode -> Color(0xFF1B1A19)
                                isDarkAppearance -> Color(0xFF10181E)
                                bedtimeMode -> Color(0xFFF0E7D8)
                                else -> Color(0xFFE8E5E0)
                            },
                        ),
                    ),
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items((1..viewer.totalPages.coerceAtLeast(1)).toList(), key = { it }) { page ->
                    ProtectedPage(page, viewer.pageBitmaps[page], viewer.pageErrors[page], page in viewer.loadingPages, { onRequestPage(page) }, { onRetryPage(page) })
                }
            }
        }
        if (viewer.isPrivacyVeilActive) {
            Box(Modifier.fillMaxSize().background(FolioPalette.Scrim), contentAlignment = Alignment.Center) {
                FolioGlassSurface(Modifier.padding(24.dp)) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = FolioPalette.CoreBlue, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Protected reading paused", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("The document is hidden while FolioVault is inactive.", color = FolioPalette.SecondaryInk)
                    }
                }
            }
        }
    }
    if (showBreakReminder) {
        AlertDialog(
            onDismissRequest = {
                showBreakReminder = false
                breakElapsedMinutes = 0
            },
            title = { Text("A short reading break?") },
            text = { Text("You have been reading for about $breakReminderMinutes minutes. Take a moment away from the screen whenever you are ready.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBreakReminder = false
                        breakElapsedMinutes = 0
                    },
                ) { Text("Continue reading") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBreakReminder = false
                        breakElapsedMinutes = 0
                    },
                ) { Text("Remind me later") }
            },
        )
    }
}
@Composable
private fun LampAssembly(cableHeight: androidx.compose.ui.unit.Dp, isLowered: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(2.dp).height(cableHeight).background(FolioPalette.SecondaryInk.copy(alpha = 0.55f)))
        Box(
            Modifier.size(if (isLowered) 30.dp else 22.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color(0xFFFFF2D6), FolioPalette.Warning.copy(alpha = 0.72f)),
                    ),
                    CircleShape,
                ),
        )
    }
}

@Composable
private fun ProtectedPage(page: Int, bitmap: android.graphics.Bitmap?, error: String?, isLoading: Boolean, onRequest: () -> Unit, onRetry: () -> Unit) {
    var zoom by rememberSaveable(page) { mutableStateOf(1f) }
    var panX by rememberSaveable(page) { mutableStateOf(0f) }
    var panY by rememberSaveable(page) { mutableStateOf(0f) }
    var pageSize by remember(page) { mutableStateOf(IntSize.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
        zoom = nextZoom
        val maxX = pageSize.width * (nextZoom - 1f) / 2f
        val maxY = pageSize.height * (nextZoom - 1f) / 2f
        panX = (panX + panChange.x).coerceIn(-maxX, maxX)
        panY = (panY + panChange.y).coerceIn(-maxY, maxY)
    }
    LaunchedEffect(page) { onRequest() }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        when {
            bitmap != null -> {
                Image(
                    bitmap.asImageBitmap(),
                    contentDescription = "Protected PDF page $page, zoom ${(zoom * 100).roundToInt()} percent",
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .heightIn(min = 240.dp)
                        .onSizeChanged { pageSize = it }
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panX
                            translationY = panY
                        }
                        .transformable(transformState),
                    contentScale = ContentScale.FillWidth,
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Page $page", color = FolioPalette.SecondaryInk)
                    TextButton(
                        onClick = {
                            val nextZoom = (zoom / 1.25f).coerceAtLeast(1f)
                            zoom = nextZoom
                            val maxX = pageSize.width * (nextZoom - 1f) / 2f
                            val maxY = pageSize.height * (nextZoom - 1f) / 2f
                            panX = panX.coerceIn(-maxX, maxX)
                            panY = panY.coerceIn(-maxY, maxY)
                        },
                    ) { Text("−") }
                    Text("${(zoom * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(4f) }) { Text("+") }
                    TextButton(onClick = { zoom = 1f; panX = 0f; panY = 0f }) { Text("Fit") }
                }
            }
            error != null -> Column(
                Modifier.fillMaxWidth().heightIn(min = 220.dp).background(FolioPalette.Porcelain).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Page $page could not be loaded", fontWeight = FontWeight.SemiBold)
                Text(error, color = FolioPalette.SecondaryInk)
                TextButton(onClick = onRetry) { Text("Retry page") }
            }
            else -> Column(
                Modifier.fillMaxWidth().heightIn(min = 240.dp).background(FolioPalette.Porcelain).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(8.dp))
                Text(if (isLoading) "Loading page $page" else "Preparing page $page", color = FolioPalette.SecondaryInk)
            }
        }
    }
}
@Composable
private fun OpalVaultPortal(cameraProgress: Float) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(280.dp)
            .semantics { contentDescription = "Milky Opal vault portal" },
        contentAlignment = Alignment.Center,
    ) {
        val shellWidth = (maxWidth * 0.82f).coerceAtMost(320.dp)
        val shellHeight = shellWidth * 0.876f
        val scale = shellWidth / 258.dp
        val corner = 42.dp * scale
        Box(
            Modifier.size(shellWidth * 1.26f)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x99B9DCE7), Color(0x55D8CBE0), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            Modifier.size(shellWidth, shellHeight)
                .graphicsLayer {
                    rotationX = 19f - 10f * cameraProgress
                    rotationY = -25f + 25f * cameraProgress
                    rotationZ = -3f + 3f * cameraProgress
                    scaleX = 0.64f + 0.36f * cameraProgress
                    scaleY = 0.64f + 0.36f * cameraProgress
                    cameraDistance = 17f * density
                    shadowElevation = (24.dp * scale).toPx()
                }
                .shadow(22.dp * scale, RoundedCornerShape(corner))
                .clip(RoundedCornerShape(corner))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFF7F1F4), Color(0xFFDDEAF0), Color(0xFFF8E9EA), Color(0xFFE5E1F0)),
                    ),
                )
                .border(
                    1.5.dp * scale,
                    Brush.linearGradient(listOf(Color.White, Color(0xFFB8D5E0), Color.White, Color(0xFFD9C6DB))),
                    RoundedCornerShape(corner),
                ),
        ) {
            Box(
                Modifier.fillMaxSize().padding(11.dp * scale)
                    .border(
                        1.dp * scale,
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), Color(0xFF9EBFCE), Color.White.copy(alpha = 0.8f))),
                        RoundedCornerShape(34.dp * scale),
                    ),
            )
            Box(
                Modifier.align(Alignment.Center).size(shellWidth * 0.574f)
                    .background(
                        Brush.radialGradient(listOf(Color(0xFFEAF8FA), Color(0xFF9DC8D8), Color(0xFF4F819D))),
                        CircleShape,
                    )
                    .border(3.dp * scale, Color.White.copy(alpha = 0.82f), CircleShape),
            )
            Box(
                Modifier.align(Alignment.Center).size(shellWidth * 0.349f)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF315E7A), Color(0xFF79B4C5), Color(0xFF244E6B))),
                        RoundedCornerShape(24.dp * scale),
                    )
                    .border(1.5.dp * scale, Color.White.copy(alpha = 0.86f), RoundedCornerShape(24.dp * scale)),
                contentAlignment = Alignment.Center,
            ) {
                CoreGlyph(size = shellWidth * 0.28f)
            }
            Box(Modifier.align(Alignment.CenterStart).padding(start = 14.dp * scale).width(28.dp * scale).height(2.dp * scale).background(Color.White.copy(alpha = 0.9f)))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 14.dp * scale).width(28.dp * scale).height(2.dp * scale).background(Color.White.copy(alpha = 0.9f)))
            Box(Modifier.align(Alignment.TopCenter).padding(top = 14.dp * scale).width(2.dp * scale).height(24.dp * scale).background(Color.White.copy(alpha = 0.86f)))
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp * scale).width(2.dp * scale).height(24.dp * scale).background(Color.White.copy(alpha = 0.86f)))
        }
    }
}

@Composable
private fun CoreGlyph(size: androidx.compose.ui.unit.Dp = 72.dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        drawRoundRect(
            brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(FolioPalette.CoreBlueDeep, FolioPalette.CoreCyan)),
            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.16f, size.height * 0.16f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.68f, size.height * 0.68f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.12f),
        )
        drawCircle(Color(0xFFDBEFF3), radius = size.minDimension * 0.18f, center = center)
        drawCircle(FolioPalette.CoreBlueDeep, radius = size.minDimension * 0.08f, center = center)
        drawLine(Color.White.copy(alpha = 0.82f), androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.02f), androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.16f), strokeWidth = 2.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.82f), androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.84f), androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.98f), strokeWidth = 2.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.82f), androidx.compose.ui.geometry.Offset(size.width * 0.02f, size.height * 0.5f), androidx.compose.ui.geometry.Offset(size.width * 0.16f, size.height * 0.5f), strokeWidth = 2.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.82f), androidx.compose.ui.geometry.Offset(size.width * 0.84f, size.height * 0.5f), androidx.compose.ui.geometry.Offset(size.width * 0.98f, size.height * 0.5f), strokeWidth = 2.dp.toPx())
    }
}

@Composable
private fun WorkspaceHeader(title: String, onExit: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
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
