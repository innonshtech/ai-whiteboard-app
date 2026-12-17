package com.avitrisphare.whiteboard.domain.virtuallab

import java.util.UUID

enum class VirtualLabSubject(
    val displayName: String,
    val accentHex: Long,
    val badgeBgHex: Long
) {
    PHYSICS("Physics", 0xFF2563EB, 0xFFDBEAFE),
    CHEMISTRY("Chemistry", 0xFF059669, 0xFFD1FAE5),
    BIOLOGY("Biology", 0xFF16A34A, 0xFFDCFCE7),
    COMPUTER_SCIENCE("Computer Science", 0xFF7C3AED, 0xFFEDE9FE);

    companion object {
        fun fromRaw(raw: String?): VirtualLabSubject {
            return when (raw?.trim()?.lowercase()) {
                "physics" -> PHYSICS
                "chemistry" -> CHEMISTRY
                "biology" -> BIOLOGY
                "computer science", "cs", "computer_science" -> COMPUTER_SCIENCE
                else -> PHYSICS
            }
        }
    }
}

data class VirtualLabVariableSpec(
    val key: String,
    val label: String,
    val unit: String = "",
    val min: Double? = null,
    val max: Double? = null,
    val step: Double? = null,
    val defaultValue: String = "",
    val options: List<String> = emptyList()
)

data class VirtualLabColumnSpec(
    val key: String,
    val label: String,
    val unit: String = ""
)

data class VirtualLabPreset(
    val id: String,
    val label: String,
    val description: String = "",
    val values: Map<String, Any> = emptyMap()
)

data class VirtualLabCatalogEntry(
    val id: String,
    val title: String,
    val subject: VirtualLabSubject,
    val description: String,
    val thumbnailKey: String,
    val assetPath: String,
    val estimatedLoadMs: Int = 600,
    val learningObjectives: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val observationColumns: List<VirtualLabColumnSpec> = emptyList(),
    val variables: List<VirtualLabVariableSpec> = emptyList(),
    val presets: List<VirtualLabPreset> = emptyList()
)

data class VirtualLabObservationRow(
    val id: String = UUID.randomUUID().toString(),
    val index: Int,
    val timestampMs: Long = System.currentTimeMillis(),
    val values: Map<String, String> = emptyMap(),
    val summary: String = "",
    val note: String = ""
)

data class VirtualLabSavedSession(
    val sessionId: String = UUID.randomUUID().toString(),
    val labId: String,
    val labTitle: String,
    val subject: VirtualLabSubject,
    val savedAtMs: Long = System.currentTimeMillis(),
    val teacherModeUsed: Boolean = false,
    val rows: List<VirtualLabObservationRow> = emptyList(),
    val linkedNoteId: String? = null
)

sealed interface VirtualLabHostEvent {
    data class LabReady(
        val labId: String,
        val title: String,
        val version: String = "1.0",
        val supportsTeacherMode: Boolean = true
    ) : VirtualLabHostEvent

    data class StateChanged(
        val labId: String,
        val variables: Map<String, String>,
        val measurements: Map<String, String>
    ) : VirtualLabHostEvent

    data class ObservationRecorded(
        val labId: String,
        val timestampMs: Long,
        val values: Map<String, String>,
        val summary: String
    ) : VirtualLabHostEvent

    data class LabError(
        val labId: String,
        val message: String
    ) : VirtualLabHostEvent
}

sealed interface VirtualLabHostCommand {
    data class SetVariable(val key: String, val value: Any) : VirtualLabHostCommand
    data class SetVariables(val values: Map<String, Any>) : VirtualLabHostCommand
    data object Reset : VirtualLabHostCommand
    data class SetTeacherMode(val enabled: Boolean) : VirtualLabHostCommand
    data object RecordObservation : VirtualLabHostCommand
    data object Pause : VirtualLabHostCommand
    data object Resume : VirtualLabHostCommand
}
