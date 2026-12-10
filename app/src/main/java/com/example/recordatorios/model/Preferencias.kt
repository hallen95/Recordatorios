package com.example.recordatorios.model

enum class TemaApp(val etiqueta: String) { SISTEMA("Según el sistema"), CLARO("Claro"), OSCURO("Oscuro") }

enum class OrdenRecordatorios(val etiqueta: String) {
    FECHA("Más recientes"), PRIORIDAD("Prioridad"), TITULO("Título (A-Z)")
}

/** Modelo propio de preferencias, independiente de las claves de DataStore. */
data class Preferencias(
    val tema: TemaApp = TemaApp.SISTEMA,
    val mostrarCompletados: Boolean = true,
    val orden: OrdenRecordatorios = OrdenRecordatorios.FECHA,
    // Información para documentar las pruebas:
    val clavesPredeterminadas: List<String> = emptyList(), // no existían: se usó el valor por defecto
    val valoresInvalidos: List<String> = emptyList()       // existían pero eran inválidos
)
