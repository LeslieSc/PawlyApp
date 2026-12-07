package com.example.pawlyapp.ui.dogids.homeDogids.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPublicLink
import java.io.File
import java.io.IOException
import java.io.OutputStream

internal class DogIdFileProvider : FileProvider()

internal object DogIdQrImage {
    const val MIME_TYPE = "image/png"

    fun render(link: DogIdPublicLink): Bitmap {
        val matrix = DogIdQr.encode(link)
        val width = matrix.width
        val pixels = IntArray(width * matrix.height) { index ->
            if (matrix[index % width, index / width]) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, width, matrix.height, Bitmap.Config.ARGB_8888)
    }

    fun save(context: Context, destination: Uri, bitmap: Bitmap) {
        val output = context.contentResolver.openOutputStream(destination)
            ?: throw IOException("No se pudo abrir el archivo de destino.")
        output.use { writePng(bitmap, it) }
    }

    fun shareIntent(context: Context, link: DogIdPublicLink, bitmap: Bitmap): Intent {
        val directory = File(context.cacheDir, "dog-id-qr")
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("No se pudo preparar la imagen de la placa.")
        }
        val file = File.createTempFile("pawly-${link.publicId}-", ".png", directory)
        try {
            file.outputStream().use { writePng(bitmap, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.dogidfiles", file)
            return Intent(Intent.ACTION_SEND).apply {
                type = MIME_TYPE
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newUri(context.contentResolver, "Placa QR de Pawly", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    private fun writePng(bitmap: Bitmap, output: OutputStream) {
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
            throw IOException("No se pudo guardar el código QR.")
        }
    }
}
