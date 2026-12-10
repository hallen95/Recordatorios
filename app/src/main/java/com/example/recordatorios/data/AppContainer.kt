package com.example.recordatorios.data

import android.content.Context
import androidx.room.Room
import com.example.recordatorios.BuildConfig
import com.example.recordatorios.data.local.AppDatabase
import com.example.recordatorios.data.preferencias.PreferenciasRepository
import com.example.recordatorios.data.preferencias.dataStorePreferencias
import com.example.recordatorios.data.remoto.ConectividadInterceptor
import com.example.recordatorios.data.remoto.ConectividadObserver
import com.example.recordatorios.data.remoto.RecordatoriosApi
import com.example.recordatorios.data.remoto.ServidorSimulado
import com.example.recordatorios.data.remoto.ServidorSimuladoInterceptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Crea una única instancia de cada dependencia para toda la aplicación. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Alcance de la aplicación: la sincronización sigue aunque se cierre una pantalla. */
    private val scopeAplicacion = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val baseDeDatos: AppDatabase =
        Room.databaseBuilder(appContext, AppDatabase::class.java, "recordatorios.db").build()

    val preferencias = PreferenciasRepository(appContext.dataStorePreferencias)

    private val conectividad = ConectividadObserver(appContext, scopeAplicacion)

    /** Solo existe cuando se usa el servidor simulado (ver local.properties). */
    val servidorSimulado: ServidorSimulado? =
        if (BuildConfig.USAR_SERVIDOR_SIMULADO) ServidorSimulado(appContext) else null

    private val clienteHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .addInterceptor(ConectividadInterceptor(conectividad))
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .apply { servidorSimulado?.let { addInterceptor(ServidorSimuladoInterceptor(it)) } }
        .build()

    private val api: RecordatoriosApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(clienteHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(RecordatoriosApi::class.java)

    val repositorio: RecordatorioRepository = RepositorioLocalFirst(
        dao = baseDeDatos.recordatorioDao(),
        api = api,
        preferencias = preferencias,
        conectividad = conectividad,
        scope = scopeAplicacion
    )
}
