package com.avitrisphare.whiteboard.data.virtuallab

import android.util.Log
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

data class VirtualLabAnalyticsEvent(
    val name: String,
    val labId: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val properties: Map<String, String> = emptyMap()
)

interface VirtualLabAnalytics {
    fun onLabOpened(labId: String, teacherMode: Boolean, source: String)
    fun onLabLoaded(labId: String, loadDurationMs: Long, success: Boolean, errorMessage: String? = null)
    fun onObservationRecorded(labId: String, totalRows: Int)
    fun onTeacherModeChanged(labId: String, enabled: Boolean)
    fun onObservationsSaved(labId: String, rowCount: Int, target: String)
    fun onLabClosed(labId: String, timeSpentMs: Long, observationCount: Int)
    fun recentEvents(): List<VirtualLabAnalyticsEvent>
}

/**
 * Non-blocking local analytics hook for Virtual Labs. Captures key lifecycle metrics
 * without introducing network calls or UI blocking.
 */
@Singleton
class LocalVirtualLabAnalytics @Inject constructor() : VirtualLabAnalytics {

    private val events = CopyOnWriteArrayList<VirtualLabAnalyticsEvent>()

    override fun onLabOpened(labId: String, teacherMode: Boolean, source: String) {
        record(
            name = "virtual_lab_opened",
            labId = labId,
            properties = mapOf(
                "teacher_mode" to teacherMode.toString(),
                "source" to source
            )
        )
    }

    override fun onLabLoaded(
        labId: String,
        loadDurationMs: Long,
        success: Boolean,
        errorMessage: String?
    ) {
        val props = buildMap {
            put("load_duration_ms", loadDurationMs.toString())
            put("success", success.toString())
            if (!errorMessage.isNullOrBlank()) put("error", errorMessage)
        }
        record(name = "virtual_lab_loaded", labId = labId, properties = props)
    }

    override fun onObservationRecorded(labId: String, totalRows: Int) {
        record(
            name = "virtual_lab_observation_recorded",
            labId = labId,
            properties = mapOf("total_rows" to totalRows.toString())
        )
    }

    override fun onTeacherModeChanged(labId: String, enabled: Boolean) {
        record(
            name = "virtual_lab_teacher_mode",
            labId = labId,
            properties = mapOf("enabled" to enabled.toString())
        )
    }

    override fun onObservationsSaved(labId: String, rowCount: Int, target: String) {
        record(
            name = "virtual_lab_observations_saved",
            labId = labId,
            properties = mapOf(
                "row_count" to rowCount.toString(),
                "target" to target
            )
        )
    }

    override fun onLabClosed(labId: String, timeSpentMs: Long, observationCount: Int) {
        record(
            name = "virtual_lab_closed",
            labId = labId,
            properties = mapOf(
                "time_spent_ms" to timeSpentMs.toString(),
                "observation_count" to observationCount.toString()
            )
        )
    }

    override fun recentEvents(): List<VirtualLabAnalyticsEvent> = events.toList()

    private fun record(name: String, labId: String, properties: Map<String, String>) {
        val event = VirtualLabAnalyticsEvent(name = name, labId = labId, properties = properties)
        events.add(event)
        while (events.size > MAX_BUFFERED_EVENTS) {
            events.removeAt(0)
        }
        runCatching {
            Log.d(TAG, "$name lab=$labId props=$properties")
        }
    }

    private companion object {
        const val TAG = "VirtualLabAnalytics"
        const val MAX_BUFFERED_EVENTS = 100
    }
}
