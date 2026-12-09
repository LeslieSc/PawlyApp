package com.example.pawlyapp.ui.health.homeHealth.view

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
internal fun DocumentPreview(
    title: String,
    file: File,
    isPdf: Boolean,
    privateImage: Boolean = false,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2) },
        text = {
            if (isPdf) {
                PdfPreview(file)
            } else {
                // La firma del tutor puede reemplazarse y no debe dejar copias en la caché.
                val context = LocalContext.current
                val model = if (privateImage) remember(context, file) {
                    ImageRequest.Builder(context).data(file)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .build()
                } else file
                SubcomposeAsyncImage(
                    model = model,
                    contentDescription = title,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    contentScale = ContentScale.Fit,
                    loading = { CircularProgressIndicator() },
                    error = { Text("No se pudo abrir la imagen.") }
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

private data class RenderedPage(val bitmap: Bitmap, val count: Int)

@Composable
private fun PdfPreview(file: File) {
    var index by remember(file) { mutableIntStateOf(0) }
    val result by produceState<Result<RenderedPage>?>(initialValue = null, file, index) {
        value = null
        value = try {
            Result.success(withContext(Dispatchers.IO) { renderPage(file, index) })
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val current = result
    val page = current?.getOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            current == null -> CircularProgressIndicator()
            page == null -> Text("No se pudo abrir el PDF. Comprueba que el archivo sea válido y no tenga contraseña.")
            else -> {
                Image(
                    bitmap = page.bitmap.asImageBitmap(),
                    contentDescription = "Página ${index + 1}",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    contentScale = ContentScale.Fit
                )
                Text("Página ${index + 1} de ${page.count}", Modifier.align(Alignment.CenterHorizontally))
                if (page.count > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { index-- }, enabled = index > 0) { Text("Anterior") }
                        TextButton(onClick = { index++ }, enabled = index + 1 < page.count) { Text("Siguiente") }
                    }
                }
            }
        }
    }
}

private fun renderPage(file: File, index: Int): RenderedPage {
    val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    val renderer = try {
        PdfRenderer(descriptor)
    } catch (error: Exception) {
        descriptor.close()
        throw error
    }
    renderer.use { pdf ->
        pdf.openPage(index).use { page ->
            val scale = 1400f / maxOf(page.width, page.height)
            val bitmap = Bitmap.createBitmap(
                (page.width * scale).roundToInt().coerceAtLeast(1),
                (page.height * scale).roundToInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            bitmap.eraseColor(Color.WHITE)
            val transform = Matrix().apply { setScale(scale, scale) }
            page.render(bitmap, null, transform, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return RenderedPage(bitmap, pdf.pageCount)
        }
    }
}
