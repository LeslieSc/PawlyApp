package com.example.pawlyapp.ui.mascotas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun MascotasView(onBack: () -> Unit, viewModel: MascotasViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(viewModel) {
        viewModel.cargar()
        viewModel.cargarRazas()
    }
    var nombre by rememberSaveable(state.registrado) { mutableStateOf("") }
    var raza by rememberSaveable(state.registrado) { mutableStateOf("") }
    var sexo by rememberSaveable(state.registrado) { mutableStateOf("") }
    var nacimiento by rememberSaveable(state.registrado) { mutableStateOf("") }
    var peso by rememberSaveable(state.registrado) { mutableStateOf("") }
    var tamano by rememberSaveable(state.registrado) { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TextButton(onClick = onBack) { Text("Volver") }
        Text("Mis mascotas", style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick = viewModel::cargar, enabled = !state.loading && !state.guardando) {
            Text("Actualizar lista")
        }
        if (state.loading) {
            CircularProgressIndicator()
            Text("Cargando mascotas…")
        }
        // Una lista vacía se confirma únicamente después de una respuesta exitosa.
        state.listError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (!state.loading && state.listError == null && state.mascotas.isEmpty()) {
            Text("Todavía no hay mascotas registradas en la lista.")
        }
        state.mascotas.forEach { Text(it.nombre) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (state.registrado > 0 && state.error == null) Text("Mascota registrada.")
        if (state.breedsLoading) Text("Cargando razas…")
        state.breedsError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = viewModel::cargarRazas) { Text("Reintentar catálogo") }
        }
        if (state.razas.isEmpty() && !state.breedsLoading && state.breedsError == null) {
            Text("El catálogo aún no tiene razas para registrar una mascota.")
        }
        if (state.razas.isEmpty()) return@Column

        Text("Registrar mascota", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(nombre, { nombre = it }, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
        ElegirOpcion("Raza", raza, state.razas.map { it.id to it.nombre }) { raza = it }
        ElegirOpcion("Sexo", sexo, listOf("HEMBRA" to "Hembra", "MACHO" to "Macho")) { sexo = it }
        OutlinedTextField(nacimiento, { nacimiento = it }, Modifier.fillMaxWidth(),
            label = { Text("Fecha de nacimiento (AAAA-MM-DD)") }, singleLine = true)
        OutlinedTextField(peso, { peso = it }, Modifier.fillMaxWidth(), label = { Text("Peso en kg") }, singleLine = true)
        ElegirOpcion("Tamaño", tamano, listOf("PEQUEÑO" to "Pequeño", "MEDIANO" to "Mediano", "GRANDE" to "Grande")) {
            tamano = it
        }
        Button(
            onClick = { viewModel.registrar(DatosMascota(nombre, raza, sexo, nacimiento, peso, tamano)) },
            enabled = !state.guardando && !state.loading
        ) { Text(if (state.guardando) "Guardando…" else "Registrar") }
    }
}

@Composable
private fun ElegirOpcion(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(options.firstOrNull { it.first == selected }?.second ?: "Seleccionar " + label.lowercase())
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 300.dp)) {
            options.forEach { (id, nombre) ->
                DropdownMenuItem(text = { Text(nombre) }, onClick = {
                    expanded = false
                    onSelect(id)
                })
            }
        }
    }
}
