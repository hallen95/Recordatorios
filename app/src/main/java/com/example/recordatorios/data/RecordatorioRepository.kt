package com.example.recordatorios.data

import com.example.recordatorios.model.Categoria
import com.example.recordatorios.model.DatosRecordatorio
import com.example.recordatorios.model.Recordatorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato que usan los ViewModels. No expone entidades de Room ni DTO de
 * Retrofit: solo modelos de dominio.
 */
interface RecordatorioRepository {
    val categorias: List<Categoria>

    /** Recordatorios locales (Room), filtrados y ordenados según las preferencias (DataStore). */
    fun observarRecordatorios(): Flow<List<Recordatorio>>
    fun observarRecordatorio(id: String): Flow<Recordatorio?>

    suspend fun crear(datos: DatosRecordatorio): String
    suspend fun actualizar(id: String, datos: DatosRecordatorio)
    suspend fun eliminar(id: String)

    val estadoSincronizacion: StateFlow<EstadoSincronizacion>
    fun sincronizar()
}

data class EstadoSincronizacion(
    val conectado: Boolean = true,
    val sincronizando: Boolean = false,
    val pendientes: Int = 0,
    val ultimoError: String? = null,
    val ultimaSincronizacion: Long? = null
)
