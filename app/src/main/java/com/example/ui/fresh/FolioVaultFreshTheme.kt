package com.example.ui.fresh

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object FolioFreshPalette {
    val ink = Color(0xFF26323B)
    val muted = Color(0xFF71808A)
    val blue = Color(0xFF477EAA)
    val blueDeep = Color(0xFF27577C)
    val cyan = Color(0xFF9ACFD7)
    val pearl = Color(0xFFF8F6F1)
    val porcelain = Color(0xFFFFFEFB)
    val sage = Color(0xFFDCE8DE)
    val rose = Color(0xFFEADCE5)
    val lavender = Color(0xFFE5E1F0)
    val line = Color(0xFFDDE3E2)
    val success = Color(0xFF3F806A)
    val warning = Color(0xFF9A6C35)
    val danger = Color(0xFFAD5656)
}

private val FolioFreshTypography = Typography(
    displayLarge = androidx.compose.material3.Typography().displayLarge.copy(
        fontSize = 42.sp, lineHeight = 48.sp, fontWeight = FontWeight.Light, color = FolioFreshPalette.ink
    ),
    headlineLarge = androidx.compose.material3.Typography().headlineLarge.copy(
        fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Medium, color = FolioFreshPalette.ink
    ),
    headlineMedium = androidx.compose.material3.Typography().headlineMedium.copy(
        fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium, color = FolioFreshPalette.ink
    ),
    titleLarge = androidx.compose.material3.Typography().titleLarge.copy(
        fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, color = FolioFreshPalette.ink
    ),
    bodyLarge = androidx.compose.material3.Typography().bodyLarge.copy(
        fontSize = 16.sp, lineHeight = 24.sp, color = FolioFreshPalette.ink
    ),
    bodyMedium = androidx.compose.material3.Typography().bodyMedium.copy(
        fontSize = 14.sp, lineHeight = 21.sp, color = FolioFreshPalette.ink
    ),
    labelLarge = androidx.compose.material3.Typography().labelLarge.copy(
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun FolioVaultFreshTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = FolioFreshPalette.blueDeep,
            onPrimary = Color.White,
            secondary = FolioFreshPalette.sage,
            onSecondary = FolioFreshPalette.ink,
            background = FolioFreshPalette.pearl,
            onBackground = FolioFreshPalette.ink,
            surface = FolioFreshPalette.porcelain,
            onSurface = FolioFreshPalette.ink,
            surfaceVariant = Color(0xFFF0F1EC),
            onSurfaceVariant = FolioFreshPalette.muted,
            error = FolioFreshPalette.danger
        ),
        typography = FolioFreshTypography,
        content = content
    )
}

@Composable
internal fun FolioAtmosphere(modifier: Modifier = Modifier) {
    Box(
        modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFF9F7F1), Color(0xFFE7EEE9), Color(0xFFE8EAF2), Color(0xFFF8EEF0)
                )
            )
        )
    )
}

@Composable
internal fun FolioPorcelain(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFDFDFCF9))
            .border(1.dp, Color(0xBFFFFFFF), RoundedCornerShape(24.dp))
            .padding(padding),
        content = { content() }
    )
}

@Composable
internal fun FolioGlass(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xEFFFFFFF), Color(0xCFEDEFF0), Color(0xDFF9F3F1))
                )
            )
            .border(1.dp, Color(0xEFFFFFFF), RoundedCornerShape(28.dp))
            .padding(16.dp),
        content = { content() }
    )
}
