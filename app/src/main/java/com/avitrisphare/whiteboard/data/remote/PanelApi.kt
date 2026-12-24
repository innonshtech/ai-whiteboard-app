package com.avitrisphare.whiteboard.data.remote

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class PanelApi(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val gson: Gson = Gson()
) {
    suspend fun checkLicense(licenseKey: String, panelId: String): LicenseCheckResult {
        val body = gson.toJson(mapOf("licenseKey" to licenseKey, "panelId" to panelId))
        return when (val http = post("/api/v1/licenses/verify", body)) {
            is HttpResult.Failed -> LicenseCheckResult.NetworkError(http.err.message)
            is HttpResult.Body -> parseVerifyLicenseResult(http.json)
        }
    }

    suspend fun verifyLicense(licenseKey: String, panelId: String): ApiCall<VerifiedLicense> {
        return when (val res = checkLicense(licenseKey, panelId)) {
            is LicenseCheckResult.Valid -> ApiCall.Ok(res.license)
            is LicenseCheckResult.Expired -> ApiCall.Err(res.message, licenseRejected = false, licenseExpired = true)
            is LicenseCheckResult.SchoolInactive -> ApiCall.Err(res.message, licenseRejected = false)
            is LicenseCheckResult.Invalid -> ApiCall.Err(res.message, licenseRejected = true)
            is LicenseCheckResult.NetworkError -> ApiCall.Err(res.message)
        }
    }

    suspend fun createQrSession(licenseKey: String, panelId: String): ApiCall<QrNonce> {
        val key = java.net.URLEncoder.encode(licenseKey.trim(), "UTF-8")
        val panel = java.net.URLEncoder.encode(panelId.trim(), "UTF-8")
        val path = "/api/v1/auth/qr-session?licenseKey=$key&panelId=$panel"
        return when (val http = get(path)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseQrSession(http.json)
        }
    }

    suspend fun pollQr(nonce: String): ApiCall<QrPoll> {
        return when (val http = get("/api/v1/auth/qr-status/$nonce")) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> {
                when (val poll = parseQrStatus(http.json)) {
                    is QrPoll.Ready -> ApiCall.Ok(QrPoll.Ready(enrichTeacherFromMe(poll.teacher)))
                    else -> ApiCall.Ok(poll)
                }
            }
        }
    }

    suspend fun login(email: String, password: String, licenseKey: String? = null): ApiCall<PanelTeacher> {
        val key = licenseKey?.trim().orEmpty()
        if (key.isBlank()) {
            return ApiCall.Err("This panel has no school license. Activate a license first.")
        }
        val body = gson.toJson(
            mapOf(
                "email" to email,
                "password" to password,
                "licenseKey" to key
            )
        )
        val http = when (val panelLogin = post("/api/v1/auth/panel-login", body)) {
            is HttpResult.Body -> panelLogin
            is HttpResult.Failed -> {
                if (panelLogin.httpStatus == 404) {
                    post("/api/v1/users/login", body)
                } else {
                    panelLogin
                }
            }
        }
        val parsed = when (http) {
            is HttpResult.Failed -> return http.err
            is HttpResult.Body -> parseUserLogin(http.json)
        }
        val teacher = (parsed as? ApiCall.Ok)?.value ?: return parsed
        return ApiCall.Ok(enrichTeacherFromMe(teacher))
    }

    private suspend fun enrichTeacherFromMe(teacher: PanelTeacher): PanelTeacher {
        if (!teacher.schoolId.isNullOrBlank() && teacher.classroomIds.isNotEmpty() && teacher.subjects.isNotEmpty()) {
            return teacher
        }
        return when (val me = get("/api/v1/users/me", teacher.accessToken)) {
            is HttpResult.Failed -> teacher
            is HttpResult.Body -> {
                val meSubjects = teacher.subjects.ifEmpty { parseUserSubjects(me.json) }
                val primarySubject = if (teacher.subject.isBlank() || teacher.subject.equals("Class", ignoreCase = true)) {
                    meSubjects.firstOrNull() ?: teacher.subject
                } else {
                    teacher.subject
                }
                teacher.copy(
                    schoolId = teacher.schoolId ?: parseUserSchoolId(me.json),
                    classroomIds = teacher.classroomIds.ifEmpty { parseUserClassroomIds(me.json) },
                    subjects = meSubjects,
                    subject = primarySubject
                )
            }
        }
    }

    suspend fun logout(accessToken: String) {
        if (accessToken.isBlank()) return
        post("/api/v1/auth/logout", "{}", accessToken)
    }

    enum class SessionCheckResult {
        Valid,
        Unauthorized,
        NetworkError
    }

    suspend fun checkTeacherSession(accessToken: String): SessionCheckResult {
        if (accessToken.isBlank()) return SessionCheckResult.Unauthorized
        return when (val http = get("/api/v1/users/me", accessToken)) {
            is HttpResult.Body -> SessionCheckResult.Valid
            is HttpResult.Failed -> {
                if (http.httpStatus == 401 || http.httpStatus == 403) {
                    SessionCheckResult.Unauthorized
                } else {
                    SessionCheckResult.NetworkError
                }
            }
        }
    }

    suspend fun getTeacherProfile(accessToken: String): ApiCall<TeacherSelfProfile> {
        if (accessToken.isBlank()) return ApiCall.Err("Teacher session expired. Please sign in again.")
        return when (val http = get("/api/v1/teachers/me/profile", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseTeacherSelfProfile(http.json)
        }
    }

    /** School prepaid AI tokens and live-class WebRTC minutes (shared pool). */
    suspend fun getUsageWallet(accessToken: String): ApiCall<SchoolUsageWallet> {
        if (accessToken.isBlank()) return ApiCall.Err("Teacher session expired. Please sign in again.")
        return when (val http = get("/api/v1/me/usage-wallet", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseUsageWallet(http.json)
        }
    }

    /**
     * Sends a base64-encoded PNG of the selected strokes to the backend.
     * The backend holds Vision API credentials; the app never touches them.
     * Returns [ApiCall.Err] on network failure, timeout, or missing latex.
     */
    suspend fun recognizeEquation(
        imageBase64: String,
        accessToken: String
    ): ApiCall<MathRecognitionResponse> {
        if (imageBase64.isBlank()) return ApiCall.Err("No image to recognize")
        val body = gson.toJson(mapOf("image" to imageBase64))
        return when (val http = post("/api/v1/math/recognize-equation", body, accessToken, callTimeoutMs = 2_000L)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseMathRecognitionResponse(http.json)
        }
    }

    /**
     * Class home cards. Lessons and assigned classes come from avitrisphare.webapi.
     * Attendance and homework use the same paths as the teacher app; if those
     * routes are not on the server yet, the cards stay on empty labels.
     */
    suspend fun loadClassBriefing(
        accessToken: String,
        classroomId: String?,
        classroomName: String,
        licenseKey: String? = null
    ): ClassBriefing {
        if (accessToken.isBlank()) return ClassBriefing.unavailable()
        val validClassroomId = classroomId?.takeIf { it.isNotBlank() }
        val lessonsPath = validClassroomId?.let { "/api/v1/classrooms/$it/lessons" }
        val rosterPath = validClassroomId?.let { "/api/v1/attendance/classes/$it/students" }
        val homeworkPath = validClassroomId
            ?.let { "/api/v1/homework?classroomId=$it" }
            ?: "/api/v1/homework"
        val licenseHeaders = licenseKey?.takeIf { it.isNotBlank() }
            ?.let { mapOf("X-Panel-License" to it) }
            ?: emptyMap()
        return try {
            coroutineScope {
                val classes = async { authedJson("/api/v1/me/classes", accessToken) }
                val lessons = async { lessonsPath?.let { authedJson(it, accessToken) } }
                val attendance = async { authedJson("/api/v1/attendance/classes", accessToken) }
                val roster = async { rosterPath?.let { authedJson(it, accessToken, licenseHeaders) } }
                val homework = async { authedJson(homeworkPath, accessToken) }
                val timetable = async { authedJson("/api/v1/timetable/teacher", accessToken) }
                val doubtsPath = validClassroomId
                    ?.let { "/api/v1/doubts?classroomId=$it" }
                    ?: "/api/v1/doubts"
                val doubts = async { authedJson(doubtsPath, accessToken) }
                val assessmentsPath = classroomId
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "/api/v1/assessments?classroomId=$it" }
                    ?: "/api/v1/assessments"
                val assessments = async { authedJson(assessmentsPath, accessToken) }
                buildClassBriefing(
                    classroomId = classroomId,
                    classroomName = classroomName,
                    classesJson = classes.await(),
                    lessonsJson = lessons.await(),
                    attendanceJson = attendance.await(),
                    homeworkJson = homework.await(),
                    timetableJson = timetable.await(),
                    doubtsJson = doubts.await(),
                    assessmentsJson = assessments.await(),
                    rosterJson = roster.await()
                )
            }
        } catch (_: Exception) {
            ClassBriefing.unavailable()
        }
    }

    suspend fun resolveClassroomId(
        accessToken: String,
        preferredClassroomId: String?,
        classroomName: String
    ): String? {
        if (!preferredClassroomId.isNullOrBlank()) return preferredClassroomId
        return when (val res = getAttendanceClasses(accessToken)) {
            is ApiCall.Ok -> res.value.firstOrNull { it.name.equals(classroomName, ignoreCase = true) }?.id
                ?: res.value.firstOrNull()?.id
            is ApiCall.Err -> null
        }
    }

    suspend fun getUserSubjects(accessToken: String): List<String>? {
        if (accessToken.isBlank()) return null
        return when (val me = get("/api/v1/users/me", accessToken)) {
            is HttpResult.Failed -> null
            is HttpResult.Body -> parseUserSubjects(me.json)
        }
    }

    suspend fun getHomeworkList(
        accessToken: String,
        classroomId: String? = null
    ): ApiCall<List<PanelHomeworkItem>> {
        if (accessToken.isBlank()) return ApiCall.Err("Teacher session expired. Please sign in again.")
        val path = classroomId?.takeIf { it.isNotBlank() }
            ?.let { "/api/v1/homework?classroomId=$it" }
            ?: "/api/v1/homework"
        return when (val http = get(path, accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseHomeworkList(http.json)
        }
    }

    suspend fun getHomeworkSubmissions(
        accessToken: String,
        homeworkId: String
    ): ApiCall<List<PanelHomeworkSubmission>> {
        if (accessToken.isBlank()) return ApiCall.Err("Teacher session expired. Please sign in again.")
        if (homeworkId.isBlank()) return ApiCall.Err("Invalid homework id")
        return when (val http = get("/api/v1/homework/$homeworkId", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseHomeworkSubmissions(http.json)
        }
    }

    suspend fun fetchBytes(url: String, accessToken: String): ApiCall<ByteArray> = withContext(Dispatchers.IO) {
        val rawUrl = when {
            url.startsWith("http://") || url.startsWith("https://") -> url
            url.startsWith("/") -> baseUrl + url
            else -> "$baseUrl/$url"
        }
        val targetUrl = rawUrl
            .replace("http://localhost:", "http://127.0.0.1:")
            .replace("http://10.0.2.2:", "http://127.0.0.1:")
        val builder = Request.Builder().url(targetUrl).get()
        if (accessToken.isNotBlank() && targetUrl.startsWith(baseUrl)) {
            builder.header("Authorization", "Bearer $accessToken")
        }
        try {
            client.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    ApiCall.Err("Unable to load attachment (${response.code})")
                } else {
                    val bytes = response.body?.bytes()
                    if (bytes == null || bytes.isEmpty()) {
                        ApiCall.Err("Attachment is empty")
                    } else {
                        ApiCall.Ok(bytes)
                    }
                }
            }
        } catch (e: IOException) {
            ApiCall.Err("Unable to reach server while loading attachment (${e.javaClass.simpleName}: ${e.message ?: "network error"})")
        }
    }

    suspend fun getAttendanceClasses(accessToken: String): ApiCall<List<PanelAttendanceClass>> {
        if (accessToken.isBlank()) return ApiCall.Err("Teacher session expired. Please sign in again.")
        return when (val http = get("/api/v1/attendance/classes", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseAttendanceClasses(http.json)
        }
    }

    suspend fun getClassAttendanceRoster(
        accessToken: String,
        classroomId: String,
        date: String? = null,
        licenseKey: String? = null
    ): ApiCall<PanelClassRoster> {
        if (accessToken.isBlank()) return ApiCall.Err("Teacher session expired. Please sign in again.")
        if (classroomId.isBlank()) return ApiCall.Err("No classroom is linked to this panel.")
        val query = date?.takeIf { it.isNotBlank() }?.let { "?date=$it" }.orEmpty()
        val extra = licenseKey?.takeIf { it.isNotBlank() }
            ?.let { mapOf("X-Panel-License" to it) }
            ?: emptyMap()
        return when (val http = get("/api/v1/attendance/classes/$classroomId/students$query", accessToken, extra)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseClassRoster(http.json)
        }
    }

    suspend fun markAttendance(
        accessToken: String,
        classroomId: String,
        date: String,
        records: List<PanelAttendanceRecordInput>,
        licenseKey: String? = null,
        channel: String = "REGISTER"
    ): ApiCall<PanelMarkAttendanceResult> {
        if (accessToken.isBlank()) return ApiCall.Err("Teacher session expired. Please sign in again.")
        if (classroomId.isBlank()) return ApiCall.Err("No classroom is linked to this panel.")
        val body = gson.toJson(
            mapOf(
                "classroomId" to classroomId,
                "date" to date,
                "channel" to channel,
                "records" to records.map { rec ->
                    buildMap<String, Any?> {
                        put("studentId", rec.studentId)
                        put("status", rec.status)
                        put("remarks", rec.remarks)
                        put("source", rec.source)
                    }
                }
            )
        )
        val extra = licenseKey?.takeIf { it.isNotBlank() }
            ?.let { mapOf("X-Panel-License" to it) }
            ?: emptyMap()
        return when (val http = post("/api/v1/attendance/mark", body, accessToken, extraHeaders = extra)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseMarkAttendanceResult(http.json)
        }
    }

    suspend fun requestAttendanceCorrection(
        accessToken: String,
        classroomId: String,
        date: String,
        reason: String
    ): ApiCall<String> {
        val body = gson.toJson(
            mapOf(
                "classroomId" to classroomId,
                "date" to date,
                "reason" to reason
            )
        )
        return when (val http = post("/api/v1/attendance/correction-request", body, accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> ApiCall.Ok(
                try {
                    com.google.gson.JsonParser.parseString(http.json).asJsonObject
                        .get("message")?.asString ?: "Correction request sent to school administrator."
                } catch (_: Exception) {
                    "Correction request sent to school administrator."
                }
            )
        }
    }

    suspend fun loadTeacherTimetable(accessToken: String): ApiCall<List<RemoteTimetablePeriod>> {
        return when (val http = get("/api/v1/timetable/teacher", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> ApiCall.Ok(parseTimetablePeriods(http.json))
        }
    }

    suspend fun loadCalendarEvents(accessToken: String): ApiCall<List<RemoteCalendarEvent>> {
        return when (val http = get("/api/v1/calendar/events", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> ApiCall.Ok(parseCalendarEvents(http.json))
        }
    }

    suspend fun loadAssessments(
        accessToken: String,
        classroomId: String?,
        classroomName: String
    ): ApiCall<List<RemoteAssessmentSummary>> {
        val resolvedId = resolveClassroomId(accessToken, classroomId, classroomName)
        val path = if (!resolvedId.isNullOrBlank()) {
            "/api/v1/assessments?classroomId=$resolvedId"
        } else {
            "/api/v1/assessments"
        }
        return when (val http = get(path, accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> ApiCall.Ok(parseAssessmentsList(http.json))
        }
    }

    suspend fun loadAssessmentDetail(
        accessToken: String,
        assessmentId: String
    ): ApiCall<RemoteAssessmentDetail> {
        return when (val http = get("/api/v1/assessments/$assessmentId", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseAssessmentDetail(http.json)
        }
    }

    suspend fun loadDoubts(
        accessToken: String,
        status: String = "ALL",
        subject: String = "ALL",
        search: String = "",
        classroomId: String? = null
    ): ApiCall<List<RemoteDoubtThread>> {
        val params = buildList {
            if (status != "ALL") add("status=${java.net.URLEncoder.encode(status, "UTF-8")}")
            if (subject != "ALL") add("subject=${java.net.URLEncoder.encode(subject, "UTF-8")}")
            if (search.isNotBlank()) add("search=${java.net.URLEncoder.encode(search, "UTF-8")}")
            if (!classroomId.isNullOrBlank()) add("classroomId=${java.net.URLEncoder.encode(classroomId, "UTF-8")}")
        }
        val path = if (params.isEmpty()) "/api/v1/doubts" else "/api/v1/doubts?${params.joinToString("&")}"
        return when (val http = get(path, accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> ApiCall.Ok(parseDoubtsList(http.json))
        }
    }

    suspend fun replyToDoubt(
        accessToken: String,
        doubtId: String,
        text: String
    ): ApiCall<RemoteDoubtThread> {
        val body = gson.toJson(mapOf("text" to text))
        return when (val http = post("/api/v1/doubts/$doubtId/reply", body, accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseDoubtMutation(http.json)
        }
    }

    suspend fun resolveDoubt(
        accessToken: String,
        doubtId: String
    ): ApiCall<RemoteDoubtThread> {
        return when (val http = post("/api/v1/doubts/$doubtId/resolve", "{}", accessToken)) {
            is HttpResult.Failed -> http.err
            is HttpResult.Body -> parseDoubtMutation(http.json)
        }
    }

    private suspend fun authedJson(
        path: String,
        bearer: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): String? {
        return when (val http = get(path, bearer, extraHeaders)) {
            is HttpResult.Body -> http.json
            is HttpResult.Failed -> null
        }
    }

    private suspend fun get(
        path: String,
        bearer: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): HttpResult {
        val builder = Request.Builder().url(baseUrl + path).get()
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        return exchange(builder.build())
    }

    private suspend fun post(
        path: String,
        json: String,
        bearer: String? = null,
        callTimeoutMs: Long? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): HttpResult {
        val builder = Request.Builder()
            .url(baseUrl + path)
            .post(json.toRequestBody(JSON))
        if (!bearer.isNullOrBlank()) builder.header("Authorization", "Bearer $bearer")
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        val httpClient = if (callTimeoutMs == null) {
            client
        } else {
            client.newBuilder()
                .connectTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
                .callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
                .build()
        }
        return exchange(builder.build(), httpClient)
    }

    private suspend fun exchange(request: Request, httpClient: OkHttpClient = client): HttpResult = withContext(Dispatchers.IO) {
        try {
            httpClient.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    HttpResult.Failed(apiErrFromHttp(text, response.code), response.code)
                } else {
                    HttpResult.Body(text)
                }
            }
        } catch (_: IOException) {
            HttpResult.Failed(
                ApiCall.Err(
                    "Can't reach the school server at $baseUrl. Start avitrisphare.webapi and check this panel can see it.",
                ),
            )
        }
    }

    private sealed class HttpResult {
        data class Body(val json: String) : HttpResult()
        data class Failed(val err: ApiCall.Err, val httpStatus: Int? = null) : HttpResult()
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
