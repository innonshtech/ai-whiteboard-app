package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonObject
import com.google.gson.JsonParser

// ── AI PPT Generator: POST /api/v1/ppt-generator/generate ──────────────────────
// Backed by avitrisphare.webapi's ppt-generator module: Gemini drafts the slide content,
// the server builds a real .pptx + an equivalent .pdf, and renders one PNG preview per slide
// for "Open on Whiteboard". The response carries time-limited signed URLs, never file bytes.

enum class PptStyle { PROFESSIONAL, COLOURFUL, MINIMAL }

enum class PptSlideKind { TITLE, CONTENT, SUMMARY }

data class PptSlideSummary(
    val index: Int,
    val kind: PptSlideKind,
    val title: String,
    val bullets: List<String>,
    val hasImage: Boolean
)

data class PptGenerationResult(
    val generationId: String,
    val topic: String,
    val className: String,
    val style: PptStyle,
    val slideCount: Int,
    val slides: List<PptSlideSummary>,
    val pptxUrl: String,
    val pdfUrl: String,
    /** One signed PNG URL per slide, in order — used by "Open on Whiteboard". */
    val slideImageUrls: List<String>,
    val createdAt: String?
)

fun parsePptGeneration(json: String): ApiCall<PptGenerationResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val style = try {
            PptStyle.valueOf(root.pptStr("style") ?: "PROFESSIONAL")
        } catch (_: IllegalArgumentException) {
            PptStyle.PROFESSIONAL
        }
        val slides = root.getAsJsonArray("slides")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val s = el.asJsonObject
            val kind = try {
                PptSlideKind.valueOf(s.pptStr("kind") ?: return@mapNotNull null)
            } catch (_: IllegalArgumentException) {
                return@mapNotNull null
            }
            PptSlideSummary(
                index = s.pptInt("index") ?: 0,
                kind = kind,
                title = s.pptStr("title").orEmpty(),
                bullets = s.getAsJsonArray("bullets")
                    ?.mapNotNull { it.takeIf { v -> v.isJsonPrimitive }?.asString }
                    .orEmpty(),
                hasImage = s.get("hasImage")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
            )
        }.orEmpty()
        val pptxUrl = root.pptStr("pptxUrl") ?: return ApiCall.Err("The server did not return a .pptx download")
        val pdfUrl = root.pptStr("pdfUrl") ?: return ApiCall.Err("The server did not return a .pdf download")
        val slideImageUrls = root.getAsJsonArray("slideImageUrls")
            ?.mapNotNull { it.takeIf { v -> v.isJsonPrimitive }?.asString }
            .orEmpty()

        ApiCall.Ok(
            PptGenerationResult(
                generationId = root.pptStr("generationId").orEmpty(),
                topic = root.pptStr("topic").orEmpty(),
                className = root.pptStr("className").orEmpty(),
                style = style,
                slideCount = root.pptInt("slideCount") ?: slides.size,
                slides = slides,
                pptxUrl = pptxUrl,
                pdfUrl = pdfUrl,
                slideImageUrls = slideImageUrls,
                createdAt = root.pptStr("createdAt")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed PPT generator response")
    }
}

// ── Internal helpers (mirrors AiCanvasModels.kt's file-local JsonObject helpers) ───

private fun JsonObject.pptStr(name: String): String? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return value.asString
}

private fun JsonObject.pptInt(name: String): Int? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asInt
    } catch (_: Exception) {
        null
    }
}
