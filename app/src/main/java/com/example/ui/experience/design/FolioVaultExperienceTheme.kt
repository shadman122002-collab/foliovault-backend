package com.example.ui.experience.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * FolioVault is intentionally light-only. The app must not inherit Android's
 * system dark-mode setting or expose a dark appearance variant.
 */
private val FolioExperienceLightScheme = lightColorScheme(
    primary = Color(0xFF235FAE),
    onPrimary = Color(0xFFFFFDF9),
    primaryContainer = Color(0xFFDDEAF3),
    onPrimaryContainer = Color(0xFF1C4F95),
    secondary = Color(0xFF1C4F95),
    onSecondary = Color(0xFFFFFDF9),
    secondaryContainer = Color(0xFFD5EAEC),
    onSecondaryContainer = Color(0xFF203448),
    tertiary = Color(0xFFE1DDF0),
    onTertiary = Color(0xFF203448),
    tertiaryContainer = Color(0xFFE3ECE5),
    onTertiaryContainer = Color(0xFF203448),
    background = Color(0xFFF5F2EC),
    onBackground = Color(0xFF203448),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF203448),
    surfaceVariant = Color(0xFFEDF2F4),
    onSurfaceVariant = Color(0xFF384B5C),
    outline = Color(0xFFD9E0E2),
    outlineVariant = Color(0xFFD9E0E2),
    error = Color(0xFFA23843),
    onError = Color(0xFFFFFDF9),
    errorContainer = Color(0x1AA23843),
    onErrorContainer = Color(0xFFA23843),
    scrim = Color(0xA6172B3D),
)


private data class FolioPagePalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primaryContainer: Color,
)

/**
 * Each destination has a distinct light palette derived from its own page role.
 * The shared ink and neutral surface grammar preserves legibility; the page palette
 * changes the environmental tint and functional accent without changing authorization.
 */
private fun folioPagePalette(theme: FolioExperiencePageTheme): FolioPagePalette = when (theme) {
    FolioExperiencePageTheme.CONNECTION -> FolioPagePalette(Color(0xFF2B6680), Color(0xFF456F83), Color(0xFF8FB8C8), Color(0xFFF1F6F7), Color(0xFFFCFEFF), Color(0xFFE6EFF1), Color(0xFFD8E9EE))
    FolioExperiencePageTheme.WELCOME -> FolioPagePalette(Color(0xFF426C78), Color(0xFF80677D), Color(0xFFA99DC1), Color(0xFFF6F2F0), Color(0xFFFFFCFA), Color(0xFFF0E9EE), Color(0xFFE5E9ED))
    FolioExperiencePageTheme.OWNER_ACCESS -> FolioPagePalette(Color(0xFF80546B), Color(0xFF765F82), Color(0xFFB59EB7), Color(0xFFF7F1F3), Color(0xFFFFFCFD), Color(0xFFF0E7ED), Color(0xFFEEDDE6))
    FolioExperiencePageTheme.OWNER_AUTHORIZATION_REVEAL -> FolioPagePalette(Color(0xFF79572F), Color(0xFF775F3C), Color(0xFFD1B98E), Color(0xFFF8F4EC), Color(0xFFFFFDF8), Color(0xFFF0EADD), Color(0xFFEFE5D1))
    FolioExperiencePageTheme.OWNER_OVERVIEW -> FolioPagePalette(Color(0xFF315E49), Color(0xFF52775E), Color(0xFF91AA83), Color(0xFFF1F5EF), Color(0xFFFCFEFA), Color(0xFFE5EEE4), Color(0xFFDCE9DC))
    FolioExperiencePageTheme.OWNER_DOCUMENTS -> FolioPagePalette(Color(0xFF3F674F), Color(0xFF667D55), Color(0xFFA5B98E), Color(0xFFF2F5EF), Color(0xFFFCFDF9), Color(0xFFE7EDE2), Color(0xFFDDE9D9))
    FolioExperiencePageTheme.OWNER_DOCUMENT_DETAIL -> FolioPagePalette(Color(0xFF456B50), Color(0xFF62754F), Color(0xFFA9BC92), Color(0xFFF1F5EF), Color(0xFFFCFDF9), Color(0xFFE6EEE3), Color(0xFFDDE9DB))
    FolioExperiencePageTheme.OWNER_UPLOAD -> FolioPagePalette(Color(0xFF28647A), Color(0xFF3E7580), Color(0xFF91BAC6), Color(0xFFF0F5F6), Color(0xFFFCFEFF), Color(0xFFE3EEF1), Color(0xFFD7E9EE))
    FolioExperiencePageTheme.OWNER_DEVICES -> FolioPagePalette(Color(0xFF365F83), Color(0xFF527895), Color(0xFF91B2C8), Color(0xFFF1F5F8), Color(0xFFFCFDFF), Color(0xFFE5EDF3), Color(0xFFDCE8F0))
    FolioExperiencePageTheme.OWNER_SECURITY -> FolioPagePalette(Color(0xFF465C7D), Color(0xFF5E718E), Color(0xFF9EACC2), Color(0xFFF2F4F8), Color(0xFFFCFDFF), Color(0xFFE8EBF2), Color(0xFFDFE5F0))
    FolioExperiencePageTheme.OWNER_PROFILE -> FolioPagePalette(Color(0xFF80556D), Color(0xFF896D8D), Color(0xFFC1A6BA), Color(0xFFF7F1F4), Color(0xFFFFFCFD), Color(0xFFF1E8EF), Color(0xFFEEDDE8))
    FolioExperiencePageTheme.OWNER_ACTIVITY -> FolioPagePalette(Color(0xFF80613B), Color(0xFF876D52), Color(0xFFC5AC80), Color(0xFFF7F4ED), Color(0xFFFFFDF9), Color(0xFFF0EBDD), Color(0xFFEFE4CC))
    FolioExperiencePageTheme.OWNER_MESSAGES -> FolioPagePalette(Color(0xFF665A88), Color(0xFF786B91), Color(0xFFB2A8CB), Color(0xFFF4F2F8), Color(0xFFFDFCFF), Color(0xFFEBE8F3), Color(0xFFE4E0F0))
    FolioExperiencePageTheme.RECIPIENT_ACCESS -> FolioPagePalette(Color(0xFF79566D), Color(0xFF806B86), Color(0xFFB8A5C1), Color(0xFFF6F1F5), Color(0xFFFFFCFE), Color(0xFFEFE8F0), Color(0xFFE9DDEB))
    FolioExperiencePageTheme.RECIPIENT_AUTHORIZATION_REVEAL -> FolioPagePalette(Color(0xFF80614A), Color(0xFF826B57), Color(0xFFCBB49F), Color(0xFFF7F2EE), Color(0xFFFFFCF9), Color(0xFFEEE7E0), Color(0xFFEDE2D8))
    FolioExperiencePageTheme.RECIPIENT_PREPARATION -> FolioPagePalette(Color(0xFF2F647C), Color(0xFF456F83), Color(0xFF98B9C8), Color(0xFFF0F5F7), Color(0xFFFCFEFF), Color(0xFFE4EDF2), Color(0xFFDCEAF0))
    FolioExperiencePageTheme.RECIPIENT_HOME -> FolioPagePalette(Color(0xFF356B55), Color(0xFF557B65), Color(0xFF9AB69C), Color(0xFFF0F5F0), Color(0xFFFCFEFB), Color(0xFFE4EEE6), Color(0xFFD9EADD))
    FolioExperiencePageTheme.RECIPIENT_LIBRARY -> FolioPagePalette(Color(0xFF4B7058), Color(0xFF627653), Color(0xFFA9BD98), Color(0xFFF2F5EF), Color(0xFFFCFDF9), Color(0xFFE7EEE3), Color(0xFFDFEBDC))
    FolioExperiencePageTheme.RECIPIENT_DOCUMENT -> FolioPagePalette(Color(0xFF3D6982), Color(0xFF557B91), Color(0xFF9ABACB), Color(0xFFF0F5F7), Color(0xFFFCFEFF), Color(0xFFE4EDF2), Color(0xFFDCEAF0))
    FolioExperiencePageTheme.RECIPIENT_DEVICES -> FolioPagePalette(Color(0xFF496985), Color(0xFF58738B), Color(0xFFA4BDCE), Color(0xFFF2F5F7), Color(0xFFFCFEFF), Color(0xFFE7EEF2), Color(0xFFDFEAF0))
    FolioExperiencePageTheme.RECIPIENT_ACTIVITY -> FolioPagePalette(Color(0xFF846342), Color(0xFF806A51), Color(0xFFC8B18A), Color(0xFFF7F4EE), Color(0xFFFFFDF9), Color(0xFFF0EBDD), Color(0xFFEFE5D1))
    FolioExperiencePageTheme.RECIPIENT_MESSAGES -> FolioPagePalette(Color(0xFF665F8A), Color(0xFF7A7197), Color(0xFFB8AFD0), Color(0xFFF4F2F8), Color(0xFFFDFCFF), Color(0xFFEBE9F3), Color(0xFFE4E1F0))
    FolioExperiencePageTheme.READER -> FolioPagePalette(Color(0xFF425D6B), Color(0xFF5A6D76), Color(0xFF9BAAB0), Color(0xFFE8ECEB), Color(0xFFF4F6F5), Color(0xFFE0E6E5), Color(0xFFDCE3E2))
}

private fun folioPageColorScheme(theme: FolioExperiencePageTheme) =
    folioPagePalette(theme).let { page ->
        FolioExperienceLightScheme.copy(
            primary = page.primary,
            primaryContainer = page.primaryContainer,
            secondary = page.secondary,
            secondaryContainer = page.surfaceVariant,
            tertiary = page.tertiary,
            tertiaryContainer = page.surfaceVariant,
            background = page.background,
            surface = page.surface,
            surfaceVariant = page.surfaceVariant,
            outline = page.primary.copy(alpha = 0.28f),
            outlineVariant = page.primary.copy(alpha = 0.16f),
        )
    }


private val FolioExperienceTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.45).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.3).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 21.sp,
        lineHeight = 29.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val FolioExperienceShapes = Shapes(
    extraSmall = RoundedCornerShape(FolioExperienceCorners.Control),
    small = RoundedCornerShape(FolioExperienceCorners.SmallPanel),
    medium = RoundedCornerShape(FolioExperienceCorners.ContentPanel),
    large = RoundedCornerShape(FolioExperienceCorners.SignatureGlass),
    extraLarge = RoundedCornerShape(FolioExperienceCorners.HeroPanel),
)

@Composable
fun FolioVaultExperienceTheme(
    pageTheme: FolioExperiencePageTheme = FolioExperiencePageTheme.WELCOME,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = folioPageColorScheme(pageTheme),
        typography = FolioExperienceTypography,
        shapes = FolioExperienceShapes,
    ) {
        CompositionLocalProvider(
            LocalFolioExperiencePageTheme provides pageTheme,
            content = content,
        )
    }
}
