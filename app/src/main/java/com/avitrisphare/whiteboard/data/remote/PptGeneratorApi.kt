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

/** POST /api/v1/ppt-generator/generate */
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
    ): ApiCall<PptGenerateResult> {
        val body = gson.toJson(
            mapOf(
                "topic" to topic,
                "className" to className,
                "slideCount" to slideCount.coerceIn(5, 20),
                "includeImages" to includeImages,
                "style" to style.name
            )
        )
        return when (val http = post("/api/v1/ppt-generator/generate", body, bearer)) {
            is HttpResult.Failed -> ApiCall.Err(http.message)
            is HttpResult.Body -> parsePptGenerateResponse(http.json)
        }
    }

    private suspend fun post(path: String, json: String, bearer: String?): HttpResult {
        val builder = Request.Builder()
            .url(baseUrl + path)
            .post(json.toRequestBody(JSON))
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        val longClient = client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(120, TimeUnit.SECONDS)
            .build()
        return exchange(builder.build(), longClient)
    }

    private suspend fun exchange(request: Request, httpClient: OkHttpClient): HttpResult =
        withContext(Dispatchers.IO) {
            try {
                httpClient.newCall(request).execute().use { response ->
                    val text = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        HttpResult.Failed(parseErrorMessage(text, "Request failed (${response.code})"))
                    } else {
                        HttpResult.Body(text)
                    }
                }
            } catch (_: IOException) {
                HttpResult.Failed(
                    "Can't reach the school server at $baseUrl. Start avitrisphare.webapi and check this panel can see it."
                )
            }
        }

    private sealed class HttpResult {
        data class Body(val json: String) : HttpResult()
        data class Failed(val message: String) : HttpResult()
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}