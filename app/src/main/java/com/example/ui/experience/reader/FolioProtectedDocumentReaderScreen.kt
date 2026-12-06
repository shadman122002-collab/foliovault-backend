package com.example.ui.experience.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.rememberFolioExperienceAnimationsEnabled
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.design.FolioG4ReadingCanvas
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel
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
    modifier: Modifier = Modifier,
) {
    val viewer = state.viewer
    val animationsEnabled = rememberFolioExperienceAnimationsEnabled()
    val density = LocalDensity.current.density
    if (!viewer.isOpen) return

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val lampPosition = remember { Animatable(FOLIO_READER_LAMP_RETRACTED) }
    var lampEnabled by rememberSaveable { mutableStateOf(true) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var isClosing by remember { mutableStateOf(false) }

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
                visiblePages.forEach(viewModel::requestViewerPage)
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

    BackHandler(enabled = viewer.isOpen && !isClosing) {
        closeAfterLampRetracts()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FolioExperienceColors.ReaderCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        FolioReaderToolbar(
            title = viewer.documentBinding?.documentTitle ?: "Protected document",
            currentPage = viewer.currentPage,
            totalPages = viewer.totalPages,
            lampEnabled = lampEnabled && !viewer.isPrivacyVeilActive,
            privacyVeilActive = viewer.isPrivacyVeilActive,
            closing = isClosing,
            onToggleLamp = { lampEnabled = !lampEnabled },
            onClose = ::closeAfterLampRetracts,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            FolioG4ReadingCanvas(Modifier.fillMaxSize()) {
                FolioLampIllumination(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    intensity = if (lampEnabled && !viewer.isPrivacyVeilActive) lampPosition.value else 0f,
                )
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

                        FolioReaderPage(
                            pageNumber = pageNumber,
                            bitmap = bitmap,
                            loading = loading,
                            error = pageError,
                            zoom = zoom,
                            pan = pan,
                            onTransform = { gestureZoom, gesturePan ->
                                val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                zoom = nextZoom
                                val maxPanX = 280f * density * (nextZoom - 1f)
                                val maxPanY = 420f * density * (nextZoom - 1f)
                                pan = Offset(
                                    (pan.x + gesturePan.x).coerceIn(-maxPanX, maxPanX),
                                    (pan.y + gesturePan.y).coerceIn(-maxPanY, maxPanY),
                                )
                            },
                            onRetry = { viewModel.retryViewerPage(pageNumber) },
                        )
                    }
                }
            }

            FolioPhysicalLamp(
                progress = lampPosition.value,
                isOn = lampEnabled && !viewer.isPrivacyVeilActive,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = FolioExperienceSpace.Lg, top = FolioExperienceSpace.Xs),
            )

            if (viewer.isPrivacyVeilActive) {
                FolioReaderPrivacyVeil(
                    modifier = Modifier.fillMaxSize(),
                    onResume = viewModel::onViewerResumed,
                )
            }
        }

        FolioReaderPageControls(
            currentPage = viewer.currentPage,
            totalPages = viewer.totalPages,
            zoom = zoom,
            interactionEnabled = !viewer.isPrivacyVeilActive && !isClosing,
            onZoomIn = { zoom = (zoom * 1.25f).coerceAtMost(4f) },
            onZoomOut = {
                zoom = (zoom / 1.25f).coerceAtLeast(1f)
                val maxPanX = 280f * density * (zoom - 1f)
                val maxPanY = 420f * density * (zoom - 1f)
                pan = Offset(
                    pan.x.coerceIn(-maxPanX, maxPanX),
                    pan.y.coerceIn(-maxPanY, maxPanY),
                )
            },
            onZoomReset = { zoom = 1f; pan = Offset.Zero },
            onPrevious = {
                val page = (viewer.currentPage - 1).coerceAtLeast(1)
                zoom = 1f
                pan = Offset.Zero
                viewModel.navigateToPage(page)
                scope.launch { listState.animateScrollToItem(page - 1) }
            },
            onNext = {
                val page = (viewer.currentPage + 1).coerceAtMost(viewer.totalPages)
                zoom = 1f
                pan = Offset.Zero
                viewModel.navigateToPage(page)
                scope.launch { listState.animateScrollToItem(page - 1) }
            },
        )
    }
}

@Composable
private fun FolioReaderToolbar(
    title: String,
    currentPage: Int,
    totalPages: Int,
    lampEnabled: Boolean,
    privacyVeilActive: Boolean,
    closing: Boolean,
    onToggleLamp: () -> Unit,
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
            IconButton(
                onClick = onToggleLamp,
                enabled = !closing && !privacyVeilActive,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    Icons.Outlined.Brightness6,
                    contentDescription = if (lampEnabled) "Retract lamp and dim page surroundings" else "Extend lamp and illuminate page surroundings",
                    tint = if (lampEnabled) FolioExperienceColors.Warning else FolioExperienceColors.InkSecondary,
                )
            }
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
    onTransform: (Float, Offset) -> Unit,
    onRetry: () -> Unit,
) {
    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        onTransform(zoomChange, panChange)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(
                bitmap?.let { (it.width.toFloat() / it.height.toFloat()).coerceIn(0.50f, 1.80f) }
                    ?: 0.707f,
            )
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White),
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Protected document page $pageNumber",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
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
            )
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
                        CircularProgressIndicator(color = FolioExperienceColors.BlueCore)
                        Spacer(Modifier.height(FolioExperienceSpace.Sm))
                        Text("Preparing page $pageNumber…", color = FolioExperienceColors.InkSecondary)
                    }
                    else -> {
                        Text("Page $pageNumber", style = MaterialTheme.typography.titleMedium)
                        Text("Scroll to load this protected page.", color = FolioExperienceColors.InkSecondary)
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
    currentPage: Int,
    totalPages: Int,
    zoom: Float,
    interactionEnabled: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    FolioG1SignatureSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FolioExperienceSpace.Sm, vertical = FolioExperienceSpace.Xs),
        contentPadding = PaddingValues(horizontal = FolioExperienceSpace.Md, vertical = FolioExperienceSpace.Xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = interactionEnabled && currentPage > 1,
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Previous")
            }
            Text(
                "$currentPage / $totalPages",
                style = MaterialTheme.typography.labelLarge,
                color = FolioExperienceColors.InkSecondary,
            )
            Button(
                onClick = onNext,
                enabled = interactionEnabled && currentPage < totalPages,
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text("Next")
            }
        }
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
                enabled = interactionEnabled && zoom < 4f,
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
    }
}

@Composable
private fun FolioPhysicalLamp(
    progress: Float,
    isOn: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 96.dp, height = 128.dp)
            .semantics {
                contentDescription = "Hanging reading lamp"
                stateDescription = if (isOn) "Lowered and illuminated" else "Retracted and off"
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
                    listOf(Color(0xFFFFE9BE), Color(0xFFD7B77F), Color(0xFF9F8054)),
                ),
            )
            val bulbCenter = end.copy(y = end.y + unit * 0.225f)
            drawLine(
                color = Color(0xFF9C8B79),
                start = end.copy(y = end.y + unit * 0.16f),
                end = bulbCenter.copy(y = bulbCenter.y - unit * 0.045f),
                strokeWidth = unit * 0.035f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isOn && travel > 0.12f) {
                        listOf(Color(0xFFFFFBEA), Color(0xFFFFE9B5), Color(0xFFD9C69D))
                    } else {
                        listOf(Color(0xFFE6EAEB), Color(0xFFC1CBD0), Color(0xFF9BA9B2))
                    },
                    center = bulbCenter,
                    radius = unit * 0.105f,
                ),
                radius = unit * 0.082f,
                center = bulbCenter,
            )
            if (isOn && travel > 0.12f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x99FFE7A5), Color(0x00FFE7A5)),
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

@Composable
private fun FolioLampIllumination(
    modifier: Modifier = Modifier,
    intensity: Float,
) {
    androidx.compose.foundation.Canvas(modifier) {
        if (intensity <= 0f) return@Canvas
        val center = Offset(size.width * 0.84f, size.height * 0.13f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color(0x33FFE4A3).copy(alpha = intensity),
                    Color(0x18FFE4A3).copy(alpha = intensity),
                    Color.Transparent,
                ),
                center = center,
                radius = size.minDimension * 0.68f,
            ),
            radius = size.minDimension * 0.68f,
            center = center,
        )
    }
}
