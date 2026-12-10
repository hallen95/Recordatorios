package com.example.recordatorios

import android.app.Application
import com.example.recordatorios.data.AppContainer

class RecordatoriosApp : Application() {
    lateinit var contenedor: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = AppContainer(this)
    }
}
