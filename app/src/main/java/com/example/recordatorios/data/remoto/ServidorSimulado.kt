package com.example.recordatorios.data.remoto

import android.content.Context
import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.data.aDto
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.File
import java.net.SocketTimeoutException

enum class ModoServidor(val etiqueta: String) {
    NORMAL("Normal (200)"),
    ERROR_500("Error 500"),
    ERROR_400("Error 400"),
    TIMEOUT("Timeout")
}

/**
 * "Backend" simulado para la entrega: guarda los registros en un archivo JSON
 * propio (distinto de Room) y responde como una API REST. Se usa cuando
 * api.usarServidorSimulado=true en local.properties.
 */
class ServidorSimulado(context: Context) {

    private val gson = Gson()
    private val archivo = File(context.filesDir, "servidor_simulado.json")
    private val registros: MutableMap<String, RecordatorioDto> = cargar()

    private val _modo = MutableStateFlow(ModoServidor.NORMAL)
    val modo: StateFlow<ModoServidor> = _modo.asStateFlow()

    private val _cantidadRegistros = MutableStateFlow(registros.size)
    val cantidadRegistros: StateFlow<Int> = _cantidadRegistros.asStateFlow()

    fun cambiarModo(nuevo: ModoServidor) { _modo.value = nuevo }

    @Synchronized fun listar(): List<RecordatorioDto> = registros.values.sortedBy { it.fechaCreacion }

    /** Upsert por id: recibir dos veces la misma operación no duplica el registro. */
    @Synchronized fun guardar(dto: RecordatorioDto): RecordatorioDto {
        registros[dto.id!!] = dto
        persistir()
        return dto
    }

    @Synchronized fun eliminar(id: String): Boolean {
        val existia = registros.remove(id) != null
        if (existia) persistir()
        return existia
    }

    private fun persistir() {
        archivo.writeText(gson.toJson(registros.values.toList()))
        _cantidadRegistros.value = registros.size
    }

    private fun cargar(): MutableMap<String, RecordatorioDto> {
        val lista: List<RecordatorioDto> = if (archivo.exists()) {
            runCatching { gson.fromJson(archivo.readText(), Array<RecordatorioDto>::class.java).toList() }
                .getOrDefault(emptyList())
        } else {
            DatosSimulados.recordatorios.map { it.aDto() } // primer arranque: datos de ejemplo
        }
        return lista.filter { it.id != null }.associateBy { it.id!! }.toMutableMap()
            .also { if (!archivo.exists()) archivo.writeText(gson.toJson(it.values.toList())) }
    }
}

/** Interceptor de OkHttp que responde en lugar de la red cuando se usa el servidor simulado. */
class ServidorSimuladoInterceptor(private val servidor: ServidorSimulado) : Interceptor {

    private val gson = Gson()

    override fun intercept(chain: Interceptor.Chain): Response {
        val solicitud = chain.request()
        Thread.sleep(700) // latencia de red simulada

        when (servidor.modo.value) {
            ModoServidor.TIMEOUT -> {
                Thread.sleep(2000)
                throw SocketTimeoutException("timeout (simulado)")
            }
            ModoServidor.ERROR_500 -> return responder(solicitud, 500, """{"error":"Error interno del servidor"}""")
            ModoServidor.ERROR_400 -> return responder(solicitud, 400, """{"error":"Solicitud inválida"}""")
            ModoServidor.NORMAL -> Unit
        }

        val segmentos = solicitud.url.pathSegments.filter { it.isNotEmpty() }
        val indice = segmentos.indexOf("recordatorios")
        if (indice < 0) return responder(solicitud, 404, """{"error":"Recurso inexistente"}""")
        val id = segmentos.getOrNull(indice + 1)

        return when {
            solicitud.method == "GET" && id == null ->
                responder(solicitud, 200, gson.toJson(servidor.listar()))

            solicitud.method == "PUT" && id != null -> {
                val cuerpo = solicitud.body?.let { Buffer().also(it::writeTo).readUtf8() }
                val dto = runCatching { gson.fromJson(cuerpo, RecordatorioDto::class.java) }.getOrNull()
                if (dto == null || dto.titulo.isNullOrBlank() || dto.titulo.trim().length < 4) {
                    responder(solicitud, 400, """{"error":"Título inválido"}""")
                } else {
                    responder(solicitud, 200, gson.toJson(servidor.guardar(dto.copy(id = id))))
                }
            }

            solicitud.method == "DELETE" && id != null ->
                if (servidor.eliminar(id)) responder(solicitud, 204, "")
                else responder(solicitud, 404, """{"error":"No existe"}""")

            else -> responder(solicitud, 405, """{"error":"Método no permitido"}""")
        }
    }

    private fun responder(solicitud: Request, codigo: Int, json: String): Response =
        Response.Builder()
            .request(solicitud)
            .protocol(Protocol.HTTP_1_1)
            .code(codigo)
            .message(if (codigo in 200..299) "OK" else "Error")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()
}
