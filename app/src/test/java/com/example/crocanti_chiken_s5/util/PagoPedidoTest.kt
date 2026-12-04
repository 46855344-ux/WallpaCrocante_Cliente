package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PagoPedidoTest {

    @Test
    fun `solo se considera pagado cuando el banco lo confirma`() {
        assertTrue(PagoPedido.confirmadoPorBanco("CONFIRMADO", true))
        assertTrue(PagoPedido.confirmadoPorBanco("pagado", true))
        assertFalse(PagoPedido.confirmadoPorBanco("CONFIRMADO", false))
        assertFalse(PagoPedido.confirmadoPorBanco("PENDIENTE", true))
        assertFalse(PagoPedido.confirmadoPorBanco(null, null))
    }

    @Test
    fun `el estado pendiente no se muestra como pagado`() {
        assertEquals(
            "Pendiente de confirmación del banco",
            PagoPedido.etiqueta("PENDIENTE", false)
        )
        assertEquals(
            "QR generado, pendiente de abono",
            PagoPedido.etiqueta("QR_GENERADO", false)
        )
        assertEquals("Pagado", PagoPedido.etiqueta("CONFIRMADO", true))
    }
}
