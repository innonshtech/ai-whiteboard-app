package com.avitrisphare.whiteboard.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AttendanceLiveSyncTest {

    @Test
    fun parseClassRoster_parsesLecturesAndResolvesLiveLectureFromLocalClock() {
        val json = """
            {
              "classroomId": "cls-10a",
              "className": "10-A",
              "branchName": "Main",
              "subject": "English Literature",
              "date": "2026-12-23",
              "isLocked": false,
              "isPanelSynced": true,
              "canMarkLive": false,
              "liveLecture": null,
              "lectures": [
                {
                  "id": "lec-1",
                  "subject": "English Literature",
                  "roomNumber": "Room 204",
                  "startTime": "11:45 AM",
                  "endTime": "12:45 PM",
                  "state": "upcoming"
                }
              ],
              "students": []
            }
        """.trimIndent()

        val result = parseClassRoster(json)
        assert(result is ApiCall.Ok)
        val roster = (result as ApiCall.Ok).value
        assertEquals(1, roster.lectures.size)

        // 12:15 PM (735 mins) is inside 11:45 AM - 12:45 PM
        val resolved = resolveLiveLecture(roster.lectures, roster.liveLecture, nowMinutes = 12 * 60 + 15)
        assertNotNull(resolved)
        assertEquals("English Literature", resolved?.subject)
        assertEquals("Room 204", resolved?.roomNumber)
        assertEquals("live", resolved?.state)

        // 1:00 PM (780 mins) is outside 11:45 AM - 12:45 PM
        val expired = resolveLiveLecture(roster.lectures, roster.liveLecture, nowMinutes = 13 * 60)
        assertNull(expired)
    }
}
