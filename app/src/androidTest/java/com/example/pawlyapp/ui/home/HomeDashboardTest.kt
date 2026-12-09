package com.example.pawlyapp.ui.home

import android.app.Application
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.model.UserDto
import com.example.pawlyapp.ui.home.model.DailyCareTip
import com.example.pawlyapp.ui.home.model.PetsHomeUiState
import com.example.pawlyapp.ui.home.model.Walk
import com.example.pawlyapp.ui.home.model.weeklyActivity
import com.example.pawlyapp.ui.home.view.HomeDashboard
import com.example.pawlyapp.ui.home.view.formatHomeNumber
import com.example.pawlyapp.ui.navigation.AppNavigation
import com.example.pawlyapp.ui.onboarding.data.OnboardingPreferences
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import com.example.pawlyapp.ui.theme.PawlyDarkPrimary
import com.example.pawlyapp.ui.theme.PawlyPurple
import com.example.pawlyapp.ui.theme.PawlyWhite
import com.example.pawlyapp.ui.tracker.service.WalkSessionState
import com.example.pawlyapp.ui.tracker.storage.WalkStorage
import com.google.gson.Gson
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Recorre Inicio en ambos temas y verifica las actualizaciones con el paquete QA aislado. */
@RunWith(AndroidJUnit4::class)
class HomeDashboardTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun carruselHistorialYConsejoEnModoClaro() {
        val today = LocalDate.now()
        val walks = List(3) { i ->
            Walk(
                id = i + 1, petName = "Mascota de prueba ${i + 1}", date = today.minusDays(i.toLong()).toString(),
                steps = (i + 1) * 100, durationMin = 2, durationText = "2 min", distanceKm = 0.0, image = ""
            )
        }
        val tip = DailyCareTip(1, "Cuida su hidratación", "Ofrece agua limpia.", "Alimentación e hidratación", "https://example.test")
        val state = PetsHomeUiState(
            ownerName = "Persona QA",
            walks = walks,
            activity = weeklyActivity(walks, today, ZoneId.systemDefault()),
            tip = tip
        )
        compose.setContent {
            PawlyAppTheme { HomeDashboard(state, {}, {}, Modifier.width(300.dp)) }
        }

        waitForText("Hola, Persona QA")
        assertHeading("Pawly", Color.Black)
        assertHeading("Actividad y consejos para tus mascotas", PawlyPurple)
        assertHeading("Actividad semanal", Color.Black)
        assertHeading("Pasos durante los últimos 7 días", PawlyPurple)
        val list = compose.onNodeWithTag("contenido-inicio")
        list.performScrollToNode(hasText("Paseos recientes"))
        list.performScrollToNode(hasText("Ver historial"))
        assertHeading("Paseos recientes", Color.Black)
        val carousel = compose.onNodeWithTag("carrusel-inicio")
        carousel.performScrollToIndex(1)
        compose.onNodeWithContentDescription("Paseo 2 de 3").assertIsDisplayed()
        compose.onNodeWithText("Mascota de prueba 2").assertIsDisplayed()
        compose.onNodeWithText("Ver historial").performClick()
        waitForText("Historial de paseos")
        compose.onNodeWithText("Mascota de prueba 1").assertIsDisplayed()
        compose.onNodeWithText("Mascota de prueba 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver a Inicio").performClick()
        list.performScrollToNode(hasText("Cuida su hidratación"))
        compose.onNodeWithText("Consejo del día").assertIsDisplayed()
        assertHeading("Consejo del día", Color.Black)
        assertHeading("Pequeños cuidados, grandes huellitas", PawlyPurple)
    }

    @Test
    fun estadoVacioEnModoOscuroSinBotonDuplicado() {
        compose.setContent {
            PawlyAppTheme(darkTheme = true) { HomeDashboard(PetsHomeUiState(), {}, {}, Modifier.width(280.dp)) }
        }
        waitForText("Actividad semanal")
        assertHeading("Pawly", PawlyWhite)
        assertHeading("Cada huellita cuenta", PawlyDarkPrimary)
        assertHeading("Actividad semanal", PawlyWhite)
        assertHeading("Pasos durante los últimos 7 días", PawlyDarkPrimary)
        compose.onNodeWithText("0 pasos").assertIsDisplayed()
        compose.onNodeWithTag("contenido-inicio").performScrollToNode(hasText("Tus próximas aventuras aparecerán aquí"))
        compose.onNodeWithText("Tus próximas aventuras aparecerán aquí").assertIsDisplayed()
        compose.onNodeWithText("Iniciar paseo", substring = true).assertDoesNotExist()
    }

    @Test
    fun finalizarPaseoActualizaInicioYNavegacionSinDuplicar() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        // La sesión y el paseo son de prueba y solo se guardan en la variante aislada.
        assumeTrue(app.packageName.endsWith(".healthqa"))
        val session = SessionPreferences(app)
        OnboardingPreferences(app).setOnboardingCompleted()
        session.saveSession("acceso-qa", "renovacion-qa", UserDto(7, "Persona QA", "qa@example.test"))
        val initial = WalkStorage.getSavedWalks(app)
        val now = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val before = weeklyActivity(initial, now, zone)
        try {
            compose.setContent { PawlyAppTheme { AppNavigation() } }
            waitForText("Hola, Persona QA")
            waitForText("${formatHomeNumber(before.totalSteps)} pasos")

            val finished = WalkSessionState(
                isFinished = true,
                elapsedSeconds = 19,
                steps = 317,
                trackingId = java.util.UUID.randomUUID().toString(),
                account = com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository.account(app),
                route = listOf(com.example.pawlyapp.ui.tracker.homeTracker.model.WalkPoint(28.6, -106.0))
            )
            WalkStorage.saveWalk(app, finished)
            WalkStorage.saveWalk(app, finished)
            waitForText("${formatHomeNumber(before.totalSteps + 317)} pasos")
            compose.onNodeWithText(formatHomeNumber(before.walkCount.toLong() + 1)).assertIsDisplayed()
            val day = now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-MX"))
            val todaySteps = before.days.last().steps + 317
            compose.onNodeWithContentDescription("Hoy, $day, $todaySteps pasos").assertIsDisplayed()
            val walks = WalkStorage.getSavedWalks(app)
            assertEquals(initial.size + 1, walks.size)
            assertNullPhotoAndPet(walks.first())

            compose.onNodeWithText("Explorar").performClick()
            waitForText("Explora razas")
            compose.onNodeWithText("Inicio").performClick()
            waitForText("${formatHomeNumber(before.totalSteps + 317)} pasos")
            assertEquals(walks, WalkStorage.getSavedWalks(app))
            assertTrue(WalkStorage.getSavedRoute(app, walks.first().id).isNotEmpty())
            session.saveSession("otro-acceso-qa", "otra-renovacion-qa", UserDto(8, "Otra persona QA", "otra@example.test"))
            assertTrue(WalkStorage.getSavedWalks(app).none { it.id == walks.first().id })
            assertTrue(WalkStorage.getSavedRoute(app, walks.first().id).isEmpty())
        } finally {
            session.clearSession()
        }
    }

    @Test
    fun consejoEmpaquetadoContieneSesentaEntradasYSusFuentes() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val tips = assets.open("consejos_inicio.json").bufferedReader(Charsets.UTF_8).use {
            Gson().fromJson(it, Array<DailyCareTip>::class.java)
        }
        assertEquals(60, tips.size)
        assertEquals(60, tips.map { it.id }.distinct().size)
        assertEquals(List(6) { 10 }, tips.groupingBy { it.category }.eachCount().values.toList())
        assertTrue(tips.all { it.description.isNotBlank() && it.source.startsWith("https://") })
    }

    private fun assertNullPhotoAndPet(walk: Walk) {
        assertEquals(1, walk.durationMin)
        assertEquals(0.0, walk.distanceKm, 0.0)
        assertTrue(walk.image.isBlank())
        assertEquals(null, walk.petId)
    }

    private fun waitForText(value: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            runCatching { compose.onNodeWithText(value).isDisplayed() }.getOrDefault(false)
        }
    }

    /** Comprueba el estilo renderizado y así respeta el modo elegido en la aplicación. */
    private fun assertHeading(text: String, color: Color) {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val style = layouts.single().layoutInput.style
        assertEquals(color, style.color)
        assertEquals(FontWeight.Bold, style.fontWeight)
    }
}
