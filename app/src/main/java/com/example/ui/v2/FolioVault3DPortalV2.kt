package com.example.ui.v2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import com.google.android.filament.MaterialInstance
import io.github.sceneview.loaders.MaterialLoader
import com.google.android.filament.LightManager
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Color as SceneColor
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine


/**
 * PBR material instances are native Filament resources. The Compose subtree owns their
 * lifecycle and returns each handle to MaterialLoader on disposal/recomposition.
 */
@Composable
private fun rememberPbrMaterialInstanceV2(
    materialLoader: MaterialLoader,
    color: Color,
    metallic: Float,
    roughness: Float,
    reflectance: Float,
): MaterialInstance {
    val instance = remember(materialLoader, color, metallic, roughness, reflectance) {
        materialLoader.createColorInstance(
            color = color,
            metallic = metallic,
            roughness = roughness,
            reflectance = reflectance,
        )
    }
    DisposableEffect(materialLoader, instance) {
        onDispose { materialLoader.destroyMaterialInstance(instance) }
    }
    return instance
}

@Composable
private fun rememberUnlitMaterialInstanceV2(
    materialLoader: MaterialLoader,
    color: Color,
): MaterialInstance {
    val instance = remember(materialLoader, color) {
        materialLoader.createUnlitColorInstance(color)
    }
    DisposableEffect(materialLoader, instance) {
        onDispose { materialLoader.destroyMaterialInstance(instance) }
    }
    return instance
}

/**
 * Actual Filament-backed 3D vault portal.
 *
 * Geometry is procedural, so the first render does not depend on downloading a GLB file.
 * The door is a child scene node attached at its hinge pivot; progress rotates the entire
 * door assembly as one physical unit. Materials are PBR and owned by SceneView's MaterialLoader.
 */
@Composable
internal fun FolioVault3DPortalV2(
    progress: Float,
    cameraApproach: Float = 1f,
    cameraDistance: Float = 6.2f,
    modifier: Modifier = Modifier,
    allowOrbit: Boolean = true,
) {
    val engine = rememberEngine()
    val approach = cameraApproach.coerceIn(0f, 1f)
    val fittedDistance = cameraDistance.coerceIn(5.8f, 9.2f)
    val currentDistance = fittedDistance * (1.58f - 0.58f * approach)
    val cameraNode = rememberCameraNode(engine) {
        position = Position(0f, 0.02f, currentDistance)
    }
    val cameraManipulator = rememberCameraManipulator(
        orbitHomePosition = Position(0f, 0.02f, fittedDistance),
        targetPosition = Position(0f, 0f, 0f),
    )
    LaunchedEffect(cameraNode, currentDistance) {
        cameraNode.position = Position(0f, 0.02f, currentDistance)
    }

    val stageDescription = when {
        progress < 0.01f -> if (allowOrbit) {
            "Closed. The vault model can be explored by dragging."
        } else {
            "Closed."
        }
        progress < 0.48f -> "Mechanical lock unlocking."
        progress < 0.99f -> "Vault door opening."
        else -> "Open after the authorization sequence."
    }

    SceneView(
        modifier = modifier.semantics {
            contentDescription = "Three-dimensional opalescent vault enclosure with a blue crystalline system core and a hinged translucent door."
            stateDescription = stageDescription
        },
        surfaceType = SurfaceType.TextureSurface,
        engine = engine,
        cameraNode = cameraNode,
        cameraManipulator = if (allowOrbit) cameraManipulator else null,
        isOpaque = false,
        autoCenterContent = false,
        autoFitContent = false,
    ) {
        val pearlFrame = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0xFFF0F3F1),
            metallic = 0.24f,
            roughness = 0.28f,
            reflectance = 0.78f,
        )
        val opalTrim = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0xFFC5D9E2),
            metallic = 0.62f,
            roughness = 0.20f,
            reflectance = 0.82f,
        )
        val warmHardware = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0xFFD4A8B9),
            metallic = 0.84f,
            roughness = 0.20f,
            reflectance = 0.80f,
        )
        val glassDoor = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0x80D5ECF3),
            metallic = 0.10f,
            roughness = 0.12f,
            reflectance = 0.92f,
        )
        val glassInset = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0x66F5F8F7),
            metallic = 0.04f,
            roughness = 0.10f,
            reflectance = 0.88f,
        )
        val coreBlue = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0xFF2E68AE),
            metallic = 0.42f,
            roughness = 0.18f,
            reflectance = 0.86f,
        )
        val coreCyan = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0xFF66C7E5),
            metallic = 0.26f,
            roughness = 0.15f,
            reflectance = 0.90f,
        )
        val corePale = rememberPbrMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0xFFC7F1F5),
            metallic = 0.18f,
            roughness = 0.14f,
            reflectance = 0.90f,
        )
        val circuit = rememberUnlitMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0xFF9AEAF4),
        )
        val coreBandHalo = rememberUnlitMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0x3347CBEA),
        )
        val coreBand = rememberUnlitMaterialInstanceV2(
            materialLoader = materialLoader,
            color = Color(0x9954DDF4),
        )

        // Soft blue/cool and warm point lights create readable specular separation on the PBR surfaces.
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 1500f,
            position = Position(-2.2f, 1.9f, 2.2f),
            color = SceneColor(0.72f, 0.88f, 1f, 1f),
        )
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 720f,
            position = Position(2.4f, -0.9f, 1.9f),
            color = SceneColor(1f, 0.82f, 0.63f, 1f),
        )

        // A stepped plinth and four independent rails create a hollow, tangible enclosure.
        CubeNode(
            size = Size(3.35f, 0.20f, 0.94f),
            position = Position(0f, -1.61f, 0f),
            materialInstance = pearlFrame,
        )
        CubeNode(
            size = Size(3.54f, 0.09f, 0.88f),
            position = Position(0f, -1.75f, 0.02f),
            materialInstance = opalTrim,
        )
        CubeNode(
            size = Size(0.28f, 3.05f, 0.62f),
            position = Position(-1.40f, 0f, 0f),
            materialInstance = pearlFrame,
        )
        CubeNode(
            size = Size(0.28f, 3.05f, 0.62f),
            position = Position(1.40f, 0f, 0f),
            materialInstance = pearlFrame,
        )
        CubeNode(
            size = Size(3.05f, 0.28f, 0.62f),
            position = Position(0f, 1.39f, 0f),
            materialInstance = pearlFrame,
        )
        CubeNode(
            size = Size(3.05f, 0.22f, 0.62f),
            position = Position(0f, -1.39f, 0f),
            materialInstance = pearlFrame,
        )

        // Inner rails, catches and restrained hardware give the portal a layered construction.
        CubeNode(
            size = Size(0.075f, 2.63f, 0.13f),
            position = Position(-1.18f, 0f, 0.34f),
            materialInstance = opalTrim,
        )
        CubeNode(
            size = Size(0.075f, 2.63f, 0.13f),
            position = Position(1.18f, 0f, 0.34f),
            materialInstance = opalTrim,
        )
        CubeNode(
            size = Size(2.44f, 0.075f, 0.13f),
            position = Position(0f, 1.26f, 0.34f),
            materialInstance = opalTrim,
        )
        CubeNode(
            size = Size(2.44f, 0.075f, 0.13f),
            position = Position(0f, -1.26f, 0.34f),
            materialInstance = opalTrim,
        )

        // The core sits behind the door so the closed state reveals only hints of its light.
        Node(position = Position(0f, 0.02f, -0.42f)) {
            // A translucent cyan light band crosses the core and reaches the inner rails,
            // matching the approved blue-system-core reference without hiding its facets.
            CubeNode(
                size = Size(2.44f, 0.18f, 0.026f),
                position = Position(0f, 0.02f, 0.75f),
                materialInstance = coreBandHalo,
            )
            CubeNode(
                size = Size(2.44f, 0.058f, 0.038f),
                position = Position(0f, 0.02f, 0.775f),
                materialInstance = coreBand,
            )
            CubeNode(
                size = Size(0.90f, 0.90f, 0.90f),
                rotation = Rotation(30f, 34f, 8f),
                materialInstance = coreBlue,
            )
            CubeNode(
                size = Size(0.63f, 0.63f, 0.63f),
                rotation = Rotation(-18f, 48f, 42f),
                materialInstance = coreCyan,
                position = Position(0f, 0f, 0.10f),
            )
            CubeNode(
                size = Size(0.36f, 0.36f, 0.36f),
                rotation = Rotation(22f, -22f, 16f),
                materialInstance = corePale,
                position = Position(0f, 0f, 0.20f),
            )
            SphereNode(
                radius = 0.095f,
                materialInstance = corePale,
                position = Position(0f, 0f, 0.43f),
            )
            LineNode(
                start = Position(-0.40f, 0.10f, 0.25f),
                end = Position(-0.20f, 0.02f, 0.25f),
                materialInstance = circuit,
            )
            LineNode(
                start = Position(-0.20f, 0.02f, 0.25f),
                end = Position(-0.20f, -0.18f, 0.25f),
                materialInstance = circuit,
            )
            LineNode(
                start = Position(0.20f, 0.18f, 0.25f),
                end = Position(0.42f, 0.08f, 0.25f),
                materialInstance = circuit,
            )
            LineNode(
                start = Position(0.42f, 0.08f, 0.25f),
                end = Position(0.42f, -0.14f, 0.25f),
                materialInstance = circuit,
            )
        }

        // Door pivot is fixed at the left hinge. The panel, lock and bolts rotate together.
        // The first part of the reveal is mechanical unlocking. Only after the
        // radial lock has rotated and its pins have withdrawn does the door swing.
        val unlockProgress = (progress.coerceIn(0f, 0.46f) / 0.46f)
        val easedUnlock = unlockProgress * unlockProgress * (3f - 2f * unlockProgress)
        val doorProgress = ((progress - 0.48f) / 0.52f).coerceIn(0f, 1f)
        val easedDoor = doorProgress * doorProgress * (3f - 2f * doorProgress)

        Node(
            position = Position(-1.16f, 0f, 0.44f),
            rotation = Rotation(0f, -78f * easedDoor, 0f),
        ) {
            CubeNode(
                size = Size(2.32f, 2.69f, 0.15f),
                position = Position(1.16f, 0f, 0f),
                materialInstance = glassDoor,
            )
            CubeNode(
                size = Size(2.15f, 2.52f, 0.035f),
                position = Position(1.16f, 0f, 0.095f),
                materialInstance = glassInset,
            )
            CubeNode(
                size = Size(0.055f, 2.39f, 0.04f),
                position = Position(0.15f, 0f, 0.13f),
                materialInstance = opalTrim,
            )
            CubeNode(
                size = Size(0.055f, 2.39f, 0.04f),
                position = Position(2.17f, 0f, 0.13f),
                materialInstance = opalTrim,
            )
            CubeNode(
                size = Size(1.96f, 0.055f, 0.04f),
                position = Position(1.16f, 1.20f, 0.13f),
                materialInstance = opalTrim,
            )
            CubeNode(
                size = Size(1.96f, 0.055f, 0.04f),
                position = Position(1.16f, -1.20f, 0.13f),
                materialInstance = opalTrim,
            )
            TorusNode(
                majorRadius = 0.34f,
                minorRadius = 0.035f,
                majorSegments = 48,
                minorSegments = 12,
                materialInstance = warmHardware,
                position = Position(1.74f, 0f, 0.17f),
                rotation = Rotation(0f, 0f, 540f * easedUnlock),
            )
            TorusNode(
                majorRadius = 0.20f,
                minorRadius = 0.022f,
                majorSegments = 36,
                minorSegments = 10,
                materialInstance = opalTrim,
                position = Position(1.74f, 0f, 0.19f),
                rotation = Rotation(0f, 0f, -360f * easedUnlock),
            )
            SphereNode(
                radius = 0.085f,
                materialInstance = warmHardware,
                position = Position(1.74f, 0f, 0.18f),
            )

            // A compact radial lock assembly, with eight visible pins around the inner ring.
            for (index in 0 until 8) {
                val angle = Math.toRadians(index * 45.0)
                val px = 1.74f + kotlin.math.cos(angle).toFloat() * 0.47f
                val py = kotlin.math.sin(angle).toFloat() * 0.47f
                CylinderNode(
                    radius = 0.035f,
                    height = 0.10f,
                    sideCount = 16,
                    materialInstance = warmHardware,
                    position = Position(px, py, 0.17f - 0.12f * easedUnlock),
                    rotation = Rotation(90f, 0f, 0f),
                )
            }
        }

        // Two vertical hinge barrels remain visible along the frame while the door swings.
        CylinderNode(
            radius = 0.065f,
            height = 0.48f,
            sideCount = 24,
            materialInstance = warmHardware,
            position = Position(-1.22f, 0.92f, 0.45f),
        )
        CylinderNode(
            radius = 0.065f,
            height = 0.48f,
            sideCount = 24,
            materialInstance = warmHardware,
            position = Position(-1.22f, -0.92f, 0.45f),
        )

        // Light-catching fasteners around the four enclosure corners.
        for (x in listOf(-1.27f, 1.27f)) {
            for (y in listOf(-1.27f, 1.27f)) {
                SphereNode(
                    radius = 0.055f,
                    materialInstance = warmHardware,
                    position = Position(x, y, 0.39f),
                )
            }
        }
    }
}
