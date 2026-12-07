package com.example.pawlyapp.ui.health.homeHealth.data

import android.content.Context
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.auth.network.PawlySession
import com.example.pawlyapp.ui.auth.network.ownedPawlyPets
import com.example.pawlyapp.ui.health.homeHealth.model.HomeHealthModel
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Response
import java.io.File
import java.util.UUID

internal data class HealthSyncMarker(val petId: String, val remoteRevision: String, val localRevision: String)

internal class HealthSyncRepository(private val context: Context, private val records: HealthRepository) {
    suspend fun pets(session: PawlySession): List<PawlyPet> {
        val pets = ownedPawlyPets(session)
        val bound = records.syncMarker()?.petId
        return if (bound == null) pets else pets.filter { it.id == bound }
    }

    fun sync(session: PawlySession, pet: PawlyPet, data: HomeHealthModel): HomeHealthModel {
        val marker = records.syncMarker()
        require(marker == null || marker.petId == pet.id) { "Este historial ya está vinculado a otra mascota." }
        val remote = PawlyGraphQl.healthCopy(pet.id, session.token, "HEAD").use(::revision)
        val hasLocal = records.hasLocalRecords()
        require(hasLocal || remote != null) { "Guarda el perfil o un registro de Salud antes de sincronizar." }
        val workspace = File(context.cacheDir, "health-sync-" + UUID.randomUUID())
        check(workspace.mkdir())
        try {
            val archive = File(workspace, "outgoing.zip")
            val local = if (hasLocal) localRevision(archive, pet.id, data) else null
            when {
                marker != null && marker.localRevision == local && marker.remoteRevision == remote -> Unit
                local == remote -> {
                    checkNotNull(remote)
                    records.saveSyncMarker(HealthSyncMarker(pet.id, remote, remote))
                }
                local == null || (marker?.localRevision == local && marker.remoteRevision != remote) -> {
                    require(remote != null) { "La copia del servidor ya no está disponible." }
                    val downloaded = File(workspace, "incoming.zip")
                    PawlyGraphQl.healthCopy(pet.id, session.token, "GET").use { response ->
                        require(revision(response) == remote) { "La copia cambió durante la descarga. Inténtalo de nuevo." }
                        val body = checkNotNull(response.body)
                        downloaded.outputStream().use { HealthArchive.copyBounded(body.byteStream(), it, HealthArchiveLimit) }
                    }
                    require(quotedDigest(downloaded) == remote) { "La copia descargada no está completa." }
                    val restored = HealthArchive.unpack(downloaded, workspace, pet.id, records)
                    val baseline = localRevision(archive, pet.id, restored)
                    records.save(restored)
                    records.saveSyncMarker(HealthSyncMarker(pet.id, remote, baseline))
                    return restored
                }
                (remote == null && marker == null) || (marker != null && marker.remoteRevision == remote) -> {
                    val body = archive.asRequestBody("application/zip".toMediaType())
                    PawlyGraphQl.healthCopy(pet.id, session.token, "PUT", body, remote).use {
                        require(revision(it) == local) { "El servidor no pudo confirmar la copia." }
                    }
                    records.saveSyncMarker(HealthSyncMarker(pet.id, checkNotNull(local), local))
                }
                else -> throw IllegalArgumentException("Hay cambios distintos en el teléfono y en el servidor. Se conservaron ambas copias.")
            }
            return data
        } finally {
            workspace.deleteRecursively()
        }
    }

    private fun localRevision(file: File, petId: String, data: HomeHealthModel): String {
        HealthArchive.pack(file, petId, data, records)
        return quotedDigest(file)
    }

    private fun quotedDigest(file: File) = "\"" + HealthArchive.digest(file) + "\""

    private fun revision(response: Response): String? = when (response.code) {
        204 -> null
        200 -> response.header("ETag")?.takeIf { it.matches(Regex("\"[0-9a-f]{64}\"")) }
            ?: throw IllegalArgumentException("La copia del servidor no tiene una versión válida.")
        401 -> throw IllegalArgumentException("Vuelve a iniciar sesión en tu cuenta Pawly.")
        404 -> throw IllegalArgumentException("Tu cuenta no tiene acceso al expediente de esa mascota.")
        412 -> throw IllegalArgumentException("La copia cambió en otro dispositivo. Sincroniza de nuevo.")
        413 -> throw IllegalArgumentException("La copia de Salud supera el tamaño permitido.")
        else -> throw IllegalArgumentException("No se pudo contactar al servicio de expedientes de Salud.")
    }
}
