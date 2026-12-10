package com.example.recordatorios.data

import com.example.recordatorios.data.local.RecordatorioEntity
import com.example.recordatorios.data.remoto.RecordatorioRemoto
import com.example.recordatorios.model.EstadoRecordatorio
import com.example.recordatorios.model.EstadoSync
import com.example.recordatorios.model.Prioridad
import com.example.recordatorios.model.Recordatorio

// Funciones de mapeo explícitas entre capas:
//   RecordatorioRemoto (Firestore)  <->  RecordatorioEntity (Room)  ->  Recordatorio (dominio/UI)

/** Entity -> dominio. Valores desconocidos en la base usan un valor seguro. */
fun RecordatorioEntity.aDominio(): Recordatorio = Recordatorio(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    categoria = DatosSimulados.categoriaPorId(categoriaId) ?: DatosSimulados.categorias.first(),
    prioridad = Prioridad.desdeCodigo(prioridad) ?: Prioridad.Media,
    estado = EstadoRecordatorio.desdeCodigo(estado) ?: EstadoRecordatorio.Pendiente,
    fechaCreacion = fechaCreacion,
    fechaLimite = fechaLimite,
    ubicacion = ubicacion,
    estadoSync = EstadoSync.entries.find { it.name == estadoSync } ?: EstadoSync.PENDIENTE,
    errorSync = errorSync
)

/** Entity -> documento de Firestore. */
fun RecordatorioEntity.aRemoto(): RecordatorioRemoto = RecordatorioRemoto(
    id = id,
    ownerUid = uid,
    titulo = titulo,
    descripcion = descripcion,
    categoriaId = categoriaId,
    prioridad = prioridad,
    estado = estado,
    fechaCreacion = fechaCreacion,
    fechaActualizacion = fechaActualizacion,
    fechaLimite = fechaLimite,
    ubicacion = ubicacion
)

/**
 * Documento de Firestore -> Entity. Devuelve null si el documento no cumple el contrato
 * o no pertenece a la cuenta: así un dato remoto inválido nunca llega a Room ni a la UI.
 */
fun RecordatorioRemoto.aEntidadSincronizada(uidEsperado: String): RecordatorioEntity? {
    if (ownerUid != uidEsperado) return null
    val tituloValido = titulo?.takeIf { it.isNotBlank() } ?: return null
    val categoria = DatosSimulados.categoriaPorId(categoriaId) ?: return null
    val prioridadValida = Prioridad.desdeCodigo(prioridad) ?: return null
    val estadoValido = EstadoRecordatorio.desdeCodigo(estado) ?: return null
    val creado = fechaCreacion ?: System.currentTimeMillis()
    return RecordatorioEntity(
        id = id,
        uid = uidEsperado,
        titulo = tituloValido,
        descripcion = descripcion,
        categoriaId = categoria.id,
        prioridad = prioridadValida.codigo,
        estado = estadoValido.codigo,
        fechaCreacion = creado,
        fechaActualizacion = fechaActualizacion ?: creado,
        fechaLimite = fechaLimite,
        ubicacion = ubicacion,
        estadoSync = EstadoSync.SINCRONIZADO.name,
        existeEnServidor = true
    )
}
