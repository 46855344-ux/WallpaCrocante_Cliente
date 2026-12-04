package com.example.crocanti_chiken_s5.data.repository

import android.content.Context
import com.example.crocanti_chiken_s5.model.DireccionGuardada
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Direcciones frecuentes guardadas en SharedPreferences. No necesitan
 * migración de Room porque son un dato auxiliar del checkout y deben
 * sobrevivir a los reinicios de la aplicación.
 */
class DireccionRepository(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("crocanti_direcciones_cliente", Context.MODE_PRIVATE)

    fun obtener(correo: String?): List<DireccionGuardada> {
        val clave = clavePara(correo)
        return runCatching {
            val crudo = preferences.getString(clave, null) ?: return emptyList()
            val arreglo = JSONArray(crudo)
            buildList {
                for (indice in 0 until arreglo.length()) {
                    val objeto = arreglo.optJSONObject(indice) ?: continue
                    val latitud = objeto.optDouble("latitud", Double.NaN)
                    val longitud = objeto.optDouble("longitud", Double.NaN)
                    if (latitud.isNaN() || longitud.isNaN()) continue
                    add(
                        DireccionGuardada(
                            id = objeto.optString("id").ifBlank { UUID.randomUUID().toString() },
                            etiqueta = objeto.optString("etiqueta", "Casa"),
                            direccion = objeto.optString("direccion"),
                            latitud = latitud,
                            longitud = longitud,
                            telefono = objeto.optString("telefono")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun guardar(correo: String?, direccion: DireccionGuardada): List<DireccionGuardada> {
        val actuales = obtener(correo).toMutableList()
        val existente = actuales.indexOfFirst { it.id == direccion.id }
        if (existente >= 0) {
            actuales[existente] = direccion
        } else {
            actuales.add(0, direccion)
        }
        escribir(correo, actuales)
        return actuales
    }

    fun eliminar(correo: String?, id: String): List<DireccionGuardada> {
        val actuales = obtener(correo).filterNot { it.id == id }
        escribir(correo, actuales)
        return actuales
    }

    private fun escribir(correo: String?, direcciones: List<DireccionGuardada>) {
        val arreglo = JSONArray()
        direcciones.forEach { direccion ->
            arreglo.put(
                JSONObject().apply {
                    put("id", direccion.id)
                    put("etiqueta", direccion.etiqueta)
                    put("direccion", direccion.direccion)
                    put("latitud", direccion.latitud)
                    put("longitud", direccion.longitud)
                    put("telefono", direccion.telefono)
                }
            )
        }
        preferences.edit().putString(clavePara(correo), arreglo.toString()).apply()
    }

    private fun clavePara(correo: String?): String {
        val limpio = correo?.trim()?.lowercase().orEmpty().ifBlank { "invitado" }
        return "direcciones_$limpio"
    }
}
