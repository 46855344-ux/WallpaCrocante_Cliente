package com.example.crocanti_chiken_s5.data.remote.dto

/**
 * Ubicación actual del repartidor asignado a un pedido en camino.
 * El backend solo la expone al dueño del pedido y mientras la entrega
 * está en curso.
 */
data class UbicacionRepartidorDto(
    val disponible: Boolean = false,
    val pedidoId: Int = 0,
    val estado: String = "",
    val repartidorNombre: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val actualizadoEn: String? = null,
    val distanciaKm: Double? = null,
    val motivo: String? = null
)
