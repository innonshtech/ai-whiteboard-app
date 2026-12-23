package com.avitrisphare.whiteboard.presentation.grading

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.data.remote.ApiCall
import androidx.compose.ui.res.stringResource
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.data.remote.PanelApi
import com.avitrisphare.whiteboard.data.remote.PanelTeacher
import com.avitrisphare.whiteboard.presentation.common.IFPScreenHeader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class AssessmentItem(
    val id: String,
    val name: String,
    val subject: String,
    val date: String,
    val totalMarks: Int,
    val passingMarks: Int,
    val type: String,
    val status: String
)

@Immutable
data class StudentMarkRow(
    val studentId: String,
    val rollNumber: String,
    val name: String,
    val marksObtained: Double?,
    val isAbsent: Boolean = false,
    val remarks: String? = null
)

@Composable
fun TestsGradingScreen(
    teacher: PanelTeacher,
    schoolName: String,
    classroomName: String,
    subject: String,
    panelApi: PanelApi? = null,
    classroomId: String? = null,
    onBack: () -> Unit
) {
    val todayDate = remember {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
    }
    val snackbar = remember { SnackbarHostState() }

    val assessments = remember { mutableStateListOf<AssessmentItem>() }
    var selectedAssessmentId by remember { mutableStateOf<String?>(null) }
    val studentMarks = remember { mutableStateListOf<StudentMarkRow>() }
    var isLoadingList by remember { mutableStateOf(panelApi != null) }
    var isLoadingDetail by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var listReloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(teacher.accessToken, classroomId, classroomName, listReloadNonce) {
        if (panelApi == null) {
            isLoadingList = false
            return@LaunchedEffect
        }
        isLoadingList = true
        loadError = null
        when (val res = panelApi.loadAssessments(teacher.accessToken, classroomId, classroomName)) {
            is ApiCall.Ok -> {
                assessments.clear()
                assessments.addAll(
                    res.value.map { a ->
                        AssessmentItem(
                            id = a.id,
                            name = a.name,
                            subject = a.subject,
                            date = a.date.take(10),
                            totalMarks = a.totalMarks,
                            passingMarks = (a.totalMarks * 0.4).toInt(),
                            type = a.type,
                            status = a.status
                        )
                    }
                )
                if (selectedAssessmentId == null || assessments.none { it.id == selectedAssessmentId }) {
                    selectedAssessmentId = assessments.firstOrNull()?.id
                }
            }
            is ApiCall.Err -> loadError = res.message
        }
        isLoadingList = false
    }

    LaunchedEffect(selectedAssessmentId) {
        val targetId = selectedAssessmentId ?: return@LaunchedEffect
        if (panelApi == null) return@LaunchedEffect
        isLoadingDetail = true
        when (val res = panelApi.loadAssessmentDetail(teacher.accessToken, targetId)) {
            is ApiCall.Ok -> {
                val d = res.value
                val idx = assessments.indexOfFirst { it.id == d.id }
                if (idx != -1) {
                    assessments[idx] = assessments[idx].copy(
                        totalMarks = d.totalMarks,
                        passingMarks = d.passingMarks,
                        status = d.status
                    )
                }
                studentMarks.clear()
                studentMarks.addAll(
                    d.students.map { s ->
                        StudentMarkRow(
                            studentId = s.studentId,
                            rollNumber = s.rollNumber,
                            name = s.studentName,
                            marksObtained = s.marksObtained,
                            isAbsent = s.isAbsent,
                            remarks = s.remarks
                        )
                    }
                )
            }
            is ApiCall.Err -> snackbar.showSnackbar(res.message)
        }
        isLoadingDetail = false
    }

    val currentAssessment = remember(selectedAssessmentId, assessments.toList()) {
        assessments.find { it.id == selectedAssessmentId }
            ?: assessments.firstOrNull()
            ?: AssessmentItem("", "No Assessment Selected", subject, todayDate, 50, 20, "UNIT_TEST", "SCHEDULED")
    }

    val stats = remember(studentMarks.toList(), currentAssessment) {
        val enteredRows = studentMarks.filter { !it.isAbsent && it.marksObtained != null }
        val entered = enteredRows.map { it.marksObtained!! }
        val avg = if (entered.isNotEmpty()) entered.average() else 0.0
        val avgPercent = if (currentAssessment.totalMarks > 0) ((avg / currentAssessment.totalMarks) * 100).toInt() else 0
        val topRow = enteredRows.maxByOrNull { it.marksObtained ?: 0.0 }
        val high = topRow?.marksObtained ?: 0.0
        val passed = enteredRows.count { (it.marksObtained ?: 0.0) >= currentAssessment.passingMarks }
        val rate = if (entered.isNotEmpty()) (passed * 100 / entered.size) else 0
        object {
            val averageMarks = avg
            val averagePct = avgPercent
            val highest = high
            val topperLabel = if (topRow != null) "Topper: ${topRow.name} (${topRow.marksObtained?.toInt()}/${currentAssessment.totalMarks})" else "No scores entered yet"
            val passRatePct = rate
            val passStudents = passed
            val totalEntered = entered.size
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
            // 1. TOP HEADER
            IFPScreenHeader(
                title = stringResource(R.string.tests_grading),
                subtitle = "${stringResource(R.string.action_tests_grading_sub)} · $todayDate",
                onBack = onBack,
                teacher = teacher,
                schoolName = schoolName,
                classroomName = classroomName.ifBlank { "Class 10-A" },
                subject = subject.ifBlank { "Physics" }
            )

            // 2. ACADEMIC OVERVIEW METRICS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GradingMetricCard(
                    icon = Icons.Default.Percent,
                    label = stringResource(R.string.grading_class_avg),
                    value = "${stats.averagePct}%",
                    sub = String.format("%.1f / %d marks", stats.averageMarks, currentAssessment.totalMarks),
                    color = Color(0xFF2563EB),
                    bg = Color(0xFFEFF6FF),
                    border = Color(0xFFDBEAFE),
                    modifier = Modifier.weight(1f)
                )
                GradingMetricCard(
                    icon = Icons.Default.EmojiEvents,
                    label = stringResource(R.string.grading_highest_marks),
                    value = "${stats.highest}",
                    sub = stats.topperLabel,
                    color = Color(0xFF16A34A),
                    bg = Color(0xFFDCFCE7),
                    border = Color(0xFFBBF7D0),
                    modifier = Modifier.weight(1f)
                )
                GradingMetricCard(
                    icon = Icons.Default.CheckCircle,
                    label = stringResource(R.string.grading_pass_rate),
                    value = "${stats.passRatePct}%",
                    sub = "${stats.passStudents} / ${stats.totalEntered} Passed",
                    color = Color(0xFF7C3AED),
                    bg = Color(0xFFF5F3FF),
                    border = Color(0xFFEDE9FE),
                    modifier = Modifier.weight(1f)
                )
                GradingMetricCard(
                    icon = Icons.Default.Assignment,
                    label = stringResource(R.string.grading_assessments),
                    value = "${assessments.size}",
                    sub = "Conducted this term",
                    color = Color(0xFFEA580C),
                    bg = Color(0xFFFFF7ED),
                    border = Color(0xFFFFEDD5),
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. ASSESSMENT SELECTOR CHIPS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.grading_active_test),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    assessments.forEach { test ->
                        val isSelected = test.id == selectedAssessmentId
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
                                .border(1.dp, if (isSelected) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(999.dp))
                                .clickable { selectedAssessmentId = test.id }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = test.name,
                                color = if (isSelected) Color(0xFF1D4ED8) else Color(0xFF334155),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "(${test.totalMarks}M)",
                                color = if (isSelected) Color(0xFF2563EB) else Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // 4. MARKS ENTRY TABLE
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
            ) {
                // Table Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.grading_roll_no), fontWeight = FontWeight.Bold, color = Color(0xFF475569), fontSize = 12.sp, modifier = Modifier.width(75.dp))
                    Text(stringResource(R.string.grading_student_name), fontWeight = FontWeight.Bold, color = Color(0xFF475569), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.grading_marks_obtained), fontWeight = FontWeight.Bold, color = Color(0xFF475569), fontSize = 12.sp, modifier = Modifier.width(150.dp))
                    Text(stringResource(R.string.grading_percentage), fontWeight = FontWeight.Bold, color = Color(0xFF475569), fontSize = 12.sp, modifier = Modifier.width(90.dp))
                    Text(stringResource(R.string.grading_grade), fontWeight = FontWeight.Bold, color = Color(0xFF475569), fontSize = 12.sp, modifier = Modifier.width(75.dp))
                    Text(stringResource(R.string.grading_attendance), fontWeight = FontWeight.Bold, color = Color(0xFF475569), fontSize = 12.sp, modifier = Modifier.width(105.dp))
                }

                // Table Rows
                if (isLoadingList || isLoadingDetail) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFEA580C))
                    }
                } else if (loadError != null && assessments.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(loadError!!, color = Color(0xFFDC2626), fontSize = 13.sp)
                            TextButton(onClick = { listReloadNonce++ }) {
                                Text(stringResource(R.string.action_retry), fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                            }
                        }
                    }
                } else if (assessments.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.grading_no_assessments), color = Color(0xFF64748B), fontSize = 13.sp)
                    }
                } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(studentMarks, key = { it.studentId }, contentType = { "student_mark" }) { row ->
                        val pct = if (row.marksObtained != null && currentAssessment.totalMarks > 0) {
                            ((row.marksObtained / currentAssessment.totalMarks) * 100).toInt()
                        } else null

                        val grade = when {
                            row.isAbsent -> "AB"
                            pct == null -> "—"
                            (row.marksObtained ?: 0.0) < currentAssessment.passingMarks -> "F"
                            pct >= 90 -> "A+"
                            pct >= 80 -> "A"
                            pct >= 70 -> "B+"
                            pct >= 60 -> "B"
                            pct >= 50 -> "C"
                            pct >= 40 -> "D"
                            else -> "F"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, Color(0xFFF1F5F9))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(row.rollNumber, color = Color(0xFF64748B), fontSize = 12.sp, modifier = Modifier.width(75.dp))

                            Text(row.name, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A), fontSize = 13.sp, modifier = Modifier.weight(1f))

                            Row(
                                modifier = Modifier.width(150.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (row.isAbsent) {
                                    Text("ABSENT", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                } else {
                                    Text(
                                        text = "${row.marksObtained?.roundToInt()?.toString() ?: "—"} / ${currentAssessment.totalMarks}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }

                            Text(
                                text = if (row.isAbsent) "—" else "${pct ?: 0}%",
                                color = Color(0xFF475569),
                                fontSize = 12.sp,
                                modifier = Modifier.width(90.dp)
                            )

                            Box(modifier = Modifier.width(75.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            when (grade) {
                                                "A+", "A" -> Color(0xFFDCFCE7)
                                                "B+", "B" -> Color(0xFFEFF6FF)
                                                "C", "D" -> Color(0xFFFEF3C7)
                                                "AB" -> Color(0xFFF1F5F9)
                                                else -> Color(0xFFFEE2E2)
                                            }
                                        )
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = grade,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = when (grade) {
                                            "A+", "A" -> Color(0xFF15803D)
                                            "B+", "B" -> Color(0xFF1D4ED8)
                                            "C", "D" -> Color(0xFFB45309)
                                            "AB" -> Color(0xFF64748B)
                                            else -> Color(0xFFDC2626)
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .width(105.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (row.isAbsent) Color(0xFFFEE2E2) else Color(0xFFDCFCE7))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (row.isAbsent) "Absent" else "Present",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (row.isAbsent) Color(0xFFDC2626) else Color(0xFF15803D)
                                )
                            }
                        }
                    }
                }
                }

                // Table Footer Summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total: ${currentAssessment.totalMarks} Marks · Pass: ${currentAssessment.passingMarks} · Status: ${currentAssessment.status}",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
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
    }
}

@Composable
private fun GradingMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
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
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(text = label, color = Color(0xFF64748B), fontSize = 11.sp)
            Text(text = value, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(1.dp))
            Text(text = sub, color = Color(0xFF94A3B8), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
