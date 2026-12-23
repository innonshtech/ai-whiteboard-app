package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonParser

enum class SummarizerStatus { SUMMARIZED, NEEDS_CLARIFICATION }

data class SummarizerRevisionSection(val heading: String, val points: List<String>)
data class SummarizerRevisionNotes(val title: String, val sections: List<SummarizerRevisionSection>)
data class SummarizerFlashCard(val front: String, val back: String)
data class SummarizerFormulaEntry(val label: String, val formula: String, val notes: String?)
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
    val flashCards: List<SummarizerFlashCard>?,
    val formulaSheet: List<SummarizerFormulaEntry>?,
    val examNotes: SummarizerExamNotes?,
    val generationId: String?
)

fun parseSummarizerResponse(json: String): ApiCall<SummarizerResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val statusRaw = root.get("status")?.asString ?: return ApiCall.Err("Malformed summarizer response")
        val status = runCatching { SummarizerStatus.valueOf(statusRaw) }.getOrElse {
            return ApiCall.Err("Unknown summarizer status")
        }
        val revision = root.getAsJsonObject("revisionNotes")?.let { rev ->
            val sections = rev.getAsJsonArray("sections")?.mapNotNull { el ->
                val o = el.asJsonObject
                val heading = o.get("heading")?.asString ?: return@mapNotNull null
                val points = o.getAsJsonArray("points")?.map { it.asString } ?: emptyList()
                SummarizerRevisionSection(heading, points)
            } ?: emptyList()
            SummarizerRevisionNotes(rev.get("title")?.asString ?: "Revision notes", sections)
        }
        val cards = root.getAsJsonArray("flashCards")?.map {
            val o = it.asJsonObject
            SummarizerFlashCard(o.get("front")?.asString.orEmpty(), o.get("back")?.asString.orEmpty())
        }
        val formulas = root.getAsJsonArray("formulaSheet")?.map {
            val o = it.asJsonObject
            SummarizerFormulaEntry(
                label = o.get("label")?.asString.orEmpty(),
                formula = o.get("formula")?.asString.orEmpty(),
                notes = o.get("notes")?.asString
            )
        }
        val exam = root.getAsJsonObject("examNotes")?.let { e ->
            fun arr(key: String) = e.getAsJsonArray(key)?.map { it.asString } ?: emptyList()
            SummarizerExamNotes(arr("keyPoints"), arr("commonMistakes"), arr("likelyQuestions"))
        }
        ApiCall.Ok(
            SummarizerResult(
                status = status,
                message = root.get("message")?.asString,
                topic = root.get("topic")?.asString,
                recognitionConfidence = root.get("recognitionConfidence")?.asFloat ?: 0f,
                revisionNotes = revision,
                flashCards = cards,
                formulaSheet = formulas,
                examNotes = exam,
                generationId = root.get("generationId")?.asString
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed summarizer response")
    }
}