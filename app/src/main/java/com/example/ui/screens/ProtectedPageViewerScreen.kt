package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AlabasterCanvas
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.PaperWhite
import com.example.ui.viewmodel.ViewerState

@Composable
fun ProtectedPageViewerScreen(
    documentTitle: String,
    activationRef: String,
    viewer: ViewerState,
    onNavigatePage: (Int) -> Unit,
    onRetryPage: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }

    var scale by remember(viewer.currentPage) { mutableFloatStateOf(1f) }
    var offset by remember(viewer.currentPage) { mutableStateOf(Offset.Zero) }
    var pageJumpInput by remember(viewer.currentPage) { mutableStateOf(viewer.currentPage.toString()) }

    if (viewer.isPrivacyVeilActive) {
        PrivacyVeilOverlay(modifier = modifier.testTag("viewer_privacy_veil"))
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AlabasterCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal Protected Viewer Top Bar: NO Share, NO Print, NO Export, NO FLAG_SECURE toggle
        Surface(
            color = PaperWhite,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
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
                            text = "FLAG_SECURE • Watermarked • $activationRef",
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
                HorizontalDivider(color = HairlineBorder)
            }
        }

        // Main Protected Page Viewport (Memory-only Bitmap)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            when {
                viewer.isLoadingPage -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Rendering watermarked page ${viewer.currentPage}...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                viewer.pageError != null -> {
                    EditorialCard(modifier = Modifier.padding(12.dp)) {
                        BannerNotice(message = viewer.pageError, isError = true)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRetryPage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("viewer_retry_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Retry Page Fetch")
                        }
                    }
                }

                viewer.currentBitmap != null && !viewer.currentBitmap.isRecycled -> {
                    val imageBitmap = remember(viewer.currentBitmap) {
                        viewer.currentBitmap.asImageBitmap()
                    }
                    Surface(
                        color = PaperWhite,
                        shape = MaterialTheme.shapes.medium,
                        border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(viewer.currentPage) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                                    scale = newScale
                                    offset = if (newScale > 1f) {
                                        offset + pan
                                    } else {
                                        Offset.Zero
                                    }
                                }
                            }
                            .pointerInput(viewer.currentPage) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.05f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2f
                                        }
                                    },
                                )
                            },
                    ) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Protected page ${viewer.currentPage} of ${viewer.totalPages}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                )
                                .testTag("protected_page_image"),
                        )
                    }
                }
            }
        }

        // Bottom Page Controls
        Surface(
            color = PaperWhite,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                HorizontalDivider(color = HairlineBorder)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onNavigatePage(viewer.currentPage - 1) },
                        enabled = !viewer.isLoadingPage && viewer.currentPage > 1,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("viewer_prev_page_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                        Text("Prev")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${viewer.currentPage} / ${viewer.totalPages}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.testTag("viewer_page_counter"),
                        )
                        if (scale > 1.05f) {
                            Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    Icons.Outlined.CenterFocusWeak,
                                    contentDescription = "Reset zoom",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onNavigatePage(viewer.currentPage + 1) },
                        enabled = !viewer.isLoadingPage && viewer.currentPage < viewer.totalPages,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("viewer_next_page_button"),
                    ) {
                        Text("Next")
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    OutlinedTextField(
                        value = pageJumpInput,
                        onValueChange = { value ->
                            if (value.length <= viewer.totalPages.toString().length && value.all(Char::isDigit)) {
                                pageJumpInput = value
                            }
                        },
                        label = { Text("Go to page") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .width(120.dp)
                            .testTag("viewer_page_jump_input"),
                    )
                    TextButton(
                        onClick = {
                            val target = pageJumpInput.toIntOrNull()
                            if (target != null && target in 1..viewer.totalPages && !viewer.isLoadingPage) {
                                onNavigatePage(target)
                            }
                        },
                        enabled = !viewer.isLoadingPage &&
                            (pageJumpInput.toIntOrNull()?.let { it in 1..viewer.totalPages } == true),
                        modifier = Modifier.testTag("viewer_page_jump_button"),
                    ) {
                        Text("Go")
                    }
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
            .background(ObsidianInk),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = PaperWhite,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(R.string.viewer_privacy_veil),
                style = MaterialTheme.typography.titleLarge,
                color = PaperWhite,
            )
        }
    }
}
