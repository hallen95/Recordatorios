package com.example.recordatorios.ui.detalle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recordatorios.data.RecordatorioRepository
import com.example.recordatorios.model.Recordatorio
import com.example.recordatorios.navegacion.Rutas
import com.example.recordatorios.ui.contenedor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DetalleUiState {
    data object Cargando : DetalleUiState
    data class Exito(val recordatorio: Recordatorio) : DetalleUiState
    data class Error(val mensaje: String) : DetalleUiState
    data object Eliminado : DetalleUiState
}

class DetalleViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositorio: RecordatorioRepository
) : ViewModel() {

    // Solo se recibe el identificador desde la navegación.
    private val id: String = checkNotNull(savedStateHandle[Rutas.ARG_ID])

    private val _uiState = MutableStateFlow<DetalleUiState>(DetalleUiState.Cargando)
    val uiState: StateFlow<DetalleUiState> = _uiState.asStateFlow()

    private var observacion: Job? = null

    init {
        observar()
    }

    fun onReintentar() = observar()

    fun onEliminar() {
        observacion?.cancel()
        viewModelScope.launch {
            repositorio.eliminar(id)
            _uiState.update { DetalleUiState.Eliminado }
        }
    }

    /** Observa el registro en Room: si se edita o sincroniza, la pantalla se actualiza sola. */
    private fun observar() {
        observacion?.cancel()
        observacion = viewModelScope.launch {
            _uiState.update { DetalleUiState.Cargando }
            repositorio.observarRecordatorio(id)
                .catch { e -> _uiState.update { DetalleUiState.Error("No se pudo leer el recordatorio: ${e.message}") } }
                .collect { recordatorio ->
                    _uiState.update {
                        if (recordatorio != null) DetalleUiState.Exito(recordatorio)
                        else DetalleUiState.Error("No se encontró el recordatorio solicitado.")
                    }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DetalleViewModel(createSavedStateHandle(), contenedor().repositorio) }
        }
    }
}
