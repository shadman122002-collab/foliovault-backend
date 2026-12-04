package com.example.ui.screens.redesign

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val viewportSizePx = with(density) { CROP_VIEWPORT_DP.dp.toPx() }

    LaunchedEffect(store) {
        savedAvatar = withContext(Dispatchers.IO) { store.load() }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeBoundedImage(context, uri) }
                if (decoded == null) {
                    error = "This image could not be opened. Choose another image."
                } else {
                    selectedImage?.takeIf { it !== savedAvatar }?.recycle()
                    selectedImage = decoded
                    zoom = 1f
                    offsetX = 0f
                    offsetY = 0f
                    error = null
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Owner profile", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your local profile appearance",
            color = FolioVaultPalette.InkSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(24.dp))
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.panel,
            fill = Color(0xF7FFFFFF),
            elevation = 5.dp,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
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
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "Default Owner avatar",
                            tint = Color.White,
                            modifier = Modifier.size(72.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Owner account", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Credential version ${state.credentialVersion}",
                    style = MaterialTheme.typography.labelMedium,
                    color = FolioVaultPalette.InkSecondary,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { imagePicker.launch("image/*") },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = FolioVaultShape.capsule,
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (savedAvatar == null) "Choose profile photo" else "Change profile photo")
                }
                if (savedAvatar != null) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) { store.delete() }
                                savedAvatar?.takeIf { !it.isRecycled }?.recycle()
                                savedAvatar = null
                                message = "Local profile photo removed."
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        shape = FolioVaultShape.capsule,
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(7.dp))
                        Text("Remove photo")
                    }
                }
                Text(
                    "Photo is stored privately on this device only. Maximum saved size: ${store.maxAvatarBytes / 1024} KB. It does not change or synchronize your Owner authentication identity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp),
                )
                message?.let {
                    Text(it, color = FolioVaultPalette.Success, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
                error?.let {
                    Text(it, color = FolioVaultPalette.Danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        Spacer(Modifier.height(15.dp))
        FolioVaultGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FolioVaultShape.card,
            fill = Color(0xF7FFFFFF),
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Account security", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Owner access is verified by the vault server and passphrase. The profile photo is only a local visual preference.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FolioVaultPalette.InkSecondary,
                )
                TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.End)) {
                    Text("Sign out")
                }
            }
        }
    }

    selectedImage?.let { source ->
        AlertDialog(
            onDismissRequest = {
                selectedImage = null
                if (!source.isRecycled) source.recycle()
            },
            title = { Text("Adjust profile photo") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                            .pointerInput(source) {
                                detectTransformGestures { _, pan, zoomChange, _ ->
                                    val nextZoom = (currentZoom * zoomChange).coerceIn(1f, 3f)
                                    val nextScale = max(viewportSizePx / source.width, viewportSizePx / source.height) * nextZoom
                                    val limitX = max(0f, (source.width * nextScale - viewportSizePx) / 2f)
                                    val limitY = max(0f, (source.height * nextScale - viewportSizePx) / 2f)
                                    zoom = nextZoom
                                    offsetX = (currentOffsetX + pan.x).coerceIn(-limitX, limitX)
                                    offsetY = (currentOffsetY + pan.y).coerceIn(-limitY, limitY)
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
                    )
                    Text("Saved locally as a compressed square portrait (up to 512 KB).", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        scope.launch {
                            isSaving = true
                            val zoomAtSave = zoom
                            val offsetXAtSave = offsetX
                            val offsetYAtSave = offsetY
                            val cropped = withContext(Dispatchers.IO) {
                                renderSquareCrop(source, zoomAtSave, offsetXAtSave, offsetYAtSave, viewportSizePx)
                            }
                            val success = withContext(Dispatchers.IO) { store.save(cropped) }
                            if (!cropped.isRecycled) cropped.recycle()
                            if (success) {
                                val loaded = withContext(Dispatchers.IO) { store.load() }
                                savedAvatar?.takeIf { !it.isRecycled }?.recycle()
                                savedAvatar = loaded
                                message = "Profile photo saved on this device."
                                error = null
                                selectedImage = null
                                if (!source.isRecycled) source.recycle()
                            } else {
                                error = "The photo could not be compressed below ${store.maxAvatarBytes / 1024} KB. Choose a smaller image."
                            }
                            isSaving = false
                        }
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
