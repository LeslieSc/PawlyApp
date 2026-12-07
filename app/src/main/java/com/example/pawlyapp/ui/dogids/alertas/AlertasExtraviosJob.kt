package com.example.pawlyapp.ui.dogids.alertas

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.pawlyapp.MainActivity
import com.example.pawlyapp.R
import com.example.pawlyapp.ui.auth.data.SessionPreferences
import com.example.pawlyapp.ui.auth.network.PawlyGraphQlError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AlertasExtraviosJob : JobService() {
    private var actual: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val preferences = SessionPreferences(this)
        val session = preferences.pawlySession()
        if (session == null) {
            limpiarNotificaciones(this)
            return false
        }
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false
        actual = CoroutineScope(Dispatchers.Main).launch {
            try {
                val bandeja = AlertasExtravios.cargar(session)
                if (preferences.pawlySession()?.token == session.token) {
                    if (bandeja.habilitadas) notificar(session.usuario.id, bandeja.alertas)
                    else limpiarNotificaciones(this@AlertasExtraviosJob)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: PawlyGraphQlError) {
                if (error.code == "UNAUTHENTICATED") limpiarNotificaciones(this@AlertasExtraviosJob)
            } catch (_: Exception) {
                // El trabajo periódico vuelve a consultar cuando Android lo ejecute.
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        actual?.cancel()
        return true
    }

    private fun notificar(account: String, alertas: List<AlertaExtravio>) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Mascotas extraviadas", NotificationManager.IMPORTANCE_DEFAULT))
        val pendientes = alertas.map(AlertaExtravio::id).toSet()
        manager.activeNotifications.filter { it.id == NOTIFICATION && it.tag !in pendientes }
            .forEach { manager.cancel(it.tag, it.id) }
        val prefs = getSharedPreferences("alertas_extravios_recibidas", MODE_PRIVATE)
        val vistos = prefs.getStringSet(account, emptySet()).orEmpty()
        val nuevas = alertas.filterNot { it.id in vistos }
        if (nuevas.isEmpty()) return

        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(OPEN_INBOX, true)
        val accion = PendingIntent.getActivity(this, NOTIFICATION, intent, PendingIntent.FLAG_IMMUTABLE)
        nuevas.asReversed().forEach { alerta ->
            val notification = NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Mascota extraviada")
                .setContentText(alerta.nombre)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentIntent(accion)
                .setAutoCancel(true)
                .build()
            manager.notify(alerta.id, NOTIFICATION, notification)
        }
        prefs.edit().putStringSet(account, vistos + nuevas.map(AlertaExtravio::id)).apply()
    }

    companion object {
        const val OPEN_INBOX = "com.example.pawlyapp.OPEN_LOST_PET_INBOX"
        private const val JOB_ID = 708
        private const val NOTIFICATION = 709
        private const val CHANNEL = "alertas_extravios"

        fun programar(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val service = ComponentName(context, AlertasExtraviosJob::class.java)
            scheduler.schedule(JobInfo.Builder(JOB_ID, service)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(15 * 60 * 1000L)
                .setPersisted(true)
                .build())
        }

        fun cancelar(context: Context) {
            context.getSystemService(JobScheduler::class.java).cancel(JOB_ID)
            limpiarNotificaciones(context)
        }

        private fun limpiarNotificaciones(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.activeNotifications.filter { it.id == NOTIFICATION }.forEach { manager.cancel(it.tag, it.id) }
        }
    }
}
