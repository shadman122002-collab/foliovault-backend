package com.example.ui.experience.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class FolioAtmosphereScene {
    WELCOME,
    WORKSPACE,
    QUIET,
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
 * G1 signature functional glass: a bounded control/identity surface with a milky tint.
 * This is translucent layered UI, not a claim of live backdrop blur.
 */
@Composable
fun FolioG1SignatureSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
        color = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.84f),
        contentColor = FolioExperienceColors.InkPrimary,
        border = BorderStroke(1.dp, FolioExperienceColors.GlassEdge),
        tonalElevation = 1.dp,
        shadowElevation = FolioExperienceElevation.Glass,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** G2 transient soft acrylic. Keep this bounded and use it for short-lived actions only. */
@Composable
fun FolioG2TransientSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FolioExperienceCorners.ContentPanel),
        color = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.93f),
        contentColor = FolioExperienceColors.InkPrimary,
        border = BorderStroke(1.dp, FolioExperienceColors.GlassEdge),
        tonalElevation = 2.dp,
        shadowElevation = FolioExperienceElevation.Transient,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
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
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.background(FolioExperienceColors.ReaderCanvas),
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
