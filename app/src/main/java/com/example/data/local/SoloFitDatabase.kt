package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HunterProfileEntity::class,
        DailyQuestEntity::class,
        WorkoutLogEntity::class,
        LifeGoalEntity::class,
        AiTrackEntity::class,
        RivalEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class SoloFitDatabase : RoomDatabase() {
    abstract fun soloFitDao(): SoloFitDao

    companion object {
        @Volatile
        private var INSTANCE: SoloFitDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE hunter_profile ADD COLUMN hairColorKey TEXT NOT NULL DEFAULT 'MIDNIGHT'")
                db.execSQL("ALTER TABLE hunter_profile ADD COLUMN skinToneKey TEXT NOT NULL DEFAULT 'FAIR'")
                db.execSQL("ALTER TABLE hunter_profile ADD COLUMN hasChosenHero INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rivals ADD COLUMN hairColorKey TEXT NOT NULL DEFAULT 'SILVER'")
                db.execSQL("ALTER TABLE rivals ADD COLUMN skinToneKey TEXT NOT NULL DEFAULT 'FAIR'")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rivals ADD COLUMN rivalUid TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE hunter_profile ADD COLUMN lastClassChangeAtMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE hunter_profile ADD COLUMN myFriendCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE rivals ADD COLUMN todaySteps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rivals ADD COLUMN weeklySteps INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE hunter_profile ADD COLUMN bodyType TEXT NOT NULL DEFAULT 'BOY'")
                db.execSQL("ALTER TABLE hunter_profile ADD COLUMN headgearKey TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE rivals ADD COLUMN bodyType TEXT NOT NULL DEFAULT 'GIRL'")
                db.execSQL("ALTER TABLE rivals ADD COLUMN headgearKey TEXT NOT NULL DEFAULT 'NONE'")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_quests ADD COLUMN isCustom INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE daily_quests ADD COLUMN isRecurringDaily INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE daily_quests ADD COLUMN subTasksJson TEXT NOT NULL DEFAULT '[]'")

                db.execSQL("ALTER TABLE workout_logs ADD COLUMN externalRecordId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workout_logs ADD COLUMN sourceApp TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workout_logs ADD COLUMN caloriesBurned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_logs ADD COLUMN distanceMeters INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_logs ADD COLUMN avgHeartRate INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS life_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT 'Sobriety',
                        goalType TEXT NOT NULL DEFAULT 'ABSTINENCE',
                        motivationNote TEXT NOT NULL DEFAULT '',
                        streakDays INTEGER NOT NULL DEFAULT 0,
                        bestStreakDays INTEGER NOT NULL DEFAULT 0,
                        totalCleanDays INTEGER NOT NULL DEFAULT 0,
                        cravingsResisted INTEGER NOT NULL DEFAULT 0,
                        lastCheckInDateKey TEXT NOT NULL DEFAULT '',
                        lastSlipDateKey TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SoloFitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SoloFitDatabase::class.java,
                    "solofit_hunter_db"
                )
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
