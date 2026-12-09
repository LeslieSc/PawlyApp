
package com.example.pawlyapp.ui.tracker.storage

import android.content.Context

import com.example.pawlyapp.ui.home.model.Walk
import com.example.pawlyapp.ui.tracker.homeTracker.model.WalkPoint
import com.example.pawlyapp.ui.tracker.reminders.ReminderPet
import com.example.pawlyapp.ui.tracker.reminders.WalkReminderRepository
import com.example.pawlyapp.ui.tracker.service.WalkSessionState

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import org.json.JSONArray
import org.json.JSONObject

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ========================================
// ALMACENAMIENTO DE PASEOS
// ========================================

object WalkStorage {

    private const val PREFS_NAME = "pawly_walk_storage"
    private const val WALKS_KEY = "saved_walks"

    // Avisar a Home cuando se guarde un paseo
    private val _updates = MutableStateFlow(0)

    val updates = _updates.asStateFlow()

    // ====================================
    // OBTENER ALMACENAMIENTO
    // ====================================

    private fun getPreferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    // ====================================
    // LEER JSON GUARDADO
    // ====================================

    private fun readJsonArray(context: Context): JSONArray {

        val savedText = getPreferences(context)
            .getString(WALKS_KEY, "[]") ?: "[]"

        return try {
            JSONArray(savedText)
        } catch (e: Exception) {
            JSONArray()
        }
    }

    // ====================================
    // GUARDAR PASEO FINALIZADO
    // ====================================

    @Synchronized
    fun saveWalk(
        context: Context,
        session: WalkSessionState
    ) {
        persistWalk(context, session)
    }

    @Synchronized
    internal fun recordReminderWalk(context: Context, pet: ReminderPet, occurrence: String, account: String): Boolean =
        persistWalk(context, WalkSessionState(isFinished = true), pet, occurrence, account)

    private fun persistWalk(
        context: Context,
        session: WalkSessionState,
        pet: ReminderPet? = null,
        occurrence: String? = null,
        account: String? = null
    ): Boolean {

        // Solo guardar paseos terminados
        if (!session.isFinished) return false
        val previousWalks = readJsonArray(context)
        if (occurrence != null && (0 until previousWalks.length()).any {
                previousWalks.optJSONObject(it)?.optString("reminderOccurrence") == occurrence
            }) return true

        // Calcular duracion en minutos
        val durationMinutes = if (occurrence != null) 0 else maxOf(
            1,
            ((session.elapsedSeconds + 59L) / 60L).toInt()
        )

        // Fecha del paseo
        val dateFormat = SimpleDateFormat(
            "dd/MM/yyyy",
            Locale("es", "MX")
        )

        val dateText = dateFormat.format(Date())

        // ====================================
        // GUARDAR COORDENADAS DEL RECORRIDO
        // ====================================

        val routeArray = JSONArray()

        session.route.forEach { point ->

            val pointJson = JSONObject().apply {

                put("latitude", point.latitude)

                put("longitude", point.longitude)

                put(
                    "startsNewSegment",
                    point.startsNewSegment
                )
            }

            routeArray.put(pointJson)
        }

        // ====================================
        // CREAR REGISTRO DEL PASEO
        // ====================================

        val walkJson = JSONObject().apply {

            // Identificador unico
            put(
                "id",
                UUID.randomUUID().hashCode() and Int.MAX_VALUE
            )

            // Nombre temporal de la mascota
            put("petName", pet?.name ?: "Mi mascota")
            if (occurrence != null) {
                put("petId", pet?.id)
                put("reminderOccurrence", occurrence)
                put("reminderAccount", account)
            }

            // Fecha
            put("date", dateText)

            // Pasos registrados
            put("steps", session.steps)

            // Duracion
            put("durationMin", durationMinutes)

            put("durationText", if (occurrence == null) "$durationMinutes min" else "Paseo confirmado")

            // Distancia recorrida
            put("distanceKm", session.distanceKm)

            // Imagen opcional
            put("image", "")

            // Coordenadas del trayecto
            put("route", routeArray)
        }

        // ====================================
        // CONSERVAR PASEOS ANTERIORES
        // ====================================

        val updatedWalks = JSONArray()

        // Agregar primero el paseo nuevo
        updatedWalks.put(walkJson)

        // Agregar el historial anterior
        for (i in 0 until previousWalks.length()) {

            updatedWalks.put(
                previousWalks.get(i)
            )
        }

        // ====================================
        // GUARDAR EN EL TELEFONO
        // ====================================

        val editor = getPreferences(context)
            .edit()
            .putString(
                WALKS_KEY,
                updatedWalks.toString()
            )
        if (occurrence == null) editor.apply() else if (!editor.commit()) return false

        // Avisar a Home que hay cambios
        _updates.value = _updates.value + 1
        return true
    }

    // ====================================
    // OBTENER PASEOS GUARDADOS
    // ====================================

    fun getSavedWalks(
        context: Context
    ): List<Walk> {

        val result = mutableListOf<Walk>()

        val savedWalks = readJsonArray(context)
        val account = WalkReminderRepository.account(context)

        for (i in 0 until savedWalks.length()) {

            val json = savedWalks.optJSONObject(i)
                ?: continue

            if (json.has("reminderAccount") && json.optString("reminderAccount") != account) continue
            val walk = Walk(

                id = json.optInt("id"),

                petName = json.optString(
                    "petName",
                    "Mi mascota"
                ),

                date = json.optString("date"),

                steps = json.optInt("steps"),

                durationMin = json.optInt(
                    "durationMin"
                ),

                durationText = json.optString(
                    "durationText"
                ),

                distanceKm = json.optDouble(
                    "distanceKm"
                ),

                image = json.optString("image"),
                // Los recordatorios ya guardan este ID. Los paseos sin vínculo se leen igual.
                petId = json.optString("petId").takeIf { !json.isNull("petId") && it.isNotBlank() }
            )

            result.add(walk)
        }

        return result
    }

    // ====================================
    // OBTENER RECORRIDO DE UN PASEO
    // ====================================

    fun getSavedRoute(
        context: Context,
        walkId: Int
    ): List<WalkPoint> {

        val walksArray = readJsonArray(context)

        for (i in 0 until walksArray.length()) {

            val walkJson =
                walksArray.optJSONObject(i)
                    ?: continue

            // Buscar el paseo por su ID
            if (walkJson.optInt("id") != walkId) {
                continue
            }

            // Obtener las coordenadas
            val routeArray =
                walkJson.optJSONArray("route")
                    ?: return emptyList()

            val points = mutableListOf<WalkPoint>()

            for (j in 0 until routeArray.length()) {

                val point =
                    routeArray.optJSONObject(j)
                        ?: continue

                points.add(
                    WalkPoint(

                        latitude = point.optDouble(
                            "latitude"
                        ),

                        longitude = point.optDouble(
                            "longitude"
                        ),

                        startsNewSegment =
                            point.optBoolean(
                                "startsNewSegment"
                            )
                    )
                )
            }

            return points
        }

        return emptyList()
    }
}
