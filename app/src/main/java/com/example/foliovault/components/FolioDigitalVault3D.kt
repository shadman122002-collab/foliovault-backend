package com.example.foliovault.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.foliovault.design.rememberSystemAnimationsEnabled
import com.google.android.filament.LightManager
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.math.colorOf
import io.github.sceneview.math.toLinearSpace

@Composable
private fun rememberScenePosition(x: Float, y: Float, z: Float): Position =
    remember(x, y, z) { Position(x, y, z) }

@Composable
private fun rememberSceneRotation(
    x: Float = 0f,
    y: Float = 0f,
    z: Float = 0f,
): Rotation = remember(x, y, z) { Rotation(x = x, y = y, z = z) }

@Composable
private fun rememberSceneSize(x: Float, y: Float, z: Float): Size =
    remember(x, y, z) { Size(x, y, z) }

/**
 * Procedural 3D cyber-forensic vault, rebuilt from the supplied vault-entry references.
 *
 * The outer chamber remains pearl/opal glass; a satin-titanium radial lock door swings
 * from a left hinge, while the inner segmented iris retracts around the Blue System Core.
 * Cool point lighting defines the architecture; a warm point-light bloom rises only as the
 * server-authorized opening progresses. The scene is presentation only: authorization is
 * exclusively decided by the existing Owner/Recipient ViewModels and backend.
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
        modifier = modifier.semantics {
            contentDescription =
                "FolioVault digital vault illustration. Decorative animation only; authorization is controlled by the verified access flow."
        },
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
        val pearlShell = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.93f, 0.97f, 1f, 0.18f),
                metallic = 0.24f,
                roughness = 0.17f,
                reflectance = 0.92f,
            )
        }
        val pearlDoor = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.95f, 0.97f, 1f, 0.72f),
                metallic = 0.36f,
                roughness = 0.16f,
                reflectance = 0.92f,
            )
        }
        val doorGlass = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.66f, 0.83f, 0.88f, 0.78f),
                metallic = 0.20f,
                roughness = 0.22f,
                reflectance = 0.78f,
            )
        }
        val roseMetal = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.82f, 0.58f, 0.68f, 1f),
                metallic = 0.78f,
                roughness = 0.20f,
                reflectance = 0.84f,
            )
        }
        val lockTitanium = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.72f, 0.80f, 0.86f, 1f),
                metallic = 0.88f,
                roughness = 0.20f,
                reflectance = 0.90f,
            )
        }
        val cyan = remember(materialLoader) {
            materialLoader.createUnlitColorInstance(Color(0.30f, 0.83f, 0.98f, 0.95f))
        }
        val coreMaterial = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.16f, 0.48f, 0.68f, 0.54f),
                metallic = 0.42f,
                roughness = 0.16f,
                reflectance = 0.9f,
            )
        }
        val coreInner = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0.08f, 0.28f, 0.48f, 0.92f),
                metallic = 0.72f,
                roughness = 0.14f,
                reflectance = 0.94f,
            )
        }
        val warmLight = remember(materialLoader) {
            materialLoader.createUnlitColorInstance(Color(1f, 0.78f, 0.46f, 0.96f))
        }

        val p = openingProgress.coerceIn(0f, 1f)
        val spread = 0.78f * p
        val twist = 18f * p
        val doorSwing = 96f * p

        // Real Filament point lights: the cool fill defines the pearl chamber while
        // the warm core light intensifies with the verified opening animation.
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 3_200f,
            position = rememberScenePosition(-2.0f, 1.7f, 1.8f),
            color = colorOf(Color(0.62f, 0.83f, 1f, 1f)).toLinearSpace(),
        )
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 2_800f + (15_000f * p),
            position = rememberScenePosition(0f, 0.05f, -0.12f),
            color = colorOf(Color(1f, 0.72f, 0.42f, 1f)).toLinearSpace(),
        )

        // Milky-opal enclosure: a translucent frosted shell surrounds the chamber
        // while leaving the radial door, inner core and server bays visible.
        CubeNode(
            size = rememberSceneSize(3.22f, 3.22f, 1.00f),
            position = rememberScenePosition(0f, 0f, -0.55f),
            materialInstance = pearlShell,
        )

        // Floating architectural frame and precision structural rails.
        CubeNode(size = rememberSceneSize(0.18f, 3.20f, 0.32f), position = rememberScenePosition(-1.48f, 0f, 0f), materialInstance = pearl)
        CubeNode(size = rememberSceneSize(0.18f, 3.20f, 0.32f), position = rememberScenePosition(1.48f, 0f, 0f), materialInstance = pearl)
        CubeNode(size = rememberSceneSize(3.05f, 0.18f, 0.32f), position = rememberScenePosition(0f, 1.50f, 0f), materialInstance = pearlLight)
        CubeNode(size = rememberSceneSize(3.05f, 0.18f, 0.32f), position = rememberScenePosition(0f, -1.50f, 0f), materialInstance = pearlLight)
        CubeNode(size = rememberSceneSize(2.55f, 0.045f, 0.12f), position = rememberScenePosition(0f, -1.72f, 0.10f), materialInstance = cyan)

        // Layered architectural depth: nested portal frames recede into the chamber.
        CubeNode(size = rememberSceneSize(2.82f, 3.02f, 0.10f), position = rememberScenePosition(0f, 0f, -0.62f), materialInstance = pearl)
        CubeNode(size = rememberSceneSize(2.56f, 2.76f, 0.08f), position = rememberScenePosition(0f, 0f, -0.88f), materialInstance = pearlLight)
        CubeNode(size = rememberSceneSize(0.055f, 2.86f, 0.12f), position = rememberScenePosition(-1.67f, 0f, -0.38f), materialInstance = cyan)
        CubeNode(size = rememberSceneSize(0.055f, 2.86f, 0.12f), position = rememberScenePosition(1.67f, 0f, -0.38f), materialInstance = cyan)
        CubeNode(size = rememberSceneSize(2.62f, 0.055f, 0.12f), position = rememberScenePosition(0f, 1.60f, -0.38f), materialInstance = pearlLight)
        CubeNode(size = rememberSceneSize(2.62f, 0.055f, 0.12f), position = rememberScenePosition(0f, -1.60f, -0.38f), materialInstance = pearlLight)

        // Precision concentric rings frame the vault door; these are lock/data rings,
        // not an oversized combination wheel. The supplied cinematic entry reference is
        // translated into a modern radial lock assembly with pearl, titanium and cyan.
        TorusNode(majorRadius = 1.22f, minorRadius = 0.065f, position = rememberScenePosition(0f, 0f, 0.18f), materialInstance = pearlLight)
        TorusNode(majorRadius = 1.08f, minorRadius = 0.024f, position = rememberScenePosition(0f, 0f, 0.28f), materialInstance = cyan)
        TorusNode(majorRadius = 0.90f, minorRadius = 0.018f, position = rememberScenePosition(0f, 0f, 0.30f), materialInstance = glass)
        TorusNode(majorRadius = 0.68f, minorRadius = 0.014f, position = rememberScenePosition(0f, 0f, 0.32f), materialInstance = cyan)

        // Hinged milky-opal door. The parent node is the left pivot; the translucent
        // door, pearl/titanium lock rings, keypad and radial pins rotate as one assembly.
        CylinderNode(
            radius = 0.055f,
            height = 2.42f,
            position = rememberScenePosition(-1.10f, 0f, 0.60f),
            materialInstance = pearlLight,
        )
        for (hingeY in listOf(-0.76f, 0f, 0.76f)) {
            CylinderNode(
                radius = 0.095f,
                height = 0.22f,
                position = rememberScenePosition(-1.10f, hingeY, 0.60f),
                materialInstance = roseMetal,
            )
        }
        Node(
            position = rememberScenePosition(-1.10f, 0f, 0.60f),
            rotation = rememberSceneRotation(y = doorSwing),
        ) {
            CylinderNode(
                radius = 1.11f,
                height = 0.14f,
                position = rememberScenePosition(1.10f, 0f, 0f),
                rotation = rememberSceneRotation(x = 90f),
                materialInstance = pearlDoor,
            )
            TorusNode(
                majorRadius = 1.04f,
                minorRadius = 0.055f,
                position = rememberScenePosition(1.10f, 0f, 0.095f),
                materialInstance = pearlLight,
            )
            TorusNode(
                majorRadius = 0.88f,
                minorRadius = 0.025f,
                position = rememberScenePosition(1.10f, 0f, 0.105f),
                rotation = rememberSceneRotation(z = twist * 0.75f),
                materialInstance = cyan,
            )
            TorusNode(
                majorRadius = 0.66f,
                minorRadius = 0.035f,
                position = rememberScenePosition(1.10f, 0f, 0.11f),
                rotation = rememberSceneRotation(z = -twist),
                materialInstance = roseMetal,
            )
            CylinderNode(
                radius = 0.27f,
                height = 0.12f,
                position = rememberScenePosition(1.10f, 0f, 0.12f),
                rotation = rememberSceneRotation(x = 90f),
                materialInstance = lockTitanium,
            )
            TorusNode(
                majorRadius = 0.22f,
                minorRadius = 0.022f,
                position = rememberScenePosition(1.10f, 0f, 0.19f),
                materialInstance = warmLight,
            )
            SphereNode(
                radius = 0.065f + (0.045f * p),
                position = rememberScenePosition(1.10f, 0f, 0.22f),
                materialInstance = warmLight,
            )
            // Small 3x3 authorization keypad detail on the door face; the actual
            // access code remains server-derived text in the full-screen reveal.
            CubeNode(
                size = rememberSceneSize(0.32f, 0.38f, 0.05f),
                position = rememberScenePosition(1.66f, -0.18f, 0.13f),
                materialInstance = lockTitanium,
            )
            for (row in 0 until 3) {
                for (column in 0 until 3) {
                    SphereNode(
                        radius = 0.024f,
                        position = rememberScenePosition(1.56f + (column * 0.10f), -0.08f - (row * 0.10f), 0.19f),
                        materialInstance = if ((row + column) % 3 == 0) cyan else roseMetal,
                    )
                }
            }
            for (index in 0 until 12) {
                val angle = index * 30f
                val radians = Math.toRadians(angle.toDouble())
                val x = 1.10f + (0.96 * kotlin.math.cos(radians)).toFloat()
                val y = (0.96 * kotlin.math.sin(radians)).toFloat()
                CylinderNode(
                    radius = 0.035f,
                    height = 0.16f,
                    position = rememberScenePosition(x, y, 0.12f),
                    rotation = rememberSceneRotation(z = angle + 90f),
                    materialInstance = pearlLight,
                )
                SphereNode(
                    radius = 0.042f,
                    position = rememberScenePosition(x, y, 0.205f),
                    materialInstance = roseMetal,
                )
            }
        }

        // Quiet forensic-compute bays sit behind the aperture, inspired by the
        // supplied clean data-lab/server-corridor references. They frame the core
        // without turning the pearl vault into a dark industrial server room.
        for (side in listOf(-1f, 1f)) {
            CubeNode(
                size = rememberSceneSize(0.42f, 2.18f, 0.10f),
                position = rememberScenePosition(side * 1.12f, 0f, -1.12f),
                materialInstance = glass,
            )
            CubeNode(
                size = rememberSceneSize(0.48f, 0.045f, 0.14f),
                position = rememberScenePosition(side * 1.12f, 1.10f, -1.08f),
                materialInstance = pearlLight,
            )
            CubeNode(
                size = rememberSceneSize(0.48f, 0.045f, 0.14f),
                position = rememberScenePosition(side * 1.12f, -1.10f, -1.08f),
                materialInstance = pearlLight,
            )
            for (row in 0 until 7) {
                val y = -0.78f + row * 0.26f
                CubeNode(
                    size = rememberSceneSize(0.31f, 0.035f, 0.075f),
                    position = rememberScenePosition(side * 1.12f, y, -1.015f),
                    materialInstance = if (row % 3 == 0) cyan else pearl,
                )
                CubeNode(
                    size = rememberSceneSize(0.035f, 0.075f, 0.055f),
                    position = rememberScenePosition(side * 0.94f, y, -0.98f),
                    materialInstance = cyan,
                )
            }
            CubeNode(
                size = rememberSceneSize(0.035f, 1.72f, 0.07f),
                position = rememberScenePosition(side * 0.88f, 0f, -0.99f),
                materialInstance = pearlLight,
            )
            CubeNode(
                size = rememberSceneSize(0.035f, 1.72f, 0.07f),
                position = rememberScenePosition(side * 1.36f, 0f, -0.99f),
                materialInstance = pearlLight,
            )
        }

        // Segmented glass iris. Each quadrant slides and rotates away from the centre.
        CubeNode(
            size = rememberSceneSize(0.72f, 0.72f, 0.075f),
            position = rememberScenePosition(-0.39f - spread, 0.39f + spread, 0.42f),
            rotation = rememberSceneRotation(z = -twist),
            materialInstance = doorGlass,
        )
        CubeNode(
            size = rememberSceneSize(0.72f, 0.72f, 0.075f),
            position = rememberScenePosition(0.39f + spread, 0.39f + spread, 0.42f),
            rotation = rememberSceneRotation(z = twist),
            materialInstance = glass,
        )
        CubeNode(
            size = rememberSceneSize(0.72f, 0.72f, 0.075f),
            position = rememberScenePosition(-0.39f - spread, -0.39f - spread, 0.42f),
            rotation = rememberSceneRotation(z = twist),
            materialInstance = glass,
        )
        CubeNode(
            size = rememberSceneSize(0.72f, 0.72f, 0.075f),
            position = rememberScenePosition(0.39f + spread, -0.39f - spread, 0.42f),
            rotation = rememberSceneRotation(z = -twist),
            materialInstance = glass,
        )

        // Blue System Core: translucent outer cube, layered inner compute core and
        // fine emissive traces on the front, top and right faces.
        Node(
            position = rememberScenePosition(0f, 0f, -0.16f),
            rotation = rememberSceneRotation(x = 24f + twist * 0.35f, y = 34f + twist * 0.55f, z = 42f),
        ) {
            CubeNode(
                size = rememberSceneSize(0.72f, 0.72f, 0.72f),
                position = rememberScenePosition(0f, 0f, 0f),
                materialInstance = coreMaterial,
            )
            CubeNode(
                size = rememberSceneSize(0.28f, 0.28f, 0.28f),
                position = rememberScenePosition(0f, 0f, 0f),
                materialInstance = coreInner,
            )
            CubeNode(size = rememberSceneSize(0.46f, 0.018f, 0.012f), position = rememberScenePosition(0f, 0.15f, 0.37f), materialInstance = cyan)
            CubeNode(size = rememberSceneSize(0.018f, 0.30f, 0.012f), position = rememberScenePosition(-0.18f, 0f, 0.37f), materialInstance = cyan)
            CubeNode(size = rememberSceneSize(0.22f, 0.018f, 0.012f), position = rememberScenePosition(0.08f, -0.12f, 0.37f), materialInstance = cyan)
            CubeNode(size = rememberSceneSize(0.018f, 0.20f, 0.012f), position = rememberScenePosition(0.18f, -0.02f, 0.37f), materialInstance = cyan)
            CubeNode(size = rememberSceneSize(0.46f, 0.012f, 0.018f), position = rememberScenePosition(0f, 0.37f, 0f), rotation = rememberSceneRotation(x = 90f), materialInstance = cyan)
            CubeNode(size = rememberSceneSize(0.018f, 0.24f, 0.012f), position = rememberScenePosition(-0.16f, 0.37f, 0.04f), rotation = rememberSceneRotation(x = 90f), materialInstance = cyan)
            CubeNode(size = rememberSceneSize(0.012f, 0.30f, 0.46f), position = rememberScenePosition(0.37f, 0f, 0f), materialInstance = cyan)
            CubeNode(size = rememberSceneSize(0.012f, 0.018f, 0.24f), position = rememberScenePosition(0.37f, 0.14f, 0f), materialInstance = cyan)
            SphereNode(radius = 0.028f, position = rememberScenePosition(-0.18f, 0.15f, 0.39f), materialInstance = warmLight)
            SphereNode(radius = 0.028f, position = rememberScenePosition(0.18f, -0.02f, 0.39f), materialInstance = warmLight)
        }
        TorusNode(majorRadius = 0.48f, minorRadius = 0.026f, position = rememberScenePosition(0f, 0f, -0.02f), rotation = rememberSceneRotation(x = 56f, y = 0f, z = 0f), materialInstance = cyan)
        TorusNode(majorRadius = 0.40f, minorRadius = 0.018f, position = rememberScenePosition(0f, 0f, -0.01f), rotation = rememberSceneRotation(x = 0f, y = 54f, z = 18f), materialInstance = pearlLight)
        SphereNode(radius = 0.15f + (0.12f * p), position = rememberScenePosition(0f, 0f, 0.42f), materialInstance = warmLight)
        SphereNode(radius = 0.24f + (0.20f * p), position = rememberScenePosition(0f, 0f, 0.36f), materialInstance = glass)
        TorusNode(majorRadius = 0.38f + (0.10f * p), minorRadius = 0.014f, position = rememberScenePosition(0f, 0f, 0.28f), rotation = rememberSceneRotation(x = 56f, y = 0f, z = twist * 1.5f), materialInstance = warmLight)

        // ZIP reference #07: a faceted crystalline shield with an inset lock/keyhole
        // and fine circuit traces. This is a visual security emblem around the Blue
        // System Core, not a permission signal and never an alternative unlock control.
        val shieldOuter = listOf(
            0f to 0.78f,
            0.62f to 0.43f,
            0.57f to -0.24f,
            0f to -0.74f,
            -0.57f to -0.24f,
            -0.62f to 0.43f,
        )
        for (index in shieldOuter.indices) {
            val start = shieldOuter[index]
            val end = shieldOuter[(index + 1) % shieldOuter.size]
            val dx = end.first - start.first
            val dy = end.second - start.second
            CubeNode(
                size = rememberSceneSize(
                    kotlin.math.sqrt(dx * dx + dy * dy),
                    0.052f,
                    0.060f,
                ),
                position = rememberScenePosition(
                    (start.first + end.first) / 2f,
                    (start.second + end.second) / 2f,
                    0.57f,
                ),
                rotation = rememberSceneRotation(
                    z = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat(),
                ),
                materialInstance = pearlLight,
            )
        }

        val shieldInner = listOf(
            0f to 0.47f,
            0.37f to 0.25f,
            0.33f to -0.16f,
            0f to -0.48f,
            -0.33f to -0.16f,
            -0.37f to 0.25f,
        )
        for (index in shieldInner.indices) {
            val start = shieldInner[index]
            val end = shieldInner[(index + 1) % shieldInner.size]
            val dx = end.first - start.first
            val dy = end.second - start.second
            CubeNode(
                size = rememberSceneSize(
                    kotlin.math.sqrt(dx * dx + dy * dy),
                    0.022f,
                    0.035f,
                ),
                position = rememberScenePosition(
                    (start.first + end.first) / 2f,
                    (start.second + end.second) / 2f,
                    0.63f,
                ),
                rotation = rememberSceneRotation(
                    z = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat(),
                ),
                materialInstance = cyan,
            )
        }

        // Symmetric etched traces lead toward the central lock without covering the
        // core's emissive circuitry or adding a second credential/keypad surface.
        CubeNode(size = rememberSceneSize(0.19f, 0.018f, 0.018f), position = rememberScenePosition(-0.43f, 0.12f, 0.65f), materialInstance = pearlLight)
        CubeNode(size = rememberSceneSize(0.19f, 0.018f, 0.018f), position = rememberScenePosition(0.43f, 0.12f, 0.65f), materialInstance = pearlLight)
        CubeNode(size = rememberSceneSize(0.018f, 0.18f, 0.018f), position = rememberScenePosition(-0.34f, -0.01f, 0.65f), materialInstance = cyan)
        CubeNode(size = rememberSceneSize(0.018f, 0.18f, 0.018f), position = rememberScenePosition(0.34f, -0.01f, 0.65f), materialInstance = cyan)
        SphereNode(radius = 0.105f, position = rememberScenePosition(0f, 0.105f, 0.70f), materialInstance = lockTitanium)
        CubeNode(size = rememberSceneSize(0.085f, 0.23f, 0.060f), position = rememberScenePosition(0f, -0.045f, 0.70f), materialInstance = lockTitanium)
        SphereNode(radius = 0.037f, position = rememberScenePosition(0f, 0.105f, 0.74f), materialInstance = warmLight)

        // Fine data conduits around the chamber perimeter.
        for (index in 0 until 8) {
            val angle = index * 45f
            val radians = Math.toRadians(angle.toDouble())
            val x = (1.03 * kotlin.math.cos(radians)).toFloat()
            val y = (1.03 * kotlin.math.sin(radians)).toFloat()
            CylinderNode(
                radius = 0.018f,
                height = 0.22f,
                position = rememberScenePosition(x, y, 0.32f),
                rotation = rememberSceneRotation(z = angle),
                materialInstance = if (index % 2 == 0) cyan else pearlLight,
            )
        }

        // Rose-metal micro-fasteners echo the opal enclosure without a bank-safe wheel.
        SphereNode(radius = 0.055f, position = rememberScenePosition(-1.34f, 1.34f, 0.26f), materialInstance = roseMetal)
        SphereNode(radius = 0.055f, position = rememberScenePosition(1.34f, 1.34f, 0.26f), materialInstance = roseMetal)
        SphereNode(radius = 0.055f, position = rememberScenePosition(-1.34f, -1.34f, 0.26f), materialInstance = roseMetal)
        SphereNode(radius = 0.055f, position = rememberScenePosition(1.34f, -1.34f, 0.26f), materialInstance = roseMetal)
        CubeNode(size = rememberSceneSize(0.06f, 0.34f, 0.10f), position = rememberScenePosition(-1.52f, 0f, 0.30f), materialInstance = roseMetal)
        CubeNode(size = rememberSceneSize(0.06f, 0.34f, 0.10f), position = rememberScenePosition(1.52f, 0f, 0.30f), materialInstance = roseMetal)

        // A slim illuminated threshold gives the chamber a grounded architectural base.
        CubeNode(size = rememberSceneSize(2.15f, 0.055f, 0.52f), position = rememberScenePosition(0f, -1.86f, -0.02f), materialInstance = pearl)
        CubeNode(size = rememberSceneSize(1.55f, 0.025f, 0.08f), position = rememberScenePosition(0f, -1.82f, 0.28f), materialInstance = warmLight)
    }
}


@Composable
fun FolioVaultAuthorizedReveal(
    title: String,
    subtitle: String,
    documentTitle: String? = null,
    accessCode: String? = null,
    enableVault3D: Boolean = true,
    onComplete: () -> Unit,
) {
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val opening = androidx.compose.runtime.remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // Identity and one-time code are visible before the lock sequence begins.
        // Reduced system animation must not leave a fixed cinematic wait behind.
        if (systemAnimationsEnabled) {
            kotlinx.coroutines.delay(1050)
            opening.animateTo(1f, animationSpec = tween(durationMillis = 2100))
            kotlinx.coroutines.delay(420)
        } else {
            opening.snapTo(1f)
        }
        onComplete()
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xFFEAF2F4)),
        contentAlignment = Alignment.Center,
    ) {
        val compactReveal = maxHeight < 560.dp || LocalDensity.current.fontScale >= 1.5f
        if (enableVault3D) {
            FolioDigitalVault3D(
                modifier = Modifier.fillMaxSize(),
                cameraApproach = 1f,
                openingProgress = opening.value,
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = maxHeight * if (compactReveal) 0.62f else 0.48f)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (compactReveal) 16.dp else 28.dp,
                    vertical = if (compactReveal) 16.dp else 54.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, color = Color(0xFF17364B), fontSize = 23.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.semantics { contentDescription = title; heading() })
            documentTitle?.let {
                Spacer(Modifier.height(5.dp))
                Text(it, color = Color(0xFF526D7B), fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            accessCode?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Color(0xFF1B5876), fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            }
            Spacer(Modifier.height(7.dp))
            Text(subtitle, color = Color(0xFF526D7B), fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}
