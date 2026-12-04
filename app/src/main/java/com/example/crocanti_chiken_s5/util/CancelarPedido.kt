package com.example.crocanti_chiken_s5.util

/**
 * Reglas para que el cliente cancele su pedido desde la app.
 * El backend acepta la cancelación mientras el pedido no esté LISTO
 * (después de eso la comida ya está preparada).
 */
object CancelarPedido {

    private val ESTADOS_CANCELABLES = setOf(
        "PENDIENTE",
        "RECIBIDO",
        "EN_COCINA",
        // Estado local de un pedido que aún no ha sido recibido por el local.
        "SINCRONIZADO"
    )

    fun sePuedeCancelar(estado: String): Boolean {
        val normalizado = EstadoPedido.normalizar(estado).ifBlank { "PENDIENTE" }
        return normalizado in ESTADOS_CANCELABLES
    }
}
