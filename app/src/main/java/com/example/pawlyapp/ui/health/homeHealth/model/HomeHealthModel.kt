package com.example.pawlyapp.ui.health.homeHealth.model

data class HomeHealthModel(
    val pet: HealthPet = HealthPet(),
    val documents: List<HealthDocument> = emptyList(),
    val vaccines: List<Vaccine> = emptyList(),
    val dewormings: List<Deworming> = emptyList()
)

data class HealthPet(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Luna",
    val breed: String = "",
    val age: String = "",
    val weight: String = "",
    val ageUnit: AgeUnit? = null,
    val weightUnit: WeightUnit? = null
) {
    fun withStructuredMeasurements(): HealthPet {
        val oldAge = age.takeIf { ageUnit == null }?.trim()?.let(LegacyAge::matchEntire)
        val oldWeight = weight.takeIf { weightUnit == null }?.trim()?.let(LegacyWeight::matchEntire)
            ?.takeIf { measurementNumber(it.groupValues[1])?.signum() == 1 }
        return copy(
            age = oldAge?.groupValues?.get(1) ?: age,
            ageUnit = oldAge?.let {
                if (it.groupValues[2].startsWith("mes", ignoreCase = true)) AgeUnit.MONTHS else AgeUnit.YEARS
            } ?: ageUnit,
            weight = oldWeight?.groupValues?.get(1) ?: weight,
            weightUnit = oldWeight?.let {
                val unit = it.groupValues[2]
                if (unit.startsWith("lb", ignoreCase = true) || unit.startsWith("libra", ignoreCase = true)) {
                    WeightUnit.LB
                } else {
                    WeightUnit.KG
                }
            } ?: weightUnit
        )
    }

    fun displayedAge(): String = if (age.isBlank() || ageUnit == null) age else "$age ${ageUnit.suffix(age)}"

    fun displayedWeight(): String = if (weight.isBlank() || weightUnit == null) weight else "$weight ${weightUnit.label}"
}

enum class AgeUnit(val label: String, private val singular: String) {
    MONTHS("Meses", "mes"),
    YEARS("Años", "año");

    fun suffix(value: String): String =
        if (measurementNumber(value)?.compareTo(java.math.BigDecimal.ONE) == 0) singular else label.lowercase()
}

enum class WeightUnit(val label: String) {
    KG("kg"),
    LB("lb")
}

private const val NumberPattern = "[0-9]+(?:[.,][0-9]+)?"
private val MeasurementNumber = Regex(NumberPattern)
private val LegacyAge = Regex("($NumberPattern)\\s*(mes(?:es)?|años?)?", RegexOption.IGNORE_CASE)
private val LegacyWeight = Regex("($NumberPattern)\\s*(kgs?|kilogramos?|lbs?|libras?)?", RegexOption.IGNORE_CASE)

internal fun measurementNumber(value: String): java.math.BigDecimal? =
    value.takeIf(MeasurementNumber::matches)?.replace(',', '.')?.toBigDecimalOrNull()

data class HealthDocument(
    val id: String,
    val petId: String,
    val name: String,
    val mimeType: String,
    val fileName: String
)

data class Vaccine(
    val id: String,
    val petId: String,
    val name: String,
    val lot: String,
    val appliedOn: String?,
    val nextDoseOn: String?,
    val veterinarian: String,
    val license: String,
    val notes: String,
    val signatureFile: String?,
    val nextDoseCompletedBy: String? = null
)

data class Deworming(
    val id: String,
    val petId: String,
    val product: String,
    val appliedOn: String,
    val nextDoseOn: String?,
    val notes: String,
    val veterinarian: String? = null,
    val license: String? = null,
    val signatureFile: String? = null
)
