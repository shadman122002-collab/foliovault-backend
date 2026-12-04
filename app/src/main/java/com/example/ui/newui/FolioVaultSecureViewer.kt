package com.example.ui.newui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.awaitFirstDown
import androidx.compose.ui.input.pointer.awaitPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.designsystem.FolioVaultAtmosphere
import com.example.ui.designsystem.FolioVaultGlassSurface
import com.example.ui.designsystem.FolioVaultPalette
import com.example.ui.designsystem.FolioVaultShape
import com.example.ui.viewmodel.ViewerState
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun FolioVaultSecureViewer(
    documentTitle: String,
    activationRef: String,
    viewer: ViewerState,
    onVisiblePageChange: (Int) -> Unit,
    onRequestPage: (Int) -> Unit,
    onRetryPage: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }
    val listState = rememberLazyListState()

    if (viewer.isPrivacyVeilActive) {
        PrivacyVeil(modifier = modifier.testTag("viewer_privacy_veil"))
        return
    }

    LaunchedEffect(listState, viewer.totalPages) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index?.plus(1)
        }.distinctUntilChanged().collect { page ->
            if (page != null) onVisiblePageChange(page)
        }
    }

    LaunchedEffect(listState, viewer.cachedPages, viewer.pageErrors, viewer.loadingPage, viewer.totalPages) {
        snapshotFlow {
            val visiblePages = listState.layoutInfo.visibleItemsInfo.map { it.index + 1 }
            if (viewer.loadingPage != null) {
                null
            } else {
                visiblePages.firstOrNull { page ->
                    page in 1..viewer.totalPages &&
                        !viewer.cachedPages.containsKey(page) &&
                        !viewer.pageErrors.containsKey(page)
                }
            }
        }.distinctUntilChanged().collect { page ->
            if (page != null) onRequestPage(page)
        }
    }

    FolioVaultAtmosphere(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                fill = Color(0xF2FFFFFF),
                elevation = 5.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("viewer_close_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close protected document")
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            documentTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "PROTECTED SESSION · " + activationRef,
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.CoreBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = FolioVaultShape.capsule,
                        color = Color(0xFFE5F4ED),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.Success, modifier = Modifier.size(14.dp))
                            Text("Protected", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.Success, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("continuous_protected_reader"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    count = viewer.totalPages.coerceAtLeast(1),
                    key = { index -> "protected-page-\${index + 1}" },
                ) { index ->
                    val pageNumber = index + 1
                    SecurePageSlot(
                        pageNumber = pageNumber,
                        totalPages = viewer.totalPages,
                        bitmap = viewer.cachedPages[pageNumber],
                        loading = viewer.loadingPage == pageNumber,
                        retryEnabled = viewer.loadingPage == null,
                        error = viewer.pageErrors[pageNumber],
                        onRetry = { onRetryPage(pageNumber) },
                    )
                }
            }

            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                fill = Color(0xF2FFFFFF),
                elevation = 5.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "PAGE " + viewer.currentPage.toString() + " OF " + viewer.totalPages.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkMuted,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (viewer.loadingPage != null) "Preparing page \${viewer.loadingPage}" else "Continuous reading",
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkMuted,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = FolioVaultPalette.Success, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Watermarked · device-bound · no export controls",
                            style = MaterialTheme.typography.labelSmall,
                            color = FolioVaultPalette.InkMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurePageSlot(
    pageNumber: Int,
    totalPages: Int,
    bitmap: android.graphics.Bitmap?,
    loading: Boolean,
    retryEnabled: Boolean,
    error: String?,
    onRetry: () -> Unit,
) {
    var scale by remember(pageNumber) { mutableFloatStateOf(1f) }
    var translation by remember(pageNumber) { mutableStateOf(Offset.Zero) }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(13.dp),
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("protected_page_slot_$pageNumber"),
    ) {
        when {
            bitmap != null && !bitmap.isRecycled -> {
                val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat())
                        .pointerInput(pageNumber) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size >= 2) {
                                        val before = pressed.map { it.previousPosition }
                                        val after = pressed.map { it.position }
                                        val previousDistance = averagePairDistance(before)
                                        val currentDistance = averagePairDistance(after)
                                        if (previousDistance > 0f && currentDistance > 0f) {
                                            scale = (scale * (currentDistance / previousDistance)).coerceIn(1f, 4f)
                                        }
                                        val previousCenter = averagePoint(before)
                                        val currentCenter = averagePoint(after)
                                        translation += currentCenter - previousCenter
                                        pressed.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Protected page $pageNumber of $totalPages",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = translation.x,
                                translationY = translation.y,
                            )
                            .testTag("protected_page_image_$pageNumber"),
                    )
                    if (scale > 1f) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                            shape = FolioVaultShape.capsule,
                            color = Color(0xEFFFFFFF),
                            shadowElevation = 2.dp,
                        ) {
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    translation = Offset.Zero
                                },
                                modifier = Modifier.testTag("viewer_fit_page_$pageNumber"),
                            ) {
                                Text("Fit page")
                            }
                        }
                    }
                }
            }

            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.707f)
                        .background(Color(0xFFFCFDFE))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.Danger, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Page $pageNumber could not be prepared", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(error, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.height(46.dp).testTag("viewer_retry_page_$pageNumber"),
                        enabled = retryEnabled,
                        shape = FolioVaultShape.control,
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Retry page")
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.707f)
                        .background(Color(0xFFFCFDFE)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (loading) {
                        CircularProgressIndicator(color = FolioVaultPalette.CoreBlue)
                        Spacer(Modifier.height(10.dp))
                        Text("Preparing page $pageNumber", style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                    } else {
                        Text("Page $pageNumber", style = MaterialTheme.typography.labelMedium, color = FolioVaultPalette.InkMuted)
                    }
                }
            }
        }
    }
}

private fun averagePoint(points: List<Offset>): Offset {
    if (points.isEmpty()) return Offset.Zero
    return Offset(
        x = points.sumOf { it.x.toDouble() }.toFloat() / points.size,
        y = points.sumOf { it.y.toDouble() }.toFloat() / points.size,
    )
}

private fun averagePairDistance(points: List<Offset>): Float {
    if (points.size < 2) return 0f
    var total = 0f
    var pairs = 0
    for (first in points.indices) {
        for (second in first + 1 until points.size) {
            total += (points[first] - points[second]).getDistance()
            pairs++
        }
    }
    return if (pairs == 0) 0f else total / pairs
}

@Composable
private fun PrivacyVeil(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF0F5FA)),
        contentAlignment = Alignment.Center,
    ) {
        FolioVaultGlassSurface(
            modifier = Modifier.padding(24.dp),
            shape = RoundedCornerShape(28.dp),
            fill = Color(0xF7FFFFFF),
            elevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.CoreBlue, modifier = Modifier.size(34.dp))
                Text("Document protected", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "The page is hidden while the app is not in the foreground. Return to continue your secure session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
            }
        }
    }
}
