package com.example.recordatorios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.recordatorios.data.auth.EstadoSesion
import com.example.recordatorios.model.Preferencias
import com.example.recordatorios.model.TemaApp
import com.example.recordatorios.navegacion.AppNavHost
import com.example.recordatorios.ui.acceso.PantallaAcceso
import com.example.recordatorios.ui.componentes.IndicadorCarga
import com.example.recordatorios.ui.theme.RecordatoriosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val contenedor = (application as RecordatoriosApp).contenedor
        setContent {
            val preferencias by contenedor.preferencias.preferencias
                .collectAsStateWithLifecycle(initialValue = Preferencias())
            val sesion by contenedor.auth.estadoSesion.collectAsStateWithLifecycle()
            val oscuro = when (preferencias.tema) {
                TemaApp.SISTEMA -> isSystemInDarkTheme()
                TemaApp.CLARO -> false
                TemaApp.OSCURO -> true
            }
            RecordatoriosTheme(darkTheme = oscuro) {
                Surface {
                    when (val estado = sesion) {
                        EstadoSesion.Verificando -> IndicadorCarga("Verificando sesión…")
                        is EstadoSesion.SinSesion -> PantallaAcceso(motivoCierre = estado.motivo)
                        // key(uid): cada cuenta obtiene una navegación y ViewModels nuevos,
                        // así nunca se muestra el estado en memoria de la sesión anterior.
                        is EstadoSesion.Activa -> key(estado.usuario.uid) { AppNavHost() }
                    }
                }
            }
        }
    }
}
