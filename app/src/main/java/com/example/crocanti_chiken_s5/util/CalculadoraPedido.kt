package com.example.crocanti_chiken_s5.util

/**
 * Cálculos del carrito. Se aíslan del ViewModel para poder probarlos
 * sin Android ni corrutinas.
 */
object CalculadoraPedido {

    const val COSTO_DELIVERY = 5.0

    fun esDelivery(tipoEntrega: String): Boolean =
        tipoEntrega.trim().uppercase() == "DELIVERY"

    fun costoEnvio(tipoEntrega: String): Double =
        if (esDelivery(tipoEntrega)) COSTO_DELIVERY else 0.0

    fun total(subtotal: Double, tipoEntrega: String): Double =
        redondear(subtotal + costoEnvio(tipoEntrega))

    fun redondear(valor: Double): Double =
        Math.round(valor * 100.0) / 100.0
}
