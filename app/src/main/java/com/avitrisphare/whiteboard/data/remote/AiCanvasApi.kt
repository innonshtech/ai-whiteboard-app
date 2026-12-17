package com.avitrisphare.whiteboard.data.remote

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Gemini-backed, free-text AI canvas endpoints (Mind Map today; Diagram and Worksheet follow the
 * same shape). Unlike AiTeacherApi, these take a typed topic directly rather than a Knowledge
 * Base topicId.
 */
class AiCanvasApi(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val gson: Gson = Gson()
) {
    suspend fun generateMindMap(
        topic: String,
        type: AiMindMapType,
        bearer: String
    ): ApiCall<AiMindMapResult> {
        val body = gson.toJson(mapOf("topic" to topic, "type" to type.name))
        return when (val http = post("/api/v1/ai-canvas/mind-maps", body, bearer)) {
            is HttpResult.Failed -> ApiCall.Err(http.message)
            is HttpResult.Body -> parseMindMap(http.json)
        }
    }

    suspend fun generateDiagram(topic: String, bearer: String): ApiCall<AiDiagramResult> {
        val body = gson.toJson(mapOf("topic" to topic))
        return when (val http = post("/api/v1/ai-canvas/diagrams", body, bearer)) {
            is HttpResult.Failed -> ApiCall.Err(http.message)
            is HttpResult.Body -> parseDiagram(http.json)
        }
    }

    suspend fun generateWorksheet(
        topic: String,
        className: String,
        board: String,
        questionTypes: List<AiWorksheetQuestionType>,
        numberOfQuestions: Int,
        marksPerQuestion: Float,
        bearer: String
    ): ApiCall<AiWorksheetResult> {
        val body = gson.toJson(
            mapOf(
                "topic" to topic,
                "className" to className,
                "board" to board,
                "questionTypes" to questionTypes.map { it.name },
                "numberOfQuestions" to numberOfQuestions,
                "marksPerQuestion" to marksPerQuestion
            )
        )
        return when (val http = post("/api/v1/ai-canvas/worksheets", body, bearer)) {
            is HttpResult.Failed -> ApiCall.Err(http.message)
            is HttpResult.Body -> parseWorksheet(http.json)
        }
    }

    private suspend fun post(path: String, json: String, bearer: String? = null): HttpResult {
        val builder = Request.Builder()
            .url(baseUrl + path)
            .post(json.toRequestBody(JSON))
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        return exchange(builder.build())
    }

    private suspend fun exchange(request: Request): HttpResult = withContext(Dispatchers.IO) {
        try {
            client.newCall(request).execute().use { response ->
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
