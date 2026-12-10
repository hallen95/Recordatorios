package com.example.recordatorios.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.model.EstadoSync
import com.example.recordatorios.model.Recordatorio

/** Componente reutilizable que representa un recordatorio en el listado. */
@Composable
fun TarjetaRecordatorio(
    recordatorio: Recordatorio,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { onClick(recordatorio.id) },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = recordatorio.titulo, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            EtiquetaCategoria(nombre = recordatorio.categoria.nombre,
                color = DatosSimulados.coloresPorCategoria[recordatorio.categoria] ?: Color.Gray)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Etiqueta(texto = "Prioridad: ${recordatorio.prioridad.etiqueta}")
                Etiqueta(texto = recordatorio.estado.etiqueta)
            }
            Spacer(Modifier.height(8.dp))
            IndicadorSync(recordatorio.estadoSync)
        }
    }
}

@Composable
fun EtiquetaCategoria(nombre: String, color: Color, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text = nombre, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Etiqueta no interactiva (evita que un chip "robe" el clic de la tarjeta). */
@Composable
fun Etiqueta(texto: String, modifier: Modifier = Modifier) {
    OutlinedCard(modifier = modifier) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** Indica con texto (y color) si el registro está confirmado por el servicio o pendiente. */
@Composable
fun IndicadorSync(estado: EstadoSync, modifier: Modifier = Modifier) {
    val (simbolo, color) = when (estado) {
        EstadoSync.SINCRONIZADO -> "✓" to MaterialTheme.colorScheme.primary
        EstadoSync.PENDIENTE, EstadoSync.PENDIENTE_ELIMINAR -> "⏳" to MaterialTheme.colorScheme.tertiary
        EstadoSync.ERROR -> "⚠" to MaterialTheme.colorScheme.error
    }
    Text(
        text = "$simbolo ${estado.etiqueta}",
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier
    )
}
