package com.example.crocanti_chiken_s5.data.remote.dto

/** Respuesta de POST /api/pedidos/{id}/cancelar. */
data class CancelarPedidoResponseDto(
    val ok: Boolean = true,
    val id: Int? = null,
    val estado: String = "CANCELADO",
    val sinCambios: Boolean = false
)
