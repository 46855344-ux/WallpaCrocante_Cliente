package com.example.crocanti_chiken_s5.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crocanti_chiken_s5.data.local.entities.Pedido
import com.example.crocanti_chiken_s5.data.repository.PedidoRepository
import com.example.crocanti_chiken_s5.data.repository.SyncRepository
import com.example.crocanti_chiken_s5.ui.components.ConnectivityBanner
import com.example.crocanti_chiken_s5.ui.components.SyncStatusIndicator
import com.example.crocanti_chiken_s5.viewmodel.SyncViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialPedidosScreen(
    pedidoRepository: PedidoRepository,
    syncRepository: SyncRepository,
    syncViewModel: SyncViewModel,
    onAbrirSync: () -> Unit,
    onBackClick: () -> Unit,
    onPedidoClick: (Int) -> Unit = {}
) {
    val pedidos by pedidoRepository.obtenerPedidos().collectAsState(initial = emptyList())
    val syncUiState = syncViewModel.uiState
    var sincronizando by remember { mutableStateOf(false) }
    var recarga by remember { mutableStateOf(0) }
    var etas by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }

    // Al abrir el historial se suben los pedidos pendientes y se descargan
    // los pedidos del cliente desde Neon.
    LaunchedEffect(recarga) {
        sincronizando = true
        syncRepository.sincronizarPendientes()
        sincronizando = false
    }

    // Mientras el historial está visible, se refrescan los estados para ver
    // EN_CAMINO / ENTREGADO sin tener que salir y volver a entrar.
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            syncRepository.actualizarPedidosDelCliente()
        }
    }

    LaunchedEffect(pedidos) {
        val activos = pedidos.filter { pedido ->
            val estado = pedido.estado.uppercase()
            pedido.idRemoto != null &&
                pedido.tipoEntrega.equals("DELIVERY", ignoreCase = true) &&
                !estado.startsWith("ENTREGADO") &&
                !estado.startsWith("CANCELADO") &&
                !etas.containsKey(pedido.id)
        }
        if (activos.isEmpty()) return@LaunchedEffect

        val nuevas = etas.toMutableMap()
        activos.forEach { pedido ->
            val idRemoto = pedido.idRemoto ?: return@forEach
            syncRepository.obtenerEta(idRemoto).onSuccess { eta ->
                nuevas[pedido.id] = eta.etaMinutos
            }
        }
        etas = nuevas
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    "Historial de Compras",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary),
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            },
            actions = {
                SyncStatusIndicator(
                    pendientesCount = syncUiState.pendientesCount,
                    isSyncing = syncUiState.isSyncing || sincronizando,
                    onClick = onAbrirSync,
                    modifier = Modifier.padding(end = 4.dp)
                )
                if (sincronizando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(onClick = { recarga++ }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Actualizar historial",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        )


        ConnectivityBanner(isConnected = syncUiState.isConnected)

        if (syncUiState.erroresCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${syncUiState.erroresCount} pedido(s) no se pudieron sincronizar.",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onAbrirSync) {
                        Text("Ver motivo", fontSize = 12.sp)
                    }
                }
            }
        }

        if (pedidos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(70.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "No tienes compras registradas",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Tus pedidos aparecerán aquí al confirmar una compra",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pedidos, key = { it.id }) { pedido ->
                    PedidoCard(
                        pedido = pedido,
                        etaMinutos = etas[pedido.id],
                        onClick = { onPedidoClick(pedido.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun PedidoCard(
    pedido: Pedido,
    etaMinutos: Int? = null,
    onClick: (() -> Unit)? = null
) {
    val esDelivery = pedido.tipoEntrega.equals("DELIVERY", ignoreCase = true)
    val estadoNormalizado = pedido.estado.uppercase()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pedido.numeroOrden,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (
                        estadoNormalizado.startsWith("ENTREGADO") ||
                        estadoNormalizado == "COMPLETADO" ||
                        estadoNormalizado == "SINCRONIZADO"
                    ) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else if (
                        estadoNormalizado == "CANCELADO" ||
                        estadoNormalizado == "NO_ENTREGADO"
                    ) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = traducirEstado(pedido.estado),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (esDelivery) {
                        Icons.Default.DeliveryDining
                    } else {
                        Icons.Default.Storefront
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (esDelivery) {
                        "Delivery: ${pedido.direccionEntrega.ifBlank { "dirección no registrada" }}"
                    } else {
                        "Recojo en: ${pedido.tienda}"
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Fecha: ${pedido.fecha}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (esDelivery && etaMinutos != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Llegada estimada: $etaMinutos min",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "S/ ${"%.2f".format(pedido.total)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (onClick != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ver seguimiento",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
