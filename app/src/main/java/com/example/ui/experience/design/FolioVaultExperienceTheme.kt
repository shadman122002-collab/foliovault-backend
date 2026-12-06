package com.example.ui.experience.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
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

/** Light Mode only. No system-dark branch exists in the FolioVault product theme. */
@Composable
fun FolioVaultExperienceTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = FolioExperienceLightScheme,
        typography = FolioExperienceTypography,
        shapes = FolioExperienceShapes,
        content = content,
    )
}
