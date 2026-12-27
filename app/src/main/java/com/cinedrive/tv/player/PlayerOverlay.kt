package com.cinedrive.tv.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TrackOption(
    val id: String,
    val label: String,
    val detail: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean,
    val isDisableOption: Boolean = false
)

data class PlayerStatsInfo(
    val resolution: String = "",
    val videoCodec: String = "",
    val hdrInfo: String = "",
    val frameRate: String = "",
    val audioCodec: String = "",
    val bufferedSeconds: Long = 0L
)

enum class ActivePlayerModal {
    NONE, AUDIO, SUBTITLES, SPEED
}

private val AccentGold = Color(0xFFE5A00D)

@Composable
fun PlayerOverlay(
    title: String,
    subtitle: String,
    badges: List<String>,
    isPlaying: Boolean,
    isBuffering: Boolean,
    errorMessage: String?,
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    playbackSpeed: Float,
    showControls: Boolean,
    showStats: Boolean,
    stats: PlayerStatsInfo,
    activeModal: ActivePlayerModal,
    audioTracks: List<TrackOption>,
    subtitleTracks: List<TrackOption>,
    hasNextEpisode: Boolean,
    nextEpisodeTitle: String,
    onPlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onOpenModal: (ActivePlayerModal) -> Unit,
    onToggleStats: () -> Unit,
    onNextEpisode: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val playButtonFocus = remember { FocusRequester() }

    LaunchedEffect(showControls, activeModal) {
        if (showControls && activeModal == ActivePlayerModal.NONE) {
            runCatching { playButtonFocus.requestFocus() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Buffering spinner
        if (isBuffering && errorMessage == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = AccentGold,
                        strokeWidth = 4.dp,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Cargando flujo 4K desde Google Drive...",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Error overlay
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(560.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF161C28))
                        .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(16.dp))
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No se pudo reproducir el video",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMessage,
                        color = Color(0xFFFCA5A5),
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        PlayerPillButton(
                            icon = Icons.Default.PlayArrow,
                            label = "Reintentar",
                            highlighted = true,
                            onClick = onRetry
                        )
                        PlayerPillButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = "Volver",
                            onClick = onBack
                        )
                    }
                }
            }
        }

        // Technical 4K/HDR stats overlay (top-right)
        if (showStats) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(28.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .border(1.dp, AccentGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "ESTADÍSTICAS 4K · DIRECT PLAY",
                    color = AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                StatLine("Resolución", stats.resolution.ifBlank { "Detectando..." })
                StatLine("Video", stats.videoCodec.ifBlank { "-" })
                StatLine("Color / HDR", stats.hdrInfo.ifBlank { "SDR" })
                StatLine("FPS", stats.frameRate.ifBlank { "-" })
                StatLine("Audio", stats.audioCodec.ifBlank { "-" })
                StatLine("Buffer", "${stats.bufferedSeconds}s en memoria")
            }
        }

        // Main Plex-style HUD
        AnimatedVisibility(
            visible = showControls && activeModal == ActivePlayerModal.NONE && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient + title + touch-friendly back button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 36.dp, vertical = 24.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PlayerIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        onClick = onBack
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (badges.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                badges.forEach { badge ->
                                    val isHighlight = badge.contains("4K") || badge.contains("Dolby") || badge.contains("HDR")
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isHighlight) AccentGold else Color.White.copy(alpha = 0.16f))
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = badge,
                                            color = if (isHighlight) Color.Black else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom gradient + seekbar + controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))
                            )
                        )
                        .padding(horizontal = 40.dp, vertical = 28.dp)
                ) {
                    // Time labels + progress bar
                    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                    val bufferedProgress = if (durationMs > 0L) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(positionMs),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "← / → Adelantar 10s · OK Pausar · ↓ Opciones",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 12.sp
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 14.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        LinearProgressIndicator(
                            progress = { bufferedProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = Color.White.copy(alpha = 0.35f),
                            trackColor = Color.Transparent
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            color = AccentGold,
                            trackColor = Color.Transparent
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // Control buttons row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayerIconButton(
                                icon = Icons.Default.Replay10,
                                contentDescription = "-10s",
                                onClick = { onSeekBy(-10_000L) }
                            )
                            PlayerIconButton(
                                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                isPrimary = true,
                                modifier = Modifier.focusRequester(playButtonFocus),
                                onClick = onPlayPause
                            )
                            PlayerIconButton(
                                icon = Icons.Default.Forward10,
                                contentDescription = "+10s",
                                onClick = { onSeekBy(10_000L) }
                            )
                            if (hasNextEpisode) {
                                PlayerPillButton(
                                    icon = Icons.Default.SkipNext,
                                    label = "Siguiente: ${nextEpisodeTitle.take(18)}",
                                    onClick = onNextEpisode
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayerPillButton(
                                icon = Icons.Default.Audiotrack,
                                label = "Audio (${audioTracks.size})",
                                onClick = { onOpenModal(ActivePlayerModal.AUDIO) }
                            )
                            PlayerPillButton(
                                icon = Icons.Default.Subtitles,
                                label = "Subtítulos",
                                onClick = { onOpenModal(ActivePlayerModal.SUBTITLES) }
                            )
                            PlayerPillButton(
                                icon = Icons.Default.Speed,
                                label = "${playbackSpeed}x",
                                onClick = { onOpenModal(ActivePlayerModal.SPEED) }
                            )
                            PlayerPillButton(
                                icon = Icons.Default.Info,
                                label = "Info 4K",
                                highlighted = showStats,
                                onClick = onToggleStats
                            )
                        }
                    }
                }
            }
        }

        // Track / Speed Picker Modal
        if (activeModal != ActivePlayerModal.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(
                    modifier = Modifier
                        .width(420.dp)
                        .fillMaxSize()
                        .background(Color(0xFF121622))
                        .border(1.dp, Color(0xFF283146))
                        .padding(28.dp)
                ) {
                    val modalTitle = when (activeModal) {
                        ActivePlayerModal.AUDIO -> "Pistas de Audio"
                        ActivePlayerModal.SUBTITLES -> "Subtítulos (Internos y Drive)"
                        ActivePlayerModal.SPEED -> "Velocidad de Reproducción"
                        ActivePlayerModal.NONE -> ""
                    }
                    Text(
                        text = modalTitle,
                        color = AccentGold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Usa ↑ ↓ y OK para seleccionar · ATRÁS para cerrar",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(18.dp))

                    val firstOptionFocus = remember { FocusRequester() }
                    LaunchedEffect(activeModal) {
                        runCatching { firstOptionFocus.requestFocus() }
                    }

                    when (activeModal) {
                        ActivePlayerModal.AUDIO -> {
                            if (audioTracks.isEmpty()) {
                                Text("No se detectaron pistas de audio adicionales", color = Color.White.copy(alpha = 0.7f))
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(audioTracks.withIndex().toList()) { (idx, track) ->
                                        TrackRowItem(
                                            label = track.label,
                                            detail = track.detail,
                                            selected = track.isSelected,
                                            modifier = if (idx == 0) Modifier.focusRequester(firstOptionFocus) else Modifier,
                                            onClick = { onSelectAudio(track) }
                                        )
                                    }
                                }
                            }
                        }

                        ActivePlayerModal.SUBTITLES -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(subtitleTracks.withIndex().toList()) { (idx, track) ->
                                    TrackRowItem(
                                        label = track.label,
                                        detail = track.detail,
                                        selected = track.isSelected,
                                        modifier = if (idx == 0) Modifier.focusRequester(firstOptionFocus) else Modifier,
                                        onClick = { onSelectSubtitle(track) }
                                    )
                                }
                            }
                        }

                        ActivePlayerModal.SPEED -> {
                            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(speeds.withIndex().toList()) { (idx, spd) ->
                                    TrackRowItem(
                                        label = if (spd == 1.0f) "1.0x (Normal)" else "${spd}x",
                                        detail = "",
                                        selected = kotlin.math.abs(playbackSpeed - spd) < 0.01f,
                                        modifier = if (idx == 0) Modifier.focusRequester(firstOptionFocus) else Modifier,
                                        onClick = { onSelectSpeed(spd) }
                                    )
                                }
                            }
                        }

                        ActivePlayerModal.NONE -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "$label:",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 13.sp,
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String,
    isPrimary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> AccentGold
        isPrimary -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val tint = if (focused) Color.Black else Color.White

    Box(
        modifier = modifier
            .size(if (isPrimary) 54.dp else 46.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color.White else Color.White.copy(alpha = 0.2f),
                shape = CircleShape
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(if (isPrimary) 30.dp else 24.dp)
        )
    }
}

@Composable
private fun PlayerPillButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> AccentGold
        highlighted -> AccentGold.copy(alpha = 0.25f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val fg = if (focused) Color.Black else Color.White

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color.White else Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun TrackRowItem(
    label: String,
    detail: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> AccentGold
        selected -> Color(0xFF232B40)
        else -> Color(0xFF191F2E)
    }
    val fg = if (focused) Color.Black else Color.White

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color.White else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    color = if (focused) Color.Black.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Seleccionado",
                tint = if (focused) Color.Black else AccentGold,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
