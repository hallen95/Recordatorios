package com.example.recordatorios.ui.crear

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recordatorios.data.RecordatorioRepository
import com.example.recordatorios.model.DatosRecordatorio
import com.example.recordatorios.navegacion.Rutas
import com.example.recordatorios.ui.contenedor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CrearViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositorio: RecordatorioRepository
) : ViewModel() {

    private val idEdicion: String? = savedStateHandle[Rutas.ARG_ID]

    private val _uiState = MutableStateFlow(
        validar(
            CrearUiState(
                idEdicion = idEdicion,
                cargandoDatos = idEdicion != null,
                categoriasDisponibles = repositorio.categorias
            )
        )
    )
    val uiState: StateFlow<CrearUiState> = _uiState.asStateFlow()

    init {
        if (idEdicion != null) cargarParaEditar(idEdicion)
    }

    fun onEvento(evento: EventoCrear) {
        when (evento) {
            is EventoCrear.TituloCambiado -> actualizarCampos { copy(titulo = evento.valor) }
            is EventoCrear.DescripcionCambiada -> actualizarCampos { copy(descripcion = evento.valor) }
            is EventoCrear.CategoriaSeleccionada -> actualizarCampos { copy(categoria = evento.categoria) }
            is EventoCrear.PrioridadSeleccionada -> actualizarCampos { copy(prioridad = evento.prioridad) }
            is EventoCrear.EstadoSeleccionado -> actualizarCampos { copy(estado = evento.estado) }
            EventoCrear.Guardar -> guardar()
        }
    }

    private fun cargarParaEditar(id: String) {
        viewModelScope.launch {
            val existente = repositorio.observarRecordatorio(id).first()
            _uiState.update {
                if (existente == null) it.copy(cargandoDatos = false, errorGuardado = "El recordatorio ya no existe.")
                else validar(
                    it.copy(
                        cargandoDatos = false,
                        titulo = existente.titulo,
                        descripcion = existente.descripcion.orEmpty(),
                        categoria = existente.categoria,
                        prioridad = existente.prioridad,
                        estado = existente.estado
                    )
                )
            }
        }
    }

    /** Cada cambio produce una nueva instancia validada del estado. */
    private fun actualizarCampos(cambio: CrearUiState.() -> CrearUiState) {
        _uiState.update { actual ->
            validar(actual.cambio().copy(mostrarErrores = true, errorGuardado = null))
        }
    }

    private fun validar(estado: CrearUiState): CrearUiState = estado.copy(
        errorTitulo = if (estado.titulo.trim().length < MIN_CARACTERES_TITULO)
            "El título debe tener al menos $MIN_CARACTERES_TITULO caracteres." else null,
        errorDescripcion = if (estado.descripcion.length > MAX_CARACTERES_DESCRIPCION)
            "La descripción no puede superar los $MAX_CARACTERES_DESCRIPCION caracteres." else null,
        errorCategoria = if (estado.categoria == null || estado.categoria !in estado.categoriasDisponibles)
            "Seleccioná una categoría de la lista." else null,
        errorPrioridad = if (estado.prioridad == null) "Seleccioná una prioridad." else null
    )

    /** Guarda en Room (local-first): funciona igual con o sin conexión. */
    private fun guardar() {
        val actual = _uiState.value
        if (!actual.puedeGuardar) {
            _uiState.update { it.copy(mostrarErrores = true) }
            return
        }
        _uiState.update { it.copy(enviando = true, errorGuardado = null) }
        viewModelScope.launch {
            try {
                val datos = DatosRecordatorio(
                    titulo = actual.titulo.trim(),
                    descripcion = actual.descripcion.trim().ifBlank { null },
                    categoria = requireNotNull(actual.categoria),
                    prioridad = requireNotNull(actual.prioridad),
                    estado = actual.estado
                )
                if (actual.idEdicion == null) repositorio.crear(datos)
                else repositorio.actualizar(actual.idEdicion, datos)
                _uiState.update { it.copy(enviando = false, guardadoExitoso = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Error de almacenamiento local: se informa y se conservan los datos del formulario.
                _uiState.update {
                    it.copy(enviando = false, errorGuardado = "No se pudo guardar en el dispositivo: ${e.message}")
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { CrearViewModel(createSavedStateHandle(), contenedor().repositorio) }
        }
    }
}
