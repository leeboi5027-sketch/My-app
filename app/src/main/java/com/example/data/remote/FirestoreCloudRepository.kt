package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.HunterProfileEntity
import com.example.data.local.LifeGoalEntity
import com.example.data.local.RivalEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.CompetitionMetric
import com.example.data.quest.CompetitionTimeframe
import com.example.data.quest.QuestGenerator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import java.util.Locale
import java.util.UUID

private const val TAG = "FirestoreCloudRepo"

data class CloudRestoreBundle(
    val profile: HunterCloudProfile?,
    val workouts: List<CloudWorkoutLog>,
    val rivals: List<CloudRival>,
    val lifeGoals: List<CloudLifeGoal>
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

    private fun requireUid(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User not signed in")
    }

    fun canonicalDuelChannelId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA.trim(), uidB.trim()).sorted()
        return "${sorted[0]}_${sorted[1]}"
    }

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

    fun observeIncomingDuelChannels(userId: String): Flow<List<CloudDuelChannel>> {
        return db.collection("duel_channels")
            .whereArrayContains("participantUids", userId)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudDuelChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.LIST, "duel_channels")
                emit(emptyList())
            }
    }

    fun observeDuelMessages(channelId: String, currentUserId: String): Flow<List<CloudSocialMessage>> {
        if (channelId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("duel_channels")
            .document(channelId)
            .collection("messages")
            .whereArrayContains("participantUids", currentUserId)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudSocialMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.LIST, "duel_channels/$channelId/messages")
                emit(emptyList())
            }
    }

    fun observeGroupMessages(groupId: String, currentUserId: String): Flow<List<CloudSocialMessage>> {
        if (groupId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("groups")
            .document(groupId)
            .collection("messages")
            .whereArrayContains("participantUids", currentUserId)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CloudSocialMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.LIST, "groups/$groupId/messages")
                emit(emptyList())
            }
    }

    suspend fun sendDuelMessageOrEmote(
        senderUid: String,
        senderName: String,
        recipientUid: String,
        text: String,
        messageType: String,
        emoteKey: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != senderUid || recipientUid.isBlank() || recipientUid == senderUid) {
            return Result.failure(IllegalArgumentException("Friend must be linked via Friend Code for live chat & emotes."))
        }
        val cleanText = text.trim().take(300)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))

        val channelId = canonicalDuelChannelId(senderUid, recipientUid)
        val participants = listOf(senderUid, recipientUid).sorted()
        val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val safeName = senderName.trim().ifBlank { "Hunter" }.take(30)

        return try {
            val channelRef = db.collection("duel_channels").document(channelId)
            val snap = channelRef.get().await()
            val channelUpdate = hashMapOf<String, Any>(
                "lastMessage" to cleanText,
                "lastSenderUid" to senderUid,
                "lastSenderName" to safeName,
                "lastType" to messageType,
                "lastEmoteKey" to emoteKey.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                channelRef.update(channelUpdate).await()
            } else {
                val createChannel = channelUpdate.toMutableMap().apply {
                    put("participantUids", participants)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                channelRef.set(createChannel).await()
            }

            val msgPayload = hashMapOf<String, Any>(
                "senderUid" to senderUid,
                "senderName" to safeName,
                "participantUids" to participants,
                "text" to cleanText,
                "messageType" to messageType,
                "emoteKey" to emoteKey.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            )
            channelRef.collection("messages").document(msgId).set(msgPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "duel_channels/$channelId")
            Result.failure(e)
        }
    }

    suspend fun sendGroupMessage(
        group: CloudHunterGroup,
        senderUid: String,
        senderName: String,
        text: String,
        messageType: String,
        emoteKey: String = ""
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != senderUid) return Result.failure(IllegalStateException("Auth mismatch"))
        val cleanText = text.trim().take(300)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))

        val msgId = "gm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val participants = (group.memberUids + senderUid).distinct().take(30)
        val payload = hashMapOf<String, Any>(
            "senderUid" to senderUid,
            "senderName" to senderName.trim().ifBlank { "Hunter" }.take(30),
            "participantUids" to participants,
            "text" to cleanText,
            "messageType" to messageType,
            "emoteKey" to emoteKey.take(40),
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            db.collection("groups")
                .document(group.id)
                .collection("messages")
                .document(msgId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "groups/${group.id}/messages/$msgId")
            Result.failure(e)
        }
    }

    fun observeIncomingFriendRequests(userId: String): Flow<List<CloudFriendRequest>> {
        return db.collection("friend_requests")
            .whereEqualTo("recipientUid", userId)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudFriendRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.LIST, "friend_requests")
                emit(emptyList())
            }
    }

    fun observeGroups(userId: String): Flow<List<CloudHunterGroup>> {
        return db.collection("groups")
            .whereArrayContains("memberUids", userId)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudHunterGroup::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.LIST, "groups")
                emit(emptyList())
            }
    }

    fun observeCompetitions(userId: String): Flow<List<CloudCompetition>> {
        return db.collection("competitions")
            .whereArrayContains("memberUids", userId)
            .snapshots(MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudCompetition::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedWith(
                    compareBy<CloudCompetition> { if (it.status == "ACTIVE") 0 else 1 }
                        .thenByDescending { it.updatedAt?.seconds ?: 0L }
                )
            }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                handleFirestoreError(root, OperationType.LIST, "competitions")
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

            val goalsSnap = db.collection("users").document(userId).collection("life_goals").get().await()
            val lifeGoals = goalsSnap.documents.mapNotNull {
                it.toObject(CloudLifeGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

            Result.success(CloudRestoreBundle(profile, workouts, rivals, lifeGoals))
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
        val safeFriendCode = profile.myFriendCode.trim().uppercase(Locale.US).take(40)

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
            "bodyType" to profile.bodyType.ifBlank { "BOY" }.take(20),
            "headgearKey" to profile.headgearKey.ifBlank { "NONE" }.take(40),
            "auraKey" to profile.auraKey.ifBlank { "CYAN" }.take(40),
            "hairStyle" to profile.hairStyle.ifBlank { "SPIKED" }.take(40),
            "hairColorKey" to profile.hairColorKey.ifBlank { "MIDNIGHT" }.take(40),
            "skinToneKey" to profile.skinToneKey.ifBlank { "FAIR" }.take(40),
            "weaponKey" to profile.weaponKey.ifBlank { "FISTS" }.take(40),
            "unlockedGearCsv" to profile.unlockedGearCsv.take(1000),
            "hasChosenHero" to profile.hasChosenHero,
            "lastClassChangeAtMs" to profile.lastClassChangeAtMs.coerceAtLeast(0L),
            "myFriendCode" to safeFriendCode,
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
            "weeklySteps" to profile.weeklySteps.coerceIn(0, 3_500_000),
            "friendCode" to safeFriendCode,
            "characterClass" to profile.characterClass.ifBlank { "MONARCH" }.take(40),
            "bodyType" to profile.bodyType.ifBlank { "BOY" }.take(20),
            "headgearKey" to profile.headgearKey.ifBlank { "NONE" }.take(40),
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

            if (safeFriendCode.isNotEmpty() && safeFriendCode.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                val codeDoc = db.collection("friend_codes").document(safeFriendCode)
                val codeSnap = codeDoc.get().await()
                if (codeSnap.exists()) {
                    if (codeSnap.getString("userId") == userId) {
                        codeDoc.update(
                            mapOf(
                                "hunterName" to safeName,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } else {
                    codeDoc.set(
                        mapOf(
                            "userId" to userId,
                            "hunterName" to safeName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun lookupUidByFriendCode(rawCode: String): Result<String?> {
        val clean = rawCode.trim().uppercase(Locale.US)
        if (clean.isEmpty() || !clean.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.success(null)
        }
        return try {
            val snap = db.collection("friend_codes").document(clean).get().await()
            val uid = if (snap.exists()) snap.getString("userId") else null
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "friend_codes/$clean")
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(
        senderUid: String,
        recipientUid: String,
        profile: HunterProfileEntity
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != senderUid || recipientUid.isBlank() || recipientUid == senderUid) {
            return Result.failure(IllegalArgumentException("Cannot send friend request to yourself."))
        }
        val requestId = "${senderUid}_${recipientUid}"
        val path = "friend_requests/$requestId"
        val safeName = profile.hunterName.trim().ifBlank { "Hunter" }.take(30)
        val safeLevel = profile.level.coerceIn(1, 999)
        val safeRank = QuestGenerator.rankForLevel(safeLevel).take(20)
        val fields = hashMapOf<String, Any>(
            "senderName" to safeName,
            "senderLevel" to safeLevel,
            "senderRank" to safeRank,
            "senderCharacterClass" to profile.characterClass.ifBlank { "MONARCH" }.take(40),
            "senderAuraKey" to profile.auraKey.ifBlank { "CYAN" }.take(40),
            "senderFriendCode" to profile.myFriendCode.take(64),
            "status" to "PENDING",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val docRef = db.collection("friend_requests").document(requestId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existingStatus = snap.getString("status")
                if (existingStatus == "ACCEPTED") {
                    return Result.success(Unit)
                }
                docRef.update(fields).await()
            } else {
                val createMap = fields.toMutableMap().apply {
                    put("senderUid", senderUid)
                    put("recipientUid", recipientUid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        if (requestId.isBlank()) return Result.failure(IllegalArgumentException("Invalid request"))
        val path = "friend_requests/$requestId"
        return try {
            requireUid()
            db.collection("friend_requests").document(requestId)
                .update(
                    mapOf(
                        "status" to if (accept) "ACCEPTED" else "DECLINED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroup(
        creatorUid: String,
        name: String,
        description: String,
        invitedMemberUids: List<String>
    ): Result<CloudHunterGroup> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != creatorUid) return Result.failure(IllegalStateException("Auth mismatch"))
        val cleanName = name.trim().take(40)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Enter a group name."))
        val cleanDesc = description.trim().take(200)
        val groupId = "grp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val inviteCode = QuestGenerator.generateShortCode("GRP", 6)
        val members = (listOf(creatorUid) + invitedMemberUids.filter { it.isNotBlank() })
            .distinct()
            .take(30)

        val groupPayload = hashMapOf<String, Any>(
            "creatorUid" to creatorUid,
            "name" to cleanName,
            "description" to cleanDesc,
            "inviteCode" to inviteCode,
            "memberUids" to members,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val invitePayload = hashMapOf<String, Any>(
            "groupId" to groupId,
            "groupName" to cleanName,
            "creatorUid" to creatorUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            db.collection("groups").document(groupId).set(groupPayload).await()
            db.collection("group_invites").document(inviteCode).set(invitePayload).await()
            Result.success(
                CloudHunterGroup(
                    id = groupId,
                    creatorUid = creatorUid,
                    name = cleanName,
                    description = cleanDesc,
                    inviteCode = inviteCode,
                    memberUids = members
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "groups/$groupId")
            Result.failure(e)
        }
    }

    suspend fun joinGroupByInviteCode(userId: String, rawCode: String): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != userId) return Result.failure(IllegalStateException("Auth mismatch"))
        val cleanCode = rawCode.trim().uppercase(Locale.US)
        if (cleanCode.isEmpty() || !cleanCode.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid Group invite code (e.g. GRP-XXXXXX)."))
        }
        return try {
            val inviteSnap = db.collection("group_invites").document(cleanCode).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Group code not found. Double-check the code."))
            }
            val groupId = inviteSnap.getString("groupId").orEmpty()
            if (groupId.isBlank()) {
                return Result.failure(IllegalArgumentException("Invalid group invite."))
            }
            val groupRef = db.collection("groups").document(groupId)
            val groupSnap = groupRef.get().await()
            val group = groupSnap.toObject(CloudHunterGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Group no longer exists."))

            if (userId in group.memberUids) {
                return Result.success("You are already in ${group.name}!")
            }
            if (group.memberUids.size >= 30) {
                return Result.failure(IllegalStateException("This group is full (30/30 members)."))
            }
            val updatedMembers = group.memberUids + userId
            groupRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Joined squad \"${group.name}\"!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "group_invites/$cleanCode")
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(userId: String, group: CloudHunterGroup): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != userId) return Result.failure(IllegalStateException("Auth mismatch"))
        return try {
            if (group.creatorUid == userId) {
                db.collection("groups").document(group.id).delete().await()
                if (group.inviteCode.isNotBlank()) {
                    runCatching { db.collection("group_invites").document(group.inviteCode).delete().await() }
                }
                Result.success("Disbanded group \"${group.name}\".")
            } else {
                val updated = group.memberUids.filter { it != userId }
                db.collection("groups").document(group.id).update(
                    mapOf(
                        "memberUids" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success("Left group \"${group.name}\".")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "groups/${group.id}")
            Result.failure(e)
        }
    }

    suspend fun createCompetition(
        creatorUid: String,
        title: String,
        metric: CompetitionMetric,
        timeframe: CompetitionTimeframe,
        targetValue: Long,
        groupId: String,
        groupName: String,
        invitedMemberUids: List<String>
    ): Result<CloudCompetition> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != creatorUid) return Result.failure(IllegalStateException("Auth mismatch"))
        val cleanTitle = title.trim().ifBlank { "${timeframe.label} ${metric.label}" }.take(60)
        val compId = "cmp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val inviteCode = QuestGenerator.generateShortCode("CMP", 6)
        val members = (listOf(creatorUid) + invitedMemberUids.filter { it.isNotBlank() })
            .distinct()
            .take(30)
        val nowMs = System.currentTimeMillis()
        val endsAtMs = nowMs + timeframe.durationMs

        val payload = hashMapOf<String, Any>(
            "creatorUid" to creatorUid,
            "title" to cleanTitle,
            "metricType" to metric.key,
            "timeframe" to timeframe.key,
            "targetValue" to targetValue.coerceIn(0L, 10_000_000L),
            "groupId" to groupId.take(128),
            "groupName" to groupName.take(40),
            "inviteCode" to inviteCode,
            "memberUids" to members,
            "startsAtMs" to nowMs,
            "endsAtMs" to endsAtMs,
            "status" to "ACTIVE",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val invitePayload = hashMapOf<String, Any>(
            "compId" to compId,
            "title" to cleanTitle,
            "creatorUid" to creatorUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            db.collection("competitions").document(compId).set(payload).await()
            db.collection("competition_invites").document(inviteCode).set(invitePayload).await()
            Result.success(
                CloudCompetition(
                    id = compId,
                    creatorUid = creatorUid,
                    title = cleanTitle,
                    metricType = metric.key,
                    timeframe = timeframe.key,
                    targetValue = targetValue,
                    groupId = groupId,
                    groupName = groupName,
                    inviteCode = inviteCode,
                    memberUids = members,
                    startsAtMs = nowMs,
                    endsAtMs = endsAtMs,
                    status = "ACTIVE"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "competitions/$compId")
            Result.failure(e)
        }
    }

    suspend fun joinCompetitionByInviteCode(userId: String, rawCode: String): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != userId) return Result.failure(IllegalStateException("Auth mismatch"))
        val cleanCode = rawCode.trim().uppercase(Locale.US)
        if (cleanCode.isEmpty() || !cleanCode.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid Competition invite code (e.g. CMP-XXXXXX)."))
        }
        return try {
            val inviteSnap = db.collection("competition_invites").document(cleanCode).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Competition code not found."))
            }
            val compId = inviteSnap.getString("compId").orEmpty()
            if (compId.isBlank()) {
                return Result.failure(IllegalArgumentException("Invalid competition invite."))
            }
            val compRef = db.collection("competitions").document(compId)
            val compSnap = compRef.get().await()
            val comp = compSnap.toObject(CloudCompetition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Competition no longer exists."))

            if (comp.status != "ACTIVE") {
                return Result.failure(IllegalStateException("This competition has already ended."))
            }
            if (userId in comp.memberUids) {
                return Result.success("You are already in \"${comp.title}\"!")
            }
            if (comp.memberUids.size >= 30) {
                return Result.failure(IllegalStateException("This competition is full (30/30 participants)."))
            }
            compRef.update(
                mapOf(
                    "memberUids" to (comp.memberUids + userId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Joined competition \"${comp.title}\"!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "competition_invites/$cleanCode")
            Result.failure(e)
        }
    }

    suspend fun completeOrLeaveCompetition(userId: String, comp: CloudCompetition): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (uid != userId) return Result.failure(IllegalStateException("Auth mismatch"))
        return try {
            if (comp.creatorUid == userId) {
                if (comp.status == "ACTIVE") {
                    db.collection("competitions").document(comp.id).update(
                        mapOf(
                            "status" to "COMPLETED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    Result.success("Marked \"${comp.title}\" completed!")
                } else {
                    db.collection("competitions").document(comp.id).delete().await()
                    if (comp.inviteCode.isNotBlank()) {
                        runCatching { db.collection("competition_invites").document(comp.inviteCode).delete().await() }
                    }
                    Result.success("Removed \"${comp.title}\".")
                }
            } else {
                val updated = comp.memberUids.filter { it != userId }
                db.collection("competitions").document(comp.id).update(
                    mapOf(
                        "memberUids" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success("Left \"${comp.title}\".")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "competitions/${comp.id}")
            Result.failure(e)
        }
    }

    suspend fun fetchCardsForUids(uids: List<String>): Map<String, PublicHunterCard> {
        val result = mutableMapOf<String, PublicHunterCard>()
        for (rawUid in uids.distinct()) {
            val cleanUid = rawUid.trim()
            if (cleanUid.isEmpty()) continue
            val card = fetchLiveHunterCard(cleanUid).getOrNull()
            if (card != null) {
                result[cleanUid] = card
            }
        }
        return result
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
            "externalRecordId" to workout.externalRecordId.take(200),
            "sourceApp" to workout.sourceApp.take(60),
            "caloriesBurned" to workout.caloriesBurned.coerceIn(0, 50_000),
            "distanceMeters" to workout.distanceMeters.coerceIn(0, 500_000),
            "avgHeartRate" to workout.avgHeartRate.coerceIn(0, 260),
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
                    "externalRecordId" to payload.getValue("externalRecordId"),
                    "sourceApp" to payload.getValue("sourceApp"),
                    "caloriesBurned" to payload.getValue("caloriesBurned"),
                    "distanceMeters" to payload.getValue("distanceMeters"),
                    "avgHeartRate" to payload.getValue("avgHeartRate"),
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

    suspend fun pushLifeGoal(userId: String, goal: LifeGoalEntity): Result<Unit> {
        if (goal.id <= 0L) return Result.success(Unit)
        val docId = "lg_${goal.id}"
        val path = "users/$userId/life_goals/$docId"
        val fields = hashMapOf<String, Any>(
            "title" to goal.title.trim().ifBlank { "Life Goal" }.take(60),
            "category" to goal.category.trim().ifBlank { "Sobriety" }.take(40),
            "goalType" to goal.goalType.trim().ifBlank { "ABSTINENCE" }.take(30),
            "motivationNote" to goal.motivationNote.take(300),
            "streakDays" to goal.streakDays.coerceIn(0, 50_000),
            "bestStreakDays" to goal.bestStreakDays.coerceIn(0, 50_000),
            "totalCleanDays" to goal.totalCleanDays.coerceIn(0, 50_000),
            "cravingsResisted" to goal.cravingsResisted.coerceIn(0, 100_000),
            "lastCheckInDateKey" to goal.lastCheckInDateKey.take(20),
            "lastSlipDateKey" to goal.lastSlipDateKey.take(20),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val docRef = db.collection("users").document(userId).collection("life_goals").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(fields).await()
            } else {
                val createPayload = fields.toMutableMap().apply {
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

    suspend fun deleteLifeGoal(userId: String, goalId: Long): Result<Unit> {
        if (goalId <= 0L) return Result.success(Unit)
        val docId = "lg_$goalId"
        val path = "users/$userId/life_goals/$docId"
        return try {
            db.collection("users").document(userId).collection("life_goals").document(docId).delete().await()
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
            "name" to rival.name.trim().ifBlank { "Friend" }.take(30),
            "relationshipTag" to rival.relationshipTag.trim().ifBlank { "Friend" }.take(40),
            "hunterCode" to rival.hunterCode.take(1200),
            "rivalUid" to rival.rivalUid.take(128),
            "level" to safeLevel,
            "rank" to rival.rank.trim().ifBlank { QuestGenerator.rankForLevel(safeLevel) }.take(20),
            "weeklyXp" to rival.weeklyXp.coerceIn(0, 10_000_000),
            "totalXp" to rival.totalXp.coerceIn(0, 100_000_000),
            "streakDays" to rival.streakDays.coerceIn(0, 10_000),
            "weeklyWorkouts" to rival.weeklyWorkouts.coerceIn(0, 1000),
            "todaySteps" to rival.todaySteps.coerceIn(0, 500_000),
            "weeklySteps" to rival.weeklySteps.coerceIn(0, 3_500_000),
            "questsCompleted" to rival.questsCompleted.coerceIn(0, 1000),
            "challengeGoalXp" to rival.challengeGoalXp.coerceIn(100, 100_000),
            "pinned" to rival.isPinned,
            "characterClass" to rival.characterClass.ifBlank { "VALKYRIE" }.take(40),
            "bodyType" to rival.bodyType.ifBlank { "GIRL" }.take(20),
            "headgearKey" to rival.headgearKey.ifBlank { "NONE" }.take(40),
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
