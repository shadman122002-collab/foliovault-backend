package com.example.foliovault.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import com.google.android.filament.LightManager
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.RenderQuality
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine

/** Debug launches can bypass Filament; release builds retain the full 3D vault. */
val LocalFolioVault3DEnabled = staticCompositionLocalOf { true }

@Composable
fun FolioVault3DPortal(
    modifier: Modifier = Modifier.fillMaxWidth(),
    approachProgress: Float = 1f,
    dialProgress: Float = 0f,
    doorProgress: Float = 0f,
) {
    val approach = approachProgress.coerceIn(0f, 1f)
    val dial = dialProgress.coerceIn(0f, 1f)
    val door = doorProgress.coerceIn(0f, 1f)
    val use3DRenderer = LocalFolioVault3DEnabled.current

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
            .semantics {
                contentDescription = if (use3DRenderer) {
                    "Procedural 3D Milky Opal vault with a rotating mechanical lock"
                } else {
                    "Milky Opal vault illustration with a blue system core"
                }
            },
    ) {
        val sceneHeight = (maxWidth * 0.73f).coerceIn(240.dp, 380.dp)
        if (use3DRenderer) {
            val engine = rememberEngine()
            val cameraNode = rememberCameraNode(engine) {
                lookAt(
                    eye = Position(x = 0f, y = 0f, z = 4.0f),
                    center = Position(x = 0f, y = 0f, z = 0f),
                    up = Direction(0f, 1f, 0f),
                )
            }
            SceneView(
        modifier = Modifier.fillMaxWidth().height(sceneHeight),
        surfaceType = SurfaceType.TextureSurface,
        engine = engine,
        cameraNode = cameraNode,
        cameraManipulator = null,
        isOpaque = false,
        frameRatePolicy = FrameRatePolicy.OnDemand(),
        renderQuality = RenderQuality.Performance,
        autoCenterContent = false,
        autoFitContent = false,
    ) {
        val opalFrame = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xFFECE7EE),
                metallic = 0.22f,
                roughness = 0.17f,
                reflectance = 0.82f,
            )
        }
        val opalDoor = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xDDF3EEF4),
                metallic = 0.12f,
                roughness = 0.13f,
                reflectance = 0.92f,
            )
        }
        val glassTrim = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xFFC8DDE4),
                metallic = 0.72f,
                roughness = 0.19f,
                reflectance = 0.82f,
            )
        }
        val cavity = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xFF244A63),
                metallic = 0.62f,
                roughness = 0.24f,
                reflectance = 0.8f,
            )
        }
        val gold = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xFFE4C17C),
                metallic = 0.86f,
                roughness = 0.16f,
                reflectance = 0.82f,
            )
        }
        val roseMetal = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xFFD8B5C7),
                metallic = 0.78f,
                roughness = 0.17f,
                reflectance = 0.86f,
            )
        }
        val coreGlass = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xD95FA7C6),
                metallic = 0.38f,
                roughness = 0.12f,
                reflectance = 0.94f,
            )
        }
        val coreEdge = remember(materialLoader) {
            materialLoader.createColorInstance(
                Color(0xFF2D6382),
                metallic = 0.78f,
                roughness = 0.14f,
                reflectance = 0.86f,
            )
        }
        val doorBoltPositions = remember {
            listOf(
                Position(x = 0.20f, y = 0.65f, z = 0.10f),
                Position(x = 2.04f, y = 0.65f, z = 0.10f),
                Position(x = 0.20f, y = -0.65f, z = 0.10f),
                Position(x = 2.04f, y = -0.65f, z = 0.10f),
            )
        }
        val frameStudPositions = remember {
            listOf(
                Position(x = -1.23f, y = 0.91f, z = 0.27f),
                Position(x = 1.23f, y = 0.91f, z = 0.27f),
                Position(x = -1.23f, y = -0.91f, z = 0.27f),
                Position(x = 1.23f, y = -0.91f, z = 0.27f),
            )
        }

        LightNode(
            type = LightManager.Type.POINT,
            intensity = 5_000f,
            position = Position(x = -0.65f, y = 0.7f, z = 1.55f),
            color = io.github.sceneview.math.Color(1f, 0.84f, 0.68f),
        )

        Node(
            position = Position(x = 0f, y = 0f, z = 0f),
            rotation = Rotation(
                x = 13f * (1f - approach),
                y = -18f * (1f - approach),
                z = -2f * (1f - approach),
            ),
            scale = Scale(0.76f + 0.24f * approach),
        ) {
            // Thick opal enclosure and recessed inner chamber.
            CubeNode(
                size = Size(x = 2.78f, y = 2.12f, z = 0.38f),
                materialInstance = opalFrame,
            )
            CubeNode(
                size = Size(x = 2.48f, y = 1.84f, z = 0.11f),
                position = Position(x = 0f, y = 0f, z = 0.235f),
                materialInstance = cavity,
            )

            // Pearlescent frame rails and metallic hinge barrels.
            CubeNode(
                size = Size(x = 2.68f, y = 0.045f, z = 0.045f),
                position = Position(x = 0f, y = 1.015f, z = 0.245f),
                materialInstance = glassTrim,
            )
            CubeNode(
                size = Size(x = 2.68f, y = 0.045f, z = 0.045f),
                position = Position(x = 0f, y = -1.015f, z = 0.245f),
                materialInstance = glassTrim,
            )
            CubeNode(
                size = Size(x = 0.045f, y = 1.96f, z = 0.045f),
                position = Position(x = -1.33f, y = 0f, z = 0.245f),
                materialInstance = glassTrim,
            )
            CubeNode(
                size = Size(x = 0.045f, y = 1.96f, z = 0.045f),
                position = Position(x = 1.33f, y = 0f, z = 0.245f),
                materialInstance = glassTrim,
            )
            CylinderNode(
                radius = 0.07f,
                height = 0.34f,
                position = Position(x = -1.34f, y = 0.58f, z = 0.28f),
                materialInstance = gold,
            )
            CylinderNode(
                radius = 0.07f,
                height = 0.34f,
                position = Position(x = -1.34f, y = -0.58f, z = 0.28f),
                materialInstance = gold,
            )

            // The blue System Core remains behind the closed door.
            Node(
                position = Position(x = 0f, y = 0f, z = 0.27f),
                rotation = Rotation(x = 18f, y = 24f * approach, z = 0f),
            ) {
                CubeNode(
                    size = Size(x = 0.66f, y = 0.66f, z = 0.66f),
                    position = Position(x = 0f, y = 0f, z = 0.22f),
                    rotation = Rotation(x = 28f, y = 42f, z = 12f),
                    materialInstance = coreGlass,
                )
                TorusNode(
                    majorRadius = 0.54f,
                    minorRadius = 0.024f,
                    position = Position(x = 0f, y = 0f, z = 0.22f),
                    materialInstance = glassTrim,
                )
                TorusNode(
                    majorRadius = 0.73f,
                    minorRadius = 0.018f,
                    position = Position(x = 0f, y = 0f, z = 0.22f),
                    rotation = Rotation(x = 90f, y = 0f, z = 32f * approach),
                    materialInstance = coreEdge,
                )
                SphereNode(
                    radius = 0.075f,
                    position = Position(x = 0.48f, y = 0.48f, z = 0.25f),
                    materialInstance = gold,
                )
            }

            // One real hinged door. Its lock completes the combination rotation before the door swings.
            Node(
                position = Position(x = -1.12f, y = 0f, z = 0.34f),
                rotation = Rotation(y = -104f * door),
            ) {
                CubeNode(
                    size = Size(x = 2.24f, y = 1.64f, z = 0.13f),
                    position = Position(x = 1.12f, y = 0f, z = 0f),
                    materialInstance = opalDoor,
                )
                CubeNode(
                    size = Size(x = 2.12f, y = 1.52f, z = 0.035f),
                    position = Position(x = 1.12f, y = 0f, z = 0.085f),
                    materialInstance = glassTrim,
                )
                Node(
                    position = Position(x = 1.12f, y = 0f, z = 0.14f),
                    rotation = Rotation(z = 720f * dial),
                ) {
                    TorusNode(
                        majorRadius = 0.44f,
                        minorRadius = 0.036f,
                        materialInstance = roseMetal,
                    )
                    TorusNode(
                        majorRadius = 0.32f,
                        minorRadius = 0.018f,
                        materialInstance = glassTrim,
                    )
                    SphereNode(
                        radius = 0.135f,
                        position = Position(x = 0f, y = 0f, z = 0.025f),
                        materialInstance = coreGlass,
                    )
                    CylinderNode(
                        radius = 0.032f,
                        height = 0.18f,
                        position = Position(x = 0.44f, y = 0f, z = 0.02f),
                        rotation = Rotation(z = 90f),
                        materialInstance = gold,
                    )
                    CylinderNode(
                        radius = 0.032f,
                        height = 0.18f,
                        position = Position(x = -0.44f, y = 0f, z = 0.02f),
                        rotation = Rotation(z = 90f),
                        materialInstance = gold,
                    )
                    CylinderNode(
                        radius = 0.032f,
                        height = 0.18f,
                        position = Position(x = 0f, y = 0.44f, z = 0.02f),
                        rotation = Rotation(x = 90f),
                        materialInstance = gold,
                    )
                    CylinderNode(
                        radius = 0.032f,
                        height = 0.18f,
                        position = Position(x = 0f, y = -0.44f, z = 0.02f),
                        rotation = Rotation(x = 90f),
                        materialInstance = gold,
                    )
                }

                doorBoltPositions.forEach { bolt ->
                    SphereNode(radius = 0.052f, position = bolt, materialInstance = roseMetal)
                }
            }

            // Four small corner studs finish the enclosure without adding visual clutter.
            frameStudPositions.forEach { stud ->
                SphereNode(radius = 0.045f, position = stud, materialInstance = gold)
            }
        }
            }
        } else {
            val outerShape = RoundedCornerShape(30.dp)
            Box(
                Modifier.fillMaxWidth()
                    .height(sceneHeight)
                    .clip(outerShape)
                    .background(Color(0xFFEDE9EF), outerShape)
                    .border(1.dp, Color(0xA8FFFFFF), outerShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(156.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xDDF7F3F7))
                        .border(2.dp, Color(0xFFB8CDD7), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(92.dp)
                            .clip(CircleShape)
                            .background(Color(0xD95FA7C6))
                            .border(3.dp, Color(0xFFE4C17C), CircleShape),
                    )
                }
            }
        }
    }
}
