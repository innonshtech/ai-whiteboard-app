package com.avitrisphare.whiteboard.data.live

import android.content.Context
import android.content.Intent
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.participant.BackupVideoCodec
import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoEncoding
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Publishes the panel as `teacher-<id>:board`.
 * Supports pre-join camera preview via `LocalVideoTrack` as well as in-session publishing.
 */
class LiveKitRoomPublisher(private val appContext: Context) {
    private var room: Room? = null
    private var previewTrack: LocalVideoTrack? = null
    private var eventsJob: Job? = null
    private val connectLock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val camera = MutableStateFlow<VideoTrack?>(null)
    val cameraTrack: StateFlow<VideoTrack?> = camera
    private val activeSpeakers = MutableStateFlow<List<String>>(emptyList())
    val activeSpeakerNames: StateFlow<List<String>> = activeSpeakers
    private val remoteStudentVideos = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteStudentVideoTracks: StateFlow<Map<String, VideoTrack>> = remoteStudentVideos

    private fun ensureRoom(): Room = room ?: LiveKit.create(appContext).also { room = it }

    fun startLocalPreview(front: Boolean) {
        val currentRoom = ensureRoom()
        val existing = previewTrack
        if (existing != null) {
            existing.restartTrack(
                LocalVideoTrackOptions(
                    position = if (front) CameraPosition.FRONT else CameraPosition.BACK,
                    captureParams = VideoCaptureParameter(1920, 1080, 30)
                )
            )
            camera.value = existing
            return
        }
        val track = currentRoom.localParticipant.createVideoTrack(
            options = LocalVideoTrackOptions(
                position = if (front) CameraPosition.FRONT else CameraPosition.BACK,
                captureParams = VideoCaptureParameter(1920, 1080, 30)
            )
        )
        track.startCapture()
        previewTrack = track
        camera.value = track
    }

    fun stopLocalPreview() {
        val existing = previewTrack ?: return
        previewTrack = null
        if (camera.value === existing) {
            camera.value = null
        }
        try {
            existing.stopCapture()
        } catch (_: Exception) {
            // Capture may already be stopped.
        }
        try {
            existing.stop()
        } catch (_: Exception) {
            // Best-effort cleanup.
        }
    }

    suspend fun connect(url: String, token: String) {
        connectLock.withLock {
            stopLocalPreview()
            releaseRoom()
            val next = ensureRoom()
            eventsJob?.cancel()
            eventsJob = scope.launch {
                next.events.events.collect { event ->
                    when (event) {
                        is RoomEvent.ActiveSpeakersChanged -> {
                            activeSpeakers.value = event.speakers.mapNotNull { participant ->
                                participant.name?.takeIf { it.isNotBlank() } ?: participant.identity?.value
                            }
                        }
                        is RoomEvent.TrackSubscribed -> rememberStudentCamera(event)
                        is RoomEvent.TrackUnsubscribed -> forgetStudentCamera(event)
                        else -> Unit
                    }
                }
            }
            try {
                next.connect(url, token)
            } catch (err: Exception) {
                releaseRoom()
                throw err
            }
        }
    }

    suspend fun setMicrophone(enabled: Boolean) {
        room?.localParticipant?.setMicrophoneEnabled(enabled)
    }

    suspend fun setCamera(enabled: Boolean, front: Boolean) {
        val participant = room?.localParticipant ?: return
        stopLocalPreview()
        if (!enabled) {
            participant.setCameraEnabled(false)
            camera.value = null
            return
        }
        // One 720p layer. Simulcast was leaving phones on the 320x180 layer.
        participant.videoTrackCaptureDefaults = LocalVideoTrackOptions(
            position = if (front) CameraPosition.FRONT else CameraPosition.BACK,
            captureParams = VideoCaptureParameter(1280, 720, 24)
        )
        participant.videoTrackPublishDefaults = singleLayerDefaults(VideoEncoding(900_000, 24))
        participant.setCameraEnabled(true)
        camera.value = participant.getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
    }

    suspend fun setScreenShare(enabled: Boolean, permission: Intent?) {
        val participant = room?.localParticipant ?: return
        if (!enabled || permission == null) {
            participant.setScreenShareEnabled(false, null)
            return
        }
        // The panel is 3840x2160. Encoding that in VP8 falls to 2–3 fps on the student phone.
        participant.screenShareTrackCaptureDefaults = LocalVideoTrackOptions(
            isScreencast = true,
            captureParams = VideoCaptureParameter(1280, 720, 15)
        )
        participant.screenShareTrackPublishDefaults = singleLayerDefaults(VideoEncoding(1_500_000, 15))
        participant.setScreenShareEnabled(true, permission)
    }

    private fun singleLayerDefaults(encoding: VideoEncoding) = VideoTrackPublishDefaults(
        videoEncoding = encoding,
        simulcast = false,
        videoCodec = "h264",
        backupCodec = BackupVideoCodec(codec = "vp8", encoding = encoding, simulcast = false)
    )

    fun preparePreview(renderer: TextureViewRenderer, mirror: Boolean = false) {
        val current = ensureRoom()
        current.initVideoRenderer(renderer)
        renderer.setMirror(mirror)
        renderer.setEnableHardwareScaler(true)
    }

    fun preferBluetoothMic(prefer: Boolean) {
        val handler = room?.audioHandler ?: return
        val devices = handler.javaClass.methods
            .firstOrNull { it.name == "getAvailableAudioDevices" && it.parameterCount == 0 }
            ?.invoke(handler) as? List<*>
            ?: return
        val target = devices.firstOrNull { device ->
            val name = device?.javaClass?.simpleName.orEmpty()
            if (prefer) name.contains("Bluetooth", ignoreCase = true) else name.contains("Speaker", ignoreCase = true)
        } ?: return
        handler.javaClass.methods
            .firstOrNull { it.name == "selectDevice" && it.parameterCount == 1 }
            ?.invoke(handler, target)
    }

    suspend fun disconnect() {
        connectLock.withLock {
            stopLocalPreview()
            releaseRoom()
        }
    }

    private fun rememberStudentCamera(event: RoomEvent.TrackSubscribed) {
        val studentId = studentIdOf(event.participant.identity?.value) ?: return
        val video = event.track as? VideoTrack ?: return
        if (event.publication.source != Track.Source.CAMERA) return
        remoteStudentVideos.value = remoteStudentVideos.value + (studentId to video)
    }

    private fun forgetStudentCamera(event: RoomEvent.TrackUnsubscribed) {
        val studentId = studentIdOf(event.participant.identity?.value) ?: return
        if (event.publications.source != Track.Source.CAMERA) return
        remoteStudentVideos.value = remoteStudentVideos.value - studentId
    }

    private fun studentIdOf(identity: String?): String? {
        val value = identity ?: return null
        if (!value.startsWith("student-")) return null
        return value.removePrefix("student-").substringBefore(':').ifBlank { null }
    }

    private suspend fun releaseRoom() {
        eventsJob?.cancel()
        eventsJob = null
        activeSpeakers.value = emptyList()
        remoteStudentVideos.value = emptyMap()
        camera.value = null
        val current = room
        room = null
        if (current == null) return
        try {
            current.disconnect()
        } catch (_: Exception) {
            // The room may already be closed.
        }
        try {
            current.release()
        } catch (_: Exception) {
            // Release is best-effort after disconnect.
        }
    }
}
