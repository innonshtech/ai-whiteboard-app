package com.avitrisphare.whiteboard.presentation.canvas.activelearning

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpinWheelFloatingPanel(
    visible: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val entries = remember {
        mutableStateListOf("Aarav", "Priya", "Rohan", "Sneha", "Kabir", "Ananya")
    }
    var newEntryText by remember { mutableStateOf("") }
    var isEditingEntries by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<String?>(null) }
    var isSpinning by remember { mutableStateOf(false) }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    var isFullScreen by remember { mutableStateOf(true) }
    var offsetX by remember { mutableFloatStateOf(160f) }
    var offsetY by remember { mutableFloatStateOf(70f) }
    var widthDp by remember { mutableFloatStateOf(440f) }
    var heightDp by remember { mutableFloatStateOf(460f) }
    val density = LocalDensity.current

    val sliceColors = remember {
        listOf(
            Color(0xFFEF4444),
            Color(0xFFF59E0B),
            Color(0xFF10B981),
            Color(0xFF0EA5E9),
            Color(0xFF6366F1),
            Color(0xFFEC4899),
            Color(0xFF14B8A6),
            Color(0xFFF97316),
        )
    }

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
                                listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F172A))
                            } else {
                                listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7), Color(0xFFEEF2FF))
                            }
                        )
                    )
            ) {
                // Playful geometric background shapes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFFF59E0B).copy(alpha = 0.09f),
                        radius = size.minDimension * 0.30f,
                        center = Offset(size.width * 0.10f, size.height * 0.20f),
                    )
                    drawCircle(
                        color = Color(0xFF6366F1).copy(alpha = 0.07f),
                        radius = size.minDimension * 0.24f,
                        center = Offset(size.width * 0.90f, size.height * 0.80f),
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
                                Icon(
                                    Icons.Default.DragHandle,
                                    contentDescription = "Move",
                                    tint = Color(0xFF94A3B8),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF59E0B)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Casino,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "Spin Wheel",
                                fontSize = if (isFullScreen) 20.sp else 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { isEditingEntries = !isEditingEntries },
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEditingEntries) "Done" else "Entries (${entries.size})")
                            }
                            IconButton(onClick = { isFullScreen = !isFullScreen }) {
                                Icon(
                                    imageVector = if (isFullScreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = if (isFullScreen) "Small view" else "Full screen",
                                    tint = if (isDark) Color.White else Color(0xFF334155),
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFFEF4444),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (isEditingEntries) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                .padding(14.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Add Student Names or Topics",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = newEntryText,
                                    onValueChange = { newEntryText = it },
                                    placeholder = {
                                        Text(
                                            "Enter name or topic (comma-separated ok)",
                                            color = Color(0xFF94A3B8),
                                        )
                                    },
                                    textStyle = TextStyle(
                                        color = if (isDark) Color.White else Color(0xFF0F172A),
                                        fontSize = 14.sp,
                                    ),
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
                                        val added = newEntryText.split(",", "\n")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                        if (added.isNotEmpty()) {
                                            entries.addAll(added)
                                            newEntryText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                entries.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(sliceColors[idx % sliceColors.size].copy(alpha = 0.16f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = item,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) Color.White else Color(0xFF0F172A),
                                        )
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove $item",
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { entries.removeAt(idx) },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Wheel Canvas
                        val wheelSize = if (isFullScreen) 340.dp else (minOf(widthDp, heightDp) * 0.56f).coerceIn(150f, 300f).dp

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.size(wheelSize)) {
                                if (entries.isEmpty()) return@Canvas
                                val sweep = 360f / entries.size
                                val radius = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)

                                // Outer ring shadow/border
                                drawCircle(
                                    color = Color.White,
                                    radius = radius + 6f,
                                    center = center,
                                    style = Stroke(width = 8f),
                                )

                                entries.forEachIndexed { idx, label ->
                                    val startAngle = rotation.value - 90f + idx * sweep
                                    drawArc(
                                        color = sliceColors[idx % sliceColors.size],
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, size.height),
                                    )
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.7f),
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, size.height),
                                        style = Stroke(width = 3f),
                                    )

                                    val midDeg = startAngle + sweep / 2f
                                    val midRad = Math.toRadians(midDeg.toDouble())
                                    val tx = center.x + (radius * 0.62f * cos(midRad)).toFloat()
                                    val ty = center.y + (radius * 0.62f * sin(midRad)).toFloat()

                                    drawContext.canvas.nativeCanvas.save()
                                    drawContext.canvas.nativeCanvas.rotate(midDeg, tx, ty)
                                    drawContext.canvas.nativeCanvas.drawText(
                                        label.take(12),
                                        tx,
                                        ty + 8f,
                                        android.graphics.Paint().apply {
                                            color = android.graphics.Color.WHITE
                                            textSize = if (isFullScreen) 32f else 22f
                                            textAlign = android.graphics.Paint.Align.CENTER
                                            isFakeBoldText = true
                                            setShadowLayer(4f, 1f, 1f, android.graphics.Color.BLACK)
                                        },
                                    )
                                    drawContext.canvas.nativeCanvas.restore()
                                }

                                // Center hub
                                drawCircle(color = Color.White, radius = radius * 0.13f, center = center)
                                drawCircle(color = Color(0xFFF59E0B), radius = radius * 0.08f, center = center)

                                // Top pointer triangle
                                val pointer = Path().apply {
                                    moveTo(center.x, 18f)
                                    lineTo(center.x - 18f, -14f)
                                    lineTo(center.x + 18f, -14f)
                                    close()
                                }
                                drawPath(pointer, color = Color(0xFF0F172A))
                            }
                        }

                        if (winner != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFEF3C7))
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Selected: $winner",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (isFullScreen) 18.sp else 14.sp,
                                    color = Color(0xFF92400E),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        Button(
                            onClick = {
                                if (entries.isEmpty() || isSpinning) return@Button
                                isSpinning = true
                                winner = null
                                val extraSpin = 1080f + Random.nextFloat() * 720f
                                val target = rotation.value + extraSpin
                                scope.launch {
                                    rotation.animateTo(
                                        targetValue = target,
                                        animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                                    )
                                    val pickedIdx = ActiveLearningEngine.pickSliceForAngle(entries.size, target)
                                    winner = entries.getOrNull(pickedIdx)
                                    isSpinning = false
                                }
                            },
                            enabled = entries.isNotEmpty() && !isSpinning,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isFullScreen) 48.dp else 40.dp),
                        ) {
                            Text(
                                text = if (isSpinning) "Spinning..." else "Spin Wheel",
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isFullScreen) 16.sp else 14.sp,
                            )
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
                            .background(Color(0xFFF59E0B).copy(alpha = 0.9f))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    widthDp = (widthDp + dxDp).coerceIn(300f, 960f)
                                    heightDp = (heightDp + dyDp).coerceIn(300f, 760f)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.OpenInFull,
                            contentDescription = "Resize",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
