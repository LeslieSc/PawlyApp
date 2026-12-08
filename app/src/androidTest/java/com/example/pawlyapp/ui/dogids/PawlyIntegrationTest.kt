package com.example.pawlyapp.ui.dogids

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtravios
import com.example.pawlyapp.ui.dogids.alertas.AlertasExtraviosJob
import com.example.pawlyapp.ui.dogids.homeDogids.data.DogIdRepository
import com.example.pawlyapp.ui.mascotas.DatosMascota
import com.example.pawlyapp.ui.mascotas.MascotasViewModel
import com.google.gson.JsonParser
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PawlyIntegrationTest {
    @Test
    fun registraMascotaYEntregaUnaAlertaConsentidaEnAndroid() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as Application
        val fixtureName = InstrumentationRegistry.getArguments().getString("integrationAuthFixture")
        assumeTrue(app.packageName.endsWith(".healthqa") && fixtureName != null)
        require(checkNotNull(fixtureName).matches(Regex("pawly-integration-[a-f0-9-]{36}")))
        val file = File(app.noBackupFilesDir, fixtureName)
        val fixture = try {
            JsonParser.parseString(file.readText()).asJsonObject
        } finally {
            file.delete()
        }
        val ownerCredentials = fixture.getAsJsonObject("owner")
        val recipientCredentials = fixture.getAsJsonObject("recipient")
        val owner = PawlyGraphQl.login(ownerCredentials.get("correo").asString, ownerCredentials.get("password").asString)
        try {
            val recipient = PawlyGraphQl.login(recipientCredentials.get("correo").asString, recipientCredentials.get("password").asString)
            val preferences = SessionPreferences(app)
            try {
                preferences.savePawlySession(recipient)
                val mascotas = withContext(Dispatchers.Main) { MascotasViewModel(app) }
                val initial = withTimeout(30_000) { mascotas.state.first { !it.loading } }
                val raza = checkNotNull(initial.razas.firstOrNull(), { initial.error.orEmpty() })
                val name = "Pawly Android QA " + UUID.randomUUID().toString().take(8)
                withContext(Dispatchers.Main) {
                    mascotas.registrar(DatosMascota(name, raza.id, "HEMBRA", "2024-01-12", "8,6", "MEDIANO"))
                }
                val saved = withTimeout(30_000) { mascotas.state.first { !it.guardando } }
                assertEquals(saved.error, 1, saved.registrado)
                assertTrue(DogIdRepository().list(recipient.token).any { it.nombre == name })

                val id = fixture.get("dogId").asString
                val publicId = fixture.get("publicId").asString
                val settings = mapOf(
                    "publicado" to true, "mostrarFoto" to false, "permitirLlamada" to false,
                    "permitirWhatsApp" to true, "telefono" to "+525500000001"
                )
                suspend fun configure(lost: Boolean) {
                    PawlyGraphQl.request(
                        "mutation(\$id: ID!, \$input: ConfigurarDogIdInput!) { configurarDogId(perroId: \$id, input: \$input) { publicId } }",
                        "configurarDogId", com.google.gson.JsonObject::class.java, owner.token,
                        mapOf("id" to id, "input" to settings + ("extraviado" to lost))
                    )
                }
                configure(false)
                AlertasExtravios.consentimiento(recipient, true)
                configure(true)
                val alerta = AlertasExtravios.cargar(recipient).alertas.single { it.publicId == publicId }
                if (Build.VERSION.SDK_INT >= 33) {
                    instrumentation.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
                }
                AlertasExtraviosJob.programar(app)
                instrumentation.uiAutomation.executeShellCommand("cmd jobscheduler run -f " + app.packageName + " 708")
                    .use { descriptor ->
                        val output = android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor)
                            .bufferedReader().readText()
                        assertTrue(output, output.contains("Running job"))
                    }
                val manager = app.getSystemService(NotificationManager::class.java)
                withTimeout(25_000) {
                    while (manager.activeNotifications.none { it.tag == alerta.id }) delay(250)
                }
                assertEquals(1, manager.activeNotifications.count { it.tag == alerta.id })
            } finally {
                AlertasExtraviosJob.cancelar(app)
                preferences.clearSession()
                try { AlertasExtravios.consentimiento(recipient, false) }
                finally { PawlyGraphQl.logout(recipient.token) }
            }
        } finally {
            PawlyGraphQl.logout(owner.token)
        }
    }
}
