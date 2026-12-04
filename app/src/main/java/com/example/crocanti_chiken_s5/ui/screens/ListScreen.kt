package com.example.crocanti_chiken_s5.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crocanti_chiken_s5.data.local.entities.Producto
import com.example.crocanti_chiken_s5.ui.components.ItemCard
import com.example.crocanti_chiken_s5.viewmodel.MenuViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    viewModel: MenuViewModel,
    onProductoClick: (Int) -> Unit,
    onCarritoClick: () -> Unit,
    onAddToCart: (Producto) -> Unit
) {
    val uiState = viewModel.uiState
    val context = LocalContext.current
    val categorias = listOf("Todos", "Pollo", "Combos", "Bebidas", "Postres", "Adicionales", "Promociones")

    val pullToRefreshState = rememberPullToRefreshState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    "Menú Crocanti",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary),
            actions = {
                IconButton(onClick = { viewModel.refrescarCatalogo() }) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Refrescar catálogo",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                IconButton(onClick = onCarritoClick) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = "Carrito",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        )

        // Banner informativo en caso de estar en Modo Offline o Error de Red
        if (uiState.error != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = uiState.error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.limpiarError() }) {
                        Text("Cerrar", fontSize = 12.sp)
                    }
                }
            }
        }

        // Buscador
        OutlinedTextField(
            value = uiState.busqueda,
            onValueChange = { viewModel.buscar(it) },
            placeholder = { Text("Buscar producto o categoría...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            trailingIcon = {
                if (uiState.busqueda.isNotEmpty()) {
                    IconButton(onClick = { viewModel.buscar("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpiar")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(24.dp)
        )

        // Filtros por Categoría
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = categorias) { cat ->
                FilterChip(
                    selected = uiState.categoriaSeleccionada == cat,
                    onClick = { viewModel.filtrarPorCategoria(cat) },
                    label = { Text(cat) },
                    colors = if (uiState.categoriaSeleccionada == cat)
                        FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    else FilterChipDefaults.filterChipColors()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Pull to Refresh Box
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refrescarCatalogo() },
            state = pullToRefreshState,
            modifier = Modifier.fillMaxSize()
        ) {
            if (uiState.isLoading && uiState.productos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (uiState.productos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🍗", fontSize = 60.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No hay productos disponibles",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Desliza hacia abajo para actualizar",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val numColumns = if (maxWidth > 600.dp) 3 else 2
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(numColumns),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = uiState.productos, key = { it.id }) { producto ->
                            ItemCard(
                                producto = producto,
                                onAddClick = {
                                    onAddToCart(producto)
                                    Toast.makeText(
                                        context,
                                        "¡${producto.nombre} agregado al carrito! 🛒",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onDetalleClick = { onProductoClick(producto.id) },
                                modifier = Modifier.height(235.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
