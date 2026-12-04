package com.example.crocanti_chiken_s5.data.remote.dto

data class ComboSugeridoDto(
    val id: Int = 0,
    val nombre: String = "",
    val precio: Double = 0.0,
    val imagenEmoji: String = "🍗",
    val confianza: Double = 0.0,
    val lift: Double = 0.0
)

data class CalificacionDto(
    val id: Int = 0,
    val pedidoId: Int = 0,
    val estrellas: Int = 0,
    val comentario: String = "",
    val creadoEn: String? = null
)

data class CalificarPedidoRequest(
    val estrellas: Int,
    val comentario: String = ""
)
