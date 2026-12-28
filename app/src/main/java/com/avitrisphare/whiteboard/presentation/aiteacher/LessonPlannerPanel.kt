package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.AiLessonPlan
import com.avitrisphare.whiteboard.data.remote.AiTeachingStep
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DURATION_OPTIONS = listOf(30, 40, 45, 60)

@Composable
fun LessonPlannerPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    topic: AiTopicSelection,
    worldPoint: () -> Offset,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var durationMinutes by remember { mutableStateOf(40) }
    var selectedLevel by remember { mutableStateOf("Intermediate") }
    var plan by remember { mutableStateOf<AiLessonPlan?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var regeneratingSection by remember { mutableStateOf<String?>(null) }
    var editingSection by remember { mutableStateOf<String?>(null) }
    var isSavingRepo by remember { mutableStateOf(false) }
    var savedRepoMessage by remember { mutableStateOf<String?>(null) }
    var saveErrorMessage by remember { mutableStateOf<String?>(null) }
    var placed by remember { mutableStateOf(false) }
    var retryNonce by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(retryNonce) {
        if (retryNonce <= 0) return@LaunchedEffect
        isLoading = true
        errorMessage = null
        savedRepoMessage = null
        saveErrorMessage = null
        editingSection = null
        when (
            val result = viewModel.generateLessonPlan(
                topic.topicId,
                durationMinutes,
                selectedLevel.lowercase(java.util.Locale.ROOT)
            )
        ) {
            is ApiCall.Ok -> plan = result.value
            is ApiCall.Err -> errorMessage = result.message
        }
        isLoading = false
    }

    fun regenerateSection(section: String) {
        val current = plan ?: return
        scope.launch {
            regeneratingSection = section
            editingSection = null
            savedRepoMessage = null
            saveErrorMessage = null
            when (
                val result = viewModel.regenerateLessonPlanSection(
                    topic.topicId,
                    durationMinutes,
                    section,
                    current,
                    selectedLevel.lowercase(java.util.Locale.ROOT)
                )
            ) {
                is ApiCall.Ok -> plan = result.value
                is ApiCall.Err -> errorMessage = result.message
            }
            regeneratingSection = null
        }
    }

    fun saveToRepository(current: AiLessonPlan) {
        scope.launch {
            isSavingRepo = true
            savedRepoMessage = null
            saveErrorMessage = null
            val pdfBase64 = withContext(Dispatchers.Default) {
                LessonPlanPdfGenerator.generateBase64(current, topic, durationMinutes)
            }
            when (
                val res = viewModel.saveLessonPlan(
                    topicId = topic.topicId,
                    title = "Lesson Plan: ${topic.topicName}",
                    durationMinutes = durationMinutes,
                    plan = current,
                    pdfBase64 = pdfBase64
                )
            ) {
                is ApiCall.Ok -> savedRepoMessage = "Saved PDF & summary to Content Repository"
                is ApiCall.Err -> saveErrorMessage = res.message
            }
            isSavingRepo = false
        }
    }

    val currentPlan = plan
    AiSplitWorkspace(
        title = stringResource(R.string.ai_tool_lesson_planner),
        subtitle = if (placed) stringResource(R.string.ai_added_to_board) else topic.topicName,
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (isLoading) null else stringResource(R.string.ai_preview),
        modifier = modifier,
        leftPane = {
            Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.ai_compose), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = aiSubColor(isDark))
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.ai_topic), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(aiCardBg(isDark))
                        .border(1.dp, aiBorderColor(isDark), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(topic.topicName, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = aiTitleColor(isDark))
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.ai_lp_grade_subject), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(aiCardBg(isDark))
                            .border(1.dp, aiBorderColor(isDark), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(topic.standardLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(aiCardBg(isDark))
                            .border(1.dp, aiBorderColor(isDark), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(topic.subjectLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Level", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Basic", "Intermediate", "Advanced").forEach { level ->
                        val active = selectedLevel == level
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF4F46E5) else aiCardBg(isDark))
                                .border(
                                    1.dp,
                                    if (active) Color(0xFF4F46E5) else aiBorderColor(isDark),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = !isLoading && regeneratingSection == null && !isSavingRepo) {
                                    selectedLevel = level
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = level,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else aiTitleColor(isDark)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.ai_lp_duration).trimEnd(':'), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(6.dp))
                DurationSelectorRow(
                    selectedMinutes = durationMinutes,
                    isDark = isDark,
                    enabled = !isLoading && regeneratingSection == null && !isSavingRepo,
                    onSelect = { durationMinutes = it }
                )
                Spacer(Modifier.height(16.dp))
                AiPrimaryButton(
                    text = if (currentPlan == null) stringResource(R.string.ai_lp_generate) else stringResource(R.string.ai_lp_regenerate),
                    useSparkleLogo = true,
                    enabled = !isLoading && regeneratingSection == null && !isSavingRepo,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { retryNonce++ }
                )
            }
        },
        rightPane = {
            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AiLoadingState(
                        isDark = isDark,
                        label = stringResource(R.string.ai_lp_creating),
                        subtitle = "Writing objectives, intro and key concepts on \"${topic.topicName}\"."
                    )
                }
                errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                    AiErrorState(errorMessage.orEmpty(), isDark) { retryNonce++ }
                }
                placed && currentPlan != null -> LessonPlanPlacedState(
                    topic = topic,
                    plan = currentPlan,
                    durationMinutes = durationMinutes,
                    isDark = isDark,
                    onAddAnother = { placed = false },
                    onDone = onDismiss
                )
                currentPlan != null -> LessonPlanReview(
                    topic = topic,
                    plan = currentPlan,
                    durationMinutes = durationMinutes,
                    isDark = isDark,
                    regeneratingSection = regeneratingSection,
                    editingSection = editingSection,
                    isSavingRepo = isSavingRepo,
                    savedRepoMessage = savedRepoMessage,
                    saveErrorMessage = saveErrorMessage,
                    onStartEdit = { editingSection = it },
                    onCancelEdit = { editingSection = null },
                    onUpdatePlan = {
                        plan = it
                        editingSection = null
                        savedRepoMessage = null
                        saveErrorMessage = null
                    },
                    onRegenerate = ::regenerateSection,
                    onSaveRepo = { saveToRepository(currentPlan) },
                    onPlace = {
                        viewModel.placeLessonPlanOnBoard(
                            currentPlan,
                            topic.topicName,
                            topic.standardLabel,
                            topic.subjectLabel,
                            worldPoint()
                        )
                        onDismiss()
                    }
                )
                else -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = stringResource(R.string.ai_lp_empty_title),
                        subtitle = stringResource(R.string.ai_fill_options_hint),
                        isDark = isDark
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationSelectorRow(
    selectedMinutes: Int,
    isDark: Boolean,
    enabled: Boolean,
    onSelect: (Int) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DURATION_OPTIONS.forEach { mins ->
            val selected = mins == selectedMinutes
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .then(if (selected) Modifier.background(aiGradientBrush()) else Modifier.background(aiCardBg(isDark)))
                    .border(
                        1.dp,
                        if (selected) Color.Transparent else aiBorderColor(isDark),
                        RoundedCornerShape(50)
                    )
                    .clickable(enabled = enabled && !selected) { onSelect(mins) }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "$mins min",
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else aiTitleColor(isDark),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun LessonPlanReview(
    topic: AiTopicSelection,
    plan: AiLessonPlan,
    durationMinutes: Int,
    isDark: Boolean,
    regeneratingSection: String?,
    editingSection: String?,
    isSavingRepo: Boolean,
    savedRepoMessage: String?,
    saveErrorMessage: String?,
    onStartEdit: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onUpdatePlan: (AiLessonPlan) -> Unit,
    onRegenerate: (String) -> Unit,
    onSaveRepo: () -> Unit,
    onPlace: () -> Unit
) {
    val flowTotal = plan.teachingFlow.sumOf { it.durationMinutes }
    val tags = listOfNotNull(
        topic.standardLabel.takeIf { it.isNotBlank() },
        topic.subjectLabel.takeIf { it.isNotBlank() },
        "${if (flowTotal > 0) flowTotal else durationMinutes} minutes"
    ).joinToString(" · ")
    Column {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = aiPanelBg(isDark),
            border = BorderStroke(1.dp, aiBorderColor(isDark)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(aiGradientBrush())
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 390.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(
                            topic.topicName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = aiTitleColor(isDark)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            tags,
                            fontSize = 12.sp,
                            color = aiSubColor(isDark)
                        )
                    }
            EditableBulletSection(
                heading = "Learning Objectives",
                items = plan.learningObjectives,
                isDark = isDark,
                isEditing = editingSection == "learningObjectives",
                isRegenerating = regeneratingSection == "learningObjectives",
                onEdit = { onStartEdit("learningObjectives") },
                onCancelEdit = onCancelEdit,
                onSaveEdit = { onUpdatePlan(plan.copy(learningObjectives = it)) },
                onRegenerate = { onRegenerate("learningObjectives") }
            )

            TeachingFlowSection(
                steps = plan.teachingFlow,
                totalMinutes = flowTotal,
                isDark = isDark,
                isEditing = editingSection == "teachingFlow",
                isRegenerating = regeneratingSection == "teachingFlow",
                onEdit = { onStartEdit("teachingFlow") },
                onCancelEdit = onCancelEdit,
                onSaveEdit = { onUpdatePlan(plan.copy(teachingFlow = it)) },
                onRegenerate = { onRegenerate("teachingFlow") }
            )

            EditableBulletSection(
                heading = "Classroom Activities",
                items = plan.classroomActivities,
                isDark = isDark,
                isEditing = editingSection == "classroomActivities",
                isRegenerating = regeneratingSection == "classroomActivities",
                onEdit = { onStartEdit("classroomActivities") },
                onCancelEdit = onCancelEdit,
                onSaveEdit = { onUpdatePlan(plan.copy(classroomActivities = it)) },
                onRegenerate = { onRegenerate("classroomActivities") }
            )

            EditableBulletSection(
                heading = "Homework",
                items = plan.homework,
                isDark = isDark,
                isEditing = editingSection == "homework",
                isRegenerating = regeneratingSection == "homework",
                onEdit = { onStartEdit("homework") },
                onCancelEdit = onCancelEdit,
                onSaveEdit = { onUpdatePlan(plan.copy(homework = it)) },
                onRegenerate = { onRegenerate("homework") }
            )

            EditableBulletSection(
                heading = "Assessment Ideas",
                items = plan.assignmentIdeas,
                isDark = isDark,
                isEditing = editingSection == "assignmentIdeas",
                isRegenerating = regeneratingSection == "assignmentIdeas",
                onEdit = { onStartEdit("assignmentIdeas") },
                onCancelEdit = onCancelEdit,
                onSaveEdit = { onUpdatePlan(plan.copy(assignmentIdeas = it)) },
                onRegenerate = { onRegenerate("assignmentIdeas") }
            )

            EditableBulletSection(
                heading = "Expected Learning Outcomes",
                items = plan.expectedLearningOutcomes,
                isDark = isDark,
                isEditing = editingSection == "expectedLearningOutcomes",
                isRegenerating = regeneratingSection == "expectedLearningOutcomes",
                onEdit = { onStartEdit("expectedLearningOutcomes") },
                onCancelEdit = onCancelEdit,
                onSaveEdit = { onUpdatePlan(plan.copy(expectedLearningOutcomes = it)) },
                onRegenerate = { onRegenerate("expectedLearningOutcomes") }
            )
                }
            }
        }
        if (savedRepoMessage != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFDCFCE7))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(savedRepoMessage, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF166534))
            }
        }
        if (saveErrorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) Color(0xFF451A1A) else Color(0xFFFEE2E2))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    saveErrorMessage,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1.35f)) {
                AiPrimaryButton(
                    text = "Insert on board",
                    useSparkleLogo = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onPlace
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = aiPanelBg(isDark),
                border = BorderStroke(1.dp, aiBorderColor(isDark)),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isSavingRepo, onClick = onSaveRepo)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.BookmarkAdded, contentDescription = null, tint = AiAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isSavingRepo) "Saving…" else "Save PDF",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = aiTitleColor(isDark)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderActions(
    heading: String,
    isDark: Boolean,
    isEditing: Boolean,
    isRegenerating: Boolean,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            heading,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = aiTitleColor(isDark),
            modifier = Modifier.weight(1f)
        )
        if (!isEditing) {
            SectionPillButton(
                icon = Icons.Default.Edit,
                label = "Edit",
                isDark = isDark,
                enabled = !isRegenerating,
                onClick = onEdit
            )
            Spacer(Modifier.width(6.dp))
            SectionPillButton(
                icon = Icons.Default.Refresh,
                label = if (isRegenerating) "…" else "Regen",
                isDark = isDark,
                enabled = !isRegenerating,
                onClick = onRegenerate
            )
        }
    }
}

@Composable
private fun SectionPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDark: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isDark) Color(0xFF1E293B) else Color.White)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = aiSubColor(isDark), modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = aiTitleColor(isDark))
    }
}

@Composable
private fun EditableBulletSection(
    heading: String,
    items: List<String>,
    isDark: Boolean,
    isEditing: Boolean,
    isRegenerating: Boolean,
    onEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveEdit: (List<String>) -> Unit,
    onRegenerate: () -> Unit
) {
    var draftText by remember(items, isEditing) { mutableStateOf(items.joinToString("\n")) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(aiCardBg(isDark))
            .padding(12.dp)
    ) {
        SectionHeaderActions(
            heading = heading,
            isDark = isDark,
            isEditing = isEditing,
            isRegenerating = isRegenerating,
            onEdit = onEdit,
            onRegenerate = onRegenerate
        )
        Spacer(Modifier.height(8.dp))
        if (isEditing) {
            Text("One point per line:", fontSize = 11.sp, color = aiSubColor(isDark))
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                colors = boardFieldColors(isDark),
                modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp)
            )
            Spacer(Modifier.height(8.dp))
            EditSaveCancelRow(
                isDark = isDark,
                onCancel = onCancelEdit,
                onSave = {
                    val updated = draftText.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotEmpty() }
                    onSaveEdit(updated)
                }
            )
        } else if (items.isEmpty()) {
            Text("—", fontSize = 12.sp, color = aiSubColor(isDark))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items.forEach { item ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("•", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AiAccent, modifier = Modifier.padding(end = 6.dp))
                        Text(item, fontSize = 12.sp, lineHeight = 17.sp, color = aiTitleColor(isDark), modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TeachingFlowSection(
    steps: List<AiTeachingStep>,
    totalMinutes: Int,
    isDark: Boolean,
    isEditing: Boolean,
    isRegenerating: Boolean,
    onEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveEdit: (List<AiTeachingStep>) -> Unit,
    onRegenerate: () -> Unit
) {
    val draftSteps = remember(steps, isEditing) {
        mutableStateListOf<AiTeachingStep>().apply { addAll(steps) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(aiCardBg(isDark))
            .padding(12.dp)
    ) {
        SectionHeaderActions(
            heading = if (totalMinutes > 0) "Teaching Flow ($totalMinutes min)" else "Teaching Flow",
            isDark = isDark,
            isEditing = isEditing,
            isRegenerating = isRegenerating,
            onEdit = onEdit,
            onRegenerate = onRegenerate
        )
        Spacer(Modifier.height(8.dp))
        if (isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                draftSteps.forEachIndexed { idx, step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFF1E293B) else Color.White)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = step.stepTitle,
                                onValueChange = { draftSteps[idx] = step.copy(stepTitle = it) },
                                label = { Text("Step ${idx + 1}") },
                                singleLine = true,
                                colors = boardFieldColors(isDark),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = step.durationMinutes.toString(),
                                onValueChange = { v ->
                                    val parsed = v.filter { it.isDigit() }.toIntOrNull() ?: 0
                                    draftSteps[idx] = step.copy(durationMinutes = parsed)
                                },
                                label = { Text("Min") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = boardFieldColors(isDark),
                                modifier = Modifier.width(68.dp)
                            )
                        }
                        OutlinedTextField(
                            value = step.description,
                            onValueChange = { draftSteps[idx] = step.copy(description = it) },
                            label = { Text("Details") },
                            colors = boardFieldColors(isDark),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                EditSaveCancelRow(
                    isDark = isDark,
                    onCancel = onCancelEdit,
                    onSave = { onSaveEdit(draftSteps.filter { it.stepTitle.isNotBlank() }) }
                )
            }
        } else if (steps.isEmpty()) {
            Text("—", fontSize = 12.sp, color = aiSubColor(isDark))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                steps.forEachIndexed { idx, step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFF1E293B) else Color.White)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${idx + 1}. ${step.stepTitle}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = aiTitleColor(isDark),
                                modifier = Modifier.weight(1f)
                            )
                            if (step.durationMinutes > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isDark) AiAccent.copy(alpha = 0.16f) else AiAccentSoft)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "${step.durationMinutes} min",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AiAccent
                                    )
                                }
                            }
                        }
                        if (step.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                step.description,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = aiSubColor(isDark)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditSaveCancelRow(isDark: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onCancel)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Close, contentDescription = "Cancel", tint = aiSubColor(isDark), modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Cancel", fontSize = 11.5.sp, color = aiSubColor(isDark), fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(6.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(aiGradientBrush())
                .clickable(onClick = onSave)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Check, contentDescription = "Save", tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Save", fontSize = 11.5.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LessonPlanPlacedState(
    topic: AiTopicSelection,
    plan: AiLessonPlan,
    durationMinutes: Int,
    isDark: Boolean,
    onAddAnother: () -> Unit,
    onDone: () -> Unit
) {
    val placedItems = remember(plan) {
        listOfNotNull(
            "Learning objectives".takeIf { plan.learningObjectives.isNotEmpty() }
        ) + plan.teachingFlow.map { "${it.stepTitle} (${it.durationMinutes} min)" } + listOfNotNull(
            "Classroom activities".takeIf { plan.classroomActivities.isNotEmpty() },
            "Homework".takeIf { plan.homework.isNotEmpty() },
            "Assessment ideas".takeIf { plan.assignmentIdeas.isNotEmpty() },
            "Expected learning outcomes".takeIf { plan.expectedLearningOutcomes.isNotEmpty() }
        )
    }
    val flowTotal = plan.teachingFlow.sumOf { it.durationMinutes }
    val meta = listOfNotNull(
        topic.standardLabel.takeIf { it.isNotBlank() },
        topic.subjectLabel.takeIf { it.isNotBlank() },
        "${if (flowTotal > 0) flowTotal else durationMinutes} minutes"
    ).joinToString(" · ")

    Column(modifier = Modifier.fillMaxWidth()) {
        AiAddedToBoardBadge(isDark = isDark)
        Spacer(Modifier.height(12.dp))
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(topic.topicName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = aiTitleColor(isDark))
                Spacer(Modifier.height(2.dp))
                Text(meta, fontSize = 12.sp, color = aiSubColor(isDark))
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    placedItems.forEach { label ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(6.dp).clip(CircleShape).background(AiAccent)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(label, fontSize = 13.sp, color = aiTitleColor(isDark))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = "Add another",
                useSparkleLogo = true,
                modifier = Modifier.weight(1.2f),
                onClick = onAddAnother
            )
            AiSecondaryButton(
                text = "Done",
                isDark = isDark,
                modifier = Modifier.weight(0.8f),
                onClick = onDone
            )
        }
    }
}
