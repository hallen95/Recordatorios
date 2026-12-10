package com.example.recordatorios.ui.crear

import com.example.recordatorios.model.Categoria
import com.example.recordatorios.model.EstadoRecordatorio
import com.example.recordatorios.model.Prioridad

const val MIN_CARACTERES_TITULO = 4
const val MAX_CARACTERES_DESCRIPCION = 200

/** Estado inmutable de la pantalla de creación / edición. */
data class CrearUiState(
    val idEdicion: String? = null,          // null = crear; con valor = editar ese registro
    val cargandoDatos: Boolean = false,
    // Valores actuales de los campos
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: Categoria? = null,
    val prioridad: Prioridad? = null,
    val estado: EstadoRecordatorio = EstadoRecordatorio.Pendiente,
    val categoriasDisponibles: List<Categoria> = emptyList(),
    val prioridadesDisponibles: List<Prioridad> = Prioridad.todas(),
    val estadosDisponibles: List<EstadoRecordatorio> = EstadoRecordatorio.todos(),
    // Mensajes de validación
    val errorTitulo: String? = null,
    val errorDescripcion: String? = null,
    val errorCategoria: String? = null,
    val errorPrioridad: String? = null,
    val mostrarErrores: Boolean = false,
    // Envío
    val enviando: Boolean = false,
    val guardadoExitoso: Boolean = false,
    val errorGuardado: String? = null
) {
    val formularioValido: Boolean
        get() = errorTitulo == null && errorDescripcion == null &&
                errorCategoria == null && errorPrioridad == null

    val puedeGuardar: Boolean
        get() = formularioValido && !enviando && !guardadoExitoso && !cargandoDatos

    val esEdicion: Boolean get() = idEdicion != null
}

/** Eventos que la interfaz envía al ViewModel. */
sealed interface EventoCrear {
    data class TituloCambiado(val valor: String) : EventoCrear
    data class DescripcionCambiada(val valor: String) : EventoCrear
    data class CategoriaSeleccionada(val categoria: Categoria) : EventoCrear
    data class PrioridadSeleccionada(val prioridad: Prioridad) : EventoCrear
    data class EstadoSeleccionado(val estado: EstadoRecordatorio) : EventoCrear
    data object Guardar : EventoCrear
}
