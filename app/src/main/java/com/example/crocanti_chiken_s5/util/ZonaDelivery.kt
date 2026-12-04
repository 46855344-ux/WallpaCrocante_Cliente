package com.example.crocanti_chiken_s5.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Reglas de la zona de reparto. El delivery solo se ofrece cuando la
 * dirección marcada está a 5 km o menos de la tienda de despacho.
 *
 * Las coordenadas coinciden con las tiendas sembradas por la migración
 * `008_mapa_eta.sql`, de modo que el cliente puede validar la zona incluso
 * sin conexión antes de registrar el pedido.
 */
data class TiendaCrocanti(
    val nombre: String,
    val latitud: Double,
    val longitud: Double
)

data class ResultadoZona(
    val tienda: TiendaCrocanti?,
    val distanciaKm: Double?,
    val dentroZona: Boolean
) {
    val fueraZona: Boolean get() = distanciaKm != null && !dentroZona
}

object ZonaDelivery {

    const val RADIO_KM = 5.0

    val TIENDAS = listOf(
        TiendaCrocanti("Tienda Chiclayo Centro", -6.7714000, -79.8409000),
        TiendaCrocanti("Tienda Chiclayo Norte", -6.7500000, -79.8400000),
        TiendaCrocanti("Tienda Chiclayo Sur", -6.7900000, -79.8400000)
    )

    fun tienda(nombre: String): TiendaCrocanti? {
        val buscado = nombre.trim().lowercase()
        return TIENDAS.firstOrNull { it.nombre.trim().lowercase() == buscado }
    }

    fun distanciaKm(
        latitudOrigen: Double,
        longitudOrigen: Double,
        latitudDestino: Double,
        longitudDestino: Double
    ): Double {
        val radioTierra = 6371.0
        val dLat = Math.toRadians(latitudDestino - latitudOrigen)
        val dLng = Math.toRadians(longitudDestino - longitudOrigen)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitudOrigen)) *
            cos(Math.toRadians(latitudDestino)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return redondear(radioTierra * c)
    }

    fun evaluar(
        nombreTienda: String,
        latitudDestino: Double?,
        longitudDestino: Double?
    ): ResultadoZona {
        val tienda = tienda(nombreTienda) ?: return ResultadoZona(null, null, true)
        if (latitudDestino == null || longitudDestino == null) {
            return ResultadoZona(tienda, null, false)
        }
        val distancia = distanciaKm(
            tienda.latitud,
            tienda.longitud,
            latitudDestino,
            longitudDestino
        )
        return ResultadoZona(
            tienda = tienda,
            distanciaKm = distancia,
            dentroZona = distancia <= RADIO_KM
        )
    }

    fun redondear(valor: Double): Double = Math.round(valor * 100.0) / 100.0
}
