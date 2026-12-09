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

    // Daily Quests
    @Query("SELECT * FROM daily_quests WHERE questDate = :dateKey ORDER BY slotIndex ASC")
    fun observeQuestsForDate(dateKey: String): Flow<List<DailyQuestEntity>>

    @Query("SELECT * FROM daily_quests WHERE questDate = :dateKey ORDER BY slotIndex ASC")
    suspend fun getQuestsForDateOnce(dateKey: String): List<DailyQuestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuests(quests: List<DailyQuestEntity>)

    @Update
    suspend fun updateQuest(quest: DailyQuestEntity)

    @Query("DELETE FROM daily_quests WHERE questDate = :dateKey")
    suspend fun deleteQuestsForDate(dateKey: String)

    // Workouts
    @Query("SELECT * FROM workout_logs WHERE weekKey = :weekKey ORDER BY createdAt DESC")
    fun observeWorkoutsForWeek(weekKey: String): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs WHERE weekKey = :weekKey ORDER BY createdAt DESC")
    suspend fun getWorkoutsForWeekOnce(weekKey: String): List<WorkoutLogEntity>

    @Query("SELECT * FROM workout_logs ORDER BY createdAt DESC LIMIT 50")
    fun observeRecentWorkouts(): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutLogEntity): Long

    @Query("DELETE FROM workout_logs WHERE id = :id")
    suspend fun deleteWorkoutById(id: Long)

    // AI Music Tracks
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

    @Query("DELETE FROM rivals")
    suspend fun clearAllRivals()

    @Query("DELETE FROM rivals WHERE id = :id")
    suspend fun deleteRivalById(id: Long)
}
