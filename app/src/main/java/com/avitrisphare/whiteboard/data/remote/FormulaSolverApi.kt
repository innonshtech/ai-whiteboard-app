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
 * AI Formula Solver: reads a handwritten or typed math/chemistry problem (text or a photo) and
 * returns a full worked solution with numbered steps. Gemini-backed classification plus — where
 * one fits — a deterministic engine; see avitrisphare.webapi's formula-solver module.
 */
class FormulaSolverApi(
    private val client: OkHttpClient,
    private val baseUrl: String
) {
    /** Exactly one of [text]/[imageBytes] must be set, matching the endpoint's own contract. */
    suspend fun solve(
        text: String?,
        imageBytes: ByteArray?,
        imageMimeType: String,
        bearer: String
    ): ApiCall<FormulaSolveResult> {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            if (imageBytes != null) {
                addFormDataPart(
                    "image",
                    "equation.${imageMimeType.substringAfterLast('/', "png")}",
                    imageBytes.toRequestBody(imageMimeType.toMediaType())
                )
            } else {
                addFormDataPart("text", text.orEmpty())
            }
        }.build()

        return when (val http = postMultipart("/api/v1/formula-solver/solve", body, bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseFormulaSolveResult(http.json)
        }
    }

    private suspend fun postMultipart(path: String, body: MultipartBody, bearer: String?): HttpResult {
        val builder = Request.Builder().url(baseUrl + path).post(body)
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        // Two sequential Gemini calls server-side (classify, then solve/explain) can take a
        // while — well past the default client timeouts used for quick lookups elsewhere.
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
