package com.example.pawlyapp.ui.health.homeHealth.view

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.R
import com.example.pawlyapp.ui.auth.network.PawlyPet
import com.example.pawlyapp.ui.health.homeHealth.model.Deworming
import com.example.pawlyapp.ui.health.homeHealth.model.HealthPet
import com.example.pawlyapp.ui.health.homeHealth.model.Vaccine
import com.example.pawlyapp.ui.health.homeHealth.viewmodel.HomeHealthViewModel
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private data class HealthPreview(val title: String, val file: File, val isPdf: Boolean = false)

@Composable
fun HomeHealthView(homeViewModel: HomeHealthViewModel = viewModel()) {
    val state by homeViewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var editPet by remember { mutableStateOf(false) }
    var signTutor by remember { mutableStateOf(false) }
    var showTutorSignature by remember { mutableStateOf(false) }
    var registerVaccine by remember { mutableStateOf(false) }
    var plannedVaccine by remember { mutableStateOf<Vaccine?>(null) }
    var registerDeworming by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<HealthPreview?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(homeViewModel::importDocument)
    }
    val editing = editPet || registerVaccine || registerDeworming || state.syncPets != null
    LaunchedEffect(state.error, editing) {
        if (!editing && state.data != null) {
            state.error?.let {
                snackbar.showSnackbar(it)
                homeViewModel.clearError()
            }
        }
    }
    LaunchedEffect(state.synced) {
        if (state.synced) {
            snackbar.showSnackbar("Expediente sincronizado.")
            homeViewModel.clearSynced()
        }
    }
    state.syncPets?.let { pets ->
        HealthSyncDialog(pets, state.busy, state.error, homeViewModel::closeSync, homeViewModel::syncHealth)
    }

    val data = state.data
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (data == null) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.busy) {
                    CircularProgressIndicator()
                } else {
                    Text(state.error ?: "No se pudo cargar Salud.")
                    Button(onClick = homeViewModel::reload) { Text("Reintentar") }
                }
            }
        } else {
            val today = LocalDate.now()
            val reminders = data.vaccines
                .filter { it.nextDoseOn != null && it.nextDoseCompletedBy == null }
                .sortedBy { it.nextDoseOn }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    Text("Salud", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                }
                item {
                    PetProfile(data.pet, enabled = !state.busy, onEdit = { editPet = true })
                    if (homeViewModel.canSync) {
                        OutlinedButton(onClick = homeViewModel::openSync, enabled = !state.busy) { Text("Sincronizar Salud") }
                    }
                }
                item {
                    HealthCard {
                        SectionTitle("Cartilla digital")
                        if (data.documents.isEmpty()) {
                            Text("Todavía no hay documentos.")
                        }
                        data.documents.asReversed().forEach { document ->
                            OutlinedButton(
                                onClick = {
                                    preview = HealthPreview(
                                        document.name,
                                        homeViewModel.file(document.fileName),
                                        document.mimeType == "application/pdf"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(document.name) }
                        }
                        Button(
                            onClick = { picker.launch(arrayOf("application/pdf", "image/*")) },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Subir PDF o foto") }
                    }
                }
                item {
                    // La firma del tutor se abre por separado de las firmas del historial médico.
                    HealthCard {
                        SectionTitle("Firma del tutor")
                        Text("Se guarda de forma privada en este dispositivo.")
                        state.tutorSignature?.let {
                            OutlinedButton(onClick = { showTutorSignature = true }) {
                                Text("Ver firma del tutor")
                            }
                        }
                        OutlinedButton(onClick = { signTutor = true }, enabled = !state.busy) {
                            Text(if (state.tutorSignature == null) "Registrar firma del tutor" else "Reemplazar firma del tutor")
                        }
                    }
                }
                item {
                    HealthCard {
                        HealthSectionHeader("Vacunas", !state.busy) {
                            plannedVaccine = null
                            registerVaccine = true
                        }
                        if (data.vaccines.isEmpty()) {
                            Text("Aún no hay vacunas registradas.")
                        }
                        data.vaccines.asReversed().forEach { vaccine ->
                            VaccineSummary(vaccine)
                            if (vaccine.appliedOn == null) {
                                OutlinedButton(
                                    enabled = !state.busy,
                                    onClick = {
                                        plannedVaccine = vaccine
                                        registerVaccine = true
                                    }
                                ) { Text("Registrar aplicación de ${vaccine.name}") }
                            }
                        }
                    }
                }
                item {
                    HealthCard {
                        SectionTitle("Recordatorios de vacunas")
                        if (reminders.isEmpty()) {
                            Text("Aún no hay próximas dosis registradas.")
                        }
                        reminders.forEach { vaccine ->
                            val date = LocalDate.parse(checkNotNull(vaccine.nextDoseOn))
                            val status = when {
                                date.isBefore(today) -> "Vencida"
                                date == today -> "Hoy"
                                else -> "Próxima"
                            }
                            HealthNotice(
                                text = "$status · ${vaccine.name} · ${formatHealthDate(date.toString())}",
                                due = !date.isAfter(today)
                            )
                            if (vaccine.appliedOn != null) {
                                OutlinedButton(
                                    enabled = !state.busy,
                                    onClick = {
                                        plannedVaccine = vaccine
                                        registerVaccine = true
                                    }
                                ) { Text("Registrar siguiente dosis de ${vaccine.name}") }
                            }
                        }
                    }
                }
                item {
                    HealthCard {
                        HealthSectionHeader("Desparasitación", !state.busy) { registerDeworming = true }
                        if (data.dewormings.isEmpty()) {
                            Text("Aún no hay desparasitaciones registradas.")
                        }
                        data.dewormings.asReversed().forEach { DewormingSummary(it) }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { showHistory = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Ver historial médico") }
                }
            }

            SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }

    val closeForm = { homeViewModel.clearError() }
    if (data != null && editPet) {
        PetForm(data.pet, state.busy, state.error, onDismiss = {
            editPet = false
            closeForm()
        }) { pet ->
            homeViewModel.savePet(pet) { editPet = false }
        }
    }
    if (registerVaccine) {
        VaccineForm(
            planned = plannedVaccine,
            busy = state.busy,
            error = state.error,
            onDismiss = {
                registerVaccine = false
                closeForm()
            },
            onSave = { vaccine, strokes ->
                homeViewModel.saveVaccine(vaccine, strokes) { registerVaccine = false }
            }
        )
    }
    if (registerDeworming) {
        DewormingForm(
            busy = state.busy,
            error = state.error,
            onDismiss = {
                registerDeworming = false
                closeForm()
            },
            onSave = { record, strokes ->
                homeViewModel.saveDeworming(record, strokes) { registerDeworming = false }
            }
        )
    }
    if (data != null && showHistory) {
        MedicalHistory(
            vaccines = data.vaccines.filter { it.appliedOn != null },
            dewormings = data.dewormings,
            onDismiss = { showHistory = false },
            onSignature = { title, fileName ->
                preview = HealthPreview("Firma manuscrita · $title", homeViewModel.file(fileName))
            }
        )
    }
    if (signTutor) {
        SignatureDialog(
            initialStrokes = emptyList(),
            onDismiss = { signTutor = false },
            title = "Firma del tutor",
            onSave = { strokes ->
                // Cierra la captura para que cualquier error de guardado aparezca en Salud.
                signTutor = false
                homeViewModel.saveTutorSignature(strokes) {}
            }
        )
    }
    if (showTutorSignature) {
        state.tutorSignature?.let {
            DocumentPreview("Firma del tutor", it, isPdf = false, privateImage = true) {
                showTutorSignature = false
            }
        }
    }
    preview?.let { DocumentPreview(it.title, it.file, it.isPdf) { preview = null } }
}

@Composable
private fun HealthSyncDialog(
    pets: List<PawlyPet>,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSync: (PawlyPet) -> Unit
) {
    var selected by remember { mutableStateOf<PawlyPet?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Sincronizar Salud") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pets.isEmpty()) Text("Tu cuenta Pawly no tiene una mascota disponible para este expediente.")
                else Text("Selecciona la mascota de tu cuenta que corresponde al expediente de este teléfono.")
                pets.forEach { pet ->
                    OutlinedButton(onClick = { selected = pet }, enabled = !busy) {
                        Text(if (selected == pet) "✓ ${pet.nombre}" else pet.nombre)
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(enabled = selected != null && !busy, onClick = { selected?.let(onSync) }) { Text("Sincronizar") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cerrar") } }
    )
}

@Composable
private fun PetProfile(pet: HealthPet, enabled: Boolean, onEdit: () -> Unit) {
    HealthCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.luna_perfil),
                contentDescription = "Fotografía de ejemplo de la mascota",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(80.dp).clip(CircleShape)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionTitle(pet.name)
                Text("Raza: ${pet.breed.ifBlank { "Sin registrar" }}")
                Text("Edad: ${pet.displayedAge().ifBlank { "Sin registrar" }}")
                Text("Peso: ${pet.displayedWeight().ifBlank { "Sin registrar" }}")
            }
        }
        OutlinedButton(onClick = onEdit, enabled = enabled) { Text("Editar perfil") }
    }
}

@Composable
private fun MedicalHistory(
    vaccines: List<Vaccine>,
    dewormings: List<Deworming>,
    onDismiss: () -> Unit,
    onSignature: (String, String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        HealthCard {
            SectionTitle("Historial médico")
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (vaccines.isEmpty() && dewormings.isEmpty()) {
                    item { Text("Aún no hay aplicaciones en el historial.") }
                }
                if (vaccines.isNotEmpty()) item { SectionTitle("Vacunas aplicadas") }
                items(vaccines.sortedByDescending { it.appliedOn }, key = { it.id }) { vaccine ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        VaccineSummary(vaccine)
                        Text("Lote: ${vaccine.lot}")
                        Text("Veterinario: ${vaccine.veterinarian}")
                        Text("Cédula profesional: ${vaccine.license}")
                        if (vaccine.notes.isNotBlank()) Text("Observaciones: ${vaccine.notes}")
                        vaccine.signatureFile?.let { fileName ->
                            OutlinedButton(onClick = { onSignature(vaccine.name, fileName) }) {
                                Text("Ver firma manuscrita")
                            }
                        }
                    }
                }
                if (dewormings.isNotEmpty()) item { SectionTitle("Desparasitaciones") }
                items(dewormings.sortedByDescending { it.appliedOn }, key = { it.id }) { record ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DewormingSummary(record)
                        record.veterinarian?.let { Text("Veterinario: $it") }
                        record.license?.let { Text("Cédula profesional: $it") }
                        record.signatureFile?.let { fileName ->
                            OutlinedButton(onClick = { onSignature(record.product, fileName) }) {
                                Text("Ver firma manuscrita")
                            }
                        }
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cerrar") }
        }
    }
}

@Composable
private fun VaccineSummary(vaccine: Vaccine) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(vaccine.name, fontWeight = FontWeight.SemiBold)
        val applied = vaccine.appliedOn
        Text(if (applied == null) "Programada" else "Aplicada el ${formatHealthDate(applied)}")
        vaccine.nextDoseOn?.let { Text("Próxima dosis: ${formatHealthDate(it)}") }
    }
}

@Composable
private fun DewormingSummary(record: Deworming) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(record.product, fontWeight = FontWeight.SemiBold)
        Text("Aplicada el ${formatHealthDate(record.appliedOn)}")
        record.nextDoseOn?.let { Text("Próxima aplicación: ${formatHealthDate(it)}") }
        if (record.notes.isNotBlank()) Text("Observaciones: ${record.notes}")
    }
}

internal fun formatHealthDate(value: String): String =
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"))

@Composable
private fun HealthCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
private fun HealthSectionHeader(title: String, enabled: Boolean, onAdd: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onAdd, enabled = enabled) { Text("+ Agregar") }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun HealthNotice(text: String, due: Boolean) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth()
            .background(
                if (due) colors.tertiaryContainer else colors.secondaryContainer,
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        color = if (due) colors.onTertiaryContainer else colors.onSecondaryContainer
    )
}
