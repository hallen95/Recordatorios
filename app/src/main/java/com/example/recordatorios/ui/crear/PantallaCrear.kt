package com.example.recordatorios.ui.crear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.model.Categoria
import com.example.recordatorios.model.EstadoRecordatorio
import com.example.recordatorios.model.Prioridad
import com.example.recordatorios.ui.componentes.CampoTexto
import com.example.recordatorios.ui.componentes.SelectorOpciones
import com.example.recordatorios.ui.theme.RecordatoriosTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCrear(
    onGuardar: () -> Unit,
    onCancelar: () -> Unit,
    viewModel: CrearViewModel = viewModel(factory = CrearViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Cuando el guardado termina con éxito, se avisa a la navegación.
    LaunchedEffect(uiState.guardadoExitoso) {
        if (uiState.guardadoExitoso) onGuardar()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.esEdicion) "Editar recordatorio" else "Nuevo recordatorio") },
                navigationIcon = {
                    IconButton(onClick = onCancelar, enabled = !uiState.enviando) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancelar y volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        FormularioRecordatorio(
            uiState = uiState,
            onTituloChange = { viewModel.onEvento(EventoCrear.TituloCambiado(it)) },
            onDescripcionChange = { viewModel.onEvento(EventoCrear.DescripcionCambiada(it)) },
            onCategoriaSeleccionada = { viewModel.onEvento(EventoCrear.CategoriaSeleccionada(it)) },
            onPrioridadSeleccionada = { viewModel.onEvento(EventoCrear.PrioridadSeleccionada(it)) },
            onEstadoSeleccionado = { viewModel.onEvento(EventoCrear.EstadoSeleccionado(it)) },
            onGuardar = { viewModel.onEvento(EventoCrear.Guardar) },
            onCancelar = onCancelar,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
fun FormularioRecordatorio(
    uiState: CrearUiState,
    onTituloChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onCategoriaSeleccionada: (Categoria) -> Unit,
    onPrioridadSeleccionada: (Prioridad) -> Unit,
    onGuardar: () -> Unit,
    onEstadoSeleccionado: (EstadoRecordatorio) -> Unit = {},
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mostrar = uiState.mostrarErrores
    val editable = !uiState.enviando && !uiState.cargandoDatos

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CampoTexto(
            valor = uiState.titulo,
            onValorChange = onTituloChange,
            etiqueta = "Título *",
            mensajeError = uiState.errorTitulo.takeIf { mostrar },
            enabled = editable
        )
        CampoTexto(
            valor = uiState.descripcion,
            onValorChange = onDescripcionChange,
            etiqueta = "Descripción (opcional)",
            mensajeError = uiState.errorDescripcion.takeIf { mostrar },
            singleLine = false,
            minLines = 3,
            contador = "${uiState.descripcion.length}/$MAX_CARACTERES_DESCRIPCION",
            enabled = editable
        )
        SelectorOpciones(
            titulo = "Categoría *",
            opciones = uiState.categoriasDisponibles,
            seleccionada = uiState.categoria,
            etiquetaDe = { it.nombre },
            onSeleccionar = onCategoriaSeleccionada,
            mensajeError = uiState.errorCategoria.takeIf { mostrar },
            enabled = editable
        )
        SelectorOpciones(
            titulo = "Prioridad *",
            opciones = uiState.prioridadesDisponibles,
            seleccionada = uiState.prioridad,
            etiquetaDe = { it.etiqueta },
            onSeleccionar = onPrioridadSeleccionada,
            mensajeError = uiState.errorPrioridad.takeIf { mostrar },
            enabled = editable
        )

        if (uiState.esEdicion) {
            SelectorOpciones(
                titulo = "Estado",
                opciones = uiState.estadosDisponibles,
                seleccionada = uiState.estado,
                etiquetaDe = { it.etiqueta },
                onSeleccionar = onEstadoSeleccionado,
                mensajeError = null,
                enabled = editable
            )
        }

        uiState.errorGuardado?.let { ErrorGuardado(mensaje = it) }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            OutlinedButton(onClick = onCancelar, enabled = editable, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            // Deshabilitado si el formulario es inválido o hay un envío en curso.
            Button(onClick = onGuardar, enabled = uiState.puedeGuardar, modifier = Modifier.weight(1f)) {
                if (uiState.enviando) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Guardando…")
                } else {
                    Text("Guardar")
                }
            }
        }
    }
}

/** Error general de guardado: ícono + texto, no solo color. */
@Composable
private fun ErrorGuardado(mensaje: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Filled.Warning, contentDescription = "Error",
                tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(8.dp))
            Text(mensaje, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FormularioPreview() {
    RecordatoriosTheme {
        FormularioRecordatorio(
            uiState = CrearUiState(
                titulo = "Ab",
                categoriasDisponibles = DatosSimulados.categorias.toList(),
                errorTitulo = "El título debe tener al menos 4 caracteres.",
                errorCategoria = "Seleccioná una categoría de la lista.",
                errorPrioridad = "Seleccioná una prioridad.",
                mostrarErrores = true
            ),
            onTituloChange = {}, onDescripcionChange = {}, onCategoriaSeleccionada = {},
            onPrioridadSeleccionada = {}, onGuardar = {}, onCancelar = {}
        )
    }
}
