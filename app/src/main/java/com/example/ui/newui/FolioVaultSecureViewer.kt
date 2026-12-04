package com.example.ui.newui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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

@Composable
fun FolioVaultSecureViewer(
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

    if (viewer.isPrivacyVeilActive) {
        PrivacyVeil(modifier = modifier.testTag("viewer_privacy_veil"))
        return
    }

    FolioVaultAtmosphere(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                fill = Color(0xF2FFFFFF),
                elevation = 5.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 8.dp),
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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    viewer.isLoadingPage -> {
                        FolioVaultGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            fill = Color(0xF5FFFFFF),
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = FolioVaultPalette.CoreBlue)
                                Text(
                                    "Preparing protected page " + viewer.currentPage.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FolioVaultPalette.InkSecondary,
                                )
                            }
                        }
                    }

                    viewer.pageError != null -> {
                        FolioVaultGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            fill = Color(0xF5FFFFFF),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.Danger, modifier = Modifier.size(26.dp))
                                Text("This page could not be prepared", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(viewer.pageError, style = MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                                Button(
                                    onClick = onRetryPage,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("viewer_retry_button"),
                                    shape = FolioVaultShape.control,
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("Retry page")
                                }
                            }
                        }
                    }

                    viewer.currentBitmap != null && !viewer.currentBitmap.isRecycled -> {
                        val imageBitmap = remember(viewer.currentBitmap) { viewer.currentBitmap.asImageBitmap() }
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = 7.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(viewer.currentPage) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                                        scale = newScale
                                        offset = if (newScale > 1f) offset + pan else Offset.Zero
                                    }
                                },
                        ) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "Protected page " + viewer.currentPage.toString() + " of " + viewer.totalPages.toString(),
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

                    else -> {
                        Surface(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Text(
                                "The protected page is not available yet.",
                                modifier = Modifier.padding(22.dp),
                                color = FolioVaultPalette.InkSecondary,
                            )
                        }
                    }
                }
            }

            FolioVaultGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                fill = Color(0xF2FFFFFF),
                elevation = 5.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("PAGE " + viewer.currentPage.toString() + " OF " + viewer.totalPages.toString(), style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted, fontWeight = FontWeight.Bold)
                        if (scale > 1f) {
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier.testTag("viewer_reset_zoom_button"),
                            ) {
                                Text("Fit page")
                            }
                        } else {
                            Text("Pinch to zoom", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { onNavigatePage(viewer.currentPage - 1) },
                            enabled = !viewer.isLoadingPage && viewer.currentPage > 1,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("viewer_prev_page_button"),
                            shape = FolioVaultShape.control,
                        ) {
                            Text("Previous")
                        }
                        Button(
                            onClick = { onNavigatePage(viewer.currentPage + 1) },
                            enabled = !viewer.isLoadingPage && viewer.currentPage < viewer.totalPages,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("viewer_next_page_button"),
                            shape = FolioVaultShape.control,
                        ) {
                            Text("Next page")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = FolioVaultPalette.Success, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Watermarked · device-bound · no export controls", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                    }
                }
            }
        }
    }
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
