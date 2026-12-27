package com.cinedrive.tv.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.cinedrive.tv.data.drive.ExternalSubtitleRef
import kotlinx.serialization.json.Json

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey
    val driveFileId: String,
    val fileName: String,
    val folderPath: String,
    val sizeBytes: Long = 0L,
    val mimeType: String = "",
    val modifiedTime: String = "",

    // "MOVIE" or "EPISODE"
    val mediaType: String = "MOVIE",
    val title: String,
    val seriesTitle: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val episodeTitle: String = "",

    val year: Int? = null,
    val overview: String = "",
    val genres: String = "",
    val rating: Double = 0.0,
    val runtimeMinutes: Int = 0,
    val tmdbId: Int? = null,

    val posterUrl: String = "",
    val backdropUrl: String = "",
    val stillUrl: String = "",
    val driveThumbnailUrl: String = "",

    // Technical video specs
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val durationMs: Long = 0L,
    val resolutionLabel: String = "",
    val hdrLabel: String = "",
    val codecLabel: String = "",
    val audioLabel: String = "",
    val isRemux: Boolean = false,
    val is4K: Boolean = false,

    // Playback state
    val playbackPositionMs: Long = 0L,
    val watched: Boolean = false,
    val lastWatchedAt: Long = 0L,

    // Serialized List<ExternalSubtitleRef>
    val externalSubtitlesJson: String = "[]"
) {
    val isMovie: Boolean get() = mediaType == "MOVIE"
    val isEpisode: Boolean get() = mediaType == "EPISODE"

    val bestPosterUrl: String
        get() = posterUrl.ifBlank { driveThumbnailUrl }

    val bestBackdropUrl: String
        get() = backdropUrl.ifBlank { stillUrl.ifBlank { posterUrl.ifBlank { driveThumbnailUrl } } }

    val progressFraction: Float
        get() {
            if (durationMs <= 0L || playbackPositionMs <= 0L) return 0f
            return (playbackPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        }

    val technicalBadges: List<String>
        get() = buildList {
            if (resolutionLabel.isNotBlank()) add(resolutionLabel)
            if (hdrLabel.isNotBlank()) add(hdrLabel)
            if (codecLabel.isNotBlank()) add(codecLabel)
            if (audioLabel.isNotBlank()) add(audioLabel)
            if (isRemux) add("REMUX")
        }

    fun parsedExternalSubtitles(): List<ExternalSubtitleRef> {
        if (externalSubtitlesJson.isBlank() || externalSubtitlesJson == "[]") return emptyList()
        return runCatching {
            Json.decodeFromString<List<ExternalSubtitleRef>>(externalSubtitlesJson)
        }.getOrDefault(emptyList())
    }

    fun formattedFileSize(): String {
        if (sizeBytes <= 0L) return ""
        val gb = sizeBytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format("%.1f GB", gb)
        } else {
            val mb = sizeBytes / (1024.0 * 1024.0)
            String.format("%.0f MB", mb)
        }
    }
}
