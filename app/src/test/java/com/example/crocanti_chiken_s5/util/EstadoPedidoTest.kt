package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EstadoPedidoTest {

    @Test
    fun `traduce los estados aunque vengan en minusculas y con espacios`() {
        assertEquals("En cocina", EstadoPedido.traducir("  en_cocina "))
        assertEquals("En camino", EstadoPedido.traducir("EN_CAMINO"))
        assertEquals("Entregado y pagado", EstadoPedido.traducir("entregado_pagado"))
    }

    @Test
    fun `un estado desconocido o vacio se muestra como pendiente`() {
        assertEquals("Pendiente", EstadoPedido.traducir(""))
        assertEquals("Pendiente", EstadoPedido.traducir("   "))
    }

    @Test
    fun `el paso de la linea de tiempo avanza con el estado`() {
        assertEquals(0, EstadoPedido.pasoActual("PENDIENTE"))
        assertEquals(1, EstadoPedido.pasoActual("en_cocina"))
        assertEquals(2, EstadoPedido.pasoActual("LISTO"))
        assertEquals(3, EstadoPedido.pasoActual("EN_CAMINO"))
        assertEquals(4, EstadoPedido.pasoActual("ENTREGADO_PAGADO"))
    }

    @Test
    fun `cancelado y no entregado quedan fuera de la linea de tiempo`() {
        assertEquals(-1, EstadoPedido.pasoActual("CANCELADO"))
        assertEquals(-1, EstadoPedido.pasoActual("no_entregado"))
    }

    @Test
    fun `detecta los estados finales`() {
        assertTrue(EstadoPedido.esFinal("ENTREGADO"))
        assertTrue(EstadoPedido.esFinal("entregado_pagado"))
        assertTrue(EstadoPedido.esFinal("CANCELADO"))
        assertTrue(EstadoPedido.esFinal("NO_ENTREGADO"))
        assertFalse(EstadoPedido.esFinal("EN_CAMINO"))
        assertFalse(EstadoPedido.esFinal("LISTO"))
    }
}
