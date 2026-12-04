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
    primary = Color(0xFF3976D8), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF), onPrimaryContainer = Color(0xFF102B5B),
    secondary = Color(0xFF8E9DB6), onSecondary = Color(0xFF17243A),
    secondaryContainer = Color(0xFFF7E8D3), onSecondaryContainer = Color(0xFF51300D),
    tertiary = Color(0xFF278A70), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6F2E9), onTertiaryContainer = Color(0xFF0B4938),
    background = Color(0xFFF2F4FA), onBackground = Color(0xFF182235),
    surface = Color(0xFFFCFCFF), onSurface = Color(0xFF182235),
    surfaceVariant = Color(0xFFE9EEF8), onSurfaceVariant = Color(0xFF59677D),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF7F8FC),
    surfaceContainer = Color(0xFFEEF1F8), surfaceContainerHigh = Color(0xFFE5EAF4),
    outline = Color(0xFFB9C5D8), outlineVariant = Color(0xFFDCE3EF),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
)

private val ReferenceDark = darkColorScheme(
    primary = Color(0xFFE9BC78), onPrimary = Color(0xFF2A1908),
    primaryContainer = Color(0xFF5A3B1B), onPrimaryContainer = Color(0xFFFFE6C3),
    secondary = Color(0xFF9DBCE8), onSecondary = Color(0xFF17243A),
    secondaryContainer = Color(0xFF243B5C), onSecondaryContainer = Color(0xFFD9E8FF),
    tertiary = Color(0xFF75D4B5), onTertiary = Color(0xFF063B2C),
    tertiaryContainer = Color(0xFF15513E), onTertiaryContainer = Color(0xFFB9F1DC),
    background = Color(0xFF080D18), onBackground = Color(0xFFF2F5FC),
    surface = Color(0xFF111A2A), onSurface = Color(0xFFF1F5FC),
    surfaceVariant = Color(0xFF1B2A40), onSurfaceVariant = Color(0xFFC0CAD9),
    surfaceContainerLowest = Color(0xFF070B13), surfaceContainerLow = Color(0xFF101827),
    surfaceContainer = Color(0xFF162237), surfaceContainerHigh = Color(0xFF1E2D45),
    outline = Color(0xFF52647D), outlineVariant = Color(0xFF2C3C54),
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
