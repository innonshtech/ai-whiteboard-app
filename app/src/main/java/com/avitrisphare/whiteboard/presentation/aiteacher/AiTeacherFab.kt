package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.avitrisphare.whiteboard.data.remote.UsageQuotaKind
import com.avitrisphare.whiteboard.presentation.common.UsageQuotaBlockedPanel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.avitrisphare.whiteboard.presentation.canvas.CanvasViewModel

private sealed class AiTeacherScreen {
    object Closed : AiTeacherScreen()
    object Menu : AiTeacherScreen()
    data class Picker(val tool: AiToolKind) : AiTeacherScreen()
    data class Tool(val tool: AiToolKind, val topic: AiTopicSelection) : AiTeacherScreen()
    /** Free-text AI canvas tools (Mind Map, Diagram, Worksheet) skip the Knowledge Base picker. */
    data class FreeTextTool(val tool: AiToolKind) : AiTeacherScreen()
}

private val FREE_TEXT_TOOLS = setOf(
    AiToolKind.MIND_MAP,
    AiToolKind.DIAGRAM,
    AiToolKind.WORKSHEET,
    AiToolKind.SUMMARIZER,
    AiToolKind.PPT_GENERATOR
)

/**
 * The AI Teacher entry point for the whiteboard: a bottom-right FAB that opens the tool
 * menu, the shared Standard->Medium->Subject->Book->Chapter->Topic picker, and whichever
 * result panel the teacher picked. Anchors to the bottom-right, above the bottom toolbar,
 * so it is reachable from the same corner the FAB sits in on a large touch panel.
 */
@Composable
fun AiTeacherEntryPoint(
    viewModel: CanvasViewModel,
    isDark: Boolean,
    isNavbarVisible: Boolean,
    worldViewportCenter: () -> Offset,
    onOpenFormulaSolver: () -> Unit = {},
    reopenMenuTrigger: Int = 0
) {
    var screen by remember { mutableStateOf<AiTeacherScreen>(AiTeacherScreen.Closed) }
    LaunchedEffect(reopenMenuTrigger) {
        if (reopenMenuTrigger > 0) {
            screen = AiTeacherScreen.Menu
        }
    }
    val usageWallet by viewModel.usageWallet.collectAsState()
    val bottomClearance = if (isNavbarVisible) 76.dp else 16.dp

    Box(modifier = Modifier.fillMaxSize().zIndex(50f)) {
        val current = screen
        if (current != AiTeacherScreen.Closed) {
            LaunchedEffect(current) { viewModel.refreshUsageWallet() }
        }
        if (current != AiTeacherScreen.Closed) {
            // Centered modal backdrop matching the AI Teacher overlay design
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { screen = AiTeacherScreen.Closed }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 32.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                if (usageWallet?.aiBlocked == true) {
                    UsageQuotaBlockedPanel(
                        kind = UsageQuotaKind.AI,
                        wallet = usageWallet,
                        isDark = isDark,
                        onRefresh = { viewModel.refreshUsageWallet() },
                        onDismiss = { screen = AiTeacherScreen.Closed },
                    )
                } else when (current) {
                    is AiTeacherScreen.Menu -> AiTeacherMenu(
                        isDark = isDark,
                        onSelect = { kind ->
                            if (kind == AiToolKind.FORMULA_SOLVER) {
                                screen = AiTeacherScreen.Closed
                                onOpenFormulaSolver()
                            } else {
                                screen = if (kind in FREE_TEXT_TOOLS) {
                                    AiTeacherScreen.FreeTextTool(kind)
                                } else {
                                    AiTeacherScreen.Picker(kind)
                                }
                            }
                        },
                        onDismiss = { screen = AiTeacherScreen.Closed }
                    )
                    is AiTeacherScreen.Picker -> AiTeacherPickerSheet(
                        viewModel = viewModel,
                        toolTitle = aiToolCatalog().first { it.kind == current.tool }.title,
                        isDark = isDark,
                        onDismiss = { screen = AiTeacherScreen.Closed },
                        onBack = { screen = AiTeacherScreen.Menu },
                        onTopicPicked = { topic -> screen = AiTeacherScreen.Tool(current.tool, topic) }
                    )
                    is AiTeacherScreen.Tool -> when (current.tool) {
                        AiToolKind.LESSON_PLANNER -> LessonPlannerPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            topic = current.topic,
                            worldPoint = worldViewportCenter,
                            onBack = { screen = AiTeacherScreen.Picker(current.tool) },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        AiToolKind.QUIZ_GENERATOR -> QuizGeneratorPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            topic = current.topic,
                            worldPoint = worldViewportCenter,
                            onBack = { screen = AiTeacherScreen.Picker(current.tool) },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        AiToolKind.EXPLAIN -> ExplainPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            topic = current.topic,
                            worldPoint = worldViewportCenter,
                            onBack = { screen = AiTeacherScreen.Picker(current.tool) },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        else -> Unit
                    }
                    is AiTeacherScreen.FreeTextTool -> when (current.tool) {
                        AiToolKind.MIND_MAP -> MindMapPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            worldPoint = worldViewportCenter,
                            onBack = { screen = AiTeacherScreen.Menu },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        AiToolKind.DIAGRAM -> DiagramPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            worldPoint = worldViewportCenter,
                            onBack = { screen = AiTeacherScreen.Menu },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        AiToolKind.WORKSHEET -> WorksheetPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            onBack = { screen = AiTeacherScreen.Menu },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        AiToolKind.SUMMARIZER -> SummarizerPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            worldPoint = worldViewportCenter,
                            onBack = { screen = AiTeacherScreen.Menu },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        AiToolKind.PPT_GENERATOR -> PptGeneratorPanel(
                            viewModel = viewModel,
                            isDark = isDark,
                            worldPoint = worldViewportCenter,
                            onBack = { screen = AiTeacherScreen.Menu },
                            onDismiss = { screen = AiTeacherScreen.Closed }
                        )
                        else -> Unit
                    }
                    AiTeacherScreen.Closed -> Unit
                }
                }
            }
        }

        AiTeacherFabButton(
            isOpen = current != AiTeacherScreen.Closed,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = bottomClearance, end = 16.dp),
            onClick = {
                if (current == AiTeacherScreen.Closed) {
                    viewModel.refreshUsageWallet()
                    screen = AiTeacherScreen.Menu
                } else {
                    screen = AiTeacherScreen.Closed
                }
            }
        )
    }
}

@Composable
private fun AiTeacherFabButton(isOpen: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AiGlowColor.copy(alpha = 0.42f),
                            AiGradientStart.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.maxDimension * 0.85f
                    ),
                    radius = size.maxDimension * 0.85f
                )
            }
            .size(56.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = AiGlowColor,
                spotColor = AiGlowColor
            )
            .clip(CircleShape)
            .background(aiGradientBrush())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isOpen) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close AI Teacher",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        } else {
            AiSparkleIcon(
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
