package com.example.pawlyapp.ui.auth.model

internal object PasswordRules {
    const val MIN_LENGTH = 8
    const val MAX_BYTES = 72
    const val SPECIAL_CHARACTERS = "!@#\$%^&*(),.?\":{}|<>_-+="
    private val unpairedSurrogate = Regex("\\p{Cs}")

    // Node codifica los sustitutos UTF-16 aislados como U+FFFD al medir los bytes.
    fun utf8Size(value: String): Int =
        value.replace(unpairedSurrogate, "\uFFFD").toByteArray(Charsets.UTF_8).size

    fun isTooShort(value: String) = value.length < MIN_LENGTH
    fun isTooLong(value: String) = utf8Size(value) > MAX_BYTES
    fun lacksSpecialCharacter(value: String) = value.none { it in SPECIAL_CHARACTERS }
}
