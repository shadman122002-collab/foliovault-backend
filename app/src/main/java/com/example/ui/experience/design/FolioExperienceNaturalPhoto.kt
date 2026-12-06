package com.example.ui.experience.design

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapFactory.Options
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

internal const val FOLIO_NATURAL_HERO_PHOTO_URL = "https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82`"
internal const val FOLIO_NATURAL_HERO_PHOTO_ATTRIBUTION = "`"

/**
 * G0 nature-photo layer. Image bytes are fetched over HTTPS into RAM only; there is no
 * Coil disk cache, file write or persistent photo copy. Failed/offline loads leave the
 * caller's porcelain/atmosphere surface visible.
 */
@Composable
fun FolioExperienceNaturalPhoto(
    modifier: Modifier = Modifier,
    alpha: Float = 0.18f,
) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    val latestBitmap = rememberUpdatedState(bitmap)
    DisposableEffect(Unit) {
        onDispose {
            latestBitmap.value?.takeIf { !it.isRecycled }?.recycle()
        }
    }
    LaunchedEffect(FOLIO_NATURAL_HERO_PHOTO_URL) {
        val loaded = withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(FOLIO_NATURAL_HERO_PHOTO_URL)
                require(url.protocol.equals("https", ignoreCase = true)) {
                    "Natural photo source must use HTTPS."
                }
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3500
                    readTimeout = 4500
                    instanceFollowRedirects = true
                    useCaches = false
                }
                connection.connect()
                require(connection.url.protocol.equals("https", ignoreCase = true)) {
                    "Natural photo redirects must remain HTTPS."
                }
                require(connection.responseCode in 200..299) { "Natural photo request failed." }
                require(connection.contentType?.startsWith("image/") == true) {
                    "Natural photo source did not return an image."
                }
                require(connection.contentLengthLong < 0L || connection.contentLengthLong <= 12L * 1024L * 1024L) {
                    "Natural photo source exceeded the in-memory image budget."
                }
                val options = Options().apply { inJustDecodeBounds = true }
                connection.inputStream.use { BitmapFactory.decodeStream(it, null, options) }
                if (options.outWidth <= 0 || options.outHeight <= 0) return@withContext null
                var sample = 1
                while (options.outWidth / sample > 1600 || options.outHeight / sample > 1600) {
                    sample *= 2
                }
                connection.disconnect()
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3500
                    readTimeout = 4500
                    instanceFollowRedirects = true
                    useCaches = false
                }
                connection.connect()
                require(connection.url.protocol.equals("https", ignoreCase = true))
                require(connection.responseCode in 200..299)
                require(connection.contentType?.startsWith("image/") == true)
                require(connection.contentLengthLong < 0L || connection.contentLengthLong <= 12L * 1024L * 1024L)
                connection.inputStream.use {
                    BitmapFactory.decodeStream(
                        it,
                        null,
                        Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.RGB_565
                        },
                    )
                }
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
        bitmap?.takeIf { !it.isRecycled }?.recycle()
        bitmap = loaded
    }
    Box(modifier) {
        bitmap?.takeIf { !it.isRecycled }?.let { photo ->
            Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(alpha.coerceIn(0f, 0.28f)),
            )
        }
    }
}
