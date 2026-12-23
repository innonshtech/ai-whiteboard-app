package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonParser

enum class PptStyle { PROFESSIONAL, COLOURFUL, MINIMAL }

enum class PptSlideKind { TITLE, CONTENT, SUMMARY }

data class PptSlideSummary(
    val index: Int,
    val kind: PptSlideKind,
    val title: String,
    val bullets: List<String>,
    val hasImage: Boolean
)

data class PptGenerateResult(
    val generationId: String,
    val topic: String,
    val className: String,
    val style: PptStyle,
    val slideCount: Int,
    val slides: List<PptSlideSummary>,
    val pptxUrl: String,
    val pdfUrl: String,
    val slideImageUrls: List<String>
)

fun parsePptGenerateResponse(json: String): ApiCall<PptGenerateResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val slides = root.getAsJsonArray("slides")?.map {
            val o = it.asJsonObject
            val kind = runCatching {
                PptSlideKind.valueOf(o.get("kind")?.asString ?: "CONTENT")
            }.getOrDefault(PptSlideKind.CONTENT)
            PptSlideSummary(
                index = o.get("index")?.asInt ?: 0,
                kind = kind,
                title = o.get("title")?.asString.orEmpty(),
                bullets = o.getAsJsonArray("bullets")?.map { b -> b.asString } ?: emptyList(),
                hasImage = o.get("hasImage")?.asBoolean == true
            )
        } ?: emptyList()
        val style = runCatching {
            PptStyle.valueOf(root.get("style")?.asString ?: "PROFESSIONAL")
        }.getOrDefault(PptStyle.PROFESSIONAL)
        val images = root.getAsJsonArray("slideImageUrls")?.map { it.asString } ?: emptyList()
        ApiCall.Ok(
            PptGenerateResult(
                generationId = root.get("generationId")?.asString.orEmpty(),
                topic = root.get("topic")?.asString.orEmpty(),
                className = root.get("className")?.asString.orEmpty(),
                style = style,
                slideCount = root.get("slideCount")?.asInt ?: slides.size,
                slides = slides,
                pptxUrl = root.get("pptxUrl")?.asString.orEmpty(),
                pdfUrl = root.get("pdfUrl")?.asString.orEmpty(),
                slideImageUrls = images
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed PPT generator response")
    }
}