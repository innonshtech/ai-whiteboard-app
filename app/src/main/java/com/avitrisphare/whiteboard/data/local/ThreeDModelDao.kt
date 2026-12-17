package com.avitrisphare.whiteboard.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ThreeDModelDao {
    @Query("SELECT * FROM three_d_models ORDER BY category ASC, title ASC")
    fun observeModels(): Flow<List<ThreeDModelEntity>>

    @Transaction
    @Query("SELECT * FROM three_d_models WHERE isActive = 1 ORDER BY category ASC, title ASC")
    fun observeActiveModelsWithParts(): Flow<List<ThreeDModelWithPartsEntity>>

    @Transaction
    @Query("SELECT * FROM three_d_models WHERE id = :id LIMIT 1")
    suspend fun getModelWithParts(id: String): ThreeDModelWithPartsEntity?

    @Query("SELECT * FROM three_d_models")
    suspend fun getAllModels(): List<ThreeDModelEntity>

    @Query("SELECT * FROM three_d_models WHERE id = :id LIMIT 1")
    suspend fun getModel(id: String): ThreeDModelEntity?

    @Query("SELECT COUNT(*) FROM three_d_models")
    suspend fun countModels(): Int

    @Query("SELECT COUNT(*) FROM model_parts WHERE modelId = :modelId")
    suspend fun countParts(modelId: String): Int

    @Query("SELECT * FROM model_parts WHERE modelId = :modelId ORDER BY sortOrder ASC")
    suspend fun getParts(modelId: String): List<ThreeDModelPartEntity>

    @Upsert
    suspend fun upsertModels(models: List<ThreeDModelEntity>)

    @Upsert
    suspend fun upsertModel(model: ThreeDModelEntity)

    @Query("UPDATE three_d_models SET isActive = 0 WHERE id NOT IN (:ids)")
    suspend fun deactivateMissing(ids: List<String>)

    @Query("DELETE FROM model_parts WHERE modelId = :modelId")
    suspend fun deleteParts(modelId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParts(parts: List<ThreeDModelPartEntity>)

    @Query(
        "UPDATE three_d_models SET localGlbPath = :path, isDownloaded = :downloaded, " +
            "fileSizeBytes = :sizeBytes WHERE id = :id"
    )
    suspend fun updateDownloadState(id: String, path: String?, downloaded: Boolean, sizeBytes: Long)
}
