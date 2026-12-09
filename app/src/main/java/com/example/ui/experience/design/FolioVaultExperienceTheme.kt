package com.example.ui.experience.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * FolioVault is intentionally light-only. The app must not inherit Android's
 * system dark-mode setting or expose a dark appearance variant.
 */
private val FolioExperienceLightScheme = lightColorScheme(
    primary = Color(0xFF235FAE),
    onPrimary = Color(0xFFFFFDF9),
    primaryContainer = Color(0xFFDDEAF3),
    onPrimaryContainer = Color(0xFF1C4F95),
    secondary = Color(0xFF1C4F95),
    onSecondary = Color(0xFFFFFDF9),
    secondaryContainer = Color(0xFFD5EAEC),
    onSecondaryContainer = Color(0xFF203448),
    tertiary = Color(0xFFE1DDF0),
    onTertiary = Color(0xFF203448),
    tertiaryContainer = Color(0xFFE3ECE5),
    onTertiaryContainer = Color(0xFF203448),
    background = Color(0xFFF5F2EC),
    onBackground = Color(0xFF203448),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF203448),
    surfaceVariant = Color(0xFFEDF2F4),
    onSurfaceVariant = Color(0xFF384B5C),
    outline = Color(0xFFD9E0E2),
    outlineVariant = Color(0xFFD9E0E2),
    error = Color(0xFFA23843),
    onError = Color(0xFFFFFDF9),
    errorContainer = Color(0x1AA23843),
    onErrorContainer = Color(0xFFA23843),
    scrim = Color(0xA6172B3D),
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

@Composable
fun FolioVaultExperienceTheme(
    pageTheme: FolioExperiencePageTheme = FolioExperiencePageTheme.WELCOME,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = FolioExperienceLightScheme,
        typography = FolioExperienceTypography,
        shapes = FolioExperienceShapes,
    ) {
        CompositionLocalProvider(
            LocalFolioExperiencePageTheme provides pageTheme,
            content = content,
        )
    }
}
