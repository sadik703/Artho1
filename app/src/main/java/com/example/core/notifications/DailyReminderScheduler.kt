package com.example.core.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.example.domain.model.ArthoLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

object DailyReminderScheduler {
    const val CHANNEL_ID = "artho_daily_reminder"
    const val NOTIFICATION_ID = 7001
    const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
    private const val REQUEST_CODE = 7001

    fun ensureChannel(context: Context, language: ArthoLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val isBn = language == ArthoLanguage.BN
            val channel = NotificationChannel(
                CHANNEL_ID,
                if (isBn) "দৈনিক খরচের রিমাইন্ডার" else "Daily expense reminder",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = if (isBn) {
                    "প্রতিদিন রাতে আপনার খরচ লিখে রাখার হালকা রিমাইন্ডার"
                } else {
                    "A gentle daily nudge to log your expenses before bed"
                }
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleDaily(context: Context, hour: Int, minute: Int, language: ArthoLanguage) {
        ensureChannel(context, language)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Inexact repeating avoids special exact-alarm permissions and keeps battery usage low.
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerCal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelDaily(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun formatReminderTime(hour: Int, minute: Int, language: ArthoLanguage): String {
        val safeHour = hour.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)
        val isPm = safeHour >= 12
        val hour12 = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        val minStr = String.format(Locale.US, "%02d", safeMin)
        return if (language == ArthoLanguage.BN) {
            val periodBn = when {
                safeHour < 5 -> "ভোর"
                safeHour < 12 -> "সকাল"
                safeHour < 15 -> "দুপুর"
                safeHour < 18 -> "বিকাল"
                safeHour < 20 -> "সন্ধ্যা"
                else -> "রাত"
            }
            "$periodBn $hour12:$minStr"
        } else {
            "$hour12:$minStr ${if (isPm) "PM" else "AM"}"
        }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (!BudgetAlertNotifier.hasNotificationPermission(context)) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = runCatching {
                    UserPreferencesRepository(context.applicationContext).preferencesFlow.first()
                }.getOrNull()
                if (prefs != null && !prefs.dailyReminderEnabled) {
                    return@launch
                }
                val language = prefs?.language ?: ArthoLanguage.EN
                val isBn = language == ArthoLanguage.BN
                DailyReminderScheduler.ensureChannel(context, language)

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(DailyReminderScheduler.EXTRA_OPEN_QUICK_ADD, true)
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    DailyReminderScheduler.NOTIFICATION_ID,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val title = if (isBn) "আজকের খরচ লিখে রেখেছেন?" else "Log today's expenses?"
                val body = if (isBn) {
                    "মাত্র এক মিনিটে আজকের ছোট-বড় খরচ যোগ করে হিসাব পরিষ্কার রাখুন।"
                } else {
                    "Take a quick moment to record today's spending and keep your budget up to date."
                }

                val notification = NotificationCompat.Builder(context, DailyReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_budget_alert)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                runCatching {
                    NotificationManagerCompat.from(context)
                        .notify(DailyReminderScheduler.NOTIFICATION_ID, notification)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class DailyReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = runCatching {
                    UserPreferencesRepository(context.applicationContext).preferencesFlow.first()
                }.getOrNull() ?: return@launch
                if (prefs.dailyReminderEnabled) {
                    DailyReminderScheduler.scheduleDaily(
                        context = context.applicationContext,
                        hour = prefs.dailyReminderHour,
                        minute = prefs.dailyReminderMinute,
                        language = prefs.language
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
