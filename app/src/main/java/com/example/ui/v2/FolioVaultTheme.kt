package com.example.ui.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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

private val FolioVaultTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal),
        displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium),
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium),
    )
}

@Composable
fun FolioVaultV2Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FolioVaultLightColors,
        typography = FolioVaultTypography,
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
    ) {
        // Ambient light is kept behind content, with low-opacity color so it never
        // competes with labels, PDF pages or dense information surfaces.
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val firstGlow = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.66f), Color.Transparent),
                center = Offset(size.width * 0.16f, size.height * 0.12f),
                radius = size.minDimension * 0.82f,
            )
            val secondGlow = Brush.radialGradient(
                colors = listOf(FolioVaultPalette.OpalCyan.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.94f, size.height * 0.56f),
                radius = size.minDimension * 0.74f,
            )
            val thirdGlow = Brush.radialGradient(
                colors = listOf(FolioVaultPalette.OpalRose.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.92f),
                radius = size.minDimension * 0.62f,
            )
            drawRect(firstGlow)
            drawRect(secondGlow)
            drawRect(thirdGlow)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(size.width * 0.04f, size.height * 0.045f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.92f, size.height * 0.91f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(36.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Box(modifier = Modifier.fillMaxSize(), content = content)
    }
}

/**
 * Natural-atmosphere lens details. Call after the photo veil and before interactive content;
 * the protected PDF reader deliberately omits this layer.
 */
@Composable
fun FolioVaultAtmosphereDetails(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.fillMaxSize()) {
                    // Restrained lens-like droplets live only on G0. Content cards and the
                    // protected reader remain opaque/matte, so these never sit over text.
                    val dropletAnchors = listOf(
                        Triple(0.075f, 0.27f, 0.010f),
                        Triple(0.925f, 0.16f, 0.014f),
                        Triple(0.945f, 0.51f, 0.009f),
                        Triple(0.085f, 0.76f, 0.014f),
                        Triple(0.91f, 0.84f, 0.011f),
                    )
                    dropletAnchors.forEach { (xFraction, yFraction, radiusFraction) ->
                        val center = Offset(size.width * xFraction, size.height * yFraction)
                        val radius = (size.minDimension * radiusFraction)
                            .coerceIn(4.dp.toPx(), 10.dp.toPx())
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color(0xFFB8D1DE).copy(alpha = 0.13f),
                                    Color(0xFF7EA8BB).copy(alpha = 0.055f),
                                    Color.Transparent,
                                ),
                                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.34f),
                                radius = radius * 1.72f,
                            ),
                            radius = radius,
                            center = center,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.24f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 0.65.dp.toPx()),
                        )
                        drawOval(
                            color = Color.White.copy(alpha = 0.48f),
                            topLeft = Offset(center.x - radius * 0.42f, center.y - radius * 0.48f),
                            size = androidx.compose.ui.geometry.Size(radius * 0.46f, radius * 0.22f),
                        )
                        drawArc(
                            color = Color(0xFF87AFC1).copy(alpha = 0.12f),
                            startAngle = 205f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
                            size = androidx.compose.ui.geometry.Size(radius * 1.64f, radius * 1.64f),
                            style = Stroke(width = 0.7.dp.toPx()),
                        )
                    }
    }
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
