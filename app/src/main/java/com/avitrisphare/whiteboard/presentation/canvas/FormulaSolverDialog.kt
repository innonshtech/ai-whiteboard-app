package com.avitrisphare.whiteboard.presentation.canvas

import android.graphics.Bitmap
import android.graphics.Canvas as PlatformCanvas
import android.graphics.Color as PlatformColor
import android.graphics.Paint as PlatformPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.FormulaGraphSeries
import com.avitrisphare.whiteboard.data.remote.FormulaSolveResult
import com.avitrisphare.whiteboard.data.remote.FormulaSolverStatus
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.launch

private enum class FormulaSolverMode { DRAWING, LOADING, RESULT }

/**
 * A separate "Formula Solver" tool: draw a math or chemistry problem on a blank sheet, submit it,
 * and see a full worked solution with numbered steps — backed by POST /api/v1/formula-solver/solve.
 * Self-contained: the drawing here is local to this dialog, not placed on the whiteboard unless
 * the user taps "Insert to Board".
 */
@Composable
fun FormulaSolverDialog(
    viewModel: CanvasViewModel,
    onDismiss: () -> Unit,
    onInsertToBoard: (FormulaSolveResult) -> Unit
) {
    var mode by remember { mutableStateOf(FormulaSolverMode.DRAWING) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(Offset(1f, 1f)) }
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

    fun submit() {
        if (strokes.isEmpty()) return
        mode = FormulaSolverMode.LOADING
        errorMessage = null
        scope.launch {
            val bytes = renderStrokesToPng(strokes, canvasSize.x.toInt().coerceAtLeast(1), canvasSize.y.toInt().coerceAtLeast(1))
            when (val response = viewModel.solveFormula(text = null, imageBytes = bytes)) {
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
        Surface(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0F172A),
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Functions, contentDescription = null, tint = Color(0xFF818CF8))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Formula Solver", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "Draw an equation or formula, then submit for a full solution",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF94A3B8))
                    }
                }
                Spacer(Modifier.height(12.dp))

                when (mode) {
                    FormulaSolverMode.DRAWING -> DrawingPane(
                        strokes = strokes,
                        currentStroke = currentStroke,
                        onCanvasSize = { canvasSize = it },
                        onStrokeStart = { currentStroke = listOf(it) },
                        onStrokeDrag = { currentStroke = currentStroke + it },
                        onStrokeEnd = {
                            if (currentStroke.size > 1) strokes.add(currentStroke)
                            currentStroke = emptyList()
                        },
                        onClear = { strokes.clear(); currentStroke = emptyList() },
                        onSubmit = { submit() }
                    )
                    FormulaSolverMode.LOADING -> LoadingPane()
                    FormulaSolverMode.RESULT -> ResultPane(
                        result = result,
                        errorMessage = errorMessage,
                        onTryAgain = { reset() },
                        onInsertToBoard = { r -> onInsertToBoard(r); onDismiss() }
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawingPane(
    strokes: List<List<Offset>>,
    currentStroke: List<Offset>,
    onCanvasSize: (Offset) -> Unit,
    onStrokeStart: (Offset) -> Unit,
    onStrokeDrag: (Offset) -> Unit,
    onStrokeEnd: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = Color.White
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onStrokeStart(it) },
                            onDragEnd = { onStrokeEnd() },
                            onDragCancel = { onStrokeEnd() }
                        ) { change, _ ->
                            onStrokeDrag(change.position)
                        }
                    }
            ) {
                onCanvasSize(Offset(size.width, size.height))
                (strokes + listOf(currentStroke)).forEach { points ->
                    if (points.size < 2) return@forEach
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (point in points.drop(1)) lineTo(point.x, point.y)
                    }
                    drawPath(
                        path,
                        color = Color(0xFF0F172A),
                        style = DrawStroke(width = 7f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) {
                Text("Clear")
            }
            Button(
                onClick = onSubmit,
                enabled = strokes.isNotEmpty(),
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.height(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Submit")
            }
        }
    }
}

@Composable
private fun LoadingPane() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFF818CF8))
            Spacer(Modifier.height(16.dp))
            Text("Reading and solving…", color = Color(0xFFCBD5E1), fontSize = 14.sp)
        }
    }
}

@Composable
private fun ResultPane(
    result: FormulaSolveResult?,
    errorMessage: String?,
    onTryAgain: () -> Unit,
    onInsertToBoard: (FormulaSolveResult) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (errorMessage != null || result == null) {
                StatusBanner(
                    title = "Couldn't solve this",
                    message = errorMessage ?: "No response from the server.",
                    color = Color(0xFFEF4444)
                )
            } else when (result.status) {
                FormulaSolverStatus.NEEDS_CLARIFICATION -> StatusBanner(
                    title = "Couldn't read this clearly",
                    message = result.message ?: "Try a clearer or larger drawing.",
                    color = Color(0xFFF59E0B)
                )
                FormulaSolverStatus.UNSUPPORTED -> StatusBanner(
                    title = "Not supported",
                    message = result.message ?: "This problem type isn't supported yet.",
                    color = Color(0xFFF59E0B)
                )
                FormulaSolverStatus.SOLVED -> SolvedResultBody(result)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onTryAgain, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.height(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Try Again")
            }
            if (result?.status == FormulaSolverStatus.SOLVED) {
                Button(
                    onClick = { onInsertToBoard(result) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.height(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Insert to Board")
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(title: String, message: String, color: Color) {
    Surface(shape = RoundedCornerShape(12.dp), color = color.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(message, color = Color(0xFFE2E8F0), fontSize = 13.sp)
        }
    }
}

@Composable
private fun SolvedResultBody(result: FormulaSolveResult) {
    Text("Recognized", color = Color(0xFF94A3B8), fontSize = 11.sp)
    Text(result.recognizedInput, color = Color.White, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 15.sp)
    Spacer(Modifier.height(12.dp))

    val math = result.math
    val chemistry = result.chemistry
    val finalAnswer = math?.finalAnswer ?: chemistry?.finalAnswer
    val problemType = math?.problemType ?: chemistry?.problemType
    if (finalAnswer != null) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1E293B), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (problemType != null) {
                        Text(problemType, color = Color(0xFF818CF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (math?.solvedBy == "LLM") {
                        Spacer(Modifier.width(8.dp))
                        Text("· AI-solved, double-check", color = Color(0xFFF59E0B), fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Answer", color = Color(0xFF94A3B8), fontSize = 11.sp)
                Text(finalAnswer, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    if (result.steps.isNotEmpty()) {
        Text("Steps", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        result.steps.forEach { step -> ExpandableStepRow(order = step.order, expression = step.expression, explanation = step.explanation) }
        Spacer(Modifier.height(10.dp))
    }

    val formulas = math?.formulas.orEmpty()
    if (formulas.isNotEmpty()) {
        Text("Formulas used", color = Color(0xFF94A3B8), fontSize = 11.sp)
        formulas.forEach { f -> Text("• $f", color = Color(0xFFCBD5E1), fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp)) }
        Spacer(Modifier.height(10.dp))
    }

    val notes = math?.notes ?: chemistry?.notes
    if (!notes.isNullOrBlank()) {
        Text("Notes", color = Color(0xFF94A3B8), fontSize = 11.sp)
        Text(notes, color = Color(0xFFCBD5E1), fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
    }

    val graphSeries = math?.graph?.series.orEmpty()
    if (math?.graph?.isGraphable == true && graphSeries.isNotEmpty()) {
        Text("Graph", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        GraphPreview(graphSeries)
    }
}

@Composable
private fun ExpandableStepRow(order: Int, expression: String?, explanation: String) {
    var expanded by remember { mutableStateOf(true) }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1E293B),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(50), color = Color(0xFF4F46E5)) {
                    Text(
                        "$order",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                if (!expression.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        expression,
                        color = Color(0xFFA5B4FC),
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                }
            }
            if (expanded) {
                Spacer(Modifier.height(6.dp))
                Text(explanation, color = Color(0xFFE2E8F0), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun GraphPreview(series: List<FormulaGraphSeries>) {
    val palette = listOf(Color(0xFF4F46E5), Color(0xFFF59E0B), Color(0xFF10B981))
    Surface(shape = RoundedCornerShape(12.dp), color = Color.White, modifier = Modifier.fillMaxWidth().aspectRatio(1.4f)) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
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

            // Axes (x = 0, y = 0) when they fall inside the plotted range.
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
                fontSize = 11.sp,
                modifier = Modifier.padding(end = 12.dp)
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
