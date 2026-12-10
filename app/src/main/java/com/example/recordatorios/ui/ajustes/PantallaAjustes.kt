package com.example.recordatorios.ui.ajustes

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
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recordatorios.data.remoto.ModoServidor
import com.example.recordatorios.model.OrdenRecordatorios
import com.example.recordatorios.model.TemaApp
import com.example.recordatorios.ui.componentes.IndicadorCarga
import com.example.recordatorios.ui.componentes.SelectorOpciones

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAjustes(
    onVolver: () -> Unit,
    viewModel: AjustesViewModel = viewModel(factory = AjustesViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.cargando) {
            IndicadorCarga("Cargando preferencias…", Modifier.padding(innerPadding))
            return@Scaffold
        }
        val prefs = uiState.preferencias
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Preferencias (DataStore)", style = MaterialTheme.typography.titleMedium)
            SelectorOpciones(
                titulo = "Tema",
                opciones = TemaApp.entries,
                seleccionada = prefs.tema,
                etiquetaDe = { it.etiqueta },
                onSeleccionar = { viewModel.onTemaSeleccionado(it) },
                mensajeError = null
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Mostrar recordatorios completados", modifier = Modifier.weight(1f))
                Switch(checked = prefs.mostrarCompletados, onCheckedChange = { viewModel.onMostrarCompletadosCambiado(it) })
            }
            SelectorOpciones(
                titulo = "Ordenar listado por",
                opciones = OrdenRecordatorios.entries,
                seleccionada = prefs.orden,
                etiquetaDe = { it.etiqueta },
                onSeleccionar = { viewModel.onOrdenSeleccionado(it) },
                mensajeError = null
            )

            // Información para documentar la prueba de persistencia y valores inválidos.
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Estado de las preferencias", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (prefs.clavesPredeterminadas.isEmpty()) "Todas las claves tienen un valor guardado."
                        else "Sin valor guardado (se usa el predeterminado): ${prefs.clavesPredeterminadas.joinToString()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        if (prefs.valoresInvalidos.isEmpty()) "No se detectaron valores inválidos."
                        else "⚠ Valor inválido detectado: ${prefs.valoresInvalidos.joinToString()} → se aplicó el valor predeterminado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (prefs.valoresInvalidos.isEmpty()) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.error
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.onGuardarValoresInvalidos() }) { Text("Guardar valor inválido") }
                        OutlinedButton(onClick = { viewModel.onRestablecer() }) { Text("Restablecer") }
                    }
                }
            }

            HorizontalDivider()
            Text("Servicio remoto", style = MaterialTheme.typography.titleMedium)
            Text("URL base: ${uiState.urlBase}", style = MaterialTheme.typography.bodySmall)
            if (uiState.usaServidorSimulado) {
                Text(
                    "Servidor simulado activo · ${uiState.registrosEnServidor} registro(s) en el servidor",
                    style = MaterialTheme.typography.bodySmall
                )
                SelectorOpciones(
                    titulo = "Respuesta del servidor (pruebas)",
                    opciones = ModoServidor.entries,
                    seleccionada = uiState.modoServidor,
                    etiquetaDe = { it.etiqueta },
                    onSeleccionar = { viewModel.onModoServidorSeleccionado(it) },
                    mensajeError = null
                )
                Text(
                    "La falta de conexión se prueba activando el modo avión del emulador.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
