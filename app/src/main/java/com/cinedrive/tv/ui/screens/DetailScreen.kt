package com.cinedrive.tv.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cinedrive.tv.R
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.player.formatDurationMs
import com.cinedrive.tv.ui.components.DriveStatusBadge
import com.cinedrive.tv.ui.components.Quality4kMkvBadge
import com.cinedrive.tv.ui.components.QualityBadgePill
import com.cinedrive.tv.ui.components.SporePlayIcon
import com.cinedrive.tv.ui.components.TvActionButton
import com.cinedrive.tv.ui.theme.CineColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieDetailScreen(
    movie: MediaItemEntity,
    onPlay: (startFromBeginning: Boolean) -> Unit,
    onToggleWatched: () -> Unit,
    onBack: () -> Unit
) {
    val playFocus = remember { FocusRequester() }
    var selectedInfoTab by remember { mutableIntStateOf(0) } // 0 = Sinopsis, 1 = Detalles del Archivo
    LaunchedEffect(Unit) { runCatching { playFocus.requestFocus() } }

    Box(modifier = Modifier.fillMaxSize().background(CineColors.BgForest)) {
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

        // Deep forest natural gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to CineColors.BgForest.copy(alpha = 0.97f),
                        0.62f to CineColors.BgForest.copy(alpha = 0.85f),
                        1.0f to CineColors.BgForest.copy(alpha = 0.55f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 36.dp, vertical = 24.dp)
        ) {
            // Top bar: Back + Google Drive location badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TvActionButton(
                    text = "Volver",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    onClick = onBack
                )
                DriveStatusBadge(
                    isConnected = true,
                    label = "Drive Activo · ${movie.folderPath.ifBlank { "Mi unidad" }}"
                )
            }

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Left Poster with subtle terracotta play overlay
                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CineColors.SurfaceCard)
                        .border(1.5.dp, CineColors.MutedMoss, RoundedCornerShape(16.dp))
                ) {
                    if (movie.bestPosterUrl.isNotBlank()) {
                        AsyncImage(
                            model = movie.bestPosterUrl,
                            contentDescription = movie.title,
                            placeholder = painterResource(R.drawable.cd_placeholder_poster),
                            error = painterResource(R.drawable.cd_placeholder_poster),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.cd_placeholder_poster),
                            contentDescription = movie.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(CineColors.BgForest.copy(alpha = 0.78f))
                            .border(2.dp, CineColors.Terracotta, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        SporePlayIcon(
                            tint = CineColors.TextPrimary,
                            size = 32.dp
                        )
                    }
                }

                // Right Info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = movie.title,
                        color = CineColors.TextPrimary,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 38.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val meta = buildList {
                        movie.year?.let { add(it.toString()) }
                        if (movie.runtimeMinutes > 0) add("${movie.runtimeMinutes} min")
                        if (movie.genres.isNotBlank()) add(movie.genres)
                        if (movie.rating > 0.1) add("★ ${String.format(Locale.US, "%.1f", movie.rating)}")
                    }.joinToString("  •  ")

                    if (meta.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(text = meta, color = CineColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(Modifier.height(14.dp))

                    // Google Drive file metadata pills row in dark forest-slate
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ext = movie.fileName.substringAfterLast('.', "").uppercase()
                        if (movie.is4K || ext.isNotBlank()) {
                            val qualityTag = listOfNotNull(
                                movie.resolutionLabel.takeIf { it.isNotBlank() }?.replace(" UHD", ""),
                                ext.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank { "4K • MKV" }
                            Quality4kMkvBadge(qualityTag)
                        }
                        movie.technicalBadges.filterNot { it.contains("4K") }.forEach { QualityBadgePill(it) }
                        val sz = movie.formattedFileSize()
                        if (sz.isNotBlank()) {
                            DriveMetaPill(sz)
                        }
                        val subsCount = movie.parsedExternalSubtitles().size
                        if (subsCount > 0) {
                            DriveMetaPill("Subtítulos Drive: $subsCount")
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Segmented Tabs: Sinopsis | Detalles del Archivo
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvActionButton(
                            text = "Sinopsis",
                            selected = selectedInfoTab == 0,
                            onClick = { selectedInfoTab = 0 }
                        )
                        TvActionButton(
                            text = "Detalles del Archivo",
                            selected = selectedInfoTab == 1,
                            onClick = { selectedInfoTab = 1 }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    if (selectedInfoTab == 0) {
                        Text(
                            text = movie.overview.ifBlank { "Archivo disponible en tu Google Drive: ${movie.fileName}" },
                            color = CineColors.TextPrimary.copy(alpha = 0.9f),
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CineColors.SurfaceDark.copy(alpha = 0.9f))
                                .border(1.dp, CineColors.MutedMoss.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Archivo: ${movie.fileName}", color = CineColors.TextPrimary, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Carpeta Drive: ${movie.folderPath.ifBlank { "Mi unidad" }}", color = CineColors.TextSecondary, fontSize = 13.sp)
                            val specs = listOfNotNull(
                                movie.formattedFileSize().takeIf { it.isNotBlank() }?.let { "Tamaño: $it" },
                                if (movie.videoWidth > 0 && movie.videoHeight > 0) "Resolución: ${movie.videoWidth}x${movie.videoHeight}" else null,
                                movie.codecLabel.takeIf { it.isNotBlank() }?.let { "Códec: $it" },
                                movie.audioLabel.takeIf { it.isNotBlank() }?.let { "Audio: $it" }
                            ).joinToString("  ·  ")
                            if (specs.isNotBlank()) {
                                Text(specs, color = CineColors.TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    val hasResume = movie.playbackPositionMs > 15_000L && !movie.watched
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvActionButton(
                            text = if (hasResume) "Continuar (${formatDurationMs(movie.playbackPositionMs)})" else "Reproducir desde Drive",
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
                    }
                }
            }
        }
    }
}

@Composable
private fun DriveMetaPill(text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CineColors.SurfaceDark)
            .border(1.dp, CineColors.MutedMoss.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.cd_ic_drive_folder),
            contentDescription = null,
            tint = CineColors.AccentSage,
            modifier = Modifier.size(14.dp)
        )
        Text(text = text, color = CineColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
