package com.avitrisphare.whiteboard.presentation.aiteacher

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Base64
import com.avitrisphare.whiteboard.data.remote.AiLessonPlan
import java.io.ByteArrayOutputStream

/** Renders an edited [AiLessonPlan] into a clean, multi-page A4 PDF and returns base64 bytes. */
object LessonPlanPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 42f
    private const val MARGIN_TOP = 46f
    private const val MARGIN_BOTTOM = 46f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    fun generateBase64(plan: AiLessonPlan, topic: AiTopicSelection, durationMinutes: Int): String {
        val doc = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EA580C")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val stepTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN_BOTTOM) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN_TOP
            }
        }

        fun drawWrapped(text: String, paint: Paint, indent: Float = 0f, lineHeight: Float = 15f) {
            val maxW = CONTENT_WIDTH - indent
            val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return
            var line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxW) {
                    line = StringBuilder(candidate)
                } else {
                    ensureSpace(lineHeight)
                    canvas.drawText(line.toString(), MARGIN_X + indent, y, paint)
                    y += lineHeight
                    line = StringBuilder(word)
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(lineHeight)
                canvas.drawText(line.toString(), MARGIN_X + indent, y, paint)
                y += lineHeight
            }
        }

        fun drawBullets(heading: String, items: List<String>) {
            if (items.isEmpty()) return
            ensureSpace(26f)
            y += 6f
            canvas.drawText(heading, MARGIN_X, y, headingPaint)
            y += 16f
            items.forEach { item ->
                drawWrapped("•  $item", bodyPaint, indent = 8f)
                y += 3f
            }
        }

        drawWrapped("Lesson Plan: ${topic.topicName}", titlePaint, lineHeight = 22f)
        val tags = listOfNotNull(
            topic.standardLabel.takeIf { it.isNotBlank() },
            topic.subjectLabel.takeIf { it.isNotBlank() },
            topic.chapterName.takeIf { it.isNotBlank() },
            "$durationMinutes min"
        ).joinToString("  ·  ")
        if (tags.isNotBlank()) {
            drawWrapped(tags, metaPaint, lineHeight = 14f)
        }
        y += 8f

        drawBullets("Learning Objectives", plan.learningObjectives)

        if (plan.teachingFlow.isNotEmpty()) {
            ensureSpace(26f)
            y += 6f
            canvas.drawText("Teaching Flow", MARGIN_X, y, headingPaint)
            y += 16f
            plan.teachingFlow.forEachIndexed { idx, step ->
                drawWrapped("${idx + 1}. ${step.stepTitle} (${step.durationMinutes} min)", stepTitlePaint, indent = 8f)
                if (step.description.isNotBlank()) {
                    drawWrapped(step.description, bodyPaint, indent = 20f)
                }
                y += 4f
            }
        }

        drawBullets("Classroom Activities", plan.classroomActivities)
        drawBullets("Homework", plan.homework)
        drawBullets("Assessment Ideas", plan.assignmentIdeas)
        drawBullets("Expected Learning Outcomes", plan.expectedLearningOutcomes)

        doc.finishPage(page)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
