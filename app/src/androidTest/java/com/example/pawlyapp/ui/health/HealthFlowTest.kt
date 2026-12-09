package com.example.pawlyapp.ui.health

import android.app.Application
import android.content.ContentValues
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.provider.MediaStore
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.health.homeHealth.data.HealthRepository
import com.example.pawlyapp.ui.health.homeHealth.model.AgeUnit
import com.example.pawlyapp.ui.health.homeHealth.model.Deworming
import com.example.pawlyapp.ui.health.homeHealth.model.Vaccine
import com.example.pawlyapp.ui.health.homeHealth.model.WeightUnit
import com.example.pawlyapp.ui.health.homeHealth.view.DocumentPreview
import com.example.pawlyapp.ui.health.homeHealth.view.HomeHealthView
import com.example.pawlyapp.ui.health.homeHealth.view.SignatureDialog
import com.example.pawlyapp.ui.health.homeHealth.viewmodel.HomeHealthViewModel
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class HealthFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun profileSavesUnitsAndSpanishTextEnteredInCompose() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val account = "health-test-${UUID.randomUUID()}"
        val repository = HealthRepository(app, account)
        val model = compose.runOnIdle { HomeHealthViewModel(app, repository) }
        compose.setContent { PawlyAppTheme { HomeHealthView(model) } }
        compose.waitUntil(timeoutMillis = 10_000) { model.uiState.value.data != null }
        compose.onNodeWithText("Editar perfil").performClick()
        compose.onNodeWithText("Años").assertIsSelected()
        compose.onNodeWithText("kg").assertIsSelected()
        compose.onNode(hasSetTextAction() and hasText("Nombre")).performTextReplacement("Ñandú")
        compose.onNode(hasSetTextAction() and hasText("Raza")).performTextReplacement("Pequeño León")
        compose.onNode(hasSetTextAction() and hasText("Edad")).performScrollTo().performTextReplacement("8")
        compose.onNodeWithText("Meses").performScrollTo().performClick().assertIsSelected()
        compose.onNode(hasSetTextAction() and hasText("Peso")).performScrollTo().performTextReplacement("12,5")
        compose.onNodeWithText("lb").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithText("Guardar").performClick()
        compose.waitUntil(timeoutMillis = 10_000) { model.uiState.value.data?.pet?.name == "Ñandú" }

        val saved = HealthRepository(app, account).load().pet
        assertEquals("Ñandú", saved.name)
        assertEquals("Pequeño León", saved.breed)
        assertEquals(AgeUnit.MONTHS, saved.ageUnit)
        assertEquals(WeightUnit.LB, saved.weightUnit)
        compose.onNodeWithText("Edad: 8 meses").assertIsDisplayed()
        compose.onNodeWithText("Peso: 12,5 lb").assertIsDisplayed()
    }

    @Test
    fun scheduledVaccineAcceptsNoSignatureAndAppliedVaccineRequiresOne() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val account = "health-test-${UUID.randomUUID()}"
        val repository = HealthRepository(app, account)
        val model = compose.runOnIdle { HomeHealthViewModel(app, repository) }
        compose.setContent { PawlyAppTheme { HomeHealthView(model) } }
        compose.waitUntil(timeoutMillis = 5_000) { model.uiState.value.data != null }
        compose.onNodeWithText("Salud").assertIsDisplayed()
        compose.onNodeWithText("Todavía no hay documentos.").assertIsDisplayed()

        val date = LocalDate.now()
        val scheduled = Vaccine(
            id = "", petId = "", name = "Rabia", lot = "", appliedOn = null,
            nextDoseOn = date.toString(), veterinarian = "", license = "", notes = "",
            signatureFile = null
        )
        compose.runOnIdle { model.saveVaccine(scheduled, emptyList()) {} }
        compose.waitUntil(timeoutMillis = 5_000) {
            model.uiState.value.data?.vaccines?.size == 1
        }
        val stored = model.uiState.value.data!!.vaccines.single()
        assertNull(stored.signatureFile)
        val applied = stored.copy(
            lot = "L-20", appliedOn = date.toString(), nextDoseOn = date.plusYears(1).toString(),
            veterinarian = "Iñaki Muñoz", license = "1234", notes = "Revisión: á, é, í, ó, ú, ñ y Ñ"
        )
        val accepted = mutableStateOf(false)
        compose.runOnIdle { model.saveVaccine(applied, emptyList()) { accepted.value = true } }
        compose.waitUntil(timeoutMillis = 5_000) { !model.uiState.value.busy }
        assertFalse(accepted.value)
        assertNull(repository.load().vaccines.single().appliedOn)

        val strokes = listOf(listOf(Offset(.2f, .3f), Offset(.8f, .7f)))
        compose.runOnIdle { model.saveVaccine(applied, strokes) { accepted.value = true } }
        compose.waitUntil(timeoutMillis = 5_000) { accepted.value }
        val reopened = HealthRepository(app, account).load()
        val record = reopened.vaccines.single()
        assertEquals(stored.id, record.id)
        assertEquals(reopened.pet.id, record.petId)
        assertEquals(applied.veterinarian, record.veterinarian)
        assertEquals(applied.license, record.license)
        assertEquals(applied.notes, record.notes)
        assertNotNull(record.signatureFile)
        assertTrue(repository.file(checkNotNull(record.signatureFile)).length() > 0)
        assertTrue(HealthRepository(app, "$account-other").load().vaccines.isEmpty())
    }

    @Test
    fun signedDewormingStoresItsOwnImageAndOpensItFromHistory() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val repository = HealthRepository(app, "health-test-${UUID.randomUUID()}")
        val model = compose.runOnIdle { HomeHealthViewModel(app, repository) }
        compose.setContent { PawlyAppTheme { HomeHealthView(model) } }
        compose.waitUntil(timeoutMillis = 10_000) { model.uiState.value.data != null }

        val record = Deworming(
            "", "", "Producto QA", LocalDate.now().toString(), null, "",
            veterinarian = "Iñaki Muñoz", license = "1234"
        )
        compose.runOnIdle { model.saveDeworming(record, emptyList()) {} }
        compose.waitUntil(timeoutMillis = 10_000) { !model.uiState.value.busy }
        assertTrue(repository.load().dewormings.isEmpty())

        val strokes = listOf(listOf(Offset(.2f, .3f), Offset(.8f, .7f)))
        compose.runOnIdle { model.saveDeworming(record, strokes) {} }
        compose.waitUntil(timeoutMillis = 10_000) { model.uiState.value.data?.dewormings?.size == 1 }
        val data = repository.load()
        val saved = data.dewormings.single()
        assertEquals(data.pet.id, saved.petId)
        assertEquals(record.veterinarian, saved.veterinarian)
        assertEquals(record.license, saved.license)
        assertEquals("${saved.id}.png", saved.signatureFile)
        assertTrue(repository.file(checkNotNull(saved.signatureFile)).length() > 0)

        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Ver historial médico"))
        compose.onNodeWithText("Ver historial médico").performClick()
        compose.onNodeWithText("Ver firma manuscrita").performClick()
        compose.onNodeWithText("Firma manuscrita · Producto QA").assertIsDisplayed()
    }

    /** La captura del tutor sobrevive a otra instancia y no cambia los registros veterinarios. */
    @Test
    fun tutorSignaturePersistsPrivatelyAndKeepsVeterinarySignature() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val account = "health-test-" + UUID.randomUUID()
        val repository = HealthRepository(app, account)
        val medicalStrokes = listOf(listOf(Offset(.2f, .3f), Offset(.8f, .7f)))
        val veterinaryName = repository.saveSignature(UUID.randomUUID().toString(), medicalStrokes)
        val veterinaryImage = repository.file(veterinaryName).readBytes()
        val initial = repository.load()
        val saved = initial.copy(dewormings = listOf(
            Deworming(UUID.randomUUID().toString(), initial.pet.id, "Control", LocalDate.now().toString(),
                null, "", veterinarian = "Veterinario", license = "1234", signatureFile = veterinaryName)
        ))
        repository.save(saved)
        val model = compose.runOnIdle { HomeHealthViewModel(app, repository) }
        compose.setContent { PawlyAppTheme { HomeHealthView(model) } }
        compose.waitUntil(timeoutMillis = 10_000) { model.uiState.value.data != null }

        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Registrar firma del tutor"))
        compose.onNodeWithText("Registrar firma del tutor").performClick()
        compose.onNodeWithText("Guardar firma").performClick()
        compose.onNodeWithText("Dibuja la firma antes de guardarla.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Área de firma manuscrita")
            .performTouchInput { swipe(topLeft + Offset(20f, 30f), center) }
        compose.onNodeWithText("Guardar firma").performClick()
        compose.waitUntil(timeoutMillis = 10_000) { model.uiState.value.tutorSignature != null }
        val reopened = HealthRepository(app, account)
        val tutorImage = checkNotNull(reopened.tutorSignatureFile()).readBytes()
        assertTrue(tutorImage.isNotEmpty() && !tutorImage.contentEquals(veterinaryImage))
        assertTrue(veterinaryImage.contentEquals(reopened.file(veterinaryName).readBytes()))
        assertEquals(saved, reopened.load())
        assertNull(HealthRepository(app, "health-test-" + UUID.randomUUID()).tutorSignatureFile())

        compose.onNodeWithText("Ver firma del tutor").performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            runCatching { compose.onNodeWithContentDescription("Firma del tutor").assertIsDisplayed() }.isSuccess
        }
    }

    @Test
    fun signatureCanvasRejectsEmptyAfterClearAndSavesDrawnStroke() {
        val saved = mutableStateOf<List<List<Offset>>>(emptyList())
        val open = mutableStateOf(true)
        compose.setContent {
            PawlyAppTheme {
                if (open.value) {
                    SignatureDialog(emptyList(), onDismiss = { open.value = false }, onSave = { saved.value = it })
                } else {
                    TextButton(onClick = { open.value = true }) { Text("Reabrir firma") }
                }
            }
        }
        val canvas = compose.onNodeWithContentDescription("Área de firma manuscrita")
        compose.onNodeWithText("Guardar firma").performClick()
        compose.onNodeWithText("Dibuja la firma antes de guardarla.").assertIsDisplayed()
        canvas.performTouchInput { swipe(topLeft + Offset(20f, 30f), center) }
        compose.onNodeWithText("Cancelar").performClick()
        canvas.assertDoesNotExist()
        assertTrue(saved.value.isEmpty())
        compose.onNodeWithText("Reabrir firma").performClick()
        canvas.performTouchInput { swipe(topLeft + Offset(20f, 30f), center) }
        compose.onNodeWithText("Limpiar").performClick()
        compose.onNodeWithText("Guardar firma").performClick()
        compose.onNodeWithText("Dibuja la firma antes de guardarla.").assertIsDisplayed()
        canvas.performTouchInput { swipe(topLeft + Offset(20f, 30f), center) }
        compose.onNodeWithText("Guardar firma").performClick()
        assertTrue(saved.value.single().size > 1)
    }

    @Test
    fun importedPdfStillOpensAfterTheSourceIsDeleted() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val account = "health-test-${UUID.randomUUID()}"
        val repository = HealthRepository(app, account)
        val resolver = app.contentResolver
        val source = checkNotNull(resolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$account.pdf")
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            }
        ))
        val imported = try {
            val pdf = PdfDocument()
            try {
                for (number in 1..2) {
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(200, 300, number).create())
                    pdf.finishPage(page)
                }
                checkNotNull(resolver.openOutputStream(source)).use { pdf.writeTo(it) }
                repository.importDocument(source, repository.load().pet.id)
            } finally {
                pdf.close()
            }
        } finally {
            resolver.delete(source, null, null)
        }
        compose.setContent {
            PawlyAppTheme {
                DocumentPreview(imported.name, repository.file(imported.fileName), isPdf = true) {}
            }
        }
        // El emulador puede tardar en iniciar el lector de PDF la primera vez.
        val first = compose.onNodeWithText("Página 1 de 2")
        compose.waitUntil(timeoutMillis = 25_000) { runCatching { first.assertIsDisplayed() }.isSuccess }
        compose.onNodeWithText("Siguiente").performClick()
        val second = compose.onNodeWithText("Página 2 de 2")
        compose.waitUntil(timeoutMillis = 25_000) { runCatching { second.assertIsDisplayed() }.isSuccess }
    }
}
