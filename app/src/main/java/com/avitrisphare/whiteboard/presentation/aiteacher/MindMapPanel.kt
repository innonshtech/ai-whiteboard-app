package com.avitrisphare.whiteboard.presentation.aiteacher

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Download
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.AiMindMapResult
import com.avitrisphare.whiteboard.data.remote.AiMindMapType
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors
import kotlinx.coroutines.launch

private val AiMindMapType.displayName: String
    get() = when (this) {
        AiMindMapType.MIND_MAP -> "Mind Map"
        AiMindMapType.CONCEPT_MAP -> "Concept Map"
        AiMindMapType.FLOWCHART -> "Flowchart"
        AiMindMapType.TIMELINE -> "Timeline"
    }

@Composable
fun MindMapPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    worldPoint: () -> Offset,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topic by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AiMindMapType.MIND_MAP) }
    var result by remember { mutableStateOf<AiMindMapResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var placed by remember { mutableStateOf(false) }
    var placedStrokeIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var isExporting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun generate() {
        val trimmed = topic.trim()
        if (trimmed.isEmpty() || isLoading) return
        scope.launch {
            isLoading = true
            errorMessage = null
            when (val response = viewModel.generateAiMindMap(trimmed, type)) {
                is ApiCall.Ok -> result = response.value
                is ApiCall.Err -> errorMessage = response.message
            }
            isLoading = false
        }
    }

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = "Mind Map",
                subtitle = if (placed) "Added to board" else "Type a topic to generate",
                isDark = isDark,
                onBack = onBack,
                onClose = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            val currentResult = result
            when {
                isLoading -> AiLoadingState(isDark, "Building the ${type.displayName.lowercase()}…")
                errorMessage != null -> AiErrorState(errorMessage.orEmpty(), isDark, onRetry = ::generate)
                placed && currentResult != null -> MindMapPlacedState(
                    result = currentResult,
                    isDark = isDark,
                    isExporting = isExporting,
                    onExportPng = {
                        scope.launch {
                            isExporting = true
                            try {
                                val exported = viewModel.exportAiCanvasPng(placedStrokeIds, currentResult.title)
                                Toast.makeText(context, "Saved ${exported.file.name}", Toast.LENGTH_SHORT).show()
                            } catch (_: Exception) {
                                Toast.makeText(context, "Couldn't export PNG", Toast.LENGTH_SHORT).show()
                            }
                            isExporting = false
                        }
                    },
                    onDone = onDismiss
                )
                currentResult != null -> MindMapPreview(
                    result = currentResult,
                    isDark = isDark,
                    onRegenerate = ::generate,
                    onPlace = {
                        placedStrokeIds = viewModel.createAiMindMap(currentResult, worldPoint())
                        placed = true
                    }
                )
                else -> MindMapInputForm(
                    topic = topic,
                    onTopicChange = { topic = it },
                    type = type,
                    onTypeChange = { type = it },
                    isDark = isDark,
                    onGenerate = ::generate
                )
            }
        }
    }
}

@Composable
private fun MindMapInputForm(
    topic: String,
    onTopicChange: (String) -> Unit,
    type: AiMindMapType,
    onTypeChange: (AiMindMapType) -> Unit,
    isDark: Boolean,
    onGenerate: () -> Unit
) {
    Column {
        Text(
            "Topic",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = topic,
            onValueChange = onTopicChange,
            placeholder = { Text("e.g. Photosynthesis, The Water Cycle…") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Type",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiMindMapType.entries.forEach { candidate ->
                AiChoiceChip(
                    label = candidate.displayName,
                    selected = candidate == type,
                    isDark = isDark,
                    onClick = { onTypeChange(candidate) }
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        AiPrimaryButton(
            text = "Generate",
            icon = Icons.Default.AutoAwesome,
            enabled = topic.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = onGenerate
        )
    }
}

@Composable
private fun MindMapPreview(
    result: AiMindMapResult,
    isDark: Boolean,
    onRegenerate: () -> Unit,
    onPlace: () -> Unit
) {
    Column {
        AiSectionCard(
            heading = result.title.ifBlank { "Untitled" },
            body = "${result.type.displayName} · ${result.nodes.size} nodes",
            isDark = isDark
        )
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
            result.nodes.sortedBy { it.order }.forEach { node ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFF7881F)))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        listOfNotNull(node.date?.takeIf { it.isNotBlank() }, node.label).joinToString(" · "),
                        fontSize = 13.sp,
                        color = aiTitleColor(isDark)
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiSecondaryButton(
                text = "Regenerate",
                isDark = isDark,
                modifier = Modifier.weight(1f),
                onClick = onRegenerate
            )
            AiPrimaryButton(
                text = "Add to board",
                icon = Icons.Default.Computer,
                modifier = Modifier.weight(1f),
                onClick = onPlace
            )
        }
    }
}

@Composable
private fun MindMapPlacedState(
    result: AiMindMapResult,
    isDark: Boolean,
    isExporting: Boolean,
    onExportPng: () -> Unit,
    onDone: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFDCFCE7)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("${result.type.displayName} added", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = aiTitleColor(isDark))
        Spacer(Modifier.height(6.dp))
        Text(
            "${result.nodes.size} nodes placed on the whiteboard. Drag, recolor, rename, or add/remove branches directly.",
            fontSize = 12.sp,
            color = aiSubColor(isDark),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiSecondaryButton(
                text = if (isExporting) "Exporting…" else "Export as PNG",
                isDark = isDark,
                icon = Icons.Default.Download,
                enabled = !isExporting,
                modifier = Modifier.weight(1f),
                onClick = onExportPng
            )
            AiPrimaryButton(text = "Done", modifier = Modifier.weight(1f), onClick = onDone)
        }
    }
}
