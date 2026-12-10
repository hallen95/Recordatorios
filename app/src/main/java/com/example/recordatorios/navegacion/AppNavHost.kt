package com.example.recordatorios.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recordatorios.ui.ajustes.PantallaAjustes
import com.example.recordatorios.ui.crear.PantallaCrear
import com.example.recordatorios.ui.detalle.PantallaDetalle
import com.example.recordatorios.ui.lista.PantallaLista

/**
 * Grafo de navegación. El NavController vive acá y las pantallas solo
 * reciben lambdas: ninguna conoce el NavController.
 */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val argumentoId = listOf(navArgument(Rutas.ARG_ID) { type = NavType.StringType })

    NavHost(
        navController = navController,
        startDestination = Rutas.LISTA,
        modifier = modifier
    ) {
        composable(Rutas.LISTA) {
            PantallaLista(
                onCrearRecordatorio = { navController.navigate(Rutas.CREAR) },
                onRecordatorioClick = { id -> navController.navigate(Rutas.detalle(id)) },
                onAbrirAjustes = { navController.navigate(Rutas.AJUSTES) }
            )
        }
        composable(Rutas.CREAR) {
            // popBackStack vuelve al listado existente, sin apilar una copia nueva.
            PantallaCrear(
                onGuardar = { navController.popBackStack() },
                onCancelar = { navController.popBackStack() }
            )
        }
        composable(Rutas.EDITAR, arguments = argumentoId) {
            PantallaCrear(
                onGuardar = { navController.popBackStack() },
                onCancelar = { navController.popBackStack() }
            )
        }
        composable(Rutas.DETALLE, arguments = argumentoId) {
            PantallaDetalle(
                onVolver = { navController.popBackStack() },
                onEditar = { id -> navController.navigate(Rutas.editar(id)) }
            )
        }
        composable(Rutas.AJUSTES) {
            PantallaAjustes(onVolver = { navController.popBackStack() })
        }
    }
}
