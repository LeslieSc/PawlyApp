package com.example.pawlyapp.ui.tracker.reminders

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.pawlyapp.MainActivity

internal class WalkReminderAlarms(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    fun exactAllowed() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    fun notificationsAllowed() =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                notifications.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)

    fun plan(reminder: WalkReminder) {
        if (!reminder.enabled) return
        schedule(reminder.id, REGULAR, reminder.nextAt)
        schedule(reminder.id, SNOOZE_ALARM, reminder.snoozedUntil)
    }

    fun cancel(id: String) {
        schedule(id, REGULAR, null)
        schedule(id, SNOOZE_ALARM, null)
        dismiss(id)
    }

    fun dismiss(id: String) = notifications.cancel(id, NOTIFICATION_ID)

    @SuppressLint("ScheduleExactAlarm")
    private fun schedule(id: String, action: String, at: Long?) {
        if (at == null) {
            operation(id, action, 0L, PendingIntent.FLAG_NO_CREATE)?.let {
                alarms.cancel(it)
                it.cancel()
            }
            return
        }
        val intent = requireNotNull(operation(id, action, at, PendingIntent.FLAG_UPDATE_CURRENT))
        val whenAt = maxOf(at, System.currentTimeMillis() + 500L)
        if (exactAllowed()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, intent)
                return
            } catch (_: SecurityException) {
                // El permiso puede cambiar entre la consulta y la programación.
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, intent)
    }

    fun notify(reminder: WalkReminder) {
        val occurrence = reminder.activeOccurrence ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notifications.createNotificationChannel(
                NotificationChannel(CHANNEL, "Recordatorios de paseo", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        if (!notificationsAllowed()) return
        val contentIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Hora del paseo")
            .setContentText("Es hora de pasear con ${reminder.pet.name}.")
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setDefaults(Notification.DEFAULT_ALL)
            .setAutoCancel(true)
            .addAction(0, "Ya lo paseé", operation(reminder.id, DONE, occurrence, PendingIntent.FLAG_UPDATE_CURRENT))
            .addAction(0, "Posponer 30 min", operation(reminder.id, SNOOZE, occurrence, PendingIntent.FLAG_UPDATE_CURRENT))
            .build()
        try {
            notifications.notify(reminder.id, NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // El usuario puede desactivar las notificaciones mientras se prepara el aviso.
        }
    }

    private fun operation(id: String, action: String, at: Long, flags: Int): PendingIntent? {
        val intent = Intent(context, WalkReminderReceiver::class.java).apply {
            this.action = action
            data = Uri.Builder().scheme("pawly").authority("walk-reminder").appendPath(id).apply {
                if (action == DONE || action == SNOOZE) appendPath(at.toString())
            }.build()
            putExtra(AT, at)
        }
        return PendingIntent.getBroadcast(context, 0, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CHANNEL = "walk_reminders"
        const val REGULAR = "com.example.pawlyapp.WALK_REMINDER"
        const val SNOOZE_ALARM = "com.example.pawlyapp.WALK_SNOOZE_ALARM"
        const val DONE = "com.example.pawlyapp.WALK_REMINDER_DONE"
        const val SNOOZE = "com.example.pawlyapp.WALK_REMINDER_SNOOZE"
        const val AT = "occurrenceTime"
        private const val NOTIFICATION_ID = 1
    }
}
