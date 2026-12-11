package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

@Composable
fun OwnerProfileScreen(
    modifier: Modifier = Modifier,
    onSecurity: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val avatarFile = remember(context) { File(context.filesDir, "owner-portrait-v1.jpg") }
    var avatar by remember { mutableStateOf<Bitmap?>(null) }
    var pending by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var horizontal by remember { mutableFloatStateOf(0f) }
    var vertical by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(avatarFile) {
        avatar = withContext(Dispatchers.IO) {
            if (avatarFile.exists()) BitmapFactory.decodeFile(avatarFile.absolutePath) else null
        }
    }
    DisposableEffect(avatar) { onDispose { avatar?.takeIf { !it.isRecycled }?.recycle() } }
    DisposableEffect(pending) { onDispose { pending?.takeIf { !it.isRecycled }?.recycle() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            error = null
            status = null
            try {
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
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalArgumentException("The selected file is not a readable image.")
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                pending?.recycle()
                pending = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    ?: throw IllegalArgumentException("The selected image could not be decoded.")
                zoom = 1f
                horizontal = 0f
                vertical = 0f
                status = "Adjust the circular crop, then save it on this device."
            } catch (failure: Exception) {
                error = failure.message ?: "The image could not be loaded."
            }
        }
    }

    Column(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text("Owner identity", color = Color(0xFF18384D), fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text("Local presentation profile · stored only on this device", color = Color(0xFF607985), fontSize = 12.sp)
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xF7FFFFFF), Color(0xE8EAF3F3), Color(0xF4FFFFFF))))
                .border(1.dp, Color(0xBFFFFFFF), RoundedCornerShape(28.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (pending != null) {
                Image(pending!!.asImageBitmap(), contentDescription = "Selected portrait crop preview", contentScale = ContentScale.Crop,
                    modifier = Modifier.size(132.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape))
            } else if (avatar != null) {
                Image(avatar!!.asImageBitmap(), contentDescription = "Saved local Owner portrait", contentScale = ContentScale.Crop,
                    modifier = Modifier.size(132.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape))
            } else {
                DefaultOwnerEmblem()
            }
            Spacer(Modifier.height(12.dp))
            Text("Owner", color = Color(0xFF17364B), fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            Text("This portrait does not change authentication or authorization identity.", color = Color(0xFF607985), fontSize = 11.sp)
            if (pending != null) {
                Spacer(Modifier.height(16.dp))
                Text("Crop zoom", color = Color(0xFF17364B), fontSize = 12.sp)
                Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 1f..3f)
                Text("Horizontal crop", color = Color(0xFF17364B), fontSize = 12.sp)
                Slider(value = horizontal, onValueChange = { horizontal = it }, valueRange = -1f..1f)
                Text("Vertical crop", color = Color(0xFF17364B), fontSize = 12.sp)
                Slider(value = vertical, onValueChange = { vertical = it }, valueRange = -1f..1f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pending?.recycle(); pending = null; status = null }) { Text("Cancel") }
                    Button(onClick = {
                        val source = pending ?: return@Button
                        saving = true
                        error = null
                        val crop = cropSquare(source, zoom, horizontal, vertical)
                        val temp = File(context.filesDir, "owner-portrait-v1.tmp")
                        val backup = File(context.filesDir, "owner-portrait-v1.bak")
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
                            avatar?.recycle()
                            avatar = BitmapFactory.decodeFile(avatarFile.absolutePath)
                            pending?.recycle()
                            pending = null
                            status = "Portrait saved locally."
                        } catch (failure: Exception) {
                            temp.delete()
                            error = failure.message ?: "Could not save the portrait."
                        } finally {
                            crop.recycle()
                            saving = false
                        }
                    }, enabled = !saving) {
                        if (saving) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("Save portrait")
                    }
                }
            } else {
                Spacer(Modifier.height(12.dp))
                Button(onClick = { picker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) }) {
                    Icon(Icons.Rounded.Edit, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (avatar == null) "Choose personal portrait" else "Change portrait")
                }
                if (avatar != null) {
                    TextButton(onClick = {
                        avatarFile.delete()
                        avatar?.recycle()
                        avatar = null
                        status = "Local portrait removed."
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, null)
                        Text("Remove portrait")
                    }
                }
            }
            error?.let { Text(it, color = Color(0xFF9B3E38), fontSize = 12.sp) }
            status?.let { Text(it, color = Color(0xFF286A5A), fontSize = 12.sp) }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(Color(0xF0F7FAFA)).padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onSecurity).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, null, tint = Color(0xFF1C506A))
                Spacer(Modifier.width(12.dp))
                Text("Security & device sessions", color = Color(0xFF18384D), modifier = Modifier.weight(1f))
                Text("›", color = Color(0xFF607985), fontSize = 22.sp)
            }
            Divider()
            TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Sign out of Owner session") }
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
