package com.avitrisphare.whiteboard.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PanelJsonSyncTest {

    @Test
    fun `parseAttendanceRoster preserves LEAVE status, lock flags, and panel sync marker`() {
        val payload = """
            {
              "classroomId": "cls-10a",
              "className": "Class 10-A",
              "subject": "Physics",
              "date": "2026-12-08",
              "isPanelSynced": true,
              "isLocked": true,
              "isCorrectionApproved": false,
              "students": [
                {
                  "id": "st-1",
                  "rollNumber": "01",
                  "name": "Aarav Sharma",
                  "attendancePercentage": 92,
                  "isLowAttendance": false,
                  "isApprovedLeave": true,
                  "attendance": {
                    "status": "LEAVE",
                    "remarks": "Medical leave",
                    "source": "panel_sync"
                  }
                }
              ]
            }
        """.trimIndent()

        val result = parseAttendanceRoster(payload)
        assertTrue(result is ApiCall.Ok)
        val roster = (result as ApiCall.Ok).value
        assertEquals("cls-10a", roster.classroomId)
        assertTrue(roster.isPanelSynced)
        assertTrue(roster.isLocked)
        assertEquals(1, roster.students.size)
        assertEquals("LEAVE", roster.students.first().status)
        assertEquals("panel_sync", roster.students.first().source)
        assertTrue(roster.students.first().isApprovedLeave)
    }

    @Test
    fun `parseTimetablePeriods and parseAssessmentsList parse ecosystem fields`() {
        val ttJson = """
            [
              {
                "id": "tt-1",
                "classroomId": "cls-10a",
                "day": "Saturday",
                "periodNumber": 2,
                "startTime": "09:45",
                "endTime": "10:30",
                "subject": "Physics",
                "className": "Class 10-A",
                "roomNumber": "204",
                "teacherName": "Meera Nair",
                "topic": "Ray Optics",
                "isSubstitute": true,
                "substituteForTeacher": "Vikram Rao"
              }
            ]
        """.trimIndent()
        val periods = parseTimetablePeriods(ttJson)
        assertEquals(1, periods.size)
        assertEquals("Saturday", periods[0].day)
        assertTrue(periods[0].isSubstitute)
        assertEquals("Ray Optics", periods[0].topic)

        val detailJson = """
            {
              "data": {
                "id": "asm-1",
                "classroomId": "cls-10a",
                "classroomName": "Class 10-A",
                "name": "Unit Test 3",
                "subject": "Physics",
                "type": "PRACTICAL",
                "date": "2026-12-08",
                "totalMarks": 50,
                "passingMarks": 20,
                "status": "PUBLISHED",
                "isEditable": true,
                "students": [
                  {
                    "studentId": "st-1",
                    "studentName": "Aarav Sharma",
                    "rollNumber": "01",
                    "marksObtained": 46,
                    "isAbsent": false,
                    "letterGrade": "A+"
                  }
                ]
              }
            }
        """.trimIndent()
        val detailCall = parseAssessmentDetail(detailJson)
        assertTrue(detailCall is ApiCall.Ok)
        val detail = (detailCall as ApiCall.Ok).value
        assertEquals("PRACTICAL", detail.type)
        assertEquals(20, detail.passingMarks)
        assertEquals("A+", detail.students.first().letterGrade)
    }

    @Test
    fun `parseDoubtsList and buildClassBriefing summarize live statuses`() {
        val now = System.currentTimeMillis()
        val todayDay = SimpleDateFormat("EEEE", Locale.ENGLISH).format(Date(now))
        val timetableJson = """
            [
              {
                "id": "p1",
                "classroomId": "cls-10a",
                "day": "$todayDay",
                "startTime": "09:00",
                "endTime": "09:45",
                "subject": "Physics",
                "className": "Class 10-A"
              }
            ]
        """.trimIndent()
        val doubtsJson = """
            {
              "data": [
                {
                  "id": "d-1",
                  "studentName": "Diya Nair",
                  "studentRoll": "04",
                  "classroomName": "Class 10-A",
                  "subject": "Physics",
                  "chapterTag": "Snell's Law",
                  "question": "Why does light bend toward the normal?",
                  "status": "OPEN",
                  "messages": []
                }
              ]
            }
        """.trimIndent()
        val assessmentsJson = """
            {
              "data": [
                {
                  "id": "a-1",
                  "classroomId": "cls-10a",
                  "classroomName": "Class 10-A",
                  "status": "PUBLISHED"
                }
              ]
            }
        """.trimIndent()

        val parsedDoubts = parseDoubtsList(doubtsJson)
        assertEquals(1, parsedDoubts.size)
        assertFalse(parsedDoubts[0].isResolved)
        assertEquals("Snell's Law", parsedDoubts[0].chapterTag)

        val briefing = buildClassBriefing(
            classroomId = "cls-10a",
            classroomName = "Class 10-A",
            classesJson = """{"items":[{"id":"cls-10a","name":"Class 10-A","subject":"Physics"}]}""",
            lessonsJson = """{"items":[]}""",
            attendanceJson = """{"classes":[{"id":"cls-10a","name":"Class 10-A","subject":"Physics","totalStudents":30,"todayMarkedCount":30,"todayPresentCount":28}]}""",
            homeworkJson = """{"data":[]}""",
            timetableJson = timetableJson,
            doubtsJson = doubtsJson,
            assessmentsJson = assessmentsJson,
            nowMillis = now
        )

        assertEquals("28 of 30 present", briefing.attendance)
        assertEquals("1 period today", briefing.timetableStatus)
        assertEquals("1 open doubt", briefing.doubtsStatus)
        assertEquals("1 tests · 1 published", briefing.assessmentsStatus)
    }
}
