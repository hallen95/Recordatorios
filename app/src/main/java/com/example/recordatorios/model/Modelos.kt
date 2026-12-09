package com.example.recordatorios.model

// Categoría del recordatorio (data class inmutable)
data class Categoria(
    val id: Int,
    val nombre: String
)

// Prioridades posibles (sealed class)
sealed class Prioridad(val etiqueta: String) {
    data object Alta : Prioridad("Alta")
    data object Media : Prioridad("Media")
    data object Baja : Prioridad("Baja")
}

// Estados de un recordatorio (sealed class)
sealed class EstadoRecordatorio(val etiqueta: String) {
    data object Pendiente : EstadoRecordatorio("Pendiente")
    data object EnProgreso : EstadoRecordatorio("En progreso")
    data object Completado : EstadoRecordatorio("Completado")
}

// Recordatorio (data class inmutable, con datos opcionales)
data class Recordatorio(
    val id: Int,
    val titulo: String,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio,
    val descripcion: String? = null,   // opcional
    val fechaLimite: String? = null,   // opcional
    val ubicacion: String? = null      // opcional (se usará en módulos siguientes)
)

// Estados de la pantalla de la aplicación
sealed interface EstadoUi {
    data object Cargando : EstadoUi
    data class Exito(val recordatorios: List<Recordatorio>) : EstadoUi
    data object Vacio : EstadoUi
    data class Error(val mensaje: String) : EstadoUi
}