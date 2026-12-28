package com.cinedrive.tv.player

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.cinedrive.tv.CineDriveApp
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.data.drive.ExternalSubtitleRef
import com.cinedrive.tv.data.drive.GoogleDriveApi
import com.cinedrive.tv.data.prefs.BufferProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_FILE_ID = "extra_file_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_BADGES = "extra_badges"
        const val EXTRA_START_POSITION_MS = "extra_start_pos"
        const val EXTRA_SUBTITLES_JSON = "extra_subs_json"

        fun createIntent(context: Context, item: MediaItemEntity, startFromBeginning: Boolean = false): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_FILE_ID, item.driveFileId)
                putExtra(EXTRA_TITLE, if (item.isEpisode) item.seriesTitle else item.title)
                putExtra(
                    EXTRA_SUBTITLE,
                    if (item.isEpisode) {
                        "T${item.seasonNumber} · E${item.episodeNumber} · ${item.episodeTitle}"
                    } else {
                        listOfNotNull(item.year?.toString(), item.formattedFileSize().takeIf { it.isNotBlank() }).joinToString(" · ")
                    }
                )
                putStringArrayListExtra(EXTRA_BADGES, ArrayList(item.technicalBadges))
                putExtra(EXTRA_START_POSITION_MS, if (startFromBeginning || item.watched) 0L else item.playbackPositionMs)
                putExtra(EXTRA_SUBTITLES_JSON, item.externalSubtitlesJson)
            }
        }

        fun createDirectFileIntent(
            context: Context,
            fileId: String,
            fileName: String,
            externalSubtitles: List<ExternalSubtitleRef> = emptyList()
        ): Intent {
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_FILE_ID, fileId)
                putExtra(EXTRA_TITLE, fileName.substringBeforeLast('.'))
                putExtra(EXTRA_SUBTITLE, "Reproducción directa desde Google Drive")
                putStringArrayListExtra(EXTRA_BADGES, arrayListOf("Direct Play"))
                putExtra(EXTRA_START_POSITION_MS, 0L)
                putExtra(EXTRA_SUBTITLES_JSON, Json.encodeToString(externalSubtitles))
            }
        }
    }

    private val app by lazy { application as CineDriveApp }

    private var player by mutableStateOf<ExoPlayer?>(null)
    private var playerViewRef: PlayerView? = null
    private var trackSelector: DefaultTrackSelector? = null

    private var currentFileId by mutableStateOf("")
    private var currentTitle by mutableStateOf("")
    private var currentSubtitle by mutableStateOf("")
    private var currentBadges by mutableStateOf<List<String>>(emptyList())
    private var currentSubsJson by mutableStateOf("[]")
    private var nextEpisodeEntity by mutableStateOf<MediaItemEntity?>(null)

    private var isPlaying by mutableStateOf(true)
    private var isBuffering by mutableStateOf(true)
    private var errorMessage by mutableStateOf<String?>(null)
    private var positionMs by mutableLongStateOf(0L)
    private var durationMs by mutableLongStateOf(0L)
    private var bufferedMs by mutableLongStateOf(0L)
    private var playbackSpeed by mutableFloatStateOf(1.0f)

    private var showControls by mutableStateOf(true)
    private var showStats by mutableStateOf(false)
    private var isZoomedFill by mutableStateOf(false)
    private var activeModal by mutableStateOf(ActivePlayerModal.NONE)
    private var lastInteractionTs by mutableLongStateOf(System.currentTimeMillis())

    private var audioTracks by mutableStateOf<List<TrackOption>>(emptyList())
    private var subtitleTracks by mutableStateOf<List<TrackOption>>(emptyList())
    private var statsInfo by mutableStateOf(PlayerStatsInfo())
    private var subtitleFontScale by mutableFloatStateOf(1.0f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUi()

        currentFileId = intent.getStringExtra(EXTRA_FILE_ID).orEmpty()
        currentTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        currentSubtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        currentBadges = intent.getStringArrayListExtra(EXTRA_BADGES)?.toList().orEmpty()
        currentSubsJson = intent.getStringExtra(EXTRA_SUBTITLES_JSON) ?: "[]"
        val initialStartPos = intent.getLongExtra(EXTRA_START_POSITION_MS, 0L)

        lifecycleScope.launch {
            val settings = app.settingsStore.getSettings()
            subtitleFontScale = settings.subtitleFontScale
            resolveNextEpisode(currentFileId)
            initializePlayer(settings.bufferProfile, initialStartPos)
        }

        setContent {
            // Auto-hide HUD after 5 seconds when playing
            LaunchedEffect(showControls, isPlaying, activeModal, lastInteractionTs) {
                if (showControls && isPlaying && activeModal == ActivePlayerModal.NONE) {
                    delay(5_500L)
                    if (System.currentTimeMillis() - lastInteractionTs >= 5_000L && activeModal == ActivePlayerModal.NONE) {
                        showControls = false
                    }
                }
            }

            // Poll playback timeline + save progress periodically
            LaunchedEffect(player) {
                var ticks = 0
                while (true) {
                    val p = player
                    if (p != null) {
                        positionMs = p.currentPosition.coerceAtLeast(0L)
                        durationMs = p.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: durationMs
                        bufferedMs = p.bufferedPosition.coerceAtLeast(0L)
                        isPlaying = p.isPlaying
                        updateLiveStats(p)

                        ticks++
                        if (ticks % 20 == 0 && positionMs > 5_000L) {
                            saveProgressAsync()
                        }
                    }
                    delay(500L)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (activeModal != ActivePlayerModal.NONE) {
                            activeModal = ActivePlayerModal.NONE
                        } else {
                            showControls = !showControls
                        }
                        touchInteraction()
                    }
            ) {
                if (player != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                keepScreenOn = true
                                setKeepContentOnPlayerReset(false)
                                setBackgroundColor(AndroidColor.BLACK)
                                subtitleView?.apply {
                                    setStyle(
                                        CaptionStyleCompat(
                                            AndroidColor.WHITE,
                                            AndroidColor.argb(150, 0, 0, 0),
                                            AndroidColor.TRANSPARENT,
                                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                            AndroidColor.BLACK,
                                            null
                                        )
                                    )
                                    setFractionalTextSize(0.0533f * subtitleFontScale)
                                }
                                this.player = this@PlayerActivity.player
                                playerViewRef = this
                            }
                        },
                        update = { view ->
                            playerViewRef = view
                            if (view.player !== player) {
                                view.player = player
                            }
                            view.resizeMode = if (isZoomedFill) {
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            } else {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        }
                    )
                }

                PlayerOverlay(
                    title = currentTitle,
                    subtitle = currentSubtitle,
                    badges = currentBadges,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    errorMessage = errorMessage,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    bufferedMs = bufferedMs,
                    playbackSpeed = playbackSpeed,
                    showControls = showControls,
                    showStats = showStats,
                    stats = statsInfo,
                    activeModal = activeModal,
                    audioTracks = audioTracks,
                    subtitleTracks = subtitleTracks,
                    hasNextEpisode = nextEpisodeEntity != null,
                    nextEpisodeTitle = nextEpisodeEntity?.let { "T${it.seasonNumber}E${it.episodeNumber}" }.orEmpty(),
                    onPlayPause = { togglePlayPause() },
                    onSeekBy = { delta -> seekBy(delta) },
                    onSeekTo = { targetMs -> seekTo(targetMs) },
                    onUserInteraction = { touchInteraction() },
                    onSelectAudio = { opt -> selectTrack(C.TRACK_TYPE_AUDIO, opt) },
                    onSelectSubtitle = { opt -> selectTrack(C.TRACK_TYPE_TEXT, opt) },
                    onSelectSpeed = { spd ->
                        playbackSpeed = spd
                        player?.playbackParameters = PlaybackParameters(spd)
                        activeModal = ActivePlayerModal.NONE
                        touchInteraction()
                    },
                    onOpenModal = { modal ->
                        activeModal = modal
                        touchInteraction()
                    },
                    onToggleStats = {
                        showStats = !showStats
                        touchInteraction()
                    },
                    onToggleAspectRatio = {
                        isZoomedFill = !isZoomedFill
                        touchInteraction()
                    },
                    isZoomedFill = isZoomedFill,
                    onNextEpisode = { playNextEpisode() },
                    onRetry = {
                        errorMessage = null
                        lifecycleScope.launch {
                            val settings = app.settingsStore.getSettings()
                            initializePlayer(settings.bufferProfile, positionMs)
                        }
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun initializePlayer(bufferProfile: BufferProfile, startPositionMs: Long) {
        releasePlayer()

        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val maxSafeBufferMb = (am.memoryClass / 3).coerceIn(24, bufferProfile.targetBytesMb)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferProfile.minBufferMs,
                bufferProfile.maxBufferMs,
                2_500,
                5_000
            )
            .setTargetBufferBytes(maxSafeBufferMb * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val selector = DefaultTrackSelector(this).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguage("es")
                    .setPreferredTextLanguage("es")
                    .setExceedAudioConstraintsIfNecessary(true)
                    .setExceedVideoConstraintsIfNecessary(true)
                    .setExceedRendererCapabilitiesIfNecessary(false)
            )
        }
        trackSelector = selector

        val renderersFactory = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val okHttpDataSourceFactory = OkHttpDataSource.Factory(app.driveApi.streamingClient)
            .setUserAgent("CineDriveTV/1.1 (AndroidTV; 4K)")

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(okHttpDataSourceFactory)

        val exo = ExoPlayer.Builder(this, renderersFactory)
            .setTrackSelector(selector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) {
                    saveProgressAsync(forceWatched = true)
                    if (nextEpisodeEntity != null) {
                        playNextEpisode()
                    } else {
                        showControls = true
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                refreshTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = buildString {
                    append(error.errorCodeName)
                    error.cause?.message?.let { append("\n$it") }
                    append("\n\nConsejo: verifica tu conexión Wi-Fi/Ethernet o que tu cuenta de Google Drive siga conectada.")
                }
                showControls = true
            }
        })

        val mediaItem = buildDriveMediaItem(currentFileId, currentSubsJson)
        exo.setMediaItem(mediaItem)
        if (startPositionMs > 5_000L) {
            exo.seekTo(startPositionMs)
        }
        exo.prepare()
        exo.playWhenReady = true
        player = exo
        playerViewRef?.player = exo
    }

    private fun buildDriveMediaItem(fileId: String, subsJson: String): MediaItem {
        val streamUri = Uri.parse(GoogleDriveApi.getStreamUrl(fileId))
        val externalSubs = runCatching {
            Json.decodeFromString<List<ExternalSubtitleRef>>(subsJson)
        }.getOrDefault(emptyList())

        val subConfigs = externalSubs.map { sub ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(GoogleDriveApi.getStreamUrl(sub.fileId)))
                .setMimeType(sub.mimeType)
                .setLanguage(sub.language)
                .setLabel("${sub.language} (Drive)")
                .build()
        }

        return MediaItem.Builder()
            .setUri(streamUri)
            .setSubtitleConfigurations(subConfigs)
            .build()
    }

    private fun refreshTracks(tracks: Tracks) {
        val audios = mutableListOf<TrackOption>()
        val subs = mutableListOf<TrackOption>()
        var anySubSelected = false

        tracks.groups.forEachIndexed { groupIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (trackIdx in 0 until group.length) {
                        if (!group.isTrackSupported(trackIdx)) continue
                        val fmt = group.getTrackFormat(trackIdx)
                        val lang = fmt.language?.let { Locale(it).displayLanguage.replaceFirstChar { c -> c.uppercase() } }
                            ?: "Pista ${audios.size + 1}"
                        val label = fmt.label?.takeIf { it.isNotBlank() } ?: lang
                        val channels = if (fmt.channelCount > 0) "${fmt.channelCount}ch" else ""
                        val codec = fmt.sampleMimeType?.substringAfter('/')?.uppercase().orEmpty()
                        val detail = listOf(codec, channels).filter { it.isNotBlank() }.joinToString(" · ")
                        audios.add(
                            TrackOption(
                                id = "a_${groupIdx}_$trackIdx",
                                label = label,
                                detail = detail,
                                groupIndex = groupIdx,
                                trackIndex = trackIdx,
                                isSelected = group.isTrackSelected(trackIdx)
                            )
                        )
                    }
                }

                C.TRACK_TYPE_TEXT -> {
                    for (trackIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(trackIdx)
                        val lang = fmt.language?.let { Locale(it).displayLanguage.replaceFirstChar { c -> c.uppercase() } }
                            ?: "Subtítulo ${subs.size + 1}"
                        val label = fmt.label?.takeIf { it.isNotBlank() } ?: lang
                        val codec = fmt.sampleMimeType?.substringAfter('/')?.uppercase().orEmpty()
                        val selected = group.isTrackSelected(trackIdx)
                        if (selected) anySubSelected = true
                        subs.add(
                            TrackOption(
                                id = "t_${groupIdx}_$trackIdx",
                                label = label,
                                detail = codec,
                                groupIndex = groupIdx,
                                trackIndex = trackIdx,
                                isSelected = selected
                            )
                        )
                    }
                }
            }
        }

        val disableSub = TrackOption(
            id = "t_off",
            label = "Desactivados",
            detail = "Sin subtítulos",
            groupIndex = -1,
            trackIndex = -1,
            isSelected = !anySubSelected,
            isDisableOption = true
        )

        audioTracks = audios
        subtitleTracks = listOf(disableSub) + subs
    }

    private fun selectTrack(trackType: Int, option: TrackOption) {
        val exo = player ?: return
        val selector = trackSelector ?: return
        val builder = selector.parameters.buildUpon()

        if (option.isDisableOption) {
            builder.setTrackTypeDisabled(trackType, true)
        } else {
            builder.setTrackTypeDisabled(trackType, false)
            val group = exo.currentTracks.groups.getOrNull(option.groupIndex)
            if (group != null) {
                builder.setOverrideForType(
                    TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
                )
            }
        }

        selector.setParameters(builder)
        activeModal = ActivePlayerModal.NONE
        touchInteraction()
    }

    private fun updateLiveStats(exo: ExoPlayer) {
        val vf = exo.videoFormat
        val af = exo.audioFormat
        val res = if (vf != null && vf.width > 0 && vf.height > 0) "${vf.width}x${vf.height}" else ""
        val fps = if (vf != null && vf.frameRate > 0f) String.format(Locale.US, "%.2f fps", vf.frameRate) else ""
        val hdr = vf?.colorInfo?.let { ci ->
            when (ci.colorTransfer) {
                C.COLOR_TRANSFER_ST2084 -> "HDR10 / PQ (BT.2020)"
                C.COLOR_TRANSFER_HLG -> "HLG HDR"
                else -> if (vf.sampleMimeType?.contains("dolby-vision", true) == true) "Dolby Vision" else "SDR"
            }
        } ?: "SDR"
        val vCodec = vf?.sampleMimeType?.substringAfter('/')?.uppercase().orEmpty()
        val aCodec = listOfNotNull(
            af?.sampleMimeType?.substringAfter('/')?.uppercase(),
            af?.channelCount?.takeIf { it > 0 }?.let { "${it}ch" }
        ).joinToString(" · ")
        val bufSec = ((exo.bufferedPosition - exo.currentPosition) / 1000L).coerceAtLeast(0L)

        statsInfo = PlayerStatsInfo(
            resolution = res,
            videoCodec = vCodec,
            hdrInfo = hdr,
            frameRate = fps,
            audioCodec = aCodec,
            bufferedSeconds = bufSec
        )
    }

    private fun resolveNextEpisode(fileId: String) {
        lifecycleScope.launch {
            val current = app.mediaDao.getById(fileId)
            if (current != null && current.isEpisode) {
                val episodes = app.mediaDao.getEpisodesForSeriesSync(current.seriesTitle)
                val idx = episodes.indexOfFirst { it.driveFileId == fileId }
                nextEpisodeEntity = if (idx >= 0 && idx + 1 < episodes.size) episodes[idx + 1] else null
            } else {
                nextEpisodeEntity = null
            }
        }
    }

    private fun playNextEpisode() {
        val next = nextEpisodeEntity ?: return
        saveProgressAsync(forceWatched = true)
        currentFileId = next.driveFileId
        currentTitle = next.seriesTitle
        currentSubtitle = "T${next.seasonNumber} · E${next.episodeNumber} · ${next.episodeTitle}"
        currentBadges = next.technicalBadges
        currentSubsJson = next.externalSubtitlesJson
        positionMs = 0L
        durationMs = 0L
        bufferedMs = 0L
        audioTracks = emptyList()
        subtitleTracks = emptyList()
        errorMessage = null
        isBuffering = true
        activeModal = ActivePlayerModal.NONE

        resolveNextEpisode(next.driveFileId)

        // Reuse the existing attached ExoPlayer + video Surface so the frame NEVER freezes
        val existingExo = player
        if (existingExo != null) {
            existingExo.stop()
            existingExo.clearMediaItems()
            existingExo.setMediaItem(buildDriveMediaItem(next.driveFileId, next.externalSubtitlesJson))
            existingExo.seekTo(0L)
            existingExo.playbackParameters = PlaybackParameters(playbackSpeed)
            existingExo.prepare()
            existingExo.playWhenReady = true
            playerViewRef?.player = existingExo
        } else {
            lifecycleScope.launch {
                val settings = app.settingsStore.getSettings()
                initializePlayer(settings.bufferProfile, 0L)
            }
        }
        showControls = true
        touchInteraction()
    }

    private fun togglePlayPause() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else p.play()
        touchInteraction()
    }

    private fun seekBy(deltaMs: Long) {
        val p = player ?: return
        val target = (p.currentPosition + deltaMs).coerceIn(0L, p.duration.takeIf { it > 0L } ?: Long.MAX_VALUE)
        p.seekTo(target)
        positionMs = target
        showControls = true
        touchInteraction()
    }

    private fun seekTo(targetMs: Long) {
        val p = player ?: return
        val clamped = targetMs.coerceIn(0L, p.duration.takeIf { it > 0L } ?: Long.MAX_VALUE)
        p.seekTo(clamped)
        positionMs = clamped
        showControls = true
        touchInteraction()
    }

    private fun touchInteraction() {
        lastInteractionTs = System.currentTimeMillis()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Translate Xbox/Gamepad A button into DPAD_CENTER so Compose buttons & seekbar respond natively
        if (event.keyCode == KeyEvent.KEYCODE_BUTTON_A) {
            if (event.action == KeyEvent.ACTION_DOWN && !showControls && activeModal == ActivePlayerModal.NONE) {
                showControls = true
                touchInteraction()
                return true
            }
            touchInteraction()
            val mapped = KeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                KeyEvent.KEYCODE_DPAD_CENTER,
                event.repeatCount,
                event.metaState
            )
            return super.dispatchKeyEvent(mapped)
        }

        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_BUTTON_B -> {
                    if (activeModal != ActivePlayerModal.NONE) {
                        activeModal = ActivePlayerModal.NONE
                        touchInteraction()
                        return true
                    }
                    if (showControls && errorMessage == null) {
                        showControls = false
                        return true
                    }
                    if (event.keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                        finish()
                        return true
                    }
                }

                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_BUTTON_X -> {
                    togglePlayPause()
                    showControls = true
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_Y -> {
                    showStats = !showStats
                    touchInteraction()
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    seekBy(-30_000L)
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    seekBy(30_000L)
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    player?.play()
                    showControls = true
                    touchInteraction()
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    player?.pause()
                    showControls = true
                    touchInteraction()
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    seekBy(15_000L)
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    seekBy(-15_000L)
                    return true
                }

                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (!showControls && activeModal == ActivePlayerModal.NONE) {
                        seekBy(-10_000L)
                        return true
                    }
                    touchInteraction()
                }

                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (!showControls && activeModal == ActivePlayerModal.NONE) {
                        seekBy(10_000L)
                        return true
                    }
                    touchInteraction()
                }

                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    if (!showControls && activeModal == ActivePlayerModal.NONE) {
                        showControls = true
                        togglePlayPause()
                        return true
                    }
                    touchInteraction()
                }

                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (!showControls && activeModal == ActivePlayerModal.NONE) {
                        showControls = true
                        touchInteraction()
                        return true
                    }
                    touchInteraction()
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun saveProgressAsync(forceWatched: Boolean = false) {
        val fileId = currentFileId
        val pos = player?.currentPosition ?: positionMs
        val dur = player?.duration?.takeIf { it != C.TIME_UNSET && it > 0L } ?: durationMs
        if (fileId.isBlank() || (pos <= 3_000L && !forceWatched)) return

        val watched = forceWatched || (dur > 0L && pos.toFloat() / dur.toFloat() >= 0.92f)
        val savedPos = if (watched) 0L else pos

        lifecycleScope.launch {
            app.mediaDao.updatePlaybackProgress(
                fileId = fileId,
                positionMs = savedPos,
                durationMs = dur,
                watched = watched
            )
        }
    }

    private fun releasePlayer() {
        playerViewRef?.player = null
        player?.release()
        player = null
    }

    override fun onPause() {
        super.onPause()
        saveProgressAsync()
        player?.pause()
    }

    override fun onDestroy() {
        saveProgressAsync()
        releasePlayer()
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUi() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }
}
