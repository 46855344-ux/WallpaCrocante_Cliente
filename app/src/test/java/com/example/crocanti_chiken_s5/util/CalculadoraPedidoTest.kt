package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculadoraPedidoTest {

    @Test
    fun `reconoce el tipo de entrega sin importar mayusculas`() {
        assertTrue(CalculadoraPedido.esDelivery("delivery"))
        assertTrue(CalculadoraPedido.esDelivery(" DELIVERY "))
        assertFalse(CalculadoraPedido.esDelivery("RECOJO"))
    }

    @Test
    fun `solo el delivery cobra envio`() {
        assertEquals(5.0, CalculadoraPedido.costoEnvio("DELIVERY"), 0.001)
        assertEquals(0.0, CalculadoraPedido.costoEnvio("RECOJO"), 0.001)
    }

    @Test
    fun `el total suma el envio cuando es delivery`() {
        assertEquals(25.0, CalculadoraPedido.total(20.0, "DELIVERY"), 0.001)
        assertEquals(20.0, CalculadoraPedido.total(20.0, "RECOJO"), 0.001)
    }

    @Test
    fun `redondea a dos decimales`() {
        assertEquals(25.56, CalculadoraPedido.redondear(25.555), 0.001)
        assertEquals(10.0, CalculadoraPedido.redondear(10.0), 0.001)
    }
}
