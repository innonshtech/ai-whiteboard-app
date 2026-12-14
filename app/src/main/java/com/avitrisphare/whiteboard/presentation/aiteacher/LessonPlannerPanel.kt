package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.AiLessonPlan
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import kotlinx.coroutines.launch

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
    var plan by remember { mutableStateOf<AiLessonPlan?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var regeneratingSection by remember { mutableStateOf<String?>(null) }
    var placed by remember { mutableStateOf(false) }
    var retryNonce by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(topic.topicId, retryNonce) {
        isLoading = true
        errorMessage = null
        when (val result = viewModel.generateLessonPlan(topic.topicId)) {
            is ApiCall.Ok -> plan = result.value
            is ApiCall.Err -> errorMessage = result.message
        }
        isLoading = false
    }

    fun regenerateSection(section: String) {
        scope.launch {
            regeneratingSection = section
            when (val result = viewModel.generateLessonPlan(topic.topicId)) {
                is ApiCall.Ok -> {
                    val fresh = result.value
                    val current = plan
                    plan = if (current == null) {
                        fresh
                    } else {
                        when (section) {
                            "objectives" -> current.copy(learningObjectives = fresh.learningObjectives)
                            "flow" -> current.copy(teachingFlow = fresh.teachingFlow)
                            "activities" -> current.copy(classroomActivities = fresh.classroomActivities)
                            "assignments" -> current.copy(assignmentIdeas = fresh.assignmentIdeas)
                            else -> current
                        }
                    }
                }
                is ApiCall.Err -> errorMessage = result.message
            }
            regeneratingSection = null
        }
    }

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = "Lesson Planner",
                subtitle = if (placed) "Added to board" else "Review & edit",
                isDark = isDark,
                onBack = onBack,
                onClose = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            val currentPlan = plan
            when {
                isLoading -> AiLoadingState(isDark, "Writing the lesson plan…")
                errorMessage != null -> AiErrorState(errorMessage.orEmpty(), isDark) { retryNonce++ }
                placed && currentPlan != null -> LessonPlanPlacedState(currentPlan, isDark, onDone = onDismiss)
                currentPlan != null -> LessonPlanReview(
                    topic = topic,
                    plan = currentPlan,
                    isDark = isDark,
                    regeneratingSection = regeneratingSection,
                    onRegenerate = ::regenerateSection,
                    onPlace = {
                        viewModel.placeLessonPlanOnBoard(currentPlan, topic.topicName, topic.standardLabel, topic.subjectLabel, worldPoint())
                        placed = true
                    }
                )
            }
        }
    }
}

@Composable
private fun LessonPlanReview(
    topic: AiTopicSelection,
    plan: AiLessonPlan,
    isDark: Boolean,
    regeneratingSection: String?,
    onRegenerate: (String) -> Unit,
    onPlace: () -> Unit
) {
    val totalMinutes = plan.teachingFlow.sumOf { it.durationMinutes }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(aiCardBg(isDark))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tags = listOfNotNull(
                topic.standardLabel.takeIf { it.isNotBlank() },
                topic.subjectLabel.takeIf { it.isNotBlank() },
                if (totalMinutes > 0) "$totalMinutes min" else null
            ).joinToString(" · ")
            Text(
                "${topic.topicName} $tags",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = aiSubColor(isDark),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState()),
        ) {
            RegenerableSection(
                heading = "Learning Objectives",
                body = plan.learningObjectives.joinToString("  •  "),
                isDark = isDark,
                isRegenerating = regeneratingSection == "objectives",
                onRegenerate = { onRegenerate("objectives") }
            )
            Spacer(Modifier.height(10.dp))
            RegenerableSection(
                heading = "Teaching Flow",
                body = plan.teachingFlow.joinToString("  →  ") { it.stepTitle },
                isDark = isDark,
                isRegenerating = regeneratingSection == "flow",
                onRegenerate = { onRegenerate("flow") }
            )
            Spacer(Modifier.height(10.dp))
            RegenerableSection(
                heading = "Classroom Activities",
                body = plan.classroomActivities.joinToString("  •  "),
                isDark = isDark,
                isRegenerating = regeneratingSection == "activities",
                onRegenerate = { onRegenerate("activities") }
            )
            Spacer(Modifier.height(10.dp))
            RegenerableSection(
                heading = "Assessment Ideas",
                body = plan.assignmentIdeas.joinToString("  •  "),
                isDark = isDark,
                isRegenerating = regeneratingSection == "assignments",
                onRegenerate = { onRegenerate("assignments") }
            )
        }
        Spacer(Modifier.height(14.dp))
        AiPrimaryButton(text = "Copy all to board", icon = Icons.Default.Computer, modifier = Modifier.fillMaxWidth(), onClick = onPlace)
    }
}

@Composable
private fun RegenerableSection(
    heading: String,
    body: String,
    isDark: Boolean,
    isRegenerating: Boolean,
    onRegenerate: () -> Unit
) {
    AiSectionCard(
        heading = heading,
        body = body.ifBlank { "—" },
        isDark = isDark,
        trailing = {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isDark) Color(0xFF1E293B) else Color.White)
                    .clickable(enabled = !isRegenerating, onClick = onRegenerate)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Regenerate", tint = aiSubColor(isDark), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (isRegenerating) "…" else "Regenerate",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = aiTitleColor(isDark)
                )
            }
        }
    )
}

@Composable
private fun LessonPlanPlacedState(plan: AiLessonPlan, isDark: Boolean, onDone: () -> Unit) {
    val placedItems = remember(plan) {
        listOfNotNull(
            "Learning objectives".takeIf { plan.learningObjectives.isNotEmpty() }
        ) + plan.teachingFlow.map { it.stepTitle } + listOfNotNull(
            "Classroom activities".takeIf { plan.classroomActivities.isNotEmpty() },
            "Assessment ideas".takeIf { plan.assignmentIdeas.isNotEmpty() }
        )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFDCFCE7)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("Lesson plan added", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = aiTitleColor(isDark))
        Spacer(Modifier.height(6.dp))
        Text(
            "${placedItems.size} sections placed on the whiteboard. Drag, resize, or edit any part directly.",
            fontSize = 12.sp,
            color = aiSubColor(isDark),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(16.dp))
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
            placedItems.forEach { label ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(18.dp).clip(CircleShape).background(Color(0xFF16A34A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(label, fontSize = 13.sp, color = aiTitleColor(isDark))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(text = "Done", modifier = Modifier.fillMaxWidth(), onClick = onDone)
    }
}
