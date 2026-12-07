package com.example.pawlyapp.ui.tracker.reminders

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

private enum class PermissionPrompt { Notifications, ExactAlarm }

@Composable
internal fun WalkRemindersView(onBack: () -> Unit, model: WalkRemindersViewModel = viewModel()) {
    val state by model.state.collectAsState()
    val context = LocalContext.current
    val alarms = remember(context) { WalkReminderAlarms(context) }
    var notificationsEnabled by remember { mutableStateOf(alarms.notificationsAllowed()) }
    var exactEnabled by remember { mutableStateOf(alarms.exactAllowed()) }
    var prompt by remember { mutableStateOf<PermissionPrompt?>(null) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val systemSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        notificationsEnabled = alarms.notificationsAllowed()
        exactEnabled = alarms.exactAllowed()
        model.restore()
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsEnabled = alarms.notificationsAllowed()
    }
    var editing by remember { mutableStateOf<WalkReminder?>(null) }
    var deleting by remember { mutableStateOf<WalkReminder?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("Volver al paseo") }
            Text("Recordatorios de paseo", style = MaterialTheme.typography.headlineSmall)
        }
        if (!notificationsEnabled) item {
            TextButton(onClick = { prompt = PermissionPrompt.Notifications }) { Text("Activar notificaciones") }
        }
        if (!exactEnabled) item {
            Text("Android puede retrasar los avisos si no concedes permiso para alarmas exactas.")
            TextButton(onClick = { prompt = PermissionPrompt.ExactAlarm }) { Text("Permitir alarmas exactas") }
        }
        if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        state.error?.let { message ->
            item {
                Text(message, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = model::restore) { Text("Reintentar") }
            }
        }
        item {
            val pet = state.pets.firstOrNull()
            val account = state.account
            if (account != null && pet != null) {
                Button(onClick = { editing = WalkReminder(account, pet, 18, 0, emptySet()) }, enabled = !state.busy) {
                    Text("Nuevo recordatorio")
                }
            } else if (!state.busy && state.error == null) {
                Text(when {
                    state.petsUnavailable -> "No se pudieron consultar tus mascotas de Pawly."
                    state.pawlyAccount -> "Registra una mascota en tu cuenta Pawly para crear un recordatorio."
                    else -> "Guarda el perfil de tu mascota en Salud para crear un recordatorio."
                })
                if (state.petsUnavailable) TextButton(onClick = model::restore) { Text("Reintentar") }
            }
            if (!state.busy && state.reminders.isEmpty()) Text("Todavía no tienes recordatorios de paseo.")
        }
        items(state.reminders, key = WalkReminder::id) { reminder ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(reminder.pet.name, style = MaterialTheme.typography.titleMedium)
                            Text(timeLabel(reminder.hour, reminder.minute))
                        }
                        Switch(
                            checked = reminder.enabled,
                            onCheckedChange = { model.toggle(reminder, it) },
                            enabled = !state.busy,
                            modifier = Modifier.semantics { contentDescription = "Activar recordatorio de ${reminder.pet.name}" }
                        )
                    }
                    Text(reminder.days.sortedBy { it.value }.joinToString(", ") { dayLabel(it) })
                    Row {
                        TextButton(onClick = { editing = reminder }, enabled = !state.busy) { Text("Editar") }
                        TextButton(onClick = { deleting = reminder }, enabled = !state.busy) { Text("Eliminar") }
                    }
                }
            }
        }
    }

    editing?.let { reminder ->
        ReminderEditor(
            reminder, state.pets, state.busy, state.error,
            onDismiss = { editing = null },
            onSave = { model.save(it) { editing = null } }
        )
    }
    deleting?.let { reminder ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar recordatorio") },
            text = { Text(state.error ?: "Se cancelarán los próximos avisos de este recordatorio.") },
            confirmButton = {
                TextButton(enabled = !state.busy, onClick = { model.delete(reminder) { deleting = null } }) {
                    Text("Eliminar")
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }
        )
    }
    prompt?.let { selected ->
        val exact = selected == PermissionPrompt.ExactAlarm
        AlertDialog(
            onDismissRequest = { prompt = null },
            title = { Text(if (exact) "Alarmas exactas" else "Notificaciones de paseo") },
            text = {
                Text(if (exact) "Permite que Pawly te avise a la hora elegida, incluso si la pantalla está apagada."
                else "Pawly necesita permiso para mostrar la hora del paseo y permitir que lo confirmes o lo pospongas.")
            },
            confirmButton = {
                TextButton(onClick = {
                    prompt = null
                    when {
                        exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                            systemSettings.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                        !exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked -> {
                            asked = true
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        !exact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                            systemSettings.launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        !exact -> systemSettings.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                    }
                }) { Text("Continuar") }
            },
            dismissButton = { TextButton(onClick = { prompt = null }) { Text("Ahora no") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderEditor(
    reminder: WalkReminder,
    pets: List<ReminderPet>,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (WalkReminder) -> Unit
) {
    val context = LocalContext.current
    var draft by remember(reminder) { mutableStateOf(reminder) }
    val selectablePets = (pets + reminder.pet).distinctBy(ReminderPet::id)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (reminder.days.isEmpty()) "Nuevo recordatorio" else "Editar recordatorio") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mascota")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectablePets.forEach { pet ->
                        FilterChip(selected = pet.id == draft.pet.id, onClick = { draft = draft.copy(pet = pet) }, label = { Text(pet.name) })
                    }
                }
                Text("Hora")
                TextButton(onClick = {
                    TimePickerDialog(context, { _, hour, minute ->
                        draft = draft.copy(hour = hour, minute = minute)
                    }, draft.hour, draft.minute, DateFormat.is24HourFormat(context)).show()
                }) { Text(timeLabel(draft.hour, draft.minute)) }
                Text("Días de la semana")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in draft.days,
                            onClick = {
                                val days = if (day in draft.days) draft.days - day else draft.days + day
                                draft = draft.copy(days = days)
                            },
                            label = { Text(dayLabel(day)) }
                        )
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }, enabled = !busy && draft.days.isNotEmpty()) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun dayLabel(day: DayOfWeek) = day.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es-MX"))

private fun timeLabel(hour: Int, minute: Int) = LocalTime.of(hour, minute).toString()
