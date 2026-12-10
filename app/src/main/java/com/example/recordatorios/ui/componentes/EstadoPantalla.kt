package com.example.recordatorios.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Componente base para comunicar carga, vacío o error en cualquier pantalla. */
@Composable
fun EstadoPantalla(
    titulo: String,
    modifier: Modifier = Modifier,
    mensaje: String? = null,
    icono: ImageVector? = null,
    cargando: Boolean = false,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (cargando) CircularProgressIndicator()
        if (icono != null) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
        Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (mensaje != null) {
            Text(mensaje, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (textoAccion != null && onAccion != null) {
            Button(onClick = onAccion) { Text(textoAccion) }
        }
    }
}

@Composable
fun IndicadorCarga(texto: String, modifier: Modifier = Modifier) =
    EstadoPantalla(titulo = texto, cargando = true, modifier = modifier)

@Composable
fun MensajeVacio(onCrearRecordatorio: () -> Unit, modifier: Modifier = Modifier) =
    EstadoPantalla(
        titulo = "Todavía no hay recordatorios",
        mensaje = "Creá tu primer recordatorio para empezar a organizar tus tareas.",
        icono = Icons.Filled.Info,
        textoAccion = "Crear recordatorio",
        onAccion = onCrearRecordatorio,
        modifier = modifier
    )

@Composable
fun MensajeError(mensaje: String, onReintentar: () -> Unit, modifier: Modifier = Modifier) =
    EstadoPantalla(
        titulo = "Ocurrió un error",
        mensaje = mensaje,
        icono = Icons.Filled.Warning,
        textoAccion = "Reintentar",
        onAccion = onReintentar,
        modifier = modifier
    )
