package com.example.pawlyapp.ui.personalinformation

import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.HomePersonalinformationModel
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.PersonalProfileDraft
import com.example.pawlyapp.ui.personalinformation.homePersonalinformation.model.verificationDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PersonalProfileTest {
    private val profile = HomePersonalinformationModel(
        name = "Nombre actual",
        phone = "1234567",
        city = "Ciudad actual"
    )

    @Test
    fun enviaSoloLosCamposQueCambiaron() {
        val draft = PersonalProfileDraft(" Nombre nuevo ", "1234567", " Ciudad nueva ")
        assertEquals(
            mapOf("nombre" to "Nombre nuevo", "ciudad" to "Ciudad nueva"),
            draft.changesFrom(profile)
        )
    }

    @Test
    fun distingueUnCampoVacioDeUnCampoOmitido() {
        val draft = PersonalProfileDraft("Nombre actual", " ", "")
        val changes = draft.changesFrom(profile)
        assertEquals(mapOf("telefono" to "", "ciudad" to ""), changes)
        assertNull(draft.validationError(changes))
        assertEquals(emptyMap<String, String>(), draft.changesFrom(profile.copy(phone = null, city = null)))
    }

    @Test
    fun validaLosLimitesDelContrato() {
        val valid = PersonalProfileDraft("Ab", "+52 (123) 456-7890", "x".repeat(100))
        assertNull(valid.validationError(valid.changesFrom(profile)))
        listOf(
            valid.copy(name = " "),
            valid.copy(name = "x".repeat(101)),
            valid.copy(phone = "(123)-45"),
            valid.copy(phone = "1234567a"),
            valid.copy(city = "x".repeat(101))
        ).forEach { draft -> assertNotNull(draft.validationError(draft.changesFrom(profile))) }
    }

    @Test
    fun codigoConservaCerosInicialesYSoloSeisDigitosAscii() {
        assertEquals("001234", verificationDigits("0a01 234567"))
        assertEquals("123", verificationDigits("?123"))
    }
}
