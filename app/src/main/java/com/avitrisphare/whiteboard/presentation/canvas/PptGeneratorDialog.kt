package com.avitrisphare.whiteboard.presentation.canvas

import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.PptGenerationResult
import com.avitrisphare.whiteboard.data.remote.PptSlideKind
import com.avitrisphare.whiteboard.data.remote.PptStyle
import com.avitrisphare.whiteboard.presentation.aiteacher.AiChoiceChip
import com.avitrisphare.whiteboard.presentation.aiteacher.AiDashedPreviewBox
import com.avitrisphare.whiteboard.presentation.aiteacher.AiEmptyPreviewState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiErrorState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientStart
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientSwitch
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientTopCard
import com.avitrisphare.whiteboard.presentation.aiteacher.AiLoadingState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiPanelMaxHeight
import com.avitrisphare.whiteboard.presentation.aiteacher.AiPrimaryButton
import com.avitrisphare.whiteboard.presentation.aiteacher.AiSecondaryButton
import com.avitrisphare.whiteboard.presentation.aiteacher.AiSplitWorkspace
import com.avitrisphare.whiteboard.presentation.aiteacher.aiSubColor
import com.avitrisphare.whiteboard.presentation.aiteacher.aiTitleColor
import kotlinx.coroutines.launch

private enum class PptGeneratorMode { FORM, LOADING, RESULT }

private val PptStyle.displayName: String
    get() = when (this) {
        PptStyle.PROFESSIONAL -> "Professional"
        PptStyle.COLOURFUL -> "Colourful"
        PptStyle.MINIMAL -> "Minimal"
    }

/**
 * AI PPT Generator: a topic in, a complete title/content/summary slide deck out — built
 * server-side into a real .pptx, an equivalent .pdf, and one PNG preview per slide. Structured
 * like FormulaSolverDialog: a standalone Dialog opened from the Utilities tab, not a callback
 * into CanvasScreen, since every action here (download, open on whiteboard) is self-contained.
 */
@Composable
fun PptGeneratorDialog(
    viewModel: CanvasViewModel,
    onDismiss: () -> Unit,
    isDark: Boolean = false
) {
    var mode by remember { mutableStateOf(PptGeneratorMode.FORM) }
    var topic by remember { mutableStateOf("") }
    var className by remember { mutableStateOf(viewModel.currentClassroomLabel()) }
    var slideCount by remember { mutableStateOf(10) }
    var includeImages by remember { mutableStateOf(false) }
    var style by remember { mutableStateOf(PptStyle.PROFESSIONAL) }
    var result by remember { mutableStateOf<PptGenerationResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var downloadingPptx by remember { mutableStateOf(false) }
    var downloadingPdf by remember { mutableStateOf(false) }
    var openingOnWhiteboard by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun canGenerate(): Boolean =
        topic.isNotBlank() && className.isNotBlank() && slideCount in 5..20 && mode != PptGeneratorMode.LOADING

    fun generate() {
        if (!canGenerate()) return
        mode = PptGeneratorMode.LOADING
        errorMessage = null
        scope.launch {
            when (
                val response =
                    viewModel.generatePpt(topic.trim(), className.trim(), slideCount, includeImages, style)
            ) {
                is ApiCall.Ok -> {
                    result = response.value
                    mode = PptGeneratorMode.RESULT
                }
                is ApiCall.Err -> {
                    errorMessage = response.message
                    mode = PptGeneratorMode.RESULT
                }
            }
        }
    }

    fun safeFileBaseName(): String =
        (result?.topic ?: topic).take(40).trim().ifBlank { "presentation" }
            .replace(Regex("[^A-Za-z0-9._-]+"), "-")

    fun download(url: String, extension: String, mimeType: String, setBusy: (Boolean) -> Unit) {
        scope.launch {
            setBusy(true)
            val filename = "${safeFileBaseName()}.$extension"
            when (val response = viewModel.downloadPptFile(url, filename, mimeType)) {
                is ApiCall.Ok -> Toast.makeText(context, "Saved $filename to Downloads", Toast.LENGTH_SHORT).show()
                is ApiCall.Err -> Toast.makeText(context, response.message, Toast.LENGTH_SHORT).show()
            }
            setBusy(false)
        }
    }

    fun openOnWhiteboard() {
        val deck = result ?: return
        scope.launch {
            openingOnWhiteboard = true
            val placed = viewModel.openPptOnWhiteboard(deck.slideImageUrls)
            openingOnWhiteboard = false
            if (placed > 0) {
                Toast.makeText(context, "Opened $placed slides on the whiteboard", Toast.LENGTH_SHORT).show()
                onDismiss()
            } else {
                Toast.makeText(context, "Couldn't load the slides onto the whiteboard", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            AiSplitWorkspace(
                title = stringResource(R.string.ai_tool_ppt_generator),
                subtitle = if (mode == PptGeneratorMode.RESULT) stringResource(R.string.ai_ws_review_export) else stringResource(R.string.ai_ppt_sub),
                isDark = isDark,
                onBack = null,
                onClose = onDismiss,
                previewTitle = if (mode == PptGeneratorMode.LOADING) null else stringResource(R.string.ai_preview),
                leftPane = {
                    PptGeneratorForm(
                        topic = topic,
                        onTopicChange = { topic = it },
                        className = className,
                        onClassNameChange = { className = it },
                        slideCount = slideCount,
                        onSlideCountChange = { slideCount = it.coerceIn(5, 20) },
                        includeImages = includeImages,
                        onIncludeImagesChange = { includeImages = it },
                        style = style,
                        onStyleChange = { style = it },
                        isDark = isDark,
                        canGenerate = canGenerate(),
                        onGenerate = ::generate
                    )
                },
                rightPane = {
                    when (mode) {
                        PptGeneratorMode.FORM -> AiDashedPreviewBox(isDark = isDark) {
                            AiEmptyPreviewState(
                                title = stringResource(R.string.ai_ppt_empty_title),
                                subtitle = stringResource(R.string.ai_ws_empty_sub),
                                isDark = isDark
                            )
                        }
                        PptGeneratorMode.LOADING -> Box(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AiLoadingState(
                                isDark = isDark,
                                label = stringResource(R.string.ai_ppt_building),
                                subtitle = "Drafting $slideCount slides on \"${topic.trim()}\" and rendering the files."
                            )
                        }
                        PptGeneratorMode.RESULT -> {
                            val deck = result
                            if (errorMessage != null || deck == null) {
                                AiDashedPreviewBox(isDark = isDark) {
                                    AiErrorState(
                                        errorMessage ?: "No response from the server.",
                                        isDark,
                                        onRetry = ::generate
                                    )
                                }
                            } else {
                                PptGeneratorResultPane(
                                    result = deck,
                                    isDark = isDark,
                                    downloadingPptx = downloadingPptx,
                                    downloadingPdf = downloadingPdf,
                                    openingOnWhiteboard = openingOnWhiteboard,
                                    onDownloadPptx = {
                                        download(
                                            deck.pptxUrl,
                                            "pptx",
                                            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                        ) { downloadingPptx = it }
                                    },
                                    onDownloadPdf = {
                                        download(deck.pdfUrl, "pdf", "application/pdf") { downloadingPdf = it }
                                    },
                                    onOpenOnWhiteboard = ::openOnWhiteboard,
                                    onNewDeck = {
                                        result = null
                                        errorMessage = null
                                        mode = PptGeneratorMode.FORM
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun PptGeneratorForm(
    topic: String,
    onTopicChange: (String) -> Unit,
    className: String,
    onClassNameChange: (String) -> Unit,
    slideCount: Int,
    onSlideCountChange: (Int) -> Unit,
    includeImages: Boolean,
    onIncludeImagesChange: (Boolean) -> Unit,
    style: PptStyle,
    onStyleChange: (PptStyle) -> Unit,
    isDark: Boolean,
    canGenerate: Boolean,
    onGenerate: () -> Unit
) {
    Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
        Text(
            stringResource(R.string.ai_compose),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = aiSubColor(isDark)
        )
        Spacer(Modifier.height(10.dp))
        PptFieldLabel(stringResource(R.string.ai_topic), isDark)
        OutlinedTextField(
            value = topic,
            onValueChange = onTopicChange,
            placeholder = { Text("e.g. The Water Cycle") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        PptFieldLabel(stringResource(R.string.ai_class), isDark)
        OutlinedTextField(
            value = className,
            onValueChange = onClassNameChange,
            placeholder = { Text(stringResource(R.string.ai_class_fmt, 6)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            colors = boardFieldColors(isDark),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        PptFieldLabel(stringResource(R.string.ai_ppt_slides_range), isDark)
        Spacer(Modifier.height(6.dp))
        PptNumberStepper(
            value = slideCount.toString(),
            isDark = isDark,
            onDecrease = { onSlideCountChange(slideCount - 1) },
            onIncrease = { onSlideCountChange(slideCount + 1) }
        )
        Spacer(Modifier.height(14.dp))
        PptFieldLabel(stringResource(R.string.ai_ppt_style), isDark)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PptStyle.entries) { candidate ->
                val styleLabel = when (candidate) {
                    PptStyle.PROFESSIONAL -> stringResource(R.string.ai_ppt_professional)
                    PptStyle.COLOURFUL -> stringResource(R.string.ai_ppt_colourful)
                    PptStyle.MINIMAL -> stringResource(R.string.ai_ppt_minimal)
                }
                AiChoiceChip(
                    label = styleLabel,
                    selected = candidate == style,
                    isDark = isDark,
                    onClick = { onStyleChange(candidate) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onIncludeImagesChange(!includeImages) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                stringResource(R.string.ai_ppt_include_images),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = aiTitleColor(isDark)
            )
            AiGradientSwitch(checked = includeImages, isDark = isDark)
        }
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(
            text = stringResource(R.string.ai_ppt_generate),
            useSparkleLogo = true,
            enabled = canGenerate,
            modifier = Modifier.fillMaxWidth(),
            onClick = onGenerate
        )
    }
}

@Composable
private fun PptFieldLabel(text: String, isDark: Boolean) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun PptNumberStepper(value: String, isDark: Boolean, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F3F7))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        PptStepperButton(Icons.Default.Remove, isDark, onDecrease)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = aiTitleColor(isDark))
        PptStepperButton(Icons.Default.Add, isDark, onIncrease)
    }
}

@Composable
private fun PptStepperButton(icon: ImageVector, isDark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (isDark) Color(0xFF1E293B) else Color.White)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = aiTitleColor(isDark), modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun PptGeneratorResultPane(
    result: PptGenerationResult,
    isDark: Boolean,
    downloadingPptx: Boolean,
    downloadingPdf: Boolean,
    openingOnWhiteboard: Boolean,
    onDownloadPptx: () -> Unit,
    onDownloadPdf: () -> Unit,
    onOpenOnWhiteboard: () -> Unit,
    onNewDeck: () -> Unit
) {
    Column {
        AiGradientTopCard(isDark = isDark) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(result.topic, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = aiTitleColor(isDark))
                Spacer(Modifier.height(2.dp))
                Text(
                    "${result.className} · ${result.slideCount} slides",
                    fontSize = 12.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    result.slides.forEach { slide ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isDark) Color(0xFF2D1E16) else Color(0xFFFFF7ED)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${slide.index + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AiGradientStart
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    slide.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = aiTitleColor(isDark)
                                )
                                if (slide.kind == PptSlideKind.CONTENT || slide.kind == PptSlideKind.SUMMARY) {
                                    Text(
                                        "${slide.bullets.size} bullets" + if (slide.hasImage) " · image" else "",
                                        fontSize = 11.sp,
                                        color = aiSubColor(isDark)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiPrimaryButton(
                text = if (downloadingPptx) "Saving…" else "Download .pptx",
                useSparkleLogo = true,
                enabled = !downloadingPptx,
                modifier = Modifier.weight(1f),
                onClick = onDownloadPptx
            )
            AiSecondaryButton(
                text = if (downloadingPdf) "Saving…" else "PDF",
                isDark = isDark,
                icon = Icons.Default.Description,
                enabled = !downloadingPdf,
                modifier = Modifier.weight(0.7f),
                onClick = onDownloadPdf
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AiSecondaryButton(
                text = if (openingOnWhiteboard) "Opening…" else "Open on Whiteboard",
                isDark = isDark,
                icon = Icons.Default.OpenInNew,
                enabled = !openingOnWhiteboard,
                modifier = Modifier.weight(1.3f),
                onClick = onOpenOnWhiteboard
            )
            AiSecondaryButton(
                text = "New",
                isDark = isDark,
                modifier = Modifier.weight(0.6f),
                onClick = onNewDeck
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Downloads save to Downloads/AvitriSphare. Download also includes a Google Slides-" +
                "compatible .pptx and an equivalent PDF export.",
            fontSize = 10.5.sp,
            color = aiSubColor(isDark),
            lineHeight = 14.sp
        )
    }
}
