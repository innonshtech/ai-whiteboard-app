package com.avitrisphare.whiteboard.presentation.live

import android.content.Intent
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class LiveClassViewModel @Inject constructor(
    private val coordinator: LiveClassCoordinator
) : ViewModel() {
    val state: StateFlow<LiveClassUiState> = coordinator.state
    val cameraTrack: StateFlow<VideoTrack?> = coordinator.cameraTrack
    val remoteStudentVideos: StateFlow<Map<String, VideoTrack>> = coordinator.remoteStudentVideos

    fun refreshPermissions() = coordinator.refreshPermissions()

    fun checkActiveSession() = coordinator.checkActiveSession()

    fun refreshUsageWallet() = coordinator.refreshUsageWallet()

    fun syncLobbyPreview() = coordinator.syncLobbyPreview()

    fun stopLobbyPreviewIfInactive() = coordinator.stopLobbyPreviewIfInactive()

    fun setPreviewMic(enabled: Boolean) = coordinator.setPreviewMic(enabled)

    fun setPreviewCamera(enabled: Boolean) = coordinator.setPreviewCamera(enabled)

    fun flipLobbyCamera() = coordinator.flipLobbyCamera()

    fun setMirrorFrontPreview(mirror: Boolean) = coordinator.setMirrorFrontPreview(mirror)

    fun setBluetoothPreferred(prefer: Boolean) = coordinator.setBluetoothPreferred(prefer)

    fun saveProjectionConsent(permission: Intent) = coordinator.saveProjectionConsent(permission)

    fun preparePreview(renderer: TextureViewRenderer, mirror: Boolean = false) =
        coordinator.preparePreview(renderer, mirror)

    fun startClass(
        cameraGranted: Boolean,
        micGranted: Boolean,
        resumeExistingId: String? = null,
        onStarted: () -> Unit = {}
    ) = coordinator.startClass(cameraGranted, micGranted, resumeExistingId, onStarted)

    fun endClass() = coordinator.endClass()

    fun toggleMic() = coordinator.toggleMic()

    fun toggleCamera() = coordinator.toggleCamera()

    fun flipCamera() = coordinator.flipCamera()

    fun publishScreen(permission: Intent) = coordinator.publishScreen(permission)

    fun stopScreen() = coordinator.stopScreen()

    fun toggleBluetoothMic() = coordinator.toggleBluetoothMic()

    fun createPoll(question: String, options: List<String>) = coordinator.createPoll(question, options)

    fun closePoll() = coordinator.closePoll()

    fun allowMic(studentId: String) = coordinator.allowMic(studentId)

    fun allowCamera(studentId: String) = coordinator.allowCamera(studentId)

    fun toggleStudentCameras() = coordinator.toggleStudentCameras()

    fun mute(studentId: String) = coordinator.mute(studentId)

    fun muteAll() = coordinator.muteAll()

    fun kickStudent(studentId: String) = coordinator.kickStudent(studentId)

    fun toggleChatEnabled() = coordinator.toggleChatEnabled()

    fun toggleRoomLocked() = coordinator.toggleRoomLocked()

    fun setAnnotateLiveCamera(enabled: Boolean) = coordinator.setAnnotateLiveCamera(enabled)

    fun callHand(studentId: String) = coordinator.callHand(studentId)

    fun dismissHand(studentId: String) = coordinator.dismissHand(studentId)

    fun pickStudent() = coordinator.pickStudent()

    fun setReactionsEnabled(enabled: Boolean) = coordinator.setReactionsEnabled(enabled)

    fun sendChat(text: String, onBlocked: (String) -> Unit) = coordinator.sendChat(text, onBlocked)

    fun openStudentBoards() = coordinator.openStudentBoards()

    fun closeStudentBoards() = coordinator.closeStudentBoards()

    fun broadcastBoard(studentId: String?) = coordinator.broadcastBoard(studentId)

    fun openCollab() = coordinator.openCollab()

    fun closeCollab() = coordinator.closeCollab()

    fun clearNotice() = coordinator.clearNotice()

    override fun onCleared() {
        coordinator.stopLobbyPreviewIfInactive()
        super.onCleared()
    }
}
