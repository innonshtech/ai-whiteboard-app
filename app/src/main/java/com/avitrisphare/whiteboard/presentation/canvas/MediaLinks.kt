package com.avitrisphare.whiteboard.presentation.canvas

import androidx.compose.ui.geometry.Offset
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType

const val YOUTUBE_ASPECT_RATIO = 16f / 9f

private val youtubeId = Regex("""(?:v=|youtu\.be/|embed/|shorts/)([A-Za-z0-9_-]{11})""")

fun youtubeVideoId(raw: String): String? {
    return youtubeId.find(raw.trim())?.groupValues?.getOrNull(1)
}

fun youtubeEmbedUrl(raw: String): String? {
    val id = youtubeVideoId(raw) ?: return null
    return "https://www.youtube.com/embed/$id?autoplay=1&playsinline=1&rel=0"
}

fun normalizeWebUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "https://www.google.com"
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
}

fun googleImageSearchUrl(query: String): String {
    val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
    return "https://www.google.com/search?tbm=isch&q=$q"
}

fun youtubeSearchUrl(query: String): String {
    val q = java.net.URLEncoder.encode(query.trim(), "UTF-8")
    return "https://m.youtube.com/results?search_query=$q"
}

fun Stroke.isYouTubeWindow(): Boolean {
    return strokeType == StrokeType.VIDEO &&
        imageUri.isBlank() &&
        youtubeVideoId(text) != null
}

fun Stroke.containsWorldPoint(point: Offset): Boolean {
    val b = bounds
    return point.x >= b.left && point.x <= b.right && point.y >= b.top && point.y <= b.bottom
}

fun youtubeWindowAt(strokes: List<Stroke>, world: Offset): Stroke? {
    return strokes.lastOrNull { it.isYouTubeWindow() && it.containsWorldPoint(world) }
}

fun WhiteboardTool.blocksInkOverYouTube(): Boolean {
    return this in WRITING_TOOLS ||
        this == WhiteboardTool.ERASER ||
        this == WhiteboardTool.TEXT ||
        this == WhiteboardTool.STICKY_NOTE ||
        this == WhiteboardTool.BUCKET_FILL ||
        this == WhiteboardTool.SNIP ||
        this == WhiteboardTool.EMOJI ||
        this == WhiteboardTool.STICKER ||
        this == WhiteboardTool.SHAPE ||
        this == WhiteboardTool.RECTANGLE ||
        this == WhiteboardTool.DIAMOND ||
        this == WhiteboardTool.CIRCLE ||
        this == WhiteboardTool.ARROW ||
        this == WhiteboardTool.LINE ||
        this == WhiteboardTool.FRAME ||
        this == WhiteboardTool.TRIANGLE ||
        this == WhiteboardTool.STAR ||
        this == WhiteboardTool.ELLIPSE ||
        this == WhiteboardTool.SQUARE ||
        this == WhiteboardTool.HEXAGON ||
        this == WhiteboardTool.ROUND_RECT ||
        this == WhiteboardTool.CUBE ||
        this == WhiteboardTool.CYLINDER ||
        this == WhiteboardTool.CONE ||
        this == WhiteboardTool.PYRAMID
}
