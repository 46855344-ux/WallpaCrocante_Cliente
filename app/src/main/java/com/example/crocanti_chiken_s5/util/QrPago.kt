package com.example.crocanti_chiken_s5.util

/**
 * Payload esperado del QR de cobro:
 * BANCO-ANDINO|referencia|monto|numero_orden
 */
data class QrPagoInfo(
    val referencia: String,
    val monto: String,
    val numeroOrden: String
)

object QrPago {

    private const val BANCO = "BANCO-ANDINO"

    fun parsear(contenido: String?): QrPagoInfo? {
        if (contenido.isNullOrBlank()) return null
        val partes = contenido.trim().split("|")
        if (partes.size < 4) return null
        if (!partes[0].trim().equals(BANCO, ignoreCase = true)) return null

        val referencia = partes[1].trim()
        val monto = partes[2].trim()
        val numeroOrden = partes[3].trim()
        if (referencia.isBlank() || numeroOrden.isBlank()) return null
        if (monto.toDoubleOrNull() == null) return null

        return QrPagoInfo(
            referencia = referencia,
            monto = monto,
            numeroOrden = numeroOrden
        )
    }
}
