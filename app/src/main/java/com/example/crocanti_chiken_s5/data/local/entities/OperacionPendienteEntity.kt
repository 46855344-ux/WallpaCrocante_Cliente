package com.example.crocanti_chiken_s5.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "operaciones_pendientes")
data class OperacionPendienteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val uuidOperation: String,
    val tipoOperacion: String, // ej. "CREAR_PEDIDO"
    val payloadJson: String,
    val estado: String = "PENDIENTE", // PENDIENTE, ENVIANDO, SINCRONIZADO, ERROR
    val intentos: Int = 0,
    val ultimoError: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
