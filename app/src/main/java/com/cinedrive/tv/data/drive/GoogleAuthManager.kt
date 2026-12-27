package com.cinedrive.tv.data.drive

import android.net.Uri
import android.util.Base64
import com.cinedrive.tv.data.prefs.AppSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class GoogleAuthManager(
    private val settingsStore: AppSettingsStore
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val refreshMutex = Mutex()

    private val authClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedAccessToken: String = ""

    @Volatile
    private var cachedExpiryMs: Long = 0L

    @Volatile
    var currentCodeVerifier: String = generateCodeVerifier()
        private set

    companion object {
        const val LOOPBACK_REDIRECT_URI = "http://127.0.0.1:8765/oauth/callback"
        private const val AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
        private const val TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
        private const val SCOPES = "https://www.googleapis.com/auth/drive.readonly"
        private const val REFRESH_MARGIN_MS = 120_000L
    }

    fun buildAuthorizationUrl(clientId: String, redirectUri: String = LOOPBACK_REDIRECT_URI): String {
        val verifier = generateCodeVerifier()
        currentCodeVerifier = verifier
        val challenge = generateCodeChallenge(verifier)

        return Uri.parse(AUTH_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", clientId.trim())
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", SCOPES)
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("prompt", "consent")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()
            .toString()
    }

    fun extractCodeFromInput(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            val uri = Uri.parse(trimmed)
            return uri.getQueryParameter("code")?.trim().orEmpty()
        }
        return trimmed
    }

    suspend fun exchangeAuthorizationCode(
        clientId: String,
        clientSecret: String,
        rawCodeOrUrl: String,
        redirectUri: String = LOOPBACK_REDIRECT_URI
    ): Result<OAuthTokenResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val code = extractCodeFromInput(rawCodeOrUrl)
            require(code.isNotBlank()) { "Código de autorización vacío o inválido" }

            val formBuilder = FormBody.Builder()
                .add("code", code)
                .add("client_id", clientId.trim())
                .add("redirect_uri", redirectUri)
                .add("grant_type", "authorization_code")
                .add("code_verifier", currentCodeVerifier)

            if (clientSecret.isNotBlank()) {
                formBuilder.add("client_secret", clientSecret.trim())
            }

            val request = Request.Builder()
                .url(TOKEN_ENDPOINT)
                .post(formBuilder.build())
                .build()

            authClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Error OAuth (${response.code}): $body")
                }
                val tokenResp = json.decodeFromString<OAuthTokenResponse>(body)
                settingsStore.saveOAuthClient(clientId, clientSecret)
                val email = fetchDriveUserEmail(tokenResp.accessToken)
                settingsStore.saveTokens(
                    accessToken = tokenResp.accessToken,
                    refreshToken = tokenResp.refreshToken,
                    expiresInSeconds = tokenResp.expiresIn,
                    accountEmail = email
                )
                cachedAccessToken = tokenResp.accessToken
                cachedExpiryMs = System.currentTimeMillis() + tokenResp.expiresIn * 1000L
                tokenResp
            }
        }
    }

    suspend fun connectWithRefreshToken(
        clientId: String,
        clientSecret: String,
        refreshToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            settingsStore.saveManualCredentials(clientId, clientSecret, refreshToken)
            cachedAccessToken = ""
            cachedExpiryMs = 0L
            val token = getValidAccessToken(forceRefresh = true)
                ?: throw IllegalStateException("No se pudo obtener Access Token con las credenciales ingresadas")
            val email = fetchDriveUserEmail(token)
            if (!email.isNullOrBlank()) {
                val settings = settingsStore.getSettings()
                val remainingSec = ((settings.tokenExpiryMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(60L)
                settingsStore.saveTokens(token, refreshToken, remainingSec, email)
            }
            email ?: "Google Drive conectado"
        }
    }

    suspend fun getValidAccessToken(forceRefresh: Boolean = false): String? {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedAccessToken.isNotBlank() && now + REFRESH_MARGIN_MS < cachedExpiryMs) {
            return cachedAccessToken
        }

        return refreshMutex.withLock {
            val nowLocked = System.currentTimeMillis()
            if (!forceRefresh && cachedAccessToken.isNotBlank() && nowLocked + REFRESH_MARGIN_MS < cachedExpiryMs) {
                return@withLock cachedAccessToken
            }

            val settings = settingsStore.getSettings()
            if (!forceRefresh && settings.accessToken.isNotBlank() && nowLocked + REFRESH_MARGIN_MS < settings.tokenExpiryMs) {
                cachedAccessToken = settings.accessToken
                cachedExpiryMs = settings.tokenExpiryMs
                return@withLock settings.accessToken
            }

            if (settings.refreshToken.isBlank() || settings.clientId.isBlank()) {
                return@withLock settings.accessToken.takeIf { it.isNotBlank() }
            }

            withContext(Dispatchers.IO) {
                val formBuilder = FormBody.Builder()
                    .add("client_id", settings.clientId)
                    .add("refresh_token", settings.refreshToken)
                    .add("grant_type", "refresh_token")

                if (settings.clientSecret.isNotBlank()) {
                    formBuilder.add("client_secret", settings.clientSecret)
                }

                val request = Request.Builder()
                    .url(TOKEN_ENDPOINT)
                    .post(formBuilder.build())
                    .build()

                runCatching {
                    authClient.newCall(request).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@use null
                        }
                        val tokenResp = json.decodeFromString<OAuthTokenResponse>(body)
                        val email = if (settings.accountEmail.isBlank()) {
                            fetchDriveUserEmail(tokenResp.accessToken)
                        } else null

                        settingsStore.saveTokens(
                            accessToken = tokenResp.accessToken,
                            refreshToken = tokenResp.refreshToken,
                            expiresInSeconds = tokenResp.expiresIn,
                            accountEmail = email
                        )
                        cachedAccessToken = tokenResp.accessToken
                        cachedExpiryMs = System.currentTimeMillis() + tokenResp.expiresIn * 1000L
                        tokenResp.accessToken
                    }
                }.getOrNull()
            }
        }
    }

    fun getValidAccessTokenBlocking(forceRefresh: Boolean = false): String? = runBlocking {
        getValidAccessToken(forceRefresh)
    }

    fun invalidateMemoryCache() {
        cachedAccessToken = ""
        cachedExpiryMs = 0L
    }

    private fun fetchDriveUserEmail(accessToken: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/about?fields=user(displayName,emailAddress)")
                .header("Authorization", "Bearer $accessToken")
                .build()
            authClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val about = json.decodeFromString<DriveAboutResponse>(body)
                about.user?.emailAddress ?: about.user?.displayName
            }
        }.getOrNull()
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
