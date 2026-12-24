package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.LumiApplication
import com.example.MainActivity
import com.example.R
import com.example.data.db.DEFAULT_PROFILE_ID
import com.example.model.TargetLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * LumiStreakWidgetProvider
 *
 * Lightweight zero-dependency Android Home Screen widget showing:
 * - Active sibling avatar & name
 * - Current daily learning streak
 * - Words due for SM-2 Smart Review
 * - Word of the Day (emoji + translation + English meaning)
 * - Direct tap-to-review shortcut launching SmartReviewScreen
 */
class LumiStreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? LumiApplication
        val repository = app?.repository

        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_000L) {
                    if (repository != null) {
                        val prefs = repository.getUserPreferencesSnapshot()
                        val profileId = prefs?.activeProfileId ?: DEFAULT_PROFILE_ID
                        val profile = repository.getProfileById(profileId)
                        val langCode = profile?.languageCode ?: prefs?.activeLanguageCode ?: "es"
                        val lang = TargetLanguage.fromCode(langCode)
                        val allStats = repository.getAllDailyStatsSnapshot(profileId)
                        val streakDays = repository.calculateConsecutiveStreak(allStats)
                        val now = System.currentTimeMillis()
                        val progress = repository.getWordProgressSnapshot(lang.code, profileId)
                        val dueCount = progress.count { it.nextReviewAt <= now }
                        val wotd = repository.getWordOfTheDay()
                        val wotdTarget = wotd.translations[lang.code] ?: wotd.englishWord

                        saveSnapshotAndRefresh(
                            context = context,
                            kidName = profile?.name ?: "",
                            kidAvatar = profile?.avatar ?: "🦊",
                            streakDays = streakDays,
                            dueCount = dueCount,
                            totalStars = profile?.totalStarsEarned ?: prefs?.totalStarsEarned ?: 0,
                            langFlag = lang.flagEmoji,
                            wordEmoji = wotd.emoji,
                            wordTarget = wotdTarget,
                            wordEnglish = wotd.englishWord
                        )
                        return@withTimeoutOrNull
                    }
                }
            } catch (_: Exception) {
                // Fall back to cached SharedPreferences snapshot below
            } finally {
                for (appWidgetId in appWidgetIds) {
                    updateAppWidget(context, appWidgetManager, appWidgetId)
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val PREFS_NAME = "lumi_widget_prefs"
        const val EXTRA_OPEN_ROUTE = "open_route"
        const val ROUTE_SMART_REVIEW = "smart_review"

        private const val KEY_KID_NAME = "kid_name"
        private const val KEY_KID_AVATAR = "kid_avatar"
        private const val KEY_STREAK = "streak_days"
        private const val KEY_DUE_COUNT = "due_count"
        private const val KEY_STARS = "total_stars"
        private const val KEY_WOTD_EMOJI = "wotd_emoji"
        private const val KEY_WOTD_TARGET = "wotd_target"
        private const val KEY_WOTD_ENGLISH = "wotd_english"
        private const val KEY_LANG_FLAG = "lang_flag"

        fun saveSnapshotAndRefresh(
            context: Context,
            kidName: String,
            kidAvatar: String,
            streakDays: Int,
            dueCount: Int,
            totalStars: Int,
            langFlag: String,
            wordEmoji: String,
            wordTarget: String,
            wordEnglish: String
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_KID_NAME, kidName)
                .putString(KEY_KID_AVATAR, kidAvatar.ifBlank { "🦊" })
                .putInt(KEY_STREAK, streakDays.coerceAtLeast(0))
                .putInt(KEY_DUE_COUNT, dueCount.coerceAtLeast(0))
                .putInt(KEY_STARS, totalStars.coerceAtLeast(0))
                .putString(KEY_LANG_FLAG, langFlag)
                .putString(KEY_WOTD_EMOJI, wordEmoji.ifBlank { "✨" })
                .putString(KEY_WOTD_TARGET, wordTarget)
                .putString(KEY_WOTD_ENGLISH, wordEnglish)
                .apply()

            refreshAllWidgets(context)
        }

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LumiStreakWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateAppWidget(context, manager, id)
                }
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val defaultName = context.getString(R.string.home_kid_default_name)
            val kidName = prefs.getString(KEY_KID_NAME, "")?.takeIf { it.isNotBlank() } ?: defaultName
            val kidAvatar = prefs.getString(KEY_KID_AVATAR, "🦊") ?: "🦊"
            val streakDays = prefs.getInt(KEY_STREAK, 0)
            val dueCount = prefs.getInt(KEY_DUE_COUNT, 0)
            val langFlag = prefs.getString(KEY_LANG_FLAG, "") ?: ""
            val wotdEmoji = prefs.getString(KEY_WOTD_EMOJI, "⭐") ?: "⭐"
            val wotdTarget = prefs.getString(KEY_WOTD_TARGET, "")?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.app_name)
            val wotdEnglish = prefs.getString(KEY_WOTD_ENGLISH, "") ?: ""

            val views = RemoteViews(context.packageName, R.layout.widget_lumi_streak)
            views.setTextViewText(R.id.widget_profile_text, "$kidAvatar $kidName")
            views.setTextViewText(
                R.id.widget_streak_badge,
                context.getString(R.string.widget_streak_badge, streakDays)
            )
            views.setTextViewText(R.id.widget_wotd_emoji, wotdEmoji)
            views.setTextViewText(
                R.id.widget_wotd_label,
                context.getString(R.string.widget_word_of_day) + " $langFlag"
            )
            views.setTextViewText(R.id.widget_wotd_target, wotdTarget)
            views.setTextViewText(R.id.widget_wotd_english, wotdEnglish)
            views.setTextViewText(
                R.id.widget_due_text,
                if (dueCount > 0) {
                    context.getString(R.string.widget_due_review, dueCount)
                } else {
                    context.getString(R.string.widget_all_caught_up)
                }
            )
            views.setTextViewText(R.id.widget_cta_btn, context.getString(R.string.widget_review_btn))

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ROUTE, ROUTE_SMART_REVIEW)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_cta_btn, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
