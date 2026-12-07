package com.example.pawlyapp.ui.dogids

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.dogids.homeDogids.data.DogIdRepository
import com.example.pawlyapp.ui.dogids.homeDogids.data.DogIdQrImage
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPublicLink
import com.google.gson.JsonParser
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class DogIdLiveApiTest {
    @Test
    fun scannedQrOpensThePublishedPetWithoutASession() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        val publicId = args.getString("pawlyPublicId")
        assumeNotNull(publicId)
        val id = checkNotNull(publicId)
        val fixtureName = checkNotNull(args.getString("pawlyAuthFixture"))
        require(fixtureName.matches(Regex("f07-auth-[0-9a-f-]{36}")))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fixture = File(context.noBackupFilesDir, fixtureName)
        val credentials = try {
            JsonParser.parseString(fixture.readText()).asJsonObject
        } finally {
            fixture.delete()
        }
        val auth = PawlyGraphQl.login(credentials.get("correo").asString, credentials.get("password").asString)
        try {
            val pet = DogIdRepository().list(auth.token).single { it.publicId == id }
            assertTrue(pet.publicado && pet.extraviado && pet.permitirWhatsApp && !pet.permitirLlamada)
        } finally {
            PawlyGraphQl.logout(auth.token)
        }

        // Scan after logout and request the page without an Authorization header.
        val url = checkNotNull(PawlyGraphQl.localPublicPreview(id))
        val link = checkNotNull(DogIdPublicLink.localPreview(url))
        val image = DogIdQrImage.render(link)
        val decoded = try {
            val width = image.width
            val height = image.height
            val pixels = IntArray(width * height)
            image.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
        } finally {
            image.recycle()
        }
        assertEquals(url, decoded)
        OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build()
            .newCall(Request.Builder().url(decoded).build()).execute().use { response ->
                assertEquals(200, response.code)
                assertEquals("no-store", response.header("Cache-Control"))
                val html = checkNotNull(response.body).string()
                assertTrue(html.contains("Mascota extraviada"))
                assertTrue(html.contains("WhatsApp"))
                assertTrue(!html.contains("href=\"tel:"))
            }
    }
}
