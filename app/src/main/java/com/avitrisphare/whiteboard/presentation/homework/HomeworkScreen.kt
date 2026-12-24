package com.avitrisphare.whiteboard.presentation.homework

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.PanelHomeworkAttachment
import com.avitrisphare.whiteboard.data.remote.PanelHomeworkItem
import com.avitrisphare.whiteboard.data.remote.PanelHomeworkSubmission
import com.avitrisphare.whiteboard.data.remote.PanelTeacher
import com.avitrisphare.whiteboard.presentation.common.IFPScreenHeader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal fun filterHomeworkForPanel(
    items: List<PanelHomeworkItem>,
    classroomId: String?,
    classroomName: String,
    subject: String,
    allowedSubjects: List<String> = emptyList()
): List<PanelHomeworkItem> {
    val cleanAllowed = allowedSubjects
        .map { it.trim() }
        .filter { it.isNotBlank() && !it.equals("Class", ignoreCase = true) }
    val cleanSubject = subject.trim().takeIf { it.isNotBlank() && !it.equals("Class", ignoreCase = true) }
    val effectiveSubjects = when {
        cleanAllowed.isNotEmpty() -> cleanAllowed
        cleanSubject != null -> listOf(cleanSubject)
        else -> emptyList()
    }
    return items.filter { item ->
        val classMatches = when {
            !classroomId.isNullOrBlank() && item.classroomId.isNotBlank() ->
                item.classroomId == classroomId
            classroomName.isNotBlank() && item.classroomName.isNotBlank() ->
                item.classroomName.equals(classroomName, ignoreCase = true)
            else -> true
        }
        val subjectMatches = effectiveSubjects.isEmpty() ||
            effectiveSubjects.any { item.subject.equals(it, ignoreCase = true) }
        val notDraft = !item.status.equals("DRAFT", ignoreCase = true)
        classMatches && subjectMatches && notDraft
    }
}

internal fun isSubmissionSubmitted(status: String): Boolean =
    !status.equals("PENDING", ignoreCase = true)

private fun formatHomeworkDueDate(raw: String): String {
    if (raw.isBlank()) return "—"
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd"
    )
    for (pattern in patterns) {
        try {
            val parser = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = parser.parse(raw) ?: continue
            return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(parsed)
        } catch (_: Exception) {
        }
    }
    return raw
}

@Composable
fun HomeworkScreen(
    teacher: PanelTeacher,
    schoolName: String,
    classroomName: String,
    classroomId: String?,
    subject: String,
    panelApi: PanelApi,
    onBack: () -> Unit
) {
    val todayDate = remember {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
    }

    var activeTab by remember { mutableStateOf("ACTIVE") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableStateOf(0) }
    var homeworkList by remember { mutableStateOf<List<PanelHomeworkItem>>(emptyList()) }
    var viewingHomework by remember { mutableStateOf<PanelHomeworkItem?>(null) }
    var viewingSubmission by remember { mutableStateOf<PanelHomeworkSubmission?>(null) }
    var previewingAttachment by remember { mutableStateOf<PanelHomeworkAttachment?>(null) }

    LaunchedEffect(teacher.accessToken, classroomId, classroomName, subject, reloadNonce) {
        isLoading = true
        errorMessage = null
        val resolvedClassId = panelApi.resolveClassroomId(
            accessToken = teacher.accessToken,
            preferredClassroomId = classroomId,
            classroomName = classroomName
        )
        val liveSubjects = panelApi.getUserSubjects(teacher.accessToken)
            ?.takeIf { it.isNotEmpty() }
            ?: teacher.subjects
        when (val res = panelApi.getHomeworkList(teacher.accessToken, resolvedClassId)) {
            is ApiCall.Ok -> {
                homeworkList = filterHomeworkForPanel(
                    items = res.value,
                    classroomId = resolvedClassId ?: classroomId,
                    classroomName = classroomName,
                    subject = subject,
                    allowedSubjects = liveSubjects
                )
            }
            is ApiCall.Err -> {
                errorMessage = res.message
            }
        }
        isLoading = false
    }

    val activeItems = remember(homeworkList) {
        homeworkList.filter { it.status == "ACTIVE" || it.status == "OVERDUE" }
    }
    val pastItems = remember(homeworkList) {
        homeworkList.filter { it.status != "ACTIVE" && it.status != "OVERDUE" }
    }
    val filteredList = if (activeTab == "ACTIVE") activeItems else pastItems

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
            // 1. TOP HEADER (View-only — assigned from Teacher App)
            IFPScreenHeader(
                title = stringResource(R.string.hw_title),
                subtitle = "${stringResource(R.string.hw_subtitle_prefix)} · $todayDate",
                onBack = onBack,
                teacher = teacher,
                schoolName = schoolName,
                classroomName = classroomName.ifBlank { "Class" },
                subject = subject.ifBlank { "All Subjects" },
                actions = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                            .clickable(enabled = !isLoading) { reloadNonce++ }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh homework",
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.hw_refresh),
                            color = Color(0xFF334155),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            )

            // 2. TAB CONTROLS & CONTEXT BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (activeTab == "ACTIVE") Color.White else Color.Transparent)
                            .clickable { activeTab = "ACTIVE" }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hw_active_tab, activeItems.size),
                            color = if (activeTab == "ACTIVE") Color(0xFF2563EB) else Color(0xFF64748B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (activeTab == "COMPLETED") Color.White else Color.Transparent)
                            .clickable { activeTab = "COMPLETED" }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hw_past_tab, pastItems.size),
                            color = if (activeTab == "COMPLETED") Color(0xFF2563EB) else Color(0xFF64748B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Text(
                    text = buildString {
                        append(teacher.name)
                        if (classroomName.isNotBlank()) append(" · $classroomName")
                        if (subject.isNotBlank()) append(" · $subject")
                    },
                    color = Color(0xFF64748B),
                    fontSize = 12.sp
                )
            }

            // 3. HOMEWORK LIST
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            color = Color(0xFF2563EB),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    errorMessage != null -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = Color(0xFFDC2626),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            TextButton(onClick = { reloadNonce++ }) {
                                Text(stringResource(R.string.action_retry), color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    filteredList.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (activeTab == "ACTIVE") {
                                    "No active homework assigned for ${classroomName.ifBlank { "this class" }}${if (subject.isNotBlank()) " ($subject)" else ""}"
                                } else {
                                    "No past homework found"
                                },
                                color = Color(0xFF64748B),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(R.string.hw_empty_sub),
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredList, key = { it.id }, contentType = { "homework" }) { item ->
                                HomeworkCard(
                                    item = item,
                                    onClick = { viewingHomework = item }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. VIEW HOMEWORK DETAIL MODAL (Preview-only attachments + view-only student submissions)
        val hw = viewingHomework
        if (hw != null) {
            var submissions by remember(hw.id) { mutableStateOf<List<PanelHomeworkSubmission>>(emptyList()) }
            var submissionsLoading by remember(hw.id) { mutableStateOf(true) }
            var submissionsError by remember(hw.id) { mutableStateOf<String?>(null) }
            var submissionFilter by remember(hw.id) { mutableStateOf("SUBMITTED") }

            LaunchedEffect(hw.id) {
                submissionsLoading = true
                submissionsError = null
                when (val res = panelApi.getHomeworkSubmissions(teacher.accessToken, hw.id)) {
                    is ApiCall.Ok -> submissions = res.value
                    is ApiCall.Err -> submissionsError = res.message
                }
                submissionsLoading = false
            }

            val submittedStudents = remember(submissions) {
                submissions.filter { isSubmissionSubmitted(it.status) }
            }
            val notSubmittedStudents = remember(submissions) {
                submissions.filter { !isSubmissionSubmitted(it.status) }
            }
            val visibleStudents = if (submissionFilter == "SUBMITTED") submittedStudents else notSubmittedStudents

            AlertDialog(
                onDismissRequest = { viewingHomework = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFF059669)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            hw.title,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            fontSize = 16.sp
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .width(520.dp)
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (hw.description.isNotBlank()) {
                            Text(
                                text = hw.description,
                                color = Color(0xFF334155),
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.hw_total_students), color = Color(0xFF64748B), fontSize = 11.sp)
                                Text("${hw.totalStudents}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.hw_submitted), color = Color(0xFF64748B), fontSize = 11.sp)
                                Text("${hw.submittedCount}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF059669))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.hw_pending_review), color = Color(0xFF64748B), fontSize = 11.sp)
                                Text("${hw.pendingReviewCount}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFFD97706))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.hw_due_date), color = Color(0xFF64748B), fontSize = 11.sp)
                                Text(
                                    formatHomeworkDueDate(hw.dueDate),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF2563EB)
                                )
                            }
                        }

                        if (hw.attachments.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.hw_attachments_fmt, hw.attachments.size),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF0F172A)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                hw.attachments.forEach { attachment ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFF0FDF4))
                                            .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(10.dp))
                                            .clickable { previewingAttachment = attachment }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AttachFile,
                                            contentDescription = null,
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = attachment.name,
                                                color = Color(0xFF15803D),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (attachment.size.isNotBlank()) {
                                                Text(
                                                    text = attachment.size,
                                                    color = Color(0xFF16A34A),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.White)
                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Visibility,
                                                contentDescription = "Preview",
                                                tint = Color(0xFF15803D),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.hw_preview),
                                                color = Color(0xFF15803D),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Student Submissions section (Submitted / Not Submitted)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Student Submissions",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF0F172A)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubmissionFilterChip(
                                label = "Submitted (${submittedStudents.size})",
                                selected = submissionFilter == "SUBMITTED",
                                activeColor = Color(0xFF059669),
                                onClick = { submissionFilter = "SUBMITTED" }
                            )
                            SubmissionFilterChip(
                                label = "Not Submitted (${notSubmittedStudents.size})",
                                selected = submissionFilter == "NOT_SUBMITTED",
                                activeColor = Color(0xFFD97706),
                                onClick = { submissionFilter = "NOT_SUBMITTED" }
                            )
                        }

                        when {
                            submissionsLoading -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF059669)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Loading students...", fontSize = 12.sp, color = Color(0xFF64748B))
                                }
                            }
                            submissionsError != null -> {
                                Text(
                                    text = submissionsError ?: "Unable to load submissions",
                                    fontSize = 12.sp,
                                    color = Color(0xFFDC2626)
                                )
                            }
                            visibleStudents.isEmpty() -> {
                                Text(
                                    text = if (submissionFilter == "SUBMITTED") {
                                        "No students have submitted yet."
                                    } else {
                                        "All students have submitted."
                                    },
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    visibleStudents.forEach { sub ->
                                        HomeworkSubmissionRow(
                                            submission = sub,
                                            onClick = {
                                                if (isSubmissionSubmitted(sub.status)) {
                                                    viewingSubmission = sub
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewingHomework = null }) {
                        Text(stringResource(R.string.hw_close), fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(18.dp)
            )
        }

        // 4b. READ-ONLY STUDENT SUBMISSION DIALOG (Note + Previewable Files)
        val activeSubmission = viewingSubmission
        if (activeSubmission != null) {
            HomeworkSubmissionDetailDialog(
                submission = activeSubmission,
                onPreviewAttachment = { previewingAttachment = it },
                onDismiss = { viewingSubmission = null }
            )
        }

        // 5. ATTACHMENT PREVIEW DIALOG (No download option)
        val previewAttachment = previewingAttachment
        if (previewAttachment != null) {
            HomeworkAttachmentPreviewDialog(
                attachment = previewAttachment,
                panelApi = panelApi,
                accessToken = teacher.accessToken,
                onDismiss = { previewingAttachment = null }
            )
        }
    }
}

@Composable
private fun HomeworkCard(
    item: PanelHomeworkItem,
    onClick: () -> Unit
) {
    val isActive = item.status == "ACTIVE" || item.status == "OVERDUE"
    val progress = if (item.totalStudents > 0) item.submittedCount.toFloat() / item.totalStudents.toFloat() else 0f
    val pct = (progress * 100).toInt()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isActive) Color(0xFFECFDF5) else Color(0xFFF1F5F9))
                .border(
                    1.dp,
                    if (isActive) Color(0xFFD1FAE5) else Color(0xFFE2E8F0),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isActive) Icons.Default.MenuBook else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (isActive) Color(0xFF059669) else Color(0xFF64748B),
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.title,
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.subject.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFEFF6FF))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.subject,
                            color = Color(0xFF2563EB),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (item.attachments.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFF0FDF4))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${item.attachments.size}",
                            color = Color(0xFF15803D),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (item.description.isNotBlank()) {
                Text(
                    text = item.description,
                    color = Color(0xFF64748B),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = stringResource(R.string.hw_due_fmt, formatHomeworkDueDate(item.dueDate)),
                        color = Color(0xFF64748B),
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = "${item.submittedCount}/${item.totalStudents} Submitted ($pct%)",
                    color = Color(0xFF059669),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            LinearProgressIndicator(
                progress = progress.coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (isActive) Color(0xFF059669) else Color(0xFF94A3B8),
                trackColor = Color(0xFFF1F5F9)
            )
        }

        Spacer(Modifier.width(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.hw_view),
                color = Color(0xFF2563EB),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF2563EB),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SubmissionFilterChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) activeColor else Color(0xFFF1F5F9))
            .border(
                1.dp,
                if (selected) activeColor else Color(0xFFE2E8F0),
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFF475569),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HomeworkSubmissionRow(
    submission: PanelHomeworkSubmission,
    onClick: () -> Unit
) {
    val submitted = isSubmissionSubmitted(submission.status)
    val badgeBg = when (submission.status) {
        "REVIEWED" -> Color(0xFFECFDF5)
        "LATE" -> Color(0xFFFEF3C7)
        "SUBMITTED" -> Color(0xFFEFF6FF)
        else -> Color(0xFFF1F5F9)
    }
    val badgeFg = when (submission.status) {
        "REVIEWED" -> Color(0xFF047857)
        "LATE" -> Color(0xFFB45309)
        "SUBMITTED" -> Color(0xFF1D4ED8)
        else -> Color(0xFF64748B)
    }
    val badgeLabel = when (submission.status) {
        "REVIEWED" -> "Reviewed"
        "LATE" -> "Late"
        "SUBMITTED" -> "Submitted"
        else -> "Not Submitted"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
            .then(if (submitted) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = submission.studentName,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = Color(0xFF0F172A)
            )
            val meta = buildList {
                if (submission.rollNumber.isNotBlank()) add("Roll ${submission.rollNumber}")
                if (submitted && submission.submittedAt.isNotBlank()) {
                    add(formatHomeworkDueDate(submission.submittedAt))
                }
            }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(text = meta, fontSize = 11.sp, color = Color(0xFF64748B))
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(badgeBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeLabel,
                    color = badgeFg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (submitted) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "View submission",
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeworkSubmissionDetailDialog(
    submission: PanelHomeworkSubmission,
    onPreviewAttachment: (PanelHomeworkAttachment) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = submission.studentName,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    fontSize = 16.sp
                )
                val subMeta = buildList {
                    if (submission.rollNumber.isNotBlank()) add("Roll ${submission.rollNumber}")
                    if (submission.submittedAt.isNotBlank()) add("Submitted ${formatHomeworkDueDate(submission.submittedAt)}")
                }.joinToString(" · ")
                if (subMeta.isNotBlank()) {
                    Text(text = subMeta, fontSize = 12.sp, color = Color(0xFF64748B))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .width(480.dp)
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Student Note",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = submission.studentNote.ifBlank { "No note added by student." },
                        fontSize = 13.sp,
                        color = if (submission.studentNote.isBlank()) Color(0xFF64748B) else Color(0xFF1E293B),
                        lineHeight = 19.sp
                    )
                }

                Text(
                    text = "Uploaded Files / Answers (${submission.attachments.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF0F172A)
                )

                if (submission.attachments.isEmpty()) {
                    Text(
                        text = "No files attached by student.",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        submission.attachments.forEach { attachment ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF0FDF4))
                                    .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(10.dp))
                                    .clickable { onPreviewAttachment(attachment) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = attachment.name,
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = "Preview",
                                        tint = Color(0xFF15803D),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.hw_preview),
                                        color = Color(0xFF15803D),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.hw_close), fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(18.dp)
    )
}
