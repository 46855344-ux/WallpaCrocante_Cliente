package com.example.crocanti_chiken_s5.util

import android.content.Context
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Convierte un punto del mapa en una dirección legible. Si el teléfono no
 * tiene servicio de geocodificación, el checkout usa una referencia con las
 * coordenadas para no bloquear el pedido.
 */
object DireccionGeocoder {

    suspend fun resolver(context: Context, latitud: Double, longitud: Double): String? =
        withContext(Dispatchers.IO) {
            val geocoder = Geocoder(context, Locale.getDefault())
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(8_000) {
                        suspendCancellableCoroutine { continuacion ->
                            geocoder.getFromLocation(
                                latitud,
                                longitud,
                                1,
                                object : Geocoder.GeocodeListener {
                                    override fun onGeocode(addresses: MutableList<android.location.Address>) {
                                        if (continuacion.isActive) {
                                            continuacion.resume(formatear(addresses.firstOrNull()))
                                        }
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (continuacion.isActive) continuacion.resume(null)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val direcciones = geocoder.getFromLocation(latitud, longitud, 1).orEmpty()
                    formatear(direcciones.firstOrNull())
                }
            } catch (_: Exception) {
                null
            }
        }

    private fun formatear(direccion: android.location.Address?): String? {
        if (direccion == null) return null
        val linea = direccion.getAddressLine(0)?.trim().orEmpty()
        if (linea.isNotBlank()) return linea

        return listOfNotNull(
            direccion.thoroughfare?.takeIf { it.isNotBlank() },
            direccion.subThoroughfare?.takeIf { it.isNotBlank() },
            direccion.locality?.takeIf { it.isNotBlank() }
        ).joinToString(", ").takeIf { it.isNotBlank() }
    }
}
