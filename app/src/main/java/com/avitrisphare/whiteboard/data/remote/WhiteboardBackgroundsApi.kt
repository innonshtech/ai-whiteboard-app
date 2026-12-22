package com.avitrisphare.whiteboard.data.remote

import com.avitrisphare.whiteboard.domain.model.WhiteboardBackground
import com.avitrisphare.whiteboard.domain.model.WhiteboardBackgroundPlan
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

internal data class WhiteboardBackgroundPlanDto(
    val id: String? = null,
    val name: String? = null
)

internal data class WhiteboardBackgroundDto(
    val id: String? = null,
    val title: String? = null,
    val category: String? = null,
    val accessType: String? = null,
    val plans: List<WhiteboardBackgroundPlanDto>? = null,
    val checksumSha256: String? = null,
    val imageUrl: String? = null,
    val thumbnailUrl: String? = null,
    val isActive: Boolean? = null
)

internal fun WhiteboardBackgroundDto.toDomain(baseUrl: String): WhiteboardBackground? {
    val safeId = id ?: return null
    return WhiteboardBackground(
        id = safeId,
        title = title ?: safeId,
        category = category ?: "General",
        accessType = accessType ?: "FREE",
        plans = plans.orEmpty().mapNotNull { plan ->
            val planId = plan.id ?: return@mapNotNull null
            WhiteboardBackgroundPlan(planId, plan.name ?: planId)
        },
        imageUrl = resolveUrl(baseUrl, imageUrl).orEmpty(),
        thumbnailUrl = resolveUrl(baseUrl, thumbnailUrl ?: imageUrl).orEmpty(),
        checksumSha256 = checksumSha256 ?: ""
    )
}

class WhiteboardBackgroundsApi(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val gson: Gson = Gson()
) {
    private val apiBase = baseUrl.trimEnd('/')

    suspend fun listBackgrounds(): ApiCall<List<WhiteboardBackground>> {
        val backgrounds = mutableListOf<WhiteboardBackground>()
        var page = 1
        while (true) {
            val request = Request.Builder()
                .url("$apiBase/api/v1/whiteboard-backgrounds?page=$page&pageSize=100&activeOnly=true")
                .get()
                .build()
            val pageResult = when (val http = getJson(request)) {
                is JsonResult.Failed -> return ApiCall.Err(http.message)
                is JsonResult.Ok -> parseListPage(http.json)
            }
            when (pageResult) {
                is ApiCall.Err -> return pageResult
                is ApiCall.Ok -> {
                    backgrounds += pageResult.value.items
                    if (pageResult.value.items.isEmpty() || backgrounds.size >= pageResult.value.total) break
                    page++
                }
            }
        }
        return ApiCall.Ok(backgrounds)
    }

    suspend fun download(url: String, destination: File): ApiCall<File> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use ApiCall.Err("Download failed (${response.code})")
                }
                val body = response.body ?: return@use ApiCall.Err("Download returned an empty body")
                destination.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    FileOutputStream(destination).use { output -> input.copyTo(output) }
                }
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
                    JsonResult.Failed("Request failed (${response.code})")
                } else {
                    JsonResult.Ok(text)
                }
            }
        } catch (_: IOException) {
            JsonResult.Failed("Can't reach the background catalog server at $apiBase")
        }
    }

    private data class CatalogPage(val items: List<WhiteboardBackground>, val total: Int)

    private fun parseListPage(json: String): ApiCall<CatalogPage> {
        return try {
            val root = JsonParser.parseString(json).asJsonObject
            val items = root.getAsJsonArray("items") ?: return ApiCall.Ok(CatalogPage(emptyList(), 0))
            val backgrounds = items.mapNotNull { element ->
                gson.fromJson(element, WhiteboardBackgroundDto::class.java)?.toDomain(apiBase)
            }
            val total = root.get("total")?.takeIf { !it.isJsonNull }?.asInt ?: backgrounds.size
            ApiCall.Ok(CatalogPage(backgrounds, total))
        } catch (e: Exception) {
            ApiCall.Err("Invalid background catalog response: ${e.message ?: "parse error"}")
        }
    }

    private sealed class JsonResult {
        data class Ok(val json: String) : JsonResult()
        data class Failed(val message: String) : JsonResult()
    }
}
