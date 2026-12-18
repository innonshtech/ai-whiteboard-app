package com.avitrisphare.whiteboard.presentation.canvas.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.avitrisphare.whiteboard.data.remote.AiWorksheetQuestion
import com.avitrisphare.whiteboard.data.remote.AiWorksheetQuestionType
import com.avitrisphare.whiteboard.data.remote.AiWorksheetResult

/**
 * Builds a print-ready A4 PDF for an AI-generated worksheet: either the student copy (questions
 * plus ruled answer space, no answers shown) or the teacher answer key (same questions, each
 * followed by its model answer). Pure / I/O-free — [WhiteboardExportManager.exportWorksheetPdf]
 * writes the resulting document to a file and hands it to the normal save/share flow.
 */
object WorksheetPdfGenerator {

    // A4 at 72dpi — standard PDF page points, matching PdfDocument's coordinate system.
    private const val PAGE_WIDTH = 595f
    private const val PAGE_HEIGHT = 842f
    private const val MARGIN = 48f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    private const val BOTTOM_SAFE = PAGE_HEIGHT - MARGIN - 18f

    data class Built(val document: PdfDocument, val pageCount: Int)

    fun build(result: AiWorksheetResult, schoolName: String, includeAnswers: Boolean): Built {
        val document = PdfDocument()
        val cursor = PageCursor(document, result, schoolName, includeAnswers)
        cursor.start()
        cursor.drawHeader()
        if (!includeAnswers) cursor.drawStudentFields()
        cursor.drawInstructions()
        result.questions.forEachIndexed { index, question ->
            cursor.drawQuestion(index + 1, question)
        }
        val pageCount = cursor.finish()
        return Built(document, pageCount)
    }

    private class PageCursor(
        private val document: PdfDocument,
        private val result: AiWorksheetResult,
        private val schoolName: String,
        private val includeAnswers: Boolean
    ) {
        private var pageNumber = 0
        private lateinit var page: PdfDocument.Page
        private lateinit var canvas: Canvas
        private var y = MARGIN

        private val titlePaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.BLACK
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val metaPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.DKGRAY
            textSize = 11f
        }
        private val labelPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.BLACK
            textSize = 11f
        }
        private val bodyPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.BLACK
            textSize = 11.5f
        }
        private val boldPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val smallPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.GRAY
            textSize = 9.5f
        }
        private val answerPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.rgb(21, 128, 61)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        private val rulePaint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }

        fun start() = startPage()

        fun finish(): Int {
            drawFooter()
            document.finishPage(page)
            return pageNumber
        }

        private fun startPage() {
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), pageNumber).create()
            page = document.startPage(info)
            canvas = page.canvas
            y = MARGIN
        }

        private fun breakPage() {
            drawFooter()
            document.finishPage(page)
            startPage()
        }

        private fun drawFooter() {
            val text = "Page $pageNumber"
            canvas.drawText(text, PAGE_WIDTH / 2f - smallPaint.measureText(text) / 2f, PAGE_HEIGHT - 24f, smallPaint)
        }

        /** Breaks to a new page first if [height] of content won't fit before the bottom margin. */
        private fun ensureSpace(height: Float) {
            if (y + height > BOTTOM_SAFE) breakPage()
        }

        private fun layoutOf(text: String, paint: TextPaint, width: Float = CONTENT_WIDTH): StaticLayout =
            StaticLayout.Builder
                .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.15f)
                .build()

        private fun drawLayout(layout: StaticLayout, x: Float = MARGIN) {
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height
        }

        fun drawHeader() {
            canvas.drawText(schoolName.ifBlank { "School" }, MARGIN, y + 13f, boldPaint)
            val meta = "${result.className} · ${result.board}"
            canvas.drawText(meta, PAGE_WIDTH - MARGIN - metaPaint.measureText(meta), y + 13f, metaPaint)
            y += 22f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
            y += 22f

            val title = if (includeAnswers) {
                "${result.title.ifBlank { result.topic }} — Answer Key"
            } else {
                result.title.ifBlank { result.topic }
            }
            drawLayout(layoutOf(title, titlePaint))
            y += 14f
        }

        fun drawStudentFields() {
            val totalMarks = result.questions.size * result.marksPerQuestion
            val totalMarksText = if (totalMarks == totalMarks.toInt().toFloat()) {
                totalMarks.toInt().toString()
            } else {
                totalMarks.toString()
            }
            val fieldY = y + 11f
            canvas.drawText("Name:", MARGIN, fieldY, labelPaint)
            canvas.drawLine(MARGIN + 42f, fieldY + 2f, MARGIN + 230f, fieldY + 2f, rulePaint)
            canvas.drawText("Date:", MARGIN + 250f, fieldY, labelPaint)
            canvas.drawLine(MARGIN + 288f, fieldY + 2f, MARGIN + 380f, fieldY + 2f, rulePaint)
            val marksLabel = "Marks: ___ / $totalMarksText"
            canvas.drawText(marksLabel, PAGE_WIDTH - MARGIN - labelPaint.measureText(marksLabel), fieldY, labelPaint)
            y += 34f
        }

        fun drawInstructions() {
            if (result.instructions.isBlank()) return
            val layout = layoutOf("Instructions: ${result.instructions}", metaPaint)
            ensureSpace(layout.height.toFloat() + 16f)
            drawLayout(layout)
            y += 16f
        }

        fun drawQuestion(number: Int, question: AiWorksheetQuestion) {
            val prompt = "$number. ${question.questionText}"
            val promptLayout = layoutOf(prompt, boldPaint, CONTENT_WIDTH - 60f)
            val marksText = "[${formatMarks(result.marksPerQuestion)}]"

            ensureSpace(promptLayout.height.toFloat() + 12f)
            canvas.drawText(
                marksText,
                PAGE_WIDTH - MARGIN - metaPaint.measureText(marksText),
                y + 11f,
                metaPaint
            )
            drawLayout(promptLayout)
            y += 8f

            when (question.type) {
                AiWorksheetQuestionType.MCQ -> drawOptions(question.options)
                AiWorksheetQuestionType.TRUE_FALSE -> drawTrueFalse()
                AiWorksheetQuestionType.FILL_IN_BLANK -> Unit
                AiWorksheetQuestionType.SHORT_ANSWER -> drawRuledLines(2)
                AiWorksheetQuestionType.LONG_ANSWER -> drawRuledLines(5)
            }

            if (includeAnswers) {
                val answerLayout = layoutOf("Answer: ${question.answer}", answerPaint)
                ensureSpace(answerLayout.height.toFloat() + 8f)
                drawLayout(answerLayout, x = MARGIN + 14f)
                y += 4f
            }

            y += 16f
        }

        private fun formatMarks(marks: Float): String {
            val intMarks = marks.toInt()
            val text = if (marks == intMarks.toFloat()) intMarks.toString() else marks.toString()
            return if (marks == 1f) "$text mark" else "$text marks"
        }

        private fun drawOptions(options: List<String>) {
            val labels = listOf("A", "B", "C", "D")
            options.forEachIndexed { index, option ->
                val text = "${labels.getOrElse(index) { (index + 1).toString() }}) $option"
                val layout = layoutOf(text, bodyPaint, CONTENT_WIDTH - 14f)
                ensureSpace(layout.height.toFloat() + 4f)
                drawLayout(layout, x = MARGIN + 14f)
                y += 4f
            }
        }

        private fun drawTrueFalse() {
            ensureSpace(20f)
            canvas.drawText("True   /   False", MARGIN + 14f, y + 11f, bodyPaint)
            y += 20f
        }

        private fun drawRuledLines(count: Int) {
            val lineGap = 22f
            ensureSpace(lineGap * count)
            repeat(count) {
                y += lineGap
                canvas.drawLine(MARGIN + 14f, y, PAGE_WIDTH - MARGIN, y, rulePaint)
            }
        }
    }
}
