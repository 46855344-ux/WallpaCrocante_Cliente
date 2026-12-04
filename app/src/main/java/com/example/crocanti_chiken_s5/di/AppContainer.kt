package com.example.crocanti_chiken_s5.di

import android.content.Context
import com.example.crocanti_chiken_s5.data.local.AppDatabase
import com.example.crocanti_chiken_s5.data.local.session.SessionManager
import com.example.crocanti_chiken_s5.data.remote.RetrofitClient
import com.example.crocanti_chiken_s5.data.repository.*
import com.example.crocanti_chiken_s5.util.ConnectivityObserver

interface AppContainer {
    val authRepository: AuthRepository
    val productoRepository: ProductoRepository
    val carritoRepository: CarritoRepository
    val pedidoRepository: PedidoRepository
    val direccionRepository: DireccionRepository
    val syncRepository: SyncRepository
    val sessionManager: SessionManager
    val connectivityObserver: ConnectivityObserver
}

class AppDataContainer(private val context: Context) : AppContainer {
    private val database: AppDatabase by lazy {
        AppDatabase.getDB(context)
    }

    override val sessionManager: SessionManager by lazy {
        SessionManager(context)
    }

    override val authRepository: AuthRepository by lazy {
        AuthRepository(
            database.usuarioDao(),
            RetrofitClient.apiService,
            sessionManager
        )
    }

    override val productoRepository: ProductoRepository by lazy {
        ProductoRepository(
            database.productoDao(),
            RetrofitClient.apiService
        )
    }

    override val carritoRepository: CarritoRepository by lazy {
        CarritoRepository(database.carritoItemDao())
    }

    override val pedidoRepository: PedidoRepository by lazy {
        PedidoRepository(
            database,
            database.pedidoDao(),
            database.detallePedidoDao(),
            database.operacionPendienteDao()
        )
    }

    override val direccionRepository: DireccionRepository by lazy {
        DireccionRepository(context)
    }

    override val syncRepository: SyncRepository by lazy {
        SyncRepository(
            RetrofitClient.apiService,
            database.operacionPendienteDao(),
            database.productoDao(),
            database.pedidoDao(),
            database.detallePedidoDao(),
            database.syncMetadataDao(),
            sessionManager,
            authRepository
        )
    }

    override val connectivityObserver: ConnectivityObserver by lazy {
        ConnectivityObserver(context)
    }
}
