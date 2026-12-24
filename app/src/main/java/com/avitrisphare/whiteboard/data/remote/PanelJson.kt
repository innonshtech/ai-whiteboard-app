package com.avitrisphare.whiteboard.data.remote

import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class VerifiedLicense(
    val schoolName: String,
    val schoolId: String?,
    val schoolCode: String? = null,
    val schoolEmail: String? = null,
    val schoolPhone: String? = null,
    val classroomName: String,
    val classroomId: String?,
    val expiresAt: String? = null,
    val status: String = "VALID",
    val planId: String? = null,
    val planName: String? = null
)

sealed class LicenseCheckResult {
    data class Valid(val license: VerifiedLicense) : LicenseCheckResult()
    data class Expired(
        val schoolName: String,
        val classroomName: String,
        val expiresAt: String?,
        val schoolEmail: String?,
        val schoolPhone: String?,
        val message: String
    ) : LicenseCheckResult()
    data class SchoolInactive(
        val message: String,
        val schoolName: String? = null,
        val classroomName: String? = null,
        val schoolEmail: String? = null,
        val schoolPhone: String? = null
    ) : LicenseCheckResult()
    data class Invalid(val message: String) : LicenseCheckResult()
    data class NetworkError(val message: String) : LicenseCheckResult()
}

data class PanelTeacher(
    val id: String?,
    val name: String,
    val email: String,
    val subject: String,
    val accessToken: String,
    val refreshToken: String?,
    val schoolBoard: String? = null,
    val assignedStandards: List<String> = emptyList(),
    val schoolId: String? = null,
    val classroomIds: List<String> = emptyList(),
    val subjects: List<String> = emptyList()
)

data class TeacherSelfProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String?,
    val schoolName: String?,
    val schoolBoard: String? = null,
    val subjects: List<String>,
    val classrooms: List<String>,
    val assignedStandards: List<String> = emptyList(),
    val qualifications: String?,
    val experienceYears: Int?,
    val department: String?
)

data class QrNonce(val nonce: String, val expiresAt: String?)

data class ClassBriefing(
    val subject: String?,
    val attendance: String,
    val lastLesson: String,
    val homework: String,
    val timetableStatus: String = "Class schedule",
    val doubtsStatus: String = "Class queries",
    val assessmentsStatus: String = "Scores & grading"
) {
    companion object {
        fun waiting() = ClassBriefing(null, "Checking…", "Checking…", "Checking…")
        fun unavailable() = ClassBriefing(null, "Not marked", "No lesson yet", "Nothing to review")
    }
}

sealed class ApiCall<out T> {
    data class Ok<T>(val value: T) : ApiCall<T>()
    data class Err(
        val message: String,
        val licenseRejected: Boolean = false,
        val licenseExpired: Boolean = false,
        val errorCode: String? = null,
    ) : ApiCall<Nothing>()
}

sealed class QrPoll {
    data object Pending : QrPoll()
    data class Ready(val teacher: PanelTeacher) : QrPoll()
    data class Expired(val message: String) : QrPoll()
}

fun parseVerifyLicenseResult(json: String): LicenseCheckResult {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val status = root.str("status") ?: if (root.get("valid")?.asBoolean == true) "VALID" else "INVALID"
        val message = root.str("message") ?: "License check failed"
        val school = root.obj("school")
        val classroom = root.obj("classroom")
        val expiresAt = root.str("expiresAt")
        val schoolName = school?.str("name") ?: "School"
        val classroomName = classroom?.str("name") ?: "Classroom"
        val schoolEmail = school?.str("contactEmail")
        val schoolPhone = school?.str("contactPhone")

        when (status.uppercase()) {
            "VALID" -> LicenseCheckResult.Valid(
                VerifiedLicense(
                    schoolName = schoolName,
                    schoolId = school?.str("id"),
                    schoolCode = school?.str("code"),
                    schoolEmail = schoolEmail,
                    schoolPhone = schoolPhone,
                    classroomName = classroomName,
                    classroomId = classroom?.str("id"),
                    expiresAt = expiresAt,
                    status = "VALID",
                    planId = school?.str("planId"),
                    planName = school?.str("planName")
                )
            )
            "EXPIRED" -> LicenseCheckResult.Expired(
                schoolName = schoolName,
                classroomName = classroomName,
                expiresAt = expiresAt,
                schoolEmail = schoolEmail,
                schoolPhone = schoolPhone,
                message = message
            )
            "SCHOOL_INACTIVE" -> LicenseCheckResult.SchoolInactive(
                message = message,
                schoolName = school?.str("name"),
                classroomName = classroom?.str("name"),
                schoolEmail = schoolEmail,
                schoolPhone = schoolPhone
            )
            else -> LicenseCheckResult.Invalid(message)
        }
    } catch (_: Exception) {
        LicenseCheckResult.NetworkError("Invalid server response")
    }
}

fun parseVerifyResponse(json: String): ApiCall<VerifiedLicense> {
    return when (val res = parseVerifyLicenseResult(json)) {
        is LicenseCheckResult.Valid -> ApiCall.Ok(res.license)
        is LicenseCheckResult.Expired -> ApiCall.Err(res.message, licenseRejected = true, licenseExpired = true)
        is LicenseCheckResult.SchoolInactive -> ApiCall.Err(res.message, licenseRejected = false)
        is LicenseCheckResult.Invalid -> ApiCall.Err(res.message, licenseRejected = true)
        is LicenseCheckResult.NetworkError -> ApiCall.Err(res.message)
    }
}

fun parseQrSession(json: String): ApiCall<QrNonce> {
    val root = JsonParser.parseString(json).asJsonObject
    val nonce = root.str("nonce")
        ?: return ApiCall.Err("The server did not return a login code")
    return ApiCall.Ok(QrNonce(nonce, root.str("expiresAt")))
}

fun parseQrStatus(json: String): QrPoll {
    val root = JsonParser.parseString(json).asJsonObject
    return when (root.str("status")) {
        "PENDING" -> QrPoll.Pending
        "AUTHENTICATED" -> QrPoll.Ready(teacherFrom(root, nestedToken = true))
        else -> QrPoll.Expired(root.str("message") ?: "QR expired — refreshing")
    }
}

fun parseUserLogin(json: String): ApiCall<PanelTeacher> {
    val root = JsonParser.parseString(json).asJsonObject
    val teacher = teacherFrom(root, nestedToken = false)
    val role = root.obj("user")?.str("role")
    if (role != null && role != "TEACHER") {
        return ApiCall.Err("Only a teacher can sign in on this panel.")
    }
    if (teacher.accessToken.isBlank()) {
        return ApiCall.Err("The server did not return a session token")
    }
    return ApiCall.Ok(teacher)
}

fun parseTeacherSelfProfile(json: String): ApiCall<TeacherSelfProfile> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val subjects = root.getAsJsonArray("subjects")
            ?.mapNotNull { el -> el.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() } }
            ?: emptyList()
        val classrooms = root.getAsJsonArray("classrooms")
            ?.mapNotNull { el -> el.takeIf { it.isJsonObject }?.asJsonObject?.str("name")?.takeIf { it.isNotBlank() } }
            ?: emptyList()
        val assignedStandards = root.getAsJsonArray("classrooms")
            ?.mapNotNull { el -> el.takeIf { it.isJsonObject }?.asJsonObject?.str("standard")?.takeIf { it.isNotBlank() } }
            ?.distinct()
            ?: emptyList()
        ApiCall.Ok(
            TeacherSelfProfile(
                id = root.str("id").orEmpty(),
                name = root.str("name") ?: "Teacher",
                email = root.str("email").orEmpty(),
                phone = root.str("phone"),
                schoolName = root.str("schoolName"),
                schoolBoard = root.str("schoolBoard"),
                subjects = subjects,
                classrooms = classrooms,
                assignedStandards = assignedStandards,
                qualifications = root.str("qualifications"),
                experienceYears = root.int("experienceYears"),
                department = root.str("department")
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Could not load teacher profile")
    }
}

fun parseErrorMessage(json: String, fallback: String): String = parseApiError(json, fallback).message

private fun teacherFrom(root: JsonObject, nestedToken: Boolean): PanelTeacher {
    val user = root.obj("user")
    val accessToken = if (nestedToken) {
        root.obj("token")?.str("accessToken").orEmpty()
    } else {
        root.str("accessToken").orEmpty()
    }
    val subjectList = user?.getAsJsonArray("subjects")
        ?.mapNotNull { el ->
            el.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() }
        }
        ?.distinct()
        ?: emptyList()
    val subject = subjectList.firstOrNull() ?: "Class"
    val assignedStandards = user?.getAsJsonArray("classrooms")
        ?.mapNotNull { el -> el.takeIf { it.isJsonObject }?.asJsonObject?.str("standard")?.takeIf { it.isNotBlank() } }
        ?.distinct()
        ?: emptyList()
    return PanelTeacher(
        id = user?.str("id"),
        name = user?.str("name") ?: "Teacher",
        email = user?.str("email").orEmpty(),
        subject = subject,
        accessToken = accessToken,
        refreshToken = root.str("refreshToken"),
        schoolBoard = user?.str("schoolBoard"),
        assignedStandards = assignedStandards,
        schoolId = user?.str("schoolId"),
        classroomIds = user?.let { classroomIdsFrom(it) } ?: emptyList(),
        subjects = subjectList
    )
}

fun parseUserSchoolId(json: String): String? {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val user = root.obj("user") ?: root
        user.str("schoolId")?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun parseUserClassroomIds(json: String): List<String> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        classroomIdsFrom(root.obj("user") ?: root)
    } catch (_: Exception) {
        emptyList()
    }
}

fun parseUserSubjects(json: String): List<String> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val user = root.obj("user") ?: root
        user.getAsJsonArray("subjects")
            ?.mapNotNull { el ->
                el.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() }
            }
            ?.distinct()
            ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}

private fun classroomIdsFrom(obj: JsonObject): List<String> {
    val array = obj.getAsJsonArray("classrooms") ?: return emptyList()
    return array.mapNotNull { el ->
        when {
            el.isJsonObject -> el.asJsonObject.str("id")?.takeIf { it.isNotBlank() }
            else -> null
        }
    }
}

fun teacherMatchesLicensedSchool(teacherSchoolId: String?, licensedSchoolId: String?): Boolean {
    val licensed = licensedSchoolId?.trim()?.takeIf { it.isNotBlank() && it != "school" } ?: return true
    val teacher = teacherSchoolId?.trim()?.takeIf { it.isNotBlank() } ?: return false
    return teacher == licensed
}

fun teacherMatchesLicensedClassroom(
    teacherClassroomIds: List<String>,
    licensedClassroomId: String?
): Boolean {
    val licensed = licensedClassroomId?.trim()?.takeIf { it.isNotBlank() } ?: return true
    return teacherClassroomIds.any { it == licensed }
}

fun teacherMayAccessPanel(
    teacherSchoolId: String?,
    teacherClassroomIds: List<String>,
    licensedSchoolId: String?,
    licensedClassroomId: String?
): Boolean {
    return teacherMatchesLicensedSchool(teacherSchoolId, licensedSchoolId) &&
        teacherMatchesLicensedClassroom(teacherClassroomIds, licensedClassroomId)
}

fun panelAccessDeniedMessage(
    teacherSchoolId: String?,
    teacherClassroomIds: List<String>,
    licensedSchoolId: String?,
    licensedClassroomId: String?
): String? {
    if (!teacherMatchesLicensedSchool(teacherSchoolId, licensedSchoolId)) {
        return "This teacher belongs to another school."
    }
    if (!teacherMatchesLicensedClassroom(teacherClassroomIds, licensedClassroomId)) {
        return "You are not assigned to this classroom. Contact your administrator."
    }
    return null
}

/**
 * Fills the class home from the same feeds the teacher app uses:
 * assigned classes, today's attendance, homework waiting for review, and lessons.
 * A missing feed stays on an honest empty label instead of sample copy.
 */
fun buildClassBriefing(
    classroomId: String?,
    classroomName: String,
    classesJson: String?,
    lessonsJson: String?,
    attendanceJson: String?,
    homeworkJson: String?,
    timetableJson: String? = null,
    doubtsJson: String? = null,
    assessmentsJson: String? = null,
    nowMillis: Long = System.currentTimeMillis(),
    rosterJson: String? = null
): ClassBriefing {
    val classes = jsonObjects(classesJson, "items")
    val match = classes.firstOrNull { room ->
        val id = room.str("id")
        val name = room.str("name")
        (classroomId != null && id == classroomId) ||
            name.equals(classroomName, ignoreCase = true)
    }
    var subject = match?.str("subject")?.takeIf { it.isNotBlank() }

    val attendanceRooms = jsonObjects(attendanceJson, "classes")
    val attendance = attendanceRooms.firstOrNull { room ->
        val id = room.str("id")
        val name = room.str("name")
        (classroomId != null && id == classroomId) ||
            name.equals(classroomName, ignoreCase = true)
    }
    var attendanceLabel = when {
        attendance == null -> "Not marked"
        (attendance.int("todayMarkedCount") ?: 0) <= 0 -> "Not marked"
        else -> {
            val present = attendance.int("todayPresentCount") ?: 0
            val total = attendance.int("totalStudents") ?: 0
            if (total > 0) "$present of $total present" else "Marked"
        }
    }

    if (attendance == null && !rosterJson.isNullOrBlank()) {
        try {
            val root = JsonParser.parseString(rosterJson).asJsonObject
            if (subject.isNullOrBlank()) {
                subject = root.str("subject")?.takeIf { it.isNotBlank() }
            }
            val summary = root.obj("summary")
            if (summary != null) {
                val total = summary.int("total") ?: 0
                val present = summary.int("present") ?: 0
                val unmarked = summary.int("unmarked") ?: total
                val marked = (total - unmarked).coerceAtLeast(0)
                attendanceLabel = when {
                    marked <= 0 -> "Not marked"
                    total > 0 -> "$present of $total present"
                    else -> "Marked"
                }
            }
        } catch (_: Exception) {
            // keep default label
        }
    }

    val lessons = jsonObjects(lessonsJson, "items")
    val lastLesson = lessons
        .mapNotNull { lesson ->
            val title = lesson.str("title")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val at = lesson.str("scheduledAt")?.let(::parseInstantMillis) ?: return@mapNotNull null
            title to at
        }
        .let { timed ->
            val past = timed.filter { it.second <= nowMillis }.maxByOrNull { it.second }
            val next = timed.filter { it.second > nowMillis }.minByOrNull { it.second }
            when {
                past != null -> past.first
                next != null -> "Next: ${next.first}"
                else -> "No lesson yet"
            }
        }

    val homeworkItems = jsonObjects(homeworkJson, "data", "items")
    val matchingHomework = homeworkItems.filter { item ->
        val id = item.str("classroomId")
        val name = item.str("classroomName")
        when {
            classroomId != null && id == classroomId -> true
            name.equals(classroomName, ignoreCase = true) -> true
            classroomId == null && name.isNullOrBlank() && id.isNullOrBlank() -> true
            else -> false
        }
    }
    val toReview = matchingHomework.sumOf { it.int("pendingReviewCount") ?: 0 }
    val activeCount = matchingHomework.count { item ->
        val status = item.str("status")
        !status.equals("DRAFT", ignoreCase = true) &&
            !status.equals("CLOSED", ignoreCase = true) &&
            !status.equals("ARCHIVED", ignoreCase = true)
    }
    val homeworkLabel = when {
        toReview == 1 -> "1 to review"
        toReview > 1 -> "$toReview to review"
        activeCount > 0 -> "$activeCount active"
        else -> "Nothing to review"
    }

    val todayName = java.text.SimpleDateFormat("EEEE", java.util.Locale.ENGLISH)
        .format(java.util.Date(nowMillis))
    val allPeriods = jsonObjects(timetableJson)
    val todayPeriods = allPeriods.filter { p ->
        val dayMatches = p.str("day").equals(todayName, ignoreCase = true)
        val roomOk = classroomId == null ||
            p.str("classroomId") == classroomId ||
            p.str("className").equals(classroomName, ignoreCase = true) ||
            (p.bool("isSubstitute") == true)
        dayMatches && roomOk
    }
    val timetableLabel = when {
        timetableJson == null -> "Class schedule"
        todayPeriods.isEmpty() -> "No periods today"
        todayPeriods.size == 1 -> "1 period today"
        else -> "${todayPeriods.size} periods today"
    }

    val doubts = jsonObjects(doubtsJson, "data")
    val openDoubts = doubts.count { !it.str("status").equals("RESOLVED", ignoreCase = true) }
    val doubtsLabel = when {
        doubtsJson == null -> "Class queries"
        openDoubts == 0 -> "All resolved"
        openDoubts == 1 -> "1 open doubt"
        else -> "$openDoubts open doubts"
    }

    val assessments = jsonObjects(assessmentsJson, "data").filter { a ->
        classroomId == null ||
            a.str("classroomId") == classroomId ||
            a.str("classroomName").equals(classroomName, ignoreCase = true)
    }
    val publishedCount = assessments.count { it.str("status").equals("PUBLISHED", ignoreCase = true) }
    val assessmentsLabel = when {
        assessmentsJson == null -> "Scores & grading"
        assessments.isEmpty() -> "No tests yet"
        publishedCount > 0 -> "${assessments.size} tests · $publishedCount published"
        else -> "${assessments.size} scheduled"
    }

    return ClassBriefing(
        subject = subject,
        attendance = attendanceLabel,
        lastLesson = lastLesson,
        homework = homeworkLabel,
        timetableStatus = timetableLabel,
        doubtsStatus = doubtsLabel,
        assessmentsStatus = assessmentsLabel
    )
}

private fun jsonObjects(json: String?, vararg keys: String): List<JsonObject> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val root = JsonParser.parseString(json)
        val array = when {
            root.isJsonArray -> root.asJsonArray
            root.isJsonObject -> {
                val obj = root.asJsonObject
                keys.firstNotNullOfOrNull { key ->
                    obj.get(key)?.takeIf { it.isJsonArray }?.asJsonArray
                }
            }
            else -> null
        } ?: return emptyList()
        array.mapNotNull { element ->
            if (element.isJsonObject) element.asJsonObject else null
        }
    } catch (_: Exception) {
        emptyList()
    }
}

// ── Attendance ───────────────────────────────────────────────────────────────

enum class PanelAttendanceStatus {
    PRESENT,
    ABSENT,
    LATE,
    LEAVE
}

data class PanelAttendanceClass(
    val id: String,
    val name: String,
    val subject: String?,
    val totalStudents: Int,
    val todayMarkedCount: Int,
    val todayPresentCount: Int
)

data class PanelAttendanceStudent(
    val id: String,
    val rollNumber: String,
    val name: String,
    val status: PanelAttendanceStatus,
    val isMarkedOnServer: Boolean,
    val isApprovedLeave: Boolean,
    val remarks: String?,
    val attendancePercentage: Int
)

data class PanelLiveLecture(
    val subject: String,
    val roomNumber: String,
    val startTime: String,
    val endTime: String,
    val state: String
)

data class PanelClassRoster(
    val classroomId: String,
    val className: String,
    val branchName: String,
    val subject: String?,
    val date: String,
    val isLocked: Boolean,
    val isPanelSynced: Boolean,
    val students: List<PanelAttendanceStudent>,
    val canMarkLive: Boolean = false,
    val liveLecture: PanelLiveLecture? = null,
    val lectures: List<PanelLiveLecture> = emptyList()
)

fun parseClockToMinutes(clock: String): Int? {
    val trimmed = clock.trim()
    val match = Regex("""^(\d{1,2}):(\d{2})\s*(AM|PM)?$""", RegexOption.IGNORE_CASE).matchEntire(trimmed)
        ?: return null
    var hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    if (minute !in 0..59) return null
    val meridiem = match.groupValues[3].uppercase()
    if (meridiem == "PM" && hour < 12) hour += 12
    if (meridiem == "AM" && hour == 12) hour = 0
    if (hour !in 0..23) return null
    return hour * 60 + minute
}

fun currentLocalMinutes(): Int {
    val cal = java.util.Calendar.getInstance()
    return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
}

fun resolveLiveLecture(
    lectures: List<PanelLiveLecture>,
    serverLiveLecture: PanelLiveLecture?,
    nowMinutes: Int = currentLocalMinutes()
): PanelLiveLecture? {
    if (serverLiveLecture != null) return serverLiveLecture
    for (lecture in lectures) {
        val start = parseClockToMinutes(lecture.startTime)
        val end = parseClockToMinutes(lecture.endTime)
        if (start != null && end != null && nowMinutes in start..end) {
            return lecture.copy(state = "live")
        }
        if (lecture.state.equals("live", ignoreCase = true)) {
            return lecture
        }
    }
    return null
}

data class PanelAttendanceRecordInput(
    val studentId: String,
    val status: String,
    val remarks: String? = null,
    val source: String = "PANEL_SYNC"
)

data class PanelMarkAttendanceResult(
    val success: Boolean,
    val count: Int,
    val absentCount: Int,
    val guardianAlertCount: Int
)

fun parseAttendanceClasses(json: String): ApiCall<List<PanelAttendanceClass>> {
    return try {
        val list = jsonObjects(json, "classes").mapNotNull { obj ->
            val id = obj.str("id") ?: return@mapNotNull null
            PanelAttendanceClass(
                id = id,
                name = obj.str("name") ?: "Class",
                subject = obj.str("subject")?.takeIf { it.isNotBlank() },
                totalStudents = obj.int("totalStudents") ?: 0,
                todayMarkedCount = obj.int("todayMarkedCount") ?: 0,
                todayPresentCount = obj.int("todayPresentCount") ?: 0
            )
        }
        ApiCall.Ok(list)
    } catch (_: Exception) {
        ApiCall.Err("Could not parse classroom list")
    }
}

fun parseClassRoster(json: String): ApiCall<PanelClassRoster> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val classroomId = root.str("classroomId")
            ?: return ApiCall.Err("Classroom ID missing in server response")
        val studentsArray = root.getAsJsonArray("students")
        val students = mutableListOf<PanelAttendanceStudent>()
        if (studentsArray != null) {
            for (el in studentsArray) {
                if (!el.isJsonObject) continue
                val obj = el.asJsonObject
                val id = obj.str("id") ?: continue
                val attendanceObj = obj.obj("attendance")
                val isApprovedLeave = obj.get("isApprovedLeave")?.takeIf { !it.isJsonNull }?.asBoolean == true
                val rawStatus = attendanceObj?.str("status")?.uppercase()
                val status = when (rawStatus) {
                    "ABSENT" -> PanelAttendanceStatus.ABSENT
                    "LATE" -> PanelAttendanceStatus.LATE
                    "LEAVE" -> PanelAttendanceStatus.LEAVE
                    "PRESENT" -> PanelAttendanceStatus.PRESENT
                    else -> if (isApprovedLeave) PanelAttendanceStatus.LEAVE else PanelAttendanceStatus.PRESENT
                }
                val isMarkedOnServer = attendanceObj != null && !isApprovedLeave
                students.add(
                    PanelAttendanceStudent(
                        id = id,
                        rollNumber = obj.str("rollNumber") ?: "-",
                        name = obj.str("name") ?: "Student",
                        status = status,
                        isMarkedOnServer = isMarkedOnServer,
                        isApprovedLeave = isApprovedLeave,
                        remarks = attendanceObj?.str("remarks"),
                        attendancePercentage = obj.int("attendancePercentage") ?: 100
                    )
                )
            }
        }
        val liveObj = root.obj("liveLecture")
        val liveLecture = liveObj?.let { lecture ->
            PanelLiveLecture(
                subject = lecture.str("subject").orEmpty(),
                roomNumber = lecture.str("roomNumber").orEmpty(),
                startTime = lecture.str("startTime").orEmpty(),
                endTime = lecture.str("endTime").orEmpty(),
                state = lecture.str("state").orEmpty()
            )
        }
        val lecturesArray = root.getAsJsonArray("lectures")
        val lectures = buildList {
            if (lecturesArray != null) {
                for (el in lecturesArray) {
                    if (!el.isJsonObject) continue
                    val lecture = el.asJsonObject
                    add(
                        PanelLiveLecture(
                            subject = lecture.str("subject").orEmpty(),
                            roomNumber = lecture.str("roomNumber").orEmpty(),
                            startTime = lecture.str("startTime").orEmpty(),
                            endTime = lecture.str("endTime").orEmpty(),
                            state = lecture.str("state").orEmpty()
                        )
                    )
                }
            }
        }
        ApiCall.Ok(
            PanelClassRoster(
                classroomId = classroomId,
                className = root.str("className") ?: "Classroom",
                branchName = root.str("branchName").orEmpty(),
                subject = root.str("subject")?.takeIf { it.isNotBlank() },
                date = root.str("date").orEmpty(),
                isLocked = root.get("isLocked")?.takeIf { !it.isJsonNull }?.asBoolean == true,
                isPanelSynced = root.get("isPanelSynced")?.takeIf { !it.isJsonNull }?.asBoolean == true,
                students = students,
                canMarkLive = root.get("canMarkLive")?.takeIf { !it.isJsonNull }?.asBoolean == true,
                liveLecture = liveLecture,
                lectures = lectures
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed attendance roster from server")
    }
}

fun parseMarkAttendanceResult(json: String): ApiCall<PanelMarkAttendanceResult> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        ApiCall.Ok(
            PanelMarkAttendanceResult(
                success = root.get("success")?.takeIf { !it.isJsonNull }?.asBoolean ?: true,
                count = root.int("count") ?: 0,
                absentCount = root.int("absentCount") ?: 0,
                guardianAlertCount = root.int("guardianAlertCount") ?: 0
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed attendance submit response")
    }
}

// ── Equation recognition ─────────────────────────────────────────────────────

/**
 * Structured result from POST /api/v1/math/recognize-equation.
 * [latex] is always present on success; [confidence] is 0..1 from the provider,
 * or -1f when the backend does not report it.
 */
data class MathRecognitionResponse(
    val latex: String,
    val mathml: String?,
    val confidence: Float,
    val error: String?
)

fun parseMathRecognitionResponse(json: String): ApiCall<MathRecognitionResponse> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val success = root.get("success")?.asBoolean ?: true
        val error = root.str("error")
        if (!success) {
            return ApiCall.Err(error ?: "Recognition failed")
        }
        val latex = root.str("latex")?.trim()
        if (latex.isNullOrBlank()) {
            return ApiCall.Err(error ?: "Recognition returned no LaTeX")
        }
        val confidence = try {
            root.get("confidence")?.takeIf { !it.isJsonNull }?.asFloat ?: -1f
        } catch (_: Exception) {
            -1f
        }
        ApiCall.Ok(
            MathRecognitionResponse(
                latex = latex,
                mathml = root.str("mathml"),
                confidence = confidence,
                error = error
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Malformed recognition response")
    }
}

// ── Internal helpers ──────────────────────────────────────────────────────────

private fun parseInstantMillis(value: String): Long? {
    return try {
        java.time.Instant.parse(value).toEpochMilli()
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.obj(name: String): JsonObject? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonObject) return null
    return value.asJsonObject
}

private fun JsonObject.str(name: String): String? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return value.asString
}

private fun JsonObject.int(name: String): Int? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asInt
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.dbl(name: String): Double? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asDouble
    } catch (_: Exception) {
        null
    }
}

private fun JsonObject.bool(name: String): Boolean? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonPrimitive) return null
    return try {
        value.asBoolean
    } catch (_: Exception) {
        null
    }
}

// ── Attendance, Timetable, Assessments & Doubts payloads ────────────────────

data class RemoteAttendanceClass(
    val id: String,
    val name: String,
    val subject: String?,
    val totalStudents: Int,
    val todayMarkedCount: Int,
    val todayPresentCount: Int
)

data class RemoteAttendanceStudent(
    val id: String,
    val rollNumber: String,
    val name: String,
    val status: String?,
    val remarks: String?,
    val source: String?,
    val attendancePercentage: Int,
    val isLowAttendance: Boolean,
    val isApprovedLeave: Boolean
)

data class RemoteAttendanceRoster(
    val classroomId: String,
    val className: String,
    val subject: String?,
    val date: String,
    val isPanelSynced: Boolean,
    val isLocked: Boolean,
    val isCorrectionApproved: Boolean,
    val students: List<RemoteAttendanceStudent>
)

data class RemoteMarkAttendanceResult(
    val success: Boolean,
    val count: Int,
    val absentCount: Int,
    val guardianAlertCount: Int
)

data class RemoteTimetablePeriod(
    val id: String,
    val classroomId: String,
    val day: String,
    val periodNumber: Int,
    val startTime: String,
    val endTime: String,
    val subject: String,
    val className: String,
    val roomNumber: String,
    val teacherName: String = "",
    val topic: String? = null,
    val isSubstitute: Boolean = false,
    val substituteForTeacher: String? = null
)

data class RemoteCalendarEvent(
    val id: String,
    val title: String,
    val date: String,
    val startTime: String?,
    val endTime: String?,
    val type: String
)

data class RemoteAssessmentSummary(
    val id: String,
    val classroomId: String,
    val classroomName: String,
    val name: String,
    val subject: String,
    val type: String,
    val date: String,
    val totalMarks: Int,
    val status: String,
    val publishedAt: String?,
    val totalStudents: Int,
    val marksEnteredCount: Int,
    val averagePercentage: Int?
)

data class RemoteStudentMark(
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val marksObtained: Double?,
    val isAbsent: Boolean,
    val remarks: String?,
    val letterGrade: String?
)

data class RemoteAssessmentDetail(
    val id: String,
    val classroomId: String,
    val classroomName: String,
    val name: String,
    val subject: String,
    val type: String,
    val date: String,
    val totalMarks: Int,
    val passingMarks: Int,
    val status: String,
    val publishedAt: String?,
    val isEditable: Boolean,
    val hoursRemainingToEdit: Int?,
    val students: List<RemoteStudentMark>
)

data class RemoteDoubtMessage(
    val id: String,
    val senderRole: String,
    val senderName: String,
    val text: String,
    val imageUrls: List<String> = emptyList(),
    val createdAt: String = ""
)

data class RemoteDoubtThread(
    val id: String,
    val studentName: String,
    val studentRoll: String,
    val classroomName: String,
    val subject: String,
    val chapterTag: String,
    val question: String,
    val attachmentName: String?,
    val timeAgo: String,
    val isResolved: Boolean,
    val isOverdue: Boolean,
    val teacherReply: String?,
    val messages: List<RemoteDoubtMessage> = emptyList()
)

fun parseAttendanceRoster(json: String): ApiCall<RemoteAttendanceRoster> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val classroomId = root.str("classroomId") ?: return ApiCall.Err("Missing classroomId")
        val arr = root.getAsJsonArray("students")
        val students = arr?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val id = o.str("id") ?: return@mapNotNull null
            val att = o.obj("attendance")
            RemoteAttendanceStudent(
                id = id,
                rollNumber = o.str("rollNumber") ?: "-",
                name = o.str("name") ?: "Student",
                status = att?.str("status"),
                remarks = att?.str("remarks"),
                source = att?.str("source"),
                attendancePercentage = o.int("attendancePercentage") ?: 100,
                isLowAttendance = o.bool("isLowAttendance") ?: false,
                isApprovedLeave = o.bool("isApprovedLeave") ?: false
            )
        } ?: emptyList()
        ApiCall.Ok(
            RemoteAttendanceRoster(
                classroomId = classroomId,
                className = root.str("className") ?: "Class",
                subject = root.str("subject"),
                date = root.str("date").orEmpty(),
                isPanelSynced = root.bool("isPanelSynced") ?: false,
                isLocked = root.bool("isLocked") ?: false,
                isCorrectionApproved = root.bool("isCorrectionApproved") ?: false,
                students = students
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Could not parse attendance roster")
    }
}

fun parseTimetablePeriods(json: String): List<RemoteTimetablePeriod> {
    return jsonObjects(json).mapNotNull { o ->
        val id = o.str("id") ?: return@mapNotNull null
        RemoteTimetablePeriod(
            id = id,
            classroomId = o.str("classroomId").orEmpty(),
            day = o.str("day") ?: "Monday",
            periodNumber = o.int("periodNumber") ?: 1,
            startTime = o.str("startTime") ?: "",
            endTime = o.str("endTime") ?: "",
            subject = o.str("subject") ?: "Class",
            className = o.str("className") ?: "Class",
            roomNumber = o.str("roomNumber") ?: "—",
            teacherName = o.str("teacherName").orEmpty(),
            topic = o.str("topic"),
            isSubstitute = o.bool("isSubstitute") ?: false,
            substituteForTeacher = o.str("substituteForTeacher")
        )
    }
}

fun parseCalendarEvents(json: String): List<RemoteCalendarEvent> {
    return jsonObjects(json).mapNotNull { o ->
        val id = o.str("id") ?: return@mapNotNull null
        RemoteCalendarEvent(
            id = id,
            title = o.str("title") ?: "Event",
            date = o.str("date").orEmpty(),
            startTime = o.str("startTime"),
            endTime = o.str("endTime"),
            type = o.str("type") ?: "EVENT"
        )
    }
}

fun parseAssessmentsList(json: String): List<RemoteAssessmentSummary> {
    return jsonObjects(json, "data").mapNotNull { o ->
        val id = o.str("id") ?: return@mapNotNull null
        RemoteAssessmentSummary(
            id = id,
            classroomId = o.str("classroomId").orEmpty(),
            classroomName = o.str("classroomName") ?: "Class",
            name = o.str("name") ?: o.str("title") ?: "Assessment",
            subject = o.str("subject") ?: "General",
            type = o.str("type") ?: "UNIT_TEST",
            date = o.str("date").orEmpty(),
            totalMarks = o.int("totalMarks") ?: 50,
            status = o.str("status") ?: "SCHEDULED",
            publishedAt = o.str("publishedAt"),
            totalStudents = o.int("totalStudents") ?: 0,
            marksEnteredCount = o.int("marksEnteredCount") ?: 0,
            averagePercentage = o.int("averagePercentage")
        )
    }
}

fun parseAssessmentDetail(json: String): ApiCall<RemoteAssessmentDetail> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val data = root.obj("data") ?: root
        val id = data.str("id") ?: return ApiCall.Err("Missing assessment id")
        val totalMarks = data.int("totalMarks") ?: 50
        val students = data.getAsJsonArray("students")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val s = el.asJsonObject
            val sid = s.str("studentId") ?: return@mapNotNull null
            RemoteStudentMark(
                studentId = sid,
                studentName = s.str("studentName") ?: "Student",
                rollNumber = s.str("rollNumber") ?: "-",
                marksObtained = s.dbl("marksObtained"),
                isAbsent = s.bool("isAbsent") ?: false,
                remarks = s.str("remarks"),
                letterGrade = s.str("letterGrade")
            )
        } ?: emptyList()
        ApiCall.Ok(
            RemoteAssessmentDetail(
                id = id,
                classroomId = data.str("classroomId").orEmpty(),
                classroomName = data.str("classroomName") ?: "Class",
                name = data.str("name") ?: data.str("title") ?: "Assessment",
                subject = data.str("subject") ?: "General",
                type = data.str("type") ?: "UNIT_TEST",
                date = data.str("date").orEmpty(),
                totalMarks = totalMarks,
                passingMarks = data.int("passingMarks") ?: (totalMarks * 40 / 100),
                status = data.str("status") ?: "SCHEDULED",
                publishedAt = data.str("publishedAt"),
                isEditable = data.bool("isEditable") ?: true,
                hoursRemainingToEdit = data.int("hoursRemainingToEdit"),
                students = students
            )
        )
    } catch (_: Exception) {
        ApiCall.Err("Could not parse assessment details")
    }
}

fun parseDoubtsList(json: String): List<RemoteDoubtThread> {
    return jsonObjects(json, "data").mapNotNull { o ->
        parseSingleDoubtObject(o)
    }
}

fun parseDoubtMutation(json: String): ApiCall<RemoteDoubtThread> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val target = root.obj("doubt") ?: root.obj("data") ?: root
        val parsed = parseSingleDoubtObject(target)
            ?: return ApiCall.Err("Malformed doubt thread response")
        ApiCall.Ok(parsed)
    } catch (_: Exception) {
        ApiCall.Err("Could not parse doubt response")
    }
}

private fun parseSingleDoubtObject(o: JsonObject): RemoteDoubtThread? {
    val id = o.str("id") ?: return null
    val messages = o.getAsJsonArray("messages")
    val messageObjects = messages
        ?.mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
        ?: emptyList()
    val parsedMessages = messageObjects.mapIndexed { idx, m ->
        val rawAtt = m.get("attachments")
        val urls = when {
            rawAtt != null && rawAtt.isJsonArray -> rawAtt.asJsonArray.mapNotNull { el ->
                when {
                    el.isJsonPrimitive -> el.asString.trim().takeIf { it.isNotEmpty() }
                    el.isJsonObject -> el.asJsonObject.str("url")?.trim()?.takeIf { it.isNotEmpty() }
                    else -> null
                }
            }
            rawAtt != null && rawAtt.isJsonObject -> listOfNotNull(
                rawAtt.asJsonObject.str("imageUrl")?.trim()?.takeIf { it.isNotEmpty() }
                    ?: rawAtt.asJsonObject.str("url")?.trim()?.takeIf { it.isNotEmpty() }
            )
            else -> emptyList()
        }
        RemoteDoubtMessage(
            id = m.str("id") ?: "$id-msg-$idx",
            senderRole = m.str("senderRole").orEmpty(),
            senderName = m.str("senderName") ?: "User",
            text = m.str("text").orEmpty(),
            imageUrls = urls,
            createdAt = m.str("createdAt").orEmpty()
        )
    }
    val teacherReply = messageObjects
        .lastOrNull { m ->
            m.str("senderRole").equals("teacher", ignoreCase = true) ||
                m.str("senderRole").equals("TEACHER", ignoreCase = true)
        }
        ?.str("text")
    val attachments = o.getAsJsonArray("attachments")
    val attachmentName = attachments
        ?.firstOrNull()
        ?.takeIf { it.isJsonObject }
        ?.asJsonObject
        ?.let { it.str("url") ?: it.str("name") }
    val status = o.str("status") ?: "OPEN"
    return RemoteDoubtThread(
        id = id,
        studentName = o.str("studentName") ?: "Student",
        studentRoll = o.str("studentRoll").orEmpty(),
        classroomName = o.str("classroomName").orEmpty(),
        subject = o.str("subject") ?: "General",
        chapterTag = o.str("chapterTag") ?: o.str("topic") ?: "General",
        question = o.str("question").orEmpty(),
        attachmentName = attachmentName,
        timeAgo = o.str("timeAgo") ?: o.str("createdAt").orEmpty(),
        isResolved = status.equals("RESOLVED", ignoreCase = true),
        isOverdue = o.bool("isOverdue") ?: false,
        teacherReply = teacherReply,
        messages = parsedMessages
    )
}

data class PanelHomeworkAttachment(
    val url: String,
    val name: String,
    val mimeType: String,
    val size: String
)

data class PanelHomeworkItem(
    val id: String,
    val classroomId: String,
    val classroomName: String,
    val subject: String,
    val title: String,
    val description: String,
    val dueDate: String,
    val status: String,
    val totalStudents: Int,
    val submittedCount: Int,
    val pendingReviewCount: Int,
    val attachments: List<PanelHomeworkAttachment>
)

data class PanelHomeworkSubmission(
    val id: String,
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val submittedAt: String,
    val status: String,
    val studentNote: String,
    val attachments: List<PanelHomeworkAttachment>
)

private fun parseHomeworkAttachments(array: com.google.gson.JsonArray?): List<PanelHomeworkAttachment> {
    return array
        ?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val a = el.asJsonObject
            val url = a.str("url") ?: a.str("fileUrl") ?: return@mapNotNull null
            val name = a.str("name")
                ?: a.str("fileName")
                ?: url.substringAfterLast('/').substringBefore('?').ifBlank { "Attachment" }
            PanelHomeworkAttachment(
                url = url,
                name = name,
                mimeType = a.str("mimeType") ?: a.str("contentType") ?: "",
                size = a.str("size") ?: a.str("fileSize") ?: ""
            )
        }
        .orEmpty()
}

fun parseHomeworkList(json: String): ApiCall<List<PanelHomeworkItem>> {
    val rows = jsonObjects(json, "data", "items")
    val list = rows.mapNotNull { o ->
        val id = o.str("id") ?: return@mapNotNull null
        PanelHomeworkItem(
            id = id,
            classroomId = o.str("classroomId").orEmpty(),
            classroomName = o.str("classroomName").orEmpty(),
            subject = o.str("subject").orEmpty(),
            title = o.str("title") ?: "Untitled Homework",
            description = o.str("description").orEmpty(),
            dueDate = o.str("dueDate").orEmpty(),
            status = (o.str("status") ?: "ACTIVE").uppercase(java.util.Locale.ROOT),
            totalStudents = o.int("totalStudents") ?: 0,
            submittedCount = o.int("submittedCount") ?: 0,
            pendingReviewCount = o.int("pendingReviewCount") ?: 0,
            attachments = parseHomeworkAttachments(o.getAsJsonArray("attachments"))
        )
    }
    return ApiCall.Ok(list)
}

fun parseHomeworkSubmissions(json: String): ApiCall<List<PanelHomeworkSubmission>> {
    return try {
        val root = JsonParser.parseString(json).asJsonObject
        val data = root.obj("data") ?: root
        val rows = data.getAsJsonArray("submissions")
            ?.mapNotNull { el -> if (el.isJsonObject) el.asJsonObject else null }
            .orEmpty()
        val list = rows.mapNotNull { s ->
            val id = s.str("id") ?: return@mapNotNull null
            PanelHomeworkSubmission(
                id = id,
                studentId = s.str("studentId").orEmpty(),
                studentName = s.str("studentName") ?: "Student",
                rollNumber = s.str("rollNumber").orEmpty(),
                submittedAt = s.str("submittedAt").orEmpty(),
                status = (s.str("status") ?: "PENDING").uppercase(java.util.Locale.ROOT),
                studentNote = s.str("studentNote") ?: s.str("textResponse") ?: "",
                attachments = parseHomeworkAttachments(s.getAsJsonArray("attachments"))
            )
        }
        ApiCall.Ok(list)
    } catch (_: Exception) {
        ApiCall.Err("Could not load student submissions")
    }
}
