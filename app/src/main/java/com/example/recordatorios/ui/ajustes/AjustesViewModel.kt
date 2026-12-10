package com.example.recordatorios.ui.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recordatorios.BuildConfig
import com.example.recordatorios.data.preferencias.PreferenciasRepository
import com.example.recordatorios.data.remoto.ModoServidor
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.model.OrdenRecordatorios
import com.example.recordatorios.model.Preferencias
import com.example.recordatorios.model.TemaApp
import com.example.recordatorios.ui.contenedor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AjustesUiState(
    val cargando: Boolean = true,
    val preferencias: Preferencias = Preferencias(),
    val urlBase: String = BuildConfig.API_BASE_URL,
    val usaServidorSimulado: Boolean = BuildConfig.USAR_SERVIDOR_SIMULADO,
    val modoServidor: ModoServidor = ModoServidor.NORMAL,
    val registrosEnServidor: Int = 0
)

class AjustesViewModel(
    private val preferencias: PreferenciasRepository,
    private val servidor: ServidorSimulado?
) : ViewModel() {

    val uiState: StateFlow<AjustesUiState> = combine(
        preferencias.preferencias,
        servidor?.modo ?: flowOf(ModoServidor.NORMAL),
        servidor?.cantidadRegistros ?: flowOf(0)
    ) { prefs, modo, cantidad ->
        AjustesUiState(cargando = false, preferencias = prefs, modoServidor = modo, registrosEnServidor = cantidad)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AjustesUiState())

    // Las escrituras en DataStore son suspendidas y se lanzan en viewModelScope (no bloquean la UI).
    fun onTemaSeleccionado(tema: TemaApp) = viewModelScope.launch { preferencias.cambiarTema(tema) }
    fun onMostrarCompletadosCambiado(valor: Boolean) =
        viewModelScope.launch { preferencias.cambiarMostrarCompletados(valor) }
    fun onOrdenSeleccionado(orden: OrdenRecordatorios) = viewModelScope.launch { preferencias.cambiarOrden(orden) }
    fun onGuardarValoresInvalidos() = viewModelScope.launch { preferencias.guardarValoresInvalidosDePrueba() }
    fun onRestablecer() = viewModelScope.launch { preferencias.restablecer() }
    fun onModoServidorSeleccionado(modo: ModoServidor) { servidor?.cambiarModo(modo) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val contenedor = contenedor()
                AjustesViewModel(contenedor.preferencias, contenedor.servidorSimulado)
            }
        }
    }
}
