package com.example.data.repository

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.AiMusicComposer
import com.example.data.health.HealthConnectStepManager
import com.example.data.health.StepSyncResult
import com.example.data.local.AiTrackEntity
import com.example.data.local.DailyQuestEntity
import com.example.data.local.HunterProfileEntity
import com.example.data.local.RivalEntity
import com.example.data.local.SoloFitDao
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.QuestGenerator
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.remote.HunterCloudProfile
import com.example.widget.HunterCharacterWidgetProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.soloFitDataStore by preferencesDataStore(name = "solofit_prefs")

data class LevelUpResult(
    val newLevel: Int,
    val newRank: String,
    val statPointsGained: Int,
    val bonusCoins: Int
)

data class StepRewardSyncOutcome(
    val syncResult: StepSyncResult,
    val xpGained: Int,
    val coinsGained: Int,
    val levelUp: LevelUpResult?
)

data class DecodedHunterProfile(
    val name: String,
    val level: Int,
    val rank: String,
    val weeklyXp: Int,
    val totalXp: Int,
    val streakDays: Int,
    val weeklyWorkouts: Int,
    val questsCompleted: Int,
    val characterClass: String,
    val auraKey: String,
    val hairStyle: String,
    val hairColorKey: String,
    val skinToneKey: String,
    val weaponKey: String,
    val uid: String = ""
)

class SoloFitRepository(
    private val context: Context,
    private val dao: SoloFitDao,
    private val aiComposer: AiMusicComposer,
    val healthConnectManager: HealthConnectStepManager,
    private val cloudRepo: FirestoreCloudRepository,
    private val currentUserId: String
) {
    private val lastMorningCheckKey = stringPreferencesKey("last_morning_check_date")
    private val lastSignedInUidKey = stringPreferencesKey("last_signed_in_uid")

    val profileFlow: Flow<HunterProfileEntity> = dao.observeProfile().map { it ?: HunterProfileEntity() }
    val todayQuestsFlow: Flow<List<DailyQuestEntity>> = dao.observeQuestsForDate(QuestGenerator.todayDateKey())
    val weekWorkoutsFlow: Flow<List<WorkoutLogEntity>> = dao.observeWorkoutsForWeek(QuestGenerator.currentWeekKey())
    val aiTracksFlow: Flow<List<AiTrackEntity>> = dao.observeAiTracks()
    val rivalsFlow: Flow<List<RivalEntity>> = dao.observeRivals()
    val cloudProfileFlow: Flow<HunterCloudProfile?> = cloudRepo.observeCloudProfile(currentUserId)

    suspend fun ensureDailyInitialization(): LevelUpResult? {
        val today = QuestGenerator.todayDateKey()
        val weekKey = QuestGenerator.currentWeekKey()

        val prefs = context.soloFitDataStore.data.first()
        val previousUid = prefs[lastSignedInUidKey].orEmpty()
        val accountSwitched = previousUid.isNotEmpty() && previousUid != currentUserId
        if (accountSwitched) {
            dao.clearProfile()
            dao.clearAllQuests()
            dao.clearAllWorkouts()
            dao.clearAllRivals()
        }
        context.soloFitDataStore.edit { editable ->
            editable[lastSignedInUidKey] = currentUserId
        }

        val restoreResult = cloudRepo.pullCloudRestore(currentUserId)
        val localBeforeRestore = dao.getProfileOnce()
        val bundle = restoreResult.getOrNull()

        if (bundle?.profile != null && (accountSwitched || localBeforeRestore == null || bundle.profile.totalXp >= localBeforeRestore.totalXp)) {
            val cp = bundle.profile
            val base = localBeforeRestore ?: HunterProfileEntity()
            val merged = base.copy(
                id = 1,
                hunterName = cp.hunterName,
                level = cp.level.toInt().coerceAtLeast(1),
                currentXp = cp.currentXp.toInt().coerceAtLeast(0),
                totalXp = cp.totalXp.toInt().coerceAtLeast(0),
                weeklyXp = cp.weeklyXp.toInt().coerceAtLeast(0),
                coins = cp.coins.toInt().coerceAtLeast(0),
                streakDays = cp.streakDays.toInt().coerceAtLeast(0),
                strength = cp.strength.toInt().coerceAtLeast(1),
                agility = cp.agility.toInt().coerceAtLeast(1),
                vitality = cp.vitality.toInt().coerceAtLeast(1),
                endurance = cp.endurance.toInt().coerceAtLeast(1),
                perception = cp.perception.toInt().coerceAtLeast(1),
                availableStatPoints = cp.availableStatPoints.toInt().coerceAtLeast(0),
                equippedTitle = cp.equippedTitle,
                unlockedTitlesCsv = cp.unlockedTitlesCsv,
                weeklyGoalDays = cp.weeklyGoalDays.toInt().coerceIn(1, 7),
                todaySteps = maxOf(base.todaySteps, cp.todaySteps.toInt().coerceAtLeast(0)),
                weeklySteps = maxOf(base.weeklySteps, cp.weeklySteps.toInt().coerceAtLeast(0)),
                characterClass = cp.characterClass,
                auraKey = cp.auraKey,
                hairStyle = cp.hairStyle,
                hairColorKey = cp.hairColorKey,
                skinToneKey = cp.skinToneKey,
                weaponKey = cp.weaponKey,
                unlockedGearCsv = cp.unlockedGearCsv,
                hasChosenHero = cp.hasChosenHero
            )
            dao.upsertProfile(merged)

            if (dao.getAllWorkoutsOnce().isEmpty() && bundle.workouts.isNotEmpty()) {
                bundle.workouts.forEach { cw ->
                    val parsedId = cw.id.removePrefix("w_").toLongOrNull() ?: 0L
                    dao.insertWorkout(
                        WorkoutLogEntity(
                            id = parsedId,
                            exerciseName = cw.exerciseName,
                            category = cw.category,
                            sets = cw.sets.toInt().coerceAtLeast(1),
                            reps = cw.reps.toInt().coerceAtLeast(1),
                            weightLbs = cw.weightLbs.toInt().coerceAtLeast(0),
                            durationMinutes = cw.durationMinutes.toInt().coerceAtLeast(1),
                            notes = cw.notes,
                            xpEarned = cw.xpEarned.toInt().coerceAtLeast(0),
                            coinsEarned = cw.coinsEarned.toInt().coerceAtLeast(0),
                            statType = cw.statType,
                            statGain = cw.statGain.toInt().coerceAtLeast(0),
                            dateKey = cw.dateKey,
                            weekKey = cw.weekKey,
                            createdAt = cw.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    )
                }
            }

            if (dao.getAllRivalsOnce().isEmpty() && bundle.rivals.isNotEmpty()) {
                bundle.rivals.forEach { cr ->
                    val parsedId = cr.id.removePrefix("r_").toLongOrNull() ?: 0L
                    dao.upsertRival(
                        RivalEntity(
                            id = parsedId,
                            name = cr.name,
                            relationshipTag = cr.relationshipTag,
                            hunterCode = cr.hunterCode,
                            rivalUid = cr.rivalUid,
                            level = cr.level.toInt().coerceAtLeast(1),
                            rank = cr.rank,
                            weeklyXp = cr.weeklyXp.toInt().coerceAtLeast(0),
                            totalXp = cr.totalXp.toInt().coerceAtLeast(0),
                            streakDays = cr.streakDays.toInt().coerceAtLeast(0),
                            weeklyWorkouts = cr.weeklyWorkouts.toInt().coerceAtLeast(0),
                            questsCompleted = cr.questsCompleted.toInt().coerceAtLeast(0),
                            challengeGoalXp = cr.challengeGoalXp.toInt().coerceIn(100, 100_000),
                            isPinned = cr.pinned,
                            characterClass = cr.characterClass,
                            auraKey = cr.auraKey,
                            hairStyle = cr.hairStyle,
                            hairColorKey = cr.hairColorKey,
                            skinToneKey = cr.skinToneKey,
                            weaponKey = cr.weaponKey,
                            updatedAt = cr.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        var profile = dao.getProfileOnce() ?: HunterProfileEntity().also {
            dao.upsertProfile(it)
        }

        if (profile.lastWeekKey != weekKey) {
            profile = profile.copy(
                weeklyXp = 0,
                lastWeekKey = weekKey
            )
            dao.upsertProfile(profile)
        }

        if (profile.lastStepDateKey != today) {
            profile = profile.copy(
                todaySteps = 0,
                awardedStepThousandsToday = 0,
                lastStepDateKey = today
            )
            dao.upsertProfile(profile)
        }

        val existingQuests = dao.getQuestsForDateOnce(today)
        if (existingQuests.isEmpty()) {
            val generated = QuestGenerator.generateDailyQuests(today, seedOffset = 0)
            dao.insertQuests(generated)
            dao.upsertProfile(profile.copy(lastQuestDate = today))
            context.soloFitDataStore.edit { editable ->
                editable[lastMorningCheckKey] = today
            }
        }

        if (bundle?.profile == null) {
            syncProfileToCloud()
            dao.getAllWorkoutsOnce().forEach { cloudRepo.pushWorkout(currentUserId, it) }
            dao.getAllRivalsOnce().forEach { cloudRepo.pushRival(currentUserId, it) }
        } else {
            syncProfileToCloud()
        }

        HunterCharacterWidgetProvider.requestUpdate(context)
        return null
    }

    private suspend fun syncProfileToCloud() {
        val profile = dao.getProfileOnce() ?: return
        val weekWorkouts = dao.getWorkoutsForWeekOnce(QuestGenerator.currentWeekKey())
        cloudRepo.syncProfileAndCard(currentUserId, profile, weekWorkouts.size)
    }

    suspend fun syncHealthConnectSteps(): StepRewardSyncOutcome {
        val syncResult = healthConnectManager.syncTodayAndWeeklySteps()
        if (!syncResult.hasPermission) {
            return StepRewardSyncOutcome(syncResult, 0, 0, null)
        }

        val today = QuestGenerator.todayDateKey()
        var profile = dao.getProfileOnce() ?: HunterProfileEntity()
        val alreadyAwardedThousands = if (profile.lastStepDateKey == today) {
            profile.awardedStepThousandsToday
        } else {
            0
        }

        val currentThousands = syncResult.todaySteps / 1000
        val newThousands = (currentThousands - alreadyAwardedThousands).coerceAtLeast(0)
        val xpFromSteps = newThousands * 15
        val coinsFromSteps = newThousands * 5
        val agiFromSteps = if (newThousands > 0 && currentThousands / 3 > alreadyAwardedThousands / 3) 1 else 0

        profile = profile.copy(
            todaySteps = syncResult.todaySteps,
            weeklySteps = syncResult.weeklySteps,
            stepSourcesCsv = syncResult.activeSources.joinToString(", "),
            awardedStepThousandsToday = maxOf(alreadyAwardedThousands, currentThousands),
            lastStepDateKey = today
        )
        dao.upsertProfile(profile)

        var levelUp: LevelUpResult? = null
        if (xpFromSteps > 0 || coinsFromSteps > 0) {
            levelUp = grantRewards(
                xpGain = xpFromSteps,
                coinGain = coinsFromSteps,
                statType = "AGI",
                statGain = agiFromSteps
            )
        }

        // Auto-sync any active "steps" quest for today
        val todayQuests = dao.getQuestsForDateOnce(today)
        todayQuests.filter { it.unit == "steps" && !it.isCompleted }.forEach { stepQuest ->
            val delta = (syncResult.todaySteps - stepQuest.currentValue).coerceAtLeast(0)
            if (delta > 0) {
                val questLevelUp = incrementQuestProgress(stepQuest, delta)
                if (questLevelUp != null) {
                    levelUp = questLevelUp
                }
            }
        }

        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
        return StepRewardSyncOutcome(
            syncResult = syncResult,
            xpGained = xpFromSteps,
            coinsGained = coinsFromSteps,
            levelUp = levelUp
        )
    }

    suspend fun rerollMorningQuests() {
        val today = QuestGenerator.todayDateKey()
        dao.deleteQuestsForDate(today)
        val generated = QuestGenerator.generateDailyQuests(today, seedOffset = (1..999).random())
        dao.insertQuests(generated)
    }

    suspend fun updateHunterName(newName: String) {
        val trimmed = newName.trim().take(24)
        if (trimmed.isEmpty()) return
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        dao.upsertProfile(profile.copy(hunterName = trimmed))
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
    }

    suspend fun updateCharacterAppearance(
        characterClass: String,
        auraKey: String,
        hairStyle: String,
        hairColorKey: String,
        skinToneKey: String
    ) {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        dao.upsertProfile(
            profile.copy(
                characterClass = characterClass,
                auraKey = auraKey,
                hairStyle = hairStyle,
                hairColorKey = hairColorKey,
                skinToneKey = skinToneKey,
                hasChosenHero = true
            )
        )
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
    }

    suspend fun selectStarterHero(classOption: com.example.data.quest.CharacterClassOption) {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        dao.upsertProfile(
            profile.copy(
                characterClass = classOption.key,
                auraKey = classOption.defaultAura,
                hairStyle = classOption.defaultHairStyle,
                hairColorKey = classOption.defaultHairColor,
                hasChosenHero = true
            )
        )
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
    }

    suspend fun unlockOrEquipWeapon(weaponKey: String, coinCost: Int, minLevel: Int): String {
        val profile = dao.getProfileOnce() ?: return "Profile not ready"
        val unlocked = profile.unlockedGearCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()

        if (weaponKey in unlocked) {
            dao.upsertProfile(profile.copy(weaponKey = weaponKey))
            HunterCharacterWidgetProvider.requestUpdate(context)
            syncProfileToCloud()
            return "Equipped $weaponKey!"
        }
        if (profile.level < minLevel) {
            return "Reach Level $minLevel to forge this weapon."
        }
        if (profile.coins < coinCost) {
            return "Need ${coinCost - profile.coins} more Coins."
        }
        unlocked.add(weaponKey)
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - coinCost,
                weaponKey = weaponKey,
                unlockedGearCsv = unlocked.joinToString(",")
            )
        )
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
        return "Forged & equipped $weaponKey!"
    }

    suspend fun updateWeeklyGoalDays(days: Int) {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        dao.upsertProfile(profile.copy(weeklyGoalDays = days.coerceIn(1, 7)))
        syncProfileToCloud()
    }

    suspend fun allocateStatPoint(statType: String) {
        val profile = dao.getProfileOnce() ?: return
        if (profile.availableStatPoints <= 0) return
        val updated = when (statType) {
            "STR" -> profile.copy(strength = profile.strength + 1, availableStatPoints = profile.availableStatPoints - 1)
            "AGI" -> profile.copy(agility = profile.agility + 1, availableStatPoints = profile.availableStatPoints - 1)
            "VIT" -> profile.copy(vitality = profile.vitality + 1, availableStatPoints = profile.availableStatPoints - 1)
            "END" -> profile.copy(endurance = profile.endurance + 1, availableStatPoints = profile.availableStatPoints - 1)
            "PER" -> profile.copy(perception = profile.perception + 1, availableStatPoints = profile.availableStatPoints - 1)
            else -> profile
        }
        dao.upsertProfile(updated)
        syncProfileToCloud()
    }

    suspend fun unlockOrEquipTitle(title: String, coinCost: Int, minLevel: Int): String {
        val profile = dao.getProfileOnce() ?: return "Profile not ready"
        val unlocked = profile.unlockedTitlesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        if (title in unlocked) {
            dao.upsertProfile(profile.copy(equippedTitle = title))
            syncProfileToCloud()
            return "Equipped \"$title\"!"
        }
        if (profile.level < minLevel) {
            return "Requires Level $minLevel to unlock."
        }
        if (profile.coins < coinCost) {
            return "Need ${coinCost - profile.coins} more Coins."
        }
        unlocked.add(title)
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - coinCost,
                equippedTitle = title,
                unlockedTitlesCsv = unlocked.joinToString(",")
            )
        )
        syncProfileToCloud()
        return "Unlocked & equipped \"$title\"!"
    }

    suspend fun incrementQuestProgress(quest: DailyQuestEntity, delta: Int): LevelUpResult? {
        if (quest.isCompleted) return null
        val newValue = (quest.currentValue + delta).coerceIn(0, quest.targetValue)
        val nowCompleted = newValue >= quest.targetValue
        dao.updateQuest(quest.copy(currentValue = newValue, isCompleted = nowCompleted))

        if (!nowCompleted) return null

        var levelUpResult = grantRewards(
            xpGain = quest.xpReward,
            coinGain = quest.coinReward,
            statType = quest.statType,
            statGain = quest.statReward
        )

        val today = QuestGenerator.todayDateKey()
        val allQuests = dao.getQuestsForDateOnce(today)
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        if (allQuests.size >= 3 && allQuests.all { it.isCompleted } && profile.lastBonusDate != today) {
            dao.upsertProfile(
                profile.copy(
                    streakDays = profile.streakDays + 1,
                    lastBonusDate = today
                )
            )
            val bonusLevelUp = grantRewards(
                xpGain = 100,
                coinGain = 50,
                statType = "PER",
                statGain = 1
            )
            if (bonusLevelUp != null) {
                levelUpResult = bonusLevelUp
            }
        }
        return levelUpResult
    }

    suspend fun logWorkout(
        exerciseName: String,
        category: String,
        sets: Int,
        reps: Int,
        weightLbs: Int,
        durationMinutes: Int,
        notes: String,
        dateKey: String = QuestGenerator.todayDateKey()
    ): LevelUpResult? {
        val statType = QuestGenerator.workoutCategories.firstOrNull { it.first == category }?.second ?: "STR"
        val xpEarned = (50 + sets * 12 + durationMinutes * 2).coerceIn(50, 260)
        val coinsEarned = (20 + sets * 4 + durationMinutes / 3).coerceIn(20, 95)
        val statGain = if (durationMinutes >= 25 || sets >= 4) 2 else 1
        val weekKey = QuestGenerator.currentWeekKey()

        val entity = WorkoutLogEntity(
            exerciseName = exerciseName.trim(),
            category = category,
            sets = sets.coerceAtLeast(1),
            reps = reps.coerceAtLeast(1),
            weightLbs = weightLbs.coerceAtLeast(0),
            durationMinutes = durationMinutes.coerceAtLeast(5),
            notes = notes.trim(),
            xpEarned = xpEarned,
            coinsEarned = coinsEarned,
            statType = statType,
            statGain = statGain,
            dateKey = dateKey,
            weekKey = weekKey
        )
        val newId = dao.insertWorkout(entity)
        cloudRepo.pushWorkout(currentUserId, entity.copy(id = newId))

        return grantRewards(
            xpGain = xpEarned,
            coinGain = coinsEarned,
            statType = statType,
            statGain = statGain
        )
    }

    suspend fun deleteWorkout(workoutId: Long) {
        dao.deleteWorkoutById(workoutId)
        cloudRepo.deleteWorkout(currentUserId, workoutId)
        syncProfileToCloud()
    }

    private suspend fun grantRewards(
        xpGain: Int,
        coinGain: Int,
        statType: String,
        statGain: Int
    ): LevelUpResult? {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        var level = profile.level
        var currentXp = profile.currentXp + xpGain
        var statPointsEarned = 0
        var bonusCoins = 0

        while (currentXp >= QuestGenerator.xpRequiredForLevel(level)) {
            currentXp -= QuestGenerator.xpRequiredForLevel(level)
            level += 1
            statPointsEarned += 3
            bonusCoins += 25
        }

        val updated = profile.copy(
            level = level,
            currentXp = currentXp,
            totalXp = profile.totalXp + xpGain,
            weeklyXp = profile.weeklyXp + xpGain,
            coins = profile.coins + coinGain + bonusCoins,
            availableStatPoints = profile.availableStatPoints + statPointsEarned,
            strength = profile.strength + if (statType == "STR") statGain else 0,
            agility = profile.agility + if (statType == "AGI") statGain else 0,
            vitality = profile.vitality + if (statType == "VIT") statGain else 0,
            endurance = profile.endurance + if (statType == "END") statGain else 0,
            perception = profile.perception + if (statType == "PER") statGain else 0
        )
        dao.upsertProfile(updated)
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()

        return if (statPointsEarned > 0) {
            LevelUpResult(
                newLevel = level,
                newRank = QuestGenerator.rankForLevel(level),
                statPointsGained = statPointsEarned,
                bonusCoins = bonusCoins
            )
        } else {
            null
        }
    }

    // AI Music Composition
    suspend fun generateAndSaveAiTrack(moodPrompt: String, targetBpm: Int): AiTrackEntity {
        val composed = aiComposer.composeTrack(moodPrompt, targetBpm)
        val id = dao.insertAiTrack(composed)
        return composed.copy(id = id)
    }

    suspend fun deleteAiTrack(trackId: Long) {
        dao.deleteAiTrackById(trackId)
    }

    // Rivals & Wife Competition (encodes custom anime character!)
    suspend fun generateMyHunterSyncCode(): String {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        val weekWorkouts = dao.getWorkoutsForWeekOnce(QuestGenerator.currentWeekKey())
        val todayQuests = dao.getQuestsForDateOnce(QuestGenerator.todayDateKey())
        val json = JSONObject().apply {
            put("n", profile.hunterName)
            put("l", profile.level)
            put("r", QuestGenerator.rankForLevel(profile.level))
            put("w", profile.weeklyXp)
            put("t", profile.totalXp)
            put("s", profile.streakDays)
            put("wk", weekWorkouts.size)
            put("q", todayQuests.count { it.isCompleted })
            put("cc", profile.characterClass)
            put("ak", profile.auraKey)
            put("hs", profile.hairStyle)
            put("hc", profile.hairColorKey)
            put("st", profile.skinToneKey)
            put("wp", profile.weaponKey)
            put("u", currentUserId)
        }
        val encoded = Base64.encodeToString(json.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "SOLOFIT1:$encoded"
    }

    fun decodeHunterSyncCode(rawCode: String): DecodedHunterProfile? {
        return try {
            val cleaned = rawCode.trim()
            val payload = if (cleaned.startsWith("SOLOFIT1:")) cleaned.removePrefix("SOLOFIT1:") else cleaned
            val jsonStr = String(Base64.decode(payload, Base64.DEFAULT), Charsets.UTF_8)
            val json = JSONObject(jsonStr)
            DecodedHunterProfile(
                name = json.optString("n", "Partner Hunter").take(24),
                level = json.optInt("l", 1).coerceAtLeast(1),
                rank = json.optString("r", "E"),
                weeklyXp = json.optInt("w", 0).coerceAtLeast(0),
                totalXp = json.optInt("t", 0).coerceAtLeast(0),
                streakDays = json.optInt("s", 0).coerceAtLeast(0),
                weeklyWorkouts = json.optInt("wk", 0).coerceAtLeast(0),
                questsCompleted = json.optInt("q", 0).coerceAtLeast(0),
                characterClass = json.optString("cc", "VALKYRIE"),
                auraKey = json.optString("ak", "VIOLET"),
                hairStyle = json.optString("hs", "TWINTAILS"),
                hairColorKey = json.optString("hc", "SILVER"),
                skinToneKey = json.optString("st", "FAIR"),
                weaponKey = json.optString("wp", "DAGGERS"),
                uid = json.optString("u", "").trim()
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun addOrUpdateRivalFromCode(rawCode: String, relationshipTag: String, pinAsMainRival: Boolean): Result<String> {
        val decoded = decodeHunterSyncCode(rawCode)
            ?: return Result.failure(IllegalArgumentException("Invalid Hunter Sync Code. Ask your friend or wife to tap 'Copy My Code'."))

        val liveCard = if (decoded.uid.isNotBlank()) {
            cloudRepo.fetchLiveHunterCard(decoded.uid).getOrNull()
        } else {
            null
        }

        val effectiveName = liveCard?.hunterName?.ifBlank { decoded.name } ?: decoded.name
        val effectiveLevel = liveCard?.level?.toInt()?.coerceAtLeast(1) ?: decoded.level
        val effectiveRank = liveCard?.rank?.ifBlank { QuestGenerator.rankForLevel(effectiveLevel) } ?: decoded.rank
        val effectiveWeeklyXp = liveCard?.weeklyXp?.toInt()?.coerceAtLeast(0) ?: decoded.weeklyXp
        val effectiveTotalXp = liveCard?.totalXp?.toInt()?.coerceAtLeast(0) ?: decoded.totalXp
        val effectiveStreak = liveCard?.streakDays?.toInt()?.coerceAtLeast(0) ?: decoded.streakDays
        val effectiveWorkouts = liveCard?.weeklyWorkouts?.toInt()?.coerceAtLeast(0) ?: decoded.weeklyWorkouts

        val rival = RivalEntity(
            name = effectiveName,
            relationshipTag = relationshipTag.ifBlank { "Rival" },
            hunterCode = rawCode.trim(),
            rivalUid = decoded.uid,
            level = effectiveLevel,
            rank = effectiveRank,
            weeklyXp = effectiveWeeklyXp,
            totalXp = effectiveTotalXp,
            streakDays = effectiveStreak,
            weeklyWorkouts = effectiveWorkouts,
            questsCompleted = decoded.questsCompleted,
            challengeGoalXp = ((effectiveWeeklyXp / 500) + 2) * 500,
            isPinned = pinAsMainRival,
            characterClass = liveCard?.characterClass?.ifBlank { decoded.characterClass } ?: decoded.characterClass,
            auraKey = liveCard?.auraKey?.ifBlank { decoded.auraKey } ?: decoded.auraKey,
            hairStyle = liveCard?.hairStyle?.ifBlank { decoded.hairStyle } ?: decoded.hairStyle,
            hairColorKey = liveCard?.hairColorKey?.ifBlank { decoded.hairColorKey } ?: decoded.hairColorKey,
            skinToneKey = liveCard?.skinToneKey?.ifBlank { decoded.skinToneKey } ?: decoded.skinToneKey,
            weaponKey = liveCard?.weaponKey?.ifBlank { decoded.weaponKey } ?: decoded.weaponKey
        )

        val rivalId = dao.upsertRival(rival)
        val savedRival = rival.copy(id = rivalId)
        if (pinAsMainRival) {
            dao.setPinnedRival(rivalId)
        }
        cloudRepo.pushRival(currentUserId, savedRival)
        val liveSuffix = if (liveCard != null) " • Live Cloud Connected!" else ""
        return Result.success("Synced $effectiveName (Lv.$effectiveLevel Rank $effectiveRank)$liveSuffix")
    }

    suspend fun addManualRival(
        name: String,
        relationshipTag: String,
        level: Int,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int,
        pinAsMainRival: Boolean,
        characterClass: String = "VALKYRIE",
        auraKey: String = "VIOLET",
        hairStyle: String = "TWINTAILS",
        hairColorKey: String = "SILVER"
    ) {
        val safeLevel = level.coerceAtLeast(1)
        val rival = RivalEntity(
            name = name.trim().take(24),
            relationshipTag = relationshipTag.trim().ifBlank { "Partner" },
            level = safeLevel,
            rank = QuestGenerator.rankForLevel(safeLevel),
            weeklyXp = weeklyXp.coerceAtLeast(0),
            totalXp = weeklyXp.coerceAtLeast(0) + safeLevel * 120,
            streakDays = streakDays.coerceAtLeast(0),
            weeklyWorkouts = weeklyWorkouts.coerceAtLeast(0),
            questsCompleted = 0,
            challengeGoalXp = challengeGoalXp.coerceIn(300, 10000),
            isPinned = pinAsMainRival,
            characterClass = characterClass,
            auraKey = auraKey,
            hairStyle = hairStyle,
            hairColorKey = hairColorKey
        )
        val rivalId = dao.upsertRival(rival)
        val saved = rival.copy(id = rivalId)
        if (pinAsMainRival) {
            dao.setPinnedRival(rivalId)
        }
        cloudRepo.pushRival(currentUserId, saved)
    }

    suspend fun updateRivalProgress(rival: RivalEntity, weeklyXp: Int, weeklyWorkouts: Int, streakDays: Int, challengeGoalXp: Int) {
        val updated = rival.copy(
            weeklyXp = weeklyXp.coerceAtLeast(0),
            weeklyWorkouts = weeklyWorkouts.coerceAtLeast(0),
            streakDays = streakDays.coerceAtLeast(0),
            challengeGoalXp = challengeGoalXp.coerceIn(300, 10000),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertRival(updated)
        cloudRepo.pushRival(currentUserId, updated)
    }

    suspend fun refreshLiveRivalsFromCloud(): Int {
        val rivals = dao.getAllRivalsOnce()
        var refreshed = 0
        for (rival in rivals) {
            if (rival.rivalUid.isBlank()) continue
            val card = cloudRepo.fetchLiveHunterCard(rival.rivalUid).getOrNull() ?: continue
            val updated = rival.copy(
                name = card.hunterName.ifBlank { rival.name },
                level = card.level.toInt().coerceAtLeast(1),
                rank = card.rank.ifBlank { QuestGenerator.rankForLevel(card.level.toInt().coerceAtLeast(1)) },
                weeklyXp = card.weeklyXp.toInt().coerceAtLeast(0),
                totalXp = card.totalXp.toInt().coerceAtLeast(0),
                streakDays = card.streakDays.toInt().coerceAtLeast(0),
                weeklyWorkouts = card.weeklyWorkouts.toInt().coerceAtLeast(0),
                characterClass = card.characterClass.ifBlank { rival.characterClass },
                auraKey = card.auraKey.ifBlank { rival.auraKey },
                hairStyle = card.hairStyle.ifBlank { rival.hairStyle },
                hairColorKey = card.hairColorKey.ifBlank { rival.hairColorKey },
                skinToneKey = card.skinToneKey.ifBlank { rival.skinToneKey },
                weaponKey = card.weaponKey.ifBlank { rival.weaponKey },
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertRival(updated)
            cloudRepo.pushRival(currentUserId, updated)
            refreshed++
        }
        return refreshed
    }

    suspend fun pinRival(rivalId: Long) {
        dao.setPinnedRival(rivalId)
        dao.getAllRivalsOnce().forEach { cloudRepo.pushRival(currentUserId, it) }
    }

    suspend fun deleteRival(rivalId: Long) {
        dao.deleteRivalById(rivalId)
        cloudRepo.deleteRival(currentUserId, rivalId)
    }
}
