package com.example.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme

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

private val FolioDarkColors = darkColorScheme(
    primary = Color(0xFF8ACCE3),
    onPrimary = Color(0xFF0D3445),
    primaryContainer = Color(0xFF244E60),
    onPrimaryContainer = Color(0xFFD6F1FA),
    secondary = Color(0xFF9CCFBF),
    onSecondary = Color(0xFF143D32),
    secondaryContainer = Color(0xFF2D5146),
    onSecondaryContainer = Color(0xFFD8F1E7),
    tertiary = Color(0xFFD4B7D8),
    onTertiary = Color(0xFF3E2943),
    tertiaryContainer = Color(0xFF5B4260),
    onTertiaryContainer = Color(0xFFF4DDF5),
    background = Color(0xFF101C25),
    onBackground = Color(0xFFE4EEF1),
    surface = Color(0xFF24343E),
    onSurface = Color(0xFFE4EEF1),
    surfaceVariant = Color(0xFF30444E),
    onSurfaceVariant = Color(0xFFB3C7CF),
    outline = Color(0xFF6C8995),
    outlineVariant = Color(0xFF516A75),
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF690005),
)

@Composable
fun FolioVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) FolioDarkColors else FolioLightColors,
        content = content,
    )
}
