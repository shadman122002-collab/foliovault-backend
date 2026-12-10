package com.example.foliovault.design

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.currentCoroutineContext
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL

object FolioPalette {
    val Pearl = Color(0xFFF5F2EF)
    val Porcelain = Color(0xDDFCFAF7)
    val Opal = Color(0xFFF1EDF2)
    val Sage = Color(0xFFE8EEE8)
    val Ink = Color(0xFF25343D)
    val SecondaryInk = Color(0xFF59666E)
    val MutedInk = Color(0xFF56636B)
    val CoreBlue = Color(0xFF356887)
    val CoreBlueDeep = Color(0xFF285574)
    val CoreCyan = Color(0xFF83B9C8)
    val Rose = Color(0xFFEBDCE1)
    val Lavender = Color(0xFFE6E0EF)
    val Success = Color(0xFF3B674F)
    val Warning = Color(0xFF765226)
    val Danger = Color(0xFF984343)
    val Outline = Color(0xFFD8D8D4)
    val GlassWhite = Color(0xB8FFFFFF)
    val Scrim = Color(0x6625343D)
}

private val FolioLightScheme = lightColorScheme(
    primary = FolioPalette.CoreBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9F0),
    onPrimaryContainer = FolioPalette.CoreBlueDeep,
    secondary = Color(0xFF5D786F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2ECE5),
    onSecondaryContainer = Color(0xFF38564B),
    tertiary = Color(0xFF75617B),
    onTertiary = Color.White,
    tertiaryContainer = FolioPalette.Lavender,
    onTertiaryContainer = Color(0xFF594A60),
    background = FolioPalette.Pearl,
    onBackground = FolioPalette.Ink,
    surface = FolioPalette.Porcelain,
    onSurface = FolioPalette.Ink,
    surfaceVariant = Color(0xFFECEDEA),
    onSurfaceVariant = FolioPalette.SecondaryInk,
    outline = FolioPalette.Outline,
    error = FolioPalette.Danger,
    onError = Color.White,
)

@Composable
fun FolioVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FolioLightScheme,
        typography = Typography(),
        content = content,
    )
}

@Composable
fun rememberFolioMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val resolver = context.contentResolver
        val animatorScale = runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        val transitionScale = runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
        }.getOrDefault(1f)
        val windowScale = runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.WINDOW_ANIMATION_SCALE, 1f)
        }.getOrDefault(1f)
        animatorScale > 0f && transitionScale > 0f && windowScale > 0f
    }
}

enum class FolioNatureScene(val url: String) {
    WELCOME("https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82"),
    AUTHENTICATION("https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82"),
    WORKSPACE("https://images.unsplash.com/photo-1750209297509-fac28ff65d02?auto=format&fit=crop&w=1800&q=82"),
}

private object FolioAtmosphereCache {
    private val photos = mutableMapOf<FolioNatureScene, WeakReference<Bitmap>>()

    @Synchronized
    fun get(scene: FolioNatureScene): Bitmap? =
        photos[scene]?.get()?.takeUnless { it.isRecycled }

    @Synchronized
    fun put(scene: FolioNatureScene, bitmap: Bitmap) {
        photos[scene] = WeakReference(bitmap)
    }
}

@Composable
fun FolioAtmosphere(
    modifier: Modifier = Modifier,
    scene: FolioNatureScene? = null,
    photoAlpha: Float = 0.76f,
    content: @Composable BoxScope.() -> Unit,
) {
    val (photo, setPhoto) = remember(scene) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(scene) {
        setPhoto(
            scene?.let { selected ->
                FolioAtmosphereCache.get(selected) ?: try {
                    val parentContext = currentCoroutineContext()
                    withContext(Dispatchers.IO) { downloadAtmospherePhoto(selected.url, parentContext) }
                        ?.also { FolioAtmosphereCache.put(selected, it) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            },
        )
    }
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.linearGradient(
                listOf(FolioPalette.Pearl, Color(0xFFF7F4F2), FolioPalette.Opal, FolioPalette.Sage),
            ),
        ),
    ) {
        photo?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = photoAlpha,
            )
        }
        // FAV reference treatment: keep the natural photograph perceptible,
        // then blend a restrained scene-matched fern / moss / mist gradient over it.
        // This is deliberately neither a white veil nor an opaque gradient fill.
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    listOf(
                        Color(0x1C355F49),
                        Color(0x267E9452),
                        Color(0x1D43867C),
                        Color(0x18D5C58B),
                    ),
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color(0x08FFFFFF), Color(0x10F5F2EF), Color(0x2B203D34)),
                ),
            ),
        )
        content()
    }
}

private fun downloadAtmospherePhoto(url: String, coroutineContext: CoroutineContext): Bitmap? {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 7_000
        readTimeout = 8_000
        instanceFollowRedirects = false
        requestMethod = "GET"
        setRequestProperty("Accept", "image/jpeg,image/*;q=0.8")
    }
    val maxBytes = 12 * 1024 * 1024
    val scratch = ByteArray(maxBytes + 1)
    return try {
        coroutineContext.ensureActive()
        connection.connect()
        coroutineContext.ensureActive()
        if (connection.responseCode !in 200..299) return null
        if (connection.contentLengthLong > maxBytes) return null
        var total = 0
        connection.inputStream.use { input ->
            while (total < scratch.size) {
                coroutineContext.ensureActive()
                val count = input.read(scratch, total, scratch.size - total)
                if (count < 0) break
                total += count
            }
        }
        if (total == 0 || total > maxBytes) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(scratch, 0, total, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeByteArray(scratch, 0, total, options)
        try {
            coroutineContext.ensureActive()
        } catch (cancelled: CancellationException) {
            decoded?.recycle()
            throw cancelled
        }
        decoded
    } finally {
        scratch.fill(0)
        connection.disconnect()
    }
}

@Composable
fun FolioContentSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier
            .shadow(2.dp, shape, ambientColor = Color(0x1425343D), spotColor = Color(0x1A25343D))
            .border(1.dp, FolioPalette.Outline, shape),
        shape = shape,
        color = FolioPalette.Porcelain,
        contentColor = FolioPalette.Ink,
        tonalElevation = 0.dp,
        content = content,
    )
}

@Composable
fun FolioGlassSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier.border(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.9f),
                    FolioPalette.CoreCyan.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.55f),
                    FolioPalette.Rose.copy(alpha = 0.55f),
                ),
            ),
            shape,
        ),
        shape = shape,
        color = FolioPalette.GlassWhite,
        contentColor = FolioPalette.Ink,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(
                            Color(0x168AA56A),
                            Color(0x124E8C82),
                            Color(0x18E0CB91),
                        ),
                    ),
                ),
            )
            content()
            Box(
                Modifier.fillMaxWidth().height(1.dp).align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.9f),
                                FolioPalette.CoreCyan.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.7f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }
    }
}
