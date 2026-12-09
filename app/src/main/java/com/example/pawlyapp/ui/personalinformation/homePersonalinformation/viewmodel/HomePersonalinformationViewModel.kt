
package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel

import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.HomePersonalinformationModel
import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.network.PawlyAccount
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import com.example.pawlyapp.ui.auth.network.PawlySession
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PersonalProfileDraft
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PersonalProfileState
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.verificationDigits
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import androidx.lifecycle.AndroidViewModel
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.example.pawlyapp.common.preferences.AppPreferences
import com.example.pawlyapp.ui.theme.ThemeMode

class HomePersonalinformationViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val session = SessionPreferences(application)
    private val preferences = AppPreferences(application)

    // ==========================
    // INFORMACIÓN PERSONAL
    // ==========================

    private val _profileState = MutableStateFlow(PersonalProfileState())
    internal val profileState = _profileState.asStateFlow()
    private var profileToken: String? = null
    private var ticker: Job? = null
    private var expiresAt = 0L
    private var resendAt = 0L
    private var confirmAt = 0L

    internal fun loadProfile() {
        if (_profileState.value.loginMessage != null) return
        val current = session.pawlySession()
        if (_profileState.value.busy) return
        if (current != null && profileToken == current.token && _profileState.value.newEmail != null) return
        if (profileToken != current?.token) {
            ticker?.cancel()
            expiresAt = 0
            resendAt = 0
            confirmAt = 0
        }
        profileToken = current?.token
        _profileState.value = PersonalProfileState(
            profile = when {
                current != null -> current.usuario.toProfile()
                !session.refreshToken().isNullOrBlank() ->
                    HomePersonalinformationModel(session.username(), session.legacyEmail())
                else -> HomePersonalinformationModel()
            }
        )
        refreshCountdowns()
        if (current == null) {
            if (session.clearExpiredPawlySession()) resetProfile("Tu sesión expiró. Vuelve a iniciar sesión.")
            return
        }
        withProfileSession { active ->
            applyProfile(active, PawlyGraphQl.me(active.token))
        }
    }

    internal fun startProfileEdit() {
        _profileState.update { state ->
            if (!state.loaded || state.busy || state.draft != null) return@update state
            val profile = state.profile
            state.copy(
                draft = PersonalProfileDraft(profile.name.orEmpty(), profile.phone.orEmpty(), profile.city.orEmpty()),
                hasPendingChanges = false,
                error = null,
                success = null
            )
        }
    }

    internal fun updateProfileDraft(draft: PersonalProfileDraft) {
        _profileState.update { state ->
            if (state.busy || state.draft == null) return@update state
            // Usa la misma comparación del modelo que se aplica al guardar.
            state.copy(draft = draft, hasPendingChanges = draft.changesFrom(state.profile).isNotEmpty())
        }
    }

    internal fun cancelProfileEdit() {
        _profileState.update { state ->
            if (state.busy) state else state.copy(draft = null, hasPendingChanges = false, error = null)
        }
    }

    internal fun saveProfile() {
        val state = _profileState.value
        val draft = state.draft ?: return
        if (!state.canSaveChanges) return
        val changes = draft.changesFrom(state.profile)
        if (changes.isEmpty()) return
        draft.validationError(changes)?.let { return showError(it) }
        withProfileSession { active ->
            val updated = PawlyGraphQl.actualizarPerfil(active.token, changes)
            applyProfile(active, updated, "Tus datos se guardaron correctamente.")
        }
    }

    internal fun sendEmailCode(email: String, password: String) {
        val state = _profileState.value
        if (!state.loaded || state.busy || secondsUntil(resendAt) > 0) return
        val target = state.newEmail ?: email.trim().lowercase()
        // Las validaciones reproducen los límites publicados por el servicio de cuenta.
        when {
            target.length > 254 || !EMAIL.matches(target) -> return showError("Escribe un correo electrónico válido.")
            target == state.profile.email?.trim()?.lowercase() -> return showError("Elige un correo diferente al actual.")
            password.isEmpty() -> return showError("Escribe tu contraseña actual.")
            password.toByteArray(Charsets.UTF_8).size > 1024 -> return showError("La contraseña actual no es correcta.")
        }
        // La vista pide la contraseña de nuevo al reenviar. Solo vive en la solicitud en curso.
        withProfileSession(onRetry = { resendAt = maxOf(resendAt, deadline(it)) }) { active ->
            val response = PawlyGraphQl.solicitarCambioCorreo(active.token, target, password)
            if (!response.aceptado) throw PawlyGraphQlError(null)
            if (session.pawlySession()?.token != active.token) return@withProfileSession
            expiresAt = deadline(response.expiraEnSegundos)
            resendAt = deadline(response.reenvioEnSegundos)
            _profileState.update { it.copy(newEmail = target, code = "", success = "Código enviado.") }
        }
    }

    internal fun setCode(value: String) {
        _profileState.update { state ->
            if (state.busy) state else state.copy(code = verificationDigits(value), error = null)
        }
    }

    internal fun confirmEmail() {
        val state = _profileState.value
        val target = state.newEmail ?: return
        if (state.busy || state.code.length != 6 || secondsUntil(confirmAt) > 0) return
        if (secondsUntil(expiresAt) == 0) return showError("El código expiró. Solicita otro.")
        val code = state.code
        withProfileSession(onRetry = { confirmAt = deadline(it) }) { active ->
            val response = PawlyGraphQl.confirmarCambioCorreo(active.token, target, code)
            if (!response.requiereNuevoLogin) throw PawlyGraphQlError(null)

            // El backend revoca la sesión. Invalida el acceso biométrico del titular por ID.
            val clearedBiometrics = runCatching {
                session.biometricCredentials.clearCredentialsFor(active.usuario.id)
            }.isSuccess
            if (session.clearPawlySession(active.token)) {
                resetProfile(
                    if (clearedBiometrics) "Tu correo se cambió correctamente. Inicia sesión con el nuevo correo."
                    else "Tu correo se cambió correctamente. Inicia sesión con el nuevo correo y revisa el acceso biométrico."
                )
            }
        }
    }

    internal fun clearProfileFeedback() {
        _profileState.update { it.copy(error = null, success = null) }
    }

    internal fun cancelEmailChange() {
        if (_profileState.value.busy) return
        expiresAt = 0
        _profileState.update { it.copy(newEmail = null, code = "", error = null, success = null) }
        refreshCountdowns()
    }

    private fun applyProfile(active: PawlySession, account: PawlyAccount, success: String? = null) {
        if (!session.updatePawlyAccount(active.token, account)) throw PawlyGraphQlError("UNAUTHENTICATED")
        _profileState.update {
            it.copy(
                profile = account.toProfile(),
                loaded = true,
                success = success,
                draft = null,
                hasPendingChanges = false
            )
        }
    }

    private fun PawlyAccount.toProfile() =
        HomePersonalinformationModel(nombre, correo, true, telefono, ciudad)

    private fun withProfileSession(
        onRetry: (Int) -> Unit = {},
        request: suspend (PawlySession) -> Unit
    ) {
        if (_profileState.value.busy) return
        val current = session.pawlySession()
        if (current == null || current.token != profileToken) {
            if (session.clearExpiredPawlySession() || !session.isLoggedIn()) {
                resetProfile("Tu sesión expiró. Vuelve a iniciar sesión.")
            }
            return
        }
        _profileState.update { it.copy(busy = true, error = null, success = null) }
        viewModelScope.launch {
            try {
                request(current)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: PawlyGraphQlError) {
                if (error.code in setOf("UNAUTHENTICATED", "STALE_AUTHORIZATION")) {
                    if (session.clearPawlySession(current.token)) {
                        resetProfile("Tu sesión expiró. Vuelve a iniciar sesión.")
                    }
                } else {
                    val retryAfter = error.retryAfter?.coerceAtLeast(0)
                    if (retryAfter != null) onRetry(retryAfter)
                    showError(
                        when (error.code) {
                            "INVALID_CREDENTIALS" -> "La contraseña actual no es correcta."
                            "EMAIL_UNAVAILABLE" -> "Ese correo electrónico no está disponible."
                            "INVALID_CODE" -> "El código es incorrecto, expiró o ya se utilizó."
                            "RATE_LIMITED" -> retryAfter?.let { "Espera $it s antes de volver a intentarlo." }
                                ?: "Hay demasiados intentos. Espera antes de reintentar."
                            "BAD_USER_INPUT" -> "Revisa los datos ingresados e inténtalo de nuevo."
                            "FORBIDDEN" -> "Tu cuenta no tiene permiso para realizar esta operación."
                            "GRAPHQL_PARSE_FAILED", "GRAPHQL_VALIDATION_FAILED", "BAD_REQUEST", "REQUEST_REJECTED" ->
                                "Pawly rechazó la solicitud de perfil. Inténtalo de nuevo."
                            "INVALID_RESPONSE" -> "Pawly devolvió una respuesta que la app no pudo leer."
                            "INTERNAL_SERVER_ERROR", "SERVICE_UNAVAILABLE" -> "El servicio no está disponible por el momento."
                            else -> "No se pudo completar la operación. Inténtalo de nuevo."
                        }
                    )
                }
            } catch (_: IOException) {
                showError("No se pudo conectar con Pawly. Revisa tu conexión e inténtalo de nuevo.")
            } catch (_: Exception) {
                showError("No se pudo completar la operación. Inténtalo de nuevo.")
            } finally {
                _profileState.update { it.copy(busy = false) }
                refreshCountdowns()
            }
        }
    }

    // El ViewModel vive en la actividad y debe soltar los datos al salir de la cuenta.
    internal fun resetProfile(message: String? = null) {
        profileToken = null
        expiresAt = 0
        resendAt = 0
        confirmAt = 0
        ticker?.cancel()
        _profileState.value = PersonalProfileState(loginMessage = message)
    }

    private fun showError(message: String) {
        _profileState.update { it.copy(error = message, success = null) }
    }

    // El reloj monotónico conserva los plazos al pasar a segundo plano o cambiar de pantalla.
    private fun deadline(seconds: Int) = SystemClock.elapsedRealtime() + seconds.coerceAtLeast(0) * 1000L

    private fun secondsUntil(deadline: Long) =
        ((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0) + 999L).div(1000L).toInt()

    private fun updateCountdowns(): Boolean {
        val expiry = secondsUntil(expiresAt)
        val resend = secondsUntil(resendAt)
        val confirm = secondsUntil(confirmAt)
        _profileState.update { it.copy(expiresIn = expiry, resendIn = resend, confirmIn = confirm) }
        return expiry > 0 || resend > 0 || confirm > 0
    }

    private fun refreshCountdowns() {
        ticker?.cancel()
        if (!updateCountdowns()) return
        ticker = viewModelScope.launch {
            do {
                delay(1000)
            } while (updateCountdowns())
        }
    }

    private companion object {
        val EMAIL = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
    }

    // ==========================
    // ACCESO BIOMÉTRICO
    // ==========================

    private val _isBiometricEnabled = MutableStateFlow(
        session.isBiometricEnabled()
    )

    val isBiometricEnabled: StateFlow<Boolean> =
        _isBiometricEnabled.asStateFlow()

    fun refreshBiometricState() {

        _isBiometricEnabled.value =
            session.isBiometricEnabled()
    }
    fun isBiometricConfigured(): Boolean {
        val userId = session.pawlySession()?.usuario?.id
            ?: return false

        return session.isBiometricEnabled() &&
                session.biometricCredentials.belongsTo(userId)
    }
    fun toggleBiometric(enabled: Boolean) {

        if (!enabled) {

            session.setBiometricEnabled(false)

            runCatching {
                session.biometricCredentials.clearCredentials()
            }

        } else {

            session.setBiometricEnabled(true)
        }

        refreshBiometricState()
    }

    // ==========================
    // MODO OSCURO
    // ==========================

    private val _isDarkModeEnabled = MutableStateFlow(
        preferences.getBoolean("dark_mode", false)
    )

    val isDarkModeEnabled: StateFlow<Boolean> =
        _isDarkModeEnabled.asStateFlow()

    fun toggleDarkMode(enabled: Boolean) {

        preferences.putBoolean("dark_mode", enabled)

        _isDarkModeEnabled.value = enabled
    }

    // ==========================
    // TEMA DE LA APLICACIÓN
    // ==========================

    private val _themeMode = MutableStateFlow(
        preferences.getString("theme_mode")?.let {

            runCatching {
                ThemeMode.valueOf(it)
            }.getOrNull()

        } ?: ThemeMode.SYSTEM
    )

    val themeMode: StateFlow<ThemeMode> =
        _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {

        preferences.putString("theme_mode", mode.name)

        _themeMode.value = mode
    }

    // ==========================
    // NOTIFICACIONES
    // ==========================

    private val _isNotificationsEnabled = MutableStateFlow(
        preferences.getBoolean("notifications_enabled", false)
    )

    val isNotificationsEnabled: StateFlow<Boolean> =
        _isNotificationsEnabled.asStateFlow()

    fun toggleNotifications(enabled: Boolean) {

        preferences.putBoolean(
            "notifications_enabled",
            enabled
        )

        _isNotificationsEnabled.value = enabled
    }
}
