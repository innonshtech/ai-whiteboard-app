package com.avitrisphare.whiteboard.presentation.canvas

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Structured dimension data calculated from shape geometry.
 */
sealed class ShapeDimensionData {
    data class Rectangle(val width: Float, val height: Float) : ShapeDimensionData()
    data class Square(val side: Float) : ShapeDimensionData()
    data class Circle(val diameter: Float, val radius: Float) : ShapeDimensionData()
    data class Ellipse(val majorAxis: Float, val minorAxis: Float, val isHorizontalMajor: Boolean) : ShapeDimensionData()
    data class Line(val length: Float, val angleDeg: Float) : ShapeDimensionData()
    data class Arrow(val length: Float, val angleDeg: Float) : ShapeDimensionData()
    data class AngleRay(val length1: Float, val length2: Float, val angleDeg: Float = 90f) : ShapeDimensionData()
    data class Triangle(
        val sideA: Float,
        val sideB: Float,
        val sideC: Float,
        val angleA: Float,
        val angleB: Float,
        val angleC: Float
    ) : ShapeDimensionData()
    data class Polygon(
        val sideLength: Float,
        val interiorAngleDeg: Float,
        val width: Float,
        val height: Float,
        val name: String
    ) : ShapeDimensionData()
    data class Solid3D(
        val primaryLabel: String,
        val secondaryLabel: String? = null,
        val depthLabel: String? = null
    ) : ShapeDimensionData()
    data class Freeform(val width: Float, val height: Float, val pathLength: Float) : ShapeDimensionData()
}

/**
 * Evaluates geometry and returns dimensions for any stroke type.
 */
fun calculateShapeDimensions(stroke: Stroke): ShapeDimensionData? {
    val points = stroke.points
    if (points.isEmpty()) return null

    return when (stroke.strokeType) {
        StrokeType.RECTANGLE,
        StrokeType.ROUNDED_RECTANGLE,
        StrokeType.ROUND_RECT,
        StrokeType.FRAME -> {
            val box = shapeBoundingBox(points)
            ShapeDimensionData.Rectangle(box.width, box.height)
        }

        StrokeType.SQUARE -> {
            val box = shapeBoundingBox(points)
            val side = minOf(box.width, box.height)
            ShapeDimensionData.Square(side)
        }

        StrokeType.CIRCLE -> {
            val box = shapeBoundingBox(points)
            val dia = minOf(box.width, box.height)
            ShapeDimensionData.Circle(dia, dia / 2f)
        }

        StrokeType.ELLIPSE,
        StrokeType.SEMICIRCLE -> {
            val box = shapeBoundingBox(points)
            val major = maxOf(box.width, box.height)
            val minor = minOf(box.width, box.height)
            ShapeDimensionData.Ellipse(major, minor, box.width >= box.height)
        }

        StrokeType.LINE,
        StrokeType.LINE_DASHED -> {
            if (points.size < 2) return null
            val p1 = points.first()
            val p2 = points.last()
            val dx = p2.x - p1.x
            val dy = p2.y - p1.y
            val len = hypot(dx, dy)
            val angle = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI % 360.0 + 360.0) % 360.0).toFloat()
            ShapeDimensionData.Line(len, angle)
        }

        StrokeType.ARROW,
        StrokeType.DOUBLE_ARROW,
        StrokeType.DASHED_ARROW -> {
            if (points.size < 2) return null
            val p1 = points.first()
            val p2 = points.last()
            val dx = p2.x - p1.x
            val dy = p2.y - p1.y
            val len = hypot(dx, dy)
            val angle = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI % 360.0 + 360.0) % 360.0).toFloat()
            ShapeDimensionData.Arrow(len, angle)
        }

        StrokeType.ANGLE_RAY -> {
            if (points.size < 2) return null
            val p1 = points.first()
            val p2 = points.last()
            val l1 = abs(p1.y - p2.y)
            val l2 = abs(p2.x - p1.x)
            ShapeDimensionData.AngleRay(l1, l2, 90f)
        }

        StrokeType.TRIANGLE,
        StrokeType.RIGHT_TRIANGLE,
        StrokeType.SCALENE_TRIANGLE -> {
            val v = getTriangleVertices(stroke)
            if (v.size < 3) return null
            val a = hypot(v[2].x - v[1].x, v[2].y - v[1].y) // side BC
            val b = hypot(v[0].x - v[2].x, v[0].y - v[2].y) // side CA
            val c = hypot(v[1].x - v[0].x, v[1].y - v[0].y) // side AB

            fun angleBetween(u: Offset, w: Offset): Float {
                val dot = u.x * w.x + u.y * w.y
                val mag = hypot(u.x, u.y) * hypot(w.x, w.y)
                if (mag <= 0.0001f) return 60f
                val cosVal = (dot / mag).coerceIn(-1f, 1f)
                return (acos(cosVal.toDouble()) * 180.0 / PI).toFloat()
            }

            val angleA = angleBetween(v[1] - v[0], v[2] - v[0])
            val angleB = angleBetween(v[0] - v[1], v[2] - v[1])
            val angleC = (180f - angleA - angleB).coerceAtLeast(0f)
            ShapeDimensionData.Triangle(a, b, c, angleA, angleB, angleC)
        }

        StrokeType.DIAMOND,
        StrokeType.RHOMBUS -> {
            val box = shapeBoundingBox(points)
            val side = hypot(box.width / 2f, box.height / 2f)
            val topAngle = if (box.height > 0.001f) {
                (2.0 * atan2((box.width / 2f).toDouble(), (box.height / 2f).toDouble()) * 180.0 / PI).toFloat()
            } else 90f
            ShapeDimensionData.Polygon(side, topAngle, box.width, box.height, "Diamond")
        }

        StrokeType.PARALLELOGRAM -> {
            val box = shapeBoundingBox(points)
            val slant = box.width * 0.25f
            val side = hypot(slant, box.height)
            val angle = if (slant > 0.001f) {
                (atan2(box.height.toDouble(), slant.toDouble()) * 180.0 / PI).toFloat()
            } else 90f
            ShapeDimensionData.Polygon(side, angle, box.width, box.height, "Parallelogram")
        }

        StrokeType.TRAPEZOID -> {
            val box = shapeBoundingBox(points)
            val inset = box.width * 0.22f
            val side = hypot(inset, box.height)
            val angle = if (inset > 0.001f) {
                (atan2(box.height.toDouble(), inset.toDouble()) * 180.0 / PI).toFloat()
            } else 90f
            ShapeDimensionData.Polygon(side, angle, box.width, box.height, "Trapezoid")
        }

        StrokeType.PENTAGON -> {
            val box = shapeBoundingBox(points)
            val rx = box.width / 2f
            val side = (2.0 * rx * sin(PI / 5.0)).toFloat()
            ShapeDimensionData.Polygon(side, 108f, box.width, box.height, "Pentagon")
        }

        StrokeType.HEXAGON -> {
            val box = shapeBoundingBox(points)
            val side = box.width / 2f
            ShapeDimensionData.Polygon(side, 120f, box.width, box.height, "Hexagon")
        }

        StrokeType.OCTAGON -> {
            val box = shapeBoundingBox(points)
            val rx = box.width / 2f
            val side = (2.0 * rx * sin(PI / 8.0)).toFloat()
            ShapeDimensionData.Polygon(side, 135f, box.width, box.height, "Octagon")
        }

        StrokeType.STAR -> {
            val box = shapeBoundingBox(points)
            val outerR = minOf(box.width, box.height) / 2f
            ShapeDimensionData.Polygon(outerR, 36f, box.width, box.height, "Star")
        }

        StrokeType.CUBE -> {
            val box = shapeBoundingBox(points)
            val side = minOf(box.width, box.height)
            ShapeDimensionData.Solid3D("Side: ${side.roundToInt()}px")
        }

        StrokeType.CUBOID -> {
            val box = shapeBoundingBox(points)
            val w = box.width * 0.75f
            val h = box.height * 0.78f
            val d = hypot(box.width * 0.25f, box.height * 0.22f)
            ShapeDimensionData.Solid3D("W: ${w.roundToInt()}px", "H: ${h.roundToInt()}px", "D: ${d.roundToInt()}px")
        }

        StrokeType.CYLINDER -> {
            val box = shapeBoundingBox(points)
            ShapeDimensionData.Solid3D("Dia: ${box.width.roundToInt()}px", "H: ${box.height.roundToInt()}px", "R: ${(box.width / 2f).roundToInt()}px")
        }

        StrokeType.CONE -> {
            val box = shapeBoundingBox(points)
            ShapeDimensionData.Solid3D("Dia: ${box.width.roundToInt()}px", "H: ${box.height.roundToInt()}px", "R: ${(box.width / 2f).roundToInt()}px")
        }

        StrokeType.PYRAMID -> {
            val box = shapeBoundingBox(points)
            ShapeDimensionData.Solid3D("Base: ${box.width.roundToInt()}px", "H: ${box.height.roundToInt()}px")
        }

        StrokeType.PRISM -> {
            val box = shapeBoundingBox(points)
            ShapeDimensionData.Solid3D("Base: ${box.width.roundToInt()}px", "H: ${box.height.roundToInt()}px")
        }

        StrokeType.SPHERE -> {
            val box = shapeBoundingBox(points)
            val dia = minOf(box.width, box.height)
            ShapeDimensionData.Solid3D("Dia: ${dia.roundToInt()}px", "R: ${(dia / 2f).roundToInt()}px")
        }

        StrokeType.PEN,
        StrokeType.PENCIL,
        StrokeType.MARKER,
        StrokeType.HIGHLIGHTER,
        StrokeType.BRUSH -> {
            val box = boundsOfPoints(points)
            var pathLen = 0f
            for (i in 0 until points.size - 1) {
                pathLen += hypot(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y)
            }
            ShapeDimensionData.Freeform(box.width, box.height, pathLen)
        }

        else -> {
            val box = shapeBoundingBox(points)
            if (box.width > 0f || box.height > 0f) {
                ShapeDimensionData.Rectangle(box.width, box.height)
            } else null
        }
    }
}

/**
 * Returns 3 vertices of a triangle stroke regardless of whether it was stored with 2 or 3 points.
 */
fun getTriangleVertices(stroke: Stroke): List<Offset> {
    val points = stroke.points
    if (points.size >= 3) return points.take(3)
    if (points.size == 2) {
        val box = shapeBoundingBox(points)
        return when (stroke.strokeType) {
            StrokeType.RIGHT_TRIANGLE -> listOf(
                Offset(box.left, box.bottom),
                Offset(box.left, box.top),
                Offset(box.right, box.bottom)
            )
            StrokeType.SCALENE_TRIANGLE -> listOf(
                Offset(box.left, box.bottom),
                Offset(box.left + box.width * 0.35f, box.top),
                Offset(box.right, box.bottom)
            )
            else -> listOf(
                Offset(box.center.x, box.top),
                Offset(box.right, box.bottom),
                Offset(box.left, box.bottom)
            )
        }
    }
    return emptyList()
}

/**
 * Main entry point for rendering dimensions on any shape.
 */
fun DrawScope.renderDimensions(stroke: Stroke, safeScale: Float) {
    if (!stroke.showDimensions || stroke.points.isEmpty()) return

    val scale = if (safeScale <= 0f) 1f else safeScale
    val box = shapeBoundingBox(stroke.points)

    when (stroke.strokeType) {
        StrokeType.RECTANGLE,
        StrokeType.ROUNDED_RECTANGLE,
        StrokeType.ROUND_RECT,
        StrokeType.FRAME -> renderRectangleDimensions(box, scale)

        StrokeType.SQUARE -> renderSquareDimensions(box, scale)

        StrokeType.CIRCLE -> renderCircleDimensions(box, scale)

        StrokeType.ELLIPSE,
        StrokeType.SEMICIRCLE -> renderEllipseDimensions(box, scale)

        StrokeType.LINE,
        StrokeType.LINE_DASHED -> renderLineDimensions(stroke.points, scale)

        StrokeType.ARROW,
        StrokeType.DOUBLE_ARROW,
        StrokeType.DASHED_ARROW -> renderArrowDimensions(stroke.points, scale)

        StrokeType.ANGLE_RAY -> renderAngleRayDimensions(stroke.points, scale)

        StrokeType.TRIANGLE,
        StrokeType.RIGHT_TRIANGLE,
        StrokeType.SCALENE_TRIANGLE -> renderTriangleDimensions(stroke, scale)

        StrokeType.DIAMOND,
        StrokeType.RHOMBUS,
        StrokeType.PARALLELOGRAM,
        StrokeType.TRAPEZOID,
        StrokeType.PENTAGON,
        StrokeType.HEXAGON,
        StrokeType.OCTAGON,
        StrokeType.STAR -> renderPolygonDimensions(stroke, scale)

        StrokeType.CUBE,
        StrokeType.CUBOID,
        StrokeType.PYRAMID,
        StrokeType.PRISM,
        StrokeType.CYLINDER,
        StrokeType.CONE,
        StrokeType.SPHERE -> render3DSolidDimensions(stroke, scale)

        StrokeType.PEN,
        StrokeType.PENCIL,
        StrokeType.MARKER,
        StrokeType.HIGHLIGHTER,
        StrokeType.BRUSH -> renderFreeformDimensions(stroke, scale)

        else -> {
            if (box.width > 4f && box.height > 4f) {
                renderRectangleDimensions(box, scale)
            }
        }
    }
}

/** Renders dimensions for Rectangle */
private fun DrawScope.renderRectangleDimensions(box: Rect, safeScale: Float) {
    if (box.width < 4f || box.height < 4f) return
    val offsetDist = 14f / safeScale
    val w = box.width.roundToInt()
    val h = box.height.roundToInt()

    // Top width leader line & badge
    val topStart = Offset(box.left, box.top - offsetDist)
    val topEnd = Offset(box.right, box.top - offsetDist)
    drawDimensionLeaderLine(topStart, topEnd, safeScale)
    drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "W: ${w}px", safeScale)

    // Right height leader line & badge
    val rightStart = Offset(box.right + offsetDist, box.top)
    val rightEnd = Offset(box.right + offsetDist, box.bottom)
    drawDimensionLeaderLine(rightStart, rightEnd, safeScale)
    drawDimensionBadge(Offset(box.right + offsetDist, box.center.y), "H: ${h}px", safeScale)
}

/** Renders dimensions for Square */
private fun DrawScope.renderSquareDimensions(box: Rect, safeScale: Float) {
    val side = minOf(box.width, box.height)
    if (side < 4f) return
    val s = side.roundToInt()
    val offsetDist = 14f / safeScale

    // Top side length leader line & badge
    val topStart = Offset(box.left, box.top - offsetDist)
    val topEnd = Offset(box.left + side, box.top - offsetDist)
    drawDimensionLeaderLine(topStart, topEnd, safeScale)
    drawDimensionBadge(Offset(box.left + side / 2f, box.top - offsetDist), "Side: ${s}px", safeScale)
}

/** Renders dimensions for Circle (Diameter and Radius) */
private fun DrawScope.renderCircleDimensions(box: Rect, safeScale: Float) {
    val diameter = minOf(box.width, box.height)
    if (diameter < 4f) return
    val radius = diameter / 2f
    val center = box.center
    val offsetDist = 14f / safeScale

    val dInt = diameter.roundToInt()
    val rInt = radius.roundToInt()

    // Top diameter badge
    val topBadgePos = Offset(center.x, center.y - radius - offsetDist)
    drawDimensionBadge(topBadgePos, "Dia: ${dInt}px", safeScale)

    // Radius line at 45 degrees
    val angleRad = Math.toRadians(45.0)
    val rimPoint = Offset(
        (center.x + radius * cos(angleRad)).toFloat(),
        (center.y - radius * sin(angleRad)).toFloat()
    )
    drawDimensionLeaderLine(center, rimPoint, safeScale, drawTicks = false)
    drawCircle(Color(0xFF3B82F6), radius = 2.5f / safeScale, center = center)

    // Radius badge along the 45 degree line
    val radiusBadgePos = Offset(
        (center.x + radius * 0.55f * cos(angleRad)).toFloat(),
        (center.y - radius * 0.55f * sin(angleRad)).toFloat()
    )
    drawDimensionBadge(radiusBadgePos, "R: ${rInt}px", safeScale, accentColor = Color(0xFF38BDF8))
}

/** Renders dimensions for Ellipse (Major and Minor Axis) */
private fun DrawScope.renderEllipseDimensions(box: Rect, safeScale: Float) {
    if (box.width < 4f || box.height < 4f) return
    val offsetDist = 14f / safeScale
    val w = box.width.roundToInt()
    val h = box.height.roundToInt()

    val isHorizontalMajor = box.width >= box.height
    val majorText = if (isHorizontalMajor) "Major: ${w}px" else "Major: ${h}px"
    val minorText = if (isHorizontalMajor) "Minor: ${h}px" else "Minor: ${w}px"

    // Top label
    val topPos = Offset(box.center.x, box.top - offsetDist)
    drawDimensionBadge(topPos, if (isHorizontalMajor) majorText else minorText, safeScale)

    // Right label
    val rightPos = Offset(box.right + offsetDist, box.center.y)
    drawDimensionBadge(rightPos, if (isHorizontalMajor) minorText else majorText, safeScale, accentColor = Color(0xFF38BDF8))

    // Center axis crosshair indicators
    val center = box.center
    val rx = box.width / 2f
    val ry = box.height / 2f
    drawDimensionLeaderLine(Offset(center.x - rx, center.y), Offset(center.x + rx, center.y), safeScale, drawTicks = false)
    drawDimensionLeaderLine(Offset(center.x, center.y - ry), Offset(center.x, center.y + ry), safeScale, drawTicks = false)
}

/** Renders dimensions for Line (Length) */
private fun DrawScope.renderLineDimensions(points: List<Offset>, safeScale: Float) {
    if (points.size < 2) return
    val p1 = points.first()
    val p2 = points.last()
    val dx = p2.x - p1.x
    val dy = p2.y - p1.y
    val len = hypot(dx, dy)
    if (len < 2f) return

    val nx = -dy / len
    val ny = dx / len
    val offsetDist = 16f / safeScale
    val mid = Offset((p1.x + p2.x) / 2f + nx * offsetDist, (p1.y + p2.y) / 2f + ny * offsetDist)

    drawDimensionBadge(mid, "L: ${len.roundToInt()}px", safeScale)
}

/** Renders dimensions for Arrow (Length and Angle) */
private fun DrawScope.renderArrowDimensions(points: List<Offset>, safeScale: Float) {
    if (points.size < 2) return
    val p1 = points.first()
    val p2 = points.last()
    val dx = p2.x - p1.x
    val dy = p2.y - p1.y
    val len = hypot(dx, dy)
    if (len < 2f) return

    val angleDeg = atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI
    val normAngle = ((angleDeg % 360.0 + 360.0) % 360.0).roundToInt()

    val nx = -dy / len
    val ny = dx / len
    val offsetDist = 18f / safeScale
    val mid = Offset((p1.x + p2.x) / 2f + nx * offsetDist, (p1.y + p2.y) / 2f + ny * offsetDist)

    drawDimensionBadge(mid, "L: ${len.roundToInt()}px (${normAngle}°)", safeScale)
}

/** Renders dimensions for Angle Ray (Rays and 90° Angle) */
private fun DrawScope.renderAngleRayDimensions(points: List<Offset>, safeScale: Float) {
    if (points.size < 2) return
    val p1 = points.first()
    val p2 = points.last()
    val corner = Offset(p1.x, p2.y)

    val l1 = abs(p1.y - p2.y)
    val l2 = abs(p2.x - p1.x)
    val offsetDist = 14f / safeScale

    if (l1 > 4f) {
        val mid1 = Offset(corner.x - offsetDist, (p1.y + corner.y) / 2f)
        drawDimensionBadge(mid1, "L1: ${l1.roundToInt()}px", safeScale)
    }
    if (l2 > 4f) {
        val mid2 = Offset((corner.x + p2.x) / 2f, corner.y + offsetDist)
        drawDimensionBadge(mid2, "L2: ${l2.roundToInt()}px", safeScale)
    }
    val signX = if (p2.x >= p1.x) 1f else -1f
    val signY = if (p1.y <= p2.y) -1f else 1f
    val angleBadgePos = Offset(corner.x + signX * 22f / safeScale, corner.y + signY * 22f / safeScale)
    drawDimensionBadge(angleBadgePos, "90°", safeScale, accentColor = Color(0xFFF59E0B))
}

/** Renders dimensions for Triangle (Side Lengths and Angles) */
private fun DrawScope.renderTriangleDimensions(stroke: Stroke, safeScale: Float) {
    val v = getTriangleVertices(stroke)
    if (v.size < 3) return
    val a = v[0]
    val b = v[1]
    val c = v[2]

    val sideAB = hypot(b.x - a.x, b.y - a.y)
    val sideBC = hypot(c.x - b.x, c.y - b.y)
    val sideCA = hypot(a.x - c.x, a.y - c.y)
    if (sideAB < 2f && sideBC < 2f && sideCA < 2f) return

    val centroid = Offset((a.x + b.x + c.x) / 3f, (a.y + b.y + c.y) / 3f)

    // Side badges pushed outward from centroid
    fun drawSideBadge(p1: Offset, p2: Offset, len: Float) {
        val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
        val dir = mid - centroid
        val dLen = hypot(dir.x, dir.y)
        val normal = if (dLen > 0.001f) dir / dLen else Offset(0f, -1f)
        val pos = mid + normal * (16f / safeScale)
        drawDimensionBadge(pos, "${len.roundToInt()}px", safeScale)
    }

    drawSideBadge(a, b, sideAB)
    drawSideBadge(b, c, sideBC)
    drawSideBadge(c, a, sideCA)

    // Angle badges pushed inward from vertices toward centroid
    fun drawAngleBadge(vertex: Offset, v1: Offset, v2: Offset) {
        val u = v1 - vertex
        val w = v2 - vertex
        val dot = u.x * w.x + u.y * w.y
        val mag = hypot(u.x, u.y) * hypot(w.x, w.y)
        if (mag <= 0.0001f) return
        val cosVal = (dot / mag).coerceIn(-1f, 1f)
        val angleDeg = (acos(cosVal.toDouble()) * 180.0 / PI).roundToInt()

        val toCentroid = centroid - vertex
        val cLen = hypot(toCentroid.x, toCentroid.y)
        val dir = if (cLen > 0.001f) toCentroid / cLen else Offset(0f, 0f)
        val pos = vertex + dir * (20f / safeScale)
        drawDimensionBadge(pos, "${angleDeg}°", safeScale, accentColor = Color(0xFFF59E0B))
    }

    drawAngleBadge(a, b, c)
    drawAngleBadge(b, a, c)
    drawAngleBadge(c, a, b)
}

/** Renders dimensions for Polygons (Side Lengths and Angles) */
private fun DrawScope.renderPolygonDimensions(stroke: Stroke, safeScale: Float) {
    val box = shapeBoundingBox(stroke.points)
    if (box.width < 4f || box.height < 4f) return
    val offsetDist = 14f / safeScale

    when (stroke.strokeType) {
        StrokeType.DIAMOND,
        StrokeType.RHOMBUS -> {
            val side = hypot(box.width / 2f, box.height / 2f)
            val topAngle = if (box.height > 0.001f) {
                (2.0 * atan2((box.width / 2f).toDouble(), (box.height / 2f).toDouble()) * 180.0 / PI).roundToInt()
            } else 90
            val sideAngle = (180 - topAngle).coerceAtLeast(0)

            // Top-right side length badge
            val topVertex = Offset(box.center.x, box.top)
            val rightVertex = Offset(box.right, box.center.y)
            val midTopRight = Offset((topVertex.x + rightVertex.x) / 2f + 10f / safeScale, (topVertex.y + rightVertex.y) / 2f - 10f / safeScale)
            drawDimensionBadge(midTopRight, "Side: ${side.roundToInt()}px", safeScale)

            // Top vertex angle badge
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "${topAngle}°", safeScale, accentColor = Color(0xFFF59E0B))

            // Right vertex angle badge
            drawDimensionBadge(Offset(box.right + offsetDist + 8f / safeScale, box.center.y), "${sideAngle}°", safeScale, accentColor = Color(0xFFF59E0B))

            // Bottom diagonals badge
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "d1: ${box.width.roundToInt()}px  d2: ${box.height.roundToInt()}px", safeScale, accentColor = Color(0xFF38BDF8))
        }

        StrokeType.PARALLELOGRAM -> {
            val slant = box.width * 0.25f
            val base = box.width - slant
            val side = hypot(slant, box.height)
            val angle = if (slant > 0.001f) {
                (atan2(box.height.toDouble(), slant.toDouble()) * 180.0 / PI).roundToInt()
            } else 90

            // Top base
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Base: ${base.roundToInt()}px", safeScale)
            // Left slant side
            drawDimensionBadge(Offset(box.left - offsetDist, box.center.y), "Side: ${side.roundToInt()}px", safeScale)
            // Bottom angle & height
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "H: ${box.height.roundToInt()}px (${angle}°)", safeScale, accentColor = Color(0xFFF59E0B))
        }

        StrokeType.TRAPEZOID -> {
            val inset = box.width * 0.22f
            val topBase = box.width - 2f * inset
            val side = hypot(inset, box.height)
            val angle = if (inset > 0.001f) {
                (atan2(box.height.toDouble(), inset.toDouble()) * 180.0 / PI).roundToInt()
            } else 90

            // Top base
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Top: ${topBase.roundToInt()}px", safeScale)
            // Bottom base
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Base: ${box.width.roundToInt()}px", safeScale)
            // Side
            drawDimensionBadge(Offset(box.left - offsetDist, box.center.y), "Side: ${side.roundToInt()}px (${angle}°)", safeScale, accentColor = Color(0xFFF59E0B))
        }

        StrokeType.PENTAGON -> {
            val rx = box.width / 2f
            val side = (2.0 * rx * sin(PI / 5.0)).roundToInt()
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Side: ${side}px", safeScale)
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Angle: 108° (${box.width.roundToInt()}×${box.height.roundToInt()}px)", safeScale, accentColor = Color(0xFFF59E0B))
        }

        StrokeType.HEXAGON -> {
            val side = (box.width / 2f).roundToInt()
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Side: ${side}px", safeScale)
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Angle: 120° (${box.width.roundToInt()}×${box.height.roundToInt()}px)", safeScale, accentColor = Color(0xFFF59E0B))
        }

        StrokeType.OCTAGON -> {
            val rx = box.width / 2f
            val side = (2.0 * rx * sin(PI / 8.0)).roundToInt()
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Side: ${side}px", safeScale)
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Angle: 135° (${box.width.roundToInt()}×${box.height.roundToInt()}px)", safeScale, accentColor = Color(0xFFF59E0B))
        }

        StrokeType.STAR -> {
            val outerR = (minOf(box.width, box.height) / 2f).roundToInt()
            val innerR = (outerR * 0.42f).roundToInt()
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "R: ${outerR}px  r: ${innerR}px", safeScale)
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Size: ${box.width.roundToInt()}×${box.height.roundToInt()}px", safeScale, accentColor = Color(0xFF38BDF8))
        }

        else -> renderRectangleDimensions(box, safeScale)
    }
}

/** Renders dimensions for 3D Solids */
private fun DrawScope.render3DSolidDimensions(stroke: Stroke, safeScale: Float) {
    val box = shapeBoundingBox(stroke.points)
    if (box.width < 4f || box.height < 4f) return
    val offsetDist = 14f / safeScale

    when (stroke.strokeType) {
        StrokeType.CUBE -> {
            val side = minOf(box.width, box.height).roundToInt()
            val topStart = Offset(box.left, box.top - offsetDist)
            val topEnd = Offset(box.left + minOf(box.width, box.height), box.top - offsetDist)
            drawDimensionLeaderLine(topStart, topEnd, safeScale)
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Side: ${side}px", safeScale)
        }

        StrokeType.CUBOID -> {
            val w = (box.width * 0.72f).roundToInt()
            val h = (box.height * 0.78f).roundToInt()
            val d = hypot(box.width * 0.28f, box.height * 0.22f).roundToInt()
            val topStart = Offset(box.left, box.top - offsetDist)
            val topEnd = Offset(box.right, box.top - offsetDist)
            drawDimensionLeaderLine(topStart, topEnd, safeScale)
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "W: ${w}px  D: ${d}px", safeScale)

            val rightStart = Offset(box.right + offsetDist, box.top)
            val rightEnd = Offset(box.right + offsetDist, box.bottom)
            drawDimensionLeaderLine(rightStart, rightEnd, safeScale)
            drawDimensionBadge(Offset(box.right + offsetDist, box.center.y), "H: ${h}px", safeScale)
        }

        StrokeType.CYLINDER -> {
            val dia = box.width.roundToInt()
            val r = (box.width / 2f).roundToInt()
            val h = box.height.roundToInt()
            val topStart = Offset(box.left, box.top - offsetDist)
            val topEnd = Offset(box.right, box.top - offsetDist)
            drawDimensionLeaderLine(topStart, topEnd, safeScale)
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Dia: ${dia}px (R: ${r}px)", safeScale)

            val rightStart = Offset(box.right + offsetDist, box.top)
            val rightEnd = Offset(box.right + offsetDist, box.bottom)
            drawDimensionLeaderLine(rightStart, rightEnd, safeScale)
            drawDimensionBadge(Offset(box.right + offsetDist, box.center.y), "H: ${h}px", safeScale)
        }

        StrokeType.CONE -> {
            val dia = box.width.roundToInt()
            val r = (box.width / 2f).roundToInt()
            val h = box.height.roundToInt()
            val bottomStart = Offset(box.left, box.bottom + offsetDist)
            val bottomEnd = Offset(box.right, box.bottom + offsetDist)
            drawDimensionLeaderLine(bottomStart, bottomEnd, safeScale)
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Dia: ${dia}px (R: ${r}px)", safeScale)

            val rightStart = Offset(box.right + offsetDist, box.top)
            val rightEnd = Offset(box.right + offsetDist, box.bottom)
            drawDimensionLeaderLine(rightStart, rightEnd, safeScale)
            drawDimensionBadge(Offset(box.right + offsetDist, box.center.y), "H: ${h}px", safeScale)
        }

        StrokeType.PYRAMID -> {
            val base = box.width.roundToInt()
            val h = box.height.roundToInt()
            val bottomStart = Offset(box.left, box.bottom + offsetDist)
            val bottomEnd = Offset(box.right, box.bottom + offsetDist)
            drawDimensionLeaderLine(bottomStart, bottomEnd, safeScale)
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Base: ${base}px", safeScale)

            val rightStart = Offset(box.right + offsetDist, box.top)
            val rightEnd = Offset(box.right + offsetDist, box.bottom)
            drawDimensionLeaderLine(rightStart, rightEnd, safeScale)
            drawDimensionBadge(Offset(box.right + offsetDist, box.center.y), "H: ${h}px", safeScale)
        }

        StrokeType.PRISM -> {
            val base = box.width.roundToInt()
            val h = box.height.roundToInt()
            val bottomStart = Offset(box.left, box.bottom + offsetDist)
            val bottomEnd = Offset(box.right, box.bottom + offsetDist)
            drawDimensionLeaderLine(bottomStart, bottomEnd, safeScale)
            drawDimensionBadge(Offset(box.center.x, box.bottom + offsetDist), "Base: ${base}px", safeScale)

            val rightStart = Offset(box.right + offsetDist, box.top)
            val rightEnd = Offset(box.right + offsetDist, box.bottom)
            drawDimensionLeaderLine(rightStart, rightEnd, safeScale)
            drawDimensionBadge(Offset(box.right + offsetDist, box.center.y), "H: ${h}px", safeScale)
        }

        StrokeType.SPHERE -> {
            val dia = minOf(box.width, box.height).roundToInt()
            val r = (dia / 2f).roundToInt()
            val topStart = Offset(box.left, box.top - offsetDist)
            val topEnd = Offset(box.right, box.top - offsetDist)
            drawDimensionLeaderLine(topStart, topEnd, safeScale)
            drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "Dia: ${dia}px  R: ${r}px", safeScale)
        }

        else -> renderRectangleDimensions(box, safeScale)
    }
}

/** Returns the true bounding box over all points */
fun boundsOfPoints(points: List<Offset>): Rect {
    if (points.isEmpty()) return Rect.Zero
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    for (p in points) {
        if (p.x < minX) minX = p.x
        if (p.x > maxX) maxX = p.x
        if (p.y < minY) minY = p.y
        if (p.y > maxY) maxY = p.y
    }
    return Rect(minX, minY, maxX, maxY)
}

/** Renders dimensions for Freeform shapes (Overall Width and Height) */
private fun DrawScope.renderFreeformDimensions(stroke: Stroke, safeScale: Float) {
    val box = boundsOfPoints(stroke.points)
    if (box.width < 4f && box.height < 4f) return
    val offsetDist = 14f / safeScale
    val w = box.width.roundToInt()
    val h = box.height.roundToInt()

    drawDimensionLeaderLine(Offset(box.left, box.top - offsetDist), Offset(box.right, box.top - offsetDist), safeScale)
    drawDimensionBadge(Offset(box.center.x, box.top - offsetDist), "W: ${w}px", safeScale)

    drawDimensionLeaderLine(Offset(box.right + offsetDist, box.top), Offset(box.right + offsetDist, box.bottom), safeScale)
    drawDimensionBadge(Offset(box.right + offsetDist, box.center.y), "H: ${h}px", safeScale)
}

/** Draws a dashed leader line with optional end ticks */
private fun DrawScope.drawDimensionLeaderLine(
    start: Offset,
    end: Offset,
    safeScale: Float,
    color: Color = Color(0x993B82F6),
    drawTicks: Boolean = true
) {
    val strokeWidth = 1f / safeScale
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4f / safeScale, 4f / safeScale))
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        pathEffect = dashEffect
    )
    if (drawTicks) {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = hypot(dx, dy)
        if (len > 1f) {
            val nx = -dy / len
            val ny = dx / len
            val tickLen = 4f / safeScale
            // start tick
            drawLine(
                color = color,
                start = Offset(start.x - nx * tickLen, start.y - ny * tickLen),
                end = Offset(start.x + nx * tickLen, start.y + ny * tickLen),
                strokeWidth = strokeWidth
            )
            // end tick
            drawLine(
                color = color,
                start = Offset(end.x - nx * tickLen, end.y - ny * tickLen),
                end = Offset(end.x + nx * tickLen, end.y + ny * tickLen),
                strokeWidth = strokeWidth
            )
        }
    }
}

/**
 * Draws a high-contrast pill badge with background and border so dimension text never disappears.
 */
private fun DrawScope.drawDimensionBadge(
    center: Offset,
    text: String,
    safeScale: Float,
    accentColor: Color = Color(0xFF3B82F6),
    textColor: Color = Color.White
) {
    val native = drawContext.canvas.nativeCanvas
    val textSize = (11f / safeScale).coerceIn(10f, 20f)
    val paint = Paint().apply {
        this.textSize = textSize
        this.isAntiAlias = true
        this.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        this.color = textColor.toArgb()
    }
    val textWidth = paint.measureText(text)
    val fontMetrics = paint.fontMetrics
    val textHeight = fontMetrics.descent - fontMetrics.ascent
    val padH = 6f / safeScale
    val padV = 3f / safeScale

    val badgeLeft = center.x - textWidth / 2f - padH
    val badgeTop = center.y - textHeight / 2f - padV
    val badgeRight = center.x + textWidth / 2f + padH
    val badgeBottom = center.y + textHeight / 2f + padV
    val radius = 4f / safeScale

    // Draw background pill (semi-transparent dark navy)
    val bgPaint = Paint().apply {
        isAntiAlias = true
        color = 0xEE0F172A.toInt()
        style = Paint.Style.FILL
    }
    // Draw 1dp accent border
    val borderPaint = Paint().apply {
        isAntiAlias = true
        color = accentColor.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 1f / safeScale
    }

    val rectF = RectF(badgeLeft, badgeTop, badgeRight, badgeBottom)
    native.drawRoundRect(rectF, radius, radius, bgPaint)
    native.drawRoundRect(rectF, radius, radius, borderPaint)

    // Draw text vertically centered
    val baseline = center.y - (fontMetrics.ascent + fontMetrics.descent) / 2f
    native.drawText(text, center.x - textWidth / 2f, baseline, paint)
}
