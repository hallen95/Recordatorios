package com.example.recordatorios.data

import android.content.Context
import androidx.room.Room
import com.example.recordatorios.BuildConfig
import com.example.recordatorios.data.auth.AuthRepository
import com.example.recordatorios.data.auth.FirebaseAuthRepository
import com.example.recordatorios.data.local.AppDatabase
import com.example.recordatorios.data.preferencias.PreferenciasRepository
import com.example.recordatorios.data.preferencias.dataStorePreferencias
import com.example.recordatorios.data.remoto.ConectividadObserver
import com.example.recordatorios.data.remoto.FirestoreFuenteRemota
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Crea una única instancia de cada dependencia para toda la aplicación. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val scopeAplicacion = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val baseDeDatos: AppDatabase =
        Room.databaseBuilder(appContext, AppDatabase::class.java, "recordatorios.db")
            .addMigrations(AppDatabase.MIGRACION_1_2)
            .build()

    val preferencias = PreferenciasRepository(appContext.dataStorePreferencias)

    private val conectividad = ConectividadObserver(appContext, scopeAplicacion)

    val auth: AuthRepository = FirebaseAuthRepository(FirebaseAuth.getInstance(), scopeAplicacion)

    // Room es la caché offline: Firestore usa solo caché en memoria para no duplicar el almacenamiento local.
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance().apply {
        firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()
    }

    val repositorio: RecordatorioRepository = RepositorioLocalFirst(
        dao = baseDeDatos.recordatorioDao(),
        remota = FirestoreFuenteRemota(firestore, BuildConfig.FIRESTORE_RAIZ),
        auth = auth,
        preferencias = preferencias,
        conectividad = conectividad,
        scope = scopeAplicacion
    )
}
