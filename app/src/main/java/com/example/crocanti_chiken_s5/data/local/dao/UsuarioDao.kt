package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.crocanti_chiken_s5.data.local.entities.Usuario

@Dao
interface UsuarioDao {
    // REPLACE permite volver a registrarse con el mismo correo sin fallar
    // por la clave primaria local.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun registrar(usuario: Usuario)

    @Query("SELECT * FROM usuarios WHERE lower(correo)=lower(:correo) LIMIT 1")
    suspend fun obtenerPorCorreo(correo: String): Usuario?

    @Query("UPDATE usuarios SET idRemoto = :idRemoto WHERE correo = :correo")
    suspend fun actualizarIdRemoto(correo: String, idRemoto: Int)

    @Query("DELETE FROM usuarios WHERE lower(correo) = lower(:correo)")
    suspend fun eliminarPorCorreo(correo: String)
}
