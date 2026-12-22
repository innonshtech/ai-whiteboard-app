package com.avitrisphare.whiteboard.presentation.virtuallab

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostCommand
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostEvent
import com.google.gson.Gson
import com.google.gson.JsonParser
import java.io.ByteArrayInputStream

object VirtualLabAssetOrigin {
    // Must not end in ".local": Android resolves that suffix via mDNS and, since an
    // April 2022 platform change, refuses to resolve it at all on mobile data or with
    // any VPN active — the request falls through to a real (failing) network lookup on
    // those real devices even though this host is always fully intercepted below and
    // never actually needs resolving. Use the domain Google reserves for exactly this.
    const val HOST = "appassets.androidplatform.net"
    const val BASE_URL = "https://$HOST/"

    fun buildLabUrl(assetPath: String, teacherMode: Boolean): String {
        val cleanPath = assetPath.trimStart('/')
        return if (teacherMode) "$BASE_URL$cleanPath?teacherMode=1" else "$BASE_URL$cleanPath"
    }
}

class VirtualLabJsInterface(
    private val onEvent: (VirtualLabHostEvent) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun postMessage(rawJson: String) {
        if (rawJson.isBlank()) return
        val parsed = parseHostEvent(rawJson) ?: return
        mainHandler.post { onEvent(parsed) }
    }

    companion object {
        fun parseHostEvent(rawJson: String): VirtualLabHostEvent? {
            return runCatching {
                val obj = JsonParser.parseString(rawJson).asJsonObject
                val type = obj.get("type")?.asString.orEmpty()
                val labId = obj.get("labId")?.asString.orEmpty()
                when (type) {
                    "lab_ready" -> VirtualLabHostEvent.LabReady(
                        labId = labId,
                        title = obj.get("title")?.asString.orEmpty(),
                        version = obj.get("version")?.asString ?: "1.0",
                        supportsTeacherMode = obj.get("supportsTeacherMode")?.asBoolean ?: true
                    )
                    "state_changed" -> VirtualLabHostEvent.StateChanged(
                        labId = labId,
                        variables = jsonObjToStringMap(obj.getAsJsonObject("variables")),
                        measurements = jsonObjToStringMap(obj.getAsJsonObject("measurements"))
                    )
                    "observation" -> VirtualLabHostEvent.ObservationRecorded(
                        labId = labId,
                        timestampMs = obj.get("timestamp")?.asLong ?: System.currentTimeMillis(),
                        values = jsonObjToStringMap(obj.getAsJsonObject("values")),
                        summary = obj.get("summary")?.asString.orEmpty()
                    )
                    "lab_error" -> VirtualLabHostEvent.LabError(
                        labId = labId,
                        message = obj.get("message")?.asString ?: "Simulation error"
                    )
                    else -> null
                }
            }.getOrNull()
        }

        private fun jsonObjToStringMap(obj: com.google.gson.JsonObject?): Map<String, String> {
            if (obj == null) return emptyMap()
            val out = LinkedHashMap<String, String>(obj.size())
            for ((key, value) in obj.entrySet()) {
                out[key] = if (value == null || value.isJsonNull) "" else value.asString
            }
            return out
        }
    }
}

object VirtualLabWebViewBridge {
    private val gson = Gson()

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(
        webView: WebView,
        context: Context,
        onEvent: (VirtualLabHostEvent) -> Unit,
        onPageStarted: () -> Unit,
        onPageFinished: () -> Unit,
        onLoadFailed: (String) -> Unit
    ) {
        webView.setBackgroundColor(0xFF0B1120.toInt())
        if (com.avitrisphare.whiteboard.BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        keepWebViewInvalidating(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            databaseEnabled = false
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_NO_CACHE
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }

        webView.removeJavascriptInterface("VirtualLabHost")
        webView.addJavascriptInterface(VirtualLabJsInterface(onEvent), "VirtualLabHost")

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                if (consoleMessage?.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    android.util.Log.w(
                        "VirtualLabWeb",
                        "${consoleMessage.sourceId()}:${consoleMessage.lineNumber()} ${consoleMessage.message()}"
                    )
                }
                return super.onConsoleMessage(consoleMessage)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url ?: return blockedResponse()
                if (url.host != VirtualLabAssetOrigin.HOST) {
                    // Strictly offline: block external network traffic from inside lab containers
                    return blockedResponse()
                }
                val relPath = url.path?.trimStart('/')?.substringBefore('?')?.substringBefore('#')
                    ?: return notFoundResponse()
                if (relPath.isBlank() || relPath.contains("..")) return blockedResponse()
                val assetFullPath = "virtuallabs/$relPath"
                return runCatching {
                    val stream = context.assets.open(assetFullPath)
                    assetResponse(relPath, stream)
                }.getOrElse {
                    android.util.Log.w("VirtualLabWeb", "Missing offline lab asset: $assetFullPath")
                    notFoundResponse()
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val host = request?.url?.host
                return host != VirtualLabAssetOrigin.HOST
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                onPageStarted()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                onPageFinished()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    onLoadFailed(error?.description?.toString() ?: "Unable to load simulation")
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request?.isForMainFrame == true) {
                    val status = errorResponse?.statusCode ?: 0
                    onLoadFailed(
                        if (status > 0) "Unable to load simulation (HTTP $status)"
                        else "Unable to load simulation"
                    )
                }
            }
        }
    }

    fun sendCommand(webView: WebView, command: VirtualLabHostCommand) {
        val payload = when (command) {
            is VirtualLabHostCommand.SetVariable -> mapOf(
                "type" to "set_variable",
                "key" to command.key,
                "value" to command.value
            )
            is VirtualLabHostCommand.SetVariables -> mapOf(
                "type" to "set_variables",
                "values" to command.values
            )
            VirtualLabHostCommand.Reset -> mapOf("type" to "reset")
            is VirtualLabHostCommand.SetTeacherMode -> mapOf(
                "type" to "set_teacher_mode",
                "enabled" to command.enabled
            )
            VirtualLabHostCommand.RecordObservation -> mapOf("type" to "record_observation")
            VirtualLabHostCommand.Pause -> mapOf("type" to "pause")
            VirtualLabHostCommand.Resume -> mapOf("type" to "resume")
        }
        val jsonLiteral = gson.toJson(gson.toJson(payload))
        val script = "window.VirtualLab && window.VirtualLab.onHostCommand($jsonLiteral);"
        webView.post {
            webView.evaluateJavascript(script, null)
        }
    }

    private fun mimeTypeFor(path: String): String {
        val clean = path.substringBefore('?').substringBefore('#').lowercase()
        return when {
            clean.endsWith(".html") -> "text/html"
            clean.endsWith(".js") || clean.endsWith(".mjs") -> "application/javascript"
            clean.endsWith(".css") -> "text/css"
            clean.endsWith(".json") -> "application/json"
            clean.endsWith(".svg") -> "image/svg+xml"
            clean.endsWith(".png") -> "image/png"
            clean.endsWith(".jpg") || clean.endsWith(".jpeg") -> "image/jpeg"
            else -> "text/plain"
        }
    }

    private fun assetResponse(path: String, stream: java.io.InputStream): WebResourceResponse {
        val mime = mimeTypeFor(path)
        val encoding = if (mime.startsWith("text/") || mime == "application/javascript" || mime == "application/json") {
            "UTF-8"
        } else {
            null
        }
        return WebResourceResponse(
            mime,
            encoding,
            200,
            "OK",
            mapOf(
                "Cache-Control" to "no-store",
                "Access-Control-Allow-Origin" to "*"
            ),
            stream
        )
    }

    private fun notFoundResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))

    private fun blockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "UTF-8", 403, "Offline Only", emptyMap(), ByteArrayInputStream(ByteArray(0)))

    /**
     * Jetpack Compose's AndroidView only syncs a WebView's *first* composited frame into the
     * host surface; a WebView's own Chromium compositor then updates asynchronously (e.g. the
     * rAF-driven canvas loop here) without tripping Compose's normal invalidation path, so later
     * frames never reach the screen. Forcing an invalidate() every choreographer tick while the
     * view is attached keeps pulling fresh frames in. The same desync can strand a sibling
     * Compose overlay (e.g. the loading spinner) mid-transition once its visibility flips off,
     * so this also invalidates the root view each tick to force the whole screen to redraw.
     */
    private fun keepWebViewInvalidating(webView: WebView) {
        webView.addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
            private var callback: android.view.Choreographer.FrameCallback? = null

            override fun onViewAttachedToWindow(v: android.view.View) {
                val frameCallback = object : android.view.Choreographer.FrameCallback {
                    override fun doFrame(frameTimeNanos: Long) {
                        v.invalidate()
                        v.rootView.invalidate()
                        android.view.Choreographer.getInstance().postFrameCallback(this)
                    }
                }
                callback = frameCallback
                android.view.Choreographer.getInstance().postFrameCallback(frameCallback)
            }

            override fun onViewDetachedFromWindow(v: android.view.View) {
                callback?.let { android.view.Choreographer.getInstance().removeFrameCallback(it) }
                callback = null
            }
        })
    }
}
