package com.avitrisphare.whiteboard.presentation.canvas

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import com.avitrisphare.whiteboard.domain.model.isPlacedMedia

internal fun Stroke.isFreehandInk(): Boolean {
    if (isPlacedMedia()) return false
    return when (strokeType) {
        StrokeType.PEN,
        StrokeType.PENCIL,
        StrokeType.MARKER,
        StrokeType.HIGHLIGHTER,
        StrokeType.BRUSH,
        StrokeType.LINE,
        StrokeType.LINE_DASHED -> true
        else -> false
    }
}

internal fun nativeFittedStrokeWidth(stroke: Stroke, scale: Float): Float {
    val safe = scale.coerceAtLeast(0.001f)
    val multiplier = when (stroke.strokeType) {
        StrokeType.MARKER -> 1.7f
        StrokeType.HIGHLIGHTER -> 2.4f
        StrokeType.BRUSH -> 1.25f
        else -> if (stroke.isHighlighter) 3f else 1f
    }
    return (stroke.strokeWidth * multiplier / safe).coerceAtLeast(1.5f / safe)
}

/**
 * Draws handwriting with the platform canvas. Compose DrawScope is far too
 * expensive once a page holds thousands of ink segments.
 */
internal class NativeInkPainter {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val scratch = Path()

    fun drawFreehand(canvas: Canvas, stroke: Stroke, scale: Float) {
        val points = stroke.points
        if (points.isEmpty()) return
        paint.color = stroke.colorValue
        paint.strokeWidth = nativeFittedStrokeWidth(stroke, scale)
        paint.alpha = if (stroke.strokeType == StrokeType.HIGHLIGHTER || stroke.isHighlighter) 102 else 255
        if (points.size == 1) {
            val previous = paint.style
            paint.style = Paint.Style.FILL
            canvas.drawCircle(points[0].x, points[0].y, paint.strokeWidth / 2f, paint)
            paint.style = previous
            return
        }
        if (stroke.strokeType == StrokeType.LINE && points.size == 2) {
            canvas.drawLine(points[0].x, points[0].y, points[1].x, points[1].y, paint)
            return
        }
        canvas.drawPath(stroke.cachedPath.asAndroidPath(), paint)
    }

    fun drawFreehandSegment(
        canvas: Canvas,
        stroke: Stroke,
        fromIndex: Int,
        scale: Float
    ) {
        val points = stroke.points
        if (points.isEmpty() || fromIndex >= points.size) return
        paint.color = stroke.colorValue
        paint.strokeWidth = nativeFittedStrokeWidth(stroke, scale)
        paint.alpha = if (stroke.strokeType == StrokeType.HIGHLIGHTER || stroke.isHighlighter) 102 else 255
        if (points.size == 1) {
            val previous = paint.style
            paint.style = Paint.Style.FILL
            canvas.drawCircle(points[0].x, points[0].y, paint.strokeWidth / 2f, paint)
            paint.style = previous
            return
        }
        val start = fromIndex.coerceAtLeast(1)
        if (start >= points.size) return
        scratch.reset()
        val origin = points[start - 1]
        scratch.moveTo(origin.x, origin.y)
        for (index in start until points.size) {
            scratch.lineTo(points[index].x, points[index].y)
        }
        canvas.drawPath(scratch, paint)
    }

    fun drawFreehandStrokes(
        canvas: Canvas,
        strokes: List<Stroke>,
        scale: Float,
        offsetX: Float,
        offsetY: Float
    ) {
        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
        for (stroke in strokes) {
            if (stroke.isFreehandInk()) drawFreehand(canvas, stroke, scale)
        }
        canvas.restore()
    }
}
