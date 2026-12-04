package com.example.crocanti_chiken_s5.data.remote.api

import com.example.crocanti_chiken_s5.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @POST("api/auth/register")
    suspend fun registrarUsuario(@Body request: RegisterRequestDto): Response<LoginResponseDto>

    @GET("api/productos")
    suspend fun obtenerProductos(): Response<List<ProductoDto>>

    @GET("api/productos")
    suspend fun getProductos(): Response<List<ProductoDto>>

    @GET("api/productos/{id}")
    suspend fun obtenerProductoPorId(@Path("id") id: Int): Response<ProductoDto>

    @GET("api/promociones")
    suspend fun obtenerPromociones(): Response<List<PromocionDto>>

    @GET("api/pedidos")
    suspend fun obtenerPedidos(): Response<List<PedidoDto>>

    @GET("api/pedidos/{id}")
    suspend fun obtenerPedidoPorId(@Path("id") id: Int): Response<PedidoDto>

    @GET("api/pedidos/{id}/eventos")
    suspend fun obtenerEventosPedido(@Path("id") id: Int): Response<List<EventoPedidoDto>>

    @GET("api/pedidos/{id}/eta")
    suspend fun obtenerEta(@Path("id") id: Int): Response<EtaDto>

    @GET("api/pedidos/{id}/repartidor-ubicacion")
    suspend fun obtenerUbicacionRepartidor(
        @Path("id") id: Int
    ): Response<UbicacionRepartidorDto>

    @POST("api/pedidos")
    suspend fun registrarPedido(@Body pedido: PedidoDto): Response<PedidoDto>

    @GET("api/ml/combos")
    suspend fun obtenerCombos(
        @Query("productoIds") productoIds: String
    ): Response<List<ComboSugeridoDto>>

    @GET("api/pedidos/{id}/calificacion")
    suspend fun obtenerCalificacion(@Path("id") id: Int): Response<CalificacionDto?>

    @POST("api/pedidos/{id}/calificar")
    suspend fun calificarPedido(
        @Path("id") id: Int,
        @Body request: CalificarPedidoRequest
    ): Response<CalificacionDto>

    @POST("api/pedidos/{id}/cancelar")
    suspend fun cancelarPedido(@Path("id") id: Int): Response<CancelarPedidoResponseDto>
}
