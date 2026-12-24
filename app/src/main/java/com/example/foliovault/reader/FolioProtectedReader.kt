package com.example.foliovault.reader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.window.layout.FoldingFeature
import com.example.foliovault.navigation.rememberFolioWindowPosture
import com.example.foliovault.design.rememberSystemAnimationsEnabled
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.RecipientUiState
import com.example.ui.viewmodel.RecipientViewModel

@Composable
fun FolioProtectedReader(state: RecipientUiState, viewModel: RecipientViewModel) {
    val posture = rememberFolioWindowPosture()
    BackHandler(enabled = state.viewer.isOpen) { viewModel.closeProtectedViewer() }
    val density = LocalDensity.current
    var containerPositionInWindow by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
            val next = coordinates.positionInWindow()
            if (next != containerPositionInWindow) containerPositionInWindow = next
        },
    ) {
        val readerMaxWidth = maxWidth
        val readerMaxHeight = maxHeight
        val containerOffsetX = with(density) { containerPositionInWindow.x.toDp() }
        val containerOffsetY = with(density) { containerPositionInWindow.y.toDp() }
        val hingeStart = posture.hingeStartDp.dp - containerOffsetX
        val hingeEnd = posture.hingeEndDp.dp - containerOffsetX
        val hingeTop = posture.hingeTopDp.dp - containerOffsetY
        val hingeBottom = posture.hingeBottomDp.dp - containerOffsetY

        if (!posture.isSeparating) {
            ProtectedReaderContent(state, viewModel)
        } else if (posture.orientation == FoldingFeature.Orientation.VERTICAL) {
            val leftPaneWidth = (hingeStart - 8.dp).coerceAtLeast(0.dp)
            val rightPaneStart = (hingeEnd + 12.dp).coerceIn(0.dp, readerMaxWidth)
            val rightPaneWidth = (readerMaxWidth - rightPaneStart - 8.dp).coerceAtLeast(0.dp)
            val useRightPane = rightPaneWidth >= leftPaneWidth
            Row(Modifier.fillMaxSize()) {
                if (useRightPane) {
                    Spacer(Modifier.width(rightPaneStart))
                    Box(Modifier.width(rightPaneWidth).fillMaxHeight()) {
                        if (rightPaneWidth >= 240.dp && readerMaxHeight >= 360.dp) {
                            ProtectedReaderContent(state, viewModel)
                        } else {
                            FoldedReaderUnavailable(Modifier.fillMaxSize(), viewModel::closeProtectedViewer)
                        }
                    }
                } else {
                    Box(Modifier.width(leftPaneWidth).fillMaxHeight()) {
                        if (leftPaneWidth >= 240.dp && readerMaxHeight >= 360.dp) {
                            ProtectedReaderContent(state, viewModel)
                        } else {
                            FoldedReaderUnavailable(Modifier.fillMaxSize(), viewModel::closeProtectedViewer)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        } else if (posture.orientation == FoldingFeature.Orientation.HORIZONTAL) {
            val upperPaneHeight = (hingeTop - 8.dp).coerceIn(0.dp, readerMaxHeight)
            val lowerStart = (hingeBottom + 8.dp).coerceIn(0.dp, readerMaxHeight)
            val hingeGutter = (lowerStart - upperPaneHeight).coerceAtLeast(0.dp)
            val lowerPaneHeight = (readerMaxHeight - lowerStart).coerceAtLeast(0.dp)

            when {
                upperPaneHeight >= lowerPaneHeight && upperPaneHeight >= 360.dp -> {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().height(upperPaneHeight)) {
                            ProtectedReaderContent(state, viewModel)
                        }
                        Spacer(Modifier.height(hingeGutter))
                        Spacer(Modifier.weight(1f))
                    }
                }
                lowerPaneHeight > upperPaneHeight && lowerPaneHeight >= 360.dp -> {
                    Column(Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(upperPaneHeight))
                        Spacer(Modifier.height(hingeGutter))
                        Box(Modifier.fillMaxWidth().height(lowerPaneHeight)) {
                            ProtectedReaderContent(state, viewModel)
                        }
                    }
                }
                upperPaneHeight >= lowerPaneHeight && upperPaneHeight > 0.dp -> {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().height(upperPaneHeight)) {
                            FoldedReaderUnavailable(Modifier.fillMaxSize(), viewModel::closeProtectedViewer)
                        }
                        Spacer(Modifier.height(hingeGutter))
                        Spacer(Modifier.weight(1f))
                    }
                }
                lowerPaneHeight > 0.dp -> {
                    Column(Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(upperPaneHeight))
                        Spacer(Modifier.height(hingeGutter))
                        Box(Modifier.fillMaxWidth().height(lowerPaneHeight)) {
                            FoldedReaderUnavailable(Modifier.fillMaxSize(), viewModel::closeProtectedViewer)
                        }
                    }
                }
                else -> FoldedReaderUnavailable(Modifier.fillMaxSize(), viewModel::closeProtectedViewer)
            }
        } else {
            FoldedReaderUnavailable(Modifier.fillMaxSize(), viewModel::closeProtectedViewer)
        }
    }
}

@Composable
private fun FoldedReaderUnavailable(modifier: Modifier, onClose: () -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val compact = maxHeight < 400.dp || LocalDensity.current.fontScale >= 1.5f
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (compact) 8.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Info, null, tint = Color(0xFF1C5874), modifier = Modifier.size(32.dp))
            Text("Adjust the foldable posture", color = Color(0xFF18384D), fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            Text(
                "The current hinge leaves too little clear space for the protected Reader. Change the posture or resize the app to continue.",
                color = Color(0xFF526B78),
                fontSize = 12.sp,
            )
            Button(onClick = onClose) { Text("Close reader") }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProtectedReaderContent(state: RecipientUiState, viewModel: RecipientViewModel) {
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val viewer = state.viewer
    var zoom by remember(viewer.documentBinding?.documentId) { mutableFloatStateOf(1f) }
    var bedtime by remember(viewer.documentBinding?.documentId) { mutableStateOf(false) }
    var breakMode by remember(viewer.documentBinding?.documentId) { mutableStateOf(false) }
    var lampLowered by remember(viewer.documentBinding?.documentId) { mutableStateOf(false) }
    val lampProgress = remember(viewer.documentBinding?.documentId) { Animatable(0f) }

    LaunchedEffect(lampLowered, viewer.isPrivacyVeilActive, viewer.isOpen) {
        val target = if (lampLowered && viewer.isOpen && !viewer.isPrivacyVeilActive) 1f else 0f
        if (systemAnimationsEnabled) {
            lampProgress.animateTo(
                target,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
            )
        } else {
            lampProgress.snapTo(target)
        }
    }
    LaunchedEffect(viewer.isPrivacyVeilActive) {
        if (viewer.isPrivacyVeilActive) lampLowered = false
    }

    Column(
        Modifier.fillMaxSize().background(if (bedtime) Color(0xFFEAE3D4) else Color(0xFFE9EFF1))
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().background(Color(0xEAF8FBFC)).padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            val toolbarMaxWidth = maxWidth
            val compactReaderToolbar = toolbarMaxWidth < 600.dp || LocalDensity.current.fontScale >= 1.5f
            if (compactReaderToolbar) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = viewModel::closeProtectedViewer) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close protected reader", tint = Color(0xFF18384D))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(viewer.documentBinding?.documentTitle ?: "Protected document", color = Color(0xFF18384D), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                            Text("PAGE ${viewer.currentPage} OF ${viewer.totalPages}", color = Color(0xFF526B78), fontSize = 10.sp, letterSpacing = 1.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        }
                    }
                    if (toolbarMaxWidth >= 264.dp) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ReaderZoomOutButton(zoom, viewer.isPrivacyVeilActive) { zoom = (zoom - 0.25f).coerceAtLeast(1f) }
                            ReaderZoomInButton(zoom, viewer.isPrivacyVeilActive) { zoom = (zoom + 0.25f).coerceAtMost(3.5f) }
                            ReaderBedtimeButton(bedtime) { bedtime = !bedtime }
                            ReaderBreakButton(breakMode) { breakMode = !breakMode }
                            ReaderLampButton(lampLowered, viewer.isPrivacyVeilActive) { lampLowered = !lampLowered }
                        }
                    } else {
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                ReaderZoomOutButton(zoom, viewer.isPrivacyVeilActive) { zoom = (zoom - 0.25f).coerceAtLeast(1f) }
                                ReaderZoomInButton(zoom, viewer.isPrivacyVeilActive) { zoom = (zoom + 0.25f).coerceAtMost(3.5f) }
                                ReaderBedtimeButton(bedtime) { bedtime = !bedtime }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                ReaderBreakButton(breakMode) { breakMode = !breakMode }
                                ReaderLampButton(lampLowered, viewer.isPrivacyVeilActive) { lampLowered = !lampLowered }
                            }
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = viewModel::closeProtectedViewer) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close protected reader", tint = Color(0xFF18384D))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(viewer.documentBinding?.documentTitle ?: "Protected document", color = Color(0xFF18384D), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                        Text("PAGE ${viewer.currentPage} OF ${viewer.totalPages}", color = Color(0xFF526B78), fontSize = 10.sp, letterSpacing = 1.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    ReaderZoomOutButton(zoom, viewer.isPrivacyVeilActive) { zoom = (zoom - 0.25f).coerceAtLeast(1f) }
                    ReaderZoomInButton(zoom, viewer.isPrivacyVeilActive) { zoom = (zoom + 0.25f).coerceAtMost(3.5f) }
                    ReaderBedtimeButton(bedtime) { bedtime = !bedtime }
                    ReaderBreakButton(breakMode) { breakMode = !breakMode }
                    ReaderLampButton(lampLowered, viewer.isPrivacyVeilActive) { lampLowered = !lampLowered }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(Color(0xEAF8FBFC)).padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Zoom", color = Color(0xFF526B78), fontSize = 11.sp)
            Slider(
                value = zoom,
                onValueChange = { zoom = it },
                valueRange = 1f..3.5f,
                enabled = !viewer.isPrivacyVeilActive,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp).semantics {
                    contentDescription = "Zoom level"
                    stateDescription = "${(zoom * 100).toInt()} percent"
                },
            )
            Text("${(zoom * 100).toInt()}%", color = Color(0xFF18384D), fontSize = 11.sp)
            TextButton(onClick = { zoom = 1f }, enabled = zoom != 1f && !viewer.isPrivacyVeilActive) {
                Text("Reset")
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (breakMode && !viewer.isPrivacyVeilActive) {
                Box(Modifier.fillMaxSize().background(Color(0xF1E8EFF0)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Coffee, null, tint = Color(0xFF1C5874), modifier = Modifier.size(42.dp))
                        Text("Reading paused", color = Color(0xFF18384D), fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
                        Text("Your protected session remains active on this device.", color = Color(0xFF526B78), fontSize = 12.sp)
                        Button(onClick = { breakMode = false }) { Text("Resume reading") }
                    }
                }
            } else if (viewer.isPrivacyVeilActive) {
                Box(Modifier.fillMaxSize().background(Color(0xFF18384D)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Bedtime, null, tint = Color.White, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Protected content is hidden", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Return to the app to restore the reading session.", color = Color(0xFFD6E2E7), fontSize = 12.sp)
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 128.dp, bottom = 22.dp),
                ) {
                    items((1..viewer.totalPages).toList(), key = { it }) { page ->
                        LaunchedEffect(page, viewer.documentBinding?.documentId) { viewModel.markViewerPageVisible(page) }
                        val bitmap = viewer.pageBitmaps[page] ?: if (page == viewer.currentPage) viewer.currentBitmap else null
                        var pageViewport by remember(viewer.documentBinding?.documentId, page) {
                            mutableStateOf(IntSize.Zero)
                        }
                        var pagePan by remember(viewer.documentBinding?.documentId, page) {
                            mutableStateOf(Offset.Zero)
                        }
                        val pageTransform = rememberTransformableState { centroid, zoomChange, panChange, _ ->
                            val previousZoom = zoom
                            val nextZoom = (previousZoom * zoomChange).coerceIn(1f, 3.5f)
                            val zoomFactor = nextZoom / previousZoom
                            val focalOffset = Offset(
                                x = centroid.x - pageViewport.width / 2f,
                                y = centroid.y - pageViewport.height / 2f,
                            )
                            val nextPan = Offset(
                                x = pagePan.x + focalOffset.x * (1f - zoomFactor) + panChange.x,
                                y = pagePan.y + focalOffset.y * (1f - zoomFactor) + panChange.y,
                            )
                            zoom = nextZoom
                            if (nextZoom > 1f) {
                                val maxX = pageViewport.width * (nextZoom - 1f) / 2f
                                val maxY = pageViewport.height * (nextZoom - 1f) / 2f
                                pagePan = Offset(
                                    x = nextPan.x.coerceIn(-maxX, maxX),
                                    y = nextPan.y.coerceIn(-maxY, maxY),
                                )
                            } else {
                                pagePan = Offset.Zero
                            }
                        }
                        LaunchedEffect(zoom, pageViewport) {
                            if (zoom <= 1f) {
                                pagePan = Offset.Zero
                            } else {
                                val maxX = pageViewport.width * (zoom - 1f) / 2f
                                val maxY = pageViewport.height * (zoom - 1f) / 2f
                                pagePan = Offset(
                                    x = pagePan.x.coerceIn(-maxX, maxX),
                                    y = pagePan.y.coerceIn(-maxY, maxY),
                                )
                            }
                        }
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (bitmap != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Protected PDF page $page. Pinch to zoom; drag to pan when zoomed.",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSizeChanged { pageViewport = it }
                                        .transformable(
                                            state = pageTransform,
                                            canPan = { zoom > 1f },
                                            lockRotationOnZoomPan = true,
                                            enabled = !viewer.isPrivacyVeilActive,
                                        )
                                        .graphicsLayer {
                                            scaleX = zoom
                                            scaleY = zoom
                                            val maxX = size.width * (zoom - 1f) / 2f
                                            val maxY = size.height * (zoom - 1f) / 2f
                                            translationX = pagePan.x.coerceIn(-maxX, maxX)
                                            translationY = pagePan.y.coerceIn(-maxY, maxY)
                                        },
                                )
                            } else if (page in viewer.loadingPages || page == viewer.currentPage && viewer.isLoadingPage) {
                                Box(Modifier.fillMaxWidth().height(460.dp).semantics {
                                    contentDescription = "Loading protected PDF page $page"
                                    liveRegion = LiveRegionMode.Polite
                                }, contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            } else if (viewer.pageErrors[page] != null) {
                                Column(Modifier.fillMaxWidth().height(260.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text(viewer.pageErrors[page] ?: "Page unavailable", color = Color(0xFF8E4540), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                                    TextButton(onClick = { viewModel.retryViewerPage(page) }) { Text("Retry page") }
                                }
                            } else {
                                Box(Modifier.fillMaxWidth().height(460.dp), contentAlignment = Alignment.Center) {
                                    Text("Preparing page $page", color = Color(0xFF526B78))
                                }
                            }
                        }
                    }
                }
                ReaderLampOverlay(progress = lampProgress.value, modifier = Modifier.fillMaxSize())
            }
        }
        state.errorBanner?.let { Text(it, color = Color(0xFF9B3E38), fontSize = 12.sp, modifier = Modifier.padding(8.dp).semantics { liveRegion = LiveRegionMode.Polite }) }
        viewer.pageError?.let { Text(it, color = Color(0xFF9B3E38), fontSize = 12.sp, modifier = Modifier.padding(8.dp).semantics { liveRegion = LiveRegionMode.Polite }) }
    }
}

@Composable
private fun ReaderZoomOutButton(zoom: Float, privacyVeil: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = zoom > 1f && !privacyVeil) {
        Icon(Icons.Rounded.ZoomOut, "Zoom out")
    }
}

@Composable
private fun ReaderZoomInButton(zoom: Float, privacyVeil: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = zoom < 3.5f && !privacyVeil) {
        Icon(Icons.Rounded.ZoomIn, "Zoom in")
    }
}

@Composable
private fun ReaderBedtimeButton(bedtime: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { stateDescription = if (bedtime) "Bedtime tone on" else "Bedtime tone off" },
    ) {
        Icon(
            if (bedtime) Icons.Rounded.LightMode else Icons.Rounded.Bedtime,
            if (bedtime) "Turn off bedtime tone" else "Bedtime reading tone",
        )
    }
}

@Composable
private fun ReaderBreakButton(breakMode: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { stateDescription = if (breakMode) "Reading paused" else "Reading active" },
    ) {
        Icon(
            if (breakMode) Icons.Rounded.PlayCircle else Icons.Rounded.Coffee,
            if (breakMode) "Resume reading" else "Take a reading break",
        )
    }
}

@Composable
private fun ReaderLampButton(lampLowered: Boolean, privacyVeil: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = !privacyVeil,
        modifier = Modifier.semantics { stateDescription = if (lampLowered) "Lamp lowered" else "Lamp retracted" },
    ) {
        Icon(
            Icons.Rounded.LightMode,
            if (lampLowered) "Retract lamp" else "Lower lamp",
            tint = if (lampLowered) Color(0xFFB07B35) else Color(0xFF526B78),
        )
    }
}

@Composable
private fun ReaderLampOverlay(progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0.001f) return@Canvas
        val x = size.width * 0.86f
        val cableTop = 0f
        val cableEnd = 18.dp.toPx() + 52.dp.toPx() * p
        val shadeTop = cableEnd
        val shadeBottom = shadeTop + 24.dp.toPx()
        val lightCenter = Offset(x, shadeBottom + 28.dp.toPx())
        // Keep the lamp's illumination entirely inside its reserved header band.
        // The protected PDF page images begin below this clip and are never tinted.
        clipRect(left = 0f, top = 0f, right = size.width, bottom = 128.dp.toPx()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF4D7A2).copy(alpha = 0.08f * p), Color.Transparent),
                    center = lightCenter,
                    radius = 420.dp.toPx(),
                ),
                size = size,
            )
        }
        drawLine(Color(0xFF8B9DA3).copy(alpha = p), Offset(x, cableTop), Offset(x, cableEnd), strokeWidth = 1.5.dp.toPx())
        val shade = Path().apply {
            moveTo(x - 24.dp.toPx(), shadeTop)
            lineTo(x + 24.dp.toPx(), shadeTop)
            lineTo(x + 34.dp.toPx(), shadeBottom)
            lineTo(x - 34.dp.toPx(), shadeBottom)
            close()
        }
        drawPath(shade, Color(0xFFDCE6E8).copy(alpha = p))
        drawPath(shade, Color(0xFF91A9B2).copy(alpha = p), style = Stroke(width = 1.dp.toPx()))
        drawCircle(Color(0xFFFFE6B8).copy(alpha = p), radius = 7.dp.toPx(), center = Offset(x, shadeBottom + 3.dp.toPx()))
        drawCircle(Color(0xFFFFD994).copy(alpha = p * 0.35f), radius = 15.dp.toPx(), center = Offset(x, shadeBottom + 5.dp.toPx()))
    }
}
