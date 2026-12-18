package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.core.theme.BrandOrange
import com.avitrisphare.whiteboard.data.remote.AiQuizQuestion
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.BoardModal
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors
import kotlinx.coroutines.launch

private enum class QuizPhase { INPUT, REVIEW, PLACING }

@Composable
fun QuizGeneratorPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    topic: AiTopicSelection,
    worldPoint: () -> Offset,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf(QuizPhase.INPUT) }
    var questionType by remember { mutableStateOf("MCQ") }
    var count by remember { mutableStateOf(3) }
    var difficulty by remember { mutableStateOf("MEDIUM") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var questions by remember { mutableStateOf<List<AiQuizQuestion>>(emptyList()) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var placedCount by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    suspend fun generate() {
        isLoading = true
        errorMessage = null
        when (val result = viewModel.generateQuiz(topic.topicId, questionType, count, difficulty)) {
            is ApiCall.Ok -> {
                questions = result.value.questions
                placedCount = 0
                phase = QuizPhase.REVIEW
            }
            is ApiCall.Err -> errorMessage = result.message
        }
        isLoading = false
    }

    fun placeOne(index: Int) {
        val question = questions.getOrNull(index) ?: return
        viewModel.placeQuizQuestionOnBoard(question, index, worldPoint())
        placedCount = index + 1
    }

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = "Quiz Generator",
                subtitle = when (phase) {
                    QuizPhase.INPUT -> "Create a quiz"
                    QuizPhase.REVIEW -> "Review & edit · ${questions.size} questions"
                    QuizPhase.PLACING -> "Placing on board"
                },
                isDark = isDark,
                onBack = onBack,
                onClose = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            when {
                isLoading -> AiLoadingState(isDark, "Writing questions…")
                errorMessage != null -> AiErrorState(errorMessage.orEmpty(), isDark) { errorMessage = null }
                phase == QuizPhase.INPUT -> QuizInputForm(
                    topicName = topic.topicName,
                    questionType = questionType,
                    onQuestionTypeChange = { questionType = it },
                    count = count,
                    onCountChange = { count = it },
                    difficulty = difficulty,
                    onDifficultyChange = { difficulty = it },
                    isDark = isDark,
                    onGenerate = { scope.launch { generate() } }
                )
                phase == QuizPhase.REVIEW -> QuizReview(
                    questions = questions,
                    isDark = isDark,
                    onEdit = { editingIndex = it },
                    onDelete = { idx -> questions = questions.filterIndexed { i, _ -> i != idx } },
                    onAdd = { showAddDialog = true },
                    onPlace = {
                        if (questions.isNotEmpty()) {
                            placeOne(0)
                            phase = QuizPhase.PLACING
                        }
                    }
                )
                phase == QuizPhase.PLACING -> QuizPlacing(
                    questions = questions,
                    placedCount = placedCount,
                    isDark = isDark,
                    onPlaceNext = { placeOne(placedCount) },
                    onPlaceAllRemaining = {
                        for (i in placedCount until questions.size) placeOne(i)
                    },
                    onDone = onDismiss
                )
            }
        }
    }

    if (editingIndex != null) {
        val idx = editingIndex!!
        QuizQuestionEditorDialog(
            initial = questions.getOrNull(idx),
            isDark = isDark,
            onDismiss = { editingIndex = null },
            onSave = { edited ->
                questions = questions.toMutableList().also { it[idx] = edited }
                editingIndex = null
            }
        )
    }
    if (showAddDialog) {
        QuizQuestionEditorDialog(
            initial = null,
            isDark = isDark,
            onDismiss = { showAddDialog = false },
            onSave = { created ->
                questions = questions + created
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun QuizInputForm(
    topicName: String,
    questionType: String,
    onQuestionTypeChange: (String) -> Unit,
    count: Int,
    onCountChange: (Int) -> Unit,
    difficulty: String,
    onDifficultyChange: (String) -> Unit,
    isDark: Boolean,
    onGenerate: () -> Unit
) {
    Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
        Text("TOPIC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = topicName,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Text("QUESTION TYPE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiChoiceChip("MCQ", questionType == "MCQ", isDark) { onQuestionTypeChange("MCQ") }
            AiChoiceChip("True / False", questionType == "TRUE_FALSE", isDark) { onQuestionTypeChange("TRUE_FALSE") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiChoiceChip("Fill in the Blanks", false, isDark, enabled = false) {}
            AiChoiceChip("HOTS", false, isDark, enabled = false) {}
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiChoiceChip("Descriptive", false, isDark, enabled = false) {}
            AiChoiceChip("Mixed", false, isDark, enabled = false) {}
        }
        Spacer(Modifier.height(14.dp))
        Text("QUESTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepperButton("−", enabled = count > 1, isDark = isDark) { onCountChange((count - 1).coerceAtLeast(1)) }
            Text(
                "$count",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = aiTitleColor(isDark),
                textAlign = TextAlign.Center,
                modifier = Modifier.width(36.dp)
            )
            StepperButton("+", enabled = count < 3, isDark = isDark) { onCountChange((count + 1).coerceAtMost(3)) }
            Spacer(Modifier.width(10.dp))
            Text("1–3", fontSize = 12.sp, color = aiSubColor(isDark))
        }
        Spacer(Modifier.height(14.dp))
        Text("DIFFICULTY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            AiChoiceChip("Easy", difficulty == "EASY", isDark) { onDifficultyChange("EASY") }
            AiChoiceChip("Medium", difficulty == "MEDIUM", isDark) { onDifficultyChange("MEDIUM") }
            AiChoiceChip("Hard", difficulty == "HARD", isDark) { onDifficultyChange("HARD") }
            AiChoiceChip("Expert", false, isDark, enabled = false) {}
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(aiCardBg(isDark))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Answer key included automatically", fontSize = 12.sp, color = aiSubColor(isDark))
        }
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(text = "Generate quiz", icon = Icons.Default.AutoAwesome, modifier = Modifier.fillMaxWidth(), onClick = onGenerate)
    }
}

@Composable
private fun StepperButton(label: String, enabled: Boolean, isDark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F3F7))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (enabled) aiTitleColor(isDark) else aiSubColor(isDark))
    }
}

@Composable
private fun QuizReview(
    questions: List<AiQuizQuestion>,
    isDark: Boolean,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onAdd: () -> Unit,
    onPlace: () -> Unit
) {
    Column {
        Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
            questions.forEachIndexed { index, question ->
                QuizQuestionCard(
                    question = question,
                    index = index,
                    isDark = isDark,
                    onEdit = { onEdit(index) },
                    onDelete = { onDelete(index) }
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFF4EC))
                    .clickable(onClick = onAdd)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add question", color = BrandOrange, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiSecondaryButton(text = "Export PDF", isDark = isDark, enabled = false, modifier = Modifier.weight(1f)) {}
            AiPrimaryButton(text = "Place on board", icon = Icons.Default.Computer, modifier = Modifier.weight(1f), onClick = onPlace)
        }
    }
}

@Composable
private fun QuizQuestionCard(question: AiQuizQuestion, index: Int, isDark: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(aiCardBg(isDark)).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFDCE3FF)).padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("Q${index + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (question is AiQuizQuestion.Mcq) "MCQ" else "T/F",
                fontSize = 11.sp,
                color = aiSubColor(isDark),
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Default.Edit,
                contentDescription = "Edit",
                tint = aiSubColor(isDark),
                modifier = Modifier.size(18.dp).clip(CircleShape).clickable(onClick = onEdit)
            )
            Spacer(Modifier.width(12.dp))
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(18.dp).clip(CircleShape).clickable(onClick = onDelete)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(question.question, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = aiTitleColor(isDark))
        Spacer(Modifier.height(8.dp))
        when (question) {
            is AiQuizQuestion.Mcq -> question.options.forEachIndexed { i, option ->
                OptionRow(label = "${'A' + i}", text = option, correct = i == question.correctOptionIndex, isDark = isDark)
            }
            is AiQuizQuestion.TrueFalse -> {
                OptionRow(label = "T", text = "True", correct = question.correctAnswer, isDark = isDark)
                OptionRow(label = "F", text = "False", correct = !question.correctAnswer, isDark = isDark)
            }
        }
        if (!question.explanation.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(question.explanation.orEmpty(), fontSize = 11.sp, color = aiSubColor(isDark), lineHeight = 15.sp)
        }
    }
}

@Composable
private fun OptionRow(label: String, text: String, correct: Boolean, isDark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (correct) Color(0xFFDCFCE7) else if (isDark) Color(0xFF1E293B) else Color.White)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(20.dp).clip(CircleShape)
                .background(if (correct) Color(0xFF16A34A) else if (isDark) Color(0xFF334155) else Color(0xFFE5E7EB)),
            contentAlignment = Alignment.Center
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (correct) Color.White else aiTitleColor(isDark))
        }
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, color = aiTitleColor(isDark), modifier = Modifier.weight(1f))
        if (correct) Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun QuizPlacing(
    questions: List<AiQuizQuestion>,
    placedCount: Int,
    isDark: Boolean,
    onPlaceNext: () -> Unit,
    onPlaceAllRemaining: () -> Unit,
    onDone: () -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Placed on board", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
            Text("$placedCount of ${questions.size}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandOrange)
        }
        Spacer(Modifier.height(8.dp))
        val progressFraction = if (questions.isEmpty()) 0f else placedCount / questions.size.toFloat()
        LinearProgressIndicator(
            progress = progressFraction,
            color = BrandOrange,
            trackColor = aiCardBg(isDark),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
        )
        Spacer(Modifier.height(16.dp))
        Text("QUESTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        Column(modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
            questions.forEachIndexed { index, question ->
                val status = when {
                    index < placedCount -> "On board"
                    index == placedCount -> "Next"
                    else -> "Queued"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (status == "Next") Color(0xFFFFF4EC) else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(20.dp).clip(CircleShape).background(
                            when (status) {
                                "On board" -> Color(0xFF16A34A)
                                "Next" -> BrandOrange
                                else -> if (isDark) Color(0xFF334155) else Color(0xFFE5E7EB)
                            }
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (status == "On board") {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        } else {
                            Text(
                                "${index + 1}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (status == "Next") Color.White else aiSubColor(isDark)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Q${index + 1} · ${question.question}",
                        fontSize = 12.sp,
                        color = aiTitleColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when (status) {
                            "On board" -> Color(0xFF16A34A)
                            "Next" -> BrandOrange
                            else -> aiSubColor(isDark)
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (placedCount < questions.size) {
            AiPrimaryButton(
                text = "Place next question (Q${placedCount + 1})",
                icon = Icons.Default.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
                onClick = onPlaceNext
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AiSecondaryButton(text = "Place all remaining", isDark = isDark, icon = Icons.Default.DoneAll, modifier = Modifier.weight(1f), onClick = onPlaceAllRemaining)
                AiSecondaryButton(text = "Done", isDark = isDark, icon = Icons.Default.CheckCircle, modifier = Modifier.weight(1f), onClick = onDone)
            }
        } else {
            AiPrimaryButton(text = "Done", icon = Icons.Default.CheckCircle, modifier = Modifier.fillMaxWidth(), onClick = onDone)
        }
    }
}

@Composable
private fun QuizQuestionEditorDialog(
    initial: AiQuizQuestion?,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (AiQuizQuestion) -> Unit
) {
    var isTrueFalse by remember { mutableStateOf(initial is AiQuizQuestion.TrueFalse) }
    var questionText by remember { mutableStateOf(initial?.question.orEmpty()) }
    var explanationText by remember { mutableStateOf(initial?.explanation.orEmpty()) }
    var options by remember {
        mutableStateOf(
            when (initial) {
                is AiQuizQuestion.Mcq -> (initial.options + List(4) { "" }).take(4).toMutableList()
                else -> mutableListOf("", "", "", "")
            }
        )
    }
    var correctIndex by remember { mutableStateOf((initial as? AiQuizQuestion.Mcq)?.correctOptionIndex ?: 0) }
    var correctBool by remember { mutableStateOf((initial as? AiQuizQuestion.TrueFalse)?.correctAnswer ?: true) }

    BoardModal(
        title = if (initial == null) "Add question" else "Edit question",
        onDismiss = onDismiss,
        confirmLabel = "Save",
        onConfirm = {
            val result: AiQuizQuestion = if (isTrueFalse) {
                AiQuizQuestion.TrueFalse(questionText.trim(), correctBool, explanationText.trim().takeIf { it.isNotBlank() })
            } else {
                AiQuizQuestion.Mcq(questionText.trim(), options.map { it.trim() }, correctIndex, explanationText.trim().takeIf { it.isNotBlank() })
            }
            onSave(result)
        },
        isDark = isDark
    ) {
        if (initial == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiChoiceChip("MCQ", !isTrueFalse, isDark) { isTrueFalse = false }
                AiChoiceChip("True / False", isTrueFalse, isDark) { isTrueFalse = true }
            }
            Spacer(Modifier.height(10.dp))
        }
        OutlinedTextField(
            value = questionText,
            onValueChange = { questionText = it },
            label = { Text("Question") },
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        if (isTrueFalse) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiChoiceChip("True", correctBool, isDark) { correctBool = true }
                AiChoiceChip("False", !correctBool, isDark) { correctBool = false }
            }
        } else {
            options.forEachIndexed { i, value ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    AiChoiceChip("${'A' + i}", correctIndex == i, isDark) { correctIndex = i }
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = value,
                        onValueChange = { v -> options = options.toMutableList().also { it[i] = v } },
                        singleLine = true,
                        colors = boardFieldColors(isDark),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = explanationText,
            onValueChange = { explanationText = it },
            label = { Text("Explanation (optional)") },
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
