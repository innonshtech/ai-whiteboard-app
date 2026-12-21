package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.presentation.canvas.boardFieldColors

/** The FAB's AI tool grid. Only the enabled tools are wired to a real feature; the rest show "Coming soon". */
@Composable
fun AiTeacherMenu(
    isDark: Boolean,
    onSelect: (AiToolKind) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val tools = remember { aiToolCatalog().sortedByDescending { it.enabled } }
    val filtered = remember(query, tools) {
        if (query.isBlank()) {
            tools
        } else {
            tools.filter { it.title.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true) }
        }
    }

    AiPanelSurface(isDark = isDark, modifier = modifier) {
        Column(modifier = Modifier.padding(18.dp)) {
            AiPanelHeader(
                title = "AI Teacher",
                subtitle = "${tools.size} tools · generate on the board",
                isDark = isDark,
                onBack = null,
                onClose = onDismiss,
                showSparkleIcon = true
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search AI tools…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF9CA3AF)) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = boardFieldColors(isDark),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier.heightIn(max = AiPanelMaxHeight).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                filtered.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { tool ->
                            AiToolCard(
                                tool = tool,
                                isDark = isDark,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelect(tool.kind) }
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        "No tools match “$query”",
                        fontSize = 13.sp,
                        color = aiSubColor(isDark),
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiToolCard(tool: AiToolInfo, isDark: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(aiCardBg(isDark))
            .then(if (tool.enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (tool.enabled) 1f else 0.55f)
            .padding(14.dp)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tool.color),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Icon(tool.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(tool.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = aiTitleColor(isDark))
        Spacer(Modifier.height(2.dp))
        Text(
            if (tool.enabled) tool.subtitle else "Coming soon",
            fontSize = 11.sp,
            color = if (tool.enabled) aiSubColor(isDark) else com.avitrisphare.whiteboard.core.theme.BrandOrange,
            fontWeight = if (tool.enabled) FontWeight.Normal else FontWeight.SemiBold
        )
    }
}
