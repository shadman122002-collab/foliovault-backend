package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.security.MessageDigest
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import androidx.compose.runtime.snapshotFlow
import com.example.R
import com.example.ui.viewmodel.ViewerState

@Composable
private fun ReaderComfortSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    tag: String,
    description: String,
    onValueChange: (Float) -> Unit,
) {
    androidx.compose.foundation.layout.Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(72.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier
                .weight(1f)
                .testTag(tag)
                .semantics {
                    contentDescription = description
                    stateDescription = "${(value * 100).toInt()} percent"
                },
        )
        Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(38.dp))
    }
}

private fun readerPositionPreferenceKey(activationRef: String): String {
    // Activation reference identifies the device/document binding and survives Owner title edits.
    val identity = activationRef
    val digest = MessageDigest.getInstance("SHA-256").digest(identity.toByteArray(Charsets.UTF_8))
    val compactDigest = digest.take(12).joinToString("") { byte ->
        "%02x".format(byte.toInt() and 0xff)
    }
    return "reader_page_$compactDigest"
}

private fun warmReaderPageColor(amount: Float): Color {
    val warmth = amount.coerceIn(0f, 1f)
    val target = Color(0xFFF3E3C5)
    return Color(
        red = 1f + (target.red - 1f) * warmth,
        green = 1f + (target.green - 1f) * warmth,
        blue = 1f + (target.blue - 1f) * warmth,
        alpha = 1f,
    )
}

@Composable
fun ProtectedPageViewerScreen(
    documentTitle: String,
    activationRef: String,
    viewer: ViewerState,
    onNavigatePage: (Int) -> Unit,
    onRetryPage: () -> Unit,
    onClose: () -> Unit,
    onRequestPage: (Int) -> Unit = onNavigatePage,
    onPageVisible: (Int) -> Unit = onNavigatePage,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val readerPreferences = remember {
        context.getSharedPreferences("foliovault_reader_preferences", Context.MODE_PRIVATE)
    }
    val listState = rememberLazyListState()
    var isBreakMode by remember { mutableStateOf(false) }
    var isBedtimeMode by remember {
        mutableStateOf(readerPreferences.getBoolean("bedtime_mode_enabled", false))
    }
    var showPageJumpDialog by remember { mutableStateOf(false) }
    var pageJumpInput by remember { mutableStateOf("") }
    var pageJumpSlider by remember { mutableFloatStateOf(1f) }
    var bedtimeWarmth by remember {
        mutableFloatStateOf(readerPreferences.getFloat("bedtime_warmth", 0.72f).coerceIn(0.2f, 1f))
    }
    var bedtimeBrightness by remember {
        mutableFloatStateOf(readerPreferences.getFloat("bedtime_brightness", 1f).coerceIn(0.75f, 1.1f))
    }
    var bedtimeContrast by remember {
        mutableFloatStateOf(readerPreferences.getFloat("bedtime_contrast", 1f).coerceIn(0.8f, 1.2f))
    }
    val readerBackground = if (isBedtimeMode) Color(0xFF10131B) else MaterialTheme.colorScheme.background
    val readerSurface = if (isBedtimeMode) Color(0xFF1B202B) else MaterialTheme.colorScheme.surface
    val readerPageSurface = if (isBedtimeMode) warmReaderPageColor(bedtimeWarmth) else MaterialTheme.colorScheme.surface
    var pageZooms by remember { mutableStateOf<Map<Int, Float>>(emptyMap()) }
    var pageOffsets by remember { mutableStateOf<Map<Int, Offset>>(emptyMap()) }
    val safeTotalPages = viewer.totalPages.coerceAtLeast(1)
    val activePage = (listState.firstVisibleItemIndex + 1).coerceIn(1, safeTotalPages)
    val activePageZoom = pageZooms[activePage] ?: 1f
    val readerScope = rememberCoroutineScope()

    // Keep reader comfort preferences across document changes and app restarts.
    LaunchedEffect(isBedtimeMode) {
        readerPreferences.edit().putBoolean("bedtime_mode_enabled", isBedtimeMode).apply()
    }
    LaunchedEffect(bedtimeWarmth) {
        readerPreferences.edit().putFloat("bedtime_warmth", bedtimeWarmth.coerceIn(0.2f, 1f)).apply()
    }
    LaunchedEffect(bedtimeBrightness) {
        readerPreferences.edit().putFloat("bedtime_brightness", bedtimeBrightness.coerceIn(0.75f, 1.1f)).apply()
    }
    LaunchedEffect(bedtimeContrast) {
        readerPreferences.edit().putFloat("bedtime_contrast", bedtimeContrast.coerceIn(0.8f, 1.2f)).apply()
    }

    BackHandler {
        if (isBreakMode) isBreakMode = false else onClose()
    }

    if (viewer.isPrivacyVeilActive) {
        PrivacyVeilOverlay(modifier = modifier.testTag("viewer_privacy_veil"))
        return
    }

    val readerPositionKey = remember(activationRef) {
        readerPositionPreferenceKey(activationRef)
    }
    var hasRestoredReaderPosition by remember(readerPositionKey) { mutableStateOf(false) }

    LaunchedEffect(viewer.totalPages, readerPositionKey) {
        if (viewer.totalPages > 0 && !hasRestoredReaderPosition) {
            val savedPage = readerPreferences.getInt(
                readerPositionKey,
                viewer.currentPage.coerceAtLeast(1),
            )
            val targetPage = savedPage.coerceIn(1, viewer.totalPages)
            if (targetPage > 1) listState.scrollToItem(targetPage - 1)
            // Persist and publish the restored page before the initial scroll observation
            // can overwrite the saved position with page 1.
            readerPreferences.edit().putInt(readerPositionKey, targetPage).apply()
            hasRestoredReaderPosition = true
            onPageVisible(targetPage)
        }
    }

    LaunchedEffect(listState, readerPositionKey, viewer.documentBinding?.deviceId, viewer.documentBinding?.activationRef) {
        snapshotFlow { listState.firstVisibleItemIndex + 1 }
            .distinctUntilChanged()
            .collect { pageNumber ->
                if (hasRestoredReaderPosition) {
                    onPageVisible(pageNumber)
                    readerPreferences.edit()
                        .putInt(readerPositionKey, pageNumber.coerceIn(1, viewer.totalPages.coerceAtLeast(1)))
                        .apply()
                }
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isBedtimeMode) {
                    Brush.linearGradient(listOf(readerBackground, readerBackground))
                } else {
                    Brush.radialGradient(
                        colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                            listOf(Color(0xFF1A2941), readerBackground, Color(0xFF070C16))
                        } else {
                            listOf(Color(0xFFE7EEFC), readerBackground, Color(0xFFF9FAFE))
                        },
                        radius = 1450f,
                    )
                },
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Surface(
            color = readerSurface.copy(alpha = 0.68f),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.12f),
                    ),
                ),
            ),
            shadowElevation = 10.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.background(
                    Brush.linearGradient(
                        colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                            listOf(Color(0xA91C2A40), Color(0x662F496B), Color(0x99101828))
                        } else {
                            listOf(Color(0xEFFFFFFF), Color(0x99E4EDFC), Color(0xDDFBFCFF))
                        },
                    ),
                ),
            ) {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("viewer_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close protected viewer",
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = documentTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Page $activePage of $safeTotalPages • Protected reader",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    SecurityStatusPill(
                        label = "Protected",
                        tone = PillTone.COBALT,
                        icon = Icons.Outlined.Security,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
                // A quiet document-position rail gives continuous-reader context without
                // adding another card or competing with the protected document itself.
                val readingProgress = (activePage.toFloat() / safeTotalPages.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .semantics {
                            contentDescription = "Reading progress ${(readingProgress * 100).toInt()} percent"
                            progressBarRangeInfo = ProgressBarRangeInfo(readingProgress, 0f..1f)
                        }
                        .testTag("viewer_reading_progress_track"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(readingProgress)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("viewer_reading_progress_value"),
                    )
                }
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("viewer_reader_controls")
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val next = (activePageZoom / 1.25f).coerceAtLeast(1f)
                                pageZooms = pageZooms + (activePage to next)
                                if (next <= 1f) pageOffsets = pageOffsets - activePage
                            },
                            enabled = activePageZoom > 1f,
                            modifier = Modifier.testTag("viewer_zoom_out"),
                        ) { Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out page $activePage, current zoom ${(activePageZoom * 100).toInt()} percent") }
                        IconButton(
                            onClick = {
                                pageZooms = pageZooms + (activePage to (activePageZoom * 1.25f).coerceAtMost(4f))
                            },
                            enabled = activePageZoom < 4f,
                            modifier = Modifier.testTag("viewer_zoom_in"),
                        ) { Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in page $activePage, current zoom ${(activePageZoom * 100).toInt()} percent") }
                    }
                    TextButton(
                        onClick = {
                            pageZooms = pageZooms + (activePage to 1f)
                            pageOffsets = pageOffsets - activePage
                        },
                        enabled = activePageZoom > 1f,
                        modifier = Modifier.testTag("viewer_zoom_reset"),
                    ) {
                        Text("Reset zoom")
                    }
                    TextButton(
                        onClick = {
                            pageJumpInput = activePage.toString()
                            pageJumpSlider = activePage.toFloat()
                            showPageJumpDialog = true
                        },
                        modifier = Modifier.testTag("viewer_page_jump"),
                    ) {
                        Text("Go to page")
                    }
                    TextButton(
                        onClick = { isBedtimeMode = !isBedtimeMode },
                        modifier = Modifier
                            .testTag("viewer_bedtime_mode")
                            .semantics {
                                contentDescription = "Bedtime reading mode"
                                stateDescription = if (isBedtimeMode) {
                                    "Enabled. Warm page tone controls are available."
                                } else {
                                    "Disabled. Standard page appearance is active."
                                }
                            },
                    ) {
                        Text(if (isBedtimeMode) "Day mode" else "Bedtime")
                    }
                    TextButton(onClick = { isBreakMode = true }, modifier = Modifier.testTag("viewer_break_mode")) {
                        Text("Take a break")
                    }
                }
                if (isBedtimeMode) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        ReaderComfortSlider(
                            label = "Warmth",
                            value = bedtimeWarmth,
                            valueRange = 0.2f..1f,
                            steps = 3,
                            tag = "viewer_bedtime_warmth",
                            description = "Warm page tone intensity",
                            onValueChange = { bedtimeWarmth = it },
                        )
                        ReaderComfortSlider(
                            label = "Brightness",
                            value = bedtimeBrightness,
                            valueRange = 0.75f..1.1f,
                            steps = 6,
                            tag = "viewer_bedtime_brightness",
                            description = "PDF page brightness",
                            onValueChange = { bedtimeBrightness = it },
                        )
                        ReaderComfortSlider(
                            label = "Contrast",
                            value = bedtimeContrast,
                            valueRange = 0.8f..1.2f,
                            steps = 7,
                            tag = "viewer_bedtime_contrast",
                            description = "PDF page contrast",
                            onValueChange = { bedtimeContrast = it },
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        if (showPageJumpDialog) {
            val requestedPage = pageJumpInput.toIntOrNull()
            val isValidPage = requestedPage != null && requestedPage in 1..safeTotalPages
            AlertDialog(
                onDismissRequest = { showPageJumpDialog = false },
                title = { Text("Go to page") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Choose a page from 1 to ${safeTotalPages}.")
                        OutlinedTextField(
                            value = pageJumpInput,
                            onValueChange = { value ->
                                pageJumpInput = value.filter { it.isDigit() }.take(7)
                                pageJumpInput.toIntOrNull()?.let { number ->
                                    if (number in 1..safeTotalPages) pageJumpSlider = number.toFloat()
                                }
                            },
                            label = { Text("Page number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = pageJumpInput.isNotBlank() && !isValidPage,
                            modifier = Modifier.fillMaxWidth().testTag("viewer_page_jump_input"),
                        )
                        if (safeTotalPages > 1) {
                            Text("Page ${pageJumpSlider.toInt().coerceIn(1, safeTotalPages)}")
                            Slider(
                                value = pageJumpSlider.coerceIn(1f, safeTotalPages.toFloat()),
                                onValueChange = {
                                    pageJumpSlider = it
                                    pageJumpInput = it.toInt().coerceIn(1, safeTotalPages).toString()
                                },
                                valueRange = 1f..safeTotalPages.toFloat(),
                                // Continuous slider avoids allocating a tick for every page in a long PDF.
                                steps = 0,
                                modifier = Modifier
                                    .testTag("viewer_page_jump_slider")
                                    .semantics {
                                        contentDescription = "Page selector"
                                        stateDescription = "Page ${pageJumpSlider.toInt().coerceIn(1, safeTotalPages)} of ${safeTotalPages}"
                                    },
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = requestedPage ?: pageJumpSlider.toInt().coerceIn(1, safeTotalPages)
                            if (viewer.totalPages > 0) {
                                readerScope.launch {
                                    listState.animateScrollToItem((target - 1).coerceIn(0, viewer.totalPages - 1))
                                }
                            }
                            showPageJumpDialog = false
                        },
                        enabled = isValidPage && viewer.totalPages > 0,
                        modifier = Modifier.testTag("viewer_page_jump_confirm"),
                    ) { Text("Go") }
                },
                dismissButton = {
                    TextButton(onClick = { showPageJumpDialog = false }) { Text("Cancel") }
                },
            )
        }

        if (isBreakMode) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                ) {
                    Text("Reading break", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Your document is safely paused. Take a moment, then return when you are ready.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { isBreakMode = false }, modifier = Modifier.testTag("viewer_resume_reading")) {
                        Text("Resume reading")
                    }
                }
            }
        } else {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("protected_pdf_continuous_viewer"),
        ) {
            items(
                count = viewer.totalPages.coerceAtLeast(1),
                key = { index -> "protected-page-${index + 1}" },
                contentType = { "protected-pdf-page" },
            ) { index ->
                val pageNumber = index + 1
                // Zoom/pan is page-local: interacting with one page must not transform
                // every page in the continuous document viewer.
                val pageScale = pageZooms[pageNumber] ?: 1f
                val pageOffset = pageOffsets[pageNumber] ?: Offset.Zero
                val latestPageScale by rememberUpdatedState(pageScale)
                val latestPageOffset by rememberUpdatedState(pageOffset)
                val candidateBitmap = viewer.pageBitmaps[pageNumber]
                    ?: viewer.currentBitmap?.takeIf { viewer.currentPage == pageNumber }
                val pageBitmap = candidateBitmap?.takeUnless { it.isRecycled }

                val isPageLoading = pageNumber in viewer.loadingPages
                val hasPageError = pageNumber in viewer.pageErrors
                LaunchedEffect(
                    pageNumber,
                    viewer.documentBinding?.deviceId,
                    viewer.documentBinding?.activationRef,
                    pageBitmap,
                    isPageLoading,
                    hasPageError,
                ) {
                    if (pageBitmap == null && !isPageLoading && !hasPageError) {
                        onRequestPage(pageNumber)
                    }
                }

                when {
                    pageBitmap != null && !pageBitmap.isRecycled -> {
                        val imageBitmap = remember(pageBitmap) { pageBitmap.asImageBitmap() }
                        Surface(
                            color = readerPageSurface,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(pageNumber) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (latestPageScale * zoom).coerceIn(1f, 4f)
                                        pageZooms = pageZooms + (pageNumber to newScale)
                                        pageOffsets = if (newScale > 1f) {
                                            val maxPanX = size.width * (newScale - 1f) / 2f
                                            val maxPanY = size.height * (newScale - 1f) / 2f
                                            val candidate = latestPageOffset + pan
                                            pageOffsets + (
                                                pageNumber to Offset(
                                                    candidate.x.coerceIn(-maxPanX, maxPanX),
                                                    candidate.y.coerceIn(-maxPanY, maxPanY),
                                                )
                                            )
                                        } else {
                                            pageOffsets - pageNumber
                                        }
                                    }
                                }
                                .pointerInput(pageNumber) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (latestPageScale > 1.05f) {
                                                pageZooms = pageZooms + (pageNumber to 1f)
                                                pageOffsets = pageOffsets - pageNumber
                                            } else {
                                                pageZooms = pageZooms + (pageNumber to 2f)
                                            }
                                        },
                                    )
                                }
                                .semantics {
                                    stateDescription = if (pageScale > 1.05f) "Zoomed in" else "Default zoom"
                                }
                                .testTag("protected_page_$pageNumber"),
                        ) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "Protected PDF page $pageNumber of ${viewer.totalPages}",
                                contentScale = ContentScale.FillWidth,
                                colorFilter = if (isBedtimeMode) {
                                    val contrast = bedtimeContrast
                                    val brightnessOffset = (bedtimeBrightness - 1f) * 128f
                                    val contrastOffset = 128f * (1f - contrast)
                                    ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                                        contrast * (1f - 0.10f * bedtimeWarmth), contrast * 0.18f * bedtimeWarmth, contrast * 0.05f * bedtimeWarmth, 0f, contrastOffset + brightnessOffset + 18f * bedtimeWarmth,
                                        contrast * 0.08f * bedtimeWarmth, contrast * (1f - 0.14f * bedtimeWarmth), contrast * 0.04f * bedtimeWarmth, 0f, contrastOffset + brightnessOffset + 10f * bedtimeWarmth,
                                        contrast * 0.02f * bedtimeWarmth, contrast * 0.10f * bedtimeWarmth, contrast * (1f - 0.30f * bedtimeWarmth), 0f, contrastOffset + brightnessOffset,
                                        0f, 0f, 0f, 1f, 0f,
                                    )))
                                } else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(pageBitmap.width.toFloat() / pageBitmap.height.toFloat())
                                    .graphicsLayer(
                                        scaleX = pageScale,
                                        scaleY = pageScale,
                                        translationX = pageOffset.x,
                                        translationY = pageOffset.y,
                                    )
                                    .testTag("protected_page_image"),
                            )
                        }
                    }

                    viewer.pageErrors[pageNumber] != null -> {
                        EditorialCard(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)) {
                            BannerNotice(message = viewer.pageErrors.getValue(pageNumber), isError = true)
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    if (pageNumber == viewer.currentPage) onRetryPage()
                                    else onNavigatePage(pageNumber)
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Retry this page")
                            }
                        }
                    }

                    else -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                ),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                Text(
                                    text = "Loading page $pageNumber",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "$pageNumber / ${viewer.totalPages}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                )
            }
        }
        }
    }

}

@Composable
private fun PrivacyVeilOverlay(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(R.string.viewer_privacy_veil),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
