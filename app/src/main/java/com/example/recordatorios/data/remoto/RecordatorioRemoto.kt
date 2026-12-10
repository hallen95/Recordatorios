package com.example.recordatorios.data.remoto

/**
 * Modelo del documento en Firestore: users/{uid}/reminders/{reminderId}.
 * Campos nulables porque no controlamos lo que hay en la nube: se validan al mapear.
 */
data class RecordatorioRemoto(
    val id: String,
    val ownerUid: String?,
    val titulo: String?,
    val descripcion: String?,
    val categoriaId: Int?,
    val prioridad: String?,
    val estado: String?,
    val fechaCreacion: Long?,
    val fechaActualizacion: Long?,
    val fechaLimite: String?,
    val ubicacion: String?
) {
    fun aMapa(): Map<String, Any?> = mapOf(
        "id" to id,
        "ownerUid" to ownerUid,
        "titulo" to titulo,
        "descripcion" to descripcion,
        "categoriaId" to categoriaId,
        "prioridad" to prioridad,
        "estado" to estado,
        "fechaCreacion" to fechaCreacion,
        "fechaActualizacion" to fechaActualizacion,
        "fechaLimite" to fechaLimite,
        "ubicacion" to ubicacion
    )

    companion object {
        fun desdeMapa(id: String, datos: Map<String, Any?>): RecordatorioRemoto = RecordatorioRemoto(
            id = id,
            ownerUid = datos["ownerUid"] as? String,
            titulo = datos["titulo"] as? String,
            descripcion = datos["descripcion"] as? String,
            categoriaId = (datos["categoriaId"] as? Number)?.toInt(),
            prioridad = datos["prioridad"] as? String,
            estado = datos["estado"] as? String,
            fechaCreacion = (datos["fechaCreacion"] as? Number)?.toLong(),
            fechaActualizacion = (datos["fechaActualizacion"] as? Number)?.toLong(),
            fechaLimite = datos["fechaLimite"] as? String,
            ubicacion = datos["ubicacion"] as? String
        )
    }
}

/** Cambios recibidos en tiempo real desde la nube. */
data class CambiosRemotos(
    val actualizados: List<RecordatorioRemoto>,
    val eliminados: List<String>,
    val desdeCache: Boolean
)
