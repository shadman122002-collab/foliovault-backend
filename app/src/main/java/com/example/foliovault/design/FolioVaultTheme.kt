package com.example.foliovault.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FolioLightColors = lightColorScheme(
    primary = Color(0xFF1C5874),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EAF0),
    onPrimaryContainer = Color(0xFF153D51),
    secondary = Color(0xFF527F73),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCECE5),
    onSecondaryContainer = Color(0xFF1D4A3D),
    tertiary = Color(0xFF987B9D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0E5F0),
    onTertiaryContainer = Color(0xFF533E58),
    background = Color(0xFFF0F5F6),
    onBackground = Color(0xFF18384D),
    surface = Color(0xFFF7FAFB),
    onSurface = Color(0xFF18384D),
    surfaceVariant = Color(0xFFE5EEF0),
    onSurfaceVariant = Color(0xFF526B78),
    outline = Color(0xFF8CAAB5),
    outlineVariant = Color(0xFFBED0D6),
    error = Color(0xFF9B3E38),
    onError = Color.White,
)

/** FolioVault's approved release theme is Light Glass only. */
@Composable
fun FolioVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FolioLightColors, content = content)
}
