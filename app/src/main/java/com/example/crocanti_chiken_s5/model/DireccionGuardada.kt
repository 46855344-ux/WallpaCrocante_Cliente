package com.example.crocanti_chiken_s5.model

/**
 * Dirección frecuente del cliente. Se guarda en el dispositivo para poder
 * reutilizarla en el checkout sin depender de la conexión.
 */
data class DireccionGuardada(
    val id: String,
    val etiqueta: String,
    val direccion: String,
    val latitud: Double,
    val longitud: Double,
    val telefono: String = ""
)
