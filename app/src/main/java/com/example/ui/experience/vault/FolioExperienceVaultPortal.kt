package com.example.ui.experience.vault

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.View as FilamentView
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberView
import com.example.ui.experience.design.rememberFolioExperienceAnimationsEnabled
import kotlinx.coroutines.delay

/**
 * New procedural 3D authorization portal for the zero-based experience.
 * It does not import the restored ui.v2 portal or any of its scene composables.
 */
@Composable
fun FolioExperienceVaultPortal(
    progress: Float,
    modifier: Modifier = Modifier,
    cameraDistance: Float = 6.8f,
    animateCameraApproach: Boolean = true,
) {
    val engine = rememberEngine()
    val view = rememberView(engine)
    val distance = cameraDistance.coerceIn(5.8f, 9.4f)
    val cameraHome = Position(0f, 0.12f, distance)
    val cameraStart = Position(0f, 0.12f, distance + 2.6f)
    val cameraNode = rememberCameraNode(engine) {
        position = cameraStart
        lookAt(Position(0f, 0f, 0f))
    }
    val cameraManipulator = key(distance) {
        rememberCameraManipulator(
            orbitHomePosition = cameraHome,
            targetPosition = Position(0f, 0f, 0f),
        )
    }
    val animationsEnabled = rememberFolioExperienceAnimationsEnabled()
    var cameraApproachComplete by remember(cameraNode, distance) { mutableStateOf(false) }
    val reveal = progress.coerceIn(0f, 1f)

    LaunchedEffect(cameraNode, distance, animationsEnabled, animateCameraApproach) {
        cameraApproachComplete = false
        cameraNode.position = cameraStart
        cameraNode.lookAt(Position(0f, 0f, 0f))
        if (animationsEnabled && animateCameraApproach) {
            // SceneView's smooth node transform owns the camera while no manipulator is attached.
            cameraNode.transform(
                position = cameraHome,
                smooth = true,
                smoothSpeed = 3f,
            )
            delay(1_100L)
        } else {
            cameraNode.position = cameraHome
        }
        cameraApproachComplete = true
    }

    SceneView(
        modifier = modifier.semantics {
            contentDescription = "A three-dimensional pearl vault enclosing an illuminated blue crystalline core."
            stateDescription = when {
                reveal < 0.02f -> "Vault closed."
                reveal < 0.55f -> "The inner iris is unlocking."
                reveal < 0.98f -> "The translucent shield is opening."
                else -> "The vault has opened after server authorization."
            }
        },
        surfaceType = SurfaceType.TextureSurface,
        engine = engine,
        view = view,
        cameraNode = cameraNode,
        cameraManipulator = if (cameraApproachComplete) cameraManipulator else null,
        isOpaque = false,
        mainLightNode = null,
        fillLightNode = null,
        autoCenterContent = false,
        autoFitContent = false,
    ) {
        val shell = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0xFFF5EFE7),
            metallic = 0.12f,
            roughness = 0.40f,
            reflectance = 0.76f,
        )
        val trim = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0xFFE2DAE5),
            metallic = 0.34f,
            roughness = 0.32f,
            reflectance = 0.82f,
        )
        val roseMetal = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0xFFD5A8BA),
            metallic = 0.82f,
            roughness = 0.22f,
            reflectance = 0.82f,
        )
        val glass = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0x88F1E8EE),
            metallic = 0.02f,
            roughness = 0.36f,
            reflectance = 0.78f,
        )
        val frostedPearl = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0x88F1EAF2),
            metallic = 0.06f,
            roughness = 0.72f,
            reflectance = 0.62f,
        )
        val opalRose = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0x66E7CBD8),
            metallic = 0.18f,
            roughness = 0.34f,
            reflectance = 0.82f,
        )
        val opalLilac = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0x66DDD6EE),
            metallic = 0.16f,
            roughness = 0.34f,
            reflectance = 0.82f,
        )
        val opalCyan = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0x66CBE8ED),
            metallic = 0.16f,
            roughness = 0.34f,
            reflectance = 0.82f,
        )
        val crystalBlue = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0xFF2C68B1),
            metallic = 0.44f,
            roughness = 0.16f,
            reflectance = 0.92f,
        )
        val crystalCyan = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0xFF83D7E9),
            metallic = 0.28f,
            roughness = 0.15f,
            reflectance = 0.90f,
        )
        val crystalPale = rememberFolioPortalMaterial(
            materialLoader = materialLoader,
            color = Color(0xFFD4F3F5),
            metallic = 0.16f,
            roughness = 0.12f,
            reflectance = 0.94f,
        )
        val circuit = rememberFolioPortalUnlitMaterial(
            materialLoader = materialLoader,
            color = Color(0xFF8EEBFA),
        )
        val coreGlow = rememberFolioPortalUnlitMaterial(
            materialLoader = materialLoader,
            color = Color(0xAA4DC9EB),
        )

        LightNode(
            type = LightManager.Type.POINT,
            intensity = 1680f,
            position = Position(-2.2f, 2.2f, 2.8f),
            apply = { color(0.76f, 0.91f, 1f) },
        )
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 760f,
            position = Position(2.5f, -1.7f, 1.8f),
            apply = { color(1f, 0.80f, 0.66f) },
        )
        LightNode(
            type = LightManager.Type.POINT,
            intensity = 470f + reveal * 680f,
            position = Position(0f, 0.1f, -0.5f),
            apply = { color(0.46f, 0.83f, 1f) },
        )

        // Floating plinth: broad porcelain base with a thin reflective blue seam.
        CubeNode(
            size = Size(3.35f, 0.18f, 1.02f),
            position = Position(0f, -1.62f, 0f),
            materialInstance = shell,
        )
        CubeNode(
            size = Size(3.48f, 0.045f, 0.96f),
            position = Position(0f, -1.73f, 0.03f),
            materialInstance = trim,
        )
        CubeNode(
            size = Size(3.12f, 0.025f, 0.72f),
            position = Position(0f, -1.49f, 0.12f),
            materialInstance = coreGlow,
        )

        // Open four-sided enclosure rather than a closed rectangular box.
        CubeNode(size = Size(0.23f, 2.82f, 0.55f), position = Position(-1.36f, -0.02f, -0.02f), materialInstance = shell)
        CubeNode(size = Size(0.23f, 2.82f, 0.55f), position = Position(1.36f, -0.02f, -0.02f), materialInstance = shell)
        CubeNode(size = Size(2.88f, 0.22f, 0.55f), position = Position(0f, 1.28f, -0.02f), materialInstance = shell)
        CubeNode(size = Size(2.88f, 0.16f, 0.55f), position = Position(0f, -1.30f, -0.02f), materialInstance = shell)

        // Inner optical rails, soft metal hinges and small precision fasteners.
        CubeNode(size = Size(0.055f, 2.48f, 0.12f), position = Position(-1.14f, -0.02f, 0.30f), materialInstance = trim)
        CubeNode(size = Size(0.055f, 2.48f, 0.12f), position = Position(1.14f, -0.02f, 0.30f), materialInstance = trim)
        CubeNode(size = Size(2.31f, 0.055f, 0.12f), position = Position(0f, 1.12f, 0.30f), materialInstance = trim)
        CubeNode(size = Size(2.31f, 0.055f, 0.12f), position = Position(0f, -1.12f, 0.30f), materialInstance = trim)

        // A softly diffusing pearl backplane and restrained spectral inlays give the
        // enclosure its milky opalescent identity without tinting the blue system core.
        CubeNode(
            size = Size(2.48f, 2.52f, 0.045f),
            position = Position(0f, 0f, -0.48f),
            materialInstance = frostedPearl,
        )
        CubeNode(
            size = Size(0.022f, 2.28f, 0.028f),
            position = Position(-1.08f, 0f, 0.385f),
            materialInstance = opalRose,
        )
        CubeNode(
            size = Size(0.022f, 2.28f, 0.028f),
            position = Position(1.08f, 0f, 0.385f),
            materialInstance = opalLilac,
        )
        CubeNode(
            size = Size(2.12f, 0.022f, 0.028f),
            position = Position(0f, 1.07f, 0.385f),
            materialInstance = opalCyan,
        )
        CubeNode(
            size = Size(2.12f, 0.022f, 0.028f),
            position = Position(0f, -1.07f, 0.385f),
            materialInstance = opalRose,
        )

        // The blue core is a nested faceted crystal with luminous circuit traces.
        Node(position = Position(0f, 0f, -0.30f)) {
            CubeNode(
                size = Size(0.96f, 0.96f, 0.96f),
                rotation = Rotation(28f, 38f, 10f),
                materialInstance = crystalBlue,
            )
            CubeNode(
                size = Size(0.66f, 0.66f, 0.66f),
                rotation = Rotation(-24f, 52f, 44f),
                position = Position(0f, 0f, 0.13f),
                materialInstance = crystalCyan,
            )
            CubeNode(
                size = Size(0.38f, 0.38f, 0.38f),
                rotation = Rotation(15f, -22f, 19f),
                position = Position(0f, 0f, 0.24f),
                materialInstance = crystalPale,
            )
            SphereNode(radius = 0.10f, position = Position(0f, 0f, 0.47f), materialInstance = crystalPale)

            CubeNode(
                size = Size(1.92f, 0.12f, 0.026f),
                position = Position(0f, 0.02f, 0.63f),
                materialInstance = coreGlow,
            )
            CubeNode(
                size = Size(1.92f, 0.035f, 0.04f),
                position = Position(0f, 0.02f, 0.65f),
                materialInstance = circuit,
            )
            LineNode(
                start = Position(-0.46f, 0.12f, 0.30f),
                end = Position(-0.18f, 0.03f, 0.30f),
                materialInstance = circuit,
            )
            LineNode(
                start = Position(-0.18f, 0.03f, 0.30f),
                end = Position(-0.18f, -0.20f, 0.30f),
                materialInstance = circuit,
            )
            LineNode(
                start = Position(0.20f, 0.20f, 0.31f),
                end = Position(0.44f, 0.09f, 0.31f),
                materialInstance = circuit,
            )
            LineNode(
                start = Position(0.44f, 0.09f, 0.31f),
                end = Position(0.44f, -0.15f, 0.31f),
                materialInstance = circuit,
            )
        }

        // A radial iris rotates first; the glass shield then swings aside on its hinge.
        val irisProgress = (reveal / 0.48f).coerceIn(0f, 1f)
        val easedIris = irisProgress * irisProgress * (3f - 2f * irisProgress)
        val shieldProgress = ((reveal - 0.48f) / 0.52f).coerceIn(0f, 1f)
        val easedShield = shieldProgress * shieldProgress * (3f - 2f * shieldProgress)
        Node(
            position = Position(-1.08f, 0f, 0.44f),
            rotation = Rotation(0f, -82f * easedShield, 0f),
        ) {
            CubeNode(
                size = Size(2.16f, 2.48f, 0.12f),
                position = Position(1.08f, 0f, 0f),
                materialInstance = glass,
            )
            CubeNode(
                size = Size(2.02f, 2.34f, 0.03f),
                position = Position(1.08f, 0f, 0.075f),
                materialInstance = trim,
            )
            TorusNode(
                majorRadius = 0.31f,
                minorRadius = 0.032f,
                majorSegments = 48,
                minorSegments = 12,
                position = Position(1.64f, 0f, 0.16f),
                rotation = Rotation(0f, 0f, 520f * easedIris),
                materialInstance = roseMetal,
            )
            TorusNode(
                majorRadius = 0.18f,
                minorRadius = 0.022f,
                majorSegments = 36,
                minorSegments = 10,
                position = Position(1.64f, 0f, 0.18f),
                rotation = Rotation(0f, 0f, -360f * easedIris),
                materialInstance = trim,
            )
            SphereNode(
                radius = 0.075f,
                position = Position(1.64f, 0f, 0.17f),
                materialInstance = crystalPale,
            )
            for (index in 0 until 8) {
                val angle = Math.toRadians(index * 45.0)
                val px = 1.64f + kotlin.math.cos(angle).toFloat() * 0.43f
                val py = kotlin.math.sin(angle).toFloat() * 0.43f
                CylinderNode(
                    radius = 0.028f,
                    height = 0.10f,
                    sideCount = 16,
                    position = Position(px, py, 0.14f - 0.10f * easedIris),
                    rotation = Rotation(90f, 0f, 0f),
                    materialInstance = roseMetal,
                )
            }
        }

        // Short decorative orbital beads add depth without a looping background animation.
        for (index in 0 until 3) {
            val angle = Math.toRadians(index * 120.0)
            SphereNode(
                radius = 0.045f,
                position = Position(
                    kotlin.math.cos(angle).toFloat() * 1.02f,
                    kotlin.math.sin(angle).toFloat() * 0.82f,
                    0.62f,
                ),
                materialInstance = if (index == 1) roseMetal else crystalPale,
            )
        }
        CylinderNode(
            radius = 0.055f,
            height = 0.42f,
            sideCount = 20,
            position = Position(-1.17f, 0.88f, 0.45f),
            materialInstance = roseMetal,
        )
        CylinderNode(
            radius = 0.055f,
            height = 0.42f,
            sideCount = 20,
            position = Position(-1.17f, -0.88f, 0.45f),
            materialInstance = roseMetal,
        )
    }

    // SceneView 4.79 applies its Default quality preset (including FXAA) in an internal
    // LaunchedEffect. On the x86_64 software-emulated CI renderer that FXAA shader fails to
    // compile and aborts the native Filament process. Disable only that post-process after
    // SceneView has applied its preset; keep the PBR scene, lighting, bloom and 3D vault intact.
    LaunchedEffect(view) {
        view.antiAliasing = FilamentView.AntiAliasing.NONE
    }
}

@Composable
private fun rememberFolioPortalMaterial(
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
private fun rememberFolioPortalUnlitMaterial(
    materialLoader: MaterialLoader,
    color: Color,
): MaterialInstance {
    val instance = remember(materialLoader, color) {
        materialLoader.createUnlitColorInstance(color = color)
    }
    DisposableEffect(materialLoader, instance) {
        onDispose { materialLoader.destroyMaterialInstance(instance) }
    }
    return instance
}

/** Camera framing follows the vault viewport's aspect ratio on phone, foldable and tablet. */
internal fun folioVaultCameraDistance(aspectRatio: Float): Float = when {
    aspectRatio < 0.58f -> 8.4f
    aspectRatio < 0.82f -> 7.6f
    aspectRatio < 1.15f -> 6.9f
    else -> 6.1f
}
