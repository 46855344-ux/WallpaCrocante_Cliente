package com.example.crocanti_chiken_s5.data.mapper

import com.example.crocanti_chiken_s5.data.local.entities.Producto
import com.example.crocanti_chiken_s5.data.remote.dto.ProductoDto

fun ProductoDto.toEntity(): Producto {
    return Producto(
        id = 0,
        nombre = this.nombre,
        categoria = this.categoria,
        precio = this.precio,
        descripcion = this.descripcion ?: "",
        imagenEmoji = this.imagenEmoji ?: "🍗",
        disponible = this.disponible ?: true,
        enPromocion = this.enPromocion ?: false,
        idRemoto = this.id
    )
}

fun Producto.toDto(): ProductoDto {
    return ProductoDto(
        id = this.idRemoto ?: 0,
        nombre = this.nombre,
        categoria = this.categoria,
        precio = this.precio,
        descripcion = this.descripcion,
        imagenEmoji = this.imagenEmoji,
        disponible = this.disponible,
        enPromocion = this.enPromocion
    )
}

/**
 * Combina el producto remoto con la fila local conservando su id y su marca
 * de promoción. La tabla `promociones` es la única fuente de verdad para el
 * distintivo de promo; `productos.en_promocion` puede estar desactualizado.
 *
 * Devuelve null cuando la fila local ya tiene exactamente los mismos datos,
 * para no invalidar la consulta de Room en cada sincronización.
 */
fun ProductoDto.reconciliarCon(existente: Producto?): Producto? {
    val entidad = toEntity()

    val fila = if (existente != null) {
        entidad.copy(id = existente.id, enPromocion = existente.enPromocion)
    } else {
        // La promoción se activa después, al descargar /api/promociones.
        entidad.copy(enPromocion = false)
    }

    val sinCambios = existente != null &&
        existente.copy(id = 0) == fila.copy(id = 0)
    return if (sinCambios) null else fila
}
