package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonObject
import com.google.gson.JsonParser

// ── AI Canvas (free-text, non-Knowledge-Base tools): Mind Map / Diagram / Worksheet ──

enum class AiMindMapType { MIND_MAP, CONCEPT_MAP, FLOWCHART, TIMELINE }

data class AiMindMapNode(
    val id: String,
    val parentId: String?,
    val label: String,
    val relationshipLabel: String?,
    val colorKey: String?,
    val date: String?,
    val order: Int
)

data class AiMindMapResult(
    val generationId: String,
    val title: String,
    val type: AiMindMapType,
    val nodes: List<AiMindMapNode>,
    val loopBackToId: String?,
    val createdAt: String?
)

// ── Mind Map: POST /api/v1/ai-canvas/mind-maps ─────────────────────────────────

fun parseMindMap(json: String): ApiCall<AiMindMapResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val typeName = root.canvasStr("type") ?: return ApiCall.Err("The server did not return a map type")
        val type = try {
            AiMindMapType.valueOf(typeName)
        } catch (_: IllegalArgumentException) {
            return ApiCall.Err("Unknown map type from the server: $typeName")
        }
        val nodes = root.getAsJsonArray("nodes")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val n = el.asJsonObject
            AiMindMapNode(
                id = n.canvasStr("id") ?: return@mapNotNull null,
                parentId = n.canvasStr("parentId"),
                label = n.canvasStr("label") ?: return@mapNotNull null,
                relationshipLabel = n.canvasStr("relationshipLabel"),
                colorKey = n.canvasStr("colorKey"),
                date = n.canvasStr("date"),
                order = n.canvasInt("order") ?: 0
            )
        }.orEmpty()
        if (nodes.isEmpty()) return ApiCall.Err("The generator returned no nodes")
        ApiCall.Ok(
            AiMindMapResult(
                generationId = root.canvasStr("generationId").orEmpty(),
                title = root.canvasStr("title").orEmpty(),
                type = type,
                nodes = nodes,
                loopBackToId = root.canvasStr("loopBackToId"),
                createdAt = root.canvasStr("createdAt")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed mind map response")
    }
}

// ── Diagram: POST /api/v1/ai-canvas/diagrams ───────────────────────────────────

data class AiDiagramResult(
    val generationId: String,
    val title: String,
    val imageUrl: String,
    val createdAt: String?
)

fun parseDiagram(json: String): ApiCall<AiDiagramResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val imageUrl = root.canvasStr("imageUrl")
        if (imageUrl.isNullOrBlank()) return ApiCall.Err("The generator returned no image")
        ApiCall.Ok(
            AiDiagramResult(
                generationId = root.canvasStr("generationId").orEmpty(),
                title = root.canvasStr("title").orEmpty(),
                imageUrl = imageUrl,
                createdAt = root.canvasStr("createdAt")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed diagram response")
    }
}

// ── Worksheet: POST /api/v1/ai-canvas/worksheets ───────────────────────────────

enum class AiWorksheetQuestionType { MCQ, TRUE_FALSE, SHORT_ANSWER, LONG_ANSWER, FILL_IN_BLANK }

data class AiWorksheetQuestion(
    val id: String,
    val type: AiWorksheetQuestionType,
    val questionText: String,
    val options: List<String>,
    /** Model answer / correct option — teacher-only, never printed on the student copy. */
    val answer: String
)

data class AiWorksheetResult(
    val generationId: String,
    val title: String,
    val topic: String,
    val className: String,
    val board: String,
    val instructions: String,
    val questions: List<AiWorksheetQuestion>,
    val marksPerQuestion: Float,
    val createdAt: String?
)

fun parseWorksheet(json: String): ApiCall<AiWorksheetResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val questions = root.getAsJsonArray("questions")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val q = el.asJsonObject
            val typeName = q.canvasStr("type") ?: return@mapNotNull null
            val type = try {
                AiWorksheetQuestionType.valueOf(typeName)
            } catch (_: IllegalArgumentException) {
                return@mapNotNull null
            }
            val options = q.getAsJsonArray("options")
                ?.mapNotNull { it.takeIf { v -> v.isJsonPrimitive }?.asString }
                .orEmpty()
            AiWorksheetQuestion(
                id = q.canvasStr("id") ?: return@mapNotNull null,
                type = type,
                questionText = q.canvasStr("questionText") ?: return@mapNotNull null,
                options = options,
                answer = q.canvasStr("answer").orEmpty()
            )
        }.orEmpty()
        if (questions.isEmpty()) return ApiCall.Err("The generator returned no questions")
        ApiCall.Ok(
            AiWorksheetResult(
                generationId = root.canvasStr("generationId").orEmpty(),
                title = root.canvasStr("title").orEmpty(),
                topic = root.canvasStr("topic").orEmpty(),
                className = root.canvasStr("className").orEmpty(),
                board = root.canvasStr("board").orEmpty(),
                instructions = root.canvasStr("instructions").orEmpty(),
                questions = questions,
                marksPerQuestion = root.canvasFloat("marksPerQuestion") ?: 1f,
                createdAt = root.canvasStr("createdAt")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed worksheet response")
    }
}

// ── Internal helpers (mirrors AiTeacherJson.kt's private JsonObject helpers) ───

private fun JsonObject.canvasStr(name: String): String? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return value.asString
}

private fun JsonObject.canvasInt(name: String): Int? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asInt
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.canvasFloat(name: String): Float? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asFloat
    } catch (_: Exception) {
        null
    }
}
