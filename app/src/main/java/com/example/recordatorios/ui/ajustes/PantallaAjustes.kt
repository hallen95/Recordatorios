package com.example.recordatorios.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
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
        uiState.confirmarCierre?.let { pendientes ->
            AlertDialog(
                onDismissRequest = { viewModel.onCancelarCierre() },
                title = { Text("¿Cerrar sesión?") },
                text = {
                    Text("Tenés $pendientes cambio(s) sin sincronizar. Quedarán guardados en este dispositivo " +
                        "solo para tu cuenta y se subirán cuando vuelvas a iniciar sesión con conexión.")
                },
                confirmButton = { TextButton(onClick = { viewModel.onConfirmarCierre() }) { Text("Cerrar sesión") } },
                dismissButton = { TextButton(onClick = { viewModel.onCancelarCierre() }) { Text("Cancelar") } }
            )
        }
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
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
            Text("Cuenta (Firebase Authentication)", style = MaterialTheme.typography.titleMedium)
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Correo: ${uiState.email ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                    Text("UID: ${uiState.uid ?: "-"}", style = MaterialTheme.typography.bodySmall)
                    Text("Datos en la nube: ${uiState.raizFirestore}/{uid}/reminders",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Versión ${uiState.version} · ${uiState.entorno}",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { viewModel.onCerrarSesion() }, modifier = Modifier.fillMaxWidth()) {
                Text("Cerrar sesión")
            }

            HorizontalDivider()
            Text("Prueba de seguridad", style = MaterialTheme.typography.titleMedium)
            Text(
                "Intenta leer y escribir los recordatorios de otra cuenta. Las reglas de Firestore deben bloquearlo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = uiState.pruebaSeguridad.uidAjeno,
                onValueChange = { viewModel.onUidAjenoCambiado(it) },
                label = { Text("UID de otra cuenta") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { viewModel.onProbarAccesoAjeno() },
                enabled = uiState.pruebaSeguridad.uidAjeno.isNotBlank() && !uiState.pruebaSeguridad.enCurso,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (uiState.pruebaSeguridad.enCurso) "Probando…" else "Intentar acceder a esa cuenta")
            }
            uiState.pruebaSeguridad.resultados.forEach { linea ->
                Text(
                    linea,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (linea.contains("BLOQUEADO")) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
