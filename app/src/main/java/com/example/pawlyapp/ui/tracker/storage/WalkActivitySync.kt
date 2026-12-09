package com.example.pawlyapp.ui.tracker.storage

import android.content.Context
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyGraphQl
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPet
import com.example.pawlyapp.ui.home.model.Walk
import java.time.Instant
import java.time.ZoneOffset
import com.example.pawlyapp.ui.auth.network.PawlySession
import com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object WalkActivitySync {
    private val mutex = Mutex()

    suspend fun upload(context: Context, session: PawlySession) = mutex.withLock {
        val preferences = SessionPreferences(context)
        if (preferences.pawlySession()?.usuario?.id != session.usuario.id) return@withLock
        val account = WalkReminderRepository.account(context) ?: return@withLock
        for (walk in WalkStorage.pending(context, account)) {
            if (preferences.pawlySession()?.usuario?.id != session.usuario.id) return@withLock
            try {
                PawlyGraphQl.request(
                    "mutation PaseoAndroid(\$input:RegistrarActividadInput!) { registrarActividad(input:\$input) { id } }",
                    "registrarActividad", JsonObject::class.java, session.token,
                    mapOf("input" to mapOf(
                        "registroOrigen" to walk.id, "perroId" to walk.petId, "fecha" to walk.date,
                        "pasos" to walk.steps, "distancia" to walk.distance, "tiempoActividad" to walk.minutes
                    ))
                )
                WalkStorage.markSynced(context, walk.id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // El paseo queda en el dispositivo para el siguiente intento con el mismo UUID.
            }
        }
    }

    private data class Activity(
        val id: String,
        val registroOrigen: String?,
        val fecha: String,
        val pasos: Int,
        val distancia: Double,
        val tiempoActividad: Int
    )

    // El servidor comparte las métricas. El recorrido GPS sigue en el teléfono que lo registró.
    suspend fun download(session: PawlySession, pets: List<DogIdPet>): List<Walk> = pets.flatMap { pet ->
        val history = PawlyGraphQl.request(
            "query ActividadAndroid(\$id:ID!) { listarActividadPorPerro(perroId:\$id) { id registroOrigen fecha pasos distancia tiempoActividad } }",
            "listarActividadPorPerro", Array<Activity>::class.java, session.token,
            mapOf("id" to pet.id)
        )
        history.map { activity ->
            val date = runCatching {
                val timestamp = activity.fecha.toLongOrNull()?.let(Instant::ofEpochMilli) ?: Instant.parse(activity.fecha)
                val utc = timestamp.atOffset(ZoneOffset.UTC)
                // Una fecha sin hora se almacena a medianoche UTC y debe conservar ese día.
                if (utc.toLocalTime() == java.time.LocalTime.MIDNIGHT) utc.toLocalDate().toString()
                else utc.toString()
            }.getOrDefault(activity.fecha)
            Walk(
                id = activity.id.hashCode() or Int.MIN_VALUE,
                petName = pet.nombre,
                date = date,
                steps = activity.pasos,
                durationMin = activity.tiempoActividad,
                durationText = "${activity.tiempoActividad} min",
                distanceKm = activity.distancia,
                image = "",
                petId = pet.id,
                trackingId = activity.registroOrigen
            )
        }
    }
}
