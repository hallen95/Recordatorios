package com.example.recordatorios.ui.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recordatorios.data.auth.AuthRepository
import com.example.recordatorios.data.auth.ResultadoAuth
import com.example.recordatorios.ui.contenedor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ModoAcceso { INICIAR_SESION, REGISTRARSE }

data class AccesoUiState(
    val modo: ModoAcceso = ModoAcceso.INICIAR_SESION,
    val email: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val enCurso: Boolean = false,          // autenticación en curso
    val error: String? = null              // error de autenticación (ya traducido)
) {
    val errorEmail: String? get() =
        if (email.isNotBlank() && !email.trim().matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")))
            "Ingresá un correo válido." else null
    val errorContrasena: String? get() =
        if (contrasena.isNotEmpty() && contrasena.length < 6) "Mínimo 6 caracteres." else null
    val errorConfirmacion: String? get() =
        if (modo == ModoAcceso.REGISTRARSE && confirmacion.isNotEmpty() && confirmacion != contrasena)
            "Las contraseñas no coinciden." else null
    val puedeEnviar: Boolean get() =
        !enCurso && email.isNotBlank() && contrasena.length >= 6 && errorEmail == null &&
                (modo == ModoAcceso.INICIAR_SESION || confirmacion == contrasena)
}

class AccesoViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AccesoUiState())
    val uiState: StateFlow<AccesoUiState> = _uiState.asStateFlow()

    fun onEmailChange(valor: String) = _uiState.update { it.copy(email = valor, error = null) }
    fun onContrasenaChange(valor: String) = _uiState.update { it.copy(contrasena = valor, error = null) }
    fun onConfirmacionChange(valor: String) = _uiState.update { it.copy(confirmacion = valor, error = null) }
    fun onCambiarModo() = _uiState.update {
        it.copy(
            modo = if (it.modo == ModoAcceso.INICIAR_SESION) ModoAcceso.REGISTRARSE else ModoAcceso.INICIAR_SESION,
            confirmacion = "", error = null
        )
    }

    fun onEnviar() {
        val actual = _uiState.value
        if (!actual.puedeEnviar) return
        _uiState.update { it.copy(enCurso = true, error = null) }
        viewModelScope.launch {
            val resultado = if (actual.modo == ModoAcceso.REGISTRARSE)
                auth.registrar(actual.email, actual.contrasena)
            else auth.iniciarSesion(actual.email, actual.contrasena)
            // Con éxito, el estado de sesión cambia y la app muestra la cuenta nueva.
            // La contraseña se descarta del estado: nunca se guarda.
            _uiState.update {
                when (resultado) {
                    ResultadoAuth.Exito -> AccesoUiState(modo = it.modo)
                    is ResultadoAuth.Error -> it.copy(enCurso = false, error = resultado.mensaje)
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { AccesoViewModel(contenedor().auth) }
        }
    }
}
