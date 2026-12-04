package com.example.crocanti_chiken_s5.data.local.session

import android.content.Context
import com.example.crocanti_chiken_s5.data.remote.TokenStore

/**
 * Sesión del cliente para filtrar su historial y autenticar las
 * peticiones contra la API. Usa SharedPreferences para no agregar
 * dependencias.
 */
class SessionManager(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences("crocanti_sesion_cliente", Context.MODE_PRIVATE)

    fun guardarSesion(
        correo: String,
        nombre: String,
        rol: String,
        token: String? = null
    ) {
        preferences.edit()
            .putString(KEY_CORREO, correo)
            .putString(KEY_NOMBRE, nombre)
            .putString(KEY_ROL, rol)
            .putString(KEY_TOKEN, token.orEmpty())
            .apply()
        TokenStore.actualizar(token)
    }

    fun obtenerCorreo(): String? = preferences.getString(KEY_CORREO, null)

    fun obtenerToken(): String? =
        preferences.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun cerrarSesion() {
        preferences.edit().clear().apply()
        TokenStore.limpiar()
    }

    companion object {
        private const val KEY_CORREO = "usuario_correo"
        private const val KEY_NOMBRE = "usuario_nombre"
        private const val KEY_ROL = "usuario_rol"
        private const val KEY_TOKEN = "usuario_token"
    }
}
