package com.avitrisphare.whiteboard.presentation.aiteacher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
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
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var explanation by remember { mutableStateOf<AiExplanation?>(null) }
    var requestNonce by remember { mutableStateOf(0) }

    LaunchedEffect(requestNonce) {
        if (requestNonce == 0) return@LaunchedEffect
        isLoading = true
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

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = "Explain",
                subtitle = if (phase == ExplainPhase.RESULT) "Tailored to level · copy to board" else "Explain a concept",
                isDark = isDark,
                onBack = onBack,
                onClose = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            when {
                isLoading -> AiLoadingState(isDark, "Preparing the explanation…")
                errorMessage != null -> AiErrorState(errorMessage.orEmpty(), isDark) { requestNonce++ }
                phase == ExplainPhase.INPUT -> ExplainInputForm(
                    topicName = topic.topicName,
                    level = level,
                    onLevelChange = { level = it },
                    isDark = isDark,
                    onExplain = { requestNonce++ }
                )
                else -> explanation?.let { result ->
                    ExplainResult(
                        topic = topic,
                        explanation = result,
                        level = level,
                        onLevelChange = { newLevel ->
                            level = newLevel
                            requestNonce++
                        },
                        isDark = isDark,
                        onRegenerate = { requestNonce++ },
                        onPlace = {
                            viewModel.placeExplanationOnBoard(result, topic.topicName, worldPoint())
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExplainInputForm(
    topicName: String,
    level: String,
    onLevelChange: (String) -> Unit,
    isDark: Boolean,
    onExplain: () -> Unit
) {
    Column {
        Text("CONCEPT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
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
        Text("LEVEL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        LevelChips(level, isDark, onLevelChange)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(aiCardBg(isDark))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = androidx.compose.ui.graphics.Color(0xFF16A34A), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Examples & analogy included automatically", fontSize = 12.sp, color = aiSubColor(isDark))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "AI explains at the chosen level with examples you can copy to the board.",
            fontSize = 11.sp,
            color = aiSubColor(isDark),
            lineHeight = 15.sp
        )
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(text = "Explain", icon = Icons.Default.AutoAwesome, modifier = Modifier.fillMaxWidth(), onClick = onExplain)
    }
}

@Composable
private fun LevelChips(level: String, isDark: Boolean, onLevelChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AiChoiceChip("Beginner", level == "BEGINNER", isDark) { onLevelChange("BEGINNER") }
        AiChoiceChip("Standard", level == "STANDARD", isDark) { onLevelChange("STANDARD") }
        AiChoiceChip("Advanced", level == "EXPERT", isDark) { onLevelChange("EXPERT") }
    }
}

@Composable
private fun ExplainResult(
    topic: AiTopicSelection,
    explanation: AiExplanation,
    level: String,
    onLevelChange: (String) -> Unit,
    isDark: Boolean,
    onRegenerate: () -> Unit,
    onPlace: () -> Unit
) {
    val context = LocalContext.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(aiCardBg(isDark))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                explanation.title.ifBlank { topic.topicName },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = aiTitleColor(isDark)
            )
        }
        Spacer(Modifier.height(10.dp))
        LevelChips(level, isDark, onLevelChange)
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
            explanation.sections.forEach { section ->
                AiSectionCard(
                    heading = section.heading,
                    body = section.body,
                    isDark = isDark,
                    trailing = { CopyIconButton { copyToClipboard(context, section.body) } }
                )
                Spacer(Modifier.height(10.dp))
            }
            if (explanation.examples.isNotEmpty()) {
                val examplesText = explanation.examples.joinToString("\n")
                AiSectionCard(
                    heading = "Examples",
                    body = examplesText,
                    isDark = isDark,
                    trailing = { CopyIconButton { copyToClipboard(context, examplesText) } }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiSecondaryButton(text = "Regenerate", isDark = isDark, icon = Icons.Default.Refresh, modifier = Modifier.weight(1f), onClick = onRegenerate)
            AiPrimaryButton(text = "Copy all to board", icon = Icons.Default.AutoAwesome, modifier = Modifier.weight(1f), onClick = onPlace)
        }
    }
}

@Composable
private fun CopyIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(24.dp)) {
        Icon(
            Icons.Default.ContentCopy,
            contentDescription = "Copy",
            tint = com.avitrisphare.whiteboard.core.theme.BrandOrange,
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
