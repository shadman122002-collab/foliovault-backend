package com.example.ui.experience.shared

import com.example.ui.experience.design.FolioExperienceElevation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceCorners
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG3ContentSurface

enum class FolioExperienceMessageKind {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
}

/** Shared heading primitive; callers supply actual destination title and state. */
@Composable
fun FolioExperienceSectionHeading(
    title: String,
    supportingText: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = FolioExperienceColors.InkPrimary,
                modifier = Modifier.semantics { heading() },
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.size(FolioExperienceSpace.Sm))
            trailing()
        }
    }
}

@Composable
fun FolioExperienceLoadingPanel(
    title: String,
    detail: String? = null,
    modifier: Modifier = Modifier,
) {
    FolioG3ContentSurface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = FolioExperienceColors.BlueCore,
                strokeWidth = 2.5.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                if (!detail.isNullOrBlank()) {
                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = FolioExperienceColors.InkSecondary)
                }
            }
        }
    }
}

@Composable
fun FolioExperienceEmptyPanel(
    title: String,
    detail: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    FolioG3ContentSurface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = FolioExperienceColors.BlueCoreDeep,
                modifier = Modifier.size(26.dp),
            )
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = FolioExperienceColors.InkSecondary)
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(Modifier.height(FolioExperienceSpace.Xs))
                Button(
                    onClick = onAction,
                    enabled = actionEnabled,
                    modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun FolioExperienceErrorPanel(
    title: String,
    detail: String,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    FolioG3ContentSurface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = FolioExperienceColors.Danger,
                modifier = Modifier.size(26.dp),
            )
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = FolioExperienceColors.InkSecondary)
            if (!retryLabel.isNullOrBlank() && onRetry != null) {
                Spacer(Modifier.height(FolioExperienceSpace.Xs))
                OutlinedButton(onClick = onRetry, modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget)) {
                    Text(retryLabel)
                }
            }
        }
    }
}

/** Important asynchronous outcomes are announced, and are never indicated by color alone. */
@Composable
fun FolioExperienceMessage(
    message: String,
    kind: FolioExperienceMessageKind = FolioExperienceMessageKind.INFO,
    modifier: Modifier = Modifier,
) {
    if (message.isBlank()) return
    val foreground = when (kind) {
        FolioExperienceMessageKind.INFO -> FolioExperienceColors.BlueCoreDeep
        FolioExperienceMessageKind.SUCCESS -> FolioExperienceColors.Success
        FolioExperienceMessageKind.WARNING -> FolioExperienceColors.Warning
        FolioExperienceMessageKind.ERROR -> FolioExperienceColors.Danger
    }
    val background = when (kind) {
        FolioExperienceMessageKind.INFO -> FolioExperienceColors.SurfaceIce
        FolioExperienceMessageKind.SUCCESS -> FolioExperienceColors.SuccessContainer
        FolioExperienceMessageKind.WARNING -> FolioExperienceColors.WarningContainer
        FolioExperienceMessageKind.ERROR -> FolioExperienceColors.DangerContainer
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(FolioExperienceCorners.Control),
        color = background,
        contentColor = foreground,
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun FolioExperienceConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    destructive: Boolean = false,
    dismissLabel: String = "Cancel",
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = { if (!busy) onDismiss() },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
            containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.96f),
            titleContentColor = FolioExperienceColors.InkPrimary,
            textContentColor = FolioExperienceColors.InkSecondary,
            tonalElevation = FolioExperienceElevation.Transient,
        title = { Text(title) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !busy,
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                colors = if (destructive) {
                    androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = FolioExperienceColors.Danger,
                        contentColor = FolioExperienceColors.SurfacePorcelain,
                    )
                } else {
                    androidx.compose.material3.ButtonDefaults.buttonColors()
                },
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = FolioExperienceColors.SurfacePorcelain,
                    )
                } else {
                    Text(confirmLabel)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
            ) {
                Text(dismissLabel)
            }
        },
    )
}

@Composable
fun FolioExperienceContentGroup(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
    ) {
        FolioExperienceSectionHeading(title, supportingText)
        content()
    }
}
