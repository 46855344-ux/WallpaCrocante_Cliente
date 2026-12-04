package com.example.crocanti_chiken_s5

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.example.crocanti_chiken_s5.data.local.AppDatabase
import com.example.crocanti_chiken_s5.data.local.SeedData
import com.example.crocanti_chiken_s5.data.remote.RetrofitClient
import com.example.crocanti_chiken_s5.ui.navigation.AppNavigation
import com.example.crocanti_chiken_s5.ui.theme.CrocantiTheme
import com.example.crocanti_chiken_s5.util.NotificationHelper
import com.example.crocanti_chiken_s5.util.PedidoNotificador
import com.example.crocanti_chiken_s5.viewmodel.AuthViewModel
import com.example.crocanti_chiken_s5.viewmodel.CarritoViewModel
import com.example.crocanti_chiken_s5.viewmodel.MenuViewModel
import com.example.crocanti_chiken_s5.viewmodel.SyncViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var syncJob: Job? = null

    private val appContainer by lazy {
        (application as CrocantiApplication).container
    }

    private val authViewModel by lazy {
        AuthViewModel(appContainer.authRepository)
    }

    private val menuViewModel by lazy {
        MenuViewModel(appContainer.productoRepository)
    }

    private val carritoViewModel by lazy {
        CarritoViewModel(
            appContainer.carritoRepository,
            appContainer.pedidoRepository,
            appContainer.productoRepository,
            appContainer.syncRepository,
            RetrofitClient.apiService,
            appContainer.direccionRepository
        )
    }

    private val syncViewModel by lazy {
        SyncViewModel(
            appContainer.syncRepository,
            appContainer.connectivityObserver
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = AppDatabase.getDB(this)
        SeedData.insertarProductos(database)

        NotificationHelper.crearCanal(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }

        // Variante LAN: Android 17 exige permiso de red local para conectarse
        // a la IP de la PC. En el build loopback (127.0.0.1) no se solicita.
        if (Build.VERSION.SDK_INT >= 37 && BuildConfig.RED_LOCAL &&
            ContextCompat.checkSelfPermission(
                this,
                "android.permission.ACCESS_LOCAL_NETWORK"
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf("android.permission.ACCESS_LOCAL_NETWORK"),
                1002
            )
        }

        val notificador = PedidoNotificador(this)
        lifecycleScope.launch {
            appContainer.pedidoRepository.obtenerPedidos().collect { pedidos ->
                notificador.observar(pedidos)
            }
        }

        setContent {
            CrocantiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    AppNavigation(
                        navController = navController,
                        authViewModel = authViewModel,
                        menuViewModel = menuViewModel,
                        carritoViewModel = carritoViewModel,
                        syncViewModel = syncViewModel,
                        pedidoRepository = appContainer.pedidoRepository,
                        syncRepository = appContainer.syncRepository
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        iniciarSincronizacionAutomatica()
    }

    override fun onPause() {
        super.onPause()
        syncJob?.cancel()
        syncJob = null
    }

    // Sincronización casi en tiempo real mientras la app está visible:
    // sube operaciones pendientes y descarga catálogo, promociones e historial.
    private fun iniciarSincronizacionAutomatica() {
        syncJob?.cancel()
        syncJob = lifecycleScope.launch {
            while (isActive) {
                appContainer.syncRepository.sincronizarPendientes()
                delay(INTERVALO_SINCRONIZACION_MS)
            }
        }
    }

    private companion object {
        const val INTERVALO_SINCRONIZACION_MS = 5_000L
    }
}
