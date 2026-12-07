package com.example.pawlyapp.ui.tracker.reminders

import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.model.UserDto
import com.example.pawlyapp.ui.tracker.storage.WalkStorage
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.util.UUID
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class WalkReminderIntegrationTest {
    @Test
    fun alarmNotificationSnoozeAndConfirmationShareOneOccurrence() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Esta prueba escribe una sesión ficticia únicamente en la APK de QA aislada.
        assumeTrue(context.packageName.endsWith(".f10qa") || context.packageName.endsWith(".healthqa"))
        val alarms = WalkReminderAlarms(context)
        assertTrue(alarms.notificationsAllowed())
        assertTrue(alarms.exactAllowed())
        val username = "f10qa-" + UUID.randomUUID()
        val session = SessionPreferences(context)
        session.saveSession("test-access", "test-refresh", UserDto(1, username, ""))
        val account = checkNotNull(WalkReminderRepository.account(context))
        val pet = ReminderPet("pet", "Ñoño QA")
        val original = WalkReminder(account, pet, 18, 30, DayOfWeek.entries.toSet())
        val repository = WalkReminderRepository(context)
        val prefs = context.getSharedPreferences("pawly_walk_reminders", Context.MODE_PRIVATE)
        val manager = context.getSystemService(NotificationManager::class.java)
        try {
            repository.save(original)
            assertNotNull(repository.list().single().nextAt)
            repository.save(original.copy(enabled = false))
            assertEquals(null, repository.list().single().nextAt)
            repository.save(original.copy(hour = 19))
            assertEquals(19, repository.list().single().hour)

            val at = System.currentTimeMillis() + 3_000
            val gson = Gson()
            assertTrue(prefs.edit().putString("records", gson.toJson(listOf(original.copy(nextAt = at)))).commit())
            repository.restore()
            val notification = checkNotNull(await {
                manager.activeNotifications.firstOrNull { it.tag == original.id }?.notification
            })
            val done = notification.actions.single { it.title == "Ya lo paseé" }.actionIntent
            val pause = notification.actions.single { it.title == "Posponer 30 min" }.actionIntent
            val now = System.currentTimeMillis()
            pause.send()
            val snoozedUntil = checkNotNull(await { repository.list().single().snoozedUntil })
            assertTrue(snoozedUntil in (now + TimeUnit.MINUTES.toMillis(30))..(System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(30)))
            assertEquals(at, repository.list().single().activeOccurrence)
            assertTrue(manager.activeNotifications.none { it.tag == original.id })

            val scheduled = repository.list().single()
            val immediate = System.currentTimeMillis() + 3_000
            assertTrue(prefs.edit().putString("records", gson.toJson(listOf(scheduled.copy(snoozedUntil = immediate)))).commit())
            repository.restore()
            assertNotNull(await { manager.activeNotifications.firstOrNull { it.tag == original.id } })
            done.send()
            assertNotNull(await { WalkStorage.getSavedWalks(context).singleOrNull { it.petName == pet.name } })
            done.send()
            assertNotNull(await { true.takeIf { repository.list().single().activeOccurrence == null } })
            assertEquals(1, WalkStorage.getSavedWalks(context).count { it.petName == pet.name })
            repository.delete(original)
            assertTrue(repository.list().isEmpty())
        } finally {
            repository.delete(original)
            session.clearSession()
        }
    }

    private fun <T : Any> await(value: () -> T?): T? {
        val deadline = SystemClock.elapsedRealtime() + 20_000
        do {
            value()?.let { return it }
            SystemClock.sleep(100)
        } while (SystemClock.elapsedRealtime() < deadline)
        return null
    }
}
