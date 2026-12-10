package com.example.recordatorios.data.remoto

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Implementación con Cloud Firestore.
 * Estructura: {raiz}/{uid}/reminders/{reminderId}
 *   raiz = "users" en release y "dev_users" en debug (BuildConfig.FIRESTORE_RAIZ).
 */
class FirestoreFuenteRemota(
    private val firestore: FirebaseFirestore,
    private val raiz: String
) : FuenteRemotaRecordatorios {

    private fun coleccion(uid: String): CollectionReference =
        firestore.collection(raiz).document(uid).collection("reminders")

    /** set() con el mismo id reemplaza el documento: un reintento no crea una copia. */
    override suspend fun guardar(uid: String, recordatorio: RecordatorioRemoto) = llamarFirebase {
        coleccion(uid).document(recordatorio.id).set(recordatorio.aMapa()).await()
        Unit
    }

    override suspend fun eliminar(uid: String, id: String) = llamarFirebase {
        coleccion(uid).document(id).delete().await()
        Unit
    }

    override suspend fun obtenerTodos(uid: String) = llamarFirebase {
        coleccion(uid).get(Source.SERVER).await().documents.map { doc ->
            RecordatorioRemoto.desdeMapa(doc.id, doc.data.orEmpty())
        }
    }

    override fun observarCambios(uid: String): Flow<ResultadoRemoto<CambiosRemotos>> = callbackFlow {
        val registro = coleccion(uid).addSnapshotListener { snapshot, error ->
            when {
                error != null -> trySend(clasificar(error))
                snapshot != null -> {
                    val actualizados = mutableListOf<RecordatorioRemoto>()
                    val eliminados = mutableListOf<String>()
                    for (cambio in snapshot.documentChanges) {
                        val doc = cambio.document
                        if (cambio.type == DocumentChange.Type.REMOVED) eliminados += doc.id
                        else actualizados += RecordatorioRemoto.desdeMapa(doc.id, doc.data)
                    }
                    trySend(
                        ResultadoRemoto.Exito(
                            CambiosRemotos(actualizados, eliminados, snapshot.metadata.isFromCache)
                        )
                    )
                }
            }
        }
        awaitClose { registro.remove() }
    }

    override suspend fun intentarLeerOtraCuenta(uidAjeno: String) = llamarFirebase {
        coleccion(uidAjeno).get(Source.SERVER).await().size()
    }

    override suspend fun intentarEscribirOtraCuenta(uidAjeno: String, uidPropio: String) = llamarFirebase {
        coleccion(uidAjeno).document("prueba-intrusion").set(
            mapOf("id" to "prueba-intrusion", "ownerUid" to uidPropio, "titulo" to "Intento de escritura ajena")
        ).await()
        Unit
    }
}
