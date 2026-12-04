package com.example.crocanti_chiken_s5.data.mapper

import com.example.crocanti_chiken_s5.data.local.entities.DetallePedido
import com.example.crocanti_chiken_s5.data.local.entities.Pedido
import com.example.crocanti_chiken_s5.data.remote.dto.DetallePedidoDto
import com.example.crocanti_chiken_s5.data.remote.dto.PedidoDto

fun DetallePedido.toDto(): DetallePedidoDto {
    return DetallePedidoDto(
        productoId = this.productoIdRemoto ?: 0,
        nombreProducto = this.nombreProducto,
        cantidad = this.cantidad,
        precioUnitario = this.precioUnitario
    )
}

fun Pedido.toDto(detalles: List<DetallePedido> = emptyList()): PedidoDto {
    return PedidoDto(
        id = this.idRemoto,
        numeroOrden = this.numeroOrden,
        total = this.total,
        tienda = this.tienda,
        tipoPago = this.tipoPago,
        codigoOperacion = this.codigoOperacion,
        direccionEntrega = this.direccionEntrega,
        estado = this.estado,
        fecha = this.fecha,
        uuidOperation = this.uuidOperation,
        usuarioId = this.usuarioId,
        usuarioCorreo = this.usuarioCorreo,
        tipoEntrega = this.tipoEntrega,
        costoDelivery = this.costoDelivery,
        telefonoEntrega = this.telefonoEntrega,
        latitudEntrega = this.latitudEntrega,
        longitudEntrega = this.longitudEntrega,
        detalles = detalles.map { it.toDto() }
    )
}

fun PedidoDto.toEntity(existingId: Int = 0): Pedido {
    return Pedido(
        // El id local nunca debe ser el id remoto: se conserva el id de Room
        // si el pedido ya existía, o se deja 0 para que Room lo genere.
        id = existingId,
        numeroOrden = this.numeroOrden,
        total = this.total,
        tienda = this.tienda,
        tipoPago = this.tipoPago ?: "Efectivo",
        codigoOperacion = this.codigoOperacion ?: "",
        direccionEntrega = this.direccionEntrega ?: "",
        estado = this.estado,
        fecha = this.fecha,
        uuidOperation = this.uuidOperation ?: "",
        usuarioId = this.usuarioId,
        // GET /api/pedidos devuelve el correo del dueño como clienteCorreo.
        usuarioCorreo = this.clienteCorreo ?: this.usuarioCorreo,
        idRemoto = this.id,
        tipoEntrega = this.tipoEntrega ?: "RECOJO",
        costoDelivery = this.costoDelivery ?: 0.0,
        telefonoEntrega = this.telefonoEntrega ?: "",
        latitudEntrega = this.latitudEntrega,
        longitudEntrega = this.longitudEntrega
    )
}
