package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model

import com.example.pawlyapp.ui.auth.model.PasswordRules

internal enum class PasswordField { CURRENT, NEW, CONFIRMATION }

internal data class ChangePasswordState(
    val current: String = "",
    val newPassword: String = "",
    val confirmation: String = "",
    val edited: Set<PasswordField> = emptySet(),
    val busy: Boolean = false,
    val error: String? = null,
    val loginMessage: String? = null
) {
    private val currentError: String?
        get() = when {
            current.isEmpty() -> "Escribe tu contraseña actual."
            PasswordRules.utf8Size(current) > 1024 -> "La contraseña actual es demasiado larga."
            else -> null
        }

    private val newError: String?
        get() = when {
            PasswordRules.isTooShort(newPassword) -> "La nueva contraseña debe tener al menos 8 caracteres."
            PasswordRules.isTooLong(newPassword) -> "La nueva contraseña admite hasta 72 bytes en UTF-8."
            PasswordRules.lacksSpecialCharacter(newPassword) -> "Incluye al menos un símbolo de la lista."
            newPassword == current -> "Elige una contraseña diferente de la actual."
            else -> null
        }

    private val confirmationError: String?
        get() = when {
            confirmation.isEmpty() -> "Confirma la nueva contraseña."
            confirmation != newPassword -> "Las contraseñas no coinciden."
            else -> null
        }

    val canSubmit: Boolean
        get() = !busy && loginMessage == null &&
            currentError == null && newError == null && confirmationError == null

    fun fieldError(field: PasswordField): String? {
        if (field !in edited) return null
        return when (field) {
            PasswordField.CURRENT -> currentError
            PasswordField.NEW -> newError
            PasswordField.CONFIRMATION -> confirmationError
        }
    }
}
