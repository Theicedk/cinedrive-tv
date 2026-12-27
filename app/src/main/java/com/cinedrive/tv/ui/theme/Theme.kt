package com.cinedrive.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CineColors {
    val BgObsidian = Color(0xFF0B0D12)
    val SurfaceDark = Color(0xFF141824)
    val SurfaceCard = Color(0xFF191F2E)
    val SurfaceElevated = Color(0xFF232B40)
    val BorderSubtle = Color(0xFF2A334A)
    val PlexGold = Color(0xFFE5A00D)
    val PlexGoldSoft = Color(0x33E5A00D)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val SuccessGreen = Color(0xFF22C55E)
    val ErrorRed = Color(0xFFEF4444)
    val BadgeHdr = Color(0xFF7C3AED)
}

private val CineDarkColorScheme = darkColorScheme(
    primary = CineColors.PlexGold,
    onPrimary = CineColors.BgObsidian,
    secondary = Color(0xFF38BDF8),
    background = CineColors.BgObsidian,
    surface = CineColors.SurfaceDark,
    onBackground = CineColors.TextPrimary,
    onSurface = CineColors.TextPrimary,
    error = CineColors.ErrorRed
)

@Composable
fun CineDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CineDarkColorScheme,
        content = content
    )
}
