package com.example.recordatorios.model

// ----- Modelos de dominio: los usa toda la app (ViewModels y pantallas). -----
// No dependen de Room ni de Retrofit.

data class Categoria(
    val id: Int,
    val nombre: String
)

sealed class Prioridad(val etiqueta: String, val codigo: String, val peso: Int) {
    data object Alta : Prioridad("Alta", "ALTA", 0)
    data object Media : Prioridad("Media", "MEDIA", 1)
    data object Baja : Prioridad("Baja", "BAJA", 2)

    companion object {
        fun todas(): List<Prioridad> = listOf(Alta, Media, Baja)
        fun desdeCodigo(codigo: String?): Prioridad? = todas().find { it.codigo == codigo }
    }
}

sealed class EstadoRecordatorio(val etiqueta: String, val codigo: String) {
    data object Pendiente : EstadoRecordatorio("Pendiente", "PENDIENTE")
    data object EnProgreso : EstadoRecordatorio("En progreso", "EN_PROGRESO")
    data object Completado : EstadoRecordatorio("Completado", "COMPLETADO")

    companion object {
        fun todos(): List<EstadoRecordatorio> = listOf(Pendiente, EnProgreso, Completado)
        fun desdeCodigo(codigo: String?): EstadoRecordatorio? = todos().find { it.codigo == codigo }
    }
}

/** Estado de sincronización de un recordatorio con el servicio remoto. */
enum class EstadoSync(val etiqueta: String) {
    SINCRONIZADO("Sincronizado"),
    PENDIENTE("Pendiente de sincronizar"),
    PENDIENTE_ELIMINAR("Eliminación pendiente"),
    ERROR("Error de sincronización")
}

data class Recordatorio(
    val id: String,                    // identificador estable (UUID generado en el dispositivo)
    val titulo: String,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio,
    val fechaCreacion: Long,
    val descripcion: String? = null,
    val fechaLimite: String? = null,
    val ubicacion: String? = null,
    val estadoSync: EstadoSync = EstadoSync.SINCRONIZADO,
    val errorSync: String? = null
)

/** Datos que la interfaz envía para crear o modificar un recordatorio. */
data class DatosRecordatorio(
    val titulo: String,
    val descripcion: String?,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio
)
