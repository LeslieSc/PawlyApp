package com.example.pawlyapp.ui.breeds.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pawlyapp.ui.breeds.model.FotoRaza
import com.example.pawlyapp.ui.breeds.model.RazaPerro
import com.example.pawlyapp.ui.breeds.network.BreedPhotos
import com.example.pawlyapp.ui.breeds.network.BreedsCatalog
import com.example.pawlyapp.ui.breeds.viewmodel.BreedsViewModel
import com.example.pawlyapp.ui.theme.PawlyDarkBackground
import com.example.pawlyapp.ui.theme.PawlyWhite
import java.time.LocalDate

private const val All = "Todos"
private val sizeOrder = listOf("Pequeño", "Mediano", "Grande", "Variable")
private val careOrder = listOf("Bajo", "Medio", "Alto")

@Composable
fun BreedsView(
    onBack: (() -> Unit)? = null,
    viewModel: BreedsViewModel = catalogViewModel()
) {
    val catalog by viewModel.catalog.collectAsState()
    val breeds by viewModel.breeds.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val selectedSize by viewModel.selectedSize.collectAsState()
    val selectedCare by viewModel.selectedCareLevel.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    var openBreedId by rememberSaveable { mutableStateOf<Int?>(null) }
    val openBreed = catalog.firstOrNull { it.id == openBreedId }
    val today = LocalDate.now().toEpochDay()
    val featured by produceState<Pair<RazaPerro, FotoRaza>?>(null, catalog, today) {
        value = null
        val rotation = catalog.sortedBy { it.id }
        if (rotation.isNotEmpty()) {
            val start = Math.floorMod(today, rotation.size.toLong()).toInt()
            for (offset in rotation.indices) {
                val breed = rotation[(start + offset) % rotation.size]
                val photo = BreedPhotos.load(context, breed) ?: continue
                value = breed to photo
                break
            }
        }
    }

    BackHandler(enabled = openBreed != null) { openBreedId = null }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (openBreed != null) {
            BreedDetail(openBreed, onBack = { openBreedId = null })
        } else {
            val size = selectedSize ?: All
            val care = selectedCare ?: All
            val filtering = query.isNotBlank() || size != All || care != All
            val sizes = remember(catalog) { filterOptions(sizeOrder, catalog.map { it.tamano }) }
            val careLevels = remember(catalog) {
                filterOptions(careOrder, catalog.map { it.nivelCuidado })
            }
            val daily = featured
            val open: (RazaPerro) -> Unit = { breed ->
                focusManager.clearFocus()
                openBreedId = breed.id
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ExploreHeading(onBack)
                        BreedSearch(
                            query = query,
                            onQueryChange = viewModel::onSearchQueryChanged,
                            onSearch = { focusManager.clearFocus() }
                        )
                        if (catalog.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(listOf(All) + sizes, key = { it }) { option ->
                                    FilterChip(
                                        selected = option == size,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.onSizeFilterChanged(option)
                                        },
                                        label = { Text(option) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    isLoading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    error != null -> item(span = { GridItemSpan(maxLineSpan) }) {
                        CatalogMessage(
                            message = error.orEmpty(),
                            actionLabel = "Reintentar",
                            onAction = viewModel::fetchBreeds
                        )
                    }

                    else -> {
                        if (!filtering && daily != null) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                FeaturedBreedCard(daily.first, daily.second, onClick = { open(daily.first) })
                            }
                        }
                        if (catalog.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (filtering) "Resultados" else "Catálogo",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        Text(
                                            if (breeds.size == 1) "1 raza" else "${breeds.size} razas",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    CareFilter(care, careLevels) { option ->
                                        focusManager.clearFocus()
                                        viewModel.onCareLevelFilterChanged(option)
                                    }
                                }
                            }
                        }
                        if (breeds.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                if (filtering) {
                                    CatalogMessage(
                                        "No encontramos razas con esa búsqueda o filtros.",
                                        "Limpiar filtros",
                                        viewModel::clearSearch
                                    )
                                } else {
                                    CatalogMessage("El catálogo está vacío.", "Actualizar", viewModel::fetchBreeds)
                                }
                            }
                        }
                        items(breeds, key = { it.id }) { breed ->
                            BreedCard(breed, onClick = { open(breed) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun catalogViewModel(): BreedsViewModel {
    val context = LocalContext.current.applicationContext
    val factory = remember(context) {
        viewModelFactory {
            initializer { BreedsViewModel(BreedsCatalog(context.assets)::load) }
        }
    }
    return viewModel(factory = factory)
}

private fun filterOptions(order: List<String>, values: List<String>): List<String> {
    val available = values.filter(String::isNotBlank).distinct()
    return order.filter { it in available } + (available - order.toSet()).sorted()
}

@Composable
private fun ExploreHeading(onBack: (() -> Unit)?) {
    // Sigue el tema activo de Pawly, aunque sea distinto al modo del dispositivo.
    val titleColor = if (MaterialTheme.colorScheme.background == PawlyDarkBackground) PawlyWhite else Color.Black
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Explora razas",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "Descubre algo nuevo de cada huellita",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BreedSearch(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Buscar razas") },
        placeholder = { Text("Nombre, origen o personalidad") },
        leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                }
            }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun CareFilter(selected: String, levels: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
            Text(if (selected == All) "Cuidados" else "Cuidado ${selected.lowercase()}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf(All) + levels).forEach { option ->
                DropdownMenuItem(
                    text = { Text(if (option == All) "Todos los cuidados" else option) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun BreedCard(breed: RazaPerro, onClick: () -> Unit) {
    val image by rememberBreedPhoto(breed)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        BreedPhoto(
            name = breed.nombre,
            photo = image.photo,
            loading = image.loading,
            modifier = Modifier.fillMaxWidth().aspectRatio(1.2f),
            decorative = true
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                breed.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                breed.origen,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BreedTag(breed.tamano)
        }
    }
}

@Composable
private fun FeaturedBreedCard(breed: RazaPerro, photo: FotoRaza, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        BreedPhoto(
            name = breed.nombre,
            photo = photo,
            modifier = Modifier.fillMaxWidth().aspectRatio(2.15f),
            decorative = true
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Raza del día", style = MaterialTheme.typography.labelLarge)
                Text(breed.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.padding(9.dp))
            }
        }
    }
}

@Composable
private fun CatalogMessage(message: String, actionLabel: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = onAction) { Text(actionLabel) }
    }
}
