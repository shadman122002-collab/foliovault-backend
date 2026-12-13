package com.example.foliovault.owner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import com.example.ui.viewmodel.OwnerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

@Composable
fun OwnerProfileScreen(
    state: OwnerUiState,
    modifier: Modifier = Modifier,
    onSecurity: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val avatarFile = remember(context) { File(context.filesDir, "owner-portrait-v1.jpg") }
    var avatar by remember { mutableStateOf<Bitmap?>(null) }
    var pending by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var horizontal by remember { mutableFloatStateOf(0f) }
    var vertical by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val securityInteractionSource = remember { MutableInteractionSource() }
    val securityRowFocused by securityInteractionSource.collectIsFocusedAsState()

    LaunchedEffect(avatarFile) {
        avatar = withContext(Dispatchers.IO) {
            if (avatarFile.exists()) BitmapFactory.decodeFile(avatarFile.absolutePath) else null
        }
    }
    DisposableEffect(avatar) { onDispose { avatar?.takeIf { !it.isRecycled }?.recycle() } }
    DisposableEffect(pending) { onDispose { pending?.takeIf { !it.isRecycled }?.recycle() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                error = null
                status = null
                loading = true
                try {
                    val decoded = withContext(Dispatchers.IO) { decodeAvatarUri(context, uri) }
                    pending?.takeIf { !it.isRecycled }?.recycle()
                    pending = decoded
                    zoom = 1f
                    horizontal = 0f
                    vertical = 0f
                    status = "Adjust the circular crop, then save it on this device."
                } catch (failure: Exception) {
                    error = failure.message ?: "The image could not be loaded."
                } finally {
                    loading = false
                }
            }
        }
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text("Owner identity", color = ProfileInk, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            Text("Local presentation profile · stored only on this device", color = ProfileMuted, fontSize = 12.sp)
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.surface.copy(alpha = 0.97f), MaterialTheme.colorScheme.surface.copy(alpha = 0.90f), MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))))
                .border(1.dp, Color(0xBFFFFFFF), RoundedCornerShape(28.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                pending != null -> Image(
                    pending!!.asImageBitmap(), contentDescription = "Selected portrait crop preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(132.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape),
                )
                avatar != null -> Image(
                    avatar!!.asImageBitmap(), contentDescription = "Saved local Owner portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(132.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape),
                )
                else -> DefaultOwnerEmblem()
            }
            Text("Owner", color = ProfileInk, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            Text("This portrait does not change authentication or authorization identity.", color = ProfileMuted, fontSize = 11.sp)
            if (pending != null) {
                Text("Crop zoom", color = ProfileInk, fontSize = 12.sp)
                Slider(value = zoom, onValueChange = { zoom = it }, enabled = !saving, valueRange = 1f..3f, modifier = Modifier.semantics { contentDescription = "Portrait crop zoom"; stateDescription = "${(zoom * 100).toInt()} percent" })
                Text("Horizontal crop", color = ProfileInk, fontSize = 12.sp)
                Slider(value = horizontal, onValueChange = { horizontal = it }, enabled = !saving, valueRange = -1f..1f, modifier = Modifier.semantics { contentDescription = "Horizontal portrait crop"; stateDescription = "${(horizontal * 100).toInt()} percent" })
                Text("Vertical crop", color = ProfileInk, fontSize = 12.sp)
                Slider(value = vertical, onValueChange = { vertical = it }, enabled = !saving, valueRange = -1f..1f, modifier = Modifier.semantics { contentDescription = "Vertical portrait crop"; stateDescription = "${(vertical * 100).toInt()} percent" })
                val cancelCrop: () -> Unit = {
                    pending?.takeIf { !it.isRecycled }?.recycle()
                    pending = null
                    status = null
                }
                val saveCrop: () -> Unit = {
                    pending?.let { source ->
                        val cropZoom = zoom
                        val cropHorizontal = horizontal
                        val cropVertical = vertical
                        saving = true
                        error = null
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    saveCroppedAvatar(source, cropZoom, cropHorizontal, cropVertical, avatarFile)
                                }
                                val updated = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(avatarFile.absolutePath) }
                                avatar?.takeIf { !it.isRecycled }?.recycle()
                                avatar = updated
                                pending?.takeIf { !it.isRecycled }?.recycle()
                                pending = null
                                status = "Portrait saved locally."
                            } catch (failure: Exception) {
                                error = failure.message ?: "Could not save the portrait."
                            } finally {
                                saving = false
                            }
                        }
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stackCropActions = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                    if (stackCropActions) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = cancelCrop, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                            Button(onClick = saveCrop, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                                if (saving) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("Save portrait")
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = cancelCrop, enabled = !saving) { Text("Cancel") }
                            Button(onClick = saveCrop, enabled = !saving) {
                                if (saving) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("Save portrait")
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { picker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                    enabled = !loading,
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.Edit, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (avatar == null) "Choose personal portrait" else "Change portrait")
                }
                if (avatar != null) {
                    TextButton(onClick = {
                        avatarFile.delete()
                        avatar?.takeIf { !it.isRecycled }?.recycle()
                        avatar = null
                        status = "Local portrait removed."
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, null)
                        Text("Remove portrait")
                    }
                }
            }
            error?.let { Text(it, color = Color(0xFF9B3E38), fontSize = 12.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            status?.let { Text(it, color = Color(0xFF286A5A), fontSize = 12.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Verified session", color = ProfileInk, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.semantics { heading() })
            Text("Your Owner session is active.", color = ProfileInk, fontSize = 13.sp)
            val expiry = remember(state.sessionExpiresAtEpoch) {
                if (state.sessionExpiresAtEpoch > 0L) {
                    java.time.Instant.ofEpochSecond(state.sessionExpiresAtEpoch)
                        .atZone(java.time.ZoneId.systemDefault())
                        .format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a"))
                } else "Not available"
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stackExpiry = maxWidth < 420.dp || LocalDensity.current.fontScale >= 1.5f
                if (stackExpiry) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Session expires", color = ProfileMuted, fontSize = 12.sp)
                        Text(expiry, color = ProfileInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Session expires", color = ProfileMuted, fontSize = 12.sp)
                        Text(expiry, color = ProfileInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)).padding(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(
                        interactionSource = securityInteractionSource,
                        indication = LocalIndication.current,
                        onClick = onSecurity,
                    )
                    .semantics { role = Role.Button }
                    .then(
                        if (securityRowFocused) Modifier.border(2.dp, Color(0xFF1C506A), RoundedCornerShape(14.dp))
                        else Modifier,
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Security, null, tint = Color(0xFF1C506A))
                Spacer(Modifier.width(12.dp))
                Text("Security & device sessions", color = ProfileInk, modifier = Modifier.weight(1f))
                Text("›", color = ProfileMuted, fontSize = 22.sp)
            }
            Divider()
            TextButton(onClick = onSignOut, enabled = !state.isBusy, modifier = Modifier.fillMaxWidth()) { Text("Sign out of Owner session") }
        }
    }
}

@Composable
private fun DefaultOwnerEmblem() {
    Box(
        Modifier.size(132.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFE9F1F2), Color(0xFFB8D0D7), Color(0xFFF7F4EE))))
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Person, null, tint = Color(0xFF315B70), modifier = Modifier.size(66.dp))
        Icon(Icons.Rounded.WorkspacePremium, null, tint = Color(0xFFB58B4B), modifier = Modifier.size(34.dp).offset(y = (-42).dp))
    }
}

private fun decodeAvatarUri(context: android.content.Context, uri: Uri): Bitmap {
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > MAX_SOURCE_BYTES) throw IllegalArgumentException("Choose an image smaller than 8 MiB.")
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: throw IllegalArgumentException("The selected image could not be opened.")

    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("The selected file is not a readable image.")
        }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        ) ?: throw IllegalArgumentException("The selected image could not be decoded.")
    } finally {
        // The decoded Bitmap is the only retained representation; clear the
        // compressed source bytes from this temporary heap buffer immediately.
        bytes.fill(0)
    }
}

private fun saveCroppedAvatar(source: Bitmap, zoom: Float, horizontal: Float, vertical: Float, avatarFile: File) {
    val crop = cropSquare(source, zoom, horizontal, vertical)
    val temp = File(avatarFile.parentFile, "owner-portrait-v1.tmp")
    val backup = File(avatarFile.parentFile, "owner-portrait-v1.bak")
    try {
        FileOutputStream(temp).use { stream ->
            if (!crop.compress(Bitmap.CompressFormat.JPEG, 86, stream)) throw IllegalStateException("Portrait compression failed.")
            stream.fd.sync()
        }
        if (avatarFile.exists() && !avatarFile.renameTo(backup)) throw IllegalStateException("Could not preserve the previous portrait.")
        if (!temp.renameTo(avatarFile)) {
            if (backup.exists()) backup.renameTo(avatarFile)
            throw IllegalStateException("Could not save the new portrait.")
        }
        backup.delete()
    } finally {
        crop.recycle()
        temp.delete()
    }
}

private fun cropSquare(source: Bitmap, zoom: Float, horizontal: Float, vertical: Float): Bitmap {
    val base = min(source.width, source.height).toFloat()
    val cropSize = (base / zoom.coerceIn(1f, 3f)).toInt().coerceAtLeast(1)
    val maxX = (source.width - cropSize).coerceAtLeast(0)
    val maxY = (source.height - cropSize).coerceAtLeast(0)
    val left = ((maxX / 2f) + horizontal.coerceIn(-1f, 1f) * maxX / 2f).toInt().coerceIn(0, maxX)
    val top = ((maxY / 2f) + vertical.coerceIn(-1f, 1f) * maxY / 2f).toInt().coerceIn(0, maxY)
    val cropped = Bitmap.createBitmap(source, left, top, cropSize, cropSize)
    return Bitmap.createScaledBitmap(cropped, 512, 512, true).also { if (it !== cropped) cropped.recycle() }
}

private const val MAX_SOURCE_BYTES = 8L * 1024L * 1024L
private val ProfileInk: Color @Composable get() = MaterialTheme.colorScheme.onSurface
private val ProfileMuted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
