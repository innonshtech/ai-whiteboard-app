package com.avitrisphare.whiteboard.presentation.threed

import android.graphics.Bitmap
import android.view.PixelCopy
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.domain.model.ThreeDModelPart
import com.google.android.filament.utils.Manipulator
import io.github.sceneview.Scene
import io.github.sceneview.SceneView
import io.github.sceneview.collision.Vector3
import io.github.sceneview.math.Position
import io.github.sceneview.model.getAnimationIndex
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class PlacedThreeDWidget(
    val instanceId: String,
    val modelId: String,
    val title: String,
    val localGlbPath: String,
    val parts: List<ThreeDModelPart>,
    val supportedAnimations: List<String>,
    val defaultAnimation: String?,
    val supportsAnimation: Boolean
)

private val WidgetInk = Color(0xFFF8FAFC)
private val WidgetMuted = Color(0xFF94A3B8)
private val WidgetPanel = Color(0xE60B1220)
private val WidgetAccent = Color(0xFF818CF8)

/**
 * Full-screen 3D viewer. Rendered directly in the host window (not a `Dialog`): SceneView draws
 * through a `SurfaceView`, and a `SurfaceView` inside a separate Dialog window can fail to get a
 * valid rendering surface, spinning Filament's native render thread and stalling the main thread
 * until the system kills the app for an ANR. The caller is responsible for drawing this above
 * the rest of the screen (e.g. by placing it after the toolbar in composition order).
 */
@Composable
fun ThreeDModelWidget(
    widget: PlacedThreeDWidget,
    onClose: () -> Unit,
    onSnapshot: (Bitmap) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070B14))) {
        Column(Modifier.fillMaxSize()) {
            WidgetHeader(
                widget = widget,
                onClose = onClose
            )
            WidgetViewport(
                widget = widget,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                onSnapshot = onSnapshot
            )
        }
    }
}

@Composable
private fun WidgetHeader(
    widget: PlacedThreeDWidget,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A))
            .statusBarsPadding()
            .height(44.dp)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(WidgetAccent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.ViewInAr,
                contentDescription = null,
                tint = WidgetAccent,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                widget.title,
                color = WidgetInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Interactive 3D",
                color = WidgetMuted,
                fontSize = 9.5.sp
            )
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Close 3D widget",
                tint = WidgetMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Default camera framing: ~32° yaw, ~16° pitch, 2.35 units from the centered model. */
private val DefaultCameraHome = Position(1.197f, 0.648f, 1.916f)
private val OriginPosition = Position(0f, 0f, 0f)

@Composable
private fun WidgetViewport(
    widget: PlacedThreeDWidget,
    modifier: Modifier = Modifier,
    onSnapshot: (Bitmap) -> Unit
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    // Built with a plain `remember` (not `rememberCameraNode`) so disposal can be wrapped in
    // `runCatching`: this SceneView version's `CameraNode.destroy()` reads the camera component
    // back off the engine and throws a NullPointerException when it has already been detached
    // (e.g. during Activity teardown), which would otherwise crash the whole app on close.
    val cameraNode = remember(engine) { SceneView.createCameraNode(engine) }
    DisposableEffect(cameraNode) {
        onDispose { runCatching { cameraNode.destroy() } }
    }
    // SceneView's default `environment` (unset here, so the composable's own default applies)
    // loads a bundled neutral IBL for ambient light, and the default main light + camera
    // exposure are calibrated against each other out of the box. Overriding any one of the
    // three without the others is what previously left every surface not facing the single
    // default light fully black.
    val cameraManipulator = rememberCameraManipulator {
        Manipulator.Builder()
            .orbitHomePosition(DefaultCameraHome.x, DefaultCameraHome.y, DefaultCameraHome.z)
            .targetPosition(OriginPosition.x, OriginPosition.y, OriginPosition.z)
            .orbitSpeed(0.005f, 0.005f)
            .zoomSpeed(0.05f)
            .build(Manipulator.Mode.ORBIT)
    }

    val scope = rememberCoroutineScope()
    var sceneView by remember { mutableStateOf<SceneView?>(null) }
    var modelNode by remember(widget.modelId) { mutableStateOf<ModelNode?>(null) }
    var loadError by remember(widget.modelId) { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedPart by remember(widget.modelId) { mutableStateOf<ThreeDModelPart?>(null) }
    var hotspotsVisible by remember { mutableStateOf(true) }
    var capturing by remember { mutableStateOf(false) }
    var currentAnimation by remember(widget.modelId) {
        mutableStateOf(widget.defaultAnimation ?: widget.supportedAnimations.firstOrNull())
    }
    var animationPlaying by remember(widget.modelId) { mutableStateOf(false) }
    var animationElapsedNanos by remember(widget.modelId) { mutableLongStateOf(0L) }
    var animationFrame by remember(widget.modelId) { mutableIntStateOf(0) }

    val onGestureListener = rememberOnGestureListener(
        onSingleTapUp = { _, node ->
            val name = node?.name
            selectedPart = when {
                name == null -> null
                else -> widget.parts.firstOrNull { it.nodeName.equals(name, ignoreCase = true) }
                    ?: widget.parts.firstOrNull {
                        name.startsWith(it.nodeName, ignoreCase = true) ||
                            it.nodeName.startsWith(name, ignoreCase = true)
                    }
            }
        }
    )

    // Force hotspot projections to update while a Filament animation is playing. The tick only
    // runs during playback, so the idle widget does not recompose every frame.
    LaunchedEffect(animationPlaying) {
        while (animationPlaying) {
            withFrameMillis { animationFrame++ }
        }
    }

    LaunchedEffect(widget.localGlbPath, reloadKey, modelLoader) {
        modelNode = null
        loadError = null
        selectedPart = null
        animationPlaying = false
        animationElapsedNanos = 0L
        val isRemote = widget.localGlbPath.contains("://")
        if (!isRemote && !File(widget.localGlbPath).exists()) {
            loadError = "This model's file is missing on this device. Close this viewer and " +
                "add it again from the 3D Library."
            return@LaunchedEffect
        }
        val location = if (isRemote) widget.localGlbPath else "file://" + File(widget.localGlbPath).absolutePath
        runCatching {
            // createModelInstance() (sync) always reads through AssetManager and ignores the
            // file:// scheme, so it fails on any on-disk path; loadModelInstance() (suspend)
            // resolves file:// (and http/https, android.resource://) correctly via FileLoader.
            val instance = modelLoader.loadModelInstance(location)
                ?: error("Could not read this model's GLB data")
            ModelNode(
                modelInstance = instance,
                autoAnimate = false,
                scaleToUnits = 1f,
                centerOrigin = Position(0f, 0f, 0f)
            ).also { node ->
                node.name = widget.title
                modelNode = node
            }
        }.onFailure { error ->
            loadError = error.message ?: "Could not load this model"
        }
    }

    fun stopCurrentAnimation() {
        val node = modelNode ?: return
        val name = currentAnimation ?: return
        val index = node.animator.getAnimationIndex(name) ?: return
        val playing = node.playingAnimations[index]
        if (playing != null) {
            animationElapsedNanos = System.nanoTime() - playing.startTime
        }
        node.stopAnimation(index)
        animationPlaying = false
    }

    fun startCurrentAnimation() {
        val node = modelNode ?: return
        val name = currentAnimation ?: return
        val index = node.animator.getAnimationIndex(name) ?: return
        if (index < 0) return
        val start = System.nanoTime() - animationElapsedNanos.coerceAtLeast(0L)
        node.playingAnimations[index] =
            ModelNode.PlayingAnimation(startTime = start, loop = true)
        animationPlaying = true
    }

    fun selectAnimation(name: String) {
        if (name == currentAnimation) return
        stopCurrentAnimation()
        currentAnimation = name
        animationElapsedNanos = 0L
    }

    fun capture() {
        val sv = sceneView ?: return
        if (capturing || sv.width <= 0 || sv.height <= 0) return
        capturing = true
        scope.launch {
            val bitmap = captureSceneView(sv)
            capturing = false
            if (bitmap != null) onSnapshot(bitmap)
        }
    }

    Box(
        modifier = modifier.onSizeChanged { viewportSize = it }
    ) {
        Scene(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            cameraNode = cameraNode,
            cameraManipulator = cameraManipulator,
            childNodes = listOfNotNull(modelNode),
            onGestureListener = onGestureListener,
            onViewCreated = {
                sceneView = this
            }
        )

        // Reading animationFrame keeps + markers locked to animated parts while playing.
        if (hotspotsVisible && animationFrame >= 0 && modelNode != null && cameraNode.viewport != null) {
            val node = modelNode
            val hotspotScaleX = node?.scale?.x ?: 1f
            val hotspotScaleY = node?.scale?.y ?: 1f
            val hotspotScaleZ = node?.scale?.z ?: 1f
            val rootPosition = node?.position ?: Position(0f, 0f, 0f)
            widget.parts.filter { it.hotspotEnabled }.forEach { part ->
                val world = node?.renderableNodes
                    ?.firstOrNull { it.name.equals(part.nodeName, ignoreCase = true) }
                    ?.worldPosition
                    ?: part.hotspotWorldPosition(
                        scaleX = hotspotScaleX,
                        scaleY = hotspotScaleY,
                        scaleZ = hotspotScaleZ,
                        root = rootPosition
                    )
                if (world != null && isInFrontOfCamera(world, cameraNode)) {
                    val projected = cameraNode.worldToScreenPoint(Vector3(world.x, world.y, world.z))
                    if (projected.x in -40f..(viewportSize.width + 40f) &&
                        projected.y in -40f..(viewportSize.height + 40f)
                    ) {
                        HotspotButton(
                            selected = selectedPart?.partId == part.partId,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        projected.x.roundToInt() - 14.dp.roundToPx(),
                                        projected.y.roundToInt() - 14.dp.roundToPx()
                                    )
                                },
                            onClick = { selectedPart = part }
                        )
                    }
                }
            }
        }

        if (loadError == null && modelNode == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = WidgetAccent, strokeWidth = 2.5.dp)
                Spacer(Modifier.height(10.dp))
                Text("Loading ${widget.title}…", color = WidgetMuted, fontSize = 11.sp)
            }
        }

        if (loadError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    loadError ?: "Could not load model",
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    maxLines = 3
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF1E293B))
                        .clickable { reloadKey++ }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        tint = WidgetInk,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Retry", color = WidgetInk, fontSize = 11.sp)
                }
            }
        }

        if (selectedPart != null) {
            PartCallout(
                part = selectedPart!!,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 10.dp, end = 110.dp),
                onClear = { selectedPart = null }
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x990B1220))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.ViewInAr,
                contentDescription = null,
                tint = WidgetAccent,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                if (selectedPart == null) "Tap a part or +" else selectedPart!!.label,
                color = WidgetMuted,
                fontSize = 9.5.sp,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WidgetIconButton(
                icon = if (hotspotsVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                description = if (hotspotsVisible) "Hide hotspots" else "Show hotspots",
                onClick = {
                    hotspotsVisible = !hotspotsVisible
                    if (!hotspotsVisible) selectedPart = null
                }
            )
            WidgetIconButton(
                icon = Icons.Default.PhotoCamera,
                description = "Snapshot 3D view to canvas",
                onClick = { capture() },
                enabled = modelNode != null && !capturing
            )
        }

        if (widget.supportsAnimation && widget.supportedAnimations.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 10.dp, end = 44.dp, top = 10.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(WidgetPanel)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (animationPlaying) stopCurrentAnimation() else startCurrentAnimation()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        if (animationPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (animationPlaying) "Pause animation" else "Play animation",
                        tint = WidgetInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .widthIn(max = 240.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    widget.supportedAnimations.forEach { name ->
                        val active = currentAnimation == name
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (active) WidgetAccent.copy(alpha = 0.25f)
                                    else Color.Transparent
                                )
                                .clickable { selectAnimation(name) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                name,
                                color = if (active) Color(0xFFC7D2FE) else WidgetMuted,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } else if (modelNode != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 10.dp, end = 44.dp, top = 10.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WidgetPanel)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Text("Inspect · rotate · pinch to zoom", color = WidgetMuted, fontSize = 9.5.sp)
            }
        }
    }
}

@Composable
private fun PartCallout(
    part: ThreeDModelPart,
    modifier: Modifier = Modifier,
    onClear: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xEE0B1220),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color(0xFF6366F1).copy(alpha = 0.45f)
        ),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 11.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF818CF8))
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    part.label,
                    color = WidgetInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    part.description,
                    color = Color(0xFFCBD5E1),
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Clear selection",
                    tint = WidgetMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun HotspotButton(
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFFF59E0B) else Color(0xEE6366F1))
            .border(2.dp, Color.White.copy(alpha = if (selected) 0.95f else 0.65f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "+",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun WidgetIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(0xAA0B1220))
            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (enabled) WidgetMuted else WidgetMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun ThreeDModelPart.hotspotWorldPosition(
    scaleX: Float,
    scaleY: Float,
    scaleZ: Float,
    root: Position
): Position? {
    val offset = hotspotOffset ?: return null
    return Position(
        root.x + offset.x * scaleX,
        root.y + offset.y * scaleY,
        root.z + offset.z * scaleZ
    )
}

/** True when `point` is on the camera's forward side of the model it orbits (origin-centered). */
private fun isInFrontOfCamera(point: Position, cameraNode: CameraNode): Boolean {
    val cameraPosition = cameraNode.worldPosition
    val forwardX = -cameraPosition.x
    val forwardY = -cameraPosition.y
    val forwardZ = -cameraPosition.z
    val toPointX = point.x - cameraPosition.x
    val toPointY = point.y - cameraPosition.y
    val toPointZ = point.z - cameraPosition.z
    val dot = forwardX * toPointX + forwardY * toPointY + forwardZ * toPointZ
    return dot > 0.02f
}

private suspend fun captureSceneView(sceneView: SceneView): Bitmap? {
    repeat(3) { attempt ->
        val width = sceneView.width
        val height = sceneView.height
        if (width <= 0 || height <= 0) return null
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val result = suspendCancellableCoroutine<Int> { continuation ->
            try {
                PixelCopy.request(
                    sceneView,
                    bitmap,
                    { copyResult -> continuation.resume(copyResult) },
                    Handler(Looper.getMainLooper())
                )
            } catch (_: Exception) {
                continuation.resume(PixelCopy.ERROR_UNKNOWN)
            }
        }
        if (result == PixelCopy.SUCCESS) return bitmap
        bitmap.recycle()
        if (attempt < 2) delay(90)
    }
    return null
}
