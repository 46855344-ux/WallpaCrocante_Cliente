package com.example.crocanti_chiken_s5.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pedidos")
data class Pedido(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val numeroOrden: String,
    val total: Double,
    val tienda: String,
    val tipoPago: String = "Efectivo",
    val codigoOperacion: String = "",
    val direccionEntrega: String = "",
    val estado: String = "PENDIENTE",
    val fecha: String = "",
    val uuidOperation: String = "",
    val usuarioId: Int? = null,
    val usuarioCorreo: String? = null,
    val idRemoto: Int? = null,
    val tipoEntrega: String = "RECOJO",
    val costoDelivery: Double = 0.0,
    val telefonoEntrega: String = "",
    val latitudEntrega: Double? = null,
    val longitudEntrega: Double? = null
)
