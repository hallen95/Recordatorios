package com.example.recordatorios.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Todas las consultas filtran por uid: una cuenta nunca lee registros de otra. */
@Dao
interface RecordatorioDao {

    // ----- Consultas observables -----

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND estadoSync != 'PENDIENTE_ELIMINAR' ORDER BY fechaCreacion DESC")
    fun observarTodos(uid: String): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND estadoSync != 'PENDIENTE_ELIMINAR' AND estado != :estadoExcluido ORDER BY fechaCreacion DESC")
    fun observarExcluyendoEstado(uid: String, estadoExcluido: String): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND estadoSync != 'PENDIENTE_ELIMINAR' AND prioridad = :prioridad ORDER BY fechaCreacion DESC")
    fun observarPorPrioridad(uid: String, prioridad: String): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE id = :id AND uid = :uid AND estadoSync != 'PENDIENTE_ELIMINAR'")
    fun observarPorId(id: String, uid: String): Flow<RecordatorioEntity?>

    @Query("SELECT COUNT(*) FROM recordatorios WHERE uid = :uid AND estadoSync != 'SINCRONIZADO'")
    fun observarCantidadPendientes(uid: String): Flow<Int>

    // ----- Operaciones -----

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun obtenerPorId(id: String): RecordatorioEntity?

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND estadoSync != 'SINCRONIZADO' ORDER BY fechaActualizacion")
    suspend fun obtenerPendientes(uid: String): List<RecordatorioEntity>

    @Query("SELECT COUNT(*) FROM recordatorios WHERE uid = :uid AND estadoSync != 'SINCRONIZADO'")
    suspend fun contarPendientes(uid: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(recordatorio: RecordatorioEntity)

    @Update
    suspend fun actualizar(recordatorio: RecordatorioEntity)

    @Upsert
    suspend fun upsert(recordatorios: List<RecordatorioEntity>)

    @Query("DELETE FROM recordatorios WHERE id = :id")
    suspend fun eliminarPorId(id: String)

    /** Al cerrar sesión: se borran del dispositivo los datos ya respaldados en la nube. */
    @Query("DELETE FROM recordatorios WHERE uid = :uid AND estadoSync = 'SINCRONIZADO'")
    suspend fun eliminarSincronizadosDe(uid: String): Int

    /** Elimina un registro remoto borrado en otro dispositivo, si no tiene cambios locales. */
    @Query("DELETE FROM recordatorios WHERE id = :id AND uid = :uid AND estadoSync = 'SINCRONIZADO'")
    suspend fun eliminarSiSincronizado(id: String, uid: String)

    @Query("""UPDATE recordatorios SET estadoSync = 'SINCRONIZADO', errorSync = NULL,
              intentosSync = 0, existeEnServidor = 1
              WHERE id = :id AND fechaActualizacion = :versionEnviada""")
    suspend fun marcarSincronizado(id: String, versionEnviada: Long)

    @Query("""UPDATE recordatorios SET errorSync = :mensaje,
              estadoSync = CASE WHEN estadoSync = 'PENDIENTE_ELIMINAR' THEN estadoSync ELSE 'ERROR' END,
              intentosSync = intentosSync + 1 WHERE id = :id""")
    suspend fun marcarError(id: String, mensaje: String)
}
