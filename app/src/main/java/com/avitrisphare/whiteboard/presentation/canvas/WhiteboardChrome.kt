package com.avitrisphare.whiteboard.presentation.canvas

import com.avitrisphare.whiteboard.core.theme.BrandOrange
import com.avitrisphare.whiteboard.presentation.aiteacher.AiTeacherEntryPoint

import com.avitrisphare.whiteboard.presentation.common.TopToast
import com.avitrisphare.whiteboard.presentation.common.TopToast as Toast
import com.avitrisphare.whiteboard.domain.model.WhiteboardBackground
import com.avitrisphare.whiteboard.domain.model.isPlacedMedia
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.filled.Lock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Curtains
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Draw
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.zIndex
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.drawscope.Stroke as ThumbStroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.domain.model.CanvasBackground
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType

private val KNOWN_TOOLBAR_TOOLS = setOf(
    "select", "pen", "smart_write", "shape_rec", "flowchart", "stickers", "shapes", "eraser",
    "laser", "geometry", "models", "tools", "text", "image", "clear", "background",
    "undo", "redo", "save", "curtain"
)

val LocalDarkTheme = androidx.compose.runtime.compositionLocalOf { false }

@Composable
fun localizedToolLabel(tool: WhiteboardTool): String = when (tool) {
    WhiteboardTool.SELECT -> stringResource(R.string.tool_select)
    WhiteboardTool.PEN -> stringResource(R.string.tool_pen)
    WhiteboardTool.PENCIL -> stringResource(R.string.tool_pencil)
    WhiteboardTool.MARKER -> stringResource(R.string.tool_marker)
    WhiteboardTool.HIGHLIGHTER -> stringResource(R.string.tool_highlighter)
    WhiteboardTool.BRUSH -> stringResource(R.string.tool_brush)
    WhiteboardTool.ERASER -> stringResource(R.string.tool_eraser)
    WhiteboardTool.LASER -> stringResource(R.string.tool_laser)
    WhiteboardTool.SNIP -> stringResource(R.string.tool_snip)
    WhiteboardTool.SHAPE -> stringResource(R.string.tool_shapes)
    WhiteboardTool.LASSO -> stringResource(R.string.util_lasso)
    else -> tool.label
}

private val DockColor = Color(0x66FFFFFF) // Figma: #FFFFFF 40%
private val DockLabel = Color(0xFF475569)

// Plain solid white background (#FFFFFF) + orange border (#F26A1B)
private val DockBackgroundColor = Color.White
private val DockBorderColor = Color(0xFFF26A1B)
private val DockBorder = BorderStroke(1.5.dp, DockBorderColor)

// Figma: Drop shadow X: 0, Y: 8, Blur: 28, Spread: 0, Behind transparent areas: checked, Color: #2563EB 20% (#2563EB33)
// We clip at top = 0 so the shadow casts downward and does NOT bleed upwards onto the canvas!
private fun Modifier.figmaDropShadow(
    cornerRadius: androidx.compose.ui.unit.Dp = 18.dp,
    offsetY: androidx.compose.ui.unit.Dp = 8.dp,
    blurRadius: androidx.compose.ui.unit.Dp = 20.dp,
    shadowColor: Color = Color(0x26F26A1B)
): Modifier = this.drawBehind {
    val offsetYPx = offsetY.toPx()
    val blurPx = blurRadius.toPx()
    val cornerRadiusPx = cornerRadius.toPx()

    drawIntoCanvas { canvas ->
        canvas.save()
        // Clip so shadow casts downwards and never spreads upwards onto the canvas
        canvas.clipRect(
            left = -blurPx * 2,
            top = 0f,
            right = size.width + blurPx * 2,
            bottom = size.height + offsetYPx + blurPx * 2
        )
        val paint = cachedShadowPaint(shadowColor.toArgb(), blurPx)
        canvas.nativeCanvas.drawRoundRect(
            0f,
            offsetYPx,
            size.width,
            size.height + offsetYPx,
            cornerRadiusPx,
            cornerRadiusPx,
            paint
        )
        canvas.restore()
    }
}

private val shadowPaintCache = HashMap<Long, Paint>(4)

private fun cachedShadowPaint(color: Int, blurPx: Float): Paint {
    val key = (color.toLong() shl 16) xor blurPx.toInt().toLong()
    return shadowPaintCache.getOrPut(key) {
        Paint().apply {
            this.color = color
            isAntiAlias = true
            if (blurPx > 0f) {
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
    }
}

private fun Rect.snapped(): Rect = Rect(
    left.toInt().toFloat(),
    top.toInt().toFloat(),
    right.toInt().toFloat(),
    bottom.toInt().toFloat()
)

/** Keeps the previous rect when the bar only moved by a fraction of a pixel. */
private fun Rect.keptIfSame(current: Rect?): Rect {
    val snapped = snapped()
    if (current != null &&
        kotlin.math.abs(current.left - snapped.left) < 1f &&
        kotlin.math.abs(current.top - snapped.top) < 1f &&
        kotlin.math.abs(current.right - snapped.right) < 1f &&
        kotlin.math.abs(current.bottom - snapped.bottom) < 1f
    ) {
        return current
    }
    return snapped
}

private enum class ActiveDockTool {
    SELECT,
    PEN,
    SHAPES,
    FLOWCHART,
    STICKERS,
    ERASER,
    LASER,
    GEOMETRY,
    TOOLS
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AvitriSphareWhiteboardChrome(
    state: CanvasState,
    viewModel: CanvasViewModel,
    onExit: () -> Unit,
    onOpenMenu: () -> Unit,
    onInsertImage: () -> Unit,
    onExport: () -> Unit,
    onOpenIwb: () -> Unit = {},
    onHelp: () -> Unit,
    onClear: () -> Unit,
    onCleanAll: () -> Unit = {},
    onRename: () -> Unit,
    onWebEmbed: () -> Unit,
    onSearchImages: () -> Unit,
    onInsertVideo: () -> Unit,
    onOpen3DLibrary: () -> Unit = {},
    onOpenVirtualLabs: () -> Unit = {},
    onOpenFormulaSolver: () -> Unit = {},
    onOpenPptGenerator: () -> Unit = {},
    onOpenSummarizer: () -> Unit = {},
    onYouTube: () -> Unit,
    shadeFromTop: Boolean,
    onToggleShadeSide: () -> Unit,
    spotlightRadius: Float,
    onSpotlightRadius: (Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onFit: () -> Unit,
    worldViewportCenter: () -> Offset = { Offset.Zero },
    placedMathTools: List<PlacedMathTool> = emptyList(),
    pxPerCm: Float = 96f / 2.54f,
    onMathDrag: (MathToolKind, Offset) -> Unit,
    onMathDragEnd: (MathToolKind, Offset, Boolean) -> Unit,
    onMathAdjust: (MathToolKind, MathToolAdjust) -> Unit = { _, _ -> },
    onDockBounds: (Rect) -> Unit,
    onSideDockBounds: (Rect) -> Unit = {},
    onFrostedBounds: (List<Rect>) -> Unit = {},
    onOpenDocument: () -> Unit,
    demoMode: Boolean = false,
    dockDismissNonce: Int = 0,
    selectionToolbarDismissed: Boolean = false,
    onDismissSelectionToolbar: (Boolean) -> Unit = {},
    onSave: () -> Unit = {},
    onSaveSlides: () -> Unit = {},
    onCopySelection: () -> Unit = {},
    onPasteClipboard: () -> Unit = {},
    onToggleLocale: () -> Unit = {},
    onOpenLanguageDialog: () -> Unit = {},
    isTimerVisible: Boolean = false,
    onToggleTimer: () -> Unit = {},
    isStopwatchVisible: Boolean = false,
    onToggleStopwatch: () -> Unit = {},
    onOpenFlashCards: () -> Unit = {},
    onOpenSpinWheel: () -> Unit = {},
    onOpenCrossword: () -> Unit = {},
    onOpenWordSearch: () -> Unit = {},
    onOpenQuizLeaderboard: () -> Unit = {},
    isCalculatorVisible: Boolean = false,
    onToggleCalculator: () -> Unit = {},
    isTranslatorVisible: Boolean = false,
    onToggleTranslator: () -> Unit = {},
    onOpenQuickTranslate: (String, String) -> Unit = { _, _ -> },
    isPeriodicTableVisible: Boolean = false,
    onTogglePeriodicTable: () -> Unit = {},
    isCurtainVisible: Boolean = false,
    onToggleCurtain: () -> Unit = {},
    onPickCustomBackground: () -> Unit = {},
    catalogBackgrounds: List<WhiteboardBackground> = emptyList(),
    catalogLoading: Boolean = false,
    schoolPlanId: String? = null,
    applyingCatalogId: String? = null,
    onPickCatalogBackground: (WhiteboardBackground) -> Unit = {},
    onOpenStickerEmoji: () -> Unit = {},
    onSelectSticker: (String, String) -> Unit = { _, _ -> },
    onOpenMindmapTemplates: () -> Unit = {},
    onEditNodeText: (String, String) -> Unit = { _, _ -> },
    onToggleLiveSession: () -> Unit = {}
) {
    val context = LocalContext.current
    var panel by remember { mutableStateOf<String?>(null) }
    var shapesWindowOffset by remember { mutableStateOf(Offset.Zero) }
    var geometryWindowOffset by remember { mutableStateOf(Offset.Zero) }
    var selectionToolbarOffset by remember { mutableStateOf(Offset.Zero) }
    var pageMenuIndex by remember { mutableStateOf<Int?>(null) }
    var pageToDeleteIndex by remember { mutableStateOf<Int?>(null) }
    var selectionColorTarget by remember { mutableStateOf("border") }
    var showBgColorWheel by remember { mutableStateOf(false) }
    var showSelectionColorWheel by remember { mutableStateOf(false) }
    var showStrokeColorWheel by remember { mutableStateOf(false) }
    var showInkColorWheel by remember { mutableStateOf(false) }

    LaunchedEffect(state.selectedStrokeIds) {
        if (state.selectedStrokeIds.isEmpty()) showSelectionColorWheel = false
    }
    LaunchedEffect(panel) {
        if (panel != "color") showStrokeColorWheel = false
        if (panel != "background") showBgColorWheel = false
        if (panel != "ink") showInkColorWheel = false
    }

    val toolIconBounds = remember { mutableStateMapOf<String, Rect>() }
    var chromeRootBounds by remember { mutableStateOf<Rect?>(null) }
    var topBarBounds by remember { mutableStateOf<Rect?>(null) }
    var leftBarBounds by remember { mutableStateOf<Rect?>(null) }
    var centerBarBounds by remember { mutableStateOf<Rect?>(null) }
    var rightBarBounds by remember { mutableStateOf<Rect?>(null) }
    var verticalDockBounds by remember { mutableStateOf<Rect?>(null) }
    var isNavbarVisible by rememberSaveable { mutableStateOf(true) }
    var isPagesListVisible by rememberSaveable { mutableStateOf(true) }
    var leftBarOffset by remember { mutableStateOf(Offset.Zero) }
    var centerBarOffset by remember { mutableStateOf(Offset.Zero) }
    var verticalDockOffset by remember { mutableStateOf(Offset.Zero) }
    var draggedToolId by remember { mutableStateOf<String?>(null) }
    var draggedOffset by remember { mutableStateOf(Offset.Zero) }
    val isLeftNavbar = state.navbarPosition == NavbarPosition.LEFT

    androidx.compose.runtime.LaunchedEffect(state.navbarPosition) {
        panel = null
        leftBarOffset = Offset.Zero
        centerBarOffset = Offset.Zero
        verticalDockOffset = Offset.Zero
        shapesWindowOffset = Offset.Zero
        geometryWindowOffset = Offset.Zero
        toolIconBounds.clear()
        if (state.navbarPosition == NavbarPosition.LEFT) {
            leftBarBounds = null
            centerBarBounds = null
        } else {
            verticalDockBounds = null
            onSideDockBounds(Rect.Zero)
        }
    }

    androidx.compose.runtime.LaunchedEffect(
        topBarBounds,
        leftBarBounds,
        centerBarBounds,
        rightBarBounds,
        verticalDockBounds,
        isNavbarVisible,
        isLeftNavbar
    ) {
        val list = if (isNavbarVisible) {
            if (isLeftNavbar) {
                listOfNotNull(topBarBounds, verticalDockBounds, rightBarBounds)
            } else {
                listOfNotNull(topBarBounds, leftBarBounds, centerBarBounds, rightBarBounds)
            }
        } else {
            listOfNotNull(topBarBounds)
        }
        onFrostedBounds(list)
    }

    androidx.compose.runtime.LaunchedEffect(isNavbarVisible) {
        if (!isNavbarVisible) {
            onDockBounds(Rect.Zero)
            onSideDockBounds(Rect.Zero)
        }
    }

    androidx.compose.runtime.LaunchedEffect(dockDismissNonce) {
        if (dockDismissNonce > 0) panel = null
    }

    fun toggle(name: String) {
        panel = if (panel == name) null else name
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalDarkTheme provides state.isDarkTheme) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .onGloballyPositioned { chromeRootBounds = it.boundsInRoot() }
    ) {
        var allowPanelDismiss by remember { mutableStateOf(false) }
        LaunchedEffect(panel) {
            allowPanelDismiss = false
            if (panel != null) {
                kotlinx.coroutines.delay(50)
                allowPanelDismiss = true
            }
        }
        if (panel != null && allowPanelDismiss) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        panel = null
                    }
            )
        }

        // Top Board Header: Back button + Title & Subtitle + Edit Button
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (state.isDarkTheme) Color(0xF01E293B) else Color.White.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(if (isLeftNavbar) Alignment.TopCenter else Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 4.dp, start = if (isLeftNavbar) 0.dp else 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button (Exits to Class Home Screen)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                        .clickable(onClick = onExit),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                // Title & Subtitle column (Clickable to edit!)
                Column(
                    modifier = Modifier
                        .clickable(onClick = onRename)
                        .padding(horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = state.noteTitle.ifBlank { "Whiteboard" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                            maxLines = 1
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit board title",
                            tint = BrandOrange,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (state.noteSubtitle.isNotBlank()) {
                        Text(
                            text = state.noteSubtitle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        AiTeacherEntryPoint(
            viewModel = viewModel,
            isDark = state.isDarkTheme,
            isNavbarVisible = isNavbarVisible,
            worldViewportCenter = worldViewportCenter,
            onOpenFormulaSolver = onOpenFormulaSolver
        )

        // Floating Selection Toolbar Layer (Anchored above dock, never pushes dock down!)
        AnimatedVisibility(
            visible = state.selectedStrokeIds.isNotEmpty() && !selectionToolbarDismissed && state.currentTool != WhiteboardTool.SNIP,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (isNavbarVisible) 76.dp else 16.dp)
        ) {
            val selectedStrokes = remember(state.strokes, state.selectedStrokeIds) {
                state.strokes.filter { it.id in state.selectedStrokeIds }
            }
            val isDiagram = remember(selectedStrokes) {
                selectedStrokes.any { isMindMapNode(it) || it.strokeType == StrokeType.CONNECTOR }
            }
            Box {
            if (!isDiagram) {
                val hasImage = remember(selectedStrokes) {
                    selectedStrokes.any { it.strokeType == StrokeType.IMAGE }
                }
                val hasVideo = remember(selectedStrokes) {
                    selectedStrokes.any { it.strokeType == StrokeType.VIDEO || it.strokeType == StrokeType.WEB_EMBED }
                }

                if (hasImage || hasVideo) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (state.isDarkTheme) Color(0xFF1E293B) else Color.White,
                        border = BorderStroke(1.dp, if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .offset { IntOffset(selectionToolbarOffset.x.roundToInt(), selectionToolbarOffset.y.roundToInt()) }
                            .padding(horizontal = 56.dp)
                            .widthIn(max = 560.dp)
                            .wrapContentWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Drag toolbar",
                                tint = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier
                                    .size(16.dp)
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            selectionToolbarOffset = Offset(
                                                (selectionToolbarOffset.x + dragAmount.x).coerceIn(-1800f, 1800f),
                                                (selectionToolbarOffset.y + dragAmount.y).coerceIn(-1800f, 300f)
                                            )
                                        }
                                    }
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {

                            if (selectedStrokes.size > 1) {
                                Text(
                                    "${selectedStrokes.size} selected",
                                    color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (hasImage) {
                                Text(
                                    text = if (state.extractTextBusy) "Extracting…" else "OCR",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandOrange)
                                        .clickable(enabled = !state.extractTextBusy) { viewModel.extractTextFromSelectedImage() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            } else if (hasVideo) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFEF2F2))
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OndemandVideo,
                                        contentDescription = null,
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Video",
                                        color = Color(0xFFEF4444),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            val showDimsButton = remember(selectedStrokes) {
                                selectedStrokes.any { it.strokeType != StrokeType.TEXT }
                            }
                            if (showDimsButton) {
                                val hasDimsOnSelection = remember(selectedStrokes) {
                                    selectedStrokes.any { it.showDimensions }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (hasDimsOnSelection) (if (state.isDarkTheme) Color(0xFF431407) else Color(0xFFFFF7ED)) else (if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9)))
                                        .clickable { viewModel.toggleSelectedStrokesDimensions() }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Straighten,
                                        contentDescription = "Dimensions",
                                        tint = if (hasDimsOnSelection) BrandOrange else (if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Dims",
                                        color = if (hasDimsOnSelection) BrandOrange else (if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155)),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                                    .clickable { onCopySelection() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Copy",
                                    color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (state.hasStrokeClipboard) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                                        .clickable { onPasteClipboard() }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Paste",
                                        tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Paste",
                                        color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFEE2E2))
                                    .clickable { viewModel.deleteSelectedStrokes() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Remove",
                                    color = Color(0xFFDC2626),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onDismissSelectionToolbar(true) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close toolbar",
                                    tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else {
                    val hasFillableShape = remember(selectedStrokes) {
                        selectedStrokes.any { isFillableShape(it.strokeType) }
                    }
                    val showBorderFillTabs = remember(selectedStrokes, hasFillableShape) {
                        hasFillableShape && selectedStrokes.any { it.strokeType != StrokeType.TEXT }
                    }
                    val activeShape = selectedStrokes.firstOrNull { isFillableShape(it.strokeType) }
                    val currentBorderColor = activeShape?.colorValue ?: state.selectedColor
                    val currentFillColor = activeShape?.fillColor ?: 0
                    val canConvert = remember(selectedStrokes) {
                        selectedStrokes.any { isConvertibleEquationInk(it) }
                    }
                    val selectedEquation = remember(selectedStrokes) {
                        selectedStrokes.singleOrNull { it.strokeType == StrokeType.EQUATION }
                    }
                    val editableStroke = remember(selectedStrokes) {
                        selectedStrokes.singleOrNull {
                            it.strokeType == StrokeType.TEXT ||
                            it.stickerKind.startsWith("flow:") ||
                            it.strokeType in setOf(
                                StrokeType.RECTANGLE,
                                StrokeType.DIAMOND,
                                StrokeType.ELLIPSE,
                                StrokeType.ROUND_RECT,
                                StrokeType.CIRCLE,
                                StrokeType.SQUARE
                            )
                        }
                    }
                    val canEdit = editableStroke != null

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (state.isDarkTheme) Color(0xFF1E293B) else Color.White,
                        border = BorderStroke(1.dp, if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .offset { IntOffset(selectionToolbarOffset.x.roundToInt(), selectionToolbarOffset.y.roundToInt()) }
                            .padding(horizontal = 56.dp)
                            .widthIn(max = 560.dp)
                            .wrapContentWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Drag toolbar",
                                tint = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier
                                    .size(16.dp)
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            selectionToolbarOffset = Offset(
                                                (selectionToolbarOffset.x + dragAmount.x).coerceIn(-1800f, 1800f),
                                                (selectionToolbarOffset.y + dragAmount.y).coerceIn(-1800f, 300f)
                                            )
                                        }
                                    }
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {

                            if (selectedStrokes.size > 1) {
                                Text(
                                    "${selectedStrokes.size}",
                                    color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (showBorderFillTabs) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (state.isDarkTheme) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                                        .padding(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Border Tab
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (selectionColorTarget == "border") BrandOrange else Color.Transparent)
                                            .clickable { selectionColorTarget = "border" }
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, Color(currentBorderColor), CircleShape)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            "Border",
                                            color = if (selectionColorTarget == "border") Color.White else (if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)),
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selectionColorTarget == "border") FontWeight.Bold else FontWeight.Medium
                                        )
                                    }

                                    // Fill Tab
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (selectionColorTarget == "fill") BrandOrange else Color.Transparent)
                                            .clickable { selectionColorTarget = "fill" }
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (currentFillColor == 0) {
                                            Text("⊘", color = if (selectionColorTarget == "fill") Color.White else (if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(currentFillColor))
                                            )
                                        }
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            "Fill",
                                            color = if (selectionColorTarget == "fill") Color.White else (if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)),
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selectionColorTarget == "fill") FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            if (!showBorderFillTabs || selectionColorTarget == "border") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (state.isDarkTheme) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                                        .padding(horizontal = 3.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "−",
                                        color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                val cur = activeShape?.strokeWidth ?: state.strokeWidth
                                                viewModel.setStrokeWidth((cur - 2f).coerceAtLeast(1f))
                                            }
                                            .padding(horizontal = 3.dp)
                                    )
                                    Text(
                                        "${(activeShape?.strokeWidth ?: state.strokeWidth).toInt()}px",
                                        color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    Text(
                                        "+",
                                        color = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                val cur = activeShape?.strokeWidth ?: state.strokeWidth
                                                viewModel.setStrokeWidth((cur + 2f).coerceAtMost(48f))
                                            }
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }

                            // Color swatches: 4–5 common colors plus More Colors (+)
                            ToolbarColorSwatches(
                                selected = if (hasFillableShape && selectionColorTarget == "fill") currentFillColor else currentBorderColor,
                                isDark = state.isDarkTheme,
                                swatchSize = 16.dp,
                                spacing = 4.dp,
                                showCheck = false,
                                showNone = hasFillableShape && selectionColorTarget == "fill",
                                isPaletteOpen = showSelectionColorWheel,
                                onTogglePalette = { showSelectionColorWheel = !showSelectionColorWheel },
                                onPick = { color ->
                                    if (hasFillableShape && selectionColorTarget == "fill") {
                                        viewModel.setSelectionFillColor(color)
                                    } else if (hasFillableShape) {
                                        viewModel.setSelectionBorderColor(color)
                                    } else {
                                        viewModel.recolorSelected(color)
                                    }
                                },
                                onNone = { viewModel.setSelectionFillColor(0) }
                            )

                            if (canEdit && editableStroke != null && state.editingTextId == null) {
                                Text(
                                    text = if (editableStroke.text.isNotEmpty()) "Edit text" else "Type text",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandOrange)
                                        .clickable {
                                            if (editableStroke.strokeType == StrokeType.TEXT) {
                                                viewModel.beginTextEdit(editableStroke.id)
                                            } else {
                                                onEditNodeText(editableStroke.id, editableStroke.text)
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            val translatableStroke = remember(selectedStrokes) {
                                selectedStrokes.firstOrNull { it.text.isNotBlank() }
                            }
                            if (translatableStroke != null && state.editingTextId == null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF6366F1))
                                        .clickable { onOpenQuickTranslate(translatableStroke.id, translatableStroke.text) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = "Translate",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Translate",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (canConvert) {
                                Text(
                                    text = if (state.smartWriteBusy) "Reading…" else "Text",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandOrange)
                                        .clickable(enabled = !state.smartWriteBusy) { viewModel.convertSelectionToText() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            val showDimsButton = remember(selectedStrokes) {
                                selectedStrokes.any { it.strokeType != StrokeType.TEXT }
                            }
                            if (showDimsButton) {
                                val hasDimsOnSelection = remember(selectedStrokes) {
                                    selectedStrokes.any { it.showDimensions }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (hasDimsOnSelection) (if (state.isDarkTheme) Color(0xFF431407) else Color(0xFFFFF7ED)) else (if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9)))
                                        .clickable { viewModel.toggleSelectedStrokesDimensions() }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Straighten,
                                        contentDescription = "Dimensions",
                                        tint = if (hasDimsOnSelection) BrandOrange else (if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Dims",
                                        color = if (hasDimsOnSelection) BrandOrange else (if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155)),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                                    .clickable { onCopySelection() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Copy",
                                    color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (state.hasStrokeClipboard) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                                        .clickable { onPasteClipboard() }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Paste",
                                        tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Paste",
                                        color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFEE2E2))
                                    .clickable { viewModel.deleteSelectedStrokes() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Remove",
                                    color = Color(0xFFDC2626),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onDismissSelectionToolbar(true) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close toolbar",
                                    tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // ── Mindmap / Connector Selection Toolbar ──────────────────────────────
                val mindmapNode = remember(selectedStrokes) {
                    selectedStrokes.firstOrNull { isMindMapNode(it) }
                }
                val mindmapBorderColor = remember(selectedStrokes) {
                    selectedStrokes.firstOrNull()?.colorValue ?: 0xFF1B1F2A.toInt()
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (state.isDarkTheme) Color(0xFF1E293B) else Color.White,
                    border = BorderStroke(1.dp, if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset { IntOffset(selectionToolbarOffset.x.roundToInt(), selectionToolbarOffset.y.roundToInt()) }
                        .wrapContentWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    selectionToolbarOffset = Offset(
                                        (selectionToolbarOffset.x + dragAmount.x).coerceIn(-1800f, 1800f),
                                        (selectionToolbarOffset.y + dragAmount.y).coerceIn(-1800f, 300f)
                                    )
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Drag handle
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Drag toolbar",
                            tint = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )

                        // Count badge when multiple items selected
                        if (selectedStrokes.size > 1) {
                            Text(
                                "${selectedStrokes.size}",
                                color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        ToolbarColorSwatches(
                            selected = mindmapBorderColor,
                            isDark = state.isDarkTheme,
                            swatchSize = 16.dp,
                            spacing = 4.dp,
                            showCheck = false,
                            isPaletteOpen = showSelectionColorWheel,
                            onTogglePalette = { showSelectionColorWheel = !showSelectionColorWheel },
                            onPick = { viewModel.recolorSelected(it) }
                        )

                        // Edit text button for single mindmap node
                        if (mindmapNode != null && state.editingTextId == null) {
                            Text(
                                text = if (mindmapNode.text.isNotEmpty()) "Edit text" else "Type text",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BrandOrange)
                                    .clickable { onEditNodeText(mindmapNode.id, mindmapNode.text) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        // Copy button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable { onCopySelection() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy",
                                tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Copy",
                                color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Paste button
                        if (state.hasStrokeClipboard) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9))
                                    .clickable { onPasteClipboard() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste",
                                    tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Paste",
                                    color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Delete button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFEE2E2))
                                .clickable { viewModel.deleteSelectedStrokes() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Remove",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Remove",
                                color = Color(0xFFDC2626),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Close / dismiss button
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable { onDismissSelectionToolbar(true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close toolbar",
                                tint = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (showSelectionColorWheel) {
                val fillable = selectedStrokes.any { isFillableShape(it.strokeType) }
                val activeShape = selectedStrokes.firstOrNull { isFillableShape(it.strokeType) }
                val pickerColor = if (fillable && selectionColorTarget == "fill") {
                    activeShape?.fillColor ?: 0
                } else {
                    activeShape?.colorValue
                        ?: selectedStrokes.firstOrNull()?.colorValue
                        ?: state.selectedColor
                }
                ColorWheelDialog(
                    initialColor = if (pickerColor == 0) 0xFF1B1F2A.toInt() else pickerColor,
                    isDark = state.isDarkTheme,
                    title = if (fillable && selectionColorTarget == "fill") {
                        stringResource(R.string.shape_fill_color)
                    } else {
                        stringResource(R.string.custom_color)
                    },
                    onColorSelected = { color ->
                        if (fillable && selectionColorTarget == "fill") {
                            viewModel.setSelectionFillColor(color)
                        } else {
                            viewModel.recolorSelected(color)
                        }
                    },
                    onDismiss = { showSelectionColorWheel = false }
                )
            }
            }
        }

        val shapeTools = setOf(
            WhiteboardTool.RECTANGLE,
            WhiteboardTool.CIRCLE,
            WhiteboardTool.DIAMOND,
            WhiteboardTool.LINE,
            WhiteboardTool.ARROW,
            WhiteboardTool.SHAPE,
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
        )
        val activeDockTool = when {
            panel == "ink" -> ActiveDockTool.PEN
            panel == "shapes" -> ActiveDockTool.SHAPES
            panel == "flowchart" -> ActiveDockTool.FLOWCHART
            panel == "stickers" -> ActiveDockTool.STICKERS
            panel == "eraser" -> ActiveDockTool.ERASER
            panel == "geometry" -> ActiveDockTool.GEOMETRY
            panel == "utilities" || panel == "background" -> ActiveDockTool.TOOLS
            state.currentTool in WRITING_TOOLS || state.currentTool == WhiteboardTool.LASSO -> ActiveDockTool.PEN
            state.currentTool == WhiteboardTool.RULER ||
                state.currentTool == WhiteboardTool.COMPASS ||
                state.currentTool == WhiteboardTool.PROTRACTOR ||
                state.currentTool == WhiteboardTool.SET_SQUARE ||
                state.currentTool == WhiteboardTool.FRAME ||
                (state.currentTool == WhiteboardTool.TRIANGLE &&
                    placedMathTools.any { it.kind == MathToolKind.TRIANGLE }) -> ActiveDockTool.GEOMETRY
            state.currentTool in shapeTools -> ActiveDockTool.SHAPES
            state.currentTool == WhiteboardTool.ERASER -> ActiveDockTool.ERASER
            state.currentTool == WhiteboardTool.LASER -> ActiveDockTool.LASER
            state.currentTool == WhiteboardTool.SNIP ||
                state.currentTool == WhiteboardTool.TEXT ||
                state.currentTool == WhiteboardTool.SPOTLIGHT ||
                state.currentTool == WhiteboardTool.SHADE ||
                state.currentTool == WhiteboardTool.MAGNIFIER -> ActiveDockTool.TOOLS
            else -> ActiveDockTool.SELECT
        }
        val visibleTools = remember(state.toolbarToolOrder, state.hiddenToolbarTools) {
            state.toolbarToolOrder.filter { it !in state.hiddenToolbarTools && it in KNOWN_TOOLBAR_TOOLS }
        }
        val density = LocalDensity.current
        val currentVisibleTools by rememberUpdatedState(visibleTools)
        val currentToolOrder by rememberUpdatedState(state.toolbarToolOrder)

        AnimatedVisibility(
            visible = isNavbarVisible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Spacer(Modifier.height(8.dp))

            AnimatedVisibility(
                visible = isPagesListVisible && !isLeftNavbar,
                enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it } + expandVertically(tween(300)),
                exit = fadeOut(tween(250)) + slideOutVertically(tween(300)) { it } + shrinkVertically(tween(300)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp)
            ) {
                PagesThumbnailStrip(
                    state = state,
                    viewModel = viewModel,
                    onPageMenuIndex = { pageMenuIndex = it },
                    onHidePagesList = { isPagesListVisible = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }

            pageToDeleteIndex?.let { idx ->
                val pageTitle = state.pageTitles.getOrElse(idx) { context.getString(R.string.hw_page_fmt, idx + 1) }
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { pageToDeleteIndex = null },
                    containerColor = if (state.isDarkTheme) Color(0xFF1E293B) else Color.White,
                    titleContentColor = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF111827),
                    textContentColor = if (state.isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF4B5563),
                    title = { Text(stringResource(R.string.dialog_delete_page_title, pageTitle), fontWeight = FontWeight.SemiBold) },
                    text = { Text(stringResource(R.string.dialog_delete_page_msg, pageTitle)) },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = {
                                viewModel.deletePage(idx)
                                pageToDeleteIndex = null
                                Toast.makeText(context, "$pageTitle removed", Toast.LENGTH_SHORT).show()
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEF4444)
                            )
                        ) {
                            Text(stringResource(R.string.delete), color = Color.White)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { pageToDeleteIndex = null }) {
                            Text(stringResource(R.string.cancel), color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF6B7280))
                        }
                    }
                )
            }

            pageMenuIndex?.let { idx ->
                PageActionsDialog(
                    pageIndex = idx,
                    title = state.pageTitles.getOrElse(idx) { context.getString(R.string.hw_page_fmt, idx + 1) },
                    documentOpen = state.document != null,
                    pageCount = state.pageCount,
                    onDismiss = { pageMenuIndex = null },
                    onRename = { viewModel.renamePage(idx, it) },
                    onDelete = { pageToDeleteIndex = idx },
                    onDuplicate = { viewModel.duplicatePage(idx) },
                    isDark = state.isDarkTheme
                )
            }

            if (isLeftNavbar) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 84.dp, end = 8.dp)
                ) {
                    val maxPagesStripWidth = maxWidth
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .wrapContentWidth()
                            .onGloballyPositioned {
                                val next = it.boundsInRoot().snapped()
                                onDockBounds(next)
                            }
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isPagesListVisible,
                            enter = fadeIn(tween(250)) + expandHorizontally(tween(300)),
                            exit = fadeOut(tween(250)) + shrinkHorizontally(tween(300))
                        ) {
                            PagesThumbnailStrip(
                                state = state,
                                viewModel = viewModel,
                                onPageMenuIndex = { pageMenuIndex = it },
                                onHidePagesList = { isPagesListVisible = false },
                                modifier = Modifier.widthIn(max = maxPagesStripWidth)
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = !isPagesListVisible,
                            enter = fadeIn(tween(250)) + expandHorizontally(tween(300)),
                            exit = fadeOut(tween(250)) + shrinkHorizontally(tween(300))
                        ) {
                            PagesRestoreButton(
                                modifier = Modifier.padding(bottom = 4.dp),
                                onClick = { isPagesListVisible = true }
                            )
                        }
                    }
                }
            } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        val next = it.boundsInRoot().snapped()
                        onDockBounds(next)
                    },
                verticalAlignment = Alignment.Bottom
            ) {
                if (!isLeftNavbar) {
                    // 1) Left Bar: Main Menu, Exit
                    DockBar(
                        modifier = Modifier
                            .offset { IntOffset(leftBarOffset.x.roundToInt(), leftBarOffset.y.roundToInt()) }
                            .onGloballyPositioned {
                                leftBarBounds = it.boundsInRoot().keptIfSame(leftBarBounds)
                            },
                        isDark = state.isDarkTheme
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .size(width = 16.dp, height = 36.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        leftBarOffset = Offset(
                                            (leftBarOffset.x + dragAmount.x).coerceIn(-1200f, 1200f),
                                            (leftBarOffset.y + dragAmount.y).coerceIn(-1600f, 100f)
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Drag Left Bar",
                                tint = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        if (leftBarOffset != Offset.Zero) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(BrandOrange)
                                    .clickable {
                                        leftBarOffset = Offset.Zero
                                        Toast.makeText(context, "Left bar reset", Toast.LENGTH_SHORT).show()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Reset position",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }

                        DockItem(
                            icon = Icons.Default.Menu,
                            label = stringResource(R.string.tool_main_menu),
                            tint = BrandOrange
                        ) { panel = null; onOpenMenu() }
                    }

                    // 2) Center Bar: Main Tools + Collapse arrow placed close to navbar
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Row(
                            modifier = Modifier.offset { IntOffset(centerBarOffset.x.roundToInt(), centerBarOffset.y.roundToInt()) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DockBar(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(start = 8.dp, end = 4.dp)
                                    .onGloballyPositioned {
                                        centerBarBounds = it.boundsInRoot().keptIfSame(centerBarBounds)
                                    },
                                isDark = state.isDarkTheme
                            ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .size(width = 16.dp, height = 36.dp)
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            centerBarOffset = Offset(
                                                (centerBarOffset.x + dragAmount.x).coerceIn(-1200f, 1200f),
                                                (centerBarOffset.y + dragAmount.y).coerceIn(-1600f, 100f)
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Drag Center Bar",
                                    tint = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            if (centerBarOffset != Offset.Zero) {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(BrandOrange)
                                        .clickable {
                                            centerBarOffset = Offset.Zero
                                            Toast.makeText(context, "Tools bar reset", Toast.LENGTH_SHORT).show()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Reset position",
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }

                            val defaultItemWidthPx = with(density) { 42.dp.toPx() }
                            val swipeUpThresholdPx = with(density) { 36.dp.toPx() }
                            val toolItemWidths = remember { mutableStateMapOf<String, Float>() }

                            visibleTools.forEach { toolId ->
                                key(toolId) {
                                    val isDraggingThis = draggedToolId == toolId
                                    val isAboveNavbar = isDraggingThis && draggedOffset.y < -swipeUpThresholdPx
                                    val itemOffset = if (isDraggingThis) draggedOffset else Offset.Zero

                                    Box(
                                        modifier = Modifier
                                            .zIndex(if (isDraggingThis) 100f else 1f)
                                            .offset { IntOffset(itemOffset.x.roundToInt(), itemOffset.y.roundToInt()) }
                                            .graphicsLayer {
                                                if (isDraggingThis) {
                                                    scaleX = 1.08f
                                                    scaleY = 1.08f
                                                    shadowElevation = 8f
                                                    alpha = 0.92f
                                                }
                                            }
                                            .onSizeChanged { size ->
                                                if (size.width > 0) {
                                                    toolItemWidths[toolId] = size.width.toFloat()
                                                }
                                            }
                                            .pointerInput(toolId) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        draggedToolId = toolId
                                                        draggedOffset = Offset.Zero
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        draggedOffset += dragAmount
                                                        val tools = currentVisibleTools
                                                        val currentIdx = tools.indexOf(toolId)
                                                        val draggingAbove = draggedOffset.y < -swipeUpThresholdPx
                                                        if (!draggingAbove && currentIdx != -1) {
                                                            // Dragging right: swap when dragged offset exceeds half neighbor width
                                                            if (draggedOffset.x > 0 && currentIdx < tools.size - 1) {
                                                                val nextToolId = tools[currentIdx + 1]
                                                                val nextWidth = toolItemWidths[nextToolId] ?: defaultItemWidthPx
                                                                if (draggedOffset.x > nextWidth * 0.5f) {
                                                                    val order = currentToolOrder
                                                                    val orderFrom = order.indexOf(toolId)
                                                                    val orderTo = order.indexOf(nextToolId)
                                                                    if (orderFrom != -1 && orderTo != -1) {
                                                                        viewModel.moveToolbarTool(orderFrom, orderTo)
                                                                        draggedOffset = Offset(draggedOffset.x - nextWidth, draggedOffset.y)
                                                                    }
                                                                }
                                                            }
                                                            // Dragging left: swap when dragged offset exceeds half neighbor width
                                                            else if (draggedOffset.x < 0 && currentIdx > 0) {
                                                                val prevToolId = tools[currentIdx - 1]
                                                                val prevWidth = toolItemWidths[prevToolId] ?: defaultItemWidthPx
                                                                if (draggedOffset.x < -prevWidth * 0.5f) {
                                                                    val order = currentToolOrder
                                                                    val orderFrom = order.indexOf(toolId)
                                                                    val orderTo = order.indexOf(prevToolId)
                                                                    if (orderFrom != -1 && orderTo != -1) {
                                                                        viewModel.moveToolbarTool(orderFrom, orderTo)
                                                                        draggedOffset = Offset(draggedOffset.x + prevWidth, draggedOffset.y)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        if (draggedOffset.y < -swipeUpThresholdPx) {
                                                            viewModel.hideToolbarTool(toolId)
                                                            val toolName = getToolName(context, toolId)
                                                            Toast.makeText(context, context.getString(R.string.toast_moved_to_more, toolName), Toast.LENGTH_SHORT).show()
                                                        }
                                                        draggedToolId = null
                                                        draggedOffset = Offset.Zero
                                                    },
                                                    onDragCancel = {
                                                        draggedToolId = null
                                                        draggedOffset = Offset.Zero
                                                    }
                                                )
                                            }
                                    ) {
                                        if (isAboveNavbar) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFEF4444),
                                                shadowElevation = 6.dp,
                                                modifier = Modifier
                                                    .align(Alignment.TopCenter)
                                                    .offset(y = (-28).dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.ArrowUpward,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Spacer(Modifier.width(2.dp))
                                                    Text(
                                                        text = stringResource(R.string.release_to_move_more),
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        ToolbarToolItemButton(
                                            toolId = toolId,
                                            state = state,
                                            viewModel = viewModel,
                                            activeDockTool = activeDockTool,
                                            panel = panel,
                                            isCurtainVisible = isCurtainVisible,
                                            fillWidth = false,
                                            onSetPanel = { panel = it },
                                            onTogglePanel = { toggle(it) },
                                            onToolIconBounds = { key, bounds -> toolIconBounds[key] = bounds },
                                            onOpenMindmapTemplates = onOpenMindmapTemplates,
                                            onInsertImage = onInsertImage,
                                            onClear = onClear,
                                            onSave = onSave,
                                            onToggleCurtain = onToggleCurtain,
                                            onOpen3DLibrary = onOpen3DLibrary,
                                            context = context
                                        )
                                    }
                                }
                            }

                            // More item (three dots)
                            DockItem(
                                icon = Icons.Default.MoreHoriz,
                                label = stringResource(R.string.tool_more),
                                active = panel == "more_tools",
                                tint = BrandOrange,
                                modifier = Modifier.onGloballyPositioned { toolIconBounds["more_tools"] = it.boundsInRoot() }
                            ) {
                                toggle("more_tools")
                            }
                        }
                    }

                            HideNavbarButton(
                                onBoundsChanged = { bounds ->
                                    rightBarBounds = bounds.keptIfSame(rightBarBounds)
                                },
                                onClick = {
                                    panel = null
                                    isNavbarVisible = false
                                }
                            )
                        }
                    }
                }
            }
            }
        }
    }

        // Left Vertical Dock (when user selects Left Navbar in Main Menu)
        AnimatedVisibility(
            visible = isNavbarVisible && isLeftNavbar,
            enter = fadeIn() + slideInHorizontally { -it },
            exit = fadeOut() + slideOutHorizontally { -it },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .statusBarsPadding()
                .padding(top = 4.dp, bottom = 4.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
            VerticalDockBar(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(bottom = 4.dp)
                    .width(76.dp)
                    .offset { IntOffset(verticalDockOffset.x.roundToInt(), verticalDockOffset.y.roundToInt()) }
                    .onGloballyPositioned {
                        val b = it.boundsInRoot()
                        verticalDockBounds = b.keptIfSame(verticalDockBounds)
                        onSideDockBounds(b.snapped())
                    },
                isDark = state.isDarkTheme
            ) {
                // Drag Handle (=) at top of left dock so user can move it anywhere (e.g. to right side)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                verticalDockOffset = Offset(
                                    (verticalDockOffset.x + dragAmount.x).coerceIn(-100f, 1800f),
                                    (verticalDockOffset.y + dragAmount.y).coerceIn(-900f, 900f)
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Drag Left Navbar",
                        tint = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (verticalDockOffset != Offset.Zero) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(BrandOrange)
                            .clickable {
                                verticalDockOffset = Offset.Zero
                                Toast.makeText(context, "Toolbar reset", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Reset position",
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }

                DockItem(
                    icon = Icons.Default.Menu,
                    label = stringResource(R.string.tool_main_menu),
                    tint = BrandOrange,
                    fillWidth = true
                ) { panel = null; onOpenMenu() }

                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .width(42.dp)
                        .height(1.dp)
                        .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                )

                val defaultItemHeightPx = with(density) { 46.dp.toPx() }
                val swipeOutThresholdPx = with(density) { 44.dp.toPx() }
                val toolItemHeights = remember { mutableStateMapOf<String, Float>() }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    visibleTools.forEach { toolId ->
                        key(toolId) {
                            val isDraggingThis = draggedToolId == toolId
                            val isSwipedOut = isDraggingThis && draggedOffset.x > swipeOutThresholdPx
                            val itemOffset = if (isDraggingThis) draggedOffset else Offset.Zero

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDraggingThis) 100f else 1f)
                                    .offset { IntOffset(itemOffset.x.roundToInt(), itemOffset.y.roundToInt()) }
                                    .graphicsLayer {
                                        if (isDraggingThis) {
                                            scaleX = 1.06f
                                            scaleY = 1.06f
                                            shadowElevation = 8f
                                            alpha = 0.92f
                                        }
                                    }
                                    .onSizeChanged { size ->
                                        if (size.height > 0) {
                                            toolItemHeights[toolId] = size.height.toFloat()
                                        }
                                    }
                                    .pointerInput(toolId, isLeftNavbar) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggedToolId = toolId
                                                draggedOffset = Offset.Zero
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                draggedOffset += dragAmount
                                                val tools = currentVisibleTools
                                                val currentIdx = tools.indexOf(toolId)
                                                val draggingOut = draggedOffset.x > swipeOutThresholdPx
                                                if (!draggingOut && currentIdx != -1) {
                                                    if (draggedOffset.y > 0 && currentIdx < tools.size - 1) {
                                                        val nextToolId = tools[currentIdx + 1]
                                                        val nextH = toolItemHeights[nextToolId] ?: defaultItemHeightPx
                                                        if (draggedOffset.y > nextH * 0.5f) {
                                                            val order = currentToolOrder
                                                            val orderFrom = order.indexOf(toolId)
                                                            val orderTo = order.indexOf(nextToolId)
                                                            if (orderFrom != -1 && orderTo != -1) {
                                                                viewModel.moveToolbarTool(orderFrom, orderTo)
                                                                draggedOffset = Offset(draggedOffset.x, draggedOffset.y - nextH)
                                                            }
                                                        }
                                                    } else if (draggedOffset.y < 0 && currentIdx > 0) {
                                                        val prevToolId = tools[currentIdx - 1]
                                                        val prevH = toolItemHeights[prevToolId] ?: defaultItemHeightPx
                                                        if (draggedOffset.y < -prevH * 0.5f) {
                                                            val order = currentToolOrder
                                                            val orderFrom = order.indexOf(toolId)
                                                            val orderTo = order.indexOf(prevToolId)
                                                            if (orderFrom != -1 && orderTo != -1) {
                                                                viewModel.moveToolbarTool(orderFrom, orderTo)
                                                                draggedOffset = Offset(draggedOffset.x, draggedOffset.y + prevH)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                if (draggedOffset.x > swipeOutThresholdPx) {
                                                    viewModel.hideToolbarTool(toolId)
                                                    val toolName = getToolName(context, toolId)
                                                    Toast.makeText(context, context.getString(R.string.toast_moved_to_more, toolName), Toast.LENGTH_SHORT).show()
                                                }
                                                draggedToolId = null
                                                draggedOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggedToolId = null
                                                draggedOffset = Offset.Zero
                                            }
                                        )
                                    }
                            ) {
                                ToolbarToolItemButton(
                                    toolId = toolId,
                                    state = state,
                                    viewModel = viewModel,
                                    activeDockTool = activeDockTool,
                                    panel = panel,
                                    isCurtainVisible = isCurtainVisible,
                                    fillWidth = true,
                                    onSetPanel = { panel = it },
                                    onTogglePanel = { toggle(it) },
                                    onToolIconBounds = { key, bounds -> toolIconBounds[key] = bounds },
                                    onOpenMindmapTemplates = onOpenMindmapTemplates,
                                    onInsertImage = onInsertImage,
                                    onClear = onClear,
                                    onSave = onSave,
                                    onToggleCurtain = onToggleCurtain,
                                    onOpen3DLibrary = onOpen3DLibrary,
                                    context = context
                                )

                                if (isSwipedOut) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFEF4444),
                                        shadowElevation = 6.dp,
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .offset(x = 84.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.ArrowForward,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = stringResource(R.string.release_to_move_more),
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .width(42.dp)
                        .height(1.dp)
                        .background(if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                )

                DockItem(
                    icon = Icons.Default.MoreHoriz,
                    label = stringResource(R.string.tool_more),
                    active = panel == "more_tools",
                    tint = BrandOrange,
                    fillWidth = true,
                    modifier = Modifier.onGloballyPositioned { toolIconBounds["more_tools"] = it.boundsInRoot() }
                ) {
                    toggle("more_tools")
                }
            }

            HideNavbarButton(
                compactVertical = true,
                onBoundsChanged = { bounds ->
                    rightBarBounds = bounds.keptIfSame(rightBarBounds)
                },
                onClick = {
                    panel = null
                    isNavbarVisible = false
                }
            )
            }
        }

        AnimatedVisibility(
            visible = !isNavbarVisible,
            enter = if (isLeftNavbar) fadeIn() else fadeIn() + slideInHorizontally { -it },
            exit = if (isLeftNavbar) fadeOut() else fadeOut() + slideOutHorizontally { -it },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(
                    if (isLeftNavbar) Modifier.padding(start = 14.dp, bottom = 4.dp) else Modifier
                )
        ) {
            NavbarGradientArrowButton(
                icon = if (isLeftNavbar) Icons.Default.KeyboardArrowDown else Icons.Default.ChevronRight,
                contentDescription = "Show navigation bar",
                compactVertical = isLeftNavbar,
                onClick = { isNavbarVisible = true }
            )
        }

        AnimatedVisibility(
            visible = !isPagesListVisible && isNavbarVisible && !isLeftNavbar,
            enter = fadeIn(tween(250)) + slideInHorizontally(tween(300)) { -it },
            exit = fadeOut(tween(250)) + slideOutHorizontally(tween(300)) { -it },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 76.dp, start = 8.dp)
        ) {
            PagesRestoreButton(onClick = { isPagesListVisible = true })
        }

        val expectedPopoverWidthPx = remember(panel) {
            val dpWidth = when (panel) {
                "eraser" -> 280.dp
                "flowchart" -> 310.dp
                "stickers" -> 340.dp
                "shapes" -> 340.dp
                "geometry" -> 340.dp
                "ink" -> 376.dp
                "utilities" -> 440.dp
                "more" -> 320.dp
                "profile" -> 300.dp
                "background" -> 340.dp
                "color" -> 300.dp
                else -> 320.dp
            }
            with(density) { dpWidth.toPx() }
        }
        var popoverMeasuredWidthPx by remember { mutableFloatStateOf(0f) }
        var popoverMeasuredHeightPx by remember { mutableFloatStateOf(0f) }
        val activePopoverWidthPx = if (popoverMeasuredWidthPx > 0f) popoverMeasuredWidthPx else expectedPopoverWidthPx
        val activePopoverHeightPx = if (popoverMeasuredHeightPx > 0f) popoverMeasuredHeightPx else with(density) { 360.dp.toPx() }

        if (panel != null) {
            val iconBounds = toolIconBounds[panel]
            val chromeBounds = chromeRootBounds
            val minMarginPx = with(density) { 6.dp.toPx() }
            val dockGapPx = with(density) { 10.dp.toPx() }
            val localX = if (isLeftNavbar) {
                val sideDock = verticalDockBounds
                if (chromeBounds != null && sideDock != null) {
                    val dockRightInChrome = sideDock.right - chromeBounds.left
                    val dockLeftInChrome = sideDock.left - chromeBounds.left
                    val maxX = (chromeBounds.width - activePopoverWidthPx - minMarginPx).coerceAtLeast(minMarginPx)
                    val preferredRightX = dockRightInChrome + dockGapPx
                    if (preferredRightX + activePopoverWidthPx <= chromeBounds.width - minMarginPx) {
                        preferredRightX.coerceIn(minMarginPx, maxX)
                    } else {
                        (dockLeftInChrome - dockGapPx - activePopoverWidthPx).coerceIn(minMarginPx, maxX)
                    }
                } else {
                    with(density) { 92.dp.toPx() }
                }
            } else if (iconBounds != null && chromeBounds != null) {
                val iconCenterXInChrome = iconBounds.center.x - chromeBounds.left
                val idealLeft = iconCenterXInChrome - (activePopoverWidthPx / 2f)
                val maxX = (chromeBounds.width - activePopoverWidthPx - minMarginPx).coerceAtLeast(minMarginPx)
                idealLeft.coerceIn(minMarginPx, maxX)
            } else {
                0f
            }
            val localY = if (isLeftNavbar) {
                if (chromeBounds != null) {
                    val minY = with(density) { 64.dp.toPx() }
                    val maxY = (chromeBounds.height - activePopoverHeightPx - minMarginPx).coerceAtLeast(minY)
                    val anchorBounds = iconBounds ?: verticalDockBounds
                    val anchorCenterYInChrome = if (anchorBounds != null) {
                        anchorBounds.center.y - chromeBounds.top
                    } else {
                        chromeBounds.height / 2f
                    }
                    (anchorCenterYInChrome - (activePopoverHeightPx / 2f)).coerceIn(minY, maxY)
                } else {
                    with(density) { 80.dp.toPx() }
                }
            } else {
                0f
            }

            val dragOffsetX = if (isLeftNavbar) {
                when (panel) {
                    "shapes" -> shapesWindowOffset.x
                    "geometry" -> geometryWindowOffset.x
                    else -> 0f
                }
            } else {
                when (panel) {
                    "shapes" -> shapesWindowOffset.x
                    "geometry" -> geometryWindowOffset.x
                    "profile" -> leftBarOffset.x
                    else -> centerBarOffset.x
                }
            }
            val dragOffsetY = if (isLeftNavbar) {
                when (panel) {
                    "shapes" -> shapesWindowOffset.y
                    "geometry" -> geometryWindowOffset.y
                    else -> 0f
                }
            } else {
                when (panel) {
                    "shapes" -> shapesWindowOffset.y + centerBarOffset.y
                    "geometry" -> geometryWindowOffset.y + centerBarOffset.y
                    "profile" -> leftBarOffset.y
                    else -> centerBarOffset.y
                }
            }

            Box(
                modifier = Modifier
                    .align(
                        if (isLeftNavbar) {
                            Alignment.TopStart
                        } else if (iconBounds != null) {
                            Alignment.BottomStart
                        } else {
                            Alignment.BottomCenter
                        }
                    )
                    .then(if (isLeftNavbar) Modifier else Modifier.padding(bottom = 60.dp))
                    .offset {
                        if (isLeftNavbar) {
                            IntOffset((localX + dragOffsetX).roundToInt(), (localY + dragOffsetY).roundToInt())
                        } else if (iconBounds != null) {
                            IntOffset((localX + dragOffsetX).roundToInt(), dragOffsetY.roundToInt())
                        } else {
                            IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt())
                        }
                    }
                    .onGloballyPositioned {
                        val width = it.size.width.toFloat()
                        if (kotlin.math.abs(width - popoverMeasuredWidthPx) > 2f) {
                            popoverMeasuredWidthPx = width
                        }
                        val height = it.size.height.toFloat()
                        if (kotlin.math.abs(height - popoverMeasuredHeightPx) > 2f) {
                            popoverMeasuredHeightPx = height
                        }
                    }
            ) {
                when (panel) {
                    "profile" -> DockPopover(title = "Profile", maxWidth = 300.dp, onClose = { panel = null }) {
                        Text(
                            text = state.userName.ifBlank { "Teacher" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                        )
                        Spacer(Modifier.height(6.dp))
                        PopoverRow(Icons.Default.Edit, "Rename board") {
                            panel = null
                            onRename()
                        }
                    }
                    "flowchart" -> DockPopover(title = "Flowchart & Nodes", maxWidth = 310.dp, onClose = { panel = null }) {
                        PopoverRow(Icons.Default.Dashboard, "3-Node Connected Flowchart") {
                            viewModel.createThreeNodeFlowchart(Offset(320f, 360f))
                            panel = null
                        }
                        PopoverRow(Icons.Default.CropSquare, "Process Node (Rectangle)") {
                            viewModel.addFlowchartNode("process", Offset(420f, 360f))
                            panel = null
                        }
                        PopoverRow(Icons.Default.Diamond, "Decision Node (Diamond)") {
                            viewModel.addFlowchartNode("decision", Offset(420f, 360f))
                            panel = null
                        }
                        PopoverRow(Icons.Default.RadioButtonUnchecked, "Terminator Node (Start/End)") {
                            viewModel.addFlowchartNode("terminator", Offset(420f, 360f))
                            panel = null
                        }
                    }
                    "stickers" -> DockPopover(maxWidth = 340.dp, scrollable = false) {
                        StickerEmojiPanelContent(
                            onSelectSticker = { kind, text ->
                                onSelectSticker(kind, text)
                                panel = null
                            },
                            onClose = { panel = null }
                        )
                    }
                    "shapes" -> {
                        ShapeToolPanel(
                            state = state,
                            viewModel = viewModel,
                            onClose = { panel = null },
                            onDrag = { dragAmount ->
                                shapesWindowOffset = Offset(
                                    (shapesWindowOffset.x + dragAmount.x).coerceIn(-1800f, 1800f),
                                    (shapesWindowOffset.y + dragAmount.y).coerceIn(-1800f, if (isLeftNavbar) 1800f else 0f)
                                )
                            }
                        )
                    }
                    "geometry" -> {
                        GeometryToolPanel(
                            state = state,
                            viewModel = viewModel,
                            placed = placedMathTools,
                            pxPerCm = pxPerCm,
                            onMathDrag = onMathDrag,
                            onMathDragEnd = onMathDragEnd,
                            onMathAdjust = onMathAdjust,
                            onClose = { panel = null },
                            onDrag = { dragAmount ->
                                geometryWindowOffset = Offset(
                                    (geometryWindowOffset.x + dragAmount.x).coerceIn(-1800f, 1800f),
                                    (geometryWindowOffset.y + dragAmount.y).coerceIn(-1800f, if (isLeftNavbar) 1800f else 0f)
                                )
                            }
                        )
                    }
                    "media" -> DockPopover(title = "Media", onClose = { panel = null }) {
                        PopoverRow(Icons.Default.Description, "PDF or PowerPoint") { panel = null; onOpenDocument() }
                        PopoverRow(Icons.Default.Image, "Image from device") { panel = null; onInsertImage() }
                        PopoverRow(Icons.Default.Search, "Google Images") { panel = null; onSearchImages() }
                        PopoverRow(Icons.Default.Videocam, "Video from device") { panel = null; onInsertVideo() }
                        PopoverRow(Icons.Default.OndemandVideo, "YouTube") { panel = null; onYouTube() }
                        PopoverRow(Icons.Default.Language, "Website") { panel = null; onWebEmbed() }
                        PopoverRow(Icons.Default.CenterFocusStrong, "Spotlight", state.currentTool == WhiteboardTool.SPOTLIGHT) {
                            viewModel.setTool(WhiteboardTool.SPOTLIGHT); panel = null
                        }
                        PopoverRow(Icons.Default.Curtains, stringResource(R.string.curtain_title), isCurtainVisible) {
                            onToggleCurtain()
                            panel = null
                        }
                        if (state.currentTool == WhiteboardTool.SPOTLIGHT) {
                            Text(stringResource(R.string.label_spotlight_size), fontSize = 12.sp, color = Color(0xFF6B7280))
                            Slider(
                                value = spotlightRadius.coerceIn(60f, 360f),
                                onValueChange = onSpotlightRadius,
                                valueRange = 60f..360f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        PopoverRow(Icons.Default.ZoomIn, "Magnifier", state.currentTool == WhiteboardTool.MAGNIFIER) {
                            viewModel.setTool(WhiteboardTool.MAGNIFIER); panel = null
                        }
                        PopoverRow(Icons.Default.TextFields, "Text", state.currentTool == WhiteboardTool.TEXT) {
                            viewModel.setTool(WhiteboardTool.TEXT); panel = null
                        }
                        PopoverRow(Icons.Default.Description, "Sticky note", state.currentTool == WhiteboardTool.STICKY_NOTE) {
                            viewModel.setTool(WhiteboardTool.STICKY_NOTE); panel = null
                        }
                    }
                    "add" -> DockPopover(title = "Add", onClose = { panel = null }) {
                        PopoverRow(Icons.Default.TextFields, "Text") {
                            viewModel.setTool(WhiteboardTool.TEXT); panel = null
                        }
                        PopoverRow(Icons.Default.Description, "Sticky note") {
                            viewModel.setTool(WhiteboardTool.STICKY_NOTE); panel = null
                        }
                        PopoverRow(Icons.Default.Image, "Image") { panel = null; onInsertImage() }
                        PopoverRow(Icons.Default.Code, "Web embed") { panel = null; onWebEmbed() }
                        PopoverRow(Icons.Default.ViewInAr, stringResource(R.string.tool_3d_model)) {
                            panel = null
                            onOpen3DLibrary()
                        }
                        PopoverRow(Icons.Default.Science, "Virtual Labs") {
                            panel = null
                            onOpenVirtualLabs()
                        }
                    }
                    "split" -> DockPopover(title = "Split Screen", onClose = { panel = null }) {
                        Text(
                            "Each panel keeps its own ink.",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280)
                        )
                        Spacer(Modifier.height(4.dp))
                        listOf(2, 3, 4, 6).forEach { count ->
                            PopoverRow(Icons.Default.Dashboard, "$count panels", state.splitCount == count) {
                                viewModel.setSplit(count)
                                panel = null
                            }
                        }
                        if (state.splitCount > 1) {
                            PopoverRow(Icons.Default.CropFree, "Full canvas") {
                                viewModel.requestCloseSplit()
                                panel = null
                            }
                        }
                    }
                    "more" -> DockPopover(title = "More Options", onClose = { panel = null }) {
                        PopoverRow(Icons.Default.PanTool, "Hand", state.currentTool == WhiteboardTool.HAND) {
                            viewModel.setTool(WhiteboardTool.HAND); panel = null
                        }
                        PopoverRow(Icons.Default.Highlight, "Laser", state.currentTool == WhiteboardTool.LASER) {
                            viewModel.setTool(WhiteboardTool.LASER); panel = null
                        }
                        PopoverRow(Icons.Default.Gesture, stringResource(R.string.util_lasso), state.currentTool == WhiteboardTool.LASSO) {
                            viewModel.setTool(WhiteboardTool.LASSO); panel = null
                        }
                        PopoverRow(Icons.Default.FormatColorFill, stringResource(R.string.util_bucket_fill), state.currentTool == WhiteboardTool.BUCKET_FILL) {
                            viewModel.setTool(WhiteboardTool.BUCKET_FILL); panel = null
                        }
                        if (state.smartWriteEnabled) {
                            Text(
                                stringResource(R.string.smart_write_tip),
                                fontSize = 11.sp,
                                color = Color(0xFF6B7280)
                            )
                        }
                        PopoverRow(Icons.Default.GridOn, stringResource(R.string.popover_background)) { panel = "background" }
                        PopoverRow(Icons.Default.IosShare, stringResource(R.string.menu_export_lesson)) { panel = null; onExport() }
                        PopoverRow(Icons.Default.FolderOpen, stringResource(R.string.menu_open_iwb)) { panel = null; onOpenIwb() }
                        PopoverRow(Icons.Default.HelpOutline, stringResource(R.string.menu_help)) { panel = null; onHelp() }
                        PopoverRow(Icons.Default.HourglassBottom, stringResource(R.string.util_timer), isTimerVisible) { panel = null; onToggleTimer() }
                        PopoverRow(Icons.Default.Timer, stringResource(R.string.util_stopwatch), isStopwatchVisible) { panel = null; onToggleStopwatch() }
                        PopoverRow(Icons.Default.Calculate, stringResource(R.string.util_calculator), isCalculatorVisible) { panel = null; onToggleCalculator() }
                        PopoverRow(Icons.Default.Science, stringResource(R.string.util_periodic), isPeriodicTableVisible) { panel = null; onTogglePeriodicTable() }
                        PopoverRow(Icons.Default.Science, "Virtual Labs") { panel = null; onOpenVirtualLabs() }
                        PopoverRow(Icons.Default.Language, "AI Translator", isTranslatorVisible) { panel = null; onToggleTranslator() }
                        PopoverRow(Icons.Default.CleaningServices, stringResource(R.string.tool_clean_all)) { panel = null; onCleanAll() }
                        PopoverRow(Icons.Default.LayersClear, stringResource(R.string.clear_all)) { panel = null; onClear() }
                        PopoverRow(Icons.Default.Save, stringResource(R.string.tool_save)) { panel = null; onSave() }
                        PopoverRow(Icons.Default.Description, stringResource(R.string.save_slides_pdf)) { panel = null; onSaveSlides() }
                        PopoverRow(Icons.Default.Add, stringResource(R.string.popover_zoom_in)) { onZoomIn() }
                        PopoverRow(Icons.Default.ChevronLeft, stringResource(R.string.popover_zoom_out)) { onZoomOut() }
                        PopoverRow(Icons.Default.CropFree, stringResource(R.string.popover_fit)) { panel = null; onFit() }
                    }
                    "more_tools" -> DockPopover(title = stringResource(R.string.more_tools_title), onClose = { panel = null }, maxWidth = 480.dp) {
                        val hiddenList = ALL_CUSTOMIZABLE_TOOLS.filter { it in state.hiddenToolbarTools || it !in state.toolbarToolOrder }
                        if (hiddenList.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.MoreHoriz,
                                    contentDescription = null,
                                    tint = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.more_tools_empty),
                                    fontSize = 12.5.sp,
                                    color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.more_tools_hint),
                                fontSize = 11.5.sp,
                                color = if (state.isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                hiddenList.forEach { toolId ->
                                    val info = getToolDisplayInfo(toolId)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (state.isDarkTheme) Color(0xFF334155) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (state.isDarkTheme) Color(0xFF475569) else Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    panel = null
                                                    when (toolId) {
                                                        "select" -> viewModel.setTool(WhiteboardTool.SELECT)
                                                        "pen" -> viewModel.setTool(state.inkTool)
                                                        "flowchart" -> toggle("flowchart")
                                                        "stickers" -> onOpenStickerEmoji()
                                                        "shapes" -> { panel = "shapes"; viewModel.setTool(WhiteboardTool.SHAPE) }
                                                        "eraser" -> { viewModel.setTool(WhiteboardTool.ERASER); toggle("eraser") }
                                                        "laser" -> viewModel.setTool(WhiteboardTool.LASER)
                                                        "geometry" -> toggle("geometry")
                                                        "models" -> onOpen3DLibrary()
                                                        "tools" -> toggle("utilities")
                                                        "text" -> viewModel.setTool(WhiteboardTool.TEXT)
                                                        "image" -> onInsertImage()
                                                        "clear" -> onClear()
                                                        "background" -> toggle("background")
                                                        "undo" -> viewModel.undo()
                                                        "redo" -> viewModel.redo()
                                                        "save" -> { onSave(); Toast.makeText(context, context.getString(R.string.toast_saved), Toast.LENGTH_SHORT).show() }
                                                        "live" -> onToggleLiveSession()
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(info.tint.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    info.icon,
                                                    contentDescription = info.name,
                                                    tint = info.tint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = info.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (state.isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF2563EB),
                                                modifier = Modifier.clickable {
                                                    viewModel.showToolbarTool(toolId)
                                                    Toast.makeText(context, context.getString(R.string.toast_restored_to_toolbar, info.name), Toast.LENGTH_SHORT).show()
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.Add,
                                                        contentDescription = "Add to toolbar",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(
                                                        text = stringResource(R.string.action_add),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.resetToolbarTools()
                                    Toast.makeText(context, context.getString(R.string.toast_toolbar_reset), Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.customize_toolbar_reset), fontSize = 12.sp)
                            }
                        }
                    }
                    "utilities" -> DockPopover(maxWidth = 580.dp, maxHeight = 210.dp, scrollable = false) {
                        val utilityTools = setOf(
                            WhiteboardTool.SPOTLIGHT,
                            WhiteboardTool.SHADE,
                            WhiteboardTool.MAGNIFIER,
                            WhiteboardTool.TEXT
                        )
                        var toolTab by remember {
                            mutableStateOf(if (state.currentTool in utilityTools || isCurtainVisible) 2 else 0)
                        }
                        val tabs = listOf(
                            stringResource(R.string.tab_board),
                            stringResource(R.string.tab_media),
                            stringResource(R.string.tab_utilities),
                            stringResource(R.string.tab_lesson),
                            stringResource(R.string.tab_view),
                            stringResource(R.string.tab_activities)
                        )
                        ToolCategoryTabs(tabs, toolTab) { toolTab = it }
                        Spacer(Modifier.height(8.dp))
                        val tiles = when (toolTab) {
                            0 -> listOf(
                                ToolTile(Icons.Default.PanTool, stringResource(R.string.util_hand), Color(0xFF2563EB), state.currentTool == WhiteboardTool.HAND) {
                                    viewModel.setTool(WhiteboardTool.HAND); panel = null
                                },
                                ToolTile(Icons.Default.Gesture, stringResource(R.string.util_lasso), Color(0xFF0EA5E9), state.currentTool == WhiteboardTool.LASSO) {
                                    viewModel.setTool(WhiteboardTool.LASSO); panel = null
                                },
                                ToolTile(Icons.Default.Crop, stringResource(R.string.tool_snip), Color(0xFF06B6D4), state.currentTool == WhiteboardTool.SNIP) {
                                    if (state.currentTool == WhiteboardTool.SNIP) {
                                        viewModel.setTool(WhiteboardTool.PEN)
                                    } else {
                                        viewModel.setTool(WhiteboardTool.SNIP)
                                    }
                                    panel = null
                                },
                                ToolTile(Icons.Default.FormatColorFill, stringResource(R.string.util_bucket_fill), Color(0xFF8B5CF6), state.currentTool == WhiteboardTool.BUCKET_FILL) {
                                    viewModel.setTool(WhiteboardTool.BUCKET_FILL); panel = null
                                },
                                ToolTile(Icons.Default.GridOn, stringResource(R.string.popover_background), Color(0xFF10B981)) { panel = "background" },
                                ToolTile(
                                    if (state.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    if (state.isDarkTheme) stringResource(R.string.theme_light) else stringResource(R.string.theme_dark),
                                    Color(0xFFF59E0B),
                                    state.isDarkTheme
                                ) {
                                    viewModel.toggleAppTheme()
                                }
                            )
                            1 -> listOf(
                                ToolTile(Icons.Default.Description, stringResource(R.string.util_pdf), Color(0xFFEF4444)) { panel = null; onOpenDocument() },
                                ToolTile(Icons.Default.Image, stringResource(R.string.util_image), Color(0xFF2563EB)) { panel = null; onInsertImage() },
                                ToolTile(Icons.Default.Search, stringResource(R.string.util_google), Color(0xFF0EA5E9)) { panel = null; onSearchImages() },
                                ToolTile(Icons.Default.Videocam, stringResource(R.string.util_video), Color(0xFF8B5CF6)) { panel = null; onInsertVideo() },
                                ToolTile(Icons.Default.OndemandVideo, stringResource(R.string.util_youtube), Color(0xFFEF4444)) { panel = null; onYouTube() },
                                ToolTile(Icons.Default.Language, stringResource(R.string.util_website), Color(0xFF10B981)) { panel = null; onWebEmbed() }
                            )
                            2 -> listOf(
                                ToolTile(Icons.Default.HourglassBottom, stringResource(R.string.util_timer), Color(0xFFF59E0B), isTimerVisible) {
                                    panel = null; onToggleTimer()
                                },
                                ToolTile(Icons.Default.Timer, stringResource(R.string.util_stopwatch), Color(0xFF6366F1), isStopwatchVisible) {
                                    panel = null; onToggleStopwatch()
                                },
                                ToolTile(Icons.Default.Calculate, stringResource(R.string.util_calculator), Color(0xFF0EA5E9), isCalculatorVisible) {
                                    panel = null; onToggleCalculator()
                                },
                                ToolTile(Icons.Default.Language, stringResource(R.string.util_ai_translator), Color(0xFF6366F1), isTranslatorVisible) {
                                    panel = null; onToggleTranslator()
                                },
                                ToolTile(Icons.Default.Science, stringResource(R.string.util_periodic), Color(0xFF10B981), isPeriodicTableVisible) {
                                    panel = null; onTogglePeriodicTable()
                                },
                                ToolTile(Icons.Default.Science, stringResource(R.string.virtual_labs_title), Color(0xFF2563EB)) {
                                    panel = null; onOpenVirtualLabs()
                                },
                                ToolTile(Icons.Default.Functions, stringResource(R.string.ai_tool_formula_solver), Color(0xFF4F46E5)) {
                                    panel = null; onOpenFormulaSolver()
                                },
                                ToolTile(Icons.Default.Slideshow, stringResource(R.string.ai_tool_ppt_generator), Color(0xFFDC2626)) {
                                    panel = null; onOpenPptGenerator()
                                },
                                ToolTile(Icons.Default.Summarize, stringResource(R.string.util_summarize), Color(0xFF0D9488)) {
                                    panel = null; onOpenSummarizer()
                                },
                                ToolTile(Icons.Default.Curtains, stringResource(R.string.curtain_title), Color(0xFF8B5CF6), isCurtainVisible) {
                                    panel = null; onToggleCurtain()
                                },
                                ToolTile(Icons.Default.ZoomIn, stringResource(R.string.util_magnifier), Color(0xFF6366F1), state.currentTool == WhiteboardTool.MAGNIFIER) {
                                    viewModel.setTool(WhiteboardTool.MAGNIFIER); panel = null
                                },
                                ToolTile(Icons.Default.TextFields, stringResource(R.string.util_text), Color(0xFF2563EB), state.currentTool == WhiteboardTool.TEXT) {
                                    viewModel.setTool(WhiteboardTool.TEXT); panel = null
                                }
                            )
                            3 -> listOf(
                                ToolTile(Icons.Default.FolderOpen, "GYOASH", Color(0xFF2563EB)) { panel = null; onOpenIwb() },
                                ToolTile(Icons.Default.IosShare, stringResource(R.string.menu_export_lesson), Color(0xFF2563EB)) { panel = null; onExport() },
                                ToolTile(Icons.Default.Description, stringResource(R.string.save_slides_pdf), Color(0xFFEF4444)) { panel = null; onSaveSlides() },
                                ToolTile(Icons.Default.HelpOutline, stringResource(R.string.menu_help), Color(0xFF6B7280)) { panel = null; onHelp() }
                            )
                            4 -> buildList {
                                add(ToolTile(Icons.Default.ZoomIn, stringResource(R.string.popover_zoom_in), Color(0xFF0EA5E9)) { onZoomIn() })
                                add(ToolTile(Icons.Default.ZoomOut, stringResource(R.string.popover_zoom_out), Color(0xFF6366F1)) { onZoomOut() })
                                add(ToolTile(Icons.Default.CropFree, stringResource(R.string.popover_fit), Color(0xFF10B981)) { panel = null; onFit() })
                                listOf(2, 3, 4, 6).forEach { count ->
                                    add(
                                        ToolTile(
                                            Icons.Default.Dashboard,
                                            context.getString(R.string.util_panels, count),
                                            Color(0xFF6366F1),
                                            state.splitCount == count
                                        ) {
                                            viewModel.setSplit(count)
                                            panel = null
                                        }
                                    )
                                }
                                if (state.splitCount > 1) {
                                    add(
                                        ToolTile(Icons.Default.CropFree, stringResource(R.string.util_full), Color(0xFF1F2937)) {
                                            viewModel.requestCloseSplit()
                                            panel = null
                                        }
                                    )
                                }
                            }
                            else -> listOf(
                                ToolTile(Icons.Default.Style, stringResource(R.string.act_flash_cards), Color(0xFF8B5CF6)) {
                                    panel = null; onOpenFlashCards()
                                },
                                ToolTile(Icons.Default.Casino, stringResource(R.string.act_spin_wheel), Color(0xFFF59E0B)) {
                                    panel = null; onOpenSpinWheel()
                                },
                                ToolTile(Icons.Default.GridOn, stringResource(R.string.act_crossword), Color(0xFF10B981)) {
                                    panel = null; onOpenCrossword()
                                },
                                ToolTile(Icons.Default.Search, stringResource(R.string.act_word_search), Color(0xFF14B8A6)) {
                                    panel = null; onOpenWordSearch()
                                },
                                ToolTile(Icons.Default.EmojiEvents, stringResource(R.string.act_quiz), Color(0xFF0EA5E9)) {
                                    panel = null; onOpenQuizLeaderboard()
                                },
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            ToolIconGrid(tiles)
                            if (toolTab == 0 && state.smartWriteEnabled) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    stringResource(R.string.smart_write_tip),
                                    fontSize = 11.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                            if (toolTab == 4) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.split_panel_ink_hint),
                                    fontSize = 11.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                        }
                    }
                    "eraser" -> DockPopover(maxWidth = 280.dp, scrollable = false) {
                        EraserToolPanel(
                            state = state,
                            viewModel = viewModel,
                            onClose = { panel = null }
                        )
                    }
                    "ink" -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        DockPopover(maxWidth = 360.dp, maxHeight = 210.dp, scrollable = false) {
                            InkToolPanel(
                                state = state,
                                viewModel = viewModel,
                                showColorWheel = showInkColorWheel,
                                onToggleColorWheel = { showInkColorWheel = !showInkColorWheel },
                                onClose = {
                                    panel = null
                                    showInkColorWheel = false
                                }
                            )
                        }
                        if (showInkColorWheel) {
                            val activeColor = if (state.useSecondaryPenColor) state.secondaryColor else state.selectedColor
                            ColorWheelPanel(
                                initialColor = if (activeColor == 0) 0xFF1B1F2A.toInt() else activeColor,
                                isDark = state.isDarkTheme,
                                title = stringResource(R.string.ink_colour),
                                onColorSelected = { color ->
                                    if (state.useSecondaryPenColor) {
                                        viewModel.setSecondaryColor(color)
                                    } else {
                                        viewModel.setColor(color)
                                    }
                                },
                                onClose = { showInkColorWheel = false }
                            )
                        }
                    }
                    "color" -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        DockPopover(title = "Stroke & Width", onClose = { panel = null; showStrokeColorWheel = false }) {
                            ToolbarColorSwatches(
                                selected = state.selectedColor,
                                isDark = state.isDarkTheme,
                                swatchSize = 22.dp,
                                isPaletteOpen = showStrokeColorWheel,
                                onTogglePalette = { showStrokeColorWheel = !showStrokeColorWheel },
                                onPick = { viewModel.setColor(it) }
                            )
                            Spacer(Modifier.height(8.dp))
                            Slider(
                                value = state.strokeWidth,
                                onValueChange = { viewModel.setStrokeWidth(it) },
                                valueRange = 1f..50f,
                                modifier = Modifier.width(220.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = BrandOrange,
                                    activeTrackColor = BrandOrange,
                                    inactiveTrackColor = Color(0xFFFFEDD5)
                                )
                            )
                        }
                        if (showStrokeColorWheel) {
                            ColorWheelPanel(
                                initialColor = if (state.selectedColor == 0) 0xFF1B1F2A.toInt() else state.selectedColor,
                                isDark = state.isDarkTheme,
                                title = stringResource(R.string.custom_color),
                                onColorSelected = { viewModel.setColor(it) },
                                onClose = { showStrokeColorWheel = false }
                            )
                        }
                    }
                    "background" -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        DockPopover(title = "Background", onClose = { panel = null; showBgColorWheel = false }) {
                        Text(stringResource(R.string.bg_board_styles), fontSize = 11.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                CanvasBackground.WHITE to "White",
                                CanvasBackground.DARK to "Dark",
                                CanvasBackground.LINED to "Lined",
                                CanvasBackground.DOTTED to "Dotted",
                                CanvasBackground.GRID to "Grid",
                                CanvasBackground.GRAPH to "Graph",
                                CanvasBackground.FOOTBALL to "Football",
                                CanvasBackground.CUSTOM to "Image"
                            ).forEach { (type, label) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        if (type == CanvasBackground.CUSTOM) {
                                            val hasImage = state.boardImages().isNotEmpty()
                                            if (hasImage) {
                                                viewModel.setSelectedImageAsBackground()
                                            } else {
                                                onPickCustomBackground()
                                            }
                                        } else {
                                            viewModel.setPageBackground(type)
                                        }
                                        panel = null
                                    }
                                ) {
                                    BackgroundSwatch(
                                        type = type,
                                        isSelected = state.canvasBackground == type,
                                        onClick = {
                                            if (type == CanvasBackground.CUSTOM) {
                                                val hasImage = state.boardImages().isNotEmpty()
                                                if (hasImage) {
                                                    viewModel.setSelectedImageAsBackground()
                                                } else {
                                                    onPickCustomBackground()
                                                }
                                            } else {
                                                viewModel.setPageBackground(type)
                                            }
                                            panel = null
                                        }
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        label,
                                        fontSize = 10.sp,
                                        color = if (state.canvasBackground == type) Color(0xFF4F46E5) else Color(0xFF6B7280),
                                        fontWeight = if (state.canvasBackground == type) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E7EB)))
                        Spacer(Modifier.height(8.dp))

                        Text("Library images", fontSize = 11.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        if (catalogLoading && catalogBackgrounds.isEmpty()) {
                            Text("Loading catalog…", fontSize = 11.sp, color = Color(0xFF6B7280))
                        } else if (catalogBackgrounds.isEmpty()) {
                            Text("No Super Admin backgrounds yet", fontSize = 11.sp, color = Color(0xFF6B7280))
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                catalogBackgrounds.forEach { item ->
                                    val unlocked = item.isUnlockedFor(schoolPlanId)
                                    val selected = state.pageCustomBackgroundUris
                                        .getOrNull(state.pageIndex)
                                        ?.contains(item.id) == true
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clickable {
                                                if (!unlocked) {
                                                    TopToast.show(context, "Locked · ${item.lockLabel()}")
                                                } else {
                                                    onPickCatalogBackground(item)
                                                    panel = null
                                                }
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) Color(0xFF4F46E5) else Color(0xFFD1D5DB),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                        ) {
                                            val thumbPath = item.localThumbnailPath ?: item.localImagePath
                                            val bitmap = thumbPath?.let { path ->
                                                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
                                            }
                                            if (bitmap != null) {
                                                Image(
                                                    bitmap = bitmap.asImageBitmap(),
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(
                                                    Modifier.fillMaxSize().background(Color(0xFFE2E8F0)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Image, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            if (!unlocked) {
                                                Box(
                                                    Modifier
                                                        .fillMaxSize()
                                                        .background(Color(0x990F172A)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = Color.White, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            if (applyingCatalogId == item.id) {
                                                Box(
                                                    Modifier.fillMaxSize().background(Color(0x66FFFFFF)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("…", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            item.title,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            color = Color(0xFF334155)
                                        )
                                        Text(
                                            if (item.isFree) "Free" else if (unlocked) item.lockLabel() else "Locked · ${item.lockLabel()}",
                                            fontSize = 9.sp,
                                            color = if (item.isFree) Color(0xFF059669) else if (unlocked) Color(0xFFB45309) else Color(0xFFDC2626),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E7EB)))
                        Spacer(Modifier.height(8.dp))

                        Text("Canvas Background Color", fontSize = 11.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))

                        val bgPresets = listOf(
                            0xFFFFFFFF.toInt() to "White",
                            0xFFFFFBEB.toInt() to "Cream",
                            0xFF1B4332.toInt() to "Green",
                            0xFF1E293B.toInt() to "Navy",
                            0xFF18181B.toInt() to "Black"
                        )
                        val isCustomActive = state.customBackgroundColor != null && state.customBackgroundColor !in bgPresets.map { it.first }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bgPresets.forEach { (color, label) ->
                                val isSelected = if (state.customBackgroundColor != null) {
                                    state.customBackgroundColor == color
                                } else {
                                    (color == 0xFFFFFFFF.toInt() && state.canvasBackground != CanvasBackground.DARK) ||
                                    (color == 0xFF18181B.toInt() && state.canvasBackground == CanvasBackground.DARK)
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        viewModel.setPageBackgroundColor(color)
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(color))
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) BrandOrange else Color(0xFFD1D5DB),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            val isLight = color == 0xFFFFFFFF.toInt() || color == 0xFFFFFBEB.toInt()
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = if (isLight) Color(0xFF1E293B) else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        color = if (isSelected) BrandOrange else Color(0xFF6B7280),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }

                            // Custom Color Picker Button
                            val pickerBrush = if (isCustomActive && state.customBackgroundColor != null) {
                                androidx.compose.ui.graphics.SolidColor(Color(state.customBackgroundColor))
                            } else {
                                Brush.sweepGradient(
                                    listOf(
                                        Color.Red, Color.Yellow, Color.Green, Color.Cyan,
                                        Color.Blue, Color.Magenta, Color.Red
                                    )
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    showBgColorWheel = !showBgColorWheel
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(pickerBrush)
                                        .border(
                                            width = if (isCustomActive) 3.dp else 1.5.dp,
                                            color = if (isCustomActive) BrandOrange else Color(0xFFE2E8F0),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCustomActive) {
                                        val isLight = state.customBackgroundColor?.let { col ->
                                            val r = (col shr 16) and 0xFF
                                            val g = (col shr 8) and 0xFF
                                            val b = col and 0xFF
                                            (0.299 * r + 0.587 * g + 0.114 * b) >= 128
                                        } ?: true
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (isLight) Color(0xFF1E293B) else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = "Custom Color",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isCustomActive && state.customBackgroundColor != null) {
                                        String.format("#%06X", state.customBackgroundColor and 0xFFFFFF)
                                    } else "Picker",
                                    fontSize = 10.sp,
                                    color = if (isCustomActive) BrandOrange else Color(0xFF6B7280),
                                    fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E7EB)))
                        Spacer(Modifier.height(8.dp))

                        Text(stringResource(R.string.bg_selected_image_title), fontSize = 11.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))

                        val boardImages = state.boardImages()
                        val hasSelectedImage = boardImages.any { it.id in state.selectedStrokeIds }
                        val hasAnyImage = boardImages.isNotEmpty()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (hasSelectedImage) Color(0xFFEFF6FF) else Color(0xFFF9FAFB))
                                .clickable {
                                    if (hasSelectedImage || hasAnyImage) {
                                        viewModel.setSelectedImageAsBackground()
                                        panel = null
                                    } else {
                                        onPickCustomBackground()
                                        panel = null
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = "Selected image as background",
                                tint = if (hasSelectedImage) Color(0xFF2563EB) else Color(0xFF4B5563),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.bg_selected_image),
                                    color = if (hasSelectedImage) Color(0xFF1D4ED8) else Color(0xFF1F2937),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (hasSelectedImage) stringResource(R.string.bg_apply_selected_hint)
                                    else if (hasAnyImage) stringResource(R.string.bg_use_board_image_hint)
                                    else stringResource(R.string.bg_select_insert_hint),
                                    color = Color(0xFF6B7280),
                                    fontSize = 10.sp
                                )
                            }
                            if (state.canvasBackground == CanvasBackground.CUSTOM) {
                                Text(stringResource(R.string.bg_active), color = Color(0xFF16A34A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF9FAFB))
                                .clickable {
                                    onPickCustomBackground()
                                    panel = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.FolderOpen,
                                contentDescription = "Choose image file",
                                tint = Color(0xFF4B5563),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.bg_choose_from_device),
                                    color = Color(0xFF1F2937),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.bg_pick_storage_hint),
                                    color = Color(0xFF6B7280),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    if (showBgColorWheel) {
                        ColorWheelPanel(
                            initialColor = state.customBackgroundColor ?: 0xFFFFFFFF.toInt(),
                            isDark = state.isDarkTheme,
                            title = "Background Color",
                            onColorSelected = { color: Int ->
                                viewModel.setPageBackgroundColor(color)
                            },
                            onClose = { showBgColorWheel = false }
                        )
                    }
                }
                }
            }
        }


    }
}
}

data class ToolDisplayInfo(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun getToolDisplayInfo(id: String): ToolDisplayInfo {
    return when (id) {
        "select" -> ToolDisplayInfo(id, stringResource(R.string.tool_select), Icons.Default.NearMe, Color(0xFF0EA5E9))
        "pen" -> ToolDisplayInfo(id, stringResource(R.string.tool_pen), Icons.Default.Edit, Color(0xFF3B82F6))

        "flowchart" -> ToolDisplayInfo(id, stringResource(R.string.tool_flowchart), Icons.Default.Hub, Color(0xFF2563EB))
        "stickers" -> ToolDisplayInfo(id, stringResource(R.string.tool_stickers), Icons.Default.Star, Color(0xFFF59E0B))
        "shapes" -> ToolDisplayInfo(id, stringResource(R.string.tool_shapes), Icons.Default.Category, Color(0xFF8B5CF6))
        "eraser" -> ToolDisplayInfo(id, stringResource(R.string.tool_eraser), Icons.Default.AutoFixNormal, Color(0xFFEC4899))
        "laser" -> ToolDisplayInfo(id, stringResource(R.string.tool_laser), Icons.Default.Highlight, Color(0xFFEAB308))
        "geometry" -> ToolDisplayInfo(id, stringResource(R.string.tool_geometry), Icons.Default.ChangeHistory, Color(0xFF10B981))
        "models" -> ToolDisplayInfo(id, stringResource(R.string.tool_3d_models), Icons.Default.ViewInAr, Color(0xFF6366F1))
        "tools" -> ToolDisplayInfo(id, stringResource(R.string.tool_tools), Icons.Default.Widgets, Color(0xFF8B5CF6))
        "undo" -> ToolDisplayInfo(id, stringResource(R.string.tool_undo), Icons.Default.Undo, Color(0xFFF59E0B))
        "redo" -> ToolDisplayInfo(id, stringResource(R.string.tool_redo), Icons.Default.Redo, Color(0xFFF97316))
        "save" -> ToolDisplayInfo(id, stringResource(R.string.tool_save), Icons.Default.Save, Color(0xFF10B981))
        "live" -> ToolDisplayInfo(id, "Live Class", Icons.Default.Videocam, Color(0xFFEF4444))
        "text" -> ToolDisplayInfo(id, stringResource(R.string.util_text), Icons.Default.TextFields, Color(0xFF2563EB))
        "image" -> ToolDisplayInfo(id, stringResource(R.string.util_image), Icons.Default.Image, Color(0xFF10B981))
        "clear" -> ToolDisplayInfo(id, stringResource(R.string.clear_all), Icons.Default.LayersClear, Color(0xFFEF4444))
        "background" -> ToolDisplayInfo(id, stringResource(R.string.popover_background), Icons.Default.GridOn, Color(0xFF6366F1))
        else -> ToolDisplayInfo(id, id.replaceFirstChar { it.uppercase() }, Icons.Default.Widgets, Color(0xFF64748B))
    }
}

fun getToolName(context: android.content.Context, id: String): String {
    return when (id) {
        "select" -> context.getString(R.string.tool_select)
        "pen" -> context.getString(R.string.tool_pen)

        "flowchart" -> context.getString(R.string.tool_flowchart)
        "stickers" -> context.getString(R.string.tool_stickers)
        "shapes" -> context.getString(R.string.tool_shapes)
        "eraser" -> context.getString(R.string.tool_eraser)
        "laser" -> context.getString(R.string.tool_laser)
        "geometry" -> context.getString(R.string.tool_geometry)
        "models" -> context.getString(R.string.tool_3d_models)
        "tools" -> context.getString(R.string.tool_tools)
        "undo" -> context.getString(R.string.tool_undo)
        "redo" -> context.getString(R.string.tool_redo)
        "save" -> context.getString(R.string.tool_save)
        "live" -> "Live Class"
        "text" -> context.getString(R.string.util_text)
        "image" -> context.getString(R.string.util_image)
        "clear" -> context.getString(R.string.clear_all)
        "background" -> context.getString(R.string.popover_background)
        else -> id.replaceFirstChar { it.uppercase() }
    }
}

@Composable
private fun VerticalDockBar(
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 22.dp,
    isDark: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume toolbar taps so the canvas cannot dismiss the panel */ }
            .figmaDropShadow(
                cornerRadius = cornerRadius,
                offsetY = 8.dp,
                blurRadius = 20.dp,
                shadowColor = if (isDark) Color(0x40000000) else Color(0x30F26A1B)
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = if (isDark) Color(0xFF1E293B) else DockBackgroundColor,
        border = if (isDark) BorderStroke(1.dp, Color(0xFF334155)) else DockBorder,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
private fun DockBar(
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 22.dp,
    isDark: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume toolbar taps so the canvas cannot dismiss the panel */ }
            .figmaDropShadow(
            cornerRadius = cornerRadius,
            offsetY = 8.dp,
            blurRadius = 20.dp,
            shadowColor = if (isDark) Color(0x40000000) else Color(0x30F26A1B)
        ),
        shape = RoundedCornerShape(cornerRadius),
        color = if (isDark) Color(0xFF1E293B) else DockBackgroundColor,
        border = if (isDark) BorderStroke(1.dp, Color(0xFF334155)) else DockBorder,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun DockItem(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    tint: Color = Color(0xFF2563EB),
    swatch: Int? = null,
    fillWidth: Boolean = false,
    modifier: Modifier = Modifier,
    isDark: Boolean = LocalDarkTheme.current,
    onClick: () -> Unit
) {
    val activeBg = Color(0xFFF26A1B)
    val activeShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .padding(horizontal = 2.dp)
            .heightIn(min = 44.dp)
            .then(
                if (active) {
                    Modifier
                        .shadow(
                            elevation = 8.dp,
                            shape = activeShape,
                            ambientColor = activeBg,
                            spotColor = activeBg
                        )
                        .clip(activeShape)
                        .background(activeBg)
                } else {
                    Modifier.clip(RoundedCornerShape(12.dp))
                }
            )
            .clickable(
                enabled = enabled,
                onClick = onClick
            )
            .padding(
                horizontal = if (fillWidth) 4.dp else if (active) 12.dp else 6.dp,
                vertical = if (active) 5.dp else 4.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (active) Color.White else if (enabled) tint else (if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8)),
                    modifier = Modifier.size(18.dp)
                )
                if (swatch != null && !active) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(1.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(swatch))
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = if (!enabled) (if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8))
                        else if (active) Color.White
                        else (if (isDark) Color(0xFFCBD5E1) else DockLabel),
                fontSize = 9.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PenSplitDockItem(
    icon: ImageVector = Icons.Default.Draw,
    label: String,
    active: Boolean,
    fillWidth: Boolean = false,
    modifier: Modifier = Modifier,
    isDark: Boolean = LocalDarkTheme.current,
    onPenClick: () -> Unit,
    onPenDoubleClick: () -> Unit = {},
    onDropdownClick: () -> Unit
) {
    val activeBg = Color(0xFFF26A1B)
    val activeContentColor = Color.White
    val inactiveIconColor = Color(0xFF2563EB)
    val inactiveTextColor = if (isDark) Color(0xFFCBD5E1) else DockLabel
    val activeShape = RoundedCornerShape(14.dp)
    val currentOnPenClick by rememberUpdatedState(onPenClick)
    val currentOnPenDoubleClick by rememberUpdatedState(onPenDoubleClick)

    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .height(46.dp)
            .padding(horizontal = 2.dp)
            .then(
                if (active) {
                    Modifier
                        .shadow(
                            elevation = 8.dp,
                            shape = activeShape,
                            ambientColor = activeBg,
                            spotColor = activeBg
                        )
                        .clip(activeShape)
                        .background(activeBg)
                } else {
                    Modifier.clip(RoundedCornerShape(12.dp))
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (fillWidth) Arrangement.Center else Arrangement.Start
    ) {
        // Left: Pen Tool Button (Activates Pen when tapped)
        Box(
            modifier = Modifier
                .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { currentOnPenClick() },
                        onDoubleTap = { currentOnPenDoubleClick() }
                    )
                }
                .padding(
                    start = if (fillWidth) 3.dp else if (active) 10.dp else 6.dp,
                    end = if (fillWidth) 2.dp else 4.dp,
                    top = 2.dp,
                    bottom = 2.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) activeContentColor else inactiveIconColor,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    color = if (active) activeContentColor else inactiveTextColor,
                    fontSize = 9.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Middle: Vertical Divider Line
        Box(
            modifier = Modifier
                .height(18.dp)
                .width(1.dp)
                .background(
                    if (active) Color.White.copy(alpha = 0.45f)
                    else (if (isDark) Color(0x33CBD5E1) else Color(0x3394A3B8))
                )
        )

        // Right: Dropdown Arrow (Opens/toggles the Settings panel when tapped)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .clickable(onClick = onDropdownClick)
                .padding(
                    start = 2.dp,
                    end = if (fillWidth) 3.dp else if (active) 8.dp else 4.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (active) activeContentColor else (if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B)),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun ToolbarToolItemButton(
    toolId: String,
    state: CanvasState,
    viewModel: CanvasViewModel,
    activeDockTool: ActiveDockTool,
    panel: String?,
    isCurtainVisible: Boolean,
    fillWidth: Boolean,
    onSetPanel: (String?) -> Unit,
    onTogglePanel: (String) -> Unit,
    onToolIconBounds: (String, Rect) -> Unit,
    onOpenMindmapTemplates: () -> Unit,
    onInsertImage: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    onToggleCurtain: () -> Unit,
    onOpen3DLibrary: () -> Unit,
    context: android.content.Context
) {
    when (toolId) {
        "select" -> {
            DockItem(
                icon = Icons.Default.NearMe,
                label = stringResource(R.string.tool_select),
                active = activeDockTool == ActiveDockTool.SELECT,
                tint = BrandOrange,
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("select", it.boundsInRoot()) }
            ) {
                onSetPanel(null)
                viewModel.setTool(WhiteboardTool.SELECT)
            }
        }
        "pen" -> {
            val activePenTool = if (state.useSecondaryPenColor) state.secondaryInkTool else state.inkTool
            PenSplitDockItem(
                icon = writingToolIcon(activePenTool),
                label = localizedToolLabel(activePenTool),
                active = activeDockTool == ActiveDockTool.PEN,
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("ink", it.boundsInRoot()) },
                onPenClick = {
                    val current = viewModel.state.value
                    if (current.useSecondaryPenColor) {
                        viewModel.setSecondaryInkTool(current.secondaryInkTool)
                    } else {
                        viewModel.setTool(current.inkTool)
                    }
                    onTogglePanel("ink")
                },
                onPenDoubleClick = {
                    viewModel.toggleActivePenTip()
                    val next = viewModel.state.value.useSecondaryPenColor
                    Toast.makeText(
                        context,
                        if (next) "Tip 2 active" else "Tip 1 active",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onDropdownClick = {
                    onTogglePanel("ink")
                }
            )
        }
        "smart_write" -> {
            DockItem(
                icon = Icons.Default.Draw,
                label = stringResource(R.string.tool_smart_write),
                active = state.smartWriteEnabled,
                tint = BrandOrange,
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("smart_write", it.boundsInRoot()) }
            ) {
                viewModel.setSmartWriteEnabled(!state.smartWriteEnabled)
                val msg = if (!state.smartWriteEnabled) "Smart Write enabled" else "Smart Write disabled"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
        "shape_rec" -> {
            DockItem(
                icon = Icons.Default.AutoFixHigh,
                label = stringResource(R.string.tool_shape_rec),
                active = state.isDrawToShapeEnabled,
                tint = BrandOrange,
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("shape_rec", it.boundsInRoot()) }
            ) {
                viewModel.toggleDrawToShape()
                val msg = if (!state.isDrawToShapeEnabled) "Shape Recognition enabled" else "Shape Recognition disabled"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
        "flowchart" -> {
            DockItem(
                icon = Icons.Default.Hub,
                label = stringResource(R.string.tool_mind_map),
                active = false,
                tint = BrandOrange,
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("flowchart", it.boundsInRoot()) }
            ) {
                onSetPanel(null)
                onOpenMindmapTemplates()
            }
        }
        "stickers" -> {
            DockItem(
                icon = Icons.Default.Star,
                label = stringResource(R.string.tool_stickers),
                active = activeDockTool == ActiveDockTool.STICKERS,
                tint = Color(0xFFF59E0B),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("stickers", it.boundsInRoot()) }
            ) {
                viewModel.clearSelection()
                onTogglePanel("stickers")
            }
        }
        "shapes" -> {
            DockItem(
                icon = Icons.Default.Category,
                label = stringResource(R.string.tool_shapes),
                active = activeDockTool == ActiveDockTool.SHAPES,
                tint = Color(0xFF8B5CF6),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("shapes", it.boundsInRoot()) }
            ) {
                if (panel == "shapes") {
                    onSetPanel(null)
                } else {
                    onSetPanel("shapes")
                    viewModel.setTool(WhiteboardTool.SHAPE)
                }
            }
        }
        "eraser" -> {
            DockItem(
                icon = Icons.Default.AutoFixNormal,
                label = stringResource(R.string.tool_eraser),
                active = activeDockTool == ActiveDockTool.ERASER,
                tint = Color(0xFFEC4899),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("eraser", it.boundsInRoot()) }
            ) {
                viewModel.setTool(WhiteboardTool.ERASER)
                onTogglePanel("eraser")
            }
        }
        "laser" -> {
            DockItem(
                icon = Icons.Default.Highlight,
                label = stringResource(R.string.tool_laser),
                active = activeDockTool == ActiveDockTool.LASER,
                tint = Color(0xFFEAB308),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("laser", it.boundsInRoot()) }
            ) {
                onSetPanel(null)
                viewModel.setTool(WhiteboardTool.LASER)
            }
        }
        "geometry" -> {
            DockItem(
                icon = Icons.Default.ChangeHistory,
                label = stringResource(R.string.tool_geometry),
                active = activeDockTool == ActiveDockTool.GEOMETRY,
                tint = Color(0xFF10B981),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("geometry", it.boundsInRoot()) }
            ) { onTogglePanel("geometry") }
        }
        "models" -> {
            DockItem(
                icon = Icons.Default.ViewInAr,
                label = stringResource(R.string.tool_3d_models),
                tint = Color(0xFF6366F1),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("models", it.boundsInRoot()) }
            ) {
                onSetPanel(null)
                onOpen3DLibrary()
            }
        }
        "tools" -> {
            DockItem(
                icon = Icons.Default.Widgets,
                label = stringResource(R.string.tool_tools),
                active = activeDockTool == ActiveDockTool.TOOLS,
                tint = Color(0xFF8B5CF6),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("utilities", it.boundsInRoot()) }
            ) { onTogglePanel("utilities") }
        }
        "text" -> {
            DockItem(
                icon = Icons.Default.TextFields,
                label = stringResource(R.string.util_text),
                active = state.currentTool == WhiteboardTool.TEXT,
                tint = BrandOrange,
                fillWidth = fillWidth
            ) {
                onSetPanel(null)
                viewModel.setTool(WhiteboardTool.TEXT)
            }
        }
        "image" -> {
            DockItem(
                icon = Icons.Default.Image,
                label = stringResource(R.string.util_image),
                active = false,
                tint = Color(0xFF0EA5E9),
                fillWidth = fillWidth
            ) {
                onSetPanel(null)
                onInsertImage()
            }
        }
        "clear" -> {
            DockItem(
                icon = Icons.Default.LayersClear,
                label = stringResource(R.string.clear_all),
                active = false,
                tint = Color(0xFFEF4444),
                fillWidth = fillWidth
            ) {
                onSetPanel(null)
                onClear()
            }
        }
        "background" -> {
            DockItem(
                icon = Icons.Default.GridOn,
                label = stringResource(R.string.popover_background),
                active = panel == "background",
                tint = Color(0xFF10B981),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("background", it.boundsInRoot()) }
            ) {
                onTogglePanel("background")
            }
        }
        "undo" -> {
            DockItem(
                icon = Icons.Default.Undo,
                label = stringResource(R.string.tool_undo),
                enabled = state.canUndo,
                tint = Color(0xFFF59E0B),
                fillWidth = fillWidth
            ) {
                onSetPanel(null)
                viewModel.undo()
            }
        }
        "redo" -> {
            DockItem(
                icon = Icons.Default.Redo,
                label = stringResource(R.string.tool_redo),
                enabled = state.canRedo,
                tint = Color(0xFFF97316),
                fillWidth = fillWidth
            ) {
                onSetPanel(null)
                viewModel.redo()
            }
        }
        "save" -> {
            DockItem(
                icon = Icons.Default.Save,
                label = stringResource(R.string.tool_save),
                tint = Color(0xFF10B981),
                fillWidth = fillWidth
            ) {
                onSetPanel(null)
                onSave()
                Toast.makeText(context, context.getString(R.string.toast_saved), Toast.LENGTH_SHORT).show()
            }
        }
        "curtain" -> {
            DockItem(
                icon = Icons.Default.Curtains,
                label = stringResource(R.string.curtain_title),
                active = isCurtainVisible,
                tint = Color(0xFF8B5CF6),
                fillWidth = fillWidth,
                modifier = Modifier.onGloballyPositioned { onToolIconBounds("curtain", it.boundsInRoot()) }
            ) {
                onSetPanel(null)
                onToggleCurtain()
            }
        }
    }
}

/**
 * Primary-colored arrow icon control shared by navbar collapse and restore triggers.
 */
@Composable
private fun NavbarGradientArrowButton(
    icon: ImageVector,
    contentDescription: String,
    compactVertical: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 28.dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(if (compactVertical) 34.dp else 42.dp)
            .width(if (compactVertical) 48.dp else 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = BrandOrange,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Arrow control to collapse/hide the navigation bar, pointing toward the dock.
 */
@Composable
private fun HideNavbarButton(
    compactVertical: Boolean = false,
    onBoundsChanged: (Rect) -> Unit,
    onClick: () -> Unit
) {
    NavbarGradientArrowButton(
        icon = if (compactVertical) Icons.Default.KeyboardArrowUp else Icons.Default.ChevronLeft,
        contentDescription = "Hide navigation bar",
        compactVertical = compactVertical,
        modifier = Modifier.onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) },
        onClick = onClick
    )
}

/**
 * Primary-colored arrow shown when the page thumbnail strip is collapsed to restore it.
 */
@Composable
private fun PagesRestoreButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .width(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = "Show pages list",
            tint = BrandOrange,
            modifier = Modifier.size(28.dp)
        )
    }
}

/**
 * Horizontal strip of page preview thumbnails plus add-page and collapse controls.
 */
@Composable
private fun PagesThumbnailStrip(
    state: CanvasState,
    viewModel: CanvasViewModel,
    onPageMenuIndex: (Int) -> Unit,
    onHidePagesList: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val count = state.pageCount.coerceAtLeast(1)
        val documentOpen = state.document != null
        val firstThumb = if (documentOpen) (state.pageIndex - 2).coerceAtLeast(0) else 0
        val lastThumb = if (documentOpen) (state.pageIndex + 3).coerceAtMost(count - 1) else count - 1
        val totalThumbnails = (lastThumb - firstThumb + 1).coerceAtLeast(0)

        val actionButtons: @Composable () -> Unit = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (state.document == null && state.pageCount < 50) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { viewModel.addPage() }
                    ) {
                        Surface(
                            modifier = Modifier.size(width = 76.dp, height = 48.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (state.isDarkTheme) Color(0xFF262626) else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (state.isDarkTheme) Color(0xFF404040) else Color(0xFFCBD5E1)),
                            shadowElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Add page",
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = "",
                            fontSize = 10.sp
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onHidePagesList),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Hide pages list",
                            tint = BrandOrange,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = "",
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Total width required: each thumbnail is 84.dp, action buttons are ~136.dp
        val requiredWidth = (totalThumbnails * 84).dp + 136.dp
        val isOverflowing = requiredWidth > maxWidth

        if (isOverflowing) {
            val pagesLazyListState = rememberLazyListState()

            LaunchedEffect(state.pageIndex) {
                val targetItem = (state.pageIndex - firstThumb).coerceAtLeast(0)
                pagesLazyListState.animateScrollToItem(targetItem)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                LazyRow(
                    state = pagesLazyListState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    items(totalThumbnails) { offset ->
                        val index = firstThumb + offset
                        val strokes = if (index == state.pageIndex) {
                            state.strokes
                        } else {
                            state.pagePreviews.getOrElse(index) { emptyList() }
                        }
                        val pageBgKey = state.pageBackgroundKeys.getOrElse(index) {
                            if (state.isDarkCanvas) CanvasBackground.DARK.key else CanvasBackground.DOTTED.key
                        }
                        val isPageDark = CanvasBackground.fromKey(pageBgKey) == CanvasBackground.DARK
                        PageThumbnail(
                            index = index,
                            title = state.pageTitles.getOrElse(index) { stringResource(R.string.hw_page_fmt, index + 1) },
                            strokes = strokes,
                            selected = index == state.pageIndex,
                            dark = isPageDark,
                            onClick = { viewModel.selectPage(index) },
                            onOptionsClick = { onPageMenuIndex(index) },
                            onLongClick = { onPageMenuIndex(index) }
                        )
                    }
                }

                actionButtons()
            }
        } else {
            Row(
                modifier = Modifier.wrapContentWidth(Alignment.Start),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                for (index in firstThumb..lastThumb) {
                    val strokes = if (index == state.pageIndex) {
                        state.strokes
                    } else {
                        state.pagePreviews.getOrElse(index) { emptyList() }
                    }
                    val pageBgKey = state.pageBackgroundKeys.getOrElse(index) {
                        if (state.isDarkCanvas) CanvasBackground.DARK.key else CanvasBackground.DOTTED.key
                    }
                    val isPageDark = CanvasBackground.fromKey(pageBgKey) == CanvasBackground.DARK
                    PageThumbnail(
                        index = index,
                        title = state.pageTitles.getOrElse(index) { "Page ${index + 1}" },
                        strokes = strokes,
                        selected = index == state.pageIndex,
                        dark = isPageDark,
                        onClick = { viewModel.selectPage(index) },
                        onOptionsClick = { onPageMenuIndex(index) },
                        onLongClick = { onPageMenuIndex(index) }
                    )
                }

                actionButtons()
            }
        }
    }
}



@Composable
private fun DockPopover(
    title: String? = null,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    maxWidth: androidx.compose.ui.unit.Dp = 340.dp,
    maxHeight: androidx.compose.ui.unit.Dp = 480.dp,
    scrollable: Boolean = true,
    isDark: Boolean = LocalDarkTheme.current,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) Color(0xFF1E293B) else Color.White,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
        modifier = modifier
            .widthIn(min = 200.dp, max = maxWidth)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .heightIn(max = maxHeight)
        ) {
            if (title != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                    )
                    if (onClose != null) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close window",
                                tint = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
                )
                Spacer(Modifier.height(8.dp))
            }
            if (scrollable) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    content()
                }
            } else {
                content()
            }
        }
    }
}

private data class ToolTile(
    val icon: ImageVector,
    val label: String,
    val tint: Color,
    val selected: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun ToolCategoryTabs(
    labels: List<String>,
    selected: Int,
    isDark: Boolean = LocalDarkTheme.current,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF3F4F6))
            .padding(4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) (if (isDark) Color(0xFF334155) else Color.White) else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) (if (isDark) Color.White else Color(0xFF111827)) else (if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ToolIconGrid(tiles: List<ToolTile>) {
    val columns = 6
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tiles.chunked(columns).forEach { row ->
            Row {
                row.forEach { tile ->
                    ToolIconTile(tile, Modifier.weight(1f))
                }
                repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToolIconTile(tile: ToolTile, modifier: Modifier = Modifier, isDark: Boolean = LocalDarkTheme.current) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (tile.selected) (if (isDark) Color(0xFF334155) else Color(0xFFEEF2FF)) else Color.Transparent)
            .clickable(onClick = tile.onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tile.tint.copy(alpha = if (isDark) 0.22f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                tile.icon,
                contentDescription = tile.label,
                tint = tile.tint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            tile.label,
            color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1F2937),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 13.sp
        )
    }
}

@Composable
private fun PopoverRow(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    isDark: Boolean = LocalDarkTheme.current,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) (if (isDark) Color(0xFF334155) else Color(0xFFEEF2FF)) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1F2937), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1F2937), fontSize = 13.sp)
    }
}



@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PageThumbnail(
    index: Int,
    title: String,
    strokes: List<Stroke>,
    backgroundKey: String = CanvasBackground.DOTTED.key,
    selected: Boolean,
    dark: Boolean,
    onClick: () -> Unit,
    onOptionsClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    val isAppDark = LocalDarkTheme.current
    val unselectedBorder = if (isAppDark) Color(0xFF475569) else Color(0xFFD1D5DB)
    val unselectedLabel = if (isAppDark) Color(0xFF94A3B8) else Color(0xFF6B7280)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .size(width = 76.dp, height = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) BrandOrange else unselectedBorder)
                .padding(2.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
            ) {
                when (backgroundKey) {
                    CanvasBackground.DARK.key -> {
                        drawRect(Color(0xFF171717))
                    }
                    CanvasBackground.FOOTBALL.key -> {
                        drawRect(Color(0xFF2E7D32))
                        val linePaint = Color.White.copy(alpha = 0.5f)
                        val pad = 4f
                        val pitchW = size.width - pad * 2
                        val pitchH = size.height - pad * 2
                        drawRect(linePaint, topLeft = Offset(pad, pad), size = Size(pitchW, pitchH), style = ThumbStroke(1f))
                        drawLine(linePaint, Offset(size.width / 2f, pad), Offset(size.width / 2f, size.height - pad), strokeWidth = 1f)
                        drawCircle(linePaint, radius = 5f, center = Offset(size.width / 2f, size.height / 2f), style = ThumbStroke(1f))
                        val boxW = pitchW * 0.18f
                        val boxH = pitchH * 0.5f
                        val boxY = (size.height - boxH) / 2f
                        drawRect(linePaint, topLeft = Offset(pad, boxY), size = Size(boxW, boxH), style = ThumbStroke(1f))
                        drawRect(linePaint, topLeft = Offset(size.width - pad - boxW, boxY), size = Size(boxW, boxH), style = ThumbStroke(1f))
                    }
                    CanvasBackground.GRAPH.key -> {
                        drawRect(Color(0xFFF7FBFF))
                        val gridColor = Color(0xFFD3E3F4).copy(alpha = 0.7f)
                        val step = 6f
                        var x = step
                        while (x < size.width) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.5f)
                            x += step
                        }
                        var y = step
                        while (y < size.height) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.5f)
                            y += step
                        }
                    }
                    CanvasBackground.GRID.key -> {
                        drawRect(Color.White)
                        val gridColor = Color(0xFFCBD5E1).copy(alpha = 0.6f)
                        val step = 8f
                        var x = step
                        while (x < size.width) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.5f)
                            x += step
                        }
                        var y = step
                        while (y < size.height) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.5f)
                            y += step
                        }
                    }
                    CanvasBackground.LINED.key -> {
                        drawRect(Color.White)
                        val lineColor = Color(0xFFCBD5E1)
                        val step = 8f
                        var y = step
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.5f)
                            y += step
                        }
                    }
                    CanvasBackground.DOTTED.key -> {
                        drawRect(Color.White)
                        val dotColor = Color(0xFF94A3B8)
                        val step = 10f
                        var x = step / 2f
                        while (x < size.width) {
                            var y = step / 2f
                            while (y < size.height) {
                                drawCircle(dotColor, radius = 0.75f, center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    }
                    CanvasBackground.CUSTOM.key -> {
                        drawRect(Color(0xFFE2E8F0))
                    }
                    else -> {
                        drawRect(if (dark) Color(0xFF171717) else Color.White)
                    }
                }
                if (strokes.isEmpty()) return@Canvas
                var minX = Float.POSITIVE_INFINITY
                var minY = Float.POSITIVE_INFINITY
                var maxX = Float.NEGATIVE_INFINITY
                var maxY = Float.NEGATIVE_INFINITY
                strokes.forEach { stroke ->
                    stroke.points.forEach { point ->
                        if (point.x < minX) minX = point.x
                        if (point.y < minY) minY = point.y
                        if (point.x > maxX) maxX = point.x
                        if (point.y > maxY) maxY = point.y
                    }
                }
                if (minX == Float.POSITIVE_INFINITY) return@Canvas
                val spanX = (maxX - minX).coerceAtLeast(1f)
                val spanY = (maxY - minY).coerceAtLeast(1f)
                val scale = minOf(size.width / spanX, size.height / spanY) * 0.8f
                val ox = (size.width - spanX * scale) / 2f - minX * scale
                val oy = (size.height - spanY * scale) / 2f - minY * scale
                strokes.forEach { stroke ->
                    if (stroke.points.size < 2) return@forEach
                    val path = Path()
                    val first = stroke.points.first()
                    path.moveTo(first.x * scale + ox, first.y * scale + oy)
                    for (i in 1 until stroke.points.size) {
                        val point = stroke.points[i]
                        path.lineTo(point.x * scale + ox, point.y * scale + oy)
                    }
                    val strokeColor = if (!dark && CanvasInkTheme.isLightInk(stroke.colorValue)) {
                        Color(CanvasInkTheme.lightSurfaceInkArgb)
                    } else if (dark && CanvasInkTheme.isDarkInk(stroke.colorValue)) {
                        Color(CanvasInkTheme.darkSurfaceInkArgb)
                    } else {
                        Color(stroke.colorValue)
                    }
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = ThumbStroke(width = 1.5f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { onOptionsClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Page options",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Text(
            text = title.take(12),
            color = if (selected) BrandOrange else unselectedLabel,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun PageActionsDialog(
    pageIndex: Int,
    title: String,
    documentOpen: Boolean,
    pageCount: Int,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    isDark: Boolean = false
) {
    var draft by remember(title) { mutableStateOf(title) }
    val canDelete = !documentOpen && pageCount > 1
    val canDuplicate = !documentOpen && pageCount < 50

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .widthIn(min = 340.dp, max = 500.dp)
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) Color(0xFF1E293B) else Color.White,
                shadowElevation = 16.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp)
                ) {
                    // Header Row: Icon + Title + Close Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Page ${pageIndex + 1} Actions",
                                color = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close dialog",
                                tint = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (documentOpen) {
                        Surface(
                            color = if (isDark) Color(0xFF332A15) else Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF78350F) else Color(0xFFFDE68A)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        ) {
                            Text(
                                text = "This board is tied to an imported PDF document. Pages cannot be added, duplicated, or deleted.",
                                color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else if (pageCount <= 1) {
                        Surface(
                            color = if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        ) {
                            Text(
                                text = "The last remaining page cannot be deleted.",
                                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = {
                            Text(
                                text = "Page Title",
                                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                fontSize = 12.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = if (isDark) Color.White else Color(0xFF0F172A),
                            unfocusedTextColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
                            focusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                            unfocusedContainerColor = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1),
                            focusedLabelColor = Color(0xFF2563EB),
                            unfocusedLabelColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            cursorColor = Color(0xFF2563EB)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            onRename(draft)
                            onDismiss()
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (canDelete) {
                                        onDelete()
                                        onDismiss()
                                    }
                                },
                                enabled = canDelete,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF451A1A) else Color(0xFFFEE2E2),
                                    contentColor = Color(0xFFDC2626),
                                    disabledContainerColor = if (isDark) Color(0xFF1E1717) else Color(0xFFFEE2E2).copy(alpha = 0.4f),
                                    disabledContentColor = Color(0xFFDC2626).copy(alpha = 0.35f)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete),
                                    modifier = Modifier.size(16.dp),
                                    tint = if (canDelete) Color(0xFFDC2626) else Color(0xFFDC2626).copy(alpha = 0.35f)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.delete),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = {
                                    if (canDuplicate) {
                                        onDuplicate()
                                        onDismiss()
                                    }
                                },
                                enabled = canDuplicate,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9),
                                    contentColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF334155),
                                    disabledContainerColor = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9).copy(alpha = 0.4f),
                                    disabledContentColor = (if (isDark) Color(0xFFF1F5F9) else Color(0xFF334155)).copy(alpha = 0.35f)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.duplicate),
                                    modifier = Modifier.size(15.dp),
                                    tint = if (canDuplicate) (if (isDark) Color(0xFFF1F5F9) else Color(0xFF334155)) else (if (isDark) Color(0xFFF1F5F9) else Color(0xFF334155)).copy(alpha = 0.35f)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.duplicate),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cancel),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Button(
                                onClick = {
                                    onRename(draft)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2563EB),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.save),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
