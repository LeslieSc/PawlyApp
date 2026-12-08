package com.example.pawlyapp.ui.tracker.reminders

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

class WalkReminderTest {
    @Test
    fun afterTheSelectedMinuteUsesTheNextSelectedDay() {
        val reminder = reminder(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), 9)
        val next = reminder.nextAfter(Instant.parse("2026-12-07T15:00:00Z"), ZoneId.of("America/Mexico_City"))
        assertEquals(Instant.parse("2026-12-11T15:00:00Z").toEpochMilli(), next)
    }

    @Test
    fun repeatedHourRunsOnlyOnce() {
        val reminder = reminder(setOf(DayOfWeek.SUNDAY), 1)
        val next = reminder.nextAfter(Instant.parse("2026-11-01T05:30:00Z"), ZoneId.of("America/New_York"))
        assertEquals(Instant.parse("2026-11-08T06:30:00Z").toEpochMilli(), next)
    }

    @Test
    fun missingHourOnDaylightChangeUsesTheNextValidTimeSameDay() {
        val reminder = reminder(setOf(DayOfWeek.SUNDAY), 2)
        val next = reminder.nextAfter(Instant.parse("2026-03-08T06:00:00Z"), ZoneId.of("America/New_York"))
        assertEquals(Instant.parse("2026-03-08T07:30:00Z").toEpochMilli(), next)
    }

    private fun reminder(days: Set<DayOfWeek>, hours: Int) =
        WalkReminder("test", ReminderPet("id", "Luna"), hours, if (hours == 9) 0 else 30, days)
}
