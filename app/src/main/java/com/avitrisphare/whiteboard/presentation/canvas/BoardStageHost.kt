package com.avitrisphare.whiteboard.presentation.canvas

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.viewinterop.AndroidView
import com.avitrisphare.whiteboard.domain.model.CanvasBackground
import com.avitrisphare.whiteboard.domain.model.Stroke

@Composable
internal fun BoardStageAndroidView(
    strokes: List<Stroke>,
    background: CanvasBackground,
    showGrid: Boolean,
    dark: Boolean,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    selected: Set<String>,
    customBackgroundUri: String,
    pageIndex: Int,
    hasLassoSelection: Boolean,
    customBackgroundColor: Int?,
    editingTextId: String?,
    currentStroke: Stroke?,
    pageBitmap: Bitmap?,
    documentWidth: Float,
    documentHeight: Float,
    documentFrameX: Float,
    documentFrameY: Float,
    documentFrameScale: Float,
    onMoveMedia: (String, Float, Float) -> Unit,
    onCloseMedia: (String) -> Unit,
    onReady: (BoardStageView) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            BoardStageView(context).also { stage ->
                stage.onMoveMedia = { id, dx, dy -> onMoveMedia(id, dx, dy) }
                stage.onCloseMedia = { id -> onCloseMedia(id) }
                onReady(stage)
            }
        },
        update = { stage ->
            stage.onMoveMedia = { id, dx, dy -> onMoveMedia(id, dx, dy) }
            stage.onCloseMedia = { id -> onCloseMedia(id) }
            stage.syncPage(
                strokes = strokes,
                background = background,
                showGrid = showGrid,
                dark = dark,
                scale = scale,
                offsetX = offsetX,
                offsetY = offsetY,
                selected = selected,
                customBackgroundUri = customBackgroundUri,
                pageIndex = pageIndex,
                hasLassoSelection = hasLassoSelection,
                customBackgroundColor = customBackgroundColor,
                editingTextId = editingTextId
            )
            stage.currentStroke = currentStroke
            stage.setDocumentPage(pageBitmap, documentWidth, documentHeight)
            stage.setDocumentFrame(documentFrameX, documentFrameY, documentFrameScale)
        },
        modifier = modifier.fillMaxSize()
    )
}
