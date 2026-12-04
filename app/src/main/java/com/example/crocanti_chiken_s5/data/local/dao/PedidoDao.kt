package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.crocanti_chiken_s5.data.local.entities.Pedido
import kotlinx.coroutines.flow.Flow

@Dao
interface PedidoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun registrarPedido(pedido: Pedido): Long

    @Query("SELECT * FROM pedidos ORDER BY id DESC")
    fun obtenerPedidos(): Flow<List<Pedido>>

    @Query("SELECT * FROM pedidos ORDER BY id DESC")
    suspend fun obtenerPedidosLista(): List<Pedido>

    @Query("DELETE FROM pedidos WHERE id = :id")
    suspend fun eliminarPedido(id: Int)

    @Query("SELECT * FROM pedidos WHERE id = :id LIMIT 1")
    suspend fun obtenerPedidoPorId(id: Int): Pedido?

    @Query("SELECT * FROM pedidos WHERE uuidOperation = :uuid LIMIT 1")
    suspend fun obtenerPedidoPorUuid(uuid: String): Pedido?

    @Query("SELECT * FROM pedidos WHERE idRemoto = :idRemoto LIMIT 1")
    suspend fun obtenerPedidoPorIdRemoto(idRemoto: Int): Pedido?

    @Query("UPDATE pedidos SET idRemoto = :idRemoto WHERE uuidOperation = :uuid")
    suspend fun actualizarIdRemoto(uuid: String, idRemoto: Int)

    @Query("UPDATE pedidos SET estado = :estado WHERE uuidOperation = :uuid")
    suspend fun actualizarEstado(uuid: String, estado: String)

    @Query("UPDATE pedidos SET estado = :estado WHERE idRemoto = :idRemoto")
    suspend fun actualizarEstadoPorIdRemoto(idRemoto: Int, estado: String)
}
