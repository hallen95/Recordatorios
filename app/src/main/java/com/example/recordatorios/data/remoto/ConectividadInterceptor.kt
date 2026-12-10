package com.example.recordatorios.data.remoto

import okhttp3.Interceptor
import okhttp3.Response

/** Corta la solicitud de inmediato cuando el dispositivo no tiene red. */
class ConectividadInterceptor(private val conectividad: ConectividadObserver) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (!conectividad.hayConexion()) throw SinConexionException()
        return chain.proceed(chain.request())
    }
}
