package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

// ── Knowledge base picker: Standard -> Medium -> Subject -> Book -> Chapter -> Topic ──

data class AiStandard(val id: String, val value: Int)
data class AiMedium(val name: String)
data class AiSubject(val name: String)
data class AiBook(val id: String, val title: String)
data class AiTopic(val id: String, val name: String)
data class AiChapter(val id: String, val name: String, val chapterNumber: Int, val topics: List<AiTopic>)

// ── Lesson Planner: POST /api/v1/ai-teacher/lesson-plans ──────────────────────

data class AiTeachingStep(val stepTitle: String, val durationMinutes: Int, val description: String)

data class AiLessonPlan(
    val generationId: String,
    val topicId: String,
    val learningObjectives: List<String>,
    val teachingFlow: List<AiTeachingStep>,
    val classroomActivities: List<String>,
    val homework: List<String>,
    val assignmentIdeas: List<String>,
    val expectedLearningOutcomes: List<String>,
    val createdAt: String?
)

data class AiSavedLessonPlan(
    val resourceId: String,
    val fileUrl: String,
    val title: String
)

// ── Quiz Generator: POST /api/v1/ai-teacher/quizzes ────────────────────────────

sealed class AiQuizQuestion {
    abstract val question: String
    abstract val explanation: String?

    data class Mcq(
        override val question: String,
        val options: List<String>,
        val correctOptionIndex: Int,
        override val explanation: String?
    ) : AiQuizQuestion()

    data class TrueFalse(
        override val question: String,
        val correctAnswer: Boolean,
        override val explanation: String?
    ) : AiQuizQuestion()
}

data class AiQuiz(
    val generationId: String,
    val topicId: String,
    val questionType: String,
    val difficulty: String,
    val questions: List<AiQuizQuestion>,
    val createdAt: String?
)

// ── Explain: POST /api/v1/ai-teacher/explanations ──────────────────────────────

data class AiExplainSection(val heading: String, val body: String)

data class AiExplanation(
    val generationId: String,
    val topicId: String,
    val level: String,
    val title: String,
    val sections: List<AiExplainSection>,
    val examples: List<String>,
    val createdAt: String?
)

// ── Parsing ─────────────────────────────────────────────────────────────────

fun parseStandards(json: String): ApiCall<List<AiStandard>> = parseAiList(json) { obj ->
    val id = obj.str("id") ?: return@parseAiList null
    val value = obj.int("value") ?: return@parseAiList null
    AiStandard(id, value)
}

fun parseMediums(json: String): ApiCall<List<AiMedium>> = parseAiList(json) { obj ->
    AiMedium(obj.str("name") ?: obj.str("label") ?: return@parseAiList null)
}

fun parseSubjects(json: String): ApiCall<List<AiSubject>> = parseAiList(json) { obj ->
    AiSubject(obj.str("name") ?: obj.str("label") ?: return@parseAiList null)
}

fun parseBooks(json: String): ApiCall<List<AiBook>> = parseAiList(json) { obj ->
    val id = obj.str("id") ?: return@parseAiList null
    AiBook(id, (obj.str("title") ?: obj.str("name") ?: "Book").sanitizeLabel())
}

fun parseTopicTree(json: String): ApiCall<List<AiChapter>> = parseAiList(json) { obj ->
    val id = obj.str("id") ?: return@parseAiList null
    val name = (obj.str("name") ?: obj.str("title") ?: "Chapter").sanitizeLabel()
    val chapterNumber = obj.int("chapterNumber") ?: 0
    val topics = obj.getAsJsonArray("topics")?.mapNotNull { topicEl ->
        if (!topicEl.isJsonObject) return@mapNotNull null
        val topicObj = topicEl.asJsonObject
        val topicId = topicObj.str("id") ?: return@mapNotNull null
        AiTopic(topicId, (topicObj.str("name") ?: topicObj.str("title") ?: "Topic").sanitizeLabel())
    }.orEmpty()
    AiChapter(id, name, chapterNumber, topics)
}

fun parseLessonPlan(json: String): ApiCall<AiLessonPlan> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val topicId = root.str("topicId") ?: return ApiCall.Err("The server did not return a topic")
        val teachingFlow = root.getAsJsonArray("teachingFlow")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val step = el.asJsonObject
            AiTeachingStep(
                stepTitle = step.str("stepTitle") ?: return@mapNotNull null,
                durationMinutes = step.int("durationMinutes") ?: 0,
                description = step.str("description").orEmpty()
            )
        }.orEmpty()
        ApiCall.Ok(
            AiLessonPlan(
                generationId = root.str("generationId").orEmpty(),
                topicId = topicId,
                learningObjectives = root.strArray("learningObjectives"),
                teachingFlow = teachingFlow,
                classroomActivities = root.strArray("classroomActivities"),
                homework = root.strArray("homework"),
                assignmentIdeas = root.strArray("assignmentIdeas"),
                expectedLearningOutcomes = root.strArray("expectedLearningOutcomes"),
                createdAt = root.str("createdAt")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed lesson plan response")
    }
}

fun parseRegeneratedLessonPlanSection(
    json: String,
    section: String,
    current: AiLessonPlan
): ApiCall<AiLessonPlan> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val updated = when (section) {
            "learningObjectives" -> current.copy(learningObjectives = root.strArray("learningObjectives"))
            "teachingFlow" -> {
                val flow = root.getAsJsonArray("teachingFlow")?.mapNotNull { el ->
                    if (!el.isJsonObject) return@mapNotNull null
                    val step = el.asJsonObject
                    AiTeachingStep(
                        stepTitle = step.str("stepTitle") ?: return@mapNotNull null,
                        durationMinutes = step.int("durationMinutes") ?: 0,
                        description = step.str("description").orEmpty()
                    )
                }.orEmpty()
                current.copy(teachingFlow = flow)
            }
            "classroomActivities" -> current.copy(classroomActivities = root.strArray("classroomActivities"))
            "homework" -> current.copy(homework = root.strArray("homework"))
            "assignmentIdeas" -> current.copy(assignmentIdeas = root.strArray("assignmentIdeas"))
            "expectedLearningOutcomes" -> current.copy(expectedLearningOutcomes = root.strArray("expectedLearningOutcomes"))
            else -> current
        }
        ApiCall.Ok(updated)
    } catch (_: Exception) {
        ApiCall.Err("Malformed section response")
    }
}

fun parseSavedLessonPlan(json: String): ApiCall<AiSavedLessonPlan> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        ApiCall.Ok(
            AiSavedLessonPlan(
                resourceId = root.str("resourceId").orEmpty(),
                fileUrl = root.str("fileUrl").orEmpty(),
                title = root.str("title").orEmpty()
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed save response")
    }
}

fun parseQuiz(json: String): ApiCall<AiQuiz> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val topicId = root.str("topicId") ?: return ApiCall.Err("The server did not return a topic")
        val questions = root.getAsJsonArray("questions")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val q = el.asJsonObject
            val question = q.str("question") ?: return@mapNotNull null
            val explanation = q.str("explanation")
            when (q.str("type")) {
                "TRUE_FALSE" -> AiQuizQuestion.TrueFalse(
                    question = question,
                    correctAnswer = q.get("correctAnswer")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: true,
                    explanation = explanation
                )
                else -> AiQuizQuestion.Mcq(
                    question = question,
                    options = q.getAsJsonArray("options")?.mapNotNull { it.takeIf { v -> v.isJsonPrimitive }?.asString }.orEmpty(),
                    correctOptionIndex = q.int("correctOptionIndex") ?: 0,
                    explanation = explanation
                )
            }
        }.orEmpty()
        if (questions.isEmpty()) return ApiCall.Err("The generator returned no questions")
        ApiCall.Ok(
            AiQuiz(
                generationId = root.str("generationId").orEmpty(),
                topicId = topicId,
                questionType = root.str("questionType").orEmpty(),
                difficulty = root.str("difficulty").orEmpty(),
                questions = questions,
                createdAt = root.str("createdAt")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed quiz response")
    }
}

fun parseExplanation(json: String): ApiCall<AiExplanation> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val topicId = root.str("topicId") ?: return ApiCall.Err("The server did not return a topic")
        val sections = root.getAsJsonArray("sections")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val section = el.asJsonObject
            AiExplainSection(
                heading = section.str("heading") ?: return@mapNotNull null,
                body = section.str("body").orEmpty()
            )
        }.orEmpty()
        ApiCall.Ok(
            AiExplanation(
                generationId = root.str("generationId").orEmpty(),
                topicId = topicId,
                level = root.str("level").orEmpty(),
                title = root.str("title").orEmpty(),
                sections = sections,
                examples = root.strArray("examples"),
                createdAt = root.str("createdAt")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed explanation response")
    }
}

/** Some KB titles carry stray newlines from source extraction; collapse to a single display line. */
private fun String.sanitizeLabel(): String = replace(Regex("\\s+"), " ").trim()

// ── Internal helpers (mirrors PanelJson.kt's JsonObject helpers) ──────────────

private fun <T> parseAiList(json: String, mapper: (JsonObject) -> T?): ApiCall<List<T>> {
    return try {
        val array = aiJsonArray(json) ?: return ApiCall.Err("The server did not return a list")
        ApiCall.Ok(array.mapNotNull { el -> if (el.isJsonObject) mapper(el.asJsonObject) else null })
    } catch (_: Exception) {
        ApiCall.Err("Malformed response from the server")
    }
}

private fun aiJsonArray(json: String): JsonArray? {
    if (json.isBlank()) return null
    val root = JsonParser.parseString(json)
    return when {
        root.isJsonArray -> root.asJsonArray
        root.isJsonObject -> {
            val obj = root.asJsonObject
            listOf("items", "data", "results").firstNotNullOfOrNull { key ->
                obj.get(key)?.takeIf { it.isJsonArray }?.asJsonArray
            }
        }
        else -> null
    }
}

private fun JsonObject.strArray(name: String): List<String> {
    val value = get(name) ?: return emptyList()
    if (value.isJsonNull || !value.isJsonArray) return emptyList()
    return value.asJsonArray.mapNotNull { it.takeIf { v -> v.isJsonPrimitive }?.asString }
}

private fun JsonObject.obj(name: String): JsonObject? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonObject) return null
    return value.asJsonObject
}

private fun JsonObject.str(name: String): String? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return value.asString
}

private fun JsonObject.int(name: String): Int? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asInt
    } catch (_: Exception) {
        null
    }
}
