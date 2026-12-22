package com.avitrisphare.whiteboard.presentation.canvas

import androidx.compose.ui.geometry.Offset
import com.avitrisphare.whiteboard.domain.model.Stroke
import com.avitrisphare.whiteboard.domain.model.StrokeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MediaLinksTest {
    @Test
    fun `youtube links become an inline embed`() {
        assertEquals(
            "abc123XYZ_-".length,
            11
        )
        val embed = youtubeEmbedUrl("https://www.youtube.com/watch?v=abc123XYZ_-")
        assertEquals(
            "https://www.youtube.com/embed/abc123XYZ_-?autoplay=1&playsinline=1&rel=0",
            embed
        )
        assertEquals("dQw4w9WgXcQ", youtubeVideoId("https://youtu.be/dQw4w9WgXcQ"))
        assertNull(youtubeEmbedUrl("not a video"))
    }

    @Test
    fun `web addresses get a scheme`() {
        assertEquals("https://example.com", normalizeWebUrl("example.com"))
        assertEquals("https://example.com", normalizeWebUrl("https://example.com"))
    }

    @Test
    fun `youtube video strokes are treated as windows that block ink`() {
        val youtube = Stroke(
            points = listOf(Offset(0f, 0f), Offset(640f, 360f)),
            strokeType = StrokeType.VIDEO,
            text = "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=1&playsinline=1&rel=0"
        )
        val localVideo = Stroke(
            points = listOf(Offset(0f, 0f), Offset(640f, 360f)),
            strokeType = StrokeType.VIDEO,
            imageUri = "content://media/video"
        )
        assertTrue(youtube.isYouTubeWindow())
        assertFalse(localVideo.isYouTubeWindow())
        assertNotNull(youtubeWindowAt(listOf(youtube), Offset(320f, 180f)))
        assertNull(youtubeWindowAt(listOf(youtube), Offset(900f, 180f)))
        assertTrue(WhiteboardTool.PEN.blocksInkOverYouTube())
        assertFalse(WhiteboardTool.SELECT.blocksInkOverYouTube())
        assertFalse(WhiteboardTool.HAND.blocksInkOverYouTube())
    }

    @Test
    fun `youtube resize keeps a 16 by 9 frame`() {
        val youtube = Stroke(
            points = listOf(Offset(0f, 0f), Offset(640f, 360f)),
            strokeType = StrokeType.VIDEO,
            text = "https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=1&playsinline=1&rel=0"
        )
        val resized = resizeShape(
            youtube,
            ShapeHandleHit(ShapeHandle.BOTTOM_RIGHT),
            Offset(800f, 900f)
        )
        val box = resized.bounds
        assertEquals(YOUTUBE_ASPECT_RATIO, box.width / box.height, 0.02f)
        val locked = lockToAspectRatio(Offset(0f, 0f), Offset(320f, 100f), YOUTUBE_ASPECT_RATIO)
        assertEquals(YOUTUBE_ASPECT_RATIO, abs(locked.x) / abs(locked.y), 0.02f)
    }
}
