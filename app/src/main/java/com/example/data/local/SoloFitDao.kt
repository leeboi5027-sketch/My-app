package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SoloFitDao {
    // Profile
    @Query("SELECT * FROM hunter_profile WHERE id = 1")
    fun observeProfile(): Flow<HunterProfileEntity?>

    @Query("SELECT * FROM hunter_profile WHERE id = 1")
    suspend fun getProfileOnce(): HunterProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: HunterProfileEntity)

    // Daily Quests & Custom Daily Tasks
    @Query("SELECT * FROM daily_quests WHERE questDate = :dateKey ORDER BY isCustom ASC, slotIndex ASC, id ASC")
    fun observeQuestsForDate(dateKey: String): Flow<List<DailyQuestEntity>>

    @Query("SELECT * FROM daily_quests WHERE questDate = :dateKey ORDER BY isCustom ASC, slotIndex ASC, id ASC")
    suspend fun getQuestsForDateOnce(dateKey: String): List<DailyQuestEntity>

    @Query("SELECT * FROM daily_quests WHERE isCustom = 1 AND isRecurringDaily = 1 ORDER BY id DESC")
    suspend fun getRecurringCustomQuestsOnce(): List<DailyQuestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuests(quests: List<DailyQuestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuest(quest: DailyQuestEntity): Long

    @Update
    suspend fun updateQuest(quest: DailyQuestEntity)

    @Query("DELETE FROM daily_quests WHERE id = :id")
    suspend fun deleteQuestById(id: Long)

    @Query("DELETE FROM daily_quests WHERE questDate = :dateKey AND isCustom = 0")
    suspend fun deleteSystemQuestsForDate(dateKey: String)

    // Workouts
    @Query("SELECT * FROM workout_logs WHERE weekKey = :weekKey ORDER BY createdAt DESC")
    fun observeWorkoutsForWeek(weekKey: String): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs WHERE weekKey = :weekKey ORDER BY createdAt DESC")
    suspend fun getWorkoutsForWeekOnce(weekKey: String): List<WorkoutLogEntity>

    @Query("SELECT * FROM workout_logs WHERE externalRecordId = :externalRecordId LIMIT 1")
    suspend fun getWorkoutByExternalId(externalRecordId: String): WorkoutLogEntity?

    @Query("SELECT * FROM workout_logs ORDER BY createdAt DESC LIMIT 50")
    fun observeRecentWorkouts(): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutLogEntity): Long

    @Query("DELETE FROM workout_logs WHERE id = :id")
    suspend fun deleteWorkoutById(id: Long)

    // Life Goals (Quit Drinking / Sobriety & Mental Strength)
    @Query("SELECT * FROM life_goals ORDER BY createdAt ASC")
    fun observeLifeGoals(): Flow<List<LifeGoalEntity>>

    @Query("SELECT * FROM life_goals ORDER BY createdAt ASC")
    suspend fun getAllLifeGoalsOnce(): List<LifeGoalEntity>

    @Query("SELECT * FROM life_goals WHERE id = :id")
    suspend fun getLifeGoalById(id: Long): LifeGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLifeGoal(goal: LifeGoalEntity): Long

    @Query("DELETE FROM life_goals WHERE id = :id")
    suspend fun deleteLifeGoalById(id: Long)

    // AI Music Tracks (retained for DB compatibility)
    @Query("SELECT * FROM ai_tracks ORDER BY createdAt DESC")
    fun observeAiTracks(): Flow<List<AiTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiTrack(track: AiTrackEntity): Long

    @Query("DELETE FROM ai_tracks WHERE id = :id")
    suspend fun deleteAiTrackById(id: Long)

    // Rivals / Friends
    @Query("SELECT * FROM rivals ORDER BY isPinned DESC, weeklyXp DESC")
    fun observeRivals(): Flow<List<RivalEntity>>

    @Query("SELECT * FROM rivals WHERE id = :id")
    suspend fun getRivalById(id: Long): RivalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRival(rival: RivalEntity): Long

    @Query("UPDATE rivals SET isPinned = (id = :pinnedId)")
    suspend fun setPinnedRival(pinnedId: Long)

    @Query("SELECT * FROM workout_logs ORDER BY createdAt DESC LIMIT 100")
    suspend fun getAllWorkoutsOnce(): List<WorkoutLogEntity>

    @Query("SELECT * FROM rivals ORDER BY isPinned DESC, weeklyXp DESC")
    suspend fun getAllRivalsOnce(): List<RivalEntity>

    @Query("DELETE FROM hunter_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM daily_quests")
    suspend fun clearAllQuests()

    @Query("DELETE FROM workout_logs")
    suspend fun clearAllWorkouts()

    @Query("DELETE FROM life_goals")
    suspend fun clearAllLifeGoals()

    @Query("DELETE FROM rivals")
    suspend fun clearAllRivals()

    @Query("DELETE FROM rivals WHERE id = :id")
    suspend fun deleteRivalById(id: Long)
}
