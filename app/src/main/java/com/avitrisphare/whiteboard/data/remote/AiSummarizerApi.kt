package com.avitrisphare.whiteboard.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * AI Summarizer: a photo or screenshot of the taught whiteboard (or a teacher-selected region
 * of it) in, a full set of revision materials out — revision notes, flash cards, a formula
 * sheet, and exam-focused notes. Gemini-vision-backed, single call; see
 * avitrisphare.webapi's ai-summarizer module.
 */
class AiSummarizerApi(
    private val client: OkHttpClient,
    private val baseUrl: String
) {
    suspend fun summarize(
        imageBytes: ByteArray,
        imageMimeType: String,
        className: String?,
        bearer: String
    ): ApiCall<SummarizerResult> {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            addFormDataPart(
                "image",
                "board.${imageMimeType.substringAfterLast('/', "png")}",
                imageBytes.toRequestBody(imageMimeType.toMediaType())
            )
            if (!className.isNullOrBlank()) addFormDataPart("className", className)
        }.build()

        return when (val http = postMultipart("/api/v1/ai-summarizer/summarize", body, bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseSummarizerResult(http.json)
        }
    }

    private suspend fun postMultipart(path: String, body: MultipartBody, bearer: String?): HttpResult {
        val builder = Request.Builder().url(baseUrl + path).post(body)
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        // A single Gemini vision call reading a full-board photo can take a while — well past
        // the default timeouts used for quick lookups elsewhere.
        val longTimeoutClient = client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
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
}
