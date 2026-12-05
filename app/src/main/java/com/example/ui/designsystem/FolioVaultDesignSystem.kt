package com.example.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * FolioVault's new Light Glass system. Tokens are isolated from the rejected UI.
 * Translucent surfaces use tint, edge light and elevation; no false backdrop-blur claim.
 */
enum class FolioVaultAtmosphereScene { MISTY_FOREST, ALPINE_LAKE }

enum class FolioVaultThemeMode { SYSTEM, LIGHT, DARK }

private const val FOLIOVAULT_MISTY_FOREST_URL =
    "https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=2000&q=60"
private const val FOLIOVAULT_ALPINE_LAKE_URL =
    "https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=2000&q=60"


private val LocalFolioVaultDarkTheme = staticCompositionLocalOf { false }

object FolioVaultPalette {
    private val isDark: Boolean
        @Composable get() = LocalFolioVaultDarkTheme.current

    // Warm pearl/opal in Light Mode; deep plum/graphite in Dark Mode.
    val Atmosphere: Color @Composable get() = if (isDark) Color(0xFF11131B) else Color(0xFFF7F4F7)
    val AtmosphereHigh: Color @Composable get() = if (isDark) Color(0xFF1A1D28) else Color(0xFFF0ECF4)
    val Mist: Color @Composable get() = if (isDark) Color(0xFF292D3A) else Color(0xFFEAE5F0)
    val Cloud: Color @Composable get() = if (isDark) Color(0xFF242733) else Color(0xFFFFFFFF)
    val OpalCream: Color @Composable get() = if (isDark) Color(0xFF3A3037) else Color(0xFFFFF4EC)
    val OpalRose: Color @Composable get() = if (isDark) Color(0xFF422C3D) else Color(0xFFF4DCEB)
    val OpalLavender: Color @Composable get() = if (isDark) Color(0xFF302B43) else Color(0xFFE7E0F7)
    val OpalCyan: Color @Composable get() = if (isDark) Color(0xFF243A43) else Color(0xFFDDF2F3)
    val OpalPearl: Color @Composable get() = if (isDark) Color(0xFF20232E) else Color(0xFFFFFBFE)

    val Ink: Color @Composable get() = if (isDark) Color(0xFFF1F0F5) else Color(0xFF17283B)
    val InkSecondary: Color @Composable get() = if (isDark) Color(0xFFC0C4D1) else Color(0xFF52677C)
    val InkMuted: Color @Composable get() = if (isDark) Color(0xFFA7AFBF) else Color(0xFF53687C)

    // Blue remains the identity accent; the deeper text/edge blue is lifted for dark surfaces.
    val CoreBlue: Color = Color(0xFF2067D6)
    val CoreBlueDeep: Color @Composable get() = if (isDark) Color(0xFF9CC6FF) else Color(0xFF174DB8)
    val CoreCyan: Color @Composable get() = if (isDark) Color(0xFF6BCBE1) else Color(0xFF63D8F2)
    val CoreIce: Color @Composable get() = if (isDark) Color(0xFF9BD9ED) else Color(0xFFBDEEFF)

    // Milky translucent fills retain the soft opalescent character in both schemes.
    val GlassWhite: Color @Composable get() = if (isDark) Color(0xE82A2E39) else Color(0xE8FFFCFD)
    val GlassMilky: Color @Composable get() = if (isDark) Color(0xEA282C37) else Color(0xEAFBF8FA)
    val GlassPearl: Color @Composable get() = if (isDark) Color(0xD9343040) else Color(0xD9FFF6FB)
    val GlassBlue: Color @Composable get() = if (isDark) Color(0xCF2D3D50) else Color(0xCFEAF4FC)
    val GlassEdge: Color @Composable get() = if (isDark) Color(0xA0E6ECF7) else Color(0xDFFFFFFF)
    val GlassEdgeCool: Color @Composable get() = if (isDark) Color(0x8C90A9C7) else Color(0x8CC4BBD7)

    val Success: Color @Composable get() = if (isDark) Color(0xFF76DAB7) else Color(0xFF167A63)
    val SuccessSurface: Color @Composable get() = if (isDark) Color(0xFF233B36) else Color(0xFFE7F5F0)
    val Warning: Color @Composable get() = if (isDark) Color(0xFFFFCF78) else Color(0xFF98600D)
    val WarningSurface: Color @Composable get() = if (isDark) Color(0xFF3C3426) else Color(0xFFFFF4DB)
    val Danger: Color @Composable get() = if (isDark) Color(0xFFFF9CA5) else Color(0xFFB83B48)
    val DangerSurface: Color @Composable get() = if (isDark) Color(0xFF422A32) else Color(0xFFFFECEE)
    val FocusRing: Color @Composable get() = if (isDark) Color(0xFF9CC6FF) else Color(0xFF2067D6)
}

enum class FolioVaultWindowWidthClass { COMPACT, MEDIUM, EXPANDED }

fun classifyFolioVaultWindowWidth(width: Dp): FolioVaultWindowWidthClass =
    when {
        width < 600.dp -> FolioVaultWindowWidthClass.COMPACT
        width < 840.dp -> FolioVaultWindowWidthClass.MEDIUM
        else -> FolioVaultWindowWidthClass.EXPANDED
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


@Composable
private fun folioVaultColorScheme(darkTheme: Boolean) = if (darkTheme) {
    darkColorScheme(
        primary = FolioVaultPalette.CoreBlueDeep,
        onPrimary = Color(0xFF0C1E37),
        primaryContainer = Color(0xFF243B5F),
        onPrimaryContainer = Color(0xFFD5E5FF),
        secondary = FolioVaultPalette.InkSecondary,
        onSecondary = Color(0xFF151923),
        secondaryContainer = FolioVaultPalette.Mist,
        onSecondaryContainer = FolioVaultPalette.Ink,
        tertiary = FolioVaultPalette.CoreCyan,
        onTertiary = Color(0xFF10232B),
        background = FolioVaultPalette.Atmosphere,
        onBackground = FolioVaultPalette.Ink,
        surface = FolioVaultPalette.Cloud,
        onSurface = FolioVaultPalette.Ink,
        surfaceVariant = FolioVaultPalette.Mist,
        onSurfaceVariant = FolioVaultPalette.InkSecondary,
        outline = Color(0xFF697386),
        outlineVariant = Color(0xFF454B5A),
        error = FolioVaultPalette.Danger,
        onError = Color(0xFF381018),
        errorContainer = FolioVaultPalette.DangerSurface,
        onErrorContainer = FolioVaultPalette.Danger,
    )
} else {
    lightColorScheme(
        primary = FolioVaultPalette.CoreBlue,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCEBFF),
        onPrimaryContainer = FolioVaultPalette.CoreBlueDeep,
        secondary = Color(0xFF4D687F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE5EEF6),
        onSecondaryContainer = FolioVaultPalette.Ink,
        tertiary = FolioVaultPalette.CoreCyan,
        onTertiary = FolioVaultPalette.Ink,
        background = FolioVaultPalette.Atmosphere,
        onBackground = FolioVaultPalette.Ink,
        surface = Color.White,
        onSurface = FolioVaultPalette.Ink,
        surfaceVariant = FolioVaultPalette.Mist,
        onSurfaceVariant = FolioVaultPalette.InkSecondary,
        outline = Color(0xFFBDCCD9),
        outlineVariant = Color(0xFFD9E3EC),
        error = FolioVaultPalette.Danger,
        onError = Color.White,
        errorContainer = FolioVaultPalette.DangerSurface,
        onErrorContainer = FolioVaultPalette.Danger,
    )
}


private val FolioVaultUiFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
)
private val FolioVaultEditorialFont = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
)
private val FolioVaultMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
)

private val FolioVaultTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FolioVaultEditorialFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FolioVaultEditorialFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 29.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.25).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FolioVaultUiFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 27.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FolioVaultUiFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 23.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FolioVaultUiFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FolioVaultUiFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FolioVaultUiFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FolioVaultUiFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.15.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FolioVaultMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun FolioVaultLightGlassTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalFolioVaultDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = folioVaultColorScheme(darkTheme),
            typography = FolioVaultTypography,
            shapes = Shapes(
                small = RoundedCornerShape(10.dp),
                medium = FolioVaultShape.control,
                large = FolioVaultShape.card,
                extraLarge = FolioVaultShape.panel,
            ),
            content = content,
        )
    }
}

/**
 * A bounded translucent content surface. Dense text and forms should use
 * a highly tinted fill rather than stacking multiple glass layers.
 */
@Composable
fun FolioVaultGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = FolioVaultShape.card,
    fill: Color = FolioVaultPalette.GlassMilky,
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
                        FolioVaultPalette.GlassPearl.copy(alpha = fill.alpha * 0.94f),
                        FolioVaultPalette.OpalRose.copy(alpha = fill.alpha * 0.20f),
                        FolioVaultPalette.OpalLavender.copy(alpha = fill.alpha * 0.18f),
                        FolioVaultPalette.OpalCyan.copy(alpha = fill.alpha * 0.20f),
                        FolioVaultPalette.OpalCream.copy(alpha = fill.alpha * 0.16f),
                        FolioVaultPalette.GlassMilky.copy(alpha = fill.alpha * 0.98f),
                    ),
                ),
            )
            .border(BorderStroke(1.dp, edge), shape),
        content = content,
    )
}

@Composable
fun FolioVaultAtmosphere(
    modifier: Modifier = Modifier,
    scene: FolioVaultAtmosphereScene = FolioVaultAtmosphereScene.MISTY_FOREST,
    photoOpacity: Float = 0.12f,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to FolioVaultPalette.OpalPearl,
                        0.34f to FolioVaultPalette.Atmosphere,
                        0.72f to FolioVaultPalette.OpalCream,
                        1.0f to FolioVaultPalette.AtmosphereHigh,
                    ),
                ),
            ),
    ) {
        // Decorative nature photography is loaded from the photographer's public Unsplash CDN URL.
        // No app data, document identifiers, or user content are included in these image requests.
        // The gradient below remains the offline fallback if the image is unavailable.
        AsyncImage(
            model = when (scene) {
                FolioVaultAtmosphereScene.MISTY_FOREST -> FOLIOVAULT_MISTY_FOREST_URL
                FolioVaultAtmosphereScene.ALPINE_LAKE -> FOLIOVAULT_ALPINE_LAKE_URL
            },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .alpha(photoOpacity.coerceIn(0f, 0.55f)),
        )
        // A light opal veil keeps the photographic scene atmospheric rather than wallpaper-like.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0x48FFFCFE),
                            Color(0x22F3EAF2),
                            Color(0x35FFFFFF),
                        ),
                    ),
                ),
        )
        // Small optical details remain behind all information-dense surfaces.
        Canvas(Modifier.fillMaxSize()) {
            val distantRidge = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, size.height * 0.70f)
                lineTo(size.width * 0.17f, size.height * 0.57f)
                lineTo(size.width * 0.31f, size.height * 0.66f)
                lineTo(size.width * 0.52f, size.height * 0.49f)
                lineTo(size.width * 0.68f, size.height * 0.65f)
                lineTo(size.width * 0.84f, size.height * 0.54f)
                lineTo(size.width, size.height * 0.68f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(distantRidge, Color(0x075C91B8))

            val nearRidge = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, size.height * 0.79f)
                lineTo(size.width * 0.21f, size.height * 0.69f)
                lineTo(size.width * 0.42f, size.height * 0.78f)
                lineTo(size.width * 0.66f, size.height * 0.67f)
                lineTo(size.width * 0.82f, size.height * 0.76f)
                lineTo(size.width, size.height * 0.70f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(nearRidge, Color(0x06FFFFFF))

            drawOval(
                color = Color(0x10FFFFFF),
                topLeft = Offset(size.width * 0.08f, size.height * 0.73f),
                size = Size(size.width * 0.82f, size.height * 0.10f),
            )
            drawLine(
                color = Color(0x1AFFFFFF),
                start = Offset(size.width * 0.08f, size.height * 0.84f),
                end = Offset(size.width * 0.94f, size.height * 0.84f),
                strokeWidth = 1.dp.toPx(),
            )
            // Restrained liquid-glass ribbon: a single soft highlight remains behind all content.
            val glassRibbon = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.03f, size.height * 0.88f)
                cubicTo(
                    size.width * 0.25f, size.height * 0.77f,
                    size.width * 0.40f, size.height * 0.97f,
                    size.width * 0.63f, size.height * 0.84f,
                )
                cubicTo(
                    size.width * 0.78f, size.height * 0.76f,
                    size.width * 0.90f, size.height * 0.91f,
                    size.width * 1.04f, size.height * 0.79f,
                )
            }
            drawPath(
                path = glassRibbon,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x1FFFFFFF),
                        Color(0x1CE2C9E3),
                        Color(0x20B9E6E8),
                        Color(0x27FFFFFF),
                    ),
                    start = Offset(0f, size.height * 0.80f),
                    end = Offset(size.width, size.height * 0.91f),
                ),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
            )

            // Small refractive water drops sit near the edges; low opacity keeps text and controls clear.
            fun drawGlassDrop(x: Float, y: Float, radiusDp: Float) {
                val radius = radiusDp.dp.toPx()
                val center = Offset(size.width * x, size.height * y)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x66FFFFFF),
                            Color(0x23E4CDE5),
                            Color(0x0CFFFFFF),
                            Color.Transparent,
                        ),
                        center = center - Offset(radius * 0.24f, radius * 0.28f),
                        radius = radius * 1.25f,
                    ),
                    radius = radius,
                    center = center,
                )
                drawCircle(
                    color = Color(0x55FFFFFF),
                    radius = radius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8.dp.toPx()),
                )
                drawLine(
                    color = Color(0x70FFFFFF),
                    start = center + Offset(-radius * 0.28f, -radius * 0.40f),
                    end = center + Offset(radius * 0.12f, -radius * 0.48f),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
            drawGlassDrop(0.10f, 0.23f, 8f)
            drawGlassDrop(0.89f, 0.19f, 13f)
            drawGlassDrop(0.94f, 0.49f, 6f)
            drawGlassDrop(0.16f, 0.58f, 5f)
        }
        content()
    }
}
