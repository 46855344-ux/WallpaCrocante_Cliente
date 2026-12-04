package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.crocanti_chiken_s5.data.local.entities.SyncMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncMetadataDao {
    @Upsert
    suspend fun guardar(metadata: SyncMetadataEntity)

    @Query("SELECT * FROM sync_metadata WHERE entidad = :entidad LIMIT 1")
    suspend fun obtener(entidad: String): SyncMetadataEntity?

    @Query("SELECT * FROM sync_metadata ORDER BY entidad ASC")
    fun obtenerTodasFlow(): Flow<List<SyncMetadataEntity>>
}
