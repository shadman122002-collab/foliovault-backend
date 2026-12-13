package com.example.foliovault.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.math.max

/**
 * Bounded, RAM-only delivery for the approved static nature photographs.
 * No disk cache, app-file write, user metadata or document identifier is involved.
 */
@Composable
fun FolioNaturalPhotoBackground(
    url: String,
    alpha: Float,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val bitmapState = produceState<Bitmap?>(initialValue = null, url) {
        // A changed route must stop sampling the previous image immediately.
        // produceState retains its last value when a key changes, so explicitly
        // clear it before loading the next approved static URL.
        value = null
        value = loadNaturalPhoto(url)
    }
    val bitmap = bitmapState.value
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.graphicsLayer { this.alpha = alpha.coerceIn(0f, 1f) },
        )
    }
    DisposableEffect(bitmap) {
        onDispose { bitmap?.takeIf { !it.isRecycled }?.recycle() }
    }
}

private suspend fun loadNaturalPhoto(url: String): Bitmap? = withContext(Dispatchers.IO) {
    if (!url.startsWith("https://")) return@withContext null
    var connection: HttpsURLConnection? = null
    try {
        connection = (URL(url).openConnection() as? HttpsURLConnection) ?: return@withContext null
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "image/jpeg,image/webp,image/png")
        connection.connect()
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
        val declaredLength = connection.contentLengthLong
        if (declaredLength > MAX_ENCODED_BYTES) return@withContext null

        val output = ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_ENCODED_BYTES) return@withContext null
                output.write(buffer, 0, count)
            }
        }
        currentCoroutineContext().ensureActive()
        val bytes = output.toByteArray()
        if (bytes.isEmpty()) return@withContext null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val longestEdge = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (longestEdge / sampleSize > MAX_DECODE_EDGE) sampleSize *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
            inScaled = false
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        try {
            currentCoroutineContext().ensureActive()
            decoded
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            decoded?.takeIf { !it.isRecycled }?.recycle()
            throw cancelled
        }
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}

private const val MAX_ENCODED_BYTES = 12L * 1024L * 1024L
private const val MAX_DECODE_EDGE = 1600
