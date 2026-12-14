package com.avitrisphare.whiteboard.data.remote

import com.avitrisphare.whiteboard.domain.model.HotspotOffset
import com.avitrisphare.whiteboard.domain.model.ThreeDModel
import com.avitrisphare.whiteboard.domain.model.ThreeDModelPart
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal data class ThreeDModelPartDto(
    val partId: String? = null,
    val nodeName: String? = null,
    val label: String? = null,
    val description: String? = null,
    val hotspotEnabled: Boolean? = null,
    val hotspotOffset: HotspotOffsetDto? = null,
    val sortOrder: Int? = null
)

internal data class HotspotOffsetDto(
    val x: Float? = null,
    val y: Float? = null,
    val z: Float? = null
)

internal data class ThreeDModelDto(
    val id: String? = null,
    val title: String? = null,
    val category: String? = null,
    val description: String? = null,
    val version: Int? = null,
    val fileSizeBytes: Long? = null,
    val checksumSha256: String? = null,
    val supportsAnimation: Boolean? = null,
    val defaultAnimation: String? = null,
    val supportedAnimations: List<String>? = null,
    val isActive: Boolean? = null,
    val downloadUrl: String? = null,
    val thumbnailUrl: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val parts: List<ThreeDModelPartDto>? = null
)

private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}

internal fun parseIsoTimestamp(value: String?): Long {
    if (value.isNullOrBlank()) return 0L
    return runCatching { synchronized(isoFormat) { isoFormat.parse(value)?.time ?: 0L } }
        .getOrDefault(0L)
}

internal fun ThreeDModelDto.toDomain(baseUrl: String): ThreeDModel? {
    val safeId = id ?: return null
    val remoteDownloadUrl = resolveUrl(baseUrl, downloadUrl).orEmpty()
    return ThreeDModel(
        id = safeId,
        title = title ?: safeId,
        category = category ?: "General",
        description = description ?: "",
        version = version ?: 1,
        remoteGlbUrl = remoteDownloadUrl,
        thumbnailUrl = resolveUrl(baseUrl, thumbnailUrl),
        localGlbPath = null,
        fileSizeBytes = fileSizeBytes ?: 0L,
        checksumSha256 = checksumSha256 ?: "",
        defaultAnimation = defaultAnimation,
        supportedAnimations = supportedAnimations ?: emptyList(),
        supportsAnimation = supportsAnimation ?: false,
        isDownloaded = false,
        isActive = isActive ?: true,
        updatedAt = parseIsoTimestamp(updatedAt ?: createdAt),
        parts = parts.orEmpty().mapNotNull { it.toDomain(safeId) }
    )
}

internal fun ThreeDModelPartDto.toDomain(modelId: String): ThreeDModelPart? {
    val safePartId = partId ?: return null
    val safeNodeName = nodeName ?: return null
    return ThreeDModelPart(
        partId = safePartId,
        modelId = modelId,
        nodeName = safeNodeName,
        label = label ?: safeNodeName,
        description = description ?: "",
        hotspotEnabled = hotspotEnabled ?: true,
        hotspotOffset = hotspotOffset?.let { offset ->
            val x = offset.x
            val y = offset.y
            val z = offset.z
            if (x != null && y != null && z != null) HotspotOffset(x, y, z) else null
        },
        sortOrder = sortOrder ?: 0
    )
}

internal fun resolveUrl(baseUrl: String, value: String?): String? {
    if (value.isNullOrBlank()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    return baseUrl.trimEnd('/') + "/" + value.trimStart('/')
}

/**
 * Catalog, detail and streaming download client for `/api/v1/3d-models`.
 * The catalog is public; the content pipeline uses admin-authenticated write routes separately.
 */
class ThreeDModelsApi(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val gson: Gson = Gson()
) {
    private val apiBase = baseUrl.trimEnd('/')

    fun modelDownloadUrl(modelId: String): String = "$apiBase/api/v1/3d-models/$modelId/download"

    suspend fun listModels(): ApiCall<List<ThreeDModel>> {
        val models = mutableListOf<ThreeDModel>()
        var page = 1
        while (true) {
            val request = Request.Builder()
                .url("$apiBase/api/v1/3d-models?page=$page&pageSize=100&activeOnly=true")
                .get()
                .build()
            val pageResult = when (val http = getJson(request)) {
                is JsonResult.Failed -> return ApiCall.Err(http.message)
                is JsonResult.Ok -> when (val parsed = parseListPage(http.json)) {
                    is ApiCall.Err -> return parsed
                    is ApiCall.Ok -> parsed.value
                }
            }
            models += pageResult.items
            if (pageResult.items.isEmpty() || models.size >= pageResult.total) break
            page++
        }
        return ApiCall.Ok(models)
    }

    suspend fun getModel(modelId: String): ApiCall<ThreeDModel> {
        val request = Request.Builder().url("$apiBase/api/v1/3d-models/$modelId").get().build()
        return when (val http = getJson(request)) {
            is JsonResult.Failed -> ApiCall.Err(http.message)
            is JsonResult.Ok -> parseDetail(http.json)
        }
    }

    suspend fun downloadModel(
        url: String,
        destination: File,
        onProgress: (Float) -> Unit
    ): ApiCall<File> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorText = response.body?.string().orEmpty()
                    return@use ApiCall.Err(
                        parseErrorMessage(errorText, "Download failed (${response.code})")
                    )
                }
                val body = response.body ?: return@use ApiCall.Err("Download returned an empty body")
                val total = body.contentLength()
                destination.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var readTotal = 0L
                        var lastPercent = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            readTotal += read
                            if (total > 0) {
                                val percent = ((readTotal * 100L) / total).toInt()
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress((percent / 100f).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                }
                onProgress(1f)
                ApiCall.Ok(destination)
            }
        } catch (e: IOException) {
            ApiCall.Err("Download failed: ${e.message ?: "network error"}")
        }
    }

    private suspend fun getJson(request: Request): JsonResult = withContext(Dispatchers.IO) {
        try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    JsonResult.Failed(parseErrorMessage(text, "Request failed (${response.code})"))
                } else {
                    JsonResult.Ok(text)
                }
            }
        } catch (_: IOException) {
            JsonResult.Failed("Can't reach the 3D catalog server at $apiBase")
        }
    }

    private data class CatalogPage(val items: List<ThreeDModel>, val total: Int)

    private fun parseListPage(json: String): ApiCall<CatalogPage> {
        return try {
            val root = JsonParser.parseString(json).asJsonObject
            val items = root.getAsJsonArray("items") ?: return ApiCall.Ok(CatalogPage(emptyList(), 0))
            val models = items.mapNotNull { element ->
                gson.fromJson(element, ThreeDModelDto::class.java)?.toDomain(apiBase)
            }
            val total = root.get("total")?.takeIf { !it.isJsonNull }?.asInt ?: models.size
            ApiCall.Ok(CatalogPage(models, total))
        } catch (e: Exception) {
            ApiCall.Err("Invalid catalog response: ${e.message ?: "parse error"}")
        }
    }

    private fun parseDetail(json: String): ApiCall<ThreeDModel> {
        return try {
            val dto = gson.fromJson(json, ThreeDModelDto::class.java)
            val model = dto?.toDomain(apiBase) ?: return ApiCall.Err("Invalid model response")
            ApiCall.Ok(model)
        } catch (e: Exception) {
            ApiCall.Err("Invalid model response: ${e.message ?: "parse error"}")
        }
    }

    private sealed class JsonResult {
        data class Ok(val json: String) : JsonResult()
        data class Failed(val message: String) : JsonResult()
    }
}
