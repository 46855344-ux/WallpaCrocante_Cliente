package com.example.crocanti_chiken_s5.state

import com.example.crocanti_chiken_s5.data.local.entities.CarritoItem
import com.example.crocanti_chiken_s5.data.local.entities.Pedido
import com.example.crocanti_chiken_s5.data.remote.dto.ComboSugeridoDto
import com.example.crocanti_chiken_s5.model.DireccionGuardada

data class CarritoUiState(
    val items: List<CarritoItem> = emptyList(),
    val subtotal: Double = 0.0,
    val costoDelivery: Double = 0.0,
    val total: Double = 0.0,
    val tiendaSeleccionada: String = "",
    val tipoEntrega: String = "RECOJO",
    val tipoPago: String = "Efectivo",
    val direccionEntrega: String = "",
    val telefonoEntrega: String = "",
    val direccionesGuardadas: List<DireccionGuardada> = emptyList(),
    val direccionSeleccionadaId: String? = null,
    val latitudEntrega: Double? = null,
    val longitudEntrega: Double? = null,
    val distanciaKm: Double? = null,
    val fueraZona: Boolean = false,
    val mensajeZona: String? = null,
    val confirmandoPedido: Boolean = false,
    val pedidoConfirmado: Pedido? = null,
    val sugerencias: List<ComboSugeridoDto> = emptyList()
)
