package com.example.ui.experience.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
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
)

@Composable
fun FolioExperienceAdaptiveScaffold(
    items: List<FolioExperienceNavigationItem>,
    selectedItemId: String,
    onItemSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val foldInfo = rememberFolioExperienceFoldInfo()
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val safeStart = safeInsets.calculateStartPadding(layoutDirection)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(WindowInsets.safeDrawing.asPaddingValues()),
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
        val bookPanes = remember(foldInfo, safeStart, maxWidth, windowSize) {
            foldInfo?.takeIf {
                it.isSeparating && it.orientation == androidx.window.layout.FoldingFeature.Orientation.VERTICAL
            }?.let { fold ->
                val left = (fold.bounds.left.toDpFromPx() - safeStart).coerceAtLeast(0.dp)
                val rightEdge = (fold.bounds.right.toDpFromPx() - safeStart).coerceAtLeast(left)
                val gutter = (rightEdge - left).coerceAtLeast(0.dp)
                val right = (maxWidth - rightEdge).coerceAtLeast(0.dp)
                if (left >= 176.dp && right >= 264.dp && maxHeight >= 520.dp) {
                    BookPaneWidths(left, gutter, right)
                } else {
                    null
                }
            }
        }

        when {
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
                                if (foldInfo?.occlusionType == androidx.window.layout.FoldingFeature.OcclusionType.FULL) {
                                    FolioExperienceColors.LineSoft.copy(alpha = 0.34f)
                                } else {
                                    FolioExperienceColors.CanvasCool
                                },
                            ),
                    )
                    Box(Modifier.width(bookPanes.right).fillMaxHeight(), content = content)
                }
            }
            widthClass == FolioExperienceWidthClass.COMPACT -> {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), content = content)
                    FolioCompactNavigation(
                        items = items,
                        selectedItemId = selectedItemId,
                        onItemSelected = onItemSelected,
                    )
                }
            }
            widthClass == FolioExperienceWidthClass.MEDIUM -> {
                Row(Modifier.fillMaxSize()) {
                    FolioMediumNavigation(
                        items = items,
                        selectedItemId = selectedItemId,
                        onItemSelected = onItemSelected,
                    )
                    Box(Modifier.weight(1f).fillMaxHeight(), content = content)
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
                    Box(Modifier.weight(1f).fillMaxHeight(), content = content)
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

    NavigationBar(
        containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.92f),
        contentColor = FolioExperienceColors.InkPrimary,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars,
    ) {
        visibleItems.forEach { item ->
            NavigationBarItem(
                selected = item.id == selectedItemId,
                onClick = { onItemSelected(item.id) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.compactLabel, maxLines = 1) },
                alwaysShowLabel = true,
            )
        }
        if (overflowItems.isNotEmpty()) {
            Box {
                NavigationBarItem(
                    selected = overflowSelected,
                    onClick = { overflowOpen = true },
                    icon = { Icon(Icons.Outlined.MoreHoriz, contentDescription = null) },
                    label = { Text("More") },
                    alwaysShowLabel = true,
                )
                DropdownMenu(
                    expanded = overflowOpen,
                    onDismissRequest = { overflowOpen = false },
                ) {
                    overflowItems.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.label) },
                            leadingIcon = { Icon(item.icon, contentDescription = null) },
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
            .padding(start = FolioExperienceSpace.Xs, top = FolioExperienceSpace.Xs, bottom = FolioExperienceSpace.Xs),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp, horizontal = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items.forEach { item ->
                NavigationRailItem(
                    selected = item.id == selectedItemId,
                    onClick = { onItemSelected(item.id) },
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(item.compactLabel, maxLines = 1) },
                    alwaysShowLabel = true,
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
            ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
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
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            items.forEach { item ->
                val isSelected = item.id == selectedItemId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FolioExperienceSpace.MinimumTouchTarget)
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable(role = Role.Tab, onClick = { onItemSelected(item.id) }),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) FolioExperienceColors.SurfaceIce else Color.Transparent,
                    contentColor = if (isSelected) FolioExperienceColors.BlueCoreDeep else FolioExperienceColors.InkSecondary,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(item.icon, contentDescription = null)
                        Text(item.label, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
