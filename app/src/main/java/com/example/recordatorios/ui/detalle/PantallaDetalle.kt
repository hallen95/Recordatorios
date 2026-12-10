package com.example.recordatorios.ui.detalle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.model.Recordatorio
import com.example.recordatorios.ui.componentes.Etiqueta
import com.example.recordatorios.ui.componentes.EtiquetaCategoria
import com.example.recordatorios.ui.componentes.IndicadorCarga
import com.example.recordatorios.ui.componentes.MensajeError
import com.example.recordatorios.ui.theme.RecordatoriosTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalle(
    onVolver: () -> Unit,
    onEditar: (String) -> Unit,
    viewModel: DetalleViewModel = viewModel(factory = DetalleViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmarEliminacion by remember { mutableStateOf(false) }

    // Después de eliminar se vuelve al listado.
    LaunchedEffect(uiState) {
        if (uiState is DetalleUiState.Eliminado) onVolver()
    }

    if (confirmarEliminacion) {
        AlertDialog(
            onDismissRequest = { confirmarEliminacion = false },
            title = { Text("¿Eliminar recordatorio?") },
            text = { Text("Se elimina del dispositivo y, cuando haya conexión, también del servidor.") },
            confirmButton = {
                TextButton(onClick = { confirmarEliminacion = false; viewModel.onEliminar() }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminacion = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle del recordatorio") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    val actual = uiState
                    if (actual is DetalleUiState.Exito) {
                        IconButton(onClick = { onEditar(actual.recordatorio.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = { confirmarEliminacion = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when (val estado = uiState) {
            DetalleUiState.Cargando, DetalleUiState.Eliminado -> IndicadorCarga("Cargando detalle…", modifier)
            is DetalleUiState.Error -> MensajeError(estado.mensaje, viewModel::onReintentar, modifier)
            is DetalleUiState.Exito -> DetalleRecordatorio(estado.recordatorio, modifier)
        }
    }
}

@Composable
fun DetalleRecordatorio(recordatorio: Recordatorio, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(recordatorio.titulo, style = MaterialTheme.typography.headlineSmall)
        EtiquetaCategoria(
            nombre = recordatorio.categoria.nombre,
            color = DatosSimulados.coloresPorCategoria[recordatorio.categoria] ?: Color.Gray
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Etiqueta("Prioridad: ${recordatorio.prioridad.etiqueta}")
            Etiqueta(recordatorio.estado.etiqueta)
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FilaDetalle("Descripción", recordatorio.descripcion ?: "Sin descripción")
                HorizontalDivider()
                FilaDetalle("Fecha límite", recordatorio.fechaLimite ?: "Sin fecha límite")
                HorizontalDivider()
                FilaDetalle("Ubicación", recordatorio.ubicacion ?: "Sin ubicación")
                HorizontalDivider()
                FilaDetalle("Identificador", recordatorio.id)
                HorizontalDivider()
                FilaDetalle("Sincronización", recordatorio.estadoSync.etiqueta +
                        (recordatorio.errorSync?.let { "\n$it" } ?: ""))
            }
        }
    }
}

@Composable
fun FilaDetalle(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun DetallePreview() {
    RecordatoriosTheme { DetalleRecordatorio(DatosSimulados.recordatorios[2]) }
}
