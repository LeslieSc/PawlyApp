package com.example.pawlyapp.ui.breeds.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.pawlyapp.ui.breeds.model.FotoRaza
import com.example.pawlyapp.ui.breeds.model.RazaPerro
import com.example.pawlyapp.ui.breeds.network.BreedPhotos

@Composable
internal fun BreedDetail(breed: RazaPerro, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val facts = breed.datosCuriosos.orEmpty().filter(String::isNotBlank)
    val image by rememberBreedPhoto(breed)
    val uriHandler = LocalUriHandler.current

    Column(modifier = Modifier.fillMaxSize()) {
        TextButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.padding(end = 8.dp))
            Text("Volver a razas")
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column {
                    BreedPhoto(
                        name = breed.nombre,
                        photo = image.photo,
                        loading = image.loading,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.55f).clip(RoundedCornerShape(24.dp))
                    )
                    image.photo?.credito?.let { credit ->
                        ReferenceLink(
                            "${credit.titulo} · ${credit.autor}",
                            credit.urlArchivo
                        )
                        ReferenceLink(
                            "${credit.licencia} · foto recortada en la vista",
                            credit.urlLicencia
                        )
                        if (image.photo?.url?.startsWith("file:") == true) {
                            Text(
                                "Copia local en WebP",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        breed.nombre,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text("Origen · ${breed.origen}", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BreedTag(breed.tamano)
                        BreedTag("Cuidado ${breed.nivelCuidado.lowercase()}")
                    }
                    breed.nivelActividad?.let { level ->
                        Text("Nivel de actividad · $level", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BreedMeasure("Peso", breed.pesoKg, "kg", Modifier.weight(1f).fillMaxHeight())
                        BreedMeasure("Altura", breed.alturaCm, "cm", Modifier.weight(1f).fillMaxHeight())
                        BreedMeasure(
                            "Esperanza de vida", breed.esperanzaVidaAnos, "años",
                            Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    breed.notaMedidas?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
            item {
                DetailSection("Personalidad", breed.personalidad?.takeIf(String::isNotBlank) ?: breed.temperamento)
            }
            item {
                DetailSection("Historia", breed.historia?.takeIf(String::isNotBlank) ?: "Por documentar.")
            }
            item { DetailSection("Cuidados y recomendaciones", breed.recomendaciones) }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null)
                            Text(
                                "¿Sabías que...?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                        facts.ifEmpty { listOf(breed.descripcion) }.forEach { fact ->
                            Text(fact, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (!breed.fuentes.isNullOrEmpty()) {
                item {
                    Column {
                        Text(
                            "Fuentes",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        breed.fuentes.forEach { source ->
                            TextButton(onClick = { uriHandler.openUri(source.url) }) { Text(source.nombre) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceLink(label: String, url: String) {
    val uriHandler = LocalUriHandler.current
    TextButton(onClick = { uriHandler.openUri(url) }) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun BreedMeasure(label: String, value: String?, unit: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = colors.surface) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = colors.primary)
            Text(
                value?.takeIf(String::isNotBlank)?.let { "${it.trim()} $unit" } ?: "Sin datos",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun DetailSection(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun BreedTag(label: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
internal fun BreedPhoto(
    name: String,
    photo: FotoRaza?,
    modifier: Modifier,
    decorative: Boolean = false,
    loading: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    Box(modifier = modifier.background(colors.primaryContainer), contentAlignment = Alignment.Center) {
        if (photo == null) {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.Pets,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = colors.onPrimaryContainer
                )
                if (!loading) {
                    Text(
                        "Foto no disponible",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            AsyncImage(
                model = remember(photo, context) { BreedPhotos.request(context, photo) },
                contentDescription = if (decorative) null else "Foto de $name",
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.35f),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

internal data class BreedPhotoState(val photo: FotoRaza? = null, val loading: Boolean = true)

@Composable
internal fun rememberBreedPhoto(breed: RazaPerro): State<BreedPhotoState> {
    val context = LocalContext.current
    return produceState(BreedPhotoState(), breed) {
        value = BreedPhotoState()
        value = BreedPhotoState(photo = BreedPhotos.load(context, breed), loading = false)
    }
}
