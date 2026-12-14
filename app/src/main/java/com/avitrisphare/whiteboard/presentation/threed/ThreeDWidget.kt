package com.avitrisphare.whiteboard.presentation.threed

import android.graphics.Bitmap
import android.view.PixelCopy
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.domain.model.ThreeDModelPart
import io.github.sceneview.Scene
import io.github.sceneview.SceneView
import io.github.sceneview.collision.Vector3
import io.github.sceneview.math.Position
import io.github.sceneview.model.getAnimationIndex
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCamera
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberIndirectLight
import io.github.sceneview.rememberMainLight
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberRenderer
import io.github.sceneview.rememberScene
import io.github.sceneview.rememberSkybox
import io.github.sceneview.rememberView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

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
    // No background here: SceneView draws through a SurfaceView, which Android composites
    // *behind* this window's own content (a "hole punch") so it can show through. An opaque
    // background painted over that area here would just paint over the hole and hide the
    // rendered model, whether or not Filament is actually drawing into it.
    Box(modifier = Modifier.fillMaxSize()) {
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
            .height(44.dp)
            .background(Color(0xFF0F172A))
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

@Composable
private fun WidgetViewport(
    widget: PlacedThreeDWidget,
    modifier: Modifier = Modifier,
    onSnapshot: (Bitmap) -> Unit
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val scene = rememberScene(engine)
    val view = rememberView(engine)
    val renderer = rememberRenderer(engine)
    val camera = rememberCamera(engine)
    val mainLight = rememberMainLight(engine)
    val indirectLight = rememberIndirectLight(engine)
    val skybox = rememberSkybox(engine)

    val orbit = remember { OrbitCameraState() }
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

    // Force hotspot projections to update while a Filament animation is playing. The tick only
    // runs during playback, so the idle widget does not recompose every frame.
    LaunchedEffect(animationPlaying) {
        while (animationPlaying) {
            withFrameMillis { animationFrame++ }
        }
    }

    fun applyOrbit() {
        if (camera.viewSize != null) orbit.applyTo(camera)
    }

    LaunchedEffect(camera) {
        // SceneView's default camera exposure (f/16, 1/125s, ISO 100) is Filament's own
        // "bright sunny day" preset, meant for AR scenes lit by a real environment. Our models
        // are lit only by the default main/indirect light, so that preset crushes every frame
        // to solid black; this is roughly an "indoor, well-lit room" exposure instead.
        camera.setExposure(4f, 1f / 60f, 400f)
        // Position the orbit camera immediately; viewSize is only needed for projection.
        orbit.applyTo(camera)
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
        modifier = modifier
            // Opaque only while there is nothing to show through the SurfaceView's hole yet
            // (loading/error placeholder); transparent once a model is actually on screen, so
            // the hole stays punched through to Filament's rendered frame instead of covering it.
            .then(if (modelNode == null) Modifier.background(Color(0xFF070B14)) else Modifier)
            .onSizeChanged { viewportSize = it }
    ) {
        Scene(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materialLoader,
            scene = scene,
            view = view,
            renderer = renderer,
            camera = camera,
            mainLight = mainLight,
            indirectLight = indirectLight,
            skybox = skybox,
            childNodes = listOfNotNull(modelNode),
            onCreate = { sv ->
                sceneView = sv
                sv.setOnTouchListener { _, _ -> true }
            }
        )

        // Transparent gesture surface above the SceneView: rotate (1 finger), pan (2 fingers) and
        // pinch-to-zoom, while keeping every event away from the whiteboard canvas.
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(widget.modelId) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var moved = 0f
                        var lastCentroid = down.position
                        var lastDistance = 0f
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            pressed.forEach { it.consume() }
                            if (pressed.size == 1) {
                                val change = pressed.first()
                                val delta = change.position - change.previousPosition
                                moved += delta.getDistance()
                                orbit.yawDeg -= delta.x * 0.32f
                                orbit.pitchDeg =
                                    (orbit.pitchDeg + delta.y * 0.32f).coerceIn(-82f, 82f)
                                applyOrbit()
                                lastDistance = 0f
                            } else {
                                val centroid = pressed.fold(androidx.compose.ui.geometry.Offset.Zero) { acc, change ->
                                    acc + change.position
                                } / pressed.size.toFloat()
                                val distance = (pressed[0].position - pressed[1].position)
                                    .getDistance()
                                moved += 8f
                                if (lastDistance > 1f && distance > 1f) {
                                    val centroidDelta = centroid - lastCentroid
                                    if (centroidDelta.getDistance() > 0.5f && viewportSize.height > 0) {
                                        orbit.pan(centroidDelta.x, centroidDelta.y, viewportSize.height)
                                    }
                                    orbit.zoom(distance / lastDistance)
                                    applyOrbit()
                                }
                                lastCentroid = centroid
                                lastDistance = distance
                            }
                        }
                        if (moved < 9f) {
                            pickPart(
                                sceneView = sceneView,
                                modelNode = modelNode,
                                parts = widget.parts,
                                x = down.position.x,
                                y = down.position.y
                            ) { part -> selectedPart = part }
                        }
                    }
                }
        )

        // Reading animationFrame keeps + markers locked to animated parts while playing.
        if (hotspotsVisible && animationFrame >= 0 && modelNode != null && camera.viewSize != null) {
            val hotspotScaleX = modelNode?.rootNode?.scale?.x ?: 1f
            val hotspotScaleY = modelNode?.rootNode?.scale?.y ?: 1f
            val hotspotScaleZ = modelNode?.rootNode?.scale?.z ?: 1f
            val rootPosition = modelNode?.rootNode?.position ?: Position(0f, 0f, 0f)
            widget.parts.filter { it.hotspotEnabled }.forEach { part ->
                val world = modelNode?.renderableNodes
                    ?.firstOrNull { it.getName().equals(part.nodeName, ignoreCase = true) }
                    ?.worldPosition
                    ?: part.hotspotWorldPosition(
                        scaleX = hotspotScaleX,
                        scaleY = hotspotScaleY,
                        scaleZ = hotspotScaleZ,
                        root = rootPosition
                    )
                if (world != null && orbit.isInFront(world, camera)) {
                    val projected = camera.worldToScreenPoint(Vector3(world.x, world.y, world.z))
                    if (projected.x in -40f..(viewportSize.width + 40f) &&
                        projected.y in -40f..(viewportSize.height + 40f)
                    ) {
                        HotspotButton(
                            selected = selectedPart?.partId == part.partId,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        projected.x.roundToInt() - with(density) { 14.dp.roundToPx() },
                                        projected.y.roundToInt() - with(density) { 14.dp.roundToPx() }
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

private fun pickPart(
    sceneView: SceneView?,
    modelNode: ModelNode?,
    parts: List<ThreeDModelPart>,
    x: Float,
    y: Float,
    onPicked: (ThreeDModelPart?) -> Unit
) {
    val sv = sceneView ?: return
    val node = modelNode ?: return
    if (sv.width <= 0 || sv.height <= 0) return
    val invertedY = sv.height - 1 - y.roundToInt()
    val pickX = x.roundToInt().coerceIn(0, sv.width - 1)
    val pickY = invertedY.coerceIn(0, sv.height - 1)
    runCatching {
        sv.view.pick(pickX, pickY, Handler(Looper.getMainLooper())) { result ->
            val renderable = node.renderableNodes.firstOrNull { it.entity == result.renderable }
            val name = renderable?.getName()
            val part = when {
                name == null -> null
                else -> parts.firstOrNull { it.nodeName.equals(name, ignoreCase = true) }
                    ?: parts.firstOrNull {
                        name.startsWith(it.nodeName, ignoreCase = true) ||
                            it.nodeName.startsWith(name, ignoreCase = true)
                    }
            }
            onPicked(part)
        }
    }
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

private class OrbitCameraState {
    var yawDeg by mutableFloatStateOf(32f)
    var pitchDeg by mutableFloatStateOf(16f)
    var distance by mutableFloatStateOf(2.35f)
    var targetX by mutableFloatStateOf(0f)
    var targetY by mutableFloatStateOf(0f)
    var targetZ by mutableFloatStateOf(0f)

    fun applyTo(camera: CameraNode) {
        val yaw = yawDeg * PI.toFloat() / 180f
        val pitch = pitchDeg * PI.toFloat() / 180f
        val cosPitch = cos(pitch)
        val x = targetX + distance * sin(yaw) * cosPitch
        val y = targetY + distance * sin(pitch)
        val z = targetZ + distance * cos(yaw) * cosPitch
        camera.position = Position(x, y, z)
        camera.lookAt(Position(targetX, targetY, targetZ))
    }

    fun pan(dx: Float, dy: Float, viewportHeightPx: Int) {
        if (viewportHeightPx <= 0) return
        val yaw = yawDeg * PI.toFloat() / 180f
        val pitch = pitchDeg * PI.toFloat() / 180f
        val factor = distance * 1.25f / viewportHeightPx
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)
        val upX = -sin(yaw) * sin(pitch)
        val upY = cos(pitch)
        val upZ = -cos(yaw) * sin(pitch)
        targetX -= rightX * dx * factor
        targetZ -= rightZ * dx * factor
        targetX += upX * dy * factor
        targetY += upY * dy * factor
        targetZ += upZ * dy * factor
    }

    fun zoom(scaleFactor: Float) {
        if (scaleFactor <= 0f) return
        distance = (distance / scaleFactor).coerceIn(0.9f, 7.0f)
    }

    fun isInFront(point: Position, camera: CameraNode): Boolean {
        val cameraPosition = camera.worldPosition
        val forwardX = targetX - cameraPosition.x
        val forwardY = targetY - cameraPosition.y
        val forwardZ = targetZ - cameraPosition.z
        val toPointX = point.x - cameraPosition.x
        val toPointY = point.y - cameraPosition.y
        val toPointZ = point.z - cameraPosition.z
        val dot = forwardX * toPointX + forwardY * toPointY + forwardZ * toPointZ
        return dot > 0.02f
    }
}
