package com.example.ui.experience.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * First-principles semantic tokens for the zero-based FolioVault presentation.
 * These values belong to the new experience package; they do not import the prior UI theme.
 */
object FolioExperienceColors {
    val CanvasPearl = Color(0xFFF5F2EC)
    val CanvasCool = Color(0xFFEEF2F2)
    val NatureMist = Color(0xFFE4ECE6)
    val NatureCanopy = Color(0xFFDCE8E1)
    val SurfacePorcelain = Color(0xFFFFFDF9)
    val SurfaceMist = Color(0xFFEDF2F4)
    val SurfaceIce = Color(0xFFDDEAF3)

    val InkPrimary = Color(0xFF203448)
    val InkSecondary = Color(0xFF536677)
    val InkTertiary = Color(0xFF566879)

    val BlueCore = Color(0xFF235FAE)
    val BlueCoreDeep = Color(0xFF1C4F95)
    val BlueLuminous = Color(0xFF61C8E3)

    val OpalRose = Color(0xFFEAD5DE)
    val OpalLilac = Color(0xFFE1DDF0)
    val OpalCyan = Color(0xFFD5EAEC)

    val LineSoft = Color(0xFFD9E0E2)
    val GlassEdge = Color(0xF2FFFFFF)
    val FocusRing = BlueCore

    val Success = Color(0xFF24664D)
    val Warning = Color(0xFF805418)
    val Danger = Color(0xFFA23843)

    val ReaderCanvas = Color(0xFFE8ECEB)
    val ReaderPageShadow = Color(0x33203348)
    val Scrim = Color(0xA6172B3D)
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
