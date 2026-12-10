package com.example.recordatorios.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordatorioDao {

    // ----- Consultas observables (la interfaz las recibe como Flow) -----

    @Query("SELECT * FROM recordatorios WHERE estadoSync != 'PENDIENTE_ELIMINAR' ORDER BY fechaCreacion DESC")
    fun observarTodos(): Flow<List<RecordatorioEntity>>

    /** Filtro por estado: se usa para ocultar los completados. */
    @Query("SELECT * FROM recordatorios WHERE estadoSync != 'PENDIENTE_ELIMINAR' AND estado != :estadoExcluido ORDER BY fechaCreacion DESC")
    fun observarExcluyendoEstado(estadoExcluido: String): Flow<List<RecordatorioEntity>>

    /** Filtro por prioridad. */
    @Query("SELECT * FROM recordatorios WHERE estadoSync != 'PENDIENTE_ELIMINAR' AND prioridad = :prioridad ORDER BY fechaCreacion DESC")
    fun observarPorPrioridad(prioridad: String): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE id = :id AND estadoSync != 'PENDIENTE_ELIMINAR'")
    fun observarPorId(id: String): Flow<RecordatorioEntity?>

    @Query("SELECT COUNT(*) FROM recordatorios WHERE estadoSync != 'SINCRONIZADO'")
    fun observarCantidadPendientes(): Flow<Int>

    // ----- Operaciones -----

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun obtenerPorId(id: String): RecordatorioEntity?

    @Query("SELECT * FROM recordatorios WHERE estadoSync != 'SINCRONIZADO' ORDER BY fechaActualizacion")
    suspend fun obtenerPendientes(): List<RecordatorioEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(recordatorio: RecordatorioEntity)

    @Update
    suspend fun actualizar(recordatorio: RecordatorioEntity)

    @Upsert
    suspend fun upsert(recordatorios: List<RecordatorioEntity>)

    @Query("DELETE FROM recordatorios WHERE id = :id")
    suspend fun eliminarPorId(id: String)

    /**
     * Marca como sincronizado solo si nadie lo modificó mientras se enviaba
     * (la versión enviada coincide con la guardada).
     */
    @Query("""UPDATE recordatorios SET estadoSync = 'SINCRONIZADO', errorSync = NULL,
              intentosSync = 0, existeEnServidor = 1
              WHERE id = :id AND fechaActualizacion = :versionEnviada""")
    suspend fun marcarSincronizado(id: String, versionEnviada: Long)

    @Query("""UPDATE recordatorios SET errorSync = :mensaje,
              estadoSync = CASE WHEN estadoSync = 'PENDIENTE_ELIMINAR' THEN estadoSync ELSE 'ERROR' END,
              intentosSync = intentosSync + 1 WHERE id = :id""")
    suspend fun marcarError(id: String, mensaje: String)
}
