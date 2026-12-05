package com.example.ui.v2

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.profile.LocalOwnerAvatarStore
import com.example.ui.viewmodel.OwnerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
private fun DefaultOwnerPortraitV2(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f)
        val unit = size.minDimension

        // Pearlescent medallion keeps the default avatar aligned with the app's Light Glass identity.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White,
                    FolioVaultPalette.OpalLilac,
                    FolioVaultPalette.OpalCyan,
                ),
                center = center,
                radius = unit * 0.56f,
            ),
            radius = unit * 0.49f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.94f),
            radius = unit * 0.465f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8.dp.toPx()),
        )
        drawCircle(
            color = Color(0xFFD6B782).copy(alpha = 0.50f),
            radius = unit * 0.425f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8.dp.toPx()),
        )

        // Stylised shoulders and jacket, kept abstract so this is an avatar treatment,
        // not a depiction of a real person.
        val shoulders = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x - unit * 0.37f, center.y + unit * 0.39f)
            cubicTo(
                center.x - unit * 0.35f, center.y + unit * 0.19f,
                center.x - unit * 0.17f, center.y + unit * 0.13f,
                center.x, center.y + unit * 0.13f,
            )
            cubicTo(
                center.x + unit * 0.18f, center.y + unit * 0.13f,
                center.x + unit * 0.35f, center.y + unit * 0.19f,
                center.x + unit * 0.37f, center.y + unit * 0.39f,
            )
            close()
        }
        drawPath(
            path = shoulders,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF789FC9), Color(0xFF3F6497), Color(0xFF7E79AD)),
                start = androidx.compose.ui.geometry.Offset(center.x - unit * 0.32f, center.y + unit * 0.16f),
                end = androidx.compose.ui.geometry.Offset(center.x + unit * 0.30f, center.y + unit * 0.43f),
            ),
        )
        drawPath(
            path = shoulders,
            color = Color.White.copy(alpha = 0.72f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
        )

        // Neck and hair silhouette frame a warm neutral face.
        drawRoundRect(
            color = Color(0xFFE5C7AF),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - unit * 0.065f, center.y + unit * 0.03f),
            size = androidx.compose.ui.geometry.Size(unit * 0.13f, unit * 0.18f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * 0.035f),
        )
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF263C5D), Color(0xFF52668C), Color(0xFF334B70)),
                start = androidx.compose.ui.geometry.Offset(center.x - unit * 0.20f, center.y - unit * 0.29f),
                end = androidx.compose.ui.geometry.Offset(center.x + unit * 0.20f, center.y + unit * 0.15f),
            ),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - unit * 0.205f, center.y - unit * 0.30f),
            size = androidx.compose.ui.geometry.Size(unit * 0.41f, unit * 0.49f),
        )
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE8D4), Color(0xFFE8C9B2), Color(0xFFDAB79F)),
                start = androidx.compose.ui.geometry.Offset(center.x - unit * 0.14f, center.y - unit * 0.20f),
                end = androidx.compose.ui.geometry.Offset(center.x + unit * 0.14f, center.y + unit * 0.14f),
            ),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - unit * 0.145f, center.y - unit * 0.205f),
            size = androidx.compose.ui.geometry.Size(unit * 0.29f, unit * 0.36f),
        )

        // A soft swept fringe and side locks add portrait depth without facial detail.
        val fringe = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x - unit * 0.15f, center.y - unit * 0.10f)
            cubicTo(
                center.x - unit * 0.17f, center.y - unit * 0.25f,
                center.x - unit * 0.06f, center.y - unit * 0.30f,
                center.x + unit * 0.03f, center.y - unit * 0.23f,
            )
            cubicTo(
                center.x + unit * 0.10f, center.y - unit * 0.25f,
                center.x + unit * 0.14f, center.y - unit * 0.20f,
                center.x + unit * 0.15f, center.y - unit * 0.11f,
            )
            cubicTo(
                center.x + unit * 0.06f, center.y - unit * 0.15f,
                center.x - unit * 0.04f, center.y - unit * 0.13f,
                center.x - unit * 0.15f, center.y - unit * 0.10f,
            )
            close()
        }
        drawPath(path = fringe, color = Color(0xFF2A4266))
        drawRoundRect(
            color = Color(0xFF344D72),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - unit * 0.19f, center.y - unit * 0.12f),
            size = androidx.compose.ui.geometry.Size(unit * 0.055f, unit * 0.25f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * 0.03f),
        )
        drawRoundRect(
            color = Color(0xFF344D72),
            topLeft = androidx.compose.ui.geometry.Offset(center.x + unit * 0.135f, center.y - unit * 0.12f),
            size = androidx.compose.ui.geometry.Size(unit * 0.055f, unit * 0.25f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * 0.03f),
        )

        // Fine collar accents and a restrained central gemstone make the default treatment feel premium.
        val collar = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x - unit * 0.13f, center.y + unit * 0.15f)
            lineTo(center.x, center.y + unit * 0.27f)
            lineTo(center.x + unit * 0.13f, center.y + unit * 0.15f)
            lineTo(center.x + unit * 0.085f, center.y + unit * 0.13f)
            lineTo(center.x, center.y + unit * 0.20f)
            lineTo(center.x - unit * 0.085f, center.y + unit * 0.13f)
            close()
        }
        drawPath(path = collar, color = Color(0xFFF6F7F8))
        drawPath(
            path = collar,
            color = Color(0xFFC4D5E1),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.9.dp.toPx()),
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE8B8), Color(0xFFD6B782), Color(0xFFB99865)),
                start = androidx.compose.ui.geometry.Offset(center.x - 4.dp.toPx(), center.y + unit * 0.23f),
                end = androidx.compose.ui.geometry.Offset(center.x + 4.dp.toPx(), center.y + unit * 0.30f),
            ),
            radius = unit * 0.028f,
            center = androidx.compose.ui.geometry.Offset(center.x, center.y + unit * 0.235f),
        )

        // Small crown-like crest is a decorative mark, not an identity or status indicator.
        val crest = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x - unit * 0.14f, center.y - unit * 0.31f)
            lineTo(center.x - unit * 0.12f, center.y - unit * 0.40f)
            lineTo(center.x - unit * 0.045f, center.y - unit * 0.345f)
            lineTo(center.x, center.y - unit * 0.415f)
            lineTo(center.x + unit * 0.055f, center.y - unit * 0.345f)
            lineTo(center.x + unit * 0.12f, center.y - unit * 0.40f)
            lineTo(center.x + unit * 0.14f, center.y - unit * 0.31f)
            close()
        }
        drawPath(
            path = crest,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE9BD), Color(0xFFD6B782), Color(0xFFB58B54)),
                start = androidx.compose.ui.geometry.Offset(center.x, center.y - unit * 0.42f),
                end = androidx.compose.ui.geometry.Offset(center.x, center.y - unit * 0.30f),
            ),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.94f),
            start = androidx.compose.ui.geometry.Offset(center.x - unit * 0.14f, center.y - unit * 0.30f),
            end = androidx.compose.ui.geometry.Offset(center.x + unit * 0.14f, center.y - unit * 0.30f),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

@Composable
internal fun OwnerProfileV2(state: OwnerUiState) {
    val context = LocalContext.current
    val store = remember(context) { LocalOwnerAvatarStore(context) }
    val scope = rememberCoroutineScope()
    var avatar by remember { mutableStateOf<Bitmap?>(null) }
    var source by remember { mutableStateOf<Bitmap?>(null) }
    val latestAvatar = rememberUpdatedState(avatar)
    val latestSource = rememberUpdatedState(source)
    DisposableEffect(Unit) {
        onDispose {
            latestAvatar.value?.takeIf { !it.isRecycled }?.recycle()
            latestSource.value?.takeIf { it !== latestAvatar.value && !it.isRecycled }?.recycle()
        }
    }
    var showCrop by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    var busy by rememberSaveable { mutableStateOf(false) }
    var feedback by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var avatarLimit by remember(store) { mutableStateOf(store.maxAvatarBytes.toFloat()) }

    LaunchedEffect(store) {
        avatar = withContext(Dispatchers.IO) { store.load() }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && !busy) {
            busy = true
            error = null
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeProfileImage(context, uri) }
                busy = false
                if (decoded == null) {
                    error = "This image could not be opened. Choose another image."
                } else {
                    source?.recycle()
                    source = decoded
                    showCrop = true
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TintedContentPanel(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.size(116.dp).clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    FolioVaultPalette.OpalLilac,
                                    FolioVaultPalette.OpalCyan,
                                    FolioVaultPalette.OpalRose,
                                ),
                            ),
                        )
                        .border(2.dp, androidx.compose.ui.graphics.Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val current = avatar
                    if (current != null && !current.isRecycled) {
                        Image(
                            bitmap = current.asImageBitmap(),
                            contentDescription = "Owner profile portrait",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        DefaultOwnerPortraitV2(
                            Modifier
                                .fillMaxSize()
                                .semantics {
                                    contentDescription = "Default Owner profile portrait"
                                },
                        )
                    }
                }
                Text("Owner profile", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "This portrait is stored only in this app's private files. It does not change Owner identity or authentication.",
                    color = FolioVaultPalette.InkMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { picker.launch("image/*") }, enabled = !busy) {
                        Text(if (avatar == null) "Choose portrait" else "Change portrait")
                    }
                    if (avatar != null) {
                        OutlinedButton(onClick = { showDeleteConfirmation = true }, enabled = !busy) {
                            Text("Remove")
                        }
                    }
                }
                if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                if (error != null) Text(error ?: "", color = FolioVaultPalette.Danger)
                if (feedback != null) Text(feedback ?: "", color = FolioVaultPalette.Success)
            }
        }

        TintedContentPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Portrait size limit", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${(avatarLimit / 1024).roundToInt()} KiB maximum · ${(store.maxAvatarBytes / 1024)} KiB current limit",
                    color = FolioVaultPalette.InkMuted,
                )
                Slider(
                    value = avatarLimit,
                    onValueChange = { avatarLimit = it },
                    onValueChangeFinished = {
                        val previousLimit = store.maxAvatarBytes
                        val newLimit = avatarLimit.roundToInt()
                        store.updateMaxAvatarBytes(newLimit)
                        val currentPortrait = avatar
                        if (currentPortrait == null) {
                            feedback = "New portrait size limit saved."
                        } else {
                            busy = true
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) { store.save(currentPortrait) }
                                busy = false
                                if (saved) {
                                    feedback = "Portrait re-encoded within the new size limit."
                                } else {
                                    store.updateMaxAvatarBytes(previousLimit)
                                    avatarLimit = previousLimit.toFloat()
                                    error = "The existing portrait could not fit the smaller limit. The previous limit has been restored."
                                }
                            }
                        }
                    },
                    valueRange = 128f * 1024f..1024f * 1024f,
                    enabled = !busy,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("128 KiB", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                    Text("1 MiB", style = MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
                }
            }
        }

        TintedContentPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Owner identity", style = MaterialTheme.typography.titleMedium)
                Text("Credential version: ${state.credentialVersion}", color = FolioVaultPalette.InkMuted)
                Text("The portrait is a local visual preference. Server authorization continues to rely on the existing Owner session.", color = FolioVaultPalette.InkMuted)
            }
        }
    }

    if (showCrop && source != null) {
        AvatarCropDialogV2(
            source = source!!,
            busy = busy,
            onCancel = {
                if (!busy) {
                    source?.recycle()
                    source = null
                    showCrop = false
                }
            },
            onSave = { cropX, cropY, zoom ->
                val selected = source ?: return@AvatarCropDialogV2
                busy = true
                error = null
                scope.launch {
                    val cropped = withContext(Dispatchers.IO) {
                        cropAvatar(selected, cropX, cropY, zoom)
                    }
                    val saved = withContext(Dispatchers.IO) {
                        cropped != null && store.save(cropped)
                    }
                    withContext(Dispatchers.Main) {
                        busy = false
                        if (saved && cropped != null) {
                            avatar?.recycle()
                            avatar = cropped
                            source?.recycle()
                            source = null
                            showCrop = false
                            feedback = "Portrait saved on this device."
                        } else {
                            cropped?.recycle()
                            error = "The portrait could not be saved within the configured size limit."
                        }
                    }
                }
            },
        )
    }

    if (busy && !showCrop && !showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Saving portrait") },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Keeping the image inside this device's private storage limit.")
                }
            },
            confirmButton = {},
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { if (!busy) showDeleteConfirmation = false },
            title = { Text("Remove Owner portrait?") },
            text = { Text("This removes the local portrait file from this device. It does not affect Owner authorization.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        busy = true
                        showDeleteConfirmation = false
                        scope.launch {
                            val deleted = withContext(Dispatchers.IO) { store.delete() }
                            busy = false
                            if (deleted) {
                                avatar?.recycle()
                                avatar = null
                                feedback = "Local portrait removed."
                            } else {
                                error = "The local portrait could not be removed."
                            }
                        }
                    },
                    enabled = !busy,
                ) { Text("Remove portrait") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }, enabled = !busy) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AvatarCropDialogV2(
    source: Bitmap,
    busy: Boolean,
    onCancel: () -> Unit,
    onSave: (Float, Float, Float) -> Unit,
) {
    var zoom by rememberSaveable { mutableStateOf(1.2f) }
    var x by rememberSaveable { mutableStateOf(0.5f) }
    var y by rememberSaveable { mutableStateOf(0.5f) }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Position your portrait") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.size(220.dp).clip(RoundedCornerShape(24.dp))
                        .background(FolioVaultPalette.Mist),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = source.asImageBitmap(),
                        contentDescription = "Adjustable square portrait crop preview",
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = (0.5f - x) * size.width * zoom
                            translationY = (0.5f - y) * size.height * zoom
                        },
                        contentScale = ContentScale.Crop,
                    )
                }
                Text("Zoom", style = MaterialTheme.typography.labelMedium)
                Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..3f, enabled = !busy)
                Text("Horizontal position", style = MaterialTheme.typography.labelMedium)
                Slider(value = x, onValueChange = { x = it }, enabled = !busy)
                Text("Vertical position", style = MaterialTheme.typography.labelMedium)
                Slider(value = y, onValueChange = { y = it }, enabled = !busy)
                Text("The crop is square. Adjust position and zoom before saving.", color = FolioVaultPalette.InkMuted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(x, y, zoom) }, enabled = !busy) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Save portrait")
            }
        },
        dismissButton = { TextButton(onClick = onCancel, enabled = !busy) { Text("Cancel") } },
    )
}

private fun decodeProfileImage(context: Context, uri: Uri): Bitmap? {
    return try {
        // ExifInterface is available from API 24, which matches this app's minSdk.
        // A separate stream is used because the metadata reader advances its input stream.
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val transform = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                transform.setRotate(90f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                transform.setRotate(-90f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(270f)
        }

        if (transform.isIdentity) {
            decoded
        } else {
            try {
                Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height,
                    transform,
                    true,
                ).also { oriented ->
                    if (oriented !== decoded) decoded.recycle()
                }
            } catch (error: Exception) {
                decoded.recycle()
                throw error
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun cropAvatar(source: Bitmap, x: Float, y: Float, zoom: Float): Bitmap? {
    return try {
        val edge = minOf(source.width, source.height)
        val cropEdge = (edge / zoom.coerceIn(1f, 3f)).roundToInt().coerceAtLeast(1)
        val left = ((source.width - cropEdge) * x.coerceIn(0f, 1f)).roundToInt()
            .coerceIn(0, source.width - cropEdge)
        val top = ((source.height - cropEdge) * y.coerceIn(0f, 1f)).roundToInt()
            .coerceIn(0, source.height - cropEdge)
        val crop = Bitmap.createBitmap(source, left, top, cropEdge, cropEdge)
        if (crop === source) crop.copy(Bitmap.Config.ARGB_8888, false) ?: return null else crop
    } catch (_: Exception) {
        null
    }
}
