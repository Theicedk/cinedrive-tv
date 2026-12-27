package com.cinedrive.tv.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cinedrive.tv.R
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.player.formatDurationMs
import com.cinedrive.tv.ui.theme.CineColors
import java.util.Locale

@Composable
fun TvActionButton(
    text: String,
    icon: ImageVector? = null,
    primary: Boolean = false,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.05f else 1.0f, label = "btnScale")

    val bg = when {
        focused && primary -> CineColors.TerracottaBright
        focused -> CineColors.Terracotta
        primary -> CineColors.Terracotta
        selected -> CineColors.SurfaceElevated
        else -> CineColors.SurfaceDark.copy(alpha = 0.92f)
    }
    val fg = when {
        focused || primary -> CineColors.BgForest
        else -> CineColors.TextPrimary
    }

    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                width = if (focused) 2.5.dp else 1.dp,
                color = if (focused) CineColors.TextPrimary else if (selected) CineColors.Terracotta else CineColors.MutedMoss.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            color = fg,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun QualityBadgePill(text: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when {
        text.contains("4K") -> CineColors.Terracotta to CineColors.BgForest
        text.contains("Dolby") || text.contains("HDR") -> CineColors.MutedMoss to CineColors.TextPrimary
        text.contains("REMUX") -> CineColors.SurfaceElevated to CineColors.TerracottaBright
        else -> CineColors.SurfaceDark.copy(alpha = 0.9f) to CineColors.TextPrimary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(0.75.dp, CineColors.MutedMoss.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun PosterMediaCard(
    title: String,
    subtitle: String,
    posterUrl: String,
    is4K: Boolean,
    hdrLabel: String = "",
    rating: Double = 0.0,
    progressFraction: Float = 0f,
    watched: Boolean = false,
    width: Dp = 156.dp,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.07f else 1.0f, label = "posterScale")

    Column(
        modifier = modifier
            .width(width)
            .scale(scale)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .focusable()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(CineColors.SurfaceCard)
                .border(
                    width = if (focused) 3.dp else 1.dp,
                    color = if (focused) CineColors.PlexGold else CineColors.BorderSubtle,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            if (posterUrl.isNotBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = title,
                    placeholder = painterResource(R.drawable.cd_placeholder_poster),
                    error = painterResource(R.drawable.cd_placeholder_poster),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Asset #19 (19.placeholder_caratula.svg) fallback poster
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(R.drawable.cd_placeholder_poster),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = title,
                        color = CineColors.TextPrimary.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    )
                }
            }

            // Top-left 4K / HDR badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (is4K) {
                    QualityBadgePill("4K")
                }
                if (hdrLabel.isNotBlank()) {
                    QualityBadgePill(if (hdrLabel.contains("Dolby")) "DV" else "HDR")
                }
            }

            // Top-right watched or rating badge
            if (watched) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Visto",
                    tint = CineColors.SuccessGreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f))
                )
            } else if (rating > 0.1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = CineColors.PlexGold, modifier = Modifier.size(12.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", rating),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom progress bar
            if (progressFraction > 0.02f && !watched) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.BottomCenter),
                    color = CineColors.PlexGold,
                    trackColor = Color.Black.copy(alpha = 0.65f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = title,
            color = if (focused) CineColors.PlexGold else CineColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = CineColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    item: MediaItemEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.05f else 1.0f, label = "cwScale")

    Column(
        modifier = modifier
            .width(260.dp)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(CineColors.SurfaceCard)
                .border(
                    width = if (focused) 3.dp else 1.dp,
                    color = if (focused) CineColors.PlexGold else CineColors.BorderSubtle,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            val imageUrl = item.bestBackdropUrl
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
            )

            // Center Play button with Asset #4 (4.reproducir_anillo_esporas.svg)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(if (focused) CineColors.Terracotta else CineColors.BgForest.copy(alpha = 0.80f))
                    .border(
                        width = 1.5.dp,
                        color = if (focused) CineColors.TextPrimary else CineColors.Terracotta.copy(alpha = 0.7f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                SporePlayIcon(
                    tint = if (focused) CineColors.BgForest else CineColors.TextPrimary,
                    size = 30.dp
                )
            }

            if (item.is4K) {
                QualityBadgePill(
                    text = "4K",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
            }

            Text(
                text = formatDurationMs(item.playbackPositionMs),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )

            LinearProgressIndicator(
                progress = { item.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.BottomCenter),
                color = CineColors.PlexGold,
                trackColor = Color.White.copy(alpha = 0.25f)
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = if (item.isEpisode) item.seriesTitle else item.title,
            color = if (focused) CineColors.PlexGold else CineColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                if (item.isEpisode) {
                    append("T${item.seasonNumber}E${item.episodeNumber} · ${item.episodeTitle}")
                } else {
                    val remaining = (item.durationMs - item.playbackPositionMs).coerceAtLeast(0L)
                    if (remaining > 60_000L) {
                        append("${formatDurationMs(remaining)} restantes")
                    } else if (item.year != null) {
                        append(item.year.toString())
                    }
                }
                if (isNotEmpty()) append(" · ")
                append("Google Drive")
            },
            color = CineColors.TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HeroBanner(
    item: MediaItemEntity,
    onPlay: () -> Unit,
    onDetails: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(330.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CineColors.SurfaceDark)
            .border(1.dp, CineColors.BorderSubtle, RoundedCornerShape(18.dp))
    ) {
        val backdrop = item.bestBackdropUrl
        if (backdrop.isNotBlank()) {
            AsyncImage(
                model = backdrop,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Cinema left + bottom gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to CineColors.BgObsidian.copy(alpha = 0.96f),
                        0.48f to CineColors.BgObsidian.copy(alpha = 0.78f),
                        1.0f to Color.Transparent
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.75f to CineColors.BgObsidian.copy(alpha = 0.85f),
                        1.0f to CineColors.BgObsidian
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.65f)
                .padding(28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val ext = item.fileName.substringAfterLast('.', "").uppercase()
                if (item.is4K) {
                    Quality4kMkvBadge(if (ext.isNotBlank()) "4K • $ext" else "4K • UHD")
                }
                item.technicalBadges.filterNot { it.contains("4K") }.take(3).forEach { badge ->
                    QualityBadgePill(badge)
                }
                if (item.rating > 0.1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = CineColors.PlexGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (item.isEpisode) item.seriesTitle else item.title,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 36.sp
            )

            val metaLine = buildList {
                item.year?.let { add(it.toString()) }
                if (item.runtimeMinutes > 0) add("${item.runtimeMinutes} min")
                if (item.genres.isNotBlank()) add(item.genres)
                val size = item.formattedFileSize()
                if (size.isNotBlank()) add(size)
            }.joinToString("  ·  ")

            if (metaLine.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = metaLine,
                    color = CineColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.overview.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = item.overview,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 20.sp
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TvActionButton(
                    text = if (item.playbackPositionMs > 15_000L && !item.watched) {
                        "Continuar (${formatDurationMs(item.playbackPositionMs)})"
                    } else "Reproducir desde Drive",
                    icon = Icons.Default.PlayArrow,
                    primary = true,
                    onClick = onPlay
                )
                TvActionButton(
                    text = "Detalles",
                    icon = Icons.Default.Info,
                    onClick = onDetails
                )
            }
        }
    }
}
