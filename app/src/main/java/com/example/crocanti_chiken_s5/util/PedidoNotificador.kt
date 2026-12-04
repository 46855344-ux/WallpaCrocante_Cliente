package com.example.crocanti_chiken_s5.util

import android.content.Context
import com.example.crocanti_chiken_s5.data.local.entities.Pedido

/**
 * Compara los pedidos de Room entre sincronizaciones y muestra una
 * notificación local cuando cambia el estado de un pedido.
 */
class PedidoNotificador(private val context: Context) {

    private val estadosAnteriores = mutableMapOf<Int, String>()

    fun observar(pedidos: List<Pedido>) {
        pedidos.forEach { pedido ->
            val estadoActual = pedido.estado.uppercase()
            val anterior = estadosAnteriores[pedido.id]

            if (anterior != null && anterior != estadoActual) {
                NotificationHelper.mostrar(
                    context,
                    pedido.id + 1000,
                    "Crocanti Chicken",
                    mensaje(pedido.numeroOrden, estadoActual)
                )
            }
            estadosAnteriores[pedido.id] = estadoActual
        }

        val idsActuales = pedidos.map { it.id }.toSet()
        estadosAnteriores.keys.retainAll(idsActuales)
    }

    private fun mensaje(numeroOrden: String, estado: String): String = when {
        estado.startsWith("EN_CAMINO") ->
            "Tu pedido $numeroOrden va en camino."
        estado.startsWith("ENTREGADO") ->
            "Tu pedido $numeroOrden fue entregado. ¡Buen provecho!"
        estado == "LISTO" ->
            "Tu pedido $numeroOrden está listo."
        estado == "EN_COCINA" ->
            "Tu pedido $numeroOrden está en preparación."
        estado == "CANCELADO" ->
            "Tu pedido $numeroOrden fue cancelado."
        estado == "PENDIENTE" ->
            "Tu pedido $numeroOrden fue recibido."
        else ->
            "Tu pedido $numeroOrden cambió a $estado."
    }
}
