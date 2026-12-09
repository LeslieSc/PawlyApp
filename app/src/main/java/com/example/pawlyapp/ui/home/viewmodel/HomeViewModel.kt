package com.example.pawlyapp.ui.home.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.auth.network.ownedPawlyPets
import com.example.pawlyapp.ui.health.homeHealth.data.HealthRepository
import com.example.pawlyapp.ui.home.model.DailyCareTip
import com.example.pawlyapp.ui.home.model.PetsHomeUiState
import com.example.pawlyapp.ui.home.model.Walk
import com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository
import com.example.pawlyapp.ui.home.model.dailyCareTip
import com.example.pawlyapp.ui.home.model.orderedWalks
import com.example.pawlyapp.ui.home.model.weeklyActivity
import com.example.pawlyapp.ui.tracker.storage.WalkStorage
import com.example.pawlyapp.ui.tracker.storage.WalkActivitySync
import com.google.gson.Gson
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ========================================
// VIEWMODEL DE HOME
// ========================================

/** Prepara la identidad, el historial y el consejo local para que la vista solo los presente. */
internal class PetsHomeViewModel(application: Application) : AndroidViewModel(application) {
    // Contexto para leer paseos locales
    private val appContext = application.applicationContext
    private val preferences = SessionPreferences(appContext)

    // ====================================
    // ESTADO DE HOME
    // ====================================

    private val _uiState = MutableStateFlow(PetsHomeUiState())
    val uiState: StateFlow<PetsHomeUiState> = _uiState.asStateFlow()
    private val reloadWalks = MutableStateFlow(0)
    private var tips = emptyList<DailyCareTip>()
    private var profileJob: Job? = null
    private var account: String? = null
    private var preferredPetId: String? = null
    private var remoteWalks = emptyList<Walk>()
    private var date = ZonedDateTime.now().toLocalDate()
    private var zone = ZoneId.systemDefault()

    // ====================================
    // INICIALIZAR HOME
    // ====================================

    init {
        // Primero mostrar los paseos
        // que ya estan guardados en el telefono
        // Escuchar cuando F04 guarde
        // un nuevo paseo
        viewModelScope.launch {
            combine(WalkStorage.updates, reloadWalks) { saved, manual -> saved to manual }
                .collectLatest { refreshSavedWalks() }
        }
        viewModelScope.launch { loadDailyTips() }
        viewModelScope.launch {
            // La revisión en el minuto siguiente también atiende un cambio de hora o zona.
            while (isActive) {
                val now = ZonedDateTime.now()
                updateDate(now)
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now, midnight).toMillis().coerceIn(1L, 60_000L))
            }
        }
    }

    /** Al volver a la pestaña se comprueban la sesión, la fecha y posibles cambios en las mascotas. */
    fun onVisible() {
        updateDate(ZonedDateTime.now())
        reloadWalks.update { it + 1 }
        refreshProfile(manual = false)
    }

    /**
     * Actualiza Inicio mediante Pull-to-Refresh. Conserva el historial y el consejo visibles
     * durante la petición. Si fallan las fotos, muestra el error sin borrar el contenido.
     */
    fun refreshPetsHome() {
        updateDate(ZonedDateTime.now())
        reloadWalks.update { it + 1 }
        if (tips.isEmpty()) viewModelScope.launch { loadDailyTips() }
        refreshProfile(manual = true)
    }

    // ====================================
    // ACTUALIZAR PASEOS LOCALES
    // ====================================

    /** Lee el historial original y reemplaza la lista anterior para evitar duplicados al actualizar. */
    private suspend fun refreshSavedWalks() {
        val readingAccount = WalkReminderRepository.account(appContext)
        val saved = try {
            withContext(Dispatchers.IO) { WalkStorage.getSavedWalks(appContext) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("PetsHomeViewModel", "No se pudo leer el historial local", error)
            _uiState.update { it.copy(refreshError = "No pudimos leer tus paseos. Intenta actualizar.") }
            return
        }
        if (readingAccount != WalkReminderRepository.account(appContext)) return
        val localIds = saved.mapNotNull(Walk::trackingId).toSet()
        val remote = remoteWalks.takeIf { account == preferences.pawlySession()?.usuario?.id }.orEmpty()
        val walks = orderedWalks(saved + remote.filterNot { it.trackingId in localIds }, zone)
        _uiState.update { current ->
            current.copy(
                walks = walks,
                activity = weeklyActivity(walks, date, zone),
                headerPet = headerPet(current.pets, walks.mapNotNull { it.petId })
            )
        }
        // Enviar la actividad tras mostrar el historial evita bloquear Inicio cuando no hay red.
        preferences.pawlySession()?.let { session ->
            withContext(Dispatchers.IO) { WalkActivitySync.upload(appContext, session) }
        }
    }

    /**
     * Usa la sesión autenticada para saludar por nombre y consulta las fotos privadas registradas
     * en el perfil de cada mascota. Si cambia la cuenta, deja de mostrar las fotos anteriores.
     */
    private fun refreshProfile(manual: Boolean) {
        if (profileJob?.isActive == true) return
        profileJob = viewModelScope.launch {
            val session = preferences.pawlySession()
            val name = session?.usuario?.nombre?.trim()?.takeIf(String::isNotBlank)
                ?: preferences.username()?.trim()?.takeIf {
                    session == null && preferences.isLoggedIn() && it.isNotBlank()
                }
            val currentAccount = session?.usuario?.id
            val changedAccount = account != currentAccount
            account = currentAccount
            if (changedAccount) {
                preferredPetId = null
                remoteWalks = emptyList()
            }
            _uiState.update { current ->
                current.copy(
                    ownerName = name,
                    pets = if (changedAccount) emptyList() else current.pets,
                    headerPet = if (changedAccount) null else current.headerPet,
                    walks = if (changedAccount) emptyList() else current.walks,
                    activity = if (changedAccount) weeklyActivity(emptyList(), date, zone) else current.activity,
                    isRefreshing = manual && session != null,
                    refreshError = null
                )
            }
            if (changedAccount) reloadWalks.update { it + 1 }
            if (session == null) return@launch

            try {
                // Inicio consulta los perfiles propios aunque todavía no tengan placa QR.
                val pets = ownedPawlyPets(session)
                // El vínculo de Salud es una selección del usuario y solo aplica a esta cuenta.
                preferredPetId = withContext(Dispatchers.IO) {
                    runCatching {
                        HealthRepository(appContext, "pawly:${session.usuario.id}").syncMarker()?.petId
                    }.getOrNull()
                }
                if (preferences.pawlySession()?.usuario?.id != currentAccount) return@launch
                _uiState.update { current ->
                    current.copy(pets = pets, headerPet = headerPet(pets, current.walks.mapNotNull { it.petId }))
                }
                try {
                    val history = WalkActivitySync.download(session, pets)
                    if (preferences.pawlySession()?.usuario?.id == currentAccount) {
                        remoteWalks = history
                        reloadWalks.update { it + 1 }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // Si falla el historial remoto, el historial local sigue disponible.
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("PetsHomeViewModel", "No se pudieron actualizar las fotos de las mascotas", error)
                if (manual) _uiState.update { it.copy(refreshError = "No pudimos actualizar las fotos de tus mascotas.") }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    /** Prefiere la mascota vinculada en Salud y después una del historial que pertenezca a la cuenta. */
    private fun headerPet(pets: List<PawlyPet>, walkedIds: List<String>): PawlyPet? {
        val byId = pets.associateBy(PawlyPet::id)
        return preferredPetId?.let(byId::get)
            ?: walkedIds.firstNotNullOfOrNull { byId[it] }
            ?: pets.minByOrNull { it.nombre.lowercase() }
    }

    /** Lee el recurso una vez por sesión de Inicio. Si falla, el resto del panel sigue disponible. */
    private suspend fun loadDailyTips() {
        tips = try {
            withContext(Dispatchers.IO) {
                appContext.assets.open("consejos_inicio.json").bufferedReader(Charsets.UTF_8).use { reader ->
                    Gson().fromJson(reader, Array<DailyCareTip>::class.java)?.toList().orEmpty()
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("PetsHomeViewModel", "No se pudo leer el recurso de consejos", error)
            emptyList()
        }
        _uiState.update { it.copy(tip = dailyCareTip(tips, date)) }
    }

    /** Al cambiar de día o zona, vuelve a ordenar el historial y recalcula las barras y el consejo. */
    private fun updateDate(now: ZonedDateTime) {
        val today = now.toLocalDate()
        if (date == today && zone == now.zone) return
        date = today
        zone = now.zone
        _uiState.update {
            val walks = orderedWalks(it.walks, zone)
            it.copy(walks = walks, activity = weeklyActivity(walks, date, zone), tip = dailyCareTip(tips, date))
        }
    }

    /** Limpia el mensaje de error de actualización para evitar que el Snackbar se dispare repetidamente. */
    fun clearRefreshError() {
        _uiState.update { it.copy(refreshError = null) }
    }
}
