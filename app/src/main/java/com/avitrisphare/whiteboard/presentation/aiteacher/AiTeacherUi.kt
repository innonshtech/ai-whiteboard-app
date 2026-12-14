package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.core.theme.BrandOrange

// ── Shared look for the AI Teacher FAB, menu, picker and result panels ───────
// Colors are sampled from the AI Teacher design files; there is no formal
// design-token theme wired into this app yet (see MindmapFloatingToolbar.kt).

val AiPanelWidth: Dp = 380.dp
val AiPanelMaxHeight: Dp = 620.dp
val AiGradientStart = Color(0xFFF7881F)
val AiGradientEnd = Color(0xFF2E2466)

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
fun AiPanelSurface(isDark: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = aiPanelBg(isDark),
        border = BorderStroke(1.dp, aiBorderColor(isDark)),
        shadowElevation = 16.dp,
        modifier = modifier.width(AiPanelWidth)
    ) {
        content()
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
        when {
            onBack != null -> {
                AiHeaderIconButton(Icons.Default.ChevronLeft, isDark, "Back", onBack)
                Spacer(Modifier.width(10.dp))
            }
            showSparkleIcon -> {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(AiGradientStart, AiGradientEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = aiTitleColor(isDark), maxLines = 1)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 11.sp, color = aiSubColor(isDark), maxLines = 1)
            }
        }
        Spacer(Modifier.width(8.dp))
        AiHeaderIconButton(Icons.Default.Close, isDark, "Close", onClose)
    }
}

@Composable
fun AiPrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) BrandOrange else BrandOrange.copy(alpha = 0.4f))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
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
    val bg = when {
        selected -> BrandOrange
        isDark -> Color(0xFF334155)
        else -> Color(0xFFF1F3F7)
    }
    val fg = when {
        selected -> Color.White
        else -> aiTitleColor(isDark)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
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
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(BrandOrange))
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
fun AiLoadingState(isDark: Boolean, label: String = "Loading…") {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp)
    ) {
        CircularProgressIndicator(color = BrandOrange, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(10.dp))
        Text(label, fontSize = 13.sp, color = aiSubColor(isDark))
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
        AiSecondaryButton(text = "Retry", isDark = isDark, icon = Icons.Default.Refresh, onClick = onRetry)
    }
}
