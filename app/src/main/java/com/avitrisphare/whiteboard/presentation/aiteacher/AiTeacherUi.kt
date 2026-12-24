package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Shared look for the AI Teacher FAB, menu, picker and result panels ───────

val AiPanelWidth: Dp = 420.dp
val AiMenuWidth: Dp = 760.dp
val AiPanelMaxHeight: Dp = 620.dp
val AiGradientStart = Color(0xFFFF6B3D)
val AiGradientMid = Color(0xFFEC4899)
val AiGradientEnd = Color(0xFF6366F1)
val AiAccent = Color(0xFFEC4899)
val AiAccentSoft = Color(0xFFFDF2F8)
val AiGlowColor = Color(0xFFEC4899)

fun aiGradientBrush(): Brush = Brush.linearGradient(
    colors = listOf(AiGradientStart, AiGradientMid, AiGradientEnd)
)

/** Crisp 4-point AI sparkle logo used in the FAB, header badge, and primary AI actions. */
@Composable
fun AiSparkleIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val path = Path().apply {
            moveTo(cx, h * 0.08f)
            quadraticBezierTo(cx + w * 0.04f, cy - h * 0.04f, w * 0.92f, cy)
            quadraticBezierTo(cx + w * 0.04f, cy + h * 0.04f, cx, h * 0.92f)
            quadraticBezierTo(cx - w * 0.04f, cy + h * 0.04f, w * 0.08f, cy)
            quadraticBezierTo(cx - w * 0.04f, cy - h * 0.04f, cx, h * 0.08f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun aiTitleColor(isDark: Boolean) = if (isDark) Color(0xFFF1F5F9) else Color(0xFF17181F)

@Composable
fun aiSubColor(isDark: Boolean) = if (isDark) Color(0xFF94A3B8) else Color(0xFF808AA0)

@Composable
fun aiCardBg(isDark: Boolean) = if (isDark) Color(0xFF0F172A) else Color(0xFFF6F7FA)

@Composable
fun aiPanelBg(isDark: Boolean) = if (isDark) Color(0xFF1E293B) else Color.White

@Composable
fun aiBorderColor(isDark: Boolean) = if (isDark) Color(0xFF334155) else Color(0xFFE7E9EF)

@Composable
fun AiPanelSurface(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    maxWidth: Dp = AiPanelWidth,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = aiPanelBg(isDark),
        border = BorderStroke(1.5.dp, aiGradientBrush()),
        shadowElevation = 20.dp,
        modifier = modifier.widthIn(max = maxWidth).fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.drawBehind {
                // Soft warm peach glow at top-left and cool lavender glow at top-right
                val topLeftAlpha = if (isDark) 0.14f else 0.18f
                val topRightAlpha = if (isDark) 0.16f else 0.20f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AiGradientStart.copy(alpha = topLeftAlpha), Color.Transparent),
                        center = Offset(size.width * 0.18f, 0f),
                        radius = size.width * 0.45f
                    ),
                    center = Offset(size.width * 0.18f, 0f),
                    radius = size.width * 0.45f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AiGradientEnd.copy(alpha = topRightAlpha), Color.Transparent),
                        center = Offset(size.width * 0.72f, 0f),
                        radius = size.width * 0.48f
                    ),
                    center = Offset(size.width * 0.72f, 0f),
                    radius = size.width * 0.48f
                )
            }
        ) {
            content()
        }
    }
}

@Composable
fun AiHeaderIconButton(icon: ImageVector, isDark: Boolean, contentDescription: String?, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F3F7))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (isDark) Color(0xFFCBD5E1) else Color(0xFF4B5563),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun AiPanelHeader(
    title: String,
    subtitle: String,
    isDark: Boolean,
    onBack: (() -> Unit)?,
    onClose: () -> Unit,
    showSparkleIcon: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        if (onBack != null) {
            AiHeaderIconButton(Icons.Default.ChevronLeft, isDark, stringResource(R.string.back), onBack)
            Spacer(Modifier.width(10.dp))
        }
        if (showSparkleIcon) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(aiGradientBrush()),
                contentAlignment = Alignment.Center
            ) {
                AiSparkleIcon(tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = aiTitleColor(isDark), maxLines = 1)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 11.sp, color = aiSubColor(isDark), maxLines = 1)
            }
        }
        Spacer(Modifier.width(8.dp))
        AiHeaderIconButton(Icons.Default.Close, isDark, stringResource(R.string.close), onClose)
    }
}

@Composable
fun AiPrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    useSparkleLogo: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(aiGradientBrush())
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (useSparkleLogo) {
                AiSparkleIcon(tint = Color.White, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun AiSecondaryButton(
    text: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, aiBorderColor(isDark), RoundedCornerShape(14.dp))
            .background(aiPanelBg(isDark))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = aiTitleColor(isDark), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, color = aiTitleColor(isDark), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

@Composable
fun AiChoiceChip(label: String, selected: Boolean, isDark: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val bgModifier = when {
        selected -> Modifier.background(aiGradientBrush())
        isDark -> Modifier.background(Color(0xFF334155))
        else -> Modifier.background(Color(0xFFF1F3F7))
    }
    val fg = when {
        selected -> Color.White
        else -> aiTitleColor(isDark)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .then(bgModifier)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = fg)
    }
}

@Composable
fun AiSectionCard(
    heading: String,
    body: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(aiCardBg(isDark))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(AiAccent))
            Spacer(Modifier.width(8.dp))
            Text(heading, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = aiTitleColor(isDark), modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        if (body.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(body, fontSize = 13.sp, color = aiSubColor(isDark), lineHeight = 18.sp)
        }
    }
}

@Composable
fun AiGlowingOrb(modifier: Modifier = Modifier, orbSize: Dp = 58.dp) {
    val transition = rememberInfiniteTransition(label = "ai_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    Box(
        modifier = modifier
            .scale(pulse)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AiGlowColor.copy(alpha = 0.40f),
                            AiGradientStart.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.maxDimension * 1.05f
                    ),
                    radius = size.maxDimension * 1.05f
                )
            }
            .size(orbSize)
            .clip(CircleShape)
            .background(aiGradientBrush()),
        contentAlignment = Alignment.Center
    ) {
        AiSparkleIcon(tint = Color.White, modifier = Modifier.size(orbSize * 0.46f))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiLoadingState(
    isDark: Boolean,
    label: String = "Loading…",
    subtitle: String? = null,
    tags: List<Pair<String, Color>> = emptyList()
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 42.dp, horizontal = 16.dp)
    ) {
        AiGlowingOrb(orbSize = 58.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = aiTitleColor(isDark),
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                fontSize = 12.sp,
                color = aiSubColor(isDark),
                textAlign = TextAlign.Center
            )
        }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { (text, color) ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(color.copy(alpha = if (isDark) 0.20f else 0.10f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color(0xFFE2E8F0) else color
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiErrorState(message: String, isDark: Boolean, onRetry: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    ) {
        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            fontSize = 13.sp,
            color = aiSubColor(isDark),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(Modifier.height(12.dp))
        AiSecondaryButton(text = stringResource(R.string.action_retry), isDark = isDark, icon = Icons.Default.Refresh, onClick = onRetry)
    }
}

@Composable
fun AiSplitWorkspace(
    title: String,
    subtitle: String,
    isDark: Boolean,
    onBack: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    previewTitle: String? = "Preview",
    leftPane: @Composable () -> Unit,
    rightPane: @Composable () -> Unit
) {
    AiPanelSurface(isDark = isDark, maxWidth = AiMenuWidth, modifier = modifier) {
        Column(modifier = Modifier.padding(22.dp)) {
            AiPanelHeader(
                title = title,
                subtitle = subtitle,
                isDark = isDark,
                onBack = onBack,
                onClose = onClose,
                showSparkleIcon = true
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 340.dp, max = AiPanelMaxHeight),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(modifier = Modifier.weight(0.42f)) {
                    leftPane()
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .heightIn(min = 340.dp)
                        .background(aiBorderColor(isDark))
                )
                Column(modifier = Modifier.weight(0.58f)) {
                    if (!previewTitle.isNullOrBlank()) {
                        Text(
                            text = previewTitle,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = aiSubColor(isDark)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    rightPane()
                }
            }
        }
    }
}

@Composable
fun AiDashedPreviewBox(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dashColor = if (isDark) Color(0xFF475569) else Color(0xFFD6DAE6)
    val fillColor = if (isDark) Color(0xFF0F172A).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.78f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 310.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(fillColor)
            .drawBehind {
                val stroke = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = stroke
                )
            }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun AiEmptyPreviewState(
    title: String,
    subtitle: String = "",
    isDark: Boolean
) {
    val resolvedSubtitle = subtitle.ifBlank { stringResource(R.string.ai_tap_generate_preview) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp)
    ) {
        AiSparkleIcon(
            tint = aiSubColor(isDark).copy(alpha = 0.45f),
            modifier = Modifier.size(30.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = aiSubColor(isDark),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = resolvedSubtitle,
            fontSize = 12.sp,
            color = aiSubColor(isDark).copy(alpha = 0.75f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AiAddedToBoardBadge(isDark: Boolean, label: String = "") {
    val resolvedLabel = label.ifBlank { stringResource(R.string.ai_added_to_board) }
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isDark) Color(0xFF0F172A) else Color.White,
        border = BorderStroke(1.dp, aiBorderColor(isDark)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDCFCE7)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF16A34A))
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = aiTitleColor(isDark)
            )
        }
    }
}

@Composable
fun AiGradientSwitch(checked: Boolean, isDark: Boolean) {
    val trackModifier = if (checked) {
        Modifier.background(aiGradientBrush())
    } else {
        Modifier.background(if (isDark) Color(0xFF334155) else Color(0xFFD1D5DB))
    }
    Box(
        modifier = Modifier
            .width(42.dp)
            .height(24.dp)
            .clip(CircleShape)
            .then(trackModifier)
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun AiGradientTopCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = aiPanelBg(isDark),
        border = BorderStroke(1.dp, aiBorderColor(isDark)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(aiGradientBrush())
            )
            content()
        }
    }
}
