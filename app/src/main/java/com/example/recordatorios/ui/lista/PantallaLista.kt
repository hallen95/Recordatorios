package com.example.recordatorios.ui.lista

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recordatorios.data.DatosSimulados
import com.example.recordatorios.ui.componentes.BannerSincronizacion
import com.example.recordatorios.ui.componentes.IndicadorCarga
import com.example.recordatorios.ui.componentes.MensajeError
import com.example.recordatorios.ui.componentes.MensajeVacio
import com.example.recordatorios.ui.componentes.TarjetaRecordatorio
import com.example.recordatorios.ui.theme.RecordatoriosTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaLista(
    onCrearRecordatorio: () -> Unit,
    onRecordatorioClick: (String) -> Unit,
    onAbrirAjustes: () -> Unit,
    viewModel: ListaViewModel = viewModel(factory = ListaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sincronizacion by viewModel.estadoSincronizacion.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis recordatorios") },
                actions = {
                    IconButton(onClick = viewModel::onSincronizar, enabled = sincronizacion.conectado) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Sincronizar ahora")
                    }
                    IconButton(onClick = onAbrirAjustes) {
                        Icon(Icons.Filled.Settings, contentDescription = "Ajustes")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCrearRecordatorio) {
                Icon(Icons.Filled.Add, contentDescription = "Crear recordatorio")
            }
        }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding)) {
            BannerSincronizacion(estado = sincronizacion, onReintentar = viewModel::onSincronizar)
            ContenidoLista(
                uiState = uiState,
                onRecordatorioClick = onRecordatorioClick,
                onCrearRecordatorio = onCrearRecordatorio,
                onReintentar = viewModel::onReintentar
            )
        }
    }
}

/** Muestra un único estado a la vez gracias al when exhaustivo. */
@Composable
fun ContenidoLista(
    uiState: ListaUiState,
    onRecordatorioClick: (String) -> Unit,
    onCrearRecordatorio: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        ListaUiState.Cargando -> IndicadorCarga("Cargando recordatorios…", modifier)
        ListaUiState.Vacio -> MensajeVacio(onCrearRecordatorio, modifier)
        is ListaUiState.Error -> MensajeError(uiState.mensaje, onReintentar, modifier)
        is ListaUiState.ConDatos -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(uiState.recordatorios, key = { it.id }) { recordatorio ->
                TarjetaRecordatorio(recordatorio = recordatorio, onClick = onRecordatorioClick)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ContenidoListaPreview() {
    RecordatoriosTheme {
        ContenidoLista(
            uiState = ListaUiState.ConDatos(DatosSimulados.recordatorios),
            onRecordatorioClick = {}, onCrearRecordatorio = {}, onReintentar = {}
        )
    }
}
