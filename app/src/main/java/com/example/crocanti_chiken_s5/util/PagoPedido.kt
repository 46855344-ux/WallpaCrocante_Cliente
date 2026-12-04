package com.example.crocanti_chiken_s5.util

import java.util.Locale

/**
 * El estado de pago que muestra el cliente proviene exclusivamente de la
 * API. La app nunca marca un pedido como pagado por una acción local: solo
 * cuando el núcleo del Banco Andino confirma el abono.
 */
object PagoPedido {

    private val ESTADOS_CONFIRMADOS = setOf("CONFIRMADO", "PAGADO")

    fun normalizar(estado: String?): String =
        estado?.trim()?.uppercase(Locale.getDefault()).orEmpty()

    fun confirmadoPorBanco(estadoPago: String?, bancoConfirmado: Boolean?): Boolean {
        val estado = normalizar(estadoPago)
        return estado in ESTADOS_CONFIRMADOS && bancoConfirmado == true
    }

    fun etiqueta(estadoPago: String?, bancoConfirmado: Boolean?): String {
        if (confirmadoPorBanco(estadoPago, bancoConfirmado)) return "Pagado"
        val estado = normalizar(estadoPago)
        return when (estado) {
            "QR_GENERADO" -> "QR generado, pendiente de abono"
            "PENDIENTE", "" -> "Pendiente de confirmación del banco"
            "RECHAZADO", "ANULADO", "EXPIRADO" -> "Pago no confirmado"
            else -> "${EstadoPedido.traducir(estado)} (pendiente del banco)"
        }
    }
}
