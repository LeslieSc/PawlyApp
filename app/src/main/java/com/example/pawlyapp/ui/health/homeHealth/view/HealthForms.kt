package com.example.pawlyapp.ui.health.homeHealth.view

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pawlyapp.ui.health.homeHealth.model.AgeUnit
import com.example.pawlyapp.ui.health.homeHealth.model.Deworming
import com.example.pawlyapp.ui.health.homeHealth.model.HealthPet
import com.example.pawlyapp.ui.health.homeHealth.model.Vaccine
import com.example.pawlyapp.ui.health.homeHealth.model.WeightUnit
import java.time.LocalDate

@Composable
internal fun PetForm(
    pet: HealthPet,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (HealthPet) -> Unit
) {
    var name by remember { mutableStateOf(pet.name) }
    var breed by remember { mutableStateOf(pet.breed) }
    var age by remember { mutableStateOf(pet.age) }
    var weight by remember { mutableStateOf(pet.weight) }
    var ageUnit by remember { mutableStateOf(pet.ageUnit ?: AgeUnit.YEARS) }
    var weightUnit by remember { mutableStateOf(pet.weightUnit ?: WeightUnit.KG) }
    HealthForm("Editar perfil", busy, error, onDismiss, onSave = {
        val savedAgeUnit = ageUnit.takeUnless {
            pet.ageUnit == null && pet.age.isNotBlank() && age == pet.age && it == AgeUnit.YEARS
        }
        val savedWeightUnit = weightUnit.takeUnless {
            pet.weightUnit == null && pet.weight.isNotBlank() && weight == pet.weight && it == WeightUnit.KG
        }
        onSave(pet.copy(
            name = name.trim(),
            breed = breed.trim(),
            age = if (savedAgeUnit == null) pet.age else age.trim(),
            weight = if (savedWeightUnit == null) pet.weight else weight.trim(),
            ageUnit = savedAgeUnit,
            weightUnit = savedWeightUnit
        ))
    }) {
        HealthField("Nombre", name) { name = it }
        HealthField("Raza", breed) { breed = it }
        MeasurementField(
            label = "Edad",
            value = age,
            units = AgeUnit.entries,
            selected = ageUnit,
            unitLabel = AgeUnit::label,
            onUnitChange = { ageUnit = it },
            onValueChange = { age = it }
        )
        MeasurementField(
            label = "Peso",
            value = weight,
            units = WeightUnit.entries,
            selected = weightUnit,
            unitLabel = WeightUnit::label,
            onUnitChange = { weightUnit = it },
            onValueChange = { weight = it }
        )
    }
}

@Composable
private fun <UnitOption> MeasurementField(
    label: String,
    value: String,
    units: List<UnitOption>,
    selected: UnitOption,
    unitLabel: (UnitOption) -> String,
    onUnitChange: (UnitOption) -> Unit,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HealthField(label, value, keyboardType = KeyboardType.Decimal, onChange = onValueChange)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            units.forEachIndexed { index, unit ->
                SegmentedButton(
                    selected = unit == selected,
                    onClick = { onUnitChange(unit) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = units.size)
                ) { Text(unitLabel(unit)) }
            }
        }
    }
}

@Composable
internal fun VaccineForm(
    planned: Vaccine?,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (Vaccine, List<List<Offset>>) -> Unit
) {
    var applied by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf(planned?.name.orEmpty()) }
    var lot by remember { mutableStateOf("") }
    var appliedOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var nextDose by remember { mutableStateOf<String?>(null) }
    var veterinarian by remember { mutableStateOf(planned?.veterinarian.orEmpty()) }
    var license by remember { mutableStateOf(planned?.license.orEmpty()) }
    var notes by remember { mutableStateOf(planned?.takeIf { it.appliedOn == null }?.notes.orEmpty()) }
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    HealthForm(
        title = "Registrar vacuna",
        busy = busy,
        error = error,
        onDismiss = onDismiss,
        saveLabel = if (applied) "Guardar aplicación" else "Programar",
        onSave = {
            onSave(
                Vaccine(
                    id = planned?.id.orEmpty(),
                    petId = "",
                    name = name.trim(),
                    lot = lot.trim(),
                    appliedOn = appliedOn.takeIf { applied },
                    nextDoseOn = nextDose,
                    veterinarian = veterinarian.trim(),
                    license = license.trim(),
                    notes = notes.trim(),
                    signatureFile = null
                ),
                strokes
            )
        }
    ) {
        if (planned == null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(if (applied) "Vacuna aplicada" else "Solo programar", Modifier.weight(1f))
                Switch(checked = applied, onCheckedChange = { applied = it }, enabled = !busy)
            }
        } else {
            Text("Dosis programada para el ${formatHealthDate(checkNotNull(planned.nextDoseOn))}.")
        }
        HealthField("Nombre de la vacuna", name) { name = it }
        if (applied) {
            HealthField("Número de lote", lot) { lot = it }
            HealthDateField("Fecha de aplicación", appliedOn) { appliedOn = it }
        }
        HealthDateField("Próxima dosis", nextDose, optional = applied, onClear = { nextDose = null }) {
            nextDose = it
        }
        if (applied) {
            HealthField("Nombre del veterinario", veterinarian) { veterinarian = it }
            HealthField("Cédula profesional", license) { license = it }
        }
        HealthField("Observaciones", notes, singleLine = false) { notes = it }
        if (applied) {
            VeterinarySignatureField(strokes, busy) { strokes = it }
        }
    }
}

@Composable
internal fun DewormingForm(
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (Deworming, List<List<Offset>>) -> Unit
) {
    var product by remember { mutableStateOf("") }
    var appliedOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var nextDose by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }
    var signed by remember { mutableStateOf(false) }
    var veterinarian by remember { mutableStateOf("") }
    var license by remember { mutableStateOf("") }
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    HealthForm("Registrar desparasitación", busy, error, onDismiss, onSave = {
        onSave(
            Deworming(
                "", "", product.trim(), appliedOn, nextDose, notes.trim(),
                veterinarian = veterinarian.trim().takeIf { signed },
                license = license.trim().takeIf { signed }
            ),
            if (signed) strokes else emptyList()
        )
    }) {
        HealthField("Producto", product) { product = it }
        HealthDateField("Fecha de aplicación", appliedOn) { appliedOn = it }
        HealthDateField("Próxima aplicación", nextDose, optional = true, onClear = { nextDose = null }) {
            nextDose = it
        }
        HealthField("Observaciones", notes, singleLine = false) { notes = it }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Agregar firma veterinaria", Modifier.weight(1f))
            Switch(checked = signed, onCheckedChange = { signed = it }, enabled = !busy)
        }
        if (signed) {
            HealthField("Nombre del veterinario", veterinarian) { veterinarian = it }
            HealthField("Cédula profesional", license) { license = it }
            VeterinarySignatureField(strokes, busy) { strokes = it }
        }
    }
}

@Composable
private fun VeterinarySignatureField(
    strokes: List<List<Offset>>,
    busy: Boolean,
    onSave: (List<List<Offset>>) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, enabled = !busy) {
        Text(if (strokes.isEmpty()) "Firma del veterinario" else "Editar firma manuscrita")
    }
    if (open) {
        SignatureDialog(
            initialStrokes = strokes,
            onDismiss = { open = false },
            onSave = {
                onSave(it)
                open = false
            }
        )
    }
}

@Composable
private fun HealthForm(
    title: String,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    saveLabel: String = "Guardar",
    onSave: () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) { content() }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = !busy) { Text(if (busy) "Guardando…" else saveLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancelar") } }
    )
}

@Composable
private fun HealthField(
    label: String,
    value: String,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

@Composable
private fun HealthDateField(
    label: String,
    value: String?,
    optional: Boolean = false,
    onClear: () -> Unit = {},
    onChange: (String) -> Unit
) {
    val context = LocalContext.current
    Column {
        Text(if (optional) "$label (opcional)" else label)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                val initial = value?.let(LocalDate::parse) ?: LocalDate.now()
                DatePickerDialog(
                    context,
                    { _, year, month, day -> onChange(LocalDate.of(year, month + 1, day).toString()) },
                    initial.year,
                    initial.monthValue - 1,
                    initial.dayOfMonth
                ).show()
            }) { Text(value?.let(::formatHealthDate) ?: "Elegir fecha") }
            if (optional && value != null) {
                TextButton(onClick = onClear) { Text("Quitar") }
            }
        }
    }
}
