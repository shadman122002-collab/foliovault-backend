package com.example.ui.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal object FolioVaultPalette {
    val Ink = Color(0xFF182A3C)
    val InkMuted = Color(0xFF53677A)
    val Cobalt = Color(0xFF245BB5)
    val CobaltDeep = Color(0xFF17458F)
    val Pearl = Color(0xFFF8F7F3)
    val Cream = Color(0xFFF1EEE8)
    val Mist = Color(0xFFE9F0F5)
    val Ice = Color(0xFFDDEBF4)
    val OpalRose = Color(0xFFF5EAF0)
    val OpalLilac = Color(0xFFEDEAF7)
    val OpalCyan = Color(0xFFE3F1F2)
    val Line = Color(0xFFD8E0E7)
    val Success = Color(0xFF286847)
    val Warning = Color(0xFF875A14)
    val Danger = Color(0xFF9A3434)
}

private val FolioVaultLightColors = lightColorScheme(
    primary = FolioVaultPalette.Cobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FA),
    onPrimaryContainer = FolioVaultPalette.Ink,
    secondary = Color(0xFF557A91),
    onSecondary = Color.White,
    background = FolioVaultPalette.Pearl,
    onBackground = FolioVaultPalette.Ink,
    surface = Color(0xFFFCFCFA),
    onSurface = FolioVaultPalette.Ink,
    surfaceVariant = FolioVaultPalette.Mist,
    onSurfaceVariant = FolioVaultPalette.InkMuted,
    outline = FolioVaultPalette.Line,
    error = FolioVaultPalette.Danger,
    onError = Color.White,
)

@Composable
fun FolioVaultV2Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FolioVaultLightColors,
        content = content,
    )
}

/**
 * Atmospheric base only (G0). It is not a content surface or a backdrop-blur implementation.
 */
@Composable
fun FolioVaultAtmosphere(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FolioVaultPalette.Pearl,
                        FolioVaultPalette.Cream,
                        FolioVaultPalette.Mist,
                        FolioVaultPalette.OpalLilac,
                    ),
                ),
            ),
        content = content,
    )
}

/**
 * Bounded G1 functional glass. The translucent fill and edge are intentional;
 * this component does not claim to blur pixels behind itself.
 */
@Composable
fun OpalGlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(28.dp), clip = false)
            .border(1.dp, Color.White.copy(alpha = 0.86f), RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFFFDFCF9).copy(alpha = 0.90f),
        content = content,
    )
}

/** G3 stable content surface for lists, forms, metadata and messages. */
@Composable
fun TintedContentPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.border(1.dp, FolioVaultPalette.Line, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFFFCFCFA),
        tonalElevation = 1.dp,
        content = content,
    )
}
