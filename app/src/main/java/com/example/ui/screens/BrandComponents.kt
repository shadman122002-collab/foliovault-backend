package com.example.ui.screens

import android.animation.ValueAnimator
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import android.graphics.BitmapFactory
import android.os.Build

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.Dp
import com.example.R

/** Honors the system animator scale so motion can be disabled for accessibility. */
fun folioMotionDurationMillis(defaultMillis: Int): Int =
    if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) 0 else defaultMillis

@Composable
fun FolioVaultBrandMark(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    contentDescription: String = "FolioVault",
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
        animationSpec = tween(
            durationMillis = folioMotionDurationMillis(260),
            easing = FastOutSlowInEasing,
        ),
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
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.84f),
        )
    }
}

/**
 * Shared Owner avatar used by the profile, workspace header and navigation.
 * The locally stored, size-bounded photo is shown when available; otherwise
 * the premium royal medallion remains the consistent default.
 */
@Composable
fun FolioOwnerAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    avatarPath: String? = null,
) {
    val context = LocalContext.current
    val resolvedPath = avatarPath ?: remember {
        context.getSharedPreferences("foliovault_profile", 0).getString("owner_avatar_path", null)
    }
    var photo by remember(resolvedPath) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(resolvedPath) {
        photo = withContext(Dispatchers.IO) {
            resolvedPath?.let { path -> runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
        }
    }
    if (photo != null) {
        Image(
            bitmap = photo!!,
            contentDescription = "Shadman Sakib Sujat profile photo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    1.5.dp,
                    Brush.sweepGradient(
                        listOf(
                            Color.White.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.66f),
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f),
                            Color.White.copy(alpha = 0.92f),
                        ),
                    ),
                    CircleShape,
                ),
        )
    } else {
        FolioRoyalOwnerAvatar(modifier = modifier, size = size)
    }
}

/**
 * Premium default Owner avatar: a restrained graphite medallion with a warm
 * metallic crest. It remains legible in both theme modes and is replaced by
 * the Owner's chosen local photo when one is available.
 */
@Composable
fun FolioRoyalOwnerAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(7.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF39465C), Color(0xFF172033), Color(0xFF090E18)),
                ),
            )
            .border(1.dp, Color(0xFFD9B56D).copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(size * 0.075f)
                .border(1.dp, Color(0xFFF4D58A).copy(alpha = 0.28f), CircleShape),
        )
        Icon(
            imageVector = Icons.Outlined.WorkspacePremium,
            contentDescription = "FolioVault Owner profile",
            tint = Color(0xFFF4D58A),
            modifier = Modifier.size(size * 0.56f),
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
            .border(
                1.dp,
                Brush.sweepGradient(
                    listOf(
                        Color.White.copy(alpha = 0.76f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.58f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.76f),
                    ),
                ),
                CircleShape,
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
@OptIn(ExperimentalFoundationApi::class)
fun FolioWorkspaceTabs(
    labels: List<String>,
    tabIds: List<String>,
    selectedIndex: Int,
    navigationTag: String,
    tabTagPrefix: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag(navigationTag),
    ) {
        val compact = maxWidth < 600.dp
        val tabSpacing = if (compact) 6.dp else 10.dp
        val tabScope = rememberCoroutineScope()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(tabSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        labels.forEachIndexed { index, label ->
            val bringIntoView = remember(index) { BringIntoViewRequester() }
            val interactionSource = remember(index) { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val shineAlpha by animateFloatAsState(
                targetValue = when {
                    pressed -> 0.34f
                    index == selectedIndex -> 0.12f
                    else -> 0f
                },
                animationSpec = tween(durationMillis = folioMotionDurationMillis(if (pressed) 90 else 260)),
                label = "workspace-tab-liquid-shine",
            )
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
            val selectedScale by animateFloatAsState(
                targetValue = if (selected) 1f else 0.985f,
                animationSpec = tween(
                    durationMillis = folioMotionDurationMillis(220),
                    easing = FastOutSlowInEasing,
                ),
                label = "workspace-tab-scale",
            )
            Surface(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = selectedScale
                        scaleY = selectedScale
                    }
                    .clip(tabShape)
                    .heightIn(min = 48.dp)
                    .bringIntoViewRequester(bringIntoView)
                    .drawBehind {
                        if (shineAlpha > 0f) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = shineAlpha),
                                        Color.Transparent,
                                    ),
                                    start = Offset(size.width * 0.18f, 0f),
                                    end = Offset(size.width * 0.82f, size.height),
                                ),
                            )
                        }
                    }
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        interactionSource = interactionSource,
                        indication = null,
                    ) {
                        onSelect(index)
                        tabScope.launch { bringIntoView.bringIntoView() }
                    }
                    .testTag("${tabTagPrefix}_tab_${tabIds.getOrElse(index) { index.toString() }}"),
                shape = tabShape,
                color = selectedContainerColor.copy(alpha = if (selected) 0.88f else 0.58f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            selectedBorderColor.copy(alpha = if (selected) 0.92f else 0.72f),
                            MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 0.18f else 0.06f),
                            MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.38f else 0.10f),
                        ),
                    ),
                ),
                tonalElevation = 0.dp,
                shadowElevation = if (selected) 5.dp else 0.dp,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = selectedTextColor,
                    modifier = Modifier
                        .then(
                            if (selected) {
                                Modifier.background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.20f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            Color.Transparent,
                                        ),
                                    ),
                                    tabShape,
                                )
                            } else Modifier
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    maxLines = 1,
                )
            }
        }
        }
    }
}

/**
 * Restrained liquid-glass panel for high-level workspace surfaces.
 * Layered translucent material and soft specular edges add depth without
 * sacrificing text contrast or creating continuous animation work.
 */
@Composable
fun FolioGlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.extraLarge
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val panelPadding = when {
        screenWidthDp < 360 -> 16.dp
        screenWidthDp < 600 -> 18.dp
        else -> 24.dp
    }
    val isDarkGlass = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassHighlight = Color.White.copy(alpha = if (isDarkGlass) 0.13f else 0.26f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkGlass) 0.64f else 0.76f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.46f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                ),
            ),
        ),
        tonalElevation = 0.dp,
        shadowElevation = 3.dp,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (isDarkGlass) {
                                listOf(
                                    Color(0xB8101B2C),
                                    Color(0x66324A68),
                                    Color(0x44202B3F),
                                    Color(0xCC0D1523),
                                )
                            } else {
                                listOf(
                                    Color(0xEFFFFFFF),
                                    Color(0x55DDEBFF),
                                    Color(0x66E8EEF8),
                                    Color(0xDDFBFCFF),
                                )
                            },
                        ),
                    ),
            )
            Box(
                modifier = Modifier.matchParentSize().drawBehind {
                    val highlight = glassHighlight
                    val radius = size.minDimension.coerceAtLeast(1f) * 0.12f
                    listOf(
                        Offset(size.width * 0.90f, size.height * 0.12f) to radius,
                        Offset(size.width * 0.82f, size.height * 0.28f) to radius * 0.52f,
                        Offset(size.width * 0.16f, size.height * 0.84f) to radius * 0.30f,
                    ).forEach { (center, dropRadius) ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDarkGlass) 0.16f else 0.24f),
                                    highlight.copy(alpha = 0.62f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = dropRadius,
                            ),
                            radius = dropRadius,
                            center = center,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = if (isDarkGlass) 0.18f else 0.30f),
                            radius = dropRadius * 0.82f,
                            center = center,
                            style = Stroke(width = 0.7.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = if (isDarkGlass) 0.30f else 0.42f),
                            radius = dropRadius * 0.12f,
                            center = Offset(center.x - dropRadius * 0.28f, center.y - dropRadius * 0.30f),
                        )
                    }
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, highlight, Color.Transparent)),
                        Offset(size.width * 0.56f, 1.dp.toPx()),
                        Offset(size.width * 0.96f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(tween(durationMillis = folioMotionDurationMillis(220)))
                    .padding(panelPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 1.dp, max = 1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            FolioWaterDropHighlights(modifier = Modifier.matchParentSize())
        }
    }
}

/**
 * Static, low-cost liquid highlights for selected glass surfaces.
 * The highlights are drawn once per frame by Compose Canvas; no blur loops,
 * timers, or continuously running animations are introduced.
 */
@Composable
fun FolioWaterDropHighlights(modifier: Modifier = Modifier) {
    val isMidnight = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val liquidAccent = if (isMidnight) Color(0xFFE8B66F) else Color(0xFF8AAFE8)
    Canvas(modifier = modifier) {
        val shortest = size.minDimension
        if (shortest < 1f) return@Canvas
        val drops = listOf(
            Triple(Offset(size.width * 0.91f, size.height * 0.17f), shortest * 0.018f, 0.72f),
            Triple(Offset(size.width * 0.84f, size.height * 0.31f), shortest * 0.010f, 0.48f),
            Triple(Offset(size.width * 0.95f, size.height * 0.43f), shortest * 0.008f, 0.38f),
        )
        if (isMidnight) {
            val haloCenter = Offset(size.width * 0.88f, size.height * 0.20f)
            val haloRadius = shortest * 0.22f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x66E9B76F), Color(0x18D49A4D), Color.Transparent),
                    haloCenter,
                    haloRadius,
                ),
                center = haloCenter,
                radius = haloRadius,
            )
            drawCircle(
                color = Color(0x66F6D29B),
                center = haloCenter,
                radius = haloRadius * 0.62f,
                style = Stroke(width = (shortest * 0.0028f).coerceAtLeast(0.8f)),
            )
        }
        // A pair of restrained liquid ribbons adds a refractive, water-like
        // contour without a continuously running blur or particle animation.
        val upperRibbon = Path().apply {
            moveTo(size.width * 0.62f, size.height * 0.02f)
            cubicTo(
                size.width * 0.78f, size.height * 0.20f,
                size.width * 0.70f, size.height * 0.34f,
                size.width * 0.98f, size.height * 0.48f,
            )
        }
        drawPath(
            path = upperRibbon,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.02f),
                    Color.White.copy(alpha = 0.26f),
                    liquidAccent.copy(alpha = 0.12f),
                    Color.Transparent,
                ),
            ),
            style = Stroke(width = (shortest * 0.012f).coerceAtLeast(1.2f)),
        )
        val lowerRibbon = Path().apply {
            moveTo(size.width * 0.48f, size.height * 1.02f)
            cubicTo(
                size.width * 0.68f, size.height * 0.82f,
                size.width * 0.80f, size.height * 0.92f,
                size.width * 1.02f, size.height * 0.72f,
            )
        }
        drawPath(
            path = lowerRibbon,
            color = (if (isMidnight) liquidAccent else Color.White).copy(alpha = if (isMidnight) 0.16f else 0.10f),
            style = Stroke(width = (shortest * 0.006f).coerceAtLeast(0.8f)),
        )
        drops.forEach { (center, radius, strength) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = strength * 0.88f),
                        liquidAccent.copy(alpha = strength * if (isMidnight) 0.26f else 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.34f),
                    radius = radius * 2.2f,
                ),
                center = center,
                radius = radius,
            )
            drawCircle(
                color = Color.White.copy(alpha = strength * 0.42f),
                center = center,
                radius = radius,
                style = Stroke(width = (radius * 0.12f).coerceAtLeast(0.6f)),
            )
            drawCircle(
                color = Color.White.copy(alpha = strength * 0.78f),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.34f),
                radius = radius * 0.18f,
            )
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
        val compact = maxWidth < 600.dp
        val horizontalInset = if (compact) 18.dp else 26.dp
        val heroSheen = remember { Animatable(-0.35f) }
        LaunchedEffect(Unit) {
            heroSheen.animateTo(
                targetValue = 1.25f,
                animationSpec = tween(
                    durationMillis = folioMotionDurationMillis(1500),
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (compact) 24.dp else 30.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if ((MaterialTheme.colorScheme.background.luminance() < 0.5f)) 0.64f else 0.78f),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    ),
                ),
            ),
            tonalElevation = 0.dp,
            shadowElevation = 5.dp,
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = if ((MaterialTheme.colorScheme.background.luminance() < 0.5f)) {
                                    listOf(
                                        Color(0xCC101B2C),
                                        Color(0x553B5270),
                                        Color(0x55202C40),
                                        Color(0xCC0C1421),
                                    )
                                } else {
                                    listOf(
                                        Color(0xF4FFFFFF),
                                        Color(0x66E3EEFF),
                                        Color(0x66E8EDF6),
                                        Color(0xE8F9FAFE),
                                    )
                                },
                            ),
                        ),
                )
                val darkHero = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Box(
                    modifier = Modifier.matchParentSize().drawBehind {
                        if (heroSheen.value in -0.25f..1.15f) {
                            val sheenX = size.width * heroSheen.value
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (darkHero) 0.055f else 0.12f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(sheenX, 0f),
                                    end = Offset(sheenX + size.width * 0.24f, size.height),
                                ),
                            )
                        }
                        val wave = Path().apply {
                            moveTo(size.width * 0.38f, size.height * 0.94f)
                            cubicTo(
                                size.width * 0.54f, size.height * 0.66f,
                                size.width * 0.65f, size.height * 1.18f,
                                size.width * 0.88f, size.height * 0.62f,
                            )
                            cubicTo(
                                size.width * 0.98f, size.height * 0.34f,
                                size.width * 1.04f, size.height * 0.38f,
                                size.width * 1.08f, size.height * 0.48f,
                            )
                            lineTo(size.width * 1.08f, size.height * 1.08f)
                            lineTo(size.width * 0.30f, size.height * 1.08f)
                            close()
                        }
                        val liquidTint = if (darkHero) Color(0xFFE9BC78) else Color(0xFF8FB9F3)
                        drawPath(
                            path = wave,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    liquidTint.copy(alpha = if (darkHero) 0.14f else 0.18f),
                                    Color.White.copy(alpha = if (darkHero) 0.035f else 0.30f),
                                    Color.Transparent,
                                ),
                                start = Offset(size.width * 0.45f, size.height * 0.42f),
                                end = Offset(size.width, size.height),
                            ),
                        )
                        drawPath(
                            path = wave,
                            color = Color.White.copy(alpha = if (darkHero) 0.16f else 0.48f),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    liquidTint.copy(alpha = if (darkHero) 0.20f else 0.18f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.88f, size.height * 0.24f),
                                radius = size.minDimension * 0.30f,
                            ),
                            radius = size.minDimension * 0.30f,
                            center = Offset(size.width * 0.88f, size.height * 0.24f),
                        )
                    },
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalInset, vertical = if (compact) 18.dp else 25.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 13.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        FolioVaultBrandMark(size = if (compact) 34.dp else 40.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "FOLIOVAULT",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.7.sp,
                            )
                            Text(
                                text = kicker,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(if (compact) 1.dp else 4.dp))
                    Text(
                        text = title,
                        style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = subtitle,
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = if (compact) 19.sp else 22.sp,
                    )
                    SecurityStatusPill(label = statusLabel, tone = statusTone)
                }
                FolioWaterDropHighlights(modifier = Modifier.matchParentSize())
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
                        .size(48.dp)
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
