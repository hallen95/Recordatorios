package com.example.recordatorios.ui.lista

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recordatorios.data.EstadoSincronizacion
import com.example.recordatorios.data.RecordatorioRepository
import com.example.recordatorios.ui.contenedor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ListaViewModel(
    private val repositorio: RecordatorioRepository   // depende de la interfaz
) : ViewModel() {

    private val _uiState = MutableStateFlow<ListaUiState>(ListaUiState.Cargando)
    val uiState: StateFlow<ListaUiState> = _uiState.asStateFlow()

    /** Estado de la sincronización (conexión, pendientes, errores recuperables). */
    val estadoSincronizacion: StateFlow<EstadoSincronizacion> = repositorio.estadoSincronizacion

    private var observacion: Job? = null

    init {
        observar()
    }

    fun onReintentar() = observar()

    fun onSincronizar() = repositorio.sincronizar()

    /** Observa Room: cada cambio en la base llega solo a la pantalla. */
    private fun observar() {
        observacion?.cancel()
        observacion = viewModelScope.launch {
            _uiState.update { ListaUiState.Cargando }
            repositorio.observarRecordatorios()
                .catch { e ->
                    _uiState.update { ListaUiState.Error("No se pudieron leer los datos guardados: ${e.message}") }
                }
                .collect { lista ->
                    _uiState.update {
                        if (lista.isEmpty()) ListaUiState.Vacio else ListaUiState.ConDatos(lista)
                    }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ListaViewModel(contenedor().repositorio) }
        }
    }
}
