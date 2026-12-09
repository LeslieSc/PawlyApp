package com.example.pawlyapp.ui.health.homeHealth.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.provider.OpenableColumns
import android.util.AtomicFile
import androidx.compose.ui.geometry.Offset
import com.example.pawlyapp.ui.health.homeHealth.model.HealthDocument
import com.example.pawlyapp.ui.health.homeHealth.model.HomeHealthModel
import com.google.gson.Gson
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID

internal class HealthRepository(private val context: Context, account: String) {
    private val accountKey = MessageDigest.getInstance("SHA-256")
        .digest(account.toByteArray()).joinToString("") { "%02x".format(it) }
    private val directory = File(context.noBackupFilesDir, "health/$accountKey")
    private val records = AtomicFile(File(directory, "records.json"))
    private val syncMarker = AtomicFile(File(directory, "sync.json"))
    private val gson = Gson()

    fun hasLocalRecords() = records.baseFile.exists()

    fun syncMarker(): HealthSyncMarker? = try {
        gson.fromJson(syncMarker.readFully().decodeToString(), HealthSyncMarker::class.java)
    } catch (error: FileNotFoundException) {
        if (syncMarker.baseFile.exists()) throw error
        null
    }

    fun saveSyncMarker(marker: HealthSyncMarker) {
        ensureDirectory()
        val output = syncMarker.startWrite()
        try {
            output.write(gson.toJson(marker).encodeToByteArray())
            syncMarker.finishWrite(output)
        } catch (error: Exception) {
            syncMarker.failWrite(output)
            throw error
        }
    }

    fun installAttachment(name: String, source: File) {
        ensureDirectory()
        val target = file(name)
        if (target.exists()) {
            require(HealthArchive.digest(target) == HealthArchive.digest(source)) {
                "Un adjunto local difiere de la copia del servidor."
            }
            return
        }
        val destination = AtomicFile(target)
        val output = destination.startWrite()
        try {
            source.inputStream().use { it.copyTo(output) }
            destination.finishWrite(output)
        } catch (error: Exception) {
            destination.failWrite(output)
            throw error
        }
    }

    fun savedPet() = load().pet.takeIf { records.baseFile.exists() }

    fun load(): HomeHealthModel {
        val content = try {
            records.readFully().decodeToString()
        } catch (error: FileNotFoundException) {
            if (records.baseFile.exists() || File(directory, "records.json.bak").exists()) throw error
            return HomeHealthModel()
        }
        val model = gson.fromJson(content, HomeHealthModel::class.java)
            ?: throw IOException("No se pudo leer el historial de salud.")
        return model.copy(pet = model.pet.withStructuredMeasurements())
    }

    fun save(model: HomeHealthModel) {
        ensureDirectory()
        val output = records.startWrite()
        try {
            output.write(gson.toJson(model).encodeToByteArray())
            records.finishWrite(output)
        } catch (error: Exception) {
            records.failWrite(output)
            throw error
        }
    }

    fun importDocument(uri: Uri, petId: String): HealthDocument {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri).orEmpty()
        require(mimeType == "application/pdf" || mimeType.startsWith("image/")) {
            "Selecciona un PDF o una fotografía."
        }
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?.takeIf { it.isNotBlank() } ?: "Documento"
        val id = UUID.randomUUID().toString()
        val fileName = "$id.document"
        writeFile(fileName) { file ->
            val input = resolver.openInputStream(uri) ?: throw IOException("No se pudo abrir el archivo.")
            input.use { source ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count == -1) break
                        total += count
                        require(total <= 25L * 1024 * 1024) { "El archivo supera los 25 MB." }
                        output.write(buffer, 0, count)
                    }
                    require(total > 0) { "El archivo está vacío." }
                }
            }
        }
        return HealthDocument(id, petId, name, mimeType, fileName)
    }

    fun saveSignature(id: String, strokes: List<List<Offset>>): String {
        require(strokes.any { it.size > 1 }) { "Dibuja la firma del veterinario." }
        val fileName = "$id.png"
        writeFile(fileName) { file ->
            file.outputStream().use { writeSignature(strokes, it) }
        }
        return fileName
    }

    // Esta imagen es de la cuenta y no forma parte del historial médico ni del ZIP de Salud.
    private val tutorSignature = AtomicFile(File(directory, "tutor-signature.png"))

    fun tutorSignatureFile(): File? = tutorSignature.baseFile.takeIf { it.isFile }

    /** Sustituye la firma del tutor solo después de guardar completa la nueva imagen. */
    fun saveTutorSignature(strokes: List<List<Offset>>) {
        require(strokes.any { it.size > 1 }) { "Dibuja la firma del tutor." }
        ensureDirectory()
        val output = tutorSignature.startWrite()
        try {
            writeSignature(strokes, output)
            tutorSignature.finishWrite(output)
        } catch (error: Exception) {
            tutorSignature.failWrite(output)
            throw error
        }
    }

    /** Dibuja el PNG con el mismo lienzo para el tutor y el veterinario. */
    private fun writeSignature(strokes: List<List<Offset>>, output: OutputStream) {
        val bitmap = Bitmap.createBitmap(900, 450, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                strokeWidth = 7f
                strokeCap = Paint.Cap.ROUND
            }
            val inset = paint.strokeWidth
            strokes.forEach { stroke ->
                stroke.zipWithNext().forEach { (start, end) ->
                    canvas.drawLine(
                        inset + start.x * (bitmap.width - 2 * inset),
                        inset + start.y * (bitmap.height - 2 * inset),
                        inset + end.x * (bitmap.width - 2 * inset),
                        inset + end.y * (bitmap.height - 2 * inset),
                        paint
                    )
                }
            }
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IOException("No se pudo guardar la firma.")
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun file(name: String): File {
        require(name.matches(Regex("[a-f0-9-]{36}\\.(png|document)")))
        return File(directory, name)
    }

    private fun writeFile(name: String, write: (File) -> Unit) {
        ensureDirectory()
        val target = file(name)
        try {
            write(target)
        } catch (error: Exception) {
            target.delete()
            throw error
        }
    }

    private fun ensureDirectory() {
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("No se pudo abrir el almacenamiento de Salud.")
        }
    }
}
