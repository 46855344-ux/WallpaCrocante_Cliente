package com.example.crocanti_chiken_s5.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.crocanti_chiken_s5.data.local.entities.CarritoItem
import com.example.crocanti_chiken_s5.data.local.entities.DetallePedido
import com.example.crocanti_chiken_s5.data.local.entities.Pedido
import com.example.crocanti_chiken_s5.data.local.entities.Producto
import com.example.crocanti_chiken_s5.data.local.entities.Usuario
import com.example.crocanti_chiken_s5.data.remote.api.ApiService
import com.example.crocanti_chiken_s5.data.remote.dto.ComboSugeridoDto
import com.example.crocanti_chiken_s5.data.repository.CarritoRepository
import com.example.crocanti_chiken_s5.data.repository.DireccionRepository
import com.example.crocanti_chiken_s5.data.repository.PedidoRepository
import com.example.crocanti_chiken_s5.data.repository.ProductoRepository
import com.example.crocanti_chiken_s5.data.repository.SyncRepository
import com.example.crocanti_chiken_s5.model.DireccionGuardada
import com.example.crocanti_chiken_s5.state.CarritoUiState
import com.example.crocanti_chiken_s5.util.CalculadoraPedido
import com.example.crocanti_chiken_s5.util.TiendaCrocanti
import com.example.crocanti_chiken_s5.util.ZonaDelivery
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CarritoViewModel(
    private val carritoRepo: CarritoRepository,
    private val pedidoRepo: PedidoRepository,
    private val productoRepo: ProductoRepository,
    private val syncRepository: SyncRepository,
    private val apiService: ApiService,
    private val direccionRepository: DireccionRepository
) : ViewModel() {

    var uiState by mutableStateOf(CarritoUiState())
        private set

    private var usuarioActual: Usuario? = null
    private var sugerenciasJob: Job? = null

    fun establecerUsuario(usuario: Usuario) {
        usuarioActual = usuario
        cargarDirecciones()
    }

    init {
        observarCarrito()
    }

    private fun observarCarrito() {
        viewModelScope.launch {
            carritoRepo.obtenerItems().collectLatest { items ->
                val subtotalCalculado = items.sumOf { it.precio * it.cantidad }
                val delivery = CalculadoraPedido.costoEnvio(uiState.tipoEntrega)
                uiState = uiState.copy(
                    items = items,
                    subtotal = CalculadoraPedido.redondear(subtotalCalculado),
                    costoDelivery = delivery,
                    total = CalculadoraPedido.total(subtotalCalculado, uiState.tipoEntrega)
                )

                sugerenciasJob?.cancel()
                sugerenciasJob = viewModelScope.launch {
                    actualizarSugerencias(items)
                }
            }
        }
    }

    private fun cargarDirecciones() {
        val direcciones = direccionRepository.obtener(usuarioActual?.correo)
        uiState = uiState.copy(direccionesGuardadas = direcciones)
    }

    private suspend fun actualizarSugerencias(items: List<CarritoItem>) {
        if (items.isEmpty()) {
            uiState = uiState.copy(sugerencias = emptyList())
            return
        }
        val idsRemotos = items
            .mapNotNull { productoRepo.getProductoPorId(it.productoId)?.idRemoto }
            .distinct()
        if (idsRemotos.isEmpty()) {
            uiState = uiState.copy(sugerencias = emptyList())
            return
        }
        try {
            val response = apiService.obtenerCombos(idsRemotos.joinToString(","))
            if (response.isSuccessful) {
                uiState = uiState.copy(sugerencias = response.body().orEmpty())
            }
        } catch (_: Exception) {
            // Si falla la sugerencia, el carrito sigue funcionando.
        }
    }

    fun agregarSugerencia(sugerido: ComboSugeridoDto) {
        viewModelScope.launch {
            val producto = productoRepo.getProductoPorIdRemoto(sugerido.id)
            if (producto != null) {
                agregarProducto(producto)
            }
        }
    }

    fun agregarProducto(producto: Producto) {
        viewModelScope.launch {
            val existe = uiState.items.find { it.productoId == producto.id }
            if (existe != null) {
                carritoRepo.aumentarCantidad(producto.id)
            } else {
                carritoRepo.agregarItem(
                    CarritoItem(
                        productoId = producto.id,
                        nombre = producto.nombre,
                        precio = producto.precio,
                        cantidad = 1
                    )
                )
            }
        }
    }

    fun aumentarCantidad(productoId: Int) {
        viewModelScope.launch { carritoRepo.aumentarCantidad(productoId) }
    }

    fun disminuirCantidad(productoId: Int) {
        viewModelScope.launch { carritoRepo.disminuirCantidad(productoId) }
    }

    fun eliminarProducto(productoId: Int) {
        viewModelScope.launch { carritoRepo.eliminarItem(productoId) }
    }

    fun seleccionarTienda(tienda: String) {
        val actualizado = uiState.copy(tiendaSeleccionada = tienda)
        uiState = recalcularZona(actualizado)
    }

    fun seleccionarTipoEntrega(tipo: String) {
        val normalizado = if (tipo == "DELIVERY") "DELIVERY" else "RECOJO"

        if (normalizado == "DELIVERY" && uiState.fueraZona) {
            uiState = uiState.copy(mensajeZona = mensajeFueraZona())
            return
        }

        // En delivery no se elige tienda en pantalla, pero el pedido necesita
        // una tienda de origen: se usa la primera como sede de despacho.
        val tienda = if (normalizado == "DELIVERY" && uiState.tiendaSeleccionada.isBlank()) {
            getTiendas().first()
        } else {
            uiState.tiendaSeleccionada
        }

        val actualizado = uiState.copy(
            tipoEntrega = normalizado,
            tiendaSeleccionada = tienda
        )
        uiState = recalcularZona(actualizado, normalizado)
    }

    fun actualizarDireccion(direccion: String) {
        // La dirección visible se puede escribir o ajustar, pero la zona se
        // valida siempre con las coordenadas elegidas en el mapa o guardadas.
        uiState = uiState.copy(
            direccionEntrega = direccion,
            direccionSeleccionadaId = null
        )
    }

    fun actualizarTelefono(telefono: String) {
        uiState = uiState.copy(telefonoEntrega = telefono)
    }

    fun seleccionarDireccionGuardada(id: String) {
        val direccion = uiState.direccionesGuardadas.firstOrNull { it.id == id } ?: return
        val actualizado = uiState.copy(
            direccionSeleccionadaId = direccion.id,
            direccionEntrega = direccion.direccion,
            latitudEntrega = direccion.latitud,
            longitudEntrega = direccion.longitud,
            telefonoEntrega = uiState.telefonoEntrega.ifBlank { direccion.telefono }
        )
        uiState = recalcularZona(actualizado)
    }

    fun actualizarUbicacionEntrega(latitud: Double, longitud: Double, direccion: String) {
        val actualizado = uiState.copy(
            direccionEntrega = direccion,
            direccionSeleccionadaId = null,
            latitudEntrega = latitud,
            longitudEntrega = longitud
        )
        uiState = recalcularZona(actualizado)
    }

    /**
     * Guarda la dirección marcada en el mapa para reutilizarla en próximos
     * pedidos. Devuelve false si todavía no hay un punto seleccionado.
     */
    fun guardarDireccionActual(etiqueta: String): Boolean {
        val latitud = uiState.latitudEntrega ?: return false
        val longitud = uiState.longitudEntrega ?: return false
        val direccion = uiState.direccionEntrega.trim().ifBlank {
            String.format(Locale.getDefault(), "Ubicación %.5f, %.5f", latitud, longitud)
        }
        val id = uiState.direccionSeleccionadaId ?: UUID.randomUUID().toString()
        val guardada = DireccionGuardada(
            id = id,
            etiqueta = etiqueta.trim().ifBlank { "Dirección" },
            direccion = direccion,
            latitud = latitud,
            longitud = longitud,
            telefono = uiState.telefonoEntrega.trim()
        )
        val lista = direccionRepository.guardar(usuarioActual?.correo, guardada)
        uiState = uiState.copy(
            direccionesGuardadas = lista,
            direccionSeleccionadaId = id
        )
        return true
    }

    fun eliminarDireccionGuardada(id: String) {
        val lista = direccionRepository.eliminar(usuarioActual?.correo, id)
        uiState = uiState.copy(
            direccionesGuardadas = lista,
            direccionSeleccionadaId = uiState.direccionSeleccionadaId
                ?.takeUnless { it == id }
        )
    }

    fun seleccionarTipoPago(tipo: String) {
        val normalizado = if (tipo.uppercase().contains("QR")) "QR" else "Efectivo"
        uiState = uiState.copy(tipoPago = normalizado)
    }

    fun confirmarPedido(): String? {
        if (uiState.items.isEmpty() || uiState.confirmandoPedido) return null

        val esDelivery = uiState.tipoEntrega == "DELIVERY"
        if (!esDelivery && uiState.tiendaSeleccionada.isBlank()) return null
        if (esDelivery) {
            if (uiState.direccionEntrega.isBlank()) return null
            if (uiState.telefonoEntrega.isBlank()) return null
            val latitud = uiState.latitudEntrega ?: return null
            val longitud = uiState.longitudEntrega ?: return null
            if (uiState.fueraZona) {
                uiState = uiState.copy(mensajeZona = mensajeFueraZona())
                return null
            }
            val zona = ZonaDelivery.evaluar(uiState.tiendaSeleccionada, latitud, longitud)
            if (zona.fueraZona) return null
        }

        val numeroOrden = "ORD-${System.currentTimeMillis().toString().takeLast(6)}"
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val items = uiState.items
        val costoDelivery = CalculadoraPedido.costoEnvio(uiState.tipoEntrega)
        val tiendaFinal = uiState.tiendaSeleccionada.ifBlank { getTiendas().first() }

        val pedido = Pedido(
            numeroOrden = numeroOrden,
            total = CalculadoraPedido.total(uiState.subtotal, uiState.tipoEntrega),
            tienda = tiendaFinal,
            fecha = fecha,
            usuarioId = usuarioActual?.idRemoto,
            usuarioCorreo = usuarioActual?.correo,
            tipoEntrega = uiState.tipoEntrega,
            tipoPago = uiState.tipoPago,
            costoDelivery = costoDelivery,
            direccionEntrega = if (esDelivery) uiState.direccionEntrega.trim() else "",
            telefonoEntrega = if (esDelivery) uiState.telefonoEntrega.trim() else "",
            latitudEntrega = if (esDelivery) uiState.latitudEntrega else null,
            longitudEntrega = if (esDelivery) uiState.longitudEntrega else null
        )

        uiState = uiState.copy(confirmandoPedido = true)

        viewModelScope.launch {
            try {
                // Se resuelve el id remoto de cada producto para que Neon no
                // reciba ids locales de Room que no existen en su catálogo.
                val detalles = items.map { item ->
                    val producto = productoRepo.getProductoPorId(item.productoId)
                    DetallePedido(
                        pedidoId = 0,
                        productoId = item.productoId,
                        nombreProducto = item.nombre,
                        cantidad = item.cantidad,
                        precioUnitario = item.precio,
                        productoIdRemoto = producto?.idRemoto
                    )
                }

                val pedidoRegistrado = pedidoRepo.registrarPedido(pedido, detalles)
                carritoRepo.vaciarCarrito()
                uiState = uiState.copy(pedidoConfirmado = pedidoRegistrado)

                // Sube el pedido recién creado a Neon y refresca el historial.
                syncRepository.sincronizarPendientes()
            } finally {
                uiState = uiState.copy(confirmandoPedido = false)
            }
        }

        return numeroOrden
    }

    fun vaciarCarrito() {
        viewModelScope.launch {
            carritoRepo.vaciarCarrito()
            // Las direcciones son datos del cliente y se conservan; los
            // datos propios de este pedido se reinician.
            uiState = CarritoUiState(
                direccionesGuardadas = uiState.direccionesGuardadas
            )
        }
    }

    fun getTiendas(): List<String> = ZonaDelivery.TIENDAS.map { it.nombre }

    fun tiendaActual(): TiendaCrocanti {
        return ZonaDelivery.tienda(uiState.tiendaSeleccionada) ?: ZonaDelivery.TIENDAS.first()
    }

    private fun recalcularZona(
        estado: CarritoUiState,
        tipoSolicitado: String = estado.tipoEntrega
    ): CarritoUiState {
        val tiendaParaCalculo = estado.tiendaSeleccionada.ifBlank { getTiendas().first() }
        val resultado = ZonaDelivery.evaluar(
            tiendaParaCalculo,
            estado.latitudEntrega,
            estado.longitudEntrega
        )
        val fuera = resultado.fueraZona
        val tipoFinal = if (tipoSolicitado == "DELIVERY" && fuera) "RECOJO" else tipoSolicitado
        val costoDelivery = CalculadoraPedido.costoEnvio(tipoFinal)

        return estado.copy(
            tipoEntrega = tipoFinal,
            tiendaSeleccionada = if (tipoFinal == "DELIVERY") {
                tiendaParaCalculo
            } else {
                estado.tiendaSeleccionada
            },
            costoDelivery = costoDelivery,
            total = CalculadoraPedido.total(estado.subtotal, tipoFinal),
            distanciaKm = resultado.distanciaKm,
            fueraZona = fuera,
            mensajeZona = if (fuera) mensajeFueraZona(resultado.distanciaKm) else null
        )
    }

    private fun mensajeFueraZona(distanciaKm: Double? = uiState.distanciaKm): String {
        val distancia = distanciaKm?.let {
            String.format(Locale.getDefault(), "%.1f", it)
        } ?: "más de 5"
        return "Tu dirección está a $distancia km de la tienda. La zona de reparto es " +
            "de hasta 5 km, así que solo puedes elegir Recojo."
    }

    companion object {
        const val COSTO_DELIVERY = CalculadoraPedido.COSTO_DELIVERY
    }
}
