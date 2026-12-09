package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.HunterProfileEntity
import com.example.data.local.RivalEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.QuestGenerator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "FirestoreCloudRepo"

data class CloudRestoreBundle(
    val profile: HunterCloudProfile?,
    val workouts: List<CloudWorkoutLog>,
    val rivals: List<CloudRival>
)

class FirestoreCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth
    )

    fun observeCloudProfile(userId: String): Flow<HunterCloudProfile?> {
        val docRef = db.collection("users").document(userId)
        return docRef.snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.toObject(
                    HunterCloudProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.GET, "users/$userId")
                emit(null)
            }
    }

    fun observeCloudRivals(userId: String): Flow<List<CloudRival>> {
        val colRef = db.collection("users").document(userId).collection("rivals")
        return colRef.snapshots(MetadataChanges.EXCLUDE)
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudRival::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.LIST, "users/$userId/rivals")
                emit(emptyList())
            }
    }

    suspend fun pullCloudRestore(userId: String): Result<CloudRestoreBundle> {
        return try {
            val profileSnap = db.collection("users").document(userId).get().await()
            val profile = if (profileSnap.exists()) {
                profileSnap.toObject(
                    HunterCloudProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val workoutsSnap = db.collection("users").document(userId).collection("workouts").get().await()
            val workouts = workoutsSnap.documents.mapNotNull {
                it.toObject(CloudWorkoutLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

            val rivalsSnap = db.collection("users").document(userId).collection("rivals").get().await()
            val rivals = rivalsSnap.documents.mapNotNull {
                it.toObject(CloudRival::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

            Result.success(CloudRestoreBundle(profile, workouts, rivals))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun syncProfileAndCard(
        userId: String,
        profile: HunterProfileEntity,
        weeklyWorkoutsCount: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid == null || uid != userId) {
            return Result.failure(IllegalStateException("User not signed in"))
        }

        val safeName = profile.hunterName.trim().ifBlank { "Shadow Rookie" }.take(30)
        val safeTitle = profile.equippedTitle.trim().ifBlank { "Awakened Novice" }.take(60)
        val safeLevel = profile.level.coerceIn(1, 999)
        val safeRank = QuestGenerator.rankForLevel(safeLevel).take(20)

        val profileFields = mutableMapOf<String, Any>(
            "hunterName" to safeName,
            "level" to safeLevel,
            "currentXp" to profile.currentXp.coerceIn(0, 10_000_000),
            "totalXp" to profile.totalXp.coerceIn(0, 100_000_000),
            "weeklyXp" to profile.weeklyXp.coerceIn(0, 10_000_000),
            "coins" to profile.coins.coerceIn(0, 10_000_000),
            "streakDays" to profile.streakDays.coerceIn(0, 10_000),
            "strength" to profile.strength.coerceIn(1, 9999),
            "agility" to profile.agility.coerceIn(1, 9999),
            "vitality" to profile.vitality.coerceIn(1, 9999),
            "endurance" to profile.endurance.coerceIn(1, 9999),
            "perception" to profile.perception.coerceIn(1, 9999),
            "availableStatPoints" to profile.availableStatPoints.coerceIn(0, 9999),
            "equippedTitle" to safeTitle,
            "unlockedTitlesCsv" to profile.unlockedTitlesCsv.take(1000),
            "weeklyGoalDays" to profile.weeklyGoalDays.coerceIn(1, 7),
            "todaySteps" to profile.todaySteps.coerceIn(0, 500_000),
            "weeklySteps" to profile.weeklySteps.coerceIn(0, 3_500_000),
            "characterClass" to profile.characterClass.ifBlank { "MONARCH" }.take(40),
            "auraKey" to profile.auraKey.ifBlank { "CYAN" }.take(40),
            "hairStyle" to profile.hairStyle.ifBlank { "SPIKED" }.take(40),
            "hairColorKey" to profile.hairColorKey.ifBlank { "MIDNIGHT" }.take(40),
            "skinToneKey" to profile.skinToneKey.ifBlank { "FAIR" }.take(40),
            "weaponKey" to profile.weaponKey.ifBlank { "FISTS" }.take(40),
            "unlockedGearCsv" to profile.unlockedGearCsv.take(1000),
            "hasChosenHero" to profile.hasChosenHero,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val cardFields = mutableMapOf<String, Any>(
            "hunterName" to safeName,
            "level" to safeLevel,
            "rank" to safeRank,
            "weeklyXp" to profile.weeklyXp.coerceIn(0, 10_000_000),
            "totalXp" to profile.totalXp.coerceIn(0, 100_000_000),
            "streakDays" to profile.streakDays.coerceIn(0, 10_000),
            "weeklyWorkouts" to weeklyWorkoutsCount.coerceIn(0, 1000),
            "todaySteps" to profile.todaySteps.coerceIn(0, 500_000),
            "characterClass" to profile.characterClass.ifBlank { "MONARCH" }.take(40),
            "auraKey" to profile.auraKey.ifBlank { "CYAN" }.take(40),
            "hairStyle" to profile.hairStyle.ifBlank { "SPIKED" }.take(40),
            "hairColorKey" to profile.hairColorKey.ifBlank { "MIDNIGHT" }.take(40),
            "skinToneKey" to profile.skinToneKey.ifBlank { "FAIR" }.take(40),
            "weaponKey" to profile.weaponKey.ifBlank { "FISTS" }.take(40),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val userDoc = db.collection("users").document(userId)
            val userSnap = userDoc.get().await()
            if (userSnap.exists()) {
                userDoc.update(profileFields).await()
            } else {
                val createPayload = profileFields.toMutableMap().apply {
                    put("userId", userId)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                userDoc.set(createPayload).await()
            }

            val cardDoc = db.collection("hunter_cards").document(userId)
            val cardSnap = cardDoc.get().await()
            if (cardSnap.exists()) {
                cardDoc.update(cardFields).await()
            } else {
                val createCardPayload = cardFields.toMutableMap().apply {
                    put("userId", userId)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                cardDoc.set(createCardPayload).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun pushWorkout(userId: String, workout: WorkoutLogEntity): Result<Unit> {
        if (workout.id <= 0L) return Result.success(Unit)
        val docId = "w_${workout.id}"
        val path = "users/$userId/workouts/$docId"
        val payload = hashMapOf<String, Any>(
            "userId" to userId,
            "exerciseName" to workout.exerciseName.trim().ifBlank { "Workout" }.take(100),
            "category" to workout.category.trim().ifBlank { "Strength" }.take(60),
            "sets" to workout.sets.coerceIn(1, 100),
            "reps" to workout.reps.coerceIn(1, 1000),
            "weightLbs" to workout.weightLbs.coerceIn(0, 5000),
            "durationMinutes" to workout.durationMinutes.coerceIn(1, 600),
            "notes" to workout.notes.take(500),
            "xpEarned" to workout.xpEarned.coerceIn(0, 10_000),
            "coinsEarned" to workout.coinsEarned.coerceIn(0, 10_000),
            "statType" to workout.statType.trim().ifBlank { "STR" }.take(10),
            "statGain" to workout.statGain.coerceIn(0, 100),
            "dateKey" to workout.dateKey.ifBlank { QuestGenerator.todayDateKey() }.take(20),
            "weekKey" to workout.weekKey.ifBlank { QuestGenerator.currentWeekKey() }.take(20),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val docRef = db.collection("users").document(userId).collection("workouts").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updateMap = hashMapOf<String, Any>(
                    "exerciseName" to payload.getValue("exerciseName"),
                    "category" to payload.getValue("category"),
                    "sets" to payload.getValue("sets"),
                    "reps" to payload.getValue("reps"),
                    "weightLbs" to payload.getValue("weightLbs"),
                    "durationMinutes" to payload.getValue("durationMinutes"),
                    "notes" to payload.getValue("notes"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkout(userId: String, workoutId: Long): Result<Unit> {
        if (workoutId <= 0L) return Result.success(Unit)
        val docId = "w_$workoutId"
        val path = "users/$userId/workouts/$docId"
        return try {
            db.collection("users").document(userId).collection("workouts").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun pushRival(userId: String, rival: RivalEntity): Result<Unit> {
        if (rival.id <= 0L) return Result.success(Unit)
        val docId = "r_${rival.id}"
        val path = "users/$userId/rivals/$docId"
        val safeLevel = rival.level.coerceIn(1, 999)
        val rivalFields = mutableMapOf<String, Any>(
            "name" to rival.name.trim().ifBlank { "Partner" }.take(30),
            "relationshipTag" to rival.relationshipTag.trim().ifBlank { "Rival" }.take(40),
            "hunterCode" to rival.hunterCode.take(1200),
            "rivalUid" to rival.rivalUid.take(128),
            "level" to safeLevel,
            "rank" to rival.rank.trim().ifBlank { QuestGenerator.rankForLevel(safeLevel) }.take(20),
            "weeklyXp" to rival.weeklyXp.coerceIn(0, 10_000_000),
            "totalXp" to rival.totalXp.coerceIn(0, 100_000_000),
            "streakDays" to rival.streakDays.coerceIn(0, 10_000),
            "weeklyWorkouts" to rival.weeklyWorkouts.coerceIn(0, 1000),
            "questsCompleted" to rival.questsCompleted.coerceIn(0, 1000),
            "challengeGoalXp" to rival.challengeGoalXp.coerceIn(100, 100_000),
            "pinned" to rival.isPinned,
            "characterClass" to rival.characterClass.ifBlank { "VALKYRIE" }.take(40),
            "auraKey" to rival.auraKey.ifBlank { "VIOLET" }.take(40),
            "hairStyle" to rival.hairStyle.ifBlank { "TWINTAILS" }.take(40),
            "hairColorKey" to rival.hairColorKey.ifBlank { "SILVER" }.take(40),
            "skinToneKey" to rival.skinToneKey.ifBlank { "FAIR" }.take(40),
            "weaponKey" to rival.weaponKey.ifBlank { "DAGGERS" }.take(40),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val docRef = db.collection("users").document(userId).collection("rivals").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(rivalFields).await()
            } else {
                val createPayload = rivalFields.toMutableMap().apply {
                    put("userId", userId)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRival(userId: String, rivalId: Long): Result<Unit> {
        if (rivalId <= 0L) return Result.success(Unit)
        val docId = "r_$rivalId"
        val path = "users/$userId/rivals/$docId"
        return try {
            db.collection("users").document(userId).collection("rivals").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchLiveHunterCard(cardUserId: String): Result<PublicHunterCard?> {
        val cleanUid = cardUserId.trim()
        if (cleanUid.isEmpty() || !cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.success(null)
        }
        return try {
            val snap = db.collection("hunter_cards").document(cleanUid).get().await()
            val card = if (snap.exists()) {
                snap.toObject(
                    PublicHunterCard::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(card)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed fetching live hunter card for $cleanUid: ${e.message}")
            handleFirestoreError(e, OperationType.GET, "hunter_cards/$cleanUid")
            Result.failure(e)
        }
    }
}
