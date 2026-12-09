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
    val myFriendCode: String = "",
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
    val weeklySteps: Long = 0L,
    val friendCode: String = "",
    val characterClass: String = "MONARCH",
    val bodyType: String = "BOY",
    val headgearKey: String = "NONE",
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
    val externalRecordId: String = "",
    val sourceApp: String = "",
    val caloriesBurned: Long = 0L,
    val distanceMeters: Long = 0L,
    val avgHeartRate: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLifeGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Sobriety",
    val goalType: String = "ABSTINENCE",
    val motivationNote: String = "",
    val streakDays: Long = 0L,
    val bestStreakDays: Long = 0L,
    val totalCleanDays: Long = 0L,
    val cravingsResisted: Long = 0L,
    val lastCheckInDateKey: String = "",
    val lastSlipDateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDuelChannel(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    val lastSenderName: String = "",
    val lastType: String = "CHAT",
    val lastEmoteKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSocialMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "CHAT",
    val emoteKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRival(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val relationshipTag: String = "Friend",
    val hunterCode: String = "",
    val rivalUid: String = "",
    val level: Long = 1L,
    val rank: String = "E",
    val weeklyXp: Long = 0L,
    val totalXp: Long = 0L,
    val streakDays: Long = 0L,
    val weeklyWorkouts: Long = 0L,
    val todaySteps: Long = 0L,
    val weeklySteps: Long = 0L,
    val questsCompleted: Long = 0L,
    val challengeGoalXp: Long = 1000L,
    val pinned: Boolean = false,
    val characterClass: String = "VALKYRIE",
    val bodyType: String = "GIRL",
    val headgearKey: String = "NONE",
    val auraKey: String = "VIOLET",
    val hairStyle: String = "TWINTAILS",
    val hairColorKey: String = "SILVER",
    val skinToneKey: String = "FAIR",
    val weaponKey: String = "DAGGERS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFriendRequest(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val recipientUid: String = "",
    val senderName: String = "Hunter",
    val senderLevel: Long = 1L,
    val senderRank: String = "E",
    val senderCharacterClass: String = "MONARCH",
    val senderAuraKey: String = "CYAN",
    val senderFriendCode: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudHunterGroup(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val name: String = "",
    val description: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudCompetition(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val title: String = "",
    val metricType: String = "MOST_STEPS",
    val timeframe: String = "WEEKLY",
    val targetValue: Long = 0L,
    val groupId: String = "",
    val groupName: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val startsAtMs: Long = 0L,
    val endsAtMs: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GroupWithMembers(
    val group: CloudHunterGroup,
    val members: List<PublicHunterCard>
)

data class CompetitionStanding(
    val userId: String,
    val hunterName: String,
    val level: Int,
    val rank: String,
    val score: Long,
    val characterClass: String,
    val bodyType: String = "BOY",
    val headgearKey: String = "NONE",
    val auraKey: String,
    val hairStyle: String,
    val hairColorKey: String,
    val skinToneKey: String,
    val weaponKey: String,
    val isSelf: Boolean
)

data class CompetitionWithStandings(
    val competition: CloudCompetition,
    val standings: List<CompetitionStanding>
)
