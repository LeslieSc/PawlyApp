package com.example.pawlyapp.ui.health

import com.example.pawlyapp.ui.health.homeHealth.model.AgeUnit
import com.example.pawlyapp.ui.health.homeHealth.model.HealthPet
import com.example.pawlyapp.ui.health.homeHealth.model.WeightUnit
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HealthPetTest {
    @Test
    fun legacyProfileRecognizesSpanishUnitsAndDecimalComma() {
        val pet = Gson().fromJson(
            """{"name":"Piñón","breed":"Bichón frisé","age":"8 meses","weight":"12,5 libras"}""",
            HealthPet::class.java
        ).withStructuredMeasurements()

        assertEquals("Piñón", pet.name)
        assertEquals("Bichón frisé", pet.breed)
        assertEquals(AgeUnit.MONTHS, pet.ageUnit)
        assertEquals(WeightUnit.LB, pet.weightUnit)
        assertEquals("8 meses", pet.displayedAge())
        assertEquals("12,5 lb", pet.displayedWeight())
    }

    @Test
    fun legacyNumbersUseDefaultUnitsAndExplicitUnitsStaySelected() {
        val legacy = HealthPet(age = "1", weight = "4.5").withStructuredMeasurements()
        val explicit = HealthPet(age = "1", weight = "4.5", ageUnit = AgeUnit.MONTHS, weightUnit = WeightUnit.LB)
            .withStructuredMeasurements()

        assertEquals("1 año", legacy.displayedAge())
        assertEquals("4.5 kg", legacy.displayedWeight())
        assertEquals("1 mes", explicit.displayedAge())
        assertEquals("4.5 lb", explicit.displayedWeight())
    }

    @Test
    fun legacyDescriptionsRemainReadableWithoutInventingUnits() {
        val pet = HealthPet(age = "2 años y 3 meses", weight = "Pendiente de pesar")
            .withStructuredMeasurements()

        assertNull(pet.ageUnit)
        assertNull(pet.weightUnit)
        assertEquals("2 años y 3 meses", pet.displayedAge())
        assertEquals("Pendiente de pesar", pet.displayedWeight())
    }
}
