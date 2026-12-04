package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class PillTone { COBALT, EMERALD, AMBER, CRIMSON }

@Composable
fun SecurityStatusPill(
    label: String,
    tone: PillTone,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (tone) {
        PillTone.COBALT -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        PillTone.EMERALD -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        PillTone.AMBER -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        PillTone.CRIMSON -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.14f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    fillHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cardPadding = when {
            maxWidth < 380.dp -> 16.dp
            maxWidth < 600.dp -> 20.dp
            else -> 24.dp
        }
        val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val liquidGlintAlpha = if (isDarkSurface) 0.18f else 0.30f
        Surface(
            color = containerColor ?: MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        borderColor ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    ),
                ),
            ),
            tonalElevation = 0.dp,
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box {
                Box(
                    modifier = Modifier.matchParentSize().background(
                        Brush.linearGradient(
                            colors = if (isDarkSurface) {
                                listOf(
                                    Color(0xD90D1728),
                                    Color(0x66384F70),
                                    Color(0x55202D42),
                                    Color(0xE60B1422),
                                )
                            } else {
                                listOf(
                                    Color(0xF7FFFFFF),
                                    Color(0x66DDEBFF),
                                    Color(0x66E8EEF8),
                                    Color(0xEAFBFCFF),
                                )
                            },
                        ),
                    ),
                )
                Column(
                    modifier = (if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                        .animateContentSize(tween(durationMillis = folioMotionDurationMillis(220)))
                        .padding(cardPadding),
                    content = content,
                )
                // Static specular droplets and a soft refractive sweep create a liquid-glass
                // finish without a continuously running animation or expensive blur.
                Box(
                    modifier = Modifier.matchParentSize().drawBehind {
                        val radius = size.minDimension.coerceAtLeast(1f)
                        val glint = Color.White.copy(alpha = liquidGlintAlpha)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glint, Color.Transparent),
                                center = Offset(size.width * 0.91f, size.height * 0.16f),
                                radius = radius * 0.10f,
                            ),
                            radius = radius * 0.10f,
                            center = Offset(size.width * 0.91f, size.height * 0.16f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glint.copy(alpha = glint.alpha * 0.7f), Color.Transparent),
                                center = Offset(size.width * 0.84f, size.height * 0.31f),
                                radius = radius * 0.055f,
                            ),
                            radius = radius * 0.055f,
                            center = Offset(size.width * 0.84f, size.height * 0.31f),
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                listOf(Color.Transparent, glint.copy(alpha = 0.55f), Color.Transparent),
                                start = Offset(size.width * 0.58f, 0f),
                                end = Offset(size.width, size.height * 0.22f),
                            ),
                            start = Offset(size.width * 0.58f, 0f),
                            end = Offset(size.width, size.height * 0.22f),
                            strokeWidth = 1.dp.toPx(),
                        )
                    },
                )
                Box(
                    modifier = Modifier.fillMaxWidth().background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.13f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                Color.Transparent,
                            ),
                        ),
                    ).size(height = 1.dp, width = 1.dp),
                )
            }
        }
    }
}

/**
 * Selective liquid-glass surface for focused interactions (such as the Vault keypad).
 * It uses layered optical highlights and a restrained droplet sheen; content remains
 * backed by a dark, readable material rather than transparent blur.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    baseColor: Color = Color(0xE9162638),
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.large,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        color = baseColor,
        shape = shape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        tonalElevation = 4.dp,
        shadowElevation = 18.dp,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.13f),
                            baseColor.copy(alpha = 0.96f),
                            Color(0xFF6EA6D8).copy(alpha = 0.10f),
                        ),
                    ),
                )
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                        radius = 260f,
                    ),
                )
                .drawBehind {
                    // Small oval speculars suggest water droplets without obscuring labels.
                    val dropletBrush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color(0xFFB7DFFF).copy(alpha = 0.07f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.16f),
                        radius = 44f,
                    )
                    drawOval(
                        brush = dropletBrush,
                        topLeft = Offset(size.width * 0.68f, size.height * 0.08f),
                        size = Size(34f, 48f),
                    )
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.13f), Color.Transparent),
                            center = Offset(size.width * 0.22f, size.height * 0.78f),
                            radius = 30f,
                        ),
                        topLeft = Offset(size.width * 0.14f, size.height * 0.72f),
                        size = Size(22f, 30f),
                    )
                },
            content = content,
        )
    }
}

@Composable
fun OfflineConnectionBanner(isInternetAvailable: Boolean) {
    if (!isInternetAvailable) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().testTag("offline_connection_banner"),
        ) {
            Text(
                "No internet connection. Some actions are unavailable; unsent changes have not been saved.",
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
fun BannerNotice(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val fg = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
    val border = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    Surface(
        color = bg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.Info,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = fg,
            )
        }
    }
}

@Composable
fun HonestSecurityDisclosureCard(modifier: Modifier = Modifier) {
    EditorialCard(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Best-Effort Protection Notice",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.size(8.dp))
        Text(
            text = "PDFs remain encrypted on the server and are streamed only as watermarked page images to this bound device under FLAG_SECURE. This deters casual sharing and ordinary screenshots, but cannot prevent external cameras or extraction on a rooted or modified OS.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
