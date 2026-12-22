package com.avitrisphare.whiteboard.presentation.canvas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.repository.WhiteboardBackgroundRepository
import com.avitrisphare.whiteboard.domain.model.WhiteboardBackground
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WhiteboardBackgroundCatalogState(
    val items: List<WhiteboardBackground> = emptyList(),
    val loading: Boolean = false,
    val applyingId: String? = null,
    val error: String? = null
)

@HiltViewModel
class WhiteboardBackgroundViewModel @Inject constructor(
    private val repository: WhiteboardBackgroundRepository
) : ViewModel() {
    private val _state = MutableStateFlow(WhiteboardBackgroundCatalogState())
    val state: StateFlow<WhiteboardBackgroundCatalogState> = _state.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            repository.backgrounds.collect { items ->
                _state.value = _state.value.copy(items = items)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            when (val result = repository.syncCatalog()) {
                is ApiCall.Ok -> _state.value = _state.value.copy(items = result.value, loading = false)
                is ApiCall.Err -> _state.value = _state.value.copy(loading = false, error = result.message)
            }
        }
    }

    fun applyBackground(
        background: WhiteboardBackground,
        schoolPlanId: String?,
        onReady: (String) -> Unit,
        onLocked: (String) -> Unit
    ) {
        if (!background.isUnlockedFor(schoolPlanId)) {
            onLocked("Available on ${background.lockLabel()}")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(applyingId = background.id, error = null)
            when (val result = repository.ensureImage(background)) {
                is ApiCall.Ok -> {
                    _state.value = _state.value.copy(applyingId = null)
                    onReady(result.value)
                }
                is ApiCall.Err -> {
                    _state.value = _state.value.copy(applyingId = null, error = result.message)
                }
            }
        }
    }
}
