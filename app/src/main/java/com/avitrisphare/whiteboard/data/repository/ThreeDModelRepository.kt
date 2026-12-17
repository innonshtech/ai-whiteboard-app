package com.avitrisphare.whiteboard.data.repository

import android.content.Context
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.data.local.ThreeDModelDao
import com.avitrisphare.whiteboard.data.local.ThreeDModelEntity
import com.avitrisphare.whiteboard.data.local.ThreeDModelPartEntity
import com.avitrisphare.whiteboard.data.local.ThreeDModelWithPartsEntity
import com.avitrisphare.whiteboard.data.remote.ApiCall
import com.avitrisphare.whiteboard.data.remote.ThreeDModelsApi
import com.avitrisphare.whiteboard.domain.model.HotspotOffset
import com.avitrisphare.whiteboard.domain.model.ThreeDModel
import com.avitrisphare.whiteboard.domain.model.ThreeDModelPart
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

private data class BundledCatalogModel(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val version: Int = 1,
    val fileBase: String = "",
    val glbFile: String = "",
    val thumbnailFile: String? = null,
    val fileSizeBytes: Long = 0L,
    val checksumSha256: String = "",
    val supportsAnimation: Boolean = false,
    val defaultAnimation: String? = null,
    val supportedAnimations: List<String> = emptyList(),
    val parts: List<BundledCatalogPart> = emptyList()
)

private data class BundledCatalogPart(
    val partId: String = "",
    val nodeName: String = "",
    val label: String = "",
    val description: String = "",
    val hotspotEnabled: Boolean = true,
    val hotspotOffset: HotspotOffset? = null,
    val sortOrder: Int = 0
)

/**
 * Owns the on-device 3D catalog: bundles the five launch models in `res/raw`, syncs incremental
 * catalog updates from the WebAPI, and downloads/verifies models that were published after the app
 * was built.
 */
@Singleton
class ThreeDModelRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ThreeDModelDao,
    private val api: ThreeDModelsApi
) {
    private val gson = Gson()
    private val seedMutex = Mutex()
    private val modelsDir = File(context.filesDir, "3d-models")

    private val bundledCatalog: List<BundledCatalogModel> by lazy { loadBundledCatalog() }
    val bundledModelIds: Set<String> by lazy { bundledCatalog.map { it.id }.toSet() }

    val models: Flow<List<ThreeDModel>> =
        dao.observeActiveModelsWithParts().map { rows -> rows.map { it.toDomain() } }

    /**
     * Copies the bundled GLBs into app storage and verifies their checksums. Safe to call on every
     * app launch: already-installed models are left untouched so a newer remote version is not
     * downgraded. Missing or corrupted bundled files are repaired.
     */
    suspend fun ensureBundledSeeded() = seedMutex.withLock {
        withContext(Dispatchers.IO) {
            modelsDir.mkdirs()
            bundledCatalog.forEach { entry ->
                runCatching { seedBundledEntry(entry) }
            }
        }
    }

    private suspend fun seedBundledEntry(entry: BundledCatalogModel) {
        if (entry.id.isBlank() || entry.fileBase.isBlank()) return
        val existing = dao.getModelWithParts(entry.id)
        val dest = File(modelsDir, "${entry.id}-v${entry.version}.glb")
        val expectedChecksum = entry.checksumSha256.lowercase()

        if (existing == null) {
            val fileOk = copyBundledGlb(entry, dest, expectedChecksum)
            val now = System.currentTimeMillis()
            val entity = ThreeDModelEntity(
                id = entry.id,
                title = entry.title,
                category = entry.category,
                description = entry.description,
                version = entry.version,
                remoteGlbUrl = api.modelDownloadUrl(entry.id),
                thumbnailUrl = null,
                localGlbPath = if (fileOk) dest.absolutePath else null,
                fileSizeBytes = if (fileOk) dest.length() else entry.fileSizeBytes,
                checksumSha256 = entry.checksumSha256,
                defaultAnimation = entry.defaultAnimation,
                supportedAnimationsJson = gson.toJson(entry.supportedAnimations),
                supportsAnimation = entry.supportsAnimation,
                isDownloaded = fileOk,
                isActive = true,
                updatedAt = now
            )
            dao.upsertModel(entity)
            if (entry.parts.isNotEmpty()) {
                dao.deleteParts(entry.id)
                dao.insertParts(entry.parts.map { it.toEntity(entry.id) })
            }
            return
        }

        val current = existing.model
        if (current.version < entry.version) {
            // A newer bundled asset shipped in this APK update: replace the stale cached file
            // and metadata outright, the same way a first install would seed it.
            val fileOk = copyBundledGlb(entry, dest, expectedChecksum)
            if (fileOk) {
                current.localGlbPath?.let { oldPath ->
                    if (oldPath != dest.absolutePath) runCatching { File(oldPath).delete() }
                }
                dao.upsertModel(
                    current.copy(
                        title = entry.title,
                        category = entry.category,
                        description = entry.description,
                        version = entry.version,
                        localGlbPath = dest.absolutePath,
                        fileSizeBytes = dest.length(),
                        checksumSha256 = entry.checksumSha256,
                        defaultAnimation = entry.defaultAnimation,
                        supportedAnimationsJson = gson.toJson(entry.supportedAnimations),
                        supportsAnimation = entry.supportsAnimation,
                        isDownloaded = true
                    )
                )
                dao.deleteParts(entry.id)
                if (entry.parts.isNotEmpty()) {
                    dao.insertParts(entry.parts.map { it.toEntity(entry.id) })
                }
            }
            return
        }

        // Repair a missing or corrupted local file when the installed row still matches the
        // bundled version. Do not overwrite metadata that may have been updated by a newer sync.
        if (current.version == entry.version) {
            val currentFile = current.localGlbPath?.let { File(it) }
            val fileOk = currentFile != null && currentFile.exists() &&
                (expectedChecksum.isBlank() || sha256(currentFile) == expectedChecksum)
            if (!fileOk) {
                val repaired = copyBundledGlb(entry, dest, expectedChecksum)
                if (repaired) {
                    dao.upsertModel(
                        current.copy(
                            localGlbPath = dest.absolutePath,
                            isDownloaded = true,
                            fileSizeBytes = dest.length()
                        )
                    )
                }
            }
        }
        if (existing.parts.isEmpty() && entry.parts.isNotEmpty()) {
            dao.insertParts(entry.parts.map { it.toEntity(entry.id) })
        }
    }

    private fun copyBundledGlb(
        entry: BundledCatalogModel,
        dest: File,
        expectedChecksum: String
    ): Boolean {
        return runCatching {
            val resId = context.resources.getIdentifier(entry.fileBase, "raw", context.packageName)
            if (resId == 0) return false
            if (dest.exists()) dest.delete()
            context.resources.openRawResource(resId).use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            if (expectedChecksum.isNotBlank() && sha256(dest) != expectedChecksum) {
                dest.delete()
                false
            } else {
                true
            }
        }.getOrDefault(false)
    }

    /**
     * Pulls the public catalog and upserts changed models/parts while preserving already downloaded
     * files when the checksum and version did not change. Models the server no longer returns are
     * hidden, except the bundled launch models.
     */
    suspend fun syncCatalog(): ApiCall<Int> {
        val listResult = api.listModels()
        if (listResult is ApiCall.Err) return listResult
        val summaries = (listResult as ApiCall.Ok).value
        var updated = 0
        withContext(Dispatchers.IO) {
            modelsDir.mkdirs()
            summaries.forEach { summary ->
                val detailResult = api.getModel(summary.id)
                val detailed = (detailResult as? ApiCall.Ok)?.value
                val remote = detailed ?: summary
                val existing = dao.getModelWithParts(remote.id)
                val sameArtifact = existing != null &&
                    existing.model.version == remote.version &&
                    existing.model.checksumSha256.equals(remote.checksumSha256, ignoreCase = true)
                val oldPath = existing?.model?.localGlbPath
                val localPath = if (sameArtifact) oldPath else null
                val hasLocalFile = !localPath.isNullOrBlank() && File(localPath).exists()
                if (!sameArtifact && !oldPath.isNullOrBlank()) {
                    runCatching { File(oldPath).delete() }
                }
                val entity = ThreeDModelEntity(
                    id = remote.id,
                    title = remote.title,
                    category = remote.category,
                    description = remote.description,
                    version = remote.version,
                    remoteGlbUrl = remote.remoteGlbUrl.ifBlank { api.modelDownloadUrl(remote.id) },
                    thumbnailUrl = remote.thumbnailUrl,
                    localGlbPath = if (hasLocalFile) localPath else null,
                    fileSizeBytes = if (hasLocalFile) File(localPath!!).length() else remote.fileSizeBytes,
                    checksumSha256 = remote.checksumSha256,
                    defaultAnimation = remote.defaultAnimation,
                    supportedAnimationsJson = gson.toJson(remote.supportedAnimations),
                    supportsAnimation = remote.supportsAnimation,
                    isDownloaded = hasLocalFile,
                    isActive = remote.isActive,
                    updatedAt = remote.updatedAt
                )
                dao.upsertModel(entity)
                if (detailed != null) {
                    dao.deleteParts(remote.id)
                    if (detailed.parts.isNotEmpty()) {
                        dao.insertParts(detailed.parts.map { it.toEntity(remote.id) })
                    }
                }
                updated++
            }
            val keep = (summaries.map { it.id } + bundledModelIds).distinct()
            if (keep.isNotEmpty()) {
                dao.deactivateMissing(keep)
            }
        }
        return ApiCall.Ok(updated)
    }

    suspend fun getModel(modelId: String): ThreeDModel? = withContext(Dispatchers.IO) {
        dao.getModelWithParts(modelId)?.toDomain()
    }

    /**
     * Verifies the model's GLB is actually present on disk and, for one of the five bundled
     * launch models, re-copies it from the APK's raw resources when it is missing (e.g. the
     * app's storage was partially cleared, or the DB row survived a reinstall but the file did
     * not). Returns the usable local path, or null when the file is gone and cannot be restored
     * offline (a non-bundled model that was never fully downloaded).
     */
    suspend fun ensureLocalFile(modelId: String): String? = withContext(Dispatchers.IO) {
        val existing = dao.getModelWithParts(modelId) ?: return@withContext null
        val current = existing.model.localGlbPath
        if (!current.isNullOrBlank() && File(current).exists()) return@withContext current

        val entry = bundledCatalog.firstOrNull { it.id == modelId } ?: return@withContext null
        modelsDir.mkdirs()
        val dest = File(modelsDir, "${entry.id}-v${entry.version}.glb")
        val fileOk = copyBundledGlb(entry, dest, entry.checksumSha256.lowercase())
        if (!fileOk) return@withContext null
        dao.updateDownloadState(entry.id, dest.absolutePath, true, dest.length())
        dest.absolutePath
    }

    /**
     * Streams a GLB to app storage, verifies its SHA-256 checksum and only then marks it available
     * offline. Progress is reported in `[0, 1]`.
     */
    suspend fun downloadModel(
        modelId: String,
        onProgress: (Float) -> Unit
    ): ApiCall<ThreeDModel> {
        val model = getModel(modelId)
            ?: return ApiCall.Err("That model is not in the catalog")
        modelsDir.mkdirs()
        val target = File(modelsDir, "${model.id}-v${model.version}.glb")
        val temp = File(modelsDir, "${model.id}-${model.version}.download")
        if (temp.exists()) temp.delete()
        onProgress(0f)

        val url = model.remoteGlbUrl.ifBlank { api.modelDownloadUrl(model.id) }
        val downloadResult = api.downloadModel(url, temp) { onProgress(it) }
        if (downloadResult is ApiCall.Err) {
            temp.delete()
            return downloadResult
        }
        val checksumError = withContext(Dispatchers.IO) {
            val actual = runCatching { sha256(temp) }.getOrNull()
            if (model.checksumSha256.isNotBlank() &&
                !actual.equals(model.checksumSha256, ignoreCase = true)
            ) {
                temp.delete()
                "Downloaded file failed checksum verification"
            } else {
                null
            }
        }
        if (checksumError != null) return ApiCall.Err(checksumError)

        return withContext(Dispatchers.IO) {
            if (target.exists()) target.delete()
            val moved = temp.renameTo(target) || runCatching {
                temp.copyTo(target, overwrite = true)
                temp.delete()
                true
            }.getOrDefault(false)
            if (!moved) {
                temp.delete()
                return@withContext ApiCall.Err("Could not save the downloaded model")
            }
            modelsDir.listFiles()
                ?.filter { it.name.startsWith("${model.id}-v") && it.name.endsWith(".glb") && it != target }
                ?.forEach { runCatching { it.delete() } }
            dao.updateDownloadState(model.id, target.absolutePath, true, target.length())
            val refreshed = dao.getModelWithParts(model.id)?.toDomain()
            onProgress(1f)
            if (refreshed != null) ApiCall.Ok(refreshed)
            else ApiCall.Err("Model was downloaded but could not be reloaded")
        }
    }

    /** Resolves the local file path used by SceneView's `ModelLoader`. */
    fun loadableLocation(localPath: String): String {
        return if (localPath.contains("://")) {
            localPath
        } else {
            "file://" + File(localPath).absolutePath
        }
    }

    fun thumbnailResId(modelId: String): Int {
        // Bundled thumbnails are named after each entry's `fileBase` (e.g. "dna_thumb.png" for
        // the "dna-double-helix" model), not a direct slug-to-underscore conversion of its id.
        val fileBase = bundledCatalog.firstOrNull { it.id == modelId }?.fileBase
            ?: modelId.replace('-', '_')
        val name = "${fileBase}_thumb"
        return context.resources.getIdentifier(name, "raw", context.packageName)
    }

    private fun loadBundledCatalog(): List<BundledCatalogModel> {
        return runCatching {
            val json = context.resources.openRawResource(R.raw.three_d_catalog)
                .bufferedReader()
                .use { it.readText() }
            val type = object : TypeToken<List<BundledCatalogModel>>() {}.type
            gson.fromJson<List<BundledCatalogModel>>(json, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    companion object {
        fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        }
    }

    private fun ThreeDModelPartEntity.toDomain(): ThreeDModelPart {
        val offset = hotspotOffsetJson?.let { json ->
            runCatching { gson.fromJson(json, HotspotOffset::class.java) }.getOrNull()
        }
        return ThreeDModelPart(
            partId = partId,
            modelId = modelId,
            nodeName = nodeName,
            label = label,
            description = description,
            hotspotEnabled = hotspotEnabled,
            hotspotOffset = offset,
            sortOrder = sortOrder
        )
    }

    private fun ThreeDModelWithPartsEntity.toDomain(): ThreeDModel {
        val animations: List<String> = runCatching {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson<List<String>>(model.supportedAnimationsJson, type)
        }.getOrNull() ?: emptyList()
        return ThreeDModel(
            id = model.id,
            title = model.title,
            category = model.category,
            description = model.description,
            version = model.version,
            remoteGlbUrl = model.remoteGlbUrl,
            thumbnailUrl = model.thumbnailUrl,
            localGlbPath = model.localGlbPath,
            fileSizeBytes = model.fileSizeBytes,
            checksumSha256 = model.checksumSha256,
            defaultAnimation = model.defaultAnimation,
            supportedAnimations = animations,
            supportsAnimation = model.supportsAnimation,
            isDownloaded = model.isDownloaded,
            isActive = model.isActive,
            updatedAt = model.updatedAt,
            parts = parts.sortedBy { it.sortOrder }.map { it.toDomain() }
        )
    }

    private fun BundledCatalogPart.toEntity(modelId: String): ThreeDModelPartEntity {
        return ThreeDModelPartEntity(
            partId = partId,
            modelId = modelId,
            nodeName = nodeName,
            label = label,
            description = description,
            hotspotEnabled = hotspotEnabled,
            hotspotOffsetJson = hotspotOffset?.let { gson.toJson(it) },
            sortOrder = sortOrder
        )
    }

    private fun ThreeDModelPart.toEntity(modelId: String): ThreeDModelPartEntity {
        return ThreeDModelPartEntity(
            partId = partId,
            modelId = modelId,
            nodeName = nodeName,
            label = label,
            description = description,
            hotspotEnabled = hotspotEnabled,
            hotspotOffsetJson = hotspotOffset?.let { gson.toJson(it) },
            sortOrder = sortOrder
        )
    }
}
