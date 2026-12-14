package com.avitrisphare.whiteboard.presentation.aiteacher

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** The 11 tools in the AI Teacher menu. Only LESSON_PLANNER, QUIZ_GENERATOR and EXPLAIN are wired up. */
enum class AiToolKind {
    LESSON_PLANNER,
    QUIZ_GENERATOR,
    PPT_GENERATOR,
    EXPLAIN,
    WORKSHEET,
    MIND_MAP,
    DIAGRAM,
    FORMULA_SOLVER,
    SUMMARIZER,
    TRANSLATOR,
    VOICE_ASSISTANT
}

data class AiToolInfo(
    val kind: AiToolKind,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val enabled: Boolean
)

fun aiToolCatalog(): List<AiToolInfo> = listOf(
    AiToolInfo(AiToolKind.LESSON_PLANNER, "Lesson Planner", "Full structured plan", Icons.Default.Description, Color(0xFFF26A1B), enabled = true),
    AiToolInfo(AiToolKind.QUIZ_GENERATOR, "Quiz Generator", "MCQ · T/F · HOTS", Icons.Default.HelpOutline, Color(0xFF2563EB), enabled = true),
    AiToolInfo(AiToolKind.PPT_GENERATOR, "PPT Generator", "Slides + .pptx", Icons.Default.Slideshow, Color(0xFFEF4444), enabled = false),
    AiToolInfo(AiToolKind.EXPLAIN, "Explain", "3 levels + examples", Icons.Default.Lightbulb, Color(0xFF0D9488), enabled = true),
    AiToolInfo(AiToolKind.WORKSHEET, "Worksheet", "Paper + answer key", Icons.Default.Assignment, Color(0xFF7C3AED), enabled = false),
    AiToolInfo(AiToolKind.MIND_MAP, "Mind Map", "Map · flow · timeline", Icons.Default.Hub, Color(0xFFDB2777), enabled = false),
    AiToolInfo(AiToolKind.DIAGRAM, "Diagram", "Labeled editable SVG", Icons.Default.AccountTree, Color(0xFF16A34A), enabled = false),
    AiToolInfo(AiToolKind.FORMULA_SOLVER, "Formula Solver", "Steps + graph", Icons.Default.Functions, Color(0xFF4F46E5), enabled = false),
    AiToolInfo(AiToolKind.SUMMARIZER, "Summarizer", "Notes · cards · exam", Icons.Default.Bookmark, Color(0xFFD97706), enabled = false),
    AiToolInfo(AiToolKind.TRANSLATOR, "Translator", "10 Indian languages", Icons.Default.Language, Color(0xFF06B6D4), enabled = false),
    AiToolInfo(AiToolKind.VOICE_ASSISTANT, "Voice Assistant", "Say “Hey GYOASH”", Icons.Default.Mic, Color(0xFF2E2466), enabled = false)
)

/** The teacher's final pick from the shared cascading picker: everything a result panel needs. */
data class AiTopicSelection(
    val standardLabel: String,
    val grade: Int,
    val mediumLabel: String,
    val mediumCode: String,
    val subjectLabel: String,
    val bookTitle: String,
    val chapterName: String,
    val topicId: String,
    val topicName: String
)
