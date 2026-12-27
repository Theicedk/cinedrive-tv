package com.cinedrive.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * Exact design tokens from assets/gu_a_de_dise_o_e_integraci_n_de_assets_svg.md:
 *  --bg-base:          #121B15
 *  --bg-surface:       #18241D
 *  --bg-elevated:      #1B2B21
 *  --border-subtle:    #2D4234
 *  --accent-moss:      #456247
 *  --accent-sage:      #6C8B6E
 *  --accent-terracotta:#D4653B
 *  --text-primary:     #E2EAE4
 *  --text-warm:        #E8D8C3
 */
object CineColors {
    val BgForest = Color(0xFF121B15)
    val BgDeepForest = Color(0xFF131E18)
    val BgObsidian = BgForest

    val SurfaceDark = Color(0xFF18241D)
    val SurfaceCard = Color(0xFF18241D)
    val SurfaceElevated = Color(0xFF1B2B21)

    val BorderSubtle = Color(0xFF2D4234)
    val MutedMoss = Color(0xFF456247)
    val AccentSage = Color(0xFF6C8B6E)

    val Terracotta = Color(0xFFD4653B)
    val TerracottaBright = Color(0xFFE67A50)
    val TerracottaSoft = Color(0x33D4653B)
    val PlexGold = Terracotta
    val PlexGoldSoft = TerracottaSoft

    val TextPrimary = Color(0xFFE2EAE4)
    val TextWarm = Color(0xFFE8D8C3)
    val TextSecondary = Color(0xFFA3B8AA)
    val TextMuted = Color(0xFF6C8B6E)

    val SuccessGreen = Color(0xFF6C8B6E)
    val ErrorRed = Color(0xFFE05A5A)
    val BadgeHdr = Color(0xFF456247)
}

private val CineDarkColorScheme = darkColorScheme(
    primary = CineColors.Terracotta,
    onPrimary = Color(0xFF121B15),
    secondary = CineColors.MutedMoss,
    onSecondary = CineColors.TextPrimary,
    background = CineColors.BgForest,
    surface = CineColors.SurfaceDark,
    surfaceVariant = CineColors.SurfaceElevated,
    onBackground = CineColors.TextPrimary,
    onSurface = CineColors.TextPrimary,
    outline = CineColors.BorderSubtle,
    error = CineColors.ErrorRed
)

private val CineTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.SansSerif),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.SansSerif),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.SansSerif),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.SansSerif),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.SansSerif)
    )
}

@Composable
fun CineDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CineDarkColorScheme,
        typography = CineTypography,
        content = content
    )
}
