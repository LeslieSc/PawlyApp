package com.example.pawlyapp.ui.health.homeHealth.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize

/** Reutiliza el lienzo para las dos firmas y conserva el título veterinario por defecto. */
@Composable
internal fun SignatureDialog(
    initialStrokes: List<List<Offset>>,
    onDismiss: () -> Unit,
    title: String = "Firma del veterinario",
    onSave: (List<List<Offset>>) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>().apply { addAll(initialStrokes) } }
    val currentStroke = remember { mutableStateListOf<Offset>() }
    var invalid by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Dibuja la firma con el dedo. Se guardará como imagen manuscrita.")
                Canvas(
                    Modifier.fillMaxWidth()
                        .aspectRatio(2f)
                        .clip(shape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, shape)
                        .semantics { contentDescription = "Área de firma manuscrita" }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = {
                                    currentStroke.clear()
                                    currentStroke.add(it.normalized(size))
                                    invalid = false
                                },
                                onDragEnd = {
                                    if (currentStroke.size > 1) strokes.add(currentStroke.toList())
                                    currentStroke.clear()
                                },
                                onDragCancel = { currentStroke.clear() },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val point = change.position.normalized(size)
                                    if (point != currentStroke.lastOrNull()) currentStroke.add(point)
                                }
                            )
                        }
                ) {
                    (strokes + listOf(currentStroke)).forEach { stroke ->
                        for (index in 1 until stroke.size) {
                            val start = stroke[index - 1]
                            val end = stroke[index]
                            drawLine(
                                color = colors.onSurface,
                                start = Offset(start.x * size.width, start.y * size.height),
                                end = Offset(end.x * size.width, end.y * size.height),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
                if (invalid) Text("Dibuja la firma antes de guardarla.", color = colors.error)
                TextButton(onClick = {
                    strokes.clear()
                    currentStroke.clear()
                    invalid = false
                }) { Text("Limpiar") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (strokes.isEmpty()) invalid = true else onSave(strokes.toList())
            }) { Text("Guardar firma") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun Offset.normalized(size: IntSize) = Offset(
    (x / size.width).coerceIn(0f, 1f),
    (y / size.height).coerceIn(0f, 1f)
)
