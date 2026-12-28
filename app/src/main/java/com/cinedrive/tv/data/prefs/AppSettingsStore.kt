package com.cinedrive.tv.data.prefs

import android.content.Context
import com.cinedrive.tv.BuildConfig
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cinedrive_settings")

@Serializable
data class DriveFolderConfig(
    val id: String,
    val name: String,
    val isSharedDrive: Boolean = false
)

enum class BufferProfile(val label: String, val description: String, val minBufferMs: Int, val maxBufferMs: Int, val targetBytesMb: Int) {
    STANDARD("Estándar (1080p / Wi-Fi)", "Buffer 15-40s · ~32 MB RAM", 15_000, 40_000, 32),
    HIGH_4K("4K HDR (Recomendado)", "Buffer 20-60s · ~64 MB RAM", 20_000, 60_000, 64),
    ULTRA_REMUX("4K Remux Alto Bitrate", "Buffer 30-90s · ~96 MB RAM", 30_000, 90_000, 96)
}

data class AppSettings(
    val clientId: String = BuildConfig.DEFAULT_GOOGLE_CLIENT_ID,
    val clientSecret: String = BuildConfig.DEFAULT_GOOGLE_CLIENT_SECRET,
    val accessToken: String = "",
    val refreshToken: String = "",
    val tokenExpiryMs: Long = 0L,
    val accountEmail: String = "",
    val tmdbApiKey: String = BuildConfig.DEFAULT_TMDB_API_KEY,
    val selectedFolders: List<DriveFolderConfig> = emptyList(),
    val bufferProfile: BufferProfile = BufferProfile.HIGH_4K,
    val subtitleFontScale: Float = 1.0f,
    val lastScanTimestamp: Long = 0L
) {
    val isDriveConnected: Boolean
        get() = refreshToken.isNotBlank() || (accessToken.isNotBlank() && System.currentTimeMillis() < tokenExpiryMs)
}

class AppSettingsStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val CLIENT_ID = stringPreferencesKey("client_id")
        val CLIENT_SECRET = stringPreferencesKey("client_secret")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val TOKEN_EXPIRY_MS = longPreferencesKey("token_expiry_ms")
        val ACCOUNT_EMAIL = stringPreferencesKey("account_email")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
        val SELECTED_FOLDERS = stringPreferencesKey("selected_folders_json")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val SUBTITLE_FONT_SCALE = floatPreferencesKey("subtitle_font_scale")
        val LAST_SCAN_TS = longPreferencesKey("last_scan_ts")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val foldersJson = prefs[Keys.SELECTED_FOLDERS].orEmpty()
        val folders = if (foldersJson.isNotBlank()) {
            runCatching { json.decodeFromString<List<DriveFolderConfig>>(foldersJson) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val profileName = prefs[Keys.BUFFER_PROFILE] ?: BufferProfile.HIGH_4K.name
        val profile = runCatching { BufferProfile.valueOf(profileName) }.getOrDefault(BufferProfile.HIGH_4K)

        AppSettings(
            clientId = prefs[Keys.CLIENT_ID].orEmpty().ifBlank { BuildConfig.DEFAULT_GOOGLE_CLIENT_ID },
            clientSecret = prefs[Keys.CLIENT_SECRET].orEmpty().ifBlank { BuildConfig.DEFAULT_GOOGLE_CLIENT_SECRET },
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            tokenExpiryMs = prefs[Keys.TOKEN_EXPIRY_MS] ?: 0L,
            accountEmail = prefs[Keys.ACCOUNT_EMAIL].orEmpty(),
            tmdbApiKey = prefs[Keys.TMDB_API_KEY].orEmpty().ifBlank { BuildConfig.DEFAULT_TMDB_API_KEY },
            selectedFolders = folders,
            bufferProfile = profile,
            subtitleFontScale = prefs[Keys.SUBTITLE_FONT_SCALE] ?: 1.0f,
            lastScanTimestamp = prefs[Keys.LAST_SCAN_TS] ?: 0L
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun saveOAuthClient(clientId: String, clientSecret: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLIENT_ID] = clientId.trim()
            prefs[Keys.CLIENT_SECRET] = clientSecret.trim()
        }
    }

    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String? = null,
        expiresInSeconds: Long,
        accountEmail: String? = null
    ) {
        val expiryMs = System.currentTimeMillis() + (expiresInSeconds * 1000L)
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            if (!refreshToken.isNullOrBlank()) {
                prefs[Keys.REFRESH_TOKEN] = refreshToken
            }
            prefs[Keys.TOKEN_EXPIRY_MS] = expiryMs
            if (!accountEmail.isNullOrBlank()) {
                prefs[Keys.ACCOUNT_EMAIL] = accountEmail
            }
        }
    }

    suspend fun saveManualCredentials(
        clientId: String,
        clientSecret: String,
        refreshToken: String,
        accessToken: String = ""
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLIENT_ID] = clientId.trim()
            prefs[Keys.CLIENT_SECRET] = clientSecret.trim()
            prefs[Keys.REFRESH_TOKEN] = refreshToken.trim()
            if (accessToken.isNotBlank()) {
                prefs[Keys.ACCESS_TOKEN] = accessToken.trim()
                prefs[Keys.TOKEN_EXPIRY_MS] = System.currentTimeMillis() + 3500_000L
            } else {
                prefs[Keys.ACCESS_TOKEN] = ""
                prefs[Keys.TOKEN_EXPIRY_MS] = 0L
            }
        }
    }

    suspend fun clearDriveAuth() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = ""
            prefs[Keys.REFRESH_TOKEN] = ""
            prefs[Keys.TOKEN_EXPIRY_MS] = 0L
            prefs[Keys.ACCOUNT_EMAIL] = ""
        }
    }

    suspend fun saveTmdbApiKey(apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TMDB_API_KEY] = apiKey.trim()
        }
    }

    suspend fun saveSelectedFolders(folders: List<DriveFolderConfig>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_FOLDERS] = json.encodeToString(folders)
        }
    }

    suspend fun toggleFolder(folder: DriveFolderConfig) {
        val current = getSettings().selectedFolders.toMutableList()
        val idx = current.indexOfFirst { it.id == folder.id }
        if (idx >= 0) {
            current.removeAt(idx)
        } else {
            current.add(folder)
        }
        saveSelectedFolders(current)
    }

    suspend fun saveBufferProfile(profile: BufferProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUFFER_PROFILE] = profile.name
        }
    }

    suspend fun saveSubtitleFontScale(scale: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SUBTITLE_FONT_SCALE] = scale.coerceIn(0.75f, 1.75f)
        }
    }

    suspend fun updateLastScanTimestamp(ts: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SCAN_TS] = ts
        }
    }
}
