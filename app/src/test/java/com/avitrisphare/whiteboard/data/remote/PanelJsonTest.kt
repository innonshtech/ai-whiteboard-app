package com.avitrisphare.whiteboard.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelJsonTest {
    @Test
    fun validLicenseKeepsSchoolAndClassroom() {
        val result = parseVerifyResponse(
            """
            {
              "status": "VALID",
              "valid": true,
              "message": "License is valid and active",
              "school": { "id": "sch", "name": "Delhi Public School", "code": "DPS001" },
              "classroom": { "id": "room", "name": "Grade 8 - A" }
            }
            """.trimIndent()
        )
        val license = (result as ApiCall.Ok).value
        assertEquals("Delhi Public School", license.schoolName)
        assertEquals("Grade 8 - A", license.classroomName)
    }

    @Test
    fun parseVerifyLicenseResultKeepsSupportContactOnValidExpiredAndInactive() {
        val valid = parseVerifyLicenseResult(
            """
            {
              "status": "VALID",
              "valid": true,
              "message": "License is valid and active",
              "school": {
                "id": "sch",
                "name": "Podar",
                "code": "POD001",
                "contactEmail": "admin@podar.edu",
                "contactPhone": "+91 98220 11223"
              },
              "classroom": { "id": "room", "name": "X-B" },
              "expiresAt": "2026-12-08T00:00:00.000Z"
            }
            """.trimIndent()
        ) as LicenseCheckResult.Valid
        assertEquals("admin@podar.edu", valid.license.schoolEmail)
        assertEquals("+91 98220 11223", valid.license.schoolPhone)
        assertEquals("2026-12-08T00:00:00.000Z", valid.license.expiresAt)

        val expired = parseVerifyLicenseResult(
            """
            {
              "status": "EXPIRED",
              "valid": false,
              "message": "License expired. Contact your administrator.",
              "school": {
                "id": "sch",
                "name": "Podar",
                "code": "POD001",
                "contactEmail": "admin@podar.edu",
                "contactPhone": "+91 98220 11223"
              },
              "classroom": { "id": "room", "name": "X-B" },
              "expiresAt": "2026-12-01T00:00:00.000Z"
            }
            """.trimIndent()
        ) as LicenseCheckResult.Expired
        assertEquals("Podar", expired.schoolName)
        assertEquals("X-B", expired.classroomName)
        assertEquals("admin@podar.edu", expired.schoolEmail)
        assertEquals("+91 98220 11223", expired.schoolPhone)

        val inactive = parseVerifyLicenseResult(
            """
            {
              "status": "SCHOOL_INACTIVE",
              "valid": false,
              "message": "School subscription is inactive.",
              "school": {
                "id": "sch",
                "name": "Podar",
                "code": "POD001",
                "contactEmail": "admin@podar.edu",
                "contactPhone": "+91 98220 11223"
              }
            }
            """.trimIndent()
        ) as LicenseCheckResult.SchoolInactive
        assertEquals("Podar", inactive.schoolName)
        assertEquals("admin@podar.edu", inactive.schoolEmail)

        val malformed = parseVerifyLicenseResult("<html>502 Bad Gateway</html>")
        assertTrue(malformed is LicenseCheckResult.NetworkError)
    }

    @Test
    fun expiredLicenseIsRejected() {
        val result = parseVerifyResponse(
            """{"status":"EXPIRED","valid":false,"message":"License expired. Contact your administrator."}"""
        )
        val error = result as ApiCall.Err
        assertTrue(error.licenseRejected)
        assertEquals("License expired. Contact your administrator.", error.message)
    }

    @Test
    fun authenticatedQrBecomesATeacher() {
        val poll = parseQrStatus(
            """
            {
              "status": "AUTHENTICATED",
              "token": { "accessToken": "abc", "tokenType": "Bearer", "expiresIn": 3600 },
              "refreshToken": "ref",
              "user": { "id": "u1", "name": "Priya Sharma", "email": "priya@dps.edu", "subjects": ["Science"], "role": "TEACHER" }
            }
            """.trimIndent()
        )
        val teacher = (poll as QrPoll.Ready).teacher
        assertEquals("Priya Sharma", teacher.name)
        assertEquals("Science", teacher.subject)
        assertEquals("abc", teacher.accessToken)
        assertEquals("ref", teacher.refreshToken)
        assertEquals(null, teacher.schoolId)
    }

    @Test
    fun authenticatedQrCarriesTeacherSchoolId() {
        val poll = parseQrStatus(
            """
            {
              "status": "AUTHENTICATED",
              "token": { "accessToken": "abc", "tokenType": "Bearer", "expiresIn": 3600 },
              "user": { "id": "u1", "name": "Priya", "email": "priya@dps.edu", "schoolId": "school-1", "role": "TEACHER" }
            }
            """.trimIndent()
        )
        val teacher = (poll as QrPoll.Ready).teacher
        assertEquals("school-1", teacher.schoolId)
        assertTrue(teacherMatchesLicensedSchool("school-1", "school-1"))
        assertFalse(teacherMatchesLicensedSchool("school-2", "school-1"))
        assertFalse(teacherMatchesLicensedSchool(null, "school-1"))
        assertTrue(teacherMatchesLicensedSchool("school-2", "school"))
        assertTrue(teacherMayAccessPanel("school-1", listOf("cls-1"), "school-1", "cls-1"))
        assertFalse(teacherMayAccessPanel("school-1", listOf("cls-2"), "school-1", "cls-1"))
        assertFalse(teacherMayAccessPanel("school-1", emptyList(), "school-1", "cls-1"))
        assertEquals(
            "You are not assigned to this classroom. Contact your administrator.",
            panelAccessDeniedMessage("school-1", listOf("cls-2"), "school-1", "cls-1")
        )
    }

    @Test
    fun panelEmailLoginParsesSchoolId() {
        val result = parseUserLogin(
            """
            {
              "accessToken": "tok",
              "tokenType": "Bearer",
              "expiresIn": 3600,
              "refreshToken": "ref",
              "user": {
                "id": "u2",
                "name": "Ananya",
                "email": "ananya@dps.edu",
                "role": "TEACHER",
                "schoolId": "school-1",
                "classrooms": [{"id": "cls-1", "name": "X-A"}]
              }
            }
            """.trimIndent()
        )
        val teacher = (result as ApiCall.Ok).value
        assertEquals("school-1", teacher.schoolId)
        assertEquals("tok", teacher.accessToken)
        assertEquals(listOf("cls-1"), teacher.classroomIds)
        assertFalse(teacherMatchesLicensedSchool(teacher.schoolId, "school-2"))
        assertTrue(teacherMatchesLicensedSchool(teacher.schoolId, "school-1"))
        assertTrue(teacherMayAccessPanel(teacher.schoolId, teacher.classroomIds, "school-1", "cls-1"))
        assertFalse(teacherMayAccessPanel(teacher.schoolId, teacher.classroomIds, "school-1", "cls-2"))
    }

    @Test
    fun userMeJsonExposesSchoolId() {
        assertEquals("school-1", parseUserSchoolId("""{"id":"u1","schoolId":"school-1","role":"TEACHER"}"""))
        assertEquals("school-1", parseUserSchoolId("""{"user":{"schoolId":"school-1"}}"""))
        assertEquals(
            listOf("cls-1"),
            parseUserClassroomIds("""{"id":"u1","classrooms":[{"id":"cls-1","name":"X-A"}]}""")
        )
    }

    @Test
    fun classBriefingUsesTeacherAttendanceLessonsAndHomework() {
        val now = java.time.Instant.parse("2026-10-14T10:00:00Z").toEpochMilli()
        val brief = buildClassBriefing(
            classroomId = "room",
            classroomName = "Grade 8 - A",
            classesJson = """{"items":[{"id":"room","name":"Grade 8 - A","subject":"Science"}]}""",
            lessonsJson = """
                {"items":[
                  {"title":"Cells","scheduledAt":"2026-10-10T04:00:00Z"},
                  {"title":"Photosynthesis","scheduledAt":"2026-10-13T04:00:00Z"},
                  {"title":"Respiration","scheduledAt":"2026-10-16T04:00:00Z"}
                ]}
            """.trimIndent(),
            attendanceJson = """
                {"classes":[{"id":"room","name":"Grade 8 - A","todayMarkedCount":20,"todayPresentCount":18,"totalStudents":22}]}
            """.trimIndent(),
            homeworkJson = """
                {"data":[
                  {"classroomId":"room","pendingReviewCount":3},
                  {"classroomId":"other","pendingReviewCount":9}
                ]}
            """.trimIndent(),
            nowMillis = now
        )
        assertEquals("Science", brief.subject)
        assertEquals("18 of 22 present", brief.attendance)
        assertEquals("Photosynthesis", brief.lastLesson)
        assertEquals("3 to review", brief.homework)
    }

    @Test
    fun classBriefingStaysEmptyWhenFeedsAreMissing() {
        val brief = buildClassBriefing(
            classroomId = "room",
            classroomName = "Grade 8 - A",
            classesJson = null,
            lessonsJson = null,
            attendanceJson = null,
            homeworkJson = null
        )
        assertEquals("Not marked", brief.attendance)
        assertEquals("No lesson yet", brief.lastLesson)
        assertEquals("Nothing to review", brief.homework)
    }

    @Test
    fun classBriefingShowsActiveHomeworkCountWhenZeroPendingReview() {
        val brief = buildClassBriefing(
            classroomId = "cls-1",
            classroomName = "10-A",
            classesJson = null,
            lessonsJson = null,
            attendanceJson = null,
            homeworkJson = """
                {
                  "data": [
                    { "id": "hw-1", "classroomId": "cls-1", "classroomName": "10-A", "status": "ACTIVE", "pendingReviewCount": 0 },
                    { "id": "hw-2", "classroomId": "cls-1", "classroomName": "10-A", "status": "DRAFT", "pendingReviewCount": 0 }
                  ]
                }
            """.trimIndent()
        )
        assertEquals("1 active", brief.homework)
    }

    @Test
    fun studentPasswordLoginIsRefused() {
        val result = parseUserLogin(
            """
            {
              "accessToken": "tok",
              "tokenType": "Bearer",
              "expiresIn": 3600,
              "user": { "id": "u2", "name": "Aman", "email": "aman@dps.edu", "role": "STUDENT", "subjects": [] }
            }
            """.trimIndent()
        )
        assertFalse(result is ApiCall.Ok)
    }

    @Test
    fun parseClassRosterHandlesEmptyAndPopulatedStudents() {
        val empty = parseClassRoster(
            """
            {
              "classroomId": "room-1",
              "className": "Class 5th, Div B",
              "subject": "Physics",
              "date": "2026-12-07",
              "isLocked": false,
              "isPanelSynced": false,
              "summary": { "total": 0, "present": 0, "unmarked": 0 },
              "students": []
            }
            """.trimIndent()
        ) as ApiCall.Ok
        assertEquals("room-1", empty.value.classroomId)
        assertTrue(empty.value.students.isEmpty())

        val populated = parseClassRoster(
            """
            {
              "classroomId": "room-1",
              "className": "Class 5th, Div B",
              "subject": "Physics",
              "date": "2026-12-07",
              "students": [
                {
                  "id": "s1",
                  "name": "Aarav",
                  "rollNumber": "01",
                  "isApprovedLeave": false,
                  "attendance": null
                },
                {
                  "id": "s2",
                  "name": "Diya",
                  "rollNumber": "02",
                  "isApprovedLeave": false,
                  "attendance": { "status": "ABSENT", "remarks": "Fever" }
                }
              ]
            }
            """.trimIndent()
        ) as ApiCall.Ok
        assertEquals(2, populated.value.students.size)
        assertEquals(PanelAttendanceStatus.PRESENT, populated.value.students[0].status)
        assertFalse(populated.value.students[0].isMarkedOnServer)
        assertEquals(PanelAttendanceStatus.ABSENT, populated.value.students[1].status)
        assertTrue(populated.value.students[1].isMarkedOnServer)
        assertEquals("Fever", populated.value.students[1].remarks)
    }

    @Test
    fun classBriefingUsesRosterSummaryFallbackWhenAttendanceClassesMissing() {
        val brief = buildClassBriefing(
            classroomId = "room-1",
            classroomName = "Class 5th, Div B",
            classesJson = null,
            lessonsJson = null,
            attendanceJson = """{"classes":[]}""",
            homeworkJson = null,
            rosterJson = """{"subject":"Physics","summary":{"total":10,"present":8,"unmarked":0}}"""
        )
        assertEquals("Physics", brief.subject)
        assertEquals("8 of 10 present", brief.attendance)
    }
}
