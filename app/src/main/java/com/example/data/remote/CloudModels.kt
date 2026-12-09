package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface CloudSyncUiState<out T> {
    data object Loading : CloudSyncUiState<Nothing>
    data class Success<T>(val data: T) : CloudSyncUiState<T>
    data class Error(val message: String) : CloudSyncUiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class HunterCloudProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hunterName: String = "Shadow Rookie",
    val level: Long = 1L,
    val currentXp: Long = 0L,
    val totalXp: Long = 0L,
    val weeklyXp: Long = 0L,
    val coins: Long = 0L,
    val streakDays: Long = 0L,
    val strength: Long = 10L,
    val agility: Long = 10L,
    val vitality: Long = 10L,
    val endurance: Long = 10L,
    val perception: Long = 10L,
    val availableStatPoints: Long = 0L,
    val equippedTitle: String = "Awakened Novice",
    val unlockedTitlesCsv: String = "Awakened Novice",
    val weeklyGoalDays: Long = 4L,
    val todaySteps: Long = 0L,
    val weeklySteps: Long = 0L,
    val characterClass: String = "MONARCH",
    val auraKey: String = "CYAN",
    val hairStyle: String = "SPIKED",
    val hairColorKey: String = "MIDNIGHT",
    val skinToneKey: String = "FAIR",
    val weaponKey: String = "FISTS",
    val unlockedGearCsv: String = "FISTS,DAGGERS",
    val hasChosenHero: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicHunterCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hunterName: String = "Shadow Rookie",
    val level: Long = 1L,
    val rank: String = "E",
    val weeklyXp: Long = 0L,
    val totalXp: Long = 0L,
    val streakDays: Long = 0L,
    val weeklyWorkouts: Long = 0L,
    val todaySteps: Long = 0L,
    val characterClass: String = "MONARCH",
    val auraKey: String = "CYAN",
    val hairStyle: String = "SPIKED",
    val hairColorKey: String = "MIDNIGHT",
    val skinToneKey: String = "FAIR",
    val weaponKey: String = "FISTS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseName: String = "",
    val category: String = "",
    val sets: Long = 3L,
    val reps: Long = 10L,
    val weightLbs: Long = 0L,
    val durationMinutes: Long = 20L,
    val notes: String = "",
    val xpEarned: Long = 50L,
    val coinsEarned: Long = 20L,
    val statType: String = "STR",
    val statGain: Long = 1L,
    val dateKey: String = "",
    val weekKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRival(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val relationshipTag: String = "Partner",
    val hunterCode: String = "",
    val rivalUid: String = "",
    val level: Long = 1L,
    val rank: String = "E",
    val weeklyXp: Long = 0L,
    val totalXp: Long = 0L,
    val streakDays: Long = 0L,
    val weeklyWorkouts: Long = 0L,
    val questsCompleted: Long = 0L,
    val challengeGoalXp: Long = 1000L,
    val pinned: Boolean = false,
    val characterClass: String = "VALKYRIE",
    val auraKey: String = "VIOLET",
    val hairStyle: String = "TWINTAILS",
    val hairColorKey: String = "SILVER",
    val skinToneKey: String = "FAIR",
    val weaponKey: String = "DAGGERS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
