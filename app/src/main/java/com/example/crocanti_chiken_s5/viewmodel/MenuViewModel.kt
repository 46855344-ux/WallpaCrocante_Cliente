package com.example.crocanti_chiken_s5.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.crocanti_chiken_s5.data.local.entities.Producto
import com.example.crocanti_chiken_s5.data.repository.ProductoRepository
import com.example.crocanti_chiken_s5.state.MenuUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MenuViewModel(private val repository: ProductoRepository) : ViewModel() {

    var uiState by mutableStateOf(MenuUiState())
        private set

    private var currentJob: Job? = null

    init {
        observarProductosLocal()
        refrescarCatalogo()
    }

    /**
     * Observa el catálogo guardado en Room.
     * Si no hay internet, se mostrarán estos datos automáticamente.
     */
    fun observarProductosLocal() {
        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            repository.getProductos().collectLatest { productos ->
                uiState = uiState.copy(
                    productos = productos,
                    isLoading = false
                )
            }
        }
    }

    /**
     * Soporte para Pull To Refresh / Refresco del catálogo:
     * Descarga los productos gestionados por el Administrador desde la API REST
     * e inserta/actualiza en la base de datos local Room.
     */
    fun refrescarCatalogo() {
        viewModelScope.launch {
            uiState = uiState.copy(isRefreshing = true, error = null)
            val result = repository.actualizarCatalogoRemoto()
            if (result.isFailure) {
                uiState = uiState.copy(
                    error = "Modo Offline: Mostrando catálogo guardado localmente",
                    isRefreshing = false,
                    isLoading = false
                )
            } else {
                uiState = uiState.copy(
                    error = null,
                    isRefreshing = false,
                    isLoading = false
                )
            }
        }
    }

    fun filtrarPorCategoria(categoria: String) {
        uiState = uiState.copy(categoriaSeleccionada = categoria, busqueda = "")
        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            when (categoria) {
                "Todos" -> {
                    repository.getProductos().collectLatest { productos ->
                        uiState = uiState.copy(productos = productos, isLoading = false)
                    }
                }
                "Promociones" -> {
                    repository.getProductosEnPromo().collectLatest { productos ->
                        uiState = uiState.copy(productos = productos, isLoading = false)
                    }
                }
                else -> {
                    repository.getProductosPorCategoria(categoria).collectLatest { productos ->
                        uiState = uiState.copy(productos = productos, isLoading = false)
                    }
                }
            }
        }
    }

    fun buscar(query: String) {
        uiState = uiState.copy(busqueda = query)
        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            if (query.isBlank()) {
                filtrarPorCategoria(uiState.categoriaSeleccionada)
            } else {
                repository.buscarProducto(query.trim()).collectLatest { productos ->
                    uiState = uiState.copy(productos = productos, isLoading = false)
                }
            }
        }
    }

    fun getProductoPorId(productId: Int): Producto? =
        uiState.productos.firstOrNull { it.id == productId }

    fun limpiarError() {
        uiState = uiState.copy(error = null)
    }
}
