package com.example.ui.screens.redesign

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.designsystem.FolioVaultGlassSurface
import com.example.ui.designsystem.FolioVaultWindowWidthClass
import com.example.ui.designsystem.classifyFolioVaultWindowWidth
import com.example.ui.designsystem.FolioVaultPalette
import com.example.ui.designsystem.FolioVaultShape
import com.example.ui.viewmodel.ViewerState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun ProtectedContinuousReaderScreen(
    documentTitle: String,
    viewer: ViewerState,
    onClose: () -> Unit,
    onRequestPage: (Int) -> Unit,
    onPageVisible: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
) {
    BackHandler { onClose() }
    // Keep scroll position while the protected page content is veiled in the background.
    val listState = rememberLazyListState()

    if (viewer.isPrivacyVeilActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FolioVaultPalette.Atmosphere),
            contentAlignment = Alignment.Center,
        ) {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                shape = FolioVaultShape.panel,
                fill = Color(0xF4FFFFFF),
                elevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = FolioVaultPalette.CoreBlueDeep,
                        modifier = Modifier.size(38.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Protected content hidden", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "The page will be requested again when the app is active.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FolioVaultPalette.InkSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = FolioVaultShape.capsule,
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(7.dp))
                        Text("Close protected reader")
                    }
                }
            }
        }
        return
    }

    LaunchedEffect(listState, viewer.totalPages) {
        snapshotFlow { listState.firstVisibleItemIndex + 1 }
            .distinctUntilChanged()
            .collect { page ->
                if (page in 1..viewer.totalPages) {
                    onPageVisible(page)
                    onRequestPage(page)
                    if (page < viewer.totalPages) onRequestPage(page + 1)
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FolioVaultPalette.Atmosphere),
    ) {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
            fill = Color(0xF5FFFFFF),
            elevation = 7.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Close protected document")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        documentTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = FolioVaultPalette.Success,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Protected · watermarked · device-bound",
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkSecondary,
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            val expandedReader = classifyFolioVaultWindowWidth(maxWidth) == FolioVaultWindowWidthClass.EXPANDED
            if (expandedReader) {
                Row(Modifier.fillMaxSize()) {
                    ProtectedPageList(
                        listState = listState,
                        viewer = viewer,
                        onRequestPage = onRequestPage,
                        onRetryPage = onRetryPage,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    ReaderInfoPanel(
                        documentTitle = documentTitle,
                        currentPage = viewer.currentPage,
                        totalPages = viewer.totalPages,
                        modifier = Modifier
                            .width(286.dp)
                            .fillMaxHeight()
                            .padding(end = 18.dp, top = 16.dp, bottom = 16.dp),
                    )
                }
            } else {
                ProtectedPageList(
                    listState = listState,
                    viewer = viewer,
                    onRequestPage = onRequestPage,
                    onRetryPage = onRetryPage,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        FolioVaultGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            shape = FolioVaultShape.capsule,
            fill = Color(0xF5FFFFFF),
            elevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Protected reading session",
                        style = MaterialTheme.typography.labelMedium,
                        color = FolioVaultPalette.InkSecondary,
                    )
                    Text(
                        "Page ${viewer.currentPage} of ${viewer.totalPages}",
                        style = MaterialTheme.typography.labelLarge,
                        color = FolioVaultPalette.CoreBlueDeep,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = (
                        viewer.currentPage.toFloat() /
                            viewer.totalPages.coerceAtLeast(1).toFloat()
                        ).coerceIn(0f, 1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(FolioVaultShape.capsule),
                    color = FolioVaultPalette.CoreBlue,
                    trackColor = FolioVaultPalette.Mist,
                )
                Text(
                    "Scroll to read · pinch to zoom · double-tap or Reset zoom to return",
                    style = MaterialTheme.typography.labelSmall,
                    color = FolioVaultPalette.InkMuted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ProtectedReaderPage(
    pageNumber: Int,
    totalPages: Int,
    bitmap: android.graphics.Bitmap?,
    loading: Boolean,
    error: String?,
    onRequest: () -> Unit,
    onRetry: () -> Unit,
) {
    LaunchedEffect(pageNumber, bitmap, loading, error) {
        if (bitmap == null && !loading && error == null) onRequest()
    }

    val zoomState = remember(pageNumber, bitmap) { mutableFloatStateOf(1f) }
    val offsetState = remember(pageNumber, bitmap) { mutableStateOf(Offset.Zero) }
    val pageSizeState = remember(pageNumber, bitmap) { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val twoFingerZoomAndPan = Modifier.pointerInput(pageNumber, bitmap) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                val pressedPointers = event.changes.count { it.pressed }
                if (pressedPointers >= 2) {
                    val activePointers = event.changes.filter { it.pressed }.take(2)
                    val first = activePointers[0]
                    val second = activePointers[1]
                    val previousDistance = (first.previousPosition - second.previousPosition).getDistance()
                    val currentDistance = (first.position - second.position).getDistance()
                    val zoomChange = if (previousDistance > 0.001f) currentDistance / previousDistance else 1f
                    val previousCentroid = (first.previousPosition + second.previousPosition) / 2f
                    val currentCentroid = (first.position + second.position) / 2f
                    val panChange = currentCentroid - previousCentroid
                    val nextZoom = (zoomState.floatValue * zoomChange).coerceIn(1f, 3.5f)
                    zoomState.floatValue = nextZoom
                    if (nextZoom <= 1.001f) {
                        offsetState.value = Offset.Zero
                    } else {
                        val width = pageSizeState.value.width.toFloat()
                        val height = pageSizeState.value.height.toFloat()
                        val maxX = (width * (nextZoom - 1f) / 2f).coerceAtLeast(0f)
                        val maxY = (height * (nextZoom - 1f) / 2f).coerceAtLeast(0f)
                        val nextOffset = offsetState.value + panChange
                        offsetState.value = Offset(
                            x = nextOffset.x.coerceIn(-maxX, maxX),
                            y = nextOffset.y.coerceIn(-maxY, maxY),
                        )
                    }
                    event.changes.filter { it.pressed }.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
    ) {
        when {
            bitmap != null && !bitmap.isRecycled -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .onSizeChanged { pageSizeState.value = it }
                        .clip(RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                        contentDescription = "Protected PDF page $pageNumber of $totalPages. Pinch to zoom; double-tap to reset.",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                            .then(twoFingerZoomAndPan)
                            .pointerInput(pageNumber, bitmap) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        zoomState.floatValue = 1f
                                        offsetState.value = Offset.Zero
                                    },
                                )
                            }
                            .graphicsLayer {
                                scaleX = zoomState.floatValue
                                scaleY = zoomState.floatValue
                                translationX = offsetState.value.x
                                translationY = offsetState.value.y
                            }
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    if (zoomState.floatValue > 1.01f) {
                        OutlinedButton(
                            onClick = {
                                zoomState.floatValue = 1f
                                offsetState.value = Offset.Zero
                            },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(9.dp).heightIn(min = 48.dp),
                            shape = FolioVaultShape.capsule,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xEFFFFFFF),
                                contentColor = FolioVaultPalette.Ink,
                            ),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Reset zoom")
                        }
                    }
                }
            }
            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .padding(22.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = FolioVaultPalette.Danger)
                    Spacer(Modifier.height(8.dp))
                    Text("Page $pageNumber could not be loaded", style = MaterialTheme.typography.titleMedium)
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                    OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 10.dp)) {
                        Text("Retry this page")
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = FolioVaultPalette.CoreBlue,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(
                        if (loading) "Rendering protected page $pageNumber…" else "Loading page $pageNumber…",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
            }
        }
    }
}


@Composable
private fun ProtectedPageList(
    listState: androidx.compose.foundation.lazy.LazyListState,
    viewer: ViewerState,
    onRequestPage: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(
            count = viewer.totalPages.coerceAtLeast(1),
            key = { index -> index + 1 },
        ) { index ->
            val page = index + 1
            ProtectedReaderPage(
                pageNumber = page,
                totalPages = viewer.totalPages,
                bitmap = viewer.pageBitmaps[page],
                loading = page in viewer.loadingPages,
                error = viewer.pageErrors[page],
                onRequest = { onRequestPage(page) },
                onRetry = { onRetryPage(page) },
            )
        }
    }
}

@Composable
private fun ReaderInfoPanel(
    documentTitle: String,
    currentPage: Int,
    totalPages: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(start = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = Color(0xF7FFFFFF),
            elevation = 3.dp,
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("DOCUMENT", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                Spacer(Modifier.height(8.dp))
                Text(documentTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Text("Reading progress", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Page $currentPage of $totalPages",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioVaultPalette.InkSecondary,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = (
                        currentPage.toFloat() / totalPages.coerceAtLeast(1).toFloat()
                    ).coerceIn(0f, 1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(FolioVaultShape.capsule),
                    color = FolioVaultPalette.CoreBlue,
                    trackColor = FolioVaultPalette.Mist,
                )
            }
        }
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("PROTECTED SESSION", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                Spacer(Modifier.height(10.dp))
                ReaderSecurityFact("Server-rendered page images")
                ReaderSecurityFact("Watermarked document content")
                ReaderSecurityFact("Device-bound access")
                ReaderSecurityFact("Original PDF bytes remain server-side")
            }
        }
    }
}

@Composable
private fun ReaderSecurityFact(label: String) {
    Row(
        modifier = Modifier.padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Default.Security,
            contentDescription = null,
            tint = FolioVaultPalette.Success,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
    }
}
