package com.avitrisphare.whiteboard.presentation.live

import android.Manifest
import android.app.Activity
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CoPresent
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.core.localization.AppLanguage
import com.avitrisphare.whiteboard.data.remote.PanelTeacher
import com.avitrisphare.whiteboard.data.remote.UsageQuotaKind
import com.avitrisphare.whiteboard.presentation.common.LanguageSelectionDialog
import com.avitrisphare.whiteboard.presentation.common.UsageQuotaBlockedPanel
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack

private enum class PendingStartAction {
    NONE,
    CREATE_NEW,
    RESUME_ACTIVE,
    START_AND_OPEN_BOARD
}

@Composable
fun LiveClassScreen(
    teacher: PanelTeacher,
    schoolName: String,
    classroomName: String,
    subject: String,
    onBack: () -> Unit,
    onOpenWhiteboard: () -> Unit,
    onLogout: () -> Unit,
    autoStart: Boolean = false,
    initialMicOn: Boolean = true,
    initialCamOn: Boolean = true,
    resumeSessionId: String? = null,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onLanguageChange: (AppLanguage) -> Unit = {},
    viewModel: LiveClassViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val cameraTrack by viewModel.cameraTrack.collectAsState()
    val context = LocalContext.current

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showAudioMenu by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf(PendingStartAction.NONE) }
    var didTriggerAutoStart by remember { mutableStateOf(false) }

    LaunchedEffect(classroomName) {
        viewModel.refreshPermissions()
        viewModel.checkActiveSession()
        viewModel.refreshUsageWallet()
        viewModel.syncLobbyPreview()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        viewModel.refreshPermissions()
        viewModel.syncLobbyPreview()
        val camOk = granted[Manifest.permission.CAMERA] ?: state.cameraGranted
        val micOk = granted[Manifest.permission.RECORD_AUDIO] ?: state.micGranted
        when (pendingAction) {
            PendingStartAction.CREATE_NEW -> {
                pendingAction = PendingStartAction.NONE
                viewModel.startClass(cameraGranted = camOk, micGranted = micOk)
            }
            PendingStartAction.RESUME_ACTIVE -> {
                pendingAction = PendingStartAction.NONE
                viewModel.startClass(
                    cameraGranted = camOk,
                    micGranted = micOk,
                    resumeExistingId = resumeSessionId ?: state.activeServerSession?.sessionId
                )
            }
            PendingStartAction.START_AND_OPEN_BOARD -> {
                pendingAction = PendingStartAction.NONE
                viewModel.startClass(
                    cameraGranted = camOk,
                    micGranted = micOk,
                    resumeExistingId = state.activeServerSession?.sessionId,
                    onStarted = onOpenWhiteboard
                )
            }
            PendingStartAction.NONE -> Unit
        }
    }

    LaunchedEffect(autoStart) {
        if (autoStart && !didTriggerAutoStart && !state.active && !state.busy && state.usageWallet?.webrtcBlocked != true) {
            didTriggerAutoStart = true
            viewModel.setPreviewMic(initialMicOn)
            viewModel.setPreviewCamera(initialCamOn)
            viewModel.refreshPermissions()
            val cur = viewModel.state.value
            val action = if (!resumeSessionId.isNullOrBlank()) PendingStartAction.RESUME_ACTIVE else PendingStartAction.CREATE_NEW
            if (cur.cameraGranted && cur.micGranted) {
                viewModel.startClass(
                    cameraGranted = true,
                    micGranted = true,
                    resumeExistingId = resumeSessionId
                )
            } else {
                pendingAction = action
                val needed = mutableListOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO
                )
                if (Build.VERSION.SDK_INT >= 31) needed.add(Manifest.permission.BLUETOOTH_CONNECT)
                if (Build.VERSION.SDK_INT >= 33) needed.add(Manifest.permission.POST_NOTIFICATIONS)
                permissionLauncher.launch(needed.toTypedArray())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopLobbyPreviewIfInactive()
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            viewModel.saveProjectionConsent(data)
        }
    }

    fun requestAllLivePermissions(action: PendingStartAction = PendingStartAction.NONE) {
        pendingAction = action
        val needed = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= 31) needed.add(Manifest.permission.BLUETOOTH_CONNECT)
        if (Build.VERSION.SDK_INT >= 33) needed.add(Manifest.permission.POST_NOTIFICATIONS)
        permissionLauncher.launch(needed.toTypedArray())
    }

    fun launchWithPermissionsCheck(action: PendingStartAction) {
        if (viewModel.state.value.usageWallet?.webrtcBlocked == true) {
            viewModel.refreshUsageWallet()
            return
        }
        viewModel.refreshPermissions()
        val cur = viewModel.state.value
        if (cur.cameraGranted && cur.micGranted) {
            when (action) {
                PendingStartAction.CREATE_NEW ->
                    viewModel.startClass(cameraGranted = true, micGranted = true)
                PendingStartAction.RESUME_ACTIVE ->
                    viewModel.startClass(
                        cameraGranted = true,
                        micGranted = true,
                        resumeExistingId = cur.activeServerSession?.sessionId
                    )
                PendingStartAction.START_AND_OPEN_BOARD ->
                    viewModel.startClass(
                        cameraGranted = true,
                        micGranted = true,
                        resumeExistingId = cur.activeServerSession?.sessionId,
                        onStarted = onOpenWhiteboard
                    )
                PendingStartAction.NONE -> Unit
            }
        } else {
            requestAllLivePermissions(action)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!state.active) {
                // 1. Consistent GYOASH Top Header Card (matching ClassHomeScreen)
                LiveClassTopBar(
                    teacher = teacher,
                    schoolName = schoolName,
                    classroomName = classroomName,
                    currentLanguage = currentLanguage,
                    onLanguageClick = { showLanguageDialog = true },
                    onLogoutClick = { showLogoutConfirm = true }
                )

                // 2. Back Navigation & Status Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                            .clickable(onClick = onBack)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = null,
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.live_back_to_home),
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }

                    Text(
                        text = stringResource(R.string.live_lobby_sub),
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }
            }

            state.error?.let { errMsg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFEE2E2))
                        .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = errMsg,
                        color = Color(0xFFB91C1C),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::clearNotice) {
                        Text("Dismiss", color = Color(0xFFB91C1C))
                    }
                }
            }

            if (!state.active) {
                // 3A. PRE-JOIN LOBBY (60% Camera & Audio Check / 40% Session Setup)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wide = maxWidth >= 820.dp
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            CameraAndAudioCheckCard(
                                state = state,
                                cameraTrack = cameraTrack,
                                showAudioMenu = showAudioMenu,
                                onToggleAudioMenu = { showAudioMenu = !showAudioMenu },
                                onDismissAudioMenu = { showAudioMenu = false },
                                onRequestPermissions = { requestAllLivePermissions() },
                                onToggleMic = {
                                    if (!state.micGranted) {
                                        requestAllLivePermissions()
                                    } else {
                                        viewModel.setPreviewMic(!state.previewMicOn)
                                    }
                                },
                                onToggleCamera = {
                                    if (!state.cameraGranted) {
                                        requestAllLivePermissions()
                                    } else {
                                        viewModel.setPreviewCamera(!state.previewCameraOn)
                                    }
                                },
                                onFlipCamera = viewModel::flipLobbyCamera,
                                onToggleMirrorFront = {
                                    viewModel.setMirrorFrontPreview(!state.mirrorFrontPreview)
                                },
                                onSelectBluetooth = { prefer ->
                                    showAudioMenu = false
                                    if (prefer && !state.bluetoothGranted) {
                                        requestAllLivePermissions()
                                    } else {
                                        viewModel.setBluetoothPreferred(prefer)
                                    }
                                },
                                viewModel = viewModel,
                                modifier = Modifier.weight(0.6f)
                            )

                            StartOrJoinSessionCard(
                                state = state,
                                classroomName = classroomName,
                                subject = subject,
                                onJoinActive = { launchWithPermissionsCheck(PendingStartAction.RESUME_ACTIVE) },
                                onCreateNew = { launchWithPermissionsCheck(PendingStartAction.CREATE_NEW) },
                                onStartAndOpenBoard = { launchWithPermissionsCheck(PendingStartAction.START_AND_OPEN_BOARD) },
                                onRequestPermissions = { requestAllLivePermissions() },
                                onRequestProjection = {
                                    val manager = context.getSystemService(MediaProjectionManager::class.java)
                                    projectionLauncher.launch(manager.createScreenCaptureIntent())
                                },
                                onRefreshWallet = viewModel::refreshUsageWallet,
                                onDismissQuota = onBack,
                                modifier = Modifier.weight(0.4f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CameraAndAudioCheckCard(
                                state = state,
                                cameraTrack = cameraTrack,
                                showAudioMenu = showAudioMenu,
                                onToggleAudioMenu = { showAudioMenu = !showAudioMenu },
                                onDismissAudioMenu = { showAudioMenu = false },
                                onRequestPermissions = { requestAllLivePermissions() },
                                onToggleMic = {
                                    if (!state.micGranted) requestAllLivePermissions()
                                    else viewModel.setPreviewMic(!state.previewMicOn)
                                },
                                onToggleCamera = {
                                    if (!state.cameraGranted) requestAllLivePermissions()
                                    else viewModel.setPreviewCamera(!state.previewCameraOn)
                                },
                                onFlipCamera = viewModel::flipLobbyCamera,
                                onToggleMirrorFront = { viewModel.setMirrorFrontPreview(!state.mirrorFrontPreview) },
                                onSelectBluetooth = { prefer ->
                                    showAudioMenu = false
                                    if (prefer && !state.bluetoothGranted) requestAllLivePermissions()
                                    else viewModel.setBluetoothPreferred(prefer)
                                },
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxWidth()
                            )

                            StartOrJoinSessionCard(
                                state = state,
                                classroomName = classroomName,
                                subject = subject,
                                onJoinActive = { launchWithPermissionsCheck(PendingStartAction.RESUME_ACTIVE) },
                                onCreateNew = { launchWithPermissionsCheck(PendingStartAction.CREATE_NEW) },
                                onStartAndOpenBoard = { launchWithPermissionsCheck(PendingStartAction.START_AND_OPEN_BOARD) },
                                onRequestPermissions = { requestAllLivePermissions() },
                                onRequestProjection = {
                                    val manager = context.getSystemService(MediaProjectionManager::class.java)
                                    projectionLauncher.launch(manager.createScreenCaptureIntent())
                                },
                                onRefreshWallet = viewModel::refreshUsageWallet,
                                onDismissQuota = onBack,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                // 3B. ACTIVE LIVE SESSION STAGE + CLASSROOM CONTROLS
                ActiveLiveClassWorkspace(
                    state = state,
                    cameraTrack = cameraTrack,
                    teacherName = teacher.name,
                    classroomName = classroomName,
                    subject = subject,
                    onBack = onBack,
                    onOpenWhiteboard = onOpenWhiteboard,
                    onAnnotateLiveCam = {
                        viewModel.setAnnotateLiveCamera(true)
                        onOpenWhiteboard()
                    },
                    onShareBoard = {
                        if (state.screenOn) {
                            viewModel.stopScreen()
                        } else {
                            val manager = context.getSystemService(MediaProjectionManager::class.java)
                            projectionLauncher.launch(manager.createScreenCaptureIntent())
                        }
                    },
                    viewModel = viewModel
                )
            }
        }

        if (showLanguageDialog) {
            LanguageSelectionDialog(
                currentLanguage = currentLanguage,
                onLanguageSelected = {
                    onLanguageChange(it)
                    showLanguageDialog = false
                },
                onDismiss = { showLanguageDialog = false }
            )
        }

        if (showLogoutConfirm) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirm = false },
                title = { Text("Log out?", fontWeight = FontWeight.Bold) },
                text = { Text("You can sign back in anytime with your teacher QR code.") },
                confirmButton = {
                    Button(
                        onClick = {
                            showLogoutConfirm = false
                            onLogout()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) { Text("Log out") }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun LiveClassTopBar(
    teacher: PanelTeacher,
    schoolName: String,
    classroomName: String,
    currentLanguage: AppLanguage,
    onLanguageClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.ic_gyoash_logo_compact),
            contentDescription = "GYOASH",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(34.dp)
        )

        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .height(28.dp)
                .width(1.dp)
                .background(Color(0xFFE2E8F0))
        )

        Icon(
            imageVector = Icons.Default.School,
            contentDescription = null,
            tint = Color(0xFFF26A1B),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = schoolName.ifBlank { stringResource(R.string.portal_title) },
                color = Color(0xFF0F172A),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (classroomName.isNotBlank()) "$classroomName · AvitriSphare IFP Series" else "Interactive Classroom Display",
                color = Color(0xFF64748B),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF1F5F9))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                .clickable(onClick = onLanguageClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Translate,
                contentDescription = null,
                tint = Color(0xFF475569),
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = currentLanguage.nativeName,
                color = Color(0xFF334155),
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.width(12.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2E2466)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialsOf(teacher.name),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = teacher.name.ifBlank { "Teacher" },
                color = Color(0xFF0F172A),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }

        Spacer(Modifier.width(12.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                .clickable(onClick = onLogoutClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Logout,
                contentDescription = null,
                tint = Color(0xFFEA580C),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.log_out),
                color = Color(0xFF0F172A),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun CameraAndAudioCheckCard(
    state: LiveClassUiState,
    cameraTrack: VideoTrack?,
    showAudioMenu: Boolean,
    onToggleAudioMenu: () -> Unit,
    onDismissAudioMenu: () -> Unit,
    onRequestPermissions: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleMirrorFront: () -> Unit,
    onSelectBluetooth: (Boolean) -> Unit,
    viewModel: LiveClassViewModel,
    modifier: Modifier = Modifier
) {
    val mirrorActive = state.cameraFront && state.mirrorFrontPreview

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFF7ED)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = Color(0xFFF26A1B),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "Camera & Audio Check",
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFDCFCE7))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "1080p HD",
                        color = Color(0xFF11803A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleMirrorFront)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FlipCameraAndroid,
                        contentDescription = null,
                        tint = Color(0xFFF26A1B),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (!state.cameraFront) {
                            "Back Cam Un-mirrored"
                        } else if (state.mirrorFrontPreview) {
                            "Front Cam Mirrored"
                        } else {
                            "Front Cam Un-mirrored"
                        },
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Large 16:9 Dark Video Preview Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (state.cameraGranted && state.previewCameraOn && cameraTrack != null) {
                LiveKitVideoSurface(
                    track = cameraTrack,
                    mirror = mirrorActive,
                    preparePreview = { renderer, mirror ->
                        viewModel.preparePreview(renderer, mirror)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!state.cameraGranted) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VideocamOff,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Allow camera & microphone to preview your board",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Button(
                        onClick = onRequestPermissions,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF26A1B))
                    ) {
                        Text("Allow Camera & Mic", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VideocamOff,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Camera is turned off",
                        color = Color(0xFFCBD5E1),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xCC0F172A))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.cameraGranted && state.previewCameraOn) Color(0xFF22C55E) else Color(0xFFF59E0B)
                        )
                )
                Text(
                    text = if (state.cameraFront) "IFP Front Camera · Live Preview" else "IFP Rear Camera · Live Preview",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Bottom Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val micActive = state.micGranted && state.previewMicOn
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (micActive) Color.White else Color(0xFFFEF2F2))
                        .border(
                            1.dp,
                            if (micActive) Color(0xFF11803A) else Color(0xFFDC2626),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable(onClick = onToggleMic)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (micActive) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = null,
                        tint = if (micActive) Color(0xFF11803A) else Color(0xFFDC2626),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (micActive) "Mic On" else if (!state.micGranted) "Allow Mic" else "Mic Off",
                        color = if (micActive) Color(0xFF11803A) else Color(0xFFDC2626),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                val camActive = state.cameraGranted && state.previewCameraOn
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (camActive) Color.White else Color(0xFFFEF2F2))
                        .border(
                            1.dp,
                            if (camActive) Color(0xFF11803A) else Color(0xFFDC2626),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable(onClick = onToggleCamera)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (camActive) Icons.Default.Videocam else Icons.Default.VideocamOff,
                        contentDescription = null,
                        tint = if (camActive) Color(0xFF11803A) else Color(0xFFDC2626),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (camActive) "Camera On" else if (!state.cameraGranted) "Allow Cam" else "Camera Off",
                        color = if (camActive) Color(0xFF11803A) else Color(0xFFDC2626),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                        .clickable(onClick = onFlipCamera)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = null,
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Flip Camera",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleAudioMenu)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BluetoothAudio,
                        contentDescription = null,
                        tint = Color(0xFF2E2466),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (state.bluetoothMic) "Bluetooth Mic" else "Panel Mic & Speaker",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                DropdownMenu(
                    expanded = showAudioMenu,
                    onDismissRequest = onDismissAudioMenu
                ) {
                    DropdownMenuItem(
                        text = { Text("Bluetooth Mic Paired") },
                        onClick = { onSelectBluetooth(true) }
                    )
                    DropdownMenuItem(
                        text = { Text("Panel Mic & Speaker") },
                        onClick = { onSelectBluetooth(false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StartOrJoinSessionCard(
    state: LiveClassUiState,
    classroomName: String,
    subject: String,
    onJoinActive: () -> Unit,
    onCreateNew: () -> Unit,
    onStartAndOpenBoard: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestProjection: () -> Unit,
    onRefreshWallet: () -> Unit,
    onDismissQuota: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSession = state.activeServerSession
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.live_start_or_join),
                color = Color(0xFF0F172A),
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFFFEDE6))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = classroomName.ifBlank { "Classroom" },
                        color = Color(0xFFBA4A00),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = subject.ifBlank { stringResource(R.string.live_class_title) },
                        color = Color(0xFF627188),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF4EEFF))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_max_seats_fmt, state.seatCap),
                        color = Color(0xFF2E2466),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (state.usageWallet?.webrtcBlocked == true) {
            UsageQuotaBlockedPanel(
                kind = UsageQuotaKind.WEBRTC,
                wallet = state.usageWallet,
                isDark = false,
                onRefresh = onRefreshWallet,
                onDismiss = onDismissQuota,
            )
        } else if (state.checkingActiveSession) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFFF26A1B))
                Text(
                    text = "Checking for an active class session...",
                    color = Color(0xFF627188),
                    fontSize = 13.sp
                )
            }
        } else if (activeSession != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFFF7ED))
                    .border(1.dp, Color(0xFFFDBA74), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDC2626))
                    )
                    Text(
                        text = "Active session detected for ${classroomName.ifBlank { "this class" }} · ${activeSession.studentCount} students connected",
                        color = Color(0xFF0F172A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFF26A1B), Color(0xFF2E2466))))
                        .clickable(enabled = !state.busy, onClick = onJoinActive)
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.busy) "Joining..." else "Join / Resume Active Session",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Divider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                Text(
                    text = stringResource(R.string.live_or_start_fresh),
                    color = Color(0xFF627188),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Divider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
            }
        }

        if (state.usageWallet?.webrtcBlocked != true) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onCreateNew,
                enabled = !state.busy,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF26A1B)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Podcasts,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (state.busy) "Starting session..." else stringResource(R.string.live_create_start_new),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            OutlinedButton(
                onClick = onStartAndOpenBoard,
                enabled = !state.busy,
                shape = RoundedCornerShape(999.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Draw,
                    contentDescription = null,
                    tint = Color(0xFFF26A1B),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.live_start_open_board),
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
        }

        // Hardware Readiness Checklist
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.live_hardware_checklist),
                color = Color(0xFF0F172A),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            ChecklistRow(
                label = stringResource(R.string.live_cam_permission),
                granted = state.cameraGranted,
                grantedText = "Granted",
                pendingText = "Tap to Allow",
                onAction = onRequestPermissions
            )
            ChecklistRow(
                label = stringResource(R.string.live_mic_bluetooth),
                granted = state.micGranted && state.bluetoothGranted,
                grantedText = "Ready",
                pendingText = "Tap to Allow",
                onAction = onRequestPermissions
            )
            ChecklistRow(
                label = stringResource(R.string.live_screen_broadcast),
                granted = state.projectionReady,
                grantedText = "Ready",
                pendingText = "Grant Cast",
                onAction = onRequestProjection
            )
        }
    }
}

@Composable
private fun ChecklistRow(
    label: String,
    granted: Boolean,
    grantedText: String,
    pendingText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color(0xFF0F172A),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (granted) Color(0xFFDCFCE7) else Color(0xFFFFF7ED))
                .border(
                    1.dp,
                    if (granted) Color(0xFFBBF7D0) else Color(0xFFFDBA74),
                    RoundedCornerShape(999.dp)
                )
                .clickable(enabled = !granted, onClick = onAction)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (granted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF11803A),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = if (granted) grantedText else pendingText,
                color = if (granted) Color(0xFF11803A) else Color(0xFFBA4A00),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
        }
    }
}

private enum class LiveConsoleTab {
    PEOPLE, HANDS, POLLS, CHAT, BOARDS, PICK
}

@Composable
private fun ActiveLiveClassWorkspace(
    state: LiveClassUiState,
    cameraTrack: VideoTrack?,
    teacherName: String,
    classroomName: String,
    subject: String,
    onBack: () -> Unit,
    onOpenWhiteboard: () -> Unit,
    onAnnotateLiveCam: () -> Unit,
    onShareBoard: () -> Unit,
    viewModel: LiveClassViewModel
) {
    var selectedTab by remember { mutableStateOf(LiveConsoleTab.PEOPLE) }
    var searchQuery by remember { mutableStateOf("") }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOptionA by remember { mutableStateOf("Yes") }
    var pollOptionB by remember { mutableStateOf("No") }
    var pollOptionC by remember { mutableStateOf("") }
    var showNewPollComposer by remember { mutableStateOf(false) }
    var chatText by remember { mutableStateOf("") }
    var chatBlock by remember { mutableStateOf<String?>(null) }
    var showEndConfirm by remember { mutableStateOf(false) }
    var elapsedSeconds by remember(state.startedAtMs) {
        val base = state.startedAtMs ?: System.currentTimeMillis()
        mutableLongStateOf(((System.currentTimeMillis() - base) / 1000L).coerceAtLeast(0L))
    }

    LaunchedEffect(state.startedAtMs, state.active) {
        val base = state.startedAtMs ?: System.currentTimeMillis()
        while (state.active) {
            elapsedSeconds = ((System.currentTimeMillis() - base) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val mirrorActive = state.cameraFront && state.mirrorFrontPreview
    val visibleStudents = state.room.visibleStudents
    val raisedHands = remember(visibleStudents) {
        visibleStudents.filter { it.handRaised }.sortedBy { it.handPosition ?: Int.MAX_VALUE }
    }
    val filteredStudents = remember(visibleStudents, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) visibleStudents
        else visibleStudents.filter { it.name.contains(q, ignoreCase = true) }
    }
    val speakingLabel = remember(state.activeSpeakers, state.micOn, teacherName) {
        val remote = state.activeSpeakers.firstOrNull { !it.startsWith("teacher-") }
        when {
            remote != null -> "Speaking: $remote"
            state.micOn -> "Speaking: ${teacherName.ifBlank { "Teacher" }}"
            else -> "Mic Muted · Listening"
        }
    }
    val reactionCounts = remember(state.reactions) {
        val counts = linkedMapOf<String, Int>()
        state.reactions.forEach { item ->
            val emoji = item.substringAfterLast(' ').ifBlank { item }
            counts[emoji] = (counts[emoji] ?: 0) + 1
        }
        counts.entries.take(3).map { "${it.key} ${it.value}" }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Compact White Top Bar (matching Stitch Screen 3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1F5F9))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ArrowBack, "Back to Class Home", tint = Color(0xFF0F172A), modifier = Modifier.size(16.dp))
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFFEE2E2))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFDC2626)))
                    Text(
                        text = "LIVE · ${formatDuration(elapsedSeconds)}",
                        color = Color(0xFFB91C1C),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = listOf(classroomName, subject).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Live Class" },
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Group, null, tint = Color(0xFF2E2466), modifier = Modifier.size(15.dp))
                    Text(
                        text = "${visibleStudents.size} / ${state.seatCap} Students",
                        color = Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (state.room.roomLocked) Color(0xFFFEF3C7) else Color.White)
                        .border(
                            1.dp,
                            if (state.room.roomLocked) Color(0xFFF59E0B) else Color(0xFFE2E8F0),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable(onClick = viewModel::toggleRoomLocked)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (state.room.roomLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = if (state.room.roomLocked) Color(0xFFA75B05) else Color(0xFF627188),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (state.room.roomLocked) "Locked" else "Lock Room",
                        color = if (state.room.roomLocked) Color(0xFFA75B05) else Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (state.room.chatEnabled) Color(0xFFDCFCE7) else Color(0xFFF1F5F9))
                        .clickable(onClick = viewModel::toggleChatEnabled)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = null,
                        tint = if (state.room.chatEnabled) Color(0xFF11803A) else Color(0xFF627188),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (state.room.chatEnabled) "Chat On" else "Chat Off",
                        color = if (state.room.chatEnabled) Color(0xFF11803A) else Color(0xFF627188),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFF26A1B), Color(0xFF2E2466))))
                        .clickable(onClick = onOpenWhiteboard)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Draw, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Open Whiteboard", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFDC2626))
                        .clickable { showEndConfirm = true }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.CallEnd, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("End Class", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // 2. Main Two-Column Stage (62%) + Console (38%)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 820.dp
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    StageBroadcastCard(
                        state = state,
                        cameraTrack = cameraTrack,
                        mirrorActive = mirrorActive,
                        speakingLabel = speakingLabel,
                        reactionCounts = reactionCounts,
                        onShareBoard = onShareBoard,
                        onAnnotateLiveCam = onAnnotateLiveCam,
                        onEndClick = { showEndConfirm = true },
                        viewModel = viewModel,
                        modifier = Modifier.weight(0.62f)
                    )
                    ClassroomConsoleCard(
                        state = state,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        searchQuery = searchQuery,
                        onSearchQuery = { searchQuery = it },
                        filteredStudents = filteredStudents,
                        raisedHands = raisedHands,
                        pollQuestion = pollQuestion,
                        onPollQuestion = { pollQuestion = it },
                        pollOptionA = pollOptionA,
                        onPollOptionA = { pollOptionA = it },
                        pollOptionB = pollOptionB,
                        onPollOptionB = { pollOptionB = it },
                        pollOptionC = pollOptionC,
                        onPollOptionC = { pollOptionC = it },
                        showNewPollComposer = showNewPollComposer,
                        onShowNewPollComposer = { showNewPollComposer = it },
                        chatText = chatText,
                        onChatText = { chatText = it; chatBlock = null },
                        chatBlock = chatBlock,
                        onChatBlock = { chatBlock = it },
                        viewModel = viewModel,
                        modifier = Modifier.weight(0.38f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StageBroadcastCard(
                        state = state,
                        cameraTrack = cameraTrack,
                        mirrorActive = mirrorActive,
                        speakingLabel = speakingLabel,
                        reactionCounts = reactionCounts,
                        onShareBoard = onShareBoard,
                        onAnnotateLiveCam = onAnnotateLiveCam,
                        onEndClick = { showEndConfirm = true },
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ClassroomConsoleCard(
                        state = state,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        searchQuery = searchQuery,
                        onSearchQuery = { searchQuery = it },
                        filteredStudents = filteredStudents,
                        raisedHands = raisedHands,
                        pollQuestion = pollQuestion,
                        onPollQuestion = { pollQuestion = it },
                        pollOptionA = pollOptionA,
                        onPollOptionA = { pollOptionA = it },
                        pollOptionB = pollOptionB,
                        onPollOptionB = { pollOptionB = it },
                        pollOptionC = pollOptionC,
                        onPollOptionC = { pollOptionC = it },
                        showNewPollComposer = showNewPollComposer,
                        onShowNewPollComposer = { showNewPollComposer = it },
                        chatText = chatText,
                        onChatText = { chatText = it; chatBlock = null },
                        chatBlock = chatBlock,
                        onChatBlock = { chatBlock = it },
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text("End Live Class?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will disconnect all ${visibleStudents.size} student(s) and stop broadcasting the panel camera, mic, and board.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndConfirm = false
                        viewModel.endClass()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("End Class", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StageBroadcastCard(
    state: LiveClassUiState,
    cameraTrack: VideoTrack?,
    mirrorActive: Boolean,
    speakingLabel: String,
    reactionCounts: List<String>,
    onShareBoard: () -> Unit,
    onAnnotateLiveCam: () -> Unit,
    onEndClick: () -> Unit,
    viewModel: LiveClassViewModel,
    modifier: Modifier = Modifier
) {
    val remoteStudents by viewModel.remoteStudentVideos.collectAsState()
    val spotlight = remoteStudents.entries.firstOrNull { (studentId, _) ->
        state.activeSpeakers.any { it.contains(studentId) }
    } ?: remoteStudents.entries.firstOrNull()
    val spotlightName = spotlight?.let { (studentId, _) ->
        state.room.visibleStudents.firstOrNull { it.studentId == studentId }?.name ?: "Student"
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (state.screenOn) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(Icons.Default.PresentToAll, null, tint = Color(0xFFF26A1B), modifier = Modifier.size(44.dp))
                    Text(
                        text = "Broadcasting Whiteboard Screen Live",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Open Whiteboard to draw while students watch in real time",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp
                    )
                }
                if (cameraTrack != null && state.cameraOn) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .width(190.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                    ) {
                        LiveKitVideoSurface(
                            track = cameraTrack,
                            mirror = mirrorActive,
                            preparePreview = { renderer, mirror -> viewModel.preparePreview(renderer, mirror) },
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = if (state.cameraFront) "Front Cam" else "Teacher Cam · Un-mirrored",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xCC0F172A))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            } else if (cameraTrack != null && state.cameraOn) {
                LiveKitVideoSurface(
                    track = cameraTrack,
                    mirror = mirrorActive,
                    preparePreview = { renderer, mirror -> viewModel.preparePreview(renderer, mirror) },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC0F172A))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (state.cameraFront) "Front Cam · ${if (mirrorActive) "Mirrored" else "Un-mirrored"}" else "Teacher Cam · Un-mirrored",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VideocamOff, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(40.dp))
                    Text(
                        text = "Camera is off · Tap Camera or Share Board below",
                        color = Color(0xFFCBD5E1),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            spotlight?.let { (_, track) ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .width(160.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.dp, Color(0xFF34D399), RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A))
                ) {
                    LiveKitVideoSurface(
                        track = track,
                        mirror = false,
                        preparePreview = { renderer, mirror -> viewModel.preparePreview(renderer, mirror) },
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = spotlightName ?: "Student",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xCC0F172A))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Bottom-left speaking pill
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xD90F172A))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (state.micOn || state.activeSpeakers.isNotEmpty()) Color(0xFF22C55E) else Color(0xFF94A3B8))
                )
                Text(
                    text = speakingLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Bottom-right reactions
            if (reactionCounts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reactionCounts.forEach { badge ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xD90F172A))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(text = badge, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Centered Floating Control Dock
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockControlChip(
                    icon = if (state.micOn) Icons.Default.Mic else Icons.Default.MicOff,
                    label = if (state.micOn) "Mic On" else "Mic Off",
                    tint = if (state.micOn) Color(0xFF11803A) else Color(0xFFDC2626),
                    highlighted = false,
                    onClick = viewModel::toggleMic
                )
                DockControlChip(
                    icon = if (state.cameraOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    label = if (state.cameraOn) "Camera On" else "Camera Off",
                    tint = if (state.cameraOn) Color(0xFF11803A) else Color(0xFFDC2626),
                    highlighted = false,
                    onClick = viewModel::toggleCamera
                )
                DockControlChip(
                    icon = Icons.Default.Cameraswitch,
                    label = if (state.cameraFront) "Front Cam" else "Back Cam",
                    tint = Color(0xFF627188),
                    highlighted = false,
                    onClick = viewModel::flipCamera
                )
                DockControlChip(
                    icon = Icons.Default.BluetoothAudio,
                    label = if (state.bluetoothMic) "Bluetooth" else "Panel Mic",
                    tint = Color(0xFF2E2466),
                    highlighted = state.bluetoothMic,
                    onClick = viewModel::toggleBluetoothMic
                )
                DockControlChip(
                    icon = Icons.Default.PresentToAll,
                    label = if (state.screenOn) "Sharing Board" else "Share Board",
                    tint = Color(0xFFF26A1B),
                    highlighted = state.screenOn,
                    onClick = onShareBoard
                )
                DockControlChip(
                    icon = Icons.Default.Gesture,
                    label = "Annotate Live Cam",
                    tint = Color(0xFFF26A1B),
                    highlighted = state.annotateLiveCamera,
                    onClick = onAnnotateLiveCam
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                        .clickable(onClick = onEndClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CallEnd, "End Class", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun DockControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (highlighted) Color(0xFFFFF7ED) else Color.White)
            .border(1.dp, if (highlighted) Color(0xFFFDBA74) else Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            color = if (highlighted) Color(0xFFBA4A00) else Color(0xFF0F172A),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ClassroomConsoleCard(
    state: LiveClassUiState,
    selectedTab: LiveConsoleTab,
    onSelectTab: (LiveConsoleTab) -> Unit,
    searchQuery: String,
    onSearchQuery: (String) -> Unit,
    filteredStudents: List<com.avitrisphare.whiteboard.domain.live.LiveStudent>,
    raisedHands: List<com.avitrisphare.whiteboard.domain.live.LiveStudent>,
    pollQuestion: String,
    onPollQuestion: (String) -> Unit,
    pollOptionA: String,
    onPollOptionA: (String) -> Unit,
    pollOptionB: String,
    onPollOptionB: (String) -> Unit,
    pollOptionC: String,
    onPollOptionC: (String) -> Unit,
    showNewPollComposer: Boolean,
    onShowNewPollComposer: (Boolean) -> Unit,
    chatText: String,
    onChatText: (String) -> Unit,
    chatBlock: String?,
    onChatBlock: (String?) -> Unit,
    viewModel: LiveClassViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Segmented Pill Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF1F5F9))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                LiveConsoleTab.PEOPLE to "People (${state.room.visibleStudents.size})",
                LiveConsoleTab.HANDS to "Hands (${raisedHands.size})",
                LiveConsoleTab.POLLS to "Polls",
                LiveConsoleTab.CHAT to "Chat",
                LiveConsoleTab.BOARDS to "Boards",
                LiveConsoleTab.PICK to "Pick"
            ).forEach { (tab, title) ->
                val active = selectedTab == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) Color(0xFF2E2466) else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (active) Color.White else Color(0xFF627188),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        when (selectedTab) {
            LiveConsoleTab.PEOPLE -> {
                val remoteStudents by viewModel.remoteStudentVideos.collectAsState()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQuery,
                        placeholder = { Text("Search ${state.room.visibleStudents.size} students...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (state.room.studentsCanPublishCamera) Color(0xFFDCFCE7) else Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                            .clickable(onClick = viewModel::toggleStudentCameras)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (state.room.studentsCanPublishCamera) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            null,
                            tint = if (state.room.studentsCanPublishCamera) Color(0xFF11803A) else Color(0xFF627188),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (state.room.studentsCanPublishCamera) "Cams On" else "Allow Cams",
                            color = if (state.room.studentsCanPublishCamera) Color(0xFF11803A) else Color(0xFF0F172A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                            .clickable(onClick = viewModel::muteAll)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.MicOff, null, tint = Color(0xFFB91C1C), modifier = Modifier.size(15.dp))
                        Text("Mute All", color = Color(0xFFB91C1C), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (filteredStudents.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Group, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(28.dp))
                        Text(
                            text = if (state.room.visibleStudents.isEmpty()) "No students in the meeting yet" else "No matching students",
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Students joining from the student app appear here automatically (up to ${state.seatCap} seats).",
                            color = Color(0xFF627188),
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredStudents.forEach { student ->
                            val studentCamera = remoteStudents[student.studentId]
                            val isSpeaking = state.activeSpeakers.any { it.contains(student.studentId) || it.equals(student.name, ignoreCase = true) }
                            val statusText = when {
                                isSpeaking && student.handRaised -> "Speaking · Hand #${student.handPosition ?: 1}"
                                isSpeaking -> "Speaking"
                                student.handRaised -> "Hand Raised #${student.handPosition ?: 1}"
                                student.canSpeak -> "Mic Allowed"
                                else -> "Listening"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (student.handRaised) Color(0xFFF26A1B) else Color(0xFF2E2466)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (studentCamera != null) {
                                            LiveKitVideoSurface(
                                                track = studentCamera,
                                                mirror = false,
                                                preparePreview = { renderer, mirror -> viewModel.preparePreview(renderer, mirror) },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(initialsOf(student.name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                    Column {
                                        Text(student.name, color = Color(0xFF0F172A), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (student.handRaised && !student.canSpeak) Color(0xFFFEF3C7) else Color(0xFFDCFCE7))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = statusText,
                                                color = if (student.handRaised && !student.canSpeak) Color(0xFFA75B05) else Color(0xFF11803A),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!student.cameraAllowed && !state.room.studentsCanPublishCamera) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0xFF0F172A))
                                                .clickable { viewModel.allowCamera(student.studentId) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text("Allow Cam", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (student.canSpeak) Color(0xFFFEE2E2) else Color(0xFFF26A1B))
                                            .clickable {
                                                if (student.canSpeak) viewModel.mute(student.studentId)
                                                else viewModel.allowMic(student.studentId)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = if (student.canSpeak) "Mute" else "Allow Mic",
                                            color = if (student.canSpeak) Color(0xFFB91C1C) else Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                                            .clickable { onSelectTab(LiveConsoleTab.BOARDS) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.CoPresent, "View Board", tint = Color(0xFF0F172A), modifier = Modifier.size(15.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                                            .clickable { viewModel.kickStudent(student.studentId) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PersonRemove, "Remove Student", tint = Color(0xFFB91C1C), modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LiveConsoleTab.HANDS -> {
                if (raisedHands.isEmpty()) {
                    Text("No students have raised their hand yet.", color = Color(0xFF627188), fontSize = 13.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        raisedHands.forEach { student ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("#${student.handPosition ?: 1} ${student.name}", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(if (student.canSpeak) "Mic On" else "Waiting", color = Color(0xFFA75B05), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.callHand(student.studentId) },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E2466))
                                    ) { Text("Call", fontSize = 12.sp) }
                                    Button(
                                        onClick = { viewModel.allowMic(student.studentId) },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF26A1B))
                                    ) { Text("Allow Mic", fontSize = 12.sp) }
                                    Button(
                                        onClick = { viewModel.allowCamera(student.studentId) },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A))
                                    ) { Text("Allow Cam", fontSize = 12.sp) }
                                    OutlinedButton(
                                        onClick = { viewModel.dismissHand(student.studentId) },
                                        shape = RoundedCornerShape(999.dp)
                                    ) { Text("Lower", fontSize = 12.sp) }
                                }
                            }
                        }
                    }
                }
            }

            LiveConsoleTab.POLLS -> {
                val poll = state.room.poll
                if (poll != null && !showNewPollComposer) {
                    LivePollResultsCard(
                        poll = poll,
                        onClosePoll = viewModel::closePoll,
                        onNewPoll = { onShowNewPollComposer(true) }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pollQuestion,
                            onValueChange = onPollQuestion,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Poll Question") }
                        )
                        OutlinedTextField(
                            value = pollOptionA,
                            onValueChange = onPollOptionA,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Option A") }
                        )
                        OutlinedTextField(
                            value = pollOptionB,
                            onValueChange = onPollOptionB,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Option B") }
                        )
                        OutlinedTextField(
                            value = pollOptionC,
                            onValueChange = onPollOptionC,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Option C (Optional)") }
                        )
                        Button(
                            onClick = {
                                val q = pollQuestion.trim().ifEmpty { "Ready to move on?" }
                                val opts = listOf(pollOptionA, pollOptionB, pollOptionC)
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                if (opts.size >= 2) {
                                    viewModel.createPoll(q, opts)
                                    onShowNewPollComposer(false)
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF26A1B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Launch Live Poll", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            LiveConsoleTab.CHAT -> {
                chatBlock?.let { Text(it, color = Color(0xFFDC2626), fontSize = 12.sp) }
                if (!state.room.chatEnabled) {
                    Text("Student chat is currently disabled by host.", color = Color(0xFFA75B05), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                if (state.room.chat.isEmpty()) {
                    Text("No messages yet.", color = Color(0xFF627188), fontSize = 13.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.room.chat.takeLast(8).forEach { line ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${line.name}: ", fontWeight = FontWeight.Bold, color = Color(0xFF2E2466), fontSize = 12.sp)
                                Text(line.text, color = Color(0xFF0F172A), fontSize = 12.sp)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatText,
                        onValueChange = onChatText,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Message class") }
                    )
                    Button(
                        onClick = {
                            val msg = chatText.trim()
                            if (msg.isEmpty()) return@Button
                            onChatText("")
                            viewModel.sendChat(msg) { reason ->
                                onChatBlock(reason)
                                onChatText(msg)
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF26A1B))
                    ) { Text("Send", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }

            LiveConsoleTab.BOARDS -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (state.boardsOpen) viewModel.closeStudentBoards() else viewModel.openStudentBoards() },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (state.boardsOpen) Color(0xFF2E2466) else Color(0xFFF26A1B))
                    ) { Text(if (state.boardsOpen) "Close Boards" else "Open Student Boards", fontSize = 12.sp) }

                    OutlinedButton(
                        onClick = { if (state.collabOpen) viewModel.closeCollab() else viewModel.openCollab() },
                        shape = RoundedCornerShape(999.dp)
                    ) { Text(if (state.collabOpen) "Close Collab Canvas" else "Collab Canvas", fontSize = 12.sp) }
                }

                if (state.boardNames.isEmpty()) {
                    Text("Open student boards to let students draw and submit canvases.", color = Color(0xFF627188), fontSize = 12.sp)
                } else {
                    state.boardNames.forEach { (studentId, studentName) ->
                        val showing = state.broadcastStudentId == studentId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(studentName, color = Color(0xFF0F172A), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            TextButton(onClick = { viewModel.broadcastBoard(if (showing) null else studentId) }) {
                                Text(if (showing) "Stop Broadcast" else "Broadcast", color = Color(0xFFF26A1B))
                            }
                        }
                    }
                }
            }

            LiveConsoleTab.PICK -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::pickStudent,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF26A1B))
                    ) { Text("Pick Random Student", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }

                    OutlinedButton(
                        onClick = { viewModel.setReactionsEnabled(!state.reactionsEnabled) },
                        shape = RoundedCornerShape(999.dp)
                    ) { Text(if (state.reactionsEnabled) "Reactions On" else "Reactions Off", fontSize = 12.sp) }
                }
                state.pickedName?.let { picked ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFF7ED))
                            .border(1.dp, Color(0xFFFDBA74), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text("Selected: $picked", color = Color(0xFFBA4A00), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
                if (state.reactions.isEmpty()) {
                    Text("Student emoji reactions appear here.", color = Color(0xFF627188), fontSize = 12.sp)
                } else {
                    state.reactions.takeLast(5).forEach { line ->
                        Text(line, color = Color(0xFF0F172A), fontSize = 12.sp)
                    }
                }
            }
        }

        // Secondary Summary Cards Below Console (when viewing People tab)
        if (selectedTab == LiveConsoleTab.PEOPLE) {
            raisedHands.firstOrNull()?.let { lead ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Hands Queue", color = Color(0xFF627188), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("#${lead.handPosition ?: 1} ${lead.name}", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF2E2466))
                                .clickable { viewModel.callHand(lead.studentId) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) { Text("Call", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFF26A1B))
                                .clickable { viewModel.allowMic(lead.studentId) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) { Text("Allow Mic", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                                .clickable { viewModel.dismissHand(lead.studentId) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) { Text("Lower", color = Color(0xFF627188), fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }

            state.room.poll?.let { activePoll ->
                LivePollResultsCard(
                    poll = activePoll,
                    onClosePoll = viewModel::closePoll,
                    onNewPoll = {
                        onSelectTab(LiveConsoleTab.POLLS)
                        onShowNewPollComposer(true)
                    }
                )
            }
        }

        // Status Footer Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FooterChip("Chat Shield Active", Color(0xFFDCFCE7), Color(0xFF11803A))
            FooterChip("${state.boardNames.size} Student Boards", Color(0xFFF4EEFF), Color(0xFF2E2466))
            FooterChip(if (state.pickedName != null) "Picked ${state.pickedName}" else "Fair Picker Ready", Color(0xFFFFEDE6), Color(0xFFBA4A00))
        }
    }
}

@Composable
private fun LivePollResultsCard(
    poll: com.avitrisphare.whiteboard.domain.live.LivePoll,
    onClosePoll: () -> Unit,
    onNewPoll: () -> Unit
) {
    val totalVotes = poll.options.sumOf { it.votes }.coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(poll.question, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
            if (poll.isOpen) {
                Text(
                    text = "Close Poll",
                    color = Color(0xFFB91C1C),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                        .clickable(onClick = onClosePoll)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            } else {
                Text(
                    text = "New Poll",
                    color = Color(0xFFF26A1B),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFFDBA74), RoundedCornerShape(999.dp))
                        .clickable(onClick = onNewPoll)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        poll.options.forEachIndexed { idx, opt ->
            val pct = (opt.votes * 100f / totalVotes).toInt()
            val barColor = if (idx % 2 == 0) Color(0xFFF26A1B) else Color(0xFF2E2466)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(opt.text, color = Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("$pct% (${opt.votes})", color = Color(0xFF627188), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFE2E8F0))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((opt.votes.toFloat() / totalVotes).coerceIn(0f, 1f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterChip(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text = text, color = fg, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

internal fun formatDuration(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
internal fun LiveKitVideoSurface(
    track: VideoTrack,
    mirror: Boolean,
    preparePreview: (TextureViewRenderer, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var renderer by remember { mutableStateOf<TextureViewRenderer?>(null) }
    var attachedTrack by remember { mutableStateOf<VideoTrack?>(null) }
    AndroidView(
        factory = { ctx ->
            TextureViewRenderer(ctx).also {
                preparePreview(it, mirror)
                renderer = it
            }
        },
        modifier = modifier,
        update = { view ->
            view.setMirror(mirror)
            if (attachedTrack !== track) {
                attachedTrack?.let { prev ->
                    try {
                        prev.removeRenderer(view)
                    } catch (_: Exception) {
                    }
                }
                track.addRenderer(view)
                attachedTrack = track
            }
        }
    )
    DisposableEffect(track) {
        onDispose {
            renderer?.let { view ->
                try {
                    track.removeRenderer(view)
                } catch (_: Exception) {
                    // Track may already be released.
                }
                view.release()
            }
        }
    }
}

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "T"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}
