package com.example.ui.experience.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.rememberFolioExperienceAnimationsEnabled
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG2TransientSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.design.FolioG4ReadingCanvas
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
import androidx.window.layout.FoldingFeature
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private const val FOLIO_READER_LAMP_EXTENDED = 0.86f
private const val FOLIO_READER_LAMP_RETRACTED = 0f
private const val FOLIO_READER_LAMP_TRANSITION_MS = 520

/**
 * New continuous protected reader. The viewmodel owns page fetching, in-memory caching,
 * token renewal, lifecycle veil and server-side revocation. This screen never writes a page
 * image/PDF to disk or modifies the rendered page pixels.
 */
@Composable
fun FolioProtectedDocumentReaderScreen(
    state: RecipientUiState,
    viewModel: RecipientViewModel,
    onClose: () -> Unit,
    foldInfo: com.example.ui.experience.layout.FolioExperienceFoldInfo? = null,
    modifier: Modifier = Modifier,
) {
    val viewer = state.viewer
    val animationsEnabled = rememberFolioExperienceAnimationsEnabled()
    val density = LocalDensity.current
    if (!viewer.isOpen) return

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val lampPosition = remember { Animatable(FOLIO_READER_LAMP_RETRACTED) }
    var lampEnabled by rememberSaveable { mutableStateOf(false) }
    var lampWarmth by rememberSaveable { mutableStateOf(0.78f) }
    var lampIntensity by rememberSaveable { mutableStateOf(0.72f) }
    var pageTransforms by remember { mutableStateOf(emptyMap<Int, FolioReaderPageTransform>()) }
    var isClosing by remember { mutableStateOf(false) }
    var breakReminderMinutes by rememberSaveable { mutableStateOf(0) }
    var breakReminderRemainingMillis by rememberSaveable { mutableStateOf(0L) }
    var breakReminderDue by rememberSaveable { mutableStateOf(false) }
    var breakReminderGeneration by rememberSaveable { mutableStateOf(0) }
    val latestBreakReminderMinutes = rememberUpdatedState(breakReminderMinutes)
    val latestBreakReminderDue = rememberUpdatedState(breakReminderDue)
    val latestBreakReminderGeneration = rememberUpdatedState(breakReminderGeneration)

    val interactionEnabled = !viewer.isPrivacyVeilActive && !isClosing
    val documentTitle = viewer.documentBinding?.documentTitle ?: "Protected document"
    val currentPageZoom = pageTransforms[viewer.currentPage]?.zoom ?: 1f

    LaunchedEffect(viewer.documentBinding?.serverUrl, viewer.documentBinding?.documentId, viewer.documentBinding?.deviceId) {
        pageTransforms = emptyMap()
        breakReminderMinutes = 0
        breakReminderRemainingMillis = 0L
        breakReminderDue = false
        breakReminderGeneration += 1
        listState.scrollToItem(0)
    }

    // The optional reminder runs only while the protected reader is foregrounded.
    // It pauses with the privacy veil and never blocks, modifies or hides PDF content.
    LaunchedEffect(
        breakReminderMinutes,
        breakReminderDue,
        breakReminderGeneration,
        viewer.isOpen,
        viewer.isPrivacyVeilActive,
        isClosing,
    ) {
        if (
            breakReminderMinutes <= 0 ||
            breakReminderDue ||
            !viewer.isOpen ||
            viewer.isPrivacyVeilActive ||
            isClosing
        ) {
            return@LaunchedEffect
        }
        val intervalMinutes = breakReminderMinutes
        val generationAtStart = breakReminderGeneration
        val remainingAtStart = breakReminderRemainingMillis
            .takeIf { it > 0L }
            ?: (intervalMinutes * 60_000L).also { breakReminderRemainingMillis = it }
        val startedAt = android.os.SystemClock.elapsedRealtime()
        try {
            delay(remainingAtStart)
            breakReminderRemainingMillis = 0L
            breakReminderDue = true
        } finally {
            // Do not subtract elapsed time from a newly selected interval or a dismissed reminder.
            if (
                latestBreakReminderMinutes.value == intervalMinutes &&
                latestBreakReminderGeneration.value == generationAtStart &&
                !latestBreakReminderDue.value
            ) {
                val elapsed = (android.os.SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(0L)
                breakReminderRemainingMillis = (remainingAtStart - elapsed).coerceAtLeast(0L)
            }
        }
    }

    fun updatePageTransform(pageNumber: Int, gestureZoom: Float, gesturePan: Offset) {
        val current = pageTransforms[pageNumber] ?: FolioReaderPageTransform()
        val nextZoom = (current.zoom * gestureZoom).coerceIn(1f, 3.5f)
        val maxPanX = 280f * density.density * (nextZoom - 1f)
        val maxPanY = 420f * density.density * (nextZoom - 1f)
        val nextPan = Offset(
            (current.pan.x + gesturePan.x).coerceIn(-maxPanX, maxPanX),
            (current.pan.y + gesturePan.y).coerceIn(-maxPanY, maxPanY),
        )
        pageTransforms = pageTransforms + (pageNumber to FolioReaderPageTransform(nextZoom, nextPan))
    }

    LaunchedEffect(viewer.isOpen, lampEnabled, viewer.isPrivacyVeilActive, animationsEnabled) {
        if (viewer.isOpen) {
            val target = if (lampEnabled && !viewer.isPrivacyVeilActive) {
                FOLIO_READER_LAMP_EXTENDED
            } else {
                FOLIO_READER_LAMP_RETRACTED
            }
            if (animationsEnabled) {
                lampPosition.animateTo(
                    target,
                    animationSpec = tween(FOLIO_READER_LAMP_TRANSITION_MS),
                )
            } else {
                lampPosition.snapTo(target)
            }
        }
    }

    LaunchedEffect(listState, viewer.totalPages, viewer.isPrivacyVeilActive) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo
                .map { it.index + 1 }
                .distinct()
        }.distinctUntilChanged().collect { visiblePages ->
            if (!viewer.isPrivacyVeilActive && viewer.isOpen) {
                val nextPage = visiblePages.maxOrNull()?.plus(1)
                val pagesToFetch = if (
                    visiblePages.size in 1..2 &&
                    nextPage != null &&
                    nextPage <= viewer.totalPages
                ) {
                    visiblePages + nextPage
                } else {
                    visiblePages
                }
                pagesToFetch.distinct().forEach(viewModel::requestViewerPage)
                visiblePages.firstOrNull()?.let(viewModel::markViewerPageVisible)
            }
        }
    }

    fun closeAfterLampRetracts() {
        if (isClosing) return
        isClosing = true
        scope.launch {
            if (animationsEnabled) {
                lampPosition.animateTo(
                    FOLIO_READER_LAMP_RETRACTED,
                    animationSpec = tween(FOLIO_READER_LAMP_TRANSITION_MS),
                )
            } else {
                lampPosition.snapTo(FOLIO_READER_LAMP_RETRACTED)
            }
            viewModel.closeProtectedViewer()
            onClose()
        }
    }

    fun zoomIn() {
        updatePageTransform(viewer.currentPage, 1.25f, Offset.Zero)
    }

    fun zoomOut() {
        updatePageTransform(viewer.currentPage, 1f / 1.25f, Offset.Zero)
    }

    fun resetZoom() {
        pageTransforms = pageTransforms + (viewer.currentPage to FolioReaderPageTransform())
    }

    BackHandler(enabled = viewer.isOpen && !isClosing) {
        closeAfterLampRetracts()
    }

    var containerOrigin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                folioReaderBackdropColor(
                    progress = lampPosition.value / FOLIO_READER_LAMP_EXTENDED,
                    intensity = if (viewer.isPrivacyVeilActive) 0f else lampIntensity,
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .onGloballyPositioned { containerOrigin = it.positionInWindow() },
    ) {
        val verticalBookMetrics = remember(foldInfo, containerOrigin, maxWidth, maxHeight, density) {
            foldInfo
                ?.takeIf {
                    it.isSeparating && it.orientation == FoldingFeature.Orientation.VERTICAL
                }
                ?.let { fold ->
                    val originX = with(density) { containerOrigin.x.toDp() }
                    val left = (
                        with(density) { fold.bounds.left.toDp() } - originX
                    ).coerceIn(0.dp, maxWidth)
                    val rightStart = (
                        with(density) { fold.bounds.right.toDp() } - originX
                    ).coerceIn(left, maxWidth)
                    val right = (maxWidth - rightStart).coerceAtLeast(0.dp)
                    if (left >= 176.dp && right >= 264.dp && maxHeight >= 640.dp) {
                        FolioReaderBookPaneMetrics(
                            leftWidth = left,
                            hingeWidth = (rightStart - left).coerceAtLeast(12.dp),
                            rightWidth = right,
                        )
                    } else {
                        null
                    }
                }
        }

        val tabletopMetrics = remember(foldInfo, containerOrigin, maxWidth, maxHeight, density) {
            foldInfo
                ?.takeIf {
                    it.isSeparating && it.orientation == FoldingFeature.Orientation.HORIZONTAL
                }
                ?.let { fold ->
                    val originY = with(density) { containerOrigin.y.toDp() }
                    val top = (
                        with(density) { fold.bounds.top.toDp() } - originY
                    ).coerceIn(0.dp, maxHeight)
                    val bottomStart = (
                        with(density) { fold.bounds.bottom.toDp() } - originY
                    ).coerceIn(top, maxHeight)
                    val bottom = (maxHeight - bottomStart).coerceAtLeast(0.dp)
                    if (top >= 280.dp && bottom >= 320.dp && maxWidth >= 540.dp && maxHeight >= 640.dp) {
                        FolioReaderTabletopMetrics(
                            topHeight = top,
                            hingeHeight = (bottomStart - top).coerceAtLeast(12.dp),
                            bottomHeight = bottom,
                        )
                    } else {
                        null
                    }
                }
        }

        val verticalFoldNeedsResize = foldInfo?.let {
            it.isSeparating &&
                it.orientation == FoldingFeature.Orientation.VERTICAL &&
                verticalBookMetrics == null
        } == true
        val horizontalFoldNeedsResize = foldInfo?.let {
            it.isSeparating &&
                it.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                tabletopMetrics == null
        } == true

        val firstPageBitmap = viewer.pageBitmaps[1]
            ?: viewer.currentBitmap.takeIf { viewer.currentPage == 1 }
        if (
            firstPageBitmap?.isRecycled != false &&
            viewer.currentPage == 1 &&
            !viewer.isPrivacyVeilActive
        ) {
            FolioReaderFirstPageGate(
                title = documentTitle,
                totalPages = viewer.totalPages,
                isLoading = viewer.isLoadingPage || 1 in viewer.loadingPages,
                error = viewer.pageErrors[1] ?: viewer.pageError,
                onRetry = { viewModel.retryViewerPage(1) },
                onClose = ::closeAfterLampRetracts,
                modifier = Modifier.fillMaxSize(),
            )
        } else when {
            verticalBookMetrics != null -> {
                Row(Modifier.fillMaxSize()) {
                    FolioReaderBookControls(
                        title = documentTitle,
                        currentPage = viewer.currentPage,
                        totalPages = viewer.totalPages,
                        zoom = currentPageZoom,
                        lampEnabled = lampEnabled && !viewer.isPrivacyVeilActive,
                        lampWarmth = lampWarmth,
                        lampIntensity = lampIntensity,
                        onLampWarmthChange = { lampWarmth = it },
                        onLampIntensityChange = { lampIntensity = it },
                        interactionEnabled = interactionEnabled,
                        onToggleLamp = { lampEnabled = it },
                        onClose = ::closeAfterLampRetracts,
                        onZoomIn = ::zoomIn,
                        onZoomOut = ::zoomOut,
                        onZoomReset = ::resetZoom,
                        breakReminderMinutes = breakReminderMinutes,
                        breakReminderDue = breakReminderDue,
                        onBreakReminderMinutesChange = { minutes ->
                            breakReminderMinutes = minutes
                            breakReminderRemainingMillis = minutes * 60_000L
                            breakReminderDue = false
                            breakReminderGeneration += 1
                        },
                        onBreakReminderRestart = {
                            breakReminderRemainingMillis = breakReminderMinutes * 60_000L
                            breakReminderDue = false
                            breakReminderGeneration += 1
                        },
                        onBreakReminderDisable = {
                            breakReminderMinutes = 0
                            breakReminderRemainingMillis = 0L
                            breakReminderDue = false
                            breakReminderGeneration += 1
                        },
                        modifier = Modifier
                            .width(verticalBookMetrics.leftWidth)
                            .fillMaxHeight()
                            .semantics { paneTitle = "Protected reader controls" },
                    )
                    Spacer(
                        Modifier
                            .width(verticalBookMetrics.hingeWidth)
                            .fillMaxHeight()
                            .background(FolioExperienceColors.LineSoft.copy(alpha = 0.48f)),
                    )
                    FolioReaderPageViewport(
                        viewer = viewer,
                        listState = listState,
                        lampProgress = lampPosition.value,
                        lampWarmth = lampWarmth,
                        lampIntensity = lampIntensity,
                        pageTransforms = pageTransforms,
                        onTransform = ::updatePageTransform,
                        onRetry = viewModel::retryViewerPage,
                        onResume = viewModel::onViewerResumed,
                        modifier = Modifier
                            .width(verticalBookMetrics.rightWidth)
                            .fillMaxHeight()
                            .semantics { paneTitle = "Protected document pages" },
                    )
                }
            }

            tabletopMetrics != null -> {
                Column(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tabletopMetrics.topHeight)
                            .semantics { paneTitle = "Protected reader controls" },
                    ) {
                        FolioReaderToolbar(
                            title = documentTitle,
                            currentPage = viewer.currentPage,
                            totalPages = viewer.totalPages,
                            lampEnabled = lampEnabled && !viewer.isPrivacyVeilActive,
                            lampWarmth = lampWarmth,
                            lampIntensity = lampIntensity,
                            onLampWarmthChange = { lampWarmth = it },
                            onLampIntensityChange = { lampIntensity = it },
                            privacyVeilActive = viewer.isPrivacyVeilActive,
                            closing = isClosing,
                            onToggleLamp = { lampEnabled = it },
                            onClose = ::closeAfterLampRetracts,
                        )
                        FolioReaderPageControls(
                            zoom = currentPageZoom,
                            interactionEnabled = interactionEnabled,
                            onZoomIn = ::zoomIn,
                            onZoomOut = ::zoomOut,
                            onZoomReset = ::resetZoom,
                            breakReminderMinutes = breakReminderMinutes,
                            breakReminderDue = breakReminderDue,
                            onBreakReminderMinutesChange = { minutes ->
                                breakReminderMinutes = minutes
                                breakReminderRemainingMillis = minutes * 60_000L
                                breakReminderDue = false
                                breakReminderGeneration += 1
                            },
                            onBreakReminderRestart = {
                                breakReminderRemainingMillis = breakReminderMinutes * 60_000L
                                breakReminderDue = false
                                breakReminderGeneration += 1
                            },
                            onBreakReminderDisable = {
                                breakReminderMinutes = 0
                                breakReminderRemainingMillis = 0L
                                breakReminderDue = false
                                breakReminderGeneration += 1
                            },
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(tabletopMetrics.hingeHeight)
                            .background(FolioExperienceColors.LineSoft.copy(alpha = 0.48f)),
                    )
                    FolioReaderPageViewport(
                        viewer = viewer,
                        listState = listState,
                        lampProgress = lampPosition.value,
                        lampWarmth = lampWarmth,
                        lampIntensity = lampIntensity,
                        pageTransforms = pageTransforms,
                        onTransform = ::updatePageTransform,
                        onRetry = viewModel::retryViewerPage,
                        onResume = viewModel::onViewerResumed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tabletopMetrics.bottomHeight)
                            .semantics { paneTitle = "Protected document pages" },
                    )
                }
            }

            verticalFoldNeedsResize || horizontalFoldNeedsResize -> {
                FolioReaderFoldResizePane(
                    onClose = ::closeAfterLampRetracts,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                Column(Modifier.fillMaxSize()) {
                    FolioReaderToolbar(
                        title = documentTitle,
                        currentPage = viewer.currentPage,
                        totalPages = viewer.totalPages,
                        lampEnabled = lampEnabled && !viewer.isPrivacyVeilActive,
                        lampWarmth = lampWarmth,
                        lampIntensity = lampIntensity,
                        onLampWarmthChange = { lampWarmth = it },
                        onLampIntensityChange = { lampIntensity = it },
                        privacyVeilActive = viewer.isPrivacyVeilActive,
                        closing = isClosing,
                        onToggleLamp = { lampEnabled = it },
                        onClose = ::closeAfterLampRetracts,
                    )
                    FolioReaderPageViewport(
                        viewer = viewer,
                        listState = listState,
                        lampProgress = lampPosition.value,
                        lampWarmth = lampWarmth,
                        lampIntensity = lampIntensity,
                        pageTransforms = pageTransforms,
                        onTransform = ::updatePageTransform,
                        onRetry = viewModel::retryViewerPage,
                        onResume = viewModel::onViewerResumed,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .semantics { paneTitle = "Protected document pages" },
                    )
                    FolioReaderPageControls(
                        zoom = currentPageZoom,
                        interactionEnabled = interactionEnabled,
                        onZoomIn = ::zoomIn,
                        onZoomOut = ::zoomOut,
                        onZoomReset = ::resetZoom,
                        breakReminderMinutes = breakReminderMinutes,
                        breakReminderDue = breakReminderDue,
                        onBreakReminderMinutesChange = { minutes ->
                            breakReminderMinutes = minutes
                            breakReminderRemainingMillis = minutes * 60_000L
                            breakReminderDue = false
                            breakReminderGeneration += 1
                        },
                        onBreakReminderRestart = {
                            breakReminderRemainingMillis = breakReminderMinutes * 60_000L
                            breakReminderDue = false
                            breakReminderGeneration += 1
                        },
                        onBreakReminderDisable = {
                            breakReminderMinutes = 0
                            breakReminderRemainingMillis = 0L
                            breakReminderDue = false
                            breakReminderGeneration += 1
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FolioReaderFirstPageGate(
    title: String,
    totalPages: Int,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(Color.Transparent)
            .padding(FolioExperienceSpace.Lg),
        contentAlignment = Alignment.Center,
    ) {
        FolioG1SignatureSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            contentPadding = PaddingValues(FolioExperienceSpace.Xl),
        ) {
            Icon(
                Icons.Outlined.PictureAsPdf,
                contentDescription = null,
                tint = FolioExperienceColors.BlueCoreDeep,
                modifier = Modifier.size(38.dp),
            )
            Text("Opening protected document", style = MaterialTheme.typography.headlineSmall)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            Text(
                "Preparing the first protected page · $totalPages pages",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            if (error.isNullOrBlank()) {
                CircularProgressIndicator(
                    color = FolioExperienceColors.BlueCore,
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.dp,
                )
                Text(
                    if (isLoading) "Loading the first page from the vault server…" else "Waiting for the first page…",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            } else {
                FolioExperienceMessage(error, FolioExperienceMessageKind.ERROR)
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.size(FolioExperienceSpace.Xs))
                    Text("Retry first page")
                }
            }
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Close reader")
            }
        }
    }
}

private data class FolioReaderPageTransform(
    val zoom: Float = 1f,
    val pan: Offset = Offset.Zero,
)

private data class FolioReaderBookPaneMetrics(
    val leftWidth: Dp,
    val hingeWidth: Dp,
    val rightWidth: Dp,
)

private data class FolioReaderTabletopMetrics(
    val topHeight: Dp,
    val hingeHeight: Dp,
    val bottomHeight: Dp,
)

@Composable
private fun FolioReaderPageViewport(
    viewer: com.example.ui.viewmodel.ViewerState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    lampProgress: Float,
    lampWarmth: Float,
    lampIntensity: Float,
    pageTransforms: Map<Int, FolioReaderPageTransform>,
    onTransform: (Int, Float, Offset) -> Unit,
    onRetry: (Int) -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        FolioG4ReadingCanvas(
            modifier = Modifier.fillMaxSize(),
            backgroundColor = Color.Transparent,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = FolioExperienceSpace.Md),
                contentPadding = PaddingValues(
                    top = 112.dp,
                    bottom = FolioExperienceSpace.Xl,
                ),
                verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
            ) {
                items(viewer.totalPages, key = { it + 1 }) { index ->
                    val pageNumber = index + 1
                    val bitmap = viewer.pageBitmaps[pageNumber]
                        ?: if (viewer.currentPage == pageNumber) viewer.currentBitmap else null
                    val pageError = viewer.pageErrors[pageNumber]
                        ?: if (viewer.currentPage == pageNumber) viewer.pageError else null
                    val loading = pageNumber in viewer.loadingPages ||
                        (viewer.currentPage == pageNumber && viewer.isLoadingPage)

                    val pageTransform = pageTransforms[pageNumber] ?: FolioReaderPageTransform()
                    FolioReaderPage(
                        pageNumber = pageNumber,
                        bitmap = bitmap,
                        loading = loading,
                        error = pageError,
                        zoom = pageTransform.zoom,
                        pan = pageTransform.pan,
                        lampProgress = lampProgress,
                        lampWarmth = lampWarmth,
                        lampIntensity = if (viewer.isPrivacyVeilActive) 0f else lampIntensity,
                        onTransform = { gestureZoom, gesturePan ->
                            onTransform(pageNumber, gestureZoom, gesturePan)
                        },
                        onToggleZoom = {
                            val currentZoom = pageTransform.zoom
                            val factor = if (currentZoom > 1.05f) 1f / currentZoom else 2f / currentZoom
                            onTransform(pageNumber, factor, Offset.Zero)
                        },
                        onRetry = { onRetry(pageNumber) },
                    )
                }
            }
            val pendingVisiblePages = listState.layoutInfo.visibleItemsInfo.count {
                (it.index + 1) in viewer.loadingPages
            }
            if (pendingVisiblePages > 0) {
                FolioG1SignatureSurface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 72.dp)
                        .widthIn(max = 250.dp),
                    contentPadding = PaddingValues(horizontal = FolioExperienceSpace.Md, vertical = 10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            "Preparing $pendingVisiblePages visible " +
                                if (pendingVisiblePages == 1) "page" else "pages",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        FolioPhysicalLamp(
            progress = lampProgress,
            warmth = lampWarmth,
            intensity = if (viewer.isPrivacyVeilActive) 0f else lampIntensity,
            isOn = lampProgress > 0.12f && lampIntensity > 0.01f && !viewer.isPrivacyVeilActive,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = FolioExperienceSpace.Lg, top = FolioExperienceSpace.Xs),
        )

        if (viewer.isPrivacyVeilActive) {
            FolioReaderPrivacyVeil(
                modifier = Modifier.fillMaxSize(),
                onResume = onResume,
            )
        }
    }
}

@Composable
private fun FolioReaderBookControls(
    title: String,
    currentPage: Int,
    totalPages: Int,
    zoom: Float,
    lampEnabled: Boolean,
    lampWarmth: Float,
    lampIntensity: Float,
    onLampWarmthChange: (Float) -> Unit,
    onLampIntensityChange: (Float) -> Unit,
    interactionEnabled: Boolean,
    onToggleLamp: (Boolean) -> Unit,
    onClose: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    breakReminderMinutes: Int,
    breakReminderDue: Boolean,
    onBreakReminderMinutesChange: (Int) -> Unit,
    onBreakReminderRestart: () -> Unit,
    onBreakReminderDisable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(FolioExperienceSpace.Sm),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
    ) {
        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Md),
        ) {
            Text("PROTECTED DOCUMENT", style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.BlueCoreDeep)
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                "Page $currentPage of $totalPages",
                style = MaterialTheme.typography.bodySmall,
                color = FolioExperienceColors.InkSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Warm Lamp / Bedtime Mode", style = MaterialTheme.typography.labelLarge)
                Switch(
                    modifier = Modifier.semantics {
                        contentDescription = "Warm Lamp / Bedtime Mode"
                        stateDescription = if (lampEnabled) "On" else "Off"
                    },
                    checked = lampEnabled,
                    onCheckedChange = onToggleLamp,
                    enabled = interactionEnabled,
                )
            }
            FolioReaderLampSettingsButton(
                warmth = lampWarmth,
                intensity = lampIntensity,
                onWarmthChange = onLampWarmthChange,
                onIntensityChange = onLampIntensityChange,
                enabled = interactionEnabled,
            )
            OutlinedButton(
                onClick = onClose,
                enabled = true,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = null)
                Spacer(Modifier.size(FolioExperienceSpace.Xs))
                Text("Close reader")
            }
        }

        FolioG3ContentSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Sm),
        ) {
            Text("ZOOM", style = MaterialTheme.typography.labelMedium, color = FolioExperienceColors.InkSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onZoomOut, enabled = interactionEnabled && zoom > 1f) {
                    Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out")
                }
                Text((zoom * 100).toInt().toString() + "%", style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = onZoomIn, enabled = interactionEnabled && zoom < 3.5f) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in")
                }
            }
            OutlinedButton(
                onClick = onZoomReset,
                enabled = interactionEnabled && zoom != 1f,
                modifier = Modifier.fillMaxWidth().heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.ZoomOutMap, contentDescription = null)
                Spacer(Modifier.size(FolioExperienceSpace.Xs))
                Text("Reset zoom")
            }
            Text(
                "Tap any page to toggle 2× zoom; tap again to reset that page.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioExperienceColors.InkSecondary,
            )
        }

        FolioG3ContentSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Sm),
        ) {
            FolioReaderBreakReminderControl(
                selectedMinutes = breakReminderMinutes,
                isDue = breakReminderDue,
                interactionEnabled = interactionEnabled,
                onMinutesChange = onBreakReminderMinutesChange,
                onRestart = onBreakReminderRestart,
                onDisable = onBreakReminderDisable,
            )
        }
    }
}

@Composable
private fun FolioReaderFoldResizePane(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.padding(FolioExperienceSpace.Lg), contentAlignment = Alignment.Center) {
        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Xl),
        ) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = FolioExperienceColors.BlueCoreDeep,
                modifier = Modifier.size(36.dp),
            )
            Text(
                "Reader needs a wider fold layout",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                "The separating hinge leaves too little usable space for both Reader controls and protected pages. Expand or rotate the window, or close the Reader.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text("Close Reader")
            }
        }
    }
}

@Composable
private fun FolioReaderToolbar(
    title: String,
    currentPage: Int,
    totalPages: Int,
    lampEnabled: Boolean,
    lampWarmth: Float,
    lampIntensity: Float,
    onLampWarmthChange: (Float) -> Unit,
    onLampIntensityChange: (Float) -> Unit,
    privacyVeilActive: Boolean,
    closing: Boolean,
    onToggleLamp: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    FolioG1SignatureSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = FolioExperienceSpace.Sm,
                vertical = FolioExperienceSpace.Xs,
            ),
        contentPadding = PaddingValues(horizontal = FolioExperienceSpace.Md, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Page $currentPage of $totalPages",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
            Switch(
                modifier = Modifier.semantics {
                    contentDescription = "Warm Lamp / Bedtime Mode"
                    stateDescription = if (lampEnabled) "On" else "Off"
                },
                checked = lampEnabled,
                onCheckedChange = onToggleLamp,
                enabled = !closing && !privacyVeilActive,
            )
            FolioReaderLampSettingsButton(
                warmth = lampWarmth,
                intensity = lampIntensity,
                onWarmthChange = onLampWarmthChange,
                onIntensityChange = onLampIntensityChange,
                enabled = !closing && !privacyVeilActive,
            )
            IconButton(
                onClick = onClose,
                enabled = !closing,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Close protected document")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolioReaderPage(
    pageNumber: Int,
    bitmap: android.graphics.Bitmap?,
    loading: Boolean,
    error: String?,
    zoom: Float,
    pan: Offset,
    lampProgress: Float,
    lampWarmth: Float,
    lampIntensity: Float,
    onTransform: (Float, Offset) -> Unit,
    onToggleZoom: () -> Unit,
    onRetry: () -> Unit,
) {
    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        onTransform(zoomChange, panChange)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClickLabel = "Toggle zoom for page $pageNumber",
                onClick = onToggleZoom,
            )
            .aspectRatio(
                bitmap?.let { (it.width.toFloat() / it.height.toFloat()).coerceIn(0.50f, 1.80f) }
                    ?: 0.707f,
            )
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White),
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = pan.x
                        translationY = pan.y
                    }
                    .transformable(
                        state = transformableState,
                        canPan = { zoom > 1f },
                        lockRotationOnZoomPan = true,
                    ),
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Protected document page $pageNumber",
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                if (lampProgress > 0.001f && lampIntensity > 0.001f) {
                    // Display-only light composition: the protected bitmap is never mutated,
                    // replaced, exported or written back to storage.
                    Canvas(Modifier.fillMaxSize()) {
                        val warmColor = folioWarmLampColor(lampWarmth)
                        val warmLight = Brush.radialGradient(
                            colors = listOf(
                                warmColor.copy(
                                    alpha = 0.18f * lampProgress.coerceIn(0f, 1f) * lampIntensity.coerceIn(0f, 1f),
                                ),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.86f, size.height * 0.04f),
                            radius = maxOf(size.width, size.height) * 1.12f,
                        )
                        drawRect(brush = warmLight, blendMode = BlendMode.Screen)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(FolioExperienceSpace.Lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when {
                    !error.isNullOrBlank() -> {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = FolioExperienceColors.Warning)
                        Text("Page $pageNumber could not be loaded", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Text(error, style = MaterialTheme.typography.bodySmall, color = FolioExperienceColors.InkSecondary, textAlign = TextAlign.Center)
                        OutlinedButton(onClick = onRetry) { Text("Retry page") }
                    }
                    loading -> {
                        // The viewport owns one shared loading indicator for all visible pages.
                        // Individual page slots remain clean paper surfaces rather than stacked loaders.
                    }
                    else -> {
                        Text("Page $pageNumber", style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.InkTertiary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FolioReaderPrivacyVeil(
    modifier: Modifier = Modifier,
    onResume: () -> Unit,
) {
    Surface(
        modifier = modifier.semantics {
            contentDescription = "Protected document paused. Pages are hidden while the app is inactive. Return to the document to resume viewing."
        },
        color = FolioExperienceColors.CanvasPearl.copy(alpha = 0.98f),
        contentColor = FolioExperienceColors.InkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(FolioExperienceSpace.Xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(44.dp), tint = FolioExperienceColors.BlueCoreDeep)
            Spacer(Modifier.height(FolioExperienceSpace.Md))
            Text("Protected pages are hidden", style = MaterialTheme.typography.titleLarge)
            Text(
                "The Reader paused and cleared its in-memory page images when the app lost focus.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(FolioExperienceSpace.Lg))
            Button(onClick = onResume) { Text("Return to document") }
        }
    }
}

@Composable
private fun FolioReaderPageControls(
    zoom: Float,
    interactionEnabled: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    breakReminderMinutes: Int,
    breakReminderDue: Boolean,
    onBreakReminderMinutesChange: (Int) -> Unit,
    onBreakReminderRestart: () -> Unit,
    onBreakReminderDisable: () -> Unit,
) {
    FolioG1SignatureSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FolioExperienceSpace.Sm, vertical = FolioExperienceSpace.Xs),
        contentPadding = PaddingValues(horizontal = FolioExperienceSpace.Md, vertical = FolioExperienceSpace.Xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onZoomOut,
                enabled = interactionEnabled && zoom > 1f,
                modifier = Modifier.size(FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out")
            }
            IconButton(
                onClick = onZoomReset,
                enabled = interactionEnabled && zoom != 1f,
                modifier = Modifier.size(FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.ZoomOutMap, contentDescription = "Reset zoom and position")
            }
            IconButton(
                onClick = onZoomIn,
                enabled = interactionEnabled && zoom < 3.5f,
                modifier = Modifier.size(FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in")
            }
            Text(
                (zoom * 100).toInt().toString() + "%",
                style = MaterialTheme.typography.labelMedium,
                color = FolioExperienceColors.InkSecondary,
            )
        }
        Text(
            "Tap a page to toggle 2× zoom.",
            style = MaterialTheme.typography.bodySmall,
            color = FolioExperienceColors.InkSecondary,
        )
        FolioReaderBreakReminderControl(
            selectedMinutes = breakReminderMinutes,
            isDue = breakReminderDue,
            interactionEnabled = interactionEnabled,
            onMinutesChange = onBreakReminderMinutesChange,
            onRestart = onBreakReminderRestart,
            onDisable = onBreakReminderDisable,
        )
    }
}

@Composable
private fun FolioReaderBreakReminderControl(
    selectedMinutes: Int,
    isDue: Boolean,
    interactionEnabled: Boolean,
    onMinutesChange: (Int) -> Unit,
    onRestart: () -> Unit,
    onDisable: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(interactionEnabled) {
        if (!interactionEnabled) expanded = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("READING BREAK", style = MaterialTheme.typography.labelMedium, color = FolioExperienceColors.InkSecondary)
                Text(
                    if (selectedMinutes == 0) "Reminder off" else "Every $selectedMinutes minutes",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Box {
                TextButton(
                    onClick = { expanded = true },
                    enabled = interactionEnabled,
                    modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text(if (selectedMinutes == 0) "Set reminder" else "Change")
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    listOf(0, 20, 30, 45, 60).forEach { minutes ->
                        DropdownMenuItem(
                            text = { Text(if (minutes == 0) "Off" else "Every $minutes minutes") },
                            onClick = {
                                expanded = false
                                onMinutesChange(minutes)
                            },
                        )
                    }
                }
            }
        }
        if (isDue) {
            Text(
                "You have been reading for a while. Take a short break when convenient.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioExperienceColors.InkPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Xs)) {
                TextButton(onClick = onRestart, enabled = interactionEnabled) {
                    Text("Restart reminder")
                }
                TextButton(onClick = onDisable, enabled = interactionEnabled) {
                    Text("Turn off")
                }
            }
        } else if (selectedMinutes > 0) {
            Text(
                "The reminder pauses while the protected screen is hidden.",
                style = MaterialTheme.typography.bodySmall,
                color = FolioExperienceColors.InkSecondary,
            )
        }
    }
}

@Composable
private fun FolioReaderLampSettingsButton(
    warmth: Float,
    intensity: Float,
    onWarmthChange: (Float) -> Unit,
    onIntensityChange: (Float) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) {
        if (!enabled) expanded = false
    }
    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = !expanded },
            enabled = enabled,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                Icons.Outlined.Tune,
                contentDescription = "Adjust Warm Lamp warmth and intensity",
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            FolioG2TransientSurface(
                modifier = Modifier.widthIn(min = 248.dp, max = 320.dp),
                contentPadding = PaddingValues(FolioExperienceSpace.Md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                    Text(
                        "WARM LAMP SETTINGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioExperienceColors.BlueCoreDeep,
                        letterSpacing = 1.1.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Warmth", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${(warmth.coerceIn(0f, 1f) * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = FolioExperienceColors.InkSecondary,
                        )
                    }
                    Slider(
                        value = warmth.coerceIn(0f, 1f),
                        onValueChange = onWarmthChange,
                        valueRange = 0f..1f,
                        enabled = enabled,
                        modifier = Modifier.semantics {
                            contentDescription = "Lamp warmth"
                            stateDescription = "${(warmth.coerceIn(0f, 1f) * 100).toInt()} percent warm"
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Intensity", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${(intensity.coerceIn(0f, 1f) * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = FolioExperienceColors.InkSecondary,
                        )
                    }
                    Slider(
                        value = intensity.coerceIn(0f, 1f),
                        onValueChange = onIntensityChange,
                        valueRange = 0f..1f,
                        enabled = enabled,
                        modifier = Modifier.semantics {
                            contentDescription = "Lamp brightness intensity"
                            stateDescription = "${(intensity.coerceIn(0f, 1f) * 100).toInt()} percent intensity"
                        },
                    )
                }
            }
        }
    }
}


private fun folioReaderBackdropColor(progress: Float, intensity: Float): Color {
    val amount = progress.coerceIn(0f, 1f) * intensity.coerceIn(0f, 1f) * 0.44f
    val porcelain = Color(0xFFE8ECEB)
    val warmParchment = Color(0xFFFFE9C8)
    return Color(
        red = porcelain.red + (warmParchment.red - porcelain.red) * amount,
        green = porcelain.green + (warmParchment.green - porcelain.green) * amount,
        blue = porcelain.blue + (warmParchment.blue - porcelain.blue) * amount,
        alpha = 1f,
    )
}

private fun folioWarmLampColor(warmth: Float): Color {
    val amount = warmth.coerceIn(0f, 1f)
    val neutral = Color(0xFFFFF8EB)
    val warm = Color(0xFFFFBE62)
    return Color(
        red = neutral.red + (warm.red - neutral.red) * amount,
        green = neutral.green + (warm.green - neutral.green) * amount,
        blue = neutral.blue + (warm.blue - neutral.blue) * amount,
        alpha = 1f,
    )
}

@Composable
private fun FolioPhysicalLamp(
    progress: Float,
    warmth: Float,
    intensity: Float,
    isOn: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 96.dp, height = 128.dp)
            .semantics {
                contentDescription = "Hanging reading lamp"
                stateDescription = when {
                    progress <= 0.001f -> "Retracted"
                    progress < FOLIO_READER_LAMP_EXTENDED - 0.01f -> "Moving"
                    intensity <= 0.01f -> "Lowered with illumination off"
                    isOn -> "Lowered and illuminated"
                    else -> "Moving"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension
            val travel = progress.coerceIn(0f, 1f)
            val start = Offset(size.width * 0.50f, size.height * 0.03f)
            val end = Offset(
                size.width * (0.50f + 0.20f * travel),
                size.height * (0.20f + 0.39f * travel),
            )
            val cable = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(
                    size.width * 0.48f, size.height * 0.26f,
                    size.width * 0.40f, size.height * 0.32f,
                    end.x, end.y,
                )
            }
            drawPath(cable, Color(0xFF738292), style = Stroke(width = 2.1.dp.toPx()))
            drawCircle(
                color = Color(0xFFD3B886),
                radius = 3.dp.toPx(),
                center = start,
            )
            val shade = Path().apply {
                moveTo(end.x - unit * 0.29f, end.y)
                quadraticTo(end.x, end.y - unit * 0.22f, end.x + unit * 0.29f, end.y)
                lineTo(end.x + unit * 0.20f, end.y + unit * 0.18f)
                lineTo(end.x - unit * 0.20f, end.y + unit * 0.18f)
                close()
            }
            drawPath(
                path = shade,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF58636B), Color(0xFF252D34), Color(0xFF0D1319)),
                ),
            )
            drawPath(
                path = shade,
                color = Color(0xFF9AA7AE).copy(alpha = 0.34f),
                style = Stroke(width = 1.dp.toPx()),
            )
            val bulbCenter = end.copy(y = end.y + unit * 0.225f)
            drawLine(
                color = Color(0xFF9C8B79),
                start = end.copy(y = end.y + unit * 0.16f),
                end = bulbCenter.copy(y = bulbCenter.y - unit * 0.045f),
                strokeWidth = unit * 0.035f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            val warmColor = folioWarmLampColor(warmth)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isOn && travel > 0.12f && intensity > 0.01f) {
                        listOf(Color.White, warmColor, warmColor.copy(alpha = 0.86f))
                    } else {
                        listOf(Color(0xFFE6EAEB), Color(0xFFC1CBD0), Color(0xFF9BA9B2))
                    },
                    center = bulbCenter,
                    radius = unit * 0.105f,
                ),
                radius = unit * 0.082f,
                center = bulbCenter,
            )
            if (isOn && travel > 0.12f && intensity > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            warmColor.copy(alpha = 0.60f * intensity.coerceIn(0f, 1f)),
                            Color.Transparent,
                        ),
                        center = bulbCenter,
                        radius = unit * 0.50f,
                    ),
                    radius = unit * 0.50f,
                    center = bulbCenter,
                )
            }
        }
    }
}

