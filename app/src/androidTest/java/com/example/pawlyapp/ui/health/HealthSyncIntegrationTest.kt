package com.example.pawlyapp.ui.health

import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.health.homeHealth.data.HealthRepository
import com.example.pawlyapp.ui.health.homeHealth.data.HealthSyncRepository
import com.example.pawlyapp.ui.health.homeHealth.model.Deworming
import com.example.pawlyapp.ui.health.homeHealth.model.HealthDocument
import com.example.pawlyapp.ui.health.homeHealth.model.Vaccine
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class HealthSyncIntegrationTest {
    @Test
    fun downloadsAndRestoresMedicalRecordsWithTheirAttachments() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fixtureName = args.getString("healthAuthFixture")
        assumeTrue(context.packageName.endsWith(".healthqa") && fixtureName != null)
        require(checkNotNull(fixtureName).matches(Regex("health-auth-[a-f0-9-]{36}")))
        val fixture = File(context.noBackupFilesDir, fixtureName)
        val credentials = try {
            JsonParser.parseString(fixture.readText()).asJsonObject
        } finally {
            fixture.delete()
        }
        val auth = PawlyGraphQl.login(credentials.get("correo").asString, credentials.get("password").asString)
        try {
            val original = HealthRepository(context, "health-test-first-" + UUID.randomUUID())
            val first = HealthSyncRepository(context, original)
            val petIdForTest = credentials.get("healthPetId")?.asString
            val pet = first.pets(auth).single {
                if (petIdForTest != null) it.id == petIdForTest else it.nombre == "Control Dog ID QA"
            }
            val firstCopy = PawlyGraphQl.healthCopy(pet.id, auth.token, "HEAD").use { it.code == 204 }
            if (firstCopy) {
                val local = original.load()
                original.save(local.copy(pet = local.pet.copy(name = "Perfil QA")))
            }
            val initial = first.sync(auth, pet, original.load())
            val petId = initial.pet.id
            val vaccineId = UUID.randomUUID().toString()
            val documentId = UUID.randomUUID().toString()
            val dewormingId = UUID.randomUUID().toString()
            val signature = original.saveSignature(vaccineId, listOf(listOf(Offset(0.2f, 0.2f), Offset(0.7f, 0.65f))))
            val dewormingSignature = original.saveSignature(
                dewormingId, listOf(listOf(Offset(0.15f, 0.6f), Offset(0.9f, 0.1f)))
            )
            val fileName = "$documentId.document"
            val sample = File.createTempFile("health-qa", ".pdf", context.cacheDir)
            try {
                sample.writeText("%PDF-1.4\n% QA archivo de control\n%%EOF\n")
                original.installAttachment(fileName, sample)
            } finally {
                sample.delete()
            }
            val changed = initial.copy(
                pet = initial.pet.copy(name = "Ñoño QA"),
                vaccines = initial.vaccines + Vaccine(
                    vaccineId, petId, "Vacuna QA", "LOTE-QA", "2026-01-01", "2027-01-01",
                    "Ángela QA", "QA", "Observación de verificación", signature
                ),
                documents = initial.documents + HealthDocument(documentId, petId, "Cartilla QA", "application/pdf", fileName),
                dewormings = initial.dewormings + Deworming(
                    dewormingId, petId, "Producto QA", "2026-01-02", null, "Prueba",
                    veterinarian = "Veterinaria QA", license = "QA-123", signatureFile = dewormingSignature
                )
            )
            original.save(changed)
            assertEquals(changed, first.sync(auth, pet, changed))

            val fresh = HealthRepository(context, "health-test-fresh-" + UUID.randomUUID())
            val restored = HealthSyncRepository(context, fresh).sync(auth, pet, fresh.load())
            assertEquals(changed, restored)
            assertTrue(fresh.file(fileName).readBytes().contentEquals(original.file(fileName).readBytes()))
            assertTrue(fresh.file(signature).readBytes().contentEquals(original.file(signature).readBytes()))
            assertNotNull(restored.vaccines.last().signatureFile)
            assertEquals(dewormingSignature, restored.dewormings.last().signatureFile)
            assertTrue(fresh.file(dewormingSignature).readBytes().contentEquals(original.file(dewormingSignature).readBytes()))
            val unsigned = changed.copy(pet = changed.pet.copy(name = "Otra edición QA"))
            original.save(unsigned)
            assertEquals(unsigned, first.sync(auth, pet, unsigned))
            val editedElsewhere = restored.copy(pet = restored.pet.copy(name = "Edición local QA"))
            fresh.save(editedElsewhere)
            try {
                HealthSyncRepository(context, fresh).sync(auth, pet, editedElsewhere)
                throw AssertionError("Una copia modificada no debería sobrescribir la otra.")
            } catch (error: IllegalArgumentException) {
                assertTrue(error.message.orEmpty().contains("ambas copias"))
                assertEquals(editedElsewhere, fresh.load())
            }
        } finally {
            try {
                PawlyGraphQl.logout(auth.token)
            } catch (error: IOException) {
                throw AssertionError("La sesión de prueba no pudo revocarse.", error)
            }
        }
    }
}
