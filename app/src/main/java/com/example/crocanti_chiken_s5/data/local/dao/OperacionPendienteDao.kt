package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.crocanti_chiken_s5.data.local.entities.OperacionPendienteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OperacionPendienteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(operacion: OperacionPendienteEntity): Long

    @Query("SELECT * FROM operaciones_pendientes WHERE estado = 'PENDIENTE' OR estado = 'ERROR'")
    suspend fun obtenerPendientesParaSincronizar(): List<OperacionPendienteEntity>

    @Query("SELECT * FROM operaciones_pendientes ORDER BY timestamp DESC")
    fun obtenerTodasOperaciones(): Flow<List<OperacionPendienteEntity>>

    @Query("SELECT * FROM operaciones_pendientes WHERE estado IN ('PENDIENTE', 'ENVIANDO', 'ERROR') ORDER BY timestamp DESC")
    fun obtenerOperacionesActivas(): Flow<List<OperacionPendienteEntity>>

    @Query("UPDATE operaciones_pendientes SET estado = :nuevoEstado, ultimoError = :error WHERE id = :id")
    suspend fun actualizarEstado(id: Long, nuevoEstado: String, error: String?)

    @Query("UPDATE operaciones_pendientes SET estado = 'PENDIENTE' WHERE estado = 'ENVIANDO'")
    suspend fun reiniciarEnviando()

    @Query("DELETE FROM operaciones_pendientes WHERE id = :id")
    suspend fun eliminar(id: Long)
}
