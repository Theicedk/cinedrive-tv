package com.cinedrive.tv.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.R
import com.cinedrive.tv.ui.components.Forward10Icon
import com.cinedrive.tv.ui.components.Quality4kMkvBadge
import com.cinedrive.tv.ui.components.Rewind10Icon
import com.cinedrive.tv.ui.components.SporePlayIcon
import com.cinedrive.tv.ui.components.SporeRingLoader
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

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

private val AccentGold = Color(0xFFD4653B)
private val PlayerForestDark = Color(0xFF131E18)
private val PlayerPineSurface = Color(0xFF1B2B21)
private val PlayerMossBorder = Color(0xFF456247)
private val PlayerOffWhite = Color(0xFFE2EAE4)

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
    onSeekTo: (Long) -> Unit,
    onUserInteraction: () -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onOpenModal: (ActivePlayerModal) -> Unit,
    onToggleStats: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    isZoomedFill: Boolean,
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
        // Buffering spinner — Asset #10 (10.loader_animado_anillo_esporas.svg)
        if (isBuffering && errorMessage == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SporeRingLoader(size = 68.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Cargando flujo 4K desde Google Drive...",
                        color = PlayerOffWhite.copy(alpha = 0.92f),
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
                        .background(PlayerPineSurface)
                        .border(1.dp, Color(0xFFE05A5A), RoundedCornerShape(16.dp))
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(PlayerForestDark.copy(alpha = 0.88f))
                    .border(1.dp, PlayerMossBorder, RoundedCornerShape(14.dp))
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
                        if (badges.isNotEmpty() || stats.resolution.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Live Google Drive stream pill — Asset #17 style
                                val streamPill = buildList {
                                    add("Drive Stream")
                                    if (stats.resolution.isNotBlank()) add(stats.resolution)
                                    if (stats.audioCodec.isNotBlank()) add(stats.audioCodec)
                                }.joinToString(" • ")
                                Quality4kMkvBadge(label = streamPill)
                                badges.forEach { badge ->
                                    val isHighlight = badge.contains("4K")
                                    val isHdr = badge.contains("Dolby") || badge.contains("HDR")
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    isHighlight -> AccentGold
                                                    isHdr -> PlayerMossBorder
                                                    else -> PlayerPineSurface.copy(alpha = 0.85f)
                                                }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = badge,
                                            color = if (isHighlight) PlayerForestDark else PlayerOffWhite,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom gradient + interactive seekbar + controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))
                            )
                        )
                        .padding(horizontal = 36.dp, vertical = 22.dp)
                ) {
                    InteractiveSeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        bufferedMs = bufferedMs,
                        onSeekTo = onSeekTo,
                        onInteraction = onUserInteraction
                    )

                    Spacer(Modifier.height(14.dp))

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
                            PlayerCustomIconButton(
                                contentDescription = "-10s",
                                onClick = { onSeekBy(-10_000L) }
                            ) { tint ->
                                Rewind10Icon(tint = tint, size = 24.dp)
                            }
                            PlayerCustomIconButton(
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                isPrimary = true,
                                modifier = Modifier.focusRequester(playButtonFocus),
                                onClick = onPlayPause
                            ) { tint ->
                                if (isPlaying) {
                                    Icon(
                                        painter = painterResource(R.drawable.cd_ic_pause),
                                        contentDescription = "Pausar",
                                        tint = tint,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    SporePlayIcon(tint = tint, size = 32.dp)
                                }
                            }
                            PlayerCustomIconButton(
                                contentDescription = "+10s",
                                onClick = { onSeekBy(10_000L) }
                            ) { tint ->
                                Forward10Icon(tint = tint, size = 24.dp)
                            }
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
                                drawableRes = R.drawable.cd_ic_audio_volume,
                                label = "Audio (${audioTracks.size})",
                                onClick = { onOpenModal(ActivePlayerModal.AUDIO) }
                            )
                            PlayerPillButton(
                                drawableRes = R.drawable.cd_ic_subtitles_cc,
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
                            PlayerCustomIconButton(
                                contentDescription = if (isZoomedFill) "Ajustar pantalla" else "Pantalla completa",
                                highlighted = isZoomedFill,
                                onClick = onToggleAspectRatio
                            ) { tint ->
                                Icon(
                                    painter = painterResource(R.drawable.cd_ic_fullscreen),
                                    contentDescription = "Pantalla completa",
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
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
                        .background(PlayerForestDark)
                        .border(1.dp, PlayerMossBorder)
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
private fun InteractiveSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    onSeekTo: (Long) -> Unit,
    onInteraction: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    var scrubPreviewMs by remember { mutableStateOf<Long?>(null) }
    var scrubTick by remember { mutableIntStateOf(0) }
    var consecutiveSteps by remember { mutableIntStateOf(0) }
    var lastStepTimeMs by remember { mutableLongStateOf(0L) }
    var isTouchDragging by remember { mutableStateOf(false) }

    // Auto-commit D-pad/Xbox controller scrub 550ms after user stops pressing Left/Right
    LaunchedEffect(scrubTick, isTouchDragging) {
        val target = scrubPreviewMs
        if (target != null && !isTouchDragging) {
            delay(550L)
            if (scrubPreviewMs == target && !isTouchDragging) {
                onSeekTo(target)
                scrubPreviewMs = null
                consecutiveSteps = 0
            }
        }
    }

    val displayedMs = scrubPreviewMs ?: positionMs
    val progress = if (durationMs > 0L) (displayedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val bufferedProgress = if (durationMs > 0L) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    fun stepScrub(direction: Int) {
        if (durationMs <= 0L) return
        val now = System.currentTimeMillis()
        consecutiveSteps = if (now - lastStepTimeMs < 450L) consecutiveSteps + 1 else 1
        lastStepTimeMs = now

        val stepMs = when {
            consecutiveSteps <= 3 -> 10_000L
            consecutiveSteps <= 8 -> 30_000L
            consecutiveSteps <= 15 -> 60_000L
            else -> 120_000L
        }
        val base = scrubPreviewMs ?: positionMs
        scrubPreviewMs = (base + direction * stepMs).coerceIn(0L, durationMs)
        scrubTick++
        onInteraction()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Time labels + contextual hint
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatDurationMs(displayedMs),
                    color = if (scrubPreviewMs != null || focused) AccentGold else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (scrubPreviewMs != null) {
                    val deltaSec = ((scrubPreviewMs!! - positionMs) / 1000L)
                    val sign = if (deltaSec >= 0) "+" else "-"
                    Text(
                        text = "($sign${formatDurationMs(abs(deltaSec) * 1000L)})",
                        color = AccentGold.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = if (focused) {
                    "← / → Elegir minuto (mantén para acelerar) · OK / A Confirmar · ↓ Controles"
                } else {
                    "↑ Seleccionar barra de tiempo · LB / RB ±30s · Arrastra o toca la barra"
                },
                color = if (focused) AccentGold.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = formatDurationMs(durationMs),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(8.dp))

        // Focusable + Touch-draggable timeline track (single-coordinate Canvas for pixel-perfect thumb alignment)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (focused) AccentGold.copy(alpha = 0.14f) else Color.Transparent)
                .border(
                    width = if (focused) 2.dp else 0.dp,
                    color = if (focused) AccentGold else Color.Transparent,
                    shape = RoundedCornerShape(10.dp)
                )
                .onFocusChanged { state ->
                    val wasFocused = focused
                    focused = state.isFocused
                    if (wasFocused && !state.isFocused) {
                        val pending = scrubPreviewMs
                        if (pending != null) {
                            onSeekTo(pending)
                            scrubPreviewMs = null
                        }
                        consecutiveSteps = 0
                    }
                    if (state.isFocused) onInteraction()
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (!focused || keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.DirectionLeft, Key.MediaRewind -> {
                            stepScrub(-1)
                            true
                        }
                        Key.DirectionRight, Key.MediaFastForward -> {
                            stepScrub(+1)
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.ButtonA -> {
                            val pending = scrubPreviewMs
                            if (pending != null) {
                                onSeekTo(pending)
                                scrubPreviewMs = null
                                consecutiveSteps = 0
                                onInteraction()
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
                .focusable()
                .pointerInput(durationMs) {
                    val padPx = 14.dp.toPx()
                    detectTapGestures { offset ->
                        val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                        if (durationMs > 0L) {
                            val fraction = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                            val target = (fraction * durationMs).toLong()
                            scrubPreviewMs = null
                            onSeekTo(target)
                            onInteraction()
                        }
                    }
                }
                .pointerInput(durationMs) {
                    val padPx = 14.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                            if (durationMs > 0L) {
                                isTouchDragging = true
                                val fraction = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                                scrubPreviewMs = (fraction * durationMs).toLong()
                                onInteraction()
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                            if (durationMs > 0L) {
                                change.consume()
                                val fraction = ((change.position.x - padPx) / usable).coerceIn(0f, 1f)
                                scrubPreviewMs = (fraction * durationMs).toLong()
                                onInteraction()
                            }
                        },
                        onDragEnd = {
                            isTouchDragging = false
                            scrubPreviewMs?.let { onSeekTo(it) }
                            scrubPreviewMs = null
                            onInteraction()
                        },
                        onDragCancel = {
                            isTouchDragging = false
                            scrubPreviewMs = null
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 14.dp.toPx()
                val usableWidth = (size.width - padX * 2f).coerceAtLeast(1f)
                val centerY = size.height / 2f
                val trackHeightPx = (if (focused || isTouchDragging) 10.dp else 6.dp).toPx()
                val trackTop = centerY - trackHeightPx / 2f
                val radius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

                val thumbX = padX + progress * usableWidth
                val bufferedWidth = (bufferedProgress * usableWidth).coerceIn(0f, usableWidth)
                val activeWidth = (progress * usableWidth).coerceIn(0f, usableWidth)

                // Background track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(padX, trackTop),
                    size = Size(usableWidth, trackHeightPx),
                    cornerRadius = radius
                )

                // Buffered track
                if (bufferedWidth > 0f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.36f),
                        topLeft = Offset(padX, trackTop),
                        size = Size(bufferedWidth, trackHeightPx),
                        cornerRadius = radius
                    )
                }

                // Active terracotta progress bar ending EXACTLY at thumbX
                if (activeWidth > 0f) {
                    drawRoundRect(
                        color = AccentGold,
                        topLeft = Offset(padX, trackTop),
                        size = Size(activeWidth, trackHeightPx),
                        cornerRadius = radius
                    )
                }

                // Thumb circle centered EXACTLY at thumbX
                val thumbRadius = (if (focused || isTouchDragging) 11.dp else 7.5.dp).toPx()
                val strokeW = (if (focused || isTouchDragging) 3.dp else 1.5.dp).toPx()
                drawCircle(
                    color = if (focused || isTouchDragging) PlayerOffWhite else AccentGold,
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY)
                )
                drawCircle(
                    color = if (focused || isTouchDragging) AccentGold else PlayerOffWhite,
                    radius = thumbRadius,
                    center = Offset(thumbX, centerY),
                    style = Stroke(width = strokeW)
                )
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
        isPrimary -> PlayerPineSurface.copy(alpha = 0.92f)
        else -> PlayerForestDark.copy(alpha = 0.82f)
    }
    val tint = if (focused) PlayerForestDark else PlayerOffWhite

    Box(
        modifier = modifier
            .size(if (isPrimary) 56.dp else 46.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = if (focused) 2.5.dp else if (isPrimary) 2.dp else 1.dp,
                color = when {
                    focused -> PlayerOffWhite
                    isPrimary -> AccentGold.copy(alpha = 0.85f)
                    else -> PlayerMossBorder.copy(alpha = 0.75f)
                },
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
private fun PlayerCustomIconButton(
    contentDescription: String,
    isPrimary: Boolean = false,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable (tint: Color) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> AccentGold
        highlighted -> AccentGold.copy(alpha = 0.28f)
        isPrimary -> PlayerPineSurface.copy(alpha = 0.92f)
        else -> PlayerForestDark.copy(alpha = 0.82f)
    }
    val tint = if (focused) PlayerForestDark else PlayerOffWhite

    Box(
        modifier = modifier
            .size(if (isPrimary) 56.dp else 46.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = if (focused) 2.5.dp else if (isPrimary) 2.dp else 1.dp,
                color = when {
                    focused -> PlayerOffWhite
                    isPrimary || highlighted -> AccentGold.copy(alpha = 0.85f)
                    else -> PlayerMossBorder.copy(alpha = 0.75f)
                },
                shape = CircleShape
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        iconContent(tint)
    }
}

@Composable
private fun PlayerPillButton(
    icon: ImageVector? = null,
    drawableRes: Int? = null,
    label: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> AccentGold
        highlighted -> AccentGold.copy(alpha = 0.28f)
        else -> PlayerPineSurface.copy(alpha = 0.88f)
    }
    val fg = if (focused) PlayerForestDark else PlayerOffWhite

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) PlayerOffWhite else PlayerMossBorder.copy(alpha = 0.75f),
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (drawableRes != null) {
            Icon(painter = painterResource(drawableRes), contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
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
        selected -> PlayerPineSurface
        else -> Color(0xFF17241C)
    }
    val fg = if (focused) PlayerForestDark else PlayerOffWhite

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) PlayerOffWhite else PlayerMossBorder.copy(alpha = 0.6f),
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
