package com.avitrisphare.whiteboard.data.repository

import android.content.Context
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.WhiteboardBackgroundsApi
import com.avitrisphare.whiteboard.domain.model.WhiteboardBackground
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WhiteboardBackgroundRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: WhiteboardBackgroundsApi
) {
    private val catalogDir = File(context.filesDir, "whiteboard-backgrounds")
    private val _backgrounds = MutableStateFlow<List<WhiteboardBackground>>(emptyList())
    val backgrounds: StateFlow<List<WhiteboardBackground>> = _backgrounds.asStateFlow()

    suspend fun syncCatalog(): ApiCall<List<WhiteboardBackground>> = withContext(Dispatchers.IO) {
        when (val result = api.listBackgrounds()) {
            is ApiCall.Err -> result
            is ApiCall.Ok -> {
                val hydrated = result.value.map { background ->
                    val thumb = ensureLocalFile(background.thumbnailUrl, thumbnailFile(background))
                    background.copy(
                        localThumbnailPath = thumb,
                        localImagePath = imageFile(background).takeIf { it.exists() }?.absolutePath
                    )
                }
                _backgrounds.value = hydrated
                ApiCall.Ok(hydrated)
            }
        }
    }

    suspend fun ensureImage(background: WhiteboardBackground): ApiCall<String> = withContext(Dispatchers.IO) {
        val destination = imageFile(background)
        if (destination.exists() && destination.length() > 0L) {
            return@withContext ApiCall.Ok(destination.absolutePath)
        }
        when (val downloaded = api.download(background.imageUrl, destination)) {
            is ApiCall.Err -> downloaded
            is ApiCall.Ok -> {
                _backgrounds.value = _backgrounds.value.map { item ->
                    if (item.id == background.id) item.copy(localImagePath = downloaded.value.absolutePath) else item
                }
                ApiCall.Ok(downloaded.value.absolutePath)
            }
        }
    }

    private suspend fun ensureLocalFile(url: String, destination: File): String? {
        if (url.isBlank()) return destination.takeIf { it.exists() }?.absolutePath
        if (destination.exists() && destination.length() > 0L) return destination.absolutePath
        return when (api.download(url, destination)) {
            is ApiCall.Ok -> destination.absolutePath
            is ApiCall.Err -> destination.takeIf { it.exists() }?.absolutePath
        }
    }

    private fun thumbnailFile(background: WhiteboardBackground): File {
        val ext = extensionFor(background.thumbnailUrl.ifBlank { background.imageUrl })
        return File(catalogDir, "${background.id}-thumb-${background.checksumSha256.take(12)}.$ext")
    }

    private fun imageFile(background: WhiteboardBackground): File {
        val ext = extensionFor(background.imageUrl)
        return File(catalogDir, "${background.id}-${background.checksumSha256.take(12)}.$ext")
    }

    private fun extensionFor(url: String): String {
        val path = url.substringBefore('?').lowercase()
        return when {
            path.endsWith(".png") -> "png"
            path.endsWith(".webp") -> "webp"
            else -> "jpg"
        }
    }
}
