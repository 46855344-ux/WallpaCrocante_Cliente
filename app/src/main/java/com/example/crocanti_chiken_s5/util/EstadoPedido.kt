package com.example.crocanti_chiken_s5.util

import java.util.Locale

/**
 * Reglas de presentación del estado de un pedido.
 * Se mantienen fuera de Compose para poder probarlas con JUnit.
 */
object EstadoPedido {

    fun normalizar(estado: String): String =
        estado.trim().uppercase(Locale.getDefault())

    fun traducir(estado: String): String {
        return when (normalizar(estado)) {
            "PENDIENTE" -> "Pendiente"
            "RECIBIDO" -> "Recibido"
            "EN_COCINA" -> "En cocina"
            "LISTO" -> "Listo para recoger"
            "EN_CAMINO" -> "En camino"
            "ENTREGADO" -> "Entregado"
            "ENTREGADO_PAGADO" -> "Entregado y pagado"
            "PAGADO" -> "Pagado"
            "NO_ENTREGADO" -> "No entregado"
            "CANCELADO" -> "Cancelado"
            "SINCRONIZADO" -> "Sincronizado"
            "COMPLETADO" -> "Completado"
            "CONFIRMADO" -> "Confirmado"
            "QR_GENERADO" -> "QR generado"
            "EVIDENCIA" -> "Foto de entrega"
            else -> estado.ifBlank { "Pendiente" }
        }
    }

    /**
     * Posición dentro de la línea de tiempo:
     * 0 recibido, 1 cocina, 2 listo, 3 en camino, 4 entregado.
     * -1 cuando el pedido fue cancelado o no se entregó.
     */
    fun pasoActual(estado: String): Int {
        return when (normalizar(estado)) {
            "PENDIENTE", "RECIBIDO" -> 0
            "EN_COCINA" -> 1
            "LISTO" -> 2
            "EN_CAMINO" -> 3
            else -> when {
                normalizar(estado).startsWith("ENTREGADO") -> 4
                normalizar(estado) == "COMPLETADO" -> 4
                normalizar(estado) == "CANCELADO" ||
                normalizar(estado) == "NO_ENTREGADO" -> -1
                else -> 0
            }
        }
    }

    fun esFinal(estado: String): Boolean {
        val normalizado = normalizar(estado)
        return normalizado.startsWith("ENTREGADO") ||
            normalizado == "CANCELADO" ||
            normalizado == "NO_ENTREGADO" ||
            normalizado == "COMPLETADO"
    }
}
