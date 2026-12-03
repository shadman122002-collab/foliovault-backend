package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

private val EditorialLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = PaperWhite,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = AmberCaution,
    onSecondary = PaperWhite,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberCaution,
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

private val EditorialDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9BB8FF),
    onPrimary = Color(0xFF102653),
    primaryContainer = Color(0xFF243B70),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFFFFC27A),
    onSecondary = Color(0xFF442600),
    secondaryContainer = Color(0xFF5B3A18),
    onSecondaryContainer = Color(0xFFFFDDB5),
    tertiary = Color(0xFF7BD6B2),
    onTertiary = Color(0xFF063B2B),
    tertiaryContainer = Color(0xFF174D3B),
    onTertiaryContainer = Color(0xFFB8F2D8),
    background = Color(0xFF090D16),
    onBackground = Color(0xFFEAF0FA),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFEAF0FA),
    surfaceVariant = Color(0xFF1B2535),
    onSurfaceVariant = Color(0xFFB8C3D5),
    surfaceContainerLowest = Color(0xFF070B12),
    surfaceContainerLow = Color(0xFF111827),
    surfaceContainer = Color(0xFF182234),
    surfaceContainerHigh = Color(0xFF222F45),
    outline = Color(0xFF46546C),
    outlineVariant = Color(0xFF2B384E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val EditorialShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FolioVaultTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) EditorialDarkColorScheme else EditorialLightColorScheme,
        typography = Typography,
        shapes = EditorialShapes,
        content = content,
    )
}
