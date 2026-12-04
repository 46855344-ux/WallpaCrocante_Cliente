package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.crocanti_chiken_s5.data.local.entities.DetallePedido

@Dao
interface DetallePedidoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(detalles: List<DetallePedido>)

    @Query("SELECT * FROM detalle_pedido WHERE pedidoId = :pedidoId ORDER BY id ASC")
    suspend fun obtenerPorPedido(pedidoId: Int): List<DetallePedido>

    @Query("DELETE FROM detalle_pedido WHERE pedidoId = :pedidoId")
    suspend fun eliminarPorPedido(pedidoId: Int)
}
