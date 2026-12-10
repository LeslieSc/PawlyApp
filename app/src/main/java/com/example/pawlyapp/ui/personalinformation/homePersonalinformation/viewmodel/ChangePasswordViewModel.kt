package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.ChangePasswordState
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PasswordField
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class ChangePasswordViewModel(application: Application) : AndroidViewModel(application) {
    private val session = SessionPreferences(application)
    private val openingSession = session.pawlySession()
    private val _state = MutableStateFlow(ChangePasswordState())
    val state = _state.asStateFlow()

    init {
        if (openingSession == null) {
            if (session.clearExpiredPawlySession() || !session.isLoggedIn()) {
                _state.value = ChangePasswordState(loginMessage = SESSION_EXPIRED)
            } else {
                _state.value = ChangePasswordState(error = "Esta opción requiere una Cuenta Pawly.")
            }
        }
    }

    fun setPassword(field: PasswordField, value: String) {
        _state.update { state ->
            if (state.busy || state.loginMessage != null || openingSession == null) return@update state
            val updated = when (field) {
                PasswordField.CURRENT -> state.copy(current = value)
                PasswordField.NEW -> state.copy(newPassword = value)
                PasswordField.CONFIRMATION -> state.copy(confirmation = value)
            }
            updated.copy(edited = state.edited + field, error = null)
        }
    }

    fun submit() {
        val form = _state.value
        val active = openingSession ?: return
        if (!form.canSubmit) return
        if (session.pawlySession()?.token != active.token) {
            requireLoginIfSessionEnded(session.clearPawlySession(active.token), SESSION_EXPIRED)
            return
        }
        _state.value = form.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                PawlyGraphQl.cambiarPassword(active.token, form.current, form.newPassword)
                _state.value = ChangePasswordState(busy = true)
                val result = session.endPawlySessionAfterCredentialChange(active)
                requireLoginIfSessionEnded(result.sessionCleared, PASSWORD_CHANGED)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: PawlyGraphQlError) {
                when (error.code) {
                    "UNAUTHENTICATED", "STALE_AUTHORIZATION" ->
                        requireLoginIfSessionEnded(session.clearPawlySession(active.token), SESSION_EXPIRED)
                    "INVALID_CREDENTIALS" -> showError("La contraseña actual no es correcta.")
                    "BAD_USER_INPUT" -> showError("Elige una contraseña distinta que cumpla los requisitos.")
                    "RATE_LIMITED" -> showError(error.retryAfter?.takeIf { it > 0 }?.let {
                        "Demasiados intentos. Espera $it segundos antes de volver a intentarlo."
                    } ?: "Demasiados intentos. Espera antes de volver a intentarlo.")
                    "SERVICE_UNAVAILABLE", "INTERNAL_SERVER_ERROR" ->
                        showError("El servicio no está disponible por el momento. Inténtalo más tarde.")
                    "FORBIDDEN" -> showError("Tu cuenta no tiene permiso para cambiar la contraseña.")
                    else -> showError("Pawly devolvió una respuesta inesperada. Inténtalo de nuevo.")
                }
            } catch (_: InterruptedIOException) {
                showError("Se agotó el tiempo de espera. Inténtalo de nuevo.")
            } catch (_: IOException) {
                showError("No se pudo conectar con Pawly. Revisa tu conexión a Internet.")
            } catch (_: Exception) {
                showError("No se pudo completar la operación. Inténtalo de nuevo.")
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun requireLoginIfSessionEnded(cleared: Boolean, message: String) {
        _state.value = if (cleared || !session.isLoggedIn()) {
            ChangePasswordState(loginMessage = message)
        } else {
            ChangePasswordState(error = "La sesión cambió. Regresa a Mi Perfil.")
        }
    }

    private fun showError(message: String) {
        _state.update { it.copy(error = message) }
    }

    private companion object {
        const val SESSION_EXPIRED = "Tu sesión expiró. Vuelve a iniciar sesión."
        const val PASSWORD_CHANGED = "Tu contraseña se cambió correctamente. Inicia sesión nuevamente."
    }
}
