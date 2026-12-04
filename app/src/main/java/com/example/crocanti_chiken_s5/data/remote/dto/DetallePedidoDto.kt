package com.example.crocanti_chiken_s5.data.remote.dto

data class DetallePedidoDto(
    // En GET /api/pedidos Neon puede devolver null si el producto fue
    // eliminado o no existía al registrar el pedido.
    val productoId: Int? = null,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Double
)
