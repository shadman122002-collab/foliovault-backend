package com.example.foliovault.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FolioPalette {
    val Pearl = Color(0xFFF5F2EF)
    val Porcelain = Color(0xFFFCFBF9)
    val Opal = Color(0xFFF1EDF2)
    val Sage = Color(0xFFE8EEE8)
    val Ink = Color(0xFF25343D)
    val SecondaryInk = Color(0xFF66747C)
    val MutedInk = Color(0xFF87939A)
    val CoreBlue = Color(0xFF3D7195)
    val CoreBlueDeep = Color(0xFF285574)
    val CoreCyan = Color(0xFF83B9C8)
    val Rose = Color(0xFFEBDCE1)
    val Lavender = Color(0xFFE6E0EF)
    val Success = Color(0xFF477A61)
    val Warning = Color(0xFF956B37)
    val Danger = Color(0xFFAD5555)
    val Outline = Color(0xFFD8D8D4)
    val GlassWhite = Color(0xDFFFFFFF)
    val Scrim = Color(0x6625343D)
}

private val FolioLightScheme = lightColorScheme(
    primary = FolioPalette.CoreBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9F0),
    onPrimaryContainer = FolioPalette.CoreBlueDeep,
    secondary = Color(0xFF718D86),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2ECE5),
    onSecondaryContainer = Color(0xFF38564B),
    tertiary = Color(0xFF927A98),
    onTertiary = Color.White,
    tertiaryContainer = FolioPalette.Lavender,
    onTertiaryContainer = Color(0xFF594A60),
    background = FolioPalette.Pearl,
    onBackground = FolioPalette.Ink,
    surface = FolioPalette.Porcelain,
    onSurface = FolioPalette.Ink,
    surfaceVariant = Color(0xFFECEDEA),
    onSurfaceVariant = FolioPalette.SecondaryInk,
    outline = FolioPalette.Outline,
    error = FolioPalette.Danger,
    onError = Color.White,
)

@Composable
fun FolioVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FolioLightScheme, typography = Typography(), content = content)
}

@Composable
fun FolioAtmosphere(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(FolioPalette.Pearl, Color(0xFFF7F4F2), FolioPalette.Opal, FolioPalette.Sage)),
        ),
        content = content,
    )
}

@Composable
fun FolioContentSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.shadow(2.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x1425343D), spotColor = Color(0x1A25343D)),
        shape = RoundedCornerShape(24.dp),
        color = FolioPalette.Porcelain,
        contentColor = FolioPalette.Ink,
        tonalElevation = 0.dp,
        content = content,
    )
}

@Composable
fun FolioGlassSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = FolioPalette.GlassWhite,
        contentColor = FolioPalette.Ink,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        content = content,
    )
}
