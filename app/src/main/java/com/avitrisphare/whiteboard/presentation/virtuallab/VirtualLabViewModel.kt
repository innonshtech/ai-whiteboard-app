package com.avitrisphare.whiteboard.presentation.virtuallab

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.avitrisphare.whiteboard.data.virtuallab.VirtualLabAnalytics
import com.avitrisphare.whiteboard.data.virtuallab.VirtualLabRepository
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabCatalogEntry
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostCommand
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabHostEvent
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabObservationRow
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabPreset
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSavedSession
import com.avitrisphare.whiteboard.domain.virtuallab.VirtualLabSubject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class VirtualLabSessionUiState(
    val activeLab: VirtualLabCatalogEntry? = null,
    val isLoading: Boolean = false,
    val isLabReady: Boolean = false,
    val loadDurationMs: Long? = null,
    val errorMessage: String? = null,
    val isTeacherMode: Boolean = false,
    val checkedSteps: Set<Int> = emptySet(),
    val observations: List<VirtualLabObservationRow> = emptyList(),
    val liveVariables: Map<String, String> = emptyMap(),
    val liveMeasurements: Map<String, String> = emptyMap(),
    val isSaving: Boolean = false,
    val lastSavedNoteId: String? = null,
    val toastMessage: String? = null
)

@HiltViewModel
class VirtualLabViewModel @Inject constructor(
    private val repository: VirtualLabRepository,
    private val analytics: VirtualLabAnalytics
) : ViewModel() {

    private val _catalog = MutableStateFlow<List<VirtualLabCatalogEntry>>(emptyList())
    val catalog: StateFlow<List<VirtualLabCatalogEntry>> = _catalog.asStateFlow()

    private val _selectedSubject = MutableStateFlow<VirtualLabSubject?>(null)
    val selectedSubject: StateFlow<VirtualLabSubject?> = _selectedSubject.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val savedSessions: StateFlow<List<VirtualLabSavedSession>> = repository.savedSessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow(VirtualLabSessionUiState())
    val uiState: StateFlow<VirtualLabSessionUiState> = _uiState.asStateFlow()

    private val _commands = MutableSharedFlow<VirtualLabHostCommand>(extraBufferCapacity = 24)
    val commands: SharedFlow<VirtualLabHostCommand> = _commands.asSharedFlow()

    private var openStartedElapsedMs: Long = 0L
    private var sessionStartedElapsedMs: Long = 0L

    private fun elapsedNowMs(): Long =
        runCatching { elapsedNowMs() }.getOrElse { System.nanoTime() / 1_000_000L }

    init {
        viewModelScope.launch {
            _catalog.value = repository.getCatalog()
            repository.loadSavedSessions()
        }
    }

    fun selectSubject(subject: VirtualLabSubject?) {
        _selectedSubject.value = subject
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openLab(
        labId: String,
        teacherMode: Boolean = false,
        source: String = "library"
    ) {
        val current = _uiState.value.activeLab
        if (current?.id == labId && _uiState.value.errorMessage == null) {
            if (_uiState.value.isTeacherMode != teacherMode) {
                setTeacherMode(teacherMode)
            }
            return
        }
        if (current != null && current.id != labId) {
            closeActiveLab()
        }

        viewModelScope.launch {
            val labs = _catalog.value.ifEmpty { repository.getCatalog().also { _catalog.value = it } }
            val entry = labs.firstOrNull { it.id == labId }
            if (entry == null) {
                _uiState.update {
                    it.copy(
                        activeLab = null,
                        isLoading = false,
                        errorMessage = "Lab '$labId' was not found in the offline catalog."
                    )
                }
                return@launch
            }
            val now = elapsedNowMs()
            openStartedElapsedMs = now
            sessionStartedElapsedMs = now
            _uiState.value = VirtualLabSessionUiState(
                activeLab = entry,
                isLoading = true,
                isLabReady = false,
                loadDurationMs = null,
                errorMessage = null,
                isTeacherMode = teacherMode
            )
            analytics.onLabOpened(entry.id, teacherMode, source)
        }
    }

    fun closeActiveLab() {
        val active = _uiState.value.activeLab ?: return
        val spentMs = (elapsedNowMs() - sessionStartedElapsedMs).coerceAtLeast(0L)
        analytics.onLabClosed(active.id, spentMs, _uiState.value.observations.size)
        _uiState.value = VirtualLabSessionUiState()
    }

    fun onWebPageStarted() {
        openStartedElapsedMs = elapsedNowMs()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
    }

    fun onWebPageFinished() {
        val elapsed = (elapsedNowMs() - openStartedElapsedMs).coerceAtLeast(0L)
        _uiState.update { state ->
            if (!state.isLabReady && state.errorMessage == null) {
                state.copy(isLoading = false, loadDurationMs = state.loadDurationMs ?: elapsed)
            } else {
                state
            }
        }
    }

    fun onWebLoadFailed(reason: String) {
        val labId = _uiState.value.activeLab?.id.orEmpty()
        val elapsed = (elapsedNowMs() - openStartedElapsedMs).coerceAtLeast(0L)
        if (labId.isNotBlank()) {
            analytics.onLabLoaded(labId, elapsed, success = false, errorMessage = reason)
        }
        _uiState.update {
            it.copy(
                isLoading = false,
                isLabReady = false,
                errorMessage = reason.ifBlank { "Unable to start simulation." }
            )
        }
    }

    fun retryLoad() {
        if (_uiState.value.activeLab == null) return
        openStartedElapsedMs = elapsedNowMs()
        _uiState.update {
            it.copy(
                isLoading = true,
                isLabReady = false,
                errorMessage = null,
                loadDurationMs = null
            )
        }
    }

    fun onHostEvent(event: VirtualLabHostEvent) {
        when (event) {
            is VirtualLabHostEvent.LabReady -> {
                val elapsed = (elapsedNowMs() - openStartedElapsedMs).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLabReady = true,
                        loadDurationMs = elapsed,
                        errorMessage = null
                    )
                }
                analytics.onLabLoaded(event.labId, elapsed, success = true)
                if (_uiState.value.isTeacherMode) {
                    _commands.tryEmit(VirtualLabHostCommand.SetTeacherMode(true))
                }
            }
            is VirtualLabHostEvent.StateChanged -> {
                _uiState.update {
                    it.copy(
                        liveVariables = event.variables,
                        liveMeasurements = event.measurements
                    )
                }
            }
            is VirtualLabHostEvent.ObservationRecorded -> {
                val activeId = _uiState.value.activeLab?.id
                if (activeId != null && event.labId.isNotBlank() && event.labId != activeId) return
                val nextIndex = (_uiState.value.observations.maxOfOrNull { it.index } ?: 0) + 1
                val row = VirtualLabObservationRow(
                    index = nextIndex,
                    timestampMs = event.timestampMs,
                    values = event.values,
                    summary = event.summary
                )
                _uiState.update { state ->
                    val updated = state.observations + row
                    analytics.onObservationRecorded(activeId ?: event.labId, updated.size)
                    state.copy(observations = updated)
                }
            }
            is VirtualLabHostEvent.LabError -> {
                val labId = _uiState.value.activeLab?.id ?: event.labId
                val elapsed = (elapsedNowMs() - openStartedElapsedMs).coerceAtLeast(0L)
                analytics.onLabLoaded(labId, elapsed, success = false, errorMessage = event.message)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = event.message
                    )
                }
            }
        }
    }

    fun setTeacherMode(enabled: Boolean) {
        val activeId = _uiState.value.activeLab?.id
        _uiState.update { it.copy(isTeacherMode = enabled) }
        _commands.tryEmit(VirtualLabHostCommand.SetTeacherMode(enabled))
        if (!activeId.isNullOrBlank()) {
            analytics.onTeacherModeChanged(activeId, enabled)
        }
    }

    fun toggleStepChecked(stepIndex: Int) {
        _uiState.update { state ->
            val next = if (stepIndex in state.checkedSteps) {
                state.checkedSteps - stepIndex
            } else {
                state.checkedSteps + stepIndex
            }
            state.copy(checkedSteps = next)
        }
    }

    fun applyPreset(preset: VirtualLabPreset) {
        if (preset.values.isEmpty()) return
        _commands.tryEmit(VirtualLabHostCommand.SetVariables(preset.values))
    }

    fun setVariable(key: String, value: Any) {
        _commands.tryEmit(VirtualLabHostCommand.SetVariable(key, value))
    }

    fun resetLab() {
        _commands.tryEmit(VirtualLabHostCommand.Reset)
    }

    fun triggerObservationCapture() {
        _commands.tryEmit(VirtualLabHostCommand.RecordObservation)
    }

    fun pauseSimulation() {
        _commands.tryEmit(VirtualLabHostCommand.Pause)
    }

    fun resumeSimulation() {
        _commands.tryEmit(VirtualLabHostCommand.Resume)
    }

    fun updateObservationNote(rowId: String, note: String) {
        _uiState.update { state ->
            state.copy(
                observations = state.observations.map {
                    if (it.id == rowId) it.copy(note = note) else it
                }
            )
        }
    }

    fun deleteObservationRow(rowId: String) {
        _uiState.update { state ->
            state.copy(observations = state.observations.filterNot { it.id == rowId })
        }
    }

    fun clearObservations() {
        _uiState.update { it.copy(observations = emptyList()) }
    }

    fun saveObservationsToNotebook(
        createWhiteboardNote: Boolean = true,
        onSaved: (VirtualLabSavedSession) -> Unit = {}
    ) {
        val lab = _uiState.value.activeLab ?: return
        val rows = _uiState.value.observations
        if (rows.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Record at least one observation first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = runCatching {
                repository.saveSessionToNotebook(
                    lab = lab,
                    rows = rows,
                    teacherModeUsed = _uiState.value.isTeacherMode,
                    createWhiteboardNote = createWhiteboardNote
                )
            }
            result.onSuccess { session ->
                analytics.onObservationsSaved(
                    labId = lab.id,
                    rowCount = rows.size,
                    target = if (createWhiteboardNote) "notebook" else "session_only"
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        lastSavedNoteId = session.linkedNoteId,
                        toastMessage = if (createWhiteboardNote) {
                            "Saved ${rows.size} observations to Whiteboard Notebook"
                        } else {
                            "Saved ${rows.size} observations"
                        }
                    )
                }
                onSaved(session)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        toastMessage = "Failed to save observations: ${err.message ?: "error"}"
                    )
                }
            }
        }
    }

    fun buildBoardSummaryText(): String? {
        val lab = _uiState.value.activeLab ?: return null
        val rows = _uiState.value.observations
        if (rows.isEmpty()) return null
        return "${lab.title} — Observation Table\n" + repository.formatObservationTableForBoard(lab, rows)
    }

    suspend fun exportCurrentCsv(): File? {
        val lab = _uiState.value.activeLab ?: return null
        val rows = _uiState.value.observations
        if (rows.isEmpty()) return null
        val file = runCatching { repository.exportObservationsCsv(lab, rows) }.getOrNull()
        if (file != null) {
            analytics.onObservationsSaved(lab.id, rows.size, "csv")
        }
        return file
    }

    suspend fun exportSavedSessionCsv(session: VirtualLabSavedSession): File? {
        val lab = repository.getLabById(session.labId) ?: return null
        return runCatching { repository.exportObservationsCsv(lab, session.rows) }.getOrNull()
    }

    fun deleteSavedSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSavedSession(sessionId)
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
