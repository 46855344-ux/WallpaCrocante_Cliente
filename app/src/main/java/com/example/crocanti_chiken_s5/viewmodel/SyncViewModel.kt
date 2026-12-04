package com.example.crocanti_chiken_s5.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.crocanti_chiken_s5.data.local.entities.OperacionPendienteEntity
import com.example.crocanti_chiken_s5.data.local.entities.SyncMetadataEntity
import com.example.crocanti_chiken_s5.data.repository.SyncRepository
import com.example.crocanti_chiken_s5.util.ConnectivityObserver
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class SyncUiState(
    val operacionesPendientes: List<OperacionPendienteEntity> = emptyList(),
    val metadata: List<SyncMetadataEntity> = emptyList(),
    val isConnected: Boolean = true,
    val isSyncing: Boolean = false,
    val mensaje: String? = null
) {
    val pendientesCount: Int
        get() = operacionesPendientes.count {
            it.estado == "PENDIENTE" || it.estado == "ENVIANDO" || it.estado == "ERROR"
        }

    val erroresCount: Int
        get() = operacionesPendientes.count { it.estado == "ERROR" }
}

class SyncViewModel(
    private val syncRepository: SyncRepository,
    private val connectivityObserver: ConnectivityObserver
) : ViewModel() {

    var uiState by mutableStateOf(SyncUiState())
        private set

    private var redAnterior: Boolean? = null

    init {
        observarRed()
        observarOperaciones()
        observarMetadata()
    }

    private fun observarRed() {
        viewModelScope.launch {
            connectivityObserver.isConnected.collectLatest { conectado ->
                val anterior = redAnterior
                redAnterior = conectado
                uiState = uiState.copy(isConnected = conectado)

                // Al recuperar la red se envía la cola pendiente de inmediato,
                // sin esperar al siguiente ciclo del WorkManager.
                if (conectado && anterior == false && uiState.pendientesCount > 0) {
                    sincronizarAhora()
                }
            }
        }
    }

    private fun observarOperaciones() {
        viewModelScope.launch {
            syncRepository.obtenerOperacionesPendientes().collectLatest { lista ->
                uiState = uiState.copy(operacionesPendientes = lista)
            }
        }
    }

    private fun observarMetadata() {
        viewModelScope.launch {
            syncRepository.obtenerMetadata().collectLatest { metadata ->
                uiState = uiState.copy(metadata = metadata)
            }
        }
    }

    fun sincronizarAhora() {
        if (uiState.isSyncing) return
        if (!uiState.isConnected) {
            uiState = uiState.copy(
                mensaje = "Sin conexión. Tus cambios se enviarán cuando vuelva la red."
            )
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isSyncing = true, mensaje = null)
            val resultado = syncRepository.sincronizarPendientes()
            uiState = uiState.copy(
                isSyncing = false,
                mensaje = if (resultado.isSuccess) {
                    "Sincronización completada correctamente."
                } else {
                    resultado.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo sincronizar. Se reintentará al recuperar la conexión."
                }
            )
        }
    }

    fun limpiarMensaje() {
        uiState = uiState.copy(mensaje = null)
    }
}
