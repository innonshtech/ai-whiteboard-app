package com.avitrisphare.whiteboard.presentation.canvas.activelearning

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun CrosswordFloatingPanel(
    visible: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val customEntries = remember {
        mutableStateListOf(
            WordEntry("ATOM", "Smallest unit of matter"),
            WordEntry("CELL", "Basic structural unit of life"),
            WordEntry("GRAVITY", "Force pulling objects toward Earth"),
            WordEntry("ENERGY", "Capacity to do work"),
            WordEntry("OXYGEN", "Gas essential for breathing"),
            WordEntry("PLANET", "Celestial body orbiting a star"),
        )
    }
    var wordInput by remember { mutableStateOf("") }
    var clueInput by remember { mutableStateOf("") }
    var isCustomMode by remember { mutableStateOf(false) }
    var showAnswers by remember { mutableStateOf(false) }
    var revealedCells by remember { mutableStateOf(setOf<Pair<Int, Int>>()) }

    var puzzle by remember {
        mutableStateOf(ActiveLearningEngine.generateCrossword(customEntries))
    }

    var isFullScreen by remember { mutableStateOf(true) }
    var offsetX by remember { mutableFloatStateOf(120f) }
    var offsetY by remember { mutableFloatStateOf(60f) }
    var widthDp by remember { mutableFloatStateOf(460f) }
    var heightDp by remember { mutableFloatStateOf(480f) }
    val density = LocalDensity.current

    val containerModifier = if (isFullScreen) {
        modifier.fillMaxSize()
    } else {
        modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .width(widthDp.dp)
            .height(heightDp.dp)
    }

    Box(modifier = containerModifier) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .shadow(if (isFullScreen) 0.dp else 16.dp, RoundedCornerShape(if (isFullScreen) 0.dp else 18.dp)),
            shape = RoundedCornerShape(if (isFullScreen) 0.dp else 18.dp),
            color = Color.Transparent,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF064E3B), Color(0xFF1E293B), Color(0xFF0F172A))
                            } else {
                                listOf(Color(0xFFECFDF5), Color(0xFFEEF2FF), Color(0xFFFEF3C7))
                            }
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = 0.08f),
                        radius = size.minDimension * 0.28f,
                        center = Offset(size.width * 0.10f, size.height * 0.18f),
                    )
                    drawCircle(
                        color = Color(0xFF6366F1).copy(alpha = 0.07f),
                        radius = size.minDimension * 0.22f,
                        center = Offset(size.width * 0.88f, size.height * 0.82f),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isFullScreen) 24.dp else 14.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF1E293B).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.92f))
                            .then(
                                if (!isFullScreen) {
                                    Modifier.pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            offsetX += dragAmount.x
                                            offsetY += dragAmount.y
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!isFullScreen) {
                                Icon(Icons.Default.DragHandle, contentDescription = "Move", tint = Color(0xFF94A3B8))
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.GridOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "Crossword",
                                fontSize = if (isFullScreen) 20.sp else 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { isCustomMode = !isCustomMode }) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isCustomMode) "Back" else "Custom")
                            }
                            IconButton(onClick = { isFullScreen = !isFullScreen }) {
                                Icon(
                                    imageVector = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = if (isFullScreen) "Small view" else "Full screen",
                                    tint = if (isDark) Color.White else Color(0xFF334155),
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFFEF4444))
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (isCustomMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Create Custom Crossword",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                            OutlinedTextField(
                                value = wordInput,
                                onValueChange = { wordInput = it },
                                label = { Text("Word (letters only)") },
                                textStyle = TextStyle(color = if (isDark) Color.White else Color(0xFF0F172A), fontSize = 14.sp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = if (isDark) Color.White else Color(0xFF0F172A),
                                    unfocusedTextColor = if (isDark) Color.White else Color(0xFF0F172A),
                                    focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = clueInput,
                                    onValueChange = { clueInput = it },
                                    label = { Text("Clue") },
                                    textStyle = TextStyle(color = if (isDark) Color.White else Color(0xFF0F172A), fontSize = 14.sp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = if (isDark) Color.White else Color(0xFF0F172A),
                                        unfocusedTextColor = if (isDark) Color.White else Color(0xFF0F172A),
                                        focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    ),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = {
                                        val cleanWord = wordInput.trim().uppercase().filter { it in 'A'..'Z' }
                                        if (cleanWord.length >= 2 && customEntries.none { it.term == cleanWord }) {
                                            customEntries.add(WordEntry(cleanWord, clueInput.trim()))
                                            wordInput = ""
                                            clueInput = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                customEntries.forEachIndexed { idx, entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.12f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${entry.term}${if (entry.clue.isNotBlank()) " — ${entry.clue}" else ""}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) Color.White else Color(0xFF0F172A),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove ${entry.term}",
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { customEntries.removeAt(idx) },
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            Button(
                                onClick = {
                                    revealedCells = emptySet()
                                    showAnswers = false
                                    puzzle = ActiveLearningEngine.generateCrossword(customEntries)
                                    isCustomMode = false
                                },
                                enabled = customEntries.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                            ) {
                                Text("Generate Crossword", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    } else {
                        val numberAt = remember(puzzle) {
                            puzzle.placements.associate { (it.startRow to it.startCol) to it.number }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (puzzle.rows == 0 || puzzle.cols == 0) {
                                Text("Tap Custom to add words and generate a crossword.", color = Color(0xFF64748B))
                            } else {
                                val cellSize = if (isFullScreen) 34.dp else 24.dp
                                val letterSize = if (isFullScreen) 15.sp else 11.sp

                                Box(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .shadow(8.dp, RoundedCornerShape(14.dp))
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF1E293B))
                                        .padding(8.dp),
                                ) {
                                    Column {
                                        puzzle.grid.forEachIndexed { r, row ->
                                            Row {
                                                row.forEachIndexed { c, ch ->
                                                    if (ch == null) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(cellSize)
                                                                .background(Color(0xFF1E293B))
                                                        )
                                                    } else {
                                                        val pos = r to c
                                                        val revealed = showAnswers || pos in revealedCells
                                                        Box(
                                                            modifier = Modifier
                                                                .size(cellSize)
                                                                .border(0.5.dp, Color(0xFF94A3B8))
                                                                .background(if (revealed) Color(0xFFD1FAE5) else Color.White)
                                                                .clickable {
                                                                    revealedCells = if (pos in revealedCells) {
                                                                        revealedCells - pos
                                                                    } else {
                                                                        revealedCells + pos
                                                                    }
                                                                },
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            numberAt[pos]?.let { num ->
                                                                Text(
                                                                    text = num.toString(),
                                                                    fontSize = if (isFullScreen) 9.sp else 7.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color(0xFF64748B),
                                                                    modifier = Modifier
                                                                        .align(Alignment.TopStart)
                                                                        .padding(start = 2.dp),
                                                                )
                                                            }
                                                            if (revealed) {
                                                                Text(
                                                                    text = ch.toString(),
                                                                    fontSize = letterSize,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = Color(0xFF065F46),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Clues Card
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Clues (tap any cell to reveal)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color.White else Color(0xFF0F172A),
                                    )
                                    puzzle.placements.forEach { p ->
                                        val dir = if (p.dCol == 1) "Across" else "Down"
                                        val clueText = p.clue.ifBlank { "${p.word.length} letters" }
                                        Text(
                                            text = "${p.number}. ($dir) $clueText",
                                            fontSize = 13.sp,
                                            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    revealedCells = emptySet()
                                    showAnswers = false
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Reset") }
                            Button(
                                onClick = { showAnswers = !showAnswers },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (showAnswers) "Hide Answers" else "Reveal Answers")
                            }
                        }
                    }
                }

                // Multi-directional resize handle in small floating mode
                if (!isFullScreen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(RoundedCornerShape(topStart = 10.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.9f))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    widthDp = (widthDp + dxDp).coerceIn(300f, 980f)
                                    heightDp = (heightDp + dyDp).coerceIn(300f, 760f)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.OpenInFull, contentDescription = "Resize", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}
