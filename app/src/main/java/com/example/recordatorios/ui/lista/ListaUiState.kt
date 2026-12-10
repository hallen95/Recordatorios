package com.example.recordatorios.ui.lista

import com.example.recordatorios.model.Recordatorio

/** Estados mutuamente excluyentes de la pantalla de listado. */
sealed interface ListaUiState {
    data object Cargando : ListaUiState
    data object Vacio : ListaUiState
    data class ConDatos(val recordatorios: List<Recordatorio>) : ListaUiState
    data class Error(val mensaje: String) : ListaUiState
}
