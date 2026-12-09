package com.example.pawlyapp.ui.home.model

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Comprueba las reglas del panel sin usar datos de demostración en la aplicación. */
class HomeActivityTest {
    private val zone = ZoneId.of("America/Mexico_City")
    private val today = LocalDate.of(2026, 12, 8)

    @Test
    fun acumulaSoloSieteDiasSinRepetirIdYCuentaLosPaseosEnCero() {
        val walks = listOf(
            walk(1, "02/12/2026", 300),
            walk(2, "05/12/2026", 500),
            walk(3, "05/12/2026", 200),
            walk(3, "05/12/2026", 200),
            walk(4, "08/12/2026", 0),
            walk(5, "01/12/2026", 999),
            walk(6, "09/12/2026", 999),
            walk(7, "31/11/2026", 999)
        )
        val activity = weeklyActivity(walks, today, zone)
        assertEquals(today.minusDays(6), activity.days.first().date)
        assertEquals(today, activity.days.last().date)
        assertEquals(listOf(300L, 0L, 0L, 700L, 0L, 0L, 0L), activity.days.map(DailySteps::steps))
        assertEquals(1000L, activity.totalSteps)
        assertEquals(4, activity.walkCount)
    }

    @Test
    fun convierteInstantesALaZonaLocalYConservaOrdenDeGuardadoSinHora() {
        val walks = listOf(
            walk(10, "08/12/2026", 15),
            walk(11, "08/12/2026", 10),
            walk(12, "2026-12-09T01:00:00Z", 60),
            walk(13, "2026-12-08T03:00:00Z", 30)
        )
        assertEquals(listOf(12, 10, 11, 13), orderedWalks(walks, zone).map(Walk::id))
        assertEquals(listOf(30L, 85L), weeklyActivity(walks, today, zone).days.takeLast(2).map(DailySteps::steps))
        assertNull(walkLocalTime(walks.first().date, zone))
    }

    @Test
    fun historialVacioConservaTodasLasBarrasEnCero() {
        val activity = weeklyActivity(emptyList(), today, zone)
        assertEquals(List(7) { 0L }, activity.days.map(DailySteps::steps))
        assertEquals(0L, activity.totalSteps)
        assertEquals(0, activity.walkCount)
    }

    @Test
    fun soloUsaLaFotoDelIdentificadorVinculado() {
        val walk = walk(1, "08/12/2026", 20)
        val photos = mapOf("A" to "https://example.test/a", "B" to "https://example.test/b")
        assertNull(walkPhoto(walk, photos))
        assertNull(walkPhoto(walk.copy(petId = "C"), photos))
        assertEquals(photos["B"], walkPhoto(walk.copy(petId = "B"), photos))
    }

    @Test
    fun seleccionaUnConsejoEstablePorDiaYRecorreElCatalogo() {
        val tips = List(60) { DailyCareTip(it, "Consejo $it", "Descripción", "Categoría", "https://example.test") }
        val selected = dailyCareTip(tips, today)
        assertEquals(selected, dailyCareTip(tips, today))
        assertEquals(selected, dailyCareTip(tips, today.plusDays(60)))
        assertEquals(60, List(60) { dailyCareTip(tips, today.plusDays(it.toLong())) }.distinct().size)
        assertNull(dailyCareTip(emptyList(), today))
    }

    private fun walk(id: Int, date: String, steps: Int) =
        Walk(id, "Mi mascota", date, steps, 1, "1 min", 0.0, "")
}
