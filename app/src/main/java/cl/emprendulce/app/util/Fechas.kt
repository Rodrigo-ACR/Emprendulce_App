package cl.emprendulce.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Fechas y horas en español de Chile, siempre en la hora de Santiago (aunque el teléfono esté en otra zona). */
object Fechas {
    private val chile = ZoneId.of("America/Santiago")
    private val es = Locale.forLanguageTag("es-CL")
    private val formatoHora = DateTimeFormatter.ofPattern("HH:mm", es)

    /** "Viernes 25 de diciembre" para el saludo de Inicio. */
    fun hoyLargo(ahora: ZonedDateTime = ZonedDateTime.now(chile)): String {
        val dia = ahora.dayOfWeek.getDisplayName(TextStyle.FULL, es).replaceFirstChar { it.titlecase(es) }
        val mes = ahora.month.getDisplayName(TextStyle.FULL, es)
        return "$dia ${ahora.dayOfMonth} de $mes"
    }

    /** "14:30" */
    fun hora(instante: Instant): String = formatoHora.format(instante.atZone(chile))

    /** "Hoy 11:00", "Mañana 09:30" o "Sáb 27, 11:00". */
    fun diaYHora(instante: Instant, hoy: LocalDate = LocalDate.now(chile)): String {
        val fecha = instante.atZone(chile)
        val dia = when (fecha.toLocalDate()) {
            hoy -> "Hoy"
            hoy.plusDays(1) -> "Mañana"
            else -> fecha.dayOfWeek.getDisplayName(TextStyle.SHORT, es).trimEnd('.').replaceFirstChar { it.titlecase(es) } + " ${fecha.dayOfMonth},"
        }
        return "$dia ${formatoHora.format(fecha)}"
    }

    /** Inicial del día de la semana para el gráfico ("2026-12-25" -> "V"). Si el texto no es una fecha, queda vacío. */
    fun inicialDia(fechaIso: String): String = runCatching {
        LocalDate.parse(fechaIso).dayOfWeek.getDisplayName(TextStyle.NARROW, es).uppercase(es)
    }.getOrDefault("")
}
