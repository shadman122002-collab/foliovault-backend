package com.example.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable

/**
 * New FolioVault Light Glass design foundation.
 *
 * These tokens are intentionally isolated from the rejected legacy screen system.
 * Glass is represented by layered translucent/tinted surfaces and edge lighting;
 * this does not claim to perform true backdrop blur.
 */
object FolioVaultPalette {
    // Atmospheric base: cool pearl, mist and soft sky.
    val Atmosphere = Color(0xFFF3F7FB)
    val AtmosphereHigh = Color(0xFFEAF2F9)
    val Mist = Color(0xFFDDEAF4)
    val Cloud = Color(0xFFFFFFFF)

    // Primary content ink.
    val Ink = Color(0xFF17283B)
    val InkSecondary = Color(0xFF52677C)
    val InkMuted = Color(0xFF60758A)

    // Signature luminous vault core.
    val CoreBlue = Color(0xFF1F66D5)
    val CoreBlueDeep = Color(0xFF174DB8)
    val CoreCyan = Color(0xFF63D8F2)
    val CoreIce = Color(0xFFBDEEFF)

    // Functional glass layers. Alpha is intentional; place over a calm backdrop.
    val GlassWhite = Color(0xE8FFFFFF)
    val GlassPearl = Color(0xD9F5FAFF)
    val GlassBlue = Color(0xCFE8F4FF)
    val GlassEdge = Color(0xBFFFFFFF)
    val GlassEdgeCool = Color(0x8CB9D4EA)

    // Semantic states.
    val Success = Color(0xFF167A63)
    val SuccessSurface = Color(0xFFE7F5F0)
    val Warning = Color(0xFF98600D)
    val WarningSurface = Color(0xFFFFF4DB)
    val Danger = Color(0xFFB83B48)
    val DangerSurface = Color(0xFFFFECEE)
    val FocusRing = Color(0xFF2879F4)
}

object FolioVaultSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 48.dp
    val section: Dp = 56.dp
}

object FolioVaultShape {
    val control = RoundedCornerShape(16.dp)
    val card = RoundedCornerShape(24.dp)
    val panel = RoundedCornerShape(30.dp)
    val vault = RoundedCornerShape(38.dp)
    val capsule = RoundedCornerShape(50)
}

object FolioVaultElevation {
    val quiet: Dp = 3.dp
    val floating: Dp = 10.dp
    val signature: Dp = 18.dp
}

/**
 * A bounded translucent content surface.
 *
 * Keep dense text, forms and document metadata on sufficiently opaque variants.
 * Do not stack multiple translucent layers without a clear hierarchy.
 */
@Composable
fun FolioVaultGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = FolioVaultShape.card,
    fill: Color = FolioVaultPalette.GlassWhite,
    edge: Color = FolioVaultPalette.GlassEdge,
    elevation: Dp = FolioVaultElevation.quiet,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        fill,
                        FolioVaultPalette.GlassPearl.copy(alpha = fill.alpha * 0.88f),
                    ),
                ),
            )
            .border(BorderStroke(1.dp, edge), shape),
        content = content,
    )
}

/**
 * Atmospheric base for new Light Glass screens.
 * Place readable content on G2/G3 surfaces rather than directly on busy imagery.
 */
@Composable
fun FolioVaultAtmosphere(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFF9FCFF),
                        0.48f to FolioVaultPalette.Atmosphere,
                        1.0f to FolioVaultPalette.AtmosphereHigh,
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Distant mountain silhouettes: intentionally low-contrast so text stays dominant.
            val farRidge = Path().apply {
                moveTo(0f, h * 0.62f)
                lineTo(w * 0.12f, h * 0.48f)
                lineTo(w * 0.22f, h * 0.54f)
                lineTo(w * 0.38f, h * 0.39f)
                lineTo(w * 0.53f, h * 0.56f)
                lineTo(w * 0.69f, h * 0.43f)
                lineTo(w * 0.83f, h * 0.53f)
                lineTo(w, h * 0.45f)
                lineTo(w, h * 0.78f)
                lineTo(0f, h * 0.78f)
                close()
            }
            drawPath(
                farRidge,
                Brush.linearGradient(
                    colors = listOf(Color(0x327FA9C8), Color(0x187DA7C8), Color(0x0A7DA7C8)),
                    start = Offset(0f, h * 0.39f),
                    end = Offset(w, h * 0.78f),
                ),
            )

            val nearRidge = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.18f, h * 0.62f)
                lineTo(w * 0.31f, h * 0.68f)
                lineTo(w * 0.48f, h * 0.57f)
                lineTo(w * 0.66f, h * 0.69f)
                lineTo(w * 0.84f, h * 0.60f)
                lineTo(w, h * 0.67f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                nearRidge,
                Brush.linearGradient(
                    colors = listOf(Color(0x1D91B7D1), Color(0x1291B7D1), Color(0x0691B7D1)),
                    start = Offset(0f, h * 0.57f),
                    end = Offset(0f, h),
                ),
            )

            // Soft fog banks diffuse the ridges and create depth without busy photography.
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x57FFFFFF), Color(0x20FFFFFF), Color.Transparent),
                    center = Offset(w * 0.25f, h * 0.59f),
                    radius = w * 0.62f,
                ),
                topLeft = Offset(-w * 0.22f, h * 0.48f),
                size = Size(w * 1.02f, h * 0.28f),
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x48FFFFFF), Color(0x18FFFFFF), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.72f),
                    radius = w * 0.7f,
                ),
                topLeft = Offset(w * 0.24f, h * 0.58f),
                size = Size(w * 0.95f, h * 0.3f),
            )

            // Fine lake-like reflections sit beneath the distant horizon.
            for (index in 0..5) {
                val y = h * (0.79f + index * 0.032f)
                val inset = w * (0.16f + index * 0.035f)
                drawLine(
                    color = Color.White.copy(alpha = 0.19f - index * 0.018f),
                    start = Offset(inset, y),
                    end = Offset(w - inset, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Small glass-light droplets are restricted to the outer atmosphere.
            drawCircle(
                color = Color.White.copy(alpha = 0.42f),
                radius = 2.2.dp.toPx(),
                center = Offset(w * 0.12f, h * 0.28f),
            )
            drawCircle(
                color = Color(0xFFBDEEFF).copy(alpha = 0.48f),
                radius = 1.6.dp.toPx(),
                center = Offset(w * 0.88f, h * 0.34f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.32f),
                radius = 1.4.dp.toPx(),
                center = Offset(w * 0.76f, h * 0.19f),
            )
        }
        content()
    }
}
