package com.avitrisphare.whiteboard.presentation.canvas

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.avitrisphare.whiteboard.presentation.common.TopToast
import com.avitrisphare.whiteboard.presentation.common.TopToast as Toast
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.avitrisphare.whiteboard.BuildConfig
import com.avitrisphare.whiteboard.data.livekit.LiveKitTokenProvider
import com.avitrisphare.whiteboard.data.livekit.LiveKitWhiteboardManager
import com.avitrisphare.whiteboard.data.livekit.WebApiLiveKitTokenProvider
import com.avitrisphare.whiteboard.data.livekit.model.ClearPagePayload
import com.avitrisphare.whiteboard.data.livekit.model.CommitStrokePayload
import com.avitrisphare.whiteboard.data.livekit.model.EraseStrokesPayload
import com.avitrisphare.whiteboard.data.livekit.model.InitSyncPayload
import com.avitrisphare.whiteboard.data.livekit.model.PageNavPayload
import com.avitrisphare.whiteboard.data.livekit.model.WhiteboardEnvelope
import okhttp3.OkHttpClient
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID
import com.avitrisphare.whiteboard.data.local.StrokeDto
import com.avitrisphare.whiteboard.data.local.toDomain
import com.avitrisphare.whiteboard.data.local.toDto
import com.avitrisphare.whiteboard.domain.model.CanvasBackground
import com.avitrisphare.whiteboard.domain.model.withGraphPaperToggled
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import com.avitrisphare.whiteboard.domain.model.TextStrokeConfig
import com.avitrisphare.whiteboard.data.remote.AiCanvasApi
import com.avitrisphare.whiteboard.data.remote.AiChapter
import com.avitrisphare.whiteboard.data.remote.AiWorksheetQuestionType
import com.avitrisphare.whiteboard.data.remote.AiWorksheetResult
import com.avitrisphare.whiteboard.data.remote.AiDiagramResult
import com.avitrisphare.whiteboard.data.remote.AiTeacherApi
import com.avitrisphare.whiteboard.data.remote.AiBook
import com.avitrisphare.whiteboard.data.remote.AiExplanation
import com.avitrisphare.whiteboard.data.remote.AiLessonPlan
import com.avitrisphare.whiteboard.data.remote.AiMedium
import com.avitrisphare.whiteboard.data.remote.AiMindMapNode
import com.avitrisphare.whiteboard.data.remote.AiMindMapResult
import com.avitrisphare.whiteboard.data.remote.AiMindMapType
import com.avitrisphare.whiteboard.data.remote.AiQuiz
import com.avitrisphare.whiteboard.data.remote.AiQuizQuestion
import com.avitrisphare.whiteboard.data.remote.AiStandard
import com.avitrisphare.whiteboard.data.remote.AiSubject
import com.avitrisphare.whiteboard.data.remote.AiSummarizerApi
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.FormulaSolveResult
import com.avitrisphare.whiteboard.data.remote.FormulaSolverApi
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.SchoolUsageWallet
import com.avitrisphare.whiteboard.data.remote.isAiQuotaExceeded
import com.avitrisphare.whiteboard.data.remote.PptGenerationResult
import com.avitrisphare.whiteboard.data.remote.PptGeneratorApi
import com.avitrisphare.whiteboard.data.remote.PptStyle
import com.avitrisphare.whiteboard.data.remote.SummarizerResult
import com.avitrisphare.whiteboard.domain.model.isPlacedMedia
import com.avitrisphare.whiteboard.domain.repository.NoteRepository
import com.avitrisphare.whiteboard.presentation.canvas.export.ExportDestination
import com.avitrisphare.whiteboard.presentation.canvas.export.ExportFormat
import com.avitrisphare.whiteboard.presentation.canvas.export.ExportResult
import com.avitrisphare.whiteboard.presentation.canvas.export.WhiteboardExportManager
import com.avitrisphare.whiteboard.presentation.canvas.utility.PeriodicTableData
import com.avitrisphare.whiteboard.presentation.entry.PanelSessionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import javax.inject.Inject

enum class WhiteboardTool(val label: String, val shortcut: String) {
    LOCK("Lock", ""),
    HAND("Hand", "H"),
    SELECT("Selection", "V"),
    SHAPE("Shape", "S"),
    RECTANGLE("Rectangle", "R"),
    DIAMOND("Diamond", "D"),
    CIRCLE("Circle", "O"),
    ARROW("Arrow", "A"),
    LINE("Line", "L"),
    PEN("Pen", "P"),
    MATH_PEN("Math", "M"),
    PENCIL("Pencil", ""),
    MARKER("Marker", ""),
    HIGHLIGHTER("Highlighter", ""),
    BRUSH("Brush", ""),
    TEXT("Text", "T"),
    STICKY_NOTE("Sticky Note", "N"),
    ERASER("Eraser", "E"),
    FRAME("Frame tool", "F"),
    RULER("Ruler", "U"),
    COMPASS("Compass", ""),
    PROTRACTOR("Protractor", ""),
    SET_SQUARE("Set Square", ""),
    LASER("Laser pointer", "K"),
    SNIP("Snip", "X"),
    BUCKET_FILL("Bucket fill", "B"),
    LASSO("Lasso selection", ""),
    SPOTLIGHT("Spotlight", ""),
    SHADE("Screen shade", ""),
    MAGNIFIER("Magnifier", ""),
    TRIANGLE("Triangle", ""),
    STAR("Star", ""),
    ELLIPSE("Ellipse", ""),
    SQUARE("Square", ""),
    HEXAGON("Hexagon", ""),
    ROUND_RECT("Rounded rect", ""),
    FLOWCHART("Flowchart", ""),
    MIND_MAP("Mind map", ""),
    CUBE("Cube", ""),
    CYLINDER("Cylinder", ""),
    CONE("Cone", ""),
    PYRAMID("Pyramid", ""),
    EMOJI("Emoji", ""),
    STICKER("Sticker", "")
}

enum class EraserMode {
    /** Removes ink inside a circle, splitting the rest of the stroke. */
    STANDARD,
    /** Removes every stroke or object the circle touches. */
    SMART
}

const val TOOLBAR_ORDER_KEY = "toolbar_tool_order_v4"
const val TOOLBAR_HIDDEN_KEY = "toolbar_hidden_tools_v4"
const val NAVBAR_POSITION_KEY = "navbar_position"

enum class NavbarPosition {
    BOTTOM,
    LEFT
}

val DEFAULT_TOOLBAR_TOOLS: List<String> = listOf(
    "select",
    "pen",
    "flowchart",
    "shapes",
    "eraser",
    "laser",
    "geometry",
    "models",
    "tools",
    "clear",
    "save"
)

val ALL_CUSTOMIZABLE_TOOLS: List<String> = listOf(
    "select",
    "pen",
    "flowchart",
    "shapes",
    "eraser",
    "laser",
    "geometry",
    "models",
    "tools",
    "clear",
    "save",
    "undo",
    "redo",
    "curtain",
    "stickers",
    "text",
    "image",
    "background"
)

data class LaserPoint(
    val point: Offset,
    val timestampMs: Long = android.os.SystemClock.uptimeMillis()
)

data class CanvasState(
    val strokes: List<Stroke> = emptyList(),
    val currentStroke: Stroke? = null,
    val selectedColor: Int = 0xFF1B1F2A.toInt(),
    val fillColor: Int = 0,
    val strokeWidth: Float = 4f,
    val currentTool: WhiteboardTool = WhiteboardTool.SELECT,
    val inkTool: WhiteboardTool = WhiteboardTool.PEN,
    val isToolLocked: Boolean = false,
    val isDrawToShapeEnabled: Boolean = false,
    val isMultiTouchEnabled: Boolean = true,
    val smartWriteEnabled: Boolean = false,
    val smartWriteLanguageTag: String = "en",
    val smartWriteIntervalMs: Long = 500L,
    val smartWriteOffer: SmartWriteOffer? = null,
    val smartWriteBusy: Boolean = false,
    val equationBusy: Boolean = false,
    val extractTextBusy: Boolean = false,
    val isPdfOcrActive: Boolean = false,
    val pdfOcrCurrentPage: Int = 0,
    val pdfOcrTotalPages: Int = 0,
    val pdfOcrDocument: PdfOcrDocument? = null,
    val showPdfSearchPanel: Boolean = false,
    val pdfSearchQuery: String = "",
    val formulaSolution: FormulaSolution? = null,
    val smartWriteWarning: String? = null,
    val editingTextId: String? = null,
    val laserPoints: List<Offset> = emptyList(),
    val selectedStrokeIds: Set<String> = emptySet(),
    val isEraser: Boolean = false,
    val eraserMode: EraserMode = EraserMode.STANDARD,
    val eraserSize: Float = 28f,
    val isHighlighter: Boolean = false,
    val isShapeMode: Boolean = false,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val noteId: String = "",
    val noteTitle: String = "Untitled",
    val noteSubtitle: String = "",
    val isLoading: Boolean = false,
    val canvasBackground: CanvasBackground = CanvasBackground.DOTTED,
    val showGrid: Boolean = false,
    val isDarkCanvas: Boolean = false,
    val isDarkTheme: Boolean = false,
    val pageIndex: Int = 0,
    val pageCount: Int = 1,
    val document: BoardDocument? = null,
    val splitCount: Int = 1,
    val splitWeights: List<Float> = emptyList(),
    val splitPanes: List<CanvasPane> = emptyList(),
    val splitActive: Int = 0,
    val paneRequest: String? = null,
    val pagePreviews: List<List<Stroke>> = listOf(emptyList()),
    val contentJson: String = "",
    val isLiveCollabActive: Boolean = false,
    val collabRoomId: String = "",
    val userName: String = "Swift Penguin",
    val connectedCollaborators: List<String> = emptyList(),
    val errorMessage: String? = null,
    val secondaryColor: Int = 0xFF3B82F6.toInt(),
    val secondaryStrokeWidth: Float = 12f,
    val secondaryInkTool: WhiteboardTool = WhiteboardTool.PEN,
    val useSecondaryPenColor: Boolean = false,
    val inkSampleGapMm: Float = DEFAULT_INK_SAMPLE_GAP_MM,
    val palmEraserEnabled: Boolean = false,
    val restrictEraserToSelection: Boolean = false,
    val pageTitles: List<String> = listOf("Page 1"),
    val pageBackgroundKeys: List<String> = listOf(CanvasBackground.DOTTED.key),
    val pageCustomBackgroundUris: List<String> = listOf(""),
    val customBackgroundColor: Int? = null,
    val pageCustomBackgroundColors: List<Int?> = listOf(null),
    val documentFrameX: Float = 0f,
    val documentFrameY: Float = 0f,
    val documentFrameScale: Float = 1f,
    val saveToast: String? = null,
    val toolbarToolOrder: List<String> = DEFAULT_TOOLBAR_TOOLS,
    val hiddenToolbarTools: Set<String> = emptySet(),
    val navbarPosition: NavbarPosition = NavbarPosition.BOTTOM,
    val showCloseSplitDialog: Boolean = false,
    val pageEpoch: Long = 0L,
    val mathTools: List<PlacedMathTool> = emptyList(),
    val uiLocaleTag: String = "en",
    val panelIdForHelp: String = "",
    val licenseStateForHelp: String = "",
    val hasStrokeClipboard: Boolean = false,
    val flowchartToolActive: Boolean = false,
    val mindMapCenterId: String? = null,
    val activeShapeType: StrokeType = StrokeType.RECTANGLE,
    val shapeOpacity: Float = 1f,
    val shapeCornerRadius: Float = 24f,
    val showShapeDimensions: Boolean = false,
    val shapeStyleMode: ShapeStyleMode = ShapeStyleMode.BORDER,
    val shapeBorderColor: Int = 0xFF1B1F2A.toInt(),
    val shapeFillColor: Int = 0,
    val activePoll: com.avitrisphare.whiteboard.data.livekit.model.PollData? = null,
    val showPollDialog: Boolean = false,
    val showPollResults: Boolean = false,
    val raisedHandsQueue: List<com.avitrisphare.whiteboard.data.livekit.model.RaisedHandStudent> = emptyList(),
    val showRaisedHandsPane: Boolean = false,
    val showLivePanel: Boolean = false,
    val liveComments: List<com.avitrisphare.whiteboard.data.livekit.model.LiveCommentPayload> = emptyList(),
    val showLiveComments: Boolean = false,
    val unreadCommentsCount: Int = 0,
    val joinedStudents: List<com.avitrisphare.whiteboard.data.livekit.model.StudentParticipant> = emptyList(),
    val showStudentsPane: Boolean = false,
    val raiseHandCenterPopup: com.avitrisphare.whiteboard.data.livekit.model.RaisedHandStudent? = null,
    val availableLiveClasses: List<com.avitrisphare.whiteboard.data.remote.LiveClassTarget> = emptyList(),
    val selectedLiveClass: com.avitrisphare.whiteboard.data.remote.LiveClassTarget? = null,
    val isMicEnabled: Boolean = false
)

fun CanvasState.boardImages(): List<Stroke> {
    val paneImages = if (splitCount > 1) {
        splitPanes.getOrNull(splitActive)?.strokes.orEmpty().filter { stroke ->
            stroke.strokeType == StrokeType.IMAGE && stroke.imageUri.isNotBlank()
        }
    } else {
        emptyList()
    }
    if (paneImages.isNotEmpty()) return paneImages
    return strokes.filter { it.strokeType == StrokeType.IMAGE && it.imageUri.isNotBlank() }
}

val WRITING_TOOLS = setOf(
    WhiteboardTool.PEN,
    WhiteboardTool.MATH_PEN,
    WhiteboardTool.PENCIL,
    WhiteboardTool.MARKER,
    WhiteboardTool.HIGHLIGHTER,
    WhiteboardTool.BRUSH
)

val PEN_PANEL_TOOLS = setOf(
    WhiteboardTool.PEN,
    WhiteboardTool.MATH_PEN,
    WhiteboardTool.PENCIL,
    WhiteboardTool.MARKER,
    WhiteboardTool.HIGHLIGHTER,
    WhiteboardTool.BRUSH,
    WhiteboardTool.LASSO
)

fun WhiteboardTool.toStrokeType(): StrokeType = when (this) {
    WhiteboardTool.PENCIL -> StrokeType.PENCIL
    WhiteboardTool.MARKER -> StrokeType.MARKER
    WhiteboardTool.HIGHLIGHTER -> StrokeType.HIGHLIGHTER
    WhiteboardTool.BRUSH -> StrokeType.BRUSH
    WhiteboardTool.MATH_PEN -> StrokeType.PEN
    else -> StrokeType.PEN
}

fun WhiteboardTool.defaultStrokeWidth(): Float = when (this) {
    WhiteboardTool.PENCIL -> 8f
    WhiteboardTool.MARKER -> 18f
    WhiteboardTool.HIGHLIGHTER -> 28f
    WhiteboardTool.BRUSH -> 12f
    WhiteboardTool.MATH_PEN -> 4f
    else -> 4f
}

val INK_PRESETS = listOf(
    0xFF1B1F2A, 0xFF4B5563, 0xFF9CA3AF, 0xFFFFFFFF,
    0xFFEF4444, 0xFFF97316, 0xFFF59E0B, 0xFFEAB308,
    0xFF84CC16, 0xFF22C55E, 0xFF10B981, 0xFF14B8A6,
    0xFF06B6D4, 0xFF0EA5E9, 0xFF3B82F6, 0xFF6366F1,
    0xFF8B5CF6, 0xFFA855F7, 0xFFD946EF, 0xFFEC4899,
    0xFFF43F5E, 0xFF7C2D12, 0xFF14532D, 0xFF1E3A8A
).map { it.toInt() }

val PEN_COLORS = listOf(
    0xFF1B1F2A.toInt(), // Ink
    0xFFFFFFFF.toInt(), // White
    0xFF3ECF8E.toInt(), // Brand Green
    0xFFFF6B6B.toInt(), // Red
    0xFF4ECDC4.toInt(), // Teal
    0xFFFFE66D.toInt(), // Yellow
    0xFF95E1D0.toInt(), // Mint
    0xFFF38181.toInt(), // Coral
    0xFFAA96DA.toInt() // Lavender
)

val STICKY_COLORS = listOf(
    0xFFFFF9C4.toInt(), // Soft Yellow
    0xFFFFCCBC.toInt(), // Soft Coral
    0xFFC8E6C9.toInt(), // Soft Mint
    0xFFE1BEE7.toInt(), // Soft Lavender
    0xFFB3E5FC.toInt()  // Soft Sky Blue
)

private const val SHAPE_PREFS = "whiteboard_settings"
private const val SHAPE_RECOGNITION_KEY = "shape_recognition"
private const val SMART_WRITE_KEY = "smart_write"
private const val SMART_WRITE_LANG_KEY = "smart_write_lang"
private const val SMART_WRITE_INTERVAL_KEY = "smart_write_interval"

object PendingDoubtBoardPayload {
    data class Payload(val chapter: String, val question: String, val attachmentUrl: String?)

    @Volatile
    private var current: Payload? = null

    fun set(chapter: String, question: String, attachmentUrl: String?) {
        current = Payload(chapter, question, attachmentUrl)
    }

    fun consume(): Payload? {
        val item = current
        current = null
        return item
    }
}

@HiltViewModel
class CanvasViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val noteRepository: NoteRepository,
    private val panelApi: PanelApi,
    private val aiTeacherApi: AiTeacherApi,
    private val aiCanvasApi: AiCanvasApi,
    private val formulaSolverApi: FormulaSolverApi,
    private val pptGeneratorApi: PptGeneratorApi,
    private val aiSummarizerApi: AiSummarizerApi,
    val liveKitManager: LiveKitWhiteboardManager = LiveKitWhiteboardManager(context),
    val liveKitTokenProvider: LiveKitTokenProvider = WebApiLiveKitTokenProvider(
        client = OkHttpClient(),
        sessionStore = PanelSessionStore(context),
        baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')
    )
) : ViewModel() {

    private var liveKitSyncJob: Job? = null
    private var studentJoinedJob: Job? = null

    private val _state = MutableStateFlow(CanvasState())
    val state: StateFlow<CanvasState> = _state.asStateFlow()
    private val _pageBitmap = MutableStateFlow<Bitmap?>(null)
    val pageBitmap: StateFlow<Bitmap?> = _pageBitmap.asStateFlow()

    private val _laserTrail = MutableStateFlow<List<LaserPoint>>(emptyList())
    val laserTrail: StateFlow<List<LaserPoint>> = _laserTrail.asStateFlow()

    private val _isLaserDown = MutableStateFlow(false)
    val isLaserDown: StateFlow<Boolean> = _isLaserDown.asStateFlow()

    private val _laserHead = MutableStateFlow<Offset?>(null)
    val laserHead: StateFlow<Offset?> = _laserHead.asStateFlow()

    private val _snipMode = MutableStateFlow(SnipMode.RECTANGLE)
    val snipMode: StateFlow<SnipMode> = _snipMode.asStateFlow()

    private val _snipClipboard = MutableStateFlow<SnipResult?>(null)
    val snipClipboard: StateFlow<SnipResult?> = _snipClipboard.asStateFlow()

    private val _usageWallet = MutableStateFlow<SchoolUsageWallet?>(null)
    val usageWallet: StateFlow<SchoolUsageWallet?> = _usageWallet.asStateFlow()

    sealed interface CanvasUndoEntry {
        data class StrokeState(val strokes: List<Stroke>, val mathTools: List<PlacedMathTool> = emptyList()) : CanvasUndoEntry
        data class DeletedPage(
            val index: Int,
            val strokes: List<Stroke>,
            val title: String,
            val backgroundKey: String,
            val customBackgroundUri: String,
            val previousActivePage: Int
        ) : CanvasUndoEntry
    }

    private val undoActionStack = mutableListOf<CanvasUndoEntry>()
    private val redoActionStack = mutableListOf<CanvasUndoEntry>()
    private val undoStack = mutableListOf<List<Stroke>>()
    private val redoStack = mutableListOf<List<Stroke>>()
    private val gson = Gson()
    private val MAX_UNDO = 50
    private val MAX_PAGES = 50
    private var saveJob: Job? = null
    private var autoSaveJob: Job? = null
    private var laserJob: Job? = null
    private var smartJob: Job? = null
    private var textEditUndoCaptured = false
    private val handwritingReader by lazy { HandwritingReader(context) }
    private val imageTextExtractor by lazy { ImageTextExtractor() }
    private val pages = mutableListOf<List<Stroke>>(emptyList())
    private var activePage = 0
    private var selectionUndoCaptured = false
    private var plainPages: List<List<Stroke>>? = null
    private val renderedPages = java.util.Collections.synchronizedMap(HashMap<Int, Bitmap>())
    private var activeDocumentSession: DocumentSession? = null
    private var renderJob: Job? = null
    private var pdfOcrJob: Job? = null
    private var viewportWidth = 0f
    private var viewportHeight = 0f
    var targetMindmapBoxId: String? = null
    private val paneUndo = Array(6) { ArrayDeque<List<Stroke>>() }
    private val paneRedo = Array(6) { ArrayDeque<List<Stroke>>() }
    private val toolWidths = mutableMapOf(
        WhiteboardTool.PEN to 4f,
        WhiteboardTool.MATH_PEN to 4f,
        WhiteboardTool.PENCIL to 8f,
        WhiteboardTool.MARKER to 18f,
        WhiteboardTool.HIGHLIGHTER to 28f,
        WhiteboardTool.BRUSH to 12f
    )
    private val pageTitles = mutableListOf("Page 1")
    private val pageBackgroundKeys = mutableListOf(CanvasBackground.DOTTED.key)
    private val pageCustomBackgroundUris = mutableListOf("")
    private val pageCustomBackgroundColors = mutableListOf<Int?>()
    private val pageMathTools = mutableListOf<List<PlacedMathTool>>(emptyList())
    private var strokeClipboard: List<Stroke> = emptyList()
    private var strokeClipboardSourcePage: Int = -1
    private var pdfOcrCancelled = false

    init {
        val prefs = context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(SHAPE_RECOGNITION_KEY, false)
        val interval = prefs.getLong(SMART_WRITE_INTERVAL_KEY, 500L).let { if (it < 400L) 500L else it }
        val savedOrderStr = prefs.getString(TOOLBAR_ORDER_KEY, null)
        val savedOrder = if (!savedOrderStr.isNullOrBlank()) {
            val list = savedOrderStr.split(",").filter { it.isNotBlank() && it != "color_swap" && it != "smart_write" && it != "shape_rec" && it != "snip" && it in ALL_CUSTOMIZABLE_TOOLS }
            val withModels = if ("models" in list) {
                list
            } else {
                val geometryIndex = list.indexOf("geometry")
                if (geometryIndex >= 0) {
                    list.toMutableList().apply { add(geometryIndex + 1, "models") }
                } else {
                    list + "models"
                }
            }
            val missing = DEFAULT_TOOLBAR_TOOLS.filter { it !in withModels }
            val sanitized = withModels + missing
            if (
                "models" !in list ||
                savedOrderStr.contains("color_swap") ||
                savedOrderStr.contains("smart_write") ||
                savedOrderStr.contains("shape_rec") ||
                savedOrderStr.contains("snip")
            ) {
                prefs.edit().putString(TOOLBAR_ORDER_KEY, sanitized.joinToString(",")).apply()
            }
            sanitized
        } else {
            DEFAULT_TOOLBAR_TOOLS
        }
        val savedHidden = (prefs.getStringSet(TOOLBAR_HIDDEN_KEY, emptySet()) ?: emptySet()) - "snip"
        val savedNavbarPos = prefs.getString(NAVBAR_POSITION_KEY, NavbarPosition.BOTTOM.name)
        val navbarPos = NavbarPosition.entries.firstOrNull { it.name == savedNavbarPos } ?: NavbarPosition.BOTTOM
        _state.update {
            it.copy(
                isDrawToShapeEnabled = enabled,
                smartWriteEnabled = prefs.getBoolean(SMART_WRITE_KEY, false),
                smartWriteLanguageTag = prefs.getString(SMART_WRITE_LANG_KEY, "en") ?: "en",
                smartWriteIntervalMs = interval,
                toolbarToolOrder = savedOrder,
                hiddenToolbarTools = savedHidden,
                navbarPosition = navbarPos
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            handwritingReader.prefetch(SmartWriteLanguage("en", "English", SmartWriteScript.LATIN))
            PeriodicTableData.elements
        }
    }

    fun setTool(tool: WhiteboardTool) {
        if (tool != WhiteboardTool.LASER) {
            clearLaser()
        }
        if (tool == WhiteboardTool.LOCK) {
            _state.update { it.copy(isToolLocked = !it.isToolLocked) }
            return
        }
        val resolved = if (tool == WhiteboardTool.MATH_PEN) WhiteboardTool.PEN else tool
        val width = toolWidths[resolved]
        smartJob?.cancel()
        if (_state.value.inkTool == WhiteboardTool.MATH_PEN) {
            mathPenJob?.cancel()
            mathPenSessionStrokeIds.clear()
        }
        _state.update {
            val panes = if (it.splitCount > 1) {
                it.splitPanes.mapIndexed { index, pane ->
                    if (index == it.splitActive) pane.copy(tool = resolved) else pane
                }
            } else {
                it.splitPanes
            }
            it.copy(
                currentTool = resolved,
                inkTool = if (resolved in PEN_PANEL_TOOLS) resolved else it.inkTool,
                strokeWidth = width ?: it.strokeWidth,
                isEraser = resolved == WhiteboardTool.ERASER,
                isHighlighter = resolved == WhiteboardTool.HIGHLIGHTER,
                isShapeMode = resolved in listOf(
                    WhiteboardTool.RECTANGLE,
                    WhiteboardTool.DIAMOND,
                    WhiteboardTool.CIRCLE,
                    WhiteboardTool.ARROW,
                    WhiteboardTool.LINE,
                    WhiteboardTool.FRAME,
                    WhiteboardTool.TRIANGLE,
                    WhiteboardTool.STAR,
                    WhiteboardTool.ELLIPSE,
                    WhiteboardTool.SQUARE,
                    WhiteboardTool.HEXAGON,
                    WhiteboardTool.ROUND_RECT,
                    WhiteboardTool.CUBE,
                    WhiteboardTool.CYLINDER,
                    WhiteboardTool.CONE,
                    WhiteboardTool.PYRAMID
                ),
                splitPanes = panes,
                smartWriteOffer = null
            )
        }
    }

    fun setShapeType(type: StrokeType) {
        _state.update {
            it.copy(
                activeShapeType = type,
                currentTool = WhiteboardTool.SHAPE,
                isShapeMode = true
            )
        }
    }

    fun setShapeOpacity(opacity: Float) {
        _state.update { it.copy(shapeOpacity = opacity.coerceIn(0.05f, 1f)) }
    }

    fun setShapeCornerRadius(radius: Float) {
        _state.update { it.copy(shapeCornerRadius = radius.coerceIn(0f, 120f)) }
    }

    fun toggleShapeDimensions() {
        val next = !_state.value.showShapeDimensions
        _state.update { s ->
            val updatedStrokes = if (s.selectedStrokeIds.isNotEmpty()) {
                s.strokes.map { st ->
                    if (st.id in s.selectedStrokeIds) {
                        st.copy(showDimensions = next)
                    } else st
                }
            } else s.strokes
            s.copy(showShapeDimensions = next, strokes = updatedStrokes)
        }
        if (_state.value.selectedStrokeIds.isNotEmpty()) {
            saveToUndoStack()
            scheduleSave()
        }
    }

    fun toggleSelectedStrokesDimensions() {
        val selectedIds = _state.value.selectedStrokeIds
        if (selectedIds.isEmpty()) return
        val anyActive = _state.value.strokes.any { it.id in selectedIds && it.showDimensions }
        val next = !anyActive
        _state.update { s ->
            val updated = s.strokes.map { st ->
                if (st.id in selectedIds) st.copy(showDimensions = next) else st
            }
            s.copy(strokes = updated)
        }
        saveToUndoStack()
        scheduleSave()
    }

    fun setShapeStyleMode(mode: ShapeStyleMode) {
        _state.update { it.copy(shapeStyleMode = mode) }
    }

    fun setShapeColor(color: Int) {
        _state.update {
            if (it.shapeStyleMode == ShapeStyleMode.BORDER) {
                it.copy(shapeBorderColor = color, selectedColor = color)
            } else {
                it.copy(shapeFillColor = color, fillColor = color)
            }
        }
    }

    fun setSplit(count: Int) {
        if (count !in setOf(2, 3, 4, 6)) return
        val current = _state.value
        val existing = current.splitPanes
        val panes = List(count) { index ->
            existing.getOrNull(index) ?: CanvasPane(
                id = index,
                strokes = if (index == 0 && existing.isEmpty()) current.strokes else emptyList(),
                tool = if (index == 0) current.currentTool else WhiteboardTool.PEN,
                color = if (index == 0) current.selectedColor else 0xFF1B1F2A.toInt(),
                strokeWidth = if (index == 0) current.strokeWidth else 4f
            )
        }
        val targetActive = current.splitActive.coerceIn(0, count - 1)
        val activePane = panes[targetActive]
        paneUndo.forEach { it.clear() }
        paneRedo.forEach { it.clear() }
        _state.update {
            it.copy(
                splitCount = count,
                splitWeights = defaultWeights(count),
                splitPanes = panes,
                splitActive = targetActive,
                currentTool = activePane.tool,
                selectedColor = activePane.color,
                strokeWidth = activePane.strokeWidth,
                canUndo = false,
                canRedo = false
            )
        }
        scheduleSave()
    }

    fun requestCloseSplit(paneIndex: Int? = null) {
        if (_state.value.splitCount <= 1) return
        val target = (paneIndex ?: _state.value.splitActive).coerceIn(0, (_state.value.splitPanes.size - 1).coerceAtLeast(0))
        _state.update { it.copy(showCloseSplitDialog = true, splitActive = target) }
    }

    fun dismissCloseSplitDialog() {
        _state.update { it.copy(showCloseSplitDialog = false) }
    }

    fun closeSplit(keepPaneIndex: Int? = null) {
        val current = _state.value
        if (current.splitPanes.isEmpty()) {
            _state.update { it.copy(showCloseSplitDialog = false, splitCount = 1) }
            return
        }
        val targetIndex = (keepPaneIndex ?: current.splitActive).coerceIn(0, current.splitPanes.lastIndex)
        val strokesToKeep: List<Stroke> = if (keepPaneIndex == -1) {
            current.splitPanes.flatMap { it.strokes }
        } else {
            val kept = current.splitPanes.getOrNull(targetIndex)
            kept?.strokes ?: current.strokes
        }
        val keptPane = current.splitPanes.getOrNull(targetIndex)
        val freshStrokes = ArrayList(strokesToKeep)
        if (pages.isEmpty()) pages.add(emptyList())
        if (activePage !in pages.indices) activePage = 0
        pages[activePage] = freshStrokes

        paneUndo.forEach { it.clear() }
        paneRedo.forEach { it.clear() }
        undoActionStack.clear()
        redoActionStack.clear()
        if (freshStrokes.isNotEmpty()) {
            undoActionStack.add(CanvasUndoEntry.StrokeState(emptyList()))
        }
        _state.update {
            it.copy(
                strokes = freshStrokes,
                pagePreviews = pages.toList(),
                splitCount = 1,
                splitWeights = emptyList(),
                splitPanes = emptyList(),
                splitActive = 0,
                scale = 1f,
                offsetX = 0f,
                offsetY = 0f,
                currentTool = keptPane?.tool ?: it.currentTool,
                selectedColor = keptPane?.color ?: it.selectedColor,
                strokeWidth = keptPane?.strokeWidth ?: it.strokeWidth,
                paneRequest = null,
                showCloseSplitDialog = false,
                canUndo = undoActionStack.isNotEmpty(),
                canRedo = false
            )
        }
        scheduleSave()
    }

    fun focusPane(index: Int) {
        val pane = _state.value.splitPanes.getOrNull(index) ?: return
        if (_state.value.splitActive == index &&
            _state.value.currentTool == pane.tool &&
            _state.value.selectedColor == pane.color &&
            _state.value.strokeWidth == pane.strokeWidth
        ) return
        _state.update {
            it.copy(
                splitActive = index,
                currentTool = pane.tool,
                selectedColor = pane.color,
                strokeWidth = pane.strokeWidth,
                canUndo = paneUndo[index].isNotEmpty(),
                canRedo = paneRedo[index].isNotEmpty(),
                isEraser = pane.tool == WhiteboardTool.ERASER,
                isHighlighter = pane.tool == WhiteboardTool.HIGHLIGHTER
            )
        }
    }

    fun beginPaneEdit(index: Int) {
        val strokes = _state.value.splitPanes.getOrNull(index)?.strokes ?: return
        paneUndo[index].addLast(strokes)
        if (paneUndo[index].size > 40) paneUndo[index].removeAt(0)
        paneRedo[index].clear()
        val active = _state.value.splitActive
        _state.update {
            it.copy(
                canUndo = if (index == active) true else paneUndo[active].isNotEmpty(),
                canRedo = if (index == active) false else paneRedo[active].isNotEmpty()
            )
        }
    }

    fun cancelPaneEdit(index: Int) {
        if (index !in paneUndo.indices) return
        paneUndo[index].removeLastOrNull()
        val active = _state.value.splitActive
        _state.update {
            it.copy(
                canUndo = paneUndo[active].isNotEmpty(),
                canRedo = paneRedo[active].isNotEmpty()
            )
        }
    }

    fun setPaneStrokes(index: Int, strokes: List<Stroke>) {
        _state.update { state ->
            if (index !in state.splitPanes.indices) return@update state
            val active = state.splitActive.coerceIn(0, 5)
            state.copy(
                splitPanes = replacePaneStrokes(state.splitPanes, index, strokes),
                canUndo = paneUndo[active].isNotEmpty(),
                canRedo = paneRedo[active].isNotEmpty()
            )
        }
        scheduleSave()
    }

    fun resizeSplit(weights: List<Float>) {
        _state.update { it.copy(splitWeights = weights) }
        scheduleSave()
    }

    fun setPaneKind(index: Int, kind: PaneKind) {
        _state.update { state ->
            if (index !in state.splitPanes.indices) return@update state
            state.copy(
                splitPanes = state.splitPanes.mapIndexed { paneIndex, pane ->
                    if (paneIndex == index) pane.copy(kind = kind) else pane
                }
            )
        }
        scheduleSave()
    }

    fun requestPanePick(index: Int, kind: PaneKind) {
        _state.update { it.copy(paneRequest = "${kind.name}:$index", splitActive = index) }
    }

    fun clearPaneRequest() {
        if (_state.value.paneRequest == null) return
        _state.update { it.copy(paneRequest = null) }
    }

    fun stepPanePage(index: Int, delta: Int) {
        _state.update { state ->
            val pane = state.splitPanes.getOrNull(index) ?: return@update state
            val count = pane.pageCount.coerceAtLeast(1)
            state.copy(
                splitPanes = state.splitPanes.mapIndexed { paneIndex, item ->
                    if (paneIndex == index) item.copy(pageIndex = pageStep(item.pageIndex, count, delta)) else item
                }
            )
        }
    }

    fun openPaneDocument(index: Int, uri: Uri) {
        viewModelScope.launch {
            try {
                val opened = withContext(Dispatchers.IO) { copyAndInspect(uri) }
                _state.update { state ->
                    if (index !in state.splitPanes.indices) return@update state
                    state.copy(
                        splitPanes = state.splitPanes.mapIndexed { paneIndex, pane ->
                            if (paneIndex != index) pane
                            else pane.copy(
                                kind = PaneKind.PDF,
                                source = opened.file.absolutePath,
                                label = opened.name,
                                pageIndex = 0,
                                pageCount = opened.pageCount
                            )
                        }
                    )
                }
                scheduleSave()
            } catch (error: Exception) {
                Toast.makeText(context, error.message ?: "Could not open that file", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun openPaneVideo(index: Int, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
        }
        _state.update { state ->
            if (index !in state.splitPanes.indices) return@update state
            state.copy(
                splitPanes = state.splitPanes.mapIndexed { paneIndex, pane ->
                    if (paneIndex != index) pane
                    else pane.copy(kind = PaneKind.VIDEO, source = uri.toString(), label = "Video")
                }
            )
        }
        scheduleSave()
    }

    fun openPaneWeb(index: Int, url: String) {
        val address = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        _state.update { state ->
            if (index !in state.splitPanes.indices) return@update state
            state.copy(
                splitPanes = state.splitPanes.mapIndexed { paneIndex, pane ->
                    if (paneIndex != index) pane
                    else pane.copy(kind = PaneKind.WEB, source = address, label = address)
                }
            )
        }
        scheduleSave()
    }

    fun toggleDrawToShape() {
        val enabled = !_state.value.isDrawToShapeEnabled
        _state.update { it.copy(isDrawToShapeEnabled = enabled) }
        context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(SHAPE_RECOGNITION_KEY, enabled)
            .apply()
    }

    fun toggleMultiTouch() {
        val next = !_state.value.isMultiTouchEnabled
        _state.update { it.copy(isMultiTouchEnabled = next) }
    }

    fun setMultiTouchEnabled(enabled: Boolean) {
        _state.update { it.copy(isMultiTouchEnabled = enabled) }
    }

    fun setSmartWriteEnabled(enabled: Boolean) {
        _state.update { it.copy(smartWriteEnabled = enabled, smartWriteOffer = if (enabled) it.smartWriteOffer else null) }
        smartPrefs().edit().putBoolean(SMART_WRITE_KEY, enabled).apply()
        if (enabled) prefetchSmartWrite()
    }

    fun setSmartWriteLanguage(tag: String) {
        _state.update { it.copy(smartWriteLanguageTag = tag) }
        smartPrefs().edit().putString(SMART_WRITE_LANG_KEY, tag).apply()
        prefetchSmartWrite()
    }

    fun setSmartWriteInterval(intervalMs: Long) {
        val clamped = intervalMs.coerceIn(300L, 3000L)
        _state.update { it.copy(smartWriteIntervalMs = clamped) }
        smartPrefs().edit().putLong(SMART_WRITE_INTERVAL_KEY, clamped).apply()
    }

    fun dismissSmartWrite() {
        smartJob?.cancel()
        _state.update { it.copy(smartWriteOffer = null, smartWriteBusy = false) }
    }

    fun acceptSmartWrite(text: String) {
        val offer = _state.value.smartWriteOffer ?: return
        val selected = _state.value.strokes.filter { it.id in offer.strokeIds }
        if (selected.isEmpty() || text.isBlank()) {
            dismissSmartWrite()
            return
        }
        replaceHandwriting(selected, text, offer.color, offer.lowConfidence)
    }

    fun convertSelectionToText() {
        if (_state.value.smartWriteBusy) return
        val selectedInk = _state.value.strokes.filter {
            it.id in _state.value.selectedStrokeIds && it.strokeType in HANDWRITING_TYPES && it.points.size >= 2
        }
        val selected = readableHandwriting(selectedInk)
        if (selected.isEmpty()) {
            val message = if (selectedInk.isEmpty()) "Select handwritten text first" else "That line stays as ink"
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(smartWriteBusy = true, smartWriteOffer = null) }
            val language = smartWriteLanguage(_state.value.smartWriteLanguageTag)
            val guesses = withContext(Dispatchers.Default) { handwritingReader.read(selected, language) }
            if (!isActive) return@launch
            val best = guesses.firstOrNull()
            if (best == null) {
                _state.update { it.copy(smartWriteBusy = false) }
                Toast.makeText(context, "Could not read that handwriting", Toast.LENGTH_SHORT).show()
                return@launch
            }
            replaceHandwriting(selected, best.text, selected.first().colorValue, isLowConfidence(best.score))
        }
    }

    fun convertSelectionToEquation() {
        if (_state.value.equationBusy) return
        val totalSelected = _state.value.selectedStrokeIds.size
        val selected = _state.value.strokes.filter {
            it.id in _state.value.selectedStrokeIds && isConvertibleEquationInk(it)
        }
        EquationDiagnostics.logSelection(selected, totalSelected)
        if (selected.isEmpty()) {
            Toast.makeText(context, "Select a handwritten equation first", Toast.LENGTH_SHORT).show()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(equationBusy = true, formulaSolution = null) }
            val latex = withTimeoutOrNull(4_000L) {
                withContext(Dispatchers.Default) { readEquation(selected) }
            }
            if (!isActive) return@launch
            if (latex.isNullOrBlank()) {
                _state.update { it.copy(equationBusy = false) }
                val message = if (latex == null) "Equation reading took too long" else "Could not read that equation"
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                return@launch
            }
            placeEquation(selected, latex)
        }
    }

    fun solveCurrentEquation() {
        val latex = _state.value.formulaSolution?.latex
            ?: _state.value.strokes.singleOrNull {
                it.id in _state.value.selectedStrokeIds && it.strokeType == StrokeType.EQUATION
            }?.text
            ?: return
        solveEditedEquation(latex)
    }

    fun updateEquationDraft(latex: String) {
        val current = _state.value.formulaSolution ?: return
        if (current.latex == latex) return
        val updated = solveLatex(latex).copy(steps = emptyList(), answerLatex = latex, solved = false)
        val selectedEquationId = _state.value.selectedStrokeIds.singleOrNull()
        val updatedStrokes = if (selectedEquationId != null) {
            _state.value.strokes.map { stroke ->
                if (stroke.id == selectedEquationId && stroke.strokeType == StrokeType.EQUATION) {
                    val font = stroke.strokeWidth
                    val (w, h) = formulaExtent(latex, font)
                    stroke.copy(
                        text = latex,
                        points = listOf(stroke.points[0], Offset(stroke.points[0].x + w, stroke.points[0].y + h))
                    )
                } else stroke
            }
        } else _state.value.strokes
        _state.update { it.copy(formulaSolution = updated, strokes = updatedStrokes) }
    }

    fun solveEditedEquation(latex: String) {
        val clean = latex.trim()
        if (clean.isBlank()) return
        val solved = solveLatex(clean)
        val selectedEquationId = _state.value.selectedStrokeIds.singleOrNull()
        val updatedStrokes = if (selectedEquationId != null) {
            _state.value.strokes.map { stroke ->
                if (stroke.id == selectedEquationId && stroke.strokeType == StrokeType.EQUATION) {
                    val font = stroke.strokeWidth
                    val (w, h) = formulaExtent(clean, font)
                    stroke.copy(
                        text = clean,
                        points = listOf(stroke.points[0], Offset(stroke.points[0].x + w, stroke.points[0].y + h))
                    )
                } else stroke
            }
        } else _state.value.strokes
        _state.update { it.copy(formulaSolution = solved, strokes = updatedStrokes) }
    }

    fun retryEquationConversion() {
        val selectedEquation = _state.value.strokes.singleOrNull {
            it.id in _state.value.selectedStrokeIds && it.strokeType == StrokeType.EQUATION
        }
        if (selectedEquation != null && _state.value.canUndo) {
            undo()
            convertSelectionToEquation()
        } else {
            convertSelectionToEquation()
        }
    }

    fun dismissFormula() {
        _state.update { it.copy(formulaSolution = null, equationBusy = false) }
    }

    private suspend fun readEquation(strokes: List<Stroke>): String {
        val startTotal = System.currentTimeMillis()
        val rawLatex = withTimeoutOrNull(3_500L) {
            coroutineScope {
                val remote = async { remoteVisionRead(strokes) }
                val local = async { localMathRead(strokes) }
                val localText = local.await()
                val remoteText = when {
                    remote.isCompleted -> remote.await()
                    localText.isBlank() -> withTimeoutOrNull(600L) { remote.await() }
                    else -> {
                        remote.cancel()
                        null
                    }
                }
                remoteText?.takeIf { it.isNotBlank() } ?: localText
            }
        }

        if (rawLatex.isNullOrBlank()) {
            EquationDiagnostics.logFailure("Pipeline", "No recognition output from any engine", System.currentTimeMillis() - startTotal)
            return ""
        }

        val startNorm = System.currentTimeMillis()
        val normalized = normalizeMathReading(rawLatex)
        EquationDiagnostics.logNormalized(rawLatex, normalized, System.currentTimeMillis() - startNorm)
        return normalized
    }

    /** On-device read. A fraction bar is split so the numerator and denominator stay apart. */
    private suspend fun localMathRead(strokes: List<Stroke>): String {
        val bar = fractionBar(strokes)
        if (bar != null) {
            val (above, below, beside) = splitFraction(strokes, bar)
            val (numerator, denominator, side) = coroutineScope {
                val top = async { pieceText(above) }
                val bottom = async { pieceText(below) }
                val rest = async { pieceText(beside) }
                Triple(top.await(), bottom.await(), rest.await())
            }
            if (numerator.isNotBlank() && denominator.isNotBlank()) {
                return equationFromReadings(side, numerator, denominator, side)
            }
        }
        return visionRead(strokes)
    }

    private suspend fun pieceText(strokes: List<Stroke>): String {
        if (strokes.isEmpty()) return ""
        val guesses = handwritingReader.readMath(strokes, allowDownload = false)
        return selectBestMathGuess(guesses, strokes.size)?.text?.trim().orEmpty()
    }

    private suspend fun visionRead(strokes: List<Stroke>): String {
        if (strokes.isEmpty()) return ""
        val start = System.currentTimeMillis()
        EquationDiagnostics.logEngine("MLKit Math", "Digital Ink / Spatial")
        val guesses = handwritingReader.readMath(strokes, allowDownload = false)
        val bestGuess = selectBestMathGuess(guesses, strokes.size)
        var rawText = bestGuess?.text.orEmpty()
        val confidence = bestGuess?.score ?: 0f

        // If recognition yielded only a single character (e.g. "y" or "Y") or is empty,
        // but there are 2 or more strokes and one is in the superscript position,
        // isolate the superscript stroke so ML Kit doesn't drop the exponent as stray noise.
        if (rawText.length <= 1 && strokes.size >= 2) {
            val supPair = detectSuperscriptStrokes(strokes)
            if (supPair != null) {
                val supGuesses = handwritingReader.readMath(supPair.second)
                val supBest = supGuesses.firstOrNull()?.text?.trim().orEmpty()
                if (supBest.isNotEmpty() && supBest.any { it.isDigit() || it.isLetter() }) {
                    val baseText = if (rawText.isNotEmpty()) rawText else {
                        handwritingReader.readMath(supPair.first).firstOrNull()?.text?.trim().orEmpty()
                    }
                    if (baseText.isNotEmpty()) {
                        rawText = "${baseText.trim()}^{$supBest}"
                        EquationDiagnostics.logEngine("Spatial Superscript", "Recovered base='$baseText' sup='$supBest'")
                    }
                }
            }
        }

        val elapsed = System.currentTimeMillis() - start
        EquationDiagnostics.logRawResult("MLKit Math", rawText, confidence, elapsed)
        return rawText
    }

    private suspend fun remoteVisionRead(strokes: List<Stroke>): String? {
        val bitmap = renderHandwriting(strokes) ?: return null
        EquationDiagnostics.saveDebugBitmap(context, bitmap)
        // If API_BASE_URL points to 10.0.2.2 on a physical device, skip immediately to avoid 8-second timeout
        if (com.avitrisphare.whiteboard.BuildConfig.API_BASE_URL.contains("10.0.2.2") &&
            !android.os.Build.FINGERPRINT.contains("generic") &&
            !android.os.Build.MODEL.contains("Emulator") &&
            !android.os.Build.MODEL.contains("google_sdk")
        ) {
            EquationDiagnostics.logFailure("Backend Vision", "Skipping backend vision: 10.0.2.2 is unreachable from physical panel.", 0)
            return null
        }
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        val base64 = android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP)
        val token = PanelSessionStore(context).snapshot().teacher?.accessToken.orEmpty()
        val start = System.currentTimeMillis()
        EquationDiagnostics.logEngine("Backend Vision", "POST /api/v1/math/recognize-equation")
        return when (val result = panelApi.recognizeEquation(base64, token)) {
            is ApiCall.Ok -> {
                val elapsed = System.currentTimeMillis() - start
                val res = result.value
                EquationDiagnostics.logRawResult("Backend Vision", res.latex, res.confidence, elapsed)
                res.latex.takeIf { it.isNotBlank() }
            }
            is ApiCall.Err -> {
                val elapsed = System.currentTimeMillis() - start
                EquationDiagnostics.logFailure("Backend Vision", result.message, elapsed)
                null
            }
        }
    }

    private fun placeEquation(selected: List<Stroke>, latex: String, showDialog: Boolean = true) {
        saveToUndoStack()
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        selected.forEach { stroke ->
            left = minOf(left, stroke.bounds.left)
            top = minOf(top, stroke.bounds.top)
            bottom = maxOf(bottom, stroke.bounds.bottom)
        }
        val font = (bottom - top).coerceIn(48f, 220f)
        val (width, height) = formulaExtent(latex, font)
        val equation = Stroke(
            points = listOf(Offset(left, top), Offset(left + width, top + height)),
            colorValue = selected.first().colorValue,
            strokeWidth = font,
            strokeType = StrokeType.EQUATION,
            text = latex
        )
        val ids = selected.map { it.id }.toSet()
        val formatted = if (showDialog) {
            solveLatex(latex).copy(steps = emptyList(), answerLatex = latex, solved = false)
        } else null
        _state.update { state ->
            state.copy(
                strokes = state.strokes.filterNot { it.id in ids } + equation,
                selectedStrokeIds = if (showDialog) setOf(equation.id) else emptySet(),
                equationBusy = false,
                formulaSolution = formatted,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun extractTextFromSelectedImage() {
        if (_state.value.extractTextBusy) return
        val selectedImage = _state.value.strokes.firstOrNull {
            it.id in _state.value.selectedStrokeIds && it.strokeType == StrokeType.IMAGE
        }
        if (selectedImage == null) {
            showToast("Select an image first")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(extractTextBusy = true) }
            val bitmap = withContext(Dispatchers.IO) {
                decodeSampled(selectedImage.imageUri, 2048)
            }
            if (bitmap == null) {
                _state.update { it.copy(extractTextBusy = false) }
                showToast("Could not load image")
                return@launch
            }

            val extracted = withTimeoutOrNull(15_000L) {
                withContext(Dispatchers.Default) {
                    try {
                        imageTextExtractor.extractText(bitmap)
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            if (!isActive) return@launch

            if (extracted.isNullOrBlank()) {
                _state.update { it.copy(extractTextBusy = false) }
                val message = if (extracted == null) "Text extraction took too long" else "No readable text found in image"
                showToast(message)
                return@launch
            }

            placeExtractedText(selectedImage, extracted)
        }
    }

    private fun placeExtractedText(image: Stroke, text: String) {
        saveToUndoStack()
        val bounds = image.bounds
        val placement = Offset(bounds.right + 28f, bounds.top)
        val textColor = if (_state.value.isDarkCanvas) 0xFFFFFFFF.toInt() else 0xFF1B1F2A.toInt()
        val textStroke = Stroke(
            points = listOf(placement),
            colorValue = textColor,
            strokeWidth = 20f,
            strokeType = StrokeType.TEXT,
            text = text
        )

        _state.update { state ->
            state.copy(
                strokes = state.strokes + textStroke,
                selectedStrokeIds = setOf(textStroke.id),
                currentTool = if (state.isToolLocked) state.currentTool else WhiteboardTool.SELECT,
                extractTextBusy = false,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        showToast("Text extracted")
    }

    private fun showToast(message: String) {
        try {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
        }
    }

    fun makePdfEditable() {
        val doc = _state.value.document ?: return
        if (doc.kind != DocumentKind.PDF || _state.value.isPdfOcrActive) return
        val file = File(doc.path)
        if (!file.exists()) {
            showToast("PDF file not found")
            return
        }

        val pageCount = _state.value.pageCount
        val isLargePdf = pageCount > 20
        if (isLargePdf) {
            showToast("Processing $pageCount pages in background. You can continue teaching.")
        }

        pdfOcrJob?.cancel()
        pdfOcrJob = viewModelScope.launch(Dispatchers.Default) {
            _state.update {
                it.copy(
                    isPdfOcrActive = true,
                    pdfOcrCurrentPage = 0,
                    pdfOcrTotalPages = pageCount
                )
            }

            val pageResults = mutableListOf<PdfPageOcr>()
            for (pageIndex in 0 until pageCount) {
                if (!isActive) break
                _state.update { it.copy(pdfOcrCurrentPage = pageIndex + 1) }

                val pageBitmap = try {
                    val cached = renderedPages[pageIndex]
                    if (cached != null && !cached.isRecycled) {
                        cached.copy(cached.config ?: Bitmap.Config.ARGB_8888, false)
                    } else {
                        val session = getOrOpenDocumentSession(file, DocumentKind.PDF)
                        session.renderPage(pageIndex)
                    }
                } catch (_: Exception) {
                    null
                }

                val pageText = if (pageBitmap != null) {
                    try {
                        imageTextExtractor.extractText(pageBitmap)
                    } catch (_: Exception) {
                        ""
                    } finally {
                        if (!pageBitmap.isRecycled) pageBitmap.recycle()
                    }
                } else {
                    ""
                }

                pageResults.add(PdfPageOcr(pageIndex, pageText))
            }

            if (!isActive) return@launch

            val ocrDoc = PdfOcrDocument(doc.path, pageResults)
            _state.update {
                it.copy(
                    isPdfOcrActive = false,
                    pdfOcrDocument = ocrDoc,
                    showPdfSearchPanel = true
                )
            }
            scheduleSave()

            val totalWords = pageResults.sumOf { it.text.split(Regex("\\s+")).count { w -> w.isNotBlank() } }
            val message = if (isLargePdf) {
                "PDF '${doc.name}' OCR complete: text is searchable & selectable ($pageCount pages, $totalWords words)"
            } else {
                "PDF OCR complete: text is searchable & selectable ($totalWords words recognized)"
            }
            showToast(message)
        }
    }

    fun cancelPdfOcr() {
        pdfOcrJob?.cancel()
        _state.update { it.copy(isPdfOcrActive = false) }
        showToast("PDF OCR stopped")
    }

    fun togglePdfSearchPanel(show: Boolean? = null) {
        _state.update { it.copy(showPdfSearchPanel = show ?: !it.showPdfSearchPanel) }
    }

    fun setPdfSearchQuery(query: String) {
        _state.update { it.copy(pdfSearchQuery = query) }
    }

    fun copyPdfTextToCanvas(text: String) {
        placePdfPageExtractedText(text)
    }

    fun placePdfPageExtractedText(rawText: String) {
        val clean = rawText.replace("\r\n", "\n").replace("\r", "\n").trim()
            .replace(Regex("\n{3,}"), "\n\n")
        if (clean.isBlank()) {
            showToast("No readable text found on this page")
            return
        }

        val doc = _state.value.document
        val frameX = _state.value.documentFrameX
        val frameY = _state.value.documentFrameY
        val frameScale = _state.value.documentFrameScale
        val docWidth = if (doc != null && doc.pageWidth > 1f) doc.pageWidth * frameScale else 0f

        val viewport = CanvasTransform.calculateViewportWorldBounds(
            viewportSize = androidx.compose.ui.geometry.Size(viewportWidth, viewportHeight),
            scale = _state.value.scale,
            offset = Offset(_state.value.offsetX, _state.value.offsetY)
        )

        val candidateRight = frameX + docWidth + 36f
        val placementX = if (doc != null && docWidth > 0f) {
            if (candidateRight + 260f <= viewport.right || (frameX - 420f) < viewport.left) {
                candidateRight
            } else {
                (frameX - 420f).coerceAtLeast(viewport.left + 24f)
            }
        } else {
            viewport.center.x
        }

        val placementY = if (doc != null) {
            (frameY + 20f).coerceIn(viewport.top + 30f, (viewport.bottom - 150f).coerceAtLeast(viewport.top + 30f))
        } else {
            viewport.center.y
        }

        val textColor = if (_state.value.isDarkCanvas) 0xFFFFFFFF.toInt() else 0xFF1B1F2A.toInt()

        saveToUndoStack()
        val textStroke = Stroke(
            points = listOf(Offset(placementX, placementY)),
            colorValue = textColor,
            strokeWidth = TextStrokeConfig.DEFAULT_FONT_SIZE,
            strokeType = StrokeType.TEXT,
            text = clean
        )

        _state.update { state ->
            state.copy(
                strokes = state.strokes + textStroke,
                selectedStrokeIds = setOf(textStroke.id),
                currentTool = if (state.isToolLocked) state.currentTool else WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        showToast("Text placed on canvas. Tap 'Edit text' to modify.")
    }

    fun copyPdfTextToClipboard(text: String) {
        if (text.isBlank()) {
            showToast("No text to copy")
            return
        }
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("PDF Text", text)
            clipboard.setPrimaryClip(clip)
            showToast("Copied to clipboard (ready for AI tools)")
        } catch (_: Exception) {
            showToast("Could not copy to clipboard")
        }
    }

    fun recolorSmartWrite(color: Int) {
        _state.update { state ->
            val offer = state.smartWriteOffer ?: return@update state
            state.copy(smartWriteOffer = offer.copy(color = color), selectedColor = color)
        }
    }

    fun beginTextEdit(strokeId: String? = null) {
        val targetId = strokeId ?: _state.value.selectedStrokeIds.firstOrNull() ?: return
        val text = _state.value.strokes.firstOrNull {
            it.id == targetId && it.strokeType == StrokeType.TEXT
        } ?: return
        _state.update { it.copy(editingTextId = text.id, selectedStrokeIds = setOf(text.id)) }
    }

    fun editStrokeText(id: String, value: String) {
        if (!textEditUndoCaptured) {
            saveToUndoStack()
            textEditUndoCaptured = true
            redoStack.clear()
        }
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map { stroke -> if (stroke.id == id) stroke.copy(text = value) else stroke },
                smartWriteWarning = null,
                canUndo = true,
                canRedo = false
            )
        }
        scheduleSave()
    }

    fun endTextEdit() {
        textEditUndoCaptured = false
        _state.update { it.copy(editingTextId = null) }
    }

    private fun prefetchSmartWrite() {
        val language = smartWriteLanguage(_state.value.smartWriteLanguageTag)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                handwritingReader.prefetch(language)
            } catch (_: Exception) {
            }
        }
    }

    private fun scheduleSmartWrite() {
        if (!_state.value.smartWriteEnabled) return
        smartJob?.cancel()
        val wait = _state.value.smartWriteIntervalMs
        smartJob = viewModelScope.launch {
            delay(wait)
            val cluster = readableHandwriting(handwritingCluster(_state.value.strokes))
            if (cluster.isEmpty()) return@launch
            _state.update { it.copy(smartWriteBusy = true) }
            val language = smartWriteLanguage(_state.value.smartWriteLanguageTag)
            val guesses = withContext(Dispatchers.Default) { handwritingReader.read(cluster, language) }
            if (!isActive) return@launch
            val texts = guesses.map { it.text }.distinct().take(3)
            if (texts.isEmpty()) {
                _state.update { it.copy(smartWriteBusy = false) }
                return@launch
            }
            val bounds = cluster.map { it.bounds }.reduce { acc, rect ->
                androidx.compose.ui.geometry.Rect(
                    minOf(acc.left, rect.left),
                    minOf(acc.top, rect.top),
                    maxOf(acc.right, rect.right),
                    maxOf(acc.bottom, rect.bottom)
                )
            }
            _state.update {
                it.copy(
                    smartWriteBusy = false,
                    smartWriteOffer = SmartWriteOffer(
                        strokeIds = cluster.map { stroke -> stroke.id },
                        candidates = texts,
                        lowConfidence = isLowConfidence(guesses.first().score),
                        color = cluster.first().colorValue,
                        anchor = Offset(bounds.left, bounds.bottom),
                        topAnchor = Offset(bounds.left, bounds.top)
                    )
                )
            }
        }
    }

    private fun replaceHandwriting(selected: List<Stroke>, text: String, color: Int, lowConfidence: Boolean) {
        saveToUndoStack()
        val typed = typedTextStroke(selected, text, color)
        val ids = selected.map { it.id }.toSet()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.filterNot { it.id in ids } + typed,
                selectedStrokeIds = emptySet(),
                editingTextId = null,
                smartWriteOffer = null,
                smartWriteBusy = false,
                smartWriteWarning = if (lowConfidence) "Low confidence — please check" else null,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        textEditUndoCaptured = false
        scheduleSave()
    }

    private fun smartPrefs() = context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)

    fun startLaser(point: Offset) {
        laserJob?.cancel()
        _isLaserDown.value = true
        _laserHead.value = point
        _laserTrail.value = listOf(LaserPoint(point))
    }

    fun addLaserPoint(point: Offset) {
        addLaserPoints(listOf(point))
    }

    fun addLaserPoints(points: List<Offset>) {
        if (points.isEmpty()) return
        val now = android.os.SystemClock.uptimeMillis()
        _laserHead.value = points.last()
        val lifespan = 750L
        val current = _laserTrail.value.filter { now - it.timestampMs <= lifespan }.toMutableList()
        var lastPoint = current.lastOrNull()?.point
        for (p in points) {
            if (lastPoint == null || (lastPoint - p).getDistanceSquared() >= 1f) {
                current.add(LaserPoint(p, now))
                lastPoint = p
            }
        }
        val trimmed = if (current.size > 200) current.subList(current.size - 200, current.size) else current
        _laserTrail.value = trimmed.toList()
    }

    fun finishLaser() {
        _isLaserDown.value = false
        laserJob?.cancel()
        laserJob = viewModelScope.launch {
            delay(750L)
            _laserTrail.value = emptyList()
            _laserHead.value = null
        }
    }

    fun clearLaser() {
        _isLaserDown.value = false
        laserJob?.cancel()
        _laserTrail.value = emptyList()
        _laserHead.value = null
    }

    fun setSnipMode(mode: SnipMode) {
        _snipMode.value = mode
    }

    fun executeUniversalSnip(
        cropRect: Rect,
        freeformPoints: List<Offset>?,
        mode: SnipMode,
        viewport: Rect? = null
    ): Stroke? {
        val s = _state.value
        val density = androidx.compose.ui.unit.Density(context.resources.displayMetrics.density)
        val docFrame = if (s.document != null) {
            Triple(s.documentFrameX, s.documentFrameY, s.documentFrameScale)
        } else null
        val result = ImageSnipEngine.captureUniversalCanvas(
            context = context,
            cropRect = cropRect,
            freeformPoints = freeformPoints,
            mode = mode,
            strokes = s.strokes,
            background = s.canvasBackground,
            customBackgroundColor = s.customBackgroundColor,
            customBackgroundBitmap = null,
            documentBitmap = _pageBitmap.value,
            documentFrame = docFrame,
            showGrid = s.showGrid,
            dark = s.isDarkCanvas,
            density = density
        ) ?: return null

        _snipClipboard.value = result

        // Position new image cleanly outside the source content
        val (p1, p2) = if (mode == SnipMode.FULL_CANVAS) {
            val targetW = result.worldWidth * 0.65f
            val targetH = result.worldHeight * 0.65f
            val pt1 = Offset(cropRect.left + 60f, cropRect.top + 60f)
            val pt2 = Offset(pt1.x + targetW, pt1.y + targetH)
            Pair(pt1, pt2)
        } else {
            // Find any source images intersecting cropRect
            val overlappingImages = s.strokes.filter {
                it.strokeType == StrokeType.IMAGE && it.bounds.overlaps(cropRect)
            }
            val sourceBounds = if (overlappingImages.isNotEmpty()) {
                overlappingImages.map { it.bounds }.reduce { acc, r ->
                    Rect(
                        minOf(acc.left, r.left),
                        minOf(acc.top, r.top),
                        maxOf(acc.right, r.right),
                        maxOf(acc.bottom, r.bottom)
                    )
                }
            } else {
                cropRect
            }

            val margin = 48f
            val (targetX, targetY) = if (viewport != null) {
                val rightCandidate = sourceBounds.right + margin
                val leftCandidate = sourceBounds.left - result.worldWidth - margin
                val bottomCandidate = sourceBounds.bottom + margin

                val fitsRight = (rightCandidate + result.worldWidth) <= (viewport.right - 24f)
                val fitsBottom = (bottomCandidate + result.worldHeight) <= (viewport.bottom - 24f)
                val fitsLeft = leftCandidate >= (viewport.left + 24f)

                when {
                    fitsRight -> {
                        val clampedY = cropRect.top.coerceIn(
                            viewport.top + 24f,
                            (viewport.bottom - result.worldHeight - 24f).coerceAtLeast(viewport.top + 24f)
                        )
                        Pair(rightCandidate, clampedY)
                    }
                    fitsBottom -> {
                        val clampedX = cropRect.left.coerceIn(
                            viewport.left + 24f,
                            (viewport.right - result.worldWidth - 24f).coerceAtLeast(viewport.left + 24f)
                        )
                        Pair(clampedX, bottomCandidate)
                    }
                    fitsLeft -> {
                        val clampedY = cropRect.top.coerceIn(
                            viewport.top + 24f,
                            (viewport.bottom - result.worldHeight - 24f).coerceAtLeast(viewport.top + 24f)
                        )
                        Pair(leftCandidate, clampedY)
                    }
                    else -> {
                        Pair(sourceBounds.right + margin, cropRect.top)
                    }
                }
            } else {
                Pair(sourceBounds.right + margin, cropRect.top)
            }

            val pt1 = Offset(targetX, targetY)
            val pt2 = Offset(pt1.x + result.worldWidth, pt1.y + result.worldHeight)
            Pair(pt1, pt2)
        }

        saveToUndoStack()
        val newStroke = Stroke(
            points = listOf(p1, p2),
            strokeType = StrokeType.IMAGE,
            imageUri = result.filePath,
            colorValue = 0xFF6366F1.toInt()
        )

        strokeClipboard = listOf(
            Stroke(
                points = listOf(Offset.Zero, Offset(result.worldWidth, result.worldHeight)),
                strokeType = StrokeType.IMAGE,
                imageUri = result.filePath,
                colorValue = 0xFF6366F1.toInt()
            )
        )

        setTool(WhiteboardTool.SELECT)
        _state.update { state ->
            state.copy(
                strokes = state.strokes + newStroke,
                selectedStrokeIds = setOf(newStroke.id),
                currentTool = WhiteboardTool.SELECT,
                hasStrokeClipboard = true,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        return newStroke
    }

    fun executeCopySnip(targetStroke: Stroke, points: List<Offset>, mode: SnipMode): SnipResult? {
        val r = if (points.size >= 2) {
            Rect(
                minOf(points.first().x, points.last().x),
                minOf(points.first().y, points.last().y),
                maxOf(points.first().x, points.last().x),
                maxOf(points.first().y, points.last().y)
            )
        } else targetStroke.bounds
        val density = androidx.compose.ui.unit.Density(context.resources.displayMetrics.density)
        val s = _state.value
        val docFrame = if (s.document != null) {
            Triple(s.documentFrameX, s.documentFrameY, s.documentFrameScale)
        } else null
        val result = ImageSnipEngine.captureUniversalCanvas(
            context = context,
            cropRect = r,
            freeformPoints = if (mode == SnipMode.FREEFORM) points else null,
            mode = mode,
            strokes = s.strokes,
            background = s.canvasBackground,
            customBackgroundColor = s.customBackgroundColor,
            customBackgroundBitmap = null,
            documentBitmap = _pageBitmap.value,
            documentFrame = docFrame,
            showGrid = s.showGrid,
            dark = s.isDarkCanvas,
            density = density
        ) ?: return null
        _snipClipboard.value = result
        val origin = Offset(0f, 0f)
        strokeClipboard = listOf(
            Stroke(
                points = listOf(origin, Offset(result.worldWidth, result.worldHeight)),
                strokeType = StrokeType.IMAGE,
                imageUri = result.filePath,
                colorValue = 0xFF6366F1.toInt()
            )
        )
        _state.update { it.copy(hasStrokeClipboard = true) }
        return result
    }

    fun executeCutSnip(targetStroke: Stroke, points: List<Offset>, mode: SnipMode): SnipResult? {
        // Non-destructive: captures snipped region without deleting or altering original image
        return executeCopySnip(targetStroke, points, mode)
    }

    fun pasteSnip(placementCenter: Offset? = null): Stroke? {
        val clip = _snipClipboard.value ?: return null
        val center = placementCenter ?: run {
            val scale = _state.value.scale.coerceAtLeast(0.01f)
            CanvasTransform.screenToWorld(
                screenPoint = Offset(960f, 540f),
                scale = scale,
                offset = Offset(_state.value.offsetX, _state.value.offsetY)
            )
        }
        val p1 = Offset(center.x - clip.worldWidth / 2f, center.y - clip.worldHeight / 2f)
        val p2 = Offset(center.x + clip.worldWidth / 2f, center.y + clip.worldHeight / 2f)

        saveToUndoStack()
        val newStroke = Stroke(
            points = listOf(p1, p2),
            strokeType = StrokeType.IMAGE,
            imageUri = clip.filePath,
            colorValue = 0xFF6366F1.toInt()
        )
        setTool(WhiteboardTool.SELECT)
        _state.update { s ->
            s.copy(
                strokes = s.strokes + newStroke,
                selectedStrokeIds = setOf(newStroke.id),
                currentTool = WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        return newStroke
    }

    fun strokeAt(worldPoint: Offset): Stroke? {
        fun testStroke(stroke: Stroke): Boolean {
            if (stroke.strokeType == StrokeType.IMAGE && stroke.linkToId.isNotBlank()) return false
            return if (stroke.isPlacedMedia() ||
                isMindMapNode(stroke) ||
                isFillableShape(stroke.strokeType) ||
                stroke.fillColor != 0 ||
                stroke.strokeType in listOf(
                    StrokeType.STICKER,
                    StrokeType.STICKY_NOTE,
                    StrokeType.TEXT,
                    StrokeType.FRAME,
                    StrokeType.EQUATION,
                    StrokeType.RECTANGLE,
                    StrokeType.ROUND_RECT,
                    StrokeType.ROUNDED_RECTANGLE,
                    StrokeType.SQUARE,
                    StrokeType.CIRCLE,
                    StrokeType.ELLIPSE,
                    StrokeType.TRIANGLE,
                    StrokeType.DIAMOND,
                    StrokeType.STAR,
                    StrokeType.HEXAGON,
                    StrokeType.CUBE,
                    StrokeType.CYLINDER,
                    StrokeType.CONE,
                    StrokeType.PYRAMID
                )
            ) {
                val b = strokeSelectionBounds(stroke)
                worldPoint.x >= b.left - 16f && worldPoint.x <= b.right + 16f &&
                worldPoint.y >= b.top - 16f && worldPoint.y <= b.bottom + 16f
            } else {
                CanvasTransform.strokeIntersectsPoint(stroke, worldPoint, thresholdRadius = 24f)
            }
        }

        // Check child / non-container strokes (images, text, handwriting) first so they can be selected independently
        val hitChild = _state.value.strokes.lastOrNull { stroke ->
            !isMindMapNode(stroke) && testStroke(stroke)
        }
        if (hitChild != null) return hitChild

        // Fallback to container mind map nodes
        return _state.value.strokes.lastOrNull { stroke ->
            isMindMapNode(stroke) && testStroke(stroke)
        }
    }

    fun selectStrokeAt(worldPoint: Offset, isMulti: Boolean = false): Boolean {
        val hit = strokeAt(worldPoint)
        if (hit != null) {
            _state.update { s ->
                val newSelection = if (isMulti) s.selectedStrokeIds + hit.id else setOf(hit.id)
                s.copy(selectedStrokeIds = newSelection)
            }
            return true
        } else {
            if (!isMulti) {
                _state.update { it.copy(selectedStrokeIds = emptySet()) }
            }
            return false
        }
    }

    fun selectStroke(id: String) {
        _state.update { it.copy(selectedStrokeIds = setOf(id)) }
    }

    fun selectStrokes(ids: Set<String>) {
        _state.update { it.copy(selectedStrokeIds = ids) }
    }

    fun selectInRect(rect: Rect) {
        if (rect.width < 8f && rect.height < 8f) return
        val selected = _state.value.strokes.filter { stroke ->
            rect.overlaps(strokeSelectionBounds(stroke))
        }.map { it.id }.toSet()
        _state.update { it.copy(selectedStrokeIds = selected) }
    }

    fun lassoSelect(lassoPoints: List<Offset>) {
        if (lassoPoints.size < 3) return

        // Validate lasso has a non-trivial bounding area to avoid single-tap false fires
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in lassoPoints) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        if ((maxX - minX) < 4f && (maxY - minY) < 4f) return

        val currentStrokes = _state.value.strokes
        val result = LassoCutEngine.cutAndSelect(currentStrokes, lassoPoints)

        if (result.didCut) {
            // The lasso boundary crossed at least one ink stroke; strokes were split.
            // Save an undo entry because document content changes.
            saveToUndoStack()
            redoStack.clear()
            redoActionStack.clear()
            _state.update { s ->
                s.copy(
                    strokes = result.strokes,
                    selectedStrokeIds = result.selectedIds,
                    canUndo = true,
                    canRedo = false
                )
            }
            scheduleSave()
        } else {
            // Selection-only: no strokes were split, only selection IDs change.
            // Do NOT push to undo stack - no document content was modified.
            _state.update { s ->
                s.copy(selectedStrokeIds = result.selectedIds)
            }
        }
    }

    fun bucketFillAt(worldPoint: Offset, fillColor: Int) {
        val strokes = _state.value.strokes
        val hitIndex = strokes.indexOfLast { stroke ->
            stroke.bounds.contains(worldPoint) || CanvasTransform.strokeIntersectsPoint(stroke, worldPoint, thresholdRadius = 24f)
        }
        if (hitIndex != -1) {
            saveToUndoStack()
            _state.update { s ->
                val updated = s.strokes.toMutableList()
                val target = updated[hitIndex]
                updated[hitIndex] = target.copy(fillColor = fillColor)
                s.copy(strokes = updated, canUndo = true, canRedo = false)
            }
            redoStack.clear()
            scheduleSave()
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selectedStrokeIds = emptySet()) }
    }

    private var scaleSnapshot: List<Stroke>? = null

    fun beginSelectionScale() {
        if (!selectionUndoCaptured) {
            saveToUndoStack()
            selectionUndoCaptured = true
        }
        val sel = _state.value.selectedStrokeIds
        scaleSnapshot = _state.value.strokes.filter {
            it.id in sel || it.linkToId in sel ||
                (it.strokeType == StrokeType.CONNECTOR && (it.linkFromId in sel || it.linkToId in sel))
        }
    }

    fun endSelectionScale() {
        scaleSnapshot = null
        selectionUndoCaptured = false
        scheduleSave()
    }

    fun scaleSelectedStrokes(initialBounds: Rect, handle: ShapeHandle, currentPoint: Offset) {
        val snapshot = scaleSnapshot ?: return
        if (snapshot.isEmpty()) return

        val origW = initialBounds.width.coerceAtLeast(20f)
        val origH = initialBounds.height.coerceAtLeast(20f)

        val (anchor, newW, newH) = when (handle) {
            ShapeHandle.BOTTOM_RIGHT -> Triple(
                Offset(initialBounds.left, initialBounds.top),
                (currentPoint.x - initialBounds.left).coerceAtLeast(20f),
                (currentPoint.y - initialBounds.top).coerceAtLeast(20f)
            )
            ShapeHandle.TOP_LEFT -> Triple(
                Offset(initialBounds.right, initialBounds.bottom),
                (initialBounds.right - currentPoint.x).coerceAtLeast(20f),
                (initialBounds.bottom - currentPoint.y).coerceAtLeast(20f)
            )
            ShapeHandle.TOP_RIGHT -> Triple(
                Offset(initialBounds.left, initialBounds.bottom),
                (currentPoint.x - initialBounds.left).coerceAtLeast(20f),
                (initialBounds.bottom - currentPoint.y).coerceAtLeast(20f)
            )
            ShapeHandle.BOTTOM_LEFT -> Triple(
                Offset(initialBounds.right, initialBounds.top),
                (initialBounds.right - currentPoint.x).coerceAtLeast(20f),
                (currentPoint.y - initialBounds.top).coerceAtLeast(20f)
            )
            else -> Triple(
                Offset(initialBounds.left, initialBounds.top),
                (currentPoint.x - initialBounds.left).coerceAtLeast(20f),
                (currentPoint.y - initialBounds.top).coerceAtLeast(20f)
            )
        }

        val isSingleAspectLocked = snapshot.size == 1 && snapshot[0].strokeType in lockedAspect
        val rawScaleX = if (isSingleAspectLocked) {
            maxOf(newW / origW, newH / origH).coerceIn(0.1f, 15f)
        } else {
            (newW / origW).coerceIn(0.1f, 15f)
        }
        val rawScaleY = if (isSingleAspectLocked) rawScaleX else (newH / origH).coerceIn(0.1f, 15f)

        val selectedNodes = snapshot.filter { isMindMapNode(it) }
        val (scaleX, scaleY) = if (selectedNodes.isNotEmpty()) {
            val snapshotIds = snapshot.map { it.id }.toSet()
            val obstacles = _state.value.strokes
                .filter { it.id !in snapshotIds && isMindMapNode(it) }
                .map { it.bounds }
            val boundary = getScreenWorldBounds()
            MindmapEngine.clampGroupScale(
                nodeBounds = selectedNodes.map { it.bounds },
                anchor = anchor,
                desiredScaleX = rawScaleX,
                desiredScaleY = rawScaleY,
                obstacles = obstacles,
                boundary = boundary
            )
        } else {
            rawScaleX to rawScaleY
        }
        val avgScale = (scaleX + scaleY) / 2f

        val scaledStrokes = snapshot.map { stroke ->
            if (stroke.stickerKind.contains(":locked")) return@map stroke
            val isMindMap = isMindMapNode(stroke) || stroke.strokeType == StrokeType.CONNECTOR
            val newPoints = if (stroke.strokeType == StrokeType.CONNECTOR) {
                stroke.points
            } else if (stroke.strokeType in lockedAspect && stroke.points.size >= 2) {
                val uniformS = maxOf(scaleX, scaleY)
                val p1 = Offset(
                    anchor.x + (stroke.points.first().x - anchor.x) * uniformS,
                    anchor.y + (stroke.points.first().y - anchor.y) * uniformS
                )
                val b = stroke.bounds
                val side = minOf(b.width, b.height) * uniformS
                listOf(p1, Offset(p1.x + side, p1.y + side))
            } else {
                stroke.points.map { pt ->
                    Offset(
                        anchor.x + (pt.x - anchor.x) * scaleX,
                        anchor.y + (pt.y - anchor.y) * scaleY
                    )
                }
            }
            val newWidth = if (isMindMap) stroke.strokeWidth else (stroke.strokeWidth * avgScale).coerceIn(1f, 60f)
            stroke.copy(points = newPoints, strokeWidth = newWidth)
        }

        val scaledMap = scaledStrokes.associateBy { it.id }
        val fullyUpdated = scaledStrokes.map { stroke ->
            if (stroke.strokeType == StrokeType.CONNECTOR) {
                val from = scaledMap[stroke.linkFromId] ?: _state.value.strokes.find { it.id == stroke.linkFromId }
                val to = scaledMap[stroke.linkToId] ?: _state.value.strokes.find { it.id == stroke.linkToId }
                if (from != null && to != null) {
                    val (p1, p2) = if (stroke.stickerKind == "straight") {
                        MindmapEngine.calculateStraightAnchors(from.bounds, to.bounds)
                    } else if (from.stickerKind.startsWith("flow:") || to.stickerKind.startsWith("flow:") || stroke.stickerKind.isEmpty()) {
                        from.bounds.center to to.bounds.center
                    } else {
                        MindmapEngine.calculateAnchors(from.bounds, to.bounds)
                    }
                    stroke.copy(points = listOf(p1, p2))
                } else stroke
            } else stroke
        }

        val updatedMap = fullyUpdated.associateBy { it.id }
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map { stroke ->
                    updatedMap[stroke.id] ?: stroke
                }
            )
        }
    }

    fun selectConnectedMindmap(nodeId: String, addToExisting: Boolean = true) {
        val strokes = _state.value.strokes
        val newConnected = mutableSetOf(nodeId)
        var changed = true
        while (changed) {
            val sizeBefore = newConnected.size
            for (s in strokes) {
                if (s.strokeType == StrokeType.CONNECTOR) {
                    if (s.linkFromId in newConnected || s.linkToId in newConnected) {
                        newConnected.add(s.id)
                        if (s.linkFromId.isNotEmpty()) newConnected.add(s.linkFromId)
                        if (s.linkToId.isNotEmpty()) newConnected.add(s.linkToId)
                    }
                } else if (s.linkToId in newConnected || s.linkFromId in newConnected) {
                    newConnected.add(s.id)
                }
            }
            changed = newConnected.size > sizeBefore
        }
        val current = _state.value.selectedStrokeIds
        val isCurrentMindmap = current.isNotEmpty() && strokes.any { it.id in current && (isMindMapNode(it) || it.strokeType == StrokeType.CONNECTOR) }
        val finalSelection = if (addToExisting && isCurrentMindmap) current + newConnected else newConnected

        _state.update { it.copy(selectedStrokeIds = finalSelection) }
    }

    fun getScreenWorldBounds(): Rect {
        val vpW = if (viewportWidth > 1f) viewportWidth else 1920f
        val vpH = if (viewportHeight > 1f) viewportHeight else 1080f
        val doc = _state.value.document
        if (doc != null && doc.pageWidth > 10f && doc.pageHeight > 10f) {
            return Rect(16f, 16f, doc.pageWidth - 16f, doc.pageHeight - 16f)
        }
        val safeScale = _state.value.scale.coerceAtLeast(0.01f)
        val left = (-_state.value.offsetX / safeScale) + 16f
        val top = (-_state.value.offsetY / safeScale) + 16f
        val right = ((vpW - _state.value.offsetX) / safeScale) - 16f
        val bottom = ((vpH - _state.value.offsetY) / safeScale) - 16f
        return Rect(left, top, maxOf(left + 200f, right), maxOf(top + 200f, bottom))
    }

    fun applyMindmapLayout(nodeId: String, isHorizontal: Boolean) {
        saveToUndoStack()
        val updated = MindmapEngine.layoutTree(nodeId, _state.value.strokes, isHorizontal)
        _state.update {
            it.copy(
                strokes = updated,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun toggleLockSelection(nodeId: String? = null) {
        val targetIds = if (nodeId != null) setOf(nodeId) else _state.value.selectedStrokeIds
        if (targetIds.isEmpty()) return
        saveToUndoStack()
        _state.update { s ->
            val anyUnlocked = s.strokes.any { it.id in targetIds && !it.stickerKind.contains(":locked") }
            s.copy(
                strokes = s.strokes.map { stroke ->
                    if (stroke.id in targetIds) {
                        val newKind = if (anyUnlocked) {
                            if (!stroke.stickerKind.contains(":locked")) stroke.stickerKind + ":locked" else stroke.stickerKind
                        } else {
                            stroke.stickerKind.replace(":locked", "")
                        }
                        stroke.copy(stickerKind = newKind)
                    } else stroke
                },
                canUndo = true,
                canRedo = false
            )
        }
        scheduleSave()
    }

    fun moveStroke(strokeId: String, delta: Offset) {
        if (delta == Offset.Zero) return
        saveToUndoStack()
        redoActionStack.clear()
        redoStack.clear()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map { stroke ->
                    if (stroke.id == strokeId && !stroke.stickerKind.contains(":locked")) {
                        val newPoints = stroke.points.map { Offset(it.x + delta.x, it.y + delta.y) }
                        stroke.copy(points = newPoints)
                    } else stroke
                },
                canUndo = true,
                canRedo = false
            )
        }
        scheduleSave()
    }

    fun deleteStroke(strokeId: String) {
        if (strokeId.isBlank()) return
        saveToUndoStack()
        redoActionStack.clear()
        redoStack.clear()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.filterNot { it.id == strokeId },
                selectedStrokeIds = s.selectedStrokeIds - strokeId,
                editingTextId = if (s.editingTextId == strokeId) null else s.editingTextId,
                canUndo = true,
                canRedo = false
            )
        }
        commitActivePage()
        scheduleSave()
    }

    private fun updateConnectorRoute(
        connector: Stroke,
        strokeMap: Map<String, Stroke>
    ): Stroke {
        if (connector.strokeType != StrokeType.CONNECTOR) return connector
        val from = strokeMap[connector.linkFromId] ?: return connector
        val to = strokeMap[connector.linkToId] ?: return connector
        if (connector.stickerKind.startsWith("flow:")) {
            return connector.copy(points = listOf(from.bounds.center, to.bounds.center))
        }
        val obstacles = strokeMap.values
            .filter { it.id != from.id && it.id != to.id && (isMindMapNode(it) || it.isPlacedMedia()) }
            .map { it.bounds }
        val parallelCount = strokeMap.values.count {
            it.strokeType == StrokeType.CONNECTOR && it.id != connector.id &&
                (it.linkFromId == from.id || it.linkToId == from.id || it.linkFromId == to.id || it.linkToId == to.id)
        }
        val laneOffset = if (parallelCount > 0) ((parallelCount + 1) / 2) * 14f * if (parallelCount % 2 == 1) 1f else -1f else 0f
        val newPoints = MindmapEngine.calculateCollisionFreeRoute(
            from = from.bounds,
            to = to.bounds,
            obstacles = obstacles,
            wireStyle = if (connector.stickerKind.isEmpty()) "orthogonal" else connector.stickerKind,
            laneOffset = laneOffset
        )
        return connector.copy(points = newPoints)
    }

    fun moveSelectedStrokes(delta: Offset) {
        if (delta == Offset.Zero || _state.value.selectedStrokeIds.isEmpty()) return
        val selectedIds = _state.value.selectedStrokeIds
        val boundary = if (_state.value.document != null) getScreenWorldBounds() else null
        _state.update { s ->
            val selectedNodes = s.strokes.filter { it.id in selectedIds && isMindMapNode(it) }
            val otherNodes = s.strokes.filter { it.id !in selectedIds && isMindMapNode(it) }

            val safeDelta = if (selectedNodes.isNotEmpty()) {
                MindmapEngine.clampMovementDelta(
                    movingBounds = selectedNodes.map { it.bounds },
                    otherBounds = otherNodes.map { it.bounds },
                    delta = delta,
                    boundary = boundary
                )
            } else {
                delta
            }

            if (safeDelta == Offset.Zero) return@update s

            val movedStrokes = s.strokes.map { stroke ->
                val shouldMove = (stroke.id in selectedIds ||
                    (stroke.linkToId.isNotEmpty() && stroke.linkToId in selectedIds && stroke.strokeType != StrokeType.CONNECTOR) ||
                    (stroke.strokeType in HANDWRITING_TYPES && selectedNodes.any { node -> node.bounds.contains(stroke.bounds.center) })) &&
                    !stroke.stickerKind.contains(":locked")
                if (shouldMove) {
                    val newPoints = stroke.points.map { Offset(it.x + safeDelta.x, it.y + safeDelta.y) }
                    stroke.copy(points = newPoints)
                } else {
                    stroke
                }
            }
            val strokeMap = movedStrokes.associateBy { it.id }
            val fullyUpdated = movedStrokes.map { stroke ->
                if (stroke.strokeType == StrokeType.CONNECTOR) {
                    val from = strokeMap[stroke.linkFromId]
                    val to = strokeMap[stroke.linkToId]
                    if (from != null && to != null && (from.id in selectedIds || to.id in selectedIds)) {
                        updateConnectorRoute(stroke, strokeMap)
                    } else stroke
                } else stroke
            }
            s.copy(strokes = fullyUpdated)
        }
        scheduleSave()
    }

    fun deleteSelectedStrokes() {
        val selectedIds = _state.value.selectedStrokeIds
        if (selectedIds.isEmpty()) return
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.filterNot { stroke ->
                    (stroke.id in selectedIds ||
                        stroke.linkToId in selectedIds ||
                        (stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId in selectedIds || stroke.linkToId in selectedIds)))
                        && !stroke.stickerKind.contains(":locked")
                },
                selectedStrokeIds = emptySet(),
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun addTextOrSticky(
        text: String,
        worldPoint: Offset,
        isSticky: Boolean,
        color: Int = 0xFFFFFFFF.toInt(),
        fill: Int = 0,
        textSizeOverride: Float? = null
    ) {
        if (text.isBlank()) return
        saveToUndoStack()
        val stickyFill = if (isSticky && fill == 0) 0xFFFFF9C4.toInt() else fill
        val textColor = if (isSticky) 0xFF171717.toInt() else color
        val size = (textSizeOverride ?: _state.value.strokeWidth).coerceIn(12f, 72f)
        val newStroke = Stroke(
            points = listOf(worldPoint),
            colorValue = textColor,
            strokeWidth = size,
            strokeType = if (isSticky) StrokeType.STICKY_NOTE else StrokeType.TEXT,
            text = text,
            fillColor = stickyFill
        )
        _state.update { s ->
            s.copy(
                strokes = s.strokes + newStroke,
                selectedStrokeIds = setOf(newStroke.id),
                currentTool = if (s.isToolLocked) s.currentTool else WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun addImage(uriString: String, worldPoint: Offset) {
        if (uriString.isBlank()) return
        val targetBoxId = targetMindmapBoxId
        targetMindmapBoxId = null
        viewModelScope.launch {
            val (stored, dimensions) = withContext(Dispatchers.IO) {
                val path = storeImage(uriString) ?: uriString
                // Read image bounds to preserve true aspect ratio
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                if (path.startsWith("/")) {
                    BitmapFactory.decodeFile(path, bounds)
                } else {
                    runCatching {
                        BitmapCache.openInputStream(context, path)?.use {
                            BitmapFactory.decodeStream(it, null, bounds)
                        }
                    }
                }
                // Pre-cache bitmap in background thread
                val bmp = BitmapCache.decodeSampledBitmap(context, path, 2048)
                if (bmp != null && path != uriString) {
                    BitmapCache.put(uriString, bmp)
                }
                Pair(path, Pair(bounds.outWidth, bounds.outHeight))
            }
            if (targetBoxId != null) {
                val targetBox = _state.value.strokes.firstOrNull { it.id == targetBoxId }
                if (targetBox != null) {
                    saveToUndoStack()
                    _state.update { s ->
                        val cleaned = s.strokes.filterNot { it.linkToId == targetBoxId && it.strokeType == StrokeType.IMAGE }
                        val updated = cleaned.map {
                            if (it.id == targetBoxId) it.copy(imageUri = stored) else it
                        }
                        s.copy(
                            strokes = updated,
                            selectedStrokeIds = setOf(targetBoxId),
                            canUndo = true,
                            canRedo = false
                        )
                    }
                    redoStack.clear()
                    scheduleSave()
                    return@launch
                }
            }
            val origW = dimensions.first.toFloat()
            val origH = dimensions.second.toFloat()
            val (imgW, imgH) = if (origW > 0 && origH > 0) {
                val maxDim = 560f
                val s = minOf(maxDim / origW, maxDim / origH).coerceAtMost(1f)
                Pair((origW * s).coerceAtLeast(80f), (origH * s).coerceAtLeast(80f))
            } else {
                Pair(520f, 360f)
            }
            placeMedia(StrokeType.IMAGE, worldPoint, imgW, imgH, imageUri = stored)
        }
    }

    fun addLocalVideo(uriString: String, worldPoint: Offset) {
        if (uriString.isBlank()) return
        try {
            context.contentResolver.takePersistableUriPermission(
                Uri.parse(uriString),
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        placeMedia(StrokeType.VIDEO, worldPoint, 640f, 360f, imageUri = uriString)
    }

    fun addYouTube(raw: String, worldPoint: Offset) {
        val embed = youtubeEmbedUrl(raw) ?: return
        placeMedia(StrokeType.VIDEO, worldPoint, 640f, 360f, text = embed)
    }

    fun addWebEmbed(url: String, worldPoint: Offset) {
        val normalized = normalizeWebUrl(url)
        placeMedia(StrokeType.WEB_EMBED, worldPoint, 780f, 480f, text = normalized)
    }

    private fun placeMedia(
        type: StrokeType,
        worldPoint: Offset,
        width: Float,
        height: Float,
        imageUri: String = "",
        text: String = ""
    ) {
        val targetBox = targetMindmapBoxId?.let { id -> _state.value.strokes.firstOrNull { it.id == id } }
        targetMindmapBoxId = null

        if (targetBox != null && type == StrokeType.IMAGE) {
            saveToUndoStack()
            _state.update { s ->
                val cleaned = s.strokes.filterNot { it.linkToId == targetBox.id && it.strokeType == StrokeType.IMAGE }
                val updated = cleaned.map {
                    if (it.id == targetBox.id) it.copy(imageUri = imageUri) else it
                }
                s.copy(
                    strokes = updated,
                    selectedStrokeIds = setOf(targetBox.id),
                    canUndo = true,
                    canRedo = false
                )
            }
            redoStack.clear()
            scheduleSave()
            return
        }

        val (placedPoint, placedW, placedH) = Triple(worldPoint, width, height)

        saveToUndoStack()
        val newStroke = Stroke(
            points = listOf(placedPoint, Offset(placedPoint.x + placedW, placedPoint.y + placedH)),
            strokeType = type,
            imageUri = imageUri,
            text = text,
            colorValue = 0xFF6366F1.toInt(),
            linkToId = targetBox?.id ?: ""
        )
        _state.update { s ->
            if (s.splitCount > 1 && s.splitPanes.isNotEmpty()) {
                val index = s.splitActive.coerceIn(0, s.splitPanes.lastIndex)
                s.copy(
                    splitPanes = s.splitPanes.mapIndexed { paneIndex, pane ->
                        if (paneIndex == index) pane.copy(strokes = pane.strokes + newStroke) else pane
                    },
                    selectedStrokeIds = setOf(newStroke.id),
                    currentTool = if (s.isToolLocked) s.currentTool else WhiteboardTool.SELECT,
                    canUndo = true,
                    canRedo = false
                )
            } else {
                s.copy(
                    strokes = s.strokes + newStroke,
                    selectedStrokeIds = setOf(newStroke.id),
                    currentTool = if (s.isToolLocked) s.currentTool else WhiteboardTool.SELECT,
                    canUndo = true,
                    canRedo = false
                )
            }
        }
        redoStack.clear()
        scheduleSave()
    }

    private fun storeImage(uriString: String): String? {
        return try {
            val existing = File(uriString)
            if (existing.isAbsolute && existing.exists() && existing.length() > 0 && !uriString.startsWith("content:")) {
                return existing.absolutePath
            }

            if (uriString.startsWith("data:image/")) {
                val dir = File(context.filesDir, "media").apply { mkdirs() }
                val file = File(dir, "img_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.png")
                val comma = uriString.indexOf(',')
                if (comma >= 0) {
                    val bytes = android.util.Base64.decode(uriString.substring(comma + 1), android.util.Base64.DEFAULT)
                    file.writeBytes(bytes)
                    return file.absolutePath
                }
            }

            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val ext = when {
                uriString.contains(".png", ignoreCase = true) -> "png"
                uriString.contains(".webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
            val file = File(dir, "img_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.$ext")

            val inputStream = BitmapCache.openInputStream(context, uriString) ?: return null
            inputStream.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (file.exists() && file.length() > 0) {
                file.absolutePath
            } else null
        } catch (e: Exception) {
            android.util.Log.e("CanvasViewModel", "Failed to store image $uriString", e)
            null
        }
    }

    private fun decodeSampled(uriString: String, maxEdge: Int): Bitmap? {
        return BitmapCache.decodeSampledBitmap(context, uriString, maxEdge)
    }

    private fun openImage(uriString: String): java.io.InputStream? {
        return BitmapCache.openInputStream(context, uriString)
    }

    fun updateStrokeText(id: String, newText: String) {
        saveToUndoStack()
        val boundary = getScreenWorldBounds()
        _state.update { s ->
            val cleaned = s.strokes.filterNot { it.linkToId == id && it.strokeType == StrokeType.TEXT }
            val updated = cleaned.map { stroke ->
                if (stroke.id == id) {
                    val rawLines = newText.replace("\r\n", "\n").replace("\r", "\n").split("\n")
                    val maxLineLen = rawLines.maxOfOrNull { it.length } ?: 0
                    val lineCount = maxOf(rawLines.size, 1)

                    val currW = stroke.bounds.width
                    val currH = stroke.bounds.height

                    // Only auto-increase when text length actually exceeds current box width/height
                    val neededW = maxLineLen * 10f + 32f
                    val neededH = lineCount * 24f + 24f

                    val targetW = if (neededW > currW) neededW.coerceIn(currW, 800f) else currW
                    val targetH = if (neededH > currH) neededH.coerceIn(currH, 600f) else currH

                    val newPoints = if (stroke.points.size >= 2 && (targetW > currW || targetH > currH)) {
                        val cx = stroke.bounds.center.x
                        val cy = stroke.bounds.center.y
                        val proposedRect = Rect(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)
                        val otherBoxes = cleaned.filter { it.id != id && isMindMapNode(it) }.map { it.bounds }
                        val safeRect = MindmapEngine.clampResizedBox(stroke.bounds, proposedRect, otherBoxes, boundary)
                        listOf(safeRect.topLeft, safeRect.bottomRight)
                    } else {
                        stroke.points
                    }
                    stroke.copy(text = newText, points = newPoints)
                } else stroke
            }

            val strokeMap = updated.associateBy { it.id }
            val withConnectors = updated.map { stroke ->
                if (stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId == id || stroke.linkToId == id)) {
                    updateConnectorRoute(stroke, strokeMap)
                } else stroke
            }

            s.copy(strokes = withConnectors, canUndo = true, canRedo = false)
        }
        scheduleSave()
    }

    fun applyShapeRecognition(points: List<Offset>): Stroke? {
        val result = ShapeRecognitionHelper.recognize(points) ?: return null
        if (result.confidence < 0.7f) return null
        return Stroke(
            points = result.points,
            colorValue = _state.value.selectedColor,
            strokeWidth = _state.value.strokeWidth,
            strokeType = result.strokeType
        )
    }

    fun replaceStroke(updated: Stroke) {
        if (_state.value.strokes.none { it.id == updated.id }) return
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map { if (it.id == updated.id) updated else it },
                selectedStrokeIds = setOf(updated.id),
                currentTool = if (s.isToolLocked) s.currentTool else WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun commitProtractorAngle(newStrokes: List<Stroke>) {
        if (newStrokes.isEmpty()) return
        saveToUndoStack()
        _state.update { s ->
            val updatedStrokes = s.strokes + newStrokes
            if (activePage in pages.indices) {
                pages[activePage] = updatedStrokes
            }
            s.copy(
                strokes = updatedStrokes,
                canUndo = true,
                canRedo = false
            )
        }
        redoActionStack.clear()
        redoStack.clear()
        scheduleSave()
    }

    fun commitProtractorAngle(tag: String, newStrokes: List<Stroke>) {
        commitProtractorAngle(newStrokes)
    }

    fun resizeStrokeWithInitialBounds(id: String, hit: ShapeHandleHit, point: Offset, initialBounds: Rect) {
        val orig = _state.value.strokes.find { it.id == id } ?: return
        val isParentNode = isMindMapNode(orig)
        val boundary = getScreenWorldBounds()
        val otherBoxes = if (isParentNode) {
            _state.value.strokes.filter { it.id != id && isMindMapNode(it) }.map { it.bounds }
        } else emptyList()

        val isYouTube = orig.isYouTubeWindow()
        val minW = if (isYouTube) 240f else 60f
        val minH = if (isYouTube) 240f / YOUTUBE_ASPECT_RATIO else 36f

        val isAspectLocked = orig.strokeType in lockedAspect
        val proposed = if (isYouTube) {
            val anchor = when (hit.kind) {
                ShapeHandle.TOP_LEFT -> Offset(initialBounds.right, initialBounds.bottom)
                ShapeHandle.TOP_RIGHT -> Offset(initialBounds.left, initialBounds.bottom)
                ShapeHandle.BOTTOM_LEFT -> Offset(initialBounds.right, initialBounds.top)
                ShapeHandle.BOTTOM_RIGHT -> Offset(initialBounds.left, initialBounds.top)
                else -> Offset(initialBounds.left, initialBounds.top)
            }
            val lockedPt = lockToAspectRatio(anchor, point, YOUTUBE_ASPECT_RATIO)
            var left = minOf(anchor.x, lockedPt.x)
            var top = minOf(anchor.y, lockedPt.y)
            var right = maxOf(anchor.x, lockedPt.x)
            var bottom = maxOf(anchor.y, lockedPt.y)
            var width = maxOf(right - left, minW)
            var height = maxOf(width / YOUTUBE_ASPECT_RATIO, minH)
            width = height * YOUTUBE_ASPECT_RATIO
            if (lockedPt.x >= anchor.x) right = left + width else left = right - width
            if (lockedPt.y >= anchor.y) bottom = top + height else top = bottom - height
            Rect(left, top, right, bottom)
        } else if (isAspectLocked) {
            val anchor = when (hit.kind) {
                ShapeHandle.TOP_LEFT -> Offset(initialBounds.right, initialBounds.bottom)
                ShapeHandle.TOP_RIGHT -> Offset(initialBounds.left, initialBounds.bottom)
                ShapeHandle.BOTTOM_LEFT -> Offset(initialBounds.right, initialBounds.top)
                ShapeHandle.BOTTOM_RIGHT -> Offset(initialBounds.left, initialBounds.top)
                else -> Offset(initialBounds.left, initialBounds.top)
            }
            val lockedPt = lockToSquare(anchor, point)
            Rect(
                minOf(anchor.x, lockedPt.x),
                minOf(anchor.y, lockedPt.y),
                maxOf(anchor.x, lockedPt.x),
                maxOf(anchor.y, lockedPt.y)
            )
        } else {
            when (hit.kind) {
                ShapeHandle.BOTTOM_RIGHT -> Rect(
                    initialBounds.left,
                    initialBounds.top,
                    maxOf(initialBounds.left + minW, point.x),
                    maxOf(initialBounds.top + minH, point.y)
                )
                ShapeHandle.TOP_RIGHT -> Rect(
                    initialBounds.left,
                    minOf(initialBounds.bottom - minH, point.y),
                    maxOf(initialBounds.left + minW, point.x),
                    initialBounds.bottom
                )
                ShapeHandle.BOTTOM_LEFT -> Rect(
                    minOf(initialBounds.right - minW, point.x),
                    initialBounds.top,
                    initialBounds.right,
                    maxOf(initialBounds.top + minH, point.y)
                )
                ShapeHandle.TOP_LEFT -> Rect(
                    minOf(initialBounds.right - minW, point.x),
                    minOf(initialBounds.bottom - minH, point.y),
                    initialBounds.right,
                    initialBounds.bottom
                )
                else -> Rect(
                    initialBounds.left,
                    initialBounds.top,
                    maxOf(initialBounds.left + minW, point.x),
                    maxOf(initialBounds.top + minH, point.y)
                )
            }
        }

        val candRect = if (isParentNode) {
            MindmapEngine.clampResizedBox(
                current = initialBounds,
                proposed = proposed,
                otherBounds = otherBoxes,
                boundary = boundary,
                gap = MindmapEngine.MIN_BOX_GAP
            )
        } else if (isAspectLocked) {
            val side = minOf(proposed.width, proposed.height)
            Rect(proposed.left, proposed.top, proposed.left + side, proposed.top + side)
        } else {
            proposed
        }

        if (candRect == orig.bounds) return

        val resizedTarget = if (isAspectLocked) {
            val side = minOf(candRect.width, candRect.height)
            orig.copy(points = listOf(candRect.topLeft, Offset(candRect.left + side, candRect.top + side)))
        } else {
            orig.copy(points = listOf(candRect.topLeft, candRect.bottomRight))
        }
        _state.update { s ->
            val updated = s.strokes.map { stroke ->
                if (stroke.id == id) resizedTarget else stroke
            }
            val oldB = initialBounds
            val newB = candRect
            val sx = if (oldB.width > 0f) newB.width / oldB.width else 1f
            val sy = if (oldB.height > 0f) newB.height / oldB.height else 1f
            val avgS = (sx + sy) / 2f

            val fullyScaled = updated.map { stroke ->
                if (stroke.linkToId == id && stroke.strokeType != StrokeType.CONNECTOR) {
                    val scaledPts = stroke.points.map { pt ->
                        Offset(newB.left + (pt.x - oldB.left) * sx, newB.top + (pt.y - oldB.top) * sy)
                    }
                    val clampedPts = if (stroke.strokeType == StrokeType.IMAGE && scaledPts.size >= 2) {
                        val pad = 4f
                        val p1 = scaledPts.first()
                        val p2 = scaledPts.last()
                        val clLeft = minOf(p1.x, p2.x).coerceAtLeast(newB.left + pad)
                        val clTop = minOf(p1.y, p2.y).coerceAtLeast(newB.top + pad)
                        val clRight = maxOf(p1.x, p2.x).coerceAtMost(newB.right - pad).coerceAtLeast(clLeft + 16f)
                        val clBottom = maxOf(p1.y, p2.y).coerceAtMost(newB.bottom - pad).coerceAtLeast(clTop + 16f)
                        listOf(Offset(clLeft, clTop), Offset(clRight, clBottom))
                    } else scaledPts
                    val newW = if (stroke.strokeType == StrokeType.IMAGE) stroke.strokeWidth else (stroke.strokeWidth * avgS).coerceIn(1f, 60f)
                    stroke.copy(points = clampedPts, strokeWidth = newW)
                } else stroke
            }

            val strokeMap = fullyScaled.associateBy { it.id }
            val withConnectors = fullyScaled.map { stroke ->
                if (stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId == id || stroke.linkToId == id)) {
                    updateConnectorRoute(stroke, strokeMap)
                } else stroke
            }
            s.copy(strokes = withConnectors)
        }
        scheduleSave()
    }

    fun resizeStroke(id: String, hit: ShapeHandleHit, point: Offset) {
        _state.update { s ->
            val orig = s.strokes.find { it.id == id }
            val isParentNode = orig != null && isMindMapNode(orig)
            val isLinkedImage = orig != null && orig.strokeType == StrokeType.IMAGE && orig.linkToId.isNotBlank()
            val parentNode = if (isLinkedImage) s.strokes.find { it.id == orig?.linkToId } else null

            var resizedTarget = if (orig != null) resizeShape(orig, hit, point) else orig

            // If resizing a mind map box, prevent overlap with other mind map boxes and clamp to screen
            if (isParentNode && orig != null && resizedTarget != null && resizedTarget.points.size >= 2) {
                val boundary = getScreenWorldBounds()
                val otherBoxes = s.strokes.filter { it.id != id && isMindMapNode(it) }.map { it.bounds }
                val clampedRect = MindmapEngine.clampResizedBox(orig.bounds, resizedTarget.bounds, otherBoxes, boundary)
                resizedTarget = resizedTarget.copy(points = listOf(clampedRect.topLeft, clampedRect.bottomRight))
            }

            // If resizing an image inside a parent box, clamp strictly within parent bounds
            if (isLinkedImage && parentNode != null && resizedTarget != null && resizedTarget.points.size >= 2) {
                val pb = parentNode.bounds
                val p1 = resizedTarget.points.first()
                val p2 = resizedTarget.points.last()
                val left = minOf(p1.x, p2.x).coerceAtLeast(pb.left + 4f)
                val top = minOf(p1.y, p2.y).coerceAtLeast(pb.top + 4f)
                val right = maxOf(p1.x, p2.x).coerceAtMost(pb.right - 4f).coerceAtLeast(left + 16f)
                val bottom = maxOf(p1.y, p2.y).coerceAtMost(pb.bottom - 4f).coerceAtLeast(top + 16f)
                resizedTarget = resizedTarget.copy(points = listOf(Offset(left, top), Offset(right, bottom)))
            }

            val updated = s.strokes.map { stroke ->
                if (stroke.id == id && resizedTarget != null) resizedTarget else stroke
            }

            // If parent node was resized, scale all linked child strokes proportionally
            val fullyScaled = if (isParentNode && orig != null && resizedTarget != null) {
                val oldB = orig.bounds
                val newB = resizedTarget.bounds
                if (oldB.width > 0f && oldB.height > 0f) {
                    val sx = (newB.width / oldB.width).coerceIn(0.1f, 10f)
                    val sy = (newB.height / oldB.height).coerceIn(0.1f, 10f)
                    val avgS = (sx + sy) / 2f
                    updated.map { stroke ->
                        if (stroke.linkToId == id && stroke.strokeType != StrokeType.CONNECTOR) {
                            val scaledPts = stroke.points.map { pt ->
                                Offset(newB.left + (pt.x - oldB.left) * sx, newB.top + (pt.y - oldB.top) * sy)
                            }
                            val clampedPts = if (stroke.strokeType == StrokeType.IMAGE && scaledPts.size >= 2) {
                                val pad = 4f
                                val p1 = scaledPts.first()
                                val p2 = scaledPts.last()
                                val clLeft = minOf(p1.x, p2.x).coerceAtLeast(newB.left + pad)
                                val clTop = minOf(p1.y, p2.y).coerceAtLeast(newB.top + pad)
                                val clRight = maxOf(p1.x, p2.x).coerceAtMost(newB.right - pad).coerceAtLeast(clLeft + 16f)
                                val clBottom = maxOf(p1.y, p2.y).coerceAtMost(newB.bottom - pad).coerceAtLeast(clTop + 16f)
                                listOf(Offset(clLeft, clTop), Offset(clRight, clBottom))
                            } else {
                                scaledPts
                            }
                            val newW = if (stroke.strokeType == StrokeType.IMAGE) stroke.strokeWidth
                                       else (stroke.strokeWidth * avgS).coerceIn(1f, 60f)
                            stroke.copy(points = clampedPts, strokeWidth = newW)
                        } else stroke
                    }
                } else updated
            } else updated

            val strokeMap = fullyScaled.associateBy { it.id }
            val withConnectors = fullyScaled.map { stroke ->
                if (stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId == id || stroke.linkToId == id)) {
                    updateConnectorRoute(stroke, strokeMap)
                } else stroke
            }
            s.copy(strokes = withConnectors)
        }
        scheduleSave()
    }

    fun recolorSelected(color: Int) {
        setSelectionBorderColor(color)
    }

    fun setSelectionBorderColor(color: Int) {
        if (_state.value.splitCount > 1) {
            val active = _state.value.splitActive.coerceIn(0, 5)
            val currentPanes = _state.value.splitPanes
            val activePane = currentPanes.getOrNull(active) ?: return
            val selected = _state.value.selectedStrokeIds
            if (selected.isEmpty()) return
            beginPaneEdit(active)
            val updatedStrokes = activePane.strokes.map { stroke ->
                if (stroke.id in selected) stroke.copy(colorValue = color) else stroke
            }
            setPaneStrokes(active, updatedStrokes)
            _state.update { s ->
                s.copy(
                    selectedColor = color,
                    shapeBorderColor = color,
                    splitPanes = s.splitPanes.mapIndexed { idx, p ->
                        if (idx == active) p.copy(color = color) else p
                    }
                )
            }
            scheduleSave()
            return
        }
        if (_state.value.selectedStrokeIds.isEmpty()) return
        saveToUndoStack()
        val selected = _state.value.selectedStrokeIds
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map { stroke ->
                    if (stroke.id in selected) stroke.copy(colorValue = color) else stroke
                },
                selectedColor = color,
                shapeBorderColor = color,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setSelectionFillColor(color: Int) {
        if (_state.value.selectedStrokeIds.isEmpty()) return
        saveToUndoStack()
        val selected = _state.value.selectedStrokeIds
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map { stroke ->
                    if (stroke.id in selected) stroke.copy(fillColor = color) else stroke
                },
                fillColor = color,
                shapeFillColor = color,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    private fun renumberDefaultPageTitles() {
        for (i in pageTitles.indices) {
            val title = pageTitles[i]
            if (title.matches(Regex("^Page\\s+\\d+$", RegexOption.IGNORE_CASE))) {
                pageTitles[i] = "Page ${i + 1}"
            }
        }
    }

    fun addPage() {
        if (_state.value.document != null) {
            _state.update { it.copy(errorMessage = "Adding pages is disabled for document-backed boards.") }
            return
        }
        if (pages.size >= MAX_PAGES) {
            _state.update { it.copy(errorMessage = "Maximum page limit of $MAX_PAGES reached.") }
            return
        }
        commitActivePage()
        pages.add(emptyList())
        pageTitles.add("Page ${pages.size + 1}")
        val newBgKey = if (_state.value.isDarkCanvas) CanvasBackground.DARK.key else CanvasBackground.DOTTED.key
        pageBackgroundKeys.add(newBgKey)
        pageCustomBackgroundUris.add("")
        pageCustomBackgroundColors.add(null)
        pageMathTools.add(emptyList())
        renumberDefaultPageTitles()
        syncPageMetadataLists()
        switchTo(pages.lastIndex, resetTransform = true)
        scheduleSave()
    }

    fun renamePage(index: Int, title: String) {
        if (index !in pages.indices) return
        val trimmed = title.trim().ifBlank { "Page ${index + 1}" }
        pageTitles[index] = trimmed
        _state.update { it.copy(pageTitles = pageTitles.toList()) }
        scheduleSave()
        viewModelScope.launch(Dispatchers.IO) {
            persistSnapshot()
        }
    }

    fun deletePage(index: Int): Boolean {
        if (_state.value.document != null) {
            _state.update { it.copy(errorMessage = "Deleting pages is disabled for document-backed boards.") }
            return false
        }
        if (pages.size <= 1) {
            _state.update { it.copy(errorMessage = "The last remaining page cannot be deleted.") }
            return false
        }
        if (index !in pages.indices) return false
        commitActivePage()
        val deletedStrokes = pages[index]
        val deletedTitle = pageTitles.getOrElse(index) { "Page ${index + 1}" }
        val deletedBg = pageBackgroundKeys.getOrElse(index) { CanvasBackground.DOTTED.key }
        val deletedCustomBg = pageCustomBackgroundUris.getOrElse(index) { "" }
        val prevActive = activePage

        undoActionStack.add(
            CanvasUndoEntry.DeletedPage(
                index = index,
                strokes = deletedStrokes,
                title = deletedTitle,
                backgroundKey = deletedBg,
                customBackgroundUri = deletedCustomBg,
                previousActivePage = prevActive
            )
        )
        if (undoActionStack.size > MAX_UNDO) undoActionStack.removeAt(0)
        redoActionStack.clear()
        redoStack.clear()

        pages.removeAt(index)
        pageTitles.removeAt(index)
        pageBackgroundKeys.removeAt(index)
        pageCustomBackgroundUris.removeAt(index)
        if (index in pageCustomBackgroundColors.indices) pageCustomBackgroundColors.removeAt(index)
        if (index in pageMathTools.indices) pageMathTools.removeAt(index)
        renumberDefaultPageTitles()
        activePage = activePage.coerceIn(0, pages.lastIndex)
        if (activePage >= index && activePage > 0) activePage -= 1
        switchTo(activePage, clearPageUndo = false)
        _state.update { it.copy(canUndo = true, canRedo = false) }
        scheduleSave()
        return true
    }

    fun duplicatePage(index: Int) {
        if (_state.value.document != null) {
            _state.update { it.copy(errorMessage = "Duplicating pages is disabled for document-backed boards.") }
            return
        }
        commitActivePage()
        if (index !in pages.indices || pages.size >= MAX_PAGES) return
        val originalStrokes = pages[index]
        val idMap = mutableMapOf<String, String>()
        originalStrokes.forEach { idMap[it.id] = UUID.randomUUID().toString() }
        val copy = originalStrokes.map { s ->
            val newId = idMap[s.id] ?: UUID.randomUUID().toString()
            if (s.strokeType == StrokeType.CONNECTOR) {
                val newFrom = idMap[s.linkFromId] ?: s.linkFromId
                val newTo = idMap[s.linkToId] ?: s.linkToId
                s.copy(id = newId, linkFromId = newFrom, linkToId = newTo)
            } else {
                s.copy(id = newId)
            }
        }
        pages.add(index + 1, copy)
        pageTitles.add(index + 1, "${pageTitles.getOrElse(index) { "Page" }} copy")
        pageBackgroundKeys.add(index + 1, pageBackgroundKeys.getOrElse(index) { CanvasBackground.DOTTED.key })
        pageCustomBackgroundUris.add(index + 1, pageCustomBackgroundUris.getOrElse(index) { "" })
        pageCustomBackgroundColors.add(index + 1, pageCustomBackgroundColors.getOrNull(index))
        while (pageMathTools.size <= index) pageMathTools.add(emptyList())
        val copyTools = pageMathTools.getOrElse(index) { emptyList() }.map { it.copy(id = UUID.randomUUID().toString()) }
        pageMathTools.add(index + 1, copyTools)
        switchTo(index + 1)
        scheduleSave()
    }

    fun copySelectedStrokes() {
        val selected = _state.value.selectedStrokeIds
        if (selected.isEmpty()) return
        strokeClipboard = _state.value.strokes.filter { it.id in selected }
        strokeClipboardSourcePage = activePage
        _state.update { it.copy(hasStrokeClipboard = strokeClipboard.isNotEmpty()) }
        if (strokeClipboard.isNotEmpty()) {
            val count = strokeClipboard.size
            val msg = if (count == 1) "Copied! Ready to paste" else "Copied $count items! Ready to paste"
            showToast(msg)

            val textToCopy = strokeClipboard.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }.joinToString("\n")
            if (textToCopy.isNotBlank()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Whiteboard Text", textToCopy))
            }
        }
    }

    fun pasteStrokeClipboard(targetCenter: Offset? = null) {
        if (strokeClipboard.isEmpty()) return
        saveToUndoStack()

        val isDifferentPage = (activePage != strokeClipboardSourcePage)
        val offset = if (targetCenter != null) {
            val allPoints = strokeClipboard.flatMap { it.points }
            val minX = allPoints.minOfOrNull { it.x } ?: 0f
            val maxX = allPoints.maxOfOrNull { it.x } ?: 0f
            val minY = allPoints.minOfOrNull { it.y } ?: 0f
            val maxY = allPoints.maxOfOrNull { it.y } ?: 0f
            val currentCenter = Offset((minX + maxX) / 2f, (minY + maxY) / 2f)
            targetCenter - currentCenter
        } else if (isDifferentPage) {
            Offset.Zero
        } else {
            Offset(36f, 36f)
        }

        val idMap = mutableMapOf<String, String>()
        strokeClipboard.forEach { idMap[it.id] = UUID.randomUUID().toString() }
        val pasted = strokeClipboard.map { stroke ->
            val newId = idMap[stroke.id] ?: UUID.randomUUID().toString()
            val newPoints = stroke.points.map { Offset(it.x + offset.x, it.y + offset.y) }
            if (stroke.strokeType == StrokeType.CONNECTOR) {
                val newFrom = idMap[stroke.linkFromId] ?: stroke.linkFromId
                val newTo = idMap[stroke.linkToId] ?: stroke.linkToId
                stroke.copy(
                    id = newId,
                    points = newPoints,
                    linkFromId = newFrom,
                    linkToId = newTo
                )
            } else {
                stroke.copy(
                    id = newId,
                    points = newPoints
                )
            }
        }
        val newStrokes = _state.value.strokes + pasted
        if (activePage in pages.indices) {
            pages[activePage] = newStrokes
        }
        _state.update { s ->
            s.copy(
                strokes = newStrokes,
                selectedStrokeIds = pasted.map { it.id }.toSet(),
                pagePreviews = pages.toList(),
                canUndo = true,
                canRedo = false
            )
        }
        redoActionStack.clear()
        redoStack.clear()
        scheduleSave()
        if (targetCenter == null) {
            showToast("Pasted")
        }
    }

    fun swapPenColors() {
        _state.update { s ->
            val newInkTool = s.secondaryInkTool
            val newSecondaryInkTool = s.inkTool
            s.copy(
                selectedColor = s.secondaryColor,
                secondaryColor = s.selectedColor,
                strokeWidth = s.secondaryStrokeWidth,
                secondaryStrokeWidth = s.strokeWidth,
                inkTool = newInkTool,
                secondaryInkTool = newSecondaryInkTool,
                currentTool = if (s.useSecondaryPenColor) newSecondaryInkTool else newInkTool
            )
        }
        scheduleSave()
    }

    fun setSecondaryInkTool(tool: WhiteboardTool) {
        val resolved = if (tool == WhiteboardTool.MATH_PEN) WhiteboardTool.PEN else tool
        val width = toolWidths[resolved]
        _state.update {
            it.copy(
                secondaryInkTool = resolved,
                secondaryStrokeWidth = width ?: it.secondaryStrokeWidth,
                currentTool = if (it.useSecondaryPenColor) resolved else it.currentTool
            )
        }
        scheduleSave()
    }

    fun setActivePenSlot(slot: Int) {
        val useSecondary = slot == 2
        _state.update {
            it.copy(
                useSecondaryPenColor = useSecondary,
                currentTool = if (useSecondary) it.secondaryInkTool else it.inkTool
            )
        }
    }

    fun toggleActivePenTip() {
        setActivePenSlot(if (_state.value.useSecondaryPenColor) 1 else 2)
    }

    fun setSecondaryStrokeWidth(width: Float) {
        val clamped = width.coerceIn(1f, 50f)
        _state.update { it.copy(secondaryStrokeWidth = clamped) }
        scheduleSave()
    }

    fun setSecondaryColor(color: Int) {
        _state.update { it.copy(secondaryColor = color) }
        scheduleSave()
    }

    fun setInkSampleGapMm(mm: Float) {
        _state.update { it.copy(inkSampleGapMm = mm.coerceIn(0.15f, 2f)) }
        scheduleSave()
    }

    fun setPalmEraserEnabled(enabled: Boolean) {
        _state.update { it.copy(palmEraserEnabled = enabled) }
        scheduleSave()
    }

    fun setRestrictEraserToSelection(enabled: Boolean) {
        _state.update { it.copy(restrictEraserToSelection = enabled) }
        scheduleSave()
    }

    fun setDocumentFrame(x: Float, y: Float, scale: Float) {
        _state.update {
            it.copy(
                documentFrameX = x,
                documentFrameY = y,
                documentFrameScale = scale.coerceIn(0.2f, 3f)
            )
        }
        scheduleSave()
    }

    fun resetDocumentFrame() {
        setDocumentFrame(0f, 0f, 1f)
    }

    fun setDocumentForTesting(doc: BoardDocument?) {
        _state.update { it.copy(document = doc) }
    }

    fun setPdfOcrDocumentForTesting(doc: PdfOcrDocument?) {
        _state.update { it.copy(pdfOcrDocument = doc) }
    }

    fun setSmartWriteOfferForTesting(offer: SmartWriteOffer?) {
        _state.update { it.copy(smartWriteOffer = offer) }
    }

    fun setPageBackground(background: CanvasBackground, customUri: String = "") {
        syncPageMetadataLists()
        val toDark = (background == CanvasBackground.DARK)
        val wasDark = (_state.value.canvasBackground == CanvasBackground.DARK)
        pageBackgroundKeys[activePage] = background.key
        pageCustomBackgroundUris[activePage] = if (background == CanvasBackground.CUSTOM) customUri else ""
        val updatedStrokes = if (toDark != wasDark) {
            CanvasInkTheme.remapStrokesForTheme(_state.value.strokes, toDark)
        } else {
            _state.value.strokes
        }
        if (activePage in pages.indices) {
            pages[activePage] = updatedStrokes
        }
        _state.update {
            it.copy(
                canvasBackground = background,
                isDarkCanvas = toDark,
                strokes = updatedStrokes,
                pagePreviews = pages.toList(),
                pageBackgroundKeys = pageBackgroundKeys.toList(),
                pageCustomBackgroundUris = pageCustomBackgroundUris.toList()
            )
        }
        scheduleSave()
    }

    fun setPageBackgroundColor(color: Int?) {
        syncPageMetadataLists()
        if (activePage in pageCustomBackgroundColors.indices) {
            pageCustomBackgroundColors[activePage] = color
        }
        val isDark = if (color != null) {
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            (0.299 * r + 0.587 * g + 0.114 * b) < 128
        } else {
            _state.value.canvasBackground == CanvasBackground.DARK
        }
        _state.update {
            it.copy(
                customBackgroundColor = color,
                pageCustomBackgroundColors = pageCustomBackgroundColors.toList(),
                isDarkCanvas = isDark
            )
        }
        scheduleSave()
    }

    fun setSelectedImageAsBackground(imageStrokeId: String? = null): Boolean {
        val current = _state.value
        val paneIndex = if (current.splitCount > 1) current.splitActive.coerceIn(0, current.splitPanes.lastIndex.coerceAtLeast(0)) else -1
        val paneStrokes = current.splitPanes.getOrNull(paneIndex)?.strokes.orEmpty()
        val candidates = if (paneStrokes.any { it.strokeType == StrokeType.IMAGE && it.imageUri.isNotBlank() }) {
            paneStrokes
        } else {
            current.strokes
        }
        val targetId = imageStrokeId ?: current.selectedStrokeIds.firstOrNull()
        val imageStroke = if (targetId != null) {
            candidates.firstOrNull { it.id == targetId && it.strokeType == StrokeType.IMAGE && it.imageUri.isNotBlank() }
                ?: candidates.firstOrNull { it.strokeType == StrokeType.IMAGE && it.imageUri.isNotBlank() }
        } else {
            candidates.firstOrNull { it.strokeType == StrokeType.IMAGE && it.imageUri.isNotBlank() }
        } ?: return false

        saveToUndoStack()
        setPageBackground(CanvasBackground.CUSTOM, imageStroke.imageUri)
        val remainingMain = _state.value.strokes.filterNot { it.id == imageStroke.id }
        if (activePage in pages.indices) {
            pages[activePage] = remainingMain
        }
        _state.update { state ->
            val panes = if (paneIndex in state.splitPanes.indices) {
                state.splitPanes.mapIndexed { index, pane ->
                    if (index == paneIndex) pane.copy(strokes = pane.strokes.filterNot { it.id == imageStroke.id }) else pane
                }
            } else {
                state.splitPanes
            }
            state.copy(
                strokes = remainingMain,
                splitPanes = panes,
                selectedStrokeIds = emptySet(),
                canUndo = true
            )
        }
        scheduleSave()
        return true
    }

    fun configureHelpPanel(panelId: String, licenseState: String) {
        _state.update { it.copy(panelIdForHelp = panelId, licenseStateForHelp = licenseState) }
    }

    fun setUiLocaleTag(tag: String) {
        _state.update { it.copy(uiLocaleTag = tag) }
    }

    fun dismissSaveToast() {
        _state.update { it.copy(saveToast = null) }
    }

    fun confirmSave(onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            saveNow()
            _state.update { it.copy(saveToast = "Saved") }
            onDone?.invoke()
        }
    }

    fun exportAllSlidesPdf(onExported: (Uri?) -> Unit) {
        val document = _state.value.document
        if (document != null) {
            exportAnnotatedPdf { onExported(it) }
            return
        }
        commitActivePage()
        val layers = pages.map { it.toList() }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pdf = android.graphics.pdf.PdfDocument()
                layers.forEachIndexed { index, strokes ->
                    val bounds = CanvasTransform.calculateContentBounds(strokes)
                    val w = (bounds?.width?.plus(200f) ?: 1920f).coerceIn(800f, 3840f).toInt()
                    val h = (bounds?.height?.plus(200f) ?: 1080f).coerceIn(600f, 3840f).toInt()
                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bitmap)
                    canvas.drawColor(
                        when (CanvasBackground.fromKey(pageBackgroundKeys.getOrElse(index) { CanvasBackground.DOTTED.key })) {
                            CanvasBackground.DARK -> 0xFF171717.toInt()
                            else -> 0xFFFFFFFF.toInt()
                        }
                    )
                    val scope = androidx.compose.ui.graphics.drawscope.CanvasDrawScope()
                    val composeCanvas = androidx.compose.ui.graphics.Canvas(canvas)
                    scope.draw(
                        androidx.compose.ui.unit.Density(1f),
                        androidx.compose.ui.unit.LayoutDirection.Ltr,
                        composeCanvas,
                        androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())
                    ) {
                        strokes.forEach { stroke -> renderStroke(context, stroke, 1f, false) }
                    }
                    val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(w, h, index + 1).create()
                    val page = pdf.startPage(pageInfo)
                    page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    pdf.finishPage(page)
                    bitmap.recycle()
                }
                val uri = writePdf(pdf, "${_state.value.noteTitle}_slides.pdf")
                pdf.close()
                withContext(Dispatchers.Main) { onExported(uri) }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { onExported(null) }
            }
        }
    }

    fun makePdfEditableCurrentPage() {
        val doc = _state.value.document ?: return
        if (doc.kind != DocumentKind.PDF || _state.value.isPdfOcrActive) return
        val file = File(doc.path)
        val pageIndex = _state.value.pageIndex
        pdfOcrJob?.cancel()
        pdfOcrJob = viewModelScope.launch(Dispatchers.Default) {
            _state.update { it.copy(isPdfOcrActive = true, pdfOcrCurrentPage = 1, pdfOcrTotalPages = 1) }
            val pageBitmap = try {
                val cached = renderedPages[pageIndex]
                if (cached != null && !cached.isRecycled) {
                    cached.copy(cached.config ?: Bitmap.Config.ARGB_8888, false)
                } else {
                    val session = getOrOpenDocumentSession(file, DocumentKind.PDF)
                    session.renderPage(pageIndex)
                }
            } catch (_: Exception) {
                null
            }
            val pageText = if (pageBitmap != null) {
                try {
                    imageTextExtractor.extractText(pageBitmap)
                } catch (_: Exception) {
                    ""
                } finally {
                    if (!pageBitmap.isRecycled) pageBitmap.recycle()
                }
            } else ""
            if (!isActive) return@launch
            val existing = _state.value.pdfOcrDocument
            val merged = existing?.pages?.toMutableList() ?: mutableListOf()
            merged.removeAll { it.pageIndex == pageIndex }
            merged.add(PdfPageOcr(pageIndex, pageText))
            val ocrDoc = PdfOcrDocument(doc.path, merged.sortedBy { it.pageIndex })
            _state.update {
                it.copy(isPdfOcrActive = false, pdfOcrDocument = ocrDoc)
            }
            scheduleSave()
            withContext(Dispatchers.Main) {
                placePdfPageExtractedText(pageText)
            }
        }
    }

    fun insertEmoji(text: String, world: Offset) {
        insertSticker(kind = "emoji", world = world, text = text)
    }

    fun insertSticker(kind: String, world: Offset, text: String = "") {
        val s = _state.value
        val targetNode = targetMindmapBoxId?.let { id -> s.strokes.firstOrNull { it.id == id && (it.stickerKind.startsWith("mindmap:") || it.stickerKind.startsWith("flow:")) } }
        targetMindmapBoxId = null
        val (origin, stickerSize) = if (targetNode != null) {
            val b = strokeSelectionBounds(targetNode)
            Offset(b.right - 36f, b.top - 18f) to 52f
        } else {
            val existingStickers = s.strokes.filter { it.strokeType == StrokeType.STICKER }
            var candidate = world
            var step = 0
            while (step < 24 && existingStickers.any { st ->
                    val p = st.points.firstOrNull() ?: return@any false
                    kotlin.math.abs(p.x - candidate.x) < 64f && kotlin.math.abs(p.y - candidate.y) < 64f
                }
            ) {
                step++
                val col = step % 4
                val row = step / 4
                candidate = Offset(world.x + col * 112f, world.y + row * 112f)
            }
            candidate to 96f
        }
        val stroke = Stroke(
            points = listOf(origin, Offset(origin.x + stickerSize, origin.y + stickerSize)),
            colorValue = s.selectedColor,
            strokeWidth = s.strokeWidth.coerceAtLeast(4f),
            strokeType = StrokeType.STICKER,
            stickerKind = kind,
            text = text
        )
        if (s.splitCount > 1 && s.splitPanes.isNotEmpty()) {
            val activeIndex = s.splitActive.coerceIn(0, s.splitPanes.lastIndex)
            val currentPanes = s.splitPanes.toMutableList()
            val activePane = currentPanes[activeIndex]
            paneUndo[activeIndex].addLast(activePane.strokes)
            currentPanes[activeIndex] = activePane.copy(strokes = activePane.strokes + stroke)
            _state.update {
                it.copy(
                    splitPanes = currentPanes,
                    selectedStrokeIds = emptySet(),
                    canUndo = true,
                    canRedo = false
                )
            }
        } else {
            saveToUndoStack()
            _state.update {
                it.copy(
                    strokes = it.strokes + stroke,
                    selectedStrokeIds = setOf(stroke.id),
                    canUndo = true,
                    canRedo = false
                )
            }
            redoStack.clear()
        }
        scheduleSave()
    }

    fun addFlowchartNode(role: String, world: Offset, labelText: String = "") {
        val type = when (role.lowercase()) {
            "decision" -> StrokeType.DIAMOND
            "terminator" -> StrokeType.ELLIPSE
            else -> StrokeType.RECTANGLE
        }
        saveToUndoStack()
        var targetWorld = world
        val existingFlowNodes = _state.value.strokes.filter {
            it.stickerKind.startsWith("flow:") || isMindMapNode(it)
        }
        while (existingFlowNodes.any { (it.bounds.topLeft - targetWorld).getDistance() < 50f }) {
            targetWorld = Offset(targetWorld.x + 40f, targetWorld.y + 110f)
        }
        val stroke = Stroke(
            points = listOf(targetWorld, Offset(targetWorld.x + 180f, targetWorld.y + 100f)),
            colorValue = _state.value.selectedColor,
            strokeWidth = _state.value.strokeWidth.coerceAtLeast(3f),
            strokeType = type,
            stickerKind = "flow:$role",
            text = labelText
        )
        _state.update { s ->
            s.copy(strokes = s.strokes + stroke, selectedStrokeIds = setOf(stroke.id), canUndo = true, canRedo = false)
        }
        redoStack.clear()
        scheduleSave()
    }

    fun connectNodes(fromNodeId: String, toNodeId: String) {
        val s = _state.value
        val from = s.strokes.find { it.id == fromNodeId } ?: return
        val to = s.strokes.find { it.id == toNodeId } ?: return
        saveToUndoStack()
        val connector = Stroke(
            points = listOf(from.bounds.center, to.bounds.center),
            colorValue = s.selectedColor,
            strokeWidth = 3.5f,
            strokeType = StrokeType.CONNECTOR,
            linkFromId = fromNodeId,
            linkToId = toNodeId
        )
        _state.update {
            it.copy(strokes = it.strokes + connector, canUndo = true, canRedo = false)
        }
        redoStack.clear()
        scheduleSave()
    }

    fun createThreeNodeFlowchart(startPos: Offset) {
        saveToUndoStack()
        val s = _state.value
        val term = Stroke(
            points = listOf(startPos, Offset(startPos.x + 180f, startPos.y + 100f)),
            colorValue = s.selectedColor,
            strokeWidth = s.strokeWidth.coerceAtLeast(3f),
            strokeType = StrokeType.ELLIPSE,
            stickerKind = "flow:terminator",
            text = ""
        )
        val procPos = Offset(startPos.x + 280f, startPos.y)
        val proc = Stroke(
            points = listOf(procPos, Offset(procPos.x + 180f, procPos.y + 100f)),
            colorValue = s.selectedColor,
            strokeWidth = s.strokeWidth.coerceAtLeast(3f),
            strokeType = StrokeType.RECTANGLE,
            stickerKind = "flow:process",
            text = ""
        )
        val decPos = Offset(procPos.x + 280f, procPos.y)
        val dec = Stroke(
            points = listOf(decPos, Offset(decPos.x + 180f, decPos.y + 100f)),
            colorValue = s.selectedColor,
            strokeWidth = s.strokeWidth.coerceAtLeast(3f),
            strokeType = StrokeType.DIAMOND,
            stickerKind = "flow:decision",
            text = ""
        )
        val arrow1 = Stroke(
            points = listOf(term.bounds.center, proc.bounds.center),
            colorValue = s.selectedColor,
            strokeWidth = 3.5f,
            strokeType = StrokeType.CONNECTOR,
            linkFromId = term.id,
            linkToId = proc.id
        )
        val arrow2 = Stroke(
            points = listOf(proc.bounds.center, dec.bounds.center),
            colorValue = s.selectedColor,
            strokeWidth = 3.5f,
            strokeType = StrokeType.CONNECTOR,
            linkFromId = proc.id,
            linkToId = dec.id
        )
        _state.update {
            it.copy(
                strokes = it.strokes + listOf(term, arrow1, proc, arrow2, dec),
                selectedStrokeIds = setOf(proc.id),
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun createMindMapTemplate(
        kind: MindmapTemplateKind,
        center: Offset,
        viewportWidth: Float = 0f,
        viewportHeight: Float = 0f
    ) {
        saveToUndoStack()

        // Position within visible viewport avoiding collision with existing mind maps
        val boundary = getScreenWorldBounds()
        val effectiveCenter = MindmapEngine.calculateNonOverlappingCenter(
            existingStrokes = _state.value.strokes,
            requestedCenter = center,
            boundary = boundary
        )

        val templateStrokes = MindmapEngine.generateTemplate(kind, effectiveCenter)

        _state.update { s ->
            s.copy(
                strokes = s.strokes + templateStrokes,
                selectedStrokeIds = emptySet(),
                currentTool = WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    /**
     * Places an AI-generated mind map / concept map / flowchart / timeline on the board.
     * Returns the ids of every stroke it added, for a later bounded export (see
     * [exportAiMindMapAsPng]) — a timeline's spine/markers/stems have no parent/child link to
     * key off, so id membership is the only reliable way to re-select exactly this group later.
     */
    fun createAiMindMap(result: AiMindMapResult, center: Offset): List<String> {
        saveToUndoStack()

        val boundary = getScreenWorldBounds()
        val effectiveCenter = MindmapEngine.calculateNonOverlappingCenter(
            existingStrokes = _state.value.strokes,
            requestedCenter = center,
            boundary = boundary
        )

        var generated = MindmapEngine.generateFromAiNodes(result.nodes, result.type, effectiveCenter)

        val rootId = when (result.type) {
            AiMindMapType.TIMELINE -> null
            AiMindMapType.FLOWCHART -> result.nodes.minByOrNull { it.order }?.id
            AiMindMapType.MIND_MAP, AiMindMapType.CONCEPT_MAP -> result.nodes.firstOrNull { it.parentId == null }?.id
        }
        if (rootId != null) {
            generated = MindmapEngine.layoutTree(
                targetNodeId = rootId,
                strokes = generated,
                isHorizontal = result.type == AiMindMapType.MIND_MAP || result.type == AiMindMapType.CONCEPT_MAP
            )
        }

        // Flowchart "cycle repeats" loop-back: routed after layout, around the laid-out boxes,
        // so it doesn't participate in the tree traversal above.
        if (result.type == AiMindMapType.FLOWCHART && result.loopBackToId != null) {
            generated = addFlowchartLoopBack(generated, result.nodes, result.loopBackToId)
        }

        _state.update { s ->
            s.copy(
                strokes = s.strokes + generated,
                selectedStrokeIds = emptySet(),
                currentTool = WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        return generated.map { it.id }
    }

    /**
     * Downloads and persists an AI-generated diagram image locally (same pattern as [addImage]:
     * [storeImage] handles the http(s) fetch), then places it on the board as one draggable/
     * resizable IMAGE stroke centered on [center].
     */
    suspend fun createAiDiagram(result: AiDiagramResult, center: Offset): List<String> {
        val boundary = getScreenWorldBounds()
        val effectiveCenter = MindmapEngine.calculateNonOverlappingCenter(
            existingStrokes = _state.value.strokes,
            requestedCenter = center,
            boundary = boundary
        )

        val (stored, dimensions) = withContext(Dispatchers.IO) {
            val path = storeImage(result.imageUrl) ?: result.imageUrl
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (path.startsWith("/")) {
                BitmapFactory.decodeFile(path, bounds)
            } else {
                runCatching {
                    BitmapCache.openInputStream(context, path)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                }
            }
            val bmp = BitmapCache.decodeSampledBitmap(context, path, 2048)
            if (bmp != null && path != result.imageUrl) {
                BitmapCache.put(result.imageUrl, bmp)
            }
            Pair(path, Pair(bounds.outWidth, bounds.outHeight))
        }

        val origW = dimensions.first.toFloat()
        val origH = dimensions.second.toFloat()
        val maxDim = 560f
        val (imgW, imgH) = if (origW > 0 && origH > 0) {
            val s = minOf(maxDim / origW, maxDim / origH).coerceAtMost(1f)
            Pair((origW * s).coerceAtLeast(80f), (origH * s).coerceAtLeast(80f))
        } else {
            Pair(520f, 360f)
        }

        saveToUndoStack()
        val newStroke = Stroke(
            points = listOf(
                Offset(effectiveCenter.x - imgW / 2f, effectiveCenter.y - imgH / 2f),
                Offset(effectiveCenter.x + imgW / 2f, effectiveCenter.y + imgH / 2f)
            ),
            strokeType = StrokeType.IMAGE,
            imageUri = stored,
            colorValue = 0xFF6366F1.toInt()
        )
        _state.update { s ->
            s.copy(
                strokes = s.strokes + newStroke,
                selectedStrokeIds = setOf(newStroke.id),
                currentTool = WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        return listOf(newStroke.id)
    }

    /** Shared by [createAiMindMap]'s flowchart fallback. */
    private fun addFlowchartLoopBack(
        strokes: List<Stroke>,
        nodes: List<AiMindMapNode>,
        loopBackToId: String
    ): List<Stroke> {
        val lastId = nodes.maxByOrNull { it.order }?.id
        val fromNode = strokes.firstOrNull { it.id == lastId }
        val toNode = strokes.firstOrNull { it.id == loopBackToId }
        if (fromNode == null || toNode == null || fromNode.id == toNode.id) return strokes
        val obstacles = strokes.filter { it.strokeType != StrokeType.CONNECTOR }.map { it.bounds }
        val routePoints = MindmapEngine.calculateCollisionFreeRoute(fromNode.bounds, toNode.bounds, obstacles, "curved")
        return strokes + Stroke(
            points = routePoints,
            colorValue = MindmapEngine.PALETTE_GREEN,
            strokeWidth = 3.5f,
            strokeType = StrokeType.CONNECTOR,
            linkFromId = fromNode.id,
            linkToId = toNode.id,
            stickerKind = "curved-arrow",
            text = "repeats"
        )
    }

    /** Exports exactly the strokes [createAiMindMap]/[createAiDiagram] placed, cropped to their bounds. */
    suspend fun exportAiCanvasPng(strokeIds: List<String>, title: String): ExportResult {
        val idSet = strokeIds.toSet()
        val related = _state.value.strokes.filter { it.id in idSet }
        return WhiteboardExportManager.exportStrokesAsPng(context, related, title)
    }

    /**
     * Exports a print-ready worksheet PDF: the student copy when [includeAnswers] is false, the
     * teacher answer key when true. The school name is read from the signed-in panel session,
     * never asked for in the worksheet form.
     */
    suspend fun exportAiWorksheetPdf(result: AiWorksheetResult, includeAnswers: Boolean): ExportResult {
        val schoolName = PanelSessionStore(context).snapshot().schoolName
        return WhiteboardExportManager.exportWorksheetPdf(context, result, schoolName, includeAnswers)
    }

    fun addMindMapBranchDirection(parentId: String, direction: String) {
        val parent = _state.value.strokes.find { it.id == parentId } ?: return
        saveToUndoStack()
        val branchIndex = _state.value.strokes.count { it.strokeType == StrokeType.CONNECTOR && it.linkFromId == parentId }
        val parentWireStyle = _state.value.strokes
            .find { it.strokeType == StrokeType.CONNECTOR && (it.linkToId == parentId || it.linkFromId == parentId) }
            ?.stickerKind ?: "orthogonal"
        val existingBoxes = _state.value.strokes.filter {
            (isMindMapNode(it) || it.isPlacedMedia()) && it.id != parentId
        }.map { it.bounds }
        val (childNode, connector) = MindmapEngine.createBranchInDirection(
            parent,
            direction,
            branchIndex,
            existingBounds = existingBoxes,
            wireStyle = parentWireStyle
        )
        _state.update { s ->
            s.copy(
                strokes = s.strokes + listOf(childNode, connector),
                selectedStrokeIds = setOf(childNode.id),
                currentTool = WhiteboardTool.SELECT,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setNodeFillColor(nodeId: String, fillColor: Int) {
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map {
                    if (it.id == nodeId) it.copy(fillColor = fillColor) else it
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setNodeOutlineColor(nodeId: String, outlineColor: Int) {
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map {
                    if (it.id == nodeId) it.copy(colorValue = outlineColor) else it
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setNodeOutlineWidth(nodeId: String, width: Float) {
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map {
                    if (it.id == nodeId) it.copy(strokeWidth = width) else it
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setNodeShape(nodeId: String, shapeType: StrokeType) {
        saveToUndoStack()
        _state.update { s ->
            val updatedNodes = s.strokes.map {
                if (it.id == nodeId) it.copy(strokeType = shapeType) else it
            }
            val strokeMap = updatedNodes.associateBy { it.id }
            val fullyUpdated = updatedNodes.map { stroke ->
                if (stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId == nodeId || stroke.linkToId == nodeId)) {
                    updateConnectorRoute(stroke, strokeMap)
                } else stroke
            }
            s.copy(
                strokes = fullyUpdated,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setNodeText(nodeId: String, text: String) {
        updateStrokeText(nodeId, text)
    }

    fun connectMindmapBoxes(boxAId: String, boxBId: String) {
        if (boxAId == boxBId) return
        val strokes = _state.value.strokes
        val boxA = strokes.find { it.id == boxAId } ?: return
        val boxB = strokes.find { it.id == boxBId } ?: return

        val existing = strokes.find {
            it.strokeType == StrokeType.CONNECTOR &&
                ((it.linkFromId == boxAId && it.linkToId == boxBId) || (it.linkFromId == boxBId && it.linkToId == boxAId))
        }
        if (existing != null) {
            _state.update { it.copy(selectedStrokeIds = setOf(existing.id)) }
            return
        }

        val obstacles = strokes
            .filter { it.id != boxAId && it.id != boxBId && (isMindMapNode(it) || it.isPlacedMedia()) }
            .map { it.bounds }
        val parallelConnectors = strokes.filter {
            it.strokeType == StrokeType.CONNECTOR &&
                ((it.linkFromId == boxAId && it.linkToId == boxBId) || (it.linkFromId == boxBId && it.linkToId == boxAId) ||
                 (it.linkFromId == boxAId || it.linkToId == boxAId || it.linkFromId == boxBId || it.linkToId == boxBId))
        }
        val laneIndex = parallelConnectors.size
        val laneOffset = if (laneIndex > 0) ((laneIndex + 1) / 2) * 16f * if (laneIndex % 2 == 1) 1f else -1f else 0f

        val routePoints = MindmapEngine.calculateCollisionFreeRoute(
            from = boxA.bounds,
            to = boxB.bounds,
            obstacles = obstacles,
            wireStyle = "orthogonal",
            laneOffset = laneOffset
        )
        val connector = Stroke(
            points = routePoints,
            colorValue = boxA.colorValue,
            strokeWidth = 3.5f,
            strokeType = StrokeType.CONNECTOR,
            linkFromId = boxAId,
            linkToId = boxBId,
            stickerKind = "orthogonal"
        )

        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes + connector,
                selectedStrokeIds = setOf(connector.id),
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun toggleConnectorWireStyle(nodeOrConnectorId: String) {
        saveToUndoStack()
        _state.update { s ->
            val strokeMap = s.strokes.associateBy { it.id }
            s.copy(
                strokes = s.strokes.map { stroke ->
                    val matches = stroke.id == nodeOrConnectorId ||
                        (stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId == nodeOrConnectorId || stroke.linkToId == nodeOrConnectorId))
                    if (matches && stroke.strokeType == StrokeType.CONNECTOR) {
                        val nextStyle = when (stroke.stickerKind) {
                            "orthogonal" -> "curved"
                            "curved" -> "straight"
                            else -> "orthogonal"
                        }
                        val from = strokeMap[stroke.linkFromId]
                        val to = strokeMap[stroke.linkToId]
                        val newPoints = if (from != null && to != null) {
                            val obstacles = strokeMap.values
                                .filter { it.id != from.id && it.id != to.id && (isMindMapNode(it) || it.isPlacedMedia()) }
                                .map { it.bounds }
                            MindmapEngine.calculateCollisionFreeRoute(
                                from = from.bounds,
                                to = to.bounds,
                                obstacles = obstacles,
                                wireStyle = nextStyle
                            )
                        } else stroke.points
                        stroke.copy(stickerKind = nextStyle, points = newPoints)
                    } else stroke
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun toggleSingleConnectorStyle(connectorId: String) {
        saveToUndoStack()
        _state.update { s ->
            val strokeMap = s.strokes.associateBy { it.id }
            s.copy(
                strokes = s.strokes.map {
                    if (it.id == connectorId && it.strokeType == StrokeType.CONNECTOR) {
                        val nextStyle = when (it.stickerKind) {
                            "orthogonal" -> "curved"
                            "curved" -> "straight"
                            else -> "orthogonal"
                        }
                        val from = strokeMap[it.linkFromId]
                        val to = strokeMap[it.linkToId]
                        val newPoints = if (from != null && to != null) {
                            val obstacles = strokeMap.values
                                .filter { obs -> obs.id != from.id && obs.id != to.id && (isMindMapNode(obs) || obs.isPlacedMedia()) }
                                .map { obs -> obs.bounds }
                            MindmapEngine.calculateCollisionFreeRoute(
                                from = from.bounds,
                                to = to.bounds,
                                obstacles = obstacles,
                                wireStyle = nextStyle
                            )
                        } else it.points
                        it.copy(stickerKind = nextStyle, points = newPoints)
                    } else it
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setConnectorColor(connectorId: String, color: Int) {
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map {
                    if (it.id == connectorId && it.strokeType == StrokeType.CONNECTOR) {
                        it.copy(colorValue = color)
                    } else it
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setConnectorWidth(connectorId: String, width: Float) {
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.map {
                    if (it.id == connectorId && it.strokeType == StrokeType.CONNECTOR) {
                        it.copy(strokeWidth = width)
                    } else it
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun deleteSingleConnector(connectorId: String) {
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = s.strokes.filterNot { it.id == connectorId },
                selectedStrokeIds = emptySet(),
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun reorderNodeLayer(nodeId: String, action: String) {
        val strokes = _state.value.strokes
        val index = strokes.indexOfFirst { it.id == nodeId }
        if (index == -1) return
        val node = strokes[index]
        val list = strokes.toMutableList()
        saveToUndoStack()
        when (action) {
            "top" -> {
                list.removeAt(index)
                list.add(node)
            }
            "bottom" -> {
                list.removeAt(index)
                list.add(0, node)
            }
            "up" -> {
                if (index < list.size - 1) {
                    list.removeAt(index)
                    list.add(index + 1, node)
                }
            }
            "down" -> {
                if (index > 0) {
                    list.removeAt(index)
                    list.add(index - 1, node)
                }
            }
        }
        _state.update { it.copy(strokes = list, canUndo = true, canRedo = false) }
        redoStack.clear()
        scheduleSave()
    }

    var activeWritingNodeId: String? = null
        private set

    fun startNodeWriting(nodeId: String) {
        activeWritingNodeId = nodeId
        _state.update { it.copy(currentTool = WhiteboardTool.PEN) }
    }

    fun stopNodeWriting() {
        activeWritingNodeId = null
    }

    fun findContainerNodeForStroke(stroke: Stroke): Stroke? {
        val b = stroke.bounds
        if (b.width <= 0f || b.height <= 0f) return null
        return _state.value.strokes.lastOrNull { node ->
            isMindMapNode(node) && node.bounds.contains(b.center)
        }
    }

    fun addMindMapCenter(world: Offset) {
        createMindMapTemplate(MindmapTemplateKind.BLANK, world)
    }

    fun addMindMapBranch(parentId: String, world: Offset) {
        addMindMapBranchDirection(parentId, "right")
    }

    fun moveLinkedConnectors(movedIds: Set<String>) {
        if (movedIds.isEmpty()) return
        _state.update { s ->
            val strokeMap = s.strokes.associateBy { it.id }
            s.copy(strokes = s.strokes.map { stroke ->
                if (stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId in movedIds || stroke.linkToId in movedIds)) {
                    updateConnectorRoute(stroke, strokeMap)
                } else stroke
            })
        }
    }

    fun selectPage(index: Int) {
        if (index !in pages.indices || index == activePage) return
        commitActivePage()
        switchTo(index)
        if (_state.value.document != null) renderDocumentPage(index)
        scheduleSave()
    }

    fun openDocument(uri: Uri, viewWidth: Float, viewHeight: Float) {
        viewportWidth = viewWidth
        viewportHeight = viewHeight
        viewModelScope.launch {
            try {
                val opened = withContext(Dispatchers.IO) { copyAndInspect(uri) }
                commitActivePage()
                if (_state.value.document == null) {
                    plainPages = pages.map { it.toList() }
                }
                pdfOcrJob?.cancel()
                clearRenderedPages()
                activeDocumentSession?.close()
                activeDocumentSession = withContext(Dispatchers.IO) {
                    DocumentRenderer.openSession(opened.file, opened.kind)
                }
                pages.clear()
                repeat(opened.pageCount) { pages.add(emptyList()) }
                activePage = 0
                _state.update {
                    it.copy(
                        document = BoardDocument(
                            name = opened.name,
                            kind = opened.kind,
                            path = opened.file.absolutePath,
                            pageWidth = 1f,
                            pageHeight = 1f
                        ),
                        strokes = emptyList(),
                        pageIndex = 0,
                        pageCount = pages.size,
                        pagePreviews = pages.toList(),
                        selectedStrokeIds = emptySet(),
                        isPdfOcrActive = false,
                        pdfOcrCurrentPage = 0,
                        pdfOcrTotalPages = 0,
                        pdfOcrDocument = null,
                        showPdfSearchPanel = false,
                        pdfSearchQuery = "",
                        errorMessage = null
                    )
                }
                renderDocumentPage(0)
                scheduleSave()
            } catch (error: Exception) {
                val message = error.message ?: "Could not open that file"
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun closeDocument() {
        pdfOcrJob?.cancel()
        renderJob?.cancel()
        clearRenderedPages()
        activeDocumentSession?.close()
        activeDocumentSession = null
        _pageBitmap.value = null
        val restored = plainPages
        if (restored != null) {
            pages.clear()
            pages.addAll(restored.map { it.toList() })
            if (pages.isEmpty()) pages.add(emptyList())
            activePage = 0
        }
        plainPages = null
        _state.update {
            it.copy(
                document = null,
                strokes = pages.getOrElse(activePage) { emptyList() },
                pageIndex = activePage,
                pageCount = pages.size,
                pagePreviews = pages.toList(),
                selectedStrokeIds = emptySet(),
                isPdfOcrActive = false,
                pdfOcrCurrentPage = 0,
                pdfOcrTotalPages = 0,
                pdfOcrDocument = null,
                showPdfSearchPanel = false,
                pdfSearchQuery = ""
            )
        }
        scheduleSave()
    }

    fun exportAnnotatedPdf(onExported: (Uri) -> Unit) {
        val document = _state.value.document ?: return
        commitActivePage()
        val layers = pages.map { it.toList() }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pdf = android.graphics.pdf.PdfDocument()
                val session = getOrOpenDocumentSession(File(document.path), document.kind)
                layers.forEachIndexed { index, strokes ->
                    val cached = renderedPages[index]
                    val bitmap = cached ?: session.renderPage(index)
                    try {
                        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, index + 1).create()
                        val page = pdf.startPage(pageInfo)
                        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                        val scope = androidx.compose.ui.graphics.drawscope.CanvasDrawScope()
                        val composeCanvas = androidx.compose.ui.graphics.Canvas(page.canvas)
                        scope.draw(
                            androidx.compose.ui.unit.Density(1f),
                            androidx.compose.ui.unit.LayoutDirection.Ltr,
                            composeCanvas,
                            androidx.compose.ui.geometry.Size(bitmap.width.toFloat(), bitmap.height.toFloat())
                        ) {
                            strokes.forEach { stroke -> renderStroke(context, stroke, 1f, false) }
                        }
                        pdf.finishPage(page)
                    } finally {
                        if (cached == null && bitmap !== _pageBitmap.value && !bitmap.isRecycled) bitmap.recycle()
                    }
                }
                val filename = document.name.substringBeforeLast('.') + "_annotated.pdf"
                val uri = writePdf(pdf, filename)
                pdf.close()
                if (uri != null) withContext(Dispatchers.Main) { onExported(uri) }
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, error.message ?: "Could not export the PDF", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private data class InspectedDocument(val file: File, val name: String, val kind: DocumentKind, val pageCount: Int)

    private fun copyAndInspect(uri: Uri): InspectedDocument {
        val name = documentDisplayName(uri)
        val mime = context.contentResolver.getType(uri)
        val kind = documentKind(name, mime) ?: throw IllegalArgumentException("Open a PDF or PowerPoint file")
        val dir = File(context.filesDir, "documents").apply { mkdirs() }
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dest = File(dir, "${_state.value.noteId}_$safe")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { input.copyTo(it) }
        } ?: throw IllegalArgumentException("Could not read that file")
        if (kind == DocumentKind.PPT && !isZip(dest)) {
            dest.delete()
            throw IllegalArgumentException("Save this PowerPoint as .pptx, then open it. The original file was not changed.")
        }
        val count = DocumentRenderer.pageCount(dest, kind)
        if (count <= 0) throw IllegalArgumentException("That file has no pages")
        return InspectedDocument(dest, name, kind, count)
    }

    private fun documentDisplayName(uri: Uri): String {
        val cursor = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return it.getString(index) ?: "document"
            }
        }
        return uri.lastPathSegment ?: "document"
    }

    private fun isZip(file: File): Boolean {
        file.inputStream().use { input ->
            val header = ByteArray(2)
            return input.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        }
    }

    fun updateViewport(width: Float, height: Float) {
        val first = viewportWidth <= 1f
        viewportWidth = width
        viewportHeight = height
        if (width > 1f && height > 1f) {
            applyPendingDoubtIfAny()
        }
        val document = _state.value.document ?: return
        if (first && document.pageWidth > 1f) {
            val fitted = fitDocument(document.pageWidth, document.pageHeight)
            _state.update { it.copy(scale = fitted.first, offsetX = fitted.second, offsetY = fitted.third) }
        }
    }

    private fun getOrOpenDocumentSession(file: File, kind: DocumentKind): DocumentSession {
        val existing = activeDocumentSession
        if (existing != null && existing.file.absolutePath == file.absolutePath && existing.kind == kind) {
            return existing
        }
        existing?.close()
        val session = DocumentRenderer.openSession(file, kind)
        activeDocumentSession = session
        return session
    }

    private fun renderDocumentPage(index: Int) {
        val document = _state.value.document ?: return
        renderJob?.cancel()
        val cached = renderedPages[index]
        if (cached != null && !cached.isRecycled) {
            _pageBitmap.value = cached
            val fitted = fitDocument(cached.width.toFloat(), cached.height.toFloat())
            _state.update {
                it.copy(
                    document = it.document?.copy(pageWidth = cached.width.toFloat(), pageHeight = cached.height.toFloat()),
                    scale = fitted.first,
                    offsetX = fitted.second,
                    offsetY = fitted.third
                )
            }
        }
        renderJob = viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                val existing = renderedPages[index]
                if (existing != null && !existing.isRecycled) {
                    existing
                } else {
                    val session = getOrOpenDocumentSession(File(document.path), document.kind)
                    val rendered = session.renderPage(index)
                    renderedPages[index] = rendered
                    val stale = renderedPages.keys.filter { kotlin.math.abs(it - index) > 2 }.toList()
                    stale.forEach { key ->
                        val removed = renderedPages.remove(key)
                        if (removed != null && removed !== _pageBitmap.value && !removed.isRecycled) removed.recycle()
                    }
                    rendered
                }
            }
            if (!isActive || _state.value.pageIndex != index) return@launch
            _pageBitmap.value = bitmap
            val fitted = fitDocument(bitmap.width.toFloat(), bitmap.height.toFloat())
            _state.update {
                it.copy(
                    document = it.document?.copy(pageWidth = bitmap.width.toFloat(), pageHeight = bitmap.height.toFloat()),
                    scale = fitted.first,
                    offsetX = fitted.second,
                    offsetY = fitted.third
                )
            }
            val next = index + 1
            val prev = index - 1
            if (next < pages.size && (renderedPages[next] == null || renderedPages[next]?.isRecycled == true)) {
                launch(Dispatchers.IO) {
                    try {
                        val session = getOrOpenDocumentSession(File(document.path), document.kind)
                        renderedPages[next] = session.renderPage(next)
                    } catch (_: Exception) {
                    }
                }
            }
            if (prev >= 0 && (renderedPages[prev] == null || renderedPages[prev]?.isRecycled == true)) {
                launch(Dispatchers.IO) {
                    try {
                        val session = getOrOpenDocumentSession(File(document.path), document.kind)
                        renderedPages[prev] = session.renderPage(prev)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun fitDocument(pageWidth: Float, pageHeight: Float, vw: Float = viewportWidth, vh: Float = viewportHeight): Triple<Float, Float, Float> {
        val effectiveW = if (vw > 1f) vw else viewportWidth
        val effectiveH = if (vh > 1f) vh else viewportHeight
        if (effectiveW <= 1f || effectiveH <= 1f || pageWidth <= 1f || pageHeight <= 1f) {
            return Triple(_state.value.scale, _state.value.offsetX, _state.value.offsetY)
        }
        val scale = kotlin.math.min(effectiveW / pageWidth, effectiveH / pageHeight)
            .coerceIn(CanvasTransform.MIN_SCALE, CanvasTransform.MAX_SCALE)
        val offsetX = (effectiveW - pageWidth * scale) / 2f
        val offsetY = (effectiveH - pageHeight * scale) / 2f
        return Triple(scale, offsetX, offsetY)
    }

    private fun writePdf(pdf: android.graphics.pdf.PdfDocument, filename: String): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, filename)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/AvitriSphare")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) }
            return uri
        }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val file = File(dir, filename)
        file.outputStream().use { pdf.writeTo(it) }
        return Uri.fromFile(file)
    }

    private fun clearRenderedPages() {
        renderedPages.values.forEach { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        renderedPages.clear()
        _pageBitmap.value = null
    }

    fun toggleGrid() {
        _state.update { it.copy(showGrid = !it.showGrid) }
        scheduleSave()
    }

    fun toggleGraphPaper() {
        setCanvasBackground(_state.value.canvasBackground.withGraphPaperToggled())
    }

    fun toggleAppTheme() {
        _state.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun setAppTheme(isDark: Boolean) {
        _state.update { it.copy(isDarkTheme = isDark) }
    }

    fun toggleCanvasTheme() {
        val dark = !_state.value.isDarkCanvas
        val background = if (dark) CanvasBackground.DARK else CanvasBackground.DOTTED
        applyThemeChange(toDark = dark, background = background)
    }

    fun beginSelectionMove() {
        if (selectionUndoCaptured) return
        saveToUndoStack()
        redoActionStack.clear()
        redoStack.clear()
        selectionUndoCaptured = true
        _state.update { it.copy(canUndo = true, canRedo = false) }
    }

    fun endSelectionMove() {
        selectionUndoCaptured = false
    }

    private fun switchTo(index: Int, clearPageUndo: Boolean = true, resetTransform: Boolean = false) {
        activePage = index
        if (clearPageUndo) {
            undoActionStack.removeAll { it is CanvasUndoEntry.StrokeState }
            redoActionStack.removeAll { it is CanvasUndoEntry.StrokeState }
            undoStack.clear()
            redoStack.clear()
        }
        selectionUndoCaptured = false
        syncPageMetadataLists()
        val bgKey = pageBackgroundKeys.getOrElse(index) {
            if (_state.value.isDarkCanvas) CanvasBackground.DARK.key else CanvasBackground.DOTTED.key
        }
        val bg = CanvasBackground.fromKey(bgKey)
        val curBgColor = pageCustomBackgroundColors.getOrNull(index)
        val isDark = if (curBgColor != null) {
            val r = (curBgColor shr 16) and 0xFF
            val g = (curBgColor shr 8) and 0xFF
            val b = curBgColor and 0xFF
            (0.299 * r + 0.587 * g + 0.114 * b) < 128
        } else (bg == CanvasBackground.DARK)
        while (pageMathTools.size < pages.size) pageMathTools.add(emptyList())
        val currentTools = pageMathTools.getOrElse(index) { emptyList() }
        val curTool = _state.value.currentTool
        val resetTool = if (curTool in setOf(
                WhiteboardTool.RULER,
                WhiteboardTool.COMPASS,
                WhiteboardTool.PROTRACTOR,
                WhiteboardTool.SET_SQUARE,
                WhiteboardTool.TRIANGLE
            )
        ) {
            val matchingKind = when (curTool) {
                WhiteboardTool.RULER -> MathToolKind.RULER
                WhiteboardTool.COMPASS -> MathToolKind.COMPASS
                WhiteboardTool.PROTRACTOR -> MathToolKind.PROTRACTOR
                WhiteboardTool.SET_SQUARE -> MathToolKind.SET_SQUARE
                WhiteboardTool.TRIANGLE -> MathToolKind.TRIANGLE
                else -> null
            }
            if (currentTools.any { it.kind == matchingKind }) curTool else _state.value.inkTool
        } else curTool
        val shouldReset = resetTransform || (_state.value.document == null && pages.getOrNull(index)?.isEmpty() == true)
        clearLaser()
        _state.update {
            it.copy(
                strokes = pages[index],
                mathTools = currentTools,
                currentStroke = null,
                selectedStrokeIds = emptySet(),
                laserPoints = emptyList(),
                currentTool = resetTool,
                pageIndex = index,
                pageCount = pages.size,
                pagePreviews = pages.toList(),
                pageTitles = pageTitles.toList(),
                pageBackgroundKeys = pageBackgroundKeys.toList(),
                pageCustomBackgroundUris = pageCustomBackgroundUris.toList(),
                pageCustomBackgroundColors = pageCustomBackgroundColors.toList(),
                customBackgroundColor = curBgColor,
                canvasBackground = bg,
                isDarkCanvas = isDark,
                pageEpoch = it.pageEpoch + 1,
                canUndo = undoActionStack.isNotEmpty(),
                canRedo = redoActionStack.isNotEmpty(),
                scale = if (shouldReset) 1f else it.scale,
                offsetX = if (shouldReset) 0f else it.offsetX,
                offsetY = if (shouldReset) 0f else it.offsetY
            )
        }
        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_PAGE_NAV,
                    pageIndex = index,
                    payloadJson = gson.toJson(PageNavPayload(index))
                )
            }
        }
    }

    private fun syncPageMetadataLists() {
        val defaultBgKey = if (_state.value.isDarkCanvas) CanvasBackground.DARK.key else CanvasBackground.DOTTED.key
        while (pageTitles.size < pages.size) {
            pageTitles.add("Page ${pageTitles.size + 1}")
        }
        while (pageBackgroundKeys.size < pages.size) {
            pageBackgroundKeys.add(defaultBgKey)
        }
        while (pageCustomBackgroundUris.size < pages.size) {
            pageCustomBackgroundUris.add("")
        }
        while (pageCustomBackgroundColors.size < pages.size) {
            pageCustomBackgroundColors.add(null)
        }
        while (pageMathTools.size < pages.size) {
            pageMathTools.add(emptyList())
        }
        while (pageTitles.size > pages.size) pageTitles.removeAt(pageTitles.lastIndex)
        while (pageBackgroundKeys.size > pages.size) pageBackgroundKeys.removeAt(pageBackgroundKeys.lastIndex)
        while (pageCustomBackgroundUris.size > pages.size) pageCustomBackgroundUris.removeAt(pageCustomBackgroundUris.lastIndex)
        while (pageCustomBackgroundColors.size > pages.size) pageCustomBackgroundColors.removeAt(pageCustomBackgroundColors.lastIndex)
        while (pageMathTools.size > pages.size) pageMathTools.removeAt(pageMathTools.lastIndex)
        renumberDefaultPageTitles()
    }

    private fun commitActivePage() {
        if (pages.isEmpty()) pages.add(emptyList())
        if (activePage !in pages.indices) activePage = 0
        pages[activePage] = _state.value.strokes
        while (pageMathTools.size < pages.size) pageMathTools.add(emptyList())
        if (activePage in pageMathTools.indices) {
            pageMathTools[activePage] = _state.value.mathTools
        }
    }

    fun setMathTools(tools: List<PlacedMathTool>) {
        while (pageMathTools.size <= activePage) pageMathTools.add(emptyList())
        if (activePage in pageMathTools.indices) {
            pageMathTools[activePage] = tools
        }
        _state.update { it.copy(mathTools = tools) }
    }

    private var isNoteLoaded = false

    fun loadNote(noteId: String) {
        isNoteLoaded = false
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, noteId = noteId) }
            val loaded = withContext(Dispatchers.IO) { readBoard(noteId) }
            val note = withContext(Dispatchers.IO) { noteRepository.getNoteById(noteId) }
            pages.clear()
            pageTitles.clear()
            pageBackgroundKeys.clear()
            pageCustomBackgroundUris.clear()
            pageCustomBackgroundColors.clear()
            pageMathTools.clear()
            val restored = loaded.pages.map { page -> page.strokes.map { it.toDomain() } }
            if (restored.isEmpty()) pages.add(emptyList()) else pages.addAll(restored)
            loaded.pageTitles?.let { pageTitles.addAll(it) }
            loaded.pages.forEachIndexed { index, page ->
                if (index >= pageTitles.size) {
                    pageTitles.add(page.title ?: "Page ${index + 1}")
                }
                val defaultLegacyKey = if (index == 0 && note?.canvasBackground != null) note.canvasBackground.key else CanvasBackground.DOTTED.key
                pageBackgroundKeys.add(page.backgroundKey ?: defaultLegacyKey)
                pageCustomBackgroundUris.add(page.customBackgroundUri.orEmpty())
                pageCustomBackgroundColors.add(page.customBackgroundColor)
            }
            syncPageMetadataLists()
            activePage = loaded.activePage.coerceIn(0, pages.lastIndex)
            val ocrDoc = loaded.pdfOcrJson?.let { runCatching { gson.fromJson(it, PdfOcrDocument::class.java) }.getOrNull() }
            undoStack.clear()
            redoStack.clear()
            val activeBgKey = pageBackgroundKeys.getOrNull(activePage)
            val background = if (activeBgKey != null) {
                CanvasBackground.fromKey(activeBgKey)
            } else if (note?.canvasBackground != null) {
                note.canvasBackground
            } else if (loaded.fromFile && loaded.darkMode) {
                CanvasBackground.DARK
            } else {
                CanvasBackground.DOTTED
            }
            val activeBgColor = pageCustomBackgroundColors.getOrNull(activePage)
            val dark = if (activeBgColor != null) {
                val r = (activeBgColor shr 16) and 0xFF
                val g = (activeBgColor shr 8) and 0xFF
                val b = activeBgColor and 0xFF
                (0.299 * r + 0.587 * g + 0.114 * b) < 128
            } else {
                background == CanvasBackground.DARK
            }
            _state.update {
                it.copy(
                    noteTitle = note?.title ?: "Untitled",
                    noteSubtitle = note?.subtitle ?: "",
                    canvasBackground = background,
                    customBackgroundColor = activeBgColor,
                    isDarkCanvas = dark,
                    showGrid = loaded.showGrid,
                    contentJson = note?.contentJson ?: "",
                    strokes = pages[activePage],
                    pageIndex = activePage,
                    pageCount = pages.size,
                    pagePreviews = pages.toList(),
                    scale = loaded.scale.coerceIn(CanvasTransform.MIN_SCALE, CanvasTransform.MAX_SCALE),
                    offsetX = loaded.offsetX,
                    offsetY = loaded.offsetY,
                    isLoading = false,
                    canUndo = false,
                    canRedo = false,
                    selectedStrokeIds = emptySet(),
                    document = null,
                    errorMessage = null,
                    pageTitles = pageTitles.toList(),
                    pageBackgroundKeys = pageBackgroundKeys.toList(),
                    pageCustomBackgroundUris = pageCustomBackgroundUris.toList(),
                    pageCustomBackgroundColors = pageCustomBackgroundColors.toList(),
                    inkSampleGapMm = loaded.inkSampleGapMm ?: DEFAULT_INK_SAMPLE_GAP_MM,
                    secondaryColor = loaded.secondaryColor ?: 0xFF3B82F6.toInt(),
                    secondaryStrokeWidth = loaded.secondaryStrokeWidth ?: 12f,
                    pdfOcrDocument = ocrDoc,
                    documentFrameX = loaded.documentFrameX ?: 0f,
                    documentFrameY = loaded.documentFrameY ?: 0f,
                    documentFrameScale = loaded.documentFrameScale ?: 1f,
                    palmEraserEnabled = loaded.palmEraserEnabled ?: false,
                    restrictEraserToSelection = loaded.restrictEraserToSelection ?: false
                )
            }
            plainPages = loaded.plainPages?.map { page -> page.strokes.map { it.toDomain() } }
            val path = loaded.documentPath
            if (!path.isNullOrBlank() && File(path).exists()) {
                val kind = if (loaded.documentKind == DocumentKind.PPT.name) DocumentKind.PPT else DocumentKind.PDF
                _state.update {
                    it.copy(
                        document = BoardDocument(
                            name = loaded.documentName ?: File(path).name,
                            kind = kind,
                            path = path,
                            pageWidth = 1f,
                            pageHeight = 1f
                        )
                    )
                }
                renderDocumentPage(activePage)
            }
            restoreSplit(loaded)
            isNoteLoaded = true
            applyPendingDoubtIfAny()
            ensureAutoSave()
        }
    }

    private fun wrapDoubtText(raw: String, maxCharsPerLine: Int = 52): String {
        val lines = mutableListOf<String>()
        for (paragraph in raw.split('\n')) {
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) continue
            var current = StringBuilder()
            for (word in words) {
                if (current.isEmpty()) {
                    current.append(word)
                } else if (current.length + 1 + word.length <= maxCharsPerLine) {
                    current.append(' ').append(word)
                } else {
                    lines.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
        }
        return lines.joinToString("\n")
    }

    private fun applyPendingDoubtIfAny() {
        if (!isNoteLoaded || viewportWidth <= 1f || viewportHeight <= 1f) return
        val pending = PendingDoubtBoardPayload.consume() ?: return
        val label = buildString {
            if (pending.chapter.isNotBlank()) append("Doubt (${pending.chapter}): ")
            append(pending.question)
        }.trim()
        val wrapped = wrapDoubtText(label)
        val s = _state.value
        val centerWorld = CanvasTransform.screenToWorld(
            Offset(viewportWidth * 0.5f, viewportHeight * 0.34f),
            s.scale,
            Offset(s.offsetX, s.offsetY)
        )
        val textSize = maxOf(s.strokeWidth, 28f).coerceIn(12f, 72f)
        if (wrapped.isNotEmpty()) {
            val maxLineChars = wrapped.lines().maxOfOrNull { it.length } ?: 10
            val estWidth = maxLineChars * textSize * 0.52f
            val textColor = if (s.isDarkCanvas) 0xFFFFFFFF.toInt() else 0xFF0F172A.toInt()
            addTextOrSticky(
                wrapped,
                Offset((centerWorld.x - estWidth / 2f).coerceAtLeast(80f), centerWorld.y),
                isSticky = false,
                color = textColor,
                textSizeOverride = textSize
            )
        }
        val lineCount = wrapped.lines().size.coerceAtLeast(1)
        val imageY = centerWorld.y + lineCount * (textSize * 1.35f) + 36f
        val imageX = (centerWorld.x - 160f).coerceAtLeast(80f)
        val url = pending.attachmentUrl
        val isImageUrl = !url.isNullOrBlank() &&
            (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) &&
            listOf(".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp").any {
                url.substringBefore('?').lowercase().endsWith(it)
            }
        if (isImageUrl && url != null) {
            viewModelScope.launch {
                val localUri = withContext(Dispatchers.IO) {
                    runCatching {
                        val outFile = File(context.cacheDir, "doubt_${System.currentTimeMillis()}.png")
                        java.net.URL(url).openStream().use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        Uri.fromFile(outFile).toString()
                    }.getOrNull()
                }
                if (localUri != null) {
                    addImage(localUri, Offset(imageX, imageY))
                }
            }
        }
    }

    private fun restoreSplit(loaded: BoardSnapshot) {
        val count = loaded.splitCount ?: return
        val saved = loaded.splitPanes ?: return
        if (count !in setOf(2, 3, 4, 6) || saved.isEmpty()) return
        val restored = saved.mapIndexed { index, pane ->
            val kind = runCatching { PaneKind.valueOf(pane.kind ?: "BOARD") }.getOrDefault(PaneKind.BOARD)
            val tool = runCatching { WhiteboardTool.valueOf(pane.tool ?: "PEN") }.getOrDefault(WhiteboardTool.PEN)
            CanvasPane(
                id = index,
                kind = kind,
                strokes = pane.strokes.orEmpty().map { it.toDomain() },
                source = pane.source.orEmpty(),
                label = pane.label.orEmpty(),
                pageIndex = pane.pageIndex ?: 0,
                pageCount = pane.pageCount ?: 0,
                tool = tool,
                color = pane.color ?: 0xFF1B1F2A.toInt(),
                strokeWidth = pane.strokeWidth ?: 4f
            )
        }
        val active = (loaded.splitActive ?: 0).coerceIn(0, restored.lastIndex)
        _state.update {
            it.copy(
                splitCount = count,
                splitWeights = loaded.splitWeights ?: defaultWeights(count),
                splitPanes = restored,
                splitActive = active,
                currentTool = restored[active].tool,
                selectedColor = restored[active].color,
                strokeWidth = restored[active].strokeWidth,
                isEraser = restored[active].tool == WhiteboardTool.ERASER,
                isHighlighter = restored[active].tool == WhiteboardTool.HIGHLIGHTER
            )
        }
    }

    fun startStroke(stroke: Stroke) {
        smartJob?.cancel()
        _state.update { it.copy(currentStroke = stroke, smartWriteOffer = null, smartWriteBusy = false) }
    }

    fun updateStroke(points: List<Offset>, pressures: List<Float> = emptyList()) {
        _state.update { current ->
            current.copy(
                currentStroke = current.currentStroke?.copy(
                    points = points,
                    pointPressures = pressures
                )
            )
        }
    }

    fun finishStroke() {
        val currentStroke = _state.value.currentStroke ?: return
        commitStroke(currentStroke)
    }

    fun cancelCurrentStroke() {
        _state.update { it.copy(currentStroke = null) }
    }

    fun commitStroke(stroke: Stroke) {
        if (stroke.points.isEmpty()) return
        saveToUndoStack()
        val finalStroke = if (stroke.linkToId.isEmpty() && stroke.strokeType in HANDWRITING_TYPES) {
            val container = if (activeWritingNodeId != null) {
                _state.value.strokes.find { it.id == activeWritingNodeId } ?: findContainerNodeForStroke(stroke)
            } else {
                findContainerNodeForStroke(stroke)
            }
            if (container != null) stroke.copy(linkToId = container.id) else stroke
        } else stroke
        _state.update { s ->
            val updated = s.strokes + finalStroke
            if (activePage in pages.indices) {
                pages[activePage] = updated
            }
            s.copy(
                strokes = updated,
                currentStroke = null,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        if (finalStroke.strokeType in HANDWRITING_TYPES && _state.value.smartWriteEnabled && _state.value.inkTool != WhiteboardTool.MATH_PEN) {
            scheduleSmartWrite()
        }
        if (finalStroke.strokeType in HANDWRITING_TYPES && _state.value.inkTool == WhiteboardTool.MATH_PEN) {
            mathPenSessionStrokeIds.add(finalStroke.id)
            scheduleMathPen()
        }
        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_COMMIT_STROKE,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(CommitStrokePayload(finalStroke.toDto()))
                )
            }
        }
    }

    fun commitStrokes(newStrokes: List<Stroke>) {
        val valid = newStrokes.filter { it.points.isNotEmpty() }
        if (valid.isEmpty()) return
        saveToUndoStack()
        val finalStrokes = valid.map { stroke ->
            if (stroke.linkToId.isEmpty() && stroke.strokeType in HANDWRITING_TYPES) {
                val container = if (activeWritingNodeId != null) {
                    _state.value.strokes.find { it.id == activeWritingNodeId } ?: findContainerNodeForStroke(stroke)
                } else {
                    findContainerNodeForStroke(stroke)
                }
                if (container != null) stroke.copy(linkToId = container.id) else stroke
            } else stroke
        }
        _state.update { s ->
            s.copy(
                strokes = s.strokes + finalStrokes,
                currentStroke = null,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        for (finalStroke in finalStrokes) {
            if (finalStroke.strokeType in HANDWRITING_TYPES && _state.value.smartWriteEnabled && _state.value.inkTool != WhiteboardTool.MATH_PEN) {
                scheduleSmartWrite()
            }
            if (finalStroke.strokeType in HANDWRITING_TYPES && _state.value.inkTool == WhiteboardTool.MATH_PEN) {
                mathPenSessionStrokeIds.add(finalStroke.id)
                scheduleMathPen()
            }
        }
        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                for (stroke in finalStrokes) {
                    liveKitManager.publishEvent(
                        type = WhiteboardEnvelope.TYPE_COMMIT_STROKE,
                        pageIndex = activePage,
                        payloadJson = gson.toJson(CommitStrokePayload(stroke.toDto()))
                    )
                }
            }
        }
    }

    private var mathPenJob: Job? = null
    private val mathPenSessionStrokeIds = mutableListOf<String>()

    private fun scheduleMathPen() {
        if (_state.value.inkTool != WhiteboardTool.MATH_PEN) return
        mathPenJob?.cancel()
        mathPenJob = viewModelScope.launch {
            delay(2200L)
            if (!isActive) return@launch
            if (_state.value.inkTool != WhiteboardTool.MATH_PEN) return@launch

            val currentStrokes = _state.value.strokes
            val sessionStrokes = currentStrokes.filter {
                it.id in mathPenSessionStrokeIds && it.strokeType in HANDWRITING_TYPES
            }
            if (sessionStrokes.isEmpty()) {
                mathPenSessionStrokeIds.clear()
                return@launch
            }

            val cluster = clusterMathStrokes(sessionStrokes)
            if (cluster.isEmpty()) return@launch

            val totalPoints = cluster.sumOf { it.points.size }
            val bounds = unionStrokeBounds(cluster)
            if (totalPoints < 3 || (bounds.width < 25f && bounds.height < 25f)) {
                return@launch
            }

            _state.update { it.copy(equationBusy = true) }
            val latex = withTimeoutOrNull(3_500L) {
                withContext(Dispatchers.Default) { readEquation(cluster) }
            }
            if (!isActive) return@launch
            _state.update { it.copy(equationBusy = false) }

            val clean = latex?.trim().orEmpty()
            val isJunk = clean.isEmpty() || (cluster.size <= 2 && clean in setOf("/", "\\", "|", "_", "-", "c", "C", "l", "I"))
            if (!isJunk) {
                val clusterIds = cluster.map { it.id }.toSet()
                mathPenSessionStrokeIds.removeAll(clusterIds)
                placeEquation(cluster, clean, showDialog = false)
            }
        }
    }

    fun setEraserMode(mode: EraserMode) {
        _state.update {
            it.copy(
                eraserMode = mode,
                currentTool = WhiteboardTool.ERASER,
                isEraser = true
            )
        }
    }

    fun setEraserSize(size: Float) {
        _state.update {
            it.copy(
                eraserSize = size.coerceIn(8f, 80f),
                currentTool = WhiteboardTool.ERASER,
                isEraser = true
            )
        }
    }

    fun toggleEraser() {
        _state.update { it.copy(isEraser = !it.isEraser, isHighlighter = false, isShapeMode = false) }
    }

    fun toggleHighlighter() {
        _state.update { it.copy(isHighlighter = !it.isHighlighter, isEraser = false, isShapeMode = false) }
    }

    fun toggleShapeMode() {
        _state.update { it.copy(isShapeMode = !it.isShapeMode, isEraser = false, isHighlighter = false) }
    }

    fun setColor(color: Int) {
        _state.update { s ->
            val panes = if (s.splitCount > 1) {
                s.splitPanes.mapIndexed { index, pane ->
                    if (index == s.splitActive) pane.copy(color = color) else pane
                }
            } else {
                s.splitPanes
            }
            s.copy(selectedColor = color, isEraser = false, splitPanes = panes)
        }
        if (_state.value.splitCount > 1) {
            scheduleSave()
        }
    }

    fun setTextStrokeSize(strokeId: String, size: Float) {
        val clamped = size.coerceIn(TextStrokeConfig.MIN_FONT_SIZE, TextStrokeConfig.MAX_FONT_SIZE)
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokeWidth = clamped,
                strokes = s.strokes.map { stroke ->
                    if (stroke.id == strokeId) stroke.copy(strokeWidth = clamped) else stroke
                },
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
    }

    fun setStrokeWidth(width: Float) {
        val clamped = width.coerceIn(1f, 50f)
        val tool = _state.value.inkTool
        if (tool in WRITING_TOOLS) toolWidths[tool] = clamped
        if (_state.value.splitCount > 1) {
            _state.update { s ->
                val panes = s.splitPanes.mapIndexed { index, pane ->
                    if (index == s.splitActive) pane.copy(strokeWidth = clamped) else pane
                }
                s.copy(strokeWidth = clamped, splitPanes = panes)
            }
            scheduleSave()
            return
        }
        val selected = _state.value.selectedStrokeIds
        if (selected.isNotEmpty()) {
            saveToUndoStack()
            _state.update { s ->
                s.copy(
                    strokeWidth = clamped,
                    strokes = s.strokes.map { stroke ->
                        if (stroke.id in selected) stroke.copy(strokeWidth = clamped) else stroke
                    },
                    canUndo = true,
                    canRedo = false
                )
            }
            redoStack.clear()
            scheduleSave()
            return
        }
        _state.update {
            it.copy(
                strokeWidth = clamped,
                currentTool = if (it.currentTool in WRITING_TOOLS || it.currentTool == tool) tool else it.currentTool,
                isHighlighter = tool == WhiteboardTool.HIGHLIGHTER && (it.currentTool in WRITING_TOOLS || it.currentTool == tool)
            )
        }
    }

    fun nudgeStrokeWidth(delta: Float) {
        setStrokeWidth(_state.value.strokeWidth + delta)
    }

    fun updateTransform(scale: Float, offsetX: Float, offsetY: Float) {
        val clampedScale = scale.coerceIn(CanvasTransform.MIN_SCALE, CanvasTransform.MAX_SCALE)
        _state.update { it.copy(scale = clampedScale, offsetX = offsetX, offsetY = offsetY) }
    }

    fun resetTransform() {
        _state.update { it.copy(scale = 1f, offsetX = 0f, offsetY = 0f) }
    }

    fun undo() {
        if (_state.value.splitCount > 1) {
            val index = _state.value.splitActive.coerceIn(0, 5)
            val previous = paneUndo[index].removeLastOrNull() ?: return
            val current = _state.value.splitPanes.getOrNull(index)?.strokes ?: emptyList()
            paneRedo[index].addLast(current)
            setPaneStrokes(index, previous)
            return
        }
        if (undoActionStack.isEmpty()) return
        val currentStrokes = _state.value.strokes
        val action = undoActionStack.removeLastOrNull() ?: return
        when (action) {
            is CanvasUndoEntry.StrokeState -> {
                redoActionStack.add(CanvasUndoEntry.StrokeState(currentStrokes, _state.value.mathTools))
                if (redoActionStack.size > MAX_UNDO) redoActionStack.removeAt(0)
                textEditUndoCaptured = false
                _state.update { s ->
                    s.copy(
                        strokes = action.strokes,
                        mathTools = action.mathTools,
                        canUndo = undoActionStack.isNotEmpty(),
                        canRedo = true,
                        smartWriteOffer = null,
                        smartWriteWarning = null,
                        editingTextId = null
                    )
                }
                while (pageMathTools.size <= activePage) pageMathTools.add(emptyList())
                if (activePage in pageMathTools.indices) {
                    pageMathTools[activePage] = action.mathTools
                }
                pages[activePage] = action.strokes
                scheduleSave()
            }
            is CanvasUndoEntry.DeletedPage -> {
                commitActivePage()
                redoActionStack.add(
                    CanvasUndoEntry.DeletedPage(
                        index = action.index,
                        strokes = action.strokes,
                        title = action.title,
                        backgroundKey = action.backgroundKey,
                        customBackgroundUri = action.customBackgroundUri,
                        previousActivePage = activePage
                    )
                )
                if (redoActionStack.size > MAX_UNDO) redoActionStack.removeAt(0)
                val insertIndex = action.index.coerceIn(0, pages.size)
                pages.add(insertIndex, action.strokes)
                pageTitles.add(insertIndex, action.title)
                pageBackgroundKeys.add(insertIndex, action.backgroundKey)
                pageCustomBackgroundUris.add(insertIndex, action.customBackgroundUri)
                switchTo(insertIndex, clearPageUndo = false)
                _state.update { s ->
                    s.copy(
                        canUndo = undoActionStack.isNotEmpty(),
                        canRedo = true
                    )
                }
                scheduleSave()
            }
        }
        mathPenJob?.cancel()
        mathPenSessionStrokeIds.clear()
        scheduleSave()
    }

    fun redo() {
        if (_state.value.splitCount > 1) {
            val index = _state.value.splitActive.coerceIn(0, 5)
            val next = paneRedo[index].removeLastOrNull() ?: return
            val current = _state.value.splitPanes.getOrNull(index)?.strokes ?: emptyList()
            paneUndo[index].addLast(current)
            setPaneStrokes(index, next)
            return
        }
        if (redoActionStack.isEmpty()) return
        val currentStrokes = _state.value.strokes
        val action = redoActionStack.removeLastOrNull() ?: return
        when (action) {
            is CanvasUndoEntry.StrokeState -> {
                undoActionStack.add(CanvasUndoEntry.StrokeState(currentStrokes, _state.value.mathTools))
                if (undoActionStack.size > MAX_UNDO) undoActionStack.removeAt(0)
                textEditUndoCaptured = false
                _state.update { s ->
                    s.copy(
                        strokes = action.strokes,
                        mathTools = action.mathTools,
                        canUndo = true,
                        canRedo = redoActionStack.isNotEmpty(),
                        smartWriteOffer = null,
                        smartWriteWarning = null,
                        editingTextId = null
                    )
                }
                while (pageMathTools.size <= activePage) pageMathTools.add(emptyList())
                if (activePage in pageMathTools.indices) {
                    pageMathTools[activePage] = action.mathTools
                }
                pages[activePage] = action.strokes
                scheduleSave()
            }
            is CanvasUndoEntry.DeletedPage -> {
                commitActivePage()
                undoActionStack.add(
                    CanvasUndoEntry.DeletedPage(
                        index = action.index,
                        strokes = action.strokes,
                        title = action.title,
                        backgroundKey = action.backgroundKey,
                        customBackgroundUri = action.customBackgroundUri,
                        previousActivePage = activePage
                    )
                )
                if (undoActionStack.size > MAX_UNDO) undoActionStack.removeAt(0)
                if (action.index in pages.indices) {
                    pages.removeAt(action.index)
                    pageTitles.removeAt(action.index)
                    pageBackgroundKeys.removeAt(action.index)
                    pageCustomBackgroundUris.removeAt(action.index)
                    activePage = activePage.coerceIn(0, pages.lastIndex)
                    switchTo(activePage, clearPageUndo = false)
                }
                _state.update { s ->
                    s.copy(
                        canUndo = true,
                        canRedo = redoActionStack.isNotEmpty()
                    )
                }
                scheduleSave()
            }
        }
    }

    fun clearCanvas() {
        clearLaser()
        if (_state.value.splitCount > 1) {
            val index = _state.value.splitActive.coerceIn(0, 5)
            val pane = _state.value.splitPanes.getOrNull(index) ?: return
            if (pane.strokes.isEmpty()) return
            beginPaneEdit(index)
            setPaneStrokes(index, emptyList())
            return
        }
        val hasContent = _state.value.strokes.isNotEmpty() || _state.value.mathTools.isNotEmpty() || _state.value.document != null
        if (!hasContent) return

        saveToUndoStack()

        pdfOcrJob?.cancel()
        pdfOcrJob = null
        renderJob?.cancel()
        renderJob = null
        clearRenderedPages()
        activeDocumentSession?.close()
        activeDocumentSession = null
        _pageBitmap.value = null
        plainPages = null

        if (activePage in pages.indices) {
            pages[activePage] = emptyList()
        }

        _state.update { s ->
            s.copy(
                strokes = emptyList(),
                document = null,
                currentStroke = null,
                selectedStrokeIds = emptySet(),
                mathTools = emptyList(),
                documentFrameX = 0f,
                documentFrameY = 0f,
                documentFrameScale = 1f,
                isPdfOcrActive = false,
                pdfOcrCurrentPage = 0,
                pdfOcrTotalPages = 0,
                pdfOcrDocument = null,
                showPdfSearchPanel = false,
                pdfSearchQuery = "",
                editingTextId = null,
                canUndo = true,
                canRedo = false
            )
        }
        while (pageMathTools.size <= activePage) pageMathTools.add(emptyList())
        if (activePage in pageMathTools.indices) {
            pageMathTools[activePage] = emptyList()
        }
        mathPenJob?.cancel()
        mathPenSessionStrokeIds.clear()
        redoStack.clear()
        scheduleSave()
        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_CLEAR_PAGE,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(ClearPagePayload(activePage))
                )
            }
        }
    }

    /**
     * Cleans everything across the active canvas (drawings, pen strokes, shapes, geometry tools, images, etc.).
     */
    fun cleanCanvasExceptPen() {
        clearCanvas()
    }

    /**
     * Replaces the current page after an eraser gesture.
     * One undo step restores the page as it was before the gesture.
     */
    fun commitErasedStrokes(updated: List<Stroke>) {
        if (updated === _state.value.strokes) return
        val previousStrokes = _state.value.strokes
        val removedIds = previousStrokes.map { it.id }.toSet() - updated.map { it.id }.toSet()
        saveToUndoStack()
        _state.update { s ->
            s.copy(
                strokes = updated,
                currentStroke = null,
                canUndo = true,
                canRedo = false
            )
        }
        redoStack.clear()
        scheduleSave()
        if (removedIds.isNotEmpty() && _state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_ERASE_STROKE,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(EraseStrokesPayload(removedIds.toList()))
                )
            }
        }
    }

    fun updateTitleAndSubtitle(newTitle: String, newSubtitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val noteId = _state.value.noteId
            if (noteId.isNotEmpty()) {
                val note = noteRepository.getNoteById(noteId)
                if (note != null) {
                    val updatedNote = note.copy(title = newTitle, subtitle = newSubtitle, updatedAt = System.currentTimeMillis())
                    noteRepository.updateNote(updatedNote)
                    withContext(Dispatchers.Main) {
                        _state.update { it.copy(noteTitle = newTitle, noteSubtitle = newSubtitle) }
                    }
                }
            }
        }
    }

    fun updateTitle(newTitle: String) {
        updateTitleAndSubtitle(newTitle, _state.value.noteSubtitle)
    }

    private fun legacyUpdateTitle(newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val noteId = _state.value.noteId
            if (noteId.isNotEmpty()) {
                val note = noteRepository.getNoteById(noteId)
                if (note != null) {
                    val updatedNote = note.copy(title = newTitle, updatedAt = System.currentTimeMillis())
                    noteRepository.updateNote(updatedNote)
                    withContext(Dispatchers.Main) {
                        _state.update { it.copy(noteTitle = newTitle) }
                    }
                }
            }
        }
    }

    fun deleteNote(onDeleted: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val noteId = _state.value.noteId
            if (noteId.isNotEmpty()) {
                val note = noteRepository.getNoteById(noteId)
                if (note != null) {
                    noteRepository.deleteNote(note)
                    val strokesFile = File(context.filesDir, "strokes_$noteId.json")
                    if (strokesFile.exists()) strokesFile.delete()
                    val boardFile = File(context.filesDir, "board_$noteId.json")
                    if (boardFile.exists()) boardFile.delete()
                    withContext(Dispatchers.Main) { onDeleted() }
                }
            }
        }
    }

    private fun saveToUndoStack() {
        undoActionStack.add(CanvasUndoEntry.StrokeState(_state.value.strokes, _state.value.mathTools))
        if (undoActionStack.size > MAX_UNDO) undoActionStack.removeAt(0)
        undoStack.add(_state.value.strokes)
        if (undoStack.size > MAX_UNDO) undoStack.removeAt(0)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(1500)
            persistSnapshot()
        }
    }

    private fun ensureAutoSave() {
        if (autoSaveJob?.isActive == true) return
        autoSaveJob = viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                persistSnapshot()
            }
        }
    }

    suspend fun saveNow() {
        saveJob?.cancel()
        persistSnapshot()
    }

    private suspend fun persistSnapshot() {
        val noteId = _state.value.noteId
        if (noteId.isEmpty()) return
        commitActivePage()
        syncPageMetadataLists()
        val snapshot = BoardSnapshot(
            activePage = activePage,
            showGrid = _state.value.showGrid,
            darkMode = _state.value.isDarkCanvas,
            scale = _state.value.scale,
            offsetX = _state.value.offsetX,
            offsetY = _state.value.offsetY,
            pages = pages.mapIndexed { index, strokes ->
                PageSnapshot(
                    strokes = strokes.map { it.toDto() },
                    title = pageTitles.getOrNull(index),
                    backgroundKey = pageBackgroundKeys.getOrNull(index),
                    customBackgroundUri = pageCustomBackgroundUris.getOrNull(index),
                    customBackgroundColor = pageCustomBackgroundColors.getOrNull(index)
                )
            },
            documentPath = _state.value.document?.path,
            documentName = _state.value.document?.name,
            documentKind = _state.value.document?.kind?.name,
            plainPages = plainPages?.map { strokes -> PageSnapshot(strokes.map { it.toDto() }) },
            splitCount = _state.value.splitCount.takeIf { it > 1 },
            splitWeights = _state.value.splitWeights.takeIf { _state.value.splitCount > 1 },
            splitPanes = if (_state.value.splitCount > 1) _state.value.splitPanes.map { it.toSnapshot() } else null,
            splitActive = _state.value.splitActive.takeIf { _state.value.splitCount > 1 },
            pageTitles = pageTitles.toList(),
            inkSampleGapMm = _state.value.inkSampleGapMm,
            secondaryColor = _state.value.secondaryColor,
            secondaryStrokeWidth = _state.value.secondaryStrokeWidth,
            pdfOcrJson = _state.value.pdfOcrDocument?.let { gson.toJson(it) },
            documentFrameX = _state.value.documentFrameX,
            documentFrameY = _state.value.documentFrameY,
            documentFrameScale = _state.value.documentFrameScale,
            palmEraserEnabled = _state.value.palmEraserEnabled,
            restrictEraserToSelection = _state.value.restrictEraserToSelection
        )
        val boardJson = gson.toJson(snapshot)
        val activeJson = gson.toJson(snapshot.pages.getOrElse(activePage) { PageSnapshot() }.strokes)
        val timestamp = System.currentTimeMillis()
        withContext(Dispatchers.IO) {
            try {
                File(context.filesDir, "board_$noteId.json").writeText(boardJson)
                File(context.filesDir, "strokes_$noteId.json").writeText(activeJson)
                noteRepository.updateNoteTimestamp(noteId, timestamp)
            } catch (e: Exception) {
                _state.update { it.copy(errorMessage = "Failed to save note: ${e.message}") }
            }
        }
    }

    private fun readBoard(noteId: String): BoardSnapshot {
        val boardFile = File(context.filesDir, "board_$noteId.json")
        if (boardFile.exists() && boardFile.length() <= 20_000_000L) {
            try {
                val type = object : TypeToken<BoardSnapshot>() {}.type
                val parsed: BoardSnapshot? = gson.fromJson(boardFile.readText(), type)
                if (parsed != null && parsed.pages.isNotEmpty()) {
                    return parsed.copy(fromFile = true)
                }
            } catch (_: Exception) {
            }
        }
        val strokesFile = File(context.filesDir, "strokes_$noteId.json")
        if (strokesFile.exists() && strokesFile.length() <= 10_000_000L) {
            try {
                val type = object : TypeToken<List<StrokeDto>>() {}.type
                val dtos: List<StrokeDto> = gson.fromJson(strokesFile.readText(), type) ?: emptyList()
                return BoardSnapshot(pages = listOf(PageSnapshot(dtos.take(10000))))
            } catch (_: Exception) {
            }
        }
        return BoardSnapshot()
    }

    override fun onCleared() {
        val noteId = _state.value.noteId
        if (noteId.isNotEmpty()) {
            try {
                commitActivePage()
                syncPageMetadataLists()
                val snapshot = BoardSnapshot(
                    activePage = activePage,
                    showGrid = _state.value.showGrid,
                    darkMode = _state.value.isDarkCanvas,
                    scale = _state.value.scale,
                    offsetX = _state.value.offsetX,
                    offsetY = _state.value.offsetY,
                    pages = pages.mapIndexed { index, strokes ->
                        PageSnapshot(
                            strokes = strokes.map { it.toDto() },
                            title = pageTitles.getOrNull(index),
                            backgroundKey = pageBackgroundKeys.getOrNull(index),
                            customBackgroundUri = pageCustomBackgroundUris.getOrNull(index)
                        )
                    },
                    documentPath = _state.value.document?.path,
                    documentName = _state.value.document?.name,
                    documentKind = _state.value.document?.kind?.name,
                    plainPages = plainPages?.map { strokes -> PageSnapshot(strokes.map { it.toDto() }) },
                    splitCount = _state.value.splitCount.takeIf { it > 1 },
                    splitWeights = _state.value.splitWeights.takeIf { _state.value.splitCount > 1 },
                    splitPanes = if (_state.value.splitCount > 1) _state.value.splitPanes.map { it.toSnapshot() } else null,
                    splitActive = _state.value.splitActive.takeIf { _state.value.splitCount > 1 },
                    pageTitles = pageTitles.toList()
                )
                File(context.filesDir, "board_$noteId.json").writeText(gson.toJson(snapshot))
            } catch (_: Exception) {
            }
        }
        activeDocumentSession?.close()
        activeDocumentSession = null
        stopLiveSession()
        super.onCleared()
    }

    private var isErasingActive = false

    fun eraseAt(worldPoint: Offset, thresholdRadius: Float = 24f): Boolean {
        val currentStrokes = _state.value.strokes
        if (currentStrokes.isEmpty()) return false

        val remaining = currentStrokes.filterNot { stroke ->
            CanvasTransform.strokeIntersectsPoint(stroke, worldPoint, thresholdRadius)
        }

        if (remaining.size != currentStrokes.size) {
            val erasedIds = currentStrokes.map { it.id }.toSet() - remaining.map { it.id }.toSet()
            val cleaned = remaining.filterNot { stroke ->
                stroke.strokeType == StrokeType.CONNECTOR && (stroke.linkFromId in erasedIds || stroke.linkToId in erasedIds)
            }
            if (!isErasingActive) {
                saveToUndoStack()
                isErasingActive = true
            }
            _state.update { s ->
                s.copy(
                    strokes = cleaned,
                    canUndo = true,
                    canRedo = false
                )
            }
            redoStack.clear()
            scheduleSave()
            return true
        }
        return false
    }

    fun finishErasing() {
        isErasingActive = false
    }

    fun fitToContent(viewportWidth: Float, viewportHeight: Float) {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return
        val doc = _state.value.document
        if (doc != null) {
            resetDocumentFrame()
            val pw = if (doc.pageWidth > 1f) doc.pageWidth else (_pageBitmap.value?.width?.toFloat() ?: 1600f)
            val ph = if (doc.pageHeight > 1f) doc.pageHeight else (_pageBitmap.value?.height?.toFloat() ?: 2262f)
            val fitted = fitDocument(pw, ph, viewportWidth, viewportHeight)
            _state.update {
                it.copy(
                    scale = fitted.first,
                    offsetX = fitted.second,
                    offsetY = fitted.third
                )
            }
            return
        }
        val contentBounds = CanvasTransform.calculateContentBounds(_state.value.strokes)
        val (targetScale, targetX, targetY) = CanvasTransform.calculateFitTransform(
            contentBounds = contentBounds,
            viewportSize = androidx.compose.ui.geometry.Size(viewportWidth, viewportHeight),
            paddingPx = 80f
        )
        _state.update { it.copy(scale = targetScale, offsetX = targetX, offsetY = targetY) }
    }

    fun exportAsPng(context: Context, onExported: (Uri) -> Unit) {
        viewModelScope.launch(Dispatchers.Default) {
            val strokes = _state.value.strokes
            val contentBounds = CanvasTransform.calculateContentBounds(strokes)

            var bitmapWidth = 2048
            var bitmapHeight = 1536
            var scaleFactor = 1f
            var transX = 0f
            var transY = 0f

            if (contentBounds != null && contentBounds.width > 0 && contentBounds.height > 0) {
                val padding = 100f
                val paddedWidth = contentBounds.width + padding * 2
                val paddedHeight = contentBounds.height + padding * 2

                val maxDim = 3840f
                val fitScale = kotlin.math.min(1f, maxDim / kotlin.math.max(paddedWidth, paddedHeight))
                bitmapWidth = (paddedWidth * fitScale).toInt().coerceIn(800, 4096)
                bitmapHeight = (paddedHeight * fitScale).toInt().coerceIn(600, 4096)

                scaleFactor = bitmapWidth.toFloat() / paddedWidth
                transX = -(contentBounds.left - padding) * scaleFactor
                transY = -(contentBounds.top - padding) * scaleFactor
            }

            val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)

            val bgArgb = when (_state.value.canvasBackground) {
                CanvasBackground.DARK -> 0xFF171717.toInt()
                CanvasBackground.GRAPH -> 0xFFF7FBFF.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
            canvas.drawColor(bgArgb)

            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                style = android.graphics.Paint.Style.STROKE
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }

            strokes.forEach { stroke ->
                val pointsList = stroke.points
                if (pointsList.size >= 2) {
                    paint.color = if (stroke.isHighlighter) {
                        val c = Color(stroke.colorValue).copy(alpha = 0.4f)
                        c.toArgb()
                    } else {
                        stroke.colorValue
                    }
                    paint.strokeWidth = stroke.strokeWidth * scaleFactor

                    val path = android.graphics.Path()
                    val p0x = pointsList[0].x * scaleFactor + transX
                    val p0y = pointsList[0].y * scaleFactor + transY
                    path.moveTo(p0x, p0y)
                    for (i in 1 until pointsList.size) {
                        val px = pointsList[i].x * scaleFactor + transX
                        val py = pointsList[i].y * scaleFactor + transY
                        path.lineTo(px, py)
                    }
                    canvas.drawPath(path, paint)
                }
            }

            val filename = "avitrisphere_${_state.value.noteTitle.replace(" ", "_")}_${System.currentTimeMillis()}.png"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/AvitriSphare")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            uri?.let {
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                bitmap.recycle()
                withContext(Dispatchers.Main) { onExported(it) }
            } ?: bitmap.recycle()
        }
    }

    fun setCanvasBackground(background: CanvasBackground) {
        val toDark = background == CanvasBackground.DARK
        val wasDark = _state.value.isDarkCanvas
        if (toDark != wasDark) {
            applyThemeChange(toDark = toDark, background = background)
            return
        }

        syncPageMetadataLists()
        if (activePage in pageBackgroundKeys.indices) {
            pageBackgroundKeys[activePage] = background.key
        }

        _state.update {
            it.copy(
                canvasBackground = background,
                isDarkCanvas = toDark,
                pageBackgroundKeys = pageBackgroundKeys.toList()
            )
        }

        val noteId = _state.value.noteId
        if (noteId.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val note = noteRepository.getNoteById(noteId)
                    if (note != null) {
                        val updatedNote = note.copy(
                            canvasBackground = background,
                            updatedAt = System.currentTimeMillis()
                        )
                        noteRepository.updateNote(updatedNote)
                    }
                } catch (e: Exception) {
                    _state.update { it.copy(errorMessage = "Failed to update background: ${e.message}") }
                }
            }
        }
        scheduleSave()
    }

    private fun applyThemeChange(toDark: Boolean, background: CanvasBackground) {
        commitActivePage()
        saveToUndoStack()
        redoStack.clear()
        if (pages.isEmpty()) pages.add(emptyList())
        val remappedPages = pages.map { page -> CanvasInkTheme.remapStrokesForTheme(page, toDark) }
        pages.clear()
        pages.addAll(remappedPages)
        val activeStrokes = remappedPages.getOrElse(activePage) { emptyList() }

        syncPageMetadataLists()
        for (i in pageBackgroundKeys.indices) {
            val oldBg = CanvasBackground.fromKey(pageBackgroundKeys[i])
            if (toDark) {
                if (oldBg != CanvasBackground.DARK) {
                    pageBackgroundKeys[i] = CanvasBackground.DARK.key
                }
            } else {
                if (oldBg == CanvasBackground.DARK) {
                    pageBackgroundKeys[i] = CanvasBackground.DOTTED.key
                }
            }
        }

        _state.update { s ->
            s.copy(
                isDarkCanvas = toDark,
                canvasBackground = background,
                pageBackgroundKeys = pageBackgroundKeys.toList(),
                selectedColor = CanvasInkTheme.penColorForTheme(s.selectedColor, toDark),
                strokes = activeStrokes,
                pagePreviews = pages.toList(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
        val noteId = _state.value.noteId
        if (noteId.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                val note = noteRepository.getNoteById(noteId) ?: return@launch
                noteRepository.updateNote(
                    note.copy(canvasBackground = background, updatedAt = System.currentTimeMillis())
                )
            }
        }
        scheduleSave()
    }

    fun startLiveSession(targetSessionId: String? = null) {
        viewModelScope.launch {
            val sessionStore = PanelSessionStore(context)
            val snapshot = sessionStore.snapshot()
            val selectedTarget = _state.value.selectedLiveClass
            val resolvedClassId = selectedTarget?.id?.ifBlank { null }
                ?: snapshot.classroomId?.ifBlank { null }
                ?: targetSessionId?.ifBlank { null }

            if (resolvedClassId == null) {
                Log.w("CanvasViewModel", "Cannot start Live session without a classroomId")
                _state.update {
                    it.copy(errorMessage = "Select a class before starting Live.")
                }
                return@launch
            }

            val resolvedSessionId = targetSessionId?.ifBlank { null } ?: resolvedClassId
            val resolvedSubject = selectedTarget?.subject?.ifBlank { null }
                ?: snapshot.teacher?.subject?.ifBlank { null }

            _state.update {
                it.copy(
                    isLiveCollabActive = true,
                    collabRoomId = resolvedSessionId,
                    connectedCollaborators = listOf(snapshot.teacher?.name ?: (it.userName + " (You)"))
                )
            }

            if (liveKitTokenProvider is WebApiLiveKitTokenProvider) {
                liveKitTokenProvider.startLiveClassSession(
                    sessionId = resolvedSessionId,
                    classId = resolvedClassId,
                    subject = resolvedSubject
                ).onFailure { err ->
                    Log.w("CanvasViewModel", "Backend session/start failed for $resolvedSessionId: ${err.message}")
                }
            }

            val tokenResult = liveKitTokenProvider.getSessionToken(
                sessionId = resolvedSessionId,
                identity = "teacher-${snapshot.teacher?.id ?: "board"}:board",
                isHost = true
            )

            val sessionInfo = tokenResult.getOrElse { error ->
                Log.e("CanvasViewModel", "Failed to obtain LiveKit token for $resolvedSessionId: ${error.message}")
                _state.update {
                    it.copy(
                        errorMessage = "LiveKit token failure: ${error.message}"
                    )
                }
                return@launch
            }

            val connectResult = liveKitManager.connect(sessionInfo)
            if (connectResult.isFailure) {
                val err = connectResult.exceptionOrNull()?.message ?: "Unknown error"
                Log.e("CanvasViewModel", "LiveKit connection failed: $err")
                _state.update {
                    it.copy(
                        isLiveCollabActive = false,
                        collabRoomId = "",
                        errorMessage = "LiveKit connection failed: $err"
                    )
                }
                return@launch
            }

            observeLiveKitSyncEvents()
            observeStudentJoinedEvents()

            // Automatically turn on the teacher's microphone for Whiteboard Live audio
            val micResult = liveKitManager.setMicrophoneEnabled(true)
            _state.update { it.copy(isMicEnabled = micResult.getOrDefault(false)) }
            if (micResult.isFailure) {
                Log.w("CanvasViewModel", "Microphone could not auto-enable: ${micResult.exceptionOrNull()?.message}")
            }

            // Transmit initial board snapshot so newly joined participants synchronize
            commitActivePage()
            val initSnapshot = buildCurrentSnapshot()
            liveKitManager.publishSnapshot(initSnapshot)
        }
    }

    fun toggleMicrophone() {
        setMicrophoneEnabled(!_state.value.isMicEnabled)
    }

    fun setMicrophoneEnabled(enabled: Boolean) {
        if (!_state.value.isLiveCollabActive) return
        viewModelScope.launch {
            val result = liveKitManager.setMicrophoneEnabled(enabled)
            _state.update {
                it.copy(isMicEnabled = result.getOrDefault(false))
            }
        }
    }

    fun stopLiveSession() {
        val activeRoomId = _state.value.collabRoomId
        liveKitSyncJob?.cancel()
        liveKitSyncJob = null
        studentJoinedJob?.cancel()
        studentJoinedJob = null

        liveKitManager.disconnect()

        if (activeRoomId.isNotBlank() && liveKitTokenProvider is WebApiLiveKitTokenProvider) {
            viewModelScope.launch {
                liveKitTokenProvider.endLiveClassSession(activeRoomId)
            }
        }

        _state.update {
            it.copy(
                isLiveCollabActive = false,
                collabRoomId = "",
                connectedCollaborators = emptyList(),
                joinedStudents = emptyList(),
                raisedHandsQueue = emptyList(),
                liveComments = emptyList(),
                unreadCommentsCount = 0,
                showRaisedHandsPane = false,
                showLiveComments = false,
                showStudentsPane = false,
                raiseHandCenterPopup = null,
                activePoll = null,
                showPollResults = false,
                isMicEnabled = false
            )
        }
    }

    private fun buildCurrentSnapshot(): InitSyncPayload {
        commitActivePage()
        return InitSyncPayload(
            activePage = activePage,
            pages = pages.map { page -> page.map { it.toDto() } },
            pageTitles = pageTitles.toList(),
            backgroundKeys = pageBackgroundKeys.toList(),
            scale = _state.value.scale,
            offsetX = _state.value.offsetX,
            offsetY = _state.value.offsetY
        )
    }

    private fun observeStudentJoinedEvents() {
        studentJoinedJob?.cancel()
        studentJoinedJob = viewModelScope.launch {
            liveKitManager.studentJoinedEvents.collect { studentIdentity ->
                Log.i("CanvasViewModel", "Participant joined: $studentIdentity, transmitting recovery snapshot")
                val hostId = liveKitManager.currentSession.value?.actualIdentity
                if (studentIdentity != hostId && !liveKitManager.isStudentRemoved(studentIdentity)) {
                    _state.update { s ->
                        if (s.joinedStudents.any { it.studentId == studentIdentity }) s
                        else s.copy(
                            joinedStudents = s.joinedStudents + com.avitrisphare.whiteboard.data.livekit.model.StudentParticipant(
                                studentId = studentIdentity,
                                studentName = studentIdentity.removePrefix("student-").ifBlank { studentIdentity }
                            )
                        )
                    }
                }
                val snapshot = buildCurrentSnapshot()
                liveKitManager.publishSnapshot(snapshot, targetIdentity = studentIdentity)
            }
        }
    }

    private fun observeLiveKitSyncEvents() {
        liveKitSyncJob?.cancel()
        liveKitSyncJob = viewModelScope.launch {
            liveKitManager.syncEvents.collect { envelope ->
                handleRemoteSyncEvent(envelope)
            }
        }
    }

    private fun handleRemoteSyncEvent(envelope: WhiteboardEnvelope) {
        when (envelope.type) {
            WhiteboardEnvelope.TYPE_COMMIT_STROKE -> {
                val payload = try {
                    gson.fromJson(envelope.payload, CommitStrokePayload::class.java)
                } catch (_: Exception) {
                    null
                } ?: return
                val stroke = payload.stroke.toDomain()
                val targetPage = envelope.pageIndex
                if (targetPage == activePage) {
                    _state.update { s ->
                        val updated = s.strokes + stroke
                        if (activePage in pages.indices) pages[activePage] = updated
                        s.copy(strokes = updated)
                    }
                } else if (targetPage in pages.indices) {
                    pages[targetPage] = pages[targetPage] + stroke
                }
            }
            WhiteboardEnvelope.TYPE_ERASE_STROKE -> {
                val payload = try {
                    gson.fromJson(envelope.payload, EraseStrokesPayload::class.java)
                } catch (_: Exception) {
                    null
                } ?: return
                val idsToRemove = payload.strokeIds.toSet()
                val targetPage = envelope.pageIndex
                if (targetPage == activePage) {
                    _state.update { s ->
                        val updated = s.strokes.filterNot { it.id in idsToRemove }
                        if (activePage in pages.indices) pages[activePage] = updated
                        s.copy(strokes = updated)
                    }
                } else if (targetPage in pages.indices) {
                    pages[targetPage] = pages[targetPage].filterNot { it.id in idsToRemove }
                }
            }
            WhiteboardEnvelope.TYPE_CLEAR_PAGE -> {
                val targetPage = envelope.pageIndex
                if (targetPage == activePage) {
                    _state.update { s ->
                        if (activePage in pages.indices) pages[activePage] = emptyList()
                        s.copy(strokes = emptyList())
                    }
                } else if (targetPage in pages.indices) {
                    pages[targetPage] = emptyList()
                }
            }
            WhiteboardEnvelope.TYPE_PAGE_NAV -> {
                val targetPage = envelope.pageIndex
                if (targetPage in pages.indices && targetPage != activePage) {
                    switchTo(targetPage, clearPageUndo = false)
                }
            }
            WhiteboardEnvelope.TYPE_INIT_SYNC -> {
                val snapshot = try {
                    gson.fromJson(envelope.payload, InitSyncPayload::class.java)
                } catch (_: Exception) {
                    null
                } ?: return
                applyRemoteSnapshot(snapshot)
            }
            WhiteboardEnvelope.TYPE_POLL_VOTE -> {
                val payload = try {
                    gson.fromJson(envelope.payload, com.avitrisphare.whiteboard.data.livekit.model.VotePayload::class.java)
                } catch (_: Exception) {
                    null
                } ?: return
                handleIncomingVote(payload)
            }
            WhiteboardEnvelope.TYPE_RAISE_HAND -> {
                val payload = try {
                    gson.fromJson(envelope.payload, com.avitrisphare.whiteboard.data.livekit.model.RaiseHandPayload::class.java)
                } catch (_: Exception) {
                    null
                } ?: return
                handleIncomingRaiseHand(payload)
            }
            WhiteboardEnvelope.TYPE_LIVE_COMMENT -> {
                val payload = try {
                    gson.fromJson(envelope.payload, com.avitrisphare.whiteboard.data.livekit.model.LiveCommentPayload::class.java)
                } catch (_: Exception) {
                    null
                } ?: return
                handleIncomingComment(payload)
            }
            WhiteboardEnvelope.TYPE_STUDENT_HELLO -> {
                val payload = try {
                    gson.fromJson(envelope.payload, com.avitrisphare.whiteboard.data.livekit.model.StudentHelloPayload::class.java)
                } catch (_: Exception) {
                    null
                } ?: return
                handleStudentHello(payload)
            }
        }
    }

    private fun applyRemoteSnapshot(snapshot: InitSyncPayload) {
        pages.clear()
        for (pageDtos in snapshot.pages) {
            pages.add(pageDtos.map { it.toDomain() })
        }
        if (pages.isEmpty()) pages.add(emptyList())

        pageTitles.clear()
        pageTitles.addAll(snapshot.pageTitles.ifEmpty { listOf("Page 1") })
        pageBackgroundKeys.clear()
        pageBackgroundKeys.addAll(snapshot.backgroundKeys.ifEmpty { listOf(CanvasBackground.DOTTED.key) })

        val targetPage = snapshot.activePage.coerceIn(0, pages.size - 1)
        activePage = targetPage
        val currentStrokes = pages.getOrElse(targetPage) { emptyList() }

        _state.update { s ->
            s.copy(
                strokes = currentStrokes,
                currentStroke = null,
                pageIndex = targetPage,
                pageCount = pages.size,
                scale = snapshot.scale,
                offsetX = snapshot.offsetX,
                offsetY = snapshot.offsetY
            )
        }
    }

    fun setPollDialogVisible(visible: Boolean) {
        _state.update { it.copy(showPollDialog = visible) }
    }

    fun setPollResultsVisible(visible: Boolean) {
        _state.update { it.copy(showPollResults = visible) }
    }

    fun setRaisedHandsPaneVisible(visible: Boolean) {
        _state.update { it.copy(showRaisedHandsPane = visible) }
    }

    fun createAndBroadcastPoll(
        question: String,
        options: List<String>,
        correctOptionIndex: Int? = null
    ) {
        if (question.isBlank() || options.size < 2) return
        val pollOptions = options.filter { it.isNotBlank() }.map { text ->
            com.avitrisphare.whiteboard.data.livekit.model.PollOption(
                id = UUID.randomUUID().toString(),
                text = text.trim(),
                voteCount = 0
            )
        }
        val correctId = correctOptionIndex?.let { pollOptions.getOrNull(it)?.id }
        val newPoll = com.avitrisphare.whiteboard.data.livekit.model.PollData(
            id = UUID.randomUUID().toString(),
            question = question.trim(),
            options = pollOptions,
            correctOptionId = correctId,
            isClosed = false,
            totalVotes = 0
        )
        _state.update {
            it.copy(
                activePoll = newPoll,
                showPollDialog = false,
                showPollResults = true
            )
        }
        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_POLL_CREATE,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(com.avitrisphare.whiteboard.data.livekit.model.CreatePollPayload(newPoll))
                )
            }
        }
    }

    fun closeActivePoll() {
        val currentPoll = _state.value.activePoll ?: return
        val closedPoll = currentPoll.copy(isClosed = true)
        _state.update { it.copy(activePoll = closedPoll) }

        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_POLL_CLOSE,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(com.avitrisphare.whiteboard.data.livekit.model.ClosePollPayload(closedPoll.id))
                )
            }
        }
    }

    private val studentVotesRecorded = mutableMapOf<String, String>() // studentId -> optionId

    private fun handleIncomingVote(vote: com.avitrisphare.whiteboard.data.livekit.model.VotePayload) {
        val currentPoll = _state.value.activePoll ?: return
        if (currentPoll.id != vote.pollId || currentPoll.isClosed) return

        // Ensure 1 vote per student
        if (studentVotesRecorded.containsKey(vote.studentId)) return
        studentVotesRecorded[vote.studentId] = vote.optionId

        val updatedOptions = currentPoll.options.map { option ->
            if (option.id == vote.optionId) {
                option.copy(voteCount = option.voteCount + 1)
            } else {
                option
            }
        }
        val updatedPoll = currentPoll.copy(
            options = updatedOptions,
            totalVotes = currentPoll.totalVotes + 1
        )
        _state.update { it.copy(activePoll = updatedPoll) }
    }

    private var raiseHandPopupJob: Job? = null
    private val lastCommentAtByStudent = mutableMapOf<String, Long>()

    fun setLivePanelVisible(visible: Boolean) {
        _state.update { it.copy(showLivePanel = visible) }
        if (visible && _state.value.availableLiveClasses.isEmpty()) {
            loadAvailableLiveClasses()
        }
    }

    fun selectLiveClass(target: com.avitrisphare.whiteboard.data.remote.LiveClassTarget) {
        if (_state.value.isLiveCollabActive) return
        _state.update { it.copy(selectedLiveClass = target) }
    }

    private fun loadAvailableLiveClasses() {
        viewModelScope.launch {
            val snapshot = PanelSessionStore(context).snapshot()
            val token = snapshot.teacher?.accessToken.orEmpty()
            val remoteClasses = panelApi.loadTeacherClasses(token)
            val panelBound = snapshot.classroomId?.takeIf { it.isNotBlank() }?.let { cid ->
                com.avitrisphare.whiteboard.data.remote.LiveClassTarget(
                    id = cid,
                    name = snapshot.classroomName,
                    subject = snapshot.teacher?.subject.orEmpty()
                )
            }
            val combined = buildList {
                if (panelBound != null && remoteClasses.none { it.id == panelBound.id }) {
                    add(panelBound)
                }
                addAll(remoteClasses)
            }
            _state.update { s ->
                s.copy(
                    availableLiveClasses = combined,
                    selectedLiveClass = s.selectedLiveClass ?: panelBound ?: combined.firstOrNull()
                )
            }
        }
    }

    fun toggleLiveComments() {
        _state.update { s ->
            val next = !s.showLiveComments
            s.copy(
                showLiveComments = next,
                unreadCommentsCount = if (next) 0 else s.unreadCommentsCount
            )
        }
    }

    fun toggleStudentsPane() {
        _state.update { it.copy(showStudentsPane = !it.showStudentsPane) }
    }

    fun clearLiveComments() {
        _state.update { it.copy(liveComments = emptyList(), unreadCommentsCount = 0) }
    }

    fun dismissRaiseHandPopup() {
        raiseHandPopupJob?.cancel()
        _state.update { it.copy(raiseHandCenterPopup = null) }
    }

    fun removeStudentFromClass(studentId: String) {
        liveKitManager.blockAndRemoveStudent(studentId)
        _state.update { s ->
            s.copy(
                joinedStudents = s.joinedStudents.filterNot { it.studentId == studentId },
                raisedHandsQueue = s.raisedHandsQueue.filterNot { it.studentId == studentId },
                raiseHandCenterPopup = if (s.raiseHandCenterPopup?.studentId == studentId) null else s.raiseHandCenterPopup
            )
        }
        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_REMOVE_STUDENT,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(
                        com.avitrisphare.whiteboard.data.livekit.model.RemoveStudentPayload(
                            studentId = studentId,
                            reason = "Removed from class by teacher"
                        )
                    ),
                    targetIdentity = studentId
                )
            }
        }
    }

    private fun handleIncomingComment(comment: com.avitrisphare.whiteboard.data.livekit.model.LiveCommentPayload) {
        if (comment.text.isBlank()) return
        val now = System.currentTimeMillis()
        val lastAt = lastCommentAtByStudent[comment.studentId] ?: 0L
        if (now - lastAt < 1500L) return
        lastCommentAtByStudent[comment.studentId] = now

        _state.update { s ->
            val updated = (s.liveComments + comment).takeLast(100)
            s.copy(
                liveComments = updated,
                unreadCommentsCount = if (s.showLiveComments) 0 else s.unreadCommentsCount + 1
            )
        }
    }

    private fun handleStudentHello(hello: com.avitrisphare.whiteboard.data.livekit.model.StudentHelloPayload) {
        if (liveKitManager.isStudentRemoved(hello.studentId)) return
        _state.update { s ->
            val existing = s.joinedStudents.indexOfFirst { it.studentId == hello.studentId }
            val updated = if (existing >= 0) {
                s.joinedStudents.toMutableList().apply {
                    this[existing] = this[existing].copy(studentName = hello.studentName.ifBlank { this[existing].studentName })
                }
            } else {
                s.joinedStudents + com.avitrisphare.whiteboard.data.livekit.model.StudentParticipant(
                    studentId = hello.studentId,
                    studentName = hello.studentName.ifBlank { hello.studentId }
                )
            }
            s.copy(joinedStudents = updated)
        }
    }

    private fun handleIncomingRaiseHand(payload: com.avitrisphare.whiteboard.data.livekit.model.RaiseHandPayload) {
        val queue = _state.value.raisedHandsQueue.toMutableList()
        var newPopupStudent: com.avitrisphare.whiteboard.data.livekit.model.RaisedHandStudent? = null
        if (payload.isRaised) {
            val studentEntry = com.avitrisphare.whiteboard.data.livekit.model.RaisedHandStudent(
                studentId = payload.studentId,
                studentName = payload.studentName.ifBlank { "Student" },
                raisedAt = System.currentTimeMillis()
            )
            if (queue.none { it.studentId == payload.studentId }) {
                queue.add(studentEntry)
            }
            newPopupStudent = studentEntry
        } else {
            queue.removeAll { it.studentId == payload.studentId }
        }
        _state.update { s ->
            s.copy(
                raisedHandsQueue = queue,
                raiseHandCenterPopup = newPopupStudent ?: s.raiseHandCenterPopup
            )
        }
        if (newPopupStudent != null) {
            raiseHandPopupJob?.cancel()
            raiseHandPopupJob = viewModelScope.launch {
                kotlinx.coroutines.delay(3500L)
                _state.update { s ->
                    if (s.raiseHandCenterPopup?.studentId == newPopupStudent.studentId) {
                        s.copy(raiseHandCenterPopup = null)
                    } else s
                }
            }
        }
    }

    fun callOnStudent(studentId: String) {
        val queue = _state.value.raisedHandsQueue.filterNot { it.studentId == studentId }
        _state.update { it.copy(raisedHandsQueue = queue) }

        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_CALL_STUDENT,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(com.avitrisphare.whiteboard.data.livekit.model.CallStudentPayload(studentId))
                )
            }
        }
    }

    fun dismissStudentHand(studentId: String, reason: String = "Not now") {
        val queue = _state.value.raisedHandsQueue.filterNot { it.studentId == studentId }
        _state.update { it.copy(raisedHandsQueue = queue) }

        if (_state.value.isLiveCollabActive) {
            viewModelScope.launch {
                liveKitManager.publishEvent(
                    type = WhiteboardEnvelope.TYPE_DISMISS_HAND,
                    pageIndex = activePage,
                    payloadJson = gson.toJson(com.avitrisphare.whiteboard.data.livekit.model.DismissHandPayload(studentId, reason))
                )
            }
        }
    }

    fun setUserName(name: String) {
        _state.update { it.copy(userName = name.ifBlank { "Swift Penguin" }) }
    }

    fun exportNoteJson(onSaved: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val dtos = _state.value.strokes.map { it.toDto() }
            val json = gson.toJson(dtos)
            val file = File(context.filesDir, "export_${_state.value.noteTitle.replace(" ", "_")}.whiteboard")
            file.writeText(json)
            withContext(Dispatchers.Main) { onSaved(file.absolutePath) }
        }
    }

    fun getAllPages(): List<List<Stroke>> {
        commitActivePage()
        return pages.map { it.toList() }
    }

    fun exportLesson(
        context: Context,
        lessonTitle: String,
        format: ExportFormat,
        destination: ExportDestination,
        onProgress: (Float, String) -> Unit,
        onResult: (ExportResult) -> Unit
    ) {
        viewModelScope.launch {
            commitActivePage()
            val effectivePages = pages.map { it.toList() }
            val currentState = _state.value
            val rendered = renderedPages.toMap()
            try {
                val result = WhiteboardExportManager.exportWhiteboard(
                    context = context,
                    lessonTitle = lessonTitle,
                    pages = effectivePages,
                    canvasBackground = currentState.canvasBackground,
                    isDarkCanvas = currentState.isDarkCanvas,
                    showGrid = currentState.showGrid,
                    document = currentState.document,
                    renderedPages = rendered,
                    scale = currentState.scale,
                    offsetX = currentState.offsetX,
                    offsetY = currentState.offsetY,
                    activePage = activePage,
                    splitCount = currentState.splitCount,
                    splitWeights = currentState.splitWeights,
                    splitPanes = currentState.splitPanes,
                    pageTitles = currentState.pageTitles,
                    pageBackgroundKeys = currentState.pageBackgroundKeys,
                    pageCustomBackgroundUris = currentState.pageCustomBackgroundUris,
                    pageCustomBackgroundColors = currentState.pageCustomBackgroundColors,
                    format = format,
                    destination = destination,
                    onProgress = onProgress
                )
                withContext(Dispatchers.Main) {
                    onResult(result)
                }
            } catch (e: Exception) {
                android.util.Log.e("GSH_DEBUG", "CanvasViewModel.importIwbFile failed with exception", e)
                withContext(Dispatchers.Main) {
                    onProgress(0f, "Export failed: ${e.message}")
                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun importIwbFile(
        context: Context,
        uri: Uri,
        targetNoteId: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        android.util.Log.i("GSH_DEBUG", "CanvasViewModel.importIwbFile called: uri=$uri, targetNoteId=$targetNoteId")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pkg = WhiteboardExportManager.importLesson(context, uri)
                android.util.Log.i("GSH_DEBUG", "CanvasViewModel.importLesson succeeded: title=${pkg.title}, pagesCount=${pkg.pages.size}")
                val restoredPages = pkg.pages.map { page ->
                    page.layers.flatMap { layer -> layer.strokes.map { it.toDomain() } }
                }

                withContext(Dispatchers.Main) {
                    val resolvedNoteId = targetNoteId?.ifEmpty { null }
                        ?: _state.value.noteId.ifEmpty { null }
                        ?: java.util.UUID.randomUUID().toString()

                    _state.update { it.copy(isLoading = true, noteId = resolvedNoteId) }

                    pages.clear()
                    pageTitles.clear()
                    pageBackgroundKeys.clear()
                    pageCustomBackgroundUris.clear()
                    pageCustomBackgroundColors.clear()
                    pageMathTools.clear()

                    if (restoredPages.isEmpty()) {
                        pages.add(emptyList())
                    } else {
                        pages.addAll(restoredPages)
                    }

                    pkg.pages.forEachIndexed { index, p ->
                        pageTitles.add(p.title ?: "Page ${index + 1}")
                        pageBackgroundKeys.add(p.backgroundKey ?: pkg.metadata.canvasBackground)
                        pageCustomBackgroundUris.add(p.customBackgroundUri.orEmpty())
                        pageCustomBackgroundColors.add(p.customBackgroundColor)
                        pageMathTools.add(emptyList())
                    }
                    syncPageMetadataLists()

                    activePage = pkg.metadata.activePage.coerceIn(0, pages.lastIndex)
                    undoStack.clear()
                    redoStack.clear()

                    val effectiveTitle = pkg.title.ifBlank { "Imported Lesson" }

                    // Restore split panes if saved in package
                    if (pkg.splitCount != null && pkg.splitCount > 1 && !pkg.splitPanes.isNullOrEmpty()) {
                        val restoredPanes = pkg.splitPanes.mapIndexed { idx, pane ->
                            val kind = runCatching { PaneKind.valueOf(pane.kind ?: "BOARD") }.getOrDefault(PaneKind.BOARD)
                            val tool = runCatching { WhiteboardTool.valueOf(pane.tool ?: "PEN") }.getOrDefault(WhiteboardTool.PEN)
                            CanvasPane(
                                id = idx,
                                kind = kind,
                                strokes = pane.strokes.orEmpty().map { it.toDomain() },
                                source = pane.source.orEmpty(),
                                label = pane.label.orEmpty(),
                                pageIndex = pane.pageIndex ?: 0,
                                pageCount = pane.pageCount ?: 0,
                                tool = tool,
                                color = pane.color ?: 0xFF1B1F2A.toInt(),
                                strokeWidth = pane.strokeWidth ?: 4f
                            )
                        }
                        _state.update {
                            it.copy(
                                splitCount = pkg.splitCount,
                                splitWeights = pkg.splitWeights ?: defaultWeights(pkg.splitCount),
                                splitPanes = restoredPanes,
                                splitActive = 0
                            )
                        }
                    }

                    val activeBgKey = pageBackgroundKeys.getOrNull(activePage) ?: pkg.metadata.canvasBackground
                    val activeBg = CanvasBackground.fromKey(activeBgKey)
                    val activeBgColor = pageCustomBackgroundColors.getOrNull(activePage)

                    val restoredDoc = if (!pkg.documentPath.isNullOrBlank()) {
                        val docFile = File(pkg.documentPath)
                        if (docFile.exists()) {
                            val kind = runCatching { DocumentKind.valueOf(pkg.documentKind ?: "PDF") }
                                .getOrDefault(documentKind(pkg.documentName ?: docFile.name, null) ?: DocumentKind.PDF)
                            BoardDocument(
                                name = pkg.documentName ?: docFile.name,
                                kind = kind,
                                path = docFile.absolutePath,
                                pageWidth = 1f,
                                pageHeight = 1f
                            )
                        } else null
                    } else null

                    _state.update {
                        it.copy(
                            noteId = resolvedNoteId,
                            noteTitle = effectiveTitle,
                            canvasBackground = activeBg,
                            customBackgroundColor = activeBgColor,
                            isDarkCanvas = pkg.metadata.isDarkCanvas,
                            showGrid = pkg.metadata.showGrid,
                            strokes = pages[activePage],
                            pageIndex = activePage,
                            pageCount = pages.size,
                            pagePreviews = pages.toList(),
                            scale = pkg.metadata.scale.coerceIn(CanvasTransform.MIN_SCALE, CanvasTransform.MAX_SCALE),
                            offsetX = pkg.metadata.offsetX,
                            offsetY = pkg.metadata.offsetY,
                            document = restoredDoc,
                            errorMessage = null,
                            isLoading = false,
                            pageTitles = pageTitles.toList(),
                            pageBackgroundKeys = pageBackgroundKeys.toList(),
                            pageCustomBackgroundUris = pageCustomBackgroundUris.toList(),
                            pageCustomBackgroundColors = pageCustomBackgroundColors.toList()
                        )
                    }

                    if (restoredDoc != null) {
                        renderDocumentPage(activePage)
                    }

                    // Persist to database & file
                    withContext(Dispatchers.IO) {
                        try {
                            val existing = noteRepository.getNoteById(resolvedNoteId)
                            if (existing != null) {
                                noteRepository.updateNote(existing.copy(title = effectiveTitle, canvasBackground = activeBg, updatedAt = System.currentTimeMillis()))
                            } else {
                                noteRepository.insertNote(com.avitrisphare.whiteboard.domain.model.Note(id = resolvedNoteId, title = effectiveTitle, canvasBackground = activeBg))
                            }
                        } catch (_: Exception) {}
                    }
                    saveNow()
                    onResult(true, "Lesson '$effectiveTitle' loaded with ${pages.size} page(s) and all layers intact!")
                }
            } catch (e: Exception) {
                android.util.Log.e("GSH_DEBUG", "CanvasViewModel.importIwbFile failed with exception", e)
                withContext(Dispatchers.Main) {
                    val message = if (e is com.avitrisphare.whiteboard.presentation.canvas.export.GshUnauthorizedDeviceException) {
                        "This GSH file is protected and can only be opened on an authorized GSH Whiteboard device."
                    } else if (e is com.avitrisphare.whiteboard.presentation.canvas.export.GshCorruptFileException) {
                        e.message ?: "Invalid or corrupted GSH whiteboard file."
                    } else {
                        "Failed to load lesson: ${e.message}"
                    }
                    _state.update { it.copy(errorMessage = message, isLoading = false) }
                    onResult(false, message)
                }
            }
        }
    }

    fun setToolbarToolOrder(newOrder: List<String>) {
        _state.update { it.copy(toolbarToolOrder = newOrder) }
        context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(TOOLBAR_ORDER_KEY, newOrder.joinToString(","))
            .apply()
    }

    fun moveToolbarTool(fromIndex: Int, toIndex: Int) {
        val current = _state.value.toolbarToolOrder.toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices && fromIndex != toIndex) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            setToolbarToolOrder(current)
        }
    }

    fun toggleToolbarToolVisibility(toolId: String) {
        val currentHidden = _state.value.hiddenToolbarTools
        val newHidden = if (toolId in currentHidden) {
            currentHidden - toolId
        } else {
            currentHidden + toolId
        }
        _state.update { it.copy(hiddenToolbarTools = newHidden) }
        context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(TOOLBAR_HIDDEN_KEY, newHidden)
            .apply()
    }

    fun hideToolbarTool(toolId: String) {
        val currentHidden = _state.value.hiddenToolbarTools
        if (toolId !in currentHidden) {
            val newHidden = currentHidden + toolId
            _state.update { it.copy(hiddenToolbarTools = newHidden) }
            context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(TOOLBAR_HIDDEN_KEY, newHidden)
                .apply()
        }
    }

    fun showToolbarTool(toolId: String) {
        val currentHidden = _state.value.hiddenToolbarTools
        val newHidden = currentHidden - toolId
        val currentOrder = _state.value.toolbarToolOrder
        val newOrder = if (toolId !in currentOrder) currentOrder + toolId else currentOrder
        _state.update { it.copy(hiddenToolbarTools = newHidden, toolbarToolOrder = newOrder) }
        context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(TOOLBAR_HIDDEN_KEY, newHidden)
            .putString(TOOLBAR_ORDER_KEY, newOrder.joinToString(","))
            .apply()
    }

    fun resetToolbarTools() {
        _state.update {
            it.copy(
                toolbarToolOrder = DEFAULT_TOOLBAR_TOOLS,
                hiddenToolbarTools = emptySet()
            )
        }
        context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(TOOLBAR_ORDER_KEY)
            .remove(TOOLBAR_HIDDEN_KEY)
            .apply()
    }

    fun setNavbarPosition(position: NavbarPosition) {
        _state.update { it.copy(navbarPosition = position) }
        context.getSharedPreferences(SHAPE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(NAVBAR_POSITION_KEY, position.name)
            .apply()
    }

    fun toggleNavbarPosition() {
        val next = if (_state.value.navbarPosition == NavbarPosition.BOTTOM) {
            NavbarPosition.LEFT
        } else {
            NavbarPosition.BOTTOM
        }
        setNavbarPosition(next)
    }

    // ── AI Teacher: picker reads, generation calls, and board placement ──────

    fun refreshUsageWallet() {
        viewModelScope.launch {
            val token = aiTeacherBearerToken()
            if (token.isBlank()) {
                _usageWallet.value = null
                return@launch
            }
            when (val result = panelApi.getUsageWallet(token)) {
                is ApiCall.Ok -> _usageWallet.value = result.value
                is ApiCall.Err -> Unit
            }
        }
    }

    fun isAiUsageBlocked(): Boolean = _usageWallet.value?.aiBlocked == true

    private fun <T> ApiCall<T>.withQuotaTracking(): ApiCall<T> {
        if (this is ApiCall.Err && isAiQuotaExceeded()) {
            val previous = _usageWallet.value ?: SchoolUsageWallet.unrestricted()
            _usageWallet.value = previous.copy(
                unrestricted = false,
                aiLocked = true,
                aiTokensRemaining = 0,
            )
        }
        return this
    }

    suspend fun aiTeacherStandards(): ApiCall<List<AiStandard>> {
        val result = aiTeacherApi.getStandards()
        if (result !is ApiCall.Ok) return result
        val assigned = PanelSessionStore(context).snapshot().teacher?.assignedStandards.orEmpty()
        val assignedGrades = assigned
            .mapNotNull { Regex("\\d+").find(it)?.value?.toIntOrNull() }
            .toSet()
        if (assignedGrades.isEmpty()) return result
        return ApiCall.Ok(result.value.filter { it.value in assignedGrades })
    }

    suspend fun aiTeacherMediums(): ApiCall<List<AiMedium>> = aiTeacherApi.getMediums()

    suspend fun aiTeacherSubjects(): ApiCall<List<AiSubject>> = aiTeacherApi.getSubjects()

    suspend fun aiTeacherBooks(mediumName: String, grade: Int, subjectName: String): ApiCall<List<AiBook>> =
        aiTeacherApi.getBooks(mediumName, grade, subjectName)

    suspend fun aiTeacherTopicTree(bookId: String): ApiCall<List<AiChapter>> =
        aiTeacherApi.getTopicTree(bookId)

    suspend fun generateLessonPlan(topicId: String, durationMinutes: Int = 40): ApiCall<AiLessonPlan> =
        aiTeacherApi.generateLessonPlan(topicId, durationMinutes, aiTeacherBearerToken()).withQuotaTracking()

    suspend fun regenerateLessonPlanSection(
        topicId: String,
        durationMinutes: Int,
        section: String,
        current: AiLessonPlan
    ): ApiCall<AiLessonPlan> =
        aiTeacherApi.regenerateLessonPlanSection(topicId, durationMinutes, section, current, aiTeacherBearerToken())
            .withQuotaTracking()

    suspend fun saveLessonPlan(
        topicId: String,
        title: String,
        durationMinutes: Int,
        plan: AiLessonPlan,
        pdfBase64: String?
    ): ApiCall<com.avitrisphare.whiteboard.data.remote.AiSavedLessonPlan> =
        aiTeacherApi.saveLessonPlan(topicId, title, durationMinutes, plan, pdfBase64, aiTeacherBearerToken())

    suspend fun generateQuiz(topicId: String, questionType: String, count: Int, difficulty: String): ApiCall<AiQuiz> =
        aiTeacherApi.generateQuiz(topicId, questionType, count, difficulty, aiTeacherBearerToken()).withQuotaTracking()

    suspend fun generateExplanation(topicId: String, level: String): ApiCall<AiExplanation> =
        aiTeacherApi.generateExplanation(topicId, level, aiTeacherBearerToken()).withQuotaTracking()

    suspend fun generateAiMindMap(topic: String, type: AiMindMapType): ApiCall<AiMindMapResult> =
        aiCanvasApi.generateMindMap(topic, type, aiTeacherBearerToken()).withQuotaTracking()

    suspend fun generateAiDiagram(topic: String): ApiCall<AiDiagramResult> =
        aiCanvasApi.generateDiagram(topic, aiTeacherBearerToken()).withQuotaTracking()

    suspend fun generateAiWorksheet(
        topic: String,
        className: String,
        board: String,
        questionTypes: List<AiWorksheetQuestionType>,
        numberOfQuestions: Int,
        marksPerQuestion: Float
    ): ApiCall<AiWorksheetResult> = aiCanvasApi.generateWorksheet(
        topic, className, board, questionTypes, numberOfQuestions, marksPerQuestion, aiTeacherBearerToken()
    ).withQuotaTracking()

    /** Exactly one of [text]/[imageBytes] should be set — see FormulaSolverApi.solve(). */
    suspend fun solveFormula(
        text: String?,
        imageBytes: ByteArray?,
        imageMimeType: String = "image/png"
    ): ApiCall<FormulaSolveResult> =
        formulaSolverApi.solve(text, imageBytes, imageMimeType, aiTeacherBearerToken()).withQuotaTracking()

    /** Places the Formula Solver's answer and steps as a single resizable FRAME card. */
    fun placeFormulaSolutionOnBoard(result: FormulaSolveResult, worldPoint: Offset) {
        val text = buildString {
            append("# Formula Solver\n\n")
            append("**Problem:** ").append(result.recognizedInput).append("\n\n")
            (result.math?.finalAnswer ?: result.chemistry?.finalAnswer)?.let {
                append("**Answer:** ").append(it).append("\n\n")
            }
            if (result.steps.isNotEmpty()) {
                append("## Steps\n")
                result.steps.forEach { step ->
                    append(step.order).append(". ")
                    if (!step.expression.isNullOrBlank()) append(step.expression).append(" — ")
                    append(step.explanation).append("\n")
                }
            }
            val formulas = result.math?.formulas.orEmpty()
            if (formulas.isNotEmpty()) {
                append("\n## Formulas used\n")
                formulas.forEach { append("- ").append(it).append("\n") }
            }
        }.trimEnd()
        commitStroke(
            Stroke(
                points = listOf(worldPoint, Offset(worldPoint.x + 620f, worldPoint.y + 760f)),
                strokeType = StrokeType.FRAME,
                text = text
            )
        )
    }

    /** Topic -> title/content/summary slide deck, built server-side into .pptx + .pdf + previews. */
    suspend fun generatePpt(
        topic: String,
        className: String,
        slideCount: Int,
        includeImages: Boolean,
        style: PptStyle
    ): ApiCall<PptGenerationResult> =
        pptGeneratorApi.generate(topic, className, slideCount, includeImages, style, aiTeacherBearerToken())
            .withQuotaTracking()

    /** Downloads a PPT Generator file (.pptx or .pdf) into Downloads/AvitriSphare. */
    suspend fun downloadPptFile(url: String, filename: String, mimeType: String): ApiCall<Uri> {
        return when (val bytes = pptGeneratorApi.downloadBytes(url)) {
            is ApiCall.Err -> ApiCall.Err(bytes.message)
            is ApiCall.Ok -> {
                val uri = withContext(Dispatchers.IO) {
                    savePptBytesToDownloads(bytes.value, filename, mimeType)
                }
                if (uri != null) ApiCall.Ok(uri) else ApiCall.Err("Could not save the file to Downloads")
            }
        }
    }

    private fun savePptBytesToDownloads(bytes: ByteArray, filename: String, mimeType: String): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, filename)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/AvitriSphare")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return null
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            return uri
        }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val file = File(dir, filename)
        file.writeBytes(bytes)
        return Uri.fromFile(file)
    }

    /**
     * Opens a generated PPT Generator deck directly on the whiteboard: one page per slide, each
     * with that slide's rendered preview as its custom background, ready for annotation —
     * reuses the same per-page custom-background mechanism as the Background panel's "Image"
     * option (see [setPageBackground]/[addPage]). Returns the number of slides actually placed.
     */
    suspend fun openPptOnWhiteboard(slideImageUrls: List<String>): Int {
        if (slideImageUrls.isEmpty()) return 0
        val localPaths = withContext(Dispatchers.IO) {
            slideImageUrls.mapNotNull { storeImage(it) }
        }
        localPaths.forEachIndexed { index, path ->
            if (index > 0) addPage()
            setPageBackground(CanvasBackground.CUSTOM, path)
        }
        return localPaths.size
    }

    /**
     * Captures a flat screenshot of the current whiteboard viewport for the AI Summarizer —
     * reuses the same capture engine as the Crop/Snip tool ([executeUniversalSnip]), but
     * returns just the file path rather than inserting a stroke onto the board.
     */
    fun captureWhiteboardScreenshot(viewport: Rect): String? {
        val s = _state.value
        val density = androidx.compose.ui.unit.Density(context.resources.displayMetrics.density)
        val docFrame = if (s.document != null) {
            Triple(s.documentFrameX, s.documentFrameY, s.documentFrameScale)
        } else null
        val result = ImageSnipEngine.captureUniversalCanvas(
            context = context,
            cropRect = viewport,
            freeformPoints = null,
            mode = SnipMode.FULL_CANVAS,
            strokes = s.strokes,
            background = s.canvasBackground,
            customBackgroundColor = s.customBackgroundColor,
            customBackgroundBitmap = null,
            documentBitmap = _pageBitmap.value,
            documentFrame = docFrame,
            showGrid = s.showGrid,
            dark = s.isDarkCanvas,
            density = density
        ) ?: return null
        return result.filePath
    }

    suspend fun captureSummarizerImage(useSelectedArea: Boolean): ApiCall<Pair<ByteArray, String>> {
        val s = _state.value
        val cropRect = when {
            useSelectedArea && s.selectedStrokeIds.isNotEmpty() -> {
                val selected = s.strokes.filter { it.id in s.selectedStrokeIds }
                if (selected.isEmpty()) {
                    Rect(0f, 0f, 3840f, 2160f)
                } else {
                    selected.map { it.bounds }.reduce { acc, r ->
                        Rect(
                            minOf(acc.left, r.left),
                            minOf(acc.top, r.top),
                            maxOf(acc.right, r.right),
                            maxOf(acc.bottom, r.bottom),
                        )
                    }
                }
            }
            else -> Rect(0f, 0f, 3840f, 2160f)
        }
        val density = androidx.compose.ui.unit.Density(context.resources.displayMetrics.density)
        val docFrame = if (s.document != null) {
            Triple(s.documentFrameX, s.documentFrameY, s.documentFrameScale)
        } else null
        val capture = ImageSnipEngine.captureUniversalCanvas(
            context = context,
            cropRect = cropRect,
            freeformPoints = null,
            mode = SnipMode.FULL_CANVAS,
            strokes = s.strokes,
            background = s.canvasBackground,
            customBackgroundColor = s.customBackgroundColor,
            customBackgroundBitmap = null,
            documentBitmap = _pageBitmap.value,
            documentFrame = docFrame,
            showGrid = s.showGrid,
            dark = s.isDarkCanvas,
            density = density,
        ) ?: return ApiCall.Err("Could not capture the whiteboard")
        return withContext(Dispatchers.IO) {
            val file = File(capture.filePath)
            if (!file.exists()) {
                ApiCall.Err("Could not read the whiteboard capture")
            } else {
                ApiCall.Ok(file.readBytes() to "image/png")
            }
        }
    }

    fun placeSummarizerOnBoard(result: SummarizerResult, output: String, worldPoint: Offset) {
        val text = buildString {
            append("# ").append(output)
            result.topic?.takeIf { it.isNotBlank() }?.let { append(" — ").append(it) }
            append("\n\n")
            when {
                output.contains("Flash", ignoreCase = true) -> {
                    result.flashCards.orEmpty().forEach { card ->
                        append("## Q: ").append(card.front).append("\n")
                        append(card.back).append("\n\n")
                    }
                }
                output.contains("Formula", ignoreCase = true) -> {
                    result.formulaSheet.orEmpty().forEach { entry ->
                        append("## ").append(entry.label).append("\n")
                        entry.formula?.takeIf { it.isNotBlank() }?.let { append(it).append("\n") }
                        entry.notes?.takeIf { it.isNotBlank() }?.let { append(it).append("\n") }
                        append("\n")
                    }
                }
                output.contains("Exam", ignoreCase = true) -> {
                    result.examNotes?.let { exam ->
                        if (exam.keyPoints.isNotEmpty()) {
                            append("## Key points\n")
                            exam.keyPoints.forEach { append("- ").append(it).append("\n") }
                        }
                        if (exam.commonMistakes.isNotEmpty()) {
                            append("\n## Common mistakes\n")
                            exam.commonMistakes.forEach { append("- ").append(it).append("\n") }
                        }
                        if (exam.likelyQuestions.isNotEmpty()) {
                            append("\n## Likely questions\n")
                            exam.likelyQuestions.forEach { append("- ").append(it).append("\n") }
                        }
                    }
                }
                else -> {
                    result.revisionNotes?.sections.orEmpty().forEach { section ->
                        append("## ").append(section.heading).append("\n")
                        section.points.forEach { append("- ").append(it).append("\n") }
                        append("\n")
                    }
                }
            }
        }.trimEnd()
        commitStroke(
            Stroke(
                points = listOf(worldPoint, Offset(worldPoint.x + 620f, worldPoint.y + 760f)),
                strokeType = StrokeType.FRAME,
                text = text,
            ),
        )
    }

    fun placePptSlidePreviews(slideImageUrls: List<String>, worldPoint: Offset) {
        if (slideImageUrls.isEmpty()) return
        viewModelScope.launch {
            slideImageUrls.forEachIndexed { index, url ->
                val path = withContext(Dispatchers.IO) { storeImage(url) } ?: return@forEachIndexed
                val col = index % 2
                val row = index / 2
                val origin = Offset(
                    worldPoint.x + col * 400f,
                    worldPoint.y + row * 300f,
                )
                placeMedia(StrokeType.IMAGE, origin, 380f, 280f, imageUri = path)
            }
        }
    }

    /**
     * Reads a photo/screenshot of the taught whiteboard (or a teacher-selected region of it)
     * and generates revision notes, flash cards, a formula sheet and exam notes.
     */
    suspend fun summarizeWhiteboard(
        imageBytes: ByteArray,
        imageMimeType: String = "image/png"
    ): ApiCall<SummarizerResult> {
        val className = currentClassroomLabel().takeIf { it.isNotBlank() }
        return aiSummarizerApi.summarize(imageBytes, imageMimeType, className, aiTeacherBearerToken()).withQuotaTracking()
    }

    private fun aiTeacherBearerToken(): String =
        PanelSessionStore(context).snapshot().teacher?.accessToken.orEmpty()

    /** Prefill for the Worksheet form's "class" field — the panel's own classroom, if signed in. */
    fun currentClassroomLabel(): String = PanelSessionStore(context).snapshot().classroomName

    /** Fetches the authenticated teacher's read-only profile details from avitrisphare.webapi. */
    suspend fun loadTeacherProfile(): ApiCall<com.avitrisphare.whiteboard.data.remote.TeacherSelfProfile> {
        val token = PanelSessionStore(context).snapshot().teacher?.accessToken.orEmpty()
        return panelApi.getTeacherProfile(token)
    }

    /** Places the full lesson plan as a single resizable FRAME card, matching the Lesson Planner design. */
    fun placeLessonPlanOnBoard(
        plan: AiLessonPlan,
        topicName: String,
        standardLabel: String,
        subjectLabel: String,
        worldPoint: Offset
    ) {
        val totalMinutes = plan.teachingFlow.sumOf { it.durationMinutes }
        val text = buildString {
            append("# ").append(topicName).append(" — Lesson Plan\n\n")
            val tags = listOfNotNull(
                standardLabel.takeIf { it.isNotBlank() },
                subjectLabel.takeIf { it.isNotBlank() },
                if (totalMinutes > 0) "$totalMinutes min" else null
            )
            if (tags.isNotEmpty()) append(tags.joinToString("  ·  ")).append("\n\n")
            if (plan.learningObjectives.isNotEmpty()) {
                append("## Learning objectives\n")
                plan.learningObjectives.forEach { append("- ").append(it).append("\n") }
                append("\n")
            }
            plan.teachingFlow.forEach { step ->
                append("## ").append(step.stepTitle)
                if (step.durationMinutes > 0) append(" (").append(step.durationMinutes).append(" min)")
                append("\n")
                if (step.description.isNotBlank()) append(step.description).append("\n")
                append("\n")
            }
            if (plan.classroomActivities.isNotEmpty()) {
                append("## Classroom activities\n")
                plan.classroomActivities.forEach { append("- ").append(it).append("\n") }
                append("\n")
            }
            if (plan.homework.isNotEmpty()) {
                append("## Homework\n")
                plan.homework.forEach { append("- ").append(it).append("\n") }
                append("\n")
            }
            if (plan.assignmentIdeas.isNotEmpty()) {
                append("## Assessment ideas\n")
                plan.assignmentIdeas.forEach { append("- ").append(it).append("\n") }
                append("\n")
            }
            if (plan.expectedLearningOutcomes.isNotEmpty()) {
                append("## Expected learning outcomes\n")
                plan.expectedLearningOutcomes.forEach { append("- ").append(it).append("\n") }
            }
        }.trimEnd()
        commitStroke(
            Stroke(
                points = listOf(worldPoint, Offset(worldPoint.x + 620f, worldPoint.y + 760f)),
                strokeType = StrokeType.FRAME,
                text = text
            )
        )
    }

    /** Places one quiz question as its own FRAME card so each can be dragged independently. */
    fun placeQuizQuestionOnBoard(question: AiQuizQuestion, index: Int, worldPoint: Offset) {
        val text = buildString {
            append("# Q").append(index + 1).append("\n")
            append("## ").append(question.question).append("\n\n")
            when (question) {
                is AiQuizQuestion.Mcq -> {
                    question.options.forEachIndexed { i, option ->
                        val line = "${'A' + i}. $option"
                        if (i == question.correctOptionIndex) append("* ✓ ").append(line).append("\n")
                        else append("- ").append(line).append("\n")
                    }
                }
                is AiQuizQuestion.TrueFalse -> {
                    if (question.correctAnswer) append("* ✓ True\n") else append("- True\n")
                    if (!question.correctAnswer) append("* ✓ False\n") else append("- False\n")
                }
            }
            if (!question.explanation.isNullOrBlank()) {
                append("\n## Explanation\n").append(question.explanation)
            }
        }.trimEnd()
        val cascade = (index % 6) * 28f
        val origin = Offset(worldPoint.x + cascade, worldPoint.y + cascade)
        commitStroke(
            Stroke(
                points = listOf(origin, Offset(origin.x + 480f, origin.y + 420f)),
                strokeType = StrokeType.FRAME,
                text = text
            )
        )
    }

    /** Places the explanation (dynamic sections + examples) as a single FRAME card. */
    fun placeExplanationOnBoard(explanation: AiExplanation, topicName: String, worldPoint: Offset) {
        val title = explanation.title.ifBlank { topicName }
        val text = buildString {
            append("# ").append(title).append("\n\n")
            explanation.sections.forEach { section ->
                append("## ").append(section.heading).append("\n")
                if (section.body.isNotBlank()) append(section.body).append("\n")
                append("\n")
            }
            if (explanation.examples.isNotEmpty()) {
                append("## Examples\n")
                explanation.examples.forEach { append("- ").append(it).append("\n") }
            }
        }.trimEnd()
        commitStroke(
            Stroke(
                points = listOf(worldPoint, Offset(worldPoint.x + 560f, worldPoint.y + 640f)),
                strokeType = StrokeType.FRAME,
                text = text
            )
        )
    }
}

private data class PageSnapshot(
    val strokes: List<StrokeDto> = emptyList(),
    val title: String? = null,
    val backgroundKey: String? = null,
    val customBackgroundUri: String? = null,
    val customBackgroundColor: Int? = null
)

private data class BoardSnapshot(
    val activePage: Int = 0,
    val showGrid: Boolean = false,
    val darkMode: Boolean = false,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val pages: List<PageSnapshot> = emptyList(),
    val documentPath: String? = null,
    val documentName: String? = null,
    val documentKind: String? = null,
    val plainPages: List<PageSnapshot>? = null,
    val splitCount: Int? = null,
    val splitWeights: List<Float>? = null,
    val splitPanes: List<PaneSnapshot>? = null,
    val splitActive: Int? = null,
    val fromFile: Boolean = false,
    val pageTitles: List<String>? = null,
    val inkSampleGapMm: Float? = null,
    val secondaryColor: Int? = null,
    val secondaryStrokeWidth: Float? = null,
    val pdfOcrJson: String? = null,
    val documentFrameX: Float? = null,
    val documentFrameY: Float? = null,
    val documentFrameScale: Float? = null,
    val palmEraserEnabled: Boolean? = null,
    val restrictEraserToSelection: Boolean? = null
)

private data class PaneSnapshot(
    val kind: String? = null,
    val strokes: List<StrokeDto>? = null,
    val source: String? = null,
    val label: String? = null,
    val pageIndex: Int? = null,
    val pageCount: Int? = null,
    val tool: String? = null,
    val color: Int? = null,
    val strokeWidth: Float? = null
)

private fun CanvasPane.toSnapshot(): PaneSnapshot {
    return PaneSnapshot(
        kind = kind.name,
        strokes = strokes.map { it.toDto() },
        source = source,
        label = label,
        pageIndex = pageIndex,
        pageCount = pageCount,
        tool = tool.name,
        color = color,
        strokeWidth = strokeWidth
    )
}
