package com.example.ui.screens

import android.animation.ValueAnimator
import android.graphics.BitmapFactory
import android.net.Uri
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.Build

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.example.R

/** Honors the system animator scale so motion can be disabled for accessibility. */
fun folioMotionDurationMillis(defaultMillis: Int): Int =
    if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) 0 else defaultMillis

@Composable
fun FolioVaultBrandMark(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp,
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.9f,
        animationSpec = tween(durationMillis = folioMotionDurationMillis(260), easing = FastOutSlowInEasing),
        label = "brand-mark-scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0.72f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "brand-mark-alpha",
    )
    val shape = RoundedCornerShape((size.value * 0.28f).dp)
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .shadow(4.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_foliovault_mark),
            contentDescription = "FolioVault",
            modifier = Modifier.size(size * 0.84f),
        )
    }
}

/** Release a persisted picker grant when a local profile photo is replaced or removed. */
fun releaseFolioProfilePhotoPermission(context: Context, rawUri: String?) {
    if (rawUri.isNullOrBlank()) return
    runCatching {
        context.contentResolver.releasePersistableUriPermission(
            Uri.parse(rawUri),
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }
}

/**
 * Photo-capable local profile avatar. Images are decoded off the main thread,
 * sampled to a small display-sized bitmap, and fall back to the initials avatar
 * if the stored URI is no longer readable.
 */
@Composable
fun FolioProfileAvatar(
    displayName: String,
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    paletteIndex: Int = 0,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val image by produceState<ImageBitmap?>(initialValue = null, photoUri, size, context) {
        value = null
        value = photoUri?.let { raw ->
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(raw)
                    val targetPx = (size.value * context.resources.displayMetrics.density).toInt().coerceAtLeast(48)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= targetPx &&
                        bounds.outHeight / (sample * 2) >= targetPx
                    ) sample *= 2
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    val bitmap = context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    } ?: return@runCatching null
                    bitmap.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    if (image == null) {
        FolioInitialsAvatar(
            displayName = displayName,
            modifier = modifier,
            size = size,
            paletteIndex = paletteIndex,
        )
    } else {
        Image(
            bitmap = image!!,
            contentDescription = "$displayName profile photo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .shadow(5.dp, CircleShape)
                .clip(CircleShape)
                .semantics { this.contentDescription = "$displayName profile photo" },
        )
    }
}

/** A theme-aware monogram avatar for Owner and Recipient identity surfaces. */
@Composable
fun FolioInitialsAvatar(
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    paletteIndex: Int = 0,
) {
    val avatarGradient = when (paletteIndex.coerceIn(0, 3)) {
        1 -> listOf(Color(0xFF075E4E), Color(0xFF16856B))
        2 -> listOf(Color(0xFF4B347C), Color(0xFF7051B2))
        3 -> listOf(Color(0xFF874B0C), Color(0xFFB86A16))
        else -> listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
    }
    val initials = remember(displayName) {
        displayName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "FV" }
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    avatarGradient,
                ),
            )
            .semantics { contentDescription = "$displayName profile avatar" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun FolioVaultWordmark(
    contextLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        FolioVaultBrandMark()
        Spacer(Modifier.width(11.dp))
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "FolioVault",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = contextLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}



/** Shared, horizontally scrollable pill navigation for Owner and Recipient workspaces. */
@Composable
fun FolioWorkspaceTabs(
    labels: List<String>,
    tabIds: List<String>,
    selectedIndex: Int,
    navigationTag: String,
    tabTagPrefix: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag(navigationTag),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val tabShape = RoundedCornerShape(18.dp)
            val selectedContainerColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                animationSpec = tween(
                    durationMillis = folioMotionDurationMillis(180),
                    easing = FastOutSlowInEasing,
                ),
                label = "workspace-tab-container",
            )
            val selectedTextColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(
                    durationMillis = folioMotionDurationMillis(180),
                    easing = FastOutSlowInEasing,
                ),
                label = "workspace-tab-text",
            )
            val selectedBorderColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    else MaterialTheme.colorScheme.outlineVariant,
                animationSpec = tween(
                    durationMillis = folioMotionDurationMillis(180),
                    easing = FastOutSlowInEasing,
                ),
                label = "workspace-tab-border",
            )
            val selectedElevation by animateDpAsState(
                targetValue = if (selected) 1.dp else 0.dp,
                animationSpec = tween(
                    durationMillis = folioMotionDurationMillis(180),
                    easing = FastOutSlowInEasing,
                ),
                label = "workspace-tab-elevation",
            )
            Surface(
                modifier = Modifier
                    .clip(tabShape)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .semantics { this.selected = selected }
                    .testTag("${tabTagPrefix}_tab_${tabIds.getOrElse(index) { index.toString() }}"),
                shape = tabShape,
                color = selectedContainerColor,
                border = BorderStroke(1.dp, selectedBorderColor),
                tonalElevation = selectedElevation,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = selectedTextColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

/** A shared editorial hero for the Owner and Recipient workspaces. */
@Composable
fun PremiumWorkspaceHero(
    kicker: String,
    title: String,
    subtitle: String,
    statusLabel: String,
    statusTone: PillTone,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val compact = maxWidth < 380.dp
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            tonalElevation = 2.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                                MaterialTheme.colorScheme.surface,
                            ),
                        ),
                    )
                    .padding(if (compact) 16.dp else 22.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
                ) {
                    FolioVaultBrandMark(size = if (compact) 40.dp else 48.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "FolioVault",
                            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = kicker,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = title,
                    style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = subtitle,
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SecurityStatusPill(label = statusLabel, tone = statusTone)
            }
        }
    }
}


/** Accessible avatar palette selector shared by Owner and Recipient profiles. */
@Composable
fun FolioAvatarPaletteSelector(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val labels = listOf("Cobalt", "Emerald", "Violet", "Amber")
    // Fixed dark swatches keep the white selected mark legible in both themes.
    val swatches = listOf(
        Color(0xFF315BE8),
        Color(0xFF087F5B),
        Color(0xFF5B3B99),
        Color(0xFF9A5200),
    )
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { index, label ->
            val selected = selectedIndex == index
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.RadioButton) { onSelect(index) }
                        .semantics {
                            this.selected = selected
                            contentDescription = "$label avatar color"
                        }
                        .testTag("${testTagPrefix}_$index"),
                    shape = CircleShape,
                    color = swatches[index],
                    border = BorderStroke(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    tonalElevation = if (selected) 2.dp else 0.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Text(
                                "✓",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
