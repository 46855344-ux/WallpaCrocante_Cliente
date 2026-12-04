package com.example.crocanti_chiken_s5.data.mapper

import com.example.crocanti_chiken_s5.data.local.entities.Producto
import com.example.crocanti_chiken_s5.data.remote.dto.ProductoDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductoMapperTest {

    private fun dto(
        enPromocion: Boolean = false,
        precio: Double = 10.5,
        disponible: Boolean = true
    ) = ProductoDto(
        id = 7,
        nombre = "Alitas x6",
        categoria = "Pollo",
        precio = precio,
        descripcion = "Seis alitas",
        imagenEmoji = "🍗",
        disponible = disponible,
        enPromocion = enPromocion
    )

    private fun local(enPromocion: Boolean) = Producto(
        id = 3,
        nombre = "Alitas x6",
        categoria = "Pollo",
        precio = 10.5,
        descripcion = "Seis alitas",
        imagenEmoji = "🍗",
        disponible = true,
        enPromocion = enPromocion,
        idRemoto = 7
    )

    @Test
    fun `si el catálogo solo cambia enPromocion no invalida Room`() {
        assertNull(dto(enPromocion = false).reconciliarCon(local(enPromocion = true)))
        assertNull(dto(enPromocion = true).reconciliarCon(local(enPromocion = false)))
    }

    @Test
    fun `conserva la marca de promocion local al actualizar otros campos`() {
        val fila = dto(enPromocion = false, precio = 11.0)
            .reconciliarCon(local(enPromocion = true))

        assertNotNull(fila)
        assertTrue(fila!!.enPromocion)
        assertEquals(3, fila.id)
        assertEquals(11.0, fila.precio, 0.001)
    }

    @Test
    fun `no invalida Room cuando el producto no cambió`() {
        assertNull(dto().reconciliarCon(local(enPromocion = false)))
    }

    @Test
    fun `un producto nuevo entra sin promoción hasta leer la tabla promociones`() {
        val fila = dto(enPromocion = true).reconciliarCon(null)

        assertNotNull(fila)
        assertFalse(fila!!.enPromocion)
        assertEquals(0, fila.id)
        assertEquals(7, fila.idRemoto)
    }

    @Test
    fun `actualiza precio y disponibilidad conservando id local y promoción`() {
        val fila = dto(precio = 9.9, disponible = false)
            .reconciliarCon(local(enPromocion = true))

        assertNotNull(fila)
        assertEquals(3, fila!!.id)
        assertEquals(9.9, fila.precio, 0.001)
        assertFalse(fila.disponible)
        assertTrue(fila.enPromocion)
    }
}
