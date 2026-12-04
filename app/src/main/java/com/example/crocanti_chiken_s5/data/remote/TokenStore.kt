package com.example.crocanti_chiken_s5.data.remote

/**
 * Token JWT de la sesión actual.
 * Se mantiene en memoria y se restaura desde SessionManager al iniciar la app.
 */
object TokenStore {

    @Volatile
    var token: String? = null
        private set

    fun actualizar(valor: String?) {
        token = valor?.takeIf { it.isNotBlank() }
    }

    fun limpiar() {
        token = null
    }

    fun hayToken(): Boolean = !token.isNullOrBlank()
}
