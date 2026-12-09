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
        AiTrackEntity::class,
        RivalEntity::class
    ],
    version = 4,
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

        fun getInstance(context: Context): SoloFitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SoloFitDatabase::class.java,
                    "solofit_hunter_db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
