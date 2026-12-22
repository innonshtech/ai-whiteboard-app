package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonObject
import com.google.gson.JsonParser

// ── AI Summarizer: POST /api/v1/ai-summarizer/summarize ────────────────────────
// Backed by avitrisphare.webapi's ai-summarizer module: a single Gemini vision call reads a
// photo/screenshot of the whiteboard (or a teacher-selected region) and produces revision
// notes, flash cards, a formula sheet (when the topic has one) and exam-focused notes.

enum class SummarizerStatus { SUMMARIZED, NEEDS_CLARIFICATION }

data class SummarizerFlashCard(val front: String, val back: String)

data class SummarizerFormulaEntry(val label: String, val formula: String, val notes: String?)

data class SummarizerRevisionSection(val heading: String, val points: List<String>)

data class SummarizerRevisionNotes(val title: String, val sections: List<SummarizerRevisionSection>)

data class SummarizerExamNotes(
    val keyPoints: List<String>,
    val commonMistakes: List<String>,
    val likelyQuestions: List<String>
)

data class SummarizerResult(
    val status: SummarizerStatus,
    val message: String?,
    val topic: String?,
    val recognitionConfidence: Float,
    val revisionNotes: SummarizerRevisionNotes?,
    val flashCards: List<SummarizerFlashCard>,
    val formulaSheet: List<SummarizerFormulaEntry>,
    val examNotes: SummarizerExamNotes?,
    val generationId: String?
)

fun parseSummarizerResult(json: String): ApiCall<SummarizerResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val statusName = root.sumStr("status") ?: return ApiCall.Err("The server did not return a status")
        val status = try {
            SummarizerStatus.valueOf(statusName)
        } catch (_: IllegalArgumentException) {
            return ApiCall.Err("Unknown summarizer status from the server: $statusName")
        }

        val revisionNotes = root.sumObj("revisionNotes")?.let { rn ->
            val sections = rn.getAsJsonArray("sections")?.mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                val s = el.asJsonObject
                SummarizerRevisionSection(
                    heading = s.sumStr("heading") ?: return@mapNotNull null,
                    points = s.sumStrArray("points")
                )
            }.orEmpty()
            SummarizerRevisionNotes(title = rn.sumStr("title").orEmpty(), sections = sections)
        }

        val flashCards = root.getAsJsonArray("flashCards")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val c = el.asJsonObject
            SummarizerFlashCard(
                front = c.sumStr("front") ?: return@mapNotNull null,
                back = c.sumStr("back") ?: return@mapNotNull null
            )
        }.orEmpty()

        val formulaSheet = root.getAsJsonArray("formulaSheet")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val f = el.asJsonObject
            SummarizerFormulaEntry(
                label = f.sumStr("label") ?: return@mapNotNull null,
                formula = f.sumStr("formula") ?: return@mapNotNull null,
                notes = f.sumStr("notes")
            )
        }.orEmpty()

        val examNotes = root.sumObj("examNotes")?.let { e ->
            SummarizerExamNotes(
                keyPoints = e.sumStrArray("keyPoints"),
                commonMistakes = e.sumStrArray("commonMistakes"),
                likelyQuestions = e.sumStrArray("likelyQuestions")
            )
        }

        ApiCall.Ok(
            SummarizerResult(
                status = status,
                message = root.sumStr("message"),
                topic = root.sumStr("topic"),
                recognitionConfidence = root.sumFloat("recognitionConfidence") ?: 0f,
                revisionNotes = revisionNotes,
                flashCards = flashCards,
                formulaSheet = formulaSheet,
                examNotes = examNotes,
                generationId = root.sumStr("generationId")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed summarizer response")
    }
}

// ── Internal helpers (mirrors AiCanvasModels.kt's file-local JsonObject helpers) ───

private fun JsonObject.sumStr(name: String): String? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return value.asString
}

private fun JsonObject.sumFloat(name: String): Float? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asFloat
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.sumObj(name: String): JsonObject? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonObject) return null
    return value.asJsonObject
}

private fun JsonObject.sumStrArray(name: String): List<String> {
    return getAsJsonArray(name)?.mapNotNull { it.takeIf { v -> v.isJsonPrimitive }?.asString }.orEmpty()
}
