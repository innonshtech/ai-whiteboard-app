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

/** POST /api/v1/ai-summarizer/summarize — multimodal whiteboard → revision materials. */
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
        val ext = imageMimeType.substringAfterLast('/', "png")
        val body = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            addFormDataPart(
                "image",
                "whiteboard.$ext",
                imageBytes.toRequestBody(imageMimeType.toMediaType())
            )
            if (!className.isNullOrBlank()) {
                addFormDataPart("className", className)
            }
        }.build()

        return when (val http = postMultipart("/api/v1/ai-summarizer/summarize", body, bearer)) {
            is HttpResult.Failed -> ApiCall.Err(http.message)
            is HttpResult.Body -> parseSummarizerResponse(http.json)
        }
    }

    private suspend fun postMultipart(path: String, body: MultipartBody, bearer: String?): HttpResult {
        val builder = Request.Builder().url(baseUrl + path).post(body)
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        val longClient = client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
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
}