package com.avitrisphare.whiteboard.presentation.canvas

import android.content.Context
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.avitrisphare.whiteboard.domain.model.CanvasBackground
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import com.avitrisphare.whiteboard.domain.model.isPlacedMedia
import kotlin.math.ceil
import kotlin.math.floor

fun DrawScope.drawPageGrid(
    background: CanvasBackground,
    showGrid: Boolean,
    dark: Boolean,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    customBackgroundColor: Int? = null
) {
    if (customBackgroundColor != null) {
        drawRect(Color(customBackgroundColor), size = size)
        if (background == CanvasBackground.FOOTBALL) {
            drawFootballPitch()
        }
    } else {
        when (background) {
            CanvasBackground.FOOTBALL -> drawFootballPitch()
            CanvasBackground.DARK -> drawRect(Color(0xFF171717), size = size)
            CanvasBackground.GRAPH -> drawRect(Color(0xFFF7FBFF), size = size)
            else -> drawRect(Color.White, size = size)
        }
    }
    val viewport = CanvasTransform.calculateViewportWorldBounds(
        viewportSize = size,
        scale = scale,
        offset = Offset(offsetX, offsetY)
    )
    val isDark = if (customBackgroundColor != null) {
        val r = (customBackgroundColor shr 16) and 0xFF
        val g = (customBackgroundColor shr 8) and 0xFF
        val b = customBackgroundColor and 0xFF
        (0.299 * r + 0.587 * g + 0.114 * b) < 128
    } else {
        dark || background == CanvasBackground.DARK
    }

    inPageSpace(offsetX, offsetY, scale) {
        val gridColor = if (isDark) Color(0x33FFFFFF) else Color(0xFFD5D8DE)
        val spacing = CanvasTransform.getAdaptiveGridSpacing(80f, scale)
        when (background) {
            CanvasBackground.LINED -> horizontalLines(viewport, spacing, gridColor, scale)
            CanvasBackground.DOTTED -> dots(viewport, spacing, if (isDark) Color(0x55FFFFFF) else Color(0xFF9E9E9E), scale)
            CanvasBackground.GRID -> {
                verticalLines(viewport, spacing, gridColor, scale)
                horizontalLines(viewport, spacing, gridColor, scale)
            }
            CanvasBackground.GRAPH -> {
                val minor = spacing / 5f
                val minorColor = if (isDark) Color(0x22FFFFFF) else Color(0xFFD3E3F4)
                val majorColor = if (isDark) Color(0x55FFFFFF) else Color(0xFF6B93C0)
                verticalLines(viewport, minor, minorColor, scale)
                horizontalLines(viewport, minor, minorColor, scale)
                verticalLines(viewport, spacing, majorColor, scale, thicknessScale = 1.8f)
                horizontalLines(viewport, spacing, majorColor, scale, thicknessScale = 1.8f)
            }
            else -> Unit
        }
        if (showGrid && background != CanvasBackground.GRID && background != CanvasBackground.GRAPH) {
            val overlay = if (isDark) Color(0x44FFFFFF) else Color(0xFFC5C8D0)
            verticalLines(viewport, spacing, overlay, scale)
            horizontalLines(viewport, spacing, overlay, scale)
        }
    }
}

fun DrawScope.drawVectorInk(
    context: Context,
    strokes: List<Stroke>,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    selectedIds: Set<String>,
    hasLassoSelection: Boolean = false,
    editingTextId: String? = null
) {
    val viewport = CanvasTransform.calculateViewportWorldBounds(
        viewportSize = size,
        scale = scale,
        offset = Offset(offsetX, offsetY)
    )
    inPageSpace(offsetX, offsetY, scale) {
        val selectedStrokes = ArrayList<Stroke>()
        for (stroke in strokes) {
            if (stroke.strokeType == StrokeType.IMAGE && stroke.bounds.overlaps(viewport)) {
                renderStroke(context, stroke, scale, false, editingTextId)
            }
        }
        for (stroke in strokes) {
            if (stroke.id in selectedIds) {
                selectedStrokes.add(stroke)
            } else if (!stroke.isPlacedMedia() && stroke.bounds.overlaps(viewport)) {
                renderStroke(context, stroke, scale, false, editingTextId)
            }
        }
        if (selectedStrokes.isNotEmpty() && !hasLassoSelection) drawSelectionBox(selectedStrokes, scale)
        for (stroke in selectedStrokes) {
            if (stroke.strokeType == StrokeType.IMAGE) continue
            renderStroke(context, stroke, scale, false, editingTextId)
        }
        for (stroke in strokes) {
            if (stroke.isPlacedMedia() && stroke.strokeType != StrokeType.IMAGE) {
                renderStroke(context, stroke, scale, stroke.id in selectedIds, editingTextId)
            }
        }
    }
}

fun DrawScope.drawInkSelectionOverlay(
    context: Context,
    strokes: List<Stroke>,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    selectedIds: Set<String>,
    hasLassoSelection: Boolean,
    editingTextId: String? = null
) {
    if (selectedIds.isEmpty()) return
    val selectedStrokes = ArrayList<Stroke>(selectedIds.size)
    for (stroke in strokes) {
        if (stroke.id in selectedIds) selectedStrokes.add(stroke)
    }
    if (selectedStrokes.isEmpty()) return
    inPageSpace(offsetX, offsetY, scale) {
        if (!hasLassoSelection) drawSelectionBox(selectedStrokes, scale)
        for (stroke in selectedStrokes) {
            if (stroke.strokeType == StrokeType.IMAGE) continue
            renderStroke(context, stroke, scale, false, editingTextId)
        }
    }
}

internal fun DrawScope.drawSelectionBox(strokes: List<Stroke>, scale: Float) {
    var left = Float.POSITIVE_INFINITY
    var top = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    var bottom = Float.NEGATIVE_INFINITY
    strokes.forEach { stroke ->
        val bounds = strokeSelectionBounds(stroke)
        left = minOf(left, bounds.left)
        top = minOf(top, bounds.top)
        right = maxOf(right, bounds.right)
        bottom = maxOf(bottom, bounds.bottom)
    }

    val pad = 6f
    val boxLeft = left - pad
    val boxTop = top - pad
    val boxRight = right + pad
    val boxBottom = bottom + pad
    val boxWidth = boxRight - boxLeft
    val boxHeight = boxBottom - boxTop


    // 2. Faint small dashed blue border line around selection (matching photo)
    val strokeW = (1.5f / scale.coerceAtLeast(0.3f)).coerceIn(1.2f, 2.5f)
    val dashLen = (8f / scale.coerceAtLeast(0.3f)).coerceIn(6f, 12f)
    val gapLen = (5f / scale.coerceAtLeast(0.3f)).coerceIn(4f, 8f)
    val handleR = (5f / scale.coerceAtLeast(0.3f)).coerceIn(4f, 8f)

    val isAllLocked = strokes.isNotEmpty() && strokes.all { it.stickerKind.contains(":locked") }
    val selColor = if (isAllLocked) Color(0xFFD97706) else Color(0xFF2563EB)

    drawRoundRect(
        color = selColor,
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(4f, 4f),
        style = DrawStroke(
            width = strokeW,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLen, gapLen), 0f)
        )
    )

    // 3. Small circular corner handles as shown in user photo
    if (!isAllLocked) {
        val cornerPoints = listOf(
            Offset(boxLeft, boxTop),
            Offset(boxRight, boxTop),
            Offset(boxRight, boxBottom),
            Offset(boxLeft, boxBottom)
        )
        for (cp in cornerPoints) {
            drawCircle(
                color = Color.White,
                radius = handleR,
                center = cp
            )
            drawCircle(
                color = selColor,
                radius = handleR,
                center = cp,
                style = DrawStroke(width = strokeW)
            )
        }
    }
}

fun DrawScope.inPageSpace(
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    block: DrawScope.() -> Unit
) {
    withTransform({
        translate(offsetX, offsetY)
        scale(scale, scale, pivot = Offset.Zero)
    }, block)
}

private fun DrawScope.horizontalLines(
    viewport: androidx.compose.ui.geometry.Rect,
    spacing: Float,
    color: Color,
    scale: Float,
    thicknessScale: Float = 1f
) {
    val startY = floor(viewport.top / spacing) * spacing
    val endY = ceil(viewport.bottom / spacing) * spacing
    val thickness = thicknessScale / scale.coerceAtLeast(0.5f)
    var y = startY
    while (y <= endY) {
        drawLine(color, Offset(viewport.left, y), Offset(viewport.right, y), thickness)
        y += spacing
    }
}

private fun DrawScope.verticalLines(
    viewport: androidx.compose.ui.geometry.Rect,
    spacing: Float,
    color: Color,
    scale: Float,
    thicknessScale: Float = 1f
) {
    val startX = floor(viewport.left / spacing) * spacing
    val endX = ceil(viewport.right / spacing) * spacing
    val thickness = thicknessScale / scale.coerceAtLeast(0.5f)
    var x = startX
    while (x <= endX) {
        drawLine(color, Offset(x, viewport.top), Offset(x, viewport.bottom), thickness)
        x += spacing
    }
}

private fun DrawScope.dots(
    viewport: androidx.compose.ui.geometry.Rect,
    spacing: Float,
    color: Color,
    scale: Float
) {
    val startX = floor(viewport.left / spacing) * spacing
    val endX = ceil(viewport.right / spacing) * spacing
    val startY = floor(viewport.top / spacing) * spacing
    val endY = ceil(viewport.bottom / spacing) * spacing
    val radius = 1.25f / scale.coerceAtLeast(0.5f)
    var y = startY
    while (y <= endY) {
        var x = startX
        while (x <= endX) {
            drawCircle(color, radius, Offset(x, y))
            x += spacing
        }
        y += spacing
    }
}
