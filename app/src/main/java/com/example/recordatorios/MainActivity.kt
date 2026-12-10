package com.example.recordatorios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recordatorios.model.Preferencias
import com.example.recordatorios.model.TemaApp
import com.example.recordatorios.navegacion.AppNavHost
import com.example.recordatorios.ui.theme.RecordatoriosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferenciasRepo = (application as RecordatoriosApp).contenedor.preferencias
        setContent {
            // El tema guardado en DataStore se aplica a toda la app.
            val preferencias by preferenciasRepo.preferencias
                .collectAsStateWithLifecycle(initialValue = Preferencias())
            val oscuro = when (preferencias.tema) {
                TemaApp.SISTEMA -> isSystemInDarkTheme()
                TemaApp.CLARO -> false
                TemaApp.OSCURO -> true
            }
            RecordatoriosTheme(darkTheme = oscuro) {
                AppNavHost()
            }
        }
    }
}
