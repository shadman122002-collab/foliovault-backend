package com.example.foliovault.design

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL

private data class FolioPaletteTokens(
    val pearl: Color,
    val porcelain: Color,
    val opal: Color,
    val sage: Color,
    val ink: Color,
    val secondaryInk: Color,
    val mutedInk: Color,
    val coreBlue: Color,
    val coreBlueDeep: Color,
    val coreCyan: Color,
    val rose: Color,
    val lavender: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val outline: Color,
    val glassWhite: Color,
    val scrim: Color,
)

private val FolioLightPalette = FolioPaletteTokens(
    pearl = Color(0xFFF5F2EF),
    porcelain = Color(0xFFFCFBF9),
    opal = Color(0xFFF1EDF2),
    sage = Color(0xFFE8EEE8),
    ink = Color(0xFF25343D),
    secondaryInk = Color(0xFF66747C),
    mutedInk = Color(0xFF87939A),
    coreBlue = Color(0xFF3D7195),
    coreBlueDeep = Color(0xFF285574),
    coreCyan = Color(0xFF83B9C8),
    rose = Color(0xFFEBDCE1),
    lavender = Color(0xFFE6E0EF),
    success = Color(0xFF477A61),
    warning = Color(0xFF956B37),
    danger = Color(0xFFAD5555),
    outline = Color(0xFFD8D8D4),
    glassWhite = Color(0xDFFFFFFF),
    scrim = Color(0x6625343D),
)

private val FolioDarkPalette = FolioPaletteTokens(
    pearl = Color(0xFF10171C),
    porcelain = Color(0xFF1A252C),
    opal = Color(0xFF222A35),
    sage = Color(0xFF182822),
    ink = Color(0xFFF0F3F4),
    secondaryInk = Color(0xFFB4C0C7),
    mutedInk = Color(0xFF8F9CA5),
    coreBlue = Color(0xFF89C3E2),
    coreBlueDeep = Color(0xFFA8D4E9),
    coreCyan = Color(0xFF74BBC9),
    rose = Color(0xFF3A2E3B),
    lavender = Color(0xFF353043),
    success = Color(0xFF8FC8A8),
    warning = Color(0xFFE6BD7D),
    danger = Color(0xFFF2A0A0),
    outline = Color(0xFF4C5961),
    glassWhite = Color(0xCC1E2A32),
    scrim = Color(0xAA060A0D),
)

private val LocalFolioPalette = staticCompositionLocalOf { FolioLightPalette }

object FolioPalette {
    val Pearl: Color @Composable get() = LocalFolioPalette.current.pearl
    val Porcelain: Color @Composable get() = LocalFolioPalette.current.porcelain
    val Opal: Color @Composable get() = LocalFolioPalette.current.opal
    val Sage: Color @Composable get() = LocalFolioPalette.current.sage
    val Ink: Color @Composable get() = LocalFolioPalette.current.ink
    val SecondaryInk: Color @Composable get() = LocalFolioPalette.current.secondaryInk
    val MutedInk: Color @Composable get() = LocalFolioPalette.current.mutedInk
    val CoreBlue: Color @Composable get() = LocalFolioPalette.current.coreBlue
    val CoreBlueDeep: Color @Composable get() = LocalFolioPalette.current.coreBlueDeep
    val CoreCyan: Color @Composable get() = LocalFolioPalette.current.coreCyan
    val Rose: Color @Composable get() = LocalFolioPalette.current.rose
    val Lavender: Color @Composable get() = LocalFolioPalette.current.lavender
    val Success: Color @Composable get() = LocalFolioPalette.current.success
    val Warning: Color @Composable get() = LocalFolioPalette.current.warning
    val Danger: Color @Composable get() = LocalFolioPalette.current.danger
    val Outline: Color @Composable get() = LocalFolioPalette.current.outline
    val GlassWhite: Color @Composable get() = LocalFolioPalette.current.glassWhite
    val Scrim: Color @Composable get() = LocalFolioPalette.current.scrim
}

private val FolioLightScheme = lightColorScheme(
    primary = Color(0xFF3D7195),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9F0),
    onPrimaryContainer = Color(0xFF285574),
    secondary = Color(0xFF718D86),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2ECE5),
    onSecondaryContainer = Color(0xFF38564B),
    tertiary = Color(0xFF927A98),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE6E0EF),
    onTertiaryContainer = Color(0xFF594A60),
    background = Color(0xFFF5F2EF),
    onBackground = Color(0xFF25343D),
    surface = Color(0xFFFCFBF9),
    onSurface = Color(0xFF25343D),
    surfaceVariant = Color(0xFFECEDEA),
    onSurfaceVariant = Color(0xFF66747C),
    outline = Color(0xFFD8D8D4),
    error = Color(0xFFAD5555),
    onError = Color.White,
)

private val FolioDarkScheme = darkColorScheme(
    primary = Color(0xFF89C3E2),
    onPrimary = Color(0xFF102A39),
    primaryContainer = Color(0xFF29475A),
    onPrimaryContainer = Color(0xFFD9F0FB),
    secondary = Color(0xFFABC9BC),
    onSecondary = Color(0xFF1D332B),
    secondaryContainer = Color(0xFF30483E),
    onSecondaryContainer = Color(0xFFD8EDE2),
    tertiary = Color(0xFFD0B9D8),
    onTertiary = Color(0xFF382C40),
    tertiaryContainer = Color(0xFF4A3C52),
    onTertiaryContainer = Color(0xFFF0DDF4),
    background = Color(0xFF10171C),
    onBackground = Color(0xFFF0F3F4),
    surface = Color(0xFF1A252C),
    onSurface = Color(0xFFF0F3F4),
    surfaceVariant = Color(0xFF2A353D),
    onSurfaceVariant = Color(0xFFB4C0C7),
    outline = Color(0xFF4C5961),
    error = Color(0xFFF2A0A0),
    onError = Color(0xFF3D1015),
)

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

@Composable
fun FolioVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalFolioPalette provides if (darkTheme) FolioDarkPalette else FolioLightPalette,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) FolioDarkScheme else FolioLightScheme,
            typography = Typography(),
            content = content,
        )
    }
}

enum class FolioNatureScene(val url: String) {
    WELCOME("https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82"),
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
    photoAlpha: Float = 0.24f,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var photo by remember(scene) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(scene) {
        photo = scene?.let { selected ->
            FolioAtmosphereCache.get(selected) ?: try {
                withContext(Dispatchers.IO) { downloadAtmospherePhoto(selected.url) }
                    ?.also { FolioAtmosphereCache.put(selected, it) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.linearGradient(
                if (isDark) {
                    listOf(Color(0xFF0B1217), Color(0xFF17232A), Color(0xFF1C242F), Color(0xFF17251F))
                } else {
                    listOf(FolioPalette.Pearl, Color(0xFFF7F4F2), FolioPalette.Opal, FolioPalette.Sage)
                },
            ),
        ),
    ) {
        photo?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = if (isDark) photoAlpha * 0.48f else photoAlpha,
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    if (isDark) {
                        listOf(Color(0x33212F38), Color(0x88404B55), Color(0xDD10171C))
                    } else {
                        listOf(Color(0x33FFFFFF), Color(0x44F5F2EF), Color(0x77FCFBF9))
                    },
                ),
            ),
        )
        content()
    }
}

private fun downloadAtmospherePhoto(url: String): Bitmap? {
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
        connection.connect()
        if (connection.responseCode !in 200..299) return null
        if (connection.contentLengthLong > maxBytes) return null
        var total = 0
        connection.inputStream.use { input ->
            while (total < scratch.size) {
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
        BitmapFactory.decodeByteArray(scratch, 0, total, options)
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
