package com.example.pawlyapp.ui.dogids.homeDogids.view

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdDraft
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPet
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPublicLink
import com.example.pawlyapp.ui.dogids.homeDogids.model.toDraft
import com.example.pawlyapp.ui.dogids.homeDogids.viewmodel.HomeDogidsViewModel

@Composable
fun HomeDogidsView(
    onBack: () -> Unit,
    homeViewModel: HomeDogidsViewModel = viewModel()
) {
    val state by homeViewModel.state.collectAsState()
    val pet = state.pets.firstOrNull { it.id == state.selectedId }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("Volver al perfil") }
        Text("Placa QR", style = MaterialTheme.typography.headlineLarge)
        if (state.signedIn) {
            TextButton(onClick = homeViewModel::load, enabled = !state.busy) { Text("Actualizar mascotas") }
        }
        state.feedback?.let { Text(it) }
        when {
            !state.signedIn -> Text("Para administrar tus mascotas, cierra sesión e ingresa con tu cuenta Pawly.")
            state.busy && pet == null -> CircularProgressIndicator()
            pet == null -> {
                Text(if (state.listLoaded && state.feedback == null) "Aún no tienes mascotas en tu cuenta Pawly." else "No se pudieron cargar tus mascotas.")
            }
            else -> {
                PetSelector(state.pets, pet, !state.busy, homeViewModel::select)
                if (state.settingsUnavailable) {
                    Text("No se pudo consultar la configuración de las placas. Tus mascotas siguen disponibles.")
                } else key(pet.id) {
                    DogIdSettings(pet, state.busy, homeViewModel::save)
                    PublishedPlate(pet)
                }
            }
        }
    }
}

@Composable
private fun PetSelector(pets: List<DogIdPet>, selected: DogIdPet, enabled: Boolean, select: (String) -> Unit) {
    if (pets.size == 1) {
        Text(selected.nombre, style = MaterialTheme.typography.titleLarge)
        return
    }
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled) { Text("Mascota · ${selected.nombre}") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            pets.forEach { pet ->
                DropdownMenuItem(text = { Text(pet.nombre) }, onClick = {
                    select(pet.id)
                    expanded = false
                })
            }
        }
    }
}

@Composable
private fun DogIdSettings(pet: DogIdPet, busy: Boolean, save: (DogIdDraft) -> Unit) {
    val initial = pet.toDraft()
    var draft by remember(pet) { mutableStateOf(initial) }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pet.fotoPerfil?.let {
                AsyncImage(it, "Fotografía de ${pet.nombre}", Modifier.fillMaxWidth().height(164.dp),
                    contentScale = ContentScale.Crop)
            }
            Text("Privacidad de la ficha", style = MaterialTheme.typography.titleLarge)
            if (pet.publicId == null) {
                Text("Esta mascota aún no tiene placa. Publica su ficha para obtener un código QR que se pueda compartir.")
            }
            Text("Publicar la ficha permite que quien escanee la placa vea el nombre de tu mascota.")
            DogIdSwitch("Publicar ficha", draft.published, !busy) { draft = draft.copy(published = it) }
            DogIdSwitch("Mostrar fotografía", draft.showPhoto, !busy) { draft = draft.copy(showPhoto = it) }
            OutlinedTextField(
                draft.photo, { draft = draft.copy(photo = it) },
                label = { Text("Enlace HTTPS de la foto") }, enabled = !busy,
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            DogIdSwitch("Permitir llamadas", draft.allowCall, !busy) { draft = draft.copy(allowCall = it) }
            DogIdSwitch("Permitir WhatsApp", draft.allowWhatsApp, !busy) { draft = draft.copy(allowWhatsApp = it) }
            OutlinedTextField(
                draft.phone, { draft = draft.copy(phone = it) },
                label = { Text("Teléfono con código de país") }, placeholder = { Text("+52") },
                enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            DogIdSwitch("Modo extraviado", draft.lost, !busy) { draft = draft.copy(lost = it) }
            Button(onClick = { save(draft) }, enabled = !busy && (draft != initial || pet.publicId == null)) {
                Text(when {
                    busy -> "Guardando…"
                    pet.publicId != null -> "Guardar cambios"
                    draft.published -> "Publicar y generar QR"
                    else -> "Preparar placa privada"
                })
            }
        }
    }
}

@Composable
private fun DogIdSwitch(label: String, checked: Boolean, enabled: Boolean, toggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = toggle, enabled = enabled)
    }
}

@Composable
private fun PublishedPlate(pet: DogIdPet) {
    if (!pet.publicado) return
    val context = LocalContext.current
    val link = remember(pet.urlPublica) { pet.urlPublica?.let { DogIdPublicLink.parse(it) } }
    val localPreview = pet.publicId?.let(PawlyGraphQl::localPublicPreview)
    val url = link?.url?.toString() ?: localPreview
    if (url != null) {
        OutlinedButton(onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "No hay un navegador disponible.", Toast.LENGTH_SHORT).show()
            }
        }) { Text(if (link == null) "Abrir ficha local" else "Abrir ficha pública") }
    }
    if (link != null) {
        DogIdQrCard(link)
    } else {
        localPreview?.let { DogIdPublicLink.localPreview(it) }?.let { DogIdQrCard(it, previewOnly = true) }
        Text("Para descargar o compartir la placa, configura un dominio HTTPS público para la ficha.")
    }
}
