package com.avitrisphare.whiteboard.presentation.canvas.activelearning

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun FlashCardsFloatingPanel(
    visible: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val cards = remember {
        mutableStateListOf(
            FlashCard("1", "What is Newton's Second Law?", "F = m × a (Force equals mass times acceleration)"),
            FlashCard("2", "What is the powerhouse of the cell?", "Mitochondria"),
            FlashCard("3", "What is the value of π (2 decimals)?", "3.14"),
        )
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var isAdding by remember { mutableStateOf(false) }
    var draftQuestion by remember { mutableStateOf("") }
    var draftAnswer by remember { mutableStateOf("") }

    var isFullScreen by remember { mutableStateOf(true) }
    var offsetX by remember { mutableFloatStateOf(140f) }
    var offsetY by remember { mutableFloatStateOf(80f) }
    var widthDp by remember { mutableFloatStateOf(420f) }
    var heightDp by remember { mutableFloatStateOf(360f) }

    val density = LocalDensity.current
    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "flashcardFlip",
    )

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
                                listOf(Color(0xFFEEF2FF), Color(0xFFFDF2F8), Color(0xFFECFEFF))
                            }
                        )
                    )
            ) {
                // Playful geometric background shapes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFF8B5CF6).copy(alpha = 0.08f),
                        radius = size.minDimension * 0.32f,
                        center = Offset(size.width * 0.12f, size.height * 0.18f),
                    )
                    drawCircle(
                        color = Color(0xFFEC4899).copy(alpha = 0.07f),
                        radius = size.minDimension * 0.25f,
                        center = Offset(size.width * 0.88f, size.height * 0.82f),
                    )
                    drawCircle(
                        color = Color(0xFF06B6D4).copy(alpha = 0.07f),
                        radius = size.minDimension * 0.18f,
                        center = Offset(size.width * 0.82f, size.height * 0.20f),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isFullScreen) 24.dp else 14.dp),
                ) {
                    // Header (Draggable anywhere when in small floating mode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF1E293B).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.9f))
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
                                    .background(Color(0xFF8B5CF6)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Style,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "Flash Cards",
                                fontSize = if (isFullScreen) 20.sp else 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { isFullScreen = !isFullScreen },
                            ) {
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

                    Spacer(Modifier.height(if (isFullScreen) 18.dp else 10.dp))

                    if (isAdding) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDark) Color(0xFF1E293B) else Color.White)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Create Flash Card",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color.White else Color(0xFF0F172A),
                            )
                            OutlinedTextField(
                                value = draftQuestion,
                                onValueChange = { draftQuestion = it },
                                label = { Text("Question") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3,
                            )
                            OutlinedTextField(
                                value = draftAnswer,
                                onValueChange = { draftAnswer = it },
                                label = { Text("Answer") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3,
                            )
                            Spacer(Modifier.weight(1f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { isAdding = false },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        if (draftQuestion.isNotBlank() && draftAnswer.isNotBlank()) {
                                            cards.add(
                                                FlashCard(
                                                    id = UUID.randomUUID().toString(),
                                                    question = draftQuestion.trim(),
                                                    answer = draftAnswer.trim(),
                                                )
                                            )
                                            currentIndex = cards.lastIndex
                                            isFlipped = false
                                            draftQuestion = ""
                                            draftAnswer = ""
                                            isAdding = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                                ) { Text("Add Card") }
                            }
                        }
                    } else {
                        val safeIndex = if (cards.isEmpty()) 0 else currentIndex.coerceIn(0, cards.lastIndex)
                        val card = cards.getOrNull(safeIndex)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isDark) Color(0xFF334155) else Color.White.copy(alpha = 0.85f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = if (cards.isEmpty()) "No cards" else "${safeIndex + 1} / ${cards.size}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White else Color(0xFF334155),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (card != null) {
                                    IconButton(
                                        onClick = {
                                            cards.removeAt(safeIndex)
                                            currentIndex = (safeIndex - 1).coerceAtLeast(0)
                                            isFlipped = false
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete card", tint = Color(0xFFEF4444))
                                    }
                                }
                                Button(
                                    onClick = { isAdding = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("New")
                                }
                            }
                        }

                        Spacer(Modifier.height(if (isFullScreen) 18.dp else 10.dp))

                        // Tap card to flip (no Flip button, no Front/Back labels)
                        val showingBack = flipRotation > 90f
                        val cardGradient = if (showingBack) {
                            Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF059669)))
                        } else {
                            Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)))
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .graphicsLayer {
                                    rotationY = flipRotation
                                    cameraDistance = 12f * density.density
                                }
                                .shadow(12.dp, RoundedCornerShape(24.dp))
                                .clip(RoundedCornerShape(24.dp))
                                .background(cardGradient)
                                .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                                .clickable(enabled = card != null) { isFlipped = !isFlipped }
                                .padding(if (isFullScreen) 32.dp else 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (card == null) {
                                Text("Tap + New to create a flash card", color = Color.White)
                            } else {
                                Text(
                                    text = if (showingBack) card.answer else card.question,
                                    fontSize = if (isFullScreen) 28.sp else 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    lineHeight = if (isFullScreen) 36.sp else 24.sp,
                                    modifier = Modifier.graphicsLayer {
                                        if (showingBack) rotationY = 180f
                                    },
                                )
                            }
                        }

                        Spacer(Modifier.height(if (isFullScreen) 18.dp else 10.dp))

                        // Prev / Next controls (no Flip button)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    if (cards.isNotEmpty()) {
                                        currentIndex = (safeIndex - 1 + cards.size) % cards.size
                                        isFlipped = false
                                    }
                                },
                                enabled = cards.size > 1,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF334155) else Color.White,
                                    contentColor = if (isDark) Color.White else Color(0xFF0F172A),
                                ),
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = null)
                                Text("Prev")
                            }

                            Text(
                                text = "Tap card to reveal",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B),
                            )

                            Button(
                                onClick = {
                                    if (cards.isNotEmpty()) {
                                        currentIndex = (safeIndex + 1) % cards.size
                                        isFlipped = false
                                    }
                                },
                                enabled = cards.size > 1,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF334155) else Color.White,
                                    contentColor = if (isDark) Color.White else Color(0xFF0F172A),
                                ),
                            ) {
                                Text("Next")
                                Icon(Icons.Default.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }

                // Multi-directional resize handle in small floating mode (width + height)
                if (!isFullScreen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(RoundedCornerShape(topStart = 10.dp))
                            .background(Color(0xFF8B5CF6).copy(alpha = 0.85f))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    widthDp = (widthDp + dxDp).coerceIn(280f, 960f)
                                    heightDp = (heightDp + dyDp).coerceIn(260f, 720f)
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
