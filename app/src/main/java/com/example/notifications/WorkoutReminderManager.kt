package com.example.notifications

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
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object WorkoutReminderManager {
    const val CHANNEL_REMINDERS = "ergase_reminders"
    const val CHANNEL_TIMERS = "ergase_timers"
    private const val PREFS_NAME = "ergase_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"
    private const val REMINDER_REQ_CODE = 4001
    private const val REMINDER_NOTIF_ID = 7001
    private const val TIMER_NOTIF_ID = 7002
    private const val TEST_NOTIF_ID = 7003

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Lembretes de Treino Diário",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas diários do Sistema para não perder a sequência de treino."
                enableVibration(true)
            }
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TIMERS,
                "Alertas de Descanso & Provas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificações quando o timer de descanso ou prova do Boss terminar."
                enableVibration(true)
            }
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun parseAlarmTime(raw: String): Pair<Int, Int> {
        val parts = raw.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 19
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h to m
    }

    fun scheduleDailyReminder(context: Context, alarmTime: String, enabled: Boolean) {
        ensureChannels(context)
        val (hour, minute) = parseAlarmTime(alarmTime)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, hour)
            .putInt(KEY_MINUTE, minute)
            .apply()

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, WorkoutReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REMINDER_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            pending
        )
    }

    fun rescheduleIfEnabled(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return
        val h = prefs.getInt(KEY_HOUR, 19)
        val m = prefs.getInt(KEY_MINUTE, 0)
        scheduleDailyReminder(context, "%02d:%02d".format(h, m), true)
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun postTimerFinished(context: Context, label: String, isBossTrial: Boolean) {
        val title = if (isBossTrial) "[PROVA DO BOSS]" else "[SISTEMA · DESCANSO]"
        val body = if (isBossTrial) {
            "Tempo da Prova do Boss encerrado! Confirme sua conclusão."
        } else {
            "Descanso concluído${if (label.isNotBlank()) " ($label)" else ""}! Próxima série."
        }
        postNotification(context, CHANNEL_TIMERS, TIMER_NOTIF_ID, title, body)
    }

    fun postDailyReminder(context: Context) {
        postNotification(
            context,
            CHANNEL_REMINDERS,
            REMINDER_NOTIF_ID,
            "[ALERTA DO SISTEMA] Hora do Treino!",
            "Sua Missão Diária aguarda. Conclua hoje para manter sua sequência e evitar a Zona de Penalidade."
        )
    }

    fun postTestAlert(context: Context) {
        postNotification(
            context,
            CHANNEL_REMINDERS,
            TEST_NOTIF_ID,
            "[SISTEMA ONLINE] Alerta de Teste",
            "Notificações, vibração e efeitos sonoros do Erga-se estão funcionando."
        )
    }
}

class WorkoutReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        WorkoutReminderManager.postDailyReminder(context)
        WorkoutReminderManager.rescheduleIfEnabled(context)
    }
}
