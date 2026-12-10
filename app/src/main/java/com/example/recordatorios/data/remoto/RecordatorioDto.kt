package com.example.recordatorios.data.remoto

import com.google.gson.annotations.SerializedName

/**
 * Contrato del servicio remoto (JSON). Los campos son nulables porque no
 * controlamos lo que envía el servidor: se validan al mapear a la entidad.
 */
data class RecordatorioDto(
    @SerializedName("id") val id: String?,
    @SerializedName("titulo") val titulo: String?,
    @SerializedName("descripcion") val descripcion: String?,
    @SerializedName("categoria_id") val categoriaId: Int?,
    @SerializedName("prioridad") val prioridad: String?,
    @SerializedName("estado") val estado: String?,
    @SerializedName("fecha_creacion") val fechaCreacion: Long?,
    @SerializedName("fecha_actualizacion") val fechaActualizacion: Long?,
    @SerializedName("fecha_limite") val fechaLimite: String?,
    @SerializedName("ubicacion") val ubicacion: String?
)
