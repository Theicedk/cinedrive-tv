package com.cinedrive.tv.data.scanner

import com.cinedrive.tv.data.db.MediaDao
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.data.drive.GoogleDriveApi
import com.cinedrive.tv.data.drive.ScannedDriveVideo
import com.cinedrive.tv.data.prefs.AppSettingsStore
import com.cinedrive.tv.data.tmdb.TmdbApi
import com.cinedrive.tv.data.tmdb.TmdbSeasonDetail
import com.cinedrive.tv.data.tmdb.TmdbTvDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class ScanProgressState(
    val isScanning: Boolean = false,
    val statusText: String = "",
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val lastError: String? = null
)

class LibraryScanner(
    private val driveApi: GoogleDriveApi,
    private val tmdbApi: TmdbApi,
    private val mediaDao: MediaDao,
    private val settingsStore: AppSettingsStore
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _scanState = MutableStateFlow(ScanProgressState())
    val scanState: StateFlow<ScanProgressState> = _scanState.asStateFlow()

    suspend fun scanLibrary(): Result<Int> = withContext(Dispatchers.IO) {
        if (_scanState.value.isScanning) {
            return@withContext Result.failure(IllegalStateException("Escaneo ya en curso"))
        }

        _scanState.value = ScanProgressState(
            isScanning = true,
            statusText = "Conectando con Google Drive..."
        )

        runCatching {
            val settings = settingsStore.getSettings()
            if (!settings.isDriveConnected) {
                throw IllegalStateException("Google Drive no está conectado")
            }

            // 1. Collect video files from selected folders or entire Drive
            val scannedVideos = mutableListOf<ScannedDriveVideo>()
            if (settings.selectedFolders.isEmpty()) {
                scannedVideos += driveApi.scanAllAccessibleVideos { label, count ->
                    _scanState.value = _scanState.value.copy(
                        statusText = "$label ($count videos)"
                    )
                }
            } else {
                for (folder in settings.selectedFolders) {
                    _scanState.value = _scanState.value.copy(
                        statusText = "Escaneando carpeta: ${folder.name}..."
                    )
                    scannedVideos += driveApi.scanFolderRecursively(
                        rootFolderId = folder.id,
                        rootFolderName = folder.name
                    ) { currentSub, count ->
                        _scanState.value = _scanState.value.copy(
                            statusText = "Carpeta: $currentSub (${scannedVideos.size + count} videos)"
                        )
                    }
                }
            }

            val uniqueVideos = scannedVideos.distinctBy { it.file.id }
            val existingById = mediaDao.getAllSync().associateBy { it.driveFileId }
            val tmdbKey = settings.tmdbApiKey.trim()

            // Caches during scan so we don't spam TMDB API
            val tvShowCache = mutableMapOf<String, TmdbTvDetail?>()
            val seasonCache = mutableMapOf<Pair<Int, Int>, TmdbSeasonDetail?>()

            val entities = mutableListOf<MediaItemEntity>()
            val total = uniqueVideos.size

            uniqueVideos.forEachIndexed { index, scanned ->
                val file = scanned.file
                val existing = existingById[file.id]
                val width = file.videoMediaMetadata?.width ?: existing?.videoWidth ?: 0
                val height = file.videoMediaMetadata?.height ?: existing?.videoHeight ?: 0
                val durationMs = file.videoMediaMetadata?.durationMillis?.toLongOrNull()
                    ?: existing?.durationMs ?: 0L

                val parsed = MediaFilenameParser.parse(
                    fileName = file.name,
                    folderPath = scanned.folderPath,
                    videoWidth = width,
                    videoHeight = height
                )

                _scanState.value = ScanProgressState(
                    isScanning = true,
                    statusText = if (tmdbKey.isNotBlank()) {
                        "Identificando (${index + 1}/$total): ${parsed.cleanTitle}"
                    } else {
                        "Indexando (${index + 1}/$total): ${parsed.cleanTitle}"
                    },
                    processedCount = index + 1,
                    totalCount = total
                )

                val subsJson = json.encodeToString(scanned.externalSubtitles)

                // Reuse TMDB metadata if already fetched previously
                val entity = if (existing != null &&
                    existing.tmdbId != null &&
                    existing.posterUrl.isNotBlank() &&
                    existing.fileName == file.name
                ) {
                    existing.copy(
                        folderPath = scanned.folderPath,
                        sizeBytes = file.sizeBytes,
                        modifiedTime = file.modifiedTime.orEmpty(),
                        driveThumbnailUrl = file.thumbnailLink.orEmpty(),
                        videoWidth = width,
                        videoHeight = height,
                        durationMs = durationMs,
                        resolutionLabel = parsed.resolutionLabel.ifBlank { existing.resolutionLabel },
                        hdrLabel = parsed.hdrLabel.ifBlank { existing.hdrLabel },
                        codecLabel = parsed.codecLabel.ifBlank { existing.codecLabel },
                        audioLabel = parsed.audioLabel.ifBlank { existing.audioLabel },
                        isRemux = parsed.isRemux || existing.isRemux,
                        is4K = parsed.is4K || existing.is4K,
                        externalSubtitlesJson = subsJson
                    )
                } else if (parsed.isEpisode) {
                    val tvKey = parsed.seriesTitle.lowercase()
                    val tvDetail = if (tmdbKey.isNotBlank()) {
                        tvShowCache.getOrPut(tvKey) {
                            tmdbApi.searchAndGetTvShow(tmdbKey, parsed.seriesTitle, parsed.year)
                        }
                    } else null

                    val seasonDetail = if (tmdbKey.isNotBlank() && tvDetail != null) {
                        seasonCache.getOrPut(tvDetail.id to parsed.seasonNumber) {
                            tmdbApi.getSeasonDetail(tmdbKey, tvDetail.id, parsed.seasonNumber)
                        }
                    } else null

                    val epDetail = seasonDetail?.episodes?.firstOrNull { it.episodeNumber == parsed.episodeNumber }
                    val seriesDisplayTitle = tvDetail?.name?.ifBlank { parsed.seriesTitle } ?: parsed.seriesTitle
                    val epTitle = epDetail?.name?.ifBlank { "Episodio ${parsed.episodeNumber}" }
                        ?: "Episodio ${parsed.episodeNumber}"

                    MediaItemEntity(
                        driveFileId = file.id,
                        fileName = file.name,
                        folderPath = scanned.folderPath,
                        sizeBytes = file.sizeBytes,
                        mimeType = file.mimeType,
                        modifiedTime = file.modifiedTime.orEmpty(),
                        mediaType = "EPISODE",
                        title = "$seriesDisplayTitle · S${parsed.seasonNumber.toString().padStart(2, '0')}E${parsed.episodeNumber.toString().padStart(2, '0')}",
                        seriesTitle = seriesDisplayTitle,
                        seasonNumber = parsed.seasonNumber,
                        episodeNumber = parsed.episodeNumber,
                        episodeTitle = epTitle,
                        year = tvDetail?.firstAirDate?.take(4)?.toIntOrNull() ?: parsed.year,
                        overview = epDetail?.overview?.ifBlank { tvDetail?.overview.orEmpty() }
                            ?: tvDetail?.overview.orEmpty(),
                        genres = tvDetail?.genres?.joinToString(" · ") { it.name }.orEmpty(),
                        rating = epDetail?.voteAverage?.takeIf { it > 0 } ?: tvDetail?.voteAverage ?: 0.0,
                        runtimeMinutes = epDetail?.runtime ?: (durationMs / 60_000L).toInt(),
                        tmdbId = tvDetail?.id,
                        posterUrl = TmdbApi.posterUrl(tvDetail?.posterPath),
                        backdropUrl = TmdbApi.backdropUrl(tvDetail?.backdropPath),
                        stillUrl = TmdbApi.stillUrl(epDetail?.stillPath),
                        driveThumbnailUrl = file.thumbnailLink.orEmpty(),
                        videoWidth = width,
                        videoHeight = height,
                        durationMs = durationMs,
                        resolutionLabel = parsed.resolutionLabel,
                        hdrLabel = parsed.hdrLabel,
                        codecLabel = parsed.codecLabel,
                        audioLabel = parsed.audioLabel,
                        isRemux = parsed.isRemux,
                        is4K = parsed.is4K,
                        playbackPositionMs = existing?.playbackPositionMs ?: 0L,
                        watched = existing?.watched ?: false,
                        lastWatchedAt = existing?.lastWatchedAt ?: 0L,
                        externalSubtitlesJson = subsJson
                    )
                } else {
                    val movieDetail = if (tmdbKey.isNotBlank()) {
                        tmdbApi.searchAndGetMovie(tmdbKey, parsed.cleanTitle, parsed.year)
                    } else null

                    MediaItemEntity(
                        driveFileId = file.id,
                        fileName = file.name,
                        folderPath = scanned.folderPath,
                        sizeBytes = file.sizeBytes,
                        mimeType = file.mimeType,
                        modifiedTime = file.modifiedTime.orEmpty(),
                        mediaType = "MOVIE",
                        title = movieDetail?.title?.ifBlank { parsed.cleanTitle } ?: parsed.cleanTitle,
                        year = movieDetail?.releaseDate?.take(4)?.toIntOrNull() ?: parsed.year,
                        overview = movieDetail?.overview.orEmpty(),
                        genres = movieDetail?.genres?.joinToString(" · ") { it.name }.orEmpty(),
                        rating = movieDetail?.voteAverage ?: 0.0,
                        runtimeMinutes = movieDetail?.runtime ?: (durationMs / 60_000L).toInt(),
                        tmdbId = movieDetail?.id,
                        posterUrl = TmdbApi.posterUrl(movieDetail?.posterPath),
                        backdropUrl = TmdbApi.backdropUrl(movieDetail?.backdropPath),
                        driveThumbnailUrl = file.thumbnailLink.orEmpty(),
                        videoWidth = width,
                        videoHeight = height,
                        durationMs = durationMs,
                        resolutionLabel = parsed.resolutionLabel,
                        hdrLabel = parsed.hdrLabel,
                        codecLabel = parsed.codecLabel,
                        audioLabel = parsed.audioLabel,
                        isRemux = parsed.isRemux,
                        is4K = parsed.is4K,
                        playbackPositionMs = existing?.playbackPositionMs ?: 0L,
                        watched = existing?.watched ?: false,
                        lastWatchedAt = existing?.lastWatchedAt ?: 0L,
                        externalSubtitlesJson = subsJson
                    )
                }

                entities.add(entity)
            }

            if (entities.isNotEmpty()) {
                mediaDao.upsertAll(entities)
                mediaDao.deleteNotIn(entities.map { it.driveFileId })
            } else {
                mediaDao.clearAll()
            }

            settingsStore.updateLastScanTimestamp()
            _scanState.value = ScanProgressState(
                isScanning = false,
                statusText = "Catálogo actualizado: ${entities.size} videos",
                processedCount = entities.size,
                totalCount = entities.size
            )
            entities.size
        }.onFailure { err ->
            _scanState.value = ScanProgressState(
                isScanning = false,
                statusText = "Error al escanear",
                lastError = err.message ?: "Error desconocido"
            )
        }
    }
}
