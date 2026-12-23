package com.avitrisphare.whiteboard.presentation.live

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.avitrisphare.whiteboard.data.remote.UsageQuotaKind
import com.avitrisphare.whiteboard.presentation.common.UsageQuotaBlockedPanel
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack

@Composable
fun LiveClassPanel(
    onClose: () -> Unit,
    viewModel: LiveClassViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val cameraTrack by viewModel.cameraTrack.collectAsState()
    val context = LocalContext.current
    val isDark = true

    LaunchedEffect(Unit) {
        viewModel.refreshUsageWallet()
    }
    var pollQuestion by remember { mutableStateOf("Ready to move on?") }
    var chatText by remember { mutableStateOf("") }
    var chatBlock by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        viewModel.startClass(
            cameraGranted = granted[Manifest.permission.CAMERA] == true,
            micGranted = granted[Manifest.permission.RECORD_AUDIO] == true
        )
    }
    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            viewModel.publishScreen(data)
        }
    }

    Popup(
        alignment = androidx.compose.ui.Alignment.TopEnd,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            modifier = Modifier
                .padding(12.dp)
                .width(340.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF2161B22),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (state.active) "Live class" else "Start live class",
                        color = Color.White,
                        fontSize = 18.sp
                    )
                    TextButton(onClick = onClose) { Text("Close") }
                }
                if (state.usageWallet?.webrtcBlocked == true && !state.active) {
                    UsageQuotaBlockedPanel(
                        kind = UsageQuotaKind.WEBRTC,
                        wallet = state.usageWallet,
                        isDark = isDark,
                        onRefresh = { viewModel.refreshUsageWallet() },
                        onDismiss = onClose,
                    )
                } else {
                state.notice?.let { Text(it, color = Color(0xFF86EFAC), fontSize = 13.sp) }
                state.error?.let { Text(it, color = Color(0xFFFCA5A5), fontSize = 13.sp) }
                chatBlock?.let { Text(it, color = Color(0xFFFCA5A5), fontSize = 13.sp) }
                if (!state.active) {
                    Text(
                        "Hosts the class on this board. Students join from the student app and see the board, camera, and microphone.",
                        color = Color(0xFFCBD5E1),
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = {
                            val needed = mutableListOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                            if (Build.VERSION.SDK_INT >= 31) needed.add(Manifest.permission.BLUETOOTH_CONNECT)
                            if (Build.VERSION.SDK_INT >= 33) needed.add(Manifest.permission.POST_NOTIFICATIONS)
                            permissionLauncher.launch(needed.toTypedArray())
                        },
                        enabled = !state.busy && state.usageWallet?.webrtcBlocked != true,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (state.busy) "Starting" else "Start live class") }
                } else {
                    Text(
                        "${state.room.visibleStudents.size}/${state.seatCap} students · ${state.identity ?: "panel"}",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                    if (state.room.overCap) {
                        Text("Only the first ${state.seatCap} seats are shown.", color = Color(0xFFFDE68A), fontSize = 12.sp)
                    }
                    CameraPreview(cameraTrack, viewModel)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = viewModel::toggleMic) { Text(if (state.micOn) "Mute" else "Mic") }
                        OutlinedButton(onClick = viewModel::toggleCamera) { Text(if (state.cameraOn) "Camera off" else "Camera") }
                        OutlinedButton(onClick = viewModel::flipCamera) { Text(if (state.cameraFront) "Front" else "Back") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            if (state.screenOn) {
                                viewModel.stopScreen()
                            } else {
                                val manager = context.getSystemService(MediaProjectionManager::class.java)
                                projectionLauncher.launch(manager.createScreenCaptureIntent())
                            }
                        }) { Text(if (state.screenOn) "Stop share" else "Share board") }
                        OutlinedButton(onClick = viewModel::toggleBluetoothMic) {
                            Text(if (state.bluetoothMic) "Panel mic" else "Bluetooth")
                        }
                    }
                    Text("Raise hand", color = Color.White, fontSize = 14.sp)
                    state.room.visibleStudents.filter { it.handRaised }.forEach { student ->
                        Text("${student.handPosition ?: "•"} ${student.name}", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { viewModel.callHand(student.studentId) }) { Text("Call") }
                            TextButton(onClick = { viewModel.allowMic(student.studentId) }) { Text("Allow mic") }
                            TextButton(onClick = { viewModel.mute(student.studentId) }) { Text("Mute") }
                            TextButton(onClick = { viewModel.dismissHand(student.studentId) }) { Text("Lower") }
                        }
                    }
                    if (state.room.visibleStudents.none { it.handRaised }) {
                        Text("No hands raised.", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                    Text("Connected", color = Color.White, fontSize = 14.sp)
                    state.room.visibleStudents.forEach { student ->
                        val voice = if (student.canSpeak && !student.isMuted) "mic on" else "listening"
                        Text("${student.name} · $voice", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    }
                    Text("Poll", color = Color.White, fontSize = 14.sp)
                    val poll = state.room.poll
                    if (poll != null) {
                        Text(poll.question, color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        poll.options.forEach { option ->
                            Text("${option.text} · ${option.votes}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        }
                        if (poll.isOpen) TextButton(onClick = viewModel::closePoll) { Text("Close poll") }
                    } else {
                        androidx.compose.material3.OutlinedTextField(
                            value = pollQuestion,
                            onValueChange = { pollQuestion = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Question") }
                        )
                        TextButton(onClick = {
                            viewModel.createPoll(pollQuestion, listOf("Yes", "No", "Not yet"))
                        }) { Text("Ask Yes / No / Not yet") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = viewModel::pickStudent) { Text("Pick student") }
                        OutlinedButton(onClick = { viewModel.setReactionsEnabled(!state.reactionsEnabled) }) {
                            Text(if (state.reactionsEnabled) "Reactions on" else "Reactions off")
                        }
                    }
                    state.pickedName?.let { Text("Picked $it", color = Color(0xFFFDE68A), fontSize = 13.sp) }
                    state.reactions.forEach { Text(it, color = Color(0xFFCBD5E1), fontSize = 12.sp) }
                    Text("Boards", color = Color.White, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            if (state.boardsOpen) viewModel.closeStudentBoards() else viewModel.openStudentBoards()
                        }) { Text(if (state.boardsOpen) "Close boards" else "Student boards") }
                        OutlinedButton(onClick = {
                            if (state.collabOpen) viewModel.closeCollab() else viewModel.openCollab()
                        }) { Text(if (state.collabOpen) "Close canvas" else "Collab canvas") }
                    }
                    state.boardNames.forEach { (id, name) ->
                        TextButton(onClick = { viewModel.broadcastBoard(id) }) {
                            Text(if (state.broadcastStudentId == id) "Showing $name" else "Broadcast $name")
                        }
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = chatText,
                        onValueChange = { chatText = it; chatBlock = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Chat") }
                    )
                    TextButton(onClick = {
                        val text = chatText.trim()
                        if (text.isEmpty()) return@TextButton
                        chatText = ""
                        viewModel.sendChat(text) { reason ->
                            chatBlock = reason
                            chatText = text
                        }
                    }) { Text("Send") }
                    state.room.chat.takeLast(6).forEach { line ->
                        Text("${line.name}: ${line.text}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    }
                    Button(
                        onClick = viewModel::endClass,
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                    ) { Text("End live class") }
                }
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(track: VideoTrack?, viewModel: LiveClassViewModel) {
    if (track == null) return
    var renderer by remember { mutableStateOf<TextureViewRenderer?>(null) }
    AndroidView(
        factory = { ctx ->
            TextureViewRenderer(ctx).also {
                viewModel.preparePreview(it)
                renderer = it
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(Color.Black),
        update = { view ->
            track.addRenderer(view)
        }
    )
    DisposableEffect(track) {
        onDispose {
            renderer?.let { view ->
                try {
                    track.removeRenderer(view)
                } catch (_: Exception) {
                    // The track may already be released.
                }
                view.release()
            }
        }
    }
}
