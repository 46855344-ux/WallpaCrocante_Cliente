package com.example.crocanti_chiken_s5.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonaDeliveryTest {

    @Test
    fun `la misma ubicacion tiene distancia cero`() {
        val distancia = ZonaDelivery.distanciaKm(-6.7714, -79.8409, -6.7714, -79.8409)
        assertEquals(0.0, distancia, 0.001)
    }

    @Test
    fun `una direccion cercana queda dentro de la zona`() {
        val resultado = ZonaDelivery.evaluar(
            "Tienda Chiclayo Centro",
            -6.7780,
            -79.8450
        )
        assertTrue(resultado.dentroZona)
        assertFalse(resultado.fueraZona)
        assertEquals(0.87, resultado.distanciaKm ?: 0.0, 0.15)
    }

    @Test
    fun `una direccion a mas de 5 km queda fuera de la zona`() {
        val resultado = ZonaDelivery.evaluar(
            "Tienda Chiclayo Centro",
            -6.9000,
            -79.9000
        )
        assertFalse(resultado.dentroZona)
        assertTrue(resultado.fueraZona)
        assertTrue((resultado.distanciaKm ?: 0.0) > 5.0)
    }

    @Test
    fun `sin coordenadas no se puede validar el delivery`() {
        val resultado = ZonaDelivery.evaluar("Tienda Chiclayo Centro", null, null)
        assertFalse(resultado.dentroZona)
        assertFalse(resultado.fueraZona)
        assertEquals(null, resultado.distanciaKm)
    }

    @Test
    fun `encuentra las tiendas por nombre`() {
        assertEquals("Tienda Chiclayo Norte", ZonaDelivery.tienda("Tienda Chiclayo Norte")?.nombre)
        assertEquals(null, ZonaDelivery.tienda("Tienda inexistente"))
    }
}
