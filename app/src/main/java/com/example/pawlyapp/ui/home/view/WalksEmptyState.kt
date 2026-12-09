package com.example.pawlyapp.ui.home.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Estado compacto de F11 para el historial vacío del panel. */
@Composable
fun WalksEmptyState(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ILUSTRACION DE HUELLA
            Canvas(Modifier.size(36.dp)) {
                val width = size.width
                val height = size.height
                // Almohadilla principal
                drawCircle(colors.primary, width * 0.21f, Offset(width * 0.50f, height * 0.63f))
                // Dedos de la huella
                val toes = listOf(
                    Offset(width * 0.24f, height * 0.40f),
                    Offset(width * 0.41f, height * 0.23f),
                    Offset(width * 0.62f, height * 0.23f),
                    Offset(width * 0.79f, height * 0.40f)
                )
                toes.forEach { position ->
                    drawCircle(colors.primary, width * 0.095f, position)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // TITULO
                Text("Aún no hay paseos", fontWeight = FontWeight.Bold, color = colors.homeTitleColor)
                // DESCRIPCION
                Text(
                    "Tus próximas aventuras aparecerán aquí",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                )
            }
        }
    }
}
