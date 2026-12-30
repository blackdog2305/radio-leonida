package com.radioleonida.app.spotify

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.radioleonida.app.data.RadioError
import com.radioleonida.app.data.SpotifySessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed class SpotifyPlayResult {
    data class Success(val deviceName: String) : SpotifyPlayResult()
    data class Failure(val error: RadioError) : SpotifyPlayResult()
}

/**
 * Integração Spotify Web API via OAuth 2.0 PKCE (S256).
 * Redirect obrigatório: radioleonida://callback
 * Client ID digitado pelo usuário e salvo apenas localmente no aparelho.
 */
class SpotifyManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("radio_leonida_prefs", Context.MODE_PRIVATE)
    private val trackCache = ConcurrentHashMap<String, String>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _session = MutableStateFlow(loadInitialState())
    val session: StateFlow<SpotifySessionState> = _session.asStateFlow()

    private fun loadInitialState(): SpotifySessionState {
        val token = prefs.getString(KEY_ACCESS_TOKEN, null)
        return SpotifySessionState(
            clientId = prefs.getString(KEY_CLIENT_ID, "").orEmpty(),
            isConnected = !token.isNullOrBlank(),
            displayName = prefs.getString(KEY_DISPLAY_NAME, null),
            product = prefs.getString(KEY_PRODUCT, null),
            sessionExpired = false
        )
    }

    fun isSpotifyInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo("com.spotify.music", 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun hasInternet(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun saveClientId(clientId: String) {
        val clean = clientId.trim()
        prefs.edit().putString(KEY_CLIENT_ID, clean).apply()
        _session.value = _session.value.copy(clientId = clean)
    }

    fun buildAuthUri(clientId: String): Uri {
        val clean = clientId.trim()
        saveClientId(clean)
        val verifier = PkceUtils.generateCodeVerifier()
        val challenge = PkceUtils.generateCodeChallenge(verifier)
        val state = PkceUtils.generateState()

        prefs.edit()
            .putString(KEY_VERIFIER, verifier)
            .putString(KEY_STATE, state)
            .apply()

        _session.value = _session.value.copy(isConnecting = true, sessionExpired = false)

        val scopes = listOf(
            "user-read-private",
            "user-read-playback-state",
            "user-modify-playback-state",
            "user-read-currently-playing"
        ).joinToString(" ")

        return Uri.parse("https://accounts.spotify.com/authorize")
            .buildUpon()
            .appendQueryParameter("client_id", clean)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", scopes)
            .build()
    }

    suspend fun handleAuthCallback(uri: Uri): RadioError? = withContext(Dispatchers.IO) {
        if (!hasInternet()) {
            _session.value = _session.value.copy(isConnecting = false)
            return@withContext RadioError.NoInternet
        }
        val err = uri.getQueryParameter("error")
        if (!err.isNullOrBlank()) {
            _session.value = _session.value.copy(isConnecting = false)
            return@withContext RadioError.Generic("Login cancelado no Spotify ($err).")
        }
        val returnedState = uri.getQueryParameter("state")
        val savedState = prefs.getString(KEY_STATE, null)
        if (returnedState.isNullOrBlank() || returnedState != savedState) {
            _session.value = _session.value.copy(isConnecting = false)
            return@withContext RadioError.Generic("Validação de segurança do login falhou. Tente novamente.")
        }
        val code = uri.getQueryParameter("code")
        val verifier = prefs.getString(KEY_VERIFIER, null)
        val clientId = prefs.getString(KEY_CLIENT_ID, null)
        if (code.isNullOrBlank() || verifier.isNullOrBlank() || clientId.isNullOrBlank()) {
            _session.value = _session.value.copy(isConnecting = false)
            return@withContext RadioError.Generic("Código de autorização ausente. Confira seu Client ID.")
        }

        return@withContext try {
            val form = FormBody.Builder()
                .add("client_id", clientId)
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("code_verifier", verifier)
                .build()

            val req = Request.Builder()
                .url("https://accounts.spotify.com/api/token")
                .post(form)
                .build()

            val json = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    _session.value = _session.value.copy(isConnecting = false)
                    return@withContext RadioError.Generic(
                        "Spotify recusou a conexão (${resp.code}). Confira o Client ID e o redirect radioleonida://callback."
                    )
                }
                JSONObject(resp.body?.string().orEmpty())
            }

            val accessToken = json.getString("access_token")
            val refreshToken = json.optString("refresh_token", prefs.getString(KEY_REFRESH_TOKEN, "").orEmpty())
            val expiresIn = json.optLong("expires_in", 3600L)
            val expiresAt = System.currentTimeMillis() + (expiresIn - 60L) * 1000L

            prefs.edit()
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putLong(KEY_EXPIRES_AT, expiresAt)
                .remove(KEY_VERIFIER)
                .remove(KEY_STATE)
                .apply()

            val profile = fetchProfile(accessToken)
            val displayName = profile?.first ?: "Conta Spotify"
            val product = profile?.second ?: "free"

            prefs.edit()
                .putString(KEY_DISPLAY_NAME, displayName)
                .putString(KEY_PRODUCT, product)
                .apply()

            _session.value = _session.value.copy(
                isConnected = true,
                isConnecting = false,
                displayName = displayName,
                product = product,
                sessionExpired = false
            )
            if (!product.equals("premium", ignoreCase = true)) {
                RadioError.PremiumRequired
            } else {
                null
            }
        } catch (_: IOException) {
            _session.value = _session.value.copy(isConnecting = false)
            RadioError.NoInternet
        } catch (t: Throwable) {
            _session.value = _session.value.copy(isConnecting = false)
            RadioError.Generic("Erro ao conectar: ${t.message ?: "desconhecido"}")
        }
    }

    private fun fetchProfile(token: String): Pair<String, String>? = try {
        val req = Request.Builder()
            .url("https://api.spotify.com/v1/me")
            .header("Authorization", "Bearer $token")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val j = JSONObject(resp.body?.string().orEmpty())
            val name = j.optString("display_name").ifBlank { j.optString("id", "Spotify") }
            val product = j.optString("product", "free")
            name to product
        }
    } catch (_: Throwable) {
        null
    }

    private fun clearExpiredTokens() {
        val clientId = prefs.getString(KEY_CLIENT_ID, "").orEmpty()
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .apply()
        _session.value = _session.value.copy(
            clientId = clientId,
            isConnected = false,
            sessionExpired = true,
            activeDeviceName = null
        )
    }

    suspend fun ensureValidToken(): Pair<String?, RadioError?> = withContext(Dispatchers.IO) {
        val token = prefs.getString(KEY_ACCESS_TOKEN, null)
            ?: return@withContext null to RadioError.SessionExpired
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        if (System.currentTimeMillis() < expiresAt) return@withContext token to null

        if (!hasInternet()) return@withContext null to RadioError.NoInternet
        val refresh = prefs.getString(KEY_REFRESH_TOKEN, null).orEmpty()
        val clientId = prefs.getString(KEY_CLIENT_ID, null).orEmpty()
        if (refresh.isBlank() || clientId.isBlank()) {
            clearExpiredTokens()
            return@withContext null to RadioError.SessionExpired
        }

        return@withContext try {
            val form = FormBody.Builder()
                .add("grant_type", "refresh_token")
                .add("refresh_token", refresh)
                .add("client_id", clientId)
                .build()
            val req = Request.Builder()
                .url("https://accounts.spotify.com/api/token")
                .post(form)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val mapped = SpotifyErrorMapper.mapTokenRefreshHttp(resp.code)
                    if (mapped is RadioError.SessionExpired) clearExpiredTokens()
                    return@withContext null to mapped
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val newAccess = json.getString("access_token")
                val newRefresh = json.optString("refresh_token", refresh)
                val expiresIn = json.optLong("expires_in", 3600L)
                prefs.edit()
                    .putString(KEY_ACCESS_TOKEN, newAccess)
                    .putString(KEY_REFRESH_TOKEN, newRefresh)
                    .putLong(KEY_EXPIRES_AT, System.currentTimeMillis() + (expiresIn - 60L) * 1000L)
                    .apply()
                _session.value = _session.value.copy(isConnected = true, sessionExpired = false)
                newAccess to null
            }
        } catch (_: IOException) {
            null to RadioError.NoInternet
        } catch (_: Throwable) {
            clearExpiredTokens()
            null to RadioError.SessionExpired
        }
    }

    suspend fun searchTrackUri(title: String, artist: String): String? = withContext(Dispatchers.IO) {
        val key = "${artist.lowercase()}|${title.lowercase()}"
        trackCache[key]?.let { return@withContext it }
        val (token, _) = ensureValidToken()
        if (token == null) return@withContext null
        return@withContext try {
            val encoded = Uri.encode("$title $artist")
            val req = Request.Builder()
                .url("https://api.spotify.com/v1/search?q=$encoded&type=track&limit=3")
                .header("Authorization", "Bearer $token")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val items = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("tracks")?.optJSONArray("items") ?: return@withContext null
                if (items.length() == 0) return@withContext null
                val uri = items.getJSONObject(0).optString("uri").ifBlank { null }
                if (uri != null) trackCache[key] = uri
                uri
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun playUris(uris: List<String>, positionMs: Long): SpotifyPlayResult = withContext(Dispatchers.IO) {
        val precheck = SpotifyErrorMapper.mapPrecheck(
            hasInternet = hasInternet(),
            spotifyInstalled = isSpotifyInstalled(),
            clientId = _session.value.clientId,
            isConnected = _session.value.isConnected,
            product = _session.value.product
        )
        if (precheck != null) return@withContext SpotifyPlayResult.Failure(precheck)

        if (uris.isEmpty()) {
            return@withContext SpotifyPlayResult.Failure(
                RadioError.Generic("Faixa sem URI do Spotify disponível. Tente pular ou abra no YouTube Music.")
            )
        }

        val (token, tokenErr) = ensureValidToken()
        if (token == null) {
            return@withContext SpotifyPlayResult.Failure(tokenErr ?: RadioError.SessionExpired)
        }

        val device = findPreferredDevice(token)
            ?: return@withContext SpotifyPlayResult.Failure(RadioError.NoActiveDevice)

        val bodyJson = JSONObject().apply {
            put("uris", JSONArray(uris))
            put("position_ms", positionMs.coerceAtLeast(0L))
        }
        val url = "https://api.spotify.com/v1/me/player/play?device_id=${Uri.encode(device.first)}"
        return@withContext try {
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .put(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 204) {
                    _session.value = _session.value.copy(activeDeviceName = device.second)
                    SpotifyPlayResult.Success(device.second)
                } else {
                    val mapped = SpotifyErrorMapper.mapPlaybackHttp(resp.code)
                    if (mapped is RadioError.SessionExpired) clearExpiredTokens()
                    SpotifyPlayResult.Failure(mapped)
                }
            }
        } catch (_: IOException) {
            SpotifyPlayResult.Failure(RadioError.NoInternet)
        } catch (t: Throwable) {
            SpotifyPlayResult.Failure(RadioError.Generic("Falha ao tocar: ${t.message ?: "erro"}"))
        }
    }

    private fun findPreferredDevice(token: String): Pair<String, String>? = try {
        val req = Request.Builder()
            .url("https://api.spotify.com/v1/me/player/devices")
            .header("Authorization", "Bearer $token")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("devices") ?: return null
            var fallback: Pair<String, String>? = null
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                val id = d.optString("id")
                val name = d.optString("name", "Aparelho")
                if (id.isBlank()) continue
                if (d.optBoolean("is_active", false)) return id to name
                if (fallback == null || d.optString("type").equals("Smartphone", ignoreCase = true)) {
                    fallback = id to name
                }
            }
            fallback
        }
    } catch (_: Throwable) {
        null
    }

    suspend fun pause(): Boolean = withContext(Dispatchers.IO) {
        val (token, _) = ensureValidToken()
        if (token == null) return@withContext false
        return@withContext try {
            val req = Request.Builder()
                .url("https://api.spotify.com/v1/me/player/pause")
                .header("Authorization", "Bearer $token")
                .put(ByteArray(0).toRequestBody(null))
                .build()
            client.newCall(req).execute().use { it.isSuccessful || it.code == 204 }
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun setVolumePercent(percent: Int): Boolean = withContext(Dispatchers.IO) {
        val safe = percent.coerceIn(0, 100)
        val (token, _) = ensureValidToken()
        if (token == null) return@withContext false
        return@withContext try {
            val req = Request.Builder()
                .url("https://api.spotify.com/v1/me/player/volume?volume_percent=$safe")
                .header("Authorization", "Bearer $token")
                .put(ByteArray(0).toRequestBody(null))
                .build()
            client.newCall(req).execute().use { it.isSuccessful || it.code == 204 }
        } catch (_: Throwable) {
            false
        }
    }

    fun disconnect() {
        val clientId = prefs.getString(KEY_CLIENT_ID, "").orEmpty()
        prefs.edit().clear().putString(KEY_CLIENT_ID, clientId).apply()
        _session.value = SpotifySessionState(clientId = clientId, isConnected = false)
    }

    companion object {
        const val REDIRECT_URI = "radioleonida://callback"
        private const val KEY_CLIENT_ID = "client_id"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_PRODUCT = "product"
        private const val KEY_VERIFIER = "pkce_verifier"
        private const val KEY_STATE = "pkce_state"
    }
}
