package com.example.recordatorios.data

import com.example.recordatorios.data.local.RecordatorioDao
import com.example.recordatorios.data.local.RecordatorioEntity
import com.example.recordatorios.data.preferencias.PreferenciasRepository
import com.example.recordatorios.data.remoto.ConectividadObserver
import com.example.recordatorios.data.remoto.RecordatoriosApi
import com.example.recordatorios.data.remoto.ResultadoRemoto
import com.example.recordatorios.data.remoto.llamarApi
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
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Repositorio local-first:
 *  - Room es la fuente de verdad: la interfaz solo lee de Room.
 *  - Cada operación se guarda primero en Room marcada como PENDIENTE.
 *  - La sincronización envía los pendientes al servicio y luego trae los cambios remotos.
 */
class RepositorioLocalFirst(
    private val dao: RecordatorioDao,
    private val api: RecordatoriosApi,
    private val preferencias: PreferenciasRepository,
    private val conectividad: ConectividadObserver,
    private val scope: CoroutineScope
) : RecordatorioRepository {

    // Evita que dos sincronizaciones corran al mismo tiempo (y envíen lo mismo dos veces).
    private val mutexSincronizacion = Mutex()

    private val sincronizando = MutableStateFlow(false)
    private val ultimoError = MutableStateFlow<String?>(null)
    private val ultimaSincronizacion = MutableStateFlow<Long?>(null)

    override val categorias: List<Categoria> = DatosSimulados.categorias.toList()

    override val estadoSincronizacion: StateFlow<EstadoSincronizacion> = combine(
        conectividad.estaConectado, sincronizando, dao.observarCantidadPendientes(),
        ultimoError, ultimaSincronizacion
    ) { conectado, enCurso, pendientes, error, ultima ->
        EstadoSincronizacion(conectado, enCurso, pendientes, error, ultima)
    }.stateIn(scope, SharingStarted.Eagerly, EstadoSincronizacion())

    init {
        // Al iniciar con red y cada vez que se recupera la conexión, se sincroniza.
        scope.launch {
            conectividad.estaConectado.filter { it }.collect { sincronizar() }
        }
    }

    // ---------------- Lectura (siempre desde Room) ----------------

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observarRecordatorios(): Flow<List<Recordatorio>> =
        preferencias.preferencias.flatMapLatest { prefs ->
            val origen = if (prefs.mostrarCompletados) dao.observarTodos()
            else dao.observarExcluyendoEstado(EstadoRecordatorio.Completado.codigo)
            origen.map { entidades -> entidades.map { it.aDominio() }.ordenar(prefs.orden) }
        }

    override fun observarRecordatorio(id: String): Flow<Recordatorio?> =
        dao.observarPorId(id).map { it?.aDominio() }

    private fun List<Recordatorio>.ordenar(orden: OrdenRecordatorios) = when (orden) {
        OrdenRecordatorios.FECHA -> sortedByDescending { it.fechaCreacion }
        OrdenRecordatorios.PRIORIDAD -> sortedWith(compareBy({ it.prioridad.peso }, { -it.fechaCreacion }))
        OrdenRecordatorios.TITULO -> sortedBy { it.titulo.lowercase() }
    }

    // ---------------- Escritura (primero Room, después sincronización) ----------------

    override suspend fun crear(datos: DatosRecordatorio): String {
        val ahora = System.currentTimeMillis()
        val entidad = RecordatorioEntity(
            id = UUID.randomUUID().toString(), // id estable: el mismo en Room y en el servidor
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
        val actual = dao.obtenerPorId(id) ?: return
        dao.actualizar(
            actual.copy(
                titulo = datos.titulo,
                descripcion = datos.descripcion,
                categoriaId = datos.categoria.id,
                prioridad = datos.prioridad.codigo,
                estado = datos.estado.codigo,
                fechaActualizacion = System.currentTimeMillis(),
                estadoSync = EstadoSync.PENDIENTE.name, // se modifica el mismo registro, no se crea otro
                errorSync = null
            )
        )
        sincronizar()
    }

    override suspend fun eliminar(id: String) {
        val actual = dao.obtenerPorId(id) ?: return
        if (!actual.existeEnServidor) {
            dao.eliminarPorId(id) // nunca llegó al servidor: se borra solo localmente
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

    // ---------------- Sincronización controlada ----------------

    override fun sincronizar() {
        scope.launch { sincronizarAhora() }
    }

    private suspend fun sincronizarAhora() {
        if (!conectividad.hayConexion()) {
            ultimoError.value = null // sin red: los cambios esperan como pendientes
            return
        }
        mutexSincronizacion.withLock {
            sincronizando.value = true
            try {
                var error: String? = null

                // 1) Enviar operaciones pendientes (incluye las que fallaron antes).
                for (pendiente in dao.obtenerPendientes()) {
                    val eliminar = pendiente.estadoSync == EstadoSync.PENDIENTE_ELIMINAR.name
                    val resultado = if (eliminar) llamarApi { api.eliminar(pendiente.id) }
                    else llamarApi { api.guardar(pendiente.id, pendiente.aDto()) }

                    when {
                        resultado is ResultadoRemoto.Exito ->
                            if (eliminar) dao.eliminarPorId(pendiente.id)
                            else dao.marcarSincronizado(pendiente.id, pendiente.fechaActualizacion)

                        // Si ya no existe en el servidor, la eliminación está cumplida.
                        eliminar && resultado is ResultadoRemoto.ErrorHttp && resultado.codigo == 404 ->
                            dao.eliminarPorId(pendiente.id)

                        // Se perdió la red: se deja PENDIENTE y se reintenta al reconectar.
                        resultado is ResultadoRemoto.SinConexion -> {
                            error = resultado.mensaje()
                            break
                        }

                        // 4xx, 5xx, timeout: queda marcado con ERROR para un nuevo intento.
                        else -> {
                            error = resultado.mensaje()
                            dao.marcarError(pendiente.id, resultado.mensaje())
                        }
                    }
                }

                // 2) Traer los datos remotos, transformarlos y guardarlos en Room.
                if (error == null) {
                    when (val remoto = llamarApi { api.obtenerTodos() }) {
                        is ResultadoRemoto.Exito -> {
                            val idsConCambiosLocales = dao.obtenerPendientes().map { it.id }.toSet()
                            val entidades = remoto.datos.orEmpty()
                                .mapNotNull { it.aEntidadSincronizada() }      // DTO -> Entity (valida)
                                .filter { it.id !in idsConCambiosLocales }    // no pisar cambios locales
                            dao.upsert(entidades)                              // upsert: sin duplicados
                        }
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
}
