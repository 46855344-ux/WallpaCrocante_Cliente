package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CancelarPedidoTest {

    @Test
    fun `se puede cancelar mientras el pedido no este listo`() {
        assertTrue(CancelarPedido.sePuedeCancelar("PENDIENTE"))
        assertTrue(CancelarPedido.sePuedeCancelar(" recibido "))
        assertTrue(CancelarPedido.sePuedeCancelar("en_cocina"))
        assertTrue(CancelarPedido.sePuedeCancelar("SINCRONIZADO"))
    }

    @Test
    fun `no se puede cancelar cuando ya esta listo en camino o entregado`() {
        assertFalse(CancelarPedido.sePuedeCancelar("LISTO"))
        assertFalse(CancelarPedido.sePuedeCancelar("EN_CAMINO"))
        assertFalse(CancelarPedido.sePuedeCancelar("ENTREGADO"))
        assertFalse(CancelarPedido.sePuedeCancelar("ENTREGADO_PAGADO"))
    }

    @Test
    fun `un estado vacio se trata como pendiente y cancelado no se repite`() {
        assertTrue(CancelarPedido.sePuedeCancelar(""))
        assertFalse(CancelarPedido.sePuedeCancelar("CANCELADO"))
        assertFalse(CancelarPedido.sePuedeCancelar("NO_ENTREGADO"))
    }
}
