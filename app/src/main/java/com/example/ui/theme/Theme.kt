package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

// Reference palette: pearl/periwinkle glass in Light; graphite with warm gold in Dark.
private val ReferenceLight = lightColorScheme(
    primary = Color(0xFF2869D8), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF), onPrimaryContainer = Color(0xFF102B5B),
    secondary = Color(0xFFB77A36), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF7E8D3), onSecondaryContainer = Color(0xFF51300D),
    tertiary = Color(0xFF278A70), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6F2E9), onTertiaryContainer = Color(0xFF0B4938),
    background = Color(0xFFE9ECF6), onBackground = Color(0xFF151A28),
    surface = Color(0xFFF7F8FD), onSurface = Color(0xFF171C2A),
    surfaceVariant = Color(0xFFE3E7F2), onSurfaceVariant = Color(0xFF5F687B),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF1F3FA),
    surfaceContainer = Color(0xFFE8EBF5), surfaceContainerHigh = Color(0xFFDDE2EF),
    outline = Color(0xFFB8C1D3), outlineVariant = Color(0xFFD0D6E4),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
)

private val ReferenceDark = darkColorScheme(
    primary = Color(0xFF78A8FF), onPrimary = Color(0xFF08234E),
    primaryContainer = Color(0xFF183B70), onPrimaryContainer = Color(0xFFD9E6FF),
    secondary = Color(0xFFE8B36F), onSecondary = Color(0xFF3F260B),
    secondaryContainer = Color(0xFF5A3B1B), onSecondaryContainer = Color(0xFFFFDDB3),
    tertiary = Color(0xFF75D4B5), onTertiary = Color(0xFF063B2C),
    tertiaryContainer = Color(0xFF15513E), onTertiaryContainer = Color(0xFFB9F1DC),
    background = Color(0xFF090A10), onBackground = Color(0xFFF2F3F8),
    surface = Color(0xFF14151D), onSurface = Color(0xFFF0F1F7),
    surfaceVariant = Color(0xFF20222D), onSurfaceVariant = Color(0xFFB3B7C6),
    surfaceContainerLowest = Color(0xFF08090E), surfaceContainerLow = Color(0xFF12131A),
    surfaceContainer = Color(0xFF191A23), surfaceContainerHigh = Color(0xFF242630),
    outline = Color(0xFF454957), outlineVariant = Color(0xFF30333E),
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
