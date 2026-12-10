package com.example.ui.experience.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceCorners
import com.example.ui.experience.design.FolioExperienceElevation
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface

enum class FolioExperienceWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

enum class FolioExperienceHeightClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

data class FolioExperienceWindowSize(
    val widthClass: FolioExperienceWidthClass,
    val heightClass: FolioExperienceHeightClass,
)

data class FolioExperienceNavigationItem(
    val id: String,
    val label: String,
    val compactLabel: String = label,
    val icon: ImageVector,
    val badgeCount: Int = 0,
)

/**
 * Window-driven scaffold for the new experience package.
 *
 * A separating vertical fold becomes a book layout only when the measured safe
 * left/right panes meet their content minima. Otherwise normal compact/rail/sidebar
 * navigation is used. No device-brand or model checks are made.
 */
@Composable
fun FolioExperienceAdaptiveScaffold(
    items: List<FolioExperienceNavigationItem>,
    selectedItemId: String,
    onItemSelected: (String) -> Unit,
    foldInfo: FolioExperienceFoldInfo? = null,
    contentStateKey: String = selectedItemId,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val saveableStateHolder = rememberSaveableStateHolder()
    val density = LocalDensity.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    var containerOrigin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(safeInsets)
            .onGloballyPositioned { coordinates ->
                containerOrigin = coordinates.positionInWindow()
            },
    ) {
        val widthClass = when {
            maxWidth < 600.dp -> FolioExperienceWidthClass.COMPACT
            maxWidth < 840.dp -> FolioExperienceWidthClass.MEDIUM
            else -> FolioExperienceWidthClass.EXPANDED
        }
        val heightClass = when {
            maxHeight < 480.dp -> FolioExperienceHeightClass.COMPACT
            maxHeight < 900.dp -> FolioExperienceHeightClass.MEDIUM
            else -> FolioExperienceHeightClass.EXPANDED
        }
        val windowSize = FolioExperienceWindowSize(widthClass, heightClass)
        val selectedPaneTitle = items.firstOrNull { it.id == selectedItemId }?.label ?: "Workspace"
        val tabletopPanes = remember(foldInfo, safeInsets, containerOrigin, maxWidth, maxHeight, density) {
            foldInfo
                ?.takeIf {
                    it.isSeparating && it.orientation == FoldingFeature.Orientation.HORIZONTAL
                }
                ?.let { fold ->
                    val containerTop = with(density) { containerOrigin.y.toDp() }
                    val topEdge = (with(density) { fold.bounds.top.toDp() } - containerTop).coerceAtLeast(0.dp)
                    val bottomEdge = (with(density) { fold.bounds.bottom.toDp() } - containerTop).coerceAtLeast(topEdge)
                    val gutter = (bottomEdge - topEdge).coerceAtLeast(0.dp)
                    val bottom = (maxHeight - bottomEdge).coerceAtLeast(0.dp)
                    if (topEdge >= 72.dp && bottom >= 320.dp && maxWidth >= 540.dp && maxHeight >= 640.dp) {
                        TabletopPaneHeights(top = topEdge, gutter = gutter, bottom = bottom)
                    } else {
                        null
                    }
                }
        }

        val bookPanes = remember(foldInfo, safeInsets, containerOrigin, maxWidth, maxHeight, density, windowSize) {
            foldInfo
                ?.takeIf {
                    it.isSeparating && it.orientation == FoldingFeature.Orientation.VERTICAL
                }
                ?.let { fold ->
                    val containerLeft = with(density) { containerOrigin.x.toDp() }
                    val leftEdge = with(density) { fold.bounds.left.toDp() }
                    val rightEdge = with(density) { fold.bounds.right.toDp() }
                    val left = (leftEdge - containerLeft).coerceAtLeast(0.dp)
                    val rightStart = (rightEdge - containerLeft).coerceAtLeast(left)
                    val gutter = (rightStart - left).coerceAtLeast(0.dp)
                    val right = (maxWidth - rightStart).coerceAtLeast(0.dp)

                    if (left >= 176.dp && right >= 264.dp && maxHeight >= 640.dp) {
                        BookPaneWidths(left, gutter, right)
                    } else {
                        null
                    }
                }
        }

        when {
            tabletopPanes != null -> {
                Column(Modifier.fillMaxSize()) {
                    FolioTabletopNavigation(
                        items = items,
                        selectedItemId = selectedItemId,
                        onItemSelected = onItemSelected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tabletopPanes.top),
                    )
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(tabletopPanes.gutter.coerceAtLeast(12.dp))
                            .background(FolioExperienceColors.CanvasCool),
                    )
                    saveableStateHolder.SaveableStateProvider(contentStateKey) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(tabletopPanes.bottom)
                                .semantics { paneTitle = "$selectedPaneTitle content" },
                            content = content,
                        )
                    }
                }
            }
            bookPanes != null -> {
                Row(Modifier.fillMaxSize()) {
                    FolioExpandedNavigation(
                        items = items,
                        selectedItemId = selectedItemId,
                        onItemSelected = onItemSelected,
                        modifier = Modifier.width(bookPanes.left),
                    )
                    Spacer(
                        Modifier
                            .width(bookPanes.gutter.coerceAtLeast(12.dp))
                            .fillMaxHeight()
                            .background(
                                if (foldInfo?.occlusionType == FoldingFeature.OcclusionType.FULL) {
                                    FolioExperienceColors.LineSoft.copy(alpha = 0.34f)
                                } else {
                                    FolioExperienceColors.CanvasCool
                                },
                            ),
                    )
                    saveableStateHolder.SaveableStateProvider(contentStateKey) {
                        Box(
                            Modifier.width(bookPanes.right).fillMaxHeight()
                                .semantics { paneTitle = "$selectedPaneTitle content" },
                            content = content,
                        )
                    }
                }
            }
            widthClass == FolioExperienceWidthClass.COMPACT -> {
                Column(Modifier.fillMaxSize()) {
                    saveableStateHolder.SaveableStateProvider(contentStateKey) {
                        Box(
                            Modifier.weight(1f).fillMaxWidth()
                                .semantics { paneTitle = "$selectedPaneTitle content" },
                            content = content,
                        )
                    }
                    FolioCompactNavigation(
                        items = items,
                        selectedItemId = selectedItemId,
                        onItemSelected = onItemSelected,
                    )
                }
            }
            widthClass == FolioExperienceWidthClass.MEDIUM ||
                heightClass == FolioExperienceHeightClass.COMPACT -> {
                Row(Modifier.fillMaxSize()) {
                    FolioMediumNavigation(
                        items = items,
                        selectedItemId = selectedItemId,
                        onItemSelected = onItemSelected,
                    )
                    saveableStateHolder.SaveableStateProvider(contentStateKey) {
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .semantics { paneTitle = "$selectedPaneTitle content" },
                            content = content,
                        )
                    }
                }
            }
            else -> {
                Row(Modifier.fillMaxSize()) {
                    FolioExpandedNavigation(
                        items = items,
                        selectedItemId = selectedItemId,
                        onItemSelected = onItemSelected,
                        modifier = Modifier.width(232.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        saveableStateHolder.SaveableStateProvider(contentStateKey) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 1_280.dp)
                                    .fillMaxWidth()
                                    .semantics { paneTitle = "$selectedPaneTitle content" },
                                content = content,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class BookPaneWidths(
    val left: Dp,
    val gutter: Dp,
    val right: Dp,
)

private data class TabletopPaneHeights(
    val top: Dp,
    val gutter: Dp,
    val bottom: Dp,
)

@Composable
private fun FolioTabletopNavigation(
    items: List<FolioExperienceNavigationItem>,
    selectedItemId: String,
    onItemSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleItems = if (items.size > 5) items.take(4) else items
    val overflowItems = if (items.size > 5) items.drop(4) else emptyList()
    var overflowOpen by remember { mutableStateOf(false) }

    FolioG1SignatureSurface(
        modifier = modifier
            .padding(
                horizontal = FolioExperienceSpace.Sm,
                vertical = FolioExperienceSpace.Xs,
            )
            .semantics { paneTitle = "Workspace navigation" },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            visibleItems.forEach { item ->
                FolioCompactNavigationTab(
                    item = item,
                    selected = item.id == selectedItemId,
                    onClick = { onItemSelected(item.id) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (overflowItems.isNotEmpty()) {
                Box(Modifier.weight(1f)) {
                    FolioCompactNavigationTab(
                        item = FolioExperienceNavigationItem(
                            id = "__more__",
                            label = "More",
                            compactLabel = "More",
                            icon = Icons.Outlined.MoreHoriz,
                        ),
                        selected = overflowItems.any { it.id == selectedItemId },
                        onClick = { overflowOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = overflowOpen,
                        onDismissRequest = { overflowOpen = false },
                        shape = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
                        containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.92f),
                        tonalElevation = 0.dp,
                        shadowElevation = FolioExperienceElevation.Transient,
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.98f),
                                    FolioExperienceColors.OpalCyan.copy(alpha = 0.66f),
                                    Color.White.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                    ) {
                        overflowItems.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (item.badgeCount > 0) {
                                            "${item.label} · ${item.badgeCount} unread"
                                        } else {
                                            item.label
                                        },
                                    )
                                },
                                leadingIcon = { FolioNavigationIcon(item) },
                                onClick = {
                                    overflowOpen = false
                                    onItemSelected(item.id)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolioCompactNavigation(
    items: List<FolioExperienceNavigationItem>,
    selectedItemId: String,
    onItemSelected: (String) -> Unit,
) {
    val visibleItems = if (items.size > 5) items.take(4) else items
    val overflowItems = if (items.size > 5) items.drop(4) else emptyList()
    var overflowOpen by remember { mutableStateOf(false) }
    val overflowSelected = overflowItems.any { it.id == selectedItemId }

    FolioG1SignatureSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FolioExperienceSpace.Xs, vertical = FolioExperienceSpace.Xs)
            .semantics { paneTitle = "Workspace navigation" },
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            visibleItems.forEach { item ->
                FolioCompactNavigationTab(
                    item = item,
                    selected = item.id == selectedItemId,
                    onClick = { onItemSelected(item.id) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (overflowItems.isNotEmpty()) {
                Box(Modifier.weight(1f)) {
                    FolioCompactNavigationTab(
                        item = FolioExperienceNavigationItem(
                            id = "__more__",
                            label = "More",
                            compactLabel = "More",
                            icon = Icons.Outlined.MoreHoriz,
                        ),
                        selected = overflowSelected,
                        onClick = { overflowOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DropdownMenu(
                        expanded = overflowOpen,
                        onDismissRequest = { overflowOpen = false },
                        shape = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
                        containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.92f),
                        tonalElevation = 0.dp,
                        shadowElevation = FolioExperienceElevation.Transient,
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.98f),
                                    FolioExperienceColors.OpalCyan.copy(alpha = 0.66f),
                                    Color.White.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                    ) {
                        overflowItems.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (item.badgeCount > 0) {
                                            "${item.label} · ${item.badgeCount} unread"
                                        } else {
                                            item.label
                                        },
                                    )
                                },
                                leadingIcon = { FolioNavigationIcon(item) },
                                onClick = {
                                    overflowOpen = false
                                    onItemSelected(item.id)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolioNavigationIcon(item: FolioExperienceNavigationItem) {
    Box(contentAlignment = Alignment.TopEnd) {
        Icon(item.icon, contentDescription = null)
        if (item.badgeCount > 0) {
            Surface(
                modifier = Modifier
                    .offset(x = 7.dp, y = (-4).dp)
                    .clip(CircleShape),
                shape = CircleShape,
                color = FolioExperienceColors.SurfaceIce,
                contentColor = FolioExperienceColors.BlueCoreDeep,
            ) {
                Text(
                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun FolioCompactNavigationTab(
    item: FolioExperienceNavigationItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .requiredHeightIn(min = FolioExperienceSpace.MinimumTouchTarget)
            .clip(RoundedCornerShape(FolioExperienceCorners.Control))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                contentDescription = if (item.badgeCount > 0) {
                    "${item.label}, ${item.badgeCount} unread"
                } else {
                    item.label
                }
            },
        shape = RoundedCornerShape(FolioExperienceCorners.Control),
        color = if (selected) FolioExperienceColors.SurfaceIce else Color.Transparent,
        contentColor = if (selected) FolioExperienceColors.BlueCoreDeep else FolioExperienceColors.InkSecondary,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            FolioNavigationIcon(item)
            Text(item.compactLabel, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun FolioMediumNavigation(
    items: List<FolioExperienceNavigationItem>,
    selectedItemId: String,
    onItemSelected: (String) -> Unit,
) {
    FolioG1SignatureSurface(
        modifier = Modifier
            .width(88.dp)
            .fillMaxHeight()
            .padding(start = FolioExperienceSpace.Xs, top = FolioExperienceSpace.Xs, bottom = FolioExperienceSpace.Xs)
            .semantics { paneTitle = "Workspace navigation" },
        contentPadding = PaddingValues(vertical = FolioExperienceSpace.Sm, horizontal = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items.forEach { item ->
                FolioCompactNavigationTab(
                    item = item,
                    selected = item.id == selectedItemId,
                    onClick = { onItemSelected(item.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun FolioExpandedNavigation(
    items: List<FolioExperienceNavigationItem>,
    selectedItemId: String,
    onItemSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FolioG1SignatureSurface(
        modifier = modifier
            .fillMaxHeight()
            .padding(
                start = FolioExperienceSpace.Md,
                top = FolioExperienceSpace.Md,
                bottom = FolioExperienceSpace.Md,
            )
            .semantics { paneTitle = "Workspace navigation" },
        contentPadding = PaddingValues(
            horizontal = FolioExperienceSpace.Sm,
            vertical = FolioExperienceSpace.Md,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "FOLIOVAULT",
                color = FolioExperienceColors.InkSecondary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            items.forEach { item ->
                val isSelected = item.id == selectedItemId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .requiredHeightIn(min = FolioExperienceSpace.MinimumTouchTarget)
                        .clip(RoundedCornerShape(FolioExperienceCorners.Control))
                        .clickable(role = Role.Tab, onClick = { onItemSelected(item.id) })
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = if (item.badgeCount > 0) {
                                "${item.label}, ${item.badgeCount} unread"
                            } else {
                                item.label
                            }
                        },
                    shape = RoundedCornerShape(FolioExperienceCorners.Control),
                    color = if (isSelected) FolioExperienceColors.SurfaceIce else Color.Transparent,
                    contentColor = if (isSelected) FolioExperienceColors.BlueCoreDeep else FolioExperienceColors.InkSecondary,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FolioNavigationIcon(item)
                        Text(item.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
