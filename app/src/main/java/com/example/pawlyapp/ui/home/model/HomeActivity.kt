package com.example.pawlyapp.ui.home.model

import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Pasos acumulados en la fecha local que se usa como etiqueta de una barra. */
internal data class DailySteps(val date: LocalDate, val steps: Long)

/** Resumen de hoy y los seis días anteriores. Los totales incluyen solo el historial de Tracker. */
internal data class WeeklyActivity(val days: List<DailySteps>, val walkCount: Int) {
    val totalSteps: Long get() = days.sumOf(DailySteps::steps)
}

private val trackerDateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu")
    .withResolverStyle(ResolverStyle.STRICT)

/** Tracker conserva una fecha local. Cuando hay una marca con hora, se convierte a la zona actual. */
internal fun walkLocalDate(value: String, zone: ZoneId): LocalDate? =
    walkLocalTime(value, zone)?.toLocalDate()
        ?: runCatching { LocalDate.parse(value, trackerDateFormat) }.getOrNull()
        ?: runCatching { LocalDate.parse(value) }.getOrNull()

/** Solo devuelve una hora cuando el registro contiene una marca de tiempo completa. */
internal fun walkLocalTime(value: String, zone: ZoneId) =
    runCatching { OffsetDateTime.parse(value).atZoneSameInstant(zone) }.getOrNull()

/** El ID evita repetir un paseo y el orden del almacén desempata fechas sin hora. */
internal fun orderedWalks(walks: List<Walk>, zone: ZoneId): List<Walk> =
    walks.distinctBy(Walk::id).sortedWith(
        compareByDescending<Walk> { walkLocalDate(it.date, zone) }
            .thenByDescending { walkLocalTime(it.date, zone)?.toInstant() }
    )

/** La foto del dueño solo corresponde a un paseo cuando coincide el ID guardado. */
internal fun walkPhoto(walk: Walk, photosById: Map<String, String?>): String? =
    walk.petId?.let(photosById::get)

/** Acumula todos los paseos del intervalo inclusive y deja en cero los días vacíos. */
internal fun weeklyActivity(walks: List<Walk>, today: LocalDate, zone: ZoneId): WeeklyActivity {
    val start = today.minusDays(6)
    val steps = LongArray(7)
    var count = 0
    walks.distinctBy(Walk::id).forEach { walk ->
        val date = walkLocalDate(walk.date, zone) ?: return@forEach
        if (date < start || date > today) return@forEach
        val dayIndex = (date.toEpochDay() - start.toEpochDay()).toInt()
        steps[dayIndex] += walk.steps.coerceAtLeast(0).toLong()
        // Los paseos con cero pasos también son registros guardados y cuentan en el total.
        count++
    }
    return WeeklyActivity(
        days = steps.mapIndexed { index, value -> DailySteps(start.plusDays(index.toLong()), value) },
        walkCount = count
    )
}

/** La fecha local fija el índice para que el consejo se mantenga al volver a abrir la app. */
internal fun dailyCareTip(tips: List<DailyCareTip>, date: LocalDate): DailyCareTip? {
    if (tips.isEmpty()) return null
    return tips[Math.floorMod(date.toEpochDay(), tips.size.toLong()).toInt()]
}
