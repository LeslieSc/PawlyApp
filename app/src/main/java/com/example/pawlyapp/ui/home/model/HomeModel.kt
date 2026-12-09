package com.example.pawlyapp.ui.home.model

import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPet
import java.time.LocalDate
import java.time.ZoneId

/** Paseo del historial. Los registros normales de Tracker aún pueden llegar sin mascota vinculada. */
data class Walk(
    val id: Int,
    val petName: String,
    val date: String,
    val steps: Int,
    val durationMin: Int,
    val durationText: String,
    val distanceKm: Double,
    val image: String,
    val petId: String? = null,
    val trackingId: String? = null
)

data class Tip(
    val id: Int,
    val title: String,
    val category: String,
    val content: String,
    val image: String,
    val publishedAt: String
)

data class PetsHomeResponse(
    val walks: List<Walk>,
    val tips: List<Tip>
)

/**
 * Estado de la UI para la pantalla principal (Home).
 * Reúne la sesión visible, el historial de Tracker y los cálculos listos para la vista.
 * Una falla de conexión en las fotos no impide consultar la actividad o el consejo local.
 */
internal data class PetsHomeUiState(
    val ownerName: String? = null,
    val pets: List<DogIdPet> = emptyList(),
    val headerPet: DogIdPet? = null,
    // Indica si se está ejecutando la acción de actualización manual mediante Pull-to-Refresh.
    val isRefreshing: Boolean = false,
    // Mensaje de error para el Pull-to-Refresh (se muestra mediante Snackbar sin borrar los datos previos).
    val refreshError: String? = null,
    val walks: List<Walk> = emptyList(),
    val activity: WeeklyActivity = weeklyActivity(emptyList(), LocalDate.now(), ZoneId.systemDefault()),
    val tip: DailyCareTip? = null
)

/** Consejo local con su categoría y una referencia consultable. */
internal data class DailyCareTip(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val source: String
)
