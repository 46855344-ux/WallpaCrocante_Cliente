package com.example.crocanti_chiken_s5.data.remote.dto

data class ProductoDto(
    val id: Int,
    val nombre: String,
    val categoria: String,
    val precio: Double,
    val descripcion: String?,
    val imagenEmoji: String?,
    val disponible: Boolean?,
    val enPromocion: Boolean?
)
