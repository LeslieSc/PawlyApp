package com.example.pawlyapp.ui.dogids

import android.content.ContentValues
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.dogids.homeDogids.data.DogIdQrImage
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPublicLink
import com.example.pawlyapp.ui.dogids.homeDogids.view.DogIdQrCard
import com.example.pawlyapp.ui.theme.PawlyAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DogIdQrExportTest {
    @get:Rule val compose = createComposeRule()

    private val link = checkNotNull(
        DogIdPublicLink.parse("https://pawly.example/p/550e8400-e29b-41d4-a716-446655440000")
    )

    @Test
    fun cardDisplaysQrAndExportActionsForASuppliedPublicLink() {
        compose.setContent { PawlyAppTheme { DogIdQrCard(link) } }
        val qr = compose.onNodeWithContentDescription("Código QR de la ficha pública")
        compose.waitUntil(timeoutMillis = 10_000) { runCatching { qr.assertIsDisplayed() }.isSuccess }
        compose.onNodeWithText("Descargar QR").assertIsDisplayed()
        compose.onNodeWithText("Compartir QR").assertIsDisplayed()
    }

    @Test
    fun exportsReadablePngAndGrantsReadAccessForSharing() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val destination = checkNotNull(resolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "pawly-qr-test.png")
                put(MediaStore.MediaColumns.MIME_TYPE, DogIdQrImage.MIME_TYPE)
            }
        ))
        val bitmap = DogIdQrImage.render(link)
        try {
            DogIdQrImage.save(context, destination, bitmap)
            val downloaded = resolver.openInputStream(destination).use { BitmapFactory.decodeStream(it) }
            try {
                assertEquals(bitmap.width, downloaded.width)
                assertEquals(bitmap.height, downloaded.height)
            } finally {
                downloaded.recycle()
            }

            val intent = DogIdQrImage.shareIntent(context, link, bitmap)
            val uri = checkNotNull(intent.clipData).getItemAt(0).uri
            assertEquals(Intent.ACTION_SEND, intent.action)
            assertEquals(DogIdQrImage.MIME_TYPE, intent.type)
            assertEquals("content", uri.scheme)
            assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            val shared = resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
            try {
                assertEquals(bitmap.width, shared.width)
                assertEquals(bitmap.height, shared.height)
            } finally {
                shared.recycle()
                resolver.delete(uri, null, null)
            }
        } finally {
            bitmap.recycle()
            resolver.delete(destination, null, null)
        }
    }
}
