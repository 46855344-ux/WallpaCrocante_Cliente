package com.example.crocanti_chiken_s5.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.crocanti_chiken_s5.data.local.entities.Producto
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {
    @Upsert
    suspend fun insertarProducto(producto: Producto)

    @Query("SELECT COUNT(*) FROM productos")
    suspend fun contarProductos(): Int

    @Query("SELECT * FROM productos WHERE disponible = 1")
    fun obtenerProductos(): Flow<List<Producto>>

    @Query("SELECT * FROM productos WHERE categoria = :categoria AND disponible = 1")
    fun obtenerProductosPorCategoria(categoria: String): Flow<List<Producto>>

    @Query("SELECT * FROM productos WHERE enPromocion = 1 AND disponible = 1")
    fun obtenerProductosEnPromo(): Flow<List<Producto>>

    @Query("SELECT * FROM productos WHERE (nombre LIKE '%' || :query || '%' OR categoria LIKE '%' || :query || '%') AND disponible = 1")
    fun buscarProducto(query: String): Flow<List<Producto>>

    @Query("SELECT * FROM productos WHERE id = :id LIMIT 1")
    suspend fun obtenerProductoPorId(id: Int): Producto?

    @Query("SELECT * FROM productos WHERE idRemoto = :idRemoto LIMIT 1")
    suspend fun obtenerProductoPorIdRemoto(idRemoto: Int): Producto?

    @Query("SELECT * FROM productos WHERE lower(trim(nombre)) = lower(trim(:nombre)) LIMIT 1")
    suspend fun obtenerProductoPorNombre(nombre: String): Producto?

    // Los productos locales que no existen en Neon se ocultan del menú,
    // pero no se borran para no romper el historial de pedidos (FK).
    @Query("UPDATE productos SET disponible = 0 WHERE idRemoto IS NULL")
    suspend fun ocultarProductosSinIdRemoto()

    // Un producto que ya no viene en el catálogo remoto (oculto o eliminado)
    // deja de mostrarse, pero se conserva para el historial.
    @Query("UPDATE productos SET disponible = 0 WHERE idRemoto IS NOT NULL AND idRemoto NOT IN (:idsRemotos)")
    suspend fun ocultarProductosRemotosAusentes(idsRemotos: List<Int>)

    @Query("UPDATE productos SET disponible = 0 WHERE idRemoto IS NOT NULL")
    suspend fun ocultarTodosProductosRemotos()

    @Query("UPDATE productos SET enPromocion = 0")
    suspend fun limpiarPromociones()

    @Query("UPDATE productos SET enPromocion = 1 WHERE idRemoto = :idRemoto")
    suspend fun marcarProductoEnPromocion(idRemoto: Int)

    @Query("SELECT idRemoto FROM productos WHERE enPromocion = 1 AND idRemoto IS NOT NULL")
    suspend fun obtenerIdsEnPromocion(): List<Int>

    /**
     * Reemplaza las marcas de promoción en una sola transacción.
     * Room invalida la consulta una vez al confirmar, así la pestaña
     * Promociones no se vacía y se vuelve a llenar en cada sincronización.
     */
    @Transaction
    suspend fun reemplazarPromociones(idsRemotos: List<Int>) {
        limpiarPromociones()
        idsRemotos.forEach { idRemoto ->
            if (idRemoto > 0) marcarProductoEnPromocion(idRemoto)
        }
    }
}
