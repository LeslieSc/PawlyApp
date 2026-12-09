package com.example.pawlyapp.ui.health.homeHealth.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.health.homeHealth.data.HealthRepository
import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.health.homeHealth.data.HealthSyncRepository
import com.example.pawlyapp.ui.health.homeHealth.model.Deworming
import com.example.pawlyapp.ui.health.homeHealth.model.HealthPet
import com.example.pawlyapp.ui.health.homeHealth.model.HomeHealthModel
import com.example.pawlyapp.ui.health.homeHealth.model.Vaccine
import com.example.pawlyapp.ui.health.homeHealth.model.measurementNumber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

data class HealthUiState(
    val data: HomeHealthModel? = null,
    val busy: Boolean = true,
    val error: String? = null,
    val syncPets: List<PawlyPet>? = null,
    val synced: Boolean = false,
    // Imagen privada de la cuenta, independiente de la cartilla y de sus registros veterinarios.
    val tutorSignature: File? = null
)

class HomeHealthViewModel internal constructor(
    application: Application,
    private val repository: HealthRepository
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application,
        HealthRepository(application, SessionPreferences(application).healthAccountKey())
    )

    private val _uiState = MutableStateFlow(HealthUiState(busy = false))
    val uiState = _uiState.asStateFlow()
    private val session = SessionPreferences(application)
    private val sessionOwner = session.pawlySession()?.usuario?.id
    private val sync = HealthSyncRepository(application, repository)
    val canSync = sessionOwner != null

    init {
        reload()
    }

    fun reload() = runOperation { repository.load() }

    fun clearError() = _uiState.update { it.copy(error = null) }

    fun openSync() {
        val current = _uiState.value.data ?: return
        runOperation {
            val pets = sync.pets(requireSyncSession())
            _uiState.update { it.copy(syncPets = pets) }
            current
        }
    }

    fun closeSync() = _uiState.update { it.copy(syncPets = null, error = null) }

    fun clearSynced() = _uiState.update { it.copy(synced = false) }

    fun syncHealth(pet: PawlyPet) {
        val current = _uiState.value.data ?: return
        if (_uiState.value.syncPets?.contains(pet) != true) return
        runOperation(onSaved = { _uiState.update { it.copy(syncPets = null, synced = true) } }) {
            sync.sync(requireSyncSession(), pet, current)
        }
    }

    private fun requireSyncSession() = requireNotNull(
        session.pawlySession()?.takeIf { it.usuario.id == sessionOwner }
    ) { "Vuelve a iniciar sesión en tu cuenta Pawly." }

    fun file(name: String) = repository.file(name)

    fun savePet(pet: HealthPet, onSaved: () -> Unit) = change(onSaved) { current ->
        require(pet.name.isNotBlank()) { "Escribe el nombre de la mascota." }
        val existing = current.pet
        val preservesOldAge = pet.ageUnit == null && pet.age == existing.age && existing.ageUnit == null
        val preservesOldWeight = pet.weightUnit == null && pet.weight == existing.weight && existing.weightUnit == null
        require(pet.age.isBlank() || preservesOldAge || (pet.ageUnit != null && measurementNumber(pet.age) != null)) {
            "Escribe la edad en números, por ejemplo, 8 o 1,5."
        }
        require(pet.weight.isBlank() || preservesOldWeight ||
            (pet.weightUnit != null && (measurementNumber(pet.weight)?.signum() ?: 0) > 0)) {
            "Escribe un peso mayor que cero, por ejemplo, 12,5."
        }
        current.copy(pet = pet.copy(id = current.pet.id))
    }

    fun importDocument(uri: Uri) = change(persist = false) { current ->
        val document = repository.importDocument(uri, current.pet.id)
        val updated = current.copy(documents = current.documents + document)
        saveWithAttachment(updated, document.fileName)
    }

    /** Guarda la firma del tutor sin modificar vacunas, documentos ni firmas veterinarias. */
    fun saveTutorSignature(strokes: List<List<Offset>>, onSaved: () -> Unit) =
        change(onSaved, persist = false) { current ->
            repository.saveTutorSignature(strokes)
            current
        }

    fun saveVaccine(vaccine: Vaccine, strokes: List<List<Offset>>, onSaved: () -> Unit) {
        change(onSaved, persist = false) { current ->
            require(vaccine.name.isNotBlank()) { "Escribe el nombre de la vacuna." }
            val appliedOn = vaccine.appliedOn?.let { parseDate(it, "aplicación") }
            val nextDose = vaccine.nextDoseOn?.let { parseDate(it, "próxima dosis") }
            if (appliedOn == null) {
                require(nextDose != null && !nextDose.isBefore(LocalDate.now())) {
                    "Indica una fecha de próxima dosis a partir de hoy."
                }
            } else {
                require(!appliedOn.isAfter(LocalDate.now())) { "La fecha de aplicación no puede ser futura." }
                require(nextDose == null || nextDose.isAfter(appliedOn)) {
                    "La próxima dosis debe ser posterior a la aplicación."
                }
                require(vaccine.lot.isNotBlank() && vaccine.veterinarian.isNotBlank() && vaccine.license.isNotBlank()) {
                    "Completa el lote, el nombre y la cédula del veterinario."
                }
            }
            val existing = current.vaccines.find { it.id == vaccine.id }
            require(vaccine.id.isBlank() || (
                appliedOn != null && existing?.nextDoseOn != null && existing.nextDoseCompletedBy == null
            )) {
                "El recordatorio de esa dosis ya no está disponible."
            }
            val replacesScheduled = existing != null && existing.appliedOn == null
            val id = if (replacesScheduled) checkNotNull(existing).id else UUID.randomUUID().toString()
            val signature = appliedOn?.let { repository.saveSignature(id, strokes) }
            val record = vaccine.copy(
                id = id,
                petId = current.pet.id,
                appliedOn = appliedOn?.toString(),
                nextDoseOn = nextDose?.toString(),
                signatureFile = signature
            )
            val previousVaccines = current.vaccines.mapNotNull { previous ->
                when {
                    previous.id != existing?.id -> previous
                    replacesScheduled -> null
                    else -> previous.copy(nextDoseCompletedBy = id)
                }
            }
            saveWithAttachment(
                current.copy(vaccines = previousVaccines + record),
                signature
            )
        }
    }

    fun saveDeworming(record: Deworming, strokes: List<List<Offset>>, onSaved: () -> Unit) = change(
        onSaved, persist = false
    ) { current ->
        require(record.product.isNotBlank()) { "Escribe el nombre del producto." }
        val appliedOn = parseDate(record.appliedOn, "aplicación")
        require(!appliedOn.isAfter(LocalDate.now())) { "La fecha de aplicación no puede ser futura." }
        val next = record.nextDoseOn?.let { parseDate(it, "próxima aplicación") }
        require(next == null || next.isAfter(appliedOn)) { "La próxima aplicación debe ser posterior." }
        val signed = record.veterinarian != null || record.license != null || strokes.isNotEmpty()
        val id = UUID.randomUUID().toString()
        val signature = if (signed) {
            require(!record.veterinarian.isNullOrBlank() && !record.license.isNullOrBlank()) {
                "Completa el nombre y la cédula del veterinario."
            }
            repository.saveSignature(id, strokes)
        } else null
        val saved = record.copy(
            id = id,
            petId = current.pet.id,
            appliedOn = appliedOn.toString(),
            nextDoseOn = next?.toString(),
            signatureFile = signature
        )
        saveWithAttachment(current.copy(dewormings = current.dewormings + saved), signature)
    }

    private fun parseDate(input: String, label: String): LocalDate = try {
        LocalDate.parse(input)
    } catch (_: DateTimeParseException) {
        throw IllegalArgumentException("Indica una fecha válida de $label.")
    }

    private fun saveWithAttachment(model: HomeHealthModel, fileName: String?): HomeHealthModel {
        try {
            repository.save(model)
        } catch (error: Exception) {
            fileName?.let { repository.file(it).delete() }
            throw error
        }
        return model
    }

    private fun change(
        onSaved: () -> Unit = {},
        persist: Boolean = true,
        update: (HomeHealthModel) -> HomeHealthModel
    ) {
        val current = _uiState.value.data ?: return
        runOperation(onSaved) {
            update(current).also { if (persist) repository.save(it) }
        }
    }

    private fun runOperation(onSaved: () -> Unit = {}, operation: suspend () -> HomeHealthModel) {
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val (data, tutorSignature) = withContext(Dispatchers.IO) {
                    operation() to repository.tutorSignatureFile()
                }
                _uiState.update { it.copy(data = data, busy = false, error = null, tutorSignature = tutorSignature) }
                onSaved()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = if (error is IllegalArgumentException) error.message else null
                _uiState.update {
                    it.copy(busy = false, error = message ?: "No se pudo completar la operación de Salud.")
                }
            }
        }
    }
}
