package com.avitrisphare.whiteboard.presentation.aiteacher

import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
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

    val currentResult = result
    AiSplitWorkspace(
        title = stringResource(R.string.ai_tool_mind_map),
        subtitle = if (placed) stringResource(R.string.ai_added_to_board) else stringResource(R.string.ai_mm_sub),
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (isLoading) null else stringResource(R.string.ai_preview),
        modifier = modifier,
        leftPane = {
            MindMapInputForm(
                topic = topic,
                onTopicChange = { topic = it },
                type = type,
                onTypeChange = { type = it },
                isDark = isDark,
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
                        label = stringResource(R.string.ai_mm_mapping),
                        subtitle = "Branching \"${topic.trim()}\" into key ideas."
                    )
                }
                errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                    AiErrorState(errorMessage.orEmpty(), isDark, onRetry = ::generate)
                }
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
                    onAddAnother = {
                        placed = false
                        result = null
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
                else -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = stringResource(R.string.ai_mm_empty_title),
                        subtitle = stringResource(R.string.ai_mm_empty_sub),
                        isDark = isDark
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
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
            stringResource(R.string.ai_compose),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.ai_topic),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = topic,
            onValueChange = onTopicChange,
            placeholder = { Text(stringResource(R.string.ai_mm_topic_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.ai_type),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiMindMapType.entries.forEach { candidate ->
                val label = when (candidate) {
                    AiMindMapType.CONCEPT_MAP -> stringResource(R.string.ai_mm_concept_map)
                    AiMindMapType.FLOWCHART -> stringResource(R.string.ai_mm_flowchart)
                    AiMindMapType.TIMELINE -> stringResource(R.string.ai_mm_timeline)
                    else -> candidate.displayName
                }
                AiChoiceChip(
                    label = label,
                    selected = candidate == type,
                    isDark = isDark,
                    onClick = { onTypeChange(candidate) }
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        AiPrimaryButton(
            text = stringResource(R.string.ai_mm_generate),
            useSparkleLogo = true,
            enabled = topic.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = onGenerate
        )
    }
}

private val BRANCH_ACCENTS = listOf(
    Color(0xFF2563EB),
    Color(0xFF16A34A),
    Color(0xFFEA580C),
    Color(0xFF7C3AED),
    Color(0xFFDB2777)
)

@Composable
private fun MindMapVisualCard(
    result: AiMindMapResult,
    isDark: Boolean
) {
    val sortedNodes = remember(result) { result.nodes.sortedBy { it.order } }
    val rootTitle = result.title.ifBlank { "Mind Map" }
    val lineColor = if (isDark) Color(0xFF475569) else Color(0xFFD4D8E8)

    AiGradientTopCard(isDark = isDark) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "${result.type.displayName} · ${sortedNodes.size} nodes · $rootTitle",
                fontSize = 11.5.sp,
                color = aiSubColor(isDark)
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 300.dp)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 136.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(aiGradientBrush())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            rootTitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (sortedNodes.isNotEmpty()) {
                        val connectorHeight = (sortedNodes.size * 44).dp
                        Canvas(
                            modifier = Modifier
                                .width(42.dp)
                                .height(connectorHeight)
                        ) {
                            val count = sortedNodes.size
                            val startX = 0f
                            val startY = size.height / 2f
                            val endX = size.width
                            sortedNodes.forEachIndexed { idx, _ ->
                                val endY = size.height * ((idx + 0.5f) / count)
                                val path = Path().apply {
                                    moveTo(startX, startY)
                                    cubicTo(
                                        size.width * 0.45f,
                                        startY,
                                        size.width * 0.55f,
                                        endY,
                                        endX,
                                        endY
                                    )
                                }
                                drawPath(
                                    path = path,
                                    color = lineColor,
                                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sortedNodes.forEachIndexed { idx, node ->
                                val accent = BRANCH_ACCENTS[idx % BRANCH_ACCENTS.size]
                                val label = listOfNotNull(
                                    node.date?.takeIf { it.isNotBlank() },
                                    node.label
                                ).joinToString(" · ")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = if (isDark) 0.20f else 0.10f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = aiTitleColor(isDark),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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
        MindMapVisualCard(result = result, isDark = isDark)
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
private fun MindMapPlacedState(
    result: AiMindMapResult,
    isDark: Boolean,
    isExporting: Boolean,
    onExportPng: () -> Unit,
    onAddAnother: () -> Unit,
    onDone: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AiAddedToBoardBadge(isDark = isDark)
        Spacer(Modifier.height(12.dp))
        MindMapVisualCard(result = result, isDark = isDark)
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = "Add another",
                useSparkleLogo = true,
                modifier = Modifier.weight(1.1f),
                onClick = onAddAnother
            )
            AiSecondaryButton(
                text = if (isExporting) "Exporting…" else "Export PNG",
                isDark = isDark,
                icon = Icons.Default.Download,
                enabled = !isExporting,
                modifier = Modifier.weight(1f),
                onClick = onExportPng
            )
            AiSecondaryButton(
                text = "Done",
                isDark = isDark,
                modifier = Modifier.weight(0.75f),
                onClick = onDone
            )
        }
    }
}
