package com.example.recordatorios.data

import com.example.recordatorios.data.auth.AuthRepository
import com.example.recordatorios.data.auth.EstadoSesion
import com.example.recordatorios.data.local.RecordatorioDao
import com.example.recordatorios.data.local.RecordatorioEntity
import com.example.recordatorios.data.preferencias.PreferenciasRepository
import com.example.recordatorios.data.remoto.CambiosRemotos
import com.example.recordatorios.data.remoto.ConectividadObserver
import com.example.recordatorios.data.remoto.FuenteRemotaRecordatorios
import com.example.recordatorios.data.remoto.ResultadoRemoto
import com.example.recordatorios.data.remoto.mensaje
import com.example.recordatorios.model.Categoria
import com.example.recordatorios.model.DatosRecordatorio
import com.example.recordatorios.model.EstadoRecordatorio
import com.example.recordatorios.model.EstadoSync
import com.example.recordatorios.model.OrdenRecordatorios
import com.example.recordatorios.model.Recordatorio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.util.Log
import java.util.UUID

/**
 * Repositorio local-first que coordina Room (fuente de verdad local), Firestore
 * (copia cloud por usuario), Firebase Auth (identidad) y DataStore (preferencias).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RepositorioLocalFirst(
    private val dao: RecordatorioDao,
    private val remota: FuenteRemotaRecordatorios,
    private val auth: AuthRepository,
    private val preferencias: PreferenciasRepository,
    private val conectividad: ConectividadObserver,
    private val scope: CoroutineScope
) : RecordatorioRepository {

    private val mutexSincronizacion = Mutex()
    private val sincronizando = MutableStateFlow(false)
    private val ultimoError = MutableStateFlow<String?>(null)
    private val ultimaSincronizacion = MutableStateFlow<Long?>(null)

    /** uid de la cuenta activa (null sin sesión). Todo lo que se lee depende de él. */
    private val uidActual: Flow<String?> = auth.estadoSesion
        .map { (it as? EstadoSesion.Activa)?.usuario?.uid }
        .distinctUntilChanged()

    override val categorias: List<Categoria> = DatosSimulados.categorias.toList()

    override val estadoSincronizacion: StateFlow<EstadoSincronizacion> = combine(
        conectividad.estaConectado,
        sincronizando,
        uidActual.flatMapLatest { uid -> if (uid == null) flowOf(0) else dao.observarCantidadPendientes(uid) },
        ultimoError,
        ultimaSincronizacion
    ) { conectado, enCurso, pendientes, error, ultima ->
        EstadoSincronizacion(conectado, enCurso, pendientes, error, ultima)
    }.stateIn(scope, SharingStarted.Eagerly, EstadoSincronizacion())

    init {
        // Al iniciar sesión o recuperar la conexión, se envían los pendientes.
        scope.launch {
            combine(conectividad.estaConectado, uidActual) { conectado, uid -> conectado && uid != null }
                .distinctUntilChanged()
                .filter { it }
                .collect { sincronizar() }
        }
        // Cambios en tiempo real desde Firestore (por ejemplo, hechos en otro dispositivo).
        scope.launch {
            uidActual.flatMapLatest { uid ->
                if (uid == null) emptyFlow() else remota.observarCambios(uid).map { uid to it }
            }.collect { (uid, resultado) ->
                when (resultado) {
                    is ResultadoRemoto.Exito -> aplicarCambiosRemotos(uid, resultado.datos)
                    ResultadoRemoto.SesionInvalida -> auth.cerrarSesion(resultado.mensaje())
                    else -> Unit // sin red: se seguirá mostrando Room
                }
            }
        }
    }

    // ---------------- Lectura (siempre desde Room, filtrada por cuenta) ----------------

    override fun observarRecordatorios(): Flow<List<Recordatorio>> =
        combine(uidActual, preferencias.preferencias) { uid, prefs -> uid to prefs }
            .flatMapLatest { (uid, prefs) ->
                if (uid == null) flowOf(emptyList())
                else {
                    val origen = if (prefs.mostrarCompletados) dao.observarTodos(uid)
                    else dao.observarExcluyendoEstado(uid, EstadoRecordatorio.Completado.codigo)
                    origen.map { lista -> lista.map { it.aDominio() }.ordenar(prefs.orden) }
                }
            }

    override fun observarRecordatorio(id: String): Flow<Recordatorio?> =
        uidActual.flatMapLatest { uid ->
            if (uid == null) flowOf(null) else dao.observarPorId(id, uid).map { it?.aDominio() }
        }

    private fun List<Recordatorio>.ordenar(orden: OrdenRecordatorios) = when (orden) {
        OrdenRecordatorios.FECHA -> sortedByDescending { it.fechaCreacion }
        OrdenRecordatorios.PRIORIDAD -> sortedWith(compareBy({ it.prioridad.peso }, { -it.fechaCreacion }))
        OrdenRecordatorios.TITULO -> sortedBy { it.titulo.lowercase() }
    }

    // ---------------- Escritura (primero Room, después la nube) ----------------

    private fun uidObligatorio(): String =
        auth.usuarioActual?.uid ?: throw IllegalStateException("No hay una sesión activa.")

    /** Autorización en la capa de datos: no alcanza con ocultar botones en la interfaz. */
    private suspend fun registroPropio(id: String): RecordatorioEntity? {
        val uid = uidObligatorio()
        val registro = dao.obtenerPorId(id) ?: return null
        if (registro.uid != uid) throw SecurityException("El recordatorio pertenece a otra cuenta.")
        return registro
    }

    override suspend fun crear(datos: DatosRecordatorio): String {
        val uid = uidObligatorio()
        val ahora = System.currentTimeMillis()
        val entidad = RecordatorioEntity(
            id = UUID.randomUUID().toString(),
            uid = uid,
            titulo = datos.titulo,
            descripcion = datos.descripcion,
            categoriaId = datos.categoria.id,
            prioridad = datos.prioridad.codigo,
            estado = datos.estado.codigo,
            fechaCreacion = ahora,
            fechaActualizacion = ahora,
            fechaLimite = null,
            ubicacion = null,
            estadoSync = EstadoSync.PENDIENTE.name
        )
        dao.insertar(entidad)
        sincronizar()
        return entidad.id
    }

    override suspend fun actualizar(id: String, datos: DatosRecordatorio) {
        val actual = registroPropio(id) ?: return
        dao.actualizar(
            actual.copy(
                titulo = datos.titulo,
                descripcion = datos.descripcion,
                categoriaId = datos.categoria.id,
                prioridad = datos.prioridad.codigo,
                estado = datos.estado.codigo,
                fechaActualizacion = System.currentTimeMillis(),
                estadoSync = EstadoSync.PENDIENTE.name,
                errorSync = null
            )
        )
        sincronizar()
    }

    override suspend fun eliminar(id: String) {
        val actual = registroPropio(id) ?: return
        if (!actual.existeEnServidor) {
            dao.eliminarPorId(id)
        } else {
            dao.actualizar(
                actual.copy(
                    estadoSync = EstadoSync.PENDIENTE_ELIMINAR.name,
                    fechaActualizacion = System.currentTimeMillis()
                )
            )
            sincronizar()
        }
    }

    // ---------------- Sesión ----------------

    override suspend fun contarPendientes(): Int =
        auth.usuarioActual?.uid?.let { dao.contarPendientes(it) } ?: 0

    override suspend fun cerrarSesion() {
        val uid = auth.usuarioActual?.uid
        if (uid != null) {
            // Lo ya respaldado en Firestore se borra del dispositivo (se recupera al volver a entrar).
            // Los pendientes quedan guardados con su uid: ninguna otra cuenta puede verlos.
            dao.eliminarSincronizadosDe(uid)
        }
        ultimoError.value = null
        ultimaSincronizacion.value = null
        auth.cerrarSesion()
    }

    override suspend fun probarAccesoAOtraCuenta(uidAjeno: String): List<String> {
        val uidPropio = uidObligatorio()
        val lectura = remota.intentarLeerOtraCuenta(uidAjeno)
        val escritura = remota.intentarEscribirOtraCuenta(uidAjeno, uidPropio)
        fun describir(r: ResultadoRemoto<*>) =
            if (r is ResultadoRemoto.Exito) "PERMITIDO (las reglas no protegen los datos)" else "BLOQUEADO → ${r.mensaje()}"
        val lineas = listOf(
            "Lectura de $uidAjeno: ${describir(lectura)}",
            "Escritura en $uidAjeno: ${describir(escritura)}"
        )
        lineas.forEach { Log.i("PruebaSeguridad", "cuenta=$uidPropio → $it") }
        return lineas
    }

    // ---------------- Sincronización controlada ----------------

    override fun sincronizar() {
        scope.launch { sincronizarAhora() }
    }

    private suspend fun sincronizarAhora() {
        val uid = auth.usuarioActual?.uid ?: return
        if (!conectividad.hayConexion()) {
            ultimoError.value = null // sin red: los cambios esperan como pendientes
            return
        }
        mutexSincronizacion.withLock {
            sincronizando.value = true
            try {
                var error: String? = null

                // 1) Subir operaciones pendientes de esta cuenta.
                for (pendiente in dao.obtenerPendientes(uid)) {
                    val eliminar = pendiente.estadoSync == EstadoSync.PENDIENTE_ELIMINAR.name
                    val resultado = if (eliminar) remota.eliminar(uid, pendiente.id)
                    else remota.guardar(uid, pendiente.aRemoto())

                    when (resultado) {
                        is ResultadoRemoto.Exito ->
                            if (eliminar) dao.eliminarPorId(pendiente.id)
                            else dao.marcarSincronizado(pendiente.id, pendiente.fechaActualizacion)

                        ResultadoRemoto.SinConexion -> { error = resultado.mensaje(); break }

                        ResultadoRemoto.SesionInvalida -> {
                            auth.cerrarSesion(resultado.mensaje()); return
                        }

                        else -> {
                            error = resultado.mensaje()
                            dao.marcarError(pendiente.id, resultado.mensaje())
                        }
                    }
                }

                // 2) Traer la copia cloud y guardarla en Room.
                if (error == null) {
                    when (val remoto = remota.obtenerTodos(uid)) {
                        is ResultadoRemoto.Exito -> aplicarCambiosRemotos(
                            uid, CambiosRemotos(remoto.datos, emptyList(), desdeCache = false)
                        )
                        ResultadoRemoto.SesionInvalida -> { auth.cerrarSesion(remoto.mensaje()); return }
                        else -> error = remoto.mensaje()
                    }
                }

                ultimoError.value = error
                if (error == null) ultimaSincronizacion.value = System.currentTimeMillis()
            } finally {
                sincronizando.value = false
            }
        }
    }

    /** Documento remoto -> Entity -> Room, sin pisar cambios locales pendientes. */
    private suspend fun aplicarCambiosRemotos(uid: String, cambios: CambiosRemotos) {
        if (auth.usuarioActual?.uid != uid) return // la sesión cambió mientras llegaban los datos
        val conCambiosLocales = dao.obtenerPendientes(uid).map { it.id }.toSet()
        val entidades = cambios.actualizados
            .mapNotNull { it.aEntidadSincronizada(uid) }
            .filter { it.id !in conCambiosLocales }
        if (entidades.isNotEmpty()) dao.upsert(entidades)
        if (!cambios.desdeCache) cambios.eliminados.forEach { dao.eliminarSiSincronizado(it, uid) }
    }
}
