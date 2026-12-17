package com.avitrisphare.whiteboard.presentation.virtuallab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun VirtualLabThumbnail(
    thumbnailKey: String,
    modifier: Modifier = Modifier
) {
    val bgColors = when (thumbnailKey) {
        "pendulum" -> listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
        "titration" -> listOf(Color(0xFF064E3B), Color(0xFF0F172A))
        "onion_cell" -> listOf(Color(0xFF14532D), Color(0xFF1E293B))
        "logic_gates" -> listOf(Color(0xFF311042), Color(0xFF0F172A))
        "ohms_law" -> listOf(Color(0xFF0C4A6E), Color(0xFF0F172A))
        else -> listOf(Color(0xFF1E293B), Color(0xFF0F172A))
    }

    Box(
        modifier = modifier.background(Brush.linearGradient(bgColors))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (thumbnailKey) {
                "pendulum" -> {
                    val pivot = Offset(w * 0.5f, h * 0.16f)
                    drawLine(
                        color = Color(0xFF64748B),
                        start = Offset(w * 0.25f, pivot.y),
                        end = Offset(w * 0.75f, pivot.y),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF94A3B8).copy(alpha = 0.35f),
                        start = pivot,
                        end = Offset(w * 0.5f, h * 0.85f),
                        strokeWidth = 2f
                    )
                    val bob = Offset(w * 0.68f, h * 0.72f)
                    drawArc(
                        color = Color(0xFF38BDF8).copy(alpha = 0.28f),
                        startAngle = 55f,
                        sweepAngle = 35f,
                        useCenter = true,
                        topLeft = Offset(pivot.x - w * 0.22f, pivot.y - w * 0.22f),
                        size = Size(w * 0.44f, w * 0.44f)
                    )
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = pivot,
                        end = bob,
                        strokeWidth = 3.5f
                    )
                    drawCircle(color = Color(0xFF38BDF8), radius = h * 0.13f, center = bob)
                    drawCircle(color = Color(0xFFBAE6FD), radius = h * 0.045f, center = bob - Offset(h * 0.04f, h * 0.04f))
                }
                "titration" -> {
                    // Burette
                    drawRect(
                        color = Color(0xFF94A3B8),
                        topLeft = Offset(w * 0.46f, h * 0.08f),
                        size = Size(w * 0.08f, h * 0.32f),
                        style = Stroke(width = 3f)
                    )
                    drawCircle(color = Color(0xFF38BDF8), radius = 4.5f, center = Offset(w * 0.5f, h * 0.47f))
                    // Flask
                    val flask = Path().apply {
                        moveTo(w * 0.44f, h * 0.52f)
                        lineTo(w * 0.44f, h * 0.62f)
                        lineTo(w * 0.30f, h * 0.88f)
                        lineTo(w * 0.70f, h * 0.88f)
                        lineTo(w * 0.56f, h * 0.62f)
                        lineTo(w * 0.56f, h * 0.52f)
                        close()
                    }
                    val liquid = Path().apply {
                        moveTo(w * 0.36f, h * 0.76f)
                        lineTo(w * 0.30f, h * 0.88f)
                        lineTo(w * 0.70f, h * 0.88f)
                        lineTo(w * 0.64f, h * 0.76f)
                        close()
                    }
                    drawPath(liquid, color = Color(0xFFEC4899).copy(alpha = 0.85f))
                    drawPath(flask, color = Color(0xFFE2E8F0), style = Stroke(width = 3f))
                }
                "onion_cell" -> {
                    val r = h * 0.39f
                    val center = Offset(w * 0.5f, h * 0.5f)
                    drawCircle(color = Color(0xFFDBEAFE), radius = r, center = center)
                    // Brick cell grid inside circle
                    for (row in -1..1) {
                        for (col in -1..1) {
                            val rx = center.x + col * r * 0.58f + (if (row % 2 != 0) r * 0.16f else 0f) - r * 0.26f
                            val ry = center.y + row * r * 0.38f - r * 0.16f
                            if (kotlin.math.hypot(rx + r * 0.26f - center.x, ry + r * 0.16f - center.y) < r * 0.78f) {
                                drawRoundRect(
                                    color = Color(0xFF1E40AF),
                                    topLeft = Offset(rx, ry),
                                    size = Size(r * 0.52f, r * 0.32f),
                                    cornerRadius = CornerRadius(6f, 6f),
                                    style = Stroke(width = 2.5f)
                                )
                                drawCircle(
                                    color = Color(0xFF1D4ED8),
                                    radius = r * 0.08f,
                                    center = Offset(rx + r * 0.34f, ry + r * 0.16f)
                                )
                            }
                        }
                    }
                    drawCircle(color = Color(0xFF4ADE80), radius = r, center = center, style = Stroke(width = 5f))
                }
                "logic_gates" -> {
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    drawLine(Color(0xFF22C55E), Offset(w * 0.14f, cy - 18f), Offset(cx - 26f, cy - 18f), 4f)
                    drawLine(Color(0xFF64748B), Offset(w * 0.14f, cy + 18f), Offset(cx - 26f, cy + 18f), 4f)
                    drawLine(Color(0xFF22C55E), Offset(cx + 34f, cy), Offset(w * 0.82f, cy), 4f)
                    drawRoundRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(cx - 26f, cy - 30f),
                        size = Size(58f, 60f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = Color(0xFFC084FC),
                        topLeft = Offset(cx - 26f, cy - 30f),
                        size = Size(58f, 60f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 3.5f)
                    )
                    drawCircle(Color(0xFF22C55E), radius = 12f, center = Offset(w * 0.84f, cy))
                }
                "ohms_law" -> {
                    val left = w * 0.22f
                    val right = w * 0.78f
                    val top = h * 0.24f
                    val bottom = h * 0.76f
                    drawRoundRect(
                        color = Color(0xFF38BDF8),
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = 3.5f)
                    )
                    drawCircle(Color(0xFF0F172A), radius = 16f, center = Offset(w * 0.5f, top))
                    drawCircle(Color(0xFF38BDF8), radius = 16f, center = Offset(w * 0.5f, top), style = Stroke(3f))
                    drawRoundRect(
                        color = Color(0xFFE7D5B8),
                        topLeft = Offset(w * 0.38f, bottom - 12f),
                        size = Size(w * 0.24f, 24f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRect(Color(0xFFDC2626), Offset(w * 0.43f, bottom - 11f), Size(6f, 22f))
                    drawRect(Color(0xFF2563EB), Offset(w * 0.50f, bottom - 11f), Size(6f, 22f))
                    drawRect(Color(0xFFF59E0B), Offset(w * 0.56f, bottom - 11f), Size(6f, 22f))
                }
            }
        }
    }
}
