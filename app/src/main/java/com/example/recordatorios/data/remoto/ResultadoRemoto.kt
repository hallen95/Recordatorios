package com.example.recordatorios.data.remoto

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/**
 * Resultado de una operación remota, ya interpretado en la capa de datos.
 * La interfaz nunca ve excepciones ni códigos de Firebase.
 */
sealed interface ResultadoRemoto<out T> {
    data class Exito<T>(val datos: T) : ResultadoRemoto<T>
    data object SinConexion : ResultadoRemoto<Nothing>
    data object Timeout : ResultadoRemoto<Nothing>
    data object AccesoDenegado : ResultadoRemoto<Nothing>   // reglas de seguridad (PERMISSION_DENIED)
    data object SesionInvalida : ResultadoRemoto<Nothing>   // token vencido o usuario inválido
    data class Rechazado(val detalle: String) : ResultadoRemoto<Nothing>
    data class Desconocido(val causa: String) : ResultadoRemoto<Nothing>
}

fun ResultadoRemoto<*>.mensaje(): String = when (this) {
    is ResultadoRemoto.Exito -> ""
    ResultadoRemoto.SinConexion -> "Sin conexión. Los cambios quedan guardados en el dispositivo."
    ResultadoRemoto.Timeout -> "La nube no respondió a tiempo. Se puede reintentar."
    ResultadoRemoto.AccesoDenegado -> "Acceso denegado por las reglas de seguridad de la nube."
    ResultadoRemoto.SesionInvalida -> "La sesión ya no es válida. Volvé a iniciar sesión."
    is ResultadoRemoto.Rechazado -> "La nube rechazó los datos: $detalle"
    is ResultadoRemoto.Desconocido -> "Error inesperado: $causa"
}

private const val TIEMPO_MAXIMO_MS = 10_000L

/** Ejecuta una operación de Firebase con tiempo máximo y clasifica el resultado. */
suspend fun <T> llamarFirebase(operacion: suspend () -> T): ResultadoRemoto<T> =
    try {
        ResultadoRemoto.Exito(withTimeout(TIEMPO_MAXIMO_MS) { operacion() })
    } catch (e: TimeoutCancellationException) {
        ResultadoRemoto.Timeout
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        clasificar(e)
    }

fun clasificar(e: Exception): ResultadoRemoto<Nothing> = when (e) {
    is FirebaseFirestoreException -> when (e.code) {
        Code.UNAVAILABLE -> ResultadoRemoto.SinConexion
        Code.DEADLINE_EXCEEDED -> ResultadoRemoto.Timeout
        Code.PERMISSION_DENIED -> ResultadoRemoto.AccesoDenegado
        Code.UNAUTHENTICATED -> ResultadoRemoto.SesionInvalida
        Code.INVALID_ARGUMENT, Code.FAILED_PRECONDITION, Code.OUT_OF_RANGE ->
            ResultadoRemoto.Rechazado(e.code.name)
        else -> ResultadoRemoto.Desconocido(e.code.name)
    }
    is FirebaseNetworkException -> ResultadoRemoto.SinConexion
    else -> ResultadoRemoto.Desconocido(e.message ?: e.javaClass.simpleName)
}
