package com.cinedrive.tv.data.drive

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import java.util.concurrent.TimeUnit

class GoogleDriveApi(
    private val authManager: GoogleAuthManager
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val authInterceptor = Interceptor { chain ->
        val token = authManager.getValidAccessTokenBlocking(false)
        val req = if (!token.isNullOrBlank()) {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }
        chain.proceed(req)
    }

    private val tokenAuthenticator = object : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            if (responseCount(response) >= 2) return null
            val newToken = authManager.getValidAccessTokenBlocking(forceRefresh = true) ?: return null
            return response.request.newBuilder()
                .header("Authorization", "Bearer $newToken")
                .build()
        }

        private fun responseCount(response: Response): Int {
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            return count
        }
    }

    val apiClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .authenticator(tokenAuthenticator)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    /**
     * Dedicated OkHttp client tuned for long-running 4K Range requests in Media3 ExoPlayer.
     * Automatically refreshes expired Google OAuth access tokens mid-movie on HTTP 401.
     */
    val streamingClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .authenticator(tokenAuthenticator)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    companion object {
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_DRIVES_URL = "https://www.googleapis.com/drive/v3/drives"
        private const val FILE_FIELDS =
            "nextPageToken,files(id,name,mimeType,size,parents,thumbnailLink,modifiedTime,videoMediaMetadata,shortcutDetails(targetId,targetMimeType))"

        fun getStreamUrl(fileId: String): String =
            "$DRIVE_FILES_URL/$fileId?alt=media&supportsAllDrives=true&acknowledgeAbuse=true"

        fun subtitleMimeType(fileName: String): String {
            return when (fileName.substringAfterLast('.', "").lowercase()) {
                "srt" -> "application/x-subrip"
                "vtt" -> "text/vtt"
                "ass", "ssa" -> "text/x-ssa"
                else -> "application/x-subrip"
            }
        }

        fun detectSubtitleLanguage(videoBaseName: String, subtitleFileName: String): String {
            val subNoExt = subtitleFileName.substringBeforeLast('.')
            val suffix = subNoExt.removePrefix(videoBaseName).trim('.', ' ', '-', '_')
            if (suffix.isBlank()) return "Externo"
            return when (suffix.lowercase()) {
                "es", "spa", "esp", "es-es", "es-mx", "es-419", "lat", "latino", "spanish", "espanol", "español" -> "Español"
                "en", "eng", "en-us", "en-gb", "english" -> "Inglés"
                "pt", "por", "pt-br", "portuguese" -> "Portugués"
                "fr", "fre", "fra", "french" -> "Francés"
                "ja", "jpn", "japanese" -> "Japonés"
                else -> suffix.uppercase().take(12)
            }
        }
    }

    suspend fun listSharedDrives(): List<SharedDriveDto> = withContext(Dispatchers.IO) {
        val result = mutableListOf<SharedDriveDto>()
        var pageToken: String? = null
        do {
            val urlBuilder = Uri.parse(DRIVE_DRIVES_URL).buildUpon()
                .appendQueryParameter("pageSize", "100")
            if (pageToken != null) urlBuilder.appendQueryParameter("pageToken", pageToken)

            val req = Request.Builder().url(urlBuilder.build().toString()).get().build()
            apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext result
                val body = resp.body?.string().orEmpty()
                val parsed = json.decodeFromString<SharedDrivesResponse>(body)
                result.addAll(parsed.drives)
                pageToken = parsed.nextPageToken
            }
        } while (!pageToken.isNullOrBlank())
        result
    }

    suspend fun listFolderContents(
        folderId: String = "root",
        foldersOnly: Boolean = false
    ): List<DriveFileDto> = withContext(Dispatchers.IO) {
        val query = if (folderId == "sharedWithMe") {
            buildString {
                append("sharedWithMe = true and trashed = false")
                if (foldersOnly) {
                    append(" and mimeType = 'application/vnd.google-apps.folder'")
                }
            }
        } else {
            buildString {
                append("'$folderId' in parents and trashed = false")
                if (foldersOnly) {
                    append(" and (mimeType = 'application/vnd.google-apps.folder' or mimeType = 'application/vnd.google-apps.shortcut')")
                }
            }
        }
        val items = queryFiles(query, orderBy = "folder,name")
        if (foldersOnly) items.filter { it.isFolder } else items
    }

    suspend fun listSharedWithMe(): List<DriveFileDto> = listFolderContents("sharedWithMe")

    suspend fun listSubfolders(parentId: String = "root"): List<DriveFileDto> =
        listFolderContents(parentId, foldersOnly = true)

    suspend fun scanFolderRecursively(
        rootFolderId: String,
        rootFolderName: String,
        onProgress: (folderName: String, videosFound: Int) -> Unit = { _, _ -> }
    ): List<ScannedDriveVideo> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<ScannedDriveVideo>()
        val queue = ArrayDeque<Pair<String, String>>()
        val visited = HashSet<String>()
        queue.addLast(rootFolderId to rootFolderName)

        while (queue.isNotEmpty()) {
            val (currentId, currentPath) = queue.removeFirst()
            if (!visited.add(currentId)) continue

            val parentFolderName = currentPath.substringAfterLast('/', currentPath)
            onProgress(parentFolderName, collected.size)

            val children = runCatching {
                if (currentId == "sharedWithMe") {
                    listSharedWithMe()
                } else {
                    queryFiles("'$currentId' in parents and trashed = false", orderBy = "folder,name")
                }
            }.getOrDefault(emptyList())

            val subtitlesInFolder = children.filter { it.isSubtitleFile }
            val videosInFolder = children.filter { it.isVideoFile }
            val subFolders = children.filter { it.isFolder }

            for (video in videosInFolder) {
                val matchedSubs = matchSubtitlesForVideo(video, subtitlesInFolder)
                collected.add(
                    ScannedDriveVideo(
                        file = video,
                        folderPath = currentPath,
                        parentFolderName = parentFolderName,
                        externalSubtitles = matchedSubs
                    )
                )
            }

            for (folder in subFolders) {
                val nextPath = if (currentPath.isBlank()) folder.name else "$currentPath/${folder.name}"
                queue.addLast(folder.effectiveId to nextPath)
            }
        }

        collected
    }

    suspend fun scanAllAccessibleVideos(
        onProgress: (folderName: String, videosFound: Int) -> Unit = { _, _ -> }
    ): List<ScannedDriveVideo> = withContext(Dispatchers.IO) {
        val collected = LinkedHashMap<String, ScannedDriveVideo>()

        // 1. Scan all directly accessible videos (My Drive + Shared Drives + already-indexed shared files)
        // Uses valid Google Drive API v3 query terms (name contains '.mkv' instead of invalid fileExtension)
        onProgress("Buscando videos en Mi unidad y compartidos...", 0)
        val allVideos = queryFiles(
            query = "trashed = false and (mimeType contains 'video/' or name contains '.mkv' or name contains '.mp4' or name contains '.mov' or name contains '.m4v' or name contains '.avi' or name contains '.ts' or name contains '.webm')",
            orderBy = "modifiedTime desc"
        ).filter { it.isVideoFile }

        onProgress("Buscando subtítulos externos...", allVideos.size)
        val allSubtitles = runCatching {
            queryFiles(
                query = "trashed = false and (name contains '.srt' or name contains '.vtt' or name contains '.ass' or name contains '.ssa')"
            )
        }.getOrDefault(emptyList()).filter { it.isSubtitleFile }

        val subsByParent = allSubtitles.groupBy { it.parents.firstOrNull().orEmpty() }

        for (video in allVideos) {
            val parentId = video.parents.firstOrNull().orEmpty()
            val folderSubs = subsByParent[parentId].orEmpty()
            val resolvedFile = if (video.isShortcut) video.copy(id = video.effectiveId, mimeType = video.effectiveMimeType) else video
            collected[resolvedFile.id] = ScannedDriveVideo(
                file = resolvedFile,
                folderPath = "Google Drive",
                parentFolderName = "Google Drive",
                externalSubtitles = matchSubtitlesForVideo(resolvedFile, folderSubs)
            )
        }

        // 2. Explicitly walk "Compartidos conmigo" (sharedWithMe = true) folders recursively
        // so shared 4K movie/series folders appear immediately WITHOUT copying files to My Drive,
        // and preserve full folder hierarchy (e.g. Series/Season 01/) for accurate TMDB series grouping!
        onProgress("Escaneando carpetas en Compartidos conmigo...", collected.size)
        val sharedRootItems = runCatching { listSharedWithMe() }.getOrDefault(emptyList())
        for (item in sharedRootItems) {
            if (item.isFolder) {
                val nested = scanFolderRecursively(
                    rootFolderId = item.effectiveId,
                    rootFolderName = "Compartidos/${item.name}",
                    onProgress = { sub, count ->
                        onProgress("Compartido: $sub (${collected.size + count} videos)", collected.size + count)
                    }
                )
                for (v in nested) {
                    val resolvedFile = if (v.file.isShortcut) v.file.copy(id = v.file.effectiveId, mimeType = v.file.effectiveMimeType) else v.file
                    collected[resolvedFile.id] = v.copy(file = resolvedFile)
                }
            } else if (item.isVideoFile) {
                val resolvedFile = if (item.isShortcut) item.copy(id = item.effectiveId, mimeType = item.effectiveMimeType) else item
                if (resolvedFile.id !in collected) {
                    collected[resolvedFile.id] = ScannedDriveVideo(
                        file = resolvedFile,
                        folderPath = "Compartidos conmigo",
                        parentFolderName = "Compartidos conmigo",
                        externalSubtitles = emptyList()
                    )
                }
            }
        }

        collected.values.toList()
    }

    suspend fun findExternalSubtitlesInFolder(
        parentFolderId: String,
        videoFile: DriveFileDto
    ): List<ExternalSubtitleRef> = withContext(Dispatchers.IO) {
        if (parentFolderId.isBlank()) return@withContext emptyList()
        val files = runCatching {
            queryFiles("'$parentFolderId' in parents and trashed = false")
        }.getOrDefault(emptyList())
        matchSubtitlesForVideo(videoFile, files.filter { it.isSubtitleFile })
    }

    private fun matchSubtitlesForVideo(
        video: DriveFileDto,
        subtitlesInFolder: List<DriveFileDto>
    ): List<ExternalSubtitleRef> {
        if (subtitlesInFolder.isEmpty()) return emptyList()
        val videoBase = video.name.substringBeforeLast('.').lowercase()

        return subtitlesInFolder.filter { sub ->
            val subBase = sub.name.substringBeforeLast('.').lowercase()
            subBase == videoBase || subBase.startsWith("$videoBase.") || subBase.startsWith("${videoBase}_") || subBase.startsWith("$videoBase ")
        }.map { sub ->
            ExternalSubtitleRef(
                fileId = sub.id,
                fileName = sub.name,
                language = detectSubtitleLanguage(video.name.substringBeforeLast('.'), sub.name),
                mimeType = subtitleMimeType(sub.name)
            )
        }
    }

    private fun queryFiles(query: String, orderBy: String? = null): List<DriveFileDto> {
        val result = mutableListOf<DriveFileDto>()
        var pageToken: String? = null

        do {
            val urlBuilder = Uri.parse(DRIVE_FILES_URL).buildUpon()
                .appendQueryParameter("q", query)
                .appendQueryParameter("fields", FILE_FIELDS)
                .appendQueryParameter("pageSize", "1000")
                .appendQueryParameter("supportsAllDrives", "true")
                .appendQueryParameter("includeItemsFromAllDrives", "true")

            if (!orderBy.isNullOrBlank()) {
                urlBuilder.appendQueryParameter("orderBy", orderBy)
            }
            if (!pageToken.isNullOrBlank()) {
                urlBuilder.appendQueryParameter("pageToken", pageToken)
            }

            val req = Request.Builder().url(urlBuilder.build().toString()).get().build()
            apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    throw IOException("Google Drive API (${resp.code}): $err")
                }
                val body = resp.body?.string().orEmpty()
                val parsed = json.decodeFromString<DriveFileListResponse>(body)
                result.addAll(parsed.files)
                pageToken = parsed.nextPageToken
            }
        } while (!pageToken.isNullOrBlank())

        return result
    }
}
