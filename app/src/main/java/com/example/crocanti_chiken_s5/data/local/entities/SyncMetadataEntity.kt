package com.example.crocanti_chiken_s5.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey
    val entidad: String, // ej. "productos", "pedidos"
    val ultimaSincronizacion: Long = 0L,
    val versionRemota: Int = 1,
    val estado: String = "SINCRONIZADO"
)
