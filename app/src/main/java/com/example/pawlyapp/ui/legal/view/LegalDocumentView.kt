package com.example.pawlyapp.ui.legal.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pawlyapp.ui.components.PawLoader
import com.example.pawlyapp.ui.legal.model.LegalDocument
import com.example.pawlyapp.ui.legal.model.LegalDocumentUiState
import com.example.pawlyapp.ui.legal.model.legalParagraphs
import com.example.pawlyapp.ui.legal.viewmodel.LegalDocumentViewModel
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pantalla reutilizable para Términos y condiciones y Aviso de privacidad. */
@Composable
fun LegalDocumentView(
    onBack: () -> Unit,
    // Fuera del Scaffold de pestañas (Registro) la pantalla respeta la barra de estado por sí misma.
    padStatusBar: Boolean = true,
    viewModel: LegalDocumentViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().then(if (padStatusBar) Modifier.statusBarsPadding() else Modifier)) {
            TextButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Volver")
            }
            when (val current = state) {
                LegalDocumentUiState.Loading -> CenteredMessage(title = viewModel.type?.label ?: "Documento legal") {
                    PawLoader(size = 120.dp)
                    Text("Cargando documento…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                is LegalDocumentUiState.Loaded -> LegalDocumentContent(current.document)
                LegalDocumentUiState.NotPublished -> CenteredMessage(title = "Documento aún no publicado") {
                    Text(
                        "Pawly todavía no ha publicado este documento. Vuelve a consultarlo más tarde.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LegalDocumentUiState.Unavailable -> CenteredMessage(title = "Documento no disponible") {
                    Text(
                        "Esta versión de la app no tiene configurada la conexión con Pawly.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LegalDocumentUiState.ConnectionError -> CenteredMessage(title = "No pudimos cargar el documento") {
                    Text(
                        "Revisa tu conexión e inténtalo de nuevo.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = viewModel::load) { Text("Reintentar") }
                }
            }
        }
    }
}

@Composable
private fun LegalDocumentContent(document: LegalDocument) {
    val paragraphs = remember(document.contenido) { legalParagraphs(document.contenido) }
    val date = remember(document.fechaActualizacion) { formatLegalDate(document.fechaActualizacion) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                document.titulo,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                listOfNotNull("Versión ${document.version}", date?.let { "Actualizado el $it" }).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        items(paragraphs) { paragraph ->
            Text(paragraph, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun CenteredMessage(title: String, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

/** La fecha se guarda como día de calendario en UTC (ej. 9 nov 2026). */
internal fun formatLegalDate(iso: String?): String? = iso?.let {
    runCatching {
        OffsetDateTime.parse(it).withOffsetSameInstant(ZoneOffset.UTC)
            .format(DateTimeFormatter.ofPattern("d MMM uuuu", Locale.forLanguageTag("es-MX")))
    }.getOrNull()
}
