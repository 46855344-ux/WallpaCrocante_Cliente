package com.example.crocanti_chiken_s5.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crocanti_chiken_s5.ui.components.SelectorUbicacionMapa
import com.example.crocanti_chiken_s5.util.DireccionGeocoder
import com.example.crocanti_chiken_s5.util.ZonaDelivery
import com.example.crocanti_chiken_s5.viewmodel.CarritoViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ConfirmarPedidoScreen(
    viewModel: CarritoViewModel,
    onPedidoConfirmado: () -> Unit,
    onVolver: () -> Unit
) {
    val uiState = viewModel.uiState
    val pedidoConfirmado = uiState.pedidoConfirmado
    val esDelivery = uiState.tipoEntrega == "DELIVERY"
    val mostrarDireccion = esDelivery || uiState.fueraZona
    val tiendas = viewModel.getTiendas()
    val tiendaActual = ZonaDelivery.tienda(uiState.tiendaSeleccionada)
        ?: ZonaDelivery.TIENDAS.first()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mostrarMapa by remember { mutableStateOf(false) }
    var pinMapa by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var etiquetaGuardar by remember { mutableStateOf("Casa") }
    var mensajeDireccion by remember { mutableStateOf<String?>(null) }

    // Se navega recién cuando el pedido quedó guardado en Room, evitando
    // abrir la pantalla de confirmación con datos vacíos.
    LaunchedEffect(pedidoConfirmado) {
        if (pedidoConfirmado != null) {
            onPedidoConfirmado()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Confirmar pedido", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Elige cómo quieres recibir tu pedido",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TipoEntregaCard(
                titulo = "Recojo",
                subtitulo = "Sin costo",
                icon = Icons.Default.Storefront,
                seleccionado = !esDelivery,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.seleccionarTipoEntrega("RECOJO") }
            )
            TipoEntregaCard(
                titulo = "Delivery",
                subtitulo = if (uiState.fueraZona) {
                    "Fuera de zona"
                } else {
                    "S/ ${String.format(Locale.getDefault(), "%.2f", CarritoViewModel.COSTO_DELIVERY)}"
                },
                icon = Icons.Default.DeliveryDining,
                seleccionado = esDelivery,
                enabled = !uiState.fueraZona,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.seleccionarTipoEntrega("DELIVERY") }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = if (esDelivery) "Tienda de despacho" else "Tienda de recojo",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        tiendas.forEach { tienda ->
            val isSelected = uiState.tiendaSeleccionada == tienda
            val resultadoZona = if (uiState.latitudEntrega != null && uiState.longitudEntrega != null) {
                ZonaDelivery.evaluar(tienda, uiState.latitudEntrega, uiState.longitudEntrega)
            } else {
                null
            }
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                onClick = { viewModel.seleccionarTienda(tienda) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = isSelected, onClick = { viewModel.seleccionarTienda(tienda) })
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(tienda, fontSize = 15.sp)
                        if (resultadoZona?.distanciaKm != null) {
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "A %.1f km de la dirección marcada",
                                    resultadoZona.distanciaKm
                                ),
                                fontSize = 11.sp,
                                color = if (resultadoZona.fueraZona) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        if (mostrarDireccion) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Dirección de entrega",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Elige una dirección guardada o marca el punto exacto en el mapa.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.direccionesGuardadas.isEmpty()) {
                Text(
                    text = "Aún no tienes direcciones guardadas. Marca tu ubicación en el mapa " +
                        "y guárdala para reutilizarla.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                uiState.direccionesGuardadas.forEach { direccion ->
                    val seleccionada = uiState.direccionSeleccionadaId == direccion.id
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (seleccionada) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        onClick = {
                            mensajeDireccion = null
                            mostrarMapa = false
                            pinMapa = null
                            etiquetaGuardar = direccion.etiqueta
                            viewModel.seleccionarDireccionGuardada(direccion.id)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = seleccionada,
                                onClick = {
                                    mensajeDireccion = null
                                    mostrarMapa = false
                                    pinMapa = null
                                    etiquetaGuardar = direccion.etiqueta
                                    viewModel.seleccionarDireccionGuardada(direccion.id)
                                }
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(direccion.etiqueta, fontWeight = FontWeight.SemiBold)
                                Text(
                                    direccion.direccion,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { viewModel.eliminarDireccionGuardada(direccion.id) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Eliminar dirección ${direccion.etiqueta}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    if (!mostrarMapa) {
                        pinMapa = uiState.latitudEntrega?.let { latitud ->
                            uiState.longitudEntrega?.let { longitud -> latitud to longitud }
                        }
                    }
                    mostrarMapa = !mostrarMapa
                    mensajeDireccion = null
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (mostrarMapa) "Ocultar mapa" else "Marcar dirección en el mapa")
            }

            if (mostrarMapa) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Toca el mapa para colocar el pin de entrega.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                SelectorUbicacionMapa(
                    centroLat = tiendaActual.latitud,
                    centroLng = tiendaActual.longitud,
                    seleccion = pinMapa,
                    onSeleccion = { latitud, longitud ->
                        pinMapa = latitud to longitud
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            mostrarMapa = false
                            pinMapa = null
                            mensajeDireccion = null
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            val punto = pinMapa ?: return@Button
                            scope.launch {
                                mensajeDireccion = "Buscando la dirección del punto marcado..."
                                val texto = DireccionGeocoder.resolver(
                                    context,
                                    punto.first,
                                    punto.second
                                ) ?: String.format(
                                    Locale.getDefault(),
                                    "Ubicación marcada (%.5f, %.5f)",
                                    punto.first,
                                    punto.second
                                )
                                viewModel.actualizarUbicacionEntrega(
                                    punto.first,
                                    punto.second,
                                    texto
                                )
                                val distancia = viewModel.uiState.distanciaKm
                                mensajeDireccion = if (distancia != null) {
                                    String.format(
                                        Locale.getDefault(),
                                        "Ubicación marcada a %.1f km de la tienda de despacho.",
                                        distancia
                                    )
                                } else {
                                    "Ubicación marcada correctamente."
                                }
                                mostrarMapa = false
                            }
                        },
                        enabled = pinMapa != null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Usar este punto")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            OutlinedTextField(
                value = uiState.direccionEntrega,
                onValueChange = {
                    mensajeDireccion = null
                    viewModel.actualizarDireccion(it)
                },
                label = { Text("Dirección o referencia") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                supportingText = {
                    if (uiState.latitudEntrega == null) {
                        Text("La dirección debe elegirse de la lista o marcarse en el mapa.")
                    } else if (uiState.distanciaKm != null) {
                        Text(
                            text = String.format(
                                Locale.getDefault(),
                                "Distancia a la tienda: %.2f km",
                                uiState.distanciaKm
                            )
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = uiState.telefonoEntrega,
                onValueChange = viewModel::actualizarTelefono,
                label = { Text("Teléfono de contacto") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            if (uiState.latitudEntrega != null && uiState.longitudEntrega != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = etiquetaGuardar,
                        onValueChange = { etiquetaGuardar = it },
                        label = { Text("Nombre (Casa, Trabajo)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            val guardada = viewModel.guardarDireccionActual(etiquetaGuardar)
                            mensajeDireccion = if (guardada) {
                                "Dirección guardada. Podrás reutilizarla en tu próximo pedido."
                            } else {
                                "Marca un punto en el mapa antes de guardar."
                            }
                        },
                        enabled = etiquetaGuardar.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar")
                    }
                }
            }

            mensajeDireccion?.let { texto ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = texto,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (uiState.fueraZona) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.mensajeZona
                                ?: "La dirección está fuera de la zona de reparto. Solo se ofrece recojo.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "El delivery se ofrece hasta 5 km desde la tienda de despacho.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Método de pago",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilterChip(
                selected = uiState.tipoPago == "Efectivo",
                onClick = { viewModel.seleccionarTipoPago("Efectivo") },
                label = { Text("Efectivo") },
                leadingIcon = {
                    Icon(
                        Icons.Default.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = uiState.tipoPago == "QR",
                onClick = { viewModel.seleccionarTipoPago("QR") },
                label = { Text("QR Banco Andino") },
                leadingIcon = {
                    Icon(
                        Icons.Default.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (uiState.tipoPago == "QR") {
                "Al recibir tu pedido, el repartidor generará un QR para confirmar el pago. " +
                    "El pedido solo figurará como pagado cuando el banco confirme el abono."
            } else {
                "Pagas en efectivo al momento de recibir o recoger tu pedido."
            },
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                FilaResumen("Subtotal", uiState.subtotal)
                if (esDelivery) {
                    FilaResumen("Delivery", uiState.costoDelivery)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        text = "S/ ${String.format(Locale.getDefault(), "%.2f", uiState.total)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.confirmarPedido() },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(28.dp),
            enabled = when {
                pedidoConfirmado != null -> false
                uiState.confirmandoPedido -> false
                esDelivery -> uiState.direccionEntrega.isNotBlank() &&
                    uiState.telefonoEntrega.isNotBlank() &&
                    uiState.latitudEntrega != null &&
                    uiState.longitudEntrega != null &&
                    !uiState.fueraZona
                else -> uiState.tiendaSeleccionada.isNotEmpty()
            }
        ) {
            Text("Confirmar y registrar pedido", fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Si no hay conexión, el pedido se guarda en el dispositivo y se envía automáticamente al recuperar la red.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onVolver) {
            Text("Volver al carrito")
        }
    }
}

@Composable
private fun TipoEntregaCard(
    titulo: String,
    subtitulo: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    seleccionado: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionado) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (!enabled) {
                    MaterialTheme.colorScheme.outline
                } else if (seleccionado) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(titulo, fontWeight = FontWeight.Bold)
            Text(subtitulo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FilaResumen(label: String, valor: Double) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp)
        Text(
            text = "S/ ${String.format(Locale.getDefault(), "%.2f", valor)}",
            fontSize = 13.sp
        )
    }
}
