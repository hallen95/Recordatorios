package com.example.recordatorios.data.preferencias

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.recordatorios.model.OrdenRecordatorios
import com.example.recordatorios.model.Preferencias
import com.example.recordatorios.model.TemaApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Única instancia de DataStore para toda la aplicación (delegado a nivel de archivo). */
val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/**
 * DataStore guarda solo configuraciones simples. Los recordatorios (registros
 * estructurados) se guardan en Room. Nunca se guardan credenciales ni tokens acá.
 */
class PreferenciasRepository(private val dataStore: DataStore<Preferences>) {

    private object Claves {
        val TEMA = stringPreferencesKey("tema")
        val MOSTRAR_COMPLETADOS = booleanPreferencesKey("mostrar_completados")
        val ORDEN = stringPreferencesKey("orden")
    }

    val preferencias: Flow<Preferencias> = dataStore.data
        .catch { e ->
            // Error de lectura recuperable: se continúa con los valores predeterminados.
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map(::aModelo)

    suspend fun cambiarTema(tema: TemaApp) {
        dataStore.edit { it[Claves.TEMA] = tema.name }
    }

    suspend fun cambiarMostrarCompletados(mostrar: Boolean) {
        dataStore.edit { it[Claves.MOSTRAR_COMPLETADOS] = mostrar }
    }

    suspend fun cambiarOrden(orden: OrdenRecordatorios) {
        dataStore.edit { it[Claves.ORDEN] = orden.name }
    }

    /** Solo para pruebas: guarda valores que la app no reconoce. */
    suspend fun guardarValoresInvalidosDePrueba() {
        dataStore.edit {
            it[Claves.TEMA] = "NEON"
            it[Claves.ORDEN] = "POR_COLOR"
        }
    }

    suspend fun restablecer() {
        dataStore.edit { it.clear() }
    }

    /** Transforma las claves de DataStore en el modelo propio, con valores predeterminados. */
    private fun aModelo(prefs: Preferences): Preferencias {
        val predeterminadas = mutableListOf<String>()
        val invalidos = mutableListOf<String>()

        val temaGuardado = prefs[Claves.TEMA]
        val tema = when (temaGuardado) {
            null -> TemaApp.SISTEMA.also { predeterminadas += "tema" }
            else -> TemaApp.entries.find { it.name == temaGuardado }
                ?: TemaApp.SISTEMA.also { invalidos += "tema = \"$temaGuardado\"" }
        }

        val mostrarCompletados = prefs[Claves.MOSTRAR_COMPLETADOS]
            ?: true.also { predeterminadas += "mostrar_completados" }

        val ordenGuardado = prefs[Claves.ORDEN]
        val orden = when (ordenGuardado) {
            null -> OrdenRecordatorios.FECHA.also { predeterminadas += "orden" }
            else -> OrdenRecordatorios.entries.find { it.name == ordenGuardado }
                ?: OrdenRecordatorios.FECHA.also { invalidos += "orden = \"$ordenGuardado\"" }
        }

        return Preferencias(tema, mostrarCompletados, orden, predeterminadas, invalidos)
    }
}
