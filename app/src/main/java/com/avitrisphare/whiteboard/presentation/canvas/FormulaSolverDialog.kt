package com.avitrisphare.whiteboard.presentation.canvas

import android.graphics.Bitmap
import android.graphics.Canvas as PlatformCanvas
import android.graphics.Color as PlatformColor
import android.graphics.Paint as PlatformPaint
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.FormulaGraphSeries
import com.avitrisphare.whiteboard.data.remote.FormulaSolveResult
import com.avitrisphare.whiteboard.data.remote.FormulaSolverStatus
import com.avitrisphare.whiteboard.presentation.aiteacher.AiAddedToBoardBadge
import com.avitrisphare.whiteboard.presentation.aiteacher.AiChoiceChip
import com.avitrisphare.whiteboard.presentation.aiteacher.AiDashedPreviewBox
import com.avitrisphare.whiteboard.presentation.aiteacher.AiEmptyPreviewState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiErrorState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientEnd
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientStart
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientSwitch
import com.avitrisphare.whiteboard.presentation.aiteacher.AiGradientTopCard
import com.avitrisphare.whiteboard.presentation.aiteacher.AiLoadingState
import com.avitrisphare.whiteboard.presentation.aiteacher.AiPanelMaxHeight
import com.avitrisphare.whiteboard.presentation.aiteacher.AiPrimaryButton
import com.avitrisphare.whiteboard.presentation.aiteacher.AiSecondaryButton
import com.avitrisphare.whiteboard.presentation.aiteacher.AiSplitWorkspace
import com.avitrisphare.whiteboard.presentation.aiteacher.aiBorderColor
import com.avitrisphare.whiteboard.presentation.aiteacher.aiCardBg
import com.avitrisphare.whiteboard.presentation.aiteacher.aiGradientBrush
import com.avitrisphare.whiteboard.presentation.aiteacher.aiPanelBg
import com.avitrisphare.whiteboard.presentation.aiteacher.aiSubColor
import com.avitrisphare.whiteboard.presentation.aiteacher.aiTitleColor
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.launch

private enum class FormulaSolverMode { DRAWING, LOADING, RESULT, PLACED }
private enum class FormulaInputMethod { WRITE, TYPE }

/**
 * A separate "Formula Solver" tool: write or type a math/chemistry equation, submit it,
 * and see a full worked solution with numbered steps & optional graph — backed by
 * POST /api/v1/formula-solver/solve.
 */
@Composable
fun FormulaSolverDialog(
    viewModel: CanvasViewModel,
    onDismiss: () -> Unit,
    onInsertToBoard: (FormulaSolveResult, Boolean) -> Unit,
    initialText: String = "",
    isDark: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    var mode by remember { mutableStateOf(FormulaSolverMode.DRAWING) }
    var inputMethod by remember {
        mutableStateOf(if (initialText.isNotBlank()) FormulaInputMethod.TYPE else FormulaInputMethod.WRITE)
    }
    var showSteps by remember { mutableStateOf(true) }
    var includeGraph by remember { mutableStateOf(true) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(Offset(1f, 1f)) }
    var typedText by remember { mutableStateOf(initialText) }
    var result by remember { mutableStateOf<FormulaSolveResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun reset() {
        strokes.clear()
        currentStroke = emptyList()
        result = null
        errorMessage = null
        mode = FormulaSolverMode.DRAWING
    }

    fun canSubmit(): Boolean = when (inputMethod) {
        FormulaInputMethod.WRITE -> strokes.isNotEmpty() || typedText.isNotBlank()
        FormulaInputMethod.TYPE -> typedText.isNotBlank()
    }

    fun submit() {
        val text = typedText.trim()
        if (!canSubmit()) return
        mode = FormulaSolverMode.LOADING
        errorMessage = null
        scope.launch {
            val useText = inputMethod == FormulaInputMethod.TYPE && text.isNotEmpty() ||
                (strokes.isEmpty() && text.isNotEmpty())
            val response = if (useText) {
                viewModel.solveFormula(text = text, imageBytes = null)
            } else {
                val bytes = renderStrokesToPng(
                    strokes,
                    canvasSize.x.toInt().coerceAtLeast(1),
                    canvasSize.y.toInt().coerceAtLeast(1)
                )
                viewModel.solveFormula(text = null, imageBytes = bytes)
            }
            when (response) {
                is ApiCall.Ok -> {
                    result = response.value
                    mode = FormulaSolverMode.RESULT
                }
                is ApiCall.Err -> {
                    errorMessage = response.message
                    mode = FormulaSolverMode.RESULT
                }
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
                title = stringResource(R.string.ai_tool_formula_solver),
                subtitle = if (mode == FormulaSolverMode.PLACED) stringResource(R.string.ai_added_to_board) else stringResource(R.string.ai_fs_sub),
                isDark = isDark,
                onBack = onBack,
                onClose = onDismiss,
                previewTitle = when (mode) {
                    FormulaSolverMode.LOADING -> null
                    FormulaSolverMode.DRAWING -> if (inputMethod == FormulaInputMethod.WRITE) stringResource(R.string.ai_fs_handwriting) else stringResource(R.string.ai_preview)
                    FormulaSolverMode.RESULT, FormulaSolverMode.PLACED -> stringResource(R.string.ai_preview)
                },
                leftPane = {
                    FormulaComposePane(
                        inputMethod = inputMethod,
                        onInputMethodChange = {
                            inputMethod = it
                            if (mode != FormulaSolverMode.DRAWING) mode = FormulaSolverMode.DRAWING
                        },
                        typedText = typedText,
                        onTypedTextChange = { typedText = it },
                        recognizedText = result?.recognizedInput,
                        showSteps = showSteps,
                        onShowStepsChange = { showSteps = it },
                        includeGraph = includeGraph,
                        onIncludeGraphChange = { includeGraph = it },
                        canSubmit = canSubmit() && mode != FormulaSolverMode.LOADING,
                        isDark = isDark,
                        onSolve = { submit() }
                    )
                },
                rightPane = {
                    when (mode) {
                        FormulaSolverMode.DRAWING -> {
                            if (inputMethod == FormulaInputMethod.WRITE) {
                                HandwritingPadPane(
                                    strokes = strokes,
                                    currentStroke = currentStroke,
                                    isDark = isDark,
                                    onCanvasSize = { canvasSize = it },
                                    onStrokeStart = { currentStroke = listOf(it) },
                                    onStrokeDrag = { currentStroke = currentStroke + it },
                                    onStrokeEnd = {
                                        if (currentStroke.size > 1) strokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    },
                                    onUndo = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                                    onClear = {
                                        strokes.clear()
                                        currentStroke = emptyList()
                                    }
                                )
                            } else {
                                AiDashedPreviewBox(isDark = isDark) {
                                    AiEmptyPreviewState(
                                        title = stringResource(R.string.ai_fs_empty_title),
                                        subtitle = stringResource(R.string.ai_fs_empty_sub),
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                        FormulaSolverMode.LOADING -> Box(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 310.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AiLoadingState(
                                isDark = isDark,
                                label = stringResource(R.string.ai_fs_reading_solving),
                                subtitle = if (inputMethod == FormulaInputMethod.WRITE) {
                                    "Recognising your handwriting, then solving step by step."
                                } else {
                                    "Solving \"${typedText.trim()}\" step by step."
                                }
                            )
                        }
                        FormulaSolverMode.RESULT -> FormulaResultPane(
                            result = result,
                            errorMessage = errorMessage,
                            showSteps = showSteps,
                            includeGraph = includeGraph,
                            isDark = isDark,
                            onTryAgain = { reset() },
                            onInsertToBoard = { solved ->
                                onInsertToBoard(solved, showSteps)
                                onDismiss()
                            }
                        )
                        FormulaSolverMode.PLACED -> {
                            val solved = result
                            if (solved != null) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    AiAddedToBoardBadge(isDark = isDark)
                                    Spacer(Modifier.height(12.dp))
                                    SolvedResultCard(
                                        result = solved,
                                        showSteps = showSteps,
                                        includeGraph = includeGraph,
                                        isDark = isDark
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AiPrimaryButton(
                                            text = stringResource(R.string.ai_add_another),
                                            useSparkleLogo = true,
                                            modifier = Modifier.weight(1.2f),
                                            onClick = { reset() }
                                        )
                                        AiSecondaryButton(
                                            text = stringResource(R.string.ai_done),
                                            isDark = isDark,
                                            modifier = Modifier.weight(0.8f),
                                            onClick = onDismiss
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun FormulaComposePane(
    inputMethod: FormulaInputMethod,
    onInputMethodChange: (FormulaInputMethod) -> Unit,
    typedText: String,
    onTypedTextChange: (String) -> Unit,
    recognizedText: String?,
    showSteps: Boolean,
    onShowStepsChange: (Boolean) -> Unit,
    includeGraph: Boolean,
    onIncludeGraphChange: (Boolean) -> Unit,
    canSubmit: Boolean,
    isDark: Boolean,
    onSolve: () -> Unit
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
        Text(stringResource(R.string.ai_fs_input_method), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF3F4F8))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            InputMethodTab(
                label = stringResource(R.string.ai_fs_write),
                icon = Icons.Default.Edit,
                selected = inputMethod == FormulaInputMethod.WRITE,
                isDark = isDark,
                modifier = Modifier.weight(1f),
                onClick = { onInputMethodChange(FormulaInputMethod.WRITE) }
            )
            InputMethodTab(
                label = stringResource(R.string.ai_fs_type),
                icon = Icons.Default.Keyboard,
                selected = inputMethod == FormulaInputMethod.TYPE,
                isDark = isDark,
                modifier = Modifier.weight(1f),
                onClick = { onInputMethodChange(FormulaInputMethod.TYPE) }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (inputMethod == FormulaInputMethod.TYPE) {
            Text(stringResource(R.string.ai_fs_equation), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = typedText,
                onValueChange = onTypedTextChange,
                placeholder = { Text("e.g. 2x^2 - 8 = 0") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                colors = boardFieldColors(isDark),
                modifier = Modifier.fillMaxWidth()
            )
        } else if (!recognizedText.isNullOrBlank()) {
            Text(stringResource(R.string.ai_fs_recognised), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(aiCardBg(isDark))
                    .border(1.dp, aiBorderColor(isDark), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    recognizedText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = aiTitleColor(isDark),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFDCFCE7))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "from handwriting",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF16A34A)
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.ai_fs_show), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiChoiceChip(stringResource(R.string.ai_fs_steps), showSteps, isDark) { onShowStepsChange(true) }
            AiChoiceChip(stringResource(R.string.ai_fs_answer_only), !showSteps, isDark) { onShowStepsChange(false) }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onIncludeGraphChange(!includeGraph) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.ai_fs_include_graph), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = aiTitleColor(isDark))
            AiGradientSwitch(checked = includeGraph, isDark = isDark)
        }
        Spacer(Modifier.height(16.dp))
        AiPrimaryButton(
            text = stringResource(R.string.ai_fs_solve),
            useSparkleLogo = true,
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth(),
            onClick = onSolve
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (inputMethod == FormulaInputMethod.WRITE) {
                "Write the equation on the pad — the AI reads it, then solves step by step."
            } else {
                "Type any math or chemistry equation to solve step by step."
            },
            fontSize = 11.sp,
            color = aiSubColor(isDark),
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun InputMethodTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgModifier = if (selected) Modifier.background(aiGradientBrush()) else Modifier
    val fg = if (selected) Color.White else aiTitleColor(isDark)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .then(bgModifier)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HandwritingPadPane(
    strokes: List<List<Offset>>,
    currentStroke: List<Offset>,
    isDark: Boolean,
    onCanvasSize: (Offset) -> Unit,
    onStrokeStart: (Offset) -> Unit,
    onStrokeDrag: (Offset) -> Unit,
    onStrokeEnd: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, aiBorderColor(isDark)),
        modifier = Modifier.fillMaxWidth().height(320.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            onStrokeStart(down.position)
                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!active.pressed) {
                                    active.consume()
                                    break
                                }
                                active.historical.forEach { onStrokeDrag(it.position) }
                                onStrokeDrag(active.position)
                                active.consume()
                            }
                            onStrokeEnd()
                        }
                    }
            ) {
                onCanvasSize(Offset(size.width, size.height))
                // Subtle notebook-ruled lines & vertical margin line
                val ruleColor = Color(0xFFF1F5F9)
                val step = 36.dp.toPx()
                var y = step
                while (y < size.height) {
                    drawLine(ruleColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
                val marginX = 40.dp.toPx()
                drawLine(Color(0xFFFEE2E2), Offset(marginX, 0f), Offset(marginX, size.height), strokeWidth = 1.2f)

                (strokes + listOf(currentStroke)).forEach { points ->
                    if (points.size < 2) return@forEach
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (point in points.drop(1)) lineTo(point.x, point.y)
                    }
                    drawPath(
                        path,
                        color = Color(0xFF0F172A),
                        style = DrawStroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            // Floating pen / undo / clear toolbar at bottom-left
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = aiPanelBg(isDark),
                border = BorderStroke(1.dp, aiBorderColor(isDark)),
                shadowElevation = 4.dp,
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(aiGradientBrush()),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Pen", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = strokes.isNotEmpty(), onClick = onUndo),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Undo,
                            contentDescription = "Undo",
                            tint = if (strokes.isNotEmpty()) aiTitleColor(isDark) else aiSubColor(isDark).copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = strokes.isNotEmpty(), onClick = onClear),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Clear",
                            tint = if (strokes.isNotEmpty()) Color(0xFFEF4444) else aiSubColor(isDark).copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            // Status pill at bottom-right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (strokes.isNotEmpty()) Color(0xFFDCFCE7) else Color(0xFFF1F5F9))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    if (strokes.isNotEmpty()) "• Ready to solve" else "• Draw your equation",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (strokes.isNotEmpty()) Color(0xFF16A34A) else Color(0xFF64748B)
                )
            }
        }
    }
}

@Composable
private fun FormulaResultPane(
    result: FormulaSolveResult?,
    errorMessage: String?,
    showSteps: Boolean,
    includeGraph: Boolean,
    isDark: Boolean,
    onTryAgain: () -> Unit,
    onInsertToBoard: (FormulaSolveResult) -> Unit
) {
    Column {
        when {
            errorMessage != null || result == null -> AiDashedPreviewBox(isDark = isDark) {
                AiErrorState(errorMessage ?: "No response from the server.", isDark, onRetry = onTryAgain)
            }
            result.status == FormulaSolverStatus.NEEDS_CLARIFICATION -> AiDashedPreviewBox(isDark = isDark) {
                AiErrorState(result.message ?: "Couldn't read this clearly. Try a clearer drawing.", isDark, onRetry = onTryAgain)
            }
            result.status == FormulaSolverStatus.UNSUPPORTED -> AiDashedPreviewBox(isDark = isDark) {
                AiErrorState(result.message ?: "This problem type isn't supported yet.", isDark, onRetry = onTryAgain)
            }
            else -> SolvedResultCard(
                result = result,
                showSteps = showSteps,
                includeGraph = includeGraph,
                isDark = isDark
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (result?.status == FormulaSolverStatus.SOLVED) {
                AiPrimaryButton(
                    text = "Insert on board",
                    useSparkleLogo = true,
                    modifier = Modifier.weight(1.25f),
                    onClick = { onInsertToBoard(result) }
                )
            }
            AiSecondaryButton(
                text = "Try Again",
                isDark = isDark,
                icon = Icons.Default.ArrowBack,
                modifier = Modifier.weight(0.95f),
                onClick = onTryAgain
            )
        }
    }
}

@Composable
private fun SolvedResultCard(
    result: FormulaSolveResult,
    showSteps: Boolean,
    includeGraph: Boolean,
    isDark: Boolean
) {
    val math = result.math
    val chemistry = result.chemistry
    val finalAnswer = math?.finalAnswer ?: chemistry?.finalAnswer
    val problemType = math?.problemType ?: chemistry?.problemType
    val graphSeries = math?.graph?.series.orEmpty()
    val hasGraph = includeGraph && math?.graph?.isGraphable == true && graphSeries.isNotEmpty()

    AiGradientTopCard(isDark = isDark) {
        Column(
            modifier = Modifier
                .heightIn(max = 310.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    "Solve  ${result.recognizedInput}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = aiTitleColor(isDark)
                )
                Spacer(Modifier.height(2.dp))
                val sub = buildString {
                    if (!problemType.isNullOrBlank()) append("$problemType · ")
                    append(if (showSteps) "step by step" else "answer only")
                    if (math?.solvedBy == "LLM") append(" · AI-solved")
                }
                Text(sub, fontSize = 11.5.sp, color = aiSubColor(isDark))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (showSteps && result.steps.isNotEmpty()) {
                        result.steps.forEach { step ->
                            StepRowCard(
                                order = step.order,
                                expression = step.expression,
                                explanation = step.explanation,
                                isDark = isDark
                            )
                        }
                    }
                    if (finalAnswer != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0xFF14532D).copy(alpha = 0.4f) else Color(0xFFECFDF5))
                                .border(1.dp, Color(0xFF16A34A).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("Answer", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF16A34A))
                            Spacer(Modifier.height(2.dp))
                            Text(
                                finalAnswer,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
                            )
                        }
                    }
                }
                if (hasGraph) {
                    Column(modifier = Modifier.weight(0.75f)) {
                        GraphPreview(graphSeries, isDark)
                    }
                }
            }

            val formulas = math?.formulas.orEmpty()
            if (formulas.isNotEmpty()) {
                Column {
                    Text("Formulas used", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                    formulas.forEach { f -> Text("• $f", fontSize = 12.sp, color = aiTitleColor(isDark)) }
                }
            }
            chemistry?.balancedEquation?.takeIf { it.isNotBlank() }?.let { balanced ->
                Column {
                    Text("Balanced equation", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = aiSubColor(isDark))
                    Text(balanced, fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = aiTitleColor(isDark))
                }
            }
            chemistry?.molarMass?.let { mass ->
                Text("Molar mass: ${"%.2f".format(mass)} g/mol", fontSize = 12.5.sp, color = aiTitleColor(isDark))
            }
            val notes = math?.notes ?: chemistry?.notes
            if (!notes.isNullOrBlank()) {
                Text(notes, fontSize = 12.sp, color = aiSubColor(isDark))
            }
        }
    }
}

@Composable
private fun StepRowCard(
    order: Int,
    expression: String?,
    explanation: String,
    isDark: Boolean
) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(aiGradientBrush()),
            contentAlignment = Alignment.Center
        ) {
            Text("$order", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (!expression.isNullOrBlank()) {
                Text(
                    expression,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = aiTitleColor(isDark)
                )
            }
            Text(
                explanation,
                fontSize = 11.5.sp,
                color = aiSubColor(isDark),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun GraphPreview(series: List<FormulaGraphSeries>, isDark: Boolean) {
    val palette = listOf(AiGradientStart, AiGradientEnd, Color(0xFF10B981))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = aiCardBg(isDark),
        border = BorderStroke(1.dp, aiBorderColor(isDark)),
        modifier = Modifier.fillMaxWidth().aspectRatio(1.15f)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val domainMin = series.minOf { it.domainMin }
            val domainMax = series.maxOf { it.domainMax }
            val rangeMin = series.minOf { it.rangeMin }
            val rangeMax = series.maxOf { it.rangeMax }
            val domainSpan = (domainMax - domainMin).takeIf { it > 0f } ?: 1f
            val rangeSpan = (rangeMax - rangeMin).takeIf { it > 0f } ?: 1f

            fun toCanvas(x: Float, y: Float): Offset {
                val px = ((x - domainMin) / domainSpan) * size.width
                val py = size.height - ((y - rangeMin) / rangeSpan) * size.height
                return Offset(px, py)
            }

            if (domainMin <= 0f && domainMax >= 0f) {
                val x0 = toCanvas(0f, rangeMin).x
                drawLine(Color(0xFFCBD5E1), Offset(x0, 0f), Offset(x0, size.height), strokeWidth = 1.5f)
            }
            if (rangeMin <= 0f && rangeMax >= 0f) {
                val y0 = toCanvas(domainMin, 0f).y
                drawLine(Color(0xFFCBD5E1), Offset(0f, y0), Offset(size.width, y0), strokeWidth = 1.5f)
            }

            series.forEachIndexed { index, curve ->
                val color = palette[index % palette.size]
                var path: Path? = null
                curve.points.forEach { point ->
                    val y = point.y
                    if (y == null) {
                        path = null
                    } else {
                        val canvasPoint = toCanvas(point.x, y)
                        val current = path
                        if (current == null) {
                            path = Path().apply { moveTo(canvasPoint.x, canvasPoint.y) }
                        } else {
                            current.lineTo(canvasPoint.x, canvasPoint.y)
                        }
                        path?.let { drawPath(it, color = color, style = DrawStroke(width = 3f, cap = StrokeCap.Round)) }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    Row {
        series.forEachIndexed { index, curve ->
            Text(
                curve.label,
                color = palette[index % palette.size],
                fontSize = 10.5.sp,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}

/** Renders the drawn strokes onto a white-background PNG for the OCR/solve call. */
private fun renderStrokesToPng(strokes: List<List<Offset>>, width: Int, height: Int): ByteArray {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = PlatformCanvas(bitmap)
    canvas.drawColor(PlatformColor.WHITE)
    val paint = PlatformPaint(PlatformPaint.ANTI_ALIAS_FLAG).apply {
        color = PlatformColor.BLACK
        style = PlatformPaint.Style.STROKE
        strokeWidth = 7f
        strokeCap = PlatformPaint.Cap.ROUND
        strokeJoin = PlatformPaint.Join.ROUND
    }
    strokes.forEach { points ->
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            canvas.drawLine(a.x, a.y, b.x, b.y, paint)
        }
    }
    val output = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
    bitmap.recycle()
    return output.toByteArray()
}
