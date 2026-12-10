package com.example.recordatorios.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Esquema de la tabla de Room. Solo lo conoce la capa de datos. */
@Entity(tableName = "recordatorios", indices = [Index("uid")])
data class RecordatorioEntity(
    @PrimaryKey val id: String,          // UUID: el mismo id en Room y en Firestore
    @ColumnInfo(defaultValue = "")
    val uid: String,                     // cuenta dueña del registro (Firebase Auth)
    val titulo: String,
    val descripcion: String?,
    val categoriaId: Int,
    val prioridad: String,
    val estado: String,
    val fechaCreacion: Long,
    val fechaActualizacion: Long,         // se usa como "versión" del registro
    val fechaLimite: String?,
    val ubicacion: String?,
    // Sincronización
    val estadoSync: String,               // SINCRONIZADO, PENDIENTE, PENDIENTE_ELIMINAR, ERROR
    val errorSync: String? = null,
    val intentosSync: Int = 0,
    val existeEnServidor: Boolean = false
)
