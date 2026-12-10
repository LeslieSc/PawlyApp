package com.example.pawlyapp.ui.personalinformation

import com.example.pawlyapp.ui.auth.model.PasswordRules
import com.example.pawlyapp.ui.auth.network.cambiarPasswordDocument
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.ChangePasswordState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangePasswordTest {
    private val valid = ChangePasswordState("Anterior!", "Ejemplo!2", "Ejemplo!2")

    @Test
    fun soloPermiteEnviarUnFormularioValidoYSinCarga() {
        assertTrue(valid.canSubmit)
        assertFalse(ChangePasswordState().canSubmit)
        assertFalse(valid.copy(current = "").canSubmit)
        assertFalse(valid.copy(confirmation = "").canSubmit)
        assertFalse(valid.copy(confirmation = "Ejemplo!3").canSubmit)
        assertFalse(valid.copy(current = valid.newPassword).canSubmit)
        assertFalse(valid.copy(busy = true).canSubmit)
        assertFalse(valid.copy(loginMessage = "Sesión expirada").canSubmit)
    }

    @Test
    fun validaLongitudUtf16BytesUtf8YSimbolosDelContrato() {
        fun accepts(password: String) = valid.copy(newPassword = password, confirmation = password).canSubmit

        assertFalse(accepts("123456!"))
        assertTrue(accepts("1234567!"))
        assertFalse(accepts("1234567/"))
        assertTrue(accepts("😀😀😀a!"))
        assertTrue(accepts("é".repeat(35) + "a!"))
        assertFalse(accepts("é".repeat(36) + "!"))
        assertEquals(3, PasswordRules.utf8Size("\uD800"))
        val symbols = "!@#\$%^&*(),.?\":{}|<>_-+="
        assertEquals(symbols, PasswordRules.SPECIAL_CHARACTERS)
        symbols.forEach { assertTrue(accepts("1234567$it")) }
    }

    @Test
    fun elDocumentoConservaLasVariablesLiterales() {
        val dollar = '$'
        val expected = """
            mutation CambiarPassword(${dollar}passwordActual: String!, ${dollar}nuevaPassword: String!) {
                cambiarPassword(passwordActual: ${dollar}passwordActual, nuevaPassword: ${dollar}nuevaPassword) {
                    requiereNuevoLogin
                }
            }
        """.trimIndent()
        assertEquals(expected, cambiarPasswordDocument)
    }
}
