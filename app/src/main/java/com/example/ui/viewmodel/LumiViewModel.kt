package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundFxHelper
import com.example.audio.SpeechHelper
import com.example.data.api.FreeDictionaryRepository
import com.example.data.api.FreesoundRepository
import com.example.data.api.GiphyRepository
import com.example.data.api.PixabayRepository
import com.example.data.api.EnrichedWordDetails
import com.example.data.api.SentencePair
import com.example.data.db.BadgeEntity
import com.example.data.db.DEFAULT_PROFILE_ID
import com.example.data.db.DailyLearningStatsEntity
import com.example.data.db.KidProfileEntity
import com.example.data.db.LearningSessionEntity
import com.example.data.db.WordProgressEntity
import com.example.data.db.UserPreferencesEntity
import com.example.data.repository.VocabularyRepository
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import com.example.model.LearningCategory
import com.example.model.MascotMood
import com.example.model.PhysicalBreakCatalog
import com.example.model.PhysicalBreakQuest
import com.example.model.TargetLanguage
import com.example.model.VocabularyItem
import com.example.ui.components.LearningMilestoneType
import com.example.util.DifficultyConfig
import com.example.util.DynamicDifficultyManager
import com.example.util.HapticFeedbackHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import org.json.JSONArray
import org.json.JSONObject

data class SavedQuestPack(
    val id: String,
    val topic: String,
    val emoji: String,
    val words: List<VocabularyItem>,
    val savedAtMs: Long = System.currentTimeMillis()
)

class LumiViewModel(
    private val repository: VocabularyRepository,
    private val speechHelper: SpeechHelper,
    val freesoundRepository: FreesoundRepository = FreesoundRepository(),
    val giphyRepository: GiphyRepository = GiphyRepository(),
    val pixabayRepository: PixabayRepository = PixabayRepository(),
    val freeDictionaryRepository: FreeDictionaryRepository = FreeDictionaryRepository()
) : ViewModel() {

    private val _enrichedWordDetails = MutableStateFlow<Map<String, EnrichedWordDetails>>(emptyMap())
    val enrichedWordDetails: StateFlow<Map<String, EnrichedWordDetails>> = _enrichedWordDetails.asStateFlow()

    private val _wordDetailsFetched = MutableStateFlow<Set<String>>(emptySet())
    val wordDetailsFetched: StateFlow<Set<String>> = _wordDetailsFetched.asStateFlow()

    private val _wordSentencePairs = MutableStateFlow<Map<String, List<SentencePair>>>(emptyMap())
    val wordSentencePairs: StateFlow<Map<String, List<SentencePair>>> = _wordSentencePairs.asStateFlow()

    private val _isParentModeUnlocked = MutableStateFlow(false)
    val isParentModeUnlocked: StateFlow<Boolean> = _isParentModeUnlocked.asStateFlow()

    private val _unlockedStickerIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedStickerIds: StateFlow<Set<String>> = _unlockedStickerIds.asStateFlow()

    // Kid Profile (local persistence via MainActivity SharedPreferences)
    private val _childName = MutableStateFlow("")
    val childName: StateFlow<String> = _childName.asStateFlow()

    private val _childAvatar = MutableStateFlow("🦊")
    val childAvatar: StateFlow<String> = _childAvatar.asStateFlow()

    // Daily Quest Claims (keyed by today's yyyy-MM-dd date)
    private val _dailyQuestsDate = MutableStateFlow(todayDateString())
    val dailyQuestsDate: StateFlow<String> = _dailyQuestsDate.asStateFlow()

    private val _claimedDailyQuestIds = MutableStateFlow<Set<String>>(emptySet())
    val claimedDailyQuestIds: StateFlow<Set<String>> = _claimedDailyQuestIds.asStateFlow()

    // Favorite Vocabulary Word IDs
    private val _favoriteWordIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteWordIds: StateFlow<Set<String>> = _favoriteWordIds.asStateFlow()

    // Saved Custom Quest Packs
    private val _savedQuestPacks = MutableStateFlow<List<SavedQuestPack>>(emptyList())
    val savedQuestPacks: StateFlow<List<SavedQuestPack>> = _savedQuestPacks.asStateFlow()

    // Tracks prefs hydration across process death (survives configuration changes, reloads after process death)
    internal var hasLoadedUiPrefs: Boolean = false

    // Monotonic counter incremented only when a session completes during the active run
    private val _completedSessionEvents = MutableStateFlow(0)
    val completedSessionEvents: StateFlow<Int> = _completedSessionEvents.asStateFlow()

    val isSlowSpeechMode: StateFlow<Boolean> = speechHelper.isSlowSpeechMode

    private fun todayDateString(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    fun setSlowSpeechMode(enabled: Boolean) {
        speechHelper.setSlowSpeechMode(enabled)
    }

    // Multi-kid Local Sibling Profiles
    private val _activeProfileId = MutableStateFlow(DEFAULT_PROFILE_ID)
    val activeProfileId: StateFlow<String> = _activeProfileId.asStateFlow()

    private val _isProfileHydrated = MutableStateFlow(false)
    val isProfileHydrated: StateFlow<Boolean> = _isProfileHydrated.asStateFlow()

    private val _loadedPrefsProfileId = MutableStateFlow<String?>(null)
    val loadedPrefsProfileId: StateFlow<String?> = _loadedPrefsProfileId.asStateFlow()

    fun markProfilePrefsLoaded(profileId: String) {
        _loadedPrefsProfileId.value = profileId
    }

    val kidProfiles: StateFlow<List<KidProfileEntity>> = repository.getAllProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Optional hook invoked by MainActivity when active profile switches so scoped SharedPreferences reload immediately
    var onProfileSwitchedHook: ((String) -> Unit)? = null

    private val pendingBadgeQueue = ArrayDeque<BadgeEntity>()

    private fun resetTransientProfileState() {
        currentQuizStreak = 0
        pendingBadgeQueue.clear()
        _unlockedBadgeEvent.value = null
        _activeMilestone.value = null
        _quizFeedbackEvent.value = null
    }

    private fun enqueueUnlockedBadges(badges: List<BadgeEntity>) {
        if (badges.isEmpty()) return
        for (badge in badges) {
            if (_unlockedBadgeEvent.value == null) {
                _unlockedBadgeEvent.value = badge
            } else if (_unlockedBadgeEvent.value?.id != badge.id && pendingBadgeQueue.none { it.id == badge.id }) {
                pendingBadgeQueue.addLast(badge)
            }
        }
    }

    private suspend fun addStarsToProfileInDb(profileId: String, deltaStars: Int) {
        if (deltaStars <= 0) return
        val existing = repository.getProfileById(profileId) ?: return
        repository.saveProfile(existing.copy(totalStarsEarned = existing.totalStarsEarned + deltaStars))
    }

    fun setChildProfile(name: String, avatar: String) {
        val cleanName = name.trim().take(24)
        val cleanAvatar = avatar.ifBlank { "🦊" }
        _childName.value = cleanName
        _childAvatar.value = cleanAvatar
        viewModelScope.launch {
            val pid = _activeProfileId.value
            val existing = repository.getProfileById(pid) ?: KidProfileEntity(
                id = pid,
                name = cleanName,
                avatar = cleanAvatar,
                languageCode = _targetLanguage.value.code,
                totalStarsEarned = _points.value,
                physicalBreaksCount = _physicalBreaksCompleted.value,
                createdAt = if (pid == DEFAULT_PROFILE_ID) 0L else System.currentTimeMillis()
            )
            repository.saveProfile(existing.copy(name = cleanName, avatar = cleanAvatar))
        }
    }

    fun switchKidProfile(profileId: String) {
        if (profileId == _activeProfileId.value) return
        viewModelScope.launch {
            val target = repository.getProfileById(profileId) ?: return@launch
            val lang = TargetLanguage.fromCode(target.languageCode)
            val pref = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
            repository.saveUserPreferences(
                pref.copy(
                    activeProfileId = target.id,
                    activeLanguageCode = lang.code,
                    totalStarsEarned = target.totalStarsEarned,
                    physicalBreaksCount = target.physicalBreaksCount
                )
            )
            _loadedPrefsProfileId.value = null
            resetTransientProfileState()
            onProfileSwitchedHook?.invoke(target.id)
            _childName.value = target.name
            _childAvatar.value = target.avatar.ifBlank { "🦊" }
            _points.value = target.totalStarsEarned
            _physicalBreaksCompleted.value = target.physicalBreaksCount
            _targetLanguage.value = lang
            _activeProfileId.value = target.id
            if (onProfileSwitchedHook != null) {
                _loadedPrefsProfileId.value = target.id
            }
            SoundFxHelper.playPop()
            val greetingName = target.name.ifBlank { "friend" }
            speakLumi("Hi $greetingName! Let's learn together!", MascotMood.HAPPY)
        }
    }

    fun createKidProfile(name: String, avatar: String, language: TargetLanguage = _targetLanguage.value) {
        val cleanName = name.trim().take(24)
        val cleanAvatar = avatar.ifBlank { "🦊" }
        viewModelScope.launch {
            val currentProfiles = repository.getAllProfilesSnapshot()
            if (currentProfiles.size >= 6) return@launch
            val newId = "p_${System.currentTimeMillis().toString(36)}"
            val newProfile = KidProfileEntity(
                id = newId,
                name = cleanName,
                avatar = cleanAvatar,
                languageCode = language.code,
                totalStarsEarned = 0,
                physicalBreaksCount = 0,
                createdAt = System.currentTimeMillis()
            )
            repository.saveProfile(newProfile)
            val pref = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
            repository.saveUserPreferences(
                pref.copy(
                    activeProfileId = newId,
                    activeLanguageCode = language.code,
                    totalStarsEarned = 0,
                    physicalBreaksCount = 0
                )
            )
            _loadedPrefsProfileId.value = null
            resetTransientProfileState()
            onProfileSwitchedHook?.invoke(newId)
            _childName.value = cleanName
            _childAvatar.value = cleanAvatar
            _points.value = 0
            _physicalBreaksCompleted.value = 0
            _targetLanguage.value = language
            _activeProfileId.value = newId
            if (onProfileSwitchedHook != null) {
                _loadedPrefsProfileId.value = newId
            }
            SoundFxHelper.playCelebrationFanfare()
            val greetingName = cleanName.ifBlank { "explorer" }
            speakLumi("Welcome $greetingName! Let's start learning!", MascotMood.SUPERSTAR)
        }
    }

    fun deleteKidProfile(profileId: String, onDeletedPrefs: (String) -> Unit = {}) {
        if (profileId == DEFAULT_PROFILE_ID) return
        viewModelScope.launch {
            val profiles = repository.getAllProfilesSnapshot()
            if (profiles.size <= 1) return@launch
            val wasActive = _activeProfileId.value == profileId
            repository.deleteProfileCascade(profileId)
            onDeletedPrefs(profileId)
            if (wasActive) {
                val fallback = repository.getAllProfilesSnapshot().firstOrNull() ?: return@launch
                val lang = TargetLanguage.fromCode(fallback.languageCode)
                val pref = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
                repository.saveUserPreferences(
                    pref.copy(
                        activeProfileId = fallback.id,
                        activeLanguageCode = lang.code,
                        totalStarsEarned = fallback.totalStarsEarned,
                        physicalBreaksCount = fallback.physicalBreaksCount
                    )
                )
                _loadedPrefsProfileId.value = null
                resetTransientProfileState()
                onProfileSwitchedHook?.invoke(fallback.id)
                _childName.value = fallback.name
                _childAvatar.value = fallback.avatar.ifBlank { "🦊" }
                _points.value = fallback.totalStarsEarned
                _physicalBreaksCompleted.value = fallback.physicalBreaksCount
                _targetLanguage.value = lang
                _activeProfileId.value = fallback.id
                if (onProfileSwitchedHook != null) {
                    _loadedPrefsProfileId.value = fallback.id
                }
            }
            SoundFxHelper.playPop()
        }
    }

    private suspend fun persistActiveProfileStats(
        stars: Int = _points.value,
        languageCode: String = _targetLanguage.value.code,
        breaks: Int = _physicalBreaksCompleted.value
    ) {
        val pid = _activeProfileId.value
        val existingProfile = repository.getProfileById(pid) ?: KidProfileEntity(
            id = pid,
            name = _childName.value,
            avatar = _childAvatar.value,
            languageCode = languageCode,
            totalStarsEarned = stars,
            physicalBreaksCount = breaks,
            createdAt = if (pid == DEFAULT_PROFILE_ID) 0L else System.currentTimeMillis()
        )
        repository.saveProfile(
            existingProfile.copy(
                name = _childName.value,
                avatar = _childAvatar.value,
                languageCode = languageCode,
                totalStarsEarned = stars,
                physicalBreaksCount = breaks
            )
        )
        val pref = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
        repository.saveUserPreferences(
            pref.copy(
                activeProfileId = pid,
                activeLanguageCode = languageCode,
                totalStarsEarned = stars,
                physicalBreaksCount = breaks
            )
        )
    }

    fun loadClaimedDailyQuests(savedDate: String?, claimedIds: Set<String>) {
        val today = todayDateString()
        if (savedDate == today) {
            _dailyQuestsDate.value = today
            _claimedDailyQuestIds.value = claimedIds
        } else {
            _dailyQuestsDate.value = today
            _claimedDailyQuestIds.value = emptySet()
        }
    }

    fun claimDailyQuestReward(questId: String, bonusStars: Int): Boolean {
        val today = todayDateString()
        if (_dailyQuestsDate.value != today) {
            _dailyQuestsDate.value = today
            _claimedDailyQuestIds.value = emptySet()
        }
        if (questId in _claimedDailyQuestIds.value) return false
        _claimedDailyQuestIds.update { it + questId }
        _points.value += bonusStars
        SoundFxHelper.playCelebrationFanfare()
        HapticFeedbackHelper.vibrateCelebration()
        setMascotMood(MascotMood.SUPERSTAR, 3500)
        _mascotSpeechBubble.value = "🌟"
        speakLumi("Woohoo! Daily quest complete! You earned $bonusStars bonus stars!", MascotMood.SUPERSTAR)
        viewModelScope.launch {
            persistActiveProfileStats(stars = _points.value)
        }
        return true
    }

    fun loadFavoriteWords(ids: Set<String>) {
        _favoriteWordIds.value = ids
    }

    fun toggleFavoriteWord(wordId: String) {
        val isAdding = wordId !in _favoriteWordIds.value
        _favoriteWordIds.update { current ->
            if (wordId in current) current - wordId else current + wordId
        }
        if (isAdding) {
            SoundFxHelper.playCorrectChime()
        } else {
            SoundFxHelper.playPop()
        }
    }

    fun saveQuestPack(topic: String, words: List<VocabularyItem>) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank() || words.isEmpty()) return
        val sanitized = cleanTopic.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_')
        val packId = "pack_${sanitized.ifBlank { cleanTopic.hashCode().toUInt().toString(16) }}"
        val pack = SavedQuestPack(
            id = packId,
            topic = cleanTopic,
            emoji = words.firstOrNull()?.emoji ?: "✨",
            words = words,
            savedAtMs = System.currentTimeMillis()
        )
        _savedQuestPacks.update { current ->
            listOf(pack) + current.filterNot { it.id == packId }.take(14)
        }
        SoundFxHelper.playCorrectChime()
    }

    fun deleteQuestPack(packId: String) {
        _savedQuestPacks.update { current -> current.filterNot { it.id == packId } }
        SoundFxHelper.playPop()
    }

    fun loadSavedQuestPacksJson(json: String?) {
        if (json.isNullOrBlank()) {
            _savedQuestPacks.value = emptyList()
            return
        }
        try {
            val arr = JSONArray(json)
            val parsed = mutableListOf<SavedQuestPack>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val wordsArr = obj.optJSONArray("words") ?: continue
                val words = mutableListOf<VocabularyItem>()
                for (w in 0 until wordsArr.length()) {
                    val wObj = wordsArr.getJSONObject(w)
                    val transObj = wObj.optJSONObject("translations")
                    val transMap = mutableMapOf<String, String>()
                    if (transObj != null) {
                        val keys = transObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            transMap[k] = transObj.optString(k)
                        }
                    }
                    val catId = wObj.optString("category", LearningCategory.ANIMALS.id)
                    val category = LearningCategory.entries.find { it.id == catId } ?: LearningCategory.ANIMALS
                    words.add(
                        VocabularyItem(
                            id = wObj.optString("id", "custom_${i}_$w"),
                            englishWord = wObj.optString("englishWord", ""),
                            category = category,
                            emoji = wObj.optString("emoji", "✨"),
                            phonetic = wObj.optString("phonetic", ""),
                            soundPrompt = wObj.optString("soundPrompt", ""),
                            translations = transMap
                        )
                    )
                }
                if (words.isNotEmpty()) {
                    parsed.add(
                        SavedQuestPack(
                            id = obj.optString("id", "pack_$i"),
                            topic = obj.optString("topic", "Custom Quest"),
                            emoji = obj.optString("emoji", "✨"),
                            words = words,
                            savedAtMs = obj.optLong("savedAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
            _savedQuestPacks.value = parsed
        } catch (_: Exception) {
            _savedQuestPacks.value = emptyList()
        }
    }

    fun serializeSavedQuestPacksJson(packs: List<SavedQuestPack> = _savedQuestPacks.value): String {
        val arr = JSONArray()
        for (pack in packs) {
            val obj = JSONObject()
            obj.put("id", pack.id)
            obj.put("topic", pack.topic)
            obj.put("emoji", pack.emoji)
            obj.put("savedAtMs", pack.savedAtMs)
            val wordsArr = JSONArray()
            for (word in pack.words) {
                val wObj = JSONObject()
                wObj.put("id", word.id)
                wObj.put("englishWord", word.englishWord)
                wObj.put("category", word.category.id)
                wObj.put("emoji", word.emoji)
                wObj.put("phonetic", word.phonetic)
                wObj.put("soundPrompt", word.soundPrompt)
                val transObj = JSONObject()
                for ((k, v) in word.translations) {
                    transObj.put(k, v)
                }
                wObj.put("translations", transObj)
                wordsArr.put(wObj)
            }
            obj.put("words", wordsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun loadUnlockedStickers(ids: Set<String>) {
        _unlockedStickerIds.value = ids
    }

    fun unlockStickerWithStars(stickerId: String, cost: Int, stickerName: String): Boolean {
        if (stickerId in _unlockedStickerIds.value) return true
        if (_points.value < cost) return false
        _points.value = (_points.value - cost).coerceAtLeast(0)
        _unlockedStickerIds.update { it + stickerId }
        SoundFxHelper.playCelebrationFanfare()
        HapticFeedbackHelper.vibrateCelebration()
        setMascotMood(MascotMood.SUPERSTAR, 3500)
        _mascotSpeechBubble.value = "🎁"
        speakLumi("Yay! You unlocked the $stickerName sticker!", MascotMood.SUPERSTAR)
        viewModelScope.launch {
            persistActiveProfileStats(stars = _points.value)
        }
        return true
    }

    fun unlockParentMode() {
        _isParentModeUnlocked.value = true
    }

    fun lockParentMode() {
        _isParentModeUnlocked.value = false
    }

    fun loadWordDetails(word: String) {
        val clean = word.lowercase().trim()
        if (clean.isBlank() || _enrichedWordDetails.value.containsKey(clean) || _wordDetailsFetched.value.contains(clean)) return
        viewModelScope.launch {
            try {
                val details = freeDictionaryRepository.fetchEnrichedWordDetails(clean)
                if (details != null) {
                    _enrichedWordDetails.update { current -> current + (clean to details) }
                }
                _wordDetailsFetched.update { current -> current + clean }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _wordDetailsFetched.update { current -> current + clean }
            }
        }
    }

    fun loadSentencePairs(word: String) {
        val clean = word.lowercase().trim()
        val langCode = _targetLanguage.value.code
        val key = "${clean}_${langCode}"
        if (clean.isBlank() || _wordSentencePairs.value.containsKey(key)) return
        viewModelScope.launch {
            val pairs = freeDictionaryRepository.fetchSentencePairs(clean, langCode)
            if (pairs.isNotEmpty()) {
                _wordSentencePairs.update { current -> current + (key to pairs) }
            }
        }
    }

    private val _targetLanguage = MutableStateFlow(TargetLanguage.SPANISH)
    val targetLanguage: StateFlow<TargetLanguage> = _targetLanguage.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isDailyReminderEnabled = MutableStateFlow(true)
    val isDailyReminderEnabled: StateFlow<Boolean> = _isDailyReminderEnabled.asStateFlow()

    private val _mascotMood = MutableStateFlow(MascotMood.IDLE)
    val mascotMood: StateFlow<MascotMood> = _mascotMood.asStateFlow()

    private val _mascotSpeechBubble = MutableStateFlow<String?>(null)
    val mascotSpeechBubble: StateFlow<String?> = _mascotSpeechBubble.asStateFlow()

    private val _bilingualMode = MutableStateFlow(false)
    val bilingualMode: StateFlow<Boolean> = _bilingualMode.asStateFlow()

    val ttsOfflineMode: StateFlow<Boolean> = speechHelper.isOfflineMode

    private val _activeCategory = MutableStateFlow<LearningCategory?>(null)
    val activeCategory: StateFlow<LearningCategory?> = _activeCategory.asStateFlow()

    private val _points = MutableStateFlow(0)
    val points: StateFlow<Int> = _points.asStateFlow()

    private val _streakDays = MutableStateFlow(0)
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    private val _activeMilestone = MutableStateFlow<LearningMilestoneType?>(null)
    val activeMilestone: StateFlow<LearningMilestoneType?> = _activeMilestone.asStateFlow()

    private val _unlockedBadgeEvent = MutableStateFlow<BadgeEntity?>(null)
    val unlockedBadgeEvent: StateFlow<BadgeEntity?> = _unlockedBadgeEvent.asStateFlow()

    private val _quizFeedbackEvent = MutableStateFlow<com.example.ui.components.QuizFeedbackType?>(null)
    val quizFeedbackEvent: StateFlow<com.example.ui.components.QuizFeedbackType?> = _quizFeedbackEvent.asStateFlow()

    private var currentQuizStreak = 0

    val userPreferences: StateFlow<UserPreferencesEntity> = repository.getUserPreferencesFlow()
        .map { it ?: UserPreferencesEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesEntity())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val dailyStats: StateFlow<List<DailyLearningStatsEntity>> = _activeProfileId
        .flatMapLatest { pid -> repository.getRecent7DaysStats(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isSpeaking: StateFlow<Boolean> = speechHelper.isSpeaking

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val badges: StateFlow<List<BadgeEntity>> = _activeProfileId
        .flatMapLatest { pid -> repository.getAllBadges(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val recentSessions: StateFlow<List<LearningSessionEntity>> = _activeProfileId
        .flatMapLatest { pid -> repository.getRecentSessions(pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val wordProgressList: StateFlow<List<WordProgressEntity>> = combine(
        _activeProfileId,
        _targetLanguage
    ) { pid, lang -> pid to lang.code }
        .flatMapLatest { (pid, code) -> repository.getWordProgressStream(code, pid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val proficiencyScore: StateFlow<Int> = combine(
        wordProgressList,
        _streakDays,
        dailyStats
    ) { progressList, streak, stats ->
        val mastered = progressList.count { it.isMastered }
        val totalTracked = progressList.size
        val avgAccuracy = if (stats.isNotEmpty()) stats.map { it.accuracy }.average().toFloat() else 0.9f
        DynamicDifficultyManager.calculateProficiencyScore(mastered, totalTracked, avgAccuracy, streak)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10)

    val difficultyConfig: StateFlow<DifficultyConfig> = combine(
        wordProgressList,
        _streakDays,
        dailyStats
    ) { progressList, streak, stats ->
        val mastered = progressList.count { it.isMastered }
        val totalTracked = progressList.size
        val avgAccuracy = if (stats.isNotEmpty()) stats.map { it.accuracy }.average().toFloat() else 0.9f
        val score = DynamicDifficultyManager.calculateProficiencyScore(mastered, totalTracked, avgAccuracy, streak)
        DynamicDifficultyManager.getDifficultyConfig(score)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DynamicDifficultyManager.getDifficultyConfig(10))

    // SRS: List of missed words that need re-practicing
    val missedWords: StateFlow<List<VocabularyItem>> = combine(
        wordProgressList,
        _targetLanguage
    ) { progressList, _ ->
        val progressMap = progressList.associateBy { it.wordId }
        repository.allVocabulary
            .filter { item ->
                val p = progressMap[item.id]
                p != null && p.errorCount > 0 && !p.isMastered
            }
            .sortedByDescending { item -> progressMap[item.id]?.errorCount ?: 0 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // SRS: List of mastered words
    val masteredWords: StateFlow<List<VocabularyItem>> = combine(
        wordProgressList,
        _targetLanguage
    ) { progressList, _ ->
        val masteredIds = progressList.filter { it.isMastered }.map { it.wordId }.toSet()
        repository.allVocabulary.filter { it.id in masteredIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // SM-2 Daily Smart Review Queue (strictly due words ordered by urgency)
    val dueReviewWords: StateFlow<List<VocabularyItem>> = combine(
        wordProgressList,
        _targetLanguage
    ) { progressList, _ ->
        val now = System.currentTimeMillis()
        val progressMap = progressList.associateBy { it.wordId }
        repository.allVocabulary
            .filter { item ->
                val p = progressMap[item.id]
                p != null && p.nextReviewAt <= now
            }
            .sortedWith(
                compareBy<VocabularyItem>(
                    { item -> progressMap[item.id]?.nextReviewAt ?: Long.MAX_VALUE },
                    { item -> -(progressMap[item.id]?.errorCount ?: 0) }
                )
            )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wordOfTheDay: VocabularyItem
        get() = repository.getWordOfTheDay(todayDateString())

    fun previewSm2Intervals(wordId: String): VocabularyRepository.Sm2IntervalPreview {
        val existing = wordProgressList.value.find { it.wordId == wordId }
        return repository.previewSm2Intervals(existing)
    }

    fun getSmartReviewSessionDeck(maxCards: Int = 10): List<VocabularyItem> {
        val due = dueReviewWords.value.take(maxCards)
        if (due.size >= 5) return due
        val trackedIds = wordProgressList.value.map { it.wordId }.toSet()
        val fresh = repository.allVocabulary.filter { it.id !in trackedIds && it !in due }
            .take((maxCards - due.size).coerceAtLeast(0))
        return due + fresh
    }

    /**
     * Suspends until active profile hydration finishes and builds the SM-2 session deck
     * directly from Room so deep-links (e.g. home-screen widget) never load a stale empty deck.
     */
    suspend fun loadSmartReviewSessionDeck(maxCards: Int = 10): List<VocabularyItem> {
        if (!_isProfileHydrated.value) {
            val pref = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
            val profiles = repository.getAllProfilesSnapshot()
            val resolved = profiles.find { it.id == pref.activeProfileId } ?: profiles.firstOrNull()
            val pid = resolved?.id ?: pref.activeProfileId
            val langCode = resolved?.languageCode ?: pref.activeLanguageCode
            return buildDeckFromProgress(repository.getWordProgressSnapshot(langCode, pid), maxCards)
        }
        val pid = _activeProfileId.value
        val langCode = _targetLanguage.value.code
        return buildDeckFromProgress(repository.getWordProgressSnapshot(langCode, pid), maxCards)
    }

    private fun buildDeckFromProgress(progressList: List<WordProgressEntity>, maxCards: Int): List<VocabularyItem> {
        val now = System.currentTimeMillis()
        val progressMap = progressList.associateBy { it.wordId }
        val due = repository.allVocabulary
            .filter { item ->
                val p = progressMap[item.id]
                p != null && p.nextReviewAt <= now
            }
            .sortedWith(
                compareBy<VocabularyItem>(
                    { item -> progressMap[item.id]?.nextReviewAt ?: Long.MAX_VALUE },
                    { item -> -(progressMap[item.id]?.errorCount ?: 0) }
                )
            )
            .take(maxCards)
        if (due.size >= 5) return due
        val trackedIds = progressMap.keys
        val fresh = repository.allVocabulary.filter { it.id !in trackedIds && it !in due }
            .take((maxCards - due.size).coerceAtLeast(0))
        return due + fresh
    }

    fun recordSm2Review(wordId: String, quality: VocabularyRepository.Sm2Quality) {
        val pid = _activeProfileId.value
        val langCode = _targetLanguage.value.code
        viewModelScope.launch {
            val newlyUnlocked = repository.recordSm2Review(wordId, langCode, quality, pid)
            val masteredCount = repository.getMasteredCountSnapshot(langCode, pid)
            val totalSessions = repository.getSessionCountSnapshot(pid)
            val profileStreak = repository.calculateConsecutiveStreak(repository.getAllDailyStatsSnapshot(pid))
            val profileBreaks = repository.getProfileById(pid)?.physicalBreaksCount ?: _physicalBreaksCompleted.value
            val evalUnlocked = repository.evaluateAndUnlockAchievements(
                masteredCount = masteredCount,
                streakDays = profileStreak,
                physicalBreaks = profileBreaks,
                totalSessions = totalSessions,
                profileId = pid
            )
            val allNewBadges = newlyUnlocked + evalUnlocked
            val badgeStars = allNewBadges.size * 50
            val answerStars = when (quality) {
                VocabularyRepository.Sm2Quality.AGAIN -> 0
                VocabularyRepository.Sm2Quality.GOOD -> 8
                VocabularyRepository.Sm2Quality.EASY -> 12
            }
            if (_activeProfileId.value == pid) {
                enqueueUnlockedBadges(allNewBadges)
                _points.value += badgeStars + answerStars
                when (quality) {
                    VocabularyRepository.Sm2Quality.AGAIN -> {
                        currentQuizStreak = 0
                        HapticFeedbackHelper.vibrateIncorrect()
                        SoundFxHelper.playWrongOops()
                        setMascotMood(MascotMood.ENCOURAGING, 1800)
                    }
                    VocabularyRepository.Sm2Quality.GOOD -> {
                        currentQuizStreak++
                        HapticFeedbackHelper.vibrateCorrect()
                        SoundFxHelper.playCorrectChime()
                        setMascotMood(MascotMood.HAPPY, 1800)
                    }
                    VocabularyRepository.Sm2Quality.EASY -> {
                        currentQuizStreak++
                        HapticFeedbackHelper.vibrateCorrect()
                        SoundFxHelper.playStarBurst()
                        setMascotMood(MascotMood.CELEBRATING, 2000)
                    }
                }
                persistActiveProfileStats(stars = _points.value)
            } else {
                addStarsToProfileInDb(pid, badgeStars + answerStars)
            }
        }
    }

    // Real Room-backed daily completed lessons count (never hardcoded)
    val todayLessonsCompleted: StateFlow<Int> = combine(
        recentSessions,
        dailyStats
    ) { sessions, stats ->
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val todayCal = java.util.Calendar.getInstance()
        val todayYear = todayCal.get(java.util.Calendar.YEAR)
        val todayDay = todayCal.get(java.util.Calendar.DAY_OF_YEAR)

        val sessionsToday = sessions.count { session ->
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = session.timestamp }
            cal.get(java.util.Calendar.YEAR) == todayYear &&
                cal.get(java.util.Calendar.DAY_OF_YEAR) == todayDay
        }
        val todayStat = stats.find { it.dateString == todayStr }
        val derivedFromWords = ((todayStat?.wordsPracticed ?: 0) + 2) / 3
        maxOf(sessionsToday, if ((todayStat?.wordsPracticed ?: 0) > 0) derivedFromWords else 0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Real Room-backed count of words practiced today for Daily Quests
    val todayWordsPracticed: StateFlow<Int> = dailyStats.map { stats ->
        val todayStr = todayDateString()
        stats.find { it.dateString == todayStr }?.wordsPracticed ?: 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Real Room-backed accuracy percentage across daily stats & word progress
    val todayAccuracyPercent: StateFlow<Int> = combine(
        dailyStats,
        wordProgressList
    ) { stats, progressList ->
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val todayStat = stats.find { it.dateString == todayStr }
        when {
            todayStat != null && todayStat.wordsPracticed > 0 ->
                (todayStat.accuracy * 100f).toInt().coerceIn(0, 100)
            progressList.isNotEmpty() -> {
                val totalCorrect = progressList.sumOf { it.correctCount }
                val totalAttempts = progressList.sumOf { it.correctCount + it.errorCount }
                if (totalAttempts > 0) ((totalCorrect * 100) / totalAttempts).coerceIn(0, 100) else 0
            }
            stats.isNotEmpty() ->
                (stats.map { it.accuracy }.average() * 100.0).toInt().coerceIn(0, 100)
            else -> 0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // ==========================================
    // Physical Break & Sedentary Reduction State
    // ==========================================
    private val _activePhysicalBreak = MutableStateFlow<PhysicalBreakQuest?>(null)
    val activePhysicalBreak: StateFlow<PhysicalBreakQuest?> = _activePhysicalBreak.asStateFlow()

    private val _isPhysicalBreakVisible = MutableStateFlow(false)
    val isPhysicalBreakVisible: StateFlow<Boolean> = _isPhysicalBreakVisible.asStateFlow()

    private val _isGameOrQuizActive = MutableStateFlow(false)
    val isGameOrQuizActive: StateFlow<Boolean> = _isGameOrQuizActive.asStateFlow()

    private val _physicalBreaksCompleted = MutableStateFlow(0)
    val physicalBreaksCompleted: StateFlow<Int> = _physicalBreaksCompleted.asStateFlow()

    private var periodicBreakJob: Job? = null
    private var questionsAnsweredCounter = 0

    fun setGameActive(active: Boolean) {
        _isGameOrQuizActive.value = active
    }

    init {
        // Welcome voice greeting on launch
        viewModelScope.launch {
            delay(600)
            speakLumi("Hi! I'm Lumi! Let's explore the world map together!")
        }

        // Hydrate active sibling profile & listen to Room DB preferences
        viewModelScope.launch {
            val pref = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
            val profiles = repository.getAllProfilesSnapshot()
            val resolvedProfile = profiles.find { it.id == pref.activeProfileId }
                ?: profiles.firstOrNull()
                ?: KidProfileEntity(
                    id = DEFAULT_PROFILE_ID,
                    name = _childName.value,
                    avatar = _childAvatar.value,
                    languageCode = pref.activeLanguageCode,
                    totalStarsEarned = pref.totalStarsEarned,
                    physicalBreaksCount = pref.physicalBreaksCount,
                    createdAt = 0L
                ).also { repository.saveProfile(it) }

            _loadedPrefsProfileId.value = null
            onProfileSwitchedHook?.invoke(resolvedProfile.id)
            _childName.value = resolvedProfile.name
            _childAvatar.value = resolvedProfile.avatar.ifBlank { "🦊" }
            _targetLanguage.value = TargetLanguage.fromCode(resolvedProfile.languageCode)
            _points.value = resolvedProfile.totalStarsEarned
            _physicalBreaksCompleted.value = resolvedProfile.physicalBreaksCount
            _isDailyReminderEnabled.value = pref.isNotificationsEnabled
            SoundFxHelper.setSoundEffectsEnabled(pref.isSoundEnabled)
            _activeProfileId.value = resolvedProfile.id
            if (onProfileSwitchedHook != null) {
                _loadedPrefsProfileId.value = resolvedProfile.id
            }
            _isProfileHydrated.value = true
        }

        // Keep sound & notification preferences reactive without clobbering active sibling state
        viewModelScope.launch {
            userPreferences.collect { pref ->
                SoundFxHelper.setSoundEffectsEnabled(pref.isSoundEnabled)
                _isDailyReminderEnabled.value = pref.isNotificationsEnabled
            }
        }

        // Dynamically track consecutive daily learning streak for the active sibling profile
        viewModelScope.launch {
            @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
            _activeProfileId
                .flatMapLatest { pid -> repository.getAllDailyStats(pid) }
                .collect { statsList ->
                    _streakDays.value = repository.calculateConsecutiveStreak(statsList)
                }
        }

        // Start periodic physical break timer (checks every 2.5 minutes of active session)
        startPeriodicPhysicalBreakTimer()
    }

    private fun startPeriodicPhysicalBreakTimer() {
        periodicBreakJob?.cancel()
        periodicBreakJob = viewModelScope.launch {
            while (true) {
                delay(900_000L) // 15 minutes healthy interval
                if (!_isPhysicalBreakVisible.value && !_isGameOrQuizActive.value) {
                    triggerPhysicalActivitySuggestion()
                }
            }
        }
    }

    fun triggerPhysicalActivitySuggestion(quest: PhysicalBreakQuest? = null) {
        if (_isGameOrQuizActive.value && quest == null) return
        val nextQuest = quest ?: PhysicalBreakCatalog.getRandomQuest(_activePhysicalBreak.value?.id)
        _activePhysicalBreak.value = nextQuest
        _isPhysicalBreakVisible.value = true

        // Play alert & speak prompt
        SoundFxHelper.playPop()
        setMascotMood(MascotMood.HAPPY, 4000)
        _mascotSpeechBubble.value = nextQuest.emoji
        speechHelper.speakLumi(nextQuest.spokenPrompt)
    }

    fun completePhysicalActivity(quest: PhysicalBreakQuest) {
        _isPhysicalBreakVisible.value = false
        _physicalBreaksCompleted.value += 1
        _points.value += quest.rewardPoints
        SoundFxHelper.playCelebrationFanfare()
        setMascotMood(MascotMood.SUPERSTAR, 3500)
        _mascotSpeechBubble.value = "🌟"
        speechHelper.speakLumi("Fantastic moving! You earned ${quest.rewardPoints} bonus stars!")

        viewModelScope.launch {
            persistActiveProfileStats(
                stars = _points.value,
                breaks = _physicalBreaksCompleted.value
            )
            repository.logSession(
                gameType = "physical_break",
                wordsPracticed = 1,
                accuracy = 1.0f,
                durationSeconds = quest.durationSeconds,
                profileId = _activeProfileId.value
            )
        }
    }

    fun dismissPhysicalActivity() {
        _isPhysicalBreakVisible.value = false
        _mascotSpeechBubble.value = null
    }

    fun setLanguage(language: TargetLanguage) {
        _targetLanguage.value = language
        SoundFxHelper.playPop()
        speakLumi("We are learning ${language.displayName} now! Let's go!")
        viewModelScope.launch {
            persistActiveProfileStats(languageCode = language.code)
        }
    }

    fun setDailyGoalMinutes(minutes: Int) {
        viewModelScope.launch {
            val current = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
            repository.saveUserPreferences(current.copy(dailyGoalMinutes = minutes))
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        SoundFxHelper.setSoundEffectsEnabled(enabled)
        viewModelScope.launch {
            val current = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
            repository.saveUserPreferences(current.copy(isSoundEnabled = enabled))
        }
    }

    fun setActiveCategory(category: LearningCategory?) {
        _activeCategory.value = category
    }

    fun toggleBilingualMode() {
        _bilingualMode.value = !_bilingualMode.value
        SoundFxHelper.playPop()
    }

    fun toggleTtsOfflineMode() {
        val next = !speechHelper.isOfflineMode.value
        speechHelper.setOfflineMode(next)
        SoundFxHelper.playPop()
        if (next) {
            speakLumi("Offline voice mode activated! Lumi can speak with local phonetics!")
        } else {
            speakLumi("Online network voice mode enabled!")
        }
    }

    fun setTtsOfflineMode(enabled: Boolean) {
        speechHelper.setOfflineMode(enabled)
    }

    fun setMascotMood(mood: MascotMood, durationMs: Long = 3000) {
        _mascotMood.value = mood
        if (mood != MascotMood.IDLE) {
            viewModelScope.launch {
                delay(durationMs)
                if (_mascotMood.value == mood) {
                    _mascotMood.value = MascotMood.IDLE
                }
            }
        }
    }

    fun speakWord(item: VocabularyItem, slowOverride: Boolean? = null) {
        val targetWord = item.translations[_targetLanguage.value.code] ?: item.englishWord
        setMascotMood(MascotMood.TALKING, 2000)
        _mascotSpeechBubble.value = item.emoji
        speechHelper.speakWord(targetWord, _targetLanguage.value, slowOverride = slowOverride)
        viewModelScope.launch {
            delay(2500)
            if (_mascotSpeechBubble.value == item.emoji) {
                _mascotSpeechBubble.value = null
            }
        }
    }

    fun speakPromptThenWord(
        englishIntro: String,
        item: VocabularyItem,
        mood: MascotMood = MascotMood.HAPPY,
        slowOverride: Boolean? = null
    ) {
        val targetWord = item.translations[_targetLanguage.value.code] ?: item.englishWord
        setMascotMood(mood, 3000)
        _mascotSpeechBubble.value = item.emoji
        speechHelper.speakPromptThenWord(englishIntro, targetWord, _targetLanguage.value, slowOverride = slowOverride)
        viewModelScope.launch {
            delay(3200)
            if (_mascotSpeechBubble.value == item.emoji) {
                _mascotSpeechBubble.value = null
            }
        }
    }

    fun speakLumi(text: String, mood: MascotMood = MascotMood.HAPPY) {
        setMascotMood(mood, 3000)
        _mascotSpeechBubble.value = "✨"
        speechHelper.speakLumi(text)
        viewModelScope.launch {
            delay(3000)
            if (_mascotSpeechBubble.value == "✨") {
                _mascotSpeechBubble.value = null
            }
        }
    }

    /**
     * Plays high-pitched, positive audio feedback when answering correctly
     */
    fun onAnswerGiven(wordId: String, isCorrect: Boolean) {
        val pid = _activeProfileId.value
        val langCode = _targetLanguage.value.code
        viewModelScope.launch {
            val newlyUnlocked = repository.recordAnswer(wordId, langCode, isCorrect, pid)
            val masteredCount = repository.getMasteredCountSnapshot(langCode, pid)
            val totalSessions = repository.getSessionCountSnapshot(pid)
            val profileStreak = repository.calculateConsecutiveStreak(repository.getAllDailyStatsSnapshot(pid))
            val profileBreaks = repository.getProfileById(pid)?.physicalBreaksCount ?: _physicalBreaksCompleted.value
            val evalUnlocked = repository.evaluateAndUnlockAchievements(
                masteredCount = masteredCount,
                streakDays = profileStreak,
                physicalBreaks = profileBreaks,
                totalSessions = totalSessions,
                profileId = pid
            )

            val allNewBadges = newlyUnlocked + evalUnlocked
            val deltaStars = (allNewBadges.size * 50) + if (isCorrect) 10 else 0

            if (_activeProfileId.value == pid) {
                enqueueUnlockedBadges(allNewBadges)
                _points.value += deltaStars

                if (isCorrect) {
                    currentQuizStreak++
                    HapticFeedbackHelper.vibrateCorrect()
                    SoundFxHelper.playCorrectChime()

                    if (currentQuizStreak >= 3) {
                        _quizFeedbackEvent.value = com.example.ui.components.QuizFeedbackType.PERFECT_STREAK
                        setMascotMood(MascotMood.SUPERSTAR, 2500)
                        SoundFxHelper.playStarBurst()
                    } else {
                        _quizFeedbackEvent.value = com.example.ui.components.QuizFeedbackType.SUCCESS
                        setMascotMood(MascotMood.CELEBRATING, 2200)
                    }
                } else {
                    currentQuizStreak = 0
                    HapticFeedbackHelper.vibrateIncorrect()
                    SoundFxHelper.playWrongOops()
                    _quizFeedbackEvent.value = com.example.ui.components.QuizFeedbackType.ENCOURAGEMENT
                    setMascotMood(MascotMood.ENCOURAGING, 2200)
                }

                persistActiveProfileStats(stars = _points.value)
            } else {
                addStarsToProfileInDb(pid, deltaStars)
            }

            questionsAnsweredCounter++
        }
    }

    /**
     * Plays triumphant fanfare and awards stars when completing a lesson
     */
    fun onSessionCompleted(gameType: String, practicedCount: Int, correctCount: Int, durationSeconds: Int) {
        val safePracticed = practicedCount.coerceAtLeast(0)
        val safeCorrect = if (safePracticed > 0) correctCount.coerceIn(0, safePracticed) else correctCount.coerceAtLeast(0)
        val accuracy = if (safePracticed > 0) (safeCorrect.toFloat() / safePracticed).coerceIn(0f, 1f) else 1.0f
        _completedSessionEvents.value += 1
        val pid = _activeProfileId.value
        val langCode = _targetLanguage.value.code
        viewModelScope.launch {
            repository.logSession(gameType, safePracticed, accuracy, durationSeconds.coerceAtLeast(1), pid)
            val masteredCount = repository.getMasteredCountSnapshot(langCode, pid)
            val totalSessions = repository.getSessionCountSnapshot(pid)
            val profileStreak = repository.calculateConsecutiveStreak(repository.getAllDailyStatsSnapshot(pid))
            val profileBreaks = repository.getProfileById(pid)?.physicalBreaksCount ?: _physicalBreaksCompleted.value
            val newlyUnlocked = repository.evaluateAndUnlockAchievements(
                masteredCount = masteredCount,
                streakDays = profileStreak,
                physicalBreaks = profileBreaks,
                totalSessions = totalSessions,
                profileId = pid
            )

            val deltaStars = (safeCorrect * 15) + (newlyUnlocked.size * 50)
            if (_activeProfileId.value == pid) {
                _points.value += deltaStars
                HapticFeedbackHelper.vibrateCelebration()
                enqueueUnlockedBadges(newlyUnlocked)
                persistActiveProfileStats(stars = _points.value)

                _quizFeedbackEvent.value = com.example.ui.components.QuizFeedbackType.CELEBRATION
                SoundFxHelper.playLessonCompleteFanfare()
                setMascotMood(MascotMood.SUPERSTAR, 4000)
                speakLumi("Hooray! You completed the lesson! Look at all your stars!", MascotMood.SUPERSTAR)
            } else {
                addStarsToProfileInDb(pid, deltaStars)
            }
        }
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun setDarkMode(dark: Boolean) {
        _isDarkMode.value = dark
    }

    fun toggleDailyReminder(context: android.content.Context) {
        val next = !_isDailyReminderEnabled.value
        _isDailyReminderEnabled.value = next
        if (next) {
            com.example.service.LumiDailyReminderScheduler.scheduleDailyReminder(context, 18, 0)
        } else {
            com.example.service.LumiDailyReminderScheduler.cancelDailyReminder(context)
            com.example.service.DailyReminderWorker.cancelDailyReminder(context)
            com.example.service.LumiQuestSchedulerService.cancelScheduledQuests(context)
        }
        viewModelScope.launch {
            val current = repository.getUserPreferencesSnapshot() ?: UserPreferencesEntity()
            repository.saveUserPreferences(current.copy(isNotificationsEnabled = next))
        }
    }

    fun testDailyReminder(context: android.content.Context) {
        com.example.service.LumiDailyReminderScheduler.showDailyStreakReminderNotification(
            context = context,
            currentStreak = streakDays.value,
            targetLanguageName = _targetLanguage.value.displayName
        )
    }

    fun speakQuizPrompt(prompt: String) {
        speakLumi(prompt, MascotMood.TALKING)
    }

    fun speakPhraseAloud(
        phrase: String,
        targetLanguage: TargetLanguage = _targetLanguage.value,
        slowOverride: Boolean? = null
    ) {
        speechHelper.speakWord(phrase, targetLanguage, slowOverride = slowOverride)
    }

    fun dismissUnlockedBadgeEvent() {
        _unlockedBadgeEvent.value = if (pendingBadgeQueue.isNotEmpty()) pendingBadgeQueue.removeFirst() else null
    }

    fun dismissQuizFeedback() {
        _quizFeedbackEvent.value = null
    }

    fun triggerAchievementBadge(badge: BadgeEntity) {
        enqueueUnlockedBadges(listOf(badge))
        _points.value += 50
        viewModelScope.launch {
            persistActiveProfileStats(stars = _points.value)
        }
    }

    fun recordDailyPractice(wordsPracticed: Int, accuracy: Float, durationSeconds: Int) {
        val pid = _activeProfileId.value
        val langCode = _targetLanguage.value.code
        viewModelScope.launch {
            repository.recordDailyActivity(wordsPracticed, accuracy.coerceIn(0f, 1f), durationSeconds, pid)
            val masteredCount = repository.getMasteredCountSnapshot(langCode, pid)
            val totalSessions = repository.getSessionCountSnapshot(pid)
            val profileStreak = repository.calculateConsecutiveStreak(repository.getAllDailyStatsSnapshot(pid))
            val profileBreaks = repository.getProfileById(pid)?.physicalBreaksCount ?: _physicalBreaksCompleted.value
            val newlyUnlocked = repository.evaluateAndUnlockAchievements(
                masteredCount = masteredCount,
                streakDays = profileStreak,
                physicalBreaks = profileBreaks,
                totalSessions = totalSessions,
                profileId = pid
            )
            if (newlyUnlocked.isNotEmpty()) {
                val badgeStars = newlyUnlocked.size * 50
                if (_activeProfileId.value == pid) {
                    enqueueUnlockedBadges(newlyUnlocked)
                    _points.value += badgeStars
                    persistActiveProfileStats(stars = _points.value)
                } else {
                    addStarsToProfileInDb(pid, badgeStars)
                }
            }
        }
    }

    /**
     * Plays real-world sound effects fetched from Freesound API
     */
    fun playRealSoundEffect(wordId: String) {
        viewModelScope.launch {
            SoundFxHelper.playPop()
            val soundUrl = freesoundRepository.getSoundForWord(wordId)
            if (!soundUrl.isNullOrBlank()) {
                SoundFxHelper.playSoundUrl(soundUrl)
            } else {
                SoundFxHelper.playStarBurst()
            }
        }
    }

    /**
     * SRS Prioritized Word Retrieval:
     * Prioritizes missed / incorrect words first in upcoming learning sessions!
     */
    fun getPrioritizedWordsForSession(
        category: LearningCategory? = null,
        count: Int = 4
    ): List<VocabularyItem> {
        val pool = if (category != null) {
            repository.getWordsByCategory(category)
        } else {
            repository.allVocabulary
        }

        val progressMap = wordProgressList.value.associateBy { it.wordId }
        val now = System.currentTimeMillis()

        val missed = mutableListOf<VocabularyItem>()
        val due = mutableListOf<VocabularyItem>()
        val unpracticed = mutableListOf<VocabularyItem>()
        val mastered = mutableListOf<VocabularyItem>()

        for (item in pool) {
            val prog = progressMap[item.id]
            when {
                prog == null -> unpracticed.add(item)
                prog.isMastered -> mastered.add(item)
                prog.errorCount > 0 -> missed.add(item)
                prog.nextReviewAt <= now -> due.add(item)
                else -> unpracticed.add(item)
            }
        }

        // Sort missed words by error count descending (words child struggled with most come first)
        missed.sortByDescending { progressMap[it.id]?.errorCount ?: 0 }

        val result = mutableListOf<VocabularyItem>()
        result.addAll(missed)
        result.addAll(due.filter { it !in result })
        result.addAll(unpracticed.shuffled().filter { it !in result })
        result.addAll(mastered.shuffled().filter { it !in result })

        return result.take(count)
    }

    fun getWordsForCategory(category: LearningCategory): List<VocabularyItem> {
        return repository.getWordsByCategory(category)
    }

    fun getAllWords(): List<VocabularyItem> = repository.allVocabulary

    fun triggerMilestone(milestone: LearningMilestoneType) {
        _activeMilestone.value = milestone
        _points.value += milestone.bonusStars
        setMascotMood(MascotMood.SUPERSTAR, 5000L)
        _mascotSpeechBubble.value = "🎉"
        viewModelScope.launch {
            persistActiveProfileStats(stars = _points.value)
        }
    }

    fun dismissMilestone() {
        _activeMilestone.value = null
        setMascotMood(MascotMood.HAPPY, 2000L)
        _mascotSpeechBubble.value = null
    }

    val allVocabulary: List<VocabularyItem>
        get() = repository.allVocabulary

    val currentCategoryWords: List<VocabularyItem>
        get() {
            val cat = _activeCategory.value
            return if (cat != null) repository.allVocabulary.filter { it.category == cat } else repository.allVocabulary
        }

    fun reloadContent() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                repository.seedInitialDataIfNeeded()
                kotlinx.coroutines.delay(300)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to load content"
            } finally {
                _isLoading.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        periodicBreakJob?.cancel()
        speechHelper.stop()
    }

    class Factory(
        private val repository: VocabularyRepository,
        private val speechHelper: SpeechHelper,
        private val freesoundRepository: FreesoundRepository = FreesoundRepository(),
        private val giphyRepository: GiphyRepository = GiphyRepository(),
        private val pixabayRepository: PixabayRepository = PixabayRepository(),
        private val freeDictionaryRepository: FreeDictionaryRepository = FreeDictionaryRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LumiViewModel(
                repository,
                speechHelper,
                freesoundRepository,
                giphyRepository,
                pixabayRepository,
                freeDictionaryRepository
            ) as T
        }
    }
}
