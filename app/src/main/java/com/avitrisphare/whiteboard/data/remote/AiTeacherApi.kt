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
 * Gemini-backed, Knowledge-Base-grounded AI Teacher endpoints: the picker reads
 * (Standard/Medium/Subject/Book/Chapter/Topic) and the three generation calls.
 */
class AiTeacherApi(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val gson: Gson = Gson()
) {
    suspend fun getStandards(): ApiCall<List<AiStandard>> = getList("/api/v1/standards", ::parseStandards)

    suspend fun getMediums(): ApiCall<List<AiMedium>> = getList("/api/v1/mediums", ::parseMediums)

    suspend fun getSubjects(): ApiCall<List<AiSubject>> = getList("/api/v1/subjects", ::parseSubjects)

    suspend fun getBooks(mediumName: String, grade: Int, subjectName: String): ApiCall<List<AiBook>> {
        val path = "/api/v1/books?mediumName=${encode(mediumName)}&grade=$grade&subjectName=${encode(subjectName)}"
        return getList(path, ::parseBooks)
    }

    suspend fun getTopicTree(bookId: String): ApiCall<List<AiChapter>> =
        getList("/api/v1/books/$bookId/topic-tree", ::parseTopicTree)

    suspend fun generateLessonPlan(
        topicId: String,
        durationMinutes: Int = 40,
        bearer: String,
        level: String = "intermediate"
    ): ApiCall<AiLessonPlan> {
        val body = gson.toJson(
            mapOf(
                "topicId" to topicId,
                "durationMinutes" to durationMinutes,
                "level" to level.lowercase(java.util.Locale.ROOT)
            )
        )
        return when (val http = post("/api/v1/ai-teacher/lesson-plans", body, bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseLessonPlan(http.json)
        }
    }

    suspend fun regenerateLessonPlanSection(
        topicId: String,
        durationMinutes: Int,
        section: String,
        current: AiLessonPlan,
        bearer: String,
        level: String = "intermediate"
    ): ApiCall<AiLessonPlan> {
        val body = gson.toJson(
            mapOf(
                "topicId" to topicId,
                "durationMinutes" to durationMinutes,
                "level" to level.lowercase(java.util.Locale.ROOT),
                "section" to section
            )
        )
        return when (val http = post("/api/v1/ai-teacher/lesson-plans/regenerate-section", body, bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseRegeneratedLessonPlanSection(http.json, section, current)
        }
    }

    suspend fun saveLessonPlan(
        topicId: String,
        title: String,
        durationMinutes: Int,
        plan: AiLessonPlan,
        pdfBase64: String?,
        bearer: String
    ): ApiCall<AiSavedLessonPlan> {
        val payload = linkedMapOf<String, Any>(
            "topicId" to topicId,
            "title" to title,
            "durationMinutes" to durationMinutes,
            "plan" to mapOf(
                "learningObjectives" to plan.learningObjectives,
                "teachingFlow" to plan.teachingFlow.map {
                    mapOf(
                        "stepTitle" to it.stepTitle,
                        "durationMinutes" to it.durationMinutes,
                        "description" to it.description
                    )
                },
                "classroomActivities" to plan.classroomActivities,
                "homework" to plan.homework,
                "assignmentIdeas" to plan.assignmentIdeas,
                "expectedLearningOutcomes" to plan.expectedLearningOutcomes
            )
        )
        if (!pdfBase64.isNullOrBlank()) {
            payload["pdfBase64"] = pdfBase64
        }
        return when (val http = post("/api/v1/ai-teacher/lesson-plans/save", gson.toJson(payload), bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseSavedLessonPlan(http.json)
        }
    }

    suspend fun generateQuiz(
        topicId: String,
        questionType: String,
        count: Int,
        difficulty: String,
        bearer: String
    ): ApiCall<AiQuiz> {
        val body = gson.toJson(
            mapOf(
                "topicId" to topicId,
                "questionType" to questionType,
                "count" to count,
                "difficulty" to difficulty
            )
        )
        return when (val http = post("/api/v1/ai-teacher/quizzes", body, bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseQuiz(http.json)
        }
    }

    suspend fun generateExplanation(topicId: String, level: String, bearer: String): ApiCall<AiExplanation> {
        val body = gson.toJson(mapOf("topicId" to topicId, "level" to level))
        return when (val http = post("/api/v1/ai-teacher/explanations", body, bearer)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseExplanation(http.json)
        }
    }

    private suspend fun <T> getList(path: String, parser: (String) -> ApiCall<List<T>>): ApiCall<List<T>> {
        return when (val http = get(path)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parser(http.json)
        }
    }

    private suspend fun get(path: String): HttpResult {
        val request = Request.Builder().url(baseUrl + path).get().build()
        return exchange(request)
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

    private fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
