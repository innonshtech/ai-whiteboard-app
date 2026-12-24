package com.avitrisphare.whiteboard.presentation.aiteacher

import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.AiWorksheetQuestionType
import com.avitrisphare.whiteboard.data.remote.AiWorksheetResult
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors
import kotlinx.coroutines.launch

private val AiWorksheetQuestionType.displayName: String
    get() = when (this) {
        AiWorksheetQuestionType.MCQ -> "MCQ"
        AiWorksheetQuestionType.TRUE_FALSE -> "True/False"
        AiWorksheetQuestionType.SHORT_ANSWER -> "Short Answer"
        AiWorksheetQuestionType.LONG_ANSWER -> "Long Answer"
        AiWorksheetQuestionType.FILL_IN_BLANK -> "Fill in the Blank"
    }

@Composable
fun WorksheetPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topic by remember { mutableStateOf("") }
    var className by remember { mutableStateOf(viewModel.currentClassroomLabel()) }
    var board by remember { mutableStateOf("CBSE") }
    var selectedTypes by remember { mutableStateOf(setOf(AiWorksheetQuestionType.MCQ, AiWorksheetQuestionType.SHORT_ANSWER)) }
    var numberOfQuestions by remember { mutableStateOf(5) }
    var marksPerQuestion by remember { mutableStateOf(2f) }
    var includeAnswerKey by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<AiWorksheetResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var exportingWorksheet by remember { mutableStateOf(false) }
    var exportingAnswerKey by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun canGenerate() =
        topic.isNotBlank() && className.isNotBlank() && board.isNotBlank() && selectedTypes.isNotEmpty() && !isLoading

    fun generate() {
        if (!canGenerate()) return
        scope.launch {
            isLoading = true
            errorMessage = null
            when (
                val response = viewModel.generateAiWorksheet(
                    topic.trim(),
                    className.trim(),
                    board.trim(),
                    selectedTypes.toList(),
                    numberOfQuestions,
                    marksPerQuestion
                )
            ) {
                is ApiCall.Ok -> result = response.value
                is ApiCall.Err -> errorMessage = response.message
            }
            isLoading = false
        }
    }

    fun exportPdf(includeAnswers: Boolean) {
        val currentResult = result ?: return
        scope.launch {
            if (includeAnswers) exportingAnswerKey = true else exportingWorksheet = true
            try {
                val exported = viewModel.exportAiWorksheetPdf(currentResult, includeAnswers)
                Toast.makeText(context, "Saved ${exported.file.name}", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Couldn't export PDF", Toast.LENGTH_SHORT).show()
            }
            if (includeAnswers) exportingAnswerKey = false else exportingWorksheet = false
        }
    }

    val currentResult = result
    AiSplitWorkspace(
        title = stringResource(R.string.ai_tool_worksheet),
        subtitle = if (currentResult != null) stringResource(R.string.ai_ws_review_export) else stringResource(R.string.ai_ws_sub),
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (isLoading) null else stringResource(R.string.ai_preview),
        modifier = modifier,
        leftPane = {
            WorksheetInputForm(
                topic = topic,
                onTopicChange = { topic = it },
                className = className,
                onClassNameChange = { className = it },
                board = board,
                onBoardChange = { board = it },
                selectedTypes = selectedTypes,
                onToggleType = { type ->
                    selectedTypes = if (type in selectedTypes) {
                        selectedTypes - type
                    } else {
                        selectedTypes + type
                    }
                },
                numberOfQuestions = numberOfQuestions,
                onNumberOfQuestionsChange = { numberOfQuestions = it.coerceIn(1, 20) },
                marksPerQuestion = marksPerQuestion,
                onMarksPerQuestionChange = { marksPerQuestion = it.coerceIn(0.5f, 20f) },
                includeAnswerKey = includeAnswerKey,
                onIncludeAnswerKeyChange = { includeAnswerKey = it },
                isDark = isDark,
                canGenerate = canGenerate(),
                onGenerate = ::generate
            )
        },
        rightPane = {
            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AiLoadingState(
                        isDark = isDark,
                        label = stringResource(R.string.ai_ws_building),
                        subtitle = "Preparing $numberOfQuestions questions${if (includeAnswerKey) " with an answer key" else ""} on \"${topic.trim()}\"."
                    )
                }
                errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                    AiErrorState(errorMessage.orEmpty(), isDark, onRetry = ::generate)
                }
                currentResult != null -> WorksheetPreview(
                    result = currentResult,
                    isDark = isDark,
                    exportingWorksheet = exportingWorksheet,
                    exportingAnswerKey = exportingAnswerKey,
                    onExportWorksheet = { exportPdf(includeAnswers = false) },
                    onExportAnswerKey = { exportPdf(includeAnswers = true) },
                    onNewWorksheet = { result = null }
                )
                else -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = stringResource(R.string.ai_ws_empty_title),
                        subtitle = stringResource(R.string.ai_ws_empty_sub),
                        isDark = isDark
                    )
                }
            }
        }
    )
}

@Composable
private fun WorksheetInputForm(
    topic: String,
    onTopicChange: (String) -> Unit,
    className: String,
    onClassNameChange: (String) -> Unit,
    board: String,
    onBoardChange: (String) -> Unit,
    selectedTypes: Set<AiWorksheetQuestionType>,
    onToggleType: (AiWorksheetQuestionType) -> Unit,
    numberOfQuestions: Int,
    onNumberOfQuestionsChange: (Int) -> Unit,
    marksPerQuestion: Float,
    onMarksPerQuestionChange: (Float) -> Unit,
    includeAnswerKey: Boolean,
    onIncludeAnswerKeyChange: (Boolean) -> Unit,
    isDark: Boolean,
    canGenerate: Boolean,
    onGenerate: () -> Unit
) {
    Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.ai_compose), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = aiSubColor(isDark))
        Spacer(Modifier.height(10.dp))
        FieldLabel(stringResource(R.string.ai_topic), isDark)
        OutlinedTextField(
            value = topic,
            onValueChange = onTopicChange,
            placeholder = { Text("e.g. Trigonometric Identities") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                FieldLabel(stringResource(R.string.ai_class), isDark)
                OutlinedTextField(
                    value = className,
                    onValueChange = onClassNameChange,
                    placeholder = { Text(stringResource(R.string.ai_class_fmt, 8)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = boardFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                FieldLabel(stringResource(R.string.ai_board), isDark)
                OutlinedTextField(
                    value = board,
                    onValueChange = onBoardChange,
                    placeholder = { Text("CBSE") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    colors = boardFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        FieldLabel(stringResource(R.string.ai_ws_question_types), isDark)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AiWorksheetQuestionType.entries) { type ->
                val typeLabel = when (type) {
                    AiWorksheetQuestionType.TRUE_FALSE -> stringResource(R.string.ai_quiz_tf)
                    AiWorksheetQuestionType.SHORT_ANSWER -> stringResource(R.string.ai_ws_short_ans)
                    AiWorksheetQuestionType.LONG_ANSWER -> stringResource(R.string.ai_ws_long_ans)
                    AiWorksheetQuestionType.FILL_IN_BLANK -> stringResource(R.string.ai_ws_fill_blank)
                    else -> type.displayName
                }
                AiChoiceChip(
                    label = typeLabel,
                    selected = type in selectedTypes,
                    isDark = isDark,
                    onClick = { onToggleType(type) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                FieldLabel(stringResource(R.string.ai_ws_num_questions), isDark)
                Spacer(Modifier.height(6.dp))
                NumberStepper(
                    value = numberOfQuestions.toString(),
                    isDark = isDark,
                    onDecrease = { onNumberOfQuestionsChange(numberOfQuestions - 1) },
                    onIncrease = { onNumberOfQuestionsChange(numberOfQuestions + 1) }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                FieldLabel(stringResource(R.string.ai_ws_marks_per_q), isDark)
                Spacer(Modifier.height(6.dp))
                NumberStepper(
                    value = if (marksPerQuestion == marksPerQuestion.toInt().toFloat()) {
                        marksPerQuestion.toInt().toString()
                    } else {
                        marksPerQuestion.toString()
                    },
                    isDark = isDark,
                    onDecrease = { onMarksPerQuestionChange(marksPerQuestion - 0.5f) },
                    onIncrease = { onMarksPerQuestionChange(marksPerQuestion + 0.5f) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onIncludeAnswerKeyChange(!includeAnswerKey) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Include answer key", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
            AiGradientSwitch(checked = includeAnswerKey, isDark = isDark)
        }
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(
            text = "Generate worksheet",
            useSparkleLogo = true,
            enabled = canGenerate,
            modifier = Modifier.fillMaxWidth(),
            onClick = onGenerate
        )
    }
}

@Composable
private fun FieldLabel(text: String, isDark: Boolean) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun NumberStepper(value: String, isDark: Boolean, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F3F7))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        StepperButton(Icons.Default.Remove, isDark, onDecrease)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = aiTitleColor(isDark))
        StepperButton(Icons.Default.Add, isDark, onIncrease)
    }
}

@Composable
private fun StepperButton(icon: androidx.compose.ui.graphics.vector.ImageVector, isDark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (isDark) Color(0xFF1E293B) else Color.White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = aiTitleColor(isDark), modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun WorksheetPreview(
    result: AiWorksheetResult,
    isDark: Boolean,
    exportingWorksheet: Boolean,
    exportingAnswerKey: Boolean,
    onExportWorksheet: () -> Unit,
    onExportAnswerKey: () -> Unit,
    onNewWorksheet: () -> Unit
) {
    val totalMarks = result.questions.size * result.marksPerQuestion
    val marksText = if (result.marksPerQuestion == result.marksPerQuestion.toInt().toFloat()) {
        result.marksPerQuestion.toInt().toString()
    } else {
        result.marksPerQuestion.toString()
    }
    val totalMarksText = if (totalMarks == totalMarks.toInt().toFloat()) {
        totalMarks.toInt().toString()
    } else {
        totalMarks.toString()
    }
    Column {
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    result.title.ifBlank { "${result.topic} — Worksheet" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = aiTitleColor(isDark)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${result.className} · ${result.board} · ${result.questions.size} questions · $totalMarksText marks",
                    fontSize = 12.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    result.questions.forEachIndexed { index, question ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isDark) Color(0xFF2D1E16) else Color(0xFFFFF7ED)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${index + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AiGradientStart
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                question.questionText,
                                fontSize = 13.sp,
                                color = aiTitleColor(isDark),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F3F7))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    "[$marksText]",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = aiSubColor(isDark)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = if (exportingWorksheet) "Exporting…" else "Worksheet PDF",
                useSparkleLogo = true,
                enabled = !exportingWorksheet,
                modifier = Modifier.weight(1.1f),
                onClick = onExportWorksheet
            )
            AiSecondaryButton(
                text = if (exportingAnswerKey) "Exporting…" else "Answer Key PDF",
                isDark = isDark,
                icon = Icons.Default.Download,
                enabled = !exportingAnswerKey,
                modifier = Modifier.weight(1.1f),
                onClick = onExportAnswerKey
            )
            AiSecondaryButton(
                text = "New",
                isDark = isDark,
                modifier = Modifier.weight(0.6f),
                onClick = onNewWorksheet
            )
        }
    }
}
