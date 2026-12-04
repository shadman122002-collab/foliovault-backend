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
    primary = Color(0xFF315FCB), onPrimary = Color.White,
    primaryContainer = Color(0xFFE5ECFF), onPrimaryContainer = Color(0xFF172F68),
    secondary = Color(0xFF9A6A2F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4E8D7), onSecondaryContainer = Color(0xFF4C3214),
    tertiary = Color(0xFF287A65), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDF2EA), onTertiaryContainer = Color(0xFF104638),
    background = Color(0xFFF7F7F4), onBackground = Color(0xFF191B20),
    surface = Color(0xFFFFFEFC), onSurface = Color(0xFF191B20),
    surfaceVariant = Color(0xFFF0F0EC), onSurfaceVariant = Color(0xFF62666F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAF7),
    surfaceContainer = Color(0xFFF1F1ED), surfaceContainerHigh = Color(0xFFE9E9E4),
    outline = Color(0xFFBFC1C4), outlineVariant = Color(0xFFE0E1DE),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
)

private val ReferenceDark = darkColorScheme(
    primary = Color(0xFFE5B96F), onPrimary = Color(0xFF2D1C08),
    primaryContainer = Color(0xFF5C421F), onPrimaryContainer = Color(0xFFFFE5BB),
    secondary = Color(0xFF9AB8FF), onSecondary = Color(0xFF142B52),
    secondaryContainer = Color(0xFF263D68), onSecondaryContainer = Color(0xFFDCE6FF),
    tertiary = Color(0xFF80D5B7), onTertiary = Color(0xFF073B2C),
    tertiaryContainer = Color(0xFF15513E), onTertiaryContainer = Color(0xFFB9F1DC),
    background = Color(0xFF090A0D), onBackground = Color(0xFFF2F0EA),
    surface = Color(0xFF111318), onSurface = Color(0xFFF1EFE9),
    surfaceVariant = Color(0xFF20232A), onSurfaceVariant = Color(0xFFB7B8BD),
    surfaceContainerLowest = Color(0xFF08090C), surfaceContainerLow = Color(0xFF111318),
    surfaceContainer = Color(0xFF191C22), surfaceContainerHigh = Color(0xFF242830),
    outline = Color(0xFF555963), outlineVariant = Color(0xFF343841),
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
