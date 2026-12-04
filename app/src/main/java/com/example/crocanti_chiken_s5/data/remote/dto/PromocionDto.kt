package com.example.crocanti_chiken_s5.data.remote.dto

data class PromocionDto(
    val id: Int = 0,
    val productoId: Int,
    val descuentoPorcentaje: Double = 0.0,
    val activa: Boolean = true
)
