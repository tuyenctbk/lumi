package com.example.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.LumiApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * BroadcastReceiver for daily language lesson streak reminder alarms.
 */
class LumiDailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? LumiApplication
        val repository = app?.repository

        CoroutineScope(Dispatchers.IO).launch {
            var shouldReschedule = true
            try {
                withTimeoutOrNull(8_000L) {
                    val prefs = repository?.getUserPreferencesSnapshot()
                    if (prefs?.isNotificationsEnabled == false) {
                        shouldReschedule = false
                        LumiDailyReminderScheduler.cancelDailyReminder(context)
                        return@withTimeoutOrNull
                    }
                    val profileId = prefs?.activeProfileId ?: com.example.data.db.DEFAULT_PROFILE_ID
                    val profile = repository?.getProfileById(profileId)
                    val langCode = profile?.languageCode ?: prefs?.activeLanguageCode ?: "es"
                    val langName = com.example.model.TargetLanguage.fromCode(langCode).displayName
                    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val todayStat = repository?.getDailyStat(todayKey, profileId)
                    val allStats = repository?.getAllDailyStatsSnapshot(profileId) ?: emptyList()
                    val currentStreak = repository?.calculateConsecutiveStreak(allStats) ?: 0

                    val practicedToday = (todayStat?.wordsPracticed ?: 0) > 0
                    if (!practicedToday) {
                        LumiDailyReminderScheduler.showDailyStreakReminderNotification(
                            context = context,
                            currentStreak = currentStreak,
                            targetLanguageName = langName
                        )
                    }
                }
            } catch (_: Exception) {
                // Skip notification on transient DB error instead of showing fabricated values
            } finally {
                if (shouldReschedule) {
                    LumiDailyReminderScheduler.scheduleDailyReminder(context)
                }
                pendingResult.finish()
            }
        }
    }
}

/**
 * LumiDailyReminderScheduler
 *
 * System for scheduling and delivering daily language lesson streak reminders.
 */
object LumiDailyReminderScheduler {

    const val CHANNEL_ID = "lumi_daily_streak_channel"
    private const val NOTIFICATION_ID = 5050
    private const val REQUEST_CODE = 9002

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(com.example.R.string.notif_channel_daily_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(com.example.R.string.notif_channel_daily_desc)
                enableVibration(true)
                setShowBadge(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Schedules an exact daily alarm at the given hour and minute (default: 18:00 / 6:00 PM).
     */
    fun scheduleDailyReminder(context: Context, hourOfDay: Int = 18, minute: Int = 0) {
        createNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, LumiDailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: Exception) {
            // Graceful fallback
        }
    }

    /**
     * Shows a rich streak reminder notification prompting the user to complete their daily lesson.
     */
    fun showDailyStreakReminderNotification(
        context: Context,
        currentStreak: Int,
        targetLanguageName: String
    ) {
        createNotificationChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "daily_lesson")
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val title = if (currentStreak > 0) {
            context.getString(com.example.R.string.notif_daily_title_streak, currentStreak)
        } else {
            context.getString(com.example.R.string.notif_daily_title_start)
        }
        val content = context.getString(com.example.R.string.notif_daily_body_lang, targetLanguageName)
        val goalLine = context.getString(com.example.R.string.notif_daily_goal)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.star_big_on)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$content\n\n$goalLine"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Cancels any scheduled daily reminders.
     */
    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, LumiDailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
