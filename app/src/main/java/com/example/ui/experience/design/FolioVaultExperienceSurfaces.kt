package com.example.ui.experience.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

enum class FolioAtmosphereScene {
    WELCOME,
    WORKSPACE,
    QUIET,
}

/**
 * Per-destination visual identity. Each page receives its own atmosphere and
 * glass accent while sharing the same light-only FolioVault material grammar.
 */
enum class FolioExperiencePageTheme {
    CONNECTION,
    WELCOME,
    OWNER_ACCESS,
    OWNER_AUTHORIZATION_REVEAL,
    OWNER_OVERVIEW,
    OWNER_DOCUMENTS,
    OWNER_DOCUMENT_DETAIL,
    OWNER_UPLOAD,
    OWNER_DEVICES,
    OWNER_SECURITY,
    OWNER_PROFILE,
    OWNER_ACTIVITY,
    OWNER_MESSAGES,
    RECIPIENT_ACCESS,
    RECIPIENT_AUTHORIZATION_REVEAL,
    RECIPIENT_PREPARATION,
    RECIPIENT_HOME,
    RECIPIENT_LIBRARY,
    RECIPIENT_DOCUMENT,
    RECIPIENT_DEVICES,
    RECIPIENT_ACTIVITY,
    RECIPIENT_MESSAGES,
    READER,
}

val LocalFolioExperiencePageTheme = staticCompositionLocalOf {
    FolioExperiencePageTheme.WELCOME
}

private fun pageGlassAccent(theme: FolioExperiencePageTheme): Color = when (theme) {
    FolioExperiencePageTheme.CONNECTION -> Color(0xFF8BC9E5)
    FolioExperiencePageTheme.WELCOME -> Color(0xFF9ADCE7)
    FolioExperiencePageTheme.OWNER_ACCESS -> Color(0xFFE7C6D6)
    FolioExperiencePageTheme.OWNER_AUTHORIZATION_REVEAL -> Color(0xFFD6B46F)
    FolioExperiencePageTheme.OWNER_OVERVIEW -> Color(0xFF83A98C)
    FolioExperiencePageTheme.OWNER_DOCUMENTS -> Color(0xFF9BB68C)
    FolioExperiencePageTheme.OWNER_DOCUMENT_DETAIL -> Color(0xFF88A47F)
    FolioExperiencePageTheme.OWNER_UPLOAD -> Color(0xFF8FC8D8)
    FolioExperiencePageTheme.OWNER_DEVICES -> Color(0xFF8BC0DD)
    FolioExperiencePageTheme.OWNER_SECURITY -> Color(0xFFA4B5D1)
    FolioExperiencePageTheme.OWNER_PROFILE -> Color(0xFFD9AFC6)
    FolioExperiencePageTheme.OWNER_ACTIVITY -> Color(0xFFD8BC8D)
    FolioExperiencePageTheme.OWNER_MESSAGES -> Color(0xFFB7A9D7)
    FolioExperiencePageTheme.RECIPIENT_ACCESS -> Color(0xFFD7B8D0)
    FolioExperiencePageTheme.RECIPIENT_AUTHORIZATION_REVEAL -> Color(0xFFD5B49B)
    FolioExperiencePageTheme.RECIPIENT_PREPARATION -> Color(0xFF8CC7DC)
    FolioExperiencePageTheme.RECIPIENT_HOME -> Color(0xFF9BC4A5)
    FolioExperiencePageTheme.RECIPIENT_LIBRARY -> Color(0xFFB0C99C)
    FolioExperiencePageTheme.RECIPIENT_DOCUMENT -> Color(0xFF9CC9DC)
    FolioExperiencePageTheme.RECIPIENT_DEVICES -> Color(0xFFA5C6D9)
    FolioExperiencePageTheme.RECIPIENT_ACTIVITY -> Color(0xFFDCC39B)
    FolioExperiencePageTheme.RECIPIENT_MESSAGES -> Color(0xFFC1B8DE)
    FolioExperiencePageTheme.READER -> Color(0xFFB9C6CC)
}

/**
 * G0 atmosphere veil. The root owns the native gradient and the single bounded,
 * RAM-only nature-photo layer; this surface adds only the translucent glaze.
 * Dense information stays on G3/G4 surfaces rather than directly on the photograph.
 */
@Composable
fun FolioVaultAtmosphere(
    scene: FolioAtmosphereScene,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val glaze = when (scene) {
        FolioAtmosphereScene.WELCOME -> listOf(
            FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.30f),
            FolioExperienceColors.CanvasPearl.copy(alpha = 0.52f),
            FolioExperienceColors.CanvasPearl.copy(alpha = 0.72f),
        )
        FolioAtmosphereScene.WORKSPACE -> listOf(
            FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.40f),
            FolioExperienceColors.CanvasPearl.copy(alpha = 0.66f),
            FolioExperienceColors.CanvasPearl.copy(alpha = 0.82f),
        )
        FolioAtmosphereScene.QUIET -> listOf(
            FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.48f),
            FolioExperienceColors.CanvasPearl.copy(alpha = 0.76f),
            FolioExperienceColors.CanvasPearl.copy(alpha = 0.90f),
        )
    }

    Box(modifier = modifier) {
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(colors = glaze)),
        )
        content()
    }
}

/**
 * Opalescent gradient veil composed ABOVE the natural photograph.
 *
 * The background gradient remains underneath the photograph; this second, restrained
 * spectral pass makes the landscape and pearl/rose/lilac/cyan atmosphere read as one
 * material composition. It is intentionally a static, low-cost draw pass.
 */
@Composable
fun FolioVaultAtmosphereGradient(
    modifier: Modifier = Modifier,
    strength: Float = 1f,
    pageTheme: FolioExperiencePageTheme = LocalFolioExperiencePageTheme.current,
) {
    val (accentA, accentB, accentC) = when (pageTheme) {
        FolioExperiencePageTheme.CONNECTION -> Triple(Color(0xFF8EC9E7), Color(0xFFB8DCEB), Color(0xFFDCEAF0))
        FolioExperiencePageTheme.WELCOME -> Triple(Color(0xFFD7E4D4), Color(0xFFB9D4C2), Color(0xFFE8D5E0))
        FolioExperiencePageTheme.OWNER_ACCESS -> Triple(Color(0xFFE8CFDC), Color(0xFFD8D4EB), Color(0xFFB7E1E7))
        FolioExperiencePageTheme.OWNER_AUTHORIZATION_REVEAL -> Triple(Color(0xFFE8D8B7), Color(0xFFF0E5CF), Color(0xFFD7C5A4))
        FolioExperiencePageTheme.OWNER_OVERVIEW -> Triple(Color(0xFFB8D1B7), Color(0xFFD9E5D5), Color(0xFFA8C9BE))
        FolioExperiencePageTheme.OWNER_DOCUMENTS -> Triple(Color(0xFFC2D7B9), Color(0xFFE1EAD8), Color(0xFFB4D3C9))
        FolioExperiencePageTheme.OWNER_DOCUMENT_DETAIL -> Triple(Color(0xFFB8D0B1), Color(0xFFDDE8D7), Color(0xFFAED0C4))
        FolioExperiencePageTheme.OWNER_UPLOAD -> Triple(Color(0xFFAED6E5), Color(0xFFD5E8EF), Color(0xFFBFDDE4))
        FolioExperiencePageTheme.OWNER_DEVICES -> Triple(Color(0xFFB7D3E5), Color(0xFFDCE8F0), Color(0xFFB8CBDD))
        FolioExperiencePageTheme.OWNER_SECURITY -> Triple(Color(0xFFC4CEE3), Color(0xFFE1E5EF), Color(0xFFB8D3DE))
        FolioExperiencePageTheme.OWNER_PROFILE -> Triple(Color(0xFFE8C9D8), Color(0xFFD9D0EA), Color(0xFFC5E0E7))
        FolioExperiencePageTheme.OWNER_ACTIVITY -> Triple(Color(0xFFE8D9BD), Color(0xFFE9D4DA), Color(0xFFD4E3DF))
        FolioExperiencePageTheme.OWNER_MESSAGES -> Triple(Color(0xFFD1C9E8), Color(0xFFE5D8E7), Color(0xFFBBDDE4))
        FolioExperiencePageTheme.RECIPIENT_ACCESS -> Triple(Color(0xFFE9D8E5), Color(0xFFE2D9EC), Color(0xFFC8E0E5))
        FolioExperiencePageTheme.RECIPIENT_AUTHORIZATION_REVEAL -> Triple(Color(0xFFEAD9CB), Color(0xFFE8DFD6), Color(0xFFD2DCE0))
        FolioExperiencePageTheme.RECIPIENT_PREPARATION -> Triple(Color(0xFFB7D6E5), Color(0xFFDDEAF0), Color(0xFFBED8E4))
        FolioExperiencePageTheme.RECIPIENT_HOME -> Triple(Color(0xFFB9D8C0), Color(0xFFDDE9DA), Color(0xFFB9DDE0))
        FolioExperiencePageTheme.RECIPIENT_LIBRARY -> Triple(Color(0xFFC8DDBB), Color(0xFFE5EBDD), Color(0xFFBBD8CE))
        FolioExperiencePageTheme.RECIPIENT_DOCUMENT -> Triple(Color(0xFFB7D6E5), Color(0xFFDDEAF0), Color(0xFFBED8E4))
        FolioExperiencePageTheme.RECIPIENT_DEVICES -> Triple(Color(0xFFC1D9E7), Color(0xFFE2EBF1), Color(0xFFC7D6E4))
        FolioExperiencePageTheme.RECIPIENT_ACTIVITY -> Triple(Color(0xFFE8DCC4), Color(0xFFEAD9E0), Color(0xFFD5E4DE))
        FolioExperiencePageTheme.RECIPIENT_MESSAGES -> Triple(Color(0xFFD7D0EA), Color(0xFFE8DDEA), Color(0xFFBFDDE5))
        FolioExperiencePageTheme.READER -> Triple(Color(0xFFE8ECEB), Color(0xFFE8ECEB), Color(0xFFE8ECEB))
    }
    Canvas(modifier) {
        val alpha = strength.coerceIn(0f, 1f)
        val far = size.maxDimension
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.07f * alpha),
                    accentA.copy(alpha = 0.13f * alpha),
                    accentB.copy(alpha = 0.10f * alpha),
                    accentC.copy(alpha = 0.14f * alpha),
                    Color.White.copy(alpha = 0.06f * alpha),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentA.copy(alpha = 0.15f * alpha),
                    accentB.copy(alpha = 0.075f * alpha),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.82f, size.height * 0.18f),
                radius = far * 0.78f,
            ),
            radius = far * 0.78f,
            center = Offset(size.width * 0.82f, size.height * 0.18f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentC.copy(alpha = 0.13f * alpha),
                    accentB.copy(alpha = 0.065f * alpha),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.12f, size.height * 0.88f),
                radius = far * 0.84f,
            ),
            radius = far * 0.84f,
            center = Offset(size.width * 0.12f, size.height * 0.88f),
        )
    }
}

/**
 * G1 signature functional glass: a bounded porcelain/frosted-acrylic control surface.
 * A restrained static sheen and directional edge highlight create material depth without
 * claiming true backdrop blur or physically simulated 2D refraction.
 */
@Composable
fun FolioG1SignatureSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val accent = pageGlassAccent(LocalFolioExperiencePageTheme.current)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
        color = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.72f),
        contentColor = FolioExperienceColors.InkPrimary,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    accent.copy(alpha = 0.72f),
                    accent.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.84f),
                ),
            ),
        ),
        tonalElevation = 1.dp,
        shadowElevation = FolioExperienceElevation.Glass,
    ) {
        Box {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.20f),
                                0.38f to Color.White.copy(alpha = 0.04f),
                                1.0f to accent.copy(alpha = 0.11f),
                            ),
                        ),
                    ),
            )
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * G2 transient soft acrylic. Keep it bounded to short-lived dialogs and menus.
 * Its lighter top sheen and edge gradient remain static; the native dialog scrim
 * supplies separation from the underlying workspace.
 */
@Composable
fun FolioG2TransientSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val accent = pageGlassAccent(LocalFolioExperiencePageTheme.current)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FolioExperienceCorners.ContentPanel),
        color = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.94f),
        contentColor = FolioExperienceColors.InkPrimary,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    accent.copy(alpha = 0.58f),
                    Color.White.copy(alpha = 0.90f),
                ),
            ),
        ),
        tonalElevation = 2.dp,
        shadowElevation = FolioExperienceElevation.Transient,
    ) {
        Box {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent,
                                accent.copy(alpha = 0.045f),
                            ),
                        ),
                    ),
            )
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

/** G3 durable content surface. Keep rows, metadata, forms, messages and status opaque. */
@Composable
fun FolioG3ContentSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FolioExperienceCorners.ContentPanel),
        color = FolioExperienceColors.SurfacePorcelain,
        contentColor = FolioExperienceColors.InkPrimary,
        border = BorderStroke(1.dp, FolioExperienceColors.LineSoft),
        tonalElevation = FolioExperienceElevation.Content,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** G4 matte reader region. The PDF page itself is rendered as an unmodified image above it. */
@Composable
fun FolioG4ReadingCanvas(
    modifier: Modifier = Modifier,
    backgroundColor: Color = FolioExperienceColors.ReaderCanvas,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.background(backgroundColor),
        content = content,
    )
}

/** A content-first column with no imposed height, so large text and the IME can reflow. */
@Composable
fun FolioExperienceScrollableContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = FolioExperienceSpace.CompactPageGutter,
        vertical = FolioExperienceSpace.Lg,
    ),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        content = content,
    )
}


/**
 * A restrained water-drop/lens finish for non-Reader ambient scenes, whether the
 * G0 base is authentic scenery or the quiet pearl/opal gradient fallback.
 * It is a static highlight layer: no blur is faked, no content is intercepted,
 * and dense information surfaces remain responsible for their own contrast.
 */
@Composable
fun FolioVaultAtmosphereDetails(
    modifier: Modifier = Modifier,
) {
    val opalCyan = FolioExperienceColors.OpalCyan
    Canvas(modifier = modifier) {
        val span = size.minDimension
        val droplets = listOf(
            Triple(Offset(size.width * 0.14f, size.height * 0.24f), span * 0.105f, 0.72f),
            Triple(Offset(size.width * 0.84f, size.height * 0.18f), span * 0.072f, 0.52f),
            Triple(Offset(size.width * 0.78f, size.height * 0.78f), span * 0.12f, 0.42f),
        )
        droplets.forEach { (center, radius, strength) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f * strength),
                        Color.White.copy(alpha = 0.055f * strength),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
            drawArc(
                color = Color.White.copy(alpha = 0.24f * strength),
                startAngle = 205f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
                size = Size(radius * 1.64f, radius * 1.64f),
                style = Stroke(width = (span * 0.0018f).coerceAtLeast(0.7f)),
            )
            drawArc(
                color = opalCyan.copy(alpha = 0.11f * strength),
                startAngle = 24f,
                sweepAngle = 76f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
                size = Size(radius * 1.64f, radius * 1.64f),
                style = Stroke(width = (span * 0.0014f).coerceAtLeast(0.6f)),
            )
        }
    }
}
