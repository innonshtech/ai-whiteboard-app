package com.avitrisphare.whiteboard.data.remote

import com.avitrisphare.whiteboard.domain.live.jwtClaim
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

data class LiveKitCredentials(val token: String, val url: String, val identity: String)

data class ActiveLiveSessionInfo(
    val sessionId: String,
    val isActive: Boolean,
    val startedAt: String? = null,
    val studentCount: Int = 0
)

data class PanelCredentials(val accessToken: String, val refreshToken: String? = null)

class LiveClassApi(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val gson: Gson = Gson()
) {
    /**
     * QR login already embeds boardSessionId. Email login does not, so the panel
     * opens a board session and replaces the access token before publishing.
     */
    suspend fun ensurePanelToken(accessToken: String, forceRefresh: Boolean = false): String {
        if (!forceRefresh && jwtClaim(accessToken, "boardSessionId") != null) return accessToken
        return openPanelSession(accessToken).accessToken
    }

    suspend fun openPanelSession(accessToken: String): PanelCredentials {
        return when (val http = post("/api/v1/auth/board-sessions", "{}", accessToken)) {
            is HttpJson.Failed -> throw LiveClassCallException(http.message, http.code)
            is HttpJson.Ok -> {
                val root = JsonParser.parseString(http.json).asJsonObject
                val token = root.getAsJsonObject("token")?.get("accessToken")?.asString?.takeIf { it.isNotBlank() }
                    ?: throw LiveClassCallException("The server did not return a panel token")
                val refreshToken = root.get("refreshToken")?.asString?.takeIf { it.isNotBlank() }
                PanelCredentials(token, refreshToken)
            }
        }
    }

    suspend fun refreshAuthToken(refreshToken: String): PanelCredentials? {
        if (refreshToken.isBlank()) return null
        val body = gson.toJson(mapOf("refreshToken" to refreshToken))
        val request = Request.Builder()
            .url("$baseUrl/api/v1/auth/refresh")
            .post(body.toRequestBody(JSON))
            .build()
        return when (val http = exchange(request)) {
            is HttpJson.Failed -> null
            is HttpJson.Ok -> {
                val root = JsonParser.parseString(http.json).asJsonObject
                val token = root.get("accessToken")?.asString?.takeIf { it.isNotBlank() } ?: return null
                val nextRefresh = root.get("refreshToken")?.asString?.takeIf { it.isNotBlank() }
                PanelCredentials(token, nextRefresh)
            }
        }
    }

    suspend fun startOrResume(accessToken: String, classId: String, subject: String?): String {
        val provisional = "session-$classId"
        val body = gson.toJson(
            mapOf(
                "classId" to classId,
                "subject" to subject,
                "mode" to "WHITEBOARD_LIVE"
            )
        )
        return when (val http = post("/api/v1/live-class/$provisional/session/start", body, accessToken)) {
            is HttpJson.Ok -> sessionIdFrom(http.json) ?: provisional
            is HttpJson.Failed -> {
                if (http.code != 409) throw LiveClassCallException(http.message, http.code)
                when (val active = get("/api/v1/live-class/active-session?classId=$classId", accessToken)) {
                    is HttpJson.Ok -> sessionIdFrom(active.json) ?: provisional
                    is HttpJson.Failed -> throw LiveClassCallException(active.message, active.code)
                }
            }
        }
    }

    suspend fun end(accessToken: String, sessionId: String) {
        post("/api/v1/live-class/${encode(sessionId)}/session/end", "{}", accessToken)
    }

    suspend fun liveKitToken(accessToken: String, sessionId: String): LiveKitCredentials {
        val body = gson.toJson(mapOf("clientType" to "whiteboard"))
        return when (val http = post("/api/v1/live-class/${encode(sessionId)}/token", body, accessToken)) {
            is HttpJson.Failed -> throw LiveClassCallException(http.message, http.code)
            is HttpJson.Ok -> {
                val root = JsonParser.parseString(http.json).asJsonObject
                val token = root.get("token")?.asString
                val url = root.get("url")?.asString
                val identity = root.get("identity")?.asString
                if (token.isNullOrBlank() || url.isNullOrBlank() || identity.isNullOrBlank()) {
                    throw LiveClassCallException("The school server did not return a LiveKit token")
                }
                LiveKitCredentials(token, url, identity)
            }
        }
    }

    suspend fun activeSession(accessToken: String, classId: String): ActiveLiveSessionInfo? {
        if (accessToken.isBlank() || classId.isBlank()) return null
        return when (val http = get("/api/v1/live-class/active-session?classId=${encode(classId)}", accessToken)) {
            is HttpJson.Failed -> null
            is HttpJson.Ok -> {
                try {
                    val trimmed = http.json.trim()
                    if (trimmed.isEmpty() || trimmed == "null") return null
                    val root = JsonParser.parseString(trimmed).asJsonObject
                    val sessionId = root.get("sessionId")?.takeIf { !it.isJsonNull }?.asString ?: return null
                    val isActive = root.get("isActive")?.takeIf { !it.isJsonNull }?.asBoolean ?: true
                    if (!isActive) return null
                    val startedAt = root.get("startedAt")?.takeIf { !it.isJsonNull }?.asString
                    val studentCount = root.getAsJsonArray("students")?.size()
                        ?: root.get("studentCount")?.takeIf { !it.isJsonNull }?.asInt
                        ?: 0
                    ActiveLiveSessionInfo(
                        sessionId = sessionId,
                        isActive = isActive,
                        startedAt = startedAt,
                        studentCount = studentCount
                    )
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    suspend fun sessionJson(accessToken: String, sessionId: String): String? {
        return when (val http = get("/api/v1/live-class/${encode(sessionId)}/session", accessToken)) {
            is HttpJson.Ok -> http.json
            is HttpJson.Failed -> null
        }
    }

    suspend fun postJson(accessToken: String, path: String, body: Map<String, Any?>): String {
        return when (val http = post(path, gson.toJson(body), accessToken)) {
            is HttpJson.Ok -> http.json
            is HttpJson.Failed -> throw LiveClassCallException(http.message)
        }
    }

    private fun sessionIdFrom(json: String): String? {
        return try {
            JsonParser.parseString(json).asJsonObject.get("sessionId")?.asString
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun get(path: String, bearer: String): HttpJson = exchange(
        Request.Builder().url(baseUrl + path).header("Authorization", "Bearer $bearer").get().build()
    )

    private suspend fun post(path: String, json: String, bearer: String): HttpJson = exchange(
        Request.Builder()
            .url(baseUrl + path)
            .header("Authorization", "Bearer $bearer")
            .post(json.toRequestBody(JSON))
            .build()
    )

    private suspend fun exchange(request: Request): HttpJson = withContext(Dispatchers.IO) {
        try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    HttpJson.Failed(errorMessage(text, "Request failed (${response.code})"), response.code)
                } else {
                    HttpJson.Ok(text, response.code)
                }
            }
        } catch (_: IOException) {
            HttpJson.Failed("Can't reach the school server at $baseUrl.")
        }
    }

    private fun errorMessage(json: String, fallback: String): String {
        return try {
            JsonParser.parseString(json).asJsonObject
                .getAsJsonObject("error")
                ?.get("message")
                ?.asString
                ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    private fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")

    private sealed class HttpJson {
        data class Ok(val json: String, val code: Int) : HttpJson()
        data class Failed(val message: String, val code: Int? = null) : HttpJson()
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}

class LiveClassCallException(message: String, val httpCode: Int? = null) : Exception(message)
