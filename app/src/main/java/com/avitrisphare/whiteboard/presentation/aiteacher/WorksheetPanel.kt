package com.avitrisphare.whiteboard.presentation.aiteacher

import android.widget.Toast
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
import androidx.compose.material.icons.filled.AutoAwesome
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

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = "Worksheet",
                subtitle = if (result != null) "Review & export" else "Fill in the details",
                isDark = isDark,
                onBack = onBack,
                onClose = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            val currentResult = result
            when {
                isLoading -> AiLoadingState(isDark, "Writing the worksheet…")
                errorMessage != null -> AiErrorState(errorMessage.orEmpty(), isDark, onRetry = ::generate)
                currentResult != null -> WorksheetPreview(
                    result = currentResult,
                    isDark = isDark,
                    exportingWorksheet = exportingWorksheet,
                    exportingAnswerKey = exportingAnswerKey,
                    onExportWorksheet = { exportPdf(includeAnswers = false) },
                    onExportAnswerKey = { exportPdf(includeAnswers = true) },
                    onNewWorksheet = { result = null }
                )
                else -> WorksheetInputForm(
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
                    isDark = isDark,
                    canGenerate = canGenerate(),
                    onGenerate = ::generate
                )
            }
        }
    }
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
    isDark: Boolean,
    canGenerate: Boolean,
    onGenerate: () -> Unit
) {
    Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
        FieldLabel("Topic", isDark)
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
                FieldLabel("Class", isDark)
                OutlinedTextField(
                    value = className,
                    onValueChange = onClassNameChange,
                    placeholder = { Text("Class 8") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    colors = boardFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                FieldLabel("Board", isDark)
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
        FieldLabel("Question types", isDark)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AiWorksheetQuestionType.entries) { type ->
                AiChoiceChip(
                    label = type.displayName,
                    selected = type in selectedTypes,
                    isDark = isDark,
                    onClick = { onToggleType(type) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                FieldLabel("Number of questions", isDark)
                Spacer(Modifier.height(6.dp))
                NumberStepper(
                    value = numberOfQuestions.toString(),
                    isDark = isDark,
                    onDecrease = { onNumberOfQuestionsChange(numberOfQuestions - 1) },
                    onIncrease = { onNumberOfQuestionsChange(numberOfQuestions + 1) }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                FieldLabel("Marks per question", isDark)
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
        Spacer(Modifier.height(20.dp))
        AiPrimaryButton(
            text = "Generate",
            icon = Icons.Default.AutoAwesome,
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
    Column {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFDCFCE7)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(result.title.ifBlank { result.topic }, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = aiTitleColor(isDark))
        Spacer(Modifier.height(4.dp))
        Text(
            "${result.className} · ${result.board} · ${result.questions.size} questions · $totalMarks marks",
            fontSize = 12.sp,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
            result.questions.forEachIndexed { index, question ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text("${index + 1}.", fontSize = 13.sp, color = aiSubColor(isDark))
                    Spacer(Modifier.width(6.dp))
                    Text(question.questionText, fontSize = 13.sp, color = aiTitleColor(isDark))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiSecondaryButton(
                text = if (exportingWorksheet) "Exporting…" else "Worksheet PDF",
                isDark = isDark,
                icon = Icons.Default.Download,
                enabled = !exportingWorksheet,
                modifier = Modifier.weight(1f),
                onClick = onExportWorksheet
            )
            AiSecondaryButton(
                text = if (exportingAnswerKey) "Exporting…" else "Answer Key PDF",
                isDark = isDark,
                icon = Icons.Default.Download,
                enabled = !exportingAnswerKey,
                modifier = Modifier.weight(1f),
                onClick = onExportAnswerKey
            )
        }
        Spacer(Modifier.height(10.dp))
        AiPrimaryButton(text = "New Worksheet", modifier = Modifier.fillMaxWidth(), onClick = onNewWorksheet)
    }
}
