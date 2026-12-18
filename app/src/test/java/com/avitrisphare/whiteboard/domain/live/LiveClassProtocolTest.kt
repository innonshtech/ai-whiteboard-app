package com.avitrisphare.whiteboard.domain.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveClassProtocolTest {
    @Test
    fun readsBoardSessionFromPanelToken() {
        val payload = """{"role":"TEACHER","boardSessionId":"board-1"}"""
        val token = "e30." + base64Url(payload) + ".sig"
        assertEquals("board-1", jwtClaim(token, "boardSessionId"))
        assertNull(jwtClaim("not-a-jwt", "boardSessionId"))
    }

    @Test
    fun capsVisibleRosterAtFortySeats() {
        val students = (1..45).map { index ->
            LiveStudent(studentId = "s$index", name = "Student $index")
        }
        val room = LiveRoomSnapshot(students = students, isActive = true)
        assertEquals(40, room.visibleStudents.size)
        assertTrue(room.overCap)
        assertEquals(LIVE_CLASS_SEAT_CAP, 40)
    }

    @Test
    fun mergesRosterHandsPollAndChat() {
        val started = parseSessionSnapshot(
            """
            {"sessionId":"sess-1","isActive":true,"students":[{"studentId":"s1","name":"Asha","handRaised":false,"canSpeak":false,"isMuted":true}],"chat":[],"poll":null,"chatEnabled":true}
            """.trimIndent()
        )
        assertEquals("sess-1", started.sessionId)
        assertEquals("Asha", started.visibleStudents.single().name)
        val hand = mergeSession(
            started,
            "session:hand",
            com.google.gson.JsonParser.parseString("""{"studentId":"s1","raised":true}""").asJsonObject
        )
        assertTrue(hand.visibleStudents.single().handRaised)
        val chat = mergeSession(
            hand,
            "session:chat",
            com.google.gson.JsonParser.parseString("""{"id":"c1","studentName":"Asha","text":"hello"}""").asJsonObject
        )
        assertEquals("hello", chat.chat.single().text)
        val ended = mergeSession(chat, "session:ended", null)
        assertFalse(ended.isActive)
    }

    private fun base64Url(value: String): String {
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray())
    }
}
