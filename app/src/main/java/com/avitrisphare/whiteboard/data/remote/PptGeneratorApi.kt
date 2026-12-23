package com.avitrisphare.whiteboard.data.remote

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * AI PPT Generator: turns a topic into a complete, editable slide deck — a title slide, content
 * slides (3-5 bullets each) and a summary slide — built server-side into a real .pptx + an
 * equivalent .pdf, with one PNG preview per slide for opening the deck on the whiteboard. See
 * avitrisphare.webapi's ppt-generator module.
 */
class PptGeneratorApi(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val gson: Gson = Gson()
) {
    suspend fun generate(
        topic: String,
        className: String,
        slideCount: Int,
        includeImages: Boolean,
        style: PptStyle,
        bearer: String
    ): ApiCall<PptGenerationResult> {
        val body = gson.toJson(
            mapOf(
                "topic" to topic,
                "className" to className,
                "slideCount" to slideCount,
                "includeImages" to includeImages,
                "style" to style.name
            )
        )
        return when (val http = post("/api/v1/ppt-generator/generate", body, bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parsePptGeneration(http.json)
        }
    }

    /**
     * Fetches the raw bytes of a signed download URL (the .pptx/.pdf/slide-image URLs the
     * server returns) — these are plain, pre-authorized S3 links, so no bearer token is sent.
     */
    suspend fun downloadBytes(url: String): ApiCall<ByteArray> = withContext(Dispatchers.IO) {
        try {
            client.newCall(Request.Builder().url(url).get().build()).execute().use { response ->
                val body = response.body
                if (!response.isSuccessful || body == null) {
                    ApiCall.Err("Download failed (${response.code})")
                } else {
                    ApiCall.Ok(body.bytes())
                }
            }
        } catch (e: IOException) {
            ApiCall.Err("Download failed: ${e.message ?: "network error"}")
        }
    }

    private suspend fun post(path: String, json: String, bearer: String? = null): HttpResult {
        val builder = Request.Builder()
            .url(baseUrl + path)
            .post(json.toRequestBody(JSON))
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        // Drafting the deck, building the .pptx/.pdf and rendering every slide preview all
        // happen in this one request — well past the default timeouts used for quick lookups.
        val longTimeoutClient = client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
        return exchange(builder.build(), longTimeoutClient)
    }

    private suspend fun exchange(request: Request, httpClient: OkHttpClient): HttpResult =
        withContext(Dispatchers.IO) {
            try {
                httpClient.newCall(request).execute().use { response ->
                    val text = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        HttpResult.Failed(apiErrFromHttp(text, response.code))
                    } else {
                        HttpResult.Body(text)
                    }
                }
            } catch (_: IOException) {
                HttpResult.Failed(
                    ApiCall.Err(
                        "Can't reach the school server at $baseUrl. Start avitrisphare.webapi and check this panel can see it.",
                    ),
                )
            }
        }

    private sealed class HttpResult {
        data class Body(val json: String) : HttpResult()
        data class Failed(val err: ApiCall.Err) : HttpResult()
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
