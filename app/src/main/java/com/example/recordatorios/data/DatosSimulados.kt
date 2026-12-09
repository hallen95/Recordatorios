package com.example.recordatorios.data

import androidx.compose.ui.graphics.Color
import com.example.recordatorios.model.Categoria
import com.example.recordatorios.model.EstadoRecordatorio
import com.example.recordatorios.model.Prioridad
import com.example.recordatorios.model.Recordatorio

object DatosSimulados {

    private val trabajo = Categoria(1, "Trabajo")
    private val personal = Categoria(2, "Personal")
    private val estudio = Categoria(3, "Estudio")
    private val salud = Categoria(4, "Salud")

    // List: datos simulados
    val recordatorios: List<Recordatorio> = listOf(
        Recordatorio(1, "Entregar informe mensual", trabajo, Prioridad.Alta,
            EstadoRecordatorio.Pendiente, fechaLimite = "12/12/2026"),
        Recordatorio(2, "Comprar regalo de cumpleaños", personal, Prioridad.Media,
            EstadoRecordatorio.EnProgreso),
        Recordatorio(3, "Estudiar para el parcial", estudio, Prioridad.Alta,
            EstadoRecordatorio.EnProgreso, descripcion = "Unidades 1 a 3"),
        Recordatorio(4, "Turno con el médico", salud, Prioridad.Media,
            EstadoRecordatorio.Pendiente, ubicacion = "Clínica Central"),
        Recordatorio(5, "Responder correos", trabajo, Prioridad.Baja,
            EstadoRecordatorio.Completado),
        Recordatorio(6, "Ir al gimnasio", salud, Prioridad.Baja,
            EstadoRecordatorio.Pendiente)
    )

    // Set: categorías sin repetir (Trabajo y Salud aparecen dos veces en la lista)
    val categorias: Set<Categoria> = recordatorios.map { it.categoria }.toSet()

    // Map: cada categoría asociada a un color
    val coloresPorCategoria: Map<Categoria, Color> = mapOf(
        trabajo to Color(0xFF1E88E5),
        personal to Color(0xFF8E24AA),
        estudio to Color(0xFFF4511E),
        salud to Color(0xFF43A047)
    )

    // Filtros por estado y por prioridad
    fun filtrarPorEstado(estado: EstadoRecordatorio): List<Recordatorio> =
        recordatorios.filter { it.estado == estado }

    fun filtrarPorPrioridad(prioridad: Prioridad): List<Recordatorio> =
        recordatorios.filter { it.prioridad == prioridad }
}