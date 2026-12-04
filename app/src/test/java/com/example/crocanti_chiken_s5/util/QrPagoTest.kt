package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrPagoTest {

    @Test
    fun `parsea el payload del Banco Andino`() {
        val info = QrPago.parsear("BANCO-ANDINO|REF-123|45.90|ORD-823829")

        assertEquals("REF-123", info?.referencia)
        assertEquals("45.90", info?.monto)
        assertEquals("ORD-823829", info?.numeroOrden)
    }

    @Test
    fun `acepta minúsculas y espacios`() {
        val info = QrPago.parsear(" banco-andino | REF-9 | 10.00 | ORD-1 ")

        assertEquals("REF-9", info?.referencia)
        assertEquals("ORD-1", info?.numeroOrden)
    }

    @Test
    fun `rechaza QR de otro banco o formato`() {
        assertNull(QrPago.parsear("OTRO-BANCO|REF|10.00|ORD-1"))
        assertNull(QrPago.parsear("BANCO-ANDINO|REF"))
        assertNull(QrPago.parsear("BANCO-ANDINO|REF|monto|ORD-1"))
        assertNull(QrPago.parsear(null))
        assertNull(QrPago.parsear(""))
    }
}
