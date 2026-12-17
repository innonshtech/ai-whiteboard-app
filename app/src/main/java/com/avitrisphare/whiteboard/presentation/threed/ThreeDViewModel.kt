package com.avitrisphare.whiteboard.presentation.threed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.repository.ThreeDModelRepository
import com.avitrisphare.whiteboard.domain.model.ThreeDModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThreeDViewModel @Inject constructor(
    private val repository: ThreeDModelRepository
) : ViewModel() {

    val models: StateFlow<List<ThreeDModel>> = repository.models.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _catalogReady = MutableStateFlow(false)
    val catalogReady: StateFlow<Boolean> = _catalogReady.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val bundledModelIds: Set<String> get() = repository.bundledModelIds

    private var syncJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureBundledSeeded()
            _catalogReady.value = true
            syncCatalog(showResult = false)
        }
    }

    fun syncCatalog(showResult: Boolean = true) {
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch {
            _syncing.value = true
            val result = runCatching { repository.syncCatalog() }.getOrElse {
                ApiCall.Err(it.message ?: "Catalog sync failed")
            }
            _syncing.value = false
            when (result) {
                is ApiCall.Ok -> if (showResult) {
                    _message.value = "Catalog up to date (${result.value} models)"
                }
                is ApiCall.Err -> if (showResult) {
                    _message.value = result.message
                }
            }
        }
    }

    fun download(modelId: String) {
        if (_downloadProgress.value.containsKey(modelId)) return
        viewModelScope.launch {
            _downloadProgress.update { it + (modelId to 0f) }
            val result = repository.downloadModel(modelId) { progress ->
                _downloadProgress.update { it + (modelId to progress) }
            }
            _downloadProgress.update { it - modelId }
            when (result) {
                is ApiCall.Ok -> _message.value = "${result.value.title} downloaded"
                is ApiCall.Err -> _message.value = result.message
            }
        }
    }

    fun findModel(modelId: String): ThreeDModel? = models.value.firstOrNull { it.id == modelId }

    /** Confirms (and, for a bundled model, repairs) the local GLB right before opening it. */
    suspend fun ensureLocalFile(modelId: String): String? = repository.ensureLocalFile(modelId)

    fun thumbnailResId(modelId: String): Int = repository.thumbnailResId(modelId)

    fun loadableLocation(localPath: String): String = repository.loadableLocation(localPath)

    fun consumeMessage() {
        _message.value = null
    }
}
