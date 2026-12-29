package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.border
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
    var showAnswerKey by remember { mutableStateOf(true) }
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

    AiSplitWorkspace(
        title = stringResource(R.string.ai_quiz_title),
        subtitle = when (phase) {
            QuizPhase.INPUT -> topic.topicName
            QuizPhase.REVIEW -> "Review & edit · ${questions.size} questions"
            QuizPhase.PLACING -> stringResource(R.string.ai_quiz_placing)
        },
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (isLoading) null else stringResource(R.string.ai_preview),
        modifier = modifier,
        leftPane = {
            QuizInputForm(
                topicName = topic.topicName,
                questionType = questionType,
                onQuestionTypeChange = { questionType = it },
                count = count,
                onCountChange = { count = it },
                difficulty = difficulty,
                onDifficultyChange = { difficulty = it },
                showAnswerKey = showAnswerKey,
                onShowAnswerKeyChange = { showAnswerKey = it },
                isDark = isDark,
                isGenerating = isLoading,
                onGenerate = { scope.launch { generate() } }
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
                        label = stringResource(R.string.ai_quiz_writing),
                        subtitle = "Generating $count ${difficulty.lowercase()} questions on \"${topic.topicName}\"."
                    )
                }
                errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                    AiErrorState(errorMessage.orEmpty(), isDark) { errorMessage = null }
                }
                phase == QuizPhase.REVIEW -> QuizReview(
                    topicName = topic.topicName,
                    questionType = questionType,
                    difficulty = difficulty,
                    questions = questions,
                    showAnswerKey = showAnswerKey,
                    onToggleAnswerKey = { showAnswerKey = !showAnswerKey },
                    isDark = isDark,
                    onEdit = { editingIndex = it },
                    onDelete = { idx -> questions = questions.filterIndexed { i, _ -> i != idx } },
                    onAdd = { showAddDialog = true },
                    onRegenerate = { scope.launch { generate() } },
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
                        onDismiss()
                    },
                    onDone = onDismiss
                )
                else -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = stringResource(R.string.ai_quiz_empty_title),
                        subtitle = stringResource(R.string.ai_quiz_empty_sub),
                        isDark = isDark
                    )
                }
            }
        }
    )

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
    showAnswerKey: Boolean,
    onShowAnswerKeyChange: (Boolean) -> Unit,
    isDark: Boolean,
    isGenerating: Boolean = false,
    onGenerate: () -> Unit
) {
    Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
        Text(stringResource(R.string.ai_quiz_topic_upper), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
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
        Text(stringResource(R.string.ai_quiz_type_upper), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiChoiceChip("MCQ", questionType == "MCQ", isDark) { onQuestionTypeChange("MCQ") }
            AiChoiceChip(stringResource(R.string.ai_quiz_tf), questionType == "TRUE_FALSE", isDark) { onQuestionTypeChange("TRUE_FALSE") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiChoiceChip(stringResource(R.string.ai_quiz_fill_blanks), false, isDark, enabled = false) {}
            AiChoiceChip("HOTS", false, isDark, enabled = false) {}
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiChoiceChip(stringResource(R.string.ai_quiz_descriptive), false, isDark, enabled = false) {}
            AiChoiceChip(stringResource(R.string.ai_quiz_mixed), false, isDark, enabled = false) {}
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.ai_quiz_questions_upper), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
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
        Text(stringResource(R.string.ai_quiz_difficulty_upper), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            AiChoiceChip(stringResource(R.string.ai_quiz_easy), difficulty == "EASY", isDark) { onDifficultyChange("EASY") }
            AiChoiceChip(stringResource(R.string.ai_quiz_medium), difficulty == "MEDIUM", isDark) { onDifficultyChange("MEDIUM") }
            AiChoiceChip(stringResource(R.string.ai_quiz_hard), difficulty == "HARD", isDark) { onDifficultyChange("HARD") }
            AiChoiceChip(stringResource(R.string.ai_quiz_expert), false, isDark, enabled = false) {}
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onShowAnswerKeyChange(!showAnswerKey) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.ai_quiz_include_key), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
            AiGradientSwitch(checked = showAnswerKey, isDark = isDark)
        }
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(
            text = stringResource(R.string.ai_quiz_generate),
            useSparkleLogo = true,
            enabled = !isGenerating,
            modifier = Modifier.fillMaxWidth(),
            onClick = onGenerate
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.ai_quiz_empty_sub),
            fontSize = 11.sp,
            color = aiSubColor(isDark)
        )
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
    topicName: String,
    questionType: String,
    difficulty: String,
    questions: List<AiQuizQuestion>,
    showAnswerKey: Boolean,
    onToggleAnswerKey: () -> Unit,
    isDark: Boolean,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onAdd: () -> Unit,
    onRegenerate: () -> Unit,
    onPlace: () -> Unit
) {
    Column {
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$topicName — Quiz",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = aiTitleColor(isDark)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${questions.size} questions · $questionType · ${difficulty.lowercase()} · ${if (showAnswerKey) "answer key on" else "answer key hidden"}",
                            fontSize = 11.5.sp,
                            color = aiSubColor(isDark)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isDark) AiAccent.copy(alpha = 0.16f) else AiAccentSoft)
                            .clickable(onClick = onToggleAnswerKey)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (showAnswerKey) "Hide answers" else "Show answers",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AiAccent
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.heightIn(max = 310.dp).verticalScroll(rememberScrollState())) {
                    questions.forEachIndexed { index, question ->
                        QuizQuestionCard(
                            question = question,
                            index = index,
                            globalShowAnswer = showAnswerKey,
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
                            .background(if (isDark) AiAccent.copy(alpha = 0.14f) else AiAccentSoft)
                            .clickable(onClick = onAdd)
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AiSparkleIcon(tint = AiAccent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add question", color = AiAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = "Place on board",
                useSparkleLogo = true,
                modifier = Modifier.weight(1.25f),
                onClick = onPlace
            )
            AiSecondaryButton(
                text = "Regenerate",
                isDark = isDark,
                modifier = Modifier.weight(0.9f),
                onClick = onRegenerate
            )
        }
    }
}

@Composable
private fun QuizQuestionCard(
    question: AiQuizQuestion,
    index: Int,
    globalShowAnswer: Boolean,
    isDark: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var localReveal by remember(question, globalShowAnswer) { mutableStateOf(globalShowAnswer) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(aiCardBg(isDark))
            .border(1.dp, aiBorderColor(isDark), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Q${index + 1} · ${if (question is AiQuizQuestion.Mcq) "Multiple choice" else "True / False"}",
                fontSize = 11.sp,
                color = AiGradientStart,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isDark) Color(0xFF334155) else Color(0xFFEEF0F6))
                    .clickable { localReveal = !localReveal }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    if (localReveal) "Hide answer" else "Show answer",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = aiTitleColor(isDark)
                )
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                Icons.Default.Edit,
                contentDescription = "Edit",
                tint = aiSubColor(isDark),
                modifier = Modifier.size(17.dp).clip(CircleShape).clickable(onClick = onEdit)
            )
            Spacer(Modifier.width(10.dp))
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(17.dp).clip(CircleShape).clickable(onClick = onDelete)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(question.question, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = aiTitleColor(isDark))
        Spacer(Modifier.height(8.dp))
        when (question) {
            is AiQuizQuestion.Mcq -> question.options.forEachIndexed { i, option ->
                OptionRow(
                    label = "${'A' + i}",
                    text = option,
                    correct = localReveal && i == question.correctOptionIndex,
                    isDark = isDark
                )
            }
            is AiQuizQuestion.TrueFalse -> {
                OptionRow(label = "T", text = "True", correct = localReveal && question.correctAnswer, isDark = isDark)
                OptionRow(label = "F", text = "False", correct = localReveal && !question.correctAnswer, isDark = isDark)
            }
        }
        if (localReveal && !question.explanation.isNullOrBlank()) {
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
        AiAddedToBoardBadge(isDark = isDark)
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Placed on board", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
            Text("$placedCount of ${questions.size}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AiAccent)
        }
        Spacer(Modifier.height(8.dp))
        val progressFraction = if (questions.isEmpty()) 0f else placedCount / questions.size.toFloat()
        LinearProgressIndicator(
            progress = progressFraction,
            color = AiAccent,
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
                        .background(if (status == "Next") (if (isDark) AiAccent.copy(alpha = 0.14f) else AiAccentSoft) else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(20.dp).clip(CircleShape).background(
                            when (status) {
                                "On board" -> Color(0xFF16A34A)
                                "Next" -> AiAccent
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
                            "Next" -> AiAccent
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
