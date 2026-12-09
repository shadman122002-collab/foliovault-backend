package com.example.ui.experience.owner

import com.example.ui.experience.design.FolioExperienceCorners
import com.example.ui.experience.design.FolioExperienceElevation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.experience.design.FolioExperienceColors
import com.example.ui.experience.design.FolioExperienceSpace
import com.example.ui.experience.design.FolioG1SignatureSurface
import com.example.ui.experience.design.FolioG3ContentSurface
import com.example.ui.experience.shared.FolioExperienceConfirmDialog
import com.example.ui.experience.shared.FolioExperienceMessage
import com.example.ui.experience.shared.FolioExperienceMessageKind
import com.example.ui.experience.shared.FolioExperienceSectionHeading
import com.example.ui.profile.LocalOwnerAvatarStore
import com.example.ui.viewmodel.OwnerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun FolioOwnerProfileScreen(
    state: OwnerUiState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val store = remember(context) { LocalOwnerAvatarStore(context) }
    val scope = rememberCoroutineScope()
    var avatar by remember { mutableStateOf<Bitmap?>(null) }
    var selectedSource by remember { mutableStateOf<Bitmap?>(null) }
    var showCrop by remember { mutableStateOf(false) }
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var sizeLimit by remember(store) { mutableStateOf(store.maxAvatarBytes.toFloat()) }
    val latestAvatar = rememberUpdatedState(avatar)
    val latestSelectedSource = rememberUpdatedState(selectedSource)

    DisposableEffect(Unit) {
        onDispose {
            latestAvatar.value?.takeIf { !it.isRecycled }?.recycle()
            latestSelectedSource.value
                ?.takeIf { it !== latestAvatar.value && !it.isRecycled }
                ?.recycle()
        }
    }

    LaunchedEffect(store) {
        avatar = withContext(Dispatchers.IO) { store.load() }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && !busy) {
            busy = true
            error = null
            feedback = null
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeOwnerPortrait(context, uri) }
                busy = false
                if (decoded == null) {
                    error = "The selected image could not be decoded. Choose another image."
                } else {
                    selectedSource?.takeIf { !it.isRecycled }?.recycle()
                    selectedSource = decoded
                    showCrop = true
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FolioExperienceSpace.CompactPageGutter, vertical = FolioExperienceSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Lg),
    ) {
        FolioExperienceSectionHeading(
            title = "Owner profile",
            supportingText = "A local visual preference for this device. It does not alter Owner identity or authentication.",
        )

        FolioG1SignatureSurface(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(FolioExperienceSpace.Lg),
        ) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                FolioExperienceColors.OpalLilac,
                                FolioExperienceColors.OpalCyan,
                                FolioExperienceColors.OpalRose,
                            ),
                        ),
                    ),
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
                    FolioDefaultOwnerPortrait(
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics { contentDescription = "Default premium Owner portrait" },
                    )
                }
            }
            Text(
                if (avatar == null) "Default Owner portrait" else "Your local portrait",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                "Portrait files stay in the app-private directory. They are not uploaded to the vault service or used to authenticate the Owner.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm)) {
                Button(
                    onClick = { picker.launch("image/*") },
                    enabled = !busy,
                    modifier = Modifier.weight(1f).heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                ) {
                    Text(if (avatar == null) "Choose portrait" else "Change portrait")
                }
                if (avatar != null) {
                    OutlinedButton(
                        onClick = { confirmRemove = true },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = FolioExperienceSpace.MinimumTouchTarget),
                    ) {
                        Text("Remove")
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Md),
        ) {
            FolioExperienceSectionHeading(
                title = "Portrait storage limit",
                supportingText = "A local size cap keeps the profile image small and predictable.",
            )
            FolioG3ContentSurface(Modifier.fillMaxWidth()) {
                Text(
                    (sizeLimit / 1024f).roundToInt().toString() + " KiB maximum",
                    style = MaterialTheme.typography.titleMedium,
                )
                Slider(
                    modifier = Modifier.semantics { contentDescription = "Maximum portrait image size" },
                    value = sizeLimit,
                    onValueChange = { sizeLimit = it },
                    onValueChangeFinished = {
                        val previous = store.maxAvatarBytes
                        val updated = sizeLimit.roundToInt()
                        store.updateMaxAvatarBytes(updated)
                        val current = avatar
                        if (current == null) {
                            feedback = "Portrait size limit saved on this device."
                        } else {
                            busy = true
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) { store.save(current) }
                                busy = false
                                if (saved) {
                                    feedback = "Existing portrait was re-encoded within the new size limit."
                                } else {
                                    store.updateMaxAvatarBytes(previous)
                                    sizeLimit = previous.toFloat()
                                    error = "The existing portrait could not fit the smaller limit. The previous limit was restored."
                                }
                            }
                        }
                    },
                    valueRange = 128f * 1024f..1024f * 1024f,
                    enabled = !busy,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("128 KiB", style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.InkSecondary)
                    Text("1 MiB", style = MaterialTheme.typography.labelSmall, color = FolioExperienceColors.InkSecondary)
                }
                Text(
                    "Current stored limit: " + (store.maxAvatarBytes / 1024).toString() + " KiB",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
        }

        FolioG3ContentSurface(Modifier.fillMaxWidth()) {
            FolioExperienceSectionHeading(title = "Owner identity")
            Text("Credential version: " + state.credentialVersion, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Authorization continues to rely on the current Owner session. The portrait is only a local display preference.",
                style = MaterialTheme.typography.bodyMedium,
                color = FolioExperienceColors.InkSecondary,
            )
        }

        if (busy) {
            FolioExperienceMessage("Updating the local portrait…", FolioExperienceMessageKind.INFO)
        }
        if (!error.isNullOrBlank()) {
            FolioExperienceMessage(error ?: "", FolioExperienceMessageKind.ERROR)
        }
        if (!feedback.isNullOrBlank()) {
            FolioExperienceMessage(feedback ?: "", FolioExperienceMessageKind.SUCCESS)
        }
    }

    if (showCrop && selectedSource != null) {
        FolioOwnerPortraitCropDialog(
            source = selectedSource!!,
            busy = busy,
            onCancel = {
                if (!busy) {
                    selectedSource?.takeIf { !it.isRecycled }?.recycle()
                    selectedSource = null
                    showCrop = false
                }
            },
            onSave = { x, y, zoom ->
                val source = selectedSource ?: return@FolioOwnerPortraitCropDialog
                busy = true
                error = null
                scope.launch {
                    val cropped = withContext(Dispatchers.IO) { cropOwnerPortrait(source, x, y, zoom) }
                    val saved = withContext(Dispatchers.IO) {
                        cropped != null && store.save(cropped)
                    }
                    busy = false
                    if (saved && cropped != null) {
                        avatar?.takeIf { !it.isRecycled }?.recycle()
                        avatar = cropped
                        selectedSource?.takeIf { !it.isRecycled }?.recycle()
                        selectedSource = null
                        showCrop = false
                        feedback = "Portrait saved privately on this device."
                    } else {
                        cropped?.takeIf { !it.isRecycled }?.recycle()
                        error = "The portrait could not be saved within the configured storage limit."
                    }
                }
            },
        )
    }

    if (confirmRemove) {
        FolioExperienceConfirmDialog(
            title = "Remove Owner portrait?",
            body = "This deletes the local portrait and backup files from this device. Owner authorization is unchanged.",
            confirmLabel = "Remove portrait",
            destructive = true,
            busy = busy,
            onDismiss = { confirmRemove = false },
            onConfirm = {
                busy = true
                confirmRemove = false
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) { store.delete() }
                    busy = false
                    if (deleted) {
                        avatar?.takeIf { !it.isRecycled }?.recycle()
                        avatar = null
                        feedback = "Local portrait removed."
                    } else {
                        error = "The local portrait could not be removed."
                    }
                }
            },
        )
    }
}

@Composable
private fun FolioOwnerPortraitCropDialog(
    source: Bitmap,
    busy: Boolean,
    onCancel: () -> Unit,
    onSave: (Float, Float, Float) -> Unit,
) {
    var zoom by rememberSaveable(source) { mutableStateOf(1.2f) }
    var horizontalPosition by rememberSaveable(source) { mutableStateOf(0.5f) }
    var verticalPosition by rememberSaveable(source) { mutableStateOf(0.5f) }

    AlertDialog(
        onDismissRequest = onCancel,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
            containerColor = FolioExperienceColors.SurfacePorcelain.copy(alpha = 0.96f),
            titleContentColor = FolioExperienceColors.InkPrimary,
            textContentColor = FolioExperienceColors.InkSecondary,
            tonalElevation = FolioExperienceElevation.Transient,
        title = { Text("Position your portrait") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FolioExperienceSpace.Sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(FolioExperienceSpace.Lg))
                        .background(FolioExperienceColors.SurfaceMist),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = source.asImageBitmap(),
                        contentDescription = "Portrait crop preview",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = (0.5f - horizontalPosition) * size.width * zoom
                                translationY = (0.5f - verticalPosition) * size.height * zoom
                            },
                        contentScale = ContentScale.Crop,
                    )
                }
                Text("Zoom", style = MaterialTheme.typography.labelLarge)
                Slider(
                    modifier = Modifier.semantics { contentDescription = "Portrait crop zoom" },
                    value = zoom,
                    onValueChange = { zoom = it },
                    valueRange = 1f..3f,
                    enabled = !busy,
                )
                Text("Horizontal position", style = MaterialTheme.typography.labelLarge)
                Slider(
                    modifier = Modifier.semantics { contentDescription = "Portrait crop horizontal position" },
                    value = horizontalPosition,
                    onValueChange = { horizontalPosition = it },
                    enabled = !busy,
                )
                Text("Vertical position", style = MaterialTheme.typography.labelLarge)
                Slider(
                    modifier = Modifier.semantics { contentDescription = "Portrait crop vertical position" },
                    value = verticalPosition,
                    onValueChange = { verticalPosition = it },
                    enabled = !busy,
                )
                Text(
                    "Move the image within the square preview, then save the crop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FolioExperienceColors.InkSecondary,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(horizontalPosition, verticalPosition, zoom) }, enabled = !busy) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Save portrait")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !busy) { Text("Cancel") }
        },
    )
}

@Composable
private fun FolioDefaultOwnerPortrait(modifier: Modifier = Modifier) {
    val opalLilac = FolioExperienceColors.OpalLilac
    val opalCyan = FolioExperienceColors.OpalCyan
    val opalRose = FolioExperienceColors.OpalRose
    Canvas(modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val unit = size.minDimension
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White,
                    opalLilac,
                    opalCyan,
                    opalRose,
                ),
                center = center,
                radius = unit * 0.60f,
            ),
            radius = unit * 0.49f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.94f),
            radius = unit * 0.46f,
            center = center,
            style = Stroke(width = unit * 0.012f),
        )
        drawCircle(
            color = Color(0xFFD6B782).copy(alpha = 0.52f),
            radius = unit * 0.425f,
            center = center,
            style = Stroke(width = unit * 0.006f),
        )

        val shoulders = Path().apply {
            moveTo(center.x - unit * 0.38f, center.y + unit * 0.40f)
            cubicTo(
                center.x - unit * 0.35f, center.y + unit * 0.15f,
                center.x - unit * 0.17f, center.y + unit * 0.11f,
                center.x, center.y + unit * 0.12f,
            )
            cubicTo(
                center.x + unit * 0.18f, center.y + unit * 0.11f,
                center.x + unit * 0.35f, center.y + unit * 0.17f,
                center.x + unit * 0.38f, center.y + unit * 0.40f,
            )
            close()
        }
        drawPath(
            shoulders,
            Brush.linearGradient(
                colors = listOf(Color(0xFF799FC7), Color(0xFF3E6395), Color(0xFF777AA8)),
                start = Offset(center.x - unit * 0.32f, center.y + unit * 0.12f),
                end = Offset(center.x + unit * 0.32f, center.y + unit * 0.42f),
            ),
        )
        drawPath(shoulders, Color.White.copy(alpha = 0.74f), style = Stroke(width = unit * 0.008f))

        drawRoundRect(
            color = Color(0xFFE6CBB7),
            topLeft = Offset(center.x - unit * 0.07f, center.y + unit * 0.015f),
            size = Size(unit * 0.14f, unit * 0.19f),
            cornerRadius = CornerRadius(unit * 0.035f),
        )
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF233B5F), Color(0xFF4A6386), Color(0xFF31496D)),
                start = Offset(center.x - unit * 0.20f, center.y - unit * 0.30f),
                end = Offset(center.x + unit * 0.20f, center.y + unit * 0.16f),
            ),
            topLeft = Offset(center.x - unit * 0.205f, center.y - unit * 0.31f),
            size = Size(unit * 0.41f, unit * 0.50f),
        )
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE8D8), Color(0xFFE9CDBB), Color(0xFFD9B6A2)),
                start = Offset(center.x - unit * 0.14f, center.y - unit * 0.20f),
                end = Offset(center.x + unit * 0.14f, center.y + unit * 0.16f),
            ),
            topLeft = Offset(center.x - unit * 0.145f, center.y - unit * 0.21f),
            size = Size(unit * 0.29f, unit * 0.37f),
        )
        val fringe = Path().apply {
            moveTo(center.x - unit * 0.15f, center.y - unit * 0.11f)
            cubicTo(
                center.x - unit * 0.17f, center.y - unit * 0.26f,
                center.x - unit * 0.06f, center.y - unit * 0.31f,
                center.x + unit * 0.03f, center.y - unit * 0.24f,
            )
            cubicTo(
                center.x + unit * 0.11f, center.y - unit * 0.25f,
                center.x + unit * 0.14f, center.y - unit * 0.20f,
                center.x + unit * 0.15f, center.y - unit * 0.11f,
            )
            cubicTo(
                center.x + unit * 0.06f, center.y - unit * 0.15f,
                center.x - unit * 0.04f, center.y - unit * 0.13f,
                center.x - unit * 0.15f, center.y - unit * 0.11f,
            )
            close()
        }
        drawPath(fringe, Color(0xFF2A4266))
        drawRoundRect(
            color = Color(0xFF344D72),
            topLeft = Offset(center.x - unit * 0.19f, center.y - unit * 0.12f),
            size = Size(unit * 0.055f, unit * 0.26f),
            cornerRadius = CornerRadius(unit * 0.03f),
        )
        drawRoundRect(
            color = Color(0xFF344D72),
            topLeft = Offset(center.x + unit * 0.135f, center.y - unit * 0.12f),
            size = Size(unit * 0.055f, unit * 0.26f),
            cornerRadius = CornerRadius(unit * 0.03f),
        )

        val collar = Path().apply {
            moveTo(center.x - unit * 0.13f, center.y + unit * 0.15f)
            lineTo(center.x, center.y + unit * 0.27f)
            lineTo(center.x + unit * 0.13f, center.y + unit * 0.15f)
            lineTo(center.x + unit * 0.085f, center.y + unit * 0.13f)
            lineTo(center.x, center.y + unit * 0.20f)
            lineTo(center.x - unit * 0.085f, center.y + unit * 0.13f)
            close()
        }
        drawPath(collar, Color.White.copy(alpha = 0.96f))
        drawPath(collar, Color(0xFFC3D6E2), style = Stroke(width = unit * 0.006f))
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFFFE9BE), Color(0xFFD6B782), Color(0xFFB18A55)),
            ),
            radius = unit * 0.028f,
            center = Offset(center.x, center.y + unit * 0.235f),
        )

        val crest = Path().apply {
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
            crest,
            Brush.linearGradient(
                listOf(Color(0xFFFFE9BD), Color(0xFFD6B782), Color(0xFFB58B54)),
                start = Offset(center.x, center.y - unit * 0.42f),
                end = Offset(center.x, center.y - unit * 0.30f),
            ),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.95f),
            start = Offset(center.x - unit * 0.14f, center.y - unit * 0.30f),
            end = Offset(center.x + unit * 0.14f, center.y - unit * 0.30f),
            strokeWidth = unit * 0.008f,
        )
    }
}

private fun decodeOwnerPortrait(context: Context, uri: Uri): Bitmap? {
    return try {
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
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            )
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
        if (transform.isIdentity) decoded
        else {
            try {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, transform, true)
                    .also { if (it !== decoded) decoded.recycle() }
            } catch (error: Exception) {
                decoded.recycle()
                throw error
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun cropOwnerPortrait(
    source: Bitmap,
    x: Float,
    y: Float,
    zoom: Float,
): Bitmap? {
    return try {
        val cropEdge = (minOf(source.width, source.height) / zoom.coerceIn(1f, 3f))
            .roundToInt()
            .coerceAtLeast(1)
        val left = ((source.width - cropEdge) * x.coerceIn(0f, 1f))
            .roundToInt()
            .coerceIn(0, source.width - cropEdge)
        val top = ((source.height - cropEdge) * y.coerceIn(0f, 1f))
            .roundToInt()
            .coerceIn(0, source.height - cropEdge)
        val cropped = Bitmap.createBitmap(source, left, top, cropEdge, cropEdge)
        if (cropped === source) {
            cropped.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalStateException("The portrait crop could not be copied.")
        } else {
            cropped
        }
    } catch (_: Exception) {
        null
    }
}
