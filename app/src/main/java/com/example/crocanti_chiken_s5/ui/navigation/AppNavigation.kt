package com.example.crocanti_chiken_s5.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.crocanti_chiken_s5.data.local.entities.Usuario
import com.example.crocanti_chiken_s5.data.repository.PedidoRepository
import com.example.crocanti_chiken_s5.data.repository.SyncRepository
import com.example.crocanti_chiken_s5.ui.screens.*
import com.example.crocanti_chiken_s5.viewmodel.AuthViewModel
import com.example.crocanti_chiken_s5.viewmodel.CarritoViewModel
import com.example.crocanti_chiken_s5.viewmodel.MenuViewModel
import com.example.crocanti_chiken_s5.viewmodel.SyncViewModel

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val HOME = "home"
    const val LIST = "list"
    const val DETAIL = "detail/{productoId}"
    const val CARRITO = "carrito"
    const val CONFIRMAR_PEDIDO = "confirmar_pedido"
    const val PEDIDO_CONFIRMADO = "pedido_confirmado"
    const val HISTORIAL_PEDIDOS = "historial_pedidos"
    const val SEGUIMIENTO = "seguimiento/{pedidoId}"
    const val SYNC = "sync"

    fun seguimiento(pedidoId: Int): String = "seguimiento/$pedidoId"
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    menuViewModel: MenuViewModel,
    carritoViewModel: CarritoViewModel,
    syncViewModel: SyncViewModel,
    pedidoRepository: PedidoRepository,
    syncRepository: SyncRepository
) {
    var usuarioActual by remember { mutableStateOf<Usuario?>(null) }

    val actividad = LocalContext.current as? Activity

    // Vuelve a HOME sin dejar el NavHost vacío. Si HOME ya no está en la
    // pila (por ejemplo, tras recrear la actividad), navega a HOME.
    val volverAlHome: () -> Unit = {
        val volvio = navController.popBackStack(Routes.HOME, inclusive = false)
        if (!volvio) {
            navController.navigate(Routes.HOME) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Para pantallas hijas: si no hay una pantalla anterior, usa un destino
    // seguro en lugar de dejar la aplicación en blanco.
    val volverAtras: (String) -> Unit = { destino ->
        val volvio = navController.popBackStack()
        if (!volvio) {
            navController.navigate(destino) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen {
                navController.navigate(Routes.LOGIN) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                }
            }
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = { usuario ->
                    usuarioActual = usuario
                    carritoViewModel.establecerUsuario(usuario)
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onIrRegistro = {
                    navController.navigate(Routes.REGISTRO)
                }
            )
        }

        composable(Routes.REGISTRO) {
            RegistroScreen(
                viewModel = authViewModel,
                onRegistroExitoso = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.REGISTRO) { inclusive = true }
                    }
                },
                onVolverLogin = {
                    volverAtras(Routes.LOGIN)
                }
            )
        }

        composable(Routes.HOME) {
            val usuario = usuarioActual ?: Usuario(0, "Cliente Crocanti", "cliente@crocanti.pe", "", "cliente")
            HomeScreen(
                usuario = usuario,
                syncViewModel = syncViewModel,
                onIrAMenu = { navController.navigate(Routes.LIST) },
                onIrAHistorial = { navController.navigate(Routes.HISTORIAL_PEDIDOS) },
                onAbrirSync = { navController.navigate(Routes.SYNC) },
                onCerrarSesion = {
                    authViewModel.cerrarSesion()
                    carritoViewModel.vaciarCarrito()
                    usuarioActual = null
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HISTORIAL_PEDIDOS) {
            HistorialPedidosScreen(
                pedidoRepository = pedidoRepository,
                syncRepository = syncRepository,
                syncViewModel = syncViewModel,
                onAbrirSync = { navController.navigate(Routes.SYNC) },
                onBackClick = volverAlHome,
                onPedidoClick = { pedidoId ->
                    navController.navigate(Routes.seguimiento(pedidoId))
                }
            )
        }

        composable(Routes.SYNC) {
            SyncScreen(
                viewModel = syncViewModel,
                onBackClick = { volverAtras(Routes.HOME) }
            )
        }

        composable(
            route = Routes.SEGUIMIENTO,
            arguments = listOf(navArgument("pedidoId") { type = NavType.IntType })
        ) { backStackEntry ->
            val pedidoId = backStackEntry.arguments?.getInt("pedidoId") ?: 0
            SeguimientoPedidoScreen(
                pedidoId = pedidoId,
                pedidoRepository = pedidoRepository,
                syncRepository = syncRepository,
                onBackClick = { volverAtras(Routes.HOME) }
            )
        }

        composable(Routes.LIST) {
            ListScreen(
                viewModel = menuViewModel,
                onProductoClick = { id -> navController.navigate("detail/$id") },
                onCarritoClick = { navController.navigate(Routes.CARRITO) },
                onAddToCart = { producto -> carritoViewModel.agregarProducto(producto) }
            )
        }

        composable(Routes.DETAIL) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("productoId")?.toIntOrNull() ?: 0
            val producto = menuViewModel.getProductoPorId(id)
            if (producto != null) {
                DetailScreen(
                    producto = producto,
                    onBackClick = { volverAtras(Routes.LIST) },
                    onAgregarCarrito = {
                        carritoViewModel.agregarProducto(producto)
                        volverAtras(Routes.LIST)
                    }
                )
            } else {
                // Si el producto no está cargado (por ejemplo, tras recrear
                // la actividad), no se deja la pantalla en blanco.
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Producto no disponible")
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { volverAtras(Routes.LIST) }) {
                            Text("Volver al menú")
                        }
                    }
                }
            }
        }

        composable(Routes.CARRITO) {
            CarritoScreen(
                viewModel = carritoViewModel,
                onBackClick = { volverAtras(Routes.LIST) },
                onConfirmarPedido = { navController.navigate(Routes.CONFIRMAR_PEDIDO) }
            )
        }

        composable(Routes.CONFIRMAR_PEDIDO) {
            ConfirmarPedidoScreen(
                viewModel = carritoViewModel,
                onPedidoConfirmado = {
                    navController.navigate(Routes.PEDIDO_CONFIRMADO) {
                        popUpTo(Routes.CARRITO) { inclusive = true }
                    }
                },
                onVolver = { volverAtras(Routes.CARRITO) }
            )
        }

        composable(Routes.PEDIDO_CONFIRMADO) {
            val pedido = carritoViewModel.uiState.pedidoConfirmado
            if (pedido != null) {
                PedidoConfirmadoScreen(
                    pedido = pedido,
                    onVolverAlInicio = {
                        carritoViewModel.vaciarCarrito()
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    },
                    onVerSeguimiento = { pedidoId ->
                        navController.navigate(Routes.seguimiento(pedidoId))
                    }
                )
            } else {
                // El estado del pedido se pierde si Android recrea la
                // actividad. En vez de una pantalla en blanco, se vuelve
                // al inicio.
                LaunchedEffect(Unit) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }

    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val esPantallaRaiz = rutaActual == Routes.HOME ||
        rutaActual == Routes.LOGIN ||
        rutaActual == Routes.SPLASH

    // En HOME/LOGIN/SPLASH, el botón atrás debe salir de la app, no dejar
    // el NavHost vacío.
    BackHandler(enabled = esPantallaRaiz) {
        actividad?.finish()
    }

    // Si una pantalla hija quedó como única entrada (por ejemplo, tras una
    // recreación), se vuelve a un destino seguro en lugar de mostrar una
    // pantalla blanca.
    val destinoSeguro = when (rutaActual) {
        Routes.REGISTRO -> Routes.LOGIN
        Routes.DETAIL -> Routes.LIST
        Routes.CARRITO -> Routes.LIST
        Routes.CONFIRMAR_PEDIDO -> Routes.CARRITO
        else -> Routes.HOME
    }

    BackHandler(
        enabled = rutaActual != null &&
            !esPantallaRaiz &&
            navController.previousBackStackEntry == null
    ) {
        navController.navigate(destinoSeguro) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
}
