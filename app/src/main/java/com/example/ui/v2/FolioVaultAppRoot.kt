package com.example.ui.v2

import android.content.ClipData
import android.animation.ValueAnimator
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateTopPadding
import androidx.compose.foundation.layout.calculateBottomPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.horizontalScroll
import androidx.compose.foundation.layout.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.window.layout.FoldingFeature
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatConversationItemDto
import com.example.data.ChatTimelineResponseDto
import com.example.data.DeviceSummaryDto
import com.example.data.OwnerDocumentItemDto
import com.example.security.PersistedDeviceBinding
import com.example.security.KeySecurityLevel
import com.example.ui.viewmodel.BoundGrantState
import com.example.ui.viewmodel.OwnerUiState
import com.example.ui.viewmodel.OwnerViewModel
import com.example.ui.viewmodel.RecipientScreenState
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import java.text.DateFormat
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.viewmodel.ViewerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BANFF_LAKE_BACKGROUND =
    "https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82"

private const val MISTY_FOREST_BACKGROUND =
    "https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82"

private data class FolioBookPaneMetricsV2(
    val leftPaneWidth: Dp,
    val hingeGutter: Dp,
    val rightPaneWidth: Dp,
)

/**
 * Places the two app panes on the two sides of the actual separating vertical fold.
 * FoldingFeature bounds are in window pixels; the root workspace is inset by safeDrawing.
 */
@Composable
private fun rememberBookPaneMetricsV2(
    foldInfo: FolioFoldInfo?,
    availableWidth: Dp,
): FolioBookPaneMetricsV2? {
    if (foldInfo?.orientation != FoldingFeature.Orientation.VERTICAL) return null
    val safeLeft = WindowInsets.safeDrawing
        .asPaddingValues()
        .calculateStartPadding(LayoutDirection.Ltr)
    val left = (foldInfo.hingeLeft - safeLeft).coerceAtLeast(0.dp)
    val right = (foldInfo.hingeRight - safeLeft).coerceAtLeast(left)
    val gutter = (right - left).coerceAtLeast(16.dp)
    val remainingRight = availableWidth - right.coerceAtLeast(left + gutter)

    // Keep both panels useful in a resizable or split-screen app window.
    if (left < 160.dp || remainingRight < 240.dp) return null
    return FolioBookPaneMetricsV2(
        leftPaneWidth = left,
        hingeGutter = gutter,
        rightPaneWidth = remainingRight,
    )
}

@Composable
private fun FoldContextPaneV2(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    footer: String = "Private by design · Server-authorized access",
) {
    Column(
        modifier
            .fillMaxHeight()
            .background(Color(0xFFF7F7F3))
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "FOLIOVAULT",
            color = FolioVaultPalette.CobaltDeep,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(title, style = MaterialTheme.typography.headlineMedium, color = FolioVaultPalette.Ink)
        Text(body, color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Divider(color = FolioVaultPalette.Line)
        Text(footer, color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.labelSmall)
    }
}

private data class FolioTabletopPaneMetricsV2(
    val topPaneHeight: Dp,
    val hingeGutter: Dp,
    val bottomPaneHeight: Dp,
)

/**
 * Maps the real horizontal separating hinge into the app's safe-drawing coordinate space.
 * The upper area is reserved for viewing/context; the lower area hosts interactive controls.
 */
@Composable
private fun rememberTabletopPaneMetricsV2(
    foldInfo: FolioFoldInfo?,
    availableHeight: Dp,
): FolioTabletopPaneMetricsV2? {
    if (foldInfo?.orientation != FoldingFeature.Orientation.HORIZONTAL) return null
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val safeTop = safeInsets.calculateTopPadding()
    val top = (foldInfo.hingeTop - safeTop).coerceAtLeast(0.dp)
    val bottomStart = (foldInfo.hingeBottom - safeTop).coerceAtLeast(top)
    val gutter = (bottomStart - top).coerceAtLeast(16.dp)
    val bottom = availableHeight - bottomStart

    // Keep a useful document/view area above and a practical control area below.
    if (top < 180.dp || bottom < 180.dp) return null
    return FolioTabletopPaneMetricsV2(
        topPaneHeight = top,
        hingeGutter = gutter,
        bottomPaneHeight = bottom,
    )
}

@Composable
private fun FoldTabletopLayoutV2(
    metrics: FolioTabletopPaneMetricsV2,
    topPane: @Composable () -> Unit,
    bottomPane: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(metrics.topPaneHeight),
        ) { topPane() }
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(metrics.hingeGutter)
                .background(Color(0xFFE7E8E4)),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(metrics.bottomPaneHeight),
        ) { bottomPane() }
    }
}

@Composable
private fun <T> TabletopAreaNavigationV2(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
) where T : Enum<T> {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val label = when (item) {
                is OwnerArea -> item.label
                is RecipientArea -> item.label
                else -> item.name
            }
            val active = item == selected
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onSelect(item) },
                    ),
                shape = RoundedCornerShape(16.dp),
                color = if (active) Color.White else Color.White.copy(alpha = 0.56f),
                border = if (active) {
                    androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.Cobalt.copy(alpha = 0.34f))
                } else {
                    androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.Line)
                },
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        imageVector = areaIconV2(item),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (active) FolioVaultPalette.CobaltDeep else FolioVaultPalette.InkMuted,
                    )
                    Text(
                        label,
                        color = if (active) FolioVaultPalette.CobaltDeep else FolioVaultPalette.InkMuted,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoldPaneHeaderV2(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .heightIn(min = 60.dp)
            .border(1.dp, Color.White.copy(alpha = 0.90f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFDFCF9).copy(alpha = 0.90f),
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = FolioVaultPalette.Ink,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FoldSinglePaneV2(
    metrics: FolioBookPaneMetricsV2,
    title: String,
    body: String,
    content: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        FoldContextPaneV2(
            title = title,
            body = body,
            modifier = Modifier.width(metrics.leftPaneWidth),
        )
        Spacer(
            Modifier
                .width(metrics.hingeGutter)
                .fillMaxHeight()
                .background(Color(0xFFE7E8E4)),
        )
        Box(Modifier.width(metrics.rightPaneWidth).fillMaxHeight()) { content() }
    }
}

private fun vaultCameraDistanceV2(aspectRatio: Float): Float = when {
    aspectRatio < 0.58f -> 8.4f
    aspectRatio < 0.82f -> 7.6f
    aspectRatio < 1.15f -> 6.9f
    else -> 6.1f
}

private enum class OwnerArea(val label: String) {
    OVERVIEW("Overview"),
    DOCUMENTS("Documents"),
    DEVICES("Devices"),
    MESSAGES("Messages"),
    SECURITY("Security"),
    PROFILE("Profile"),
}

private enum class RecipientArea(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    MESSAGES("Messages"),
    PROFILE("Profile"),
}

/**
 * Entire presentation root for the fresh UI. This file is deliberately isolated
 * under ui.v2; no deleted screen or old visual component is used as a template.
 */
@Composable
fun FolioVaultAppRoot(
    ownerState: OwnerUiState,
    recipientState: RecipientUiState,
    ownerViewModel: OwnerViewModel,
    recipientViewModel: RecipientViewModel,
) {
    var entry by rememberSaveable { mutableStateOf("welcome") }
    var ownerArea by rememberSaveable { mutableStateOf(OwnerArea.OVERVIEW.name) }
    var recipientArea by rememberSaveable { mutableStateOf(RecipientArea.HOME.name) }
    var selectedOwnerDocumentId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRecipientDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var closeReaderRequested by rememberSaveable { mutableStateOf(false) }
    var showOwnerReveal by rememberSaveable { mutableStateOf(false) }
    var showRecipientReveal by rememberSaveable { mutableStateOf(false) }
    val ownerAuthorizationConfirmed = ownerState.isAuthenticated &&
        ownerState.hasLoadedDocuments &&
        !ownerState.isLoadingDocuments &&
        ownerState.documentsLoadError == null
    val recipientActivationConfirmed = recipientState.activationRevealPending

    LaunchedEffect(entry, ownerAuthorizationConfirmed) {
        showOwnerReveal = entry == "owner" && ownerAuthorizationConfirmed
    }
    LaunchedEffect(entry, recipientActivationConfirmed) {
        showRecipientReveal = entry == "recipient" && recipientActivationConfirmed
    }

    LaunchedEffect(recipientState.viewer.isOpen) {
        if (!recipientState.viewer.isOpen) closeReaderRequested = false
    }
    val foldInfo = rememberFolioFoldInfo()
    val bindings = (recipientState.screenState as? RecipientScreenState.BoundVault)
        ?.grants?.bindings.orEmpty()
    val selectedBinding = bindings.firstOrNull { it.deviceId == selectedRecipientDeviceId }
        ?: bindings.firstOrNull()

    BackHandler(enabled = entry != "welcome" || recipientState.viewer.isOpen) {
        when {
            recipientState.viewer.isOpen -> closeReaderRequested = true
            entry == "owner" && selectedOwnerDocumentId != null -> {
                selectedOwnerDocumentId = null
            }
            entry == "owner" -> {
                ownerViewModel.updatePassphrase("")
                ownerViewModel.setSensitiveCredentialInputPresent(false)
                ownerViewModel.dismissGeneratedCode()
                entry = "welcome"
            }
            entry == "recipient" -> {
                recipientViewModel.updateActivationCode("")
                recipientViewModel.cancelAddingDocument()
                recipientViewModel.clearChatState()
                recipientViewModel.consumeActivationReveal()
                entry = "welcome"
            }
            else -> entry = "welcome"
        }
    }

    FolioVaultAtmosphere {
        if (!recipientState.viewer.isOpen) {
            val sceneUrl = if (entry == "welcome") BANFF_LAKE_BACKGROUND else MISTY_FOREST_BACKGROUND
            AsyncImage(
                model = sceneUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    alpha = if (entry == "welcome") 0.54f else 0.20f
                },
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colors = if (entry == "welcome") {
                            listOf(
                                Color(0xFFF8FAFC).copy(alpha = 0.48f),
                                Color(0xFFF8F7F3).copy(alpha = 0.64f),
                                Color(0xFFF8F7F3).copy(alpha = 0.82f),
                            )
                        } else {
                            listOf(
                                Color(0xFFF8F7F3).copy(alpha = 0.72f),
                                Color(0xFFF8F7F3).copy(alpha = 0.88f),
                                Color(0xFFF8F7F3).copy(alpha = 0.94f),
                            )
                        },
                    ),
                ),
            )
            FolioVaultAtmosphereDetails(Modifier.fillMaxSize())
        }

        Box(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues())) {
            if (recipientState.viewer.isOpen) {
                ProtectedReaderV2(
                    foldInfo = foldInfo,
                    viewer = recipientState.viewer,
                    closeRequested = closeReaderRequested,
                    onRequestClose = { closeReaderRequested = true },
                    onClosed = recipientViewModel::closeProtectedViewer,
                    onRequestPage = recipientViewModel::requestViewerPage,
                    onMarkPageVisible = recipientViewModel::markViewerPageVisible,
                    onRetryPage = recipientViewModel::retryViewerPage,
                )
            } else {
                when (entry) {
                    "owner" -> {
                        if (showOwnerReveal) {
                            VaultAuthorizationRevealV2(
                                label = "Owner access verified",
                                detail = "The vault session is authenticated. Opening your protected workspace.",
                                onComplete = { showOwnerReveal = false },
                            )
                        } else {
                            OwnerWorkspaceV2(
                                state = ownerState,
                                viewModel = ownerViewModel,
                                foldInfo = foldInfo,
                                selectedArea = ownerArea,
                                onAreaChange = { ownerArea = it.name },
                                selectedDocumentId = selectedOwnerDocumentId,
                                onDocumentSelect = { selectedOwnerDocumentId = it },
                                onBack = {
                                    ownerViewModel.updatePassphrase("")
                                    ownerViewModel.setSensitiveCredentialInputPresent(false)
                                    ownerViewModel.dismissGeneratedCode()
                                    entry = "welcome"
                                },
                            )
                        }
                    }
                    "recipient" -> {
                        if (showRecipientReveal) {
                            VaultAuthorizationRevealV2(
                                label = "Device access verified",
                                detail = "The server confirmed this device's document grants.",
                                onComplete = {
                                    showRecipientReveal = false
                                    recipientViewModel.consumeActivationReveal()
                                },
                            )
                        } else {
                            RecipientWorkspaceV2(
                                state = recipientState,
                                viewModel = recipientViewModel,
                                foldInfo = foldInfo,
                                selectedArea = recipientArea,
                                onAreaChange = { recipientArea = it.name },
                                selectedDeviceId = selectedBinding?.deviceId,
                                onDeviceSelect = { selectedRecipientDeviceId = it },
                                onBack = {
                                    recipientViewModel.updateActivationCode("")
                                    recipientViewModel.cancelAddingDocument()
                                    recipientViewModel.clearChatState()
                                    recipientViewModel.consumeActivationReveal()
                                    entry = "welcome"
                                },
                            )
                        }
                    }
                    else -> VaultWelcomeV2(
                        onOwner = {
                            entry = "owner"
                            ownerArea = OwnerArea.OVERVIEW.name
                        },
                        onRecipient = {
                            entry = "recipient"
                            recipientArea = RecipientArea.HOME.name
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultWelcomeV2(
    onOwner: () -> Unit,
    onRecipient: () -> Unit,
) {
    val context = LocalContext.current
    val cameraApproach = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (areSystemAnimationsEnabled(context)) {
            cameraApproach.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 2600,
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            cameraApproach.snapTo(1f)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val aspectRatio = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
        val cameraDistance = vaultCameraDistanceV2(aspectRatio)
        Box(Modifier.fillMaxSize()) {
        // Full-window, alpha-blended Filament viewport. The portal is a real 3D scene;
        // the Compose surface below remains legible above the photographic atmosphere.
        FolioVault3DPortalV2(
            progress = 0f,
            cameraApproach = cameraApproach.value,
            cameraDistance = cameraDistance,
            modifier = Modifier.fillMaxSize(),
            allowOrbit = cameraApproach.value >= 0.995f,
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.08f),
                        0.42f to FolioVaultPalette.Pearl.copy(alpha = 0.10f),
                        1f to FolioVaultPalette.Pearl.copy(alpha = 0.82f),
                    ),
                ),
        )
        Text(
            "A PRIVATE SPACE FOR YOUR DOCUMENTS",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 22.dp, start = 18.dp, end = 18.dp),
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.6.sp,
            color = FolioVaultPalette.InkMuted,
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                "FolioVault",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                color = FolioVaultPalette.Ink,
            )
            Text(
                "A quieter space for protected documents.",
                color = FolioVaultPalette.InkMuted,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            OpalGlassPanel(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Choose your workspace", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Button(onClick = onOwner, modifier = Modifier.fillMaxWidth()) {
                        Text("Owner workspace")
                    }
                    OutlinedButton(onClick = onRecipient, modifier = Modifier.fillMaxWidth()) {
                        Text("Recipient access")
                    }
                }
            }
            Text(
                "Private by design · Access follows verified authorization",
                color = FolioVaultPalette.InkMuted,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        }
    }
}

@Composable
private fun VaultAuthorizationRevealV2(
    label: String,
    detail: String,
    onComplete: () -> Unit,
) {
    val context = LocalContext.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val animationsEnabled = areSystemAnimationsEnabled(context)
        if (animationsEnabled) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 2800
                    0f at 0
                    0.42f at 980 using FastOutSlowInEasing
                    0.46f at 1220
                    0.46f at 1420
                    1f at 2800 using FastOutSlowInEasing
                },
            )
            // Hold the fully open door briefly before transferring to the workspace.
            delay(360)
        } else {
            progress.snapTo(1f)
        }
        onComplete()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val aspectRatio = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
        val cameraDistance = vaultCameraDistanceV2(aspectRatio)
        Box(Modifier.fillMaxSize()) {
        FolioVault3DPortalV2(
            progress = progress.value,
            cameraApproach = 1f,
            cameraDistance = cameraDistance,
            modifier = Modifier.fillMaxSize(),
            allowOrbit = false,
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.02f),
                        0.66f to FolioVaultPalette.Pearl.copy(alpha = 0.14f),
                        1f to FolioVaultPalette.Pearl.copy(alpha = 0.72f),
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "AUTHORIZATION CONFIRMED",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.5.sp,
                color = FolioVaultPalette.Success,
            )
            Text(
                label,
                style = MaterialTheme.typography.headlineMedium,
                color = FolioVaultPalette.Ink,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                detail,
                color = FolioVaultPalette.InkMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        }
    }
}

@Composable
private fun OwnerAreaContentV2(
    area: OwnerArea,
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    foldInfo: FolioFoldInfo?,
    selectedDocumentId: String?,
    onAreaChange: (OwnerArea) -> Unit,
    onDocumentSelect: (String?) -> Unit,
    onRevokeAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        when (area) {
            OwnerArea.OVERVIEW -> OwnerOverviewV2(state, viewModel, onAreaChange, onDocumentSelect)
            OwnerArea.DOCUMENTS -> OwnerDocumentsV2(
                state, viewModel, selectedDocumentId, onDocumentSelect, foldInfo,
            )
            OwnerArea.DEVICES -> OwnerDevicesV2(state, viewModel)
            OwnerArea.MESSAGES -> OwnerMessagesV2(state, viewModel, foldInfo)
            OwnerArea.SECURITY -> OwnerSecurityV2(
                state, viewModel,
                onSignOut = viewModel::signOut,
                onRevokeAll = onRevokeAll,
            )
            OwnerArea.PROFILE -> OwnerProfileV2(state)
        }
    }
}

@Composable
private fun OwnerWorkspaceV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    foldInfo: FolioFoldInfo?,
    selectedArea: String,
    onAreaChange: (OwnerArea) -> Unit,
    selectedDocumentId: String?,
    onDocumentSelect: (String?) -> Unit,
    onBack: () -> Unit,
) {
    val area = OwnerArea.values().firstOrNull { it.name == selectedArea } ?: OwnerArea.OVERVIEW
    var showSessionRevokeConfirmation by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = selectedDocumentId != null || area != OwnerArea.OVERVIEW) {
        if (selectedDocumentId != null) onDocumentSelect(null) else onAreaChange(OwnerArea.OVERVIEW)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mediumOrLarger = maxWidth >= 600.dp
        val expanded = maxWidth >= 840.dp
        val bookMetrics = rememberBookPaneMetricsV2(foldInfo, maxWidth)

        val tabletopMetrics = rememberTabletopPaneMetricsV2(foldInfo, maxHeight)
        when {
            foldInfo?.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                tabletopMetrics == null && maxHeight >= 600.dp -> {
                MessagePanelV2(
                    title = "Expand the tabletop workspace",
                    body = "The available top and bottom panels are too short for Owner navigation and the active workspace. Expand the app window to continue.",
                )
            }
            tabletopMetrics != null -> {
                FoldTabletopLayoutV2(
                    metrics = tabletopMetrics,
                    topPane = {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            WorkspaceHeaderV2(
                                title = "Owner workspace",
                                subtitle = if (state.isAuthenticated) "Secure document administration" else "Owner authorization",
                                onBack = onBack,
                                expanded = false,
                            )
                            if (state.isAuthenticated) {
                                TabletopAreaNavigationV2(
                                    items = OwnerArea.values().toList(),
                                    selected = area,
                                    onSelect = onAreaChange,
                                )
                            } else {
                                Text(
                                    "Sign in with the Owner Admin Passphrase to open the protected vault.",
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    color = FolioVaultPalette.InkMuted,
                                )
                            }
                        }
                    },
                    bottomPane = {
                        if (state.isAuthenticated) {
                            OwnerAreaContentV2(
                                area = area,
                                state = state,
                                viewModel = viewModel,
                                foldInfo = foldInfo,
                                selectedDocumentId = selectedDocumentId,
                                onAreaChange = onAreaChange,
                                onDocumentSelect = onDocumentSelect,
                                onRevokeAll = { showSessionRevokeConfirmation = true },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            OwnerSignInV2(state, viewModel, Modifier.fillMaxSize())
                        }
                    },
                )
            }
            else -> {
            Column(Modifier.fillMaxSize()) {
                if (bookMetrics != null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(bookMetrics.leftPaneWidth)) {
                            WorkspaceHeaderV2(
                                title = "Owner workspace",
                                subtitle = "Secure document administration",
                                onBack = onBack,
                                expanded = true,
                            )
                        }
                        Spacer(
                            Modifier
                                .width(bookMetrics.hingeGutter)
                                .height(68.dp)
                                .background(Color(0xFFE7E8E4)),
                        )
                        FoldPaneHeaderV2(
                            title = if (state.isAuthenticated) area.label else "Owner access",
                            subtitle = if (state.isAuthenticated) "Manage your protected vault" else "Server authentication",
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    WorkspaceHeaderV2(
                        title = "Owner workspace",
                        subtitle = if (state.isAuthenticated) "Secure document administration" else "Owner authorization",
                        onBack = onBack,
                        expanded = expanded,
                    )
                }
                if (foldInfo?.orientation == FoldingFeature.Orientation.HORIZONTAL) {
                    Spacer(Modifier.height(foldInfo.hingeHeight.coerceAtLeast(16.dp)))
                }
    
                when {
                    !state.isAuthenticated && bookMetrics != null -> {
                        FoldSinglePaneV2(
                            metrics = bookMetrics,
                            title = "Owner access",
                            body = "Enter the Owner Admin Passphrase to authenticate with the configured vault server.",
                        ) {
                            OwnerSignInV2(state, viewModel, Modifier.fillMaxSize())
                        }
                    }
                    !state.isAuthenticated && foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> {
                        MessagePanelV2(
                            title = "Resize this window",
                            body = "Both sides of this separating fold are too narrow for the Owner sign-in form. Expand the app window to continue.",
                        )
                    }
                    !state.isAuthenticated -> {
                        OwnerSignInV2(state, viewModel, Modifier.weight(1f))
                    }
                    bookMetrics != null -> {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            AreaSidebarV2(
                                items = OwnerArea.values().toList(),
                                selected = area,
                                compact = false,
                                onSelect = onAreaChange,
                                widthOverride = bookMetrics.leftPaneWidth,
                                footerContent = {
                                    TintedContentPanel(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(end = 14.dp),
                                    ) {
                                        Column(
                                            Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Text("YOUR VAULT", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.CobaltDeep, letterSpacing = 1.sp)
                                            Text("${state.documents.size} documents", style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                "${state.documents.sumOf { it.boundDevices.size }} bound devices",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FolioVaultPalette.InkMuted,
                                            )
                                        }
                                    }
                                },
                            )
                            Spacer(
                                Modifier
                                    .width(bookMetrics.hingeGutter)
                                    .fillMaxHeight()
                                    .background(Color(0xFFE7E8E4)),
                            )
                            Box(Modifier.width(bookMetrics.rightPaneWidth).fillMaxHeight()) {
                                when (area) {
                                    OwnerArea.OVERVIEW -> OwnerOverviewV2(state, viewModel, onAreaChange, onDocumentSelect)
                                    OwnerArea.DOCUMENTS -> OwnerDocumentsV2(
                                        state, viewModel, selectedDocumentId, onDocumentSelect, foldInfo,
                                    )
                                    OwnerArea.DEVICES -> OwnerDevicesV2(state, viewModel)
                                    OwnerArea.MESSAGES -> OwnerMessagesV2(state, viewModel, foldInfo)
                                    OwnerArea.SECURITY -> OwnerSecurityV2(
                                        state, viewModel,
                                        onSignOut = viewModel::signOut,
                                        onRevokeAll = { showSessionRevokeConfirmation = true },
                                    )
                                    OwnerArea.PROFILE -> OwnerProfileV2(state)
                                }
                            }
                        }
                    }
                    foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> {
                        MessagePanelV2(
                            title = "Resize this window",
                            body = "The available panels are too narrow for a two-sided Owner workspace. Expand the app window to continue.",
                        )
                    }
                    else -> {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            if (mediumOrLarger) {
                                AreaSidebarV2(
                                    items = OwnerArea.values().toList(),
                                    selected = area,
                                    compact = !expanded,
                                    onSelect = onAreaChange,
                                )
                            }
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                when (area) {
                                    OwnerArea.OVERVIEW -> OwnerOverviewV2(state, viewModel, onAreaChange, onDocumentSelect)
                                    OwnerArea.DOCUMENTS -> OwnerDocumentsV2(
                                        state, viewModel, selectedDocumentId, onDocumentSelect, foldInfo,
                                    )
                                    OwnerArea.DEVICES -> OwnerDevicesV2(state, viewModel)
                                    OwnerArea.MESSAGES -> OwnerMessagesV2(state, viewModel, foldInfo)
                                    OwnerArea.SECURITY -> OwnerSecurityV2(
                                        state, viewModel,
                                        onSignOut = viewModel::signOut,
                                        onRevokeAll = { showSessionRevokeConfirmation = true },
                                    )
                                    OwnerArea.PROFILE -> OwnerProfileV2(state)
                                }
                            }
                        }
                        if (!mediumOrLarger) {
                            AreaBottomBarV2(
                                items = OwnerArea.values().toList(),
                                selected = area,
                                onSelect = onAreaChange,
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showSessionRevokeConfirmation) {
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) showSessionRevokeConfirmation = false },
            title = { Text("Revoke all Owner sessions?") },
            text = { Text("All active Owner sessions will be invalidated. You will need to sign in again.") },
            confirmButton = {
                TextButton(
                    enabled = !state.isBusy,
                    onClick = { showSessionRevokeConfirmation = false; viewModel.revokeAllSessions() },
                ) { Text("Revoke sessions") }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isBusy,
                    onClick = { showSessionRevokeConfirmation = false },
                ) { Text("Cancel") }
            },
        )
    }

    OwnerActivationCodeDialogV2(
        code = state.latestGeneratedCode?.activationCode,
        expiresAt = state.latestGeneratedCode?.expiresAt,
        onDismiss = viewModel::dismissGeneratedCode,
    )
}

@Composable
private fun RecipientWorkspaceV2(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    foldInfo: FolioFoldInfo?,
    selectedArea: String,
    onAreaChange: (RecipientArea) -> Unit,
    selectedDeviceId: String?,
    onDeviceSelect: (String?) -> Unit,
    onBack: () -> Unit,
) {
    val area = RecipientArea.values().firstOrNull { it.name == selectedArea } ?: RecipientArea.HOME
    BackHandler(enabled = area != RecipientArea.HOME) { onAreaChange(RecipientArea.HOME) }
    val grants = (state.screenState as? RecipientScreenState.BoundVault)?.grants
    val bindings = grants?.bindings.orEmpty()
    val selected = bindings.firstOrNull { it.deviceId == selectedDeviceId } ?: bindings.firstOrNull()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mediumOrLarger = maxWidth >= 600.dp
        val expanded = maxWidth >= 840.dp
        val bookMetrics = rememberBookPaneMetricsV2(foldInfo, maxWidth)

        val tabletopMetrics = rememberTabletopPaneMetricsV2(foldInfo, maxHeight)
        when {
            foldInfo?.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                tabletopMetrics == null && maxHeight >= 600.dp -> {
                MessagePanelV2(
                    title = "Expand the tabletop workspace",
                    body = "The available top and bottom panels are too short for Recipient access and its active document workspace. Expand the app window to continue.",
                )
            }
            tabletopMetrics != null -> {
                val tabletopTitle = when (val screen = state.screenState) {
                    RecipientScreenState.Bootstrapping -> "Checking access"
                    is RecipientScreenState.BootstrapFailed -> "Local access unavailable"
                    RecipientScreenState.NeedsActivation -> "Activate document"
                    is RecipientScreenState.Disabled -> "Access disabled"
                    is RecipientScreenState.Revoked -> "Access revoked"
                    is RecipientScreenState.BoundVault -> area.label
                }
                FoldTabletopLayoutV2(
                    metrics = tabletopMetrics,
                    topPane = {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            WorkspaceHeaderV2(
                                title = "Recipient space",
                                subtitle = "Documents shared with this device",
                                onBack = onBack,
                                expanded = false,
                            )
                            if (state.screenState is RecipientScreenState.BoundVault) {
                                TabletopAreaNavigationV2(
                                    items = RecipientArea.values().toList(),
                                    selected = area,
                                    onSelect = onAreaChange,
                                )
                            } else {
                                Text(
                                    tabletopTitle,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    color = FolioVaultPalette.InkMuted,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    },
                    bottomPane = {
                        when (val screen = state.screenState) {
                            RecipientScreenState.Bootstrapping -> {
                                LoadingPanelV2("Checking this device's saved access…")
                            }
                            is RecipientScreenState.BootstrapFailed -> {
                                MessagePanelV2(
                                    title = "Local access could not be loaded",
                                    body = screen.reason,
                                    action = "Retry",
                                    onAction = viewModel::initialize,
                                )
                            }
                            RecipientScreenState.NeedsActivation -> {
                                RecipientActivationV2(state, viewModel)
                            }
                            is RecipientScreenState.Disabled -> {
                                RecipientUnavailableGrantV2(
                                    title = "Document access is disabled",
                                    body = screen.reason,
                                    binding = screen.binding,
                                    busy = state.isBusy,
                                    onRemove = { viewModel.unlinkDevice(screen.binding) },
                                )
                            }
                            is RecipientScreenState.Revoked -> {
                                RecipientUnavailableGrantV2(
                                    title = "This device has been revoked",
                                    body = screen.reason,
                                    binding = screen.binding,
                                    busy = state.isBusy,
                                    onRemove = { viewModel.unlinkDevice(screen.binding) },
                                )
                            }
                            is RecipientScreenState.BoundVault -> {
                                when (area) {
                                    RecipientArea.HOME -> RecipientHomeV2(bindings, grants, state, viewModel)
                                    RecipientArea.LIBRARY -> RecipientLibraryV2(
                                        bindings, grants, state, viewModel,
                                        selected, onDeviceSelect, foldInfo,
                                    )
                                    RecipientArea.MESSAGES -> RecipientMessagesV2(
                                        bindings, selected, state, viewModel, foldInfo,
                                    )
                                    RecipientArea.PROFILE -> RecipientProfileV2(
                                        bindings = bindings,
                                        grants = grants,
                                        state = state,
                                        viewModel = viewModel,
                                    )
                                }
                            }
                        }
                    },
                )
            }
            else -> {
            Column(Modifier.fillMaxSize()) {
                if (bookMetrics != null) {
                    val paneTitle = when (state.screenState) {
                        RecipientScreenState.Bootstrapping -> "Checking access"
                        is RecipientScreenState.BootstrapFailed -> "Local access unavailable"
                        RecipientScreenState.NeedsActivation -> "Activate document"
                        is RecipientScreenState.Disabled -> "Access disabled"
                        is RecipientScreenState.Revoked -> "Access revoked"
                        is RecipientScreenState.BoundVault -> area.label
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(bookMetrics.leftPaneWidth)) {
                            WorkspaceHeaderV2(
                                title = "Recipient space",
                                subtitle = "This device's protected grants",
                                onBack = onBack,
                                expanded = true,
                            )
                        }
                        Spacer(
                            Modifier
                                .width(bookMetrics.hingeGutter)
                                .height(68.dp)
                                .background(Color(0xFFE7E8E4)),
                        )
                        FoldPaneHeaderV2(
                            title = paneTitle,
                            subtitle = "Documents shared with this device",
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    WorkspaceHeaderV2(
                        title = "Recipient space",
                        subtitle = "Documents shared with this device",
                        onBack = onBack,
                        expanded = expanded,
                    )
                }
                if (foldInfo?.orientation == FoldingFeature.Orientation.HORIZONTAL) {
                    Spacer(Modifier.height(foldInfo.hingeHeight.coerceAtLeast(16.dp)))
                }
    
                when (val screen = state.screenState) {
                    RecipientScreenState.Bootstrapping -> {
                        when {
                            bookMetrics != null -> FoldSinglePaneV2(
                                metrics = bookMetrics,
                                title = "Recipient access",
                                body = "This device checks its encrypted local grants before protected documents are shown.",
                            ) {
                                LoadingPanelV2("Checking this device's saved access…")
                            }
                            foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> MessagePanelV2(
                                title = "Resize this window",
                                body = "Both sides of this separating fold are too narrow for Recipient access. Expand the app window to continue.",
                            )
                            else -> LoadingPanelV2("Checking this device's saved access…")
                        }
                    }
                    is RecipientScreenState.BootstrapFailed -> {
                        when {
                            bookMetrics != null -> FoldSinglePaneV2(
                                metrics = bookMetrics,
                                title = "Local access unavailable",
                                body = screen.reason,
                            ) {
                                MessagePanelV2(
                                    title = "Local access could not be loaded",
                                    body = screen.reason,
                                    action = "Retry",
                                    onAction = viewModel::initialize,
                                )
                            }
                            foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> MessagePanelV2(
                                title = "Resize this window",
                                body = "The available panels are too narrow to display Recipient recovery controls safely. Expand the app window to continue.",
                            )
                            else -> MessagePanelV2(
                                title = "Local access could not be loaded",
                                body = screen.reason,
                                action = "Retry",
                                onAction = viewModel::initialize,
                            )
                        }
                    }
                    RecipientScreenState.NeedsActivation -> {
                        when {
                            bookMetrics != null -> FoldSinglePaneV2(
                                metrics = bookMetrics,
                                title = "Activate a document",
                                body = "Enter the one-time code supplied by the Owner. The server validates the code and binds this device to the grant.",
                            ) {
                                RecipientActivationV2(state, viewModel)
                            }
                            foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> MessagePanelV2(
                                title = "Resize this window",
                                body = "The available panels are too narrow for secure activation. Expand the app window to continue.",
                            )
                            else -> RecipientActivationV2(state, viewModel)
                        }
                    }
                    is RecipientScreenState.Disabled -> {
                        when {
                            bookMetrics != null -> FoldSinglePaneV2(
                                metrics = bookMetrics,
                                title = "Document access disabled",
                                body = screen.reason,
                            ) {
                                RecipientUnavailableGrantV2(
                                    title = "Document access is disabled",
                                    body = screen.reason,
                                    binding = screen.binding,
                                    busy = state.isBusy,
                                    onRemove = { viewModel.unlinkDevice(screen.binding) },
                                )
                            }
                            foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> MessagePanelV2(
                                title = "Resize this window",
                                body = "The current window cannot safely accommodate this Recipient access state around the hinge.",
                            )
                            else -> RecipientUnavailableGrantV2(
                                title = "Document access is disabled",
                                body = screen.reason,
                                binding = screen.binding,
                                busy = state.isBusy,
                                onRemove = { viewModel.unlinkDevice(screen.binding) },
                            )
                        }
                    }
                    is RecipientScreenState.Revoked -> {
                        when {
                            bookMetrics != null -> FoldSinglePaneV2(
                                metrics = bookMetrics,
                                title = "Device access revoked",
                                body = screen.reason,
                            ) {
                                RecipientUnavailableGrantV2(
                                    title = "This device has been revoked",
                                    body = screen.reason,
                                    binding = screen.binding,
                                    busy = state.isBusy,
                                    onRemove = { viewModel.unlinkDevice(screen.binding) },
                                )
                            }
                            foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> MessagePanelV2(
                                title = "Resize this window",
                                body = "The current window cannot safely accommodate this Recipient access state around the hinge.",
                            )
                            else -> RecipientUnavailableGrantV2(
                                title = "This device has been revoked",
                                body = screen.reason,
                                binding = screen.binding,
                                busy = state.isBusy,
                                onRemove = { viewModel.unlinkDevice(screen.binding) },
                            )
                        }
                    }
                    is RecipientScreenState.BoundVault -> {
                        if (bookMetrics != null) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                AreaSidebarV2(
                                    items = RecipientArea.values().toList(),
                                    selected = area,
                                    compact = false,
                                    onSelect = onAreaChange,
                                    widthOverride = bookMetrics.leftPaneWidth,
                                    footerContent = {
                                        TintedContentPanel(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(end = 14.dp),
                                        ) {
                                            Column(
                                                Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Text("THIS DEVICE", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.CobaltDeep, letterSpacing = 1.sp)
                                                Text("${bindings.size} document grant(s)", style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    "Protected pages are revalidated by the server.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = FolioVaultPalette.InkMuted,
                                                )
                                            }
                                        }
                                    },
                                )
                                Spacer(
                                    Modifier
                                        .width(bookMetrics.hingeGutter)
                                        .fillMaxHeight()
                                        .background(Color(0xFFE7E8E4)),
                                )
                                Box(Modifier.width(bookMetrics.rightPaneWidth).fillMaxHeight()) {
                                    when (area) {
                                        RecipientArea.HOME -> RecipientHomeV2(bindings, grants, state, viewModel)
                                        RecipientArea.LIBRARY -> RecipientLibraryV2(
                                            bindings, grants, state, viewModel,
                                            selected, onDeviceSelect, foldInfo,
                                        )
                                        RecipientArea.MESSAGES -> RecipientMessagesV2(
                                            bindings, selected, state, viewModel, foldInfo,
                                        )
                                        RecipientArea.PROFILE -> RecipientProfileV2(
                                            bindings = bindings,
                                            grants = grants,
                                            state = state,
                                            viewModel = viewModel,
                                        )
                                    }
                                }
                            }
                        } else if (foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL) {
                            MessagePanelV2(
                                title = "Resize this window",
                                body = "The available panels are too narrow to show Recipient navigation on one side and protected content on the other. Expand the app window to continue.",
                            )
                        } else {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                if (mediumOrLarger) {
                                    AreaSidebarV2(
                                        items = RecipientArea.values().toList(),
                                        selected = area,
                                        compact = !expanded,
                                        onSelect = onAreaChange,
                                    )
                                }
                                Box(Modifier.weight(1f).fillMaxHeight()) {
                                    when (area) {
                                        RecipientArea.HOME -> RecipientHomeV2(bindings, grants, state, viewModel)
                                        RecipientArea.LIBRARY -> RecipientLibraryV2(
                                            bindings, grants, state, viewModel,
                                            selected, onDeviceSelect, foldInfo,
                                        )
                                        RecipientArea.MESSAGES -> RecipientMessagesV2(
                                            bindings, selected, state, viewModel, foldInfo,
                                        )
                                        RecipientArea.PROFILE -> RecipientProfileV2(
                                            bindings = bindings,
                                            grants = grants,
                                            state = state,
                                            viewModel = viewModel,
                                        )
                                    }
                                }
                            }
                            if (!mediumOrLarger) {
                                AreaBottomBarV2(
                                    items = RecipientArea.values().toList(),
                                    selected = area,
                                    onSelect = onAreaChange,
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
private fun RecipientUnavailableGrantV2(
    title: String,
    body: String,
    binding: PersistedDeviceBinding,
    busy: Boolean,
    onRemove: () -> Unit,
) {
    var confirmRemove by remember(binding.deviceId) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        TintedContentPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = FolioVaultPalette.Danger)
                Text(binding.documentTitle, fontWeight = FontWeight.SemiBold)
                Text(body, color = FolioVaultPalette.InkMuted)
                Text(
                    "Removing this local record does not change the Owner's server-side decision.",
                    color = FolioVaultPalette.InkMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = { confirmRemove = true },
                    enabled = !busy,
                ) {
                    Text("Remove local grant")
                }
            }
        }
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmRemove = false },
            title = { Text("Remove local grant?") },
            text = {
                Text(
                    "This removes the encrypted device-binding record and its in-memory token from this device only. It does not restore access or change the Owner's server-side decision.",
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        confirmRemove = false
                        onRemove()
                    },
                ) { Text("Remove locally") }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { confirmRemove = false },
                ) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun WorkspaceHeaderV2(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    expanded: Boolean,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(
                1.dp,
                Color.White.copy(alpha = 0.90f),
                RoundedCornerShape(20.dp),
            ),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFDFCF9).copy(alpha = 0.84f),
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Vault") }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    modifier = Modifier.semantics { heading() },
                    fontWeight = FontWeight.SemiBold,
                    color = FolioVaultPalette.Ink,
                )
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
            }
            if (expanded) {
                Text(
                    "LIGHT GLASS",
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    color = FolioVaultPalette.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun <T> AreaSidebarV2(
    items: List<T>,
    selected: T,
    compact: Boolean,
    onSelect: (T) -> Unit,
    widthOverride: Dp? = null,
    footerContent: (@Composable () -> Unit)? = null,
) where T : Enum<T> {
    Column(
        modifier = Modifier
            .width(widthOverride ?: if (compact) 112.dp else 184.dp)
            .fillMaxHeight()
            .padding(start = 14.dp, bottom = 16.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { item ->
            val label = when (item) {
                is OwnerArea -> item.label
                is RecipientArea -> item.label
                else -> item.name
            }
            val active = item == selected
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onSelect(item) },
                    ),
                shape = RoundedCornerShape(16.dp),
                color = if (active) Color.White.copy(alpha = 0.92f) else Color.Transparent,
                border = if (active) androidx.compose.foundation.BorderStroke(1.dp, Color.White) else null,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Icon(
                        imageVector = areaIconV2(item),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = if (active) FolioVaultPalette.CobaltDeep else FolioVaultPalette.InkMuted,
                    )
                    Text(
                        label,
                        color = if (active) FolioVaultPalette.CobaltDeep else FolioVaultPalette.InkMuted,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = if (compact) 11.sp else 14.sp,
                        maxLines = 2,
                    )
                }
            }
        }
        if (footerContent != null) {
            Spacer(Modifier.weight(1f))
            footerContent()
        }
    }
}

@Composable
private fun <T> AreaBottomBarV2(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
) where T : Enum<T> {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Color.White.copy(alpha = 0.86f),
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            ),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        color = Color(0xFFFDFCF9).copy(alpha = 0.92f),
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 5.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val fullLabel = when (item) {
                    is OwnerArea -> item.label
                    is RecipientArea -> item.label
                    else -> item.name
                }
                val label = when (item) {
                    OwnerArea.OVERVIEW -> "Home"
                    OwnerArea.DOCUMENTS -> "Docs"
                    OwnerArea.MESSAGES -> "Chat"
                    RecipientArea.MESSAGES -> "Chat"
                    else -> fullLabel
                }
                val active = item == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (active) FolioVaultPalette.Ice.copy(alpha = 0.82f)
                            else Color.Transparent,
                        )
                        .selectable(
                            selected = active,
                            role = Role.Tab,
                            onClick = { onSelect(item) },
                        )
                        .padding(horizontal = 1.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = areaIconV2(item),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = if (active) FolioVaultPalette.CobaltDeep else FolioVaultPalette.InkMuted,
                    )
                    Text(
                        label,
                        color = if (active) FolioVaultPalette.CobaltDeep else FolioVaultPalette.InkMuted,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun areaIconV2(item: Any): ImageVector = when (item) {
    OwnerArea.OVERVIEW -> Icons.Outlined.Dashboard
    OwnerArea.DOCUMENTS -> Icons.Outlined.FolderOpen
    OwnerArea.DEVICES -> Icons.Outlined.Devices
    OwnerArea.MESSAGES -> Icons.Outlined.ChatBubbleOutline
    OwnerArea.SECURITY -> Icons.Outlined.Security
    OwnerArea.PROFILE -> Icons.Outlined.PersonOutline
    RecipientArea.HOME -> Icons.Outlined.Home
    RecipientArea.LIBRARY -> Icons.Outlined.FolderOpen
    RecipientArea.MESSAGES -> Icons.Outlined.ChatBubbleOutline
    RecipientArea.PROFILE -> Icons.Outlined.PersonOutline
    else -> Icons.Outlined.Home
}

@Composable
private fun OwnerSignInV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    modifier: Modifier = Modifier,
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showConnection by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.updatePassphrase("")
            viewModel.setSensitiveCredentialInputPresent(false)
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        OpalGlassPanel(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Unlock Owner access", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Use the Owner Admin Passphrase configured for this vault.",
                    color = FolioVaultPalette.InkMuted,
                )
                if (state.isCheckingSession) {
                    CircularProgressIndicator()
                    Text("Checking saved session…")
                } else {
                    OutlinedTextField(
                        value = state.passphraseInput,
                        onValueChange = {
                            viewModel.updatePassphrase(it)
                            viewModel.setSensitiveCredentialInputPresent(it.isNotEmpty())
                        },
                        modifier = Modifier.fillMaxWidth().testTag("owner_passphrase_input"),
                        label = { Text("Owner Admin Passphrase") },
                        singleLine = true,
                        visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None
                            else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "Hide passphrase" else "Show passphrase")
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = viewModel::signIn,
                            enabled = !state.isBusy && state.passphraseInput.length >= 8,
                        ) {
                            if (state.isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Unlock")
                        }
                    }
                    if (state.errorBanner != null) StatusMessageV2(state.errorBanner, danger = true)
                }
                TextButton(onClick = { showConnection = !showConnection }) {
                    Text(if (showConnection) "Hide connection details" else "Connection details")
                }
                if (showConnection) {
                    OutlinedTextField(
                        value = state.serverUrl,
                        onValueChange = viewModel::updateServerUrl,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Vault server URL") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    )
                    Text(
                        "Use only the HTTPS server address provided for this vault.",
                        color = FolioVaultPalette.InkMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipientActivationV2(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        OpalGlassPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Add a protected document", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Enter the one-time code shared by the Owner. This device will be bound to the document grant.",
                    color = FolioVaultPalette.InkMuted,
                )
                OutlinedTextField(
                    value = state.serverUrl,
                    onValueChange = viewModel::updateServerUrl,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Vault server URL") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    enabled = !state.isBusy,
                )
                OutlinedTextField(
                    value = state.activationCodeInput,
                    onValueChange = viewModel::updateActivationCode,
                    modifier = Modifier.fillMaxWidth().testTag("recipient_activation_code_input"),
                    label = { Text("One-time activation code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                    ),
                    enabled = !state.isBusy,
                )
                Button(
                    onClick = viewModel::activateDevice,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isBusy && state.activationCodeInput.isNotBlank(),
                ) {
                    if (state.isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Activate this device")
                }
                if (state.errorBanner != null) StatusMessageV2(state.errorBanner, danger = true)
                if (state.statusBanner != null) StatusMessageV2(state.statusBanner)
            }
        }
    }
}

@Composable
private fun OwnerOverviewV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onAreaChange: (OwnerArea) -> Unit,
    onDocumentSelect: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.documentsLoadError != null && state.documents.isNotEmpty()) {
            item {
                StatusMessageV2(
                    "Vault totals and recent documents reflect the last successfully loaded records. Refresh failed: ${state.documentsLoadError}",
                    danger = true,
                )
            }
        }
        if (state.isLoadingDocuments && state.documents.isNotEmpty()) {
            item { LoadingPanelV2("Refreshing document records…") }
        }
        item {
            TintedContentPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Your vault", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text("Manage documents and their device-bound access.", color = FolioVaultPalette.InkMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        MetricV2("Documents", state.documents.size.toString())
                        MetricV2("Enabled", state.documents.count { it.isEnabled }.toString())
                        MetricV2("Devices", state.documents.sumOf { it.boundDevices.size }.toString())
                    }
                }
            }
        }
        item {
            TintedContentPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Service health", fontWeight = FontWeight.SemiBold)
                    val health = state.serviceHealth
                    if (state.isHealthBusy && health == null) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Checking service health…", color = FolioVaultPalette.InkMuted)
                    } else if (health != null) {
                        Text("Status: ${health.status}")
                        Text("Storage: ${health.storageBackend}", color = FolioVaultPalette.InkMuted)
                        Text("Server time: ${formatIsoTimestampV2(health.serverTime)}", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
                        if (state.isHealthBusy) {
                            Text("Refreshing health…", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        if (state.healthError != null) {
                            StatusMessageV2(
                                "Showing the last successful health response. Refresh failed: ${state.healthError}",
                                danger = true,
                            )
                        }
                    } else {
                        Text(state.healthError ?: "Health has not been checked.", color = FolioVaultPalette.InkMuted)
                    }
                    TextButton(
                        onClick = viewModel::checkServiceHealth,
                        enabled = !state.isHealthBusy,
                    ) { Text("Refresh health") }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recent documents", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { onAreaChange(OwnerArea.DOCUMENTS) }) { Text("View all") }
            }
        }
        if (state.isLoadingDocuments && state.documents.isEmpty()) {
            item { LoadingPanelV2("Loading document records…") }
        } else if (state.documentsLoadError != null && state.documents.isEmpty()) {
            item {
                MessagePanelV2(
                    "Documents could not be loaded",
                    state.documentsLoadError,
                    "Retry",
                    viewModel::refreshDocuments,
                )
            }
        } else if (state.documents.isEmpty()) {
            item { MessagePanelV2("No documents yet", "Uploaded documents will appear here after the server confirms them.") }
        } else {
            items(state.documents.take(4), key = { it.documentId }) { doc ->
                DocumentRowV2(doc, onClick = {
                    onAreaChange(OwnerArea.DOCUMENTS)
                    onDocumentSelect(doc.documentId)
                })
            }
        }
        if (state.errorBanner != null && state.documentsLoadError == null) {
            item { StatusMessageV2(state.errorBanner, danger = true) }
        }
        if (state.statusBanner != null) item { StatusMessageV2(state.statusBanner) }
    }
}

@Composable
private fun OwnerDocumentsV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    selectedDocumentId: String?,
    onDocumentSelect: (String?) -> Unit,
    foldInfo: FolioFoldInfo?,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showUpload by rememberSaveable { mutableStateOf(false) }
    val selected = state.documents.firstOrNull { it.documentId == selectedDocumentId }
    val filtered = state.documents.filter {
        query.isBlank() ||
            it.title.contains(query, ignoreCase = true) ||
            it.recipientLabel.contains(query, ignoreCase = true) ||
            it.ownerNote.contains(query, ignoreCase = true)
    }
    BackHandler(enabled = selected != null) { onDocumentSelect(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val splitPane = foldInfo?.orientation != FoldingFeature.Orientation.VERTICAL && maxWidth >= 640.dp && maxHeight >= 520.dp
        if (splitPane) {
            Row(
                Modifier.fillMaxSize().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OwnerDocumentListPaneV2(
                    state = state,
                    viewModel = viewModel,
                    query = query,
                    onQueryChange = { query = it },
                    filtered = filtered,
                    onUpload = { showUpload = true },
                    onSelect = { onDocumentSelect(it) },
                    modifier = Modifier.width(340.dp).fillMaxHeight(),
                )
                if (foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL) {
                    Spacer(Modifier.width(foldInfo.hingeWidth.coerceAtLeast(16.dp)))
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (selected != null) {
                        OwnerDocumentDetailV2(
                            doc = selected,
                            state = state,
                            viewModel = viewModel,
                            onBack = { onDocumentSelect(null) },
                        )
                    } else {
                        MessagePanelV2(
                            title = "Select a document",
                            body = "Choose a document from the list to inspect its recipient, access status and bound devices.",
                        )
                    }
                }
            }
        } else if (selected != null) {
            OwnerDocumentDetailV2(
                doc = selected,
                state = state,
                viewModel = viewModel,
                onBack = { onDocumentSelect(null) },
            )
        } else {
            OwnerDocumentListPaneV2(
                state = state,
                viewModel = viewModel,
                query = query,
                onQueryChange = { query = it },
                filtered = filtered,
                onUpload = { showUpload = true },
                onSelect = { onDocumentSelect(it) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    if (showUpload) OwnerUploadDialogV2(
        busy = state.isBusy,
        serverError = state.errorBanner,
        successBanner = state.statusBanner?.takeIf { it.startsWith("Prepared '") },
        onDismiss = { if (!state.isBusy) showUpload = false },
        onUpload = { bytes, fileName, title, recipient, note ->
            viewModel.uploadPdf(bytes, fileName, title, recipient, note)
        },
    )
}

@Composable
private fun OwnerDocumentListPaneV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    query: String,
    onQueryChange: (String) -> Unit,
    filtered: List<OwnerDocumentItemDto>,
    onUpload: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Documents",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = onUpload, enabled = !state.isBusy) { Text("Upload PDF") }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search documents") },
                singleLine = true,
            )
        }
        if (state.documentsLoadError != null && state.documents.isNotEmpty()) {
            item {
                StatusMessageV2(
                    "Showing previously loaded documents. The latest refresh failed: ${state.documentsLoadError}",
                    danger = true,
                )
            }
        }
        if (state.isLoadingDocuments && state.documents.isNotEmpty()) {
            item { LoadingPanelV2("Refreshing documents…") }
        }
        if (state.isLoadingDocuments && state.documents.isEmpty()) {
            item { LoadingPanelV2("Loading documents…") }
        } else if (state.documentsLoadError != null && state.documents.isEmpty()) {
            item { MessagePanelV2("Could not load documents", state.documentsLoadError, "Retry", viewModel::refreshDocuments) }
        } else if (filtered.isEmpty()) {
            item { MessagePanelV2("No matching documents", "Try another title, recipient label or shared note.") }
        } else {
            items(filtered, key = { it.documentId }) { doc ->
                DocumentRowV2(doc, onClick = { onSelect(doc.documentId) })
            }
        }
        item {
            TextButton(onClick = viewModel::refreshDocuments, enabled = !state.isBusy) {
                Text("Refresh list")
            }
        }
    }
}

@Composable
private fun OwnerUploadDialogV2(
    busy: Boolean,
    serverError: String?,
    successBanner: String?,
    onDismiss: () -> Unit,
    onUpload: (ByteArray, String, String, String, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileLabel by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var recipient by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var fileError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var sawBusyState by rememberSaveable { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    LaunchedEffect(submitted, busy, successBanner) {
        if (submitted && busy) sawBusyState = true
        if (submitted && sawBusyState && !busy && successBanner != null) onDismiss()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedUri = uri
        fileError = null
        if (uri == null) {
            selectedFileLabel = ""
            submitted = false
            sawBusyState = false
        } else {
            submitted = false
            sawBusyState = false
            selectedFileLabel = "Reading file name…"
            scope.launch {
                val displayName = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.query(
                            uri,
                            arrayOf(OpenableColumns.DISPLAY_NAME),
                            null,
                            null,
                            null,
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (index >= 0) cursor.getString(index) else null
                            } else null
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (selectedUri == uri) {
                    selectedFileLabel = displayName?.takeIf { it.isNotBlank() }
                        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                        ?: "document.pdf"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy && !preparing && !submitted) onDismiss() },
        title = { Text("Prepare a protected PDF") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    enabled = !busy && !preparing,
                ) {
                    Text(if (selectedUri == null) "Choose PDF" else "Choose another PDF")
                }
                if (selectedFileLabel.isNotBlank()) Text(selectedFileLabel, color = FolioVaultPalette.InkMuted)
                OutlinedTextField(
                    title, { title = it.take(180) },
                    label = { Text("Document title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && !preparing && !submitted,
                )
                OutlinedTextField(
                    recipient, { recipient = it.take(120) },
                    label = { Text("Recipient label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && !preparing && !submitted,
                )
                OutlinedTextField(
                    note, { note = it.take(500) },
                    label = { Text("Note shared with Recipient (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    enabled = !busy && !preparing && !submitted,
                )
                Text("Maximum PDF size: 20 MiB. The note is visible to the Recipient.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
                if (preparing) {
                    LoadingPanelV2("Preparing the selected PDF securely…")
                }
                if (fileError != null) StatusMessageV2(fileError ?: "", danger = true)
                if (submitted && serverError != null) StatusMessageV2(serverError, danger = true)
                if (submitted && sawBusyState && !busy && serverError != null) {
                    Text("The upload buffer was cleared. Choose the PDF again to retry; the other fields remain available.", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && !preparing && !submitted &&
                    selectedUri != null &&
                    selectedFileLabel.isNotBlank() &&
                    selectedFileLabel != "Reading file name…" &&
                    title.isNotBlank() &&
                    recipient.isNotBlank(),
                onClick = {
                    val uri = selectedUri ?: return@Button
                    preparing = true
                    scope.launch {
                        var pendingBytes: ByteArray? = null
                        try {
                            val bytes = withContext(Dispatchers.IO) {
                                val size = context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
                                if (size > 20L * 1024L * 1024L) throw IllegalArgumentException("This PDF exceeds the 20 MiB limit.")
                                val loaded = context.contentResolver.openInputStream(uri)?.use { input ->
                                    val maxBytes = 20 * 1024 * 1024
                                    val boundedBuffer = ByteArray(maxBytes)
                                    var count = 0
                                    try {
                                        while (count < boundedBuffer.size) {
                                            val read = input.read(boundedBuffer, count, boundedBuffer.size - count)
                                            if (read < 0) break
                                            if (read == 0) continue
                                            count += read
                                        }
                                        if (count == maxBytes && input.read() != -1) {
                                            throw IllegalArgumentException("This PDF exceeds the 20 MiB limit.")
                                        }
                                        if (count < 5 || !String(boundedBuffer, 0, minOf(5, count), Charsets.US_ASCII).startsWith("%PDF-")) {
                                            throw IllegalArgumentException("The selected file does not have a valid PDF header.")
                                        }
                                        boundedBuffer.copyOf(count)
                                    } finally {
                                        boundedBuffer.fill(0)
                                    }
                                } ?: throw IllegalStateException("The selected PDF could not be opened.")
                                loaded
                            }
                            pendingBytes = bytes
                            currentCoroutineContext().ensureActive()
                            submitted = true
                            sawBusyState = false
                            val originalName = selectedFileLabel.ifBlank { "document.pdf" }
                            selectedUri = null
                            selectedFileLabel = ""
                            onUpload(bytes, originalName, title.trim(), recipient.trim(), note.trim())
                            // Ownership transfers to OwnerViewModel, which zeroes this buffer in finally.
                            pendingBytes = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            submitted = false
                            sawBusyState = false
                            selectedUri = null
                            selectedFileLabel = ""
                            fileError = error.message ?: "The selected PDF could not be read. Choose it again."
                        } finally {
                            pendingBytes?.fill(0)
                            preparing = false
                        }
                    }
                },
            ) {
                when {
                    busy -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    preparing -> Text("Preparing…")
                    submitted -> Text("Uploading…")
                    else -> Text("Upload securely")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy && !preparing && !submitted,
            ) { Text("Cancel") }
        },
    )
}

@Composable
private fun OwnerDocumentDetailV2(
    doc: OwnerDocumentItemDto,
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onBack: () -> Unit,
) {
    var confirmDisable by rememberSaveable(doc.documentId) { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { TextButton(onClick = onBack) { Text("← Documents") } }
        if (state.documentsLoadError != null) {
            item {
                StatusMessageV2(
                    "This is a previously loaded document record. The latest refresh failed: ${state.documentsLoadError}",
                    danger = true,
                )
            }
        }
        if (state.isLoadingDocuments) {
            item { LoadingPanelV2("Refreshing document details…") }
        }
        item {
            TintedContentPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(doc.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Text("Recipient: ${doc.recipientLabel}", color = FolioVaultPalette.InkMuted)
                    if (doc.ownerNote.isNotBlank()) Text("Shared note: ${doc.ownerNote}")
                    Text("${doc.pageCount} pages · ${formatBytesV2(doc.fileSizeBytes)}")
                    Text("Created: ${formatIsoTimestampV2(doc.createdAt)}", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
                    Text(if (doc.isEnabled) "Access enabled" else "Access disabled", fontWeight = FontWeight.Medium)
                    Button(onClick = { confirmDisable = true }, enabled = !state.isBusy) {
                        Text(if (doc.isEnabled) "Disable access…" else "Re-enable access")
                    }
                    OutlinedButton(onClick = { viewModel.generateActivationCode(doc.documentId) }, enabled = !state.isBusy && doc.isEnabled) {
                        Text("Generate one-time code")
                    }
                }
            }
        }
        item {
            val activation = doc.latestActivation
            TintedContentPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Latest activation", fontWeight = FontWeight.SemiBold)
                    if (activation == null) {
                        Text(
                            "No one-time activation code has been generated for this document.",
                            color = FolioVaultPalette.InkMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        val status = when {
                            activation.isInvalidated -> "Invalidated"
                            activation.isConsumed -> "Consumed"
                            else -> "Not consumed"
                        }
                        Text(
                            status,
                            color = when {
                                activation.isInvalidated -> FolioVaultPalette.Danger
                                activation.isConsumed -> FolioVaultPalette.Success
                                else -> FolioVaultPalette.CobaltDeep
                            },
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            "Expiry: ${formatIsoTimestampV2(activation.expiresAt)}",
                            color = FolioVaultPalette.InkMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (activation.consumedAt != null) {
                            Text(
                                "Consumed: ${formatIsoTimestampV2(activation.consumedAt)}",
                                color = FolioVaultPalette.InkMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
        item { Text("Bound devices", fontWeight = FontWeight.SemiBold) }
        if (doc.boundDevices.isEmpty()) {
            item { MessagePanelV2("No bound devices", "Devices will appear here after a Recipient activates this document.") }
        } else {
            items(doc.boundDevices, key = { it.deviceId }) { device ->
                DeviceRowV2(
                    device = device,
                    busy = state.isBusy,
                ) {
                    viewModel.revokeDevice(device.deviceId)
                }
            }
        }
        if (state.errorBanner != null && state.documentsLoadError == null) {
            item { StatusMessageV2(state.errorBanner, danger = true) }
        }
        if (state.statusBanner != null) item { StatusMessageV2(state.statusBanner) }
    }
    if (confirmDisable) {
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) confirmDisable = false },
            title = { Text(if (doc.isEnabled) "Disable document access?" else "Re-enable document access?") },
            text = { Text(if (doc.isEnabled) "Recipients will no longer be able to access this document." else "Existing valid server rules will apply after access is re-enabled.") },
            confirmButton = {
                TextButton(enabled = !state.isBusy, onClick = {
                    confirmDisable = false
                    viewModel.toggleDocumentEnabled(doc.documentId, !doc.isEnabled)
                }) { Text(if (doc.isEnabled) "Disable access" else "Re-enable") }
            },
            dismissButton = { TextButton(onClick = { confirmDisable = false }, enabled = !state.isBusy) { Text("Cancel") } },
        )
    }
}

@Composable
private fun OwnerDevicesV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
) {
    val devices = state.documents.flatMap { doc -> doc.boundDevices.map { doc to it } }
    var query by rememberSaveable { mutableStateOf("") }
    var confirmDevice by remember { mutableStateOf<DeviceSummaryDto?>(null) }
    val filtered = devices.filter { (doc, device) ->
        query.isBlank() ||
            device.deviceLabel.contains(query, ignoreCase = true) ||
            device.keyFingerprint.contains(query, ignoreCase = true) ||
            device.keyAlgorithm.contains(query, ignoreCase = true) ||
            device.keySecurityLevel.contains(query, ignoreCase = true) ||
            doc.title.contains(query, ignoreCase = true) ||
            doc.recipientLabel.contains(query, ignoreCase = true)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Bound devices",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    devices.size.toString(),
                    color = FolioVaultPalette.InkMuted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search device, document or fingerprint") },
                singleLine = true,
            )
        }
        if (state.documentsLoadError != null && state.documents.isNotEmpty()) {
            item {
                StatusMessageV2(
                    "Showing previously loaded device records. The latest refresh failed: ${state.documentsLoadError}",
                    danger = true,
                )
            }
        }
        if (state.isLoadingDocuments && state.documents.isNotEmpty()) {
            item { LoadingPanelV2("Refreshing bound-device records…") }
        }
        when {
            state.isLoadingDocuments && state.documents.isEmpty() -> {
                item { LoadingPanelV2("Loading bound-device records…") }
            }
            state.documentsLoadError != null && state.documents.isEmpty() -> {
                item {
                    MessagePanelV2(
                        "Device records could not be loaded",
                        state.documentsLoadError,
                        "Retry",
                        viewModel::refreshDocuments,
                    )
                }
            }
            devices.isEmpty() -> {
                item {
                    MessagePanelV2(
                        "No bound devices",
                        "Recipient devices will appear here after they activate a document shared by the Owner.",
                    )
                }
            }
            filtered.isEmpty() -> {
                item {
                    MessagePanelV2(
                        "No matching devices",
                        "Try another device label, document title, key algorithm or fingerprint.",
                    )
                }
            }
            else -> {
                items(filtered, key = { it.second.deviceId }) { (doc, device) ->
                    TintedContentPanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(device.deviceLabel, fontWeight = FontWeight.SemiBold)
                            Text(doc.title, color = FolioVaultPalette.InkMuted)
                            Text("Key: ${device.keyAlgorithm} · ${device.keySecurityLevel}", style = MaterialTheme.typography.bodySmall)
                            Text("Fingerprint: ${device.keyFingerprint}", style = MaterialTheme.typography.bodySmall)
                            Text("Last seen: ${formatIsoTimestampV2(device.lastSeenAt)}", style = MaterialTheme.typography.bodySmall)
                            Text("Bound: ${formatIsoTimestampV2(device.createdAt)}", style = MaterialTheme.typography.bodySmall)
                            if (device.revokedAt != null) {
                                Text("Revoked: ${formatIsoTimestampV2(device.revokedAt)}", color = FolioVaultPalette.Danger, style = MaterialTheme.typography.bodySmall)
                            }
                            if (device.isRevoked) {
                                Text("Revoked", color = FolioVaultPalette.Danger)
                            } else {
                                OutlinedButton(onClick = { confirmDevice = device }, enabled = !state.isBusy) {
                                    Text("Revoke device…")
                                }
                            }
                        }
                    }
                }
            }
        }
        if (state.errorBanner != null && state.documentsLoadError == null) {
            item { StatusMessageV2(state.errorBanner, danger = true) }
        }
        if (state.statusBanner != null) item { StatusMessageV2(state.statusBanner) }
        item {
            TextButton(onClick = viewModel::refreshDocuments, enabled = !state.isBusy) {
                Text("Refresh device records")
            }
        }
    }
    confirmDevice?.let { device ->
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) confirmDevice = null },
            title = { Text("Revoke this device?") },
            text = { Text("The device's current server authorization will be revoked.") },
            confirmButton = {
                TextButton(enabled = !state.isBusy, onClick = {
                    viewModel.revokeDevice(device.deviceId)
                    confirmDevice = null
                }) { Text("Revoke") }
            },
            dismissButton = { TextButton(onClick = { confirmDevice = null }, enabled = !state.isBusy) { Text("Cancel") } },
        )
    }
}

@Composable
private fun OwnerSecurityV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    onSignOut: () -> Unit,
    onRevokeAll: () -> Unit,
) {
    // Credential strings remain in transient Compose memory; never put them in saved instance state.
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showCurrent by rememberSaveable { mutableStateOf(false) }
    var showNext by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.credentialVersion, state.isAuthenticated) {
        current = ""
        next = ""
        confirm = ""
        showCurrent = false
        showNext = false
        viewModel.setSensitiveCredentialInputPresent(false)
    }
    DisposableEffect(Unit) {
        onDispose {
            current = ""
            next = ""
            confirm = ""
            showCurrent = false
            showNext = false
            viewModel.setSensitiveCredentialInputPresent(false)
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TintedContentPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Credential", fontWeight = FontWeight.SemiBold)
                Text("Credential version: ${state.credentialVersion}")
                Text("Session expiry: ${formatEpochTimestampV2(state.sessionExpiresAtEpoch)}", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
                OutlinedTextField(current, {
                    current = it.take(256)
                    viewModel.setSensitiveCredentialInputPresent(current.isNotEmpty() || next.isNotEmpty() || confirm.isNotEmpty())
                }, label = { Text("Current passphrase") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = if (showCurrent) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), enabled = !state.isBusy)
                TextButton(onClick = { showCurrent = !showCurrent }, enabled = !state.isBusy) { Text(if (showCurrent) "Hide current" else "Show current") }
                OutlinedTextField(next, {
                    next = it.take(256)
                    viewModel.setSensitiveCredentialInputPresent(current.isNotEmpty() || next.isNotEmpty() || confirm.isNotEmpty())
                }, label = { Text("New passphrase (14–256 characters)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = if (showNext) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), enabled = !state.isBusy)
                OutlinedTextField(confirm, {
                    confirm = it.take(256)
                    viewModel.setSensitiveCredentialInputPresent(current.isNotEmpty() || next.isNotEmpty() || confirm.isNotEmpty())
                }, label = { Text("Confirm new passphrase") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), enabled = !state.isBusy)
                TextButton(onClick = { showNext = !showNext }, enabled = !state.isBusy) { Text(if (showNext) "Hide new passphrase" else "Show new passphrase") }
                Button(
                    onClick = {
                        viewModel.rotateCredential(current, next)
                    },
                    enabled = !state.isBusy && current.length >= 8 && next.length >= 14 && next == confirm && current != next,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Rotate Owner credential") }
            }
        }
        TintedContentPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sessions", fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = onRevokeAll, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Revoke all sessions…") }
                TextButton(onClick = onSignOut, enabled = !state.isBusy) { Text("Sign out on this device") }
            }
        }
        if (state.errorBanner != null) StatusMessageV2(state.errorBanner, danger = true)
        if (state.statusBanner != null) StatusMessageV2(state.statusBanner)
    }
}

@Composable
private fun OwnerMessagesV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    foldInfo: FolioFoldInfo?,
) {
    val timeline = state.selectedChatTimeline
    BackHandler(enabled = timeline != null) { viewModel.clearSelectedChat() }
    var initialInboxRequestIssued by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isChatBusy, initialInboxRequestIssued) {
        if (!initialInboxRequestIssued && !state.isChatBusy) {
            initialInboxRequestIssued = true
            viewModel.refreshChatInbox()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val splitPane = foldInfo?.orientation != FoldingFeature.Orientation.VERTICAL && maxWidth >= 640.dp && maxHeight >= 520.dp
        if (splitPane) {
            Row(
                Modifier.fillMaxSize().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OwnerMessageInboxPaneV2(
                    state = state,
                    viewModel = viewModel,
                    hasSelectedThread = timeline != null,
                    modifier = Modifier.width(330.dp).fillMaxHeight(),
                )
                if (foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL) {
                    Spacer(Modifier.width(foldInfo.hingeWidth.coerceAtLeast(16.dp)))
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (timeline != null) {
                        OwnerChatThreadPaneV2(
                            state = state,
                            viewModel = viewModel,
                            timeline = timeline,
                            showBack = false,
                        )
                    } else {
                        MessagePanelV2(
                            title = "Select a conversation",
                            body = "Open a Recipient request or an existing thread from the inbox.",
                        )
                    }
                }
            }
        } else if (timeline != null) {
            OwnerChatThreadPaneV2(
                state = state,
                viewModel = viewModel,
                timeline = timeline,
                showBack = true,
            )
        } else {
            OwnerMessageInboxPaneV2(
                state = state,
                viewModel = viewModel,
                hasSelectedThread = false,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun OwnerMessageInboxPaneV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    hasSelectedThread: Boolean,
    modifier: Modifier = Modifier,
) {
    val boundDevices = state.documents.flatMap { doc -> doc.boundDevices.map { doc to it } }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Messages", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::refreshChatInbox, enabled = !state.isChatBusy) { Text("Refresh") }
                if (hasSelectedThread) TextButton(onClick = viewModel::clearSelectedChat) { Text("Inbox") }
            }
        }
        if (state.isChatBusy && state.chatConversations.isEmpty()) {
            item { LoadingPanelV2("Loading conversations…") }
        }
        if (state.chatError != null) {
            item {
                StatusMessageV2(state.chatError, danger = true)
                val selectedConversationId = state.selectedChatConversationId
                TextButton(
                    onClick = {
                        if (selectedConversationId != null) {
                            viewModel.openChatConversation(selectedConversationId)
                        } else {
                            viewModel.refreshChatInbox()
                        }
                    },
                    enabled = !state.isChatBusy,
                ) {
                    Text(if (selectedConversationId != null) "Retry conversation" else "Retry inbox")
                }
            }
        }
        if (!state.isChatBusy && state.chatError == null && state.chatConversations.isEmpty()) {
            item {
                MessagePanelV2(
                    "No conversations",
                    "Recipient chat requests and accepted conversations will appear here.",
                )
            }
        } else if (state.chatConversations.isNotEmpty()) {
            items(state.chatConversations, key = { it.id }) { conversation ->
                ConversationRowV2(conversation) {
                    viewModel.openChatConversation(conversation.id)
                }
            }
        }
        item { Text("Start a conversation", fontWeight = FontWeight.SemiBold) }
        if (state.documentsLoadError != null && state.documents.isNotEmpty()) {
            item {
                StatusMessageV2(
                    "The bound-device choices below use previously loaded records. The latest refresh failed: ${state.documentsLoadError}",
                    danger = true,
                )
            }
        }
        if (state.isLoadingDocuments && state.documents.isNotEmpty()) {
            item { LoadingPanelV2("Refreshing bound-device choices…") }
        }
        if (boundDevices.isEmpty()) {
            item { Text("No bound devices are available yet.", color = FolioVaultPalette.InkMuted) }
        } else {
            items(boundDevices, key = { "start-${it.second.deviceId}" }) { pair ->
                OwnerStartChatRowV2(
                    document = pair.first,
                    device = pair.second,
                    busy = state.isChatBusy,
                    requestStatus = state.chatStatus,
                    viewModel = viewModel,
                )
            }
        }
        if (state.isChatBusy) item { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) }
        if (state.chatStatus != null) item { StatusMessageV2(state.chatStatus) }
    }
}

@Composable
private fun OwnerChatThreadPaneV2(
    state: OwnerUiState,
    viewModel: OwnerViewModel,
    timeline: ChatTimelineResponseDto,
    showBack: Boolean,
) {
    var draft by rememberSaveable(timeline.conversationId) { mutableStateOf("") }
    val listState = rememberLazyListState()
    var hasInitialScroll by remember(timeline.conversationId) { mutableStateOf(false) }
    val followLatest = remember(timeline.conversationId) { mutableStateOf(true) }
    val latestMessageId = timeline.messages.lastOrNull()?.id

    LaunchedEffect(listState, timeline.conversationId) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            layout.totalItemsCount > 0 && lastVisible >= layout.totalItemsCount - 2
        }.distinctUntilChanged().collect { atLatest ->
            if (hasInitialScroll) followLatest.value = atLatest
        }
    }
    LaunchedEffect(timeline.conversationId, latestMessageId, timeline.requests.size) {
        val itemCount = snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
        if (!hasInitialScroll) {
            listState.scrollToItem(itemCount - 1)
            hasInitialScroll = true
            followLatest.value = true
        } else if (followLatest.value) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }
    LaunchedEffect(state.chatStatus) {
        if (state.chatStatus == "Message sent.") draft = ""
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val conversation = state.chatConversations.firstOrNull { it.id == timeline.conversationId }
                Column(Modifier.weight(1f)) {
                    Text(
                        conversation?.documentTitle ?: "Conversation",
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (conversation != null) {
                        Text(
                            conversation.recipientLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkMuted,
                        )
                    }
                }
                if (showBack) TextButton(onClick = viewModel::clearSelectedChat) { Text("Inbox") }
            }
        }
        item {
            PresenceLineV2(
                label = "Recipient",
                online = timeline.presence.recipientOnline,
                lastActiveAt = timeline.presence.recipientLastActiveAt,
            )
        }
        items(timeline.requests, key = { it.id }) { request ->
            if (request.status == "pending" && request.senderRole == "recipient") {
                TintedContentPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recipient chat request", fontWeight = FontWeight.SemiBold)
                        Text(request.initialMessage?.body ?: "Opening message pending moderation or unavailable.")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.decideChatRequest(request.id, true) }, enabled = !state.isChatBusy) { Text("Accept") }
                            OutlinedButton(onClick = { viewModel.decideChatRequest(request.id, false) }, enabled = !state.isChatBusy) { Text("Decline") }
                        }
                    }
                }
            }
        }
        items(timeline.messages, key = { it.id }) { message ->
            MessageBubbleV2(
                sender = message.senderLabel,
                body = message.body,
                isMine = message.senderRole == "owner",
                moderationStatus = message.moderationStatus,
                createdAt = message.createdAt,
                readAt = message.readAt,
            )
        }
        item {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(4000) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Message") },
                minLines = 2,
                enabled = !state.isChatBusy,
            )
            Button(
                onClick = { viewModel.sendChatMessage(draft.trim()) },
                enabled = !state.isChatBusy && draft.isNotBlank() && timeline.requestStatus == "accepted",
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Send message") }
            if (timeline.requestStatus != "accepted") {
                Text("Messaging is available after the request is accepted.", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (state.isChatBusy) item { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) }
        if (state.chatError != null) {
            item {
                StatusMessageV2(state.chatError, danger = true)
                TextButton(
                    onClick = { viewModel.openChatConversation(timeline.conversationId) },
                    enabled = !state.isChatBusy,
                ) { Text("Retry conversation") }
            }
        }
        if (state.chatStatus != null) item { StatusMessageV2(state.chatStatus) }
    }
}

@Composable
private fun OwnerStartChatRowV2(
    document: OwnerDocumentItemDto,
    device: DeviceSummaryDto,
    busy: Boolean,
    requestStatus: String?,
    viewModel: OwnerViewModel,
) {
    var message by rememberSaveable(device.deviceId) { mutableStateOf("") }
    LaunchedEffect(requestStatus, device.deviceId) {
        if (requestStatus == "Message request sent to the bound Recipient device.") {
            message = ""
        }
    }
    TintedContentPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(device.deviceLabel, fontWeight = FontWeight.SemiBold)
            Text(document.title, color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(2000) },
                label = { Text("Opening message") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            Button(
                onClick = { viewModel.createChatRequest(device.deviceId, message.trim()) },
                enabled = !busy && message.isNotBlank() && !device.isRevoked && document.isEnabled,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Send chat request") }
        }
    }
}

@Composable
private fun RecipientHomeV2(
    bindings: List<PersistedDeviceBinding>,
    grants: BoundGrantState?,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
) {
    var showAdd by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TintedContentPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Your protected library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Button(onClick = { viewModel.addAnotherDocument(); showAdd = true }, enabled = !state.isBusy) {
                            Text("Add access")
                        }
                    }
                    Text("${bindings.size} document grant(s) saved on this device.", color = FolioVaultPalette.InkMuted)
                    Text("Access is revalidated by the server when protected pages are requested.", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
                }
            }
        }
        if (bindings.isEmpty()) {
            item { MessagePanelV2("No document grants", "Use the one-time activation code shared by the Owner to add a document.") }
        } else {
            items(bindings, key = { it.deviceId }) { binding ->
                RecipientGrantRowV2(binding, grants, state, viewModel)
            }
        }
        if (state.errorBanner != null) item { StatusMessageV2(state.errorBanner, danger = true) }
        if (state.statusBanner != null) item { StatusMessageV2(state.statusBanner) }
    }
    if (showAdd) RecipientAddGrantDialogV2(
        state = state,
        viewModel = viewModel,
        onDismiss = { showAdd = false },
    )
}

@Composable
private fun RecipientProfileV2(
    bindings: List<PersistedDeviceBinding>,
    grants: BoundGrantState?,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
) {
    var unlinkTarget by remember { mutableStateOf<PersistedDeviceBinding?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "This device",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Local access, device-key protection and short-lived token status. FolioVault does not create a Recipient account profile.",
                    color = FolioVaultPalette.InkMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item {
            TintedContentPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Security,
                            contentDescription = null,
                            tint = FolioVaultPalette.CobaltDeep,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Local security model", fontWeight = FontWeight.SemiBold)
                    }
                    Text("Device-binding metadata is encrypted with Android Keystore AES-256-GCM.")
                    Text("Short-lived Recipient access tokens stay in memory only and are not written to persistent storage.")
                    Text("Protected pages are requested from the server as rendered images; they are not stored as local PDF files.")
                    Text(
                        "Every protected-page request is still subject to server-side access checks. A locally cached token does not override a revoked or disabled grant.",
                        color = FolioVaultPalette.InkMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Device-bound grants",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    bindings.size.toString(),
                    color = FolioVaultPalette.InkMuted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        if (bindings.isEmpty()) {
            item {
                MessagePanelV2(
                    "No device grants",
                    "Add a protected document with the one-time activation code supplied by its Owner.",
                )
            }
        } else {
            items(bindings, key = { it.deviceId }) { binding ->
                val level = KeySecurityLevel.fromApi(binding.keySecurityLevel)
                val tokenIsCached = grants?.activeTokenDeviceIds?.contains(binding.deviceId) == true
                val tokenExpiry = grants?.tokenExpiresAtEpochSec?.get(binding.deviceId) ?: 0L
                val accessIssue = grants?.accessIssues?.get(binding.deviceId)

                TintedContentPanel(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(binding.documentTitle, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Shared with ${binding.recipientLabel}",
                            color = FolioVaultPalette.InkMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Divider(color = FolioVaultPalette.Line)
                        Text("Device key · ${level.displayLabel}")
                        Text(
                            "Key fingerprint · ${binding.keyFingerprint}",
                            color = FolioVaultPalette.InkMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (tokenIsCached) "Token cached in memory" else "No active token in memory",
                                color = if (tokenIsCached) FolioVaultPalette.Success else FolioVaultPalette.InkMuted,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            if (tokenIsCached) {
                                Text(
                                    formatEpochTimestampV2(tokenExpiry),
                                    color = FolioVaultPalette.InkMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                        if (accessIssue != null) {
                            StatusMessageV2(accessIssue, danger = true)
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.renewTokenManually(binding) },
                                enabled = !state.isBusy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Renew access")
                            }
                            TextButton(
                                onClick = { unlinkTarget = binding },
                                enabled = !state.isBusy,
                            ) {
                                Text("Remove locally", color = FolioVaultPalette.Danger)
                            }
                        }
                    }
                }
            }
        }
        if (state.errorBanner != null) item { StatusMessageV2(state.errorBanner, danger = true) }
        if (state.statusBanner != null) item { StatusMessageV2(state.statusBanner) }
    }

    unlinkTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) unlinkTarget = null },
            title = { Text("Remove this local grant?") },
            text = {
                Text(
                    "This deletes the encrypted grant record and its local token from this device. It does not revoke the Owner's server-side authorization.",
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isBusy,
                    onClick = {
                        viewModel.unlinkDevice(target)
                        unlinkTarget = null
                    },
                ) { Text("Remove locally") }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isBusy,
                    onClick = { unlinkTarget = null },
                ) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun RecipientLibraryV2(
    bindings: List<PersistedDeviceBinding>,
    grants: BoundGrantState?,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    selected: PersistedDeviceBinding?,
    onDeviceSelect: (String?) -> Unit,
    foldInfo: FolioFoldInfo?,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var unlinkTarget by remember { mutableStateOf<PersistedDeviceBinding?>(null) }
    val filtered = bindings.filter {
        query.isBlank() || it.documentTitle.contains(query, true) ||
            it.recipientLabel.contains(query, true) || it.ownerNote.contains(query, true)
    }
    val selectedInFilter = filtered.firstOrNull { it.deviceId == selected?.deviceId }
        ?: filtered.firstOrNull()

    LaunchedEffect(selectedInFilter?.deviceId) {
        if (selectedInFilter?.deviceId != selected?.deviceId) {
            onDeviceSelect(selectedInFilter?.deviceId)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val splitPane = foldInfo?.orientation != FoldingFeature.Orientation.VERTICAL && maxWidth >= 640.dp && maxHeight >= 520.dp
        if (splitPane) {
            Row(
                Modifier.fillMaxSize().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RecipientGrantListPaneV2(
                    bindings = filtered,
                    allBindingsCount = bindings.size,
                    selected = selectedInFilter,
                    query = query,
                    onQueryChange = { query = it },
                    onAdd = { viewModel.addAnotherDocument(); showAdd = true },
                    onRead = { viewModel.openProtectedDocument(it) },
                    onRenew = { viewModel.renewTokenManually(it) },
                    onSelect = { onDeviceSelect(it.deviceId) },
                    onUnlink = { unlinkTarget = it },
                    busy = state.isBusy,
                    errorBanner = state.errorBanner,
                    statusBanner = state.statusBanner,
                    inlineDetails = false,
                    grants = grants,
                    onReadSelected = { selectedInFilter?.let(viewModel::openProtectedDocument) },
                    onRenewSelected = { selectedInFilter?.let(viewModel::renewTokenManually) },
                    onUnlinkSelected = { selectedInFilter?.let { unlinkTarget = it } },
                    modifier = Modifier.width(280.dp).fillMaxHeight(),
                )
                if (foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL) {
                    Spacer(Modifier.width(foldInfo.hingeWidth.coerceAtLeast(16.dp)))
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (selectedInFilter != null) {
                        RecipientGrantDetailsPaneV2(
                            binding = selectedInFilter,
                            grants = grants,
                            state = state,
                            onRead = { viewModel.openProtectedDocument(selectedInFilter) },
                            onRenew = { viewModel.renewTokenManually(selectedInFilter) },
                            onUnlink = { unlinkTarget = selectedInFilter },
                        )
                    } else {
                        MessagePanelV2(
                            title = "Select a document",
                            body = "Choose a protected grant to review its device binding, token status and access details.",
                        )
                    }
                }
            }
        } else {
            RecipientGrantListPaneV2(
                bindings = filtered,
                allBindingsCount = bindings.size,
                selected = selectedInFilter,
                query = query,
                onQueryChange = { query = it },
                onAdd = { viewModel.addAnotherDocument(); showAdd = true },
                onRead = { viewModel.openProtectedDocument(it) },
                onRenew = { viewModel.renewTokenManually(it) },
                onSelect = { onDeviceSelect(it.deviceId) },
                onUnlink = { unlinkTarget = it },
                busy = state.isBusy,
                errorBanner = state.errorBanner,
                statusBanner = state.statusBanner,
                inlineDetails = true,
                grants = grants,
                onReadSelected = { selectedInFilter?.let(viewModel::openProtectedDocument) },
                onRenewSelected = { selectedInFilter?.let(viewModel::renewTokenManually) },
                onUnlinkSelected = { selectedInFilter?.let { unlinkTarget = it } },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    if (showAdd) RecipientAddGrantDialogV2(
        state = state,
        viewModel = viewModel,
        onDismiss = { showAdd = false },
    )
    unlinkTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!state.isBusy) unlinkTarget = null },
            title = { Text("Remove this grant from this device?") },
            text = { Text("This removes the local device binding. It does not revoke server-side authorization; ask the Owner to revoke the device if access must end.") },
            confirmButton = {
                TextButton(enabled = !state.isBusy, onClick = {
                    viewModel.unlinkDevice(target)
                    unlinkTarget = null
                }) { Text("Remove locally") }
            },
            dismissButton = { TextButton(onClick = { unlinkTarget = null }, enabled = !state.isBusy) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RecipientGrantListPaneV2(
    bindings: List<PersistedDeviceBinding>,
    allBindingsCount: Int,
    selected: PersistedDeviceBinding?,
    query: String,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRead: (PersistedDeviceBinding) -> Unit,
    onRenew: (PersistedDeviceBinding) -> Unit,
    onSelect: (PersistedDeviceBinding) -> Unit,
    onUnlink: (PersistedDeviceBinding) -> Unit,
    busy: Boolean,
    errorBanner: String?,
    statusBanner: String?,
    inlineDetails: Boolean,
    grants: BoundGrantState?,
    onReadSelected: () -> Unit,
    onRenewSelected: () -> Unit,
    onUnlinkSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Button(onClick = onAdd, enabled = !busy) { Text("Add access") }
            }
            Text("${allBindingsCount} device-bound grant(s)", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text("Search grants") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (bindings.isEmpty()) {
            item {
                if (allBindingsCount == 0) {
                    MessagePanelV2(
                        "No document grants yet",
                        "Use Add access to enter the one-time code shared by the Owner.",
                    )
                } else {
                    MessagePanelV2(
                        "No matching grants",
                        "Try another document title, recipient label or note.",
                    )
                }
            }
        } else {
            items(bindings, key = { it.deviceId }) { binding ->
                val active = selected?.deviceId == binding.deviceId
                Surface(
                    modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = binding.deviceId == selected?.deviceId,
                        role = Role.Tab,
                        onClick = { onSelect(binding) },
                    ),
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) Color(0xFFF2F7FC) else Color.White.copy(alpha = 0.94f),
                    border = androidx.compose.foundation.BorderStroke(
                        if (active) 1.5.dp else 1.dp,
                        if (active) FolioVaultPalette.Cobalt.copy(alpha = 0.55f) else FolioVaultPalette.Line,
                    ),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(binding.documentTitle, fontWeight = FontWeight.SemiBold)
                        Text(binding.recipientLabel, color = FolioVaultPalette.InkMuted)
                        Text(
                            "${binding.pageCount} pages · ${binding.keySecurityLevel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = FolioVaultPalette.InkMuted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onRead(binding) }, enabled = !busy) { Text("Read") }
                            OutlinedButton(onClick = { onRenew(binding) }, enabled = !busy) { Text("Renew") }
                        }
                        TextButton(onClick = { onUnlink(binding) }, enabled = !busy) {
                            Text("Remove from this device")
                        }
                    }
                }
            }
        }
        if (inlineDetails && selected != null) {
            item {
                RecipientGrantDetailsCardV2(
                    binding = selected,
                    grants = grants,
                    busy = busy,
                    onRead = onReadSelected,
                    onRenew = onRenewSelected,
                    onUnlink = onUnlinkSelected,
                )
            }
        }
        if (errorBanner != null) item { StatusMessageV2(errorBanner, danger = true) }
        if (statusBanner != null) item { StatusMessageV2(statusBanner) }
    }
}

@Composable
private fun RecipientGrantDetailsPaneV2(
    binding: PersistedDeviceBinding,
    grants: BoundGrantState?,
    state: RecipientUiState,
    onRead: () -> Unit,
    onRenew: () -> Unit,
    onUnlink: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Grant details", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
        item {
            RecipientGrantDetailsCardV2(
                binding = binding,
                grants = grants,
                busy = state.isBusy,
                onRead = onRead,
                onRenew = onRenew,
                onUnlink = onUnlink,
            )
        }
        if (state.errorBanner != null) item { StatusMessageV2(state.errorBanner, danger = true) }
        if (state.statusBanner != null) item { StatusMessageV2(state.statusBanner) }
    }
}

@Composable
private fun RecipientGrantDetailsCardV2(
    binding: PersistedDeviceBinding,
    grants: BoundGrantState?,
    busy: Boolean,
    onRead: () -> Unit,
    onRenew: () -> Unit,
    onUnlink: () -> Unit,
) {
    val issue = grants?.accessIssues?.get(binding.deviceId)
    val activeToken = binding.deviceId in grants?.activeTokenDeviceIds.orEmpty()
    val expiry = grants?.tokenExpiresAtEpochSec?.get(binding.deviceId) ?: 0L
    TintedContentPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(binding.documentTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(binding.recipientLabel, color = FolioVaultPalette.InkMuted)
            if (binding.ownerNote.isNotBlank()) Text(binding.ownerNote)
            Divider(color = FolioVaultPalette.Line)
            Text("${binding.pageCount} pages", color = FolioVaultPalette.InkMuted)
            Text("Device ID: ${binding.deviceId}", style = MaterialTheme.typography.bodySmall)
            Text("Activation reference: ${binding.activationRef}", style = MaterialTheme.typography.bodySmall)
            Text("Key security: ${binding.keySecurityLevel}", style = MaterialTheme.typography.bodySmall)
            Text("Key fingerprint: ${binding.keyFingerprint}", style = MaterialTheme.typography.bodySmall)
            Text(
                if (activeToken) "Token active in app memory" else "Token renewal required",
                color = if (activeToken) FolioVaultPalette.Success else FolioVaultPalette.Warning,
                fontWeight = FontWeight.Medium,
            )
            if (expiry > 0L) Text(
                "Token expiry: ${formatEpochTimestampV2(expiry)}",
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkMuted,
            )
            if (issue != null) StatusMessageV2(issue, danger = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRead, enabled = !busy && issue == null) { Text("Read") }
                OutlinedButton(onClick = onRenew, enabled = !busy) { Text("Renew access") }
            }
            TextButton(onClick = onUnlink, enabled = !busy) { Text("Remove local grant") }
        }
    }
}

@Composable
private fun RecipientAddGrantDialogV2(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    onDismiss: () -> Unit,
) {
    var server by rememberSaveable { mutableStateOf(state.serverUrl) }
    // Activation codes are credentials: keep them out of saved-instance state.
    var code by remember { mutableStateOf("") }
    var activationSubmitted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isAddingDocument, state.isBusy, state.errorBanner) {
        if (activationSubmitted && !state.isAddingDocument && !state.isBusy && state.errorBanner == null) {
            onDismiss()
        }
    }
    AlertDialog(
        onDismissRequest = { if (!state.isBusy) { viewModel.cancelAddingDocument(); onDismiss() } },
        title = { Text("Add another document") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(server, { server = it }, label = { Text("Vault server URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(code, {
                    code = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' }.take(19)
                    viewModel.updateActivationCode(code)
                }, label = { Text("One-time activation code") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii))
                if (state.errorBanner != null) StatusMessageV2(state.errorBanner, danger = true)
            }
        },
        confirmButton = {
            Button(enabled = !state.isBusy && code.isNotBlank(), onClick = {
                viewModel.updateServerUrl(server)
                viewModel.updateActivationCode(code)
                activationSubmitted = true
                viewModel.activateDevice()
            }) { Text("Activate") }
        },
        dismissButton = { TextButton(onClick = { viewModel.cancelAddingDocument(); onDismiss() }, enabled = !state.isBusy) { Text("Cancel") } },
    )
}

@Composable
private fun RecipientGrantRowV2(
    binding: PersistedDeviceBinding,
    grants: BoundGrantState?,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
) {
    val issue = grants?.accessIssues?.get(binding.deviceId)
    TintedContentPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(binding.documentTitle, fontWeight = FontWeight.SemiBold)
            Text(binding.recipientLabel, color = FolioVaultPalette.InkMuted)
            Text("${binding.pageCount} pages · ${binding.keySecurityLevel}", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
            val activeToken = binding.deviceId in grants?.activeTokenDeviceIds.orEmpty()
            Text(
                if (activeToken) "Access token active in memory"
                else "Token renewal required",
                color = if (activeToken) FolioVaultPalette.Success else FolioVaultPalette.Warning,
                style = MaterialTheme.typography.labelSmall,
            )
            val expiry = grants?.tokenExpiresAtEpochSec?.get(binding.deviceId) ?: 0L
            if (expiry > 0L) Text(
                "Token expiry: ${formatEpochTimestampV2(expiry)}",
                color = FolioVaultPalette.InkMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            if (issue != null) StatusMessageV2(issue, danger = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.openProtectedDocument(binding) }, enabled = !state.isBusy && issue == null) { Text("Read") }
                OutlinedButton(onClick = { viewModel.renewTokenManually(binding) }, enabled = !state.isBusy) { Text("Renew") }
            }
        }
    }
}

@Composable
private fun RecipientMessagesV2(
    bindings: List<PersistedDeviceBinding>,
    selected: PersistedDeviceBinding?,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    foldInfo: FolioFoldInfo?,
) {
    var target by remember(selected?.deviceId) { mutableStateOf(selected) }
    val timeline = state.chatTimeline?.takeIf {
        state.chatBindingDeviceId == target?.deviceId
    }
    BackHandler(enabled = target != null) {
        target = null
        viewModel.clearChatState()
    }
    LaunchedEffect(target?.deviceId, state.isChatBusy, state.chatBindingDeviceId) {
        val activeTarget = target
        if (
            activeTarget != null &&
            !state.isChatBusy &&
            state.chatBindingDeviceId != activeTarget.deviceId
        ) {
            viewModel.loadChatTimeline(activeTarget)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val splitPane = foldInfo?.orientation != FoldingFeature.Orientation.VERTICAL && maxWidth >= 640.dp && maxHeight >= 520.dp
        if (splitPane) {
            Row(
                Modifier.fillMaxSize().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RecipientChatGrantPaneV2(
                    bindings = bindings,
                    target = target,
                    onSelect = { target = it },
                    modifier = Modifier.width(280.dp).fillMaxHeight(),
                )
                if (foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL) {
                    Spacer(Modifier.width(foldInfo.hingeWidth.coerceAtLeast(16.dp)))
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    RecipientChatThreadPaneV2(
                        target = target,
                        timeline = timeline,
                        state = state,
                        viewModel = viewModel,
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("Messages", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        bindings.forEach { binding ->
                            val active = binding.deviceId == target?.deviceId
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = active,
                                        role = Role.Tab,
                                        onClick = { target = binding },
                                    ),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) FolioVaultPalette.Ice else Color.White.copy(alpha = 0.74f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (active) FolioVaultPalette.Cobalt.copy(alpha = 0.48f) else FolioVaultPalette.Line,
                                ),
                            ) {
                                Text(
                                    binding.documentTitle,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    color = if (active) FolioVaultPalette.CobaltDeep else FolioVaultPalette.Ink,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    RecipientChatThreadPaneV2(
                        target = target,
                        timeline = timeline,
                        state = state,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipientChatGrantPaneV2(
    bindings: List<PersistedDeviceBinding>,
    target: PersistedDeviceBinding?,
    onSelect: (PersistedDeviceBinding) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Document conversations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("Choose the document grant for this conversation.", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
        }
        items(bindings, key = { it.deviceId }) { binding ->
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onSelect(binding) },
                shape = RoundedCornerShape(16.dp),
                color = if (binding.deviceId == target?.deviceId) Color.White else Color.White.copy(alpha = 0.62f),
                border = if (binding.deviceId == target?.deviceId) {
                    androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.Cobalt)
                } else {
                    androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.Line)
                },
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(binding.documentTitle, fontWeight = FontWeight.SemiBold)
                    Text(binding.recipientLabel, color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun RecipientChatThreadPaneV2(
    target: PersistedDeviceBinding?,
    timeline: ChatTimelineResponseDto?,
    state: RecipientUiState,
    viewModel: RecipientViewModel,
) {
    var opening by rememberSaveable(target?.deviceId) { mutableStateOf("") }
    var draft by rememberSaveable(target?.deviceId) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val chatKey = timeline?.conversationId ?: target?.deviceId
    var hasInitialScroll by remember(chatKey) { mutableStateOf(false) }
    val followLatest = remember(chatKey) { mutableStateOf(true) }
    val latestMessageId = timeline?.messages?.lastOrNull()?.id

    LaunchedEffect(listState, chatKey) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            layout.totalItemsCount > 0 && lastVisible >= layout.totalItemsCount - 2
        }.distinctUntilChanged().collect { atLatest ->
            if (hasInitialScroll) followLatest.value = atLatest
        }
    }
    LaunchedEffect(chatKey, latestMessageId, timeline?.requests?.size) {
        if (timeline != null) {
            val itemCount = snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
            if (!hasInitialScroll) {
                listState.scrollToItem(itemCount - 1)
                hasInitialScroll = true
                followLatest.value = true
            } else if (followLatest.value) {
                listState.animateScrollToItem(itemCount - 1)
            }
        }
    }
    LaunchedEffect(state.chatStatus, target?.deviceId) {
        if (state.chatStatus == "Message sent.") draft = ""
        if (
            state.chatStatus == "Chat request sent to the Owner." ||
            state.chatStatus == "Request submitted. Refresh to view its status."
        ) opening = ""
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (target == null) {
            item {
                MessagePanelV2("No document selected", "Activate a document grant before starting a conversation.")
            }
        } else if (timeline == null) {
            item {
                TintedContentPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Start a chat request", fontWeight = FontWeight.SemiBold)
                        Text(
                            "The Owner must accept the request before message exchange is enabled.",
                            color = FolioVaultPalette.InkMuted,
                        )
                        OutlinedTextField(
                            value = opening,
                            onValueChange = { opening = it.take(2000) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Opening message") },
                            minLines = 2,
                            enabled = !state.isChatBusy,
                        )
                        Button(
                            onClick = { viewModel.startChatRequest(target, opening.trim()) },
                            enabled = !state.isChatBusy && opening.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Send request") }
                    }
                }
            }
        } else {
            item {
                Text(target.documentTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                PresenceLineV2(
                    label = "Owner",
                    online = timeline.presence.ownerOnline,
                    lastActiveAt = timeline.presence.ownerLastActiveAt,
                )
            }
            items(timeline.requests, key = { it.id }) { request ->
                if (request.status == "pending" && request.senderRole == "owner") {
                    TintedContentPanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Owner chat request", fontWeight = FontWeight.SemiBold)
                            Text(request.initialMessage?.body ?: "Opening message")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.decideChatRequest(target, request.id, true) },
                                    enabled = !state.isChatBusy,
                                ) { Text("Accept") }
                                OutlinedButton(
                                    onClick = { viewModel.decideChatRequest(target, request.id, false) },
                                    enabled = !state.isChatBusy,
                                ) { Text("Decline") }
                            }
                        }
                    }
                }
            }
            items(timeline.messages, key = { it.id }) { message ->
                MessageBubbleV2(
                    sender = message.senderLabel,
                    body = message.body,
                    isMine = message.senderRole == "recipient",
                    moderationStatus = message.moderationStatus,
                    createdAt = message.createdAt,
                    readAt = message.readAt,
                )
            }
            item {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(4000) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Message") },
                    minLines = 2,
                    enabled = !state.isChatBusy,
                )
                Button(
                    onClick = { viewModel.sendChatMessage(target, draft.trim()) },
                    enabled = !state.isChatBusy && draft.isNotBlank() && timeline.requestStatus == "accepted",
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send message") }
                if (timeline.requestStatus != "accepted") {
                    Text("Chat messages become available after the request is accepted.", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (state.isChatBusy) item { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) }
        if (state.chatError != null) {
            item {
                StatusMessageV2(state.chatError, danger = true)
                if (target != null && timeline == null) {
                    TextButton(
                        onClick = { viewModel.loadChatTimeline(target) },
                        enabled = !state.isChatBusy,
                    ) { Text("Retry conversation status") }
                }
            }
        }
        if (state.chatStatus != null) item { StatusMessageV2(state.chatStatus) }
    }
}

private fun areSystemAnimationsEnabled(context: Context): Boolean {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }
    } catch (_: Exception) {
        true
    }
}

@Composable
private fun ReaderControlsV2(
    compact: Boolean,
    currentPage: Int,
    totalPages: Int,
    zoom: Float,
    interactionEnabled: Boolean,
    lampEnabled: Boolean,
    closeEnabled: Boolean,
    onNavigateToPage: (Int) -> Unit,
    onZoomChange: (Float) -> Unit,
    onToggleLamp: () -> Unit,
    onClose: () -> Unit,
) {
    if (compact) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TextButton(
                onClick = { onNavigateToPage(currentPage - 1) },
                enabled = interactionEnabled && currentPage > 1,
            ) { Text("Previous page") }
            TextButton(
                onClick = { onNavigateToPage(currentPage + 1) },
                enabled = interactionEnabled && currentPage < totalPages,
            ) { Text("Next page") }
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(24.dp)
                    .background(FolioVaultPalette.Line),
            )
            TextButton(
                onClick = { onZoomChange((zoom - 0.25f).coerceAtLeast(1f)) },
                enabled = interactionEnabled && zoom > 1.001f,
            ) { Text("Zoom out") }
            Text(
                "${(zoom * 100).toInt()}%",
                modifier = Modifier.padding(horizontal = 4.dp),
                color = FolioVaultPalette.InkMuted,
                style = MaterialTheme.typography.labelMedium,
            )
            TextButton(
                onClick = { onZoomChange((zoom + 0.25f).coerceAtMost(3.5f)) },
                enabled = interactionEnabled && zoom < 3.499f,
            ) { Text("Zoom in") }
            TextButton(
                onClick = { onZoomChange(1f) },
                enabled = interactionEnabled && zoom > 1.001f,
            ) { Text("Reset zoom") }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Page navigation", style = MaterialTheme.typography.labelLarge, color = FolioVaultPalette.InkMuted)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onNavigateToPage(currentPage - 1) },
                    enabled = interactionEnabled && currentPage > 1,
                    modifier = Modifier.weight(1f),
                ) { Text("Previous") }
                Button(
                    onClick = { onNavigateToPage(currentPage + 1) },
                    enabled = interactionEnabled && currentPage < totalPages,
                    modifier = Modifier.weight(1f),
                ) { Text("Next") }
            }
            Text(
                "Page $currentPage of $totalPages",
                color = FolioVaultPalette.InkMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            Divider(color = FolioVaultPalette.Line)
            Text("Reading scale", style = MaterialTheme.typography.labelLarge, color = FolioVaultPalette.InkMuted)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(
                    onClick = { onZoomChange((zoom - 0.25f).coerceAtLeast(1f)) },
                    enabled = interactionEnabled && zoom > 1.001f,
                ) { Text("−") }
                Text(
                    "${(zoom * 100).toInt()}%",
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                )
                TextButton(
                    onClick = { onZoomChange((zoom + 0.25f).coerceAtMost(3.5f)) },
                    enabled = interactionEnabled && zoom < 3.499f,
                ) { Text("+") }
            }
            TextButton(
                onClick = { onZoomChange(1f) },
                enabled = interactionEnabled && zoom > 1.001f,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Reset zoom") }
            Divider(color = FolioVaultPalette.Line)
            OutlinedButton(
                onClick = onToggleLamp,
                enabled = interactionEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        stateDescription = if (lampEnabled) "Lamp lowered and on" else "Lamp retracted and off"
                    },
            ) {
                Text(if (lampEnabled) "Retract reading lamp" else "Lower reading lamp")
            }
            Text(
                if (lampEnabled) "Lamp lowered · illumination active" else "Lamp retracted · neutral reading light",
                color = FolioVaultPalette.InkMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(
                onClick = onClose,
                enabled = closeEnabled,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Close protected reader") }
        }
    }
}

@Composable
private fun ProtectedReaderV2(
    foldInfo: FolioFoldInfo?,
    viewer: ViewerState,
    closeRequested: Boolean,
    onRequestClose: () -> Unit,
    onClosed: () -> Unit,
    onRequestPage: (Int) -> Unit,
    onMarkPageVisible: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var lampEnabled by rememberSaveable { mutableStateOf(true) }
    var readerZoom by rememberSaveable { mutableStateOf(1f) }
    val lampTravel = remember { Animatable(0f) }
    val context = LocalContext.current
    val interactionEnabled = !closeRequested && !viewer.isPrivacyVeilActive
    val documentTitle = viewer.documentBinding?.documentTitle ?: "Protected document"

    LaunchedEffect(lampEnabled, closeRequested, viewer.isPrivacyVeilActive) {
        val target = if (lampEnabled && !closeRequested && !viewer.isPrivacyVeilActive) 1f else 0f
        if (areSystemAnimationsEnabled(context)) {
            lampTravel.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        } else {
            lampTravel.snapTo(target)
        }
        if (closeRequested && lampTravel.value <= 0.001f) onClosed()
    }

    LaunchedEffect(viewer.documentBinding?.deviceId, viewer.documentBinding?.documentId) {
        readerZoom = 1f
        listState.scrollToItem(0)
    }

    LaunchedEffect(listState, viewer.isPrivacyVeilActive, closeRequested) {
        if (!viewer.isPrivacyVeilActive && !closeRequested) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { index -> onMarkPageVisible(index + 1) }
        }
    }

    fun navigateToPage(page: Int) {
        if (page !in 1..viewer.totalPages || !interactionEnabled) return
        onRequestPage(page)
        onMarkPageVisible(page)
        scope.launch { listState.animateScrollToItem(page - 1) }
    }


    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(FolioVaultPalette.Pearl),
    ) {
        val bookMetrics = rememberBookPaneMetricsV2(foldInfo, maxWidth)
        val tabletopMetrics = rememberTabletopPaneMetricsV2(foldInfo, maxHeight)
        when {
            bookMetrics != null -> {
                Row(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .width(bookMetrics.leftPaneWidth)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FoldPaneHeaderV2(
                            title = "Protected reader",
                            subtitle = documentTitle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TintedContentPanel(Modifier.fillMaxWidth()) {
                            Column(
                                Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Reading controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                ReaderControlsV2(
                                    compact = false,
                                    currentPage = viewer.currentPage,
                                    totalPages = viewer.totalPages,
                                    zoom = readerZoom,
                                    interactionEnabled = interactionEnabled,
                                    lampEnabled = lampEnabled,
                                    closeEnabled = !closeRequested,
                                    onNavigateToPage = ::navigateToPage,
                                    onZoomChange = { readerZoom = it },
                                    onToggleLamp = { lampEnabled = !lampEnabled },
                                    onClose = onRequestClose,
                                )
                            }
                        }
                    }
                    Spacer(
                        Modifier
                            .width(bookMetrics.hingeGutter)
                            .fillMaxHeight()
                            .background(Color(0xFFE7E8E4)),
                    )
                    Box(Modifier.width(bookMetrics.rightPaneWidth).fillMaxHeight()) {
                        ReaderPageAreaV2(
                            viewer = viewer,
                            listState = listState,
                            readerZoom = readerZoom,
                            interactionEnabled = interactionEnabled,
                            lampProgress = lampTravel.value,
                            onZoomChange = { readerZoom = it },
                            onRequestPage = onRequestPage,
                            onRetryPage = onRetryPage,
                        )
                    }
                }
            }
            tabletopMetrics != null -> {
                FoldTabletopLayoutV2(
                    metrics = tabletopMetrics,
                    topPane = {
                        Column(Modifier.fillMaxSize()) {
                            FoldPaneHeaderV2(
                                title = documentTitle,
                                subtitle = "Protected document · Page ${viewer.currentPage} of ${viewer.totalPages}",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                ReaderPageAreaV2(
                                    viewer = viewer,
                                    listState = listState,
                                    readerZoom = readerZoom,
                                    interactionEnabled = interactionEnabled,
                                    lampProgress = lampTravel.value,
                                    onZoomChange = { readerZoom = it },
                                    onRequestPage = onRequestPage,
                                    onRetryPage = onRetryPage,
                                )
                            }
                        }
                    },
                    bottomPane = {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .imePadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "Reading controls",
                                modifier = Modifier.semantics { heading() },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            ReaderControlsV2(
                                compact = false,
                                currentPage = viewer.currentPage,
                                totalPages = viewer.totalPages,
                                zoom = readerZoom,
                                interactionEnabled = interactionEnabled,
                                lampEnabled = lampEnabled,
                                closeEnabled = !closeRequested,
                                onNavigateToPage = ::navigateToPage,
                                onZoomChange = { readerZoom = it },
                                onToggleLamp = { lampEnabled = !lampEnabled },
                                onClose = onRequestClose,
                            )
                        }
                    },
                )
            }
            foldInfo?.orientation == FoldingFeature.Orientation.HORIZONTAL && maxHeight >= 600.dp -> {
                MessagePanelV2(
                    title = "Expand the tabletop reading area",
                    body = "The available top and bottom panels are too short for protected PDF pages and reading controls. Expand the app window or close the Reader.",
                    action = "Close Reader",
                    onAction = onRequestClose,
                )
            }
            foldInfo?.orientation == FoldingFeature.Orientation.VERTICAL && maxWidth >= 600.dp -> {
                MessagePanelV2(
                    title = "Expand the reading window",
                    body = "The current app window does not have enough space on both sides of the fold for protected reading controls and the PDF page workspace. Expand the window or close the Reader.",
                    action = "Close Reader",
                    onAction = onRequestClose,
                )
            }
            else -> {
                Column(Modifier.fillMaxSize().imePadding()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(documentTitle, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(
                                "Page ${viewer.currentPage} of ${viewer.totalPages}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FolioVaultPalette.InkMuted,
                            )
                        }
                        TextButton(
                            onClick = { lampEnabled = !lampEnabled },
                            enabled = interactionEnabled,
                            modifier = Modifier.semantics {
                                stateDescription = if (lampEnabled) "Lamp lowered and on" else "Lamp retracted and off"
                            },
                        ) {
                            Text(if (lampEnabled) "Retract lamp" else "Lower lamp")
                        }
                        TextButton(onClick = onRequestClose, enabled = !closeRequested) {
                            Text("Close reader")
                        }
                    }
                    Divider(color = FolioVaultPalette.Line)
                    ReaderControlsV2(
                        compact = true,
                        currentPage = viewer.currentPage,
                        totalPages = viewer.totalPages,
                        zoom = readerZoom,
                        interactionEnabled = interactionEnabled,
                        lampEnabled = lampEnabled,
                        closeEnabled = !closeRequested,
                        onNavigateToPage = ::navigateToPage,
                        onZoomChange = { readerZoom = it },
                        onToggleLamp = { lampEnabled = !lampEnabled },
                        onClose = onRequestClose,
                    )
                    Divider(color = FolioVaultPalette.Line)
                    if (foldInfo?.orientation == FoldingFeature.Orientation.HORIZONTAL) {
                        Spacer(Modifier.height(foldInfo.hingeHeight.coerceAtLeast(16.dp)))
                    }
                    ReaderPageAreaV2(
                        viewer = viewer,
                        listState = listState,
                        readerZoom = readerZoom,
                        interactionEnabled = interactionEnabled,
                        lampProgress = lampTravel.value,
                        onZoomChange = { readerZoom = it },
                        onRequestPage = onRequestPage,
                        onRetryPage = onRetryPage,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderPageAreaV2(
    viewer: ViewerState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    readerZoom: Float,
    interactionEnabled: Boolean,
    lampProgress: Float,
    onZoomChange: (Float) -> Unit,
    onRequestPage: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
) {
    if (viewer.isPrivacyVeilActive) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(24.dp)
                .semantics {
                    stateDescription = "Protected document pages hidden while app was not in foreground"
                },
            contentAlignment = Alignment.Center,
        ) {
            OpalGlassPanel(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Protected content is hidden", fontWeight = FontWeight.SemiBold)
                    Text(
                        "The page cache was cleared while the app was away from the foreground.",
                        color = FolioVaultPalette.InkMuted,
                    )
                }
            }
        }
    } else {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = interactionEnabled,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(viewer.totalPages) { index ->
                    val page = index + 1
                    LaunchedEffect(page, interactionEnabled) {
                        if (interactionEnabled) onRequestPage(page)
                    }
                    Box(
                        Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProtectedPdfPageV2(
                            page = page,
                            bitmap = viewer.pageBitmaps[page],
                            loading = page in viewer.loadingPages || (page == viewer.currentPage && viewer.isLoadingPage),
                            error = viewer.pageErrors[page],
                            zoom = readerZoom,
                            interactionEnabled = interactionEnabled,
                            onZoomChange = onZoomChange,
                            onRetry = { onRetryPage(page) },
                            modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp),
                        )
                    }
                }
            }
            if (lampProgress > 0.01f) {
                ReaderLampLightV2(
                    progress = lampProgress,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun ReaderLampLightV2(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier) {
        val travel = progress.coerceIn(0f, 1f)
        if (travel <= 0.001f) return@Canvas

        val x = size.width * 0.80f
        val cableTop = 0f
        val cableLength = 66.dp.toPx() * travel
        val shadeTop = cableTop + cableLength
        val shadeWidth = 62.dp.toPx()
        val shadeHeight = 19.dp.toPx()
        val connectorHeight = 9.dp.toPx()
        val bulbCenter = androidx.compose.ui.geometry.Offset(
            x,
            shadeTop + shadeHeight + connectorHeight + 3.dp.toPx(),
        )

        // The light field remains deliberately low intensity so PDF text stays legible.
        // It is driven by the same progress as the cable, fixture body and bulb.
        val pageGlow = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFEBC6).copy(alpha = 0.075f * travel),
                Color(0xFFFFF6E6).copy(alpha = 0.035f * travel),
                Color.Transparent,
            ),
            center = androidx.compose.ui.geometry.Offset(x, shadeTop + 108.dp.toPx()),
            radius = (size.width * 0.40f).coerceAtLeast(120.dp.toPx()),
        )
        drawRect(pageGlow)

        drawLine(
            color = Color(0xFF73889A).copy(alpha = 0.80f * travel),
            start = androidx.compose.ui.geometry.Offset(x, cableTop),
            end = androidx.compose.ui.geometry.Offset(x, shadeTop),
            strokeWidth = 1.8.dp.toPx(),
        )

        val connector = androidx.compose.ui.geometry.Rect(
            x - 6.dp.toPx(),
            shadeTop - connectorHeight,
            x + 6.dp.toPx(),
            shadeTop + 2.dp.toPx(),
        )
        drawRoundRect(
            color = Color(0xFFD6E0E7).copy(alpha = travel),
            topLeft = connector.topLeft,
            size = connector.size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.90f * travel),
            topLeft = connector.topLeft,
            size = connector.size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8.dp.toPx()),
        )

        val shadePath = androidx.compose.ui.graphics.Path().apply {
            moveTo(x - shadeWidth * 0.5f, shadeTop)
            lineTo(x + shadeWidth * 0.5f, shadeTop)
            lineTo(x + shadeWidth * 0.34f, shadeTop + shadeHeight)
            quadraticTo(
                x,
                shadeTop + shadeHeight + 4.dp.toPx(),
                x - shadeWidth * 0.34f,
                shadeTop + shadeHeight,
            )
            close()
        }
        drawPath(
            path = shadePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFCFDFC),
                    Color(0xFFD9E5EA),
                    Color(0xFFF8F0E3),
                ),
                startY = shadeTop,
                endY = shadeTop + shadeHeight + 4.dp.toPx(),
            ),
            alpha = travel,
        )
        drawPath(
            path = shadePath,
            color = Color.White.copy(alpha = 0.92f * travel),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
        )
        drawLine(
            color = Color(0xFFB6C7D1).copy(alpha = 0.72f * travel),
            start = androidx.compose.ui.geometry.Offset(x - shadeWidth * 0.34f, shadeTop + shadeHeight),
            end = androidx.compose.ui.geometry.Offset(x + shadeWidth * 0.34f, shadeTop + shadeHeight),
            strokeWidth = 1.1.dp.toPx(),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF4D7).copy(alpha = 0.72f * travel),
                    Color(0xFFFFD98F).copy(alpha = 0.30f * travel),
                    Color.Transparent,
                ),
                center = bulbCenter,
                radius = 26.dp.toPx(),
            ),
            radius = 26.dp.toPx(),
            center = bulbCenter,
        )
        drawCircle(
            color = Color(0xFFFFF6DF).copy(alpha = 0.96f * travel),
            radius = 4.5.dp.toPx(),
            center = bulbCenter,
        )
    }
}

@Composable
private fun ProtectedPdfPageV2(
    page: Int,
    bitmap: android.graphics.Bitmap?,
    loading: Boolean,
    error: String?,
    zoom: Float,
    interactionEnabled: Boolean,
    onZoomChange: (Float) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var offset by remember(page) { mutableStateOf(Offset.Zero) }
    var viewport by remember(page) { mutableStateOf(IntSize.Zero) }
    val latestZoom = rememberUpdatedState(zoom)
    val latestOffset = rememberUpdatedState(offset)
    val latestOnZoomChange = rememberUpdatedState(onZoomChange)

    LaunchedEffect(zoom, viewport) {
        if (zoom <= 1.001f || viewport == IntSize.Zero) {
            offset = Offset.Zero
        } else {
            val maxX = viewport.width * (zoom - 1f) / 2f
            val maxY = viewport.height * (zoom - 1f) / 2f
            offset = Offset(
                x = offset.x.coerceIn(-maxX, maxX),
                y = offset.y.coerceIn(-maxY, maxY),
            )
        }
    }

    TintedContentPanel(modifier.fillMaxWidth().widthIn(max = 820.dp)) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                bitmap != null && !bitmap.isRecycled -> {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Protected document page $page. Use the reader zoom controls or pinch to zoom.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { viewport = it }
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = offset.x
                                translationY = offset.y
                            }
                            .pointerInput(page, interactionEnabled) {
                                if (interactionEnabled) awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break

                                        if (pressed.size >= 2 || latestZoom.value > 1.001f) {
                                            val currentCenter = Offset(
                                                pressed.map { it.position.x }.average().toFloat(),
                                                pressed.map { it.position.y }.average().toFloat(),
                                            )
                                            val previousCenter = Offset(
                                                pressed.map { it.previousPosition.x }.average().toFloat(),
                                                pressed.map { it.previousPosition.y }.average().toFloat(),
                                            )
                                            val pan = currentCenter - previousCenter
                                            val zoomFactor = if (pressed.size >= 2) {
                                                val currentDistance = pressed.map { (it.position - currentCenter).getDistance() }.average().toFloat()
                                                val previousDistance = pressed.map { (it.previousPosition - previousCenter).getDistance() }.average().toFloat()
                                                if (previousDistance > 0.5f) currentDistance / previousDistance else 1f
                                            } else 1f

                                            val nextZoom = (latestZoom.value * zoomFactor).coerceIn(1f, 3.5f)
                                            latestOnZoomChange.value(nextZoom)
                                            if (nextZoom <= 1.001f || viewport == IntSize.Zero) {
                                                offset = Offset.Zero
                                            } else {
                                                val maxX = viewport.width * (nextZoom - 1f) / 2f
                                                val maxY = viewport.height * (nextZoom - 1f) / 2f
                                                val previousOffset = latestOffset.value
                                                offset = Offset(
                                                    x = (previousOffset.x + pan.x).coerceIn(-maxX, maxX),
                                                    y = (previousOffset.y + pan.y).coerceIn(-maxY, maxY),
                                                )
                                            }
                                            pressed.forEach { it.consume() }
                                        }
                                    }
                                }
                            },
                        contentScale = ContentScale.FillWidth,
                    )
                }
                error != null -> {
                    Text(error, color = FolioVaultPalette.Danger)
                    TextButton(onClick = onRetry, enabled = interactionEnabled) { Text("Retry page") }
                }
                loading -> CircularProgressIndicator(Modifier.padding(28.dp))
                else -> Text("Loading page $page…", modifier = Modifier.padding(24.dp), color = FolioVaultPalette.InkMuted)
            }
            Text("Page $page", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
        }
    }
}


@Composable
private fun DocumentRowV2(doc: OwnerDocumentItemDto, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.Line),
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(doc.title, fontWeight = FontWeight.SemiBold, color = FolioVaultPalette.Ink)
            Text(doc.recipientLabel, color = FolioVaultPalette.InkMuted)
            Text("${doc.pageCount} pages · ${formatBytesV2(doc.fileSizeBytes)} · ${if (doc.isEnabled) "Enabled" else "Disabled"}", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
        }
    }
}

@Composable
private fun DeviceRowV2(device: DeviceSummaryDto, busy: Boolean, onRevoke: () -> Unit) {
    var confirm by rememberSaveable(device.deviceId) { mutableStateOf(false) }
    TintedContentPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(device.deviceLabel, fontWeight = FontWeight.SemiBold)
            Text("${device.keyAlgorithm} · ${device.keySecurityLevel}", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
            Text("Fingerprint: ${device.keyFingerprint}", style = MaterialTheme.typography.bodySmall)
            Text("Bound: ${formatIsoTimestampV2(device.createdAt)}", style = MaterialTheme.typography.bodySmall)
            Text("Last seen: ${formatIsoTimestampV2(device.lastSeenAt)}", style = MaterialTheme.typography.bodySmall)
            if (device.revokedAt != null) {
                Text("Revoked: ${formatIsoTimestampV2(device.revokedAt)}", color = FolioVaultPalette.Danger, style = MaterialTheme.typography.bodySmall)
            }
            if (!device.isRevoked) OutlinedButton(onClick = { confirm = true }, enabled = !busy) { Text("Revoke device…") }
            else Text("Revoked", color = FolioVaultPalette.Danger)
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirm = false },
            title = { Text("Revoke device?") },
            text = { Text("The Owner's action revokes this device's access on the server.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = { confirm = false; onRevoke() }) {
                    Text(if (busy) "Revoking…" else "Revoke")
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }, enabled = !busy) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ConversationRowV2(
    conversation: ChatConversationItemDto,
    onClick: () -> Unit,
) {
    val hasUnread = conversation.unreadCount > 0
    val isPending = conversation.status.equals("pending", ignoreCase = true)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (hasUnread) Color.White.copy(alpha = 0.98f) else Color.White.copy(alpha = 0.90f),
        border = androidx.compose.foundation.BorderStroke(
            if (hasUnread) 1.4.dp else 1.dp,
            if (hasUnread) FolioVaultPalette.Cobalt.copy(alpha = 0.34f) else FolioVaultPalette.Line,
        ),
    ) {
        Column(
            Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    conversation.documentTitle,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasUnread) {
                    Surface(
                        shape = CircleShape,
                        color = FolioVaultPalette.CobaltDeep,
                    ) {
                        Text(
                            conversation.unreadCount.toString(),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Text(
                conversation.recipientLabel,
                color = FolioVaultPalette.InkMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val preview = conversation.lastMessage
            Text(
                preview?.let { "${it.senderLabel}: ${it.body}" } ?: "No messages yet",
                style = MaterialTheme.typography.bodySmall,
                color = FolioVaultPalette.InkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPending) FolioVaultPalette.OpalRose else FolioVaultPalette.Ice,
                ) {
                    Text(
                        if (isPending) "Request pending" else "Active",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = if (isPending) FolioVaultPalette.Danger else FolioVaultPalette.CobaltDeep,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    formatIsoTimestampV2(conversation.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun PresenceLineV2(
    label: String,
    online: Boolean,
    lastActiveAt: String?,
) {
    TintedContentPanel(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(8.dp).clip(CircleShape)
                    .background(if (online) FolioVaultPalette.Success else FolioVaultPalette.InkMuted),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (online) "$label currently active" else "$label · last active ${formatIsoTimestampV2(lastActiveAt)}",
                color = FolioVaultPalette.InkMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun MessageBubbleV2(
    sender: String,
    body: String,
    isMine: Boolean,
    moderationStatus: String,
    createdAt: String,
    readAt: String?,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f),
            shape = RoundedCornerShape(18.dp),
            color = if (isMine) Color(0xFFE5EEF9) else Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.Line),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(sender, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                Text(body)
                Text(
                    "Sent ${formatIsoTimestampV2(createdAt)}",
                    color = FolioVaultPalette.InkMuted,
                    style = MaterialTheme.typography.labelSmall,
                )
                if (isMine && moderationStatus == "approved" && readAt != null) {
                    Text(
                        "Read ${formatIsoTimestampV2(readAt)}",
                        color = FolioVaultPalette.CobaltDeep,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Text(moderationStatus, color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun MetricV2(label: String, value: String) {
    Column {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = FolioVaultPalette.CobaltDeep)
        Text(label, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
    }
}

@Composable
private fun LoadingPanelV2(message: String) {
    TintedContentPanel(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            Text(message, color = FolioVaultPalette.InkMuted)
        }
    }
}

@Composable
private fun MessagePanelV2(
    title: String,
    body: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    TintedContentPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, color = FolioVaultPalette.InkMuted)
            if (action != null && onAction != null) OutlinedButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun StatusMessageV2(message: String, danger: Boolean = false) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(14.dp),
        color = if (danger) Color(0xFFFFEEEE) else Color(0xFFEAF3F0),
    ) {
        Text(
            message,
            modifier = Modifier.padding(12.dp),
            color = if (danger) FolioVaultPalette.Danger else FolioVaultPalette.Success,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun formatEpochTimestampV2(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "Not active"
    return try {
        DateFormat.getDateTimeInstance().format(Date(epochSeconds * 1000L))
    } catch (_: Exception) {
        "Not available"
    }
}

private fun formatIsoTimestampV2(value: String?): String {
    if (value.isNullOrBlank()) return "Not reported"
    return try {
        // The backend emits ISO-8601 timestamps with either Z or an explicit offset.
        // Normalize arbitrary fractional precision to milliseconds before parsing so
        // java.text.SimpleDateFormat remains compatible with the app's minSdk 24.
        val match = Regex(
            "^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})(?:\\.(\\d+))?(Z|[+-]\\d{2}:?\\d{2})$",
        ).matchEntire(value) ?: return value
        val base = match.groupValues[1]
        val fraction = match.groupValues[2].padEnd(3, '0').take(3)
        val originalOffset = match.groupValues[3]
        val offset = when {
            originalOffset == "Z" -> "Z"
            originalOffset.length == 5 -> originalOffset.substring(0, 3) + ":" + originalOffset.substring(3)
            else -> originalOffset
        }
        val normalized = "$base.$fraction$offset"
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.ROOT).apply {
            isLenient = false
        }
        val position = ParsePosition(0)
        val parsed = parser.parse(normalized, position)
        if (parsed != null && position.index == normalized.length) {
            DateFormat.getDateTimeInstance().format(parsed)
        } else {
            value
        }
    } catch (_: Exception) {
        value
    }
}

private fun formatBytesV2(bytes: Int): String = when {
    bytes >= 1024 * 1024 -> "${"%.1f".format(bytes / (1024f * 1024f))} MiB"
    bytes >= 1024 -> "${"%.0f".format(bytes / 1024f)} KiB"
    else -> "$bytes B"
}

@Composable
private fun OwnerActivationCodeDialogV2(
    code: String?,
    expiresAt: String?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }
    DisposableEffect(code) {
        onDispose {
            if (code != null) {
                val clipText = try {
                    clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                } catch (_: Exception) {
                    null
                }
                if (clipText == code) clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }
    if (code != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("One-time activation code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(code, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = FolioVaultPalette.CobaltDeep)
                    Text("Expires: ${formatIsoTimestampV2(expiresAt)}", color = FolioVaultPalette.InkMuted)
                    Text("Share this code privately. It is shown once by the server.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setPrimaryClip(ClipData.newPlainText("FolioVault activation code", code))
                }) { Text("Copy code") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        )
    }
}
