package com.example.pawlyapp.ui.tracker.reminders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.ownedPawlyPets
import com.example.pawlyapp.ui.health.homeHealth.data.HealthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class WalkRemindersState(
    val account: String? = null,
    val pets: List<ReminderPet> = emptyList(),
    val reminders: List<WalkReminder> = emptyList(),
    val pawlyAccount: Boolean = false,
    val petsUnavailable: Boolean = false,
    val busy: Boolean = true,
    val error: String? = null
)

internal class WalkRemindersViewModel(private val app: Application) : AndroidViewModel(app) {
    private val repository = WalkReminderRepository(app)
    private val _state = MutableStateFlow(WalkRemindersState())
    val state = _state.asStateFlow()

    init {
        execute(refreshPets = true) { repository.restore() }
    }

    fun restore() {
        if (!_state.value.busy) execute(refreshPets = true) { repository.restore() }
    }

    fun save(reminder: WalkReminder, onSaved: () -> Unit = {}) =
        execute(onSaved) { repository.save(reminder) }

    fun toggle(reminder: WalkReminder, enabled: Boolean) = save(reminder.copy(enabled = enabled))

    fun delete(reminder: WalkReminder, onDeleted: () -> Unit) =
        execute(onDeleted) { repository.delete(reminder) }

    private fun execute(onSuccess: () -> Unit = {}, refreshPets: Boolean = false, action: () -> Unit) {
        val previous = _state.value
        _state.value = _state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                _state.value = withContext(Dispatchers.IO) {
                    action()
                    val account = WalkReminderRepository.account(app)
                    val reminders = repository.list()
                    val session = SessionPreferences(app)
                    val key = session.healthAccountKey()
                    val pawlyAccount = key.startsWith("pawly:")
                    var petsUnavailable = previous.petsUnavailable
                    val pets = if (!refreshPets && previous.account == account) previous.pets
                    else if (pawlyAccount) {
                        try {
                            val active = checkNotNull(session.pawlySession())
                            ownedPawlyPets(active).map { ReminderPet(it.id, it.nombre) }.also { petsUnavailable = false }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            petsUnavailable = true
                            reminders.map(WalkReminder::pet).distinctBy(ReminderPet::id)
                        }
                    } else {
                        val pet = account?.let { HealthRepository(app, key).savedPet() }
                        listOfNotNull(pet?.let { ReminderPet(it.id, it.name) })
                    }
                    WalkRemindersState(
                        account = account,
                        pets = pets,
                        reminders = reminders.sortedWith(compareBy(WalkReminder::hour, WalkReminder::minute)),
                        pawlyAccount = pawlyAccount,
                        petsUnavailable = petsUnavailable,
                        busy = false
                    )
                }
                onSuccess()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(busy = false, error = "No se pudieron cargar o actualizar los recordatorios.")
            }
        }
    }
}
