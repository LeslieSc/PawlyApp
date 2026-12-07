package com.example.pawlyapp.ui.tracker.reminders

import android.content.Context
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.tracker.storage.WalkStorage
import com.google.gson.Gson
import java.io.IOException
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

internal class WalkReminderRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("pawly_walk_reminders", Context.MODE_PRIVATE)
    private val alarms = WalkReminderAlarms(context)
    private val gson = Gson()

    fun list(): List<WalkReminder> = synchronized(lock) {
        val account = account(context) ?: return emptyList()
        read().filter { it.account == account }
    }

    fun save(reminder: WalkReminder) = synchronized(lock) {
        require(reminder.account == account(context) && reminder.days.isNotEmpty())
        require(reminder.hour in 0..23 && reminder.minute in 0..59)
        val updated = reminder.copy(
            nextAt = if (reminder.enabled) next(reminder) else null,
            activeOccurrence = null,
            snoozedUntil = null
        )
        replace(updated)
        alarms.cancel(reminder.id)
        alarms.plan(updated)
    }

    fun delete(reminder: WalkReminder) = synchronized(lock) {
        require(reminder.account == account(context))
        store(read().filterNot { it.id == reminder.id })
        alarms.cancel(reminder.id)
    }

    fun restore(resetClock: Boolean = false) = synchronized(lock) {
        val now = System.currentTimeMillis()
        val account = account(context)
        val reminders = read().map { reminder ->
            if (!reminder.enabled) return@map reminder
            reminder.copy(nextAt = when {
                resetClock -> next(reminder)
                reminder.nextAt == null -> next(reminder)
                reminder.nextAt < now && reminder.account != account -> next(reminder)
                else -> reminder.nextAt
            })
        }
        store(reminders)
        reminders.forEach { alarms.plan(it) }
    }

    fun alarm(id: String, at: Long, snooze: Boolean): Unit = synchronized(lock) {
        val reminder = read().firstOrNull { it.id == id && it.enabled } ?: return
        val now = Instant.now()
        val show = reminder.account == account(context)
        val updated = if (snooze) {
            if (at != reminder.snoozedUntil || reminder.activeOccurrence == null) return
            reminder.copy(snoozedUntil = null, activeOccurrence = reminder.activeOccurrence.takeIf { show })
        } else {
            if (at != reminder.nextAt) return
            reminder.copy(
                nextAt = reminder.nextAfter(maxOf(now, Instant.ofEpochMilli(at)), ZoneId.systemDefault()),
                activeOccurrence = at.takeIf { show },
                snoozedUntil = null
            )
        }
        replace(updated)
        alarms.plan(updated)
        if (show) alarms.notify(updated)
    }

    fun respond(id: String, occurrence: Long, done: Boolean): Unit = synchronized(lock) {
        val reminder = read().firstOrNull { it.id == id && it.enabled } ?: return
        if (reminder.account != account(context) || reminder.activeOccurrence != occurrence) return
        if (!done && reminder.snoozedUntil != null) return
        if (done && !WalkStorage.recordReminderWalk(context, reminder.pet, "$id:$occurrence", reminder.account)) {
            return
        }
        val updated = if (done) reminder.copy(activeOccurrence = null, snoozedUntil = null)
        else reminder.copy(snoozedUntil = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(30))
        replace(updated)
        alarms.dismiss(id)
        alarms.plan(updated)
    }

    fun dismissNotifications() = synchronized(lock) { read().forEach { alarms.dismiss(it.id) } }

    private fun read(): List<WalkReminder> =
        gson.fromJson(prefs.getString("records", "[]"), Array<WalkReminder>::class.java).toList()

    private fun store(reminders: List<WalkReminder>) {
        if (!prefs.edit().putString("records", gson.toJson(reminders)).commit()) {
            throw IOException("No se pudieron guardar los recordatorios.")
        }
    }

    private fun replace(reminder: WalkReminder) =
        store(read().filterNot { it.id == reminder.id } + reminder)

    private fun next(reminder: WalkReminder) = reminder.nextAfter(Instant.now(), ZoneId.systemDefault())

    companion object {
        private val lock = Any()

        fun account(context: Context): String? {
            val session = SessionPreferences(context)
            val username = session.healthAccountKey().takeIf(String::isNotBlank) ?: return null
            return MessageDigest.getInstance("SHA-256")
                .digest(username.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }
}
