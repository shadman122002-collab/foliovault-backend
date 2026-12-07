package com.example.ui.experience.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Semantic experience tokens resolve against the active FolioVault Material palette.
 * Keeping color semantics here lets every screen share the same light/dark treatment.
 */
object FolioExperienceColors {
    private val isDark: Boolean
        @Composable get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val CanvasPearl: Color
        @Composable get() = MaterialTheme.colorScheme.background
    val CanvasCool: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val NatureMist: Color
        @Composable get() = MaterialTheme.colorScheme.secondaryContainer
    val NatureCanopy: Color
        @Composable get() = MaterialTheme.colorScheme.tertiaryContainer
    val SurfacePorcelain: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val SurfaceMist: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val SurfaceIce: Color
        @Composable get() = MaterialTheme.colorScheme.primaryContainer

    val InkPrimary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface
    val InkSecondary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val InkTertiary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    val BlueCore: Color
        @Composable get() = MaterialTheme.colorScheme.primary
    val BlueCoreDeep: Color
        @Composable get() = MaterialTheme.colorScheme.secondary
    val BlueLuminous: Color
        @Composable get() = if (isDark) Color(0xFF75CDE2) else Color(0xFF61C8E3)

    val OpalRose: Color
        @Composable get() = if (isDark) Color(0xFF684E61) else Color(0xFFEAD5DE)
    val OpalLilac: Color
        @Composable get() = MaterialTheme.colorScheme.tertiary
    val OpalCyan: Color
        @Composable get() = MaterialTheme.colorScheme.secondaryContainer

    val LineSoft: Color
        @Composable get() = MaterialTheme.colorScheme.outlineVariant
    val GlassEdge: Color
        @Composable get() = Color.White.copy(alpha = if (isDark) 0.22f else 0.94f)
    val FocusRing: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    val Success: Color
        @Composable get() = if (isDark) Color(0xFF87D5AA) else Color(0xFF24664D)
    val Warning: Color
        @Composable get() = if (isDark) Color(0xFFE7BD77) else Color(0xFF805418)
    val Danger: Color
        @Composable get() = MaterialTheme.colorScheme.error

    // The PDF page image stays untouched; only the surrounding reader canvas follows the theme.
    val ReaderCanvas: Color
        @Composable get() = if (isDark) Color(0xFF0B1116) else Color(0xFFE8ECEB)
    val ReaderPageShadow: Color
        @Composable get() = if (isDark) Color(0x99000000) else Color(0x33203348)
    val Scrim: Color
        @Composable get() = MaterialTheme.colorScheme.scrim
}

object FolioExperienceSpace {
    val Xxs = 4.dp
    val Xs = 8.dp
    val Sm = 12.dp
    val Md = 16.dp
    val Lg = 24.dp
    val Xl = 32.dp
    val Xxl = 40.dp
    val Xxxl = 48.dp
    val Display = 64.dp

    val CompactPageGutter = 20.dp
    val MediumPageGutter = 24.dp
    val ExpandedPageGutter = 32.dp
    val MinimumTouchTarget = 48.dp
}

object FolioExperienceCorners {
    val Control = 12.dp
    val SmallPanel = 16.dp
    val ContentPanel = 22.dp
    val SignatureGlass = 28.dp
    val HeroPanel = 32.dp
}

object FolioExperienceElevation {
    val Content = 1.dp
    val Glass = 8.dp
    val Transient = 14.dp
}

object FolioExperienceMotion {
    const val TouchFeedbackMs = 120
    const val SurfaceEnterMs = 180
    const val ContentTransitionMs = 260
    const val ReducedMotionMs = 0
}
