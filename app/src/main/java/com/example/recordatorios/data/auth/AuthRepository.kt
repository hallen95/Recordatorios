package com.example.recordatorios.data.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

data class Usuario(val uid: String, val email: String?)

/** Estado de autenticación, sin detalles del proveedor. */
sealed interface EstadoSesion {
    data object Verificando : EstadoSesion
    data class SinSesion(val motivo: String? = null) : EstadoSesion
    data class Activa(val usuario: Usuario) : EstadoSesion
}

sealed interface ResultadoAuth {
    data object Exito : ResultadoAuth
    data class Error(val mensaje: String) : ResultadoAuth
}

interface AuthRepository {
    val estadoSesion: StateFlow<EstadoSesion>
    val usuarioActual: Usuario?
    suspend fun registrar(email: String, contrasena: String): ResultadoAuth
    suspend fun iniciarSesion(email: String, contrasena: String): ResultadoAuth
    fun cerrarSesion(motivo: String? = null)
    suspend fun verificarSesion()
}

/**
 * Firebase Authentication administra la sesión y los tokens: la app NO guarda
 * contraseñas ni tokens propios (ni en DataStore ni en Room).
 */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth,
    scope: CoroutineScope
) : AuthRepository {

    private val _estadoSesion = MutableStateFlow<EstadoSesion>(EstadoSesion.Verificando)
    override val estadoSesion: StateFlow<EstadoSesion> = _estadoSesion.asStateFlow()

    @Volatile private var motivoProximoCierre: String? = null

    override val usuarioActual: Usuario?
        get() = auth.currentUser?.let { Usuario(it.uid, it.email) }

    init {
        // Firebase recuerda la sesión: al reabrir la app, el listener informa el usuario existente.
        auth.addAuthStateListener { firebaseAuth ->
            val usuario = firebaseAuth.currentUser
            _estadoSesion.value = if (usuario != null) {
                EstadoSesion.Activa(Usuario(usuario.uid, usuario.email))
            } else {
                EstadoSesion.SinSesion(motivoProximoCierre).also { motivoProximoCierre = null }
            }
        }
        scope.launch { verificarSesion() }
    }

    override suspend fun registrar(email: String, contrasena: String): ResultadoAuth =
        ejecutar { auth.createUserWithEmailAndPassword(email.trim(), contrasena).await() }

    override suspend fun iniciarSesion(email: String, contrasena: String): ResultadoAuth =
        ejecutar { auth.signInWithEmailAndPassword(email.trim(), contrasena).await() }

    override fun cerrarSesion(motivo: String?) {
        motivoProximoCierre = motivo
        auth.signOut()
    }

    /** Detecta una sesión inválida (usuario eliminado/deshabilitado o token revocado). */
    override suspend fun verificarSesion() {
        val usuario = auth.currentUser ?: return
        try {
            withTimeout(8_000) { usuario.reload().await() }
        } catch (e: FirebaseAuthInvalidUserException) {
            cerrarSesion("Tu sesión ya no es válida (la cuenta fue eliminada o deshabilitada).")
        } catch (e: TimeoutCancellationException) {
            // Sin respuesta: se mantiene la sesión local y se reintenta más adelante.
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin red u otro error transitorio: la sesión sigue siendo válida localmente.
        }
    }

    private suspend fun ejecutar(operacion: suspend () -> Unit): ResultadoAuth =
        try {
            withTimeout(15_000) { operacion() }
            ResultadoAuth.Exito
        } catch (e: TimeoutCancellationException) {
            ResultadoAuth.Error("El servidor de autenticación no respondió. Intentá de nuevo.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ResultadoAuth.Error(mensajeDe(e))
        }

    private fun mensajeDe(e: Exception): String = when (e) {
        is FirebaseAuthWeakPasswordException -> "La contraseña debe tener al menos 6 caracteres."
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo."
        is FirebaseAuthInvalidUserException -> "No existe una cuenta con ese correo o fue deshabilitada."
        is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos."
        is FirebaseNetworkException -> "Sin conexión. Verificá tu red e intentá de nuevo."
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Esperá unos minutos."
        else -> "No se pudo completar la operación. Intentá de nuevo."
    }
}
