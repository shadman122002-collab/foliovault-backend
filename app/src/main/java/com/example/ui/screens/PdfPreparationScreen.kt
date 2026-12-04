package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.PdfPreparationUiState

@Composable
fun PdfPreparationScreen(
    state: PdfPreparationUiState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val failed = state.status == "failed"
    val progressTarget = (state.progressPercent ?: 0).coerceIn(0, 100) / 100f
    val animatedProgress by animateFloatAsState(
        targetValue = if (failed) 0f else progressTarget,
        animationSpec = tween(durationMillis = folioMotionDurationMillis(320)),
        label = "pdf-preparation-progress",
    )
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.90f),
        modifier = modifier.fillMaxSize().background(
            Brush.radialGradient(
                colors = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                    listOf(Color(0xFF1B2B44), MaterialTheme.colorScheme.background, Color(0xFF070C16))
                } else {
                    listOf(Color(0xFFE5EDFF), MaterialTheme.colorScheme.background, Color(0xFFFAFBFF))
                },
                radius = 980f,
            ),
        ),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            ) {
                FolioVaultBrandMark()
                Spacer(Modifier.height(28.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                    shape = MaterialTheme.shapes.extraLarge,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f),
                            ),
                        ),
                    ),
                    shadowElevation = 12.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                    ) {
                        SecurityStatusPill(
                            label = "PRIVATE DOCUMENT",
                            tone = PillTone.COBALT,
                            icon = Icons.Outlined.Lock,
                        )
                        Text(
                            text = state.documentTitle,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                        Text(
                            text = when {
                                failed -> "Preparation needs another attempt"
                                state.status == "finalizing" -> "Opening your protected reader"
                                state.status == "retrying" -> "Reconnecting to secure service"
                                else -> "Preparing your protected PDF"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (failed) {
                                state.errorMessage ?: "The document was not fully prepared."
                            } else if (state.status == "finalizing") {
                                "All pages are ready. Loading the first page before opening the reader."
                            } else if (state.status == "retrying") {
                                state.errorMessage ?: "A temporary connection issue occurred. Retrying automatically."
                            } else {
                                "Every page is being watermarked and checked before the reader opens."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (failed) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "No partially prepared document was opened.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        } else if (state.progressPercent != null && state.pageCount > 0) {
                            LinearProgressIndicator(
                                progress = animatedProgress,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        contentDescription = "Full document preparation progress"
                                        progressBarRangeInfo = ProgressBarRangeInfo(
                                            state.progressPercent.coerceIn(0, 100) / 100f,
                                            0f..1f,
                                        )
                                    }
                                    .testTag("pdf_preparation_progress"),
                            )
                            Text(
                                "${state.progressPercent.coerceIn(0, 100)}% • ${state.pagesReady} of ${state.pageCount} pages ready",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp))
                            Text(
                                "Connecting to the secure preparation service…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!failed) {
                            Text(
                                "Temporary page-rendering failures retry automatically. If preparation stops, Retry resumes from the first unfinished page.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (failed) {
                            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pdf_preparation_retry")) {
                                Text("Retry preparation")
                            }
                            TextButton(onClick = onCancel, modifier = Modifier.testTag("pdf_preparation_cancel")) {
                                Text("Back to library")
                            }
                        } else {
                            TextButton(onClick = onCancel, modifier = Modifier.testTag("pdf_preparation_cancel")) {
                                Text("Cancel")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "The reader will open only after the complete document is ready.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
