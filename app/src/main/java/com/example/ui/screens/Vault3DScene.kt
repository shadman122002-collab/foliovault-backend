package com.example.ui.screens

import android.animation.ValueAnimator
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import android.os.Build
import android.view.animation.DecelerateInterpolator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedural OpenGL ES vault scene. The door is real 3D geometry with depth, lighting,
 * a hinged transform, a steel frame, hinge barrels, bolts and a wheel assembly.
 * It intentionally contains no access logic; activation remains server-authorized.
 */
@Composable
fun Vault3DScene(
    open: Boolean,
    displayStatus: VaultDisplayStatus = VaultDisplayStatus.SEALED,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    // Retain the native surface reference so its GL thread follows the Compose lifecycle.
    val viewHolder = androidx.compose.runtime.remember { VaultViewHolder() }
    AndroidView(
        modifier = modifier
            .semantics {
                contentDescription = if (interactive) {
                    "Interactive three-dimensional vault. Drag to rotate and pinch to zoom the view."
                } else {
                    "Three-dimensional vault door with integrated digital keypad."
                }
                stateDescription = displayStatus.accessibleLabel
            },
        factory = { context -> FolioVault3DView(context).also { viewHolder.view = it } },
        update = { view ->
            viewHolder.view = view
            view.setDoorOpen(open)
            view.setDisplayStatus(displayStatus)
            view.setInteractive(interactive)
        },
    )
    DisposableEffect(lifecycleOwner, viewHolder) {
        val observer = LifecycleEventObserver { _, event ->
            viewHolder.view?.let { view ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> view.onResume()
                    Lifecycle.Event.ON_PAUSE -> view.onPause()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // AndroidView can be created after the Activity has already resumed
        // (for example, when the user adds another document). Lifecycle observers
        // do not replay the current state, so explicitly resume the GL surface now.
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewHolder.view?.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewHolder.view?.onPause()
            viewHolder.view?.releaseAnimator()
            viewHolder.view = null
        }
    }
}

enum class VaultDisplayStatus(val accessibleLabel: String) {
    SEALED("Sealed"),
    ENTERING("Entering access code"),
    VERIFYING("Verifying with server"),
    OPENING("Door opening"),
    UNLOCKED("Unlocked"),
    ERROR("Access error"),
}

private class VaultViewHolder {
    var view: FolioVault3DView? = null
}

private class FolioVault3DView(context: Context) : GLSurfaceView(context) {
    private val vaultRenderer = VaultRenderer()
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var lastPinchDistance = 0f
    @Volatile private var isInteractive = true

    fun setInteractive(enabled: Boolean) {
        isInteractive = enabled
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isInteractive) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                lastPinchDistance = 0f
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount >= 2) {
                    lastPinchDistance = pointerDistance(event)
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount >= 2) {
                    val distance = pointerDistance(event)
                    if (lastPinchDistance > 0f && distance > 0f) {
                        // Pinch zoom changes camera distance, not the vault's physical geometry.
                        zoomBy((lastPinchDistance - distance) * 0.012f)
                    }
                    lastPinchDistance = distance
                    return true
                }
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                lastTouchX = event.x
                lastTouchY = event.y
                if (dx != 0f || dy != 0f) orbitBy(dx, dy)
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                lastPinchDistance = 0f
                val remaining = if (event.actionIndex == 0) 1 else 0
                if (remaining < event.pointerCount) {
                    lastTouchX = event.getX(remaining)
                    lastTouchY = event.getY(remaining)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                lastPinchDistance = 0f
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun pointerDistance(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return sqrt(dx * dx + dy * dy)
    }
    private var doorAnimator: ValueAnimator? = null
    private var targetOpen = false

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setPreserveEGLContextOnPause(true)
        setRenderer(vaultRenderer)
        renderMode = RENDERMODE_WHEN_DIRTY
        setZOrderOnTop(false)
        requestRender()
    }

    fun setDoorOpen(open: Boolean) {
        if (targetOpen == open) return
        targetOpen = open
        doorAnimator?.cancel()
        val start = vaultRenderer.openFraction
        val target = if (open) 1f else 0f
        val duration = if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) 0L else 1050L
        doorAnimator = ValueAnimator.ofFloat(start, target).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                vaultRenderer.openFraction = it.animatedValue as Float
                requestRender()
            }
            start()
        }
    }

    fun setDisplayStatus(status: VaultDisplayStatus) {
        vaultRenderer.displayStatus = status
        requestRender()
    }

    fun orbitBy(deltaX: Float, deltaY: Float) {
        if (!isInteractive) return
        queueEvent {
            vaultRenderer.orbitBy(deltaX, deltaY)
            requestRender()
        }
    }

    private fun zoomBy(distanceDelta: Float) {
        if (!isInteractive) return
        queueEvent {
            vaultRenderer.zoomBy(distanceDelta)
            requestRender()
        }
    }

    fun releaseAnimator() {
        doorAnimator?.cancel()
        doorAnimator = null
    }
}

private class VaultRenderer : GLSurfaceView.Renderer {
    @Volatile var openFraction: Float = 0f
    @Volatile var displayStatus: VaultDisplayStatus = VaultDisplayStatus.SEALED

    private val sealedDisplayColor = floatArrayOf(0.54f, 0.49f, 0.39f)
    private val enteringDisplayColor = floatArrayOf(0.88f, 0.65f, 0.32f)
    private val verifyingDisplayColor = floatArrayOf(1.00f, 0.78f, 0.38f)
    private val openingDisplayColor = floatArrayOf(1.00f, 0.68f, 0.30f)
    private val unlockedDisplayColor = floatArrayOf(1.00f, 0.84f, 0.52f)
    private val errorDisplayColor = floatArrayOf(0.92f, 0.26f, 0.28f)

    private var program = 0
    private var positionHandle = 0
    private var normalHandle = 0
    private var mvpHandle = 0
    private var modelHandle = 0
    private var normalMatrixHandle = 0
    private var colorHandle = 0
    private var cameraHandle = 0
    private var cameraDistance = 8.8f
    @Volatile private var cameraYawDegrees = 8f
    @Volatile private var cameraPitchDegrees = 1.5f

    private lateinit var cube: Mesh
    private lateinit var wheelRing: Mesh
    private lateinit var hingeCylinder: Mesh
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    // Renderer-owned scratch matrices avoid allocating dozens of arrays per frame.
    private val identityMatrix = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    private val doorModelScratch = FloatArray(16)
    private val wheelModelScratch = FloatArray(16)
    private val modelScratch = FloatArray(16)
    private val spokeScratch = FloatArray(16)
    private val mvpScratch = FloatArray(16)
    private val inverseScratch = FloatArray(16)
    private val normalScratch = FloatArray(16)

    override fun onSurfaceCreated(gl: javax.microedition.khronos.opengles.GL10?, config: javax.microedition.khronos.egl.EGLConfig?) {
        GLES20.glClearColor(0.008f, 0.009f, 0.014f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal")
        mvpHandle = GLES20.glGetUniformLocation(program, "uMvp")
        modelHandle = GLES20.glGetUniformLocation(program, "uModel")
        normalMatrixHandle = GLES20.glGetUniformLocation(program, "uNormal")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")
        cameraHandle = GLES20.glGetUniformLocation(program, "uCameraPosition")
        cube = createCubeMesh()
        wheelRing = createTorusMesh(0.62f, 0.075f, 36, 12)
        hingeCylinder = createCylinderMesh(0.14f, 0.23f, 24)
    }

    override fun onSurfaceChanged(gl: javax.microedition.khronos.opengles.GL10?, width: Int, height: Int) {
        val safeWidth = width.coerceAtLeast(1)
        val safeHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, safeWidth, safeHeight)
        val aspect = safeWidth.toFloat() / safeHeight.toFloat()
        // Fit the armored door's width on narrow portrait screens instead of cropping its frame.
        cameraDistance = maxOf(6.7f, 3.9f / (0.728f * aspect.coerceAtLeast(0.1f)))
        Matrix.perspectiveM(projection, 0, 40f, aspect, 0.1f, 40f)
        updateCameraView()
    }

    fun orbitBy(deltaX: Float, deltaY: Float) {
        cameraYawDegrees = (cameraYawDegrees + deltaX * 0.42f).coerceIn(-38f, 38f)
        cameraPitchDegrees = (cameraPitchDegrees - deltaY * 0.32f).coerceIn(-16f, 18f)
        updateCameraView()
    }

    fun zoomBy(distanceDelta: Float) {
        cameraDistance = (cameraDistance + distanceDelta).coerceIn(5.2f, 12f)
        updateCameraView()
    }

    private fun updateCameraView() {
        val yaw = Math.toRadians(cameraYawDegrees.toDouble())
        val pitch = Math.toRadians(cameraPitchDegrees.toDouble())
        val cosPitch = kotlin.math.cos(pitch)
        val eyeX = (kotlin.math.sin(yaw) * cosPitch * cameraDistance).toFloat()
        val eyeY = (kotlin.math.sin(pitch) * cameraDistance).toFloat()
        val eyeZ = (kotlin.math.cos(yaw) * cosPitch * cameraDistance).toFloat()
        Matrix.setLookAtM(view, 0, eyeX, eyeY, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, projection, 0, view, 0)
    }

    override fun onDrawFrame(gl: javax.microedition.khronos.opengles.GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0) return
        GLES20.glUseProgram(program)

        // A deep architectural wall and floor give the vault a physical room scale.
        drawCube(identity(), 0f, 0f, -1.28f, 6.6f, 6.2f, 0.48f, floatArrayOf(0.035f, 0.055f, 0.082f))
        val wallRib = floatArrayOf(0.075f, 0.105f, 0.15f)
        drawCube(identity(), -2.48f, 0f, -0.78f, 0.16f, 5.7f, 0.24f, wallRib)
        drawCube(identity(), 2.48f, 0f, -0.78f, 0.16f, 5.7f, 0.24f, wallRib)
        drawCube(identity(), 0f, 2.62f, -0.78f, 5.1f, 0.16f, 0.24f, wallRib)
        drawCube(identity(), 0f, -2.62f, -0.78f, 5.1f, 0.16f, 0.24f, wallRib)
        drawCube(identity(), 0f, -2.55f, 0.18f, 6.4f, 0.22f, 2.6f, floatArrayOf(0.055f, 0.075f, 0.105f))
        for (seam in -2..2) {
            drawCube(
                identity(),
                seam * 1.12f,
                -2.43f,
                0.40f,
                0.018f,
                0.015f,
                2.2f,
                floatArrayOf(0.12f, 0.16f, 0.21f),
            )
        }

        // Dark recessed chamber behind the door. A restrained amber core becomes visible
        // only after the armored leaf reaches its fully-open position, giving the reveal a warm interior glow.
        drawCube(identity(), 0f, 0f, -0.62f, 3.35f, 4.55f, 0.55f, floatArrayOf(0.025f, 0.045f, 0.075f))
        val interiorIntensity = if (openFraction >= 0.96f) 1f else 0f
        drawCube(
            identity(),
            0f,
            0f,
            -0.24f,
            2.88f,
            4.02f,
            0.045f,
            floatArrayOf(
                0.025f + interiorIntensity * 0.34f,
                0.028f + interiorIntensity * 0.19f,
                0.035f + interiorIntensity * 0.075f,
            ),
        )

        val frameColor = floatArrayOf(0.34f, 0.43f, 0.55f)
        val frameDark = floatArrayOf(0.10f, 0.16f, 0.24f)
        // Deep steel surround and four structural beams.
        drawCube(identity(), -1.78f, 0f, -0.05f, 0.32f, 4.82f, 0.72f, frameColor)
        drawCube(identity(), 1.78f, 0f, -0.05f, 0.32f, 4.82f, 0.72f, frameColor)
        drawCube(identity(), 0f, 2.25f, -0.05f, 3.85f, 0.32f, 0.72f, frameColor)
        drawCube(identity(), 0f, -2.25f, -0.05f, 3.85f, 0.32f, 0.72f, frameColor)
        drawCube(identity(), 0f, 0f, -0.32f, 3.30f, 4.48f, 0.16f, frameDark)

        // The steel leaf rotates around its left hinge in true 3D space.
        val doorWidth = 3.18f
        Matrix.setIdentityM(doorModelScratch, 0)
        val doorModel = doorModelScratch
        Matrix.translateM(doorModel, 0, -doorWidth / 2f, 0f, 0f)
        Matrix.rotateM(doorModel, 0, openFraction.coerceIn(0f, 1f) * 95f, 0f, 1f, 0f)
        Matrix.translateM(doorModel, 0, doorWidth / 2f, 0f, 0f)
        drawCube(doorModel, 0f, 0f, 0f, doorWidth, 4.18f, 0.42f, floatArrayOf(0.105f, 0.115f, 0.145f))

        // Recessed door panels, raised bevels and central steel wheel.
        drawCube(doorModel, 0f, 0f, 0.225f, 2.94f, 3.94f, 0.055f, floatArrayOf(0.22f, 0.225f, 0.24f))
        drawCube(doorModel, 0f, 0f, 0.265f, 2.72f, 3.72f, 0.045f, floatArrayOf(0.075f, 0.085f, 0.11f))
        // Raised edge rails catch the key light and define the armored door's thickness.
        val bevelColor = floatArrayOf(0.62f, 0.47f, 0.27f)
        drawCube(doorModel, 0f, 1.98f, 0.29f, 3.02f, 0.075f, 0.085f, bevelColor)
        drawCube(doorModel, 0f, -1.98f, 0.29f, 3.02f, 0.075f, 0.085f, bevelColor)
        drawCube(doorModel, -1.47f, 0f, 0.29f, 0.075f, 3.92f, 0.085f, bevelColor)
        drawCube(doorModel, 1.47f, 0f, 0.29f, 0.075f, 3.92f, 0.085f, bevelColor)
        for (row in -1..1) {
            for (col in -1..1) {
                if (row == 0 && col == 0) continue
                drawCube(doorModel, col * 0.82f, row * 1.08f, 0.30f, 0.64f, 0.82f, 0.055f, floatArrayOf(0.22f, 0.31f, 0.43f))
            }
        }

        System.arraycopy(doorModel, 0, wheelModelScratch, 0, 16)
        Matrix.translateM(wheelModelScratch, 0, 0f, 0f, 0.355f)
        Matrix.rotateM(wheelModelScratch, 0, openFraction.coerceIn(0f, 1f) * 150f, 0f, 0f, 1f)
        val wheelModel = wheelModelScratch
        drawTorus(wheelModel, 0f, 0f, 0f, wheelRing, floatArrayOf(0.82f, 0.68f, 0.46f))
        drawCube(wheelModel, 0f, 0f, 0f, 0.18f, 1.12f, 0.075f, floatArrayOf(0.88f, 0.73f, 0.48f))
        for (angle in 0 until 6) {
            val radians = Math.toRadians(angle * 60.0).toFloat()
            val x = cos(radians) * 0.43f
            val y = sin(radians) * 0.43f
            System.arraycopy(wheelModel, 0, spokeScratch, 0, 16)
            val spoke = spokeScratch
            Matrix.translateM(spoke, 0, x, y, 0f)
            Matrix.rotateM(spoke, 0, angle * 60f, 0f, 0f, 1f)
            Matrix.scaleM(spoke, 0, 0.10f, 0.72f, 0.075f)
            drawMesh(cube, spoke, floatArrayOf(0.72f, 0.56f, 0.34f))
        }
        drawCube(wheelModel, 0f, 0f, 0.08f, 0.42f, 0.42f, 0.13f, floatArrayOf(0.96f, 0.82f, 0.56f))
        // Lock-wheel perimeter fasteners add a machined, layered metal profile.
        for (angle in 0 until 8) {
            val radians = Math.toRadians(angle * 45.0).toFloat()
            drawCube(
                doorModel,
                cos(radians) * 0.70f,
                sin(radians) * 0.70f,
                0.365f,
                0.075f,
                0.075f,
                0.07f,
                floatArrayOf(0.55f, 0.66f, 0.78f),
            )
        }

        // A recessed electronic access module is physically mounted on the door leaf.
        // Compose's server-gated keypad is aligned over this plate in ActivationScreen.
        drawCube(doorModel, 1.08f, 0.68f, 0.34f, 0.90f, 1.62f, 0.11f, floatArrayOf(0.10f, 0.16f, 0.24f))
        drawCube(doorModel, 1.08f, 1.30f, 0.405f, 0.72f, 0.40f, 0.045f, floatArrayOf(0.34f, 0.43f, 0.54f))
        drawCube(doorModel, 1.08f, 1.30f, 0.435f, 0.62f, 0.30f, 0.025f, floatArrayOf(0.015f, 0.055f, 0.075f))
        // The physical display changes state, but never renders or retains the access code.
        val displayColor = when (displayStatus) {
            VaultDisplayStatus.SEALED -> sealedDisplayColor
            VaultDisplayStatus.ENTERING -> enteringDisplayColor
            VaultDisplayStatus.VERIFYING -> verifyingDisplayColor
            VaultDisplayStatus.OPENING -> openingDisplayColor
            VaultDisplayStatus.UNLOCKED -> unlockedDisplayColor
            VaultDisplayStatus.ERROR -> errorDisplayColor
        }
        for (segment in 0 until 5) {
            drawCube(
                doorModel,
                0.88f + segment * 0.10f,
                1.30f,
                0.455f,
                0.065f,
                0.018f,
                0.012f,
                displayColor,
            )
        }
        // Raised metallic keypad keys remain visible around the overlay's edge.
        for (row in 0 until 4) {
            for (column in 0 until 3) {
                val keyColor = when {
                    row == 3 && column == 2 -> floatArrayOf(0.18f, 0.52f, 0.42f)
                    row == 3 && column == 0 -> floatArrayOf(0.48f, 0.32f, 0.20f)
                    else -> floatArrayOf(0.42f, 0.52f, 0.64f)
                }
                drawCube(
                    doorModel,
                    0.82f + column * 0.26f,
                    0.78f - row * 0.25f,
                    0.405f,
                    0.18f,
                    0.17f,
                    0.055f,
                    keyColor,
                )
            }
        }

        // Hinges remain anchored to the frame while the door leaf swings away.
        for (y in listOf(-1.42f, 0f, 1.42f)) {
            drawCube(identity(), -1.72f, y, 0.34f, 0.18f, 0.46f, 0.30f, floatArrayOf(0.66f, 0.75f, 0.85f))
            drawCube(identity(), -1.72f, y, 0.34f, 0.22f, 0.13f, 0.34f, floatArrayOf(0.25f, 0.35f, 0.48f))
            drawCylinder(identity(), -1.72f, y, 0.42f, hingeCylinder, floatArrayOf(0.72f, 0.80f, 0.88f))
        }

        // Visible armored bolts around the frame perimeter.
        for (i in 0 until 7) {
            val y = -1.72f + i * 0.57f
            drawCube(identity(), -1.77f, y, 0.36f, 0.10f, 0.12f, 0.10f, floatArrayOf(0.78f, 0.85f, 0.92f))
            drawCube(identity(), 1.77f, y, 0.36f, 0.10f, 0.12f, 0.10f, floatArrayOf(0.78f, 0.85f, 0.92f))
        }
    }

    private fun drawCube(parent: FloatArray, x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, color: FloatArray) {
        System.arraycopy(parent, 0, modelScratch, 0, 16)
        Matrix.translateM(modelScratch, 0, x, y, z)
        Matrix.scaleM(modelScratch, 0, sx, sy, sz)
        drawMesh(cube, modelScratch, color)
    }

    private fun drawCylinder(parent: FloatArray, x: Float, y: Float, z: Float, mesh: Mesh, color: FloatArray) {
        System.arraycopy(parent, 0, modelScratch, 0, 16)
        Matrix.translateM(modelScratch, 0, x, y, z)
        drawMesh(mesh, modelScratch, color)
    }

    private fun drawTorus(parent: FloatArray, x: Float, y: Float, z: Float, mesh: Mesh, color: FloatArray) {
        System.arraycopy(parent, 0, modelScratch, 0, 16)
        Matrix.translateM(modelScratch, 0, x, y, z)
        drawMesh(mesh, modelScratch, color)
    }

    private fun drawMesh(mesh: Mesh, model: FloatArray, color: FloatArray) {
        Matrix.multiplyMM(mvpScratch, 0, vp, 0, model, 0)
        if (Matrix.invertM(inverseScratch, 0, model, 0)) Matrix.transposeM(normalScratch, 0, inverseScratch, 0)
        else Matrix.setIdentityM(normalScratch, 0)

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpScratch, 0)
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, model, 0)
        GLES20.glUniformMatrix4fv(normalMatrixHandle, 1, false, normalScratch, 0)
        GLES20.glUniform3fv(colorHandle, 1, color, 0)
        val yaw = Math.toRadians(cameraYawDegrees.toDouble())
        val pitch = Math.toRadians(cameraPitchDegrees.toDouble())
        val cosPitch = kotlin.math.cos(pitch)
        GLES20.glUniform3f(
            cameraHandle,
            (kotlin.math.sin(yaw) * cosPitch * cameraDistance).toFloat(),
            (kotlin.math.sin(pitch) * cameraDistance).toFloat(),
            (kotlin.math.cos(yaw) * cosPitch * cameraDistance).toFloat(),
        )

        mesh.vertices.position(0)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 24, mesh.vertices)
        GLES20.glEnableVertexAttribArray(positionHandle)
        mesh.vertices.position(3)
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, 24, mesh.vertices)
        GLES20.glEnableVertexAttribArray(normalHandle)
        mesh.vertices.position(0)
        mesh.indices.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indices)
    }

    private fun identity() = identityMatrix

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val result = GLES20.glCreateProgram()
        GLES20.glAttachShader(result, vertex)
        GLES20.glAttachShader(result, fragment)
        GLES20.glLinkProgram(result)
        val status = IntArray(1)
        GLES20.glGetProgramiv(result, GLES20.GL_LINK_STATUS, status, 0)
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)
        return if (status[0] == GLES20.GL_TRUE) result else 0
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        return shader
    }

    private data class Mesh(val vertices: FloatBuffer, val indices: ShortBuffer, val indexCount: Int)

    private fun createCubeMesh(): Mesh {
        val vertices = ArrayList<Float>(144)
        val indices = ArrayList<Short>(36)
        val faces = listOf(
            Face(floatArrayOf(0f, 0f, 1f), arrayOf(floatArrayOf(-0.5f,-0.5f,0.5f),floatArrayOf(0.5f,-0.5f,0.5f),floatArrayOf(0.5f,0.5f,0.5f),floatArrayOf(-0.5f,0.5f,0.5f))),
            Face(floatArrayOf(0f,0f,-1f), arrayOf(floatArrayOf(0.5f,-0.5f,-0.5f),floatArrayOf(-0.5f,-0.5f,-0.5f),floatArrayOf(-0.5f,0.5f,-0.5f),floatArrayOf(0.5f,0.5f,-0.5f))),
            Face(floatArrayOf(1f,0f,0f), arrayOf(floatArrayOf(0.5f,-0.5f,0.5f),floatArrayOf(0.5f,-0.5f,-0.5f),floatArrayOf(0.5f,0.5f,-0.5f),floatArrayOf(0.5f,0.5f,0.5f))),
            Face(floatArrayOf(-1f,0f,0f), arrayOf(floatArrayOf(-0.5f,-0.5f,-0.5f),floatArrayOf(-0.5f,-0.5f,0.5f),floatArrayOf(-0.5f,0.5f,0.5f),floatArrayOf(-0.5f,0.5f,-0.5f))),
            Face(floatArrayOf(0f,1f,0f), arrayOf(floatArrayOf(-0.5f,0.5f,0.5f),floatArrayOf(0.5f,0.5f,0.5f),floatArrayOf(0.5f,0.5f,-0.5f),floatArrayOf(-0.5f,0.5f,-0.5f))),
            Face(floatArrayOf(0f,-1f,0f), arrayOf(floatArrayOf(-0.5f,-0.5f,-0.5f),floatArrayOf(0.5f,-0.5f,-0.5f),floatArrayOf(0.5f,-0.5f,0.5f),floatArrayOf(-0.5f,-0.5f,0.5f))),
        )
        var base = 0
        for (face in faces) {
            for (point in face.points) {
                vertices.add(point[0]); vertices.add(point[1]); vertices.add(point[2])
                vertices.add(face.normal[0]); vertices.add(face.normal[1]); vertices.add(face.normal[2])
            }
            indices.add(base.toShort()); indices.add((base + 1).toShort()); indices.add((base + 2).toShort())
            indices.add(base.toShort()); indices.add((base + 2).toShort()); indices.add((base + 3).toShort())
            base += 4
        }
        return mesh(vertices, indices)
    }

    private data class Face(val normal: FloatArray, val points: Array<FloatArray>)

    private fun createCylinderMesh(radius: Float, halfHeight: Float, segments: Int): Mesh {
        val vertices = mutableListOf<Float>()
        val indices = mutableListOf<Short>()
        for (i in 0..segments) {
            val angle = 2.0 * Math.PI * i / segments
            val x = cos(angle).toFloat()
            val z = sin(angle).toFloat()
            vertices += listOf(radius * x, -halfHeight, radius * z, x, 0f, z)
            vertices += listOf(radius * x, halfHeight, radius * z, x, 0f, z)
        }
        for (i in 0 until segments) {
            val bottom = (i * 2).toShort()
            val top = (i * 2 + 1).toShort()
            val nextBottom = ((i + 1) * 2).toShort()
            val nextTop = ((i + 1) * 2 + 1).toShort()
            indices += listOf(bottom, nextBottom, top, top, nextBottom, nextTop)
        }

        val topCenter = (vertices.size / 6).toShort()
        vertices += listOf(0f, halfHeight, 0f, 0f, 1f, 0f)
        val topRingStart = vertices.size / 6
        for (i in 0..segments) {
            val angle = 2.0 * Math.PI * i / segments
            vertices += listOf(radius * cos(angle).toFloat(), halfHeight, radius * sin(angle).toFloat(), 0f, 1f, 0f)
        }
        for (i in 0 until segments) {
            indices += listOf(topCenter, (topRingStart + i + 1).toShort(), (topRingStart + i).toShort())
        }

        val bottomCenter = (vertices.size / 6).toShort()
        vertices += listOf(0f, -halfHeight, 0f, 0f, -1f, 0f)
        val bottomRingStart = vertices.size / 6
        for (i in 0..segments) {
            val angle = 2.0 * Math.PI * i / segments
            vertices += listOf(radius * cos(angle).toFloat(), -halfHeight, radius * sin(angle).toFloat(), 0f, -1f, 0f)
        }
        for (i in 0 until segments) {
            indices += listOf(bottomCenter, (bottomRingStart + i).toShort(), (bottomRingStart + i + 1).toShort())
        }
        return mesh(vertices, indices)
    }

    private fun createTorusMesh(majorRadius: Float, tubeRadius: Float, majorSegments: Int, minorSegments: Int): Mesh {
        val vertices = ArrayList<Float>()
        val indices = ArrayList<Short>()
        for (i in 0..majorSegments) {
            val u = 2.0 * Math.PI * i / majorSegments
            for (j in 0..minorSegments) {
                val v = 2.0 * Math.PI * j / minorSegments
                val cv = cos(v).toFloat()
                val sv = sin(v).toFloat()
                val cu = cos(u).toFloat()
                val su = sin(u).toFloat()
                val radial = majorRadius + tubeRadius * cv
                vertices.add(radial * cu); vertices.add(radial * su); vertices.add(tubeRadius * sv)
                vertices.add(cv * cu); vertices.add(cv * su); vertices.add(sv)
            }
        }
        val stride = minorSegments + 1
        for (i in 0 until majorSegments) {
            for (j in 0 until minorSegments) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                indices.add(a); indices.add(b); indices.add(c)
                indices.add(a); indices.add(c); indices.add(d)
            }
        }
        return mesh(vertices, indices)
    }

    private fun mesh(vertexValues: List<Float>, indexValues: List<Short>): Mesh {
        val vertexBuffer = ByteBuffer.allocateDirect(vertexValues.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vertexValues.forEach { vertexBuffer.put(it) }
        vertexBuffer.position(0)
        val indexBuffer = ByteBuffer.allocateDirect(indexValues.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        indexValues.forEach { indexBuffer.put(it) }
        indexBuffer.position(0)
        return Mesh(vertexBuffer, indexBuffer, indexValues.size)
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform mat4 uNormal;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            varying vec3 vPosition;
            void main() {
                vec4 world = uModel * vec4(aPosition, 1.0);
                vPosition = world.xyz;
                vNormal = normalize((uNormal * vec4(aNormal, 0.0)).xyz);
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """
        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uCameraPosition;
            varying vec3 vNormal;
            varying vec3 vPosition;
            void main() {
                vec3 n = normalize(vNormal);
                // Warm architectural key light with a cool low-level fill keeps the
                // black steel readable while the open chamber emits amber light.
                vec3 keyLight = normalize(vec3(-0.45, 0.75, 0.85));
                vec3 fillLight = normalize(vec3(0.72, 0.18, 0.38));
                vec3 keyTint = vec3(1.0, 0.76, 0.52);
                vec3 fillTint = vec3(0.48, 0.60, 0.76);
                float diffuse = max(dot(n, keyLight), 0.0);
                float fill = max(dot(n, fillLight), 0.0);
                vec3 viewDir = normalize(uCameraPosition - vPosition);
                vec3 halfDir = normalize(keyLight + viewDir);
                float specular = pow(max(dot(n, halfDir), 0.0), 36.0) * 0.46;
                float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0) * 0.16;
                vec3 illumination = vec3(0.16) + keyTint * (diffuse * 0.62) + fillTint * (fill * 0.18);
                vec3 rim = vec3(0.24, 0.14, 0.065) * fresnel;
                gl_FragColor = vec4(uColor * illumination + keyTint * specular + rim, 1.0);
            }
        """
    }
}
