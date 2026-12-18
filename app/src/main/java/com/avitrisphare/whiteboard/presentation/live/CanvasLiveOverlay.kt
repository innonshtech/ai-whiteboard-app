package com.avitrisphare.whiteboard.presentation.live

import android.app.Activity
import android.content.Context
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.delay

/**
 * Screen 4 floating live-class overlay rendered on top of the interactive whiteboard canvas
 * while a live WebRTC class session is active:
 * - Top-left: "Annotating Live Camera Layer" toggle + translucent 85% live camera preview
 * - Top-right: Floating Live Class Mini-Dock with live timer, student count, mini preview,
 *   raised-hand alert, quick Mic/Camera/Share Board/Stage controls, and End Class confirm
 * - Bottom-right: Non-intrusive raised-hand toast ("Allow Mic" / "Dismiss")
 */
@Composable
fun CanvasLiveOverlay(
    classroomName: String,
    subjectName: String,
    onExpandStage: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LiveClassViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    if (!state.active) return

    val cameraTrack by viewModel.cameraTrack.collectAsState()
    val context = LocalContext.current
    val projectionMgr = remember(context) {
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }
    val screenLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            viewModel.publishScreen(result.data!!)
        }
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.active, state.startedAtMs) {
        while (state.active) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedSec = state.startedAtMs?.let { ((nowMs - it) / 1000L).coerceAtLeast(0L) } ?: 0L
    val timerText = formatDuration(elapsedSec)

    var showEndConfirm by remember { mutableStateOf(false) }
    var dismissedHandIds by remember { mutableStateOf(emptySet<String>()) }

    val mirrorPreview = state.cameraFront && state.mirrorFrontPreview
    val boardLabel = listOf(classroomName, subjectName)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
        .ifBlank { "Whiteboard" } + " Board"

    val handsQueue = remember(state.room.students) {
        state.room.students
            .filter { it.handRaised }
            .sortedBy { it.handPosition ?: Int.MAX_VALUE }
    }
    val topHand = handsQueue.firstOrNull { it.studentId !in dismissedHandIds }

    Box(modifier = modifier.fillMaxSize()) {
        // Top-left: Annotating Live Camera Layer pill + translucent 85% camera overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 72.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (state.annotateLiveCamera) Color(0xFFFFF7ED) else Color(0xFFFFFFFF),
                    border = BorderStroke(
                        1.dp,
                        if (state.annotateLiveCamera) Color(0xFFFDBA74) else Color(0xFFE2E8F0)
                    ),
                    shadowElevation = 4.dp,
                    modifier = Modifier.clickable {
                        viewModel.setAnnotateLiveCamera(!state.annotateLiveCamera)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = if (state.annotateLiveCamera) Color(0xFFBA4A00) else Color(0xFF64748B),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (state.annotateLiveCamera) {
                                "Annotating Live Camera Layer"
                            } else {
                                "Live Camera Layer"
                            },
                            color = if (state.annotateLiveCamera) Color(0xFFBA4A00) else Color(0xFF0F172A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFFFFFF),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = boardLabel,
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (state.annotateLiveCamera) {
                Surface(
                    modifier = Modifier
                        .width(220.dp)
                        .height(132.dp)
                        .alpha(0.85f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0F172A),
                    border = BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
                    shadowElevation = 8.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val track = cameraTrack
                        if (state.cameraOn && track != null) {
                            LiveKitVideoSurface(
                                track = track,
                                mirror = mirrorPreview,
                                preparePreview = viewModel::preparePreview,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "Camera Off",
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC0F172A),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "Live Cam Overlay · 85%",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Top-right: Floating Live Class Mini-Dock
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 16.dp)
                .width(260.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFFFFFF),
            border = BorderStroke(2.dp, Color(0xFFF26A1B)),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header: LIVE · MM:SS | N/40 | Expand Stage
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626))
                        )
                        Text(
                            text = "LIVE · $timerText",
                            color = Color(0xFFB91C1C),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "${state.room.students.size}/${state.seatCap}",
                        color = Color(0xFF0F172A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onExpandStage)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Expand Stage",
                            color = Color(0xFF475569),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "Expand Stage",
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                // 16:9 Live Preview or Screen Share status
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A))
                        .clickable(onClick = onExpandStage),
                    contentAlignment = Alignment.Center
                ) {
                    val track = cameraTrack
                    if (state.cameraOn && track != null) {
                        LiveKitVideoSurface(
                            track = track,
                            mirror = mirrorPreview,
                            preparePreview = viewModel::preparePreview,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = if (state.screenOn) "Sharing Whiteboard" else "Camera Off",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (state.screenOn) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC0F172A),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = "Board Live",
                                color = Color(0xFFFDBA74),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Raised Hands pill (visible when >= 1 hand raised)
                if (handsQueue.isNotEmpty()) {
                    val count = handsQueue.size
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFEF3C7),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onExpandStage)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PanTool,
                                    contentDescription = null,
                                    tint = Color(0xFFA75B05),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (count == 1) "1 Hand Raised" else "$count Hands Raised",
                                    color = Color(0xFFA75B05),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF26A1B))
                            )
                        }
                    }
                }

                // Quick actions row: Mic, Camera, Share Board, Expand Console, End Class
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniDockActionButton(
                        icon = if (state.micOn) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = if (state.micOn) "Mute Mic" else "Unmute Mic",
                        bg = if (state.micOn) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                        tint = if (state.micOn) Color(0xFF11803A) else Color(0xFFB91C1C),
                        onClick = viewModel::toggleMic
                    )
                    MiniDockActionButton(
                        icon = if (state.cameraOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                        contentDescription = if (state.cameraOn) "Turn Camera Off" else "Turn Camera On",
                        bg = if (state.cameraOn) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                        tint = if (state.cameraOn) Color(0xFF11803A) else Color(0xFFB91C1C),
                        onClick = viewModel::toggleCamera
                    )
                    MiniDockActionButton(
                        icon = if (state.screenOn) Icons.Default.ScreenShare else Icons.Default.StopScreenShare,
                        contentDescription = if (state.screenOn) "Stop Sharing Board" else "Share Board",
                        bg = if (state.screenOn) Color(0xFFF26A1B) else Color(0xFFF1F5F9),
                        tint = if (state.screenOn) Color.White else Color(0xFF475569),
                        onClick = {
                            if (state.screenOn) {
                                viewModel.stopScreen()
                            } else {
                                screenLauncher.launch(projectionMgr.createScreenCaptureIntent())
                            }
                        }
                    )
                    MiniDockActionButton(
                        icon = Icons.Default.People,
                        contentDescription = "Open Class Console",
                        bg = Color(0xFFF4EEFF),
                        tint = Color(0xFF2E2466),
                        onClick = onExpandStage
                    )
                    MiniDockActionButton(
                        icon = Icons.Default.CallEnd,
                        contentDescription = "End Class",
                        bg = Color(0xFFDC2626),
                        tint = Color.White,
                        onClick = { showEndConfirm = true }
                    )
                }
            }
        }

        // Bottom-right: Non-intrusive raised-hand toast
        if (topHand != null) {
            val studentName = topHand.name.ifBlank { "Student" }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 18.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFFFFFF),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFF7ED)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PanTool,
                            contentDescription = null,
                            tint = Color(0xFFF26A1B),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Column(modifier = Modifier.width(128.dp)) {
                        Text(
                            text = "$studentName raised hand",
                            color = Color(0xFF0F172A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${classroomName.ifBlank { "Live Class" }} · just now",
                            color = Color(0xFF64748B),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.allowMic(topHand.studentId)
                            dismissedHandIds = dismissedHandIds + topHand.studentId
                        },
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF26A1B),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "Allow Mic",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(
                        onClick = {
                            dismissedHandIds = dismissedHandIds + topHand.studentId
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss hand toast",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text("End Live Class?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Ending this live class will disconnect all connected students (${state.room.students.size}/${state.seatCap}) and close the whiteboard stream."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndConfirm = false
                        viewModel.endClass()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    )
                ) {
                    Text("End Class", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MiniDockActionButton(
    icon: ImageVector,
    contentDescription: String,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
