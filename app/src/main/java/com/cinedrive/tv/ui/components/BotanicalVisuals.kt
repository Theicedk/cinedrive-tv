package com.cinedrive.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.ui.theme.CineColors

/**
 * Stylized CineDrive brand emblem: film/play emblem subtly fused with a minimalist mushroom cap.
 */
@Composable
fun MushroomCinemaLogo(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Dark pine rounded badge base
        drawRoundRect(
            color = CineColors.SurfaceElevated,
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
        )
        drawRoundRect(
            color = CineColors.MutedMoss,
            cornerRadius = CornerRadius(w * 0.28f, h * 0.28f),
            style = Stroke(width = w * 0.05f)
        )

        // Mushroom cap silhouette in warm terracotta
        val capPath = Path().apply {
            moveTo(w * 0.18f, h * 0.56f)
            cubicTo(w * 0.18f, h * 0.20f, w * 0.82f, h * 0.20f, w * 0.82f, h * 0.56f)
            quadraticTo(w * 0.50f, h * 0.62f, w * 0.18f, h * 0.56f)
            close()
        }
        drawPath(capPath, color = CineColors.Terracotta)

        // Minimalist stem fused below cap
        drawRoundRect(
            color = CineColors.TextPrimary.copy(alpha = 0.9f),
            topLeft = Offset(w * 0.41f, h * 0.57f),
            size = Size(w * 0.18f, h * 0.26f),
            cornerRadius = CornerRadius(w * 0.08f, h * 0.08f)
        )

        // Subtle play triangle carved inside the terracotta mushroom cap
        val playPath = Path().apply {
            moveTo(w * 0.43f, h * 0.34f)
            lineTo(w * 0.62f, h * 0.44f)
            lineTo(w * 0.43f, h * 0.53f)
            close()
        }
        drawPath(playPath, color = CineColors.BgForest)
    }
}

/**
 * Tiny grounded botanical mushroom badge used on folder/play accents.
 */
@Composable
fun MiniMushroomIcon(
    size: Dp = 14.dp,
    capColor: Color = CineColors.Terracotta,
    stemColor: Color = CineColors.TextPrimary,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cap = Path().apply {
            moveTo(w * 0.12f, h * 0.56f)
            cubicTo(w * 0.12f, h * 0.12f, w * 0.88f, h * 0.12f, w * 0.88f, h * 0.56f)
            close()
        }
        drawPath(cap, color = capColor)
        drawRoundRect(
            color = stemColor,
            topLeft = Offset(w * 0.38f, h * 0.56f),
            size = Size(w * 0.24f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.1f, h * 0.1f)
        )
    }
}

/**
 * Google Drive connection status pill ("▲ Conectado a Google Drive").
 */
@Composable
fun DriveStatusBadge(
    isConnected: Boolean,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val accent = if (isConnected) CineColors.SuccessGreen else CineColors.Terracotta
    val text = label ?: if (isConnected) "▲ Conectado a Google Drive" else "▲ Drive sin conectar"

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(CineColors.SurfaceDark)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = text,
            color = if (isConnected) CineColors.TextPrimary else CineColors.TerracottaBright,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Subtle, non-intrusive minimalist botanical line art (ferns, leaves, mushrooms)
 * drawn over the deep forest background (#121B15) with low opacity.
 */
@Composable
fun BotanicalBackgroundOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = CineColors.MutedMoss.copy(alpha = 0.14f)
        val accentLine = CineColors.Terracotta.copy(alpha = 0.08f)
        val stroke = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Top-right delicate fern stem + fronds
        val stemTopRight = Path().apply {
            moveTo(w * 0.96f, h * 0.02f)
            quadraticTo(w * 0.87f, h * 0.16f, w * 0.78f, h * 0.24f)
        }
        drawPath(stemTopRight, color = lineColor, style = stroke)

        for (i in 1..5) {
            val t = i / 6f
            val bx = w * (0.96f - 0.18f * t)
            val by = h * (0.02f + 0.22f * t)
            drawLine(lineColor, Offset(bx, by), Offset(bx - 26f * (1f - t * 0.3f), by - 14f), strokeWidth = 1.8f, cap = StrokeCap.Round)
            drawLine(lineColor, Offset(bx, by), Offset(bx + 12f, by + 24f * (1f - t * 0.3f)), strokeWidth = 1.8f, cap = StrokeCap.Round)
        }

        // Bottom-right minimalist twin mushrooms silhouette
        val m1BaseX = w * 0.91f
        val m1BaseY = h * 0.96f
        val m1Cap = Path().apply {
            moveTo(m1BaseX - 38f, m1BaseY - 46f)
            cubicTo(m1BaseX - 36f, m1BaseY - 94f, m1BaseX + 36f, m1BaseY - 94f, m1BaseX + 38f, m1BaseY - 46f)
            close()
        }
        drawPath(m1Cap, color = accentLine, style = stroke)
        drawLine(lineColor, Offset(m1BaseX - 10f, m1BaseY - 46f), Offset(m1BaseX - 12f, m1BaseY), strokeWidth = 2f, cap = StrokeCap.Round)
        drawLine(lineColor, Offset(m1BaseX + 10f, m1BaseY - 46f), Offset(m1BaseX + 12f, m1BaseY), strokeWidth = 2f, cap = StrokeCap.Round)

        val m2BaseX = w * 0.85f
        val m2BaseY = h * 0.97f
        val m2Cap = Path().apply {
            moveTo(m2BaseX - 22f, m2BaseY - 28f)
            cubicTo(m2BaseX - 20f, m2BaseY - 56f, m2BaseX + 20f, m2BaseY - 56f, m2BaseX + 22f, m2BaseY - 28f)
            close()
        }
        drawPath(m2Cap, color = lineColor, style = stroke)
        drawLine(lineColor, Offset(m2BaseX - 6f, m2BaseY - 28f), Offset(m2BaseX - 7f, m2BaseY), strokeWidth = 1.8f, cap = StrokeCap.Round)
        drawLine(lineColor, Offset(m2BaseX + 6f, m2BaseY - 28f), Offset(m2BaseX + 7f, m2BaseY), strokeWidth = 1.8f, cap = StrokeCap.Round)

        // Subtle organic leaf arc at bottom-left
        val leafPath = Path().apply {
            moveTo(w * 0.04f, h * 0.96f)
            quadraticTo(w * 0.08f, h * 0.80f, w * 0.17f, h * 0.78f)
            quadraticTo(w * 0.13f, h * 0.92f, w * 0.04f, h * 0.96f)
            close()
        }
        drawPath(leafPath, color = lineColor, style = stroke)
    }
}
