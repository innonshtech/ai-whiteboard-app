package com.avitrisphare.whiteboard.presentation.canvas

import androidx.compose.material.icons.filled.Draw
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.window.DialogProperties
import com.avitrisphare.whiteboard.core.theme.BrandOrange
import com.avitrisphare.whiteboard.domain.model.TextStrokeConfig
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.util.Locale
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.net.Uri
import android.view.MotionEvent
import com.avitrisphare.whiteboard.presentation.common.TopToast
import com.avitrisphare.whiteboard.presentation.common.TopToast as Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Language
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.core.localization.AppLanguage
import com.avitrisphare.whiteboard.presentation.common.LanguageSelectionDialog
import com.avitrisphare.whiteboard.presentation.common.UsageQuotaAiGate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Videocam
import com.avitrisphare.whiteboard.presentation.live.LiveClassPanel
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import com.avitrisphare.whiteboard.presentation.canvas.utility.CalculatorFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.utility.CalculatorUiState
import com.avitrisphare.whiteboard.presentation.canvas.utility.PeriodicTableFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.utility.PeriodicTableUiState
import com.avitrisphare.whiteboard.presentation.canvas.activelearning.CrosswordFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.activelearning.FlashCardsFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.activelearning.QuizLeaderboardFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.activelearning.SpinWheelFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.activelearning.WordSearchFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.utility.StopwatchFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.utility.StopwatchUiState
import com.avitrisphare.whiteboard.presentation.canvas.utility.TimerFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.utility.TimerUiState
import com.avitrisphare.whiteboard.presentation.canvas.utility.UtilityToolKind
import com.avitrisphare.whiteboard.presentation.canvas.utility.TranslatorUiState
import com.avitrisphare.whiteboard.presentation.canvas.utility.QuickTranslatePopoverState
import com.avitrisphare.whiteboard.presentation.canvas.translation.IndianLanguage
import com.avitrisphare.whiteboard.presentation.canvas.translation.OnDeviceTranslatorEngine
import com.avitrisphare.whiteboard.presentation.canvas.translation.QuickTranslatePopover
import com.avitrisphare.whiteboard.presentation.canvas.translation.TranslatorFloatingPanel
import com.avitrisphare.whiteboard.presentation.canvas.export.ExportLessonDialog
import com.avitrisphare.whiteboard.presentation.canvas.export.ExportFormat
import com.avitrisphare.whiteboard.presentation.canvas.export.ExportDestination
import com.avitrisphare.whiteboard.presentation.canvas.export.ExportResult
import com.avitrisphare.whiteboard.presentation.threed.PlacedThreeDWidget
import com.avitrisphare.whiteboard.presentation.threed.ThreeDLibraryDialog
import com.avitrisphare.whiteboard.presentation.threed.ThreeDModelWidget
import com.avitrisphare.whiteboard.presentation.virtuallab.VirtualLabHostScreen
import com.avitrisphare.whiteboard.presentation.virtuallab.VirtualLabLibraryDialog
import com.avitrisphare.whiteboard.presentation.canvas.export.WhiteboardExportManager
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.atan2
import kotlin.math.hypot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.runtime.CompositionLocalProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.avitrisphare.whiteboard.core.theme.LocalAvitriSphareColors
import com.avitrisphare.whiteboard.domain.model.CanvasBackground
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private class EraserSession {
    var active: Boolean = false
    var changed: Boolean = false
    var strokes: List<Stroke> = emptyList()
    var cursor: Offset? = null
    var targetSelectedIds: MutableSet<String> = mutableSetOf()
}

@OptIn(ExperimentalComposeUiApi::class)
private fun androidx.compose.ui.input.pointer.PointerInputChange.pastPositions(): List<Offset> {
    return historical.map { it.position }
}

fun List<Offset>.toSmoothedPath(): Path {
    val path = Stroke.createSmoothedPath(this)
    if (size >= 2) path.close()
    return path
}

fun List<Offset>.toOpenSmoothedPath(): Path {
    return Stroke.createSmoothedPath(this)
}

private class PointerInkTrack(
    val id: Long,
    val isStylus: Boolean,
    var color: Int,
    var baseWidth: Float,
    var strokeType: StrokeType,
    var isHighlighter: Boolean,
    var tipResolved: Boolean = true,
    initialWorld: Offset,
    initialPressure: Float
) {
    val points = ArrayList<Offset>(256)
    val pressures = ArrayList<Float>(256)
    val strokeId: String = java.util.UUID.randomUUID().toString()

    init {
        points.add(initialWorld)
        pressures.add(initialPressure)
    }

    fun addPoint(world: Offset, pressure: Float, gap: Float) {
        val last = points.lastOrNull()
        if (last != null) {
            val dx = world.x - last.x
            val dy = world.y - last.y
            if (dx * dx + dy * dy < gap * gap) return
        }
        points.add(world)
        pressures.add(pressure)
    }

    fun toStroke(): Stroke {
        val width = if (isStylus && pressures.isNotEmpty()) {
            stylusPressureWidth(baseWidth, pressures.last())
        } else {
            baseWidth
        }
        return Stroke(
            id = strokeId,
            points = ArrayList(points),
            pointPressures = ArrayList(pressures),
            colorValue = color,
            strokeWidth = width,
            strokeType = strokeType,
            isHighlighter = isHighlighter
        )
    }

    fun toFinalStroke(): Stroke {
        val width = if (isStylus && pressures.isNotEmpty()) {
            stylusPressureWidth(baseWidth, pressures.average().toFloat())
        } else {
            baseWidth
        }
        return Stroke(
            id = strokeId,
            points = ArrayList(points),
            pointPressures = ArrayList(pressures),
            colorValue = color,
            strokeWidth = width,
            strokeType = strokeType,
            isHighlighter = isHighlighter
        )
    }
}


private fun decodeMediaBitmap(context: Context, uriString: String, maxDim: Int = 2048): android.graphics.Bitmap? {
    return BitmapCache.decodeSampledBitmap(context, uriString, maxDim)
}

private fun DrawScope.drawCenteredNodeText(
    text: String,
    cx: Float,
    cy: Float,
    fillColor: Int,
    strokeW: Float,
    maxWidth: Float = 140f,
    maxHeight: Float = 50f
) {
    if (text.isEmpty()) return
    drawContext.canvas.nativeCanvas.apply {
        val r = (fillColor shr 16) and 0xFF
        val g = (fillColor shr 8) and 0xFF
        val b = fillColor and 0xFF
        val isLight = fillColor == 0 || (0.299f * r + 0.587f * g + 0.114f * b) > 130f
        val resolvedColor = if (isLight) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()

        val rawParagraphs = text.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        val lineCount = maxOf(rawParagraphs.size, 1)

        val maxLen = rawParagraphs.maxOfOrNull { it.length }?.coerceAtLeast(1) ?: 1
        val hTarget = ((maxHeight * 0.75f) / lineCount).coerceAtLeast(6f)
        val wTarget = if (text.isNotBlank()) ((maxWidth * 0.90f) / (maxLen * 0.55f)).coerceAtLeast(6f) else hTarget
        val maxBoxAllowedSize = maxOf(40f, minOf(maxWidth, maxHeight) * 0.45f)
        val baseSize = minOf(hTarget, wTarget).coerceIn(6f, maxBoxAllowedSize)

        val tPaint = Paint().apply {
            color = resolvedColor
            textSize = baseSize
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        fun wrapTextForSize(size: Float): List<String> {
            tPaint.textSize = size
            val wrappedLines = mutableListOf<String>()
            for (para in rawParagraphs) {
                if (para.isEmpty()) {
                    wrappedLines.add("")
                    continue
                }
                val words = para.split(" ")
                var currentLine = ""
                for (word in words) {
                    val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                    if (tPaint.measureText(testLine) <= maxWidth) {
                        currentLine = testLine
                    } else {
                        if (currentLine.isNotEmpty()) {
                            wrappedLines.add(currentLine)
                            currentLine = ""
                        }
                        if (tPaint.measureText(word) > maxWidth) {
                            var chunk = ""
                            for (char in word) {
                                if (tPaint.measureText(chunk + char) <= maxWidth) {
                                    chunk += char
                                } else {
                                    if (chunk.isNotEmpty()) wrappedLines.add(chunk)
                                    chunk = char.toString()
                                }
                            }
                            currentLine = chunk
                        } else {
                            currentLine = word
                        }
                    }
                }
                if (currentLine.isNotEmpty()) wrappedLines.add(currentLine)
            }
            return if (wrappedLines.isEmpty()) listOf("") else wrappedLines
        }

        var candidateSize = baseSize
        var lines = wrapTextForSize(candidateSize)
        var totalH = lines.size * candidateSize * 1.25f

        val minAllowed = 6f
        while (candidateSize > minAllowed && (totalH > maxHeight || lines.any { tPaint.measureText(it) > maxWidth })) {
            candidateSize -= 0.5f
            lines = wrapTextForSize(candidateSize)
            totalH = lines.size * candidateSize * 1.25f
        }

        tPaint.textSize = candidateSize
        val lineH = candidateSize * 1.25f
        val startY = cy - ((lines.size - 1) * lineH) / 2f + (candidateSize * 0.35f)
        lines.forEachIndexed { i, line ->
            val toDraw = if (candidateSize <= minAllowed && tPaint.measureText(line) > maxWidth) {
                var truncated = line
                while (truncated.isNotEmpty() && tPaint.measureText("$truncated...") > maxWidth) {
                    truncated = truncated.dropLast(1)
                }
                if (truncated.isNotEmpty()) "$truncated..." else line
            } else {
                line
            }
            drawText(toDraw, cx, startY + i * lineH, tPaint)
        }
    }
}

private fun DrawScope.drawShapeFittedImage(
    stroke: Stroke,
    bounds: Rect,
    bmp: android.graphics.Bitmap,
    safeScale: Float
) {
    val pad = 4f / safeScale
    val left = bounds.left + pad
    val top = bounds.top + pad
    val right = bounds.right - pad
    val bottom = bounds.bottom - pad
    val width = right - left
    val height = bottom - top
    if (width <= 0f || height <= 0f) return

    val native = drawContext.canvas.nativeCanvas
    native.save()

    val clipPath = android.graphics.Path()
    when (stroke.strokeType) {
        StrokeType.CIRCLE, StrokeType.ELLIPSE -> {
            clipPath.addOval(left, top, right, bottom, android.graphics.Path.Direction.CW)
        }
        StrokeType.SQUARE, StrokeType.RECTANGLE -> {
            clipPath.addRect(left, top, right, bottom, android.graphics.Path.Direction.CW)
        }
        StrokeType.ROUND_RECT, StrokeType.ROUNDED_RECTANGLE -> {
            val r = (if (stroke.cornerRadius > 0f) stroke.cornerRadius else 16f) / safeScale
            clipPath.addRoundRect(left, top, right, bottom, r, r, android.graphics.Path.Direction.CW)
        }
        StrokeType.DIAMOND -> {
            val midX = (left + right) / 2f
            val midY = (top + bottom) / 2f
            clipPath.moveTo(midX, top)
            clipPath.lineTo(right, midY)
            clipPath.lineTo(midX, bottom)
            clipPath.lineTo(left, midY)
            clipPath.close()
        }
        StrokeType.TRIANGLE -> {
            val midX = (left + right) / 2f
            clipPath.moveTo(midX, top)
            clipPath.lineTo(right, bottom)
            clipPath.lineTo(left, bottom)
            clipPath.close()
        }
        StrokeType.HEXAGON -> {
            val w = width
            val h = height
            clipPath.moveTo(left + w * 0.25f, top)
            clipPath.lineTo(left + w * 0.75f, top)
            clipPath.lineTo(right, top + h * 0.5f)
            clipPath.lineTo(left + w * 0.75f, bottom)
            clipPath.lineTo(left + w * 0.25f, bottom)
            clipPath.lineTo(left, top + h * 0.5f)
            clipPath.close()
        }
        else -> {
            clipPath.addRect(left, top, right, bottom, android.graphics.Path.Direction.CW)
        }
    }
    native.clipPath(clipPath)

    val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
    val boxRatio = width / height.coerceAtLeast(1f)
    val destRect = if (boxRatio > bmpRatio) {
        val targetW = height * bmpRatio
        val targetLeft = left + (width - targetW) / 2f
        android.graphics.Rect(targetLeft.toInt(), top.toInt(), (targetLeft + targetW).toInt(), bottom.toInt())
    } else {
        val targetH = width / bmpRatio
        val targetTop = top + (height - targetH) / 2f
        android.graphics.Rect(left.toInt(), targetTop.toInt(), right.toInt(), (targetTop + targetH).toInt())
    }

    val paint = Paint().apply {
        isAntiAlias = true
        isFilterBitmap = true
    }
    native.drawBitmap(bmp, null, destRect, paint)
    native.restore()
}

/**
 * Renders AI Teacher content placed inside a FRAME stroke. Lines use a small markdown-like
 * convention written by CanvasViewModel's placeXOnBoard helpers: "# " title, "## " section
 * heading, "- " bullet, "* " emphasized/correct line, anything else is body text.
 */
private fun drawFrameRichContent(canvas: android.graphics.Canvas, text: String, left: Float, top: Float, width: Float, height: Float) {
    val paddingPx = 20f
    val contentWidth = (width - paddingPx * 2).toInt().coerceAtLeast(60)
    val save = canvas.save()
    canvas.clipRect(left, top, left + width, top + height)
    var cursorY = top + paddingPx

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF2E2466.toInt()
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF17181F.toInt()
        textSize = 16f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4B5563.toInt()
        textSize = 15f
        typeface = Typeface.DEFAULT
    }
    val emphasisPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF16A34A.toInt()
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF26A1B.toInt() }

    fun layoutOf(line: String, paint: TextPaint, boxWidth: Int): StaticLayout =
        StaticLayout.Builder.obtain(line, 0, line.length, paint, boxWidth.coerceAtLeast(30))
            .setLineSpacing(2f, 1.05f)
            .build()

    for (rawLine in text.split("\n")) {
        if (cursorY > top + height - paddingPx) break
        val line = rawLine.trimEnd()
        when {
            line.isBlank() -> cursorY += 8f
            line.startsWith("# ") -> {
                val layout = layoutOf(line.removePrefix("# "), titlePaint, contentWidth)
                canvas.save(); canvas.translate(left + paddingPx, cursorY); layout.draw(canvas); canvas.restore()
                cursorY += layout.height + 12f
            }
            line.startsWith("## ") -> {
                cursorY += 6f
                val layout = layoutOf(line.removePrefix("## "), headingPaint, contentWidth)
                canvas.save(); canvas.translate(left + paddingPx, cursorY); layout.draw(canvas); canvas.restore()
                cursorY += layout.height + 4f
            }
            line.startsWith("- ") || line.startsWith("* ") -> {
                val isEmphasis = line.startsWith("* ")
                val bodyText = line.removePrefix(if (isEmphasis) "* " else "- ")
                val indent = 16f
                val boxWidth = (contentWidth - indent).toInt()
                if (isEmphasis) {
                    val layout = layoutOf(bodyText, emphasisPaint, boxWidth)
                    canvas.save(); canvas.translate(left + paddingPx, cursorY); layout.draw(canvas); canvas.restore()
                    cursorY += layout.height + 6f
                } else {
                    canvas.drawCircle(left + paddingPx + 3f, cursorY + 9f, 3f, dotPaint)
                    val layout = layoutOf(bodyText, bodyPaint, boxWidth)
                    canvas.save(); canvas.translate(left + paddingPx + indent, cursorY); layout.draw(canvas); canvas.restore()
                    cursorY += layout.height + 6f
                }
            }
            else -> {
                val layout = layoutOf(line, bodyPaint, contentWidth)
                canvas.save(); canvas.translate(left + paddingPx, cursorY); layout.draw(canvas); canvas.restore()
                cursorY += layout.height + 6f
            }
        }
    }
    canvas.restoreToCount(save)
}

fun DrawScope.renderStroke(
    context: Context,
    stroke: Stroke,
    currentScale: Float = 1f,
    isSelected: Boolean = false,
    editingTextId: String? = null
) {
    val pointsList = stroke.points
    if (pointsList.isEmpty()) return
    val safeScale = if (currentScale <= 0f) 1f else currentScale
    val baseWidth = if (stroke.isHighlighter) stroke.strokeWidth * 3f else stroke.strokeWidth
    val strokeWidth = (baseWidth / safeScale).coerceAtLeast(1f / safeScale)
    val opacity = stroke.opacity.coerceIn(0.05f, 1f)
    val strokeColor = if (stroke.isHighlighter) {
        Color(stroke.colorValue).copy(alpha = 0.4f * opacity)
    } else {
        val baseColor = Color(stroke.colorValue)
        baseColor.copy(alpha = (baseColor.alpha * opacity).coerceIn(0f, 1f))
    }

    if (renderExtendedShape(stroke, safeScale, strokeColor, strokeWidth)) {
        if (stroke.imageUri.isNotBlank()) {
            val bmp = decodeMediaBitmap(context, stroke.imageUri)
            if (bmp != null) {
                drawShapeFittedImage(stroke, shapeBoundingBox(pointsList), bmp, safeScale)
            }
        }
        if (stroke.text.isNotEmpty()) {
            val b = shapeBoundingBox(pointsList)
            drawCenteredNodeText(stroke.text, b.left + b.width / 2f, b.top + b.height / 2f, stroke.fillColor, stroke.strokeWidth, b.width - 20f, b.height - 16f)
        }
        if (stroke.stickerKind.contains(":locked")) {
            val b = strokeSelectionBounds(stroke)
            val lockR = 11f / safeScale
            val lockCenter = Offset(b.left + lockR + 4f / safeScale, b.top + lockR + 4f / safeScale)
            drawCircle(color = Color(0xFFD97706), radius = lockR, center = lockCenter)
            drawCircle(color = Color.White, radius = lockR, center = lockCenter, style = DrawStroke(1.5f / safeScale))
            drawContext.canvas.nativeCanvas.apply {
                val p = Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 12f / safeScale
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                drawText("­ƒöÆ", lockCenter.x, lockCenter.y + 4f / safeScale, p)
            }
        }
        return
    }

    when (stroke.strokeType) {
        StrokeType.CIRCLE, StrokeType.ELLIPSE -> {
            if (pointsList.size >= 2) {
                val p1 = pointsList.first()
                val p2 = pointsList.last()
                val left = minOf(p1.x, p2.x)
                val top = minOf(p1.y, p2.y)
                val width = kotlin.math.abs(p2.x - p1.x)
                val height = kotlin.math.abs(p2.y - p1.y)
                if (stroke.fillColor != 0) {
                    drawOval(
                        color = Color(stroke.fillColor),
                        topLeft = Offset(left, top),
                        size = Size(width, height)
                    )
                }
                drawOval(
                    color = strokeColor,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = DrawStroke(width = strokeWidth)
                )
                if (stroke.imageUri.isNotBlank()) {
                    val bmp = decodeMediaBitmap(context, stroke.imageUri)
                    if (bmp != null) {
                        drawShapeFittedImage(stroke, Rect(left, top, left + width, top + height), bmp, safeScale)
                    }
                }
                if (stroke.text.isNotEmpty()) {
                    drawCenteredNodeText(stroke.text, left + width / 2f, top + height / 2f, stroke.fillColor, stroke.strokeWidth, width - 20f, height - 16f)
                }
            }
        }
        StrokeType.RECTANGLE, StrokeType.SQUARE -> {
            if (pointsList.size >= 2) {
                val p1 = pointsList.first()
                val p2 = pointsList.last()
                val left = minOf(p1.x, p2.x)
                val top = minOf(p1.y, p2.y)
                val rawWidth = kotlin.math.abs(p2.x - p1.x)
                val rawHeight = kotlin.math.abs(p2.y - p1.y)
                val width = if (stroke.strokeType == StrokeType.SQUARE) minOf(rawWidth, rawHeight) else rawWidth
                val height = if (stroke.strokeType == StrokeType.SQUARE) minOf(rawWidth, rawHeight) else rawHeight
                if (stroke.fillColor != 0) {
                    drawRect(
                        color = Color(stroke.fillColor),
                        topLeft = Offset(left, top),
                        size = Size(width, height)
                    )
                }
                drawRect(
                    color = strokeColor,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = DrawStroke(width = strokeWidth, cap = StrokeCap.Square, join = StrokeJoin.Miter)
                )
                if (stroke.imageUri.isNotBlank()) {
                    val bmp = decodeMediaBitmap(context, stroke.imageUri)
                    if (bmp != null) {
                        drawShapeFittedImage(stroke, Rect(left, top, left + width, top + height), bmp, safeScale)
                    }
                }
                if (stroke.text.isNotEmpty()) {
                    drawCenteredNodeText(stroke.text, left + width / 2f, top + height / 2f, stroke.fillColor, stroke.strokeWidth, width - 20f, height - 16f)
                }
            }
        }
        StrokeType.DIAMOND -> {
            if (pointsList.size >= 2) {
                val p1 = pointsList.first()
                val p2 = pointsList.last()
                val left = minOf(p1.x, p2.x)
                val right = maxOf(p1.x, p2.x)
                val top = minOf(p1.y, p2.y)
                val bottom = maxOf(p1.y, p2.y)
                val midX = (left + right) / 2f
                val midY = (top + bottom) / 2f

                val diamondPath = Path().apply {
                    moveTo(midX, top)
                    lineTo(right, midY)
                    lineTo(midX, bottom)
                    lineTo(left, midY)
                    close()
                }
                if (stroke.fillColor != 0) {
                    drawPath(path = diamondPath, color = Color(stroke.fillColor))
                }
                drawPath(
                    path = diamondPath,
                    color = strokeColor,
                    style = DrawStroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                if (stroke.imageUri.isNotBlank()) {
                    val bmp = decodeMediaBitmap(context, stroke.imageUri)
                    if (bmp != null) {
                        drawShapeFittedImage(stroke, Rect(left, top, right, bottom), bmp, safeScale)
                    }
                }
                if (stroke.text.isNotEmpty()) {
                    drawCenteredNodeText(stroke.text, midX, midY, stroke.fillColor, stroke.strokeWidth, (right - left) * 0.7f, (bottom - top) * 0.7f)
                }
            }
        }
        StrokeType.FRAME -> {
            if (pointsList.size >= 2) {
                val p1 = pointsList.first()
                val p2 = pointsList.last()
                val left = minOf(p1.x, p2.x)
                val top = minOf(p1.y, p2.y)
                val width = kotlin.math.abs(p2.x - p1.x)
                val height = kotlin.math.abs(p2.y - p1.y)

                drawRect(
                    color = if (stroke.text.isNotBlank()) Color.White else Color(0x0C000000),
                    topLeft = Offset(left, top),
                    size = Size(width, height)
                )
                drawRect(
                    color = if (stroke.text.isNotBlank()) Color(0xFFD1D5DB) else Color(0xFF6B7280),
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = if (stroke.text.isNotBlank()) {
                        DrawStroke(width = 1.5f / safeScale)
                    } else {
                        DrawStroke(
                            width = 1.5f / safeScale,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f / safeScale, 6f / safeScale))
                        )
                    }
                )
                if (stroke.text.isNotBlank()) {
                    drawFrameRichContent(drawContext.canvas.nativeCanvas, stroke.text, left, top, width, height)
                } else {
                    drawContext.canvas.nativeCanvas.apply {
                        val paint = Paint().apply {
                            color = 0xFF9CA3AF.toInt()
                            textSize = 14f
                            isAntiAlias = true
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        drawText("Frame", left, top - 8f, paint)
                    }
                }
            }
        }
        StrokeType.TRIANGLE -> {
            val triPoints = getTriangleVertices(stroke)
            if (triPoints.size >= 3) {
                val triangle = Path().apply {
                    moveTo(triPoints[0].x, triPoints[0].y)
                    lineTo(triPoints[1].x, triPoints[1].y)
                    lineTo(triPoints[2].x, triPoints[2].y)
                    close()
                }
                if (stroke.fillColor != 0) {
                    val fc = Color(stroke.fillColor)
                    drawPath(triangle, fc.copy(alpha = (fc.alpha * opacity).coerceIn(0f, 1f)))
                }
                drawPath(triangle, strokeColor, style = DrawStroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        StrokeType.STAR -> {
            if (pointsList.size >= 2) {
                val star = regularStarPath(pointsList.first(), pointsList.last())
                if (stroke.fillColor != 0) {
                    val fc = Color(stroke.fillColor)
                    drawPath(star, fc.copy(alpha = (fc.alpha * opacity).coerceIn(0f, 1f)))
                }
                drawPath(star, strokeColor, style = DrawStroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        StrokeType.LINE -> {
            if (pointsList.size >= 2) {
                if (pointsList.size == 2) {
                    drawLine(
                        color = strokeColor,
                        start = pointsList.first(),
                        end = pointsList.last(),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawPath(
                        path = stroke.cachedPath,
                        color = strokeColor,
                        style = DrawStroke(
                            width = strokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
        StrokeType.ARROW -> {
            if (pointsList.size >= 2) {
                val start = pointsList.first()
                val end = pointsList.last()
                drawLine(
                    color = strokeColor,
                    start = start,
                    end = end,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                val headLength = (20f / safeScale).coerceAtLeast(10f / safeScale)
                val arrowAngle = Math.PI / 6.0

                val arrowP1 = Offset(
                    (end.x - headLength * cos(angle - arrowAngle)).toFloat(),
                    (end.y - headLength * sin(angle - arrowAngle)).toFloat()
                )
                val arrowP2 = Offset(
                    (end.x - headLength * cos(angle + arrowAngle)).toFloat(),
                    (end.y - headLength * sin(angle + arrowAngle)).toFloat()
                )

                val headPath = Path().apply {
                    moveTo(arrowP1.x, arrowP1.y)
                    lineTo(end.x, end.y)
                    lineTo(arrowP2.x, arrowP2.y)
                }
                drawPath(
                    path = headPath,
                    color = strokeColor,
                    style = DrawStroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
        StrokeType.HEXAGON -> {
            if (pointsList.size >= 2) {
                drawHexagon(strokeColor, pointsList.first(), pointsList.last(), strokeWidth)
            }
        }
        StrokeType.ROUND_RECT, StrokeType.ROUNDED_RECTANGLE -> {
            if (pointsList.size >= 2) {
                val p1 = pointsList.first()
                val p2 = pointsList.last()
                val left = minOf(p1.x, p2.x)
                val top = minOf(p1.y, p2.y)
                val width = kotlin.math.abs(p2.x - p1.x)
                val height = kotlin.math.abs(p2.y - p1.y)
                val cr = if (stroke.cornerRadius > 0f) stroke.cornerRadius else 18f

                if (stroke.fillColor != 0) {
                    drawRoundRect(
                        color = Color(stroke.fillColor),
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                }
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(cr, cr),
                    style = DrawStroke(width = strokeWidth)
                )

                if (stroke.imageUri.isNotBlank()) {
                    val bmp = decodeMediaBitmap(context, stroke.imageUri)
                    if (bmp != null) {
                        drawShapeFittedImage(stroke, Rect(left, top, left + width, top + height), bmp, safeScale)
                    }
                }

                if (stroke.text.isNotEmpty()) {
                    drawCenteredNodeText(stroke.text, left + width / 2f, top + height / 2f, stroke.fillColor, stroke.strokeWidth, width - 20f, height - 16f)
                }
            }
        }
        StrokeType.CUBE, StrokeType.CUBOID, StrokeType.CYLINDER, StrokeType.CONE, StrokeType.PYRAMID, StrokeType.PRISM, StrokeType.SPHERE -> {
            if (pointsList.size >= 2) {
                val effFill = if (stroke.fillColor != 0) Color(stroke.fillColor) else Color.Transparent
                drawIsometricSolid(stroke.strokeType, strokeColor, pointsList.first(), pointsList.last(), strokeWidth, effFill)
            }
        }
        StrokeType.CONNECTOR -> {
            if (pointsList.size >= 2) {
                val p1 = pointsList.first()
                val p2 = pointsList.last()
                val actualWidth = strokeWidth.coerceAtLeast(3f)
                // A "-arrow" suffix (e.g. "orthogonal-arrow") draws a directional arrowhead at the
                // end point on top of the usual wire style, for flowchart step-to-step connectors.
                val hasArrowHead = stroke.stickerKind.endsWith("-arrow")
                val wireStyle = if (hasArrowHead) stroke.stickerKind.removeSuffix("-arrow") else stroke.stickerKind
                if (wireStyle == "straight") {
                    for (i in 0 until pointsList.size - 1) {
                        drawLine(
                            color = strokeColor,
                            start = pointsList[i],
                            end = pointsList[i + 1],
                            strokeWidth = actualWidth,
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    val wirePath = if (wireStyle == "curved") {
                        MindmapEngine.buildComposeCurvedPath(pointsList)
                    } else {
                        MindmapEngine.buildComposeOrthogonalPath(pointsList)
                    }
                    drawPath(
                        path = wirePath,
                        color = strokeColor,
                        style = DrawStroke(width = actualWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                if (hasArrowHead) {
                    val beforeTip = pointsList[pointsList.size - 2]
                    drawArrowHead(p2, beforeTip, strokeColor, actualWidth, safeScale)
                }
            }
        }

        StrokeType.IMAGE -> {
            if (stroke.imageUri.isNotBlank()) {
                val bmp = decodeMediaBitmap(context, stroke.imageUri)
                if (bmp != null) {
                    val b = stroke.bounds
                    val shapeType = stroke.stickerKind.let { kind ->
                        runCatching { StrokeType.valueOf(kind) }.getOrNull()
                    }
                    if (shapeType != null) {
                        val dummyParent = stroke.copy(strokeType = shapeType)
                        drawShapeFittedImage(dummyParent, b, bmp, safeScale)
                    } else {
                        val left = minOf(b.left, b.right).toInt()
                        val top = minOf(b.top, b.bottom).toInt()
                        val right = maxOf(b.left, b.right).toInt()
                        val bottom = maxOf(b.top, b.bottom).toInt()
                        if (right > left && bottom > top) {
                            val destRect = android.graphics.Rect(left, top, right, bottom)
                            val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                            drawContext.canvas.nativeCanvas.drawBitmap(bmp, null, destRect, imagePaint)
                        }
                    }
                }
            }
        }
        StrokeType.VIDEO, StrokeType.WEB_EMBED -> Unit
        StrokeType.STICKY_NOTE -> {
            val origin = pointsList.first()
            val scale = (stroke.strokeWidth / 20f).coerceIn(0.75f, 3f)
            val w = 220f * scale
            val h = 180f * scale
            val fillColor = if (stroke.fillColor != 0) Color(stroke.fillColor) else Color(0xFFFFF9C4)
            drawRoundRect(
                color = fillColor,
                topLeft = origin,
                size = Size(w, h),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0x22000000),
                topLeft = origin,
                size = Size(w, h),
                cornerRadius = CornerRadius(12f, 12f),
                style = DrawStroke(width = 1.5f)
            )
            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = 0xFF171717.toInt()
                    textSize = 16f
                    isAntiAlias = true
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                val text = stroke.text.ifEmpty { "Sticky note" }
                val lines = text.split("\n")
                var curY = origin.y + 30f
                for (line in lines) {
                    drawText(line, origin.x + 16f, curY, paint)
                    curY += 22f
                    if (curY > origin.y + h - 10f) break
                }
            }
        }
        StrokeType.EQUATION -> {
            val origin = pointsList.first()
            val size = stroke.strokeWidth.coerceAtLeast(28f)
            drawContext.canvas.nativeCanvas.let { native ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = stroke.colorValue
                    typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                }
                val pad = formulaPadding(size)
                drawFormula(native, parseFormula(stroke.text), origin.x + pad, origin.y + pad, size, paint)
            }
        }
        StrokeType.TEXT -> {
            val isMeasurement = stroke.stickerKind.startsWith("measurement")
            // Prevent duplicate text rendering if linked to a mind map node (node renders its own text)
            if (stroke.linkToId.isNotEmpty() && !isMeasurement) return
            val origin = pointsList.first()
            drawContext.canvas.nativeCanvas.apply {
                val angleDeg = if (isMeasurement) {
                    stroke.stickerKind.removePrefix("measurement:").toFloatOrNull() ?: 0f
                } else 0f
                val textSize = if (isMeasurement) {
                    (stroke.strokeWidth).coerceIn(13f, 20f)
                } else {
                    if (stroke.strokeWidth in TextStrokeConfig.MIN_FONT_SIZE..TextStrokeConfig.MAX_FONT_SIZE) stroke.strokeWidth else TextStrokeConfig.DEFAULT_FONT_SIZE
                }
                val paint = Paint().apply {
                    color = if (stroke.colorValue != 0) stroke.colorValue else 0xFF1B1F2A.toInt()
                    this.textSize = textSize
                    isAntiAlias = true
                    typeface = if (isMeasurement) Typeface.DEFAULT_BOLD else Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    textAlign = if (isMeasurement) Paint.Align.CENTER else Paint.Align.LEFT
                }
                if (isMeasurement) {
                    val mText = stroke.text.replace("┬░", "\u00B0")
                    val textH = paint.textSize
                    paint.color = if (stroke.colorValue != 0) stroke.colorValue else 0xFF0F172A.toInt()
                    if (angleDeg != 0f) {
                        save()
                        rotate(angleDeg, origin.x, origin.y)
                        drawText(mText, origin.x, origin.y + textH * 0.35f, paint)
                        restore()
                    } else {
                        drawText(mText, origin.x, origin.y + textH * 0.35f, paint)
                    }
                } else {
                    val lines = stroke.text.split("\n")
                    val nativeSpacing = paint.fontSpacing
                    val lineHeight = if (nativeSpacing > 0f) nativeSpacing else (textSize * TextStrokeConfig.LINE_HEIGHT_RATIO)
                    var curY = origin.y + textSize
                    for (line in lines) {
                        drawText(line, origin.x, curY, paint)
                        curY += lineHeight
                    }
                }
            }
        }
        StrokeType.STICKER -> {
            val p1 = pointsList.first()
            val p2 = pointsList.last()
            val origin = Offset(minOf(p1.x, p2.x), minOf(p1.y, p2.y))
            val size = if (pointsList.size >= 2) {
                maxOf(kotlin.math.abs(p2.x - p1.x), kotlin.math.abs(p2.y - p1.y)).coerceIn(44f, 800f)
            } else {
                (stroke.strokeWidth * 12f).coerceIn(48f, 160f)
            }
            val radius = size / 2f
            val center = Offset(origin.x + radius, origin.y + radius)

            val cleanKind = stroke.stickerKind.replace(":locked", "")
            val (badgeBg, borderClr, borderInt) = when (cleanKind) {
                "star" -> Triple(Color(0xFFFEF3C7), Color(0xFFF59E0B), 0xFFF59E0B.toInt())
                "tick" -> Triple(Color(0xFFD1FAE5), Color(0xFF10B981), 0xFF10B981.toInt())
                "cross" -> Triple(Color(0xFFFEE2E2), Color(0xFFEF4444), 0xFFEF4444.toInt())
                "thumb" -> Triple(Color(0xFFDBEAFE), Color(0xFF3B82F6), 0xFF3B82F6.toInt())
                "science" -> Triple(Color(0xFFE0E7FF), Color(0xFF4F46E5), 0xFF4F46E5.toInt())
                "math" -> Triple(Color(0xFFF3E8FF), Color(0xFF9333EA), 0xFF9333EA.toInt())
                "badge" -> Triple(Color(0xFFFEF9C3), Color(0xFFEAB308), 0xFFEAB308.toInt())
                "school" -> Triple(Color(0xFFFEE2E2), Color(0xFFDC2626), 0xFFDC2626.toInt())
                "tech" -> Triple(Color(0xFFCCFBF1), Color(0xFF0D9488), 0xFF0D9488.toInt())
                "custom" -> Triple(Color(0xFFFCE7F3), Color(0xFFDB2777), 0xFFDB2777.toInt())
                else -> Triple(Color(0xFFF8FAFC), Color(0xFF94A3B8), 0xFF94A3B8.toInt())
            }

            drawCircle(
                color = Color(0x1F000000),
                radius = radius,
                center = Offset(center.x, center.y + 2f / safeScale)
            )
            drawCircle(
                color = badgeBg,
                radius = radius,
                center = center
            )
            drawCircle(
                color = borderClr,
                radius = radius,
                center = center,
                style = DrawStroke(width = 2.5f / safeScale)
            )

            val isCustomImage = stroke.text.startsWith("/") || stroke.text.startsWith("content://") || stroke.text.startsWith("file://")
            if (isCustomImage) {
                val bmp = BitmapCache.decodeSampledBitmap(context, stroke.text)
                if (bmp != null) {
                    val pad = size * 0.18f
                    val destRect = android.graphics.RectF(
                        origin.x + pad,
                        origin.y + pad,
                        origin.x + size - pad,
                        origin.y + size - pad
                    )
                    drawContext.canvas.nativeCanvas.drawBitmap(bmp, null, destRect, null)
                }
            } else {
                val symbol = stroke.text.ifEmpty {
                    when (cleanKind) {
                        "star" -> "Ô¡É"
                        "tick" -> "Ô£ô"
                        "cross" -> "Ô£ò"
                        "thumb" -> "­ƒæì"
                        else -> "Ô¡É"
                    }
                }
                drawContext.canvas.nativeCanvas.apply {
                    val paint = Paint().apply {
                        color = borderInt
                        textSize = size * 0.52f
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val yPos = center.y - (paint.descent() + paint.ascent()) / 2f
                    drawText(symbol, center.x, yPos, paint)
                }
            }
        }
        StrokeType.PEN,
        StrokeType.PENCIL,
        StrokeType.MARKER,
        StrokeType.HIGHLIGHTER,
        StrokeType.BRUSH -> drawWritingStroke(stroke, safeScale)
        else -> {}
    }

    if (stroke.stickerKind.contains(":locked")) {
        val b = strokeSelectionBounds(stroke)
        val lockR = 11f / safeScale
        val lockCenter = Offset(b.left + lockR + 4f / safeScale, b.top + lockR + 4f / safeScale)
        drawCircle(
            color = Color(0xFFD97706),
            radius = lockR,
            center = lockCenter
        )
        drawCircle(
            color = Color.White,
            radius = lockR,
            center = lockCenter,
            style = DrawStroke(1.5f / safeScale)
        )
        drawContext.canvas.nativeCanvas.apply {
            val p = Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 12f / safeScale
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            drawText("­ƒöÆ", lockCenter.x, lockCenter.y + 4f / safeScale, p)
        }
    }

    if (stroke.showDimensions) {
        renderDimensions(stroke, safeScale)
    }
}

@Composable
fun WhiteboardDockButton(
    icon: ImageVector,
    shortcut: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val activeBg = Color(0xFFE0E7FF)
    val activeTint = Color(0xFF3730A3)
    val inactiveTint = Color(0xFF4B5563)
    val badgeColor = if (isActive) Color(0xFF4F46E5) else Color(0xFF9CA3AF)

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) activeBg else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) activeTint else inactiveTint,
            modifier = Modifier.size(20.dp)
        )
        if (shortcut.isNotEmpty()) {
            Text(
                text = shortcut,
                color = badgeColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 2.dp, bottom = 1.dp)
            )
        }
    }
}

@Composable
private fun SidebarSectionLabel(title: String, isDark: Boolean) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = if (isDark) Color(0xFF64748B) else Color(0xFF9CA3AF),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
    )
}

@Composable
private fun ProfileDetailRow(
    label: String,
    value: String,
    isDark: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1E293B)
        )
    }
}

@Composable
fun SidebarMenuItem(
    icon: ImageVector,
    label: String,
    shortcut: String = "",
    isSelected: Boolean = false,
    isDark: Boolean = false,
    iconTint: Color? = null,
    textColor: Color? = null,
    onClick: () -> Unit
) {
    val activeBg = if (isSelected) {
        if (isDark) Color(0xFF312E81) else Color(0xFFEEF2FF)
    } else Color.Transparent
    val activeText = textColor ?: if (isSelected) {
        if (isDark) Color(0xFFA5B4FC) else Color(0xFF4338CA)
    } else {
        if (isDark) Color(0xFFF1F5F9) else Color(0xFF1F2937)
    }
    val activeIcon = iconTint ?: if (isSelected) {
        if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
    } else {
        if (isDark) Color(0xFF94A3B8) else Color(0xFF4B5563)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(activeBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = activeIcon,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = activeText,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (shortcut.isNotEmpty()) {
            Text(
                text = shortcut,
                color = if (isDark) Color(0xFF64748B) else Color(0xFF9CA3AF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun OverflowMenuItem(
    icon: ImageVector,
    label: String,
    shortcut: String = "",
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    val activeBg = if (isSelected) Color(0xFFEEF2FF) else Color.Transparent
    val activeText = if (isSelected) Color(0xFF4338CA) else Color(0xFF1F2937)
    val activeIcon = if (isSelected) Color(0xFF4F46E5) else Color(0xFF374151)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(activeBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = activeIcon,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = activeText,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (shortcut.isNotEmpty()) {
            Text(
                text = shortcut,
                color = Color(0xFF9CA3AF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun BackgroundSwatch(type: CanvasBackground, isSelected: Boolean, onClick: () -> Unit) {
    val borderColor = if (isSelected) LocalAvitriSphareColors.current.brand else LocalAvitriSphareColors.current.borderStandard
    val borderWidth = if (isSelected) 3.dp else 1.dp

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(borderWidth, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (type) {
                CanvasBackground.DARK -> drawRect(Color(0xFF171717))
                CanvasBackground.WHITE -> drawRect(Color.White)
                CanvasBackground.LINED -> {
                    drawRect(Color.White)
                    for (y in 0..size.height.toInt() step 8) {
                        drawLine(Color(0xFFD5D8DE), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()), 1f)
                    }
                }
                CanvasBackground.DOTTED -> {
                    drawRect(Color.White)
                    for (y in 0..size.height.toInt() step 8)
                        for (x in 0..size.width.toInt() step 8)
                            drawCircle(Color(0xFF9E9E9E), 1f, Offset(x.toFloat(), y.toFloat()))
                }
                CanvasBackground.GRID -> {
                    drawRect(Color.White)
                    for (v in 0..size.height.toInt() step 8)
                        drawLine(Color(0xFFD5D8DE), Offset(0f, v.toFloat()), Offset(size.width, v.toFloat()), 1f)
                    for (h in 0..size.width.toInt() step 8)
                        drawLine(Color(0xFFD5D8DE), Offset(h.toFloat(), 0f), Offset(h.toFloat(), size.height), 1f)
                }
                CanvasBackground.GRAPH -> {
                    drawRect(Color(0xFFF7FBFF))
                    for (v in 0..size.height.toInt() step 6)
                        drawLine(Color(0xFFD3E3F4), Offset(0f, v.toFloat()), Offset(size.width, v.toFloat()), 1f)
                    for (h in 0..size.width.toInt() step 6)
                        drawLine(Color(0xFFD3E3F4), Offset(h.toFloat(), 0f), Offset(h.toFloat(), size.height), 1f)
                }
                CanvasBackground.FOOTBALL -> {
                    drawRect(Color(0xFF2E7D32))
                    drawRect(Color(0x99FFFFFF), style = DrawStroke(2f))
                    drawLine(Color.White, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 2f)
                }
                CanvasBackground.CUSTOM -> drawRect(Color(0xFFE2E8F0))
            }
        }
        if (type == CanvasBackground.CUSTOM) {
            Icon(
                imageVector = Icons.Default.Image,
                contentDescription = "Custom image background",
                tint = Color(0xFF475569),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

object DocumentViewerConfig {
    const val FRAME_NUDGE_STEP_PX = 60f
    const val ZOOM_IN_FACTOR = 1.1f
    const val ZOOM_OUT_FACTOR = 0.9f
    const val MIN_SCALE = 0.2f
    const val MAX_SCALE = 3.0f
    const val TITLE_MAX_LENGTH = 28
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CanvasScreen(
    noteId: String,
    noteTitle: String = "",
    viewModel: CanvasViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    demoMode: Boolean = false,
    panelSession: com.avitrisphare.whiteboard.presentation.entry.PanelSessionStore? = null,
    initialImportUri: Uri? = null,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onOpenLiveClass: () -> Unit = {},
    liveClassroomName: String = "",
    liveSubjectName: String = ""
) {
    val context = LocalContext.current
    val liveViewModel: com.avitrisphare.whiteboard.presentation.live.LiveClassViewModel = hiltViewModel()
    val liveClassState by liveViewModel.state.collectAsState()
    val backgroundCatalogViewModel: WhiteboardBackgroundViewModel = hiltViewModel()
    val backgroundCatalogState by backgroundCatalogViewModel.state.collectAsState()

    LaunchedEffect(noteId, initialImportUri) {
        android.util.Log.i("GSH_DEBUG", "CanvasScreen LaunchedEffect noteId=$noteId, initialImportUri=$initialImportUri")
        if (initialImportUri != null) {
            val path = initialImportUri.path.orEmpty()
            val uriStr = initialImportUri.toString()
            val isDoc = path.endsWith(".pdf", ignoreCase = true) || uriStr.endsWith(".pdf", ignoreCase = true) ||
                        path.endsWith(".ppt", ignoreCase = true) || uriStr.endsWith(".ppt", ignoreCase = true) ||
                        path.endsWith(".pptx", ignoreCase = true) || uriStr.endsWith(".pptx", ignoreCase = true)
            if (isDoc) {
                viewModel.loadNote(noteId)
                viewModel.openDocument(initialImportUri, 3840f, 2160f)
            } else {
                viewModel.importIwbFile(context, initialImportUri, targetNoteId = noteId) { success, msg ->
                    android.util.Log.i("GSH_DEBUG", "CanvasScreen import callback: success=$success, msg=$msg")
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        } else {
            viewModel.loadNote(noteId)
        }
    }

    LaunchedEffect(panelSession) {
        panelSession?.let { session ->
            viewModel.setUiLocaleTag(session.uiLocaleTag())
            viewModel.configureHelpPanel(
                panelId = session.panelId(),
                licenseState = if (session.snapshot().isLicensed) "Licensed" else "Not licensed"
            )
        }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val pageBitmap by viewModel.pageBitmap.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }

    var showExitConfirmDialog by remember { mutableStateOf(false) }
    BackHandler(enabled = true) {
        showExitConfirmDialog = true
    }

    var showSidebar by remember { mutableStateOf(false) }
    var lastProtractorDrawCenter by remember { mutableStateOf<Offset?>(null) }
    var lastProtractorDrawDeg by remember { mutableStateOf<Float?>(null) }
    var lastProtractorDrawZone by remember { mutableStateOf<MathToolZone?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAiPanel by remember { mutableStateOf(false) }
    var showLiveCollabDialog by remember { mutableStateOf(false) }
    var showLiveClass by remember { mutableStateOf(false) }
    var showMindmapTemplateDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showCleanAllDialog by remember { mutableStateOf(false) }
    var showEditTitleDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showExportLessonDialog by remember { mutableStateOf(false) }
    var showGshPickerDialog by remember { mutableStateOf(false) }
    var isDocumentBarCollapsed by remember { mutableStateOf(false) }
    var showCloseDocConfirmDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportStatusMessage by remember { mutableStateOf("") }
    var exportResult by remember { mutableStateOf<ExportResult?>(null) }
    var showTextInputDialog by remember { mutableStateOf(false) }
    var showWebEmbedDialog by remember { mutableStateOf(false) }
    var showStickerEmojiDialog by remember { mutableStateOf(false) }
    var editingNodeStrokeId by remember { mutableStateOf<String?>(null) }
    var editingNodeText by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var commandSearchQuery by remember { mutableStateOf("") }
    var pendingWorldPoint by remember { mutableStateOf(Offset.Zero) }
    var textInputValue by remember { mutableStateOf("") }
    var exportedUri by remember { mutableStateOf<Uri?>(null) }
    var lassoPoints by remember { mutableStateOf(listOf<Offset>()) }
    var lassoSelectionPath by remember { mutableStateOf<List<Offset>?>(null) }
    var timerState by remember { mutableStateOf(TimerUiState()) }
    var stopwatchState by remember { mutableStateOf(StopwatchUiState()) }
    var showFlashCards by remember { mutableStateOf(false) }
    var showSpinWheel by remember { mutableStateOf(false) }
    var showCrossword by remember { mutableStateOf(false) }
    var showWordSearch by remember { mutableStateOf(false) }
    var showQuizLeaderboard by remember { mutableStateOf(false) }
    var calculatorState by remember { mutableStateOf(CalculatorUiState()) }
    var periodicTableState by remember { mutableStateOf(PeriodicTableUiState()) }
    var translatorState by remember { mutableStateOf(TranslatorUiState()) }
    var quickTranslateState by remember { mutableStateOf(QuickTranslatePopoverState()) }
    val translatorEngine = remember { OnDeviceTranslatorEngine() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(state.isDarkTheme) {
        TopToast.setDarkThemeOverride(state.isDarkTheme)
    }

    DisposableEffect(Unit) {
        onDispose {
            TopToast.setDarkThemeOverride(null)
            translatorEngine.close()
        }
    }

    var toolZOrder by remember {
        mutableStateOf(
            listOf(
                UtilityToolKind.TIMER,
                UtilityToolKind.STOPWATCH,
                UtilityToolKind.CALCULATOR,
                UtilityToolKind.PERIODIC_TABLE,
                UtilityToolKind.TRANSLATOR
            )
        )
    }
    val bringToolToFront: (UtilityToolKind) -> Unit = { tool ->
        if (toolZOrder.lastOrNull() != tool) {
            toolZOrder = toolZOrder.filter { it != tool } + tool
        }
    }

    var canvasScale by remember { mutableFloatStateOf(1f) }
    // liveInkTick removed
    val liveInk = remember { LiveInk() }
    val eraserSession = remember { EraserSession() }
    var boardStage by remember { mutableStateOf<BoardStageView?>(null) }
    var shadeFromTop by remember { mutableStateOf(true) }
    var shadeEdge by remember { mutableFloatStateOf(0.4f) }
    var curtainState by remember { mutableStateOf(CurtainUiState()) }
    LaunchedEffect(state.currentTool) {
        if (state.currentTool == WhiteboardTool.SHADE && !curtainState.isVisible) {
            curtainState = curtainState.copy(isVisible = true)
        }
    }

    val snipMode by viewModel.snipMode.collectAsStateWithLifecycle()
    val snipClipboard by viewModel.snipClipboard.collectAsStateWithLifecycle()
    var snipSelectionRect by remember { mutableStateOf<Rect?>(null) }
    val snipFreeformPoints = remember { mutableStateListOf<Offset>() }
    var snipStartPoint by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(state.currentTool) {
        if (state.currentTool != WhiteboardTool.SNIP) {
            snipSelectionRect = null
            snipFreeformPoints.clear()
            snipStartPoint = null
        }
    }
    var spotlightCenter by remember { mutableStateOf<Offset?>(null) }
    var spotlightRadius by remember { mutableFloatStateOf(150f) }
    var showImageSearch by remember { mutableStateOf(false) }
    var showYouTubeDialog by remember { mutableStateOf(false) }
    var show3DLibrary by remember { mutableStateOf(false) }
    var placed3DWidget by remember { mutableStateOf<PlacedThreeDWidget?>(null) }
    var showVirtualLabsLibrary by remember { mutableStateOf(false) }
    var showFormulaSolver by remember { mutableStateOf(false) }
    var formulaSolverPrefill by remember { mutableStateOf("") }
    var aiTeacherMenuTrigger by remember { mutableIntStateOf(0) }
    var showPptGenerator by remember { mutableStateOf(false) }
    var showSummarizer by remember { mutableStateOf(false) }
    var summarizerScreenshotPath by remember { mutableStateOf<String?>(null) }
    val usageWallet by viewModel.usageWallet.collectAsStateWithLifecycle()
    val aiUsageBlocked = usageWallet?.aiBlocked == true
    var activeVirtualLabId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeVirtualLabTeacherMode by rememberSaveable { mutableStateOf(false) }
    var imageQuery by remember { mutableStateOf("") }
    var imageSearchTerm by remember { mutableStateOf("") }
    var youtubeQuery by remember { mutableStateOf("") }
    var youtubeSearchTerm by remember { mutableStateOf("") }
    var showCanvasPasteMenu by remember { mutableStateOf(false) }
    var canvasPasteMenuScreenPos by remember { mutableStateOf(Offset.Zero) }
    var canvasPasteMenuWorldPos by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(state.currentTool, state.pageIndex, state.selectedStrokeIds) {
        if (showCanvasPasteMenu) {
            showCanvasPasteMenu = false
        }
    }
    val composeView = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val touchContacts = remember(composeView) { TouchContacts(composeView) }
    val xdpi = remember {
        val metrics = context.resources.displayMetrics
        if (metrics.xdpi > 50f) metrics.xdpi else metrics.densityDpi.toFloat()
    }
    val ydpi = remember {
        val metrics = context.resources.displayMetrics
        if (metrics.ydpi > 50f) metrics.ydpi else xdpi
    }
    var canvasOffsetX by remember { mutableFloatStateOf(0f) }
    var canvasOffsetY by remember { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var lineConnectionSourceNodeId by remember { mutableStateOf<String?>(null) }
    var lineConnectionPointerWorld by remember { mutableStateOf<Offset?>(null) }
    var canvasOrigin by remember { mutableStateOf(Offset.Zero) }
    val canvasOriginNow by rememberUpdatedState(canvasOrigin)
    val chromeBounds = remember { ChromeBounds() }
    var dockDismissNonce by remember { mutableIntStateOf(0) }
    var selectionToolbarDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(state.selectedStrokeIds) {
        if (state.selectedStrokeIds.isNotEmpty()) {
            selectionToolbarDismissed = false
        } else {
            lassoSelectionPath = null
        }
    }

    // Math instruments live in screen space so centimetre marks stay physical size.
    var mathTools by remember { mutableStateOf(state.mathTools) }
    LaunchedEffect(state.mathTools) {
        mathTools = state.mathTools
    }
    var mathGhost by remember { mutableStateOf<PlacedMathTool?>(null) }
    var mathReadout by remember { mutableStateOf<Pair<String, Offset>?>(null) }
    var rulerLivePreview by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var rulerUnitMenuState by remember { mutableStateOf<Pair<String, Offset>?>(null) }
    var shapePrompt by remember { mutableStateOf<ShapePrompt?>(null) }
    var shapePromptVisible by remember { mutableStateOf(false) }

    LaunchedEffect(shapePrompt?.strokeId) {
        val prompt = shapePrompt
        if (prompt == null) {
            shapePromptVisible = false
            return@LaunchedEffect
        }
        shapePromptVisible = false
        delay(SHAPE_PROMPT_DELAY_MS)
        if (shapePrompt?.strokeId != prompt.strokeId) return@LaunchedEffect
        shapePromptVisible = true
        delay(SHAPE_AUTO_CONVERT_MS)
        if (shapePrompt?.strokeId == prompt.strokeId) {
            viewModel.replaceStroke(prompt.replacement)
            shapePrompt = null
            shapePromptVisible = false
        }
    }
    val pxPerCm = remember(xdpi) { xdpi / 2.54f }

    fun canvasCenter(): Offset {
        val cx = if (canvasSize.width > 0) canvasSize.width / 2f else 400f
        val cy = if (canvasSize.height > 0) canvasSize.height / 2f else 500f
        return Offset(cx, cy)
    }

    fun replaceMathTool(updated: PlacedMathTool) {
        mathTools = mathTools.map { if (it.id == updated.id) updated else it }
    }

    fun removeMathTool(id: String) {
        val removed = mathTools.find { it.id == id } ?: return
        mathTools = mathTools.filter { it.id != id }
        viewModel.setMathTools(mathTools)
        val active = when (removed.kind) {
            MathToolKind.RULER -> WhiteboardTool.RULER
            MathToolKind.COMPASS -> WhiteboardTool.COMPASS
            MathToolKind.PROTRACTOR -> WhiteboardTool.PROTRACTOR
            MathToolKind.SET_SQUARE -> WhiteboardTool.SET_SQUARE
            MathToolKind.TRIANGLE -> WhiteboardTool.TRIANGLE
        }
        if (viewModel.state.value.currentTool == active) {
            val remainingTool = mathTools.lastOrNull()
            if (remainingTool != null) {
                val nextTool = when (remainingTool.kind) {
                    MathToolKind.RULER -> WhiteboardTool.RULER
                    MathToolKind.COMPASS -> WhiteboardTool.COMPASS
                    MathToolKind.PROTRACTOR -> WhiteboardTool.PROTRACTOR
                    MathToolKind.SET_SQUARE -> WhiteboardTool.SET_SQUARE
                    MathToolKind.TRIANGLE -> WhiteboardTool.TRIANGLE
                }
                viewModel.setTool(nextTool)
            } else {
                viewModel.setTool(WhiteboardTool.SELECT)
            }
        }
    }

    fun removeAllMathTools() {
        mathTools = emptyList()
        viewModel.setMathTools(emptyList())
        val current = viewModel.state.value.currentTool
        if (current == WhiteboardTool.RULER || current == WhiteboardTool.COMPASS || current == WhiteboardTool.PROTRACTOR ||
            current == WhiteboardTool.SET_SQUARE || current == WhiteboardTool.TRIANGLE
        ) {
            viewModel.setTool(WhiteboardTool.SELECT)
        }
    }

    LaunchedEffect(state.pageIndex, state.pageEpoch) {
        rulerLivePreview = null
        mathReadout = null
        mathGhost = null
        shapePrompt = null
        shapePromptVisible = false
        boardStage?.setLiveInk(null)
        boardStage?.clearGestureStrokes()
        boardStage?.setMarquee(null, null)
        mathTools = viewModel.state.value.mathTools
        val curTool = viewModel.state.value.currentTool
        if (curTool in setOf(
                WhiteboardTool.RULER,
                WhiteboardTool.COMPASS,
                WhiteboardTool.PROTRACTOR,
                WhiteboardTool.SET_SQUARE,
                WhiteboardTool.TRIANGLE
            )
        ) {
            val matchingKind = when (curTool) {
                WhiteboardTool.RULER -> MathToolKind.RULER
                WhiteboardTool.COMPASS -> MathToolKind.COMPASS
                WhiteboardTool.PROTRACTOR -> MathToolKind.PROTRACTOR
                WhiteboardTool.SET_SQUARE -> MathToolKind.SET_SQUARE
                WhiteboardTool.TRIANGLE -> MathToolKind.TRIANGLE
                else -> null
            }
            if (mathTools.none { it.kind == matchingKind }) {
                viewModel.setTool(viewModel.state.value.inkTool)
            }
        }
        viewModel.cancelCurrentStroke()
    }

    // Clear stale lasso preview whenever the user switches away from LASSO tool
    LaunchedEffect(state.currentTool) {
        if (state.currentTool != WhiteboardTool.LASSO) {
            lassoPoints = emptyList()
            lassoSelectionPath = null
        }
        viewModel.dismissSmartWrite()
    }

    fun placeMathTool(kind: MathToolKind, center: Offset, isDrag: Boolean = false) {
        val existingIndex = mathTools.indexOfFirst { it.kind == kind }

        val tool = when (kind) {
            MathToolKind.RULER -> WhiteboardTool.RULER
            MathToolKind.COMPASS -> WhiteboardTool.COMPASS
            MathToolKind.PROTRACTOR -> WhiteboardTool.PROTRACTOR
            MathToolKind.SET_SQUARE -> WhiteboardTool.SET_SQUARE
            MathToolKind.TRIANGLE -> WhiteboardTool.TRIANGLE
        }

        if (existingIndex >= 0) {
            // Tool is already on the whiteboard:
            if (isDrag) {
                mathTools = mathTools.toMutableList().also {
                    it[existingIndex] = it[existingIndex].copy(center = center)
                }
                viewModel.setMathTools(mathTools)
                viewModel.setTool(tool)
            } else {
                // Tapped in the dock when already active: toggle close!
                removeMathTool(mathTools[existingIndex].id)
                Toast.makeText(context, "${kind.name.lowercase().replaceFirstChar { it.uppercase() }} closed", Toast.LENGTH_SHORT).show()
            }
            return
        }

        // Tool is new: add it to the whiteboard without overlapping when spawned at center, or exactly at dragged center
        val targetCenter = if (isDrag) center else {
            findNonOverlappingPosition(
                desiredCenter = canvasCenter(),
                kind = kind,
                span = defaultMathSpan(kind),
                existingTools = mathTools,
                canvasSize = canvasSize
            )
        }
        val newTool = newMathTool(kind, targetCenter)
        mathTools = mathTools + newTool
        viewModel.setMathTools(mathTools)
        viewModel.setTool(tool)
    }

    fun adjustMathTool(kind: MathToolKind, adjust: MathToolAdjust) {
        val current = mathTools.find { it.kind == kind } ?: return
        val rotation = adjust.rotationDeg?.let { deg ->
            val wrapped = deg % 360f
            if (wrapped < 0f) wrapped + 360f else wrapped
        } ?: current.rotationDeg
        replaceMathTool(
            current.copy(
                span = adjust.span?.let { clampMathSpan(kind, it) } ?: current.span,
                rotationDeg = rotation,
                pointerAngleDeg = adjust.pointerAngleDeg?.coerceIn(0f, 180f) ?: current.pointerAngleDeg
            )
        )
        viewModel.setMathTools(mathTools)
    }

    fun rootToCanvas(root: Offset): Offset = root - canvasOrigin

    var panePickIndex by remember { mutableIntStateOf(-1) }
    var paneWebIndex by remember { mutableIntStateOf(-1) }
    var paneWebAddress by remember { mutableStateOf("https://") }

    val paneDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val index = panePickIndex
        if (uri == null || index < 0) return@rememberLauncherForActivityResult
        viewModel.openPaneDocument(index, uri)
    }

    val paneVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val index = panePickIndex
        if (uri == null || index < 0) return@rememberLauncherForActivityResult
        viewModel.openPaneVideo(index, uri)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.openDocument(uri, canvasSize.width, canvasSize.height)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val centerWorld = CanvasTransform.screenToWorld(
                screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                scale = canvasScale,
                offset = Offset(canvasOffsetX, canvasOffsetY)
            )
            val mediaDir = java.io.File(context.filesDir, "media").apply { mkdirs() }
            val ext = if (context.contentResolver.getType(it)?.contains("png") == true) "png" else "jpg"
            val targetFile = java.io.File(mediaDir, "img_${System.currentTimeMillis()}.$ext")
            val copied = try {
                var stream = runCatching { context.contentResolver.openInputStream(it) }.getOrNull()
                if (stream == null) {
                    stream = runCatching { context.contentResolver.openFileDescriptor(it, "r")?.let { pfd -> java.io.FileInputStream(pfd.fileDescriptor) } }.getOrNull()
                }
                if (stream == null) {
                    val mediaId = it.lastPathSegment
                    if (!mediaId.isNullOrBlank()) {
                        val cursor = runCatching {
                            context.contentResolver.query(
                                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                arrayOf(android.provider.MediaStore.Images.Media.DATA),
                                "${android.provider.MediaStore.Images.Media._ID} = ?",
                                arrayOf(mediaId),
                                null
                            )
                        }.getOrNull()
                        val filePath = cursor?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                        if (!filePath.isNullOrBlank()) {
                            val f = java.io.File(filePath)
                            if (f.exists() && f.canRead()) stream = java.io.FileInputStream(f)
                        }
                    }
                }
                if (stream == null) {
                    stream = BitmapCache.openInputStream(context, it.toString())
                }
                stream?.use { inStream ->
                    targetFile.outputStream().use { outStream ->
                        inStream.copyTo(outStream)
                    }
                }
                targetFile.exists() && targetFile.length() > 0
            } catch (e: Exception) {
                android.util.Log.e("CanvasScreen", "Failed to copy picked image stream", e)
                false
            }
            val finalPath = if (copied) {
                android.util.Log.i("CanvasScreen", "Copied image successfully: ${targetFile.absolutePath} (${targetFile.length()} bytes)")
                targetFile.absolutePath
            } else {
                it.toString()
            }
            viewModel.addImage(finalPath, centerWorld)
        }
    }

    val customBgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val mediaDir = java.io.File(context.filesDir, "media").apply { mkdirs() }
            val ext = if (context.contentResolver.getType(it)?.contains("png") == true) "png" else "jpg"
            val targetFile = java.io.File(mediaDir, "bg_${System.currentTimeMillis()}.$ext")
            val copied = try {
                var stream = runCatching { context.contentResolver.openInputStream(it) }.getOrNull()
                    ?: BitmapCache.openInputStream(context, it.toString())
                stream?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                targetFile.exists() && targetFile.length() > 0
            } catch (e: Exception) {
                false
            }
            val finalPath = if (copied) targetFile.absolutePath else it.toString()
            viewModel.setPageBackground(CanvasBackground.CUSTOM, finalPath)
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        val centerWorld = CanvasTransform.screenToWorld(
            screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
            scale = canvasScale,
            offset = Offset(canvasOffsetX, canvasOffsetY)
        )
        viewModel.addLocalVideo(uri.toString(), centerWorld)
    }

    val iwbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importIwbFile(context, uri, targetNoteId = noteId) { _, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(state.splitCount, state.scale, state.offsetX, state.offsetY) {
        canvasScale = state.scale
        canvasOffsetX = state.offsetX
        canvasOffsetY = state.offsetY
        boardStage?.setTransform(state.scale, state.offsetX, state.offsetY)
        if (state.splitCount == 1) {
            eraserSession.active = false
            eraserSession.cursor = null
            eraserSession.changed = false
            eraserSession.strokes = emptyList()
            boardStage?.clearGestureStrokes()
        }
    }

    LaunchedEffect(state.currentTool) {
        if (state.currentTool == WhiteboardTool.TEXT) {
            pendingWorldPoint = CanvasTransform.screenToWorld(
                screenPoint = canvasCenter(),
                scale = canvasScale,
                offset = Offset(canvasOffsetX, canvasOffsetY)
            )
            textInputValue = ""
            showTextInputDialog = true
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(state.document != null) {
        if (state.document != null) {
            isDocumentBarCollapsed = false
        }
    }

    LaunchedEffect(state.paneRequest) {
        val request = state.paneRequest ?: return@LaunchedEffect
        val kind = request.substringBefore(':')
        val index = request.substringAfter(':').toIntOrNull() ?: return@LaunchedEffect
        viewModel.clearPaneRequest()
        panePickIndex = index
        when (kind) {
            PaneKind.PDF.name -> paneDocumentLauncher.launch(
                arrayOf(
                    "application/pdf",
                    "application/vnd.ms-powerpoint",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                )
            )
            PaneKind.VIDEO.name -> paneVideoLauncher.launch(arrayOf("video/*"))
            PaneKind.WEB.name -> {
                paneWebAddress = "https://"
                paneWebIndex = index
            }
        }
    }

    CompositionLocalProvider(LocalDarkTheme provides state.isDarkTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (state.isDarkCanvas) Color(0xFF171717) else Color.White)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (event.key == Key.Delete || event.key == Key.Backspace) {
                    if (state.selectedStrokeIds.isNotEmpty() && state.editingTextId == null) {
                        viewModel.deleteSelectedStrokes()
                        return@onPreviewKeyEvent true
                    }
                }
                val shortcut = event.isCtrlPressed || event.isMetaPressed
                if (!shortcut) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Z -> {
                        if (event.isShiftPressed) viewModel.redo() else viewModel.undo()
                        true
                    }
                    Key.Y -> {
                        viewModel.redo()
                        true
                    }
                    Key.C -> {
                        if (state.selectedStrokeIds.isNotEmpty() && state.editingTextId == null) {
                            viewModel.copySelectedStrokes()
                            true
                        } else false
                    }
                    Key.V -> {
                        if (state.hasStrokeClipboard) {
                            viewModel.pasteStrokeClipboard()
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        if (state.splitCount > 1) {
            SplitCanvas(
                state = state,
                viewModel = viewModel,
                onToggleAi = { showAiPanel = !showAiPanel }
            )
        } else {
        // 1. Full-bleed Infinite Whiteboard Canvas Viewport
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    canvasSize = Size(it.width.toFloat(), it.height.toFloat())
                    viewModel.updateViewport(canvasSize.width, canvasSize.height)
                }
                .onGloballyPositioned { canvasOrigin = it.positionInRoot() }
                .pointerInteropFilter { event ->
                    val hover = event.actionMasked == MotionEvent.ACTION_HOVER_MOVE ||
                        event.actionMasked == MotionEvent.ACTION_HOVER_ENTER ||
                        event.actionMasked == MotionEvent.ACTION_HOVER_EXIT
                    if (!hover) touchContacts.record(event)
                    val stage = boardStage
                    val toolNow = viewModel.state.value.currentTool
                    when (event.actionMasked) {
                        MotionEvent.ACTION_HOVER_MOVE -> {
                            if (toolNow == WhiteboardTool.ERASER && !eraserSession.active) {
                                stage?.showEraserCursor(event.x, event.y, viewModel.state.value.eraserSize)
                            }
                        }
                        MotionEvent.ACTION_HOVER_EXIT -> {
                            if (!eraserSession.active) stage?.hideEraserCursor()
                        }
                    }
                    if (stage != null && stage.shouldDeliverToMedia(event, toolNow)) {
                        stage.deliverToMedia(event)
                        true
                    } else if (stage != null && stage.shouldBlockInkOverYouTube(event, toolNow)) {
                        true
                    } else {
                        false
                    }
                }
                .pointerInput(state.hasStrokeClipboard) {
                    detectTapGestures(
                        onTap = {
                            if (showCanvasPasteMenu) {
                                showCanvasPasteMenu = false
                            }
                        },
                        onDoubleTap = { screenTap ->
                            if (hitTestPlacedTools(mathTools, screenTap) != null) {
                                return@detectTapGestures
                            }
                            if (showCanvasPasteMenu) {
                                showCanvasPasteMenu = false
                            }
                            val worldTap = CanvasTransform.screenToWorld(
                                screenTap,
                                canvasScale,
                                Offset(canvasOffsetX, canvasOffsetY)
                            )
                            val hitNode = viewModel.strokeAt(worldTap)
                            if (hitNode != null && isMindMapNode(hitNode)) {
                                viewModel.selectStroke(hitNode.id)
                                editingNodeStrokeId = hitNode.id
                                val linkedText = viewModel.state.value.strokes.find { it.linkToId == hitNode.id && it.strokeType == StrokeType.TEXT }?.text
                                editingNodeText = linkedText ?: hitNode.text
                            } else {
                                if (canvasSize.width > 0 && canvasSize.height > 0) {
                                    viewModel.fitToContent(canvasSize.width, canvasSize.height)
                                } else {
                                    canvasScale = 1f
                                    canvasOffsetX = 0f
                                    canvasOffsetY = 0f
                                    viewModel.resetTransform()
                                }
                            }
                        },
                        onLongPress = { screenPress ->
                            if (state.hasStrokeClipboard) {
                                val worldPress = CanvasTransform.screenToWorld(
                                    screenPress,
                                    canvasScale,
                                    Offset(canvasOffsetX, canvasOffsetY)
                                )
                                val hitNode = viewModel.strokeAt(worldPress)
                                if (hitNode == null) {
                                    canvasPasteMenuScreenPos = screenPress
                                    canvasPasteMenuWorldPos = worldPress
                                    showCanvasPasteMenu = true
                                }
                            }
                        }
                    )
                }
                .pointerInput(
                    state.currentTool,
                    state.activeShapeType,
                    state.shapeBorderColor,
                    state.shapeFillColor,
                    state.shapeCornerRadius,
                    state.shapeOpacity,
                    state.showShapeDimensions,
                    state.selectedColor,
                    state.secondaryColor,
                    state.strokeWidth,
                    state.secondaryStrokeWidth,
                    state.secondaryInkTool,
                    state.inkTool,
                    state.useSecondaryPenColor,
                    state.eraserMode,
                    state.eraserSize,
                    state.isToolLocked,
                    state.selectedStrokeIds,
                    state.isDrawToShapeEnabled,
                    state.palmEraserEnabled,
                    state.restrictEraserToSelection,
                    state.isMultiTouchEnabled
                ) {
                    awaitEachGesture {
                        fun PointerInputChange.isStylusPointer(): Boolean {
                            val tool = touchContacts.toolType(id)
                            return tool == MotionEvent.TOOL_TYPE_STYLUS ||
                                tool == MotionEvent.TOOL_TYPE_ERASER ||
                                type == PointerType.Stylus ||
                                type == PointerType.Eraser
                        }
                        fun PointerInputChange.isMousePointer(): Boolean {
                            val tool = touchContacts.toolType(id)
                            return tool == MotionEvent.TOOL_TYPE_MOUSE || type == PointerType.Mouse
                        }
                        fun PointerInputChange.isPalmTouch(): Boolean {
                            if (isStylusPointer() || isMousePointer()) return false
                            return isPalmContactArea(
                                touchMajorPx = touchContacts.majorPx(id),
                                xdpi = xdpi,
                                touchMinorPx = touchContacts.minorPx(id),
                                ydpi = ydpi
                            )
                        }
                        fun PointerInputChange.rejectedPalm(stylusDrawing: Boolean): Boolean {
                            if (isStylusPointer() || isMousePointer()) return false
                            val activeStylus = stylusDrawing || touchContacts.stylusActive
                            if (!activeStylus) return false
                            val major = touchContacts.majorPx(id)
                            val minor = touchContacts.minorPx(id)
                            // Palm rejection: contact area larger than 3cm² filtered out when stylus is active
                            if (major > 0f) {
                                return isPalmContactArea(major, xdpi, minor, ydpi)
                            }
                            // On frames where size is unreported, reject hand touch while stylus is down
                            return true
                        }
                        fun PointerInputChange.isHandEraser(tool: WhiteboardTool): Boolean {
                            if (!viewModel.state.value.palmEraserEnabled) return false
                            if (isStylusPointer() || isMousePointer()) return false
                            if (tool != WhiteboardTool.ERASER && tool !in WRITING_TOOLS) return false
                            if (isPalmTouch()) return true
                            return false
                        }
                        var down = awaitFirstDown(requireUnconsumed = false)
                        if (showCanvasPasteMenu) {
                            showCanvasPasteMenu = false
                        }
                        val downInRoot = canvasOriginNow + down.position
                        val tappedChrome = down.isConsumed ||
                            droppedOnToolbar(downInRoot, chromeBounds.dock) ||
                            droppedOnToolbar(downInRoot, chromeBounds.sideDock) ||
                            chromeBounds.frost.any { it.inflate(16f).contains(downInRoot) }
                        if (!tappedChrome) {
                            dockDismissNonce++
                            viewModel.dismissSmartWrite()
                        }
                        while (down.rejectedPalm(stylusDrawing = false)) {
                            down.consume()
                            val skipped = awaitPointerEvent()
                            val next = skipped.changes.firstOrNull { it.pressed && !it.rejectedPalm(stylusDrawing = false) }
                            if (next != null) {
                                down = next
                                break
                            }
                            if (skipped.changes.none { it.pressed }) return@awaitEachGesture
                        }
                        val downWorld = CanvasTransform.screenToWorld(
                            screenPoint = down.position,
                            scale = canvasScale,
                            offset = Offset(canvasOffsetX, canvasOffsetY)
                        )
                        val latestState = viewModel.state.value
                        val isPalmEraser = down.isHandEraser(latestState.currentTool)
                        var prevPosition = down.position
                        var shapePoints = listOf(downWorld)
                        val stylusDraw = down.isStylusPointer()
                        val isShapeActive = latestState.currentTool == WhiteboardTool.SHAPE || latestState.currentTool in setOf(
                            WhiteboardTool.RECTANGLE,
                            WhiteboardTool.CIRCLE,
                            WhiteboardTool.DIAMOND,
                            WhiteboardTool.LINE,
                            WhiteboardTool.ARROW,
                            WhiteboardTool.FRAME,
                            WhiteboardTool.TRIANGLE,
                            WhiteboardTool.STAR,
                            WhiteboardTool.ELLIPSE,
                            WhiteboardTool.SQUARE,
                            WhiteboardTool.HEXAGON,
                            WhiteboardTool.ROUND_RECT,
                            WhiteboardTool.CUBE,
                            WhiteboardTool.CYLINDER,
                            WhiteboardTool.CONE,
                            WhiteboardTool.PYRAMID
                        )
                        val rawToolType = touchContacts.toolType(down.position)
                        val isEraserType = rawToolType == MotionEvent.TOOL_TYPE_ERASER || down.type == PointerType.Eraser
                        val isStylusType = rawToolType == MotionEvent.TOOL_TYPE_STYLUS || down.type == PointerType.Stylus
                        val majorPx = touchContacts.majorPx(down.position)
                        val minorPx = touchContacts.minorPx(down.position)
                        val contactSizePx = touchContacts.size(down.position)
                        val hasContactData = (majorPx > 0.1f || contactSizePx > 0f)
                        val isPenNib = touchContacts.isPenNib(
                            position = down.position,
                            isEraser = isEraserType,
                            isStylus = isStylusType || stylusDraw,
                            xdpi = xdpi
                        )

                        val isSecondaryPen = resolveSecondaryPen(latestState.useSecondaryPenColor)
                        val activeInkColor = if (!isSecondaryPen) state.selectedColor else state.secondaryColor
                        val activeInkWidth = if (!isSecondaryPen) {
                            state.strokeWidth
                        } else {
                            if (state.secondaryStrokeWidth > 0f) state.secondaryStrokeWidth else 12f
                        }
                        android.util.Log.i("AvitriTouch", "DECISION down.id=${down.id.value} pos=${down.position} tool=$rawToolType stylusDraw=$stylusDraw majorPx=$majorPx minorPx=$minorPx xdpi=$xdpi -> isPenNib=$isPenNib isSecondary=$isSecondaryPen (color=${if (!isSecondaryPen) "PRIMARY" else "SECONDARY"}, width=$activeInkWidth)")

                        val activeTool = if (isPalmEraser) {
                            WhiteboardTool.ERASER
                        } else if (stylusDraw) {
                            if (isEraserType && latestState.currentTool == WhiteboardTool.ERASER) {
                                WhiteboardTool.ERASER
                            } else if (isShapeActive) {
                                state.currentTool
                            } else if (latestState.currentTool !in WRITING_TOOLS) {
                                // SELECT, HAND, LASSO, ERASER, etc. — honour the current tool even for stylus
                                latestState.currentTool
                            } else {
                                if (!isSecondaryPen) latestState.inkTool else latestState.secondaryInkTool
                            }
                        } else {
                            if (latestState.currentTool in WRITING_TOOLS) {
                                if (!isSecondaryPen) latestState.inkTool else latestState.secondaryInkTool
                            } else {
                                latestState.currentTool
                            }
                        }
                        fun handRadius(pointerId: androidx.compose.ui.input.pointer.PointerId): Float {
                            val major = touchContacts.majorPx(pointerId)
                            val screenRadius = if (major > 0f) major / 2f else viewModel.state.value.eraserSize * 2.4f
                            return screenRadius / canvasScale.coerceAtLeast(0.001f)
                        }
                        val customEraserRadius = if (isPalmEraser) handRadius(down.id) else null
                        var erasing = activeTool == WhiteboardTool.ERASER
                        var erasingByHand = isPalmEraser
                        var penCommittedForPalm = false
                        var lastEraseWorld: Offset? = null
                        var lastEraseScreen: Offset? = null
                        val activeTracks = LinkedHashMap<Long, PointerInkTrack>()
                        val finishedMultiStrokes = ArrayList<Stroke>()
                        val preMathHit = hitTestPlacedTools(mathTools, down.position)
                        var writingNow = activeTool in WRITING_TOOLS &&
                            preMathHit == null &&
                            youtubeWindowAt(viewModel.state.value.strokes, downWorld) == null
                        fun inkTrackFor(change: androidx.compose.ui.input.pointer.PointerInputChange): PointerInkTrack {
                            val ptrStylus = change.isStylusPointer()
                            val ptrSecondary = resolveSecondaryPen(latestState.useSecondaryPenColor)
                            return PointerInkTrack(
                                id = change.id.value,
                                isStylus = ptrStylus,
                                color = if (!ptrSecondary) latestState.selectedColor else latestState.secondaryColor,
                                baseWidth = if (!ptrSecondary) {
                                    latestState.strokeWidth
                                } else {
                                    if (latestState.secondaryStrokeWidth > 0f) latestState.secondaryStrokeWidth else 12f
                                },
                                strokeType = (if (!ptrSecondary) latestState.inkTool else latestState.secondaryInkTool).toStrokeType(),
                                isHighlighter = (if (!ptrSecondary) latestState.inkTool else latestState.secondaryInkTool) == WhiteboardTool.HIGHLIGHTER,
                                tipResolved = true,
                                initialWorld = CanvasTransform.screenToWorld(
                                    screenPoint = change.position,
                                    scale = canvasScale,
                                    offset = Offset(canvasOffsetX, canvasOffsetY)
                                ),
                                initialPressure = if (ptrStylus) stylusPressure(change.pressure) else change.inkPressure()
                            )
                        }
                        fun publishWritingLive() {
                            if (activeTracks.isEmpty() && finishedMultiStrokes.isEmpty()) {
                                boardStage?.clearLiveStrokes()
                                return
                            }
                            val live = ArrayList<Stroke>(activeTracks.size + finishedMultiStrokes.size)
                            live.addAll(finishedMultiStrokes)
                            for (track in activeTracks.values) {
                                live.add(track.toStroke())
                            }
                            boardStage?.setLiveStrokes(live)
                        }
                        if (writingNow) {
                            val downPressure = if (stylusDraw) stylusPressure(down.pressure) else down.inkPressure()
                            val initialTrack = PointerInkTrack(
                                id = down.id.value,
                                isStylus = stylusDraw,
                                color = activeInkColor,
                                baseWidth = activeInkWidth,
                                strokeType = activeTool.toStrokeType(),
                                isHighlighter = activeTool == WhiteboardTool.HIGHLIGHTER,
                                tipResolved = true,
                                initialWorld = downWorld,
                                initialPressure = downPressure
                            )
                            activeTracks[down.id.value] = initialTrack
                            for (alreadyDown in currentEvent.changes) {
                                if (!alreadyDown.pressed || alreadyDown.id == down.id) continue
                                if (alreadyDown.rejectedPalm(stylusDrawing = stylusDraw)) continue
                                if (alreadyDown.isMousePointer()) continue
                                activeTracks.putIfAbsent(alreadyDown.id.value, inkTrackFor(alreadyDown))
                            }
                            publishWritingLive()
                            shapePrompt = null
                            shapePromptVisible = false
                        }
                        val inkPoints = ArrayList<Offset>(256)
                        val inkPressures = ArrayList<Float>(256)
                        inkPoints.add(downWorld)
                        inkPressures.add(if (stylusDraw) stylusPressure(down.pressure) else down.inkPressure())
                        if (writingNow) {
                            liveInk.begin(downWorld)
                        }
                        var wasMultiTouch = false
                        var transformMoved = false
                        var fingerPeak = activeTracks.size.coerceAtLeast(1)
                        var gestureStart: Offset? = null
                        var gestureEnd = Offset.Zero
                        var gestureTravel = 0f
                        var gestureScale = canvasScale
                        var gestureOffsetX = canvasOffsetX
                        var gestureOffsetY = canvasOffsetY
                        val fingerScratch = ArrayList<androidx.compose.ui.input.pointer.PointerInputChange>(MAX_TOUCH_POINTS)
                        val inkTemplate = if (writingNow) {
                            Stroke(
                                points = inkPoints,
                                pointPressures = inkPressures,
                                colorValue = activeInkColor,
                                strokeWidth = activeInkWidth,
                                isHighlighter = activeTool == WhiteboardTool.HIGHLIGHTER,
                                strokeType = activeTool.toStrokeType()
                            )
                        } else {
                            null
                        }
                        fun publishInk() {
                            val template = inkTemplate ?: return
                            val last = inkPoints.lastOrNull()
                            val dx = touchContacts.predictDx
                            val dy = touchContacts.predictDy
                            liveInk.predicted = if (last == null || (dx == 0f && dy == 0f)) {
                                null
                            } else {
                                val safeScale = canvasScale.coerceAtLeast(0.001f)
                                Offset(last.x + dx / safeScale, last.y + dy / safeScale)
                            }
                            liveInk.stroke = if (stylusDraw) {
                                template.copy(
                                    strokeWidth = stylusPressureWidth(
                                        activeInkWidth,
                                        inkPressures.lastOrNull() ?: 1f
                                    )
                                )
                            } else {
                                template
                            }
                            boardStage?.setLiveInk(liveInk)
                        }
                        fun appendInk(screen: Offset, pressure: Float) {
                            val world = CanvasTransform.screenToWorld(
                                screenPoint = screen,
                                scale = canvasScale,
                                offset = Offset(canvasOffsetX, canvasOffsetY)
                            )
                            if (youtubeWindowAt(viewModel.state.value.strokes, world) != null) return
                            val last = inkPoints.lastOrNull()
                            if (last != null) {
                                val dx = world.x - last.x
                                val dy = world.y - last.y
                                val gap = inkSampleGapPx(state.inkSampleGapMm, xdpi, canvasScale)
                                if (dx * dx + dy * dy < gap * gap) return
                            }
                            inkPoints.add(world)
                            inkPressures.add(pressure)
                            liveInk.extend(world)
                        }
                        fun eraseSample(world: Offset, screen: Offset, customRadius: Float? = null, publish: Boolean = true) {
                            if (youtubeWindowAt(viewModel.state.value.strokes, world) != null) return
                            val latest = viewModel.state.value
                            if (!eraserSession.active) {
                                eraserSession.active = true
                                eraserSession.changed = false
                                eraserSession.strokes = latest.strokes
                                eraserSession.targetSelectedIds = latest.selectedStrokeIds.toMutableSet()
                            }
                            val baseRadius = latest.eraserSize / canvasScale.coerceAtLeast(0.001f)
                            val radius = customRadius ?: baseRadius

                            val eraseModeToUse = if (erasingByHand) EraserMode.STANDARD else latest.eraserMode
                            val restrictSelection = latest.restrictEraserToSelection &&
                                eraserSession.targetSelectedIds.isNotEmpty()

                            val (updated, newSelectedIds) = StrokeEraser.applySelection(
                                strokes = eraserSession.strokes,
                                selectedIds = eraserSession.targetSelectedIds,
                                center = world,
                                radius = radius,
                                mode = eraseModeToUse,
                                restrictToSelection = restrictSelection
                            )
                            if (updated !== eraserSession.strokes) {
                                eraserSession.strokes = updated
                                eraserSession.targetSelectedIds = newSelectedIds.toMutableSet()
                                eraserSession.changed = true
                            }
                            if (!publish) return
                            eraserSession.cursor = screen
                            boardStage?.showGestureStrokes(eraserSession.strokes)
                            val cursorPx = if (customRadius != null) {
                                customRadius * canvasScale.coerceAtLeast(0.001f)
                            } else {
                                latest.eraserSize
                            }
                            boardStage?.showEraserCursor(screen.x, screen.y, cursorPx)
                        }
                        fun eraseAlong(world: Offset, screen: Offset, customRadius: Float?) {
                            val fromW = lastEraseWorld
                            val fromS = lastEraseScreen
                            if (fromW == null || fromS == null) {
                                eraseSample(world, screen, customRadius)
                            } else {
                                val dx = world.x - fromW.x
                                val dy = world.y - fromW.y
                                val dist = hypot(dx, dy)
                                val radius = customRadius ?: (viewModel.state.value.eraserSize / canvasScale.coerceAtLeast(0.001f))
                                val step = (radius * 0.45f).coerceAtLeast(0.8f)
                                val count = if (dist <= step) 1 else (dist / step).toInt().coerceIn(1, 24)
                                for (i in 1..count) {
                                    val t = i / count.toFloat()
                                    eraseSample(
                                        Offset(fromW.x + dx * t, fromW.y + dy * t),
                                        Offset(fromS.x + (screen.x - fromS.x) * t, fromS.y + (screen.y - fromS.y) * t),
                                        customRadius,
                                        publish = i == count
                                    )
                                }
                            }
                            lastEraseWorld = world
                            lastEraseScreen = screen
                        }
                        if (erasing) {
                            eraseAlong(downWorld, down.position, customEraserRadius)
                        }
                        var isDraggingSelection = false
                        var isDraggingDocument = false
                        var selectingBox = false
                        var strokeHit = false
                        var resizeStrokeId: String? = null
                        var resizeHandle: ShapeHandleHit? = null
                        var resizeInitialBounds: Rect? = null
                        var activeWebInteractId: String? = null
                        var webGestureDownTime = 0L
                        var groupResizeHandle: ShapeHandle? = null
                        var groupResizeInitialBounds: Rect? = null
                        val mathGesture = MathGesture()
                        val mathHit = hitTestPlacedTools(mathTools, down.position)
                        val straightedge = if (mathHit != null) {
                            null
                        } else if (activeTool != WhiteboardTool.HAND && activeTool != WhiteboardTool.ERASER) {
                            rulerForStraightedge(mathTools, down.position)
                        } else {
                            null
                        }
                        if (mathHit != null) {
                            writingNow = false
                            activeTracks.clear()
                            finishedMultiStrokes.clear()
                            liveInk.stroke = null
                            liveInk.predicted = null
                            boardStage?.setLiveInk(null)
                            boardStage?.clearLiveStrokes()
                            rulerLivePreview = null
                        }
                        if (mathHit != null) {
                            val tool = mathHit.tool
                            if (mathHit.zone == MathToolZone.CLOSE) {
                                removeMathTool(tool.id)
                                rulerUnitMenuState = null
                                val toolName = tool.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
                                Toast.makeText(context, "$toolName closed", Toast.LENGTH_SHORT).show()
                                mathGesture.reset()
                            } else if (mathHit.zone == MathToolZone.RULER_RESET_ROTATE) {
                                replaceMathTool(tool.copy(rotationDeg = 0f))
                                mathGesture.reset()
                            } else if (mathHit.zone == MathToolZone.RULER_UNIT_DROPDOWN) {
                                val half = tool.span / 2f
                                val halfT = 48f
                                val localBtn = Offset(half - 110f, halfT - 22f)
                                val screenPos = toCanvasPoint(localBtn, tool.center, tool.rotationDeg)
                                rulerUnitMenuState = if (rulerUnitMenuState?.first == tool.id) null else (tool.id to screenPos)
                                mathGesture.reset()
                            } else {
                                rulerUnitMenuState = null
                                mathGesture.toolId = tool.id
                            mathGesture.zone = mathHit.zone
                            mathGesture.draggingPositiveEnd = mathHit.zone == MathToolZone.ROTATE_POSITIVE
                            if (mathHit.zone == MathToolZone.ROTATE_POSITIVE || mathHit.zone == MathToolZone.ROTATE_NEGATIVE) {
                                mathGesture.pivot = endPoint(tool, positive = !mathGesture.draggingPositiveEnd)
                            }
                            if (mathHit.zone == MathToolZone.PENCIL) {
                                mathGesture.pivot = tool.center
                                mathGesture.startSpan = tool.span
                                mathGesture.startAngleDeg = tool.rotationDeg
                                mathGesture.lastAngleDeg = tool.rotationDeg
                                mathGesture.sweepDeg = 0f
                            }
                            if (mathHit.zone == MathToolZone.SCALE) {
                                mathGesture.startSpan = tool.span
                                mathGesture.startToolScale = tool.toolScale
                                mathGesture.startAngleDeg = tool.rotationDeg
                                val initX = down.position.x - tool.center.x
                                val initY = down.position.y - tool.center.y
                                val initDist = hypot(initX, initY).coerceAtLeast(15f)
                                mathGesture.startDist = initDist
                                mathGesture.initialRay = Offset(initX / initDist, initY / initDist)
                                val angle = protractorAngle(tool, down.position)
                                if (angle != null) replaceMathTool(tool.copy(markedAngleDeg = angle))
                            }
                            if (mathHit.zone == MathToolZone.ANGLE_ARM) {
                                val local = toLocal(down.position, tool.center, tool.rotationDeg)
                                val a = (atan2(-local.y, local.x) * (180f / Math.PI.toFloat())).coerceIn(0f, 180f)
                                replaceMathTool(tool.copy(pointerAngleDeg = kotlin.math.round(a * 10f) / 10f))
                            }
                            if (mathHit.zone == MathToolZone.ROTATE) {
                                if (tool.kind == MathToolKind.COMPASS) {
                                    mathGesture.pivot = tool.center
                                }
                                mathGesture.startAngleDeg = tool.rotationDeg
                                val radToDeg = 180f / Math.PI.toFloat()
                                mathGesture.lastAngleDeg = atan2(down.position.y - tool.center.y, down.position.x - tool.center.x) * radToDeg
                                mathGesture.sweepDeg = 0f
                            }
                            if (mathHit.zone == MathToolZone.SPREAD) {
                                mathGesture.startSpan = tool.span
                                mathGesture.startToolScale = tool.toolScale
                                mathGesture.startAngleDeg = tool.rotationDeg
                                mathGesture.startDist = hypot(down.position.x - tool.center.x, down.position.y - tool.center.y).coerceAtLeast(10f)
                            }
                            }
                        } else if (straightedge != null) {
                            mathGesture.rulerDrawing = true
                            mathGesture.toolId = straightedge.id
                            mathGesture.drawDir = direction(straightedge.rotationDeg)
                            mathGesture.rulerEdgeSign = rulerEdgeForPoint(straightedge, down.position)

                            val snappedStartScreen = snapToRulerEdge(straightedge, down.position, mathGesture.rulerEdgeSign, pxPerCm)
                            val snappedStartWorld = CanvasTransform.screenToWorld(
                                snappedStartScreen,
                                canvasScale,
                                Offset(canvasOffsetX, canvasOffsetY)
                            )
                            val strokeColor = if (state.selectedColor != 0) state.selectedColor else (if (state.isDarkCanvas) 0xFFFFFFFF.toInt() else 0xFF1E293B.toInt())
                            val strokeWidth = if (state.strokeWidth > 0f) state.strokeWidth else 6f
                            val newStroke = Stroke(
                                points = listOf(snappedStartWorld, snappedStartWorld),
                                colorValue = strokeColor,
                                strokeWidth = strokeWidth,
                                isHighlighter = activeTool == WhiteboardTool.HIGHLIGHTER,
                                strokeType = if (activeTool == WhiteboardTool.HIGHLIGHTER) StrokeType.HIGHLIGHTER else StrokeType.LINE,
                                showDimensions = state.showShapeDimensions
                            )
                            shapePoints = newStroke.points
                            viewModel.startStroke(newStroke)
                            liveInk.stroke = newStroke
                            boardStage?.setLiveInk(liveInk)
                            rulerLivePreview = snappedStartScreen to snappedStartScreen
                            val perp = perpendicular(straightedge.rotationDeg)
                            val readoutPos = snappedStartScreen + perp * (mathGesture.rulerEdgeSign * 38f)
                            val initialReadout = formatMeasurement(0f, pxPerCm, straightedge.rulerUnit)
                            mathReadout = "Line: $initialReadout" to readoutPos
                        }

                        if (state.selectedStrokeIds.isNotEmpty() && activeTool != WhiteboardTool.SELECT && activeTool != WhiteboardTool.LASSO && !erasing) {
                            viewModel.clearSelection()
                        }

                        if (mathHit == null && straightedge == null) when (activeTool) {
                            WhiteboardTool.HAND -> {
                                // Hand pan mode
                            }
                            WhiteboardTool.SELECT -> {
                                val handleSlop = 36f / canvasScale.coerceAtLeast(0.001f)
                                val moveSlop = 36f / canvasScale.coerceAtLeast(0.001f)
                                val selectedStrokes = if (state.selectedStrokeIds.isNotEmpty()) {
                                    viewModel.state.value.strokes.filter { it.id in state.selectedStrokeIds }
                                } else emptyList()
                                val isLockedSelection = selectedStrokes.isNotEmpty() && selectedStrokes.all { it.stickerKind.contains(":locked") }
                                val isMultiSelection = selectedStrokes.size > 1
                                val isStickerOnly = selectedStrokes.isNotEmpty() && selectedStrokes.all { it.strokeType == StrokeType.STICKER }
                                val boundsHandleSlop = (if (isStickerOnly) 20f else 18f) / canvasScale.coerceAtLeast(0.001f)
                                val groupHit = if (selectedStrokes.isNotEmpty() && !isLockedSelection) {
                                    hitSelectionBoundsHandle(selectedStrokes, downWorld, boundsHandleSlop)
                                } else null
                                val headerH = (44f * context.resources.displayMetrics.density) / canvasScale.coerceAtLeast(0.001f)

                                fun beginWebOrDrag(hit: com.avitrisphare.whiteboard.domain.model.Stroke) {
                                    if (hit.strokeType == StrokeType.WEB_EMBED || hit.strokeType == StrokeType.VIDEO) {
                                        val hb = strokeSelectionBounds(hit)
                                        if (downWorld.y > hb.top + headerH) {
                                            activeWebInteractId = hit.id
                                            webGestureDownTime = android.os.SystemClock.uptimeMillis()
                                            boardStage?.dispatchTouchToMedia(
                                                hit.id,
                                                MotionEvent.ACTION_DOWN,
                                                down.position.x,
                                                down.position.y,
                                                webGestureDownTime,
                                                webGestureDownTime
                                            )
                                        } else if (!hit.stickerKind.contains(":locked")) {
                                            isDraggingSelection = true
                                        }
                                    } else if (!hit.stickerKind.contains(":locked")) {
                                        isDraggingSelection = true
                                    }
                                }

                                if (groupHit != null) {
                                    groupResizeHandle = groupHit.first
                                    groupResizeInitialBounds = groupHit.second
                                    viewModel.beginSelectionScale()
                                    selectionToolbarDismissed = true
                                } else {
                                    val selectedHandle = if (!isLockedSelection && !isMultiSelection) {
                                        selectedStrokes.firstNotNullOfOrNull { stroke ->
                                            val slop = if (isMindMapNode(stroke)) 18f / canvasScale.coerceAtLeast(0.001f) else handleSlop
                                            hitShapeHandle(stroke, downWorld, slop)?.let { stroke.id to it }
                                        }
                                    } else null
                                    if (selectedHandle != null) {
                                        resizeStrokeId = selectedHandle.first
                                        resizeHandle = selectedHandle.second
                                        val targetStroke = selectedStrokes.first { it.id == selectedHandle.first }
                                        resizeInitialBounds = targetStroke.bounds
                                        selectionToolbarDismissed = true
                                    } else {
                                        val isMultiSelection = selectedStrokes.size > 1
                                        var groupLeft = Float.POSITIVE_INFINITY
                                        var groupTop = Float.POSITIVE_INFINITY
                                        var groupRight = Float.NEGATIVE_INFINITY
                                        var groupBottom = Float.NEGATIVE_INFINITY
                                        for (stroke in selectedStrokes) {
                                            val b = strokeSelectionBounds(stroke)
                                            groupLeft = minOf(groupLeft, b.left)
                                            groupTop = minOf(groupTop, b.top)
                                            groupRight = maxOf(groupRight, b.right)
                                            groupBottom = maxOf(groupBottom, b.bottom)
                                        }
                                        val hitGroupBounds = isMultiSelection && groupLeft < groupRight &&
                                            downWorld.x >= groupLeft - moveSlop && downWorld.x <= groupRight + moveSlop &&
                                            downWorld.y >= groupTop - moveSlop && downWorld.y <= groupBottom + moveSlop
                                        val hitSelected = hitGroupBounds || (selectedStrokes.isNotEmpty() && selectedStrokes.any { stroke ->
                                            val b = strokeSelectionBounds(stroke)
                                            downWorld.x >= b.left - moveSlop && downWorld.x <= b.right + moveSlop &&
                                            downWorld.y >= b.top - moveSlop && downWorld.y <= b.bottom + moveSlop
                                        })
                                        if (hitSelected) {
                                            if (!isLockedSelection) {
                                                val selectedWeb = selectedStrokes.singleOrNull { it.strokeType == StrokeType.WEB_EMBED || it.strokeType == StrokeType.VIDEO }
                                                if (selectedWeb != null) {
                                                    beginWebOrDrag(selectedWeb)
                                                } else {
                                                    isDraggingSelection = true
                                                }
                                            }
                                        } else {
                                            if (lineConnectionSourceNodeId != null) {
                                                val hit = viewModel.strokeAt(downWorld)
                                                if (hit != null && isMindMapNode(hit) && hit.id != lineConnectionSourceNodeId) {
                                                    viewModel.connectMindmapBoxes(lineConnectionSourceNodeId!!, hit.id)
                                                    viewModel.selectStroke(hit.id)
                                                }
                                                lineConnectionSourceNodeId = null
                                                lineConnectionPointerWorld = null
                                                return@awaitEachGesture
                                            }
                                            val hit = viewModel.strokeAt(downWorld)
                                            strokeHit = hit != null
                                            if (hit != null) {
                                                if (hit.id !in state.selectedStrokeIds) {
                                                    viewModel.selectStroke(hit.id)
                                                }
                                                beginWebOrDrag(hit)
                                            } else {
                                                viewModel.clearSelection()
                                                val currentDoc = state.document
                                                val isInsidePdf = if (currentDoc != null && state.splitCount <= 1) {
                                                    val docW = if (currentDoc.pageWidth > 0f) currentDoc.pageWidth else 1600f
                                                    val docH = if (currentDoc.pageHeight > 0f) currentDoc.pageHeight else 2262f
                                                    val frameScale = state.documentFrameScale
                                                    val docLeft = state.documentFrameX
                                                    val docTop = state.documentFrameY
                                                    val docRight = docLeft + docW * frameScale
                                                    val docBottom = docTop + docH * frameScale
                                                    downWorld.x in docLeft..docRight && downWorld.y in docTop..docBottom
                                                } else false

                                                if (isInsidePdf) {
                                                    isDraggingDocument = true
                                                } else {
                                                    selectingBox = true
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            WhiteboardTool.BUCKET_FILL -> {
                                viewModel.bucketFillAt(downWorld, state.selectedColor)
                            }
                            WhiteboardTool.LASSO -> {
                                if (state.selectedStrokeIds.isNotEmpty()) {
                                    val handleSlop = 36f / canvasScale.coerceAtLeast(0.001f)
                                    val moveSlop = 24f / canvasScale.coerceAtLeast(0.001f)
                                    val selectedStrokes = viewModel.state.value.strokes.filter { it.id in state.selectedStrokeIds }
                                    val isLocked = selectedStrokes.isNotEmpty() && selectedStrokes.all { it.stickerKind.contains(":locked") }
                                    val isMultiSelection = selectedStrokes.size > 1
                                    val selectedHandle = if (!isLocked && !isMultiSelection) {
                                        selectedStrokes.firstNotNullOfOrNull { stroke ->
                                            val slop = if (isMindMapNode(stroke)) 18f / canvasScale.coerceAtLeast(0.001f) else handleSlop
                                            hitShapeHandle(stroke, downWorld, slop)?.let { stroke.id to it }
                                        }
                                    } else null
                                    if (selectedHandle != null) {
                                        resizeStrokeId = selectedHandle.first
                                        resizeHandle = selectedHandle.second
                                        val targetStroke = selectedStrokes.first { it.id == selectedHandle.first }
                                        resizeInitialBounds = targetStroke.bounds
                                        selectionToolbarDismissed = true
                                    } else {
                                        val selectedWeb = selectedStrokes.singleOrNull { it.strokeType == StrokeType.WEB_EMBED || it.strokeType == StrokeType.VIDEO }
                                        val headerH = (44f * context.resources.displayMetrics.density) / canvasScale.coerceAtLeast(0.001f)
                                        if (selectedWeb != null) {
                                            val b = strokeSelectionBounds(selectedWeb)
                                            val inBounds = downWorld.x >= b.left && downWorld.x <= b.right && downWorld.y >= b.top && downWorld.y <= b.bottom
                                            if (inBounds) {
                                                if (downWorld.y <= b.top + headerH) {
                                                    if (!isLocked) isDraggingSelection = true
                                                } else {
                                                    activeWebInteractId = selectedWeb.id
                                                    webGestureDownTime = android.os.SystemClock.uptimeMillis()
                                                    boardStage?.dispatchTouchToMedia(
                                                        selectedWeb.id,
                                                        MotionEvent.ACTION_DOWN,
                                                        down.position.x,
                                                        down.position.y,
                                                        webGestureDownTime,
                                                        webGestureDownTime
                                                    )
                                                }
                                            } else {
                                                viewModel.clearSelection()
                                                lassoPoints = listOf(downWorld)
                                            }
                                        } else {
                                            val hitInsideLasso = lassoSelectionPath != null && LassoCutEngine.pointInPolygon(downWorld, lassoSelectionPath!!)
                                            val hitSelected = hitInsideLasso || (selectedStrokes.isNotEmpty() && selectedStrokes.any { stroke ->
                                                val b = strokeSelectionBounds(stroke)
                                                downWorld.x >= b.left - moveSlop && downWorld.x <= b.right + moveSlop &&
                                                downWorld.y >= b.top - moveSlop && downWorld.y <= b.bottom + moveSlop
                                            })
                                            if (hitSelected) {
                                                if (!isLocked) isDraggingSelection = true
                                            } else {
                                                viewModel.clearSelection()
                                                lassoSelectionPath = null
                                                lassoPoints = listOf(downWorld)
                                            }
                                        }
                                    }
                                } else {
                                    lassoPoints = listOf(downWorld)
                                }
                            }
                            WhiteboardTool.LASER -> {
                                viewModel.startLaser(downWorld)
                            }
                            WhiteboardTool.SNIP -> {
                                when (snipMode) {
                                    SnipMode.RECTANGLE, SnipMode.SQUARE -> {
                                        snipStartPoint = downWorld
                                        snipSelectionRect = Rect(downWorld.x, downWorld.y, downWorld.x, downWorld.y)
                                        snipFreeformPoints.clear()
                                    }
                                    SnipMode.FREEFORM -> {
                                        snipStartPoint = downWorld
                                        snipFreeformPoints.clear()
                                        snipFreeformPoints.add(downWorld)
                                        snipSelectionRect = null
                                    }
                                    SnipMode.FULL_CANVAS -> {
                                        val viewport = CanvasTransform.calculateViewportWorldBounds(
                                            viewportSize = canvasSize,
                                            scale = canvasScale,
                                            offset = Offset(canvasOffsetX, canvasOffsetY)
                                        )
                                        val inserted = viewModel.executeUniversalSnip(viewport, null, SnipMode.FULL_CANVAS, viewport)
                                        if (inserted != null) {
                                            lassoSelectionPath = null
                                            selectionToolbarDismissed = false
                                            Toast.makeText(context, context.getString(R.string.snip_captured_toast), Toast.LENGTH_SHORT).show()
                                        }
                                        snipStartPoint = null
                                        snipSelectionRect = null
                                        snipFreeformPoints.clear()
                                    }
                                }
                            }
                            WhiteboardTool.TEXT -> {
                                if (youtubeWindowAt(viewModel.state.value.strokes, downWorld) == null) {
                                    pendingWorldPoint = downWorld
                                    textInputValue = ""
                                    showTextInputDialog = true
                                }
                            }
                            WhiteboardTool.ERASER -> eraseSample(downWorld, down.position)
                            WhiteboardTool.SPOTLIGHT -> spotlightCenter = down.position
                            WhiteboardTool.SHADE -> {
                                if (!curtainState.isVisible) {
                                    curtainState = curtainState.copy(isVisible = true)
                                }
                            }
                            WhiteboardTool.MAGNIFIER -> boardStage?.showMagnifier(down.position.x, down.position.y)
                            WhiteboardTool.PEN,
                            WhiteboardTool.MATH_PEN,
                            WhiteboardTool.PENCIL,
                            WhiteboardTool.MARKER,
                            WhiteboardTool.HIGHLIGHTER,
                            WhiteboardTool.BRUSH -> if (writingNow) publishInk()
                            WhiteboardTool.RECTANGLE,
                            WhiteboardTool.DIAMOND,
                            WhiteboardTool.CIRCLE,
                            WhiteboardTool.ARROW,
                            WhiteboardTool.LINE,
                            WhiteboardTool.FRAME,
                            WhiteboardTool.TRIANGLE,
                            WhiteboardTool.STAR,
                            WhiteboardTool.ELLIPSE,
                            WhiteboardTool.SQUARE,
                            WhiteboardTool.HEXAGON,
                            WhiteboardTool.ROUND_RECT,
                            WhiteboardTool.CUBE,
                            WhiteboardTool.CYLINDER,
                            WhiteboardTool.CONE,
                            WhiteboardTool.PYRAMID,
                            WhiteboardTool.SHAPE -> {
                                if (youtubeWindowAt(viewModel.state.value.strokes, downWorld) != null) {
                                    // Shapes cannot be started on a YouTube window.
                                } else {
                                val sType = when (activeTool) {
                                    WhiteboardTool.RECTANGLE -> StrokeType.RECTANGLE
                                    WhiteboardTool.DIAMOND -> StrokeType.DIAMOND
                                    WhiteboardTool.CIRCLE -> StrokeType.CIRCLE
                                    WhiteboardTool.ARROW -> StrokeType.ARROW
                                    WhiteboardTool.LINE -> StrokeType.LINE
                                    WhiteboardTool.FRAME -> StrokeType.FRAME
                                    WhiteboardTool.TRIANGLE -> StrokeType.TRIANGLE
                                    WhiteboardTool.STAR -> StrokeType.STAR
                                    WhiteboardTool.ELLIPSE -> StrokeType.ELLIPSE
                                    WhiteboardTool.SQUARE -> StrokeType.SQUARE
                                    WhiteboardTool.HEXAGON -> StrokeType.HEXAGON
                                    WhiteboardTool.ROUND_RECT -> StrokeType.ROUND_RECT
                                    WhiteboardTool.CUBE -> StrokeType.CUBE
                                    WhiteboardTool.CYLINDER -> StrokeType.CYLINDER
                                    WhiteboardTool.CONE -> StrokeType.CONE
                                    WhiteboardTool.PYRAMID -> StrokeType.PYRAMID
                                    WhiteboardTool.SHAPE -> latestState.activeShapeType
                                    else -> StrokeType.PEN
                                }
                                val supportsRadius = ALL_SHAPES.firstOrNull { it.strokeType == sType }?.supportsRadius == true
                                val newStroke = Stroke(
                                    points = listOf(downWorld, downWorld),
                                    colorValue = if (activeTool == WhiteboardTool.SHAPE) latestState.shapeBorderColor else activeInkColor,
                                    fillColor = if (activeTool == WhiteboardTool.SHAPE) latestState.shapeFillColor else latestState.fillColor,
                                    strokeWidth = if (activeTool == WhiteboardTool.SHAPE) latestState.strokeWidth else activeInkWidth,
                                    strokeType = sType,
                                    opacity = if (activeTool == WhiteboardTool.SHAPE) latestState.shapeOpacity else 1f,
                                    cornerRadius = if (activeTool == WhiteboardTool.SHAPE && supportsRadius) latestState.shapeCornerRadius else 0f,
                                    showDimensions = latestState.showShapeDimensions
                                )
                                shapePoints = newStroke.points
                                viewModel.startStroke(newStroke)
                                }
                            }
                            else -> {}
                        }

                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            val anyStylusPressed = pressed.any { it.isStylusPointer() }
                            val realPressed = pressed.filter { change ->
                                if (change.rejectedPalm(stylusDrawing = anyStylusPressed)) {
                                    change.consume()
                                    false
                                } else {
                                    true
                                }
                            }
                            if (!anyStylusPressed) {
                                val hand = realPressed.firstOrNull { it.isHandEraser(latestState.currentTool) || (erasingByHand && !it.isStylusPointer() && !it.isMousePointer()) }
                                if (hand != null && (latestState.currentTool in WRITING_TOOLS || latestState.currentTool == WhiteboardTool.ERASER || erasing)) {
                                    if (!erasing && writingNow && !penCommittedForPalm) {
                                        if (inkPoints.size >= 2 && inkTemplate != null) {
                                            val finishedWidth = if (stylusDraw) {
                                                stylusPressureWidth(activeInkWidth, inkPressures.average().toFloat())
                                            } else {
                                                activeInkWidth
                                            }
                                            viewModel.commitStroke(
                                                inkTemplate.copy(
                                                    points = ArrayList(inkPoints),
                                                    pointPressures = ArrayList(inkPressures),
                                                    strokeWidth = finishedWidth
                                                )
                                            )
                                        }
                                        liveInk.stroke = null
                                        liveInk.predicted = null
                                        boardStage?.setLiveInk(null)
                                        penCommittedForPalm = true
                                    }
                                    erasing = true
                                    erasingByHand = true
                                }
                            }
                            fingerScratch.clear()
                            for (change in realPressed) {
                                if (!change.isStylusPointer()) fingerScratch.add(change)
                            }
                            if (fingerScratch.size > fingerPeak) fingerPeak = fingerScratch.size

                            val isMultiTouch = !anyStylusPressed && (fingerScratch.size >= 2 || wasMultiTouch)
                            if (isMultiTouch && !(writingNow && latestState.isMultiTouchEnabled)) {
                                if (!wasMultiTouch) {
                                    wasMultiTouch = true
                                    activeTracks.clear()
                                    finishedMultiStrokes.clear()
                                    boardStage?.clearLiveStrokes()
                                    if (writingNow) {
                                        liveInk.stroke = null
                                        liveInk.predicted = null
                                        boardStage?.setLiveInk(null)
                                        viewModel.cancelCurrentStroke()
                                    }
                                    if (isShapeActive || activeTool in listOf(
                                            WhiteboardTool.RECTANGLE,
                                            WhiteboardTool.DIAMOND,
                                            WhiteboardTool.CIRCLE,
                                            WhiteboardTool.ARROW,
                                            WhiteboardTool.LINE,
                                            WhiteboardTool.FRAME,
                                            WhiteboardTool.TRIANGLE,
                                            WhiteboardTool.STAR,
                                            WhiteboardTool.ELLIPSE,
                                            WhiteboardTool.SQUARE,
                                            WhiteboardTool.HEXAGON,
                                            WhiteboardTool.ROUND_RECT,
                                            WhiteboardTool.CUBE,
                                            WhiteboardTool.CYLINDER,
                                            WhiteboardTool.CONE,
                                            WhiteboardTool.PYRAMID,
                                            WhiteboardTool.SHAPE
                                        )
                                    ) {
                                        shapePoints = emptyList()
                                        viewModel.cancelCurrentStroke()
                                    }
                                    if (selectingBox) {
                                        selectingBox = false
                                        boardStage?.setMarquee(null, null)
                                    }
                                    if (lassoPoints.isNotEmpty()) {
                                        lassoPoints = emptyList()
                                    }
                                    if (erasing) {
                                        eraserSession.active = false
                                        eraserSession.changed = false
                                        boardStage?.clearGestureStrokes()
                                        boardStage?.hideEraserCursor()
                                    }
                                }

                                val centroid = if (fingerScratch.isNotEmpty()) {
                                    var sumX = 0f
                                    var sumY = 0f
                                    for (f in fingerScratch) {
                                        sumX += f.position.x
                                        sumY += f.position.y
                                    }
                                    Offset(sumX / fingerScratch.size, sumY / fingerScratch.size)
                                } else {
                                    prevPosition
                                }

                                if (gestureStart == null) {
                                    gestureStart = centroid
                                    gestureEnd = centroid
                                } else {
                                    val travel = (centroid - gestureStart!!).getDistance()
                                    if (travel > gestureTravel) gestureTravel = travel
                                    gestureEnd = centroid
                                }

                                val pinchedTool = if (fingerScratch.size != 2) {
                                    null
                                } else {
                                    mathGesture.toolId?.let { id -> mathTools.find { it.id == id } }
                                        ?: hitTestPlacedTools(mathTools, centroid)?.tool
                                }

                                if (pinchedTool != null) {
                                    mathGesture.twoFinger = true
                                    mathGesture.rulerDrawing = false
                                    mathGesture.arcMode = false
                                    viewModel.cancelCurrentStroke()
                                    rulerLivePreview = null
                                    val pan = event.calculatePan()
                                    val rotation = event.calculateRotation()
                                    val zoom = event.calculateZoom()
                                    val newSpan = if (zoom != 1f && (pinchedTool.kind == MathToolKind.RULER || pinchedTool.kind == MathToolKind.COMPASS)) {
                                        (pinchedTool.span * zoom).coerceIn(180f, 3600f)
                                    } else pinchedTool.span
                                    val updated = translateAndRotate(
                                        pinchedTool.copy(span = newSpan),
                                        pan,
                                        rotation
                                    )
                                    replaceMathTool(updated)
                                    if (updated.kind == MathToolKind.RULER) {
                                        val deg = ((updated.rotationDeg % 360f + 360f) % 360f).roundToInt()
                                        mathReadout = "${formatMeasurement(updated.span, pxPerCm, updated.rulerUnit)} - ${deg}\u00B0" to centroid + Offset(0f, -42f)
                                    } else {
                                        mathReadout = null
                                    }
                                } else if (fingerScratch.size == 2 && fingerPeak <= 2 && mathGesture.toolId == null && preMathHit == null) {
                                    val f0 = fingerScratch[0]
                                    val f1 = fingerScratch[1]

                                    if (f0.previousPressed && f1.previousPressed) {
                                        val curCentroid = (f0.position + f1.position) / 2f
                                        val prevCentroid = (f0.previousPosition + f1.previousPosition) / 2f
                                        val panDelta = curCentroid - prevCentroid

                                        val curDist = (f0.position - f1.position).getDistance()
                                        val prevDist = (f0.previousPosition - f1.previousPosition).getDistance()
                                        val rawZoom = if (prevDist > 1f && curDist > 1f) curDist / prevDist else 1f
                                        val zoomFactor = rawZoom.coerceIn(0.5f, 2.0f)

                                        val targetScale = (gestureScale * zoomFactor).coerceIn(CanvasTransform.MIN_SCALE, CanvasTransform.MAX_SCALE)
                                        val newOffset = CanvasTransform.calculatePivotZoomOffset(
                                            oldScale = gestureScale,
                                            newScale = targetScale,
                                            oldOffset = Offset(gestureOffsetX, gestureOffsetY),
                                            centroid = curCentroid,
                                            panDelta = panDelta
                                        )

                                        gestureScale = targetScale
                                        gestureOffsetX = newOffset.x
                                        gestureOffsetY = newOffset.y
                                        canvasScale = gestureScale
                                        canvasOffsetX = gestureOffsetX
                                        canvasOffsetY = gestureOffsetY
                                        transformMoved = true
                                        boardStage?.previewTransform(canvasScale, canvasOffsetX, canvasOffsetY)
                                    }
                                }
                                prevPosition = centroid
                                event.changes.forEach { it.consume() }
                                continue
                            }

                            if (writingNow) {
                                val gap = inkSampleGapPx(state.inkSampleGapMm, xdpi, canvasScale)
                                for (change in event.changes) {
                                    if (change.pressed) {
                                        if (change.rejectedPalm(stylusDrawing = anyStylusPressed)) {
                                            change.consume()
                                            continue
                                        }
                                        var track = activeTracks[change.id.value]
                                        if (track == null) {
                                            track = inkTrackFor(change)
                                            activeTracks[change.id.value] = track
                                        } else {
                                            val pressure = if (track.isStylus) stylusPressure(change.pressure) else change.inkPressure()
                                            change.historical.forEach { sample ->
                                                val sampleWorld = CanvasTransform.screenToWorld(
                                                    screenPoint = sample.position,
                                                    scale = canvasScale,
                                                    offset = Offset(canvasOffsetX, canvasOffsetY)
                                                )
                                                track.addPoint(sampleWorld, pressure, gap)
                                            }
                                            val curWorld = CanvasTransform.screenToWorld(
                                                screenPoint = change.position,
                                                scale = canvasScale,
                                                offset = Offset(canvasOffsetX, canvasOffsetY)
                                            )
                                            track.addPoint(curWorld, pressure, gap)
                                        }
                                        prevPosition = change.position
                                        change.consume()
                                    } else if (change.previousPressed) {
                                        val lifted = activeTracks.remove(change.id.value)
                                        if (lifted != null && lifted.points.size >= 1) {
                                            finishedMultiStrokes.add(lifted.toFinalStroke())
                                        }
                                        change.consume()
                                    }
                                }
                                publishWritingLive()
                            } else {
                                val change = if (erasingByHand) {
                                    realPressed.firstOrNull { !it.isStylusPointer() && !it.isMousePointer() }
                                        ?: realPressed.firstOrNull { it.id == down.id }
                                } else {
                                    realPressed.firstOrNull { pointer ->
                                        val tool = touchContacts.toolType(pointer.id)
                                        tool == MotionEvent.TOOL_TYPE_STYLUS ||
                                            tool == MotionEvent.TOOL_TYPE_ERASER ||
                                            pointer.type == PointerType.Stylus ||
                                            pointer.type == PointerType.Eraser
                                    } ?: realPressed.firstOrNull { it.id == down.id } ?: realPressed.firstOrNull()
                                }
                                if (change != null) {
                                    val curWorld = CanvasTransform.screenToWorld(
                                        screenPoint = change.position,
                                        scale = canvasScale,
                                        offset = Offset(canvasOffsetX, canvasOffsetY)
                                    )
                                    if (lineConnectionSourceNodeId != null) {
                                        lineConnectionPointerWorld = curWorld
                                    }

                                    if (mathGesture.toolId != null && !mathGesture.rulerDrawing) {
                                        val tool = mathTools.find { it.id == mathGesture.toolId }
                                        if (tool != null) {
                                            val dx = change.position.x - prevPosition.x
                                            val dy = change.position.y - prevPosition.y
                                            mathGesture.movedPx += Offset(dx, dy).getDistance()
                                            when (mathGesture.zone) {
                                                MathToolZone.MOVE -> replaceMathTool(tool.copy(center = Offset(tool.center.x + dx, tool.center.y + dy)))
                                                MathToolZone.ROTATE -> {
                                                    val radToDeg = 180f / Math.PI.toFloat()
                                                    val curAngle = atan2(change.position.y - tool.center.y, change.position.x - tool.center.x) * radToDeg
                                                    val delta = shortestAngleDelta(mathGesture.lastAngleDeg, curAngle)
                                                    mathGesture.lastAngleDeg = curAngle
                                                    val next = tool.copy(rotationDeg = tool.rotationDeg + delta)
                                                    replaceMathTool(next)
                                                    if (tool.kind == MathToolKind.COMPASS) {
                                                        mathGesture.sweepDeg += delta
                                                        if (kotlin.math.abs(mathGesture.sweepDeg) >= ARC_ANGLE_SLOP) {
                                                            mathGesture.arcMode = true
                                                            val worldPts = screenPointsToWorld(
                                                                compassArcScreenPoints(next, mathGesture.startAngleDeg, mathGesture.sweepDeg),
                                                                canvasScale,
                                                                Offset(canvasOffsetX, canvasOffsetY)
                                                            )
                                                            val arc = arcStroke(worldPts, state.selectedColor, state.strokeWidth)
                                                            if (viewModel.state.value.currentStroke == null) {
                                                                viewModel.startStroke(arc)
                                                            } else {
                                                                viewModel.updateStroke(worldPts)
                                                            }
                                                        }
                                                    }
                                                }
                                                MathToolZone.ANGLE_ARM -> {
                                                    val local = toLocal(change.position, tool.center, tool.rotationDeg)
                                                    var angle = atan2(-local.y, local.x) * (180f / Math.PI.toFloat())
                                                    if (angle < 0f) angle += 360f
                                                    val clamped = (kotlin.math.round(angle.coerceIn(0f, 180f) * 10f) / 10f)
                                                    replaceMathTool(tool.copy(pointerAngleDeg = clamped))
                                                }
                                                MathToolZone.SPREAD -> {
                                                    val newRadius = hypot(change.position.x - tool.center.x, change.position.y - tool.center.y)
                                                        .coerceIn(COMPASS_MIN_RADIUS, COMPASS_MAX_RADIUS)
                                                    replaceMathTool(tool.copy(span = newRadius))
                                                }
                                                MathToolZone.ROTATE_POSITIVE, MathToolZone.ROTATE_NEGATIVE -> {
                                                    val updated = if (tool.kind == MathToolKind.RULER) {
                                                        dragRulerEnd(tool, change.position, mathGesture.draggingPositiveEnd)
                                                    } else {
                                                        rotateToolByEnd(tool, change.position, mathGesture.draggingPositiveEnd)
                                                    }
                                                    replaceMathTool(updated)
                                                    val deg = ((updated.rotationDeg % 360f + 360f) % 360f).roundToInt()
                                                    val text = if (tool.kind == MathToolKind.RULER) {
                                                        "${formatMeasurement(updated.span, pxPerCm, updated.rulerUnit)} \u2022 $deg\u00B0"
                                                    } else {
                                                        "$deg\u00B0"
                                                    }
                                                    mathReadout = text to change.position + Offset(0f, -38f)
                                                }
                                                MathToolZone.PENCIL -> {
                                                    if (tool.kind == MathToolKind.COMPASS) {
                                                        val next = dragCompassPencil(tool, change.position, mathGesture)
                                                        val anchored = if (mathGesture.pivot != null) next.copy(center = mathGesture.pivot!!) else next
                                                        replaceMathTool(anchored)
                                                        if (mathGesture.arcMode) {
                                                            val worldPts = screenPointsToWorld(
                                                                compassArcScreenPoints(anchored, mathGesture.startAngleDeg, mathGesture.sweepDeg),
                                                                canvasScale,
                                                                Offset(canvasOffsetX, canvasOffsetY)
                                                            )
                                                            val arc = arcStroke(worldPts, state.selectedColor, state.strokeWidth)
                                                            if (viewModel.state.value.currentStroke == null) {
                                                                viewModel.startStroke(arc)
                                                            } else {
                                                                viewModel.updateStroke(worldPts)
                                                            }
                                                        }
                                                    }
                                                }
                                                MathToolZone.SCALE -> {
                                                    val curX = change.position.x - tool.center.x
                                                    val curY = change.position.y - tool.center.y
                                                    val u = mathGesture.initialRay
                                                    val projDist = if (mathGesture.startDist > 15f && (u.x != 0f || u.y != 0f)) {
                                                        curX * u.x + curY * u.y
                                                    } else {
                                                        hypot(curX, curY)
                                                    }
                                                    val effectiveDist = projDist.coerceAtLeast(0f)
                                                    val ratio = if (mathGesture.startDist > 15f) effectiveDist / mathGesture.startDist else 1f
                                                    if (tool.kind == MathToolKind.COMPASS) {
                                                        val newScale = (mathGesture.startToolScale * ratio).coerceIn(0.6f, 3.5f)
                                                        replaceMathTool(tool.copy(toolScale = newScale))
                                                    } else {
                                                        val maxSpan = when (tool.kind) {
                                                            MathToolKind.SET_SQUARE -> 1000f
                                                            MathToolKind.TRIANGLE -> 1000f
                                                            MathToolKind.PROTRACTOR -> 800f
                                                            MathToolKind.RULER -> 1800f
                                                            else -> 800f
                                                        }
                                                        val minSpan = when (tool.kind) {
                                                            MathToolKind.RULER -> 200f
                                                            else -> 120f
                                                        }
                                                        val newSpan = (mathGesture.startSpan * ratio).coerceIn(minSpan, maxSpan)
                                                        replaceMathTool(tool.copy(span = newSpan))
                                                    }
                                                }
                                                MathToolZone.CLOSE, MathToolZone.RULER_RESET_ROTATE, MathToolZone.RULER_UNIT_DROPDOWN, MathToolZone.DRAW_MODE_TOGGLE, MathToolZone.FLIP_HORIZONTAL, MathToolZone.ANGLE_MODE_1, MathToolZone.ANGLE_MODE_ARC_LEFT, MathToolZone.ANGLE_MODE_ARC, MathToolZone.ANGLE_MODE_2, MathToolZone.SIDE_1_PENCIL, MathToolZone.SIDE_2_PENCIL, MathToolZone.SIDE_3_PENCIL, MathToolZone.NONE -> Unit
                                            }
                                        }
                                    } else if (mathGesture.rulerDrawing) {
                                        val ruler = mathTools.find { it.id == mathGesture.toolId }
                                        if (ruler != null && shapePoints.isNotEmpty()) {
                                            val snappedStartWorld = shapePoints.first()
                                            val snappedCurrentScreen = snapToRulerEdge(ruler, change.position, mathGesture.rulerEdgeSign, pxPerCm)
                                            val snappedCurrentWorld = CanvasTransform.screenToWorld(
                                                snappedCurrentScreen,
                                                canvasScale,
                                                Offset(canvasOffsetX, canvasOffsetY)
                                            )
                                            shapePoints = listOf(snappedStartWorld, snappedCurrentWorld)
                                            viewModel.updateStroke(shapePoints)

                                            val strokeColor = if (state.selectedColor != 0) state.selectedColor else (if (state.isDarkCanvas) 0xFFFFFFFF.toInt() else 0xFF1E293B.toInt())
                                            val strokeWidth = if (state.strokeWidth > 0f) state.strokeWidth else 6f
                                            val liveStroke = Stroke(
                                                id = viewModel.state.value.currentStroke?.id ?: "ruler_live",
                                                points = shapePoints,
                                                colorValue = strokeColor,
                                                strokeWidth = strokeWidth,
                                                isHighlighter = activeTool == WhiteboardTool.HIGHLIGHTER,
                                                strokeType = if (activeTool == WhiteboardTool.HIGHLIGHTER) StrokeType.HIGHLIGHTER else StrokeType.LINE
                                            )
                                            liveInk.stroke = liveStroke
                                            boardStage?.setLiveInk(liveInk)

                                            val snappedStartScreen = CanvasTransform.worldToScreen(
                                                snappedStartWorld,
                                                canvasScale,
                                                Offset(canvasOffsetX, canvasOffsetY)
                                            )
                                            rulerLivePreview = snappedStartScreen to snappedCurrentScreen

                                            val segLengthPx = (snappedCurrentScreen - snappedStartScreen).getDistance()
                                            val lengthText = formatMeasurement(segLengthPx, pxPerCm, ruler.rulerUnit)

                                            val midScreen = (snappedStartScreen + snappedCurrentScreen) / 2f
                                            val readoutPos = if (ruler.kind == MathToolKind.RULER) {
                                                val perp = perpendicular(ruler.rotationDeg)
                                                midScreen + perp * (mathGesture.rulerEdgeSign * 38f)
                                            } else {
                                                midScreen + Offset(0f, -28f)
                                            }
                                            mathReadout = "Line: $lengthText" to readoutPos
                                        }
                                    } else if (activeTool == WhiteboardTool.HAND) {
                                        val panX = change.position.x - prevPosition.x
                                        val panY = change.position.y - prevPosition.y
                                        canvasOffsetX += panX
                                        canvasOffsetY += panY
                                        gestureOffsetX = canvasOffsetX
                                        gestureOffsetY = canvasOffsetY
                                        transformMoved = true
                                        boardStage?.previewTransform(canvasScale, canvasOffsetX, canvasOffsetY)
                                    } else if (activeWebInteractId != null) {
                                        val webId = activeWebInteractId
                                        boardStage?.dispatchTouchToMedia(
                                            webId ?: return@awaitEachGesture,
                                            MotionEvent.ACTION_MOVE,
                                            change.position.x,
                                            change.position.y,
                                            webGestureDownTime,
                                            android.os.SystemClock.uptimeMillis()
                                        )
                                    } else if (groupResizeHandle != null && groupResizeInitialBounds != null) {
                                        viewModel.scaleSelectedStrokes(groupResizeInitialBounds!!, groupResizeHandle!!, curWorld)
                                        val cur = viewModel.state.value
                                        boardStage?.syncPage(
                                            strokes = cur.strokes,
                                            background = cur.canvasBackground,
                                            showGrid = cur.showGrid,
                                            dark = cur.isDarkCanvas,
                                            scale = cur.scale,
                                            offsetX = cur.offsetX,
                                            offsetY = cur.offsetY,
                                            selected = cur.selectedStrokeIds,
                                            customBackgroundUri = cur.pageCustomBackgroundUris.getOrElse(cur.pageIndex) { "" },
                                            pageIndex = cur.pageIndex,
                                            customBackgroundColor = cur.customBackgroundColor
                                        )
                                    } else if (resizeStrokeId != null && resizeHandle != null && resizeInitialBounds != null) {
                                        viewModel.beginSelectionMove()
                                        viewModel.resizeStrokeWithInitialBounds(resizeStrokeId, resizeHandle, curWorld, resizeInitialBounds!!)
                                        val cur = viewModel.state.value
                                        boardStage?.syncPage(
                                            strokes = cur.strokes,
                                            background = cur.canvasBackground,
                                            showGrid = cur.showGrid,
                                            dark = cur.isDarkCanvas,
                                            scale = cur.scale,
                                            offsetX = cur.offsetX,
                                            offsetY = cur.offsetY,
                                            selected = cur.selectedStrokeIds,
                                            customBackgroundUri = cur.pageCustomBackgroundUris.getOrElse(cur.pageIndex) { "" },
                                            pageIndex = cur.pageIndex,
                                            customBackgroundColor = cur.customBackgroundColor
                                        )
                                    } else if (resizeStrokeId != null && resizeHandle != null) {
                                        viewModel.beginSelectionMove()
                                        viewModel.resizeStroke(resizeStrokeId, resizeHandle, curWorld)
                                        val cur = viewModel.state.value
                                        boardStage?.syncPage(
                                            strokes = cur.strokes,
                                            background = cur.canvasBackground,
                                            showGrid = cur.showGrid,
                                            dark = cur.isDarkCanvas,
                                            scale = cur.scale,
                                            offsetX = cur.offsetX,
                                            offsetY = cur.offsetY,
                                            selected = cur.selectedStrokeIds,
                                            customBackgroundUri = cur.pageCustomBackgroundUris.getOrElse(cur.pageIndex) { "" },
                                            pageIndex = cur.pageIndex,
                                            customBackgroundColor = cur.customBackgroundColor
                                        )
                                    } else if (activeTool == WhiteboardTool.SELECT && isDraggingDocument) {
                                        val prevWorld = CanvasTransform.screenToWorld(
                                            screenPoint = prevPosition,
                                            scale = canvasScale,
                                            offset = Offset(canvasOffsetX, canvasOffsetY)
                                        )
                                        val deltaX = curWorld.x - prevWorld.x
                                        val deltaY = curWorld.y - prevWorld.y
                                        val newX = state.documentFrameX + deltaX
                                        val newY = state.documentFrameY + deltaY
                                        viewModel.setDocumentFrame(newX, newY, state.documentFrameScale)
                                        boardStage?.setDocumentFrame(newX, newY, state.documentFrameScale)
                                    } else if (activeTool == WhiteboardTool.SELECT && selectingBox) {
                                        boardStage?.setMarquee(downWorld, curWorld)
                                    } else if ((activeTool == WhiteboardTool.SELECT || activeTool == WhiteboardTool.LASSO) && isDraggingSelection) {
                                        val prevWorld = CanvasTransform.screenToWorld(
                                            screenPoint = prevPosition,
                                            scale = canvasScale,
                                            offset = Offset(canvasOffsetX, canvasOffsetY)
                                        )
                                        val delta = Offset(curWorld.x - prevWorld.x, curWorld.y - prevWorld.y)
                                        viewModel.beginSelectionMove()
                                        viewModel.moveSelectedStrokes(delta)
                                        if (lassoSelectionPath != null) {
                                            lassoSelectionPath = lassoSelectionPath!!.map { it + delta }
                                        }
                                        val cur = viewModel.state.value
                                        boardStage?.syncPage(
                                            strokes = cur.strokes,
                                            background = cur.canvasBackground,
                                            showGrid = cur.showGrid,
                                            dark = cur.isDarkCanvas,
                                            scale = cur.scale,
                                            offsetX = cur.offsetX,
                                            offsetY = cur.offsetY,
                                            selected = cur.selectedStrokeIds,
                                            customBackgroundUri = cur.pageCustomBackgroundUris.getOrElse(cur.pageIndex) { "" },
                                            pageIndex = cur.pageIndex,
                                            hasLassoSelection = lassoSelectionPath != null,
                                            customBackgroundColor = cur.customBackgroundColor
                                        )
                                    } else if (activeTool == WhiteboardTool.LASER) {
                                        if (change.historical.isNotEmpty()) {
                                            val historicalWorld = change.historical.map { sample ->
                                                CanvasTransform.screenToWorld(
                                                    screenPoint = sample.position,
                                                    scale = canvasScale,
                                                    offset = Offset(canvasOffsetX, canvasOffsetY)
                                                )
                                            }
                                            viewModel.addLaserPoints(historicalWorld + curWorld)
                                        } else {
                                            viewModel.addLaserPoint(curWorld)
                                        }
                                    } else if (activeTool == WhiteboardTool.SNIP) {
                                        if (snipStartPoint != null) {
                                            val start = snipStartPoint!!
                                            when (snipMode) {
                                                SnipMode.RECTANGLE -> {
                                                    val left = minOf(start.x, curWorld.x)
                                                    val top = minOf(start.y, curWorld.y)
                                                    val right = maxOf(start.x, curWorld.x)
                                                    val bottom = maxOf(start.y, curWorld.y)
                                                    snipSelectionRect = Rect(left, top, right, bottom)
                                                }
                                                SnipMode.SQUARE -> {
                                                    val dx = curWorld.x - start.x
                                                    val dy = curWorld.y - start.y
                                                    val side = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                                                    val x2 = start.x + (if (dx >= 0) side else -side)
                                                    val y2 = start.y + (if (dy >= 0) side else -side)
                                                    snipSelectionRect = Rect(
                                                        minOf(start.x, x2),
                                                        minOf(start.y, y2),
                                                        maxOf(start.x, x2),
                                                        maxOf(start.y, y2)
                                                    )
                                                }
                                                SnipMode.FREEFORM -> {
                                                    val samples = change.historical.map { it.position } + change.position
                                                    val minGapSq = (5f / canvasScale.coerceAtLeast(0.2f)).let { it * it }
                                                    var last = snipFreeformPoints.lastOrNull()
                                                    val newPoints = ArrayList<Offset>()
                                                    for (sample in samples) {
                                                        val w = CanvasTransform.screenToWorld(sample, canvasScale, Offset(canvasOffsetX, canvasOffsetY))
                                                        if (last == null || (w - last).getDistanceSquared() >= minGapSq) {
                                                            newPoints.add(w)
                                                            last = w
                                                        }
                                                    }
                                                    if (newPoints.isNotEmpty()) {
                                                        snipFreeformPoints.addAll(newPoints)
                                                    }
                                                }
                                                SnipMode.FULL_CANVAS -> Unit
                                            }
                                        }
                                    } else if (activeTool == WhiteboardTool.LASSO && !isDraggingSelection && resizeStrokeId == null) {
                                        lassoPoints = lassoPoints + curWorld
                                    } else if (erasing) {
                                        val handPointer = change.isHandEraser(latestState.currentTool) || erasingByHand
                                        val curPalmRadius = if (handPointer && !change.isStylusPointer()) {
                                            handRadius(change.id)
                                        } else {
                                            customEraserRadius
                                        }
                                        if (!change.isStylusPointer() && handPointer) erasingByHand = true
                                        val samples = if (stylusDraw && !erasingByHand) {
                                            change.historical.map { it.position } + change.position
                                        } else {
                                            change.pastPositions() + change.position
                                        }
                                        samples.forEach { sample ->
                                            val sampleWorld = CanvasTransform.screenToWorld(
                                                screenPoint = sample,
                                                scale = canvasScale,
                                                offset = Offset(canvasOffsetX, canvasOffsetY)
                                            )
                                            eraseAlong(sampleWorld, sample, curPalmRadius)
                                        }
                                    } else if (activeTool == WhiteboardTool.SPOTLIGHT) {
                                        spotlightCenter = change.position
                                    } else if (activeTool == WhiteboardTool.SHADE) {
                                        // Handled directly by CurtainOverlay gestures
                                    } else if (activeTool == WhiteboardTool.MAGNIFIER) {
                                        boardStage?.showMagnifier(change.position.x, change.position.y)
                                    } else if (isShapeActive || activeTool in listOf(
                                            WhiteboardTool.RECTANGLE,
                                            WhiteboardTool.DIAMOND,
                                            WhiteboardTool.CIRCLE,
                                            WhiteboardTool.ARROW,
                                            WhiteboardTool.LINE,
                                            WhiteboardTool.FRAME,
                                            WhiteboardTool.TRIANGLE,
                                            WhiteboardTool.STAR,
                                            WhiteboardTool.ELLIPSE,
                                            WhiteboardTool.SQUARE,
                                            WhiteboardTool.HEXAGON,
                                            WhiteboardTool.ROUND_RECT,
                                            WhiteboardTool.CUBE,
                                            WhiteboardTool.CYLINDER,
                                            WhiteboardTool.CONE,
                                            WhiteboardTool.PYRAMID,
                                            WhiteboardTool.SHAPE
                                        )
                                    ) {
                                        val sType = when (activeTool) {
                                            WhiteboardTool.RECTANGLE -> StrokeType.RECTANGLE
                                            WhiteboardTool.DIAMOND -> StrokeType.DIAMOND
                                            WhiteboardTool.CIRCLE -> StrokeType.CIRCLE
                                            WhiteboardTool.ARROW -> StrokeType.ARROW
                                            WhiteboardTool.LINE -> StrokeType.LINE
                                            WhiteboardTool.FRAME -> StrokeType.FRAME
                                            WhiteboardTool.TRIANGLE -> StrokeType.TRIANGLE
                                            WhiteboardTool.STAR -> StrokeType.STAR
                                            WhiteboardTool.ELLIPSE -> StrokeType.ELLIPSE
                                            WhiteboardTool.SQUARE -> StrokeType.SQUARE
                                            WhiteboardTool.HEXAGON -> StrokeType.HEXAGON
                                            WhiteboardTool.ROUND_RECT -> StrokeType.ROUND_RECT
                                            WhiteboardTool.CUBE -> StrokeType.CUBE
                                            WhiteboardTool.CYLINDER -> StrokeType.CYLINDER
                                            WhiteboardTool.CONE -> StrokeType.CONE
                                            WhiteboardTool.PYRAMID -> StrokeType.PYRAMID
                                            WhiteboardTool.SHAPE -> latestState.activeShapeType
                                            else -> StrokeType.PEN
                                        }
                                        val endPoint = if (sType in lockedAspect) lockToSquare(downWorld, curWorld) else curWorld
                                        shapePoints = if (sType == StrokeType.TRIANGLE) {
                                            val left = minOf(downWorld.x, endPoint.x)
                                            val right = maxOf(downWorld.x, endPoint.x)
                                            val top = minOf(downWorld.y, endPoint.y)
                                            val bottom = maxOf(downWorld.y, endPoint.y)
                                            listOf(
                                                Offset((left + right) / 2f, top),
                                                Offset(right, bottom),
                                                Offset(left, bottom)
                                            )
                                        } else {
                                            listOf(downWorld, endPoint)
                                        }
                                        viewModel.updateStroke(shapePoints)
                                    }
                                    prevPosition = change.position
                                    change.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        val moved = kotlin.math.hypot(
                            (prevPosition.x - down.position.x).toDouble(),
                            (prevPosition.y - down.position.y).toDouble()
                        ).toFloat()

                        if (activeWebInteractId != null) {
                            val webId = activeWebInteractId
                            boardStage?.dispatchTouchToMedia(
                                webId ?: return@awaitEachGesture,
                                MotionEvent.ACTION_UP,
                                prevPosition.x,
                                prevPosition.y,
                                webGestureDownTime,
                                android.os.SystemClock.uptimeMillis()
                            )
                            activeWebInteractId = null
                        }

                        if (selectingBox) {
                            boardStage?.setMarquee(null, null)
                            if (moved < 14f) {
                                val clickedStroke = viewModel.strokeAt(downWorld)
                                if (clickedStroke != null) {
                                    val wasAlreadySelected = clickedStroke.id in latestState.selectedStrokeIds
                                    viewModel.selectStrokeAt(downWorld)
                                    if (isMindMapNode(clickedStroke) && (wasAlreadySelected || clickedStroke.text.isNotEmpty())) {
                                        val b = strokeSelectionBounds(clickedStroke)
                                        val distCenterSq = (downWorld.x - b.center.x) * (downWorld.x - b.center.x) + (downWorld.y - b.center.y) * (downWorld.y - b.center.y)
                                        val maxHitRad = (b.width * 0.4f).coerceAtLeast(40f)
                                        if (wasAlreadySelected || distCenterSq <= maxHitRad * maxHitRad) {
                                            editingNodeStrokeId = clickedStroke.id
                                            val linkedText = state.strokes.find { it.linkToId == clickedStroke.id && it.strokeType == StrokeType.TEXT }?.text
                                            editingNodeText = linkedText ?: clickedStroke.text
                                        }
                                    } else if (clickedStroke.strokeType == StrokeType.TEXT && wasAlreadySelected) {
                                        viewModel.beginTextEdit(clickedStroke.id)
                                    }
                                } else {
                                    viewModel.clearSelection()
                                }
                            } else {
                                val endWorld = CanvasTransform.screenToWorld(
                                    prevPosition,
                                    canvasScale,
                                    Offset(canvasOffsetX, canvasOffsetY)
                                )
                                viewModel.selectInRect(
                                    androidx.compose.ui.geometry.Rect(
                                        minOf(downWorld.x, endWorld.x),
                                        minOf(downWorld.y, endWorld.y),
                                        maxOf(downWorld.x, endWorld.x),
                                        maxOf(downWorld.y, endWorld.y)
                                    )
                                )
                            }
                        } else if (isDraggingSelection) {
                            if (moved < 14f) {
                                // Tapping an already-selected shape re-opens the toolbar if it was closed
                                selectionToolbarDismissed = false
                            } else {
                                // Dragging selected mind map down to bottom toolbar header deletes it
                                val hasSelectedMindmap = latestState.strokes.any { it.id in latestState.selectedStrokeIds && isMindMapNode(it) }
                                val densityPx = context.resources.displayMetrics.density
                                val bottomThreshold = canvasSize.height - (105f * densityPx)
                                if (hasSelectedMindmap && prevPosition.y >= bottomThreshold) {
                                    viewModel.deleteSelectedStrokes()
                                    Toast.makeText(context, "Mind map deleted", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        if (groupResizeHandle != null) {
                            groupResizeHandle = null
                            groupResizeInitialBounds = null
                            viewModel.endSelectionScale()
                        }
                        isDraggingDocument = false
                        viewModel.endSelectionMove()

                        if (activeTool == WhiteboardTool.MAGNIFIER) {
                            boardStage?.hideMagnifier()
                        }
                        if (transformMoved) {
                            canvasScale = gestureScale
                            canvasOffsetX = gestureOffsetX
                            canvasOffsetY = gestureOffsetY
                            viewModel.updateTransform(canvasScale, canvasOffsetX, canvasOffsetY)
                            boardStage?.commitPreview()
                        }
                        if (wasMultiTouch) {
                            val start = gestureStart
                            if (start != null) {
                                val gesture = classifyPanelGesture(
                                    fingerPeak,
                                    gestureTravel,
                                    gestureEnd.x - start.x,
                                    gestureEnd.y - start.y
                                )
                                if (gesture == PanelGesture.AI_TAP) {
                                    showAiPanel = !showAiPanel
                                } else if (gesture == PanelGesture.PAGE) {
                                    val delta = swipePageDelta(
                                        gestureEnd.x - start.x,
                                        gestureEnd.y - start.y,
                                        threshold = 90f
                                    )
                                    val latest = viewModel.state.value
                                    val next = pageStep(latest.pageIndex, latest.pageCount, delta)
                                    if (delta != 0 && next != latest.pageIndex) viewModel.selectPage(next)
                                }
                            }
                        }
                        if (eraserSession.active) {
                            boardStage?.clearGestureStrokes()
                            if (eraserSession.changed) {
                                viewModel.commitErasedStrokes(eraserSession.strokes)
                                val latest = viewModel.state.value
                                if (latest.restrictEraserToSelection && latest.selectedStrokeIds.isNotEmpty()) {
                                    viewModel.selectStrokes(eraserSession.targetSelectedIds)
                                }
                            }
                            eraserSession.active = false
                            eraserSession.changed = false
                            eraserSession.cursor = null
                            eraserSession.targetSelectedIds.clear()
                            boardStage?.hideEraserCursor()
                        }

                        // Release Touch
                        if (!wasMultiTouch && mathGesture.rulerDrawing && shapePoints.size >= 2) {
                            val start = shapePoints.first()
                            val end = shapePoints.last()
                            val lengthPx = screenLengthPx(start, end, canvasScale)
                            if (lengthPx > 8f) {
                                viewModel.updateStroke(shapePoints)
                                viewModel.finishStroke()

                                val ruler = mathTools.find { it.id == mathGesture.toolId }
                                val lineVec = end - start
                                val lineLen = lineVec.getDistance().coerceAtLeast(1f)
                                val lineDir = lineVec / lineLen
                                var normal = Offset(-lineDir.y, lineDir.x)
                                if (ruler != null) {
                                    val toolCenterWorld = CanvasTransform.screenToWorld(
                                        ruler.center,
                                        canvasScale,
                                        Offset(canvasOffsetX, canvasOffsetY)
                                    )
                                    val midWorld = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
                                    val toTool = toolCenterWorld - midWorld
                                    if (toTool.x * normal.x + toTool.y * normal.y > 0) {
                                        normal = -normal
                                    }
                                }

                                val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
                                val labelOffsetWorld = normal * (38f / canvasScale.coerceAtLeast(0.001f))
                                val labelAt = mid + labelOffsetWorld

                                val currentRuler = mathTools.find { it.id == mathGesture.toolId }
                                val lengthText = formatMeasurement(lengthPx, pxPerCm, currentRuler?.rulerUnit ?: "cm")
                                val labelColor = if (state.selectedColor != 0) state.selectedColor else (if (state.isDarkCanvas) 0xFFFFFFFF.toInt() else 0xFF0F172A.toInt())

                                var angleDeg = Math.toDegrees(kotlin.math.atan2(lineVec.y.toDouble(), lineVec.x.toDouble())).toFloat()
                                if (angleDeg > 90f) angleDeg -= 180f
                                else if (angleDeg < -90f) angleDeg += 180f

                                val lastLineId = viewModel.state.value.strokes.lastOrNull()?.id ?: ""
                                viewModel.commitStroke(
                                    measurementLabel(
                                        text = lengthText,
                                        at = labelAt,
                                        color = labelColor,
                                        angleDeg = angleDeg
                                    ).copy(linkToId = lastLineId)
                                )
                                Toast.makeText(context, "Drawn: $lengthText", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.cancelCurrentStroke()
                            }
                            liveInk.stroke = null
                            boardStage?.setLiveInk(null)
                            rulerLivePreview = null
                            mathReadout = null
                            mathGesture.rulerDrawing = false
                        } else if (!mathGesture.twoFinger && mathGesture.toolId != null) {
                            mathReadout = null
                            rulerLivePreview = null
                            val tool = mathTools.find { it.id == mathGesture.toolId }
                            val finger = canvasOrigin + prevPosition
                            if (tool != null && mathGesture.movedPx > MATH_TAP_SLOP && (droppedOnToolbar(finger, chromeBounds.dock) || droppedOnToolbar(finger, chromeBounds.sideDock))) {
                                viewModel.cancelCurrentStroke()
                                removeMathTool(tool.id)
                                Toast.makeText(context, "Tool removed", Toast.LENGTH_SHORT).show()
                            } else {
                                if (tool != null && mathGesture.movedPx > MATH_TAP_SLOP) {
                                    viewModel.setMathTools(mathTools)
                                }
                                if (tool != null && mathGesture.zone == MathToolZone.CLOSE && mathGesture.movedPx <= MATH_TAP_SLOP) {
                                    viewModel.cancelCurrentStroke()
                                    removeMathTool(tool.id)
                                    val toolName = tool.kind.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
                                    Toast.makeText(context, "$toolName closed", Toast.LENGTH_SHORT).show()
                            } else if (tool != null && mathGesture.zone == MathToolZone.FLIP_HORIZONTAL && mathGesture.movedPx <= MATH_TAP_SLOP) {
                                viewModel.cancelCurrentStroke()
                                val flipped = tool.copy(isFlippedHorizontal = !tool.isFlippedHorizontal)
                                replaceMathTool(flipped)
                                viewModel.setMathTools(mathTools)
                                Toast.makeText(context, "Flipped horizontally", Toast.LENGTH_SHORT).show()
                            } else if (tool != null && tool.kind == MathToolKind.PROTRACTOR &&
                                (mathGesture.zone == MathToolZone.ANGLE_MODE_1 ||
                                 mathGesture.zone == MathToolZone.ANGLE_MODE_ARC_LEFT ||
                                 mathGesture.zone == MathToolZone.ANGLE_MODE_ARC ||
                                 mathGesture.zone == MathToolZone.ANGLE_MODE_2) &&
                                mathGesture.movedPx <= maxOf(MATH_TAP_SLOP * 3f, 60f)
                            ) {
                                viewModel.cancelCurrentStroke()
                                liveInk.stroke = null
                                boardStage?.setLiveInk(null)
                                rulerLivePreview = null

                                val pDeg = tool.pointerAngleDeg
                                val isSamePlaceAndAngle = lastProtractorDrawCenter != null &&
                                    (tool.center - lastProtractorDrawCenter!!).getDistance() <= 12f &&
                                    kotlin.math.abs((lastProtractorDrawDeg ?: -1f) - pDeg) < 0.5f &&
                                    lastProtractorDrawZone == mathGesture.zone

                                if (isSamePlaceAndAngle) {
                                    Toast.makeText(context, "Angle already drawn at this position", Toast.LENGTH_SHORT).show()
                                } else {
                                    lastProtractorDrawCenter = tool.center
                                    lastProtractorDrawDeg = pDeg
                                    lastProtractorDrawZone = mathGesture.zone

                                    val rad = Math.toRadians(pDeg.toDouble()).toFloat()
                                    val dir = direction(tool.rotationDeg)
                                    val perp = perpendicular(tool.rotationDeg)
                                    val armDir = dir * cos(rad) - perp * sin(rad)
                                    val offset = Offset(canvasOffsetX, canvasOffsetY)
                                    val centerWorld = CanvasTransform.screenToWorld(tool.center, canvasScale, offset)

                                    val safeScale = canvasScale.coerceAtLeast(0.1f)
                                    val armLenWorld = tool.span / safeScale
                                    val cornerArcRWorld = (armLenWorld * 0.16f).coerceIn(22f, 40f)

                                    val armWorld = centerWorld + armDir * armLenWorld
                                    val rightBaseWorld = centerWorld + dir * armLenWorld
                                    val leftBaseWorld = centerWorld - dir * armLenWorld

                                    val newStrokes = mutableListOf<Stroke>()

                                    when (mathGesture.zone) {
                                        MathToolZone.ANGLE_MODE_1 -> {
                                            // Left Angle: from Left baseline (180°) to arm originating from corner
                                            val leftAngleDeg = (180f - pDeg).coerceIn(0f, 180f)
                                            newStrokes.add(straightStroke(centerWorld, leftBaseWorld, state.selectedColor, state.strokeWidth))
                                            newStrokes.add(straightStroke(centerWorld, armWorld, state.selectedColor, state.strokeWidth))
                                            val arcWorldPoints = mutableListOf<Offset>()
                                            val steps = (leftAngleDeg / 3f).roundToInt().coerceAtLeast(10)
                                            for (i in 0..steps) {
                                                val deg = 180f - (leftAngleDeg * i) / steps
                                                val r = Math.toRadians(deg.toDouble()).toFloat()
                                                val d = dir * cos(r) - perp * sin(r)
                                                arcWorldPoints.add(centerWorld + d * cornerArcRWorld)
                                            }
                                            newStrokes.add(
                                                arcStroke(
                                                    arcWorldPoints,
                                                    state.selectedColor,
                                                    (state.strokeWidth * 0.85f).coerceAtLeast(2f)
                                                )
                                            )
                                            val midRad = Math.toRadians((180.0 - leftAngleDeg / 2.0)).toFloat()
                                            val midD = dir * cos(midRad) - perp * sin(midRad)
                                            val labelWorld = centerWorld + midD * (cornerArcRWorld + 20f)
                                            newStrokes.add(
                                                measurementLabel("${leftAngleDeg.roundToInt()}°", labelWorld, state.selectedColor)
                                            )
                                            viewModel.commitProtractorAngle(newStrokes)
                                            val latest = viewModel.state.value
                                            boardStage?.syncPage(
                                                strokes = latest.strokes,
                                                background = latest.canvasBackground,
                                                showGrid = latest.showGrid,
                                                dark = latest.isDarkCanvas,
                                                scale = latest.scale,
                                                offsetX = latest.offsetX,
                                                offsetY = latest.offsetY,
                                                selected = latest.selectedStrokeIds,
                                                customBackgroundUri = latest.pageCustomBackgroundUris.getOrElse(latest.pageIndex) { "" },
                                                pageIndex = latest.pageIndex
                                            )
                                            boardStage?.invalidate()
                                            Toast.makeText(context, "Angle ${leftAngleDeg.roundToInt()}° drawn", Toast.LENGTH_SHORT).show()
                                        }
                                        MathToolZone.ANGLE_MODE_ARC_LEFT -> {
                                            // Left Arc: only the circular arc is drawn (rays drawn only when Angle tool is used)
                                            val leftAngleDeg = (180f - pDeg).coerceIn(0f, 180f)
                                            val arcWorldPoints = mutableListOf<Offset>()
                                            val steps = (leftAngleDeg / 2.5f).roundToInt().coerceAtLeast(10)
                                            for (i in 0..steps) {
                                                val deg = 180f - (leftAngleDeg * i) / steps
                                                val r = Math.toRadians(deg.toDouble()).toFloat()
                                                val d = dir * cos(r) - perp * sin(r)
                                                arcWorldPoints.add(centerWorld + d * armLenWorld)
                                            }
                                            newStrokes.add(
                                                arcStroke(
                                                    arcWorldPoints,
                                                    state.selectedColor,
                                                    state.strokeWidth
                                                )
                                            )
                                            viewModel.commitProtractorAngle(newStrokes)
                                            val latest = viewModel.state.value
                                            boardStage?.syncPage(
                                                strokes = latest.strokes,
                                                background = latest.canvasBackground,
                                                showGrid = latest.showGrid,
                                                dark = latest.isDarkCanvas,
                                                scale = latest.scale,
                                                offsetX = latest.offsetX,
                                                offsetY = latest.offsetY,
                                                selected = latest.selectedStrokeIds,
                                                customBackgroundUri = latest.pageCustomBackgroundUris.getOrElse(latest.pageIndex) { "" },
                                                pageIndex = latest.pageIndex
                                            )
                                            boardStage?.invalidate()
                                            Toast.makeText(context, "Arc (${leftAngleDeg.roundToInt()}°) drawn", Toast.LENGTH_SHORT).show()
                                        }
                                        MathToolZone.ANGLE_MODE_ARC -> {
                                            // Right Arc: only the circular arc is drawn (rays drawn only when Angle tool is used)
                                            val arcWorldPoints = mutableListOf<Offset>()
                                            val steps = (pDeg / 2.5f).roundToInt().coerceAtLeast(10)
                                            for (i in 0..steps) {
                                                val deg = (pDeg * i) / steps
                                                val r = Math.toRadians(deg.toDouble()).toFloat()
                                                val d = dir * cos(r) - perp * sin(r)
                                                arcWorldPoints.add(centerWorld + d * armLenWorld)
                                            }
                                            newStrokes.add(
                                                arcStroke(
                                                    arcWorldPoints,
                                                    state.selectedColor,
                                                    state.strokeWidth
                                                )
                                            )
                                            viewModel.commitProtractorAngle(newStrokes)
                                            val latest = viewModel.state.value
                                            boardStage?.syncPage(
                                                strokes = latest.strokes,
                                                background = latest.canvasBackground,
                                                showGrid = latest.showGrid,
                                                dark = latest.isDarkCanvas,
                                                scale = latest.scale,
                                                offsetX = latest.offsetX,
                                                offsetY = latest.offsetY,
                                                selected = latest.selectedStrokeIds,
                                                customBackgroundUri = latest.pageCustomBackgroundUris.getOrElse(latest.pageIndex) { "" },
                                                pageIndex = latest.pageIndex
                                            )
                                            boardStage?.invalidate()
                                            Toast.makeText(context, "Arc (${pDeg.roundToInt()}°) drawn", Toast.LENGTH_SHORT).show()
                                        }
                                        MathToolZone.ANGLE_MODE_2 -> {
                                            // Right Angle: from Right baseline (0°) to arm originating from corner
                                            newStrokes.add(straightStroke(centerWorld, rightBaseWorld, state.selectedColor, state.strokeWidth))
                                            newStrokes.add(straightStroke(centerWorld, armWorld, state.selectedColor, state.strokeWidth))
                                            val arcWorldPoints = mutableListOf<Offset>()
                                            val steps = (pDeg / 3f).roundToInt().coerceAtLeast(10)
                                            for (i in 0..steps) {
                                                val deg = (pDeg * i) / steps
                                                val r = Math.toRadians(deg.toDouble()).toFloat()
                                                val d = dir * cos(r) - perp * sin(r)
                                                arcWorldPoints.add(centerWorld + d * cornerArcRWorld)
                                            }
                                            newStrokes.add(
                                                arcStroke(
                                                    arcWorldPoints,
                                                    state.selectedColor,
                                                    (state.strokeWidth * 0.85f).coerceAtLeast(2f)
                                                )
                                            )
                                            val midRad = Math.toRadians((pDeg / 2f).toDouble()).toFloat()
                                            val midD = dir * cos(midRad) - perp * sin(midRad)
                                            val labelWorld = centerWorld + midD * (cornerArcRWorld + 20f)
                                            newStrokes.add(
                                                measurementLabel("${pDeg.roundToInt()}°", labelWorld, state.selectedColor)
                                            )
                                            viewModel.commitProtractorAngle(newStrokes)
                                            val latest = viewModel.state.value
                                            boardStage?.syncPage(
                                                strokes = latest.strokes,
                                                background = latest.canvasBackground,
                                                showGrid = latest.showGrid,
                                                dark = latest.isDarkCanvas,
                                                scale = latest.scale,
                                                offsetX = latest.offsetX,
                                                offsetY = latest.offsetY,
                                                selected = latest.selectedStrokeIds,
                                                customBackgroundUri = latest.pageCustomBackgroundUris.getOrElse(latest.pageIndex) { "" },
                                                pageIndex = latest.pageIndex
                                            )
                                            boardStage?.invalidate()
                                            Toast.makeText(context, "Angle ${pDeg.roundToInt()}° drawn", Toast.LENGTH_SHORT).show()
                                        }
                                        else -> Unit
                                    }
                                }
                            } else if (tool != null && tool.kind == MathToolKind.COMPASS && (mathGesture.zone == MathToolZone.PENCIL || mathGesture.zone == MathToolZone.ROTATE)) {
                                val fixedCenter = mathGesture.pivot ?: tool.center
                                val worldCenter = CanvasTransform.screenToWorld(
                                    fixedCenter,
                                    canvasScale,
                                    Offset(canvasOffsetX, canvasOffsetY)
                                )
                                val worldRadius = tool.span / canvasScale.coerceAtLeast(0.001f)
                                if (mathGesture.movedPx <= maxOf(MATH_TAP_SLOP * 2.5f, 40f) || isFullCircleSweep(mathGesture.sweepDeg)) {
                                    viewModel.cancelCurrentStroke()
                                    viewModel.commitStroke(
                                        circleStroke(worldCenter, worldRadius, state.selectedColor, state.strokeWidth)
                                    )
                                } else if (mathGesture.arcMode) {
                                    viewModel.finishStroke()
                                }
                                val latest = viewModel.state.value
                                boardStage?.syncPage(
                                    strokes = latest.strokes,
                                    background = latest.canvasBackground,
                                    showGrid = latest.showGrid,
                                    dark = latest.isDarkCanvas,
                                    scale = latest.scale,
                                    offsetX = latest.offsetX,
                                    offsetY = latest.offsetY,
                                    selected = latest.selectedStrokeIds,
                                    customBackgroundUri = latest.pageCustomBackgroundUris.getOrElse(latest.pageIndex) { "" },
                                    pageIndex = latest.pageIndex
                                )
                                boardStage?.invalidate()
                            }
                            }
                        mathReadout = null
                        } else if (!wasMultiTouch) {
                            val latest = viewModel.state.value
                            val moved = kotlin.math.hypot(
                                (prevPosition.x - down.position.x).toDouble(),
                                (prevPosition.y - down.position.y).toDouble()
                            ).toFloat()
                            if (activeTool == WhiteboardTool.HAND && latest.document != null) {
                                val delta = swipePageDelta(
                                    prevPosition.x - down.position.x,
                                    prevPosition.y - down.position.y
                                )
                                val next = pageStep(latest.pageIndex, latest.pageCount, delta)
                                if (delta != 0 && next != latest.pageIndex) viewModel.selectPage(next)
                            } else if (
                                pptAdvancesOnTap(latest.document?.kind, moved, strokeHit) &&
                                resizeStrokeId == null && !isDraggingSelection
                            ) {
                                val next = pageStep(latest.pageIndex, latest.pageCount, 1)
                                if (next != latest.pageIndex) viewModel.selectPage(next)
                            }
                            if (activeTool == WhiteboardTool.LASER) {
                                viewModel.finishLaser()
                            }
                            if (activeTool == WhiteboardTool.SNIP) {
                                snipStartPoint = null
                                val snipViewport = CanvasTransform.calculateViewportWorldBounds(
                                    viewportSize = canvasSize,
                                    scale = canvasScale,
                                    offset = Offset(canvasOffsetX, canvasOffsetY)
                                )
                                when (snipMode) {
                                    SnipMode.RECTANGLE, SnipMode.SQUARE -> {
                                        val r = snipSelectionRect
                                        if (r != null && r.width >= 8f && r.height >= 8f) {
                                            val inserted = viewModel.executeUniversalSnip(r, null, snipMode, snipViewport)
                                            if (inserted != null) {
                                                lassoSelectionPath = null
                                                selectionToolbarDismissed = false
                                                Toast.makeText(context, context.getString(R.string.snip_captured_toast), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        snipSelectionRect = null
                                        snipStartPoint = null
                                    }
                                    SnipMode.FREEFORM -> {
                                        if (snipFreeformPoints.size >= 5) {
                                            val minX = snipFreeformPoints.minOf { it.x }
                                            val maxX = snipFreeformPoints.maxOf { it.x }
                                            val minY = snipFreeformPoints.minOf { it.y }
                                            val maxY = snipFreeformPoints.maxOf { it.y }
                                            if (maxX - minX >= 16f && maxY - minY >= 16f) {
                                                val r = Rect(minX, minY, maxX, maxY)
                                                val pointsList = snipFreeformPoints.toList()
                                                val inserted = viewModel.executeUniversalSnip(r, pointsList, snipMode, snipViewport)
                                                if (inserted != null) {
                                                    lassoSelectionPath = null
                                                    selectionToolbarDismissed = false
                                                    Toast.makeText(context, context.getString(R.string.snip_captured_toast), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                        snipFreeformPoints.clear()
                                        snipStartPoint = null
                                    }
                                    SnipMode.FULL_CANVAS -> Unit
                                }
                            }
                            if (activeTool == WhiteboardTool.LASSO) {
                                if (isDraggingSelection) {
                                    viewModel.endSelectionMove()
                                } else if (lassoPoints.size >= 3) {
                                    viewModel.lassoSelect(lassoPoints)
                                    val curSelected = viewModel.state.value.selectedStrokeIds
                                    lassoSelectionPath = if (curSelected.isNotEmpty()) lassoPoints else null
                                } else if (resizeStrokeId == null && moved < 10f) {
                                    viewModel.clearSelection()
                                    lassoSelectionPath = null
                                }
                                lassoPoints = emptyList()
                                isDraggingSelection = false
                                isDraggingDocument = false
                                resizeStrokeId = null
                                resizeHandle = null
                                resizeInitialBounds = null
                                activeWebInteractId = null
                                if (state.selectedStrokeIds.isNotEmpty()) {
                                    selectionToolbarDismissed = false
                                }
                            } else if (writingNow) {
                                for (remaining in activeTracks.values) {
                                    if (remaining.points.size >= 1) {
                                        finishedMultiStrokes.add(remaining.toFinalStroke())
                                    }
                                }
                                activeTracks.clear()
                                liveInk.stroke = null
                                if (finishedMultiStrokes.isNotEmpty()) {
                                    boardStage?.setLiveStrokes(finishedMultiStrokes)
                                    viewModel.commitStrokes(finishedMultiStrokes)
                                    if (finishedMultiStrokes.size == 1) {
                                        val finished = finishedMultiStrokes.first()
                                        val canRecognize = !state.smartWriteEnabled &&
                                            state.isDrawToShapeEnabled && activeTool in setOf(
                                            WhiteboardTool.PEN,
                                            WhiteboardTool.PENCIL,
                                            WhiteboardTool.MARKER
                                        )
                                        if (canRecognize) {
                                            val recognized = ShapeRecognitionHelper.recognize(finished.points)
                                            if (recognized != null && recognized.confidence >= 0.7f) {
                                                shapePrompt = ShapePrompt(
                                                    strokeId = finished.id,
                                                    replacement = finished.copy(
                                                        points = recognized.points,
                                                        pointPressures = emptyList(),
                                                        strokeType = recognized.strokeType
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if ((isShapeActive || activeTool in listOf(
                                    WhiteboardTool.RECTANGLE,
                                    WhiteboardTool.DIAMOND,
                                    WhiteboardTool.CIRCLE,
                                    WhiteboardTool.ARROW,
                                    WhiteboardTool.LINE,
                                    WhiteboardTool.FRAME,
                                    WhiteboardTool.TRIANGLE,
                                    WhiteboardTool.STAR,
                                    WhiteboardTool.ELLIPSE,
                                    WhiteboardTool.SQUARE,
                                    WhiteboardTool.HEXAGON,
                                    WhiteboardTool.ROUND_RECT,
                                    WhiteboardTool.CUBE,
                                    WhiteboardTool.CYLINDER,
                                    WhiteboardTool.CONE,
                                    WhiteboardTool.PYRAMID,
                                    WhiteboardTool.SHAPE
                                )) && shapePoints.size >= 2
                            ) {
                                viewModel.updateStroke(shapePoints)
                                viewModel.finishStroke()
                            }
                            rulerLivePreview = null
                            mathReadout = null
                        }
                        // Lasso cleanup: always clear the lasso preview path regardless of
                        // whether the gesture was cancelled by multi-touch or palm rejection.
                        if (wasMultiTouch && lassoPoints.isNotEmpty()) {
                            lassoPoints = emptyList()
                        }
                        if (wasMultiTouch && activeTool == WhiteboardTool.LASER) {
                            viewModel.clearLaser()
                        }
                        if (wasMultiTouch && activeTool == WhiteboardTool.SNIP) {
                            snipStartPoint = null
                        }

                        if (wasMultiTouch) {
                            viewModel.setMathTools(mathTools)
                        }
                    }
                }
        ) {
            LaunchedEffect(state.strokes, state.pageIndex, state.canvasBackground, state.scale, state.offsetX, state.offsetY) {
                boardStage?.syncPage(
                    strokes = if (eraserSession.active) eraserSession.strokes else state.strokes,
                    background = state.canvasBackground,
                    showGrid = state.showGrid,
                    dark = state.isDarkCanvas,
                    scale = state.scale,
                    offsetX = state.offsetX,
                    offsetY = state.offsetY,
                    selected = state.selectedStrokeIds,
                    customBackgroundUri = state.pageCustomBackgroundUris.getOrElse(state.pageIndex) { "" },
                    pageIndex = state.pageIndex,
                    hasLassoSelection = lassoSelectionPath != null,
                    customBackgroundColor = state.customBackgroundColor
                )
            }
            AndroidView(
                factory = { context ->
                    BoardStageView(context).also {
                        it.onMoveMedia = { id, dx, dy ->
                            viewModel.moveStroke(id, Offset(dx, dy))
                        }
                        it.onCloseMedia = { id ->
                            viewModel.deleteStroke(id)
                        }
                        boardStage = it
                    }
                },
                update = { stage ->
                    stage.onMoveMedia = { id, dx, dy ->
                        viewModel.moveStroke(id, Offset(dx, dy))
                    }
                    stage.onCloseMedia = { id ->
                        viewModel.deleteStroke(id)
                    }
                    val page = state
                    stage.syncPage(
                        strokes = if (eraserSession.active) eraserSession.strokes else page.strokes,
                        background = page.canvasBackground,
                        showGrid = page.showGrid,
                        dark = page.isDarkCanvas,
                        scale = page.scale,
                        offsetX = page.offsetX,
                        offsetY = page.offsetY,
                        selected = page.selectedStrokeIds,
                        customBackgroundUri = page.pageCustomBackgroundUris.getOrElse(page.pageIndex) { "" },
                        pageIndex = page.pageIndex,
                        hasLassoSelection = lassoSelectionPath != null,
                        customBackgroundColor = page.customBackgroundColor,
                        editingTextId = page.editingTextId
                    )
                    stage.currentStroke = page.currentStroke
                    val document = page.document
                    stage.setDocumentPage(
                        pageBitmap,
                        document?.pageWidth ?: 0f,
                        document?.pageHeight ?: 0f
                    )
                    stage.setDocumentFrame(page.documentFrameX, page.documentFrameY, page.documentFrameScale)
                    // frosted bounds removed for performance
                },
                modifier = Modifier.fillMaxSize()
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = if (state.currentTool == WhiteboardTool.SPOTLIGHT) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                    }
            ) {
                if (state.currentTool == WhiteboardTool.SPOTLIGHT) {
                    val center = spotlightCenter ?: Offset(size.width / 2f, size.height / 2f)
                    drawRect(Color(0xB3000000))
                    drawCircle(
                        color = Color.Transparent,
                        radius = spotlightRadius,
                        center = center,
                        blendMode = BlendMode.Clear
                    )
                    drawCircle(
                        color = Color.White,
                        radius = spotlightRadius,
                        center = center,
                        style = DrawStroke(width = 2f)
                    )
                }
                withTransform({
                    translate(canvasOffsetX, canvasOffsetY)
                    scale(canvasScale, canvasScale, pivot = Offset.Zero)
                }) {
                    val activeLasso = if (lassoPoints.size >= 2) lassoPoints else if (state.selectedStrokeIds.isNotEmpty()) lassoSelectionPath else null
                    if (activeLasso != null && activeLasso.size >= 2) {
                        val lassoPath = activeLasso.toSmoothedPath()
                        drawPath(
                            path = lassoPath,
                            color = Color(0x206366F1)
                        )
                        drawPath(
                            path = lassoPath,
                            color = Color(0xFF6366F1),
                            style = DrawStroke(
                                width = 2.5f / canvasScale.coerceAtLeast(0.5f),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(10f / canvasScale.coerceAtLeast(0.5f), 8f / canvasScale.coerceAtLeast(0.5f))
                                )
                            )
                        )
                    }

                    if (lineConnectionSourceNodeId != null && lineConnectionPointerWorld != null) {
                        val sourceStroke = state.strokes.find { it.id == lineConnectionSourceNodeId }
                        if (sourceStroke != null) {
                            val startAnchor = MindmapEngine.calculateBoundaryIntersection(sourceStroke.bounds, lineConnectionPointerWorld!!)
                            drawLine(
                                color = Color(0xFF2563EB),
                                start = startAnchor,
                                end = lineConnectionPointerWorld!!,
                                strokeWidth = 3f / canvasScale.coerceAtLeast(0.5f),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f / canvasScale.coerceAtLeast(0.5f), 8f / canvasScale.coerceAtLeast(0.5f))),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = Color(0xFF2563EB),
                                radius = 6f / canvasScale.coerceAtLeast(0.5f),
                                center = startAnchor
                            )
                            drawCircle(
                                color = Color(0xFF3B82F6),
                                radius = 6f / canvasScale.coerceAtLeast(0.5f),
                                center = lineConnectionPointerWorld!!
                            )
                        }
                    }

                    if (state.selectedStrokeIds.size == 1) {
                        val selId = state.selectedStrokeIds.first()
                        val selStroke = state.strokes.find { it.id == selId }
                        if (selStroke != null && selStroke.strokeType == StrokeType.CONNECTOR && selStroke.points.size >= 2) {
                            val p1 = selStroke.points.first()
                            val p2 = selStroke.points.last()
                            val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                            val handleR = 7f / canvasScale.coerceAtLeast(0.5f)
                            drawCircle(Color(0xFF2563EB), radius = handleR, center = p1)
                            drawCircle(Color.White, radius = handleR - 2f / canvasScale.coerceAtLeast(0.5f), center = p1)
                            drawCircle(Color(0xFF2563EB), radius = handleR, center = p2)
                            drawCircle(Color.White, radius = handleR - 2f / canvasScale.coerceAtLeast(0.5f), center = p2)
                            drawCircle(Color(0xFF2563EB), radius = handleR, center = mid)
                            drawCircle(Color.White, radius = handleR - 2f / canvasScale.coerceAtLeast(0.5f), center = mid)
                        }
                    }
                }
                val liveLine = rulerLivePreview
                if (liveLine != null) {
                    val previewColor = if (state.selectedColor != 0) Color(state.selectedColor) else (if (state.isDarkCanvas) Color.White else Color.Black)
                    val previewWidth = if (state.strokeWidth > 0f) state.strokeWidth else 6f
                    drawLine(
                        color = if (state.currentTool == WhiteboardTool.HIGHLIGHTER) previewColor.copy(alpha = 0.5f) else previewColor,
                        start = liveLine.first,
                        end = liveLine.second,
                        strokeWidth = previewWidth,
                        cap = StrokeCap.Round
                    )
                }
                val readout = mathReadout
                mathTools.forEach { tool ->
                    drawMathTool(tool, state.isDarkCanvas, pxPerCm)
                }
                mathGhost?.let { ghost ->
                    drawMathTool(ghost, state.isDarkCanvas, pxPerCm)
                }
                if (readout != null) {
                    drawMathReadout(readout.first, readout.second)
                }
            }

            LaserOverlay(
                viewModel = viewModel,
                canvasScale = canvasScale,
                canvasOffsetX = canvasOffsetX,
                canvasOffsetY = canvasOffsetY
            )

            val currentDoc = state.document
            if (currentDoc != null && state.splitCount <= 1) {
                val docWidth = if (currentDoc.pageWidth > 0f) currentDoc.pageWidth else 1600f
                val docHeight = if (currentDoc.pageHeight > 0f) currentDoc.pageHeight else 2262f
                val frameScale = state.documentFrameScale
                val frameX = state.documentFrameX
                val frameY = state.documentFrameY

                val pdfScreenX = canvasOffsetX + (frameX * canvasScale)
                val pdfScreenY = canvasOffsetY + (frameY * canvasScale)
                val pdfScreenW = docWidth * frameScale * canvasScale
                val pdfScreenH = docHeight * frameScale * canvasScale

                // 1. Subtle dashed boundary showing PDF frame
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = Color(0x733B82F6),
                        topLeft = Offset(pdfScreenX, pdfScreenY),
                        size = Size(pdfScreenW, pdfScreenH),
                        style = DrawStroke(
                            width = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
                        )
                    )
                }

                // 2. Draggable Top Header Pill
                val headerY = if (pdfScreenY < 72f) {
                    (pdfScreenY + 12f).roundToInt()
                } else {
                    (pdfScreenY - 44f).roundToInt()
                }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (pdfScreenX + 12f).roundToInt().coerceAtLeast(10),
                                headerY.coerceAtLeast(10)
                            )
                        }
                        .wrapContentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xE61E2638))
                        .border(1.dp, Color(0xFF3B82F6), RoundedCornerShape(8.dp))
                        .pointerInput(canvasScale, state.documentFrameX, state.documentFrameY, state.documentFrameScale) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val worldDx = dragAmount.x / canvasScale.coerceAtLeast(0.001f)
                                val worldDy = dragAmount.y / canvasScale.coerceAtLeast(0.001f)
                                val newX = state.documentFrameX + worldDx
                                val newY = state.documentFrameY + worldDy
                                viewModel.setDocumentFrame(
                                    newX,
                                    newY,
                                    state.documentFrameScale
                                )
                                boardStage?.setDocumentFrame(
                                    newX,
                                    newY,
                                    state.documentFrameScale
                                )
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.OpenWith,
                            contentDescription = "Drag to reposition PDF",
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "PDF: Drag to move",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF283248))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "${(state.documentFrameScale * 100).roundToInt()}%",
                                color = Color(0xFF93C5FD),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 3. Corner Resize Handle (Bottom-Right)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (pdfScreenX + pdfScreenW - 22f).roundToInt(),
                                (pdfScreenY + pdfScreenH - 22f).roundToInt()
                            )
                        }
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB))
                        .border(2.dp, Color.White, CircleShape)
                        .pointerInput(canvasScale, state.documentFrameScale, docWidth) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val worldDx = dragAmount.x / canvasScale.coerceAtLeast(0.001f)
                                val currentW = docWidth * state.documentFrameScale
                                val newW = (currentW + worldDx).coerceAtLeast(docWidth * 0.2f)
                                val newScale = (newW / docWidth).coerceIn(0.2f, 3.0f)
                                viewModel.setDocumentFrame(
                                    state.documentFrameX,
                                    state.documentFrameY,
                                    newScale
                                )
                                boardStage?.setDocumentFrame(
                                    state.documentFrameX,
                                    state.documentFrameY,
                                    newScale
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ZoomOutMap,
                        contentDescription = "Drag to resize PDF",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        }

        // Interactive Screen Curtain Overlay
        CurtainOverlay(
            state = curtainState,
            onStateChange = { curtainState = it },
            onClose = {
                curtainState = curtainState.copy(isVisible = false)
                if (state.currentTool == WhiteboardTool.SHADE) {
                    viewModel.setTool(WhiteboardTool.PEN)
                }
            }
        )

        // Universal Snip Tool Overlay
        SnipOverlay(
            isActive = state.currentTool == WhiteboardTool.SNIP,
            isDarkTheme = state.isDarkTheme,
            snipMode = snipMode,
            selectionRect = snipSelectionRect,
            freeformPoints = snipFreeformPoints,
            canvasScale = canvasScale,
            canvasOffsetX = canvasOffsetX,
            canvasOffsetY = canvasOffsetY,
            onClose = {
                viewModel.setTool(WhiteboardTool.PEN)
                snipSelectionRect = null
                snipFreeformPoints.clear()
                snipStartPoint = null
            },
            onSetMode = { mode ->
                viewModel.setSnipMode(mode)
                snipSelectionRect = null
                snipFreeformPoints.clear()
                snipStartPoint = null
                if (mode == SnipMode.FULL_CANVAS) {
                    val viewport = CanvasTransform.calculateViewportWorldBounds(
                        viewportSize = canvasSize,
                        scale = canvasScale,
                        offset = Offset(canvasOffsetX, canvasOffsetY)
                    )
                    val inserted = viewModel.executeUniversalSnip(viewport, null, SnipMode.FULL_CANVAS, viewport)
                    if (inserted != null) {
                        lassoSelectionPath = null
                        selectionToolbarDismissed = false
                        Toast.makeText(context, context.getString(R.string.snip_captured_toast), Toast.LENGTH_SHORT).show()
                    }
                    snipStartPoint = null
                    snipSelectionRect = null
                    snipFreeformPoints.clear()
                }
            }
        )

        if (show3DLibrary) {
            ThreeDLibraryDialog(
                onDismiss = { show3DLibrary = false },
                onAddToBoard = { model ->
                    val localPath = model.localGlbPath
                    if (model.hasLocalFile && !localPath.isNullOrBlank()) {
                        placed3DWidget = PlacedThreeDWidget(
                            instanceId = java.util.UUID.randomUUID().toString(),
                            modelId = model.id,
                            title = model.title,
                            localGlbPath = localPath,
                            parts = model.parts,
                            supportedAnimations = model.supportedAnimations,
                            defaultAnimation = model.defaultAnimation,
                            supportsAnimation = model.supportsAnimation
                        )
                        show3DLibrary = false
                    } else {
                        android.widget.Toast.makeText(
                            context,
                            "Download the model before adding it to the board",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }

        AvitriSphareWhiteboardChrome(
            state = state,
            viewModel = viewModel,
            onExit = { showExitConfirmDialog = true },
            onOpenMenu = { showSidebar = true },
            onInsertImage = { imagePickerLauncher.launch(arrayOf("image/*")) },
            onPickCustomBackground = { customBgPickerLauncher.launch(arrayOf("image/*")) },
            catalogBackgrounds = backgroundCatalogState.items,
            catalogLoading = backgroundCatalogState.loading,
            schoolPlanId = panelSession?.planId(),
            applyingCatalogId = backgroundCatalogState.applyingId,
            onPickCatalogBackground = { item ->
                backgroundCatalogViewModel.applyBackground(
                    background = item,
                    schoolPlanId = panelSession?.planId(),
                    onReady = { path -> viewModel.setPageBackground(CanvasBackground.CUSTOM, path) },
                    onLocked = { message ->
                        TopToast.show(context, message)
                    }
                )
            },
            onExport = {
                exportResult = null
                viewModel.clearSelection()
                selectionToolbarDismissed = true
                showExportLessonDialog = true
            },
            onOpenIwb = {
                iwbPickerLauncher.launch(arrayOf("*/*"))
            },
            onOpenMindmapTemplates = { showMindmapTemplateDialog = !showMindmapTemplateDialog },
            onHelp = { showHelpDialog = true },
            onClear = { showClearDialog = true },
            onCleanAll = { showCleanAllDialog = true },
            onRename = { showEditTitleDialog = true },
            onSearchImages = { showImageSearch = true },
            onInsertVideo = { videoPickerLauncher.launch(arrayOf("video/*")) },
            onOpen3DLibrary = { show3DLibrary = true },
            onOpenVirtualLabs = { showVirtualLabsLibrary = true },
            onOpenFormulaSolver = {
                formulaSolverPrefill = ""
                showFormulaSolver = true
            },
            aiTeacherMenuTrigger = aiTeacherMenuTrigger,
            onOpenPptGenerator = { showPptGenerator = true },
            onOpenSummarizer = {
                val viewport = CanvasTransform.calculateViewportWorldBounds(
                    viewportSize = canvasSize,
                    scale = canvasScale,
                    offset = Offset(canvasOffsetX, canvasOffsetY)
                )
                val path = viewModel.captureWhiteboardScreenshot(viewport)
                if (path != null) {
                    summarizerScreenshotPath = path
                    showSummarizer = true
                } else {
                    Toast.makeText(context, "Couldn't capture the whiteboard.", Toast.LENGTH_SHORT).show()
                }
            },
            onYouTube = {
                youtubeQuery = ""
                youtubeSearchTerm = ""
                showYouTubeDialog = true
            },
            shadeFromTop = shadeFromTop,
            onToggleShadeSide = { shadeFromTop = !shadeFromTop },
            spotlightRadius = spotlightRadius,
            onSpotlightRadius = { spotlightRadius = it },
            onWebEmbed = {
                textInputValue = ""
                val centerWorld = CanvasTransform.screenToWorld(
                    screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                    scale = canvasScale,
                    offset = Offset(canvasOffsetX, canvasOffsetY)
                )
                pendingWorldPoint = centerWorld
                showWebEmbedDialog = true
            },
            onZoomIn = {
                val newScale = (canvasScale * 1.5f).coerceIn(CanvasTransform.MIN_SCALE, CanvasTransform.MAX_SCALE)
                val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                val newOffset = CanvasTransform.calculatePivotZoomOffset(
                    canvasScale,
                    newScale,
                    Offset(canvasOffsetX, canvasOffsetY),
                    center,
                    Offset.Zero
                )
                canvasScale = newScale
                canvasOffsetX = newOffset.x
                canvasOffsetY = newOffset.y
                viewModel.updateTransform(canvasScale, canvasOffsetX, canvasOffsetY)
            },
            onZoomOut = {
                val newScale = (canvasScale / 1.5f).coerceIn(CanvasTransform.MIN_SCALE, CanvasTransform.MAX_SCALE)
                val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                val newOffset = CanvasTransform.calculatePivotZoomOffset(
                    canvasScale,
                    newScale,
                    Offset(canvasOffsetX, canvasOffsetY),
                    center,
                    Offset.Zero
                )
                canvasScale = newScale
                canvasOffsetX = newOffset.x
                canvasOffsetY = newOffset.y
                viewModel.updateTransform(canvasScale, canvasOffsetX, canvasOffsetY)
            },
            onFit = { viewModel.fitToContent(canvasSize.width, canvasSize.height) },
            worldViewportCenter = {
                CanvasTransform.screenToWorld(
                    screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                    scale = canvasScale,
                    offset = Offset(canvasOffsetX, canvasOffsetY)
                )
            },
            placedMathTools = mathTools,
            pxPerCm = pxPerCm,
            onMathDrag = { kind, root ->
                mathGhost = newMathTool(kind, rootToCanvas(root))
            },
            onMathAdjust = { kind, adjust -> adjustMathTool(kind, adjust) },
            onMathDragEnd = { kind, root, moved ->
                mathGhost = null
                val overToolbar = moved && (droppedOnToolbar(root, chromeBounds.dock) || droppedOnToolbar(root, chromeBounds.sideDock))
                if (overToolbar) {
                    val existing = mathTools.find { it.kind == kind }
                    if (existing != null) {
                        removeMathTool(existing.id)
                        Toast.makeText(context, "Tool removed", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val local = if (moved) rootToCanvas(root) else canvasCenter()
                    placeMathTool(kind, local, isDrag = moved)
                }
            },
            onDockBounds = { next ->
                val prev = chromeBounds.dock
                val unchanged = prev != null &&
                    kotlin.math.abs(prev.left - next.left) < 1f &&
                    kotlin.math.abs(prev.top - next.top) < 1f &&
                    kotlin.math.abs(prev.right - next.right) < 1f &&
                    kotlin.math.abs(prev.bottom - next.bottom) < 1f
                if (!unchanged) chromeBounds.dock = next
            },
            onSideDockBounds = { next ->
                val prev = chromeBounds.sideDock
                val unchanged = prev != null &&
                    kotlin.math.abs(prev.left - next.left) < 1f &&
                    kotlin.math.abs(prev.top - next.top) < 1f &&
                    kotlin.math.abs(prev.right - next.right) < 1f &&
                    kotlin.math.abs(prev.bottom - next.bottom) < 1f
                if (!unchanged) chromeBounds.sideDock = next
            },
            onFrostedBounds = { rects ->
                if (!frostUnchanged(chromeBounds.frost, rects)) {
                    chromeBounds.frost = rects
                    boardStage?.setFrostedBounds(rects.map { r -> android.graphics.RectF(r.left, r.top, r.right, r.bottom) })
                }
            },
            onOpenDocument = {
                documentPickerLauncher.launch(
                    arrayOf(
                        "application/pdf",
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                    )
                )
            },
            demoMode = demoMode,
            dockDismissNonce = dockDismissNonce,
            selectionToolbarDismissed = selectionToolbarDismissed,
            onDismissSelectionToolbar = { selectionToolbarDismissed = it },
            onSave = { viewModel.confirmSave() },
            onSaveSlides = {
                viewModel.exportAllSlidesPdf { uri ->
                    if (uri != null) {
                        exportedUri = uri
                        showExportDialog = true
                    }
                }
            },
            onCopySelection = { viewModel.copySelectedStrokes() },
            onPasteClipboard = { viewModel.pasteStrokeClipboard() },
            onToggleLocale = {
                val allLangs = AppLanguage.entries
                val nextIdx = (allLangs.indexOf(currentLanguage) + 1).let { if (it >= allLangs.size) 0 else it }
                val nextLang = allLangs[nextIdx]
                onLanguageChange(nextLang)
                panelSession?.setUiLocaleTag(nextLang.code)
                viewModel.setUiLocaleTag(nextLang.code)
            },
            onOpenLanguageDialog = {
                showLanguageDialog = true
            },
            isTimerVisible = timerState.isVisible,
            onToggleTimer = {
                val next = !timerState.isVisible
                timerState = timerState.copy(isVisible = next)
                if (next) bringToolToFront(UtilityToolKind.TIMER)
            },
            isStopwatchVisible = stopwatchState.isVisible,
            onToggleStopwatch = {
                val next = !stopwatchState.isVisible
                stopwatchState = stopwatchState.copy(isVisible = next)
                if (next) bringToolToFront(UtilityToolKind.STOPWATCH)
            },
            onOpenFlashCards = { showFlashCards = !showFlashCards },
            onOpenSpinWheel = { showSpinWheel = !showSpinWheel },
            onOpenCrossword = { showCrossword = !showCrossword },
            onOpenWordSearch = { showWordSearch = !showWordSearch },
            onOpenQuizLeaderboard = { showQuizLeaderboard = !showQuizLeaderboard },
            isCalculatorVisible = calculatorState.isVisible,
            onToggleCalculator = {
                val next = !calculatorState.isVisible
                calculatorState = calculatorState.copy(isVisible = next)
                if (next) bringToolToFront(UtilityToolKind.CALCULATOR)
            },
            isPeriodicTableVisible = periodicTableState.isVisible,
            onTogglePeriodicTable = {
                if (periodicTableState.isVisible && periodicTableState.isMinimized) {
                    periodicTableState = periodicTableState.copy(isMinimized = false)
                    bringToolToFront(UtilityToolKind.PERIODIC_TABLE)
                } else {
                    val next = !periodicTableState.isVisible
                    periodicTableState = periodicTableState.copy(
                        isVisible = next,
                        isMinimized = if (next) false else periodicTableState.isMinimized
                    )
                    if (next) bringToolToFront(UtilityToolKind.PERIODIC_TABLE)
                }
            },
            isCurtainVisible = curtainState.isVisible,
            onToggleCurtain = {
                val next = !curtainState.isVisible
                curtainState = curtainState.copy(isVisible = next)
                if (!next && state.currentTool == WhiteboardTool.SHADE) {
                    viewModel.setTool(WhiteboardTool.PEN)
                }
            },
            isTranslatorVisible = translatorState.isVisible,
            onToggleTranslator = {
                val next = !translatorState.isVisible
                translatorState = translatorState.copy(isVisible = next)
                if (next) bringToolToFront(UtilityToolKind.TRANSLATOR)
            },
            onOpenQuickTranslate = { strokeId, originalText ->
                quickTranslateState = QuickTranslatePopoverState(
                    targetStrokeId = strokeId,
                    originalText = originalText,
                    translatedText = "",
                    selectedLanguage = IndianLanguage.HINDI,
                    isTranslating = true,
                    isVisible = true
                )
                coroutineScope.launch {
                    val res = translatorEngine.translate(originalText, IndianLanguage.HINDI)
                    quickTranslateState = quickTranslateState.copy(
                        translatedText = res.getOrDefault(""),
                        isTranslating = false
                    )
                }
            },
            onOpenStickerEmoji = {
                viewModel.clearSelection()
                selectionToolbarDismissed = true
                showStickerEmojiDialog = true
            },
            onSelectSticker = { kind, text ->
                viewModel.clearSelection()
                val center = canvasCenter()
                viewModel.insertSticker(kind, center, text)
            },
            onEditNodeText = { strokeId, currentText ->
                editingNodeStrokeId = strokeId
                editingNodeText = currentText
            }
        )

        FlashCardsFloatingPanel(
            visible = showFlashCards,
            isDark = state.isDarkTheme,
            onDismiss = { showFlashCards = false },
        )
        SpinWheelFloatingPanel(
            visible = showSpinWheel,
            isDark = state.isDarkTheme,
            onDismiss = { showSpinWheel = false },
        )
        CrosswordFloatingPanel(
            visible = showCrossword,
            isDark = state.isDarkTheme,
            onDismiss = { showCrossword = false },
        )
        WordSearchFloatingPanel(
            visible = showWordSearch,
            isDark = state.isDarkTheme,
            onDismiss = { showWordSearch = false },
        )
        QuizLeaderboardFloatingPanel(
            visible = showQuizLeaderboard,
            isDark = state.isDarkTheme,
            onDismiss = { showQuizLeaderboard = false },
        )

        // Drawn after the chrome so it covers the toolbar too; same window as the rest of the
        // canvas (not a Dialog) because SceneView's SurfaceView can hang in a separate window.
        if (state.splitCount <= 1) {
            placed3DWidget?.let { widget ->
                ThreeDModelWidget(
                    widget = widget,
                    onClose = { placed3DWidget = null },
                    onSnapshot = { bitmap ->
                        coroutineScope.launch {
                            val savedPath = withContext(Dispatchers.IO) {
                                runCatching {
                                    val mediaDir = File(context.filesDir, "media")
                                        .apply { mkdirs() }
                                    val file = File(
                                        mediaDir,
                                        "3d-${System.currentTimeMillis()}-${java.util.UUID.randomUUID().toString().take(6)}.png"
                                    )
                                    file.outputStream().use { output ->
                                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                                    }
                                    bitmap.recycle()
                                    file.absolutePath
                                }.getOrNull()
                            }
                            if (savedPath != null) {
                                val center = CanvasTransform.screenToWorld(
                                    screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                    scale = canvasScale,
                                    offset = Offset(canvasOffsetX, canvasOffsetY)
                                )
                                viewModel.addImage(savedPath, center)
                                android.widget.Toast.makeText(
                                    context,
                                    "3D view added to the canvas",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Could not capture the 3D view",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }
        }

        if (showVirtualLabsLibrary) {
            VirtualLabLibraryDialog(
                onDismiss = { showVirtualLabsLibrary = false },
                onOpenLab = { labId, teacherMode ->
                    showVirtualLabsLibrary = false
                    activeVirtualLabId = labId
                    activeVirtualLabTeacherMode = teacherMode
                }
            )
        }

        val aiQuotaOverlayVisible = showFormulaSolver || showPptGenerator || (showSummarizer && summarizerScreenshotPath != null)
        LaunchedEffect(aiQuotaOverlayVisible) {
            if (aiQuotaOverlayVisible) viewModel.refreshUsageWallet()
        }
        UsageQuotaAiGate(
            visible = aiQuotaOverlayVisible,
            blocked = aiUsageBlocked,
            wallet = usageWallet,
            isDark = state.isDarkCanvas,
            onRefresh = { viewModel.refreshUsageWallet() },
            onDismiss = {
                showFormulaSolver = false
                formulaSolverPrefill = ""
                showPptGenerator = false
                showSummarizer = false
                summarizerScreenshotPath = null
            },
        )

        if (showFormulaSolver && !aiUsageBlocked) {
            FormulaSolverDialog(
                viewModel = viewModel,
                initialText = formulaSolverPrefill,
                onBack = {
                    showFormulaSolver = false
                    formulaSolverPrefill = ""
                    aiTeacherMenuTrigger++
                },
                onDismiss = {
                    showFormulaSolver = false
                    formulaSolverPrefill = ""
                },
                onInsertToBoard = { result, showSteps ->
                    val screenCenter = if (canvasSize.width > 0f && canvasSize.height > 0f) {
                        Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                    } else {
                        Offset(540f, 400f)
                    }
                    val center = CanvasTransform.screenToWorld(
                        screenPoint = screenCenter,
                        scale = canvasScale,
                        offset = Offset(canvasOffsetX, canvasOffsetY)
                    )
                    viewModel.placeFormulaSolutionOnBoard(result, center, showSteps)
                }
            )
        }

        if (showPptGenerator && !aiUsageBlocked) {
            PptGeneratorDialog(
                viewModel = viewModel,
                onDismiss = { showPptGenerator = false }
            )
        }

        if (showSummarizer && !aiUsageBlocked) {
            val path = summarizerScreenshotPath
            if (path != null) {
                AiSummarizerDialog(
                    viewModel = viewModel,
                    screenshotPath = path,
                    onDismiss = {
                        showSummarizer = false
                        summarizerScreenshotPath = null
                    }
                )
            }
        }

        activeVirtualLabId?.let { labId ->
            VirtualLabHostScreen(
                labId = labId,
                initialTeacherMode = activeVirtualLabTeacherMode,
                source = "whiteboard",
                onBack = { activeVirtualLabId = null },
                onInsertObservationSummaryToBoard = { summaryText ->
                    val center = CanvasTransform.screenToWorld(
                        screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                        scale = canvasScale,
                        offset = Offset(canvasOffsetX, canvasOffsetY)
                    )
                    val textColor = if (state.isDarkCanvas) 0xFFF8FAFC.toInt() else 0xFF0F172A.toInt()
                    viewModel.addTextOrSticky(
                        text = summaryText,
                        worldPoint = center,
                        isSticky = false,
                        color = textColor
                    )
                    activeVirtualLabId = null
                    Toast.makeText(context, "Observation table added to whiteboard", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Context paste popup at touched location on long press of empty canvas
        if (showCanvasPasteMenu && state.hasStrokeClipboard) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            showCanvasPasteMenu = false
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .offset {
                            val x = (canvasPasteMenuScreenPos.x - 48.dp.toPx()).roundToInt().coerceIn(16, (canvasSize.width - 120.dp.toPx()).roundToInt().coerceAtLeast(16))
                            val y = (canvasPasteMenuScreenPos.y - 48.dp.toPx()).roundToInt().coerceIn(16, (canvasSize.height - 70.dp.toPx()).roundToInt().coerceAtLeast(16))
                            IntOffset(x, y)
                        }
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.5.dp, BrandOrange),
                        shadowElevation = 12.dp,
                        modifier = Modifier.clickable {
                            viewModel.pasteStrokeClipboard(targetCenter = canvasPasteMenuWorldPos)
                            showCanvasPasteMenu = false
                            val latest = viewModel.state.value
                            boardStage?.syncPage(
                                strokes = latest.strokes,
                                background = latest.canvasBackground,
                                showGrid = latest.showGrid,
                                dark = latest.isDarkCanvas,
                                scale = latest.scale,
                                offsetX = latest.offsetX,
                                offsetY = latest.offsetY,
                                selected = latest.selectedStrokeIds,
                                customBackgroundUri = latest.pageCustomBackgroundUris.getOrElse(latest.pageIndex) { "" },
                                pageIndex = latest.pageIndex
                            )
                            boardStage?.invalidate()
                            Toast.makeText(context, "Pasted at position", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste",
                                tint = BrandOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Paste",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Mind Map Node & Connector Floating Controls (Layout, Connect, Adders)
        if (lineConnectionSourceNodeId == null && state.selectedStrokeIds.size == 1) {
            val selectedId = state.selectedStrokeIds.first()
            val selectedStroke = state.strokes.find { it.id == selectedId }
            if (selectedStroke != null && selectedStroke.strokeType == StrokeType.CONNECTOR && selectedStroke.points.size >= 2) {
                val p1 = selectedStroke.points.first()
                val p2 = selectedStroke.points.last()
                val midX = (p1.x + p2.x) / 2f
                val midY = (p1.y + p2.y) / 2f
                val screenMidX = canvasOffsetX + (midX * canvasScale)
                val screenMidY = canvasOffsetY + (midY * canvasScale)

                val connectorAbove = screenMidY >= 180f
                val connectorY = if (connectorAbove) {
                    (screenMidY - 60f).roundToInt().coerceAtLeast(80)
                } else {
                    (screenMidY + 24f).roundToInt()
                }
                val maxConnectorX = if (canvasSize.width > 260f) (canvasSize.width - 260f).roundToInt() else 16
                val connectorX = (screenMidX - 110f).roundToInt().coerceIn(16, maxConnectorX)

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(connectorX, connectorY)
                        }
                ) {
                    MindmapConnectorToolbar(
                        connector = selectedStroke,
                        onToggleStyle = { viewModel.toggleSingleConnectorStyle(selectedStroke.id) },
                        onColorChanged = { viewModel.setConnectorColor(selectedStroke.id, it) },
                        onWidthChanged = { viewModel.setConnectorWidth(selectedStroke.id, it) },
                        onDelete = { viewModel.deleteSingleConnector(selectedStroke.id) }
                    )
                }
            } else if (selectedStroke != null && isMindMapNode(selectedStroke) && selectedStroke.points.size >= 2) {
                val selectedNode = selectedStroke
                val minX = minOf(selectedNode.points[0].x, selectedNode.points[1].x)
                val minY = minOf(selectedNode.points[0].y, selectedNode.points[1].y)
                val maxX = maxOf(selectedNode.points[0].x, selectedNode.points[1].x)
                val maxY = maxOf(selectedNode.points[0].y, selectedNode.points[1].y)

                val screenLeft = canvasOffsetX + (minX * canvasScale)
                val screenTop = canvasOffsetY + (minY * canvasScale)
                val screenRight = canvasOffsetX + (maxX * canvasScale)
                val screenBottom = canvasOffsetY + (maxY * canvasScale)
                val screenWidth = screenRight - screenLeft
                val screenHeight = screenBottom - screenTop
                val screenCenterX = screenLeft + (screenWidth / 2f)
                val screenCenterY = screenTop + (screenHeight / 2f)

                // Interactive (+) Branch Adders (proportionate, consistent 8.dp spacing)
                val adderBtnSizeDp = 20.dp
                val adderIconSizeDp = 13.dp
                val densityScope = LocalDensity.current
                val adderBtnPx = with(densityScope) { adderBtnSizeDp.toPx() }
                val adderMarginPx = with(densityScope) { 8.dp.toPx() }

                // Top adder (+)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (screenCenterX - adderBtnPx / 2f).roundToInt(),
                                (screenTop - adderMarginPx - adderBtnPx).roundToInt()
                            )
                        }
                        .size(adderBtnSizeDp)
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB))
                        .clickable {
                            viewModel.addMindMapBranchDirection(selectedNode.id, "top")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add Top Branch",
                        tint = Color.White,
                        modifier = Modifier.size(adderIconSizeDp)
                    )
                }

                // Right adder (+)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (screenRight + adderMarginPx).roundToInt(),
                                (screenCenterY - adderBtnPx / 2f).roundToInt()
                            )
                        }
                        .size(adderBtnSizeDp)
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB))
                        .clickable {
                            viewModel.addMindMapBranchDirection(selectedNode.id, "right")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add Right Branch",
                        tint = Color.White,
                        modifier = Modifier.size(adderIconSizeDp)
                    )
                }

                // Bottom adder (+)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (screenCenterX - adderBtnPx / 2f).roundToInt(),
                                (screenBottom + adderMarginPx).roundToInt()
                            )
                        }
                        .size(adderBtnSizeDp)
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB))
                        .clickable {
                            viewModel.addMindMapBranchDirection(selectedNode.id, "bottom")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add Bottom Branch",
                        tint = Color.White,
                        modifier = Modifier.size(adderIconSizeDp)
                    )
                }

                // Left adder (+)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (screenLeft - adderMarginPx - adderBtnPx).roundToInt(),
                                (screenCenterY - adderBtnPx / 2f).roundToInt()
                            )
                        }
                        .size(adderBtnSizeDp)
                        .clip(CircleShape)
                        .background(Color(0xFF2563EB))
                        .clickable {
                            viewModel.addMindMapBranchDirection(selectedNode.id, "left")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add Left Branch",
                        tint = Color.White,
                        modifier = Modifier.size(adderIconSizeDp)
                    )
                }

                // Floating Node Capsule Toolbar (Interact, Layout, Connect, Shape, Outline, Fill, Pen, Type, Image, React, Lock, Delete)
                val density = LocalDensity.current
                val safeMarginPx = with(density) { 16.dp.toPx() }
                val safeTopMarginPx = with(density) { 76.dp.toPx() }
                val safeBottomMarginPx = with(density) { 160.dp.toPx() } // clearance for dock + page thumbnails

                val toolbarHeightDp = 60.dp
                val toolbarHeightPx = with(density) { (toolbarHeightDp + 8.dp).toPx() }

                // Available viewport width minus safe horizontal margins
                val availableWidthPx = (canvasSize.width - (safeMarginPx * 2f)).coerceAtLeast(with(density) { 200.dp.toPx() })
                val maxToolbarWidthDp = with(density) { availableWidthPx.toDp() }
                val targetToolbarWidthDp = minOf(maxToolbarWidthDp, 680.dp)
                val targetToolbarWidthPx = with(density) { targetToolbarWidthDp.toPx() }

                // Keep toolbar within viewport horizontally, centered on node when possible
                val desiredLeftPx = screenCenterX - (targetToolbarWidthPx / 2f)
                val minToolbarX = safeMarginPx
                val maxToolbarX = (canvasSize.width - safeMarginPx - targetToolbarWidthPx).coerceAtLeast(minToolbarX)
                val toolbarX = desiredLeftPx.coerceIn(minToolbarX, maxToolbarX).roundToInt()

                // Keep toolbar within viewport vertically, preventing overlap with chrome
                val gapPx = with(density) { 12.dp.toPx() }
                val yAbove = screenTop - toolbarHeightPx - gapPx
                val yBelow = screenBottom + with(density) { 44.dp.toPx() } // clearance for bottom adder button (28dp + margin)

                val toolbarY = if (yAbove >= safeTopMarginPx) {
                    yAbove.roundToInt()
                } else if (yBelow + toolbarHeightPx <= canvasSize.height - safeBottomMarginPx) {
                    yBelow.roundToInt()
                } else {
                    if (screenTop > safeTopMarginPx + toolbarHeightPx) {
                        yAbove.roundToInt().coerceAtLeast(safeTopMarginPx.roundToInt())
                    } else {
                        (canvasSize.height - safeBottomMarginPx - toolbarHeightPx).roundToInt().coerceAtLeast(safeTopMarginPx.roundToInt())
                    }
                }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(toolbarX, toolbarY)
                        }
                        .widthIn(max = targetToolbarWidthDp)
                ) {
                    MindmapNodeToolbar(
                        node = selectedNode,
                        maxAllowedWidth = targetToolbarWidthDp,
                        isLineConnecting = lineConnectionSourceNodeId == selectedNode.id,
                        onStartLineConnection = {
                            if (lineConnectionSourceNodeId == selectedNode.id) {
                                lineConnectionSourceNodeId = null
                                lineConnectionPointerWorld = null
                            } else {
                                lineConnectionSourceNodeId = selectedNode.id
                                lineConnectionPointerWorld = selectedNode.bounds.center
                                Toast.makeText(context, "Tap another box to connect, or tap canvas to cancel", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onStartWriting = {
                            viewModel.startNodeWriting(selectedNode.id)
                            viewModel.setTool(state.inkTool)
                            Toast.makeText(context, "Pen active: write directly inside node", Toast.LENGTH_SHORT).show()
                        },
                        onStartTyping = {
                            editingNodeStrokeId = selectedNode.id
                            val linkedText = state.strokes.find { it.linkToId == selectedNode.id && it.strokeType == StrokeType.TEXT }?.text
                            editingNodeText = linkedText ?: selectedNode.text ?: ""
                        },
                        onFillColorChanged = { color ->
                            viewModel.setNodeFillColor(selectedNode.id, color)
                        },
                        onOutlineColorChanged = { color ->
                            viewModel.setNodeOutlineColor(selectedNode.id, color)
                        },
                        onOutlineWidthChanged = { width ->
                            viewModel.setNodeOutlineWidth(selectedNode.id, width)
                        },
                        onShapeChanged = { newShape ->
                            viewModel.setNodeShape(selectedNode.id, newShape)
                        },
                        onWireStyleToggle = {
                            viewModel.toggleConnectorWireStyle(selectedNode.id)
                        },
                        onLayoutToggle = { isHorizontal ->
                            viewModel.applyMindmapLayout(selectedNode.id, isHorizontal)
                        },
                        onLayerReorder = { action ->
                            viewModel.reorderNodeLayer(selectedNode.id, action)
                        },
                        onLockToggle = {
                            viewModel.toggleLockSelection(selectedNode.id)
                        },
                        onSelectWholeDiagram = {
                            viewModel.selectConnectedMindmap(selectedNode.id)
                        },
                        onInsertImage = {
                            viewModel.targetMindmapBoxId = selectedNode.id
                            imagePickerLauncher.launch(arrayOf("image/*"))
                        },
                        onOpenStickers = {
                            viewModel.targetMindmapBoxId = selectedNode.id
                            showStickerEmojiDialog = true
                        },
                        onDelete = {
                            viewModel.deleteSelectedStrokes()
                        }
                    )
                }
            }
        }


        // Floating Utility Panels (Timer, Stopwatch, Calculator, Periodic Table, AI Translator)
        CanvasUtilityPanelsHost(
            toolZOrder = toolZOrder,
            timerState = timerState,
            onTimerStateChange = { timerState = it },
            stopwatchState = stopwatchState,
            onStopwatchStateChange = { stopwatchState = it },
            calculatorState = calculatorState,
            onCalculatorStateChange = { calculatorState = it },
            periodicTableState = periodicTableState,
            onPeriodicTableStateChange = { periodicTableState = it },
            translatorState = translatorState,
            onTranslatorStateChange = { translatorState = it },
            onTranslate = { textToTranslate, targetLang ->
                translatorState = translatorState.copy(isTranslating = true, errorMessage = null)
                coroutineScope.launch {
                    val res = translatorEngine.translate(textToTranslate, targetLang)
                    translatorState = translatorState.copy(
                        translatedText = res.getOrDefault(""),
                        isTranslating = false,
                        errorMessage = if (res.isFailure) res.exceptionOrNull()?.message else null
                    )
                }
            },
            onAddTranslationToCanvas = { translatedText ->
                val centerWorld = CanvasTransform.screenToWorld(
                    screenPoint = canvasCenter(),
                    scale = canvasScale,
                    offset = Offset(canvasOffsetX, canvasOffsetY)
                )
                val inkColor = when {
                    state.selectedColor != 0 && state.selectedColor != 0xFFFFFFFF.toInt() -> state.selectedColor
                    state.isDarkCanvas -> 0xFFFFFFFF.toInt()
                    else -> 0xFF1B1F2A.toInt()
                }
                viewModel.addTextOrSticky(
                    text = translatedText,
                    worldPoint = centerWorld,
                    isSticky = false,
                    color = inkColor
                )
                translatorState = translatorState.copy(isMinimized = true)
                Toast.makeText(context, "Added to board", Toast.LENGTH_SHORT).show()
                val latest = viewModel.state.value
                boardStage?.syncPage(
                    strokes = latest.strokes,
                    background = latest.canvasBackground,
                    showGrid = latest.showGrid,
                    dark = latest.isDarkCanvas,
                    scale = latest.scale,
                    offsetX = latest.offsetX,
                    offsetY = latest.offsetY,
                    selected = latest.selectedStrokeIds
                )
            },
            onBringToFront = { bringToolToFront(it) }
        )

        val openDocument = state.document
        if (openDocument != null) {
            if (isDocumentBarCollapsed) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 140.dp, top = 8.dp)
                        .clickable { isDocumentBarCollapsed = false },
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xF21C2130),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Document",
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(16.dp)
                        )
                        val docTitle = openDocument.name.let {
                            if (it.length > DocumentViewerConfig.TITLE_MAX_LENGTH) {
                                it.take(DocumentViewerConfig.TITLE_MAX_LENGTH) + "…"
                            } else it
                        }
                        Text(
                            "$docTitle  (${state.pageIndex + 1}/${state.pageCount})",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2563EB).copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    stringResource(R.string.pdf_show_controls),
                                    color = Color(0xFF93C5FD),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.pdf_show_controls),
                                    tint = Color(0xFF93C5FD),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF21C2130),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            viewModel.selectPage(pageStep(state.pageIndex, state.pageCount, -1))
                        }) { Text(stringResource(R.string.pdf_prev), color = Color.White) }
                        val docTitle = if (openDocument.name.length > DocumentViewerConfig.TITLE_MAX_LENGTH) {
                            openDocument.name.take(DocumentViewerConfig.TITLE_MAX_LENGTH) + "…"
                        } else openDocument.name
                        Text(
                            "$docTitle  ${state.pageIndex + 1}/${state.pageCount}",
                            color = Color.White,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        TextButton(onClick = {
                            viewModel.selectPage(pageStep(state.pageIndex, state.pageCount, 1))
                        }) { Text(stringResource(R.string.pdf_next), color = Color.White) }

                        if (openDocument.kind == DocumentKind.PDF) {
                            if (state.isPdfOcrActive) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = Color(0xFF60A5FA),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "OCR: ${state.pdfOcrCurrentPage}/${state.pdfOcrTotalPages}",
                                        color = Color(0xFF93C5FD),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    TextButton(onClick = { viewModel.cancelPdfOcr() }) {
                                        Text(stringResource(R.string.pdf_stop), color = Color(0xFFFF6B6B))
                                    }
                                }
                            } else {
                                val currentOcrDoc = state.pdfOcrDocument
                                val hasOcrForCurrentPage = currentOcrDoc?.pages?.any { it.pageIndex == state.pageIndex } == true
                                if (currentOcrDoc != null) {
                                    TextButton(
                                        onClick = { viewModel.togglePdfSearchPanel() },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = if (state.showPdfSearchPanel) Color(0xFF34D399) else Color(0xFF60A5FA)
                                        )
                                    ) {
                                        Text(
                                            if (state.showPdfSearchPanel) "Hide Text" else "Search & Text",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (!hasOcrForCurrentPage) {
                                    TextButton(
                                        onClick = { viewModel.makePdfEditableCurrentPage() },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF60A5FA))
                                    ) {
                                        Text(stringResource(R.string.pdf_ocr_page), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (currentOcrDoc == null || currentOcrDoc.pages.size < state.pageCount) {
                                    TextButton(
                                        onClick = { viewModel.makePdfEditable() },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF93C5FD))
                                    ) {
                                        Text(
                                            if (currentOcrDoc == null) "OCR all pages" else "OCR all",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // 4-Directional Move Controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF283248))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                stringResource(R.string.pdf_move),
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = {
                                    viewModel.setDocumentFrame(
                                        state.documentFrameX - DocumentViewerConfig.FRAME_NUDGE_STEP_PX,
                                        state.documentFrameY,
                                        state.documentFrameScale
                                    )
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowBack,
                                    contentDescription = stringResource(R.string.pdf_move_left),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.setDocumentFrame(
                                        state.documentFrameX + DocumentViewerConfig.FRAME_NUDGE_STEP_PX,
                                        state.documentFrameY,
                                        state.documentFrameScale
                                    )
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowForward,
                                    contentDescription = stringResource(R.string.pdf_move_right),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.setDocumentFrame(
                                        state.documentFrameX,
                                        state.documentFrameY - DocumentViewerConfig.FRAME_NUDGE_STEP_PX,
                                        state.documentFrameScale
                                    )
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = stringResource(R.string.pdf_move_up),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.setDocumentFrame(
                                        state.documentFrameX,
                                        state.documentFrameY + DocumentViewerConfig.FRAME_NUDGE_STEP_PX,
                                        state.documentFrameScale
                                    )
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = stringResource(R.string.pdf_move_down),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(4.dp))

                        // PDF Zoom Controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF283248))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    viewModel.setDocumentFrame(
                                        state.documentFrameX,
                                        state.documentFrameY,
                                        (state.documentFrameScale * DocumentViewerConfig.ZOOM_OUT_FACTOR)
                                            .coerceIn(DocumentViewerConfig.MIN_SCALE, DocumentViewerConfig.MAX_SCALE)
                                    )
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.pdf_shrink), tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                "${(state.documentFrameScale * 100).roundToInt()}%",
                                color = Color(0xFF60A5FA),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = {
                                    viewModel.setDocumentFrame(
                                        state.documentFrameX,
                                        state.documentFrameY,
                                        (state.documentFrameScale * DocumentViewerConfig.ZOOM_IN_FACTOR)
                                            .coerceIn(DocumentViewerConfig.MIN_SCALE, DocumentViewerConfig.MAX_SCALE)
                                    )
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.pdf_enlarge), tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }

                        Spacer(Modifier.width(4.dp))

                        TextButton(onClick = {
                            if (canvasSize.width > 0 && canvasSize.height > 0) {
                                viewModel.fitToContent(canvasSize.width, canvasSize.height)
                            } else {
                                viewModel.resetDocumentFrame()
                            }
                        }) {
                            Text(stringResource(R.string.pdf_fit), color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                        TextButton(onClick = {
                            viewModel.exportAnnotatedPdf { uri ->
                                exportedUri = uri
                                showExportDialog = true
                            }
                        }) { Text(stringResource(R.string.pdf_export), color = Color.White) }

                        // Hide Topbar Button (Collapse without closing document)
                        TextButton(
                            onClick = { isDocumentBarCollapsed = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF93C5FD))
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.pdf_hide_bar),
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(stringResource(R.string.pdf_hide_bar), fontSize = 11.5.sp)
                        }

                        // Close Document with confirmation (Safeguard)
                        TextButton(
                            onClick = { showCloseDocConfirmDialog = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF8080))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.pdf_close_doc),
                                tint = Color(0xFFFF8080),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(stringResource(R.string.pdf_close_doc), fontSize = 11.5.sp)
                        }
                    }
                }
            }

            if (showCloseDocConfirmDialog) {
                AlertDialog(
                    onDismissRequest = { showCloseDocConfirmDialog = false },
                    title = { Text(stringResource(R.string.pdf_close_doc_title), fontWeight = FontWeight.Bold) },
                    text = {
                        Text(stringResource(R.string.pdf_close_doc_message, openDocument.name))
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showCloseDocConfirmDialog = false
                                viewModel.closeDocument()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF4444))
                        ) {
                            Text(stringResource(R.string.pdf_close_doc), fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCloseDocConfirmDialog = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }

            val ocrDoc = state.pdfOcrDocument
            if (state.showPdfSearchPanel && ocrDoc != null) {
                val currentPageText = ocrDoc.textForPage(state.pageIndex)
                val searchResults = remember(state.pdfSearchQuery, ocrDoc) {
                    ocrDoc.search(state.pdfSearchQuery)
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 64.dp, end = 16.dp)
                        .width(360.dp)
                        .heightIn(max = 520.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF21C2130),
                    shadowElevation = 12.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    "Document Live Text",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    "Extracted searchable text. Layout editability and unsupported languages are not promised.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = { viewModel.togglePdfSearchPanel(false) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        OutlinedTextField(
                            value = state.pdfSearchQuery,
                            onValueChange = { viewModel.setPdfSearchQuery(it) },
                            placeholder = { Text(stringResource(R.string.pdf_search_placeholder), fontSize = 13.sp, color = Color.Gray) },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF3B82F6),
                                unfocusedBorderColor = Color(0xFF4B5563)
                            )
                        )

                        if (state.pdfSearchQuery.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            if (searchResults.isEmpty()) {
                                Text(stringResource(R.string.pdf_no_matches), color = Color(0xFFF87171), fontSize = 12.sp)
                            } else {
                                Text(
                                    "Found in ${searchResults.size} page(s):",
                                    color = Color(0xFF34D399),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(searchResults) { (matchedPage, count) ->
                                        val isCurrent = matchedPage == state.pageIndex
                                        Text(
                                            text = "Page ${matchedPage + 1} ($count)",
                                            fontSize = 12.sp,
                                            color = Color.White,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isCurrent) Color(0xFF2563EB) else Color(0xFF374151))
                                                .clickable { viewModel.selectPage(matchedPage) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Page ${state.pageIndex + 1} Selectable Text:",
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF111827))
                                .padding(8.dp)
                        ) {
                            SelectionContainer {
                                BasicTextField(
                                    value = if (currentPageText.isBlank()) "No text detected on this page." else currentPageText,
                                    onValueChange = {},
                                    readOnly = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.copyPdfTextToCanvas(currentPageText) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Text(stringResource(R.string.pdf_copy_to_canvas), fontSize = 12.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { viewModel.copyPdfTextToClipboard(currentPageText) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                            ) {
                                Text(stringResource(R.string.pdf_copy_for_ai), fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Floating Side Navigation Controls for Multi-Page Documents
            if (state.pageCount > 1) {
                DocumentSideNavigation(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(y = (-100).dp)
                        .padding(start = 12.dp),
                    currentPage = state.pageIndex,
                    pageCount = state.pageCount,
                    onPrevPage = {
                        if (state.pageIndex > 0) {
                            viewModel.selectPage(state.pageIndex - 1)
                        }
                    },
                    onNextPage = {
                        if (state.pageIndex < state.pageCount - 1) {
                            viewModel.selectPage(state.pageIndex + 1)
                        }
                    }
                )

                DocumentSideNavigation(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(y = (-100).dp)
                        .padding(end = 12.dp),
                    currentPage = state.pageIndex,
                    pageCount = state.pageCount,
                    onPrevPage = {
                        if (state.pageIndex > 0) {
                            viewModel.selectPage(state.pageIndex - 1)
                        }
                    },
                    onNextPage = {
                        if (state.pageIndex < state.pageCount - 1) {
                            viewModel.selectPage(state.pageIndex + 1)
                        }
                    }
                )
            }
        }

        val smartOffer = state.smartWriteOffer
        LaunchedEffect(smartOffer) {
            if (smartOffer != null) {
                delay(7000L)
                viewModel.dismissSmartWrite()
            }
        }
        if (smartOffer != null) {
            val bottomAnchor = CanvasTransform.worldToScreen(
                smartOffer.anchor,
                canvasScale,
                Offset(canvasOffsetX, canvasOffsetY)
            )
            val topAnchor = CanvasTransform.worldToScreen(
                smartOffer.topAnchor,
                canvasScale,
                Offset(canvasOffsetX, canvasOffsetY)
            )
            val density = androidx.compose.ui.platform.LocalDensity.current
            val isLongText = smartOffer.candidates.any { it.length > 18 || it.contains(" ") }
            val popupHeightPx = with(density) { (if (isLongText) 90.dp else 56.dp).toPx() }
            val popupWidthPx = with(density) { (if (isLongText) 440.dp else 360.dp).toPx() }
            val dockTop = chromeBounds.dock?.top ?: (canvasSize.height - with(density) { 88.dp.toPx() })
            val topMarginPx = with(density) { 76.dp.toPx() }
            val bottomSafeLimit = (dockTop - with(density) { 10.dp.toPx() })

            // Place below handwriting if room, otherwise flip above; if neither fits, clamp cleanly above bottom dock
            val targetY = if (bottomAnchor.y + with(density) { 12.dp.toPx() } + popupHeightPx <= bottomSafeLimit) {
                bottomAnchor.y + with(density) { 12.dp.toPx() }
            } else if (topAnchor.y - with(density) { 12.dp.toPx() } - popupHeightPx >= topMarginPx) {
                topAnchor.y - with(density) { 12.dp.toPx() } - popupHeightPx
            } else {
                bottomSafeLimit - popupHeightPx
            }

            val safeX = topAnchor.x.coerceIn(16f, (canvasSize.width - popupWidthPx - 16f).coerceAtLeast(16f))
            val safeY = targetY.coerceIn(topMarginPx, (bottomSafeLimit - popupHeightPx).coerceAtLeast(topMarginPx))

            Surface(
                modifier = Modifier
                    .offset { IntOffset(safeX.roundToInt(), safeY.roundToInt()) }
                    .widthIn(min = 260.dp, max = 520.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, Color(0xFFFFEDD5))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (smartOffer.lowConfidence) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFEF3C7))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "⚠️ Low confidence — please check",
                                color = Color(0xFFB45309),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (isLongText) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Tap to convert:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandOrange
                                )
                                Spacer(Modifier.width(8.dp))
                                PEN_COLORS.take(5).forEach { color ->
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 5.dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(color))
                                            .border(
                                                width = if (smartOffer.color == color) 2.dp else 1.dp,
                                                color = if (smartOffer.color == color) BrandOrange else Color(0xFFD1D5DB),
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.recolorSmartWrite(color) }
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF1F5F9))
                                    .clickable { viewModel.dismissSmartWrite() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            smartOffer.candidates.forEach { candidate ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF8FAFC))
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                        .clickable { viewModel.acceptSmartWrite(candidate) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Draw,
                                        contentDescription = null,
                                        tint = BrandOrange,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = candidate,
                                        color = Color(0xFF1E293B),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PEN_COLORS.take(5).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(color))
                                        .border(
                                            width = if (smartOffer.color == color) 2.dp else 1.dp,
                                            color = if (smartOffer.color == color) BrandOrange else Color(0xFFD1D5DB),
                                            shape = CircleShape
                                        )
                                        .clickable { viewModel.recolorSmartWrite(color) }
                                )
                            }
                            smartOffer.candidates.forEach { candidate ->
                                Text(
                                    text = candidate,
                                    color = Color(0xFF1E293B),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFFF7ED))
                                        .border(1.dp, Color(0xFFFFEDD5), RoundedCornerShape(8.dp))
                                        .clickable { viewModel.acceptSmartWrite(candidate) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF1F5F9))
                                    .clickable { viewModel.dismissSmartWrite() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val editing = state.strokes.firstOrNull { it.id == state.editingTextId }
        if (editing != null && editing.points.isNotEmpty()) {
            val originalText = remember(editing.id) { editing.text }
            var draft by remember(editing.id) { mutableStateOf(editing.text) }
            val editFocusRequester = remember(editing.id) { FocusRequester() }

            LaunchedEffect(editing.id) {
                editFocusRequester.requestFocus()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.2f))
                    .imePadding()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            viewModel.endTextEdit()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(min = 360.dp, max = 680.dp)
                        .fillMaxWidth(0.72f)
                        .padding(16.dp)
                        .pointerInput(Unit) {
                            detectTapGestures {
                                // Consumes tap inside popup so backdrop is not triggered
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (state.isDarkTheme) Color(0xFF1E293B) else Color.White,
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.text_edit_title),
                                    tint = BrandOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    stringResource(R.string.text_edit_title),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = if (state.isDarkTheme) Color.White else Color(0xFF0F172A)
                                )
                            }

                            // Font size controls
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    stringResource(R.string.text_size_label),
                                    fontSize = 12.sp,
                                    color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                                IconButton(
                                    onClick = {
                                        val newSize = (editing.strokeWidth - TextStrokeConfig.FONT_STEP)
                                            .coerceIn(TextStrokeConfig.MIN_FONT_SIZE, TextStrokeConfig.MAX_FONT_SIZE)
                                        viewModel.setTextStrokeSize(editing.id, newSize)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Text(
                                        "−",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (state.isDarkTheme) Color.White else Color.Black
                                    )
                                }
                                Text(
                                    "${editing.strokeWidth.toInt()}px",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (state.isDarkTheme) Color.White else Color.Black
                                )
                                IconButton(
                                    onClick = {
                                        val newSize = (editing.strokeWidth + TextStrokeConfig.FONT_STEP)
                                            .coerceIn(TextStrokeConfig.MIN_FONT_SIZE, TextStrokeConfig.MAX_FONT_SIZE)
                                        viewModel.setTextStrokeSize(editing.id, newSize)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Text(
                                        "+",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (state.isDarkTheme) Color.White else Color.Black
                                    )
                                }
                            }
                        }

                        val warning = state.smartWriteWarning
                        if (warning != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(warning, color = Color(0xFFB45309), fontSize = 12.sp)
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = draft,
                            onValueChange = {
                                draft = it
                                viewModel.editStrokeText(editing.id, it)
                            },
                            singleLine = false,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = if (editing.colorValue != 0) Color(editing.colorValue) else (if (state.isDarkTheme) Color.White else Color(0xFF0F172A)),
                                fontSize = 16.sp,
                                lineHeight = 22.sp
                            ),
                            placeholder = {
                                Text(stringResource(R.string.text_edit_placeholder), color = Color.Gray, fontSize = 15.sp)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 280.dp)
                                .focusRequester(editFocusRequester),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(Modifier.height(16.dp))

                        // Footer Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Delete button
                            OutlinedButton(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    viewModel.deleteStroke(editing.id)
                                    viewModel.endTextEdit()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFEF4444)
                                ),
                                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.text_delete), fontSize = 13.sp)
                            }

                            Spacer(Modifier.weight(1f))

                            TextButton(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    viewModel.editStrokeText(editing.id, originalText)
                                    viewModel.endTextEdit()
                                }
                            ) {
                                Text(stringResource(R.string.cancel), fontSize = 13.sp)
                            }

                            Spacer(Modifier.width(8.dp))

                            Button(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    viewModel.editStrokeText(editing.id, draft)
                                    viewModel.endTextEdit()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.text_done),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.text_done), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        state.formulaSolution?.let { solution ->
            FormulaCard(
                solution = solution,
                onSolve = { latex ->
                    viewModel.updateEquationDraft(latex)
                    viewModel.dismissFormula()
                    formulaSolverPrefill = latex
                    showFormulaSolver = true
                },
                onDismiss = { viewModel.dismissFormula() },
                onRetry = { viewModel.retryEquationConversion() },
                onDraftChange = { latex -> viewModel.updateEquationDraft(latex) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 108.dp)
            )
        }

        if (state.equationBusy) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xF21C2130),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF818CF8)
                    )
                    Text(
                        "Recognizing equationÔÇª",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (state.smartWriteBusy && smartOffer == null && editing == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xF21C2130)
            ) {
                Text(
                    "Reading handwritingÔÇª",
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        if (shapePromptVisible) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        "Convert to shape?",
                        color = Color(0xFF1F2937),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        "Converts automatically",
                        color = Color(0xFF6B7280),
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            shapePrompt = null
                            shapePromptVisible = false
                        }) {
                            Text("No", color = Color(0xFF4B5563), fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val prompt = shapePrompt
                                if (prompt != null) viewModel.replaceStroke(prompt.replacement)
                                shapePrompt = null
                                shapePromptVisible = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                        ) {
                            Text("Yes")
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showAiPanel,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(100))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x33000000))
                    .clickable { showAiPanel = false }
            ) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(320.dp)
                        .clickable { },
                    color = Color(0xFF1C2130),
                    shadowElevation = 6.dp
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "AI",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showAiPanel = false }) {
                                Text("Close", color = Color(0xFFC7D2FE))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Four-finger tap opens and closes this panel.",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(20.dp))
                        listOf(
                            "Lesson step" to "Walk the class through the next step on the board.",
                            "Explain" to "Restate what is on the canvas in plain language.",
                            "Quiz" to "Turn the current page into a short check.",
                            "Voice" to "Listen, then place the answer on the board."
                        ).forEach { (title, detail) ->
                            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(detail, color = Color(0xFFCBD5E1), fontSize = 13.sp)
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }

        // 5. Left Floating Sidebar
        AnimatedVisibility(
            visible = showSidebar,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(100))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x40000000))
                    .clickable { showSidebar = false }
            ) {
                val isDark = state.isDarkTheme
                Surface(
                    shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                    color = if (isDark) Color(0xFF1E293B) else Color.White,
                    border = if (isDark) BorderStroke(1.dp, Color(0xFF334155)) else null,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Sidebar Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "AvitriSphare",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1F2937)
                                    )
                                    Text(
                                        stringResource(R.string.app_subtitle),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
                                    )
                                }
                                IconButton(
                                    onClick = { showSidebar = false },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = stringResource(R.string.close),
                                        tint = if (isDark) Color(0xFFCBD5E1) else Color(0xFF6B7280)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Section 1: Account
                            SidebarSectionLabel(title = stringResource(R.string.sidebar_account), isDark = isDark)
                            SidebarMenuItem(
                                icon = Icons.Default.Person,
                                label = stringResource(R.string.tool_profile),
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showProfileDialog = true
                                }
                            )

                            Divider(
                                color = if (isDark) Color(0xFF334155) else Color(0xFFF3F4F6),
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            // Section 2: Board & Files
                            SidebarSectionLabel(title = stringResource(R.string.sidebar_board_files), isDark = isDark)
                            SidebarMenuItem(
                                icon = Icons.Default.Edit,
                                label = stringResource(R.string.menu_rename_board),
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showEditTitleDialog = true
                                }
                            )

                            SidebarMenuItem(
                                icon = Icons.Default.FolderOpen,
                                label = stringResource(R.string.menu_open),
                                shortcut = "Ctrl+O",
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    onNavigateBack()
                                }
                            )

                            SidebarMenuItem(
                                icon = Icons.Default.FolderOpen,
                                label = stringResource(R.string.menu_open_iwb),
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showGshPickerDialog = true
                                }
                            )

                            SidebarMenuItem(
                                icon = Icons.Default.IosShare,
                                label = stringResource(R.string.menu_export_lesson),
                                shortcut = "Ctrl+Shift+E",
                                isSelected = true,
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    exportResult = null
                                    showExportLessonDialog = true
                                }
                            )

                            Divider(
                                color = if (isDark) Color(0xFF334155) else Color(0xFFF3F4F6),
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            // Section 3: Canvas & Tools
                            SidebarSectionLabel(title = stringResource(R.string.sidebar_canvas_tools), isDark = isDark)
                            SidebarMenuItem(
                                icon = Icons.Default.Hub,
                                label = stringResource(R.string.menu_mind_map_templates),
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showMindmapTemplateDialog = true
                                }
                            )

                            SidebarMenuItem(
                                icon = Icons.Default.Search,
                                label = stringResource(R.string.menu_find_on_canvas),
                                shortcut = "Ctrl+F",
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showCommandPalette = true
                                }
                            )

                            SidebarMenuItem(
                                icon = Icons.Default.Bolt,
                                label = stringResource(R.string.menu_command_palette),
                                shortcut = "Ctrl+/",
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showCommandPalette = true
                                }
                            )

                            SidebarMenuItem(
                                icon = Icons.Default.LayersClear,
                                label = stringResource(R.string.tool_clean_all),
                                iconTint = Color(0xFFEF4444),
                                textColor = Color(0xFFEF4444),
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showCleanAllDialog = true
                                }
                            )

                            Divider(
                                color = if (isDark) Color(0xFF334155) else Color(0xFFF3F4F6),
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            // Section 4: Layout & Help
                            SidebarSectionLabel(title = stringResource(R.string.sidebar_layout_help), isDark = isDark)
                            SidebarMenuItem(
                                icon = if (state.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                label = if (state.isDarkTheme) stringResource(R.string.theme_light) else stringResource(R.string.theme_dark),
                                isDark = isDark,
                                onClick = {
                                    viewModel.toggleAppTheme()
                                }
                            )

                            val isLeftNavbar = state.navbarPosition == NavbarPosition.LEFT
                            SidebarMenuItem(
                                icon = Icons.Default.SwapHoriz,
                                label = if (isLeftNavbar) stringResource(R.string.navbar_bottom) else stringResource(R.string.navbar_left),
                                isDark = isDark,
                                onClick = {
                                    viewModel.toggleNavbarPosition()
                                }
                            )

                            SidebarMenuItem(
                                icon = Icons.Default.HelpOutline,
                                label = stringResource(R.string.menu_help),
                                shortcut = "?",
                                isDark = isDark,
                                onClick = {
                                    showSidebar = false
                                    showHelpDialog = true
                                }
                            )
                        }

                        // Exit button pinned at the bottom of the main menu
                        Divider(
                            color = if (isDark) Color(0xFF334155) else Color(0xFFF3F4F6),
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        SidebarMenuItem(
                            icon = Icons.Default.Logout,
                            label = stringResource(R.string.tool_exit),
                            iconTint = Color(0xFFEF4444),
                            textColor = Color(0xFFEF4444),
                            isDark = isDark,
                            onClick = {
                                showSidebar = false
                                showExitConfirmDialog = true
                            }
                        )
                    }
                }
            }
        }

        com.avitrisphare.whiteboard.presentation.live.CanvasLiveOverlay(
            classroomName = liveClassroomName,
            subjectName = liveSubjectName,
            onExpandStage = onOpenLiveClass,
            viewModel = liveViewModel
        )

        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = LocalAvitriSphareColors.current.brand
            )
        }
    }

    if (showLiveClass) {
        LiveClassPanel(onClose = { showLiveClass = false })
    }

    if (showLiveCollabDialog) {
        LiveCollaborationDialog(
            context = context,
            isActive = state.isLiveCollabActive,
            userName = state.userName,
            collabRoomId = state.collabRoomId,
            onStartSession = { viewModel.startLiveSession() },
            onStopSession = { viewModel.stopLiveSession() },
            onUserNameChange = { viewModel.setUserName(it) },
            onDismiss = { showLiveCollabDialog = false }
        )
    }

    if (showMindmapTemplateDialog) {
        MindmapTemplateDialog(
            onDismiss = { showMindmapTemplateDialog = false },
            onSelectTemplate = { kind ->
                showMindmapTemplateDialog = false
                val screenCenter = if (canvasSize.width > 0f && canvasSize.height > 0f) {
                    Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                } else {
                    Offset(540f, 400f)
                }
                val center = CanvasTransform.screenToWorld(
                    screenPoint = screenCenter,
                    scale = canvasScale,
                    offset = Offset(canvasOffsetX, canvasOffsetY)
                )
                viewModel.createMindMapTemplate(
                    kind = kind,
                    center = center,
                    viewportWidth = canvasSize.width,
                    viewportHeight = canvasSize.height
                )
            }
        )
    }

    // Command Palette Dialog
    LaunchedEffect(showCommandPalette) {
        if (!showCommandPalette) commandSearchQuery = ""
    }
    if (showCommandPalette) {
        val isDark = state.isDarkTheme || isSystemInDarkTheme()
        val dialogBg = if (isDark) Color(0xFF1E293B) else Color.White

        Dialog(onDismissRequest = {
            commandSearchQuery = ""
            showCommandPalette = false
        }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = dialogBg,
                border = if (isDark) BorderStroke(1.dp, Color(0xFF334155)) else null,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = commandSearchQuery,
                        onValueChange = { commandSearchQuery = it },
                        placeholder = { Text("Search tools & commands...", color = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF9CA3AF)) },
                        trailingIcon = if (commandSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { commandSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280))
                                }
                            }
                        } else null,
                        textStyle = TextStyle(
                            color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF111827),
                            fontSize = 14.sp
                        ),
                        colors = boardFieldColors(isDark),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                    listOf(
                        "Insert Image" to { showCommandPalette = false; imagePickerLauncher.launch(arrayOf("image/*")) },
                        "Draw Rectangle" to { showCommandPalette = false; viewModel.setTool(WhiteboardTool.RECTANGLE) },
                        "Draw Diamond" to { showCommandPalette = false; viewModel.setTool(WhiteboardTool.DIAMOND) },
                        "Draw Arrow" to { showCommandPalette = false; viewModel.setTool(WhiteboardTool.ARROW) },
                        "Toggle Laser Pointer" to { showCommandPalette = false; viewModel.setTool(WhiteboardTool.LASER) },
                        "Place ruler" to { showCommandPalette = false; placeMathTool(MathToolKind.RULER, canvasCenter()) },
                        "Place compass" to { showCommandPalette = false; placeMathTool(MathToolKind.COMPASS, canvasCenter()) },
                        "Place protractor" to { showCommandPalette = false; placeMathTool(MathToolKind.PROTRACTOR, canvasCenter()) },
                        "Place set square" to { showCommandPalette = false; placeMathTool(MathToolKind.SET_SQUARE, canvasCenter()) },
                        "Place triangle" to { showCommandPalette = false; placeMathTool(MathToolKind.TRIANGLE, canvasCenter()) },
                        "Flowchart: 3 Connected Nodes" to { showCommandPalette = false; viewModel.createThreeNodeFlowchart(canvasCenter()) },
                        "Flowchart: Process Node" to { showCommandPalette = false; viewModel.addFlowchartNode("process", canvasCenter()) },
                        "Flowchart: Decision Node" to { showCommandPalette = false; viewModel.addFlowchartNode("decision", canvasCenter()) },
                        "Flowchart: Terminator Node" to { showCommandPalette = false; viewModel.addFlowchartNode("terminator", canvasCenter()) },
                        "Start Live Collaboration" to { showCommandPalette = false; showLiveCollabDialog = true },
                        "Mind Map: Open Templates" to { showCommandPalette = false; showMindmapTemplateDialog = true },
                        "Stickers & Emoji" to { showCommandPalette = false; showStickerEmojiDialog = true },
                        "Countdown Timer" to { showCommandPalette = false; timerState = timerState.copy(isVisible = true); bringToolToFront(UtilityToolKind.TIMER) },
                        "Stopwatch" to { showCommandPalette = false; stopwatchState = stopwatchState.copy(isVisible = true); bringToolToFront(UtilityToolKind.STOPWATCH) },
                        "Scientific Calculator" to { showCommandPalette = false; calculatorState = calculatorState.copy(isVisible = true); bringToolToFront(UtilityToolKind.CALCULATOR) },
                        "Periodic Table" to { showCommandPalette = false; periodicTableState = periodicTableState.copy(isVisible = true); bringToolToFront(UtilityToolKind.PERIODIC_TABLE) },
                        "Virtual Labs: Open Simulations" to { showCommandPalette = false; showVirtualLabsLibrary = true },
                        "Graph paper" to { showCommandPalette = false; viewModel.toggleGraphPaper() },
                        "Standard eraser" to { showCommandPalette = false; viewModel.setEraserMode(EraserMode.STANDARD) },
                        "Smart eraser" to { showCommandPalette = false; viewModel.setEraserMode(EraserMode.SMART) },
                        "Clean all (everything including pen)" to { showCommandPalette = false; showCleanAllDialog = true },
                        "Clear page" to { showCommandPalette = false; showClearDialog = true },
                        "Export as PNG" to { showCommandPalette = false; viewModel.exportAsPng(context) { exportedUri = it; showExportDialog = true } },
                        "Export lesson (PDF/PNG/GSH)" to {
                            showCommandPalette = false
                            exportResult = null
                            showExportLessonDialog = true
                        },
                        "Open GSH Lesson (.gsh)" to {
                            showCommandPalette = false
                            showGshPickerDialog = true
                        },
                        "Reset Zoom (100%)" to { showCommandPalette = false; viewModel.resetTransform() },
                        "Fit to Content" to { showCommandPalette = false; viewModel.fitToContent(canvasSize.width, canvasSize.height) },
                        "Paste from clipboard" to { showCommandPalette = false; viewModel.pasteStrokeClipboard() },
                        "Add new page" to { showCommandPalette = false; viewModel.addPage() },
                        "Duplicate current page" to { showCommandPalette = false; viewModel.duplicatePage(state.pageIndex) }
                    ).filter { it.first.contains(commandSearchQuery, ignoreCase = true) }
                        .forEach { (name, action) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { action() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Bolt, null, tint = Color(0xFF5B5BD6), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    name,
                                    fontSize = 14.sp,
                                    color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1F2937),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHelpDialog) {
        val isDark = state.isDarkTheme || isSystemInDarkTheme()
        val textPrimary = if (isDark) Color(0xFFE2E8F0) else Color(0xFF4B5563)
        val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
        BoardModal(
            title = "Whiteboard guide",
            onDismiss = { showHelpDialog = false },
            confirmLabel = "Got it",
            onConfirm = { showHelpDialog = false },
            cancelLabel = null,
            isDark = isDark
        ) {
            Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(
                    "V selects. H pans. R rectangle, D diamond, O circle, A arrow, L line. P pen, plus pencil, marker, highlighter, and brush. T text. E eraser: Standard erases inside the circle, Smart removes the whole stroke. Palm touches wider than 3 cm are ignored while a stylus is down. K laser, B bucket fill, 9 inserts an image.",
                    fontSize = 13.sp,
                    color = textPrimary,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "Drag the ruler, compass, or protractor from the toolbar onto the board. Drag either end to rotate. On the compass, drag the pencil to set the radius in centimetres, then tap it to draw a circle or sweep it to draw an arc. On the protractor, tap the scale to mark an angle in degrees. Draw along the ruler edge to place a straight line with its length. Two fingers on a tool move and rotate it. Drag a tool back to the toolbar to remove it. Graph paper adds a squared background. A rough circle, ellipse, rectangle, square, triangle, line, arrow, star, or diamond offers Convert to shape half a second after you lift the pen. Yes converts it, No keeps the drawing, and no answer converts it after two seconds. Turn Shape recognition off in the menu for free drawing. A converted shape can be moved, resized from its corners, and recoloured.",
                    fontSize = 12.sp,
                    color = textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Pinch with 2 fingers on empty board to zoom from 10% to 500%. Two fingers also pan. Ctrl+Z undoes, Ctrl+Y redoes. Double tap fits the page.", fontSize = 12.sp, color = textSecondary)
                if (state.panelIdForHelp.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Panel: ${state.panelIdForHelp} ┬À ${state.licenseStateForHelp}",
                        fontSize = 11.sp,
                        color = if (isDark) Color(0xFF64748B) else Color(0xFF9CA3AF)
                    )
                }
            }
        }
    }

    if (showImageSearch) {
        val isDark = state.isDarkTheme || isSystemInDarkTheme()
        val dialogBg = if (isDark) Color(0xFF1E293B) else Color.White
        val subtitleColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)

        Dialog(
            onDismissRequest = { showImageSearch = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = dialogBg,
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                modifier = Modifier
                    .widthIn(min = 360.dp, max = 800.dp)
                    .fillMaxWidth(0.92f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFF7ED))
                                    .border(1.dp, Color(0xFFFFEDD5), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = BrandOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Google Images",
                                    color = if (isDark) Color.White else Color(0xFF0F172A),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap any picture to paste it onto the whiteboard",
                                    fontSize = 11.5.sp,
                                    color = subtitleColor
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable { showImageSearch = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Search input bar with orange Search action button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = imageQuery,
                            onValueChange = { imageQuery = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.search_google_images), color = if (isDark) Color(0xFF94A3B8) else Color(0xFF9CA3AF)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = BrandOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            textStyle = TextStyle(
                                color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF111827),
                                fontSize = 14.sp
                            ),
                            colors = boardFieldColors(isDark),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { imageSearchTerm = imageQuery.trim() }),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .height(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BrandOrange)
                                .clickable { imageSearchTerm = imageQuery.trim() }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Search",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Quick topic chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickTopics = listOf("Diagram", "Physics", "Chemistry", "Biology", "Math", "Car", "Nature", "Map")
                        quickTopics.forEach { topic ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDark) Color(0xFF334155) else Color(0xFFF8FAFC))
                                    .border(1.dp, if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .clickable {
                                        imageQuery = topic
                                        imageSearchTerm = topic
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = topic,
                                    fontSize = 11.sp,
                                    color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // WebView Frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    ) {
                        AndroidView(
                            factory = { viewContext ->
                                android.webkit.WebView(viewContext).apply {
                                    setBackgroundColor(android.graphics.Color.WHITE)
                                    browseInsideApp(onImage = { raw ->
                                        val image = googleImageResultUrl(raw) ?: raw
                                        if (image.startsWith("http://") || image.startsWith("https://") || image.startsWith("data:image/")) {
                                            val centerWorld = CanvasTransform.screenToWorld(
                                                screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                                scale = canvasScale,
                                                offset = Offset(canvasOffsetX, canvasOffsetY)
                                            )
                                            viewModel.addImage(image, centerWorld)
                                            Toast.makeText(context, "Image copied to canvas!", Toast.LENGTH_SHORT).show()
                                            showImageSearch = false
                                        }
                                    })
                                }
                            },
                            update = { web ->
                                val target = if (imageSearchTerm.isBlank()) {
                                    "https://images.google.com"
                                } else {
                                    googleImageSearchUrl(imageSearchTerm)
                                }
                                if (web.tag != target) {
                                    web.tag = target
                                    web.loadUrl(target)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Bottom info and clipboard row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "💡 Tap any picture to copy & paste onto canvas",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable {
                                    val clip = (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager)
                                        ?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                    if (!clip.isNullOrBlank() && (clip.startsWith("http://") || clip.startsWith("https://") || clip.startsWith("data:image/"))) {
                                        val centerWorld = CanvasTransform.screenToWorld(
                                            screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                            scale = canvasScale,
                                            offset = Offset(canvasOffsetX, canvasOffsetY)
                                        )
                                        viewModel.addImage(clip, centerWorld)
                                        Toast.makeText(context, "Pasted from clipboard!", Toast.LENGTH_SHORT).show()
                                        showImageSearch = false
                                    } else {
                                        Toast.makeText(context, "No image link found in clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "📋 Paste link from Clipboard",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandOrange
                            )
                        }
                    }
                }
            }
        }
    }

    if (showYouTubeDialog) {
        val isDark = state.isDarkTheme || isSystemInDarkTheme()
        val dialogBg = if (isDark) Color(0xFF1E293B) else Color.White
        val subtitleColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)

        Dialog(
            onDismissRequest = { showYouTubeDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = dialogBg,
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                modifier = Modifier
                    .widthIn(min = 360.dp, max = 800.dp)
                    .fillMaxWidth(0.92f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFEF2F2))
                                    .border(1.dp, Color(0xFFFEE2E2), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "YouTube",
                                    color = if (isDark) Color.White else Color(0xFF0F172A),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Search or tap a video to add it to your whiteboard",
                                    fontSize = 11.5.sp,
                                    color = subtitleColor
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable { showYouTubeDialog = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Search input bar with orange Search action button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = youtubeQuery,
                            onValueChange = { youtubeQuery = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.search_youtube_videos), color = if (isDark) Color(0xFF94A3B8) else Color(0xFF9CA3AF)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = BrandOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            textStyle = TextStyle(
                                color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF111827),
                                fontSize = 14.sp
                            ),
                            colors = boardFieldColors(isDark),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                val trimmed = youtubeQuery.trim()
                                if (youtubeVideoId(trimmed) != null) {
                                    val centerWorld = CanvasTransform.screenToWorld(
                                        screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                        scale = canvasScale,
                                        offset = Offset(canvasOffsetX, canvasOffsetY)
                                    )
                                    viewModel.addYouTube(trimmed, centerWorld)
                                    Toast.makeText(context, "YouTube video added to canvas!", Toast.LENGTH_SHORT).show()
                                    showYouTubeDialog = false
                                } else {
                                    youtubeSearchTerm = trimmed
                                }
                            }),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .height(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BrandOrange)
                                .clickable {
                                    val trimmed = youtubeQuery.trim()
                                    if (youtubeVideoId(trimmed) != null) {
                                        val centerWorld = CanvasTransform.screenToWorld(
                                            screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                            scale = canvasScale,
                                            offset = Offset(canvasOffsetX, canvasOffsetY)
                                        )
                                        viewModel.addYouTube(trimmed, centerWorld)
                                        Toast.makeText(context, "YouTube video added to canvas!", Toast.LENGTH_SHORT).show()
                                        showYouTubeDialog = false
                                    } else {
                                        youtubeSearchTerm = trimmed
                                    }
                                }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Search",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Quick educational topic chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickTopics = listOf("Physics", "Math", "Chemistry", "Biology", "Science", "History", "Coding", "Tutorial", "Animation")
                        quickTopics.forEach { topic ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDark) Color(0xFF334155) else Color(0xFFF8FAFC))
                                    .border(1.dp, if (isDark) Color(0xFF475569) else Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .clickable {
                                        youtubeQuery = topic
                                        youtubeSearchTerm = topic
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = topic,
                                    fontSize = 11.sp,
                                    color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // WebView Frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    ) {
                        AndroidView(
                            factory = { viewContext ->
                                android.webkit.WebView(viewContext).apply {
                                    setBackgroundColor(android.graphics.Color.WHITE)
                                    browseInsideApp(
                                        onVideo = { url ->
                                            if (youtubeVideoId(url) != null) {
                                                val centerWorld = CanvasTransform.screenToWorld(
                                                    screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                                    scale = canvasScale,
                                                    offset = Offset(canvasOffsetX, canvasOffsetY)
                                                )
                                                viewModel.addYouTube(url, centerWorld)
                                                Toast.makeText(context, "YouTube video added to canvas!", Toast.LENGTH_SHORT).show()
                                                showYouTubeDialog = false
                                            }
                                        },
                                        onNavigate = { url ->
                                            if (youtubeVideoId(url) != null) {
                                                val centerWorld = CanvasTransform.screenToWorld(
                                                    screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                                    scale = canvasScale,
                                                    offset = Offset(canvasOffsetX, canvasOffsetY)
                                                )
                                                viewModel.addYouTube(url, centerWorld)
                                                Toast.makeText(context, "YouTube video added to canvas!", Toast.LENGTH_SHORT).show()
                                                showYouTubeDialog = false
                                                true
                                            } else false
                                        }
                                    )
                                }
                            },
                            update = { web ->
                                val target = if (youtubeSearchTerm.isBlank()) {
                                    "https://m.youtube.com"
                                } else {
                                    youtubeSearchUrl(youtubeSearchTerm)
                                }
                                if (web.tag != target) {
                                    web.tag = target
                                    web.loadUrl(target)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Bottom info and clipboard row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "💡 Tap any video to place it on the whiteboard",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable {
                                    val clip = (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager)
                                        ?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                    if (!clip.isNullOrBlank() && youtubeVideoId(clip) != null) {
                                        val centerWorld = CanvasTransform.screenToWorld(
                                            screenPoint = Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                                            scale = canvasScale,
                                            offset = Offset(canvasOffsetX, canvasOffsetY)
                                        )
                                        viewModel.addYouTube(clip, centerWorld)
                                        Toast.makeText(context, "Pasted YouTube video from clipboard!", Toast.LENGTH_SHORT).show()
                                        showYouTubeDialog = false
                                    } else {
                                        Toast.makeText(context, "No YouTube video link found in clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "📋 Paste link from Clipboard",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandOrange
                            )
                        }
                    }
                }
            }
        }
    }

    if (paneWebIndex >= 0) {
        BoardModal(
            title = "Open a page",
            onDismiss = { paneWebIndex = -1 },
            confirmLabel = "Open",
            onConfirm = {
                viewModel.openPaneWeb(paneWebIndex, paneWebAddress)
                paneWebIndex = -1
            }
        ) {
            OutlinedTextField(
                value = paneWebAddress,
                onValueChange = { paneWebAddress = it },
                singleLine = true,
                placeholder = { Text("https://") },
                colors = boardFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showWebEmbedDialog) {
        BoardModal(
            title = "Website",
            onDismiss = { showWebEmbedDialog = false },
            confirmLabel = "Embed",
            onConfirm = {
                viewModel.addWebEmbed(textInputValue.ifBlank { "https://avitrisphere.app" }, pendingWorldPoint)
                showWebEmbedDialog = false
            }
        ) {
            OutlinedTextField(
                value = textInputValue,
                onValueChange = { textInputValue = it },
                placeholder = { Text("https://example.com") },
                singleLine = true,
                colors = boardFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showTextInputDialog) {
        BoardModal(
            title = "Add text",
            onDismiss = { showTextInputDialog = false },
            confirmLabel = "Add",
            onConfirm = {
                viewModel.addTextOrSticky(
                    text = textInputValue,
                    worldPoint = pendingWorldPoint,
                    isSticky = false,
                    color = state.selectedColor
                )
                showTextInputDialog = false
            }
        ) {
            OutlinedTextField(
                value = textInputValue,
                onValueChange = { textInputValue = it },
                placeholder = { Text("Type somethingÔÇª") },
                colors = boardFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (editingNodeStrokeId != null) {
        BoardModal(
            title = "Edit Text",
            onDismiss = {
                keyboardController?.hide()
                focusManager.clearFocus()
                editingNodeStrokeId = null
            },
            confirmLabel = "Save",
            onConfirm = {
                keyboardController?.hide()
                focusManager.clearFocus()
                editingNodeStrokeId?.let { id ->
                    viewModel.updateStrokeText(id, editingNodeText)
                    val latest = viewModel.state.value
                    boardStage?.syncPage(
                        strokes = latest.strokes,
                        background = latest.canvasBackground,
                        showGrid = latest.showGrid,
                        dark = latest.isDarkCanvas,
                        scale = latest.scale,
                        offsetX = latest.offsetX,
                        offsetY = latest.offsetY,
                        selected = latest.selectedStrokeIds,
                        customBackgroundUri = latest.pageCustomBackgroundUris.getOrElse(latest.pageIndex) { "" },
                        pageIndex = latest.pageIndex
                    )
                    boardStage?.invalidate()
                }
                editingNodeStrokeId = null
            }
        ) {
            OutlinedTextField(
                value = editingNodeText,
                onValueChange = { editingNodeText = it },
                placeholder = { Text("Type text for this mind map shapeÔÇª") },
                colors = boardFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 280.dp),
                singleLine = false,
                minLines = 3,
                maxLines = 10
            )
        }
    }

    if (showEditTitleDialog) {
        var editedTitle by remember(state.noteTitle) { mutableStateOf(state.noteTitle) }
        var editedSubtitle by remember(state.noteSubtitle) { mutableStateOf(state.noteSubtitle) }
        BoardModal(
            title = stringResource(R.string.dialog_edit_title),
            onDismiss = { showEditTitleDialog = false },
            confirmLabel = stringResource(R.string.save),
            isDark = state.isDarkTheme,
            onConfirm = {
                viewModel.updateTitleAndSubtitle(editedTitle.ifBlank { "Untitled" }, editedSubtitle)
                showEditTitleDialog = false
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Board Title",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
                )
                OutlinedTextField(
                    value = editedTitle,
                    onValueChange = { editedTitle = it },
                    singleLine = true,
                    colors = boardFieldColors(state.isDarkTheme),
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Grade 11-C · Physics", fontSize = 13.sp) }
                )
                Text(
                    "Subtitle / Topic",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
                )
                OutlinedTextField(
                    value = editedSubtitle,
                    onValueChange = { editedSubtitle = it },
                    singleLine = true,
                    colors = boardFieldColors(state.isDarkTheme),
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Projectile motion", fontSize = 13.sp) }
                )
            }
        }
    }

    if (showProfileDialog) {
        val isDark = state.isDarkTheme
        val snapshot = remember(showProfileDialog) { panelSession?.snapshot() }
        var isLoadingProfile by remember(showProfileDialog) { mutableStateOf(true) }
        var teacherProfile by remember(showProfileDialog) {
            mutableStateOf<com.avitrisphare.whiteboard.data.remote.TeacherSelfProfile?>(null)
        }
        var profileError by remember(showProfileDialog) { mutableStateOf<String?>(null) }

        LaunchedEffect(showProfileDialog) {
            isLoadingProfile = true
            profileError = null
            when (val res = viewModel.loadTeacherProfile()) {
                is com.avitrisphare.whiteboard.data.remote.ApiCall.Ok -> {
                    teacherProfile = res.value
                }
                is com.avitrisphare.whiteboard.data.remote.ApiCall.Err -> {
                    profileError = res.message
                }
            }
            isLoadingProfile = false
        }

        val displayName = teacherProfile?.name
            ?: snapshot?.teacher?.name
            ?: state.userName.ifBlank { "Teacher" }
        val displayEmail = teacherProfile?.email
            ?: snapshot?.teacher?.email.orEmpty()
        val displaySchool = teacherProfile?.schoolName
            ?: snapshot?.schoolName.orEmpty()
        val initials = displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "T" }

        BoardModal(
            title = stringResource(R.string.tool_profile),
            onDismiss = { showProfileDialog = false },
            confirmLabel = null,
            onConfirm = null,
            cancelLabel = stringResource(R.string.close),
            isDark = isDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(LocalAvitriSphareColors.current.brand),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                        )
                        if (displayEmail.isNotBlank()) {
                            Text(
                                text = displayEmail,
                                fontSize = 12.5.sp,
                                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                            )
                        }
                        if (displaySchool.isNotBlank()) {
                            Text(
                                text = displaySchool,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = LocalAvitriSphareColors.current.brand
                            )
                        }
                    }
                }

                if (isLoadingProfile) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = LocalAvitriSphareColors.current.brand
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Loading teacher details...",
                            fontSize = 12.5.sp,
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                        )
                    }
                } else {
                    if (profileError != null && teacherProfile == null) {
                        Text(
                            text = "Showing saved panel details ($profileError)",
                            fontSize = 11.5.sp,
                            color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
                        )
                    }

                    val phoneText = teacherProfile?.phone?.takeIf { it.isNotBlank() } ?: "Not provided"
                    val departmentText = teacherProfile?.department?.takeIf { it.isNotBlank() } ?: "Not provided"
                    val qualificationsText = teacherProfile?.qualifications?.takeIf { it.isNotBlank() } ?: "Not provided"
                    val experienceText = teacherProfile?.experienceYears?.let {
                        if (it == 1) "1 year" else "$it years"
                    } ?: "Not provided"
                    val subjectsText = teacherProfile?.subjects
                        ?.takeIf { it.isNotEmpty() }
                        ?.joinToString(", ")
                        ?: snapshot?.teacher?.subject?.takeIf { it.isNotBlank() }
                        ?: "Not assigned"
                    val classroomsText = teacherProfile?.classrooms
                        ?.takeIf { it.isNotEmpty() }
                        ?.joinToString(", ")
                        ?: snapshot?.classroomName?.takeIf { it.isNotBlank() }
                        ?: "Not assigned"

                    ProfileDetailRow("Phone", phoneText, isDark)
                    ProfileDetailRow("Department", departmentText, isDark)
                    ProfileDetailRow("Qualifications", qualificationsText, isDark)
                    ProfileDetailRow("Experience", experienceText, isDark)
                    ProfileDetailRow("Subjects", subjectsText, isDark)
                    ProfileDetailRow("Assigned Classes", classroomsText, isDark)
                }

                Text(
                    text = "Teacher details are synced from the Teacher App and are read-only here.",
                    fontSize = 11.sp,
                    color = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
                )
            }
        }
    }

    if (showExitConfirmDialog) {
        val isDark = state.isDarkTheme
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.tool_exit),
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.logout_confirm_msg),
                    color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirmDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_yes),
                        color = Color(0xFFEF4444),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                    )
                }
            },
            containerColor = if (isDark) Color(0xFF1E293B) else Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showDeleteDialog) {
        BoardModal(
            title = stringResource(R.string.dialog_delete_title),
            onDismiss = { showDeleteDialog = false },
            confirmLabel = stringResource(R.string.delete),
            isDark = state.isDarkTheme,
            onConfirm = {
                viewModel.deleteNote { onNavigateBack() }
                showDeleteDialog = false
            },
            confirmDestructive = true
        ) {
            Text(stringResource(R.string.dialog_delete_msg), color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF6B7280), fontSize = 14.sp)
        }
    }

    if (state.showCloseSplitDialog) {
        val activePaneIndex = state.splitActive.coerceIn(0, (state.splitPanes.size - 1).coerceAtLeast(0))
        val activePane = state.splitPanes.getOrNull(activePaneIndex)
        val activeStrokeCount = activePane?.strokes?.size ?: 0
        val totalStrokes = state.splitPanes.sumOf { it.strokes.size }

        BoardModal(
            title = stringResource(R.string.dialog_split_leave_title),
            onDismiss = { viewModel.dismissCloseSplitDialog() },
            confirmLabel = stringResource(R.string.dialog_keep_active),
            isDark = state.isDarkTheme,
            onConfirm = { viewModel.closeSplit(activePaneIndex) }
        ) {
            Text(stringResource(R.string.dialog_split_leave_msg), color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF6B7280), fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "Active: Pane ${activePaneIndex + 1} ($activeStrokeCount stroke${if (activeStrokeCount == 1) "" else "s"})",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (state.isDarkTheme) Color(0xFF60A5FA) else Color(0xFF2563EB)
            )
            if (state.splitPanes.size == 2 || (totalStrokes > activeStrokeCount && state.splitPanes.size > 1)) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.splitPanes.size == 2) {
                        val otherIndex = if (activePaneIndex == 0) 1 else 0
                        val otherPane = state.splitPanes.getOrNull(otherIndex)
                        val otherCount = otherPane?.strokes?.size ?: 0
                        TextButton(
                            onClick = { viewModel.closeSplit(otherIndex) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                        ) {
                            Text("Keep Pane ${otherIndex + 1} ($otherCount)", fontSize = 12.sp, color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155))
                        }
                    }
                    if (totalStrokes > activeStrokeCount && state.splitPanes.size > 1) {
                        TextButton(
                            onClick = { viewModel.closeSplit(-1) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                        ) {
                            Text("Combine All ($totalStrokes)", fontSize = 12.sp, color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155))
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        BoardModal(
            title = stringResource(R.string.dialog_clear_title),
            onDismiss = { showClearDialog = false },
            confirmLabel = stringResource(R.string.dialog_clear_title),
            isDark = state.isDarkTheme,
            onConfirm = {
                viewModel.clearCanvas()
                removeAllMathTools()
                boardStage?.clearAll()
                showClearDialog = false
            },
            confirmDestructive = true
        ) {
            Text(stringResource(R.string.dialog_clear_msg), color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF6B7280), fontSize = 14.sp)
        }
    }

    if (showCleanAllDialog) {
        BoardModal(
            title = stringResource(R.string.dialog_clean_all_title),
            onDismiss = { showCleanAllDialog = false },
            confirmLabel = stringResource(R.string.tool_clean_all),
            onConfirm = {
                viewModel.clearCanvas()
                removeAllMathTools()
                boardStage?.clearAll()
                showCleanAllDialog = false
            },
            confirmDestructive = true
        ) {
            Text(stringResource(R.string.dialog_clean_all_msg), color = Color(0xFF6B7280), fontSize = 14.sp)
        }
    }

    if (showExportDialog && exportedUri != null) {
        BoardModal(
            title = stringResource(R.string.dialog_exported_title),
            isDark = state.isDarkTheme,
            onDismiss = {
                showExportDialog = false
                exportedUri = null
            },
            confirmLabel = stringResource(R.string.share),
            onConfirm = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, exportedUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Note"))
                showExportDialog = false
                exportedUri = null
            },
            cancelLabel = null
        ) {
            Text(stringResource(R.string.dialog_exported_msg), color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF6B7280), fontSize = 14.sp)
        }
    }

    // Export lesson dialog (PDF, PNG ZIP, IWB)
    if (showExportLessonDialog) {
        val allPages = viewModel.getAllPages()
        ExportLessonDialog(
            initialTitle = state.noteTitle,
            pageCount = allPages.size.coerceAtLeast(1),
            isExporting = isExporting,
            exportProgress = exportProgress,
            exportStatusMessage = exportStatusMessage,
            exportResult = exportResult,
            isDark = state.isDarkTheme,
            onDismiss = {
                showExportLessonDialog = false
                exportResult = null
                isExporting = false
            },
            onStartExport = { title, format, destination ->
                isExporting = true
                exportProgress = 0.05f
                exportStatusMessage = "Starting export for ${format.displayName}..."
                viewModel.exportLesson(
                    context = context,
                    lessonTitle = title,
                    format = format,
                    destination = destination,
                    onProgress = { progress, message ->
                        exportProgress = progress
                        exportStatusMessage = message
                    },
                    onResult = { result ->
                        isExporting = false
                        exportResult = result
                    }
                )
            },
            onOpenFile = { result ->
                WhiteboardExportManager.openExportedFile(context, result)
            },
            onShareFile = { result ->
                WhiteboardExportManager.launchShareIntent(context, result, state.noteTitle)
            }
        )
    }

    if (showGshPickerDialog) {
        com.avitrisphare.whiteboard.presentation.canvas.export.GshLessonPickerDialog(
            isDark = state.isDarkTheme,
            onSelectUri = { uri ->
                viewModel.importIwbFile(context, uri, targetNoteId = noteId) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            },
            onBrowseSystem = {
                iwbPickerLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = { showGshPickerDialog = false }
        )
    }

    if (showStickerEmojiDialog) {
        StickerEmojiPickerDialog(
            onDismiss = { showStickerEmojiDialog = false },
            onSelectSticker = { kind, text ->
                val centerWorld = CanvasTransform.screenToWorld(
                    screenPoint = canvasCenter(),
                    scale = canvasScale,
                    offset = Offset(canvasOffsetX, canvasOffsetY)
                )
                viewModel.insertSticker(kind, Offset(centerWorld.x - 48f, centerWorld.y - 48f), text)
            },
            isDark = state.isDarkTheme
        )
    }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = currentLanguage,
            isDark = state.isDarkTheme,
            onLanguageSelected = { newLang ->
                onLanguageChange(newLang)
                panelSession?.setUiLocaleTag(newLang.code)
                viewModel.setUiLocaleTag(newLang.code)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (quickTranslateState.isVisible) {
        QuickTranslatePopover(
            originalText = quickTranslateState.originalText,
            translatedText = quickTranslateState.translatedText,
            selectedLanguage = quickTranslateState.selectedLanguage,
            isTranslating = quickTranslateState.isTranslating,
            isDarkTheme = state.isDarkTheme,
            onLanguageSelected = { lang ->
                quickTranslateState = quickTranslateState.copy(selectedLanguage = lang, isTranslating = true)
                coroutineScope.launch {
                    val res = translatorEngine.translate(quickTranslateState.originalText, lang)
                    quickTranslateState = quickTranslateState.copy(
                        translatedText = res.getOrDefault(""),
                        isTranslating = false
                    )
                }
            },
            onApplySideBySide = { bilingualText ->
                val targetId = quickTranslateState.targetStrokeId
                if (targetId.isNotBlank()) {
                    viewModel.updateStrokeText(targetId, bilingualText)
                    val latest = viewModel.state.value
                    boardStage?.syncPage(
                        strokes = latest.strokes,
                        background = latest.canvasBackground,
                        showGrid = latest.showGrid,
                        dark = latest.isDarkCanvas,
                        scale = latest.scale,
                        offsetX = latest.offsetX,
                        offsetY = latest.offsetY,
                        selected = latest.selectedStrokeIds
                    )
                }
                quickTranslateState = quickTranslateState.copy(isVisible = false)
            },
            onApplyReplace = { replacementText ->
                val targetId = quickTranslateState.targetStrokeId
                if (targetId.isNotBlank()) {
                    viewModel.updateStrokeText(targetId, replacementText)
                    val latest = viewModel.state.value
                    boardStage?.syncPage(
                        strokes = latest.strokes,
                        background = latest.canvasBackground,
                        showGrid = latest.showGrid,
                        dark = latest.isDarkCanvas,
                        scale = latest.scale,
                        offsetX = latest.offsetX,
                        offsetY = latest.offsetY,
                        selected = latest.selectedStrokeIds
                    )
                }
                quickTranslateState = quickTranslateState.copy(isVisible = false)
            },
            onDismiss = {
                quickTranslateState = quickTranslateState.copy(isVisible = false)
            }
        )
    }

    val currentRulerMenu = rulerUnitMenuState
    if (currentRulerMenu != null) {
        val (toolId, screenPos) = currentRulerMenu
        val tool = mathTools.find { it.id == toolId }
        if (tool != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(toolId) { detectTapGestures { rulerUnitMenuState = null } }
            ) {
                val density = LocalDensity.current
                val menuW = 84.dp
                val menuWPx = with(density) { menuW.toPx() }
                val menuHPx = with(density) { 142.dp.toPx() }
                val posX = (screenPos.x - menuWPx / 2f).coerceIn(16f, (canvasSize.width - menuWPx - 16f).coerceAtLeast(16f))
                val posY = (screenPos.y - menuHPx - 8f).coerceIn(16f, (canvasSize.height - menuHPx - 16f).coerceAtLeast(16f))

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                        .width(menuW),
                    shape = RoundedCornerShape(8.dp),
                    color = if (state.isDarkCanvas) Color(0xFF1E293B) else Color(0xFFFAFAFA),
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, if (state.isDarkCanvas) Color(0xFF475569) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (unit in listOf("cm", "mm", "inch")) {
                            val isSelected = tool.rulerUnit.equals(unit, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        replaceMathTool(tool.copy(rulerUnit = unit))
                                        rulerUnitMenuState = null
                                    }
                                    .background(
                                        if (isSelected) (if (state.isDarkCanvas) Color(0x3338BDF8) else Color(0x220284C7))
                                        else Color.Transparent
                                    )
                                    .padding(vertical = 10.dp, horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = unit,
                                    fontSize = 17.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        if (state.isDarkCanvas) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                    } else {
                                        if (state.isDarkCanvas) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                                    }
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

/** Dock position kept off the compose state so opening a panel does not redraw the page. */
private class ChromeBounds {
    var dock: Rect? = null
    var sideDock: Rect? = null
    var frost: List<Rect> = emptyList()
}


private fun frostUnchanged(current: List<Rect>, next: List<Rect>): Boolean {
    if (current.size != next.size) return false
    for (index in current.indices) {
        val before = current[index]
        val after = next[index]
        if (kotlin.math.abs(before.left - after.left) > 1f) return false
        if (kotlin.math.abs(before.top - after.top) > 1f) return false
        if (kotlin.math.abs(before.right - after.right) > 1f) return false
        if (kotlin.math.abs(before.bottom - after.bottom) > 1f) return false
    }
    return true
}

@Composable
private fun LaserOverlay(
    viewModel: CanvasViewModel,
    canvasScale: Float,
    canvasOffsetX: Float,
    canvasOffsetY: Float,
    modifier: Modifier = Modifier
) {
    val trail by viewModel.laserTrail.collectAsStateWithLifecycle()
    val head by viewModel.laserHead.collectAsStateWithLifecycle()
    val isDown by viewModel.isLaserDown.collectAsStateWithLifecycle()

    var animTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isDown, trail.isNotEmpty()) {
        while (isDown || trail.isNotEmpty()) {
            animTick = withFrameMillis { it }
        }
    }

    if (trail.isEmpty() && head == null) return

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tick = animTick
        val now = android.os.SystemClock.uptimeMillis()
        val lifespanMs = 700f

        withTransform({
            translate(canvasOffsetX, canvasOffsetY)
            scale(canvasScale, canvasScale, pivot = Offset.Zero)
        }) {
            val scale = canvasScale.coerceAtLeast(0.0001f)

            // 1. Draw smooth open trail segments with fading taper
            if (trail.size >= 2) {
                for (i in 0 until trail.size - 1) {
                    val p1 = trail[i]
                    val p2 = trail[i + 1]
                    val age1 = (now - p1.timestampMs).coerceAtLeast(0L).toFloat()
                    val age2 = (now - p2.timestampMs).coerceAtLeast(0L).toFloat()
                    val life1 = (1f - (age1 / lifespanMs)).coerceIn(0f, 1f)
                    val life2 = (1f - (age2 / lifespanMs)).coerceIn(0f, 1f)
                    val avgLife = (life1 + life2) / 2f
                    if (avgLife <= 0.01f) continue

                    // Outer laser glow
                    drawLine(
                        color = Color(0xFFFF2A2A).copy(alpha = 0.35f * avgLife),
                        start = p1.point,
                        end = p2.point,
                        strokeWidth = (14f * avgLife) / scale,
                        cap = StrokeCap.Round
                    )
                    // Intense laser core beam
                    drawLine(
                        color = Color(0xFFFF2A2A).copy(alpha = 0.85f * avgLife),
                        start = p1.point,
                        end = p2.point,
                        strokeWidth = (6f * avgLife) / scale,
                        cap = StrokeCap.Round
                    )
                    // Bright white center line
                    drawLine(
                        color = Color(0xFFFFF0F0).copy(alpha = 0.95f * avgLife),
                        start = p1.point,
                        end = p2.point,
                        strokeWidth = (2.5f * avgLife) / scale,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 2. Draw glowing laser pointer head (dot) at current pointer position
            val headPoint = head ?: trail.lastOrNull()?.point
            if (headPoint != null) {
                val headLife = if (isDown) 1f else {
                    val lastPoint = trail.lastOrNull()
                    if (lastPoint != null) {
                        val age = (now - lastPoint.timestampMs).coerceAtLeast(0L).toFloat()
                        (1f - (age / lifespanMs)).coerceIn(0f, 1f)
                    } else 0f
                }
                if (headLife > 0.01f) {
                    val radius = (9f * headLife) / scale
                    // Outer wide glow
                    drawCircle(Color(0xFFFF2A2A).copy(alpha = 0.35f * headLife), radius * 2.2f, headPoint)
                    // Core glow
                    drawCircle(Color(0xFFFF2A2A).copy(alpha = 0.9f * headLife), radius, headPoint)
                    // Intense white center
                    drawCircle(Color.White.copy(alpha = headLife), radius * 0.45f, headPoint)
                }
            }
        }
    }
}

@Composable
private fun DocumentSideNavigation(
    modifier: Modifier = Modifier,
    currentPage: Int,
    pageCount: Int,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit
) {
    val canGoPrev = currentPage > 0
    val canGoNext = currentPage < pageCount - 1
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xF21C2130),
        border = BorderStroke(1.dp, Color(0x3360A5FA)),
        shadowElevation = 8.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onPrevPage,
                enabled = canGoPrev,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.pdf_prev),
                    tint = if (canGoPrev) Color.White else Color(0x4DFFFFFF),
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                "${currentPage + 1}/${pageCount}",
                color = Color(0xFF93C5FD),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(vertical = 2.dp, horizontal = 4.dp)
            )
            IconButton(
                onClick = onNextPage,
                enabled = canGoNext,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.pdf_next),
                    tint = if (canGoNext) Color.White else Color(0x4DFFFFFF),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

