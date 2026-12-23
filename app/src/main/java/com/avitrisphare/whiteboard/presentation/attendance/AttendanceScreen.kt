package com.avitrisphare.whiteboard.presentation.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.PanelAttendanceRecordInput
import com.avitrisphare.whiteboard.data.remote.PanelAttendanceStatus
import com.avitrisphare.whiteboard.data.remote.PanelLiveLecture
import com.avitrisphare.whiteboard.data.remote.resolveLiveLecture
import com.avitrisphare.whiteboard.data.remote.PanelTeacher
import com.avitrisphare.whiteboard.presentation.common.IFPScreenHeader
import com.avitrisphare.whiteboard.presentation.entry.EntryGradient
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun shiftIsoDate(iso: String, deltaDays: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = fmt.parse(iso) ?: return iso
    val cal = java.util.Calendar.getInstance()
    cal.time = parsed
    cal.add(java.util.Calendar.DAY_OF_MONTH, deltaDays)
    return fmt.format(cal.time)
}

enum class StudentPresence {
    PRESENT,
    ABSENT,
    LATE,
    LEAVE
}

@Immutable
data class AttendanceStudent(
    val id: String,
    val rollNumber: String,
    val name: String,
    val presence: StudentPresence,
    val remarks: String? = null,
    val isApprovedLeave: Boolean = false,
    val attendancePercentage: Int = 100
)

@Composable
fun AttendanceScreen(
    teacher: PanelTeacher,
    schoolName: String,
    classroomName: String,
    classroomId: String?,
    licenseKey: String?,
    subject: String,
    panelApi: PanelApi,
    onBack: () -> Unit,
    onAttendanceSubmitted: (presentCount: Int, totalCount: Int) -> Unit = { _, _ -> }
) {
    val todayDate = remember {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
    }
    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    var attendanceMode by remember { mutableStateOf("LIVE") }
    var registerDate by remember { mutableStateOf(todayIso) }
    val fetchDate = if (attendanceMode == "LIVE") todayIso else registerDate
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val roster = remember { mutableStateListOf<AttendanceStudent>() }

    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var resolvedClassroomId by remember { mutableStateOf(classroomId) }
    var resolvedClassroomName by remember { mutableStateOf(classroomName) }
    var resolvedSubject by remember { mutableStateOf(subject) }
    var isLocked by remember { mutableStateOf(false) }
    var canMarkLive by remember { mutableStateOf(false) }
    var liveLecture by remember { mutableStateOf<PanelLiveLecture?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }

    var searchQuery by remember { mutableStateOf("") }
    var filterPresence by remember { mutableStateOf<StudentPresence?>(null) }
    var editingRemarksStudent by remember { mutableStateOf<AttendanceStudent?>(null) }
    var remarksText by remember { mutableStateOf("") }
    var hasChanges by remember { mutableStateOf(false) }

    LaunchedEffect(teacher.accessToken, classroomId, classroomName, reloadTick, fetchDate) {
        isLoading = true
        errorMessage = null

        var targetClassId = classroomId?.takeIf { it.isNotBlank() }
        if (targetClassId == null) {
            when (val classesRes = panelApi.getAttendanceClasses(teacher.accessToken)) {
                is ApiCall.Ok -> {
                    val matched = classesRes.value.firstOrNull {
                        it.name.equals(classroomName, ignoreCase = true)
                    } ?: classesRes.value.firstOrNull()
                    targetClassId = matched?.id
                }
                is ApiCall.Err -> {
                    roster.clear()
                    errorMessage = classesRes.message
                    isLoading = false
                    return@LaunchedEffect
                }
            }
        }

        if (targetClassId.isNullOrBlank()) {
            roster.clear()
            resolvedClassroomId = null
            hasChanges = false
            isLoading = false
            return@LaunchedEffect
        }

        when (
            val rosterRes = panelApi.getClassAttendanceRoster(
                accessToken = teacher.accessToken,
                classroomId = targetClassId,
                date = fetchDate,
                licenseKey = licenseKey
            )
        ) {
            is ApiCall.Ok -> {
                val data = rosterRes.value
                resolvedClassroomId = data.classroomId
                resolvedClassroomName = data.className.ifBlank { classroomName }
                resolvedSubject = data.subject?.takeIf { it.isNotBlank() } ?: subject
                isLocked = data.isLocked
                val resolvedLive = if (attendanceMode == "LIVE") {
                    resolveLiveLecture(data.lectures, data.liveLecture)
                } else {
                    data.liveLecture
                }
                liveLecture = resolvedLive
                canMarkLive = data.canMarkLive || resolvedLive != null
                roster.clear()
                roster.addAll(
                    data.students.map { s ->
                        val presence = when (s.status) {
                            PanelAttendanceStatus.PRESENT -> StudentPresence.PRESENT
                            PanelAttendanceStatus.ABSENT -> StudentPresence.ABSENT
                            PanelAttendanceStatus.LATE -> StudentPresence.LATE
                            PanelAttendanceStatus.LEAVE -> StudentPresence.LEAVE
                        }
                        AttendanceStudent(
                            id = s.id,
                            rollNumber = s.rollNumber,
                            name = s.name,
                            presence = presence,
                            remarks = s.remarks,
                            isApprovedLeave = s.isApprovedLeave,
                            attendancePercentage = s.attendancePercentage
                        )
                    }
                )
                hasChanges = data.students.isNotEmpty() && data.students.any { !it.isMarkedOnServer && !it.isApprovedLeave }
            }
            is ApiCall.Err -> {
                roster.clear()
                errorMessage = rosterRes.message
                hasChanges = false
            }
        }
        isLoading = false
    }

    val totalCount = roster.size
    val presentCount = roster.count { it.presence == StudentPresence.PRESENT }
    val absentCount = roster.count { it.presence == StudentPresence.ABSENT }
    val lateCount = roster.count { it.presence == StudentPresence.LATE }
    val attendancePct = if (totalCount > 0) ((presentCount + lateCount * 0.5) / totalCount * 100).toInt() else 0
    val liveBlocked = attendanceMode == "LIVE" && !canMarkLive
    val liveBanner = when {
        attendanceMode == "REGISTER" ->
            "Class register · update this day or any earlier day, including after the lecture ends."
        canMarkLive && liveLecture != null ->
            "Live now · ${liveLecture?.subject} · ${liveLecture?.startTime}–${liveLecture?.endTime}. Attendance closes when the lecture ends."
        else ->
            "No live lecture right now. Update this day or any other day from Class Register."
    }

    val filteredList = remember(roster.toList(), searchQuery, filterPresence) {
        roster.filter { s ->
            val matchesSearch = searchQuery.isBlank() ||
                s.name.contains(searchQuery, ignoreCase = true) ||
                s.rollNumber.contains(searchQuery, ignoreCase = true)
            val matchesFilter = filterPresence == null || s.presence == filterPresence
            matchesSearch && matchesFilter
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
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. TOP HEADER (Zero hardware shadows for 60fps)
            IFPScreenHeader(
                title = stringResource(R.string.mark_attendance),
                subtitle = "Today · $todayDate",
                onBack = onBack,
                teacher = teacher,
                schoolName = schoolName,
                classroomName = resolvedClassroomName.ifBlank { "Classroom" },
                subject = resolvedSubject.ifBlank { "Class" },
                actions = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFF1F5F9))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                            .clickable(enabled = !isLoading && !isSubmitting) { reloadTick++ }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Refresh",
                            color = Color(0xFF334155),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "LIVE" to stringResource(R.string.att_live_lecture),
                    "REGISTER" to stringResource(R.string.att_class_register)
                ).forEach { (mode, label) ->
                    val selected = attendanceMode == mode
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color(0xFF334155),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) Color(0xFF4F46E5) else Color(0xFFF1F5F9))
                            .clickable {
                                attendanceMode = mode
                                if (mode == "LIVE") registerDate = todayIso
                            }
                            .padding(vertical = 10.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (liveBlocked) Color(0xFF111827) else Color(0xFFEEF2FF))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = liveBanner,
                    color = if (liveBlocked) Color(0xFFF8FAFC) else Color(0xFF312E81),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                if (attendanceMode == "REGISTER") {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Previous day",
                            color = Color(0xFF4F46E5),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                registerDate = shiftIsoDate(registerDate, -1)
                            }
                        )
                        Text(
                            text = registerDate,
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        if (registerDate < todayIso) {
                            Text(
                                text = "Next day",
                                color = Color(0xFF4F46E5),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    val next = shiftIsoDate(registerDate, 1)
                                    if (next <= todayIso) registerDate = next
                                }
                            )
                        }
                    }
                } else if (liveBlocked) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.att_open_class_register),
                        color = Color(0xFF22D3EE),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { attendanceMode = "REGISTER" }
                    )
                }
            }

            // 2. METRICS ROW
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricPill(
                    icon = Icons.Default.People,
                    label = stringResource(R.string.hw_total_students),
                    value = "$totalCount",
                    color = Color(0xFF2563EB),
                    bg = Color(0xFFEFF6FF),
                    border = Color(0xFFDBEAFE),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    icon = Icons.Default.Person,
                    label = stringResource(R.string.att_present),
                    value = "$presentCount",
                    color = Color(0xFF16A34A),
                    bg = Color(0xFFDCFCE7),
                    border = Color(0xFFBBF7D0),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    icon = Icons.Default.PersonOff,
                    label = stringResource(R.string.att_absent),
                    value = "$absentCount",
                    color = Color(0xFFDC2626),
                    bg = Color(0xFFFEE2E2),
                    border = Color(0xFFFECACA),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    icon = Icons.Default.Timer,
                    label = stringResource(R.string.att_late_arrival),
                    value = "$lateCount",
                    color = Color(0xFFD97706),
                    bg = Color(0xFFFEF3C7),
                    border = Color(0xFFFDE68A),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    icon = Icons.Default.DoneAll,
                    label = stringResource(R.string.att_percentage),
                    value = "$attendancePct%",
                    color = Color(0xFF7C3AED),
                    bg = Color(0xFFF5F3FF),
                    border = Color(0xFFEDE9FE),
                    modifier = Modifier.weight(1.1f)
                )
            }

            // 3. CONTROLS BAR (Search, Filters, Batch Actions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Search Box
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(stringResource(R.string.att_search_hint), color = Color(0xFF94A3B8), fontSize = 13.sp)
                            }
                            innerTextField()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }

                // Filter Chips
                FilterPill(
                    label = stringResource(R.string.filter_all),
                    count = totalCount,
                    isSelected = filterPresence == null,
                    onClick = { filterPresence = null }
                )
                FilterPill(
                    label = stringResource(R.string.att_present),
                    count = presentCount,
                    isSelected = filterPresence == StudentPresence.PRESENT,
                    color = Color(0xFF16A34A),
                    onClick = { filterPresence = StudentPresence.PRESENT }
                )
                FilterPill(
                    label = stringResource(R.string.att_absent),
                    count = absentCount,
                    isSelected = filterPresence == StudentPresence.ABSENT,
                    color = Color(0xFFDC2626),
                    onClick = { filterPresence = StudentPresence.ABSENT }
                )
                FilterPill(
                    label = stringResource(R.string.att_late),
                    count = lateCount,
                    isSelected = filterPresence == StudentPresence.LATE,
                    color = Color(0xFFD97706),
                    onClick = { filterPresence = StudentPresence.LATE }
                )

                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .width(1.dp)
                        .background(Color(0xFFE2E8F0))
                )

                // Batch Actions
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFDCFCE7))
                        .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(8.dp))
                        .clickable(enabled = !isLoading && !isLocked && !liveBlocked && roster.isNotEmpty()) {
                            roster.indices.forEach { i ->
                                if (!roster[i].isApprovedLeave) {
                                    roster[i] = roster[i].copy(presence = StudentPresence.PRESENT)
                                }
                            }
                            hasChanges = true
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF15803D),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.att_mark_all_present),
                        color = Color(0xFF15803D),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                        .clickable(enabled = !isLoading && !isLocked && !liveBlocked && roster.isNotEmpty()) {
                            roster.indices.forEach { i ->
                                if (!roster[i].isApprovedLeave) {
                                    roster[i] = roster[i].copy(presence = StudentPresence.ABSENT)
                                }
                            }
                            hasChanges = true
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.action_clear),
                        color = Color(0xFF475569),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }

            // 4. ROSTER GRID / EMPTY / LOADING / ERROR
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isLoading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = Color(0xFFEA580C))
                            Text(
                                text = "Loading students for ${resolvedClassroomName.ifBlank { "classroom" }}…",
                                color = Color(0xFF475569),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    errorMessage != null -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(16.dp))
                                .padding(horizontal = 28.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonOff,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.att_could_not_load),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                color = Color(0xFF64748B),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { reloadTick++ },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(stringResource(R.string.action_retry), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    roster.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                .padding(horizontal = 32.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = stringResource(R.string.att_no_students),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "No students are enrolled in ${resolvedClassroomName.ifBlank { "this classroom" }} yet.",
                                color = Color(0xFF64748B),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            TextButton(onClick = { reloadTick++ }) {
                                Text(stringResource(R.string.hw_refresh), fontWeight = FontWeight.Bold, color = Color(0xFFEA580C))
                            }
                        }
                    }
                    filteredList.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.att_no_matching_students),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF0F172A)
                            )
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    filterPresence = null
                                }
                            ) {
                                Text(stringResource(R.string.action_clear_filters), color = Color(0xFF2563EB), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredList, key = { it.id }, contentType = { "student" }) { student ->
                                StudentAttendanceCard(
                                    student = student,
                                    isLocked = isLocked || liveBlocked || student.isApprovedLeave,
                                    onPresenceChange = { newPresence ->
                                        val idx = roster.indexOfFirst { it.id == student.id }
                                        if (idx != -1 && !roster[idx].isApprovedLeave) {
                                            roster[idx] = roster[idx].copy(presence = newPresence)
                                            hasChanges = true
                                        }
                                    },
                                    onEditRemarks = {
                                        editingRemarksStudent = student
                                        remarksText = student.remarks ?: ""
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5. STICKY FOOTER ACTION BAR
            val canSubmit = !isLoading && !isSubmitting && !isLocked && !liveBlocked && roster.isNotEmpty() && !resolvedClassroomId.isNullOrBlank()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (totalCount == 0) {
                            "No students in this classroom"
                        } else {
                            "$presentCount of $totalCount students marked present ($attendancePct%)"
                        },
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        fontSize = 13.sp
                    )
                    Text(
                        text = when {
                            isLoading -> "Fetching live roster…"
                            errorMessage != null -> "Unable to sync with school server"
                            totalCount == 0 -> "Enroll students in Admin to take attendance"
                            isLocked -> "Attendance for this date is locked"
                            liveBlocked -> "No live lecture right now"
                            hasChanges -> "Unsaved attendance records on this panel"
                            else -> "Records synced to Teacher, Student & Admin portals"
                        },
                        color = when {
                            errorMessage != null -> Color(0xFFDC2626)
                            totalCount == 0 || isLoading -> Color(0xFF64748B)
                            hasChanges -> Color(0xFFD97706)
                            else -> Color(0xFF16A34A)
                        },
                        fontSize = 12.sp
                    )
                }

                // Submit Attendance Button
                Row(
                    modifier = Modifier
                        .alpha(if (canSubmit) 1f else 0.45f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(EntryGradient)
                        .clickable(enabled = canSubmit) {
                            val activeClassId = resolvedClassroomId ?: return@clickable
                            val recordsToSubmit = roster
                                .filter { !it.isApprovedLeave }
                                .map { s ->
                                    PanelAttendanceRecordInput(
                                        studentId = s.id,
                                        status = when (s.presence) {
                                            StudentPresence.PRESENT -> "PRESENT"
                                            StudentPresence.ABSENT -> "ABSENT"
                                            StudentPresence.LATE -> "LATE"
                                            StudentPresence.LEAVE -> "LEAVE"
                                        },
                                        remarks = s.remarks?.trim()?.ifBlank { null },
                                        source = "PANEL_SYNC"
                                    )
                                }
                            isSubmitting = true
                            scope.launch {
                                val res = panelApi.markAttendance(
                                    accessToken = teacher.accessToken,
                                    classroomId = activeClassId,
                                    date = fetchDate,
                                    records = recordsToSubmit,
                                    licenseKey = licenseKey,
                                    channel = if (attendanceMode == "LIVE") "LIVE" else "REGISTER"
                                )
                                isSubmitting = false
                                when (res) {
                                    is ApiCall.Ok -> {
                                        hasChanges = false
                                        onAttendanceSubmitted(presentCount, totalCount)
                                        snackbar.showSnackbar("Attendance synced! ($presentCount/$totalCount Present)")
                                    }
                                    is ApiCall.Err -> {
                                        snackbar.showSnackbar(res.message)
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSubmitting) stringResource(R.string.att_syncing) else stringResource(R.string.att_submit),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        )

        // Remarks Edit Dialog
        if (editingRemarksStudent != null) {
            val target = editingRemarksStudent!!
            AlertDialog(
                onDismissRequest = { editingRemarksStudent = null },
                title = {
                    Text(
                        text = stringResource(R.string.att_remarks_for, target.name),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                },
                text = {
                    Column {
                        Text(
                            text = stringResource(R.string.att_remarks_prompt),
                            color = Color(0xFF64748B),
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = remarksText,
                            onValueChange = { remarksText = it },
                            placeholder = { Text(stringResource(R.string.att_remarks_placeholder)) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val idx = roster.indexOfFirst { it.id == target.id }
                            if (idx != -1) {
                                roster[idx] = roster[idx].copy(remarks = remarksText.trim().ifBlank { null })
                                hasChanges = true
                            }
                            editingRemarksStudent = null
                        }
                    ) {
                        Text(stringResource(R.string.att_save_remark), fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingRemarksStudent = null }) {
                        Text(stringResource(R.string.cancel), color = Color(0xFF64748B))
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(18.dp)
            )
        }
    }
}

@Composable
private fun StudentAttendanceCard(
    student: AttendanceStudent,
    isLocked: Boolean = false,
    onPresenceChange: (StudentPresence) -> Unit,
    onEditRemarks: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Roll & Avatar Pill
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    when (student.presence) {
                        StudentPresence.PRESENT -> Color(0xFFDCFCE7)
                        StudentPresence.ABSENT -> Color(0xFFFEE2E2)
                        StudentPresence.LATE -> Color(0xFFFEF3C7)
                        StudentPresence.LEAVE -> Color(0xFFE0E7FF)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = student.rollNumber.takeLast(2),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = when (student.presence) {
                    StudentPresence.PRESENT -> Color(0xFF15803D)
                    StudentPresence.ABSENT -> Color(0xFFDC2626)
                    StudentPresence.LATE -> Color(0xFFB45309)
                    StudentPresence.LEAVE -> Color(0xFF4338CA)
                }
            )
        }

        Spacer(Modifier.width(10.dp))

        // Name & Remarks
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = student.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Color(0xFF0F172A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Roll: ${student.rollNumber}",
                    color = Color(0xFF64748B),
                    fontSize = 12.sp
                )
                if (student.isApprovedLeave) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "• On Leave",
                        color = Color(0xFF4338CA),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!student.remarks.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "• ${student.remarks}",
                        color = Color(0xFFD97706),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Remarks Button
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (!student.remarks.isNullOrBlank()) Color(0xFFFEF3C7) else Color(0xFFF1F5F9))
                .clickable(enabled = !isLocked, onClick = onEditRemarks),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Comment,
                contentDescription = "Remarks",
                tint = if (!student.remarks.isNullOrBlank()) Color(0xFFD97706) else Color(0xFF64748B),
                modifier = Modifier.size(15.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        // P / A / L Segmented Controls (High-contrast, large touch targets, zero lag)
        Row(
            modifier = Modifier
                .alpha(if (isLocked) 0.55f else 1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF1F5F9))
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            PresenceToggleChip(
                label = "P",
                isSelected = student.presence == StudentPresence.PRESENT,
                activeBg = Color(0xFF16A34A),
                enabled = !isLocked,
                onClick = { onPresenceChange(StudentPresence.PRESENT) }
            )
            PresenceToggleChip(
                label = "A",
                isSelected = student.presence == StudentPresence.ABSENT,
                activeBg = Color(0xFFDC2626),
                enabled = !isLocked,
                onClick = { onPresenceChange(StudentPresence.ABSENT) }
            )
            PresenceToggleChip(
                label = "L",
                isSelected = student.presence == StudentPresence.LATE,
                activeBg = Color(0xFFD97706),
                enabled = !isLocked,
                onClick = { onPresenceChange(StudentPresence.LATE) }
            )
        }
    }
}

@Composable
private fun PresenceToggleChip(
    label: String,
    isSelected: Boolean,
    activeBg: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (isSelected) activeBg else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else Color(0xFF475569),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun MetricPill(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    bg: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(text = label, color = Color(0xFF64748B), fontSize = 11.sp)
            Text(text = value, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    count: Int,
    isSelected: Boolean,
    color: Color = Color(0xFF2563EB),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (isSelected) color.copy(alpha = 0.12f) else Color.Transparent)
            .border(
                1.dp,
                if (isSelected) color else Color(0xFFE2E8F0),
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isSelected) color else Color(0xFF475569),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp
        )
        Spacer(Modifier.width(5.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isSelected) color else Color(0xFFF1F5F9))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = "$count",
                color = if (isSelected) Color.White else Color(0xFF64748B),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
