package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VocabularyItemEntity::class,
        KidProfileEntity::class,
        WordProgressEntity::class,
        BadgeEntity::class,
        LearningSessionEntity::class,
        DailyLearningStatsEntity::class,
        UserPreferencesEntity::class,
        Lesson::class,
        Progress::class
    ],
    version = 6,
    exportSchema = false
)
abstract class LumiDatabase : RoomDatabase() {
    abstract fun lumiDao(): LumiDao
    abstract fun vocabularyDao(): VocabularyDao

    companion object {
        @Volatile
        private var INSTANCE: LumiDatabase? = null

        /**
         * Lossless v4 -> v5 migration introducing local sibling profiles (`kid_profiles`)
         * and scoping `word_progress`, `badges`, `learning_sessions`, and `daily_learning_stats`
         * by `profileId` (preserving all existing progress under `'default'`).
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kid_profiles` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `avatar` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `totalStarsEarned` INTEGER NOT NULL,
                        `physicalBreaksCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                // Seed the default profile from existing user_preferences if present
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `kid_profiles` (`id`, `name`, `avatar`, `languageCode`, `totalStarsEarned`, `physicalBreaksCount`, `createdAt`)
                    SELECT 'default', '', '🦊', `activeLanguageCode`, `totalStarsEarned`, `physicalBreaksCount`, 0
                    FROM `user_preferences` WHERE `id` = 1
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `kid_profiles` (`id`, `name`, `avatar`, `languageCode`, `totalStarsEarned`, `physicalBreaksCount`, `createdAt`)
                    VALUES ('default', '', '🦊', 'es', 0, 0, 0)
                    """.trimIndent()
                )

                // Add activeProfileId to user_preferences
                db.execSQL(
                    "ALTER TABLE `user_preferences` ADD COLUMN `activeProfileId` TEXT NOT NULL DEFAULT 'default'"
                )

                // Recreate word_progress with composite PK (profileId, wordId)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `word_progress_new` (
                        `profileId` TEXT NOT NULL,
                        `wordId` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `errorCount` INTEGER NOT NULL,
                        `streak` INTEGER NOT NULL,
                        `lastReviewedAt` INTEGER NOT NULL,
                        `nextReviewAt` INTEGER NOT NULL,
                        `easeFactor` REAL NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `isMastered` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`, `wordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `word_progress_new`
                    (`profileId`, `wordId`, `languageCode`, `correctCount`, `errorCount`, `streak`, `lastReviewedAt`, `nextReviewAt`, `easeFactor`, `intervalDays`, `isMastered`, `isFavorite`)
                    SELECT 'default', `wordId`, `languageCode`, `correctCount`, `errorCount`, `streak`, `lastReviewedAt`, `nextReviewAt`, `easeFactor`, `intervalDays`, `isMastered`, `isFavorite`
                    FROM `word_progress`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `word_progress`")
                db.execSQL("ALTER TABLE `word_progress_new` RENAME TO `word_progress`")

                // Recreate badges with composite PK (profileId, id)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `badges_new` (
                        `profileId` TEXT NOT NULL,
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `iconEmoji` TEXT NOT NULL,
                        `unlockedAt` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        PRIMARY KEY(`profileId`, `id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `badges_new` (`profileId`, `id`, `title`, `description`, `iconEmoji`, `unlockedAt`, `categoryId`)
                    SELECT 'default', `id`, `title`, `description`, `iconEmoji`, `unlockedAt`, `categoryId`
                    FROM `badges`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `badges`")
                db.execSQL("ALTER TABLE `badges_new` RENAME TO `badges`")

                // Recreate daily_learning_stats with composite PK (profileId, dateString)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_learning_stats_new` (
                        `profileId` TEXT NOT NULL,
                        `dateString` TEXT NOT NULL,
                        `dayLabel` TEXT NOT NULL,
                        `wordsPracticed` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `minutesPracticed` INTEGER NOT NULL,
                        `sessionsCompleted` INTEGER NOT NULL,
                        `accuracy` REAL NOT NULL,
                        `isGoalMet` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`, `dateString`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `daily_learning_stats_new`
                    (`profileId`, `dateString`, `dayLabel`, `wordsPracticed`, `correctCount`, `minutesPracticed`, `sessionsCompleted`, `accuracy`, `isGoalMet`, `timestamp`)
                    SELECT 'default', `dateString`, `dayLabel`, `wordsPracticed`, `correctCount`, `minutesPracticed`, `sessionsCompleted`, `accuracy`, `isGoalMet`, `timestamp`
                    FROM `daily_learning_stats`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `daily_learning_stats`")
                db.execSQL("ALTER TABLE `daily_learning_stats_new` RENAME TO `daily_learning_stats`")

                // Add profileId to learning_sessions
                db.execSQL(
                    "ALTER TABLE `learning_sessions` ADD COLUMN `profileId` TEXT NOT NULL DEFAULT 'default'"
                )
            }
        }

        /**
         * Lossless v5 -> v6 migration adding `languageCode` to the `word_progress`
         * primary key so progress for the same word across different target languages
         * does not collide or overwrite each other.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `word_progress_v6` (
                        `profileId` TEXT NOT NULL,
                        `wordId` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `errorCount` INTEGER NOT NULL,
                        `streak` INTEGER NOT NULL,
                        `lastReviewedAt` INTEGER NOT NULL,
                        `nextReviewAt` INTEGER NOT NULL,
                        `easeFactor` REAL NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `isMastered` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`, `languageCode`, `wordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO `word_progress_v6`
                    (`profileId`, `wordId`, `languageCode`, `correctCount`, `errorCount`, `streak`, `lastReviewedAt`, `nextReviewAt`, `easeFactor`, `intervalDays`, `isMastered`, `isFavorite`)
                    SELECT `profileId`, `wordId`, `languageCode`, `correctCount`, `errorCount`, `streak`, `lastReviewedAt`, `nextReviewAt`, `easeFactor`, `intervalDays`, `isMastered`, `isFavorite`
                    FROM `word_progress`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `word_progress`")
                db.execSQL("ALTER TABLE `word_progress_v6` RENAME TO `word_progress`")
            }
        }

        fun getInstance(context: Context): LumiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumiDatabase::class.java,
                    "lumi_learning.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
