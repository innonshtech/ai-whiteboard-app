package com.avitrisphare.whiteboard.presentation.virtuallab

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabCatalogEntry
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostCommand
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostEvent
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabObservationRow
import kotlinx.coroutines.launch

private val HostBg = Color(0xFF0B1120)
private val HostSurface = Color(0xFF111827)
private val HostCard = Color(0xFF1E293B)
private val HostBorder = Color(0xFF334155)
private val HostInk = Color(0xFFF8FAFC)
private val HostMuted = Color(0xFF94A3B8)
private val HostAccent = Color(0xFF38BDF8)

@Composable
fun VirtualLabHostScreen(
    labId: String,
    initialTeacherMode: Boolean = false,
    source: String = "library",
    onBack: () -> Unit,
    onInsertObservationSummaryToBoard: ((String) -> Unit)? = null,
    onOpenNotebookNote: ((String) -> Unit)? = null,
    viewModel: VirtualLabViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Instructions, 1 = Observations
    var showProjectionTablePeek by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    BackHandler {
        if (state.isTeacherMode) {
            showProjectionTablePeek = false
            viewModel.setTeacherMode(false)
        } else {
            onBack()
        }
    }

    val hasExternalDisplay = remember(context) {
        runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            (dm?.displays?.size ?: 1) > 1
        }.getOrDefault(false)
    }

    LaunchedEffect(labId, initialTeacherMode) {
        viewModel.openLab(labId = labId, teacherMode = initialTeacherMode, source = source)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.closeActiveLab()
        }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(webViewRef) {
        val web = webViewRef ?: return@LaunchedEffect
        viewModel.commands.collect { cmd ->
            VirtualLabWebViewBridge.sendCommand(web, cmd)
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    webViewRef?.onPause()
                    viewModel.pauseSimulation()
                }
                Lifecycle.Event.ON_RESUME -> {
                    webViewRef?.onResume()
                    viewModel.resumeSimulation()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activeLab = state.activeLab

    fun exportCsvAndShare() {
        scope.launch {
            val file = viewModel.exportCurrentCsv()
            if (file == null) {
                Toast.makeText(context, "Record at least one observation before exporting.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            runCatching {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${activeLab?.title ?: "Lab"} Observations")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, "Export Lab Observations"))
            }.onFailure {
                Toast.makeText(context, "CSV saved to ${file.name}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = HostBg
    ) {
        if (activeLab == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                if (state.errorMessage != null) {
                    LabErrorCard(
                        message = state.errorMessage ?: "Lab unavailable",
                        onRetry = { viewModel.openLab(labId, initialTeacherMode, source) },
                        onBack = onBack
                    )
                } else {
                    CircularProgressIndicator(color = HostAccent)
                }
            }
            return@Surface
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            if (!state.isTeacherMode) {
                HostTopBar(
                    lab = activeLab,
                    loadDurationMs = state.loadDurationMs,
                    observationCount = state.observations.size,
                    isSaving = state.isSaving,
                    hasExternalDisplay = hasExternalDisplay,
                    canInsertToBoard = onInsertObservationSummaryToBoard != null,
                    onBack = onBack,
                    onReset = { viewModel.resetLab() },
                    onEnterProjectMode = { viewModel.setTeacherMode(true) },
                    onSaveObservations = {
                        val summary = viewModel.buildBoardSummaryText()
                        if (onInsertObservationSummaryToBoard != null && summary != null) {
                            viewModel.saveObservationsToNotebook(createWhiteboardNote = false) {
                                onInsertObservationSummaryToBoard(summary)
                            }
                        } else {
                            viewModel.saveObservationsToNotebook(createWhiteboardNote = true) { saved ->
                                val noteId = saved.linkedNoteId
                                if (noteId != null && onOpenNotebookNote != null) {
                                    // Keep user in lab; toast confirms saved to Whiteboard Notebook
                                }
                            }
                        }
                    }
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val wideLayout = maxWidth >= 860.dp && !state.isTeacherMode

                if (state.isTeacherMode) {
                    // Full-screen simulation for classroom projection
                    Box(modifier = Modifier.fillMaxSize()) {
                        SimulationWebViewPane(
                            lab = activeLab,
                            teacherMode = true,
                            reloadNonce = reloadNonce,
                            isLoading = state.isLoading,
                            errorMessage = state.errorMessage,
                            onWebViewReady = { webViewRef = it },
                            onPageStarted = { viewModel.onWebPageStarted() },
                            onPageFinished = { viewModel.onWebPageFinished() },
                            onLoadFailed = { viewModel.onWebLoadFailed(it) },
                            onHostEvent = { viewModel.onHostEvent(it) },
                            onRetry = {
                                viewModel.retryLoad()
                                reloadNonce++
                            },
                            onBack = onBack,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Minimal Teacher Projection Floating Controls
                        ProjectionHudBar(
                            labTitle = activeLab.title,
                            observationCount = state.observations.size,
                            hasExternalDisplay = hasExternalDisplay,
                            onReset = { viewModel.resetLab() },
                            onCapture = { viewModel.triggerObservationCapture() },
                            onToggleTablePeek = { showProjectionTablePeek = !showProjectionTablePeek },
                            onExitProjection = {
                                showProjectionTablePeek = false
                                viewModel.setTeacherMode(false)
                            },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                        )

                        if (showProjectionTablePeek) {
                            val peekCompact = this@BoxWithConstraints.maxWidth < 680.dp
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .fillMaxWidth(if (peekCompact) 0.94f else 0.55f)
                                    .height(if (peekCompact) 240.dp else 290.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = HostSurface.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, HostBorder),
                                shadowElevation = 16.dp
                            ) {
                                Column(Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Class Observations (${state.observations.size})",
                                            color = HostInk,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { showProjectionTablePeek = false },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Close", tint = HostMuted)
                                        }
                                    }
                                    Divider(color = HostBorder)
                                    ObservationTablePanel(
                                        lab = activeLab,
                                        rows = state.observations,
                                        isSaving = state.isSaving,
                                        canInsertToBoard = onInsertObservationSummaryToBoard != null,
                                        onCaptureRow = { viewModel.triggerObservationCapture() },
                                        onUpdateNote = { id, note -> viewModel.updateObservationNote(id, note) },
                                        onDeleteRow = { viewModel.deleteObservationRow(it) },
                                        onClearAll = { viewModel.clearObservations() },
                                        onSave = {
                                            val summary = viewModel.buildBoardSummaryText()
                                            if (onInsertObservationSummaryToBoard != null && summary != null) {
                                                viewModel.saveObservationsToNotebook(createWhiteboardNote = false) {
                                                    onInsertObservationSummaryToBoard(summary)
                                                }
                                            } else {
                                                viewModel.saveObservationsToNotebook(createWhiteboardNote = true)
                                            }
                                        },
                                        onExportCsv = { exportCsvAndShare() },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                } else if (wideLayout) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        SimulationWebViewPane(
                            lab = activeLab,
                            teacherMode = false,
                            reloadNonce = reloadNonce,
                            isLoading = state.isLoading,
                            errorMessage = state.errorMessage,
                            onWebViewReady = { webViewRef = it },
                            onPageStarted = { viewModel.onWebPageStarted() },
                            onPageFinished = { viewModel.onWebPageFinished() },
                            onLoadFailed = { viewModel.onWebLoadFailed(it) },
                            onHostEvent = { viewModel.onHostEvent(it) },
                            onRetry = {
                                viewModel.retryLoad()
                                reloadNonce++
                            },
                            onBack = onBack,
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight()
                        )

                        SideWorkbenchPanel(
                            lab = activeLab,
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            checkedSteps = state.checkedSteps,
                            onToggleStep = { viewModel.toggleStepChecked(it) },
                            onApplyPreset = { viewModel.applyPreset(it) },
                            observations = state.observations,
                            isSaving = state.isSaving,
                            lastSavedNoteId = state.lastSavedNoteId,
                            canInsertToBoard = onInsertObservationSummaryToBoard != null,
                            onCaptureRow = { viewModel.triggerObservationCapture() },
                            onUpdateNote = { id, note -> viewModel.updateObservationNote(id, note) },
                            onDeleteRow = { viewModel.deleteObservationRow(it) },
                            onClearAll = { viewModel.clearObservations() },
                            onSave = {
                                val summary = viewModel.buildBoardSummaryText()
                                if (onInsertObservationSummaryToBoard != null && summary != null) {
                                    viewModel.saveObservationsToNotebook(createWhiteboardNote = false) {
                                        onInsertObservationSummaryToBoard(summary)
                                    }
                                } else {
                                    viewModel.saveObservationsToNotebook(createWhiteboardNote = true)
                                }
                            },
                            onExportCsv = { exportCsvAndShare() },
                            onOpenSavedNote = onOpenNotebookNote,
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        SimulationWebViewPane(
                            lab = activeLab,
                            teacherMode = false,
                            reloadNonce = reloadNonce,
                            isLoading = state.isLoading,
                            errorMessage = state.errorMessage,
                            onWebViewReady = { webViewRef = it },
                            onPageStarted = { viewModel.onWebPageStarted() },
                            onPageFinished = { viewModel.onWebPageFinished() },
                            onLoadFailed = { viewModel.onWebLoadFailed(it) },
                            onHostEvent = { viewModel.onHostEvent(it) },
                            onRetry = {
                                viewModel.retryLoad()
                                reloadNonce++
                            },
                            onBack = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.56f)
                        )

                        SideWorkbenchPanel(
                            lab = activeLab,
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            checkedSteps = state.checkedSteps,
                            onToggleStep = { viewModel.toggleStepChecked(it) },
                            onApplyPreset = { viewModel.applyPreset(it) },
                            observations = state.observations,
                            isSaving = state.isSaving,
                            lastSavedNoteId = state.lastSavedNoteId,
                            canInsertToBoard = onInsertObservationSummaryToBoard != null,
                            onCaptureRow = { viewModel.triggerObservationCapture() },
                            onUpdateNote = { id, note -> viewModel.updateObservationNote(id, note) },
                            onDeleteRow = { viewModel.deleteObservationRow(it) },
                            onClearAll = { viewModel.clearObservations() },
                            onSave = {
                                val summary = viewModel.buildBoardSummaryText()
                                if (onInsertObservationSummaryToBoard != null && summary != null) {
                                    viewModel.saveObservationsToNotebook(createWhiteboardNote = false) {
                                        onInsertObservationSummaryToBoard(summary)
                                    }
                                } else {
                                    viewModel.saveObservationsToNotebook(createWhiteboardNote = true)
                                }
                            },
                            onExportCsv = { exportCsvAndShare() },
                            onOpenSavedNote = onOpenNotebookNote,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.44f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HostTopBar(
    lab: VirtualLabCatalogEntry,
    loadDurationMs: Long?,
    observationCount: Int,
    isSaving: Boolean,
    hasExternalDisplay: Boolean,
    canInsertToBoard: Boolean,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onEnterProjectMode: () -> Unit,
    onSaveObservations: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(HostSurface)
            .border(1.dp, HostBorder)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val compactBar = maxWidth < 720.dp
        if (compactBar) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = HostInk)
                    }
                    Text(
                        text = lab.title,
                        color = HostInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(lab.subject.badgeBgHex))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = lab.subject.displayName,
                            color = Color(lab.subject.accentHex),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF064E3B))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Default.OfflineBolt, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(11.dp))
                            Text(
                                text = if (loadDurationMs != null) "${loadDurationMs}ms" else "Offline",
                                color = Color(0xFF6EE7B7),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        border = BorderStroke(1.dp, HostBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = HostMuted, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = HostInk, fontSize = 12.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onEnterProjectMode,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Icon(Icons.Default.Fullscreen, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Project", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = onSaveObservations,
                        enabled = !isSaving && observationCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF059669),
                            disabledContainerColor = Color(0xFF1E293B)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1.3f).height(34.dp)
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (canInsertToBoard) "Add ($observationCount)" else "Save ($observationCount)",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = HostInk)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = lab.title,
                            color = HostInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(lab.subject.badgeBgHex))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = lab.subject.displayName,
                                color = Color(lab.subject.accentHex),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF064E3B))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.OfflineBolt,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (loadDurationMs != null) "Offline · ${loadDurationMs}ms" else "Offline Ready",
                                    color = Color(0xFF6EE7B7),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (hasExternalDisplay) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF1E3A8A))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Cast, null, tint = HostAccent, modifier = Modifier.size(12.dp))
                                    Text("Display Connected", color = HostAccent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onReset,
                    border = BorderStroke(1.dp, HostBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = HostMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Reset", color = HostInk, fontSize = 12.sp)
                }

                Button(
                    onClick = onEnterProjectMode,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.Fullscreen, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Project", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onSaveObservations,
                    enabled = !isSaving && observationCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF059669),
                        disabledContainerColor = Color(0xFF1E293B)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (canInsertToBoard) "Add to Board ($observationCount)" else "Save ($observationCount)",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectionHudBar(
    labTitle: String,
    observationCount: Int,
    hasExternalDisplay: Boolean,
    onReset: () -> Unit,
    onCapture: () -> Unit,
    onToggleTablePeek: () -> Unit,
    onExitProjection: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = HostSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, HostBorder),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                if (hasExternalDisplay) Icons.Default.Cast else Icons.Default.Science,
                contentDescription = null,
                tint = HostAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Projecting: $labTitle",
                color = HostInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(4.dp))
            TextButton(
                onClick = onCapture,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("+ Record", color = Color(0xFF4ADE80), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = onToggleTablePeek,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("Table ($observationCount)", color = HostAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = onReset,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text("Reset", color = HostMuted, fontSize = 12.sp)
            }
            Button(
                onClick = onExitProjection,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(Icons.Default.FullscreenExit, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Exit Project", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SimulationWebViewPane(
    lab: VirtualLabCatalogEntry,
    teacherMode: Boolean,
    reloadNonce: Int,
    isLoading: Boolean,
    errorMessage: String?,
    onWebViewReady: (WebView) -> Unit,
    onPageStarted: () -> Unit,
    onPageFinished: () -> Unit,
    onLoadFailed: (String) -> Unit,
    onHostEvent: (VirtualLabHostEvent) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val targetUrl = remember(lab.id, lab.assetPath, reloadNonce) {
        VirtualLabAssetOrigin.buildLabUrl(lab.assetPath, teacherMode = teacherMode)
    }

    var webView by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                removeJavascriptInterface("VirtualLabHost")
                destroy()
            }
            webView = null
        }
    }

    Box(modifier = modifier.background(HostBg)) {
        AndroidView(
            factory = { viewCtx ->
                WebView(viewCtx).apply {
                    VirtualLabWebViewBridge.configure(
                        webView = this,
                        context = context.applicationContext,
                        onEvent = onHostEvent,
                        onPageStarted = onPageStarted,
                        onPageFinished = onPageFinished,
                        onLoadFailed = onLoadFailed
                    )
                    webView = this
                    onWebViewReady(this)
                }
            },
            update = { view ->
                if (view.tag != targetUrl) {
                    view.tag = targetUrl
                    view.loadUrl(targetUrl)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = isLoading && errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HostBg.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(color = HostAccent, strokeWidth = 3.dp)
                    Text(
                        text = "Loading ${lab.title}…",
                        color = HostInk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Running from bundled offline assets",
                        color = HostMuted,
                        fontSize = 12.sp
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .width(200.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = HostAccent,
                        trackColor = HostCard
                    )
                }
            }
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HostBg.copy(alpha = 0.96f)),
                contentAlignment = Alignment.Center
            ) {
                LabErrorCard(message = errorMessage, onRetry = onRetry, onBack = onBack)
            }
        }
    }
}

@Composable
private fun LabErrorCard(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HostSurface,
        border = BorderStroke(1.dp, HostBorder),
        modifier = Modifier.padding(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(40.dp))
            Text("Could not load lab", color = HostInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(message, color = HostMuted, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, HostBorder)) {
                    Text("Back to Library", color = HostInk)
                }
                Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = HostAccent)) {
                    Text("Retry", color = HostBg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SideWorkbenchPanel(
    lab: VirtualLabCatalogEntry,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    checkedSteps: Set<Int>,
    onToggleStep: (Int) -> Unit,
    onApplyPreset: (com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabPreset) -> Unit,
    observations: List<VirtualLabObservationRow>,
    isSaving: Boolean,
    lastSavedNoteId: String?,
    canInsertToBoard: Boolean,
    onCaptureRow: () -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onDeleteRow: (String) -> Unit,
    onClearAll: () -> Unit,
    onSave: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenSavedNote: ((String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(HostSurface)
            .border(1.dp, HostBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkbenchTabPill(
                icon = Icons.Default.MenuBook,
                label = "Instructions",
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                modifier = Modifier.weight(1f)
            )
            WorkbenchTabPill(
                icon = Icons.Default.TableChart,
                label = "Observations (${observations.size})",
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                modifier = Modifier.weight(1f)
            )
        }
        Divider(color = HostBorder)

        if (selectedTab == 0) {
            InstructionsPanel(
                lab = lab,
                checkedSteps = checkedSteps,
                onToggleStep = onToggleStep,
                onApplyPreset = onApplyPreset,
                onJumpToTable = { onSelectTab(1) },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            ObservationTablePanel(
                lab = lab,
                rows = observations,
                isSaving = isSaving,
                lastSavedNoteId = lastSavedNoteId,
                canInsertToBoard = canInsertToBoard,
                onCaptureRow = onCaptureRow,
                onUpdateNote = onUpdateNote,
                onDeleteRow = onDeleteRow,
                onClearAll = onClearAll,
                onSave = onSave,
                onExportCsv = onExportCsv,
                onOpenSavedNote = onOpenSavedNote,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun WorkbenchTabPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF1D4ED8) else HostCard)
            .border(1.dp, if (selected) HostAccent else HostBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) Color.White else HostMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color.White else HostInk,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InstructionsPanel(
    lab: VirtualLabCatalogEntry,
    checkedSteps: Set<Int>,
    onToggleStep: (Int) -> Unit,
    onApplyPreset: (com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabPreset) -> Unit,
    onJumpToTable: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = lab.description,
            color = HostMuted,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )

        if (lab.learningObjectives.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(HostCard)
                    .border(1.dp, HostBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Learning Objectives", color = HostAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                lab.learningObjectives.forEach { obj ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("•", color = HostAccent, fontWeight = FontWeight.Bold)
                        Text(obj, color = HostInk, fontSize = 12.5.sp, lineHeight = 17.sp)
                    }
                }
            }
        }

        if (lab.steps.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lab Procedure", color = HostInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                lab.steps.forEachIndexed { idx, step ->
                    val done = idx in checkedSteps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (done) Color(0xFF064E3B).copy(alpha = 0.55f) else HostCard)
                            .border(1.dp, if (done) Color(0xFF34D399) else HostBorder, RoundedCornerShape(10.dp))
                            .clickable { onToggleStep(idx) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (done) Color(0xFF10B981) else HostSurface)
                                .border(1.dp, if (done) Color(0xFF34D399) else HostBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            } else {
                                Text("${idx + 1}", color = HostMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = step,
                            color = if (done) Color(0xFFA7F3D0) else HostInk,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (lab.presets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick Classroom Scenarios", color = HostInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                lab.presets.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(HostCard)
                            .border(1.dp, HostBorder, RoundedCornerShape(10.dp))
                            .clickable { onApplyPreset(preset) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(preset.label, color = HostInk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            if (preset.description.isNotBlank()) {
                                Text(preset.description, color = HostMuted, fontSize = 11.sp)
                            }
                        }
                        Text("Apply", color = HostAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onJumpToTable,
            border = BorderStroke(1.dp, HostBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.TableChart, null, tint = HostAccent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("View Observation Table", color = HostInk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ObservationTablePanel(
    lab: VirtualLabCatalogEntry,
    rows: List<VirtualLabObservationRow>,
    isSaving: Boolean,
    lastSavedNoteId: String? = null,
    canInsertToBoard: Boolean,
    onCaptureRow: () -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onDeleteRow: (String) -> Unit,
    onClearAll: () -> Unit,
    onSave: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenSavedNote: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val horizScroll = rememberScrollState()
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onCaptureRow,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Capture", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            if (rows.isNotEmpty()) {
                TextButton(
                    onClick = onExportCsv,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.IosShare, null, tint = HostAccent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV", color = HostAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    onClick = onClearAll,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Clear", color = Color(0xFFF87171), fontSize = 12.sp)
                }
            }
        }

        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.TableChart, null, tint = HostMuted, modifier = Modifier.size(34.dp))
                    Text("No observations recorded yet", color = HostInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Adjust variables in the simulation and tap \"+ Record Observation\" or \"Capture\" above.",
                        color = HostMuted,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalScroll(horizScroll)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp)) {
                    // Header Row
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(HostCard)
                            .border(1.dp, HostBorder, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#", color = HostMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                        lab.observationColumns.forEach { col ->
                            val label = if (col.unit.isNotBlank()) "${col.label} (${col.unit})" else col.label
                            Text(
                                text = label,
                                color = HostAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(88.dp).padding(end = 6.dp)
                            )
                        }
                        Text("Notes", color = HostMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
                        Spacer(Modifier.width(32.dp))
                    }

                    LazyColumn(modifier = Modifier.fillMaxHeight()) {
                        itemsIndexed(rows, key = { _, r -> r.id }) { idx, row ->
                            Row(
                                modifier = Modifier
                                    .background(if (idx % 2 == 0) HostSurface else HostCard.copy(alpha = 0.45f))
                                    .border(0.5.dp, HostBorder.copy(alpha = 0.6f))
                                    .padding(vertical = 7.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}", color = HostMuted, fontSize = 12.sp, modifier = Modifier.width(30.dp))
                                lab.observationColumns.forEach { col ->
                                    Text(
                                        text = row.values[col.key]?.ifBlank { "—" } ?: "—",
                                        color = HostInk,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(88.dp).padding(end = 6.dp)
                                    )
                                }
                                BasicTextField(
                                    value = row.note,
                                    onValueChange = { onUpdateNote(row.id, it) },
                                    singleLine = true,
                                    cursorBrush = SolidColor(HostAccent),
                                    textStyle = TextStyle(color = HostInk, fontSize = 12.sp),
                                    modifier = Modifier
                                        .width(120.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(HostBg)
                                        .border(1.dp, HostBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    decorationBox = { inner ->
                                        if (row.note.isEmpty()) {
                                            Text("Add note…", color = HostMuted.copy(alpha = 0.7f), fontSize = 11.sp)
                                        }
                                        inner()
                                    }
                                )
                                IconButton(onClick = { onDeleteRow(row.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete row", tint = HostMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HostSurface)
                    .border(1.dp, HostBorder)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    modifier = Modifier.fillMaxWidth().height(38.dp)
                ) {
                    Text(
                        text = if (isSaving) "Saving…" else if (canInsertToBoard) "Insert Table onto Whiteboard" else "Save Observations to Notebook",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (lastSavedNoteId != null && onOpenSavedNote != null) {
                    TextButton(
                        onClick = { onOpenSavedNote(lastSavedNoteId) },
                        modifier = Modifier.fillMaxWidth().height(30.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Open Saved Lab Notebook →", color = HostAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
