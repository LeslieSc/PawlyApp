
package com.example.pawlyapp.ui.auth.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import com.example.pawlyapp.ui.auth.model.RegisterUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RegisterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())

    val uiState: StateFlow<RegisterUiState> =
        _uiState.asStateFlow()

    // ==========================
    // NOMBRE
    // ==========================

    fun onNombreChange(value: String) {
        _uiState.update {
            it.copy(nombre = value, error = null)
        }
    }

    // ==========================
    // CORREO ELECTRÓNICO
    // ==========================

    fun onCorreoChange(value: String) {
        _uiState.update {
            it.copy(
                correo = value.replace(" ", "").lowercase(),
                error = null
            )
        }
    }

    // ==========================
    // CONTRASEÑA
    // ==========================

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(password = value, error = null)
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(confirmPassword = value, error = null)
        }
    }

    // ==========================
    // TÉRMINOS Y CONDICIONES
    // ==========================

    fun onTermsChange(value: Boolean) {
        _uiState.update {
            it.copy(
                acceptedTerms = value,
                error = null
            )
        }
    }

    // ==========================
    // VALIDACIONES
    // ==========================

    fun validateForm(): Boolean {

        val state = _uiState.value

        val error = when {

            state.nombre.trim().length !in 2..100 ->
                "Ingresa un nombre válido."

            state.correo.isBlank() ->
                "Ingresa tu correo electrónico."

            !Patterns.EMAIL_ADDRESS.matcher(
                state.correo.trim()
            ).matches() ->
                "Ingresa un correo electrónico válido."

            state.password.length < 8 ->
                "La contraseña debe tener al menos 8 caracteres."

            state.password.none {
                !it.isLetterOrDigit() && !it.isWhitespace()
            } ->
                "La contraseña debe incluir un carácter especial."

            state.confirmPassword.isBlank() ->
                "Confirma tu contraseña."

            state.password != state.confirmPassword ->
                "Las contraseñas no coinciden."

            !state.acceptedTerms ->
                "Debes aceptar los términos y condiciones."

            else -> null
        }

        _uiState.update {
            it.copy(error = error)
        }

        return error == null
    }

    // ==========================
    // CREAR CUENTA
    // ==========================

    fun register() {

        if (_uiState.value.isLoading) return

        if (!validateForm()) return

        // TODO: Conectar con GraphQL
        // y la verificación de correo electrónico.

        _uiState.update {
            it.copy(
                error = "La verificación de correo aún no está disponible."
            )
        }
    }

    // ==========================
    // MANEJO DE ERRORES
    // ==========================

    fun clearError() {
        _uiState.update {
            it.copy(error = null)
        }
    }
}
