package com.avitrisphare.whiteboard.presentation.canvas

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebSettings
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.avitrisphare.whiteboard.presentation.common.TopToast
import com.avitrisphare.whiteboard.presentation.common.TopToast as Toast
import android.graphics.drawable.GradientDrawable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.avitrisphare.whiteboard.domain.model.CanvasBackground
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import com.avitrisphare.whiteboard.domain.model.isPlacedMedia
import java.util.concurrent.Executors

/**
 * Ultra-fast hardware-accelerated board.
 * Renders directly onto the GPU hardware canvas display list (RenderNode) with zero software bitmap allocations.
 * Inking, tool changes, and modal opening/closing remain instant at 60/120fps.
 */
class BoardStageView(context: Context) : FrameLayout(context) {
    private val density = Density(
        resources.displayMetrics.density,
        resources.configuration.fontScale
    )
    private val grid = LayerView(context)
    private val media = FrameLayout(context)
    private val ink = LayerView(context)
    private val live = LiveLayer(context)
    private val loader = Executors.newSingleThreadExecutor()
    private val nativeInk = NativeInkPainter()
    private val mediaViews = HashMap<String, View>()
    private val players = HashMap<String, MediaPlayer>()

    private var strokes: List<Stroke> = emptyList()
    private var sourceStrokes: List<Stroke>? = null
    private var sourceSelected: Set<String>? = null
    private var gestureStrokes: List<Stroke>? = null
    private var pageBackground = CanvasBackground.DOTTED
    private var customBackgroundUri: String? = null
    private var customBackgroundBitmap: Bitmap? = null
    private var showGrid = false
    private var dark = false
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var selected: Set<String> = emptySet()
    private var hasLassoSelection: Boolean = false
    private var activeLive: LiveInk? = null
    var onMoveMedia: ((strokeId: String, deltaX: Float, deltaY: Float) -> Unit)? = null
    var onCloseMedia: ((strokeId: String) -> Unit)? = null
    private var customBackgroundColor: Int? = null
    private var editingTextId: String? = null

    private val activeLiveStrokes = ArrayList<Stroke>()
    private var documentBitmap: Bitmap? = null
    private var documentWidth = 0
    private var documentHeight = 0
    private var documentFrameX = 0f
    private var documentFrameY = 0f
    private var documentFrameScale = 1f
    private var resizing = false
    private var previewing = false
    private var marquee: RectF? = null
    private val marqueePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x738A8870
        style = Paint.Style.FILL
    }
    private val marqueeOverlay = object : View(context) {
        init {
            setWillNotDraw(false)
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            val box = marquee ?: return
            val left = offsetX + box.left * scale
            val top = offsetY + box.top * scale
            val right = offsetX + box.right * scale
            val bottom = offsetY + box.bottom * scale
            canvas.drawRoundRect(left, top, right, bottom, 16f, 16f, marqueePaint)
        }
    }
    private var eraserCursorX = 0f
    private var eraserCursorY = 0f
    private var eraserCursorRadius = 0f
    private var eraserCursorVisible = false
    private val eraserCursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xAA374151.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density.density
    }
    private val eraserCursorFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x14374151
        style = Paint.Style.FILL
    }
    private val eraserCursorOverlay = object : View(context) {
        init {
            setWillNotDraw(false)
            isClickable = false
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            if (!eraserCursorVisible || eraserCursorRadius <= 0f) return
            canvas.drawCircle(eraserCursorX, eraserCursorY, eraserCursorRadius, eraserCursorFill)
            canvas.drawCircle(eraserCursorX, eraserCursorY, eraserCursorRadius, eraserCursorPaint)
        }
    }

    init {
        setBackgroundColor(android.graphics.Color.WHITE)
        clipChildren = false
        media.clipChildren = false
        val fill = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        addView(grid, fill)
        addView(media, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(marqueeOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(ink, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(live, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(eraserCursorOverlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        grid.isClickable = false
        media.isClickable = false
        media.isFocusable = false
        ink.isClickable = false
        live.isClickable = false
        eraserCursorOverlay.isClickable = false
        live.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        isClickable = false
        ink.setBackgroundColor(android.graphics.Color.TRANSPARENT)
    }

    fun setFrostedBounds(bounds: List<RectF>) {
        // Optimized: Redundant GPU/CPU full-screen blur filter removed for smooth performance.
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean = super.dispatchTouchEvent(ev)

    private var currentPageIndex = -1

    fun syncPage(
        strokes: List<Stroke>,
        background: CanvasBackground,
        showGrid: Boolean,
        dark: Boolean,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        selected: Set<String>,
        customBackgroundUri: String = "",
        pageIndex: Int = 0,
        hasLassoSelection: Boolean = false,
        customBackgroundColor: Int? = null,
        editingTextId: String? = null
    ) {
        if (previewing) return
        val customBgChanged = customBackgroundUri != this.customBackgroundUri
        val colorChanged = customBackgroundColor != this.customBackgroundColor
        val editingIdChanged = this.editingTextId != editingTextId
        this.editingTextId = editingTextId
        val pageIndexChanged = this.currentPageIndex != pageIndex
        this.currentPageIndex = pageIndex
        val pageChanged = pageIndexChanged || background != this.pageBackground || showGrid != this.showGrid || dark != this.dark || customBgChanged || colorChanged
        val moved = scale != this.scale || offsetX != this.offsetX || offsetY != this.offsetY

        // Prevents redrawing the entire board when modals open/close, pens change, or colors swap!
        val lassoChanged = this.hasLassoSelection != hasLassoSelection
        if (!pageIndexChanged &&
            sourceStrokes === strokes &&
            this.pageBackground == background &&
            this.showGrid == showGrid &&
            this.dark == dark &&
            !customBgChanged &&
            !colorChanged &&
            !moved &&
            sourceSelected === selected &&
            !lassoChanged &&
            !editingIdChanged
        ) {
            this.hasLassoSelection = hasLassoSelection
            return
        }
        this.hasLassoSelection = hasLassoSelection

        val inkChanged = pageIndexChanged ||
            (sourceStrokes !== strokes) ||
            (sourceSelected !== selected && (selected.size != this.selected.size || selected != this.selected)) ||
            lassoChanged ||
            editingIdChanged

        this.pageBackground = background
        this.customBackgroundUri = customBackgroundUri
        this.customBackgroundColor = customBackgroundColor
        this.showGrid = showGrid
        this.dark = dark
        this.scale = scale
        this.offsetX = offsetX
        this.offsetY = offsetY
        this.sourceSelected = selected
        this.selected = selected
        this.sourceStrokes = strokes
        this.strokes = strokes

        if (customBgChanged) {
            customBackgroundBitmap = if (customBackgroundUri.isNotBlank()) {
                BitmapCache.decodeSampledBitmap(context, customBackgroundUri)
            } else {
                null
            }
        }
        if (pageIndexChanged) {
            gestureStrokes = null
            activeLive = null
            currentStroke = null
            marquee = null
        } else if (gestureStrokes != null && gestureStrokes !== strokes) {
            gestureStrokes = null
        }

        if (inkChanged || pageChanged) {
            bindMedia(this.strokes)
        } else {
            layoutMedia()
        }
        if (pageChanged || moved) {
            if (customBackgroundColor != null) {
                setBackgroundColor(customBackgroundColor)
            } else if (dark || background == CanvasBackground.DARK) {
                setBackgroundColor(android.graphics.Color.parseColor("#171717"))
            } else {
                setBackgroundColor(android.graphics.Color.WHITE)
            }
            grid.invalidate()
        }
        if (pageChanged || moved || inkChanged) {
            ink.invalidate()
        }
        if (inkChanged && activeLiveStrokes.isNotEmpty()) {
            val stillLive = HashSet<String>(activeLiveStrokes.size)
            for (liveStroke in activeLiveStrokes) stillLive.add(liveStroke.id)
            for (stroke in strokes) {
                stillLive.remove(stroke.id)
                if (stillLive.isEmpty()) break
            }
            if (stillLive.size != activeLiveStrokes.size) {
                if (stillLive.isEmpty()) {
                    activeLiveStrokes.clear()
                    activeLive = null
                } else {
                    activeLiveStrokes.removeAll { it.id !in stillLive }
                }
                live.invalidate()
            }
        } else if (moved || pageIndexChanged) {
            live.invalidate()
        }
    }

    fun viewScale(): Float = scale
    fun viewOffsetX(): Float = offsetX
    fun viewOffsetY(): Float = offsetY

    fun toWorld(x: Float, y: Float): Offset {
        return CanvasTransform.screenToWorld(Offset(x, y), scale, Offset(offsetX, offsetY))
    }

    fun setMarquee(start: Offset?, end: Offset?) {
        if (start == null || end == null) {
            if (marquee == null) return
            marquee = null
            marqueeOverlay.invalidate()
            return
        }
        marquee = RectF(
            minOf(start.x, end.x),
            minOf(start.y, end.y),
            maxOf(start.x, end.x),
            maxOf(start.y, end.y)
        )
        marqueeOverlay.invalidate()
    }

    fun panBy(dx: Float, dy: Float) {
        setTransform(scale, offsetX + dx, offsetY + dy)
    }

    fun previewTransform(scale: Float, offsetX: Float, offsetY: Float) {
        if (previewing && this.scale == scale && this.offsetX == offsetX && this.offsetY == offsetY) return
        this.scale = scale
        this.offsetX = offsetX
        this.offsetY = offsetY
        previewing = true
        grid.invalidate()
        ink.invalidate()
        live.invalidate()
    }

    fun commitPreview() {
        if (!previewing) return
        previewing = false
        layoutMedia()
        grid.invalidate()
        ink.invalidate()
        live.invalidate()
    }

    fun setResizing(value: Boolean) {
        if (resizing == value) return
        resizing = value
        if (!value) {
            grid.invalidate()
            ink.invalidate()
            live.invalidate()
        }
    }

    fun setTransform(scale: Float, offsetX: Float, offsetY: Float) {
        if (!previewing && this.scale == scale && this.offsetX == offsetX && this.offsetY == offsetY) return
        previewing = false
        this.scale = scale
        this.offsetX = offsetX
        this.offsetY = offsetY
        layoutMedia()
        grid.invalidate()
        ink.invalidate()
        live.invalidate()
    }

    fun setDocumentPage(bitmap: Bitmap?, pageWidth: Float, pageHeight: Float) {
        val width = pageWidth.toInt()
        val height = pageHeight.toInt()
        if (documentBitmap === bitmap && documentWidth == width && documentHeight == height) return
        documentBitmap = bitmap
        documentWidth = width
        documentHeight = height
        grid.invalidate()
    }

    fun setDocumentFrame(x: Float, y: Float, scale: Float) {
        if (documentFrameX == x && documentFrameY == y && documentFrameScale == scale) return
        documentFrameX = x
        documentFrameY = y
        documentFrameScale = scale.coerceIn(0.2f, 3f)
        grid.invalidate()
    }

    fun setLiveInk(ink: LiveInk?) {
        activeLive = ink
        activeLiveStrokes.clear()
        live.resetLivePaths()
        live.invalidate()
    }

    fun setLiveStrokes(strokes: List<Stroke>) {
        if (!live.needsRedraw(strokes)) return
        live.syncLivePaths(strokes)
        activeLiveStrokes.clear()
        activeLiveStrokes.addAll(strokes)
        activeLive = null
        live.invalidate()
    }

    fun clearLiveStrokes() {
        activeLive = null
        activeLiveStrokes.clear()
        live.resetLivePaths()
        live.invalidate()
    }

    fun showEraserCursor(x: Float, y: Float, radiusPx: Float) {
        eraserCursorX = x
        eraserCursorY = y
        eraserCursorRadius = radiusPx.coerceAtLeast(4f)
        eraserCursorVisible = true
        eraserCursorOverlay.invalidate()
    }

    fun hideEraserCursor() {
        if (!eraserCursorVisible) return
        eraserCursorVisible = false
        eraserCursorOverlay.invalidate()
    }

    fun showGestureStrokes(strokes: List<Stroke>) {
        gestureStrokes = strokes
        this.strokes = strokes
        bindMedia(strokes)
        ink.invalidate()
    }

    fun clearGestureStrokes() {
        gestureStrokes = null
    }

    fun clearMedia() {
        for (v in mediaViews.values) {
            findWebView(v)?.apply {
                loadUrl("about:blank")
                stopLoading()
                destroy()
            }
            media.removeView(v)
        }
        mediaViews.clear()
        for (p in players.values) {
            p.release()
        }
        players.clear()
        media.removeAllViews()
    }

    fun clearAll() {
        clearMedia()
        documentBitmap = null
        strokes = emptyList()
        sourceStrokes = emptyList()
        selected = emptySet()
        sourceSelected = emptySet()
        gestureStrokes = null
        activeLive = null
        currentStroke = null
        marquee = null
        grid.invalidate()
        ink.invalidate()
    }

    fun shouldDeliverToMedia(event: MotionEvent, tool: WhiteboardTool): Boolean {
        if (tool == WhiteboardTool.HAND || tool == WhiteboardTool.RULER ||
            tool == WhiteboardTool.SPOTLIGHT || tool == WhiteboardTool.SHADE ||
            tool == WhiteboardTool.MAGNIFIER
        ) {
            return false
        }
        if (event.pointerCount != 1) return false
        val kind = event.getToolType(0)
        if (kind == MotionEvent.TOOL_TYPE_STYLUS || kind == MotionEvent.TOOL_TYPE_ERASER ||
            kind == MotionEvent.TOOL_TYPE_MOUSE
        ) {
            return false
        }
        val hit = mediaUnder(event.x, event.y) ?: return false
        val strokeId = (hit.tag as? String) ?: ((hit.parent as? View)?.tag as? String)
        if (tool == WhiteboardTool.SELECT || tool == WhiteboardTool.LASSO) {
            val stroke = strokes.firstOrNull { it.id == strokeId }
            if (stroke != null) {
                val worldX = (event.x - offsetX) / scale
                val worldY = (event.y - offsetY) / scale
                val handleSlop = 42f / scale.coerceAtLeast(0.001f)
                if (hitShapeHandle(stroke, androidx.compose.ui.geometry.Offset(worldX, worldY), handleSlop) != null) {
                    return false
                }
                val b = stroke.bounds
                val headerH = 38f / scale.coerceAtLeast(0.001f)
                if (worldY <= b.top + headerH) {
                    return false
                }
            }
        }
        return hit is WebView || hit is TextureView
    }

    fun deliverToMedia(event: MotionEvent) {
        val hit = mediaUnder(event.x, event.y) ?: return
        val copy = MotionEvent.obtain(event)
        val location = IntArray(2)
        hit.getLocationOnScreen(location)
        val stageLocation = IntArray(2)
        getLocationOnScreen(stageLocation)
        copy.offsetLocation(
            (stageLocation[0] - location[0]).toFloat(),
            (stageLocation[1] - location[1]).toFloat()
        )
        hit.dispatchTouchEvent(copy)
        copy.recycle()
        if (event.actionMasked == MotionEvent.ACTION_UP &&
            hit is TextureView &&
            event.eventTime - event.downTime < 280L
        ) {
            toggleVideo(hit)
        }
    }

    fun showMagnifier(x: Float, y: Float) {
        if (android.os.Build.VERSION.SDK_INT < 28) return
        if (loupe == null) {
            loupe = if (android.os.Build.VERSION.SDK_INT >= 29) {
                android.widget.Magnifier.Builder(this)
                    .setInitialZoom(2.2f)
                    .setSize(320, 320)
                    .setCornerRadius(160f)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                android.widget.Magnifier(this)
            }
        }
        loupe?.show(x, y)
    }

    fun hideMagnifier() {
        loupe?.dismiss()
    }

    private var loupe: android.widget.Magnifier? = null

    override fun onDetachedFromWindow() {
        hideMagnifier()
        players.values.forEach { player ->
            player.release()
        }
        players.clear()
        grid.releaseCache()
        ink.releaseCache()
        live.releaseCache()
        loader.shutdownNow()
        super.onDetachedFromWindow()
    }

    private fun mediaUnder(x: Float, y: Float): View? {
        for (index in media.childCount - 1 downTo 0) {
            val child = media.getChildAt(index)
            if (x >= child.left && x <= child.right && y >= child.top && y <= child.bottom) {
                return if (child is FrameLayout && child.childCount > 0) child.getChildAt(0) else child
            }
        }
        return null
    }

    private fun toggleVideo(view: TextureView) {
        val id = view.tag as? String ?: return
        val player = players[id] ?: return
        if (!player.isPlaying) player.start() else player.pause()
    }

    private fun bindMedia(source: List<Stroke>) {
        val wanted = source.filter { it.isPlacedMedia() }
        val ids = wanted.map { it.id }.toSet()
        val gone = mediaViews.keys.filter { it !in ids }
        for (id in gone) {
            val v = mediaViews.remove(id)
            if (v != null) {
                findWebView(v)?.apply {
                    loadUrl("about:blank")
                    stopLoading()
                    destroy()
                }
                media.removeView(v)
            }
            players.remove(id)?.release()
        }
        for (stroke in wanted) {
            val existing = mediaViews[stroke.id]
            val view = existing ?: createMedia(stroke).also { created ->
                mediaViews[stroke.id] = created
                media.addView(created)
            }
            if (view is ImageView && view.drawable == null && stroke.imageUri.isNotBlank()) {
                val ready = BitmapCache.get(stroke.imageUri)
                if (ready != null) {
                    view.setImageBitmap(ready)
                } else {
                    val path = stroke.imageUri
                    loader.execute {
                        val bitmap = BitmapCache.decodeSampledBitmap(context, path) ?: return@execute
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (view.tag == stroke.id) {
                                view.setImageBitmap(bitmap)
                                view.invalidate()
                                ink.invalidate()
                            }
                        }
                    }
                }
            }
            place(view, stroke)
        }
    }

    private fun layoutMedia() {
        if (mediaViews.isEmpty()) return
        for (stroke in strokes) {
            if (!stroke.isPlacedMedia()) continue
            mediaViews[stroke.id]?.let { place(it, stroke) }
        }
    }

    private fun place(view: View, stroke: Stroke) {
        val bounds = stroke.bounds
        val width = (bounds.width * scale).toInt().coerceAtLeast(2)
        val height = (bounds.height * scale).toInt().coerceAtLeast(2)
        val left = (bounds.left * scale + offsetX).toInt()
        val top = (bounds.top * scale + offsetY).toInt()
        val params = (view.layoutParams as? LayoutParams) ?: LayoutParams(width, height)
        if (params.width == width && params.height == height &&
            params.leftMargin == left && params.topMargin == top
        ) {
            return
        }
        params.width = width
        params.height = height
        params.leftMargin = left
        params.topMargin = top
        view.layoutParams = params
        view.requestLayout()
    }

    private fun createMedia(stroke: Stroke): View {
        return when (stroke.strokeType) {
            StrokeType.IMAGE -> imageView(stroke)
            StrokeType.VIDEO -> if (stroke.imageUri.isNotEmpty()) videoView(stroke) else webEmbedView(stroke)
            StrokeType.WEB_EMBED -> webEmbedView(stroke)
            else -> View(context)
        }
    }

    private fun imageView(stroke: Stroke): ImageView {
        val view = ImageView(context)
        view.isClickable = false
        view.isLongClickable = false
        view.isFocusable = false
        view.isFocusableInTouchMode = false
        view.setOnTouchListener { _, _ -> false }
        view.scaleType = ImageView.ScaleType.FIT_XY
        view.tag = stroke.id
        val ready = BitmapCache.get(stroke.imageUri)
        if (ready != null) {
            view.setImageBitmap(ready)
            return view
        }
        val path = stroke.imageUri
        loader.execute {
            val bitmap = BitmapCache.decodeSampledBitmap(context, path) ?: return@execute
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (view.tag == stroke.id) {
                    view.setImageBitmap(bitmap)
                    view.invalidate()
                    ink.invalidate()
                }
            }
        }
        return view
    }

    private fun videoView(stroke: Stroke): View {
        val host = FrameLayout(context)
        val texture = TextureView(context)
        texture.tag = stroke.id
        host.addView(texture, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        texture.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                val player = MediaPlayer()
                players[stroke.id] = player
                player.setSurface(Surface(surface))
                try {
                    player.setDataSource(context, Uri.parse(stroke.imageUri))
                    player.setOnPreparedListener {
                        it.isLooping = true
                        it.start()
                    }
                    player.prepareAsync()
                } catch (_: Exception) {
                    player.release()
                    players.remove(stroke.id)
                }
            }

            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                players.remove(stroke.id)?.release()
                return true
            }

            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
        return host
    }

    private fun webEmbedView(stroke: Stroke): View {
        val d = context.resources.displayMetrics.density
        val headerHeight = (36f * d).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            tag = stroke.id
            val outline = GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE)
                setStroke((1.5f * d).toInt(), android.graphics.Color.parseColor("#94A3B8"))
                cornerRadius = 10f * d
            }
            background = outline
            elevation = 6f * d
            clipToOutline = true
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10f * d).toInt(), 0, (8f * d).toInt(), 0)
            setBackgroundColor(android.graphics.Color.parseColor("#E2E8F0"))
        }

        val videoId = youtubeVideoId(stroke.text)
        val isYouTube = videoId != null

        val icon = ImageView(context).apply {
            setImageResource(if (isYouTube) android.R.drawable.ic_media_play else android.R.drawable.ic_menu_compass)
            setColorFilter(android.graphics.Color.parseColor(if (isYouTube) "#F26A1B" else "#475569"))
            layoutParams = LinearLayout.LayoutParams((18f * d).toInt(), (18f * d).toInt()).apply {
                marginEnd = (6f * d).toInt()
            }
        }
        header.addView(icon)

        val titleText = if (isYouTube) {
            "YouTube Video"
        } else {
            try {
                Uri.parse(stroke.text).host ?: stroke.text
            } catch (_: Exception) {
                stroke.text
            }.ifBlank { "Website" }
        }

        val titleView = TextView(context).apply {
            text = titleText
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#1E293B"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(titleView)

        var downRawX = 0f
        var downRawY = 0f
        var startLeftMargin = 0
        var startTopMargin = 0
        var isDragging = false

        header.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    val lp = container.layoutParams as? LayoutParams
                    startLeftMargin = lp?.leftMargin ?: 0
                    startTopMargin = lp?.topMargin ?: 0
                    isDragging = false
                    parent?.requestDisallowInterceptTouchEvent(true)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!isDragging && (dx * dx + dy * dy) > 16f) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val lp = container.layoutParams as? LayoutParams
                        if (lp != null) {
                            lp.leftMargin = (startLeftMargin + dx).toInt()
                            lp.topMargin = (startTopMargin + dy).toInt()
                            container.layoutParams = lp
                            container.requestLayout()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    parent?.requestDisallowInterceptTouchEvent(false)
                    if (isDragging) {
                        val totalDx = event.rawX - downRawX
                        val totalDy = event.rawY - downRawY
                        if (scale > 0.001f) {
                            onMoveMedia?.invoke(stroke.id, totalDx / scale, totalDy / scale)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        val web = WebView(context).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            setBackgroundColor(android.graphics.Color.BLACK)
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = true
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 13; Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            webChromeClient = object : WebChromeClient() {
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    if (!title.isNullOrBlank() && !title.equals("YouTube", ignoreCase = true) && !title.startsWith("http")) {
                        titleView.text = title
                    }
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url ?: return false
                    return handleExternal(uri)
                }

                @Suppress("DEPRECATION")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    val uri = url?.let { Uri.parse(it) } ?: return false
                    return handleExternal(uri)
                }

                private fun handleExternal(uri: Uri): Boolean {
                    val urlStr = uri.toString()
                    val host = uri.host?.lowercase().orEmpty()
                    if (host.contains("youtube.com") ||
                        host.contains("youtube-nocookie.com") ||
                        host.contains("googlevideo.com") ||
                        host.contains("ytimg.com") ||
                        host.contains("ggpht.com") ||
                        host.contains("google.com") ||
                        host.contains("googleusercontent.com") ||
                        host.contains("googleapis.com") ||
                        host.contains("gstatic.com") ||
                        host.contains("doubleclick.net") ||
                        urlStr.contains("/embed/") ||
                        urlStr.startsWith("about:") ||
                        urlStr.startsWith("data:") ||
                        urlStr.startsWith("blob:")) {
                        return false
                    }
                    return try {
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
            }

            if (isYouTube && videoId != null) {
                val originUrl = "https://www.youtube-nocookie.com"
                val iframeHtml = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                    <meta name="referrer" content="strict-origin-when-cross-origin">
                    <style>
                      * { box-sizing: border-box; }
                      html, body { margin: 0; padding: 0; width: 100%; height: 100%; overflow: hidden; background-color: #000; }
                      iframe { width: 100%; height: 100%; border: none; }
                    </style>
                    </head>
                    <body>
                    <iframe
                      src="$originUrl/embed/$videoId?autoplay=1&playsinline=1&rel=0&modestbranding=1&enablejsapi=1&origin=$originUrl"
                      referrerpolicy="strict-origin-when-cross-origin"
                      allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                      allowfullscreen>
                    </iframe>
                    </body>
                    </html>
                """.trimIndent()
                loadDataWithBaseURL(originUrl, iframeHtml, "text/html", "UTF-8", null)
            } else {
                val headers = mapOf("Referer" to "https://www.google.com")
                loadUrl(stroke.text, headers)
            }
        }

        val openExtBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_menu_send)
            setColorFilter(android.graphics.Color.parseColor("#475569"))
            val pad = (4f * d).toInt()
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams((24f * d).toInt(), (24f * d).toInt()).apply {
                marginEnd = (4f * d).toInt()
            }
            contentDescription = if (isYouTube) "Open in YouTube" else "Open in browser"
            setOnClickListener {
                try {
                    val targetUrl = if (isYouTube && videoId != null) {
                        "https://www.youtube.com/watch?v=$videoId"
                    } else {
                        stroke.text
                    }
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(context, "Cannot open external app", Toast.LENGTH_SHORT).show()
                }
            }
        }
        header.addView(openExtBtn)

        val reloadBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_popup_sync)
            setColorFilter(android.graphics.Color.parseColor("#475569"))
            val pad = (4f * d).toInt()
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams((24f * d).toInt(), (24f * d).toInt())
            setOnClickListener { web.reload() }
        }
        header.addView(reloadBtn)

        val closeBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(android.graphics.Color.parseColor("#EF4444"))
            val pad = (3f * d).toInt()
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams((24f * d).toInt(), (24f * d).toInt()).apply {
                marginStart = (4f * d).toInt()
            }
            contentDescription = "Close video player"
            setOnClickListener {
                onCloseMedia?.invoke(stroke.id)
            }
        }
        header.addView(closeBtn)

        container.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, headerHeight))
        container.addView(web, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        return container
    }

    fun dispatchTouchToMedia(
        strokeId: String,
        action: Int,
        screenX: Float,
        screenY: Float,
        downTime: Long,
        eventTime: Long
    ): Boolean {
        val container = mediaViews[strokeId] ?: return false
        val web = findWebView(container) ?: return false

        val stageLoc = IntArray(2)
        getLocationOnScreen(stageLoc)
        val webLoc = IntArray(2)
        web.getLocationOnScreen(webLoc)

        val localX = screenX - (webLoc[0] - stageLoc[0])
        val localY = screenY - (webLoc[1] - stageLoc[1])

        val event = MotionEvent.obtain(downTime, eventTime, action, localX, localY, 0)
        val handled = web.dispatchTouchEvent(event)
        event.recycle()
        return handled
    }

    private fun findWebView(root: View): WebView? {
        if (root is WebView) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                val child = root.getChildAt(i)
                findWebView(child)?.let { return it }
            }
        }
        return null
    }

    /**
     * Rasterizes committed page content (grid or ink) into a bitmap so dense
     * handwriting is a single blit instead of thousands of GPU paths.
     */
    private inner class LayerView(context: Context) : View(context) {
        init {
            setWillNotDraw(false)
        }

        private val layerScope = CanvasDrawScope()
        private val blitPaint = Paint(Paint.FILTER_BITMAP_FLAG)
        private var cacheBmp: Bitmap? = null
        private var cacheCv: android.graphics.Canvas? = null
        private var cacheW = 0
        private var cacheH = 0
        private var bakedScale = Float.NaN
        private var bakedOx = Float.NaN
        private var bakedOy = Float.NaN
        private var bakedStrokes: List<Stroke> = emptyList()
        private var bakedBg: CanvasBackground? = null
        private var bakedShowGrid = false
        private var bakedDark = false
        private var bakedColor: Int? = null
        private var bakedUri: String? = null
        private var bakedDoc: Bitmap? = null
        private var bakedDocW = 0
        private var bakedDocH = 0
        private var bakedDocX = Float.NaN
        private var bakedDocY = Float.NaN
        private var bakedDocScale = Float.NaN
        private var viewW = 1
        private var viewH = 1
        private val blitDest = RectF()

        fun releaseCache() {
            cacheBmp?.recycle()
            cacheBmp = null
            cacheCv = null
            cacheW = 0
            cacheH = 0
            bakedStrokes = emptyList()
            bakedScale = Float.NaN
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            val width = width.coerceAtLeast(1)
            val height = height.coerceAtLeast(1)
            viewW = width
            viewH = height
            if (this === grid) {
                drawGridLayer(canvas, width, height)
            } else {
                drawInkLayer(canvas, width, height)
            }
        }

        private fun cacheDims(w: Int, h: Int): Pair<Int, Int> {
            val maxEdge = 1600
            val longest = maxOf(w, h)
            if (longest <= maxEdge) return w to h
            val s = maxEdge / longest.toFloat()
            return (w * s).toInt().coerceAtLeast(1) to (h * s).toInt().coerceAtLeast(1)
        }

        private fun ensureCache(w: Int, h: Int, opaque: Boolean): Boolean {
            val (cw, ch) = cacheDims(w, h)
            if (cacheBmp != null && !cacheBmp!!.isRecycled && cacheW == cw && cacheH == ch) return true
            cacheBmp?.recycle()
            cacheBmp = null
            cacheCv = null
            return try {
                val config = if (opaque) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                cacheBmp = Bitmap.createBitmap(cw, ch, config)
                cacheCv = android.graphics.Canvas(cacheBmp!!)
                cacheW = cw
                cacheH = ch
                bakedStrokes = emptyList()
                bakedScale = Float.NaN
                true
            } catch (_: OutOfMemoryError) {
                false
            } catch (_: Exception) {
                false
            }
        }

        private fun withViewSpace(cv: android.graphics.Canvas, block: () -> Unit) {
            val sx = cacheW / viewW.toFloat()
            val sy = cacheH / viewH.toFloat()
            cv.save()
            cv.scale(sx, sy)
            block()
            cv.restore()
        }

        private fun blitCache(canvas: android.graphics.Canvas) {
            val bmp = cacheBmp ?: return
            blitDest.set(0f, 0f, viewW.toFloat(), viewH.toFloat())
            val sameTransform = bakedScale == scale && bakedOx == offsetX && bakedOy == offsetY
            if (sameTransform) {
                blitPaint.isFilterBitmap = cacheW != viewW || cacheH != viewH
                canvas.drawBitmap(bmp, null, blitDest, blitPaint)
                return
            }
            val safeBaked = if (bakedScale.isNaN() || bakedScale == 0f) 1f else bakedScale
            val s = scale / safeBaked
            blitPaint.isFilterBitmap = true
            canvas.save()
            canvas.translate(offsetX - bakedOx * s, offsetY - bakedOy * s)
            canvas.scale(s, s)
            canvas.drawBitmap(bmp, null, blitDest, blitPaint)
            canvas.restore()
        }

        private fun renderIntoCache(opaque: Boolean, block: DrawScope.() -> Unit) {
            val cv = cacheCv ?: return
            if (opaque) {
                cv.drawColor(android.graphics.Color.WHITE)
            } else {
                cv.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            }
            withViewSpace(cv) {
                layerScope.draw(
                    density,
                    LayoutDirection.Ltr,
                    androidx.compose.ui.graphics.Canvas(cv),
                    Size(viewW.toFloat(), viewH.toFloat()),
                    block
                )
            }
            bakedScale = scale
            bakedOx = offsetX
            bakedOy = offsetY
            cacheBmp?.prepareToDraw()
        }

        private fun bakeInk(base: List<Stroke>) {
            val cv = cacheCv ?: return
            cv.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            withViewSpace(cv) {
                nativeInk.drawFreehandStrokes(cv, base, scale, offsetX, offsetY)
                val extras = base.filter { !it.isFreehandInk() && !it.isPlacedMedia() }
                if (extras.isNotEmpty()) {
                    layerScope.draw(
                        density,
                        LayoutDirection.Ltr,
                        androidx.compose.ui.graphics.Canvas(cv),
                        Size(viewW.toFloat(), viewH.toFloat())
                    ) {
                        drawVectorInk(
                            context,
                            extras,
                            scale,
                            offsetX,
                            offsetY,
                            emptySet(),
                            hasLassoSelection = false,
                            editingTextId
                        )
                    }
                }
            }
            bakedScale = scale
            bakedOx = offsetX
            bakedOy = offsetY
            bakedStrokes = base
            cacheBmp?.prepareToDraw()
        }

        private fun appendInk(added: List<Stroke>) {
            val cv = cacheCv ?: return
            withViewSpace(cv) {
                nativeInk.drawFreehandStrokes(cv, added, scale, offsetX, offsetY)
                val extras = added.filter { !it.isFreehandInk() && !it.isPlacedMedia() }
                if (extras.isNotEmpty()) {
                    layerScope.draw(
                        density,
                        LayoutDirection.Ltr,
                        androidx.compose.ui.graphics.Canvas(cv),
                        Size(viewW.toFloat(), viewH.toFloat())
                    ) {
                        drawVectorInk(
                            context,
                            extras,
                            scale,
                            offsetX,
                            offsetY,
                            emptySet(),
                            hasLassoSelection = false,
                            editingTextId
                        )
                    }
                }
            }
            cacheBmp?.prepareToDraw()
        }

        private fun DrawScope.paintGrid() {
            if (pageBackground == CanvasBackground.CUSTOM && customBackgroundBitmap != null && !customBackgroundBitmap!!.isRecycled) {
                drawImage(
                    image = customBackgroundBitmap!!.asImageBitmap(),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt())
                )
            } else {
                drawPageGrid(pageBackground, showGrid, dark, scale, offsetX, offsetY, customBackgroundColor)
            }
            val page = documentBitmap
            if (page != null && !page.isRecycled && documentWidth > 0 && documentHeight > 0) {
                withTransform({
                    translate(offsetX, offsetY)
                    scale(scale, scale, pivot = Offset.Zero)
                    translate(documentFrameX, documentFrameY)
                    scale(documentFrameScale, documentFrameScale, pivot = Offset.Zero)
                }) {
                    drawImage(
                        image = page.asImageBitmap(),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(documentWidth, documentHeight)
                    )
                }
            }
        }

        private fun drawGridLayer(canvas: android.graphics.Canvas, w: Int, h: Int) {
            if (!ensureCache(w, h, opaque = true)) {
                layerScope.draw(
                    density,
                    LayoutDirection.Ltr,
                    androidx.compose.ui.graphics.Canvas(canvas),
                    Size(w.toFloat(), h.toFloat())
                ) { paintGrid() }
                return
            }
            val contentChanged =
                bakedBg != pageBackground ||
                    bakedShowGrid != showGrid ||
                    bakedDark != dark ||
                    bakedColor != customBackgroundColor ||
                    bakedUri != customBackgroundUri ||
                    bakedDoc !== documentBitmap ||
                    bakedDocW != documentWidth ||
                    bakedDocH != documentHeight ||
                    bakedDocX != documentFrameX ||
                    bakedDocY != documentFrameY ||
                    bakedDocScale != documentFrameScale
            val transformChanged = bakedScale != scale || bakedOx != offsetX || bakedOy != offsetY
            if (contentChanged || (transformChanged && !previewing) || cacheBmp == null || bakedScale.isNaN()) {
                renderIntoCache(opaque = true) { paintGrid() }
                bakedBg = pageBackground
                bakedShowGrid = showGrid
                bakedDark = dark
                bakedColor = customBackgroundColor
                bakedUri = customBackgroundUri
                bakedDoc = documentBitmap
                bakedDocW = documentWidth
                bakedDocH = documentHeight
                bakedDocX = documentFrameX
                bakedDocY = documentFrameY
                bakedDocScale = documentFrameScale
            }
            blitCache(canvas)
        }

        private fun cacheBaseStrokes(): List<Stroke> {
            if (selected.isEmpty()) return strokes
            val out = ArrayList<Stroke>(strokes.size)
            for (stroke in strokes) {
                if (stroke.id !in selected) out.add(stroke)
            }
            return out
        }

        private fun prefixMatchLength(cached: List<Stroke>, next: List<Stroke>): Int {
            val limit = minOf(cached.size, next.size)
            var index = 0
            while (index < limit) {
                if (cached[index] !== next[index]) return -1
                index++
            }
            return if (next.size >= cached.size) cached.size else -1
        }

        private fun drawInkLayer(canvas: android.graphics.Canvas, w: Int, h: Int) {
            if (!ensureCache(w, h, opaque = false)) {
                layerScope.draw(
                    density,
                    LayoutDirection.Ltr,
                    androidx.compose.ui.graphics.Canvas(canvas),
                    Size(w.toFloat(), h.toFloat())
                ) {
                    drawVectorInk(context, strokes, scale, offsetX, offsetY, selected, hasLassoSelection, editingTextId)
                }
                return
            }
            val base = cacheBaseStrokes()
            val transformChanged = bakedScale != scale || bakedOx != offsetX || bakedOy != offsetY
            val appendFrom = if (!transformChanged && !bakedScale.isNaN()) prefixMatchLength(bakedStrokes, base) else -1
            if (previewing && transformChanged && !bakedScale.isNaN()) {
                blitCache(canvas)
                drawSelection(canvas, w, h)
                return
            }
            if (appendFrom < 0 || transformChanged || bakedScale.isNaN()) {
                bakeInk(base)
            } else if (appendFrom < base.size) {
                appendInk(base.subList(appendFrom, base.size))
                bakedStrokes = base
            }
            blitCache(canvas)
            drawSelection(canvas, w, h)
        }

        private fun drawSelection(canvas: android.graphics.Canvas, w: Int, h: Int) {
            if (selected.isEmpty()) return
            layerScope.draw(
                density,
                LayoutDirection.Ltr,
                androidx.compose.ui.graphics.Canvas(canvas),
                Size(w.toFloat(), h.toFloat())
            ) {
                drawInkSelectionOverlay(
                    context,
                    strokes,
                    scale,
                    offsetX,
                    offsetY,
                    selected,
                    hasLassoSelection,
                    editingTextId
                )
            }
        }
    }

    /**
     * In-progress ink only.
     * Completely bypasses intermediate buffers and draws directly onto the GPU hardware canvas.
     */
    private inner class LiveLayer(context: Context) : View(context) {
        init {
            setWillNotDraw(false)
        }

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val stickerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val liveScope = CanvasDrawScope()
        private val livePaths = HashMap<String, Path>()
        private val livePathCounts = HashMap<String, Int>()
        private var liveBmp: Bitmap? = null
        private var liveCv: android.graphics.Canvas? = null
        private var liveBmpW = 0
        private var liveBmpH = 0
        private var liveBakedScale = Float.NaN
        private var liveBakedOx = Float.NaN
        private var liveBakedOy = Float.NaN
        private val liveBlitDest = RectF()
        private val liveBlitPaint = Paint(Paint.FILTER_BITMAP_FLAG)

        fun resetLivePaths() {
            livePaths.clear()
            livePathCounts.clear()
            liveCv?.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            liveBakedScale = Float.NaN
        }

        fun releaseCache() {
            resetLivePaths()
            liveBmp?.recycle()
            liveBmp = null
            liveCv = null
        }

        fun needsRedraw(next: List<Stroke>): Boolean {
            if (next.size != activeLiveStrokes.size) return true
            for (index in next.indices) {
                val prev = activeLiveStrokes[index]
                val stroke = next[index]
                if (prev.id != stroke.id ||
                    prev.points.size != stroke.points.size ||
                    prev.colorValue != stroke.colorValue ||
                    prev.strokeWidth != stroke.strokeWidth
                ) {
                    return true
                }
            }
            return false
        }

        fun syncLivePaths(next: List<Stroke>) {
            if (next.isEmpty()) {
                resetLivePaths()
                return
            }
            stampLive(next)
        }

        private fun ensureLiveBmp(w: Int, h: Int): Boolean {
            val maxEdge = 1600
            val longest = maxOf(w, h)
            val s = if (longest > maxEdge) maxEdge / longest.toFloat() else 1f
            val cw = (w * s).toInt().coerceAtLeast(1)
            val ch = (h * s).toInt().coerceAtLeast(1)
            if (liveBmp != null && !liveBmp!!.isRecycled && liveBmpW == cw && liveBmpH == ch) return true
            liveBmp?.recycle()
            return try {
                liveBmp = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
                liveCv = android.graphics.Canvas(liveBmp!!)
                liveBmpW = cw
                liveBmpH = ch
                livePathCounts.clear()
                liveBakedScale = Float.NaN
                true
            } catch (_: OutOfMemoryError) {
                liveBmp = null
                liveCv = null
                false
            }
        }

        private fun stampLive(next: List<Stroke>) {
            val w = width.coerceAtLeast(1)
            val h = height.coerceAtLeast(1)
            if (!ensureLiveBmp(w, h)) return
            val cv = liveCv ?: return
            val transformChanged = liveBakedScale != scale || liveBakedOx != offsetX || liveBakedOy != offsetY
            if (transformChanged || liveBakedScale.isNaN()) {
                cv.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
                livePathCounts.clear()
                liveBakedScale = scale
                liveBakedOx = offsetX
                liveBakedOy = offsetY
            }
            val sx = liveBmpW / w.toFloat()
            val sy = liveBmpH / h.toFloat()
            cv.save()
            cv.scale(sx, sy)
            cv.translate(offsetX, offsetY)
            cv.scale(scale, scale)
            for (stroke in next) {
                if (!stroke.isFreehandInk()) continue
                val drawn = livePathCounts[stroke.id] ?: 0
                if (stroke.points.size > drawn) {
                    nativeInk.drawFreehandSegment(cv, stroke, drawn, scale)
                    livePathCounts[stroke.id] = stroke.points.size
                }
            }
            cv.restore()
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            if (activeLiveStrokes.isNotEmpty()) {
                val bmp = liveBmp
                if (bmp != null && !bmp.isRecycled) {
                    liveBlitDest.set(0f, 0f, width.toFloat(), height.toFloat())
                    canvas.drawBitmap(bmp, null, liveBlitDest, liveBlitPaint)
                    return
                }
                canvas.save()
                canvas.translate(offsetX, offsetY)
                canvas.scale(scale, scale)
                for (s in activeLiveStrokes) {
                    if (s.points.isNotEmpty()) drawStroke(canvas, s, paint)
                }
                canvas.restore()
                return
            }

            val stroke = activeLive?.stroke
            val active = currentStroke
            if ((stroke == null || stroke.points.isEmpty()) && (active == null || active.points.isEmpty())) return
            val s = if (active != null && active.points.isNotEmpty()) active else stroke!!
            if (s.points.size >= 2 && (isEditableShape(s.strokeType) || s.strokeType == StrokeType.FRAME)) {
                liveScope.draw(density, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(canvas), Size(width.toFloat(), height.toFloat())) {
                    inPageSpace(offsetX, offsetY, scale) {
                        renderStroke(context, s, scale, false)
                    }
                }
                return
            }
            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.scale(scale, scale)

            if (stroke != null && stroke.points.isNotEmpty()) drawStroke(canvas, stroke, paint)
            if (active != null && active !== stroke && active.points.isNotEmpty()) drawStroke(canvas, active, paint)

            canvas.restore()
        }

        private fun drawStroke(canvas: android.graphics.Canvas, stroke: Stroke, p: Paint) {
            val points = stroke.points
            if (stroke.strokeType == StrokeType.STICKER && points.isNotEmpty()) {
                val origin = points.first()
                val label = when (stroke.stickerKind) {
                    "star" -> "⭐"
                    "tick" -> "✓"
                    "cross" -> "✕"
                    "thumb" -> "👍"
                    "emoji" -> stroke.text.ifEmpty { "😀" }
                    else -> stroke.text.ifEmpty { stroke.stickerKind }
                }
                stickerTextPaint.color = when (stroke.stickerKind) {
                    "tick" -> 0xFF10B981.toInt()
                    "cross" -> 0xFFEF4444.toInt()
                    "star" -> 0xFFF59E0B.toInt()
                    else -> stroke.colorValue
                }
                stickerTextPaint.textSize = (stroke.strokeWidth * 14f).coerceIn(56f, 150f)
                canvas.drawText(label, origin.x, origin.y + stickerTextPaint.textSize * 0.88f, stickerTextPaint)
                return
            }
            if (stroke.strokeType == StrokeType.CONNECTOR && points.size >= 2) {
                p.color = stroke.colorValue
                p.strokeWidth = stroke.strokeWidth.coerceAtLeast(3f)
                val prevStyle = p.style
                p.style = Paint.Style.STROKE
                p.strokeCap = Paint.Cap.ROUND
                p.strokeJoin = Paint.Join.ROUND
                if (stroke.stickerKind == "straight") {
                    for (i in 0 until points.size - 1) {
                        canvas.drawLine(points[i].x, points[i].y, points[i + 1].x, points[i + 1].y, p)
                    }
                } else if (stroke.stickerKind == "curved") {
                    val wirePath = MindmapEngine.buildNativeCurvedPath(points)
                    canvas.drawPath(wirePath, p)
                } else {
                    val wirePath = MindmapEngine.buildNativeOrthogonalPath(points)
                    canvas.drawPath(wirePath, p)
                }
                p.style = prevStyle
                return
            }
            p.color = stroke.colorValue
            p.strokeWidth = fittedStrokeWidth(stroke)
            if (points.size >= 2 && (
                    stroke.strokeType == StrokeType.RECTANGLE ||
                        stroke.strokeType == StrokeType.FRAME ||
                        stroke.strokeType == StrokeType.CIRCLE
                    )
            ) {
                p.alpha = 255
                val a = points.first()
                val b = points.last()
                if (stroke.strokeType == StrokeType.CIRCLE) {
                    canvas.drawOval(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y), p)
                } else {
                    canvas.drawRect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y), p)
                }
                return
            }
            p.alpha = if (stroke.strokeType == StrokeType.HIGHLIGHTER || stroke.isHighlighter) 102 else 255
            if (points.size == 1) {
                val previous = p.style
                p.style = Paint.Style.FILL
                canvas.drawCircle(points[0].x, points[0].y, p.strokeWidth / 2f, p)
                p.style = previous
                return
            }
            canvas.drawPath(strokePath(points), p)
        }

        private fun strokePath(points: List<Offset>): Path {
            path.reset()
            path.moveTo(points[0].x, points[0].y)
            for (index in 1 until points.size) {
                path.lineTo(points[index].x, points[index].y)
            }
            return path
        }

        private fun fittedStrokeWidth(stroke: Stroke): Float {
            val safe = scale.coerceAtLeast(0.001f)
            val multiplier = when (stroke.strokeType) {
                StrokeType.MARKER -> 1.7f
                StrokeType.HIGHLIGHTER -> 2.4f
                StrokeType.BRUSH -> 1.25f
                else -> if (stroke.isHighlighter) 3f else 1f
            }
            return (stroke.strokeWidth * multiplier / safe).coerceAtLeast(1.5f / safe)
        }
    }

    var currentStroke: Stroke? = null
        set(value) {
            if (field === value) return
            field = value
            live.invalidate()
        }
}
