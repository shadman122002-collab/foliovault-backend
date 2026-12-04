package com.example.ui.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

private val FolioDisplayFont = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
)

private val FolioBodyFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
)

val FolioVaultMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
)

private val FolioVaultTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FolioDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 56.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.35).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FolioDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.25).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FolioDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FolioDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FolioDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FolioDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FolioBodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
)

private val FolioVaultLightColors = lightColorScheme(
    primary = FolioVaultPalette.CoreBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2F1FF),
    onPrimaryContainer = FolioVaultPalette.CoreBlueDeep,
    secondary = Color(0xFF506A83),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EEF5),
    onSecondaryContainer = FolioVaultPalette.Ink,
    tertiary = FolioVaultPalette.CoreCyan,
    onTertiary = Color(0xFF103246),
    background = FolioVaultPalette.Atmosphere,
    onBackground = FolioVaultPalette.Ink,
    surface = Color.White,
    onSurface = FolioVaultPalette.Ink,
    surfaceVariant = Color(0xFFEAF1F7),
    onSurfaceVariant = FolioVaultPalette.InkSecondary,
    outline = Color(0xFFB9C9D8),
    outlineVariant = Color(0xFFDCE6EF),
    error = FolioVaultPalette.Danger,
    onError = Color.White,
    errorContainer = FolioVaultPalette.DangerSurface,
    onErrorContainer = FolioVaultPalette.Danger,
)

private val FolioVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun FolioVaultLightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FolioVaultLightColors,
        typography = FolioVaultTypography,
        shapes = FolioVaultShapes,
        content = content,
    )
}
