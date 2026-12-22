package com.avitrisphare.whiteboard.presentation.aiteacher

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private enum class SummarizerPhase { INPUT, LOADING, PREVIEW, PLACED }

private val SOURCE_OPTIONS = listOf("Whole board", "Current page", "Selected area")
private val OUTPUT_OPTIONS = listOf("Revision notes", "Flash cards", "Formula sheet", "Exam notes")
private val LENGTH_OPTIONS = listOf("Short", "Medium", "Detailed")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummarizerPanel(
    isDark: Boolean,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var source by remember { mutableStateOf(SOURCE_OPTIONS.first()) }
    var sourceExpanded by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf(OUTPUT_OPTIONS.first()) }
    var length by remember { mutableStateOf("Medium") }
    var phase by remember { mutableStateOf(SummarizerPhase.INPUT) }
    var requestNonce by remember { mutableStateOf(0) }

    LaunchedEffect(requestNonce) {
        if (requestNonce == 0) return@LaunchedEffect
        phase = SummarizerPhase.LOADING
        delay(900)
        phase = SummarizerPhase.PREVIEW
    }

    AiSplitWorkspace(
        title = "Summarizer",
        subtitle = if (phase == SummarizerPhase.PLACED) "Added to the board" else "Notes · cards · exam",
        isDark = isDark,
        onBack = onBack,
        onClose = onDismiss,
        previewTitle = if (phase == SummarizerPhase.LOADING) null else "Preview",
        modifier = modifier,
        leftPane = {
            Column(modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState())) {
                Text(
                    "COMPOSE",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(10.dp))
                Text("Source", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(6.dp))
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(aiCardBg(isDark))
                            .border(1.dp, aiBorderColor(isDark), RoundedCornerShape(12.dp))
                            .clickable { sourceExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(source, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = aiSubColor(isDark), modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = sourceExpanded, onDismissRequest = { sourceExpanded = false }) {
                        SOURCE_OPTIONS.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    source = option
                                    sourceExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Output", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OUTPUT_OPTIONS.forEach { option ->
                        AiChoiceChip(option, output == option, isDark) { output = option }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Length", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LENGTH_OPTIONS.forEach { option ->
                        AiChoiceChip(option, length == option, isDark) { length = option }
                    }
                }
                Spacer(Modifier.height(18.dp))
                AiPrimaryButton(
                    text = "Summarize",
                    useSparkleLogo = true,
                    enabled = phase != SummarizerPhase.LOADING,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { requestNonce++ }
                )
            }
        },
        rightPane = {
            when (phase) {
                SummarizerPhase.INPUT -> AiDashedPreviewBox(isDark = isDark) {
                    AiEmptyPreviewState(
                        title = "Your notes will appear here",
                        subtitle = "Fill in the options on the left, then tap Generate.",
                        isDark = isDark
                    )
                }
                SummarizerPhase.LOADING -> Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AiLoadingState(
                        isDark = isDark,
                        label = "Summarizing the board...",
                        subtitle = "Turning ${source.lowercase()} into ${output.lowercase()}."
                    )
                }
                SummarizerPhase.PREVIEW -> Column {
                    SummarizerPreviewCard(source = source, output = output, length = length, isDark = isDark)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AiPrimaryButton(
                            text = "Insert on board",
                            useSparkleLogo = true,
                            modifier = Modifier.weight(1.25f),
                            onClick = { phase = SummarizerPhase.PLACED }
                        )
                        AiSecondaryButton(
                            text = "Regenerate",
                            isDark = isDark,
                            icon = Icons.Default.Refresh,
                            modifier = Modifier.weight(0.95f),
                            onClick = { requestNonce++ }
                        )
                    }
                }
                SummarizerPhase.PLACED -> Column(modifier = Modifier.fillMaxWidth()) {
                    AiAddedToBoardBadge(isDark = isDark)
                    Spacer(Modifier.height(12.dp))
                    SummarizerPreviewCard(source = source, output = output, length = length, isDark = isDark)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AiPrimaryButton(
                            text = "Add another",
                            useSparkleLogo = true,
                            modifier = Modifier.weight(1.2f),
                            onClick = { phase = SummarizerPhase.INPUT }
                        )
                        AiSecondaryButton(
                            text = "Done",
                            isDark = isDark,
                            modifier = Modifier.weight(0.8f),
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun SummarizerPreviewCard(
    source: String,
    output: String,
    length: String,
    isDark: Boolean
) {
    AiGradientTopCard(isDark = isDark) {
        Column(
            modifier = Modifier
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    "$output — Board Summary",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = aiTitleColor(isDark)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "From ${source.lowercase()} · $length length",
                    fontSize = 12.sp,
                    color = aiSubColor(isDark)
                )
            }
            SummaryBulletSection(
                heading = "Definition",
                bullets = listOf("Concise overview extracted from your ${source.lowercase()}."),
                isDark = isDark
            )
            SummaryBulletSection(
                heading = "Key points",
                bullets = listOf(
                    "Core concepts organized for quick classroom review",
                    "Important formulas, terms, and relationships highlighted",
                    "Formatted as $output ($length)"
                ),
                isDark = isDark
            )
            SummaryBulletSection(
                heading = "Remember",
                bullets = listOf("Tap Insert on board to place these notes directly onto your canvas."),
                isDark = isDark
            )
        }
    }
}

@Composable
private fun SummaryBulletSection(
    heading: String,
    bullets: List<String>,
    isDark: Boolean
) {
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
