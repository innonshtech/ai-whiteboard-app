package com.avitrisphare.whiteboard.domain.live

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** M3 seat cap. The panel displays and the API admits at most this many students. */
const val LIVE_CLASS_SEAT_CAP = 40

data class LiveStudent(
    val studentId: String,
    val name: String,
    val handRaised: Boolean = false,
    val handPosition: Int? = null,
    val canSpeak: Boolean = false,
    val isMuted: Boolean = true,
    val cameraAllowed: Boolean = false
)

data class LivePollOption(val id: String, val text: String, val votes: Int)

data class LivePoll(
    val id: String,
    val question: String,
    val isOpen: Boolean,
    val options: List<LivePollOption>
)

data class LiveChatLine(val id: String, val name: String, val text: String)

data class LiveRoomSnapshot(
    val sessionId: String? = null,
    val isActive: Boolean = false,
    val students: List<LiveStudent> = emptyList(),
    val poll: LivePoll? = null,
    val chat: List<LiveChatLine> = emptyList(),
    val chatEnabled: Boolean = true,
    val roomLocked: Boolean = false,
    val studentsCanPublishCamera: Boolean = false
) {
    val visibleStudents: List<LiveStudent> get() = students.take(LIVE_CLASS_SEAT_CAP)
    val overCap: Boolean get() = students.size > LIVE_CLASS_SEAT_CAP
}

fun jwtClaim(token: String, name: String): String? {
    val payload = token.split('.').getOrNull(1) ?: return null
    val json = decodeBase64Url(payload)
    val match = Regex(""""${Regex.escape(name)}"\s*:\s*"([^"]*)"""").find(json) ?: return null
    return match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
}

fun decodeBase64Url(value: String): String {
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    val normalized = value.replace('-', '+').replace('_', '/')
    val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
    val bytes = ArrayList<Byte>(padded.length)
    var index = 0
    while (index + 3 < padded.length) {
        val c0 = alphabet.indexOf(padded[index])
        val c1 = alphabet.indexOf(padded[index + 1])
        val c2 = if (padded[index + 2] == '=') -1 else alphabet.indexOf(padded[index + 2])
        val c3 = if (padded[index + 3] == '=') -1 else alphabet.indexOf(padded[index + 3])
        if (c0 < 0 || c1 < 0) break
        val bits = (c0 shl 18) or (c1 shl 12) or ((if (c2 < 0) 0 else c2) shl 6) or (if (c3 < 0) 0 else c3)
        bytes.add((bits shr 16 and 0xFF).toByte())
        if (c2 >= 0) bytes.add((bits shr 8 and 0xFF).toByte())
        if (c3 >= 0) bytes.add((bits and 0xFF).toByte())
        index += 4
    }
    return bytes.toByteArray().toString(Charsets.UTF_8)
}

fun parseSessionSnapshot(json: String): LiveRoomSnapshot {
    return try {
        mergeSession(LiveRoomSnapshot(), "session:state", JsonParser.parseString(json).asJsonObject)
    } catch (_: Exception) {
        LiveRoomSnapshot()
    }
}

fun mergeSession(current: LiveRoomSnapshot, type: String, payload: JsonObject?): LiveRoomSnapshot {
    if (payload == null) {
        return if (type == "session:ended") current.copy(isActive = false) else current
    }
    return when (type) {
        "session:state", "session:controls", "session:started" -> current.copy(
            sessionId = payload.str("sessionId") ?: current.sessionId,
            isActive = payload.bool("isActive") ?: current.isActive,
            students = payload.students() ?: current.students,
            poll = if (payload.has("poll")) payload.obj("poll")?.let(::parsePoll) else current.poll,
            chat = payload.chatLines() ?: current.chat,
            chatEnabled = payload.bool("chatEnabled") ?: current.chatEnabled,
            roomLocked = payload.bool("roomLocked") ?: current.roomLocked,
            studentsCanPublishCamera = payload.bool("studentsCanPublishCamera") ?: current.studentsCanPublishCamera
        )
        "session:roster" -> current.copy(students = payload.students() ?: current.students)
        "session:chat" -> current.copy(chat = (current.chat + parseChat(payload)).takeLast(80))
        "session:poll" -> current.copy(poll = parsePoll(payload))
        "session:hand" -> {
            val studentId = payload.str("studentId") ?: return current
            val raised = payload.bool("raised") ?: false
            current.copy(students = current.students.map { student ->
                if (student.studentId == studentId) student.copy(handRaised = raised) else student
            })
        }
        "session:student_left" -> {
            val studentId = payload.str("studentId")
            current.copy(students = current.students.filter { it.studentId != studentId })
        }
        "session:ended" -> current.copy(isActive = false)
        else -> current
    }
}

private fun parsePoll(payload: JsonObject): LivePoll? {
    val question = payload.str("question") ?: return null
    val options = payload.getAsJsonArray("options")?.mapNotNull { element ->
        val option = element.asJsonObject
        val id = option.str("id") ?: return@mapNotNull null
        LivePollOption(id, option.str("text") ?: id, option.get("votes")?.asInt ?: 0)
    }.orEmpty()
    return LivePoll(
        id = payload.str("id") ?: "poll",
        question = question,
        isOpen = payload.bool("isOpen") ?: true,
        options = options
    )
}

private fun parseChat(payload: JsonObject): LiveChatLine {
    return LiveChatLine(
        id = payload.str("id") ?: payload.str("createdAt") ?: payload.str("text").orEmpty(),
        name = payload.str("studentName") ?: payload.str("name") ?: "Student",
        text = payload.str("text").orEmpty()
    )
}

private fun JsonObject.students(): List<LiveStudent>? {
    val array = getAsJsonArray("students") ?: return null
    return array.mapNotNull { element ->
        val student = element.asJsonObject
        val id = student.str("studentId") ?: return@mapNotNull null
        LiveStudent(
            studentId = id,
            name = student.str("name") ?: "Student",
            handRaised = student.bool("handRaised") ?: false,
            handPosition = student.get("handPosition")?.takeIf { !it.isJsonNull }?.asInt,
            canSpeak = student.bool("canSpeak") ?: false,
            isMuted = student.bool("isMuted") ?: true,
            cameraAllowed = student.bool("cameraAllowed") ?: false
        )
    }
}

private fun JsonObject.chatLines(): List<LiveChatLine>? {
    val array = getAsJsonArray("chat") ?: return null
    return array.map { parseChat(it.asJsonObject) }
}

private fun JsonObject.str(name: String): String? {
    val value = get(name) ?: return null
    if (value.isJsonNull) return null
    return value.asString.takeIf { it.isNotBlank() }
}

private fun JsonObject.bool(name: String): Boolean? {
    val value = get(name) ?: return null
    if (value.isJsonNull) return null
    return value.asBoolean
}

private fun JsonObject.obj(name: String): JsonObject? {
    val value = get(name) ?: return null
    if (value.isJsonNull || !value.isJsonObject) return null
    return value.asJsonObject
}
