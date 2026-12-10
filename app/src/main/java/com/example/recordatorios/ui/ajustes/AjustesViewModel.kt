package com.example.recordatorios.ui.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recordatorios.BuildConfig
import com.example.recordatorios.data.RecordatorioRepository
import com.example.recordatorios.data.auth.AuthRepository
import com.example.recordatorios.data.auth.EstadoSesion
import com.example.recordatorios.data.preferencias.PreferenciasRepository
import com.example.recordatorios.model.OrdenRecordatorios
import com.example.recordatorios.model.Preferencias
import com.example.recordatorios.model.TemaApp
import com.example.recordatorios.ui.contenedor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AjustesUiState(
    val cargando: Boolean = true,
    val preferencias: Preferencias = Preferencias(),
    val email: String? = null,
    val uid: String? = null,
    val version: String = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    val entorno: String = BuildConfig.ENTORNO,
    val raizFirestore: String = BuildConfig.FIRESTORE_RAIZ,
    val pruebaSeguridad: PruebaSeguridad = PruebaSeguridad(),
    val confirmarCierre: Int? = null   // cantidad de pendientes a confirmar antes de cerrar sesión
)

data class PruebaSeguridad(
    val uidAjeno: String = "",
    val enCurso: Boolean = false,
    val resultados: List<String> = emptyList()
)

class AjustesViewModel(
    private val preferencias: PreferenciasRepository,
    private val repositorio: RecordatorioRepository,
    auth: AuthRepository
) : ViewModel() {

    private val estadoLocal = MutableStateFlow(Pair(PruebaSeguridad(), null as Int?))

    val uiState: StateFlow<AjustesUiState> = combine(
        preferencias.preferencias, auth.estadoSesion, estadoLocal
    ) { prefs, sesion, (prueba, confirmar) ->
        val usuario = (sesion as? EstadoSesion.Activa)?.usuario
        AjustesUiState(
            cargando = false, preferencias = prefs, email = usuario?.email, uid = usuario?.uid,
            pruebaSeguridad = prueba, confirmarCierre = confirmar
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AjustesUiState())

    // Preferencias: escrituras suspendidas en viewModelScope.
    fun onTemaSeleccionado(tema: TemaApp) = viewModelScope.launch { preferencias.cambiarTema(tema) }
    fun onMostrarCompletadosCambiado(valor: Boolean) =
        viewModelScope.launch { preferencias.cambiarMostrarCompletados(valor) }
    fun onOrdenSeleccionado(orden: OrdenRecordatorios) = viewModelScope.launch { preferencias.cambiarOrden(orden) }
    fun onGuardarValoresInvalidos() = viewModelScope.launch { preferencias.guardarValoresInvalidosDePrueba() }
    fun onRestablecer() = viewModelScope.launch { preferencias.restablecer() }

    // Cierre de sesión: si hay cambios sin subir, primero se pide confirmación.
    fun onCerrarSesion() = viewModelScope.launch {
        val pendientes = repositorio.contarPendientes()
        if (pendientes > 0) estadoLocal.update { it.copy(second = pendientes) }
        else repositorio.cerrarSesion()
    }
    fun onConfirmarCierre() = viewModelScope.launch {
        estadoLocal.update { it.copy(second = null) }
        repositorio.cerrarSesion()
    }
    fun onCancelarCierre() = estadoLocal.update { it.copy(second = null) }

    // Prueba de autorización contra las reglas de Firestore.
    fun onUidAjenoCambiado(valor: String) =
        estadoLocal.update { it.copy(first = it.first.copy(uidAjeno = valor.trim())) }

    fun onProbarAccesoAjeno() {
        val uidAjeno = estadoLocal.value.first.uidAjeno
        if (uidAjeno.isBlank()) return
        estadoLocal.update { it.copy(first = it.first.copy(enCurso = true, resultados = emptyList())) }
        viewModelScope.launch {
            val resultados = repositorio.probarAccesoAOtraCuenta(uidAjeno)
            estadoLocal.update { it.copy(first = it.first.copy(enCurso = false, resultados = resultados)) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = contenedor()
                AjustesViewModel(c.preferencias, c.repositorio, c.auth)
            }
        }
    }
}
