package com.avitrisphare.whiteboard.presentation.live

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.avitrisphare.whiteboard.BuildConfig
import com.avitrisphare.whiteboard.data.live.LiveClassForegroundService
import com.avitrisphare.whiteboard.data.live.LiveClassSockets
import com.avitrisphare.whiteboard.data.live.LiveKitRoomPublisher
import com.avitrisphare.whiteboard.data.remote.ActiveLiveSessionInfo
import com.avitrisphare.whiteboard.data.remote.LiveClassApi
import com.avitrisphare.whiteboard.data.remote.LiveClassCallException
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.SchoolUsageWallet
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.domain.live.LIVE_CLASS_SEAT_CAP
import com.avitrisphare.whiteboard.domain.live.LiveRoomSnapshot
import com.avitrisphare.whiteboard.domain.live.mergeSession
import com.avitrisphare.whiteboard.domain.live.parseSessionSnapshot
import com.avitrisphare.whiteboard.domain.safety.features.ChatSendResult
import com.avitrisphare.whiteboard.domain.safety.features.LiveClassChatService
import com.avitrisphare.whiteboard.presentation.entry.PanelSessionStore
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class LiveClassUiState(
    val active: Boolean = false,
    val busy: Boolean = false,
    val checkingActiveSession: Boolean = false,
    val sessionId: String? = null,
    val startedAtMs: Long? = null,
    val identity: String? = null,
    val error: String? = null,
    val notice: String? = null,
    val room: LiveRoomSnapshot = LiveRoomSnapshot(),
    val activeSpeakers: List<String> = emptyList(),
    val micOn: Boolean = false,
    val cameraOn: Boolean = false,
    val cameraFront: Boolean = true,
    val mirrorFrontPreview: Boolean = true,
    val screenOn: Boolean = false,
    val annotateLiveCamera: Boolean = false,
    val bluetoothMic: Boolean = false,
    val previewMicOn: Boolean = true,
    val previewCameraOn: Boolean = true,
    val cameraGranted: Boolean = false,
    val micGranted: Boolean = false,
    val bluetoothGranted: Boolean = true,
    val projectionReady: Boolean = false,
    val activeServerSession: ActiveLiveSessionInfo? = null,
    val reactionsEnabled: Boolean = true,
    val reactions: List<String> = emptyList(),
    val pickedName: String? = null,
    val boardsOpen: Boolean = false,
    val boardNames: List<Pair<String, String>> = emptyList(),
    val broadcastStudentId: String? = null,
    val collabOpen: Boolean = false,
    val seatCap: Int = LIVE_CLASS_SEAT_CAP,
    val usageWallet: SchoolUsageWallet? = null,
)

@Singleton
class LiveClassCoordinator @Inject constructor(
    @ApplicationContext context: Context,
    private val api: LiveClassApi,
    private val panelApi: PanelApi,
    private val sockets: LiveClassSockets,
    private val publisher: LiveKitRoomPublisher,
    private val chatService: LiveClassChatService
) {
    private val appContext = context.applicationContext
    private val sessionStore = PanelSessionStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ui = MutableStateFlow(LiveClassUiState())
    val state: StateFlow<LiveClassUiState> = ui.asStateFlow()
    val cameraTrack: StateFlow<VideoTrack?> = publisher.cameraTrack
    val remoteStudentVideos: StateFlow<Map<String, VideoTrack>> = publisher.remoteStudentVideoTracks

    private var accessToken: String = ""
    private var pendingProjectionData: Intent? = null

    init {
        scope.launch {
            publisher.activeSpeakerNames.collect { speakers ->
                ui.update { it.copy(activeSpeakers = speakers) }
            }
        }
    }

    fun refreshPermissions() {
        val cam = ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val mic = ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val bt = if (android.os.Build.VERSION.SDK_INT >= 31) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        ui.update {
            it.copy(
                cameraGranted = cam,
                micGranted = mic,
                bluetoothGranted = bt
            )
        }
    }

    fun checkActiveSession() {
        val snapshot = sessionStore.snapshot()
        val teacher = snapshot.teacher ?: return
        val classId = snapshot.classroomId ?: return
        if (teacher.accessToken.isBlank() || classId.isBlank()) return

        scope.launch {
            ui.update { it.copy(checkingActiveSession = true) }
            try {
                val ensured = api.ensurePanelToken(teacher.accessToken)
                if (ensured != teacher.accessToken) {
                    sessionStore.replaceCredentials(ensured, null)
                }
                accessToken = ensured
                val activeInfo = api.activeSession(ensured, classId)
                val wallet = loadUsageWallet(ensured)
                ui.update {
                    it.copy(
                        checkingActiveSession = false,
                        activeServerSession = activeInfo,
                        usageWallet = wallet,
                    )
                }
            } catch (_: Exception) {
                ui.update { it.copy(checkingActiveSession = false) }
            }
        }
    }

    fun refreshUsageWallet() {
        val teacher = sessionStore.snapshot().teacher ?: return
        if (teacher.accessToken.isBlank()) return
        scope.launch {
            val wallet = loadUsageWallet(teacher.accessToken)
            ui.update { it.copy(usageWallet = wallet) }
        }
    }

    private suspend fun loadUsageWallet(accessToken: String): SchoolUsageWallet? {
        return when (val result = panelApi.getUsageWallet(accessToken)) {
            is ApiCall.Ok -> result.value
            is ApiCall.Err -> null
        }
    }

    fun syncLobbyPreview() {
        refreshPermissions()
        val current = ui.value
        if (current.active) return
        if (current.previewCameraOn && current.cameraGranted) {
            try {
                publisher.startLocalPreview(current.cameraFront)
                ui.update { it.copy(error = null) }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message ?: "Unable to start camera preview") }
            }
        } else {
            publisher.stopLocalPreview()
        }
    }

    fun stopLobbyPreviewIfInactive() {
        if (!ui.value.active) {
            publisher.stopLocalPreview()
        }
    }

    fun setPreviewMic(enabled: Boolean) {
        ui.update { it.copy(previewMicOn = enabled) }
    }

    fun setPreviewCamera(enabled: Boolean) {
        ui.update { it.copy(previewCameraOn = enabled) }
        syncLobbyPreview()
    }

    fun flipLobbyCamera() {
        val nextFront = !ui.value.cameraFront
        ui.update { it.copy(cameraFront = nextFront) }
        if (ui.value.active) {
            flipCamera()
        } else {
            syncLobbyPreview()
        }
    }

    fun setMirrorFrontPreview(mirror: Boolean) {
        ui.update { it.copy(mirrorFrontPreview = mirror) }
    }

    fun setBluetoothPreferred(prefer: Boolean) {
        ui.update { it.copy(bluetoothMic = prefer) }
        if (ui.value.active) {
            publisher.preferBluetoothMic(prefer)
        }
    }

    fun saveProjectionConsent(permission: Intent) {
        pendingProjectionData = permission
        ui.update { it.copy(projectionReady = true) }
        if (ui.value.active) {
            publishScreen(permission)
        }
    }

    fun preparePreview(renderer: TextureViewRenderer, mirror: Boolean = false) {
        publisher.preparePreview(renderer, mirror)
    }

    fun startClass(
        cameraGranted: Boolean,
        micGranted: Boolean,
        resumeExistingId: String? = null,
        onStarted: () -> Unit = {}
    ) {
        val snapshot = sessionStore.snapshot()
        val teacher = snapshot.teacher
        val classId = snapshot.classroomId
        if (teacher == null || teacher.accessToken.isBlank()) {
            ui.update { it.copy(error = "Sign in on this panel before starting the live class.") }
            return
        }
        if (classId.isNullOrBlank()) {
            ui.update { it.copy(error = "This panel is not linked to a classroom.") }
            return
        }
        if (ui.value.usageWallet?.webrtcBlocked == true) {
            ui.update { it.copy(error = null) }
            return
        }
        scope.launch {
            ui.update { it.copy(busy = true, error = null, notice = null) }
            try {
                var currentRefresh = teacher.refreshToken
                accessToken = try {
                    api.ensurePanelToken(teacher.accessToken)
                } catch (err: LiveClassCallException) {
                    if (err.httpCode == 401 && !currentRefresh.isNullOrBlank()) {
                        val refreshed = api.refreshAuthToken(currentRefresh) ?: throw err
                        currentRefresh = refreshed.refreshToken ?: currentRefresh
                        sessionStore.replaceCredentials(refreshed.accessToken, currentRefresh)
                        api.ensurePanelToken(refreshed.accessToken)
                    } else {
                        throw err
                    }
                }
                if (accessToken != teacher.accessToken) {
                    sessionStore.replaceCredentials(accessToken, currentRefresh)
                }
                val sessionId = resumeExistingId?.takeIf { it.isNotBlank() }
                    ?: try {
                        api.startOrResume(accessToken, classId, teacher.subject)
                    } catch (err: LiveClassCallException) {
                        if (err.httpCode == 401 && !currentRefresh.isNullOrBlank()) {
                            val refreshed = api.refreshAuthToken(currentRefresh) ?: throw err
                            currentRefresh = refreshed.refreshToken ?: currentRefresh
                            val panel = api.openPanelSession(refreshed.accessToken)
                            accessToken = panel.accessToken
                            currentRefresh = panel.refreshToken ?: currentRefresh
                            sessionStore.replaceCredentials(accessToken, currentRefresh)
                            api.startOrResume(accessToken, classId, teacher.subject)
                        } else {
                            throw err
                        }
                    }
                val credentials = try {
                    api.liveKitToken(accessToken, sessionId)
                } catch (err: LiveClassCallException) {
                    val isBoardRevoked = err.httpCode == 403 ||
                        (err.message?.contains("board session", ignoreCase = true) == true)
                    if (err.httpCode == 401 && !currentRefresh.isNullOrBlank()) {
                        val refreshed = api.refreshAuthToken(currentRefresh) ?: throw err
                        currentRefresh = refreshed.refreshToken ?: currentRefresh
                        val panel = api.openPanelSession(refreshed.accessToken)
                        accessToken = panel.accessToken
                        currentRefresh = panel.refreshToken ?: currentRefresh
                        sessionStore.replaceCredentials(accessToken, currentRefresh)
                        api.liveKitToken(accessToken, sessionId)
                    } else if (isBoardRevoked) {
                        val panel = api.openPanelSession(accessToken)
                        accessToken = panel.accessToken
                        currentRefresh = panel.refreshToken ?: currentRefresh
                        sessionStore.replaceCredentials(accessToken, currentRefresh)
                        api.liveKitToken(accessToken, sessionId)
                    } else {
                        throw err
                    }
                }
                val wantsCamera = cameraGranted && ui.value.previewCameraOn
                val wantsMic = micGranted && ui.value.previewMicOn
                if (wantsCamera || wantsMic) {
                    LiveClassForegroundService.start(appContext, wantsCamera, wantsMic)
                }
                publisher.connect(credentials.url, credentials.token)
                sockets.connect(BuildConfig.API_BASE_URL, accessToken, sessionId, ::onSocket)
                if (wantsMic) {
                    publisher.setMicrophone(true)
                }
                if (wantsCamera) {
                    publisher.setCamera(true, ui.value.cameraFront)
                }
                if (ui.value.bluetoothMic) {
                    publisher.preferBluetoothMic(true)
                }
                val snapshotJson = api.sessionJson(accessToken, sessionId)
                val room = snapshotJson?.let(::parseSessionSnapshot)
                    ?: LiveRoomSnapshot(sessionId = sessionId, isActive = true)
                val projectionIntent = pendingProjectionData
                var sharedNow = false
                if (projectionIntent != null) {
                    try {
                        LiveClassForegroundService.start(appContext, wantsCamera, wantsMic, mediaProjection = true)
                        publisher.setScreenShare(true, projectionIntent)
                        sharedNow = true
                        pendingProjectionData = null
                    } catch (_: Exception) {
                        sharedNow = false
                    }
                }
                ui.update {
                    it.copy(
                        active = true,
                        busy = false,
                        sessionId = sessionId,
                        startedAtMs = it.startedAtMs ?: System.currentTimeMillis(),
                        identity = credentials.identity,
                        micOn = wantsMic,
                        cameraOn = wantsCamera,
                        screenOn = sharedNow,
                        activeServerSession = ActiveLiveSessionInfo(
                            sessionId = sessionId,
                            isActive = true,
                            startedAt = it.activeServerSession?.startedAt,
                            studentCount = room.visibleStudents.size
                        ),
                        room = room.copy(sessionId = sessionId, isActive = true),
                        notice = "Live. Students can join from the student app."
                    )
                }
                onStarted()
            } catch (err: Exception) {
                sockets.close()
                publisher.disconnect()
                LiveClassForegroundService.stop(appContext)
                if (err is LiveClassCallException && err.errorCode == "WEBRTC_QUOTA_EXCEEDED") {
                    val wallet = ui.value.usageWallet ?: SchoolUsageWallet.unrestricted()
                    ui.update {
                        it.copy(
                            busy = false,
                            active = false,
                            error = null,
                            usageWallet = wallet.copy(
                                unrestricted = false,
                                webrtcLocked = true,
                                webrtcMinutesRemaining = 0,
                            ),
                        )
                    }
                } else {
                    ui.update {
                        it.copy(
                            busy = false,
                            active = false,
                            error = err.message ?: "Could not start the live class",
                        )
                    }
                }
            }
        }
    }

    fun endClass() {
        val sessionId = ui.value.sessionId
        scope.launch {
            try {
                if (sessionId != null && accessToken.isNotBlank()) {
                    api.end(accessToken, sessionId)
                }
            } catch (_: Exception) {
                // Ending locally still closes the room for this panel.
            }
            sockets.close()
            publisher.disconnect()
            LiveClassForegroundService.stop(appContext)
            pendingProjectionData = null
            ui.update { prev ->
                LiveClassUiState(
                    cameraGranted = prev.cameraGranted,
                    micGranted = prev.micGranted,
                    bluetoothGranted = prev.bluetoothGranted,
                    cameraFront = prev.cameraFront,
                    mirrorFrontPreview = prev.mirrorFrontPreview,
                    previewCameraOn = prev.previewCameraOn,
                    previewMicOn = prev.previewMicOn,
                    bluetoothMic = prev.bluetoothMic,
                    notice = "Live class ended"
                )
            }
        }
    }

    fun toggleMic() = launchMedia(ui.value.micOn) { enabled ->
        publisher.setMicrophone(enabled)
        ui.update { it.copy(micOn = enabled) }
    }

    fun toggleCamera() = launchMedia(ui.value.cameraOn) { enabled ->
        publisher.setCamera(enabled, ui.value.cameraFront)
        ui.update { it.copy(cameraOn = enabled) }
    }

    fun flipCamera() {
        if (!ui.value.cameraOn) {
            ui.update { it.copy(cameraFront = !it.cameraFront) }
            return
        }
        scope.launch {
            val front = !ui.value.cameraFront
            try {
                publisher.setCamera(true, front)
                ui.update { it.copy(cameraFront = front) }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun publishScreen(permission: Intent) {
        scope.launch {
            try {
                val cur = ui.value
                LiveClassForegroundService.start(appContext, cur.cameraOn, cur.micOn, mediaProjection = true)
                publisher.setScreenShare(true, permission)
                ui.update {
                    it.copy(
                        screenOn = true,
                        projectionReady = true,
                        notice = "Sharing this board. Draw on the canvas to annotate the broadcast."
                    )
                }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message ?: "Screen share failed") }
            }
        }
    }

    fun stopScreen() {
        scope.launch {
            publisher.setScreenShare(false, null)
            ui.update { it.copy(screenOn = false) }
        }
    }

    fun toggleBluetoothMic() {
        val prefer = !ui.value.bluetoothMic
        publisher.preferBluetoothMic(prefer)
        ui.update {
            it.copy(
                bluetoothMic = prefer,
                notice = if (prefer) "Microphone prefers Bluetooth" else "Microphone prefers the panel speaker"
            )
        }
    }

    fun createPoll(question: String, options: List<String>) {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                api.postJson(
                    accessToken,
                    "/api/v1/live-class/$sessionId/session/poll",
                    mapOf("question" to question, "options" to options)
                )
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun closePoll() {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                api.postJson(accessToken, "/api/v1/live-class/$sessionId/session/poll/close", emptyMap())
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun allowMic(studentId: String) = controls(
        mapOf("allowMicStudentId" to studentId, "allowCameraStudentId" to studentId)
    )

    fun allowCamera(studentId: String) = controls(mapOf("allowCameraStudentId" to studentId))

    fun toggleStudentCameras() = controls(
        mapOf("studentsCanPublishCamera" to !ui.value.room.studentsCanPublishCamera)
    )

    fun mute(studentId: String) = controls(mapOf("muteStudentId" to studentId))

    fun muteAll() = controls(mapOf("muteAll" to true))

    fun kickStudent(studentId: String) = controls(mapOf("kickStudentId" to studentId))

    fun toggleChatEnabled() = controls(mapOf("chatEnabled" to !ui.value.room.chatEnabled))

    fun toggleRoomLocked() = controls(mapOf("roomLocked" to !ui.value.room.roomLocked))

    fun setAnnotateLiveCamera(enabled: Boolean) {
        ui.update { it.copy(annotateLiveCamera = enabled) }
        if (enabled && ui.value.active && !ui.value.cameraOn && ui.value.cameraGranted) {
            toggleCamera()
        }
    }

    fun callHand(studentId: String) {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                api.postJson(
                    accessToken,
                    "/api/v1/live-class/$sessionId/session/hand/call",
                    mapOf("studentId" to studentId)
                )
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun dismissHand(studentId: String) {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                api.postJson(
                    accessToken,
                    "/api/v1/live-class/$sessionId/session/hand/lower",
                    mapOf("studentId" to studentId, "reason" to "Not now")
                )
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun pickStudent() {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                val json = api.postJson(accessToken, "/api/v1/live-class/$sessionId/engagement/picker/pick", emptyMap())
                val name = JsonParser.parseString(json).asJsonObject
                    .getAsJsonObject("picked")
                    ?.get("name")
                    ?.asString
                ui.update { it.copy(pickedName = name, notice = name?.let { n -> "Picked $n" }) }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun setReactionsEnabled(enabled: Boolean) {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                api.postJson(
                    accessToken,
                    "/api/v1/live-class/$sessionId/engagement/reactions/settings",
                    mapOf("enabled" to enabled)
                )
                ui.update { it.copy(reactionsEnabled = enabled) }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun sendChat(text: String, onBlocked: (String) -> Unit) {
        val sessionId = ui.value.sessionId ?: return
        val teacher = sessionStore.snapshot().teacher ?: return
        scope.launch {
            when (val filtered = chatService.sendMessage(
                classId = sessionId,
                senderId = teacher.id ?: "teacher",
                senderName = teacher.name,
                senderRole = "TEACHER",
                schoolId = sessionStore.schoolId(),
                text = text
            )) {
                is ChatSendResult.Blocked -> onBlocked(filtered.reason)
                is ChatSendResult.Success -> {
                    try {
                        api.postJson(
                            accessToken,
                            "/api/v1/live-class/$sessionId/session/chat",
                            mapOf("studentId" to (teacher.id ?: "teacher"), "name" to teacher.name, "text" to text.trim())
                        )
                    } catch (err: Exception) {
                        ui.update { it.copy(error = err.message) }
                    }
                }
            }
        }
    }

    fun openStudentBoards() = boardCall("/student-whiteboards/open") { json ->
        val root = JsonParser.parseString(json).asJsonObject
        ui.update { it.copy(boardsOpen = true, boardNames = gridNames(root), notice = "Student boards are open") }
    }

    fun closeStudentBoards() = boardCall("/student-whiteboards/close") {
        ui.update { it.copy(boardsOpen = false, broadcastStudentId = null) }
    }

    fun broadcastBoard(studentId: String?) {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                api.postJson(
                    accessToken,
                    "/api/v1/live-class/$sessionId/student-whiteboards/broadcast",
                    mapOf("studentId" to studentId)
                )
                ui.update {
                    it.copy(
                        broadcastStudentId = studentId,
                        notice = if (studentId == null) "Stopped broadcasting a student board" else "Broadcasting that student's board"
                    )
                }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    fun openCollab() = boardCall("/collaborative-canvas/open") {
        ui.update { it.copy(collabOpen = true, notice = "Collaborative canvas is open") }
    }

    fun closeCollab() = boardCall("/collaborative-canvas/close") {
        ui.update { it.copy(collabOpen = false) }
    }

    fun clearNotice() {
        ui.update { it.copy(error = null, notice = null) }
    }

    private fun controls(body: Map<String, Any?>) {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                val json = api.postJson(accessToken, "/api/v1/live-class/$sessionId/session/controls", body)
                ui.update { it.copy(room = parseSessionSnapshot(json).copy(sessionId = sessionId)) }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    private fun boardCall(suffix: String, onOk: (String) -> Unit) {
        val sessionId = ui.value.sessionId ?: return
        scope.launch {
            try {
                val json = api.postJson(accessToken, "/api/v1/live-class/$sessionId$suffix", emptyMap())
                onOk(json)
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }

    private fun onSocket(type: String, payload: JsonObject?) {
        ui.update { current ->
            when {
                type.startsWith("session:") -> {
                    val updatedRoom = mergeSession(current.room, type, payload)
                    current.copy(
                        room = updatedRoom,
                        activeServerSession = if (updatedRoom.isActive) {
                            current.activeServerSession?.copy(studentCount = updatedRoom.visibleStudents.size)
                        } else {
                            null
                        }
                    )
                }
                type == "engagement:reaction" && payload != null -> {
                    val line = "${payload.get("studentName")?.asString ?: "Student"} ${payload.get("emoji")?.asString ?: ""}".trim()
                    current.copy(reactions = (current.reactions + line).takeLast(8))
                }
                type == "engagement:picked" && payload != null -> {
                    val name = payload.getAsJsonObject("picked")?.get("name")?.asString
                    current.copy(pickedName = name)
                }
                type == "engagement:settings" && payload != null -> {
                    val enabled = payload.get("emojiReactionsEnabled")?.asBoolean ?: current.reactionsEnabled
                    current.copy(reactionsEnabled = enabled)
                }
                type == "swb:state" && payload != null -> {
                    current.copy(
                        boardsOpen = payload.get("isOpen")?.asBoolean ?: current.boardsOpen,
                        boardNames = gridNames(payload, current.boardNames),
                        broadcastStudentId = payload.get("broadcastStudentId")?.takeIf { !it.isJsonNull }?.asString
                    )
                }
                type == "canvas:state" && payload != null -> {
                    current.copy(collabOpen = payload.get("isOpen")?.asBoolean ?: current.collabOpen)
                }
                else -> current
            }
        }
    }

    private fun gridNames(root: JsonObject, fallback: List<Pair<String, String>> = ui.value.boardNames): List<Pair<String, String>> {
        val grid = root.getAsJsonArray("grid") ?: return fallback
        return grid.mapNotNull { element ->
            val board = element.asJsonObject
            val id = board.get("studentId")?.asString ?: return@mapNotNull null
            id to (board.get("name")?.asString ?: "Student")
        }
    }

    private fun launchMedia(enabledNow: Boolean, apply: suspend (Boolean) -> Unit) {
        if (!ui.value.active) return
        scope.launch {
            try {
                apply(!enabledNow)
            } catch (err: LiveClassCallException) {
                ui.update { it.copy(error = err.message) }
            } catch (err: Exception) {
                ui.update { it.copy(error = err.message) }
            }
        }
    }
}
