package com.avitrisphare.whiteboard.domain.model

data class HotspotOffset(
    val x: Float,
    val y: Float,
    val z: Float
)

data class ThreeDModelPart(
    val partId: String,
    val modelId: String,
    val nodeName: String,
    val label: String,
    val description: String,
    val hotspotEnabled: Boolean,
    val hotspotOffset: HotspotOffset?,
    val sortOrder: Int
)

data class ThreeDModel(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val version: Int,
    val remoteGlbUrl: String,
    val thumbnailUrl: String?,
    val localGlbPath: String?,
    val fileSizeBytes: Long,
    val checksumSha256: String,
    val defaultAnimation: String?,
    val supportedAnimations: List<String>,
    val supportsAnimation: Boolean,
    val isDownloaded: Boolean,
    val isActive: Boolean,
    val updatedAt: Long,
    val parts: List<ThreeDModelPart> = emptyList()
) {
    val hasLocalFile: Boolean
        get() = isDownloaded && !localGlbPath.isNullOrBlank()
}
