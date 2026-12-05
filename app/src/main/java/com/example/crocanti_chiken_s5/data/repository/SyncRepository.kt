package com.example.crocanti_chiken_s5.data.repository

import com.example.crocanti_chiken_s5.data.local.dao.DetallePedidoDao
import com.example.crocanti_chiken_s5.data.local.dao.OperacionPendienteDao
import com.example.crocanti_chiken_s5.data.local.dao.PedidoDao
import com.example.crocanti_chiken_s5.data.local.dao.ProductoDao
import com.example.crocanti_chiken_s5.data.local.dao.SyncMetadataDao
import com.example.crocanti_chiken_s5.data.local.entities.DetallePedido
import com.example.crocanti_chiken_s5.data.local.entities.OperacionPendienteEntity
import com.example.crocanti_chiken_s5.data.local.entities.SyncMetadataEntity
import com.example.crocanti_chiken_s5.data.local.session.SessionManager
import com.example.crocanti_chiken_s5.data.mapper.reconciliarCon
import com.example.crocanti_chiken_s5.data.mapper.toDto
import com.example.crocanti_chiken_s5.data.mapper.toEntity
import com.example.crocanti_chiken_s5.data.remote.api.ApiService
import com.example.crocanti_chiken_s5.data.remote.dto.CalificacionDto
import com.example.crocanti_chiken_s5.data.remote.dto.CalificarPedidoRequest
import com.example.crocanti_chiken_s5.data.remote.dto.CancelarPedidoResponseDto
import com.example.crocanti_chiken_s5.data.remote.dto.EtaDto
import com.example.crocanti_chiken_s5.data.remote.dto.EventoPedidoDto
import com.example.crocanti_chiken_s5.data.remote.dto.PedidoDto
import com.example.crocanti_chiken_s5.data.remote.dto.UbicacionRepartidorDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Response

class SyncRepository(
    private val apiService: ApiService,
    private val operacionPendienteDao: OperacionPendienteDao,
    private val productoDao: ProductoDao,
    private val pedidoDao: PedidoDao,
    private val detallePedidoDao: DetallePedidoDao,
    private val syncMetadataDao: SyncMetadataDao,
    private val sessionManager: SessionManager,
    private val authRepository: AuthRepository? = null
) {
    fun obtenerOperacionesPendientes(): Flow<List<OperacionPendienteEntity>> =
        operacionPendienteDao.obtenerOperacionesActivas()

    fun obtenerMetadata(): Flow<List<SyncMetadataEntity>> =
        syncMetadataDao.obtenerTodasFlow()

    // ---------------------------------------------------------
    // 0. SEGUIMIENTO DEL PEDIDO (detalle y línea de tiempo)
    // ---------------------------------------------------------
    suspend fun obtenerPedidoRemoto(idRemoto: Int): Result<PedidoDto> =
        withContext(Dispatchers.IO) {
            if (!asegurarSesion()) {
                return@withContext Result.failure(
                    Exception("Sin sesión activa: inicia sesión nuevamente.")
                )
            }
            try {
                val response = apiService.obtenerPedidoPorId(idRemoto)
                if (response.isSuccessful && response.body() != null) {
                    val dto = response.body()!!
                    // El estado remoto también se guarda en Room para que el
                    // historial y la pantalla de seguimiento no se queden con
                    // el estado viejo cuando el repartidor marca EN_CAMINO o
                    // ENTREGADO.
                    dto.id?.let { pedidoDao.actualizarEstadoPorIdRemoto(it, dto.estado) }
                    Result.success(dto)
                } else {
                    Result.failure(
                        Exception("No se pudo cargar el pedido (código ${response.code()})")
                    )
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión: no se pudo cargar el pedido."))
            }
        }

    suspend fun obtenerEventosPedido(idRemoto: Int): Result<List<EventoPedidoDto>> =
        withContext(Dispatchers.IO) {
            if (!asegurarSesion()) {
                return@withContext Result.failure(
                    Exception("Sin sesión activa: inicia sesión nuevamente.")
                )
            }
            try {
                val response = apiService.obtenerEventosPedido(idRemoto)
                if (response.isSuccessful) {
                    Result.success(response.body().orEmpty())
                } else {
                    Result.failure(
                        Exception("No se pudo cargar el seguimiento (código ${response.code()})")
                    )
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión: no se pudo cargar el seguimiento."))
            }
        }

    suspend fun obtenerEta(idRemoto: Int): Result<EtaDto> =
        withContext(Dispatchers.IO) {
            if (!asegurarSesion()) {
                return@withContext Result.failure(
                    Exception("Sin sesión activa: inicia sesión nuevamente.")
                )
            }
            try {
                val response = apiService.obtenerEta(idRemoto)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    Result.success(body)
                } else {
                    Result.failure(
                        Exception("No se pudo calcular el tiempo estimado (código ${response.code()})")
                    )
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión: no se pudo calcular el tiempo estimado."))
            }
        }

    suspend fun obtenerUbicacionRepartidor(idRemoto: Int): Result<UbicacionRepartidorDto> =
        withContext(Dispatchers.IO) {
            if (!asegurarSesion()) {
                return@withContext Result.failure(
                    Exception("Sin sesión activa: inicia sesión nuevamente.")
                )
            }
            try {
                val response = apiService.obtenerUbicacionRepartidor(idRemoto)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    Result.success(body)
                } else {
                    Result.failure(
                        Exception(
                            "No se pudo cargar la ubicación del repartidor " +
                                "(código ${response.code()})"
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(
                    Exception("Sin conexión: no se pudo cargar la ubicación del repartidor.")
                )
            }
        }

    suspend fun obtenerCalificacion(idRemoto: Int): Result<CalificacionDto?> =
        withContext(Dispatchers.IO) {
            if (!asegurarSesion()) {
                return@withContext Result.failure(
                    Exception("Sin sesión activa: inicia sesión nuevamente.")
                )
            }
            try {
                val response = apiService.obtenerCalificacion(idRemoto)
                if (response.isSuccessful) {
                    Result.success(response.body())
                } else {
                    Result.failure(
                        Exception("No se pudo cargar la calificación (código ${response.code()})")
                    )
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión: no se pudo cargar la calificación."))
            }
        }

    suspend fun calificarPedido(
        idRemoto: Int,
        estrellas: Int,
        comentario: String
    ): Result<CalificacionDto> = withContext(Dispatchers.IO) {
        if (!asegurarSesion()) {
            return@withContext Result.failure(
                Exception("Sin sesión activa: inicia sesión nuevamente.")
            )
        }
        try {
            val response = apiService.calificarPedido(
                idRemoto,
                CalificarPedidoRequest(estrellas = estrellas, comentario = comentario)
            )
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body)
            } else {
                Result.failure(
                    Exception("No se pudo enviar la calificación (código ${response.code()})")
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión: no se pudo enviar la calificación."))
        }
    }

    suspend fun cancelarPedido(idRemoto: Int): Result<CancelarPedidoResponseDto> =
        withContext(Dispatchers.IO) {
            if (!asegurarSesion()) {
                return@withContext Result.failure(
                    Exception("Sin sesión activa: inicia sesión nuevamente.")
                )
            }
            try {
                val response = apiService.cancelarPedido(idRemoto)
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    // Refleja la cancelación en Room sin esperar la descarga.
                    pedidoDao.actualizarEstadoPorIdRemoto(idRemoto, "CANCELADO")
                    Result.success(body)
                } else {
                    Result.failure(Exception(mensajeErrorCancelacion(response)))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sin conexión: no se pudo cancelar el pedido."))
            }
        }

    private fun mensajeErrorCancelacion(response: Response<*>): String {
        val detalle = runCatching { response.errorBody()?.string() }.getOrNull()
        val mensaje = detalle?.let { texto ->
            runCatching { JSONObject(texto).optString("error") }.getOrNull()
        }
        return mensaje?.takeIf { it.isNotBlank() }
            ?: "No se pudo cancelar el pedido (código ${response.code()})"
    }

    /**
     * Refresca solo el historial del cliente. Se usa mientras la pantalla de
     * historial está abierta para reflejar los cambios del repartidor sin
     * descargar catálogo ni promociones.
     */
    suspend fun actualizarPedidosDelCliente(): Result<Unit> = withContext(Dispatchers.IO) {
        if (!asegurarSesion()) {
            return@withContext Result.failure(
                Exception("Sin sesión activa: inicia sesión nuevamente.")
            )
        }
        if (descargarPedidosDelCliente()) {
            Result.success(Unit)
        } else {
            Result.failure(Exception("No se pudieron actualizar los pedidos."))
        }
    }

    suspend fun sincronizarPendientes(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!asegurarSesion()) {
                return@withContext Result.failure(
                    Exception("Sin sesión activa: no se pudo autenticar con el servidor.")
                )
            }
            val subidaOk = subirOperacionesPendientes()
            val catalogoOk = descargarCatalogo()
            val promocionesOk = descargarPromociones()
            val pedidosOk = descargarPedidosDelCliente()

            if (!subidaOk || !catalogoOk || !promocionesOk || !pedidosOk) {
                return@withContext Result.failure(
                    Exception("Sincronización parcial: revisa las operaciones con error.")
                )
            }

            syncMetadataDao.guardar(
                SyncMetadataEntity(
                    entidad = "GENERAL",
                    ultimaSincronizacion = System.currentTimeMillis(),
                    versionRemota = 1,
                    estado = "SINCRONIZADO"
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun asegurarSesion(): Boolean =
        authRepository?.asegurarToken() ?: true

    // ---------------------------------------------------------
    // 1. SUBIDA: pedidos creados en modo offline
    // ---------------------------------------------------------
    private suspend fun subirOperacionesPendientes(): Boolean {
        // Si la app se cerró mientras una operación estaba ENVIANDO, se
        // vuelve a intentar. El UUID del pedido evita que Neon la duplique.
        operacionPendienteDao.reiniciarEnviando()
        val pendientes = operacionPendienteDao.obtenerPendientesParaSincronizar()
        var todoOk = true
        for (op in pendientes) {
            operacionPendienteDao.actualizarEstado(op.id, "ENVIANDO", null)
            try {
                if (op.tipoOperacion == "CREAR_PEDIDO") {
                    val pedido = pedidoDao.obtenerPedidoPorUuid(op.uuidOperation)
                    if (pedido == null) {
                        operacionPendienteDao.actualizarEstado(op.id, "ERROR", "Pedido local no encontrado")
                        todoOk = false
                        continue
                    }

                    val detalles = detallePedidoDao.obtenerPorPedido(pedido.id)
                    val response = apiService.registrarPedido(pedido.toDto(detalles))
                    if (response.isSuccessful) {
                        val idRemoto = response.body()?.id
                        if (idRemoto != null && idRemoto > 0) {
                            pedidoDao.actualizarIdRemoto(pedido.uuidOperation, idRemoto)
                        }
                        pedidoDao.actualizarEstado(pedido.uuidOperation, "SINCRONIZADO")
                        operacionPendienteDao.actualizarEstado(op.id, "SINCRONIZADO", null)
                    } else {
                        val errorMsg = response.errorBody()?.string() ?: response.message()
                        operacionPendienteDao.actualizarEstado(op.id, "ERROR", errorMsg)
                        todoOk = false
                    }
                } else {
                    operacionPendienteDao.actualizarEstado(op.id, "SINCRONIZADO", null)
                }
            } catch (e: Exception) {
                operacionPendienteDao.actualizarEstado(op.id, "ERROR", e.localizedMessage ?: "Error de red")
                todoOk = false
            }
        }
        return todoOk
    }

    // ---------------------------------------------------------
    // 2. DESCARGA: catálogo gestionado por el administrador
    // ---------------------------------------------------------
    private suspend fun descargarCatalogo(): Boolean {
        val response = apiService.obtenerProductos()
        if (!response.isSuccessful || response.body() == null) return false

        val productosDto = response.body()!!
        for (dto in productosDto) {
            val existente = productoDao.obtenerProductoPorIdRemoto(dto.id)
                ?: productoDao.obtenerProductoPorNombre(dto.nombre)
            dto.reconciliarCon(existente)?.let { productoDao.insertarProducto(it) }
        }

        if (productosDto.isNotEmpty()) {
            productoDao.ocultarProductosSinIdRemoto()
        }

        // Refleja en Room los productos que el servidor dejó de ofrecer
        // (ocultos o eliminados), sin borrar su historial.
        val idsRemotos = productosDto.map { it.id }
        if (idsRemotos.isEmpty()) {
            productoDao.ocultarTodosProductosRemotos()
        } else {
            productoDao.ocultarProductosRemotosAusentes(idsRemotos)
        }
        return true
    }

    // ---------------------------------------------------------
    // 3. DESCARGA: promociones activas -> marca enPromocion
    // ---------------------------------------------------------
    private suspend fun descargarPromociones(): Boolean {
        val response = apiService.obtenerPromociones()
        if (!response.isSuccessful) return false

        // Solo se limpian las marcas si la consulta remota fue exitosa.
        // Se aplican todas en una transacción para que la pestaña
        // "Promociones" no se vacíe y se vuelva a llenar por cada fila.
        val idsPromocionados = response.body()
            .orEmpty()
            .filter { it.activa && it.productoId > 0 }
            .map { it.productoId }
            .distinct()

        // Si el conjunto no cambió no se escribe nada: se evita invalidar
        // la consulta y recomponer la lista cada 5 segundos.
        val idsActuales = productoDao.obtenerIdsEnPromocion()
        if (idsActuales.toSet() != idsPromocionados.toSet()) {
            productoDao.reemplazarPromociones(idsPromocionados)
        }
        return true
    }

    // ---------------------------------------------------------
    // 4. DESCARGA: historial del cliente autenticado
    // ---------------------------------------------------------
    private suspend fun descargarPedidosDelCliente(): Boolean {
        val correo = sessionManager.obtenerCorreo()?.trim().orEmpty()
        if (correo.isEmpty()) return false

        val response = apiService.obtenerPedidos()
        if (!response.isSuccessful) return false

        val pedidosDelCliente = response.body().orEmpty().filter { dto ->
            val correoRemoto = dto.clienteCorreo ?: dto.usuarioCorreo
            correoRemoto != null && correoRemoto.equals(correo, ignoreCase = true)
        }

        for (dto in pedidosDelCliente) {
            val existente = dto.id?.let { pedidoDao.obtenerPedidoPorIdRemoto(it) }
                ?: dto.uuidOperation
                    ?.takeIf { it.isNotBlank() }
                    ?.let { pedidoDao.obtenerPedidoPorUuid(it) }

            val uuidLocal = existente?.uuidOperation?.takeIf { it.isNotBlank() }
                ?: dto.uuidOperation
                ?: ""

            val entidad = dto.toEntity(existingId = existente?.id ?: 0).copy(
                uuidOperation = uuidLocal,
                usuarioCorreo = correo
            )

            val pedidoLocalId = if (existente != null) {
                // Se conserva la marca local de sincronización si el pedido
                // ya fue subido desde este dispositivo.
                val estado = if (existente.estado == "SINCRONIZADO" && dto.estado == "PENDIENTE") {
                    "SINCRONIZADO"
                } else {
                    dto.estado
                }
                pedidoDao.registrarPedido(entidad.copy(estado = estado))
                existente.id
            } else {
                pedidoDao.registrarPedido(entidad).toInt()
            }

            if (pedidoLocalId <= 0) continue

            detallePedidoDao.eliminarPorPedido(pedidoLocalId)
            val detalles = dto.detalles.mapNotNull { detalle ->
                val idRemoto = detalle.productoId?.takeIf { it > 0 } ?: return@mapNotNull null
                val producto = productoDao.obtenerProductoPorIdRemoto(idRemoto)
                    ?: return@mapNotNull null

                DetallePedido(
                    pedidoId = pedidoLocalId,
                    productoId = producto.id,
                    nombreProducto = detalle.nombreProducto,
                    cantidad = detalle.cantidad,
                    precioUnitario = detalle.precioUnitario,
                    productoIdRemoto = idRemoto
                )
            }
            if (detalles.isNotEmpty()) {
                detallePedidoDao.insertarTodos(detalles)
            }
        }

        // Los pedidos que ya no existen en Neon (por ejemplo, borrados desde
        // el panel) también se retiran de Room para no dejar historial viejo.
        val idsRemotosVigentes = pedidosDelCliente.mapNotNull { it.id }.toSet()
        pedidoDao.obtenerPedidosLista()
            .filter { local ->
                val idRemoto = local.idRemoto
                idRemoto != null && !idsRemotosVigentes.contains(idRemoto)
            }
            .forEach { local ->
                detallePedidoDao.eliminarPorPedido(local.id)
                pedidoDao.eliminarPedido(local.id)
            }
        return true
    }
}
