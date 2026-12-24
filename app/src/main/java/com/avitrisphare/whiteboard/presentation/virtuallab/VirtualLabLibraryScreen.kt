package com.avitrisphare.whiteboard.presentation.virtuallab

import android.content.Intent
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabCatalogEntry
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSavedSession
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSubject
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LibBg = Color(0xFFF8FAFC)
private val LibCard = Color(0xFFFFFFFF)
private val LibInk = Color(0xFF0F172A)
private val LibMuted = Color(0xFF64748B)
private val LibBorder = Color(0xFFE2E8F0)
private val LibAccent = Color(0xFF2563EB)

@Composable
fun VirtualLabLibraryScreen(
    onBack: () -> Unit,
    onOpenLab: (labId: String, teacherMode: Boolean) -> Unit,
    onOpenNotebookNote: ((String) -> Unit)? = null,
    viewModel: VirtualLabViewModel = hiltViewModel()
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        color = LibBg
    ) {
        VirtualLabLibraryContent(
            isDialog = false,
            onClose = onBack,
            onOpenLab = onOpenLab,
            onOpenNotebookNote = onOpenNotebookNote,
            viewModel = viewModel
        )
    }
}

@Composable
fun VirtualLabLibraryDialog(
    onDismiss: () -> Unit,
    onOpenLab: (labId: String, teacherMode: Boolean) -> Unit,
    onOpenNotebookNote: ((String) -> Unit)? = null,
    viewModel: VirtualLabViewModel = hiltViewModel()
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isCompact = maxWidth < 600.dp
            Surface(
                modifier = Modifier
                    .fillMaxWidth(if (isCompact) 0.96f else 0.92f)
                    .fillMaxHeight(if (isCompact) 0.92f else 0.88f),
                shape = RoundedCornerShape(if (isCompact) 20.dp else 24.dp),
                color = LibBg,
                shadowElevation = 24.dp
            ) {
                VirtualLabLibraryContent(
                    isDialog = true,
                    onClose = onDismiss,
                    onOpenLab = onOpenLab,
                    onOpenNotebookNote = onOpenNotebookNote,
                    viewModel = viewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VirtualLabLibraryContent(
    isDialog: Boolean,
    onClose: () -> Unit,
    onOpenLab: (labId: String, teacherMode: Boolean) -> Unit,
    onOpenNotebookNote: ((String) -> Unit)?,
    viewModel: VirtualLabViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val labs by viewModel.catalog.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Labs, 1 = Saved Reports

    val filteredLabs = remember(labs, selectedSubject, searchQuery) {
        labs.filter { lab ->
            val matchSub = selectedSubject == null || lab.subject == selectedSubject
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                lab.title.contains(q, ignoreCase = true) ||
                lab.description.contains(q, ignoreCase = true) ||
                lab.subject.displayName.contains(q, ignoreCase = true)
            matchSub && matchQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header (adapts cleanly between compact portrait phones and wide tablets/panels)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .border(1.dp, LibBorder)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val compactHeader = maxWidth < 620.dp
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isDialog) {
                        IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back), tint = LibInk)
                        }
                        Spacer(Modifier.width(6.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.virtual_labs_title),
                            color = LibInk,
                            fontSize = if (compactHeader) 18.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.vlab_subtitle_fmt, labs.size),
                            color = LibMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!compactHeader) {
                        Spacer(Modifier.width(12.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFF1F5F9))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TabTogglePill(
                                text = stringResource(R.string.vlab_simulations_fmt, labs.size),
                                selected = activeTab == 0,
                                onClick = { activeTab = 0 }
                            )
                            TabTogglePill(
                                text = stringResource(R.string.vlab_saved_reports_fmt, savedSessions.size),
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 }
                            )
                        }
                    }

                    if (isDialog) {
                        Spacer(Modifier.width(6.dp))
                        IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close), tint = LibMuted)
                        }
                    }
                }

                if (compactHeader) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFF1F5F9))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TabTogglePill(
                            text = stringResource(R.string.vlab_simulations_fmt, labs.size),
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        TabTogglePill(
                            text = stringResource(R.string.vlab_saved_reports_fmt, savedSessions.size),
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (activeTab == 0) {
            // Search + Subject Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, LibBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = LibMuted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        singleLine = true,
                        cursorBrush = SolidColor(LibAccent),
                        textStyle = TextStyle(color = LibInk, fontSize = 13.sp),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text(stringResource(R.string.vlab_search_hint), color = LibMuted, fontSize = 12.5.sp)
                            }
                            inner()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = LibMuted,
                            modifier = Modifier.size(16.dp).clickable { viewModel.setSearchQuery("") }
                        )
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedSubject == null,
                        onClick = { viewModel.selectSubject(null) },
                        label = { Text(stringResource(R.string.vlab_all_subjects), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFDBEAFE),
                            selectedLabelColor = Color(0xFF1E3A8A),
                            containerColor = Color.White,
                            labelColor = LibMuted
                        )
                    )
                }
                items(VirtualLabSubject.entries) { subject ->
                    val selected = selectedSubject == subject
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectSubject(if (selected) null else subject) },
                        label = { Text(subject.displayName, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(subject.badgeBgHex),
                            selectedLabelColor = Color(subject.accentHex),
                            containerColor = Color.White,
                            labelColor = LibMuted
                        )
                    )
                }
            }

            if (filteredLabs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.SearchOff, null, tint = LibMuted, modifier = Modifier.size(40.dp))
                        Text(stringResource(R.string.vlab_no_matching), color = LibInk, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.vlab_no_matching_sub), color = LibMuted, fontSize = 12.sp)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 270.dp),
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
                ) {
                    items(filteredLabs, key = { it.id }) { lab ->
                        VirtualLabCard(
                            lab = lab,
                            onOpen = { onOpenLab(lab.id, false) },
                            onProject = { onOpenLab(lab.id, true) }
                        )
                    }
                }
            }
        } else {
            // Saved Reports Tab
            if (savedSessions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.TableChart, null, tint = LibMuted, modifier = Modifier.size(40.dp))
                        Text(stringResource(R.string.vlab_no_reports), color = LibInk, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.vlab_no_reports_sub), color = LibMuted, fontSize = 12.5.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(savedSessions, key = { it.sessionId }) { session ->
                        SavedSessionRow(
                            session = session,
                            onRelaunchLab = { onOpenLab(session.labId, false) },
                            onOpenNotebook = session.linkedNoteId?.let { noteId ->
                                onOpenNotebookNote?.let { cb -> { cb(noteId) } }
                            },
                            onExportCsv = {
                                scope.launch {
                                    val file = viewModel.exportSavedSessionCsv(session)
                                    if (file != null) {
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/csv"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(share, "Export CSV"))
                                        }.onFailure {
                                            Toast.makeText(context, "CSV saved to ${file.name}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            onDelete = { viewModel.deleteSavedSession(session.sessionId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabTogglePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) LibAccent else LibMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VirtualLabCard(
    lab: VirtualLabCatalogEntry,
    onOpen: () -> Unit,
    onProject: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, LibBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = LibCard,
        shadowElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                VirtualLabThumbnail(
                    thumbnailKey = lab.thumbnailKey,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(lab.subject.badgeBgHex))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = lab.subject.displayName,
                            color = Color(lab.subject.accentHex),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF064E3B).copy(alpha = 0.88f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Default.OfflineBolt, null, tint = Color(0xFF34D399), modifier = Modifier.size(11.dp))
                            Text(
                                text = "< 1s · Offline",
                                color = Color(0xFFA7F3D0),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = lab.title,
                    color = LibInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = lab.description,
                    color = LibMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.height(34.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpen,
                        colors = ButtonDefaults.buttonColors(containerColor = LibAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.vlab_open_lab), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onProject,
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Default.Fullscreen, null, tint = LibInk, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.vlab_project), color = LibInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedSessionRow(
    session: VirtualLabSavedSession,
    onRelaunchLab: () -> Unit,
    onOpenNotebook: (() -> Unit)?,
    onExportCsv: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(session.savedAtMs) {
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(session.savedAtMs))
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, LibBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.padding(14.dp)) {
            val compactRow = maxWidth < 540.dp
            if (compactRow) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(session.subject.badgeBgHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.TableChart, null, tint = Color(session.subject.accentHex), modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.labTitle, color = LibInk, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${session.subject.displayName} · ${session.rows.size} rows · $dateStr",
                                color = LibMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = LibMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenNotebook != null) {
                            OutlinedButton(
                                onClick = onOpenNotebook,
                                border = BorderStroke(1.dp, LibBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(34.dp)
                            ) {
                                Text("Notebook", color = LibAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            border = BorderStroke(1.dp, LibBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Icon(Icons.Default.IosShare, null, tint = LibInk, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV", color = LibInk, fontSize = 12.sp, maxLines = 1)
                        }
                        Button(
                            onClick = onRelaunchLab,
                            colors = ButtonDefaults.buttonColors(containerColor = LibAccent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Text("Open", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(session.subject.badgeBgHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.TableChart, null, tint = Color(session.subject.accentHex), modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(session.labTitle, color = LibInk, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        Text(
                            "${session.subject.displayName} · ${session.rows.size} rows · $dateStr",
                            color = LibMuted,
                            fontSize = 12.sp
                        )
                    }
                    if (onOpenNotebook != null) {
                        OutlinedButton(
                            onClick = onOpenNotebook,
                            border = BorderStroke(1.dp, LibBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Notebook", color = LibAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        border = BorderStroke(1.dp, LibBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.IosShare, null, tint = LibInk, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV", color = LibInk, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onRelaunchLab,
                        colors = ButtonDefaults.buttonColors(containerColor = LibAccent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Open", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = LibMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
