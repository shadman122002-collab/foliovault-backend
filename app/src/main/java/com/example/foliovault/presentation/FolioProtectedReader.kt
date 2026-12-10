package com.example.foliovault.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import com.example.foliovault.design.FolioAtmosphere
import com.example.foliovault.design.FolioGlassSurface
import com.example.foliovault.design.FolioPalette
import com.example.ui.viewmodel.RecipientUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun FolioProtectedReaderSurface(
    state: RecipientUiState,
    motionEnabled: Boolean,
    onClose: () -> Unit,
    onRequestPage: (Int) -> Unit,
    onVisiblePage: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
) {
    val viewer = state.viewer
    val documentKey = viewer.documentBinding?.deviceId
        ?: viewer.documentBinding?.documentId
        ?: "protected-reader"
    val pageCount = viewer.totalPages.coerceAtLeast(1)
    val currentPage = viewer.currentPage.coerceIn(1, pageCount)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val scrollToPage: (Int) -> Unit = { index ->
        scope.launch { listState.animateScrollToItem(index.coerceIn(0, pageCount - 1)) }
    }
    val fold = rememberSeparatingFold()
    val lampProgress = remember { Animatable(0f) }
    var lampLowered by remember(documentKey) { mutableStateOf(false) }
    var bedtimeMode by remember(documentKey) { mutableStateOf(false) }
    var breakReminderMinutes by remember(documentKey) { mutableStateOf(0) }
    var breakElapsedMinutes by remember(documentKey) { mutableStateOf(0) }
    var showBreakReminder by remember(documentKey) { mutableStateOf(false) }
    var zoom by remember(documentKey) { mutableStateOf(1f) }
    var closeRequested by remember { mutableStateOf(false) }
    var didClose by remember { mutableStateOf(false) }
    val controlsEnabled = !viewer.isPrivacyVeilActive && !closeRequested
    val lampValue = lampProgress.value

    BackHandler(enabled = !closeRequested) { closeRequested = true }

    LaunchedEffect(lampLowered, viewer.isPrivacyVeilActive, closeRequested, motionEnabled) {
        val target = if (lampLowered && !viewer.isPrivacyVeilActive && !closeRequested) 1f else 0f
        if (motionEnabled) {
            lampProgress.animateTo(
                target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else {
            lampProgress.snapTo(target)
        }
        if (closeRequested && !didClose) {
            didClose = true
            lampLowered = false
            bedtimeMode = false
            breakReminderMinutes = 0
            breakElapsedMinutes = 0
            showBreakReminder = false
            zoom = 1f
            onClose()
        }
    }

    LaunchedEffect(listState, controlsEnabled) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index?.plus(1) }
            .distinctUntilChanged()
            .collect { page -> if (controlsEnabled && page != null) onVisiblePage(page) }
    }

    LaunchedEffect(documentKey) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(breakReminderMinutes, viewer.isPrivacyVeilActive, showBreakReminder, closeRequested) {
        if (breakReminderMinutes <= 0 || showBreakReminder || closeRequested) {
            breakElapsedMinutes = 0
        } else {
            while (breakElapsedMinutes < breakReminderMinutes && !showBreakReminder && !closeRequested) {
                delay(60_000L)
                if (!viewer.isPrivacyVeilActive && !closeRequested) {
                    breakElapsedMinutes += 1
                    if (breakElapsedMinutes >= breakReminderMinutes) showBreakReminder = true
                }
            }
        }
    }

    FolioAtmosphere(scene = null) {
        var readerOriginInWindow by remember { mutableStateOf(Offset.Zero) }
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                )
                .onGloballyPositioned { coordinates ->
                    readerOriginInWindow = coordinates.positionInWindow()
                },
        ) {
            val density = LocalDensity.current
            val localLeft = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL }
                ?.let { with(density) { (it.bounds.left - readerOriginInWindow.x).toDp() } }
                ?.coerceIn(0.dp, maxWidth) ?: 0.dp
            val localRight = fold?.takeIf { it.orientation == FoldingFeature.Orientation.VERTICAL }
                ?.let { with(density) { (it.bounds.right - readerOriginInWindow.x).toDp() } }
                ?.coerceIn(localLeft, maxWidth) ?: 0.dp
            val rightWidth = (maxWidth - localRight).coerceAtLeast(0.dp)
            val localTop = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
                ?.let { with(density) { (it.bounds.top - readerOriginInWindow.y).toDp() } }
                ?.coerceIn(0.dp, maxHeight) ?: 0.dp
            val localBottom = fold?.takeIf { it.orientation == FoldingFeature.Orientation.HORIZONTAL }
                ?.let { with(density) { (it.bounds.bottom - readerOriginInWindow.y).toDp() } }
                ?.coerceIn(localTop, maxHeight) ?: 0.dp
            val bottomHeight = (maxHeight - localBottom).coerceAtLeast(0.dp)
            val verticalBook = fold?.orientation == FoldingFeature.Orientation.VERTICAL &&
                localLeft >= 240.dp && rightWidth >= 260.dp
            val horizontalTabletop = fold?.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                localTop >= 180.dp && bottomHeight >= 220.dp
            val wideTablet = fold == null && maxWidth >= 840.dp && maxHeight >= 520.dp

            when {
                verticalBook -> {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.width(localLeft).fillMaxHeight()) {
                            ReaderControls(
                                modifier = Modifier.fillMaxSize(),
                                compact = false,
                                title = viewer.documentBinding?.documentTitle ?: "Protected document",
                                currentPage = currentPage,
                                pageCount = pageCount,
                                zoom = zoom,
                                lampLowered = lampLowered && !viewer.isPrivacyVeilActive && !closeRequested,
                                bedtimeMode = bedtimeMode,
                                breakReminderMinutes = breakReminderMinutes,
                                enabled = controlsEnabled,
                                onClose = { closeRequested = true },
                                onLampToggle = { lampLowered = !lampLowered },
                                onBedtimeToggle = { bedtimeMode = !bedtimeMode },
                                onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                                onPrevious = {
                                    val targetPage = currentPage - 1
                                    viewModel.navigateToPage(targetPage)
                                    scrollToPage(targetPage - 1)
                                },
                                onNext = {
                                    val targetPage = currentPage + 1
                                    viewModel.navigateToPage(targetPage)
                                    scrollToPage(targetPage - 1)
                                },
                                onBreakMinutes = {
                                    breakReminderMinutes = it
                                    breakElapsedMinutes = 0
                                    showBreakReminder = false
                                },
                            )
                        }
                        Spacer(Modifier.width((localRight - localLeft).coerceAtLeast(0.dp)))
                        Box(Modifier.width(rightWidth).fillMaxHeight()) {
                            ReaderPageStream(
                                modifier = Modifier.fillMaxSize(),
                                listState = listState,
                                documentKey = documentKey,
                                pageCount = pageCount,
                                viewer = viewer,
                                zoom = zoom,
                                onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                                lampProgress = lampValue,
                                bedtimeMode = bedtimeMode,
                                canRequest = controlsEnabled,
                                onRequestPage = onRequestPage,
                                onRetryPage = onRetryPage,
                            )
                        }
                    }
                }
                horizontalTabletop -> {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().height(localTop)) {
                            ReaderControls(
                                modifier = Modifier.fillMaxSize(),
                                compact = false,
                                title = viewer.documentBinding?.documentTitle ?: "Protected document",
                                currentPage = currentPage,
                                pageCount = pageCount,
                                zoom = zoom,
                                    lampLowered = lampLowered,
                                bedtimeMode = bedtimeMode,
                                breakReminderMinutes = breakReminderMinutes,
                                enabled = controlsEnabled,
                                onClose = { closeRequested = true },
                                onLampToggle = { lampLowered = !lampLowered },
                                onBedtimeToggle = { bedtimeMode = !bedtimeMode },
                                onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                                onPrevious = { scrollToPage(currentPage - 2) },
                                onNext = { scrollToPage(currentPage) },
                                onBreakMinutes = {
                                    breakReminderMinutes = it
                                    breakElapsedMinutes = 0
                                    showBreakReminder = false
                                },
                            )
                        }
                        Spacer(Modifier.height((localBottom - localTop).coerceAtLeast(0.dp)))
                        Box(Modifier.fillMaxWidth().height(bottomHeight)) {
                            ReaderPageStream(
                                modifier = Modifier.fillMaxSize(),
                                listState = listState,
                                documentKey = documentKey,
                                pageCount = pageCount,
                                viewer = viewer,
                                zoom = zoom,
                                onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                                lampProgress = lampValue,
                                bedtimeMode = bedtimeMode,
                                canRequest = controlsEnabled,
                                onRequestPage = onRequestPage,
                                onRetryPage = onRetryPage,
                            )
                        }
                    }
                }
                wideTablet -> {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.width(300.dp).fillMaxHeight()) {
                            ReaderControls(
                                modifier = Modifier.fillMaxSize(),
                                compact = false,
                                title = viewer.documentBinding?.documentTitle ?: "Protected document",
                                currentPage = currentPage,
                                pageCount = pageCount,
                                zoom = zoom,
                                lampLowered = lampLowered,
                                bedtimeMode = bedtimeMode,
                                breakReminderMinutes = breakReminderMinutes,
                                enabled = controlsEnabled,
                                onClose = { closeRequested = true },
                                onLampToggle = { lampLowered = !lampLowered },
                                onBedtimeToggle = { bedtimeMode = !bedtimeMode },
                                onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                                onPrevious = { scrollToPage(currentPage - 2) },
                                onNext = { scrollToPage(currentPage) },
                                onBreakMinutes = {
                                    breakReminderMinutes = it
                                    breakElapsedMinutes = 0
                                    showBreakReminder = false
                                },
                            )
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            ReaderPageStream(
                                modifier = Modifier.fillMaxSize(),
                                listState = listState,
                                documentKey = documentKey,
                                pageCount = pageCount,
                                viewer = viewer,
                                zoom = zoom,
                                onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                                lampProgress = lampValue,
                                bedtimeMode = bedtimeMode,
                                canRequest = controlsEnabled,
                                onRequestPage = onRequestPage,
                                onRetryPage = onRetryPage,
                            )
                        }
                    }
                }
                else -> {
                    Column(Modifier.fillMaxSize()) {
                        ReaderControls(
                            modifier = Modifier.fillMaxWidth(),
                            compact = true,
                            title = viewer.documentBinding?.documentTitle ?: "Protected document",
                            currentPage = currentPage,
                            pageCount = pageCount,
                            zoom = zoom,
                            lampLowered = lampLowered,
                            bedtimeMode = bedtimeMode,
                            breakReminderMinutes = breakReminderMinutes,
                            enabled = controlsEnabled,
                            onClose = { closeRequested = true },
                            onLampToggle = { lampLowered = !lampLowered },
                            onBedtimeToggle = { bedtimeMode = !bedtimeMode },
                            onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                            onPrevious = { scrollToPage(currentPage - 2) },
                            onNext = { scrollToPage(currentPage) },
                            onBreakMinutes = {
                                breakReminderMinutes = it
                                breakElapsedMinutes = 0
                                showBreakReminder = false
                            },
                        )
                        ReaderPageStream(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            listState = listState,
                            documentKey = documentKey,
                            pageCount = pageCount,
                            viewer = viewer,
                            zoom = zoom,
                            onZoomChange = { zoom = it.coerceIn(1f, 4f) },
                            lampProgress = lampValue,
                            bedtimeMode = bedtimeMode,
                            canRequest = controlsEnabled,
                            onRequestPage = onRequestPage,
                            onRetryPage = onRetryPage,
                        )
                    }
                }
            }

            if (viewer.isPrivacyVeilActive) {
                Box(
                    Modifier.fillMaxSize()
                        .background(FolioPalette.Scrim)
                        .semantics {
                            contentDescription = "Protected reading paused. The document is hidden while FolioVault is inactive."
                            liveRegion = LiveRegionMode.Polite
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    FolioGlassSurface(Modifier.padding(24.dp)) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = FolioPalette.CoreBlue, modifier = Modifier.height(34.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Protected reading paused", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("The document is hidden while FolioVault is inactive.", color = FolioPalette.SecondaryInk)
                            TextButton(onClick = onClose, enabled = !closeRequested) {
                                Text("Close protected reader")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBreakReminder && !viewer.isPrivacyVeilActive && !closeRequested) {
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
private fun ReaderControls(
    modifier: Modifier,
    compact: Boolean,
    title: String,
    currentPage: Int,
    pageCount: Int,
    zoom: Float,
    lampLowered: Boolean,
    bedtimeMode: Boolean,
    breakReminderMinutes: Int,
    enabled: Boolean,
    onClose: () -> Unit,
    onLampToggle: () -> Unit,
    onBedtimeToggle: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onBreakMinutes: (Int) -> Unit,
) {
    FolioGlassSurface(modifier) {
        val contentModifier = if (compact) {
            Modifier.fillMaxWidth().padding(12.dp)
        } else {
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
        }
        Column(contentModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, enabled = enabled) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Close protected reader")
                }
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.SemiBold, maxLines = if (compact) 1 else 2)
                    Text("Page $currentPage of $pageCount", style = MaterialTheme.typography.labelSmall, color = FolioPalette.SecondaryInk)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onLampToggle,
                        enabled = enabled,
                        modifier = Modifier.semantics {
                            stateDescription = if (lampLowered) "Lamp lowered; page illumination active" else "Lamp retracted; page illumination off"
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Lightbulb,
                            contentDescription = if (lampLowered) "Retract reading lamp" else "Lower reading lamp",
                            tint = if (lampLowered) FolioPalette.Warning else FolioPalette.SecondaryInk,
                        )
                    }
                    Text(if (lampLowered) "Retract lamp" else "Lower lamp", style = MaterialTheme.typography.labelSmall, color = FolioPalette.SecondaryInk)
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onPrevious,
                    enabled = enabled && currentPage > 1,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Previous") }
                Text(
                    "Page $currentPage of $pageCount",
                    modifier = Modifier.semantics {
                        contentDescription = "Current page $currentPage of $pageCount"
                        liveRegion = LiveRegionMode.Polite
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = FolioPalette.SecondaryInk,
                )
                TextButton(
                    onClick = onNext,
                    enabled = enabled && currentPage < pageCount,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Next") }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { onZoomChange((zoom / 1.25f).coerceAtLeast(1f)) },
                    enabled = enabled && zoom > 1f,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("−", modifier = Modifier.semantics { contentDescription = "Zoom out" }) }
                Text(
                    "${(zoom * 100).roundToInt()}%",
                    modifier = Modifier.semantics { contentDescription = "Zoom level ${(zoom * 100).roundToInt()} percent" },
                    style = MaterialTheme.typography.labelMedium,
                    color = FolioPalette.SecondaryInk,
                )
                TextButton(
                    onClick = { onZoomChange((zoom * 1.25f).coerceAtMost(4f)) },
                    enabled = enabled && zoom < 4f,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("+", modifier = Modifier.semantics { contentDescription = "Zoom in" }) }
                TextButton(
                    onClick = { onZoomChange(1f) },
                    enabled = enabled && zoom != 1f,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Fit", modifier = Modifier.semantics { contentDescription = "Fit page to width" }) }
                FilterChip(
                    selected = bedtimeMode,
                    onClick = onBedtimeToggle,
                    enabled = enabled,
                    label = { Text(if (bedtimeMode) "Bedtime on" else "Bedtime off") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = breakReminderMinutes == 0,
                    onClick = { onBreakMinutes(0) },
                    enabled = enabled,
                    label = { Text("Breaks off") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                listOf(20, 30, 45, 60).forEach { minutes ->
                    FilterChip(
                        selected = breakReminderMinutes == minutes,
                        onClick = { onBreakMinutes(minutes) },
                        enabled = enabled,
                        label = { Text("${minutes} min") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderPageStream(
    modifier: Modifier,
    listState: LazyListState,
    documentKey: String,
    pageCount: Int,
    viewer: com.example.ui.viewmodel.ProtectedViewerState,
    zoom: Float,
    onZoomChange: (Float) -> Unit,
    lampProgress: Float,
    bedtimeMode: Boolean,
    canRequest: Boolean,
    onRequestPage: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
) {
    val lampGlow = 0.08f * lampProgress
    Box(modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().drawWithContent {
            val base = if (bedtimeMode) Color(0xFFF0E7D8) else Color(0xFFE8E5E0)
            drawRect(base)
            drawContent()
            if (lampGlow > 0f) {
                val lightCenter = Offset(size.width * 0.82f, 0f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE7B8).copy(alpha = lampGlow), Color.Transparent),
                        center = lightCenter,
                        radius = maxOf(size.width, size.height) * 0.82f,
                    ),
                )
            }
        },
            contentPadding = PaddingValues(top = 88.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            items(count = pageCount, key = { "$documentKey:${it + 1}" }) { index ->
                val page = index + 1
                ProtectedPage(
                    page = page,
                    documentKey = documentKey,
                    bitmap = viewer.pageBitmaps[page],
                    error = viewer.pageErrors[page],
                    isLoading = page in viewer.loadingPages,
                    zoom = zoom,
                    onZoomChange = onZoomChange,
                    canRequest = canRequest,
                    onRequest = { onRequestPage(page) },
                    onRetry = { onRetryPage(page) },
                )
            }
        }
        if (lampProgress > 0f) {
            LampAssembly(
                progress = lampProgress,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 24.dp).graphicsLayer {
                    alpha = lampProgress
                    translationY = -16.dp.toPx() * (1f - lampProgress)
                },
            )
        }
    }
}

@Composable
private fun ProtectedPage(
    page: Int,
    documentKey: String,
    bitmap: android.graphics.Bitmap?,
    error: String?,
    isLoading: Boolean,
    zoom: Float,
    onZoomChange: (Float) -> Unit,
    canRequest: Boolean,
    onRequest: () -> Unit,
    onRetry: () -> Unit,
) {
    var panX by remember(documentKey, page) { mutableStateOf(0f) }
    var panY by remember(documentKey, page) { mutableStateOf(0f) }
    var pageSize by remember(documentKey, page) { mutableStateOf(IntSize.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
        onZoomChange(nextZoom)
        val maxX = pageSize.width * (nextZoom - 1f) / 2f
        val maxY = pageSize.height * (nextZoom - 1f) / 2f
        panX = (panX + panChange.x).coerceIn(-maxX, maxX)
        panY = (panY + panChange.y).coerceIn(-maxY, maxY)
    }
    LaunchedEffect(documentKey, page, canRequest) {
        if (canRequest) onRequest()
    }
    LaunchedEffect(zoom) {
        val maxX = pageSize.width * (zoom - 1f) / 2f
        val maxY = pageSize.height * (zoom - 1f) / 2f
        panX = panX.coerceIn(-maxX, maxX)
        panY = panY.coerceIn(-maxY, maxY)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap.asImageBitmap(),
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
                        .transformable(transformState, enabled = canRequest),
                    contentScale = ContentScale.FillWidth,
                )
            }
            error != null -> Column(
                Modifier.fillMaxWidth().heightIn(min = 220.dp).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Page $page could not be loaded", fontWeight = FontWeight.SemiBold)
                Text(
                    error,
                    color = FolioPalette.SecondaryInk,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                TextButton(
                    onClick = onRetry,
                    enabled = canRequest,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Retry page") }
            }
            else -> Column(
                Modifier.fillMaxWidth().heightIn(min = 240.dp).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(8.dp))
                Text(if (isLoading) "Loading page $page" else "Preparing page $page", color = FolioPalette.SecondaryInk)
            }
        }
    }
}

@Composable
private fun LampAssembly(progress: Float, modifier: Modifier = Modifier) {
    val cableHeight = 52.dp * progress
    val bulbColor = Color(
        red = 0.60f + 0.40f * progress,
        green = 0.52f + 0.42f * progress,
        blue = 0.42f + 0.40f * progress,
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(2.dp).height(cableHeight).background(FolioPalette.SecondaryInk.copy(alpha = 0.58f)))
        Box(
            Modifier.width(58.dp).height(22.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFFE8D6B7), Color(0xFFF8F1E5), Color(0xFFC5A97E))),
                    RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 7.dp, bottomEnd = 7.dp),
                )
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(22.dp)),
        )
        Box(
            Modifier.size(13.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFF2D6).copy(alpha = progress), bulbColor),
                    ),
                    CircleShape,
                ),
        )
    }
}

