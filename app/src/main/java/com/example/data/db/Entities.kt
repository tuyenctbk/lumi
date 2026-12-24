package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

const val DEFAULT_PROFILE_ID = "default"

/**
 * KidProfileEntity
 *
 * Represents a local sibling learner profile on this device.
 * Each profile owns isolated stars, language, streak, badges, sessions, and SM-2 progress.
 */
@Entity(tableName = "kid_profiles")
data class KidProfileEntity(
    @PrimaryKey val id: String = DEFAULT_PROFILE_ID,
    val name: String = "",
    val avatar: String = "🦊",
    val languageCode: String = "es",
    val totalStarsEarned: Int = 0,
    val physicalBreaksCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * WordProgressEntity
 *
 * Room Database entity tracking individual vocabulary learning progress,
 * error frequencies, and SuperMemo SM-2 style Spaced Repetition (SRS) variables
 * scoped per local sibling profile.
 */
@Entity(
    tableName = "word_progress",
    primaryKeys = ["profileId", "languageCode", "wordId"]
)
data class WordProgressEntity(
    val profileId: String = DEFAULT_PROFILE_ID,
    val wordId: String,
    val languageCode: String,
    val correctCount: Int = 0,
    val errorCount: Int = 0,
    val streak: Int = 0,
    val lastReviewedAt: Long = System.currentTimeMillis(),
    val nextReviewAt: Long = System.currentTimeMillis(),
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 1,
    val isMastered: Boolean = false,
    val isFavorite: Boolean = false
) {
    /**
     * Calculates the historical accuracy / retention rate for this item.
     */
    val accuracy: Float
        get() {
            val total = correctCount + errorCount
            return if (total == 0) 1.0f else correctCount.toFloat() / total
        }
}

@Entity(
    tableName = "badges",
    primaryKeys = ["profileId", "id"]
)
data class BadgeEntity(
    val profileId: String = DEFAULT_PROFILE_ID,
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val unlockedAt: Long = System.currentTimeMillis(),
    val categoryId: String = ""
)

@Entity(tableName = "learning_sessions")
data class LearningSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: String = DEFAULT_PROFILE_ID,
    val timestamp: Long = System.currentTimeMillis(),
    val gameType: String,
    val wordsPracticed: Int,
    val accuracy: Float,
    val durationSeconds: Int
)

@Entity(
    tableName = "daily_learning_stats",
    primaryKeys = ["profileId", "dateString"]
)
data class DailyLearningStatsEntity(
    val profileId: String = DEFAULT_PROFILE_ID,
    val dateString: String, // Format: yyyy-MM-dd
    val dayLabel: String,               // Mon, Tue, etc.
    val wordsPracticed: Int = 0,
    val correctCount: Int = 0,
    val minutesPracticed: Int = 0,
    val sessionsCompleted: Int = 0,
    val accuracy: Float = 1.0f,
    val isGoalMet: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val activeProfileId: String = DEFAULT_PROFILE_ID,
    val activeLanguageCode: String = "es",
    val dailyGoalMinutes: Int = 10,
    val isSoundEnabled: Boolean = true,
    val isNotificationsEnabled: Boolean = true,
    val totalStarsEarned: Int = 0,
    val physicalBreaksCount: Int = 0
)

/**
 * Lesson
 *
 * Room Database entity storing individual language learning lessons, categories,
 * target language, exercise counts, and completion status.
 */
@Entity(tableName = "lessons")
data class Lesson(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val languageCode: String,
    val totalExercises: Int = 5,
    val completedExercises: Int = 0,
    val isCompleted: Boolean = false,
    val score: Int = 0,
    val lastAccessedAt: Long = System.currentTimeMillis()
)
typealias LessonEntity = Lesson

/**
 * Progress
 *
 * Room Database entity storing user's exercise-level and lesson-level progress,
 * scores, accuracy rates, and completion history.
 */
@Entity(tableName = "progress")
data class Progress(
    @PrimaryKey val id: String,
    val lessonId: String,
    val exerciseId: String = "",
    val languageCode: String,
    val score: Int = 0,
    val accuracy: Float = 1.0f,
    val isCompleted: Boolean = true,
    val completedAt: Long = System.currentTimeMillis(),
    val attemptsCount: Int = 1
)
typealias ProgressEntity = Progress
