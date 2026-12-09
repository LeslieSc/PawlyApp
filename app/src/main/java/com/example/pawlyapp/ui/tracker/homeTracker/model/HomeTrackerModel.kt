
package com.example.pawlyapp.ui.tracker.homeTracker.model

import com.example.pawlyapp.ui.auth.network.PawlyPet

enum class TrackerMapType {
    STANDARD,
    SATELLITE,
    HYBRID,
    TERRAIN
}

// Cada punto registrado durante el paseo
data class WalkPoint(
    val latitude: Double,
    val longitude: Double,
    val startsNewSegment: Boolean = false
)

data class HomeTrackerModel(
    val pets: List<PawlyPet> = emptyList(),
    val selectedPet: PawlyPet? = null,
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,

    val elapsedSeconds: Long = 0L,
    val distanceKm: Double = 0.0,
    val steps: Int = 0,

    // Coordenadas del recorrido
    val route: List<WalkPoint> = emptyList(),

    val selectedMapType: TrackerMapType = TrackerMapType.STANDARD,
    val showMapOptions: Boolean = false,
    val is3DMode: Boolean = false,

    val latitude: Double? = null,
    val longitude: Double? = null
)