package com.example.pawlyapp.ui.home.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.pawlyapp.ui.home.model.Walk
import java.util.Locale
import kotlin.math.roundToInt

// ========================================
// TARJETA DE PASEO
// ========================================

/** Reutilizada en el carrusel y en el historial. Presenta lo guardado, incluidos los paseos de cero pasos. */
@Composable
internal fun WalkCard(walk: Walk, photoUrl: String?, modifier: Modifier = Modifier) {
    // Distancia formateada correctamente
    val distanceText = formatWalkDistance(walk.distanceKm)
    val duration = walk.durationText.takeIf(String::isNotBlank) ?: "${walk.durationMin} min"
    val colors = MaterialTheme.colorScheme

    Surface(modifier, shape = RoundedCornerShape(18.dp), color = colors.surface) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // IMAGEN DEL PASEO: el enlace llega de la mascota que coincide con el ID guardado.
                HomePetPhoto(photoUrl, walk.petName.takeIf { walk.petId != null }, Modifier.size(48.dp))
                // NOMBRE Y FECHA: la hora se omite en los registros que solo guardan el día.
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        walk.petName.takeIf(String::isNotBlank) ?: "Paseo",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        color = colors.homeTitleColor
                    )
                    HomeSubtitle(
                        formatWalkDate(walk.date),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                // PASOS
                WalkStat(Icons.AutoMirrored.Filled.DirectionsWalk, formatHomeNumber(walk.steps.toLong()), "pasos", Modifier.weight(1f))
                // DISTANCIA CORREGIDA
                WalkStat(Icons.Default.LocationOn, distanceText, "distancia", Modifier.weight(1f))
                // TIEMPO
                WalkStat(Icons.Default.Timer, duration, "duración", Modifier.weight(1f))
            }
        }
    }
}

/** Foto privada registrada por el dueño. Una carga fallida conserva la misma huella del tema. */
@Composable
internal fun HomePetPhoto(
    url: String?, name: String?, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(14.dp)
) {
    val colors = MaterialTheme.colorScheme
    val photoUrl = url?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }
    var loaded by remember(photoUrl) { mutableStateOf(false) }
    Box(
        modifier.clip(shape).background(colors.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        // Mostrar imagen si existe; durante la carga y si falla se conserva el marcador.
        if (!loaded) {
            Icon(Icons.Default.Pets, null, Modifier.size(24.dp), tint = colors.onSecondaryContainer)
        }
        if (photoUrl != null) {
            AsyncImage(
                model = photoUrl,
                contentDescription = if (loaded && name != null) "Fotografía de $name" else null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = { loaded = false }
            )
        }
    }
}

// ========================================
// COMPONENTE DE ESTADISTICAS
// ========================================

/** Cada cifra se destaca en negrita y conserva su unidad y su nombre accesible. */
@Composable
private fun WalkStat(icon: ImageVector, value: String, label: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.semantics { contentDescription = "$label: $value" },
        shape = RoundedCornerShape(9.dp),
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = null, Modifier.size(16.dp), tint = colors.primary)
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

// ========================================
// FORMATEAR DISTANCIA DEL PASEO
// ========================================

private fun formatWalkDistance(distanceKm: Double): String {
    // Evitar valores invalidos
    if (!distanceKm.isFinite() || distanceKm < 0.0) return "0 m"

    // Menos de 10 metros: mostrar en metros
    if (distanceKm < 0.01) return "${(distanceKm * 1000).roundToInt()} m"

    // A partir de 10 metros: mostrar kilometros
    // con solamente dos decimales
    return String.format(Locale.forLanguageTag("es-MX"), "%.2f km", distanceKm)
}
