package com.cinedrive.tv.data.drive

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DriveFileListResponse(
    val nextPageToken: String? = null,
    val files: List<DriveFileDto> = emptyList()
)

@Serializable
data class ShortcutDetailsDto(
    val targetId: String? = null,
    val targetMimeType: String? = null
)

@Serializable
data class DriveFileDto(
    val id: String,
    val name: String,
    val mimeType: String = "",
    val size: String? = null,
    val parents: List<String> = emptyList(),
    val thumbnailLink: String? = null,
    val modifiedTime: String? = null,
    val videoMediaMetadata: VideoMediaMetadataDto? = null,
    val shortcutDetails: ShortcutDetailsDto? = null
) {
    val isShortcut: Boolean
        get() = mimeType == "application/vnd.google-apps.shortcut"

    val effectiveId: String
        get() = if (isShortcut) shortcutDetails?.targetId?.takeIf { it.isNotBlank() } ?: id else id

    val effectiveMimeType: String
        get() = if (isShortcut) shortcutDetails?.targetMimeType?.takeIf { it.isNotBlank() } ?: mimeType else mimeType

    val isFolder: Boolean
        get() = effectiveMimeType == "application/vnd.google-apps.folder"

    val sizeBytes: Long
        get() = size?.toLongOrNull() ?: 0L

    val isVideoFile: Boolean
        get() {
            if (isFolder) return false
            if (effectiveMimeType.startsWith("video/")) return true
            val ext = name.substringAfterLast('.', "").lowercase()
            return ext in VIDEO_EXTENSIONS
        }

    val isSubtitleFile: Boolean
        get() {
            if (isFolder) return false
            val ext = name.substringAfterLast('.', "").lowercase()
            return ext in SUBTITLE_EXTENSIONS
        }

    companion object {
        val VIDEO_EXTENSIONS = setOf("mkv", "mp4", "m4v", "mov", "avi", "webm", "ts", "m2ts", "wmv", "flv")
        val SUBTITLE_EXTENSIONS = setOf("srt", "vtt", "ass", "ssa", "sub")
    }
}

@Serializable
data class VideoMediaMetadataDto(
    val width: Int? = null,
    val height: Int? = null,
    val durationMillis: String? = null
)

@Serializable
data class SharedDrivesResponse(
    val nextPageToken: String? = null,
    val drives: List<SharedDriveDto> = emptyList()
)

@Serializable
data class SharedDriveDto(
    val id: String,
    val name: String
)

@Serializable
data class DriveAboutResponse(
    val user: DriveUserDto? = null
)

@Serializable
data class DriveUserDto(
    val displayName: String? = null,
    val emailAddress: String? = null
)

@Serializable
data class OAuthTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("expires_in") val expiresIn: Long = 3600L,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("token_type") val tokenType: String? = null,
    @SerialName("scope") val scope: String? = null
)

@Serializable
data class ExternalSubtitleRef(
    val fileId: String,
    val fileName: String,
    val language: String,
    val mimeType: String
)

data class ScannedDriveVideo(
    val file: DriveFileDto,
    val folderPath: String,
    val parentFolderName: String,
    val externalSubtitles: List<ExternalSubtitleRef>
)
