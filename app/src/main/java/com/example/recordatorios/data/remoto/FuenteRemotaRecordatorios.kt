package com.example.recordatorios.data.remoto

import kotlinx.coroutines.flow.Flow

/** Contrato de la fuente cloud. El repositorio depende de esta interfaz, no de Firebase. */
interface FuenteRemotaRecordatorios {
    suspend fun guardar(uid: String, recordatorio: RecordatorioRemoto): ResultadoRemoto<Unit>
    suspend fun eliminar(uid: String, id: String): ResultadoRemoto<Unit>
    suspend fun obtenerTodos(uid: String): ResultadoRemoto<List<RecordatorioRemoto>>
    fun observarCambios(uid: String): Flow<ResultadoRemoto<CambiosRemotos>>

    /** Solo para la prueba de seguridad: intenta leer/escribir datos de otra cuenta. */
    suspend fun intentarLeerOtraCuenta(uidAjeno: String): ResultadoRemoto<Int>
    suspend fun intentarEscribirOtraCuenta(uidAjeno: String, uidPropio: String): ResultadoRemoto<Unit>
}
