package com.example.crocanti_chiken_s5.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.crocanti_chiken_s5.data.local.entities.Usuario
import com.example.crocanti_chiken_s5.data.repository.AuthRepository
import com.example.crocanti_chiken_s5.state.AuthUiState
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf<AuthUiState>(AuthUiState.Idle)
        private set

    fun registrar(nombre: String, correo: String, clave: String, rol: String = "cliente") {
        if (clave.length < 6) {
            uiState = AuthUiState.Error("La contraseña debe tener mínimo 6 caracteres")
            return
        }

        if (correo.isBlank()) {
            uiState = AuthUiState.Error("El correo no puede estar vacío")
            return
        }

        if (nombre.isBlank()) {
            uiState = AuthUiState.Error("El nombre no puede estar vacío")
            return
        }

        viewModelScope.launch {
            uiState = AuthUiState.Loading
            val nuevoUsuario = Usuario(nombre = nombre, correo = correo.trim(), clave = clave, rol = rol)
            val resultado = repository.registrar(nuevoUsuario)
            uiState = if (resultado.isSuccess) {
                AuthUiState.Success(nuevoUsuario)
            } else {
                AuthUiState.Error(
                    resultado.exceptionOrNull()?.message ?: "No se pudo crear la cuenta."
                )
            }
        }
    }

    fun login(correo: String, clave: String) {
        if (clave.length < 6) {
            uiState = AuthUiState.Error("La contraseña debe tener mínimo 6 caracteres")
            return
        }

        if (correo.isBlank()) {
            uiState = AuthUiState.Error("El correo no puede estar vacío")
            return
        }

        viewModelScope.launch {
            uiState = AuthUiState.Loading
            val correoLimpio = correo.trim()
            val usuario = repository.login(correoLimpio, clave)

            if (usuario == null) {
                uiState = AuthUiState.Error(
                    "Correo o contraseña incorrectos. Si aún no tienes cuenta, regístrate."
                )
            } else {
                uiState = AuthUiState.Success(usuario)
            }
        }
    }

    fun resetState() {
        uiState = AuthUiState.Idle
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            repository.cerrarSesion()
            uiState = AuthUiState.Idle
        }
    }
}
