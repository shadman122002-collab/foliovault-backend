package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.CubeNode
import io.github.sceneview.CylinderNode
import io.github.sceneview.SphereNode
import io.github.sceneview.TorusNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size

/**
 * Procedural, source-led 3D digital vault portal.
 *
 * The composition deliberately avoids the traditional bank-safe wheel/hinge silhouette:
 * it uses a pearl-titanium architectural frame, an iris of translucent segmented panels,
 * and a luminous crystalline security core. The scene is decorative; authorization is
 * exclusively decided by the existing Owner/Recipient ViewModels and server.
 */
@Composable
fun FolioDigitalVault3D(
    modifier: Modifier = Modifier,
    cameraApproach: Float,
    openingProgress: Float,
) {
    val engine = rememberEngine()
    val cameraNode = rememberCameraNode(engine) {
        position = Position(x = 0f, y = 0.05f, z = 7.2f)
    }
    SideEffect {
        val distance = 7.2f - (2.25f * cameraApproach.coerceIn(0f, 1f))
        cameraNode.position = Position(x = 0f, y = 0.05f, z = distance)
    }

    SceneView(
        modifier = modifier,
        surfaceType = SurfaceType.TextureSurface,
        engine = engine,
        isOpaque = false,
        frameRatePolicy = FrameRatePolicy.OnDemand(),
        cameraNode = cameraNode,
        cameraManipulator = null,
        autoCenterContent = false,
        autoFitContent = false,
    ) {
        val pearl = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.82f, 0.90f, 0.93f, 1f),
                metallic = 0.42f,
                roughness = 0.24f,
                reflectance = 0.72f,
            )
        }
        val pearlLight = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.96f, 0.98f, 0.98f, 1f),
                metallic = 0.18f,
                roughness = 0.18f,
                reflectance = 0.82f,
            )
        }
        val glass = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.46f, 0.78f, 0.88f, 0.34f),
                metallic = 0.12f,
                roughness = 0.10f,
                reflectance = 0.88f,
            )
        }
        val cyan = remember(materialLoader) {
            materialLoader.createUnlitColorInstance(Color(0.30f, 0.83f, 0.98f, 0.95f))
        }
        val coreMaterial = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.16f, 0.48f, 0.68f, 1f),
                metallic = 0.58f,
                roughness = 0.16f,
                reflectance = 0.9f,
            )
        }
        val warmLight = remember(materialLoader) {
            materialLoader.createUnlitColorInstance(Color(1f, 0.78f, 0.46f, 0.96f))
        }

        val p = openingProgress.coerceIn(0f, 1f)
        val spread = 0.78f * p
        val twist = 18f * p

        // Floating architectural frame and precision structural rails.
        CubeNode(size = Size(0.18f, 3.20f, 0.32f), position = Position(-1.48f, 0f, 0f), materialInstance = pearl)
        CubeNode(size = Size(0.18f, 3.20f, 0.32f), position = Position(1.48f, 0f, 0f), materialInstance = pearl)
        CubeNode(size = Size(3.05f, 0.18f, 0.32f), position = Position(0f, 1.50f, 0f), materialInstance = pearlLight)
        CubeNode(size = Size(3.05f, 0.18f, 0.32f), position = Position(0f, -1.50f, 0f), materialInstance = pearlLight)
        CubeNode(size = Size(2.55f, 0.045f, 0.12f), position = Position(0f, -1.72f, 0.10f), materialInstance = cyan)

        // Layered optical aperture: thin concentric rings, not a mechanical wheel.
        TorusNode(majorRadius = 1.22f, minorRadius = 0.065f, position = Position(0f, 0f, 0.18f), materialInstance = pearlLight)
        TorusNode(majorRadius = 1.08f, minorRadius = 0.024f, position = Position(0f, 0f, 0.28f), materialInstance = cyan)
        TorusNode(majorRadius = 0.90f, minorRadius = 0.018f, position = Position(0f, 0f, 0.30f), materialInstance = glass)
        TorusNode(majorRadius = 0.68f, minorRadius = 0.014f, position = Position(0f, 0f, 0.32f), materialInstance = cyan)

        // Segmented glass iris. Each quadrant slides and rotates away from the centre.
        CubeNode(
            size = Size(0.72f, 0.72f, 0.075f),
            position = Position(-0.39f - spread, 0.39f + spread, 0.42f),
            rotation = Rotation(z = -twist),
            materialInstance = glass,
        )
        CubeNode(
            size = Size(0.72f, 0.72f, 0.075f),
            position = Position(0.39f + spread, 0.39f + spread, 0.42f),
            rotation = Rotation(z = twist),
            materialInstance = glass,
        )
        CubeNode(
            size = Size(0.72f, 0.72f, 0.075f),
            position = Position(-0.39f - spread, -0.39f - spread, 0.42f),
            rotation = Rotation(z = twist),
            materialInstance = glass,
        )
        CubeNode(
            size = Size(0.72f, 0.72f, 0.075f),
            position = Position(0.39f + spread, -0.39f - spread, 0.42f),
            rotation = Rotation(z = -twist),
            materialInstance = glass,
        )

        // Inner security core, revealed only as the actual application authorizes entry.
        CubeNode(
            size = Size(0.72f, 0.72f, 0.72f),
            position = Position(0f, 0f, -0.16f),
            rotation = Rotation(x = 24f, y = 34f, z = 42f),
            materialInstance = coreMaterial,
        )
        TorusNode(majorRadius = 0.48f, minorRadius = 0.026f, position = Position(0f, 0f, -0.02f), rotation = Rotation(x = 56f, y = 0f, z = 0f), materialInstance = cyan)
        TorusNode(majorRadius = 0.40f, minorRadius = 0.018f, position = Position(0f, 0f, -0.01f), rotation = Rotation(x = 0f, y = 54f, z = 18f), materialInstance = pearlLight)
        SphereNode(radius = 0.15f, position = Position(0f, 0f, 0.42f), materialInstance = warmLight)
        SphereNode(radius = 0.24f, position = Position(0f, 0f, 0.36f), materialInstance = glass)

        // Fine data conduits around the chamber perimeter.
        for (index in 0 until 8) {
            val angle = index * 45f
            val radians = Math.toRadians(angle.toDouble())
            val x = (1.03 * kotlin.math.cos(radians)).toFloat()
            val y = (1.03 * kotlin.math.sin(radians)).toFloat()
            CylinderNode(
                radius = 0.018f,
                height = 0.22f,
                position = Position(x, y, 0.32f),
                rotation = Rotation(z = angle),
                materialInstance = if (index % 2 == 0) cyan else pearlLight,
            )
        }

        // A slim illuminated threshold gives the chamber a grounded architectural base.
        CubeNode(size = Size(2.15f, 0.055f, 0.52f), position = Position(0f, -1.86f, -0.02f), materialInstance = pearl)
        CubeNode(size = Size(1.55f, 0.025f, 0.08f), position = Position(0f, -1.82f, 0.28f), materialInstance = warmLight)
    }
}
