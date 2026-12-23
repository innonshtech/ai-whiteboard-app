package com.avitrisphare.whiteboard.presentation.aiteacher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.AiExplanation
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors

private enum class ExplainPhase { INPUT, RESULT }

@Composable
fun ExplainPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    topic: AiTopicSelection,
    worldPoint: () -> Offset,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf(ExplainPhase.INPUT) }
    var level by remember { mutableStateOf("STANDARD") }
    var includeAnalogy by remember { mutableStateOf(true) }
    var placed by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var explanation by remember { mutableStateOf<AiExplanation?>(null) }
    var requestNonce by remember { mutableStateOf(0) }

    LaunchedEffect(requestNonce) {
        if (requestNonce == 0) return@LaunchedEffect
        isLoading = true
        placed = false
        errorMessage = null
        when (val result = viewModel.generateExplanation(topic.topicId, level)) {
            is ApiCall.Ok -> {
                explanation = result.value
                phase = ExplainPhase.RESULT
            }
            is ApiCall.Err -> errorMessage = result.message
        }
        isLoading = false
    }

    AiSplitWorkspace(
        title = stringResource(R.string.ai_tool_explain),
        subtitle = if (placed) stringResource(R.string.ai_added_to_board) else topic.topicName,
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (isLoading) null else stringResource(R.string.ai_preview),
        modifier = modifier,
        leftPane = {
            ExplainInputForm(
                topicName = topic.topicName,
                level = level,
                onLevelChange = { level = it },
                includeAnalogy = includeAnalogy,
                onIncludeAnalogyChange = { includeAnalogy = it },
                isDark = isDark,
                isGenerating = isLoading,
                onExplain = { requestNonce++ }
            )
        },
        rightPane = {
            val currentExplanation = explanation
            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AiLoadingState(
                        isDark = isDark,
                        label = stringResource(R.string.ai_explain_writing),
                        subtitle = "Explaining \"${topic.topicName}\" in ${explainLevelLabel(level).lowercase()}, classroom-friendly terms."
                    )
                }
                errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                    AiErrorState(errorMessage.orEmpty(), isDark) { requestNonce++ }
                }
                placed && currentExplanation != null -> ExplainPlacedState(
                    topic = topic,
                    explanation = currentExplanation,
                    level = level,
                    includeAnalogy = includeAnalogy,
                    isDark = isDark,
                    onAddAnother = {
                        placed = false
                        explanation = null
                        phase = ExplainPhase.INPUT
                    },
                    onDone = onDismiss
                )
                phase == ExplainPhase.RESULT && currentExplanation != null -> ExplainResult(
                    topic = topic,
                    explanation = currentExplanation,
                    level = level,
                    includeAnalogy = includeAnalogy,
                    isDark = isDark,
                    onRegenerate = { requestNonce++ },
                    onPlace = {
                        viewModel.placeExplanationOnBoard(currentExplanation, topic.topicName, worldPoint())
                        placed = true
                    }
                )
                else -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = stringResource(R.string.ai_explain_empty_title),
                        subtitle = stringResource(R.string.ai_explain_empty_sub),
                        isDark = isDark
                    )
                }
            }
        }
    )
}

private fun explainLevelLabel(level: String): String = when (level) {
    "BEGINNER" -> "Simple"
    "EXPERT" -> "In-depth"
    else -> "Standard"
}

@Composable
private fun ExplainInputForm(
    topicName: String,
    level: String,
    onLevelChange: (String) -> Unit,
    includeAnalogy: Boolean,
    onIncludeAnalogyChange: (Boolean) -> Unit,
    isDark: Boolean,
    isGenerating: Boolean = false,
    onExplain: () -> Unit
) {
    Column {
        Text(stringResource(R.string.ai_compose), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = aiSubColor(isDark))
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.ai_explain_concept), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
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
        Text(stringResource(R.string.ai_explain_level), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        LevelChips(level, isDark, onLevelChange)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onIncludeAnalogyChange(!includeAnalogy) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.ai_explain_analogy), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
            AiGradientSwitch(checked = includeAnalogy, isDark = isDark)
        }
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(
            text = stringResource(R.string.ai_tool_explain),
            useSparkleLogo = true,
            enabled = !isGenerating,
            modifier = Modifier.fillMaxWidth(),
            onClick = onExplain
        )
    }
}

@Composable
private fun LevelChips(level: String, isDark: Boolean, onLevelChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AiChoiceChip(stringResource(R.string.ai_explain_simple), level == "BEGINNER", isDark) { onLevelChange("BEGINNER") }
        AiChoiceChip(stringResource(R.string.ai_explain_standard), level == "STANDARD", isDark) { onLevelChange("STANDARD") }
        AiChoiceChip(stringResource(R.string.ai_explain_indepth), level == "EXPERT", isDark) { onLevelChange("EXPERT") }
    }
}

@Composable
private fun ExplainCardBody(
    topic: AiTopicSelection,
    explanation: AiExplanation,
    level: String,
    includeAnalogy: Boolean,
    isDark: Boolean,
    showCopyButtons: Boolean
) {
    val context = LocalContext.current
    val hasAnalogy = includeAnalogy && explanation.examples.isNotEmpty()
    val subtitle = buildString {
        append("${explainLevelLabel(level)} level")
        if (hasAnalogy) append(" · with analogy")
    }
    Column(
        modifier = Modifier
            .heightIn(max = 350.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                explanation.title.ifBlank { topic.topicName },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = aiTitleColor(isDark)
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 12.sp, color = aiSubColor(isDark))
        }
        explanation.sections.forEach { section ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        section.heading,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AiGradientStart,
                        modifier = Modifier.weight(1f)
                    )
                    if (showCopyButtons) {
                        CopyIconButton { copyToClipboard(context, section.body) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    section.body,
                    fontSize = 13.sp,
                    color = aiTitleColor(isDark),
                    lineHeight = 19.sp
                )
            }
        }
        if (hasAnalogy) {
            val examplesText = explanation.examples.joinToString("\n")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF2D1E16) else Color(0xFFFFF7ED))
                    .border(1.dp, AiGradientStart.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    AiSparkleIcon(tint = AiGradientStart, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Think of it like...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AiGradientStart,
                        modifier = Modifier.weight(1f)
                    )
                    if (showCopyButtons) {
                        CopyIconButton { copyToClipboard(context, examplesText) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    examplesText,
                    fontSize = 12.5.sp,
                    color = aiTitleColor(isDark),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun ExplainResult(
    topic: AiTopicSelection,
    explanation: AiExplanation,
    level: String,
    includeAnalogy: Boolean,
    isDark: Boolean,
    onRegenerate: () -> Unit,
    onPlace: () -> Unit
) {
    Column {
        AiGradientTopCard(isDark = isDark) {
            ExplainCardBody(
                topic = topic,
                explanation = explanation,
                level = level,
                includeAnalogy = includeAnalogy,
                isDark = isDark,
                showCopyButtons = true
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = "Insert on board",
                useSparkleLogo = true,
                modifier = Modifier.weight(1.25f),
                onClick = onPlace
            )
            AiSecondaryButton(
                text = "Regenerate",
                isDark = isDark,
                icon = Icons.Default.Refresh,
                modifier = Modifier.weight(0.95f),
                onClick = onRegenerate
            )
        }
    }
}

@Composable
private fun ExplainPlacedState(
    topic: AiTopicSelection,
    explanation: AiExplanation,
    level: String,
    includeAnalogy: Boolean,
    isDark: Boolean,
    onAddAnother: () -> Unit,
    onDone: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AiAddedToBoardBadge(isDark = isDark)
        Spacer(Modifier.height(12.dp))
        AiGradientTopCard(isDark = isDark) {
            ExplainCardBody(
                topic = topic,
                explanation = explanation,
                level = level,
                includeAnalogy = includeAnalogy,
                isDark = isDark,
                showCopyButtons = false
            )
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

@Composable
private fun CopyIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(24.dp)) {
        Icon(
            Icons.Default.ContentCopy,
            contentDescription = "Copy",
            tint = AiAccent,
            modifier = Modifier.size(15.dp)
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    if (text.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("AI Teacher", text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
