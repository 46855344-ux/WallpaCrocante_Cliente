package com.example.crocanti_chiken_s5.data.repository

import com.example.crocanti_chiken_s5.data.local.dao.UsuarioDao
import com.example.crocanti_chiken_s5.data.local.entities.Usuario
import com.example.crocanti_chiken_s5.data.local.session.SessionManager
import com.example.crocanti_chiken_s5.data.remote.TokenStore
import com.example.crocanti_chiken_s5.data.remote.api.ApiService
import com.example.crocanti_chiken_s5.data.remote.dto.LoginRequestDto
import com.example.crocanti_chiken_s5.data.remote.dto.RegisterRequestDto
import com.example.crocanti_chiken_s5.util.ClaveUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepository(
    private val usuarioDao: UsuarioDao,
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {

    /**
     * Registro offline-first: en Room se guarda el hash de la clave y la
     * operación se replica en Neon cuando hay red. El backend recibe la
     * clave en claro una sola vez para aplicarle bcrypt.
     */
    suspend fun registrar(usuario: Usuario): Result<Unit> {
        val clavePlana = usuario.clave
        return try {
            val hashLocal = withContext(Dispatchers.Default) { ClaveUtil.hashear(clavePlana) }
            usuarioDao.registrar(usuario.copy(clave = hashLocal))

            val respuesta = apiService.registrarUsuario(
                RegisterRequestDto(
                    nombre = usuario.nombre,
                    correo = usuario.correo,
                    clave = clavePlana,
                    rol = usuario.rol
                )
            )

            var token: String? = null
            if (respuesta.isSuccessful) {
                val body = respuesta.body()
                token = body?.token
                val idRemoto = body?.id
                if (idRemoto != null && idRemoto > 0) {
                    usuarioDao.actualizarIdRemoto(usuario.correo, idRemoto)
                }
            } else if (respuesta.code() == 409) {
                // Ya existe en Neon: solo se acepta si la clave coincide.
                token = iniciarSesionRemota(usuario.correo, clavePlana)
                if (token == null) {
                    usuarioDao.eliminarPorCorreo(usuario.correo)
                    sessionManager.cerrarSesion()
                    return Result.failure(
                        Exception("Ya existe una cuenta con ese correo y la contraseña no coincide.")
                    )
                }
            } else if (respuesta.code() in 400..499) {
                usuarioDao.eliminarPorCorreo(usuario.correo)
                sessionManager.cerrarSesion()
                return Result.failure(
                    Exception("No se pudo registrar la cuenta (código ${respuesta.code()}).")
                )
            }

            sessionManager.guardarSesion(
                usuario.correo,
                usuario.nombre,
                usuario.rol,
                token
            )

            Result.success(Unit)
        } catch (e: Exception) {
            // Sin red el registro local (con hash) se conserva. El token se
            // obtiene al iniciar sesión cuando vuelva la conexión.
            sessionManager.guardarSesion(usuario.correo, usuario.nombre, usuario.rol, null)
            Result.success(Unit)
        }
    }

    /**
     * Autenticación remota primero. Si no hay red, se permite el acceso a un
     * usuario que ya se autenticó antes en este dispositivo, comparando el
     * hash local. Una clave incorrecta nunca abre la sesión.
     */
    suspend fun login(correo: String, clave: String): Usuario? {
        val correoLimpio = correo.trim()
        val respuesta = try {
            apiService.login(LoginRequestDto(correoLimpio, clave))
        } catch (_: Exception) {
            null
        }

        if (respuesta != null) {
            if (respuesta.isSuccessful && respuesta.body() != null) {
                val body = respuesta.body()!!
                val existente = usuarioDao.obtenerPorCorreo(body.correo)
                val hashLocal = withContext(Dispatchers.Default) { ClaveUtil.hashear(clave) }
                val usuario = Usuario(
                    id = existente?.id ?: 0,
                    nombre = body.nombre,
                    correo = body.correo,
                    clave = hashLocal,
                    rol = body.rol,
                    idRemoto = body.id
                )
                usuarioDao.registrar(usuario)
                sessionManager.guardarSesion(
                    usuario.correo,
                    usuario.nombre,
                    usuario.rol,
                    body.token
                )
                return usuario
            }
            // El servidor respondió y rechazó las credenciales.
            if (respuesta.code() == 401 || respuesta.code() == 403) return null
        }

        // Sin conexión (o error 5xx): modo offline para usuarios ya conocidos.
        val local = usuarioDao.obtenerPorCorreo(correoLimpio) ?: return null
        val claveValida = withContext(Dispatchers.Default) {
            ClaveUtil.verificar(clave, local.clave)
        }
        if (!claveValida) return null

        val actualizado = if (!ClaveUtil.esHash(local.clave)) {
            val hashLocal = withContext(Dispatchers.Default) { ClaveUtil.hashear(clave) }
            local.copy(clave = hashLocal).also { usuarioDao.registrar(it) }
        } else {
            local
        }
        sessionManager.guardarSesion(
            actualizado.correo,
            actualizado.nombre,
            actualizado.rol,
            sessionManager.obtenerToken()
        )
        return actualizado
    }

    /**
     * Restaura el JWT persistido. No se reenvía la contraseña al servidor:
     * si el token expiró, el usuario debe iniciar sesión de nuevo.
     */
    suspend fun asegurarToken(): Boolean {
        if (TokenStore.hayToken()) return true
        val guardado = sessionManager.obtenerToken()?.takeIf { it.isNotBlank() } ?: return false
        TokenStore.actualizar(guardado)
        return true
    }

    suspend fun cerrarSesion() {
        sessionManager.cerrarSesion()
    }

    private suspend fun iniciarSesionRemota(correo: String, clave: String): String? {
        return try {
            val login = apiService.login(LoginRequestDto(correo, clave))
            if (login.isSuccessful) login.body()?.token?.takeIf { it.isNotBlank() } else null
        } catch (e: Exception) {
            null
        }
    }
}
