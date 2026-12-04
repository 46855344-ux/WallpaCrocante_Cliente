package com.example.crocanti_chiken_s5.data.repository

import com.example.crocanti_chiken_s5.data.local.dao.DetallePedidoDao
import com.example.crocanti_chiken_s5.data.local.dao.OperacionPendienteDao
import com.example.crocanti_chiken_s5.data.local.dao.PedidoDao
import com.example.crocanti_chiken_s5.data.local.entities.DetallePedido
import com.example.crocanti_chiken_s5.data.local.entities.OperacionPendienteEntity
import com.example.crocanti_chiken_s5.data.local.entities.Pedido
import androidx.room.withTransaction
import com.example.crocanti_chiken_s5.data.local.AppDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PedidoRepository(
    private val database: AppDatabase,
    private val pedidoDao: PedidoDao,
    private val detallePedidoDao: DetallePedidoDao,
    private val operacionPendienteDao: OperacionPendienteDao
) {

    suspend fun registrarPedido(pedido: Pedido, detalles: List<DetallePedido>): Pedido {
        val uuid = if (pedido.uuidOperation.isBlank()) UUID.randomUUID().toString() else pedido.uuidOperation
        val pedidoConUuid = pedido.copy(uuidOperation = uuid)

        // RF12: cabecera, líneas y operación pendiente en una sola transacción.
        val pedidoId = database.withTransaction {
            val id = pedidoDao.registrarPedido(pedidoConUuid).toInt()

            if (id > 0 && detalles.isNotEmpty()) {
                detallePedidoDao.insertarTodos(detalles.map { it.copy(pedidoId = id) })
            }

            operacionPendienteDao.insertar(
                OperacionPendienteEntity(
                    uuidOperation = uuid,
                    tipoOperacion = "CREAR_PEDIDO",
                    payloadJson = construirPayload(pedidoConUuid, detalles),
                    estado = "PENDIENTE"
                )
            )
            id
        }

        return pedidoConUuid.copy(id = pedidoId)
    }

    fun obtenerPedidos(): Flow<List<Pedido>> = pedidoDao.obtenerPedidos()

    suspend fun obtenerPedidoPorId(id: Int): Pedido? = pedidoDao.obtenerPedidoPorId(id)

    private fun construirPayload(pedido: Pedido, detalles: List<DetallePedido>): String {
        return JSONObject().apply {
            put("numeroOrden", pedido.numeroOrden)
            put("total", pedido.total)
            put("tienda", pedido.tienda)
            put("tipoPago", pedido.tipoPago)
            put("codigoOperacion", pedido.codigoOperacion)
            put("direccionEntrega", pedido.direccionEntrega)
            put("estado", pedido.estado)
            put("fecha", pedido.fecha)
            put("usuarioId", pedido.usuarioId ?: JSONObject.NULL)
            put("usuarioCorreo", pedido.usuarioCorreo ?: JSONObject.NULL)
            put("tipoEntrega", pedido.tipoEntrega)
            put("costoDelivery", pedido.costoDelivery)
            put("telefonoEntrega", pedido.telefonoEntrega)
            put("latitudEntrega", pedido.latitudEntrega ?: JSONObject.NULL)
            put("longitudEntrega", pedido.longitudEntrega ?: JSONObject.NULL)
            put("detalles", JSONArray().apply {
                detalles.forEach { detalle ->
                    put(JSONObject().apply {
                        put("productoId", detalle.productoIdRemoto ?: 0)
                        put("nombreProducto", detalle.nombreProducto)
                        put("cantidad", detalle.cantidad)
                        put("precioUnitario", detalle.precioUnitario)
                    })
                }
            })
        }.toString()
    }
}
