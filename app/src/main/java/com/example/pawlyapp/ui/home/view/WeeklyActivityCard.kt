package com.example.pawlyapp.ui.home.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pawlyapp.ui.home.model.DailySteps
import com.example.pawlyapp.ui.home.model.WeeklyActivity
import java.text.NumberFormat
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.pow

private val Spanish = Locale.forLanguageTag("es-MX")

/** Presenta los pasos diarios y los totales que el ViewModel calcula a partir de Tracker. */
@Composable
internal fun WeeklyActivityCard(activity: WeeklyActivity) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(11.dp), color = colors.primaryContainer) {
                    Icon(
                        Icons.Default.BarChart, null, Modifier.padding(8.dp).size(19.dp), tint = colors.primary
                    )
                }
                Column {
                    SectionTitle("Actividad semanal")
                    HomeSubtitle(
                        "Pasos durante los últimos 7 días",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            WeeklyStepsChart(activity.days)
            HorizontalDivider(color = colors.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WeeklyMetric("Últimos 7 días", "${formatHomeNumber(activity.totalSteps)} pasos", Modifier.weight(1f))
                WeeklyMetric("Paseos realizados", formatHomeNumber(activity.walkCount.toLong()), Modifier.weight(1f))
            }
        }
    }
}

/** Dibuja barras proporcionales bajo una escala compartida, con la última columna reservada para hoy. */
@Composable
private fun WeeklyStepsChart(days: List<DailySteps>) {
    val colors = MaterialTheme.colorScheme
    val scale = stepScale(days.maxOfOrNull(DailySteps::steps) ?: 0L)
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val segments = days.map { day ->
        key(day.date) {
            // La altura se anima al recibir pasos nuevos. El divisor nunca es cero.
            animateFloatAsState(
                if (visible) (day.steps.toDouble() / scale.coerceAtLeast(1)).toFloat() else 0f,
                animationSpec = tween(durationMillis = 400),
                label = "Pasos del día"
            ).value
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.width(35.dp).height(103.dp),
                verticalArrangement = if (scale > 0L) Arrangement.SpaceBetween else Arrangement.Bottom
            ) {
                if (scale > 0L) {
                    AxisLabel(compactAxis(scale))
                    AxisLabel(compactAxis(scale / 2))
                }
                AxisLabel("0")
            }
            Box(Modifier.weight(1f).height(103.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val slot = size.width / days.size.coerceAtLeast(1)
                    val barWidth = (slot * 0.55f).coerceAtMost(24.dp.toPx())
                    val baseline = size.height - 1.dp.toPx()
                    // Las guías comparten el mismo eje que las barras, incluso en el tema oscuro.
                    if (scale > 0L) {
                        for (line in 0..1) {
                            val y = (baseline / 2) * line + 1.dp.toPx()
                            drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                    }
                    drawLine(
                        colors.outlineVariant, Offset(0f, baseline),
                        Offset(size.width, baseline), 1.dp.toPx()
                    )
                    days.forEachIndexed { index, day ->
                        val barX = slot * (index + 0.5f) - barWidth / 2
                        val today = index == days.lastIndex
                        if (segments[index] > 0f) {
                            val height = (baseline - 1.dp.toPx()) * segments[index].coerceIn(0f, 1f)
                            drawRoundRect(
                                color = if (today) colors.primary else colors.primary.copy(alpha = 0.56f),
                                topLeft = Offset(barX, baseline - height),
                                size = Size(barWidth, height),
                                cornerRadius = CornerRadius((barWidth / 2).coerceAtMost(height / 2))
                            )
                        } else if (today && day.steps == 0L) {
                            // La marca de hoy se distingue aunque el total sea cero.
                            drawLine(
                                colors.primary, Offset(barX, baseline), Offset(barX + barWidth, baseline),
                                2.dp.toPx()
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.padding(start = 35.dp)) {
            days.forEachIndexed { index, day ->
                val today = index == days.lastIndex
                val label = day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Spanish).trimEnd('.')
                val fullDay = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Spanish)
                Text(
                    label,
                    Modifier.weight(1f).clearAndSetSemantics {
                        contentDescription = if (today) "Hoy, $fullDay, ${day.steps} pasos"
                        else "$fullDay, ${day.steps} pasos"
                    },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (today) colors.primary else colors.onSurfaceVariant,
                    fontWeight = if (today) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

/** Redondea el tope a un intervalo par para que la guía intermedia tenga un valor entero. */
private fun stepScale(maximum: Long): Long {
    if (maximum == 0L) return 0L
    val magnitude = 10.0.pow(log10(maximum.toDouble()).toInt())
    val interval = magnitude.coerceAtLeast(2.0)
    return (ceil(maximum / interval) * interval).toLong()
}

/** Las cantidades grandes caben en el eje sin ocupar espacio de las siete barras. */
private fun compactAxis(value: Long): String = when {
    value >= 1_000_000 -> shortNumber(value / 1_000_000.0) + "M"
    value >= 1_000 -> shortNumber(value / 1_000.0) + "k"
    else -> value.toString()
}

private fun shortNumber(value: Double): String =
    NumberFormat.getNumberInstance(Spanish).apply { maximumFractionDigits = 1 }.format(value)

@Composable
private fun AxisLabel(label: String) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Usa el mismo formato numérico para el total y las tarjetas del historial. */
internal fun formatHomeNumber(value: Long): String = NumberFormat.getIntegerInstance(Spanish).format(value)

@Composable
private fun WeeklyMetric(label: String, value: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        HomeSubtitle(label, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
