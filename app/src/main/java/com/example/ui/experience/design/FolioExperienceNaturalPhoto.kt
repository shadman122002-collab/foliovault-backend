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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicReference

enum class FolioNaturalPhotoVariant {
    WELCOME_LAKE,
    RAINFOREST_CANOPY,
}

internal const val FOLIO_NATURAL_PHOTO_CREDITS = "Photography: Sergey Pesterev (Welcome lake) and Katherina Lipatnikova (Costa Rica rainforest) · Unsplash License"

private const val WELCOME_LAKE_PHOTO_URL =
    "https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82"
// Katherina Lipatnikova — dense jungle foliage, Manuel Antonio, Costa Rica.
// Published on Unsplash under the Unsplash License (18 June 2025).
private const val RAINFOREST_CANOPY_PHOTO_URL =
    "https://images.unsplash.com/photo-1750209297509-fac28ff65d02?auto=format&fit=crop&w=1800&q=82"
private const val MAX_NATURAL_PHOTO_BYTES = 12 * 1024 * 1024

/**
 * G0 nature-photo layer. Image bytes are fetched over HTTPS into RAM only; there is no
 * Coil disk cache, file write or persistent photo copy. Failed/offline loads leave the
 * caller's porcelain/atmosphere surface visible.
 */
@Composable
fun FolioExperienceNaturalPhoto(
    variant: FolioNaturalPhotoVariant,
    modifier: Modifier = Modifier,
    alpha: Float = 0.18f,
) {
    val sourceUrl = when (variant) {
        FolioNaturalPhotoVariant.WELCOME_LAKE -> WELCOME_LAKE_PHOTO_URL
        FolioNaturalPhotoVariant.RAINFOREST_CANOPY -> RAINFOREST_CANOPY_PHOTO_URL
    }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    val latestBitmap = rememberUpdatedState(bitmap)
    DisposableEffect(Unit) {
        onDispose {
            latestBitmap.value?.takeIf { !it.isRecycled }?.recycle()
        }
    }
    LaunchedEffect(sourceUrl) {
        bitmap?.takeIf { !it.isRecycled }?.recycle()
        bitmap = null
        // withContext can be cancelled after a native Bitmap has been decoded but before
        // its result is resumed on the UI dispatcher. Keep an explicit temporary owner
        // so that this cancellation window cannot orphan the native allocation.
        val decodedBitmap = AtomicReference<Bitmap?>(null)
        try {
            val loaded = withContext(Dispatchers.IO) {
                var connection: HttpURLConnection? = null
                try {
                    val url = URL(sourceUrl)
                    require(url.protocol.equals("https", ignoreCase = true)) {
                        "Natural photo source must use HTTPS."
                    }
                    connection = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 3500
                        readTimeout = 4500
                        instanceFollowRedirects = false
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
                    val encodedImage = connection.inputStream.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var totalBytes = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            totalBytes += count
                            require(totalBytes <= MAX_NATURAL_PHOTO_BYTES) {
                                "Natural photo source exceeded the in-memory image budget."
                            }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    val bounds = Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(encodedImage, 0, encodedImage.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                    var sample = 1
                    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) {
                        sample *= 2
                    }
                    BitmapFactory.decodeByteArray(
                        encodedImage,
                        0,
                        encodedImage.size,
                        Options().apply {
                            inSampleSize = sample
                            inPreferredConfig = Bitmap.Config.RGB_565
                        },
                    )?.also(decodedBitmap::set)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                } finally {
                    connection?.disconnect()
                }
            }
            bitmap = loaded
            if (loaded != null) decodedBitmap.compareAndSet(loaded, null)
        } finally {
            // A bitmap transferred to Compose is removed from this temporary owner.
            // Any bitmap still held here belongs to the cancelled/failed effect.
            decodedBitmap.getAndSet(null)
                ?.takeIf { it !== bitmap && !it.isRecycled }
                ?.recycle()
        }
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
