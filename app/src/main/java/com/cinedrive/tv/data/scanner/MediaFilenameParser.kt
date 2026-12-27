package com.cinedrive.tv.data.scanner

data class ParsedMediaInfo(
    val isEpisode: Boolean,
    val cleanTitle: String,
    val seriesTitle: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val year: Int? = null,
    val resolutionLabel: String = "",
    val hdrLabel: String = "",
    val codecLabel: String = "",
    val audioLabel: String = "",
    val isRemux: Boolean = false,
    val is4K: Boolean = false
)

object MediaFilenameParser {

    private val EPISODE_REGEX_SXXEXX = Regex("""(?i)\bS(\d{1,2})\s*[.\-_ ]?\s*E(\d{1,3})\b""")
    private val EPISODE_REGEX_1X01 = Regex("""(?i)\b(\d{1,2})x(\d{2,3})\b""")
    private val SEASON_FOLDER_REGEX = Regex("""(?i)(?:Season|Temporada|Temp|S)\s*[.\-_ ]?(\d{1,2})\b""")
    private val EPISODE_ONLY_REGEX = Regex("""(?i)\b(?:E|Ep|Episode|Cap|Capitulo)\s*[.\-_ ]?(\d{1,3})\b""")
    private val YEAR_REGEX = Regex("""(?<!\d)(19\d{2}|20[0-3]\d)(?!\d)""")

    private val NOISE_CUT_REGEX = Regex(
        """(?i)\b(2160p|1080p|720p|480p|4k|uhd|bluray|blu-ray|bdrip|brrip|web-?dl|webrip|remux|hdr10\+?|hdr|dv|dovi|dolby\.?vision|hevc|x265|h\.?265|x264|h\.?264|av1|vp9|10bit|8bit|atmos|truehd|dts-?hd|dts|ddp5\.?1|eac3|ac3|aac|multi|dual|latino|spanish|castellano|subtitulado|proper|repack|extended|directors\.?cut|imax)\b.*"""
    )

    fun parse(
        fileName: String,
        folderPath: String = "",
        videoWidth: Int = 0,
        videoHeight: Int = 0
    ): ParsedMediaInfo {
        val baseName = fileName.substringBeforeLast('.')
        val upper = baseName.uppercase()

        // 1. Technical specs from filename + Drive videoMediaMetadata
        val is4KFromMeta = videoWidth >= 3000 || videoHeight >= 1600
        val is1080FromMeta = !is4KFromMeta && (videoWidth >= 1800 || videoHeight >= 950)
        val is720FromMeta = !is4KFromMeta && !is1080FromMeta && (videoWidth >= 1200 || videoHeight >= 650)

        val resolutionLabel = when {
            is4KFromMeta || upper.contains("2160P") || upper.contains("4K") || upper.contains("UHD") -> "4K UHD"
            is1080FromMeta || upper.contains("1080P") -> "1080p"
            is720FromMeta || upper.contains("720P") -> "720p"
            else -> ""
        }
        val is4K = resolutionLabel == "4K UHD"

        val hdrLabel = when {
            Regex("""(?i)\b(DV|DOVI|DOLBY[.\-_ ]?VISION)\b""").containsMatchIn(baseName) -> "Dolby Vision"
            Regex("""(?i)\bHDR10\+""").containsMatchIn(baseName) -> "HDR10+"
            Regex("""(?i)\bHDR10\b""").containsMatchIn(baseName) -> "HDR10"
            Regex("""(?i)\bHDR\b""").containsMatchIn(baseName) -> "HDR"
            else -> ""
        }

        val codecLabel = when {
            Regex("""(?i)\b(HEVC|X265|H\.?265)\b""").containsMatchIn(baseName) -> "HEVC"
            Regex("""(?i)\bAV1\b""").containsMatchIn(baseName) -> "AV1"
            Regex("""(?i)\b(X264|H\.?264|AVC)\b""").containsMatchIn(baseName) -> "H.264"
            Regex("""(?i)\bVP9\b""").containsMatchIn(baseName) -> "VP9"
            else -> ""
        }

        val audioLabel = when {
            Regex("""(?i)\bATMOS\b""").containsMatchIn(baseName) -> "Atmos"
            Regex("""(?i)\bTRUEHD\b""").containsMatchIn(baseName) -> "TrueHD"
            Regex("""(?i)\bDTS[.\-_ ]?HD\b""").containsMatchIn(baseName) -> "DTS-HD"
            Regex("""(?i)\bDTS\b""").containsMatchIn(baseName) -> "DTS"
            Regex("""(?i)\b(EAC3|DDP\d|DD\+)\b""").containsMatchIn(baseName) -> "DD+"
            Regex("""(?i)\bAC3\b""").containsMatchIn(baseName) -> "AC3"
            else -> ""
        }

        val isRemux = Regex("""(?i)\bREMUX\b""").containsMatchIn(baseName)

        // 2. Check if TV Episode (S01E02 / 1x02 / Season folder + Ep)
        val sxxExx = EPISODE_REGEX_SXXEXX.find(baseName)
        val oneX = if (sxxExx == null) EPISODE_REGEX_1X01.find(baseName) else null

        if (sxxExx != null || oneX != null) {
            val match = sxxExx ?: oneX!!
            val season = match.groupValues[1].toIntOrNull() ?: 1
            val episode = match.groupValues[2].toIntOrNull() ?: 1
            val beforeMatch = baseName.substring(0, match.range.first)

            var rawSeries = cleanNameText(beforeMatch)
            if (rawSeries.isBlank()) {
                rawSeries = inferSeriesFromFolderPath(folderPath)
            }
            val year = extractYear(rawSeries) ?: extractYear(folderPath)
            val finalSeries = stripYearFromTitle(rawSeries).ifBlank { "Serie sin título" }

            return ParsedMediaInfo(
                isEpisode = true,
                cleanTitle = "$finalSeries S${season.toString().padStart(2, '0')}E${episode.toString().padStart(2, '0')}",
                seriesTitle = finalSeries,
                seasonNumber = season,
                episodeNumber = episode,
                year = year,
                resolutionLabel = resolutionLabel,
                hdrLabel = hdrLabel,
                codecLabel = codecLabel,
                audioLabel = audioLabel,
                isRemux = isRemux,
                is4K = is4K
            )
        }

        // Check folder-based season detection
        val seasonFolderMatch = SEASON_FOLDER_REGEX.find(folderPath)
        val epOnlyMatch = if (seasonFolderMatch != null) EPISODE_ONLY_REGEX.find(baseName) else null
        if (seasonFolderMatch != null && epOnlyMatch != null) {
            val season = seasonFolderMatch.groupValues[1].toIntOrNull() ?: 1
            val episode = epOnlyMatch.groupValues[1].toIntOrNull() ?: 1
            val series = inferSeriesFromFolderPath(folderPath).ifBlank { cleanNameText(baseName) }
            val finalSeries = stripYearFromTitle(series).ifBlank { "Serie sin título" }
            return ParsedMediaInfo(
                isEpisode = true,
                cleanTitle = "$finalSeries S${season.toString().padStart(2, '0')}E${episode.toString().padStart(2, '0')}",
                seriesTitle = finalSeries,
                seasonNumber = season,
                episodeNumber = episode,
                year = extractYear(folderPath),
                resolutionLabel = resolutionLabel,
                hdrLabel = hdrLabel,
                codecLabel = codecLabel,
                audioLabel = audioLabel,
                isRemux = isRemux,
                is4K = is4K
            )
        }

        // 3. Otherwise Movie
        val yearMatch = YEAR_REGEX.findAll(baseName).lastOrNull { m ->
            // Ignore "2160" or resolution digits
            m.value != "2160" && m.value != "1080"
        }
        val year = yearMatch?.groupValues?.get(1)?.toIntOrNull()
        val beforeYear = if (yearMatch != null && yearMatch.range.first > 1) {
            baseName.substring(0, yearMatch.range.first)
        } else {
            baseName
        }

        val stripped = NOISE_CUT_REGEX.replace(beforeYear, "")
        val cleanMovieTitle = cleanNameText(stripped).ifBlank { cleanNameText(baseName) }.ifBlank { baseName }

        return ParsedMediaInfo(
            isEpisode = false,
            cleanTitle = cleanMovieTitle,
            year = year,
            resolutionLabel = resolutionLabel,
            hdrLabel = hdrLabel,
            codecLabel = codecLabel,
            audioLabel = audioLabel,
            isRemux = isRemux,
            is4K = is4K
        )
    }

    private fun inferSeriesFromFolderPath(folderPath: String): String {
        val parts = folderPath.split('/').map { it.trim() }.filter { it.isNotBlank() }
        for (part in parts.reversed()) {
            if (part.equals("Google Drive", ignoreCase = true) ||
                part.equals("Mi unidad", ignoreCase = true) ||
                part.equals("Series", ignoreCase = true) ||
                part.equals("TV Shows", ignoreCase = true) ||
                SEASON_FOLDER_REGEX.matches(part)
            ) {
                continue
            }
            val cleaned = cleanNameText(NOISE_CUT_REGEX.replace(part, ""))
            if (cleaned.isNotBlank()) return cleaned
        }
        return ""
    }

    private fun extractYear(text: String): Int? =
        YEAR_REGEX.findAll(text).lastOrNull { it.value != "2160" && it.value != "1080" }
            ?.groupValues?.get(1)?.toIntOrNull()

    private fun stripYearFromTitle(text: String): String {
        val withoutParens = text.replace(Regex("""\(\s*(19|20)\d{2}\s*\)"""), "")
        return withoutParens.replace(Regex("""\b(19|20)\d{2}\b"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun cleanNameText(raw: String): String {
        return raw
            .replace(Regex("""\[[^\]]*]"""), " ")
            .replace('.', ' ')
            .replace('_', ' ')
            .replace(Regex("""\s*-\s*$"""), "")
            .replace(Regex("""\(\s*\)$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', '(', '[', '.')
    }
}
