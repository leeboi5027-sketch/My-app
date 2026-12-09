package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hunter_profile")
data class HunterProfileEntity(
    @PrimaryKey val id: Int = 1,
    val hunterName: String = "Shadow Rookie",
    val level: Int = 1,
    val currentXp: Int = 0,
    val totalXp: Int = 0,
    val weeklyXp: Int = 0,
    val coins: Int = 0,
    val streakDays: Int = 0,
    val strength: Int = 10,
    val agility: Int = 10,
    val vitality: Int = 10,
    val endurance: Int = 10,
    val perception: Int = 10,
    val availableStatPoints: Int = 0,
    val equippedTitle: String = "Awakened Novice",
    val unlockedTitlesCsv: String = "Awakened Novice",
    val weeklyGoalDays: Int = 4,
    val lastQuestDate: String = "",
    val lastBonusDate: String = "",
    val lastWeekKey: String = "",
    // Steps via Health Connect (Fitbit / Samsung Health)
    val todaySteps: Int = 0,
    val weeklySteps: Int = 0,
    val stepSourcesCsv: String = "",
    val awardedStepThousandsToday: Int = 0,
    val lastStepDateKey: String = "",
    // Customizable Anime Hunter Character
    val characterClass: String = "MONARCH",
    val bodyType: String = "BOY",
    val headgearKey: String = "NONE",
    val auraKey: String = "CYAN",
    val hairStyle: String = "SPIKED",
    val hairColorKey: String = "MIDNIGHT",
    val skinToneKey: String = "FAIR",
    val weaponKey: String = "FISTS",
    val unlockedGearCsv: String = "FISTS,DAGGERS",
    val hasChosenHero: Boolean = false,
    val lastClassChangeAtMs: Long = 0L,
    val myFriendCode: String = ""
)

@Entity(tableName = "daily_quests")
data class DailyQuestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val questDate: String,
    val slotIndex: Int,
    val title: String,
    val description: String,
    val category: String,
    val targetValue: Int,
    val currentValue: Int = 0,
    val unit: String,
    val xpReward: Int,
    val coinReward: Int,
    val statType: String,
    val statReward: Int = 1,
    val isCompleted: Boolean = false,
    val isCustom: Boolean = false,
    val isRecurringDaily: Boolean = false,
    val subTasksJson: String = "[]"
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val exerciseName: String,
    val category: String,
    val sets: Int,
    val reps: Int,
    val weightLbs: Int,
    val durationMinutes: Int,
    val notes: String = "",
    val xpEarned: Int,
    val coinsEarned: Int,
    val statType: String,
    val statGain: Int,
    val dateKey: String,
    val weekKey: String,
    val externalRecordId: String = "",
    val sourceApp: String = "",
    val caloriesBurned: Int = 0,
    val distanceMeters: Int = 0,
    val avgHeartRate: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "life_goals")
data class LifeGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String = "Sobriety",
    val goalType: String = "ABSTINENCE",
    val motivationNote: String = "",
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val totalCleanDays: Int = 0,
    val cravingsResisted: Int = 0,
    val lastCheckInDateKey: String = "",
    val lastSlipDateKey: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_tracks")
data class AiTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subtitle: String,
    val genre: String,
    val bpm: Int,
    val musicalKey: String,
    val energyLevel: String,
    val kickStepsCsv: String,
    val snareStepsCsv: String,
    val hihatStepsCsv: String,
    val bassMidiCsv: String,
    val leadMidiCsv: String,
    val chordRootsCsv: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "rivals")
data class RivalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val relationshipTag: String,
    val hunterCode: String = "",
    val rivalUid: String = "",
    val level: Int = 1,
    val rank: String = "E",
    val weeklyXp: Int = 0,
    val totalXp: Int = 0,
    val streakDays: Int = 0,
    val weeklyWorkouts: Int = 0,
    val todaySteps: Int = 0,
    val weeklySteps: Int = 0,
    val questsCompleted: Int = 0,
    val challengeGoalXp: Int = 1000,
    val isPinned: Boolean = false,
    val characterClass: String = "VALKYRIE",
    val bodyType: String = "GIRL",
    val headgearKey: String = "NONE",
    val auraKey: String = "VIOLET",
    val hairStyle: String = "TWINTAILS",
    val hairColorKey: String = "SILVER",
    val skinToneKey: String = "FAIR",
    val weaponKey: String = "DAGGERS",
    val updatedAt: Long = System.currentTimeMillis()
)
