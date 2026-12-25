package com.example

import android.app.Application
import com.example.audio.SoundFxHelper
import com.example.audio.SoundManager
import com.example.audio.SpeechHelper
import com.example.data.api.FreeDictionaryRepository
import com.example.data.api.FreesoundRepository
import com.example.data.api.GiphyRepository
import com.example.data.api.PixabayRepository
import com.example.data.db.LumiDatabase
import com.example.data.repository.VocabularyRepository
import kotlinx.coroutines.launch

class LumiApplication : Application() {
    lateinit var database: LumiDatabase
        private set

    lateinit var repository: VocabularyRepository
        private set

    lateinit var speechHelper: SpeechHelper
        private set

    lateinit var soundManager: SoundManager
        private set

    lateinit var freesoundRepository: FreesoundRepository
        private set

    lateinit var giphyRepository: GiphyRepository
        private set

    lateinit var pixabayRepository: PixabayRepository
        private set

    lateinit var freeDictionaryRepository: FreeDictionaryRepository
        private set

    override fun onCreate() {
        super.onCreate()
        SoundFxHelper.initialize(this)
        com.example.util.HapticFeedbackHelper.initialize(this)
        soundManager = SoundManager.getInstance(this)
        database = LumiDatabase.getInstance(this)
        repository = VocabularyRepository(database.lumiDao(), database.vocabularyDao())
        speechHelper = SpeechHelper(this)
        freesoundRepository = FreesoundRepository()
        giphyRepository = GiphyRepository()
        pixabayRepository = PixabayRepository()
        freeDictionaryRepository = FreeDictionaryRepository()

        // Asynchronously seed initial vocabulary into Room DB and reconcile notification schedules
        // after the initial UI frame so slow-eMMC TV boxes don't contend on DB/disk during splash inflation
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                kotlinx.coroutines.delay(500L)
                repository.seedInitialDataIfNeeded()
                val prefs = repository.getUserPreferencesSnapshot()
                val notificationsEnabled = prefs?.isNotificationsEnabled ?: true
                com.example.service.LumiQuestSchedulerService.createNotificationChannel(this@LumiApplication)
                // Stop any legacy repeating background 20-min quest alarms; in-app timer handles active breaks
                com.example.service.LumiQuestSchedulerService.cancelScheduledQuests(this@LumiApplication)
                // Consolidate onto LumiDailyReminderScheduler and cancel duplicate WorkManager reminder
                com.example.service.DailyReminderWorker.cancelDailyReminder(this@LumiApplication)
                com.example.service.LumiDailyReminderScheduler.createNotificationChannel(this@LumiApplication)
                if (notificationsEnabled) {
                    com.example.service.LumiDailyReminderScheduler.scheduleDailyReminder(this@LumiApplication, 18, 0)
                } else {
                    com.example.service.LumiDailyReminderScheduler.cancelDailyReminder(this@LumiApplication)
                }
            } catch (_: Exception) {}
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        speechHelper.shutdown()
        soundManager.stopActiveSound()
    }
}
