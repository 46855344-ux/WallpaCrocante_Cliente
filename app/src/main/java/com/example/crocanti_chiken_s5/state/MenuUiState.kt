package com.example.crocanti_chiken_s5.state

import com.example.crocanti_chiken_s5.data.local.entities.Producto

data class MenuUiState(
    val productos: List<Producto> = emptyList(),
    val categoriaSeleccionada: String = "Todos",
    val busqueda: String = "",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null
)
