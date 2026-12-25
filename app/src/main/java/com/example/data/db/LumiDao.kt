package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LumiDao {
    // Kid Profiles
    @Query("SELECT * FROM kid_profiles ORDER BY createdAt ASC")
    fun getAllProfiles(): Flow<List<KidProfileEntity>>

    @Query("SELECT * FROM kid_profiles ORDER BY createdAt ASC")
    suspend fun getAllProfilesSnapshot(): List<KidProfileEntity>

    @Query("SELECT * FROM kid_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): KidProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: KidProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIfAbsent(profile: KidProfileEntity)

    @Query("DELETE FROM kid_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String)

    @Query("DELETE FROM word_progress WHERE profileId = :profileId")
    suspend fun deleteAllProgressForProfile(profileId: String)

    @Query("DELETE FROM badges WHERE profileId = :profileId")
    suspend fun deleteAllBadgesForProfile(profileId: String)

    @Query("DELETE FROM learning_sessions WHERE profileId = :profileId")
    suspend fun deleteAllSessionsForProfile(profileId: String)

    @Query("DELETE FROM daily_learning_stats WHERE profileId = :profileId")
    suspend fun deleteAllDailyStatsForProfile(profileId: String)

    @Transaction
    suspend fun deleteProfileCascade(profileId: String) {
        deleteAllProgressForProfile(profileId)
        deleteAllBadgesForProfile(profileId)
        deleteAllSessionsForProfile(profileId)
        deleteAllDailyStatsForProfile(profileId)
        deleteProfile(profileId)
    }

    // Word Progress (Profile-scoped)
    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode")
    fun getAllProgress(langCode: String, profileId: String = DEFAULT_PROFILE_ID): Flow<List<WordProgressEntity>>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode")
    suspend fun getAllProgressSnapshot(langCode: String, profileId: String = DEFAULT_PROFILE_ID): List<WordProgressEntity>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode AND wordId = :wordId LIMIT 1")
    suspend fun getProgressForWord(wordId: String, langCode: String, profileId: String = DEFAULT_PROFILE_ID): WordProgressEntity?

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode AND nextReviewAt <= :currentTime")
    fun getWordsDueForReview(langCode: String, currentTime: Long, profileId: String = DEFAULT_PROFILE_ID): Flow<List<WordProgressEntity>>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode AND isMastered = 1")
    fun getMasteredWords(langCode: String, profileId: String = DEFAULT_PROFILE_ID): Flow<List<WordProgressEntity>>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode AND errorCount > 0 ORDER BY errorCount DESC")
    fun getWordsWithErrors(langCode: String, profileId: String = DEFAULT_PROFILE_ID): Flow<List<WordProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: WordProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgressList(list: List<WordProgressEntity>)

    @Query("DELETE FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode AND wordId = :wordId")
    suspend fun deleteProgress(wordId: String, langCode: String, profileId: String = DEFAULT_PROFILE_ID)

    @Query("DELETE FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode")
    suspend fun clearProgressForLanguage(langCode: String, profileId: String = DEFAULT_PROFILE_ID)

    // Badges (Profile-scoped)
    @Query("SELECT * FROM badges WHERE profileId = :profileId ORDER BY unlockedAt DESC")
    fun getAllBadges(profileId: String = DEFAULT_PROFILE_ID): Flow<List<BadgeEntity>>

    @Query("SELECT * FROM badges WHERE profileId = :profileId")
    suspend fun getAllBadgesSnapshot(profileId: String = DEFAULT_PROFILE_ID): List<BadgeEntity>

    @Query("SELECT * FROM badges WHERE profileId = :profileId AND id = :id LIMIT 1")
    suspend fun getBadgeById(id: String, profileId: String = DEFAULT_PROFILE_ID): BadgeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockBadge(badge: BadgeEntity)

    @Query("SELECT COUNT(*) FROM badges WHERE profileId = :profileId")
    fun getBadgeCount(profileId: String = DEFAULT_PROFILE_ID): Flow<Int>

    // Learning Sessions (Profile-scoped)
    @Query("SELECT * FROM learning_sessions WHERE profileId = :profileId ORDER BY timestamp DESC LIMIT 30")
    fun getRecentSessions(profileId: String = DEFAULT_PROFILE_ID): Flow<List<LearningSessionEntity>>

    @Insert
    suspend fun logSession(session: LearningSessionEntity)

    @Query("SELECT COUNT(*) FROM learning_sessions WHERE profileId = :profileId")
    suspend fun getSessionCountSnapshot(profileId: String = DEFAULT_PROFILE_ID): Int

    @Query("SELECT COUNT(*) FROM word_progress WHERE profileId = :profileId AND isMastered = 1 AND languageCode = :langCode")
    fun getMasteredCount(langCode: String, profileId: String = DEFAULT_PROFILE_ID): Flow<Int>

    @Query("SELECT COUNT(*) FROM word_progress WHERE profileId = :profileId AND isMastered = 1 AND languageCode = :langCode")
    suspend fun getMasteredCountSnapshot(langCode: String, profileId: String = DEFAULT_PROFILE_ID): Int

    @Query("SELECT COUNT(*) FROM word_progress WHERE profileId = :profileId AND languageCode = :langCode")
    fun getTotalTrackedWordsCount(langCode: String, profileId: String = DEFAULT_PROFILE_ID): Flow<Int>

    // Daily Learning Stats (Profile-scoped)
    @Query("SELECT * FROM daily_learning_stats WHERE profileId = :profileId ORDER BY dateString DESC LIMIT 7")
    fun getRecent7DaysStats(profileId: String = DEFAULT_PROFILE_ID): Flow<List<DailyLearningStatsEntity>>

    @Query("SELECT * FROM daily_learning_stats WHERE profileId = :profileId ORDER BY dateString DESC")
    fun getAllDailyStats(profileId: String = DEFAULT_PROFILE_ID): Flow<List<DailyLearningStatsEntity>>

    @Query("SELECT * FROM daily_learning_stats WHERE profileId = :profileId ORDER BY dateString DESC")
    suspend fun getAllDailyStatsSnapshot(profileId: String = DEFAULT_PROFILE_ID): List<DailyLearningStatsEntity>

    @Query("SELECT * FROM daily_learning_stats WHERE profileId = :profileId AND dateString = :dateString LIMIT 1")
    suspend fun getDailyStatForDate(dateString: String, profileId: String = DEFAULT_PROFILE_ID): DailyLearningStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDailyStat(stat: DailyLearningStatsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyStatsList(list: List<DailyLearningStatsEntity>)

    // User Preferences Queries
    @Query("SELECT * FROM user_preferences WHERE id = 1 LIMIT 1")
    fun getUserPreferencesFlow(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 1 LIMIT 1")
    suspend fun getUserPreferencesSnapshot(): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserPreferences(preferences: UserPreferencesEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserPreferencesIfAbsent(preferences: UserPreferencesEntity)

    // Lesson Queries & Operations
    @Query("SELECT * FROM lessons WHERE languageCode = :langCode ORDER BY lastAccessedAt DESC")
    fun getAllLessons(langCode: String): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonById(id: String): Lesson?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: Lesson)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<Lesson>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLessonsIfAbsent(lessons: List<Lesson>)

    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun getTotalLessonCount(): Int

    @Update
    suspend fun updateLesson(lesson: Lesson)

    @Query("SELECT COUNT(*) FROM lessons WHERE languageCode = :langCode AND isCompleted = 1")
    fun getCompletedLessonsCount(langCode: String): Flow<Int>

    // Progress Queries & Operations
    @Query("SELECT * FROM progress WHERE languageCode = :langCode ORDER BY completedAt DESC")
    fun getAllProgressHistory(langCode: String): Flow<List<Progress>>

    @Query("SELECT * FROM progress WHERE lessonId = :lessonId ORDER BY completedAt DESC")
    fun getProgressForLesson(lessonId: String): Flow<List<Progress>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordProgress(progress: Progress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordProgressList(list: List<Progress>)
}
