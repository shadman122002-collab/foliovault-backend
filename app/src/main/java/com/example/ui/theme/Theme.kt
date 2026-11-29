package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EditorialLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = PaperWhite,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = SlateInk,
    onSecondary = PaperWhite,
    secondaryContainer = StoneSurface,
    onSecondaryContainer = ObsidianInk,
    tertiary = EmeraldTrust,
    onTertiary = PaperWhite,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldTrust,
    background = AlabasterCanvas,
    onBackground = ObsidianInk,
    surface = PaperWhite,
    onSurface = ObsidianInk,
    surfaceVariant = StoneSurface,
    onSurfaceVariant = SlateInk,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = AlabasterCanvas,
    surfaceContainer = StoneSurface,
    surfaceContainerHigh = StoneSurfaceHigh,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = CrimsonAlert,
    onError = PaperWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert,
)

private val EditorialShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun FolioVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EditorialLightColorScheme,
        typography = Typography,
        shapes = EditorialShapes,
        content = content,
    )
}
