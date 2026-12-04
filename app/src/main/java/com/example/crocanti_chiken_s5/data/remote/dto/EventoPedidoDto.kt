package com.example.crocanti_chiken_s5.data.remote.dto

data class EventoPedidoDto(
    val id: Long = 0,
    val estado: String = "",
    val fechaHora: String = "",
    val usuarioId: Int? = null,
    val usuarioNombre: String? = null,
    val nota: String = ""
)
