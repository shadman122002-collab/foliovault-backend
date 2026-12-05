package com.example.ui.screens.redesign

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import java.util.concurrent.atomic.AtomicReference
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.ui.designsystem.FolioVaultGlassSurface
import com.example.ui.designsystem.FolioVaultPalette
import com.example.ui.designsystem.FolioVaultShape
import com.example.ui.profile.LocalOwnerAvatarStore
import com.example.ui.viewmodel.OwnerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

@Composable
fun OwnerProfileScreen(
    state: OwnerUiState,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { LocalOwnerAvatarStore(context) }
    var savedAvatar by remember { mutableStateOf<Bitmap?>(null) }
    var selectedImage by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isSaving by remember { mutableStateOf(false) }
    var confirmRemovePhoto by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var avatarLimitKb by remember { mutableIntStateOf(store.maxAvatarBytes / 1024) }
    val latestSavedAvatar by rememberUpdatedState(savedAvatar)
    val latestSelectedImage by rememberUpdatedState(selectedImage)
    var activeBitmapWorkJob by remember { mutableStateOf<Job?>(null) }
    val latestBitmapWorkJob by rememberUpdatedState(activeBitmapWorkJob)
    val pendingAvatarLoad = remember { AtomicReference<Bitmap?>(null) }
    val pendingImageDecode = remember { AtomicReference<Bitmap?>(null) }
    var isLoadingImage by remember { mutableStateOf(false) }
    val viewportSizePx = with(density) { CROP_VIEWPORT_DP.dp.toPx() }

    DisposableEffect(Unit) {
        onDispose {
            pendingAvatarLoad.getAndSet(null)?.takeIf { !it.isRecycled }?.recycle()
            pendingImageDecode.getAndSet(null)?.takeIf { !it.isRecycled }?.recycle()

            val saved = latestSavedAvatar
            saved?.takeIf { !it.isRecycled }?.recycle()

            val selected = latestSelectedImage?.takeIf { it !== saved }
            if (selected != null && !selected.isRecycled) {
                val work = latestBitmapWorkJob?.takeIf { it.isActive }
                if (work != null) {
                    work.invokeOnCompletion {
                        if (!selected.isRecycled) selected.recycle()
                    }
                } else {
                    selected.recycle()
                }
            }
        }
    }

    LaunchedEffect(store) {
        var loaded: Bitmap? = null
        try {
            loaded = withContext(Dispatchers.IO) {
                store.load().also { pendingAvatarLoad.set(it) }
            }
            pendingAvatarLoad.compareAndSet(loaded, null)
            savedAvatar = loaded
            loaded = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = "The saved profile photo could not be loaded."
        } finally {
            loaded?.takeIf { !it.isRecycled }?.recycle()
            pendingAvatarLoad.getAndSet(null)?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            message = null
            error = null
            isLoadingImage = true
            scope.launch {
                var decoded: Bitmap? = null
                try {
                    decoded = withContext(Dispatchers.IO) {
                        decodeBoundedImage(context, uri).also { pendingImageDecode.set(it) }
                    }
                    pendingImageDecode.compareAndSet(decoded, null)
                    if (decoded == null) {
                        error = "This image could not be opened. Choose another image."
                    } else {
                        selectedImage?.takeIf { it !== savedAvatar }?.recycle()
                        selectedImage = decoded
                        decoded = null
                        zoom = 1f
                        offsetX = 0f
                        offsetY = 0f
                        error = null
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    error = "This image could not be opened. Choose another image."
                } finally {
                    decoded?.takeIf { !it.isRecycled }?.recycle()
                    pendingImageDecode.getAndSet(null)?.takeIf { !it.isRecycled }?.recycle()
                    isLoadingImage = false
                }
            }
        }
    }

    val identityCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = Color(0xF7FFFFFF),
            elevation = 5.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFDFF5FF), Color(0xFFB8D8FF), Color(0xFF6B9FE6)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val avatar = savedAvatar
                    if (avatar != null && !avatar.isRecycled) {
                        Image(
                            bitmap = avatar.asImageBitmap(),
                            contentDescription = "Owner profile photo stored on this device",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    } else {
                        PremiumDefaultOwnerAvatar(Modifier.size(100.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Owner account", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Credential version ${state.credentialVersion}",
                    style = MaterialTheme.typography.labelMedium,
                    color = FolioVaultPalette.InkSecondary,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { imagePicker.launch("image/*") },
                    enabled = !isSaving && !isLoadingImage,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    if (isLoadingImage) {
                        CircularProgressIndicator(
                            Modifier.size(17.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        when {
                            isLoadingImage -> "Preparing photo…"
                            savedAvatar == null -> "Choose profile photo"
                            else -> "Change profile photo"
                        },
                    )
                }
                if (savedAvatar != null) {
                    OutlinedButton(
                        onClick = { confirmRemovePhoto = true },
                        enabled = !isSaving && !isLoadingImage,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        shape = FolioVaultShape.capsule,
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(7.dp))
                        Text("Remove photo")
                    }
                }
                Text(
                    "Your profile image is stored privately on this device. It does not change or synchronize your Owner authentication identity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }

    val profileSettingsCard: @Composable () -> Unit = {
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
            elevation = 3.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = FolioVaultPalette.CoreBlueDeep,
                    )
                    Spacer(Modifier.width(9.dp))
                    Text("Local profile settings", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "Choose the maximum size for the next saved portrait. Smaller limits reduce local storage use.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 9.dp),
                )
                Text(
                    "${avatarLimitKb} KB",
                    style = MaterialTheme.typography.titleLarge,
                    color = FolioVaultPalette.CoreBlueDeep,
                    modifier = Modifier.padding(top = 15.dp),
                )
                Slider(
                    value = avatarLimitKb.toFloat(),
                    onValueChange = { value -> avatarLimitKb = value.roundToInt() },
                    onValueChangeFinished = {
                        store.updateMaxAvatarBytes(avatarLimitKb * 1024)
                    },
                    enabled = !isSaving,
                    valueRange = 128f..1024f,
                    steps = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("128 KB", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                    Text("1 MB", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                }
                message?.let {
                    Text(
                        it,
                        color = FolioVaultPalette.Success,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                error?.let {
                    Text(
                        it,
                        color = FolioVaultPalette.Danger,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Divider(color = FolioVaultPalette.Mist, modifier = Modifier.padding(vertical = 18.dp))
                Text("Account security", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Owner access is verified by the vault server and passphrase. The profile photo is only a local visual preference.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioVaultPalette.InkSecondary,
                    modifier = Modifier.padding(top = 7.dp),
                )
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.align(Alignment.End).padding(top = 7.dp),
                    enabled = !state.isBusy && !isSaving && !isLoadingImage,
                ) {
                    Text("Sign out")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 1080.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Text("Owner profile", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your local profile appearance",
            color = FolioVaultPalette.InkSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(24.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 860.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.weight(1.08f)) {
                        identityCard()
                    }
                    Box(Modifier.weight(0.92f)) {
                        profileSettingsCard()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    identityCard()
                    profileSettingsCard()
                }
            }
        }
    }

    if (confirmRemovePhoto) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) confirmRemovePhoto = false },
            title = { Text("Remove local profile photo?") },
            text = {
                Text("This deletes the portrait stored on this device. It does not change your Owner account or authentication.")
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        confirmRemovePhoto = false
                        scope.launch {
                            isSaving = true
                            message = null
                            error = null
                            try {
                                val deleted = withContext(Dispatchers.IO) { store.delete() }
                                if (deleted) {
                                    savedAvatar?.takeIf { !it.isRecycled }?.recycle()
                                    savedAvatar = null
                                    message = "Local profile photo removed."
                                } else {
                                    error = "The local profile photo could not be removed."
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                error = "The local profile photo could not be removed."
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                ) {
                    Text("Remove photo", color = FolioVaultPalette.Danger)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = { confirmRemovePhoto = false },
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    selectedImage?.let { source ->
        AlertDialog(
            onDismissRequest = {
                if (!isSaving) {
                    selectedImage = null
                    if (!source.isRecycled) source.recycle()
                }
            },
            title = { Text("Adjust profile photo") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Drag to position. Pinch or use the slider to zoom.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    val currentZoom by rememberUpdatedState(zoom)
                    val currentOffsetX by rememberUpdatedState(offsetX)
                    val currentOffsetY by rememberUpdatedState(offsetY)
                    Box(
                        modifier = Modifier
                            .size(CROP_VIEWPORT_DP.dp)
                            .clip(CircleShape)
                            .background(FolioVaultPalette.Mist)
                            .pointerInput(source, isSaving) {
                                if (!isSaving) {
                                    detectTransformGestures { _, pan, zoomChange, _ ->
                                        val nextZoom = (currentZoom * zoomChange).coerceIn(1f, 3f)
                                        val nextScale = max(viewportSizePx / source.width, viewportSizePx / source.height) * nextZoom
                                        val limitX = max(0f, (source.width * nextScale - viewportSizePx) / 2f)
                                        val limitY = max(0f, (source.height * nextScale - viewportSizePx) / 2f)
                                        zoom = nextZoom
                                        offsetX = (currentOffsetX + pan.x).coerceIn(-limitX, limitX)
                                        offsetY = (currentOffsetY + pan.y).coerceIn(-limitY, limitY)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = source.asImageBitmap(),
                            contentDescription = "Adjustable profile photo crop preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = zoom,
                                    scaleY = zoom,
                                    translationX = offsetX,
                                    translationY = offsetY,
                                ),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Zoom", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = zoom,
                        onValueChange = { value ->
                            zoom = value
                            val scale = max(viewportSizePx / source.width, viewportSizePx / source.height) * zoom
                            val limitX = max(0f, (source.width * scale - viewportSizePx) / 2f)
                            val limitY = max(0f, (source.height * scale - viewportSizePx) / 2f)
                            offsetX = offsetX.coerceIn(-limitX, limitX)
                            offsetY = offsetY.coerceIn(-limitY, limitY)
                        },
                        valueRange = 1f..3f,
                        enabled = !isSaving,
                    )
                    Text("Saved locally as a compressed square portrait (up to ${store.maxAvatarBytes / 1024} KB).", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        val saveJob = scope.launch {
                            isSaving = true
                            var cropped: Bitmap? = null
                            try {
                                val zoomAtSave = zoom
                                val offsetXAtSave = offsetX
                                val offsetYAtSave = offsetY
                                error = null
                                cropped = withContext(Dispatchers.IO) {
                                    renderSquareCrop(source, zoomAtSave, offsetXAtSave, offsetYAtSave, viewportSizePx)
                                }
                                val success = withContext(Dispatchers.IO) { store.save(cropped) }
                                if (success) {
                                    val loaded = withContext(Dispatchers.IO) { store.load() }
                                    if (loaded == null) {
                                        error = "The photo was written, but the saved image could not be verified. Your current preview was kept."
                                    } else {
                                        savedAvatar?.takeIf { !it.isRecycled }?.recycle()
                                        savedAvatar = loaded
                                        message = "Profile photo saved on this device."
                                        error = null
                                        selectedImage = null
                                        if (!source.isRecycled) source.recycle()
                                    }
                                } else {
                                    error = "The photo could not be compressed below ${store.maxAvatarBytes / 1024} KB. Choose a smaller image."
                                }
                            } catch (cancelled: CancellationException) {
                                selectedImage = null
                                if (!source.isRecycled) source.recycle()
                                throw cancelled
                            } catch (_: Exception) {
                                error = "The profile photo could not be saved. Please try again."
                            } finally {
                                cropped?.takeIf { !it.isRecycled }?.recycle()
                                isSaving = false
                            }
                        }
                        activeBitmapWorkJob = saveJob
                    },
                ) { Text(if (isSaving) "Saving…" else "Save photo") }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        selectedImage = null
                        if (!source.isRecycled) source.recycle()
                    },
                ) { Text("Cancel") }
            },
        )
    }
}


@Composable
private fun PremiumDefaultOwnerAvatar(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 100f
        val cx = size.width / 2f
        val cy = size.height / 2f

        drawCircle(
            color = Color(0x99FFFFFF),
            radius = 44f * unit,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = Color(0x55FFFFFF),
            radius = 39f * unit,
            center = Offset(cx, cy),
            style = Stroke(width = 1.3f * unit),
        )

        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color(0xFF315F9D), Color(0xFF173A70)),
                start = Offset(cx - 35f * unit, cy + 10f * unit),
                end = Offset(cx + 35f * unit, cy + 43f * unit),
            ),
            topLeft = Offset(cx - 34f * unit, cy + 9f * unit),
            size = Size(68f * unit, 38f * unit),
            cornerRadius = CornerRadius(23f * unit, 23f * unit),
        )
        drawRoundRect(
            color = Color(0xFF9EDDF5),
            topLeft = Offset(cx - 7f * unit, cy + 3f * unit),
            size = Size(14f * unit, 18f * unit),
            cornerRadius = CornerRadius(6f * unit, 6f * unit),
        )
        drawOval(
            brush = Brush.linearGradient(
                listOf(Color(0xFFF6FCFF), Color(0xFFB9D9EA), Color(0xFF6F9DBE)),
                start = Offset(cx - 16f * unit, cy - 28f * unit),
                end = Offset(cx + 16f * unit, cy + 4f * unit),
            ),
            topLeft = Offset(cx - 16f * unit, cy - 31f * unit),
            size = Size(32f * unit, 39f * unit),
        )

        val crown = Path().apply {
            moveTo(cx - 18f * unit, cy - 34f * unit)
            lineTo(cx - 21f * unit, cy - 49f * unit)
            lineTo(cx - 9f * unit, cy - 41f * unit)
            lineTo(cx, cy - 53f * unit)
            lineTo(cx + 9f * unit, cy - 41f * unit)
            lineTo(cx + 21f * unit, cy - 49f * unit)
            lineTo(cx + 18f * unit, cy - 34f * unit)
            close()
        }
        drawPath(
            crown,
            Brush.linearGradient(
                listOf(Color(0xFFFFF1B9), Color(0xFFD59B36), Color(0xFFFFD978)),
                start = Offset(cx - 18f * unit, cy - 53f * unit),
                end = Offset(cx + 18f * unit, cy - 34f * unit),
            ),
        )
        drawLine(
            color = Color(0xFFFFF5D6),
            start = Offset(cx - 18f * unit, cy - 34f * unit),
            end = Offset(cx + 18f * unit, cy - 34f * unit),
            strokeWidth = 2f * unit,
        )
        drawCircle(Color(0xFFFFE7A1), 2.5f * unit, Offset(cx, cy - 53f * unit))
        drawCircle(Color(0xFFFFE7A1), 2f * unit, Offset(cx - 21f * unit, cy - 49f * unit))
        drawCircle(Color(0xFFFFE7A1), 2f * unit, Offset(cx + 21f * unit, cy - 49f * unit))
    }
}

private fun decodeBoundedImage(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    } ?: return null

    val longest = max(bounds.outWidth, bounds.outHeight)
    if (longest <= 0) return null
    var sample = 1
    while (longest / sample > MAX_DECODE_EDGE_PX) sample *= 2

    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
}

private fun renderSquareCrop(
    source: Bitmap,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    previewSizePx: Float,
): Bitmap {
    val outputSize = AVATAR_OUTPUT_EDGE_PX
    val coverScale = max(outputSize.toFloat() / source.width, outputSize.toFloat() / source.height)
    val scale = coverScale * zoom.coerceIn(1f, 3f)
    val offsetScale = outputSize / previewSizePx
    val translateX = (outputSize - source.width * scale) / 2f + offsetX * offsetScale
    val translateY = (outputSize - source.height * scale) / 2f + offsetY * offsetScale

    val matrix = Matrix().apply {
        setScale(scale, scale)
        postTranslate(translateX, translateY)
    }
    val output = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(source, matrix, paint)
    return output
}

private const val CROP_VIEWPORT_DP = 240
private const val AVATAR_OUTPUT_EDGE_PX = 512
private const val MAX_DECODE_EDGE_PX = 1600
