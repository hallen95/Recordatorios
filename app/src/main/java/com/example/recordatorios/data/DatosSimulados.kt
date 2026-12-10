package com.example.recordatorios.data

import androidx.compose.ui.graphics.Color
import com.example.recordatorios.model.Categoria
import com.example.recordatorios.model.EstadoRecordatorio
import com.example.recordatorios.model.Prioridad
import com.example.recordatorios.model.Recordatorio

/** Catálogo fijo de categorías y datos de ejemplo (siembran el servidor simulado y los @Preview). */
object DatosSimulados {

    private val trabajo = Categoria(1, "Trabajo")
    private val personal = Categoria(2, "Personal")
    private val estudio = Categoria(3, "Estudio")
    private val salud = Categoria(4, "Salud")

    // Set: categorías sin repetir
    val categorias: Set<Categoria> = linkedSetOf(trabajo, personal, estudio, salud)

    // Map: cada categoría asociada a un color
    val coloresPorCategoria: Map<Categoria, Color> = mapOf(
        trabajo to Color(0xFF1E88E5),
        personal to Color(0xFF8E24AA),
        estudio to Color(0xFFF4511E),
        salud to Color(0xFF43A047)
    )

    fun categoriaPorId(id: Int?): Categoria? = categorias.find { it.id == id }

    private const val BASE = 1_765_000_000_000L // fecha fija para los ejemplos

    val recordatorios: List<Recordatorio> = listOf(
        Recordatorio("ejemplo-1", "Entregar informe mensual", trabajo, Prioridad.Alta,
            EstadoRecordatorio.Pendiente, BASE + 1, fechaLimite = "12/12/2026"),
        Recordatorio("ejemplo-2", "Comprar regalo de cumpleaños", personal, Prioridad.Media,
            EstadoRecordatorio.EnProgreso, BASE + 2),
        Recordatorio("ejemplo-3", "Estudiar para el parcial", estudio, Prioridad.Alta,
            EstadoRecordatorio.EnProgreso, BASE + 3, descripcion = "Unidades 1 a 3"),
        Recordatorio("ejemplo-4", "Turno con el médico", salud, Prioridad.Media,
            EstadoRecordatorio.Pendiente, BASE + 4, ubicacion = "Clínica Central"),
        Recordatorio("ejemplo-5", "Responder correos", trabajo, Prioridad.Baja,
            EstadoRecordatorio.Completado, BASE + 5),
        Recordatorio("ejemplo-6", "Ir al gimnasio", salud, Prioridad.Baja,
            EstadoRecordatorio.Pendiente, BASE + 6)
    )
}
