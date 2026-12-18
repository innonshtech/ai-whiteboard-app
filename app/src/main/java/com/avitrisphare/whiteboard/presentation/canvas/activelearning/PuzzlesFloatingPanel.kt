package com.avitrisphare.whiteboard.presentation.canvas.activelearning

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.presentation.canvas.utility.FloatingToolPanel

@Composable
fun PuzzlesFloatingPanel(
    visible: Boolean,
    isDark: Boolean,
    mode: String, // "WORD_SEARCH" | "CROSSWORD"
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var termsText by remember {
        mutableStateOf("ATOM:Smallest unit of matter\nCELL:Basic unit of life\nGRAVITY:Force pulling objects down\nENERGY:Capacity to do work")
    }
    var showAnswers by remember { mutableStateOf(false) }
    var highlightedCells by remember { mutableStateOf(setOf<Pair<Int, Int>>()) }

    val parsedEntries = remember(termsText) {
        termsText.lines()
            .mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@mapNotNull null
                val parts = trimmed.split(":", limit = 2)
                WordEntry(
                    term = parts[0].trim(),
                    clue = parts.getOrNull(1)?.trim().orEmpty(),
                )
            }
    }

    var wordSearch by remember {
        mutableStateOf(ActiveLearningEngine.generateWordSearch(parsedEntries.map { it.term }))
    }
    var crossword by remember {
        mutableStateOf(ActiveLearningEngine.generateCrossword(parsedEntries))
    }

    if (!visible) return
    var position by remember { mutableStateOf(Offset(120f, 70f)) }
    var isMinimized by remember { mutableStateOf(false) }

    FloatingToolPanel(
        title = if (mode == "CROSSWORD") "Crossword Puzzle" else "Word Search",
        icon = Icons.Default.GridOn,
        position = position,
        isMinimized = isMinimized,
        onPositionChange = { position = it },
        onToggleMinimize = { isMinimized = !isMinimized },
        onClose = onDismiss,
        isDarkMode = isDark,
        modifier = modifier.width(420.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {

            OutlinedTextField(
                value = termsText,
                onValueChange = { termsText = it },
                label = { Text("Terms (WORD:Clue per line)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        highlightedCells = emptySet()
                        wordSearch = ActiveLearningEngine.generateWordSearch(parsedEntries.map { it.term })
                        crossword = ActiveLearningEngine.generateCrossword(parsedEntries)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Generate")
                }
                OutlinedButton(
                    onClick = { showAnswers = !showAnswers },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (showAnswers) "Hide Answers" else "Reveal Answers")
                }
            }

            if (mode == "WORD_SEARCH") {
                val answerCells = remember(wordSearch) {
                    buildSet {
                        wordSearch.placements.forEach { p ->
                            for (i in p.word.indices) {
                                add((p.startRow + i * p.dRow) to (p.startCol + i * p.dCol))
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(6.dp),
                ) {
                    wordSearch.grid.forEachIndexed { r, row ->
                        Row {
                            row.forEachIndexed { c, ch ->
                                val pos = r to c
                                val isSel = pos in highlightedCells || (showAnswers && pos in answerCells)
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .border(0.5.dp, Color(0xFFE2E8F0))
                                        .background(if (isSel) Color(0xFFA7F3D0) else Color.White)
                                        .clickable {
                                            highlightedCells = if (pos in highlightedCells) {
                                                highlightedCells - pos
                                            } else {
                                                highlightedCells + pos
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = ch.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "Find: ${wordSearch.placements.joinToString(", ") { it.word }}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                )
            } else {
                if (crossword.rows == 0 || crossword.cols == 0) {
                    Text("Enter at least one valid term to generate a crossword.", color = Color(0xFF64748B))
                } else {
                    val numberAt = remember(crossword) {
                        crossword.placements.associate { (it.startRow to it.startCol) to it.number }
                    }
                    Column(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(6.dp),
                    ) {
                        crossword.grid.forEachIndexed { r, row ->
                            Row {
                                row.forEachIndexed { c, ch ->
                                    if (ch == null) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(Color(0xFF1E293B))
                                        )
                                    } else {
                                        val pos = r to c
                                        val revealed = showAnswers || pos in highlightedCells
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .border(0.5.dp, Color(0xFF94A3B8))
                                                .background(if (revealed) Color(0xFFECFDF5) else Color.White)
                                                .clickable {
                                                    highlightedCells = if (pos in highlightedCells) {
                                                        highlightedCells - pos
                                                    } else {
                                                        highlightedCells + pos
                                                    }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            numberAt[pos]?.let { num ->
                                                Text(
                                                    text = num.toString(),
                                                    fontSize = 8.sp,
                                                    color = Color(0xFF64748B),
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(start = 2.dp),
                                                )
                                            }
                                            if (revealed) {
                                                Text(
                                                    text = ch.toString(),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F172A),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Clues (tap cells to reveal):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                    )
                    crossword.placements.forEach { p ->
                        val dir = if (p.dCol == 1) "Across" else "Down"
                        val clueText = p.clue.ifBlank { "${p.word.length} letters" }
                        Text(
                            text = "${p.number}. ($dir) $clueText",
                            fontSize = 12.sp,
                            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                        )
                    }
                }
            }
        }
    }
}
