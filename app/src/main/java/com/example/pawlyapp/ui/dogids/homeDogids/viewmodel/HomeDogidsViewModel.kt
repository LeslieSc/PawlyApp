package com.example.pawlyapp.ui.dogids.homeDogids.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import com.example.pawlyapp.ui.dogids.homeDogids.data.DogIdRepository
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdDraft
import com.example.pawlyapp.ui.dogids.homeDogids.model.HomeDogidsModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeDogidsViewModel(application: Application) : AndroidViewModel(application) {
    private val sessions = SessionPreferences(application)
    private val repository = DogIdRepository()
    private val _state = MutableStateFlow(HomeDogidsModel())
    internal val state = _state.asStateFlow()

    init {
        load()
    }

    fun load() = runWithSession { token, previous ->
        val pets = repository.list(token)
        previous.copy(
            pets = pets,
            selectedId = previous.selectedId?.takeIf { id -> pets.any { it.id == id } }
                ?: pets.firstOrNull()?.id
        )
    }

    fun select(id: String) {
        _state.update { current ->
            if (current.busy || current.pets.none { it.id == id }) current
            else current.copy(selectedId = id, feedback = null)
        }
    }

    internal fun save(draft: DogIdDraft) = runWithSession { token, previous ->
        val pet = previous.pets.first { it.id == previous.selectedId }
        val saved = repository.save(token, pet, draft)
        previous.copy(pets = previous.pets.map { if (it.id == saved.id) saved else it }, feedback = "Cambios guardados.")
    }

    private fun runWithSession(action: suspend (String, HomeDogidsModel) -> HomeDogidsModel) {
        val previous = _state.value
        if (previous.busy) return
        val session = sessions.pawlySession()
        if (session == null) {
            _state.value = HomeDogidsModel()
            return
        }
        _state.value = previous.copy(signedIn = true, busy = true, feedback = null)
        viewModelScope.launch {
            try {
                _state.value = action(session.token, _state.value).copy(busy = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: PawlyGraphQlError) {
                if (error.code == "UNAUTHENTICATED") {
                    _state.value = HomeDogidsModel(feedback = "La sesión Pawly venció. Vuelve a iniciar sesión.")
                } else {
                    val message = when (error.code) {
                        "BAD_USER_INPUT" -> "Revisa el teléfono internacional y el enlace HTTPS de la foto."
                        "FORBIDDEN", "NOT_FOUND" -> "No tienes permiso para modificar esa mascota."
                        else -> "No se pudo completar la operación en BDpawlyapp."
                    }
                    _state.update { it.copy(busy = false, feedback = message) }
                }
            } catch (_: Exception) {
                _state.update { it.copy(busy = false, feedback = "No se pudo conectar con BDpawlyapp.") }
            }
        }
    }
}
