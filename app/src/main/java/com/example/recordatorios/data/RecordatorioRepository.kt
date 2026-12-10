package com.example.recordatorios.data

import com.example.recordatorios.model.Categoria
import com.example.recordatorios.model.DatosRecordatorio
import com.example.recordatorios.model.Recordatorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato que usan los ViewModels. No expone entidades de Room ni documentos de
 * Firestore: solo modelos de dominio. Todas las operaciones actúan sobre la cuenta activa.
 */
interface RecordatorioRepository {
    val categorias: List<Categoria>

    fun observarRecordatorios(): Flow<List<Recordatorio>>
    fun observarRecordatorio(id: String): Flow<Recordatorio?>

    suspend fun crear(datos: DatosRecordatorio): String
    suspend fun actualizar(id: String, datos: DatosRecordatorio)
    suspend fun eliminar(id: String)

    val estadoSincronizacion: StateFlow<EstadoSincronizacion>
    fun sincronizar()

    /** Cantidad de cambios sin subir de la cuenta activa (para avisar antes de cerrar sesión). */
    suspend fun contarPendientes(): Int

    /** Cierra la sesión y limpia del dispositivo los datos ya respaldados de esa cuenta. */
    suspend fun cerrarSesion()

    /** Prueba de autorización: intenta leer y escribir datos de otra cuenta en la nube. */
    suspend fun probarAccesoAOtraCuenta(uidAjeno: String): List<String>
}

data class EstadoSincronizacion(
    val conectado: Boolean = true,
    val sincronizando: Boolean = false,
    val pendientes: Int = 0,
    val ultimoError: String? = null,
    val ultimaSincronizacion: Long? = null
)
