package com.example.pawlyapp.ui.tracker.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WalkReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = WalkReminderRepository(context.applicationContext)
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> repository.restore()
                    Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> repository.restore(resetClock = true)
                    else -> {
                        val id = intent.data?.pathSegments?.firstOrNull() ?: return@launch
                        val time = intent.getLongExtra(WalkReminderAlarms.AT, -1)
                        if (time < 0) return@launch
                        when (intent.action) {
                            WalkReminderAlarms.REGULAR -> repository.alarm(id, time, snooze = false)
                            WalkReminderAlarms.SNOOZE_ALARM -> repository.alarm(id, time, snooze = true)
                            WalkReminderAlarms.DONE -> repository.respond(id, time, done = true)
                            WalkReminderAlarms.SNOOZE -> repository.respond(id, time, done = false)
                        }
                    }
                }
            } catch (error: Exception) {
                Log.w("WalkReminder", "Error al procesar el recordatorio (${error.javaClass.simpleName}).")
            } finally {
                pending.finish()
            }
        }
    }
}
