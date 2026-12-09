package com.example.pawlyapp.ui.mascotas

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.auth.network.PawlyAccount
import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.auth.network.PawlySession
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MascotasFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun entraActualizaYSeparaUnErrorDeUnaListaVacia() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val requests = AtomicInteger()
        val breedsRequests = AtomicInteger()
        val refresh = CompletableDeferred<List<PawlyPet>>()
        val session = PawlySession("token-prueba-local", PawlyAccount("id", "Prueba", "test@example.test"))
        // Se inyectan respuestas de prueba para provocar fallos reproducibles sin enviar tráfico a producción.
        val model = MascotasViewModel(
            app,
            { session },
            {
                when (requests.incrementAndGet()) {
                    1 -> listOf(PawlyPet("1", "Mascota original"), PawlyPet("1", "Mascota original"))
                    2 -> refresh.await()
                    3 -> throw IOException()
                    else -> emptyList()
                }
            },
            {
                breedsRequests.incrementAndGet()
                throw IOException()
            }
        )
        compose.setContent { PawlyAppTheme { MascotasView({}, model) } }
        compose.onNodeWithText("Mascota original").assertIsDisplayed()
        compose.onNodeWithText("No se pudieron cargar las razas para el registro.").assertIsDisplayed()
        compose.onNodeWithText("Actualizar lista").performClick()
        compose.onNodeWithText("Cargando mascotas…").assertIsDisplayed()
        refresh.complete(listOf(PawlyPet("1", "Mascota editada")))
        compose.onNodeWithText("Mascota editada").assertIsDisplayed()
        compose.onNodeWithText("Mascota original").assertDoesNotExist()
        compose.onNodeWithText("Actualizar lista").performClick()
        compose.onNodeWithText("No se pudo actualizar la lista.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Todavía no hay mascotas registradas en la lista.").assertDoesNotExist()
        compose.onNodeWithText("Actualizar lista").performClick()
        compose.onNodeWithText("Todavía no hay mascotas registradas en la lista.").assertIsDisplayed()
        assertEquals(4, requests.get())
        assertEquals(1, breedsRequests.get())
    }
}
