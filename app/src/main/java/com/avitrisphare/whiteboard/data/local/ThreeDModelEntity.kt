package com.avitrisphare.whiteboard.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Cached catalog entry for an interactive 3D model used by the whiteboard.
 *
 * `localGlbPath` is only set once the GLB has been fully downloaded and its SHA-256 checksum
 * verified. The five launch models are bundled in `res/raw` and copied here on first launch.
 */
@Entity(
    tableName = "three_d_models",
    indices = [Index(value = ["category", "isActive"])]
)
data class ThreeDModelEntity(
    @PrimaryKey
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
    val supportedAnimationsJson: String,
    val supportsAnimation: Boolean,
    val isDownloaded: Boolean,
    val isActive: Boolean,
    val updatedAt: Long
)

@Entity(
    tableName = "model_parts",
    primaryKeys = ["partId", "modelId"],
    foreignKeys = [
        ForeignKey(
            entity = ThreeDModelEntity::class,
            parentColumns = ["id"],
            childColumns = ["modelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("modelId")]
)
data class ThreeDModelPartEntity(
    val partId: String,
    val modelId: String,
    val nodeName: String,
    val label: String,
    val description: String,
    val hotspotEnabled: Boolean,
    val hotspotOffsetJson: String?,
    val sortOrder: Int
)

data class ThreeDModelWithPartsEntity(
    @Embedded val model: ThreeDModelEntity,
    @Relation(parentColumn = "id", entityColumn = "modelId")
    val parts: List<ThreeDModelPartEntity>
)
