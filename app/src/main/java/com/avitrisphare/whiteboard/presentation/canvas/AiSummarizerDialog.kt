package com.avitrisphare.whiteboard.presentation.canvas

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.SummarizerExamNotes
import com.avitrisphare.whiteboard.data.remote.SummarizerFlashCard
import com.avitrisphare.whiteboard.data.remote.SummarizerFormulaEntry
import com.avitrisphare.whiteboard.data.remote.SummarizerResult
import com.avitrisphare.whiteboard.data.remote.SummarizerRevisionNotes
import com.avitrisphare.whiteboard.data.remote.SummarizerStatus
import com.avitrisphare.whiteboard.presentation.aiteacher.AiChoiceChip
import com.avitrisphare.whiteboard.presentation.aiteacher.AiDashedPreviewBox
import com.avitrisphare.whiteboard.presentation.aiteacher.AiEmptyPreviewState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiErrorState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientSwitch
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientTopCard
import com.avitrisphare.whiteboard.presentation.aiteacher.AiLoadingState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiPrimaryButton
import com.avitrisphare.whiteboard.presentation.aiteacher.AiSecondaryButton
import com.avitrisphare.whiteboard.presentation.aiteacher.AiSplitWorkspace
import com.avitrisphare.whiteboard.presentation.aiteacher.aiCardBg
import com.avitrisphare.whiteboard.presentation.aiteacher.aiSubColor
import com.avitrisphare.whiteboard.presentation.aiteacher.aiTitleColor
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.launch

private enum class SummarizerMode { CAPTURE, LOADING, RESULT }
private enum class SummarizerTab { NOTES, FLASH_CARDS, FORMULAS, EXAM_NOTES }

/**
 * AI Summarizer: a photo of the just-taught whiteboard (or a selection of it) in, revision
 * notes + flash cards + a formula sheet + exam notes out. Structured like FormulaSolverDialog:
 * a standalone Dialog, with its own self-contained capture/crop step (over an already-taken
 * screenshot) rather than reusing the main Crop/Snip tool's live-canvas selection gesture.
 */
@Composable
fun AiSummarizerDialog(
    viewModel: CanvasViewModel,
    screenshotPath: String,
    onDismiss: () -> Unit,
    isDark: Boolean = false
) {
    var mode by remember { mutableStateOf(SummarizerMode.CAPTURE) }
    var selectedTab by remember { mutableStateOf(SummarizerTab.NOTES) }
    var result by remember { mutableStateOf<SummarizerResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectArea by remember { mutableStateOf(false) }
    var cropBox by remember { mutableStateOf<Rect?>(null) }
    var imageBoxSize by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()

    val sourceBitmap = remember(screenshotPath) {
        BitmapFactory.decodeFile(screenshotPath)
    }

    fun analyze() {
        val bitmap = sourceBitmap ?: run {
            errorMessage = "Couldn't read the whiteboard screenshot."
            mode = SummarizerMode.RESULT
            return
        }
        mode = SummarizerMode.LOADING
        errorMessage = null
        scope.launch {
            val toSend = cropBox?.let { box ->
                cropBitmap(bitmap, box, imageBoxSize)
            } ?: bitmap
            val bytes = ByteArrayOutputStream().use { out ->
                toSend.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            when (val response = viewModel.summarizeWhiteboard(bytes)) {
                is ApiCall.Ok -> {
                    result = response.value
                    selectedTab = SummarizerTab.NOTES
                    mode = SummarizerMode.RESULT
                }
                is ApiCall.Err -> {
                    errorMessage = response.message
                    mode = SummarizerMode.RESULT
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            AiSplitWorkspace(
                title = stringResource(R.string.util_summarize),
                subtitle = when (mode) {
                    SummarizerMode.CAPTURE -> "Review the whiteboard capture"
                    SummarizerMode.LOADING -> stringResource(R.string.ai_sum_reading_board)
                    SummarizerMode.RESULT -> result?.topic ?: stringResource(R.string.ai_ws_review_export)
                },
                isDark = isDark,
                onBack = null,
                onClose = onDismiss,
                previewTitle = null,
                leftPane = {
                    SummarizerCapturePane(
                        sourceBitmap = sourceBitmap,
                        selectArea = selectArea,
                        onSelectAreaChange = {
                            selectArea = it
                            if (!it) cropBox = null
                        },
                        cropBox = cropBox,
                        onCropBoxChange = { cropBox = it },
                        onImageBoxSizeChange = { imageBoxSize = it },
                        isDark = isDark,
                        canAnalyze = sourceBitmap != null && mode != SummarizerMode.LOADING,
                        onAnalyze = { analyze() }
                    )
                },
                rightPane = {
                    when (mode) {
                        SummarizerMode.CAPTURE -> AiDashedPreviewBox(isDark = isDark) {
                            AiEmptyPreviewState(
                                title = stringResource(R.string.ai_sum_rev_empty_title),
                                subtitle = stringResource(R.string.ai_sum_rev_empty_sub),
                                isDark = isDark
                            )
                        }
                        SummarizerMode.LOADING -> Box(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AiLoadingState(
                                isDark = isDark,
                                label = stringResource(R.string.ai_sum_reading_board),
                                subtitle = "Generating revision notes, flash cards, a formula sheet and exam notes."
                            )
                        }
                        SummarizerMode.RESULT -> {
                            val summary = result
                            if (errorMessage != null || summary == null) {
                                AiDashedPreviewBox(isDark = isDark) {
                                    AiErrorState(
                                        errorMessage ?: "No response from the server.",
                                        isDark,
                                        onRetry = { mode = SummarizerMode.CAPTURE }
                                    )
                                }
                            } else if (summary.status == SummarizerStatus.NEEDS_CLARIFICATION) {
                                AiDashedPreviewBox(isDark = isDark) {
                                    AiErrorState(
                                        summary.message
                                            ?: "Couldn't read the board clearly. Try a clearer or closer capture.",
                                        isDark,
                                        onRetry = { mode = SummarizerMode.CAPTURE }
                                    )
                                }
                            } else {
                                SummarizerResultPane(
                                    result = summary,
                                    selectedTab = selectedTab,
                                    onSelectTab = { selectedTab = it },
                                    isDark = isDark,
                                    onNewCapture = {
                                        result = null
                                        errorMessage = null
                                        mode = SummarizerMode.CAPTURE
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun SummarizerCapturePane(
    sourceBitmap: Bitmap?,
    selectArea: Boolean,
    onSelectAreaChange: (Boolean) -> Unit,
    cropBox: Rect?,
    onCropBoxChange: (Rect?) -> Unit,
    onImageBoxSizeChange: (IntSize) -> Unit,
    isDark: Boolean,
    canAnalyze: Boolean,
    onAnalyze: () -> Unit
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(
            "CAPTURE",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(10.dp))
        if (sourceBitmap == null) {
            Text(
                "Couldn't load the whiteboard screenshot.",
                fontSize = 13.sp,
                color = aiSubColor(isDark)
            )
        } else {
            var imageBoxSize by remember { mutableStateOf(IntSize.Zero) }
            var dragStart by remember { mutableStateOf<Offset?>(null) }
            var dragCurrent by remember { mutableStateOf<Offset?>(null) }
            val density = LocalDensity.current

            run {
                val aspect = sourceBitmap.width.toFloat() / sourceBitmap.height.toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(12.dp))
                        .background(aiCardBg(isDark))
                        .onSizeChanged {
                            imageBoxSize = it
                            onImageBoxSizeChange(it)
                        }
                        .then(
                            if (selectArea) {
                                Modifier.pointerInput(Unit) {
                                    detectDragGesturesForCrop(
                                        onDragStart = { dragStart = it; dragCurrent = it },
                                        onDrag = { dragCurrent = it },
                                        onDragEnd = {
                                            val start = dragStart
                                            val current = dragCurrent
                                            if (start != null && current != null && imageBoxSize.width > 0) {
                                                val rect = Rect(
                                                    left = minOf(start.x, current.x),
                                                    top = minOf(start.y, current.y),
                                                    right = maxOf(start.x, current.x),
                                                    bottom = maxOf(start.y, current.y)
                                                )
                                                onCropBoxChange(
                                                    if (rect.width > 16f && rect.height > 16f) rect else null
                                                )
                                            }
                                            dragStart = null
                                            dragCurrent = null
                                        }
                                    )
                                }
                            } else Modifier
                        )
                ) {
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = "Whiteboard screenshot",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    val liveRect = if (selectArea && dragStart != null && dragCurrent != null) {
                        Rect(
                            left = minOf(dragStart!!.x, dragCurrent!!.x),
                            top = minOf(dragStart!!.y, dragCurrent!!.y),
                            right = maxOf(dragStart!!.x, dragCurrent!!.x),
                            bottom = maxOf(dragStart!!.y, dragCurrent!!.y)
                        )
                    } else null
                    val shownRect = liveRect ?: cropBox
                    if (selectArea && shownRect != null) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                color = Color(0xFFF97316),
                                topLeft = Offset(shownRect.left, shownRect.top),
                                size = androidx.compose.ui.geometry.Size(shownRect.width, shownRect.height),
                                style = DrawStroke(width = with(density) { 2.5.dp.toPx() })
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectAreaChange(!selectArea) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Select just an area",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = aiTitleColor(isDark)
            )
            AiGradientSwitch(checked = selectArea, isDark = isDark)
        }
        Text(
            if (selectArea) {
                "Drag over the board to pick a region — otherwise the whole screenshot is used."
            } else {
                "The whole visible whiteboard will be analyzed."
            },
            fontSize = 11.sp,
            color = aiSubColor(isDark),
            lineHeight = 15.sp
        )
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(
            text = "Summarize",
            useSparkleLogo = true,
            enabled = canAnalyze,
            modifier = Modifier.fillMaxWidth(),
            onClick = onAnalyze
        )
    }
}

@Composable
private fun SummarizerResultPane(
    result: SummarizerResult,
    selectedTab: SummarizerTab,
    onSelectTab: (SummarizerTab) -> Unit,
    isDark: Boolean,
    onNewCapture: () -> Unit
) {
    Column {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SummarizerTab.entries) { tab ->
                AiChoiceChip(
                    label = tab.label(),
                    selected = tab == selectedTab,
                    isDark = isDark,
                    onClick = { onSelectTab(tab) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        AiGradientTopCard(isDark = isDark) {
            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    SummarizerTab.NOTES -> RevisionNotesContent(result.revisionNotes, isDark)
                    SummarizerTab.FLASH_CARDS -> FlashCardsContent(result.flashCards, isDark)
                    SummarizerTab.FORMULAS -> FormulaSheetContent(result.formulaSheet, isDark)
                    SummarizerTab.EXAM_NOTES -> ExamNotesContent(result.examNotes, isDark)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        AiSecondaryButton(
            text = "New capture",
            isDark = isDark,
            icon = Icons.Default.ArrowBack,
            modifier = Modifier.fillMaxWidth(),
            onClick = onNewCapture
        )
    }
}

private fun SummarizerTab.label(): String = when (this) {
    SummarizerTab.NOTES -> "Notes"
    SummarizerTab.FLASH_CARDS -> "Flash Cards"
    SummarizerTab.FORMULAS -> "Formulas"
    SummarizerTab.EXAM_NOTES -> "Exam Notes"
}

@Composable
private fun RevisionNotesContent(notes: SummarizerRevisionNotes?, isDark: Boolean) {
    if (notes == null) {
        Text("No revision notes were generated.", fontSize = 13.sp, color = aiSubColor(isDark))
        return
    }
    Text(notes.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = aiTitleColor(isDark))
    notes.sections.forEach { section ->
        Column {
            Text(
                section.heading,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = aiSubColor(isDark)
            )
            section.points.forEach { point ->
                Text("•  $point", fontSize = 13.sp, color = aiTitleColor(isDark), lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun FlashCardsContent(cards: List<SummarizerFlashCard>, isDark: Boolean) {
    if (cards.isEmpty()) {
        Text("No flash cards were generated.", fontSize = 13.sp, color = aiSubColor(isDark))
        return
    }
    cards.forEachIndexed { index, card ->
        var flipped by remember(index) { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(aiCardBg(isDark))
                .clickable { flipped = !flipped }
                .padding(14.dp)
        ) {
            Text(
                if (flipped) "ANSWER" else "QUESTION",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = aiSubColor(isDark)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (flipped) card.back else card.front,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = aiTitleColor(isDark)
            )
            Spacer(Modifier.height(4.dp))
            Text("Tap to flip", fontSize = 10.sp, color = aiSubColor(isDark))
        }
    }
}

@Composable
private fun FormulaSheetContent(formulas: List<SummarizerFormulaEntry>, isDark: Boolean) {
    if (formulas.isEmpty()) {
        Text(
            "No standard formulas for this topic.",
            fontSize = 13.sp,
            color = aiSubColor(isDark)
        )
        return
    }
    formulas.forEach { entry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(aiCardBg(isDark))
                .padding(12.dp)
        ) {
            Text(entry.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
            Text(entry.formula, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = aiTitleColor(isDark))
            if (!entry.notes.isNullOrBlank()) {
                Text(entry.notes, fontSize = 11.5.sp, color = aiSubColor(isDark))
            }
        }
    }
}

@Composable
private fun ExamNotesContent(notes: SummarizerExamNotes?, isDark: Boolean) {
    if (notes == null) {
        Text("No exam notes were generated.", fontSize = 13.sp, color = aiSubColor(isDark))
        return
    }
    ExamNotesSection("Key points", notes.keyPoints, isDark)
    ExamNotesSection("Common mistakes", notes.commonMistakes, isDark)
    ExamNotesSection("Likely questions", notes.likelyQuestions, isDark)
}

@Composable
private fun ExamNotesSection(heading: String, points: List<String>, isDark: Boolean) {
    if (points.isEmpty()) return
    Column {
        Text(heading, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
        points.forEach { point ->
            Text("•  $point", fontSize = 13.sp, color = aiTitleColor(isDark), lineHeight = 18.sp)
        }
    }
}

/**
 * Crops [source] to [box], a rectangle measured in the pixel space of the displayed image Box
 * ([displayedSize]) — which exactly fills that box (`ContentScale.FillBounds`), so each axis
 * scales independently back to the bitmap's own pixel size.
 */
private fun cropBitmap(source: Bitmap, box: Rect, displayedSize: IntSize): Bitmap {
    if (displayedSize.width <= 0 || displayedSize.height <= 0) return source
    val scaleX = source.width.toFloat() / displayedSize.width.toFloat()
    val scaleY = source.height.toFloat() / displayedSize.height.toFloat()
    val left = (box.left * scaleX).toInt().coerceIn(0, source.width - 1)
    val top = (box.top * scaleY).toInt().coerceIn(0, source.height - 1)
    val right = (box.right * scaleX).toInt().coerceIn(left + 1, source.width)
    val bottom = (box.bottom * scaleY).toInt().coerceIn(top + 1, source.height)
    return Bitmap.createBitmap(source, left, top, right - left, bottom - top)
}

private suspend fun PointerInputScope.detectDragGesturesForCrop(
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    detectDragGestures(
        onDragStart = { onDragStart(it) },
        onDragEnd = { onDragEnd() },
        onDragCancel = { onDragEnd() }
    ) { change, _ -> onDrag(change.position) }
}
