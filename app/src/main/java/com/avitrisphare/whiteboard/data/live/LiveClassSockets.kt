package com.avitrisphare.whiteboard.data.live

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Session, engagement, collaborative canvas, and student-whiteboard sockets.
 * Session and engagement require the teacher panel token. Canvas sockets follow
 * the same subscribe envelopes the student app already speaks.
 */
class LiveClassSockets(private val client: OkHttpClient) {
    private val openSockets = CopyOnWriteArrayList<WebSocket>()

    fun connect(
        httpBase: String,
        accessToken: String,
        sessionId: String,
        onEvent: (type: String, payload: JsonObject?) -> Unit
    ) {
        close()
        val wsBase = httpBase.trimEnd('/').replace(Regex("^http"), "ws")
        val tokenQuery = "?token=${java.net.URLEncoder.encode(accessToken, "UTF-8")}"
        open(wsBase + "/ws/live-class-session" + tokenQuery, onEvent) {
            """{"type":"session:subscribe","sessionId":${quote(sessionId)}}"""
        }
        open(wsBase + "/ws/live-class-engagement" + tokenQuery, onEvent) {
            """{"type":"engagement:subscribe","sessionId":${quote(sessionId)},"payload":{"role":"panel"}}"""
        }
        open(wsBase + "/ws/collaborative-canvas" + tokenQuery, onEvent) {
            """{"type":"canvas:subscribe","sessionId":${quote(sessionId)},"payload":{"role":"panel"}}"""
        }
        open(wsBase + "/ws/student-whiteboard" + tokenQuery, onEvent) {
            """{"type":"swb:subscribe","sessionId":${quote(sessionId)},"payload":{"role":"panel"}}"""
        }
    }

    fun close() {
        openSockets.forEach { socket ->
            try {
                socket.close(1000, "end")
            } catch (_: Exception) {
                // The socket may already be gone.
            }
        }
        openSockets.clear()
    }

    private fun open(url: String, onEvent: (String, JsonObject?) -> Unit, hello: () -> String) {
        val request = Request.Builder().url(url).build()
        val socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(hello())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = JsonParser.parseString(text).asJsonObject
                    val type = root.get("type")?.asString ?: return
                    val payload = root.get("payload")?.takeIf { it.isJsonObject }?.asJsonObject
                    onEvent(type, payload)
                } catch (_: Exception) {
                    // Ignore a malformed frame.
                }
            }
        })
        openSockets.add(socket)
    }

    private fun quote(value: String): String {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }
}
