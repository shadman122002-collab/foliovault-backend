package com.example.ui.newui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.designsystem.FolioVaultPalette
import com.example.ui.designsystem.FolioVaultShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

private const val OWNER_AVATAR_MAX_BYTES = 512 * 1024
private const val OWNER_AVATAR_MAX_DIMENSION = 640

@Composable
fun OwnerProfileExperience(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val avatarFile = remember(context) { File(context.filesDir, "owner-profile-avatar.jpg") }

    var avatarVersion by rememberSaveable { mutableIntStateOf(0) }
    var savedAvatar by remember { mutableStateOf<Bitmap?>(null) }
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showCropDialog by rememberSaveable { mutableStateOf(false) }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var cropZoom by rememberSaveable { mutableFloatStateOf(1f) }
    var cropX by rememberSaveable { mutableFloatStateOf(0.5f) }
    var cropY by rememberSaveable { mutableFloatStateOf(0.5f) }

    LaunchedEffect(avatarVersion) {
        savedAvatar = withContext(Dispatchers.IO) {
            if (avatarFile.exists()) BitmapFactory.decodeFile(avatarFile.absolutePath) else null
        }
    }

    LaunchedEffect(pendingBitmap) {
        if (pendingBitmap == null) {
            showCropDialog = false
            isSaving = false
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            errorMessage = null
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeSampledImage(context, uri) }
                if (decoded == null) {
                    errorMessage = "This image could not be opened. Choose another image."
                } else {
                    pendingBitmap = decoded
                    cropZoom = 1f
                    cropX = 0.5f
                    cropY = 0.5f
                    showCropDialog = true
                }
            }
        }
    }

    val previewCrop = remember(pendingBitmap, cropZoom, cropX, cropY) {
        pendingBitmap?.let { createAvatarCrop(it, cropZoom, cropX, cropY, 480) }
    }
    DisposableEffect(previewCrop) {
        onDispose {
            if (previewCrop != null && !previewCrop.isRecycled) previewCrop.recycle()
        }
    }
    DisposableEffect(savedAvatar) {
        onDispose {
            if (savedAvatar != null && !savedAvatar.isRecycled) savedAvatar.recycle()
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Profile & preferences", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Manage the local appearance of your Owner workspace.", style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xF5FFFFFF),
            shadowElevation = 4.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.GlassEdgeCool),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OwnerAvatar(savedAvatar, 116.dp)
                Text("Owner", style = androidx.compose.material3.MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "This image is stored privately on this device. It does not change your server identity or authorization.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = FolioVaultPalette.InkSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Button(
                        onClick = { imagePicker.launch("image/*") },
                        enabled = !isSaving,
                        modifier = Modifier.testTag("owner_profile_choose_photo_button"),
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(7.dp))
                        Text(if (savedAvatar == null) "Choose photo" else "Change photo")
                    }
                    if (savedAvatar != null) {
                        OutlinedButton(
                            onClick = {
                                if (avatarFile.exists() && !avatarFile.delete()) {
                                    errorMessage = "The local profile image could not be removed."
                                } else {
                                    avatarVersion++
                                    errorMessage = null
                                }
                            },
                            enabled = !isSaving,
                        ) { Text("Remove") }
                    }
                }
                errorMessage?.let {
                    Surface(color = FolioVaultPalette.DangerSurface, shape = RoundedCornerShape(12.dp)) {
                        Text(it, modifier = Modifier.padding(12.dp), color = FolioVaultPalette.Danger, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF5FFFFFF),
            border = androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.GlassEdgeCool),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = FolioVaultPalette.CoreBlue)
                    Text("Profile privacy", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                ProfileInfoRow("Storage", "Private app storage")
                ProfileInfoRow("Image cap", "512 KB after compression")
                ProfileInfoRow("Identity", "Photo does not change Owner authorization")
                ProfileInfoRow("Sync", "Not uploaded to the server")
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF5FFFFFF),
            border = androidx.compose.foundation.BorderStroke(1.dp, FolioVaultPalette.GlassEdgeCool),
        ) {
            Row(modifier = Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = FolioVaultPalette.Success)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Security remains separate", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Changing or removing this image does not change the Owner passphrase, session, server identity, document ownership or device permissions.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = FolioVaultPalette.InkSecondary,
                    )
                }
            }
        }
    }

    if (showCropDialog && pendingBitmap != null && previewCrop != null) {
        Dialog(
            onDismissRequest = {
                if (!isSaving) {
                    showCropDialog = false
                    pendingBitmap?.recycle()
                    pendingBitmap = null
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.92f),
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFFFAFCFF),
                shadowElevation = 14.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Adjust your photo", style = androidx.compose.material3.MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Adjust the framing and zoom before saving.", style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkSecondary)
                    Image(
                        bitmap = previewCrop.asImageBitmap(),
                        contentDescription = "Cropped Owner profile image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(176.dp).clip(CircleShape).border(3.dp, FolioVaultPalette.GlassEdgeCool, CircleShape),
                    )
                    CropSlider("Zoom", cropZoom, 1f..2.6f) { cropZoom = it }
                    CropSlider("Horizontal framing", cropX, 0f..1f) { cropX = it }
                    CropSlider("Vertical framing", cropY, 0f..1f) { cropY = it }

                    if (isSaving) CircularProgressIndicator(color = FolioVaultPalette.CoreBlue)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(
                            onClick = {
                                showCropDialog = false
                                pendingBitmap?.recycle()
                                pendingBitmap = null
                            },
                            enabled = !isSaving,
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                val source = pendingBitmap ?: return@Button
                                isSaving = true
                                errorMessage = null
                                val finalCrop = createAvatarCrop(source, cropZoom, cropX, cropY)
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { saveCompressedAvatar(avatarFile, finalCrop) }
                                    }
                                    isSaving = false
                                    result.onSuccess {
                                        avatarVersion++
                                        showCropDialog = false
                                        pendingBitmap?.recycle()
                                        pendingBitmap = null
                                    }.onFailure {
                                        errorMessage = it.message ?: "The profile image could not be saved."
                                    }
                                    if (!finalCrop.isRecycled) finalCrop.recycle()
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier.testTag("owner_profile_save_photo_button"),
                        ) { Text("Save photo") }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerAvatar(bitmap: Bitmap?, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFE9F8FF), Color(0xFFD5E9FA), Color(0xFFB5D5F1))))
            .border(3.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Owner profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(size),
            )
        } else {
            DefaultOwnerPortrait()
        }
    }
}

@Composable
private fun DefaultOwnerPortrait() {
    Canvas(modifier = Modifier.fillMaxWidth().height(116.dp).padding(13.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFDDF8FF), Color(0xFFB9DDF7), Color(0xFF8DB9E8)),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = h * 0.62f,
            ),
            radius = h * 0.62f,
            center = Offset(w * 0.5f, h * 0.45f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = h * 0.54f,
            center = Offset(w * 0.5f, h * 0.46f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.3.dp.toPx()),
        )
        drawOval(
            brush = Brush.linearGradient(
                listOf(Color(0xFFF5D9C8), Color(0xFFD7A993)),
                start = Offset(w * 0.42f, h * 0.32f),
                end = Offset(w * 0.6f, h * 0.82f),
            ),
            topLeft = Offset(w * 0.40f, h * 0.21f),
            size = Size(w * 0.20f, h * 0.42f),
        )
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFE7F2FF), Color(0xFF6B91C5)),
                start = Offset(w * 0.3f, h * 0.62f),
                end = Offset(w * 0.7f, h),
            ),
            radius = h * 0.42f,
            center = Offset(w * 0.5f, h * 1.02f),
        )
        val shoulders = Path().apply {
            moveTo(w * 0.16f, h * 0.98f)
            cubicTo(w * 0.20f, h * 0.70f, w * 0.34f, h * 0.63f, w * 0.5f, h * 0.63f)
            cubicTo(w * 0.68f, h * 0.63f, w * 0.82f, h * 0.70f, w * 0.86f, h * 0.98f)
            close()
        }
        drawPath(
            shoulders,
            Brush.linearGradient(
                listOf(Color(0xFFF7FBFF), Color(0xFF7FA6D6)),
                start = Offset(w * 0.3f, h * 0.65f),
                end = Offset(w * 0.65f, h),
            ),
        )
        drawArc(
            color = Color(0xFF416EAA).copy(alpha = 0.46f),
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.37f, h * 0.16f),
            size = Size(w * 0.26f, h * 0.30f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = FolioVaultPalette.InkMuted)
        Text(value, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = FolioVaultPalette.Ink, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CropSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            val display = if (label == "Zoom") {
                String.format(java.util.Locale.US, "%.1fx", value)
            } else {
                (value * 100).toInt().toString() + "%"
            }
            Text(display, style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = FolioVaultPalette.InkMuted)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

private fun decodeSampledImage(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    val largest = max(bounds.outWidth, bounds.outHeight)
    while (largest / sampleSize > 1600) sampleSize *= 2

    val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = false
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun createAvatarCrop(
    source: Bitmap,
    zoom: Float,
    centerX: Float,
    centerY: Float,
    previewSize: Int = OWNER_AVATAR_MAX_DIMENSION,
): Bitmap {
    val baseSide = min(source.width, source.height).toFloat()
    val cropSide = (baseSide / zoom.coerceIn(1f, 2.6f)).toInt().coerceAtLeast(1)
    val maxLeft = (source.width - cropSide).coerceAtLeast(0)
    val maxTop = (source.height - cropSide).coerceAtLeast(0)
    val left = (maxLeft * centerX.coerceIn(0f, 1f)).toInt().coerceIn(0, maxLeft)
    val top = (maxTop * centerY.coerceIn(0f, 1f)).toInt().coerceIn(0, maxTop)
    val cropped = if (
        left == 0 && top == 0 &&
        cropSide == source.width && cropSide == source.height
    ) {
        source.copy(source.config ?: Bitmap.Config.ARGB_8888, false)
    } else {
        Bitmap.createBitmap(source, left, top, cropSide, cropSide)
    }
    if (cropped.width <= previewSize) return cropped
    val scaled = Bitmap.createScaledBitmap(cropped, previewSize, previewSize, true)
    if (scaled !== cropped) cropped.recycle()
    return scaled
}

private fun saveCompressedAvatar(file: File, source: Bitmap) {
    var working = source
    var ownsWorking = false
    var encoded: ByteArray? = null
    try {
        while (true) {
            for (quality in listOf(90, 85, 80, 75, 70, 65, 60, 55)) {
                val output = ByteArrayOutputStream()
                working.compress(Bitmap.CompressFormat.JPEG, quality, output)
                val bytes = output.toByteArray()
                if (bytes.size <= OWNER_AVATAR_MAX_BYTES) {
                    encoded = bytes
                    break
                }
            }
            if (encoded != null) break
            if (max(working.width, working.height) <= 256) error("Image could not be compressed below the 512 KB limit.")

            val nextWidth = max(256, (working.width * 0.82f).toInt())
            val nextHeight = max(256, (working.height * 0.82f).toInt())
            val next = Bitmap.createScaledBitmap(working, nextWidth, nextHeight, true)
            if (ownsWorking && working !== source) working.recycle()
            working = next
            ownsWorking = true
        }

        val parent = file.parentFile ?: error("Private image directory is unavailable.")
        if (!parent.exists() && !parent.mkdirs()) error("Private image directory could not be created.")
        val temporary = File(parent, file.name + ".tmp")
        FileOutputStream(temporary).use { stream ->
            stream.write(encoded!!)
            stream.fd.sync()
        }
        if (!temporary.renameTo(file)) {
            temporary.copyTo(file, overwrite = true)
            temporary.delete()
        }
    } finally {
        if (ownsWorking && working !== source && !working.isRecycled) working.recycle()
    }
}
