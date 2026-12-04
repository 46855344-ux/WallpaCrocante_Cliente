package com.example.crocanti_chiken_s5.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.crocanti_chiken_s5.data.local.entities.Pedido
import com.example.crocanti_chiken_s5.data.remote.dto.CalificacionDto
import com.example.crocanti_chiken_s5.data.remote.dto.EtaDto
import com.example.crocanti_chiken_s5.data.remote.dto.EventoPedidoDto
import com.example.crocanti_chiken_s5.data.remote.dto.PedidoDto
import com.example.crocanti_chiken_s5.data.remote.dto.UbicacionRepartidorDto
import com.example.crocanti_chiken_s5.data.repository.PedidoRepository
import com.example.crocanti_chiken_s5.data.repository.SyncRepository
import com.example.crocanti_chiken_s5.ui.components.RutaMapa
import com.example.crocanti_chiken_s5.util.CancelarPedido
import com.example.crocanti_chiken_s5.util.EstadoPedido
import com.example.crocanti_chiken_s5.util.PagoPedido
import com.example.crocanti_chiken_s5.util.QrPago
import com.example.crocanti_chiken_s5.util.QrPagoInfo
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val PASOS_SEGUIMIENTO = listOf(
    "PENDIENTE" to "Pedido recibido",
    "EN_COCINA" to "En preparación",
    "LISTO" to "Listo",
    "EN_CAMINO" to "En camino",
    "ENTREGADO" to "Entregado"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeguimientoPedidoScreen(
    pedidoId: Int,
    pedidoRepository: PedidoRepository,
    syncRepository: SyncRepository,
    onBackClick: () -> Unit
) {
    var pedidoLocal by remember { mutableStateOf<Pedido?>(null) }
    var pedidoRemoto by remember { mutableStateOf<PedidoDto?>(null) }
    var eventos by remember { mutableStateOf<List<EventoPedidoDto>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var mostrarConfirmacionCancelar by remember { mutableStateOf(false) }
    var cancelando by remember { mutableStateOf(false) }
    var avisoCancelacion by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var recarga by remember { mutableStateOf(0) }
    var calificacion by remember { mutableStateOf<CalificacionDto?>(null) }
    var estrellasCalificacion by remember { mutableStateOf(0) }
    var comentarioCalificacion by remember { mutableStateOf("") }
    var enviandoCalificacion by remember { mutableStateOf(false) }
    var eta by remember { mutableStateOf<EtaDto?>(null) }
    var ubicacionRepartidor by remember { mutableStateOf<UbicacionRepartidorDto?>(null) }
    var qrPago by remember { mutableStateOf<QrPagoInfo?>(null) }
    var mensajeQr by remember { mutableStateOf<String?>(null) }
    var cargandoGaleriaQr by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val procesarContenidoQr: (String?) -> Unit = { contenido ->
        val info = QrPago.parsear(contenido)
        if (info != null) {
            qrPago = info
            mensajeQr = null
        } else {
            qrPago = null
            mensajeQr = "Ese código no es un QR de cobro de Crocanti."
        }
    }

    val escanerQr = rememberLauncherForActivityResult(ScanContract()) { resultado ->
        if (resultado.contents.isNullOrBlank()) {
            mensajeQr = "Escaneo cancelado. Acerca la cámara al QR e inténtalo de nuevo."
        } else {
            procesarContenidoQr(resultado.contents)
        }
    }

    val galeriaQr = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            mensajeQr = "No seleccionaste ninguna imagen."
        } else {
            cargandoGaleriaQr = true
            mensajeQr = null
            scope.launch {
                val contenido = withContext(Dispatchers.IO) {
                    decodificarQrDesdeUri(context, uri)
                }
                cargandoGaleriaQr = false
                if (contenido.isNullOrBlank()) {
                    mensajeQr = "No se encontró un QR en la imagen. " +
                        "Prueba con una captura nítida y completa."
                } else {
                    procesarContenidoQr(contenido)
                }
            }
        }
    }

    val abrirGaleriaQr: () -> Unit = {
        galeriaQr.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val pedirPermisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            escanerQr.launch(opcionesEscanerQr())
        } else {
            mensajeQr = "Necesitas permitir la cámara para escanear el QR de pago."
        }
    }

    val abrirEscanerQr: () -> Unit = {
        val permiso = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permiso == PackageManager.PERMISSION_GRANTED) {
            escanerQr.launch(opcionesEscanerQr())
        } else {
            pedirPermisoCamara.launch(Manifest.permission.CAMERA)
        }
    }

    // Mientras la pantalla está abierta, el seguimiento se refresca solo.
    // Así el estado, la hora y los eventos cambian sin pulsar el botón.
    LaunchedEffect(pedidoId) {
        while (true) {
            delay(5_000)
            recarga++
        }
    }

    LaunchedEffect(pedidoId, recarga) {
        if (pedidoRemoto == null) cargando = true
        mensaje = null
        pedidoLocal = pedidoRepository.obtenerPedidoPorId(pedidoId)

        if (pedidoLocal?.idRemoto == null) {
            val sincronizacion = syncRepository.sincronizarPendientes()
            if (sincronizacion.isFailure) {
                mensaje = sincronizacion.exceptionOrNull()?.message
            }
        }

        pedidoLocal = pedidoRepository.obtenerPedidoPorId(pedidoId)
        val idRemoto = pedidoLocal?.idRemoto

        if (idRemoto != null && idRemoto > 0) {
            val remoto = syncRepository.obtenerPedidoRemoto(idRemoto)
            pedidoRemoto = remoto.getOrNull()
            if (remoto.isFailure) mensaje = remoto.exceptionOrNull()?.message

            val historial = syncRepository.obtenerEventosPedido(idRemoto)
            eventos = historial.getOrDefault(emptyList())
            if (historial.isFailure && mensaje == null) {
                mensaje = historial.exceptionOrNull()?.message
            }

            val estadoRemoto = (pedidoRemoto?.estado ?: pedidoLocal?.estado ?: "")
                .uppercase(Locale.getDefault())
            if (estadoRemoto.startsWith("ENTREGADO")) {
                val cal = syncRepository.obtenerCalificacion(idRemoto)
                calificacion = cal.getOrNull()
                calificacion?.let {
                    estrellasCalificacion = it.estrellas
                    comentarioCalificacion = it.comentario
                }
            }

            if ((pedidoRemoto?.tipoEntrega ?: pedidoLocal?.tipoEntrega ?: "")
                    .equals("DELIVERY", ignoreCase = true)
            ) {
                syncRepository.obtenerEta(idRemoto).onSuccess { eta = it }
                if (estadoRemoto == "EN_CAMINO") {
                    syncRepository.obtenerUbicacionRepartidor(idRemoto)
                        .onSuccess { ubicacionRepartidor = it }
                } else {
                    ubicacionRepartidor = null
                }
            } else {
                ubicacionRepartidor = null
            }
        }
        cargando = false
    }

    val estadoActual = (pedidoRemoto?.estado ?: pedidoLocal?.estado ?: "").uppercase(Locale.getDefault())
    val puedeCancelar = pedidoLocal?.idRemoto != null &&
        CancelarPedido.sePuedeCancelar(estadoActual)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Seguimiento del pedido",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { recarga++ }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar seguimiento",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            pedidoLocal?.let { local ->
                val total = pedidoRemoto?.total ?: local.total
                val tipoEntrega = pedidoRemoto?.tipoEntrega ?: local.tipoEntrega
                val esDelivery = tipoEntrega.equals("DELIVERY", ignoreCase = true)
                val direccion = pedidoRemoto?.direccionEntrega ?: local.direccionEntrega
                val telefono = pedidoRemoto?.telefonoEntrega ?: local.telefonoEntrega
                val repartidor = pedidoRemoto?.repartidorNombre
                val pagoEstado = pedidoRemoto?.pagoEstado
                val pagoBancoConfirmado = pedidoRemoto?.pagoBancoConfirmado == true

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = local.numeroOrden.ifBlank { "Pedido #${local.id}" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = local.fecha.ifBlank { "Fecha no registrada" },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            EstadoSeguimiento(estado = estadoActual)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(12.dp))

                        DatoSeguimiento(
                            icon = if (esDelivery) Icons.Default.DeliveryDining else Icons.Default.Storefront,
                            texto = if (esDelivery) "Delivery a domicilio" else "Recojo en: ${local.tienda}"
                        )
                        if (esDelivery) {
                            DatoSeguimiento(
                                icon = Icons.Default.LocationOn,
                                texto = direccion.ifBlank { "Dirección no registrada" }
                            )
                        }
                        if (telefono.isNotBlank()) {
                            DatoSeguimiento(Icons.Default.Person, "Teléfono: $telefono")
                        }
                        DatoSeguimiento(
                            icon = Icons.Default.Payments,
                            texto = "${local.tipoPago.ifBlank { "Efectivo" }} · ${moneda(total)}"
                        )
                        if (!repartidor.isNullOrBlank()) {
                            DatoSeguimiento(
                                icon = Icons.Default.DeliveryDining,
                                texto = "Repartidor: $repartidor"
                            )
                        }
                        if (!pagoEstado.isNullOrBlank()) {
                            DatoSeguimiento(
                                icon = Icons.Default.Payments,
                                texto = "Pago: ${
                                    PagoPedido.etiqueta(pagoEstado, pagoBancoConfirmado)
                                }"
                            )
                        }
                        if (esDelivery) {
                            eta?.let { etaActual ->
                                DatoSeguimiento(
                                    icon = Icons.Default.Schedule,
                                    texto = if (etaActual.etaMinimo != null && etaActual.etaMaximo != null) {
                                        "Llegada estimada: ${etaActual.etaMinimo}–${etaActual.etaMaximo} min"
                                    } else {
                                        "Llegada estimada: ${etaActual.etaMinutos} min"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val tipoPagoActual = pedidoRemoto?.tipoPago ?: pedidoLocal?.tipoPago ?: ""
            val esPagoQr = tipoPagoActual.uppercase(Locale.getDefault()).contains("QR")
            val pagoQrConfirmado = PagoPedido.confirmadoPorBanco(
                pedidoRemoto?.pagoEstado,
                pedidoRemoto?.pagoBancoConfirmado
            )
            val pedidoCancelado = estadoActual.startsWith("CANCELADO") ||
                estadoActual.startsWith("NO_ENTREGADO")
            if (esPagoQr && !pagoQrConfirmado && !pedidoCancelado) {
                QrPagoCard(
                    numeroOrden = pedidoRemoto?.numeroOrden
                        ?: pedidoLocal?.numeroOrden
                        ?: "Pedido #$pedidoId",
                    qrPago = qrPago,
                    mensaje = mensajeQr,
                    onEscanear = abrirEscanerQr,
                    onElegirGaleria = abrirGaleriaQr,
                    cargandoGaleria = cargandoGaleriaQr
                )
            }

            val tipoEntregaActual = pedidoRemoto?.tipoEntrega ?: pedidoLocal?.tipoEntrega ?: ""
            val esDeliveryActual = tipoEntregaActual.equals("DELIVERY", ignoreCase = true)
            val destinoLat = pedidoRemoto?.latitudEntrega ?: eta?.destino?.latitud
            val destinoLng = pedidoRemoto?.longitudEntrega ?: eta?.destino?.longitud
            val origenLat = pedidoRemoto?.tiendaLatitud ?: eta?.origen?.latitud ?: -6.7714
            val origenLng = pedidoRemoto?.tiendaLongitud ?: eta?.origen?.longitud ?: -79.8409
            val ubicacionActualRepartidor = ubicacionRepartidor?.takeIf {
                it.disponible && it.latitud != null && it.longitud != null
            }
            val repartidorLat = ubicacionActualRepartidor?.latitud
            val repartidorLng = ubicacionActualRepartidor?.longitud

            if (esDeliveryActual && destinoLat != null && destinoLng != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Ruta de entrega",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                if (eta?.etaMinimo != null && eta?.etaMaximo != null) {
                                    "${eta?.etaMinimo}–${eta?.etaMaximo} min"
                                } else {
                                    "${eta?.etaMinutos ?: "--"} min"
                                },                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (eta != null) {
                            Text(
                                "Distancia aproximada: ${eta!!.distanciaKm} km",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (estadoActual == "EN_CAMINO") {
                            Spacer(modifier = Modifier.height(6.dp))
                            if (ubicacionActualRepartidor != null) {
                                DatoSeguimiento(
                                    icon = Icons.Default.DeliveryDining,
                                    texto = "Repartidor en el mapa: " +
                                        (ubicacionActualRepartidor.repartidorNombre
                                            ?: "en camino") +
                                        " · actualizado " +
                                        formatearFecha(
                                            ubicacionActualRepartidor.actualizadoEn.orEmpty()
                                        )
                                )
                            } else {
                                Text(
                                    text = "Esperando la ubicación del repartidor...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        RutaMapa(
                            origenLat = origenLat,
                            origenLng = origenLng,
                            destinoLat = destinoLat,
                            destinoLng = destinoLng,
                            origenTitulo = pedidoRemoto?.tiendaNombre ?: "Tienda Crocanti",
                            destinoTitulo = "Entrega",
                            origenSnippet = pedidoRemoto?.tiendaNombre ?: "Tienda de origen",
                            destinoSnippet = pedidoRemoto?.direccionEntrega ?: "",
                            repartidorLat = repartidorLat,
                            repartidorLng = repartidorLng,
                            repartidorTitulo = "Repartidor en camino",
                            repartidorSnippet = ubicacionActualRepartidor?.repartidorNombre
                                ?: "Ubicación en tiempo real",
                            mostrarMiUbicacion = false,
                            altura = 230.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("geo:$destinoLat,$destinoLng?q=$destinoLat,$destinoLng")
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abrir ruta en Google Maps", fontSize = 12.sp)
                        }
                    }
                }
            }

            mensaje?.let { texto ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = texto,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            avisoCancelacion?.let { texto ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = texto,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (pedidoLocal != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            text = "Estado del pedido",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PasosSeguimiento(estadoActual = estadoActual)
                    }
                }
            }

            if (puedeCancelar) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { mostrarConfirmacionCancelar = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cancelar pedido", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Puedes cancelar mientras el pedido esté pendiente, recibido o en cocina.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (eventos.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Historial del pedido",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        eventos.forEachIndexed { indice, evento ->
                            FilaEvento(
                                evento = evento,
                                ultimo = indice == eventos.lastIndex
                            )
                        }
                    }
                }
            }

            if (estadoActual.startsWith("ENTREGADO") && pedidoLocal?.idRemoto != null) {
                CalificacionPedidoCard(
                    calificacion = calificacion,
                    estrellas = estrellasCalificacion,
                    comentario = comentarioCalificacion,
                    enviando = enviandoCalificacion,
                    onEstrella = { estrellasCalificacion = it },
                    onComentario = { comentarioCalificacion = it },
                    onEnviar = {
                        val idRemoto = pedidoLocal?.idRemoto
                        if (idRemoto != null) {
                            scope.launch {
                                enviandoCalificacion = true
                                val result = syncRepository.calificarPedido(
                                    idRemoto,
                                    estrellasCalificacion,
                                    comentarioCalificacion
                                )
                                enviandoCalificacion = false
                                result.onSuccess {
                                    calificacion = it
                                    mensaje = "¡Gracias por calificar tu pedido!"
                                }.onFailure {
                                    mensaje = it.message ?: "No se pudo enviar la calificación"
                                }
                            }
                        }
                    }
                )
            }

            if (pedidoLocal?.idRemoto == null) {
                Text(
                    text = "El pedido aún no se ha sincronizado con el servidor. Pulsa actualizar cuando tengas conexión.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (mostrarConfirmacionCancelar) {
        AlertDialog(
            onDismissRequest = { if (!cancelando) mostrarConfirmacionCancelar = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("¿Cancelar pedido?") },
            text = {
                Text(
                    "El pedido ${pedidoLocal?.numeroOrden ?: ""} se cancelará y el local " +
                        "ya no lo preparará. Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val idRemoto = pedidoLocal?.idRemoto
                        if (idRemoto == null) {
                            mostrarConfirmacionCancelar = false
                            mensaje = "Sincroniza el pedido antes de cancelarlo."
                        } else {
                            cancelando = true
                            scope.launch {
                                val resultado = syncRepository.cancelarPedido(idRemoto)
                                cancelando = false
                                mostrarConfirmacionCancelar = false
                                resultado.onSuccess {
                                    avisoCancelacion =
                                        "Pedido cancelado. El local ya fue notificado."
                                    pedidoRemoto = pedidoRemoto?.copy(estado = "CANCELADO")
                                    pedidoLocal = pedidoLocal?.copy(estado = "CANCELADO")
                                    recarga++
                                }.onFailure { error ->
                                    mensaje = error.message ?: "No se pudo cancelar el pedido."
                                }
                            }
                        }
                    },
                    enabled = !cancelando
                ) {
                    if (cancelando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Sí, cancelar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarConfirmacionCancelar = false },
                    enabled = !cancelando
                ) {
                    Text("Volver")
                }
            }
        )
    }
}

@Composable
private fun PasosSeguimiento(estadoActual: String) {
    val indiceActual = EstadoPedido.pasoActual(estadoActual)

    Column {
        PASOS_SEGUIMIENTO.forEachIndexed { indice, (_, etiqueta) ->
            val completado = indiceActual >= indice
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (completado) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (completado) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = etiqueta,
                    fontSize = 14.sp,
                    fontWeight = if (completado) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (completado) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            if (indice < PASOS_SEGUIMIENTO.lastIndex) {
                Box(
                    modifier = Modifier
                        .padding(start = 10.dp, top = 2.dp, bottom = 2.dp)
                        .width(2.dp)
                        .height(14.dp)
                        .background(
                            if (indiceActual > indice) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                )
            }
        }

        if (indiceActual < 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "El pedido fue cancelado o no pudo entregarse.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun FilaEvento(evento: EventoPedidoDto, ultimo: Boolean) {
    Row {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            if (!ultimo) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(30.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f).padding(bottom = if (ultimo) 0.dp else 8.dp)) {
            Text(
                text = traducirEstado(evento.estado),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            if (evento.nota.isNotBlank()) {
                Text(
                    text = evento.nota,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatearFecha(evento.fechaHora),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun EstadoSeguimiento(estado: String) {
    val normalizado = estado.uppercase(Locale.getDefault())
    val fondo = when {
        normalizado.startsWith("ENTREGADO") -> MaterialTheme.colorScheme.primaryContainer
        normalizado == "CANCELADO" || normalizado == "NO_ENTREGADO" ->
            MaterialTheme.colorScheme.errorContainer
        normalizado == "EN_CAMINO" || normalizado == "LISTO" ->
            MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    Surface(shape = RoundedCornerShape(8.dp), color = fondo) {
        Text(
            text = traducirEstado(estado),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun opcionesEscanerQr(): ScanOptions = ScanOptions().apply {
    setDesiredBarcodeFormats(ScanOptions.QR_CODE)
    setPrompt("Apunta al QR de cobro del repartidor")
    setBeepEnabled(false)
    setOrientationLocked(false)
    setBarcodeImageEnabled(false)
}

private fun decodificarQrDesdeUri(context: Context, uri: Uri): String? {
    val resolver = context.contentResolver

    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
    if (limites.outWidth <= 0 || limites.outHeight <= 0) return null

    var muestra = 1
    while ((limites.outWidth / muestra) > 1800 || (limites.outHeight / muestra) > 1800) {
        muestra *= 2
    }

    val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
    val bitmap = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, opciones)
    } ?: return null

    return try {
        decodificarBitmapQr(bitmap)
    } finally {
        bitmap.recycle()
    }
}

private fun decodificarBitmapQr(bitmap: Bitmap): String? {
    val hints = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.TRY_HARDER to true
    )
    val reader = MultiFormatReader().apply { setHints(hints) }

    fun intentar(imagen: Bitmap): String? {
        if (imagen.width <= 0 || imagen.height <= 0) return null
        val pixeles = IntArray(imagen.width * imagen.height)
        imagen.getPixels(pixeles, 0, imagen.width, 0, 0, imagen.width, imagen.height)
        return try {
            val fuente = RGBLuminanceSource(imagen.width, imagen.height, pixeles)
            reader.decodeWithState(BinaryBitmap(HybridBinarizer(fuente)))?.text
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }

    intentar(bitmap)?.let { return it }

    // Algunas capturas vienen rotadas según los metadatos EXIF.
    val matriz = Matrix()
    for (grados in listOf(90f, 180f, 270f)) {
        matriz.reset()
        matriz.postRotate(grados)
        val rotada = Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, matriz, true
        )
        val contenido = intentar(rotada)
        if (rotada !== bitmap) rotada.recycle()
        if (!contenido.isNullOrBlank()) return contenido
    }
    return null
}

@Composable
private fun QrPagoCard(
    numeroOrden: String,
    qrPago: QrPagoInfo?,
    mensaje: String?,
    onEscanear: () -> Unit,
    onElegirGaleria: () -> Unit,
    cargandoGaleria: Boolean
) {
    val coincide = qrPago?.numeroOrden?.trim()
        ?.equals(numeroOrden.trim(), ignoreCase = true) == true

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pago con QR",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Escanea el QR que muestra el repartidor o elige una captura desde la galería.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            qrPago?.let { info ->
                Spacer(modifier = Modifier.height(12.dp))
                if (coincide) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "QR verificado",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Pedido: ${info.numeroOrden}", fontSize = 12.sp)
                    Text(
                        text = "Monto: ${moneda(info.monto.toDoubleOrNull() ?: 0.0)}",
                        fontSize = 12.sp
                    )
                    Text("Referencia: ${info.referencia}", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "El banco aún no confirma el abono. Esta pantalla se actualiza " +
                            "automáticamente cuando el núcleo del Banco Andino registre el pago. " +
                            "La app no puede marcar el pedido como pagado.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "El QR pertenece al pedido ${info.numeroOrden}, no a este pedido.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            mensaje?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = it,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onEscanear,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (qrPago == null) "Escanear QR" else "Escanear otro QR")
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onElegirGaleria,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                enabled = !cargandoGaleria
            ) {
                if (cargandoGaleria) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Leyendo imagen...")
                } else {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Elegir QR de la galería")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "La imagen debe mostrar el QR completo y con buena nitidez.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DatoSeguimiento(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    texto: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = texto, fontSize = 13.sp)
    }
}

@Composable
private fun CalificacionPedidoCard(
    calificacion: CalificacionDto?,
    estrellas: Int,
    comentario: String,
    enviando: Boolean,
    onEstrella: (Int) -> Unit,
    onComentario: (String) -> Unit,
    onEnviar: () -> Unit
) {
    val estrellasMostrar = calificacion?.estrellas ?: estrellas
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = if (calificacion == null) "¿Cómo fue tu pedido?" else "Tu calificación",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            if (calificacion == null) {
                Text(
                    "Tu opinión ayuda a mejorar el servicio.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                (1..5).forEach { i ->
                    IconButton(
                        onClick = { onEstrella(i) },
                        enabled = calificacion == null
                    ) {
                        Icon(
                            imageVector = if (i <= estrellasMostrar) {
                                Icons.Default.Star
                            } else {
                                Icons.Default.StarBorder
                            },
                            contentDescription = "$i estrella(s)",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
            if (calificacion != null) {
                if (calificacion.comentario.isNotBlank()) {
                    Text(
                        calificacion.comentario,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    "Gracias por tu opinión",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                OutlinedTextField(
                    value = comentario,
                    onValueChange = onComentario,
                    label = { Text("Comentario (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onEnviar,
                    enabled = estrellas in 1..5 && !enviando,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    if (enviando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Enviar calificación", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun traducirEstado(estado: String): String = EstadoPedido.traducir(estado)

private fun formatearFecha(valor: String): String {
    if (valor.isBlank()) return ""
    val limpio = valor.replace("T", " ").substringBefore(".").substringBefore("+")
    return if (limpio.length >= 16) limpio.take(16) else limpio
}

private fun moneda(valor: Double): String =
    String.format(Locale.getDefault(), "S/ %.2f", valor)
