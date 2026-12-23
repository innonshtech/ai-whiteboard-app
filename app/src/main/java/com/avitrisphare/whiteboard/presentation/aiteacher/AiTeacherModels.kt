package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import com.avitrisphare.whiteboard.R
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** The 9 tools in the AI Teacher menu. LESSON_PLANNER, QUIZ_GENERATOR, EXPLAIN, MIND_MAP, DIAGRAM, WORKSHEET and FORMULA_SOLVER are wired up. */
enum class AiToolKind {
    LESSON_PLANNER,
    QUIZ_GENERATOR,
    PPT_GENERATOR,
    EXPLAIN,
    WORKSHEET,
    MIND_MAP,
    DIAGRAM,
    FORMULA_SOLVER,
    SUMMARIZER
}

data class AiToolInfo(
    val kind: AiToolKind,
    val title: String,
    val subtitle: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val color: Color,
    val enabled: Boolean
)

fun aiToolCatalog(): List<AiToolInfo> = listOf(
    AiToolInfo(AiToolKind.LESSON_PLANNER, "Lesson Planner", "Full structured plan", R.string.ai_tool_lesson_planner, R.string.ai_tool_lesson_planner_sub, Icons.Default.Description, Color(0xFFF26A1B), enabled = true),
    AiToolInfo(AiToolKind.QUIZ_GENERATOR, "Quiz Generator", "MCQ · T/F · HOTS", R.string.ai_tool_quiz_generator, R.string.ai_tool_quiz_generator_sub, Icons.Default.HelpOutline, Color(0xFF2563EB), enabled = true),
    AiToolInfo(AiToolKind.EXPLAIN, "Explain", "3 levels + examples", R.string.ai_tool_explain, R.string.ai_tool_explain_sub, Icons.Default.Lightbulb, Color(0xFF0D9488), enabled = true),
    AiToolInfo(AiToolKind.WORKSHEET, "Worksheet", "Paper + answer key", R.string.ai_tool_worksheet, R.string.ai_tool_worksheet_sub, Icons.Default.Assignment, Color(0xFF7C3AED), enabled = true),
    AiToolInfo(AiToolKind.MIND_MAP, "Mind Map", "Map · flow · timeline", R.string.ai_tool_mind_map, R.string.ai_tool_mind_map_sub, Icons.Default.Hub, Color(0xFFDB2777), enabled = true),
    AiToolInfo(AiToolKind.DIAGRAM, "Diagram", "Labeled editable SVG", R.string.ai_tool_diagram, R.string.ai_tool_diagram_sub, Icons.Default.AccountTree, Color(0xFF16A34A), enabled = true),
    AiToolInfo(AiToolKind.PPT_GENERATOR, "PPT Generator", "Slides + .pptx", R.string.ai_tool_ppt_generator, R.string.ai_tool_ppt_generator_sub, Icons.Default.Slideshow, Color(0xFFEF4444), enabled = false),
    AiToolInfo(AiToolKind.FORMULA_SOLVER, "Formula Solver", "Steps + graph", R.string.ai_tool_formula_solver, R.string.ai_tool_formula_solver_sub, Icons.Default.Functions, Color(0xFF4F46E5), enabled = true),
    AiToolInfo(AiToolKind.SUMMARIZER, "Summarizer", "Notes · cards · exam", R.string.ai_tool_summarizer, R.string.ai_tool_summarizer_sub, Icons.Default.Bookmark, Color(0xFFD97706), enabled = true)
)

/** The teacher's final pick from the shared cascading picker: everything a result panel needs. */
data class AiTopicSelection(
    val standardLabel: String,
    val grade: Int,
    val mediumLabel: String,
    val subjectLabel: String,
    val bookTitle: String,
    val chapterName: String,
    val topicId: String,
    val topicName: String
)
