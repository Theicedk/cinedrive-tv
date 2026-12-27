package com.cinedrive.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.player.formatDurationMs
import com.cinedrive.tv.ui.components.QualityBadgePill
import com.cinedrive.tv.ui.components.TvActionButton
import com.cinedrive.tv.ui.theme.CineColors
import java.util.Locale

@Composable
fun MovieDetailScreen(
    movie: MediaItemEntity,
    onPlay: (startFromBeginning: Boolean) -> Unit,
    onToggleWatched: () -> Unit,
    onBack: () -> Unit
) {
    val playFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { playFocus.requestFocus() } }

    Box(modifier = Modifier.fillMaxSize().background(CineColors.BgObsidian)) {
        // Fullscreen Backdrop
        val backdrop = movie.bestBackdropUrl
        if (backdrop.isNotBlank()) {
            AsyncImage(
                model = backdrop,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Cinema scrims
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to CineColors.BgObsidian.copy(alpha = 0.96f),
                        0.6f to CineColors.BgObsidian.copy(alpha = 0.80f),
                        1.0f to CineColors.BgObsidian.copy(alpha = 0.45f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(44.dp),
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Poster
            Box(
                modifier = Modifier
                    .width(230.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineColors.SurfaceCard)
                    .border(1.5.dp, CineColors.PlexGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                if (movie.bestPosterUrl.isNotBlank()) {
                    AsyncImage(
                        model = movie.bestPosterUrl,
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Right Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    movie.technicalBadges.forEach { QualityBadgePill(it) }
                    if (movie.rating > 0.1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = CineColors.PlexGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", movie.rating),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = movie.title,
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 40.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val meta = buildList {
                    movie.year?.let { add(it.toString()) }
                    if (movie.runtimeMinutes > 0) add("${movie.runtimeMinutes} min")
                    if (movie.genres.isNotBlank()) add(movie.genres)
                    val sz = movie.formattedFileSize()
                    if (sz.isNotBlank()) add(sz)
                    val subsCount = movie.parsedExternalSubtitles().size
                    if (subsCount > 0) add("$subsCount sub externos")
                }.joinToString("  ·  ")

                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(text = meta, color = CineColors.TextSecondary, fontSize = 14.sp)
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = movie.overview.ifBlank { "Archivo en Google Drive: ${movie.fileName}" },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Archivo: ${movie.fileName}",
                    color = CineColors.TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(26.dp))

                val hasResume = movie.playbackPositionMs > 15_000L && !movie.watched
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TvActionButton(
                        text = if (hasResume) "Continuar (${formatDurationMs(movie.playbackPositionMs)})" else "Reproducir ahora",
                        icon = Icons.Default.PlayArrow,
                        primary = true,
                        modifier = Modifier.focusRequester(playFocus),
                        onClick = { onPlay(false) }
                    )
                    if (hasResume) {
                        TvActionButton(
                            text = "Desde el inicio",
                            icon = Icons.Default.Replay,
                            onClick = { onPlay(true) }
                        )
                    }
                    TvActionButton(
                        text = if (movie.watched) "Visto" else "Marcar visto",
                        icon = Icons.Default.Check,
                        selected = movie.watched,
                        onClick = onToggleWatched
                    )
                    TvActionButton(
                        text = "Volver",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack
                    )
                }
            }
        }
    }
}

@Composable
fun SeriesDetailScreen(
    seriesTitle: String,
    episodes: List<MediaItemEntity>,
    onPlayEpisode: (MediaItemEntity) -> Unit,
    onBack: () -> Unit
) {
    val seasons = remember(episodes) { episodes.map { it.seasonNumber }.distinct().sorted() }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }.sortedBy { it.episodeNumber }
    }
    val header = episodes.firstOrNull()

    Box(modifier = Modifier.fillMaxSize().background(CineColors.BgObsidian)) {
        if (header != null && header.bestBackdropUrl.isNotBlank()) {
            AsyncImage(
                model = header.bestBackdropUrl,
                contentDescription = seriesTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CineColors.BgObsidian.copy(alpha = 0.86f))
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = seriesTitle,
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (header != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = listOfNotNull(
                                    header.year?.toString(),
                                    "${seasons.size} temporadas",
                                    "${episodes.size} episodios",
                                    header.genres.takeIf { it.isNotBlank() }
                                ).joinToString("  ·  "),
                                color = CineColors.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                    TvActionButton(
                        text = "Volver",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack
                    )
                }
            }

            // Season selector tabs
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(seasons) { seasonNum ->
                        TvActionButton(
                            text = "Temporada $seasonNum",
                            primary = selectedSeason == seasonNum,
                            selected = selectedSeason == seasonNum,
                            onClick = { selectedSeason = seasonNum }
                        )
                    }
                }
            }

            // Episodes list
            items(seasonEpisodes, key = { it.driveFileId }) { ep ->
                EpisodeRowCard(
                    episode = ep,
                    onClick = { onPlayEpisode(ep) }
                )
            }
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: MediaItemEntity,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (focused) CineColors.SurfaceElevated else CineColors.SurfaceDark.copy(alpha = 0.9f))
            .border(
                width = if (focused) 2.5.dp else 1.dp,
                color = if (focused) CineColors.PlexGold else CineColors.BorderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Episode Thumbnail
        Box(
            modifier = Modifier
                .width(196.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(CineColors.SurfaceCard)
        ) {
            val img = episode.stillUrl.ifBlank { episode.bestBackdropUrl }
            if (img.isNotBlank()) {
                AsyncImage(
                    model = img,
                    contentDescription = episode.episodeTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (episode.is4K) {
                QualityBadgePill("4K", modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
            }
            if (episode.progressFraction > 0.02f && !episode.watched) {
                LinearProgressIndicator(
                    progress = { episode.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(4.dp).align(Alignment.BottomCenter),
                    color = CineColors.PlexGold,
                    trackColor = Color.Black.copy(alpha = 0.6f)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "E${episode.episodeNumber.toString().padStart(2, '0')} · ${episode.episodeTitle}",
                    color = if (focused) CineColors.PlexGold else Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                episode.technicalBadges.take(2).forEach { QualityBadgePill(it) }
            }

            if (episode.overview.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = episode.overview,
                    color = CineColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = listOfNotNull(
                    episode.formattedFileSize().takeIf { it.isNotBlank() },
                    if (episode.watched) "Visto" else if (episode.playbackPositionMs > 15_000L) "En ${formatDurationMs(episode.playbackPositionMs)}" else null
                ).joinToString("  ·  "),
                color = CineColors.TextMuted,
                fontSize = 12.sp
            )
        }
    }
}
