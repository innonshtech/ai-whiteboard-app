package com.avitrisphare.whiteboard.presentation.canvas.activelearning

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizLeaderboardFloatingPanel(
    visible: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    var activeTab by remember { mutableStateOf("QUIZ") } // QUIZ | LEADERBOARD
    var showSettings by remember { mutableStateOf(false) }

    val players = remember {
        mutableStateListOf(
            QuizPlayerScore("Aarav"),
            QuizPlayerScore("Priya"),
            QuizPlayerScore("Rohan"),
            QuizPlayerScore("Sneha"),
        )
    }
    var selectedPlayerIdx by remember { mutableIntStateOf(0) }
    var showAddPlayerInput by remember { mutableStateOf(false) }
    var newPlayerName by remember { mutableStateOf("") }
    var editingPlayerIdx by remember { mutableStateOf<Int?>(null) }
    var editingPlayerName by remember { mutableStateOf("") }

    // Settings: Questions per student cap (0 = Unlimited) & Time limit (0 = No limit)
    var questionsPerStudentCap by remember { mutableIntStateOf(5) }
    var durationSecondsSetting by remember { mutableIntStateOf(0) } // 0, 120, 300, 600
    var remainingSeconds by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    // Shuffled 200-question bank + per-player random question cursor
    var shuffledQuestions by remember { mutableStateOf(DefaultQuizBank.questions.shuffled()) }
    val playerQuestionCursor = remember { mutableStateMapOf<String, Int>() }
    var selectedOptionIdx by remember { mutableStateOf<Int?>(null) }
    var isTransitioning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Windowing: full-screen by default, movable + resizable in small mode
    var isFullScreen by remember { mutableStateOf(true) }
    var offsetX by remember { mutableFloatStateOf(120f) }
    var offsetY by remember { mutableFloatStateOf(60f) }
    var widthDp by remember { mutableFloatStateOf(460f) }
    var heightDp by remember { mutableFloatStateOf(500f) }
    val density = LocalDensity.current

    // Countdown timer
    LaunchedEffect(timerRunning, durationSecondsSetting) {
        if (!timerRunning || durationSecondsSetting <= 0) return@LaunchedEffect
        while (remainingSeconds > 0 && timerRunning) {
            delay(1000L)
            remainingSeconds--
        }
        if (remainingSeconds <= 0 && timerRunning) {
            timerRunning = false
            activeTab = "LEADERBOARD"
        }
    }

    val safePlayerIdx = if (players.isEmpty()) 0 else selectedPlayerIdx.coerceIn(0, players.lastIndex)
    val currentPlayer = players.getOrNull(safePlayerIdx)
    val currentCursor = currentPlayer?.let { playerQuestionCursor[it.name] ?: (safePlayerIdx * 37) } ?: 0
    val currentQ = shuffledQuestions[(currentCursor % shuffledQuestions.size + shuffledQuestions.size) % shuffledQuestions.size]
    val answeredForCurrent = currentPlayer?.let { it.correctCount + it.wrongCount } ?: 0
    val currentPlayerReachedCap = questionsPerStudentCap > 0 && answeredForCurrent >= questionsPerStudentCap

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
                                listOf(Color(0xFF0C4A6E), Color(0xFF1E293B), Color(0xFF0F172A))
                            } else {
                                listOf(Color(0xFFF0F9FF), Color(0xFFEEF2FF), Color(0xFFFEF3C7))
                            }
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFF0EA5E9).copy(alpha = 0.08f),
                        radius = size.minDimension * 0.28f,
                        center = Offset(size.width * 0.10f, size.height * 0.18f),
                    )
                    drawCircle(
                        color = Color(0xFFF59E0B).copy(alpha = 0.08f),
                        radius = size.minDimension * 0.22f,
                        center = Offset(size.width * 0.90f, size.height * 0.84f),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isFullScreen) 24.dp else 14.dp),
                ) {
                    // Header (Draggable anywhere in small floating mode)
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
                                    .background(Color(0xFF0EA5E9)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "Quiz",
                                fontSize = if (isFullScreen) 20.sp else 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                            if (durationSecondsSetting > 0) {
                                val mins = remainingSeconds / 60
                                val secs = remainingSeconds % 60
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (remainingSeconds <= 15 && timerRunning) Color(0xFFFEE2E2) else Color(0xFFE0F2FE))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "%02d:%02d".format(mins, secs),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (remainingSeconds <= 15 && timerRunning) Color(0xFFDC2626) else Color(0xFF0369A1),
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showSettings = !showSettings }) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = if (isDark) Color.White else Color(0xFF334155))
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

                    Spacer(Modifier.height(10.dp))

                    // Top Tabs: Quiz | Leaderboard + End Quiz
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeTab == "QUIZ") {
                                Button(
                                    onClick = { activeTab = "QUIZ" },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                                ) { Text("Quiz") }
                                OutlinedButton(onClick = { activeTab = "LEADERBOARD" }) { Text("Leaderboard") }
                            } else {
                                OutlinedButton(onClick = { activeTab = "QUIZ" }) { Text("Quiz") }
                                Button(
                                    onClick = { activeTab = "LEADERBOARD" },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                                ) { Text("Leaderboard") }
                            }
                        }

                        if (activeTab == "QUIZ") {
                            Button(
                                onClick = {
                                    timerRunning = false
                                    activeTab = "LEADERBOARD"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            ) { Text("End Quiz") }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    for (i in players.indices) {
                                        players[i] = QuizPlayerScore(players[i].name)
                                    }
                                    playerQuestionCursor.clear()
                                    shuffledQuestions = DefaultQuizBank.questions.shuffled()
                                    selectedOptionIdx = null
                                    if (durationSecondsSetting > 0) {
                                        remainingSeconds = durationSecondsSetting
                                        timerRunning = true
                                    }
                                    activeTab = "QUIZ"
                                },
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Round")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Settings Drawer (Questions per Student cap + Time Limit)
                    if (showSettings) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Questions per Student Cap (50 pts max)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(5 to "5", 10 to "10", 15 to "15", 0 to "Unlimited").forEach { (capVal, label) ->
                                    val selected = questionsPerStudentCap == capVal
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) Color(0xFF0EA5E9) else Color(0xFFF1F5F9))
                                            .clickable { questionsPerStudentCap = capVal }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) Color.White else Color(0xFF0F172A),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Quiz Time Limit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "No Limit", 120 to "2 min", 300 to "5 min", 600 to "10 min").forEach { (secs, label) ->
                                    val selected = durationSecondsSetting == secs
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) Color(0xFFF59E0B) else Color(0xFFF1F5F9))
                                            .clickable {
                                                durationSecondsSetting = secs
                                                remainingSeconds = secs
                                                timerRunning = secs > 0
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) Color.White else Color(0xFF0F172A),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    if (activeTab == "QUIZ") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Players row + Add button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Students / Players",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White else Color(0xFF0F172A),
                                )
                                OutlinedButton(onClick = { showAddPlayerInput = !showAddPlayerInput }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }

                            // Clicking Add opens the text field
                            if (showAddPlayerInput) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = newPlayerName,
                                        onValueChange = { newPlayerName = it },
                                        placeholder = { Text("Student / Team name", color = Color(0xFF94A3B8)) },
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
                                            val trimmed = newPlayerName.trim()
                                            if (trimmed.isNotEmpty() && players.none { it.name.equals(trimmed, ignoreCase = true) }) {
                                                players.add(QuizPlayerScore(trimmed))
                                                selectedPlayerIdx = players.lastIndex
                                                newPlayerName = ""
                                                showAddPlayerInput = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                                    ) { Text("Save") }
                                }
                            }

                            // Inline Edit Player Name
                            if (editingPlayerIdx != null) {
                                val editIdx = editingPlayerIdx!!
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = editingPlayerName,
                                        onValueChange = { editingPlayerName = it },
                                        label = { Text("Rename Student") },
                                        textStyle = TextStyle(color = if (isDark) Color.White else Color(0xFF0F172A), fontSize = 14.sp),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = {
                                            val trimmed = editingPlayerName.trim()
                                            if (trimmed.isNotEmpty() && editIdx in players.indices) {
                                                val oldName = players[editIdx].name
                                                players[editIdx] = players[editIdx].copy(name = trimmed)
                                                val oldCursor = playerQuestionCursor.remove(oldName)
                                                if (oldCursor != null) playerQuestionCursor[trimmed] = oldCursor
                                            }
                                            editingPlayerIdx = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    ) { Text("Update") }
                                }
                            }

                            // Player Chips (Select / Edit / Delete)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                players.forEachIndexed { idx, p ->
                                    val active = idx == safePlayerIdx
                                    val doneCount = p.correctCount + p.wrongCount
                                    val capText = if (questionsPerStudentCap > 0) " ($doneCount/$questionsPerStudentCap)" else " (${p.points}p)"
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (active) Color(0xFF0EA5E9) else Color.White)
                                            .border(1.dp, Color(0xFF0EA5E9), RoundedCornerShape(20.dp))
                                            .clickable {
                                                selectedPlayerIdx = idx
                                                selectedOptionIdx = null
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "${p.name}$capText",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) Color.White else Color(0xFF0F172A),
                                        )
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit ${p.name}",
                                            tint = if (active) Color.White else Color(0xFF64748B),
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable {
                                                    editingPlayerIdx = idx
                                                    editingPlayerName = p.name
                                                },
                                        )
                                        if (players.size > 1) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove ${p.name}",
                                                tint = if (active) Color(0xFFFEE2E2) else Color(0xFFEF4444),
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clickable {
                                                        players.removeAt(idx)
                                                        if (selectedPlayerIdx >= players.size) {
                                                            selectedPlayerIdx = (players.size - 1).coerceAtLeast(0)
                                                        }
                                                    },
                                            )
                                        }
                                    }
                                }
                            }

                            // Question Card
                            if (currentPlayer == null) {
                                Text("Add a student to start the quiz.", color = Color(0xFF64748B))
                            } else if (currentPlayerReachedCap) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${currentPlayer.name} completed $questionsPerStudentCap questions!",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                    )
                                    Text(
                                        text = "Score: ${currentPlayer.points} pts (Correct: ${currentPlayer.correctCount}, Wrong: ${currentPlayer.wrongCount})",
                                        fontSize = 13.sp,
                                        color = Color(0xFF475569),
                                    )
                                    Button(
                                        onClick = { activeTab = "LEADERBOARD" },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9)),
                                    ) { Text("View Leaderboard") }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(8.dp, RoundedCornerShape(16.dp))
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .padding(if (isFullScreen) 20.dp else 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "${currentPlayer.name}'s Turn • Question ${answeredForCurrent + 1}${if (questionsPerStudentCap > 0) " / $questionsPerStudentCap" else ""}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0284C7),
                                    )
                                    Text(
                                        text = currentQ.question,
                                        fontSize = if (isFullScreen) 20.sp else 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A),
                                    )

                                    currentQ.options.forEachIndexed { optIdx, opt ->
                                        val isPicked = selectedOptionIdx == optIdx
                                        val isCorrectOpt = optIdx == currentQ.correctIndex
                                        val bgColor = when {
                                            selectedOptionIdx == null -> Color(0xFFF8FAFC)
                                            isCorrectOpt -> Color(0xFFDCFCE7) // Green
                                            isPicked -> Color(0xFFFEE2E2) // Red
                                            else -> Color(0xFFF8FAFC)
                                        }
                                        val borderColor = when {
                                            selectedOptionIdx == null -> Color(0xFFCBD5E1)
                                            isCorrectOpt -> Color(0xFF16A34A)
                                            isPicked -> Color(0xFFDC2626)
                                            else -> Color(0xFFE2E8F0)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bgColor)
                                                .border(2.dp, borderColor, RoundedCornerShape(12.dp))
                                                .clickable(enabled = !isTransitioning && selectedOptionIdx == null) {
                                                    selectedOptionIdx = optIdx
                                                    isTransitioning = true
                                                    val isCorrect = optIdx == currentQ.correctIndex
                                                    val updated = ActiveLearningEngine.recordQuizAnswer(
                                                        player = currentPlayer,
                                                        isCorrect = isCorrect,
                                                        pointsPerCorrect = 10,
                                                        totalQuestionsInRound = questionsPerStudentCap,
                                                        maxPointsCap = 50,
                                                    )
                                                    players[safePlayerIdx] = updated
                                                    scope.launch {
                                                        delay(900L)
                                                        // Advance this student's random question pointer in a loop
                                                        val jump = (1..7).random()
                                                        playerQuestionCursor[currentPlayer.name] = currentCursor + jump
                                                        selectedOptionIdx = null
                                                        isTransitioning = false
                                                        // Auto-advance to next student who hasn't hit the cap
                                                        if (players.size > 1) {
                                                            val nextIdx = (1..players.size)
                                                                .map { (safePlayerIdx + it) % players.size }
                                                                .firstOrNull { idx ->
                                                                    val p = players[idx]
                                                                    questionsPerStudentCap == 0 || (p.correctCount + p.wrongCount) < questionsPerStudentCap
                                                                }
                                                            if (nextIdx != null) {
                                                                selectedPlayerIdx = nextIdx
                                                            } else {
                                                                timerRunning = false
                                                                activeTab = "LEADERBOARD"
                                                            }
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = if (isFullScreen) 14.dp else 10.dp),
                                        ) {
                                            Text(
                                                text = "${('A' + optIdx)}. $opt",
                                                fontSize = if (isFullScreen) 15.sp else 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF0F172A),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Separate Leaderboard Tab
                        val ranked = ActiveLearningEngine.sortedLeaderboard(players)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ranked.forEachIndexed { rankIdx, p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(4.dp, RoundedCornerShape(12.dp))
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (rankIdx == 0) Color(0xFFFEF3C7) else Color.White)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${rankIdx + 1}  ${p.name}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF0F172A),
                                        )
                                        Text(
                                            text = "Correct: ${p.correctCount}  •  Wrong: ${p.wrongCount}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF475569),
                                        )
                                        if (p.badges.isNotEmpty()) {
                                            Text(
                                                text = p.badges.joinToString(" • ") { it.label },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFB45309),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${p.points} pts",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0284C7),
                                    )
                                }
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
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.9f))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    widthDp = (widthDp + dxDp).coerceIn(320f, 980f)
                                    heightDp = (heightDp + dyDp).coerceIn(340f, 760f)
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
