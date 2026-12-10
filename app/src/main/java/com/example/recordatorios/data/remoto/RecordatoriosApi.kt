package com.example.recordatorios.data.remoto

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

/** Interfaz Retrofit del servicio. La URL base se configura en local.properties. */
interface RecordatoriosApi {

    @GET("recordatorios")
    suspend fun obtenerTodos(): Response<List<RecordatorioDto>>

    /** PUT idempotente: enviar dos veces el mismo id no crea un registro nuevo. */
    @PUT("recordatorios/{id}")
    suspend fun guardar(@Path("id") id: String, @Body recordatorio: RecordatorioDto): Response<RecordatorioDto>

    @DELETE("recordatorios/{id}")
    suspend fun eliminar(@Path("id") id: String): Response<Unit>
}
