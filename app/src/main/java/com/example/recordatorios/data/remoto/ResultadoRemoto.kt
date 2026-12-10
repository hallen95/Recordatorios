package com.example.recordatorios.data.remoto

import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Resultado de una llamada remota, interpretado una sola vez en la capa de datos. */
sealed interface ResultadoRemoto<out T> {
    data class Exito<T>(val datos: T?) : ResultadoRemoto<T>
    data class ErrorHttp(val codigo: Int) : ResultadoRemoto<Nothing> {
        val esSolicitudInvalida get() = codigo in 400..499
    }
    data object Timeout : ResultadoRemoto<Nothing>
    data object SinConexion : ResultadoRemoto<Nothing>
    data class Desconocido(val causa: String) : ResultadoRemoto<Nothing>
}

/** Excepción que lanza el interceptor de conectividad cuando no hay red. */
class SinConexionException : IOException("Sin conexión a internet")

fun ResultadoRemoto<*>.mensaje(): String = when (this) {
    is ResultadoRemoto.Exito -> ""
    is ResultadoRemoto.ErrorHttp ->
        if (esSolicitudInvalida) "Solicitud inválida (HTTP $codigo): el servidor rechazó los datos."
        else "Error del servidor (HTTP $codigo). Se puede reintentar."
    ResultadoRemoto.Timeout -> "El servidor no respondió a tiempo (timeout). Se puede reintentar."
    ResultadoRemoto.SinConexion -> "Sin conexión. Los cambios quedan guardados en el dispositivo."
    is ResultadoRemoto.Desconocido -> "Error inesperado: $causa"
}

/** Ejecuta una llamada Retrofit y clasifica el resultado. */
suspend fun <T> llamarApi(llamada: suspend () -> Response<T>): ResultadoRemoto<T> =
    try {
        val respuesta = llamada()
        if (respuesta.isSuccessful) ResultadoRemoto.Exito(respuesta.body())
        else ResultadoRemoto.ErrorHttp(respuesta.code())
    } catch (e: CancellationException) {
        throw e
    } catch (e: SocketTimeoutException) {
        ResultadoRemoto.Timeout
    } catch (e: SinConexionException) {
        ResultadoRemoto.SinConexion
    } catch (e: UnknownHostException) {
        ResultadoRemoto.SinConexion
    } catch (e: ConnectException) {
        ResultadoRemoto.SinConexion
    } catch (e: InterruptedIOException) {
        ResultadoRemoto.Timeout // OkHttp informa el callTimeout como InterruptedIOException
    } catch (e: IOException) {
        ResultadoRemoto.Desconocido(e.message ?: e.javaClass.simpleName)
    } catch (e: Exception) {
        ResultadoRemoto.Desconocido(e.message ?: e.javaClass.simpleName)
    }
