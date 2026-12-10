package com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model

internal data class HomePersonalinformationModel(
    val name: String? = null,
    val email: String? = null,
    val isPawlyAccount: Boolean = false,
    val phone: String? = null,
    val city: String? = null
)

internal data class PersonalProfileState(
    val profile: HomePersonalinformationModel = HomePersonalinformationModel(),
    val loaded: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val loginMessage: String? = null,
    val newEmail: String? = null,
    val code: String = "",
    val expiresIn: Int = 0,
    val resendIn: Int = 0,
    val confirmIn: Int = 0,
    val draft: PersonalProfileDraft? = null,
    val hasPendingChanges: Boolean = false
) {
    val canSaveChanges: Boolean
        get() = loaded && !busy && hasPendingChanges
}

internal data class PersonalProfileDraft(val name: String, val phone: String, val city: String) {
    fun changesFrom(profile: HomePersonalinformationModel): Map<String, String> = buildMap {
        // Omitir conserva el valor. Una cadena vacía limpia un campo opcional.
        if (name.trim() != profile.name.orEmpty()) put("nombre", name.trim())
        if (phone.trim() != profile.phone.orEmpty()) put("telefono", phone.trim())
        if (city.trim() != profile.city.orEmpty()) put("ciudad", city.trim())
    }

    fun validationError(changes: Map<String, String>): String? {
        val name = changes["nombre"]
        val city = changes["ciudad"]
        val phone = changes["telefono"]
        return when {
            name != null && name.length !in 2..100 -> "El nombre debe tener de 2 a 100 caracteres."
            city != null && city.length > 100 -> "La ciudad admite hasta 100 caracteres."
            !phone.isNullOrEmpty() && (!PHONE.matches(phone) || phone.count { it in '0'..'9' } < 7) ->
                "Escribe un teléfono válido con al menos siete dígitos."
            else -> null
        }
    }

    private companion object {
        val PHONE = Regex("""^\+?[0-9 ().-]{7,30}$""")
    }
}

// El código se mantiene como texto para conservar sus ceros iniciales.
internal fun verificationDigits(value: String): String =
    value.filter { it in '0'..'9' }.take(6)
