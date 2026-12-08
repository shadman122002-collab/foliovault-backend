package com.example.ui.fresh

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Bounded, memory-only atmospheric photography. The public image request contains no
 * FolioVault identifiers, document data, credentials or recipient metadata.
 */
@Composable
internal fun FolioFreshAtmospherePhoto(
    scene: String,
    modifier: Modifier = Modifier,
    opacity: Float = 0.22f
) {
    val source = if (scene == "welcome") WELCOME_PHOTO else FOREST_PHOTO
    val bitmapState = produceState<Bitmap?>(initialValue = null, source) {
        value = withContext(Dispatchers.IO) { loadBoundedPhoto(source) }
    }
    bitmapState.value?.let { bitmap ->
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            alpha = opacity
        )
    }
}

private suspend fun loadBoundedPhoto(source: String): Bitmap? {
    var connection: HttpURLConnection? = null
    return try {
        val url = URL(source)
        require(url.protocol == "https" && url.host == "images.unsplash.com")
        connection = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 4500
            readTimeout = 6500
            requestMethod = "GET"
            setRequestProperty("Accept", "image/jpeg,image/webp,image/png")
        }
        connection.connect()
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        val declaredLength = connection.contentLengthLong
        if (declaredLength > MAX_ENCODED_BYTES) return null
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(32 * 1024)
        connection.inputStream.use { input ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_ENCODED_BYTES) return null
                output.write(buffer, 0, count)
            }
        }
        buffer.fill(0)
        val encoded = output.toByteArray()
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_EDGE_PX) sample *= 2
            BitmapFactory.decodeByteArray(
                encoded, 0, encoded.size,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                    inDither = true
                }
            )
        } finally {
            encoded.fill(0)
        }
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}

private const val MAX_ENCODED_BYTES = 12 * 1024 * 1024
private const val MAX_EDGE_PX = 1600
private const val WELCOME_PHOTO =
    "https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82"
private const val FOREST_PHOTO =
    "https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82"
