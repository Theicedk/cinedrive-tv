package com.cinedrive.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * Natural earthy dark-forest & mushroom-inspired palette for CineDrive.
 * Swatches:
 *  - #121B15 / #131E18 : Deep Forest background
 *  - #1B2B21           : Dark Pine surface
 *  - #456247           : Muted Moss borders & botanical accents
 *  - #D4653B           : Warm Terracotta-Amber primary highlight
 *  - #E2EAE4           : Soft Off-White typography
 */
object CineColors {
    val BgForest = Color(0xFF121B15)
    val BgDeepForest = Color(0xFF131E18)
    val BgObsidian = BgForest

    val SurfaceDark = Color(0xFF1B2B21)
    val SurfaceCard = Color(0xFF1F3126)
    val SurfaceElevated = Color(0xFF273E30)

    val MutedMoss = Color(0xFF456247)
    val BorderSubtle = Color(0xFF344C38)

    val Terracotta = Color(0xFFD4653B)
    val TerracottaBright = Color(0xFFE67A50)
    val TerracottaSoft = Color(0x33D4653B)
    // Backwards-compatible alias used across screens
    val PlexGold = Terracotta
    val PlexGoldSoft = TerracottaSoft

    val TextPrimary = Color(0xFFE2EAE4)
    val TextSecondary = Color(0xFFA3B8AA)
    val TextMuted = Color(0xFF6F8878)

    val SuccessGreen = Color(0xFF5CB874)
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
    surfaceVariant = CineColors.SurfaceCard,
    onBackground = CineColors.TextPrimary,
    onSurface = CineColors.TextPrimary,
    outline = CineColors.MutedMoss,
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
