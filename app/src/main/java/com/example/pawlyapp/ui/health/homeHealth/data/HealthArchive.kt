package com.example.pawlyapp.ui.health.homeHealth.data

import com.example.pawlyapp.ui.health.homeHealth.model.HomeHealthModel
import com.google.gson.Gson
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val ManifestName = "records.json"
private const val DocumentLimit = 25L * 1024 * 1024
internal const val HealthArchiveLimit = 100L * 1024 * 1024
private val AttachmentName = Regex("[a-f0-9-]{36}\\.(png|document)")

internal object HealthArchive {
    private val gson = Gson()
    private data class Manifest(val version: Int, val petId: String, val health: HomeHealthModel)

    fun pack(target: File, petId: String, data: HomeHealthModel, repository: HealthRepository) {
        val names = attachments(data)
        val manifest = gson.toJson(Manifest(1, petId, data)).encodeToByteArray()
        require(manifest.size <= 1024 * 1024) { "El historial supera el tamaño permitido." }
        val files = names.sorted().map(repository::file)
        require(files.all { it.isFile && it.length() in 1..DocumentLimit }) { "Falta un documento o una firma del historial." }
        require(files.sumOf(File::length) + manifest.size < HealthArchiveLimit) { "La copia de Salud supera 100 MB." }
        ZipOutputStream(target.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(ManifestName).apply { time = 0 })
            zip.write(manifest)
            zip.closeEntry()
            files.forEach { file ->
                zip.putNextEntry(ZipEntry(file.name).apply { time = 0 })
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        require(target.length() <= HealthArchiveLimit) { "La copia de Salud supera 100 MB." }
    }

    fun unpack(source: File, workspace: File, petId: String, repository: HealthRepository): HomeHealthModel {
        val entries = linkedMapOf<String, File>()
        var total = 0L
        ZipInputStream(source.inputStream().buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name
                require(!entry.isDirectory && (name == ManifestName || AttachmentName.matches(name)))
                require(name !in entries && entries.size < 1000)
                val target = File(workspace, name)
                val limit = if (name == ManifestName) 1024L * 1024 else DocumentLimit
                total += target.outputStream().use {
                    copyBounded(zip, it, minOf(limit, HealthArchiveLimit - total))
                }
                entries[name] = target
                zip.closeEntry()
            }
        }
        val manifest = gson.fromJson(checkNotNull(entries.remove(ManifestName)).readText(), Manifest::class.java)
        require(manifest.version == 1 && manifest.petId == petId) { "La copia corresponde a otra mascota o versión." }
        require(entries.keys == attachments(manifest.health)) { "La copia de Salud contiene adjuntos incompletos." }
        entries.forEach { (name, file) -> repository.installAttachment(name, file) }
        return manifest.health
    }

    private fun attachments(data: HomeHealthModel): Set<String> {
        require(data.documents.all { it.petId == data.pet.id } &&
            data.vaccines.all { it.petId == data.pet.id } &&
            data.dewormings.all { it.petId == data.pet.id }) { "El historial contiene datos de otra mascota." }
        return (data.documents.map { it.fileName } + data.vaccines.mapNotNull { it.signatureFile } +
            data.dewormings.mapNotNull { it.signatureFile })
            .toSet().also { require(it.all(AttachmentName::matches)) }
    }

    fun copyBounded(input: InputStream, output: OutputStream, limit: Long): Long {
        var total = 0L
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return total
            total += count
            require(total <= limit) { "La copia de Salud supera el tamaño permitido." }
            output.write(buffer, 0, count)
        }
    }

    fun digest(file: File): String {
        val hash = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                hash.update(buffer, 0, count)
            }
        }
        return hash.digest().joinToString("") { "%02x".format(it) }
    }
}
