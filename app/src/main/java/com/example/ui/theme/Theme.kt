package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

// Opalescent shell palette with a cool crystalline-core signal.
private val ReferenceLight = lightColorScheme(
    primary = CoreBlue, onPrimary = Color.White,
    primaryContainer = OpalBlue, onPrimaryContainer = CoreDeep,
    secondary = Color(0xFFB66F9E), onSecondary = Color.White,
    secondaryContainer = OpalPink, onSecondaryContainer = Color(0xFF59334D),
    tertiary = Color(0xFF278DAA), onTertiary = Color.White,
    tertiaryContainer = OpalCyan, onTertiaryContainer = Color(0xFF164C5D),
    background = AlabasterCanvas, onBackground = Color(0xFF202638),
    surface = PaperWhite, onSurface = Color(0xFF202638),
    surfaceVariant = OpalLavender, onSurfaceVariant = Color(0xFF596276),
    surfaceContainerLowest = Color.White, surfaceContainerLow = OpalCream,
    surfaceContainer = StoneSurface, surfaceContainerHigh = StoneSurfaceHigh,
    outline = Color(0xFFB8BED0), outlineVariant = HairlineBorder,
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
)

private val ReferenceDark = darkColorScheme(
    primary = CoreElectric, onPrimary = CoreInk,
    primaryContainer = Color(0xFF244B7D), onPrimaryContainer = Color(0xFFD8F2FF),
    secondary = Color(0xFFE5A9D1), onSecondary = Color(0xFF3B1E35),
    secondaryContainer = Color(0xFF573A55), onSecondaryContainer = Color(0xFFFFDDF2),
    tertiary = Color(0xFF80D5B7), onTertiary = Color(0xFF073B2C),
    tertiaryContainer = Color(0xFF15513E), onTertiaryContainer = Color(0xFFB9F1DC),
    background = Color(0xFF0B1220), onBackground = Color(0xFFEAF3FF),
    surface = Color(0xFF111D31), onSurface = Color(0xFFEAF3FF),
    surfaceVariant = Color(0xFF1B2B45), onSurfaceVariant = Color(0xFFB8C9E3),
    surfaceContainerLowest = Color(0xFF080F1B), surfaceContainerLow = Color(0xFF111D31),
    surfaceContainer = Color(0xFF17263D), surfaceContainerHigh = Color(0xFF20334F),
    outline = Color(0xFF60718A), outlineVariant = Color(0xFF344963),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
)

private val ReferenceShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun FolioVaultTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) ReferenceDark else ReferenceLight,
        typography = Typography,
        shapes = ReferenceShapes,
        content = content,
    )
}
