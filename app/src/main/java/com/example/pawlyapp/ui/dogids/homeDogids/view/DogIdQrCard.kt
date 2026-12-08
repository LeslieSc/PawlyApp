package com.example.pawlyapp.ui.dogids.homeDogids.view

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.pawlyapp.ui.dogids.homeDogids.data.DogIdQrImage
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPublicLink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun DogIdQrCard(link: DogIdPublicLink, modifier: Modifier = Modifier, previewOnly: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val encoded by produceState<Result<Bitmap>?>(null, link.url) {
        value = null
        value = try {
            Result.success(withContext(Dispatchers.Default) { DogIdQrImage.render(link) })
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val qr = encoded?.getOrNull()
    var busy by remember(link.url) { mutableStateOf(false) }
    var feedback by remember(link.url) { mutableStateOf<String?>(null) }
    var pendingDownload by rememberSaveable { mutableStateOf<String?>(null) }

    fun export(failure: String, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        feedback = null
        scope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                feedback = failure
            } finally {
                busy = false
            }
        }
    }

    val saveDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(DogIdQrImage.MIME_TYPE)
    ) { destination ->
        val requestedLink = pendingDownload?.let { DogIdPublicLink.parse(it) }
        pendingDownload = null
        if (destination != null && requestedLink != null) {
            export("No se pudo guardar el QR.") {
                withContext(Dispatchers.IO) {
                    val image = if (requestedLink.url == link.url) qr else null
                    if (image != null) {
                        DogIdQrImage.save(context, destination, image)
                    } else {
                        val regenerated = DogIdQrImage.render(requestedLink)
                        try {
                            DogIdQrImage.save(context, destination, regenerated)
                        } finally {
                            regenerated.recycle()
                        }
                    }
                }
                feedback = "QR guardado."
            }
        }
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (previewOnly) "Vista previa del QR local" else "Placa QR", style = MaterialTheme.typography.titleLarge)
            when {
                encoded == null -> CircularProgressIndicator()
                qr == null -> Text("No se pudo generar el código QR.", color = MaterialTheme.colorScheme.error)
                else -> {
                    Image(
                        bitmap = qr.asImageBitmap(),
                        contentDescription = "Código QR de la ficha pública",
                        modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(1f)
                    )
                    if (!previewOnly) {
                        Button(
                            onClick = {
                                pendingDownload = link.url.toString()
                                try {
                                    saveDocument.launch("pawly-${link.publicId}.png")
                                } catch (_: ActivityNotFoundException) {
                                    pendingDownload = null
                                    feedback = "No hay una aplicación para guardar el QR."
                                }
                            },
                            enabled = !busy && pendingDownload == null
                        ) { Text("Descargar QR") }
                        OutlinedButton(
                            onClick = {
                                export("No se pudo compartir el QR.") {
                                    val intent = withContext(Dispatchers.IO) {
                                        DogIdQrImage.shareIntent(context, link, qr)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Compartir placa QR"))
                                }
                            },
                            enabled = !busy
                        ) { Text("Compartir QR") }
                    }
                }
            }
            feedback?.let { Text(it) }
        }
    }
}
