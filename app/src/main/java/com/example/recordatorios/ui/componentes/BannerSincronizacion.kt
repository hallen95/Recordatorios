package com.example.recordatorios.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.recordatorios.data.EstadoSincronizacion

/** Comunica el estado de la sincronización de forma recuperable (nunca bloquea la lista). */
@Composable
fun BannerSincronizacion(
    estado: EstadoSincronizacion,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (texto, esError) = when {
        !estado.conectado -> {
            val detalle = if (estado.pendientes > 0) "${estado.pendientes} cambio(s) se enviarán al reconectar."
            else "Mostrando datos guardados."
            "Sin conexión. $detalle" to false
        }
        estado.sincronizando -> "Sincronizando con el servidor…" to false
        estado.ultimoError != null -> "⚠ ${estado.ultimoError}" to true
        estado.pendientes > 0 -> "${estado.pendientes} cambio(s) pendiente(s) de sincronizar." to false
        else -> "✓ Todo sincronizado." to false
    }
    val colorFondo = when {
        esError -> MaterialTheme.colorScheme.errorContainer
        !estado.conectado -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    Surface(color = colorFondo, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            if (estado.sincronizando) LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(texto, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (esError && estado.conectado) {
                    TextButton(onClick = onReintentar) { Text("Reintentar") }
                }
            }
        }
    }
}
