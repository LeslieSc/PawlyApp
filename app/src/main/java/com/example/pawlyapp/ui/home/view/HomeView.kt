package com.example.pawlyapp.ui.home.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.home.model.PetsHomeUiState
import com.example.pawlyapp.ui.home.model.Walk
import com.example.pawlyapp.ui.home.model.walkPhoto
import com.example.pawlyapp.ui.home.viewmodel.PetsHomeViewModel
import com.example.pawlyapp.ui.theme.PawlyDarkBackground
import com.example.pawlyapp.ui.theme.PawlyWhite
import kotlin.math.abs

/**
 * Vista principal de Home (PetsHomeView).
 * El panel usa [PullToRefreshBox] y [SnackbarHost] sin ocultar los paseos al actualizar.
 */
@Composable
internal fun PetsHomeView(viewModel: PetsHomeViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // La misma pestaña puede volver a mostrarse después de que el dueño cambie una foto.
    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onVisible()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    HomeDashboard(uiState, viewModel::refreshPetsHome, viewModel::clearRefreshError)
}

/** Ordena las secciones del panel y abre su historial dentro de la pestaña Inicio. */
@Composable
internal fun HomeDashboard(
    state: PetsHomeUiState,
    onRefresh: () -> Unit,
    onErrorShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    val carouselState = rememberLazyListState()
    val dashboardState = rememberLazyListState()
    val historyState = rememberLazyListState()
    // Estado del Snackbar para mostrar errores de actualización sin bloquear la UI
    val snackbarHostState = remember { SnackbarHostState() }
    val photosById = remember(state.pets) { state.pets.associate { it.id to it.fotoPerfil } }

    // Observa si ocurre un error durante el Pull-to-Refresh para mostrar el Snackbar requerido
    LaunchedEffect(state.refreshError) {
        state.refreshError?.let { message ->
            snackbarHostState.showSnackbar(message)
            onErrorShown()
        }
    }
    // Un paseo nuevo se inserta al principio. Al volver del historial se conserva el carrusel.
    LaunchedEffect(state.walks.firstOrNull()?.id) {
        if (state.walks.isNotEmpty()) carouselState.scrollToItem(0)
    }
    BackHandler(enabled = showHistory) { showHistory = false }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // PullToRefreshBox de Material 3 permite detectar el gesto de arrastrar hacia abajo para refrescar.
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 560.dp).fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("contenido-inicio"),
                // El historial abre arriba y volver conserva la posición anterior del panel.
                state = if (showHistory) historyState else dashboardState,
                contentPadding = PaddingValues(start = 18.dp, top = 16.dp, end = 18.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showHistory) {
                    item("titulo-historial") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showHistory = false }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Inicio")
                            }
                            SectionTitle("Historial de paseos")
                        }
                    }
                    items(state.walks, key = { it.id }) { walk ->
                        WalkCard(walk, walkPhoto(walk, photosById), Modifier.fillMaxWidth())
                    }
                    if (state.walks.isEmpty()) item("historial-vacio") { WalksEmptyState() }
                } else {
                    // Encabezado
                    item("encabezado") { HomeHeader(state) }
                    item("actividad") { WeeklyActivityCard(state.activity) }
                    // Paseos recientes
                    item("paseos") {
                        RecentWalks(
                            state.walks.take(7), photosById, carouselState,
                            onHistory = { showHistory = true }
                        )
                    }
                    // Consejos
                    item("consejo") { DailyTipCard(state.tip) }
                }
            }
        }
        // Host del Snackbar posicionado en la parte inferior para mostrar errores de actualización sin afectar el contenido
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

/** Encabezado compacto con el nombre de la sesión y la foto elegida por el ViewModel. */
@Composable
private fun HomeHeader(state: PetsHomeUiState) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(
                "Pawly", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                color = colors.homeTitleColor, modifier = Modifier.semantics { heading() }
            )
            HomeSubtitle(
                "Actividad y consejos para tus mascotas",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        // Los colores de contenedor y contenido vienen juntos del tema para respetar ambos modos.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer
        ) {
            Box {
                Icon(
                    Icons.Default.Pets, null,
                    Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 79.dp).size(24.dp).rotate(-23f),
                    tint = colors.primary.copy(alpha = 0.16f)
                )
                Icon(
                    Icons.Default.Pets, null,
                    Modifier.align(Alignment.BottomEnd).padding(bottom = 4.dp, end = 66.dp).size(18.dp).rotate(17f),
                    tint = colors.primary.copy(alpha = 0.15f)
                )
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            state.ownerName?.let { "Hola, $it" } ?: "Hola",
                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                            color = colors.homeTitleColor
                        )
                        HomeSubtitle("Cada huellita cuenta", style = MaterialTheme.typography.bodyMedium)
                    }
                    HomePetPhoto(
                        state.headerPet?.fotoPerfil,
                        state.headerPet?.nombre,
                        Modifier.size(62.dp),
                        CircleShape
                    )
                }
            }
        }
    }
}

/** El carrusel muestra una parte de la tarjeta siguiente y el historial conserva todos los paseos. */
@Composable
private fun RecentWalks(
    walks: List<Walk>,
    photosById: Map<String, String?>,
    state: LazyListState,
    onHistory: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Paseos recientes", Modifier.weight(1f))
            if (walks.isNotEmpty()) {
                TextButton(onClick = onHistory) {
                    Text("Ver historial")
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward, null,
                        Modifier.padding(start = 3.dp).size(16.dp)
                    )
                }
            }
        }
        // F11 - Mostrar estado vacío cuando no hay paseos
        if (walks.isEmpty()) {
            WalksEmptyState()
            return
        }
        // El relleno final deja al último paseo alinearse igual que los anteriores.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val peek = if (walks.size > 1 && maxWidth > 180.dp) 30.dp else 0.dp
            LazyRow(
                modifier = Modifier.testTag("carrusel-inicio"),
                state = state,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = peek),
                flingBehavior = rememberSnapFlingBehavior(state, snapPosition = SnapPosition.Start)
            ) {
                items(walks, key = { it.id }) { walk ->
                    WalkCard(walk, walkPhoto(walk, photosById), Modifier.width(maxWidth - peek))
                }
            }
        }
        if (walks.size > 1) {
            CarouselPosition(state, walks.size)
        }
    }
}

/** Marca la tarjeta más cercana al inicio del carrusel, incluso durante el desplazamiento. */
@Composable
private fun CarouselPosition(state: LazyListState, count: Int) {
    val position by remember(state, count) {
        derivedStateOf {
            val layout = state.layoutInfo
            val nearest = layout.visibleItemsInfo.minByOrNull { abs(it.offset - layout.viewportStartOffset) }
            (nearest?.index ?: state.firstVisibleItemIndex).coerceIn(0, count - 1)
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp).semantics {
            contentDescription = "Paseo ${position + 1} de $count"
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        repeat(count) { index ->
            val selected = position == index
            val width by animateDpAsState(if (selected) 18.dp else 6.dp, label = "Indicador del paseo")
            Box(
                Modifier.width(width).height(6.dp).background(
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    CircleShape
                )
            )
        }
    }
}

/** Conserva una jerarquía de títulos legible en pantalla y con TalkBack. */
@Composable
internal fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title, modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.homeTitleColor
    )
}

/** El fondo del tema activo distingue el modo elegido en Pawly, incluso si difiere del sistema. */
internal val ColorScheme.homeTitleColor: Color
    get() = if (background == PawlyDarkBackground) PawlyWhite else Color.Black

/** Conserva el tamaño de cada subtítulo y utiliza el morado del tema activo. */
@Composable
internal fun HomeSubtitle(text: String, style: TextStyle) {
    Text(text, style = style, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
}
