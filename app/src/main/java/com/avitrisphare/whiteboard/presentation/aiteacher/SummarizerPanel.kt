package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.SummarizerResult
import com.avitrisphare.whiteboard.data.remote.SummarizerStatus
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel
import kotlinx.coroutines.launch

private enum class SummarizerPhase { INPUT, LOADING, PREVIEW, PLACED }

private val SOURCE_OPTIONS = listOf("Whole board", "Current page", "Selected area")
private val OUTPUT_OPTIONS = listOf("Revision notes", "Flash cards", "Formula sheet", "Exam notes")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummarizerPanel(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    worldPoint: () -> Offset,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var source by remember { mutableStateOf(SOURCE_OPTIONS.first()) }
    var sourceExpanded by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf(OUTPUT_OPTIONS.first()) }
    var className by remember { mutableStateOf(viewModel.currentClassroomLabel()) }
    var phase by remember { mutableStateOf(SummarizerPhase.INPUT) }
    var result by remember { mutableStateOf<SummarizerResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun runSummarize() {
        scope.launch {
            phase = SummarizerPhase.LOADING
            errorMessage = null
            result = null
            val useSnip = source.contains("Selected", ignoreCase = true)
            when (val capture = viewModel.captureSummarizerImage(useSnip)) {
                is ApiCall.Err -> {
                    errorMessage = capture.message
                    phase = SummarizerPhase.PREVIEW
                    return@launch
                }
                is ApiCall.Ok -> {
                    val (bytes, mime) = capture.value
                    when (val response = viewModel.summarizeWhiteboard(bytes, mime)) {
                        is ApiCall.Err -> {
                            errorMessage = response.message
                            phase = SummarizerPhase.PREVIEW
                        }
                        is ApiCall.Ok -> {
                            val value = response.value
                            if (value.status == SummarizerStatus.NEEDS_CLARIFICATION) {
                                errorMessage = value.message ?: "Could not read the whiteboard clearly."
                                phase = SummarizerPhase.PREVIEW
                            } else {
                                result = value
                                phase = SummarizerPhase.PREVIEW
                            }
                        }
                    }
                }
            }
        }
    }

    AiSplitWorkspace(
        title = stringResource(R.string.ai_tool_summarizer),
        subtitle = if (phase == SummarizerPhase.PLACED) stringResource(R.string.ai_added_to_board) else stringResource(R.string.ai_tool_summarizer_sub),
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (phase == SummarizerPhase.LOADING) null else stringResource(R.string.ai_preview),
        modifier = modifier,
        leftPane = {
            val sourceLabels = listOf(
                stringResource(R.string.ai_sum_whole_board),
                stringResource(R.string.ai_sum_current_page),
                stringResource(R.string.ai_sum_selected_area)
            )
            val outputLabels = listOf(
                stringResource(R.string.ai_sum_revision_notes),
                stringResource(R.string.ai_sum_flash_cards),
                stringResource(R.string.ai_sum_formula_sheet),
                stringResource(R.string.ai_sum_exam_notes)
            )
            val lengthLabels = listOf(
                stringResource(R.string.ai_sum_short),
                stringResource(R.string.ai_quiz_medium),
                stringResource(R.string.ai_sum_detailed)
            )
            val sourceDisplay = sourceLabels.getOrElse(SOURCE_OPTIONS.indexOf(source)) { source }
            Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.ai_compose),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.ai_sum_source), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(6.dp))
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(aiCardBg(isDark))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { sourceExpanded = true }
                            )
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(sourceDisplay, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = aiSubColor(isDark), modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = sourceExpanded, onDismissRequest = { sourceExpanded = false }) {
                        SOURCE_OPTIONS.forEachIndexed { idx, option ->
                            DropdownMenuItem(
                                text = { Text(sourceLabels[idx]) },
                                onClick = {
                                    source = option
                                    sourceExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    label = { Text("Class (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(14.dp))
                Text("Insert as", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OUTPUT_OPTIONS.forEach { option ->
                        AiChoiceChip(option, output == option, isDark) { output = option }
                    }
                }
                Spacer(Modifier.height(18.dp))
                AiPrimaryButton(
                    text = stringResource(R.string.util_summarize),
                    useSparkleLogo = true,
                    enabled = phase != SummarizerPhase.LOADING,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { runSummarize() }
                )
            }
        },
        rightPane = {
            when (phase) {
                SummarizerPhase.INPUT -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = stringResource(R.string.ai_sum_empty_title),
                        subtitle = stringResource(R.string.ai_fill_options_hint),
                        isDark = isDark
                    )
                }
                SummarizerPhase.LOADING -> Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AiLoadingState(
                        isDark = isDark,
                        label = stringResource(R.string.ai_sum_summarizing),
                        subtitle = "Turning ${source.lowercase()} into revision materials."
                    )
                }
                SummarizerPhase.PREVIEW -> {
                    val preview = result
                    when {
                        errorMessage != null -> AiDashedPreviewBox(isDark = isDark) {
                            AiErrorState(errorMessage.orEmpty(), isDark, onRetry = { runSummarize() })
                        }
                        preview != null -> Column {
                            SummarizerPreviewCard(result = preview, output = output, isDark = isDark)
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AiPrimaryButton(
                                    text = stringResource(R.string.ai_insert_on_board),
                                    useSparkleLogo = true,
                                    modifier = Modifier.weight(1.25f),
                                    onClick = {
                                        viewModel.placeSummarizerOnBoard(preview, output, worldPoint())
                                        phase = SummarizerPhase.PLACED
                                    }
                                )
                                AiSecondaryButton(
                                    text = stringResource(R.string.ai_regenerate),
                                    isDark = isDark,
                                    icon = Icons.Default.Refresh,
                                    modifier = Modifier.weight(0.95f),
                                    onClick = { runSummarize() }
                                )
                            }
                        }
                    }
                }
                SummarizerPhase.PLACED -> Column(modifier = Modifier.fillMaxWidth()) {
                    AiAddedToBoardBadge(isDark = isDark)
                    Spacer(Modifier.height(12.dp))
                    result?.let { SummarizerPreviewCard(result = it, output = output, isDark = isDark) }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AiPrimaryButton(
                            text = stringResource(R.string.ai_add_another),
                            useSparkleLogo = true,
                            modifier = Modifier.weight(1.2f),
                            onClick = {
                                phase = SummarizerPhase.INPUT
                                result = null
                                errorMessage = null
                            }
                        )
                        AiSecondaryButton(text = stringResource(R.string.ai_done), isDark = isDark, modifier = Modifier.weight(0.8f), onClick = onDismiss)
                    }
                }
            }
        }
    )
}

@Composable
private fun SummarizerPreviewCard(result: SummarizerResult, output: String, isDark: Boolean) {
    AiGradientTopCard(isDark = isDark) {
        Column(
            modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                result.topic?.let { "$output — $it" } ?: output,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = aiTitleColor(isDark)
            )
            PreviewSections(result, output, isDark)
        }
    }
}

@Composable
private fun PreviewSections(result: SummarizerResult, output: String, isDark: Boolean) {
    when {
        output.contains("Flash", ignoreCase = true) -> {
            result.flashCards.orEmpty().take(6).forEach { card ->
                SummaryBulletSection("Q: ${card.front}", listOf(card.back), isDark)
            }
        }
        output.contains("Formula", ignoreCase = true) -> {
            result.formulaSheet.orEmpty().forEach { entry ->
                SummaryBulletSection(entry.label, listOfNotNull(entry.formula, entry.notes).filter { it.isNotBlank() }, isDark)
            }
        }
        output.contains("Exam", ignoreCase = true) -> {
            result.examNotes?.let { exam ->
                SummaryBulletSection("Key points", exam.keyPoints, isDark)
                if (exam.commonMistakes.isNotEmpty()) SummaryBulletSection("Common mistakes", exam.commonMistakes, isDark)
                if (exam.likelyQuestions.isNotEmpty()) SummaryBulletSection("Likely questions", exam.likelyQuestions, isDark)
            }
        }
        else -> {
            result.revisionNotes?.sections.orEmpty().forEach { section ->
                SummaryBulletSection(section.heading, section.points, isDark)
            }
        }
    }
}

@Composable
private fun SummaryBulletSection(heading: String, bullets: List<String>, isDark: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(heading, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AiGradientStart)
        bullets.forEach { bullet ->
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(AiAccent)
                )
                Spacer(Modifier.width(8.dp))
                Text(bullet, fontSize = 13.sp, color = aiTitleColor(isDark), lineHeight = 18.sp)
            }
        }
    }
}