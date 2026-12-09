package com.example.pawlyapp.ui.breeds

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pawlyapp.ui.breeds.model.RazaPerro
import com.example.pawlyapp.ui.breeds.network.GistService
import com.example.pawlyapp.ui.breeds.network.BreedsCatalog
import com.example.pawlyapp.ui.breeds.network.BreedPhotos
import com.example.pawlyapp.ui.breeds.view.BreedsView
import com.example.pawlyapp.ui.breeds.viewmodel.BreedsViewModel
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import java.io.File
import coil.decode.DataSource
import coil.imageLoader
import coil.request.SuccessResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BreedsFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun filtersOpenDetailWithMissingImageAndReturnToResultsInDarkMode() {
        verifyCatalogFlow(darkTheme = true)
    }

    @Test
    fun filtersOpenDetailWithMissingImageAndReturnToResultsInLightMode() {
        verifyCatalogFlow(darkTheme = false)
    }

    @Test
    fun bundledCatalogContainsFiftyCompleteBreedsAndCachesAValidFallback() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val catalog = BreedsCatalog(context.assets).load()
        assertEquals(50, catalog.size)
        assertEquals(50, catalog.map { it.id }.distinct().size)
        assertEquals(50, catalog.map { it.nombre }.distinct().size)
        assertTrue(catalog.any { it.nombre == "Chihuahua" })
        assertTrue(catalog.any { it.nombre == "Xoloitzcuintle" })
        catalog.forEach { breed ->
            assertTrue(
                listOf(
                    breed.pesoKg, breed.alturaCm, breed.esperanzaVidaAnos, breed.personalidad,
                    breed.historia, breed.recomendaciones, breed.nivelActividad
                ).all { !it.isNullOrBlank() }
            )
            assertEquals(3, breed.datosCuriosos.orEmpty().filter(String::isNotBlank).size)
            assertTrue(breed.fuentes.orEmpty().size >= 2)
            assertNotNull(breed.creditoImagen)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(checkNotNull(breed.imagenLocal)).use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            assertTrue("Foto offline de ${breed.nombre}", bounds.outWidth > 0 && bounds.outHeight > 0)
        }
        val boxer = catalog.single { it.nombre == "Bóxer" }.copy(
            imagenUrl = "file:///nonexistent/boxer.jpg",
            imagenRespaldo = null
        )
        val backup = checkNotNull(BreedPhotos.load(context, boxer))
        assertTrue(backup.url.startsWith("file:///android_asset/"))
        val cached = context.imageLoader.execute(BreedPhotos.request(context, backup)) as SuccessResult
        assertEquals(DataSource.MEMORY_CACHE, cached.dataSource)
    }

    private fun verifyCatalogFlow(darkTheme: Boolean) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val validImage = File.createTempFile("breeds-qa-", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        validImage.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        try {
            verifyCatalogFlow(darkTheme, Uri.fromFile(validImage).toString())
        } finally {
            validImage.delete()
        }
    }

    private fun verifyCatalogFlow(darkTheme: Boolean, validImage: String) {
        val akita = RazaPerro(
            id = 17,
            nombre = "Akita Inu",
            origen = "Japón",
            tamano = "Grande",
            temperamento = "Leal",
            nivelCuidado = "Alto",
            descripcion = "Descripción del catálogo",
            recomendaciones = "Paseos diarios",
            imagenUrl = "file:///nonexistent/akita.jpg",
            pesoKg = "30–45"
        )
        val chihuahua = akita.copy(
            id = 5,
            nombre = "Chihuahua",
            origen = "México",
            tamano = "Pequeño",
            nivelCuidado = "Bajo",
            imagenUrl = validImage
        )
        val service = object : GistService {
            override suspend fun getBreeds(): List<RazaPerro> = listOf(akita, chihuahua)
        }
        val model = compose.runOnIdle { BreedsViewModel(service) }
        compose.setContent { PawlyAppTheme(darkTheme = darkTheme) { BreedsView(viewModel = model) } }

        waitForText("Explora razas")
        waitForText("Raza del día")
        compose.onNode(hasText("Raza del día") and hasText("Chihuahua")).assertIsDisplayed()
        compose.onNode(hasText("Grande") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
            .performClick()
        compose.onNodeWithText("Cuidados").performClick()
        compose.onNodeWithText("Alto").performClick()
        compose.onNodeWithText("1 raza").assertIsDisplayed()
        waitForText("Foto no disponible")
        compose.onNodeWithText("Akita Inu").performClick()

        val detail = compose.onNode(hasScrollAction())
        detail.performScrollToNode(hasText("Origen · Japón"))
        compose.onNodeWithText("Origen · Japón").assertIsDisplayed()
        detail.performScrollToNode(hasText("30–45 kg"))
        compose.onNodeWithText("30–45 kg").assertIsDisplayed()
        detail.performScrollToNode(hasText("¿Sabías que...?"))
        compose.onNodeWithText("¿Sabías que...?").assertIsDisplayed()
        compose.onNodeWithText("Volver a razas").performClick()
        compose.onNodeWithText("Resultados").assertIsDisplayed()

        val search = compose.onNode(hasSetTextAction() and hasText("Buscar razas"))
        search.performTextInput("desconocida")
        search.performImeAction()
        waitForText("Limpiar filtros")
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            runCatching { compose.onNodeWithText(text).isDisplayed() }.getOrDefault(false)
        }
    }
}
