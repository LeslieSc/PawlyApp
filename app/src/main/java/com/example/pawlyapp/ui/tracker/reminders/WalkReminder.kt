package com.example.pawlyapp.ui.tracker.reminders

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

internal data class ReminderPet(val id: String, val name: String)

internal data class WalkReminder(
    val account: String,
    val pet: ReminderPet,
    val hour: Int,
    val minute: Int,
    val days: Set<DayOfWeek>,
    val enabled: Boolean = true,
    val id: String = UUID.randomUUID().toString(),
    val nextAt: Long? = null,
    val activeOccurrence: Long? = null,
    val snoozedUntil: Long? = null
) {
    fun nextAfter(now: Instant, zone: ZoneId): Long {
        val today = now.atZone(zone).toLocalDate()
        val time = LocalTime.of(hour, minute)
        return (0L..7L).asSequence()
            .map(today::plusDays)
            .filter { it.dayOfWeek in days }
            .map { ZonedDateTime.of(it, time, zone).toInstant() }
            .first { it > now }
            .toEpochMilli()
    }
}
