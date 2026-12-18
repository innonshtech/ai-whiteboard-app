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
import com.avitrisphare.whiteboard.data.remote.AiDiagramKind
import com.avitrisphare.whiteboard.data.remote.AiDiagramResult
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors
import kotlinx.coroutines.launch

private val AiDiagramKind.displayName: String
    get() = when (this) {
        AiDiagramKind.LABELED_DIAGRAM -> "Labeled diagram"
        AiDiagramKind.FLOWCHART -> "Flowchart"
    }

@Composable
fun DiagramPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    worldPoint: () -> Offset,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topic by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<AiDiagramResult?>(null) }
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
            when (val response = viewModel.generateAiDiagram(trimmed)) {
                is ApiCall.Ok -> result = response.value
                is ApiCall.Err -> errorMessage = response.message
            }
            isLoading = false
        }
    }

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = "Diagram",
                subtitle = if (placed) "Added to board" else "Type a topic to generate",
                isDark = isDark,
                onBack = onBack,
                onClose = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            val currentResult = result
            when {
                isLoading -> AiLoadingState(isDark, "Drawing the diagram…")
                errorMessage != null -> AiErrorState(errorMessage.orEmpty(), isDark, onRetry = ::generate)
                placed && currentResult != null -> DiagramPlacedState(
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
                currentResult != null -> DiagramPreview(
                    result = currentResult,
                    isDark = isDark,
                    onRegenerate = ::generate,
                    onPlace = {
                        placedStrokeIds = viewModel.createAiDiagram(currentResult, worldPoint())
                        placed = true
                    }
                )
                else -> DiagramInputForm(
                    topic = topic,
                    onTopicChange = { topic = it },
                    isDark = isDark,
                    onGenerate = ::generate
                )
            }
        }
    }
}

@Composable
private fun DiagramInputForm(
    topic: String,
    onTopicChange: (String) -> Unit,
    isDark: Boolean,
    onGenerate: () -> Unit
) {
    Column {
        Text(
            "Topic or concept",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = topic,
            onValueChange = onTopicChange,
            placeholder = { Text("e.g. Digestive System, Water Cycle…") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Known science/geography topics get a labeled diagram; anything else becomes a flowchart.",
            fontSize = 11.sp,
            color = aiSubColor(isDark)
        )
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
private fun DiagramPreview(
    result: AiDiagramResult,
    isDark: Boolean,
    onRegenerate: () -> Unit,
    onPlace: () -> Unit
) {
    Column {
        AiSectionCard(
            heading = result.title.ifBlank { "Untitled" },
            body = when (result.kind) {
                AiDiagramKind.LABELED_DIAGRAM -> "${result.kind.displayName} · ${result.parts.size} parts"
                AiDiagramKind.FLOWCHART -> "${result.kind.displayName} · ${result.nodes.size} steps"
            },
            isDark = isDark
        )
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
            val items: List<String> = when (result.kind) {
                AiDiagramKind.LABELED_DIAGRAM -> result.parts.map { it.label }
                AiDiagramKind.FLOWCHART -> result.nodes.sortedBy { it.order }.map { it.label }
            }
            items.forEach { label ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFF7881F)))
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontSize = 13.sp, color = aiTitleColor(isDark))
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
private fun DiagramPlacedState(
    result: AiDiagramResult,
    isDark: Boolean,
    isExporting: Boolean,
    onExportPng: () -> Unit,
    onDone: () -> Unit
) {
    val count = when (result.kind) {
        AiDiagramKind.LABELED_DIAGRAM -> result.parts.size
        AiDiagramKind.FLOWCHART -> result.nodes.size
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFDCFCE7)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("${result.kind.displayName} added", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = aiTitleColor(isDark))
        Spacer(Modifier.height(6.dp))
        Text(
            "$count parts placed on the whiteboard. Drag, recolor, or edit any label directly.",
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
