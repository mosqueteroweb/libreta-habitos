package com.habitos.libreta.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.habitos.libreta.MainActivity
import com.habitos.libreta.R
import com.habitos.libreta.data.Store
import com.habitos.libreta.ui.AppearanceStore
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class ReminderSettings(val enabled: Boolean, val hour: Int, val minute: Int) {
    val time: LocalTime get() = LocalTime.of(hour, minute)
}

/** Recordatorio diario: «¿Has marcado tus hábitos de hoy?», solo si queda alguno sin marcar. */
object Reminder {
    private const val PREFS = "ajustes"
    private const val CHANNEL = "recordatorio"
    private const val NOTIFICATION_ID = 1

    fun settings(context: Context): ReminderSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return ReminderSettings(p.getBoolean("aviso", false), p.getInt("hora", 21), p.getInt("minuto", 30))
    }

    fun save(context: Context, settings: ReminderSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("aviso", settings.enabled)
            .putInt("hora", settings.hour)
            .putInt("minuto", settings.minute)
            .apply()
        schedule(context)
    }

    /** Programa (o cancela) la próxima alarma según los ajustes. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context)
        alarms.cancel(pending)
        val s = settings(context)
        if (!s.enabled) return
        val next = nextTrigger(LocalDateTime.now(), s.time)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Inexacta a propósito: no necesita el permiso de alarmas exactas y Android la agrupa con otras.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
    }

    fun nextTrigger(now: LocalDateTime, time: LocalTime): LocalDateTime {
        val today = now.toLocalDate().atTime(time)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    /** ¿Deja Android que salga el aviso? Ni la app ni su canal pueden estar silenciados en los ajustes del móvil. */
    fun canNotify(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        val channel = manager.getNotificationChannel(CHANNEL)
        return manager.areNotificationsEnabled() && channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** ¿Falta el permiso de notificaciones (Android 13 o más)? Se puede pedir desde la app. */
    fun lacksPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    internal fun showIfPending(context: Context) {
        if (!settings(context).enabled || !canNotify(context)) return
        val data = Store.get(context).data.value
        if (!data.hasPending(LocalDate.now())) return

        val s = AppearanceStore.get(context).value.strings
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, s.reminderChannel, NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(s.reminderTitle)
            .setContentText(s.reminderText)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // El permiso se retiró entre la comprobación y el aviso.
        }
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminder.showIfPending(context)
        Reminder.schedule(context)
    }
}

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminder.schedule(context)
        com.habitos.libreta.widget.MidnightReceiver.schedule(context)
    }
}
