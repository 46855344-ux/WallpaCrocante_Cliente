package com.example.crocanti_chiken_s5.data.repository

import com.example.crocanti_chiken_s5.data.local.dao.ProductoDao
import com.example.crocanti_chiken_s5.data.local.entities.Producto
import com.example.crocanti_chiken_s5.data.mapper.reconciliarCon
import com.example.crocanti_chiken_s5.data.remote.api.ApiService
import com.example.crocanti_chiken_s5.data.remote.dto.ProductoDto
import kotlinx.coroutines.flow.Flow

class ProductoRepository(
    private val productoDao: ProductoDao,
    private val apiService: ApiService
) {

    /**
     * Devuelve el flujo del catálogo local filtrando los productos disponibles.
     */
    fun getProductos(): Flow<List<Producto>> = productoDao.obtenerProductos()

    fun getProductosPorCategoria(categoria: String): Flow<List<Producto>> =
        productoDao.obtenerProductosPorCategoria(categoria)

    fun getProductosEnPromo(): Flow<List<Producto>> =
        productoDao.obtenerProductosEnPromo()

    fun buscarProducto(query: String): Flow<List<Producto>> =
        productoDao.buscarProducto(query)

    suspend fun getProductoPorId(id: Int): Producto? =
        productoDao.obtenerProductoPorId(id)

    suspend fun getProductoPorIdRemoto(idRemoto: Int): Producto? =
        productoDao.obtenerProductoPorIdRemoto(idRemoto)

    suspend fun insertarProducto(producto: Producto) {
        productoDao.insertarProducto(producto)
    }

    /**
     * Sincronización Offline-First:
     * Descarga el catálogo de productos gestionados por el Administrador desde la API REST
     * y reconcilia la base de datos local Room por id remoto o por nombre.
     */
    suspend fun actualizarCatalogoRemoto(): Result<Unit> {
        return try {
            val response = apiService.obtenerProductos()
            if (response.isSuccessful && response.body() != null) {
                reconciliarCatalogo(response.body()!!)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Respuesta fallida del servidor: ${response.code()}"))
            }
        } catch (e: Exception) {
            // Maneja fallos de red sin romper la consulta local en Room
            Result.failure(e)
        }
    }

    /**
     * Evita duplicar productos: si ya existe una fila con el mismo id remoto o
     * con el mismo nombre, se actualiza conservando su id local (y por ende las
     * referencias del carrito y del historial de pedidos).
     */
    suspend fun reconciliarCatalogo(productosDto: List<ProductoDto>) {
        for (dto in productosDto) {
            val existente = productoDao.obtenerProductoPorIdRemoto(dto.id)
                ?: productoDao.obtenerProductoPorNombre(dto.nombre)

            dto.reconciliarCon(existente)?.let { productoDao.insertarProducto(it) }
        }

        // Los productos sembrados localmente que no existen en Neon se ocultan
        // del menú; se conservan para no romper pedidos históricos.
        if (productosDto.isNotEmpty()) {
            productoDao.ocultarProductosSinIdRemoto()
        }

        // Los productos remotos que dejaron de estar disponibles también se
        // ocultan en la copia local.
        val idsRemotos = productosDto.map { it.id }
        if (idsRemotos.isEmpty()) {
            productoDao.ocultarTodosProductosRemotos()
        } else {
            productoDao.ocultarProductosRemotosAusentes(idsRemotos)
        }
    }
}
