package com.example.recordatorios.ui.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.recordatorios.BuildConfig

@Composable
fun PantallaAcceso(
    motivoCierre: String?,
    viewModel: AccesoViewModel = viewModel(factory = AccesoViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val registro = uiState.modo == ModoAcceso.REGISTRARSE

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.padding(top = 24.dp))
            Text("Recordatorios", style = MaterialTheme.typography.headlineMedium)
            Text(
                if (registro) "Creá una cuenta para sincronizar tus recordatorios en la nube."
                else "Iniciá sesión para ver tus recordatorios.",
                style = MaterialTheme.typography.bodyMedium
            )

            // Sesión perdida o inválida (por ejemplo, cuenta deshabilitada).
            if (motivoCierre != null) MensajeAviso(motivoCierre)

            OutlinedTextField(
                value = uiState.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text("Correo electrónico") },
                singleLine = true,
                enabled = !uiState.enCurso,
                isError = uiState.errorEmail != null,
                supportingText = { uiState.errorEmail?.let { Text("Error: $it") } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
                    .semantics { uiState.errorEmail?.let { this.error(it) } }
            )
            OutlinedTextField(
                value = uiState.contrasena,
                onValueChange = viewModel::onContrasenaChange,
                label = { Text("Contraseña") },
                singleLine = true,
                enabled = !uiState.enCurso,
                isError = uiState.errorContrasena != null,
                supportingText = { uiState.errorContrasena?.let { Text("Error: $it") } },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            if (registro) {
                OutlinedTextField(
                    value = uiState.confirmacion,
                    onValueChange = viewModel::onConfirmacionChange,
                    label = { Text("Repetir contraseña") },
                    singleLine = true,
                    enabled = !uiState.enCurso,
                    isError = uiState.errorConfirmacion != null,
                    supportingText = { uiState.errorConfirmacion?.let { Text("Error: $it") } },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            uiState.error?.let { MensajeAviso(it) }

            Button(
                onClick = viewModel::onEnviar,
                enabled = uiState.puedeEnviar,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.enCurso) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(if (registro) "Creando cuenta…" else "Iniciando sesión…")
                } else {
                    Text(if (registro) "Crear cuenta" else "Iniciar sesión")
                }
            }
            TextButton(
                onClick = viewModel::onCambiarModo,
                enabled = !uiState.enCurso,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(if (registro) "¿Ya tenés cuenta? Iniciá sesión" else "¿No tenés cuenta? Registrate")
            }
            Text(
                "Versión ${BuildConfig.VERSION_NAME} · ${BuildConfig.ENTORNO}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun MensajeAviso(texto: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Filled.Warning, contentDescription = "Error",
                tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(8.dp))
            Text(texto, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}
