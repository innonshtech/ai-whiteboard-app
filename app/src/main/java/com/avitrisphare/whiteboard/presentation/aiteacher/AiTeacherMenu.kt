package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The FAB's AI tool grid. Only the enabled tools are wired to a real feature; the rest show "Coming soon". */
@Composable
fun AiTeacherMenu(
    isDark: Boolean,
    onSelect: (AiToolKind) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var openingTool by remember { mutableStateOf<AiToolInfo?>(null) }
    val tools = remember { aiToolCatalog().sortedByDescending { it.enabled } }
    val filtered = remember(query, tools) {
        if (query.isBlank()) {
            tools
        } else {
            tools.filter { it.title.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true) }
        }
    }

    LaunchedEffect(openingTool) {
        val selected = openingTool ?: return@LaunchedEffect
        delay(450)
        onSelect(selected.kind)
    }

    AiPanelSurface(isDark = isDark, maxWidth = AiMenuWidth, modifier = modifier) {
        Column(modifier = Modifier.padding(22.dp)) {
            AiPanelHeader(
                title = if (openingTool != null) stringResource(R.string.ai_menu_understanding) else stringResource(R.string.ai_menu_prompt),
                subtitle = "",
                isDark = isDark,
                onBack = null,
                onClose = onDismiss,
                showSparkleIcon = true
            )
            Spacer(Modifier.height(16.dp))
            AiMenuSearchBar(
                query = query,
                onQueryChange = { if (openingTool == null) query = it },
                onSubmit = {
                    val top = filtered.firstOrNull { it.enabled }
                    if (top != null && openingTool == null) openingTool = top
                },
                isDark = isDark
            )
            Spacer(Modifier.height(16.dp))
            val pending = openingTool
            if (pending != null) {
                val pendingTitle = stringResource(pending.titleRes)
                val pendingSub = stringResource(pending.subtitleRes)
                AiLoadingState(
                    isDark = isDark,
                    label = stringResource(R.string.ai_menu_opening_tool, pendingTitle),
                    subtitle = stringResource(R.string.ai_menu_preparing, pendingSub.lowercase()),
                    tags = listOf(
                        pendingTitle to pending.color,
                        "AI Teacher" to AiAccent
                    )
                )
            } else {
                val isSearching = query.isNotBlank()
                Text(
                    text = if (isSearching) stringResource(R.string.ai_menu_best_matches) else stringResource(R.string.ai_menu_tools),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = aiSubColor(isDark)
                )
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSearching) {
                        filtered.forEachIndexed { index, tool ->
                            AiSearchMatchRow(
                                tool = tool,
                                isTopMatch = index == 0 && tool.enabled,
                                isDark = isDark,
                                onClick = { openingTool = tool }
                            )
                        }
                    } else {
                        filtered.chunked(3).forEach { rowTools ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowTools.forEach { tool ->
                                    AiToolCard(
                                        tool = tool,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        onClick = { openingTool = tool }
                                    )
                                }
                                repeat(3 - rowTools.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            stringResource(R.string.ai_menu_no_match, query),
                            fontSize = 13.sp,
                            color = aiSubColor(isDark),
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMenuSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    isDark: Boolean
) {
    var isFocused by remember { mutableStateOf(false) }
    val isActive = isFocused || query.isNotEmpty()
    val shape = RoundedCornerShape(12.dp)
    val bgColor = when {
        isDark -> Color(0xFF0F172A)
        isActive -> Color.White
        else -> Color(0xFFF5F6FA)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(
                if (isActive) {
                    Modifier.border(1.5.dp, aiGradientBrush(), shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isActive) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = aiSubColor(isDark),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    stringResource(R.string.ai_menu_search_hint),
                    fontSize = 13.5.sp,
                    color = aiSubColor(isDark)
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = aiTitleColor(isDark)
                ),
                cursorBrush = SolidColor(AiAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
    }
}

@Composable
private fun AiSearchMatchRow(
    tool: AiToolInfo,
    isTopMatch: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val cardBg = if (isDark) Color(0xFF0F172A) else Color.White
    val borderModifier = if (isTopMatch) {
        Modifier.border(1.2.dp, aiGradientBrush(), shape)
    } else {
        Modifier.border(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFECEEF4), shape)
    }
    val iconBg = tool.color.copy(alpha = if (isDark) 0.22f else 0.12f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .then(borderModifier)
            .then(if (tool.enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (tool.enabled) 1f else 0.55f)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(tool.icon, contentDescription = null, tint = tool.color, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(tool.titleRes),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = aiTitleColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (tool.enabled) stringResource(tool.subtitleRes) else stringResource(R.string.ai_coming_soon),
                fontSize = 12.sp,
                color = if (tool.enabled) aiSubColor(isDark) else AiAccent,
                fontWeight = if (tool.enabled) FontWeight.Normal else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        if (isTopMatch) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                AiGradientStart.copy(alpha = if (isDark) 0.25f else 0.12f),
                                AiGradientEnd.copy(alpha = if (isDark) 0.28f else 0.14f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.ai_open_enter),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFF9A8D4) else Color(0xFF9333EA)
                )
            }
        } else {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = aiSubColor(isDark),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AiToolCard(tool: AiToolInfo, isDark: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cardBg = if (isDark) Color(0xFF0F172A) else Color.White
    val borderColor = if (isDark) Color(0xFF334155) else Color(0xFFECEEF4)
    val iconBg = tool.color.copy(alpha = if (isDark) 0.22f else 0.12f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .then(if (tool.enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (tool.enabled) 1f else 0.55f)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(tool.icon, contentDescription = null, tint = tool.color, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(tool.titleRes),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = aiTitleColor(isDark),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (tool.enabled) stringResource(tool.subtitleRes) else stringResource(R.string.ai_coming_soon),
                fontSize = 11.5.sp,
                color = if (tool.enabled) aiSubColor(isDark) else AiAccent,
                fontWeight = if (tool.enabled) FontWeight.Normal else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
