package com.example.recordatorios.navegacion

/** Rutas del grafo de navegación. Detalle y edición solo reciben el id del recordatorio. */
object Rutas {
    const val LISTA = "lista"
    const val CREAR = "crear"
    const val AJUSTES = "ajustes"
    const val ARG_ID = "id"
    const val DETALLE = "detalle/{$ARG_ID}"
    const val EDITAR = "editar/{$ARG_ID}"

    fun detalle(id: String) = "detalle/$id"
    fun editar(id: String) = "editar/$id"
}
