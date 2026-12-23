package com.example.foliovault.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    onSurfaceVariant = Color(0xFF4A606C),
    outline = Color(0xFF8CAAB5),
    outlineVariant = Color(0xFFBED0D6),
    error = Color(0xFF9B3E38),
    onError = Color.White,
)

private val FolioTypography = Typography(
    displayLarge = TextStyle(fontSize = 32.sp, lineHeight = 39.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontSize = 24.sp, lineHeight = 31.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium),
)

private val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Shared semantic tokens; numeric values are initial engineering choices pending visual calibration. */
object FolioVaultTokens {
    object Space {
        val xxs = 4.dp
        val xs = 8.dp
        val sm = 12.dp
        val md = 16.dp
        val lg = 24.dp
        val xl = 32.dp
    }
    object Radius {
        val control = 12.dp
        val surface = 18.dp
        val navigation = 24.dp
        val vault = 28.dp
    }
    object Elevation {
        val surface = 4.dp
        val navigation = 8.dp
    }
    object Type {
        val display = 32.sp
        val pageTitle = 24.sp
        val sectionTitle = 16.sp
        val body = 14.sp
        val metadata = 11.sp
        val technical = 12.sp
        val button = 13.sp
    }
    object Motion {
        const val quickMillis = 160
        const val standardMillis = 240
        const val routeEnterMillis = 520
        const val routeExitMillis = 420
    }
}

/** Liquid Glass is FolioVault's mother visual system; this semantic palette is currently light-toned and does not define the material identity. */
@Composable
fun FolioVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FolioLightColors,
        typography = FolioTypography,
        shapes = FolioShapes,
        content = content,
    )
}
