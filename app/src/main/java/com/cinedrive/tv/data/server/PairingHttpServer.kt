package com.cinedrive.tv.data.server

import com.cinedrive.tv.data.drive.GoogleAuthManager
import com.cinedrive.tv.data.prefs.AppSettingsStore
import com.cinedrive.tv.data.scanner.LibraryScanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Lightweight embedded Wi-Fi HTTP setup portal running directly on the TCL Android TV.
 * Users scan the on-screen QR code from their phone/PC to configure Google Drive OAuth & TMDB
 * without typing on a TV remote.
 */
class PairingHttpServer(
    private val authManager: GoogleAuthManager,
    private val settingsStore: AppSettingsStore,
    private val libraryScanner: LibraryScanner,
    val port: Int = 8765
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    fun start(): String {
        if (!isRunning) {
            runCatching {
                val socket = ServerSocket(port)
                serverSocket = socket
                isRunning = true
                acceptJob = scope.launch {
                    while (isActive && !socket.isClosed) {
                        val client = runCatching { socket.accept() }.getOrNull() ?: break
                        launch { handleClient(client) }
                    }
                }
            }
        }
        val ip = getLocalIpAddress() ?: "127.0.0.1"
        return "http://$ip:$port"
    }

    fun stop() {
        isRunning = false
        acceptJob?.cancel()
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    fun getPortalUrl(): String {
        val ip = getLocalIpAddress() ?: "127.0.0.1"
        return "http://$ip:$port"
    }

    private fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 10_000
            val input = BufferedInputStream(client.getInputStream())
            val rawRequest = readHttpRequest(input) ?: return
            val (method, fullPath, body) = rawRequest
            val path = fullPath.substringBefore('?')
            val queryParams = parseQueryParams(fullPath.substringAfter('?', ""))
            val formParams = if (method == "POST") parseQueryParams(body) else emptyMap()

            when {
                method == "GET" && path == "/" -> {
                    val msg = queryParams["msg"].orEmpty()
                    val err = queryParams["err"].orEmpty()
                    val authUrl = queryParams["authUrl"].orEmpty()
                    sendHtml(client, renderPortalHtml(msg, err, authUrl))
                }

                method == "GET" && path == "/go-google" -> {
                    val settings = runBlocking { settingsStore.getSettings() }
                    if (settings.clientId.isBlank()) {
                        sendRedirect(client, "/?err=${enc("Falta configurar Google Client ID")}")
                    } else {
                        val authUrl = authManager.buildAuthorizationUrl(settings.clientId)
                        sendRedirect(client, authUrl)
                    }
                }

                method == "POST" && path == "/start-oauth" -> {
                    val clientId = formParams["client_id"].orEmpty().trim()
                    val clientSecret = formParams["client_secret"].orEmpty().trim()
                    if (clientId.isBlank()) {
                        sendRedirect(client, "/?err=${enc("Ingresa tu Google OAuth Client ID")}")
                    } else {
                        runBlocking { settingsStore.saveOAuthClient(clientId, clientSecret) }
                        val authUrl = authManager.buildAuthorizationUrl(clientId)
                        sendRedirect(client, "/?authUrl=${enc(authUrl)}&msg=${enc("Enlace generado: abre Google y pega el enlace de vuelta abajo")}")
                    }
                }

                method == "POST" && path == "/complete-oauth" -> {
                    val codeInput = formParams["auth_code"].orEmpty().trim()
                    val settings = runBlocking { settingsStore.getSettings() }
                    val clientId = formParams["client_id"].orEmpty().trim().ifBlank { settings.clientId }
                    val clientSecret = formParams["client_secret"].orEmpty().trim().ifBlank { settings.clientSecret }
                    val result = runBlocking {
                        authManager.exchangeAuthorizationCode(clientId, clientSecret, codeInput)
                    }
                    if (result.isSuccess) {
                        scope.launch { libraryScanner.scanLibrary() }
                        sendRedirect(client, "/?msg=${enc("¡Google Drive conectado correctamente! Iniciando escaneo de tu biblioteca...")}")
                    } else {
                        val errMsg = result.exceptionOrNull()?.message ?: "Error al vincular"
                        sendRedirect(client, "/?err=${enc(errMsg)}")
                    }
                }

                method == "GET" && path == "/oauth/callback" -> {
                    val code = queryParams["code"].orEmpty()
                    val oauthError = queryParams["error"].orEmpty()
                    if (oauthError.isNotBlank()) {
                        sendRedirect(client, "/?err=${enc("Autorización cancelada o denegada: $oauthError")}")
                    } else if (code.isBlank()) {
                        sendRedirect(client, "/?err=${enc("Google no devolvió un código válido")}")
                    } else {
                        val settings = runBlocking { settingsStore.getSettings() }
                        val result = runBlocking {
                            authManager.exchangeAuthorizationCode(settings.clientId, settings.clientSecret, code)
                        }
                        if (result.isSuccess) {
                            scope.launch { libraryScanner.scanLibrary() }
                            sendHtml(client, renderAutoReturnHtml())
                        } else {
                            sendRedirect(client, "/?err=${enc(result.exceptionOrNull()?.message ?: "Error OAuth")}")
                        }
                    }
                }

                method == "POST" && path == "/connect-refresh" -> {
                    val clientId = formParams["client_id"].orEmpty().trim()
                    val clientSecret = formParams["client_secret"].orEmpty().trim()
                    val refreshToken = formParams["refresh_token"].orEmpty().trim()
                    val result = runBlocking {
                        authManager.connectWithRefreshToken(clientId, clientSecret, refreshToken)
                    }
                    if (result.isSuccess) {
                        scope.launch { libraryScanner.scanLibrary() }
                        sendRedirect(client, "/?msg=${enc("¡Conectado como ${result.getOrNull()}! Escaneando videos...")}")
                    } else {
                        sendRedirect(client, "/?err=${enc(result.exceptionOrNull()?.message ?: "Credenciales inválidas")}")
                    }
                }

                method == "POST" && path == "/save-tmdb" -> {
                    val apiKey = formParams["tmdb_key"].orEmpty().trim()
                    runBlocking { settingsStore.saveTmdbApiKey(apiKey) }
                    sendRedirect(client, "/?msg=${enc("API Key de TMDB guardada correctamente")}")
                }

                method == "POST" && path == "/scan" -> {
                    scope.launch { libraryScanner.scanLibrary() }
                    sendRedirect(client, "/?msg=${enc("Escaneo iniciado en tu TV TCL")}")
                }

                method == "POST" && path == "/disconnect" -> {
                    runBlocking {
                        settingsStore.clearDriveAuth()
                        authManager.invalidateMemoryCache()
                    }
                    sendRedirect(client, "/?msg=${enc("Google Drive desconectado. Ahora puedes volver a vincular tu cuenta.")}")
                }

                else -> {
                    sendHtml(client, "<h1>404</h1>", status = "404 Not Found")
                }
            }
        }
    }

    private fun renderPortalHtml(msg: String, err: String, authUrl: String): String {
        val settings = runBlocking { settingsStore.getSettings() }
        val scanState = libraryScanner.scanState.value
        val driveStatus = if (settings.isDriveConnected) {
            "<span class='badge ok'>Conectado: ${esc(settings.accountEmail.ifBlank { "Google Drive activo" })}</span>"
        } else {
            "<span class='badge warn'>Sin conectar</span>"
        }
        val tmdbStatus = if (settings.tmdbApiKey.isNotBlank()) {
            "<span class='badge ok'>TMDB Configurado</span>"
        } else {
            "<span class='badge muted'>Opcional (sin configurar)</span>"
        }

        val bannerHtml = buildString {
            if (msg.isNotBlank()) append("<div class='alert ok'>${esc(msg)}</div>")
            if (err.isNotBlank()) append("<div class='alert err'>${esc(err)}</div>")
        }

        val authLinkBox = if (authUrl.isNotBlank()) {
            """
            <div class="callout">
              <p><strong>Paso 2:</strong> Toca el botón para iniciar sesión en Google y autorizar lectura de tu Drive:</p>
              <a class="btn primary" href="${esc(authUrl)}" target="_blank" rel="noopener">Abrir autorización de Google ↗</a>
              <p class="hint" style="margin-top:12px;">Al aceptar, tu navegador intentará abrir <code>http://127.0.0.1:8765/oauth/callback?code=...</code> (mostrará página no disponible, ¡es normal!). <strong>Copia toda esa URL de la barra de direcciones</strong> y pégala abajo:</p>
              <form method="POST" action="/complete-oauth">
                <input type="hidden" name="client_id" value="${esc(settings.clientId)}">
                <input type="hidden" name="client_secret" value="${esc(settings.clientSecret)}">
                <label>URL de redirección o código OAuth</label>
                <input type="text" name="auth_code" placeholder="http://127.0.0.1:8765/oauth/callback?code=4/0A..." required>
                <button class="btn primary" type="submit">Completar vinculación</button>
              </form>
            </div>
            """.trimIndent()
        } else ""

        val hasPreconfiguredClient = settings.clientId.isNotBlank()

        val simpleConnectSection = if (hasPreconfiguredClient) {
            """
            <div class="card">
              <h2>1. Iniciar sesión con Google Drive</h2>
              <p class="hint">
                CineDrive ya viene preconfigurado con Google Drive y carátulas TMDB en español.<br>
                <strong>Paso 1:</strong> Toca el botón para iniciar sesión con tu cuenta de Google:
              </p>
              <a class="btn primary" href="/go-google" target="_blank" rel="noopener">Iniciar sesión con Google ↗</a>

              <div class="callout">
                <p style="margin:0 0 8px;"><strong>Paso 2 (solo si configuras la TV desde otro celular/PC):</strong></p>
                <p class="hint" style="margin:0 0 10px;">Al aceptar en Google, si tu navegador dice "No se puede acceder a <code>127.0.0.1:8765</code>", copia esa dirección de arriba y toca <strong>Pegar y conectar</strong>:</p>
                <form id="completeForm" method="POST" action="/complete-oauth">
                  <input type="hidden" name="client_id" value="${esc(settings.clientId)}">
                  <input type="hidden" name="client_secret" value="${esc(settings.clientSecret)}">
                  <input id="authCodeInput" type="text" name="auth_code" placeholder="http://127.0.0.1:8765/oauth/callback?code=..." required>
                  <div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:8px;">
                    <button class="btn primary" type="button" onclick="pasteAndSubmit()">📋 Pegar y conectar</button>
                    <button class="btn secondary" type="submit">Completar vinculación</button>
                  </div>
                </form>
              </div>

              <details>
                <summary>Configuración avanzada (OAuth, TMDB o Refresh Token personalizado)</summary>
                <form method="POST" action="/start-oauth" style="margin-top:10px;">
                  <label>Google Client ID</label>
                  <input type="text" name="client_id" value="${esc(settings.clientId)}" required>
                  <label>Google Client Secret</label>
                  <input type="text" name="client_secret" value="${esc(settings.clientSecret)}">
                  <button class="btn secondary" type="submit">Guardar y generar enlace</button>
                </form>
                $authLinkBox
                <form method="POST" action="/connect-refresh" style="margin-top:14px;">
                  <label>Refresh Token directo (rclone / OAuth Playground)</label>
                  <input type="hidden" name="client_id" value="${esc(settings.clientId)}">
                  <input type="hidden" name="client_secret" value="${esc(settings.clientSecret)}">
                  <input type="text" name="refresh_token" placeholder="1//0..." required>
                  <button class="btn secondary" type="submit">Conectar con Refresh Token</button>
                </form>
                <form method="POST" action="/save-tmdb" style="margin-top:14px;">
                  <label>TMDB API Key (ya configurada ✓)</label>
                  <input type="text" name="tmdb_key" value="${esc(settings.tmdbApiKey)}">
                  <button class="btn secondary" type="submit">Actualizar clave TMDB</button>
                </form>
              </details>
            </div>
            """.trimIndent()
        } else {
            """
            <div class="card">
              <h2>1. Conectar Google Drive</h2>
              <form method="POST" action="/start-oauth">
                <label>Google Client ID</label>
                <input type="text" name="client_id" value="${esc(settings.clientId)}" placeholder="123456789-xxxx.apps.googleusercontent.com" required>
                <label>Google Client Secret</label>
                <input type="text" name="client_secret" value="${esc(settings.clientSecret)}" placeholder="GOCSPX-...">
                <button class="btn primary" type="submit">Generar enlace de autorización</button>
              </form>
              $authLinkBox
            </div>
            <div class="card">
              <h2>2. Carátulas y Sinopsis (TMDB)</h2>
              <form method="POST" action="/save-tmdb">
                <label>TMDB API Key (v3) o Token (v4)</label>
                <input type="text" name="tmdb_key" value="${esc(settings.tmdbApiKey)}">
                <button class="btn primary" type="submit">Guardar clave TMDB</button>
              </form>
            </div>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html lang="es">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width,initial-scale=1">
          <title>CineDrive TV · Configuración</title>
          <style>
            * { box-sizing: border-box; }
            body { margin:0; padding:20px; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; background:#121B15; color:#E2EAE4; }
            .wrap { max-width:680px; margin:0 auto; }
            .header { display:flex; align-items:center; justify-content:space-between; margin-bottom:20px; flex-wrap:wrap; gap:10px; }
            h1 { margin:0; font-size:26px; color:#D4653B; letter-spacing:-0.5px; }
            h2 { margin:0 0 12px; font-size:18px; color:#E2EAE4; }
            .card { background:#1B2B21; border:1px solid #456247; border-radius:14px; padding:18px; margin-bottom:16px; }
            label { display:block; font-size:13px; color:#A3B8AA; margin:10px 0 5px; }
            input[type=text], input[type=password] { width:100%; padding:12px; border-radius:10px; border:1px solid #456247; background:#131E18; color:#E2EAE4; font-size:15px; }
            input:focus { outline:none; border-color:#D4653B; }
            .btn { display:inline-block; margin-top:10px; padding:12px 18px; border-radius:10px; border:none; font-size:15px; font-weight:700; cursor:pointer; text-decoration:none; text-align:center; }
            .btn.primary { background:#D4653B; color:#121B15; }
            .btn.secondary { background:#273E30; color:#E2EAE4; border:1px solid #456247; }
            .badge { display:inline-block; padding:4px 10px; border-radius:99px; font-size:12px; font-weight:600; }
            .badge.ok { background:#1B3826; color:#5CB874; border:1px solid #456247; }
            .badge.warn { background:#3B241A; color:#E67A50; }
            .badge.muted { background:#1F3126; color:#A3B8AA; }
            .alert { padding:12px 14px; border-radius:10px; margin-bottom:14px; font-size:14px; }
            .alert.ok { background:#1B3826; border:1px solid #5CB874; color:#D1F5DC; }
            .alert.err { background:#3D1E1E; border:1px solid #E05A5A; color:#FECACA; }
            .hint { font-size:13px; color:#A3B8AA; line-height:1.5; }
            .callout { background:#131E18; border:1px solid #D4653B; border-radius:12px; padding:14px; margin-top:16px; }
            details { margin-top:14px; }
            summary { cursor:pointer; color:#D4653B; font-size:14px; font-weight:600; }
            code { background:#121B15; padding:2px 6px; border-radius:5px; font-size:12px; color:#E67A50; }
          </style>
          <script>
            async function pasteAndSubmit() {
              var input = document.getElementById('authCodeInput');
              if (navigator.clipboard && navigator.clipboard.readText) {
                try {
                  var txt = await navigator.clipboard.readText();
                  if (txt && txt.trim()) {
                    input.value = txt.trim();
                    document.getElementById('completeForm').submit();
                    return;
                  }
                } catch (e) {}
              }
              input.focus();
            }
          </script>
        </head>
        <body>
          <div class="wrap">
            <div class="header">
              <h1>▶ CineDrive TV 4K</h1>
              <div>$driveStatus &nbsp; $tmdbStatus</div>
            </div>
            $bannerHtml
            $simpleConnectSection
            <div class="card">
              <h2>Sincronizar Catálogo en la TV</h2>
              <p class="hint">Estado actual: <strong>${esc(scanState.statusText.ifBlank { "Listo para escanear" })}</strong></p>
              <form method="POST" action="/scan" style="display:inline-block;margin-right:10px;">
                <button class="btn secondary" type="submit">🔄 Escanear Google Drive ahora</button>
              </form>
              ${if (settings.isDriveConnected) """<form method="POST" action="/disconnect" style="display:inline-block;"><button class="btn secondary" style="background:#3F161D;color:#FECACA;" type="submit">Desconectar Google Drive</button></form>""" else ""}
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun renderAutoReturnHtml(): String = """
        <!DOCTYPE html>
        <html lang="es">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width,initial-scale=1">
          <title>¡Conectado! · CineDrive TV</title>
          <style>
            body { margin:0; min-height:100vh; display:flex; align-items:center; justify-content:center; padding:24px; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; background:#121B15; color:#E2EAE4; text-align:center; }
            .box { max-width:460px; background:#1B2B21; border:1.5px solid #456247; border-radius:16px; padding:32px; }
            h1 { color:#5CB874; margin:0 0 12px; font-size:26px; }
            p { color:#A3B8AA; font-size:15px; line-height:1.5; }
            a.btn { display:inline-block; margin-top:18px; padding:14px 24px; border-radius:10px; background:#D4653B; color:#121B15; font-weight:800; text-decoration:none; font-size:16px; }
          </style>
          <script>
            setTimeout(function() { window.location.href = "cinedrive://oauth-done"; }, 500);
          </script>
        </head>
        <body>
          <div class="box">
            <h1>✓ ¡Google Drive conectado!</h1>
            <p>Tu cuenta quedó vinculada automáticamente y CineDrive ya está escaneando tus películas y series 4K.</p>
            <a class="btn" href="cinedrive://oauth-done">Volver a CineDrive TV</a>
          </div>
        </body>
        </html>
    """.trimIndent()

    private fun readHttpRequest(input: BufferedInputStream): Triple<String, String, String>? {
        val headerBuf = ByteArrayOutputStream()
        var prev1 = 0
        var prev2 = 0
        var prev3 = 0
        while (true) {
            val b = input.read()
            if (b == -1) return null
            headerBuf.write(b)
            if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                break
            }
            if (headerBuf.size() > 32_768) return null
            prev3 = prev2
            prev2 = prev1
            prev1 = b
        }

        val headerStr = headerBuf.toString(Charsets.UTF_8.name())
        val lines = headerStr.split("\r\n")
        val requestLine = lines.firstOrNull()?.split(" ") ?: return null
        if (requestLine.size < 2) return null
        val method = requestLine[0].uppercase()
        val path = requestLine[1]

        var contentLength = 0
        for (line in lines.drop(1)) {
            if (line.startsWith("Content-Length:", ignoreCase = true)) {
                contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
            }
        }

        val body = if (contentLength > 0 && contentLength < 65_536) {
            val bodyBytes = ByteArray(contentLength)
            var readTotal = 0
            while (readTotal < contentLength) {
                val r = input.read(bodyBytes, readTotal, contentLength - readTotal)
                if (r <= 0) break
                readTotal += r
            }
            String(bodyBytes, 0, readTotal, Charsets.UTF_8)
        } else ""

        return Triple(method, path, body)
    }

    private fun sendHtml(socket: Socket, html: String, status: String = "200 OK") {
        val bytes = html.toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: text/html; charset=UTF-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = socket.getOutputStream()
        out.write(headers.toByteArray(Charsets.UTF_8))
        out.write(bytes)
        out.flush()
    }

    private fun sendRedirect(socket: Socket, location: String) {
        val headers = buildString {
            append("HTTP/1.1 303 See Other\r\n")
            append("Location: $location\r\n")
            append("Content-Length: 0\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = socket.getOutputStream()
        out.write(headers.toByteArray(Charsets.UTF_8))
        out.flush()
    }

    private fun parseQueryParams(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        raw.split('&').forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val value = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                map[key] = value
            }
        }
        return map
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun esc(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    companion object {
        fun getLocalIpAddress(): String? {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                // Prefer Wi-Fi / Ethernet active IPv4 non-loopback addresses
                val candidates = interfaces
                    .filter { it.isUp && !it.isLoopback && !it.isVirtual }
                    .flatMap { it.inetAddresses.toList() }
                    .filterIsInstance<Inet4Address>()
                    .filter { !it.isLoopbackAddress && it.isSiteLocalAddress }
                candidates.firstOrNull()?.hostAddress
            }.getOrNull()
        }
    }
}
