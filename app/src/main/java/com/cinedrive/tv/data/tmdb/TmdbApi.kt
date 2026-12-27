package com.cinedrive.tv.data.tmdb

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class TmdbApi {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val BASE_URL = "https://api.themoviedb.org/3"
        const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"
        const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"
        const val STILL_BASE = "https://image.tmdb.org/t/p/w500"

        fun posterUrl(path: String?): String = if (path.isNullOrBlank()) "" else "$POSTER_BASE$path"
        fun backdropUrl(path: String?): String = if (path.isNullOrBlank()) "" else "$BACKDROP_BASE$path"
        fun stillUrl(path: String?): String = if (path.isNullOrBlank()) "" else "$STILL_BASE$path"
    }

    private fun buildRequest(apiKeyOrToken: String, path: String, params: Map<String, String>): Request {
        val trimmedKey = apiKeyOrToken.trim()
        val isBearerToken = trimmedKey.length > 60 && trimmedKey.contains(".")

        val uriBuilder = Uri.parse("$BASE_URL$path").buildUpon()
        if (!isBearerToken) {
            uriBuilder.appendQueryParameter("api_key", trimmedKey)
        }
        params.forEach { (k, v) -> uriBuilder.appendQueryParameter(k, v) }

        val reqBuilder = Request.Builder()
            .url(uriBuilder.build().toString())
            .header("Accept", "application/json")

        if (isBearerToken) {
            reqBuilder.header("Authorization", "Bearer $trimmedKey")
        }

        return reqBuilder.build()
    }

    suspend fun searchAndGetMovie(
        apiKey: String,
        title: String,
        year: Int?,
        language: String = "es-MX"
    ): TmdbMovieDetail? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || title.isBlank()) return@withContext null

        val params = mutableMapOf(
            "query" to title,
            "language" to language,
            "include_adult" to "false"
        )
        if (year != null && year in 1900..2100) {
            params["year"] = year.toString()
        }

        val searchResp = executeGet<TmdbSearchMovieResponse>(apiKey, "/search/movie", params)
        val firstMatch = searchResp?.results?.firstOrNull()
            ?: if (year != null) {
                // Retry without year if strict year failed
                executeGet<TmdbSearchMovieResponse>(
                    apiKey,
                    "/search/movie",
                    mapOf("query" to title, "language" to language, "include_adult" to "false")
                )?.results?.firstOrNull()
            } else null

        val movieId = firstMatch?.id ?: return@withContext null
        val detailEs = executeGet<TmdbMovieDetail>(apiKey, "/movie/$movieId", mapOf("language" to language))
        if (detailEs != null && detailEs.overview.isNotBlank()) return@withContext detailEs

        // Fallback to English overview if Spanish is missing
        val detailEn = executeGet<TmdbMovieDetail>(apiKey, "/movie/$movieId", mapOf("language" to "en-US"))
        if (detailEs != null && detailEn != null) {
            detailEs.copy(
                overview = detailEs.overview.ifBlank { detailEn.overview },
                backdropPath = detailEs.backdropPath ?: detailEn.backdropPath,
                posterPath = detailEs.posterPath ?: detailEn.posterPath
            )
        } else {
            detailEs ?: detailEn
        }
    }

    suspend fun searchAndGetTvShow(
        apiKey: String,
        seriesTitle: String,
        year: Int?,
        language: String = "es-MX"
    ): TmdbTvDetail? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || seriesTitle.isBlank()) return@withContext null

        val params = mutableMapOf(
            "query" to seriesTitle,
            "language" to language,
            "include_adult" to "false"
        )
        if (year != null && year in 1950..2100) {
            params["first_air_date_year"] = year.toString()
        }

        val firstMatch = executeGet<TmdbSearchTvResponse>(apiKey, "/search/tv", params)?.results?.firstOrNull()
            ?: executeGet<TmdbSearchTvResponse>(
                apiKey,
                "/search/tv",
                mapOf("query" to seriesTitle, "language" to language)
            )?.results?.firstOrNull()

        val tvId = firstMatch?.id ?: return@withContext null
        val detailEs = executeGet<TmdbTvDetail>(apiKey, "/tv/$tvId", mapOf("language" to language))
        if (detailEs != null && detailEs.overview.isNotBlank()) return@withContext detailEs

        val detailEn = executeGet<TmdbTvDetail>(apiKey, "/tv/$tvId", mapOf("language" to "en-US"))
        if (detailEs != null && detailEn != null) {
            detailEs.copy(
                overview = detailEs.overview.ifBlank { detailEn.overview },
                backdropPath = detailEs.backdropPath ?: detailEn.backdropPath,
                posterPath = detailEs.posterPath ?: detailEn.posterPath
            )
        } else {
            detailEs ?: detailEn
        }
    }

    suspend fun getSeasonDetail(
        apiKey: String,
        tvId: Int,
        seasonNumber: Int,
        language: String = "es-MX"
    ): TmdbSeasonDetail? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext null
        executeGet<TmdbSeasonDetail>(apiKey, "/tv/$tvId/season/$seasonNumber", mapOf("language" to language))
            ?: executeGet<TmdbSeasonDetail>(apiKey, "/tv/$tvId/season/$seasonNumber", mapOf("language" to "en-US"))
    }

    private inline fun <reified T> executeGet(apiKey: String, path: String, params: Map<String, String>): T? {
        return runCatching {
            val req = buildRequest(apiKey, path, params)
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                json.decodeFromString<T>(body)
            }
        }.getOrNull()
    }
}
