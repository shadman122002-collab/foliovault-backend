package com.example.ui.experience.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter

enum class FolioAtmosphereScene {
    WELCOME,
    WORKSPACE,
    QUIET,
}

/**
 * G0 atmospheric base. The photo is decorative, static and public; the native pearl
 * gradient remains underneath so the screen remains coherent when the image is offline.
 * Do not place dense information directly on the photo or use this layer in G4 reading.
 */
@Composable
fun FolioVaultAtmosphere(
    scene: FolioAtmosphereScene,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val photo = when (scene) {
        FolioAtmosphereScene.WELCOME ->
            "https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82"
        FolioAtmosphereScene.WORKSPACE ->
            "https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82"
        FolioAtmosphereScene.QUIET -> null
    }
    val photoAlpha = when (scene) {
        FolioAtmosphereScene.WELCOME -> 0.38f
        FolioAtmosphereScene.WORKSPACE -> 0.16f
        FolioAtmosphereScene.QUIET -> 0f
    }

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FolioExperienceColors.CanvasPearl,
                        FolioExperienceColors.CanvasCool,
                        FolioExperienceColors.OpalCyan.copy(alpha = 0.45f),
                    ),
                ),
            ),
    ) {
        if (photo != null) {
            Image(
                painter = rememberAsyncImagePainter(model = photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = photoAlpha },
            )
        }

        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.48f),
                            FolioExperienceColors.CanvasPearl.copy(alpha = 0.76f),
                            FolioExperienceColors.CanvasPearl.copy(alpha = 0.90f),
                        ),
                    ),
                ),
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
