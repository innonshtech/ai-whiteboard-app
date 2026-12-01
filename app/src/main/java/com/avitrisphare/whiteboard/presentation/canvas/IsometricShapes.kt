package com.avitrisphare.whiteboard.presentation.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun DrawScope.drawHexagon(strokeColor: Color, p1: Offset, p2: Offset, strokeWidth: Float) {
    val left = minOf(p1.x, p2.x)
    val right = maxOf(p1.x, p2.x)
    val top = minOf(p1.y, p2.y)
    val bottom = maxOf(p1.y, p2.y)
    val cx = (left + right) / 2f
    val cy = (top + bottom) / 2f
    val r = min(right - left, bottom - top) / 2f
    val path = Path()
    for (i in 0..6) {
        val angle = i / 6f * (2f * Math.PI.toFloat()) - (Math.PI / 2).toFloat()
        val pt = Offset(cx + r * cos(angle), cy + r * sin(angle))
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    drawPath(path, strokeColor, style = Stroke(width = strokeWidth))
}

fun DrawScope.drawIsometricSolid(
    kind: com.avitrisphare.whiteboard.domain.model.StrokeType,
    color: Color,
    p1: Offset,
    p2: Offset,
    strokeWidth: Float,
    fillColor: Color = Color.Transparent
) {
    val left = minOf(p1.x, p2.x)
    val right = maxOf(p1.x, p2.x)
    val top = minOf(p1.y, p2.y)
    val bottom = maxOf(p1.y, p2.y)
    val w = right - left
    val h = bottom - top
    if (w < 2f || h < 2f) return

    val strokeStyle = Stroke(width = strokeWidth)
    val hasFill = fillColor != Color.Transparent && fillColor.alpha > 0f

    when (kind) {
        com.avitrisphare.whiteboard.domain.model.StrokeType.CUBE -> {
            val side = minOf(w, h)
            val dx = side * 0.28f
            val dy = side * 0.24f

            val fLeft = left
            val fRight = left + side - dx
            val fTop = top
            val fBottom = top + side - dy

            val bLeft = left + dx
            val bRight = left + side
            val bTop = top + dy
            val bBottom = top + side

            if (hasFill) {
                drawRect(fillColor, Offset(fLeft, fTop), Size(fRight - fLeft, fBottom - fTop))
                val topFace = Path().apply {
                    moveTo(fLeft, fTop)
                    lineTo(bLeft, bTop)
                    lineTo(bRight, bTop)
                    lineTo(fRight, fTop)
                    close()
                }
                drawPath(topFace, fillColor.copy(alpha = (fillColor.alpha * 0.85f).coerceIn(0f, 1f)))
                val rightFace = Path().apply {
                    moveTo(fRight, fTop)
                    lineTo(bRight, bTop)
                    lineTo(bRight, bBottom)
                    lineTo(fRight, fBottom)
                    close()
                }
                drawPath(rightFace, fillColor.copy(alpha = (fillColor.alpha * 0.70f).coerceIn(0f, 1f)))
            }

            // Square 1 (front / top-left)
            drawRect(color, Offset(fLeft, fTop), Size(fRight - fLeft, fBottom - fTop), style = strokeStyle)
            // Square 2 (back / bottom-right)
            drawRect(color, Offset(bLeft, bTop), Size(bRight - bLeft, bBottom - bTop), style = strokeStyle)
            // 4 connecting edges
            drawLine(color, Offset(fLeft, fTop), Offset(bLeft, bTop), strokeWidth)
            drawLine(color, Offset(fRight, fTop), Offset(bRight, bTop), strokeWidth)
            drawLine(color, Offset(fRight, fBottom), Offset(bRight, bBottom), strokeWidth)
            drawLine(color, Offset(fLeft, fBottom), Offset(bLeft, bBottom), strokeWidth)
        }

        com.avitrisphare.whiteboard.domain.model.StrokeType.CUBOID -> {
            val dx = w * 0.25f
            val dy = h * 0.22f

            val fLeft = left
            val fRight = right - dx
            val fTop = top
            val fBottom = bottom - dy

            val bLeft = left + dx
            val bRight = right
            val bTop = top + dy
            val bBottom = bottom

            if (hasFill) {
                drawRect(fillColor, Offset(fLeft, fTop), Size(fRight - fLeft, fBottom - fTop))
                val topFace = Path().apply {
                    moveTo(fLeft, fTop)
                    lineTo(bLeft, bTop)
                    lineTo(bRight, bTop)
                    lineTo(fRight, fTop)
                    close()
                }
                drawPath(topFace, fillColor.copy(alpha = (fillColor.alpha * 0.85f).coerceIn(0f, 1f)))
                val rightFace = Path().apply {
                    moveTo(fRight, fTop)
                    lineTo(bRight, bTop)
                    lineTo(bRight, bBottom)
                    lineTo(fRight, fBottom)
                    close()
                }
                drawPath(rightFace, fillColor.copy(alpha = (fillColor.alpha * 0.70f).coerceIn(0f, 1f)))
            }

            drawRect(color, Offset(fLeft, fTop), Size(fRight - fLeft, fBottom - fTop), style = strokeStyle)
            drawRect(color, Offset(bLeft, bTop), Size(bRight - bLeft, bBottom - bTop), style = strokeStyle)
            drawLine(color, Offset(fLeft, fTop), Offset(bLeft, bTop), strokeWidth)
            drawLine(color, Offset(fRight, fTop), Offset(bRight, bTop), strokeWidth)
            drawLine(color, Offset(fRight, fBottom), Offset(bRight, bBottom), strokeWidth)
            drawLine(color, Offset(fLeft, fBottom), Offset(bLeft, bBottom), strokeWidth)
        }

        com.avitrisphare.whiteboard.domain.model.StrokeType.CYLINDER -> {
            val ry = (h * 0.14f).coerceAtLeast(6f)
            val topBounds = Rect(left, top, right, top + ry * 2f)
            val bottomBounds = Rect(left, bottom - ry * 2f, right, bottom)

            if (hasFill) {
                val body = Path().apply {
                    moveTo(left, top + ry)
                    lineTo(left, bottom - ry)
                    arcTo(bottomBounds, 180f, -180f, false)
                    lineTo(right, top + ry)
                    arcTo(topBounds, 0f, -180f, false)
                    close()
                }
                drawPath(body, fillColor)
                drawOval(fillColor, topLeft = topBounds.topLeft, size = topBounds.size)
                drawOval(fillColor, topLeft = bottomBounds.topLeft, size = bottomBounds.size)
            }

            // Top full ellipse (solid line)
            drawOval(color, topLeft = topBounds.topLeft, size = topBounds.size, style = strokeStyle)
            // Left & right vertical lines
            drawLine(color, Offset(left, top + ry), Offset(left, bottom - ry), strokeWidth)
            drawLine(color, Offset(right, top + ry), Offset(right, bottom - ry), strokeWidth)
            // Bottom full ellipse (solid line)
            drawOval(color, topLeft = bottomBounds.topLeft, size = bottomBounds.size, style = strokeStyle)
        }

        com.avitrisphare.whiteboard.domain.model.StrokeType.CONE -> {
            val apex = Offset((left + right) / 2f, top)
            val ry = (h * 0.14f).coerceAtLeast(6f)
            val bottomBounds = Rect(left, bottom - ry * 2f, right, bottom)

            if (hasFill) {
                val coneBody = Path().apply {
                    moveTo(apex.x, apex.y)
                    lineTo(left, bottom - ry)
                    arcTo(bottomBounds, 180f, -180f, false)
                    close()
                }
                drawPath(coneBody, fillColor)
                drawOval(fillColor, topLeft = bottomBounds.topLeft, size = bottomBounds.size)
            }

            // Side lines from apex to bottom ellipse sides
            drawLine(color, apex, Offset(left, bottom - ry), strokeWidth)
            drawLine(color, apex, Offset(right, bottom - ry), strokeWidth)
            // Bottom full ellipse (solid line)
            drawOval(color, topLeft = bottomBounds.topLeft, size = bottomBounds.size, style = strokeStyle)
        }

        com.avitrisphare.whiteboard.domain.model.StrokeType.SPHERE -> {
            val dia = minOf(w, h)
            val cx = (left + right) / 2f
            val cy = (top + bottom) / 2f
            val circleBounds = Rect(cx - dia / 2f, cy - dia / 2f, cx + dia / 2f, cy + dia / 2f)

            if (hasFill) {
                drawOval(fillColor, topLeft = circleBounds.topLeft, size = circleBounds.size)
            }

            // Outer circle
            drawOval(color, topLeft = circleBounds.topLeft, size = circleBounds.size, style = strokeStyle)
            // Equator full ellipse
            val ry = dia * 0.20f
            val equatorBounds = Rect(circleBounds.left, cy - ry, circleBounds.right, cy + ry)
            drawOval(color, topLeft = equatorBounds.topLeft, size = equatorBounds.size, style = strokeStyle)
        }

        com.avitrisphare.whiteboard.domain.model.StrokeType.PRISM -> {
            val cx = (left + right) / 2f
            val roofH = h * 0.18f
            val baseH = h * 0.18f

            val topApex = Offset(cx, top)
            val topLeft = Offset(left, top + roofH)
            val topRight = Offset(right, top + roofH)

            val bottomLeft = Offset(left, bottom)
            val bottomRight = Offset(right, bottom)
            val bottomApex = Offset(cx, bottom - baseH)

            if (hasFill) {
                val leftFace = Path().apply {
                    moveTo(topApex.x, topApex.y)
                    lineTo(topLeft.x, topLeft.y)
                    lineTo(bottomLeft.x, bottomLeft.y)
                    lineTo(bottomApex.x, bottomApex.y)
                    close()
                }
                drawPath(leftFace, fillColor)

                val rightFace = Path().apply {
                    moveTo(topApex.x, topApex.y)
                    lineTo(topRight.x, topRight.y)
                    lineTo(bottomRight.x, bottomRight.y)
                    lineTo(bottomApex.x, bottomApex.y)
                    close()
                }
                drawPath(rightFace, fillColor.copy(alpha = (fillColor.alpha * 0.8f).coerceIn(0f, 1f)))

                val topTriangle = Path().apply {
                    moveTo(topApex.x, topApex.y)
                    lineTo(topLeft.x, topLeft.y)
                    lineTo(topRight.x, topRight.y)
                    close()
                }
                drawPath(topTriangle, fillColor.copy(alpha = (fillColor.alpha * 0.9f).coerceIn(0f, 1f)))
            }

            // Top triangle
            drawLine(color, topLeft, topRight, strokeWidth)
            drawLine(color, topLeft, topApex, strokeWidth)
            drawLine(color, topRight, topApex, strokeWidth)

            // Bottom triangle
            drawLine(color, bottomLeft, bottomRight, strokeWidth)
            drawLine(color, bottomLeft, bottomApex, strokeWidth)
            drawLine(color, bottomRight, bottomApex, strokeWidth)

            // Vertical connecting lines
            drawLine(color, topLeft, bottomLeft, strokeWidth)
            drawLine(color, topRight, bottomRight, strokeWidth)
            drawLine(color, topApex, bottomApex, strokeWidth)
        }

        com.avitrisphare.whiteboard.domain.model.StrokeType.PYRAMID -> {
            val apex = Offset((left + right) / 2f, top)
            val dx = w * 0.25f
            val dy = h * 0.18f

            val bFrontLeft = Offset(left, bottom)
            val bFrontRight = Offset(right - dx, bottom)
            val bBackRight = Offset(right, bottom - dy)
            val bBackLeft = Offset(left + dx, bottom - dy)

            if (hasFill) {
                val frontFace = Path().apply {
                    moveTo(apex.x, apex.y)
                    lineTo(bFrontLeft.x, bFrontLeft.y)
                    lineTo(bFrontRight.x, bFrontRight.y)
                    close()
                }
                drawPath(frontFace, fillColor)

                val rightFace = Path().apply {
                    moveTo(apex.x, apex.y)
                    lineTo(bFrontRight.x, bFrontRight.y)
                    lineTo(bBackRight.x, bBackRight.y)
                    close()
                }
                drawPath(rightFace, fillColor.copy(alpha = (fillColor.alpha * 0.8f).coerceIn(0f, 1f)))
            }

            // Base quadrilateral
            drawLine(color, bFrontLeft, bFrontRight, strokeWidth)
            drawLine(color, bFrontRight, bBackRight, strokeWidth)
            drawLine(color, bBackRight, bBackLeft, strokeWidth)
            drawLine(color, bBackLeft, bFrontLeft, strokeWidth)

            // 4 edges connecting apex to all 4 corners
            drawLine(color, apex, bFrontLeft, strokeWidth)
            drawLine(color, apex, bFrontRight, strokeWidth)
            drawLine(color, apex, bBackRight, strokeWidth)
            drawLine(color, apex, bBackLeft, strokeWidth)
        }

        else -> Unit
    }
}

fun DrawScope.drawFootballPitch() {
    val totalW = size.width
    val totalH = size.height
    // 1. Alternating grass stripes across the pitch
    val stripeCount = 10
    val stripeW = totalW / stripeCount
    val grassDark = Color(0xFF276A2B)
    val grassLight = Color(0xFF2E7D32)
    for (i in 0 until stripeCount) {
        val color = if (i % 2 == 0) grassLight else grassDark
        drawRect(color, topLeft = Offset(i * stripeW, 0f), size = Size(stripeW, totalH))
    }

    // 2. Pitch boundary line with neat margin
    val marginX = (totalW * 0.03f).coerceAtLeast(16f)
    val marginY = (totalH * 0.03f).coerceAtLeast(16f)
    val pitchW = totalW - 2 * marginX
    val pitchH = totalH - 2 * marginY
    val line = Color(0xF2FFFFFF)
    val sw = 2.5f

    // Outer touchline
    drawRect(line, topLeft = Offset(marginX, marginY), size = Size(pitchW, pitchH), style = Stroke(width = sw))

    // Halfway line & center circle
    val midX = marginX + pitchW / 2f
    val midY = marginY + pitchH / 2f
    drawLine(line, Offset(midX, marginY), Offset(midX, marginY + pitchH), sw)
    val centerR = (pitchH * 0.18f).coerceAtLeast(30f)
    drawCircle(line, radius = centerR, center = Offset(midX, midY), style = Stroke(width = sw))
    drawCircle(line, radius = 4f, center = Offset(midX, midY))

    // Penalty areas (18-yard box)
    val penaltyW = pitchW * 0.16f
    val penaltyH = pitchH * 0.44f
    val penaltyTop = midY - penaltyH / 2f
    drawRect(line, topLeft = Offset(marginX, penaltyTop), size = Size(penaltyW, penaltyH), style = Stroke(width = sw))
    drawRect(line, topLeft = Offset(marginX + pitchW - penaltyW, penaltyTop), size = Size(penaltyW, penaltyH), style = Stroke(width = sw))

    // Goal areas (6-yard box)
    val goalW = pitchW * 0.06f
    val goalH = pitchH * 0.22f
    val goalTop = midY - goalH / 2f
    drawRect(line, topLeft = Offset(marginX, goalTop), size = Size(goalW, goalH), style = Stroke(width = sw))
    drawRect(line, topLeft = Offset(marginX + pitchW - goalW, goalTop), size = Size(goalW, goalH), style = Stroke(width = sw))

    // Penalty spots
    val spotDist = pitchW * 0.11f
    drawCircle(line, radius = 3.5f, center = Offset(marginX + spotDist, midY))
    drawCircle(line, radius = 3.5f, center = Offset(marginX + pitchW - spotDist, midY))

    // Corner arcs
    val cornerR = (pitchH * 0.03f).coerceAtLeast(10f)
    drawArc(line, startAngle = 0f, sweepAngle = 90f, useCenter = false, topLeft = Offset(marginX - cornerR, marginY - cornerR), size = Size(cornerR * 2, cornerR * 2), style = Stroke(width = sw))
    drawArc(line, startAngle = 270f, sweepAngle = 90f, useCenter = false, topLeft = Offset(marginX - cornerR, marginY + pitchH - cornerR), size = Size(cornerR * 2, cornerR * 2), style = Stroke(width = sw))
    drawArc(line, startAngle = 90f, sweepAngle = 90f, useCenter = false, topLeft = Offset(marginX + pitchW - cornerR, marginY - cornerR), size = Size(cornerR * 2, cornerR * 2), style = Stroke(width = sw))
    drawArc(line, startAngle = 180f, sweepAngle = 90f, useCenter = false, topLeft = Offset(marginX + pitchW - cornerR, marginY + pitchH - cornerR), size = Size(cornerR * 2, cornerR * 2), style = Stroke(width = sw))
}
