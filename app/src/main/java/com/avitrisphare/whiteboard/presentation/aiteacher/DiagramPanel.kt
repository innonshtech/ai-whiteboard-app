package com.avitrisphare.whiteboard.presentation.aiteacher

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.AiDiagramResult
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.presentation.canvas.BitmapCache
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var isPlacing by remember { mutableStateOf(false) }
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

    val currentResult = result
    AiSplitWorkspace(
        title = stringResource(R.string.ai_tool_diagram),
        subtitle = if (placed) stringResource(R.string.ai_added_to_board) else stringResource(R.string.ai_diagram_sub),
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (isLoading) null else stringResource(R.string.ai_preview),
        modifier = modifier,
        leftPane = {
            DiagramInputForm(
                topic = topic,
                onTopicChange = { topic = it },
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
                        label = stringResource(R.string.ai_diagram_drawing),
                        subtitle = "Creating a diagram for \"${topic.trim()}\"."
                    )
                }
                errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                    AiErrorState(errorMessage.orEmpty(), isDark, onRetry = ::generate)
                }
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
                    onAddAnother = {
                        placed = false
                        result = null
                    },
                    onDone = onDismiss
                )
                currentResult != null -> DiagramPreview(
                    result = currentResult,
                    isDark = isDark,
                    isPlacing = isPlacing,
                    onRegenerate = ::generate,
                    onPlace = {
                        scope.launch {
                            isPlacing = true
                            placedStrokeIds = viewModel.createAiDiagram(currentResult, worldPoint())
                            isPlacing = false
                            placed = true
                        }
                    }
                )
                else -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = stringResource(R.string.ai_diagram_empty_title),
                        subtitle = stringResource(R.string.ai_diagram_empty_sub),
                        isDark = isDark
                    )
                }
            }
        }
    )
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
            placeholder = { Text(stringResource(R.string.ai_diagram_topic_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.ai_diagram_desc),
            fontSize = 11.sp,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(18.dp))
        AiPrimaryButton(
            text = stringResource(R.string.ai_diagram_generate),
            useSparkleLogo = true,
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
    isPlacing: Boolean,
    onRegenerate: () -> Unit,
    onPlace: () -> Unit
) {
    Column {
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Diagram · ${result.title.ifBlank { "Untitled" }}",
                    fontSize = 11.5.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(12.dp))
                DiagramImage(imageUrl = result.imageUrl, contentDescription = result.title)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = if (isPlacing) stringResource(R.string.ai_adding) else stringResource(R.string.ai_insert_on_board),
                useSparkleLogo = true,
                enabled = !isPlacing,
                modifier = Modifier.weight(1.25f),
                onClick = onPlace
            )
            AiSecondaryButton(
                text = stringResource(R.string.ai_regenerate),
                isDark = isDark,
                icon = Icons.Default.Refresh,
                enabled = !isPlacing,
                modifier = Modifier.weight(0.95f),
                onClick = onRegenerate
            )
        }
    }
}

/** Downloads and decodes [imageUrl] via the same [BitmapCache] pipeline used for every other
 * image on the whiteboard, so the preview and the eventual placed stroke share one fetch path. */
@Composable
private fun DiagramImage(imageUrl: String, contentDescription: String) {
    val context = LocalContext.current
    val bitmapState = produceState<Bitmap?>(initialValue = null, imageUrl) {
        value = withContext(Dispatchers.IO) {
            BitmapCache.decodeSampledBitmap(context, imageUrl, 1024)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x0F000000)),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = bitmapState.value
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)
            )
        } else {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun DiagramPlacedState(
    result: AiDiagramResult,
    isDark: Boolean,
    isExporting: Boolean,
    onExportPng: () -> Unit,
    onAddAnother: () -> Unit,
    onDone: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        AiAddedToBoardBadge(isDark = isDark)
        Spacer(Modifier.height(12.dp))
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    result.title.ifBlank { "Diagram" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = aiTitleColor(isDark)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Placed on the whiteboard. Drag, resize, or delete it like any other image.",
                    fontSize = 12.5.sp,
                    color = aiSubColor(isDark),
                    lineHeight = 18.sp
                )
            }
        }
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
