package com.example.ui.experience.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

private val FolioExperienceLightScheme = lightColorScheme(
    primary = FolioExperienceColors.BlueCore,
    onPrimary = FolioExperienceColors.SurfacePorcelain,
    primaryContainer = FolioExperienceColors.SurfaceIce,
    onPrimaryContainer = FolioExperienceColors.BlueCoreDeep,
    secondary = FolioExperienceColors.BlueCoreDeep,
    onSecondary = FolioExperienceColors.SurfacePorcelain,
    secondaryContainer = FolioExperienceColors.OpalCyan,
    onSecondaryContainer = FolioExperienceColors.InkPrimary,
    tertiary = FolioExperienceColors.OpalLilac,
    onTertiary = FolioExperienceColors.InkPrimary,
    tertiaryContainer = Color(0xFFE3ECE5),
    onTertiaryContainer = FolioExperienceColors.InkPrimary,
    background = FolioExperienceColors.CanvasPearl,
    onBackground = FolioExperienceColors.InkPrimary,
    surface = FolioExperienceColors.SurfacePorcelain,
    onSurface = FolioExperienceColors.InkPrimary,
    surfaceVariant = FolioExperienceColors.SurfaceMist,
    onSurfaceVariant = FolioExperienceColors.InkSecondary,
    outline = FolioExperienceColors.LineSoft,
    outlineVariant = FolioExperienceColors.SurfaceMist,
    error = FolioExperienceColors.Danger,
    onError = FolioExperienceColors.SurfacePorcelain,
    errorContainer = FolioExperienceColors.Danger.copy(alpha = 0.10f),
    onErrorContainer = FolioExperienceColors.Danger,
    scrim = FolioExperienceColors.Scrim,
)



private val FolioExperienceDarkScheme = darkColorScheme(
    primary = Color(0xFF9CCAFF),
    onPrimary = Color(0xFF08213B),
    primaryContainer = Color(0xFF254A69),
    onPrimaryContainer = Color(0xFFD8EBFF),
    secondary = Color(0xFFB3C9DB),
    onSecondary = Color(0xFF1C2D3B),
    secondaryContainer = Color(0xFF294452),
    onSecondaryContainer = Color(0xFFD6EBF0),
    tertiary = Color(0xFFD0C2EF),
    onTertiary = Color(0xFF302644),
    tertiaryContainer = Color(0xFF354B43),
    onTertiaryContainer = Color(0xFFDCEDE2),
    background = Color(0xFF101920),
    onBackground = Color(0xFFE5EDF3),
    surface = Color(0xFF18242D),
    onSurface = Color(0xFFE5EDF3),
    surfaceVariant = Color(0xFF283741),
    onSurfaceVariant = Color(0xFFC0CED8),
    outline = Color(0xFF8195A3),
    outlineVariant = Color(0xFF43535E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xCC000000),
)

private val FolioExperienceTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.45).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.3).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 21.sp,
        lineHeight = 29.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val FolioExperienceShapes = Shapes(
    extraSmall = RoundedCornerShape(FolioExperienceCorners.Control),
    small = RoundedCornerShape(FolioExperienceCorners.SmallPanel),
    medium = RoundedCornerShape(FolioExperienceCorners.ContentPanel),
    large = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
    extraLarge = RoundedCornerShape(FolioExperienceCorners.HeroPanel),
)

/**
 * Follows Android's light/dark appearance by default. Both palettes are purpose-built
 * for FolioVault rather than relying on a generic dynamic-color extraction.
 */
@Composable
fun FolioVaultExperienceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) FolioExperienceDarkScheme else FolioExperienceLightScheme,
        typography = FolioExperienceTypography,
        shapes = FolioExperienceShapes,
        content = content,
    )
}
