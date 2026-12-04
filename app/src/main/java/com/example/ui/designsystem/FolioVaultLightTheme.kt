package com.example.ui.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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
        typography = Typography(),
        shapes = FolioVaultShapes,
        content = content,
    )
}
