package com.cinedrive.tv.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.R
import com.cinedrive.tv.ui.theme.CineColors

/**
 * Asset #1 (1.logo_principal.svg) — Official CineDrive terracotta mushroom + play logo.
 */
@Composable
fun MushroomCinemaLogo(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.cd_logo_principal),
        contentDescription = "CineDrive Logo",
        modifier = modifier.size(size)
    )
}

/**
 * Asset #20 (20.avatar_usuario_defecto.svg) — Circular mushroom user avatar fallback.
 */
@Composable
fun DefaultUserAvatar(
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.cd_avatar_default),
        contentDescription = "Perfil de usuario",
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    )
}

/**
 * Asset #4 (4.reproducir_anillo_esporas.svg) — Play triangle surrounded by dashed spore ring.
 * Inherits tint color (currentColor semantics).
 */
@Composable
fun SporePlayIcon(
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val scale = this.size.minDimension / 24f
        val dashLen = 3.2f * scale
        drawCircle(
            color = tint,
            radius = 9.5f * scale,
            center = Offset(12f * scale, 12f * scale),
            style = Stroke(
                width = 1.75f * scale,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLen, dashLen), 0f)
            )
        )
        val play = Path().apply {
            moveTo(10f * scale, 8.5f * scale)
            lineTo(16.5f * scale, 12f * scale)
            lineTo(10f * scale, 15.5f * scale)
            close()
        }
        drawPath(play, color = tint)
    }
}

/**
 * Asset #12 (12.retroceder_10s.svg) — Rewind 10s arc + "10" inheriting tint color.
 */
@Composable
fun Rewind10Icon(
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.cd_ic_rewind_arc),
            contentDescription = "-10s",
            tint = tint,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = "10",
            color = tint,
            fontSize = (size.value * 0.30f).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = (size.value * 0.08f).dp)
        )
    }
}

/**
 * Asset #13 (13.adelantar_10s.svg) — Forward 10s arc + "10" inheriting tint color.
 */
@Composable
fun Forward10Icon(
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.cd_ic_forward_arc),
            contentDescription = "+10s",
            tint = tint,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = "10",
            color = tint,
            fontSize = (size.value * 0.30f).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = (size.value * 0.08f).dp)
        )
    }
}

/**
 * Asset #8 (8.ilustracion_editorial.svg) — Botanical mushroom cluster illustration for empty states & welcome.
 */
@Composable
fun EditorialFungiIllustration(
    width: Dp = 200.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.cd_editorial_fungi),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .width(width)
            .height(width * (150f / 220f))
    )
}

/**
 * Asset #9 (9.separador_de_secciones.svg) — Horizontal section divider with mycelium central node.
 */
@Composable
fun SectionMyceliumDivider(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.cd_section_divider),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    )
}

/**
 * Asset #10 (10.loader_animado_anillo_esporas.svg) — Animated spore ring (2.4s rotation) + pulsing mushroom (1.8s).
 */
@Composable
fun SporeRingLoader(
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sporeLoader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sporeRotation"
    )
    val mushroomAlpha by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mushroomPulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 64f
        val center = Offset(32f * s, 32f * s)

        // Rotating ring of 8 exact spores
        rotate(degrees = angle, pivot = center) {
            drawCircle(Color(0xFFD4653B), radius = 3.5f * s, center = Offset(32f * s, 8f * s))
            drawCircle(Color(0xFF6C8B6E).copy(alpha = 0.85f), radius = 2.5f * s, center = Offset(49f * s, 15f * s))
            drawCircle(Color(0xFFE8D8C3).copy(alpha = 0.70f), radius = 2.0f * s, center = Offset(56f * s, 32f * s))
            drawCircle(Color(0xFF456247).copy(alpha = 0.90f), radius = 3.0f * s, center = Offset(49f * s, 49f * s))
            drawCircle(Color(0xFFD4653B).copy(alpha = 0.60f), radius = 2.2f * s, center = Offset(32f * s, 56f * s))
            drawCircle(Color(0xFF6C8B6E).copy(alpha = 0.75f), radius = 2.8f * s, center = Offset(15f * s, 49f * s))
            drawCircle(Color(0xFFE8D8C3).copy(alpha = 0.50f), radius = 2.0f * s, center = Offset(8f * s, 32f * s))
            drawCircle(Color(0xFF456247).copy(alpha = 0.80f), radius = 3.0f * s, center = Offset(15f * s, 15f * s))
        }

        // Pulsing center mushroom
        val cap = Path().apply {
            moveTo(23f * s, 35f * s)
            cubicTo(23f * s, 28f * s, 27f * s, 24f * s, 32f * s, 24f * s)
            cubicTo(37f * s, 24f * s, 41f * s, 28f * s, 41f * s, 35f * s)
            cubicTo(41f * s, 36.2f * s, 40f * s, 37f * s, 38.8f * s, 37f * s)
            lineTo(25.2f * s, 37f * s)
            cubicTo(24f * s, 37f * s, 23f * s, 36.2f * s, 23f * s, 35f * s)
            close()
        }
        drawPath(cap, color = Color(0xFFD4653B).copy(alpha = mushroomAlpha))

        val stem = Path().apply {
            moveTo(29f * s, 37f * s)
            lineTo(29f * s, 43f * s)
            cubicTo(29f * s, 44.1f * s, 29.9f * s, 45f * s, 31f * s, 45f * s)
            lineTo(33f * s, 45f * s)
            cubicTo(34.1f * s, 45f * s, 35f * s, 44.1f * s, 35f * s, 43f * s)
            lineTo(35f * s, 37f * s)
            close()
        }
        drawPath(stem, color = Color(0xFFE8D8C3).copy(alpha = mushroomAlpha))
    }
}

/**
 * Asset #17 (17.insignia_calidad_4k_mkv.svg) — 4K • MKV badge pill with terracotta dot.
 */
@Composable
fun Quality4kMkvBadge(
    label: String = "4K • MKV",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1B2B21))
            .border(1.5.dp, Color(0xFF456247), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(Color(0xFFD4653B))
        )
        Text(
            text = label,
            color = Color(0xFFE2EAE4),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

/**
 * Asset #18 (18.badge_drive_sync.svg) — Drive Activo pill with minimalist Drive triangle + terracotta dot.
 */
@Composable
fun DriveStatusBadge(
    isConnected: Boolean,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val text = label ?: if (isConnected) "Drive Activo" else "Drive Sin Conectar"
    val strokeColor = if (isConnected) Color(0xFF2D4234) else Color(0xFFD4653B).copy(alpha = 0.6f)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFF18261D))
            .border(1.5.dp, strokeColor, RoundedCornerShape(13.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val s = size.minDimension / 14f
            val tri = Path().apply {
                moveTo(7f * s, 2f * s)
                lineTo(12.2f * s, 11f * s)
                lineTo(1.8f * s, 11f * s)
                close()
            }
            drawPath(
                tri,
                color = if (isConnected) Color(0xFF6C8B6E) else Color(0xFFD4653B),
                style = Stroke(width = 1.6f * s, join = StrokeJoin.Round)
            )
            drawCircle(
                color = if (isConnected) Color(0xFFD4653B) else Color(0xFFE8D8C3),
                radius = 1.6f * s,
                center = Offset(7f * s, 9f * s)
            )
        }
        Text(
            text = text,
            color = Color(0xFFE2EAE4),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Assets #6 & #7 (6.fondo_repetible.svg + 7.decoracion_esquina_botanica.svg)
 * Non-interactive fixed botanical background layer (seamless 140x140 pattern + corner ferns/mushrooms).
 */
@Composable
fun BotanicalBackgroundOverlay(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        // Asset #6: Exact seamless 140x140 fungi/fern/spore repeating tile
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tileSize = 140.dp.toPx()
            val scale = tileSize / 140f
            val cols = (size.width / tileSize).toInt() + 2
            val rows = (size.height / tileSize).toInt() + 2

            val sageStroke14 = Color(0xFF6C8B6E).copy(alpha = 0.14f)
            val sageStroke12 = Color(0xFF6C8B6E).copy(alpha = 0.12f)
            val sageDot16 = Color(0xFF6C8B6E).copy(alpha = 0.16f)
            val sageDot15 = Color(0xFF6C8B6E).copy(alpha = 0.15f)
            val terraDot18 = Color(0xFFD4653B).copy(alpha = 0.18f)
            val lineStroke = Stroke(width = 1.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val thinStroke = Stroke(width = 1.0f * scale)

            val mushroomCap = Path().apply {
                moveTo(22f * scale, 34f * scale)
                cubicTo(22f * scale, 25f * scale, 28f * scale, 20f * scale, 35f * scale, 20f * scale)
                cubicTo(42f * scale, 20f * scale, 48f * scale, 25f * scale, 48f * scale, 34f * scale)
                cubicTo(48f * scale, 35.5f * scale, 46.8f * scale, 36.5f * scale, 45.2f * scale, 36.5f * scale)
                lineTo(24.8f * scale, 36.5f * scale)
                cubicTo(23.2f * scale, 36.5f * scale, 22f * scale, 35.5f * scale, 22f * scale, 34f * scale)
                close()
            }
            val mushroomStem = Path().apply {
                moveTo(31f * scale, 36.5f * scale)
                lineTo(31f * scale, 45f * scale)
                cubicTo(31f * scale, 46.5f * scale, 32.5f * scale, 47.5f * scale, 35f * scale, 47.5f * scale)
                cubicTo(37.5f * scale, 47.5f * scale, 39f * scale, 46.5f * scale, 39f * scale, 45f * scale)
                lineTo(39f * scale, 36.5f * scale)
            }
            val fernPath = Path().apply {
                moveTo(98f * scale, 92f * scale)
                cubicTo(102f * scale, 82f * scale, 112f * scale, 75f * scale, 122f * scale, 74f * scale)
                moveTo(104f * scale, 83f * scale)
                cubicTo(101f * scale, 79f * scale, 101f * scale, 74f * scale, 103f * scale, 71f * scale)
                moveTo(111f * scale, 78f * scale)
                cubicTo(109f * scale, 74f * scale, 110f * scale, 70f * scale, 112f * scale, 68f * scale)
                moveTo(107f * scale, 84f * scale)
                cubicTo(112f * scale, 85f * scale, 116f * scale, 84f * scale, 119f * scale, 82f * scale)
            }

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    translate(left = c * tileSize, top = r * tileSize) {
                        drawPath(mushroomCap, color = sageStroke14, style = lineStroke)
                        drawPath(mushroomStem, color = sageStroke14, style = lineStroke)
                        drawCircle(sageStroke14, radius = 1.2f * scale, center = Offset(31f * scale, 28f * scale))
                        drawCircle(sageStroke14, radius = 1.5f * scale, center = Offset(39f * scale, 26f * scale))
                        drawPath(fernPath, color = sageStroke12, style = lineStroke)
                        drawCircle(sageDot16, radius = 1.5f * scale, center = Offset(88f * scale, 28f * scale))
                        drawCircle(terraDot18, radius = 1.0f * scale, center = Offset(118f * scale, 40f * scale))
                        drawCircle(sageDot15, radius = 1.2f * scale, center = Offset(28f * scale, 108f * scale))
                        drawCircle(sageStroke12, radius = 2.0f * scale, center = Offset(52f * scale, 122f * scale), style = thinStroke)
                    }
                }
            }
        }

        // Asset #7: Bottom-left botanical corner decoration
        Image(
            painter = painterResource(R.drawable.cd_corner_botanical),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(185.dp)
        )

        // Asset #7 mirrored (scaleX = -1f): Bottom-right opposite corner decoration
        Image(
            painter = painterResource(R.drawable.cd_corner_botanical),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(185.dp)
                .graphicsLayer { scaleX = -1f }
        )
    }
}
