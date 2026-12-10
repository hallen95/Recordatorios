package com.example.recordatorios.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Campo de texto controlado: no guarda estado propio, recibe el valor
 * y avisa los cambios mediante onValorChange.
 */
@Composable
fun CampoTexto(
    valor: String,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    mensajeError: String?,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    contador: String? = null,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        label = { Text(etiqueta) },
        isError = mensajeError != null,
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        supportingText = {
            Row(Modifier.fillMaxWidth()) {
                // El error se comunica con texto, no solo con color.
                Text(
                    text = if (mensajeError != null) "Error: $mensajeError" else "",
                    modifier = Modifier.weight(1f)
                )
                if (contador != null) Text(contador)
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (mensajeError != null) this.error(mensajeError) }
    )
}

/** Selector controlado de una opción entre varias (categoría o prioridad). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SelectorOpciones(
    titulo: String,
    opciones: List<T>,
    seleccionada: T?,
    etiquetaDe: (T) -> String,
    onSeleccionar: (T) -> Unit,
    mensajeError: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (mensajeError != null) this.error(mensajeError) },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(titulo, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { opcion ->
                val marcada = opcion == seleccionada
                FilterChip(
                    selected = marcada,
                    onClick = { onSeleccionar(opcion) },
                    enabled = enabled,
                    label = { Text(etiquetaDe(opcion)) },
                    leadingIcon = if (marcada) {
                        { Icon(Icons.Filled.Check, contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                    } else null
                )
            }
        }
        if (mensajeError != null) {
            Text(
                text = "Error: $mensajeError",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
